/* M1 provenance: exact-patch-java. Verbatim from patches/src/HeightFusion.java. Baseline 3.294/499. */
package app.control.launcher;

/**
 * Gyroscope + gravity + barometer height/depth
 * fusion (3.194, Tim: "utilize the gyroscope and
 * gravity sensor to get more accurate
 * depth/height").
 *
 * Why: barometric pressure alone is noisy at the
 * 0.01 hPa step scale (~8 cm of height) and lags;
 * the gravity sensor gives a clean up-vector /
 * pitch, the gyroscope tracks fast orientation
 * change between gravity samples, and linear
 * acceleration projected on the up-vector gives a
 * short-term vertical displacement estimate.
 * None of those is trustworthy alone for long
 * (double integration drifts in seconds), so this
 * is a complementary / steady-state Kalman filter:
 *
 *   predict:  height += vel*dt, vel += aVert*dt
 *             (aVert = linear accel along up)
 *   correct:  barometric height (absolute, slow,
 *             tau ~0.9 s) pulls height + vel back;
 *             gravity pitch proxy (calibrated
 *             pitch range <-> arm range) pulls
 *             weakly (tau ~2.5 s)
 *   ZUPT:     stillness (gyro quiet + accel mag
 *             ~9.81 + pressure stable) forces
 *             vel = 0, anchors height to the
 *             barometer, and re-estimates gyro bias
 *
 * Orientation: the up-vector is propagated with
 * the bias-corrected gyroscope
 * (du/dt = -omega x u, world up is fixed) and
 * corrected toward the gravity sensor vector
 * (complementary, tau ~0.35 s), so tilt pitch is
 * fast and drift-free. Without a gravity sensor
 * the accelerometer low-pass stands in; without
 * a gyroscope the gravity vector is used raw;
 * without pressure the inertial estimate is
 * leaky and bounded. Every input is optional.
 *
 * Height is relative to the 50% midpoint capture
 * (3.193 model): resetMidpoint() zeroes height /
 * velocity where the phone is; the next pressure
 * capture sets the barometric midpoint. Positive
 * height = pulled closer / raised = forward.
 * Pure Java, harness-tested with simulated
 * sensors (raise, lower, still, noise, drift,
 * missing sensors).
 */
public final class HeightFusion {

    /** hPa per metre of height (~0.12). */
    public static final float HPA_PER_METER = 0.12f;
    public static final float GRAVITY = 9.81f;
    /** Height clamp: arm range plus overshoot. */
    public static final float MAX_HEIGHT_M = 1.2f;
    /** Velocity clamp, m/s. */
    public static final float MAX_VEL_MPS = 2.5f;
    /** Stillness: gyro magnitude ceiling, rad/s. */
    public static final float STILL_GYRO_RAD = 0.06f;
    /** Stillness: |accel|-g ceiling, m/s^2. */
    public static final float STILL_ACCEL_DEV = 0.35f;
    /** Stillness must hold this long for ZUPT. */
    public static final long STILL_MS = 300L;

    // Calibration profile (loaded by RingZoom).
    /** Calibrated ground->face arm range, metres. */
    public float armRangeM = 0.44f;
    /** Signed pitch change ground->face, degrees. */
    public float pitchRangeDeg = 0f;
    /** Pressure step that is one depth step, hPa. */
    public float stepHpa = 0.01f;
    /** Invert forward/back (pressure invert pref). */
    public boolean invert;
    /** Stored gyro bias from calibration, rad/s. */
    public float biasX, biasY, biasZ;
    // 3.348 depth-sensor toggles (DepthSensors348):
    // gate depth contributions only; orientation for
    // tilt/perspective keeps updating.
    public boolean useBarometer = true;
    public boolean useGravity = true;
    public boolean useGyroscope = true;
    public boolean useAccelerometer = true;
    public boolean usePitchProxy = true;

    // Filter state.
    private float heightM;
    private float velMps;
    private float upX, upY, upZ = 1f;
    private boolean upInit;
    private float midPressure = Float.NaN;
    private float smoothPressure = Float.NaN;
    private float baroHeightM = Float.NaN;
    private float midPitchDeg = Float.NaN;
    private float pitchDeg = Float.NaN;
    private float rollDeg = Float.NaN;
    private boolean still;
    private long quietSinceMs = -1;
    private long lastGyroMs = -1;
    private long lastAccelMs = -1;
    private long lastPressureMs = -1;
    private float lastGyroMag = Float.NaN;
    private float lastAccelDev = Float.NaN;
    private boolean sawGravity;
    private boolean sawGyro;
    private boolean sawPressure;
    private int zuptCount;

    public HeightFusion() {}

