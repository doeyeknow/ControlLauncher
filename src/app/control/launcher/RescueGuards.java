/* M1 provenance: exact-patch-java. Verbatim from patches/src/RescueGuards.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Data-quarantine guards + rescue actions (3.167).
 *
 * Background: 3.165/3.166 crash-looped on home load because
 * the nuclear startup pass deleted the CodeModuleHost.loadAll
 * invoke in MainActivity.onCreate but left its try/catch
 * labels, producing a try_item with insn_count == 0; ART
 * VerifyErrors the whole MainActivity class at load, before
 * onCreate/CrashGuard. 3.167 refills that try block with
 * sanitizePrefs() below (so the try is non-empty AND prefs
 * are sanitized before any page constructor runs) and adds
 * patches/checks/dex_try_scan.py to the release checks.
 *
 * Corrupt/wrong-typed SharedPreferences values throw
 * ClassCastException from getBoolean/getInt/... deep inside
 * page constructors, which is another home-load crash loop
 * with no way in. sanitizePrefs checks the known keys'
 * stored types via getAll() (which never throws on type)
 * and removes wrong-typed entries, recording key + expected
 * + actual type (never the value: some keys are secrets,
 * e.g. notif_cmd_hash) in files/prefs-quarantine.log.
 * Defaults then apply, exactly as on a fresh install.
 *
 * Everything here is catch-Throwable: a guard must never be
 * the thing that crashes the home screen or the rescue
 * screen.
 */
public final class RescueGuards {

    static final String PREFS_FILE = "control_prefs";
    static final String QUARANTINE_LOG = "prefs-quarantine.log";
    static final String WALKIE_FILE = "walkie.json";

    /** Expected stored type per known control_prefs key. */
    static final Map<String, Class<?>> EXPECTED =
            new LinkedHashMap<String, Class<?>>();

    static {
        // Boolean keys
        String[] booleans = {
            "app_locked", "firstrun_done", "filter_on",
            "icon_spectrum_colors", "relay_registered",
            "quiet_all", "resident_mode", "overlay_ring_on",
            "ring_over_apps_on", "deep_view_on",
            "recents_takeover", "notif_cmd_enabled",
            "mesh_share", "mesh_share_cellular", "mesh_use",
            "mesh_nat_on", "bridge_on", "auto_update_on",
            "power_saver_on", "grip_ring_on", "tilt_ring_on",
        };
        for (String k : booleans) EXPECTED.put(k, Boolean.class);
        // Long keys
        EXPECTED.put("blocked_count", Long.class);
        EXPECTED.put("relay_reg_attempt", Long.class);
        EXPECTED.put("notif_cmd_lockout_until", Long.class);
        // Int keys
        EXPECTED.put("notif_cmd_fails", Integer.class);
        EXPECTED.put("last_channel_number", Integer.class);
        // String keys
        String[] strings = {
            "menu_icon_pack", "app_icon_pack", "alert_color",
            "recents_action", "recents_last",
            "notif_cmd_hash", "notif_cmd_salt", "notif_cmd_last",
        };
        for (String k : strings) EXPECTED.put(k, String.class);
        // String-set keys
        EXPECTED.put("notif_cmd_apps", Set.class);
    }

    /** Flags RescueActivity's "Disable autostart" turns off. */
    static final String[] AUTOSTART_FLAGS = {
        "mesh_share", "mesh_share_cellular", "mesh_use",
        "mesh_nat_on", "resident_mode", "deep_view_on",
        "overlay_ring_on", "ring_over_apps_on", "filter_on",
        "bridge_on", "auto_update_on", "power_saver_on",
        "grip_ring_on", "tilt_ring_on",
    };

    private RescueGuards() {}

    // ---- pure logic (harness-tested) ----

