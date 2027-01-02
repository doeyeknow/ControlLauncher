package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Camera;
import android.graphics.Matrix;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.graphics.Path;
import android.graphics.RectF;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.WeakHashMap;

/**
 * Ring zoom transitions + pressure-sensor zoom (3.162).
 *
 * Transitions: entering a submenu zooms INTO the icon that
 * was chosen -- the submenu ring starts small, centred on
 * that icon, and expands out to full ring geometry. Going
 * back is the reverse read: the parent ring starts zoomed
 * in toward that icon (scale > 1, shifted toward it) and
 * settles out to identity, so it feels like zooming back
 * out of the icon. The transform is applied to the canvas
 * in CircleMenuView.drawMenu around ONLY the ring itself
 * (drawPucks + drawCenterLabel: pucks, arcs, hub, labels)
 * -- 3.174 (Tim): only the ring zooms. The scrim/background,
 * walkie PTT button, slide area, letter index, submenu/
 * category strip and letter callout draw outside the
 * transform at identity, as do page content and the search
 * field (separate views, never canvas-scaled). Ring size
 * setting / auto-fit geometry (RingScale, SearchRingFit)
 * is untouched: we scale the finished ring drawing, we do
 * not change geometry or hit testing. Touch is never blocked:
 * the animation is draw-only, a touch DOWN cancels it to
 * identity immediately, and a new transition replaces any
 * in-flight one (rapid input). Reduced motion
 * (animator_duration_scale == 0) skips the animation.
 *
 * Pressure zoom (experimental, default OFF): barometric
 * pressure barely changes when a phone moves toward or
 * away from its user horizontally; what it reliably senses
 * is height change (~0.12 hPa per metre) plus handling
 * noise. So: baseline is calibrated over the first second
 * after the ring opens, the signal is smoothed, a trigger
 * needs a sustained delta past threshold, hysteresis
 * re-arms only near baseline, and a cooldown stops
 * repeat firing. Default direction (3.173, Tim):
 * RAISE phone = select/zoom in (pressure FALLS),
 * LOWER phone = back/zoom out (pressure RISES);
 * invertible in settings. Continuous scale matches:
 * raise grows the ring, lower shrinks it. If a proximity
 * sensor exists, "near" confirms a select at half the
 * pressure threshold. If there is NO pressure sensor,
 * proximity alone drives it (far->near = select,
 * near->far = back) and the UI says so.
 */
public final class RingZoom {

    public static final String KEY_PRESSURE =
            "ring_pressure_zoom";
    public static final String KEY_INVERT =
            "ring_pressure_invert";
    public static final String KEY_ANIMATION =
            "ring_zoom_animation";
    public static final String KEY_SENSITIVITY =
            "ring_pressure_sensitivity";
    /** Sensitivity scale (3.202, Tim: 1000x;
     * 3.204 default 3500; 3.207 Tim: scale to
     * 5000 and take calibration from that scale;
     * 3.233 Tim: sensitivity increased, in/out
     * easily + reliably, no menu jumping):
     * 100 = previous default behaviour, 7500 =
     * internal scale now (75x: effective step
     * noise-floored ~0.00014 hPa on a quiet
     * sensor). No setting (3.206): calibration
     * derives its saved step/range at this scale
     * (calibrationScaledStepHpa/RangeHpa), and
     * every runtime path (depth, messages,
     * return, zoom) divides by the same 50x. */
    public static final String KEY_SENSITIVITY_X =
            "ring_pressure_sensitivity_x";
    public static final String KEY_SENSITIVITY_X_MIGRATED =
            "ring_pressure_sensitivity_x_5000";
    public static final int SENSITIVITY_X_MIN = 100;
    public static final int SENSITIVITY_X_MAX = 10000;
    public static final int SENSITIVITY_X_DEFAULT =
            7500;
    public static final String KEY_GYRO_SENSITIVITY =
            "ring_gyro_sensitivity";
    public static final String KEY_GYRO_TILT =
            "ring_gyro_tilt_3d";
    // Tilt settings (3.212, Tim): tilt range +
    // rotation sensitivity sliders in Settings.
    public static final String KEY_TILT_RANGE_DEG =
            "ring_tilt_range_deg";
    public static final String
            KEY_ROTATION_SENSITIVITY =
            "ring_rotation_sensitivity_pct";
    public static final int TILT_RANGE_MIN_DEG = 10;
    public static final int TILT_RANGE_MAX_DEG = 90;
    public static final int TILT_RANGE_DEFAULT_DEG =
            77;
    /** Reference for tiltRangeScaledDelta:
     *  the 3.212 default the speed curve was
     *  tuned against. Kept at 40 so changing
     *  the default pref to Tim's 77deg
     *  (3.245) does not change rotation
     *  speed at the same setting. */
    static final int TILT_RANGE_REFERENCE_DEG =
            40;
    public static final int ROTATION_SENS_MIN = 25;
    public static final int ROTATION_SENS_MAX = 400;
    public static final int ROTATION_SENS_DEFAULT =
            158;
    public static final String KEY_ZOOM_AMOUNT =
            "ring_zoom_amount";
    /** Ring haptics: default OFF (3.181, Tim). */
    public static final String KEY_HAPTICS =
            "ring_haptics_enabled";
    public static final String KEY_CALIBRATED =
            "ring_calibrated";
    public static final String KEY_CAL_PROMPTED =
            "ring_calibration_prompted";
    public static final String KEY_CAL_SELECT_HPA =
            "ring_cal_select_hpa";
    public static final String KEY_CAL_BACK_HPA =
            "ring_cal_back_hpa";
    public static final String KEY_CAL_NOISE_HPA =
            "ring_cal_noise_hpa";
    public static final String KEY_CAL_TILT_DEG =
            "ring_cal_tilt_deg";
    public static final String KEY_CAL_GYRO_MAX =
            "ring_cal_gyro_max";
    /** Avg ground->face raise time, ms (3.184). */
    public static final String KEY_CAL_RAISE_MS =
            "ring_cal_raise_ms";
    /** Reps kept after outlier rejection (3.184). */
    public static final String KEY_CAL_REPS =
            "ring_cal_reps";
    // Fused motion profile (3.184): per-sensor
    // thresholds + weights for pressure/tilt/prox.
    public static final String KEY_CAL_PITCH_RANGE =
            "ring_cal_pitch_range_deg";
    public static final String KEY_CAL_PROX_FAR_CM =
            "ring_cal_prox_far_cm";
    public static final String KEY_CAL_PROX_FACE_CM =
            "ring_cal_prox_face_cm";
    public static final String KEY_CAL_W_PRESSURE =
            "ring_cal_w_pressure";
    public static final String KEY_CAL_W_TILT =
            "ring_cal_w_tilt";
    public static final String KEY_CAL_W_PROX =
            "ring_cal_w_prox";
    // Gyro bias from calibration stillness (3.194):
    // gravity+gyro height fusion profile.
    public static final String KEY_CAL_GYRO_BIAS_X =
            "ring_cal_gyro_bias_x";
    public static final String KEY_CAL_GYRO_BIAS_Y =
            "ring_cal_gyro_bias_y";
    public static final String KEY_CAL_GYRO_BIAS_Z =
            "ring_cal_gyro_bias_z";
    // Measured pressure-sensor resolution profile
    // (3.199): reported resolution, measured
    // quantum/sigma/rate, and the step derived
    // from them on the actual device.
    public static final String KEY_CAL_RESOLUTION_HPA =
            "ring_cal_resolution_hpa";
    public static final String KEY_CAL_QUANTUM_HPA =
            "ring_cal_quantum_hpa";
    public static final String KEY_CAL_SIGMA_HPA =
            "ring_cal_sigma_hpa";
    public static final String KEY_CAL_RATE_HZ =
            "ring_cal_rate_hz";
    public static final String KEY_CAL_STEP_HPA =
            "ring_cal_step_hpa";
    public static final String KEY_CAL_SENSOR_NAME =
            "ring_cal_sensor_name";
    // Calibration taken from the 5000 scale
    // (3.207, Tim): step/range saved already
    // divided by the 50x multiplier (noise-
    // floored), so the profile itself is at
    // the working scale, not re-derived later.
    public static final String KEY_CAL_SCALED_STEP_HPA =
            "ring_cal_scaled_step_hpa";
    public static final String KEY_CAL_SCALED_RANGE_HPA =
            "ring_cal_scaled_range_hpa";
    // Absolute calibration endpoints (3.204, Tim):
    // ground = highest pressure (closest to
    // ground) = 0%, head = lowest pressure (head
    // height) = 100%, divided into 100 steps.
    public static final String KEY_CAL_GROUND_HPA =
            "ring_cal_ground_hpa";
    public static final String KEY_CAL_HEAD_HPA =
            "ring_cal_head_hpa";
    /** Items traversed per full arm range (3.183). */
    public static final String KEY_ITEMS_PER_ARM =
            "ring_items_per_arm_range";
    public static final float ITEMS_PER_ARM_MIN = 1f;
    public static final float ITEMS_PER_ARM_MAX = 8f;
    public static final float ITEMS_PER_ARM_DEFAULT = 3.5f;
    /** Pressure change per menu-depth step (3.187,
     * Tim: zoom into selected menu every .01 pressure
     * change, same reversing back). Fixed hPa step,
     * not arm-range division. */
    public static final String KEY_DEPTH_STEP_HPA =
            "ring_depth_step_hpa";
    public static final float DEPTH_STEP_DEFAULT_HPA =
            0.01f;
    public static final float DEPTH_STEP_MIN_HPA =
            0.002f;
    public static final float DEPTH_STEP_MAX_HPA =
            0.05f;
    /**
     * Uncalibrated arm range: 3.5 steps x ~5 inches.
     * 5in height = 12.7cm ~ 0.0152 hPa at
     * ~0.12 hPa/metre, so default range ~0.053 hPa.
     * Calibrated far->close range replaces this and
     * is divided into steps (3.183, Tim).
     */
    public static final float DEFAULT_ARM_RANGE_HPA =
            0.0533f;
    /** hPa per inch of height (~0.12 hPa/m). */
    public static final float HPA_PER_INCH = 0.003048f;
    public static final int ZOOM_AMOUNT_MIN_PERCENT = 25;
    public static final int ZOOM_AMOUNT_MAX_PERCENT = 300;
    public static final int ZOOM_AMOUNT_DEFAULT_PERCENT =
            165;
    /** Recalibration window after navigation / ring open. */
    public static final long RECALIBRATE_MS = 350L;
    /** Baseline capture delay on menu change. */
    public static final long BASELINE_DELAY_MS =
            2000L;
    /** Pure (3.236, Tim): pressure baseline is
     * set to 0 two seconds after entering EACH
     * menu -- ring open, submenu enter, back,
     * messages open/thread enter/leave. Capture
     * starts at entered+2s, so the phone can be
     * lowered/settled first; before that no
     * baseline sample is taken and no depth
     * action fires. */
    public static long baselineCaptureStartMs(
            long enteredMs) {
        return enteredMs + baselineDelayMs();
    }

    /** 3.282 (Tim): "the pressure baseline
     *  should be taken after 1.5 seconds of
     *  entering a menu" -- fixed 1500ms, every
     *  menu enter/back path (ring, submenus,
     *  All/Open apps, messages). Supersedes the
     *  3.279 due-892ms/deadline-1.24s model and
     *  any saved baselineDelayMs slider value:
     *  Tim's 1.5s wins for baseline capture.
     *  Capture window (350ms) ends at 1.5s, hard
     *  deadline is 1.5s (gates cannot delay past
     *  it), and nothing captures early: a pull
     *  started before 1.5s keeps its pre-pull
     *  candidate and enters once the baseline
     *  lands at 1.5s + sustain. */
    public static final long BASELINE_DELAY_282_MS =
            1500L;
    public static long baselineDelayMs() {
        return BASELINE_DELAY_282_MS;
    }
    /** Marker: pressure-baseline-1.5s-3.282 */
    public static String pressureBaselineMarker282() {
        return "pressure-baseline-1.5s-3.282";
    }
    /** 3.351 (Tim): going BACK from a submenu
     *  waits 1 second to set the baseline
     *  pressure (position -20% from the ring
     *  left). Entering a submenu keeps the
     *  1.5s/+20% rule above. Leaving an app
     *  into Open apps is a back road: baseline
     *  at exit+1s, position 20%. Entering an
     *  app: watcher baseline position 80%
     *  set at entry+1s (AppMask). Capture
     *  window ends at the due time on every
     *  road; a pull started before capture
     *  is held (pre-pull candidate) and
     *  enters once the baseline lands, so
     *  no jump and no swallowed pull. */
    public static final long
            BASELINE_BACK_DELAY_351_MS = 1000L;
    public static long baselineBackDelayMs351() {
        return BASELINE_BACK_DELAY_351_MS;
    }
    /** Pure: baseline delay by road. */
    public static long baselineDelayForRoad351(
            boolean backRoad) {
        return backRoad
                ? BASELINE_BACK_DELAY_351_MS
                : BASELINE_DELAY_282_MS;
    }
    /** Marker: baseline-back-1s-3.351 */
    public static String baselineBackMarker351() {
        return "baseline-back-1s-3.351";
    }
    // 3.351: showOpenAppsRing (lower-minimize /
    // exit app / recents / power-hold) is a
    // leaving-app back road, while choosing
    // Apps from the main ring is an enter road.
    // CircleMenuView.showOpenAppsRing stamps
    // this before showInternal/openSubRing(3);
    // onOpenSubRing consumes it (fresh only)
    // for the 1s/level-1 (20%) baseline.
    private static volatile long
            openAppsExitStamp351 = -1L;
    public static void noteOpenAppsExit351() {
        openAppsExitStamp351 =
                SystemClock.uptimeMillis();
    }
    static boolean consumeOpenAppsExit351(
            long nowMs) {
        long stamp = openAppsExitStamp351;
        openAppsExitStamp351 = -1L;
        return stamp >= 0
                && nowMs - stamp <= 2000L;
    }
    // ---- baseline waits for motion stop (3.261) ----
    // Tim: "the menu shouldn't set the baseline
    // until the rotation or tilt stops moving."
    // Before, menu pressure baseline captured
    // after delay+stable-pressure window even
    // while pitch/roll was still rotating, and
    // TiltRing neutral averaged 600ms mid-tilt.
    // Now capture accumulates only after angular
    // speed stays low for QUIET_MS; any renewed
    // rotation/tilt restarts the window. Hard
    // cap in DepthStepper so a phone that never
    // settles cannot hang navigation forever.
    public static final class BaselineMotionGate261 {
        // 3.279 (Tim: baseline not setting soon
        // enough): quiet 400->150ms, moving
        // 6->10deg/s, quiet 3->5deg/s. Normal
        // hand tremor read as "moving" forever
        // at 6deg/s and stacked on the 3.265
        // selection gate + stable window.
        public static final long QUIET_MS = 150L;
        public static final double MOVING_DEG_SEC = 10.0;
        public static final double QUIET_DEG_SEC = 5.0;
        double lastPitch = Double.NaN;
        double lastRoll = Double.NaN;
        long lastMs = -1;
        long quietSinceMs = -1;
        boolean ready;
        boolean sawSample;
        public synchronized boolean onSample(
                double pitchDeg, double rollDeg,
                long nowMs) {
            if (!Double.isFinite(pitchDeg)
                    && !Double.isFinite(rollDeg)) {
                return ready;
            }
            sawSample = true;
            if (lastMs < 0 || nowMs <= lastMs) {
                lastPitch = pitchDeg;
                lastRoll = rollDeg;
                lastMs = nowMs;
                if (quietSinceMs < 0) {
                    quietSinceMs = nowMs;
                }
                return ready;
            }
            double dt = (nowMs - lastMs) / 1000.0;
            double dPitch = Double.isFinite(pitchDeg)
                    && Double.isFinite(lastPitch)
                    ? Math.abs(pitchDeg - lastPitch)
                    : 0.0;
            double dRoll = Double.isFinite(rollDeg)
                    && Double.isFinite(lastRoll)
                    ? Math.abs(rollDeg - lastRoll)
                    : 0.0;
            // Wrap-safe-ish: >180 jump is wrap.
            if (dPitch > 180.0) dPitch = 360.0 - dPitch;
            if (dRoll > 180.0) dRoll = 360.0 - dRoll;
            double speed = Math.max(dPitch, dRoll)
                    / Math.max(0.001, dt);
            lastPitch = pitchDeg;
            lastRoll = rollDeg;
            lastMs = nowMs;
            if (speed > MOVING_DEG_SEC) {
                ready = false;
                quietSinceMs = -1;
            } else if (speed <= QUIET_DEG_SEC) {
                if (quietSinceMs < 0) {
                    quietSinceMs = nowMs;
                }
                if (nowMs - quietSinceMs
                        >= QUIET_MS) {
                    ready = true;
                }
            } else {
                // Between: not quiet enough to
                // count, not moving enough to
                // revoke an earned ready.
                quietSinceMs = -1;
            }
            return ready;
        }
        public synchronized boolean ready(
                long nowMs) {
            // No motion sensor / stale samples:
            // never block baseline forever.
            if (!sawSample || lastMs < 0
                    || nowMs - lastMs > 2000L) {
                return true;
            }
            return ready;
        }
        public synchronized void reset() {
            lastPitch = lastRoll = Double.NaN;
            lastMs = -1;
            quietSinceMs = -1;
            ready = false;
            sawSample = false;
        }
    }
    private static final BaselineMotionGate261
            BASELINE_MOTION_261 =
            new BaselineMotionGate261();
    private static final BaselineMotionGate261
            TILT_MOTION_261 =
            new BaselineMotionGate261();
    /** Feed pitch/roll (main + messages ring). */
    public static void noteBaselineMotion261(
            double pitchDeg, double rollDeg,
            long nowMs) {
        BASELINE_MOTION_261.onSample(
                pitchDeg, rollDeg, nowMs);
    }
    public static boolean baselineMotionReady261(
            long nowMs) {
        return BASELINE_MOTION_261.ready(nowMs);
    }
    // 3.284 (Tim: "The ring isn't rotating
    // with tilt"): the TiltRing calibration
    // branch resets sum/count/start on EVERY
    // moving sample with no hard cap, so
    // tilting the phone to test rotation kept
    // restarting neutral capture forever and
    // onTilt was never called. Hard cap:
    // after 1.8s of calibrating, capture
    // proceeds with whatever samples follow
    // (600ms average in TiltRing) even if
    // still moving. Latch clears on ring
    // open (resetTiltRotation) or once
    // tiltAbsoluteSpeed runs (calibration
    // completed).
    private static long tiltCalibStart284 = -1;
    private static boolean tiltCalibCap284;
    public static final long TILT_CALIB_CAP_MS =
            1800L;
    /** Smali hook, TiltRing calibrating branch:
     * true while rotation/tilt has not stopped
     * (caller resets its sum/count/start). */
    public static boolean tiltBaselineMoving261(
            double pitchDeg, long nowMs) {
        if (tiltCalibStart284 < 0) {
            tiltCalibStart284 = nowMs;
        }
        if (nowMs - tiltCalibStart284
                >= TILT_CALIB_CAP_MS) {
            tiltCalibCap284 = true;
        }
        if (tiltCalibCap284) return false;
        TILT_MOTION_261.onSample(
                pitchDeg, Double.NaN, nowMs);
        boolean ready =
                TILT_MOTION_261.ready(nowMs);
        // 3.286: do NOT reset the cap start on
        // ready -- tilt/pause/tilt bursts kept
        // earning ready, resetting the 1.8s cap,
        // then interrupting TiltRing's 600ms
        // capture, so calibration could starve
        // forever (tilt dead, slider works).
        // Cap clears on completed capture
        // (tiltAbsoluteSpeed) or ring open.
        return !ready;
    }
    /** Marker: baseline-motion-stop-3.261 */
    public static String baselineMotionMarker() {
        return "baseline-motion-stop-3.261";
    }
    // ---- baseline after selection still (3.265) ----
    // Tim: "The baseline should be captured
    // after about 1 second of the selected icon
    // staying still, then it should snap to
    // that selection and set the baseline."
    // Refines 3.261: phone-motion quiet alone
    // could capture while the ring was still
    // rotating through icons (or settled
    // between two). Now baseline capture also
    // waits until the SAME icon has been the
    // selected one, with the spin offset not
    // creeping, for ~1s; on earning ready the
    // ring snaps its spin exactly onto that
    // icon (afterDraw, posted) and only then
    // does the capture window run. Renewed
    // rotation revokes ready and restarts the
    // capture window. No/stale selection
    // samples (messages ring, no spin feed)
    // never block; the existing 8s cap in the
    // steppers still bounds the wait.
    public static final class SelectionStillGate265 {
        // 3.279 (Tim: "not entering when I pull
        // closer and not setting the baseline
        // soon enough"): still 1000->250ms,
        // creep 0.05->0.15 item. Tilt-driven
        // spin creep + hand tremor kept
        // resetting the 1s/0.05 gate, and every
        // ready-flicker reset the steppers' 8s
        // cap, so baseline could starve for
        // many seconds and then capture at the
        // pulled height, swallowing the pull.
        // Snap-to-selection intent kept; the
        // hard deadline below bounds the wait.
        public static final long STILL_MS = 250L;
        // Spin creep beyond this (items) from
        // the anchor counts as still rotating,
        // even if the selected icon has not
        // changed yet.
        public static final double CREEP_ITEMS =
                0.15;
        int index = Integer.MIN_VALUE;
        double anchorOffset = Double.NaN;
        long stillSinceMs = -1;
        long lastMs = -1;
        boolean ready;
        boolean sawSample;
        public synchronized boolean onSample(
                int selectedIndex, double offset,
                long nowMs) {
            if (selectedIndex < 0
                    || !Double.isFinite(offset)) {
                return ready;
            }
            sawSample = true;
            lastMs = nowMs;
            if (selectedIndex != index
                    || !Double.isFinite(anchorOffset)
                    || Math.abs(offset - anchorOffset)
                            > CREEP_ITEMS) {
                index = selectedIndex;
                anchorOffset = offset;
                stillSinceMs = nowMs;
                ready = false;
                return ready;
            }
            if (stillSinceMs < 0) {
                stillSinceMs = nowMs;
            }
            if (nowMs - stillSinceMs >= STILL_MS) {
                ready = true;
            }
            return ready;
        }
        public synchronized boolean ready(
                long nowMs) {
            if (!sawSample || lastMs < 0
                    || nowMs - lastMs > 2000L) {
                return true;
            }
            return ready;
        }
        public synchronized int index() {
            return index;
        }
        /** Snap landed on the still selection:
         * re-anchor at the snapped offset
         * without revoking the earned ready,
         * so capture starts right after snap. */
        public synchronized void reanchorSnapped(
                int selectedIndex, double offset,
                long nowMs) {
            index = selectedIndex;
            anchorOffset = offset;
            stillSinceMs = nowMs - STILL_MS;
            lastMs = nowMs;
            ready = true;
            sawSample = true;
        }
        public synchronized void reset() {
            index = Integer.MIN_VALUE;
            anchorOffset = Double.NaN;
            stillSinceMs = -1;
            lastMs = -1;
            ready = false;
            sawSample = false;
        }
    }
    private static final SelectionStillGate265
            SELECTION_STILL_265 =
            new SelectionStillGate265();
    /** Feed selected icon + spin (main ring draw). */
    public static boolean noteSelectionStill265(
            int selectedIndex, double offset,
            long nowMs) {
        return SELECTION_STILL_265.onSample(
                selectedIndex, offset, nowMs);
    }
    public static boolean selectionStillReady265(
            long nowMs) {
        return SELECTION_STILL_265.ready(nowMs);
    }
    public static void resetSelectionStill265() {
        SELECTION_STILL_265.reset();
    }
    /** Baseline capture may run: rotation/tilt
     * stopped (3.261) AND selected icon still
     * ~1s (3.265). */
    public static boolean baselineCaptureReady265(
            long nowMs) {
        return baselineMotionReady261(nowMs)
                && selectionStillReady265(nowMs);
    }
    /** Marker: baseline-selection-still-3.265 */
    public static String selectionStillMarker() {
        return "baseline-selection-still-3.265";
    }
    // ---- prompt baseline deadline (3.279) ----
    // Baseline is DUE at menu-entry +
    // baselineDelayMs (Tim's 892ms). The 350ms
    // capture window runs ENDING at the due
    // time (not starting after it), gates may
    // delay feeding only until due+350ms, and
    // at that hard deadline capture force-
    // finishes with whatever samples exist --
    // gate/stable flicker can never reset the
    // deadline, so enter/back is live by
    // ~1.24s after menu entry worst case,
    // ~0.89s when settled. A pull started
    // before the baseline lands captures the
    // PRE-pull height (ZeroCapture pull-detect
    // + DepthStepper delay-early candidate)
    // and arms, so the held pull still enters
    // instead of being swallowed.
    // 3.282: hard deadline IS the due time
    // (entry + 1500ms); gates/stable checks may
    // hold feeding only until then, never past.
    public static final long
            BASELINE_HARD_DEADLINE_AFTER_DUE_MS =
            0L;
    /** Marker: pressure-baseline-prompt-3.279 */
    public static String pressureBaselineMarker279() {
        return "pressure-baseline-prompt-3.279";
    }
    static final String PREFS = "control_prefs";

    public static final int DIR_ENTER = 1;
    public static final int DIR_BACK = -1;
    static final long DURATION_MS = 360L;
    static final float ENTER_FROM_SCALE = 0.22f;
    static final float BACK_FROM_SCALE = 1.65f;

    private RingZoom() {}

    // ---- pure transition geometry (harness-tested) ----

    /**
     * Smootherstep ease (3.180, Tim: smooth zooming):
     * quintic with zero velocity AND zero acceleration
     * at both ends, so zoom starts and settles without
     * a visible kick. Monotonic, clamped.
     */
    public static float ease(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        return c * c * c * (c * (c * 6f - 15f) + 10f);
    }

    /** Frame-rate independent smoothing factor. */
    public static float smoothFactor(long dtMs,
                                     float tauMs) {
        if (dtMs <= 0 || !(tauMs > 0f)) return 0f;
        float f = 1f - (float) Math.exp(-dtMs / tauMs);
        return Math.max(0f, Math.min(1f, f));
    }

    // ---- 3.283 ring smoothness (Tim: "Please
    // fix the ring and make it smoother") ----
    // Frame pacing: spin/pulse already run on
    // Choreographer vsync callbacks in
    // CircleMenuView; zoom t=(now-start)/duration
    // with smootherstep ease, spin step is
    // delta-time exponential tau 120ms, tilt
    // tau 180ms, display-scale tau 200ms -- all
    // frame-rate independent. This build removes
    // the remaining per-event (rate-dependent)
    // factors and sensor-path stutter:
    //  - parallax EMA 0.25/event -> tau 55ms
    //    delta-time (same feel at 60Hz events,
    //    identical motion at 90/120Hz)
    //  - magnetic yaw 0.05/event -> tau 310ms
    //  - settle/gyro decays 0.92/event ->
    //    exp(-dt/190ms); stillness freeze
    //    0.7/event -> exp(-dt/45ms)
    //  - spinOffset/setSpinOffset reflective
    //    getDeclaredField/Method per call ->
    //    cached Field/Method
    //  - pressure status String.format every
    //    sample -> throttled to 4Hz
    //  - sensor invalidates coalesced to at
    //    most one posted frame per vsync
    // Enter/back decision path, baseline 1.5s,
    // sensitivity/depth/tilt defaults unchanged;
    // smoothing is display-only, no added lag
    // to enter/back or extreme-left.
    public static String ringSmoothMarker() {
        return "ring-smooth-3.283";
    }
    /** Pure: post a frame only if none pending. */
    public static boolean shouldPostFrame283(
            boolean framePosted) {
        return !framePosted;
    }
    /** Pure: diagnostic status formatting cap. */
    public static boolean shouldFormatStatus283(
            long nowMs, long lastMs) {
        return lastMs == 0L || nowMs - lastMs >= 250L;
    }
    /** Pure: exponential approach after totalMs,
     *  stepped at frameMs -- same endpoint at
     *  60/90/120Hz (harness-checked). */
    public static float expApproach283(
            float from, float to, long totalMs,
            long frameMs, float tauMs) {
        float v = from;
        long t = 0L;
        while (t < totalMs) {
            long dt = Math.min(frameMs, totalMs - t);
            v += (to - v) * smoothFactor(dt, tauMs);
            t += dt;
        }
        return v;
    }

    /** Nearest whole-item snap target for a spin offset. */
    public static double snapTarget(double offset) {
        return Double.isFinite(offset)
                ? Math.round(offset) : 0.0;
    }

    /**
     * Magnetic snap engages while zooming toward the
     * select/back threshold: pressure scale at least
     * 10% off identity, or a zoom transition running.
     */
    public static boolean snapEngaged(float pressureScale,
                                      boolean animating) {
        return animating
                || (Float.isFinite(pressureScale)
                        && Math.abs(pressureScale - 1f)
                                >= 0.10f);
    }

    // ---- arm-range menu-depth steps (3.183, Tim) ----
    // Open menu with phone toward ground (zero), pull
    // ~5 inches closer to face = enter front submenu
    // (depth+1), 5 more inches = enter another; push
    // back 10 inches = back 2 menus. Pressure maps to
    // menu DEPTH in steps, not item selection: step =
    // calibrated far->close arm range / stepsPerRange
    // (default 3.5 steps, ~5in/step uncalibrated).
    // Zero is captured at ring OPEN only; menu-change
    // recalibration resets scale, never depth, else
    // depth steps would reset on every enter/back.

    public static float clampItemsPerArmRange(float v) {
        if (!Float.isFinite(v)) {
            return ITEMS_PER_ARM_DEFAULT;
        }
        return Math.max(ITEMS_PER_ARM_MIN,
                Math.min(ITEMS_PER_ARM_MAX, v));
    }

    public static float clampDepthStepHpa(float v) {
        if (!Float.isFinite(v) || v <= 0f) {
            return DEPTH_STEP_DEFAULT_HPA;
        }
        return Math.max(DEPTH_STEP_MIN_HPA,
                Math.min(DEPTH_STEP_MAX_HPA, v));
    }

    /** hPa per menu-depth step: calibration only
     * (3.206). The measured calibration step when
     * calibrated, else the default; the old
     * depth-step setting pref is ignored. */
    public static float depthStepHpa(Context c) {
        try {
            if (c != null && calibrated(c)) {
                float cal = c.getSharedPreferences(
                        PREFS, Context.MODE_PRIVATE)
                        .getFloat(KEY_CAL_STEP_HPA, 0f);
                if (Float.isFinite(cal) && cal > 0f) {
                    return clampDepthStepHpa(cal);
                }
            }
        } catch (Throwable ignored) {
        }
        return DEPTH_STEP_DEFAULT_HPA;
    }

    /** Clamp sensitivity setting to 100..10000. */
    public static int clampSensitivityX(int x) {
        return Math.max(SENSITIVITY_X_MIN,
                Math.min(SENSITIVITY_X_MAX, x));
    }

    /** Multiplier vs previous default: 1000 -> 10x. */
    public static float sensitivityMultiplier(int x) {
        return clampSensitivityX(x) / 100f;
    }

    /** Sensitivity is internal and fixed at 7500
     * (3.206, Tim: remove all pressure settings;
     * calibration profile -- endpoints, measured
     * step/noise -- is the only control). A stored
     * slider value no longer affects depth. */
    public static int pressureSensitivityX(Context c) {
        return SENSITIVITY_X_DEFAULT;
    }

    /**
     * Baseline percent by ring level (3.204, Tim):
     * the two calibration pressure points (ground
     * highest hPa = 0%, head lowest hPa = 100%)
     * scale a total of 5 submenu rings: 100 steps
     * / 5 rings = 20% per ring level. Main ring
     * baseline 0%, entering submenu 1 = 20%,
     * 2 = 40%, 3 = 60%, 4 = 80%, 5 = 100%.
     * Enter/back distances scale with the headroom
     * that percent leaves (longer pull in / shorter
     * push back at low percent, reverse at high),
     * average step preserved (enter+back = 1.5
     * steps), so travel is redistributed, not
     * jumpier. Pure, harness-tested.
     */
    // 3.362 (Tim: live test scale): levels
    // 0/25/50/75/100 -- main 0, enter submenu
    // crossing 25, another submenu/app 50,
    // then 75, then 100. Four 25% bands.
    public static final int RING_LEVELS = 4;
    public static final float PERCENT_PER_RING = 25f;
    public static String liveScaleMarker362() {
        return "live-scale-0-25-50-75-100-3.362"
                + " dynamic-anchor-3.362";
    }
    /** Pure: live-scale threshold % at a level. */
    public static int levelThreshold362(int level) {
        return Math.max(0, Math.min(RING_LEVELS,
                level)) * (int) PERCENT_PER_RING;
    }
    /** Pure: enter next level crossing this %. */
    public static int enterThreshold362(int level) {
        return levelThreshold362(level + 1);
    }
    /** Pure: enter when live % reaches next. */
    public static boolean shouldEnter362(
            float livePct, int level) {
        return Float.isFinite(livePct)
                && level < RING_LEVELS
                && livePct >= enterThreshold362(level);
    }
    /** Pure: exit when live % drops below the
     *  current level threshold (main 0: never). */
    public static boolean shouldExit362(
            float livePct, int level) {
        return Float.isFinite(livePct)
                && level > 0
                && livePct < levelThreshold362(level);
    }
    // 3.364 (Tim: live scale is stable, enter/
    // exit rings instantly based on pressure;
    // lowering inside a contact to the ring-
    // open point goes back through contacts to
    // main): level is a pure function of live
    // relative % vs the ring-open anchor. No
    // sustain, baseline delay, re-anchor per
    // level, cooldown or rearm in between.
    public static String directPressureMarker364() {
        return "direct-pressure-levels-3.364";
    }
    /** Pure: target level for live relative %. */
    public static int targetLevel364(float pct) {
        // 3.365 epsilon: exactly on the 25
        // mark reads 24.9999 in float and
        // must enter on that sample.
        if (!Float.isFinite(pct)
                || pct < 25f - 0.01f) {
            return 0;
        }
        return Math.min(RING_LEVELS,
                (int) ((pct + 0.01f)
                        / PERCENT_PER_RING));
    }
    /** Pure: instant direction toward target.
     *  Enter at the next 25 threshold; exit
     *  0.5pt below the current threshold so
     *  boundary noise cannot flap levels. */
    public static int directDir364(float pct,
                                   int level) {
        if (!Float.isFinite(pct)) return 0;
        int target = targetLevel364(pct);
        if (target > level) return 1;
        if (target < level
                && pct < levelThreshold362(level)
                        - 0.5f) {
            return -1;
        }
        return 0;
    }
    /** Pure: relative % vs ring-open anchor;
     *  one level = stepHpa (25% of range). */
    public static float directPercent364(
            float anchorHpa, float hpa,
            float stepHpa, boolean invert) {
        if (!Float.isFinite(anchorHpa)
                || !Float.isFinite(hpa)
                || !(stepHpa > 0f)) {
            return Float.NaN;
        }
        float d = invert ? hpa - anchorHpa
                : anchorHpa - hpa;
        return d / stepHpa * PERCENT_PER_RING;
    }
    // 3.366 (Tim: glitching, not entering on
    // pull-up; measure pressure when the ring
    // opens, next menu when pressure changes
    // by .02): one level = a fixed 0.02 hPa
    // change from the ring-open anchor. The
    // old step was 25% of his 0.040 range =
    // 0.0100 hPa, the same size as the
    // sensor quantum (0.00995) with sigma
    // ~0.005, so raw samples flapped across
    // marks. Raising the phone LOWERS hPa,
    // so delta = anchor - current grows on
    // pull-up. Decision value is the median
    // of the last 3 samples (single-sample
    // spikes cannot fire) and exit needs
    // delta below the level mark minus
    // 0.006 hysteresis, so boundary noise
    // cannot bounce levels.
    public static final float STEP_HPA_366 = 0.02f;
    public static final float EXIT_HYST_366 = 0.006f;
    public static String pressureStepMarker366() {
        return "pressure-step-0.02hpa-3.366";
    }
    // 3.367 (Tim: how accurate is pressure, try
    // .005): step setting 0.005 / 0.01 / 0.02 hPa,
    // default 0.02. His bmp580 quantum measured
    // 0.00995 hPa, sigma ~0.005-0.007: 0.02 is ~2
    // quanta (stable), 0.01 is ~1 quantum
    // (borderline), 0.005 is sub-quantum -- the
    // median-of-5 anchor + median-of-3 decision
    // average several samples so a sustained
    // half-quantum offset still resolves, and
    // hysteresis scales with the step so boundary
    // noise cannot flap levels.
    public static final String KEY_PRESSURE_STEP_367 =
            "pressure_step_hpa_367";
    public static final float[] STEP_OPTIONS_367 =
            {0.005f, 0.01f, 0.015f, 0.02f};
    // 3.368 (Tim: .01 by default): untouched
    // installs (no saved step pref; the old
    // 0.02 was only the fallback, never written
    // unless Tim cycled the setting) migrate to
    // 0.01. An explicit saved choice -- including
    // an explicit 0.02 -- is preserved exactly.
    public static final float STEP_DEFAULT_368 =
            0.01f;
    // 3.369 (Tim: default .015; new reading
    // on ring open and going back from a
    // submenu): untouched installs migrate
    // to 0.015; explicit saved choice kept.
    public static final float STEP_DEFAULT_369 =
            0.015f;
    public static volatile float liveStep367 =
            STEP_DEFAULT_369;
    public static String pressureStepMarker368() {
        return "pressure-step-default-0.01-3.368";
    }
    public static final String
            MARKER_PRESSURE_371 =
            "pressure-rolling-1s-3.371";
    public static final long
            PRESSURE_WINDOW_MS_371 = 1000L;
    /** Pure 3.371: direction from the
     *  rolling 1s window delta. A change
     *  of one step (default 0.015 hPa)
     *  inside 1 second selects (raise,
     *  delta +) or backs (lower, delta -);
     *  slower drift remeasures as the
     *  window rolls and never fires. */
    public static int rollingDir371(
            float windowDeltaHpa, int level) {
        return dir366(windowDeltaHpa, level);
    }
    public static String pressureStepMarker369() {
        return "pressure-step-default-0.015"
                + "-remeasure-3.369";
    }
    public static float snapStep367(float v) {
        float best = STEP_DEFAULT_369;
        float bestDiff = Float.MAX_VALUE;
        for (float option : STEP_OPTIONS_367) {
            float diff = Math.abs(v - option);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = option;
            }
        }
        return best;
    }
    public static float stepHpa367(Context c) {
        try {
            if (c != null) {
                SharedPreferences sp =
                        c.getSharedPreferences(PREFS,
                                Context.MODE_PRIVATE);
                liveStep367 = sp.contains(
                        KEY_PRESSURE_STEP_367)
                        ? snapStep367(sp.getFloat(
                                KEY_PRESSURE_STEP_367,
                                STEP_DEFAULT_369))
                        : STEP_DEFAULT_369;
            }
        } catch (Throwable ignored) {
        }
        return liveStep367;
    }
    public static float cycleStep367(Context c) {
        float cur = stepHpa367(c);
        float next = STEP_OPTIONS_367[0];
        for (int i = 0;
                i < STEP_OPTIONS_367.length; i++) {
            if (STEP_OPTIONS_367[i] == cur) {
                next = STEP_OPTIONS_367[
                        (i + 1)
                                % STEP_OPTIONS_367
                                        .length];
                break;
            }
        }
        liveStep367 = next;
        try {
            c.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE).edit()
                    .putFloat(KEY_PRESSURE_STEP_367,
                            next).apply();
        } catch (Throwable ignored) {
        }
        return next;
    }
    /** Accuracy readout: step vs measured sensor
     *  quantum/sigma, plain verdict. */
    public static String accuracyReadout367(
            Context c) {
        float step = stepHpa367(c);
        float quantum = 0f, sigma = 0f, rate = 0f;
        String sensor = "";
        try {
            SharedPreferences p = c
                    .getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            quantum = p.getFloat(
                    KEY_CAL_QUANTUM_HPA, 0f);
            sigma = p.getFloat(KEY_CAL_SIGMA_HPA, 0f);
            rate = p.getFloat(KEY_CAL_RATE_HZ, 0f);
            sensor = p.getString(
                    KEY_CAL_SENSOR_NAME, "");
        } catch (Throwable ignored) {
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(java.util.Locale.US,
                "Pressure step %.3f hPa per menu"
                        + " level (setting: 0.005 /"
                        + " 0.01 / 0.015 / 0.02,"
                        + " default 0.015).", step));
        if (quantum > 0f) {
            sb.append(String.format(
                    java.util.Locale.US,
                    "\nSensor %s quantum %.5f hPa,"
                            + " sigma %.5f hPa,"
                            + " rate %.0f Hz."
                            + "\nStep = %.1f quanta,"
                            + " %.1f sigma. ",
                    sensor, quantum, sigma, rate,
                    step / quantum,
                    sigma > 0f ? step / sigma : 0f));
            if (step >= 2f * quantum) {
                sb.append("Stable: step is at"
                        + " least two sensor counts,"
                        + " noise cannot flap it.");
            } else if (step >= quantum) {
                sb.append("Borderline: step is"
                        + " one to two sensor counts;"
                        + " median anchor/decision"
                        + " samples keep it from"
                        + " flapping, expect an"
                        + " occasional extra move"
                        + " at a boundary.");
            } else {
                sb.append("Sub-quantum: step is"
                        + " below one sensor count;"
                        + " median-of-5 anchor +"
                        + " median-of-3 decision"
                        + " average samples so a"
                        + " sustained move resolves,"
                        + " but single-sample noise"
                        + " is the same size as the"
                        + " step -- hold the move a"
                        + " beat, and expect less"
                        + " accuracy than 0.01/0.02.");
            }
        } else {
            sb.append("\nSensor quantum/sigma not"
                    + " measured yet -- calibrate"
                    + " once to record them.");
        }
        return sb.toString();
    }
    /** Pure: signed depth change from anchor;
     *  + = raised/pull-up (hPa fell). */
    public static float delta366(float anchorHpa,
            float hpa, boolean invert) {
        if (!Float.isFinite(anchorHpa)
                || !Float.isFinite(hpa)) {
            return Float.NaN;
        }
        return invert ? hpa - anchorHpa
                : anchorHpa - hpa;
    }
    /** Pure: median of up to 3 samples. */
    public static float median366(float a,
            float b, float c, int count) {
        if (count <= 1) return a;
        if (count == 2) return (a + b) / 2f;
        return Math.max(Math.min(a, b),
                Math.min(Math.max(a, b), c));
    }
    /** Pure: target from a per-level anchor
     *  (Tim: new measurement entering each
     *  submenu; .02 enters next, reverse
     *  .02 exits). Anchor re-measures on
     *  every menu change, so delta is from
     *  THIS level's entry pressure. */
    public static int targetLevel366(float delta,
            int level) {
        if (!Float.isFinite(delta)) return level;
        int cur = Math.max(0, Math.min(
                RING_LEVELS, level));
        float step = liveStep367;
        float eps = Math.min(0.0005f, step * 0.025f);
        if (delta >= step - eps
                && cur < RING_LEVELS) {
            return cur + 1;
        }
        if (delta <= -step + eps && cur > 0) {
            return cur - 1;
        }
        return cur;
    }
    /** Pure: one step toward target per sample. */
    public static int dir366(float delta,
            int level) {
        int target = targetLevel366(delta, level);
        return target > level ? 1
                : target < level ? -1 : 0;
    }
    /** Pure: median of up to 5 anchor samples. */
    public static float median5_366(float[] v,
            int count) {
        if (count <= 0) return Float.NaN;
        float[] c = new float[count];
        System.arraycopy(v, 0, c, 0, count);
        java.util.Arrays.sort(c);
        return count % 2 == 1 ? c[count / 2]
                : (c[count / 2 - 1]
                        + c[count / 2]) / 2f;
    }
    /** Pure: sensitivity now scales decision
     *  smoothing only (tau ms), never the
     *  0/25/50/75/100 thresholds. 100% = 90ms
     *  (prior cap), 25% = 180ms steadier,
     *  300% = 30ms quicker. */
    public static float sensitivityTau362(
            int sensitivityPct) {
        int sens = clampPressureSensitivity305(
                sensitivityPct);
        return Math.max(30f, Math.min(180f,
                9000f / sens));
    }
    /** Pure: unclamped live position % vs the
     *  calibrated ground(0)/head(100) endpoints
     *  -- the exact scale the calibration live
     *  test shows. NaN if endpoints unusable. */
    public static float livePercent362(float hpa,
            float groundHpa, float headHpa) {
        if (!validCalibration305(groundHpa,
                headHpa) || !Float.isFinite(hpa)) {
            return Float.NaN;
        }
        return (groundHpa - hpa)
                / (groundHpa - headHpa) * 100f;
    }
    public static float baselineFractionForLevel(
            int level) {
        int l = Math.max(0, Math.min(RING_LEVELS,
                level));
        return l * PERCENT_PER_RING / 100f;
    }

    /**
     * Pure (3.246, Tim: "baseline 20% in all apps
     * or recent apps"): All apps (appsMode 2) and
     * Open/recent apps (appsMode 1), both under
     * parent 3, always sit at the level-1 20%
     * baseline -- however they were entered
     * (choice ring, direct showAll/OpenAppsRing,
     * return from an app/inspector). Other rings
     * keep their submenu level. Pure,
     * harness-tested.
     */
    public static int baselineLevelForAppsMode(
            int parent, int appsMode,
            int submenuLevel) {
        if (parent == 3
                && (appsMode == 1 || appsMode == 2)) {
            return 1;
        }
        // 3.249 (Tim: messages baseline 0):
        // messages ring (parent 9) always sits
        // at level 0 / 0% baseline.
        if (parent == 9) {
            return 0;
        }
        return submenuLevel;
    }

    /**
     * Pure (3.259, Tim: "the apps menu to open
     * into the open apps menu, and in the open
     * apps menu, have an icon for all apps"):
     * Apps (parent 3) opens straight into Open
     * apps (appsMode 1); All apps (appsMode 2)
     * is an icon inside Open apps. Back from
     * All apps returns to Open apps (level 1,
     * 20% baseline kept); back from Open apps
     * returns to the main ring (level 0, 0%
     * baseline) -- there is no Open/All choice
     * ring any more. Inspector/options back
     * lands back on the apps ring it came from
     * (level 1). -1 = not an apps back, caller
     * keeps its decrement. Pure, harness-tested.
     */
    public static int appsBackLevel259(
            int parent, int appsMode,
            boolean inspectorMode,
            int optionsParent) {
        if (parent != 3) return -1;
        if (inspectorMode || optionsParent >= 0) {
            return (appsMode == 1
                    || appsMode == 2) ? 1 : -1;
        }
        if (appsMode == 2) return 1;
        if (appsMode == 1) return 0;
        return -1;
    }

    /** Pure (3.259): back from All apps (mode 2)
     *  to Open apps restores the All apps icon
     *  front, not the saved main-ring offset. */
    public static boolean appsBackToOpen259(
            int parent, int appsMode,
            boolean inspectorMode,
            int optionsParent) {
        return parent == 3 && appsMode == 2
                && !inspectorMode
                && optionsParent < 0;
    }

    public static String appsOpenFirstMarker() {
        return "apps-open-first-3.259";
    }

    /** Pull-closer steps to enter from a baseline. */
    public static float enterStepsForBaseline(
            float baselineFraction) {
        float f = Float.isFinite(baselineFraction)
                ? Math.max(0.05f, Math.min(0.95f,
                        baselineFraction)) : 0.5f;
        return Math.max(0.35f, Math.min(1.5f,
                DepthStepper.ENTER_AT * (1f - f)
                        / 0.5f));
    }

    /** Push-away steps to go back from a baseline. */
    public static float backStepsForBaseline(
            float baselineFraction) {
        float f = Float.isFinite(baselineFraction)
                ? Math.max(0.05f, Math.min(0.95f,
                        baselineFraction)) : 0.5f;
        return Math.max(0.35f, Math.min(1.5f,
                DepthStepper.ENTER_AT * f / 0.5f));
    }

    /**
     * Enter/back depth percent (3.209, Tim: enter
     * the selected item at 10 percent depth). The
     * baseline captured on menu open / every menu
     * change is 0% relative depth; pulling closer
     * to +10% of the calibrated ground->head range
     * enters the selected item, pushing away to
     * -10% goes back. Symmetric at every submenu
     * level -- the level baseline percent is only
     * where the working percent starts, it no
     * longer stretches/shortens the travel.
     */
    public static final float ENTER_DEPTH_PERCENT =
            10f;

    /** Steps in +/-10% of a calibrated range. */
    public static float thresholdStepsForRange(
            float rangeSteps) {
        return Float.isFinite(rangeSteps)
                && rangeSteps > 0f
                ? rangeSteps * ENTER_DEPTH_PERCENT
                        / 100f
                : DepthStepper.ENTER_AT;
    }

    /** Relative depth percent for a step depth. */
    public static float depthPercentForSteps(
            float depthSteps, float rangeSteps) {
        return Float.isFinite(depthSteps)
                && Float.isFinite(rangeSteps)
                && rangeSteps > 0f
                ? depthSteps / rangeSteps * 100f
                : 0f;
    }

    /**
     * Decision depth (3.210, Tim: ring gets bigger
     * bringing it closer but does not enter): ONE
     * depth value decides enter/back per sample.
     * Before, every pressure sample ran BOTH
     * DepthStepper.onSample (pressure depth, tau
     * 400ms) AND onFusedSample (fused height, tau
     * ~900ms) through the same candidate/sustain
     * state: the lagging fused value sat below the
     * enter threshold and cleared the candidate
     * the pressure value had just set, every sample,
     * so the 400ms sustain could never accumulate
     * unless both were past threshold together.
     * Zoom preview grew (depth was real) while
     * enter never fired. Now pressure is fed for
     * baseline/smoothing only and the decision uses
     * the faster of the two same-sign signals;
     * opposite signs, direct barometric depth wins
     * (fused lag must not veto a real raise).
     * Pure, harness-tested.
     */
    public static float decisionDepth(
            float pressureSteps, float fusedSteps) {
        // 3.234 (Tim: opens app when tilting
        // rather than raising): enter/back is
        // PRESSURE-RAISE ONLY. The fused height
        // integrates inertial motion, so pure
        // tilt rotation produced fused depth
        // that crossed enter with no raise.
        // Fused depth remains display/zoom
        // preview only; it can never enter or
        // back out by itself.
        return Float.isFinite(pressureSteps)
                ? pressureSteps : 0f;
    }

    /**
     * Arm range used for the +/-10% enter/back
     * travel (3.210): a ground->head calibration
     * delta can be ~0.18 hPa (or larger if captures
     * were off), making +10% a 6+ inch raise --
     * zoom grows, threshold never reached in a
     * normal pull. Cap the working range so +10%
     * is at most ~0.0055 hPa (~1.8 inches, 3.233
     * Tim: easier in/out; was 0.008/~2.6in); the
     * calibrated percent endpoints are unchanged.
     * Pure.
     */
    public static final float MAX_ENTER_RANGE_HPA =
            0.055f;
    public static float effectiveEnterRangeHpa(
            float armRangeHpa) {
        float arm = Float.isFinite(armRangeHpa)
                && armRangeHpa > 0f ? armRangeHpa
                : DEFAULT_ARM_RANGE_HPA;
        return Math.min(arm, MAX_ENTER_RANGE_HPA);
    }

    /**
     * Calibration percent scale (3.204, Tim): the
     * lowest pressure point is at head height, the
     * highest closest to the ground, and those two
     * points divide into 100 steps (percent).
     * Ground (highest hPa) = 0%, head (lowest hPa)
     * = 100%; percent rises as pressure falls
     * raising toward head height. Pure.
     */
    public static float percentForPressure(
            float hpa, float groundHpa,
            float headHpa) {
        if (!Float.isFinite(hpa)
                || !Float.isFinite(groundHpa)
                || !Float.isFinite(headHpa)
                || !(groundHpa > headHpa)) {
            return Float.NaN;
        }
        float pct = (groundHpa - hpa)
                / (groundHpa - headHpa) * 100f;
        return Math.max(0f, Math.min(100f, pct));
    }

    /** Percent step 0..100 (100 steps), or -1. */
    public static int percentStepForPressure(
            float hpa, float groundHpa,
            float headHpa) {
        float pct = percentForPressure(hpa,
                groundHpa, headHpa);
        return Float.isNaN(pct) ? -1
                : Math.round(pct);
    }

    /** Pressure at a percent step. Pure. */
    public static float pressureForPercent(
            float percent, float groundHpa,
            float headHpa) {
        if (!Float.isFinite(groundHpa)
                || !Float.isFinite(headHpa)
                || !(groundHpa > headHpa)) {
            return Float.NaN;
        }
        float pct = Float.isFinite(percent)
                ? Math.max(0f, Math.min(100f, percent))
                : 0f;
        return groundHpa - (groundHpa - headHpa)
                * pct / 100f;
    }

    /** hPa per 1 percent step. Pure. */
    public static float hpaPerPercentStep(
            float groundHpa, float headHpa) {
        return Float.isFinite(groundHpa)
                && Float.isFinite(headHpa)
                && groundHpa > headHpa
                ? (groundHpa - headHpa) / 100f
                : Float.NaN;
    }

    /** Live percent from stored endpoints, or NaN
     * if not calibrated with endpoints yet.
     * Absolute pressures drift with weather, so
     * this is position vs the calibration-day
     * ground/head points; menu baselines re-anchor
     * the working percent on every menu change. */
    public static float calibratedPercent(
            Context c, float hpa) {
        try {
            if (c == null) return Float.NaN;
            SharedPreferences p = c
                    .getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            return percentForPressure(hpa,
                    p.getFloat(KEY_CAL_GROUND_HPA,
                            Float.NaN),
                    p.getFloat(KEY_CAL_HEAD_HPA,
                            Float.NaN));
        } catch (Throwable ignored) {
            return Float.NaN;
        }
    }

    // ---- pressure bands (3.305, Tim) ----
    // Calibration measures pressure nearest the
    // ground (highest hPa, 0%) then nearest head
    // (lowest hPa, 100%); the range splits by 5
    // into 20% bands, one per submenu ring.
    // Virtual position is stack truth: main ring
    // 0%, entering a submenu +20% (20/40/60/80/
    // 100 max), exiting -20%, clamped 0..100.
    // Movement is anchor-relative: after the
    // baseline lands at entry+1.5s, enter needs
    // pressure to DROP by requiredDelta from the
    // anchor (pulled closer/raised), exit needs
    // it to RISE by requiredDelta held the full
    // 2s back sustain. Sensitivity gives more or
    // less room: required = one band (20% of the
    // calibrated range) x 100/sensitivity, so
    // 100% = full band, 200% = 10% of range
    // (less movement), 50% = 40% (more room).
    public static final String
            KEY_PRESSURE_SENSITIVITY_305 =
            "pressure_sensitivity_pct_305";
    public static final String KEY_CAL_DATE_MS =
            "ring_cal_date_ms";
    public static final int
            PRESSURE_SENS_MIN_305 = 25;
    public static final int
            PRESSURE_SENS_MAX_305 = 300;
    public static final int
            PRESSURE_SENS_DEFAULT_305 = 100;
    /** Minimum usable ground->head range.
     *  3.307: 0.05 hPa (~42cm) rejected
     *  Tim's real arm range on every
     *  calibration road; 0.02 accepted
     *  with the required-delta noise
     *  floor below still guarding
     *  deliberate movement. */
    public static final float
            MIN_CAL_RANGE_305_HPA = 0.02f;
    /** Required-delta noise floor (hPa): below
     *  this a sustained offset is sensor noise /
     *  hand tremor, not a deliberate move. The
     *  40%-of-range cap still wins on a tiny
     *  range so the floor can never demand more
     *  than two bands. */
    public static final float
            REQUIRED_FLOOR_305_HPA = 0.0012f;

    public static String pressureBandsMarker305() {
        return "pressure-bands-3.305";
    }

    public static int clampPressureSensitivity305(
            int pct) {
        return Math.max(PRESSURE_SENS_MIN_305,
                Math.min(PRESSURE_SENS_MAX_305, pct));
    }

    /** One band = range/5. Pure. */
    public static float bandHpa305(float rangeHpa) {
        return Float.isFinite(rangeHpa)
                && rangeHpa > 0f
                ? rangeHpa / RING_LEVELS : 0f;
    }

    /** Ground->head capture usable? Pure. */
    public static boolean validCalibration305(
            float groundHpa, float headHpa) {
        return Float.isFinite(groundHpa)
                && Float.isFinite(headHpa)
                && groundHpa - headHpa
                        >= MIN_CAL_RANGE_305_HPA;
    }

    /**
     * Required pressure change to move in or out
     * (3.305, pure): 20% of range x
     * 100/sensitivity, percent clamped 2..40% of
     * range, then the noise floor
     * max(0.0012, quantum/2, sigma*2) applied
     * but never above 40% of range.
     */
    public static float requiredDeltaHpa305(
            float rangeHpa, int sensitivityPct,
            float quantumHpa, float sigmaHpa) {
        // 3.362 (Tim screenshots: range 0.040,
        // sensitivity 25% made in/out need
        // 0.0160 = 40% of range): one level step
        // is EXACTLY 25% of the calibrated range
        // (0.0100 hPa on his range). Sensitivity,
        // quantum and sigma no longer multiply
        // the thresholds away; sensitivity scales
        // smoothing only (sensitivityTau362),
        // sustain/hysteresis reject noise.
        // 3.366: fixed step per level from the
        // ring-open anchor; 3.367 setting,
        // 3.368 default 0.01 (liveStep367 is
        // loaded from prefs on ring open and
        // defaults to STEP_DEFAULT_368).
        return liveStep367;
    }

    /** Required change as % of calibrated range. */
    public static float requiredPercent305(
            float rangeHpa, int sensitivityPct,
            float quantumHpa, float sigmaHpa) {
        float range = Float.isFinite(rangeHpa)
                && rangeHpa > 0f ? rangeHpa
                : DEFAULT_ARM_RANGE_HPA;
        return requiredDeltaHpa305(range,
                sensitivityPct, quantumHpa, sigmaHpa)
                / range * 100f;
    }

    /** Virtual position % at a submenu depth. */
    public static int positionForLevel305(
            int level) {
        return Math.max(0, Math.min(RING_LEVELS,
                level)) * (int) PERCENT_PER_RING;
    }

    /** Entering a submenu: position +20, max 100. */
    public static int positionAfterEnter305(
            int positionPct) {
        return Math.min(100, Math.max(0,
                positionPct)
                + (int) PERCENT_PER_RING);
    }

    /** Exiting a submenu: position -20, min 0. */
    public static int positionAfterExit305(
            int positionPct) {
        return Math.max(0, Math.min(100,
                positionPct)
                - (int) PERCENT_PER_RING);
    }

    /** Median of samples (calibration capture). */
    public static float median305(float[] values) {
        if (values == null || values.length == 0) {
            return Float.NaN;
        }
        float[] sorted = values.clone();
        java.util.Arrays.sort(sorted);
        int n = sorted.length;
        return n % 2 == 1 ? sorted[n / 2]
                : (sorted[n / 2 - 1]
                        + sorted[n / 2]) / 2f;
    }

    /**
     * Sensitivity migration (3.305, pure): an
     * explicitly saved new pref wins; else an
     * explicitly saved legacy motion-debug
     * sensitivity is kept (clamped 25..300);
     * else the new default 100. The legacy
     * code default (282, tuned under the old
     * enter-8% model) never seeds the new
     * setting by itself.
     */
    public static int sensitivityMigration305(
            boolean newPresent, int newValue,
            boolean oldPresent, int oldValue) {
        if (newPresent) {
            return clampPressureSensitivity305(
                    newValue);
        }
        if (oldPresent) {
            return clampPressureSensitivity305(
                    oldValue);
        }
        return PRESSURE_SENS_DEFAULT_305;
    }

    /** Calibrated ground->head range, or NaN. */
    public static float calibratedRangeHpa305(
            Context c) {
        try {
            if (c == null) return Float.NaN;
            SharedPreferences p =
                    c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            float ground = p.getFloat(
                    KEY_CAL_GROUND_HPA, Float.NaN);
            float head = p.getFloat(
                    KEY_CAL_HEAD_HPA, Float.NaN);
            if (validCalibration305(ground, head)) {
                return ground - head;
            }
            float delta = p.getFloat(
                    KEY_CAL_SELECT_HPA, 0f);
            if (p.getBoolean(KEY_CALIBRATED, false)
                    && Float.isFinite(delta)
                    && delta
                            >= MIN_CAL_RANGE_305_HPA) {
                return delta;
            }
        } catch (Throwable ignored) {
        }
        return Float.NaN;
    }

    public static boolean pressureCalibrated305(
            Context c) {
        return Float.isFinite(
                calibratedRangeHpa305(c));
    }

    /** Working range: calibrated, else the
     *  labelled uncalibrated estimate. */
    public static float effectiveRangeHpa305(
            Context c) {
        float cal = calibratedRangeHpa305(c);
        return Float.isFinite(cal) ? cal
                : DEFAULT_ARM_RANGE_HPA;
    }

    /**
     * Authoritative pressure sensitivity % for
     * menu in/out (3.305). Seeds once from an
     * explicitly saved legacy sensitivity;
     * otherwise default 100.
     */
    public static int pressureSensitivityPct305(
            Context c) {
        try {
            if (c == null) {
                return PRESSURE_SENS_DEFAULT_305;
            }
            SharedPreferences p =
                    c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            boolean newPresent = p.contains(
                    KEY_PRESSURE_SENSITIVITY_305);
            boolean oldPresent = p.contains(
                    "motion_dbg_sensitivityPct");
            int value = sensitivityMigration305(
                    newPresent,
                    p.getInt(
                            KEY_PRESSURE_SENSITIVITY_305,
                            PRESSURE_SENS_DEFAULT_305),
                    oldPresent,
                    p.getInt(
                            "motion_dbg_sensitivityPct",
                            PRESSURE_SENS_DEFAULT_305));
            if (!newPresent && oldPresent) {
                p.edit().putInt(
                        KEY_PRESSURE_SENSITIVITY_305,
                        value).apply();
            }
            return value;
        } catch (Throwable ignored) {
            return PRESSURE_SENS_DEFAULT_305;
        }
    }

    // Live band config: calibration save and the
    // sensitivity slider publish here so a live
    // DepthStepper picks thresholds up without
    // an app restart (next ring open re-reads
    // prefs anyway).
    static volatile float liveBandRange305 =
            Float.NaN;
    static volatile int liveBandSens305 = -1;
    static volatile float liveBandQuantum305;
    static volatile float liveBandSigma305;
    // 3.362 exact live-scale endpoints,
    // published on calibration save/reset and
    // ring sensor start so a live DepthStepper
    // thresholds on the calibration live-test
    // position %, not an anchor-relative move.
    static volatile float liveGround362 =
            Float.NaN;
    static volatile float liveHead362 =
            Float.NaN;
    public static void publishLiveScale362(
            float groundHpa, float headHpa) {
        if (validCalibration305(groundHpa,
                headHpa)) {
            liveGround362 = groundHpa;
            liveHead362 = headHpa;
        } else {
            liveGround362 = Float.NaN;
            liveHead362 = Float.NaN;
        }
    }

    public static void publishBandConfig305(
            float rangeHpa, int sensitivityPct,
            float quantumHpa, float sigmaHpa) {
        if (Float.isFinite(rangeHpa)
                && rangeHpa > 0f) {
            liveBandRange305 = rangeHpa;
        }
        liveBandSens305 =
                clampPressureSensitivity305(
                        sensitivityPct);
        liveBandQuantum305 = quantumHpa;
        liveBandSigma305 = sigmaHpa;
    }

    /** Sensitivity slider moved: persist + live. */
    public static void notePressureSensitivity305(
            Context c, int sensitivityPct) {
        int value = clampPressureSensitivity305(
                sensitivityPct);
        try {
            if (c != null) {
                c.getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE).edit()
                        .putInt(
                                KEY_PRESSURE_SENSITIVITY_305,
                                value)
                        .apply();
            }
        } catch (Throwable ignored) {
        }
        publishBandConfig305(
                effectiveRangeHpa305(c), value,
                liveBandQuantum305,
                liveBandSigma305);
    }

    /** Required in/out change from prefs. */
    public static float requiredDeltaHpa305(
            Context c) {
        float quantum = 0f, sigma = 0f;
        try {
            if (c != null) {
                SharedPreferences p =
                        c.getSharedPreferences(PREFS,
                                Context.MODE_PRIVATE);
                quantum = p.getFloat(
                        KEY_CAL_QUANTUM_HPA, 0f);
                sigma = p.getFloat(
                        KEY_CAL_SIGMA_HPA, 0f);
            }
        } catch (Throwable ignored) {
        }
        return requiredDeltaHpa305(
                effectiveRangeHpa305(c),
                pressureSensitivityPct305(c),
                quantum, sigma);
    }

    /**
     * Calibration readout for Settings /
     * calibration screen: ground, head, range,
     * one band, sensitivity, required change,
     * and live pressure + normalized position
     * when a current sample is supplied.
     * Uncalibrated state is labelled with the
     * default-range estimate and a prompt.
     */
    public static String calibrationReadout305(
            Context c, float currentHpa) {
        try {
            SharedPreferences p = c == null ? null
                    : c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            float ground = p == null ? Float.NaN
                    : p.getFloat(KEY_CAL_GROUND_HPA,
                            Float.NaN);
            float head = p == null ? Float.NaN
                    : p.getFloat(KEY_CAL_HEAD_HPA,
                            Float.NaN);
            float range = effectiveRangeHpa305(c);
            int sens = pressureSensitivityPct305(c);
            float required =
                    requiredDeltaHpa305(c);
            StringBuilder sb = new StringBuilder();
            if (validCalibration305(ground, head)) {
                sb.append(String.format(
                        java.util.Locale.US,
                        "Ground %.3f hPa (0%%), "
                                + "head %.3f hPa "
                                + "(100%%)\nRange "
                                + "%.3f hPa, one band "
                                + "(25%%) = %.3f hPa",
                        ground, head, range,
                        bandHpa305(range)));
                long date = p.getLong(
                        KEY_CAL_DATE_MS, 0L);
                if (date > 0L) {
                    sb.append("\nCalibrated ")
                            .append(new java.text
                                    .SimpleDateFormat(
                                            "yyyy-MM-dd",
                                            java.util
                                                    .Locale.US)
                                    .format(new java
                                            .util.Date(
                                                    date)));
                }
            } else if (pressureCalibrated305(c)) {
                sb.append(String.format(
                        java.util.Locale.US,
                        "Calibrated range %.3f "
                                + "hPa, one band "
                                + "(25%%) = %.3f hPa"
                                + "\nRecalibrate to "
                                + "store ground/head "
                                + "endpoints.",
                        range, bandHpa305(range)));
            } else {
                sb.append(String.format(
                        java.util.Locale.US,
                        "Not calibrated yet. "
                                + "Using default "
                                + "range estimate "
                                + "%.3f hPa (one band "
                                + "%.3f hPa).\n"
                                + "Calibrate: hold "
                                + "nearest the ground, "
                                + "then nearest head.",
                        range, bandHpa305(range)));
            }
            sb.append(String.format(
                    java.util.Locale.US,
                    "\nNew pressure measurement "
                            + "entering each submenu; "
                            + "+%.3f hPa enters next "
                            + "(raising lowers hPa), "
                            + "reverse -%.3f exits. "
                            + "Median anchor/decision "
                            + "samples stop glitching. "
                            + "Sensitivity %d%% is "
                            + "display smoothing only.",
                    stepHpa367(c), stepHpa367(c),
                    sens));
            sb.append("\n")
                    .append(accuracyReadout367(c));
            if (Float.isFinite(currentHpa)) {
                float pct = percentForPressure(
                        currentHpa, ground, head);
                sb.append(String.format(
                        java.util.Locale.US,
                        "\nNow %.3f hPa, position "
                                + "%s",
                        currentHpa,
                        Float.isNaN(pct) ? "--%"
                                : String.format(
                                        java.util
                                                .Locale.US,
                                        "%.0f%%", pct)));
            }
            // 3.360 calibration review:
            // one readout names every road
            // so settings/diagnostics cannot
            // disagree: split-5 bands,
            // sensitivity, depth sensors,
            // baselines, app-close rule.
            sb.append("\nDepth sensors: ")
                    .append(DepthSensors348
                            .diagnostics(c));
            sb.append(String.format(
                    java.util.Locale.US,
                    "\n3.367: new measurement"
                            + " each submenu, step"
                            + " setting 0.005/0.01/0.02"
                            + " hPa enters next,"
                            + " reverse exits, no"
                            + " waits."
                            + "\nApp close: only drop"
                            + " >=30 points (50->20)"
                            + " held 700ms after"
                            + " neutral 40-60 held"
                            + " 2.5s; app-close range"
                            + " %.3f hPa (floored).",
                    AppMask.appCloseRange360(
                            range)));
            return sb.toString();
        } catch (Throwable ignored) {
            return "Pressure calibration "
                    + "unavailable.";
        }
    }

    /**
     * Effective hPa per depth step at a sensitivity
     * setting (3.202, pure): base step divided by
     * the multiplier, floored by the measured
     * sensor noise so 1000 cannot fire on noise --
     * floor is max(0.00014, quantum/5, sigma*1.35),
     * never above the base step. The absolute
     * floor dropped 0.0004 -> 0.0002 in 3.207:
     * at 3500 the scaled step (0.010/35 =
     * 0.00029) was already floored to 0.0004, so
     * a plain bump to 5000 would have changed
     * nothing. Quantum/sigma floors still guard
     * a noisy sensor. Oversampled smoothing
     * (tau up to 400ms) + 400ms sustain resolve
     * a sustained sub-quantum offset.
     * At scale 5000 with a quiet sensor:
     * 0.010 -> 0.0002 hPa (~1/15 inch per menu).
     */
    public static float effectiveStepHpa(float baseStep,
            int sensitivityX, float quantumHpa,
            float sigmaHpa) {
        float base = Float.isFinite(baseStep)
                && baseStep > 0f ? baseStep
                : DEPTH_STEP_DEFAULT_HPA;
        float scaled = base
                / sensitivityMultiplier(sensitivityX);
        float floor = 0.00014f;
        if (Float.isFinite(quantumHpa)
                && quantumHpa > 0f) {
            floor = Math.max(floor, quantumHpa / 5f);
        }
        if (Float.isFinite(sigmaHpa) && sigmaHpa > 0f) {
            floor = Math.max(floor, sigmaHpa * 1.35f);
        }
        return Math.min(base, Math.max(scaled, floor));
    }

    /** Effective step from prefs + measured noise. */
    public static float effectiveDepthStepHpa(
            Context c) {
        try {
            float quantum = 0f, sigma = 0f;
            if (c != null) {
                SharedPreferences p =
                        c.getSharedPreferences(PREFS,
                                Context.MODE_PRIVATE);
                quantum = p.getFloat(
                        KEY_CAL_QUANTUM_HPA, 0f);
                sigma = p.getFloat(
                        KEY_CAL_SIGMA_HPA, 0f);
            }
            return effectiveStepHpa(depthStepHpa(c),
                    pressureSensitivityX(c),
                    quantum, sigma);
        } catch (Throwable ignored) {
            return effectiveStepHpa(
                    DEPTH_STEP_DEFAULT_HPA,
                    SENSITIVITY_X_DEFAULT, 0f, 0f);
        }
    }

    /**
     * Calibration step taken from the 5000 scale
     * (3.207, Tim): the measured calibration step
     * divided by the 50x multiplier, noise-
     * floored exactly like the runtime effective
     * step, so what calibration saves is what
     * depth actually uses. Pure.
     */
    public static float calibrationScaledStepHpa(
            float measuredStepHpa, float quantumHpa,
            float sigmaHpa) {
        return effectiveStepHpa(measuredStepHpa,
                SENSITIVITY_X_DEFAULT, quantumHpa,
                sigmaHpa);
    }

    /**
     * Calibration range taken from the 5000
     * scale (3.207, Tim): the captured ground->
     * head delta divided by the 50x multiplier.
     * The percent endpoints stay physical
     * (ground 0% / head 100%, 100 steps); this
     * is the working span at scale. Pure.
     */
    public static float calibrationScaledRangeHpa(
            float deltaHpa) {
        float d = Float.isFinite(deltaHpa)
                && deltaHpa > 0f ? deltaHpa
                : DEFAULT_ARM_RANGE_HPA;
        return d / sensitivityMultiplier(
                SENSITIVITY_X_DEFAULT);
    }

    /**
     * Smoothing tau for a step size (3.202): the
     * smaller the step, the longer the averaging,
     * so 1000x sensitivity reads a sustained
     * height change, not sample noise. Pure.
     */
    public static float smoothingTauForStep(
            float stepHpa) {
        // 3.233: shorter taus (was 160/240/320/400)
        // so a real pull registers sooner; decision
        // EMA + sustain/hysteresis still reject
        // jitter, so the menu does not jump.
        if (!Float.isFinite(stepHpa)
                || stepHpa >= 0.005f) return 120f;
        if (stepHpa >= 0.002f) return 180f;
        return stepHpa >= 0.0004f ? 240f : 280f;
    }

    /**
     * Continuous zoom preview between depth steps
     * (3.187): fractional progress toward the next
     * 0.01 hPa step grows the ring toward entering
     * (up to +45% at the enter threshold), progress
     * back shrinks it toward exiting. At a settled
     * step the scale is 1. Pure, harness-tested.
     */
    public static float depthPreviewScale(
            float depthFloat, int currentStep) {
        return depthPreviewScale(depthFloat,
                currentStep, DepthStepper.ENTER_AT,
                DepthStepper.ENTER_AT);
    }

    /** Preview with baseline headroom (3.204):
     * progress is toward the actual enter/back
     * threshold for this submenu level. */
    public static float depthPreviewScale(
            float depthFloat, int currentStep,
            float enterAt, float backAt) {
        if (!Float.isFinite(depthFloat)) return 1f;
        float rel = depthFloat - currentStep;
        float denom = rel >= 0f
                ? (enterAt > 0f ? enterAt
                        : DepthStepper.ENTER_AT)
                : (backAt > 0f ? backAt
                        : DepthStepper.ENTER_AT);
        float progress = rel / denom;
        progress = Math.max(-1f,
                Math.min(1f, progress));
        // Deadzone: rest noise must not move ring.
        if (Math.abs(progress) < 0.04f) return 1f;
        return 1f + progress * MotionDebug.get(
                "previewZoomPct") / 100f;
    }

    /**
     * 50% midpoint model (3.193, Tim): the pressure
     * captured when a menu opens / changes is the 50%
     * point of the calibrated range. Pulling closer
     * (depth steps +, pressure fall) moves from 50%
     * toward the face end (100%); pushing away moves
     * toward the ground end (0%). Every menu change
     * re-captures the midpoint where the phone is, so
     * forward and back are each one short step away
     * and never require reaching to either extreme.
     * Pure, harness-tested.
     */
    public static float midpointFraction(
            float depthSteps, float stepsPerRange) {
        float steps = Float.isFinite(stepsPerRange)
                && stepsPerRange > 0f
                ? stepsPerRange : ITEMS_PER_ARM_DEFAULT;
        if (!Float.isFinite(depthSteps)) return 0.5f;
        return Math.max(0f, Math.min(1f,
                0.5f + depthSteps / steps));
    }

    /**
     * Calibrated endpoints from the opening pressure
     * (3.193, Tim): calibration/menu opening assumes
     * the phone starts at the midpoint, so opening
     * pressure IS the 50% point of the calibrated
     * range. Face endpoint = opening - halfRange
     * (pressure falls raising to face), ground
     * endpoint = opening + halfRange (pressure rises
     * lowering to ground). Pure, harness-tested.
     */
    public static float faceEndpointHpa(
            float openingHpa, float rangeHpa) {
        float range = Float.isFinite(rangeHpa)
                && rangeHpa > 0f ? rangeHpa
                : DEFAULT_ARM_RANGE_HPA;
        return openingHpa - range / 2f;
    }

    public static float groundEndpointHpa(
            float openingHpa, float rangeHpa) {
        float range = Float.isFinite(rangeHpa)
                && rangeHpa > 0f ? rangeHpa
                : DEFAULT_ARM_RANGE_HPA;
        return openingHpa + range / 2f;
    }

    /** Fraction of a pressure between the endpoints
     *  implied by an opening (midpoint) pressure. */
    public static float fractionForPressure(
            float hpa, float openingHpa, float rangeHpa) {
        float range = Float.isFinite(rangeHpa)
                && rangeHpa > 0f ? rangeHpa
                : DEFAULT_ARM_RANGE_HPA;
        if (!Float.isFinite(hpa)
                || !Float.isFinite(openingHpa)) {
            return 0.5f;
        }
        // Opening = 50%; fall toward face -> 100%.
        return Math.max(0f, Math.min(1f,
                0.5f + (openingHpa - hpa) / range));
    }

    /** Inverse of midpointFraction (steps from 50%). */
    public static float depthStepsForFraction(
            float fraction, float stepsPerRange) {
        float steps = Float.isFinite(stepsPerRange)
                && stepsPerRange > 0f
                ? stepsPerRange : ITEMS_PER_ARM_DEFAULT;
        float f = Float.isFinite(fraction)
                ? Math.max(0f, Math.min(1f, fraction))
                : 0.5f;
        return (f - 0.5f) * steps;
    }

    /**
     * Strong display smoothing (3.193, Tim: smooth
     * in/out, not jump all over): frame-rate
     * independent EMA toward target, tau 200ms
     * (3.211, was 130 -- jumpy in/out), with
     * a settle snap so it truly stops at rest.
     */
    public static float smoothScale(float current,
            float target, long dtMs) {
        if (!Float.isFinite(target)) return current;
        if (!Float.isFinite(current)) return target;
        float next = current + (target - current)
                * smoothFactor(
                        Math.max(1L, Math.min(100L, dtMs)),
                        200f);
        return Math.abs(target - next) < 0.0015f
                ? target : next;
    }

    /** Calibrated arm range, else default ~0.053. */
    public static float armRangeHpa(float calDeltaHpa,
                                    boolean calibrated) {
        if (calibrated && Float.isFinite(calDeltaHpa)
                && calDeltaHpa >= MIN_CAL_DELTA_HPA) {
            return Math.min(1f, calDeltaHpa);
        }
        return DEFAULT_ARM_RANGE_HPA;
    }

    public static float hpaPerItem(float armRangeHpa,
                                   float itemsPerRange) {
        float arm = Float.isFinite(armRangeHpa)
                && armRangeHpa > 0f ? armRangeHpa
                : DEFAULT_ARM_RANGE_HPA;
        return arm / clampItemsPerArmRange(itemsPerRange);
    }

    /** Select/back threshold beyond full arm range. */
    public static float armSelectThresholdHpa(
            float armRangeHpa) {
        float arm = Float.isFinite(armRangeHpa)
                && armRangeHpa > 0f ? armRangeHpa
                : DEFAULT_ARM_RANGE_HPA;
        return arm * 1.15f;
    }

    /**
     * Raw items traversed for a pressure delta from
     * baseline. Raise = fall = advance (+), lower =
     * rise = retreat (-); invert flips. Small deadzone
     * (0.08 item) kills sensor noise at rest; clamped
     * to itemsPerRange + 2 so overshoot is bounded.
     */
    public static float armItemsForDelta(float deltaHpa,
            float armRangeHpa, float itemsPerRange,
            boolean invert) {
        if (!Float.isFinite(deltaHpa)) return 0f;
        float items = clampItemsPerArmRange(itemsPerRange);
        float per = hpaPerItem(armRangeHpa, items);
        float raw = (invert ? deltaHpa : -deltaHpa) / per;
        if (Math.abs(raw) < 0.08f) return 0f;
        float cap = items + 2f;
        return Math.max(-cap, Math.min(cap, raw));
    }

    /**
     * Magnetic snap with smooth glide between items:
     * target = raw - k*sin(2pi*raw)/(2pi), k=0.55.
     * Slope is 0.45 at whole items (lingers/snaps on
     * the item) and 1.55 between (glides through);
     * monotonic, exact at integers and half-steps.
     * Within 0.06 item it snaps exactly.
     */
    public static float magneticArmItems(float rawItems) {
        if (!Float.isFinite(rawItems)) return 0f;
        float nearest = Math.round(rawItems);
        if (Math.abs(rawItems - nearest) < 0.06f) {
            return nearest;
        }
        return (float) (rawItems - 0.55
                * Math.sin(2.0 * Math.PI * rawItems)
                / (2.0 * Math.PI));
    }

    /** Inches of height for a pressure step. */
    public static float inchesForStepHpa(float stepHpa) {
        return Float.isFinite(stepHpa) && stepHpa > 0f
                ? stepHpa / HPA_PER_INCH : 0f;
    }

    /**
     * Menu-depth stepper (3.183, Tim). Zero baseline
     * at ring open (phone toward ground); each step
     * closer to face (pressure fall) enters one menu
     * level, each step back goes back one level.
     * Hysteresis: enter at current+0.8 step, back at
     * current-0.8 (0.6-step band, no flutter at a
     * boundary); candidate must sustain 200ms (glitch
     * spikes rejected); 500ms cooldown between depth
     * actions (submenu zoom is 360ms); one action per
     * sample, further steps fire after cooldown if
     * still beyond threshold. Pure, harness-tested.
     */
    /**
     * Fresh pressure-zero capture (3.184, Tim: zero
     * out when the menu opens). Discards any old
     * baseline, averages raw samples over a fixed
     * window from the FIRST sample after open (not
     * from hook time, so sensor warmup cannot eat
     * the window), rejects >0.5 hPa spikes once a
     * running average exists, and only completes
     * with >=3 samples (window extends to 1.5s for
     * sparse sensors). Pure, harness-tested.
     */
    public static final class ZeroCapture {
        public static final long MAX_WINDOW_MS = 1500L;
        public static final int MIN_SAMPLES = 3;
        long windowMs;
        long firstMs = -1;
        double sum;
        int count;
        boolean done;
        float value = Float.NaN;
        // 3.241 stable capture: when >0, the
        // window only completes if pressure
        // stayed within this range; a window
        // captured while the phone was still
        // settling (lowering) biased the
        // baseline, so returning to normal
        // height read as a raise and entered
        // menus unasked. Unstable windows
        // restart; hard cap so capture can
        // never hang.
        float stableRangeHpa = 0f;
        long captureStartMs = -1;
        float minHpa = Float.NaN;
        float maxHpa = Float.NaN;
        // 3.279: stable restarts bounded to
        // 700ms (was 6000 -- at Tim's 8%/282%
        // defaults the stable range was
        // ~0.0004hPa, ~3mm of height, so a
        // hand-held window restarted for
        // seconds). Callers also drop the
        // stable check at the due time and
        // force-finish at the hard deadline.
        public static final long
                STABLE_MAX_CAPTURE_MS = 700L;
        // 3.279 pull-detect: pressure FALLING
        // more than this below the window's
        // early segment = Tim pulled closer
        // during capture; finish at once with
        // the early (pre-pull) value so the
        // pull registers as depth instead of
        // becoming the baseline. 0 = off.
        float pullDetectHpa = 0f;
        // 3.279 recency-weighted capture value
        // (EMA tau 120ms): the window ends at
        // the due time, so a plain average
        // biases toward where the phone was at
        // window start if it was still settling
        // (lowering after a submenu enter).
        // Weighting toward the last samples
        // captures where it settled.
        double wAvg = Double.NaN;
        long wLastMs = -1;
        double earlySum;
        int earlyCount;
        int pullStreak;
        boolean pulledCapture;
        boolean forceNext;
        // 3.282: baseline must not land before
        // this time (menu entry + 1500ms). A pull
        // detected during the window stores its
        // pre-pull value here and finishes at
        // notBeforeMs if still held, instead of
        // capturing early / at the pulled height.
        long notBeforeMs = -1;
        float pendingPullValue = Float.NaN;

        public ZeroCapture(long windowMs) {
            reset(windowMs);
        }

        public void reset(long windowMs) {
            this.windowMs = Math.max(100L, windowMs);
            firstMs = -1;
            sum = 0;
            count = 0;
            done = false;
            value = Float.NaN;
            captureStartMs = -1;
            minHpa = Float.NaN;
            maxHpa = Float.NaN;
            wAvg = Double.NaN;
            wLastMs = -1;
            earlySum = 0;
            earlyCount = 0;
            pullStreak = 0;
            pulledCapture = false;
            forceNext = false;
            notBeforeMs = -1;
            pendingPullValue = Float.NaN;
        }

        /** Force-finish now (3.279 hard
         * deadline): average what exists, or
         * take the very next sample alone.
         * Baseline can never starve. */
        public boolean forceFinish() {
            if (done) return true;
            if (count > 0) return finish();
            forceNext = true;
            return false;
        }

        /** Finish with an explicit value
         * (3.279 pre-pull candidate). */
        public boolean finishWith(float v,
                                  boolean pulled) {
            if (!Float.isFinite(v)) return false;
            value = v;
            done = true;
            pulledCapture = pulled;
            return true;
        }

        public boolean pulledCapture() {
            return pulledCapture;
        }

        /** Feed a sample; true once zero is captured. */
        public boolean feed(float hpa, long nowMs) {
            if (done) return true;
            if (!Float.isFinite(hpa) || hpa < 300f
                    || hpa > 1200f) return false;
            if (forceNext) {
                sum = hpa;
                count = 1;
                wAvg = hpa;
                wLastMs = nowMs;
                return finish();
            }
            // 3.282 deferred pre-pull capture: held
            // pull finishes at notBeforeMs with the
            // pre-pull value; released pull clears
            // and normal capture proceeds. Samples
            // at the pulled height never enter the
            // capture average meanwhile.
            if (!Float.isNaN(pendingPullValue)) {
                if (nowMs < notBeforeMs) {
                    return false;
                }
                float pv = pendingPullValue;
                pendingPullValue = Float.NaN;
                if (pullDetectHpa > 0f
                        && hpa < pv - pullDetectHpa) {
                    return finishWith(pv, true);
                }
            }
            if (firstMs < 0) firstMs = nowMs;
            // 3.279 early segment + pull-detect
            // (see pullDetectHpa). Early = first
            // 3 samples within 150ms; a sustained
            // fall past the threshold after that
            // is a pull, not settling (settling
            // lowers the phone: pressure rises).
            if (pullDetectHpa > 0f) {
                if (earlyCount < 3
                        && nowMs - firstMs <= 150L
                        && pullStreak == 0) {
                    earlySum += hpa;
                    earlyCount++;
                } else if (earlyCount >= 2
                        && hpa < (float) (earlySum
                                / earlyCount)
                                - pullDetectHpa) {
                    if (++pullStreak >= 2) {
                        float earlyAvg = (float)
                                (earlySum / earlyCount);
                        if (nowMs < notBeforeMs) {
                            // 3.282: hold the
                            // pre-pull candidate;
                            // baseline lands at
                            // 1.5s, not early.
                            pendingPullValue =
                                    earlyAvg;
                            return false;
                        }
                        return finishWith(earlyAvg,
                                true);
                    }
                    return false;
                } else {
                    pullStreak = 0;
                }
            }
            if (captureStartMs < 0) {
                captureStartMs = nowMs;
            }
            if (count >= MIN_SAMPLES) {
                double avg = sum / count;
                if (Math.abs(hpa - avg) > 0.5) {
                    // Warmup/glitch spike: skip it,
                    // but do not hang forever.
                    if (nowMs - firstMs
                            >= MAX_WINDOW_MS) {
                        return finish();
                    }
                    return false;
                }
            }
            sum += hpa;
            count++;
            if (Double.isNaN(wAvg) || wLastMs < 0) {
                wAvg = hpa;
            } else {
                double a = 1.0 - Math.exp(
                        -Math.max(1L, nowMs - wLastMs)
                                / 120.0);
                wAvg += (hpa - wAvg) * a;
            }
            wLastMs = nowMs;
            if (Float.isNaN(minHpa)
                    || hpa < minHpa) {
                minHpa = hpa;
            }
            if (Float.isNaN(maxHpa)
                    || hpa > maxHpa) {
                maxHpa = hpa;
            }
            long elapsed = nowMs - firstMs;
            boolean windowDone =
                    (elapsed >= windowMs
                            && count >= MIN_SAMPLES)
                    || elapsed >= MAX_WINDOW_MS;
            if (windowDone && stableRangeHpa > 0f
                    && maxHpa - minHpa
                            > stableRangeHpa
                    && nowMs - captureStartMs
                            < STABLE_MAX_CAPTURE_MS) {
                // Still settling: restart the
                // window from this sample.
                firstMs = nowMs;
                sum = hpa;
                count = 1;
                minHpa = maxHpa = hpa;
                wAvg = hpa;
                wLastMs = nowMs;
                earlySum = hpa;
                earlyCount = 1;
                pullStreak = 0;
                return false;
            }
            if (windowDone
                    && nowMs >= notBeforeMs) {
                return finish();
            }
            return false;
        }

        private boolean finish() {
            if (count <= 0) return false;
            value = Double.isNaN(wAvg)
                    ? (float) (sum / count)
                    : (float) wAvg;
            done = true;
            return true;
        }

        public boolean done() { return done; }
        public boolean started() { return firstMs >= 0; }
        public float value() { return value; }
        public int samples() { return count; }
    }

    /**
     * Centered menu-depth stepper (3.193, Tim).
     * The pressure captured at menu open / every menu
     * change is the 50% midpoint: pull closer
     * (pressure fall) one step = forward/enter, push
     * away (pressure rise) one step = back, each from
     * wherever the phone already is, so navigating
     * never needs reaching to ground or face extremes.
     * Smooth in/out, not jump all over: strong EMA
     * smoothing (tau 240ms), midpoint deadzone,
     * enter/back hysteresis (fire at 0.8 step, rearm
     * only back near the midpoint at 0.25 step),
     * 250ms sustain, 650ms cooldown, and ONE depth
     * action per crossing -- after firing it stays
     * disarmed until the phone returns near the
     * midpoint or a menu change re-captures a new
     * midpoint (resetZero), so a single pull can
     * never double-step through two menus.
     * Pure, harness-tested.
     */
    public static final class DepthStepper {
        public static final long CALIBRATE_MS = 350L;
        // Anti-jump (3.199, Tim: shouldn't jump,
        // enter raised a few inches, back lowered
        // a few inches, never leave a menu when
        // the phone hasn't been lowered): full
        // step to fire, 400ms sustained crossing,
        // wide deadzone, long cooldown.
        // 3.210: 150ms sustain / 500ms cooldown
        // fixed enter-never-fires but Tim reports
        // menu going in/out jumpy (3.211): single
        // decision means sustain can go back up
        // without the fused veto, so 300ms sustain
        // + 900ms cooldown (preserved across menu
        // changes, see resetZero) + tighter grace.
        // 3.233 (Tim: easier/reliable, no jumping):
        // shorter sustains/cooldown + candidate
        // hysteresis below; back still longer than
        // enter, reversal still longest/deeper.
        public static final long SUSTAIN_MS = 200L;
        /** Back sustain (3.284, Tim: "make the
         * pressure back work when the pressure
         * changes to a lower point for
         * 2 seconds"): depth must stay at/past
         * the lower/back point CONTINUOUSLY for
         * a full 2000ms before back fires.
         * Physical sign: barometric hPa RISES
         * when the phone is lowered; "lower
         * point" is the depth/height lower
         * point past the back threshold, not
         * hPa falling (hPa falling = pull
         * closer = enter, unchanged). Leaving
         * the lower point resets the timer
         * (no hysteresis/grace for back below).
         * Supersedes the saved back-sustain
         * slider (451ms screenshot default). */
        public static final long BACK_SUSTAIN_MS =
                2000L;
        /** Reversal guard (3.222): right after an
         * enter, the baseline is re-captured at
         * the pulled-in position, so simply
         * relaxing the arm reads as push-back
         * past -10%. For this window an opposite
         * action needs a deeper push held longer;
         * a deliberate push still exits. */
        public static final long REVERSAL_GUARD_MS =
                2500L;
        public static final long REVERSAL_SUSTAIN_MS =
                500L;
        public static final float
                REVERSAL_THRESHOLD_MULT = 1.35f;
        public static final long COOLDOWN_MS = 650L;
        public static final long CANDIDATE_GRACE_MS =
                180L;
        /** Candidate hysteresis (3.233): once a
         * crossing starts sustaining, it keeps
         * sustaining while depth stays past this
         * fraction of the threshold, so hovering
         * near +/-10% enters reliably instead of
         * restarting the clock on every dip; a
         * fresh candidate still needs full depth,
         * and jitter far under the band clears. */
        public static final float
                CANDIDATE_HYSTERESIS = 0.85f;
        // 0.75 + 0.15 deadzone = 0.9 step (few
        // inches) of raw height change to fire.
        public static final float ENTER_AT = 0.75f;
        /** Rearm only near the 50% midpoint. */
        public static final float REARM_AT = 0.35f;
        /** Rest-noise deadzone around the midpoint. */
        public static final float DEADZONE_STEPS = 0.15f;
        /** Drift-anchor band/tau: slow barometric
         * drift inside this band is absorbed into
         * the anchor, so it can never accumulate
         * into a menu exit; a few-inch move crosses
         * the band far faster than the anchor. */
        public static final float DRIFT_BAND_STEPS = 0.4f;
        public static final float DRIFT_TAU_MS = 8000f;
        public static final int MAX_DEPTH_STEP = 8;
        float stepHpa;
        boolean invert;
        // 3.241 motion-debug sliders (live).
        float enterPercent = ENTER_DEPTH_PERCENT;
        float sensitivityPct = 100f;
        long sustainMs = SUSTAIN_MS;
        long backSustainMs = BACK_SUSTAIN_MS;
        long cooldownMs = COOLDOWN_MS;
        float deadzonePct = 2f;
        float driftBandPct = 8f;
        float hysteresisPct =
                CANDIDATE_HYSTERESIS * 100f;
        float smoothingPct = 100f;

        /** Pull live slider values in. */
        public void applyMotionDebug() {
            enterPercent = MotionDebug.get(
                    "enterPercent");
            sensitivityPct = MotionDebug.get(
                    "sensitivityPct");
            sustainMs = MotionDebug.get(
                    "sustainMs");
            // 3.348 pause audit (Tim: pause before
            // entering/exiting): saved defaults
            // stacked smoothing tau + decision EMA
            // + 283ms sustain + 1142ms cooldown.
            // Cap enter sustain/cooldown so a
            // threshold crossing acts immediately
            // and smoothly; back keeps Tim's full
            // 2s lower-point hold, baseline keeps
            // entry+1.5s, hysteresis/deadzone keep
            // it from jumping.
            sustainMs = Math.min(sustainMs, 120L);
            // 3.284: fixed 2000ms pressure-back
            // hold (Tim); saved back-sustain
            // slider value no longer wins.
            backSustainMs = BACK_SUSTAIN_MS;
            cooldownMs = Math.min(MotionDebug.get(
                    "cooldownMs"), 250L);
            deadzonePct = MotionDebug.get(
                    "deadzonePct");
            driftBandPct = MotionDebug.get(
                    "driftBandPct");
            hysteresisPct = MotionDebug.get(
                    "hysteresisPct");
            smoothingPct = MotionDebug.get(
                    "smoothingPct");
            applyThresholds();
        }
        // Baseline percent (3.204): fraction where
        // the phone sits on entry + asymmetric
        // enter/back thresholds from headroom.
        float baselineFraction = 0.5f;
        float enterAt = ENTER_AT;
        float backAt = ENTER_AT;
        // Calibrated range in depth steps (3.209):
        // when set (main ring), enter/back are
        // +/-10% of it from the baseline. Zero =
        // unset, legacy headroom thresholds
        // (messages ring bands decide there).
        float rangeSteps = 0f;
        // Percent per depth step (3.204, Tim):
        // 100 steps / 5 rings = 20% per ring level,
        // so one depth step moves one ring level.
        float percentPerStep = PERCENT_PER_RING;
        // Pressure bands (3.305, Tim): main-ring
        // stepper only. One depth step IS the
        // required in/out change (band x
        // 100/sensitivity), so enter/back fire at
        // depth +/-1.0 from the baseline anchor.
        // Messages stepper never sets this and
        // keeps its legacy bands untouched.
        boolean bandModel305;
        // 3.362 exact live-scale endpoints
        // (ground 0% / head 100%); NaN =
        // uncalibrated anchor-relative fallback
        // (25% of default range per level).
        float liveGround362 = Float.NaN;
        float liveHead362 = Float.NaN;
        // 3.364 direct anchor: pressure at ring
        // open = 0% (main). Never re-anchored on
        // menu change; lowering back to it
        // traverses every level to main.
        float anchor364 = Float.NaN;
        float directPct364 = Float.NaN;
        // 3.365: latest raw sample; direct
        // decision reads it, not the smoothed
        // value, so crossing 25 moves now.
        float lastRawHpa365 = Float.NaN;
        float decisionHpa365 = Float.NaN;
        // 3.366: last-3 raw ring for the median
        // decision value + ring-open anchor
        // capture (median of first 3 samples,
        // unless a pull past one step starts
        // during capture -- then anchor is the
        // first sample and the pull counts).
        final float[] recent366 = new float[3];
        int recentCount366;
        final float[] anchorCap366 = new float[5];
        // 3.371 rolling 1s pressure window:
        // constantly polled samples; the
        // anchor is the reading ~1s ago and
        // remeasures as the window rolls.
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
                            > PRESSURE_WINDOW_MS_371) {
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
        float winAnchor371() {
            return winCount371 == 0
                    ? Float.NaN
                    : winH371[winHead371];
        }
        int anchorCapCount366;
        boolean anchorPending366;
        String anchorRoad369 = "";
        float delta366 = Float.NaN;
        float bandRangeHpa305;
        int bandSensitivityPct305 =
                PRESSURE_SENS_DEFAULT_305;
        float bandQuantum305;
        float bandSigma305;
        float requiredDelta305;
        /** Virtual menu position % (stack truth):
         *  main 0, +20 per submenu entered, -20
         *  per exit, clamped 0..100. Synced from
         *  the level on every baseline reset. */
        int positionPct305;
        float baseline = Float.NaN;
        float smoothed = Float.NaN;
        long firstMs = -1;
        long lastMs = -1;
        int currentStep = 0;
        int candidateDir = 0;
        long candidateSince = -1;
        long candidateLastPastMs = -1;
        long lastActionMs = -100000L;
        /** Last fired direction (+1 enter / -1
         * back); survives resetZero like
         * lastActionMs so the reversal guard
         * spans the menu change (3.222). */
        int lastDir = 0;
        boolean armed = true;
        float fusedOffset;
        long lastFusedMs = -1;
        // Decision-depth EMA (3.211): decisionDepth
        // picks the faster same-sign signal, which
        // is also the noisier one; smoothing the
        // decision itself (tau 150ms) stops single
        // samples crossing +/-10% and bouncing
        // the menu in/out, while a real pull held
        // past threshold still enters.
        float decisionSmooth = Float.NaN;
        final ZeroCapture zero =
                new ZeroCapture(CALIBRATE_MS);
        // 3.225 (Tim): baseline reset delayed
        // after entering a submenu, giving time
        // to lower the phone before the new
        // baseline is captured where it settles.
        long zeroDelayUntilMs = -1;
        // 3.279 prompt baseline: due time
        // (entry + baselineDelayMs), capture
        // window ends at due, hard deadline
        // due+350ms force-finishes. Delay-early
        // candidate = average of the first
        // 250ms after menu entry, used as the
        // pre-pull baseline if Tim pulls closer
        // before the capture window opens.
        long zeroDueMs = -1;
        double delayEarlySum;
        int delayEarlyCount;
        long delayEarlyStartMs = -1;
        int delayPullStreak;
        // 3.282: pre-pull candidate held until
        // the 1.5s baseline lands (see feedPressure).
        float pendingPullBaseline = Float.NaN;

        public DepthStepper(float stepHpa,
                            boolean invert) {
            reset(stepHpa, invert);
        }

        public void reset(float stepHpa,
                          boolean invert) {
            // 3.202: effective step at 1000 is
            // 0.001 hPa; the old >0.001 guard
            // silently replaced it with the big
            // default step, killing sensitivity.
            this.stepHpa = Float.isFinite(stepHpa)
                    && stepHpa > 0.0001f ? stepHpa
                    : hpaPerItem(DEFAULT_ARM_RANGE_HPA,
                            ITEMS_PER_ARM_DEFAULT);
            this.invert = invert;
            resetZero();
        }

        /**
         * Reset the 50% midpoint (3.193): discard the
         * old baseline and re-capture it where the
         * phone is now. Called on ring open and on
         * EVERY menu change (submenu enter/back,
         * conversation enter/leave), so the next
         * forward/back step is always one short move
         * from the current position. Rearms the
         * stepper once the new midpoint is captured.
         */
        /** Default reset: 50% baseline (messages
         * ring and other non-level callers keep the
         * balanced midpoint; ring levels use
         * resetZeroForLevel). */
        public void resetZero() {
            resetZeroForFraction(0.5f);
        }

        public void resetZeroForFraction(float f) {
            baselineFraction = Float.isFinite(f)
                    ? Math.max(0f, Math.min(1f, f))
                    : 0.5f;
            positionPct305 = Math.round(
                    baselineFraction * 100f);
            applyThresholds();
            baseline = smoothed = Float.NaN;
            firstMs = -1;
            lastMs = -1;
            currentStep = 0;
            candidateDir = 0;
            candidateSince = -1;
            candidateLastPastMs = -1;
            // 3.211: do NOT wipe lastActionMs here.
            // Every menu change re-captures the
            // baseline via resetZero; wiping the
            // cooldown there let the still-pulled
            // phone immediately enter/back again
            // (jumpy in/out, double steps).
            armed = true;
            fusedOffset = 0f;
            lastEffectiveDepth = 0f;
            lastFusedMs = -1;
            decisionSmooth = Float.NaN;
            zeroDelayUntilMs = -1;
            zeroDueMs = -1;
            delayEarlySum = 0;
            delayEarlyCount = 0;
            delayEarlyStartMs = -1;
            delayPullStreak = 0;
            pendingPullBaseline = Float.NaN;
            zero.reset(CALIBRATE_MS);
        }

        /** Reset baseline at a ring level (3.204):
         * main 0%, submenu 1 = 20%, 2 = 40%,
         * 3 = 60%, 4 = 80%, 5 = 100% (20% per
         * ring). Re-captures where the phone is
         * now and sets enter/back distances from
         * the headroom that percent leaves. */
        public void resetZeroForLevel(int level) {
            baselineFraction =
                    baselineFractionForLevel(level);
            // Virtual position is stack truth:
            // level x 20%, clamped at 100 (3.305).
            positionPct305 =
                    positionForLevel305(level);
            applyThresholds();
            baseline = smoothed = Float.NaN;
            firstMs = -1;
            lastMs = -1;
            currentStep = 0;
            candidateDir = 0;
            candidateSince = -1;
            candidateLastPastMs = -1;
            // 3.211: do NOT wipe lastActionMs here.
            // Every menu change re-captures the
            // baseline via resetZero; wiping the
            // cooldown there let the still-pulled
            // phone immediately enter/back again
            // (jumpy in/out, double steps).
            armed = true;
            fusedOffset = 0f;
            lastEffectiveDepth = 0f;
            lastFusedMs = -1;
            decisionSmooth = Float.NaN;
            zeroDelayUntilMs = -1;
            zeroDueMs = -1;
            delayEarlySum = 0;
            delayEarlyCount = 0;
            delayEarlyStartMs = -1;
            delayPullStreak = 0;
            pendingPullBaseline = Float.NaN;
            zero.reset(CALIBRATE_MS);
            if (bandModel305) {
                // Ring open (3.366): anchor is
                // the median of the first 3
                // samples after open.
                anchor364 = Float.NaN;
                directPct364 = Float.NaN;
                delta366 = Float.NaN;
                recentCount366 = 0;
                anchorCapCount366 = 0;
                anchorPending366 = true;
                anchorRoad369 = "ring-open";
            }
        }

        /** Menu change (3.366, Tim): sync level
         *  and take a NEW pressure measurement
         *  for this submenu; +0.02 from it
         *  enters next, -0.02 exits reverse. */
        public void syncLevel364(int level) {
            syncLevel364(level, "menu-change");
        }
        public void syncLevel364(int level,
                String road369) {
            anchorRoad369 = road369;
            positionPct305 =
                    positionForLevel305(level);
            baselineFraction =
                    baselineFractionForLevel(level);
            candidateDir = 0;
            candidateSince = -1;
            candidateLastPastMs = -1;
            armed = true;
            if (bandModel305) {
                anchorPending366 = true;
                anchorCapCount366 = 0;
                delta366 = Float.NaN;
                winClear371();
            }
        }
        public float directPct364() {
            return directPct364;
        }
        public int directTarget364() {
            return targetLevel364(directPct364);
        }
        public float anchor366() { return anchor364; }
        public float current366() {
            return decisionHpa365;
        }
        public float deltaHpa366() { return delta366; }
        public int level366() {
            return positionPct305
                    / (int) PERCENT_PER_RING;
        }
        public int target366() {
            return targetLevel366(delta366,
                    level366());
        }

        /** Reset baseline for a level, but wait
         * delayMs before capturing it (3.225). */
        public void resetZeroForLevelDelayed(
                int level, long delayMs,
                long nowMs) {
            resetZeroForLevel(level);
            zeroDelayUntilMs = nowMs
                    + Math.max(0L, delayMs);
            zeroDueMs = zeroDelayUntilMs;
        }

        /** Delayed reset, fraction form (3.236):
         * messages ring midpoint, captured only
         * after the 2s settle delay. */
        public void resetZeroForFractionDelayed(
                float f, long delayMs, long nowMs) {
            resetZeroForFraction(f);
            zeroDelayUntilMs = nowMs
                    + Math.max(0L, delayMs);
            zeroDueMs = zeroDelayUntilMs;
        }

        public long zeroDelayUntilMs() {
            return zeroDelayUntilMs;
        }

        public boolean calibrated(long nowMs) {
            return zero.done()
                    && !Float.isNaN(baseline);
        }

        public boolean zeroing() { return !zero.done(); }
        public float zeroValue() { return zero.value(); }
        public int zeroSamples() { return zero.samples(); }
        public boolean armed() { return armed; }
        public float baselineFraction() {
            return baselineFraction;
        }
        public float enterAt() { return enterAt; }
        public float backAt() { return backAt; }
        public float rangeSteps() { return rangeSteps; }

        /** Deadzone scaled to threshold (3.233):
         * fixed 0.15 steps was physical noise at
         * the old step but nothing at 7500 scale;
         * 2% of enter depth keeps rest still. */
        public float deadzoneSteps() {
            // Band model: no deadzone subtraction
            // in depthFloat, so the literal
            // required change is what fires (any
            // deadzone would demand >1x required;
            // preview scale has its own 4% rest
            // deadzone, candidate needs full 1.0).
            if (bandModel305) return 0f;
            return Math.max(DEADZONE_STEPS,
                    deadzonePct / 100f
                            * Math.min(enterAt,
                                    backAt));
        }

        /** Drift band scaled to threshold (3.233):
         * slow baro drift inside 8% of enter depth
         * is absorbed, never accumulates into a
         * menu jump; a real pull crosses it fast. */
        public float driftBandSteps() {
            // Band model: absorb drift only inside
            // 5% of requiredDelta (tau 8s), so a
            // deliberate move is never eaten.
            if (bandModel305) return 0.05f;
            return Math.max(DRIFT_BAND_STEPS,
                    driftBandPct / 100f
                            * Math.min(enterAt,
                                    backAt));
        }

        /** Rearm band scaled to threshold (3.233):
         * return within 20% of enter depth of the
         * centre before another action can fire. */
        public float rearmSteps() {
            if (bandModel305) return 0.20f;
            return Math.max(0.15f,
                    0.20f * Math.min(enterAt, backAt));
        }

        /**
         * Set the calibrated range in depth steps
         * (3.209, Tim): enter at +10% of it from
         * the baseline, back at -10%, symmetric.
         * Percent-per-step follows the range so
         * percent() moves in true calibrated
         * percent. Survives baseline resets.
         */
        public void setRangeSteps(float v) {
            if (Float.isFinite(v) && v > 0f) {
                rangeSteps = v;
                percentPerStep = 100f / v;
                applyThresholds();
            }
        }

        /**
         * Pressure-band model (3.305, Tim): range
         * split by 5, one step = requiredDelta =
         * 20% of range x 100/sensitivity (clamped
         * 2..40% of range, noise-floored). Enter
         * at depth +1 (pressure dropped by
         * requiredDelta from the anchor), back at
         * -1 (risen by requiredDelta, held 2s).
         */
        public void setBandModel305(
                float rangeHpa, int sensitivityPct,
                float quantumHpa, float sigmaHpa) {
            bandModel305 = true;
            bandRangeHpa305 = Float.isFinite(rangeHpa)
                    && rangeHpa > 0f ? rangeHpa
                    : DEFAULT_ARM_RANGE_HPA;
            bandSensitivityPct305 =
                    clampPressureSensitivity305(
                            sensitivityPct);
            bandQuantum305 = quantumHpa;
            bandSigma305 = sigmaHpa;
            rangeSteps = RING_LEVELS;
            percentPerStep = PERCENT_PER_RING;
            applyThresholds();
        }

        public boolean bandModel305() {
            return bandModel305;
        }

        /** Exact live-scale mode (3.362). */
        public boolean liveScale362() {
            return bandModel305
                    && validCalibration305(
                            liveGround362,
                            liveHead362);
        }

        /** Live position % (calibration live
         *  test scale), NaN uncalibrated. */
        public float livePercent362() {
            return liveScale362()
                    ? RingZoom.livePercent362(
                            smoothed, liveGround362,
                            liveHead362)
                    : Float.NaN;
        }

        public float requiredDelta305() {
            return requiredDelta305;
        }

        public int positionPct305() {
            return positionPct305;
        }

        private void applyThresholds() {
            if (bandModel305) {
                // Live publish (calibration save /
                // sensitivity slider) wins without
                // an app restart.
                if (Float.isFinite(liveBandRange305)
                        && liveBandRange305 > 0f) {
                    bandRangeHpa305 =
                            liveBandRange305;
                }
                if (liveBandSens305 > 0) {
                    bandSensitivityPct305 =
                            liveBandSens305;
                    bandQuantum305 =
                            liveBandQuantum305;
                    bandSigma305 = liveBandSigma305;
                }
                // 3.366: one level is a fixed
                // 0.02 hPa change from the
                // ring-open anchor, whatever
                // calibration/sensitivity say.
                requiredDelta305 = liveStep367;
                stepHpa = liveStep367;
                liveGround362 = RingZoom
                        .liveGround362;
                liveHead362 = RingZoom.liveHead362;
                enterAt = 1f;
                // 3.362 exit below current level:
                // depth=(live-level%)/25, so any
                // live % under the level threshold
                // is depth < 0 (held 2s back
                // sustain + grace reject noise).
                // Uncalibrated fallback keeps the
                // symmetric anchor-relative -1.
                // Dynamic relative scale: exit
                // below current level threshold.
                backAt = 0.0004f;
                return;
            }
            float sens = sensitivityPct > 0f
                    ? sensitivityPct / 100f : 1f;
            if (rangeSteps > 0f) {
                // 3.241: enter depth % and
                // sensitivity sliders scale the
                // physical travel (defaults
                // 10% / 100% = 3.209 model).
                enterAt = backAt = rangeSteps
                        * enterPercent / 100f
                        / sens;
            } else {
                enterAt = enterStepsForBaseline(
                        baselineFraction) / sens;
                backAt = backStepsForBaseline(
                        baselineFraction) / sens;
            }
        }

        /** Relative depth percent from baseline:
         * +10 = enter, -10 = back (3.209). */
        public float depthPercent() {
            return rangeSteps > 0f
                    ? depthPercentForSteps(
                            effectiveDepth(),
                            rangeSteps)
                    : effectiveDepth()
                            * percentPerStep;
        }
        public float enterPercent() {
            if (bandModel305) {
                // Physical % of calibrated range
                // the in/out move needs.
                return requiredPercent305(
                        bandRangeHpa305,
                        bandSensitivityPct305,
                        bandQuantum305,
                        bandSigma305);
            }
            return rangeSteps > 0f
                    ? enterPercent
                            / (sensitivityPct
                                    / 100f)
                    : enterAt * percentPerStep;
        }
        public float backPercent() {
            return -enterPercent();
        }
        /** Current position as a percent fraction:
         * baseline on entry, +40% per step pulled
         * closer, -40% per step pushed away (so
         * the 50% level enters at 80%, backs at
         * 20%, matching the messages bands). */
        public void setPercentPerStep(float v) {
            if (Float.isFinite(v) && v > 0f) {
                percentPerStep = Math.min(100f, v);
            }
        }
        public float percentPerStep() {
            return percentPerStep;
        }
        /** Working percent 0..100: baseline percent
         * on entry, moving in percent steps of the
         * calibrated ground(0%)->head(100%) range
         * as the phone raises/lowers. */
        public float percent() {
            float d = Float.isNaN(baseline)
                    ? 0f : effectiveDepth();
            if (bandModel305) {
                // 3.362 dynamic relative scale:
                // baseline capture re-anchors the
                // scale (ring open = 0%, submenu
                // capture = its level %), range
                // amount persisted from
                // calibration; weather/altitude
                // drift in absolute hPa never
                // moves the thresholds.
                return Math.max(0f, Math.min(100f,
                        positionPct305
                                + d
                                * PERCENT_PER_RING));
            }
            return Math.max(0f, Math.min(100f,
                    baselineFraction * 100f
                            + d * percentPerStep));
        }
        public float fraction() {
            return percent() / 100f;
        }

        /**
         * Depth in steps from the 50% midpoint
         * (float, + = pulled closer/forward,
         * - = pushed away/back), deadzoned at rest
         * so sensor noise cannot move the ring.
         */
        public float depthFloat() {
            // 3.362 dynamic relative scale:
            // baseline anchor captured at ring
            // open / menu change maps to the
            // level % (main 0, submenu 25/50/
            // 75/100); one step = persisted
            // calibrated range / 4. Enter
            // depth>=1 = relative >= next
            // threshold; exit depth<0 =
            // relative below current.
            if (bandModel305 && anchorPending366) {
                return 0f;
            }
            if (bandModel305
                    && Float.isFinite(anchor364)
                    && Float.isFinite(smoothed)) {
                // Depth relative to current level
                // so percent() = direct live %.
                float d = delta366(anchor364,
                        Float.isFinite(decisionHpa365)
                                ? decisionHpa365
                                : smoothed, invert);
                // Depth steps from THIS level's
                // anchor: +1 = enter, -1 = exit.
                return d / liveStep367;
            }
            if (Float.isNaN(baseline)
                    || Float.isNaN(smoothed)) return 0f;
            float d = smoothed - baseline;
            float steps = (invert ? d : -d) / stepHpa;
            float dz = deadzoneSteps();
            if (Math.abs(steps) < dz) {
                return 0f;
            }
            return steps - Math.signum(steps) * dz;
        }

        public int currentStep() { return currentStep; }

        /** +1 forward/enter, -1 back, 0 none. */
        public int onSample(float hpa, long nowMs) {
            int fed = feedPressure(hpa, nowMs);
            if (fed != 0 || zeroing()) return 0;
            return actionForDepth(depthFloat(), nowMs);
        }

        /**
         * Feed a pressure sample for baseline zero
         * capture + smoothing ONLY, no enter/back
         * decision (3.210). Main ring decides once
         * per sample on decisionDepth(); running the
         * pressure decision and then the fused
         * decision through the same candidate state
         * cleared the sustain every sample. Returns
         * 1 when this sample completed zero capture.
         */
        public int feedPressure(float hpa,
                                long nowMs) {
            if (!Float.isFinite(hpa) || hpa < 300f
                    || hpa > 1200f) {
                return 0;
            }
            applyMotionDebug();
            lastRawHpa365 = hpa;
            // 3.366 decision value: median of
            // the last 3 raw samples. Raw alone
            // flapped (quantum ~0.01 = old step);
            // median kills single-sample spikes
            // with at most one sample of lag.
            if (recentCount366 < 3) {
                recent366[recentCount366++] = hpa;
            } else {
                recent366[0] = recent366[1];
                recent366[1] = recent366[2];
                recent366[2] = hpa;
            }
            decisionHpa365 = median366(
                    recent366[0], recent366[1],
                    recent366[2], recentCount366);
            winPush371(nowMs, decisionHpa365);
            if (firstMs < 0) firstMs = nowMs;
            long dt = lastMs < 0 ? 16L
                    : Math.max(1L, Math.min(250L,
                            nowMs - lastMs));
            lastMs = nowMs;
            if (Float.isNaN(smoothed)) smoothed = hpa;
            else {
                float tau = smoothingTauForStep(
                        stepHpa) * smoothingPct
                        / 100f;
                // Band model (3.305): requiredDelta
                // is a real physical move; cap the
                // low-pass at 180ms so the saved
                // 386% smoothing cannot lag the
                // threshold crossing by ~0.5s.
                if (bandModel305) {
                    // 3.362 sensitivity scales
                    // smoothing only, never the
                    // 25-point thresholds.
                    tau = Math.min(tau,
                            sensitivityTau362(
                                    bandSensitivityPct305));
                }
                smoothed += (hpa - smoothed)
                        * smoothFactor(dt, tau);
                // Snap when close (3.305): a
                // phone held at exactly the
                // required change must reach
                // depth +/-1.0; the low-pass
                // alone approaches it
                // asymptotically and the literal
                // threshold would never quite
                // fire. 2% of one step is below
                // the noise floor.
                if (Math.abs(hpa - smoothed)
                        <= 0.02f * stepHpa) {
                    smoothed = hpa;
                }
            }
            if (bandModel305 && anchorPending366) {
                // 3.366 anchor: new measurement
                // at ring open and entering each
                // submenu -- median of 5 samples
                // so one noisy reading cannot
                // offset the 0.02 step. Moving a
                // full step either way during
                // capture anchors on the first
                // sample, so the move counts.
                if (anchorCapCount366 < 5) {
                    anchorCap366[anchorCapCount366++]
                            = hpa;
                }
                boolean moved = anchorCapCount366 > 1
                        && Math.abs(delta366(
                                anchorCap366[0], hpa,
                                invert)) >= liveStep367;
                if (anchorCapCount366 < 5
                        && !moved) {
                    return 0;
                }
                anchor364 = moved ? anchorCap366[0]
                        : median5_366(anchorCap366,
                                anchorCapCount366);
                anchorPending366 = false;
                winClear371();
                winPush371(nowMs, anchor364);
                baseline = anchor364;
                smoothed = hpa;
                delta366 = delta366(anchor364,
                        decisionHpa365, invert);
                directPct364 = positionPct305
                        + delta366 / liveStep367
                                * PERCENT_PER_RING;
                boolean wasZeroing = !zero.done();
                if (wasZeroing) {
                    zero.finishWith(anchor364,
                            false);
                }
                armed = true;
                return wasZeroing ? 1 : 0;
            }
            if (!zero.done()
                    && zeroDelayUntilMs <= nowMs
                    && !bandModel305) {
                anchor364 = hpa;
                baseline = hpa;
                smoothed = hpa;
                directPct364 = 0f;
                zero.finishWith(hpa, false);
                armed = true;
                return 1;
            }
            if (!zero.done()) {
                // 3.279 prompt baseline (Tim: not
                // entering / baseline not soon
                // enough). Due = entry + delay
                // (892ms default); capture window
                // is the 350ms ENDING at due, so a
                // settled baseline lands at due,
                // not due+window+gates+stable
                // restarts. Gates (3.261 motion +
                // 3.265 selection, both relaxed)
                // may hold feeding only until the
                // hard deadline due+350ms, which
                // gate flicker cannot reset (the
                // old 8s cap restarted on every
                // ready-flicker). At the deadline
                // capture force-finishes.
                if (zeroDueMs < 0) {
                    zeroDueMs = nowMs
                            + CALIBRATE_MS;
                }
                long captureStartMs = zeroDueMs
                        - CALIBRATE_MS;
                long deadlineMs = zeroDueMs
                        + BASELINE_HARD_DEADLINE_AFTER_DUE_MS;
                float enterTravelHpa =
                        enterAt * stepHpa;
                if (nowMs < captureStartMs) {
                    // Delay-early pre-pull
                    // candidate: first 250ms
                    // after menu entry.
                    if (delayEarlyStartMs < 0) {
                        delayEarlyStartMs = nowMs;
                    }
                    if (nowMs - delayEarlyStartMs
                            <= 250L) {
                        delayEarlySum += hpa;
                        delayEarlyCount++;
                    }
                    return 0;
                }
                // Pulled closer before the window
                // opened and held it: baseline is
                // the pre-pull height and the
                // stepper arms, so the held pull
                // enters (sustain/cooldown still
                // gate it) instead of the baseline
                // capturing at the pulled height
                // and swallowing the pull. Needs a
                // fall of 2x enter travel (~1in at
                // Tim's defaults) on 2 samples, so
                // noise / a small raise to view
                // does not trigger it. Band model
                // (3.305): enter travel IS the
                // required change, so a held fall
                // of 90% of requiredDelta (the
                // enter hysteresis band; exactly
                // 1x must count, float equality
                // included) is the deliberate
                // pull -- the baseline stays
                // pre-pull and full depth is
                // still required to enter.
                // Settling after
                // a submenu enter lowers the phone
                // (pressure rises) and never
                // triggers this.
                if (delayEarlyCount >= 2
                        && enterTravelHpa > 0f
                        && hpa < (float) (delayEarlySum
                                / delayEarlyCount)
                                - (bandModel305
                                        ? 0.90f : 2f)
                                * enterTravelHpa) {
                    if (++delayPullStreak >= 2) {
                        float prePull = (float)
                                (delayEarlySum
                                        / delayEarlyCount);
                        if (nowMs < zeroDueMs) {
                            // 3.282 (Tim: baseline
                            // after 1.5s): do not
                            // capture early and do
                            // not capture at the
                            // pulled height. Hold
                            // the pre-pull candidate;
                            // the held pull enters
                            // once baseline lands
                            // at entry+1500ms.
                            pendingPullBaseline =
                                    prePull;
                            return 0;
                        }
                        if (zero.finishWith(prePull,
                                true)) {
                            baseline = zero.value();
                            smoothed = baseline;
                            armed = true;
                            pendingPullBaseline =
                                    Float.NaN;
                            return 1;
                        }
                    }
                    return 0;
                }
                delayPullStreak = 0;
                // Pull released before 1.5s: drop the
                // candidate, normal capture at due.
                // Settling/lowering (pressure rise)
                // also lands here and never triggers
                // back/app-close.
                pendingPullBaseline = Float.NaN;
                if (!baselineCaptureReady265(nowMs)
                        && nowMs < deadlineMs) {
                    zero.reset(CALIBRATE_MS);
                    return 0;
                }
                // Pull during the window: finish
                // with the pre-pull early segment
                // (ZeroCapture pull-detect), deferred
                // to the 1.5s due time (3.282).
                zero.notBeforeMs = zeroDueMs;
                zero.pullDetectHpa =
                        enterTravelHpa;
                // Stable window (3.241) only
                // before due, with a hand-real
                // floor: 25% of enter travel was
                // ~0.0004hPa (~3mm) at Tim's
                // defaults and restarted forever;
                // floor 0.003hPa (~2.5cm) still
                // catches a settling lower.
                // Kept until the deadline: a
                // window still settling at due
                // restarts and captures the
                // settled segment by the deadline
                // instead of averaging the entry
                // position in.
                zero.stableRangeHpa =
                        MotionDebug.flag(
                                "stableBaseline")
                                ? Math.max(0.003f,
                                        0.25f * enterAt
                                                * stepHpa)
                                : 0f;
                boolean captured =
                        zero.feed(hpa, nowMs);
                if (!captured
                        && nowMs >= deadlineMs) {
                    captured = zero.forceFinish();
                }
                if (captured) {
                    baseline = zero.value();
                    smoothed = baseline;
                    // Rearm-first normally: depth
                    // seen near centre once after
                    // capture before enter/back
                    // fires. A pull-capture arms
                    // at once -- the held pull is
                    // the deliberate enter, and
                    // rearm-first would strand it
                    // past the rearm band forever.
                    // 3.362 live scale: thresholds
                    // are absolute, so arm at once
                    // when the baseline lands -- a
                    // held position past the next
                    // threshold enters, below the
                    // current exits (sustain +
                    // cooldown still gate both).
                    armed = zero.pulledCapture()
                            || bandModel305;
                    return 1;
                }
                return 0;
            }
            // Drift anchor: absorb slow drift inside
            // the band into the baseline (3.199).
            if (!bandModel305
                    && Math.abs(smoothed - baseline)
                    < driftBandSteps() * stepHpa) {
                baseline += (smoothed - baseline)
                        * smoothFactor(dt, DRIFT_TAU_MS);
            }
            return 0;
        }

        /**
         * Fused-motion depth action: same hysteresis/
         * sustain/cooldown/one-per-crossing state,
         * driven by the fused pressure+tilt+proximity
         * estimate in steps from the midpoint. Only
         * after the midpoint is captured (or caller
         * gates on zeroing()).
         */
        public int onFusedSample(float fusedSteps,
                                 long nowMs) {
            if (bandModel305) {
                // 3.364 direct: decision is the
                // live pressure % vs ring-open
                // anchor, instant per sample.
                // Fused/tilt never decides.
                if (zeroing() || anchorPending366
                        || !Float.isFinite(anchor364)
                        || !Float.isFinite(smoothed)) {
                    return 0;
                }
                float winAnchor371 = winAnchor371();
                delta366 = delta366(
                        Float.isFinite(winAnchor371)
                                ? winAnchor371
                                : anchor364,
                        Float.isFinite(decisionHpa365)
                                ? decisionHpa365
                                : smoothed, invert);
                directPct364 = positionPct305
                        + delta366 / liveStep367
                                * PERCENT_PER_RING;
                lastEffectiveDepth = depthFloat();
                int level = positionPct305
                        / (int) PERCENT_PER_RING;
                int dir = rollingDir371(
                        delta366, level);
                if (dir != 0) {
                    positionPct305 = dir > 0
                            ? positionAfterEnter305(
                                    positionPct305)
                            : positionAfterExit305(
                                    positionPct305);
                    currentStep += dir;
                    lastActionMs = nowMs;
                    lastDir = dir;
                    winClear371();
                    if (Float.isFinite(
                            decisionHpa365)) {
                        winPush371(nowMs,
                                decisionHpa365);
                    }
                }
                return dir;
            }
            if (!Float.isFinite(fusedSteps)
                    || zeroing()) {
                return 0;
            }
            applyMotionDebug();
            long dt = lastFusedMs < 0 ? 16L
                    : Math.max(1L, Math.min(250L,
                            nowMs - lastFusedMs));
            lastFusedMs = nowMs;
            float depth = fusedSteps - fusedOffset;
            // Drift anchor (3.199): while depth sits
            // inside the band, the anchor creeps
            // toward it (tau 8s), so slow baro/
            // fusion drift while the phone is held
            // still can never reach the exit
            // threshold. A real few-inch raise/lower
            // crosses 1 step in well under a second,
            // before the anchor can eat it.
            if (Math.abs(depth) < driftBandSteps()) {
                fusedOffset += depth
                        * smoothFactor(dt, DRIFT_TAU_MS);
                depth = fusedSteps - fusedOffset;
            }
            if (Float.isNaN(decisionSmooth)) {
                decisionSmooth = depth;
            } else {
                decisionSmooth += (depth
                        - decisionSmooth)
                        * smoothFactor(dt, 60f);
                // Snap when close: EMA alone
                // approaches an exact-threshold
                // hold (+10.0%) asymptotically and
                // would never quite enter.
                if (Math.abs(depth - decisionSmooth)
                        < 0.04f * Math.max(enterAt,
                                backAt)) {
                    decisionSmooth = depth;
                }
            }
            depth = decisionSmooth;
            lastEffectiveDepth = depth;
            return actionForDepth(depth, nowMs);
        }

        /** Drift anchor offset, steps (diagnostics). */
        public float fusedOffset() { return fusedOffset; }
        float lastEffectiveDepth;
        /** Last fused depth after drift anchor. */
        public float effectiveDepth() {
            return lastEffectiveDepth;
        }

        /**
         * Hold while touch/calibrating blocks actions
         * (3.206): re-anchor fused depth where the
         * phone is and clear any candidate, so a
         * crossing during the block is not consumed
         * (stepper disarmed, action discarded) and
         * the next real pull/push still fires.
         */
        public void holdAt(float fusedSteps) {
            if (Float.isFinite(fusedSteps)) {
                fusedOffset = fusedSteps;
                lastEffectiveDepth = 0f;
            }
            candidateDir = 0;
            candidateSince = -1;
            candidateLastPastMs = -1;
            if (!zeroing()) armed = true;
        }

        /**
         * Blocked (finger/items/calibrating) without
         * re-anchoring (3.210): clear only the
         * sustain candidate, keep baseline + depth,
         * so a pull held through the block still
         * enters once it clears instead of needing
         * another +10% from the pulled position
         * (holdAt every blocked sample did that).
         */
        public void clearCandidate() {
            candidateDir = 0;
            candidateSince = -1;
            candidateLastPastMs = -1;
        }

        private int actionForDepth(float depth,
                                   long nowMs) {
            // Rearm at the midpoint: one action per
            // crossing, never a double step from one
            // pull/push (3.193). A menu change also
            // rearms by re-capturing the midpoint at
            // the new position (resetZero).
            float rearm = rearmSteps();
            if (!armed
                    && Math.abs(depth) <= rearm) {
                armed = true;
                candidateDir = 0;
                candidateSince = -1;
                candidateLastPastMs = -1;
            }
            if (!armed) return 0;
            int dir = 0;
            if (depth >= enterAt
                    && currentStep < MAX_DEPTH_STEP) {
                dir = 1;
            } else if (depth <= -backAt
                    && currentStep > -MAX_DEPTH_STEP) {
                dir = -1;
            }
            // Reversal guard (3.222): opposite
            // action soon after the last one (the
            // accidental submenu exit: relax after
            // pull-in) must push deeper than the
            // plain threshold before it even
            // starts sustaining.
            // Band model (3.305): thresholds are
            // literal -- requiredDelta from the
            // re-anchored baseline, back held the
            // full 2s. No deeper reversal demand;
            // relaxing after entry is absorbed by
            // the entry+1.5s baseline capture.
            boolean reversal = !bandModel305
                    && dir != 0
                    && lastDir == -dir
                    && nowMs - lastActionMs
                            < REVERSAL_GUARD_MS;
            if (reversal) {
                float need = (dir > 0 ? enterAt
                        : backAt)
                        * REVERSAL_THRESHOLD_MULT;
                if (Math.abs(depth) < need) dir = 0;
            }
            // Candidate hysteresis (3.233): a started
            // candidate keeps sustaining inside the
            // 85% band (reversal candidates inside
            // 85% of the deeper reversal need), so
            // near-threshold hovering fires reliably
            // once, while jitter dropping far under
            // the band still clears via grace below.
            if (dir == 0 && candidateDir != 0) {
                boolean candReversal =
                        !bandModel305
                        && lastDir == -candidateDir
                        && nowMs - lastActionMs
                                < REVERSAL_GUARD_MS;
                float need = (candidateDir > 0
                        ? enterAt : backAt)
                        * (candReversal
                                ? REVERSAL_THRESHOLD_MULT
                                : 1f)
                        // 3.284: back gets NO
                        // hysteresis band -- depth
                        // must stay at/past the
                        // full lower point for the
                        // whole 2s; enter keeps it.
                        // Band model (3.305): enter
                        // hysteresis fixed 10% of
                        // requiredDelta.
                        * (candidateDir < 0 ? 1f
                                : bandModel305 ? 0.90f
                                : hysteresisPct
                                        / 100f);
                if ((candidateDir > 0
                        && depth >= need
                        && currentStep
                                < MAX_DEPTH_STEP)
                        || (candidateDir < 0
                        && depth <= -need
                        && currentStep
                                > -MAX_DEPTH_STEP)) {
                    dir = candidateDir;
                    reversal = candReversal;
                }
            }
            if (dir == 0) {
                // Candidate grace (3.210): a brief
                // dip under threshold (noise / fused
                // lag) while still most of the way
                // there must not restart the sustain
                // clock from zero every sample.
                float near = candidateDir > 0
                        ? enterAt * 0.72f
                        : candidateDir < 0
                                ? backAt * 0.72f : 0f;
                boolean keep = candidateDir > 0
                        && candidateLastPastMs >= 0
                        && nowMs - candidateLastPastMs
                                <= CANDIDATE_GRACE_MS
                        && (candidateDir > 0
                                ? depth >= near
                                : depth <= -near);
                if (!keep) {
                    candidateDir = 0;
                    candidateSince = -1;
                    candidateLastPastMs = -1;
                }
                return 0;
            }
            if (candidateDir != dir) {
                candidateDir = dir;
                candidateSince = nowMs;
                candidateLastPastMs = nowMs;
                return 0;
            }
            candidateLastPastMs = nowMs;
            long sustain = dir < 0
                    ? BACK_SUSTAIN_MS
                    : reversal
                            ? REVERSAL_SUSTAIN_MS
                            : sustainMs;
            if (nowMs - candidateSince < sustain
                    || nowMs - lastActionMs
                            < cooldownMs) {
                return 0;
            }
            candidateDir = 0;
            candidateSince = -1;
            candidateLastPastMs = -1;
            lastActionMs = nowMs;
            lastDir = dir;
            currentStep += dir;
            // Virtual position +/-20% per submenu
            // level, clamped 0..100 (3.305); the
            // menu-change baseline reset re-syncs
            // it from the actual stack level.
            positionPct305 = dir > 0
                    ? positionAfterEnter305(
                            positionPct305)
                    : positionAfterExit305(
                            positionPct305);
            armed = false;
            return dir;
        }
    }

    /** Clamp zoom amount multiplier to 25-300%. */
    public static float clampZoomAmount(float amount) {
        if (!Float.isFinite(amount)) return 1f;
        return Math.max(ZOOM_AMOUNT_MIN_PERCENT / 100f,
                Math.min(ZOOM_AMOUNT_MAX_PERCENT / 100f,
                        amount));
    }

    /**
     * Multiply animation zoom depth (deviation from
     * identity scale 1) by amount, clamped sane so a
     * 300% enter/back never flips negative or explodes.
     * Identity stays identity at any amount.
     */
    public static float zoomDepthScale(float baseScale,
                                       float amount) {
        if (!Float.isFinite(baseScale)) return 1f;
        float scale = 1f + (baseScale - 1f)
                * clampZoomAmount(amount);
        return Math.max(0.05f, Math.min(3f, scale));
    }

    /** Canvas scale at eased progress e (0..1). */
    public static float scaleAt(int dir, float e) {
        return scaleAt(dir, e, 1f);
    }

    /** Canvas scale with zoom amount (1 = default). */
    public static float scaleAt(int dir, float e,
                                float amount) {
        float from = dir == DIR_ENTER
                ? ENTER_FROM_SCALE : BACK_FROM_SCALE;
        float base = from + (1f - from) * ease(e);
        return zoomDepthScale(base, amount);
    }

    /**
     * Fraction of (pivot - centre) to shift the ring by:
     * full shift at e=0 (ring centred on the icon), zero
     * at e=1 (identity). Back direction shifts less, since
     * the parent ring is already full size.
     */
    public static float shiftAt(int dir, float e) {
        float max = dir == DIR_ENTER ? 1f : 0.55f;
        return max * (1f - ease(e));
    }

    // ---- selected-icon centring on resize (3.189, Tim) ----
    // When the ring is resized (size slider incl. 500%,
    // pressure zoom), the selected/front icon stays
    // centred on screen: the whole ring drawing is offset
    // so the front puck (angle 0: cx+Rx, cy) maps to the
    // screen centre. Blend grows with resize amount so
    // the default 100% / no-zoom layout is unchanged and
    // centring is full at large resize (250%+, pressure
    // scale 1.6). Hit rects are transformed by the same
    // matrix in afterDraw; hitCenter/insideWheel hooks
    // use the transformed hub/ellipse.

    /** Centring blend 0..1 from size percent + zoom. */
    public static float centerBlend(int percent,
                                    float zoomScale) {
        float byPercent = Math.abs(
                RingScale.clampPercent(percent) - 100)
                / 60f;
        float z = Float.isFinite(zoomScale)
                ? zoomScale : 1f;
        float byZoom = Math.abs(z - 1f) / 0.25f;
        return Math.max(0f, Math.min(1f,
                Math.max(byPercent, byZoom)));
    }

    /**
     * Offset {dx, dy} mapping the front puck to screen
     * centre at the given canvas scale, blended.
     */
    public static float[] centerOffset(float viewW,
            float viewH, float cx, float cy, float rx,
            float scale, float blend) {
        float b = Float.isFinite(blend)
                ? Math.max(0f, Math.min(1f, blend)) : 0f;
        float sc = Float.isFinite(scale) && scale > 0f
                ? scale : 1f;
        float dx = (viewW / 2f - (cx + rx * sc)) * b;
        float dy = (viewH / 2f - cy) * b;
        return new float[]{
                Float.isFinite(dx) ? dx : 0f,
                Float.isFinite(dy) ? dy : 0f};
    }

    /** Transform a ring-space point by centre+scale. */
    public static float[] centerTransformPoint(
            float x, float y, float cx, float cy,
            float scale, float dx, float dy) {
        float sc = Float.isFinite(scale) && scale > 0f
                ? scale : 1f;
        return new float[]{dx + cx + (x - cx) * sc,
                dy + cy + (y - cy) * sc};
    }

    public static boolean transitionDone(long startMs,
                                         long nowMs,
                                         long durationMs) {
        return durationMs <= 0
                || nowMs - startMs >= durationMs;
    }

    // ---- prerendered ring geometry (3.178, Tim) ----
    // Submenu ring is prerendered offscreen; its icons
    // start arranged in the small circle of the parent
    // puck they came from, then expand to the full ring.
    // Back is the reverse: outgoing ring shrinks back
    // into that puck circle, crossfading to the parent.

    /** Scale fitting ring extent into parent puck. */
    public static float puckFitScale(float puckDiameter,
                                     float ringExtent) {
        if (!Float.isFinite(puckDiameter)
                || !Float.isFinite(ringExtent)
                || puckDiameter <= 0f || ringExtent <= 0f) {
            return ENTER_FROM_SCALE;
        }
        float fit = (puckDiameter * 0.5f) / ringExtent;
        return Math.max(0.05f, Math.min(1f, fit));
    }

    /** Prerender bitmap scale at progress t (0..1). */
    public static float prerenderScaleAt(int dir, float t,
                                         float fitScale) {
        return prerenderScaleAt(dir, t, fitScale, 1f);
    }

    /** Prerender scale with zoom amount (1 = default). */
    public static float prerenderScaleAt(int dir, float t,
                                         float fitScale,
                                         float amount) {
        float fit = Float.isFinite(fitScale)
                ? Math.max(0.05f, Math.min(1f, fitScale))
                : ENTER_FROM_SCALE;
        float e = ease(t);
        float base = dir == DIR_ENTER
                ? fit + (1f - fit) * e
                : 1f + (fit - 1f) * e;
        return zoomDepthScale(base, amount);
    }

    /** Centre lerp factor: 0 at pivot, 1 at ring centre. */
    public static float prerenderCentreAt(int dir, float t) {
        float e = ease(t);
        return dir == DIR_ENTER ? e : 1f - e;
    }

    /** Bitmap alpha: full, crossfading out in last 35%. */
    public static int prerenderAlphaAt(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        if (c <= 0.65f) return 255;
        return Math.round(255f * (1f - (c - 0.65f) / 0.35f));
    }

    /** Live ring alpha: crossfades in over last 35%. */
    public static int liveAlphaAt(float t) {
        return 255 - prerenderAlphaAt(t);
    }

    /** Downscale keeping bitmap <= ~2M px, dim <=1080. */
    public static float prerenderDownscale(int w, int h) {
        if (w <= 0 || h <= 0) return 0f;
        float byDim = 1080f / Math.max(w, h);
        float byPixels = (float) Math.sqrt(
                2000000.0 / ((double) w * h));
        return Math.max(0.1f,
                Math.min(1f, Math.min(byDim, byPixels)));
    }

    // ---- 3D gyro tilt geometry (3.178, Tim) ----
    // Ring rendered as a circle in 3D: perspective
    // projection via Camera rotateY (tilt left/right)
    // + rotateX (pitch), depth foreshortening makes far
    // side smaller, near side larger. Guarded fallback
    // to flat 2D on any failure.

    public static final float MAX_TILT_DEG = 35f;

    /** Visual tilt angle from device delta + sensitivity. */
    public static float tiltAngleForDelta(float deltaDeg,
                                          double sensitivity) {
        if (!Float.isFinite(deltaDeg)) return 0f;
        double sens = Double.isFinite(sensitivity)
                ? Math.max(0.25, Math.min(20.0, sensitivity))
                : 1.0;
        float angle = (float) (deltaDeg * 0.6 * sens);
        return Math.max(-MAX_TILT_DEG,
                Math.min(MAX_TILT_DEG, angle));
    }

    /**
     * Wheel perspective (3.205, Tim): tilt LEFT/RIGHT
     * (roll) changes perspective; tilt UP/DOWN (pitch)
     * rotates the wheel and must NOT change perspective.
     * Returns {rotateYDeg, rotateXDeg}; rotateX is
     * always 0 whatever the pitch. Pure, harness-tested.
     */
    /** Stronger icon perspective shift (3.207,
     * Tim: perspective of icons shift more):
     * roll maps ~1.15x (was 0.6x via
     * tiltAngleForDelta) clamped at 50 degrees,
     * and the camera sits closer (apply3dTilt
     * z=-8, was -18) so near icons grow/shift
     * and far icons shrink much more. */
    public static final float MAX_PERSPECTIVE_DEG =
            50f;
    public static float[] perspectiveAngles(
            float rollDeltaDeg, float pitchDeltaDeg,
            double sensitivity) {
        double sens = Double.isFinite(sensitivity)
                ? Math.max(0.25, Math.min(20.0,
                        sensitivity)) : 1.0;
        float angle = Float.isFinite(rollDeltaDeg)
                ? (float) (rollDeltaDeg * 1.15 * sens)
                : 0f;
        angle = Math.max(-MAX_PERSPECTIVE_DEG,
                Math.min(MAX_PERSPECTIVE_DEG, angle));
        return new float[] {angle, 0f};
    }

    /** Hologram reflection alpha (3.207, Tim:
     * true hologram, reflection makes it more
     * dimensional): mirrored copy below the
     * ring fading with distance, layer 1..4.
     * Pure, harness-tested. */
    public static int reflectionAlpha(
            int baseAlpha, int layer) {
        int l = Math.max(1, Math.min(4, layer));
        int a = Math.max(0, Math.min(255,
                baseAlpha)) / (l + 2);
        return Math.max(4, a);
    }

    /** Brighter reflection line alpha (3.228,
     * Tim screenshot: reflection lines should
     * be brighter). Old path divided by
     * layer+2 then doubled: layer 1 ~170,
     * layer 4 ~85 at full pulse, dim behind
     * the search bar. Now core layer keeps
     * the pulsed base, outer layers step
     * down gently (88/76/64%), floor 90 so
     * no layer washes out. Pure, harness. */
    public static int reflectionLineAlpha(
            int pulsedBase, int layer) {
        int l = Math.max(1, Math.min(4, layer));
        int base = Math.max(0, Math.min(255,
                pulsedBase));
        float f = l == 1 ? 1f
                : l == 2 ? 0.88f
                : l == 3 ? 0.76f : 0.64f;
        int a = Math.max(90, Math.min(255,
                Math.round(base * f)));
        return InterferenceDebug.scaleAlpha(
                a, "reflAlpha", 255);
    }

    /** Interference line alpha (3.228, Tim:
     * interference lines make it come off
     * screen). Fringe lines brighten toward
     * the front of the ring and fade at the
     * edges, capped so the moire reads as
     * projection depth, not a strobe. Pure. */
    public static int interferenceAlpha(
            float frontness, int layer) {
        float f = Float.isFinite(frontness)
                ? Math.max(0f, Math.min(1f,
                        frontness)) : 0f;
        int l = Math.max(0, Math.min(3, layer));
        int a = Math.max(18, Math.min(190,
                Math.round(30f + f * 120f
                        - l * 18f)));
        // 3.240 debug sliders (identity at
        // 100%/100%).
        return InterferenceDebug.scaleAlpha(
                a, "moireAlpha", 255);
    }

    /** Selected-icon interference flash rate
     * (3.229, Tim: selected icon interference
     * lines flash at a slower Hz rate than
     * the display rate for a more holographic
     * effect). A submultiple of the display
     * refresh -- display/8 (7.5Hz on a 60Hz
     * panel, one beat every 8 frames) -- so
     * the flicker phase-locks to frames
     * instead of aliasing randomly frame to
     * frame, capped 7.5Hz on faster panels
     * (display/12 at 90Hz, /16 at 120Hz).
     * Always strictly slower than the display
     * rate. Small area (selected icon only),
     * thin lines, smooth sinusoid, alpha
     * amplitude capped in
     * selectedInterferenceAlpha and never to
     * zero -- a subtle holographic beat, not
     * a strobe. Pure, harness-tested. */
    public static final float
            SELECTED_INTERFERENCE_MAX_HZ = 7.5f;

    public static float
            selectedInterferenceRateHz(
                    float displayHz) {
        float hz = Float.isFinite(displayHz)
                && displayHz >= 24f
                && displayHz <= 480f
                ? displayHz : 60f;
        // 3.240: divisor slider, or any
        // absolute phase rate (Hz) when the
        // auto toggle is off.
        if (!InterferenceDebug.flag(
                "selRateAuto")) {
            return InterferenceDebug
                    .get("selPhaseHz");
        }
        return Math.min(
                SELECTED_INTERFERENCE_MAX_HZ
                        * Math.max(1f,
                                InterferenceDebug
                                        .get("selDivisor")
                                        / 8f),
                hz / Math.max(1,
                        InterferenceDebug
                                .get("selDivisor")));
    }

    /** Selected-icon interference alpha at an
     * integrated phase; per-line phase offset
     * so the fringe lines beat against each
     * other instead of blinking together.
     * Amplitude 0.22, never fully off, cap
     * 190. Pure. */
    public static int selectedInterferenceAlpha(
            int baseAlpha, double phaseRad,
            int line) {
        int base = Math.max(0, Math.min(190,
                baseAlpha));
        double phase = Double.isFinite(phaseRad)
                ? phaseRad : 0.0;
        int l = Math.max(0, Math.min(15, line));
        int a = Math.round(base * (1f + 0.22f
                * (float) Math.sin(phase
                        + l * 0.9)));
        a = Math.max(4, Math.min(190, a));
        return InterferenceDebug.scaleAlpha(
                a, "selAlpha", 255);
    }

    /** Index of the selected (front) item:
     * nearest item to the spin offset,
     * wrapped. Pure. */
    public static int selectedInterferenceIndex(
            int count, float offset) {
        if (count < 1) return -1;
        float off = Float.isFinite(offset)
                ? offset : 0f;
        int idx = Math.round(off) % count;
        return idx < 0 ? idx + count : idx;
    }

    /** Face interference flash rate
     * (3.232, Tim: lines flash 59Hz /
     * interact with refresh rate,
     * holographic). Refresh minus 1Hz --
     * 59Hz on a 60Hz panel, 89/119Hz on
     * faster panels. Sampled once per
     * frame, a refresh-1 phase aliases to
     * a slow 1Hz backward beat across the
     * face: the lines interact with the
     * refresh instead of strobing at it.
     * Low amplitude in
     * faceInterferenceAlpha (0.08, capped,
     * never off), small area (selected
     * icon face only), thin lines -- a
     * holographic beat, not a full strobe.
     * Pure, harness-tested. */
    public static float faceInterferenceRateHz(
            float displayHz) {
        float hz = Float.isFinite(displayHz)
                && displayHz >= 24f
                && displayHz <= 480f
                ? displayHz : 60f;
        // 3.240: any phase rate number
        // (e.g. 56Hz) when auto is off;
        // otherwise refresh - beat slider
        // (default refresh-1 = 59 on 60Hz).
        if (!InterferenceDebug.flag(
                "faceRateAuto")) {
            return InterferenceDebug
                    .get("facePhaseHz");
        }
        return hz - InterferenceDebug
                .get("faceBeat") / 10f;
    }

    /** Face interference fringe offset
     * (3.232, Tim: the icon itself can have
     * interference lines to make it really
     * pop, not just behind it). Diagonal
     * fringes clipped ON the selected icon
     * face drift by a fraction of their
     * spacing with the same sub-display
     * phase, so the pattern beats across
     * the face instead of sitting static.
     * Bounded to one spacing, wraps cleanly.
     * Pure, harness-tested. */
    public static float faceInterferenceOffset(
            double phaseRad, float spacing) {
        float sp = Float.isFinite(spacing)
                && spacing > 0f ? spacing : 1f;
        double phase = Double.isFinite(phaseRad)
                ? phaseRad : 0.0;
        double frac = (phase / (2.0 * Math.PI))
                % 1.0;
        if (frac < 0) frac += 1.0;
        return (float) (frac * sp);
    }

    /** Face interference alpha (3.232):
     * brighter than the behind-icon lines
     * so the face pops, still capped and
     * never off / never opaque enough to
     * hide the glyph under it. Pure. */
    public static int faceInterferenceAlpha(
            int baseAlpha, double phaseRad,
            int line) {
        // 59Hz/refresh-1 beat: low amplitude
        // 0.08 so the near-refresh flash is a
        // shimmer, never a strobe.
        int base = Math.min(140, Math.max(0,
                baseAlpha));
        double phase = Double.isFinite(phaseRad)
                ? phaseRad : 0.0;
        int l = Math.max(0, Math.min(15, line));
        int a = Math.round(base * (1f + 0.08f
                * (float) Math.sin(phase
                        + l * 0.9)));
        a = Math.max(12, Math.min(152, a));
        return InterferenceDebug.scaleAlpha(
                a, "faceAlpha", 255);
    }

    /** Pure: back-layer offset {dx,dy} px for
     * the selected icon's second layer
     * (3.242, Tim: 2 layers of the selected
     * icon, interference lines through each
     * offset from the front icon). The back
     * copy sits up-left of the front puck on
     * the same extrusion axis as the outline
     * depth traces, far enough that a crescent
     * of it (and its lines) shows past the
     * front icon, capped so it never detaches
     * from the front icon at large zoom. The
     * axis rotates a little with tilt roll so
     * the layers parallax as the phone tilts.
     * Front layer offset is zero by definition. */
    public static float[] selectedLayerOffset(
            float radius, float rollDeg,
            float density) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 40f;
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float roll = Float.isFinite(rollDeg)
                ? Math.max(-50f,
                        Math.min(50f, rollDeg))
                : 0f;
        float mag = Math.max(6f * d,
                Math.min(r * 0.34f, r * 0.22f));
        double a = Math.toRadians(-135.0
                + roll * 0.6);
        return new float[]{
                (float) (Math.cos(a) * mag),
                (float) (Math.sin(a) * mag)};
    }

    /** Pure: back-layer fringe drift (3.242).
     * The back layer's interference lines are
     * offset half a spacing from the front
     * layer's lines at every phase, so the two
     * patterns never line up and beat against
     * each other through the icon. Bounded to
     * one spacing like the front drift. */
    public static float selectedBackLineOffset(
            double phaseRad, float spacing) {
        float sp = Float.isFinite(spacing)
                && spacing > 0f ? spacing : 1f;
        float front = faceInterferenceOffset(
                phaseRad, sp);
        return (front + sp * 0.5f) % sp;
    }

    /** Pure: 3.248 (Tim) the two icon layers
     * shift with tilt -- the back layer
     * parallaxes against the front as the
     * phone rolls (left/right) and pitches
     * (up/down), on top of the base up-left
     * extrusion. Shift capped at 30% of
     * radius per axis so layers never detach. */
    public static float[] selectedLayerOffset(
            float radius, float rollDeg,
            float pitchDeg, float density) {
        float[] base = selectedLayerOffset(
                radius, rollDeg, density);
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 40f;
        float roll = Float.isFinite(rollDeg)
                ? Math.max(-50f,
                        Math.min(50f, rollDeg))
                : 0f;
        float pitch = Float.isFinite(pitchDeg)
                ? Math.max(-50f,
                        Math.min(50f, pitchDeg))
                : 0f;
        float cap = r * 0.30f;
        float dx = Math.max(-cap, Math.min(cap,
                roll * r * 0.008f));
        float dy = Math.max(-cap, Math.min(cap,
                pitch * r * 0.008f));
        return new float[]{base[0] + dx,
                base[1] + dy};
    }

    /** Pure: 3.248 double interference lines
     * on the icon face -- the second set is
     * offset half a spacing from the first
     * (and drawn on the opposite diagonal),
     * so the face carries two crossing line
     * patterns that never line up. */
    public static float doubleLineOffset(
            double phaseRad, float spacing) {
        return selectedBackLineOffset(
                phaseRad, spacing);
    }

    /** Pure: 3.250 (Tim: offset the front
     * icon a bit to add more depth). The
     * front layer -- face interference lines,
     * scanlines and inner layers -- shifts
     * down-right, opposite the back layer's
     * up-left extrusion, by ~10% of radius,
     * so total layer separation grows from
     * ~22% to ~32% of radius. Axis rotates
     * with roll like the back layer and
     * parallaxes opposite it on tilt, capped
     * so the front layer never detaches from
     * the puck glyph (hit/selection centre
     * unchanged). */
    public static float[] selectedFrontLayerOffset(
            float radius, float rollDeg,
            float pitchDeg, float density) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 40f;
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float roll = Float.isFinite(rollDeg)
                ? Math.max(-50f,
                        Math.min(50f, rollDeg))
                : 0f;
        float pitch = Float.isFinite(pitchDeg)
                ? Math.max(-50f,
                        Math.min(50f, pitchDeg))
                : 0f;
        float mag = Math.max(3f * d,
                Math.min(r * 0.14f, r * 0.10f));
        double a = Math.toRadians(45.0
                + roll * 0.6);
        float cap = r * 0.06f;
        float dx = Math.max(-cap, Math.min(cap,
                -roll * r * 0.003f));
        float dy = Math.max(-cap, Math.min(cap,
                -pitch * r * 0.003f));
        return new float[]{
                (float) (Math.cos(a) * mag) + dx,
                (float) (Math.sin(a) * mag) + dy};
    }

    /** Marker: front-offset-3.250 */
    public static String frontOffsetMarker() {
        return "front-offset-3.250";
    }

    /** Pure: 3.252 (Tim: remove last icon
     * edit, then scanlines 50% thinner,
     * double amount on the front). Pre-3.251
     * icon scanline stroke was 1px; half is
     * 0.5px. Front count doubles faceScan
     * and step halves (0.16r -> 0.08r) so the
     * doubled lines cover the same span. */
    public static float iconScanlineWidth252() {
        return 0.5f;
    }
    public static int frontScanlineCount252(
            int faceScan) {
        return Math.max(0, faceScan) * 2;
    }
    public static float frontScanlineStep252(
            float radius) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 40f;
        return r * 0.08f;
    }
    /** Marker: revert-scanlines-3.252 */
    public static String revert252Marker() {
        return "revert-scanlines-3.252";
    }

    /** Pure: 3.253 (Tim: curved scanlines,
     * only the icon's inner circle). The
     * icon scanlines no longer run straight
     * across the whole face: they are arcs
     * confined to an inner circle of the
     * icon (78% of the puck radius). Tim:
     * curves start centre, rounder outer
     * edge -- flat at the centre, bow
     * growing outward, in a horizontal
     * curved layer plus a vertical curved
     * layer. Ring scanlines and every
     * other line set stay as they were.
     * Thickness/count from 3.252 unchanged
     * (0.5px, double amount on the front). */
    public static float
            innerCircleScanlineRadius253(
                    float radius) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 40f;
        return r * 0.78f;
    }
    public static float
            curvedScanlineHalfChord253(
                    float radius, float dy) {
        float inner =
                innerCircleScanlineRadius253(
                        radius);
        float d = Float.isFinite(dy) ? dy : 0f;
        float v = inner * inner - d * d;
        return v <= 0f ? 0f
                : (float) Math.sqrt(v);
    }
    public static float curvedScanlineBow253(
            float radius, float dy,
            float maxDy) {
        // Tim: curves start centre, rounder
        // outer edge -- flat at the centre
        // line, bow grows with distance from
        // centre (t^2), signed away from the
        // centre so upper lines bow up and
        // lower lines bow down.
        float inner =
                innerCircleScanlineRadius253(
                        radius);
        float d = Float.isFinite(dy) ? dy : 0f;
        float m = Float.isFinite(maxDy)
                && maxDy > 0f ? maxDy : inner;
        float t = Math.max(-1f,
                Math.min(1f, d / m));
        return inner * 0.16f * t * Math.abs(t);
    }
    /** Marker: curved-inner-scanlines-3.253 */
    public static String curved253Marker() {
        return "curved-inner-scanlines-3.253";
    }

    /** Pure: 3.254 (Tim drawing: globe
     * latitude/longitude scanlines over and
     * behind the icon, offset to create an
     * interference pattern). Lines span the
     * full icon circle like a wireframe
     * globe: sine-spaced so they compress
     * toward the edge, endpoints on the
     * circle, flat at the centre line and
     * bowing away from centre toward the
     * outer edge (latitude arcs bow up/down,
     * longitude arcs bow left/right, as in
     * Tim's drawing). The behind set is
     * shifted half a line (shift=0.5) so it
     * interleaves with the over set instead
     * of lining up -- the offset between the
     * two sets is the interference pattern,
     * and they beat at different phases. */
    public static float globeLineU254(
            int i, int count, float shift) {
        if (count <= 0) return 0f;
        float u = (i - (count - 1) / 2f
                + shift) / (count / 2f);
        return Math.max(-1f, Math.min(1f, u));
    }
    public static float globeOffset254(
            float radius, float u) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 40f;
        float t = Float.isFinite(u)
                ? Math.max(-1f, Math.min(1f, u))
                : 0f;
        return r * (float) Math.sin(
                t * Math.PI / 2.0 * 0.94);
    }
    public static float globeHalfChord254(
            float radius, float u) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 40f;
        float off = globeOffset254(r, u);
        float v = r * r - off * off;
        return v <= 0f ? 0f
                : (float) Math.sqrt(v);
    }
    public static float globeBow254(
            float radius, float u) {
        float t = Float.isFinite(u)
                ? Math.max(-1f, Math.min(1f, u))
                : 0f;
        // Flat at centre, bow grows outward,
        // signed away from centre; scaled by
        // chord so pole lines stay inside.
        return globeHalfChord254(radius, t)
                * 0.22f * t * Math.abs(t);
    }
    /** Pure: behind-set shift flashing at
     * the face phase rate, which runs under
     * the refresh rate (refresh-1Hz, 59 on
     * 60Hz, aliasing to a ~1Hz beat): the
     * behind lines sweep from aligned with
     * the over set to half-line interleaved
     * and back, so the interference pattern
     * itself flashes under refresh. */
    public static float globeBehindShift254(
            double phaseRad) {
        double ph = Double.isFinite(phaseRad)
                ? phaseRad : 0.0;
        return 0.5f + 0.5f
                * (float) Math.sin(ph);
    }
    /** Marker: globe-scanlines-3.254 */
    public static String globe254Marker() {
        return "globe-scanlines-3.254";
    }


    /** Pure: 3.257 (Tim: remove the
     * concentric rings; scanlines in the
     * pattern of the concentric rings, with
     * scanline density and refresh rate
     * changed on each section, lines slicing
     * the icon like the sphere sketch). No
     * ring outlines are drawn any more: the
     * icon is split into 3 concentric
     * sections (inner disc / mid annulus /
     * outer annulus, boundaries at the old
     * dome-ring radii) and each section gets
     * its own globe latitude/longitude
     * slicing lines clipped to that section,
     * denser toward the centre. */
    public static float sectionInner257(int sec) {
        return sec <= 0 ? 0f
                : sec == 1 ? 0.34f : 0.67f;
    }
    public static float sectionOuter257(int sec) {
        return sec <= 0 ? 0.34f
                : sec == 1 ? 0.67f : 1.0f;
    }
    /** Pure: per-section line count from the
     * base count: inner densest, outer
     * sparsest. */
    public static int sectionCount257(
            int baseCount, int sec) {
        int base = Math.max(0, baseCount);
        if (base == 0) return 0;
        float f = sec <= 0 ? 1.4f
                : sec == 1 ? 1.0f : 0.7f;
        // 3.260 scanline debug: per-section
        // density sliders (100% = 3.257 look).
        f *= InterferenceDebug.pct(
                sec <= 0 ? "secInner"
                        : sec == 1 ? "secMid"
                        : "secOuter");
        if (f <= 0f) return 0;
        // 3.262 (Tim: rounded scanlines
        // triple the amount): x3 on top of
        // the per-section density, so saved
        // density sliders still scale it.
        return Math.max(3, Math.round(base * f))
                * ROUNDED_SCANLINE_MULTIPLIER262;
    }
    /** Pure: per-section phase rate Hz: each
     * section runs 1Hz further under the
     * face rate (refresh-1 / refresh-2 /
     * refresh-3 on auto), so sections beat
     * against refresh -- and each other --
     * at different rates. Never <= 0. */
    public static float sectionRateHz257(
            float displayHz, int sec) {
        float base = faceInterferenceRateHz(
                displayHz);
        int i = Math.max(0, Math.min(2, sec));
        return Math.max(1f, base - i
                * InterferenceDebug
                        .get("secRateStep")
                / 10f);
    }
    private static double[] offsetPhases257(
            double[] phases, double off) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = (phases != null
                    && phases.length > i
                    ? phases[i] : 0.0) + off;
        }
        return out;
    }
    /** Marker: section-scanlines-3.257 */
    public static String section257Marker() {
        return "section-scanlines-3.257";
    }

    /** Pure: 3.258 (Tim: each section moves
     * forward from its connected neighbour
     * creating a sphere). Forward steps from
     * the outer section: outer 0, mid 1,
     * inner 2 -- each section sits one step
     * in front of the neighbour outside it,
     * so the three sections form a stepped
     * sphere/dome instead of one flat disc. */
    public static int sectionForwardSteps258(
            int sec) {
        return sec <= 0 ? 2 : sec == 1 ? 1 : 0;
    }
    /** Pure: forward offset px for a section
     * at icon radius: 4.5% of radius per step
     * (inner section 9% in front of outer). */
    public static float sectionForwardOffset258(
            float radius, int sec) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 0f;
        return r * 0.045f
                * sectionForwardSteps258(sec);
    }
    /** Pure: forward scale for a section
     * (closer to the viewer = larger): inner
     * 1.07, mid 1.035, outer 1.0. */
    public static float sectionForwardScale258(
            int sec) {
        return 1f + 0.035f
                * sectionForwardSteps258(sec);
    }
    /** Marker: sphere-sections-3.258 */
    public static String sphereSectionsMarker() {
        return "sphere-sections-3.258";
    }

    /** Pure: 3.260 (Tim drawing: interference
     * scanlines over the ENTIRE ring screen,
     * curved latitude lines; then: curved,
     * flashing nearly double the refresh
     * rate). Phase rate = 2*refresh-1 Hz
     * (119Hz on a 60Hz panel, 239Hz on
     * 120Hz): nearly double refresh, aliasing
     * against the panel to a slow beat, the
     * same trick as refresh-1 face lines at
     * twice the rate. Never <= 0. */
    public static float screenScanRateHz260(
            float displayHz) {
        float hz = Float.isFinite(displayHz)
                && displayHz >= 24f
                && displayHz <= 480f
                ? displayHz : 60f;
        return Math.max(0f, Math.min(480f,
                (2f * hz - 1f)
                        * InterferenceDebug
                                .pct("scrRate")));
    }
    /** Pure: full-screen line count from
     * height: ~16dp spacing (Tim's drawing
     * is sparse curved latitudes, not the
     * dense ring scanlines), clamped so a
     * huge/small view stays cheap. */
    public static int screenScanCount260(
            float heightPx, float density) {
        float h = Float.isFinite(heightPx)
                && heightPx > 0f ? heightPx : 0f;
        float d = Float.isFinite(density)
                && density > 0f ? density : 1f;
        float spacing = Math.max(0.25f,
                InterferenceDebug
                        .pct("scrSpacing"));
        int n = Math.round(
                h / (16f * d * spacing));
        // 3.262: triple the amount (spacing
        // slider still scales it).
        return Math.max(12, Math.min(90, n))
                * ROUNDED_SCANLINE_MULTIPLIER262;
    }
    /** Pure: centre bow offset px for a line
     * at normalized height t (-1 top ..
     * 0 centre .. +1 bottom), per Tim's
     * drawing: flat at the centre line,
     * bowing UP above centre and DOWN below
     * it, bow growing toward the edges
     * (t*|t|), like latitude lines on a
     * sphere seen from the front. */
    public static float screenScanBow260(
            float t, float heightPx) {
        float tt = Float.isFinite(t)
                ? Math.max(-1f, Math.min(1f, t))
                : 0f;
        float h = Float.isFinite(heightPx)
                && heightPx > 0f ? heightPx : 0f;
        return tt * Math.abs(tt) * 0.045f * h
                * InterferenceDebug
                        .pct("scrBow");
    }
    /** Pure: per-set alpha beat. The two
     * interleaved sets flash in opposite
     * phase at the 2*refresh-1 rate, so the
     * interference pattern itself pulses;
     * alpha stays low (overlay over the
     * whole screen, labels stay readable)
     * and never reaches 0 or full. */
    public static int screenScanAlpha260(
            int baseAlpha, double phase,
            int set) {
        int base = Math.max(0,
                Math.min(120, baseAlpha));
        double p = phase
                + (set == 0 ? 0.0 : Math.PI);
        double f = 0.55 + 0.45 * Math.sin(p);
        return Math.max(0, Math.min(255,
                (int) Math.round(base * f)));
    }
    /** Marker: screen-scanlines-3.260 */
    public static String screenScanMarker() {
        return "screen-scanlines-3.260";
    }

    /** 3.262 (Tim: rounded scanlines
     * thinner and triple the amount). Every
     * rounded set -- full-screen curved
     * lines and icon globe/section lines --
     * triples its count (applied inside
     * screenScanCount260 / sectionCount257
     * so the spacing/density sliders still
     * scale it and saved values cannot
     * cancel it) and halves its stroke:
     * icon globe 0.5px -> 0.25px, screen
     * 0.8dp*lineWidth -> 0.4dp*lineWidth. */
    public static final int
            ROUNDED_SCANLINE_MULTIPLIER262 = 3;
    public static float
            roundedScanlineWidth262() {
        return iconScanlineWidth252() / 2f;
    }
    public static float screenScanlineWidth262(
            float density) {
        float d = Float.isFinite(density)
                && density > 0f ? density : 1f;
        return Math.max(0.5f, 0.4f * d
                * InterferenceDebug
                        .pct("lineWidth"));
    }
    /** Marker: rounded-scanlines-3.262 */
    public static String rounded262Marker() {
        return "rounded-scanlines-3.262";
    }

    /** 3.260: curved interference scanlines
     * over the entire ring screen. Drawn in
     * afterDraw's second (screen-space, last)
     * call, after the zoom transform is
     * restored, so lines cover ring, slider
     * and search strip alike -- the whole
     * ring menu screen, per Tim. Two cached
     * paths (cyan set + pink set offset half
     * a spacing, interleaved = interference),
     * rebuilt only when size/count changes:
     * 2 drawPath calls per frame. Each line
     * is a quadratic arc spanning past both
     * edges, bowed per screenScanBow260.
     * Sets flash in opposite phase at
     * 2*refresh-1Hz and the pink set sweeps
     * +-half spacing against the cyan, so
     * the pattern interferes as it flashes.
     * Respects the interference enabled /
     * scanlines toggles and scan alpha. */
    private static void drawScreenScanlines260(
            View view, Canvas canvas, State s) {
        // 3.324 (Tim): scanlines only on the
        // selected icon. Full-screen scanlines
        // removed; this also drops their
        // per-frame postInvalidate driver.
        if (true) return;
        try {
            if (!boolField(view, "open")) return;
            InterferenceDebug.ensureLoaded(
                    view.getContext());
            if (!InterferenceDebug.flag("enabled")
                    || !InterferenceDebug.flag(
                            "scanlines")
                    || !InterferenceDebug.flag(
                            "screenScanlines")) {
                return;
            }
            int w = view.getWidth();
            int h = view.getHeight();
            if (w <= 0 || h <= 0) return;
            float density = view.getResources()
                    .getDisplayMetrics().density;
            int count = screenScanCount260(
                    h, density);
            if (s.screenScanPaths[0] == null
                    || s.screenScanW != w
                    || s.screenScanH != h
                    || s.screenScanCount != count
                    || s.screenScanBowKey
                            != InterferenceDebug
                                    .get("scrBow")) {
                for (int set = 0; set < 2;
                        set++) {
                    android.graphics.Path path =
                            new android.graphics
                                    .Path();
                    float step = h
                            / (float) count;
                    float off = set == 0 ? 0f
                            : step * 0.5f;
                    for (int i = 0;
                            i <= count; i++) {
                        float y = i * step + off;
                        if (y > h + step) break;
                        float t = (y - h / 2f)
                                / (h / 2f);
                        float bow =
                                screenScanBow260(
                                        t, h);
                        path.moveTo(-w * 0.02f, y);
                        path.quadTo(w / 2f,
                                y + 2f * bow,
                                w * 1.02f, y);
                    }
                    s.screenScanPaths[set] = path;
                }
                s.screenScanW = w;
                s.screenScanH = h;
                s.screenScanCount = count;
                s.screenScanBowKey =
                        InterferenceDebug
                                .get("scrBow");
            }
            int base = Math.min(120, Math.round(
                    InterferenceDebug.scaleAlpha(
                            26, "scanAlpha", 120)
                            * InterferenceDebug
                                    .pct("scrAlpha")));
            if (base <= 0) return;
            Paint paint = s.holoPaint;
            paint.setStyle(Paint.Style.STROKE);
            // 3.262: rounded scanlines thinner
            // (half the 3.260 stroke).
            paint.setStrokeWidth(
                    screenScanlineWidth262(
                            density));
            float step = h / (float) count;
            for (int set = 0; set < 2; set++) {
                paint.setColor(set == 0
                        ? InterferenceDebug
                                .cyanColor()
                        : InterferenceDebug
                                .outlineColor(0));
                paint.setAlpha(screenScanAlpha260(
                        base, s.screenScanPhase,
                        set));
                int save = canvas.save();
                try {
                    if (set == 1) {
                        // Sweep the offset set
                        // against the first:
                        // aligned <-> interleaved
                        // at the flash rate.
                        canvas.translate(0f,
                                (float) Math.sin(
                                        s.screenScanPhase)
                                        * step
                                        * 0.25f
                                        * InterferenceDebug
                                                .pct("scrSweep"));
                    }
                    canvas.drawPath(
                            s.screenScanPaths[set],
                            paint);
                } finally {
                    canvas.restoreToCount(save);
                }
            }
            paint.setAlpha(255);
            // Keep flashing while ring open.
            view.postInvalidateOnAnimation();
        } catch (Throwable ignored) {
        }
    }

    /** Draw globe lat/long scanlines
     * (3.254): horizontal latitude arcs +
     * vertical longitude arcs spanning the
     * full circle at cx,cy, clipped to it.
     * shift=0 for the over-the-icon set,
     * 0.5 for the behind set (interleaved,
     * interference). Caller sets stroke
     * width; alpha beats per line. */
    private static void drawGlobeScanlines(
            Canvas canvas, Paint paint,
            float cx, float cy, float radius,
            int count, float shift,
            double phase, int baseAlpha) {
        drawGlobeScanlines(canvas, paint, cx, cy,
                radius, count, shift,
                new double[]{phase, phase, phase},
                baseAlpha);
    }

    /** 3.257: sectioned globe scanlines.
     * Each concentric section is clipped to
     * its annulus and drawn with its own
     * density (sectionCount257) and its own
     * phase (integrated at sectionRateHz257
     * in the tick), latitude + longitude
     * arcs slicing the icon like the sphere
     * sketch. No concentric ring outlines. */
    private static void drawGlobeScanlines(
            Canvas canvas, Paint paint,
            float cx, float cy, float radius,
            int count, float shift,
            double[] phases, int baseAlpha) {
        // Default forward = front-layer
        // direction (down-right, 3.250).
        drawGlobeScanlines(canvas, paint, cx, cy,
                radius, count, shift, phases,
                baseAlpha, 0.7071f, 0.7071f);
    }

    /** 3.258: fx,fy = unit forward direction
     * each section steps along (inner most). */
    private static void drawGlobeScanlines(
            Canvas canvas, Paint paint,
            float cx, float cy, float radius,
            int count, float shift,
            double[] phases, int baseAlpha,
            float fx, float fy) {
        if (count <= 0 || radius <= 4f) return;
        if (GLOBE_CLIP == null) {
            GLOBE_CLIP =
                    new android.graphics.Path();
            GLOBE_ARC =
                    new android.graphics.Path();
        }
        android.graphics.Path clip = GLOBE_CLIP;
        android.graphics.Path arc = GLOBE_ARC;
        for (int sec = 0; sec < 3; sec++) {
            double phase = phases != null
                    && phases.length > sec
                    ? phases[sec] : 0.0;
            int secCount =
                    sectionCount257(count, sec);
            int save = canvas.save();
            try {
                clip.reset();
                clip.addCircle(cx, cy,
                        radius
                                * sectionOuter257(
                                        sec),
                        android.graphics.Path
                                .Direction.CW);
                canvas.clipPath(clip);
                float inner = sectionInner257(sec);
                if (inner > 0f) {
                    clip.reset();
                    clip.addCircle(cx, cy,
                            radius * inner,
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipOutPath(clip);
                }
                // 3.258 sphere: this section
                // moves forward from its outer
                // neighbour (offset along fx,fy
                // + larger scale); clip annulus
                // stays put so sections remain
                // connected at their boundaries.
                float fwd =
                        sectionForwardOffset258(
                                radius, sec);
                float scx = cx + fx * fwd;
                float scy = cy + fy * fwd;
                float sradius = radius
                        * sectionForwardScale258(
                                sec);
                // 3.324: batch each section+axis
                // into ONE path/drawPath (was one
                // drawPath per line: hundreds per
                // selected icon at zoom density).
                // Section alpha still beats at the
                // section phase.
                for (int vert = 0; vert < 2;
                        vert++) {
                    arc.reset();
                    for (int i = 0;
                            i < secCount; i++) {
                        float u = globeLineU254(
                                i, secCount, shift);
                        float off =
                                globeOffset254(
                                        sradius, u);
                        float half =
                                globeHalfChord254(
                                        sradius, u);
                        if (half <= 1f) continue;
                        float bow =
                                globeBow254(
                                        sradius, u);
                        if (vert == 0) {
                            float ly = scy + off;
                            arc.moveTo(scx - half,
                                    ly);
                            arc.quadTo(scx,
                                    ly + bow * 2f,
                                    scx + half, ly);
                        } else {
                            float lx = scx + off;
                            arc.moveTo(lx,
                                    scy - half);
                            arc.quadTo(
                                    lx + bow * 2f,
                                    scy, lx,
                                    scy + half);
                        }
                    }
                    paint.setColor(
                            InterferenceDebug
                                    .cyanColor());
                    paint.setAlpha(
                            faceInterferenceAlpha(
                                    vert == 0
                                            ? baseAlpha
                                            : baseAlpha
                                                    * 3
                                                    / 4,
                                    phase, vert * 5));
                    canvas.drawPath(arc, paint);
                }
            } finally {
                canvas.restoreToCount(save);
            }
        }
    }

    // Lazy: static Path init would break the
    // JVM harness (android stub) on class load.
    private static android.graphics.Path GLOBE_CLIP;
    private static android.graphics.Path GLOBE_ARC;

    /** Pure: 3.255 all-ring-icons globe alpha
     *  from ring depth alpha (front bright,
     *  back 95% transparent like the icons);
     *  0 = cull (too faint to see, skip draw). */
    public static int globeIconAlpha255(
            int depthAlpha, int baseAlpha) {
        int a = depthAlpha * baseAlpha / 255;
        return a < 8 ? 0 : Math.min(255, a);
    }

    /** Pure: cull icons too small / offscreen
     *  for globe scanlines (3.255). */
    public static boolean globeIconVisible255(
            float x, float y, float radius,
            int viewW, int viewH) {
        return radius >= 6f
                && x + radius >= 0f
                && y + radius >= 0f
                && x - radius <= viewW
                && y - radius <= viewH;
    }

    /** Pure: 3.255 (Tim screenshot: icon
     *  bulging from the side, 3D sphere side
     *  view). Side factor from ring angle:
     *  0 at front/back centre, 1 at the
     *  top/bottom side positions where the
     *  icon is seen edge-on. Bulge offset is
     *  a fraction of icon radius, pushed
     *  radially outward from ring centre so
     *  the globe surface protrudes like a
     *  sphere in side profile. */
    public static float sphereSideFactor255(
            double ringAngleRad) {
        double v = Math.abs(Math.sin(
                Double.isFinite(ringAngleRad)
                        ? ringAngleRad : 0.0));
        return (float) Math.max(0.0,
                Math.min(1.0, v));
    }
    public static float sphereBulge255(
            float radius, double ringAngleRad) {
        float r = Float.isFinite(radius)
                && radius > 0f ? radius : 0f;
        return r * 0.22f
                * sphereSideFactor255(
                        ringAngleRad);
    }
    /** Marker: sphere-bulge-3.255 */
    public static String sphereBulgeMarker() {
        return "sphere-bulge-3.255";
    }

    /** Marker: globe-all-icons-3.255 */
    public static String globeAllIconsMarker() {
        return "globe-all-icons-3.255";
    }

    /** Unit-radius globe lat/long path, built
     *  once per line count and reused for every
     *  ring icon via canvas translate/scale --
     *  one drawPath per icon instead of 2*count
     *  arc paths with per-line trig (3.255). */
    private static android.graphics.Path
            globeUnitPath(State s, int count,
                    int sec) {
        int secCount = sectionCount257(count, sec);
        if (s.globeUnitPaths[sec] != null
                && s.globeUnitCounts[sec]
                        == secCount) {
            return s.globeUnitPaths[sec];
        }
        android.graphics.Path path =
                new android.graphics.Path();
        for (int vert = 0; vert < 2; vert++) {
            for (int i = 0; i < secCount; i++) {
                float u = globeLineU254(
                        i, secCount, 0f);
                float off = globeOffset254(1f, u);
                float half = globeHalfChord254(
                        1f, u);
                if (half <= 0.01f) continue;
                float bow = globeBow254(1f, u);
                if (vert == 0) {
                    path.moveTo(-half, off);
                    path.quadTo(0f,
                            off + bow * 2f,
                            half, off);
                } else {
                    path.moveTo(off, -half);
                    path.quadTo(off + bow * 2f,
                            0f, off, half);
                }
            }
        }
        s.globeUnitPaths[sec] = path;
        s.globeUnitCounts[sec] = secCount;
        return path;
    }

    /** Draw the 3 section unit paths for one
     * ring icon (3.257), each clipped to its
     * concentric section, alpha beating at
     * that section's own phase rate. Caller
     * has translated/rotated/scaled to unit
     * radius; clip circles are unit-space. */
    private static void drawSectionUnitPaths(
            Canvas canvas, Paint paint, State s,
            int lines, int alpha, double[] phases) {
        for (int sec = 0; sec < 3; sec++) {
            int save = canvas.save();
            try {
                android.graphics.Path clip =
                        s.scratchClip;
                clip.reset();
                clip.addCircle(0f, 0f,
                        sectionOuter257(sec),
                        android.graphics.Path
                                .Direction.CW);
                canvas.clipPath(clip);
                float inner = sectionInner257(sec);
                if (inner > 0f) {
                    clip.reset();
                    clip.addCircle(0f, 0f, inner,
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipOutPath(clip);
                }
                double phase = phases != null
                        && phases.length > sec
                        ? phases[sec] : 0.0;
                paint.setAlpha(Math.max(8,
                        faceInterferenceAlpha(
                                alpha, phase,
                                sec * 5)));
                // 3.258 sphere: section steps
                // forward (+x in unit space is
                // radially out / toward viewer)
                // from its outer neighbour and
                // scales up; annulus clip above
                // keeps sections connected.
                int saveF = canvas.save();
                canvas.translate(
                        sectionForwardOffset258(
                                1f, sec), 0f);
                float fsc =
                        sectionForwardScale258(sec);
                canvas.scale(fsc, fsc);
                canvas.drawPath(
                        globeUnitPath(s, lines, sec),
                        paint);
                canvas.restoreToCount(saveF);
            } finally {
                canvas.restoreToCount(save);
            }
        }
    }

    /** 3.255 (Tim: rounded scanlines not on
     *  the icons around the ring, only the
     *  selected -- add all ring icons
     *  efficiently). Globe lat/long over every
     *  ring icon face in afterDraw (over the
     *  pucks, same transform), selected icon
     *  skipped (it keeps the detailed over +
     *  behind interference sets). Efficient:
     *  one cached unit path, one drawPath per
     *  icon, depth-alpha culling (back icons
     *  are 95% transparent), offscreen/small
     *  culling, same stride as outlines on
     *  huge rings, no allocation per frame. */
    /** Pure 3.315 globe pattern alpha:
     *  subtle over icon face, follows
     *  hologram depth alpha (back icons
     *  stay 95% transparent), selected
     *  slightly stronger but readable. */
    public static int globePatternAlpha315(
            int depthAlpha, boolean selected) {
        // 3.317 Tim: wireframe grid more
        // visible on all icons.
        int base = selected ? 152 : 120;
        int a = Math.max(0,
                Math.min(255, depthAlpha))
                * base / 255;
        return a < 4 ? 0 : a;
    }

    /** Pure 3.315: main ring globe
     *  pattern always on (Tim drawing
     *  810), submenus keep debug gate. */
    public static boolean globePatternOn315(
            boolean mainRing,
            boolean debugFace,
            boolean debugEnabled) {
        // 3.317: all ring icons (main +
        // submenus incl Camera/Location).
        return true;
    }

    /** Pure 3.317 wireframe line width
     *  multiplier (more visible). */
    public static float
            globeLineWidth317() {
        return 1.7f;
    }

    /** Pure 3.317 wireframe line count
     *  by ring/icon zoom: stepped
     *  9 lines at scale<=1 / small
     *  icons to 25 at 5x / large icons,
     *  monotonic. Cached unit paths
     *  keyed by count in draw road. */
    public static int globeLines317(
            float zoomScale,
            float puckDp) {
        float z = Float.isFinite(zoomScale)
                ? Math.max(0.5f,
                        Math.min(5f,
                                zoomScale))
                : 1f;
        float dp = Float.isFinite(puckDp)
                ? Math.max(0f, puckDp) : 0f;
        int byZoom = 9 + Math.round(
                (z - 1f) * 4f);
        int bySize = dp <= 32f ? 9
                : dp <= 56f ? 13
                : dp <= 88f ? 17
                : dp <= 128f ? 21 : 25;
        return Math.max(9,
                Math.min(25, Math.max(
                        byZoom, bySize)));
    }

    /** Pure 3.318 (Tim): wireframe grid
     *  only on ring icons, never on
     *  slider/dock strip icons. Location
     *  map/street disc pattern retained. */
    public static boolean
            wireframeOnRingIcons318() {
        return true;
    }

    public static boolean
            wireframeOnSliderIcons318() {
        return false;
    }

    public static boolean
            wireframeOnLocationMap318() {
        return true;
    }

    /** Pure 3.318 (Tim: "Make sure it's
     *  in front of the icon"): globe
     *  wireframe paints after the ring
     *  icon glyph/face (and after the
     *  Location icon map disc) inside
     *  the puck transform, clipped to
     *  the icon circle, glyph readable
     *  beneath at pattern alpha. */
    public static boolean
            wireframeInFrontOfIcon318() {
        return true;
    }

    /** Marker: wireframe-ring-only-3.318 */
    public static String
            wireframe318Marker() {
        return "wireframe-ring-only-3.318";
    }

    /** Pure 3.315 interference shimmer
     *  alpha: slow 900ms sine, bounded
     *  55%..100% of base, never strobe
     *  or off. Pause roads: draw only
     *  runs ring-open/visible. */
    public static int interferenceAlpha315(
            long nowMs, int baseAlpha) {
        double ph = (nowMs % 900L) / 900.0
                * Math.PI * 2.0;
        float f = 0.86f + 0.14f
                * (float) Math.sin(ph);
        return Math.round(Math.max(0,
                Math.min(255, baseAlpha))
                * f);
    }

    /** Pure 3.324: scanlines render only on
     *  the selected ring icon. */
    public static boolean
            scanlinesSelectedOnly324() {
        return true;
    }

    /** Marker: selected-scanlines-3.324 */
    public static String
            selectedScanlines324Marker() {
        return "selected-scanlines-3.324";
    }

    /** 3.324 selected globe line count:
     *  density increases with ring zoom /
     *  puck size (globeLines317), never
     *  below the face-scan setting. */
    static int selectedGlobeLines324(
            State s, float puck, float density) {
        int lines = frontScanlineCount252(
                InterferenceDebug.get("faceScan"));
        float zoom = Math.max(s.pressureScale,
                s.displayScale);
        return Math.max(lines, globeLines317(
                zoom, density > 0f
                        ? puck / density : puck));
    }

    /** Marker: wireframe-clean-3.333 */
    public static String
            wireframeClean333Marker() {
        return "wireframe-clean-3.333";
    }

    /** Marker: wireframe-stable-3.335 */
    public static String
            wireframeStable335Marker() {
        return "wireframe-stable-3.335";
    }

    /** Marker: wireframe-interference-0.9hz-3.335 */
    public static String
            wireframeInterference335Marker() {
        return "wireframe-interference-0.9hz-3.335";
    }

    /** Pure 3.335 (Tim): interference
     *  phase at refresh rate minus 10%
     *  (0.9x display Hz). Sampled once
     *  per displayed frame this aliases
     *  to a slow 0.1x-refresh beat drift
     *  -- flashing interference lines
     *  without a harsh strobe. Phase is
     *  clock-derived, so no extra frames
     *  are requested for it (battery cap:
     *  selected icon only). */
    public static double
            interferencePhase335(long nowMs,
                    float refreshHz) {
        double hz = Float.isFinite(refreshHz)
                && refreshHz >= 30f
                && refreshHz <= 240f
                ? refreshHz : 60.0;
        return (nowMs / 1000.0) * hz * 0.9
                * Math.PI * 2.0;
    }

    /** Pure 3.335: smooth interference
     *  strength 0..1 from phase (sine,
     *  never a square strobe). */
    public static float
            interferenceStrength335(
                    double phase) {
        return (float) (0.5 + 0.5
                * Math.sin(phase));
    }

    /** 3.335 wiggle modes: extra globe
     *  x-offset (px) by mode. Stereowiggle
     *  globe +x icons still; depth globe
     *  extra +1.5x over foreground -x/2
     *  (net +x vs depth icon -x/2);
     *  both/off no extra. */
    private static float
            wiggleGlobeOffset335(View view, float radius) {
        try {
            String mode = IconPacks
                    .wiggleMode335(
                            view.getContext());
            float dp = IconPacks
                    .wiggleOffsetDp335(
                            view.getContext(),
                            SystemClock
                                    .uptimeMillis());
            float px = Ui.dp(view.getContext(),
                    dp);
            // 3.336: local parallax only,
            // capped inside the disc so the
            // globe never leaves its puck.
            float cap = Math.max(0f, radius * 0.07f);
            float local = Math.max(-cap,
                    Math.min(cap, px));
            if (IconPacks.WIGGLE_WIREFRAME
                    .equals(mode)
                    || IconPacks.WIGGLE_BOTH
                            .equals(mode)) {
                return local;
            }
            if (IconPacks.WIGGLE_DEPTH
                    .equals(mode)) {
                return Math.max(-cap,
                        Math.min(cap, px * 1.5f));
            }
        } catch (Throwable ignored) {
        }
        return 0f;
    }

    private static float displayRefreshHz335(
            View view) {
        try {
            android.view.Display d =
                    view.getDisplay();
            if (d != null) {
                float hz = d.getRefreshRate();
                if (Float.isFinite(hz)
                        && hz >= 30f
                        && hz <= 240f) {
                    return hz;
                }
            }
        } catch (Throwable ignored) {
        }
        return 60f;
    }

    /** 3.335 glitch repair: smoothed
     *  wireframe tilt. Raw tiltRollDeg
     *  snaps at the perspective deadzone
     *  and decays with gyro, which jumped
     *  the globe. EMA + per-frame step
     *  cap + deadband settle = stable
     *  parallax that still moves with
     *  tilt. Returns {roll, pitch}. */
    private static float[] wireTilt335(
            State s) {
        float targetRoll = Math.max(-35f,
                Math.min(35f,
                        Float.isFinite(
                                s.tiltRollDeg)
                                ? s.tiltRollDeg
                                : 0f));
        float targetPitch = Math.max(-35f,
                Math.min(35f,
                        Float.isFinite(
                                s.tiltPitchDeg)
                                ? s.tiltPitchDeg
                                : 0f));
        if (!s.wireInit335) {
            s.wireRoll335 = targetRoll;
            s.wirePitch335 = targetPitch;
            s.wireInit335 = true;
        } else {
            float dRoll = (targetRoll
                    - s.wireRoll335) * 0.18f;
            float dPitch = (targetPitch
                    - s.wirePitch335) * 0.18f;
            dRoll = Math.max(-1.5f,
                    Math.min(1.5f, dRoll));
            dPitch = Math.max(-1.5f,
                    Math.min(1.5f, dPitch));
            s.wireRoll335 += dRoll;
            s.wirePitch335 += dPitch;
            if (Math.abs(targetRoll
                    - s.wireRoll335) < 0.02f) {
                s.wireRoll335 = targetRoll;
            }
            if (Math.abs(targetPitch
                    - s.wirePitch335) < 0.02f) {
                s.wirePitch335 = targetPitch;
            }
        }
        return new float[] {s.wireRoll335,
                s.wirePitch335};
    }

    /** Marker: main-globe-wireframe-3.331 */
    public static String
            mainGlobeWireframe331Marker() {
        return "main-globe-wireframe-3.331";
    }

    /** Pure 3.331: exact Location globe
     *  lat/long fractions (Tim: "The
     *  wireframe on location is perfect. I
     *  want that on top of all the main menu
     *  icons in the same color as the icon
     *  it on"). Same 0.30/0.60/0.86 ovals,
     *  centre cross and rim as
     *  drawLocationIconMap300. */
    public static float[]
            mainGlobeFracs331() {
        return new float[] {0.30f, 0.60f,
                0.86f};
    }

    /** Pure 3.331: main icon wireframe
     *  colour = the colour its puck/icon is
     *  stroked with: spectrum colour by
     *  position when spectrum is on (Mac /
     *  Holographic rim+glow, glyph ink),
     *  else theme accent selected / line
     *  unselected, matching CircleMenuView
     *  puck stroke exactly. */
    public static int mainGlobeColor331(
            boolean spectrumOn, int index,
            int count, boolean selected,
            int accent, int line) {
        return spectrumOn
                ? spectrumColor(index, count)
                : (selected ? accent : line);
    }

    /** Pure 3.331: wireframe alpha follows
     *  puck depth alpha (front opaque, back
     *  95% transparent), selected full,
     *  unselected near-full like Location. */
    public static int mainGlobeAlpha331(
            double angleRad, boolean selected) {
        if (!Double.isFinite(angleRad)) {
            return 0;
        }
        double depthF = (Math.cos(angleRad)
                + 1.0) / 2.0;
        // 3.333 (Tim): wireframe more
        // transparent, clean single layer;
        // selected readable, back faded.
        int a = selected ? 168
                : (int) Math.round(26.0
                        + 104.0 * depthF * depthF);
        return a < 4 ? 0
                : Math.min(255, a);
    }

    /** Cached unit-radius Location-form
     *  globe path, built once per State. */
    private static android.graphics.Path
            mainGlobeUnitPath331(State s) {
        if (s.mainGlobePath331 != null) {
            return s.mainGlobePath331;
        }
        android.graphics.Path path =
                new android.graphics.Path();
        android.graphics.RectF oval =
                new android.graphics.RectF();
        for (float f : mainGlobeFracs331()) {
            oval.set(-f, -1f, f, 1f);
            path.addOval(oval,
                    android.graphics.Path
                            .Direction.CW);
            oval.set(-1f, -f, 1f, f);
            path.addOval(oval,
                    android.graphics.Path
                            .Direction.CW);
        }
        path.moveTo(0f, -1f);
        path.lineTo(0f, 1f);
        path.moveTo(-1f, 0f);
        path.lineTo(1f, 0f);
        path.addCircle(0f, 0f, 0.985f,
                android.graphics.Path
                        .Direction.CW);
        s.mainGlobePath331 = path;
        android.graphics.Path clip =
                new android.graphics.Path();
        clip.addCircle(0f, 0f, 1f,
                android.graphics.Path
                        .Direction.CW);
        s.mainGlobeClip331 = clip;
        return path;
    }

    /** 3.331: Location-form wireframe globe
     *  on top of every main menu icon, in
     *  that icon's own colour, clipped to
     *  its disc, in front of glyph/artwork.
     *  Location itself is skipped here: its
     *  map+globe road already draws the
     *  perfect original. One cached unit
     *  path, one drawPath per icon, no
     *  per-frame allocation, no square or
     *  badge. Submenu/dock/slider/pin keep
     *  the selected-only road below. */
    private static void
            drawMainGlobeWireframe331(
                    View view, Canvas canvas,
                    State s, int count,
                    float cx, float cy,
                    float rx, float ry,
                    float puck, float offset,
                    int sel, float density) {
        Paint paint = s.holoPaint;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColorFilter(null);
        boolean spectrumOn = false;
        try {
            spectrumOn = IconPacks
                    .spectrumEnabled();
        } catch (Throwable ignored) {
        }
        // 3.335: no pulse diameter
        // modulation (flicker/glitch when
        // pulse allowed toggled); selected
        // size is constant. Interference
        // phase is clock-derived at
        // 0.9x refresh (see helper).
        float[] wire335 = wireTilt335(s);
        float phase335 =
                interferenceStrength335(
                        interferencePhase335(
                                SystemClock
                                        .uptimeMillis(),
                                displayRefreshHz335(
                                        view)));
        android.graphics.Path unit =
                mainGlobeUnitPath331(s);
        int vw = view.getWidth();
        int vh = view.getHeight();
        for (int i = 0; i < count; i++) {
            if (Modules.locationOnCached()
                    && i == LocationPin287
                            .DISPLAY_INDEX) {
                continue;
            }
            double a = (i - offset) * 2.0
                    * Math.PI / count;
            boolean selected = i == sel;
            int alpha = mainGlobeAlpha331(
                    a, selected);
            if (alpha == 0) continue;
            double depth = Math.cos(a);
            float depthF = (float)
                    ((depth + 1.0) / 2.0);
            float diameter = (0.48f * depthF
                    + 0.52f) * puck;
            if (selected) {
                diameter *= 1.20f;
            }
            float radius = 0.44f * diameter;
            float x = cx + (float) (depth * rx);
            float y = cy + (float)
                    (Math.sin(a) * ry);
            if (!globeIconVisible255(x, y,
                    radius, vw, vh)) {
                continue;
            }
            int globeColor332 =
                    mainGlobeColor331(
                            spectrumOn, i, count,
                            selected, Ui.ACCENT,
                            Ui.LINE);
            paint.setStrokeWidth(Math.max(
                    1f, density
                            * (selected
                                    ? 1.25f
                                    : 1.05f))
                    / radius);
            // 3.335 (Tim): clean transparent
            // primary Location-form layer in
            // the icon colour on every main
            // icon; selected icon also gets
            // ONE interference layer flashing
            // at refresh minus 10% (0.9x Hz
            // phase, sine strength, faint).
            // Smoothed tilt parallax, stable.
            float roll333 = wire335[0];
            float pitch333 = wire335[1];
            float parX333 = roll333 / 35f
                    * radius * 0.025f;
            float parY333 = pitch333 / 35f
                    * radius * 0.025f;
            float fore333 = 1f - 0.04f
                    * Math.abs(roll333) / 35f;
            int layers333 = selected ? 2 : 1;
            for (int layer333 = layers333 - 1;
                    layer333 >= 0; layer333--) {
                paint.setColor(layer333 == 0
                        ? globeColor332
                        : HolographicIcons328
                                .hueShift(
                                        globeColor332,
                                        18f));
                // Interference alpha breathes
                // 0..22% of primary with the
                // 0.9x-refresh phase; primary
                // itself never flashes.
                paint.setAlpha(layer333 == 0
                        ? alpha
                        : Math.round(alpha
                                * 0.22f
                                * phase335));
                float intOff335 = layer333 == 0
                        ? 0f
                        : (phase335 - 0.5f)
                                * radius * 0.03f;
                int save = canvas.save();
                try {
                    // 3.337 (Tim): only the
                    // selected icon wiggles;
                    // unselected/back stable.
                    canvas.translate(
                            x + (selected
                                    ? wiggleGlobeOffset335(
                                            view,
                                            radius)
                                    : 0f)
                                    + parX333
                                    * layer333
                                    + intOff335,
                            y + parY333
                                    * layer333
                                    - intOff335);
                    canvas.rotate(roll333
                            * 0.06f);
                    canvas.scale(radius
                            * fore333, radius);
                    canvas.clipPath(
                            s.mainGlobeClip331);
                    canvas.drawPath(unit, paint);
                } finally {
                    canvas.restoreToCount(save);
                }
            }
        }
        paint.setAlpha(255);
    }

    private static void drawGlobeAllIcons(
            View view, Canvas canvas, State s) {
        try {
            if (!boolField(view, "open")) {
                return;
            }
            // 3.331 Themes Wireframe globe
            // option (default ON, all icon
            // styles, independent of Custom
            // icons module). OFF = clean
            // artwork, no main/submenu globe.
            if (!IconPacks.wireframeGlobeEnabled(
                    view.getContext())) {
                return;
            }
            int parentIdx = intField(view,
                    "parent", -1);
            boolean mainRing315 =
                    parentIdx < 0;
            if (!globePatternOn315(
                    mainRing315,
                    InterferenceDebug
                            .flag("face"),
                    InterferenceDebug
                            .flag("enabled"))) {
                return;
            }
            int count;
            java.util.List<?> items = null;
            if (parentIdx < 0) {
                count = Modules.mainCount294();
            } else {
                try {
                    Object o = cachedField(
                            view.getClass(),
                            "items").get(view);
                    if (o instanceof
                            java.util.List) {
                        items = (java.util.List<?>) o;
                    }
                } catch (Throwable ignored) {
                }
                if (items == null) return;
                count = items.size();
            }
            if (count < 1 || count > 512) return;
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f);
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f);
            float rx = callFloat(view,
                    "platformRx", 0f);
            float ry = callFloat(view,
                    "platformRy", 0f);
            float puck = callFloat(view,
                    "puckSize", 0f);
            if (rx <= 10f || ry <= 10f
                    || puck <= 0f) {
                return;
            }
            float offset = spinOffset(view);
            int sel = selectedInterferenceIndex(
                    count, offset);
            int stride = count > 48
                    ? Math.max(2, (count + 27) / 28)
                    : 1;
            float density = view.getResources()
                    .getDisplayMetrics().density;
            // 3.331 (Tim): exact Location
            // wireframe globe on top of ALL
            // main menu icons, each in its
            // own icon colour. Submenus keep
            // selected-only below.
            if (mainRing315) {
                drawMainGlobeWireframe331(
                        view, canvas, s, count,
                        cx, cy, rx, ry, puck,
                        offset, sel, density);
                return;
            }
            int lines = selectedGlobeLines324(
                    s, puck, density);
            Paint paint = s.holoPaint;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(
                    InterferenceDebug.cyanColor());
            int vw = view.getWidth();
            int vh = view.getHeight();
            // 3.324 (Tim): wireframe/scanlines
            // only on the selected icon, never
            // back/unselected/slider/dock/pin/
            // label. Location disc pattern is
            // a separate road, preserved.
            for (int i = sel; i >= 0
                    && i < count && i <= sel;
                    i++) {
                if (items != null) {
                    try {
                        if (cachedField(items.get(i)
                                        .getClass(),
                                        "divider")
                                .getBoolean(
                                        items.get(i))) {
                            continue;
                        }
                    } catch (Throwable ignored) {
                    }
                }
                double a = (i - offset) * 2.0
                        * Math.PI / count;
                // 3.335: primary alpha stable
                // (no time flicker); only the
                // interference layer flashes
                // at 0.9x refresh.
                int alpha =
                        globePatternAlpha315(
                                outerRingAlpha(a),
                                i == sel);
                if (alpha == 0) continue;
                double depth = Math.cos(a);
                float depthF = (float)
                        ((depth + 1.0) / 2.0);
                float radius = 0.44f
                        * (0.48f * depthF + 0.52f)
                        * puck;
                float x = cx + (float) (depth * rx);
                float y = cy + (float)
                        (Math.sin(a) * ry);
                if (!globeIconVisible255(x, y,
                        radius, vw, vh)) {
                    continue;
                }
                // 3.335 (Tim): submenu selected
                // clean primary Location-form
                // globe + one interference
                // layer flashing at refresh
                // minus 10% (0.9x Hz phase),
                // smoothed tilt, transparent.
                boolean spectrum333 = false;
                try {
                    spectrum333 = IconPacks
                            .spectrumEnabled();
                } catch (Throwable ignored) {
                }
                int color333 = mainGlobeColor331(
                        spectrum333, i, count,
                        true, Ui.ACCENT,
                        InterferenceDebug
                                .cyanColor());
                int alpha333 = Math.min(150,
                        Math.round(alpha * 0.9f)
                                + 30);
                float[] wire335 =
                        wireTilt335(s);
                float roll333 = wire335[0];
                float pitch333 = wire335[1];
                float phase335 =
                        interferenceStrength335(
                                interferencePhase335(
                                        SystemClock
                                                .uptimeMillis(),
                                        displayRefreshHz335(
                                                view)));
                paint.setStrokeWidth(Math.max(
                        1f, density * 1.25f)
                        / radius);
                android.graphics.Path unit333 =
                        mainGlobeUnitPath331(s);
                for (int layer333 = 1;
                        layer333 >= 0;
                        layer333--) {
                    paint.setColor(layer333 == 0
                            ? color333
                            : HolographicIcons328
                                    .hueShift(
                                            color333,
                                            18f));
                    paint.setAlpha(layer333 == 0
                            ? alpha333
                            : Math.round(alpha333
                                    * 0.22f
                                    * phase335));
                    float intOff335 =
                            layer333 == 0 ? 0f
                            : (phase335 - 0.5f)
                                    * radius
                                    * 0.03f;
                    int save = canvas.save();
                    try {
                        canvas.translate(x
                                + wiggleGlobeOffset335(
                                        view, radius)
                                + roll333 / 35f
                                        * radius
                                        * 0.025f
                                        * layer333
                                        + intOff335,
                                y + pitch333 / 35f
                                        * radius
                                        * 0.025f
                                        * layer333
                                        - intOff335);
                        canvas.rotate(roll333
                                * 0.06f);
                        canvas.scale(radius
                                * (1f - 0.04f
                                        * Math.abs(
                                                roll333)
                                        / 35f),
                                radius);
                        canvas.clipPath(
                                s.mainGlobeClip331);
                        canvas.drawPath(unit333,
                                paint);
                    } finally {
                        canvas.restoreToCount(
                                save);
                    }
                }
            }
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }

    /** Marker: selected-two-layer-3.242 */
    public static String selectedLayerMarker() {
        return "selected-two-layer-3.242";
    }

    /** Top rotation platform Y (3.228, Tim:
     * bottom rotation platform should be on
     * the top as well). Mirror of the fixed
     * bottom reflection plane about screen
     * centre, clamped into a visible band at
     * the top (36dp..30% height) so the top
     * platform shows like the bottom one
     * does above the search bar. Pure. */
    public static float topPlatformY(
            float viewHeight, float mirrorY,
            float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float h = Float.isFinite(viewHeight)
                && viewHeight > 0f
                ? viewHeight : 0f;
        float y = Float.isFinite(mirrorY)
                ? h - mirrorY : 72f * d;
        return Math.max(36f * d,
                Math.min(h * 0.30f, y));
    }

    /** Dimensional pulse period (3.226, Tim:
     * flash reflection + rings at a rate that
     * looks more dimensional). Deliberately
     * NOT a strobe: one smooth sinusoidal
     * cycle every 900ms (~1.1 Hz, well under
     * the >3 flashes/sec photosensitivity
     * danger zone), alpha only ever modulated
     * by a small fraction and never to zero,
     * no full-screen luminance change. Rings
     * and reflection run in opposite phase
     * (reflection brightens as rings dim and
     * vice versa) so emphasis alternates
     * between the ring plane and its mirror
     * plane -- the eye reads that alternation
     * as depth. Pure, harness-tested. */
    public static final long HOLO_PULSE_PERIOD_MS = 900L;
    public static final float HOLO_RING_PULSE_AMP = 0.18f;
    public static final float HOLO_REFL_PULSE_AMP = 0.30f;

    /** Smooth pulse multiplier around 1.0:
     * 1 + amp*sin(2pi*t/period + phase).
     * Amp clamped to <=0.35 so it can never
     * become an on/off flash. Pure. */
    public static float hologramPulse(
            long nowMs, float phaseRad,
            float amplitude) {
        float amp = Float.isFinite(amplitude)
                ? Math.max(0f, Math.min(0.35f,
                        amplitude
                        * InterferenceDebug
                                .pct("pulseAmp")))
                : 0f;
        float phase = Float.isFinite(phaseRad)
                ? phaseRad : 0f;
        long period = Math.max(50L,
                InterferenceDebug
                        .get("pulsePeriod"));
        double t = (nowMs % period)
                / (double) period;
        return 1f + amp * (float) Math.sin(
                2.0 * Math.PI * t + phase);
    }

    /** Base alpha scaled by the pulse, clamped
     * 4..255 (never fully off). Pure. */
    public static int pulseAlpha(int baseAlpha,
            long nowMs, float phaseRad,
            float amplitude) {
        int base = Math.max(0, Math.min(255,
                baseAlpha));
        int a = Math.round(base * hologramPulse(
                nowMs, phaseRad, amplitude));
        return Math.max(4, Math.min(255, a));
    }

    /** Outline flash rates (3.227, Tim: pink
     * blue and yellow outlines should flash at
     * different rates based on rotation speed
     * to make it more dimensional). Each
     * colour has its own base rate -- pink
     * slowest, yellow mid, blue fastest -- and
     * every rate rises with the ring's actual
     * rotation speed, blue rising fastest, so
     * the three layers beat against each other
     * harder the faster the ring spins. That
     * interference pattern is the depth cue.
     * Safety cap: no colour ever exceeds
     * 2.4 Hz (under the >3 flashes/sec
     * photosensitivity danger zone), alpha
     * amplitude capped 0.30 and never to zero,
     * smooth sinusoid only, no strobe.
     * Phase is INTEGRATED frame by frame
     * (advanceOutlinePulse), never derived
     * from wall-clock x rate, so a speed
     * change bends the rate without a phase
     * jump. Pure helpers, harness-tested. */
    public static final float OUTLINE_MAX_HZ = 2.4f;
    private static final float[] OUTLINE_BASE_HZ =
            {0.80f, 1.15f, 1.55f}; // pink yellow blue
    private static final float[] OUTLINE_HZ_PER_ITEM =
            {0.035f, 0.055f, 0.080f};

    /** Flash rate Hz for outline colour
     * 0=pink 1=yellow 2=blue at a ring
     * rotation speed in items/sec (sign
     * ignored). Distinct at rest, rises with
     * speed, capped OUTLINE_MAX_HZ. Pure. */
    public static float outlinePulseRateHz(
            int color, float speedItemsPerSec) {
        int c = Math.max(0, Math.min(2, color));
        float speed = Float.isFinite(speedItemsPerSec)
                ? Math.min(30f,
                        Math.abs(speedItemsPerSec))
                : 0f;
        return Math.min(OUTLINE_MAX_HZ,
                (OUTLINE_BASE_HZ[c]
                        + OUTLINE_HZ_PER_ITEM[c]
                                * speed)
                        * InterferenceDebug
                                .pct("outlineRate"));
    }

    /** Radians of phase to advance for one
     * frame. Pure. */
    public static double outlinePhaseAdvance(
            int color, double dtSec,
            float speedItemsPerSec) {
        double dt = Double.isFinite(dtSec)
                ? Math.max(0.0, Math.min(0.25, dtSec))
                : 0.0;
        return 2.0 * Math.PI
                * outlinePulseRateHz(color,
                        speedItemsPerSec) * dt;
    }

    /** Outline alpha at an integrated phase.
     * Amplitude grows slightly with rotation
     * speed (0.16 rest -> 0.30 cap) so a fast
     * spin reads more dimensional; never
     * fully off. Pure. */
    public static int outlinePulseAlpha(
            int baseAlpha, int color,
            double phaseRad,
            float speedItemsPerSec) {
        int base = Math.max(0, Math.min(255,
                baseAlpha));
        float speed = Float.isFinite(speedItemsPerSec)
                ? Math.abs(speedItemsPerSec) : 0f;
        float amp = Math.min(0.35f,
                (0.16f + speed * 0.010f)
                        * InterferenceDebug
                                .pct("outlineAmp"));
        double phase = Double.isFinite(phaseRad)
                ? phaseRad : 0.0;
        int a = Math.round(base * (1f + amp
                * (float) Math.sin(phase)));
        a = Math.max(4, Math.min(255, a));
        return InterferenceDebug.scaleAlpha(
                a, "outlineAlpha", 255);
    }

    /** Roll (left/right) degrees from accelerometer. */
    public static float rollDeg(float ax, float ay,
                                float az) {
        double denom = Math.sqrt(ay * ay + az * az);
        if (denom < 0.001) return 0f;
        return (float) Math.toDegrees(
                Math.atan2(-ax, denom));
    }

    /**
     * Extreme-left tilt gate (3.235, Tim: tilt
     * phone all the way left opens app; in app,
     * tilt left returns to open apps ring).
     * rollDeg is negative tilting left (ax
     * positive). Normal perspective tilt
     * saturates around 43deg roll delta; this
     * needs BOTH absolute roll <= -55deg AND
     * 35deg left of the captured baseline,
     * sustained 350ms, so ordinary perspective/
     * rotation tilt cannot fire it. Baseline
     * captures over first 500ms; gate only arms
     * after seeing a non-extreme roll (>-30deg),
     * so opening the ring/app while already
     * tilted all the way left cannot loop-fire
     * -- return toward upright, then tilt left.
     * Fires once until reset. Pure, harness.
     */
    public static final class ExtremeLeftTiltGate {
        public static final float LEFT_ABS_DEG = -55f;
        public static final float LEFT_DELTA_DEG = -35f;
        public static final float ARM_ABOVE_DEG = -30f;
        // 3.282 (Tim: something triggering app
        // close): extreme-left held ~0.5s per his
        // spec; 350ms fired on grip shifts.
        public static final long SUSTAIN_MS = 500L;
        public static final long CALIBRATE_MS = 500L;
        long firstMs = -1;
        float baseRoll = Float.NaN;
        float smoothRoll = Float.NaN;
        long leftSince = -1;
        boolean armed;
        boolean fired;
        public void reset() {
            firstMs = -1;
            baseRoll = Float.NaN;
            smoothRoll = Float.NaN;
            leftSince = -1;
            armed = false;
            fired = false;
        }
        public void clearCandidate() {
            leftSince = -1;
        }
        public boolean onSample(float roll,
                                long nowMs) {
            if (fired || !Float.isFinite(roll)) {
                return false;
            }
            if (firstMs < 0) firstMs = nowMs;
            smoothRoll = Float.isNaN(smoothRoll)
                    ? roll
                    : smoothRoll + (roll
                            - smoothRoll) * 0.35f;
            if (nowMs - firstMs < CALIBRATE_MS) {
                baseRoll = Float.isNaN(baseRoll)
                        ? smoothRoll
                        : baseRoll + (smoothRoll
                                - baseRoll) * 0.25f;
                leftSince = -1;
                return false;
            }
            if (smoothRoll > ARM_ABOVE_DEG) {
                armed = true;
                leftSince = -1;
                // Recentre baseline near upright:
                // if calibration captured an
                // already-extreme roll, delta
                // could never reach -35 again.
                if (smoothRoll > -20f
                        && !Float.isNaN(baseRoll)) {
                    baseRoll += (smoothRoll
                            - baseRoll) * 0.2f;
                }
                return false;
            }
            boolean extreme = armed
                    && !Float.isNaN(baseRoll)
                    && smoothRoll <= LEFT_ABS_DEG
                    && smoothRoll - baseRoll
                            <= LEFT_DELTA_DEG;
            if (!extreme) {
                leftSince = -1;
                return false;
            }
            if (leftSince < 0) {
                leftSince = nowMs;
                return false;
            }
            if (nowMs - leftSince < SUSTAIN_MS) {
                return false;
            }
            fired = true;
            return true;
        }
    }

    /** Pitch (forward/back) degrees from accelerometer. */
    public static float pitchDeg(float ax, float ay,
                                 float az) {
        double denom = Math.sqrt(ax * ax + az * az);
        if (denom < 0.001) return 0f;
        return (float) Math.toDegrees(
                Math.atan2(ay, denom));
    }

    /** EMA step toward target angle. */
    public static float tiltSmooth(float current,
                                   float target) {
        if (!Float.isFinite(current)) return target;
        if (!Float.isFinite(target)) return current;
        float next = current + (target - current) * 0.18f;
        return Math.abs(target - next) < 0.01f
                ? target : next;
    }

    /**
     * Stillness detection (3.185, Tim: ring bouncing
     * back/forth when phone isn't moving). Still when
     * linear accel + angle change stay tiny for
     * 250ms; exits on real motion. While still, tilt
     * output freezes and gyro contribution decays.
     * Pure, harness-tested.
     */
    public static final class StillnessGate {
        public static final long STILL_MS = 250L;
        long quietSince = -1;
        boolean still;
        public boolean onSample(float linearAccel,
                float angleDeltaDeg, long nowMs) {
            boolean quiet = Float.isFinite(linearAccel)
                    && linearAccel < 0.35f
                    && Math.abs(angleDeltaDeg) < 0.15f;
            boolean motion = !Float.isFinite(linearAccel)
                    || linearAccel > 0.7f
                    || Math.abs(angleDeltaDeg) > 0.8f;
            if (motion) {
                still = false;
                quietSince = -1;
                return false;
            }
            if (!quiet) {
                quietSince = -1;
                return still;
            }
            if (quietSince < 0) quietSince = nowMs;
            if (nowMs - quietSince >= STILL_MS) {
                still = true;
            }
            return still;
        }
        public boolean still() { return still; }
        public void reset() {
            still = false;
            quietSince = -1;
        }
    }

    /** Gyro deadzone: ignore rest bias/noise. */
    public static float gyroDeadzone(float radSec) {
        return !Float.isFinite(radSec)
                || Math.abs(radSec) < 0.03f
                ? 0f : radSec;
    }

    /**
     * Fused motion estimate (3.184, Tim: detect all
     * motion from tilt + pressure + proximity).
     * Each sensor estimates depth in steps over the
     * calibrated arm range; fused = weighted average
     * of AVAILABLE sensors (weights renormalize, so
     * a missing sensor falls back cleanly).
     * Pressure: depthFloat steps. Tilt: pitch delta
     * / signed calibrated pitch range x steps.
     * Proximity: (farCm-cm)/(farCm-faceCm) x steps
     * (near face = deeper). Pure, harness-tested.
     */
    public static final class MotionFusion {
        public float wPressure = 0.6f;
        public float wTilt = 0.25f;
        public float wProx = 0.15f;
        public float pitchRangeDeg = 0f; // signed
        public float proxFarCm = Float.NaN;
        public float proxFaceCm = Float.NaN;
        public float stepsPerRange =
                ITEMS_PER_ARM_DEFAULT;

        public float fusedSteps(Float pressureSteps,
                Float pitchDeltaDeg, Float proxCm) {
            double sum = 0, wSum = 0;
            if (pressureSteps != null
                    && Float.isFinite(pressureSteps)
                    && wPressure > 0f) {
                sum += pressureSteps * wPressure;
                wSum += wPressure;
            }
            if (pitchDeltaDeg != null
                    && Float.isFinite(pitchDeltaDeg)
                    && Math.abs(pitchRangeDeg) >= 3f
                    && wTilt > 0f) {
                float est = clampUnit(
                        pitchDeltaDeg / pitchRangeDeg)
                        * stepsPerRange;
                sum += est * wTilt;
                wSum += wTilt;
            }
            if (proxCm != null
                    && Float.isFinite(proxCm)
                    && Float.isFinite(proxFarCm)
                    && Float.isFinite(proxFaceCm)
                    && Math.abs(proxFarCm - proxFaceCm)
                            >= 0.5f
                    && wProx > 0f) {
                float est = clampUnit((proxFarCm
                        - proxCm)
                        / (proxFarCm - proxFaceCm))
                        * stepsPerRange;
                sum += est * wProx;
                wSum += wProx;
            }
            if (wSum <= 0) return 0f;
            float fused = (float) (sum / wSum);
            // 3.185 anti-bounce: deadzone + quantize so
            // sensor noise at rest cannot move the ring.
            if (Math.abs(fused) < 0.08f) return 0f;
            return Math.round(fused / 0.02f) * 0.02f;
        }

        /**
         * Centered fused estimate (3.193, 50% model):
         * every sensor estimates steps FROM THE
         * MIDPOINT. Pressure steps already are; tilt
         * pitch delta is measured from the midpoint
         * pitch (face = +half the calibrated pitch
         * range, ground = -half); proximity absolute
         * position is re-centred (50% = 0 steps).
         * Same weights/deadzone/quantize as
         * fusedSteps. Pure, harness-tested.
         */
        public float fusedStepsCentered(
                Float pressureSteps, Float pitchDeltaDeg,
                Float proxCm) {
            double sum = 0, wSum = 0;
            if (pressureSteps != null
                    && Float.isFinite(pressureSteps)
                    && wPressure > 0f) {
                sum += pressureSteps * wPressure;
                wSum += wPressure;
            }
            if (pitchDeltaDeg != null
                    && Float.isFinite(pitchDeltaDeg)
                    && Math.abs(pitchRangeDeg) >= 3f
                    && wTilt > 0f) {
                float frac = Math.max(-0.5f, Math.min(
                        0.5f, pitchDeltaDeg
                                / pitchRangeDeg));
                sum += frac * stepsPerRange * wTilt;
                wSum += wTilt;
            }
            if (proxCm != null
                    && Float.isFinite(proxCm)
                    && Float.isFinite(proxFarCm)
                    && Float.isFinite(proxFaceCm)
                    && Math.abs(proxFarCm - proxFaceCm)
                            >= 0.5f
                    && wProx > 0f) {
                float frac = Math.max(0f, Math.min(1f,
                        (proxFarCm - proxCm)
                                / (proxFarCm
                                        - proxFaceCm)));
                sum += (frac - 0.5f) * stepsPerRange
                        * wProx;
                wSum += wProx;
            }
            if (wSum <= 0) return 0f;
            float fused = (float) (sum / wSum);
            if (Math.abs(fused) < 0.08f) return 0f;
            return Math.round(fused / 0.02f) * 0.02f;
        }

        private static float clampUnit(float v) {
            return Math.max(-0.25f,
                    Math.min(1.25f, v));
        }

        /** Weights from rep reliability (range/noise). */
        public static float[] weightsFor(
                float pressureRange, float pressureNoise,
                float pitchRangeDeg, float proxRangeCm) {
            float wp = pressureRange > 0f
                    ? Math.min(0.8f, 0.4f + pressureRange
                            / Math.max(0.001f,
                                    pressureNoise)
                            * 0.01f)
                    : 0f;
            float wt = Math.abs(pitchRangeDeg) >= 3f
                    ? Math.min(0.4f,
                            Math.abs(pitchRangeDeg)
                                    / 100f)
                    : 0f;
            float wx = proxRangeCm >= 0.5f
                    ? Math.min(0.3f, proxRangeCm / 20f)
                    : 0f;
            float total = wp + wt + wx;
            if (total <= 0f) {
                return new float[]{1f, 0f, 0f};
            }
            return new float[]{wp / total, wt / total,
                    wx / total};
        }
    }

    /** Load fused profile from calibration prefs. */
    public static MotionFusion motionFusion(
            Context c) {
        MotionFusion f = new MotionFusion();
        try {
            if (c == null) return f;
            f.stepsPerRange = armRangeHpa(c)
                    / effectiveDepthStepHpa(c);
            SharedPreferences p = c.getSharedPreferences(
                    PREFS, Context.MODE_PRIVATE);
            if (p.getBoolean(KEY_CALIBRATED, false)) {
                f.pitchRangeDeg = p.getFloat(
                        KEY_CAL_PITCH_RANGE, 0f);
                f.proxFarCm = p.getFloat(
                        KEY_CAL_PROX_FAR_CM, Float.NaN);
                f.proxFaceCm = p.getFloat(
                        KEY_CAL_PROX_FACE_CM, Float.NaN);
                f.wPressure = p.getFloat(
                        KEY_CAL_W_PRESSURE, 0.6f);
                f.wTilt = p.getFloat(
                        KEY_CAL_W_TILT, 0.25f);
                f.wProx = p.getFloat(
                        KEY_CAL_W_PROX, 0.15f);
            }
        } catch (Throwable ignored) {
        }
        // 3.348: depth-sensor toggles; proximity
        // never blends into depth (3.208).
        if (!DepthSensors348.barometer(c)) f.wPressure = 0f;
        if (!DepthSensors348.pitchProxy(c)
                || !DepthSensors348.gravity(c)) {
            f.wTilt = 0f;
        }
        f.wProx = 0f;
        return f;
    }

    /**
     * Height fusion from calibration profile
     * (3.194): barometer + gravity up-vector +
     * gyro propagation + vertical linear-accel
     * integration, complementary/Kalman corrected,
     * ZUPT stillness. stepHpa = one depth step.
     */
    public static HeightFusion heightFusion(
            Context c, float stepHpa) {
        return heightFusion(c, stepHpa,
                armRangeHpa(c), true);
    }

    /**
     * Height fusion with an explicit arm range and
     * optional pitch proxy (3.200): the messages
     * ring caps its effective range to a few
     * inches and disables the pitch proxy, which
     * otherwise pulls height back toward zero
     * whenever pitch does not change during a
     * raise, attenuating depth below the 80% band.
     */
    public static HeightFusion heightFusion(
            Context c, float stepHpa,
            float armRangeOverrideHpa,
            boolean usePitchProxy) {
        HeightFusion h = new HeightFusion();
        try {
            float pitchRange = 0f;
            float bx = 0f, by = 0f, bz = 0f;
            if (c != null) {
                SharedPreferences p =
                        c.getSharedPreferences(PREFS,
                                Context.MODE_PRIVATE);
                if (p.getBoolean(KEY_CALIBRATED,
                        false)) {
                    pitchRange = usePitchProxy
                            ? p.getFloat(
                                    KEY_CAL_PITCH_RANGE,
                                    0f)
                            : 0f;
                    bx = p.getFloat(
                            KEY_CAL_GYRO_BIAS_X, 0f);
                    by = p.getFloat(
                            KEY_CAL_GYRO_BIAS_Y, 0f);
                    bz = p.getFloat(
                            KEY_CAL_GYRO_BIAS_Z, 0f);
                }
            }
            h.configure(armRangeOverrideHpa,
                    pitchRange, stepHpa,
                    pressureInverted(c),
                    bx, by, bz);
            DepthSensors348.applyTo(c, h);
        } catch (Throwable ignored) {
        }
        return h;
    }

    // ---- pure pressure gate (harness-tested) ----

    /**
     * Baseline + smoothing + threshold + hysteresis +
     * cooldown. Feed pressure samples (hPa); returns
     * +1 select, -1 back, 0 nothing.
     */
    public static final class PressureGate {
        public static final float THRESHOLD_HPA = 0.06f;
        public static final float REARM_HPA = 0.02f;
        public static final long CALIBRATE_MS = 1000L;
        public static final long SUSTAIN_MS = 250L;
        public static final long COOLDOWN_MS = 1200L;

        boolean invert;
        float sensitivity = 1f;
        float baseline = Float.NaN;
        float smoothed = Float.NaN;
        long firstMs = -1;
        long candidateSince = -1;
        int candidateDir = 0;
        long lastFireMs = -100000L;
        boolean armed = true;
        long calibrateMs = CALIBRATE_MS;
        float customThreshold = 0f;
        float customRearm = 0f;
        float smoothingTauMs = 0f;
        long lastSampleMs = -1;
        final ZeroCapture zero =
                new ZeroCapture(RECALIBRATE_MS);
        long zeroDelayUntilMs = -1;
        // 3.279: prompt-baseline due/deadline,
        // same as DepthStepper.
        long zeroDueMs = -1;

        public PressureGate(boolean invert) {
            this(invert, 1f);
        }

        public PressureGate(boolean invert,
                            float sensitivity) {
            this.invert = invert;
            // 3.177: sensitivity 25-10000%; thresholds
            // scale inversely (10000% = 100x easier).
            this.sensitivity = Float.isFinite(sensitivity)
                    ? Math.max(0.25f,
                            Math.min(100f, sensitivity))
                    : 1f;
            zero.reset(calibrateMs);
        }

        float threshold() {
            return customThreshold > 0f ? customThreshold
                    : THRESHOLD_HPA / sensitivity;
        }

        float rearm() {
            return customRearm > 0f ? customRearm
                    : REARM_HPA / sensitivity;
        }

        public float delta() {
            return Float.isNaN(baseline)
                    || Float.isNaN(smoothed)
                    ? 0f : smoothed - baseline;
        }

        public boolean calibrated(long nowMs) {
            return zero.done()
                    && !Float.isNaN(baseline);
        }

        /**
         * Reset baseline for recalibration: next samples
         * rebuild it over RECALIBRATE_MS (~600ms), during
         * which onSample never fires. Invert/sensitivity
         * are kept.
         */
        public void reset() {
            baseline = smoothed = Float.NaN;
            firstMs = -1;
            candidateSince = -1;
            candidateDir = 0;
            lastFireMs = -100000L;
            armed = true;
            lastSampleMs = -1;
            calibrateMs = RECALIBRATE_MS;
            zeroDelayUntilMs = -1;
            zeroDueMs = -1;
            zero.reset(RECALIBRATE_MS);
        }

        /** Delayed reset (3.236): baseline due
         * after the settle delay (3.279: capture
         * window ends at due, hard deadline
         * due+350ms); before capture lands
         * onSample never fires. */
        public void resetDelayed(long delayMs,
                                 long nowMs) {
            reset();
            zeroDelayUntilMs = nowMs
                    + Math.max(0L, delayMs);
            zeroDueMs = zeroDelayUntilMs;
        }

        /**
         * @param proximityNear proximity sensor says near
         *        (confirm only; lowers select threshold)
         */
        public int onSample(float hpa, boolean proximityNear,
                            long nowMs) {
            if (!Float.isFinite(hpa) || hpa < 300f
                    || hpa > 1200f) {
                return 0;
            }
            if (firstMs < 0) firstMs = nowMs;
            long dt = lastSampleMs < 0 ? 16L
                    : Math.max(1L, Math.min(250L,
                            nowMs - lastSampleMs));
            lastSampleMs = nowMs;
            if (Float.isNaN(smoothed)) smoothed = hpa;
            else smoothed += (hpa - smoothed)
                    * (smoothingTauMs > 0f
                            ? smoothFactor(dt,
                                    smoothingTauMs)
                            : 0.25f);
            if (!zero.done()) {
                // 3.279 prompt baseline: window
                // ends at due, gates hold only to
                // hard deadline due+350ms, then
                // force-finish (see DepthStepper).
                if (zeroDueMs < 0) {
                    zeroDueMs = nowMs
                            + RECALIBRATE_MS;
                }
                if (nowMs < zeroDueMs
                        - RECALIBRATE_MS) {
                    return 0;
                }
                long deadlineMs = zeroDueMs
                        + BASELINE_HARD_DEADLINE_AFTER_DUE_MS;
                if (!baselineCaptureReady265(nowMs)
                        && nowMs < deadlineMs) {
                    zero.reset(RECALIBRATE_MS);
                    return 0;
                }
                zero.notBeforeMs = zeroDueMs;
                zero.pullDetectHpa = threshold();
                zero.stableRangeHpa = Math.max(
                        0.003f, threshold() * 0.25f);
                boolean captured =
                        zero.feed(hpa, nowMs);
                if (!captured
                        && nowMs >= deadlineMs) {
                    captured = zero.forceFinish();
                }
                if (captured) {
                    baseline = zero.value();
                    smoothed = baseline;
                    if (zero.pulledCapture()) {
                        armed = true;
                    }
                }
                return 0;
            }
            float d = delta();
            // Slow baseline drift (weather) only while the
            // signal is quiet, so a held offset still fires.
            if (Math.abs(d) < rearm()) {
                baseline += (smoothed - baseline) * 0.01f;
                armed = true;
                candidateDir = 0;
                candidateSince = -1;
                return 0;
            }
            if (!armed) {
                candidateDir = 0;
                candidateSince = -1;
                return 0;
            }
            if (nowMs - lastFireMs < COOLDOWN_MS) {
                return 0;
            }
            // 3.173 (Tim): RAISE phone = select, LOWER =
            // back. Pressure FALLS when raised, RISES
            // when lowered, so fall selects, rise backs.
            float selectThresh = proximityNear
                    ? threshold() * 0.5f : threshold();
            int dir = 0;
            if (d <= -selectThresh) dir = 1;
            else if (d >= threshold()) dir = -1;
            if (dir == 0) {
                candidateDir = 0;
                candidateSince = -1;
                return 0;
            }
            if (candidateDir != dir) {
                candidateDir = dir;
                candidateSince = nowMs;
                return 0;
            }
            // 3.284: pressure back (lower point)
            // held continuously 2000ms; enter
            // sustain unchanged. Leaving the
            // point cleared the candidate above.
            long sustain = (invert ? dir == 1
                    : dir == -1)
                    ? DepthStepper.BACK_SUSTAIN_MS
                    : SUSTAIN_MS;
            if (nowMs - candidateSince < sustain) {
                return 0;
            }
            candidateDir = 0;
            candidateSince = -1;
            lastFireMs = nowMs;
            armed = false;
            return invert ? -dir : dir;
        }
    }

    /**
     * Continuous pressure -> ring scale (3.171).
     * Baseline calibrated over first second after ring
     * open; EMA smoothing; even ~0.01 hPa moves scale
     * visibly at default sensitivity. Pure/tested.
     */
    public static final class ContinuousPressure {
        public static final float MIN_SCALE = 0.6f;
        public static final float MAX_SCALE = 1.6f;
        public static final float BASE_GAIN = 2.5f; // per hPa
        public static final long CALIBRATE_MS = 1000L;
        boolean invert;
        float sensitivity = 1f;
        float baseline = Float.NaN;
        float smoothed = Float.NaN;
        float current = 1f;
        float target = 1f;
        long firstMs = -1;
        long lastMs = -1;
        long calibrateMs = CALIBRATE_MS;
        float gainPerHpa = 0f;
        float deadzoneHpa = 0f;
        float sensorTauMs = 70f;
        float scaleTauMs = 90f;
        final ZeroCapture zero =
                new ZeroCapture(RECALIBRATE_MS);
        long zeroDelayUntilMs = -1;
        // 3.279: prompt-baseline due/deadline.
        long zeroDueMs = -1;
        public ContinuousPressure(boolean invert,
                                  float sensitivity) {
            this.invert = invert;
            setSensitivity(sensitivity);
            zero.reset(calibrateMs);
        }
        public void setSensitivity(float v) {
            if (!Float.isFinite(v)) v = 1f;
            sensitivity = Math.max(0.25f,
                    Math.min(100f, v));
        }
        public float delta() {
            return Float.isNaN(baseline)
                    || Float.isNaN(smoothed)
                    ? 0f : smoothed - baseline;
        }
        public boolean calibrated(long nowMs) {
            return zero.done()
                    && !Float.isNaN(baseline);
        }
        public static float scaleForDelta(float deltaHpa,
                boolean invert, float sensitivity) {
            if (!Float.isFinite(deltaHpa)) return 1f;
            float sens = Float.isFinite(sensitivity)
                    ? Math.max(0.25f,
                            Math.min(100f, sensitivity))
                    : 1f;
            // 3.173: raise (pressure fall) zooms IN /
            // ring grows toward select; lower (rise)
            // zooms out / shrinks toward back.
            float d = invert ? deltaHpa : -deltaHpa;
            float scale = 1f + d * BASE_GAIN * sens;
            return Math.max(MIN_SCALE,
                    Math.min(MAX_SCALE, scale));
        }
        /** Feed sample; returns smoothed current scale. */
        public float onSample(float hpa, long nowMs) {
            if (!Float.isFinite(hpa) || hpa < 300f
                    || hpa > 1200f) {
                return current;
            }
            if (firstMs < 0) firstMs = nowMs;
            long dtMs = lastMs < 0 ? 16L
                    : Math.max(1L,
                            Math.min(250L, nowMs - lastMs));
            lastMs = nowMs;
            if (Float.isNaN(smoothed)) smoothed = hpa;
            else smoothed += (hpa - smoothed)
                    * smoothFactor(dtMs, 140f);
            if (!zero.done()) {
                // 3.279 prompt baseline: zoom
                // baseline lands with depth
                // (window ends at due, hard
                // deadline due+350ms force-
                // finish), so scale does not sit
                // at 1 for seconds then jump.
                if (zeroDueMs < 0) {
                    zeroDueMs = nowMs
                            + RECALIBRATE_MS;
                }
                long deadlineMs = zeroDueMs
                        + BASELINE_HARD_DEADLINE_AFTER_DUE_MS;
                if (nowMs >= zeroDueMs
                                - RECALIBRATE_MS
                        && !baselineCaptureReady265(
                                nowMs)
                        && nowMs < deadlineMs) {
                    zero.reset(RECALIBRATE_MS);
                    current = target = 1f;
                    return current;
                }
                if (nowMs >= zeroDueMs
                        - RECALIBRATE_MS) {
                    zero.notBeforeMs = zeroDueMs;
                    zero.pullDetectHpa = 0.004f;
                    zero.stableRangeHpa = 0.003f;
                    boolean captured =
                            zero.feed(hpa, nowMs);
                    if (!captured
                            && nowMs >= deadlineMs) {
                        captured =
                                zero.forceFinish();
                    }
                    if (captured) {
                        baseline = zero.value();
                        smoothed = baseline;
                    }
                }
                current = target = 1f;
                return current;
            }
            // Very slow weather drift only near baseline,
            // so held offsets keep their zoom.
            if (Math.abs(delta()) < 0.005f) {
                baseline += (smoothed - baseline) * 0.01f;
            }
            float d = delta();
            float dz = Math.max(deadzoneHpa, 0.004f);
            if (Math.abs(d) < dz) d = 0f;
            target = gainPerHpa > 0f
                    ? Math.max(MIN_SCALE, Math.min(
                            MAX_SCALE, 1f + (invert ? d : -d)
                                    * gainPerHpa))
                    : scaleForDelta(d, invert, sensitivity);
            // Spring toward target, frame-rate
            // independent (tau ~90ms): glides, no steps
            // even when sensor rate changes.
            // 3.185 hysteresis: sub-0.8% target wobble
            // (rest noise) holds current scale frozen.
            if (Math.abs(target - current) < 0.008f) {
                return current;
            }
            current += (target - current)
                    * smoothFactor(dtMs, 160f);
            if (Math.abs(target - current) < 0.002f) {
                current = target;
            }
            return current;
        }
        public float currentScale() { return current; }
        public float targetScale() { return target; }
        /**
         * Reset baseline for recalibration: scale holds
         * at 1 while next samples rebuild it over
         * RECALIBRATE_MS (~600ms). Invert/sensitivity
         * are kept.
         */
        public void reset() {
            firstMs = -1;
            lastMs = -1;
            baseline = smoothed = Float.NaN;
            current = target = 1f;
            calibrateMs = RECALIBRATE_MS;
            zeroDelayUntilMs = -1;
            zeroDueMs = -1;
            zero.reset(RECALIBRATE_MS);
        }

        /** Delayed reset (3.236/3.279): zoom
         * baseline due after the settle delay,
         * scale held at 1 until it lands. */
        public void resetDelayed(long delayMs,
                                 long nowMs) {
            reset();
            zeroDelayUntilMs = nowMs
                    + Math.max(0L, delayMs);
            zeroDueMs = zeroDelayUntilMs;
        }
    }

    /**
     * Proximity-only fallback gate: far->near sustained =
     * select, near->far sustained = back, with cooldown.
     * Pure, harness-tested.
     */
    public static final class ProximityGate {
        public static final long SUSTAIN_MS = 400L;
        public static final long COOLDOWN_MS = 1200L;
        Boolean near;
        Boolean candidate;
        long candidateSince = -1;
        long lastFireMs = -100000L;

        public int onSample(boolean isNear, long nowMs) {
            if (near == null) {
                near = isNear;
                return 0;
            }
            if (isNear == near) {
                candidate = null;
                candidateSince = -1;
                return 0;
            }
            if (candidate == null || candidate != isNear) {
                candidate = isNear;
                candidateSince = nowMs;
                return 0;
            }
            if (nowMs - candidateSince < SUSTAIN_MS
                    || nowMs - lastFireMs < COOLDOWN_MS) {
                return 0;
            }
            near = isNear;
            candidate = null;
            candidateSince = -1;
            lastFireMs = nowMs;
            return isNear ? 1 : -1;
        }
    }

    // ---- per-view state ----

    /** Hologram glow alpha by ambient light
     * (3.206): brighter glow in the dark, subtle
     * in daylight. Pure, harness-tested. */
    public static int hologramAlpha(float lux) {
        if (!Float.isFinite(lux) || lux < 0f) return 90;
        if (lux < 10f) return 150;
        if (lux < 100f) return 120;
        if (lux < 1000f) return 90;
        return 60;
    }

    /** Parallax offset px from tilt (3.206):
     * depth layers shift against tilt, clamped.
     * Pure, harness-tested. */
    public static float[] parallaxOffset(
            float rollDeg, float pitchDeg) {
        // 3.207 (Tim: shift more): double gain
        // and clamp vs 3.206.
        float x = Float.isFinite(rollDeg)
                ? Math.max(-56f, Math.min(56f,
                        -rollDeg * 2.8f)) : 0f;
        float y = Float.isFinite(pitchDeg)
                ? Math.max(-40f, Math.min(40f,
                        pitchDeg * 2.0f)) : 0f;
        return new float[]{x, y};
    }

    /** Connecting-arc segment between icons
     * (3.207, Tim: rings connect each icon
     * without line going over top of icon):
     * arc from one icon to the next trimmed by
     * gapDeg at both ends, so the line stops
     * before each icon and resumes after it.
     * Returns {startDeg, sweepDeg}, sweep 0
     * when the gap eats the segment. Pure. */
    public static float[] arcBetweenIcons(
            float startDeg, float sweepDeg,
            float gapDeg) {
        float sweep = Float.isFinite(sweepDeg)
                ? Math.abs(sweepDeg) : 0f;
        float gap = Float.isFinite(gapDeg)
                ? Math.max(0f, gapDeg) : 0f;
        float trimmed = Math.max(0f, sweep - gap);
        float start = (Float.isFinite(startDeg)
                ? startDeg : 0f) + gap / 2f;
        return new float[]{start, trimmed};
    }

    /** Gap half-angle so a connecting arc ends
     * at the icon's left/right side (3.207,
     * Tim: lines connect on left and right of
     * icons): asin(puckRadius / ringRadius).
     * Pure, harness-tested. */
    public static float arcAttachGapDeg(
            float puckPx, float radiusPx) {
        if (!Float.isFinite(puckPx)
                || !Float.isFinite(radiusPx)
                || puckPx <= 0f || radiusPx <= 0f) {
            return 6f;
        }
        double ratio = Math.min(0.9,
                (puckPx * 0.5) / radiusPx);
        return (float) Math.toDegrees(
                Math.asin(ratio));
    }

    /** Spin offset (items) for arc alignment. */
    private static float spinOffset(View view) {
        try {
            // 3.283 smoothness: cached Field/Method
            // (was getDeclaredField+getDeclaredMethod
            // on every call, several per frame).
            Object spin = cachedField(
                    view.getClass(), "spin").get(view);
            Object r = cachedMethod(
                    spin.getClass(), "offset")
                    .invoke(spin);
            if (r instanceof Number) {
                return ((Number) r).floatValue();
            }
        } catch (Throwable ignored) {
        }
        return 0f;
    }

    private static final class State
            implements SensorEventListener {
        View view;
        // transition
        boolean animating;
        int dir;
        float pivotX, pivotY;
        long startMs;
        long durationMs = DURATION_MS;
        int savedCanvas = -1;
        // 3.225: afterDraw is hooked TWICE per
        // frame (drawMenu under the zoom
        // transform + onDraw catchall after it
        // is restored). Outlines drawn in both
        // = duplicate huge unscaled rings
        // (Tim dialer screenshot). One set only:
        // first afterDraw per frame draws,
        // beforeDraw re-arms.
        boolean outlinesDrawnThisFrame;
        boolean faceInterferenceDrawnThisFrame;
        int afterDrawCallsThisFrame;
        // 3.288: last hands-off label refresh
        // frame scheduled (pin+pill persistent
        // without touch; see labelFrameDue288).
        long labelFrame288Ms;
        // 3.289 pill detach animation state:
        // current pill centre x + last step
        // time (NaN = snap to target).
        float pillCx289 = Float.NaN;
        long pillLastMs289;
        // 3.227 outline flash: integrated
        // per-colour phase (pink/yellow/blue
        // start spread apart), last frame
        // time + spin offset for measuring
        // actual rotation speed, smoothed.
        final double[] outlinePhase =
                {0.0, 2.1, 4.2};
        // 3.227 reflection flash: own rate,
        // distinct from rings/outlines.
        double reflectionPhase = Math.PI;
        // 3.229 selected-icon interference:
        // integrated phase at sub-display beat
        // rate (display/8, cap 7.5Hz).
        double selectedInterferencePhase;
        // 3.232 face lines: refresh-1Hz
        // (59Hz at 60Hz) phase beat.
        double faceInterferencePhase;
        // 3.257: per-section face phases,
        // integrated at sectionRateHz257
        // (refresh-1/-2/-3) so each concentric
        // section flashes at its own rate.
        final double[] faceSectionPhase =
                new double[3];
        // 3.260: full-screen curved
        // interference scanlines, phase at
        // 2*refresh-1Hz; two cached paths
        // rebuilt only on size/count change.
        double screenScanPhase;
        final android.graphics.Path[]
                screenScanPaths =
                new android.graphics.Path[2];
        int screenScanW, screenScanH;
        int screenScanCount = -1;
        int screenScanBowKey = -1;
        long outlinePulseLastMs;
        float outlineLastOffset = Float.NaN;
        float outlineSpeedSmooth;
        // prerendered ring (3.178)
        Bitmap prerender;
        float prerenderDown = 1f;
        float prerenderFit = ENTER_FROM_SCALE;
        float prerenderCx, prerenderCy;
        boolean prerenderCaptured;
        boolean prerenderFailed;
        boolean prerenderActive;
        float prerenderT;
        // last enter pivot per parent, for zoom-out
        final float[] parentPivot = new float[64];
        final boolean[] parentPivotSet = new boolean[32];
        // Parent-selection restore (3.212, Tim:
        // back from submenu, be at the selected
        // icon from the menu I was in): spin
        // offset saved on submenu enter, restored
        // on back. Nested inspector/options
        // branches of goBack reset offset to 0,
        // losing the selected app/icon.
        final double[] spinStack = new double[16];
        int spinStackSize;
        // Submenu preload (3.212, Tim): submenu
        // icons make up the outer ring around
        // the selected parent icon, preloaded
        // before entering.
        int preloadParent = Integer.MIN_VALUE;
        java.util.List<?> preloadItems;
        // Outer ring for EACH menu item (3.212):
        // every main-ring item's submenu preloaded
        // once, drawn around that item.
        final java.util.List<?>[] preloadByParent =
                new java.util.List<?>[32];
        final boolean[] preloadDone =
                new boolean[32];
        // 3.294: display indices shift when
        // Location/Camera modules toggle;
        // stale outer previews must clear.
        int preloadSig294 = -1;
        // Apps outer rings (3.213, Tim): recent
        // app icons around Open apps, all app
        // icons around All apps.
        // Settings categories outer rings
        // (3.215): each category's option icons
        // preloaded around it.
        final java.util.List<?>[] settingsOuter =
                new java.util.List<?>[23];
        java.util.List<?> appsOuterRecent;
        java.util.List<?> appsOuterAll;
        long appsOuterAtMs;
        // 3.345 (Tim): Apps mini-ring live
        // refresh signature/generation.
        long appsOuterGen345 = -1L;
        String appsOuterSig345;
        // sensors
        SensorManager manager;
        Sensor pressureSensor;
        Sensor proximitySensor;
        boolean sensorsOn;
        boolean sensorWatchdog286;
        PressureGate gate;
        ContinuousPressure continuous;
        float pressureScale = 1f;
        long calibrateUntilMs;
        ProximityGate proxGate;
        boolean proximityNear;
        float lastPressure = Float.NaN;
        String driver = "off";
        // 3D gyro tilt
        Sensor accelSensor;
        Sensor gyroSensor;
        Sensor gravitySensor;
        // 3.206 hologram fusion: rotation vector
        // (accel+gyro+magnetometer fused by the OS),
        // magnetometer, light, linear acceleration.
        Sensor rotationSensor;
        Sensor magneticSensor;
        Sensor lightSensor;
        Sensor linearAccelSensor;
        float holoParallaxX, holoParallaxY;
        float ambientLux = -1f;
        float headingDeg = Float.NaN;
        float baseHeadingDeg = Float.NaN;
        final Paint holoPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        // 3.255: reused draw scratch, no
        // per-frame Path/RectF allocation in
        // the hologram path.
        final android.graphics.Path scratchPath =
                new android.graphics.Path();
        final android.graphics.Path scratchClip =
                new android.graphics.Path();
        final android.graphics.RectF scratchRect =
                new android.graphics.RectF();
        // 3.331 cached unit main-globe paths.
        android.graphics.Path mainGlobePath331;
        android.graphics.Path mainGlobeClip331;
        // 3.335 smoothed wireframe tilt
        // (glitch repair): EMA + step cap
        // so sensor deadzone snaps and
        // gyro decay never jump the globe.
        float wireRoll335, wirePitch335;
        boolean wireInit335;
        final float[] scratchArc = new float[2];
        // 3.283 perf (Tim: ring more efficient,
        // less laggy): reused scratch + caches so
        // sensor/draw paths allocate ~nothing per
        // event/frame. Mini-item cache keyed by
        // item identity, cleared on ring open so
        // icon/label changes are picked up then.
        final float[] rotScratch = new float[9];
        final float[] orientScratch = new float[3];
        final float[] centerScratch = new float[6];
        final float[] tiltPtScratch = new float[2];
        final float[] blueOffScratch = new float[2];
        float[] arcStartScratch = new float[64];
        float[] arcSweepScratch = new float[64];
        final java.util.WeakHashMap<Object, MiniItem>
                miniItemCache =
                new java.util.WeakHashMap<>();
        // 3.330 Walkie mini state cache
        // (subscribed/tuned, 1s refresh).
        final boolean[] walkieSubscribed330 =
                new boolean[51];
        int walkieTuned330 = 1;
        long walkieStateAt330;
        // 3.330 mini-ring tap geometry
        // (front parent only).
        int miniHitParent330 = -1;
        java.util.List<?> miniHitItems330;
        float miniHitPx330, miniHitPy330;
        float miniHitRingR330, miniHitMiniR330;
        float miniHitPuck330;
        long miniHitAt330;
        float miniDownX330, miniDownY330;
        long miniDownAt330;
        float tiltDeadzoneCached = Float.NaN;
        float lastHoloOffset = Float.NaN;
        float lastHoloTilt = Float.NaN;
        float lastHoloScale = Float.NaN;
        long lastHoloFrameMs;
        boolean holoFramePosted;
        // 3.283 smoothness: one posted frame per
        // vsync from sensor bursts; delta-time
        // stamps for parallax/decay filters;
        // status-format throttle stamp.
        boolean framePosted283;
        long lastParallaxMs;
        long lastStatusFormatMs;
        final android.view.Choreographer
                .FrameCallback frameClear283 =
                new android.view.Choreographer
                        .FrameCallback() {
            @Override public void doFrame(
                    long frameTimeNanos) {
                framePosted283 = false;
            }
        };
        final Runnable holoInvalidate =
                new Runnable() {
            @Override public void run() {
                holoFramePosted = false;
                View v = view;
                if (v != null) v.invalidate();
            }
        };
        // Cached unit globe path (radius 1)
        // for all ring icons, rebuilt only
        // when the line count changes.
        final android.graphics.Path[]
                globeUnitPaths =
                new android.graphics.Path[3];
        final int[] globeUnitCounts =
                {-1, -1, -1};
        HeightFusion height;
        boolean heightZeroDone;
        float tiltRollDeg, tiltPitchDeg;
        // 3.235 extreme-left tilt opens app.
        final ExtremeLeftTiltGate leftTiltGate =
                new ExtremeLeftTiltGate();
        float lastPitchDeg = Float.NaN;
        float baseRoll = Float.NaN, basePitch = Float.NaN;
        float gyroRoll, gyroPitch;
        long lastGyroNs;
        // selected-icon centring (3.189)
        float centerDx, centerDy, centerBlend;
        float centerScale = 1f, centerCx, centerCy;
        float centerShiftX, centerShiftY;
        boolean centerActive, hitsTransformed;
        // magnetic snap (3.180)
        int lastSnapIndex = Integer.MIN_VALUE;
        // 3.265: snapped onto the still
        // selection for this baseline capture.
        boolean selectionSnapped265;
        // menu-depth steps (3.183)
        DepthStepper depthStepper;
        // ring level for baseline percent (3.204):
        // 0 main (0%), 1..5 submenus at 20% each
        // (20/40/60/80/100%).
        int submenuLevel;
        // 3.246: last seen appsMode, so entering
        // All/Open apps (a choose() transition
        // that never calls onOpenSubRing) still
        // re-captures the 20% baseline.
        int lastAppsMode = -1;
        long lastSnapHapticMs;
        // 3.184 fresh zero on menu open
        boolean zeroBreadcrumbDone;
        long zeroStartedMs;
        MotionFusion fusion;
        float proxCm = Float.NaN;
        float fusedDepth;
        final Paint zeroPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        // 3.181 frame pacing: reused draw objects, no
        // per-frame allocation in the zoom path.
        final Paint prerenderPaint = new Paint(
                Paint.FILTER_BITMAP_FLAG);
        final Camera tiltCamera = new Camera();
        final Matrix tiltMatrix = new Matrix();
        long lastAccelMs;
        final StillnessGate stillness =
                new StillnessGate();
        float lastRawRoll = Float.NaN;
        float lastRawPitch = Float.NaN;
        float displayScale = 1f;
        long lastDrawMs;
        // 3.223 (Tim): ring zoom pauses on
        // touch/keyboard use.
        long touchPauseUntilMs;
        float lastDepthFloat;
        long lastImmersiveMs;
        // 3.208 live diagnostics (Tim: still not
        // entering/backing -- show the whole path).
        long diagSamples;
        long diagFirstSampleMs;
        long diagLastSampleMs;
        String diagState = "no samples yet";
        String diagLastAction = "none";
        float diagDepth;
        boolean diagTouchBlocked;
        boolean diagCalibrating;
        final Paint diagPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        String centerShotPkg;
        android.graphics.Bitmap centerShot;
        long centerShotAtMs;

        @Override
        public void onSensorChanged(SensorEvent event) {
            try {
                onSensor(this, event);
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor,
                                      int accuracy) {}
    }

    /** Cached outer-ring mini item fields
     *  (3.283): resolveIcon/label/glyph/number
     *  were reflective lookups + invoke per mini
     *  icon per frame (up to 24 per parent). */
    static final class MiniItem {
        android.graphics.drawable.Drawable icon;
        String label;
        int glyph = -1;
        String numberText;
        int numberColor;
        int actionKind = -1;
        int actionNumber;
        boolean divider;
        String initials;
    }

    /** Marker: walkie-mini-state-3.330 */
    public static String
            walkieMiniState330Marker() {
        return "walkie-mini-state-3.330";
    }

    /** Pure 3.330 Walkie mini colour:
     *  activity amber-white > tuned white
     *  > subscribed green > private
     *  violet > spectrum. */
    public static int walkieMiniColor330(
            int spectrum, boolean subscribed,
            boolean privateItem,
            boolean tuned, float glow) {
        if (glow > 0.03f) return 0xFFFFC400;
        if (tuned) return 0xFFFFFFFF;
        if (subscribed) return 0xFF69F06E;
        if (privateItem) return 0xFFC77DFF;
        return spectrum;
    }

    /** Marker: depth-alpha-3.283. Pure mirror
     *  of drawPucks smali alpha: back (depthF 0)
     *  13 = 95% transparent, middle 134, front
     *  255; selected forced 255 in smali.
     *  Was 150+80*depthF, so walkie back channel
     *  numbers/outlines stayed bright (Tim).
     *  depthF from fractional spin offset, so
     *  alpha interpolates smoothly in rotation. */
    public static String depthAlphaMarker() {
        return "depth-alpha-3.283";
    }

    public static int depthAlpha283(float depthF) {
        float d = Float.isFinite(depthF)
                ? Math.max(0f, Math.min(1f, depthF))
                : 0f;
        return Math.round(13f + 242f * d);
    }

    /** Marker: close-x-open-apps-only-3.283.
     *  Pure: Close/Close-all item (glyph 26)
     *  belongs in Open apps/app menu ring only;
     *  suppressed in outer mini-ring previews
     *  (Tim screenshot: green X leaking onto
     *  main ring via Apps outer preview). The
     *  real Close all item in Open apps (last,
     *  after All apps) is untouched. */
    public static String closeXMarker() {
        return "close-x-open-apps-only-3.283";
    }

    public static boolean isClosePreview283(
            int glyph, String label) {
        return glyph == 26
                || "Close".equals(label)
                || "Close all".equals(label);
    }

    /** Marker: apps-ring-order-3.283. Pure:
     *  Apps/Open apps ring order -- All apps
     *  first (slider left), open apps in
     *  most-recent order (middle), Close last
     *  (slider right, red 0xFFFF3B30), even
     *  when nothing is open. Slider mapping
     *  thumb frac = index/count (drawSlideArea
     *  offset/count, touch frac*count), so
     *  left-to-right = first-to-last, no
     *  reversal; extreme right wraps circularly
     *  back to All apps. */
    public static String appsRingOrderMarker() {
        return "apps-ring-order-3.283";
    }

    public static final int CLOSE_RED_283 =
            0xFFFF3B30;

    public static java.util.List<String>
            appsRingOrder283(
                    java.util.List<String> openApps) {
        java.util.List<String> out =
                new java.util.ArrayList<>();
        out.add("All apps");
        if (openApps != null) {
            out.addAll(openApps);
        }
        out.add("Close all");
        return out;
    }

    public static float sliderIndexFraction283(
            int index, int count) {
        if (count <= 0) return 0f;
        float f = index / (float) count;
        return Math.max(0f, Math.min(1f, f));
    }

    /** Marker: ring-efficient-3.283 */
    public static String ringEfficientMarker() {
        return "ring-efficient-3.283";
    }

    /** Pure: idle hologram redraw cap (3.283).
     *  While spin/tilt/zoom are moving the ring
     *  redraws every vsync; settled, the pulse
     *  redraws at ~30fps instead of full rate.
     *  Phase is time-based, so flash timing is
     *  unchanged, only idle sampling is coarser. */
    public static boolean holoIdleFrame(
            float offsetDelta, float tiltDelta,
            float scaleDelta, boolean animating) {
        return !animating
                && Math.abs(offsetDelta) < 0.0005f
                && Math.abs(tiltDelta) < 0.02f
                && Math.abs(scaleDelta) < 0.0005f;
    }

    private static final WeakHashMap<View, State> STATES =
            new WeakHashMap<>();
    private static volatile String lastStatus =
            "pressure zoom off";
    private static volatile boolean failureRecorded;

    /**
     * 3.163 hardening: hooks never throw into the ring,
     * but the first swallowed failure is recorded via
     * CrashGuard so a recurrence is diagnosable instead
     * of silent.
     */
    private static void recordFailure(View view,
                                      String where,
                                      Throwable t) {
        try {
            if (failureRecorded || view == null) return;
            failureRecorded = true;
            CrashGuard.recordNonFatal(view.getContext(),
                    "RingZoom." + where, t);
        } catch (Throwable ignored) {
        }
    }

    public static String statusLine() {
        return lastStatus;
    }

    private static synchronized State state(View view) {
        State s = STATES.get(view);
        if (s == null) {
            s = new State();
            s.view = view;
            STATES.put(view, s);
        }
        return s;
    }

    // ---- prefs ----

    public static boolean pressureEnabled(Context c) {
        // 3.206 (Tim): no pressure settings at all --
        // calibration is the only control for depth.
        // Depth is always on (sensors register only
        // while the ring is open, never at startup).
        // Before this, KEY_PRESSURE defaulted false
        // and was only set true by a completed
        // calibration, so a failed/never-run
        // calibration meant pressure samples never
        // registered and menus never entered/backed.
        return true;
    }

    /**
     * Pressure sensitivity multiplier (3.202):
     * setting 1000 (default) = 10x the previous
     * default, 10000 = 100x, 100 = previous.
     * Drives gate, continuous zoom, depth step,
     * messages range and app-return together --
     * before 3.202 the slider did not affect
     * depth/messages at all, which is why raising
     * it never improved accuracy there.
     */
    public static float pressureSensitivity(Context c) {
        return sensitivityMultiplier(
                pressureSensitivityX(c));
    }

    /** Items per full arm range, 1-8, default 3.5. */
    public static float itemsPerArmRange(Context c) {
        try {
            float v = c == null ? ITEMS_PER_ARM_DEFAULT
                    : c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE)
                            .getFloat(KEY_ITEMS_PER_ARM,
                                    ITEMS_PER_ARM_DEFAULT);
            return clampItemsPerArmRange(v);
        } catch (Throwable t) {
            return ITEMS_PER_ARM_DEFAULT;
        }
    }

    /** Arm range: calibrated, else ~0.053 hPa. */
    public static float armRangeHpa(Context c) {
        try {
            if (c == null) return DEFAULT_ARM_RANGE_HPA;
            float delta = c.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .getFloat(KEY_CAL_SELECT_HPA, 0f);
            return armRangeHpa(delta, calibrated(c));
        } catch (Throwable t) {
            return DEFAULT_ARM_RANGE_HPA;
        }
    }

    /** Ring zoom amount 25-300%, default 100% (= 1f). */
    public static float zoomAmount(Context c) {
        try {
            int pct = c == null
                    ? ZOOM_AMOUNT_DEFAULT_PERCENT
                    : c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE)
                            .getInt(KEY_ZOOM_AMOUNT,
                                    ZOOM_AMOUNT_DEFAULT_PERCENT);
            return Math.max(ZOOM_AMOUNT_MIN_PERCENT,
                    Math.min(ZOOM_AMOUNT_MAX_PERCENT, pct))
                    / 100f;
        } catch (Throwable t) {
            return 1f;
        }
    }

    /** Tilt range setting (3.212, Tim): degrees
     *  of pitch tilt mapped across the rotation
     *  speed curve; smaller range = less tilt
     *  needed to rotate. Default 40deg. */
    public static int tiltRangeDeg(Context c) {
        try {
            int v = c.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE).getInt(
                            KEY_TILT_RANGE_DEG,
                            TILT_RANGE_DEFAULT_DEG);
            return Math.max(TILT_RANGE_MIN_DEG,
                    Math.min(TILT_RANGE_MAX_DEG, v));
        } catch (Throwable t) {
            return TILT_RANGE_DEFAULT_DEG;
        }
    }

    /** Rotation sensitivity setting (3.212, Tim):
     *  percent multiplier on tilt rotation speed,
     *  25-400%, default 100%. */
    public static int rotationSensitivityPct(
            Context c) {
        try {
            int v = c.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE).getInt(
                            KEY_ROTATION_SENSITIVITY,
                            ROTATION_SENS_DEFAULT);
            return Math.max(ROTATION_SENS_MIN,
                    Math.min(ROTATION_SENS_MAX, v));
        } catch (Throwable t) {
            return ROTATION_SENS_DEFAULT;
        }
    }

    public static double gyroSensitivity(Context c) {
        return rotationSensitivityPct(c) / 100.0;
    }

    /** Pure: pitch delta scaled by tilt range. */
    public static double tiltRangeScaledDelta(
            double pitchDeltaDeg, int rangeDeg) {
        if (!Double.isFinite(pitchDeltaDeg)) {
            return 0.0;
        }
        int r = Math.max(TILT_RANGE_MIN_DEG,
                Math.min(TILT_RANGE_MAX_DEG, rangeDeg));
        return pitchDeltaDeg
                * (TILT_RANGE_REFERENCE_DEG / (double) r);
    }

    /** Tilt rotation speed with settings applied:
     *  range scales the delta, sensitivity
     *  scales the speed. Main + messages rings. */
    public static double tiltSpeedFor(
            double pitchDeltaDeg, Context c) {
        return tiltSensorSpeedItemsPerSec(
                tiltRangeScaledDelta(pitchDeltaDeg,
                        tiltRangeDeg(c)))
                * gyroSensitivity(c);
    }

    /**
     * Left/right perspective is inherent (3.205, Tim):
     * no separate gyro-tilt toggle duplicating the
     * one tilt-rotation setting. Always on; a stored
     * ring_gyro_tilt_3d=false from older builds no
     * longer disables perspective with no way back.
     */
    public static boolean gyroTiltEnabled(Context c) {
        return true;
    }

    /** Pure: scale tilt rotation speed (items/sec). */
    public static double scaleGyroSpeed(double speed,
                                        double sensitivity) {
        if (!Double.isFinite(speed)) return 0.0;
        double sens = Double.isFinite(sensitivity)
                ? Math.max(0.25, Math.min(20.0, sensitivity))
                : 1.0;
        return speed * sens;
    }

    /** Smali hook from TiltRing.Controller. */
    public static double scaleGyroSpeed(double speed,
                                        Context c) {
        try {
            return scaleGyroSpeed(speed,
                    gyroSensitivity(c));
        } catch (Throwable t) {
            return speed;
        }
    }

    // ---- absolute tilt rotation (3.193, Tim) ----
    // Rotation is scaled across the tilt angle:
    // ring rotation maps the ABSOLUTE tilt angle
    // across the calibrated tilt range to at most
    // ONE full turn, clamped at both ends. Only a
    // single rotation, never continuous spinning:
    // holding a tilt settles at its mapped position
    // and stops; returning toward neutral rotates
    // back. (Supersedes tilt-speed spinning, where
    // holding a tilt rotated forever.)

    /**
     * Turns from neutral for an absolute tilt delta:
     * delta across the full calibrated range maps
     * to one turn total (-0.5 turn at one end,
     * +0.5 at the other), clamped. Deadzone at
     * neutral. Pure, harness-tested.
     */
    public static double tiltRotationTurns(
            double tiltDeltaDeg, double rangeDeg,
            double deadzoneDeg) {
        if (!Double.isFinite(tiltDeltaDeg)) return 0.0;
        double range = Double.isFinite(rangeDeg)
                && rangeDeg >= 8.0 ? rangeDeg : 40.0;
        double dz = Double.isFinite(deadzoneDeg)
                ? Math.max(0.0, Math.min(range * 0.25,
                        deadzoneDeg)) : 0.0;
        double d = tiltDeltaDeg;
        if (Math.abs(d) <= dz) return 0.0;
        d -= Math.signum(d) * dz;
        double turns = d / (range - 2.0 * dz);
        return Math.max(-0.5, Math.min(0.5, turns));
    }

    /** Items from neutral (one turn = itemCount). */
    public static double tiltRotationItems(
            double tiltDeltaDeg, double rangeDeg,
            double deadzoneDeg, int itemCount) {
        if (itemCount <= 0) return 0.0;
        return tiltRotationTurns(tiltDeltaDeg,
                rangeDeg, deadzoneDeg) * itemCount;
    }

    /**
     * Tracker converting absolute tilt position to
     * the speed (turns/sec) the existing TiltRing
     * pipeline integrates. Proportional approach
     * with a speed cap and exact settle at the
     * mapped position: total rotation from neutral
     * can never exceed half a turn either way, and
     * holding still at any tilt ends at speed 0.
     * Pure, harness-tested.
     */
    public static final class TiltRotationTracker {
        public static final double MAX_TURNS_PER_SEC =
                1.2;
        double currentTurns;
        double targetTurns;

        public void reset() {
            currentTurns = 0.0;
            targetTurns = 0.0;
        }

        public double currentTurns() {
            return currentTurns;
        }

        public double targetTurns() {
            return targetTurns;
        }

        /** Speed in turns/sec toward mapped position. */
        public double onSample(double tiltDeltaDeg,
                double rangeDeg, double deadzoneDeg,
                double dtSec) {
            targetTurns = tiltRotationTurns(
                    tiltDeltaDeg, rangeDeg, deadzoneDeg);
            double dt = Double.isFinite(dtSec)
                    ? Math.max(0.001,
                            Math.min(0.1, dtSec))
                    : 0.016;
            double error = targetTurns - currentTurns;
            if (Math.abs(error) < 0.002) {
                currentTurns = targetTurns;
                return 0.0;
            }
            // Smooth approach (tau ~160ms), capped.
            double speed = error / 0.16;
            speed = Math.max(-MAX_TURNS_PER_SEC,
                    Math.min(MAX_TURNS_PER_SEC, speed));
            currentTurns += speed * dt;
            // Never overshoot the mapped position.
            if ((error > 0 && currentTurns > targetTurns)
                    || (error < 0
                            && currentTurns
                                    < targetTurns)) {
                currentTurns = targetTurns;
            }
            currentTurns = Math.max(-0.5,
                    Math.min(0.5, currentTurns));
            return speed;
        }
    }

    private static final TiltRotationTracker
            TILT_ROTATION = new TiltRotationTracker();

    /** Reset absolute tilt rotation (ring
     * open only, 3.258: baseline set once --
     * menu change must not recapture it or
     * restart rotation through items). */
    public static void resetTiltRotation() {
        synchronized (TILT_ROTATION) {
            TILT_ROTATION.reset();
        }
        tiltSpeedSmoothed = 0.0;
        tiltIntegratedItems258 = 0.0;
        tiltBaselineArmed258 = false;
        tiltArmWaitSec284 = 0.0;
        tiltCalibStart284 = -1;
        tiltCalibCap284 = false;
        TILT_MOTION_261.reset();
    }

    // ---- baseline-once bounded tilt (3.258) ----
    // Tim: set baseline once, stop tilting /
    // rotating through items. The 3.211 speed
    // model rotated FOREVER while pitch sat
    // past the 4deg deadzone, and TiltRing
    // recalibrated its neutral on every
    // pause/resume (touch up) over 100ms --
    // captured mid-motion, so at rest the
    // delta sat past deadzone and the ring
    // cycled through items by itself. Now:
    // neutral is captured once per ring open
    // (TiltRing resume/start-while-running no
    // longer recalibrate, capture window
    // 600ms), rotation must first be seen at
    // the baseline (rearm), and tilt maps to
    // a BOUNDED item offset from baseline --
    // holding a tilt settles at its mapped
    // position and stops; returning to
    // baseline rotates back and stops.
    private static double tiltIntegratedItems258;
    private static boolean tiltBaselineArmed258;
    private static double tiltArmWaitSec284;

    /** Pure: bounded item offset from the
     * tilt baseline for a pitch delta.
     * Scaled delta (tilt range + rotation
     * sensitivity, as tiltSpeedFor) past the
     * 4deg deadzone maps 3 scaled degrees
     * per item, capped +-12 items. */
    public static double tiltTargetItems258(
            double tiltDeltaDeg, int rangeDeg,
            int sensPct) {
        if (!Double.isFinite(tiltDeltaDeg)) {
            return 0.0;
        }
        double sens = sensPct > 0
                ? Math.max(0.25,
                        Math.min(4.0,
                                sensPct / 100.0))
                : 1.0;
        double scaled = tiltRangeScaledDelta(
                tiltDeltaDeg, rangeDeg) * sens;
        double over = Math.abs(scaled) - 4.0;
        if (over <= 0.0) return 0.0;
        double items = over / 3.0;
        if (scaled < 0) items = -items;
        return Math.max(-12.0,
                Math.min(12.0, items));
    }

    /** Pure: at the tilt baseline (inside
     * the scaled deadzone)? Rearm gate. */
    public static boolean tiltAtBaseline258(
            double tiltDeltaDeg, int rangeDeg,
            int sensPct) {
        return tiltTargetItems258(tiltDeltaDeg,
                rangeDeg, sensPct) == 0.0;
    }

    /** Marker: tilt-baseline-once-3.258 */
    public static String tiltBaselineMarker() {
        return "tilt-baseline-once-3.258";
    }

    /**
     * Calibrated tilt range in degrees: signed
     * ground->head pitch range from calibration
     * reps when present, else twice the one-sided
     * tilt extreme, else 40 degrees default.
     * Gyro sensitivity scales the range inversely
     * (higher sensitivity = less tilt per turn).
     */
    public static double calibratedTiltRangeDeg(
            Context c) {
        double range = 40.0;
        try {
            if (c != null) {
                SharedPreferences p =
                        c.getSharedPreferences(PREFS,
                                Context.MODE_PRIVATE);
                float pitchRange = Math.abs(p.getFloat(
                        KEY_CAL_PITCH_RANGE, 0f));
                float extreme = p.getFloat(
                        KEY_CAL_TILT_DEG, 0f);
                if (pitchRange >= 8f) {
                    range = pitchRange;
                } else if (extreme >= 5f) {
                    range = extreme * 2.0;
                }
                double sens = gyroSensitivity(c);
                if (sens > 0) range /= sens;
            }
        } catch (Throwable ignored) {
        }
        return Math.max(8.0, Math.min(160.0, range));
    }

    /**
     * Smali hook from TiltRing.Controller (3.193,
     * replaces tiltSpeedItemsPerSec+scaleGyroSpeed):
     * absolute tilt delta + dt -> speed in TURNS/sec
     * toward the mapped single-turn position.
     * CircleMenuView.onTilt hook converts turns to
     * items with the live item count.
     */
    /**
     * Original tilt-sensor rotation speed (3.211,
     * Tim: rotation worked better with the tilt
     * sensor): RingMath.tiltSpeedItemsPerSec as
     * shipped in 3.147 -- gravity/accelerometer
     * pitch delta past a 4-degree deadzone maps
     * to items/sec, quadratic, capped 14. The
     * 3.193 absolute single-turn tracker scaled
     * across the calibrated ground->head pitch
     * range made rotation weak/unresponsive.
     * TiltRing.Controller already low-passes the
     * gravity vector (tau 90/160ms) and smooths
     * this speed (tau 100ms). Pure.
     */
    public static double tiltSensorSpeedItemsPerSec(
            double tiltDeltaDeg) {
        if (!Double.isFinite(tiltDeltaDeg)) return 0.0;
        double over = Math.abs(tiltDeltaDeg) - 4.0;
        if (over <= 0.0) return 0.0;
        double speed = Math.min(14.0,
                0.55 * over + 0.012 * over * over);
        return tiltDeltaDeg < 0 ? -speed : speed;
    }

    /**
     * Smali hook from TiltRing.Controller: now
     * returns tilt-sensor speed in ITEMS/sec
     * (3.211); CircleMenuView.onTilt no longer
     * converts turns->items. Name kept so the
     * existing smali hook descriptor is unchanged.
     */
    private static double tiltSpeedSmoothed;

    /** Pure 3.333 (Tim): continuous tilt
     * rotation -- tilt one way moves up,
     * the other way moves down, no stopping
     * points. Speed grows smoothly from a
     * tiny 1.2deg jitter deadzone with the
     * scaled tilt (tilt range + rotation
     * sensitivity), capped only for safety.
     * No bounded target, no settle plateau,
     * no arm gate. Neutral = stop. */
    public static double
            tiltContinuousSpeed333(
                    double tiltDeltaDeg,
                    int rangeDeg, int sensPct) {
        if (!Double.isFinite(tiltDeltaDeg)) {
            return 0.0;
        }
        double sens = sensPct > 0
                ? Math.max(0.25,
                        Math.min(4.0,
                                sensPct / 100.0))
                : 1.0;
        double scaled = tiltRangeScaledDelta(
                tiltDeltaDeg, rangeDeg) * sens;
        double over = Math.abs(scaled) - 1.2;
        if (over <= 0.0) return 0.0;
        double speed = Math.min(16.0,
                0.35 * over
                        + 0.02 * over * over);
        return scaled < 0 ? -speed : speed;
    }

    /** Marker: tilt-continuous-3.333 */
    public static String
            tiltContinuous333Marker() {
        return "tilt-continuous-3.333";
    }

    public static double tiltAbsoluteSpeed(
            double tiltDeltaDeg, double dtSec,
            Context c) {
        // 3.258 baseline-once bounded tilt
        // (see tiltTargetItems258): rearm at
        // the baseline first, then move toward
        // the mapped item offset and STOP --
        // holding a tilt no longer rotates
        // through items forever. Speed cap
        // keeps the familiar tiltSpeedFor feel.
        double dt = Double.isFinite(dtSec)
                ? Math.max(0.001,
                        Math.min(0.1, dtSec))
                : 0.016;
        int range = tiltRangeDeg(c);
        int sens = rotationSensitivityPct(c);
        // 3.297 camera slider-only: tilt
        // never rotates camera modes. Sync
        // integrated offset to target so
        // leaving camera does not jump.
        if (cameraMenuActive297
                || LocationMenu305
                        .active305()) {
            // Camera + Location submenu:
            // up/down tilt never rotates
            // options (slider + volume
            // down only; Location tilt
            // left/right zooms the map).
            tiltIntegratedItems258 =
                    tiltTargetItems258(
                            tiltDeltaDeg, range,
                            sens);
            tiltSpeedSmoothed = 0.0;
            return 0.0;
        }
        // 3.333 (Tim): continuous tilt
        // rotation both directions, no
        // stopping points / dead zones /
        // clamp plateaus. Baseline is the
        // neutral pitch captured at ring
        // open (TiltRing); tilt up moves
        // one way, tilt down the other,
        // holding the tilt keeps moving,
        // returning to neutral stops.
        tiltCalibStart284 = -1;
        tiltCalibCap284 = false;
        tiltBaselineArmed258 = true;
        double speed =
                tiltContinuousSpeed333(
                        tiltDeltaDeg, range,
                        sens);
        tiltIntegratedItems258 += speed * dt;
        tiltSpeedSmoothed = speed;
        return speed;
    }

    /**
     * Smali hook at CircleMenuView.onTilt entry:
     * turns/sec -> items/sec for this ring, so one
     * full turn across the calibrated tilt range
     * is exactly itemCount items, clamped ends.
     */
    public static double tiltTurnsToItems(View view,
                                          double turnsPerSec) {
        try {
            if (!Double.isFinite(turnsPerSec)
                    || turnsPerSec == 0.0) {
                return 0.0;
            }
            int count = 0;
            try {
                java.lang.reflect.Method m = view
                        .getClass().getDeclaredMethod(
                                "itemCount");
                m.setAccessible(true);
                Object r = m.invoke(view);
                if (r instanceof Number) {
                    count = ((Number) r).intValue();
                }
            } catch (Throwable ignored) {
            }
            return count > 0 ? turnsPerSec * count : 0.0;
        } catch (Throwable t) {
            return 0.0;
        }
    }

    /** Ring zoom animation: default ON (3.173, Tim). */
    public static boolean animationEnabled(Context c) {
        try {
            return c == null || c.getSharedPreferences(
                    PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_ANIMATION, true);
        } catch (Throwable t) {
            return true;
        }
    }

    public static boolean pressureInverted(Context c) {
        // 3.206: invert setting removed; pull closer
        // (pressure falls) always enters, push away
        // always backs, per calibration model.
        return false;
    }

    /** Ring haptics: default OFF (3.181, Tim). */
    public static boolean hapticsEnabled(Context c) {
        try {
            return c != null && c.getSharedPreferences(
                    PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_HAPTICS, false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean calibrated(Context c) {
        try {
            return c != null && c.getSharedPreferences(
                    PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_CALIBRATED, false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Pure calibration math (3.181 wizard, harness). */
    public static final class Calibration {
        public final int pressureSensitivityPct;
        public final float thresholdHpa;
        public final float rearmHpa;
        public final float deadzoneHpa;
        public final float gainPerHpa;
        public final float smoothingTauMs;
        public final int gyroSensitivityPct;
        public final float tiltDeadzoneDeg;
        /** Full far->close arm range (3.183). */
        public final float armRangeHpa;
        /** hPa per item at default 3.5 items/range. */
        public final float hpaPerItem;
        Calibration(int p, float th, float re, float dz,
                    float gain, float tau, int gyro,
                    float tiltDz) {
            pressureSensitivityPct = p;
            thresholdHpa = th; rearmHpa = re;
            deadzoneHpa = dz; gainPerHpa = gain;
            smoothingTauMs = tau;
            gyroSensitivityPct = gyro;
            tiltDeadzoneDeg = tiltDz;
            armRangeHpa = 0f;
            hpaPerItem = 0f;
        }
        Calibration(int p, float th, float re, float dz,
                    float gain, float tau, int gyro,
                    float tiltDz, float armRange) {
            pressureSensitivityPct = p;
            thresholdHpa = th; rearmHpa = re;
            deadzoneHpa = dz; gainPerHpa = gain;
            smoothingTauMs = tau;
            gyroSensitivityPct = gyro;
            tiltDeadzoneDeg = tiltDz;
            armRangeHpa = armRange;
            hpaPerItem = RingZoom.hpaPerItem(armRange,
                    ITEMS_PER_ARM_DEFAULT);
        }
    }

    /**
     * From measured comfortable raise fall / lower rise
     * (hPa, positive), still-noise, tilt extreme (deg)
     * and gyro max (rad/s): threshold at 55% of the
     * smaller comfortable move (but above 3x noise),
     * deadzone above noise, gain so a comfortable move
     * reaches ~+/-45% ring scale, smoothing from noise.
     */
    public static Calibration calibrate(float raiseFallHpa,
            float lowerRiseHpa, float noiseHpa,
            float tiltExtremeDeg, float gyroMaxRadSec) {
        float move = Math.min(
                Math.abs(raiseFallHpa),
                Math.abs(lowerRiseHpa));
        if (!Float.isFinite(move) || move < 0.005f) {
            move = 0.06f;
        }
        float noise = Float.isFinite(noiseHpa)
                ? Math.max(0f, Math.min(0.05f, noiseHpa))
                : 0.002f;
        // 3.183: within the arm range pressure
        // traverses items; select/back only beyond it.
        float threshold = Math.max(
                armSelectThresholdHpa(move), noise * 3f);
        threshold = Math.max(0.002f,
                Math.min(0.5f, threshold));
        int sensPct = Math.round(
                PressureGate.THRESHOLD_HPA / threshold
                        * 100f);
        sensPct = Math.max(25, Math.min(10000, sensPct));
        float deadzone = Math.min(
                hpaPerItem(move, ITEMS_PER_ARM_DEFAULT)
                        * 0.5f,
                Math.max(noise * 1.5f, 0.001f));
        // Full ground->face range spans the whole
        // 60-160% scale range (1.0 of scale).
        float gain = 1.0f / move;
        float tau = noise > 0.008f ? 140f
                : noise > 0.003f ? 100f : 70f;
        float tilt = Float.isFinite(tiltExtremeDeg)
                ? Math.max(5f, Math.min(60f,
                        Math.abs(tiltExtremeDeg))) : 25f;
        // Gyro slider so comfortable tilt reaches full
        // visual tilt: angle = delta*0.6*sens = 35deg.
        int gyroPct = Math.round(
                MAX_TILT_DEG / (tilt * 0.6f) * 100f);
        if (Float.isFinite(gyroMaxRadSec)
                && gyroMaxRadSec > 0.2f) {
            // Fast rotators need less gain.
            gyroPct = Math.round(gyroPct
                    * Math.max(0.5f, Math.min(1.5f,
                            1.5f / gyroMaxRadSec)));
        }
        gyroPct = Math.max(25, Math.min(2000, gyroPct));
        return new Calibration(sensPct, threshold,
                hpaPerItem(move, ITEMS_PER_ARM_DEFAULT)
                        * 0.35f,
                deadzone, gain, tau,
                gyroPct, Math.max(1f, tilt * 0.12f),
                move);
    }

    /** Min usable ground->head delta hPa
     *  (3.182; 3.305 Tim bands: 0.05, below
     *  this a band is under 0.01 hPa and the
     *  capture is rejected with retry
     *  guidance instead of saved). */
    public static final float MIN_CAL_DELTA_HPA =
            MIN_CAL_RANGE_305_HPA;


    /**
     * Multi-rep calibration profile (3.184, Tim):
     * 3 slow ground->face raises; average range /
     * noise / raise duration with outlier rejection
     * (rep deviating from median by more than
     * max(0.03 hPa, 50% of median) is dropped, at
     * least the 2 closest reps are kept). Pure.
     * Returns {avgRange, avgNoise, avgDurationMs,
     * keptCount} or null if no valid rep.
     */
    public static float[] repProfile(float[] ranges,
            float[] noises, float[] durationsMs) {
        if (ranges == null || ranges.length == 0) {
            return null;
        }
        int n = ranges.length;
        float[] sorted = ranges.clone();
        java.util.Arrays.sort(sorted);
        float median = n % 2 == 1
                ? sorted[n / 2]
                : (sorted[n / 2 - 1] + sorted[n / 2])
                        / 2f;
        float tol = Math.max(0.03f,
                Math.abs(median) * 0.5f);
        boolean[] keep = new boolean[n];
        int kept = 0;
        for (int i = 0; i < n; i++) {
            if (Float.isFinite(ranges[i])
                    && ranges[i] > 0f
                    && Math.abs(ranges[i] - median)
                            <= tol) {
                keep[i] = true;
                kept++;
            }
        }
        if (kept < Math.min(2, n)) {
            // Keep the 2 closest to median.
            keep = new boolean[n];
            kept = 0;
            for (int k = 0; k < Math.min(2, n); k++) {
                int best = -1;
                float bestDev = Float.MAX_VALUE;
                for (int i = 0; i < n; i++) {
                    if (keep[i]
                            || !Float.isFinite(ranges[i])
                            || ranges[i] <= 0f) continue;
                    float dev = Math.abs(
                            ranges[i] - median);
                    if (dev < bestDev) {
                        bestDev = dev;
                        best = i;
                    }
                }
                if (best >= 0) {
                    keep[best] = true;
                    kept++;
                }
            }
        }
        if (kept == 0) return null;
        double rangeSum = 0, noiseSum = 0, durSum = 0;
        int noiseN = 0, durN = 0;
        for (int i = 0; i < n; i++) {
            if (!keep[i]) continue;
            rangeSum += ranges[i];
            if (noises != null && i < noises.length
                    && Float.isFinite(noises[i])
                    && noises[i] >= 0f) {
                noiseSum += noises[i];
                noiseN++;
            }
            if (durationsMs != null
                    && i < durationsMs.length
                    && Float.isFinite(durationsMs[i])
                    && durationsMs[i] > 0f) {
                durSum += durationsMs[i];
                durN++;
            }
        }
        return new float[]{(float) (rangeSum / kept),
                noiseN > 0
                        ? (float) (noiseSum / noiseN)
                        : 0.0005f,
                durN > 0 ? (float) (durSum / durN) : 0f,
                kept};
    }

    /** Pure: far (low/far, higher hPa) to close-to-face
     * delta usable for calibration? */
    public static boolean validCalibrationDelta(
            float farHpa, float faceHpa) {
        return Float.isFinite(farHpa)
                && Float.isFinite(faceHpa)
                && (farHpa - faceHpa)
                        >= MIN_CAL_DELTA_HPA;
    }

    /** Pure: pitch (up/down only) extreme magnitude. */
    public static float pitchExtremeDeg(float upDeg,
                                        float downDeg) {
        float e = Math.max(Math.abs(upDeg),
                Math.abs(downDeg));
        return Float.isFinite(e) ? e : 0f;
    }

    /** Calibration values for Rescue report (3.186). */
    public static String calibrationStatusLine(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences(
                    PREFS, Context.MODE_PRIVATE);
            return "Calibration: calibrated="
                    + p.getBoolean(KEY_CALIBRATED, false)
                    + " armRangeHpa=" + armRangeHpa(c)
                    + " deltaHpa=" + p.getFloat(
                            KEY_CAL_SELECT_HPA, 0f)
                    + " noiseHpa=" + p.getFloat(
                            KEY_CAL_NOISE_HPA, 0f)
                    + " reps=" + p.getInt(KEY_CAL_REPS, 0)
                    + " pitchRangeDeg=" + p.getFloat(
                            KEY_CAL_PITCH_RANGE, 0f)
                    + " proxFarCm=" + p.getFloat(
                            KEY_CAL_PROX_FAR_CM, 0f)
                    + " proxFaceCm=" + p.getFloat(
                            KEY_CAL_PROX_FACE_CM, 0f)
                    + " weights=" + p.getFloat(
                            KEY_CAL_W_PRESSURE, 0f) + "/"
                    + p.getFloat(KEY_CAL_W_TILT, 0f) + "/"
                    + p.getFloat(KEY_CAL_W_PROX, 0f)
                    + " sensor=" + p.getString(
                            KEY_CAL_SENSOR_NAME, "?")
                    + " resolutionHpa=" + p.getFloat(
                            KEY_CAL_RESOLUTION_HPA, 0f)
                    + " quantumHpa=" + p.getFloat(
                            KEY_CAL_QUANTUM_HPA, 0f)
                    + " sigmaHpa=" + p.getFloat(
                            KEY_CAL_SIGMA_HPA, 0f)
                    + " rateHz=" + p.getFloat(
                            KEY_CAL_RATE_HZ, 0f)
                    + " measuredStepHpa=" + p.getFloat(
                            KEY_CAL_STEP_HPA, 0f)
                    + " depthStepHpa=" + depthStepHpa(c)
                    + " pressureSensitivityX="
                    + pressureSensitivityX(c)
                    + " effectiveStepHpa="
                    + effectiveDepthStepHpa(c)
                    + " scaledStepHpa=" + p.getFloat(
                            KEY_CAL_SCALED_STEP_HPA, 0f)
                    + " scaledRangeHpa=" + p.getFloat(
                            KEY_CAL_SCALED_RANGE_HPA, 0f)
                    + " itemsPerArmRange="
                    + itemsPerArmRange(c)
                    + "\nDepth sensors: "
                    + DepthSensors348.diagnostics(c)
                    + " timing direct364 instant"
                    + " no-sustain/no-baseline"
                    + " baselineAppEnter=1000ms/50%"
                    + " baselineAppExitOpen=1000ms/25%"
                    + " " + baselineBackMarker351();
        } catch (Throwable t) {
            return "Calibration: status failed " + t;
        }
    }

    /** Apply saved calibration to fresh gate/continuous. */
    static void applyCalibration(Context c,
            PressureGate gate, ContinuousPressure cont) {
        try {
            if (c == null || !calibrated(c)) return;
            SharedPreferences p = c.getSharedPreferences(
                    PREFS, Context.MODE_PRIVATE);
            float raise = p.getFloat(KEY_CAL_SELECT_HPA, 0f);
            float lower = p.getFloat(KEY_CAL_BACK_HPA, 0f);
            float noise = p.getFloat(KEY_CAL_NOISE_HPA, 0f);
            float tilt = p.getFloat(KEY_CAL_TILT_DEG, 0f);
            float gyro = p.getFloat(KEY_CAL_GYRO_MAX, 0f);
            Calibration cal = calibrate(raise, lower,
                    noise, tilt, gyro);
            float mult = pressureSensitivity(c);
            if (gate != null) {
                gate.customThreshold =
                        cal.thresholdHpa / mult;
                gate.customRearm = hpaPerItem(
                        cal.armRangeHpa,
                        itemsPerArmRange(c)) * 0.35f
                        / mult;
                gate.smoothingTauMs = Math.max(
                        cal.smoothingTauMs,
                        smoothingTauForStep(
                                effectiveDepthStepHpa(c)));
            }
            if (cont != null) {
                cont.gainPerHpa = cal.gainPerHpa * mult;
                cont.deadzoneHpa =
                        cal.deadzoneHpa / mult;
                cont.sensorTauMs = cal.smoothingTauMs;
                cont.scaleTauMs = cal.smoothingTauMs + 20f;
            }
        } catch (Throwable ignored) {
        }
    }

    static float tiltDeadzone(Context c) {
        try {
            if (!calibrated(c)) return 0f;
            float tilt = c.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .getFloat(KEY_CAL_TILT_DEG, 0f);
            return calibrate(0.06f, 0.06f, 0f, tilt, 0f)
                    .tiltDeadzoneDeg;
        } catch (Throwable t) {
            return 0f;
        }
    }

    private static void putBool(Context c, String key,
                                boolean value) {
        try {
            SharedPreferences.Editor e =
                    c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE).edit();
            e.putBoolean(key, value).apply();
        } catch (Throwable ignored) {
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

    private static long durationFor(Context c) {
        if (!animationEnabled(c)) return 0L;
        try {
            float scale = Settings.Global.getFloat(
                    c.getContentResolver(),
                    "animator_duration_scale", 1.0f);
            if (!(scale > 0f)) return 0L;
            long base = MotionDebug.get(
                    "animDurationMs");
            if (base <= 0) return 0L;
            long d = Math.round(base
                    * Math.min(scale, 2f));
            return Math.max(0L, Math.min(2000L, d));
        } catch (Throwable t) {
            return DURATION_MS;
        }
    }

    // ---- reflection helpers (CircleMenuView privates) ----
    // 3.255 (Tim: make the ring hologram filters
    // more efficient): these run many times per
    // frame in the draw path and used to do a
    // getDeclaredField/getDeclaredMethod lookup
    // (string scan of the class) on EVERY call.
    // Cache the resolved Field/Method per
    // class+name; the per-frame cost is now just
    // the reflective get/invoke itself.
    // 3.283: two-level cache -- the old
    // cls.getName() + '#' + name key allocated a
    // fresh string on every reflective read,
    // many times per frame/sensor event.
    private static final java.util.concurrent
            .ConcurrentHashMap<Class<?>,
            java.util.concurrent.ConcurrentHashMap<
                    String, Field>>
            FIELD_CACHE = new java.util.concurrent
                    .ConcurrentHashMap<>();
    private static final java.util.concurrent
            .ConcurrentHashMap<Class<?>,
            java.util.concurrent.ConcurrentHashMap<
                    String, Method>>
            METHOD_CACHE = new java.util.concurrent
                    .ConcurrentHashMap<>();

    static Field cachedField(Class<?> cls,
                             String name)
            throws Exception {
        java.util.concurrent.ConcurrentHashMap<
                String, Field> byName =
                FIELD_CACHE.get(cls);
        if (byName == null) {
            byName = new java.util.concurrent
                    .ConcurrentHashMap<>();
            java.util.concurrent.ConcurrentHashMap<
                    String, Field> prev =
                    FIELD_CACHE.putIfAbsent(cls,
                            byName);
            if (prev != null) byName = prev;
        }
        Field f = byName.get(name);
        if (f == null) {
            f = cls.getDeclaredField(name);
            f.setAccessible(true);
            byName.put(name, f);
        }
        return f;
    }

    static Method cachedMethod(Class<?> cls,
                               String name)
            throws Exception {
        java.util.concurrent.ConcurrentHashMap<
                String, Method> byName =
                METHOD_CACHE.get(cls);
        if (byName == null) {
            byName = new java.util.concurrent
                    .ConcurrentHashMap<>();
            java.util.concurrent.ConcurrentHashMap<
                    String, Method> prev =
                    METHOD_CACHE.putIfAbsent(cls,
                            byName);
            if (prev != null) byName = prev;
        }
        Method m = byName.get(name);
        if (m == null) {
            m = cls.getDeclaredMethod(name);
            m.setAccessible(true);
            byName.put(name, m);
        }
        return m;
    }

    /** Marker: holo-efficient-3.255 */
    public static String holoEfficientMarker() {
        return "holo-efficient-3.255";
    }

    private static float floatField(Object o, String name,
                                    float fallback) {
        try {
            return cachedField(o.getClass(), name)
                    .getFloat(o);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static int intField(Object o, String name,
                                int fallback) {
        try {
            return cachedField(o.getClass(), name)
                    .getInt(o);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static boolean boolField(Object o, String name) {
        try {
            return cachedField(o.getClass(), name)
                    .getBoolean(o);
        } catch (Throwable t) {
            return false;
        }
    }

    private static float callFloat(Object o, String name,
                                   float fallback) {
        try {
            Object r = cachedMethod(o.getClass(), name)
                    .invoke(o);
            return r instanceof Number
                    ? ((Number) r).floatValue() : fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }

    /**
     * Current centring params {dx, dy, blend, cx, cy, rx}
     * for this view at pressure scale pScale, or null when
     * centring does not apply. Search ring centres since
     * 3.196. Never throws.
     */
    private static float[] computeCenter(View view,
                                         float pScale) {
        try {
            if (view == null || view.getWidth() <= 0
                    || view.getHeight() <= 0) return null;
            // 3.196: search ring (parent 14) centres
            // too -- Tim screenshot: huge front puck
            // off the right edge, label left behind.
            // 3.245: walkie centres too (Tim
            // screenshot: selected channel puck far
            // right at 205% ring size; it was
            // excluded here). The LCD is drawn
            // outside the ring transform in
            // drawMenu (smali), so it stays dead
            // centre of the screen while the
            // selected channel puck centres too.
            float blend = centerBlend(
                    RingScale.percent(view.getContext()),
                    pScale);
            if (blend <= 0.001f) return null;
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f);
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f);
            float rx = callFloat(view, "platformRx", 0f);
            // 3.283: same centerOffset math into
            // reused scratch (callers read it
            // immediately, never retain it).
            float[] out = state(view).centerScratch;
            float sc = Float.isFinite(pScale)
                    && pScale > 0f ? pScale : 1f;
            float dx = (view.getWidth() / 2f
                    - (cx + rx * sc)) * blend;
            // 3.372: centre in the wheel
            // area above slider/search, not
            // full height/2 (that pushed the
            // ring + Location disc over the
            // slider/search, Tim screenshot).
            float reserve372 = callFloat(view,
                    "bottomSpinStripHeight",
                    168f * view.getResources()
                            .getDisplayMetrics()
                            .density);
            float wheelCy372 = Math.max(0f,
                    (view.getHeight()
                            - reserve372) / 2f);
            float dy = (wheelCy372 - cy)
                    * blend;
            out[0] = Float.isFinite(dx) ? dx : 0f;
            out[1] = Float.isFinite(dy) ? dy : 0f;
            out[2] = blend;
            out[3] = cx;
            out[4] = cy;
            out[5] = rx;
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Pressure scale as beforeDraw sees it. */
    private static float currentPScale(State s) {
        float pScale = s == null ? 1f : s.pressureScale;
        if (!Float.isFinite(pScale)
                || (s != null && isCalibrating(
                        s.calibrateUntilMs,
                        SystemClock.uptimeMillis()))) {
            pScale = 1f;
        }
        return Math.max(ContinuousPressure.MIN_SCALE,
                Math.min(ContinuousPressure.MAX_SCALE,
                        pScale));
    }

    /**
     * Smali hook: CircleMenuView.hitCenter entry.
     * Returns -1 = use original, else 0/1 for the
     * transformed hub/label position, so tapping the
     * centred selected icon chooses it instead of
     * triggering centre/back.
     */
    public static int centeredHitCenter(View view,
                                        float x, float y) {
        try {
            State s = STATES.get(view);
            float pScale = currentPScale(s);
            float[] c = computeCenter(view, pScale);
            if (c == null) return -1;
            float hubX = c[0] + c[3];
            float hubY = c[1] + c[4];
            float density = view.getResources()
                    .getDisplayMetrics().density;
            float labelHalfW = Math.min(
                    view.getWidth() * 0.58f,
                    210f * density) / 2f;
            float labelHalfH = 58f * density / 2f;
            float labelCx = hubX
                    - floatField(view, "LABEL_LEFT_PX", 100f);
            boolean inLabel = Math.abs(x - labelCx)
                    <= labelHalfW * pScale
                    && Math.abs(y - hubY)
                    <= labelHalfH * pScale;
            float dist = (float) Math.hypot(
                    x - hubX, y - hubY);
            return (inLabel
                    || dist < 40f * density * pScale)
                    ? 1 : 0;
        } catch (Throwable t) {
            return -1;
        }
    }

    /**
     * Smali hook: CircleMenuView.insideWheel entry.
     * Tri-state like centeredHitCenter; ellipse centre
     * and radii follow the centring transform.
     */
    public static int centeredInsideWheel(View view,
                                          float x, float y) {
        try {
            State s = STATES.get(view);
            float pScale = currentPScale(s);
            float[] c = computeCenter(view, pScale);
            if (c == null) return -1;
            float puck = callFloat(view, "puckSize", 0f);
            float rx = (c[5] + puck * 0.5f) * pScale;
            float ry = (callFloat(view, "platformRy", 0f)
                    + puck * 0.6f) * pScale;
            if (rx <= 0f || ry <= 0f) return -1;
            float ex = (x - (c[0] + c[3])) / rx;
            float ey = (y - (c[1] + c[4])) / ry;
            return ex * ex + ey * ey <= 1.15f ? 1 : 0;
        } catch (Throwable t) {
            return -1;
        }
    }

    /**
     * Transform recorded hit rects by the same
     * centre+scale+shift matrix the ring was drawn
     * with, so taps land on the drawn icons (3.189).
     * Tilt is visual-only and not inverted here, as
     * before. Idempotent per frame via hitsTransformed.
     */
    private static void transformHits(View view, State s) {
        try {
            if (s.hitsTransformed) return;
            s.hitsTransformed = true;
            if (!s.centerActive
                    && Math.abs(s.centerScale - 1f)
                            < 0.0005f
                    && s.centerShiftX == 0f
                    && s.centerShiftY == 0f) {
                return;
            }
            for (String name : new String[]{
                    "hits", "dividerHits"}) {
                Field hf = view.getClass()
                        .getDeclaredField(name);
                hf.setAccessible(true);
                List<?> hits = (List<?>) hf.get(view);
                if (hits == null) continue;
                for (Object hit : hits) {
                    if (hit == null) continue;
                    Field rf = hit.getClass()
                            .getDeclaredField("rect");
                    rf.setAccessible(true);
                    RectF r = (RectF) rf.get(hit);
                    if (r == null || r.isEmpty()) continue;
                    float[] tl = centerTransformPoint(
                            r.left, r.top, s.centerCx,
                            s.centerCy, s.centerScale,
                            s.centerDx + s.centerShiftX,
                            s.centerDy + s.centerShiftY);
                    float[] br = centerTransformPoint(
                            r.right, r.bottom, s.centerCx,
                            s.centerCy, s.centerScale,
                            s.centerDx + s.centerShiftX,
                            s.centerDy + s.centerShiftY);
                    r.set(Math.min(tl[0], br[0]),
                            Math.min(tl[1], br[1]),
                            Math.max(tl[0], br[0]),
                            Math.max(tl[1], br[1]));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Icon centre for a main-ring index, else front puck. */
    private static float[] pivotFor(View view, int index) {
        float cx = floatField(view, "cx",
                view.getWidth() / 2f);
        float cy = floatField(view, "cy",
                view.getHeight() / 2f);
        try {
            Field hf = view.getClass()
                    .getDeclaredField("hits");
            hf.setAccessible(true);
            List<?> hits = (List<?>) hf.get(view);
            if (hits != null) {
                for (Object hit : hits) {
                    if (hit == null) continue;
                    if (intField(hit, "index", -1) != index) {
                        continue;
                    }
                    Field rf = hit.getClass()
                            .getDeclaredField("rect");
                    rf.setAccessible(true);
                    RectF rect = (RectF) rf.get(hit);
                    if (rect != null && rect.width() > 0) {
                        return new float[]{rect.centerX(),
                                rect.centerY()};
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        // Front puck sits at angle 0: cx + Rx, cy.
        float rx = callFloat(view, "platformRx", 0f);
        return new float[]{cx + rx, cy};
    }

    private static float[] frontPivot(View view) {
        int front = -1;
        try {
            Method m = view.getClass()
                    .getDeclaredMethod("frontIndex");
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof Number) {
                front = ((Number) r).intValue();
            }
        } catch (Throwable ignored) {
        }
        return pivotFor(view, front);
    }

    // ---- transition control (smali hooks) ----

    private static void begin(View view, int dir,
                              float pivotX, float pivotY) {
        try {
            if (view == null) return;
            long duration = durationFor(view.getContext());
            State s = state(view);
            if (duration <= 0) {
                s.animating = false;
                s.prerenderCaptured = false;
                return;
            }
            if (dir == DIR_ENTER) {
                s.prerenderCaptured = false;
                s.prerenderFailed = false;
            }
            s.prerenderActive = false;
            s.dir = dir;
            s.pivotX = pivotX;
            s.pivotY = pivotY;
            s.durationMs = duration;
            // Start clock on first drawn frame (3.181):
            // prerender capture / layout must not eat
            // the first chunk of the zoom (glitch jump).
            s.startMs = 0L;
            s.animating = true;
            view.postInvalidateOnAnimation();
        } catch (Throwable t) {
            recordFailure(view, "begin", t);
        }
    }

    /** Pure: still inside the recalibration window? */
    public static boolean isCalibrating(
            long calibrateUntilMs, long nowMs) {
        return calibrateUntilMs > nowMs;
    }

    /**
     * Recalibrate pressure baselines after navigation /
     * ring open: resets PressureGate + ContinuousPressure
     * and opens a ~600ms window during which no
     * select/back fires and pressure scale is held at 1.
     * Samples in the window rebuild both baselines at the
     * current pressure (gate/continuous calibrate over
     * the same window, see reset()). Safe when pressure
     * zoom is off or sensors have not started yet.
     */
    /**
     * Force a FRESH pressure zero (3.184, Tim: zero
     * out when the menu opens). Discards every old
     * baseline (depth + gate + continuous), depth=0,
     * scale=100%, and captures a ~600ms average from
     * the first pressure sample after open. Called
     * on every ring open (MainActivity + overlay
     * hosts share showInternal; messages has its own
     * activity open). Breadcrumb start + captured
     * value land in the Rescue report.
     */
    public static void forcePressureZero(View view) {
        try {
            if (view == null) return;
            State s = state(view);
            long now = SystemClock.uptimeMillis();
            s.zeroStartedMs = now;
            s.zeroBreadcrumbDone = false;
            // 3.236 (Tim): baseline set to 0
            // after 2 seconds entering each menu,
            // ring open included -- capture starts
            // at open+2s where the phone settles.
            // 3.279: calibrating ends at the
            // baseline due time; zeroing itself
            // blocks actions if capture runs to
            // the hard deadline. Was due+350ms,
            // which cleared enter candidates for
            // 350ms after the baseline landed.
            // 3.364 direct: anchor on first
            // sample, no calibrating window.
            s.calibrateUntilMs = now;
            s.pressureScale = 1f;
            s.displayScale = 1f;
            s.lastPressure = Float.NaN;
            s.submenuLevel = 0;
            s.lastAppsMode = -1;
            s.spinStackSize = 0;
            // 3.265: selection-still timer
            // starts at ring open.
            resetSelectionStill265();
            s.selectionSnapped265 = false;
            if (s.depthStepper != null) {
                s.depthStepper
                        .resetZeroForLevel(0);
            }
            if (s.gate != null) {
                s.gate.resetDelayed(0L, now);
            }
            if (s.continuous != null) {
                s.continuous.resetDelayed(0L, now);
            }
            s.fusedDepth = 0f;
            if (s.height != null) {
                s.height.resetMidpoint();
            }
            s.heightZeroDone = false;
            s.basePitch = Float.NaN;
            s.baseRoll = Float.NaN;
            // 3.230 (Tim): tilt-for-rotation
            // baseline is 0 when the ring opens
            // (and on menu change): no leftover
            // tilt/perspective/parallax from the
            // previous open carries in.
            s.tiltRollDeg = 0f;
            s.tiltPitchDeg = 0f;
            s.gyroRoll = 0f;
            s.gyroPitch = 0f;
            s.baseHeadingDeg = Float.NaN;
            s.holoParallaxX = 0f;
            s.holoParallaxY = 0f;
            s.stillness.reset();
            resetTiltRotation();
            s.leftTiltGate.reset();
            if (pressureEnabled(view.getContext())) {
                lastStatus = "pressure setting 0%"
                        + " baseline (main ring) — hold"
                        + " still; pull closer = forward,"
                        + " push away = back";
                StartupGuard.breadcrumb(
                        view.getContext(),
                        "pressure-baseline-3.236 "
                                + pressureBaselineMarker279()
                                + " ring-open level=0 pct=0"
                                + " delayMs="
                                + baselineDelayMs()
                                + " sensitivity="
                                + pressureSensitivityX(
                                        view.getContext()));
            }
            view.postInvalidateOnAnimation();
        } catch (Throwable t) {
            recordFailure(view, "forcePressureZero", t);
        }
    }

    /** True while the fresh zero is still capturing. */
    public static boolean isZeroing(View view) {
        try {
            State s = STATES.get(view);
            return s != null && s.depthStepper != null
                    && s.depthStepper.zeroing()
                    && pressureEnabled(view.getContext());
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Menu change (3.193, Tim): EVERY submenu enter
     * and back resets pressure to the 50% point
     * where the phone is now (supersedes 3.183
     * ring-open-only depth zero). Forward and back
     * are then each one short step away, with no
     * reaching toward ground/face extremes, and the
     * stepper rearms at the new midpoint so the
     * pull that entered cannot double-step. Tilt
     * pitch/roll baselines and stillness reset with
     * it so fused motion is centred too. Called by
     * onOpenSubRing / onOpenSubmenu / onGoBack hooks;
     * ring open uses forcePressureZero.
     */
    /** 3.390 (Tim: baseline not reset opening
     *  recents / digital-assistant button):
     *  explicit fresh baseline on EVERY recents
     *  road -- nav/accessibility/floating/power/
     *  app-exit all funnel showOpenAppsRing, All
     *  apps its sibling. Sensors ensured, level-1
     *  anchor recaptured from new samples, stale
     *  anchor/window cleared, watcher marked so
     *  it cannot re-reset late. */
    public static void recalibrateRecents390(
            View view, String road) {
        try {
            if (view == null) return;
            State s = state(view);
            if (!s.sensorsOn
                    || s.depthStepper == null) {
                startSensors(view, s);
            }
            s.lastAppsMode = 1;
            recalibratePressure(view, 1,
                    BASELINE_BACK_DELAY_351_MS,
                    "recents-390-" + road);
            StartupGuard.breadcrumb(
                    view.getContext(),
                    "recents-baseline-3.390 road="
                            + road + " level=1");
        } catch (Throwable t) {
            recordFailure(view,
                    "recalibrateRecents390", t);
        }
    }

    public static void recalibratePressure(View view) {
        recalibratePressure(view, -1);
    }

    /** 3.351: back/leaving road -- baseline
     *  capture due exactly 1000ms after the
     *  back, position -20% (destination
     *  level). Enter roads keep 1500ms. */
    public static void recalibratePressureBack351(
            View view) {
        recalibratePressure(view, -1,
                BASELINE_BACK_DELAY_351_MS,
                "back");
    }

    // 3.259: levelOverride >= 0 is the DESTINATION
    // level of a goBack that has not run yet (the
    // hook fires at goBack entry, while parent/
    // appsMode still describe the ring being
    // left -- Open apps -> main must capture the
    // main ring's 0% baseline, not Open's 20%).
    static void recalibratePressure(
            View view, int levelOverride) {
        recalibratePressure(view, levelOverride,
                baselineDelayMs(), "enter");
    }

    static void recalibratePressure(
            View view, int levelOverride,
            long delayMs, String road351) {
        try {
            if (view == null) return;
            State s = state(view);
            long now351 =
                    SystemClock.uptimeMillis();
            // 3.351: enter due entry+1500ms,
            // back/leaving due back+1000ms;
            // capture window ends at due.
            boolean direct364 = s.depthStepper
                    != null
                    && s.depthStepper.bandModel305();
            // 3.364: no baseline window on menu
            // change; level follows live %.
            s.calibrateUntilMs = direct364
                    ? now351 : now351 + delayMs;
            s.pressureScale = 1f;
            // 3.348 no jump: displayScale eases to
            // the new baseline scale in beforeDraw
            // instead of snapping to 1 on menu
            // change (enter +20% / back -20%).
            s.fusedDepth = 0f;
            if (s.height != null) {
                s.height.resetMidpoint();
            }
            s.heightZeroDone = false;
            s.zeroBreadcrumbDone = false;
            // 3.258 (Tim: set baseline once):
            // tilt/perspective baseline is set
            // ONCE at ring open (forcePressureZero)
            // and NOT recaptured on menu change --
            // recapturing mid-motion left a delta
            // past deadzone at rest and the ring
            // rotated through items by itself.
            // Pressure baseline still resets per
            // menu (3.236/3.246/3.249) below.
            s.stillness.reset();
            s.leftTiltGate.reset();
            // 3.265: selection-still timer
            // starts at menu change.
            resetSelectionStill265();
            s.selectionSnapped265 = false;
            // 3.246 (Tim): All/Open apps baseline
            // is 20% (level 1) however entered.
            // 3.259: a goBack destination level
            // (appsBackLevel259) wins over the
            // ring being left.
            s.submenuLevel = levelOverride >= 0
                    ? levelOverride
                    : baselineLevelForAppsMode(
                            intField(view, "parent",
                                    -1),
                            intField(view, "appsMode",
                                    0),
                            s.submenuLevel);
            if (s.depthStepper != null) {
                if (direct364) {
                    s.depthStepper.syncLevel364(
                            s.submenuLevel,
                            road351);
                } else {
                    s.depthStepper
                            .resetZeroForLevelDelayed(
                                    s.submenuLevel,
                                    delayMs, now351);
                }
            }
            // Gate + continuous baselines wait
            // the same road delay (capturing at
            // the entry position immediately made
            // zoom jump once the delay ended).
            long nowMs = now351;
            if (s.gate != null) {
                s.gate.resetDelayed(
                        direct364 ? 0L : delayMs,
                        nowMs);
            }
            if (s.continuous != null) {
                s.continuous.resetDelayed(
                        direct364 ? 0L : delayMs,
                        nowMs);
            }
            if (pressureEnabled(view.getContext())) {
                int pct = Math.round(
                        baselineFractionForLevel(
                                s.submenuLevel) * 100f);
                lastStatus = "pressure " + pct
                        + "% baseline reset (submenu"
                        + " level " + s.submenuLevel
                        + ") — pull closer = forward,"
                        + " push away = back";
                StartupGuard.breadcrumb(
                        view.getContext(),
                        "pressure-baseline-3.236 "
                                + pressureBaselineMarker279()
                                + " " + baselineBackMarker351()
                                + " menu-change road="
                                + road351
                                + " delayMs=" + delayMs
                                + " level="
                                + s.submenuLevel
                                + " pct=" + pct);
            }
            view.postInvalidateOnAnimation();
        } catch (Throwable t) {
            recordFailure(view, "recalibratePressure", t);
        }
    }

    /** Pure: mini-icon radius for the submenu
     *  outer ring around the parent puck. */
    public static float submenuMiniRadius(
            float puckPx, int count) {
        if (!(puckPx > 0f) || count <= 0) return 0f;
        float ringR = submenuRingRadius(puckPx,
                count);
        float byArc = (float) (Math.PI * ringR
                / Math.max(4, count));
        // 3.330: all items show (Walkie 50+
        // channels); mini radius follows arc
        // spacing, floor only for tiny pucks.
        return Math.max(5f, Math.min(puckPx * 0.22f,
                byArc * 0.96f));
    }

    /** Pure: outer-ring radius around parent. */
    public static float submenuRingRadius(
            float puckPx) {
        return submenuRingRadius(puckPx, 24);
    }

    /** 3.330: ring expands for large menus so
     *  every mini item fits without overlap:
     *  24 -> 0.85 puck, 51 -> ~1.07 puck,
     *  101 -> ~1.30 puck (capped). */
    public static float submenuRingRadius(
            float puckPx, int count) {
        if (!(puckPx > 0f)) return 0f;
        float extra = count <= 24 ? 0f
                : Math.min(0.45f,
                        (count - 24) * 0.008f);
        return puckPx * (0.85f + extra);
    }

    /** Marker: mini-all-items-3.330 */
    public static String miniAllItems330Marker() {
        return "mini-all-items-3.330";
    }

    /** Pure: outer-ring alpha -- faint preloaded
     *  at rest, solid as pressure zoom pulls
     *  toward entering the submenu. */
    /** Pure: outer-ring alpha by ring depth
     * (3.222, Tim: icons around main icons
     * don't fade further back). Front icon is
     * at angle 0 (rightmost, px=cx+rx), back
     * at angle PI, so depth follows cos(angle):
     * front 255 (opaque, selected), back 13
     * (95% transparent), fading smoothly
     * between. 3.219 used sin(angle), which
     * gave front AND back ~134 and varied
     * top-to-bottom instead of front-to-back,
     * so back outer rings never faded. */
    public static int outerRingAlpha(
            double angleRad) {
        if (!Double.isFinite(angleRad)) return 13;
        double depthF = (Math.cos(angleRad)
                + 1.0) / 2.0;
        return (int) Math.round(
                13.0 + 242.0 * depthF);
    }

    /** Pure: outer mini-ring visible only
     * on the main ring (parent -1); inside
     * a submenu only the current menu ring
     * is visible (3.223, Tim). */
    public static boolean outerRingVisible(
            int parentIdx) {
        return parentIdx < 0;
    }

    /** Pure: colour for the icons surrounding
     * a main icon (3.224, Tim: they should be
     * in the colour of the icon they surround).
     * The parent colour is its spectrum colour
     * spectrumColor(parentIndex, menuCount),
     * the same colour CircleMenuView strokes
     * the parent puck with; mini glyphs get it
     * by passing the PARENT index/count to
     * PageGlyphs (IconPacks recolours by
     * index/count), numbers/letters/guide
     * circle paint it directly, drawable app
     * icons are tinted with it. Alpha is
     * applied separately (outerRingAlpha), so
     * force opaque here; 0 = no parent colour
     * known, fall back to the hologram cyan. */
    public static int outerIconColor(
            int parentColor) {
        return parentColor == 0
                ? 0xFF35E0FF
                : parentColor | 0xFF000000;
    }

    /** Pure: icon hologram outline colours
     * (3.223, Tim: pink yellow blue outline
     * on icons, like the 3.219 thread text).
     * 0=pink 1=yellow 2=blue. */
    public static int iconOutlineColor(int layer) {
        // 3.240 debug hue sliders; defaults
        // are the exact pink/yellow/blue.
        return InterferenceDebug
                .outlineColor(layer);
    }

    /** Pure: icon outline offset {dx,dy} px
     * for a layer. Each colour shifts along
     * a different angle (-140/-90/-40 deg,
     * same axes as thread text) and the
     * whole fan rotates + grows with tilt
     * roll, so the outlines shift at
     * different angles as the phone tilts.
     * Base shift keeps all three visible at
     * rest. */
    public static float[] iconOutlineOffset(
            int layer, float rollDeg,
            float density) {
        double[] angles = {-140.0, -90.0, -40.0};
        int c = Math.max(0, Math.min(2, layer));
        float roll = Float.isFinite(rollDeg)
                ? Math.max(-50f,
                        Math.min(50f, rollDeg))
                : 0f;
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float shift = (1.6f
                + Math.abs(roll) * 0.14f) * d;
        double a = Math.toRadians(angles[c] + roll);
        float mag = shift * (c + 1) * 0.75f;
        return new float[]{
                (float) (Math.cos(a) * mag),
                (float) (Math.sin(a) * mag)};
    }

    /** Pure: outline depth-trace offset
     * {dx,dy} px (3.238, Tim: pink yellow
     * blue outlines trace the icons with
     * pink on the front, yellow in the
     * middle and blue on the back, more
     * depth). Pink (0) traces the icon
     * edge itself at the front (zero
     * offset); yellow (1) is one step
     * behind it and blue (2) two steps
     * behind, all on the SAME extrusion
     * axis (up-left, rotating a little
     * with tilt roll) instead of the old
     * three different fan angles, so the
     * three traces read as one icon
     * extruded in depth. Step grows with
     * ring depth (front icons separate
     * most, back icons least). Draw
     * order must be blue, yellow, pink
     * so the front trace paints last. */
    public static float[] outlineDepthOffset(
            int layer, float rollDeg,
            float density, float depthF) {
        float[] out = new float[2];
        outlineDepthOffsetInto(layer, rollDeg,
                density, depthF, out);
        return out;
    }

    /** 3.283: scratch form, no per-icon-per-frame
     *  allocation in the outline loops. */
    static void outlineDepthOffsetInto(
            int layer, float rollDeg,
            float density, float depthF,
            float[] out) {
        int c = Math.max(0, Math.min(2, layer));
        if (c == 0) {
            out[0] = 0f;
            out[1] = 0f;
            return;
        }
        float roll = Float.isFinite(rollDeg)
                ? Math.max(-50f,
                        Math.min(50f, rollDeg))
                : 0f;
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float df = Float.isFinite(depthF)
                ? Math.max(0f, Math.min(1f, depthF))
                : 0.5f;
        float step = (2.0f + df * 2.8f) * d
                * InterferenceDebug
                        .pct("outlineDepth");
        double a = Math.toRadians(-135.0
                + roll * 0.6);
        float mag = step * c;
        out[0] = (float) (Math.cos(a) * mag);
        out[1] = (float) (Math.sin(a) * mag);
    }

    /** Pure: outline depth-trace radius
     * scale (3.238). Pink front traces at
     * full radius; yellow/blue shrink a
     * little as they go back, like
     * perspective, so the stack reads as
     * depth rather than three flat rings. */
    public static float outlineDepthScale(
            int layer) {
        int c = Math.max(0, Math.min(2, layer));
        return 1f - c * 0.035f;
    }

    /** Pure: outline depth-trace alpha
     * (3.238). Pink front full, yellow
     * middle dimmer, blue back faintest. */
    public static int outlineDepthAlpha(
            int baseAlpha, int layer) {
        int c = Math.max(0, Math.min(2, layer));
        int base = Math.max(0,
                Math.min(255, baseAlpha));
        float f = c == 0 ? 1f
                : c == 1 ? 0.78f : 0.55f;
        return Math.round(base * f);
    }

    /** Marker: outline-depth-3.238 */
    public static String outlineDepthMarker() {
        return "outline-depth-3.238";
    }

    public static int submenuOuterAlpha(
            float pressureScale) {
        if (!Float.isFinite(pressureScale)) {
            return 90;
        }
        float t = Math.max(0f, Math.min(1f,
                (pressureScale - 1f) / 0.45f));
        return Math.round(90f + t * 165f);
    }

    /** Pure: which icon form a submenu item
     *  draws (3.213, Tim: outer icons are just
     *  letters). RingItems.Item.glyph items have
     *  NO drawable (resolveIcon()==null) -- the
     *  real icon is PageGlyphs glyph index, as
     *  drawLeafGlyph does. 0=drawable 1=glyph
     *  2=number 3=letter(last resort only). */
    public static int submenuIconKind(
            boolean hasDrawable, int glyph,
            boolean hasNumber) {
        if (hasDrawable) return 0;
        if (glyph >= 0) return 1;
        if (hasNumber) return 2;
        return 3;
    }

    /** Pure: front index a restored offset gives. */
    public static int restoreFrontIndex(
            double offset, int count) {
        if (count <= 0 || !Double.isFinite(offset)) {
            return 0;
        }
        int i = (int) Math.round(offset) % count;
        return i < 0 ? i + count : i;
    }

    private static void pushSpin(State s, View view) {
        if (s.spinStackSize < s.spinStack.length) {
            s.spinStack[s.spinStackSize++]
                    = spinOffset(view);
        }
    }

    // 3.259: index of the All apps icon (action
    // kind 10) in the current items, -1 if none.
    private static int allAppsItemIndex259(
            View view) {
        try {
            java.lang.reflect.Field itemsF = view
                    .getClass()
                    .getDeclaredField("items");
            itemsF.setAccessible(true);
            Object itemsObj = itemsF.get(view);
            if (!(itemsObj instanceof
                    java.util.List)) {
                return -1;
            }
            java.util.List<?> items =
                    (java.util.List<?>) itemsObj;
            for (int i = 0; i < items.size(); i++) {
                Object item = items.get(i);
                if (item == null) continue;
                Object action = item.getClass()
                        .getField("action")
                        .get(item);
                if (action == null) continue;
                int kind = action.getClass()
                        .getField("kind")
                        .getInt(action);
                if (kind == 10) return i;
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    private static void setSpinOffset(View view,
                                      double offset) {
        try {
            Object spin = cachedField(
                    view.getClass(), "spin").get(view);
            java.lang.reflect.Method m = spin
                    .getClass().getDeclaredMethod(
                            "setOffset", double.class);
            m.setAccessible(true);
            m.invoke(spin, offset);
            // Vsync-aligned, coalesced redraw.
            view.postInvalidateOnAnimation();
        } catch (Throwable ignored) {
        }
    }

    /** Hook: CircleMenuView.openSubRing(I) entry. */
    public static void onOpenSubRing(View view, int parent) {
        try {
            if (searchHiddenParent321(
                    parent)) {
                forceHideSearchFieldOnly292(
                        view, "submenu-321");
            }
            // 9 = messages (closes), 14 = search (choose
            // road); neither is a submenu level.
            if (parent != 9 && parent != 14) {
                State st = state(view);
                st.submenuLevel = Math.min(RING_LEVELS,
                        st.submenuLevel + 1);
                pushSpin(st, view);
            }
            // 3.351: leaving an app into Open
            // apps (showOpenAppsRing) captures
            // baseline at exit+1s, position
            // 20% (level 1); choosing Apps from
            // the main ring is enter (+20%,
            // 1.5s). Pull held before capture
            // enters once baseline lands.
            if (parent == 3
                    && consumeOpenAppsExit351(
                            SystemClock
                                    .uptimeMillis())) {
                recalibratePressure(view, 1,
                        BASELINE_BACK_DELAY_351_MS,
                        "app-exit-open-apps");
            } else {
                recalibratePressure(view);
            }
            if (parent == 9 || parent == 14) return;
            float[] pivot = pivotFor(view,
                    parent >= 6 && parent <= 11
                            ? parent + 1 : parent);
            State s = state(view);
            if (parent >= 0 && parent < 32) {
                s.parentPivot[parent * 2] = pivot[0];
                s.parentPivot[parent * 2 + 1] = pivot[1];
                s.parentPivotSet[parent] = true;
            }
            begin(view, DIR_ENTER, pivot[0], pivot[1]);
        } catch (Throwable ignored) {
        }
    }

    /** Hook: inspector/contact/dialer submenu entry. */
    public static void onOpenSubmenu(View view) {
        try {
            State st = state(view);
            st.submenuLevel = Math.min(RING_LEVELS,
                    st.submenuLevel + 1);
            pushSpin(st, view);
            recalibratePressure(view);
            float[] pivot = frontPivot(view);
            begin(view, DIR_ENTER, pivot[0], pivot[1]);
        } catch (Throwable ignored) {
        }
    }

    /** Hook: CircleMenuView.goBack()
     *  entry. True = handled here, smali
     *  returns true without running the
     *  goBack body (3.299 camera submenu
     *  -> main camera ring, camera stays
     *  live). Camera main back releases
     *  and body exits to main ring. */
    public static boolean onGoBack(
            View view) {
        try {
            if (intField(view, "parent", -1)
                    == CameraMenu294.PARENT) {
                if (CameraMenu294.level299()
                        != CameraModule313.LV_MAIN) {
                    State st = state(view);
                    st.submenuLevel = Math.max(
                            0,
                            st.submenuLevel
                                    - 1);
                    if (st.spinStackSize > 0) {
                        st.spinStackSize--;
                    }
                    CameraMenu294
                            .backToMain299(view);
                    float[] pivot =
                            frontPivot(view);
                    begin(view, DIR_BACK,
                            pivot[0], pivot[1]);
                    recalibratePressureBack351(view);
                    StartupGuard.breadcrumb(
                            view.getContext(),
                            CameraMenu294
                                    .MARKER299
                                    + " back-to-main");
                    return true;
                }
                CameraModule313.exit(
                        "go-back");
                CameraMenu294.resetLevel299();
            }
            // 3.305 Location submenu back:
            // nested -> main options (large
            // map stays live, position -20);
            // main options -> body exits to
            // main ring, zoom persists.
            if (intField(view, "parent", -1)
                    == LocationMenu305
                            .PARENT) {
                if (LocationMenu305.level305()
                        != LocationMenu305
                                .LV_MAIN) {
                    State st = state(view);
                    st.submenuLevel = Math.max(
                            0,
                            st.submenuLevel
                                    - 1);
                    if (st.spinStackSize > 0) {
                        st.spinStackSize--;
                    }
                    LocationMenu305
                            .backToMain305(view);
                    float[] pivot =
                            frontPivot(view);
                    begin(view, DIR_BACK,
                            pivot[0], pivot[1]);
                    recalibratePressureBack351(view);
                    StartupGuard.breadcrumb(
                            view.getContext(),
                            LocationMenu305
                                    .MARKER
                                    + " back-to-main");
                    return true;
                }
                LocationPin287
                        .persistLiveZoom305(
                                view.getContext());
                // 3.330 reverse zoom:
                // large disc shrinks back
                // into the Location puck.
                LocationMenu305.beginBack330(
                        view,
                        locationReturnGeometry330(
                                view));
                LocationMenu305
                        .resetLevel305();
            }
            State st = state(view);
            st.submenuLevel = Math.max(0,
                    st.submenuLevel - 1);
            // 3.259 (Tim): Apps opens into Open
            // apps, All apps is an icon inside
            // it. Destination level for an apps
            // back (All->Open level 1, Open->main
            // level 0, inspector->apps level 1);
            // -1 keeps the decrement above.
            int appsModeNow = intField(view,
                    "appsMode", 0);
            boolean inspectorNow = boolField(view,
                    "inspectorMode");
            int optionsPre = intField(view,
                    "optionsParent", -1);
            int parentPre = intField(view,
                    "parent", -1);
            int appsDest = appsBackLevel259(
                    parentPre, appsModeNow,
                    inspectorNow, optionsPre);
            boolean backToOpen = appsBackToOpen259(
                    parentPre, appsModeNow,
                    inspectorNow, optionsPre);
            if (appsDest >= 0) {
                st.submenuLevel = appsDest;
                StartupGuard.breadcrumb(
                        view.getContext(),
                        appsOpenFirstMarker()
                                + " back mode="
                                + appsModeNow
                                + " destLevel="
                                + appsDest);
            }
            // Restore parent selection (3.212):
            // goBack body resets spin offset to 0
            // in the nested branches, so re-apply
            // the offset saved on enter after it
            // returns (post = same UI thread, next
            // loop). Main-ring back already sets
            // offset=parent; restoring the saved
            // offset keeps the exact front icon.
            int parentNow = intField(view, "parent", -1);
            int optionsNow = intField(view,
                    "optionsParent", -1);
            boolean returnsToRing = boolField(view,
                    "open") && parentNow >= 0
                    && !(parentNow == 14
                            && optionsNow != 14);
            if (backToOpen) {
                // 3.259: All->Open -- the saved
                // stack offset is the MAIN ring's
                // (entering All apps via choose()
                // pushed nothing), so keep it for
                // Open->main and instead restore
                // the All apps icon front in the
                // Open ring once goBack's body has
                // rebuilt its items (post).
                view.post(() -> {
                    int idx = allAppsItemIndex259(
                            view);
                    if (idx >= 0) {
                        setSpinOffset(view, idx);
                    }
                });
            } else if (returnsToRing
                    && st.spinStackSize > 0) {
                final double saved = st.spinStack[
                        --st.spinStackSize];
                StartupGuard.breadcrumb(
                        view.getContext(),
                        "ring-back-restore-3.212"
                                + " parent=" + parentNow
                                + " offset=" + saved);
                view.post(() -> setSpinOffset(view,
                        saved));
            }
            recalibratePressure(view, appsDest,
                    BASELINE_BACK_DELAY_351_MS,
                    "back");
            if (!boolField(view, "open")) return false;
            int parent = intField(view, "parent", -1);
            if (parent < 0 || parent == 14) return false;
            State s = state(view);
            float[] pivot;
            if (parent < 32 && s.parentPivotSet[parent]) {
                pivot = new float[]{
                        s.parentPivot[parent * 2],
                        s.parentPivot[parent * 2 + 1]};
            } else {
                pivot = pivotFor(view,
                        parent >= 6 && parent <= 11
                                ? parent + 1 : parent);
            }
            // 3.353: capturePrerender removed
            // from the back road -- it drew
            // the full outgoing ring into an
            // offscreen bitmap here, then
            // beforeDraw's anim branch
            // discarded it (3.223: no
            // prerender crossfade), so every
            // back paid a full extra ring
            // draw before the transition
            // could start. Live ring zooms
            // on its own, first frame now.
            begin(view, DIR_BACK, pivot[0], pivot[1]);
        } catch (Throwable ignored) {
        }
        return false;
    }

    // 3.223 (Tim): ring zoom pauses while
    // touching or using the keyboard, so
    // pressure zoom/depth cannot run away
    // under a finger or while typing.
    private static volatile boolean keyboardInUse;

    public static void setKeyboardInUse(
            boolean inUse) {
        keyboardInUse = inUse;
    }

    /** Pure: zoom paused at nowMs? */
    public static boolean zoomPaused(
            boolean fingerDown,
            boolean keyboardUp,
            long touchPauseUntilMs, long nowMs) {
        return fingerDown || keyboardUp
                || nowMs < touchPauseUntilMs;
    }

    /** Any IME visible on this window
     * (API 30+ insets), or the dome IME
     * flag (set by DomeKeyboardService,
     * covers older APIs + other windows). */
    private static boolean keyboardUp(View view) {
        if (keyboardInUse) return true;
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsets insets = view
                        .getRootWindowInsets();
                if (insets != null && insets
                        .isVisible(WindowInsets
                                .Type.ime())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean zoomPausedNow(
            View view, State s, long nowMs) {
        return zoomPaused(
                boolField(view, "fingerDown"),
                keyboardUp(view),
                s.touchPauseUntilMs, nowMs);
    }

    public static final String
            TOUCH_RESET_MARKER_373 =
            "touch-pressure-reset-3.373";

    /** 3.373 (Tim): touch/tap open or
     *  select resets pressure on every
     *  road -- rolling window cleared,
     *  new measurement taken at the
     *  touch pose, level unchanged. */
    public static void resetPressureTouch373(
            View view, String road) {
        try {
            java.util.List<State> all;
            synchronized (RingZoom.class) {
                all = new java.util.ArrayList<>(
                        STATES.values());
            }
            for (State s : all) {
                if (s == null
                        || s.depthStepper
                                == null) {
                    continue;
                }
                if (s.depthStepper
                        .bandModel305()) {
                    s.depthStepper.syncLevel364(
                            s.submenuLevel,
                            "touch-" + road);
                } else {
                    s.depthStepper
                            .resetZeroForLevel(
                                    s.submenuLevel);
                }
                s.touchPauseUntilMs =
                        SystemClock
                                .uptimeMillis()
                                + 800L;
            }
            if (view != null) {
                StartupGuard.breadcrumb(
                        view.getContext(),
                        TOUCH_RESET_MARKER_373
                                + " road=" + road
                                + " states="
                                + all.size());
            }
        } catch (Throwable ignored) {
        }
    }

    /** Hook: onMenuTouch entry -- touch cancels cleanly. */
    public static void onTouch(View view, MotionEvent e) {
        try {
            if (e == null) return;
            int act373 = e.getActionMasked();
            if (act373
                            == MotionEvent
                                    .ACTION_DOWN
                    || act373
                            == MotionEvent
                                    .ACTION_UP) {
                resetPressureTouch373(view,
                        act373
                                        == MotionEvent
                                                .ACTION_DOWN
                                ? "ring-down"
                                : "ring-tap");
            }
            // 3.304 canvas shell tap road
            // (self-gating: camera menu
            // active + overlay absent/
            // unhealthy only; healthy
            // overlay TouchRoad owns disc
            // touches). Hook cannot
            // consume; action fires on UP
            // inside the disc.
            // 3.310 camera touch dispatch:
            // arcs/quick/buttons/disc
            // consume only their bounds;
            // slider/dock fall through.
            if (CameraModule313
                    .touch(view, e)) {
                return;
            }
            // 3.317 camera dock strip tap/
            // drag (Modes/mode icons).
            CameraModule313.dockTouch317(
                    view, e);
            // 3.305 large-map tap = only
            // Maps-open road in Location
            // submenu (self-gating parent
            // 16 inner disc).
            LocationMenu305.touch305(view,
                    e);
            State s = STATES.get(view);
            if (s == null) return;
            int act = e.getActionMasked();
            // 3.300: real touch state for the
            // label pin (shot 757 duplicate
            // pin-map hands-off): fingerDown
            // field alone can stick; pin needs
            // a live DOWN/MOVE with no UP/
            // CANCEL since.
            boolean eventInSlide302 = false;
            try {
                Method sm302 = view.getClass()
                        .getDeclaredMethod(
                                "slideAreaRect");
                sm302.setAccessible(true);
                Object r302 = sm302.invoke(view);
                if (r302 instanceof RectF) {
                    eventInSlide302 =
                            ((RectF) r302)
                                    .contains(
                                            e.getX(),
                                            e.getY());
                }
            } catch (Throwable ignored) {
            }
            pinInSlide302 = pinAfterTouch302(
                    pinInSlide302, act,
                    eventInSlide302);
            if (act == MotionEvent.ACTION_DOWN
                    || act == MotionEvent
                            .ACTION_MOVE) {
                touchActive300 = true;
                touchLastMs300 = SystemClock
                        .uptimeMillis();
            } else if (act
                    == MotionEvent.ACTION_UP
                    || act == MotionEvent
                            .ACTION_CANCEL
                    || act == MotionEvent
                            .ACTION_POINTER_UP
                    || act == MotionEvent
                            .ACTION_OUTSIDE) {
                touchActive300 = false;
                pinInSlide302 = false;
            }
            // Pause zoom during touch and for
            // 800ms after release, so the
            // pressure baseline re-settles
            // before zoom/depth resumes.
            if (act == MotionEvent.ACTION_DOWN
                    || act == MotionEvent.ACTION_MOVE
                    || act == MotionEvent.ACTION_UP
                    || act == MotionEvent
                            .ACTION_CANCEL) {
                s.touchPauseUntilMs = SystemClock
                        .uptimeMillis() + 800L;
            }
            if (act == MotionEvent.ACTION_DOWN
                    && s.animating) {
                s.animating = false;
                s.prerenderActive = false;
                s.prerenderCaptured = false;
                view.invalidate();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Search zoom cap (3.196): front puck diameter
     * (~1.02 x puckSize x scale) must stay within
     * half the view width, so pressure zoom / 500%
     * ring size cannot blow the selected icon off
     * the right edge of the search ring.
     */
    /** 3.262: scanline debug pop-up touch.
     * Panel touches never reach the ring
     * view, so fingerDown never pauses
     * pressure enter while dragging sliders
     * (3.241 false-enter). Pause enter/back
     * + zoom while touching and 800ms
     * after; an expanded untouched panel
     * does not block navigation. */
    public static void notePanelTouch(View view) {
        try {
            State s = STATES.get(view);
            if (s != null) {
                s.touchPauseUntilMs =
                        SystemClock.uptimeMillis()
                                + 800L;
            }
        } catch (Throwable ignored) {
        }
    }

    static float searchZoomCap(float widthPx,
                               float puckPx) {
        if (!Float.isFinite(widthPx) || widthPx <= 0
                || !Float.isFinite(puckPx)
                || puckPx <= 0) {
            return 1f;
        }
        return Math.max(0.2f,
                Math.min(1.6f, 0.49f * widthPx / puckPx));
    }

    /**
     * Solid black search background (3.196, Tim
     * screenshot: wallpaper strip behind the search
     * bar / nav area -- the ring scrim only covers
     * the CircleMenuView bounds, not the search
     * field strip below it). While search is open
     * the whole window decor is opaque black;
     * closing restores transparency (wallpaper home).
     */
    /**
     * Solid black window chrome (3.198, Tim: wallpaper
     * showing top AND bottom, green title/status bar).
     * Root cause: floating windows are freeform with
     * inset bounds, so the home wallpaper/search bar
     * showed in the strips outside the window, and
     * Ui.applyWindowChrome paints bars from prefs
     * (transparent/accent). Force opaque black window,
     * decor, status and nav bars; called on every
     * ThemedActivity resume/content and ring/search
     * open, after applyWindowChrome.
     */
    /** Marker: transparent-bars-3.283 */
    public static String transparentBarsMarker() {
        return "transparent-bars-3.283";
    }

    /** 3.284 ring screenshot fixes marker. */
    /** 3.285 label revert: no clearance band. */
    public static boolean labelClearanceBand285() {
        return false;
    }

    public static String labelRevertMarker285() {
        return "label-revert-3.285";
    }

    public static String ringScreenshotMarker284() {
        return "ring-label-arc-dock-3.284";
    }

    /** Arc segment alpha by depth (3.284): back
     *  segments (depthF 0) at 5% of base so the
     *  ellipse back/left convergence cusp fades
     *  out (95% transparent rule), front full. */
    public static int arcDepthAlpha284(
            int baseAlpha, float depthF) {
        float d = Float.isFinite(depthF)
                ? Math.max(0f, Math.min(1f, depthF))
                : 0f;
        int a = Math.round(baseAlpha
                * (0.05f + 0.95f * d));
        return Math.max(0, Math.min(255, a));
    }

    /** Depth fraction from canvas arc angle:
     *  front (0deg) = 1, back (180deg) = 0. */
    public static float arcDepthF284(
            float midAngleDeg) {
        return (float) ((Math.cos(Math.toRadians(
                midAngleDeg)) + 1.0) / 2.0);
    }

    /** Pure: only the home/main-ring host gets
     *  transparent edge-to-edge bars; Finder and
     *  other themed windows keep solid black
     *  chrome (3.198). */
    public static boolean shouldTransparentBars(
            String activityClassName) {
        return "app.control.launcher.MainActivity"
                .equals(activityClassName);
    }

    /**
     * Transparent notification + nav bars over
     * the home scene / ring (3.283, Tim:
     * "Notification bar and nav bar isn't
     * transparent" / "Only on the home screen
     * is the nav bar black"). Root cause:
     * AppTheme paints both bars #000000 and
     * blackChrome re-forced black + contrast
     * scrim on every ThemedActivity resume,
     * stomping Ui.applyWindowChrome's
     * edge-to-edge prefs. Now the MainActivity
     * host is edge-to-edge with fully
     * transparent bars and no contrast scrim;
     * the scene/ring draws behind both bars and
     * the home insets listener pads the pager /
     * search field clear of them. Bar icon
     * appearance follows Ui.darkStatusIcons
     * (theme choice), default light icons.
     * Ring/messages immersive-hidden bars stay
     * as Tim set in 3.183; transient swipe bars
     * are transparent over the black ring.
     * Kiosk lock task still hides bars.
     */
    public static void transparentBars(
            Activity activity) {
        try {
            if (activity == null) return;
            Window w = activity.getWindow();
            if (w == null) return;
            w.addFlags(WindowManager.LayoutParams
                    .FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            w.clearFlags(WindowManager.LayoutParams
                    .FLAG_TRANSLUCENT_STATUS
                    | WindowManager.LayoutParams
                            .FLAG_TRANSLUCENT_NAVIGATION);
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(
                    Color.TRANSPARENT);
            if (android.os.Build.VERSION.SDK_INT
                    >= 29) {
                w.setStatusBarContrastEnforced(false);
                w.setNavigationBarContrastEnforced(
                        false);
            }
            boolean darkIcons = false;
            try {
                Object r = Class.forName(
                        "app.control.launcher.Ui")
                        .getMethod("darkStatusIcons",
                                Activity.class)
                        .invoke(null, activity);
                darkIcons = Boolean.TRUE.equals(r);
            } catch (Throwable ignored) {
            }
            if (android.os.Build.VERSION.SDK_INT
                    >= 30) {
                w.setDecorFitsSystemWindows(false);
                WindowInsetsController controller =
                        w.getInsetsController();
                if (controller != null) {
                    int mask = WindowInsetsController
                            .APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController
                            .APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(
                            darkIcons ? mask : 0, mask);
                }
            } else {
                View decor = w.getDecorView();
                int vis = decor.getSystemUiVisibility()
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
                if (darkIcons
                        && android.os.Build.VERSION
                                .SDK_INT >= 23) {
                    vis |= View
                            .SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                } else {
                    vis &= ~View
                            .SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                }
                decor.setSystemUiVisibility(vis);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Marker: home-black-failsafe-3.283 */
    public static String homeBlackMarker() {
        return "home-black-failsafe-3.283";
    }

    /** Pure: sky fallback gradient colours by
     *  darkness 0..1 -- always opaque, never
     *  black, so a failed scene draw still
     *  shows sky behind icons/clock. */
    public static int homeFallbackTop283() {
        java.util.Calendar cal =
                java.util.Calendar.getInstance();
        float hour = cal.get(
                java.util.Calendar.HOUR_OF_DAY)
                + cal.get(java.util.Calendar.MINUTE)
                        / 60f;
        return homeFallbackTopForDarkness(
                HomeScene280.darknessForHour(hour));
    }

    public static int homeFallbackBottom283() {
        java.util.Calendar cal =
                java.util.Calendar.getInstance();
        float hour = cal.get(
                java.util.Calendar.HOUR_OF_DAY)
                + cal.get(java.util.Calendar.MINUTE)
                        / 60f;
        return homeFallbackBottomForDarkness(
                HomeScene280.darknessForHour(hour));
    }

    public static int homeFallbackTopForDarkness(
            float darkness) {
        float d = Float.isFinite(darkness)
                ? Math.max(0f, Math.min(1f, darkness))
                : 0f;
        return lerpColor283(0xFF2E6DA4,
                0xFF101E3C, d);
    }

    public static int homeFallbackBottomForDarkness(
            float darkness) {
        float d = Float.isFinite(darkness)
                ? Math.max(0f, Math.min(1f, darkness))
                : 0f;
        return lerpColor283(0xFFBFE3F2,
                0xFF24365E, d);
    }

    private static int lerpColor283(int a, int b,
                                    float f) {
        // Bit math, no android.graphics.Color
        // calls (pure, harness-testable).
        int r = Math.round(((a >> 16) & 0xFF)
                + (((b >> 16) & 0xFF)
                        - ((a >> 16) & 0xFF)) * f);
        int g = Math.round(((a >> 8) & 0xFF)
                + (((b >> 8) & 0xFF)
                        - ((a >> 8) & 0xFF)) * f);
        int bl = Math.round((a & 0xFF)
                + ((b & 0xFF) - (a & 0xFF)) * f);
        return 0xFF000000 | (r << 16) | (g << 8)
                | bl;
    }

    /** Pure: restore a zeroed window brightness
     *  unless the fingerprint dark-lock is
     *  actively engaged and locked, or kiosk
     *  lock-task is holding the screen dark
     *  while locked. Unlocked always restores:
     *  after fingerprint success the display
     *  must be on. */
    public static boolean shouldRestoreBrightness283(
            float windowBrightness,
            boolean keyguardLocked,
            boolean fingerprintEnabled,
            boolean lockTaskActive) {
        if (!(windowBrightness >= 0f
                && windowBrightness < 0.01f)) {
            return false;
        }
        if (!keyguardLocked) return true;
        return !fingerprintEnabled
                && !lockTaskActive;
    }

    /**
     * Home-black fail-safe (3.283, Tim: "The home
     * screen is black"). Covers both symptom
     * shapes on every home resume (blackChrome
     * runs from ThemedActivity resume/content):
     * (a) icons/clock on black -- scene not
     * drawing: stuck ring/search backdrop left
     * BackgroundView INVISIBLE + stage/content
     * black when a close road skipped
     * onRingClose; restore backdrop, force
     * background + pager visible at alpha 1 and
     * invalidate. Sky-draw exception fallback
     * rect is sky-coloured in BackgroundView
     * smali, not Ui.BG black.
     * (b) whole home black, no icons -- pager
     * hidden by the same stuck backdrop, or
     * window/system brightness held at 0 by
     * fingerprint DisplayLock / kiosk: restore
     * window brightness to system default and
     * held system brightness when unlocked,
     * unless dark-lock/kiosk is actively
     * engaged and locked.
     * Ring/search open: backdrop untouched
     * (solid black ring/search preserved).
     */
    public static void homeFailSafe283(
            Activity activity) {
        try {
            if (activity == null) return;
            View ring = fieldView(activity,
                    "circleMenu");
            boolean ringOpen = ring != null
                    && boolField(ring, "open");
            boolean searchOpen = boolField(activity,
                    "ringSearchOpen");
            // 3.292 (Tim, 3.291: search bar not
            // closing with the ring): this
            // fail-safe used to do NOTHING when
            // ringSearchOpen was stuck true
            // after the ring closed, preserving
            // the leaked bar/backdrop forever.
            // Ring closed + search flag/field
            // still up is by definition leaked:
            // force-hide, then restore.
            if (!ringOpen) {
                // 3.293: unconditional. Field
                // GONE + flag false + focus/IME
                // retained slipped the 3.292
                // stuck-flag/visible guard and
                // the keyboard reopened over
                // the homescreen (Tim 732/731).
                enforceHomeSearchHidden293(
                        activity,
                        "home-resume");
                searchOpen = false;
            }
            if (!ringOpen && !searchOpen) {
                searchBackdrop(activity, false);
                // 3.283 transient whole-black home
                // (Tim: scene came back, ring
                // worked): the closed ring layer
                // itself. CircleMenuView is the
                // full-screen top stage child; while
                // open its background is forced
                // BLACK every draw (noteDraw), and
                // close() normally sets it GONE +
                // background transparent via
                // onRingClose. Any road that leaves
                // it VISIBLE with the black
                // background while open=false paints
                // a uniform black sheet over scene+
                // pager+clock -- whole home black,
                // ring still works on reopen, and a
                // later close/resume clears it
                // spontaneously. Force the closed
                // state here on every home resume.
                if (ring != null) {
                    ring.setBackgroundColor(0);
                    ring.setAlpha(1f);
                    ring.setVisibility(View.GONE);
                }
                // 3.292: home resume re-reads
                // holiday pref on redraw; force
                // every scene instance, not only
                // the (possibly wrong/cleared)
                // liveInstance.
                HomeScene280.invalidateAllScenes292(
                        activity);
                View bg = fieldView(activity,
                        "backgroundView");
                if (bg != null) {
                    bg.setVisibility(View.VISIBLE);
                    bg.setAlpha(1f);
                    bg.invalidate();
                    // Next-frame redraw too: a stale
                    // black cache frame / missed
                    // invalidate on resume must not
                    // survive the first vsync.
                    bg.postInvalidateOnAnimation();
                }
                View pager = fieldView(activity,
                        "pager");
                if (pager != null) {
                    pager.setVisibility(View.VISIBLE);
                    pager.setAlpha(1f);
                    pager.invalidate();
                }
                View stage = fieldView(activity,
                        "stage");
                if (stage != null) {
                    stage.setAlpha(1f);
                    if (stage.getWidth() <= 0
                            || stage.getHeight() <= 0) {
                        stage.requestLayout();
                    }
                    stage.invalidate();
                }
                try {
                    View decor = activity.getWindow()
                            .getDecorView();
                    decor.setAlpha(1f);
                    decor.invalidate();
                    decor.postInvalidateOnAnimation();
                } catch (Throwable ignored) {
                }
            }
            // Brightness roads.
            boolean locked = false;
            try {
                android.app.KeyguardManager km =
                        (android.app.KeyguardManager)
                        activity.getSystemService(
                                Context
                                .KEYGUARD_SERVICE);
                locked = km != null
                        && km.isKeyguardLocked();
            } catch (Throwable ignored) {
            }
            boolean lockTask = false;
            try {
                android.app.ActivityManager am =
                        (android.app.ActivityManager)
                        activity.getSystemService(
                                Context
                                .ACTIVITY_SERVICE);
                lockTask = am != null
                        && am.getLockTaskModeState()
                                != android.app
                                .ActivityManager
                                .LOCK_TASK_MODE_NONE;
            } catch (Throwable ignored) {
            }
            Window w = activity.getWindow();
            if (w != null) {
                WindowManager.LayoutParams attrs =
                        w.getAttributes();
                if (shouldRestoreBrightness283(
                        attrs.screenBrightness, locked,
                        FingerprintDisplay277
                                .enabled(activity),
                        lockTask)) {
                    attrs.screenBrightness = -1f;
                    w.setAttributes(attrs);
                    StartupGuard.breadcrumb(activity,
                            "home-black-failsafe-3.283"
                                    + " window brightness"
                                    + " restored");
                }
            }
            if (!locked) {
                FingerprintDisplay277
                        .restoreBrightnessFailSafe(
                                activity);
                try {
                    int sys = android.provider
                            .Settings.System.getInt(
                            activity
                                    .getContentResolver(),
                            android.provider.Settings
                                    .System
                                    .SCREEN_BRIGHTNESS,
                            -1);
                    if (sys == 0) {
                        android.provider.Settings
                                .System.putInt(
                                activity
                                        .getContentResolver(),
                                android.provider
                                        .Settings.System
                                        .SCREEN_BRIGHTNESS,
                                128);
                        StartupGuard.breadcrumb(
                                activity,
                                "home-black-failsafe"
                                        + "-3.283 system"
                                        + " brightness 0"
                                        + " restored");
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Home button reset (3.283, Tim: Home opens
     * the ring). Home lands on the home scene,
     * ring closed, from app/ring/search/Finder/
     * messages-in-ring, and stays there when
     * already home: close embedded messages,
     * hide search, close ring (sensors/baseline
     * stop with it; next menu entry re-arms the
     * 1.5s baseline), pager back to home page
     * (index 1, MainActivity default), backdrop
     * restored + scene redrawn via blackChrome
     * home branch (sky fallback, transparent
     * bars). Intentional ring roads (grid/grip,
     * ASSIST power hold, explicit ring intents,
     * back/exit Open Apps) do not pass through
     * here.
     */
    public static void homeButtonReset283(
            Activity activity) {
        try {
            if (activity == null) return;
            try {
                MessageRingActivity
                        .closeEmbeddedIfOpen283();
            } catch (Throwable ignored) {
            }
            // 3.292: was getDeclaredMethod on the
            // host class only -- subclass/other
            // hosts failed silently and the bar
            // stayed. Central force-hide walks
            // the hierarchy and every host.
            forceHideSearch292(activity, "home");
            View ring = fieldView(activity,
                    "circleMenu");
            if (ring != null
                    && boolField(ring, "open")) {
                try {
                    java.lang.reflect.Method m =
                            ring.getClass()
                                    .getMethod("close");
                    m.invoke(ring);
                } catch (Throwable ignored) {
                }
            }
            if (ring != null
                    && !boolField(ring, "open")) {
                ring.setBackgroundColor(0);
                ring.setVisibility(View.GONE);
            }
            try {
                View pager = fieldView(activity,
                        "pager");
                if (pager != null) {
                    java.lang.reflect.Method m =
                            pager.getClass()
                                    .getMethod(
                                            "goToPage",
                                            int.class,
                                            boolean.class);
                    m.invoke(pager, 1, false);
                }
            } catch (Throwable ignored) {
            }
            forceHideSearch292(activity,
                    "home-after-ring-close");
            searchBackdrop(activity, false);
            blackChrome(activity);
            HomeScene280.invalidateAllScenes292(
                    activity);
            StartupGuard.breadcrumb(activity,
                    "home-button-3.283 reset");
        } catch (Throwable ignored) {
        }
    }

    /** Home toggle (3.283, Tim: "If I'm already
     *  home, it can open the ring"). Pure state
     *  machine, one transition per press:
     *  in app (watcher armed) / ring open /
     *  search open / messages open / non-home
     *  page (Finder etc) -> home scene, ring
     *  closed (0). Already on home scene with
     *  ring closed -> open main ring (1).
     *  Ring open over home -> home scene
     *  (toggle). */
    public static int homeAction283(
            boolean ringOpen, boolean searchOpen,
            boolean messagesOpen,
            boolean pageIsHome,
            boolean watcherArmed) {
        if (ringOpen || searchOpen || messagesOpen
                || !pageIsHome || watcherArmed) {
            return 0;
        }
        return 1;
    }

    private static long homeStamp283;

    /** MainActivity.onNewIntent hook (3.283).
     *  Home while already resumed delivers
     *  onNewIntent without onResume; Home from
     *  an app delivers onNewIntent then
     *  onResume -- the stamp makes the resume
     *  road (AppMask.consumeOpenRing) skip, so
     *  one press = exactly one transition, no
     *  home-then-ring double fire. Non-HOME
     *  intents (ASSIST power hold, ring
     *  extras, deep links) untouched. */
    public static boolean onHomeIntent283(
            Activity activity,
            android.content.Intent intent) {
        try {
            if (activity == null
                    || !AppMask.isHomeIntent283(
                            intent)) {
                return false;
            }
            homeStamp283 = android.os.SystemClock
                    .uptimeMillis();
            try {
                AppMask.noteHomePress286();
            } catch (Throwable ignored) {
            }
            boolean watcherArmed = false;
            try {
                watcherArmed = AppMask
                        .watchingPackage() != null;
            } catch (Throwable ignored) {
            }
            // 3.286: "in app" is not only the
            // return watcher. MainActivity not
            // resumed (external app, Finder,
            // Settings activity in front, watcher
            // off/timed out) means Home must land
            // home-closed, never open the ring.
            if (!boolField(activity,
                    "activityResumed")) {
                watcherArmed = true;
            }
            int action = homeAction283(
                    ringIsOpen283(activity),
                    boolField(activity,
                            "ringSearchOpen"),
                    MessageRingActivity
                            .isEmbeddedOpen283(),
                    intField(activity,
                            "currentPage", 1) == 1,
                    watcherArmed);
            try {
                AppMask.stopReturnWatcher();
            } catch (Throwable ignored) {
            }
            if (action == 1) {
                // Already home scene, ring closed:
                // Home opens the main ring (same
                // road as messages-exit main ring).
                try {
                    AppMask.openMainRing(activity);
                } catch (Throwable ignored) {
                }
                StartupGuard.breadcrumb(activity,
                        "home-button-3.283"
                                + " open ring");
            } else {
                // 3.371: Home from an app (or
                // other surface) lands on the
                // home scene: arm + play the
                // return ripple once. Already
                // home with ring open is not an
                // app return (watcher unarmed,
                // activity resumed) -- no arm.
                if (watcherArmed) {
                    HomeScene280
                            .armReturnSplash371(
                                    activity,
                                    "home-intent");
                }
                homeButtonReset283(activity);
                HomeScene280
                        .playPendingReturnSplash371(
                                activity);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Resume road for HOME intent (cold start /
     *  Home from app where onNewIntent already
     *  handled it): stamp-fresh = already one
     *  transition done, skip. Otherwise reset to
     *  home scene only -- never open the ring
     *  from resume, so cold-start Home does not
     *  pop the ring. */
    public static void onHomeResume283(
            Activity activity) {
        try {
            long now = android.os.SystemClock
                    .uptimeMillis();
            if (homeStamp283 > 0
                    && now - homeStamp283 < 2000L) {
                homeStamp283 = 0;
            } else {
                homeButtonReset283(activity);
            }
            // 3.286: consume the HOME intent.
            // It stayed getIntent() forever, so
            // any resume >2s later (screen on,
            // dialog return) re-ran the reset
            // and closed a ring opened after
            // Home -- one press, many
            // transitions.
            clearHomeIntent286(activity);
            // 3.370: replay pending app-return
            // splash on the home scene.
            HomeScene280.noteRingClosedSplash362(
                    activity);
        } catch (Throwable ignored) {
        }
    }

    private static void clearHomeIntent286(
            Activity activity) {
        try {
            android.content.Intent i =
                    activity.getIntent();
            if (i != null && AppMask
                    .isHomeIntent283(i)) {
                android.content.Intent copy =
                        new android.content
                                .Intent(i);
                copy.setAction(null);
                copy.removeCategory(
                        android.content.Intent
                                .CATEGORY_HOME);
                activity.setIntent(copy);
            }
        } catch (Throwable ignored) {
        }
    }

    static boolean ringIsOpen283(
            Activity activity) {
        View ring = fieldView(activity,
                "circleMenu");
        return ring != null
                && boolField(ring, "open");
    }

    public static void blackChrome(Activity activity) {
        try {
            if (activity == null) return;
            Window w = activity.getWindow();
            if (w == null) return;
            // 3.292: ring closed but ringSearchOpen
            // stuck true kept this in the black
            // ring/search branch on every resume,
            // so homeFailSafe never ran and the
            // search bar/backdrop never cleared.
            if (shouldTransparentBars(
                    activity.getClass().getName())
                    && !ringIsOpen283(activity)) {
                // 3.293: always enforce on home,
                // not only stuck flag/visible
                // field -- keyboard/focus leak
                // has neither.
                enforceHomeSearchHidden293(
                        activity, "blackchrome");
            }
            if (shouldTransparentBars(
                    activity.getClass().getName())
                    && backdropBlack283(
                            ringIsOpen283(activity),
                            boolField(activity,
                                    "ringSearchOpen"))) {
                // 3.283: ring/search open -- solid
                // black window/decor edge to edge
                // (transparent bars over black).
                // The home sky-gradient fallback
                // must never leak into ring/search
                // strips at top/bottom.
                w.setBackgroundDrawable(
                        BLACK_DRAWABLE_353);
                w.getDecorView()
                        .setBackgroundColor(
                                Color.BLACK);
                transparentBars(activity);
                // 3.287 (Tim screenshot: teal
                // strip across the very top
                // above the ring): transparent
                // bars over a decor that does
                // not extend under the status
                // bar showed the accent/sky
                // strip. Ring/search bars are
                // solid black themselves;
                // home restore re-transparents
                // them (searchBackdrop false /
                // setImmersive off).
                if (topStripBlack287(
                        ringIsOpen283(activity),
                        boolField(activity,
                                "ringSearchOpen"))) {
                    w.setStatusBarColor(
                            Color.BLACK);
                    w.setNavigationBarColor(
                            Color.BLACK);
                }
                return;
            }
            if (shouldTransparentBars(
                    activity.getClass().getName())) {
                // 3.283: home/ring host. First the
                // home-black fail-safe (stuck ring
                // backdrop / brightness restore),
                // then a sky-gradient window/decor
                // fallback behind the scene so home
                // can never render plain black even
                // if the scene view fails, then
                // transparent bars, no scrim. The
                // scene/ring draws over the
                // gradient; ring/search stage stays
                // solid black above it.
                homeFailSafe283(activity);
                android.graphics.drawable
                        .GradientDrawable sky =
                        new android.graphics.drawable
                                .GradientDrawable(
                        android.graphics.drawable
                                .GradientDrawable
                                .Orientation.TOP_BOTTOM,
                        new int[]{
                                homeFallbackTop283(),
                                homeFallbackBottom283()});
                w.setBackgroundDrawable(sky);
                w.getDecorView()
                        .setBackgroundDrawable(sky);
                transparentBars(activity);
                return;
            }
            w.setBackgroundDrawable(
                    new ColorDrawable(Color.BLACK));
            w.getDecorView().setBackgroundColor(
                    Color.BLACK);
            w.setNavigationBarColor(Color.BLACK);
            w.setStatusBarColor(Color.BLACK);
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                w.setStatusBarContrastEnforced(true);
                w.setNavigationBarContrastEnforced(true);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Unwrap ContextWrapper to the hosting
     *  Activity (3.287: noteDraw/ringBackdrop
     *  checked instanceof Activity directly,
     *  so a wrapped host never got the black
     *  backdrop/bar colours -- teal status
     *  strip above the ring in Tim's All-apps
     *  screenshot; setImmersive already
     *  unwrapped). */
    static Activity activityOf287(View view) {
        try {
            Context c = view == null ? null
                    : view.getContext();
            while (c instanceof ContextWrapper) {
                if (c instanceof Activity) {
                    return (Activity) c;
                }
                c = ((ContextWrapper) c)
                        .getBaseContext();
            }
            return c instanceof Activity
                    ? (Activity) c : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Black backdrop for the activity hosting a ring. */
    public static void ringBackdrop(View view,
                                    boolean on) {
        try {
            if (view == null) return;
            view.setBackgroundColor(on
                    ? Color.BLACK : 0);
            Context c = activityOf287(view);
            if (c instanceof Activity) {
                if (on) {
                    // 3.213: full backdrop, not just
                    // chrome -- BackgroundView drew
                    // wallpaper strip behind search
                    // bar at bottom of ring view.
                    searchBackdrop((Activity) c, true);
                    StartupGuard.breadcrumb(c,
                            "ring-black-3.213");
                } else {
                    searchBackdrop((Activity) c, false);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean searchBlackLogged;
    private static boolean backdropPostPending;
    private static int backdropRestoreRetries286;
    private static int savedPagerVis = -1;
    private static int savedSceneVis = -1;
    private static int savedSkyVis = -1;
    private static boolean savedShowWallpaper;
    private static boolean backdropSaved;

    /**
     * Solid black search (3.211, Tim: still no
     * black background). Actual path traced:
     * openRingSearch -> searchBackdrop(true) set
     * only window/decor black, but BackgroundView
     * draws the wallpaper scene INSIDE the
     * activity above the window, and stage/pager
     * are transparent over it -- so wallpaper
     * showed around the search ring/bar. Also
     * openSearchRing (BrowserPage path) had no
     * backdrop hook at all. Now: hide
     * BackgroundView, black stage/pager/content,
     * black window/decor/bars; restore on close.
     * noteDraw reapplies while search is open in
     * case chrome/focus resets it.
     */
    /** 3.285: backdrop restore must never run
     *  while ring/search is open (Wallet
     *  screenshot: scene strip below search;
     *  Chrome state was black -- intermittent
     *  resume/other-host road restored the
     *  scene under an open ring). */
    public static boolean backdropRestoreAllowed285(
            boolean ringOpen, boolean searchOpen) {
        return !ringOpen && !searchOpen;
    }

    public static void searchBackdrop(Activity activity,
                                      boolean on) {
        try {
            if (activity == null) return;
            if (!on) {
                View ringNow = fieldView(activity,
                        "circleMenu");
                boolean ringOpenNow = ringNow != null
                        && boolField(ringNow, "open");
                boolean searchOpenNow = boolField(
                        activity, "ringSearchOpen");
                if (!backdropRestoreAllowed285(
                        ringOpenNow, searchOpenNow)) {
                    // 3.286 stabilization (black-home
                    // road): every normal close road
                    // calls restore BEFORE clearing
                    // ring/search flags, so the 3.285
                    // guard rejected it and nothing
                    // ever restored -- scene stayed
                    // INVISIBLE, root black, until
                    // Home/resume. Recheck shortly
                    // after flags clear (capped, so a
                    // genuinely-open ring does not
                    // loop forever).
                    if (backdropRestoreRetries286
                            < 40) {
                        backdropRestoreRetries286++;
                        final Activity act286 =
                                activity;
                        try {
                            activity.getWindow()
                                    .getDecorView()
                                    .postDelayed(
                                    () -> searchBackdrop(
                                            act286,
                                            false),
                                    75L);
                        } catch (Throwable ignored) {
                        }
                    }
                    return;
                }
                backdropRestoreRetries286 = 0;
            }
            Window w = activity.getWindow();
            if (w == null) return;
            if (on) {
                backdropRestoreRetries286 = 0;
                // 3.283: solid black window/decor
                // full-bleed incl. bar inset areas;
                // bars transparent over black.
                // (blackChrome's home branch sets a
                // sky gradient -- that leaked scene
                // colour into ring/search strips.)
                w.setBackgroundDrawable(
                        new ColorDrawable(
                                Color.BLACK));
                w.getDecorView()
                        .setBackgroundColor(
                                Color.BLACK);
                if (shouldTransparentBars(
                        activity.getClass()
                                .getName())) {
                    transparentBars(activity);
                }
                // 3.287: top/bottom strips solid
                // black in ring/search even when
                // decor does not extend under
                // the bars (teal strip road).
                w.setStatusBarColor(Color.BLACK);
                w.setNavigationBarColor(
                        Color.BLACK);
                // 3.249 (Tim: search isn't black,
                // wallpaper at the bottom): the
                // grass/dock strip below the
                // search pill is the pager/home
                // foreground drawing over the
                // black stage, and the window
                // could still show wallpaper in
                // uncovered strips. Hide pager +
                // scene overlays (search field is
                // a stage sibling and stays),
                // clear SHOW_WALLPAPER.
                if (!backdropSaved) {
                    backdropSaved = true;
                    View pv = fieldView(activity,
                            "pager");
                    savedPagerVis = pv == null
                            ? -1 : pv.getVisibility();
                    View sv = fieldView(activity,
                            "sceneTimeOverlay");
                    savedSceneVis = sv == null
                            ? -1 : sv.getVisibility();
                    View kv = fieldView(activity,
                            "skyIntro");
                    savedSkyVis = kv == null
                            ? -1 : kv.getVisibility();
                    savedShowWallpaper =
                            (w.getAttributes().flags
                            & WindowManager.LayoutParams
                                    .FLAG_SHOW_WALLPAPER)
                            != 0;
                }
                w.clearFlags(WindowManager
                        .LayoutParams
                        .FLAG_SHOW_WALLPAPER);
                setFieldViewBlack(activity,
                        "backgroundView", true);
                hideFieldView(activity, "pager");
                hideFieldView(activity,
                        "sceneTimeOverlay");
                hideFieldView(activity, "skyIntro");
                // 3.284: field-name roads can miss
                // on overlay/other hosts, leaving
                // the home scene strip visible
                // below search (Tim screenshot).
                // Hide any BackgroundView-class
                // view in the decor tree by class,
                // whatever field holds it.
                setSceneViewsVisible284(
                        w.getDecorView(), false);
                setFieldViewBlack(activity,
                        "stage", false);
                View content = activity.findViewById(
                        android.R.id.content);
                if (content != null) {
                    content.setBackgroundColor(
                            Color.BLACK);
                }
                if (!searchBlackLogged) {
                    searchBlackLogged = true;
                    StartupGuard.breadcrumb(activity,
                            "search-black-3.249");
                }
            } else {
                searchBlackLogged = false;
                w.setBackgroundDrawable(null);
                w.getDecorView().setBackgroundColor(0);
                if (backdropSaved
                        && savedShowWallpaper) {
                    w.addFlags(WindowManager
                            .LayoutParams
                            .FLAG_SHOW_WALLPAPER);
                }
                backdropSaved = false;
                setFieldViewBlack(activity,
                        "backgroundView", false);
                restoreFieldView(activity, "pager",
                        savedPagerVis);
                restoreFieldView(activity,
                        "sceneTimeOverlay",
                        savedSceneVis);
                restoreFieldView(activity, "skyIntro",
                        savedSkyVis);
                setSceneViewsVisible284(
                        w.getDecorView(), true);
                // 3.283: saved visibilities are
                // one-shot; a stale INVISIBLE pager
                // must never be reapplied on a
                // later restore (home-black road).
                savedPagerVis = -1;
                savedSceneVis = -1;
                savedSkyVis = -1;
                View stage = fieldView(activity,
                        "stage");
                if (stage != null) {
                    stage.setBackgroundColor(0);
                }
                View pager = fieldView(activity,
                        "pager");
                if (pager != null) {
                    pager.setBackgroundColor(0);
                }
                View content = activity.findViewById(
                        android.R.id.content);
                if (content != null) {
                    content.setBackgroundColor(0);
                }
                // Closed ring must never keep its
                // forced-black full-screen
                // background over home (3.283).
                View ring = fieldView(activity,
                        "circleMenu");
                if (ring != null
                        && !boolField(ring, "open")) {
                    ring.setBackgroundColor(0);
                    ring.setVisibility(View.GONE);
                }
                // 3.287: bars back to transparent
                // over the home scene (ring/search
                // forced them black above).
                if (shouldTransparentBars(
                        activity.getClass()
                                .getName())) {
                    transparentBars(activity);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // Views hidden by the backdrop class walk,
    // with their pre-hide visibility, so restore
    // never resurrects an originally-gone view.
    private static final java.util.Map<View, Integer>
            sceneVisSaved285 =
            new java.util.WeakHashMap<>();

    private static boolean isSceneView285(
            String className) {
        return className.endsWith(".BackgroundView")
                || className.endsWith(
                        ".PagerLayout")
                || className.endsWith(
                        ".SceneTimeOverlayView")
                || className.endsWith(
                        ".SkyIntroView");
    }

    /** Hide/show scene views in a tree (3.284
     *  BackgroundView; 3.285 also PagerLayout /
     *  SceneTimeOverlayView / SkyIntroView --
     *  any of them can paint the home scene
     *  strip below search when a field-name
     *  road misses on another host). */
    private static void setSceneViewsVisible284(
            View root, boolean visible) {
        try {
            if (root == null) return;
            String cn = root.getClass().getName();
            if (isSceneView285(cn)) {
                if (visible) {
                    Integer saved =
                            sceneVisSaved285
                                    .remove(root);
                    root.setVisibility(saved != null
                            ? saved.intValue()
                            : View.VISIBLE);
                } else {
                    if (!sceneVisSaved285
                            .containsKey(root)) {
                        sceneVisSaved285.put(root,
                                root.getVisibility());
                    }
                    root.setVisibility(
                            View.INVISIBLE);
                }
            }
            if (root instanceof
                    android.view.ViewGroup) {
                android.view.ViewGroup g =
                        (android.view.ViewGroup) root;
                for (int i = 0;
                        i < g.getChildCount(); i++) {
                    setSceneViewsVisible284(
                            g.getChildAt(i), visible);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static View fieldView(Activity activity,
                                  String name) {
        try {
            // 3.353: cached field lookup
            // (was getDeclaredField string
            // scan on every backdrop call).
            java.lang.reflect.Field f =
                    cachedField(activity.getClass(),
                            name);
            Object v = f.get(activity);
            return v instanceof View ? (View) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** hide=true: INVISIBLE (wallpaper scene);
     *  hide=false on a container: black bg. For
     *  backgroundView restore use hide=false
     *  semantics via visibility in caller path:
     *  here name decides. */
    private static void setFieldViewBlack(
            Activity activity, String name,
            boolean hide) {
        View v = fieldView(activity, name);
        if (v == null) return;
        if ("backgroundView".equals(name)) {
            v.setVisibility(hide ? View.INVISIBLE
                    : View.VISIBLE);
        } else {
            v.setBackgroundColor(Color.BLACK);
        }
    }

    private static void hideFieldView(
            Activity activity, String name) {
        View v = fieldView(activity, name);
        if (v != null
                && v.getVisibility() == View.VISIBLE) {
            v.setVisibility(View.INVISIBLE);
        }
    }

    private static void restoreFieldView(
            Activity activity, String name,
            int savedVis) {
        View v = fieldView(activity, name);
        if (v != null && savedVis >= 0) {
            v.setVisibility(savedVis);
        }
    }

    /**
     * Hook: CircleMenuView.onDraw entry. Breadcrumb only --
     * NO canvas transform here (3.174): onDraw/drawMenu also
     * draw the scrim, strips and fixed controls, and those
     * must not zoom with the ring.
     */
    public static final String MARKER_353_LAG =
            "submenu-lag-3.353";
    private static volatile long
            lastNoteDrawEnforceMs353;
    private static volatile int
            lastNoteDrawParent353 =
            Integer.MIN_VALUE;
    private static final android.graphics
            .drawable.ColorDrawable
            BLACK_DRAWABLE_353 =
            new android.graphics.drawable
                    .ColorDrawable(Color.BLACK);

    public static void noteDraw(View view) {
        try {
            if (view != null && boolField(view, "open")) {
                // 3.353 (Tim: lags opening
                // submenus/going back): this
                // hook ran the full backdrop
                // enforcement EVERY frame --
                // new ColorDrawable, window/
                // decor/content background sets
                // (invalidate/layout), whole
                // decor-tree scene walk,
                // uncached reflection, search
                // field elevation sets -- on
                // top of the transition draw.
                // Enforce on parent change
                // (enter/back first frame) and
                // at most every 500ms after;
                // leak roads are still caught
                // within half a second, and
                // explicit open/close roads
                // call searchBackdrop directly.
                int parent353 = intField(view,
                        "parent", -1);
                long now353 =
                        SystemClock.uptimeMillis();
                boolean enforce353 =
                        parent353
                                != lastNoteDrawParent353
                        || now353
                                - lastNoteDrawEnforceMs353
                                >= 500L;
                if (!enforce353) {
                    try {
                        SettingsRing
                                .noteDrawRing(view);
                    } catch (Throwable ignored) {
                    }
                    return;
                }
                lastNoteDrawParent353 = parent353;
                lastNoteDrawEnforceMs353 = now353;
                reenableSearchField293(view);
                // 3.198: every ring/search surface is
                // solid black, not just search parent 14.
                if (!(view.getBackground()
                        instanceof android.graphics
                                .drawable
                                .ColorDrawable)
                        || ((android.graphics
                                .drawable
                                .ColorDrawable) view
                                .getBackground())
                                .getColor()
                                != Color.BLACK) {
                    view.setBackgroundColor(
                            Color.BLACK);
                }
                // 3.211: search parent 14 / ringSearch
                // Open -- reapply full black backdrop
                // (BackgroundView hidden) every draw
                // so focus/chrome resets cannot bring
                // wallpaper back behind search.
                // 3.285: overlay/other hosts have
                // no Activity context -- backdrop
                // by field/activity never applied
                // there and the home scene strip
                // showed below search. Walk the
                // ring's own root: hide scene
                // views, black root background.
                try {
                    View rootView = view.getRootView();
                    if (rootView != null) {
                        rootView.setBackgroundColor(
                                Color.BLACK);
                        setSceneViewsVisible284(
                                rootView, false);
                    }
                } catch (Throwable ignored) {
                }
                Context c = activityOf287(view);
                if (c instanceof Activity) {
                    // 3.213: any open ring (not only
                    // search) is solid black top to
                    // bottom; reapply if wallpaper
                    // scene is visible again.
                    View bg = fieldView(
                            (Activity) c,
                            "backgroundView");
                    View pg = fieldView(
                            (Activity) c, "pager");
                    // 3.283 (Tim: search/ring showing
                    // the homescreen strip below the
                    // search bar): enforce the black
                    // backdrop on EVERY ring draw,
                    // not only when bg/pager happen
                    // to be visible at check time --
                    // a resume/animation road could
                    // restore the scene after the
                    // check and the strip survived.
                    // searchBackdrop(true) is
                    // idempotent visibility/background
                    // sets only.
                    if (true) {
                        // 3.225: apply directly.
                        // The 3.219 deferred post could
                        // stick pending forever (posted
                        // to a detached view) leaving
                        // wallpaper strips top/bottom.
                        // Visibility/background only --
                        // no add/removeView, so no
                        // child-array mutation during
                        // dispatchDraw (3.219 NPE).
                        searchBackdrop((Activity) c,
                                true);
                    }
                }
            }
        } catch (Throwable ignored) {}
        try { SettingsRing.noteDrawRing(view); }
        catch (Throwable ignored) {}
        try { StartupGuard.firstDraw(
                view == null ? null
                : view.getContext()); }
        catch (Throwable ignored) {}
    }

    /**
     * Render current ring (pucks + centre label) into an
     * offscreen bitmap via the view's own private draw
     * methods. One cached bitmap per view, reused when
     * size matches, capped ~2M px. Any failure marks
     * prerenderFailed and the plain zoom takes over.
     */
    private static boolean capturePrerender(View view,
                                            State s) {
        try {
            int w = view.getWidth(), h = view.getHeight();
            float down = prerenderDownscale(w, h);
            if (down <= 0f) throw new IllegalStateException(
                    "no size");
            int bw = Math.max(1, Math.round(w * down));
            int bh = Math.max(1, Math.round(h * down));
            if (s.prerender == null
                    || s.prerender.getWidth() != bw
                    || s.prerender.getHeight() != bh) {
                if (s.prerender != null) s.prerender.recycle();
                s.prerender = Bitmap.createBitmap(bw, bh,
                        Bitmap.Config.ARGB_8888);
            } else {
                s.prerender.eraseColor(0);
            }
            Canvas off = new Canvas(s.prerender);
            off.scale(down, down);
            invokeDraw(view, "drawPucks", off);
            invokeDraw(view, "drawCenterLabel", off);
            float puck = callFloat(view, "puckSize", 88f);
            float extent = Math.max(
                    callFloat(view, "platformRx", 0f),
                    callFloat(view, "platformRy", 0f))
                    + puck * 0.5f;
            s.prerenderFit = puckFitScale(puck, extent);
            s.prerenderCx = floatField(view, "cx", w / 2f);
            s.prerenderCy = floatField(view, "cy", h / 2f);
            s.prerenderDown = down;
            s.prerenderCaptured = true;
            s.prerenderFailed = false;
            return true;
        } catch (Throwable t) {
            s.prerenderCaptured = false;
            s.prerenderFailed = true;
            recordFailure(view, "capturePrerender", t);
            return false;
        }
    }

    private static void invokeDraw(View view, String name,
                                   Canvas canvas)
            throws Exception {
        Method m = view.getClass().getDeclaredMethod(name,
                Canvas.class);
        m.setAccessible(true);
        m.invoke(view, canvas);
    }

    /** Draw prerendered ring + crossfading live ring. */
    private static void drawPrerender(View view,
                                      Canvas canvas,
                                      State s, float pScale) {
        float t = s.prerenderT;
        float centre = prerenderCentreAt(s.dir, t);
        float cx = s.prerenderCx, cy = s.prerenderCy;
        // 3.189: morph lands on the centred ring, so
        // the destination centre includes the offset.
        float centreX = s.pivotX
                + (cx + s.centerDx - s.pivotX) * centre;
        float centreY = s.pivotY
                + (cy + s.centerDy - s.pivotY) * centre;
        float scale = prerenderScaleAt(s.dir, t,
                s.prerenderFit,
                zoomAmount(view.getContext())) * pScale;
        int alpha = prerenderAlphaAt(t);
        if (alpha > 0 && s.prerender != null
                && !s.prerender.isRecycled()) {
            Paint paint = s.prerenderPaint;
            paint.setAlpha(alpha);
            int save = canvas.save();
            apply3dTilt(canvas, s, centreX, centreY);
            canvas.translate(centreX, centreY);
            float k = scale / s.prerenderDown;
            canvas.scale(k, k);
            canvas.translate(-cx * s.prerenderDown,
                    -cy * s.prerenderDown);
            canvas.drawBitmap(s.prerender, 0f, 0f, paint);
            canvas.restoreToCount(save);
        }
        int live = liveAlphaAt(t);
        if (live > 0) {
            int save = canvas.saveLayerAlpha(
                    0f, 0f, view.getWidth(),
                    view.getHeight(), live);
            try {
                if (s.centerActive) {
                    canvas.translate(s.centerDx,
                            s.centerDy);
                }
                apply3dTilt(canvas, s, cx, cy);
                if (Math.abs(pScale - 1f) >= 0.0005f) {
                    canvas.scale(pScale, pScale, cx, cy);
                }
                invokeDraw(view, "drawPucks", canvas);
                invokeDraw(view, "drawCenterLabel", canvas);
            } catch (Throwable ignored) {
            }
            canvas.restoreToCount(save);
        }
    }

    /**
     * Apply 3D perspective around (cx,cy) (3.205, Tim):
     * tilt LEFT/RIGHT (roll, Camera rotateY) changes
     * the wheel perspective -- far side foreshortens
     * smaller, near side larger. Tilt UP/DOWN (pitch)
     * rotates the wheel (TiltRing) and deliberately
     * does NOT touch perspective: no rotateX here.
     * No-op when flat.
     */
    private static void apply3dTilt(Canvas canvas, State s,
                                    float cx, float cy) {
        try {
            float roll = s.tiltRollDeg;
            if (!Float.isFinite(roll)) roll = 0f;
            if (Math.abs(roll) < 0.05f) return;
            Camera camera = s.tiltCamera;
            camera.save();
            // 3.207 (Tim: icons shift more): camera
            // closer (z=-8, was -18) for stronger
            // perspective foreshortening/shift.
            camera.setLocation(0f, 0f, -8f);
            camera.rotateY(roll);
            Matrix matrix = s.tiltMatrix;
            matrix.reset();
            camera.getMatrix(matrix);
            camera.restore();
            matrix.preTranslate(-cx, -cy);
            matrix.postTranslate(cx, cy);
            canvas.concat(matrix);
        } catch (Throwable ignored) {
            // Guarded fallback: flat 2D ring.
        }
    }

    /**
     * Hook: drawMenu, immediately before drawPucks. Applies
     * the zoom transform to the ring only; afterDraw must
     * run immediately after drawCenterLabel, before any
     * non-ring drawing (PTT, slide area, letter index,
     * submenu/category strip, letter callout).
     */
    /**
     * Magnetic snap to the nearest item while zooming
     * toward select/back (3.180, Tim): spin settles on
     * the front item via the ring's own spinTo/spring,
     * with a haptic tick when the snapped item changes.
     * Never while a finger is down or items load.
     */
    private static void magneticSnap(View view, State s,
                                     float pScale,
                                     boolean anim,
                                     long now) {
        try {
            if (!snapEngaged(pScale, anim)
                    || boolField(view, "fingerDown")
                    || boolField(view, "itemsLoading")) {
                if (!snapEngaged(pScale, anim)) {
                    s.lastSnapIndex = Integer.MIN_VALUE;
                }
                return;
            }
            Method front = view.getClass()
                    .getDeclaredMethod("frontIndex");
            front.setAccessible(true);
            Object r = front.invoke(view);
            int idx = r instanceof Number
                    ? ((Number) r).intValue() : -1;
            if (idx < 0) return;
            // spinTo(front) would target the current
            // fractional offset; snap the Spin directly
            // to the nearest whole item instead.
            java.lang.reflect.Field spinField =
                    view.getClass()
                            .getDeclaredField("spin");
            spinField.setAccessible(true);
            Object spin = spinField.get(view);
            if (spin == null) return;
            Method offsetM = spin.getClass()
                    .getMethod("offset");
            Object off = offsetM.invoke(spin);
            double offset = off instanceof Number
                    ? ((Number) off).doubleValue() : 0.0;
            Method snapTo = spin.getClass().getMethod(
                    "snapTo", double.class, long.class);
            snapTo.invoke(spin, snapTarget(offset), now);
            try {
                Method tick = view.getClass()
                        .getDeclaredMethod("startSpinTick");
                tick.setAccessible(true);
                tick.invoke(view);
            } catch (Throwable ignored) {
            }
            if (idx != s.lastSnapIndex) {
                s.lastSnapIndex = idx;
                if (hapticsEnabled(view.getContext())
                        && now - s.lastSnapHapticMs >= 120L) {
                    s.lastSnapHapticMs = now;
                    try {
                        view.performHapticFeedback(
                                android.view
                                .HapticFeedbackConstants
                                .CLOCK_TICK);
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void beforeDraw(View view, Canvas canvas) {
        State s = null;
        try {
            s = STATES.get(view);
            if (s == null) {
                // 3.198: hosts that open the ring without
                // the showInternal hook (floating
                // Connections/Finder windows) had no
                // State, so centring/zoom caps never ran
                // and icons blew off-screen. Create it.
                if (!boolField(view, "open")) return;
                s = state(view);
                ringBackdrop(view, true);
            }
            noteCameraMenu297(view);
            LocationMenu305.noteRing305(view);
            s.outlinesDrawnThisFrame = false;
            s.faceInterferenceDrawnThisFrame = false;
            s.afterDrawCallsThisFrame = 0;
            // Defensive: a leaked save from an interrupted
            // frame must not stack transforms.
            if (s.savedCanvas >= 0) {
                canvas.restoreToCount(s.savedCanvas);
                s.savedCanvas = -1;
            }
            long now = SystemClock.uptimeMillis();
            // Bars can reappear on focus/dialog changes;
            // re-hide while ring open (throttled).
            if (boolField(view, "open")
                    && now - s.lastImmersiveMs > 2000L) {
                s.lastImmersiveMs = now;
                setImmersive(view, true);
                if (searchHiddenParent321(
                        intField(view,
                                "parent", -1))) {
                    forceHideSearchFieldOnly292(
                            view,
                            "submenu-330");
                }
            }
            // 3.208 watchdog: hosts that open the
            // ring without showInternal never called
            // startSensors, so no samples ever flowed
            // and depth could not fire. Start once
            // per open (throttled by immersive timer
            // cadence via lastImmersiveMs reuse is
            // avoided; sensorsOn is the latch).
            if (boolField(view, "open")
                    && !s.sensorsOn
                    && !s.sensorWatchdog286
                    && s.depthStepper == null) {
                // 3.286: latch per open -- if
                // start keeps failing this reset
                // the baseline clock every frame.
                s.sensorWatchdog286 = true;
                startSensors(view, s);
                forcePressureZero(view);
            }
            // 3.246 (Tim): entering All apps /
            // Open (recent) apps re-captures the
            // 20% baseline. The transition
            // happens inside choose() with no
            // onOpenSubRing / recalibrate hook,
            // so watch appsMode here and post
            // the recalibration out of draw.
            // 3.259: Open->All (icon inside Open
            // apps) and All->Open are menu
            // changes too, so 1<->2 transitions
            // re-capture as well (delayed,
            // stable-window, rearm-first).
            if (boolField(view, "open")) {
                int parentNow = intField(view,
                        "parent", -1);
                int appsModeNow = intField(view,
                        "appsMode", 0);
                if (appsModeNow != s.lastAppsMode) {
                    int prevAppsMode = s.lastAppsMode;
                    s.lastAppsMode = appsModeNow;
                    if (parentNow == 3
                            && (appsModeNow == 1
                            || appsModeNow == 2)) {
                        final View ringView = view;
                        view.post(() -> {
                            State st = STATES.get(
                                    ringView);
                            if (st != null) {
                                st.submenuLevel = 1;
                            }
                            // 3.286: submenu hook may
                            // already have recalibrated
                            // this same transition;
                            // posting a second reset
                            // restarted the 1.5s clock
                            // late. Fresh calibrate
                            // window = already done.
                            if (st != null
                                    && st.calibrateUntilMs
                                    - SystemClock
                                        .uptimeMillis()
                                    > 1000L) {
                                return;
                            }
                            // 3.351: All->Open is
                            // back (1s, 20% kept);
                            // Open->All / first
                            // apps entry is enter
                            // (1.5s, +20% level 1).
                            if (prevAppsMode == 2
                                    && appsModeNow
                                            == 1) {
                                recalibratePressure(
                                        ringView, 1,
                                        BASELINE_BACK_DELAY_351_MS,
                                        "back-all-to-open");
                            } else {
                                recalibratePressure(
                                        ringView);
                            }
                            StartupGuard.breadcrumb(
                                    ringView
                                            .getContext(),
                                    "apps-baseline-3.246"
                                            + " mode="
                                            + appsModeNow
                                            + " prev="
                                            + prevAppsMode
                                            + " pct=20 "
                                            + appsOpenFirstMarker());
                        });
                    }
                }
            }
            boolean anim = s.animating;
            if (anim && s.startMs == 0L) s.startMs = now;
            if (anim && transitionDone(s.startMs, now,
                    s.durationMs)) {
                s.animating = false;
                anim = false;
            }
            float pScale = s.pressureScale;
            if (!Float.isFinite(pScale)
                    || isCalibrating(s.calibrateUntilMs,
                            now)) {
                pScale = 1f;
            }
            pScale = Math.max(
                    ContinuousPressure.MIN_SCALE,
                    Math.min(ContinuousPressure.MAX_SCALE,
                            pScale));
            // Strong display smoothing (3.193): the
            // continuous zoom preview eases toward its
            // target every frame instead of jumping
            // with each pressure sample; stillness
            // freezes it outright at rest.
            long drawDt = s.lastDrawMs == 0L ? 16L
                    : Math.max(1L, now - s.lastDrawMs);
            s.lastDrawMs = now;
            // 3.223 (Tim): zoom pauses on touch
            // / keyboard use -- display scale
            // frozen where it was, no easing
            // toward pressure target, no snap
            // (magneticSnap already finger-
            // gated; skip it while paused).
            boolean zoomPaused = zoomPausedNow(
                    view, s, now);
            if (!zoomPaused
                    && (!s.stillness.still()
                    || Math.abs(pScale
                            - s.displayScale) > 0.02f)) {
                s.displayScale = smoothScale(
                        s.displayScale, pScale, drawDt);
            }
            pScale = s.displayScale;
            // 3.198: zoom cap on EVERY ring (was search
            // only): front puck never exceeds ~half
            // the view width, icons stay on-screen.
            pScale = Math.min(pScale, searchZoomCap(
                    view.getWidth(),
                    callFloat(view, "puckSize", 0f)));
            if (Math.abs(pScale - s.pressureScale)
                    > 0.002f && boolField(view, "open")) {
                view.postInvalidateOnAnimation();
            }
            if (!zoomPaused) {
                magneticSnap(view, s, pScale, anim,
                        now);
            }
            // 3.189 selected-icon centring on resize.
            float[] center = computeCenter(view, pScale);
            s.centerActive = center != null;
            s.centerDx = center != null ? center[0] : 0f;
            // 3.283 ring centre under tilt: map
            // the front puck point through the
            // same Camera perspective matrix
            // apply3dTilt will concat, and shift
            // dx by the difference so the selected
            // column stays centred at any roll.
            // Defaults/look unchanged (205%/165%/
            // 77deg); only centre math corrected.
            if (center != null
                    && Math.abs(s.tiltRollDeg)
                            >= 0.05f) {
                try {
                    float fcx = center[3];
                    float fcy = center[4];
                    float frontX = fcx
                            + center[5] * pScale;
                    android.graphics.Camera cam =
                            s.tiltCamera;
                    cam.save();
                    cam.setLocation(0f, 0f, -8f);
                    cam.rotateY(s.tiltRollDeg);
                    android.graphics.Matrix m =
                            s.tiltMatrix;
                    m.reset();
                    cam.getMatrix(m);
                    cam.restore();
                    m.preTranslate(-fcx, -fcy);
                    m.postTranslate(fcx, fcy);
                    float[] pt = s.tiltPtScratch;
                    pt[0] = frontX;
                    pt[1] = fcy;
                    m.mapPoints(pt);
                    s.centerDx += tiltDxAdjust283(
                            frontX, pt[0],
                            center[2]);
                } catch (Throwable ignored) {
                }
            }
            s.centerDy = center != null ? center[1] : 0f;
            s.centerBlend = center != null ? center[2] : 0f;
            s.centerCx = floatField(view, "cx",
                    view.getWidth() / 2f);
            s.centerCy = floatField(view, "cy",
                    view.getHeight() / 2f);
            s.centerScale = pScale;
            s.centerShiftX = 0f;
            s.centerShiftY = 0f;
            s.hitsTransformed = false;
            s.prerenderActive = false;
            // 3.207 (Tim): connecting ring BEHIND
            // icons -- hologram arcs/reflection
            // draw here, before drawPucks, never
            // over the top of an icon.
            drawHologram(view, canvas, s);
            // 3.302 revert: no Location map
            // ellipse in beforeDraw. Map is
            // the 3.300 icon-ring disc only,
            // drawn over the selected puck
            // face in afterDraw call 1.
            drawOpenAppsCenterShot(view, canvas, s);
            if (!anim) {
                drawSubmenuOuterRing(view, canvas, s,
                        pScale);
            }
            if (anim) {
                // 3.223 (Tim: previous menu icons
                // hidden, only current ring
                // visible): no prerender bitmap
                // crossfade -- that painted the
                // previous/outgoing ring over the
                // transition. The live current
                // ring zooms on its own below.
                s.prerenderActive = false;
                s.prerenderCaptured = false;
            }
            boolean tilted =
                    Math.abs(s.tiltRollDeg) >= 0.05f;
            if (!anim && !tilted && !s.centerActive
                    && Math.abs(pScale - 1f) < 0.0005f) {
                // 3.228 (Tim): outline behind
                // icons -- drawn here in
                // beforeDraw, pucks paint over.
                if (!s.prerenderActive) {
                    s.outlinesDrawnThisFrame = true;
                    // 3.297: no Location background
                    // disc behind pucks (Tim shot
                    // 746 giant map left of icon);
                    // map draws inside the icon
                    // ring in afterDraw over the
                    // selected puck face.
                    drawIconOutlines(view, canvas,
                            s);
                }
                return;
            }
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f);
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f);
            float scale = pScale;
            float shift = 0f;
            if (anim) {
                float t = (now - s.startMs)
                        / (float) s.durationMs;
                scale *= scaleAt(s.dir, t,
                        zoomAmount(view.getContext()));
                shift = shiftAt(s.dir, t);
                view.postInvalidateOnAnimation();
            }
            s.centerScale = scale;
            s.centerShiftX = (s.pivotX - cx) * shift;
            s.centerShiftY = (s.pivotY - cy) * shift;
            s.savedCanvas = canvas.save();
            if (shift != 0f || s.centerActive) {
                canvas.translate(
                        s.centerDx + s.centerShiftX,
                        s.centerDy + s.centerShiftY);
            }
            apply3dTilt(canvas, s, cx, cy);
            canvas.scale(scale, scale, cx, cy);
            // 3.228 (Tim): outline behind icons.
            // Same transform the pucks will use,
            // but drawn BEFORE them in
            // beforeDraw, so icon faces paint
            // over the outline layers instead of
            // the outlines crossing the icons.
            if (!s.prerenderActive) {
                s.outlinesDrawnThisFrame = true;
                // 3.297: Location map inside the
                // icon ring (afterDraw over the
                // puck face, same transform);
                // nothing behind the pucks.
                drawIconOutlines(view, canvas, s);
            }
        } catch (Throwable t) {
            // Never leave a half-applied transform or a
            // stale save count behind.
            try {
                if (s != null && s.savedCanvas >= 0) {
                    canvas.restoreToCount(s.savedCanvas);
                    s.savedCanvas = -1;
                }
            } catch (Throwable ignored) {
            }
            if (s != null) s.animating = false;
            recordFailure(view, "beforeDraw", t);
        }
    }

    /**
     * Hologram look (3.206, Tim): translucent glow
     * depth layers around the ring, parallax-shifted
     * against tilt/heading, alpha by ambient light.
     * Screen-space, drawn in beforeDraw BEHIND
     * the icons (3.207, Tim: connecting ring
     * behind icons, arcs between icons only,
     * no line over an icon), hit-testing
     * untouched.
     */
    /** Ring icon count for arc segmentation,
     * fallback 12. Never throws. */
    private static int iconCount(View view) {
        // 3.287: main ring 13 items with
        // Location at display index 6.
        if (intField(view, "parent", -1) < 0) {
            return Modules.mainCount294();
        }
        try {
            Object items = cachedField(
                    view.getClass(), "items")
                    .get(view);
            if (items instanceof java.util.List) {
                int n = ((java.util.List<?>) items)
                        .size();
                if (n >= 2 && n <= 64) return n;
            }
        } catch (Throwable ignored) {
        }
        return 12;
    }

    /**
     * Fixed reflection plane Y (3.219, Tim):
     * just below the search bar, in ring-view
     * coordinates. Anchored to the search
     * field's bottom edge when it exists;
     * otherwise a fixed margin above the
     * view bottom. Never derived from ring
     * centre, scale or parallax.
     */
    private static float fixedReflectionY(
            View view, float density) {
        try {
            Context c = view.getContext();
            if (c instanceof Activity) {
                View field = fieldView(
                        (Activity) c,
                        "ringSearchField");
                if (field != null
                        && field.getHeight() > 0) {
                    int[] ringLoc = new int[2];
                    int[] fieldLoc = new int[2];
                    view.getLocationOnScreen(ringLoc);
                    field.getLocationOnScreen(
                            fieldLoc);
                    float y = fieldLoc[1]
                            + field.getHeight()
                            - ringLoc[1]
                            + 6f * density;
                    // 3.227: clamp into visible
                    // band below search bar.
                    return reflectionBandY(y,
                            view.getHeight(), density);
                }
            }
        } catch (Throwable ignored) {
        }
        return reflectionBandY(
                view.getHeight() - 18f * density,
                view.getHeight(), density);
    }

    /** Reflection flash rate (3.227, Tim:
     * flashing reflection at different rate):
     * slower than every outline colour and
     * the 1.11Hz ring pulse, rising gently
     * with rotation speed, capped 1.5Hz.
     * Pure, harness-tested. */
    public static float reflectionPulseRateHz(
            float speedItemsPerSec) {
        float speed = Float.isFinite(speedItemsPerSec)
                ? Math.min(30f,
                        Math.abs(speedItemsPerSec))
                : 0f;
        return Math.min(1.5f,
                (0.62f + 0.025f * speed)
                        * InterferenceDebug
                                .pct("reflRate"));
    }

    /** Reflection plane Y (3.227, Tim: don't
     * see reflection). Search bar sits at the
     * screen bottom, so a plane literally
     * below its bottom edge is offscreen /
     * hidden behind it -- that is why it was
     * invisible. Clamp the plane so a visible
     * band of reflection always shows below
     * the search bar: plane no lower than
     * 72dp above view bottom, never above
     * mid-screen. Pure, harness-tested. */
    public static float reflectionBandY(
            float searchBottomY, float viewHeight,
            float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float h = Float.isFinite(viewHeight)
                && viewHeight > 0f
                ? viewHeight : 0f;
        float y = Float.isFinite(searchBottomY)
                ? searchBottomY : h - 18f * d;
        float maxY = h - 72f * d;
        float minY = h * 0.55f;
        if (maxY < minY) maxY = minY;
        return Math.max(minY, Math.min(maxY, y));
    }

    /** Advance outline flash phases (3.227).
     * Rotation speed measured from the actual
     * spin offset delta, so tilt, touch drag
     * and fling all drive the rates; smoothed
     * (tau ~180ms) and clamped, phase
     * integrated so rate changes never jump.
     * Called from drawHologram (beforeDraw)
     * and drawIconOutlines (afterDraw) in the
     * same frame: second call sees dt~0 and
     * advances nothing. Long gaps (ring
     * closed/reopened) reset the clock. */
    private static void advanceOutlinePulse(
            View view, State s, long nowMs) {
        float offset = spinOffset(view);
        if (s.outlinePulseLastMs == 0L
                || nowMs - s.outlinePulseLastMs
                        > 250L
                || nowMs < s.outlinePulseLastMs) {
            s.outlinePulseLastMs = nowMs;
            s.outlineLastOffset = offset;
            s.outlineSpeedSmooth = 0f;
            return;
        }
        double dt = (nowMs
                - s.outlinePulseLastMs) / 1000.0;
        s.outlinePulseLastMs = nowMs;
        if (dt <= 0.0) return;
        float inst = 0f;
        if (Float.isFinite(s.outlineLastOffset)) {
            inst = (float) Math.max(-30.0,
                    Math.min(30.0,
                            (offset
                                    - s.outlineLastOffset)
                                    / dt));
        }
        s.outlineLastOffset = offset;
        double f = 1.0 - Math.exp(-dt / 0.18);
        s.outlineSpeedSmooth += (inst
                - s.outlineSpeedSmooth) * (float) f;
        if (inst == 0f && Math.abs(
                s.outlineSpeedSmooth) < 0.02f) {
            s.outlineSpeedSmooth = 0f;
        }
        for (int c = 0; c < 3; c++) {
            s.outlinePhase[c] = (s.outlinePhase[c]
                    + outlinePhaseAdvance(c, dt,
                            s.outlineSpeedSmooth))
                    % (2.0 * Math.PI);
        }
        s.reflectionPhase = (s.reflectionPhase
                + 2.0 * Math.PI
                        * reflectionPulseRateHz(
                                s.outlineSpeedSmooth)
                        * dt) % (2.0 * Math.PI);
        // 3.229: selected-icon interference
        // beat, slower than display rate.
        s.selectedInterferencePhase =
                (s.selectedInterferencePhase
                + 2.0 * Math.PI
                        * selectedInterferenceRateHz(
                                displayRefreshHz(view))
                        * dt) % (2.0 * Math.PI);
        // 3.232: face lines at refresh-1Hz
        // (59Hz on 60Hz), aliasing to a 1Hz
        // holographic beat per frame.
        float faceHz = displayRefreshHz(view);
        s.faceInterferencePhase =
                (s.faceInterferencePhase
                + 2.0 * Math.PI
                        * faceInterferenceRateHz(
                                faceHz)
                        * dt) % (2.0 * Math.PI);
        for (int sec = 0; sec < 3; sec++) {
            s.faceSectionPhase[sec] =
                    (s.faceSectionPhase[sec]
                    + 2.0 * Math.PI
                            * sectionRateHz257(
                                    faceHz, sec)
                            * dt)
                            % (2.0 * Math.PI);
        }
        // 3.260: full-screen scanlines flash
        // at nearly double refresh
        // (2*refresh-1Hz, Tim).
        s.screenScanPhase =
                (s.screenScanPhase
                + 2.0 * Math.PI
                        * screenScanRateHz260(
                                faceHz)
                        * dt) % (2.0 * Math.PI);
    }

    /** Actual display refresh rate Hz for the
     * sub-display interference beat; 60 when
     * the view has no display yet. */
    private static float displayRefreshHz(
            View view) {
        try {
            android.view.Display d =
                    view.getDisplay();
            if (d != null) {
                float hz = d.getRefreshRate();
                if (Float.isFinite(hz)
                        && hz >= 24f
                        && hz <= 480f) {
                    return hz;
                }
            }
        } catch (Throwable ignored) {
        }
        return 60f;
    }

    private static void drawHologram(View view,
                                     Canvas canvas,
                                     State s) {
        try {
            if (!boolField(view, "open")) return;
            InterferenceDebug.ensureLoaded(
                    view.getContext());
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f)
                    + s.centerDx;
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f)
                    + s.centerDy;
            float rx = callFloat(view, "platformRx", 0f);
            float ry = callFloat(view, "platformRy", 0f);
            if (rx <= 10f || ry <= 10f) return;
            float scale = Math.max(0.6f,
                    Math.min(1.6f, s.displayScale));
            int baseAlpha = hologramAlpha(
                    s.ambientLux);
            // 3.329: holographic pack cleaner --
            // backdrop arcs/moire/rays calmer so
            // spectrum icons read, no trails.
            boolean holo329 = HolographicIcons328
                    .selectedByPack();
            if (holo329) {
                baseAlpha = baseAlpha * 2 / 5;
            }
            // 3.226 dimensional pulse: rings and
            // reflection in opposite phase.
            long pulseNow = SystemClock
                    .uptimeMillis();
            advanceOutlinePulse(view, s, pulseNow);
            int ringAlpha = pulseAlpha(baseAlpha,
                    pulseNow, 0f,
                    HOLO_RING_PULSE_AMP);
            int reflAlpha = pulseAlpha(baseAlpha,
                    pulseNow, (float) Math.PI,
                    HOLO_REFL_PULSE_AMP);
            // Keep the pulse animating while the
            // ring is open (draw is otherwise
            // event-driven when still). 3.283:
            // settled ring redraws pulse at ~30fps
            // instead of every vsync; spin/tilt/
            // zoom movement keeps full rate. This
            // was a full hologram redraw at panel
            // rate forever while the ring sat open.
            float holoOffNow = spinOffset(view);
            boolean holoIdle = holoIdleFrame(
                    Float.isNaN(s.lastHoloOffset)
                            ? 1f : holoOffNow
                                    - s.lastHoloOffset,
                    Float.isNaN(s.lastHoloTilt)
                            ? 1f : s.tiltRollDeg
                                    - s.lastHoloTilt,
                    Float.isNaN(s.lastHoloScale)
                            ? 1f : s.displayScale
                                    - s.lastHoloScale,
                    s.animating);
            s.lastHoloOffset = holoOffNow;
            s.lastHoloTilt = s.tiltRollDeg;
            s.lastHoloScale = s.displayScale;
            if (!holoIdle) {
                s.lastHoloFrameMs = pulseNow;
                view.postInvalidateOnAnimation();
            } else if (!s.holoFramePosted) {
                long wait = 33L - (pulseNow
                        - s.lastHoloFrameMs);
                s.holoFramePosted = true;
                s.lastHoloFrameMs = pulseNow
                        + Math.max(0L, wait);
                view.postDelayed(s.holoInvalidate,
                        Math.max(0L, wait));
            }
            Paint paint = s.holoPaint;
            paint.setStyle(Paint.Style.STROKE);
            // 3.255: hoist per-frame values that
            // were re-read (reflection) inside
            // every layer loop, and precompute
            // icon arc angles once -- the same
            // atan2/sin/cos set was recomputed
            // for all 3 depth layers + 3
            // chromatic layers.
            int holoIcons = iconCount(view);
            float holoSeg = 360f / holoIcons;
            float holoPuck = callFloat(view,
                    "puckSize", 88f);
            float holoOffset = holoOffNow;
            if (s.arcStartScratch.length < holoIcons) {
                s.arcStartScratch =
                        new float[holoIcons];
                s.arcSweepScratch =
                        new float[holoIcons];
            }
            float[] arcStart = s.arcStartScratch;
            float[] arcSweep = s.arcSweepScratch;
            for (int i = 0; i < holoIcons; i++) {
                double a0 = Math.toRadians(
                        (i - holoOffset) * holoSeg);
                double a1 = Math.toRadians(
                        (i + 1 - holoOffset)
                                * holoSeg);
                float start = (float) Math
                        .toDegrees(Math.atan2(
                                Math.sin(a0) * ry,
                                Math.cos(a0) * rx));
                float end = (float) Math
                        .toDegrees(Math.atan2(
                                Math.sin(a1) * ry,
                                Math.cos(a1) * rx));
                float sweep = end - start;
                while (sweep < 0f) sweep += 360f;
                arcStart[i] = start;
                arcSweep[i] = sweep;
            }
            // Back-to-front depth layers.
            for (int layer = 3; layer >= 1; layer--) {
                float f = scale
                        * (1f + layer * 0.09f);
                float ox = s.holoParallaxX * layer
                        / 1.5f;
                float oy = s.holoParallaxY * layer
                        / 1.5f;
                paint.setStrokeWidth(2.5f + layer);
                paint.setColor(InterferenceDebug.cyanColor());
                int arcBaseAlpha = Math.max(12,
                        pulseAlpha(baseAlpha,
                                pulseNow,
                                layer * 0.45f,
                                HOLO_RING_PULSE_AMP)
                                / (layer + 1));
                paint.setAlpha(arcBaseAlpha);
                // Arcs between icons only (3.207):
                // segment per icon, gap at each
                // icon so no line crosses it.
                int icons = holoIcons;
                float seg = holoSeg;
                // Attach at icon left/right sides
                // (3.207, Tim): gap = puck angular
                // radius, arcs aligned to actual
                // icon angles (spin offset), canvas
                // angle via ellipse atan2 mapping.
                float puck = holoPuck;
                float gap = 2f * arcAttachGapDeg(
                        puck * scale,
                        (rx + ry) * 0.5f * f);
                gap = Math.min(seg * 0.85f, gap);
                android.graphics.RectF oval =
                        s.scratchRect;
                oval.set(cx + ox - rx * f,
                        cy + oy - ry * f,
                        cx + ox + rx * f,
                        cy + oy + ry * f);
                for (int i = 0; i < icons; i++) {
                    float[] arc = arcBetweenIcons(
                            arcStart[i],
                            arcSweep[i], gap);
                    if (arc[1] > 0.5f) {
                        // 3.284: back segments fade
                        // to 5% (left cusp gone).
                        paint.setAlpha(
                                arcDepthAlpha284(
                                        arcBaseAlpha,
                                        arcDepthF284(
                                                arc[0]
                                                + arc[1]
                                                / 2f)));
                        canvas.drawArc(oval, arc[0],
                                arc[1], false, paint);
                    }
                }
            }
            // 3.225 (Tim: as much hologram as
            // possible): chromatic pink/yellow/
            // blue arc layers offset against
            // tilt, depth tick marks, and
            // scanlines across the ring ellipse.
            // Behind icons, arcs only between
            // icons (same gaps as above).
            {
                int icons2 = holoIcons;
                float seg2 = holoSeg;
                float puck2 = holoPuck;
                float offset2 = holoOffset;
                for (int c = 0; c < 3; c++) {
                    float[] off = iconOutlineOffset(
                            c, s.tiltRollDeg, 2.2f);
                    float f2 = scale
                            * (1f + c * 0.035f);
                    float gap2 = Math.min(
                            seg2 * 0.85f,
                            2f * arcAttachGapDeg(
                                    puck2 * scale,
                                    (rx + ry) * 0.5f
                                            * f2));
                    android.graphics.RectF oval2 =
                            s.scratchRect;
                    oval2.set(cx + off[0] * 2f
                                    - rx * f2,
                            cy + off[1] * 2f
                                    - ry * f2,
                            cx + off[0] * 2f
                                    + rx * f2,
                            cy + off[1] * 2f
                                    + ry * f2);
                    paint.setStrokeWidth(1.6f);
                    paint.setColor(
                            iconOutlineColor(c));
                    // 3.227: chromatic arcs flash
                    // at their colour's outline
                    // rate (rotation-speed based).
                    int chromaBaseAlpha = Math.min(
                            holo329 ? 55 : 150,
                            outlinePulseAlpha(baseAlpha,
                                    c, s.outlinePhase[c],
                                    s.outlineSpeedSmooth));
                    paint.setAlpha(chromaBaseAlpha);
                    for (int i = 0; i < icons2;
                            i++) {
                        float[] arc =
                                arcBetweenIcons(
                                        arcStart[i],
                                        arcSweep[i],
                                        gap2);
                        if (arc[1] > 0.5f) {
                            paint.setAlpha(
                                    arcDepthAlpha284(
                                            chromaBaseAlpha,
                                            arcDepthF284(
                                                    arc[0]
                                                    + arc[1]
                                                    / 2f)));
                            canvas.drawArc(oval2,
                                    arc[0], arc[1],
                                    false, paint);
                        }
                    }
                }
                // Depth ticks at each icon angle,
                // length by depth (front long).
                paint.setColor(InterferenceDebug.cyanColor());
                for (int i = 0; i < icons2; i++) {
                    double a = (i - offset2) * 2.0
                            * Math.PI / icons2;
                    float depthF = (float)
                            ((Math.cos(a) + 1.0)
                                    / 2.0);
                    float x0 = cx + (float)
                            (Math.cos(a) * rx
                                    * scale * 1.13f);
                    float y0 = cy + (float)
                            (Math.sin(a) * ry
                                    * scale * 1.13f);
                    float x1 = cx + (float)
                            (Math.cos(a) * rx
                                    * scale
                                    * (1.13f + 0.05f
                                            + depthF
                                            * 0.09f));
                    float y1 = cy + (float)
                            (Math.sin(a) * ry
                                    * scale
                                    * (1.13f + 0.05f
                                            + depthF
                                            * 0.09f));
                    paint.setStrokeWidth(1.4f);
                    paint.setAlpha(30 + Math.round(
                            depthF * 110f));
                    canvas.drawLine(x0, y0, x1, y1,
                            paint);
                }
                // Scanlines: faint horizontal
                // lines clipped to ring ellipse,
                // drifting slowly with time.
                float dens2 = view.getResources()
                        .getDisplayMetrics().density;
                float step = Math.max(3f,
                        7f * dens2
                        * InterferenceDebug
                                .pct("scanSpacing"));
                float drift = (SystemClock
                        .uptimeMillis() / 40L)
                        % (long) step;
                paint.setStrokeWidth(1f);
                paint.setColor(InterferenceDebug.cyanColor());
                // 3.324: ellipse scanlines removed
                // (selected icon only).
                int scanA = 0;
                paint.setAlpha(scanA);
                for (float y = scanA <= 0
                                ? cy + ry * scale
                                : cy - ry * scale
                        + drift;
                        y < cy + ry * scale;
                        y += step) {
                    float t = (y - cy)
                            / (ry * scale);
                    if (t <= -1f || t >= 1f) {
                        continue;
                    }
                    float half = rx * scale
                            * (float) Math.sqrt(
                                    1f - t * t);
                    canvas.drawLine(cx - half, y,
                            cx + half, y, paint);
                }
                paint.setAlpha(255);
            }
            // 3.207 (Tim): center dot removed --
            // no hub glow circle at ring centre.
            // Reflection (3.219, Tim): FIXED
            // below the search bar. It does not
            // move with the ring -- no centre
            // shift, no pressure scale, no
            // parallax. The plane stays put and
            // only the mirrored arcs rotate
            // (opposite the ring spin), so it
            // just reflects the ring.
            float density = view.getResources()
                    .getDisplayMetrics().density;
            float mirrorY = fixedReflectionY(view,
                    density);
            float rcx = view.getWidth() / 2f;
            int icons = iconCount(view);
            float seg = 360f / Math.max(1, icons);
            float offset = spinOffset(view);
            for (int layer = InterferenceDebug
                            .flag("reflection")
                            && InterferenceDebug
                                    .flag("enabled")
                            ? 4 : 0;
                    layer >= 1;
                    layer--) {
                float f = 1f + layer * 0.045f;
                // Fit the visible band below the
                // search bar (3.227): squash so
                // the ellipse ends on screen.
                float band = Math.max(
                        36f * density,
                        view.getHeight() - mirrorY);
                float squash = Math.min(
                        0.30f - layer * 0.035f,
                        band * 0.85f
                                / Math.max(1f, ry * f));
                float rcy = mirrorY
                        + layer * band * 0.10f;
                paint.setStyle(Paint.Style.STROKE);
                // 3.228: thicker lines.
                paint.setStrokeWidth(
                        Math.max(4.5f, 9.5f - layer));
                // Holographic reflection: pink/
                // yellow/blue layers (cyan core),
                // flashing at the reflection's
                // own rate, brighter than 3.226
                // (was alpha 15-50, invisible).
                paint.setColor(layer == 1
                        ? 0xFF35E0FF
                        : iconOutlineColor(layer % 3));
                // 3.228: brighter lines
                // (reflectionLineAlpha).
                paint.setAlpha(reflectionLineAlpha(
                        outlinePulseAlpha(255,
                                layer % 3,
                                s.reflectionPhase
                                        + layer * 0.45,
                                s.outlineSpeedSmooth),
                        layer));
                android.graphics.RectF roval =
                        new android.graphics.RectF(
                                rcx - rx * f,
                                rcy - ry * f * squash,
                                rcx + rx * f,
                                rcy + ry * f * squash);
                // Mirrored arc segments: spin
                // reversed, gaps at icon angles.
                float puck = callFloat(view,
                        "puckSize", 88f);
                float gap = Math.min(seg * 0.85f,
                        2f * arcAttachGapDeg(puck,
                                (rx + ry) * 0.5f * f));
                for (int i = 0; i < icons; i++) {
                    double a0 = Math.toRadians(
                            (i + offset) * seg);
                    double a1 = Math.toRadians(
                            (i + 1 + offset) * seg);
                    float start = (float) Math
                            .toDegrees(Math.atan2(
                                    Math.sin(a0) * ry
                                            * squash,
                                    Math.cos(a0) * rx));
                    float end = (float) Math
                            .toDegrees(Math.atan2(
                                    Math.sin(a1) * ry
                                            * squash,
                                    Math.cos(a1) * rx));
                    float sweep = end - start;
                    while (sweep < 0f) sweep += 360f;
                    float[] arc = arcBetweenIcons(
                            start, sweep, gap);
                    if (arc[1] > 0.5f) {
                        // 3.228 glow underlay.
                        int coreA = paint.getAlpha();
                        float coreW =
                                paint.getStrokeWidth();
                        paint.setAlpha(coreA / 3);
                        paint.setStrokeWidth(
                                coreW + 7f);
                        canvas.drawArc(roval, arc[0],
                                arc[1], false, paint);
                        paint.setAlpha(coreA);
                        paint.setStrokeWidth(coreW);
                        canvas.drawArc(roval, arc[0],
                                arc[1], false, paint);
                    }
                }
            }
            // Reflection sheen: fixed streaks on
            // the fixed plane, fading.
            paint.setStyle(Paint.Style.STROKE);
            for (int i = -2; i <= 2; i++) {
                float sx = rcx + i * rx * 0.36f;
                paint.setStrokeWidth(3f);
                paint.setColor(InterferenceDebug.cyanColor());
                paint.setAlpha(reflectionLineAlpha(
                        outlinePulseAlpha(255, 2,
                                s.reflectionPhase,
                                s.outlineSpeedSmooth),
                        Math.abs(i) + 1));
                canvas.drawLine(sx,
                        mirrorY - ry * 0.06f,
                        sx, mirrorY + ry * 0.22f,
                        paint);
            }
            // Interference lines (3.228, Tim:
            // interference lines make it come
            // off screen): pink/blue moire fringe
            // ellipses with offset centres (the
            // beat pattern between them reads as
            // projection depth) plus fringe lines
            // running out past the ring to the
            // screen edges, brightest at the
            // front icon, so the hologram looks
            // projected off the glass toward
            // the viewer. Behind icons, capped
            // alpha, no strobe (reflection rate).
            {
                float densI = density;
                // 3.238 (Tim: more interference
                // lines create hologram): 7
                // moire layers, all three
                // colours (yellow joins pink/
                // blue), tighter spacing.
                for (int layer = 0;
                        layer < (InterferenceDebug
                                .flag("moire")
                                && InterferenceDebug
                                        .flag("enabled")
                                ? (holo329 ? 2
                                        : InterferenceDebug
                                        .get("moireLayers"))
                                : 0);
                        layer++) {
                    float fI = scale * (1.03f
                            + layer * 0.038f
                            * InterferenceDebug
                                    .pct("moireSpread"));
                    for (int c = 0; c < 3; c++) {
                        float dir = c == 0 ? -1f
                                : c == 1 ? 0f : 1f;
                        float oxI = dir * (3f + layer
                                * 2.5f) * densI
                                * InterferenceDebug
                                        .pct("moireSpread")
                                + s.holoParallaxX
                                        * 0.35f;
                        float oyI = dir * (2f + layer
                                * 1.5f) * densI;
                        paint.setStyle(
                                Paint.Style.STROKE);
                        paint.setStrokeWidth(1.3f
                                * InterferenceDebug
                                        .pct("lineWidth"));
                        paint.setColor(
                                iconOutlineColor(c));
                        paint.setAlpha(
                                interferenceAlpha(0.75f,
                                        layer));
                        canvas.drawOval(
                                cx + oxI - rx * fI,
                                cy + oyI - ry * fI,
                                cx + oxI + rx * fI,
                                cy + oyI + ry * fI,
                                paint);
                    }
                }
                // Fringe rays out to screen edges
                // from front half of ring.
                int iconsI = iconCount(view);
                float offsetI = spinOffset(view);
                for (int i = 0; i < iconsI; i++) {
                    double a = (i - offsetI) * 2.0
                            * Math.PI / iconsI;
                    float front = (float)
                            ((Math.cos(a) + 1.0)
                                    / 2.0);
                    if (front < (holo329
                                    ? 2f : 0.55f)
                            || !InterferenceDebug
                                    .flag("rays")
                            || !InterferenceDebug
                                    .flag("enabled")) {
                        continue;
                    }
                    float x0 = cx + (float)
                            (Math.cos(a) * rx * scale
                                    * 1.10f);
                    float y0 = cy + (float)
                            (Math.sin(a) * ry * scale
                                    * 1.10f);
                    float rayLen = 0.75f
                            * InterferenceDebug
                                    .pct("rayLength");
                    float x1 = cx + (float)
                            (Math.cos(a)
                                    * view.getWidth()
                                    * rayLen);
                    float y1 = cy + (float)
                            (Math.sin(a)
                                    * view.getHeight()
                                    * rayLen);
                    for (int c = 0; c < 3; c++) {
                        float dir = c == 0 ? -1f
                                : c == 1 ? 0f : 1f;
                        paint.setStrokeWidth(1.2f
                                * InterferenceDebug
                                        .pct("lineWidth"));
                        paint.setColor(
                                iconOutlineColor(c));
                        paint.setAlpha(
                                InterferenceDebug
                                        .scaleAlpha(
                                interferenceAlpha(front,
                                        c == 0 ? 1 : 2),
                                        "rayAlpha",
                                        255));
                        canvas.drawLine(
                                x0 + dir * 2f * densI,
                                y0, x1 + dir * 5f
                                        * densI,
                                y1, paint);
                    }
                }
                paint.setAlpha(255);
            }
            // Top rotation platform (3.228, Tim:
            // bottom rotation platform should be
            // on the top as well): same platform
            // mirrored to the top band -- same
            // layers, colours, brighter lines,
            // glow, reflection-rate flash; arcs
            // vertically mirrored so it hangs
            // from the top like the bottom one
            // rises above the search bar.
            {
                float topY = topPlatformY(
                        view.getHeight(), mirrorY,
                        density);
                float band = Math.max(
                        36f * density,
                        view.getHeight() - mirrorY);
                for (int layer = InterferenceDebug
                                .flag("reflection")
                                && InterferenceDebug
                                        .flag("enabled")
                                ? 4 : 0;
                        layer >= 1;
                        layer--) {
                    float f = 1f + layer * 0.045f;
                    float squash = Math.min(
                            0.30f - layer * 0.035f,
                            band * 0.85f
                                    / Math.max(1f,
                                            ry * f));
                    float tcy = topY
                            - layer * band * 0.10f;
                    paint.setStyle(
                            Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(
                            4.5f, 9.5f - layer));
                    paint.setColor(layer == 1
                            ? 0xFF35E0FF
                            : iconOutlineColor(
                                    layer % 3));
                    paint.setAlpha(
                            reflectionLineAlpha(
                            outlinePulseAlpha(255,
                                    layer % 3,
                                    s.reflectionPhase
                                            + layer * 0.45,
                                    s.outlineSpeedSmooth),
                            layer));
                    android.graphics.RectF toval =
                            s.scratchRect;
                    toval.set(rcx - rx * f,
                            tcy - ry * f * squash,
                            rcx + rx * f,
                            tcy + ry * f * squash);
                    float puck = callFloat(view,
                            "puckSize", 88f);
                    float gap = Math.min(
                            seg * 0.85f,
                            2f * arcAttachGapDeg(puck,
                                    (rx + ry) * 0.5f
                                            * f));
                    for (int i = 0; i < icons;
                            i++) {
                        double a0 = Math.toRadians(
                                (i + offset) * seg);
                        double a1 = Math.toRadians(
                                (i + 1 + offset)
                                        * seg);
                        float start = (float) Math
                                .toDegrees(Math.atan2(
                                        Math.sin(a0) * ry
                                                * squash,
                                        Math.cos(a0)
                                                * rx));
                        float end = (float) Math
                                .toDegrees(Math.atan2(
                                        Math.sin(a1) * ry
                                                * squash,
                                        Math.cos(a1)
                                                * rx));
                        float sweep = end - start;
                        while (sweep < 0f) {
                            sweep += 360f;
                        }
                        float[] arc =
                                arcBetweenIcons(
                                        start, sweep,
                                        gap);
                        if (arc[1] > 0.5f) {
                            // Vertical mirror.
                            float mStart = -arc[0]
                                    - arc[1];
                            int coreA =
                                    paint.getAlpha();
                            float coreW = paint
                                    .getStrokeWidth();
                            paint.setAlpha(
                                    coreA / 3);
                            paint.setStrokeWidth(
                                    coreW + 7f);
                            canvas.drawArc(toval,
                                    mStart, arc[1],
                                    false, paint);
                            paint.setAlpha(coreA);
                            paint.setStrokeWidth(
                                    coreW);
                            canvas.drawArc(toval,
                                    mStart, arc[1],
                                    false, paint);
                        }
                    }
                }
                // Top sheen streaks, mirrored.
                for (int i = -2; i <= 2; i++) {
                    float sx = rcx + i * rx * 0.36f;
                    paint.setStrokeWidth(3f);
                    paint.setColor(InterferenceDebug.cyanColor());
                    paint.setAlpha(
                            reflectionLineAlpha(
                            outlinePulseAlpha(255, 2,
                                    s.reflectionPhase,
                                    s.outlineSpeedSmooth),
                            Math.abs(i) + 1));
                    canvas.drawLine(sx,
                            topY + ry * 0.06f,
                            sx, topY - ry * 0.22f,
                            paint);
                }
            }
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Submenu outer ring (3.212, Tim): the
     * selected parent icon is surrounded by a
     * prerendered/preloaded ring of its submenu
     * icons -- the submenu icons make up the
     * outer ring of that menu, visible before
     * entering, solidifying as pressure zoom
     * pulls toward the enter band. Items are
     * preloaded once per front item (cached in
     * State), never queried per frame. Drawn in
     * beforeDraw behind the pucks, so the
     * parent icon stays on top at the centre
     * of its submenu ring. Main ring only:
     * nested options menus have no itemsFor
     * mapping for their front item.
     */
    /**
     * Selected app screenshot centered in the
     * Open apps ring (3.219, Tim): stored task
     * shot (TaskShots, captured on app
     * close/minimize via helper) drawn in a
     * rounded rect at ring centre, behind the
     * pucks. Cached per package (negative
     * results too, refreshed every 15s) so
     * draw never hits disk per frame. No shot
     * (helper not paired / secure window) =
     * nothing drawn, ring unchanged.
     */
    private static void drawOpenAppsCenterShot(
            View view, Canvas canvas, State s) {
        try {
            if (!boolField(view, "open")
                    || intField(view, "parent", -1)
                            != 3
                    || intField(view, "appsMode", -1)
                            != 1) {
                return;
            }
            Method frontM = view.getClass()
                    .getDeclaredMethod("frontIndex");
            frontM.setAccessible(true);
            Object fr = frontM.invoke(view);
            int front = fr instanceof Number
                    ? ((Number) fr).intValue() : -1;
            java.lang.reflect.Field itemsF = view
                    .getClass()
                    .getDeclaredField("items");
            itemsF.setAccessible(true);
            Object itemsObj = itemsF.get(view);
            if (!(itemsObj instanceof
                    java.util.List)) {
                return;
            }
            java.util.List<?> items =
                    (java.util.List<?>) itemsObj;
            if (front < 0 || front >= items.size()) {
                return;
            }
            Object item = items.get(front);
            Object action = item.getClass()
                    .getField("action").get(item);
            if (action == null) return;
            Object pkgObj = action.getClass()
                    .getField("text").get(action);
            if (!(pkgObj instanceof String)) return;
            String pkg = (String) pkgObj;
            long nowMs = SystemClock.uptimeMillis();
            if (!pkg.equals(s.centerShotPkg)
                    || nowMs - s.centerShotAtMs
                            > 15000L) {
                s.centerShotPkg = pkg;
                s.centerShotAtMs = nowMs;
                s.centerShot = TaskShots.get(
                        view.getContext(), pkg);
            }
            android.graphics.Bitmap shot =
                    s.centerShot;
            if (shot == null || shot.isRecycled()) {
                return;
            }
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f);
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f);
            float rx = callFloat(view,
                    "platformRx", 0f);
            float ry = callFloat(view,
                    "platformRy", 0f);
            if (rx <= 10f || ry <= 10f) return;
            float density = view.getResources()
                    .getDisplayMetrics().density;
            float maxW = rx * 1.15f;
            float maxH = ry * 1.35f;
            float scale = Math.min(
                    maxW / shot.getWidth(),
                    maxH / shot.getHeight());
            float w = shot.getWidth() * scale;
            float h = shot.getHeight() * scale;
            android.graphics.RectF dst =
                    new android.graphics.RectF(
                            cx - w / 2f, cy - h / 2f,
                            cx + w / 2f, cy + h / 2f);
            int save = canvas.save();
            try {
                android.graphics.Path clip =
                        new android.graphics.Path();
                clip.addRoundRect(dst,
                        18f * density,
                        18f * density,
                        android.graphics.Path
                                .Direction.CW);
                canvas.clipPath(clip);
                Paint paint = s.prerenderPaint;
                paint.setAlpha(235);
                canvas.drawBitmap(shot, null, dst,
                        paint);
                paint.setAlpha(255);
            } finally {
                canvas.restoreToCount(save);
            }
            Paint border = s.holoPaint;
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(
                    Math.max(1.5f, density));
            border.setColor(0xFF35E0FF);
            border.setAlpha(160);
            canvas.drawRoundRect(dst,
                    18f * density, 18f * density,
                    border);
            border.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }

    /** 3.345: live Apps mini-ring refresh. */
    private static void refreshAppsMini345(
            View view, State s, Object source,
            int displayIdx, int front) {
        try {
            long now = SystemClock.uptimeMillis();
            long gen = OpenApps.generation345();
            if (s.preloadByParent[displayIdx] != null
                    && gen == s.appsOuterGen345
                    && now - s.appsOuterAtMs < 800L) {
                return;
            }
            s.appsOuterAtMs = now;
            s.appsOuterGen345 = gen;
            Method itemsFor = source.getClass()
                    .getMethod("itemsFor", int.class);
            Object items = itemsFor.invoke(source, 3);
            if (items instanceof java.util.List) {
                java.util.List<?> list =
                        (java.util.List<?>) items;
                StringBuilder sig =
                        new StringBuilder();
                for (Object o : list) {
                    if (o instanceof RingItems.Item) {
                        RingItems.Item it =
                                (RingItems.Item) o;
                        sig.append(it.label).append('|')
                                .append(it.lockKey)
                                .append('|')
                                .append(it.closeTaskId)
                                .append(';');
                    }
                }
                String sigStr = sig.toString();
                if (!sigStr.equals(s.appsOuterSig345)
                        || s.preloadByParent[displayIdx]
                                == null) {
                    s.appsOuterSig345 = sigStr;
                    s.preloadByParent[displayIdx] = list;
                    s.appsOuterRecent = list;
                    StartupGuard.breadcrumb(
                            view.getContext(),
                            OpenApps.MARKER345
                                    + " open="
                                    + Math.max(0,
                                            list.size() - 2));
                }
            }
            s.preloadDone[displayIdx] = true;
            // Keep refreshing while Apps is the
            // selected front icon even if no
            // sensor frame arrives.
            if (front == displayIdx) {
                view.postDelayed(
                        () -> view.invalidate(), 850L);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void drawSubmenuOuterRing(
            View view, Canvas canvas, State s,
            float pScale) {
        try {
            if (!boolField(view, "open")) return;
            int parentIdx = intField(view,
                    "parent", -1);
            // 3.223 (Tim: icons in previous
            // menus hidden, only current menu
            // ring visible): outer mini-rings
            // draw ONLY on the main ring. Inside
            // any submenu the current ring's
            // icons are the only icons shown --
            // no parent/previous-menu icons and
            // no next-level mini icons around
            // them. (Supersedes showing outer
            // rings inside Apps parent 3 /
            // Settings parent 6; main-ring
            // Apps/Settings icons keep theirs.)
            if (!outerRingVisible(parentIdx)) {
                return;
            }
            boolean appsMenu = false;
            boolean settingsMenu = false;
            if (settingsMenu && intField(view,
                    "optionsParent", -1) >= 0) {
                return;
            }
            Method frontM = view.getClass()
                    .getDeclaredMethod("frontIndex");
            frontM.setAccessible(true);
            Object fr = frontM.invoke(view);
            int front = fr instanceof Number
                    ? ((Number) fr).intValue() : -1;
            int menuCount = appsMenu ? 2
                    : settingsMenu
                            ? SettingsRing
                                    .categories()
                                    .length
                            : iconCount(view);
            if (menuCount < 2 || menuCount > 32) {
                menuCount = 15;
            }
            // Preload every menu item's submenu
            // once (3.212, Tim: submenu outer ring
            // for each menu item).
            Object source = null;
            try {
                java.lang.reflect.Field sf = view
                        .getClass()
                        .getDeclaredField("source");
                sf.setAccessible(true);
                source = sf.get(view);
            } catch (Throwable ignored) {
            }
            if (settingsMenu) {
                String[] cats = SettingsRing
                        .categories();
                for (int i = 0; i < cats.length
                        && i < menuCount; i++) {
                    if (s.settingsOuter[i]
                            == null) {
                        s.settingsOuter[i] =
                                SettingsRing
                                        .optionItems(
                                                view
                                                .getContext(),
                                                cats[i]);
                    }
                }
            } else if (source != null && appsMenu) {
                long nowMs = SystemClock
                        .uptimeMillis();
                if (s.appsOuterRecent == null
                        || nowMs - s.appsOuterAtMs
                                > 15000L) {
                    s.appsOuterAtMs = nowMs;
                    try {
                        Method m = source.getClass()
                                .getMethod(
                                        "appsItemsFor",
                                        int.class);
                        Object recent = m.invoke(
                                source, 1);
                        if (recent instanceof
                                java.util.List) {
                            s.appsOuterRecent =
                                    (java.util.List<?>)
                                            recent;
                        }
                        Object all = m.invoke(
                                source, 2);
                        if (all instanceof
                                java.util.List) {
                            s.appsOuterAll =
                                    (java.util.List<?>)
                                            all;
                        }
                        StartupGuard.breadcrumb(
                                view.getContext(),
                                "apps-outer-3.213"
                                + " recent="
                                + (s.appsOuterRecent
                                        == null ? -1
                                        : s.appsOuterRecent
                                                .size())
                                + " all="
                                + (s.appsOuterAll
                                        == null ? -1
                                        : s.appsOuterAll
                                                .size()));
                    } catch (Throwable ignored) {
                    }
                }
            } else if (source != null) {
                int sig294 = (Modules
                        .locationOnCached()
                        ? 2 : 0)
                        + (Modules
                                .cameraOnCached()
                                ? 1 : 0);
                if (s.preloadSig294 != sig294) {
                    s.preloadSig294 = sig294;
                    java.util.Arrays.fill(
                            s.preloadDone, false);
                    java.util.Arrays.fill(
                            s.preloadByParent,
                            null);
                }
                for (int i = 0; i < menuCount; i++) {
                    // 3.287: main display index ->
                    // internal parent (Location at
                    // 6 has no submenu; its outer
                    // preview is a single map-pin
                    // item). Messages internal 9 /
                    // Search 14 skipped as before.
                    int internal287 = Modules
                            .displayToInternal(i,
                                    Modules
                                            .locationOnCached(),
                                    Modules
                                            .cameraOnCached());
                    // 3.345 (Tim: recent icons
                    // around Apps update with
                    // open apps; closed apps
                    // removed immediately): Apps
                    // (internal 3) mini-ring is
                    // NOT preload-once. Refresh
                    // from the verified open-apps
                    // list at most every 800ms
                    // while the main ring draws,
                    // and at once when a verified
                    // close bumps the generation.
                    // Signature compare keeps
                    // icons/mini cache stable
                    // when nothing changed; order
                    // stays All apps, open apps
                    // most-recent first, red
                    // Close last so mini tap
                    // indices match the submenu.
                    if (internal287 == 3) {
                        refreshAppsMini345(view, s,
                                source, i, front);
                        continue;
                    }
                    if (s.preloadDone[i]
                            || internal287 == 9
                            || internal287 == 14) {
                        continue;
                    }
                    s.preloadDone[i] = true;
                    if (internal287 == -3) {
                        // 3.294 Camera outer
                        // preview = camera
                        // submenu items.
                        s.preloadByParent[i] =
                                CameraMenu294
                                        .items(view
                                                .getContext());
                        continue;
                    }
                    if (internal287 == -2) {
                        try {
                            Class<?> itemCls =
                                    Class.forName(
                                            "app.control"
                                                    + ".launcher"
                                                    + ".RingItems$Item");
                            Object it = itemCls
                                    .getMethod(
                                            "glyph",
                                            String.class,
                                            int.class,
                                            Class.forName(
                                                    "app.control"
                                                            + ".launcher"
                                                            + ".RingItems$Action"))
                                    .invoke(null,
                                            "Location",
                                            LocationPin287
                                                    .GLYPH,
                                            null);
                            java.util.List<Object>
                                    one =
                                    new java.util
                                            .ArrayList<>();
                            one.add(it);
                            s.preloadByParent[i] =
                                    one;
                        } catch (Throwable ignored) {
                        }
                        continue;
                    }
                    try {
                        Method itemsFor = source
                                .getClass().getMethod(
                                        "itemsFor",
                                        int.class);
                        Object items = itemsFor.invoke(
                                source, internal287);
                        if (items instanceof
                                java.util.List) {
                            s.preloadByParent[i] =
                                    (java.util.List<?>)
                                            items;
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (s.preloadParent
                    == Integer.MIN_VALUE) {
                s.preloadParent = front;
                StartupGuard.breadcrumb(
                        view.getContext(),
                        "submenu-preload-3.213"
                                + " outer-ring-each-item"
                                + " menuCount="
                                + menuCount);
            }
            float scaleF = Math.max(0.6f,
                    Math.min(1.6f, pScale));
            float puck = callFloat(view, "puckSize",
                    88f) * scaleF;
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f) + s.centerDx;
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f)
                    + s.centerDy;
            float rx = callFloat(view, "platformRx",
                    0f) * scaleF;
            float ry = callFloat(view, "platformRy",
                    0f) * scaleF;
            if (rx <= 10f || ry <= 10f) return;
            float offset = spinOffset(view);
            float density = view.getResources()
                    .getDisplayMetrics().density;
            // 3.229 (Tim): surrounding icons
            // tilt with the icon. Outer mini
            // rings were drawn screen-space
            // before the ring's 3D tilt
            // transform, so the main pucks
            // perspective-tilted with roll
            // while their surrounding icons
            // stayed flat. Apply the exact
            // same apply3dTilt (camera rotateY
            // by tiltRollDeg about ring centre)
            // the pucks get, so each mini ring
            // tilts/foreshortens with its
            // parent icon. Restore after, even
            // on failure, so pucks are not
            // double-tilted.
            int outerSave = canvas.save();
            try {
            apply3dTilt(canvas, s, cx, cy);
            for (int i = 0; i < menuCount; i++) {
                java.util.List<?> items = appsMenu
                        ? (i == 0
                                ? s.appsOuterRecent
                                : s.appsOuterAll)
                        : settingsMenu
                                ? (i < s.settingsOuter
                                                .length
                                        ? s.settingsOuter[i]
                                        : null)
                                : s.preloadByParent[i];
                if (items == null || items.isEmpty()) {
                    continue;
                }
                double a = (i - offset) * 2.0
                        * Math.PI / menuCount;
                float px = cx + (float) (rx
                        * Math.cos(a));
                float py = cy + (float) (ry
                        * Math.sin(a));
                boolean isFront = i == front;
                // 3.219 (Tim): outer-ring icons
                // have the SAME transparency as
                // the icon they surround. Parent
                // alpha follows ring depth: 13
                // (95% transparent) at the very
                // back to 255 for the selected
                // front icon; outer ring uses
                // that exact alpha. Front item
                // also solidifies with pressure
                // zoom toward enter, capped by
                // its own parent alpha (255).
                // 3.222: depth is cos(a), not
                // sin(a) -- front a=0, back a=PI.
                int parentAlpha = outerRingAlpha(a);
                // 3.329: holographic pack cleaner
                // -- mini contact/walkie outer
                // rings only around the selected
                // front icon, subtle; never
                // showing through around every
                // main icon.
                if (HolographicIcons328
                        .selectedByPack()
                        && !isFront) {
                    continue;
                }
                int alpha = isFront
                        ? Math.min(parentAlpha,
                                Math.max(parentAlpha,
                                        submenuOuterAlpha(
                                                pScale)))
                        : parentAlpha;
                if (HolographicIcons328
                        .selectedByPack()) {
                    // 3.330: front mini ring readable
                    // (all Walkie channels), still
                    // calmer than the parent puck.
                    alpha = Math.max(190,
                            Math.min(alpha, 225));
                }
                float itemPuck = isFront ? puck
                        : puck * 0.62f;
                // 3.224 (Tim): surrounding icons
                // in the colour of the main icon
                // they surround -- parent spectrum
                // colour, same index/count the
                // parent puck is stroked with.
                drawMiniOuterRing(view, canvas,
                        items, px,
                        py, itemPuck, alpha, density,
                        s, i, menuCount,
                        outerIconColor(spectrumColor(
                                i, menuCount)),
                        ThemeShape.current(
                                view.getContext()));
            }
            } finally {
                canvas.restoreToCount(outerSave);
            }
            s.holoPaint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }

    private static void drawMiniOuterRing(
            View view, Canvas canvas,
            java.util.List<?> items,
            float px, float py, float puck,
            int alpha, float density, State s,
            int parentIndex, int parentCount,
            int parentColor, int themeShape) {
        // 3.330 (Tim): show ALL submenu items
        // around the main icon -- no 24 cap.
        // Walkie private + divider + public
        // 1-50 all render.
        int count = items.size();
        if (count <= 0 || alpha < 8) return;
        float ringR = submenuRingRadius(puck,
                count);
        float miniR = submenuMiniRadius(puck, count);
        Paint paint = s.holoPaint;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        // 3.224: guide circle in parent colour.
        paint.setColor(parentColor);
        paint.setAlpha(HolographicIcons328
                .selectedByPack()
                ? alpha / 4 : alpha / 2);
        canvas.drawCircle(px, py, ringR, paint);
        try {
            Method fm330 = view.getClass()
                    .getDeclaredMethod(
                            "frontIndex");
            fm330.setAccessible(true);
            Object fr330 = fm330.invoke(view);
            if (fr330 instanceof Number
                    && ((Number) fr330)
                            .intValue()
                            == parentIndex) {
                s.miniHitParent330 = parentIndex;
                s.miniHitItems330 = items;
                s.miniHitPx330 = px;
                s.miniHitPy330 = py;
                s.miniHitRingR330 = ringR;
                s.miniHitMiniR330 = miniR;
                s.miniHitPuck330 = puck;
                s.miniHitAt330 = SystemClock
                        .uptimeMillis();
            }
        } catch (Throwable ignored) {
        }
        // 3.330 Walkie mini state: refresh
        // subscribed/tuned at most 1Hz.
        boolean walkieMini330 =
                parentIndex == 2;
        long now330 = System
                .currentTimeMillis();
        if (walkieMini330
                && now330 - s.walkieStateAt330
                        > 1000L) {
            s.walkieStateAt330 = now330;
            try {
                java.util.Arrays.fill(
                        s.walkieSubscribed330,
                        false);
                for (Integer ch :
                        ChannelSubscriptions
                                .subscribed(view
                                        .getContext())) {
                    if (ch != null
                            && ch >= 1
                            && ch <= 50) {
                        s.walkieSubscribed330[ch]
                                = true;
                    }
                }
                s.walkieTuned330 = Prefs.get(
                        view.getContext())
                        .getInt("last_channel_number",
                                1);
            } catch (Throwable ignored) {
            }
        }
        for (int i = 0; i < count; i++) {
            double a = -Math.PI / 2.0
                    + i * 2.0 * Math.PI / count;
            float x = px + (float) (ringR
                    * Math.cos(a));
            float y = py + (float) (ringR
                    * Math.sin(a));
            Object item = items.get(i);
            // 3.283 perf: icon/label/glyph/number
            // resolved once per item (cache cleared
            // on ring open), not 5 reflective
            // lookups + invoke per mini icon per
            // frame.
            MiniItem mi = s.miniItemCache.get(item);
            if (mi == null) {
                mi = new MiniItem();
                try {
                    Method ri = item.getClass()
                            .getMethod("resolveIcon");
                    Object d = ri.invoke(item);
                    if (d instanceof android.graphics
                            .drawable.Drawable) {
                        mi.icon = (android.graphics
                                .drawable.Drawable) d;
                    }
                } catch (Throwable ignored) {
                }
                try {
                    Object l = item.getClass()
                            .getField("label")
                            .get(item);
                    if (l instanceof String) {
                        mi.label = (String) l;
                    }
                } catch (Throwable ignored) {
                }
                try {
                    mi.glyph = item.getClass()
                            .getField("glyph")
                            .getInt(item);
                } catch (Throwable ignored) {
                }
                try {
                    Object n = item.getClass()
                            .getField("numberText")
                            .get(item);
                    if (n instanceof String) {
                        mi.numberText = (String) n;
                    }
                    mi.numberColor = item.getClass()
                            .getField("numberColor")
                            .getInt(item);
                } catch (Throwable ignored) {
                }
                try {
                    Object ini332 = item.getClass()
                            .getField("initials")
                            .get(item);
                    if (ini332 instanceof String) {
                        mi.initials = (String) ini332;
                    }
                } catch (Throwable ignored) {
                }
                try {
                    mi.divider = item.getClass()
                            .getField("divider")
                            .getBoolean(item);
                    Object act = item.getClass()
                            .getField("action")
                            .get(item);
                    if (act != null) {
                        mi.actionKind = act
                                .getClass()
                                .getField("kind")
                                .getInt(act);
                        mi.actionNumber = act
                                .getClass()
                                .getField("number")
                                .getInt(act);
                    }
                } catch (Throwable ignored) {
                }
                if (s.miniItemCache.size() > 512) {
                    s.miniItemCache.clear();
                }
                s.miniItemCache.put(item, mi);
            }
            android.graphics.drawable.Drawable icon =
                    mi.icon;
            String label = mi.label;
            int glyph = mi.glyph;
            // 3.283: no Close/Close-all X in
            // outer mini-ring previews on main/
            // walkie/messages/settings rings;
            // it lives in Open apps only.
            if (isClosePreview283(glyph, label)) {
                continue;
            }
            String numberText = mi.numberText;
            int numberColor = mi.numberColor;
            // 3.330 Walkie channel state.
            int miniColor330 = spectrumColor(
                    i, count);
            float glow330 = 0f;
            boolean tuned330 = false;
            if (walkieMini330
                    && mi.actionKind == 2) {
                int encoded330 =
                        mi.actionNumber;
                int slot330 = PrivateWalkie271
                        .decodeSlot(encoded330);
                if (mi.divider
                        || encoded330 == 0) {
                    miniColor330 = 0xFFD8DEE6;
                } else if (slot330 >= 1
                        && slot330 <= 50) {
                    boolean publicTwin330 =
                            PrivateWalkie271
                                    .isPublicEncoded(
                                            encoded330);
                    boolean privateItem330 =
                            !publicTwin330
                            && (numberColor != 0
                                    || (label != null
                                            && !"Open"
                                                    .equals(label)));
                    int override330 =
                            PrivateWalkie271
                                    .publicOverrideSlot();
                    boolean subscribed330 =
                            s.walkieSubscribed330[slot330]
                            && (privateItem330
                                    ? override330
                                            != slot330
                                    : publicTwin330
                                            ? override330
                                                    == slot330
                                            : true);
                    tuned330 = slot330
                            == s.walkieTuned330
                            && (privateItem330
                                    ? override330
                                            != slot330
                                    : publicTwin330
                                            ? override330
                                                    == slot330
                                            : true);
                    glow330 = MessageNotifier
                            .walkieGlow330(slot330,
                                    privateItem330,
                                    now330);
                    miniColor330 =
                            walkieMiniColor330(
                                    miniColor330,
                                    subscribed330,
                                    privateItem330,
                                    tuned330,
                                    glow330);
                    if (glow330 > 0.03f) {
                        // Real activity lights
                        // up: amber halo +
                        // expanding pulse ring.
                        paint.setStyle(
                                Paint.Style.FILL);
                        paint.setColor(
                                0xFFFF8A00);
                        paint.setAlpha(Math.round(
                                alpha * 0.38f
                                        * glow330));
                        canvas.drawCircle(x, y,
                                miniR * (1.45f
                                        + 0.35f
                                                * glow330),
                                paint);
                        paint.setStyle(
                                Paint.Style.STROKE);
                        paint.setStrokeWidth(
                                Math.max(1.6f,
                                        density
                                                * 1.6f));
                        paint.setColor(
                                0xFFFFC400);
                        paint.setAlpha(Math.round(
                                alpha * glow330));
                        canvas.drawCircle(x, y,
                                miniR * (1.18f
                                        + 0.30f
                                                * glow330),
                                paint);
                    } else if (subscribed330
                            && privateItem330) {
                        // Private+subscribed:
                        // green number/ring
                        // inside, violet outer
                        // tick ring.
                        paint.setStyle(
                                Paint.Style.STROKE);
                        paint.setStrokeWidth(
                                Math.max(1.2f,
                                        density));
                        paint.setColor(
                                0xFFC77DFF);
                        paint.setAlpha(alpha);
                        canvas.drawCircle(x, y,
                                miniR * 1.22f,
                                paint);
                    }
                }
            }
            // 3.330: no backing plate/square
            // behind mini icons; outline only.
            android.graphics.Path shapePath =
                    s.scratchPath;
            android.graphics.RectF shapeRect =
                    s.scratchRect;
            // 3.223: pink/yellow/blue outline
            // layers on the mini icons too,
            // shifting with tilt like the
            // main ring icons.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.2f,
                    density));
            // 3.238: mini traces in depth
            // too -- blue back, yellow
            // middle, pink front exact edge.
            boolean holo329 = HolographicIcons328
                    .selectedByPack();
            for (int c = holo329 ? 0 : 2;
                    c >= 0; c--) {
                float[] off = s.scratchArc;
                outlineDepthOffsetInto(c,
                        s.tiltRollDeg,
                        density * 0.55f, 0.7f, off);
                // 3.329: single parent-spectrum
                // outline in holo pack, no
                // pink/yellow/blue traces.
                paint.setColor(holo329
                        ? miniColor330
                        : walkieMini330
                                && c == 0
                                ? miniColor330
                                : iconOutlineColor(c));
                paint.setAlpha(outlinePulseAlpha(
                        outlineDepthAlpha(
                                Math.min(alpha, 200),
                                c),
                        c, s.outlinePhase[c],
                        s.outlineSpeedSmooth));
                canvas.drawPath(ThemeShape.pathAt(
                        themeShape, x + off[0],
                        y + off[1],
                        miniR * outlineDepthScale(c),
                        shapePath, shapeRect), paint);
            }
            int kind = submenuIconKind(
                    icon != null, glyph,
                    numberText != null
                            && !numberText.isEmpty());
            // 3.332: contact mini = photo, else
            // initials centred spectrum.
            if (icon == null && mi.initials != null
                    && !mi.initials.isEmpty()) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(spectrumColor(i,
                        count));
                paint.setAlpha(alpha);
                paint.setTextAlign(
                        Paint.Align.CENTER);
                paint.setTextSize(miniR
                        * (mi.initials.length() > 1
                                ? 0.95f : 1.15f));
                paint.setFakeBoldText(true);
                canvas.drawText(mi.initials, x,
                        y + miniR * 0.34f, paint);
                paint.setFakeBoldText(false);
                continue;
            }
            if (kind == 0) {
                // 3.330: app artwork full-bleed
                // round, no square/inset/tint wash.
                int save330 = canvas.save();
                try {
                    android.graphics.Path clip330 =
                            new android.graphics.Path();
                    clip330.addCircle(x, y, miniR,
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipPath(clip330);
                    float artR = miniR * 1.22f;
                    icon.setAlpha(alpha);
                    icon.setBounds(
                            Math.round(x - artR),
                            Math.round(y - artR),
                            Math.round(x + artR),
                            Math.round(y + artR));
                    icon.draw(canvas);
                } finally {
                    canvas.restoreToCount(save330);
                }
            } else if (kind == 1) {
                // Real submenu icon (3.213): same
                // PageGlyphs path as drawLeafGlyph.
                // 3.224: parent colour -- pass the
                // PARENT index/count, because
                // IconPacks recolours the glyph by
                // spectrumColor(index, count); the
                // mini's own i/count gave each mini
                // a different spectrum colour.
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(
                        Paint.Cap.ROUND);
                paint.setStrokeJoin(
                        Paint.Join.ROUND);
                paint.setStrokeWidth(Math.max(1.4f,
                        0.12f * miniR * 1.5f));
                paint.setColor(spectrumColor(i,
                        count));
                paint.setAlpha(alpha);
                if (!drawPageGlyph(canvas, glyph,
                        x, y, miniR * 1.5f, paint,
                        i, count)
                        && label != null
                        && !label.isEmpty()) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(spectrumColor(i, count));
                    paint.setAlpha(alpha);
                    paint.setTextAlign(
                            Paint.Align.CENTER);
                    paint.setTextSize(miniR * 1.1f);
                    canvas.drawText(label.substring(
                            0, 1).toUpperCase(), x,
                            y + miniR * 0.38f, paint);
                }
            } else if (kind == 2) {
                paint.setStyle(Paint.Style.FILL);
                // 3.330: Walkie state colour
                // (subscribed/private/tuned/
                // activity), else spectrum.
                paint.setColor(miniColor330);
                paint.setAlpha(alpha);
                paint.setTextAlign(
                        Paint.Align.CENTER);
                paint.setTextSize(miniR
                        * (tuned330
                                || glow330 > 0.03f
                                ? 1.08f : 0.95f));
                paint.setFakeBoldText(true);
                canvas.drawText(numberText, x,
                        y + miniR * 0.34f, paint);
                paint.setFakeBoldText(false);
            } else if (label != null
                    && !label.isEmpty()) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(spectrumColor(i, count));
                paint.setAlpha(alpha);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(miniR * 1.1f);
                canvas.drawText(
                        label.substring(0, 1)
                                .toUpperCase(),
                        x, y + miniR * 0.38f, paint);
            }
        }
    }

    private static java.lang.reflect.Method
            pageGlyphDraw;
    private static java.lang.reflect.Method
            spectrumColorM;

    /** PageGlyphs.draw via reflection (package-
     *  private in classes.dex; we are classes3). */
    static boolean drawPageGlyph(
            Canvas canvas, int glyph, float x,
            float y, float size, Paint paint,
            int index, int count) {
        try {
            if (pageGlyphDraw == null) {
                Class<?> c = Class.forName(
                        "app.control.launcher"
                                + ".PageGlyphs");
                pageGlyphDraw = c.getDeclaredMethod(
                        "draw", Canvas.class,
                        int.class, float.class,
                        float.class, float.class,
                        Paint.class, int.class,
                        int.class);
                pageGlyphDraw.setAccessible(true);
            }
            pageGlyphDraw.invoke(null, canvas,
                    glyph, x, y, size, paint,
                    index, count);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static int spectrumColor(
            int index, int count) {
        try {
            if (spectrumColorM == null) {
                Class<?> c = Class.forName(
                        "app.control.launcher"
                                + ".IconPacks");
                spectrumColorM = c.getDeclaredMethod(
                        "spectrumColor", int.class,
                        int.class);
                spectrumColorM.setAccessible(true);
            }
            Object r = spectrumColorM.invoke(
                    null, index, count);
            if (r instanceof Number) {
                return ((Number) r).intValue();
            }
        } catch (Throwable ignored) {
        }
        return 0xFF35E0FF;
    }

    /**
     * Live depth diagnostics (3.208, Tim: still not
     * entering/backing -- one screenshot must name
     * the broken stage): samples flowing?, raw
     * pressure + baseline, percent, depth vs
     * enter/back thresholds, armed/blocked state,
     * front item, last action. Top-left, small.
     */
    private static void drawDiagnostics(View view,
                                        Canvas canvas,
                                        State s) {
        try {
            if (!boolField(view, "open")) return;
            float density = view.getResources()
                    .getDisplayMetrics().density;
            Paint paint = s.diagPaint;
            paint.setTextSize(11f * density);
            float lh = 14f * density;
            float x = 8f * density;
            float y = lh + 4f * density;
            long span = s.diagLastSampleMs
                    - s.diagFirstSampleMs;
            float rate = span > 0
                    ? s.diagSamples * 1000f / span : 0f;
            int front = -1;
            try {
                Method fm = view.getClass()
                        .getDeclaredMethod("frontIndex");
                fm.setAccessible(true);
                Object r = fm.invoke(view);
                if (r instanceof Number) {
                    front = ((Number) r).intValue();
                }
            } catch (Throwable ignored) {}
            String[] lines = new String[]{
                "3.210 depth diag",
                String.format(java.util.Locale.US,
                        "samples %d (%.0f/s) sensors %s",
                        s.diagSamples, rate,
                        s.sensorsOn ? "ON" : "OFF"),
                String.format(java.util.Locale.US,
                        "pressure %.4f hPa base %.4f",
                        s.lastPressure,
                        s.depthStepper == null
                                ? Float.NaN
                                : s.depthStepper
                                        .zeroValue()),
                String.format(java.util.Locale.US,
                        "at %.0f%% depth %+.1f%%"
                        + " (%+.1f steps)",
                        s.depthStepper == null ? 0f
                                : s.depthStepper
                                        .percent(),
                        s.depthStepper == null ? 0f
                                : s.depthStepper
                                        .depthPercent(),
                        s.diagDepth),
                String.format(java.util.Locale.US,
                        "enter >= %+.0f%%  back <= %+.0f%%",
                        s.depthStepper == null ? 0f
                                : s.depthStepper
                                        .enterPercent(),
                        s.depthStepper == null ? 0f
                                : s.depthStepper
                                        .backPercent()),
                "state: " + s.diagState,
                String.format(java.util.Locale.US,
                        "front %d parent %d level %d",
                        front,
                        intField(view, "parent", -1),
                        s.submenuLevel),
                "last: " + s.diagLastAction,
            };
            float w = 0f;
            for (String line : lines) {
                w = Math.max(w, paint.measureText(line));
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCC000000);
            canvas.drawRect(0f, 0f, x + w + 8f * density,
                    y + lh * (lines.length - 1)
                            + 6f * density, paint);
            paint.setColor(0xFF7CFC9A);
            for (String line : lines) {
                canvas.drawText(line, x, y, paint);
                y += lh;
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Hook: drawMenu, immediately after drawCenterLabel
     * (and onDraw catchall as a safety net). Restores the
     * ring-only transform; idempotent when no transform
     * was applied this frame.
     */
    /**
     * Pink/yellow/blue icon outlines (3.223,
     * Tim: outline on icons like the thread
     * hologram). Three offset stroke circles
     * around every ring puck, each colour on
     * its own axis, fan rotating/growing with
     * tilt roll (iconOutlineOffset). Drawn in
     * beforeDraw after the transform, BEHIND
     * the pucks (3.228, Tim),
     * so outlines share the exact canvas
     * transform (scale/tilt/centring) the
     * pucks were drawn with and stay glued
     * to their icons. Geometry mirrors
     * CircleMenuView.drawPucks: angle
     * (i-offset)*2pi/count, x=cx+cos*rx,
     * y=cy+sin*ry, puck diameter
     * (0.48*depthF+0.52)*puckSize, face
     * radius 0.44*diameter. Alpha follows
     * ring depth (outerRingAlpha: front
     * opaque, back 95% transparent).
     */
    private static void drawIconOutlines(
            View view, Canvas canvas, State s) {
        try {
            if (!boolField(view, "open")) return;
            int parentIdx = intField(view,
                    "parent", -1);
            int count;
            java.util.List<?> items = null;
            if (parentIdx < 0) {
                count = Modules.mainCount294(); // GLYPHS.length 3.287
            } else {
                try {
                    Object o = cachedField(
                            view.getClass(),
                            "items").get(view);
                    if (o instanceof
                            java.util.List) {
                        items = (java.util.List<?>) o;
                    }
                } catch (Throwable ignored) {
                }
                if (items == null) return;
                count = items.size();
            }
            if (count < 1 || count > 512) return;
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f);
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f);
            float rx = callFloat(view,
                    "platformRx", 0f);
            float ry = callFloat(view,
                    "platformRy", 0f);
            float puck = callFloat(view,
                    "puckSize", 0f);
            if (rx <= 10f || ry <= 10f
                    || puck <= 0f) {
                return;
            }
            float density = view.getResources()
                    .getDisplayMetrics().density;
            float offset = spinOffset(view);
            // drawPucks subsamples huge rings;
            // outline the same stride.
            int stride = count > 48
                    ? Math.max(2, (count + 27) / 28)
                    : 1;
            Paint paint = s.holoPaint;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            long pulseNow = SystemClock
                    .uptimeMillis();
            advanceOutlinePulse(view, s, pulseNow);
            // 3.224 (Tim): outline shape based
            // on icon shape in themes -- same
            // app-pack shape icons are masked
            // to, not always a circle.
            int themeShape = ThemeShape.current(
                    view.getContext());
            android.graphics.Path shapePath =
                    s.scratchPath;
            android.graphics.RectF shapeRect =
                    s.scratchRect;
            for (int i = 0;
                    i < (InterferenceDebug
                            .flag("outlines")
                            && InterferenceDebug
                                    .flag("enabled")
                            ? count : 0);
                    i += stride) {
                if (items != null) {
                    try {
                        Object item = items.get(i);
                        if (cachedField(
                                item.getClass(),
                                "divider")
                                .getBoolean(item)) {
                            continue;
                        }
                    } catch (Throwable ignored) {
                    }
                }
                double a = (i - offset) * 2.0
                        * Math.PI / count;
                double depth = Math.cos(a);
                float depthF = (float)
                        ((depth + 1.0) / 2.0);
                float diameter = (0.48f * depthF
                        + 0.52f) * puck;
                float radius = 0.44f * diameter;
                float x = cx + (float) (depth * rx);
                float y = cy + (float)
                        (Math.sin(a) * ry);
                int alpha = outerRingAlpha(a);
                // 3.238 (Tim): outlines trace
                // the icon in depth -- pink
                // front (exact edge), yellow
                // middle, blue back, extruded
                // up-left, shrinking/fading
                // as they go back. Draw blue
                // first, pink last so the
                // front trace paints on top.
                float[] blueOff = s.blueOffScratch;
                outlineDepthOffsetInto(2,
                        s.tiltRollDeg,
                        density, depthF, blueOff);
                // Extrusion connectors joining
                // front trace to back trace at
                // 8 points: the depth sides.
                paint.setStyle(
                        Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(
                        1f, density * 0.9f));
                paint.setColor(0xFFFFE14F);
                paint.setAlpha(outlinePulseAlpha(
                        outlineDepthAlpha(
                                Math.min(alpha, 120),
                                1),
                        1, s.outlinePhase[1],
                        s.outlineSpeedSmooth));
                for (int k = 0; k < 8; k++) {
                    double ka = k * Math.PI / 4.0;
                    float ex = (float) Math.cos(ka)
                            * (radius
                                    + density
                                            * 1.2f);
                    float ey = (float) Math.sin(ka)
                            * (radius
                                    + density
                                            * 1.2f);
                    canvas.drawLine(x + ex, y + ey,
                            x + blueOff[0]
                                    + ex
                                            * outlineDepthScale(
                                                    2),
                            y + blueOff[1]
                                    + ey
                                            * outlineDepthScale(
                                                    2),
                            paint);
                }
                for (int c = 2; c >= 0; c--) {
                    float[] off = s.scratchArc;
                    outlineDepthOffsetInto(c,
                            s.tiltRollDeg,
                            density, depthF, off);
                    float rTrace = (radius
                            + density * 1.2f)
                            * outlineDepthScale(c);
                    // Glow halo under each trace,
                    // same centre, glued.
                    paint.setStrokeWidth(Math.max(
                            3f, density * (2.6f
                                    + depthF * 2.2f)
                                    * (1f - c
                                            * 0.15f)));
                    paint.setColor(
                            iconOutlineColor(c));
                    paint.setAlpha(outlinePulseAlpha(
                            outlineDepthAlpha(
                                    Math.min(alpha,
                                            55),
                                    c),
                            c, s.outlinePhase[c],
                            s.outlineSpeedSmooth));
                    canvas.drawPath(ThemeShape
                            .pathAt(themeShape,
                                    x + off[0],
                                    y + off[1],
                                    rTrace,
                                    shapePath,
                                    shapeRect),
                            paint);
                    // Crisp trace: pink front
                    // thickest, blue back
                    // thinnest.
                    paint.setStrokeWidth(Math.max(
                            1.2f, density * (1.5f
                                    + depthF * 1.3f)
                                    * (1f - c
                                            * 0.18f)));
                    paint.setColor(
                            iconOutlineColor(c));
                    paint.setAlpha(outlinePulseAlpha(
                            outlineDepthAlpha(
                                    Math.min(alpha,
                                            210),
                                    c),
                            c, s.outlinePhase[c],
                            s.outlineSpeedSmooth));
                    canvas.drawPath(ThemeShape
                            .pathAt(themeShape,
                                    x + off[0],
                                    y + off[1],
                                    rTrace,
                                    shapePath,
                                    shapeRect),
                            paint);
                }
            }
            // 3.229 (Tim): selected icon only --
            // interference lines flashing at a
            // slower Hz than the display rate
            // (display/8, cap 7.5Hz, integrated
            // phase in advanceOutlinePulse) for
            // a more holographic effect. Fringe
            // shape layers offset per colour,
            // radial rays and scanlines around
            // the front puck, each line phase-
            // offset so they beat against each
            // other. Drawn here in beforeDraw
            // under the puck transform, behind
            // the icon face, glued at any zoom.
            {
                int sel = selectedInterferenceIndex(
                        count, offset);
                boolean divider = false;
                if (sel >= 0 && items != null) {
                    try {
                        Object item = items.get(sel);
                        divider = cachedField(
                                item.getClass(),
                                "divider")
                                .getBoolean(item);
                    } catch (Throwable ignored) {
                    }
                }
                if (sel >= 0 && !divider) {
                    double a = (sel - offset)
                            * 2.0 * Math.PI / count;
                    double depth = Math.cos(a);
                    float depthF = (float)
                            ((depth + 1.0) / 2.0);
                    float diameter = (0.48f
                            * depthF + 0.52f)
                            * puck;
                    float radius = 0.44f
                            * diameter;
                    float x = cx + (float)
                            (depth * rx);
                    float y = cy + (float)
                            (Math.sin(a) * ry);
                    double phase =
                            s.selectedInterferencePhase;
                    // 3.242 (Tim): selected icon
                    // only -- 2 layers. Back copy
                    // of the icon offset up-left
                    // behind the front puck (drawn
                    // here in beforeDraw, front puck
                    // paints over it), interference
                    // lines through the back layer
                    // offset half a spacing from
                    // the front layer's face lines.
                    // 3.254 (Tim): globe
                    // scanlines BEHIND the icon
                    // too, slightly larger than
                    // the puck so they show
                    // around it, shifted half a
                    // line from the over set,
                    // shift flashing at the face
                    // phase rate under refresh
                    // (refresh-1Hz) -- offset
                    // over/behind is the
                    // interference pattern.
                    if (false && InterferenceDebug
                            .flag("face")
                            && InterferenceDebug
                                    .flag("enabled")) {
                        // 3.332: behind-globe ghost
                        // layer removed (misaligned
                        // duplicate behind icon).
                        paint.setStyle(
                                Paint.Style.STROKE);
                        paint.setStrokeWidth(
                                roundedScanlineWidth262()
                                        * 1.6f);
                        // 3.255 sphere bulge:
                        // behind globe pushed
                        // radially outward by the
                        // side factor, protruding
                        // past the puck edge like a
                        // sphere in side profile.
                        float bulge =
                                sphereBulge255(
                                        radius, a);
                        float bx = x, by = y;
                        float blen = (float)
                                Math.sqrt(
                                (x - cx) * (x - cx)
                                + (y - cy)
                                        * (y - cy));
                        if (bulge > 1f
                                && blen > 1f) {
                            bx = x + (x - cx)
                                    / blen * bulge;
                            by = y + (y - cy)
                                    / blen * bulge;
                        }
                        // 3.258: sections step
                        // forward radially outward
                        // (sphere side profile).
                        float rfx = blen > 1f
                                ? (x - cx) / blen
                                : 0.7071f;
                        float rfy = blen > 1f
                                ? (y - cy) / blen
                                : 0.7071f;
                        drawGlobeScanlines(
                                canvas, paint, bx, by,
                                radius * 1.07f,
                                selectedGlobeLines324(
                                        s, puck,
                                        density),
                                globeBehindShift254(
                                        s.faceInterferencePhase),
                                offsetPhases257(
                                        s.faceSectionPhase,
                                        Math.PI),
                                64, rfx, rfy);
                    }
                    // 3.332 (Tim): duplicate
                    // misaligned icon behind the
                    // selected puck removed --
                    // single artwork+glyph aligned.
                    // drawSelectedBackLayer road
                    // no longer called.
                    // Fringe layers: theme shape
                    // expanding past the outline,
                    // pink/yellow/blue offset.
                    // 3.238: more interference
                    // lines (6 fringe layers).
                    for (int layer = 0;
                            layer < 0; // 3.332 fringe ghost layers removed
                            layer++) {
                        for (int c = 0; c < 3;
                                c++) {
                            float[] off =
                                    iconOutlineOffset(
                                            c,
                                            s.tiltRollDeg,
                                            density
                                                    * (1f
                                                    + layer
                                                    * 0.8f));
                            paint.setStrokeWidth(
                                    Math.max(1.1f,
                                            density
                                                    * 1.1f));
                            paint.setColor(
                                    iconOutlineColor(
                                            c));
                            paint.setAlpha(
                                    selectedInterferenceAlpha(
                                            130 - layer
                                                    * 16,
                                            phase,
                                            layer * 3
                                                    + c));
                            canvas.drawPath(
                                    ThemeShape.pathAt(
                                            themeShape,
                                            x + off[0],
                                            y + off[1],
                                            radius
                                                    + density
                                                            * (3f
                                                            + layer
                                                                    * 4f),
                                            shapePath,
                                            shapeRect),
                                    paint);
                        }
                    }
                    // Radial fringe rays out from
                    // behind the selected puck.
                    int selRays = InterferenceDebug
                            .flag("selected")
                            && InterferenceDebug
                                    .flag("enabled")
                            ? InterferenceDebug
                                    .get("selRays")
                            : 0;
                    for (int i = 0; i < selRays;
                            i++) {
                        double ra = selRays > 0
                                ? i * 2.0 * Math.PI
                                        / selRays
                                        + phase * 0.05
                                : 0;
                        float x0 = x + (float)
                                (Math.cos(ra)
                                        * radius
                                        * 1.18f);
                        float y0 = y + (float)
                                (Math.sin(ra)
                                        * radius
                                        * 1.18f);
                        float x1 = x + (float)
                                (Math.cos(ra)
                                        * radius
                                        * 2.05f);
                        float y1 = y + (float)
                                (Math.sin(ra)
                                        * radius
                                        * 2.05f);
                        paint.setStrokeWidth(
                                Math.max(1.1f,
                                        density));
                        paint.setColor(
                                iconOutlineColor(
                                        i % 3));
                        paint.setAlpha(
                                selectedInterferenceAlpha(
                                        105, phase,
                                        i));
                        canvas.drawLine(x0, y0,
                                x1, y1, paint);
                    }
                    // Scanlines through/behind the
                    // selected icon, extending
                    // past its sides.
                    int selScan = InterferenceDebug
                            .flag("selected")
                            && InterferenceDebug
                                    .flag("enabled")
                            ? InterferenceDebug
                                    .get("selScan")
                            : 0;
                    for (int i = 0; i < selScan;
                            i++) {
                        float ly = y + (selScan > 1
                                ? (i - (selScan - 1)
                                        / 2f)
                                        * radius * 0.20f
                                : 0f);
                        paint.setStrokeWidth(1f);
                        paint.setColor(InterferenceDebug.cyanColor());
                        paint.setAlpha(
                                selectedInterferenceAlpha(
                                        70, phase,
                                        i));
                        canvas.drawLine(
                                x - radius * 1.75f,
                                ly,
                                x + radius * 1.75f,
                                ly, paint);
                    }
                }
            }
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }


    /** Marker: interference-debug-3.240 */
    public static String interferenceDebugMarker() {
        return InterferenceDebug.marker();
    }

    /** Marker: walkie-tuner-3.239 */
    public static String walkieTunerMarker() {
        return "walkie-tuner-3.239";
    }

    /** Marker: tuner-no-box-3.283. Pure: the
     *  tuner band fill/border are gone; needle
     *  and tick x clamp inside the slide edges
     *  so CH1 wrap never clips at the edge. */
    public static String tunerNoBoxMarker() {
        return "tuner-no-box-3.283";
    }

    public static float tunerClampX283(
            float x, float left, float right,
            float inset) {
        return Math.max(left + inset,
                Math.min(right - inset, x));
    }

    /** Marker: ring-centre-tilt-3.283. Pure:
     *  centre dx adjustment so the front puck
     *  stays screen-centred under Camera
     *  perspective tilt (screenshot: selected
     *  column right of centre -- computeCenter
     *  ignored tilt magnification/shift). */
    public static String ringCentreTiltMarker() {
        return "ring-centre-tilt-3.283";
    }

    public static float tiltDxAdjust283(
            float frontX, float mappedX,
            float blend) {
        float b = Float.isFinite(blend)
                ? Math.max(0f, Math.min(1f, blend))
                : 0f;
        float d = (frontX - mappedX) * b;
        return Float.isFinite(d) ? d : 0f;
    }

    /** Marker: search-ring-black-3.283 */
    public static String searchRingBlackMarker() {
        return "search-ring-black-3.283";
    }

    /** Pure: while ring or search is open the
     *  window/decor backdrop is solid black,
     *  never the home sky gradient (3.283,
     *  Tim: search showing the homescreen). */
    public static boolean backdropBlack283(
            boolean ringOpen, boolean searchOpen) {
        return ringOpen || searchOpen;
    }

    /** Marker: walkie-centre-3.243 */
    public static String walkieCentreMarker() {
        return "walkie-centre-3.243";
    }

    /** Marker: walkie-dialer-fit-3.245 */
    public static String walkieDialerFitMarker() {
        return "walkie-dialer-fit-3.245";
    }

    /** Marker: walkie-lcd-top-3.249 */
    public static String walkieLcdTopMarker() {
        return "walkie-lcd-top-3.249";
    }

    /** Walkie LCD top (3.249, Tim: walkie
     *  screen towards the top so it isn't
     *  blocking the numbers). LCD was dead
     *  centre (3.239) over the channel
     *  numbers; now its top sits at 10% of
     *  the height, still centred
     *  horizontally. Mirrors lcdRect smali.
     *  Clamped so the LCD bottom stays in
     *  the top 38% on short screens. */
    public static float walkieLcdTop(
            float height, float lcdHeight) {
        if (!(height > 0f)) return 0f;
        float top = height * 0.10f;
        float maxTop = height * 0.38f - lcdHeight;
        if (maxTop < 0f) maxTop = 0f;
        return Math.min(top, maxTop);
    }

    /** Marker: pin-label-live-3.249 */
    public static String pinLabelMarker() {
        return "pin-label-live-3.249";
    }

    /** Marker: search-black-3.249 */
    public static String searchBlackMarker() {
        return "search-black-3.249";
    }

    /**
     * Ring centre X clamp, mirroring the
     * patched RingMath.clampCenter smali
     * (3.243, Tim: walkie ring still too
     * much to the right). When the ring is
     * wider than the screen (reach > half
     * width at large ring scale) the old
     * clamp returned reach itself, pushing
     * the centre right of screen centre;
     * other rings hid it behind the
     * selected-icon centring offset, walkie
     * is excluded from that offset. Now a
     * too-wide ring centres on the screen,
     * overflowing both sides equally.
     */
    public static float ringCenterX(
            float center, float reach,
            float width) {
        if (!(width > 0f)) return center;
        if (reach * 2f > width) {
            return width / 2f;
        }
        return Math.max(reach, Math.min(
                width - reach, center));
    }

    /** Walkie ring centre X: screen centre
     *  exactly, same centre as the selected
     *  channel LCD (3.239/3.243). The smali
     *  in openSubRing/onSizeChanged pins cx
     *  to boundsWidth/2 for parent 2, so
     *  pucks, hologram, hits and LCD all
     *  share the screen centre. */
    public static float walkieRingCenterX(
            float width) {
        return width > 0f ? width / 2f : 0f;
    }

    /** Walkie channel frequency, same table as
     * TunerView.frequencyMHz (3.239). */
    public static double walkieFrequencyMHz(
            int channel) {
        int i = channel;
        if (i >= 1 && i <= 7) {
            return (i - 1) * 0.025d + 462.5625d;
        }
        if (i >= 8 && i <= 14) {
            return (i - 8) * 0.025d + 467.5625d;
        }
        if (i >= 15 && i <= 22) {
            return (i - 15) * 0.025d + 462.55d;
        }
        return (i - 23) * 0.025d + 462.75d;
    }

    public static String walkieFrequencyText(
            int channel) {
        return String.format(java.util.Locale.US,
                "%.4f MHz",
                walkieFrequencyMHz(channel));
    }

    /** Tuner tick position for a channel as a
     * fraction of the slider width. Matches the
     * slider touch mapping (absoluteSpinOffset:
     * x fraction * itemCount), so the channel
     * under the finger is the channel the tick
     * names (3.239). */
    public static float tunerChannelFraction(
            int channel, int count) {
        if (count <= 0) return 0f;
        float f = (channel - 1) / (float) count;
        return Math.max(0f, Math.min(1f, f));
    }

    /** Tuner needle position from the fractional
     * spin offset, wrapping like the slider. */
    public static float tunerNeedleFraction(
            float offset, int count) {
        if (count <= 0 || !Float.isFinite(offset)) {
            return 0f;
        }
        float f = offset / count;
        f = f - (float) Math.floor(f);
        return Math.max(0f, Math.min(1f, f));
    }

    private static boolean isWalkieMode(View view) {
        try {
            Method wm = view.getClass()
                    .getDeclaredMethod("walkieMode");
            wm.setAccessible(true);
            return Boolean.TRUE.equals(
                    wm.invoke(view));
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Walkie slider themed as a radio tuner
     * (3.239, Tim): dial band with a tick per
     * channel, numbers every 5, red needle at
     * the spin position; while the finger drags
     * the slider, the channel number hovers in
     * a callout above the finger, the same way
     * All apps hovers the alphabet letter.
     * Screen-space, drawn over the plain slider
     * bar in the second afterDraw. */
    private static void drawWalkieTuner(
            View view, Canvas canvas, State s) {
        try {
            if (!boolField(view, "open")) return;
            java.util.List<?> items = null;
            try {
                Field f = view.getClass()
                        .getDeclaredField("items");
                f.setAccessible(true);
                Object o = f.get(view);
                if (o instanceof java.util.List) {
                    items = (java.util.List<?>) o;
                }
            } catch (Throwable ignored) {
            }
            if (items == null || items.isEmpty()) {
                return;
            }
            int count = items.size();
            int front = -1;
            try {
                Method fm = view.getClass()
                        .getDeclaredMethod(
                                "frontIndex");
                fm.setAccessible(true);
                Object r = fm.invoke(view);
                if (r instanceof Number) {
                    front = ((Number) r).intValue();
                }
            } catch (Throwable ignored) {
            }
            if (front < 0 || front >= count) {
                front = selectedInterferenceIndex(
                        count, spinOffset(view));
            }
            int channel = 0;
            String label = "";
            try {
                Object item = items.get(front);
                Object action = item.getClass()
                        .getField("action").get(item);
                channel = action.getClass()
                        .getField("number")
                        .getInt(action);
                Object lab = item.getClass()
                        .getField("label").get(item);
                if (lab instanceof String) {
                    label = (String) lab;
                }
            } catch (Throwable ignored) {
            }
            // 3.271: public counterpart encoded slot+100,
            // divider 0; tuner shows the real channel.
            channel = PrivateWalkie271.decodeSlot(channel);
            if (channel <= 0) channel = 0;
            RectF slide = null;
            try {
                Method sm = view.getClass()
                        .getDeclaredMethod(
                                "slideAreaRect");
                sm.setAccessible(true);
                Object r = sm.invoke(view);
                if (r instanceof RectF) {
                    slide = (RectF) r;
                }
            } catch (Throwable ignored) {
            }
            if (slide == null) return;
            float density = view.getResources()
                    .getDisplayMetrics().density;
            Paint paint = s.holoPaint;
            // 3.283 (Tim: "black box around the
            // tuner"): NO filled band, NO border
            // box. The old draw filled a black
            // cover rect + dark-green rounded
            // band (0xFF0A1F14) with an orange
            // stroke around the whole tuner.
            // Now ticks, numbers, needle and the
            // CH/frequency label draw directly on
            // the solid-black ring background;
            // only the hairline dial baseline
            // remains. Needle follows the
            // delta-time spin offset every frame,
            // so drag movement is interpolated,
            // not stepped.
            float bandH = 76f * density;
            float bandCy = slide.centerY();
            RectF band = new RectF(slide.left,
                    bandCy - bandH / 2f, slide.right,
                    bandCy + bandH / 2f);
            paint.setStyle(Paint.Style.STROKE);
            float dialY = bandCy + 6f * density;
            // Centre dial line.
            paint.setColor(0xFF7DFFB2);
            paint.setAlpha(160);
            paint.setStrokeWidth(
                    Math.max(1f, density));
            canvas.drawLine(band.left
                    + 6f * density, dialY,
                    band.right - 6f * density,
                    dialY, paint);
            // Ticks + numbers.
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(false);
            for (int idx = 0; idx < count; idx++) {
                // 3.286: ticks name the item's real
                // channel, not its index -- with
                // private channels every public
                // number was shifted and the
                // divider got a tick.
                int slot = 0;
                try {
                    Object it = items.get(idx);
                    Object act = it.getClass()
                            .getField("action")
                            .get(it);
                    slot = PrivateWalkie271
                            .decodeSlot(act
                            .getClass()
                            .getField("number")
                            .getInt(act));
                } catch (Throwable ignored) {
                }
                if (slot <= 0) continue;
                int ch = slot;
                float x = slide.left
                        + tunerChannelFraction(
                                idx + 1, count)
                        * slide.width();
                x = Math.max(slide.left
                        + 8f * density,
                        Math.min(slide.right
                                - 8f * density, x));
                boolean major = ch % 5 == 0
                        || ch == 1;
                float tickH = (major ? 20f : 10f)
                        * density;
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(major
                        ? 0xFFFFB84F : 0xFF7DFFB2);
                paint.setAlpha(major ? 255 : 170);
                paint.setStrokeWidth(major
                        ? Math.max(1.5f,
                                1.5f * density)
                        : Math.max(1f, density));
                canvas.drawLine(x, dialY - tickH,
                        x, dialY, paint);
                if (major) {
                    paint.setStyle(
                            Paint.Style.FILL);
                    paint.setTextSize(
                            12f * density);
                    paint.setColor(0xFFFFB84F);
                    paint.setAlpha(255);
                    float tx = Math.max(
                            band.left
                                    + 10f * density,
                            Math.min(band.right
                                    - 10f * density,
                                    x));
                    canvas.drawText(
                            String.valueOf(ch), tx,
                            dialY + 20f * density,
                            paint);
                }
            }
            // Frequency readout, top of band.
            paint.setStyle(Paint.Style.FILL);
            paint.setTextSize(13f * density);
            paint.setFakeBoldText(true);
            paint.setColor(0xFF7DFFB2);
            paint.setAlpha(255);
            canvas.drawText(channel <= 0
                    ? "Public"
                    : "CH " + channel
                    + "  ·  "
                    + walkieFrequencyText(channel),
                    band.centerX(),
                    band.top + 18f * density,
                    paint);
            paint.setFakeBoldText(false);
            // Needle at the spin position.
            float needleX = slide.left
                    + tunerNeedleFraction(
                            spinOffset(view), count)
                    * slide.width();
            needleX = Math.max(slide.left
                    + 8f * density,
                    Math.min(slide.right
                            - 8f * density,
                            needleX));
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFFFF3B30);
            paint.setAlpha(255);
            paint.setStrokeWidth(
                    Math.max(2f, 2f * density));
            canvas.drawLine(needleX,
                    band.top + 4f * density,
                    needleX,
                    band.bottom - 4f * density,
                    paint);
            paint.setStyle(Paint.Style.FILL);
            android.graphics.Path tri =
                    new android.graphics.Path();
            tri.moveTo(needleX,
                    band.top + 12f * density);
            tri.lineTo(needleX - 7f * density,
                    band.top + 2f * density);
            tri.lineTo(needleX + 7f * density,
                    band.top + 2f * density);
            tri.close();
            canvas.drawPath(tri, paint);
            // Channel callout above the finger,
            // like the All apps alphabet callout.
            if (boolField(view, "fingerDown")
                    && boolField(view,
                            "spinActive")) {
                float lastX = floatField(view,
                        "lastX", needleX);
                float lastY = floatField(view,
                        "lastY", bandCy);
                float r = 40f * density;
                float cx = Math.max(
                        4f * density + r,
                        Math.min(view.getWidth()
                                - r - 4f * density,
                                lastX));
                float cy = lastY - 164f * density;
                if (cy < 8f * density + r) {
                    cy = 8f * density + r;
                }
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(0xFFFFB84F);
                paint.setAlpha(220);
                paint.setStrokeWidth(
                        Math.max(2f, 3f * density));
                canvas.drawLine(cx,
                        cy + 0.8f * r, lastX,
                        lastY - 18f * density,
                        paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFB84F);
                paint.setAlpha(255);
                canvas.drawCircle(cx, cy, r, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.BLACK);
                paint.setStrokeWidth(
                        Math.max(1.5f,
                                2f * density));
                canvas.drawCircle(cx, cy, r, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.BLACK);
                paint.setTextAlign(
                        Paint.Align.CENTER);
                paint.setFakeBoldText(true);
                paint.setTextSize(38f * density);
                canvas.drawText(
                        channel <= 0 ? "—"
                                : String.valueOf(
                                        channel), cx,
                        cy + 13f * density, paint);
                String pill = channel <= 0
                        ? (label.isEmpty()
                                ? "Public" : label)
                        : walkieFrequencyText(
                                channel);
                if (channel > 0
                        && !label.isEmpty()) {
                    pill = pill + "  ·  " + label;
                }
                paint.setTextSize(13f * density);
                float tw = paint.measureText(pill);
                float padX = 10f * density;
                RectF pr = new RectF(
                        cx - tw / 2f - padX,
                        cy + r + 4f * density,
                        cx + tw / 2f + padX,
                        cy + r + 30f * density);
                paint.setColor(Color.BLACK);
                paint.setAlpha(235);
                canvas.drawRoundRect(pr,
                        pr.height() / 2f,
                        pr.height() / 2f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(0xFFFFB84F);
                paint.setAlpha(255);
                paint.setStrokeWidth(
                        Math.max(1f, 1.6f * density));
                canvas.drawRoundRect(pr,
                        pr.height() / 2f,
                        pr.height() / 2f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                canvas.drawText(pill, cx,
                        pr.bottom - 7f * density,
                        paint);
                paint.setFakeBoldText(false);
            }
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }

    /** Ring-close roads that must also close
     *  search (3.290, Tim: search bar not
     *  closing with the ring, Finder sidebar
     *  unselectable + tabs covered). */
    public static final String[]
            SEARCH_CLOSE_ROADS_290 = {
            "choose-surface", "subring-surface",
            "location-maps", "surface-open",
            "home", "dismiss", "pause"};

    /**
     * 3.290 exact leak: surface roads added in
     * 3.289 (SettingsRing.ringChoose tap,
     * openMainSubRing287 pressure/dwell/swipe,
     * LocationPin287.openMaps) called
     * CircleMenuView.close() directly, bypassing
     * the host Listener.onChoose/onDismiss.
     * In overlay/recents hosts that listener is
     * what removes the full-screen overlay
     * window + RingSearchBox field
     * (hideOverlay); close() alone only hid the
     * ring view, leaving the search bar and a
     * touch-intercepting transparent window
     * over Finder -- sidebar taps dead, tabs
     * covered. In MainActivity host, close()
     * hid the field via syncRingSearchField
     * but left ringSearchOpen/keyboard/backdrop
     * state set. Central close for every
     * surface/app exit road: run the host
     * closer (sharedHostCloser: overlay
     * hideOverlay / recents hide / Main pager
     * menu-off), close the ring, then clear
     * MainActivity search state + backdrop.
     */
    public static void closeRingHost290(View ring) {
        if (ring == null) return;
        android.content.Context ctx =
                ring.getContext();
        try {
            java.lang.reflect.Field f = ring
                    .getClass().getDeclaredField(
                            "sharedHostCloser");
            f.setAccessible(true);
            Object closer = f.get(null);
            if (closer instanceof Runnable) {
                ((Runnable) closer).run();
            }
        } catch (Throwable ignored) {
        }
        try {
            ring.getClass().getMethod("close")
                    .invoke(ring);
        } catch (Throwable ignored) {
        }
        forceHideSearch292(ctx,
                "surface-host-close");
        try {
            StartupGuard.breadcrumb(ctx,
                    "search-close-with-ring-3.290");
        } catch (Throwable ignored) {
        }
    }

    // ---- 3.292 search-close guarantee ----
    // Tim, 3.291: "the search bar isn't
    // closing with the ring, why?" 3.290 fixed
    // surface roads that bypassed the host
    // listener, but every other close road
    // still trusted three fragile things:
    // (1) syncRingSearchField hiding the field
    //     on fireOpenChange -- flag, keyboard
    //     and backdrop stayed set;
    // (2) homeFailSafe/blackChrome trusting a
    //     stuck ringSearchOpen=true and doing
    //     nothing / staying black;
    // (3) searchBackdrop(false) refusing to
    //     restore while that flag was true,
    //     retrying 40x then giving up.
    // Plus RingSearchBox.destroy() never hid
    // its field, and hideRingSearch was looked
    // up with getDeclaredMethod on the host
    // class (subclass hosts missed).
    // Fix: ONE idempotent force-hide, hooked
    // at CircleMenuView.close() itself (every
    // choose/app/pressure/Back/extreme-left/
    // dock/surface road funnels there), on
    // detach (delayed, rehost-safe), Home,
    // Finder resume, surface open and home
    // resume repair. It clears Main field +
    // flag + keyboard + backdrop and every
    // registered RingSearchBox (overlay /
    // recents / voice), dismissing those
    // host windows. Search is visible only
    // while the ring/search is invoked; no
    // persistent home search bar exists --
    // the only bars are Main ringSearchField
    // and RingSearchBox.field, both covered.
    public static final String SEARCH_MARKER_292 =
            "holiday-search-close-3.292";
    public static final String[] SEARCH_CLOSE_ROADS_292 = {
            "home", "system-back", "pressure-back",
            "extreme-left", "app-all-apps",
            "app-recents", "app-favorites",
            "search-result", "dock-tap",
            "submenu-exit", "walkie", "messages",
            "settings", "finder", "app-launch",
            "screen-off-on", "task-switch",
            "overlay-host", "recents-host",
            "main-host", "idle-timeout",
            "keyboard-back", "close", "detach",
            "surface-open", "finder-resume",
            "home-resume-stuck-search"};

    /** Pure: known close road? */
    public static boolean searchCloseRoadKnown292(
            String road) {
        if (road == null) return false;
        for (String r : SEARCH_CLOSE_ROADS_292) {
            if (r.equals(road)) return true;
        }
        return road.startsWith("home")
                || road.startsWith("surface")
                || road.startsWith("dock")
                || road.startsWith("blackchrome")
                || road.startsWith("detach");
    }

    /** Pure state machine (harness table):
     *  {visible, flag, keyboard} after a
     *  close road. Known road -> all clear,
     *  whatever was stuck. */
    public static boolean[] searchStateAfterClose292(
            String road, boolean visible,
            boolean flag, boolean keyboard) {
        if (searchCloseRoadKnown292(road)) {
            return new boolean[]{false, false,
                    false};
        }
        return new boolean[]{visible, flag,
                keyboard};
    }

    /** Pure: Rescue diagnostic line. */
    public static String formatSearchDiagnostic292(
            String road, boolean visibleAfter,
            boolean flagAfter) {
        return "lastRingClose=" + road
                + " searchVisibleAfterClose="
                + visibleAfter
                + " ringSearchOpen=" + flagAfter;
    }

    private static volatile String
            lastRingCloseRoad292 = "none";
    private static volatile boolean
            lastSearchVisibleAfterClose292;
    private static volatile boolean
            lastRingSearchOpenAfterClose292;
    private static volatile boolean
            forceHidingSearch292;
    private static final java.util.Set<Object>
            SEARCH_BOXES292 =
            java.util.Collections.newSetFromMap(
                    new WeakHashMap<Object,
                            Boolean>());

    /** Smali hook: RingSearchBox.attachTo. */
    public static void registerSearchBox292(
            Object box) {
        if (box == null) return;
        synchronized (SEARCH_BOXES292) {
            SEARCH_BOXES292.add(box);
        }
        // 3.293: attachTo = ring opening in an
        // overlay/recents/voice host; undo the
        // home enforce non-focusable state so
        // search typing still works there.
        // 3.300: also VISIBLE + enabled -- a
        // field-only hide left it GONE and
        // re-attach never restored visibility.
        try {
            View f = searchBoxField292(box);
            if (f != null) {
                f.setEnabled(true);
                f.setFocusable(true);
                f.setFocusableInTouchMode(true);
                f.setClickable(true);
                f.setVisibility(View.VISIBLE);
            }
        } catch (Throwable ignored) {
        }
    }

    public static String searchDiagnosticLine292(
            Context ctx) {
        boolean boxVisible = false;
        try {
            java.util.List<Object> boxes;
            synchronized (SEARCH_BOXES292) {
                boxes = new java.util.ArrayList<>(
                        SEARCH_BOXES292);
            }
            for (Object box : boxes) {
                View f = searchBoxField292(box);
                if (f != null && f.getVisibility()
                        == View.VISIBLE
                        && f.isShown()) {
                    boxVisible = true;
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
        return formatSearchDiagnostic292(
                lastRingCloseRoad292,
                lastSearchVisibleAfterClose292,
                lastRingSearchOpenAfterClose292)
                + " searchBoxVisibleNow="
                + boxVisible
                + " searchVisibleOnHome="
                + homeSearchVisible293
                + " searchFocusedOnHome="
                + homeSearchFocused293
                + " imeVisibleOnHome="
                + homeImeVisible293
                + " homeSearchView="
                + homeSearchView293
                + " searchState300="
                + searchStateName300(
                        searchState300);
    }

    private static java.lang.reflect.Field
            fieldInHierarchy292(Object o,
                    String name) {
        for (Class<?> c = o == null ? null
                : o.getClass(); c != null;
                c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f =
                        c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
            }
        }
        return null;
    }

    private static Object objectField292(
            Object o, String name) {
        try {
            java.lang.reflect.Field f =
                    fieldInHierarchy292(o, name);
            return f == null ? null : f.get(o);
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean boolFieldHierarchy292(
            Object o, String name) {
        try {
            java.lang.reflect.Field f =
                    fieldInHierarchy292(o, name);
            return f != null && f.getBoolean(o);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void setBoolField292(
            Object o, String name, boolean v) {
        try {
            java.lang.reflect.Field f =
                    fieldInHierarchy292(o, name);
            if (f != null) f.setBoolean(o, v);
        } catch (Throwable ignored) {
        }
    }

    static Activity activityOfContext292(
            Context ctx) {
        Context c = ctx;
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) {
                return (Activity) c;
            }
            c = ((ContextWrapper) c)
                    .getBaseContext();
        }
        return c instanceof Activity
                ? (Activity) c : null;
    }

    private static Context contextOf292(
            Object host) {
        try {
            if (host instanceof View) {
                return ((View) host).getContext();
            }
            if (host instanceof Context) {
                return (Context) host;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    static boolean searchFieldVisible292(
            Activity activity) {
        try {
            Object f = objectField292(activity,
                    "ringSearchField");
            return f instanceof View
                    && ((View) f).getVisibility()
                            == View.VISIBLE;
        } catch (Throwable t) {
            return false;
        }
    }

    private static View searchBoxField292(
            Object box) {
        Object f = objectField292(box, "field");
        return f instanceof View ? (View) f
                : null;
    }

    private static void dismissKeyboard292(
            Context ctx, View tokenView) {
        try {
            if (ctx == null) return;
            Object imm = ctx.getSystemService(
                    Context.INPUT_METHOD_SERVICE);
            if (imm instanceof android.view
                    .inputmethod
                    .InputMethodManager
                    && tokenView != null
                    && tokenView.getWindowToken()
                            != null) {
                ((android.view.inputmethod
                        .InputMethodManager) imm)
                        .hideSoftInputFromWindow(
                                tokenView
                                        .getWindowToken(),
                                0);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---- 3.293 search/keyboard over home ----
    // Tim screenshots 732/731: home scene clean
    // (no bar), then full keyboard open over the
    // lower scene with NO visible field. The bar
    // was MainActivity.ringSearchField (stage
    // child, gravity bottom, hint "Search apps,
    // contacts, messages, files, web"; visible
    // whenever the ring is open via
    // syncRingSearchField(true), focused +
    // keyboard only when search is invoked via
    // openRingSearch). 3.292 force-hide set it
    // GONE, so the bar disappeared -- but the
    // field kept focus (hideRingSearch never
    // clearFocus; sync(false) only GONE), and
    // homeFailSafe/blackChrome only repaired
    // when ringSearchOpen was stuck true or the
    // field was VISIBLE. Field GONE + flag false
    // + focus retained + IME up slipped every
    // guard, and Android restores the IME for a
    // focused EditText on resume
    // (windowSoftInputMode=adjustResize, no
    // stateHidden), reopening the keyboard over
    // the homescreen. A posted showSoftInput
    // from openRingSearch can also land after
    // the close hide. Fix: on home (ring
    // closed, home page, no embedded messages)
    // ALWAYS enforce, whatever the flag/
    // visibility: park focus on stage/decor,
    // field non-focusable/non-clickable/GONE,
    // clear any focused EditText in the decor
    // (BrowserPage urlBar focus-search road),
    // hide IME via decor token + insets
    // controller, and re-enforce delayed
    // (200/700ms) for the posted-show race.
    // Ring open re-enables focusable
    // (onRingOpen / noteDraw / box attach).
    public static final String SEARCH_MARKER_293 =
            "search-home-keyboard-3.293";
    private static volatile boolean
            homeSearchVisible293;
    private static volatile boolean
            homeSearchFocused293;
    private static volatile boolean
            homeImeVisible293;
    private static volatile String
            homeSearchView293 = "none";
    private static volatile int
            homeEnforceGen293;

    /** Pure: enforce home search hidden? */
    public static boolean
            shouldEnforceHomeSearch293(
                    boolean ringOpen,
                    boolean embeddedMessages,
                    boolean pageIsHome) {
        return !ringOpen && !embeddedMessages
                && pageIsHome;
    }

    /** Pure: Back on home consumes to dismiss
     *  keyboard/search first? */
    public static boolean homeBackConsumes293(
            boolean ringOpen, boolean searchOpen,
            boolean embeddedMessages,
            boolean pageIsHome, boolean imeVisible,
            boolean searchVisibleOrFocused) {
        return shouldEnforceHomeSearch293(
                ringOpen, embeddedMessages,
                pageIsHome)
                && !searchOpen
                && (imeVisible
                        || searchVisibleOrFocused);
    }

    private static boolean imeVisible293(
            Activity activity) {
        try {
            if (activity == null) return false;
            if (boolFieldHierarchy292(activity,
                    "ringSearchImeVisible")) {
                return true;
            }
            if (android.os.Build.VERSION.SDK_INT
                    >= 30) {
                View decor = activity.getWindow()
                        .getDecorView();
                Object insets = decor
                        .getRootWindowInsets();
                if (insets != null) {
                    Class<?> typeCls = Class
                            .forName("android.view"
                                    + ".WindowInsets$Type");
                    int ime = (Integer) typeCls
                            .getMethod("ime")
                            .invoke(null);
                    Object vis = insets.getClass()
                            .getMethod("isVisible",
                                    int.class)
                            .invoke(insets, ime);
                    return Boolean.TRUE.equals(vis);
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void hideIme293(
            Activity activity) {
        try {
            if (activity == null) return;
            View decor = activity.getWindow()
                    .getDecorView();
            dismissKeyboard292(activity, decor);
            if (android.os.Build.VERSION.SDK_INT
                    >= 30 && decor != null) {
                Object controller = decor
                        .getWindowInsetsController();
                if (controller != null) {
                    Class<?> typeCls = Class
                            .forName("android.view"
                                    + ".WindowInsets$Type");
                    int ime = (Integer) typeCls
                            .getMethod("ime")
                            .invoke(null);
                    controller.getClass()
                            .getMethod("hide",
                                    int.class)
                            .invoke(controller, ime);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static View focusedEditText293(
            View root) {
        try {
            if (root == null) return null;
            View f = root.findFocus();
            return f instanceof
                    android.widget.EditText
                    ? f : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Park focus on a non-text view so focus
     *  search cannot land on BrowserPage
     *  urlBar/torrentBox and reopen the IME. */
    private static void parkFocus293(
            Activity activity) {
        try {
            View stage = fieldView(activity,
                    "stage");
            View target = stage != null ? stage
                    : activity.getWindow()
                            .getDecorView();
            if (target != null) {
                target.setFocusable(true);
                target.setFocusableInTouchMode(
                        true);
                target.requestFocus();
            }
        } catch (Throwable ignored) {
        }
    }

    /** MainActivity road: flags first (so
     *  backdrop restore is allowed), park
     *  focus, field non-focusable/GONE, IME
     *  hidden via decor. 3.293: GONE alone
     *  left focus + IME over the homescreen. */
    private static void hideMainSearch292(
            Activity activity) {
        if (activity == null) return;
        // 3.300: Main search field lives in
        // MainActivity only. Running this on
        // Finder/Settings activity parked
        // focus, cleared its focused EditText
        // and hid its IME -- Finder Settings
        // search died on every Finder resume.
        // Overlay boxes are hidden separately.
        if (!isMainActivity293(activity)) {
            return;
        }
        setBoolField292(activity,
                "ringSearchOpen", false);
        setBoolField292(activity,
                "ringSearchImeVisible", false);
        setBoolField292(activity,
                "ringSearchFieldGesture", false);
        Object f = objectField292(activity,
                "ringSearchField");
        if (f instanceof View) {
            View field = (View) f;
            parkFocus293(activity);
            try {
                field.clearFocus();
            } catch (Throwable ignored) {
            }
            field.setFocusable(false);
            field.setFocusableInTouchMode(false);
            field.setClickable(false);
            field.setVisibility(View.GONE);
        }
        try {
            for (Class<?> c = activity.getClass();
                    c != null;
                    c = c.getSuperclass()) {
                try {
                    Method m = c.getDeclaredMethod(
                            "hideRingSearch");
                    m.setAccessible(true);
                    m.invoke(activity);
                    break;
                } catch (NoSuchMethodException e) {
                }
            }
        } catch (Throwable ignored) {
        }
        // hideRingSearch may have re-shown via
        // sync/backdrop roads; re-assert.
        setBoolField292(activity,
                "ringSearchOpen", false);
        setBoolField292(activity,
                "ringSearchImeVisible", false);
        if (f instanceof View) {
            View field = (View) f;
            try {
                field.clearFocus();
            } catch (Throwable ignored) {
            }
            field.setFocusable(false);
            field.setFocusableInTouchMode(false);
            field.setClickable(false);
            field.setVisibility(View.GONE);
        }
        // Any other focused EditText in the
        // decor (BrowserPage urlBar after focus
        // search) loses focus on home.
        try {
            View decor = activity.getWindow()
                    .getDecorView();
            View focused = focusedEditText293(
                    decor);
            if (focused != null) {
                parkFocus293(activity);
                focused.clearFocus();
            }
        } catch (Throwable ignored) {
        }
        hideIme293(activity);
    }

    private static boolean isMainActivity293(
            Activity activity) {
        return activity != null
                && activity.getClass().getName()
                        .endsWith(".MainActivity");
    }

    private static void snapshotHomeSearch293(
            Activity activity) {
        try {
            Object f = objectField292(activity,
                    "ringSearchField");
            homeSearchVisible293 =
                    f instanceof View
                    && ((View) f).getVisibility()
                            == View.VISIBLE
                    && ((View) f).isShown();
            homeSearchFocused293 =
                    f instanceof View
                    && ((View) f).hasFocus();
            homeImeVisible293 =
                    imeVisible293(activity);
            homeSearchView293 = f == null
                    ? "none"
                    : "MainActivity.ringSearchField("
                            + f.getClass()
                                    .getSimpleName()
                            + ")";
        } catch (Throwable ignored) {
        }
    }

    /** 3.293: unconditional home enforce.
     *  Ring closed + home page + no embedded
     *  messages => no search bar, no focused
     *  search field, no keyboard over the
     *  scene, whatever flags/visibility say.
     *  Delayed re-enforce catches IME restore
     *  on resume and posted showSoftInput
     *  landing after the close hide. */
    public static boolean
            enforceHomeSearchHidden293(
                    Activity activity,
                    String road) {
        return enforceHomeSearchHidden293(
                activity, road, true);
    }

    private static boolean
            enforceHomeSearchHidden293(
                    Activity activity, String road,
                    boolean scheduleDelayed) {
        try {
            if (!isMainActivity293(activity)) {
                return false;
            }
            boolean ringOpen =
                    ringIsOpen283(activity);
            boolean embedded = false;
            try {
                embedded = MessageRingActivity
                        .isEmbeddedOpen283();
            } catch (Throwable ignored) {
            }
            boolean pageHome = intField(activity,
                    "currentPage", 1) == 1;
            if (!shouldEnforceHomeSearch293(
                    ringOpen, embedded,
                    pageHome)) {
                return false;
            }
            // 3.300: never enforce over an
            // opening/open search or while the
            // search flag is set (user typing);
            // delayed re-enforce rechecks here
            // and opening bumps the generation.
            if (!searchEnforceAllowed300(
                    searchState300, ringOpen,
                    boolFieldHierarchy292(activity,
                            "ringSearchOpen"))) {
                return false;
            }
            boolean wasVisible =
                    searchFieldVisible292(
                            activity);
            Object f = objectField292(activity,
                    "ringSearchField");
            boolean wasFocused =
                    f instanceof View
                    && ((View) f).hasFocus();
            boolean wasIme =
                    imeVisible293(activity);
            hideMainSearch292(activity);
            // Registered boxes whose own ring is
            // closed: field gone/non-focusable.
            // A box whose overlay ring is open
            // is left alone.
            java.util.List<Object> boxes;
            synchronized (SEARCH_BOXES292) {
                boxes = new java.util
                        .ArrayList<>(
                        SEARCH_BOXES292);
            }
            for (Object box : boxes) {
                try {
                    Object menu = objectField292(
                            box, "menu");
                    if (menu instanceof View
                            && boolField(
                                    (View) menu,
                                    "open")) {
                        continue;
                    }
                    View bf =
                            searchBoxField292(box);
                    if (bf != null) {
                        bf.clearFocus();
                        bf.setFocusable(false);
                        bf.setFocusableInTouchMode(
                                false);
                        bf.setClickable(false);
                        bf.setVisibility(
                                View.GONE);
                    }
                } catch (Throwable ignored) {
                }
            }
            hideIme293(activity);
            snapshotHomeSearch293(activity);
            if (wasVisible || wasFocused
                    || wasIme) {
                StartupGuard.breadcrumb(activity,
                        SEARCH_MARKER_293
                        + " road=" + road
                        + " wasVisible="
                        + wasVisible
                        + " wasFocused="
                        + wasFocused
                        + " wasIme=" + wasIme);
            }
            if (scheduleDelayed) {
                final int gen =
                        ++homeEnforceGen293;
                final Activity act = activity;
                try {
                    View decor = activity
                            .getWindow()
                            .getDecorView();
                    for (long delay : new long[]{
                            200L, 700L}) {
                        decor.postDelayed(() -> {
                            try {
                                if (gen
                                        == homeEnforceGen293) {
                                    enforceHomeSearchHidden293(
                                            act,
                                            road
                                            + "-delayed",
                                            false);
                                }
                            } catch (Throwable
                                    ignored) {
                            }
                        }, delay);
                    }
                } catch (Throwable ignored) {
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Smali hook: MainActivity
     *  onBackPressed entry. Back on home with
     *  keyboard/search up dismisses it first;
     *  never reopens ring/search. */
    public static boolean onHomeBack293(
            Activity activity) {
        try {
            if (!isMainActivity293(activity)) {
                return false;
            }
            boolean ringOpen =
                    ringIsOpen283(activity);
            boolean searchOpen =
                    boolFieldHierarchy292(
                            activity,
                            "ringSearchOpen");
            boolean embedded = false;
            try {
                embedded = MessageRingActivity
                        .isEmbeddedOpen283();
            } catch (Throwable ignored) {
            }
            boolean pageHome = intField(activity,
                    "currentPage", 1) == 1;
            Object f = objectField292(activity,
                    "ringSearchField");
            boolean visOrFocused =
                    searchFieldVisible292(activity)
                    || (f instanceof View
                            && ((View) f)
                                    .hasFocus())
                    || focusedEditText293(
                            activity.getWindow()
                                    .getDecorView())
                            != null;
            if (!homeBackConsumes293(ringOpen,
                    searchOpen, embedded,
                    pageHome,
                    imeVisible293(activity),
                    visOrFocused)) {
                return false;
            }
            enforceHomeSearchHidden293(activity,
                    "home-back");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Ring opening: search field focusable
     *  again (sync shows it with the ring;
     *  tap/openRingSearch focuses it). */
    public static void
            reenableSearchField293(View ring) {
        try {
            Activity activity =
                    activityOf287(ring);
            if (!isMainActivity293(activity)) {
                return;
            }
            Object f = objectField292(activity,
                    "ringSearchField");
            if (f instanceof View) {
                restoreSearchField300((View) f,
                        false);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---- 3.300 search cannot open ----
    // Tim, 3.299: "I can't search." Audit of
    // every search road found the close side
    // (3.292 force-hide + 3.293 home enforce)
    // had no matching open side:
    // (1) syncRingSearchField(true) and
    //     openRingSearch set the field VISIBLE
    //     and requestFocus() but never restore
    //     focusable/focusableInTouchMode/
    //     clickable/enabled that the close
    //     roads cleared -- requestFocus on a
    //     non-focusable EditText fails and the
    //     posted showSoftInput no-ops. The
    //     only restore was noteDraw/onRingOpen
    //     (ring-open draws), so any road that
    //     disabled the field after the last
    //     draw left a visible dead bar.
    // (2) openRingSearch sets ringSearchOpen
    //     then attachRingToStage; a rehost
    //     attachTo calls CircleMenuView
    //     .close() first, whose 3.292 funnel
    //     force-hid the search being opened
    //     (flag cleared, field disabled/GONE)
    //     mid-open.
    // (3) enforceHomeSearchHidden293 delayed
    //     re-enforce (200/700ms) was only
    //     generation-checked against newer
    //     enforces, never cancelled by a
    //     search opening, and did not check
    //     ringSearchOpen.
    // (4) forceHideSearch292 on Finder resume
    //     ran hideMainSearch292 on the Finder
    //     activity: park focus + clear any
    //     focused EditText + hide IME in the
    //     Finder window, killing Finder
    //     Settings search focus/keyboard.
    // (5) RingSearchBox re-attach restored
    //     focusable/clickable but not
    //     VISIBLE after a field-only hide.
    // (6) MainActivity idle-hide was still
    //     2000ms (RingSearchBox got the
    //     intended 5000ms SearchIdle patch):
    //     keyboard vanished 2s after opening
    //     if Tim paused before typing.
    // Fix: explicit state machine
    // CLOSED->OPENING->OPEN->CLOSING. Open
    // (smali hook at openRingSearch entry,
    // before attach) cancels pending home
    // enforce, restores field flags +
    // visibility + z-order, wraps focus
    // listener (original preserved), and
    // posts focus+IME after the original
    // body. Sync-show hook restores flags
    // every ring open. Force-hide during a
    // fresh OPENING is the rehost close and
    // must not kill the opening search.
    // Home enforce never runs while OPENING/
    // OPEN or ringSearchOpen. Non-Main
    // force-hide never touches that
    // window's focus/IME (Finder search).
    public static final String SEARCH_MARKER_300 =
            "search-open-state-3.300";
    public static final int SEARCH_CLOSED300 = 0;
    public static final int SEARCH_OPENING300 = 1;
    public static final int SEARCH_OPEN300 = 2;
    public static final int SEARCH_CLOSING300 = 3;
    private static volatile int searchState300 =
            SEARCH_CLOSED300;
    private static volatile long
            searchOpeningSince300;
    // 3.300 live touch state (onTouch hook
    // MotionEvent actions) for pin gating.
    private static volatile boolean
            touchActive300;
    private static volatile long touchLastMs300;
    // 3.302 pin gate root fix (shot 773
    // duplicate pin-map hands-off):
    // touchActive300 was set by any
    // DOWN/MOVE anywhere through the
    // onMenuTouch hook only, and an UP
    // delivered to another handler
    // (screenshot gesture, overlay,
    // system) left it true for the 3s
    // cap while slideTouch289 trusted
    // stale lastX/lastY. Pin now needs
    // the finger down INSIDE the slide
    // area this frame (pinInSlide302,
    // recomputed on every DOWN/MOVE
    // from the event coords), cleared
    // on UP/CANCEL/POINTER_UP/OUTSIDE,
    // ring open/close, and hands-off
    // selection change.
    private static volatile boolean
            pinInSlide302;
    private static volatile int
            lastPinSel302 = Integer.MIN_VALUE;

    /** Pure 3.302 pin gate: finger down
     *  inside slide area with a fresh
     *  touch stamp, or alphabet-index
     *  dragging with a fresh stamp.
     *  Hands-off / outside-slide / stale
     *  stamp = no pin, ever. */
    public static boolean pinGate302(
            boolean fingerDown,
            boolean inSlide, long ageMs,
            boolean indexDragging) {
        if (!fingerDown || ageMs < 0
                || ageMs >= 3000L) {
            return false;
        }
        return inSlide || indexDragging;
    }

    /** Pure: pin state after a touch
     *  action: 0=DOWN 1=MOVE in slide ->
     *  true; MOVE outside, UP, CANCEL,
     *  POINTER_UP, OUTSIDE -> false;
     *  other actions keep prior state. */
    public static boolean pinAfterTouch302(
            boolean prior, int actionMasked,
            boolean eventInSlide) {
        switch (actionMasked) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                return eventInSlide;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_OUTSIDE:
                return false;
            default:
                return prior;
        }
    }

    /** Pure: pin may show only with a live
     *  touch (DOWN/MOVE, no UP/CANCEL) no
     *  older than 3s (missed-up cap);
     *  hands-off pin absent (shots 757,
     *  769 duplicate pin-map above pill).
     *  3.301: cap tightened 10s -> 3s --
     *  onTouch hooks onMenuTouch only, so
     *  a slide-area UP on another handler
     *  (or screenshot gesture) left
     *  touchActive + stuck fingerDown
     *  true and the pin lingered up to
     *  10s hands-off. Tradeoff: holding
     *  the slider perfectly still >3s
     *  hides the pin until the next MOVE
     *  refreshes it; pill stays. */
    public static boolean pinTouchLive300(
            boolean touchActive, long ageMs) {
        return touchActive && ageMs >= 0
                && ageMs < 3000L;
    }

    /** Pure: search bar hit-test wins over
     *  ring overlay when its elevation is
     *  above the ring's (z-order), whatever
     *  child order re-attach left. */
    public static boolean
            searchBarAboveOverlay300(
                    float fieldElevation,
                    float ringElevation) {
        return fieldElevation > ringElevation;
    }

    /** Pure state machine (harness table). */
    public static int searchTransition300(
            int state, String event) {
        if (event == null) return state;
        switch (event) {
            case "open-req":
                return state == SEARCH_OPEN300
                        ? SEARCH_OPEN300
                        : SEARCH_OPENING300;
            case "open-done":
            case "field-focus":
                return SEARCH_OPEN300;
            case "rehost-close":
                // attachTo close() mid-open must
                // not kill the opening search;
                // a genuine close while OPEN
                // still closes.
                return state == SEARCH_OPENING300
                        ? SEARCH_OPENING300
                        : SEARCH_CLOSING300;
            case "close-req":
                return state == SEARCH_CLOSED300
                        ? SEARCH_CLOSED300
                        : SEARCH_CLOSING300;
            case "close-done":
                return SEARCH_CLOSED300;
            default:
                return state;
        }
    }

    /** Pure: home enforce may run only fully
     *  closed -- never while opening/open,
     *  ring open, or search flag set (user
     *  typing). */
    public static boolean
            searchEnforceAllowed300(int state,
                    boolean ringOpen,
                    boolean searchFlagOpen) {
        return state == SEARCH_CLOSED300
                && !ringOpen && !searchFlagOpen;
    }

    /** Pure: {focusable, clickable} the field
     *  must have in each state. Non-focusable
     *  only in CLOSED/CLOSING. */
    public static boolean[]
            searchFieldFlags300(int state) {
        boolean live = state == SEARCH_OPENING300
                || state == SEARCH_OPEN300;
        return new boolean[]{live, live};
    }

    /** Pure: force-hide arriving during a
     *  fresh OPENING is the attachTo rehost
     *  close, not a user close. Stale
     *  OPENING (>1500ms, open threw) does
     *  not block a real close. */
    public static boolean
            searchRehostGuard300(int state,
                    long openingAgeMs) {
        return state == SEARCH_OPENING300
                && openingAgeMs >= 0
                && openingAgeMs < 1500L;
    }

    /** Pure: search result match (query
     *  substring, case-insensitive; empty
     *  query matches all) -- harness fake
     *  data mirrors watcher/settings filter
     *  semantics. */
    public static boolean searchMatches300(
            String query, String label) {
        if (label == null) return false;
        if (query == null
                || query.trim().isEmpty()) {
            return true;
        }
        return label.toLowerCase(
                java.util.Locale.ROOT).contains(
                query.trim().toLowerCase(
                        java.util.Locale.ROOT));
    }

    public static String searchStateName300(
            int state) {
        switch (state) {
            case SEARCH_OPENING300:
                return "OPENING";
            case SEARCH_OPEN300:
                return "OPEN";
            case SEARCH_CLOSING300:
                return "CLOSING";
            default:
                return "CLOSED";
        }
    }

    private static final java.util.Set<View>
            SEARCH_FOCUS_WRAPPED300 =
            java.util.Collections.newSetFromMap(
                    new WeakHashMap<View,
                            Boolean>());

    /** Restore every flag the close roads
     *  clear. show=true also VISIBLE +
     *  bringToFront (open road); sync road
     *  owns visibility itself. */
    private static void restoreSearchField300(
            View field, boolean show) {
        if (field == null) return;
        try {
            field.setEnabled(true);
            field.setFocusable(true);
            field.setFocusableInTouchMode(true);
            field.setClickable(true);
            // 3.300 shot 757: search bar must
            // be topmost/touchable above the
            // full-screen ring/map overlay
            // sibling. bringToFront alone
            // loses if the ring re-attaches
            // after; elevation wins z-order
            // and hit-testing regardless of
            // child order.
            float density300 = field
                    .getResources()
                    .getDisplayMetrics().density;
            field.setElevation(24f * density300);
            field.setTranslationZ(
                    24f * density300);
            if (show) {
                field.setVisibility(View.VISIBLE);
                field.bringToFront();
            }
            wrapSearchFocus300(field);
        } catch (Throwable ignored) {
        }
    }

    /** Wrap focus listener once (original
     *  noteRingSearchActivity preserved):
     *  focus gain = search OPEN, cancels
     *  pending home enforce, IME ensured.
     *  This is the tap-the-bar road, which
     *  never calls openRingSearch until
     *  text changes. */
    private static void wrapSearchFocus300(
            final View field) {
        try {
            synchronized (SEARCH_FOCUS_WRAPPED300) {
                if (SEARCH_FOCUS_WRAPPED300
                        .contains(field)) {
                    return;
                }
                SEARCH_FOCUS_WRAPPED300.add(field);
            }
            final View.OnFocusChangeListener orig =
                    field.getOnFocusChangeListener();
            field.setOnFocusChangeListener(
                    (v, hasFocus) -> {
                        try {
                            if (orig != null) {
                                orig.onFocusChange(v,
                                        hasFocus);
                            }
                        } catch (Throwable ignored) {
                        }
                        if (hasFocus) {
                            searchState300 =
                                    searchTransition300(
                                            searchState300,
                                            "field-focus");
                            homeEnforceGen293++;
                            showSearchIme300(v);
                        }
                    });
        } catch (Throwable ignored) {
        }
    }

    private static void showSearchIme300(
            final View field) {
        try {
            if (field == null) return;
            field.post(() -> {
                try {
                    if (searchState300
                            != SEARCH_OPEN300
                            && searchState300
                            != SEARCH_OPENING300) {
                        return;
                    }
                    if (!field.hasFocus()) {
                        field.requestFocus();
                    }
                    Object imm = field.getContext()
                            .getSystemService(
                                    Context
                                    .INPUT_METHOD_SERVICE);
                    if (imm instanceof android.view
                            .inputmethod
                            .InputMethodManager) {
                        ((android.view.inputmethod
                                .InputMethodManager)
                                imm).showSoftInput(
                                field, 0);
                    }
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** Smali hook: MainActivity
     *  openRingSearch(String) entry, before
     *  attachRingToStage (rehost close) and
     *  before the original requestFocus on
     *  a possibly non-focusable field. */
    public static void onSearchOpen300(
            final Activity activity) {
        try {
            if (!isMainActivity293(activity)) {
                return;
            }
            searchState300 = searchTransition300(
                    searchState300, "open-req");
            searchOpeningSince300 =
                    SystemClock.uptimeMillis();
            // Cancel pending delayed home
            // enforce: it must never land on
            // an opening/open search.
            homeEnforceGen293++;
            Object f = objectField292(activity,
                    "ringSearchField");
            if (f instanceof View) {
                final View field = (View) f;
                restoreSearchField300(field, true);
                // After the original body (which
                // may rehost-close, show ring,
                // requestFocus, post its own
                // showSoftInput): re-assert
                // flags/focus/IME and settle
                // OPEN. Retry once for the IME
                // restore race.
                for (long delay : new long[]{
                        60L, 350L}) {
                    field.postDelayed(() -> {
                        try {
                            if (searchState300
                                    != SEARCH_OPENING300
                                    && searchState300
                                    != SEARCH_OPEN300) {
                                return;
                            }
                            restoreSearchField300(
                                    field, true);
                            if (!field.hasFocus()) {
                                field.requestFocus();
                            }
                            searchState300 =
                                    searchTransition300(
                                            searchState300,
                                            "open-done");
                            showSearchIme300(field);
                        } catch (Throwable ignored) {
                        }
                    }, delay);
                }
            }
            StartupGuard.breadcrumb(activity,
                    SEARCH_MARKER_300 + " open");
        } catch (Throwable ignored) {
        }
    }

    /** Smali hook: MainActivity
     *  syncRingSearchField(boolean) entry.
     *  Show = ring opening, bar visible:
     *  restore flags + z-order so tap-the-
     *  bar works even if no draw follows.
     *  Hide outside OPENING settles CLOSED
     *  (close funnel also force-hides). */
    /** Pure 3.321: search bar hidden
     *  in Camera (15) / Location (16)
     *  / Open-apps (3) submenus;
     *  explicit search parent 14 and
     *  main ring keep the bar. */
    public static boolean
            searchHiddenParent321(
                    int parent) {
        return parent == 3
                || parent == 15
                || parent == 16;
    }

    public static String search321Marker() {
        return "street-dock-search-3.321";
    }

    public static void onSyncSearch300(
            Activity activity, boolean show) {
        try {
            if (!isMainActivity293(activity)) {
                return;
            }
            // 3.321 root: sync(true) on
            // ring opening re-showed the
            // bar in Camera/Location/
            // recents after entry hides.
            View ring321 = fieldView(
                    activity, "circleMenu");
            int parent321 = ring321 == null
                    ? -1
                    : intField(ring321,
                            "parent", -1);
            if (show
                    && searchHiddenParent321(
                            parent321)) {
                forceHideSearchFieldOnly292(
                        activity,
                        "submenu-321");
                // Original sync body runs
                // after this hook and
                // re-shows; re-hide after.
                final Activity act321 =
                        activity;
                ring321.postDelayed(() -> {
                    try {
                        View r = fieldView(
                                act321,
                                "circleMenu");
                        int par = r == null
                                ? -1
                                : intField(r,
                                        "parent",
                                        -1);
                        if (searchHiddenParent321(
                                par)) {
                            forceHideSearchFieldOnly292(
                                    act321,
                                    "submenu-321-post");
                        }
                    } catch (Throwable ignored) {
                    }
                }, 120L);
                return;
            }
            if (show) {
                homeEnforceGen293++;
                Object f = objectField292(
                        activity,
                        "ringSearchField");
                if (f instanceof View) {
                    restoreSearchField300(
                            (View) f, false);
                    ((View) f).bringToFront();
                }
            } else if (searchState300
                    != SEARCH_OPENING300) {
                searchState300 =
                        searchTransition300(
                                searchState300,
                                "close-done");
            }
        } catch (Throwable ignored) {
        }
    }

    /** Every registered RingSearchBox:
     *  field GONE first (destroy() alone
     *  never hid it), keyboard dismissed;
     *  destroy only on full close. */
    private static void hideSearchBoxes292(
            boolean destroy) {
        java.util.List<Object> boxes;
        synchronized (SEARCH_BOXES292) {
            boxes = new java.util.ArrayList<>(
                    SEARCH_BOXES292);
        }
        for (Object box : boxes) {
            try {
                View field = searchBoxField292(box);
                if (field != null) {
                    try {
                        field.clearFocus();
                    } catch (Throwable ignored) {
                    }
                    field.setFocusable(false);
                    field.setFocusableInTouchMode(
                            false);
                    field.setClickable(false);
                    field.setVisibility(View.GONE);
                    dismissKeyboard292(
                            field.getContext(),
                            field);
                }
                try {
                    Method m = box.getClass()
                            .getDeclaredMethod(
                                    "hideKeyboardNow");
                    m.setAccessible(true);
                    m.invoke(box);
                } catch (Throwable ignored) {
                }
                if (destroy) {
                    try {
                        box.getClass().getMethod(
                                "destroy")
                                .invoke(box);
                    } catch (Throwable ignored) {
                    }
                    synchronized (SEARCH_BOXES292) {
                        SEARCH_BOXES292.remove(box);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static void dismissOverlayInternal292() {
        String[][] targets = {
                {"app.control.launcher"
                        + ".OverlayRingService",
                        "instance", "hideOverlay"},
                {"app.control.launcher"
                        + ".RecentsKeyService",
                        "instance", "hideRing"}};
        for (String[] t : targets) {
            try {
                Class<?> cls = Class.forName(t[0]);
                java.lang.reflect.Field f = cls
                        .getDeclaredField(t[1]);
                f.setAccessible(true);
                Object svc = f.get(null);
                if (svc == null) continue;
                Method m = cls.getDeclaredMethod(
                        t[2]);
                m.setAccessible(true);
                m.invoke(svc);
            } catch (Throwable ignored) {
            }
        }
    }

    /** Central force-hide (full close):
     *  Main field/flag/keyboard/backdrop +
     *  overlay/recents/voice search boxes +
     *  host windows. Idempotent, reentrancy-
     *  guarded (hideOverlay -> menu.close ->
     *  here). Safe when search never open. */
    public static void forceHideSearch292(
            Object host, String road) {
        String r = road == null || road.isEmpty()
                ? "close" : road;
        if (forceHidingSearch292) return;
        // 3.300: attachTo rehost close() fires
        // this funnel mid-openRingSearch
        // (state OPENING, fresh). Killing Main
        // search there disabled the field the
        // open road was about to focus. Hide
        // overlay boxes only; open hook
        // re-asserts flags/focus/IME after.
        if (searchRehostGuard300(searchState300,
                SystemClock.uptimeMillis()
                        - searchOpeningSince300)) {
            try {
                hideSearchBoxes292(true);
                Context ctx300 =
                        contextOf292(host);
                if (ctx300 != null) {
                    StartupGuard.breadcrumb(ctx300,
                            SEARCH_MARKER_300
                            + " rehost-close-skipped"
                            + " road=" + r);
                }
            } catch (Throwable ignored) {
            }
            return;
        }
        forceHidingSearch292 = true;
        searchState300 = searchTransition300(
                searchState300, "close-req");
        try {
            Context ctx = contextOf292(host);
            Activity activity =
                    activityOfContext292(ctx);
            hideMainSearch292(activity);
            hideSearchBoxes292(true);
            dismissOverlayInternal292();
            // Host close may have re-shown or
            // left Main state; clear again,
            // then backdrop (flag now false,
            // restore allowed; ring-close-entry
            // road retries until open=false).
            hideMainSearch292(activity);
            hideSearchBoxes292(true);
            if (activity != null) {
                searchBackdrop(activity, false);
            }
            boolean visible = activity != null
                    && searchFieldVisible292(
                            activity);
            if (!visible) {
                java.util.List<Object> boxes;
                synchronized (SEARCH_BOXES292) {
                    boxes = new java.util
                            .ArrayList<>(
                            SEARCH_BOXES292);
                }
                for (Object box : boxes) {
                    View f = searchBoxField292(box);
                    if (f != null
                            && f.getVisibility()
                                    == View.VISIBLE
                            && f.isShown()) {
                        visible = true;
                        break;
                    }
                }
            }
            boolean flag = activity != null
                    && boolFieldHierarchy292(
                            activity,
                            "ringSearchOpen");
            // 3.293: catch IME restore /
            // posted showSoftInput landing
            // after this hide, on home.
            if (activity != null) {
                enforceHomeSearchHidden293(
                        activity, r + "-post-close");
            }
            lastRingCloseRoad292 = r;
            lastSearchVisibleAfterClose292 =
                    visible;
            lastRingSearchOpenAfterClose292 =
                    flag;
            if (ctx != null) {
                StartupGuard.breadcrumb(ctx,
                        SEARCH_MARKER_292
                        + " road=" + r
                        + " visibleAfter="
                        + visible
                        + " flag=" + flag);
            }
        } catch (Throwable ignored) {
        } finally {
            forceHidingSearch292 = false;
            searchState300 = searchTransition300(
                    searchState300, "close-done");
        }
    }

    /** Leaving search for another ring level
     *  (ring stays open): field/keyboard/
     *  flag clear, host window and backdrop
     *  stay with the open ring. */
    public static void forceHideSearchFieldOnly292(
            Object host, String road) {
        try {
            // 3.300: field hidden = search
            // closed even though ring stays;
            // returning to search reopens via
            // open/sync hooks.
            if (searchState300
                    != SEARCH_OPENING300) {
                searchState300 =
                        searchTransition300(
                                searchState300,
                                "close-done");
            }
            Context ctx = contextOf292(host);
            Activity activity =
                    activityOfContext292(ctx);
            if (host instanceof View) {
                // 3.330: search reserve
                // padding gone with field;
                // ring bounds full screen.
                ((View) host).setPadding(
                        0, 0, 0, 0);
            }
            hideMainSearch292(activity);
            hideSearchBoxes292(false);
            if (ctx != null) {
                StartupGuard.breadcrumb(ctx,
                        SEARCH_MARKER_292
                        + " field-only road="
                        + road);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Clear search on every surface open so
     *  no road leaks the bar into Finder/
     *  Settings/Messages/app/home. */
    public static void closeSearchForSurface290(
            android.content.Context ctx) {
        forceHideSearch292(ctx, "surface-open");
    }

    /** Finder/Settings entry dismisses any
     *  leaked overlay/recents ring window +
     *  search box, whatever road left it. */
    public static void dismissOverlaySearch290() {
        if (forceHidingSearch292) return;
        dismissOverlayInternal292();
        hideSearchBoxes292(true);
    }

    /** Direct openSubRing(displayIndex)
     *  roads (dwell/swipe/jump/long-press):
     *  remap main display index to internal
     *  parent code, Location opens Maps.
     *  Submenu parents pass through. */
    public static void openMainSubRing287(
            View view, int index) {
        try {
            int internal = index;
            if (intField(view, "parent", -1)
                    < 0) {
                internal = Modules
                        .displayToInternal(index,
                                Modules
                                        .locationOnCached(),
                                Modules
                                        .cameraOnCached());
                if (internal == -2) {
                    // 3.305: dwell/swipe/
                    // pressure enter opens the
                    // Location submenu, never
                    // Maps (only tapping the
                    // map opens Maps; module
                    // OFF finger tap road is
                    // in ringChoose).
                    LocationMenu305
                            .enterFromMain305(
                                    view, false);
                    return;
                }
                if (internal == -3) {
                    CameraMenu294
                            .openSubmenu(view);
                    return;
                }
                // 3.289: Settings/Messages/
                // Files are surfaces with
                // their own Recent entries,
                // not submenu rings (Settings
                // submenu removed, Tim).
                // Pressure/dwell/swipe enter
                // roads land here too.
                if (internal == 6
                        || internal == 9
                        || internal == 8) {
                    android.content.Context ctx =
                            view.getContext();
                    // 3.290: host close, not
                    // view.close() alone -- search
                    // bar/overlay must close with
                    // the ring (Finder leak).
                    closeRingHost290(view);
                    if (internal == 6) {
                        Surfaces289
                                .openSettings(ctx);
                    } else if (internal == 9) {
                        Surfaces289
                                .openMessages(ctx);
                    } else {
                        Surfaces289
                                .openFinderFiles(ctx);
                    }
                    return;
                }
            }
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "openSubRing", int.class);
            m.setAccessible(true);
            m.invoke(view, internal);
        } catch (Throwable ignored) {
        }
    }

    public static boolean miniTap330(
            View view, MotionEvent e) {
        try {
            if (view == null || e == null
                    || !boolField(view, "open")
                    || intField(view,
                            "parent", -1) >= 0) {
                return false;
            }
            State s = state(view);
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                s.miniDownX330 = e.getX();
                s.miniDownY330 = e.getY();
                s.miniDownAt330 = SystemClock
                        .uptimeMillis();
                return false;
            }
            float density = view.getResources()
                    .getDisplayMetrics().density;
            if (act != MotionEvent.ACTION_UP
                    || s.miniHitItems330 == null
                    || s.miniHitParent330 < 0
                    || SystemClock.uptimeMillis()
                            - s.miniHitAt330 > 2000L
                    || SystemClock.uptimeMillis()
                            - s.miniDownAt330 > 350L
                    || Math.abs(e.getX()
                            - s.miniDownX330)
                            + Math.abs(e.getY()
                                    - s.miniDownY330)
                            > 24f * density) {
                return false;
            }
            float dx = e.getX() - s.miniHitPx330;
            float dy = e.getY() - s.miniHitPy330;
            float dist = (float) Math.hypot(dx, dy);
            float band = Math.max(
                    s.miniHitMiniR330 * 2.2f,
                    26f * density);
            if (dist < s.miniHitPuck330 * 0.52f
                    || Math.abs(dist
                            - s.miniHitRingR330)
                            > band) {
                return false;
            }
            int count = s.miniHitItems330.size();
            if (count <= 0) return false;
            double ang = Math.atan2(dy, dx)
                    + Math.PI / 2.0;
            while (ang < 0) ang += Math.PI * 2.0;
            int idx = (int) Math.round(
                    ang / (Math.PI * 2.0) * count)
                    % count;
            MiniItem mi = s.miniItemCache.get(
                    s.miniHitItems330.get(idx));
            if (mi != null && (mi.divider
                    || isClosePreview283(
                            mi.glyph, mi.label))) {
                return false;
            }
            int parent = s.miniHitParent330;
            openMainSubRing287(view, parent);
            final int sel = idx;
            view.post(() -> {
                setSpinOffset(view, sel);
                view.invalidate();
            });
            StartupGuard.breadcrumb(
                    view.getContext(),
                    "mini-tap-3.330 parent=" + parent
                            + " item=" + sel
                            + " of " + count);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Pure: dock icon count for the
     *  Location module state (3.291). */
    public static int dockDisplayCount291(
            boolean locationOn) {
        return dockDisplayCount294(
                locationOn, false);
    }

    /** Pure: dock icon count for the
     *  Location x Camera module state
     *  (3.294). */
    public static int dockDisplayCount294(
            boolean locationOn,
            boolean cameraOn) {
        return Modules.mainCount294(
                locationOn, cameraOn);
    }

    /** Pure: dock display index -> internal
     *  code (Location -2 = Maps). */
    public static int dockInternal291(
            int display, boolean locationOn) {
        return dockInternal294(display,
                locationOn, false);
    }

    /** Pure: dock display index ->
     *  internal code (Location -2 = Maps,
     *  Camera -3 = camera submenu). */
    public static int dockInternal294(
            int display, boolean locationOn,
            boolean cameraOn) {
        if (display < 0 || display
                >= dockDisplayCount294(
                        locationOn, cameraOn)) {
            return -99;
        }
        return Modules.displayToInternal(
                display, locationOn, cameraOn);
    }

    /** Pure mirror of the strip tap test
     *  in onMenuTouchInternal UP: Manhattan
     *  movement < 14dp and duration
     *  < 350ms is a tap (opens); anything
     *  else is a drag (select/highlight
     *  only, never opens). */
    public static boolean dockTap291(
            float dxPx, float dyPx,
            long dtMs, float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        return Math.abs(dxPx)
                + Math.abs(dyPx) < 14f * d
                && dtMs >= 0 && dtMs < 350L;
    }

    private static void setField291(
            Object o, String name,
            Object value) {
        try {
            Field f = o.getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            if (value instanceof Integer) {
                f.setInt(o,
                        ((Integer) value)
                                .intValue());
            } else {
                f.set(o, value);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 3.291 (Tim screenshot 729: "in the
     * recents slider, the icons should
     * allow me to open that menu"): dock
     * strip tap from ANY ring (recents,
     * submenu, main) opens that main menu
     * exactly as tapping its puck on the
     * main ring does. Root cause: dock tap
     * called openMainSubRing287, which
     * remaps display->internal and
     * intercepts Settings/Files/Messages/
     * Location only when parent<0; from
     * recents (parent=3) the display index
     * was used as the internal code, so
     * Location opened Settings items,
     * Settings opened Wallet, Messages
     * opened Contacts, Dialer opened
     * Chat, and Apps went Back to main.
     * Fix: reset to main-ring state and
     * run chooseGuarded(display), the
     * single main-enter road (surfaces,
     * Maps, dialer, Walkie/Apps/Contacts
     * subrings, leaf menus via host
     * listener). Tap/drag split is the
     * existing strip logic (tap <14dp
     * <350ms opens; drag only moves the
     * candidate highlight, never opens).
     * Search closes with the ring on
     * surface/leaf roads (3.290); leaving
     * the search ring for a subring hides
     * the search field and re-blacks the
     * backdrop under the still-open ring.
     */
    public static void openDockMenu291(
            View view, int display) {
        try {
            boolean locOn = Modules
                    .locationOnCached();
            if (dockInternal294(display,
                    locOn, Modules
                            .cameraOnCached())
                    == -99) {
                return;
            }
            int parentBefore = intField(view,
                    "parent", -1);
            Context ctx = view.getContext();
            setField291(view, "parent",
                    Integer.valueOf(-1));
            setField291(view, "items", null);
            setField291(view, "optionsParent",
                    Integer.valueOf(-1));
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "chooseGuarded",
                            int.class);
            m.setAccessible(true);
            m.invoke(view, display);
            if (!boolField(view, "open")) {
                forceHideSearch292(ctx,
                        "dock-tap");
            } else if (parentBefore == 14) {
                // Leaving search ring for a
                // subring: field hides, ring +
                // black backdrop stay.
                forceHideSearchFieldOnly292(ctx,
                        "dock-leave-search");
                Activity act292 =
                        activityOfContext292(ctx);
                if (act292 != null) {
                    searchBackdrop(act292, true);
                }
            }
            StartupGuard.breadcrumb(ctx,
                    "recents-dock-open-3.291"
                            + " display=" + display
                            + " fromParent="
                            + parentBefore);
        } catch (Throwable ignored) {
        }
    }

    /** 3.302 REVERT to the 3.300
     *  icon-ring map (Tim confirmed:
     *  "Yes, revert to the 3.300
     *  icon-ring map size"). Map fills
     *  exactly inside the Location icon
     *  ring/disc at selected puck face
     *  size (shot 769): centre/radius
     *  single source iconDiscGeometry300
     *  (drawPucks geometry), pressure
     *  scale enlarges the disc as 3.300
     *  did, blue dot exact centre,
     *  attribution inside lower disc,
     *  black disc/pin glyph covered when
     *  selected, deselect pin puck
     *  returns. The 3.301 second-green-
     *  ring expansion (zoom/proximity
     *  ellipse beforeDraw, fully-by-z14
     *  sizing) is removed entirely; tilt
     *  changes tile zoom only, disc size
     *  is invariant to zoom level. */
    private static float[]
            locationIconDisc302(
                    View view, State s) {
        // {iconCx, iconCy, iconR, alpha}
        // in ring coords, or null.
        if (!boolField(view, "open")
                || intField(view, "parent", -1)
                        >= 0
                || !Modules
                        .locationOnCached()) {
            return null;
        }
        int count = Modules.mainCount294();
        if (count < 2) return null;
        double a = (LocationPin287
                .DISPLAY_INDEX
                - spinOffset(view)) * 2.0
                * Math.PI / count;
        float expand = LocationPin287
                .expandFactor295(a, count);
        // 3.330: no early return -- the
        // unselected Location puck starts
        // as a wireframe globe and morphs
        // into the map as expand -> 1.
        float cx = floatField(view, "cx",
                view.getWidth() / 2f);
        float cy = floatField(view, "cy",
                view.getHeight() / 2f);
        float rx = callFloat(view,
                "platformRx", 0f);
        float ry = callFloat(view,
                "platformRy", 0f);
        float puck = callFloat(view,
                "puckSize", 0f);
        if (rx <= 10f || ry <= 10f
                || puck <= 0f) {
            return null;
        }
        boolean selected =
                selectedInterferenceIndex(
                        count,
                        spinOffset(view))
                        == LocationPin287
                                .DISPLAY_INDEX;
        float pulse = 0.5f;
        try {
            Object r = cachedMethod(
                    view.getClass(),
                    "pulsePhase").invoke(view);
            if (r instanceof Number) {
                pulse = ((Number) r)
                        .floatValue();
            }
        } catch (Throwable ignored) {
        }
        float[] g = LocationPin287
                .iconDiscGeometry300(cx, cy,
                        rx, ry, puck, a,
                        pulse, selected);
        int alpha = outerRingAlpha(a);
        return new float[] {g[0], g[1],
                g[2], alpha, expand};
    }

    /** afterDraw call 1 road: map inside
     *  the Location icon disc exactly
     *  (3.300), over the black disc/pin
     *  glyph. No ellipse road. */
    /** Marker: location-globe-zoom-3.330 */
    public static String
            locationGlobeZoom330Marker() {
        return "location-globe-zoom-3.330";
    }

    /** Pure 3.330: globe->map morph from
     *  angular expand (0 neighbour/back,
     *  1 selected): {mapRadiusFrac,
     *  mapAlphaFrac, globeAlphaFrac,
     *  globeScale}. Map grows out of the
     *  globe centre to fill the disc;
     *  wireframe expands and thins to
     *  the selected-disc pattern. */
    public static float[]
            locationGlobeMorph330(
                    float expand) {
        float t = Float.isFinite(expand)
                ? Math.max(0f,
                        Math.min(1f, expand))
                : 0f;
        float e = ease(t);
        // 3.331 (Tim: "the location icon
        // should have the map behind it"):
        // map fills the disc behind the
        // perfect wireframe at rest too,
        // growing/clearing to full as
        // selection approaches; globe stays
        // on top, expanding/thinning.
        // 3.372 (Tim: map should be
        // bigger): map fills the whole
        // disc at rest, full alpha.
        return new float[] {
                1f,
                0.92f + 0.08f * e,
                1f - 0.35f * e,
                1f + 0.10f * e};
    }

    private static void drawLocationIconMap300(
            View view, Canvas canvas, State s) {
        try {
            float[] d = locationIconDisc302(
                    view, s);
            if (d == null) return;
            float cx = d[0];
            float cy = d[1];
            float r = d[2];
            int depthAlpha = Math.round(d[3]);
            float expand = d.length > 4
                    ? d[4] : 1f;
            float[] morph =
                    locationGlobeMorph330(
                            expand);
            // 3.374 (Tim shot): puck transform
            // is non-uniform (tilt scaleY), so
            // the map disc rendered as a tall
            // oval overlapping neighbours with
            // no visible rim. Counter-scale
            // around the disc centre so the
            // map + rim + wireframe are
            // circular on screen, inside puck.
            int saveCirc374 = canvas.save();
            try {
                android.graphics.Matrix m374 =
                        new android.graphics
                                .Matrix();
                canvas.getMatrix(m374);
                float[] mv374 = new float[9];
                m374.getValues(mv374);
                float sx374 = Math.abs(mv374[
                        android.graphics.Matrix
                                .MSCALE_X]);
                float sy374 = Math.abs(mv374[
                        android.graphics.Matrix
                                .MSCALE_Y]);
                if (sx374 > 0.01f
                        && sy374 > 0.01f
                        && Math.abs(sx374 - sy374)
                                > 0.01f) {
                    canvas.scale(1f,
                            sx374 / sy374, cx, cy);
                }
            } catch (Throwable ignored) {
            }
            try {
            Paint paint = s.holoPaint;
            float density = view
                    .getResources()
                    .getDisplayMetrics()
                    .density;
            // Dark globe disc replaces the
            // pack artwork on this puck:
            // Location starts as a globe.
            paint.setStyle(Paint.Style.FILL);
            paint.setColorFilter(null);
            paint.setColor(0xFF06121C);
            paint.setAlpha(depthAlpha);
            canvas.drawCircle(cx, cy, r,
                    paint);
            // Map zooms in inside the same
            // disc as selection approaches.
            if (morph[1] > 0.01f) {
                LocationPin287.drawIconCircle(
                        view, canvas, cx, cy,
                        r * morph[0],
                        Math.round(depthAlpha
                                * morph[1]),
                        paint);
            }
            // Wireframe globe over the disc,
            // expanding/fading into the map
            // pattern as the map arrives.
            // 3.331: Themes option OFF leaves
            // the map behind clean, no globe.
            if (!IconPacks.wireframeGlobeEnabled(
                    view.getContext())) {
                // Rim always, wireframe optional.
                paint.setStyle(
                        Paint.Style.STROKE);
                paint.setColorFilter(null);
                paint.setStrokeWidth(Math.max(
                        2f * density, r * 0.03f));
                paint.setColor(spectrumColor(
                        LocationPin287
                                .DISPLAY_INDEX,
                        Modules.mainCount294()));
                paint.setAlpha(depthAlpha);
                canvas.drawCircle(cx, cy,
                        Math.max(1f, r
                                - paint
                                        .getStrokeWidth()
                                        / 2f),
                        paint);
                paint.setAlpha(255);
                return;
            }
            int save = canvas.save();
            try {
                android.graphics.Path clip =
                        new android.graphics
                                .Path();
                clip.addCircle(cx, cy, r,
                        android.graphics.Path
                                .Direction.CW);
                canvas.clipPath(clip);
                paint.setStyle(
                        Paint.Style.STROKE);
                paint.setStrokeCap(
                        Paint.Cap.ROUND);
                paint.setStrokeWidth(Math.max(
                        1.6f * density, r * 0.016f));
                paint.setColor(spectrumColor(
                        LocationPin287
                                .DISPLAY_INDEX,
                        Modules
                                .mainCount294()));
                paint.setAlpha(Math.round(
                        depthAlpha * Math.max(
                                0.85f, morph[2])));
                float gr = r * morph[3];
                // 3.337 (Tim): only the
                // selected icon wiggles --
                // Location globe layer offsets
                // inside its disc when
                // selected; map/rim stable.
                boolean locSelected337 =
                        selectedInterferenceIndex(
                                Modules
                                        .mainCount294(),
                                spinOffset(view))
                                == LocationPin287
                                        .DISPLAY_INDEX;
                float gx337 = cx
                        + (locSelected337
                                ? wiggleGlobeOffset335(
                                        view, r)
                                : 0f);
                float[] fracs = {0.30f,
                        0.60f, 0.86f};
                for (float f : fracs) {
                    canvas.drawOval(
                            new android.graphics
                                    .RectF(
                                    gx337 - gr * f,
                                    cy - gr,
                                    gx337 + gr * f,
                                    cy + gr),
                            paint);
                    canvas.drawOval(
                            new android.graphics
                                    .RectF(
                                    gx337 - gr,
                                    cy - gr * f,
                                    gx337 + gr,
                                    cy + gr * f),
                            paint);
                }
                canvas.drawLine(gx337, cy - gr,
                        gx337, cy + gr, paint);
                canvas.drawLine(gx337 - gr, cy,
                        gx337 + gr, cy, paint);
                // 3.374 outer rim: full-alpha
                // spectrum ring at disc edge.
                paint.setStrokeWidth(Math.max(
                        2f * density, r * 0.03f));
                paint.setAlpha(depthAlpha);
                canvas.drawCircle(cx, cy,
                        Math.max(1f, r
                                - paint
                                        .getStrokeWidth()
                                        / 2f),
                        paint);
            } finally {
                canvas.restoreToCount(save);
            }
            paint.setAlpha(255);
            } finally {
                canvas.restoreToCount(
                        saveCirc374);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---- 3.287 label pill + icon pin (Tim:
    // "I want the label to be like the one in
    // the apps ring for all menu levels" +
    // "use the icon in place of the letter
    // unless in contacts" + contact photo in
    // pin when the contact has an image).
    // All-apps letter callout style (smali
    // drawLetterCallout, now superseded by
    // this shared road): compact dark pill
    // sized to text just above the slider,
    // accent outline, pin circle above the
    // pill at the slider thumb position.
    // Pin content: selected item icon (app
    // drawable / PageGlyphs glyph); Contacts
    // (parent 10) photo if the contact has
    // one, else initial letter; walkie
    // channel number when no icon/glyph;
    // initial letter only as no-icon fallback.
    public static final int PIN_ICON_287 = 0;
    public static final int PIN_GLYPH_287 = 1;
    public static final int PIN_PHOTO_287 = 2;
    public static final int PIN_LETTER_287 = 3;
    public static final int PIN_NUMBER_287 = 4;

    /** Pure: Connections ring item glyphs
     *  (3.287 distinct icons, was all glyph
     *  7 wifi -> duplicate letters): Wi-Fi
     *  7, Bluetooth 32 radio, Cellular 5
     *  pulse, Airplane 43 weather/sky, NFC
     *  33 nodes, Location 24 map pin, VPN
     *  & filter 10 shield. */
    public static int connectionGlyph287(
            int index) {
        int[] glyphs = {7, 32, 5, 43, 33, 24,
                10};
        return index >= 0
                && index < glyphs.length
                ? glyphs[index] : 7;
    }

    /** Marker: label-pill-icon-pin-3.287 */
    public static String labelPillMarker287() {
        return "label-pill-icon-pin-3.287";
    }

    /** Marker: pin-pill-persistent-3.288 */
    public static String pinPillMarker288() {
        return "pin-pill-persistent-3.288";
    }

    public static final int PIN_PILL_288 = 0;
    public static final int
            PIN_PILL_WALKIE_DRAG_288 = 1;

    /** Pure: pin+pill visibility (3.288,
     *  Tim: "The pin only displays when
     *  touching"). Touch/drag/hover/recent-
     *  touch is NOT an input: the pin+pill
     *  are the selected-item label and stay
     *  up hands-off on every ring level
     *  (main, submenu, Settings, Apps/
     *  Open-apps, All apps, Contacts,
     *  Messages folders, Walkie, Search
     *  results). Hidden only ring-closed/
     *  home, inside a message thread,
     *  dialer centre-number state, or
     *  while the keyboard is up covering
     *  the slider strip (search typing);
     *  keyboard down, search selection
     *  shows pin+pill again. */
    public static boolean pinPillVisible288(
            boolean ringOpen, boolean inThread,
            boolean dialer, boolean keyboardUp) {
        return ringOpen && !inThread
                && !dialer && !keyboardUp;
    }

    /** Pure: drag never reveals or hides
     *  the label. Walkie finger-drag: the
     *  big channel callout above the finger
     *  IS the pin enlarged, pill stays
     *  persistent above the tuner, small
     *  pin suppressed so there are never
     *  two circles. Every other level and
     *  state: pin+pill together. */
    public static int pinPillMode288(
            boolean walkie, boolean fingerDrag) {
        return walkie && fingerDrag
                ? PIN_PILL_WALKIE_DRAG_288
                : PIN_PILL_288;
    }

    /** Pure: hands-off label refresh due?
     *  While the ring is open the label
     *  road schedules its own frame at
     *  most every 100ms, so a settled ring
     *  (pulse off: power saver / animator
     *  scale 0 / stillness freeze) still
     *  redraws pin+pill and follows tilt
     *  selection with no touch. */
    public static boolean labelFrameDue288(
            long lastMs, long nowMs) {
        return lastMs <= 0L
                || nowMs - lastMs >= 100L;
    }

    /** 3.289 FINAL pin behavior (Tim
     *  correction, supersedes 3.288 pin-
     *  persistent): the label PILL is
     *  persistent hands-off; the PIN
     *  circle displays ONLY while the
     *  finger is touching the slide area
     *  (slider track/thumb, alphabet
     *  strip, walkie tuner slide area).
     *  Touch elsewhere, tilt and volume
     *  rotation update the pill with the
     *  pin hidden. Release/cancel hides
     *  it (fingerDown false). */
    public static boolean pinVisible289(
            boolean fingerDown,
            boolean touchInSlideArea,
            boolean indexDragging) {
        return fingerDown
                && (touchInSlideArea
                        || indexDragging);
    }

    /** Marker: label-touch-only-3.312 */
    public static String labelMarker312() {
        return "label-touch-only-3.312";
    }

    /** 3.312 (Tim: "I want the labels in
     *  location and camera submenus to
     *  only display when touching the
     *  slider"): Location submenu parent
     *  16 (large map + Share/Search
     *  nearby/Map mode + nested levels,
     *  all parent 16) and Camera submenu
     *  parent 15 (Front/Back/Photo/Video/
     *  Settings hierarchy + nested lens/
     *  mode/settings levels, all parent
     *  15) are touch-only label levels.
     *  Main ring (parent < 0, including
     *  Location/Camera selected items)
     *  and every other menu keep the
     *  3.289 model: pin touching, pill
     *  detaches to centre on release. */
    public static boolean labelTouchOnly312(
            int parent) {
        return parent == CameraMenu294.PARENT
                || parent
                        == LocationMenu305.PARENT;
    }

    /** Pure: label pin+pill/address/state
     *  visibility 3.312. Touch-only
     *  levels show the label ONLY while
     *  the finger is touching the slider/
     *  slide area; release hides both
     *  immediately, no detached centre
     *  pill; touch elsewhere (disc/map/
     *  viewfinder/arcs/quick icons/dock)
     *  never shows it because
     *  touchingSlide is the slide-area
     *  test only. Other levels always
     *  visible here (pinPillVisible288
     *  still gates ring-closed/thread/
     *  dialer/keyboard). Module Label
     *  pin ON or OFF does not change
     *  this gate: ON pin+pill touching,
     *  OFF plain label touching only. */
    public static boolean labelVisible312(
            int parent,
            boolean touchingSlide) {
        return !labelTouchOnly312(parent)
                || touchingSlide;
    }

    /** 3.289 FINAL label model (Tim: "the
     *  pin has the pill attached to it, can
     *  you make the pill detach and goto
     *  the center above the slider when I'm
     *  not touching"): touching the slide
     *  area = pin visible, pill attached
     *  under the pin at the thumb; not
     *  touching = pin hidden, pill detached
     *  at the CENTER above the slider.
     *  Pure target centre x. */
    public static float pillTargetCx289(
            boolean touchingSlide,
            float thumbCx, float viewW,
            float pillW, float density) {
        if (touchingSlide) {
            return labelPillCenterX287(thumbCx,
                    pillW, viewW, density);
        }
        return labelPillCenterX287(viewW / 2f,
                pillW, viewW, density);
    }

    /** Pure: one animation step of the
     *  pill centre toward its target.
     *  Speed capped at 1.8 view-widths/sec
     *  so centre<->thumb (~0.4W) takes
     *  ~220ms, interruptible any frame;
     *  while dragging the thumb normally
     *  moves slower than the cap, so the
     *  attached pill follows with no lag
     *  once caught up. NaN current snaps. */
    public static float pillStep289(
            float current, float target,
            long dtMs, float viewW) {
        if (!Float.isFinite(current)) {
            return target;
        }
        if (dtMs <= 0L || viewW <= 0f) {
            return current;
        }
        float maxStep = viewW * 1.8f
                * Math.min(dtMs, 100L)
                / 1000f;
        float delta = target - current;
        if (Math.abs(delta) <= maxStep) {
            return target;
        }
        return current
                + Math.signum(delta) * maxStep;
    }

    /** 3.289 pin contrast (Tim screenshot
     *  726: blank green disc). Root cause:
     *  pin disc was filled with
     *  spectrumColor(front,count) and the
     *  glyph road (IconPacks.drawGlyph
     *  8-arg) recolours the glyph to that
     *  same spectrum colour, so glyph ==
     *  disc. Fix: dark disc, accent
     *  outline, glyph drawn raw in accent,
     *  letter/number white. Theme tint
     *  never floods the disc. */
    public static int pinDiscColor289() {
        return 0xEB000000;
    }

    public static boolean pinContrast289(
            int disc, int glyph) {
        return luminance289(glyph)
                - luminance289(disc) > 0.25f;
    }

    static float luminance289(int color) {
        float r = ((color >> 16) & 0xFF)
                / 255f;
        float g = ((color >> 8) & 0xFF)
                / 255f;
        float b = (color & 0xFF) / 255f;
        return 0.2126f * r + 0.7152f * g
                + 0.0722f * b;
    }

    /** Pill bottom Y: clear above the
     *  slider dock icons+labels (726 shot:
     *  pill sat on the dock). 54dp above
     *  the slide-area top. */
    public static float pillBottom289(
            float slideTop, float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        return slideTop - 54f * d;
    }

    /** Raw glyph in the paint colour as
     *  set (PageGlyphs.drawRaw), bypassing
     *  IconPacks spectrum recolour. */
    static boolean drawPinGlyph289(
            Canvas canvas, int glyph, float x,
            float y, float size, Paint paint) {
        try {
            Class<?> c = Class.forName(
                    "app.control.launcher"
                            + ".PageGlyphs");
            Method m = c.getDeclaredMethod(
                    "drawRaw", Canvas.class,
                    int.class, float.class,
                    float.class, float.class,
                    Paint.class);
            m.setAccessible(true);
            m.invoke(null, canvas, glyph, x, y,
                    size, paint);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 3.289 pin tilt (Tim: "I also want
     *  the pin to tilt similarly to the
     *  tilt of the ring"): pin disc +
     *  content get the exact ring-plane
     *  transform -- Camera rotateY(
     *  tiltRollDeg) z=-8, same smoothed
     *  State value, sign and magnitude --
     *  about the pin centre. Up/down
     *  pitch rotates the wheel/selection
     *  by design (3.205) and does not
     *  pitch the ring plane, so the pin
     *  does not pitch either; its content
     *  changes with selection. Pill text
     *  stays horizontal/readable. */
    // ---- 3.297 camera slider-only ----
    // Tim correction: "Camera menu should
    // only rotate with the slider, remove
    // tilt". In camera menu (parent 15):
    // mode selection changes ONLY via
    // slider drag (puck tap select road
    // unchanged); tilt pitch/roll and
    // volume keys never rotate/change
    // mode; extreme-left tilt open also
    // blocked; viewfinder upright (no
    // tilt transform). Pressure pull
    // capture / pressure back preserved.
    // Location/main ring tilt unchanged.
    public static final int ROT_SLIDER_297 = 0;
    public static final int ROT_TILT_297 = 1;
    public static final int ROT_VOLUME_297 = 2;
    public static final int ROT_PUCK_TAP_297 = 3;

    private static volatile boolean
            cameraMenuActive297;

    /** Pure: rotation source allowed for
     *  a ring parent. Camera parent:
     *  slider + puck tap + volume-down
     *  (3.298 Tim); tilt still blocked.
     *  Elsewhere: all. */
    public static boolean
            cameraRotationAllowed297(
                    int parent, int source) {
        if (parent != CameraMenu294.PARENT
                && parent != LocationMenu305
                        .PARENT) {
            return true;
        }
        // Camera + Location submenu:
        // slider + puck tap + volume only,
        // tilt never rotates options.
        return source == ROT_SLIDER_297
                || source == ROT_PUCK_TAP_297
                || source == ROT_VOLUME_297;
    }

    /** Smali hook (CircleMenuView
     *  handleVolumeKey): true while camera
     *  menu is the open ring. 3.298 the
     *  hook road calls cameraVolume298
     *  instead (down rotates, up shutter);
     *  kept for descriptor stability. */
    public static boolean
            cameraMenuActive297() {
        return cameraMenuActive297;
    }

    // ---- 3.298 camera volume controls ----
    // Tim: "Volume down should rotate the
    // ring, volume up takes a photo or
    // starts recording." Camera menu only:
    // DOWN press/hold-repeat steps to the
    // next option (wrap, throttled), UP
    // first press is the shutter (repeat
    // ignored, debounced), both consumed
    // (no media volume/UI). Slider drag
    // still rotates; tilt still never
    // rotates the camera menu.
    private static long camVolLastStepMs;
    private static long camVolLastShutterMs;

    /** Smali hook from CircleMenuView
     *  handleVolumeKey when camera menu
     *  active. True = consumed. */
    public static boolean cameraVolume298(
            View view, int keyCode,
            int action, int repeat) {
        try {
            if (view == null
                    || !cameraMenuActive297) {
                return false;
            }
            long now = android.os.SystemClock
                    .uptimeMillis();
            int act = CameraModule313
                    .volumeAction313(keyCode,
                            action, repeat,
                            camVolLastStepMs,
                            camVolLastShutterMs,
                            now);
            if (act == CameraModule313.VOL_PASS) {
                return false;
            }
            if (act == CameraModule313.VOL_STEP) {
                camVolLastStepMs = now;
                CameraMenu294.stepNext298(
                        view);
            } else if (act
                    == CameraModule313.VOL_SHUTTER) {
                camVolLastShutterMs = now;
                CameraMenu294.shutter298(
                        view);
            }
            return true;
        } catch (Throwable ignored) {
            return true;
        }
    }

    /** Refresh camera-active flag from ring
     *  state; called every beforeDraw. */
    static void noteCameraMenu297(View view) {
        try {
            cameraMenuActive297 = view != null
                    && boolField(view, "open")
                    && intField(view, "parent",
                            -1)
                            == CameraMenu294
                                    .PARENT;
        } catch (Throwable ignored) {
            cameraMenuActive297 = false;
        }
    }

    public static float pinTiltDeg289(
            float ringRollDeg) {
        return Float.isFinite(ringRollDeg)
                ? ringRollDeg : 0f;
    }

    /** Pure: label size setting scale,
     *  70-150%, default 100 = current. */
    public static float labelSizeScale289(
            int pct) {
        return Math.max(70,
                Math.min(150, pct)) / 100f;
    }

    public static float labelSizeScale289(
            android.content.Context ctx) {
        try {
            android.content.Context app = ctx
                    .getApplicationContext();
            if (app == null) app = ctx;
            return labelSizeScale289(app
                    .getSharedPreferences(
                            "control_prefs",
                            android.content.Context
                                    .MODE_PRIVATE)
                    .getInt("label_size_pct",
                            100));
        } catch (Throwable ignored) {
            return 1f;
        }
    }

    /** 3.294 camera submenu back-zoom
     *  pivot = Camera puck (front), so
     *  pressure-back shrinks into it like
     *  other submenus. */
    public static void setParentPivot294(
            View view, int parent) {
        try {
            State s = state(view);
            float[] pivot = frontPivot(view);
            if (parent >= 0 && parent < 32) {
                s.parentPivot[parent * 2] =
                        pivot[0];
                s.parentPivot[parent * 2 + 1] =
                        pivot[1];
                s.parentPivotSet[parent] = true;
            }
        } catch (Throwable ignored) {
        }
    }

    /** 3.330: progress of the live ring
     *  zoom transition in dir, -1 when no
     *  matching transition is running.
     *  Location disc morph shares this
     *  clock/ease with the ring itself. */
    public static float transitionProgress330(
            View view, int dir) {
        try {
            State s = STATES.get(view);
            if (s == null || !s.animating
                    || s.dir != dir) {
                return -1f;
            }
            if (s.startMs == 0L
                    || s.durationMs <= 0L) {
                return 0f;
            }
            float t = (SystemClock
                    .uptimeMillis()
                    - s.startMs)
                    / (float) s.durationMs;
            return Math.max(0f,
                    Math.min(1f, t));
        } catch (Throwable ignored) {
            return -1f;
        }
    }

    public static long transitionDuration330(
            Context ctx) {
        return durationFor(ctx);
    }

    /** 3.330: selected main Location puck
     *  geometry in screen/ring-view coords
     *  {cx, cy, r}, captured before parent
     *  changes so the large map disc can
     *  grow out of this exact puck. */
    public static float[]
            locationPuckGeometry330(
                    View view) {
        try {
            State s = state(view);
            float[] d = locationIconDisc302(
                    view, s);
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f);
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f);
            float scale = s.centerScale > 0f
                    ? s.centerScale : 1f;
            if (d != null) {
                return new float[] {
                        cx + (d[0] - cx) * scale
                                + s.centerDx
                                + s.centerShiftX,
                        cy + (d[1] - cy) * scale
                                + s.centerDy
                                + s.centerShiftY,
                        Math.max(1f, d[2] * scale)};
            }
            float[] pivot = frontPivot(view);
            float puck = callFloat(view,
                    "puckSize", 0f);
            return new float[] {pivot[0],
                    pivot[1],
                    Math.max(1f,
                            puck * 0.52f)};
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 3.330: return target for reverse
     *  Location zoom: stored enter pivot
     *  (selected Location puck centre)
     *  plus selected face radius. */
    public static float[]
            locationReturnGeometry330(
                    View view) {
        try {
            State s = state(view);
            float[] pivot = s.parentPivotSet[
                    LocationMenu305.PARENT]
                    ? new float[] {
                            s.parentPivot[
                                    LocationMenu305
                                            .PARENT
                                            * 2],
                            s.parentPivot[
                                    LocationMenu305
                                            .PARENT
                                            * 2 + 1]}
                    : frontPivot(view);
            float puck = callFloat(view,
                    "puckSize", 0f);
            float scale = s.displayScale > 0f
                    ? s.displayScale : 1f;
            return new float[] {pivot[0],
                    pivot[1],
                    Math.max(1f, puck * 0.52f
                            * scale)};
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 3.294: Location selected in main
     *  ring + Location item on + tilt-zoom
     *  module on. Roll then zooms the map
     *  inside the fixed Location circle;
     *  pitch/volume still rotate selection
     *  away normally. */
    static boolean locationZoomActive294(
            View view) {
        try {
            if (view == null
                    || !boolField(view, "open")
                    || !Modules
                            .locationOnCached()
                    || !Modules
                            .tiltZoomOnCached()) {
                return false;
            }
            int parent = intField(view,
                    "parent", -1);
            // 3.305: tilt zooms the large
            // submenu map too (left in,
            // right out, options never
            // rotate by tilt).
            if (parent == LocationMenu305
                    .PARENT) {
                return true;
            }
            return parent < 0
                    && selectedInterferenceIndex(
                            Modules.mainCount294(),
                            spinOffset(view))
                            == LocationPin287
                                    .DISPLAY_INDEX;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Slide-area touch test for the pin:
     *  finger down with last touch inside
     *  slideAreaRect (bottom slider strip),
     *  or alphabet index dragging. */
    static boolean slideTouch289(View view) {
        try {
            if (!boolField(view, "fingerDown")) {
                return false;
            }
            // 3.302: pin only while finger
            // down inside the slide area
            // this frame (pinInSlide302 from
            // live event coords) with a
            // fresh stamp; stale lastX/lastY
            // alone never shows it (shot
            // 773 hands-off duplicate).
            long age302 = SystemClock
                    .uptimeMillis()
                    - touchLastMs300;
            if (!touchActive300
                    || !pinGate302(true,
                            pinInSlide302,
                            age302,
                            boolField(view,
                                    "indexDragging"))) {
                return false;
            }
            if (boolField(view,
                    "indexDragging")) {
                return true;
            }
            float x = floatField(view, "lastX",
                    floatField(view, "downX",
                            -1f));
            float y = floatField(view, "lastY",
                    floatField(view, "downY",
                            -1f));
            try {
                Method sm = view.getClass()
                        .getDeclaredMethod(
                                "slideAreaRect");
                sm.setAccessible(true);
                Object r = sm.invoke(view);
                if (r instanceof RectF) {
                    return ((RectF) r)
                            .contains(x, y);
                }
            } catch (Throwable ignored) {
            }
            float strip = callFloat(view,
                    "bottomSpinStripHeight", 0f);
            return strip > 0f
                    && y >= view.getHeight()
                            - strip;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Pure: pin content kind. Contacts
     *  (parent 10) photo-or-letter always,
     *  never the generic icon/glyph road. */
    public static int pinContentKind287(
            int parent, boolean hasPhoto,
            boolean hasIcon, boolean hasGlyph,
            boolean hasNumber) {
        if (parent == 10) {
            return hasPhoto ? PIN_PHOTO_287
                    : PIN_LETTER_287;
        }
        if (hasIcon) return PIN_ICON_287;
        if (hasGlyph) return PIN_GLYPH_287;
        if (hasNumber) return PIN_NUMBER_287;
        return PIN_LETTER_287;
    }

    /** Pure: pill width sized to text,
     *  capped at 80% of the view width
     *  (never a full-width bar). */
    public static float labelPillWidth287(
            float textW, float density,
            float viewW) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float w = (Float.isFinite(textW)
                && textW > 0f ? textW : 0f)
                + 32f * d;
        float cap = viewW > 0f
                ? viewW * 0.80f : w;
        return Math.max(48f * d,
                Math.min(w, cap));
    }
    /** Pure: two-line pill width cap 92%
     *  of screen (3.296 address label);
     *  one-line road keeps 80% cap. */
    public static float labelPillWidth296(
            float textW, float density,
            float viewW) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float w = (Float.isFinite(textW)
                && textW > 0f ? textW : 0f)
                + 32f * d;
        float cap = viewW > 0f
                ? viewW * 0.92f : w;
        return Math.max(48f * d,
                Math.min(w, cap));
    }

    /** Pure: pill height, two-line address
     *  pill taller, bottom anchored above
     *  slider so dock/slider never covered;
     *  pin sits above pill.top as before. */
    public static float pillHeight296(
            boolean twoLine, float density,
            float labelScale) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float sc = Float.isFinite(labelScale)
                && labelScale > 0f
                ? labelScale : 1f;
        return (twoLine ? 54f : 34f) * d * sc;
    }


    /** Pure: pill centre following the
     *  slider thumb, clamped fully
     *  on-screen at thumb extremes. */
    public static float labelPillCenterX287(
            float thumbX, float pillW,
            float viewW, float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float half = pillW / 2f;
        float lo = half + 8f * d;
        float hi = viewW - half - 8f * d;
        if (hi < lo) return viewW / 2f;
        return Math.max(lo,
                Math.min(hi, thumbX));
    }

    /** Pure: slider thumb x from the
     *  fractional spin offset (same mapping
     *  as slider touch / tuner needle). */
    public static float labelThumbX287(
            float slideLeft, float slideW,
            float offset, int count) {
        return slideLeft
                + tunerNeedleFraction(offset, count)
                * slideW;
    }

    /** Pure: pin initial letter fallback. */
    public static String pinInitial287(
            String label) {
        if (label != null) {
            for (int i = 0;
                    i < label.length(); i++) {
                char c = label.charAt(i);
                if (Character.isLetterOrDigit(c)) {
                    return String.valueOf(
                            Character.toUpperCase(c));
                }
            }
        }
        return "?";
    }

    /** Pure: ring/search top strip solid
     *  black (3.287 teal strip above ring). */
    public static boolean topStripBlack287(
            boolean ringOpen, boolean searchOpen) {
        return ringOpen || searchOpen;
    }

    private static final java.util.Set<String>
            pinPhotoWarmed287 =
            java.util.Collections
                    .synchronizedSet(
                            new java.util.HashSet<>());

    /** Contact photo for the pin: cache-only
     *  SystemContacts.photoDrawable (no IO
     *  in draw, no new permission); a miss
     *  warms once off-thread via the
     *  existing warmPhoto loader and
     *  invalidates, letter shows meanwhile. */
    private static android.graphics.drawable
            .Drawable pinContactPhoto287(
            View view, String photoUri) {
        if (photoUri == null
                || photoUri.isEmpty()) {
            return null;
        }
        try {
            Class<?> sc = Class.forName(
                    "app.control.launcher"
                            + ".SystemContacts");
            Object d = sc.getMethod(
                    "photoDrawable",
                    Context.class, String.class)
                    .invoke(null,
                            view.getContext(),
                            photoUri);
            if (d instanceof android.graphics
                    .drawable.Drawable) {
                return (android.graphics
                        .drawable.Drawable) d;
            }
            if (pinPhotoWarmed287.add(photoUri)) {
                final Context ctx =
                        view.getContext()
                                .getApplicationContext();
                final String uri = photoUri;
                final View v = view;
                Thread t = new Thread(() -> {
                    try {
                        Class.forName(
                                "app.control"
                                        + ".launcher"
                                        + ".SystemContacts")
                                .getMethod(
                                        "warmPhoto",
                                        Context.class,
                                        String.class)
                                .invoke(null, ctx,
                                        uri);
                    } catch (Throwable ignored) {
                    }
                    try {
                        v.postInvalidate();
                    } catch (Throwable ignored) {
                    }
                }, "pin-photo-287");
                t.setDaemon(true);
                t.start();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** Selected item label pill + icon pin
     *  above the slider (3.287, Tim: All-apps
     *  label style for all menu levels).
     *  Shared road: main, submenu, Settings
     *  category/option, Apps/Open-apps, All
     *  apps, Contacts, Dialer, Search,
     *  Walkie (tuner/LCD unchanged, callout
     *  suppresses this while dragging).
     *  Messages folder level has its own
     *  RingView road in MessageRingActivity
     *  using the same pure geometry; inside
     *  a message no pill is drawn.
     *  3.288 (Tim: pin only when touching):
     *  persistent hands-off -- visibility
     *  is pinPillVisible288 (open, not
     *  dialer, keyboard down); touch is
     *  never a gate. drawPin=false only
     *  for walkie finger-drag, where the
     *  enlarged channel callout replaces
     *  the small pin and the pill stays. */
    private static void drawSelectedLabelAboveSlider(
            View view, Canvas canvas, State s,
            boolean drawPin) {
        try {
            if (!pinPillVisible288(
                    boolField(view, "open"),
                    false,
                    intField(view, "parent", -1)
                            == 11,
                    keyboardUp(view))) {
                return;
            }
            // 3.312: Location/Camera submenu
            // labels only while touching the
            // slider; release/touch-elsewhere
            // hides pin+pill immediately.
            if (!labelVisible312(
                    intField(view, "parent", -1),
                    slideTouch289(view))) {
                return;
            }
            String label = null;
            try {
                Method fm = view.getClass()
                        .getDeclaredMethod(
                                "frontLabel");
                fm.setAccessible(true);
                Object r = fm.invoke(view);
                if (r instanceof String) {
                    label = (String) r;
                }
            } catch (Throwable ignored) {
            }
            if (label == null || label.isEmpty()) {
                return;
            }
            int parent = intField(view, "parent",
                    -1);
            int count = 0;
            int front = -1;
            try {
                Method cm = view.getClass()
                        .getDeclaredMethod(
                                "itemCount");
                cm.setAccessible(true);
                Object r = cm.invoke(view);
                if (r instanceof Number) {
                    count = ((Number) r).intValue();
                }
                Method fm = view.getClass()
                        .getDeclaredMethod(
                                "frontIndex");
                fm.setAccessible(true);
                Object fr = fm.invoke(view);
                if (fr instanceof Number) {
                    front = ((Number) fr)
                            .intValue();
                }
            } catch (Throwable ignored) {
            }
            if (count <= 0) count = parent < 0
                    ? Modules.mainCount294() : 12;
            if (front < 0 || front >= count) {
                front = selectedInterferenceIndex(
                        count, spinOffset(view));
            }
            // 3.294: Location pill shows live
            // tilt zoom; leaving Location ends
            // the live preview (zoom returns
            // to saved setting at neutral).
            // 3.296: address primary line,
            // zoom/satellite secondary line
            // (module Location address label,
            // default ON; off/no address =
            // prior one-line label). Both
            // hands-off centred pill and
            // slide-touch pin-attached pill
            // use this same label road.
            String labelSecondary296 = null;
            if (parent < 0
                    && Modules.locationOnCached()
                    && front == LocationPin287
                            .DISPLAY_INDEX) {
                LocationPin287
                        .maybeRefreshAddress296(
                                view);
                String secondary296 =
                        LocationPin287
                                .pillLabel294(view
                                        .getContext());
                String[] lines296 =
                        LocationPin287
                                .pillLines296(
                                        LocationPin287
                                                .addressLabel296(
                                                        view.getContext()),
                                        secondary296,
                                        Modules.isEnabled(
                                                view.getContext(),
                                                Modules.LOCATION_ADDRESS));
                label = lines296[0];
                if (lines296.length > 1) {
                    labelSecondary296 =
                            lines296[1];
                }
            } else if (parent < 0) {
                LocationPin287
                        .clearLiveZoom294();
            }
            // 3.305 Location submenu pill:
            // selected option + state
            // (address pill under the large
            // disc is drawShell305's road).
            if (parent == LocationMenu305
                    .PARENT) {
                label = LocationMenu305
                        .pill305(view
                                .getContext(),
                                front);
                LocationPin287
                        .maybeRefreshAddress296(
                                view);
            }
            // 3.294 camera submenu pill:
            // Flash/Timer show current state.
            if (parent == CameraMenu294
                    .PARENT) {
                label = CameraMenu294
                        .pillLabel294(view
                                .getContext(),
                                front);
            }
            // Selected item icon sources.
            android.graphics.drawable.Drawable icon
                    = null;
            int glyph = -1;
            String numberText = null;
            String photoUri = null;
            String pinInitials332 = null;
            if (parent < 0) {
                int[] glyphs = Modules
                        .glyphs294();
                if (front >= 0
                        && front < glyphs.length) {
                    glyph = glyphs[front];
                }
            } else {
                try {
                    Field itemsF = view.getClass()
                            .getDeclaredField(
                                    "items");
                    itemsF.setAccessible(true);
                    Object itemsObj =
                            itemsF.get(view);
                    if (itemsObj instanceof
                            java.util.List) {
                        java.util.List<?> items =
                                (java.util.List<?>)
                                        itemsObj;
                        if (front >= 0
                                && front
                                        < items.size()) {
                            Object item =
                                    items.get(front);
                            if (item != null) {
                                try {
                                    Object d = item
                                            .getClass()
                                            .getMethod(
                                                    "resolveIcon")
                                            .invoke(item);
                                    if (d instanceof
                                            android
                                            .graphics
                                            .drawable
                                            .Drawable) {
                                        icon =
                                                (android
                                                .graphics
                                                .drawable
                                                .Drawable)
                                                        d;
                                    }
                                } catch (Throwable
                                        ignored) {
                                }
                                glyph = intField(item,
                                        "glyph", -1);
                                try {
                                    Object ini332 = item
                                            .getClass()
                                            .getField(
                                                    "initials")
                                            .get(item);
                                    if (ini332
                                            instanceof
                                            String) {
                                        pinInitials332 =
                                                (String)
                                                        ini332;
                                    }
                                } catch (Throwable
                                        ignored) {
                                }
                                try {
                                    Object n = item
                                            .getClass()
                                            .getField(
                                                    "numberText")
                                            .get(item);
                                    if (n instanceof
                                            String) {
                                        numberText =
                                                (String) n;
                                    }
                                } catch (Throwable
                                        ignored) {
                                }
                                try {
                                    Object action =
                                            item.getClass()
                                            .getField(
                                                    "action")
                                            .get(item);
                                    if (action != null) {
                                        if (parent
                                                == 10) {
                                            Object contact =
                                                    action
                                                    .getClass()
                                                    .getField(
                                                            "contact")
                                                    .get(action);
                                            if (contact
                                                    != null) {
                                                Object pu =
                                                        contact
                                                        .getClass()
                                                        .getField(
                                                                "photoUri")
                                                        .get(contact);
                                                if (pu
                                                        instanceof
                                                        String) {
                                                    photoUri =
                                                            (String)
                                                                    pu;
                                                }
                                            }
                                        }
                                        if (parent == 2
                                                && (numberText
                                                == null
                                                || numberText
                                                .isEmpty())) {
                                            int ch =
                                                    PrivateWalkie271
                                                    .decodeSlot(
                                                    action
                                                    .getClass()
                                                    .getField(
                                                            "number")
                                                    .getInt(action));
                                            if (ch > 0) {
                                                numberText =
                                                        String
                                                        .valueOf(ch);
                                            }
                                        }
                                    }
                                } catch (Throwable
                                        ignored) {
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            android.graphics.drawable.Drawable photo
                    = parent == 10
                    ? pinContactPhoto287(view,
                            photoUri)
                    : null;
            // 3.332: contact item photo rides
            // resolveIcon (action.contact is
            // null on contacts-ring items).
            if (parent == 10 && photo == null
                    && icon != null) {
                photo = icon;
            }
            int kind = pinContentKind287(parent,
                    photo != null, icon != null,
                    glyph >= 0,
                    numberText != null
                            && !numberText.isEmpty());
            float density = view.getResources()
                    .getDisplayMetrics().density;
            float strip = callFloat(view,
                    "bottomSpinStripHeight",
                    168f * density);
            float slideLeft = view.getWidth()
                    * 0.05f;
            float slideW = view.getWidth() * 0.9f;
            float slideTop = view.getHeight()
                    - strip;
            try {
                Method sm = view.getClass()
                        .getDeclaredMethod(
                                "slideAreaRect");
                sm.setAccessible(true);
                Object r = sm.invoke(view);
                if (r instanceof RectF) {
                    RectF slide = (RectF) r;
                    slideLeft = slide.left;
                    slideW = slide.width();
                    slideTop = slide.top;
                }
            } catch (Throwable ignored) {
            }
            float thumbX = labelThumbX287(
                    slideLeft, slideW,
                    spinOffset(view), count);
            Paint paint = s.holoPaint;
            paint.setTextAlign(Paint.Align.CENTER);
            float labelScale289 =
                    labelSizeScale289(
                            view.getContext());
            paint.setTextSize(17f * density
                    * labelScale289);
            paint.setFakeBoldText(true);
            float tw = paint.measureText(label);
            boolean twoLine296 =
                    labelSecondary296 != null;
            float tw2 = 0f;
            if (twoLine296) {
                paint.setTextSize(12.5f
                        * density
                        * labelScale289);
                paint.setFakeBoldText(false);
                tw2 = paint.measureText(
                        labelSecondary296);
                paint.setTextSize(17f * density
                        * labelScale289);
                paint.setFakeBoldText(true);
            }
            float pillW = twoLine296
                    ? labelPillWidth296(
                            Math.max(tw, tw2),
                            density,
                            view.getWidth())
                    : labelPillWidth287(tw,
                            density,
                            view.getWidth());
            float pillH = pillHeight296(
                    twoLine296, density,
                    labelScale289);
            float pillBottom = pillBottom289(
                    slideTop, density);
            // 3.289 detach/centre: touching
            // slide = pill attached at thumb
            // under pin; otherwise pill
            // glides to centre above slider.
            boolean touchingSlide289 =
                    slideTouch289(view)
                    && Modules.isEnabled(
                            view.getContext(),
                            Modules.LABEL_PIN);
            float pillTarget289 =
                    pillTargetCx289(
                            touchingSlide289,
                            thumbX,
                            view.getWidth(),
                            pillW, density);
            long pillNow289 = SystemClock
                    .uptimeMillis();
            s.pillCx289 = pillStep289(
                    s.pillCx289, pillTarget289,
                    s.pillLastMs289 > 0L
                            ? pillNow289
                                    - s.pillLastMs289
                            : 16L,
                    view.getWidth());
            s.pillLastMs289 = pillNow289;
            if (Math.abs(s.pillCx289
                    - pillTarget289) > 1f) {
                view.postInvalidateOnAnimation();
            }
            float pillCx = s.pillCx289;
            RectF pill = new RectF(
                    pillCx - pillW / 2f,
                    pillBottom - pillH,
                    pillCx + pillW / 2f,
                    pillBottom);
            int accent = spectrumColor(front,
                    count);
            // Pointer from pill to thumb x on
            // the slider strip top (All-apps
            // callout line), accent, subtle.
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(accent);
            paint.setAlpha(190);
            paint.setStrokeWidth(Math.max(
                    1.5f, 2f * density));
            if (touchingSlide289) {
                canvas.drawLine(pillCx,
                        pillBottom, thumbX,
                        slideTop + 2f * density,
                        paint);
            }
            // Pill: dark fill alpha 210, accent
            // outline 1.6dp, radius h/2 -- exact
            // All-apps callout style, sized to
            // text, never a full-width bar.
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.BLACK);
            paint.setAlpha(210);
            canvas.drawRoundRect(pill,
                    pillH / 2f, pillH / 2f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(accent);
            paint.setAlpha(255);
            paint.setStrokeWidth(Math.max(
                    1f, 1.6f * density));
            canvas.drawRoundRect(pill,
                    pillH / 2f, pillH / 2f, paint);
            // 3.302 town pack download:
            // tiny progress bar on the pill
            // bottom edge (Location only) --
            // never a second text line
            // under an address.
            if (parent < 0
                    && front == LocationPin287
                            .DISPLAY_INDEX
                    && LocationPin287
                            .showDownloadBar302(
                                    OfflineMap302
                                            .downloading())) {
                float frac = LocationPin287
                        .downloadBarFrac302(
                                OfflineMap302
                                        .progressPct());
                float inset = pillH / 2f;
                float barY = pill.bottom
                        - 3f * density;
                paint.setStyle(
                        Paint.Style.STROKE);
                paint.setStrokeCap(
                        Paint.Cap.ROUND);
                paint.setStrokeWidth(
                        3f * density);
                paint.setColor(0xFF2FE673);
                paint.setAlpha(235);
                canvas.drawLine(
                        pill.left + inset, barY,
                        pill.left + inset
                                + (pillW
                                        - 2f
                                                * inset)
                                        * frac,
                        barY, paint);
                paint.setStrokeCap(
                        Paint.Cap.BUTT);
            }
            String shown = label;
            float avail = pillW - 32f * density;
            if (tw > avail && avail > 0f) {
                int fit = paint.breakText(label,
                        true, avail, null);
                if (fit > 1
                        && fit < label.length()) {
                    shown = label.substring(
                            0, fit - 1) + "\u2026";
                }
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            paint.setAlpha(255);
            paint.setShadowLayer(4f * density,
                    0f, 1f * density, Color.BLACK);
            if (twoLine296) {
                // Address primary (ellipsized
                // above), zoom/satellite
                // secondary small below; pill
                // bottom anchored, pin above
                // pill.top, dock/slider clear.
                canvas.drawText(shown, pillCx,
                        pill.top + 22f * density
                                * labelScale289,
                        paint);
                paint.setTextSize(12.5f
                        * density
                        * labelScale289);
                paint.setFakeBoldText(false);
                paint.setAlpha(205);
                String shown2 =
                        labelSecondary296;
                float tw2b = paint
                        .measureText(shown2);
                if (tw2b > avail
                        && avail > 0f) {
                    int fit2 = paint.breakText(
                            shown2, true, avail,
                            null);
                    if (fit2 > 1
                            && fit2 < shown2
                                    .length()) {
                        shown2 = shown2
                                .substring(0,
                                        fit2 - 1)
                                + "\u2026";
                    }
                }
                canvas.drawText(shown2, pillCx,
                        pill.top + 42f * density
                                * labelScale289,
                        paint);
                paint.setAlpha(255);
                paint.setTextSize(17f * density
                        * labelScale289);
                paint.setFakeBoldText(true);
            } else {
                canvas.drawText(shown, pillCx,
                        pillBottom - pillH / 2f
                                + 6f * density
                                        * labelScale289,
                        paint);
            }
            paint.clearShadowLayer();
            if (!drawPin) {
                // Walkie finger-drag: enlarged
                // channel callout is the pin;
                // pill above stays persistent,
                // no second circle (3.288).
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(255);
                paint.setFakeBoldText(false);
                return;
            }
            // Pin circle above the pill at the
            // thumb x (clamped on-screen).
            float pinR = 26f * density
                    * labelScale289;
            float pinCx = Math.max(
                    pinR + 8f * density,
                    Math.min(view.getWidth()
                            - pinR - 8f * density,
                            thumbX));
            float pinCy = pill.top
                    - 6f * density - pinR;
            // Pin tilts with the ring plane;
            // pill above already drawn flat.
            int pinSave289 = canvas.save();
            apply3dTilt(canvas, s, pinCx,
                    pinCy);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(pinDiscColor289());
            canvas.drawCircle(pinCx, pinCy,
                    pinR, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(accent);
            paint.setAlpha(255);
            paint.setStrokeWidth(Math.max(
                    1.5f, 2.5f * density));
            canvas.drawCircle(pinCx, pinCy,
                    pinR, paint);
            // Pin content. Location (main
            // display 6): map circle in pin,
            // pin-icon fallback, refresh gated
            // by thresholds inside maybeRefresh.
            if (parent < 0 && Modules
                            .locationOnCached()
                    && front == LocationPin287
                            .DISPLAY_INDEX) {
                LocationPin287.maybeRefresh(view);
                LocationPin287.drawIconCircle(
                        view, canvas, pinCx, pinCy,
                        pinR - 2f * density, 255,
                        paint);
            } else if (kind == PIN_ICON_287
                    && icon != null) {
                int save = canvas.save();
                try {
                    android.graphics.Path clip =
                            new android.graphics
                                    .Path();
                    clip.addCircle(pinCx, pinCy,
                            pinR - 2f * density,
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipPath(clip);
                    // 3.330: pin app artwork
                    // full-bleed round, no inset
                    // square inside the pin disc.
                    float artR330 = pinR * 1.22f;
                    icon.setAlpha(255);
                    icon.setBounds(
                            Math.round(pinCx - artR330),
                            Math.round(pinCy - artR330),
                            Math.round(pinCx + artR330),
                            Math.round(pinCy + artR330));
                    icon.draw(canvas);
                } finally {
                    canvas.restoreToCount(save);
                    try {
                        icon.setAlpha(255);
                    } catch (Throwable ignored) {
                    }
                }
            } else if (kind == PIN_PHOTO_287
                    && photo != null) {
                int save = canvas.save();
                try {
                    android.graphics.Path clip =
                            new android.graphics
                                    .Path();
                    clip.addCircle(pinCx, pinCy,
                            pinR - 2f * density,
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipPath(clip);
                    float d = (pinR
                            - 2f * density) * 2f;
                    int iw = Math.max(1,
                            photo.getIntrinsicWidth());
                    int ih = Math.max(1,
                            photo.getIntrinsicHeight());
                    float scale = Math.max(
                            d / iw, d / ih);
                    float bw = iw * scale;
                    float bh = ih * scale;
                    photo.setAlpha(255);
                    photo.setBounds(
                            Math.round(pinCx
                                    - bw / 2f),
                            Math.round(pinCy
                                    - bh / 2f),
                            Math.round(pinCx
                                    + bw / 2f),
                            Math.round(pinCy
                                    + bh / 2f));
                    photo.draw(canvas);
                } finally {
                    canvas.restoreToCount(save);
                }
            } else if (kind == PIN_GLYPH_287
                    && HolographicIcons328
                            .selected(view
                                    .getContext())) {
                HolographicIcons328.draw(
                        canvas, label, glyph,
                        pinCx, pinCy,
                        (pinR - 2f * density)
                                * 2f, 255,
                        true, false);
            } else if (kind == PIN_GLYPH_287
                    && PersonalIcons325.drawRound(
                            view.getContext(),
                            canvas, label, pinCx,
                            pinCy,
                            (pinR - 2f * density)
                                    * 2f, 255)) {
                // 3.327 Mac pack pin artwork;
                // Location map / contact photo /
                // app icon pins above unchanged.
            } else if (kind == PIN_GLYPH_287
                    && glyph >= 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(
                        Paint.Cap.ROUND);
                paint.setStrokeJoin(
                        Paint.Join.ROUND);
                paint.setColor(accent);
                paint.setAlpha(255);
                paint.setStrokeWidth(Math.max(
                        2f, pinR * 0.11f));
                if (!drawPinGlyph289(canvas,
                        glyph, pinCx, pinCy,
                        pinR * 1.30f, paint)) {
                    drawPinText287(canvas, paint,
                            pinInitial287(label),
                            pinCx, pinCy, pinR,
                            density);
                } else if (CustomIcons291
                        .enabled(view
                                .getContext())) {
                    // 3.291 custom unique icon
                    // detail in the pin: main
                    // items use their catalog
                    // key; submenu actions key
                    // by parent+label so same-
                    // glyph actions differ.
                    CustomIcons291.drawBadge(
                            canvas,
                            parent < 0
                                    ? "main/"
                                            + label
                                    : "ring/"
                                            + parent
                                            + "/"
                                            + label,
                            pinCx, pinCy,
                            pinR * 1.55f, accent);
                }
            } else {
                String pinText =
                        kind == PIN_NUMBER_287
                        && numberText != null
                        && !numberText.isEmpty()
                        ? numberText
                        : pinInitials332 != null
                                && !pinInitials332
                                        .isEmpty()
                                ? pinInitials332
                                : pinInitial287(label);
                drawPinText287(canvas, paint,
                        pinText, pinCx, pinCy,
                        pinR, density);
            }
            canvas.restoreToCount(pinSave289);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);
            paint.clearShadowLayer();
            paint.setFakeBoldText(false);
        } catch (Throwable ignored) {
        }
    }

    /** Pin letter/number text: white bold
     *  on the dark pin disc, shrunk. */
    private static void drawPinText287(
            Canvas canvas, Paint paint,
            String text, float cx, float cy,
            float pinR, float density) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setAlpha(255);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        float size = pinR * 1.05f;
        paint.setTextSize(size);
        float w = paint.measureText(text);
        float maxW = pinR * 1.55f;
        if (w > maxW && w > 0f) {
            size = size * maxW / w;
            paint.setTextSize(size);
        }
        canvas.drawText(text, cx,
                cy + size * 0.36f, paint);
        paint.setFakeBoldText(false);
    }

    /** Selected icon back layer (3.242, Tim:
     * 2 layers of the selected icon only,
     * interference lines through each icon
     * offset from the front icon). A ghost
     * copy of the selected icon -- same glyph /
     * drawable / number as the front puck --
     * offset up-left behind it (beforeDraw,
     * so the front puck paints over it and a
     * crescent of the back layer shows past
     * the front edge), with diagonal fringes
     * and scanlines clipped through the back
     * layer, drifted half a spacing from the
     * front layer's face lines
     * (selectedBackLineOffset) and phase-
     * shifted, so the two patterns beat
     * against each other. Connectors join the
     * layers at four points. Same geometry /
     * transform as drawIconOutlines, glued at
     * any zoom/tilt. */
    private static void drawSelectedBackLayer(
            View view, Canvas canvas, State s,
            java.util.List<?> items, int sel,
            int count, float x, float y,
            float radius, float density,
            int themeShape,
            android.graphics.Path shapePath,
            android.graphics.RectF shapeRect,
            Paint paint) {
        try {
            if (!InterferenceDebug.flag("enabled")
                    || radius <= 4f) {
                return;
            }
            float[] off = selectedLayerOffset(
                    radius, s.tiltRollDeg,
                    s.tiltPitchDeg, density);
            float bx = x + off[0];
            float by = y + off[1];
            float br = radius * 0.94f;
            double phase = s.faceInterferencePhase;
            // Backing: dark theme shape so the
            // back layer reads as a second icon
            // plate behind the front one.
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.BLACK);
            paint.setAlpha(185);
            canvas.drawPath(ThemeShape.pathAt(
                    themeShape, bx, by, br,
                    shapePath, shapeRect), paint);
            // Ghost icon: same form as the front
            // puck (drawable / glyph / number /
            // letter), dimmer and blue-shifted.
            Object item = items != null
                    && sel >= 0
                    && sel < items.size()
                    ? items.get(sel) : null;
            android.graphics.drawable.Drawable icon
                    = null;
            int glyph = -1;
            String numberText = null;
            String label = null;
            if (item != null) {
                try {
                    Method ri = item.getClass()
                            .getMethod("resolveIcon");
                    Object d = ri.invoke(item);
                    if (d instanceof android.graphics
                            .drawable.Drawable) {
                        icon = (android.graphics
                                .drawable.Drawable) d;
                    }
                } catch (Throwable ignored) {
                }
                try {
                    glyph = item.getClass()
                            .getField("glyph")
                            .getInt(item);
                } catch (Throwable ignored) {
                }
                try {
                    Object n = item.getClass()
                            .getField("numberText")
                            .get(item);
                    if (n instanceof String) {
                        numberText = (String) n;
                    }
                    Object l = item.getClass()
                            .getField("label")
                            .get(item);
                    if (l instanceof String) {
                        label = (String) l;
                    }
                } catch (Throwable ignored) {
                }
            } else {
                // Main ring: GLYPHS table, same
                // order CircleMenuView draws.
                int[] glyphs = Modules
                        .glyphs294();
                if (sel >= 0
                        && sel < glyphs.length) {
                    glyph = glyphs[sel];
                }
            }
            int kind = submenuIconKind(
                    icon != null, glyph,
                    numberText != null
                            && !numberText.isEmpty());
            int ghostAlpha = 150;
            if (kind == 0) {
                // 3.330: ghost artwork full-bleed
                // round, no inset square/tint.
                int save330 = canvas.save();
                try {
                    android.graphics.Path clip330 =
                            new android.graphics.Path();
                    clip330.addCircle(bx, by, br,
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipPath(clip330);
                    float artR330 = br * 1.22f;
                    icon.setAlpha(ghostAlpha);
                    icon.setBounds(
                            Math.round(bx - artR330),
                            Math.round(by - artR330),
                            Math.round(bx + artR330),
                            Math.round(by + artR330));
                    icon.draw(canvas);
                } finally {
                    canvas.restoreToCount(save330);
                    try {
                        icon.setAlpha(255);
                    } catch (Throwable ignored) {
                    }
                }
            } else if (kind == 1) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(
                        Paint.Join.ROUND);
                paint.setStrokeWidth(Math.max(
                        1.4f, 0.12f * br * 1.45f));
                paint.setColor(iconOutlineColor(2));
                paint.setAlpha(ghostAlpha);
                drawPageGlyph(canvas, glyph, bx, by,
                        br * 1.45f, paint, sel,
                        count);
            } else {
                String text = kind == 2
                        ? numberText
                        : label != null
                                && !label.isEmpty()
                                ? label.substring(0, 1)
                                        .toUpperCase()
                                : "?";
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(iconOutlineColor(2));
                paint.setAlpha(ghostAlpha);
                paint.setTextAlign(
                        Paint.Align.CENTER);
                paint.setTextSize(br * 0.95f);
                paint.setFakeBoldText(true);
                canvas.drawText(text, bx,
                        by + br * 0.34f, paint);
                paint.setFakeBoldText(false);
            }
            // Interference lines THROUGH the
            // back layer, clipped to its shape,
            // offset half a spacing from the
            // front layer's lines.
            int save = canvas.save();
            try {
                canvas.clipPath(ThemeShape.pathAt(
                        themeShape, bx, by, br,
                        shapePath, shapeRect));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                float spacing = Math.max(
                        2.5f * density,
                        radius * 0.24f
                        * InterferenceDebug
                                .pct("faceSpacing"));
                float drift = selectedBackLineOffset(
                        phase, spacing);
                paint.setStrokeWidth(Math.max(
                        0.6f, density * 1.3f
                        * InterferenceDebug
                                .pct("lineWidth")));
                drawDiagonalBatch324(canvas,
                        paint, s, bx, by, br,
                        spacing, drift,
                        phase + Math.PI, 118, 1, 1);
                // 3.248: double lines through
                // the back layer -- second set
                // on the opposite diagonal,
                // half-spacing offset.
                float drift2 = doubleLineOffset(
                        phase + Math.PI, spacing);
                drawDiagonalBatch324(canvas,
                        paint, s, bx, by, br,
                        spacing, drift2, phase,
                        96, 2, -1);
                // Globe scanlines through the
                // back layer (3.254, Tim
                // drawing), shifted half a
                // line from the front set so
                // over/behind interfere.
                paint.setStrokeWidth(
                        roundedScanlineWidth262());
                int faceScan =
                        selectedGlobeLines324(s,
                                radius * 2f,
                                density);
                drawGlobeScanlines(
                        canvas, paint, bx, by, br,
                        faceScan,
                        globeBehindShift254(phase),
                        offsetPhases257(
                                s.faceSectionPhase,
                                Math.PI),
                        82);
            } finally {
                canvas.restoreToCount(save);
            }
            // Back trace + connectors to the
            // front layer: the depth sides.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(
                    1.2f, density * 1.4f));
            paint.setColor(iconOutlineColor(2));
            paint.setAlpha(outlinePulseAlpha(
                    outlineDepthAlpha(200, 2), 2,
                    s.outlinePhase[2],
                    s.outlineSpeedSmooth));
            canvas.drawPath(ThemeShape.pathAt(
                    themeShape, bx, by, br,
                    shapePath, shapeRect), paint);
            paint.setStrokeWidth(Math.max(
                    1f, density * 0.9f));
            paint.setColor(iconOutlineColor(1));
            paint.setAlpha(110);
            // 3.250: connectors land on the
            // offset front layer, not the puck
            // centre, so the depth sides span
            // the full front/back separation.
            float[] frontOff =
                    selectedFrontLayerOffset(
                            radius, s.tiltRollDeg,
                            s.tiltPitchDeg, density);
            for (int k = 0; k < 4; k++) {
                double ka = Math.PI / 4.0
                        + k * Math.PI / 2.0;
                float ex = (float) Math.cos(ka)
                        * radius;
                float ey = (float) Math.sin(ka)
                        * radius;
                canvas.drawLine(
                        x + frontOff[0] + ex,
                        y + frontOff[1] + ey,
                        bx + ex * 0.94f,
                        by + ey * 0.94f, paint);
            }
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }


    /** 3.324: batched diagonal interference
     *  lines: one Path per colour (3 drawPath)
     *  instead of one drawLine per line
     *  (~47/set). dir=+1 rising, -1 falling.
     *  Alpha beats at the set phase. */
    private static void drawDiagonalBatch324(
            Canvas canvas, Paint paint, State s,
            float x, float y, float r,
            float spacing, float drift,
            double phase, int baseAlpha,
            int colorOff, int dir) {
        int lines = (int) Math.ceil(
                r * 3.2f / spacing) + 2;
        android.graphics.Path path = s.scratchPath;
        for (int c = 0; c < 3; c++) {
            path.reset();
            for (int i = -lines; i <= lines; i++) {
                if (((i + colorOff) % 3 + 3) % 3
                        != c) {
                    continue;
                }
                float d = i * spacing + drift
                        - spacing;
                if (dir > 0) {
                    path.moveTo(x - r + d, y + r);
                    path.lineTo(x + d, y - r);
                } else {
                    path.moveTo(x - r + d, y - r);
                    path.lineTo(x + d, y + r);
                }
            }
            paint.setColor(iconOutlineColor(c));
            paint.setAlpha(faceInterferenceAlpha(
                    baseAlpha, phase, c * 7));
            canvas.drawPath(path, paint);
        }
    }

    /** Interference lines ON the selected
     * icon face (3.232, Tim: icon itself can
     * have interference lines to make it
     * really pop, not just behind it).
     * Clipped to the theme icon shape at the
     * selected puck's exact centre/radius
     * (same geometry as drawIconOutlines),
     * so lines cross the face only and never
     * spill onto neighbours. Diagonal
     * pink/yellow/blue fringes drift with
     * the sub-display phase, cyan scanlines
     * and inner theme-shape layers beat
     * per-line. Alpha capped
     * (faceInterferenceAlpha) so the glyph
     * stays readable under the pattern.
     * Called on the first afterDraw only,
     * under the puck transform. */
    private static void
            drawSelectedFaceInterference(
                    View view, Canvas canvas,
                    State s) {
        try {
            if (!boolField(view, "open")
                    || !InterferenceDebug
                            .flag("face")
                    || !InterferenceDebug
                            .flag("enabled")) {
                return;
            }
            int parentIdx = intField(view,
                    "parent", -1);
            int count;
            java.util.List<?> items = null;
            if (parentIdx < 0) {
                count = Modules.mainCount294();
            } else {
                try {
                    Object o = cachedField(
                            view.getClass(),
                            "items").get(view);
                    if (o instanceof
                            java.util.List) {
                        items = (java.util.List<?>) o;
                    }
                } catch (Throwable ignored) {
                }
                if (items == null) return;
                count = items.size();
            }
            if (count < 1 || count > 512) return;
            float offset = spinOffset(view);
            int sel = selectedInterferenceIndex(
                    count, offset);
            if (sel < 0) return;
            if (items != null) {
                try {
                    Object item = items.get(sel);
                    if (item.getClass()
                            .getField("divider")
                            .getBoolean(item)) {
                        return;
                    }
                } catch (Throwable ignored) {
                }
            }
            float cx = floatField(view, "cx",
                    view.getWidth() / 2f);
            float cy = floatField(view, "cy",
                    view.getHeight() / 2f);
            float rx = callFloat(view,
                    "platformRx", 0f);
            float ry = callFloat(view,
                    "platformRy", 0f);
            float puck = callFloat(view,
                    "puckSize", 0f);
            if (rx <= 10f || ry <= 10f
                    || puck <= 0f) {
                return;
            }
            float density = view.getResources()
                    .getDisplayMetrics().density;
            double a = (sel - offset) * 2.0
                    * Math.PI / count;
            double depth = Math.cos(a);
            float depthF = (float)
                    ((depth + 1.0) / 2.0);
            float diameter = (0.48f * depthF
                    + 0.52f) * puck;
            float radius = 0.44f * diameter;
            float x = cx + (float) (depth * rx);
            float y = cy + (float)
                    (Math.sin(a) * ry);
            // 3.250 (Tim): front layer offset
            // down-right for more depth -- face
            // lines/scanlines/inner layers move
            // with it, opposite the back layer.
            float[] frontOff =
                    selectedFrontLayerOffset(
                            radius, s.tiltRollDeg,
                            s.tiltPitchDeg, density);
            x += frontOff[0];
            y += frontOff[1];
            double phase =
                    s.faceInterferencePhase;
            int themeShape = ThemeShape.current(
                    view.getContext());
            android.graphics.Path shapePath =
                    s.scratchPath;
            android.graphics.RectF shapeRect =
                    s.scratchRect;
            Paint paint = s.holoPaint;
            int save = canvas.save();
            try {
                canvas.clipPath(ThemeShape.pathAt(
                        themeShape, x, y, radius,
                        shapePath, shapeRect));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(
                        Paint.Cap.ROUND);
                // 3.250: front layer rim at the
                // offset centre (pink, front of
                // the pink/yellow/blue depth).
                paint.setStrokeWidth(Math.max(
                        1.2f, density * 1.6f));
                paint.setColor(iconOutlineColor(0));
                paint.setAlpha(
                        faceInterferenceAlpha(
                                170, phase, 3));
                canvas.drawPath(ThemeShape.pathAt(
                        themeShape, x, y,
                        radius * 0.98f,
                        shapePath, shapeRect),
                        paint);
                // Diagonal chromatic fringes
                // across the face, drifting.
                // 3.238: denser face fringes.
                float spacing = Math.max(
                        2.5f * density,
                        radius * 0.24f
                        * InterferenceDebug
                                .pct("faceSpacing"));
                float drift =
                        faceInterferenceOffset(
                                phase, spacing);
                paint.setStrokeWidth(Math.max(
                        0.6f, density * 1.3f
                        * InterferenceDebug
                                .pct("lineWidth")));
                drawDiagonalBatch324(canvas,
                        paint, s, x, y, radius,
                        spacing, drift, phase,
                        118, 0, 1);
                // 3.248 (Tim): double
                // interference lines on the
                // icon face -- second set on
                // the opposite diagonal, offset
                // half a spacing and phase-
                // shifted, crossing the first.
                float drift2 = doubleLineOffset(
                        phase, spacing);
                drawDiagonalBatch324(canvas,
                        paint, s, x, y, radius,
                        spacing, drift2,
                        phase + Math.PI, 96, 1, -1);
                // Cyan scanlines on the face.
                // 3.252 (Tim): 50% thinner
                // (0.5px, was 1px) and double
                // the amount on the front --
                // count 2x faceScan, step halved
                // so they span the same face.
                // 3.254 (Tim drawing): globe
                // latitude/longitude scanlines
                // over the icon, full circle;
                // behind set offset half a
                // line (interference).
                paint.setStrokeWidth(
                        roundedScanlineWidth262());
                int faceScan =
                        selectedGlobeLines324(s,
                                puck, density);
                drawGlobeScanlines(
                        canvas, paint, x, y,
                        radius, faceScan,
                        0f, s.faceSectionPhase,
                        82);
                // Inner theme-shape layers
                // shrinking into the face.
                for (int layer = 0;
                        layer < InterferenceDebug
                                .get("faceInner");
                        layer++) {
                    float[] off =
                            iconOutlineOffset(
                                    layer % 3,
                                    s.tiltRollDeg,
                                    density * 0.8f);
                    paint.setStrokeWidth(
                            Math.max(1.2f,
                                    density * 1.2f));
                    paint.setColor(
                            iconOutlineColor(
                                    layer % 3));
                    paint.setAlpha(
                            faceInterferenceAlpha(
                                    138 - layer * 16,
                                    phase,
                                    layer + 9));
                    canvas.drawPath(
                            ThemeShape.pathAt(
                                    themeShape,
                                    x + off[0],
                                    y + off[1],
                                    radius * (0.88f
                                            - layer
                                                    * 0.14f),
                                    shapePath,
                                    shapeRect),
                            paint);
                }
                // Bright centre beat dot/ring:
                // the pop focal point.
                paint.setColor(0xFFFFFFFF);
                paint.setAlpha(
                        faceInterferenceAlpha(
                                96, phase, 15));
                paint.setStrokeWidth(Math.max(
                        1.2f, density * 1.4f));
                canvas.drawCircle(x, y,
                        radius * 0.16f, paint);
            } finally {
                canvas.restoreToCount(save);
            }
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }


    public static void afterDraw(View view, Canvas canvas) {
        try {
            // 3.294 camera viewfinder sync:
            // mode follows ring selection,
            // leaving camera menu releases.
            CameraModule313.noteRing(view);
            State s = STATES.get(view);
            if (s == null) return;
            boolean pre = s.prerenderActive;
            // 3.228 (Tim): icon outlines now
            // draw in beforeDraw BEHIND the
            // icons (same transform, pucks over
            // them); afterDraw only counts calls
            // so the label still lands on the
            // second (screen-space) call.
            s.afterDrawCallsThisFrame++;
            // 3.232 (Tim): interference lines
            // ON the selected icon face itself,
            // not just behind it. First
            // afterDraw call is inside drawMenu
            // right after drawPucks, still under
            // the exact puck transform (restored
            // below), so face lines stay glued
            // at any zoom/tilt and paint over
            // the icon. Once per frame only --
            // second call is screen-space and
            // would duplicate unscaled (3.225).
            if (!pre
                    && s.afterDrawCallsThisFrame == 1
                    && !s.faceInterferenceDrawnThisFrame) {
                s.faceInterferenceDrawnThisFrame = true;
                drawSelectedFaceInterference(
                        view, canvas, s);
                // 3.300: Location map fills the
                // Location icon disc exactly,
                // over black face + pin glyph,
                // under the exact puck
                // transform (shot 757).
                drawLocationIconMap300(
                        view, canvas, s);
                // 3.318 (Tim): globe wireframe
                // in FRONT of the ring icon
                // glyph/face and Location map
                // disc, clipped to the icon
                // circle, glyph readable
                // beneath. Ring icons only --
                // no wireframe on slider/dock
                // strip icons.
                drawGlobeAllIcons(view, canvas, s);
            }
            if (!pre
                    && s.afterDrawCallsThisFrame >= 2
                    && isWalkieMode(view)) {
                // 3.239 walkie tuner: ticks/
                // needle, top LCD and finger
                // channel callout unchanged.
                drawWalkieTuner(view, canvas, s);
            }
            if (s.savedCanvas >= 0) {
                canvas.restoreToCount(s.savedCanvas);
                s.savedCanvas = -1;
            }
            // 3.260 (Tim): curved interference
            // scanlines over the ENTIRE ring
            // screen. Second afterDraw call is
            // onDraw's, after drawMenu (ring +
            // slider + search strip) and after
            // the zoom transform is restored
            // above, so this paints in screen
            // space over the ring. Once per
            // frame only. 3.288: pin+pill paint
            // AFTER this (below), topmost, so
            // nothing in the frame can cover
            // the selected-item label.
            if (!pre
                    && s.afterDrawCallsThisFrame
                            == 2) {
                // 3.304 canvas viewfinder
                // shell guarantee: disc drawn
                // in ring canvas whenever the
                // camera menu is active,
                // after ring/hologram/
                // backdrop, before scanlines
                // and pin/pill, independent
                // of overlay attach success.
                CameraModule313
                        .drawDisc(view, canvas);
                // 3.305 Location large map
                // circle shell (parent 16,
                // disjoint from camera).
                LocationMenu305.noteRing317(
                        view);
                LocationMenu305.drawShell305(
                        view, canvas);
                drawScreenScanlines260(
                        view, canvas, s);
            }
            if (!pre
                    && s.afterDrawCallsThisFrame >= 2) {
                // 3.287 label like All apps for
                // all levels + 3.288 (Tim: pin
                // only displays when touching):
                // pin+pill are persistent
                // hands-off on every level --
                // no touch/drag/timeout gate,
                // drawn last/topmost, and the
                // label road schedules its own
                // refresh frame (<=100ms) while
                // the ring is open so a settled
                // ring with pulse off still
                // shows/updates it under tilt
                // with no finger down. Walkie
                // finger-drag: pill stays, big
                // channel callout is the pin
                // enlarged, no double circles.
                boolean walkieDrag =
                        pinPillMode288(
                                isWalkieMode(view),
                                boolField(view,
                                        "fingerDown")
                                && boolField(view,
                                        "spinActive"))
                        == PIN_PILL_WALKIE_DRAG_288;
                // 3.289: pill persistent, pin
                // only while touching the
                // slide area. Walkie drag: the
                // enlarged channel callout is
                // the pin, no second circle.
                boolean drawPin289 =
                        Modules.isEnabled(
                                view.getContext(),
                                Modules.LABEL_PIN)
                        && pinVisible289(
                                boolField(view,
                                        "fingerDown"),
                                slideTouch289(view),
                                boolField(view,
                                        "indexDragging"))
                        && !walkieDrag;
                // 3.324: capture viewer hides
                // label pin/pill too.
                if (!CameraModule313
                        .viewing319()) {
                    drawSelectedLabelAboveSlider(
                            view, canvas, s,
                            drawPin289);
                }
                long now288 = SystemClock
                        .uptimeMillis();
                if (boolField(view, "open")
                        && labelFrameDue288(
                                s.labelFrame288Ms,
                                now288)) {
                    s.labelFrame288Ms = now288;
                    view.postInvalidateOnAnimation();
                }
            }
            if (pre) {
                s.prerenderActive = false;
                float pScale = s.pressureScale;
                if (!Float.isFinite(pScale)
                        || isCalibrating(
                                s.calibrateUntilMs,
                                SystemClock
                                        .uptimeMillis())) {
                    pScale = 1f;
                }
                pScale = Math.max(
                        ContinuousPressure.MIN_SCALE,
                        Math.min(ContinuousPressure.MAX_SCALE,
                                pScale));
                drawPrerender(view, canvas, s, pScale);
            }
            // 3.207: hologram drawn in beforeDraw
            // (behind icons), not here over them.
            // 3.189: hit rects follow the drawn ring.
            transformHits(view, s);
            // 3.213: diag overlay removed (menu
            // enter/back works; breadcrumbs remain).
            // 3.265 (Tim): baseline captured
            // after ~1s of the selected icon
            // staying still, then snap to that
            // selection and set the baseline.
            // Feed selection+spin once per frame
            // (second afterDraw call); while a
            // baseline capture is pending, keep
            // frames coming so the still timer
            // can earn ready even at rest. No
            // "Setting ... baseline" text (Tim:
            // remove it).
            if (!pre
                    && s.afterDrawCallsThisFrame == 2
                    && boolField(view, "open")) {
                float off265 = spinOffset(view);
                int sel265 = selectedInterferenceIndex(
                        iconCount(view), off265);
                // 3.302: hands-off selection
                // change clears any stale pin
                // state (tilt/volume rotation
                // must never resurrect the
                // duplicate pin-map). Finger
                // down sliding keeps the pin
                // following the thumb.
                if (sel265 != lastPinSel302) {
                    if (lastPinSel302
                                    != Integer
                                            .MIN_VALUE
                            && !boolField(view,
                                    "fingerDown")) {
                        pinInSlide302 = false;
                        touchActive300 = false;
                    }
                    lastPinSel302 = sel265;
                }
                boolean wasReady265 =
                        selectionStillReady265(
                                SystemClock
                                        .uptimeMillis());
                boolean ready265 =
                        noteSelectionStill265(sel265,
                                off265,
                                SystemClock
                                        .uptimeMillis());
                if (!ready265) {
                    s.selectionSnapped265 = false;
                }
                boolean pending265 =
                        s.depthStepper != null
                        && s.depthStepper.zeroing()
                        && pressureEnabled(
                                view.getContext());
                if (pending265) {
                    view.postInvalidateOnAnimation();
                }
                if (pending265 && ready265
                        && !s.selectionSnapped265
                        && !s.animating
                        && !boolField(view,
                                "fingerDown")
                        && !boolField(view,
                                "itemsLoading")) {
                    // Snap exactly onto the still
                    // selection, then capture runs
                    // (gate ready in feedPressure).
                    // Posted: never mutate spin
                    // mid-draw.
                    s.selectionSnapped265 = true;
                    final double snap265 =
                            snapTarget(off265);
                    StartupGuard.breadcrumb(
                            view.getContext(),
                            selectionStillMarker()
                                    + " sel=" + sel265
                                    + " snap=" + snap265
                                    + " wasReady="
                                    + wasReady265);
                    SELECTION_STILL_265
                            .reanchorSnapped(sel265,
                                    snap265,
                                    SystemClock
                                            .uptimeMillis());
                    view.post(() -> setSpinOffset(
                            view, snap265));
                }
            }
        } catch (Throwable t) {
            recordFailure(view, "afterDraw", t);
        }
    }

    // ---- ring open/close: pressure sensors ----

    /** Hook: showInternal entry (ring opening). */
    public static void onRingOpen(View view) {
        try {
            State s = state(view);
            s.animating = false;
            // 3.301/3.302: no stale
            // live-touch pin carried into a
            // fresh ring open.
            touchActive300 = false;
            pinInSlide302 = false;
            lastPinSel302 =
                    Integer.MIN_VALUE;
            // 3.283: fresh mini-icon cache and
            // tilt deadzone per ring open (icon /
            // calibration changes apply then).
            s.miniItemCache.clear();
            s.tiltDeadzoneCached =
                    tiltDeadzone(view.getContext());
            s.lastHoloOffset = Float.NaN;
            MotionDebug.ensureLoaded(
                    view.getContext());
            reenableSearchField293(view);
            ringBackdrop(view, true);
            setImmersive(view, true);
            // 3.287: Location map icon refresh
            // on ring open (threshold-gated).
            LocationPin287.maybeRefresh(view);
            // 3.288: pin+pill on the first
            // hands-off frame -- force a draw
            // on open, no touch needed, and
            // restart the label refresh clock.
            s.labelFrame288Ms = 0L;
            s.pillCx289 = Float.NaN;
            s.pillLastMs289 = 0L;
            view.postInvalidateOnAnimation();
            // 3.289: one-time tilt/volume ON
            // migration before sensors start,
            // so a stale OFF saved while the
            // toggles were dead/buried cannot
            // ship tilt/volume dead.
            Surfaces289.migrateTiltVolume289(
                    view.getContext());
            Modules.refresh(view.getContext());
            startSensors(view, s);
            maybePromptCalibration(view);
            // Fresh zero on EVERY menu open (3.184):
            // after startSensors so the new depth/
            // gate/continuous are the ones discarded
            // and recaptured (~600ms average).
            forcePressureZero(view);
        } catch (Throwable t) {
            recordFailure(view, "onRingOpen", t);
        }
    }

    /** First-run calibration prompt (once, 3.181). */
    private static void maybePromptCalibration(
            final View view) {
        try {
            final Context c = view.getContext();
            if (calibrated(c) || !pressureEnabled(c)) {
                return;
            }
            SharedPreferences p = c.getSharedPreferences(
                    PREFS, Context.MODE_PRIVATE);
            if (p.getBoolean(KEY_CAL_PROMPTED, false)) {
                return;
            }
            p.edit().putBoolean(KEY_CAL_PROMPTED, true)
                    .apply();
            view.post(() -> {
                try {
                    new android.app.AlertDialog.Builder(c)
                            .setTitle("Calibrate ring?")
                            .setMessage("Measure your "
                                    + "comfortable raise / "
                                    + "lower height and tilt "
                                    + "so pressure zoom fits "
                                    + "you. Takes ~30 seconds.")
                            .setPositiveButton("Calibrate",
                                    (d, w) -> {
                                        try {
                                            c.startActivity(
                                                    new Intent(c,
                                                    CalibrationActivity
                                                            .class));
                                        } catch (Throwable ignored) {
                                        }
                                    })
                            .setNegativeButton("Later", null)
                            .show();
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** 3.292 smali hook: CircleMenuView
     *  close() ("close") / onDetachedFrom
     *  Window ("detach"). Close is the one
     *  funnel for choose/app/pressure-back/
     *  system-Back/extreme-left/dock/
     *  surface exits, so search force-hides
     *  there, not per-road. Detach can be a
     *  rehost (attachRingToStage during
     *  openRingSearch), so it only repairs
     *  if the ring is still closed shortly
     *  after. */
    public static void onRingClose292(
            final View view, String road) {
        try {
            if ("detach".equals(road)) {
                if (view != null) {
                    view.postDelayed(() -> {
                        try {
                            if (!boolField(view,
                                    "open")) {
                                forceHideSearch292(
                                        view,
                                        "detach-closed");
                            }
                        } catch (Throwable ignored) {
                        }
                    }, 90L);
                }
            } else {
                forceHideSearch292(view,
                        road == null ? "close"
                                : road);
            }
        } catch (Throwable ignored) {
        }
        onRingClose(view);
    }

    /** Hook: close() / onDetachedFromWindow entry. */
    public static void onRingClose(View view) {
        try {
            // 3.302: pin state never
            // survives ring close.
            touchActive300 = false;
            pinInSlide302 = false;
            lastPinSel302 = Integer.MIN_VALUE;
            CameraModule313.exit(
                    "ring-close");
            // 3.305 zoom persists on
            // Location submenu exit.
            if (intField(view, "parent", -1)
                    == LocationMenu305
                            .PARENT) {
                LocationPin287
                        .persistLiveZoom305(
                                view.getContext());
            }
            LocationMenu305.resetLevel305();
            LocationMenu305
                    .clearTransition330();
            LocationPin287.clearLiveZoom294();
            SettingsRing.removeOverlay(view);
            ringBackdrop(view, false);
            // 3.286: noteDraw hid scene views by
            // root walk (app-context ring host,
            // so ringBackdrop's Activity road
            // never restored them). Restore by
            // the same root walk once the ring
            // is actually closed.
            try {
                final View ringView286 = view;
                view.postDelayed(() -> {
                    try {
                        if (!boolField(ringView286,
                                "open")) {
                            View root286 =
                                    ringView286
                                            .getRootView();
                            if (root286 != null) {
                                setSceneViewsVisible284(
                                        root286,
                                        true);
                                root286.setBackgroundColor(
                                        0);
                            }
                            ringView286
                                    .setBackgroundColor(
                                            0);
                        }
                    } catch (Throwable ignored) {
                    }
                }, 60L);
            } catch (Throwable ignored) {
            }
            setImmersive(view, false);
            State s = STATES.get(view);
            if (s == null) return;
            s.sensorWatchdog286 = false;
            s.animating = false;
            s.prerenderActive = false;
            s.prerenderCaptured = false;
            if (s.prerender != null) {
                s.prerender.recycle();
                s.prerender = null;
            }
            s.pressureScale = 1f;
            s.displayScale = 1f;
            s.depthStepper = null;
            s.gate = null;
            s.continuous = null;
            s.lastPressure = Float.NaN;
            s.zeroBreadcrumbDone = false;
            s.calibrateUntilMs = 0L;
            s.tiltRollDeg = 0f;
            s.tiltPitchDeg = 0f;
            s.baseRoll = Float.NaN;
            s.basePitch = Float.NaN;
            s.gyroRoll = 0f;
            s.gyroPitch = 0f;
            s.lastGyroNs = 0L;
            s.height = null;
            s.heightZeroDone = false;
            if (s.continuous != null) s.continuous.reset();
            s.leftTiltGate.reset();
            stopSensors(s);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 3.177 (Tim): ring full screen, no decorations.
     * Ring open hides status + navigation bars
     * (immersive, transient swipe reveals); ring close
     * restores them. Guarded. Overlay-hosted rings
     * (no Activity window, 3.183 audit): view insets
     * controller + fullscreen layout flags on the
     * overlay window itself.
     */
    public static void setImmersive(View view,
                                    boolean on) {
        try {
            if (view == null) return;
            Context c = view.getContext();
            Activity activity = null;
            while (c instanceof ContextWrapper) {
                if (c instanceof Activity) {
                    activity = (Activity) c;
                    break;
                }
                c = ((ContextWrapper) c).getBaseContext();
            }
            if (activity == null) {
                setImmersiveOverlay(view, on);
                return;
            }
            Window window = activity.getWindow();
            if (window == null) return;
            if (on) {
                // 3.330: edge-to-edge even
                // when bars transiently show;
                // no black top/bottom strip.
                transparentBars(activity);
            }
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller =
                        window.getInsetsController();
                if (controller == null) return;
                if (on) {
                    controller.setSystemBarsBehavior(
                            WindowInsetsController
                            .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    controller.hide(WindowInsets.Type
                            .statusBars()
                            | WindowInsets.Type
                            .navigationBars());
                } else {
                    controller.show(WindowInsets.Type
                            .statusBars()
                            | WindowInsets.Type
                            .navigationBars());
                    // 3.283: bars come back
                    // transparent on the home host,
                    // never black.
                    if (shouldTransparentBars(activity
                            .getClass().getName())) {
                        transparentBars(activity);
                    }
                }
            } else {
                View decor = window.getDecorView();
                if (on) {
                    decor.setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
                } else {
                    decor.setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Overlay ring host: hide bars from the view. */
    private static void setImmersiveOverlay(View view,
                                            boolean on) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller =
                        view.getWindowInsetsController();
                if (controller != null) {
                    if (on) {
                        controller
                            .setSystemBarsBehavior(
                                WindowInsetsController
                                .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                        controller.hide(WindowInsets.Type
                                .statusBars()
                                | WindowInsets.Type
                                        .navigationBars());
                    } else {
                        controller.show(WindowInsets.Type
                                .statusBars()
                                | WindowInsets.Type
                                        .navigationBars());
                    }
                }
            }
            view.setSystemUiVisibility(on
                    ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    : View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            // Fullscreen flags on overlay window params.
            android.view.ViewGroup.LayoutParams lp =
                    view.getLayoutParams();
            if (lp instanceof android.view.WindowManager
                    .LayoutParams) {
                android.view.WindowManager.LayoutParams wp =
                        (android.view.WindowManager
                                .LayoutParams) lp;
                int bits = android.view.WindowManager
                        .LayoutParams.FLAG_FULLSCREEN
                        | android.view.WindowManager
                                .LayoutParams
                                .FLAG_LAYOUT_NO_LIMITS
                        | android.view.WindowManager
                                .LayoutParams
                                .FLAG_LAYOUT_IN_SCREEN;
                int next = on ? wp.flags | bits
                        : wp.flags & ~bits;
                if (next != wp.flags) {
                    wp.flags = next;
                    android.view.WindowManager wm =
                            (android.view.WindowManager)
                            view.getContext()
                            .getSystemService(
                                    Context
                                    .WINDOW_SERVICE);
                    if (wm != null && view.isAttachedToWindow()) {
                        wm.updateViewLayout(view, wp);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void startSensors(View view, State s) {
        stopSensors(s);
        Context c = view.getContext();
        // Preload messages in background (3.211,
        // Tim) so the folder ring opens instantly.
        try { MessageRingActivity.preload(c); }
        catch (Throwable ignored) {}
        boolean pressure = pressureEnabled(c);
        boolean tilt = gyroTiltEnabled(c);
        s.fusion = motionFusion(c);
        // 3.208: pitch proxy OFF on the main ring
        // too (messages got this in 3.200): it
        // pulls height toward zero whenever pitch
        // does not change during a raise,
        // attenuating depth below the enter
        // threshold. Baro+gyro+gravity only.
        s.height = heightFusion(c,
                effectiveDepthStepHpa(c),
                armRangeHpa(c), false);
        s.heightZeroDone = false;
        s.proxCm = Float.NaN;
        s.fusedDepth = 0f;
        if (!pressure && !tilt) {
            s.depthStepper = null;
            s.gate = null;
            s.continuous = null;
            s.driver = "off";
            lastStatus = "pressure zoom off (Settings)";
            return;
        }
        SensorManager manager = (SensorManager)
                c.getSystemService(Context.SENSOR_SERVICE);
        if (manager == null) {
            s.depthStepper = null;
            s.gate = null;
            s.continuous = null;
            s.driver = "none";
            lastStatus = "pressure zoom: no sensor service";
            return;
        }
        s.manager = manager;
        s.pressureSensor = pressure
                ? manager.getDefaultSensor(
                        Sensor.TYPE_PRESSURE) : null;
        s.proximitySensor = pressure
                ? manager.getDefaultSensor(
                        Sensor.TYPE_PROXIMITY) : null;
        // Accel also feeds fused motion (pitch)
        // when pressure depth is on (3.184).
        s.accelSensor = (tilt || pressure)
                ? manager.getDefaultSensor(
                        Sensor.TYPE_ACCELEROMETER) : null;
        // Gyro + gravity feed height fusion when
        // pressure depth is on, not only 3D tilt
        // (3.194, Tim).
        s.gyroSensor = (tilt || pressure)
                ? manager.getDefaultSensor(
                        Sensor.TYPE_GYROSCOPE) : null;
        s.gravitySensor = (tilt || pressure)
                ? manager.getDefaultSensor(
                        Sensor.TYPE_GRAVITY) : null;
        // 3.206: combine every sensor available for
        // accurate movement + hologram parallax.
        s.rotationSensor = manager.getDefaultSensor(
                Sensor.TYPE_ROTATION_VECTOR);
        if (s.rotationSensor == null) {
            s.rotationSensor = manager
                    .getDefaultSensor(Sensor
                            .TYPE_GAME_ROTATION_VECTOR);
        }
        s.magneticSensor = manager.getDefaultSensor(
                Sensor.TYPE_MAGNETIC_FIELD);
        s.lightSensor = manager.getDefaultSensor(
                Sensor.TYPE_LIGHT);
        s.linearAccelSensor = manager
                .getDefaultSensor(Sensor
                        .TYPE_LINEAR_ACCELERATION);
        s.baseHeadingDeg = Float.NaN;
        s.baseRoll = Float.NaN;
        s.basePitch = Float.NaN;
        s.gyroRoll = 0f;
        s.gyroPitch = 0f;
        s.lastGyroNs = 0L;
        s.gate = new PressureGate(pressureInverted(c),
                pressureSensitivity(c));
        s.continuous = new ContinuousPressure(
                pressureInverted(c),
                pressureSensitivity(c));
        applyCalibration(c, s.gate, s.continuous);
        // Depth zero captured now, at ring open only.
        // Pressure bands (3.305, Tim): calibrated
        // ground->head range split by 5; one step
        // = requiredDelta = 20% of range x
        // 100/sensitivity. Uncalibrated uses the
        // labelled default range estimate.
        float bandRange305 =
                effectiveRangeHpa305(c);
        int bandSens305 =
                pressureSensitivityPct305(c);
        float bandQuantum305 = 0f;
        float bandSigma305 = 0f;
        try {
            SharedPreferences bp =
                    c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            bandQuantum305 = bp.getFloat(
                    KEY_CAL_QUANTUM_HPA, 0f);
            bandSigma305 = bp.getFloat(
                    KEY_CAL_SIGMA_HPA, 0f);
        } catch (Throwable ignored) {
        }
        publishBandConfig305(bandRange305,
                bandSens305, bandQuantum305,
                bandSigma305);
        // 3.367 pressure step setting load.
        stepHpa367(c);
        // 3.362 exact live-scale endpoints.
        try {
            SharedPreferences lp =
                    c.getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            publishLiveScale362(
                    lp.getFloat(KEY_CAL_GROUND_HPA,
                            Float.NaN),
                    lp.getFloat(KEY_CAL_HEAD_HPA,
                            Float.NaN));
        } catch (Throwable ignored) {
        }
        s.depthStepper = new DepthStepper(
                requiredDeltaHpa305(c),
                pressureInverted(c));
        s.depthStepper.setBandModel305(
                bandRange305, bandSens305,
                bandQuantum305, bandSigma305);
        StartupGuard.breadcrumb(c,
                pressureBandsMarker305()
                + " calibrated="
                + pressureCalibrated305(c)
                + " rangeHpa=" + bandRange305
                + " bandHpa="
                + bandHpa305(bandRange305)
                + " sensitivityPct=" + bandSens305
                + " requiredDeltaHpa="
                + s.depthStepper.requiredDelta305()
                + " requiredPct="
                + s.depthStepper.enterPercent()
                + " backSustain="
                + DepthStepper.BACK_SUSTAIN_MS
                + " " + liveScaleMarker362()
                + " liveGround=" + liveGround362
                + " liveHead=" + liveHead362);
        if (!calibrated(c) && s.gate != null) {
            // Uncalibrated: default arm range;
            // select/back beyond it (3.183).
            s.gate.customThreshold =
                    armSelectThresholdHpa(
                            DEFAULT_ARM_RANGE_HPA)
                    / pressureSensitivity(c);
            s.gate.customRearm =
                    effectiveDepthStepHpa(c) * 0.35f;
        }
        s.pressureScale = 1f;
        s.proxGate = new ProximityGate();
        s.proximityNear = false;
        s.lastPressure = Float.NaN;
        boolean any = false;
        // 3.286: mark on BEFORE registering --
        // a throw mid-registration left
        // sensorsOn=false with live listeners
        // stopSensors then refused to drop.
        s.sensorsOn = true;
        if (!pressure) {
            s.driver = "gyro-tilt";
            lastStatus = "gyro 3D tilt on; pressure zoom off";
        } else if (s.pressureSensor != null) {
            // Fastest rate the sensor offers
            // (3.199): period = minDelay, no
            // batching hold-back.
            any |= PressureResolution.registerFastest(
                    manager, s, s.pressureSensor) >= 0;
        }
        if (s.proximitySensor != null) {
            any |= manager.registerListener(s,
                    s.proximitySensor,
                    SensorManager.SENSOR_DELAY_UI);
        }
        if (s.accelSensor != null) {
            any |= manager.registerListener(s,
                    s.accelSensor, pressure
                    ? SensorManager.SENSOR_DELAY_GAME
                    : SensorManager.SENSOR_DELAY_UI);
        }
        if (s.gyroSensor != null) {
            any |= manager.registerListener(s,
                    s.gyroSensor, pressure
                    ? SensorManager.SENSOR_DELAY_GAME
                    : SensorManager.SENSOR_DELAY_UI);
        }
        if (s.gravitySensor != null) {
            any |= manager.registerListener(s,
                    s.gravitySensor,
                    SensorManager.SENSOR_DELAY_GAME);
        }
        if (s.rotationSensor != null) {
            any |= manager.registerListener(s,
                    s.rotationSensor,
                    SensorManager.SENSOR_DELAY_GAME);
        }
        if (s.magneticSensor != null) {
            any |= manager.registerListener(s,
                    s.magneticSensor,
                    SensorManager.SENSOR_DELAY_UI);
        }
        if (s.lightSensor != null) {
            any |= manager.registerListener(s,
                    s.lightSensor,
                    SensorManager.SENSOR_DELAY_UI);
        }
        if (s.linearAccelSensor != null) {
            any |= manager.registerListener(s,
                    s.linearAccelSensor,
                    SensorManager.SENSOR_DELAY_GAME);
        }
        s.sensorsOn = any;
        if (!pressure) {
            s.driver = "gyro-tilt";
            lastStatus = "gyro 3D tilt on; pressure zoom off";
        } else if (s.pressureSensor != null) {
            s.driver = "pressure"
                    + (s.gravitySensor != null
                            ? "+gravity" : "")
                    + (s.gyroSensor != null
                            ? "+gyro" : "")
                    + (s.proximitySensor != null
                            ? "+proximity" : "")
                    + (s.rotationSensor != null
                            ? "+rotation" : "")
                    + (s.magneticSensor != null
                            ? "+magnetometer" : "")
                    + (s.lightSensor != null
                            ? "+light" : "")
                    + (s.linearAccelSensor != null
                            ? "+linear-accel" : "");
            lastStatus = "pressure zoom calibrating ("
                    + s.driver + ") — hold still 1s; "
                    + "scale 100%";
        } else if (s.proximitySensor != null) {
            s.driver = "proximity-only";
            lastStatus = "no pressure sensor — proximity-only"
                    + " zoom (near=select, far=back)";
        } else {
            s.driver = "none";
            lastStatus = "pressure zoom: no pressure or "
                    + "proximity sensor on this device";
        }
    }

    private static void stopSensors(State s) {
        try {
            if (s.manager != null) {
                // 3.286: unconditional -- partial
                // registration must still drop.
                s.manager.unregisterListener(s);
            }
        } catch (Throwable ignored) {
        }
        s.sensorsOn = false;
    }

    /** Coalesce sensor-burst redraw requests to
     *  at most one posted frame per vsync
     *  (3.283 smoothness). postInvalidateOn
     *  Animation already coalesces in the
     *  ViewRoot; the flag also stops repeated
     *  traversal scheduling from accel+rotation+
     *  pressure events landing in one frame. */
    private static void requestRingFrame283(
            State s, View view) {
        if (!shouldPostFrame283(s.framePosted283)) {
            return;
        }
        s.framePosted283 = true;
        try {
            android.view.Choreographer.getInstance()
                    .postFrameCallback(s.frameClear283);
        } catch (Throwable ignored) {
            s.framePosted283 = false;
        }
        view.postInvalidateOnAnimation();
    }

    private static void onSensor(State s, SensorEvent event) {
        View view = s.view;
        if (view == null || !boolField(view, "open")) return;
        int type = event.sensor.getType();
        if ((type == Sensor.TYPE_ROTATION_VECTOR
                || type == Sensor.TYPE_GAME_ROTATION_VECTOR)
                && event.values.length >= 3) {
            // OS-fused orientation (accel+gyro+mag):
            // most accurate pitch/roll available;
            // drives hologram parallax + perspective.
            try {
                float[] rot = s.rotScratch;
                float[] orient = s.orientScratch;
                SensorManager
                        .getRotationMatrixFromVector(
                                rot, event.values);
                SensorManager.getOrientation(rot,
                        orient);
                float pitch = (float) Math.toDegrees(
                        orient[1]);
                float roll = (float) Math.toDegrees(
                        orient[2]);
                s.headingDeg = (float) Math.toDegrees(
                        orient[0]);
                if (Float.isNaN(s.baseHeadingDeg)) {
                    s.baseHeadingDeg = s.headingDeg;
                }
                if (Float.isNaN(s.baseRoll)) {
                    s.baseRoll = roll;
                    s.basePitch = pitch;
                }
                s.lastPitchDeg = pitch;
                // parallaxOffset math inline into
                // scratch-free locals (3.283: was
                // 3 array allocations + an invalidate
                // per rotation-vector event).
                float parX = Math.max(-56f,
                        Math.min(56f,
                                -(roll - s.baseRoll)
                                        * 2.8f));
                float parY = Math.max(-40f,
                        Math.min(40f,
                                (pitch - s.basePitch)
                                        * 2.0f));
                float oldParX = s.holoParallaxX;
                float oldParY = s.holoParallaxY;
                // Delta-time EMA tau 55ms (was fixed
                // 0.25/event: faster at 120Hz events
                // than 60Hz, uneven steps).
                long parNow = SystemClock
                        .uptimeMillis();
                long parDt = s.lastParallaxMs == 0L
                        ? 16L : Math.max(1L, Math.min(
                                100L, parNow
                                        - s.lastParallaxMs));
                s.lastParallaxMs = parNow;
                float parF = smoothFactor(parDt, 55f);
                s.holoParallaxX += (parX
                        - s.holoParallaxX) * parF;
                s.holoParallaxY += (parY
                        - s.holoParallaxY) * parF;
                if (Math.abs(s.holoParallaxX - oldParX)
                                > 0.02f
                        || Math.abs(s.holoParallaxY
                                - oldParY) > 0.02f) {
                    requestRingFrame283(s, view);
                }
            } catch (Throwable ignored) {
            }
            return;
        }
        if (type == Sensor.TYPE_MAGNETIC_FIELD
                && event.values.length >= 3) {
            // Heading stability for parallax yaw;
            // magnitude disturbance = magnetic noise,
            // ignored beyond a gentle yaw offset.
            float mag = (float) Math.sqrt(
                    event.values[0] * event.values[0]
                    + event.values[1] * event.values[1]
                    + event.values[2] * event.values[2]);
            if (mag > 15f && mag < 90f
                    && !Float.isNaN(s.headingDeg)
                    && !Float.isNaN(s.baseHeadingDeg)) {
                float yaw = s.headingDeg
                        - s.baseHeadingDeg;
                while (yaw > 180f) yaw -= 360f;
                while (yaw < -180f) yaw += 360f;
                float target = Math.max(-18f,
                        Math.min(18f, -yaw * 0.5f));
                long magNow = SystemClock
                        .uptimeMillis();
                long magDt = s.lastParallaxMs == 0L
                        ? 16L : Math.max(1L, Math.min(
                                100L, magNow
                                        - s.lastParallaxMs));
                s.holoParallaxX += (target
                        - s.holoParallaxX)
                        * smoothFactor(magDt, 310f);
            }
            return;
        }
        if (type == Sensor.TYPE_LIGHT
                && event.values.length > 0) {
            s.ambientLux = event.values[0];
            return;
        }
        if (type == Sensor.TYPE_LINEAR_ACCELERATION
                && event.values.length >= 3) {
            // Pure motion (gravity removed): smooth
            // parallax during movement, settle at rest.
            float mag = (float) Math.sqrt(
                    event.values[0] * event.values[0]
                    + event.values[1] * event.values[1]
                    + event.values[2] * event.values[2]);
            if (mag < 0.15f) {
                long linNow = SystemClock
                        .uptimeMillis();
                long linDt = s.lastParallaxMs == 0L
                        ? 16L : Math.max(1L, Math.min(
                                100L, linNow
                                        - s.lastParallaxMs));
                float decay = (float) Math.exp(
                        -linDt / 190f);
                s.holoParallaxX *= decay;
                s.holoParallaxY *= decay;
            }
            return;
        }
        if (type == Sensor.TYPE_GRAVITY
                && event.values.length >= 3) {
            // Gravity up-vector (3.194): clean pitch/
            // roll, corrects gyro propagation.
            if (s.height != null) {
                s.height.onGravity(event.values[0],
                        event.values[1],
                        event.values[2],
                        SystemClock.uptimeMillis());
                if (!Float.isNaN(s.height.pitchDeg())) {
                    s.lastPitchDeg =
                            s.height.pitchDeg();
                }
            }
            return;
        }
        if (type == Sensor.TYPE_ACCELEROMETER
                && event.values.length >= 3) {
            if (s.height != null) {
                s.height.onAccel(event.values[0],
                        event.values[1],
                        event.values[2],
                        SystemClock.uptimeMillis());
            }
            float roll = rollDeg(event.values[0],
                    event.values[1], event.values[2]);
            float pitch = pitchDeg(event.values[0],
                    event.values[1], event.values[2]);
            // Gyro+gravity pitch/roll is faster and
            // cleaner than raw accel (3.194).
            if (s.height != null
                    && (s.height.sawGravity()
                            || s.height.sawGyro())
                    && !Float.isNaN(
                            s.height.pitchDeg())) {
                pitch = s.height.pitchDeg();
                roll = s.height.rollDeg();
            }
            s.lastPitchDeg = pitch;
            if (Float.isNaN(s.baseRoll)) {
                s.baseRoll = roll;
                s.basePitch = pitch;
            }
            long nowMs = SystemClock.uptimeMillis();
            float mag = (float) Math.sqrt(
                    event.values[0] * event.values[0]
                    + event.values[1] * event.values[1]
                    + event.values[2] * event.values[2]);
            float angleDelta = Float.isNaN(s.lastRawRoll)
                    ? 1f : Math.max(
                            Math.abs(roll - s.lastRawRoll),
                            Math.abs(pitch
                                    - s.lastRawPitch));
            s.lastRawRoll = roll;
            s.lastRawPitch = pitch;
            // 3.261 baseline waits for stop.
            noteBaselineMotion261(pitch, roll,
                    nowMs);
            // 3.294 Location tilt zoom (Tim:
            // left = closer, right = wider,
            // inside the Location circle
            // only). Roll is perspective-only
            // normally, so no rotation
            // conflict; up/down pitch still
            // rotates selection away via
            // TiltRing. Hands-off or
            // slide-touching both zoom.
            boolean locZoom294 =
                    locationZoomActive294(view);
            if (locZoom294) {
                LocationPin287.onRoll294(
                        view, roll);
            }
            // 3.235 (Tim): tilt all the way left
            // opens the selected app/item. Fed
            // before the stillness freeze (holding
            // extreme-left still must sustain).
            // Blocked while touching/loading/
            // keyboard (zoom pause), like depth
            // enter; normal perspective tilt is
            // far below the gate threshold.
            if (boolField(view, "fingerDown")
                    || boolField(view, "itemsLoading")
                    || intField(view, "parent",
                            -1)
                            == CameraMenu294
                                    .PARENT
                    || intField(view, "parent",
                            -1)
                            == LocationMenu305
                                    .PARENT
                    || zoomPausedNow(view, s, nowMs)
                    || locZoom294) {
                // 3.305 (Tim correction):
                // extreme-left tilt NEVER
                // opens Maps from Location
                // main selection or submenu
                // -- only tapping the map
                // does. Tilt is zoom-only
                // while Location is active.
                s.leftTiltGate.clearCandidate();
            } else if (s.leftTiltGate.onSample(
                    roll, nowMs)) {
                StartupGuard.breadcrumb(
                        view.getContext(),
                        "left-tilt-open-3.235 roll="
                                + roll + " parent="
                                + intField(view,
                                        "parent", -1));
                view.post(new Runnable() {
                    @Override
                    public void run() {
                        selectFront(view);
                    }
                });
            }
            boolean still = s.stillness.onSample(
                    Math.abs(mag - 9.81f), angleDelta,
                    nowMs);
            if (still && !s.animating) {
                // Freeze tilt output at rest (3.185),
                // delta-time decay tau 45ms (was
                // fixed 0.7/event).
                long stillDt = s.lastAccelMs == 0L
                        ? 16L : Math.max(1L, Math.min(
                                100L, nowMs
                                        - s.lastAccelMs));
                float freeze = (float) Math.exp(
                        -stillDt / 45f);
                s.gyroRoll *= freeze;
                s.gyroPitch *= freeze;
                s.lastAccelMs = nowMs;
                return;
            }
            // 3.283: deadzone cached at ring open
            // (was prefs read + calibrate alloc per
            // accelerometer event).
            float dz = Math.max(1.5f,
                    Float.isNaN(s.tiltDeadzoneCached)
                            ? tiltDeadzone(
                                    view.getContext())
                            : s.tiltDeadzoneCached);
            float rollDelta = (roll - s.baseRoll
                    + s.gyroRoll)
                    * MotionDebug.get(
                            "perspectivePct")
                    / 100f;
            if (Math.abs(rollDelta) < dz) rollDelta = 0f;
            // 3.205 (Tim): pitch (up/down) rotates
            // the wheel via TiltRing; it must not
            // change perspective. Only roll (left/
            // right) drives perspective here. Pitch
            // still feeds height/motion fusion above.
            // perspectiveAngles(rollDelta,..,1)[0]
            // inline: no float[] per accel event.
            float targetRoll = Math.max(
                    -MAX_PERSPECTIVE_DEG,
                    Math.min(MAX_PERSPECTIVE_DEG,
                            rollDelta * 1.15f));
            float targetPitch = 0f;
            long dtMs = s.lastAccelMs == 0 ? 16L
                    : Math.max(1L, Math.min(100L,
                            nowMs - s.lastAccelMs));
            s.lastAccelMs = nowMs;
            float f = smoothFactor(dtMs, 180f);
            float oldRoll = s.tiltRollDeg;
            float oldPitch = s.tiltPitchDeg;
            s.tiltRollDeg += (targetRoll - s.tiltRollDeg) * f;
            s.tiltPitchDeg += (targetPitch
                    - s.tiltPitchDeg) * f;
            if (Math.abs(s.tiltRollDeg - oldRoll) < 0.05f
                    && Math.abs(s.tiltPitchDeg - oldPitch)
                            < 0.05f
                    && !s.animating) {
                float gyroDecay = (float) Math.exp(
                        -dtMs / 190f);
                s.gyroRoll *= gyroDecay;
                s.gyroPitch *= gyroDecay;
                return;
            }
            // Gyro contribution decays into accel
            // truth, delta-time tau 190ms (was
            // fixed 0.92/event).
            float gyroDecay2 = (float) Math.exp(
                    -dtMs / 190f);
            s.gyroRoll *= gyroDecay2;
            s.gyroPitch *= gyroDecay2;
            requestRingFrame283(s, view);
            return;
        }
        if (type == Sensor.TYPE_GYROSCOPE
                && event.values.length >= 3) {
            if (s.height != null) {
                s.height.onGyro(event.values[0],
                        event.values[1],
                        event.values[2],
                        SystemClock.uptimeMillis());
            }
            long ns = event.timestamp;
            if (s.lastGyroNs > 0 && ns > s.lastGyroNs) {
                float dt = (ns - s.lastGyroNs) / 1e9f;
                if (dt > 0f && dt < 0.5f) {
                    // rad/s around y = tilt left/right,
                    // around x = pitch; integrate, decayed
                    // by accelerometer fusion above.
                    s.gyroRoll += (float) Math.toDegrees(
                            gyroDeadzone(event.values[1])
                                    * dt) * 0.35f;
                    // Gyro X (pitch) rotates the
                    // wheel, not perspective (3.205);
                    // height fusion already took it.
                    s.gyroRoll = Math.max(-20f,
                            Math.min(20f, s.gyroRoll));
                    s.gyroPitch = Math.max(-20f,
                            Math.min(20f, s.gyroPitch));
                }
            }
            s.lastGyroNs = ns;
            return;
        }
        // 3.184: finger-down / items-loading must NOT
        // starve zero capture (ring often opens under
        // a finger); feed samples, suppress actions.
        long now = SystemClock.uptimeMillis();
        // 3.223: touch/keyboard pause also
        // blocks depth enter/back actions.
        // 3.241 false-enter fix: touches on
        // the debug panel never reach the ring
        // view, so fingerDown never blocked
        // pressure enter while dragging
        // sliders. Panel expanded / just
        // touched blocks enter/back here.
        boolean touchBlocked =
                boolField(view, "fingerDown")
                || boolField(view, "itemsLoading")
                || !MotionDebug.flag(
                        "pressureEnter")
                || zoomPausedNow(view, s, now);
        int action = 0;
        // Recalibration window (~600ms after navigation /
        // ring open): no select/back, pressure scale = 1.
        boolean calibrating = isCalibrating(
                s.calibrateUntilMs, now);
        if (event.sensor.getType() == Sensor.TYPE_PROXIMITY
                && event.values.length > 0) {
            float max = event.sensor.getMaximumRange();
            s.proxCm = event.values[0];
            s.proximityNear = event.values[0]
                    < Math.min(5f, max * 0.5f + 0.1f);
            if (s.pressureSensor == null) {
                // Don't feed the prox gate while
                // calibrating, so a near/far transition
                // in the window is not consumed.
                action = calibrating || touchBlocked
                        || s.proxGate == null ? 0
                        : s.proxGate.onSample(
                                s.proximityNear, now);
                lastStatus = calibrating
                        ? "proximity-only zoom: recalibrating"
                        : "proximity-only zoom: "
                                + (s.proximityNear
                                        ? "near" : "far");
            }
        } else if (event.sensor.getType()
                == Sensor.TYPE_PRESSURE
                && event.values.length > 0) {
            s.lastPressure = event.values[0];
            // Feed during the window so both baselines
            // rebuild at current pressure, but suppress
            // any action and hold the scale at 1.
            action = s.gate == null ? 0
                    : s.gate.onSample(s.lastPressure,
                            s.proximityNear, now);
            if (calibrating || touchBlocked) action = 0;
            if (s.continuous != null) {
                s.pressureScale = s.continuous.onSample(
                        s.lastPressure, now);
            }
            if (calibrating || (s.depthStepper != null
                    && s.depthStepper.zeroing())) {
                s.pressureScale = 1f;
            }
            // Menu-depth steps (3.183): pull closer
            // enters, push back exits, per ~5in step.
            // Depth stepper owns select/back when a
            // pressure sensor exists; gate action is
            // suppressed so it cannot double-fire.
            float depthFloat = 0f;
            int depthStep = 0;
            if (s.height != null) {
                s.height.onPressure(s.lastPressure,
                        now);
            }
            if (s.depthStepper != null) {
                boolean wasZeroing =
                        s.depthStepper.zeroing();
                // 3.210 ROOT CAUSE (Tim: ring gets
                // bigger bringing it closer but does
                // not enter): onSample() decided on
                // pressure depth, then onFusedSample()
                // decided again on lagging fused
                // depth through the SAME candidate
                // state -- fused below threshold
                // cleared the candidate every sample,
                // so sustain never accumulated and
                // enter never fired while zoom grew.
                // Feed pressure only; decide ONCE on
                // decisionDepth(pressure, fused).
                int dAction = 0;
                s.depthStepper.feedPressure(
                        s.lastPressure, now);
                depthFloat = s.depthStepper.depthFloat();
                if (wasZeroing
                        && !s.depthStepper.zeroing()
                        && s.height != null) {
                    // Midpoint capture landed: anchor
                    // fusion exactly there, height 0.
                    s.height.resetMidpoint();
                    s.height.setMidpointPressure(
                            s.depthStepper.zeroValue());
                    s.heightZeroDone = true;
                }
                // Height fusion (3.194): barometer +
                // gravity + gyro vertical estimate is
                // the primary depth; proximity blends
                // weakly via MotionFusion (pitch is
                // inside the height filter now).
                if (!s.depthStepper.zeroing()
                        && (calibrating
                                || touchBlocked)) {
                    // Blocked (3.210): suppress the
                    // action but do NOT re-anchor at
                    // the pulled position (holdAt every
                    // blocked sample meant a pull held
                    // with finger down needed another
                    // +10% after release). Keep depth
                    // for zoom preview; clear only the
                    // sustain candidate so it fires
                    // shortly after the block clears.
                    s.depthStepper.clearCandidate();
                    depthFloat = decisionDepth(
                            depthFloat,
                            s.height == null ? depthFloat
                                    : s.height
                                            .depthSteps());
                    s.fusedDepth = depthFloat;
                } else if (!s.depthStepper.zeroing()) {
                    // 3.208 ROOT CAUSE (Tim: still not
                    // entering/backing): the proximity
                    // blend pinned fused depth far
                    // negative. stepsPerRange is now
                    // armRange/step = ~266 steps at
                    // scale 5000, so a far proximity
                    // reading contributed
                    // (0-0.5)*266*wProx, dragging
                    // fused depth to about -27 steps:
                    // enter unreachable, one phantom
                    // back fired, stepper disarmed
                    // (rearm needs |depth|<=0.35,
                    // never true), every later pull
                    // ignored. Messages removed this
                    // blend in 3.200; main ring now
                    // matches: pressure-anchored
                    // fused height only, no prox.
                    float fused = s.height == null
                            ? depthFloat
                            : s.height.depthSteps();
                    // ONE decision per sample on the
                    // faster same-sign signal (3.210).
                    float decision = decisionDepth(
                            depthFloat, fused);
                    s.fusedDepth = decision;
                    dAction = s.depthStepper
                            .onFusedSample(decision, now);
                    // Drift-anchored depth (3.199):
                    // preview/history use the same
                    // anchored value as actions.
                    depthFloat = s.depthStepper
                            .effectiveDepth();
                    s.fusedDepth = depthFloat;
                }
                depthStep = s.depthStepper.currentStep();
                s.diagSamples++;
                if (s.diagFirstSampleMs == 0) {
                    s.diagFirstSampleMs = now;
                }
                s.diagLastSampleMs = now;
                s.diagDepth = depthFloat;
                s.diagTouchBlocked = touchBlocked;
                s.diagCalibrating = calibrating;
                s.diagState = s.depthStepper.zeroing()
                        ? "zeroing baseline"
                        : calibrating
                        ? "recalibrating window"
                        : touchBlocked
                        ? "blocked: finger/items"
                        : !s.depthStepper.armed()
                        ? "disarmed (return to centre)"
                        : depthFloat >= s.depthStepper
                                .enterAt()
                        ? "past ENTER, sustaining"
                        : depthFloat <= -s.depthStepper
                                .backAt()
                        ? "past BACK, sustaining"
                        : "armed, waiting for pull/push";
                if (dAction != 0 && !touchBlocked) {
                    action = dAction;
                } else if (!calibrating) action = 0;
                if (!s.zeroBreadcrumbDone
                        && !s.depthStepper.zeroing()) {
                    s.zeroBreadcrumbDone = true;
                    StartupGuard.breadcrumb(
                            view.getContext(),
                            "pressure-midpoint-3.193"
                                    + " captured "
                            + String.format(
                                    java.util.Locale.US,
                                    "%.3f hPa samples=%d",
                                    s.depthStepper
                                            .zeroValue(),
                                    s.depthStepper
                                            .zeroSamples()));
                }
            }
            // 3.187: continuous zoom preview between
            // 0.01 hPa depth steps (grow toward enter,
            // shrink toward back), replacing the
            // generic continuous scale while depth
            // stepping is live.
            if (s.depthStepper != null
                    && !s.depthStepper.zeroing()
                    && !calibrating) {
                // Stillness freeze (3.193): at rest
                // the preview holds its last depth
                // instead of bouncing with noise.
                if (s.stillness.still()
                        && Math.abs(depthFloat
                                - s.lastDepthFloat)
                                < Math.max(0.15f, 0.02f
                                        * s.depthStepper
                                                .enterAt())) {
                    depthFloat = s.lastDepthFloat;
                } else {
                    s.lastDepthFloat = depthFloat;
                }
                // Continuous zoom preview from the
                // 50% midpoint (3.193): grows toward
                // forward, shrinks toward back.
                s.pressureScale = depthPreviewScale(
                        depthFloat, 0,
                        s.depthStepper.enterAt(),
                        s.depthStepper.backAt());
            }
            // 3.283 smoothness: diagnostic string
            // formatting throttled to 4Hz (was two
            // String.format calls per pressure
            // sample on the sensor path).
            if (shouldFormatStatus283(now,
                    s.lastStatusFormatMs)) {
                s.lastStatusFormatMs = now;
            lastStatus = "pressure zoom (" + s.driver + ") "
                    + String.format(java.util.Locale.US,
                            "%.3f hPa, delta %+.3f, "
                            + "ring scale %.1f%% "
                            + "(target %.1f%%), "
                            + "depth %+.2f steps, "
                            + "at %.0f%% (baseline "
                            + "%.0f%% level %d, "
                            + "relative %d)",
                            s.lastPressure,
                            s.continuous == null ? 0f
                                    : s.continuous.delta(),
                            s.pressureScale * 100f,
                            (s.continuous == null ? 1f
                                    : s.continuous
                                            .targetScale())
                                    * 100f,
                            depthFloat,
                            s.depthStepper == null ? 50f
                                    : s.depthStepper
                                            .fraction()
                                            * 100f,
                            baselineFractionForLevel(
                                    s.submenuLevel)
                                    * 100f,
                            s.submenuLevel, depthStep)
                    + (s.height == null ? ""
                            : String.format(
                                    java.util.Locale.US,
                                    ", height %+.3fm"
                                    + " vel %+.2fm/s %s%s",
                                    s.height.heightM(),
                                    s.height
                                            .velocityMps(),
                                    s.height.driver(),
                                    s.height.still()
                                            ? " still"
                                            : ""))
                    + (calibrating || s.gate == null
                            || !s.gate.calibrated(now)
                            ? ", calibrating" : "")
                    + ", baseline "
                    + (s.depthStepper == null ? 0
                            : s.depthStepper
                                    .positionPct305())
                    + "% level " + s.submenuLevel
                    + ", " + DepthSensors348
                            .diagnostics(view.getContext())
                    + " " + pressureStepMarker366()
                    + " " + pressureStepMarker369()
                    + " stepHpa=" + liveStep367
                    + " median3 anchorPerLevel"
                    + " median5 anchorRoad="
                    + (s.depthStepper == null
                            ? ""
                            : s.depthStepper
                                    .anchorRoad369)
                    + " anchor="
                    + (s.depthStepper == null
                            ? Float.NaN
                            : s.depthStepper
                                    .anchor366())
                    + " current="
                    + (s.depthStepper == null
                            ? Float.NaN
                            : s.depthStepper
                                    .current366())
                    + " delta="
                    + (s.depthStepper == null
                            ? Float.NaN
                            : s.depthStepper
                                    .deltaHpa366())
                    + " level="
                    + (s.depthStepper == null
                            ? -1
                            : s.depthStepper
                                    .level366())
                    + " target="
                    + (s.depthStepper == null
                            ? -1
                            : s.depthStepper
                                    .target366())
                    + " "
                    + liveScaleMarker362()
                    + " livePct="
                    + (s.depthStepper == null
                            ? Float.NaN
                            : s.depthStepper
                                    .livePercent362())
                    + " nextEnter="
                    + enterThreshold362(
                            s.submenuLevel)
                    + " " + directPressureMarker364()
                    + " directPct="
                    + (s.depthStepper == null
                            ? Float.NaN
                            : s.depthStepper
                                    .directPct364())
                    + " directTarget="
                    + (s.depthStepper == null
                            ? -1
                            : s.depthStepper
                                    .directTarget364());
            }
            // Sensor thread -> UI thread redraw, only
            // on material change (3.185 anti-bounce:
            // rest noise must not redraw/move ring).
            if (action != 0
                    || Math.abs(s.pressureScale
                            - s.displayScale) > 0.004f
                    || (s.depthStepper != null
                            && s.depthStepper.zeroing())) {
                // displayScale eases in beforeDraw
                // (3.193); do not snap it here.
                requestRingFrame283(s, view);
            }
        }
        if (calibrating || touchBlocked) action = 0;
        // Sensor callbacks are not guaranteed to arrive
        // on the UI thread; ring navigation must run
        // there or it can throw CalledFromWrongThread.
        if (action != 0) {
            s.diagLastAction = (action == 1
                    ? "ENTER " : "BACK ")
                    + new java.text.SimpleDateFormat(
                            "HH:mm:ss",
                            java.util.Locale.US)
                            .format(new java.util.Date());
            StartupGuard.breadcrumb(view.getContext(),
                    "depth-action-3.211 "
                    + s.diagLastAction
                    + " parent="
                    + intField(view, "parent", -1));
        }
        if (action == 1) {
            view.post(new Runnable() {
                @Override
                public void run() {
                    selectFront(view);
                }
            });
        } else if (action == -1) {
            view.post(new Runnable() {
                @Override
                public void run() {
                    // Back one menu level; at top level
                    // there is nowhere to go back to.
                    if (intField(view, "parent", -1) >= 0
                            || boolField(view,
                                    "inspectorMode")
                            || intField(view,
                                    "optionsParent", -1)
                                    >= 0) {
                        // goBack hook re-captures the
                        // 50% midpoint (3.193).
                        goBack(view);
                    } else {
                        // 3.374 (Tim): lowering in
                        // the main ring returns
                        // home -- close ring via
                        // host closer (search/
                        // keyboard gone), home
                        // scene page in Main host.
                        StartupGuard.breadcrumb(
                                view.getContext(),
                                "main-ring-lower-home"
                                        + "-3.374");
                        try {
                            android.content.Context
                                    ctx374 = view
                                            .getContext();
                            if (ctx374 instanceof
                                    android.app
                                            .Activity) {
                                java.lang.reflect.Field
                                        pf = ctx374
                                                .getClass()
                                                .getDeclaredField(
                                                        "pager");
                                pf.setAccessible(true);
                                Object pager374 =
                                        pf.get(ctx374);
                                if (pager374 != null) {
                                    pager374.getClass()
                                            .getMethod(
                                                    "goToPage",
                                                    int.class,
                                                    boolean.class)
                                            .invoke(
                                                    pager374,
                                                    1, true);
                                }
                            }
                        } catch (Throwable ignored) {
                        }
                        closeRingHost290(view);
                    }
                }
            });
        }
    }

    private static float currentPitch(State s) {
        return s.lastPitchDeg;
    }

    private static void selectFront(View view) {
        try {
            StartupGuard.breadcrumb(view.getContext(),
                    "depth-select-3.210 dispatch"
                    + " parent="
                    + intField(view, "parent", -1));
            int parent = intField(view, "parent", -1);
            Method front = view.getClass()
                    .getDeclaredMethod("frontIndex");
            front.setAccessible(true);
            Object r = front.invoke(view);
            int idx = r instanceof Number
                    ? ((Number) r).intValue() : -1;
            if (idx < 0) return;
            // Home item on main ring dismisses; pressure
            // select must not close the ring by accident.
            if (parent < 0 && idx == 0) {
                // Front is Home: entering is a no-op,
                // so re-centre/rearm instead of leaving
                // the stepper disarmed (3.206).
                recalibratePressure(view);
                return;
            }
            Method m = view.getClass()
                    .getDeclaredMethod("selectFrontItem");
            m.setAccessible(true);
            Object res = m.invoke(view);
            StartupGuard.breadcrumb(view.getContext(),
                    "depth-select-3.210 front=" + idx
                    + " parent=" + parent
                    + " result=" + res);
        } catch (Throwable t) {
            // 3.210: dispatch failure must be visible
            // in Rescue, not silently swallowed.
            try {
                StartupGuard.breadcrumb(
                        view.getContext(),
                        "depth-select-3.210 FAILED "
                        + t);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void goBack(View view) {
        try {
            Method m = view.getClass()
                    .getMethod("goBack");
            m.invoke(view);
        } catch (Throwable ignored) {
        }
    }

    // ---- settings rows (called from RingScaleSettings) ----

    public static void addSettingsRows(
            final Activity activity, LinearLayout card) {
        addSettingsRows(activity, card, false);
    }

    /**
     * contained=true (Finder Settings tab, 3.198):
     * no button that leaves Finder (calibration is
     * an external activity, so it is omitted there).
     */
    public static void addSettingsRows(
            final Activity activity, LinearLayout card,
            boolean contained) {
        if (activity == null || card == null) return;
        try {
            // 3.205 (Tim): settings reworked, no
            // duplicate ring rotation / zoom settings.
            // One rotation group (the original "Tilt
            // to rotate ring" switch directly above in
            // Settings is the toggle; the contained
            // Finder pane gets the same toggle here),
            // one zoom group (size + animation), one
            // pressure group (depth + sensitivity),
            // calibration, then the singletons. Gone:
            // Gyro 3D tilt checkbox (left/right
            // perspective is inherent), Menu zoom step
            // slider (pressure sensitivity +
            // calibration govern the step), separate
            // Ring menu size / Ring zoom amount rows.
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(24, 16, 24, 16);

            TextView title = new TextView(activity);
            title.setText("Ring");
            title.setTextSize(16f);
            title.setTextColor(0xFFFFFFFF);
            row.addView(title);

            final TextView summary = new TextView(activity);
            summary.setTextSize(13f);
            summary.setTextColor(0xFFFFFFFF);
            row.addView(summary);

            // 3.206 (Tim): NO pressure or rotation
            // settings here. Calibration is the only
            // control for rotation (calibrated tilt
            // range, one turn) and depth (ground 0%
            // -> head 100%, 100 steps / 5 rings,
            // sensitivity 5000 internal).

            // ---- zoom (one group) ----
            final TextView sizeLabel = new TextView(activity);
            sizeLabel.setTextSize(13f);
            sizeLabel.setTextColor(0xFFFFFFFF);
            row.addView(sizeLabel);
            final SeekBar size = new SeekBar(activity);
            size.setMax((RingScale.MAX_PERCENT
                    - RingScale.MIN_PERCENT)
                    / RingScale.STEP_PERCENT);
            size.setProgress((RingScale.percent(activity)
                    - RingScale.MIN_PERCENT)
                    / RingScale.STEP_PERCENT);
            row.addView(size);
            sizeLabel.setText(ringZoomSummaryText(
                    activity));
            size.setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(
                                SeekBar bar, int progress,
                                boolean fromUser) {
                            if (!fromUser) return;
                            RingScale.setPercent(activity,
                                    RingScale.MIN_PERCENT
                                    + progress
                                    * RingScale.STEP_PERCENT);
                            sizeLabel.setText(
                                    ringZoomSummaryText(
                                            activity));
                        }
                        @Override
                        public void onStartTrackingTouch(
                                SeekBar bar) {}
                        @Override
                        public void onStopTrackingTouch(
                                SeekBar bar) {}
                    });

            final CheckBox anim = new CheckBox(activity);
            anim.setText("Zoom animation: submenu "
                    + "zooms in from the chosen icon, "
                    + "back zooms out (on by default)");
            anim.setChecked(animationEnabled(activity));
            anim.setTextColor(0xFFFFFFFF);
            row.addView(anim);
            anim.setOnCheckedChangeListener(
                    (b, checked) -> {
                        putBool(activity, KEY_ANIMATION,
                                checked);
                        updateSummary(activity, summary);
                    });

            final TextView zoomLabel = new TextView(activity);
            zoomLabel.setTextSize(13f);
            zoomLabel.setTextColor(0xFFFFFFFF);
            row.addView(zoomLabel);
            final SeekBar zoomAmt = new SeekBar(activity);
            zoomAmt.setMax(ZOOM_AMOUNT_MAX_PERCENT
                    - ZOOM_AMOUNT_MIN_PERCENT);
            zoomAmt.setProgress(Math.round(
                    zoomAmount(activity) * 100f)
                    - ZOOM_AMOUNT_MIN_PERCENT);
            row.addView(zoomAmt);
            zoomLabel.setText(zoomAmountSummaryText(
                    Math.round(zoomAmount(activity)
                            * 100f)));
            zoomAmt.setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(
                                SeekBar bar, int progress,
                                boolean fromUser) {
                            int pct = progress
                                    + ZOOM_AMOUNT_MIN_PERCENT;
                            zoomLabel.setText(
                                    zoomAmountSummaryText(
                                            pct));
                            if (fromUser) {
                                putInt(activity,
                                        KEY_ZOOM_AMOUNT,
                                        pct);
                            }
                        }
                        @Override
                        public void onStartTrackingTouch(
                                SeekBar bar) {}
                        @Override
                        public void onStopTrackingTouch(
                                SeekBar bar) {}
                    });

            // ---- tilt range + rotation
            // sensitivity (3.212, Tim) ----
            final TextView tiltRangeLabel =
                    new TextView(activity);
            tiltRangeLabel.setTextSize(13f);
            tiltRangeLabel.setTextColor(0xFFFFFFFF);
            row.addView(tiltRangeLabel);
            final SeekBar tiltRange =
                    new SeekBar(activity);
            tiltRange.setMax((TILT_RANGE_MAX_DEG
                    - TILT_RANGE_MIN_DEG) / 5);
            tiltRange.setProgress((tiltRangeDeg(
                    activity) - TILT_RANGE_MIN_DEG)
                    / 5);
            row.addView(tiltRange);
            tiltRangeLabel.setText("Tilt range: "
                    + tiltRangeDeg(activity)
                    + "\u00B0 (smaller = less tilt "
                    + "to rotate)");
            tiltRange.setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(
                                SeekBar bar, int progress,
                                boolean fromUser) {
                            int deg = TILT_RANGE_MIN_DEG
                                    + progress * 5;
                            tiltRangeLabel.setText(
                                    "Tilt range: " + deg
                                    + "\u00B0 (smaller = "
                                    + "less tilt to "
                                    + "rotate)");
                            if (fromUser) {
                                putInt(activity,
                                        KEY_TILT_RANGE_DEG,
                                        deg);
                            }
                        }
                        @Override
                        public void onStartTrackingTouch(
                                SeekBar bar) {}
                        @Override
                        public void onStopTrackingTouch(
                                SeekBar bar) {}
                    });
            final TextView rotSensLabel =
                    new TextView(activity);
            rotSensLabel.setTextSize(13f);
            rotSensLabel.setTextColor(0xFFFFFFFF);
            row.addView(rotSensLabel);
            final SeekBar rotSens =
                    new SeekBar(activity);
            rotSens.setMax((ROTATION_SENS_MAX
                    - ROTATION_SENS_MIN) / 25);
            rotSens.setProgress(
                    (rotationSensitivityPct(activity)
                            - ROTATION_SENS_MIN) / 25);
            row.addView(rotSens);
            rotSensLabel.setText(
                    "Rotation sensitivity: "
                    + rotationSensitivityPct(activity)
                    + "%");
            rotSens.setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(
                                SeekBar bar, int progress,
                                boolean fromUser) {
                            int pct = ROTATION_SENS_MIN
                                    + progress * 25;
                            rotSensLabel.setText(
                                    "Rotation sensitivity: "
                                    + pct + "%");
                            if (fromUser) {
                                putInt(activity,
                                        KEY_ROTATION_SENSITIVITY,
                                        pct);
                            }
                        }
                        @Override
                        public void onStartTrackingTouch(
                                SeekBar bar) {}
                        @Override
                        public void onStopTrackingTouch(
                                SeekBar bar) {}
                    });

            // ---- calibration ----
            // 3.241 (Tim: calibration
            // disappeared): always show it,
            // contained Finder pane included.
            if (true) {
                final Button calBtn = new Button(activity);
                calBtn.setText(calibrated(activity)
                        ? "Recalibrate pressure / tilt"
                        : "Calibrate pressure / tilt "
                                + "(setup)");
                row.addView(calBtn);
                calBtn.setOnClickListener(v -> {
                    try {
                        activity.startActivity(new Intent(
                                activity,
                                CalibrationActivity.class));
                    } catch (Throwable ignored) {
                    }
                });
            }

            // ---- singletons (not duplicates) ----
            final CheckBox hapticsBox =
                    new CheckBox(activity);
            hapticsBox.setText("Ring haptic feedback "
                    + "(off by default)");
            hapticsBox.setChecked(hapticsEnabled(activity));
            hapticsBox.setTextColor(0xFFFFFFFF);
            row.addView(hapticsBox);
            hapticsBox.setOnCheckedChangeListener(
                    (b, checked) -> putBool(activity,
                            KEY_HAPTICS, checked));
            final CheckBox msgRingBox =
                    new CheckBox(activity);
            msgRingBox.setText("Messages in ring view "
                    + "(on by default; off = Finder "
                    + "folders)");
            msgRingBox.setChecked(activity
                    .getSharedPreferences(PREFS, 0)
                    .getBoolean("message_ring_3d", true));
            msgRingBox.setTextColor(0xFFFFFFFF);
            row.addView(msgRingBox);
            msgRingBox.setOnCheckedChangeListener(
                    (b, checked) -> putBool(activity,
                            "message_ring_3d", checked));

            card.addView(row);
            updateSummary(activity, summary);
            StartupGuard.breadcrumb(activity,
                    "ring-settings-3.212 contained="
                    + contained);
        } catch (Throwable ignored) {
        }
    }

    private static void putInt(Context c, String key,
                               int value) {
        try {
            c.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE).edit()
                    .putInt(key, value).apply();
        } catch (Throwable ignored) {
        }
    }


    private static String ringZoomSummaryText(
            Context c) {
        int chosen = RingScale.percent(c);
        int effective = RingScale.effectivePercentHere(c);
        if (chosen > 130) {
            return "Ring zoom: " + chosen
                    + "% oversize · only about 3-4 "
                    + "large icons visible at a time "
                    + "(500% max)";
        }
        if (effective < chosen) {
            return "Ring zoom: " + chosen
                    + "% chosen · " + effective
                    + "% effective on this screen "
                    + "(auto-fit)";
        }
        return "Ring zoom: " + chosen + "%";
    }

    private static String zoomAmountSummaryText(
            int pct) {
        return "Zoom animation depth: " + pct
                + "% (100% default)";
    }


    /** Log slider: progress 0..1000 -> 100..10000. */
    public static int progressToSensitivityX(
            int progress) {
        int p = Math.max(0, Math.min(1000, progress));
        double x = SENSITIVITY_X_MIN
                * Math.pow(10.0, p / 500.0);
        // 100 * 10^(p/500): p=500 -> 1000, p=1000
        // -> 10000.
        return clampSensitivityX((int) Math.round(x));
    }

    /** Inverse of progressToSensitivityX. Pure. */
    public static int sensitivityXToProgress(int x) {
        double ratio = clampSensitivityX(x)
                / (double) SENSITIVITY_X_MIN;
        int p = (int) Math.round(
                500.0 * Math.log10(ratio));
        return Math.max(0, Math.min(1000, p));
    }


    private static void updateSummary(Activity activity,
                                      TextView summary) {
        SensorManager manager = (SensorManager) activity
                .getSystemService(Context.SENSOR_SERVICE);
        boolean hasPressure = manager != null
                && manager.getDefaultSensor(
                        Sensor.TYPE_PRESSURE) != null;
        summary.setText("Tilt up/down rotates the "
                + "ring; tilt left/right changes "
                + "perspective. Pull closer enters, "
                + "push away goes back. Pressure: "
                + (hasPressure ? "sensor found"
                        : "no pressure sensor found")
                + ". Status: " + lastStatus);
    }
}
