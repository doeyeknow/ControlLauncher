package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pressure calibration (3.307, Tim: "Calibration
 * doesn't work it gives an error").
 *
 * What was wrong before (3.305 roads): the range
 * gate was 0.05 hPa (~42 cm of height) and it
 * gated EVERY road -- hands-free head capture
 * never even started below it, manual capture
 * rejected with "range too small", and save
 * rejected too. Manual capture also rejected on
 * pressure swing ("still moving"), capture
 * needed 5 samples in 1s (or 2 spanning 800ms)
 * so a slow/on-change barometer read as "no
 * samples", three reps plus a tilt step all had
 * to pass before anything saved, a reversed
 * capture just said "too small" and redid the
 * rep, the voice prompt overwrote the rejection
 * reason in the same status line, and a phone
 * with no barometer dead-ended in the same
 * generic error text.
 *
 * Now: one ground + one head capture, manual
 * buttons first (2s median capture with
 * progress, cancel/retry each end), auto-still
 * capture optional and never a gate, usable
 * range >= 0.02 hPa (~17 cm), reversed capture
 * offers swap or recapture, too-small shows the
 * measured range with lower/higher guidance,
 * no barometer says so plainly with the
 * touch/tilt fallback and saves nothing fake.
 * The screen always shows the exact live state:
 * sensor present/absent, live hPa, sample count
 * and rate, still variance, captured ground /
 * head, range, and the exact rejection reason
 * (kept in its own line the prompt never
 * overwrites). A usable pair saves immediately
 * to the same control_prefs keys RingZoom's
 * pressure model reads, then shows ground /
 * head / range / band, the sensitivity-required
 * hPa, and a live test position %. The +20/-20
 * band model is untouched.
 *
 * Ceilings: a capture trusts the phone was at
 * the named height during the 2s window (the
 * median rejects spikes, and the capture swing
 * is shown so a moving capture is visible and
 * recapturable); absolute ground/head hPa drift
 * with weather, so live position % is vs the
 * calibration-day endpoints (menu baselines
 * re-anchor, as before); TTS may be unavailable
 * (text always mirrors it); tilt/ring-size/
 * fusion prefs from earlier calibrations are
 * preserved, not re-measured here.
 */
public final class CalibrationActivity extends Activity
        implements SensorEventListener {

    /** Minimum usable ground->head range (3.307). */
    public static final float MIN_USABLE_RANGE_HPA =
            0.02f;
    /** Manual/auto capture window: 2s median. */
    public static final long CAPTURE_WINDOW_MS =
            2000L;

    // classifyRange307 verdicts.
    public static final int RANGE_OK = 0;
    public static final int RANGE_TOO_SMALL = 1;
    public static final int RANGE_REVERSED = 2;
    public static final int RANGE_MISSING = 3;

    // Legacy step numbering, kept for the
    // hands-free machine + harness (3 reps were
    // steps 0..5, tilt 6, size/save 7, done 8).
    // The 3.307 screen itself is one ground +
    // one head capture; it does not walk steps.
    static final int REPS = 3;
    static final int STEP_TILT = REPS * 2;
    static final int STEP_SIZE = STEP_TILT + 1;
    static final int STEP_DONE = STEP_SIZE + 1;
    static final float MIN_DELTA_HPA =
            MIN_USABLE_RANGE_HPA;

    private static final long RECENT_KEEP_MS = 5000L;
    private static final long TICK_MS = 150L;
    /** Auto-still: stable this long, then capture. */
    private static final long AUTO_STABLE_MS = 1200L;

    // ---- pure logic (harness-tested) ----

    /** Ground->head range hPa, NaN if missing. */
    public static float rangeHpa307(float groundHpa,
            float headHpa) {
        return Float.isFinite(groundHpa)
                && Float.isFinite(headHpa)
                ? groundHpa - headHpa : Float.NaN;
    }

    /**
     * Verdict for a captured pair. Reversed only
     * when swapping would give a usable range;
     * a reversed-but-tiny pair is too small
     * (swap cannot fix it). Pure.
     */
    public static int classifyRange307(
            float groundHpa, float headHpa) {
        float range = rangeHpa307(groundHpa, headHpa);
        if (!Float.isFinite(range)) {
            return RANGE_MISSING;
        }
        if (range >= MIN_USABLE_RANGE_HPA) {
            return RANGE_OK;
        }
        if (-range >= MIN_USABLE_RANGE_HPA) {
            return RANGE_REVERSED;
        }
        return RANGE_TOO_SMALL;
    }

    /** {ground, head} swapped. Pure. */
    public static float[] swapValues307(
            float groundHpa, float headHpa) {
        return new float[]{headHpa, groundHpa};
    }

    /** One 20% band of the range. Pure. */
    public static float bandHpa307(float rangeHpa) {
        return RingZoom.bandHpa305(rangeHpa);
    }

    /**
     * hPa move in/out needs at a sensitivity %:
     * one band x 100/sensitivity, noise-floored,
     * capped at 40% of range (RingZoom 3.305
     * model, unchanged). Pure.
     */
    public static float requiredDelta307(
            float rangeHpa, int sensitivityPct,
            float quantumHpa, float sigmaHpa) {
        return RingZoom.requiredDeltaHpa305(rangeHpa,
                sensitivityPct, quantumHpa, sigmaHpa);
    }

    /**
     * Live test position %: ground 0%, head 100%,
     * clamped; NaN unless the pair is usable in
     * the captured order. Pure.
     */
    public static float positionPercent307(
            float liveHpa, float groundHpa,
            float headHpa) {
        if (classifyRange307(groundHpa, headHpa)
                != RANGE_OK) {
            return Float.NaN;
        }
        return RingZoom.percentForPressure(liveHpa,
                groundHpa, headHpa);
    }

    /** Median of capture samples. Pure. */
    public static float median307(float[] values) {
        return RingZoom.median305(values);
    }

    /** Max-min swing of samples, NaN if empty. */
    public static float swing307(float[] values) {
        if (values == null || values.length == 0) {
            return Float.NaN;
        }
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (float v : values) {
            if (!Float.isFinite(v)) continue;
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        return max >= min && min != Float.MAX_VALUE
                ? max - min : Float.NaN;
    }

    /** Sample sigma (still variance), NaN if <2. */
    public static float sigma307(float[] values) {
        if (values == null || values.length < 2) {
            return Float.NaN;
        }
        double[] d = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            d[i] = values[i];
        }
        double s = PressureResolution.sigmaOf(d,
                d.length);
        return Double.isFinite(s) ? (float) s
                : Float.NaN;
    }

    /**
     * Can a finished 2s capture window produce a
     * value? Any sample in the window, or the
     * last known reading from an on-change sensor
     * that stayed silent while still. Pure.
     */
    public static boolean captureAccept307(
            int samplesInWindow,
            boolean hasLastKnown) {
        return samplesInWindow >= 1 || hasLastKnown;
    }

    /**
     * Exact reason/guidance for a pair verdict,
     * with the measured numbers. Pure.
     */
    public static String guidance307(int verdict,
            float groundHpa, float headHpa) {
        float range = rangeHpa307(groundHpa, headHpa);
        switch (verdict) {
            case RANGE_OK:
                return String.format(Locale.US,
                        "Range %.3f hPa is usable "
                                + "(minimum %.2f).",
                        range, MIN_USABLE_RANGE_HPA);
            case RANGE_REVERSED:
                return String.format(Locale.US,
                        "Captured backwards: ground "
                                + "%.3f hPa is LOWER than "
                                + "head %.3f hPa, but "
                                + "pressure is highest at "
                                + "the ground. The two "
                                + "heights were swapped. "
                                + "Tap \"Swap ground/head\" "
                                + "to use these values "
                                + "(range %.3f hPa), or "
                                + "recapture: lowest "
                                + "position for ground, "
                                + "highest for head.",
                        groundHpa, headHpa, -range);
            case RANGE_TOO_SMALL:
                return String.format(Locale.US,
                        "Range too small: ground "
                                + "%.3f - head %.3f = "
                                + "%.3f hPa, need at "
                                + "least %.2f hPa (about "
                                + "17 cm / 7 inches of "
                                + "height). Recapture "
                                + "ground LOWER (nearest "
                                + "the ground) and/or "
                                + "head HIGHER (nearest "
                                + "your head) -- use the "
                                + "full lowest-to-highest "
                                + "range you will use.",
                        groundHpa, headHpa, range,
                        MIN_USABLE_RANGE_HPA);
            default:
                return "Capture ground and head "
                        + "first (either order).";
        }
    }

    // ---- hands-free machine (legacy API kept) ----
    // Still used by the harness; the screen's
    // optional auto-still uses the same stable-
    // reading rule. Face gate is now the 0.02
    // usable minimum, not the old 0.05.

    public static final class HandsFreeMachine {
        public static final int ACTION_NONE = 0;
        public static final int ACTION_CAPTURE_GROUND = 1;
        public static final int ACTION_CAPTURE_FACE = 2;
        public static final int ACTION_CAPTURE_TILT = 3;
        public static final int ACTION_SAVE = 4;

        public static final long INTRO_MS = 2500L;
        public static final long GROUND_STABLE_MS =
                2500L;
        public static final long FACE_STABLE_MS =
                1800L;
        public static final long ACTION_COOLDOWN_MS =
                2000L;
        public static final long TILT_TIMEOUT_MS =
                12000L;
        public static final float STABLE_SWING_HPA =
                0.010f;

        private final long startMs;
        private int lastStep = -1;
        private long phaseStartMs;
        private long stableSinceMs = -1;
        private long lastActionMs = -100000L;
        private boolean saveAttempted;
        boolean holdSave;

        public HandsFreeMachine(long nowMs) {
            startMs = nowMs;
            phaseStartMs = nowMs;
        }

        /** Stable reading: still + tiny swing. */
        public static boolean stableReading(
                boolean still, float swingHpa,
                int windowSamples) {
            return stableReading(still, swingHpa,
                    windowSamples, Long.MAX_VALUE,
                    STABLE_SWING_HPA);
        }

        /**
         * Stable reading: swing limit adapts to
         * the measured sensor, and a slow sensor
         * qualifies with fewer samples spanning
         * enough time.
         */
        public static boolean stableReading(
                boolean still, float swingHpa,
                int windowSamples, long spanMs,
                float swingLimitHpa) {
            float limit = Float.isFinite(swingLimitHpa)
                    && swingLimitHpa > 0f
                    ? swingLimitHpa : STABLE_SWING_HPA;
            boolean enough = windowSamples >= 5
                    || (windowSamples >= 2
                            && spanMs >= 1200L);
            return still
                    && Float.isFinite(swingHpa)
                    && swingHpa <= limit
                    && enough;
        }

        public static boolean tiltReady(float pitchUp,
                float pitchDown, long elapsedMs) {
            float extreme = Math.max(
                    Math.abs(pitchUp),
                    Math.abs(pitchDown));
            return (pitchUp <= -12f
                    && pitchDown >= 12f)
                    || (elapsedMs >= TILT_TIMEOUT_MS
                            && extreme >= 5f);
        }

        public int onSample(int step, long nowMs,
                float pressure, boolean still,
                float swingHpa, int windowSamples,
                float groundRearmHpa, float faceDeltaHpa,
                float pitchUp, float pitchDown) {
            return onSample(step, nowMs, pressure,
                    still, swingHpa, windowSamples,
                    Long.MAX_VALUE, STABLE_SWING_HPA,
                    groundRearmHpa, faceDeltaHpa,
                    pitchUp, pitchDown);
        }

        public int onSample(int step, long nowMs,
                float pressure, boolean still,
                float swingHpa, int windowSamples,
                long spanMs, float swingLimitHpa,
                float groundRearmHpa, float faceDeltaHpa,
                float pitchUp, float pitchDown) {
            if (step != lastStep) {
                lastStep = step;
                phaseStartMs = nowMs;
                stableSinceMs = -1;
            }
            if (nowMs - startMs < INTRO_MS) {
                return ACTION_NONE;
            }
            if (nowMs - lastActionMs
                    < ACTION_COOLDOWN_MS) {
                return ACTION_NONE;
            }
            boolean stable = stableReading(still,
                    swingHpa, windowSamples, spanMs,
                    swingLimitHpa)
                    && Float.isFinite(pressure);
            if (step < STEP_TILT && step % 2 == 0) {
                boolean rearmed =
                        !Float.isFinite(groundRearmHpa)
                        || (Float.isFinite(pressure)
                                && pressure
                                        >= groundRearmHpa);
                if (!stable || !rearmed) {
                    stableSinceMs = -1;
                    return ACTION_NONE;
                }
                if (stableSinceMs < 0) {
                    stableSinceMs = nowMs;
                    return ACTION_NONE;
                }
                if (nowMs - stableSinceMs
                        >= GROUND_STABLE_MS) {
                    lastActionMs = nowMs;
                    stableSinceMs = -1;
                    return ACTION_CAPTURE_GROUND;
                }
                return ACTION_NONE;
            }
            if (step < STEP_TILT) {
                if (!stable
                        || !(faceDeltaHpa
                                >= MIN_DELTA_HPA)) {
                    stableSinceMs = -1;
                    return ACTION_NONE;
                }
                if (stableSinceMs < 0) {
                    stableSinceMs = nowMs;
                    return ACTION_NONE;
                }
                if (nowMs - stableSinceMs
                        >= FACE_STABLE_MS) {
                    lastActionMs = nowMs;
                    stableSinceMs = -1;
                    return ACTION_CAPTURE_FACE;
                }
                return ACTION_NONE;
            }
            if (step == STEP_TILT) {
                if (tiltReady(pitchUp, pitchDown,
                        nowMs - phaseStartMs)) {
                    lastActionMs = nowMs;
                    return ACTION_CAPTURE_TILT;
                }
                return ACTION_NONE;
            }
            if (!saveAttempted && !holdSave
                    && nowMs - phaseStartMs >= 1500L) {
                saveAttempted = true;
                lastActionMs = nowMs;
                return ACTION_SAVE;
            }
            return ACTION_NONE;
        }

        /** Voice/text prompt for the current stage. */
        public String prompt(int step, long nowMs,
                float faceDeltaHpa, boolean hasPressure) {
            if (!hasPressure) {
                return "No barometer on this phone. "
                        + "Pressure calibration is "
                        + "unavailable. Press back "
                        + "to leave.";
            }
            if (nowMs - startMs < INTRO_MS) {
                return "Hands-free calibration. You "
                        + "start at the midpoint. No "
                        + "buttons needed. Just follow "
                        + "the prompts.";
            }
            if (step < STEP_TILT && step % 2 == 0) {
                return "Rep " + (step / 2 + 1) + " of "
                        + REPS + ". Hold the phone "
                        + "nearest the ground, the "
                        + "lowest position you will "
                        + "use, and hold still.";
            }
            if (step < STEP_TILT) {
                if (nowMs - phaseStartMs >= 6000L
                        && !(faceDeltaHpa
                                >= MIN_DELTA_HPA)) {
                    return "Raise higher, nearest "
                            + "your head, the highest "
                            + "position you will use, "
                            + "and hold still.";
                }
                return "Now raise the phone "
                        + "nearest your head, the "
                        + "highest position you will "
                        + "use, and hold still.";
            }
            if (step == STEP_TILT) {
                return "Tilt the phone up and down, "
                        + "as far as comfortable.";
            }
            return "Calibration complete. Saving "
                    + "automatically.";
        }

        public long phaseElapsedMs(long nowMs) {
            return nowMs - phaseStartMs;
        }
    }

    // ---- screen state ----

    private SensorManager manager;
    private boolean hasBarometer;
    private boolean hasAccel;
    private String sensorName = "?";
    private float sensorResolution = Float.NaN;
    private float sensorMaxRange = Float.NaN;
    private int sensorMinDelayUs = -1;
    private int sensorMaxDelayUs = -1;
    private int requestedPeriodUs = -1;
    private String sensorError = "";

    private final PressureResolution.Tracker tracker =
            new PressureResolution.Tracker();
    // {uptimeMs, hPa} recent samples, double so
    // timestamps keep ms precision.
    private final ArrayDeque<double[]> recent =
            new ArrayDeque<>();
    private float pressure = Float.NaN;
    private int pressureSamples;
    private long lastPressureMs = -1;
    private long openedMs;
    private float pitch = Float.NaN;
    private float pitchRateDegSec = Float.NaN;
    private float lastPitch = Float.NaN;
    private long lastPitchMs = -1;
    private boolean calStill;
    private long quietSinceMs = -1;

    private float groundHpa = Float.NaN;
    private float headHpa = Float.NaN;
    private float groundSigma = Float.NaN;
    private float headSigma = Float.NaN;
    private float savedGroundHpa = Float.NaN;
    private float savedHeadHpa = Float.NaN;
    private boolean savedThisVisit;

    // Capture in flight: 0 none, 1 ground, 2 head.
    private int capturing;
    private long captureStartMs;
    private final ArrayList<Float> captureSamples =
            new ArrayList<>();
    private boolean autoCapture;
    private long autoStableSinceMs = -1;

    private TextView title;
    private TextView promptView;
    private TextView liveView;
    private TextView capturedView;
    private TextView messageView;
    private ProgressBar captureProgress;
    private ProgressBar positionBar;
    private Button groundButton;
    private Button headButton;
    private Button swapButton;
    private Button cancelCaptureButton;
    private Button autoButton;
    private Button saveButton;

    private final Handler handler =
            new Handler(Looper.getMainLooper());
    private android.speech.tts.TextToSpeech tts;
    private boolean ttsReady;
    private String lastSpoken = "";

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            onTick();
            handler.postDelayed(this, TICK_MS);
        }
    };

    private void crumb(String stage) {
        try {
            StartupGuard.breadcrumb(
                    getApplicationContext(),
                    "calibration-3.307 " + stage);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        openedMs = SystemClock.uptimeMillis();
        try {
            buildUi();
        } catch (Throwable t) {
            // Never a generic dead end: show the
            // exact failure on a bare screen.
            crumb("ui-failed " + t);
            TextView bare = new TextView(this);
            bare.setPadding(48, 48, 48, 48);
            bare.setTextSize(17f);
            bare.setText("Calibration screen failed "
                    + "to build: " + t
                    + "\nPress back to leave. "
                    + "Nothing was saved.");
            setContentView(bare);
            return;
        }
        loadSaved();
        registerSensors();
        try {
            tts = new android.speech.tts
                    .TextToSpeech(this, statusCode -> {
                try {
                    if (statusCode == android.speech
                            .tts.TextToSpeech.SUCCESS
                            && tts != null) {
                        tts.setLanguage(Locale.US);
                        ttsReady = true;
                        lastSpoken = "";
                    }
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
            // Text prompts still drive the flow.
        }
        refresh();
    }

    private void buildUi() {
        setTitle("Calibrate pressure");
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        title = text(root, 24f, null);
        promptView = text(root, 17f, null);
        liveView = text(root, 15f, null);
        capturedView = text(root, 16f, null);
        messageView = text(root, 16f,
                Color.rgb(255, 180, 0));
        captureProgress = new ProgressBar(this,
                null, android.R.attr
                        .progressBarStyleHorizontal);
        captureProgress.setMax(100);
        captureProgress.setVisibility(View.GONE);
        root.addView(captureProgress);
        TextView posLabel = text(root, 14f, null);
        posLabel.setText("Live test position "
                + "(ground 0% - head 100%)");
        positionBar = new ProgressBar(this, null,
                android.R.attr
                        .progressBarStyleHorizontal);
        positionBar.setMax(100);
        root.addView(positionBar);
        groundButton = button(root,
                "Capture ground (lowest position)",
                v -> startCapture(1));
        headButton = button(root,
                "Capture head (highest position)",
                v -> startCapture(2));
        cancelCaptureButton = button(root,
                "Cancel capture",
                v -> cancelCapture());
        cancelCaptureButton.setVisibility(View.GONE);
        swapButton = button(root, "Swap ground/head",
                v -> swapCaptured());
        swapButton.setVisibility(View.GONE);
        autoButton = button(root, autoLabel(),
                v -> toggleAuto());
        saveButton = button(root, "Save calibration",
                v -> saveNow(true));
        button(root, "Clear ground / head captures",
                v -> clearCaptures());
        button(root, "Reset saved calibration",
                v -> resetCalibration());
        button(root, "Done", v -> finish());
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView text(LinearLayout root,
            float size, Integer color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        if (color != null) t.setTextColor(color);
        t.setPadding(0, 12, 0, 12);
        root.addView(t);
        return t;
    }

    private Button button(LinearLayout root,
            String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(click);
        root.addView(b);
        return b;
    }

    private String autoLabel() {
        return "Auto-capture when still: "
                + (autoCapture ? "ON" : "OFF")
                + " (optional)";
    }

    private void loadSaved() {
        try {
            SharedPreferences p = getSharedPreferences(
                    RingZoom.PREFS, Context.MODE_PRIVATE);
            savedGroundHpa = p.getFloat(
                    RingZoom.KEY_CAL_GROUND_HPA,
                    Float.NaN);
            savedHeadHpa = p.getFloat(
                    RingZoom.KEY_CAL_HEAD_HPA,
                    Float.NaN);
        } catch (Throwable ignored) {
        }
    }

    private void registerSensors() {
        sensorError = "";
        try {
            if (manager == null) {
                manager = (SensorManager)
                        getSystemService(
                                Context.SENSOR_SERVICE);
            }
            if (manager == null) {
                hasBarometer = false;
                sensorError = "No sensor service on "
                        + "this phone.";
                return;
            }
            manager.unregisterListener(this);
            Sensor baro = manager.getDefaultSensor(
                    Sensor.TYPE_PRESSURE);
            if (baro == null) {
                // Default can be null while another
                // pressure sensor exists; check all.
                List<Sensor> all = manager.getSensorList(
                        Sensor.TYPE_PRESSURE);
                if (all != null && !all.isEmpty()) {
                    baro = all.get(0);
                }
            }
            hasBarometer = baro != null;
            if (hasBarometer) {
                sensorName = baro.getName() + " ("
                        + baro.getVendor() + ")";
                sensorResolution = baro.getResolution();
                sensorMaxRange = baro.getMaximumRange();
                sensorMinDelayUs = baro.getMinDelay();
                sensorMaxDelayUs = baro.getMaxDelay();
                requestedPeriodUs = PressureResolution
                        .registerFastest(manager, this,
                                baro);
                crumb("barometer name=" + sensorName
                        + " resolutionHpa="
                        + sensorResolution
                        + " minDelayUs="
                        + sensorMinDelayUs
                        + " periodUs="
                        + requestedPeriodUs);
            } else {
                crumb("no-barometer");
            }
            Sensor accel = manager.getDefaultSensor(
                    Sensor.TYPE_ACCELEROMETER);
            hasAccel = accel != null;
            if (hasAccel) {
                manager.registerListener(this, accel,
                        SensorManager.SENSOR_DELAY_GAME);
            }
        } catch (Throwable t) {
            sensorError = "Sensor registration failed: "
                    + t;
            crumb("register-failed " + t);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            RingZoom.setImmersive(
                    getWindow().getDecorView(), true);
        } catch (Throwable ignored) {
        }
        registerSensors();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, TICK_MS);
        refresh();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        if (capturing != 0) {
            capturing = 0;
            captureSamples.clear();
        }
        try {
            if (manager != null) {
                manager.unregisterListener(this);
            }
            RingZoom.setImmersive(
                    getWindow().getDecorView(), false);
        } catch (Throwable ignored) {
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(tick);
        try {
            if (tts != null) {
                tts.shutdown();
                tts = null;
                ttsReady = false;
            }
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    // ---- capture ----

    private void startCapture(int which) {
        if (!hasBarometer) {
            setMessage(noBarometerText());
            return;
        }
        if (capturing != 0) return;
        capturing = which;
        captureStartMs = SystemClock.uptimeMillis();
        captureSamples.clear();
        setMessage("Capturing "
                + (which == 1 ? "ground" : "head")
                + " for 2 seconds -- hold the phone "
                + (which == 1
                        ? "at its lowest position"
                        : "at its highest position")
                + ". Median of the samples is used; "
                + "stillness is shown, not required.");
        speak("Capturing "
                + (which == 1 ? "ground" : "head")
                + ". Hold still.");
        refresh();
    }

    private void cancelCapture() {
        if (capturing == 0) return;
        String which = capturing == 1
                ? "ground" : "head";
        capturing = 0;
        captureSamples.clear();
        autoCapture = false;
        autoStableSinceMs = -1;
        setMessage("Capture cancelled (" + which
                + "). Previous captured values are "
                + "unchanged. Tap Capture " + which
                + " to retry.");
        refresh();
    }

    private void finishCapture() {
        int which = capturing;
        capturing = 0;
        int n = captureSamples.size();
        boolean hasLast = Float.isFinite(pressure);
        if (!captureAccept307(n, hasLast)) {
            long waited = (SystemClock.uptimeMillis()
                    - openedMs) / 1000L;
            setMessage("Capture failed: barometer "
                    + "present (" + sensorName
                    + ") but no pressure sample has "
                    + "arrived in " + waited + "s ("
                    + pressureSamples
                    + " received). Nothing was "
                    + "captured or saved. Leave and "
                    + "reopen calibration; if it "
                    + "stays at 0 samples the sensor "
                    + "is not reporting.");
            crumb("capture-no-samples which=" + which);
            captureSamples.clear();
            refresh();
            return;
        }
        float[] vals = new float[n];
        for (int i = 0; i < n; i++) {
            vals[i] = captureSamples.get(i);
        }
        captureSamples.clear();
        float value = n >= 1 ? median307(vals)
                : pressure;
        float sigma = sigma307(vals);
        float swing = swing307(vals);
        String note = n >= 1
                ? String.format(Locale.US,
                        "median of %d samples in 2s, "
                                + "swing %.4f hPa, "
                                + "sigma %s",
                        n, swing,
                        Float.isFinite(sigma)
                                ? String.format(
                                        Locale.US,
                                        "%.4f hPa",
                                        sigma)
                                : "n/a (1 sample)")
                : "sensor sent no new sample in 2s "
                        + "(reports on change); used "
                        + "last reading";
        if (which == 1) {
            groundHpa = value;
            groundSigma = sigma;
        } else {
            headHpa = value;
            headSigma = sigma;
        }
        crumb("captured which=" + which + " hpa="
                + value + " samples=" + n
                + " swingHpa=" + swing);
        String head = String.format(Locale.US,
                "%s captured: %.3f hPa (%s).",
                which == 1 ? "Ground" : "Head",
                value, note);
        if (Float.isFinite(swing) && swing > 0.02f) {
            head += " Swing was large -- if you "
                    + "were moving, recapture this "
                    + "end holding still.";
        }
        int verdict = classifyRange307(groundHpa,
                headHpa);
        if (verdict == RANGE_OK) {
            autoCapture = false;
            if (saveNow(false)) {
                setMessage(head + " "
                        + guidance307(verdict,
                                groundHpa, headHpa)
                        + " Saved. Move the phone "
                        + "between ground and head "
                        + "and watch the live test "
                        + "position.");
                speak("Calibration saved.");
            } else {
                // saveNow set the exact reason.
                prependMessage(head + " ");
            }
        } else if (verdict == RANGE_MISSING) {
            setMessage(head + " Now capture "
                    + (which == 1 ? "head: highest "
                            + "position, nearest "
                            + "your head."
                            : "ground: lowest "
                            + "position, nearest "
                            + "the ground."));
            speak(which == 1
                    ? "Ground captured. Now raise "
                            + "nearest your head."
                    : "Head captured. Now lower "
                            + "nearest the ground.");
        } else {
            // Reversed / too small: exact reason,
            // nothing saved, auto off so it cannot
            // loop recapturing the same pair.
            autoCapture = false;
            setMessage(head + " " + guidance307(
                    verdict, groundHpa, headHpa)
                    + " Nothing saved yet.");
            speak(verdict == RANGE_REVERSED
                    ? "Captured backwards. Swap or "
                            + "recapture."
                    : "Range too small. Lower "
                            + "ground or higher head.");
        }
        refresh();
    }

    private void swapCaptured() {
        float[] swapped = swapValues307(groundHpa,
                headHpa);
        groundHpa = swapped[0];
        headHpa = swapped[1];
        float s = groundSigma;
        groundSigma = headSigma;
        headSigma = s;
        int verdict = classifyRange307(groundHpa,
                headHpa);
        if (verdict == RANGE_OK && saveNow(false)) {
            setMessage("Swapped. " + guidance307(
                    verdict, groundHpa, headHpa)
                    + " Saved.");
            speak("Swapped and saved.");
        } else if (verdict == RANGE_OK) {
            prependMessage("Swapped. ");
        } else {
            setMessage("Swapped. " + guidance307(
                    verdict, groundHpa, headHpa));
        }
        refresh();
    }

    private void clearCaptures() {
        groundHpa = Float.NaN;
        headHpa = Float.NaN;
        groundSigma = Float.NaN;
        headSigma = Float.NaN;
        autoStableSinceMs = -1;
        setMessage("Captures cleared. Saved "
                + "calibration (if any) is unchanged "
                + "until a new usable pair saves.");
        refresh();
    }

    private void toggleAuto() {
        if (!hasBarometer) {
            setMessage(noBarometerText());
            return;
        }
        autoCapture = !autoCapture;
        autoStableSinceMs = -1;
        setMessage(autoCapture
                ? "Auto-capture ON: hold still at "
                        + "the next position ("
                        + nextAutoStep()
                        + ") and it captures after "
                        + "about 1.2s still. Manual "
                        + "buttons still work and "
                        + "stillness is never "
                        + "required for them."
                : "Auto-capture OFF. Use the "
                        + "Capture ground / Capture "
                        + "head buttons.");
        refresh();
    }

    private String nextAutoStep() {
        if (!Float.isFinite(groundHpa)) {
            return "ground, lowest position";
        }
        if (!Float.isFinite(headHpa)) {
            return "head, highest position";
        }
        return "both captured";
    }

    // ---- save ----

    /**
     * Save immediately to the exact prefs the
     * pressure model reads (RingZoom, control_
     * prefs): endpoints ground/head, calibrated
     * flag, select/back range, noise/quantum/
     * sigma/rate/resolution/sensor, scaled step
     * + range and depth step (legacy depth
     * roads), date, pressure on. Tilt, ring
     * size, fusion weights and gyro bias from
     * earlier calibrations are preserved.
     * Returns false with the exact reason in the
     * message line; never a generic error.
     */
    private boolean saveNow(boolean manual) {
        if (!hasBarometer) {
            setMessage(noBarometerText()
                    + " Nothing was saved.");
            refresh();
            return false;
        }
        int verdict = classifyRange307(groundHpa,
                headHpa);
        if (verdict != RANGE_OK) {
            setMessage(guidance307(verdict, groundHpa,
                    headHpa)
                    + " Nothing saved yet.");
            refresh();
            return false;
        }
        float range = rangeHpa307(groundHpa, headHpa);
        float sigma = captureSigma();
        float quantum = tracker.quantumHpa();
        float measuredStep = PressureResolution
                .recommendedStepHpa(sensorResolution,
                        quantum, sigma, tracker.rateHz());
        float scaledStep = RingZoom
                .calibrationScaledStepHpa(measuredStep,
                        quantum, sigma);
        float scaledRange = RingZoom
                .calibrationScaledRangeHpa(range);
        try {
            SharedPreferences prefs =
                    getSharedPreferences(RingZoom.PREFS,
                            Context.MODE_PRIVATE);
            boolean ok = prefs.edit()
                    .putBoolean(RingZoom.KEY_CALIBRATED,
                            true)
                    .putFloat(RingZoom.KEY_CAL_SELECT_HPA,
                            range)
                    .putFloat(RingZoom.KEY_CAL_BACK_HPA,
                            range)
                    .putFloat(RingZoom.KEY_CAL_GROUND_HPA,
                            groundHpa)
                    .putFloat(RingZoom.KEY_CAL_HEAD_HPA,
                            headHpa)
                    .putFloat(RingZoom.KEY_CAL_NOISE_HPA,
                            sigma)
                    .putInt(RingZoom.KEY_CAL_REPS, 1)
                    .putFloat(RingZoom.KEY_CAL_STEP_HPA,
                            measuredStep)
                    .putFloat(
                            RingZoom.KEY_CAL_SCALED_STEP_HPA,
                            scaledStep)
                    .putFloat(
                            RingZoom.KEY_CAL_SCALED_RANGE_HPA,
                            scaledRange)
                    .putFloat(RingZoom.KEY_DEPTH_STEP_HPA,
                            scaledStep)
                    .putFloat(
                            RingZoom.KEY_CAL_RESOLUTION_HPA,
                            sensorResolution)
                    .putFloat(RingZoom.KEY_CAL_QUANTUM_HPA,
                            quantum)
                    .putFloat(RingZoom.KEY_CAL_SIGMA_HPA,
                            sigma)
                    .putFloat(RingZoom.KEY_CAL_RATE_HZ,
                            tracker.rateHz())
                    .putString(RingZoom.KEY_CAL_SENSOR_NAME,
                            sensorName)
                    .putLong(RingZoom.KEY_CAL_DATE_MS,
                            System.currentTimeMillis())
                    .putBoolean(RingZoom.KEY_PRESSURE,
                            true)
                    .commit();
            float readGround = prefs.getFloat(
                    RingZoom.KEY_CAL_GROUND_HPA,
                    Float.NaN);
            float readHead = prefs.getFloat(
                    RingZoom.KEY_CAL_HEAD_HPA,
                    Float.NaN);
            boolean verified = ok
                    && prefs.getBoolean(
                            RingZoom.KEY_CALIBRATED,
                            false)
                    && Math.abs(readGround - groundHpa)
                            < 0.0001f
                    && Math.abs(readHead - headHpa)
                            < 0.0001f
                    && Math.abs(prefs.getFloat(
                            RingZoom.KEY_CAL_SELECT_HPA,
                            0f) - range) < 0.0001f;
            if (!verified) {
                setMessage(String.format(Locale.US,
                        "Save did not stick: commit "
                                + "returned %s, read "
                                + "back ground %s / "
                                + "head %s (wrote %.3f / "
                                + "%.3f). Tap Save "
                                + "calibration to retry.",
                        ok, fmt(readGround),
                        fmt(readHead), groundHpa,
                        headHpa));
                crumb("save-unverified ok=" + ok);
                refresh();
                return false;
            }
            savedGroundHpa = groundHpa;
            savedHeadHpa = headHpa;
            savedThisVisit = true;
            // Band thresholds use the new range
            // immediately, no restart (+20/-20
            // model unchanged).
            RingZoom.publishBandConfig305(range,
                    RingZoom.pressureSensitivityPct305(
                            this),
                    quantum, sigma);
            RingZoom.publishLiveScale362(
                    groundHpa, headHpa);
            crumb("saved groundHpa=" + groundHpa
                    + " headHpa=" + headHpa
                    + " rangeHpa=" + range
                    + " sigmaHpa=" + sigma
                    + " quantumHpa=" + quantum
                    + " rateHz=" + tracker.rateHz()
                    + " manual=" + manual);
            if (manual) {
                setMessage(String.format(Locale.US,
                        "Saved: ground %.3f hPa, "
                                + "head %.3f hPa, "
                                + "range %.3f hPa.",
                        groundHpa, headHpa, range));
            }
            refresh();
            return true;
        } catch (Throwable t) {
            setMessage("Save failed: " + t
                    + " Captured values are kept on "
                    + "screen; tap Save calibration "
                    + "to retry.");
            crumb("save-failed " + t);
            refresh();
            return false;
        }
    }

    private float captureSigma() {
        float s = Float.NaN;
        if (Float.isFinite(groundSigma)) {
            s = groundSigma;
        }
        if (Float.isFinite(headSigma)) {
            s = Float.isFinite(s)
                    ? Math.max(s, headSigma)
                    : headSigma;
        }
        if (!Float.isFinite(s)) {
            s = windowStats()[3];
        }
        return Float.isFinite(s)
                ? Math.max(0.0001f, s) : 0.001f;
    }

    private void resetCalibration() {
        try {
            getSharedPreferences(RingZoom.PREFS,
                    Context.MODE_PRIVATE).edit()
                    .remove(RingZoom.KEY_CALIBRATED)
                    .remove(RingZoom.KEY_CAL_SELECT_HPA)
                    .remove(RingZoom.KEY_CAL_BACK_HPA)
                    .remove(RingZoom.KEY_CAL_NOISE_HPA)
                    .remove(RingZoom.KEY_CAL_TILT_DEG)
                    .remove(RingZoom.KEY_CAL_GYRO_MAX)
                    .remove(RingZoom.KEY_CAL_RAISE_MS)
                    .remove(RingZoom.KEY_CAL_REPS)
                    .remove(RingZoom.KEY_CAL_PITCH_RANGE)
                    .remove(RingZoom.KEY_CAL_PROX_FAR_CM)
                    .remove(RingZoom.KEY_CAL_PROX_FACE_CM)
                    .remove(RingZoom.KEY_CAL_W_PRESSURE)
                    .remove(RingZoom.KEY_CAL_W_TILT)
                    .remove(RingZoom.KEY_CAL_W_PROX)
                    .remove(RingZoom.KEY_CAL_GYRO_BIAS_X)
                    .remove(RingZoom.KEY_CAL_GYRO_BIAS_Y)
                    .remove(RingZoom.KEY_CAL_GYRO_BIAS_Z)
                    .remove(RingZoom.KEY_CAL_RESOLUTION_HPA)
                    .remove(RingZoom.KEY_CAL_QUANTUM_HPA)
                    .remove(RingZoom.KEY_CAL_SIGMA_HPA)
                    .remove(RingZoom.KEY_CAL_RATE_HZ)
                    .remove(RingZoom.KEY_CAL_STEP_HPA)
                    .remove(RingZoom.KEY_CAL_SCALED_STEP_HPA)
                    .remove(RingZoom.KEY_CAL_SCALED_RANGE_HPA)
                    .remove(RingZoom.KEY_CAL_SENSOR_NAME)
                    .remove(RingZoom.KEY_CAL_GROUND_HPA)
                    .remove(RingZoom.KEY_CAL_HEAD_HPA)
                    .remove(RingZoom.KEY_CAL_DATE_MS)
                    .commit();
            savedGroundHpa = Float.NaN;
            savedHeadHpa = Float.NaN;
            savedThisVisit = false;
            RingZoom.publishBandConfig305(
                    RingZoom.DEFAULT_ARM_RANGE_HPA,
                    RingZoom.pressureSensitivityPct305(
                            this),
                    0f, 0f);
            RingZoom.publishLiveScale362(
                    Float.NaN, Float.NaN);
            setMessage("Saved calibration reset. "
                    + "Pressure falls back to the "
                    + "default range estimate until "
                    + "you capture ground and head.");
        } catch (Throwable t) {
            setMessage("Reset failed: " + t);
        }
        refresh();
    }

    // ---- live state ----

    private String noBarometerText() {
        return "No barometer on this phone. "
                + "Pressure (pull closer / push "
                + "away) calibration cannot run and "
                + "no calibration was saved. "
                + "Fallback: use the touch slider / "
                + "buttons to move in and out of "
                + "menus, and tilt to rotate the "
                + "ring -- those do not need a "
                + "barometer.";
    }

    private void setMessage(String msg) {
        if (messageView != null) {
            messageView.setText(msg);
        }
    }

    private void prependMessage(String prefix) {
        if (messageView != null) {
            messageView.setText(prefix
                    + messageView.getText());
        }
    }

    private void speak(String prompt) {
        if (prompt == null || prompt.isEmpty()
                || prompt.equals(lastSpoken)) {
            return;
        }
        lastSpoken = prompt;
        try {
            if (ttsReady && tts != null) {
                tts.speak(prompt,
                        android.speech.tts.TextToSpeech
                                .QUEUE_FLUSH,
                        null, "calibration-3.307");
            }
        } catch (Throwable ignored) {
        }
    }

    /** {swing, count, spanMs, sigma} last 2s. */
    private float[] windowStats() {
        long now = SystemClock.uptimeMillis();
        ArrayList<Float> vals = new ArrayList<>();
        double first = Double.NaN;
        double last = Double.NaN;
        for (double[] s : recent) {
            if (now - (long) s[0] <= CAPTURE_WINDOW_MS) {
                if (Double.isNaN(first)) first = s[0];
                last = s[0];
                vals.add((float) s[1]);
            }
        }
        float[] arr = new float[vals.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = vals.get(i);
        }
        return new float[]{swing307(arr), arr.length,
                arr.length < 2 ? 0f
                        : (float) (last - first),
                sigma307(arr)};
    }

    private void onTick() {
        try {
            long now = SystemClock.uptimeMillis();
            if (capturing != 0
                    && now - captureStartMs
                            >= CAPTURE_WINDOW_MS) {
                finishCapture();
                return;
            }
            if (autoCapture && capturing == 0
                    && hasBarometer) {
                float[] w = windowStats();
                float limit = PressureResolution
                        .stableSwingLimitHpa(
                                tracker.quantumHpa(),
                                w[3]);
                boolean still = !hasAccel || calStill;
                boolean stable = HandsFreeMachine
                        .stableReading(still, w[0],
                                (int) w[1], (long) w[2],
                                limit)
                        && Float.isFinite(pressure);
                int next = !Float.isFinite(groundHpa)
                        ? 1
                        : !Float.isFinite(headHpa)
                                ? 2 : 0;
                if (next == 0) {
                    autoCapture = false;
                } else if (!stable) {
                    autoStableSinceMs = -1;
                } else {
                    if (autoStableSinceMs < 0) {
                        autoStableSinceMs = now;
                    } else if (now - autoStableSinceMs
                            >= AUTO_STABLE_MS) {
                        autoStableSinceMs = -1;
                        startCapture(next);
                        return;
                    }
                }
            }
            refresh();
        } catch (Throwable t) {
            crumb("tick-failed " + t);
        }
    }

    private static String fmt(float v) {
        return Float.isFinite(v)
                ? String.format(Locale.US, "%.3f", v)
                : "--";
    }

    private static String fmt5(float v) {
        return Float.isFinite(v)
                ? String.format(Locale.US, "%.5f", v)
                : "--";
    }

    private void refresh() {
        if (title == null) return;
        long now = SystemClock.uptimeMillis();
        title.setText("Calibrate pressure "
                + "(ground to head)");
        if (!hasBarometer) {
            promptView.setText(noBarometerText()
                    + (sensorError.isEmpty() ? ""
                            : "\n" + sensorError));
        } else if (capturing != 0) {
            promptView.setText("Capturing "
                    + (capturing == 1 ? "ground"
                            : "head")
                    + "... hold that position.");
        } else if (!Float.isFinite(groundHpa)
                && !Float.isFinite(headHpa)) {
            promptView.setText("Hold the phone at "
                    + "its lowest position (nearest "
                    + "the ground) and tap Capture "
                    + "ground. Then highest position "
                    + "(nearest your head), Capture "
                    + "head. Either order works; "
                    + "each capture is a 2-second "
                    + "median.");
        } else if (!Float.isFinite(headHpa)) {
            promptView.setText("Ground captured. "
                    + "Raise to the highest position "
                    + "(nearest your head) and tap "
                    + "Capture head.");
        } else if (!Float.isFinite(groundHpa)) {
            promptView.setText("Head captured. "
                    + "Lower to the lowest position "
                    + "(nearest the ground) and tap "
                    + "Capture ground.");
        } else {
            int verdict = classifyRange307(groundHpa,
                    headHpa);
            promptView.setText(verdict == RANGE_OK
                    ? "Calibrated and saved. Test: "
                            + "move between ground "
                            + "(0%) and head (100%); "
                            + "each submenu band is "
                            + "20%. Recapture either "
                            + "end to redo it."
                    : guidance307(verdict, groundHpa,
                            headHpa));
        }

        float[] w = windowStats();
        long ageMs = lastPressureMs < 0 ? -1
                : now - lastPressureMs;
        float rate = w[2] > 0 && w[1] >= 2
                ? (w[1] - 1) * 1000f / w[2]
                : tracker.rateHz();
        liveView.setText(String.format(Locale.US,
                "Barometer: %s%s\n"
                        + "Live pressure: %s hPa "
                        + "(%s)\n"
                        + "Samples: %d total, %d in "
                        + "last 2s, rate %.1f Hz\n"
                        + "Still: %s  pressure swing "
                        + "(2s) %s hPa, sigma %s hPa\n"
                        + "Pitch %s deg, pitch rate "
                        + "%s deg/s",
                hasBarometer ? "present -- "
                        + sensorName : "ABSENT",
                hasBarometer
                        ? String.format(Locale.US,
                                "\nresolution %.5f hPa, "
                                        + "max range "
                                        + "%.1f, min "
                                        + "delay %d us, "
                                        + "requested "
                                        + "period %d us, "
                                        + "quantum %s hPa",
                                sensorResolution,
                                sensorMaxRange,
                                sensorMinDelayUs,
                                requestedPeriodUs,
                                fmt5(tracker
                                        .quantumHpa()))
                        : "",
                fmt5(pressure),
                !hasBarometer ? "no sensor"
                        : pressureSamples == 0
                                ? "waiting for first "
                                        + "sample, "
                                        + (now - openedMs)
                                                / 1000
                                        + "s so far"
                                : "last sample "
                                        + ageMs
                                        + " ms ago",
                pressureSamples, (int) w[1], rate,
                !hasAccel
                        ? "no accelerometer -- "
                                + "judged by pressure "
                                + "swing only"
                        : calStill ? "still"
                                : "moving",
                fmt5(w[0]), fmt5(w[3]),
                fmt(pitch), fmt(pitchRateDegSec)));

        capturedView.setText(capturedText());
        float pos = positionPercent307(pressure,
                displayGround(), displayHead());
        positionBar.setProgress(Float.isFinite(pos)
                ? Math.round(pos) : 0);

        boolean busy = capturing != 0;
        groundButton.setEnabled(hasBarometer && !busy);
        headButton.setEnabled(hasBarometer && !busy);
        groundButton.setText(Float.isFinite(groundHpa)
                ? "Recapture ground (lowest position)"
                : "Capture ground (lowest position)");
        headButton.setText(Float.isFinite(headHpa)
                ? "Recapture head (highest position)"
                : "Capture head (highest position)");
        cancelCaptureButton.setVisibility(busy
                ? View.VISIBLE : View.GONE);
        swapButton.setVisibility(classifyRange307(
                groundHpa, headHpa) == RANGE_REVERSED
                ? View.VISIBLE : View.GONE);
        autoButton.setText(autoLabel());
        autoButton.setEnabled(hasBarometer && !busy);
        saveButton.setEnabled(hasBarometer && !busy
                && classifyRange307(groundHpa, headHpa)
                        == RANGE_OK);
        if (busy) {
            captureProgress.setVisibility(View.VISIBLE);
            captureProgress.setProgress((int) Math.min(
                    100, (now - captureStartMs) * 100
                            / CAPTURE_WINDOW_MS));
        } else {
            captureProgress.setVisibility(View.GONE);
        }
    }

    /** Captured pair if usable, else saved pair. */
    private float displayGround() {
        return classifyRange307(groundHpa, headHpa)
                == RANGE_OK ? groundHpa
                : savedGroundHpa;
    }

    private float displayHead() {
        return classifyRange307(groundHpa, headHpa)
                == RANGE_OK ? headHpa : savedHeadHpa;
    }

    private String capturedText() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US,
                "Captured ground: %s hPa (0%%)\n"
                        + "Captured head: %s hPa "
                        + "(100%%)\n",
                fmt(groundHpa), fmt(headHpa)));
        int verdict = classifyRange307(groundHpa,
                headHpa);
        if (verdict == RANGE_OK
                || verdict == RANGE_REVERSED
                || verdict == RANGE_TOO_SMALL) {
            sb.append(String.format(Locale.US,
                    "Range: %.3f hPa (minimum "
                            + "usable %.2f)%s\n",
                    rangeHpa307(groundHpa, headHpa),
                    MIN_USABLE_RANGE_HPA,
                    verdict == RANGE_OK ? ""
                            : verdict == RANGE_REVERSED
                                    ? " -- REVERSED"
                                    : " -- TOO SMALL"));
        }
        float g = displayGround();
        float h = displayHead();
        if (classifyRange307(g, h) == RANGE_OK) {
            float range = rangeHpa307(g, h);
            int sens = RingZoom
                    .pressureSensitivityPct305(this);
            float required = requiredDelta307(range,
                    sens, tracker.quantumHpa(),
                    captureSigma());
            float pos = positionPercent307(pressure,
                    g, h);
            sb.append(String.format(Locale.US,
                    "%s ground %.3f hPa, head "
                            + "%.3f hPa\n"
                            + "Range %.3f hPa, one "
                            + "band (25%%) = %.3f "
                            + "hPa, levels "
                            + "0/25/50/75/100\n"
                            + "Sensitivity %d%% "
                            + "smoothing only; one "
                            + "step needs %.4f hPa "
                            + "(%.1f%% of range)\n"
                            + "Live test position: %s",
                    savedThisVisit
                            || (g == groundHpa
                                    && h == headHpa)
                            ? "Saved" : "Previously "
                                    + "saved",
                    g, h, range, bandHpa307(range),
                    sens, required,
                    required / range * 100f,
                    Float.isFinite(pos)
                            ? String.format(Locale.US,
                                    "%.0f%%", pos)
                            : "--% (no live sample)"));
        } else {
            sb.append("No usable saved calibration. "
                    + "Pressure uses the default "
                    + "range estimate until ground "
                    + "and head are captured.");
        }
        return sb.toString();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        try {
            int type = event.sensor.getType();
            long now = SystemClock.uptimeMillis();
            if (type == Sensor.TYPE_PRESSURE
                    && event.values.length > 0) {
                pressure = event.values[0];
                tracker.onSample(pressure,
                        event.timestamp);
                pressureSamples++;
                lastPressureMs = now;
                recent.addLast(new double[]{now,
                        pressure});
                while (!recent.isEmpty()
                        && now - (long) recent
                                .peekFirst()[0]
                                > RECENT_KEEP_MS) {
                    recent.removeFirst();
                }
                if (capturing != 0) {
                    captureSamples.add(pressure);
                }
            } else if (type == Sensor.TYPE_ACCELEROMETER
                    && event.values.length >= 3) {
                float ax = event.values[0];
                float ay = event.values[1];
                float az = event.values[2];
                pitch = RingZoom.pitchDeg(ax, ay, az);
                float mag = (float) Math.sqrt(
                        ax * ax + ay * ay + az * az);
                if (Float.isFinite(lastPitch)
                        && lastPitchMs > 0
                        && now > lastPitchMs) {
                    pitchRateDegSec = Math.abs(
                            pitch - lastPitch) * 1000f
                            / (now - lastPitchMs);
                }
                lastPitch = pitch;
                lastPitchMs = now;
                boolean quiet = Math.abs(mag - 9.81f)
                        < 0.6f
                        && (!Float.isFinite(
                                pitchRateDegSec)
                                || pitchRateDegSec < 5f);
                boolean motion = Math.abs(mag - 9.81f)
                        > 1.2f
                        || (Float.isFinite(
                                pitchRateDegSec)
                                && pitchRateDegSec > 15f);
                if (motion) {
                    calStill = false;
                    quietSinceMs = -1;
                } else if (!quiet) {
                    quietSinceMs = -1;
                } else {
                    if (quietSinceMs < 0) {
                        quietSinceMs = now;
                    }
                    if (now - quietSinceMs >= 400L) {
                        calStill = true;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor,
            int accuracy) {}
}
