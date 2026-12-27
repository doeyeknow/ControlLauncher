/* M1 provenance: exact-patch-java. Verbatim from patches/src/DataBackup.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Backup app storage+cache and restore to the cloned debuggable
 * app (3.218, Tim). Uses run-as, so the source must be the
 * debuggable copy (Android blocks reading a release app's
 * private storage — stated plainly, never faked). Backup is a
 * tar of files/databases/shared_prefs/cache/code_cache in
 * Control's external files dir; restore extracts it into the
 * .clone package via run-as.
 */
public final class DataBackup {

    private DataBackup() {}

    public static String clonePkg(String pkg) {
        if (pkg == null) return "";
        return pkg.endsWith(".clone") ? pkg : pkg + ".clone";
    }

    public static String basePkg(String pkg) {
        if (pkg == null) return "";
        return pkg.endsWith(".clone")
                ? pkg.substring(0, pkg.length() - 6) : pkg;
    }

    private static File backupFile(Activity activity, String pkg) {
        File dir = new File(activity.getExternalFilesDir(null),
                "backups");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return new File(dir, basePkg(pkg) + "-data.tar");
    }

    public static void confirmBackup(final Activity activity,
                                     final String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        new AlertDialog.Builder(activity)
                .setTitle("Backup app storage + cache")
                .setMessage("Back up files, databases, "
                        + "shared_prefs, cache and code_cache of "
                        + pkg + " via run-as?\n\nThis only works "
                        + "if " + pkg + " is the debuggable copy "
                        + "(Android blocks a release app's private "
                        + "storage). Saved to:\n"
                        + backupFile(activity, pkg).getAbsolutePath())
                .setPositiveButton("Back up", (d, w) ->
                        new Thread(() -> backup(activity, pkg),
                                "control-backup").start())
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static void confirmRestore(final Activity activity,
                                      final String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        final String clone = clonePkg(pkg);
        File file = backupFile(activity, pkg);
        new AlertDialog.Builder(activity)
                .setTitle("Restore to cloned debuggable app")
                .setMessage("Restore " + file.getName()
                        + (file.isFile()
                                ? " (" + file.length() + " bytes)"
                                : " — NO BACKUP FOUND yet")
                        + " into " + clone + " via run-as?\n\n"
                        + "Existing files in the clone with the "
                        + "same paths are overwritten. The clone "
                        + "must be installed and debuggable.")
                .setPositiveButton("Restore", (d, w) ->
                        new Thread(() -> restore(activity, pkg),
                                "control-restore").start())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void toast(Activity activity, String text) {
        activity.runOnUiThread(() -> Toast.makeText(activity, text,
                Toast.LENGTH_LONG).show());
    }

    private static void backup(Activity activity, String pkg) {
        File out = backupFile(activity, pkg);
        File tmp = new File(out.getAbsolutePath() + ".tmp");
        try {
            Process process = new ProcessBuilder("run-as", pkg,
                    "tar", "-cf", "-", "files", "databases",
                    "shared_prefs", "cache", "code_cache")
                    .redirectErrorStream(false).start();
            long total = 0;
            try (InputStream in = process.getInputStream();
                 OutputStream os = new FileOutputStream(tmp)) {
                byte[] buf = new byte[32768];
                int n;
                while ((n = in.read(buf)) > 0) {
                    os.write(buf, 0, n);
                    total += n;
                }
            }
            String err = readAll(process.getErrorStream());
            int code = process.waitFor();
            if (total < 512) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
                toast(activity, "Backup failed (" + total
                        + " bytes, exit " + code + "): "
                        + trim(err) + " — is " + pkg
                        + " debuggable?");
                return;
            }
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) throw new Exception(
                    "could not move backup into place");
            toast(activity, "Backed up " + pkg + " storage+cache: "
                    + total + " bytes → " + out.getAbsolutePath()
                    + (err.isEmpty() ? ""
                            : " (tar notes: " + trim(err) + ")"));
        } catch (Throwable t) {
            toast(activity, "Backup failed: " + t);
        }
    }

    private static void restore(Activity activity, String pkg) {
        String clone = clonePkg(pkg);
        File in = backupFile(activity, pkg);
        if (!in.isFile()) {
            toast(activity, "No backup found at "
                    + in.getAbsolutePath()
                    + " — back up first.");
            return;
        }
        try {
            Process process = new ProcessBuilder("run-as", clone,
                    "tar", "-xf", "-", "-C", ".")
                    .redirectErrorStream(false).start();
            try (InputStream is = new FileInputStream(in);
                 OutputStream os = process.getOutputStream()) {
                byte[] buf = new byte[32768];
                int n;
                while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
            }
            String err = readAll(process.getErrorStream());
            int code = process.waitFor();
            toast(activity, code == 0
                    ? "Restored backup into " + clone
                            + " (" + in.length() + " bytes). "
                            + "Force-stop the clone, then open it."
                    : "Restore exit " + code + ": " + trim(err)
                            + " — is " + clone
                            + " installed + debuggable?");
        } catch (Throwable t) {
            toast(activity, "Restore failed: " + t);
        }
    }

    private static String readAll(InputStream in) {
        try {
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8").trim();
        } catch (Throwable t) {
            return "";
        }
    }

    private static String trim(String s) {
        if (s == null) return "";
        return s.length() > 300 ? s.substring(0, 300) + "…" : s;
    }
}