    /** Keys in {@code all} whose stored type is wrong. */
    public static List<String> wrongTypedKeys(
            Map<String, ?> all) {
        List<String> bad = new ArrayList<String>();
        if (all == null) return bad;
        for (Map.Entry<String, Class<?>> e : EXPECTED.entrySet()) {
            if (!all.containsKey(e.getKey())) continue;
            Object v = all.get(e.getKey());
            if (v == null || !e.getValue().isInstance(v)) {
                bad.add(e.getKey());
            }
        }
        return bad;
    }

    /** Walkie channels are 1..50; anything else clamps. */
    public static int clampChannel(int n) {
        if (n < 1) return 1;
        if (n > 50) return 50;
        return n;
    }

    /**
     * WalkieStore.thread/outbox null-filter: optJSONObject
     * returns null for non-object entries in a corrupt
     * walkie.json, and callers dereference list entries.
     * Smali hook replaces List.add in both methods.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void addIfNotNull(List list, Object item) {
        if (list != null && item != null) list.add(item);
    }

    public static String quarantineLine(String key,
                                        Class<?> expected,
                                        Object actual,
                                        long whenMs) {
        String actualName = actual == null ? "null"
                : actual.getClass().getSimpleName();
        String expectedName = expected == null ? "?"
                : expected.getSimpleName();
        return whenMs + " quarantined pref " + key
                + " expected=" + expectedName
                + " actual=" + actualName
                + " (value not recorded)\n";
    }

    // ---- prefs sanitization (MainActivity.onCreate hook) ----

    /**
     * Hook: inside the refilled try block in
     * MainActivity.onCreate, before PagerLayout/page
     * constructors. Never throws.
     */
    public static void sanitizePrefs(Context context) {
        try {
            if (context == null) return;
            Context app = context.getApplicationContext();
            if (app == null) app = context;
            SharedPreferences prefs = app.getSharedPreferences(
                    PREFS_FILE, Context.MODE_PRIVATE);
            Map<String, ?> all = prefs.getAll();
            List<String> bad = wrongTypedKeys(all);
            SharedPreferences.Editor editor = null;
            if (!bad.isEmpty()) {
                editor = prefs.edit();
                StringBuilder log = new StringBuilder();
                long now = System.currentTimeMillis();
                for (String key : bad) {
                    log.append(quarantineLine(key,
                            EXPECTED.get(key), all.get(key), now));
                    editor.remove(key);
                }
                appendFile(app, QUARANTINE_LOG, log.toString());
                StartupGuard.breadcrumb(app,
                        "prefs-quarantined " + bad);
            }
            Object channel = all.get("last_channel_number");
            if (channel instanceof Integer) {
                int n = ((Integer) channel).intValue();
                int clamped = clampChannel(n);
                if (clamped != n) {
                    if (editor == null) editor = prefs.edit();
                    editor.putInt("last_channel_number", clamped);
                    appendFile(app, QUARANTINE_LOG,
                            System.currentTimeMillis()
                            + " clamped last_channel_number "
                            + n + " -> " + clamped + "\n");
                    StartupGuard.breadcrumb(app,
                            "channel-clamped " + n + "->" + clamped);
                }
            }
            if (editor != null) editor.commit();
        } catch (Throwable ignored) {
        }
    }

    // ---- rescue actions (RescueActivity) ----

    /** Turn every autostart flag off. Returns a summary. */
    public static String disableAutostartFlags(Context context) {
        try {
            Context app = appContext(context);
            SharedPreferences.Editor editor = app
                    .getSharedPreferences(PREFS_FILE,
                            Context.MODE_PRIVATE).edit();
            for (String key : AUTOSTART_FLAGS) {
                editor.putBoolean(key, false);
            }
            boolean ok = editor.commit();
            StartupGuard.breadcrumb(app,
                    "rescue: autostart flags disabled");
            return (ok ? "Autostart flags off: "
                    : "Write failed for: ")
                    + join(AUTOSTART_FLAGS)
                    + ". Mesh share, resident mode, deep view, "
                    + "overlay ring, ad filter and friends stay "
                    + "off until you turn them back on in "
                    + "Settings/panels.";
        } catch (Throwable t) {
            return "Failed: " + t;
        }
    }

