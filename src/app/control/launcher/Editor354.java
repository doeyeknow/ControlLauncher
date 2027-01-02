package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.pdf.PdfRenderer;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import dalvik.system.DexClassLoader;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;

/** 3.354: editor all file types, archive expand/recompress, run JAR from Finder. */
public final class Editor354 {
    public static final String MARKER = "editor-all-types-archive-jar-3.354";
    private static final Set<String> TEXT = new HashSet<>(Arrays.asList(
        "txt","text","md","markdown","rst","log","csv","tsv","ini","cfg","conf","properties",
        "yaml","yml","toml","json","jsonl","xml","html","htm","xhtml","css","scss","less",
        "js","mjs","ts","tsx","jsx","java","kt","kts","py","rb","php","c","h","cc","cpp","hpp",
        "cs","go","rs","swift","sh","bash","zsh","sql","gradle","gitignore","env","svg","plist"));
    private static final Set<String> AUDIO = new HashSet<>(Arrays.asList(
        "mp3","wav","ogg","oga","m4a","aac","flac","opus","amr","mid","midi"));
    private static final Set<String> VIDEO = new HashSet<>(Arrays.asList(
        "mp4","mkv","webm","mov","avi","3gp","m4v","ts"));
    private static final Set<String> OFFICE = new HashSet<>(Arrays.asList(
        "docx","xlsx","pptx","odt","ods","odp","doc","xls","ppt","rtf","epub"));

    private Editor354() {}

