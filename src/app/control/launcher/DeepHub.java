/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class DeepHub {
    private static final int[] GLYPHS = {10, 3, 5, 11, 13, 6, 12, 7, 6, 3, 8, 5, 15, 12, 6, 13, 12, 13};
    public static final int GROUP_COUNT = 18;

    private DeepHub() {
    }

    public static int glyphForGroup(int i) {
        if (i < 0 || i >= GLYPHS.length) {
            return 13;
        }
        return GLYPHS[i];
    }
}
