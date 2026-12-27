package app.control.launcher;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.biometrics.BiometricManager;
import android.os.Build;
import android.widget.Toast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 3.311 display-disabled audit/fix.
 *
 * Exact screen: DisplayLockActivity black activity,
 * "Display disabled\nTouch the fingerprint sensor".
 * Trigger found: MainActivity and BridgeWatchdogService
 * SCREEN_ON receivers called
 * DisplayLockActivity.openFullscreenAuto whenever the
 * keyguard was locked (or armed + insecure), a
 * fingerprint was ready, app-lock was off and grip
 * display was off. That road had NO explicit
 * display-off opt-in gate: fingerprint readiness alone
 * could put the black screen over a normal wake after
 * lock/update/camera/freeform repair. The separate
 * Finder Settings Security toggle
 * (FingerprintDisplay277, security277/display_fp_only,
 * default off) only controlled the SCREEN_ON relock
 * watcher, not DisplayLockActivity auto-open.
 * Kiosk while display off also defaulted ON
 * (control_prefs/display_off_kiosk default true in
 * DisplayLock/Grip/Orientation/SettingsAdmin), so an
 * auto display lock could also pin lock task.
 *
 * 3.311 invariant: auto display lock engages only
 * after Tim explicitly enables "Display off until
 * fingerprint" in Finder Settings Security after this
 * update, with secure keyguard + fingerprint ready +
 * active admin verified. Persisted display/kiosk/grip/
 * orientation display states from earlier builds are
 * migrated OFF once. Manual Disable display button and
 * explicit grip/orientation toggles (default off,
 * migrated off) remain deliberate roads. Never engage
 * on boot/update/camera/freeform repair/home/ring
 * entry: those roads only reach auto-open, which is
 * gated here.
 */
public final class DisplayLockGuard311 {

    public static final String MARKER =
            "display-lock-guard-3.311";
    static final String PREFS_SECURITY = "security277";
    static final String KEY_EXPLICIT =
            "display_fp_only";
    static final String KEY_RESET_311 =
            "display_lock_reset_311_done";
    static final String KEY_NOTICE_311 =
            "display_lock_reset_311_notice";
    static final String KEY_LAST_TRIGGER =
            "display_lock_last_trigger_311";
    static final String KEY_LAST_TRIGGER_AT =
            "display_lock_last_trigger_at_311";
    static final String KEY_LAST_BLOCKED =
            "display_lock_last_blocked_311";
    static final String KEY_LAST_ESCAPE =
            "display_lock_last_escape_311";
    static final String KEY_LAST_ESCAPE_AT =
            "display_lock_last_escape_at_311";
    /** Auto-recover a stuck auto display lock. */
    public static final long STUCK_TIMEOUT_MS =
            120000L;

    private DisplayLockGuard311() {}

    // ---- pure logic (harness) ----

    /** Auto-open decision. Explicit post-update
     *  enable + prerequisites are all required;
     *  fingerprint readiness alone never engages. */
    public static boolean autoAllowed311(
            boolean explicitOn, boolean migrationDone,
            boolean keyguardSecure,
            boolean fingerprintReady,
            boolean adminActive, boolean appLocked) {
        return explicitOn && migrationDone
                && keyguardSecure && fingerprintReady
                && adminActive && !appLocked;
    }

    /** Persisted ON before 3.311 migrates OFF;
     *  only explicit re-enable after migration
     *  turns it back on. */
    public static boolean enabledAfterMigration311(
            boolean wasOn, boolean migrationDone,
            boolean explicitReenable) {
        if (!migrationDone) return false;
        return explicitReenable && wasOn;
    }

    /** Kiosk/grip/orientation display defaults. */
    public static boolean kioskDefault311() {
        return false;
    }

    public static boolean gripDisplayDefault311() {
        return false;
    }

    public static boolean orientationDisplayDefault311() {
        return false;
    }

    /** Stuck auto-lock auto-recovery decision. */
    public static boolean stuckExpired311(
            boolean autoMode, boolean keyguardLocked,
            long ageMs) {
        return autoMode && !keyguardLocked
                && ageMs >= STUCK_TIMEOUT_MS;
    }

    public static String escapeText311() {
        return "Escape: successful fingerprint "
                + "lights the display and it stays "
                + "on. Power/Back/Home, then Finder "
                + "Settings > Security > Turn off "
                + "display lock, or Rescue > Turn "
                + "off display lock. Long-press "
                + "power restart still works; after "
                + "reboot/update the lock stays off "
                + "until you re-enable it.";
    }

    public static String warningText311() {
        return "Warning: display stays dark for "
                + "power/raise/double-tap/"
                + "notifications/charger wakes; only "
                + "successful fingerprint lights it "
                + "and it stays on. " + escapeText311();
    }

    // ---- prefs / migration ----