    /** Configure from the calibration profile. */
    public void configure(float armRangeHpa,
            float pitchRangeDeg, float stepHpa,
            boolean invert, float biasX, float biasY,
            float biasZ) {
        if (Float.isFinite(armRangeHpa)
                && armRangeHpa > 0.005f) {
            this.armRangeM = Math.max(0.1f, Math.min(
                    1.5f, armRangeHpa / HPA_PER_METER));
        }
        this.pitchRangeDeg = Float.isFinite(
                pitchRangeDeg) ? pitchRangeDeg : 0f;
        if (Float.isFinite(stepHpa) && stepHpa > 0f) {
            this.stepHpa = stepHpa;
        }
        this.invert = invert;
        this.biasX = saneBias(biasX);
        this.biasY = saneBias(biasY);
        this.biasZ = saneBias(biasZ);
    }

    private static float saneBias(float v) {
        return Float.isFinite(v)
                ? Math.max(-0.2f, Math.min(0.2f, v))
                : 0f;
    }

    /**
     * 50% midpoint reset (every menu change): height
     * and velocity zero where the phone is now;
     * barometric midpoint re-captured from the next
     * pressure sample (or setMidpointPressure when
     * the DepthStepper zero capture completes).
     * Orientation/bias are kept: they are absolute.
     */
    public void resetMidpoint() {
        heightM = 0f;
        velMps = 0f;
        midPressure = Float.NaN;
        baroHeightM = Float.NaN;
        midPitchDeg = pitchDeg;
        quietSinceMs = -1;
        still = false;
    }

    /** Barometric midpoint from zero capture. */
    public void setMidpointPressure(float hpa) {
        if (Float.isFinite(hpa) && hpa > 300f
                && hpa < 1200f) {
            midPressure = hpa;
            if (Float.isNaN(smoothPressure)) {
                smoothPressure = hpa;
            }
            baroHeightM = (midPressure
                    - smoothPressure) / HPA_PER_METER;
        }
    }

    // ---- sensor inputs (timestamps: uptime ms) ----

    /**
     * Gravity sensor (TYPE_GRAVITY): clean gravity
     * vector, no linear acceleration. Corrects the
     * gyro-propagated up-vector and pitch.
     */
    public void onGravity(float gx, float gy,
            float gz, long nowMs) {
        if (!finite3(gx, gy, gz)) return;
        float mag = mag3(gx, gy, gz);
        if (mag < 5f || mag > 15f) return;
        sawGravity = true;
        correctUp(gx / mag, gy / mag, gz / mag,
                0.35f, nowMs, true);
    }

    /**
     * Gyroscope (TYPE_GYROSCOPE), rad/s: propagates
     * the up-vector between gravity samples so
     * pitch/tilt is fast; bias-corrected, bias
     * re-estimated while still (ZUPT).
     */
    public void onGyro(float wx, float wy, float wz,
            long nowMs) {
        if (!finite3(wx, wy, wz)) return;
        sawGyro = true;
        if (!useGyroscope) lastGyroMag = Float.NaN;
        float cx = wx - biasX;
        float cy = wy - biasY;
        float cz = wz - biasZ;
        lastGyroMag = mag3(cx, cy, cz);
        if (still) {
            // At rest the reading IS the bias.
            float f = 0.02f;
            biasX = saneBias(biasX + (wx - biasX) * f);
            biasY = saneBias(biasY + (wy - biasY) * f);
            biasZ = saneBias(biasZ + (wz - biasZ) * f);
        }
        long dtMs = lastGyroMs < 0 ? 0
                : nowMs - lastGyroMs;
        lastGyroMs = nowMs;
        if (!upInit || dtMs <= 0 || dtMs > 250) return;
        float dt = dtMs / 1000f;
        // du/dt = -omega x u (world up fixed).
        float dx = -(cy * upZ - cz * upY) * dt;
        float dy = -(cz * upX - cx * upZ) * dt;
        float dz = -(cx * upY - cy * upX) * dt;
        upX += dx; upY += dy; upZ += dz;
        normalizeUp();
        updatePitchRoll();
    }

