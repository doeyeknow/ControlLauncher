/* M1 provenance: exact-patch-java. Verbatim from patches/src/StartupGuard.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.lang.reflect.Method;

/**
 * Safe-mode startup (3.164, Tim: crashing when loading
 * the home screen on 3.163).
 *
 * Audit: MainActivity/PagerLayout/BootReceiver smali are
 * identical 3.159 -> 3.163; every classes3 descriptor
 * referenced from the main dex resolves; CrashGuard,
 * BridgeAutoStart, MeshHotspotGuard and RingZoom entry
 * points are Throwable-guarded. The unguarded home-load
 * surface is the autostart chain that runs synchronously
 * in MainActivity.onResume / MeshInternetService.onCreate:
 * MeshInternet.reconcile (mesh share default ON since
 * 3.161, so it startForegroundService's the mesh service
 * on every resume), BridgeAutoStart, helper kick, and
 * inside the service ensureP2p/registerP2pReceiver/
 * startForeground. Any Error there (FGS type/permission,
 * VerifyError, native/wifi stack) kills the process
 * while the home screen is loading, and because mesh
 * share defaults on it repeats every launch: a crash
 * loop with no way in to turn anything off.
 *
 * Fix: defer mesh/bridge/helper autostart until after
 * the home screen has drawn, guard each step with
 * catch-Throwable + CrashGuard.recordNonFatal, and if
 * the previous launch crashed (CrashGuard file present
 * at startup) skip autostart entirely for that session
 * (safe mode) so Tim can always get in. Manual starts
 * from panels/settings are unaffected.
 */
public final class StartupGuard {

    static final long DEFER_MS = 1500L;
    // 3.165 NUCLEAR: no autostart on home load at all.
    static final boolean NUCLEAR_NO_AUTOSTART = true;
    static final String BREADCRUMB_FILE =
            "startup-breadcrumb.log";
    // ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
    static final int FGS_TYPE_SPECIAL_USE = 1 << 30;

    private static boolean safeMode;
    private static boolean noted;
    private static boolean firstDrawNoted;
    private static boolean meshPending;
    private static boolean bridgePending;
    private static boolean helperPending;

    private StartupGuard() {}

    // ---- pure logic (harness-tested) ----

    /** Safe mode iff a crash report was waiting at startup. */
    public static boolean safeModeFor(boolean crashFilePresent) {
        return crashFilePresent;
    }

    /** 3.165: autostart never runs on home load. */
    public static boolean autostartAllowed(boolean safe) {
        return !NUCLEAR_NO_AUTOSTART && !safe;
    }

    public static String breadcrumbLine(String stage,
                                        long whenMs) {
        String clean = stage == null ? "?"
                : stage.replaceAll("[\\r\\n]+", " ");
        return whenMs + " " + clean + "\n";
    }

    /** Append a startup stage marker. Never throws. */
    public static synchronized void breadcrumb(
            Context context, String stage) {
        try {
            if (context == null) return;
            Context app = context.getApplicationContext();
            if (app == null) app = context;
            File f = new File(app.getFilesDir(),
                    BREADCRUMB_FILE);
            if (f.isFile() && f.length() > 65536) {
                // keep tail only
                String tail = breadcrumbTail(app);
                FileOutputStream t = new FileOutputStream(f);
                try { t.write(tail.getBytes(
                        StandardCharsets.UTF_8)); }
                finally { t.close(); }
            }
            FileOutputStream out =
                    new FileOutputStream(f, true);
            try {
                out.write(breadcrumbLine(stage,
                        System.currentTimeMillis())
                        .getBytes(StandardCharsets.UTF_8));
            } finally { out.close(); }
        } catch (Throwable ignored) {
        }
    }

