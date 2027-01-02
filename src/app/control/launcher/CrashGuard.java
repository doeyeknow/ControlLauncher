/* M1 provenance: exact-patch-java. Verbatim from patches/src/CrashGuard.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import android.os.Handler;
import android.os.Looper;

/**
 * Crash capture (new in 3.153, Tim: 3.152 "crashing when I
 * swipe down", exact surface/stack unknown and no device
 * log available). Static audit of every smali hook found
 * no unresolved descriptor, register or manifest defect,
 * so instead of guessing: install an uncaught-exception
 * handler from MainActivity.onCreate that writes the stack
 * trace to files/crash-guard-last.txt before delegating
 * to the previous handler, and on the next launch show it
 * in a dialog Tim can screenshot or copy. The file is
 * deleted before showing, so it appears exactly once.
 * Everything here is guarded: CrashGuard must never be
 * the thing that crashes.
 */
public final class CrashGuard {

    static final String FILE_NAME = "crash-guard-last.txt";
    private static boolean installed;
    private static boolean showScheduled;
    static final long SHOW_DELAY_MS = 6000L;

    private CrashGuard() {}

    public static synchronized void install(Context context) {
        try {
            if (installed || context == null) return;
            installed = true;
            final Context app =
                    context.getApplicationContext();
            final Thread.UncaughtExceptionHandler previous =
                    Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(
                    new Thread.UncaughtExceptionHandler() {
                        @Override
                        public void uncaughtException(
                                Thread thread, Throwable error) {
                            try {
                                write(app, thread, error);
                            } catch (Throwable ignored) {
                            }
                            if (previous != null) {
                                previous.uncaughtException(
                                        thread, error);
                            } else {
                                android.os.Process.killProcess(
                                        android.os.Process.myPid());
                                System.exit(10);
                            }
                        }
                    });
        } catch (Throwable ignored) {
        }
    }

    private static void write(Context app, Thread thread,
                              Throwable error) throws Exception {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        pw.println("Control crash " + new Date());
        pw.println("Thread: " + (thread == null
                ? "?" : thread.getName()));
        try {
            pw.println(HeapGuard347.breadcrumb());
        } catch (Throwable ignored) {
        }
        if (error != null) error.printStackTrace(pw);
        pw.flush();
        File file = new File(app.getFilesDir(), FILE_NAME);
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(sw.toString()
                    .getBytes(StandardCharsets.UTF_8));
        } finally {
            out.close();
        }
    }

    /**
     * Record a caught (non-fatal) failure in the same
     * file/format as a crash, so maybeShowLastCrash
     * surfaces it once on next launch (3.155 inspector
     * guard). Never throws.
     */
    public static void recordNonFatal(Context context,
                                      String where,
                                      Throwable error) {
        try {
            if (context == null) return;
            Context app = context.getApplicationContext();
            if (app == null) app = context;
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            pw.println("Control non-fatal failure "
                    + new Date());
            pw.println("Where: " + (where == null
                    ? "?" : where));
            if (error != null) error.printStackTrace(pw);
            pw.flush();
            File file = new File(app.getFilesDir(),
                    FILE_NAME);
            FileOutputStream out =
                    new FileOutputStream(file);
            try {
                out.write(sw.toString().getBytes(
                        StandardCharsets.UTF_8));
            } finally {
                out.close();
            }
        } catch (Throwable ignored) {
        }
    }

    /** Drop the recorded report (already shown). */
    public static void clearRecord(Context context) {
        try {
            if (context == null) return;
            Context app = context.getApplicationContext();
            if (app == null) app = context;
            //noinspection ResultOfMethodCallIgnored
            new File(app.getFilesDir(), FILE_NAME).delete();
        } catch (Throwable ignored) {
        }
    }

    /** Pure shaping for the dialog, harness-tested. */
    public static String summarize(String report) {
        if (report == null) return "";
        String text = report.trim();
        int max = 1800;
        if (text.length() > max) {
            text = text.substring(0, max) + "\n…(truncated)";
        }
        return text;
    }

    public static void maybeShowLastCrash(
            final Activity activity) {
        // 3.165: defer until home is stable; non-blocking.
        try {
            synchronized (CrashGuard.class) {
                if (showScheduled) return;
                showScheduled = true;
            }
            new Handler(Looper.getMainLooper())
                    .postDelayed(new Runnable() {
                @Override public void run() {
                    synchronized (CrashGuard.class) {
                        showScheduled = false;
                    }
                    showLastCrashNow(activity);
                }
            }, SHOW_DELAY_MS);
        } catch (Throwable ignored) {
        }
    }

    private static void showLastCrashNow(
            final Activity activity) {
        try {
            if (activity == null || activity.isFinishing()) {
                return;
            }
            File file = new File(activity.getFilesDir(),
                    FILE_NAME);
            if (!file.isFile() || file.length() == 0) return;
            byte[] bytes = new byte[(int) Math.min(
                    file.length(), 65536)];
            FileInputStream in = new FileInputStream(file);
            int read;
            try {
                read = in.read(bytes);
            } finally {
                in.close();
            }
            // Delete before showing: exactly once, and a
            // crash in the dialog cannot loop.
            //noinspection ResultOfMethodCallIgnored
            file.delete();
            if (read <= 0) return;
            String tail = StartupGuard
                    .breadcrumbTail(activity);
            final String report = summarize(new String(
                    bytes, 0, read, StandardCharsets.UTF_8)
                    + (tail.isEmpty() ? ""
                    : "\n\nStartup breadcrumbs:\n"
                    + tail));
            if (report.isEmpty()) return;
            // 3.154: outside-touch cancelable, so this
            // dialog can never sit modal over the home
            // screen blocking touch everywhere (Tim).
            AlertDialog dialog =
                    new AlertDialog.Builder(activity)
                    .setTitle("Control crashed last time")
                    .setMessage(report
                            + "\n\nScreenshot this or tap Copy"
                            + " and send it to Ziggy.")
                    .setPositiveButton("OK", null)
                    .setNeutralButton("Copy",
                            new DialogInterface
                                    .OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d,
                                        int which) {
                                    try {
                                        ClipboardManager cm =
                                                (ClipboardManager)
                                                activity
                                                .getSystemService(
                                                Context
                                                .CLIPBOARD_SERVICE);
                                        if (cm != null) {
                                            cm.setPrimaryClip(
                                                    ClipData
                                                    .newPlainText(
                                                    "Control crash",
                                                    report));
                                        }
                                    } catch (Throwable ignored) {
                                    }
                                }
                            })
                    .create();
            dialog.setCanceledOnTouchOutside(true);
            dialog.show();
        } catch (Throwable ignored) {
        }
    }
}
