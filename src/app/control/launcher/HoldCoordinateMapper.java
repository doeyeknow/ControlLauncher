/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class HoldCoordinateMapper {
    public static final int ROTATION_0 = 0;
    public static final int ROTATION_180 = 2;
    public static final int ROTATION_270 = 3;
    public static final int ROTATION_90 = 1;

    private HoldCoordinateMapper() {
    }

    public static float[] map(double d, double d2, int i, int i2, int i3) {
        switch (i) {
            case 1:
                return new float[]{(float) ((1.0d - d2) * ((double) i2)), (float) (d * ((double) i3))};
            case 2:
                return new float[]{(float) ((1.0d - d) * ((double) i2)), (float) ((1.0d - d2) * ((double) i3))};
            case 3:
                return new float[]{(float) (d2 * ((double) i2)), (float) ((1.0d - d) * ((double) i3))};
            default:
                return new float[]{(float) (d * ((double) i2)), (float) (d2 * ((double) i3))};
        }
    }

    public static double radiusNorm(float f, int i, int i2, float f2) {
        int iMin = Math.min(i, i2);
        if (iMin <= 0 || f <= SkyCycle.ICE_SOLID_C) {
            return 0.03d;
        }
        return ((double) (f2 * f)) / ((double) iMin);
    }
}