    /**
     * Move walkie.json aside (never delete) and clear
     * WalkieStore's in-memory cache so the next load starts
     * from an empty store instead of re-saving corrupt data.
     */
    public static String quarantineWalkie(Context context) {
        try {
            Context app = appContext(context);
            File src = new File(app.getFilesDir(), WALKIE_FILE);
            if (!src.isFile()) {
                clearWalkieCache();
                return "No walkie.json present; walkie store "
                        + "cache cleared. Nothing to quarantine.";
            }
            File dst = new File(app.getFilesDir(),
                    WALKIE_FILE + ".quarantine-"
                    + System.currentTimeMillis());
            boolean moved = src.renameTo(dst);
            if (!moved) {
                copyFile(src, dst);
                moved = dst.isFile() && dst.length() == src.length()
                        && src.delete();
            }
            clearWalkieCache();
            StartupGuard.breadcrumb(app,
                    "rescue: walkie.json quarantined");
            return moved
                    ? "walkie.json moved to " + dst.getName()
                      + " (" + dst.length() + " bytes, kept, "
                      + "not deleted). Walkie threads/outbox "
                      + "start empty; rename it back to restore."
                    : "Could not move walkie.json; it is still "
                      + "in place. Cache cleared only.";
        } catch (Throwable t) {
            return "Failed: " + t;
        }
    }