    public static String ext(File f) {
        String n = f == null ? "" : f.getName().toLowerCase(Locale.US);
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1);
    }
    public static boolean isText(File f) {
        if (f == null || f.isDirectory()) return false;
        String n = f.getName().toLowerCase(Locale.US);
        return TEXT.contains(ext(f)) || n.equals("makefile") || n.equals("dockerfile")
            || n.startsWith(".") && !n.contains(".control-");
    }
    public static boolean isArchive(File f) {
        if (f == null || f.isDirectory()) return false;
        String n = f.getName().toLowerCase(Locale.US);
        return n.endsWith(".zip") || n.endsWith(".jar") || n.endsWith(".apk")
            || n.endsWith(".tar") || n.endsWith(".tar.gz") || n.endsWith(".tgz")
            || n.endsWith(".tar.bz2") || n.endsWith(".tbz2") || n.endsWith(".tar.xz")
            || n.endsWith(".txz") || n.endsWith(".gz") || n.endsWith(".bz2")
            || n.endsWith(".xz") || n.endsWith(".7z") || n.endsWith(".rar");
    }
    public static boolean isJar(File f) { return f != null && ext(f).equals("jar"); }

    private static void toast(Activity a, String s) {
        a.runOnUiThread(() -> Toast.makeText(a, s, Toast.LENGTH_LONG).show());
    }
    private static TextView mono(Activity a, String s) {
        TextView t = new TextView(a);
        t.setText(s); t.setTypeface(Typeface.MONOSPACE); t.setTextSize(12f);
        t.setTextColor(Ui.TEXT); t.setPadding(Ui.dp(a,12f),Ui.dp(a,8f),Ui.dp(a,12f),Ui.dp(a,8f));
        t.setTextIsSelectable(true);
        return t;
    }
    private static ScrollView scroll(Activity a, View v) {
        ScrollView s = new ScrollView(a); s.addView(v); return s;
    }

    /** Route non-text files. Returns true if handled here. */
    public static boolean open(Activity a, File f) {
        if (f == null || f.isDirectory()) return false;
        String e = ext(f);
        if (isJar(f)) { jarMenu(a, f); return true; }
        if (isArchive(f)) { archiveBrowser(a, f); return true; }
        if (e.equals("pdf")) { previewPdf(a, f); return true; }
        if (OFFICE.contains(e)) { previewOffice(a, f); return true; }
        if (AUDIO.contains(e)) { previewAudio(a, f); return true; }
        if (VIDEO.contains(e)) { previewVideo(a, f); return true; }
        if (!isText(f) && !FileKinds.isTextLike(f)) { hexEditor(a, f); return true; }
        return false;
    }

    // ---------- previews ----------
    private static void previewPdf(Activity a, File f) {
        new Thread(() -> {
            try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
                 PdfRenderer r = new PdfRenderer(fd)) {
                int pages = r.getPageCount();
                LinearLayout col = Ui.column(a);
                int show = Math.min(pages, 8);
                for (int i = 0; i < show; i++) {
                    try (PdfRenderer.Page p = r.openPage(i)) {
                        int w = 900, h = Math.max(1, w * p.getHeight() / Math.max(1, p.getWidth()));
                        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        bm.eraseColor(Color.WHITE);
                        p.render(bm, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        ImageView iv = new ImageView(a);
                        iv.setImageBitmap(bm); iv.setAdjustViewBounds(true);
                        col.addView(iv);
                        col.addView(mono(a, "— page " + (i + 1) + " / " + pages + " —"));
                    }
                }
                if (pages > show) col.addView(mono(a, "Preview shows first " + show + " of " + pages
                    + " pages. PDF editing is not built in; use Hex for raw bytes."));
                a.runOnUiThread(() -> Ui.dialogBuilder(a).setTitle(f.getName() + " · PDF " + pages + " pages")
                    .setView(scroll(a, col)).setPositiveButton("Close", null)
                    .setNeutralButton("Hex", (d, w) -> hexEditor(a, f)).show());
            } catch (Exception ex) { toast(a, "PDF preview failed: " + ex.getMessage()); }
        }, "editor354-pdf").start();
    }

    private static void previewOffice(Activity a, File f) {
        new Thread(() -> {
            String text;
            try {
                String e = ext(f);
                if (Arrays.asList("docx","xlsx","pptx","odt","ods","odp","epub").contains(e)) {
                    StringBuilder sb = new StringBuilder();
                    try (ZipFile z = new ZipFile(f)) {
                        Enumeration<? extends ZipEntry> en = z.entries();
                        while (en.hasMoreElements() && sb.length() < 200000) {
                            ZipEntry ze = en.nextElement();
                            String n = ze.getName().toLowerCase(Locale.US);
                            if (n.endsWith(".xml") && (n.contains("document") || n.contains("sharedstrings")
                                    || n.contains("slide") || n.contains("content") || n.contains("sheet"))) {
                                try (InputStream in = z.getInputStream(ze)) {
                                    String xml = new String(readAll(in, 2000000), StandardCharsets.UTF_8);
                                    sb.append(xml.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ")).append("\n\n");
                                }
                            }
                        }
                    }
                    text = sb.length() == 0 ? "(no readable text parts found)" : sb.toString();
                } else {
                    // legacy binary office / rtf: printable-strings extract, honest ceiling
                    byte[] b;
                    try (InputStream in = new FileInputStream(f)) { b = readAll(in, 4000000); }
                    StringBuilder sb = new StringBuilder(); StringBuilder cur = new StringBuilder();
                    for (byte x : b) {
                        int c = x & 0xff;
                        if (c >= 32 && c < 127) cur.append((char) c);
                        else { if (cur.length() >= 4) sb.append(cur).append('\n'); cur.setLength(0); }
                        if (sb.length() > 200000) break;
                    }
                    text = "Legacy binary format — text extracted, layout/formatting not editable here.\n\n" + sb;
                }
            } catch (Exception ex) { text = "Office preview failed: " + ex.getMessage(); }
            final String t = text;
            a.runOnUiThread(() -> Ui.dialogBuilder(a).setTitle(f.getName() + " · office preview")
                .setView(scroll(a, mono(a, t))).setPositiveButton("Close", null)
                .setNeutralButton("Hex", (d, w) -> hexEditor(a, f)).show());
        }, "editor354-office").start();
    }

    private static void previewAudio(Activity a, File f) {
        try {
            MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(f.getAbsolutePath()); mp.prepare();
            LinearLayout col = Ui.column(a);
            col.addView(mono(a, f.getName() + "\nDuration " + (mp.getDuration() / 1000) + "s"));
            LinearLayout row = Ui.row(a);
            Button play = Ui.smallButton(a, "Play/Pause");
            play.setOnClickListener(v -> { if (mp.isPlaying()) mp.pause(); else mp.start(); });
            Button stop = Ui.smallButton(a, "Stop");
            stop.setOnClickListener(v -> { try { mp.pause(); mp.seekTo(0); } catch (Exception ignored) {} });
            row.addView(play); row.addView(stop); col.addView(row);
            AlertDialog d = Ui.dialogBuilder(a).setTitle("Audio").setView(col)
                .setPositiveButton("Close", null).create();
            d.setOnDismissListener(x -> { try { mp.release(); } catch (Exception ignored) {} });
            d.show();
        } catch (Exception ex) { toast(a, "Audio failed: " + ex.getMessage()); }
    }

    private static void previewVideo(Activity a, File f) {
        VideoView vv = new VideoView(a);
        vv.setVideoURI(Uri.fromFile(f));
        MediaController mc = new MediaController(a);
        mc.setAnchorView(vv); vv.setMediaController(mc);
        AlertDialog d = Ui.dialogBuilder(a).setTitle(f.getName()).setView(vv)
            .setPositiveButton("Close", null).create();
        d.setOnDismissListener(x -> vv.stopPlayback());
        d.show(); vv.start();
    }

    // ---------- hex ----------
    public static void hexEditor(Activity a, File f) {
        new Thread(() -> {
            try {
                byte[] all;
                try (InputStream in = new FileInputStream(f)) { all = readAll(in, 262144); }
                boolean truncated = f.length() > all.length;
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < all.length; i += 16) {
                    sb.append(String.format(Locale.US, "%08x  ", i));
                    for (int j = 0; j < 16; j++) {
                        if (i + j < all.length) sb.append(String.format(Locale.US, "%02x ", all[i + j]));
                        else sb.append("   ");
                    }
                    sb.append(' ');
                    for (int j = 0; j < 16 && i + j < all.length; j++) {
                        int c = all[i + j] & 0xff;
                        sb.append(c >= 32 && c < 127 ? (char) c : '.');
                    }
                    sb.append('\n');
                }
                a.runOnUiThread(() -> {
                    EditText ed = new EditText(a);
                    ed.setTypeface(Typeface.MONOSPACE); ed.setTextSize(11f);
                    ed.setText(sb.toString()); ed.setTextColor(Ui.TEXT);
                    String note = truncated ? "First 256 KB of " + f.length() + " bytes; saving writes only shown bytes to a copy, original untouched."
                        : "Edit hex pairs, then Save (backup .bak first) or Save copy.";
                    Ui.dialogBuilder(a).setTitle(f.getName() + " · hex")
                        .setMessage(note).setView(scroll(a, ed))
                        .setPositiveButton(truncated ? "Save copy" : "Save", (d, w) -> {
                            try {
                                byte[] out = parseHex(ed.getText().toString());
                                if (truncated) {
                                    File copy = new File(f.getParentFile(), f.getName() + ".hexcopy");
                                    writeBytes(copy, out); toast(a, "Saved " + copy.getName());
                                } else {
                                    backup(f); writeBytes(f, out); toast(a, "Saved (backup .bak)");
                                }
                            } catch (Exception ex) { toast(a, "Hex save failed: " + ex.getMessage()); }
                        })
                        .setNeutralButton("Save copy", (d, w) -> {
                            try {
                                File copy = new File(f.getParentFile(), f.getName() + ".hexcopy");
                                writeBytes(copy, parseHex(ed.getText().toString()));
                                toast(a, "Saved " + copy.getName());
                            } catch (Exception ex) { toast(a, "Hex save failed: " + ex.getMessage()); }
                        })
                        .setNegativeButton("Close", null).show();
                });
            } catch (Exception ex) { toast(a, "Hex failed: " + ex.getMessage()); }
        }, "editor354-hex").start();
    }
    private static byte[] parseHex(String dump) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String line : dump.split("\n")) {
            String[] parts = line.trim().split("\\s+");
            for (int i = 1; i < parts.length && i <= 16; i++) {
                if (parts[i].matches("[0-9a-fA-F]{2}")) out.write(Integer.parseInt(parts[i], 16));
                else break;
            }
        }
        return out.toByteArray();
    }

    // ---------- archives ----------
    static final class Entry { String name; long size; boolean dir; }
    private static List<Entry> listEntries(File f) throws Exception {
        List<Entry> out = new ArrayList<>();
        String n = f.getName().toLowerCase(Locale.US);
        if (n.endsWith(".rar")) throw new IllegalStateException(
            "RAR cannot be expanded in Control: no RAR decoder is bundled (proprietary format). "
            + "Extract it with another app, or convert to zip/7z. Hex view still works.");
        if (n.endsWith(".zip") || n.endsWith(".jar") || n.endsWith(".apk")) {
            try (ZipFile z = new ZipFile(f)) {
                Enumeration<? extends ZipEntry> en = z.entries();
                while (en.hasMoreElements()) {
                    ZipEntry ze = en.nextElement(); Entry e = new Entry();
                    e.name = ze.getName(); e.size = ze.getSize(); e.dir = ze.isDirectory(); out.add(e);
                }
            }
        } else if (n.endsWith(".7z")) {
            try (SevenZFile z = new SevenZFile(f)) {
                SevenZArchiveEntry ze;
                while ((ze = z.getNextEntry()) != null) {
                    Entry e = new Entry(); e.name = ze.getName(); e.size = ze.getSize();
                    e.dir = ze.isDirectory(); out.add(e);
                }
            }
        } else if (isTar(n)) {
            try (TarArchiveInputStream t = tarIn(f)) {
                TarArchiveEntry te;
                while ((te = t.getNextTarEntry()) != null) {
                    Entry e = new Entry(); e.name = te.getName(); e.size = te.getSize();
                    e.dir = te.isDirectory(); out.add(e);
                }
            }
        } else { // single gz/bz2/xz
            Entry e = new Entry();
            e.name = f.getName().replaceAll("\\.(gz|bz2|xz)$", ""); e.size = -1; out.add(e);
        }
        return out;
    }
    private static boolean isTar(String n) {
        return n.endsWith(".tar") || n.endsWith(".tar.gz") || n.endsWith(".tgz")
            || n.endsWith(".tar.bz2") || n.endsWith(".tbz2") || n.endsWith(".tar.xz") || n.endsWith(".txz");
    }
    private static TarArchiveInputStream tarIn(File f) throws Exception {
        String n = f.getName().toLowerCase(Locale.US);
        InputStream in = new BufferedInputStream(new FileInputStream(f));
        if (n.endsWith(".gz") || n.endsWith(".tgz")) in = new GzipCompressorInputStream(in);
        else if (n.endsWith(".bz2") || n.endsWith(".tbz2")) in = new BZip2CompressorInputStream(in);
        else if (n.endsWith(".xz") || n.endsWith(".txz")) in = new XZCompressorInputStream(in);
        return new TarArchiveInputStream(in);
    }
    private static File safeTarget(File destDir, String name) throws Exception {
        File t = new File(destDir, name);
        String dest = destDir.getCanonicalPath();
        if (!t.getCanonicalPath().startsWith(dest + File.separator) && !t.getCanonicalPath().equals(dest))
            throw new IllegalStateException("Blocked path traversal entry: " + name);
        return t;
    }
    /** Extract selected (null = all) into destDir. Returns count. */
    public static int extract(File f, File destDir, Set<String> selected) throws Exception {
        destDir.mkdirs();
        String n = f.getName().toLowerCase(Locale.US);
        int count = 0;
        if (n.endsWith(".rar")) throw new IllegalStateException("RAR decoder not bundled (proprietary format).");
        if (n.endsWith(".zip") || n.endsWith(".jar") || n.endsWith(".apk")) {
            try (ZipFile z = new ZipFile(f)) {
                Enumeration<? extends ZipEntry> en = z.entries();
                while (en.hasMoreElements()) {
                    ZipEntry ze = en.nextElement();
                    if (selected != null && !selected.contains(ze.getName())) continue;
                    File t = safeTarget(destDir, ze.getName());
                    if (ze.isDirectory()) { t.mkdirs(); continue; }
                    t.getParentFile().mkdirs();
                    try (InputStream in = z.getInputStream(ze); OutputStream o = new FileOutputStream(t)) {
                        copy(in, o);
                    }
                    count++;
                }
            }
        } else if (n.endsWith(".7z")) {
            try (SevenZFile z = new SevenZFile(f)) {
                SevenZArchiveEntry ze;
                while ((ze = z.getNextEntry()) != null) {
                    if (selected != null && !selected.contains(ze.getName())) continue;
                    File t = safeTarget(destDir, ze.getName());
                    if (ze.isDirectory()) { t.mkdirs(); continue; }
                    t.getParentFile().mkdirs();
                    try (OutputStream o = new FileOutputStream(t)) {
                        byte[] buf = new byte[8192]; int r;
                        while ((r = z.read(buf)) > 0) o.write(buf, 0, r);
                    }
                    count++;
                }
            }
        } else if (isTar(n)) {
            try (TarArchiveInputStream t = tarIn(f)) {
                TarArchiveEntry te;
                while ((te = t.getNextTarEntry()) != null) {
                    if (selected != null && !selected.contains(te.getName())) continue;
                    File out = safeTarget(destDir, te.getName());
                    if (te.isDirectory()) { out.mkdirs(); continue; }
                    out.getParentFile().mkdirs();
                    try (OutputStream o = new FileOutputStream(out)) { copy(t, o); }
                    count++;
                }
            }
        } else {
            InputStream in = new BufferedInputStream(new FileInputStream(f));
            if (n.endsWith(".gz")) in = new GzipCompressorInputStream(in);
            else if (n.endsWith(".bz2")) in = new BZip2CompressorInputStream(in);
            else if (n.endsWith(".xz")) in = new XZCompressorInputStream(in);
            File t = safeTarget(destDir, f.getName().replaceAll("\\.(gz|bz2|xz)$", ""));
            try (OutputStream o = new FileOutputStream(t)) { copy(in, o); }
            in.close(); count = 1;
        }
        return count;
    }
    /** Recompress selected entries into a new zip (or tar.gz) beside the archive. */
    public static File recompress(File f, Set<String> selected, boolean tarGz) throws Exception {
        File tmp = new File(f.getParentFile(), ".editor354-repack");
        deleteTree(tmp); tmp.mkdirs();
        extract(f, tmp, selected);
        String base = f.getName().replaceAll("\\.(zip|jar|apk|tar\\.gz|tgz|tar\\.bz2|tbz2|tar\\.xz|txz|tar|7z|gz|bz2|xz)$", "");
        File out = new File(f.getParentFile(), base + "-repacked" + (tarGz ? ".tar.gz" : ".zip"));
        if (tarGz) {
            try (TarArchiveOutputStream t = new TarArchiveOutputStream(
                    new GzipCompressorOutputStream(new FileOutputStream(out)))) {
                t.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
                addTar(t, tmp, tmp);
            }
        } else {
            try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(out))) {
                addZip(z, tmp, tmp);
            }
        }
        deleteTree(tmp);
        return out;
    }
    private static void addZip(ZipOutputStream z, File root, File cur) throws Exception {
        File[] kids = cur.listFiles(); if (kids == null) return;
        for (File k : kids) {
            String rel = root.toURI().relativize(k.toURI()).getPath();
            if (k.isDirectory()) addZip(z, root, k);
            else {
                z.putNextEntry(new ZipEntry(rel));
                try (InputStream in = new FileInputStream(k)) { copy(in, z); }
                z.closeEntry();
            }
        }
    }
    private static void addTar(TarArchiveOutputStream t, File root, File cur) throws Exception {
        File[] kids = cur.listFiles(); if (kids == null) return;
        for (File k : kids) {
            String rel = root.toURI().relativize(k.toURI()).getPath();
            if (k.isDirectory()) addTar(t, root, k);
            else {
                TarArchiveEntry e = new TarArchiveEntry(k, rel);
                t.putArchiveEntry(e);
                try (InputStream in = new FileInputStream(k)) { copy(in, t); }
                t.closeArchiveEntry();
            }
        }
    }
    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        f.delete();
    }

    public static void archiveBrowser(Activity a, File f) {
        toast(a, "Reading archive…");
        new Thread(() -> {
            try {
                List<Entry> entries = listEntries(f);
                a.runOnUiThread(() -> {
                    List<String> labels = new ArrayList<>();
                    for (Entry e : entries)
                        labels.add((e.dir ? "📁 " : "") + e.name + (e.size >= 0 ? "  (" + e.size + " B)" : ""));
                    ListView lv = new ListView(a);
                    lv.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
                    lv.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_list_item_multiple_choice, labels));
                    LinearLayout col = Ui.column(a);
                    col.addView(mono(a, entries.size() + " entries · tap to select, none selected = all"));
                    col.addView(lv, new LinearLayout.LayoutParams(-1, Ui.dp(a, 340f)));
                    AlertDialog d = Ui.dialogBuilder(a).setTitle(f.getName())
                        .setView(col)
                        .setPositiveButton("Extract", (dlg, w) -> {
                            Set<String> sel = selectedNames(lv, entries);
                            File dest = new File(f.getParentFile(),
                                f.getName().replaceAll("\\.(zip|jar|apk|tar\\.gz|tgz|tar\\.bz2|tbz2|tar\\.xz|txz|tar|7z|rar|gz|bz2|xz)$", ""));
                            runBg(a, () -> "Extracted " + extract(f, dest, sel) + " file(s) to " + dest.getName());
                        })
                        .setNeutralButton("Recompress…", (dlg, w) -> {
                            Set<String> sel = selectedNames(lv, entries);
                            Ui.dialogBuilder(a).setTitle("Recompress selected")
                                .setItems(new CharSequence[]{"ZIP", "tar.gz"}, (d2, which) ->
                                    runBg(a, () -> "Wrote " + recompress(f, sel, which == 1).getName()))
                                .show();
                        })
                        .setNegativeButton("Close", null).create();
                    lv.setOnItemLongClickListener((parent, view, pos, id) -> {
                        Entry e = entries.get(pos);
                        if (e.dir) return true;
                        runBg(a, () -> {
                            File tmp = new File(a.getCacheDir(), "editor354-open");
                            deleteTree(tmp); tmp.mkdirs();
                            extract(f, tmp, new HashSet<>(Arrays.asList(e.name)));
                            File opened = new File(tmp, e.name);
                            a.runOnUiThread(() -> { if (!open(a, opened)) toast(a, "Extracted to cache: " + e.name); });
                            return "Opened " + e.name;
                        });
                        return true;
                    });
                    d.show();
                });
            } catch (Exception ex) {
                a.runOnUiThread(() -> Ui.dialogBuilder(a).setTitle(f.getName())
                    .setMessage(String.valueOf(ex.getMessage()))
                    .setPositiveButton("Close", null)
                    .setNeutralButton("Hex", (d, w) -> hexEditor(a, f)).show());
            }
        }, "editor354-archive").start();
    }
    private static Set<String> selectedNames(ListView lv, List<Entry> entries) {
        android.util.SparseBooleanArray checked = lv.getCheckedItemPositions();
        Set<String> sel = new HashSet<>();
        for (int i = 0; i < entries.size(); i++) if (checked.get(i)) sel.add(entries.get(i).name);
        return sel.isEmpty() ? null : sel;
    }
    private interface BgTask { String run() throws Exception; }
    private static void runBg(Activity a, BgTask t) {
        new Thread(() -> {
            try { toast(a, t.run()); }
            catch (Exception ex) { toast(a, "Failed: " + ex.getMessage()); }
        }, "editor354-bg").start();
    }

    // ---------- JAR ----------
    public static void jarMenu(Activity a, File f) {
        Ui.dialogBuilder(a).setTitle(f.getName())
            .setItems(new CharSequence[]{"Run JAR…", "Browse / expand", "Hex"}, (d, which) -> {
                if (which == 0) runJarPrompt(a, f);
                else if (which == 1) archiveBrowser(a, f);
                else hexEditor(a, f);
            }).show();
    }
    public static void runJarPrompt(Activity a, File f) {
        new Thread(() -> {
            String mainClass = ""; boolean hasDex = false, hasClass = false;
            try (ZipFile z = new ZipFile(f)) {
                Enumeration<? extends ZipEntry> en = z.entries();
                while (en.hasMoreElements()) {
                    String n = en.nextElement().getName();
                    if (n.endsWith(".dex")) hasDex = true;
                    if (n.endsWith(".class")) hasClass = true;
                }
                ZipEntry mf = z.getEntry("META-INF/MANIFEST.MF");
                if (mf != null) try (InputStream in = z.getInputStream(mf)) {
                    for (String line : new String(readAll(in, 65536), StandardCharsets.UTF_8).split("\n"))
                        if (line.toLowerCase(Locale.US).startsWith("main-class:"))
                            mainClass = line.substring(11).trim();
                }
            } catch (Exception ignored) {}
            final String mc = mainClass; final boolean dex = hasDex, cls = hasClass;
            a.runOnUiThread(() -> {
                LinearLayout col = Ui.column(a);
                col.addView(mono(a, "⚠ Running a JAR runs untrusted code inside Control with Control's permissions. Only run JARs you trust.\n"
                    + (dex ? "Contains dex — runnable on Android."
                       : cls ? "Contains JVM .class files only. Android cannot run JVM bytecode directly and no dex converter (dx/d8) is bundled, so this JAR cannot execute here. Browse/expand it, or convert it to dex on a computer first."
                       : "No dex or class files found.")));
                EditText mainIn = Ui.input(a, "Main class (e.g. com.example.Main)");
                mainIn.setText(mc);
                EditText argsIn = Ui.input(a, "Arguments (space separated)");
                col.addView(mainIn); col.addView(argsIn);
                Ui.dialogBuilder(a).setTitle("Run " + f.getName()).setView(scroll(a, col))
                    .setPositiveButton("Run", (d, w) -> {
                        if (!dex) { toast(a, "Cannot run: JVM bytecode, no dex. See note."); return; }
                        runJar(a, f, mainIn.getText().toString().trim(),
                            argsIn.getText().toString().trim());
                    })
                    .setNeutralButton("Browse", (d, w) -> archiveBrowser(a, f))
                    .setNegativeButton("Cancel", null).show();
            });
        }, "editor354-jarinfo").start();
    }
    private static void runJar(Activity a, File f, String mainClass, String argsLine) {
        TextView console = mono(a, "Running " + f.getName() + " " + mainClass + " …\n");
        AlertDialog d = Ui.dialogBuilder(a).setTitle("JAR console").setView(scroll(a, console))
            .setPositiveButton("Close", null).create();
        d.show();
        Thread t = new Thread(() -> {
            PrintStream oldOut = System.out, oldErr = System.err;
            try {
                File opt = new File(a.getCodeCacheDir(), "editor354-dex");
                opt.mkdirs();
                DexClassLoader cl = new DexClassLoader(f.getAbsolutePath(), opt.getAbsolutePath(),
                    null, a.getClassLoader());
                Class<?> c = cl.loadClass(mainClass);
                Method m = c.getMethod("main", String[].class);
                String[] args = argsLine.isEmpty() ? new String[0] : argsLine.split("\\s+");
                PrintStream ps = new PrintStream(new java.io.OutputStream() {
                    private final StringBuilder line = new StringBuilder();
                    @Override public void write(int b) {
                        line.append((char) b);
                        if (b == '\n') {
                            String s = line.toString(); line.setLength(0);
                            a.runOnUiThread(() -> console.append(s));
                        }
                    }
                }, true, "UTF-8");
                System.setOut(ps); System.setErr(ps);
                try { m.invoke(null, (Object) args); }
                finally { System.setOut(oldOut); System.setErr(oldErr); }
                a.runOnUiThread(() -> console.append("\n[finished]"));
            } catch (Throwable ex) {
                System.setOut(oldOut); System.setErr(oldErr);
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                a.runOnUiThread(() -> console.append("\n[error] " + cause));
            }
        }, "editor354-jar-run");
        t.setDaemon(true);
        d.setOnDismissListener(x -> t.interrupt());
        t.start();
        toast(a, "JAR running — Close interrupts it (code ignoring interrupts may keep running).");
    }

    // ---------- text editor helpers ----------
    public static final class UndoStack {
        private final ArrayList<String> stack = new ArrayList<>();
        private boolean applying;
        public void attach(EditText ed) {
            ed.addTextChangedListener(new TextWatcher() {
                private String before = "";
                public void beforeTextChanged(CharSequence s, int st, int c, int af) { before = s.toString(); }
                public void onTextChanged(CharSequence s, int st, int b, int c) {}
                public void afterTextChanged(Editable s) {
                    if (applying) return;
                    if (!before.equals(s.toString())) {
                        stack.add(before);
                        if (stack.size() > 100) stack.remove(0);
                    }
                }
            });
        }
        public boolean undo(EditText ed) {
            if (stack.isEmpty()) return false;
            applying = true;
            int sel = Math.min(ed.getSelectionStart(), stack.get(stack.size() - 1).length());
            ed.setText(stack.remove(stack.size() - 1));
            try { ed.setSelection(Math.max(0, sel)); } catch (Exception ignored) {}
            applying = false;
            return true;
        }
    }
    public static void findReplace(Activity a, EditText ed) {
        LinearLayout col = Ui.column(a);
        EditText find = Ui.input(a, "Find");
        EditText repl = Ui.input(a, "Replace with");
        col.addView(find); col.addView(repl);
        Ui.dialogBuilder(a).setTitle("Find / replace").setView(col)
            .setPositiveButton("Find next", (d, w) -> {
                String q = find.getText().toString(); if (q.isEmpty()) return;
                String text = ed.getText().toString();
                int from = Math.max(0, ed.getSelectionEnd());
                int i = text.indexOf(q, from);
                if (i < 0) i = text.indexOf(q);
                if (i < 0) toast(a, "Not found: " + q);
                else { ed.requestFocus(); ed.setSelection(i, i + q.length()); }
            })
            .setNeutralButton("Replace all", (d, w) -> {
                String q = find.getText().toString(); if (q.isEmpty()) return;
                String text = ed.getText().toString();
                int count = text.split(java.util.regex.Pattern.quote(q), -1).length - 1;
                ed.setText(text.replace(q, repl.getText().toString()));
                toast(a, "Replaced " + count + " occurrence(s)");
            })
            .setNegativeButton("Close", null).show();
    }
    public static void backup(File f) throws Exception {
        if (f != null && f.exists()) {
            try (InputStream in = new FileInputStream(f);
                 OutputStream o = new FileOutputStream(new File(f.getParentFile(), f.getName() + ".bak"))) {
                copy(in, o);
            }
        }
    }
    public static File saveCopy(File f, String content) throws Exception {
        String name = f.getName();
        int i = name.lastIndexOf('.');
        String copyName = i > 0 ? name.substring(0, i) + " copy" + name.substring(i) : name + " copy";
        File copy = new File(f.getParentFile(), copyName);
        writeBytes(copy, content.getBytes(StandardCharsets.UTF_8));
        return copy;
    }

    private static byte[] readAll(InputStream in, int cap) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int r;
        while ((r = in.read(buf)) > 0 && out.size() < cap) out.write(buf, 0, Math.min(r, cap - out.size()));
        return out.toByteArray();
    }
    private static void copy(InputStream in, OutputStream o) throws Exception {
        byte[] buf = new byte[8192]; int r;
        while ((r = in.read(buf)) > 0) o.write(buf, 0, r);
    }
    private static void writeBytes(File f, byte[] b) throws Exception {
        try (OutputStream o = new FileOutputStream(f)) { o.write(b); }
    }
}
