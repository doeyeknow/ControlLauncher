package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

import java.util.List;

/**
 * 3.320 camera-disabled-by-policy repair.
 *
 * Tim diagnostics 3.319: Opening camera,
 * CAMERA_DISABLED (1) "Camera disabled by
 * device policy", permission granted,
 * captures scan found=46 recents=12.
 *
 * Audit of every setCameraDisabled road:
 *  - Base HardwarePower.setComponent
 *    ("camera", true), called by the
 *    extreme hardware-power profile
 *    (manual / screen-off trigger /
 *    low-battery trigger). Restore only
 *    re-enables when the profile snapshot
 *    recorded cameraDisabled=false, so a
 *    missed restore, an active profile, or
 *    a snapshot taken while already
 *    disabled leaves the camera disabled
 *    indefinitely.
 *  - Base DeviceOwnerPoliciesActivity
 *    "Disable camera (all apps)" toggle,
 *    direct dpm.setCameraDisabled.
 *  - No patch-source road called
 *    setCameraDisabled before 3.320;
 *    kiosk/display-lock/app-suspension
 *    never touch camera policy, and
 *    Unsuspend-all recovery never cleared
 *    it. Protected-core list had no
 *    camera packages.
 *
 * Fix: camera enabled by default. One-time
 * migration forces Control's own camera
 * policy off unless Tim explicitly turns
 * on the new Security toggle (default
 * OFF). Camera entry and Unsuspend-all
 * clear Control's policy again (the
 * extreme profile can re-disable on
 * screen-off). If another admin/work
 * profile disabled it, Control cannot
 * clear that: diagnostics name the
 * active admins and the plain removal
 * steps, no fake fix.
 */
public final class CameraPolicy320 {

    public static final String MARKER =
            "camera-policy-3.320";

    static final String PREF_EXPLICIT =
            "camera_disabled_explicit_320";
    static final String PREF_MIGRATED =
            "camera_policy_migrated_320";

    /** Camera packages never suspended,
     *  hidden, or disabled by Control. */
    public static final String[]
            CAMERA_PACKAGES_320 = {
            "com.motorola.camera5",
            "com.motorola.camera3",
            "com.motorola.camera2",
            "com.android.camera2",
            "com.android.camera",
            "com.google.android.GoogleCamera",
            "com.google.android.apps.camera",
            "org.codeaurora.snapcam",
            "com.sec.android.app.camera"};

    private CameraPolicy320() {
    }

    public static boolean isCameraPackage320(
            String pkg) {
        if (pkg == null) return false;
        for (String p : CAMERA_PACKAGES_320) {
            if (p.equals(pkg)) return true;
        }
        return false;
    }

    private static SharedPreferences prefs(
            Context ctx) {
        Context app = ctx.getApplicationContext();
        if (app == null) app = ctx;
        return app.getSharedPreferences(
                "control_prefs",
                Context.MODE_PRIVATE);
    }

    private static ComponentName admin(
            Context ctx) {
        return new ComponentName(ctx,
                "app.control.launcher"
                        + ".AdminReceiver");
    }

