/* M1 provenance: exact-patch-java. Verbatim from patches/src/TaskShots.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Task screenshots (3.213, Tim): app selected
 * opens the decompiler ring menu with a
 * screenshot of the app window in the shape of
 * the icon at the centre of the ring; when an
 * app is closed/minimized its background-task
 * screenshot is stored in memory (and on disk)
 * for the decompiler menu and recents.
 *
 * Capture road: privileged helper/bridge
 * screencap (BridgeControl.screenshot, shell
 * uid) -- the only road that can capture
 * another app's window. Ceiling, honestly:
 * without the helper paired/running there is
 * no screenshot (Android blocks capturing
 * other apps; MediaProjection needs a consent
 * prompt per session and captures the whole
 * screen, accessibility takeScreenshot needs
 * the accessibility service enabled). Stored
 * shot is used then; no shot = app icon centre.
 * Secure windows (FLAG_SECURE) capture black.
 *
 * 3.266 (Tim): accessibility fallback when the
 * helper bridge is down -- RecentsKeyService
 * (already Control's accessibility service,
 * canTakeScreenshot in its xml) takeScreenshot
 * on API 30+, whole display, system rate limit
 * ~1/s. Helper still preferred.
 */
public final class TaskShots {

    private static final int MAX_MEMORY = 12;
    private static final Map<String, Bitmap>
            MEMORY = new LinkedHashMap<String,
                    Bitmap>(16, 0.75f, true) {
                @Override
                protected boolean
                        removeEldestEntry(
                                Map.Entry<String,
                                        Bitmap> e) {
                    return size() > MAX_MEMORY;
                }
            };
    private static volatile long lastCaptureMs;
    private static volatile boolean capturing;
    // 3.249: callbacks waiting on an in-flight
    // capture, and a generation invalidated when
    // the app closes so a late capture of the
    // ring never overwrites the app shot.
    private static final java.util.List<Runnable>
            PENDING = new java.util.ArrayList<>();
    private static volatile long generation;

    public static String earlyMarker() {
        return "task-shot-early-3.249";
    }

    public static String a11yMarker() {
        return "a11y-screenshot-3.266";
    }

    /** Pure: accessibility road usable? */
    public static boolean a11yUsable(
            int sdkInt, boolean serviceOn) {
        return sdkInt >= 30 && serviceOn;
    }

    /** Pure: early/periodic capture due? */
    public static boolean captureDue(
            long lastMs, long nowMs,
            long intervalMs) {
        return lastMs <= 0L
                || nowMs - lastMs >= intervalMs;
    }

    /** App is closing: discard any capture
     *  still in flight (it would photograph
     *  the ring, not the app). */
    public static void invalidatePending() {
        generation++;
    }

    private TaskShots() {
    }

    // 3.347 OOM repair: trim eviction.
    public static synchronized int cacheSize356() {
        return MEMORY.size();
    }
    public static synchronized void clearCache347() {
        MEMORY.clear();
        PENDING.clear();
    }

    /** Pure: safe file name for a package. */
    public static String fileNameFor(String pkg) {
        if (pkg == null || pkg.isEmpty()) {
            return "unknown.png";
        }
        return pkg.replaceAll(
                "[^A-Za-z0-9._-]", "_") + ".png";
    }

