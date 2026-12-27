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
    /** Ignore launch-motion sensors for this long. */
    static final long WATCH_ARM_DELAY_MS = 2000L;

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
                            "app"));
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
        public final float stepHpa;
        long firstMs = -1;
        long captureStartMs = -1;
        float basePressure = Float.NaN;
        float smoothPressure = Float.NaN;
        float captureMin = Float.NaN;
        float captureMax = Float.NaN;
        long risenSince = -1;
        long lastMs = -1;
        boolean armed;
        boolean fired;
        long calibratedAtMs = -1;

        public PressureReturnGate(float stepHpa) {
            this.stepHpa = Float.isFinite(stepHpa)
                    && stepHpa > 0f ? stepHpa
                    : RETURN_STEP_HPA;
        }

        public boolean calibrated(long nowMs) {
            return firstMs >= 0
                    && nowMs - firstMs >= CALIBRATE_MS
                    && !Float.isNaN(basePressure);
        }

        public boolean risen() {
            return !Float.isNaN(basePressure)
                    && !Float.isNaN(smoothPressure)
                    && smoothPressure - basePressure
                            >= stepHpa;
        }

        public boolean onSample(float hpa, long nowMs) {
            if (fired) return false;
            if (firstMs < 0) {
                firstMs = nowMs;
                captureStartMs = nowMs;
            }
            // Time-based smoothing (3.199): pressure
            // now arrives at the sensor's fastest
            // rate, so per-sample factors would
            // change meaning with sample rate.
            long dt = lastMs < 0 ? 20L
                    : Math.max(1L, Math.min(250L,
                            nowMs - lastMs));
            lastMs = nowMs;
            if (Float.isFinite(hpa) && hpa > 300f
                    && hpa < 1200f) {
                smoothPressure = Float.isNaN(smoothPressure)
                        ? hpa
                        : smoothPressure
                                + (hpa - smoothPressure)
                                        * RingZoom
                                                .smoothFactor(
                                                        dt,
                                                        240f);
            }
            if (!calibrated(nowMs)) {
                if (!Float.isNaN(smoothPressure)) {
                    basePressure = Float.isNaN(basePressure)
                            ? smoothPressure
                            : basePressure
                                    + (smoothPressure
                                            - basePressure)
                                            * 0.2f;
                    captureMin = Float.isNaN(captureMin)
                            ? smoothPressure
                            : Math.min(captureMin,
                                    smoothPressure);
                    captureMax = Float.isNaN(captureMax)
                            ? smoothPressure
                            : Math.max(captureMax,
                                    smoothPressure);
                }
                risenSince = -1;
                return false;
            }
            if (calibratedAtMs < 0) {
                calibratedAtMs = nowMs;
            }
            // 3.258 (Tim: apps keep closing
            // automatically): baseline captured
            // while the phone was still settling
            // (lowering after opening the app)
            // baked in a low baseline, so normal
            // height read as a deliberate lower
            // and the app closed itself. If the
            // capture window ranged over half a
            // step, restart it (4s hard cap).
            if (!armed && risenSince < 0
                    && !Float.isNaN(captureMin)
                    && captureMax - captureMin
                            > 0.5f * stepHpa
                    && nowMs - captureStartMs
                            < 4000L) {
                firstMs = nowMs;
                calibratedAtMs = -1;
                basePressure = smoothPressure;
                captureMin = smoothPressure;
                captureMax = smoothPressure;
                return false;
            }
            float delta = Float.isNaN(smoothPressure)
                    || Float.isNaN(basePressure)
                    ? 0f
                    : smoothPressure - basePressure;
            boolean settling = calibratedAtMs >= 0
                    && nowMs - calibratedAtMs < 6000L;
            if (!risen()) {
                // 3.282 (Tim: app closes to ring):
                // rearm only in the neutral band
                // (<0.4 step above baseline, or
                // raised above it). Relaxing from
                // the raised open-app pose to a
                // natural hold lands 0.4-1.0 step
                // above a raised baseline; arming
                // there (old behaviour) meant one
                // more grip/settle nudge crossed
                // the step and closed the app.
                // While settling, the baseline
                // chases the natural hold (tau
                // 1.5s) so relaxing becomes
                // neutral; after the settle window
                // a sub-step hold arms normally.
                // 3.282: arming also needs 2.5s of
                // neutral after calibration. The
                // calibration-completing sample is
                // neutral by construction, so arming
                // there (old) let the relax that
                // followed read as deliberate lower.
                // A deliberate push inside that
                // window is absorbed as settling;
                // return to neutral and push again.
                if (delta < 0.4f * stepHpa
                        && nowMs - calibratedAtMs
                                >= 2500L) {
                    armed = true;
                } else if (!armed && settling
                        && !Float.isNaN(
                                smoothPressure)) {
                    basePressure += (smoothPressure
                            - basePressure)
                            * RingZoom.smoothFactor(dt,
                                    1500f);
                    if (smoothPressure - basePressure
                            < 0.4f * stepHpa
                            && nowMs - calibratedAtMs
                                    >= 2500L) {
                        armed = true;
                    }
                } else if (!armed
                        && !Float.isNaN(
                                smoothPressure)) {
                    // 3.284 (Tim typing close): the
                    // old else armed unconditionally
                    // once settling ended, even at
                    // delta just under the step --
                    // then typing drift crossed the
                    // step and exited the app. Arm
                    // ONLY from the neutral band;
                    // a sub-step typing/relax hold
                    // chases the baseline (tau 4s)
                    // until it IS neutral.
                    basePressure += (smoothPressure
                            - basePressure)
                            * RingZoom.smoothFactor(dt,
                                    4000f);
                    if (smoothPressure - basePressure
                            < 0.4f * stepHpa
                            && nowMs - calibratedAtMs
                                    >= 2500L) {
                        armed = true;
                    }
                } else if (armed
                        && delta > 0.4f * stepHpa
                        && !Float.isNaN(
                                smoothPressure)) {
                    // 3.284: armed but holding in
                    // the 0.4-1.0 step band (typing
                    // hold lowered): slow chase
                    // (tau 6s) so drift cannot
                    // creep over the step. A
                    // deliberate push crosses the
                    // full step in well under the
                    // chase time and still fires.
                    basePressure += (smoothPressure
                            - basePressure)
                            * RingZoom.smoothFactor(dt,
                                    6000f);
                }
                risenSince = -1;
                // Weather drift only while below
                // 0.4 step, tau 8s time-based: slow
                // drift can never return the app when
                // the phone has not been lowered.
                if (!Float.isNaN(smoothPressure)
                        && Math.abs(smoothPressure
                                - basePressure)
                                < 0.4f * stepHpa) {
                    basePressure += (smoothPressure
                            - basePressure)
                            * RingZoom.smoothFactor(dt,
                                    8000f);
                }
                return false;
            }
            if (!armed) {
                // Risen past the step without ever
                // seeing neutral: relaxing straight
                // from raised capture to natural
                // hold. Never fire; chase the
                // baseline to the natural hold
                // (3.284: not only while settling
                // -- a typing pose held past the
                // settle window must also become
                // neutral, never an exit) so a
                // later deliberate push from the
                // neutral band (armed + sustain)
                // exits.
                if (delta < 2f * stepHpa
                        && !Float.isNaN(
                                smoothPressure)) {
                    basePressure += (smoothPressure
                            - basePressure)
                            * RingZoom.smoothFactor(dt,
                                    1500f);
                }
                risenSince = -1;
                return false;
            }
            if (risenSince < 0) {
                risenSince = nowMs;
                return false;
            }
            if (nowMs - risenSince < SUSTAIN_MS) {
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
            armed = false;
            risenSince = -1;
            lastMs = nowMs;
            return false;
        }

        public boolean armed284() {
            return armed;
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
        long droppedSince = -1;
        boolean fired;
        public boolean onSample(float depthSteps,
                long nowMs) {
            if (fired) return false;
            if (!Float.isFinite(depthSteps)
                    || depthSteps > -0.75f) {
                droppedSince = -1;
                return false;
            }
            if (droppedSince < 0) {
                droppedSince = nowMs;
                return false;
            }
            if (nowMs - droppedSince < SUSTAIN_MS) {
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
        return new PressureReturnGate(
                returnStepHpa258(
                        RingZoom.armRangeHpa(app),
                        MotionDebug.get(
                                "enterPercent"),
                        MotionDebug.get(
                                "sensitivityPct")));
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
        return launchWithMask(context, pkg,
                bitmapOf(icon), puckCx, puckCy, puckRadius);
    }

    /** Bitmap variant of {@link #launchWithMask}. */
    public static boolean launchWithMask(Context context,
            String pkg, Bitmap icon, float puckCx,
            float puckCy, float puckRadius) {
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
    static void selectExitApp(Object menu,
            String pkg) {
        try {
            if (menu == null || pkg == null) return;
            java.lang.reflect.Field itemsF =
                    menu.getClass()
                            .getDeclaredField("items");
            itemsF.setAccessible(true);
            Object items = itemsF.get(menu);
            if (!(items instanceof java.util.List)) {
                return;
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
            if (idx < 0) return;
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
        } catch (Throwable ignored) {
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

    /** Same staging, OPEN APPS ring (3.235). */
    static void openOpenAppsRing(
            android.app.Activity a) throws Exception {
        openOpenAppsRing(a, null);
    }

    static void openOpenAppsRing(
            android.app.Activity a, String exitPkg)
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
        menu.getClass()
                .getMethod("showOpenAppsRing")
                .invoke(menu);
        // 3.263: exiting app selected.
        selectExitApp(menu, exitPkg);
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
                new FusedReturnGate();
        TiltReturnGate tiltGate =
                new TiltReturnGate();
        // 3.235 extreme-left return gate.
        RingZoom.ExtremeLeftTiltGate leftGate =
                new RingZoom.ExtremeLeftTiltGate();
        boolean returnToOpenApps;
        String returnReason = "unknown";
        Runnable shotTick;
        boolean heightAnchored;
        float lastPressure = Float.NaN;
        long armAtMs;
        Handler handler;
        Runnable timeout;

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
                        return;
                    }
                    if (type == Sensor.TYPE_GYROSCOPE) {
                        height.onGyro(event.values[0],
                                event.values[1],
                                event.values[2], now);
                        return;
                    }
                    if (type
                            == Sensor.TYPE_ACCELEROMETER) {
                        height.onAccel(event.values[0],
                                event.values[1],
                                event.values[2], now);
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
                        } else if (leftGate.onSample(
                                RingZoom.rollDeg(
                                        event.values[0],
                                        event.values[1],
                                        event.values[2]),
                                now)) {
                            // 3.235 (Tim): tilt all
                            // way left in app ->
                            // open apps ring.
                            returnToOpenApps = true;
                            returnReason = "left-tilt";
                            crumb(app,
                                    "return-left-tilt-3.235"
                                            + " pkg=" + pkg);
                            onReturnGesture(this);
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
                        }
                        return;
                    }
                }
                if (type != Sensor.TYPE_PRESSURE) {
                    return;
                }
                lastPressure = event.values[0];
                if (now < armAtMs) {
                    // Still in launch motion: keep the
                    // gate uncalibrated until arming, so
                    // pressure zeroes at app-open height.
                    gate = pressureReturnGate(app);
                    fusedGate = new FusedReturnGate();
                    heightAnchored = false;
                    if (height != null) {
                        height.resetMidpoint();
                    }
                    return;
                }
                if (watcherPaused284(this, now)) {
                    // 3.284 typing pause: re-zero
                    // pressure gate at typing pose,
                    // disarmed; keyboard-close
                    // relax must rearm neutral
                    // 2.5s before any exit.
                    gate.onPausedSample(
                            lastPressure, now);
                    leftGate.reset();
                    return;
                }
                if (height != null) {
                    height.onPressure(lastPressure,
                            now);
                }
                boolean pressureFire =
                        gate.onSample(lastPressure, now);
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
            w.gate = pressureReturnGate(app);
            // 3.258: pitch proxy OFF in the
            // watcher -- tilt must not read as
            // height drop and close the app.
            w.height = RingZoom.heightFusion(app,
                    w.gate.stepHpa,
                    RingZoom.armRangeHpa(app),
                    false);
            w.armAtMs = SystemClock.uptimeMillis()
                    + WATCH_ARM_DELAY_MS;
            boolean ok = pressure == null
                    || PressureResolution
                    .registerFastest(manager, w,
                            pressure) >= 0;
            // Gravity/gyro/accel for fused height
            // (3.194); any missing = pressure fallback.
            Sensor gravity = manager.getDefaultSensor(
                    Sensor.TYPE_GRAVITY);
            if (gravity != null) {
                manager.registerListener(w, gravity,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            Sensor gyro = manager.getDefaultSensor(
                    Sensor.TYPE_GYROSCOPE);
            if (gyro != null) {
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
                    + w.gate.stepHpa);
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
            if (hasExtra) {
                a.getIntent().removeExtra(EXTRA_OPEN_RING);
                a.getIntent().removeExtra(
                        EXTRA_OPEN_RING_TARGET);
                a.getIntent().removeExtra(EXTRA_EXIT_PKG);
            }
            // 3.203 (Tim): back from messages
            // ring -> MAIN ring. Every app exit
            // (3.263) -> Open apps, exiting app
            // selected. Post after resume settles.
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
                            if (main) {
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
                + " pkg=" + pkg);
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