    private static SharedPreferences security(
            Context ctx) {
        return ctx.getSharedPreferences(
                PREFS_SECURITY, Context.MODE_PRIVATE);
    }

    private static SharedPreferences control(
            Context ctx) {
        return ctx.getSharedPreferences(
                "control_prefs", Context.MODE_PRIVATE);
    }

    public static boolean migrationDone311(
            Context ctx) {
        try {
            return security(ctx).getBoolean(
                    KEY_RESET_311, false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Explicit post-3.311 enable state. Reading
     *  before migration is always OFF. */
    public static boolean explicitEnabled311(
            Context ctx) {
        try {
            SharedPreferences p = security(ctx);
            return p.getBoolean(KEY_RESET_311, false)
                    && p.getBoolean(KEY_EXPLICIT,
                            false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** One-time 3.311 migration: every persisted
     *  display-off/kiosk/grip/orientation display
     *  state OFF, wake settings + brightness
     *  restored, notice recorded + toasted if
     *  anything was on (kiosk default-on counts
     *  as notice-worthy only if explicitly true
     *  or another state was on). */
    public static synchronized void maybeMigrate311(
            Context ctx) {
        if (ctx == null) return;
        try {
            SharedPreferences sec = security(ctx);
            if (sec.getBoolean(KEY_RESET_311, false)) {
                return;
            }
            SharedPreferences ctl = control(ctx);
            boolean wasExplicit = sec.getBoolean(
                    KEY_EXPLICIT, false);
            boolean wasKiosk = ctl.getBoolean(
                    "display_off_kiosk", false);
            boolean wasGrip = ctl.getBoolean(
                    "grip_controls_display_on", false);
            boolean wasOrient = ctl.getBoolean(
                    "orientation_controls_display_on",
                    false);
            sec.edit().putBoolean(KEY_EXPLICIT, false)
                    .putBoolean(KEY_RESET_311, true)
                    .putString(KEY_NOTICE_311,
                            "migrated-off explicit="
                            + wasExplicit + " kiosk="
                            + wasKiosk + " grip="
                            + wasGrip + " orientation="
                            + wasOrient)
                    .apply();
            ctl.edit()
                    .putBoolean("display_off_kiosk",
                            false)
                    .putBoolean(
                            "grip_controls_display_on",
                            false)
                    .putBoolean(
                            "orientation_controls_"
                                    + "display_on",
                            false)
                    .apply();
            try {
                FingerprintDisplay277.apply(ctx, false);
            } catch (Throwable ignored) {
            }
            try {
                FingerprintDisplay277
                        .restoreBrightnessFailSafe(ctx);
            } catch (Throwable ignored) {
            }
            noteEscape311(ctx,
                    "3.311 migration off");
            if (wasExplicit || wasKiosk || wasGrip
                    || wasOrient) {
                Toast.makeText(ctx,
                        "Display lock was reset OFF "
                                + "after the update. "
                                + "Re-enable only in "
                                + "Finder Settings > "
                                + "Security if wanted. "
                                + MARKER,
                        Toast.LENGTH_LONG).show();
            }
        } catch (Throwable ignored) {
        }
    }

    /** Called by FingerprintDisplay277.setEnabled
     *  after prerequisite verification passes. */
    public static void noteExplicitEnable311(
            Context ctx, boolean on) {
        try {
            security(ctx).edit()
                    .putBoolean(KEY_RESET_311, true)
                    .putBoolean(KEY_EXPLICIT, on)
                    .apply();
            noteTrigger311(ctx, on
                    ? "explicit-enable-settings"
                    : "explicit-disable-settings");
        } catch (Throwable ignored) {
        }
    }

    public static void noteTrigger311(Context ctx,
                                      String road) {
        try {
            security(ctx).edit()
                    .putString(KEY_LAST_TRIGGER, road)
                    .putLong(KEY_LAST_TRIGGER_AT,
                            System.currentTimeMillis())
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    public static void noteBlocked311(Context ctx,
                                      String reason) {
        try {
            security(ctx).edit()
                    .putString(KEY_LAST_BLOCKED, reason)
                    .putLong(KEY_LAST_TRIGGER_AT,
                            System.currentTimeMillis())
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    public static void noteEscape311(Context ctx,
                                     String road) {
        try {
            security(ctx).edit()
                    .putString(KEY_LAST_ESCAPE, road)
                    .putLong(KEY_LAST_ESCAPE_AT,
                            System.currentTimeMillis())
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    // ---- prerequisite state ----

    public static boolean keyguardSecure311(
            Context ctx) {
        try {
            KeyguardManager km = (KeyguardManager)
                    ctx.getSystemService(
                            Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardSecure();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean keyguardLocked311(
            Context ctx) {
        try {
            KeyguardManager km = (KeyguardManager)
                    ctx.getSystemService(
                            Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardLocked();
        } catch (Throwable t) {
            return false;
        }
    }

    public static int biometricResult311(Context ctx) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                BiometricManager bm = (BiometricManager)
                        ctx.getSystemService(
                                Context.BIOMETRIC_SERVICE);
                if (bm != null) {
                    return bm.canAuthenticate(
                            BiometricManager
                                    .Authenticators
                                    .BIOMETRIC_STRONG
                            | BiometricManager
                                    .Authenticators
                                    .BIOMETRIC_WEAK);
                }
            }
        } catch (Throwable ignored) {
        }
        return BiometricManager
                .BIOMETRIC_ERROR_NO_HARDWARE;
    }

    public static boolean fingerprintReady311(
            Context ctx) {
        return biometricResult311(ctx)
                == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public static boolean adminActive311(Context ctx) {
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager)
                    ctx.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            if (dpm == null) return false;
            if (dpm.isDeviceOwnerApp(
                    ctx.getPackageName())
                    || dpm.isProfileOwnerApp(
                            ctx.getPackageName())) {
                return true;
            }
            ComponentName admin = adminComponent(ctx);
            return admin != null
                    && dpm.isAdminActive(admin);
        } catch (Throwable t) {
            return false;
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

    // ---- auto-open gate (smali hook) ----

    /** Hooked from DisplayLockActivity
     *  openFullscreen(auto=true): SCREEN_ON auto
     *  roads from MainActivity/BridgeWatchdog.
     *  Manual Disable-display/grip/orientation
     *  roads use auto=false and are deliberate. */
    public static boolean autoOpenAllowed311(
            Context ctx, String road) {
        try {
            maybeMigrate311(ctx);
            boolean explicit = explicitEnabled311(ctx);
            boolean secure = keyguardSecure311(ctx);
            boolean finger = fingerprintReady311(ctx);
            boolean admin = adminActive311(ctx);
            boolean appLocked = control(ctx)
                    .getBoolean("app_locked", false);
            boolean ok = autoAllowed311(explicit,
                    migrationDone311(ctx), secure,
                    finger, admin, appLocked);
            if (ok) {
                noteTrigger311(ctx, road);
            } else {
                noteBlocked311(ctx, road
                        + " explicit=" + explicit
                        + " secure=" + secure
                        + " fingerprint=" + finger
                        + " admin=" + admin
                        + " appLocked=" + appLocked);
                FingerprintDisplay277
                        .restoreBrightnessFailSafe(ctx);
            }
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- escape / recovery ----

    /** Turn every display-lock road off and
     *  recover: prefs off, wake settings +
     *  brightness restored, lock task stopped,
     *  live DisplayLock finished. Safe from
     *  Rescue/Security even while locked state
     *  is uncertain. Returns summary. */
    public static String turnOffDisplayLock311(
            Context ctx) {
        StringBuilder sb = new StringBuilder();
        try {
            maybeMigrate311(ctx);
            security(ctx).edit()
                    .putBoolean(KEY_EXPLICIT, false)
                    .putBoolean(KEY_RESET_311, true)
                    .apply();
            control(ctx).edit()
                    .putBoolean("display_off_kiosk",
                            false)
                    .putBoolean(
                            "grip_controls_display_on",
                            false)
                    .putBoolean(
                            "orientation_controls_"
                                    + "display_on",
                            false)
                    .apply();
            sb.append("Display lock OFF; kiosk/"
                    + "grip/orientation display OFF. ");
        } catch (Throwable t) {
            sb.append("Pref reset failed: ")
                    .append(t).append(". ");
        }
        try {
            FingerprintDisplay277.apply(ctx, false);
            FingerprintDisplay277
                    .restoreBrightnessFailSafe(ctx);
            sb.append("Wake settings + brightness "
                    + "restore attempted. ");
        } catch (Throwable ignored) {
        }
        if (ctx instanceof Activity) {
            Activity a = (Activity) ctx;
            try {
                a.stopLockTask();
                sb.append("Lock task stop attempted. ");
            } catch (Throwable ignored) {
            }
            try {
                KioskLock277.restore(a);
            } catch (Throwable ignored) {
            }
        }
        sb.append(finishLiveDisplayLock311(ctx));
        noteEscape311(ctx, "turn-off-display-lock");
        return sb.toString() + escapeText311();
    }

    private static String finishLiveDisplayLock311(
            Context ctx) {
        try {
            Class<?> dl = Class.forName(
                    "app.control.launcher"
                            + ".DisplayLockActivity");
            Field f = dl.getDeclaredField(
                    "liveInstance");
            f.setAccessible(true);
            Object live = f.get(null);
            if (live instanceof Activity) {
                final Activity a = (Activity) live;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try {
                            a.stopLockTask();
                        } catch (Throwable ignored) {
                        }
                        try {
                            KioskLock277.restore(a);
                        } catch (Throwable ignored) {
                        }
                        a.finish();
                    }
                });
                return "Live display lock finishing. ";
            }
            return "No live display lock. ";
        } catch (Throwable t) {
            return "Live display lock check failed: "
                    + t.getClass().getSimpleName()
                    + ". ";
        }
    }

    /** Unsuspend-all recovery road (existing
     *  SuspendRecovery281), named for Rescue/
     *  Security buttons. */
    public static void unsuspendAll311(
            Activity activity) {
        if (activity != null) {
            SuspendRecovery281.confirmAndRecover(
                    activity);
        }
    }

    public static String adminRemovalText311() {
        return "If Control is device/profile owner "
                + "and lock task will not exit: "
                + "Finder Settings > Device admin > "
                + "Remove device owner / deactivate "
                + "device admin, or Android Settings "
                + "> Security > Device admin apps > "
                + "Control > Deactivate. Then Rescue "
                + "> Turn off display lock + "
                + "Unsuspend all apps.";
    }

    // ---- diagnostics ----

    public static String diagnostics311(Context ctx) {
        maybeMigrate311(ctx);
        StringBuilder sb = new StringBuilder();
        sb.append("Display lock diagnostics (")
                .append(MARKER).append(")\n");
        try {
            SharedPreferences sec = security(ctx);
            SharedPreferences ctl = control(ctx);
            sb.append("explicitEnabled=")
                    .append(explicitEnabled311(ctx))
                    .append(" migrationDone=")
                    .append(migrationDone311(ctx))
                    .append(" notice=")
                    .append(sec.getString(
                            KEY_NOTICE_311, "none"))
                    .append("\n");
            sb.append("kiosk=")
                    .append(ctl.getBoolean(
                            "display_off_kiosk", false))
                    .append(" gripDisplay=")
                    .append(ctl.getBoolean(
                            "grip_controls_display_on",
                            false))
                    .append(" orientationDisplay=")
                    .append(ctl.getBoolean(
                            "orientation_controls_"
                                    + "display_on",
                            false))
                    .append("\n");
            sb.append("lastTrigger=")
                    .append(sec.getString(
                            KEY_LAST_TRIGGER, "none"))
                    .append(" at=")
                    .append(sec.getLong(
                            KEY_LAST_TRIGGER_AT, 0L))
                    .append(" lastBlocked=")
                    .append(sec.getString(
                            KEY_LAST_BLOCKED, "none"))
                    .append("\n");
            sb.append("lastEscape=")
                    .append(sec.getString(
                            KEY_LAST_ESCAPE, "none"))
                    .append(" at=")
                    .append(sec.getLong(
                            KEY_LAST_ESCAPE_AT, 0L))
                    .append("\n");
        } catch (Throwable t) {
            sb.append("prefs unreadable: ")
                    .append(t).append("\n");
        }
        sb.append("keyguardSecure=")
                .append(keyguardSecure311(ctx))
                .append(" keyguardLocked=")
                .append(keyguardLocked311(ctx))
                .append(" biometricResult=")
                .append(biometricResult311(ctx))
                .append(" fingerprintReady=")
                .append(fingerprintReady311(ctx))
                .append("\n");
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager)
                    ctx.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            sb.append("adminActive=")
                    .append(adminActive311(ctx))
                    .append(" deviceOwner=")
                    .append(dpm != null
                            && dpm.isDeviceOwnerApp(
                                    ctx.getPackageName()))
                    .append(" profileOwner=")
                    .append(dpm != null
                            && dpm.isProfileOwnerApp(
                                    ctx.getPackageName()))
                    .append("\n");
        } catch (Throwable ignored) {
        }
        try {
            ActivityManager am = (ActivityManager)
                    ctx.getSystemService(
                            Context.ACTIVITY_SERVICE);
            int mode = am == null ? -1
                    : am.getLockTaskModeState();
            sb.append("lockTaskModeState=")
                    .append(mode)
                    .append(mode == ActivityManager
                            .LOCK_TASK_MODE_NONE
                            ? " (none)"
                            : mode == ActivityManager
                                    .LOCK_TASK_MODE_LOCKED
                                    ? " (locked)"
                                    : mode == ActivityManager
                                            .LOCK_TASK_MODE_PINNED
                                            ? " (pinned)"
                                            : "")
                    .append("\n");
        } catch (Throwable ignored) {
        }
        try {
            sb.append("suspendedApps=")
                    .append(SuspendRecovery281
                            .suspendedTargets(ctx)
                            .size())
                    .append("\n");
        } catch (Throwable t) {
            sb.append("suspendedApps=unknown\n");
        }
        sb.append(escapeText311()).append("\n");
        sb.append(adminRemovalText311());
        return sb.toString();
    }
}
