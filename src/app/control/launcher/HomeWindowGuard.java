package app.control.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.os.SystemClock;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.util.DisplayMetrics;

/**
 * 3.255 (Tim: why does the launcher go into a
 * freeform window sometimes).
 *
 * Root cause: Control's popup/floating windows
 * (InstalledApps.startFloatingWindow /
 * popupOptions / embedOptions, original design)
 * launch with ActivityOptions launch bounds +
 * windowing mode 5 (freeform). MainActivity had
 * the default task affinity (the package), so a
 * floating window launched with NEW_TASK joined
 * the launcher's own task and resized THAT task
 * to the popup bounds; closing the popup left
 * the home task freeform/shrunk. Whether it
 * happened depended on which popup path was
 * taken -- hence "sometimes".
 *
 * Fix, two layers:
 * 1. Manifest: MainActivity gets its own task
 *    affinity (app.control.launcher.home) and
 *    resizeableActivity=false, so floating
 *    windows get their own task and the home
 *    task cannot be resized into freeform.
 * 2. This guard on MainActivity.onResume: if
 *    the home activity nevertheless finds itself
 *    in a freeform/multi-window mode or with
 *    bounds well under the display (e.g. a task
 *    created before this build, or an embed
 *    launch that joined the task), relaunch
 *    itself fullscreen (windowing mode 1, full
 *    bounds, CLEAR_TOP) -- throttled so a system
 *    that ignores the request cannot loop.
 */
public final class HomeWindowGuard {

    public static final String MARKER =
            "home-window-3.255";
    public static final String PROOF_MARKER313 =
            "fullscreen-proof-3.313";
    public static final int WINDOWING_FULLSCREEN = 1;
    public static final int WINDOWING_FREEFORM = 5;

    private static long lastRelaunchMs;
    private static int lastMode = -1;
    private static boolean repaired310;
    private static int lastBoundsW310;
    private static int lastBoundsH310;
    private static boolean lastMulti310;
    private static int lastDisplayW311;
    private static int lastDisplayH311;
    private static boolean lastPip311;
    private static boolean verified311;
    private static int lastPhysicalW313;
    private static int lastPhysicalH313;
    private static int lastUsableW313;
    private static int lastUsableH313;
    private static int lastDecorW313;
    private static int lastDecorH313;
    private static String lastInsets313 = "-";
    private static String verifiedReason313 =
            "not measured";
    private static int repairAttempts311;
    private static long lastRepairAttempt311;

    /** Pure 3.310 self-repair decision:
     *  relaunch plain (NO launch bounds
     *  -- bounds themselves trigger
     *  freeform/desktop chrome on Tim's
     *  phone, screenshot 789 homescreen
     *  minimize/close) once per process
     *  when stuck; never loop. */
    public static boolean repairDecision310(
            boolean stuck, boolean multi,
            boolean alreadyRepaired) {
        return (stuck || multi)
                && !alreadyRepaired;
    }

    public static boolean launchUsesBounds310() {
        return false;
    }

    /** Pure 3.313 fullscreen proof.
     *  3.311 false positive on Tim's
     *  phone: currentWindowMetrics bounds
     *  are PHYSICAL 720x1604 while
     *  DisplayMetrics is USABLE 720x1468
     *  (status/nav insets removed), so
     *  bounds==display never verified and
     *  camera open was never attempted.
     *  Verified: not multi/PiP, mode not
     *  freeform(5) (unknown/-1 allowed),
     *  width matches physical or usable,
     *  height matches physical, usable,
     *  or lies between usable and
     *  physical (insets range). */
    public static boolean fullscreenVerified313(
            int boundsW, int boundsH,
            int physicalW, int physicalH,
            int usableW, int usableH,
            boolean multi, boolean pip,
            int windowingMode) {
        if (multi || pip
                || windowingMode
                        == WINDOWING_FREEFORM) {
            return false;
        }
        if (boundsW <= 0 || boundsH <= 0
                || physicalW <= 0
                || physicalH <= 0) {
            return false;
        }
        boolean widthOk =
                Math.abs(boundsW - physicalW) <= 2
                || (usableW > 0
                        && Math.abs(boundsW
                                - usableW) <= 2);
        int lowH = usableH > 0
                ? Math.min(usableH, physicalH)
                : physicalH;
        boolean heightOk = boundsH >= lowH - 2
                && boundsH <= physicalH + 2;
        return widthOk && heightOk;
    }

