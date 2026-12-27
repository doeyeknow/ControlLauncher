/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class TranscriptScroll {
    public static final int CAP = 120000;
    public static final int KEEP = 100000;
    public static final String TRIM_MARKER = "[earlier output trimmed]\n";

    private TranscriptScroll() {
    }

    public static boolean atBottom(int i, int i2, int i3, int i4) {
        return (i + i3) + Math.max(0, i4) >= i2;
    }

    public static String trim(String str, int i, int i2) {
        if (str == null) {
            return "";
        }
        if (str.length() <= i) {
            return str;
        }
        return TRIM_MARKER + str.substring(str.length() - Math.max(0, Math.min(i2, str.length())));
    }
}
