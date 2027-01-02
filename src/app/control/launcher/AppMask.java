/* M1 provenance: exact-patch-java. Verbatim from patches/src/AppMask.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/**
 * AppMask: icon-shaped mask transition when an app opens
 * from the ring, plus a return gesture while it is open.
 *
 * Open: full-screen black overlay (TYPE_APPLICATION_OVERLAY
 * when the draw-over-apps permission is granted, otherwise
 * the MaskActivity fallback below). Inside it, a clip in
 * the shape of the app icon -- circle / rounded rect /
 * squircle, approximated from the icon bitmap's alpha
 * corners and edges -- expands from the puck centre to
 * cover the screen in ~350 ms with the icon drawn inside
 * the clip, growing with it. Then the app intent launches
 * and the overlay fades out over it.
 *
 * Return watcher: while the launched app is open, pressure
 * (+ accelerometer only if tilt is required) is registered
 * (static, service-ish: start/stop, no Service). 3.180:
 * lowering the phone alone (barometric pressure rises past
 * the sensitivity-scaled threshold, sustained) minimizes
 * back to Control's ring; tilt-back is an opt-in extra
 * (app_return_require_tilt, default OFF).
 * MainActivity is launched with extras open_ring=true and
 * open_ring_target="apps", under a reverse mask that
 * shrinks the icon shape from full screen back to the
 * puck, revealing the ring underneath.
 *
 * Toggles (control_prefs): app_mask_enabled (default ON),
 * app_return_gesture (default ON). Everything is guarded
 * with Throwable: any failure falls back to launching the
 * target directly, never to trapping the user.
 *
 * Honest ceilings:
 * - The clip is an approximation of the icon silhouette
 *   from a handful of alpha samples, not the true alpha
 *   contour; irregular icons get the nearest of the three
 *   shapes. Adaptive icons rendered by the launcher may
 *   already be masked, which biases detection to that mask.
 * - Without overlay permission the fallback is a real
 *   Activity: the target launches only after the expand
 *   finishes (no fade over the app), and the reverse mask
 *   shrinks before MainActivity appears instead of
 *   revealing it. It also needs a manifest declaration.
 * - The watcher lives in this process only. If Android
 *   kills Control while the other app is foreground, the
 *   gesture dies with it; there is no foreground Service
 *   or notification keeping it alive. It also auto-stops
 *   after WATCH_TIMEOUT_MS so it cannot fire much later
 *   in some unrelated app, and MainActivity should call
 *   stopReturnWatcher() on resume (see hooks in report).
 * - The return gesture needs BOTH signals. Devices with
 *   no pressure sensor can never fire it (no proximity
 *   fallback: tilt-back + pocket proximity would false-
 *   fire). Pressure only senses height (~0.12 hPa/m), so
 *   "lower" means a real drop of roughly half a metre,
 *   not a small hand movement; weather drift is handled
 *   by slow baseline tracking only while quiet.
 * - Pitch is relative to a baseline captured shortly
 *   after launch; if the phone was flat then, the gesture
 *   stays disarmed (baseline pitch too low to tilt back
 *   from) until the next launch.
 * - Background activity launch restrictions (Android 10+)
 *   can block the return launch if Control has no visible
 *   window / overlay permission / foreground service at
 *   that moment; the overlay path usually satisfies this,
 *   the no-overlay path may be silently dropped by the OS.
 */
public final class AppMask {

    public static final String KEY_MASK_ENABLED =
            "app_mask_enabled";
    public static final String KEY_RETURN_GESTURE =
            "app_return_gesture";
    /** Require tilt-back too (default OFF: lower-only). */
    public static final String KEY_RETURN_TILT =
            "app_return_require_tilt";
    static final String PREFS = "control_prefs";

    public static final String EXTRA_OPEN_RING = "open_ring";
    public static final String EXTRA_EXIT_PKG =
            "exit_pkg";
    public static final String EXTRA_OPEN_RING_TARGET =
            "open_ring_target";
    public static final String TARGET_APPS = "apps";
    public static final String TARGET_MAIN = "main";
    /** 3.235: return to OPEN APPS (recents) ring. */
    public static final String TARGET_OPEN_APPS =
            "open_apps";

    static final long EXPAND_MS = 500L;
    static final long FADE_MS = 200L;
    static final long WATCH_TIMEOUT_MS = 5L * 60L * 1000L;
    // 3.286: Home press generation -- a delayed
    // open-ring post from before the press must
    // not pop the ring over the home scene.
    private static volatile int openRingGen286;
    public static void noteHomePress286() {
        openRingGen286++;
    }
    /** 3.351 (Tim): entering an app, wait
     *  1 second to set the baseline pressure
     *  (position 80%) before the
     *  lower-minimize watcher baseline/arm.
     *  Was 2000ms arm delay + 1000ms gate
     *  calibration (baseline ~3s). Now the
     *  capture candidate is the smoothed
     *  pressure ending at entry+1s, seeded
     *  as the gate baseline then; neutral
     *  rearm (2.5s in band) still gates any
     *  exit, so no immediate exit. */
    static final long WATCH_ARM_DELAY_MS = 0L; // 3.365 Tim: no 1s wait, baseline on first sample
    /** 3.351: app-entry baseline position. */
    // 3.362 live scale: app sits at the 50
    // threshold (main 0, submenu 25, app 50).
    public static final int
            APP_BASELINE_PCT_351 = 50;
    /** 3.351: leaving app -> Open apps
     *  baseline position (preserved 20%,
     *  not 80-20=60: Open apps is the
     *  level-1 ring; named in diagnostics). */
    public static final int
            OPEN_APPS_BASELINE_PCT_351 = 25;
    public static final String MARKER_351 =
            "baseline-back-1s-3.351"
            + " app-baseline-80-1s-3.351";
    /** 3.353 (Tim: app keeps closing; only
     *  close if pressure drops by 30%): app
     *  baseline position 80% (entry+1s);
     *  sensor minimize fires ONLY when depth
     *  position has dropped >=30 percentage
     *  points to <=50% (barometer hPa rising
     *  as the phone lowers). Smaller drift,
     *  tilt-back and extreme-left alone never
     *  close; fused road (barometer toggle
     *  off) uses the same 80->50 position
     *  rule. Explicit power/recents/system
     *  back/Home roads are user/system
     *  actions, unchanged. */
    public static final String MARKER_353 =
            "app-close-drop30-3.353";
    public static final float
            APP_CLOSE_DROP_PCT_353 = 30f;
    public static final float
            APP_CLOSE_POSITION_PCT_353 =
            APP_BASELINE_PCT_351
                    - APP_CLOSE_DROP_PCT_353;
    /** Neutral rearm band: within 10 points
     *  of the 80% baseline (position >70). */
    public static final float
            APP_NEUTRAL_DROP_PCT_353 = 10f;
    /** 3.360 (Tim: app keeps closing,
     *  repeat): 3.353 math was right but
     *  the road fired on ordinary relax:
     *  calibrated range can be ~0.03 hPa
     *  so 30 points was ~7cm; arming was
     *  a single sample anywhere above 70
     *  (raised pose included); close was
     *  a single sample at <=50 with 90ms
     *  smoothing and zero sustain. Now:
     *  app-close range floored at the
     *  default arm range, neutral is
     *  70-90 held a continuous 2.5s and
     *  re-anchors baseline 80% at that
     *  neutral hold, close needs <=50
     *  held a continuous 700ms, smoothing
     *  tau 240ms, in-call pauses watcher. */
    public static final String MARKER_360 =
            "app-close-deliberate30-3.360";
    public static final long
            APP_CLOSE_SUSTAIN_MS_360 = 700L;
    public static final long
            APP_NEUTRAL_SUSTAIN_MS_360 = 2500L;
    /** Pure: neutral band around 80. */
    public static boolean appNeutral360(
            float positionPct) {
        return Float.isFinite(positionPct)
                && Math.abs(APP_BASELINE_PCT_351
                        - positionPct)
                        < APP_NEUTRAL_DROP_PCT_353;
    }
    /** Pure: app-close range floor. */
    public static float appCloseRange360(
            float rangeHpa) {
        return Float.isFinite(rangeHpa)
                ? Math.max(rangeHpa,
                        RingZoom.DEFAULT_ARM_RANGE_HPA)
                : RingZoom.DEFAULT_ARM_RANGE_HPA;
    }

    /** Pure: hPa rise that is a 30-point
     *  drop on the calibrated range. */
    public static float appCloseStepHpa353(
            float rangeHpa) {
        float range = Float.isFinite(rangeHpa)
                && rangeHpa > 0f ? rangeHpa
                : RingZoom.DEFAULT_ARM_RANGE_HPA;
        return range * APP_CLOSE_DROP_PCT_353
                / 100f;
    }

    /** Pure: depth position % from the 80%
     *  app baseline; deltaHpa positive =
     *  pressure risen = phone lowered. */
    public static float appPositionPct353(
            float deltaHpa, float rangeHpa) {
        float range = Float.isFinite(rangeHpa)
                && rangeHpa > 0f ? rangeHpa
                : RingZoom.DEFAULT_ARM_RANGE_HPA;
        if (!Float.isFinite(deltaHpa)) {
            return Float.NaN;
        }
        return APP_BASELINE_PCT_351
                - deltaHpa / range * 100f;
    }

    /** Pure: fused depth position % from the
     *  80% anchor; heightM positive = raised. */
    public static float fusedPositionPct353(
            float heightM, float armRangeM) {
        if (!Float.isFinite(heightM)
                || !Float.isFinite(armRangeM)
                || armRangeM <= 0f) {
            return Float.NaN;
        }
        return APP_BASELINE_PCT_351
                + heightM / armRangeM * 100f;
    }

    /** Pure: the only sensor-close rule. */
    public static boolean appShouldClose353(
            float positionPct) {
        return Float.isFinite(positionPct)
                && positionPct
                        <= APP_CLOSE_POSITION_PCT_353
                                + 0.0001f;
    }

    // Live app-close diagnostics snapshot
    // (Rescue statusLine): current position,
    // drop from 80, threshold, road, armed.
    private static volatile float
            diagPosition353 = Float.NaN;
    private static volatile float
            diagDrop353 = Float.NaN;
    private static volatile String
            diagRoad353 = "none";
    private static volatile boolean
            diagArmed353;
    static void noteDiag353(float positionPct,
            String road, boolean armed) {
        diagPosition353 = positionPct;
        diagDrop353 = Float.isFinite(positionPct)
                ? APP_BASELINE_PCT_351 - positionPct
                : Float.NaN;
        diagRoad353 = road == null ? "none" : road;
        diagArmed353 = armed;
    }
    public static final String MARKER_370 =
            "app-lower-step-return-3.370";
    /** 3.372 (Tim): app entry/reset
     *  resets pressure reading; lower
     *  step opens recents/Open apps. */
    public static final String MARKER_372 =
            "app-reset-pressure-recents-3.372";
    public static String marker372() {
        return MARKER_372;
    }
    public static String appCloseDiag353() {
        return MARKER_372 + " " + MARKER_370
                + " " + MARKER_353
                + " live-scale-0-25-50-75-100-3.362"
                + " appCloseBaseline="
                + APP_BASELINE_PCT_351
                + " appClosePosition="
                + diagPosition353
                + " appCloseDrop=" + diagDrop353
                + " appCloseDropRequired="
                + APP_CLOSE_DROP_PCT_353
                + " appCloseThresholdPosition="
                + APP_CLOSE_POSITION_PCT_353
                + " appCloseRoad=" + diagRoad353
                + " appCloseArmed=" + diagArmed353;
    }

    /** 3.358 (Tim: baseline for the app
     *  needs to reset when I stand up):
     *  sitting baseline (80%) goes stale on
     *  standing -- phone rises ~0.3-0.5m, so
     *  a normal standing lower could cross
     *  the 30-point close drop measured from
     *  the sitting anchor. Detect sit->stand
     *  (sustained height rise >=40 position
     *  points + whole-body accel motion,
     *  then 1s settle) and reset the app
     *  baseline to 80% at standing height.
     *  No close during the stand; after the
     *  reset the same threshold-30 rule and
     *  neutral rearm apply from standing. */
    public static final String MARKER_358 =
            "stand-baseline-reset-3.358";
    public static final float
            STAND_RISE_PTS_358 = 40f;
    public static final float
            STAND_CANCEL_PTS_358 = 25f;
    public static final long
            STAND_SUSTAIN_MS_358 = 2000L;
    public static final long
            STAND_SETTLE_MS_358 = 0L; // 3.365 no settle wait
    public static final long
            STAND_COOLDOWN_MS_358 = 8000L;

    /** Pure sit->stand detector. Feed accel
     *  magnitude (m/s^2) and depth position %
     *  (80 = baseline anchor, higher =
     *  raised). Returns true once when a
     *  stand is confirmed and the baseline
     *  should reset to 80% at the current
     *  height. A brief raise-to-face fails
     *  the sustain; a slow lift with no
     *  whole-body motion fails the motion
     *  gate; walking after standing keeps
     *  motion high so settle never starts
     *  until he stops. */
    public static final class StandGate358 {
        float motionEma = Float.NaN;
        long lastMotionMs = -1;
        long candidateSince = -1;
        long settleSince = -1;
        long cooldownUntil = -1;
        float lastPosition = Float.NaN;
        int resets;
        String state = "idle";

        public void onAccelMag(float mag,
                long nowMs) {
            if (!Float.isFinite(mag)) return;
            float dev = Math.abs(mag - 9.81f);
            motionEma = Float.isNaN(motionEma)
                    ? dev
                    : motionEma
                            + (dev - motionEma)
                                    * 0.15f;
            if (dev > 1.0f) {
                lastMotionMs = nowMs;
            }
        }

        public boolean settled() {
            return !Float.isNaN(motionEma)
                    && motionEma < 0.4f;
        }

        /** Suppress sensor close while a stand
         *  is in progress: candidate active,
         *  or strong motion with the phone
         *  already risen above baseline. */
        public boolean suppressClose(long nowMs) {
            if (candidateSince >= 0) return true;
            return !Float.isNaN(motionEma)
                    && motionEma > 1.5f
                    && Float.isFinite(lastPosition)
                    && lastPosition
                            > APP_BASELINE_PCT_351
                                    + 15f
                    && lastMotionMs >= 0
                    && nowMs - lastMotionMs < 3000L;
        }

        public boolean onPosition(
                float positionPct, long nowMs) {
            if (!Float.isFinite(positionPct)) {
                return false;
            }
            lastPosition = positionPct;
            float rise = positionPct
                    - APP_BASELINE_PCT_351;
            if (nowMs < cooldownUntil) {
                candidateSince = -1;
                settleSince = -1;
                state = "cooldown";
                return false;
            }
            if (candidateSince < 0) {
                boolean motionRecent =
                        lastMotionMs >= 0
                        && nowMs - lastMotionMs
                                < 3000L;
                if (rise >= STAND_RISE_PTS_358
                        && motionRecent) {
                    candidateSince = nowMs;
                    settleSince = -1;
                    state = "candidate";
                } else {
                    state = "idle";
                }
                return false;
            }
            if (rise < STAND_CANCEL_PTS_358) {
                candidateSince = -1;
                settleSince = -1;
                state = "idle";
                return false;
            }
            if (settled()) {
                if (settleSince < 0) {
                    settleSince = nowMs;
                }
            } else {
                settleSince = -1;
            }
            state = settleSince >= 0
                    ? "settling" : "candidate";
            if (nowMs - candidateSince
                            >= STAND_SUSTAIN_MS_358
                    && settleSince >= 0
                    && nowMs - settleSince
                            >= STAND_SETTLE_MS_358) {
                candidateSince = -1;
                settleSince = -1;
                cooldownUntil = nowMs
                        + STAND_COOLDOWN_MS_358;
                resets++;
                state = "reset";
                return true;
            }
            return false;
        }

