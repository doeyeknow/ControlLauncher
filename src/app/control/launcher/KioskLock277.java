/* M1 provenance: exact-patch-java. Verbatim from patches/src/KioskLock277.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import java.lang.reflect.Method;

/**
 * 3.277 (Tim: lock task disables nav, status,
 * backlight, kiosk).
 *
 * Whenever Control starts lock task (kiosk display-off
 * in DisplayLockActivity, kiosk test in Device owner
 * policies):
 *  - lock-task features as device/profile owner:
 *    navigation buttons, status-bar info and
 *    notifications disabled inside lock task, but
 *    KEYGUARD and GLOBAL_ACTIONS allowed (3.281):
 *    LOCK_TASK_FEATURE_NONE also disabled the
 *    keyguard, which disarms the fingerprint/PIN
 *    road while pinned -- display stayed off even
 *    for fingerprint. Keyguard must stay armed so
 *    fingerprint touch while dark can unlock;
 *  - system bars hidden (status + navigation) with
 *    swipe-to-show transient behaviour;
 *  - window backlight to zero (screenBrightness 0).
 * stopLockTask restores bars and backlight.
 * Ceiling: setLockTaskFeatures needs device/profile
 * owner; without it Android's pinned-screen defaults
 * apply and only bars/backlight are ours to set.
 */
public final class KioskLock277 {

    public static final String MARKER =
            "kiosk-lock-task-3.277";

    private KioskLock277() {}

    /** Pure: nav/status/notifications off, keyguard
     *  + global actions (power menu) allowed so the
     *  fingerprint road stays armed in lock task. */
    public static int lockTaskFeatures() {
        return DevicePolicyManager
                .LOCK_TASK_FEATURE_KEYGUARD
                | DevicePolicyManager
                        .LOCK_TASK_FEATURE_GLOBAL_ACTIONS;
    }

    /** Pure: every lock-task feature allowed again
     *  once kiosk exits (no ALL constant in API 34). */
    public static int lockTaskFeaturesRestored() {
        return DevicePolicyManager
                .LOCK_TASK_FEATURE_SYSTEM_INFO
                | DevicePolicyManager
                        .LOCK_TASK_FEATURE_NOTIFICATIONS
                | DevicePolicyManager
                        .LOCK_TASK_FEATURE_HOME
                | DevicePolicyManager
                        .LOCK_TASK_FEATURE_OVERVIEW
                | DevicePolicyManager
                        .LOCK_TASK_FEATURE_GLOBAL_ACTIONS
                | DevicePolicyManager
                        .LOCK_TASK_FEATURE_KEYGUARD
                | DevicePolicyManager
                        .LOCK_TASK_FEATURE_BLOCK_ACTIVITY_START_IN_TASK;
    }

    /** Pure: backlight level inside kiosk lock task. */
    public static float kioskBrightness() {
        return 0f;
    }

    public static void apply(Activity activity) {
        if (activity == null) return;
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                    activity.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            if (dpm != null && Build.VERSION.SDK_INT >= 28
                    && (dpm.isDeviceOwnerApp(
                            activity.getPackageName())
                    || dpm.isProfileOwnerApp(
                            activity.getPackageName()))) {
                ComponentName admin =
                        adminComponent(activity);
                if (admin != null) {
                    dpm.setLockTaskFeatures(admin,
                            lockTaskFeatures());
                    // 3.277 (Tim: owner/profile disable
                    // keyguard? keyboard when Control
                    // lock active): do NOT disable the
                    // keyguard -- fingerprint display
                    // needs it, and disabling it is what
                    // breaks the keyboard/lock screen.
                    // Explicitly keep it enabled, and
                    // whitelist the default IME package
                    // in lock task so the keyboard can
                    // show while Control lock is active
                    // (lock task blocks non-whitelisted
                    // packages, IME included).
                    try {
                        dpm.setKeyguardDisabled(admin,
                                false);
                    } catch (Throwable ignored) {
                    }
                    whitelistIme(activity, dpm, admin);
                }
            }
        } catch (Throwable ignored) {
        }
        setBarsAndBacklight(activity, false);
    }

    private static void whitelistIme(Activity activity,
            DevicePolicyManager dpm,
            ComponentName admin) {
        try {
            String ime = android.provider.Settings.Secure
                    .getString(activity
                            .getContentResolver(),
                            android.provider.Settings
                                    .Secure
                                    .DEFAULT_INPUT_METHOD);
            if (ime == null) return;
            String imePkg = ComponentName
                    .unflattenFromString(ime) == null
                    ? ime.split("/")[0]
                    : ComponentName.unflattenFromString(ime)
                            .getPackageName();
            java.util.LinkedHashSet<String> pkgs =
                    new java.util.LinkedHashSet<>();
            try {
                String[] existing =
                        dpm.getLockTaskPackages(admin);
                if (existing != null) {
                    for (String e : existing) pkgs.add(e);
                }
            } catch (Throwable ignored) {
            }
            pkgs.add(activity.getPackageName());
            pkgs.add(imePkg);
            dpm.setLockTaskPackages(admin,
                    pkgs.toArray(new String[0]));
        } catch (Throwable ignored) {
        }
    }

    public static void restore(Activity activity) {
        if (activity == null) return;
        // 3.281: never leave lock-task features
        // restricted outside kiosk, and always give
        // bars/backlight back on exit.
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                    activity.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            if (dpm != null && Build.VERSION.SDK_INT >= 28
                    && (dpm.isDeviceOwnerApp(
                            activity.getPackageName())
                    || dpm.isProfileOwnerApp(
                            activity.getPackageName()))) {
                ComponentName admin =
                        adminComponent(activity);
                if (admin != null) {
                    dpm.setLockTaskFeatures(admin,
                            lockTaskFeaturesRestored());
                    dpm.setKeyguardDisabled(admin, false);
                }
            }
        } catch (Throwable ignored) {
        }
        setBarsAndBacklight(activity, true);
    }

    private static void setBarsAndBacklight(
            Activity activity, boolean restore) {
        try {
            Window window = activity.getWindow();
            if (window == null) return;
            WindowManager.LayoutParams attrs =
                    window.getAttributes();
            attrs.screenBrightness = restore
                    ? WindowManager.LayoutParams
                            .BRIGHTNESS_OVERRIDE_NONE
                    : kioskBrightness();
            window.setAttributes(attrs);
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller =
                        window.getInsetsController();
                if (controller != null) {
                    controller.setSystemBarsBehavior(
                            WindowInsetsController
                            .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    if (restore) {
                        controller.show(
                                WindowInsets.Type
                                        .systemBars());
                    } else {
                        controller.hide(
                                WindowInsets.Type
                                        .systemBars());
                    }
                }
            } else {
                View decor = window.getDecorView();
                decor.setSystemUiVisibility(restore
                        ? View.SYSTEM_UI_FLAG_VISIBLE
                        : View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
        } catch (Throwable ignored) {
        }
    }

    private static ComponentName adminComponent(
            Context ctx) {
        try {
            Class<?> admin = Class.forName(
                    "app.control.launcher.AdminControl");
            Method m = admin.getMethod("component",
                    Context.class);
            return (ComponentName) m.invoke(null, ctx);
        } catch (Throwable t) {
            return null;
        }
    }
}
