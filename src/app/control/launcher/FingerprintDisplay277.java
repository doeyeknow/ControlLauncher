package app.control.launcher;

import android.app.Activity;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.hardware.biometrics.BiometricManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;

/**
 * 3.277 (Tim: display off setting only on after
 * fingerprint, security tab settings), fixed
 * 3.281 (Tim: "the fingerprint lock isn't working.
 * The display just stays off" + "I want it to keep
 * the display off unless it detects the
 * fingerprint").
 *
 * Tim's exact model: display stays OFF/dark for
 * power tap, raise, double-tap, notifications,
 * charger -- any wake that is not a successful
 * fingerprint authentication goes dark again.
 * Fingerprint touch while off MUST be detected:
 * system keyguard stays secure and armed (never
 * disabled by lock-task features, keyguard
 * features, or policy), and on successful auth
 * the display lights, backlight/brightness is
 * restored at once, and it STAYS on. Failed or
 * unrecognized fingerprint stays off.
 *
 * Why 3.277 stayed off even for fingerprint:
 *  1. The SCREEN_ON watcher called lockNow()
 *     immediately whenever the keyguard was still
 *     locked. A fingerprint wake-unlock lights the
 *     display while isKeyguardLocked() can still
 *     read true during the unlock transition, so
 *     the watcher re-locked Tim's own fingerprint
 *     unlock. Power wake to keyguard was likewise
 *     killed instantly (intended dark, but the
 *     same race killed fingerprint).
 *  2. Kiosk lock task used LOCK_TASK_FEATURE_NONE,
 *     which disables the keyguard feature in lock
 *     task -- the fingerprint/PIN road is disarmed
 *     while DisplayLock is pinned (fixed in
 *     KioskLock277: KEYGUARD + GLOBAL_ACTIONS
 *     allowed, nav/status/notifications still off,
 *     features restored on exit).
 *  3. DisplayLock holds system brightness at 0
 *     (snapshot in prefs); restore only ran on
 *     enableDisplay/exit/watchdog-unlock, so a
 *     killed lock could leave backlight 0 with
 *     the display technically on but black.
 *     3.281 restores on unlock detected, user
 *     present, toggle off, update reset, and
 *     MainActivity resume while unlocked.
 *
 * 3.281 watcher: on SCREEN_ON while enabled, poll
 * the keyguard for a short grace (900ms, 75ms
 * steps). Unlock seen at any step (keyguard
 * unlocked / user present) = fingerprint success
 * road: restore brightness, never re-lock that
 * wake. Still locked after grace = unauthorized
 * wake (power/raise/charger/notification, or a
 * failed fingerprint): lockNow() back to dark.
 * Ceiling, plainly: Android may flash the
 * keyguard for up to that grace on an
 * unauthorized wake -- there is no app API to
 * keep the panel dark through a power wake while
 * still letting the fingerprint sensor wake it;
 * wake gestures/AOD/double-tap are turned off so
 * most non-fingerprint wakes never light it at
 * all. Some sensors only wake on touch when
 * system fingerprint unlock is enabled in
 * Android Settings; engage is refused unless
 * secure keyguard + biometric success verify, so
 * Tim is never left dark with no fingerprint
 * road. Hardware long-press power restart is
 * Android-level and still works; after reboot
 * the watcher only arms once Control's home
 * resumes, i.e. after his first unlock.
 *
 * Update safety: a pre-3.281 enable does NOT
 * persist. enabled() reads false until the
 * one-time reset has run, the reset forces the
 * toggle off and restores wake settings +
 * brightness, and only Tim explicitly turning
 * "Display off until fingerprint" back on (with
 * verification passing) re-engages it.
 */
public final class FingerprintDisplay277 {

