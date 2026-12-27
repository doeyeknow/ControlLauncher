/* M1 provenance: exact-patch-java. Verbatim from patches/src/ResEditLoad.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 3.220 memory-bounded replacement for ResourceEditorActivity's
 * loadApk thread body.
 *
 * Tim crash 2026-12-20 18:38 MST: OutOfMemoryError in
 * lambda$loadApk$13 (ArrayList.grow) on a 256MB heap. The old
 * loader held every zip entry name+size, read resources.arsc
 * through a doubling ByteArrayOutputStream (cap 128MB, then a
 * second copy from toByteArray), parsed it into entry objects,
 * and caught only Exception -- so OOM escaped and killed the
 * app. Large split apps (Domino's clone in Tim's screenshot)
 * blow that budget while the ring/messages state is resident.
 *
 * This loader streams the central directory once, caps the
 * retained entry list, reads manifest/arsc into exact-size
 * arrays, skips arsc parsing past a size gate (values editing
 * unavailable for that app, everything else still opens), frees
 * the raw byte fields after parsing, and catches Throwable --
 * including OOM -- reporting through the existing loadError
 * path instead of crashing.
 */
public final class ResEditLoad {
    static final int MAX_ENTRIES = 20000;
    static final long MAX_ARSC_BYTES = 16L * 1024 * 1024;
    static final long MAX_MANIFEST_BYTES = 8L * 1024 * 1024;

    /** Last load note (truncation / skipped arsc), for status. */
    public static volatile String lastNote = "";

    private ResEditLoad() {}

    /** Entry point hooked from ResourceEditorActivity.loadApk(). */
    public static void load(final Activity act) {
        new Thread(new Runnable() {
            @Override public void run() { loadSync(act); }
        }, "control-resedit-load").start();
    }

    static boolean shouldSkipArsc(long size) {
        return size < 0 || size > MAX_ARSC_BYTES;
    }

    static boolean entryRetained(int retained) {
        return retained < MAX_ENTRIES;
    }

