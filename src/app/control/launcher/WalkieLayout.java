/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class WalkieLayout {
    public static final int ACCESS_MARGIN_DP = 6;
    public static final int ACCESS_ROW_DP = 36;
    public static final int BODY_PAD_BOTTOM_DP = 10;
    public static final int BODY_PAD_TOP_DP = 10;
    public static final int CHANNEL_RING_MIN_DP = 170;
    public static final int DISPLAY_DP = 88;
    public static final int HEADER_DP = 32;
    public static final int HIDDEN_SLIDER_DP = 36;
    public static final int MAX_STATUS_LINES = 3;
    public static final int PAGE_PAD_BOTTOM_DP = 4;
    public static final int PAGE_PAD_TOP_DP = 8;
    public static final int PTT_SIDE_DP = 128;
    public static final int STATUS_LINE_DP = 18;
    public static final int STATUS_MARGIN_DP = 6;

    private WalkieLayout() {
    }

    public static int faceTotalDp(int i) {
        return (Math.max(0, Math.min(3, i)) * 18) + 328 + 36 + 6;
    }

    public static int ringHeightDp(int i, int i2) {
        return Math.max(CHANNEL_RING_MIN_DP, i - (faceTotalDp(i2) - CHANNEL_RING_MIN_DP));
    }

    public static boolean fits(int i, int i2) {
        return faceTotalDp(i2) <= i;
    }
}