    /**
     * Accelerometer (TYPE_ACCELEROMETER): linear
     * acceleration = accel - gravity; its vertical
     * component drives the predict step. Also the
     * gravity stand-in when no gravity sensor.
     */
    public void onAccel(float ax, float ay, float az,
            long nowMs) {
        if (!finite3(ax, ay, az)) return;
        float mag = mag3(ax, ay, az);
        lastAccelDev = Math.abs(mag - GRAVITY);
        long dtMs = lastAccelMs < 0 ? 0
                : nowMs - lastAccelMs;
        lastAccelMs = nowMs;
        if (!sawGravity && mag > 5f && mag < 15f
                && lastAccelDev < 1.5f) {
            // Low-pass accel = gravity estimate.
            correctUp(ax / mag, ay / mag, az / mag,
                    0.6f, nowMs, false);
        }
        updateStillness(nowMs);
        if (dtMs <= 0 || dtMs > 250) return;
        float dt = dtMs / 1000f;
        if (still) {
            // Zero-velocity update: kill drift.
            velMps = 0f;
            return;
        }
        if (!upInit || !useAccelerometer) return;
        float lx = ax - upX * GRAVITY;
        float ly = ay - upY * GRAVITY;
        float lz = az - upZ * GRAVITY;
        float aVert = lx * upX + ly * upY + lz * upZ;
        // Deadzone + clamp: hand tremor / taps must
        // not integrate into phantom height.
        if (Math.abs(aVert) < 0.25f) aVert = 0f;
        aVert = Math.max(-6f, Math.min(6f, aVert));
        velMps += aVert * dt;
        // Leak: inertial velocity is only trusted
        // short-term; barometer owns the long term.
        velMps *= (float) Math.exp(-dt / 0.9f);
        velMps = Math.max(-MAX_VEL_MPS,
                Math.min(MAX_VEL_MPS, velMps));
        heightM += velMps * dt;
        clampHeight();
    }

    /**
     * Barometer (TYPE_PRESSURE): absolute height
     * reference. Complementary correction of the
     * inertial estimate (steady-state Kalman gains:
     * height tau ~0.9 s, small velocity gain), so
     * fast motion is inertial and settled height
     * is barometric. While still, correction is
     * fast (anchor) and velocity is zeroed.
     */
    public void onPressure(float hpa, long nowMs) {
        if (!useBarometer) return;
        if (!Float.isFinite(hpa) || hpa < 300f
                || hpa > 1200f) {
            return;
        }
        sawPressure = true;
        long dtMs = lastPressureMs < 0 ? 16
                : Math.max(1, Math.min(500,
                        nowMs - lastPressureMs));
        lastPressureMs = nowMs;
        smoothPressure = Float.isNaN(smoothPressure)
                ? hpa : smoothPressure
                        + (hpa - smoothPressure)
                        * (1f - (float) Math.exp(
                                -dtMs / 90f));
        if (Float.isNaN(midPressure)) {
            // First sample after midpoint reset is
            // the 50% point until zero capture lands.
            midPressure = smoothPressure;
        }
        // Still anchor (3.199): while still and
        // inside 0.4 step of the midpoint, creep
        // the barometric midpoint toward current
        // pressure so slow drift cannot accumulate
        // into a phantom height change / menu exit
        // when the phone has not moved. A real
        // few-inch move leaves the band quickly.
        if (still && !Float.isNaN(midPressure)) {
            float stepM = stepHpa / HPA_PER_METER;
            float baro = (midPressure - smoothPressure)
                    / HPA_PER_METER;
            if (Math.abs(baro) < 0.4f * stepM) {
                float kDrift = 1f - (float) Math.exp(
                        -dtMs / 8000f);
                midPressure += (smoothPressure
                        - midPressure) * kDrift;
            }
        }
        baroHeightM = (midPressure - smoothPressure)
                / HPA_PER_METER;
        float err = baroHeightM - heightM;
        // 3.348 pause audit: baro correction tau
        // 900ms lagged threshold crossing (felt as
        // a pause before enter/exit), worst in
        // barometer-only mode. 180ms moving /
        // 140ms still tracks smoothly, no jump:
        // deadzone + candidate hysteresis remain.
        float tau = still ? 140f : 180f;
        float k = 1f - (float) Math.exp(-dtMs / tau);
        heightM += err * k;
        // Velocity learns from persistent error.
        velMps += err * k * 0.35f;
        if (still) velMps = 0f;
        clampHeight();
        correctFromPitch(dtMs);
    }

    /**
     * Gravity pitch proxy: pitch delta from the
     * midpoint pitch across the calibrated pitch
     * range maps to arm-range height. Weak, slow
     * correction only (posture is a proxy, not a
     * measurement); skipped without calibration.
     */
    private void correctFromPitch(long dtMs) {
        if (!usePitchProxy || !useGravity) return;
        if (Math.abs(pitchRangeDeg) < 8f
                || Float.isNaN(midPitchDeg)
                || Float.isNaN(pitchDeg) || still) {
            return;
        }
        float frac = (pitchDeg - midPitchDeg)
                / pitchRangeDeg;
        frac = Math.max(-0.75f, Math.min(0.75f, frac));
        float pitchHeight = frac * armRangeM;
        float k = 1f - (float) Math.exp(-dtMs / 2500f);
        heightM += (pitchHeight - heightM) * k;
        clampHeight();
    }

    // ---- orientation helpers ----

