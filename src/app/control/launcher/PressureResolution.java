/* M1 provenance: exact-patch-java. Verbatim from patches/src/PressureResolution.java. Baseline 3.294/499. */
package app.control.launcher;

import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import java.util.TreeSet;

/**
 * Maximum-resolution pressure use (3.199, Tim:
 * calibration doesn't work; use the pressure to
 * the maximum resolution the sensor offers).
 *
 * What limits resolution on Android, and what we
 * do about each:
 * 1. Sampling period: SENSOR_DELAY_GAME asks for
 *    ~20ms, but the HAL clamps to the sensor's
 *    minDelay. We register with an explicit period
 *    of sensor.getMinDelay() microseconds (0 =
 *    SENSOR_DELAY_FASTEST when minDelay is 0) and
 *    maxReportLatency 0, so no batching delay is
 *    added. That is the fastest rate the sensor
 *    itself offers; asking faster cannot create
 *    samples the hardware does not produce.
 * 2. Quantization: values arrive as float hPa.
 *    The sensor's reported resolution
 *    (getResolution) may be coarser or finer than
 *    the actual step between distinct reported
 *    values, so we MEASURE the quantum: the
 *    smallest gap between distinct raw values
 *    seen (Tracker).
 * 3. Noise: a single sample's noise sigma can be
 *    several quanta. Oversampling -- averaging N
 *    raw samples in double precision -- cuts the
 *    noise of the mean to sigma/sqrt(N), which is
 *    how sub-quantum, sub-noise steps become
 *    usable. All captures/means here are double;
 *    float only at the pref/display edge (float
 *    ulp at ~1000 hPa is ~0.00006 hPa, not the
 *    limit; sensor quantum/noise are).
 * 4. Step size: a menu-depth step must clear
 *    quantization AND the noise of the decision
 *    mean: step = max(reported resolution,
 *    measured quantum, K * sigma/sqrt(N)) with
 *    N = samples in the sustain window at the
 *    measured rate. Calibration measures all of
 *    these on the actual device and saves the
 *    resulting step; nothing is assumed from the
 *    model name.
 */
public final class PressureResolution {

    /** Noise multiplier for a reliable step. */
    public static final float STEP_NOISE_K = 6f;
    /** Sustain window a depth decision averages. */
    public static final long DECISION_WINDOW_MS = 250L;

    private PressureResolution() {}