    /** Pure: downscale factor to max dimension. */
    public static float downscaleFor(
            int w, int h, int maxDim) {
        int m = Math.max(w, h);
        if (m <= maxDim || m <= 0) return 1f;
        return (float) maxDim / m;
    }

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(),
                "task-shots");
        d.mkdirs();
        return d;
    }

    /** Stored shot: memory first, then disk. */
    public static synchronized Bitmap get(
            Context c, String pkg) {
        if (pkg == null) return null;
        Bitmap b = MEMORY.get(pkg);
        if (b != null && !b.isRecycled()) {
            return b;
        }
        try {
            File f = new File(dir(c),
                    fileNameFor(pkg));
            if (f.isFile()) {
                b = BitmapFactory.decodeFile(
                        f.getAbsolutePath());
                if (b != null) {
                    MEMORY.put(pkg, b);
                    return b;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static synchronized void put(
            Context c, String pkg, Bitmap shot) {
        if (pkg == null || shot == null) return;
        MEMORY.put(pkg, shot);
        try {
            File f = new File(dir(c),
                    fileNameFor(pkg));
            FileOutputStream out =
                    new FileOutputStream(f);
            shot.compress(Bitmap.CompressFormat
                    .PNG, 90, out);
            out.close();
        } catch (Throwable ignored) {
        }
    }

    /**
     * Capture the foreground app window via the
     * helper bridge and store it for pkg.
     * Throttled; runs on a background thread.
     * onDone (nullable) runs on that thread.
     */
    public static void captureAsync(
            final Context context,
            final String pkg,
            final Runnable onDone) {
        if (context == null || pkg == null) {
            if (onDone != null) onDone.run();
            return;
        }
        long now = System.currentTimeMillis();
        final long gen = generation;
        synchronized (TaskShots.class) {
            if (capturing) {
                // 3.249: wait for the in-flight
                // (early) capture instead of
                // closing the app under it.
                if (onDone != null) {
                    PENDING.add(onDone);
                }
                return;
            }
            if (now - lastCaptureMs < 4000L) {
                // Recent early capture already
                // stored; safe to close now.
                if (onDone != null) {
                    new Thread(onDone).start();
                }
                return;
            }
            capturing = true;
            lastCaptureMs = now;
        }
        final Context app =
                context.getApplicationContext();
        new Thread(() -> {
            try {
                Class<?> bc = Class.forName(
                        "app.control.launcher"
                                + ".BridgeControl");
                Method m = bc.getMethod(
                        "screenshot", Context.class,
                        String.class);
                Object resp = m.invoke(null, app,
                        "UI");
                boolean ok = resp.getClass()
                        .getField("ok")
                        .getBoolean(resp);
                String data = (String) resp
                        .getClass().getField("data")
                        .get(resp);
                if (ok && data != null
                        && !data.isEmpty()) {
                    byte[] png = Base64.decode(
                            data, Base64.DEFAULT);
                    Bitmap full = BitmapFactory
                            .decodeByteArray(png, 0,
                                    png.length);
                    if (full != null) {
                        float s = downscaleFor(
                                full.getWidth(),
                                full.getHeight(),
                                720);
                        Bitmap shot = s < 1f
                                ? Bitmap
                                        .createScaledBitmap(
                                                full,
                                                Math.round(full
                                                        .getWidth()
                                                        * s),
                                                Math.round(full
                                                        .getHeight()
                                                        * s),
                                                true)
                                : full;
                        if (gen == generation) {
                            put(app, pkg, shot);
                        }
                        StartupGuard.breadcrumb(
                                app,
                                "task-shot-3.213 "
                                        + pkg);
                    }
                } else if (!captureViaAccessibility(
                        app, pkg, gen)) {
                    StartupGuard.breadcrumb(app,
                            "task-shot-3.213 no-helper"
                                    + " " + pkg);
                }
            } catch (Throwable t) {
                if (!captureViaAccessibility(
                        app, pkg, gen)) {
                    try {
                        StartupGuard.breadcrumb(app,
                                "task-shot-3.213 failed "
                                        + pkg + " " + t);
                    } catch (Throwable ignored) {
                    }
                }
            } finally {
                java.util.List<Runnable> pending;
                synchronized (TaskShots.class) {
                    capturing = false;
                    pending = new java.util
                            .ArrayList<>(PENDING);
                    PENDING.clear();
                }
                if (onDone != null) onDone.run();
                for (Runnable r : pending) {
                    try { r.run(); }
                    catch (Throwable ignored) {}
                }
            }
        }, "task-shot").start();
    }

    /**
     * 3.266 fallback: accessibility
     * takeScreenshot via RecentsKeyService.
     * Blocks the capture thread up to 3s.
     * Returns true if a shot was stored.
     */
    static boolean captureViaAccessibility(
            final Context app, final String pkg,
            final long gen) {
        try {
            if (android.os.Build.VERSION.SDK_INT
                    < 30) {
                return false;
            }
            Class<?> svc = Class.forName(
                    "app.control.launcher"
                            + ".RecentsKeyService");
            Object inst = svc.getMethod("instance")
                    .invoke(null);
            if (!a11yUsable(
                    android.os.Build.VERSION
                            .SDK_INT,
                    inst != null)) {
                return false;
            }
            final java.util.concurrent
                    .CountDownLatch latch =
                    new java.util.concurrent
                            .CountDownLatch(1);
            final boolean[] stored = {false};
            java.util.concurrent.Executor exec =
                    java.util.concurrent.Executors
                            .newSingleThreadExecutor();
            ((android.accessibilityservice
                    .AccessibilityService) inst)
                    .takeScreenshot(
                            android.view.Display
                                    .DEFAULT_DISPLAY,
                            exec,
                            new android.accessibilityservice
                                    .AccessibilityService
                                    .TakeScreenshotCallback() {
                                @Override
                                public void onSuccess(
                                        android.accessibilityservice
                                                .AccessibilityService
                                                .ScreenshotResult
                                                result) {
                                    try {
                                        Bitmap hw = Bitmap
                                                .wrapHardwareBuffer(
                                                        result.getHardwareBuffer(),
                                                        result.getColorSpace());
                                        if (hw != null) {
                                            Bitmap full = hw.copy(
                                                    Bitmap.Config
                                                            .ARGB_8888,
                                                    false);
                                            float s = downscaleFor(
                                                    full.getWidth(),
                                                    full.getHeight(),
                                                    720);
                                            Bitmap shot = s < 1f
                                                    ? Bitmap.createScaledBitmap(
                                                            full,
                                                            Math.round(full.getWidth() * s),
                                                            Math.round(full.getHeight() * s),
                                                            true)
                                                    : full;
                                            if (gen == generation) {
                                                put(app, pkg,
                                                        shot);
                                                stored[0] = true;
                                            }
                                            StartupGuard.breadcrumb(
                                                    app,
                                                    a11yMarker()
                                                            + " "
                                                            + pkg);
                                        }
                                    } catch (Throwable
                                            ignored) {
                                    } finally {
                                        try {
                                            result.getHardwareBuffer()
                                                    .close();
                                        } catch (Throwable
                                                ignored) {
                                        }
                                        latch.countDown();
                                    }
                                }

                                @Override
                                public void onFailure(
                                        int errorCode) {
                                    try {
                                        StartupGuard.breadcrumb(
                                                app,
                                                a11yMarker()
                                                        + " failed "
                                                        + errorCode
                                                        + " "
                                                        + pkg);
                                    } catch (Throwable
                                            ignored) {
                                    }
                                    latch.countDown();
                                }
                            });
            latch.await(3,
                    java.util.concurrent.TimeUnit
                            .SECONDS);
            return stored[0];
        } catch (Throwable t) {
            return false;
        }
    }
}