    public static final String MARKER =
            "fingerprint-display-3.277";
    public static final String MARKER281 =
            "fingerprint-display-fix-3.281";
    public static final String MARKER311 =
            DisplayLockGuard311.MARKER;
    private static final String PREFS = "security277";
    private static final String KEY = "display_fp_only";
    private static final String KEY_RESET_DONE =
            "display_fp_reset_281_done";
    /** Unlock-transition grace after SCREEN_ON. */
    public static final long GRACE_MS = 900L;
    public static final long GRACE_STEP_MS = 75L;
    private static boolean watching;
    private static volatile long lastUserPresentMs;

    private FingerprintDisplay277() {}

    // ---- pure logic (harness) ----

    /**
     * Wake decision. Returns:
     *  "stay-on"  fingerprint-success road: keyguard
     *             unlocked or user present -- never
     *             re-lock this wake, restore light.
     *  "wait"     still locked but inside the
     *             unlock-transition grace: keep
     *             polling, do not lock yet (this is
     *             the race that killed fingerprint
     *             unlock in 3.277).
     *  "relock"   still locked after grace:
     *             unauthorized wake or failed
     *             fingerprint -- back to dark.
     *  "ignore"   setting off or display not lit.
     */
    public static String wakeDecision(boolean settingOn,
            boolean screenOn, boolean keyguardLocked,
            boolean userPresent, long msSinceScreenOn) {
        if (!settingOn || !screenOn) return "ignore";
        if (!keyguardLocked || userPresent) {
            return "stay-on";
        }
        if (msSinceScreenOn < GRACE_MS) return "wait";
        return "relock";
    }

    /** Back-compat pure check, new semantics:
     *  re-lock only an unauthorized wake that is
     *  still locked after the full grace. */
    public static boolean shouldRelock(boolean settingOn,
            boolean screenOn, boolean keyguardLocked) {
        return "relock".equals(wakeDecision(settingOn,
                screenOn, keyguardLocked, false,
                GRACE_MS));
    }

    /** Engage only with a proven fingerprint road:
     *  secure keyguard AND biometric can succeed.
     *  Anything else refuses, with the reason. */
    public static String engageRefusal(
            boolean keyguardSecure,
            int biometricResult) {
        return engageRefusal(keyguardSecure,
                biometricResult, true);
    }

    /** 3.286 stabilization: enforcement is
     *  DevicePolicyManager.lockNow(), which
     *  throws unless Control is an active
     *  device admin/owner. Engage must verify
     *  that too, or unauthorized wakes silently
     *  stay lit while the summary claims the
     *  fingerprint road is verified. */
    public static String engageRefusal(
            boolean keyguardSecure,
            int biometricResult,
            boolean adminActive) {
        if (!adminActive) {
            return "Control is not an active "
                    + "device admin, so it cannot "
                    + "re-lock the display after an "
                    + "unauthorized wake. Enable "
                    + "Control as device admin "
                    + "first -- refusing to engage "
                    + "a dark display it cannot "
                    + "enforce.";
        }
        if (!keyguardSecure) {
            return "Android lock screen is not secure "
                    + "-- set a PIN/password/pattern "
                    + "and fingerprint unlock in "
                    + "Android Settings first, or the "
                    + "display could stay off with no "
                    + "fingerprint road back.";
        }
        if (biometricResult
                != BiometricManager.BIOMETRIC_SUCCESS) {
            return "No fingerprint is ready (none "
                    + "enrolled, no hardware, or "
                    + "biometrics unavailable: code "
                    + biometricResult + "). Enrol a "
                    + "fingerprint in Android Settings "
                    + "first -- refusing to engage a "
                    + "dark display with no fingerprint "
                    + "road back.";
        }
        return null;
    }

    /** Update reset: a broken pre-3.281 enable
     *  never persists; explicit re-enable after
     *  the reset is the only way back on. */
    public static boolean enabledAfterUpdate(
            boolean wasEnabled, boolean resetDone,
            boolean explicitReenable) {
        if (!resetDone) return false;
        return explicitReenable && wasEnabled;
    }