    public static String verifiedReason313(
            int boundsW, int boundsH,
            int physicalW, int physicalH,
            int usableW, int usableH,
            boolean multi, boolean pip,
            int windowingMode) {
        if (multi) return "multi-window";
        if (pip) return "picture-in-picture";
        if (windowingMode
                == WINDOWING_FREEFORM) {
            return "windowingMode=5 freeform";
        }
        if (fullscreenVerified313(boundsW,
                boundsH, physicalW, physicalH,
                usableW, usableH, multi, pip,
                windowingMode)) {
            return "bounds " + boundsW + "x"
                    + boundsH
                    + " within physical "
                    + physicalW + "x" + physicalH
                    + " / usable " + usableW
                    + "x" + usableH
                    + " insets range, multi/pip"
                    + " false, mode " + windowingMode
                    + " not freeform";
        }
        return "bounds " + boundsW + "x"
                + boundsH + " vs physical "
                + physicalW + "x" + physicalH
                + " usable " + usableW + "x"
                + usableH;
    }

    /** Pure 3.313 freeform evidence:
     *  actual mode/multi/PiP, or window
     *  materially smaller in BOTH
     *  dimensions (floating). Height-only
     *  difference is insets/search/nav/
     *  ring content, never freeform:
     *  Tim ring 0,70 720x1363 on
     *  720x1604 physical is fullscreen
     *  content, not a floating window. */
    public static boolean freeformEvidence313(
            int winW, int winH,
            int physicalW, int physicalH,
            boolean multi, boolean pip,
            int windowingMode) {
        if (multi || pip
                || windowingMode
                        == WINDOWING_FREEFORM) {
            return true;
        }
        if (winW <= 0 || winH <= 0
                || physicalW <= 0
                || physicalH <= 0) {
            return false;
        }
        return winW < physicalW * 0.85f
                && winH < physicalH * 0.85f;
    }

    /** Back-compat 3.311 signature:
     *  display arg treated as both
     *  physical and usable. */
    public static boolean fullscreenVerified311(
            int boundsW, int boundsH,
            int displayW, int displayH,
            boolean multi, boolean pip,
            int windowingMode) {
        return fullscreenVerified313(boundsW,
                boundsH, displayW, displayH,
                displayW, displayH, multi, pip,
                windowingMode);
    }

    public static String manualSteps311() {
        return "Tap maximize square, or X "
                + "close freeform window, then "
                + "Home; reopen Camera. Reboot "
                + "if minimize/close chrome stays.";
    }

    public static boolean verified313() {
        return verified311;
    }

    public static String diagnostics313() {
        return PROOF_MARKER313
                + " verified=" + verified311
                + " reason=" + verifiedReason313
                + " mode=" + lastMode
                + " windowBounds="
                + lastBoundsW310 + "x"
                + lastBoundsH310
                + " physicalDisplay="
                + lastPhysicalW313 + "x"
                + lastPhysicalH313
                + " usableDisplay="
                + lastUsableW313 + "x"
                + lastUsableH313
                + " decorBounds=" + lastDecorW313
                + "x" + lastDecorH313
                + " insets=" + lastInsets313
                + " multiWindow=" + lastMulti310
                + " pip=" + lastPip311
                + " repairAttempts="
                + repairAttempts311
                + " repaired310=" + repaired310;
    }