    /**
     * Register a pressure listener at the fastest
     * rate the sensor offers: explicit period =
     * minDelay us, maxReportLatency 0 (no batching
     * hold-back). Falls back to SENSOR_DELAY_GAME
     * if the explicit registration is refused.
     * Returns the period requested (us), -1 on
     * failure. Only call while the surface using
     * pressure is active (ring/calibration/
     * messages/return watcher), as before.
     */
    public static int registerFastest(
            SensorManager manager,
            SensorEventListener listener, Sensor sensor) {
        if (manager == null || listener == null
                || sensor == null) {
            return -1;
        }
        int periodUs = Math.max(0, sensor.getMinDelay());
        try {
            if (manager.registerListener(listener, sensor,
                    periodUs, 0)) {
                return periodUs;
            }
        } catch (Throwable ignored) {
        }
        try {
            return manager.registerListener(listener,
                    sensor, SensorManager.SENSOR_DELAY_GAME)
                    ? SensorManager.SENSOR_DELAY_GAME : -1;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    /** Samples expected in a window at a rate. */
    public static float samplesInWindow(float rateHz,
                                        long windowMs) {
        if (!Float.isFinite(rateHz) || rateHz <= 0f
                || windowMs <= 0) {
            return 1f;
        }
        return Math.max(1f, rateHz * windowMs / 1000f);
    }

    /** Noise of an oversampled mean: sigma/sqrt(N). */
    public static float meanSigma(float sigmaHpa,
                                  float samples) {
        if (!Float.isFinite(sigmaHpa) || sigmaHpa < 0f) {
            return 0f;
        }
        float n = Float.isFinite(samples) && samples > 1f
                ? samples : 1f;
        return (float) (sigmaHpa / Math.sqrt(n));
    }

    /**
     * Smallest reliable depth step (hPa) from the
     * measured sensor properties: must clear the
     * reported resolution, the measured quantum,
     * and K times the noise of the decision mean.
     * Clamped to the depth-step slider range.
     * Pure, harness-tested.
     */
    public static float recommendedStepHpa(
            float reportedResolutionHpa,
            float measuredQuantumHpa, float sigmaHpa,
            float rateHz) {
        // Floor at ~3 inches (0.009 hPa): maximum
        // resolution is used to DETECT height
        // accurately, not to make the step tiny --
        // Tim: enter raised a few inches, back
        // lowered a few inches, no jumping.
        float step = 0.009f;
        if (Float.isFinite(reportedResolutionHpa)) {
            step = Math.max(step, reportedResolutionHpa);
        }
        if (Float.isFinite(measuredQuantumHpa)) {
            step = Math.max(step, measuredQuantumHpa);
        }
        float n = samplesInWindow(rateHz,
                DECISION_WINDOW_MS);
        step = Math.max(step, STEP_NOISE_K
                * meanSigma(sigmaHpa, n));
        return RingZoom.clampDepthStepHpa(step);
    }

    /**
     * Swing (max-min) allowed while declaring a
     * still capture: adaptive to the actual
     * sensor instead of a fixed 0.010 hPa that a
     * noisy/coarse barometer can never satisfy.
     * Floor keeps the old strictness on a clean
     * sensor; ceiling keeps movement out.
     * Pure, harness-tested.
     */
    public static float stableSwingLimitHpa(
            float measuredQuantumHpa, float sigmaHpa) {
        float limit = 0.010f;
        if (Float.isFinite(measuredQuantumHpa)) {
            limit = Math.max(limit,
                    measuredQuantumHpa * 2.5f);
        }
        if (Float.isFinite(sigmaHpa) && sigmaHpa > 0f) {
            // Still-window swing of Gaussian noise
            // over tens of samples is ~4-5 sigma.
            limit = Math.max(limit, sigmaHpa * 5f);
        }
        return Math.min(0.060f, limit);
    }

    /** Stddev of samples (double math), NaN if <2. */
    public static double sigmaOf(double[] values,
                                 int count) {
        if (values == null || count < 2
                || count > values.length) {
            return Double.NaN;
        }
        double mean = 0;
        for (int i = 0; i < count; i++) mean += values[i];
        mean /= count;
        double var = 0;
        for (int i = 0; i < count; i++) {
            double d = values[i] - mean;
            var += d * d;
        }
        return Math.sqrt(var / (count - 1));
    }

    /**
     * Live tracker for the actual device sensor:
     * measured rate (from event timestamps, not
     * arrival jitter), distinct-value quantum,
     * sample count. Pure except timestamps are
     * supplied by the caller.
     */
    public static final class Tracker {
        private final TreeSet<Float> distinct =
                new TreeSet<>();
        private long count;
        private long lastEventNs = -1;
        private double intervalNsEma = Double.NaN;
        private float lastRaw = Float.NaN;

        public void onSample(float rawHpa, long eventNs) {
            if (!Float.isFinite(rawHpa)) return;
            count++;
            lastRaw = rawHpa;
            if (distinct.size() < 8192) {
                distinct.add(rawHpa);
            }
            if (eventNs > 0) {
                if (lastEventNs > 0
                        && eventNs > lastEventNs) {
                    double dt = eventNs - lastEventNs;
                    // Ignore pauses (surface switch,
                    // sensor restart) in the rate.
                    if (dt < 2_000_000_000.0) {
                        intervalNsEma = Double.isNaN(
                                intervalNsEma) ? dt
                                : intervalNsEma
                                        + (dt
                                                - intervalNsEma)
                                                * 0.1;
                    }
                }
                lastEventNs = eventNs;
            }
        }

        public long count() { return count; }
        public float lastRaw() { return lastRaw; }
        public int distinctCount() {
            return distinct.size();
        }

        /** Measured sample rate Hz, NaN if unknown. */
        public float rateHz() {
            return Double.isNaN(intervalNsEma)
                    || intervalNsEma <= 0 ? Float.NaN
                    : (float) (1_000_000_000.0
                            / intervalNsEma);
        }

        /**
         * Measured quantum: smallest gap between
         * distinct raw values seen, NaN until at
         * least two distinct values. Gaps at float
         * ulp scale are ignored as representation
         * noise, not sensor steps.
         */
        public float quantumHpa() {
            if (distinct.size() < 2) return Float.NaN;
            float best = Float.NaN;
            Float prev = null;
            for (Float v : distinct) {
                if (prev != null) {
                    float gap = v - prev;
                    if (gap > 0.00005f
                            && (Float.isNaN(best)
                                    || gap < best)) {
                        best = gap;
                    }
                }
                prev = v;
            }
            return best;
        }
    }
}
