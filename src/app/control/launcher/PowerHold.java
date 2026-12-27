/* M1 provenance: exact-patch-java. Verbatim from patches/src/PowerHold.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.KeyguardManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.KeyEvent;
import android.view.View;

/**
 * 3.263 (Tim): hold power in an app ->
 * Open apps ring; hold power at home ->
 * main menu.
 *
 * Android does not deliver the power key
 * to apps: long-press power is handled by
 * the system (power menu, or assistant
 * invoke where the device is set that
 * way). Control already is a voice
 * interaction (assistant) service whose
 * session shows the ring, so the branch
 * lives there: snapshot the foreground
 * app at session onShow, then show Open
 * apps (exiting/foreground app selected)
 * in an app, main ring at home. Foreground
 * comes from the return watcher (app
 * launched from Control) or the
 * accessibility service's window events.
 * As a second road, if a device does
 * deliver KEYCODE_POWER to the
 * accessibility service, a 600ms hold is
 * observed (never consumed, so screen
 * off / power menu behaviour is left to
 * the system) and routed the same way.
 */
public final class PowerHold {

    public static final String MARKER =
            "power-hold-3.263";
    static final long HOLD_MS = 600L;

    private PowerHold() {}

    public static String marker() {
        return MARKER;
    }

    public static final String MARKER_282 =
            "power-hold-guard-3.282";

    /** 3.282 pure: a power hold only opens the
     *  ring while the display is on and unlocked
     *  (in-app/home hold). A wake/lock press --
     *  display off or keyguard locked at fire
     *  time, UP possibly never delivered -- must
     *  never open the ring over the app. */
    public static boolean powerHoldShouldFire282(
            boolean interactive,
            boolean keyguardLocked) {
        return interactive && !keyguardLocked;
    }

    private static volatile String foregroundPkg;
    private static volatile String pendingPkg;
    private static volatile boolean pendingSet;
    private static Handler handler;
    private static Runnable holdRunnable;

    /** Accessibility window-state hook. */
    public static void noteForeground(
            String pkg) {
        if (pkg != null && pkg.length() > 0) {
            foregroundPkg = pkg;
        }
    }

    public static String foregroundPackage() {
        return foregroundPkg;
    }

    /** Pure: package whose Open apps ring
     *  should open, or null for main menu
     *  (home / own package / unknown). */
    public static String decidePkg(
            String watcherPkg, String fgPkg,
            String ownPkg) {
        if (watcherPkg != null
                && watcherPkg.length() > 0
                && !watcherPkg.equals(ownPkg)) {
            return watcherPkg;
        }
        if (fgPkg == null || fgPkg.length() == 0
                || fgPkg.equals(ownPkg)
                || "com.android.systemui"
                        .equals(fgPkg)) {
            return null;
        }
        return fgPkg;
    }

    /** Assistant session onShow hook: decide
     *  before the session window itself
     *  becomes the foreground package. */
    public static void snapshotForShow() {
        try {
            pendingPkg = decidePkg(
                    AppMask.watchingPackage(),
                    foregroundPkg,
                    "app.control.launcher");
            pendingSet = true;
        } catch (Throwable ignored) {
            pendingPkg = null;
            pendingSet = true;
        }
    }

    /** Replaces the session's showAt: Open
     *  apps ring in an app (that app
     *  selected), main ring at home. */
    public static void showForSession(
            Object menu, float cx, float cy) {
        String pkg = pendingSet ? pendingPkg
                : decidePkg(
                        AppMask.watchingPackage(),
                        foregroundPkg,
                        "app.control.launcher");
        pendingSet = false;
        pendingPkg = null;
        try {
            if (menu instanceof View) {
                AppMask.recordLastExit282(
                        ((View) menu).getContext(),
                        "power-hold", pkg);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (menu == null) return;
            if (pkg != null) {
                menu.getClass().getMethod(
                        "showOpenAppsRing")
                        .invoke(menu);
                AppMask.selectExitApp(menu, pkg);
            } else {
                menu.getClass().getMethod(
                        "showAt", float.class,
                        float.class)
                        .invoke(menu, cx, cy);
            }
        } catch (Throwable ignored) {
            try {
                menu.getClass().getMethod(
                        "showAt", float.class,
                        float.class)
                        .invoke(menu, cx, cy);
            } catch (Throwable ignored2) {
            }
        }
    }

    /** Accessibility onKeyEvent hook: observe
     *  a power hold if the device delivers
     *  it; never consume the key. */
    public static void onPowerKey(
            final Context c, KeyEvent e) {
        try {
            if (c == null || e == null
                    || e.getKeyCode()
                            != KeyEvent.KEYCODE_POWER) {
                return;
            }
            if (handler == null) {
                handler = new Handler(
                        Looper.getMainLooper());
            }
            if (e.getAction()
                    == KeyEvent.ACTION_DOWN
                    && e.getRepeatCount() == 0) {
                cancelHold();
                holdRunnable = () -> {
                    // 3.282: wake/lock press guard.
                    try {
                        PowerManager pm =
                                (PowerManager) c
                                .getSystemService(
                                        Context
                                        .POWER_SERVICE);
                        KeyguardManager km =
                                (KeyguardManager) c
                                .getSystemService(
                                        Context
                                        .KEYGUARD_SERVICE);
                        if (!powerHoldShouldFire282(
                                pm != null
                                        && pm
                                        .isInteractive(),
                                km != null
                                        && km
                                        .isKeyguardLocked())) {
                            return;
                        }
                    } catch (Throwable ignored) {
                    }
                    String pkg = decidePkg(
                            AppMask
                                    .watchingPackage(),
                            foregroundPkg,
                            c.getPackageName());
                    AppMask.recordLastExit282(c,
                            "power-hold", pkg);
                    try {
                        c.startActivity(pkg != null
                                ? AppMask
                                        .openAppsRingIntent(
                                                c, pkg)
                                : AppMask
                                        .mainRingIntent(
                                                c));
                    } catch (Throwable ignored) {
                    }
                };
                handler.postDelayed(holdRunnable,
                        HOLD_MS);
            } else if (e.getAction()
                    == KeyEvent.ACTION_UP) {
                cancelHold();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void cancelHold() {
        try {
            if (handler != null
                    && holdRunnable != null) {
                handler.removeCallbacks(
                        holdRunnable);
            }
        } catch (Throwable ignored) {
        }
        holdRunnable = null;
    }
}