    public static String diagnostics311() {
        return "fullscreenProof311 verified="
                + verified311
                + " mode=" + lastMode
                + " bounds=" + lastBoundsW310
                + "x" + lastBoundsH310
                + " display=" + lastDisplayW311
                + "x" + lastDisplayH311
                + " multiWindow=" + lastMulti310
                + " pip=" + lastPip311
                + " repairAttempts="
                + repairAttempts311
                + " repaired310=" + repaired310
                + " " + diagnostics313();
    }

    /** Measure every metric source and
     *  update proof state. Sources:
     *  windowBounds=currentWindowMetrics
     *  (physical), physicalDisplay=
     *  maximumWindowMetrics, usable=
     *  DisplayMetrics, decor=decorView,
     *  insets=status+nav ignoring
     *  visibility. Returns verified. */
    static boolean measure313(Activity a) {
        int mode = windowingMode(a);
        Rect bounds = null;
        Rect physical = null;
        String insets = "-";
        try {
            WindowManager wm = a.getWindowManager();
            bounds = wm.getCurrentWindowMetrics()
                    .getBounds();
            physical = wm
                    .getMaximumWindowMetrics()
                    .getBounds();
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets ins = wm
                        .getCurrentWindowMetrics()
                        .getWindowInsets()
                        .getInsetsIgnoringVisibility(
                                WindowInsets.Type
                                        .statusBars()
                                | WindowInsets.Type
                                        .navigationBars());
                insets = "l" + ins.left + " t"
                        + ins.top + " r"
                        + ins.right + " b"
                        + ins.bottom;
            }
        } catch (Throwable ignored) {
        }
        DisplayMetrics dm = a.getResources()
                .getDisplayMetrics();
        int bw = bounds != null ? bounds.width() : 0;
        int bh = bounds != null
                ? bounds.height() : 0;
        int pw = physical != null
                && physical.width() > 0
                ? physical.width()
                : Math.max(bw, dm.widthPixels);
        int ph = physical != null
                && physical.height() > 0
                ? physical.height()
                : Math.max(bh, dm.heightPixels);
        boolean multi = false;
        boolean pip = false;
        try {
            multi = a.isInMultiWindowMode();
            pip = a.isInPictureInPictureMode();
        } catch (Throwable ignored) {
        }
        int decorW = 0;
        int decorH = 0;
        try {
            if (a.getWindow() != null
                    && a.getWindow()
                            .getDecorView() != null) {
                decorW = a.getWindow()
                        .getDecorView().getWidth();
                decorH = a.getWindow()
                        .getDecorView().getHeight();
            }
        } catch (Throwable ignored) {
        }
        lastMode = mode;
        lastBoundsW310 = bw;
        lastBoundsH310 = bh;
        lastPhysicalW313 = pw;
        lastPhysicalH313 = ph;
        lastUsableW313 = dm.widthPixels;
        lastUsableH313 = dm.heightPixels;
        lastDisplayW311 = dm.widthPixels;
        lastDisplayH311 = dm.heightPixels;
        lastDecorW313 = decorW;
        lastDecorH313 = decorH;
        lastInsets313 = insets;
        lastMulti310 = multi;
        lastPip311 = pip;
        verified311 = fullscreenVerified313(bw, bh,
                pw, ph, dm.widthPixels,
                dm.heightPixels, multi, pip, mode);
        verifiedReason313 = verifiedReason313(bw,
                bh, pw, ph, dm.widthPixels,
                dm.heightPixels, multi, pip, mode);
        return verified311;
    }

    /** 3.311 repair completion road:
     *  verify first; if not fullscreen,
     *  plain home relaunch (no bounds/
     *  options, CLEAR_TOP|SINGLE_TOP),
     *  throttled, max 3 attempts, then
     *  manual steps. Returns verified. */
    public static boolean repair311(Activity a) {
        try {
            if (a == null) return false;
            if (measure313(a)) {
                repairAttempts311 = 0;
                repaired310 = false;
                return true;
            }
            // Only actual freeform evidence
            // repairs; unverified metrics
            // alone (unknown bounds/mode)
            // never relaunch or block.
            if (!freeformEvidence313(
                    lastBoundsW310,
                    lastBoundsH310,
                    lastPhysicalW313,
                    lastPhysicalH313,
                    lastMulti310, lastPip311,
                    lastMode)) {
                return false;
            }
            long now = SystemClock.uptimeMillis();
            if (repairAttempts311 >= 3
                    || now - lastRepairAttempt311
                            < 5000L) {
                return false;
            }
            lastRepairAttempt311 = now;
            repairAttempts311++;
            repaired310 = true;
            StartupGuard.breadcrumb(a,
                    MARKER + " repair313 attempt="
                            + repairAttempts311
                            + " " + diagnostics313());
            Intent i = new Intent(a, a.getClass());
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            i.putExtra("control.home_repair311",
                    true);
            a.startActivity(i);
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String diagnostics310() {
        return "launcherTask mode=" + lastMode
                + " bounds=" + lastBoundsW310
                + "x" + lastBoundsH310
                + " multiWindow=" + lastMulti310
                + " repaired310=" + repaired310;
    }

    private HomeWindowGuard() {}

    public static String marker() {
        return MARKER;
    }

    /** Pure: does this windowing mode / bounds
     *  mean the launcher is stuck in a window
     *  instead of fullscreen home? */
    public static boolean stuckInWindow(
            int windowingMode,
            int boundsW, int boundsH,
            int displayW, int displayH) {
        if (windowingMode == WINDOWING_FREEFORM) {
            return true;
        }
        if (displayW <= 0 || displayH <= 0
                || boundsW <= 0 || boundsH <= 0) {
            return false;
        }
        // 3.313: materially smaller in
        // BOTH dimensions = floating popup
        // task. Height-only difference is
        // insets/search/nav/ring content
        // (Tim ring 720x1363 on 720x1604
        // physical), never freeform.
        return boundsW < displayW * 0.85f
                && boundsH < displayH * 0.85f;
    }

    /** Pure: relaunch throttle. */
    public static boolean relaunchAllowed(
            long nowMs, long lastMs) {
        return lastMs <= 0L
                || nowMs - lastMs >= 5000L;
    }

    /** Windowing mode via Configuration
     *  reflection (hidden API, best effort);
     *  -1 unknown. */
    static int windowingMode(Activity a) {
        try {
            Configuration c = a.getResources()
                    .getConfiguration();
            Object wc = c.getClass()
                    .getField("windowConfiguration")
                    .get(c);
            Object mode = wc.getClass()
                    .getMethod("getWindowingMode")
                    .invoke(wc);
            return mode instanceof Number
                    ? ((Number) mode).intValue()
                    : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Camera-entry repair road: same
     *  once-per-process plain relaunch,
     *  no bounds. */
    public static void repairIfStuck310(
            Activity a) {
        onResume(a);
    }

    /** MainActivity.onResume hook. Never throws. */
    public static void onResume(Activity a) {
        try {
            if (a == null) return;
            // 3.313: camera re-enters via
            // RingZoom noteRing when parent
            // 15 is open again; no host
            // resume road.
            boolean verified = measure313(a);
            int mode = lastMode;
            int bw = lastBoundsW310;
            int bh = lastBoundsH310;
            StartupGuard.breadcrumb(a,
                    MARKER + " mode=" + mode
                            + " bounds=" + bw
                            + "x" + bh
                            + " physical="
                            + lastPhysicalW313
                            + "x" + lastPhysicalH313
                            + " usable="
                            + lastUsableW313
                            + "x" + lastUsableH313
                            + " verified="
                            + verified);
            if (verified) {
                repairAttempts311 = 0;
                repaired310 = false;
                return;
            }
            boolean stuck = freeformEvidence313(
                    bw, bh, lastPhysicalW313,
                    lastPhysicalH313, lastMulti310,
                    lastPip311, mode);
            if (!stuck) {
                return;
            }
            repair311(a);
        } catch (Throwable ignored) {
        }
    }
}
