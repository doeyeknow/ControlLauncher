/* M1 provenance: exact-patch-java. Verbatim from patches/src/DebuggableChangeTracker.java. Baseline 3.294/499. */
package app.control.launcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Change tracking for a debuggable copy of an app (new in 3.148).
 * Pure Java — no Android classes — so the harness exercises the
 * exact shipping code.
 *
 * The idea: a debuggable installed copy exposes its private data
 * through run-as. Before a session with the app, take a snapshot:
 * every file under its data directory with size, mtime and
 * SHA-256, listed by one run-as shell command
 * ({@link #snapshotCommand()}). After the session, snapshot again
 * and diff. Added / modified / deleted files are journaled with a
 * timestamp, grouped by the top-level directory (shared_prefs,
 * databases, files, cache, ...), so "what did the app change?"
 * has a plain answer instead of a manual browse.
 *
 * Hashing is the truth; size/mtime are display detail. A file
 * whose hash could not be read ("-" in the listing) falls back to
 * size+mtime comparison and is marked as such in the journal —
 * never silently treated as unchanged.
 *
 * The journal is append-only plain text in Control's own private
 * storage (one file per tracked package). It records paths and
 * hashes only, never file contents: a shared_prefs value or a
 * database row is the app's business, and the existing run-as
 * browser / database editor is the road to read it. The one
 * exception is {@link #prefsDiff}, which the UI may run on two
 * prefs files the user explicitly copied out, naming changed keys
 * without printing values.
 */
public final class DebuggableChangeTracker {

    /** One file in a snapshot. */
    public static final class Entry {
        public final String path;   // relative, "./shared_prefs/x.xml"
        public final long size;     // bytes, -1 unknown
        public final long mtimeSec; // epoch seconds, -1 unknown
        public final String sha256; // hex, or null when unreadable

        Entry(String path, long size, long mtimeSec, String sha256) {
            this.path = path;
            this.size = size;
            this.mtimeSec = mtimeSec;
            this.sha256 = sha256;
        }
    }

    public enum Kind { ADDED, MODIFIED, DELETED }

    /** One difference between two snapshots. */
    public static final class Change {
        public final Kind kind;
        public final String path;
        public final Entry before; // null when ADDED
        public final Entry after;  // null when DELETED
        /** True when the verdict rests on size+mtime because a
         *  hash was unavailable on one side. */
        public final boolean hashless;

        Change(Kind kind, String path, Entry before, Entry after,
               boolean hashless) {
            this.kind = kind;
            this.path = path;
            this.before = before;
            this.after = after;
            this.hashless = hashless;
        }
    }

    private DebuggableChangeTracker() {}

    /**
     * The run-as shell command that prints one snapshot. Run it as
     * {@code PrivilegedHelperClient.runAsExec(pkg, snapshotCommand())};
     * run-as starts in the app's data directory. Output lines are
     * {@code path \t size \t mtimeEpochSec \t sha256-or-"-"}.
     * Toybox find/stat/sha256sum are present on every Android
     * version Control targets. Symlinks are not followed (find
     * default), so a linked file outside the sandbox is listed by
     * neither side and cannot fake a change.
     */
    public static String snapshotCommand() {
        return "find . -type f | sort | while IFS= read -r f; do "
                + "s=$(stat -c %s \"$f\" 2>/dev/null); "
                + "m=$(stat -c %Y \"$f\" 2>/dev/null); "
                + "h=$(sha256sum \"$f\" 2>/dev/null | cut -d' ' -f1); "
                + "[ -z \"$h\" ] && h=-; "
                + "printf '%s\\t%s\\t%s\\t%s\\n' \"$f\" \"$s\" \"$m\" \"$h\"; "
                + "done";
    }

    /** Parse snapshot command output. Malformed lines (helper
     *  banners, permission noise) are skipped, never fatal; a
     *  duplicate path keeps the last line. */
    public static Map<String, Entry> parseSnapshot(String output) {
        Map<String, Entry> out = new LinkedHashMap<>();
        if (output == null) return out;
        for (String line : output.split("\n")) {
            String[] p = line.trim().split("\t", -1);
            if (p.length != 4 || p[0].isEmpty()) continue;
            long size = parseLong(p[1]);
            long mtime = parseLong(p[2]);
            String hash = "-".equals(p[3]) || p[3].isEmpty() ? null : p[3];
            out.put(p[0], new Entry(p[0], size, mtime, hash));
        }
        return out;
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return -1;
        }
    }

    /** Diff two snapshots, sorted by path. */
    public static List<Change> diff(Map<String, Entry> before,
                                    Map<String, Entry> after) {
        List<Change> out = new ArrayList<>();
        if (before == null) before = Collections.emptyMap();
        if (after == null) after = Collections.emptyMap();
        for (Entry a : after.values()) {
            Entry b = before.get(a.path);
            if (b == null) {
                out.add(new Change(Kind.ADDED, a.path, null, a, false));
            } else if (changed(b, a)) {
                out.add(new Change(Kind.MODIFIED, a.path, b, a,
                        b.sha256 == null || a.sha256 == null));
            }
        }
        for (Entry b : before.values()) {
            if (!after.containsKey(b.path)) {
                out.add(new Change(Kind.DELETED, b.path, b, null, false));
            }
        }
        Collections.sort(out, new Comparator<Change>() {
            @Override public int compare(Change x, Change y) {
                return x.path.compareTo(y.path);
            }
        });
        return out;
    }

    private static boolean changed(Entry b, Entry a) {
        if (b.sha256 != null && a.sha256 != null) {
            return !b.sha256.equals(a.sha256);
        }
        return b.size != a.size || b.mtimeSec != a.mtimeSec;
    }

    /** Top-level directory of a snapshot path: "./databases/x.db"
     *  -> "databases"; "./x" -> "(root)". */
    public static String groupOf(String path) {
        String p = path.startsWith("./") ? path.substring(2) : path;
        int slash = p.indexOf('/');
        return slash < 0 ? "(root)" : p.substring(0, slash);
    }

    /** One-line summary: "3 added · 2 modified · 1 deleted". */
    public static String summary(List<Change> changes) {
        int added = 0, modified = 0, deleted = 0;
        if (changes != null) {
            for (Change c : changes) {
                if (c.kind == Kind.ADDED) added++;
                else if (c.kind == Kind.MODIFIED) modified++;
                else deleted++;
            }
        }
        if (added + modified + deleted == 0) return "No changes";
        return added + " added · " + modified + " modified · "
                + deleted + " deleted";
    }

    /** Human size: "812 B", "4.1 KB", "2.3 MB". */
    public static String sizeText(long bytes) {
        if (bytes < 0) return "?";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        return String.format(Locale.US, "%.1f MB",
                bytes / (1024.0 * 1024.0));
    }

    /**
     * One journal block, grouped by top-level directory:
     * <pre>
     * == 2026-12-17 01:05:22 · com.example.app · 2 added · 1 modified · 0 deleted
     * [databases]
     *   ~ ./databases/app.db (4.1 KB -> 4.3 KB)
     * [shared_prefs]
     *   + ./shared_prefs/settings.xml (812 B)
     * </pre>
     */
    public static String journalBlock(String pkg, long timeMs,
                                      List<Change> changes) {
        StringBuilder sb = new StringBuilder();
        String when = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                Locale.US).format(new Date(timeMs));
        sb.append("== ").append(when).append(" · ").append(pkg)
                .append(" · ").append(summary(changes)).append('\n');
        if (changes == null || changes.isEmpty()) return sb.toString();
        Map<String, List<Change>> groups = new LinkedHashMap<>();
        for (Change c : changes) {
            String g = groupOf(c.path);
            List<Change> list = groups.get(g);
            if (list == null) {
                list = new ArrayList<>();
                groups.put(g, list);
            }
            list.add(c);
        }
        for (Map.Entry<String, List<Change>> e : groups.entrySet()) {
            sb.append('[').append(e.getKey()).append("]\n");
            for (Change c : e.getValue()) {
                char mark = c.kind == Kind.ADDED ? '+'
                        : c.kind == Kind.DELETED ? '-' : '~';
                sb.append("  ").append(mark).append(' ').append(c.path);
                if (c.kind == Kind.ADDED) {
                    sb.append(" (").append(sizeText(c.after.size)).append(')');
                } else if (c.kind == Kind.DELETED) {
                    sb.append(" (was ").append(sizeText(c.before.size))
                            .append(')');
                } else {
                    sb.append(" (").append(sizeText(c.before.size))
                            .append(" -> ").append(sizeText(c.after.size))
                            .append(')');
                    if (c.hashless) sb.append(" [size/mtime only]");
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    /** Journal file for one tracked package, under a directory
     *  the caller owns (Control's files dir / "change-tracking"). */
    public static File journalFile(File dir, String pkg) {
        String safe = pkg == null ? "unknown"
                : pkg.replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(dir, safe + ".journal.txt");
    }

    /** Append one block to the journal, creating dirs as needed. */
    public static void appendJournal(File dir, String pkg, long timeMs,
                                     List<Change> changes)
            throws IOException {
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create " + dir);
        }
        FileOutputStream out = new FileOutputStream(
                journalFile(dir, pkg), true);
        try {
            out.write(journalBlock(pkg, timeMs, changes)
                    .getBytes(StandardCharsets.UTF_8));
        } finally {
            out.close();
        }
    }

    // ---- shared_prefs key diff (names only, never values) ----

    private static final Pattern PREF_ENTRY = Pattern.compile(
            "<(string|int|long|float|boolean|set)\\s+name=\"([^\"]*)\""
                    + "(?:\\s+value=\"([^\"]*)\")?\\s*(?:/>|>(.*?)</\\1>)",
            Pattern.DOTALL);

    /** Key -> value fingerprint (the value itself is kept only in
     *  memory for comparison; callers print key names only). */
    static Map<String, String> parsePrefs(String xml) {
        Map<String, String> out = new LinkedHashMap<>();
        if (xml == null) return out;
        Matcher m = PREF_ENTRY.matcher(xml);
        while (m.find()) {
            String value = m.group(3) != null ? m.group(3)
                    : m.group(4) != null ? m.group(4) : "";
            out.put(m.group(2), m.group(1) + "=" + value);
        }
        return out;
    }

    /** Changed preference keys between two shared_prefs XML
     *  documents, as "+ key" / "~ key" / "- key" lines. Values are
     *  never included. */
    public static List<String> prefsDiff(String beforeXml, String afterXml) {
        Map<String, String> before = parsePrefs(beforeXml);
        Map<String, String> after = parsePrefs(afterXml);
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : after.entrySet()) {
            String b = before.get(e.getKey());
            if (b == null) out.add("+ " + e.getKey());
            else if (!b.equals(e.getValue())) out.add("~ " + e.getKey());
        }
        for (String key : before.keySet()) {
            if (!after.containsKey(key)) out.add("- " + key);
        }
        Collections.sort(out);
        return out;
    }

    // ---- receiver / component summary shaping ----

    /**
     * Effective exported state for display. An explicit manifest
     * value wins. Unset with an intent-filter meant exported=true
     * for targetSdk &lt; 31 and is an install error from 31 on, so
     * the honest label says which. Unset without a filter is
     * not exported.
     */
    public static String exportedLabel(Boolean explicit,
                                       boolean hasIntentFilter,
                                       int targetSdk) {
        if (explicit != null) return explicit ? "exported" : "not exported";
        if (!hasIntentFilter) return "not exported (unset)";
        if (targetSdk >= 31) return "exported unset (install error on API 31+)";
        return "exported (default, unset)";
    }

    /**
     * One receiver row subtitle with the fields the inspector
     * previously omitted: effective exported state, enabled,
     * guard permission, and the intent-filter actions.
     * {@code actions} may be null/empty.
     */
    public static String receiverSummary(Boolean exportedExplicit,
                                         boolean enabled,
                                         String permission,
                                         List<String> actions,
                                         int targetSdk) {
        boolean hasFilter = actions != null && !actions.isEmpty();
        StringBuilder sb = new StringBuilder();
        sb.append(exportedLabel(exportedExplicit, hasFilter, targetSdk));
        if (!enabled) sb.append(" · disabled");
        if (permission != null && !permission.isEmpty()) {
            sb.append(" · permission ").append(permission);
        }
        if (hasFilter) {
            sb.append(" · ");
            for (int i = 0; i < actions.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(actions.get(i));
            }
        } else {
            sb.append(" · no intent-filter");
        }
        return sb.toString();
    }
}