    // ---- device state ----

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context ctx) {
        // 3.311: persisted enable from earlier
        // builds is inert until the 3.311 migration
        // runs and Tim explicitly re-enables in
        // Finder Settings Security.
        return DisplayLockGuard311
                .explicitEnabled311(ctx);
    }

    /** One-time update reset, called from
     *  startWatcher (MainActivity resume) and the
     *  Security tab. Forces the broken enable off,
     *  restores wake settings/keyguard features,
     *  restores held brightness if unlocked. */
    public static void maybeResetOnUpdate(Context ctx) {
        DisplayLockGuard311.maybeMigrate311(ctx);
        try {
            SharedPreferences p = prefs(ctx);
            if (p.getBoolean(KEY_RESET_DONE, false)) {
                return;
            }
            boolean wasEnabled = p.getBoolean(KEY, false);
            p.edit().putBoolean(KEY, false)
                    .putBoolean(KEY_RESET_DONE, true)
                    .apply();
            apply(ctx, false);
            restoreBrightnessFailSafe(ctx);
            if (wasEnabled) {
                Toast.makeText(ctx,
                        "Display off until fingerprint "
                                + "was reset OFF after "
                                + "the update (it was "
                                + "keeping the display "
                                + "off even for "
                                + "fingerprint). Turn it "
                                + "back on in Security "
                                + "when ready. "
                                + MARKER281,
                        Toast.LENGTH_LONG).show();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Turn the setting on/off. ON verifies the
     * fingerprint road first and refuses (stays
     * off, reason toasted) if it cannot prove
     * secure keyguard + biometric success.
     * Returns true if the requested state took.
     */
    public static boolean setEnabled(Context ctx,
                                     boolean on) {
        if (on) {
            String refusal = engageRefusal(
                    keyguardSecure(ctx),
                    biometricResult(ctx),
                    adminActive(ctx));
            if (refusal != null) {
                Toast.makeText(ctx, refusal,
                        Toast.LENGTH_LONG).show();
                return false;
            }
        }
        prefs(ctx).edit().putBoolean(KEY, on)
                .putBoolean(KEY_RESET_DONE, true)
                .apply();
        DisplayLockGuard311.noteExplicitEnable311(
                ctx, on);
        apply(ctx, on);
        if (on) {
            Toast.makeText(ctx,
                    DisplayLockGuard311
                            .warningText311(),
                    Toast.LENGTH_LONG).show();
            startWatcher(ctx);
        } else {
            restoreBrightnessFailSafe(ctx);
        }
        return true;
    }

    private static boolean keyguardSecure(Context ctx) {
        try {
            KeyguardManager km = (KeyguardManager)
                    ctx.getSystemService(
                            Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardSecure();
        } catch (Throwable t) {
            return false;
        }
    }

    private static int biometricResult(Context ctx) {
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
            // Pre-30: fingerprint manager road.
            Object fm = ctx.getSystemService(
                    Context.FINGERPRINT_SERVICE);
            if (fm != null) {
                Method hw = fm.getClass().getMethod(
                        "isHardwareDetected");
                Method enrolled = fm.getClass()
                        .getMethod(
                                "hasEnrolledFingerprints");
                if (Boolean.TRUE.equals(hw.invoke(fm))
                        && Boolean.TRUE.equals(
                                enrolled.invoke(fm))) {
                    return BiometricManager
                            .BIOMETRIC_SUCCESS;
                }
            }
        } catch (Throwable ignored) {
        }
        return BiometricManager
                .BIOMETRIC_ERROR_NO_HARDWARE;
    }

    /** 3.332 (Tim: lock screen says policy
     *  requires a PIN, fingerprint unlock
     *  blocked): clear Control's own bad
     *  device policy -- password quality /
     *  minimum length / expiration /
     *  required complexity back to none,
     *  keyguard fingerprint/face/iris
     *  features re-enabled, keyguard not
     *  disabled. Migration runs on every
     *  apply/watcher start, idempotent,
     *  never locks Tim out: PIN he already
     *  has keeps working, fingerprint
     *  unlock allowed again. Marker:
     *  fingerprint-policy-clear-3.332 */
    public static void clearBadPolicy332(Context ctx) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                    ctx.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            if (dpm == null) return;
            ComponentName admin = adminComponent(ctx);
            if (admin == null) return;
            boolean owner = dpm.isDeviceOwnerApp(
                    ctx.getPackageName())
                    || dpm.isProfileOwnerApp(
                            ctx.getPackageName())
                    || dpm.isAdminActive(admin);
            if (!owner) return;
            try {
                dpm.setPasswordQuality(admin,
                        DevicePolicyManager
                                .PASSWORD_QUALITY_UNSPECIFIED);
            } catch (Throwable ignored) {
            }
            try {
                dpm.setPasswordMinimumLength(admin, 0);
            } catch (Throwable ignored) {
            }
            try {
                dpm.setPasswordExpirationTimeout(admin, 0L);
            } catch (Throwable ignored) {
            }
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    dpm.setRequiredPasswordComplexity(
                            DevicePolicyManager
                                    .PASSWORD_COMPLEXITY_NONE);
                } catch (Throwable ignored) {
                }
            }
            try {
                int features = dpm
                        .getKeyguardDisabledFeatures(admin);
                int cleared = features
                        & ~DevicePolicyManager
                                .KEYGUARD_DISABLE_FINGERPRINT
                        & ~DevicePolicyManager
                                .KEYGUARD_DISABLE_FACE
                        & ~DevicePolicyManager
                                .KEYGUARD_DISABLE_IRIS;
                if (cleared != features) {
                    dpm.setKeyguardDisabledFeatures(
                            admin, cleared);
                }
            } catch (Throwable ignored) {
            }
            try {
                dpm.setKeyguardDisabled(admin, false);
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    public static void apply(Context ctx, boolean on) {
        clearBadPolicy332(ctx);
        // Bridge roads: kill tap/raise/always-on wake
        // so non-fingerprint wakes never light it.
        // Fingerprint sensor wake is keyguard-owned
        // and untouched by these.
        bridgeSetting(ctx, "secure", "doze_always_on",
                on ? "0" : "1");
        bridgeSetting(ctx, "secure", "wake_gesture_enabled",
                on ? "0" : "1");
        bridgeSetting(ctx, "secure", "double_tap_to_wake",
                on ? "0" : "1");
        bridgeSetting(ctx, "system", "double_tap_to_wake",
                on ? "0" : "1");
        // Owner roads: trust agents off (only
        // fingerprint/PIN opens), keyguard itself
        // explicitly ENABLED and fingerprint feature
        // never disabled -- sensor must stay armed
        // while the display is off.
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                    ctx.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            if (dpm != null && (dpm.isDeviceOwnerApp(
                    ctx.getPackageName())
                    || dpm.isProfileOwnerApp(
                            ctx.getPackageName()))) {
                ComponentName admin = adminComponent(ctx);
                if (admin != null) {
                    dpm.setKeyguardDisabled(admin, false);
                    dpm.setKeyguardDisabledFeatures(admin,
                            on ? DevicePolicyManager
                                    .KEYGUARD_DISABLE_TRUST_AGENTS
                                    | DevicePolicyManager
                                    .KEYGUARD_DISABLE_UNREDACTED_NOTIFICATIONS
                                    : DevicePolicyManager
                                    .KEYGUARD_DISABLE_FEATURES_NONE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean adminActive(Context ctx) {
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager)
                    ctx.getSystemService(
                            Context
                            .DEVICE_POLICY_SERVICE);
            if (dpm == null) return false;
            if (dpm.isDeviceOwnerApp(
                    ctx.getPackageName())
                    || dpm.isProfileOwnerApp(
                            ctx.getPackageName())) {
                return true;
            }
            ComponentName admin =
                    adminComponent(ctx);
            return admin != null
                    && dpm.isAdminActive(admin);
        } catch (Throwable t) {
            return false;
        }
    }

    private static ComponentName adminComponent(Context ctx) {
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

    private static void bridgeSetting(Context ctx,
            String namespace, String key, String value) {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Class<?> client = Class.forName(
                            "app.control.launcher."
                                    + "ShellBridgeClient");
                    Method m = client.getMethod(
                            "settingPut", Context.class,
                            String.class, String.class,
                            String.class);
                    m.invoke(null, ctx, namespace, key,
                            value);
                } catch (Throwable ignored) {
                }
            }
        }, "control-fp-display-3277").start();
    }

    /**
     * Brightness fail-safe: if DisplayLock's held-
     * brightness snapshot exists and the keyguard
     * is unlocked, restore it now. Never leaves
     * backlight 0 outside the active dark state;
     * uncertain/locked state leaves the snapshot
     * for the unlock road. Reflection because
     * DisplayLockActivity is original smali.
     */
    public static void restoreBrightnessFailSafe(
            Context ctx) {
        try {
            KeyguardManager km = (KeyguardManager)
                    ctx.getSystemService(
                            Context.KEYGUARD_SERVICE);
            if (km != null && km.isKeyguardLocked()) {
                return;
            }
            SharedPreferences p = ctx
                    .getSharedPreferences("control_prefs",
                            Context.MODE_PRIVATE);
            boolean held = p.contains(
                    "display_lock_saved_brightness_mode")
                    || p.contains(
                            "display_lock_saved_brightness")
                    || p.contains(
                    "display_lock_saved_brightness_float");
            if (!held) return;
            Class<?> dl = Class.forName(
                    "app.control.launcher"
                            + ".DisplayLockActivity");
            Method m = dl.getMethod(
                    "restoreBrightnessAfterUnlock",
                    Context.class);
            m.invoke(null, ctx.getApplicationContext());
        } catch (Throwable ignored) {
        }
    }

    /** Watcher; start from MainActivity resume and
     *  when the setting is turned on. Registered
     *  even while disabled so USER_PRESENT can run
     *  the brightness fail-safe; re-lock decisions
     *  only apply while enabled. */
    public static synchronized void startWatcher(
            Context ctx) {
        clearBadPolicy332(ctx);
        try {
            maybeResetOnUpdate(ctx);
            restoreBrightnessFailSafe(ctx);
            if (watching) return;
            watching = true;
            final Context app = ctx.getApplicationContext();
            BroadcastReceiver receiver =
                    new BroadcastReceiver() {
                @Override public void onReceive(
                        Context c, Intent intent) {
                    try {
                        String action = intent == null
                                ? null : intent.getAction();
                        if (Intent.ACTION_USER_PRESENT
                                .equals(action)) {
                            lastUserPresentMs =
                                    SystemClock
                                            .elapsedRealtime();
                            restoreBrightnessFailSafe(app);
                            return;
                        }
                        if (!Intent.ACTION_SCREEN_ON
                                .equals(action)) {
                            return;
                        }
                        if (!enabled(app)) {
                            restoreBrightnessFailSafe(app);
                            return;
                        }
                        final long wakeAt = SystemClock
                                .elapsedRealtime();
                        pollWake(app, wakeAt);
                    } catch (Throwable ignored) {
                    }
                }
            };
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            app.registerReceiver(receiver, filter);
        } catch (Throwable ignored) {
            watching = false;
        }
    }

    /** Grace poll after a wake: fingerprint success
     *  (unlocked/user-present) at any step stays on
     *  with brightness restored; still locked after
     *  grace is an unauthorized wake / failed
     *  fingerprint and goes dark again. */
    private static void pollWake(final Context app,
                                 final long wakeAt) {
        new Handler(Looper.getMainLooper()).post(
                new Runnable() {
            @Override public void run() {
                try {
                    if (!enabled(app)) return;
                    PowerManager pm = (PowerManager)
                            app.getSystemService(
                                    Context.POWER_SERVICE);
                    KeyguardManager km =
                            (KeyguardManager)
                            app.getSystemService(
                                    Context.KEYGUARD_SERVICE);
                    boolean screenOn = pm != null
                            && pm.isInteractive();
                    boolean locked = km != null
                            && km.isKeyguardLocked();
                    boolean userPresent =
                            lastUserPresentMs >= wakeAt - 500L
                            && lastUserPresentMs > 0;
                    long elapsed = SystemClock
                            .elapsedRealtime() - wakeAt;
                    String decision = wakeDecision(true,
                            screenOn, locked,
                            userPresent, elapsed);
                    if ("stay-on".equals(decision)) {
                        restoreBrightnessFailSafe(app);
                        return;
                    }
                    if ("wait".equals(decision)) {
                        new Handler(Looper
                                .getMainLooper())
                                .postDelayed(this,
                                        GRACE_STEP_MS);
                        return;
                    }
                    if ("relock".equals(decision)) {
                        DevicePolicyManager dpm =
                                (DevicePolicyManager)
                                app.getSystemService(
                                        Context
                                        .DEVICE_POLICY_SERVICE);
                        if (dpm != null) {
                            try {
                                dpm.lockNow();
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    /** Security tab row (Device admin settings). */
    public static void addSettingsRows(
            final Activity activity, LinearLayout column) {
        if (activity == null || column == null) return;
        try {
            maybeResetOnUpdate(activity);
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 32, 0, 16);
            TextView title = new TextView(activity);
            title.setText("Security");
            title.setTextSize(17f);
            row.addView(title);
            final Switch sw = new Switch(activity);
            sw.setText("Display off until fingerprint");
            sw.setChecked(enabled(activity));
            row.addView(sw);
            final TextView summary = new TextView(activity);
            summary.setTextSize(13f);
            summary.setText(summaryText(activity));
            row.addView(summary);
            final boolean[] guard = {false};
            sw.setOnCheckedChangeListener(
                    (button, checked) -> {
                        if (guard[0]) return;
                        boolean took = setEnabled(
                                activity, checked);
                        if (!took) {
                            // Refused: switch back off,
                            // reason already toasted.
                            guard[0] = true;
                            sw.setChecked(false);
                            guard[0] = false;
                        }
                        summary.setText(
                                summaryText(activity));
                        if (took) {
                            Toast.makeText(activity,
                                    checked
                                    ? "Display off until "
                                            + "fingerprint: ON"
                                    : "Display off until "
                                            + "fingerprint: OFF",
                                    Toast.LENGTH_LONG)
                                    .show();
                        }
                    });
            column.addView(row);
        } catch (Throwable ignored) {
        }
    }

    private static String summaryText(Context ctx) {
        String refusal = engageRefusal(
                keyguardSecure(ctx), biometricResult(ctx),
                adminActive(ctx));
        return "Display stays off for power tap, "
                + "raise, double-tap, notifications "
                + "and charger -- any wake that is not "
                + "a successful fingerprint goes dark "
                + "again. Fingerprint touch while off "
                + "unlocks and the display stays on; "
                + "failed fingerprint stays off. "
                + "Android may flash the lock screen "
                + "briefly (under a second) on an "
                + "unauthorized wake while Control "
                + "checks it was not your fingerprint; "
                + "tap/raise/always-on wake are turned "
                + "off so most wakes never light it. "
                + "Long-press power restart still "
                + "works. "
                + DisplayLockGuard311.escapeText311()
                + " "
                + (refusal == null
                        ? "Fingerprint road verified: "
                                + "secure lock screen + "
                                + "fingerprint ready."
                        : "Cannot engage yet: " + refusal)
                + " (" + MARKER311 + ")";
    }
}