    private void correctUp(float ux, float uy,
            float uz, float tauSec, long nowMs,
            boolean fromGravitySensor) {
        if (!upInit) {
            upX = ux; upY = uy; upZ = uz;
            upInit = true;
            updatePitchRoll();
            if (Float.isNaN(midPitchDeg)) {
                midPitchDeg = pitchDeg;
            }
            return;
        }
        // Complementary: gyro owns fast, gravity
        // owns absolute. Fixed small gain per sample
        // at UI/GAME rates approximates tau.
        float k = fromGravitySensor ? 0.08f : 0.04f;
        upX += (ux - upX) * k;
        upY += (uy - upY) * k;
        upZ += (uz - upZ) * k;
        normalizeUp();
        updatePitchRoll();
    }

    private void normalizeUp() {
        float m = mag3(upX, upY, upZ);
        if (m < 0.001f) {
            upX = 0f; upY = 0f; upZ = 1f;
            return;
        }
        upX /= m; upY /= m; upZ /= m;
    }

    private void updatePitchRoll() {
        // Same conventions as RingZoom.pitchDeg /
        // rollDeg on the gravity vector.
        pitchDeg = RingZoom.pitchDeg(upX, upY, upZ);
        rollDeg = RingZoom.rollDeg(upX, upY, upZ);
    }

    private void updateStillness(long nowMs) {
        boolean quiet = (Float.isNaN(lastGyroMag)
                || lastGyroMag < STILL_GYRO_RAD)
                && (Float.isNaN(lastAccelDev)
                || lastAccelDev < STILL_ACCEL_DEV);
        if (!quiet) {
            quietSinceMs = -1;
            if (still) still = false;
            return;
        }
        if (quietSinceMs < 0) quietSinceMs = nowMs;
        if (!still && nowMs - quietSinceMs >= STILL_MS) {
            still = true;
            velMps = 0f;
            zuptCount++;
        }
    }

    private void clampHeight() {
        float cap = Math.max(0.3f,
                Math.min(MAX_HEIGHT_M, armRangeM * 1.6f));
        heightM = Math.max(-cap, Math.min(cap, heightM));
    }

    private static boolean finite3(float a, float b,
            float c) {
        return Float.isFinite(a) && Float.isFinite(b)
                && Float.isFinite(c);
    }

    private static float mag3(float a, float b,
            float c) {
        return (float) Math.sqrt(a * a + b * b + c * c);
    }

    // ---- outputs ----

    /** Fused height from midpoint, metres (+ up). */
    public float heightM() { return heightM; }

    /** Fused vertical velocity, m/s. */
    public float velocityMps() { return velMps; }

    /** Barometric-only height from midpoint, m. */
    public float baroHeightM() { return baroHeightM; }

    /** Gravity/gyro pitch, degrees (NaN unknown). */
    public float pitchDeg() { return pitchDeg; }

    /** Gravity/gyro roll, degrees (NaN unknown). */
    public float rollDeg() { return rollDeg; }

    public boolean still() { return still; }
    public int zuptCount() { return zuptCount; }
    public boolean sawGravity() { return sawGravity; }
    public boolean sawGyro() { return sawGyro; }
    public boolean sawPressure() { return sawPressure; }

    /** Which sensors actually feed the estimate. */
    public String driver() {
        StringBuilder sb = new StringBuilder();
        if (sawPressure && useBarometer) sb.append("baro");
        if (sawGravity && useGravity) {
            if (sb.length() > 0) sb.append('+');
            sb.append("gravity");
        }
        if (sawGyro && useGyroscope) {
            if (sb.length() > 0) sb.append('+');
            sb.append("gyro");
        }
        return sb.length() == 0 ? "none" : sb.toString();
    }

    /**
     * Depth in steps from the 50% midpoint for a
     * step of stepHpa: height / (step metres).
     * Deadzoned like DepthStepper so rest noise
     * cannot move the ring; invert flips sign.
     */
    public float depthSteps() {
        float stepM = stepHpa / HPA_PER_METER;
        if (!(stepM > 0f)) return 0f;
        float steps = heightM / stepM;
        if (invert) steps = -steps;
        if (Math.abs(steps)
                < RingZoom.DepthStepper.DEADZONE_STEPS) {
            return 0f;
        }
        return steps - Math.signum(steps)
                * RingZoom.DepthStepper.DEADZONE_STEPS;
    }

    /**
     * Depth steps for a different step size (the
     * messages ring steps by arm-range items, the
     * main ring by the 0.01 hPa setting) without
     * reconfiguring the filter.
     */
    public float depthStepsFor(float otherStepHpa) {
        float saved = stepHpa;
        if (Float.isFinite(otherStepHpa)
                && otherStepHpa > 0f) {
            stepHpa = otherStepHpa;
        }
        float steps = depthSteps();
        stepHpa = saved;
        return steps;
    }

    /** Fraction 0..1 of calibrated range (50% mid). */
    public float fraction() {
        if (!(armRangeM > 0f)) return 0.5f;
        float f = 0.5f + heightM / armRangeM;
        return Math.max(0f, Math.min(1f, f));
    }
}