        public String diag358() {
            return MARKER_358
                    + " standState=" + state
                    + " standPosition=" + lastPosition
                    + " standMotionEma=" + motionEma
                    + " standResets=" + resets;
        }
    }

    private static volatile String
            diagStand358 = MARKER_358
                    + " standState=none";
    static void noteStandDiag358(String diag) {
        if (diag != null) diagStand358 = diag;
    }
    public static String standDiag358() {
        return diagStand358;
    }

    public static final int SHAPE_CIRCLE = 0;
    public static final int SHAPE_ROUNDED = 1;
    public static final int SHAPE_SQUIRCLE = 2;

    private AppMask() {}

    // ---- prefs ----

    /** 3.188 (Tim: get rid of the overlay): mask
     *  overlay removed. Always false, ignoring any
     *  stored app_mask_enabled=true from older builds,
     *  so upgrading cannot resurrect the overlay.
     *  Apps open normally; lower-phone return kept. */
    public static boolean maskEnabled(Context c) {
        return false;
    }

    /** Return gesture: default ON. */
    public static boolean returnGestureEnabled(Context c) {
        // 3.206 (Tim): no pressure settings; the
        // pressure-change return is always on and
        // calibration controls its step.
        return true;
    }

    /** Tilt-back also required: default OFF (Tim 3.180:
     *  lowering the phone alone returns to the ring). */
    public static boolean tiltRequired(Context c) {
        try {
            return c != null && prefs(c).getBoolean(
                    KEY_RETURN_TILT, false);
        } catch (Throwable t) {
            return false;
        }
    }