    private static void loadSync(Activity act) {
        String error = null;
        String note = "";
        try {
            String pkg = (String) get(act, "pkg");
            List splitPaths = (List) get(act, "splitPaths");
            List fileEntries = (List) get(act, "fileEntries");
            Map fileSizes = (Map) get(act, "fileSizes");
            // Re-entry must not accumulate a second copy.
            splitPaths.clear();
            fileEntries.clear();
            fileSizes.clear();
            set(act, "arsc", null);
            set(act, "arscBytes", null);
            set(act, "manifest", null);
            set(act, "manifestBytes", null);

            String apkPath;
            try {
                ApplicationInfo info =
                        act.getPackageManager().getApplicationInfo(pkg, 0);
                apkPath = info.sourceDir;
                if (info.splitSourceDirs != null) {
                    for (String s : info.splitSourceDirs) splitPaths.add(s);
                }
            } catch (Exception e) {
                File backup = (File) call(act, "backupFile");
                if (backup == null || !backup.isFile()) throw e;
                apkPath = backup.getAbsolutePath();
                File dir = new File((File) call(act, "repackDir"),
                        pkg + "-original-splits");
                File[] splits = dir.listFiles(
                        (d, name) -> name.endsWith(".apk"));
                if (splits != null) {
                    Arrays.sort(splits);
                    for (File f : splits) splitPaths.add(f.getAbsolutePath());
                }
            }
            set(act, "apkPath", apkPath);
            setBool(act, "splitApk", !splitPaths.isEmpty());

            int total = 0;
            byte[] arscBytes = null;
            byte[] manifestBytes = null;
            long arscSize = -1;
            ZipFile zip = new ZipFile(apkPath);
            try {
                Enumeration<? extends ZipEntry> en = zip.entries();
                while (en.hasMoreElements()) {
                    ZipEntry ze = en.nextElement();
                    if (ze.isDirectory()) continue;
                    total++;
                    String name = ze.getName();
                    if ("resources.arsc".equals(name)) arscSize = ze.getSize();
                    if (entryRetained(fileEntries.size())) {
                        fileEntries.add(name);
                        fileSizes.put(name, ze.getSize());
                    }
                }
                manifestBytes = readExact(zip, "AndroidManifest.xml",
                        MAX_MANIFEST_BYTES);
                if (shouldSkipArsc(arscSize)) {
                    if (arscSize > MAX_ARSC_BYTES) {
                        note = "resources.arsc " + (arscSize / 1048576)
                                + "MB skipped to avoid OOM; values "
                                + "editing unavailable for this app.";
                    }
                } else {
                    arscBytes = readExact(zip, "resources.arsc",
                            MAX_ARSC_BYTES);
                }
            } finally {
                try { zip.close(); } catch (Throwable ignored) {}
            }
            if (total > fileEntries.size()) {
                note = (note.isEmpty() ? "" : note + " ")
                        + "Showing first " + fileEntries.size() + " of "
                        + total + " APK entries (memory cap).";
            }
            // Parse, then drop raw arrays: Arsc keeps its own raw
            // reference; manifestBytes/arscBytes fields are not
            // read anywhere after load.
            if (arscBytes != null) {
                try {
                    set(act, "arsc", parseArsc(arscBytes));
                } catch (Throwable t) {
                    note = (note.isEmpty() ? "" : note + " ")
                            + "resources.arsc parse skipped: "
                            + t.getClass().getSimpleName();
                    set(act, "arsc", null);
                }
                arscBytes = null;
            }
            if (manifestBytes != null) {
                set(act, "manifest", BinXml.parse(manifestBytes));
                manifestBytes = null;
            }
            set(act, "arscBytes", null);
            set(act, "manifestBytes", null);
        } catch (Throwable t) {
            // OOM included: report, never crash the process.
            error = "Could not read this app: "
                    + t.getClass().getSimpleName()
                    + (t.getMessage() == null ? "" : " " + t.getMessage());
            try {
                List fileEntries = (List) get(act, "fileEntries");
                Map fileSizes = (Map) get(act, "fileSizes");
                if (fileEntries != null) fileEntries.clear();
                if (fileSizes != null) fileSizes.clear();
                set(act, "arsc", null);
                set(act, "arscBytes", null);
                set(act, "manifestBytes", null);
            } catch (Throwable ignored) {}
        }
        lastNote = note;
        final String err = error;
        final String n = note;
        act.runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    Method m = act.getClass().getDeclaredMethod(
                            "lambda$loadApk$12", String.class);
                    m.setAccessible(true);
                    m.invoke(act, err);
                    if (err == null && !n.isEmpty()) {
                        Object status = get(act, "status");
                        if (status instanceof android.widget.TextView) {
                            android.widget.TextView tv =
                                    (android.widget.TextView) status;
                            CharSequence cur = tv.getText();
                            tv.setText((cur == null ? "" : cur + "\n") + n);
                        }
                    }
                } catch (Throwable ignored) {}
            }
        });
    }

    /** Exact-size read: no doubling stream, no second copy. */
    private static byte[] readExact(ZipFile zip, String name, long cap)
            throws Exception {
        ZipEntry ze = zip.getEntry(name);
        if (ze == null) return null;
        long size = ze.getSize();
        if (size < 0 || size > cap) return null;
        byte[] out = new byte[(int) size];
        InputStream in = zip.getInputStream(ze);
        try {
            int off = 0;
            while (off < out.length) {
                int r = in.read(out, off, out.length - off);
                if (r < 0) break;
                off += r;
            }
            if (off != out.length) {
                return Arrays.copyOf(out, off);
            }
            return out;
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
        }
    }

    private static Object parseArsc(byte[] bytes) throws Exception {
        Method m = Class.forName("app.control.launcher.Arsc")
                .getDeclaredMethod("parse", byte[].class);
        m.setAccessible(true);
        return m.invoke(null, bytes);
    }

    private static Field field(Activity act, String name) throws Exception {
        Field f = act.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Object get(Activity act, String name) throws Exception {
        return field(act, name).get(act);
    }

    private static void set(Activity act, String name, Object v)
            throws Exception {
        field(act, name).set(act, v);
    }

    private static void setBool(Activity act, String name, boolean v)
            throws Exception {
        field(act, name).setBoolean(act, v);
    }

    private static Object call(Activity act, String name) throws Exception {
        Method m = act.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        return m.invoke(act);
    }
}
