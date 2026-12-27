/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class RingMath {
    public static final long DWELL_MS = 1000;
    public static final double FLING_MIN_ITEMS_PER_SEC = 1.2d;
    public static final double SNAP_TAU_SEC = 0.12d;
    public static final double SPIN_TAU_SEC = 0.45d;
    public static final double TILT_DEAD_ZONE_DEG = 4.0d;
    public static final double TILT_MAX_ITEMS_PER_SEC = 14.0d;

    private RingMath() {
    }

    public static double pitchDegrees(double d, double d2, double d3) {
        return Math.toDegrees(Math.atan2(d3, Math.sqrt((d * d) + (d2 * d2))));
    }

    public static double tiltSpeedItemsPerSec(double d) {
        double dAbs = Math.abs(d) - 4.0d;
        if (dAbs <= 0.0d) {
            return 0.0d;
        }
        double d2 = (0.55d * dAbs) + (0.012d * dAbs * dAbs);
        if (d2 > 14.0d) {
            d2 = 14.0d;
        }
        return d < 0.0d ? -d2 : d2;
    }

    public static int selectedIndex(double d, int i) {
        if (i <= 0) {
            return -1;
        }
        int iRound = ((int) Math.round(d)) % i;
        return iRound < 0 ? iRound + i : iRound;
    }

    public static double snapTarget(double d, double d2) {
        if (Math.abs(d2) < 1.2d) {
            return Math.round(d);
        }
        return Math.round(d + (d2 * 0.45d));
    }

    public static float clampCenter(float f, float f2, float f3) {
        return f3 - f2 < f2 ? f3 / 2.0f : Math.max(f2, Math.min(f3 - f2, f));
    }

    public static final class Spin {
        private double offset;
        private int sampleCount;
        private double velocity;
        private double target = Double.NaN;
        private boolean settled = true;
        private long lastStepMs = -1;
        private final double[] sampleOffset = new double[8];
        private final long[] sampleTime = new long[8];

        public double offset() {
            return this.offset;
        }

        public double velocity() {
            return this.velocity;
        }

        public boolean isSettled() {
            return this.settled;
        }

        public void setOffset(double d) {
            this.offset = d;
            this.velocity = 0.0d;
            this.target = Double.NaN;
            this.settled = true;
            this.sampleCount = 0;
        }

        public void beginDrag(long j) {
            this.target = Double.NaN;
            this.settled = false;
            this.velocity = 0.0d;
            this.sampleCount = 0;
            addSample(this.offset, j);
        }

        public void dragTo(double d, long j) {
            this.offset = d;
            addSample(d, j);
            this.velocity = estimateVelocity(j);
        }

        public double release(long j) {
            this.velocity = estimateVelocity(j);
            this.target = RingMath.snapTarget(this.offset, this.velocity);
            this.settled = false;
            this.lastStepMs = j;
            return this.target;
        }

        public void snapTo(double d, long j) {
            this.target = d;
            this.velocity = 0.0d;
            this.settled = false;
            this.lastStepMs = j;
        }

        public boolean step(long j) {
            if (this.settled || Double.isNaN(this.target)) {
                return false;
            }
            double dMax = this.lastStepMs < 0 ? 0.016d : Math.max(0.0d, Math.min(0.05d, (j - this.lastStepMs) / 1000.0d));
            this.lastStepMs = j;
            double d = this.target - this.offset;
            if (Math.abs(d) < 0.001d) {
                this.offset = this.target;
                this.velocity = 0.0d;
                this.settled = true;
                return false;
            }
            double dExp = d * (1.0d - Math.exp((-dMax) / 0.12d));
            this.offset += dExp;
            this.velocity = dMax > 0.0d ? dExp / dMax : 0.0d;
            if (Math.abs(this.target - this.offset) >= 0.001d) {
                return true;
            }
            this.offset = this.target;
            this.velocity = 0.0d;
            this.settled = true;
            return false;
        }

        private void addSample(double d, long j) {
            if (this.sampleCount == this.sampleOffset.length) {
                System.arraycopy(this.sampleOffset, 1, this.sampleOffset, 0, this.sampleOffset.length - 1);
                System.arraycopy(this.sampleTime, 1, this.sampleTime, 0, this.sampleTime.length - 1);
                this.sampleCount--;
            }
            this.sampleOffset[this.sampleCount] = d;
            this.sampleTime[this.sampleCount] = j;
            this.sampleCount++;
        }

        private double estimateVelocity(long j) {
            if (this.sampleCount < 2) {
                return 0.0d;
            }
            int i = this.sampleCount - 1;
            for (int i2 = 0; i2 < this.sampleCount; i2++) {
                if (j - this.sampleTime[i2] <= 120) {
                    i = i2;
                    break;
                }
            }
            double d = (j - this.sampleTime[i]) / 1000.0d;
            if (d <= 0.001d) {
                return 0.0d;
            }
            return Math.max(-24.0d, Math.min(24.0d, (this.offset - this.sampleOffset[i]) / d));
        }
    }

    public static final class Dwell {
        private float anchorX;
        private float anchorY;
        private final long durationMs;
        private boolean fired;
        private long startMs;
        private final float tolerancePx;
        private boolean tracking;

        public Dwell(long j, float f) {
            this.durationMs = j;
            this.tolerancePx = f;
        }

        public void start(float f, float f2, long j) {
            this.tracking = true;
            this.fired = false;
            this.anchorX = f;
            this.anchorY = f2;
            this.startMs = j;
        }

        public boolean update(float f, float f2, long j) {
            if (!this.tracking) {
                return false;
            }
            if (this.fired) {
                return true;
            }
            float f3 = f - this.anchorX;
            float f4 = f2 - this.anchorY;
            if ((f3 * f3) + (f4 * f4) > this.tolerancePx * this.tolerancePx) {
                this.anchorX = f;
                this.anchorY = f2;
                this.startMs = j;
                return false;
            }
            if (j - this.startMs < this.durationMs) {
                return false;
            }
            this.fired = true;
            return true;
        }

        public float progress(long j) {
            if (!this.tracking) {
                return SkyCycle.ICE_SOLID_C;
            }
            if (this.fired) {
                return 1.0f;
            }
            return Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, (j - this.startMs) / this.durationMs));
        }

        public boolean isTracking() {
            return this.tracking;
        }

        public boolean isFired() {
            return this.fired;
        }

        public void reset() {
            this.tracking = false;
            this.fired = false;
        }
    }

    public static final class Gesture {
        private float morphX;
        private float morphY;
        private boolean morphed;
        private boolean movedAfterMorph;
        private final float tolerancePx;

        public Gesture(float f) {
            this.tolerancePx = f;
        }

        public void begin() {
            this.morphed = false;
            this.movedAfterMorph = false;
        }

        public void onMorph(float f, float f2) {
            this.morphed = true;
            this.movedAfterMorph = false;
            this.morphX = f;
            this.morphY = f2;
        }

        public void onMove(float f, float f2) {
            if (this.morphed && !this.movedAfterMorph) {
                float f3 = f - this.morphX;
                float f4 = f2 - this.morphY;
                if ((f3 * f3) + (f4 * f4) > this.tolerancePx * this.tolerancePx) {
                    this.movedAfterMorph = true;
                }
            }
        }

        public boolean wasMorphed() {
            return this.morphed;
        }

        public boolean isMorphFresh() {
            return this.morphed && !this.movedAfterMorph;
        }

        public boolean releaseChooses(boolean z) {
            if (!z) {
                return false;
            }
            if (this.morphed && !this.movedAfterMorph) {
                return false;
            }
            return true;
        }
    }
}
