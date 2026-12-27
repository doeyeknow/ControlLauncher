/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

public final class PowerSaverPolicy {
    public static final float STRIP_FRACTION = 0.2f;
    public static final int THRESHOLD_PCT = 5;

    private PowerSaverPolicy() {
    }

    public static int levelPercent(int i, int i2) {
        if (i < 0 || i2 <= 0) {
            return -1;
        }
        int iRound = (int) Math.round((((double) i) * 100.0d) / ((double) i2));
        if (iRound < 0) {
            return 0;
        }
        return Math.min(iRound, 100);
    }

    public static boolean autoShouldEnable(int i, boolean z, boolean z2, int i2) {
        if (!z2 || z || i < 0 || i > 5) {
            return false;
        }
        return i2 < 0 || i2 > 5;
    }

    public static boolean shouldExitForCharging(boolean z) {
        return z;
    }

    public static int stripHeightPx(int i) {
        if (i <= 0) {
            return 0;
        }
        return Math.max(1, Math.round(i * 0.2f));
    }
}