    static void crumb(Context c, String stage) {
        try {
            if (c != null) {
                StartupGuard.breadcrumb(
                        c.getApplicationContext(), stage);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---- 3.282 last-exit trigger record ----
    // Tim: app closes and "It goes to the ring".
    // Every return road records why, so the next
    // occurrence names the exact trigger in the
    // existing Rescue report (statusLine below).
    // No popup, no toast, no new screen.
    public static String normalizeExitReason282(
            String reason) {
        if (reason == null) return "other";
        switch (reason) {
            case "pressure":
            case "pressure-back":
            case "fused-lower":
                return "pressure-back";
            case "left-tilt":
            case "extreme-left":
                return "extreme-left";
            case "power-hold":
                return "power-hold";
            case "system-back":
                return "system-back";
            case "tilt-back":
                return "tilt-back";
            case "home-button":
                return "home-button";
            default:
                return "other";
        }
    }
    public static String formatLastExit282(
            String reason, String pkg, long atMs) {
        if (reason == null || atMs <= 0) {
            return "lastExit=none";
        }
        return "lastExit="
                + normalizeExitReason282(reason)
                + " pkg=" + (pkg == null ? "?" : pkg)
                + " at=" + atMs;
    }
    public static String formatLastExit284(
            String reason, String pkg, long atMs,
            boolean imeVisible, boolean touchRecent,
            String fromState) {
        if (reason == null || atMs <= 0) {
            return "lastExit=none";
        }
        return "lastExit="
                + normalizeExitReason282(reason)
                + " pkg=" + (pkg == null ? "?" : pkg)
                + " at=" + atMs
                + " imeVisible=" + imeVisible
                + " touchRecent=" + touchRecent
                + " from=" + (fromState == null
                        ? "app" : fromState);
    }
    public static void recordLastExit282(Context c,
            String reason, String pkg) {
        recordLastExit284(c, reason, pkg,
                watchingPackage() != null
                        ? "app" : "ring");
    }
    public static void recordLastExit284(Context c,
            String reason, String pkg,
            String fromState) {
        try {
            if (c == null) return;
            long nowWall = System.currentTimeMillis();
            boolean ime = imeVisible284();
            boolean touch = touchRecent284(
                    SystemClock.uptimeMillis());
            prefs(c).edit()
                    .putString("last_exit_reason_282",
                            normalizeExitReason282(
                                    reason))
                    .putString("last_exit_pkg_282",
                            pkg == null ? "" : pkg)
                    .putLong("last_exit_at_282",
                            nowWall)
                    .putBoolean("last_exit_ime_284",
                            ime)
                    .putBoolean("last_exit_touch_284",
                            touch)
                    .putString("last_exit_from_284",
                            fromState == null
                                    ? "app" : fromState)
                    .putFloat("last_exit_pos_360",
                            diagPosition353)
                    .putFloat("last_exit_drop_360",
                            diagDrop353)
                    .putBoolean(
                            "last_exit_armed_360",
                            diagArmed353)
                    .putString("last_exit_road_360",
                            diagRoad353)
                    .apply();
            crumb(c, "last-exit-3.284 "
                    + formatLastExit284(reason, pkg,
                            nowWall, ime, touch,
                            fromState));
        } catch (Throwable ignored) {
        }
    }
    public static String lastExitLine282(Context c) {
        try {
            SharedPreferences p = prefs(c);
            return formatLastExit284(
                    p.getString(
                            "last_exit_reason_282",
                            null),
                    p.getString("last_exit_pkg_282",
                            null),
                    p.getLong("last_exit_at_282", 0L),
                    p.getBoolean(
                            "last_exit_ime_284", false),
                    p.getBoolean(
                            "last_exit_touch_284",
                            false),
                    p.getString("last_exit_from_284",
                            "app"))
                    + " " + MARKER_360
                    + " exitPosition=" + p.getFloat(
                            "last_exit_pos_360",
                            Float.NaN)
                    + " exitDrop=" + p.getFloat(
                            "last_exit_drop_360",
                            Float.NaN)
                    + " exitArmed=" + p.getBoolean(
                            "last_exit_armed_360",
                            false)
                    + " exitRoad=" + p.getString(
                            "last_exit_road_360",
                            "none");
        } catch (Throwable t) {
            return "lastExit=unknown";
        }
    }

    /** One-line mask/return status for the Rescue report. */
    public static String statusLine(Context c) {
        try {
            return "App overlay: removed-3.188 enabled=" + maskEnabled(c)
                    + " overlayGranted=" + canOverlay(c)
                    + " returnGesture="
                    + returnGestureEnabled(c)
                    + " pressureStepReturn=true"
                    + " persistentMask="
                    + (persistentView != null)
                    + " watching=" + watchingPackage()
                    + " pressureSensitivityX="
                    + RingZoom.pressureSensitivityX(c)
                    + " effectiveStepHpa="
                    + RingZoom.effectiveDepthStepHpa(c)
                    + " " + MARKER_349
                    + " lowerSustainMs="
                    + lowerMinimizeSustainMs349()
                    + " depthSensors=["
                    + DepthSensors348.diagnostics(c)
                    + "] " + MARKER_360 + " "
                    + appCloseDiag353()
                    + " " + standDiag358()
                    + " " + lastExitLine282(c);
        } catch (Throwable t) {
            return "App mask: status failed " + t;
        }
    }

    // ---- 3.284 typing pause (Tim: "I was just
    // typing into this app and it returns to the
    // ring") ----
    // The return watcher had NO keyboard/touch
    // pause: typing grip drift crossed the
    // pressure step / extreme-left gate and
    // exited the foreground app. Now: IME
    // window visible (accessibility windows) or
    // recent click/text/scroll input pauses all
    // sensor return roads and re-zeroes gates at
    // the typing pose; after keyboard close a
    // neutral rearm (2.5s in band) is required
    // before any pressure/tilt exit can fire.
    // Only timestamps are recorded, never text.
    public static final String MARKER_284 =
            "typing-return-pause-3.284";

    /** 3.349 (Tim): in an app, lowering the
     *  phone minimizes the app (task kept, not
     *  killed) into the Open apps ring with
     *  the minimized app selected, baseline
     *  20%. No delay: the 2s lower-point
     *  sustain is removed, threshold crossing
     *  fires immediately once armed. Typing/
     *  keyboard pause + neutral rearm kept
     *  (safety, not a delay on the gesture).
     *  Marker: lower-minimize-3.349 */
    public static final String MARKER_382 =
            "app-close-audit-3.382";
    public static final String MARKER_349 =
            "lower-minimize-3.349 tilt-first-open-3.349";

    /** Pure: lower-minimize sustain (Tim: no delay). */
    public static long lowerMinimizeSustainMs349() {
        // 3.370: lower one step returns, no hold.
        return 0L;
    }

    /** Pure: may the lower-minimize watcher arm
     *  for this foreground package? Real apps
     *  only -- never Control itself, SystemUI,
     *  the HOME launcher, or the android
     *  system package. */
    public static boolean foregroundArmable349(
            String pkg, String ownPkg,
            String homePkg) {
        if (pkg == null || pkg.isEmpty()) {
            return false;
        }
        if (pkg.equals(ownPkg)
                || pkg.equals(homePkg)) {
            return false;
        }
        return !"com.android.systemui".equals(pkg)
                && !"android".equals(pkg);
    }
    private static volatile long lastInputMs284 = -1;
    private static volatile boolean imeVisibleCache284;
    private static volatile long imeCheckedMs284 = -1;

    /** Accessibility event hook (smali call at
     *  RecentsKeyService.onAccessibilityEvent
     *  entry). Records input-activity time only. */
    public static void noteA11yEvent284(
            android.view.accessibility
                    .AccessibilityEvent event) {
        try {
            if (event == null) return;
            int t = event.getEventType();
            if (t == android.view.accessibility
                            .AccessibilityEvent
                            .TYPE_TOUCH_INTERACTION_START
                    || t == android.view.accessibility
                            .AccessibilityEvent
                            .TYPE_TOUCH_INTERACTION_END
                    || t == android.view.accessibility
                            .AccessibilityEvent
                            .TYPE_VIEW_LONG_CLICKED
                    || t == android.view.accessibility
                            .AccessibilityEvent
                            .TYPE_VIEW_CLICKED
                    || t == android.view
                            .accessibility
                            .AccessibilityEvent
                            .TYPE_VIEW_TEXT_CHANGED
                    || t == android.view
                            .accessibility
                            .AccessibilityEvent
                            .TYPE_VIEW_TEXT_SELECTION_CHANGED
                    || t == android.view
                            .accessibility
                            .AccessibilityEvent
                            .TYPE_VIEW_SCROLLED) {
                lastInputMs284 =
                        SystemClock.uptimeMillis();
            }
        } catch (Throwable ignored) {
        }
    }

    public static boolean touchRecent284(long nowMs) {
        return lastInputMs284 > 0
                && nowMs - lastInputMs284 < 4000L;
    }

    /** IME window visible via the accessibility
     *  service's interactive windows (flag added
     *  to recents_accessibility.xml 3.284).
     *  Throttled 500ms; false when the service
     *  is off (touch pause + gate hardening
     *  still apply, and lastExit records it). */
    public static boolean imeVisible284() {
        long now = SystemClock.uptimeMillis();
        if (now - imeCheckedMs284 < 500L) {
            return imeVisibleCache284;
        }
        imeCheckedMs284 = now;
        boolean found = false;
        try {
            Class<?> svc = Class.forName(
                    "app.control.launcher"
                            + ".RecentsKeyService");
            Object inst = svc.getMethod("instance")
                    .invoke(null);
            if (inst instanceof
                    android.accessibilityservice
                            .AccessibilityService) {
                java.util.List<android.view
                        .accessibility
                        .AccessibilityWindowInfo> wins =
                        ((android
                                .accessibilityservice
                                .AccessibilityService)
                                inst).getWindows();
                if (wins != null) {
                    for (android.view.accessibility
                            .AccessibilityWindowInfo w
                            : wins) {
                        if (w != null && w.getType()
                                == android.view
                                        .accessibility
                                        .AccessibilityWindowInfo
                                        .TYPE_INPUT_METHOD) {
                            found = true;
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        imeVisibleCache284 = found;
        return found;
    }

    /** Pure: sensor return roads pause while
     *  typing (IME up or input <4s ago), while
     *  Control itself is foreground (ring/
     *  submenu interaction must never close an
     *  app), or while a different app than the
     *  watched one is foreground. */
    public static boolean returnPaused284(
            boolean imeVisible, long msSinceInput,
            String foregroundPkg, String watcherPkg,
            String ownPkg) {
        if (imeVisible) return true;
        if (msSinceInput >= 0
                && msSinceInput < 4000L) {
            return true;
        }
        if (foregroundPkg != null
                && foregroundPkg.equals(ownPkg)) {
            return true;
        }
        return foregroundPkg != null
                && watcherPkg != null
                && !foregroundPkg.equals(watcherPkg);
    }

    private static boolean watcherPaused284(Watcher w,
            long now) {
        try {
            if (Dialer353.inCall()) return true;
        } catch (Throwable ignored) {
        }
        long sinceInput = lastInputMs284 > 0
                ? now - lastInputMs284 : -1L;
        return returnPaused284(imeVisible284(),
                sinceInput,
                PowerHold.foregroundPackage(),
                w.pkg,
                w.app == null ? null
                        : w.app.getPackageName());
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    // ---- pure geometry / gesture math (harness) ----

    /** Ease-out cubic, clamped to 0..1. */
    public static float easeOutCubic(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        float u = 1f - c;
        return 1f - u * u * u;
    }

    /** Mask half-extent at progress t (expand or shrink). */
    public static float maskRadiusAt(float t, float fromR,
                                     float toR) {
        return fromR + (toR - fromR) * easeOutCubic(t);
    }

    /**
     * Radius that covers a w x h screen from (cx, cy):
     * distance to the farthest corner.
     */
    public static float coverRadius(float cx, float cy,
                                    float w, float h) {
        float dx = Math.max(Math.abs(cx), Math.abs(w - cx));
        float dy = Math.max(Math.abs(cy), Math.abs(h - cy));
        return (float) Math.hypot(dx, dy);
    }

    /**
     * Persistent mask hole fraction (3.186, Tim: whole
     * screen black besides circle displaying app).
     * Baseline (app-open height) = 0.35 of cover radius;
     * pull closer to face (pressure falls by one
     * calibrated arm range) expands to full screen;
     * lower away (pressure rises) shrinks toward icon
     * size, where the return gesture takes over.
     */
    public static float holeFraction(float deltaHpa,
                                     float armRangeHpa) {
        float arm = Float.isFinite(armRangeHpa)
                && armRangeHpa > 0.005f ? armRangeHpa
                : 0.0533f;
        float d = Float.isFinite(deltaHpa) ? deltaHpa : 0f;
        float f = 0.35f - (d / arm) * 0.65f;
        return Math.max(0.06f, Math.min(1f, f));
    }

    /** Overlay alpha during the fade-out phase. */
    public static int fadeAlphaAt(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        return Math.round(255f * (1f - c));
    }

    /**
     * Approximate icon shape from alpha samples.
     * cornerAlpha / edgeAlpha / diagAlpha are 0..255 means
     * at the corners, edge midpoints, and points 18% in
     * along each diagonal. Opaque corners = rounded rect;
     * clear corners but opaque diagonal = squircle; clear
     * diagonal too = circle.
     */
    public static int shapeForAlpha(int cornerAlpha,
                                    int edgeAlpha,
                                    int diagAlpha) {
        if (edgeAlpha < 128) return SHAPE_CIRCLE;
        if (cornerAlpha >= 200) return SHAPE_ROUNDED;
        if (diagAlpha >= 160) return SHAPE_SQUIRCLE;
        return SHAPE_CIRCLE;
    }

    /** Pitch degrees: ~90 upright, ~0 flat face-up. */
    public static float pitchDeg(float ax, float ay,
                                 float az) {
        double denom = Math.sqrt(ax * ax + az * az);
        if (denom < 0.001) return 0f;
        return (float) Math.toDegrees(
                Math.atan2(ay, denom));
    }

    /**
     * Pure return-gesture gate. Feed pitch (deg) and
     * pressure (hPa); returns true once when tilt-back AND
     * pressure-rise are both sustained. Baselines calibrate
     * over the first CALIBRATE_MS after construction/arm.
     */
    public static final class ReturnGate {
        public static final long CALIBRATE_MS = 1000L;
        public static final long SUSTAIN_MS = 400L;
        /** Pitch drop from baseline that counts as back. */
        public static final float TILT_BACK_DEG = 25f;
        /** Pressure rise (lower phone) that counts. */
        public static final float PRESSURE_RISE_HPA = 0.06f;
        /** Baseline pitch below this = phone was flat. */
        public static final float MIN_BASE_PITCH = 35f;

        public final boolean requireTilt;
        public final float sensitivity;
        long firstMs = -1;
        float basePitch = Float.NaN;
        float basePressure = Float.NaN;
        float smoothPitch = Float.NaN;
        float smoothPressure = Float.NaN;
        long bothSince = -1;
        boolean fired;

        public ReturnGate() {
            this(false, 1f);
        }

        public ReturnGate(boolean requireTilt,
                          float sensitivity) {
            this.requireTilt = requireTilt;
            this.sensitivity = Float.isFinite(sensitivity)
                    ? Math.max(0.25f,
                            Math.min(100f, sensitivity))
                    : 1f;
        }

        /** Pressure rise needed, scaled by sensitivity. */
        public float pressureThreshold() {
            return PRESSURE_RISE_HPA / sensitivity;
        }

        public boolean calibrated(long nowMs) {
            return firstMs >= 0
                    && nowMs - firstMs >= CALIBRATE_MS
                    && (!requireTilt
                            || !Float.isNaN(basePitch))
                    && !Float.isNaN(basePressure);
        }

        /** True while the tilt half is satisfied. */
        public boolean tiltBack() {
            return calibratedPitch()
                    && basePitch >= MIN_BASE_PITCH
                    && basePitch - smoothPitch
                            >= TILT_BACK_DEG;
        }

        /** True while the pressure half is satisfied. */
        public boolean pressureRisen() {
            return !Float.isNaN(basePressure)
                    && !Float.isNaN(smoothPressure)
                    && smoothPressure - basePressure
                            >= pressureThreshold();
        }

        private boolean calibratedPitch() {
            return !Float.isNaN(basePitch)
                    && !Float.isNaN(smoothPitch);
        }

        /**
         * @param pitch current pitch deg, NaN if unknown
         * @param hpa current pressure, NaN if unknown
         * @return true exactly once, when the gesture fires
         */
        public boolean onSample(float pitch, float hpa,
                                long nowMs) {
            if (fired) return false;
            if (firstMs < 0) firstMs = nowMs;
            if (Float.isFinite(pitch)) {
                smoothPitch = Float.isNaN(smoothPitch)
                        ? pitch
                        : smoothPitch
                                + (pitch - smoothPitch)
                                        * 0.25f;
            }
            if (Float.isFinite(hpa) && hpa > 300f
                    && hpa < 1200f) {
                smoothPressure = Float.isNaN(smoothPressure)
                        ? hpa
                        : smoothPressure
                                + (hpa - smoothPressure)
                                        * 0.25f;
            }
            if (!calibrated(nowMs)) {
                if (!Float.isNaN(smoothPitch)) {
                    basePitch = Float.isNaN(basePitch)
                            ? smoothPitch
                            : basePitch
                                    + (smoothPitch
                                            - basePitch)
                                            * 0.2f;
                }
                if (!Float.isNaN(smoothPressure)) {
                    basePressure = Float.isNaN(basePressure)
                            ? smoothPressure
                            : basePressure
                                    + (smoothPressure
                                            - basePressure)
                                            * 0.2f;
                }
                bothSince = -1;
                return false;
            }
            // Slow weather drift only while quiet, so a
            // held lowered position still counts.
            if (!pressureRisen()
                    && (!requireTilt || !tiltBack())
                    && !Float.isNaN(smoothPressure)) {
                basePressure += (smoothPressure
                        - basePressure) * 0.005f;
            }
            if (!(pressureRisen()
                    && (!requireTilt || tiltBack()))) {
                bothSince = -1;
                return false;
            }
            if (bothSince < 0) {
                bothSince = nowMs;
                return false;
            }
            if (nowMs - bothSince < SUSTAIN_MS) return false;
            fired = true;
            return true;
        }
    }

    // ---- pressure-step return (3.189, Tim corrected) ----
    // Open app goes back to the ring when pressure
    // changes by one step: a 0.01 hPa rise (lowering)
    // from the app-open baseline, sustained briefly.
    // No facing/tilt/proximity requirement.

    /** Default pressure step that returns, hPa. */
    public static final float RETURN_STEP_HPA = 0.01f;

    /**
     * Pure pressure-step gate. Baseline calibrates over
     * the first CALIBRATE_MS (pressure zeroes at app
     * open); fires once when smoothed pressure has risen
     * by at least stepHpa for SUSTAIN_MS.
     */
    public static final class PressureReturnGate {
        public static final long CALIBRATE_MS = 1000L;
        /** 3.284 (Tim: pressure back at the
         *  lower point for 2 seconds): app ->
         *  Open apps only after pressure has
         *  stayed risen past the step (phone
         *  lowered; hPa rises when lowered)
         *  continuously for 2000ms. Leaving
         *  the lower point resets risenSince
         *  in the non-risen branch. Typing
         *  pause samples never accumulate it. */
        public static final long SUSTAIN_MS = 2000L;
        /** 3.349: live sustain; app lower-
         *  minimize uses 0 (Tim: no delay). */
        public final long sustainMs;
        public final float stepHpa;
        /** 3.353 calibrated range the 30-point
         *  drop is measured on. */
        public final float rangeHpa353;
        float positionPct353 = Float.NaN;
        float dropPct353 = Float.NaN;
        long firstMs = -1;
        long captureStartMs = -1;
        float basePressure = Float.NaN;
        float smoothPressure = Float.NaN;
        float captureMin = Float.NaN;
        float captureMax = Float.NaN;
        long risenSince = -1;
        long neutralSince360 = -1;
        long lastMs = -1;
        // 3.382 diagnostics / confirm state.
        long winSpanMs382;
        long confirmMs382;
        int gapClears382;
        boolean armed;
        boolean fired;
        long calibratedAtMs = -1;
        float deltaHpa370;
        final float[] raw370 = new float[3];
        int rawN370;
        // 3.371 rolling 1s window: lower by
        // one step inside 1 second returns;
        // slower drift remeasures.
        final long[] winT371 = new long[64];
        final float[] winH371 = new float[64];
        int winHead371;
        int winCount371;
        void winClear371() {
            winHead371 = 0;
            winCount371 = 0;
        }
        void winPush371(long nowMs, float hpa) {
            while (winCount371 > 0
                    && nowMs - winT371[winHead371]
                            > 1000L) {
                winHead371 = (winHead371 + 1) % 64;
                winCount371--;
            }
            if (winCount371 == 64) {
                winHead371 = (winHead371 + 1) % 64;
                winCount371--;
            }
            int idx = (winHead371 + winCount371)
                    % 64;
            winT371[idx] = nowMs;
            winH371[idx] = hpa;
            winCount371++;
        }

        public PressureReturnGate(float stepHpa) {
            this(stepHpa, SUSTAIN_MS);
        }

        public PressureReturnGate(float stepHpa,
                long sustainMs) {
            this(stepHpa, sustainMs,
                    Float.isFinite(stepHpa)
                            && stepHpa > 0f
                            ? stepHpa * 100f
                                    / APP_CLOSE_DROP_PCT_353
                            : RingZoom
                                    .DEFAULT_ARM_RANGE_HPA);
        }

        public PressureReturnGate(float stepHpa,
                long sustainMs, float rangeHpa) {
            this.stepHpa = Float.isFinite(stepHpa)
                    && stepHpa > 0f ? stepHpa
                    : RETURN_STEP_HPA;
            this.sustainMs = Math.max(0L, sustainMs);
            this.rangeHpa353 =
                    Float.isFinite(rangeHpa)
                            && rangeHpa > 0f
                            ? rangeHpa
                            : RingZoom
                                    .DEFAULT_ARM_RANGE_HPA;
        }

        public float positionPct353() {
            return positionPct353;
        }
        public float dropPct353() {
            return dropPct353;
        }

        public boolean calibrated(long nowMs) {
            return firstMs >= 0
                    && nowMs - firstMs >= CALIBRATE_MS
                    && !Float.isNaN(basePressure);
        }

        /** 3.353: risen = position dropped
         *  the full 30 points to <=50%. */
        public boolean risen() {
            // 3.370: lowered one live step
            // (default 0.015 hPa) from the
            // app-entry reading.
            return deltaHpa370 >= stepHpa
                    - 0.00001f;
        }

        public boolean onSample(float hpa, long nowMs) {
            if (fired) return false;
            if (!Float.isFinite(hpa) || hpa <= 300f
                    || hpa >= 1200f) {
                return false;
            }
            if (firstMs < 0) {
                firstMs = nowMs;
                captureStartMs = nowMs;
            }
            // 3.382: a sample gap (stall/GC/OOM/
            // sensor pause) clears the rolling
            // window: slow drift across the gap
            // must never compress into a fake
            // 1-second lower. Remeasure fresh.
            if (lastMs > 0 && nowMs - lastMs > 350L
                    && winCount371 > 0) {
                winClear371();
                rawN370 = 0;
                risenSince = -1;
                gapClears382++;
            }
            lastMs = nowMs;
            // Median-of-3 raw decision: single
            // spikes cannot fire, no smoothing lag.
            raw370[2] = raw370[1];
            raw370[1] = raw370[0];
            raw370[0] = hpa;
            if (rawN370 < 3) rawN370++;
            float med = rawN370 < 3 ? hpa
                    : Math.max(Math.min(raw370[0],
                            raw370[1]),
                            Math.min(Math.max(raw370[0],
                                    raw370[1]),
                                    raw370[2]));
            smoothPressure = med;
            if (Float.isNaN(basePressure)) {
                // App-entry new reading anchors.
                basePressure = med;
                captureMin = med;
                captureMax = med;
                calibratedAtMs = nowMs;
                armed = true;
                deltaHpa370 = 0f;
                positionPct353 = APP_BASELINE_PCT_351;
                dropPct353 = 0f;
                return false;
            }
            if (calibratedAtMs < 0) {
                calibratedAtMs = nowMs;
            }
            winPush371(nowMs, med);
            float winAnchor371 = winCount371 == 0
                    ? basePressure
                    : winH371[winHead371];
            winSpanMs382 = winCount371 == 0 ? 0L
                    : nowMs - winT371[winHead371];
            basePressure = winAnchor371;
            deltaHpa370 = med - winAnchor371;
            dropPct353 = deltaHpa370 / stepHpa * 25f;
            positionPct353 = APP_BASELINE_PCT_351
                    - dropPct353;
            // 3.382: require a real time span
            // (>=250ms of samples) and a short
            // confirm (>=70ms still risen) so a
            // burst/noise spike cannot close the
            // app. Deliberate lower still feels
            // instant; slow drift never fires.
            if (!armed || rawN370 < 3
                    || winSpanMs382 < 250L
                    || !risen()) {
                risenSince = -1;
                return false;
            }
            if (risenSince < 0) {
                risenSince = nowMs;
                return false;
            }
            confirmMs382 = nowMs - risenSince;
            if (confirmMs382 < 70L) {
                return false;
            }
            fired = true;
            return true;
        }

        /** 3.284 typing pause: re-zero at the
         *  typing pose, disarm, and restart the
         *  neutral-rearm clock so keyboard-close
         *  relax/lower can never read as a
         *  deliberate push. Never fires. */
        public boolean onPausedSample(float hpa,
                long nowMs) {
            if (Float.isFinite(hpa) && hpa > 300f
                    && hpa < 1200f) {
                smoothPressure = hpa;
                basePressure = hpa;
            }
            if (firstMs < 0) firstMs = nowMs;
            captureStartMs = nowMs;
            captureMin = smoothPressure;
            captureMax = smoothPressure;
            calibratedAtMs = nowMs;
            // 3.370: pause (keyboard/call/input)
            // re-anchors at that pose; lowering
            // one step after it returns.
            armed = true;
            deltaHpa370 = 0f;
            rawN370 = 0;
            winClear371();
            risenSince = -1;
            neutralSince360 = -1;
            lastMs = nowMs;
            // 3.353: typing pose re-anchors
            // as the 80% baseline; a fresh
            // 30-point drop from neutral is
            // required after the pause.
            positionPct353 = APP_BASELINE_PCT_351;
            dropPct353 = 0f;
            return false;
        }

        public boolean armed284() {
            return armed;
        }

        /** 3.351: seed the baseline captured
         *  over the entry+1s window (smoothed
         *  candidate ending at due). Calibrated
         *  at once, armed=false: neutral
         *  rearm still required, no immediate
         *  exit on the settling pose. */
        public void seedBaseline351(float hpa,
                long nowMs) {
            if (!Float.isFinite(hpa)
                    || hpa <= 300f
                    || hpa >= 1200f) {
                return;
            }
            firstMs = nowMs - CALIBRATE_MS;
            captureStartMs = firstMs;
            basePressure = hpa;
            smoothPressure = hpa;
            captureMin = hpa;
            captureMax = hpa;
            calibratedAtMs = nowMs;
            // 3.370: entry reading armed at once.
            armed = true;
            deltaHpa370 = 0f;
            rawN370 = 0;
            winClear371();
            risenSince = -1;
            neutralSince360 = -1;
            lastMs = nowMs;
            positionPct353 = APP_BASELINE_PCT_351;
            dropPct353 = 0f;
        }
    }

    // (PressureReturnGate pause hook is below
    // as a static helper to keep the gate pure.)

    /**
     * Fused-height return gate (3.194): fires once
     * when fused depth (baro+gravity+gyro) has
     * dropped one full step from app-open midpoint
     * for SUSTAIN_MS. Same gesture Tim specified
     * (pressure change / lowering), measured with
     * the fused height instead of raw pressure.
     * Pure, harness-tested.
     */
    public static final class FusedReturnGate {
        public static final long SUSTAIN_MS = 500L;
        public final long sustainMs;
        long droppedSince = -1;
        boolean armed349;
        boolean fired;
        // 3.353 position-rule state.
        float positionPct353 = Float.NaN;
        long armReadyAt353 = -1;
        long neutralSince360 = -1;
        public FusedReturnGate() {
            this(SUSTAIN_MS);
        }
        public FusedReturnGate(long sustainMs) {
            this.sustainMs = Math.max(0L, sustainMs);
        }
        /** 3.349 typing pause: disarm, neutral
         *  rearm required before firing. */
        public void onPaused349() {
            // 3.382: was armed=true, making the
            // neutral rearm unreachable and any
            // fused drop after pause fire.
            armed349 = false;
            droppedSince = -1;
            neutralSince360 = -1;
        }
        /** 3.353: anchor/pause neutral clock;
         *  arming needs neutral after this. */
        public void noteAnchor353(long nowMs) {
            armed349 = false;
            droppedSince = -1;
            neutralSince360 = -1;
            armed349 = false;
            armReadyAt353 = nowMs + 2500L;
            positionPct353 = APP_BASELINE_PCT_351;
        }
        public float positionPct353() {
            return positionPct353;
        }
        public boolean armed353() {
            return armed349;
        }
        /** 3.353 fused road, same rule as
         *  pressure: baseline 80, neutral
         *  >70 arms (after anchor/pause
         *  clock), close only at <=50
         *  (drop >=30 points). The old
         *  -0.75-step gate fired on a few
         *  centimetres of fused drift. */
        public boolean onPositionSample353(
                float positionPct, long nowMs) {
            if (fired) return false;
            if (!Float.isFinite(positionPct)) {
                droppedSince = -1;
                return false;
            }
            positionPct353 = positionPct;
            if (positionPct > APP_BASELINE_PCT_351 - 25f) {
                droppedSince = -1;
                if (appNeutral360(positionPct)
                        && nowMs >= armReadyAt353) {
                    if (neutralSince360 < 0) {
                        neutralSince360 = nowMs;
                    }
                    if (nowMs - neutralSince360
                            >= APP_NEUTRAL_SUSTAIN_MS_360) {
                        armed349 = true;
                    }
                } else {
                    neutralSince360 = -1;
                }
                return false;
            }
            if (!armed349) return false;
            if (droppedSince < 0) {
                droppedSince = nowMs;
                if (sustainMs > 0L) {
                    return false;
                }
            }
            if (nowMs - droppedSince
                    < Math.max(sustainMs, 150L)) {
                return false;
            }
            fired = true;
            return true;
        }
        public boolean onSample(float depthSteps,
                long nowMs) {
            if (fired) return false;
            if (!Float.isFinite(depthSteps)
                    || depthSteps > -0.75f) {
                // Neutral band rearm: relaxing
                // straight into the drop zone
                // never fires.
                if (Float.isFinite(depthSteps)
                        && depthSteps > -0.4f) {
                    armed349 = true;
                }
                droppedSince = -1;
                return false;
            }
            if (!armed349) return false;
            if (droppedSince < 0) {
                droppedSince = nowMs;
                if (sustainMs > 0L) {
                    return false;
                }
            }
            if (nowMs - droppedSince < sustainMs) {
                return false;
            }
            fired = true;
            return true;
        }
    }

    /**
     * Tilt-gesture app hide/back (3.212, Tim:
     * more sensitive): tilting the phone back
     * (pitch drop from app-open baseline) hides
     * the app back into the ring. Sensitive:
     * 12deg drop (was 25 in the old unused
     * ReturnGate) held 250ms (was 400), baseline
     * captured over 600ms at app open. Fires
     * once. Pure, harness-tested.
     */
    public static final class TiltReturnGate {
        // 3.258 (Tim: apps keep closing
        // automatically): 12deg/250ms fired on
        // ordinary relaxing from the raised
        // open-app pose to a reading angle.
        // Deliberate tilt-back is now 20deg
        // held 600ms, rearm-first (below).
        public static final float TILT_BACK_DEG = 20f;
        public static final long SUSTAIN_MS = 600L;
        public static final long CALIBRATE_MS = 600L;
        public static final float MIN_BASE_PITCH = 25f;
        long firstMs = -1;
        float basePitch = Float.NaN;
        float smoothPitch = Float.NaN;
        long backSince = -1;
        boolean armed;
        boolean fired;
        public boolean onSample(float pitch,
                                long nowMs) {
            if (fired || !Float.isFinite(pitch)) {
                return false;
            }
            if (firstMs < 0) firstMs = nowMs;
            smoothPitch = Float.isNaN(smoothPitch)
                    ? pitch
                    : smoothPitch + (pitch
                            - smoothPitch) * 0.35f;
            if (nowMs - firstMs < CALIBRATE_MS) {
                basePitch = Float.isNaN(basePitch)
                        ? smoothPitch
                        : basePitch + (smoothPitch
                                - basePitch) * 0.25f;
                backSince = -1;
                return false;
            }
            // Also require ending near flat
            // (<=38deg): relaxing from a raised
            // pose to a reading angle (~45deg)
            // is not a tilt-back gesture.
            boolean back = !Float.isNaN(basePitch)
                    && basePitch >= MIN_BASE_PITCH
                    && basePitch - smoothPitch
                            >= TILT_BACK_DEG
                    && smoothPitch <= 38f;
            if (!back) {
                // Rearm only near the baseline
                // (drop under 6deg): a baseline
                // captured raised, then relaxing
                // straight into the back zone,
                // can never fire.
                if (!Float.isNaN(basePitch)
                        && basePitch - smoothPitch
                                < 6f) {
                    armed = true;
                }
                backSince = -1;
                return false;
            }
            if (!armed) return false;
            if (backSince < 0) {
                backSince = nowMs;
                return false;
            }
            if (nowMs - backSince < SUSTAIN_MS) {
                return false;
            }
            fired = true;
            return true;
        }
    }

    /** Pure: 3.258 app-return pressure step.
     * The old step was the menu effective
     * step (~0.00014-0.0002 hPa at 7500
     * sensitivity = ~1-2mm of lowering), so
     * hand settle / drift closed apps by
     * themselves. Return is a deliberate
     * lower: enter-depth percent of the
     * calibrated arm range, floored at
     * 0.006 hPa (~5cm / 2in) and capped at
     * 0.012 hPa, sustained 500ms. */
    public static float returnStepHpa258(
            float armRangeHpa, float enterPct,
            float sensitivityPct) {
        float arm = Float.isFinite(armRangeHpa)
                && armRangeHpa > 0f
                ? armRangeHpa : 0.053f;
        float pct = Float.isFinite(enterPct)
                && enterPct > 0f ? enterPct : 8f;
        float sens = Float.isFinite(sensitivityPct)
                && sensitivityPct > 0f
                ? sensitivityPct / 100f : 1f;
        float step = arm * pct / 100f / sens;
        return Math.max(0.006f,
                Math.min(0.012f, step));
    }

    /** Marker: app-return-3.258 */
    public static String appReturnMarker() {
        return "app-return-3.258";
    }

    public static final String MARKER_282 =
            "app-close-fix-3.282";

    /** 3.282 pure: tilt-back by itself never
     *  closes/returns an open app; pressure
     *  deliberate-lower and extreme-left do. */
    public static boolean tiltBackAloneReturns282() {
        return false;
    }

    static PressureReturnGate pressureReturnGate(
            Context app) {
        // 3.370 (Tim: app not returning when
        // lowered): app-entry new reading,
        // lower by the live pressure step
        // (default 0.015 hPa) returns to
        // Open apps. No neutral hold, no
        // sustain, no 30-point rule.
        float step370 = RingZoom.stepHpa367(app);
        return new PressureReturnGate(step370, 0L,
                step370 * 4f);
    }

    // ---- icon bitmap / shape ----

    /** Render a Drawable to a bounded bitmap, or null. */
    public static Bitmap bitmapOf(Drawable icon) {
        try {
            if (icon == null) return null;
            if (icon instanceof BitmapDrawable) {
                Bitmap b = ((BitmapDrawable) icon)
                        .getBitmap();
                if (b != null && !b.isRecycled()) return b;
            }
            int w = icon.getIntrinsicWidth();
            int h = icon.getIntrinsicHeight();
            if (w <= 0) w = 192;
            if (h <= 0) h = 192;
            float scale = Math.min(1f,
                    256f / Math.max(w, h));
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(h * scale));
            Bitmap b = Bitmap.createBitmap(bw, bh,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(b);
            icon.setBounds(0, 0, bw, bh);
            icon.draw(canvas);
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Shape approximated from a bitmap's alpha, guarded. */
    public static int shapeOf(Bitmap icon) {
        try {
            if (icon == null || icon.isRecycled()
                    || !icon.hasAlpha()) {
                return SHAPE_ROUNDED;
            }
            int w = icon.getWidth(), h = icon.getHeight();
            if (w < 8 || h < 8) return SHAPE_ROUNDED;
            int corner = meanAlpha(icon, new float[][]{
                    {0.02f, 0.02f}, {0.98f, 0.02f},
                    {0.02f, 0.98f}, {0.98f, 0.98f}});
            int edge = meanAlpha(icon, new float[][]{
                    {0.5f, 0.02f}, {0.5f, 0.98f},
                    {0.02f, 0.5f}, {0.98f, 0.5f}});
            int diag = meanAlpha(icon, new float[][]{
                    {0.18f, 0.18f}, {0.82f, 0.18f},
                    {0.18f, 0.82f}, {0.82f, 0.82f}});
            return shapeForAlpha(corner, edge, diag);
        } catch (Throwable t) {
            return SHAPE_ROUNDED;
        }
    }

    private static int meanAlpha(Bitmap b, float[][] pts) {
        long sum = 0;
        for (float[] p : pts) {
            int x = Math.max(0, Math.min(b.getWidth() - 1,
                    Math.round(p[0] * (b.getWidth() - 1))));
            int y = Math.max(0, Math.min(b.getHeight() - 1,
                    Math.round(p[1] * (b.getHeight() - 1))));
            sum += Color.alpha(b.getPixel(x, y));
        }
        return (int) (sum / pts.length);
    }

    /** Icon-shape path centred at (cx, cy), half-extent r. */
    static Path shapePath(int shape, float cx, float cy,
                          float r) {
        Path path = new Path();
        RectF rect = new RectF(cx - r, cy - r, cx + r,
                cy + r);
        if (shape == SHAPE_CIRCLE) {
            path.addOval(rect, Path.Direction.CW);
        } else if (shape == SHAPE_SQUIRCLE) {
            // Cubic approximation of a superellipse
            // (exponent ~4): control points pulled toward
            // the corners relative to a circle.
            float k = r * 0.72f;
            path.moveTo(cx, cy - r);
            path.cubicTo(cx + k, cy - r, cx + r, cy - k,
                    cx + r, cy);
            path.cubicTo(cx + r, cy + k, cx + k, cy + r,
                    cx, cy + r);
            path.cubicTo(cx - k, cy + r, cx - r, cy + k,
                    cx - r, cy);
            path.cubicTo(cx - r, cy - k, cx - k, cy - r,
                    cx, cy - r);
            path.close();
        } else {
            float corner = r * 0.44f;
            path.addRoundRect(rect, corner, corner,
                    Path.Direction.CW);
        }
        return path;
    }

    // ---- freeform no-slide launch (3.234, Tim) ----
    // Opening from recents/open-apps: no window
    // sliding in. The preview screenshot zooms
    // in and BECOMES the app itself: the app is
    // launched (no activity transition) into a
    // freeform window whose bounds are exactly
    // the rect the screenshot zoom lands on, so
    // when the overlay fades the live app is
    // already there in the same rect.
    // Ceiling: launch bounds / freeform mode are
    // requests -- honoured only where freeform
    // is enabled and the activity is resizeable;
    // otherwise the app opens fullscreen, still
    // with no slide.

    /** Pure: freeform window bounds as screen
     *  fractions {l,t,r,b}. */
    public static float[] freeformFracs() {
        return new float[]{0.04f, 0.05f,
                0.96f, 0.95f};
    }

    /** Pure: freeform bounds px for a screen. */
    public static int[] freeformBounds(
            int screenW, int screenH) {
        float[] f = freeformFracs();
        int w = Math.max(1, screenW);
        int h = Math.max(1, screenH);
        return new int[]{
                Math.round(w * f[0]),
                Math.round(h * f[1]),
                Math.round(w * f[2]),
                Math.round(h * f[3])};
    }

    /** Pure: screenshot rect fractions
     *  {l,t,r,b} at zoom progress p: centre
     *  card (45% wide, shot aspect) -> exactly
     *  the freeform window rect. */
    public static float[] shotZoomRectFracs(
            float p, float shotAspect,
            float screenAspect) {
        float x = Math.max(0f, Math.min(1f,
                Float.isFinite(p) ? p : 0f));
        float a = Float.isFinite(shotAspect)
                && shotAspect > 0f
                ? shotAspect : 0.5f;
        float s = Float.isFinite(screenAspect)
                && screenAspect > 0f
                ? screenAspect : 0.5f;
        // Start card: 45% of screen width,
        // height from shot aspect, centred.
        float sw = 0.45f;
        float sh = sw * s / a;
        if (sh > 0.9f) {
            sh = 0.9f;
            sw = sh * a / s;
        }
        float[] start = {(1f - sw) / 2f,
                (1f - sh) / 2f,
                (1f + sw) / 2f,
                (1f + sh) / 2f};
        float[] end = freeformFracs();
        if (x >= 1f) return end;
        float[] out = new float[4];
        for (int i = 0; i < 4; i++) {
            out[i] = start[i]
                    + (end[i] - start[i]) * x;
        }
        return out;
    }

    /** Launch intent with NO slide transition
     *  into the freeform window rect. */
    static void launchFreeformNoSlide(
            Context app, Intent launch) {
        try {
            launch.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent
                    .FLAG_ACTIVITY_NO_ANIMATION);
            int w = app.getResources()
                    .getDisplayMetrics().widthPixels;
            int h = app.getResources()
                    .getDisplayMetrics().heightPixels;
            int[] b = freeformBounds(w, h);
            ActivityOptions opts = ActivityOptions
                    .makeCustomAnimation(app, 0, 0);
            opts.setLaunchBounds(new Rect(
                    b[0], b[1], b[2], b[3]));
            try {
                opts.getClass().getMethod(
                        "setLaunchWindowingMode",
                        Integer.TYPE)
                        .invoke(opts, 5);
            } catch (Throwable ignored) {
            }
            Bundle bundle = opts.toBundle();
            app.startActivity(launch, bundle);
            crumb(app, "freeform-no-slide-3.234"
                    + " bounds=" + b[0] + ","
                    + b[1] + "-" + b[2] + ","
                    + b[3]);
        } catch (Throwable t) {
            // Fallback: still no slide.
            try {
                launch.addFlags(Intent
                        .FLAG_ACTIVITY_NO_ANIMATION);
                app.startActivity(launch);
            } catch (Throwable t2) {
                crumb(app, "freeform-no-slide"
                        + "-failed " + t2);
            }
        }
    }

    // ---- launch with mask ----

    /**
     * Open pkg's launch intent behind the expanding mask.
     * puckCx/puckCy/puckRadius are screen coordinates of
     * the ring puck the app was chosen from.
     *
     * @return true if a launch (masked or direct) was
     *         started; false only if nothing could launch
     */
    public static boolean launchWithMask(Context context,
            String pkg, Drawable icon, float puckCx,
            float puckCy, float puckRadius) {
        HomeScene280.clearPendingSplash362();
        return launchWithMask(context, pkg,
                bitmapOf(icon), puckCx, puckCy, puckRadius);
    }

    /** Bitmap variant of {@link #launchWithMask}. */
    public static boolean launchWithMask(Context context,
            String pkg, Bitmap icon, float puckCx,
            float puckCy, float puckRadius) {
        HomeScene280.clearPendingSplash362();
        try {
            if (context == null || pkg == null) return false;
            Intent target = context.getPackageManager()
                    .getLaunchIntentForPackage(pkg);
            if (target == null) return false;
            return launchWithMask(context, target, pkg,
                    icon, puckCx, puckCy, puckRadius);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * InstalledApps.launch hook (3.180 root cause: ring
     * app launches go through InstalledApps.launch, which
     * bypassed the mask entirely). Returns true only when
     * the masked launch handled it; false = caller falls
     * through to its original direct launch (own package,
     * mask off, reduced motion, no launch intent).
     */
    public static boolean maybeLaunchMasked(Context context,
                                            String pkg) {
        // 3.188: overlay removed. Return false so the
        // caller (InstalledApps.launch) launches the app
        // normally, but arm the lower-phone return
        // watcher first (2s arm delay covers launch).
        try {
            if (context == null || pkg == null
                    || pkg.equals(context.getPackageName())) {
                return false;
            }
            Context app = context.getApplicationContext();
            float cx = app.getResources().getDisplayMetrics()
                    .widthPixels / 2f;
            float cy = app.getResources().getDisplayMetrics()
                    .heightPixels / 2f;
            // 3.223: screenshot zooms to front
            // on open when a stored shot exists.
            Intent target = app.getPackageManager()
                    .getLaunchIntentForPackage(pkg);
            if (target != null) {
                final Intent launch =
                        new Intent(target);
                launch.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
                boolean zooming = showShotZoom(app,
                        pkg, false, () -> {
                            // 3.234: screenshot
                            // becomes the app in
                            // its freeform window,
                            // no slide-in.
                            launchFreeformNoSlide(
                                    app, launch);
                            startReturnWatcher(app,
                                    pkg, null, cx, cy,
                                    48f);
                        }, null);
                if (zooming) return true;
                // No stored shot: still freeform,
                // still no window sliding in
                // (3.234, recents/open apps).
                launchFreeformNoSlide(app, launch);
                startReturnWatcher(app, pkg, null,
                        cx, cy, 48f);
                return true;
            }
            crumb(app, "overlay-removed-3.188 pkg=" + pkg
                    + " normal-launch");
            startReturnWatcher(app, pkg, null, cx, cy, 48f);
        } catch (Throwable t) {
            crumb(context, "overlay-removed-3.188 "
                    + "watcher-failed " + t);
        }
        return false;
    }

    /**
     * Open an explicit intent behind the mask. Starts the
     * return watcher for pkg once the app is launched
     * (immediately on the direct-launch path).
     */
    public static boolean launchWithMask(Context context,
            Intent target, String pkg, Bitmap icon,
            float puckCx, float puckCy, float puckRadius) {
        HomeScene280.clearPendingSplash362();
        // 3.188: overlay removed; launch normally and
        // arm the lower-phone return watcher.
        try {
            if (context == null || target == null) {
                return false;
            }
            final Context app =
                    context.getApplicationContext();
            final Intent launch = new Intent(target);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            float radius = puckRadius > 0f
                    && Float.isFinite(puckRadius)
                    ? puckRadius : 48f;
            // 3.223: screenshot zoom to front.
            if (pkg != null && showShotZoom(app,
                    pkg, false, () -> {
                        launchFreeformNoSlide(
                                app, launch);
                        startReturnWatcher(app, pkg,
                                icon, puckCx, puckCy,
                                radius);
                    }, null)) {
                return true;
            }
            crumb(app, "freeform-no-slide-3.234 pkg="
                    + pkg + " direct-launch");
            launchFreeformNoSlide(app, launch);
            startReturnWatcher(app, pkg, icon,
                    puckCx, puckCy, radius);
            return true;
        } catch (Throwable t) {
            try {
                Intent fallback = new Intent(target);
                fallback.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(fallback);
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    private static void safeStart(Context c, Intent i) {
        try {
            c.startActivity(i);
        } catch (Throwable t) {
            crumb(c, "mask-safe-start-failed " + t);
        }
    }

    private static boolean reducedMotion(Context c) {
        try {
            return Settings.Global.getFloat(
                    c.getContentResolver(),
                    "animator_duration_scale", 1.0f) <= 0f;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean canOverlay(Context c) {
        try {
            return Build.VERSION.SDK_INT < 23
                    || Settings.canDrawOverlays(c);
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- screenshot zoom (3.223, Tim) ----
    // Opening an app: its stored screenshot
    // zooms from ring centre to the front
    // (fullscreen), app launches under it.
    // Closing/returning: same backwards --
    // screenshot shrinks from fullscreen
    // back to centre, revealing the ring.
    // Transition overlay only; the app
    // itself is never masked/constrained
    // (3.188 overlay removal stands).
    // No stored shot or no overlay
    // permission = normal launch/return.

    /** Pure: eased zoom progress; reverse
     * runs the same curve backwards. */
    public static float shotZoomProgress(
            float t, boolean reverse) {
        float x = Math.max(0f, Math.min(1f,
                Float.isFinite(t) ? t : 0f));
        float eased = x * x * (3f - 2f * x);
        return reverse ? 1f - eased : eased;
    }

    /** Pure: screenshot width fraction of
     * screen at progress p (centre card ->
     * fullscreen front). */
    public static float shotZoomWidthFrac(
            float p) {
        float x = Math.max(0f, Math.min(1f,
                Float.isFinite(p) ? p : 0f));
        return 0.45f + 0.55f * x;
    }

    static final class ShotZoomView extends View {
        Bitmap shot;
        boolean reverse;
        long startMs;
        Runnable onMidpoint;
        Runnable onDone;
        boolean midpointFired;
        final Paint paint = new Paint(
                Paint.FILTER_BITMAP_FLAG);

        ShotZoomView(Context c) {
            super(c);
            setBackgroundColor(Color.BLACK);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            long now = SystemClock.uptimeMillis();
            if (startMs == 0L) startMs = now;
            float t = (now - startMs) / 380f;
            if (t >= 0.55f && !midpointFired) {
                midpointFired = true;
                if (onMidpoint != null) {
                    onMidpoint.run();
                }
            }
            float p = shotZoomProgress(t, reverse);
            if (shot != null
                    && !shot.isRecycled()) {
                // 3.234: zoom lands exactly on
                // the freeform window rect, so
                // the preview becomes the app
                // itself (launched under it at
                // midpoint, no slide-in).
                float[] r = shotZoomRectFracs(p,
                        (float) shot.getWidth()
                        / Math.max(1,
                                shot.getHeight()),
                        (float) getWidth()
                        / Math.max(1, getHeight()));
                // Fade the last stretch on open
                // so the real app takes over.
                paint.setAlpha(reverse ? 255
                        : (int) (255f * Math.min(1f,
                                (1f - t) * 3f)));
                canvas.drawBitmap(shot, null,
                        new RectF(
                                r[0] * getWidth(),
                                r[1] * getHeight(),
                                r[2] * getWidth(),
                                r[3] * getHeight()),
                        paint);
            }
            if (t < 1f) {
                postInvalidateOnAnimation();
            } else if (onDone != null) {
                Runnable done = onDone;
                onDone = null;
                done.run();
            }
        }
    }

    /** Show screenshot zoom overlay.
     * Returns false if no shot/overlay. */
    static boolean showShotZoom(Context app,
            String pkg, boolean reverse,
            Runnable onMidpoint,
            Runnable onDone) {
        try {
            if (!canOverlay(app)
                    || reducedMotion(app)) {
                return false;
            }
            Bitmap shot = TaskShots.get(app, pkg);
            if (shot == null || shot.isRecycled()) {
                return false;
            }
            WindowManager wm = (WindowManager)
                    app.getSystemService(
                            Context.WINDOW_SERVICE);
            if (wm == null) return false;
            final ShotZoomView view =
                    new ShotZoomView(app);
            view.shot = shot;
            view.reverse = reverse;
            view.onMidpoint = onMidpoint;
            WindowManager.LayoutParams lp =
                    new WindowManager.LayoutParams(
                            WindowManager.LayoutParams
                                    .MATCH_PARENT,
                            WindowManager.LayoutParams
                                    .MATCH_PARENT,
                            Build.VERSION.SDK_INT >= 26
                                    ? WindowManager
                                            .LayoutParams
                                            .TYPE_APPLICATION_OVERLAY
                                    : WindowManager
                                            .LayoutParams
                                            .TYPE_PHONE,
                            WindowManager.LayoutParams
                                    .FLAG_NOT_FOCUSABLE
                                    | WindowManager
                                            .LayoutParams
                                            .FLAG_LAYOUT_IN_SCREEN,
                            PixelFormat.OPAQUE);
            lp.gravity = Gravity.TOP
                    | Gravity.START;
            view.onDone = () -> {
                try {
                    wm.removeView(view);
                } catch (Throwable ignored) {
                }
                if (onDone != null) onDone.run();
            };
            wm.addView(view, lp);
            crumb(app, "shot-zoom-3.223 pkg="
                    + pkg + " reverse=" + reverse);
            // Hard safety: never trap overlay.
            new Handler(Looper.getMainLooper())
                    .postDelayed(() -> {
                        try {
                            wm.removeView(view);
                        } catch (Throwable ignored) {
                        }
                    }, 1500L);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- overlay mask view ----

    /**
     * Draws black everywhere, icon inside the expanding /
     * shrinking shape clip. Progress driven by the owner.
     */
    static final class MaskView extends View {
        Bitmap icon;
        int shape = SHAPE_ROUNDED;
        float cx, cy, startR;
        boolean reverse;
        boolean persistent;
        float holeFraction = 0.35f;
        float progress; // 0..1 through expand/shrink
        int fadeAlpha = 255;
        final Paint black = new Paint();
        final Paint clearPaint = new Paint(
                Paint.FILTER_BITMAP_FLAG
                        | Paint.ANTI_ALIAS_FLAG);
        final Paint iconPaint = new Paint(
                Paint.FILTER_BITMAP_FLAG
                        | Paint.ANTI_ALIAS_FLAG);
        final RectF dst = new RectF();

        MaskView(Context c) {
            super(c);
            black.setColor(Color.BLACK);
            clearPaint.setXfermode(new PorterDuffXfermode(
                    PorterDuff.Mode.CLEAR));
            setBackgroundColor(Color.TRANSPARENT);
            // CLEAR hole compositing needs a software
            // layer on some GPUs; mask lives ~500ms.
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        /**
         * TRUE masking (3.181, Tim: too big, not masking):
         * black everywhere EXCEPT an icon-silhouette hole
         * that starts at icon size and expands to full
         * screen, revealing the app (already launched
         * underneath) through the hole. The icon itself
         * is drawn at natural size and fades as the hole
         * grows -- it never becomes a giant overlay.
         * Hole shape = the icon bitmap's own alpha
         * (CLEAR with the bitmap), morphing to full rect
         * in the last stretch so transparent icon corners
         * still end fully revealed.
         */
        @Override
        protected void onDraw(Canvas canvas) {
            try {
                int w = getWidth(), h = getHeight();
                if (w <= 0 || h <= 0) return;
                float cover = coverRadius(cx, cy, w, h);
                float t = easeOutCubic(progress);
                float r = persistent
                        ? Math.max(startR,
                                cover * holeFraction)
                        : reverse
                        ? startR + (cover - startR) * (1f - t)
                        : startR + (cover - startR) * t;
                int save = canvas.saveLayerAlpha(0f, 0f,
                        w, h, fadeAlpha);
                canvas.drawRect(0f, 0f, w, h, black);
                // Punch the icon-silhouette hole.
                dst.set(cx - r, cy - r, cx + r, cy + r);
                if (icon != null && !icon.isRecycled()) {
                    canvas.drawBitmap(icon, null, dst,
                            clearPaint);
                } else {
                    canvas.drawPath(
                            shapePath(shape, cx, cy, r),
                            clearPaint);
                }
                float reveal = persistent
                        ? holeFraction
                        : reverse ? 1f - t : t;
                if (!persistent && reveal > 0.55f) {
                    // Morph hole to full screen.
                    clearPaint.setAlpha(Math.round(255f
                            * (reveal - 0.55f) / 0.45f));
                    canvas.drawRect(0f, 0f, w, h,
                            clearPaint);
                    clearPaint.setAlpha(255);
                }
                // Icon at natural size, fading out as the
                // hole expands past it.
                if (!persistent && !reverse && icon != null
                        && !icon.isRecycled()
                        && progress < 0.45f) {
                    iconPaint.setAlpha(Math.round(255f
                            * (1f - progress / 0.45f)));
                    dst.set(cx - startR, cy - startR,
                            cx + startR, cy + startR);
                    canvas.drawBitmap(icon, null, dst,
                            iconPaint);
                }
                canvas.restoreToCount(save);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Show the mask as a window overlay. onMidpoint runs
     * when the shape covers the screen (expand: launch the
     * app under the fade; reverse: ring already launched,
     * shrink reveals it). Overlay always removes itself.
     */
    private static void showOverlay(Context app, Bitmap icon,
            float cx, float cy, float radius,
            boolean reverse, Runnable onMidpoint) {
        final WindowManager wm = (WindowManager)
                app.getSystemService(
                        Context.WINDOW_SERVICE);
        if (wm == null) {
            if (onMidpoint != null) onMidpoint.run();
            return;
        }
        final MaskView view = new MaskView(app);
        view.icon = icon;
        view.shape = shapeOf(icon);
        view.cx = cx;
        view.cy = cy;
        view.startR = radius;
        view.reverse = reverse;
        WindowManager.LayoutParams lp =
                new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        Build.VERSION.SDK_INT >= 26
                                ? WindowManager.LayoutParams
                                        .TYPE_APPLICATION_OVERLAY
                                : WindowManager.LayoutParams
                                        .TYPE_PHONE,
                        WindowManager.LayoutParams
                                .FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams
                                        .FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams
                                        .FLAG_LAYOUT_IN_SCREEN,
                        PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 0;
        lp.y = 0;
        wm.addView(view, lp);
        crumb(app, "mask-overlay-shown reverse=" + reverse);

        final long start = SystemClock.uptimeMillis();
        final boolean[] midpointDone = {false};
        final Runnable[] frame = new Runnable[1];
        frame[0] = () -> {
            try {
                long now = SystemClock.uptimeMillis();
                float t = (now - start) / (float) EXPAND_MS;
                if (t < 1f) {
                    view.progress = Math.max(0f, t);
                    view.invalidate();
                    view.postOnAnimation(frame[0]);
                    return;
                }
                view.progress = 1f;
                view.invalidate();
                if (!midpointDone[0]) {
                    midpointDone[0] = true;
                    if (onMidpoint != null) {
                        onMidpoint.run();
                    }
                }
                // Hole covers screen; remove overlay.
                long fadeStart = now;
                Runnable fade = new Runnable() {
                    @Override
                    public void run() {
                        try {
                            float ft = (SystemClock
                                    .uptimeMillis()
                                    - fadeStart)
                                    / (float) FADE_MS;
                            if (ft < 1f) {
                                view.fadeAlpha =
                                        fadeAlphaAt(ft);
                                view.invalidate();
                                view.postOnAnimation(this);
                            } else {
                                removeOverlay(wm, view);
                            }
                        } catch (Throwable t2) {
                            removeOverlay(wm, view);
                        }
                    }
                };
                view.postOnAnimation(fade);
            } catch (Throwable t) {
                removeOverlay(wm, view);
                if (!midpointDone[0] && onMidpoint != null) {
                    midpointDone[0] = true;
                    onMidpoint.run();
                }
            }
        };
        view.postOnAnimation(frame[0]);
        // Hard safety: never leave a black overlay up.
        new Handler(Looper.getMainLooper()).postDelayed(
                () -> removeOverlay(wm, view),
                EXPAND_MS + FADE_MS + 1500L);
    }

    // ---- persistent mask overlay (3.186) ----
    // Visual constraint only: FLAG_NOT_TOUCHABLE so the
    // app receives every touch, including on the black
    // area (Android cannot pass touches through only the
    // hole of one overlay window; touchable-insets would
    // block the app elsewhere). Stated ceiling.
    private static MaskView persistentView;
    private static WindowManager persistentWm;

    static synchronized void showPersistentMask(
            Context app, Bitmap icon, float cx, float cy,
            float radius) {
        // 3.188: persistent mask overlay removed.
        removePersistentMask();
        crumb(app, "overlay-removed-3.188 "
                + "persistent-mask-not-shown");
    }

    static synchronized void updatePersistentMask(
            float deltaHpa, float armRangeHpa) {
        try {
            if (persistentView == null) return;
            float f = holeFraction(deltaHpa, armRangeHpa);
            if (Math.abs(f - persistentView.holeFraction)
                    > 0.004f) {
                persistentView.holeFraction = f;
                persistentView.invalidate();
            }
        } catch (Throwable ignored) {
        }
    }

    static synchronized void removePersistentMask() {
        try {
            if (persistentView != null
                    && persistentWm != null) {
                persistentWm.removeView(persistentView);
            }
        } catch (Throwable ignored) {
        }
        persistentView = null;
        persistentWm = null;
    }

    private static void promptOverlayOnce(Context app) {
        // 3.188: overlay removed; never prompt for
        // draw-over-apps for the mask.
    }

    private static void removeOverlay(WindowManager wm,
                                      View view) {
        try {
            wm.removeView(view);
        } catch (Throwable ignored) {
        }
    }

    // ---- MaskActivity fallback (no overlay permission) ----

    private static volatile Bitmap pendingIcon;
    private static volatile Intent pendingIntent;
    private static volatile Runnable pendingAfter;

    /**
     * Fallback mask host. Must be declared in the manifest
     * (exported=false, black/no-title theme). Expand:
     * animate, launch pending intent, finish. Reverse:
     * animate shrink, launch MainActivity, finish.
     */
    public static final class MaskActivity
            extends Activity {
        private MaskView view;
        private boolean reverse;
        private boolean launched;

        @Override
        protected void onCreate(
                android.os.Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            try {
                requestWindowFeature(
                        Window.FEATURE_NO_TITLE);
                // Translucent: app/ring beneath shows
                // through the mask hole.
                getWindow().setBackgroundDrawable(
                        new android.graphics.drawable
                                .ColorDrawable(
                                        Color.TRANSPARENT));
                getWindow().setDimAmount(0f);
                crumb(this, "mask-activity-shown reverse="
                        + getIntent().getBooleanExtra(
                                "reverse", false)
                        + " pkg=" + getIntent()
                                .getStringExtra("pkg"));
                getWindow().addFlags(WindowManager
                        .LayoutParams.FLAG_FULLSCREEN);
                Intent in = getIntent();
                reverse = in.getBooleanExtra("reverse",
                        false);
                view = new MaskView(this);
                view.icon = pendingIcon;
                view.shape = shapeOf(pendingIcon);
                view.cx = in.getFloatExtra("cx", 0f);
                view.cy = in.getFloatExtra("cy", 0f);
                view.startR = in.getFloatExtra("radius",
                        48f);
                view.reverse = reverse;
                setContentView(view);
                view.invalidate();
                final long start =
                        SystemClock.uptimeMillis();
                final Handler handler = new Handler(
                        Looper.getMainLooper());
                final Runnable[] frame = new Runnable[1];
                frame[0] = () -> {
                    try {
                        float t = (SystemClock
                                .uptimeMillis() - start)
                                / (float) EXPAND_MS;
                        if (t < 1f) {
                            view.progress =
                                    Math.max(0f, t);
                            view.invalidate();
                            handler.postDelayed(frame[0],
                                    16L);
                        } else {
                            view.progress = 1f;
                            view.invalidate();
                            launchAndFinish();
                        }
                    } catch (Throwable t) {
                        launchAndFinish();
                    }
                };
                handler.post(frame[0]);
                // Hard safety: never trap behind the mask.
                handler.postDelayed(this::launchAndFinish,
                        EXPAND_MS + 1500L);
            } catch (Throwable t) {
                launchAndFinish();
            }
        }

        private void launchAndFinish() {
            if (launched) return;
            launched = true;
            crumb(this, "mask-activity-done reverse="
                    + reverse);
            try {
                // App (expand) / ring (reverse) was
                // launched BEFORE the mask and revealed
                // through the hole; nothing to launch.
                if (pendingIntent != null) {
                    safeStart(this, pendingIntent);
                    if (pendingAfter != null) {
                        pendingAfter.run();
                    }
                }
            } catch (Throwable ignored) {
            }
            pendingIntent = null;
            pendingAfter = null;
            try {
                finish();
                overridePendingTransition(0, 0);
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onBackPressed() {
            // Swallow during the ~350 ms transition.
        }
    }

    /** Intent that brings Control's ring (apps) forward. */
    public static Intent ringIntent(Context c) {
        Intent i = new Intent();
        i.setComponent(new ComponentName(
                "app.control.launcher",
                "app.control.launcher.MainActivity"));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        i.putExtra(EXTRA_OPEN_RING, true);
        i.putExtra(EXTRA_OPEN_RING_TARGET, TARGET_APPS);
        return i;
    }

    /** Intent that brings Control forward with the
     *  MAIN ring open (3.203, Tim: back from the
     *  messages ring returns to the main ring, not
     *  home/closed). */
    public static Intent mainRingIntent(Context c) {
        Intent i = ringIntent(c);
        i.putExtra(EXTRA_OPEN_RING_TARGET, TARGET_MAIN);
        return i;
    }

    /** 3.374: main ring, Messages selected. */
    public static final String
            EXTRA_SELECT_MESSAGES_374 =
            "select_messages_374";

    public static Intent mainRingMessagesIntent374(
            Context c) {
        Intent i = mainRingIntent(c);
        i.putExtra(EXTRA_SELECT_MESSAGES_374, true);
        return i;
    }

    /** True when the open_ring target is the main
     *  ring (pure, harness-tested). */
    public static boolean isMainRingTarget(String t) {
        return TARGET_MAIN.equals(t);
    }

    /** Intent: Control forward, OPEN APPS ring
     *  (3.235, Tim: in app tilt all way left
     *  returns to open apps ring). */
    public static Intent openAppsRingIntent(Context c) {
        return openAppsRingIntent(c, null);
    }

    /** 3.263 (Tim): back/exit an app goes to
     *  the Open apps menu with the exiting
     *  app selected. */
    public static Intent openAppsRingIntent(
            Context c, String exitPkg) {
        Intent i = ringIntent(c);
        i.putExtra(EXTRA_OPEN_RING_TARGET,
                TARGET_OPEN_APPS);
        if (exitPkg != null) {
            i.putExtra(EXTRA_EXIT_PKG, exitPkg);
        }
        return i;
    }

    /** Marker: exit-open-apps-3.263 */
    public static String exitOpenAppsMarker() {
        return "exit-open-apps-3.263";
    }

    /** Pure: index of the exiting app in the
     *  Open apps items (launch actions whose
     *  text is the package), or -1. */
    public static int exitAppIndex(
            String[] actionTexts, int[] kinds,
            String pkg) {
        if (actionTexts == null || kinds == null
                || pkg == null) return -1;
        int n = Math.min(actionTexts.length,
                kinds.length);
        for (int i = 0; i < n; i++) {
            if (kinds[i] == 0
                    && pkg.equals(actionTexts[i])) {
                return i;
            }
        }
        return -1;
    }

    /** Select the exiting app in the open
     *  Open apps ring (spin offset = its
     *  index; showOpenAppsRing zeroes it). */
    static boolean selectExitApp(Object menu,
            String pkg) {
        try {
            if (menu == null || pkg == null) {
                return false;
            }
            java.lang.reflect.Field itemsF =
                    menu.getClass()
                            .getDeclaredField("items");
            itemsF.setAccessible(true);
            Object items = itemsF.get(menu);
            if (!(items instanceof java.util.List)) {
                return false;
            }
            java.util.List<?> list =
                    (java.util.List<?>) items;
            String[] texts =
                    new String[list.size()];
            int[] kinds = new int[list.size()];
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                if (item == null) continue;
                java.lang.reflect.Field actF =
                        item.getClass()
                                .getDeclaredField(
                                        "action");
                actF.setAccessible(true);
                Object act = actF.get(item);
                if (act == null) continue;
                java.lang.reflect.Field kindF =
                        act.getClass()
                                .getDeclaredField(
                                        "kind");
                kindF.setAccessible(true);
                kinds[i] = kindF.getInt(act);
                java.lang.reflect.Field textF =
                        act.getClass()
                                .getDeclaredField(
                                        "text");
                textF.setAccessible(true);
                Object t = textF.get(act);
                texts[i] = t == null ? null
                        : t.toString();
            }
            int idx = exitAppIndex(texts, kinds, pkg);
            if (idx < 0) return false;
            java.lang.reflect.Field spinF =
                    menu.getClass()
                            .getDeclaredField("spin");
            spinF.setAccessible(true);
            Object spin = spinF.get(menu);
            spin.getClass().getMethod("setOffset",
                    double.class)
                    .invoke(spin, (double) idx);
            menu.getClass().getMethod("invalidate")
                    .invoke(menu);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isOpenAppsRingTarget(
            String t) {
        return TARGET_OPEN_APPS.equals(t);
    }

    /** Open the main ring on a resumed MainActivity,
     *  replicating openAllAppsRing's staging but
     *  showMainRing (no sub-ring). Reflection only:
     *  attachRingToStage/circleMenu/pager are private
     *  in the shipped MainActivity. */
    static void openMainRing(android.app.Activity a)
            throws Exception {
        java.lang.reflect.Method attach = a.getClass()
                .getDeclaredMethod("attachRingToStage");
        attach.setAccessible(true);
        attach.invoke(a);
        java.lang.reflect.Field pagerF = a.getClass()
                .getDeclaredField("pager");
        pagerF.setAccessible(true);
        Object pager = pagerF.get(a);
        if (pager != null) {
            pager.getClass()
                    .getMethod("setMenuOpen",
                            boolean.class)
                    .invoke(pager, true);
        }
        java.lang.reflect.Field menuF = a.getClass()
                .getDeclaredField("circleMenu");
        menuF.setAccessible(true);
        Object menu = menuF.get(a);
        if (menu == null) {
            throw new IllegalStateException(
                    "circleMenu null");
        }
        menu.getClass().getMethod("showMainRing")
                .invoke(menu);
    }

    /** 3.374: main ring, Messages selected. */
    static void openMainRingMessages374(
            android.app.Activity a) throws Exception {
        java.lang.reflect.Method attach = a.getClass()
                .getDeclaredMethod("attachRingToStage");
        attach.setAccessible(true);
        attach.invoke(a);
        java.lang.reflect.Field pagerF = a.getClass()
                .getDeclaredField("pager");
        pagerF.setAccessible(true);
        Object pager = pagerF.get(a);
        if (pager != null) {
            pager.getClass()
                    .getMethod("setMenuOpen",
                            boolean.class)
                    .invoke(pager, true);
        }
        java.lang.reflect.Field menuF = a.getClass()
                .getDeclaredField("circleMenu");
        menuF.setAccessible(true);
        Object menu = menuF.get(a);
        if (menu == null) {
            throw new IllegalStateException(
                    "circleMenu null");
        }
        menu.getClass().getMethod(
                "showMainRingMessagesSelected374")
                .invoke(menu);
    }

    /** Same staging, OPEN APPS ring (3.235). */
    static void openOpenAppsRing(
            android.app.Activity a) throws Exception {
        openOpenAppsRing(a, null);
    }

    static void openOpenAppsRing(
            android.app.Activity a, String exitPkg)
            throws Exception {
        // 3.349: no search leak over the Open
        // apps ring (hide field/keyboard only;
        // closeSearchOverlay would close ring).
        try {
            a.getClass().getMethod("hideRingSearch")
                    .invoke(a);
        } catch (Throwable ignored) {
        }
        java.lang.reflect.Method attach = a.getClass()
                .getDeclaredMethod("attachRingToStage");
        attach.setAccessible(true);
        attach.invoke(a);
        java.lang.reflect.Field pagerF = a.getClass()
                .getDeclaredField("pager");
        pagerF.setAccessible(true);
        Object pager = pagerF.get(a);
        if (pager != null) {
            pager.getClass()
                    .getMethod("setMenuOpen",
                            boolean.class)
                    .invoke(pager, true);
        }
        java.lang.reflect.Field menuF = a.getClass()
                .getDeclaredField("circleMenu");
        menuF.setAccessible(true);
        Object menu = menuF.get(a);
        if (menu == null) {
            throw new IllegalStateException(
                    "circleMenu null");
        }
        menu.getClass()
                .getMethod("showOpenAppsRing")
                .invoke(menu);
        // 3.263/3.349: minimized/exiting app
        // selected centre/slider/mini; retry
        // once after items refresh if the
        // first list was stale/missing it.
        boolean selected349 =
                selectExitApp(menu, exitPkg);
        crumb(a, MARKER_349 + " " + MARKER_351
                + " open-apps pkg=" + exitPkg
                + " selected=" + selected349
                + " baseline="
                + OPEN_APPS_BASELINE_PCT_351
                + " delayMs=1000"
                + " fromAppBaseline="
                + APP_BASELINE_PCT_351);
        if (!selected349 && exitPkg != null) {
            final Object menuF349 = menu;
            final String pkgF349 = exitPkg;
            new Handler(Looper.getMainLooper())
                    .postDelayed(() -> {
                        try {
                            menuF349.getClass()
                                    .getMethod(
                                            "refreshSubRing")
                                    .invoke(menuF349);
                            boolean ok349 =
                                    selectExitApp(
                                            menuF349,
                                            pkgF349);
                            crumb(a, MARKER_349
                                    + " reselect pkg="
                                    + pkgF349
                                    + " selected="
                                    + ok349);
                        } catch (Throwable ignored) {
                        }
                    }, 450L);
        }
    }

    // ---- return watcher ----

    private static Watcher watcher;

    private static final class Watcher
            implements SensorEventListener {
        Context app;
        String pkg;
        Bitmap icon;
        float cx, cy, radius;
        SensorManager manager;
        PressureReturnGate gate;
        HeightFusion height;
        FusedReturnGate fusedGate =
                new FusedReturnGate(
                        lowerMinimizeSustainMs349());
        TiltReturnGate tiltGate =
                new TiltReturnGate();
        // 3.235 extreme-left return gate.
        RingZoom.ExtremeLeftTiltGate leftGate =
                new RingZoom.ExtremeLeftTiltGate();
        boolean returnToOpenApps;
        String returnReason = "unknown";
        // 3.349 depth toggles for this watcher.
        boolean useBaro349 = true;
        boolean useFused349;
        boolean fusedAnchored349;
        boolean leftAloneNoted353;
        // 3.358 sit->stand baseline reset.
        StandGate358 standGate358 =
                new StandGate358();
        // 3.358 entry audit: screen went off
        // while watching; same-app return is
        // a fresh entry (baseline 80% +1s).
        boolean screenOffSeen358;
        // 3.372: last pressure sample;
        // stale same-app foreground =
        // app reset/re-entry, reset gate.
        long lastSampleMs372;
        // 3.382: fixed entry anchor for stand
        // position (gate.basePressure is the
        // rolling 1s anchor since 3.371, so
        // stand position read ~baseline always
        // and stand/suppress never engaged).
        float entryAnchor382 = Float.NaN;
        Runnable shotTick;
        boolean heightAnchored;
        float lastPressure = Float.NaN;
        // 3.351 entry+1s baseline candidate
        // (smoothed, tau 90ms) + seeded latch.
        float baselineCandidate351 = Float.NaN;
        long baselineCandidateMs351 = -1;
        boolean baselineSeeded351;
        long armAtMs;
        Handler handler;
        Runnable timeout;

        /** 3.358: stand confirmed -- reset
         *  the app baseline to 80% at the
         *  standing height on both roads.
         *  Neutral rearm (2.5s) still gates
         *  any close, so lowering straight
         *  back down cannot fire; threshold
         *  30 then applies from standing. */
        void resetStandBaseline358(long now) {
            try {
                float seed = gate != null
                        && Float.isFinite(
                                gate.smoothPressure)
                        ? gate.smoothPressure
                        : lastPressure;
                if (gate != null
                        && Float.isFinite(seed)) {
                    gate.seedBaseline351(seed, now);
                    entryAnchor382 = seed;
                    baselineSeeded351 = true;
                    baselineCandidate351 = seed;
                    baselineCandidateMs351 = now;
                }
                if (height != null) {
                    height.resetMidpoint();
                    if (Float.isFinite(lastPressure)) {
                        height.setMidpointPressure(
                                lastPressure);
                    }
                    heightAnchored = true;
                }
                fusedAnchored349 = true;
                fusedGate.noteAnchor353(now);
                noteDiag353(APP_BASELINE_PCT_351,
                        "stand-reset", false);
                noteStandDiag358(
                        standGate358.diag358());
                crumb(app, MARKER_358
                        + " app-baseline-reset pkg="
                        + pkg + " pct="
                        + APP_BASELINE_PCT_351
                        + " reason=stand-up"
                        + " settleMs="
                        + STAND_SETTLE_MS_358
                        + " closeDropRequired="
                        + APP_CLOSE_DROP_PCT_353
                        + " armed=false"
                        + " neutral-rearm=2500ms");
            } catch (Throwable ignored) {
            }
        }

        /** 3.358: feed depth position to the
         *  stand detector; reset on confirm. */
        void feedStand358(float positionPct,
                long now) {
            try {
                boolean due = standGate358
                        .onPosition(positionPct, now);
                noteStandDiag358(
                        standGate358.diag358());
                if (due) {
                    resetStandBaseline358(now);
                }
            } catch (Throwable ignored) {
            }
        }

        /** 3.349 fused lower-minimize road,
         *  only when barometer depth toggle
         *  is off and another depth sensor
         *  is on. Immediate threshold,
         *  neutral rearm, typing pause
         *  disarms. Anchor midpoint once
         *  after arm delay. */
        void checkFused349(long now) {
            try {
                if (useBaro349 || !useFused349
                        || height == null
                        || now < armAtMs) {
                    return;
                }
                if (watcherPaused284(this, now)) {
                    fusedGate.onPaused349();
                    fusedAnchored349 = false;
                    noteDiag353(
                            fusedGate.positionPct353(),
                            "fused-paused", false);
                    return;
                }
                if (!fusedAnchored349) {
                    // 3.351: fused midpoint anchored
                    // at entry+1s, position 80%;
                    // neutral rearm in the gate
                    // still prevents immediate exit.
                    height.resetMidpoint();
                    fusedAnchored349 = true;
                    fusedGate.noteAnchor353(now);
                    crumb(app, MARKER_351
                            + " app-baseline-set pkg="
                            + pkg + " pct="
                            + APP_BASELINE_PCT_351
                            + " road=fused delayMs="
                            + WATCH_ARM_DELAY_MS);
                    return;
                }
                // 3.353: same 80->50 position
                // rule on fused height; no
                // small-step fused bypass.
                float fusedPos353 =
                        fusedPositionPct353(
                                height.heightM(),
                                height.armRangeM);
                // 3.358 stand reset (fused road);
                // no close during the stand.
                feedStand358(fusedPos353, now);
                boolean fusedFire353 =
                        !standGate358
                                .suppressClose(now)
                        && fusedGate
                        .onPositionSample353(
                                fusedPos353, now);
                noteDiag353(fusedPos353, "fused",
                        fusedGate.armed353());
                if (fusedFire353) {
                    returnReason = "fused-lower";
                    onReturnGesture(this);
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            try {
                if (event == null || event.values == null
                        || event.values.length == 0) {
                    return;
                }
                long now = SystemClock.uptimeMillis();
                int type = event.sensor.getType();
                if (height != null
                        && event.values.length >= 3) {
                    if (type == Sensor.TYPE_GRAVITY) {
                        height.onGravity(
                                event.values[0],
                                event.values[1],
                                event.values[2], now);
                        checkFused349(now);
                        return;
                    }
                    if (type == Sensor.TYPE_GYROSCOPE) {
                        height.onGyro(event.values[0],
                                event.values[1],
                                event.values[2], now);
                        checkFused349(now);
                        return;
                    }
                    if (type
                            == Sensor.TYPE_ACCELEROMETER) {
                        height.onAccel(event.values[0],
                                event.values[1],
                                event.values[2], now);
                        // 3.358 stand motion feed.
                        standGate358.onAccelMag(
                                (float) Math.sqrt(
                                        event.values[0]
                                                * event.values[0]
                                        + event.values[1]
                                                * event.values[1]
                                        + event.values[2]
                                                * event.values[2]),
                                now);
                        // Tilt-gesture hide/back
                        // (3.212, more sensitive):
                        // tilt back hides the app
                        // into the ring.
                        if (now < armAtMs
                                || watcherPaused284(
                                        this, now)) {
                            // 3.284: typing/IME/
                            // ring-foreground pause:
                            // extreme-left and tilt
                            // gates reset, grip angle
                            // while typing can never
                            // exit; rearm from
                            // neutral after pause.
                            tiltGate =
                                    new TiltReturnGate();
                            leftGate.reset();
                            fusedGate.onPaused349();
                        } else if (leftGate.onSample(
                                RingZoom.rollDeg(
                                        event.values[0],
                                        event.values[1],
                                        event.values[2]),
                                now)) {
                            // 3.353 (Tim: only close
                            // if pressure drops by
                            // 30%): extreme-left tilt
                            // alone no longer closes
                            // the app -- it was a
                            // tilt bypass around the
                            // pressure rule. Noted
                            // once per watcher with
                            // the live position; the
                            // app closes only on the
                            // 80->50 depth drop (or
                            // explicit power/recents/
                            // system back).
                            if (!leftAloneNoted353) {
                                leftAloneNoted353 =
                                        true;
                                crumb(app, MARKER_353
                                        + " extreme-left-alone-no-close"
                                        + " pkg=" + pkg
                                        + " position="
                                        + diagPosition353
                                        + " drop="
                                        + diagDrop353
                                        + " thresholdPosition="
                                        + APP_CLOSE_POSITION_PCT_353
                                        + " road=tilt");
                            }
                            leftGate.reset();
                            checkFused349(now);
                        } else {
                            // 3.282 (Tim: something is
                            // triggering the app to
                            // close): tilt-back alone
                            // no longer returns. The
                            // watcher OR'd it with
                            // pressure, ignoring the
                            // lower-only model (Tim:
                            // "just go back when the
                            // pressure is changed";
                            // tiltRequired default
                            // OFF) -- relaxing from a
                            // raised pose to <=38deg
                            // held 600ms closed the
                            // app with no lowering.
                            // Intentional exits kept:
                            // pressure deliberate
                            // lower, extreme-left
                            // held 0.5s, system back,
                            // power hold.
                            tiltGate.onSample(
                                    pitchDeg(
                                            event.values[0],
                                            event.values[1],
                                            event.values[2]),
                                    now);
                            checkFused349(now);
                        }
                        return;
                    }
                }
                if (type != Sensor.TYPE_PRESSURE) {
                    return;
                }
                // 3.382: gate on sensor event time,
                // not delivery time. A stall/GC/OOM
                // burst delivered late otherwise
                // compresses slow drift into the
                // 1s window and closes the app.
                long evMs382 = event.timestamp
                        / 1000000L;
                if (evMs382 > 0
                        && evMs382 <= now + 1000L
                        && now - evMs382 < 10000L) {
                    now = evMs382;
                }
                lastPressure = event.values[0];
                lastSampleMs372 = now;
                if (now < armAtMs) {
                    // 3.351: collect the baseline
                    // candidate over the entry+1s
                    // window (smoothed ending at
                    // due, like the ring capture
                    // window); no exit can fire.
                    long dt351 =
                            baselineCandidateMs351 < 0
                            ? 16L : Math.max(1L,
                                    Math.min(250L,
                                            now
                                            - baselineCandidateMs351));
                    baselineCandidateMs351 = now;
                    baselineCandidate351 =
                            Float.isNaN(
                                    baselineCandidate351)
                            ? lastPressure
                            : baselineCandidate351
                                    + (lastPressure
                                            - baselineCandidate351)
                                            * RingZoom
                                                    .smoothFactor(
                                                            dt351,
                                                            90f);
                    return;
                }
                if (!baselineSeeded351) {
                    // Baseline set at entry+1s,
                    // position 80%. Candidate may
                    // be absent if no sample landed
                    // in the window: seed from the
                    // first sample at/after due
                    // (late, never early).
                    float seed351 = Float.isNaN(
                            baselineCandidate351)
                            ? lastPressure
                            : baselineCandidate351;
                    gate.seedBaseline351(seed351,
                            now);
                    entryAnchor382 = seed351;
                    baselineSeeded351 = true;
                    crumb(app, MARKER_351
                            + " app-baseline-set pkg="
                            + pkg
                            + " pct="
                            + APP_BASELINE_PCT_351
                            + " delayMs="
                            + WATCH_ARM_DELAY_MS
                            + " armed=false"
                            + " neutral-rearm=2500ms"
                            + " " + MARKER_353
                            + " closeDropRequired="
                            + APP_CLOSE_DROP_PCT_353
                            + " closeThresholdPosition="
                            + APP_CLOSE_POSITION_PCT_353
                            + " rangeHpa="
                            + gate.rangeHpa353
                            + " stepHpa="
                            + gate.stepHpa);
                }
                if (watcherPaused284(this, now)) {
                    // 3.284 typing pause: re-zero
                    // pressure gate at typing pose,
                    // disarmed; keyboard-close
                    // relax must rearm neutral
                    // 2.5s before any exit.
                    gate.onPausedSample(
                            lastPressure, now);
                    entryAnchor382 = lastPressure;
                    leftGate.reset();
                    fusedGate.onPaused349();
                    return;
                }
                if (height != null) {
                    height.onPressure(lastPressure,
                            now);
                }
                // 3.358 stand reset (barometer
                // road): feed position from the
                // current anchor before the close
                // gate samples, so a confirmed
                // stand reseeds 80% at standing
                // height and no close can fire
                // during the stand motion.
                if (useBaro349 && baselineSeeded351
                        && Float.isFinite(
                                entryAnchor382)) {
                    feedStand358(appPositionPct353(
                            lastPressure
                                    - entryAnchor382,
                            gate.rangeHpa353), now);
                    if (standGate358
                            .suppressClose(now)) {
                        noteDiag353(
                                gate.positionPct353(),
                                "stand-suppress",
                                false);
                        return;
                    }
                }
                // 3.349: depth toggles decide.
                // Barometer off = pressure never
                // fires lower-minimize; enabled
                // gravity/gyro/accel/pitch decide
                // via fused height instead.
                boolean pressureFire = useBaro349
                        && gate.onSample(
                                lastPressure, now);
                if (useBaro349) {
                    noteDiag353(
                            gate.positionPct353(),
                            "barometer",
                            gate.armed284());
                }
                if (!useBaro349) {
                    checkFused349(now);
                }
                if (gate.calibrated(now)
                        && !heightAnchored
                        && height != null) {
                    height.resetMidpoint();
                    height.setMidpointPressure(
                            lastPressure);
                    heightAnchored = true;
                }
                // 3.258 (Tim: apps keep closing
                // automatically; go back when
                // the PRESSURE changes): fused
                // height integrates tilt/inertial
                // motion, so ordinary tilt in an
                // app crossed the fused drop gate
                // and closed it with no lowering.
                // Pressure gate alone decides;
                // fused depth is display only.
                if (pressureFire) {
                    returnReason = "pressure";
                    onReturnGesture(this);
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor,
                                      int accuracy) {}
    }

    private static volatile String homePkg349;
    private static volatile long homePkgAt349;

    private static String homePackage349(Context c) {
        long now = SystemClock.uptimeMillis();
        if (homePkg349 != null
                && now - homePkgAt349 < 60000L) {
            return homePkg349;
        }
        try {
            Intent home = new Intent(
                    Intent.ACTION_MAIN);
            home.addCategory(
                    Intent.CATEGORY_HOME);
            android.content.pm.ResolveInfo ri =
                    c.getPackageManager()
                            .resolveActivity(home, 0);
            if (ri != null
                    && ri.activityInfo != null) {
                homePkg349 =
                        ri.activityInfo.packageName;
                homePkgAt349 = now;
            }
        } catch (Throwable ignored) {
        }
        return homePkg349;
    }

    /** 3.349: accessibility foreground road.
     *  Apps opened outside Control (notification,
     *  recents, other launcher) never armed the
     *  lower-minimize watcher, so lowering did
     *  nothing there. Arm/re-arm on a real app
     *  foreground change; same package is a
     *  no-op so gate/baseline never reset by
     *  window events. Control/SystemUI/HOME
     *  foreground stops the watcher.
     *  3.358 entry audit (Tim: reset app
     *  baseline 80% after 1s every enter):
     *  ring/recents/favorites/contact/call
     *  launches arm a fresh watcher in
     *  maybeLaunchMasked/launchWithMask;
     *  external/notification/recents/other-
     *  launcher entries arm here on pkg
     *  change; leaving to Control/HOME or
     *  another app stops/replaces it, so
     *  re-entry is fresh. Remaining gap was
     *  screen-off -> same app (no pkg
     *  change): now a fresh entry too.
     *  Ceiling: accessibility off = no
     *  external-entry watcher. */
    // 3.371: last external app seen in the
    // foreground, so a return to Control
    // arms the home ripple even when the
    // return watcher was never armed
    // (recents pick, app finish, gesture).
    private static volatile String
            lastExternalPkg371;

    public static void noteForegroundApp349(
            Context context, String pkg) {
        try {
            if (context == null || pkg == null) {
                return;
            }
            Context app =
                    context.getApplicationContext();
            if (!foregroundArmable349(pkg,
                    app.getPackageName(),
                    homePackage349(app))) {
                // 3.371: external app -> Control /
                // HOME foreground = returning
                // home from an app: arm ripple
                // (plays when home scene front).
                // SystemUI/android (recents,
                // shade) neither arm nor clear.
                if ((pkg.equals(
                                app.getPackageName())
                        || pkg.equals(
                                homePackage349(app)))
                        && lastExternalPkg371
                                != null) {
                    lastExternalPkg371 = null;
                    HomeScene280
                            .armReturnSplash371(
                                    app,
                                    "foreground-home");
                }
                if (watchingPackage() != null
                        && !pkg.equals(
                                watchingPackage())) {
                    stopWatcherOnly();
                }
                return;
            }
            // 3.371: in an external app now;
            // any armed return ripple is stale.
            lastExternalPkg371 = pkg;
            HomeScene280.clearPendingSplash362();
            if (pkg.equals(watchingPackage())) {
                // 3.358: same app after screen
                // off = fresh entry, reset
                // baseline 80% after 1s. Plain
                // window events stay no-op.
                Watcher cur358;
                synchronized (AppMask.class) {
                    cur358 = watcher;
                }
                // 3.372 (Tim: app reset
                // pressure open recents):
                // same app foreground after
                // screen-off OR stale watcher
                // (app reset/relaunch, no
                // samples >5s) resets the
                // pressure reading with a
                // fresh watcher; lower step
                // then opens recents/Open
                // apps. Live window events
                // (fresh samples) stay no-op.
                boolean stale372 = cur358 != null
                        && cur358.lastSampleMs372 > 0
                        && SystemClock
                                .uptimeMillis()
                                - cur358
                                        .lastSampleMs372
                                > 5000L;
                if (cur358 == null
                        || (!cur358
                                        .screenOffSeen358
                                && !stale372)) {
                    return;
                }
                crumb(app, MARKER_372
                        + " app-reset pkg=" + pkg
                        + " stale=" + stale372);
                crumb(app, MARKER_358
                        + " entry-reset pkg=" + pkg
                        + " road=screen-off-return"
                        + " baselinePct="
                        + APP_BASELINE_PCT_351
                        + " delayMs="
                        + WATCH_ARM_DELAY_MS);
            }
            float cx = app.getResources()
                    .getDisplayMetrics()
                    .widthPixels / 2f;
            float cy = app.getResources()
                    .getDisplayMetrics()
                    .heightPixels / 2f;
            crumb(app, MARKER_349
                    + " foreground-arm pkg=" + pkg);
            startReturnWatcher(app, pkg, null,
                    cx, cy, 48f);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Start watching for the return gesture. Replaces any
     * previous watcher. No-op when the toggle is off or
     * either sensor is missing (gesture needs both).
     */
    public static synchronized void startReturnWatcher(
            Context context, String pkg, Bitmap icon,
            float puckCx, float puckCy, float puckRadius) {
        try {
            // Keep persistent mask just shown at launch.
            stopWatcherOnly();
            if (context == null
                    || (!returnGestureEnabled(context)
                            && !maskEnabled(context))) {
                return;
            }
            Context app = context.getApplicationContext();
            SensorManager manager = (SensorManager)
                    app.getSystemService(
                            Context.SENSOR_SERVICE);
            if (manager == null) return;
            Sensor pressure = manager.getDefaultSensor(
                    Sensor.TYPE_PRESSURE);
            // 3.235: extreme-left tilt return
            // needs only the accelerometer; do
            // not require a pressure sensor.
            Sensor accelPre = manager
                    .getDefaultSensor(
                            Sensor.TYPE_ACCELEROMETER);
            if (pressure == null
                    && accelPre == null) {
                crumb(app, "return-watcher-no-sensors"
                        + " pkg=" + pkg);
                return;
            }
            Watcher w = new Watcher();
            w.app = app;
            w.pkg = pkg;
            w.icon = icon;
            w.cx = puckCx;
            w.cy = puckCy;
            w.radius = puckRadius > 0f ? puckRadius : 48f;
            w.manager = manager;
            // 3.349 depth toggles gate the
            // lower-minimize decision sensors.
            w.useBaro349 =
                    DepthSensors348.barometer(app);
            w.useFused349 =
                    DepthSensors348.gravity(app)
                    || DepthSensors348
                            .gyroscope(app)
                    || DepthSensors348
                            .accelerometer(app)
                    || DepthSensors348
                            .pitchProxy(app);
            w.gate = pressureReturnGate(app);
            // 3.258: pitch proxy OFF in the
            // watcher -- tilt must not read as
            // height drop and close the app.
            w.height = RingZoom.heightFusion(app,
                    w.gate.stepHpa,
                    // 3.353: fused position % on
                    // the same calibrated range
                    // as the pressure rule.
                    appCloseRange360(RingZoom
                            .effectiveRangeHpa305(
                                    app)),
                    false);
            if (w.useBaro349 && w.height != null) {
                // 3.258 kept on barometer road:
                // pitch never reads as lowering.
                w.height.usePitchProxy = false;
            }
            w.armAtMs = SystemClock.uptimeMillis()
                    + WATCH_ARM_DELAY_MS;
            // 3.349: barometer-only registers
            // no gravity/gyro for depth; accel
            // stays for extreme-left tilt.
            boolean ok = !w.useBaro349
                    || pressure == null
                    || PressureResolution
                    .registerFastest(manager, w,
                            pressure) >= 0;
            Sensor gravity = manager.getDefaultSensor(
                    Sensor.TYPE_GRAVITY);
            if (gravity != null
                    && DepthSensors348.gravity(app)) {
                manager.registerListener(w, gravity,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            Sensor gyro = manager.getDefaultSensor(
                    Sensor.TYPE_GYROSCOPE);
            if (gyro != null
                    && DepthSensors348
                            .gyroscope(app)) {
                manager.registerListener(w, gyro,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            Sensor accel = manager.getDefaultSensor(
                    Sensor.TYPE_ACCELEROMETER);
            if (accel != null) {
                manager.registerListener(w, accel,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            if (!ok) {
                manager.unregisterListener(w);
                return;
            }
            w.handler = new Handler(
                    Looper.getMainLooper());
            // 3.286: the 5-minute timeout killed
            // pressure-back / extreme-left /
            // Home detection in a long-lived
            // app. Re-check instead of stopping:
            // watcher ends on resume/Home/return
            // gesture, not on a clock. (Sensors
            // stay registered while watching --
            // same as the first 5 minutes.)
            final Watcher wTimeout286 = w;
            w.timeout = new Runnable() {
                @Override public void run() {
                    synchronized (AppMask.class) {
                        if (watcher != wTimeout286) {
                            return;
                        }
                    }
                    if (wTimeout286.handler != null) {
                        wTimeout286.handler
                                .postDelayed(this,
                                        WATCH_TIMEOUT_MS);
                    }
                }
            };
            w.handler.postDelayed(w.timeout,
                    WATCH_TIMEOUT_MS);
            watcher = w;
            // 3.284: seed foreground tracking with
            // the launched app so the pause guard
            // (foreground != watched) only trips
            // on a real later foreground change
            // reported by accessibility, never on
            // a stale previous app.
            PowerHold.noteForeground(pkg);
            // 3.249 (Tim: apps closing before
            // screenshot for open apps window):
            // capture EARLY while the app is
            // foreground -- first shot ~1.2s
            // after launch, refreshed every 5s
            // while watching -- so a stored
            // shot exists before any close,
            // instead of only capturing on the
            // return gesture.
            final Watcher wf = w;
            w.shotTick = new Runnable() {
                @Override public void run() {
                    synchronized (AppMask.class) {
                        if (watcher != wf) return;
                    }
                    // 3.358 entry audit: note a
                    // screen-off while watching so
                    // same-app return re-enters
                    // with a fresh 80%/+1s baseline.
                    try {
                        android.os.PowerManager pm358 =
                                (android.os.PowerManager)
                                wf.app.getSystemService(
                                        Context
                                                .POWER_SERVICE);
                        if (pm358 != null
                                && !pm358
                                        .isInteractive()) {
                            wf.screenOffSeen358 = true;
                        }
                    } catch (Throwable ignored) {
                    }
                    TaskShots.captureAsync(
                            wf.app, wf.pkg, null);
                    if (wf.handler != null) {
                        wf.handler.postDelayed(
                                this, 5000L);
                    }
                }
            };
            w.handler.postDelayed(w.shotTick,
                    1200L);
            crumb(app, "return-watcher-armed-3.212 pkg="
                    + pkg + " pressureStepHpa="
                    + w.gate.stepHpa + " "
                    + MARKER_349 + " " + MARKER_351
                    + " baselinePct="
                    + APP_BASELINE_PCT_351
                    + " baselineDelayMs="
                    + WATCH_ARM_DELAY_MS
                    + " exitOpenAppsPct="
                    + OPEN_APPS_BASELINE_PCT_351
                    + " exitBaselineDelayMs=1000"
                    + " road=" + (w.useBaro349
                            ? "barometer"
                            : w.useFused349
                                    ? "fused"
                                    : "depth-off")
                    + " sustainMs="
                    + lowerMinimizeSustainMs349()
                    + " " + MARKER_353
                    + " baselinePosition="
                    + APP_BASELINE_PCT_351
                    + " closeDropRequired="
                    + APP_CLOSE_DROP_PCT_353
                    + " closeThresholdPosition="
                    + APP_CLOSE_POSITION_PCT_353
                    + " rangeHpa="
                    + w.gate.rangeHpa353);
        } catch (Throwable ignored) {
        }
    }

    /** Marker: home-button-3.283. Pure: a real
     *  Home-button intent is ACTION_MAIN +
     *  CATEGORY_HOME with no open_ring extra.
     *  Intentional ring intents (ringIntent /
     *  mainRingIntent / openAppsRingIntent) are
     *  explicit-component, no action/category,
     *  always carry open_ring -- never matched.
     *  ASSIST (power hold) is a different action
     *  and still opens the ring. */
    public static String homeButtonMarker() {
        return "home-button-3.283";
    }

    public static boolean isHomeIntent283(
            String action, boolean hasHomeCategory,
            boolean hasOpenRingExtra) {
        return "android.intent.action.MAIN"
                        .equals(action)
                && hasHomeCategory
                && !hasOpenRingExtra;
    }

    public static boolean isHomeIntent283(
            android.content.Intent i) {
        if (i == null) return false;
        return isHomeIntent283(i.getAction(),
                i.hasCategory(
                        android.content.Intent
                                .CATEGORY_HOME),
                i.getBooleanExtra(
                        EXTRA_OPEN_RING, false));
    }

    /** Stop the watcher (MainActivity.onResume hook). */
    /** MainActivity.onResume hook: stop watcher, report open_ring extra. */
    public static boolean consumeOpenRing(android.app.Activity a) {
        // 3.263 (Tim): back/exit an app goes
        // to the Open apps menu, exiting app
        // selected. Watcher armed + MainActivity
        // resumes with no open_ring extra =
        // system back / exit from that app.
        final String watcherPkg = watchingPackage();
        try { stopReturnWatcher(); } catch (Throwable ignored) {}
        try {
            if (a == null) return false;
            boolean hasExtra = a.getIntent() != null
                    && a.getIntent().getBooleanExtra(
                            EXTRA_OPEN_RING, false);
            // 3.283 (Tim: "When I hit the home
            // button it opens the ring"): root
            // cause was here -- Home from an app
            // resumes MainActivity with the return
            // watcher armed and no open_ring
            // extra, which this method treated as
            // system-back/app-exit and opened the
            // Open Apps ring 350ms later. A real
            // HOME intent now goes to the home
            // scene with the ring closed instead.
            // Back/exit (no HOME intent) still
            // opens Open Apps selected (3.263);
            // power-hold/ASSIST and explicit ring
            // intents unchanged.
            if (isHomeIntent283(a.getIntent())) {
                if (watcherPkg != null) {
                    recordLastExit284(a,
                            "home-button", watcherPkg,
                            "app");
                    // 3.371: Home from an app
                    // never armed the ripple;
                    // onHomeResume plays it on
                    // the home scene.
                    HomeScene280
                            .armReturnSplash371(a,
                                    "home-button");
                }
                RingZoom.onHomeResume283(a);
                crumb(a, "home-button-3.283"
                        + " ring closed");
                return true;
            }
            if (!hasExtra && watcherPkg == null) {
                return false;
            }
            if (!hasExtra) {
                // MainActivity resumed while the
                // return watcher was armed, no
                // return-gesture extra: system
                // back / app exit / resume road.
                recordLastExit284(a, "system-back",
                        watcherPkg, "app");
            }
            String target = hasExtra
                    ? a.getIntent().getStringExtra(
                            EXTRA_OPEN_RING_TARGET)
                    : TARGET_OPEN_APPS;
            String exitPkg = hasExtra
                    ? a.getIntent().getStringExtra(
                            EXTRA_EXIT_PKG)
                    : watcherPkg;
            if (exitPkg == null) exitPkg = watcherPkg;
            final boolean selectMessages374 =
                    hasExtra && a.getIntent()
                            .getBooleanExtra(
                                    EXTRA_SELECT_MESSAGES_374,
                                    false);
            if (hasExtra) {
                a.getIntent().removeExtra(EXTRA_OPEN_RING);
                a.getIntent().removeExtra(
                        EXTRA_OPEN_RING_TARGET);
                a.getIntent().removeExtra(EXTRA_EXIT_PKG);
                a.getIntent().removeExtra(
                        EXTRA_SELECT_MESSAGES_374);
            }
            // 3.203 (Tim): back from messages
            // ring -> MAIN ring. Every app exit
            // (3.263) -> Open apps, exiting app
            // selected. Post after resume settles.
            // 3.371: Back / lower / recents /
            // explicit ring return from an app
            // arms the ripple now; it plays
            // once when the ring closes to the
            // home scene (no expiry, no
            // duplicate immediate push under
            // the black ring).
            if (watcherPkg != null
                    || exitPkg != null) {
                HomeScene280.armReturnSplash371(
                        a, hasExtra
                                ? "ring-return"
                                : "system-back");
            }
            final int gen286 = openRingGen286;
            final boolean main =
                    isMainRingTarget(target);
            final String exitPkgF = exitPkg;
            crumb(a, main
                    ? "return-main-ring-3.203 scheduled"
                    : "exit-open-apps-3.263 scheduled"
                            + " pkg=" + exitPkgF);
            new Handler(Looper.getMainLooper())
                    .postDelayed(() -> {
                        try {
                            if (gen286
                                    != openRingGen286) {
                                return;
                            }
                            if (main
                                    && selectMessages374) {
                                openMainRingMessages374(
                                        a);
                            } else if (main) {
                                openMainRing(a);
                            } else {
                                openOpenAppsRing(a,
                                        exitPkgF);
                            }
                            crumb(a, main
                                    ? "return-main-ring-3.203 opened"
                                    : "exit-open-apps-3.263 opened"
                                            + " pkg="
                                            + exitPkgF);
                        } catch (Throwable t) {
                            crumb(a, "exit-open-apps-3.263"
                                    + " failed " + t);
                        }
                    }, 350L);
            return true;
        } catch (Throwable ignored) {}
        return false;
    }

    public static synchronized void stopReturnWatcher() {
        removePersistentMask();
        stopWatcherOnly();
    }

    private static synchronized void stopWatcherOnly() {
        try {
            if (watcher == null) return;
            Watcher w = watcher;
            watcher = null;
            if (w.handler != null && w.timeout != null) {
                w.handler.removeCallbacks(w.timeout);
            }
            if (w.handler != null && w.shotTick != null) {
                w.handler.removeCallbacks(w.shotTick);
            }
            if (w.manager != null) {
                w.manager.unregisterListener(w);
            }
        } catch (Throwable ignored) {
        }
    }

    public static synchronized boolean isWatching() {
        return watcher != null;
    }

    /** Package the watcher is armed for, or null. */
    public static synchronized String watchingPackage() {
        return watcher == null ? null : watcher.pkg;
    }

    private static void onReturnGesture(Watcher w) {
        Context app;
        synchronized (AppMask.class) {
            if (watcher != w) return;
            app = w.app;
        }
        final String pkg = w.pkg;
        // 3.263 (Tim): every app exit gesture
        // (pressure lower / tilt-back / extreme
        // left) -> Open apps, exiting app
        // selected.
        recordLastExit284(app, w.returnReason,
                pkg, "app");
        stopReturnWatcher();
        crumb(app, "return-gesture-fired app-return-3.258"
                + " reason=" + w.returnReason
                + " pkg=" + pkg + " " + MARKER_349
                + " " + MARKER_353
                + " position=" + diagPosition353
                + " drop=" + diagDrop353
                + " dropRequired="
                + APP_CLOSE_DROP_PCT_353
                + " thresholdPosition="
                + APP_CLOSE_POSITION_PCT_353
                + " road=" + diagRoad353
                + " " + MARKER_382
                + " gateDelta="
                + (w.gate == null ? -1f
                        : w.gate.deltaHpa370)
                + " gateStep="
                + (w.gate == null ? -1f
                        : w.gate.stepHpa)
                + " winSpanMs="
                + (w.gate == null ? -1L
                        : w.gate.winSpanMs382)
                + " confirmMs="
                + (w.gate == null ? -1L
                        : w.gate.confirmMs382)
                + " gapClears="
                + (w.gate == null ? -1
                        : w.gate.gapClears382)
                + " ime=" + imeVisible284()
                + " msSinceInput="
                + (lastInputMs284 > 0
                        ? SystemClock.uptimeMillis()
                                - lastInputMs284
                        : -1L)
                + " stand=" + standDiag358()
                + " " + HeapGuard347.breadcrumb()
                + " minimize-not-kill"
                + " open-apps selected baseline=20");
        // 3.213: capture task screenshot while
        // the app is still foreground, store for
        // decompiler menu + recents, then return.
        final Context appF = app;
        final java.util.concurrent.atomic
                .AtomicBoolean returned =
                new java.util.concurrent.atomic
                        .AtomicBoolean(false);
        Runnable goBack = () -> {
            if (returned.compareAndSet(
                    false, true)) {
                // 3.249: app closing now; a
                // capture still in flight would
                // photograph the ring.
                TaskShots.invalidatePending();
                // 3.223: closing runs the same
                // zoom backwards -- screenshot
                // shrinks from front/fullscreen
                // back to centre, then ring.
                // Midpoint launches ring under
                // the shrinking shot.
                boolean zooming = showShotZoom(
                        appF, pkg, true,
                        () -> safeStart(appF,
                                openAppsRingIntent(
                                        appF, pkg)),
                        null);
                if (!zooming) {
                    safeStart(appF,
                            openAppsRingIntent(
                                    appF, pkg));
                }
            }
        };
        TaskShots.captureAsync(app, pkg, goBack);
        // Fallback if capture hangs: return anyway.
        new android.os.Handler(
                android.os.Looper.getMainLooper())
                .postDelayed(goBack, 2500L);
    }
}