    private static void clearWalkieCache() {
        try {
            Class<?> cls = Class.forName(
                    "app.control.launcher.WalkieStore");
            for (String field : new String[]{"root", "file"}) {
                try {
                    Field f = cls.getDeclaredField(field);
                    f.setAccessible(true);
                    f.set(null, null);
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Back up shared_prefs/control_prefs.xml into
     * files/rescue/, then clear control_prefs only.
     * Profile (identity/contacts), walkie.json and every
     * other file are untouched.
     */
    public static String resetPrefsOnly(Context context) {
        try {
            Context app = appContext(context);
            File backupDir = new File(app.getFilesDir(), "rescue");
            //noinspection ResultOfMethodCallIgnored
            backupDir.mkdirs();
            String backupName = "control_prefs-backup-"
                    + System.currentTimeMillis() + ".xml";
            File backup = new File(backupDir, backupName);
            File xml = new File(new File(
                    app.getFilesDir().getParentFile(),
                    "shared_prefs"), PREFS_FILE + ".xml");
            String backupNote;
            if (xml.isFile()) {
                copyFile(xml, backup);
                backupNote = "Backed up to files/rescue/"
                        + backupName + " (" + backup.length()
                        + " bytes). ";
            } else {
                backupNote = "No control_prefs.xml on disk to "
                        + "back up. ";
            }
            boolean ok = app.getSharedPreferences(PREFS_FILE,
                    Context.MODE_PRIVATE).edit().clear().commit();
            StartupGuard.breadcrumb(app,
                    "rescue: control_prefs reset");
            return backupNote + (ok
                    ? "control_prefs cleared. Profile, contacts "
                      + "and walkie data untouched. First-run "
                      + "defaults apply on next home load."
                    : "Clear FAILED; prefs unchanged.");
        } catch (Throwable t) {
            return "Failed: " + t;
        }
    }

    /** Tail of a files/ text file, "" if absent. Never throws. */
    public static String tailFile(Context context, String name,
                                  int maxBytes) {
        try {
            Context app = appContext(context);
            File f = new File(app.getFilesDir(), name);
            if (!f.isFile() || f.length() == 0) return "";
            int len = (int) Math.min(f.length(), maxBytes);
            byte[] b = new byte[len];
            FileInputStream in = new FileInputStream(f);
            try {
                long skip = f.length() - len;
                while (skip > 0) {
                    long skipped = in.skip(skip);
                    if (skipped <= 0) break;
                    skip -= skipped;
                }
                int off = 0;
                while (off < len) {
                    int r = in.read(b, off, len - off);
                    if (r <= 0) break;
                    off += r;
                }
                return new String(b, 0, off,
                        StandardCharsets.UTF_8);
            } finally { in.close(); }
        } catch (Throwable t) {
            return "";
        }
    }

    // ---- 3.168 crash counter + guarded pages ----

    static final String RESCUE_STATE = "rescue_state";
    static final String KEY_HOME_ATTEMPTS = "home_attempts";

    /** Pure: redirect on the launch after 2 failed attempts. */
    public static boolean redirectForAttempts(int attempts) {
        return attempts > 2;
    }

    /**
     * Called at the top of MainActivity.onCreate. Counts
     * home attempts that never reached first draw
     * (noteHomeDrawn resets). Third consecutive failed
     * attempt opens Rescue instead of home, counter reset
     * so Rescue's "Open home" gets a fresh try. The 3.162-
     * 3.167 WalkiePage VerifyError loop is exactly the
     * failure this breaks. Never throws.
     */
    public static boolean shouldOpenRescue(Context context) {
        try {
            Context app = appContext(context);
            SharedPreferences prefs = app.getSharedPreferences(
                    RESCUE_STATE, Context.MODE_PRIVATE);
            int attempts = prefs.getInt(KEY_HOME_ATTEMPTS, 0) + 1;
            if (redirectForAttempts(attempts)) {
                prefs.edit().putInt(KEY_HOME_ATTEMPTS, 0).commit();
                StartupGuard.breadcrumb(app,
                        "rescue: crash-loop redirect after "
                        + (attempts - 1) + " failed home loads");
                return true;
            }
            prefs.edit().putInt(KEY_HOME_ATTEMPTS, attempts)
                    .commit();
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Home reached first draw: clear the crash counter. */
    public static void noteHomeDrawn(Context context) {
        try {
            Context app = appContext(context);
            app.getSharedPreferences(RESCUE_STATE,
                    Context.MODE_PRIVATE).edit()
                    .putInt(KEY_HOME_ATTEMPTS, 0).apply();
        } catch (Throwable ignored) {
        }
    }

    public static void openRescue(Context context) {
        try {
            Intent intent = new Intent();
            intent.setClassName(context.getPackageName(),
                    "app.control.launcher.RescueActivity");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    /**
     * A page constructor failed (VerifyError / data crash).
     * Record it; home continues with that page absent /
     * placeholder instead of crash-looping.
     */
    public static void pageFailed(Context context, String page,
                                  Throwable t) {
        try {
            StartupGuard.breadcrumb(context,
                    "page-failed " + page + ": " + t);
            CrashGuard.recordNonFatal(context,
                    "page constructor " + page, t);
        } catch (Throwable ignored) {
        }
    }

    /** Page view, or a labelled placeholder if it failed. */
    public static View pageOrPlaceholder(Context context,
                                         View page, String name) {
        if (page != null) return page;
        try {
            TextView tv = new TextView(context);
            tv.setText(name + " page failed to load.\n"
                    + "Home is running without it. "
                    + "Long-press the Control icon -> Rescue "
                    + "for the report.");
            tv.setTextSize(16f);
            tv.setPadding(48, 96, 48, 48);
            return tv;
        } catch (Throwable t) {
            return new View(context);
        }
    }

    // ---- helpers ----

    private static Context appContext(Context context) {
        Context app = context.getApplicationContext();
        return app == null ? context : app;
    }

    private static String join(String[] items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(items[i]);
        }
        return sb.toString();
    }

    private static void appendFile(Context app, String name,
                                   String text) {
        try {
            FileOutputStream out = new FileOutputStream(
                    new File(app.getFilesDir(), name), true);
            try {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            } finally { out.close(); }
        } catch (Throwable ignored) {}
    }

    private static void copyFile(File src, File dst)
            throws Exception {
        FileInputStream in = new FileInputStream(src);
        try {
            FileOutputStream out = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[8192];
                int r;
                while ((r = in.read(buf)) > 0) {
                    out.write(buf, 0, r);
                }
            } finally { out.close(); }
        } finally { in.close(); }
    }
}