    public static String breadcrumbTail(Context context) {
        try {
            if (context == null) return "";
            Context app = context.getApplicationContext();
            if (app == null) app = context;
            File f = new File(app.getFilesDir(),
                    BREADCRUMB_FILE);
            if (!f.isFile() || f.length() == 0) return "";
            int len = (int) Math.min(f.length(), 8192);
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

    /** Coalesce repeated resume requests into one run. */
    public static boolean shouldSchedule(boolean alreadyPending) {
        return !alreadyPending;
    }

    // ---- startup note / safe mode ----

    /** Hook: MainActivity.onCreate, after CrashGuard.install. */
    public static synchronized void noteStartup(Context context) {
        try {
            if (noted || context == null) return;
            noted = true;
            breadcrumb(context,
                    "main-onCreate " + new Date());
            // 3.165: disarm debugger across update.
            try {
                if (DebugCommandReceiver
                        .isArmed(context)) {
                    DebugCommandReceiver
                            .disarm(context);
                }
            } catch (Throwable ignored) {}
            File f = new File(context.getFilesDir(),
                    CrashGuard.FILE_NAME);
            safeMode = safeModeFor(f.isFile() && f.length() > 0);
            if (safeMode) {
                Log.w("StartupGuard",
                        "previous launch crashed; safe mode: "
                        + "mesh/bridge/helper autostart "
                        + "skipped this session");
            }
        } catch (Throwable ignored) {
        }
    }

    public static synchronized void firstDraw(
            Context context) {
        if (firstDrawNoted) return;
        firstDrawNoted = true;
        breadcrumb(context, "first-draw");
        RescueGuards.noteHomeDrawn(context);
    }

    public static synchronized boolean isSafeMode() {
        return safeMode;
    }

    // ---- deferred, guarded autostart ----

    private static void post(final Runnable r) {
        try {
            new Handler(Looper.getMainLooper())
                    .postDelayed(r, DEFER_MS);
        } catch (Throwable t) {
            // No handler: run guarded inline rather than
            // dropping autostart silently.
            try { r.run(); } catch (Throwable ignored) {}
        }
    }

    private static void guard(Context c, String where,
                              Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            Log.w("StartupGuard", where + " failed: " + t);
            CrashGuard.recordNonFatal(c, where, t);
        }
    }

    /** 3.165: mesh autostart disabled on home load. */
    public static void meshReconcile(Context context) {
        breadcrumb(context, "mesh-autostart-skipped");
    }

    /** 3.165: bridge autostart disabled on home load. */
    public static void bridgeOnResume(Activity activity) {
        breadcrumb(activity, "bridge-autostart-skipped");
    }

    /** 3.165: helper autostart disabled on home load. */
    public static void helperKick(Context context) {
        breadcrumb(context, "helper-autostart-skipped");
    }

    private static void callHelper(Context app) {
        try {
            Class<?> cls = Class.forName(
                    "app.control.launcher."
                    + "PrivilegedHelperClient");
            Method m = cls.getMethod("ensureAutoStarted",
                    Context.class, String.class,
                    boolean.class, Runnable.class);
            m.invoke(null, app, "UI", false, null);
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    private static void callStatic(String cls, String name,
                                   Context ctx, boolean arg) {
        try {
            Class<?> c = Class.forName(
                    "app.control.launcher." + cls);
            Method m = c.getMethod(name,
                    Context.class, boolean.class);
            m.invoke(null, ctx, arg);
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    // ---- mesh service onCreate guards ----

    /**
     * Replaces startForeground(id, notification) in
     * MeshInternetService.onCreate. Explicit specialUse
     * type on API 34+ (manifest declares it; passing it
     * avoids InvalidForegroundServiceTypeException on
     * strict builds); any failure is recorded and the
     * service stops itself instead of killing the
     * process on the home screen.
     */
    public static void startForegroundSafe(Service service,
                                           int id,
                                           Notification n) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                service.startForeground(id, n,
                        FGS_TYPE_SPECIAL_USE);
            } else {
                service.startForeground(id, n);
            }
        } catch (Throwable t) {
            Log.w("StartupGuard",
                    "mesh startForeground failed: " + t);
            CrashGuard.recordNonFatal(service,
                    "mesh startForeground", t);
            try { service.stopSelf(); }
            catch (Throwable ignored) {}
        }
    }

    /**
     * Replaces direct ensureP2p()/registerP2pReceiver()
     * calls in MeshInternetService.onCreate.
     */
    public static void callPrivateGuarded(Object target,
                                          String method) {
        try {
            Method m = target.getClass()
                    .getDeclaredMethod(method);
            m.setAccessible(true);
            m.invoke(target);
        } catch (Throwable t) {
            Log.w("StartupGuard",
                    method + " failed: " + t);
            if (target instanceof Context) {
                CrashGuard.recordNonFatal(
                        (Context) target,
                        "mesh service " + method, t);
            }
        }
    }
}
