/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class AdbShell {
    public static final String TOKEN_MASK = "<bridge token>";

    private AdbShell() {
    }

    public static String redact(String str, String str2) {
        if (str == null) {
            return "";
        }
        return (str2 == null || str2.length() < 8 || str.indexOf(str2) < 0) ? str : str.replace(str2, TOKEN_MASK);
    }

    public static String echoLine(String str, String str2) {
        return "$ " + redact(str, str2);
    }

    public static boolean shouldRecord(String str, String str2) {
        if (str == null || str.trim().isEmpty()) {
            return false;
        }
        if (str2 != null && str2.length() >= 8 && str.contains(str2)) {
            return false;
        }
        return true;
    }
}