    private static DevicePolicyManager dpm(
            Context ctx) {
        try {
            return (DevicePolicyManager)
                    ctx.getSystemService(
                            Context
                                    .DEVICE_POLICY_SERVICE);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Explicit Security toggle state,
     *  default OFF (camera enabled). */
    public static boolean enabled(Context ctx) {
        try {
            return prefs(ctx).getBoolean(
                    PREF_EXPLICIT, false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** True when Control itself can set
     *  camera policy (device/profile
     *  owner; setCameraDisabled is an
     *  owner-only policy). */
    public static boolean canClear320(
            Context ctx) {
        try {
            DevicePolicyManager d = dpm(ctx);
            return d != null
                    && (d.isDeviceOwnerApp(
                            ctx.getPackageName())
                    || d.isProfileOwnerApp(
                            ctx.getPackageName()));
        } catch (Throwable t) {
            return false;
        }
    }

    /** Camera disabled as seen through
     *  Control's admin component. */
    public static boolean disabled320(
            Context ctx) {
        try {
            DevicePolicyManager d = dpm(ctx);
            return d != null
                    && d.getCameraDisabled(
                            admin(ctx));
        } catch (Throwable t) {
            return false;
        }
    }

    /** Pure: clear Control's policy when
     *  disabled, not explicitly kept off
     *  by Tim, and Control is owner. */
    public static boolean shouldClear320(
            boolean disabled, boolean explicit,
            boolean canClear) {
        return disabled && !explicit
                && canClear;
    }

    /** Pure: Enable-camera button shows
     *  when disabled and Control can
     *  clear it (explicit toggle included:
     *  tapping Enable turns it off). */
    public static boolean showEnable320(
            boolean disabled, boolean canClear) {
        return disabled && canClear;
    }

    public static String errorLabel320() {
        return "camera disabled by "
                + "device policy";
    }

    public static String[] errorButtons320(
            boolean disabled, boolean canClear) {
        return new String[]{
                showEnable320(disabled, canClear)
                        ? "Enable camera"
                        : "Retry",
                "System camera",
                "Copy diagnostics",
                "Reset camera"};
    }

    /** Apply the explicit toggle: pref
     *  first, then policy when owner.
     *  Turning it ON disables every app's
     *  camera; the Security row is the
     *  only road that sets it, and the
     *  Camera error disc Enable button /
     *  Unsuspend-all turn it back off. */
    public static boolean setEnabled(
            Context ctx, boolean on) {
        try {
            prefs(ctx).edit()
                    .putBoolean(PREF_EXPLICIT, on)
                    .putBoolean(PREF_MIGRATED, true)
                    .apply();
            if (canClear320(ctx)) {
                DevicePolicyManager d = dpm(ctx);
                d.setCameraDisabled(admin(ctx),
                        on);
                return d.getCameraDisabled(
                        admin(ctx)) == on;
            }
            return !on;
        } catch (Throwable t) {
            return false;
        }
    }

    /** One-time migration: unless Tim
     *  explicitly set the new toggle,
     *  force camera enabled and clear
     *  Control's policy. Runs on home
     *  launch sweep and Camera entry, so
     *  an extreme-profile disable left
     *  over from before 3.320 clears
     *  without Tim hunting settings. */
    public static String migrate320(
            Context ctx) {
        try {
            SharedPreferences p = prefs(ctx);
            if (p.getBoolean(PREF_MIGRATED,
                    false)) {
                return "already";
            }
            boolean explicit = p.getBoolean(
                    PREF_EXPLICIT, false);
            p.edit().putBoolean(PREF_MIGRATED,
                    true).apply();
            if (explicit) return "explicit-kept";
            if (!disabled320(ctx)) {
                return "was-enabled";
            }
            if (!canClear320(ctx)) {
                return "disabled-not-owner";
            }
            DevicePolicyManager d = dpm(ctx);
            d.setCameraDisabled(admin(ctx),
                    false);
            return d.getCameraDisabled(admin(ctx))
                    ? "clear-failed" : "cleared";
        } catch (Throwable t) {
            return "migration-failed";
        }
    }

    /**
     * Camera-entry / recovery road: make
     * sure Control's own policy is not
     * disabling the camera. Returns a
     * short status for the timeline and
     * diagnostics. Never throws.
     */
    public static String ensureEnabled320(
            Context ctx, String reason) {
        try {
            String mig = migrate320(ctx);
            boolean disabled = disabled320(ctx);
            boolean explicit = enabled(ctx);
            boolean canClear = canClear320(ctx);
            if (!disabled) {
                return "camera policy enabled"
                        + " (" + reason + ", "
                        + mig + ")";
            }
            if (explicit) {
                return "camera disabled by "
                        + "explicit Security "
                        + "toggle (" + reason
                        + ")";
            }
            if (!shouldClear320(disabled,
                    explicit, canClear)) {
                return "camera disabled by "
                        + "device policy, Control "
                        + "not owner, cannot clear"
                        + " (" + reason + ")";
            }
            DevicePolicyManager d = dpm(ctx);
            d.setCameraDisabled(admin(ctx),
                    false);
            boolean still = d.getCameraDisabled(
                    admin(ctx));
            return still
                    ? "camera policy clear "
                            + "failed (" + reason
                            + ")"
                    : "camera policy cleared "
                            + "by Control ("
                            + reason + ")";
        } catch (Throwable t) {
            return "camera policy check "
                    + "failed: "
                    + t.getClass().getSimpleName();
        }
    }

    /** Unsuspend-all / Enable-button road:
     *  explicit toggle off + policy
     *  cleared + camera packages freed
     *  by the caller's recovery sweep. */
    public static String enableCamera320(
            Context ctx, String reason) {
        try {
            prefs(ctx).edit()
                    .putBoolean(PREF_EXPLICIT,
                            false)
                    .putBoolean(PREF_MIGRATED,
                            true)
                    .apply();
            if (!disabled320(ctx)) {
                return "camera already enabled";
            }
            if (!canClear320(ctx)) {
                return "camera disabled by "
                        + "another admin/work "
                        + "policy; Control "
                        + "cannot clear it";
            }
            DevicePolicyManager d = dpm(ctx);
            d.setCameraDisabled(admin(ctx),
                    false);
            return d.getCameraDisabled(admin(ctx))
                    ? "camera enable failed"
                    : "camera enabled (" + reason
                            + ")";
        } catch (Throwable t) {
            return "camera enable failed: "
                    + t.getClass().getSimpleName();
        }
    }

    /** Active admins, marking any whose
     *  own policy read shows camera
     *  disabled, as far as the API
     *  allows. Ceiling: Android does not
     *  guarantee naming the disabling
     *  admin to a non-owner; when the
     *  per-admin read is refused the
     *  admin is listed without a mark. */
    public static String admins320(
            Context ctx) {
        StringBuilder sb = new StringBuilder();
        try {
            DevicePolicyManager d = dpm(ctx);
            if (d == null) return "none";
            List<ComponentName> admins =
                    d.getActiveAdmins();
            if (admins == null
                    || admins.isEmpty()) {
                return "none";
            }
            for (ComponentName a : admins) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(a.flattenToShortString());
                try {
                    if (d.getCameraDisabled(a)) {
                        sb.append(" [camera "
                                + "disabled]");
                    }
                } catch (Throwable ignored) {
                    sb.append(" [policy "
                            + "unreadable]");
                }
            }
        } catch (Throwable t) {
            return "unreadable";
        }
        return sb.toString();
    }

    public static String diagnostics320(
            Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("cameraPolicy disabled=")
                .append(disabled320(ctx))
                .append(" explicitToggle=")
                .append(enabled(ctx))
                .append(" controlCanClear=")
                .append(canClear320(ctx));
        try {
            DevicePolicyManager d = dpm(ctx);
            sb.append(" deviceOwner=")
                    .append(d != null
                            && d.isDeviceOwnerApp(
                                    ctx.getPackageName()))
                    .append(" profileOwner=")
                    .append(d != null
                            && d.isProfileOwnerApp(
                                    ctx.getPackageName()))
                    .append(" adminActive=")
                    .append(d != null
                            && d.isAdminActive(
                                    admin(ctx)));
        } catch (Throwable ignored) {
        }
        sb.append("\nactiveAdmins=")
                .append(admins320(ctx))
                .append('\n');
        if (disabled320(ctx)
                && !canClear320(ctx)) {
            sb.append("camera disabled by "
                    + "another admin/work "
                    + "policy: Android Settings "
                    + "> Security > Device admin "
                    + "apps (deactivate the "
                    + "admin), or remove the "
                    + "work profile in Settings "
                    + "> Passwords & accounts. "
                    + "Control cannot clear "
                    + "another admin's policy.\n");
        }
        return sb.toString();
    }
}
