/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Locale;

public final class PmOutcome {
    private static final int MAX_ECHO_CHARS = 300;

    public static final class Result {
        public final String message;
        public final boolean ok;

        Result(boolean z, String str) {
            this.ok = z;
            this.message = str;
        }
    }

    private PmOutcome() {
    }

    public static String[] disableCommand(String str) {
        return new String[]{"/system/bin/pm", "disable-user", "--user", "0", str};
    }

    public static String[] enableCommand(String str) {
        return new String[]{"/system/bin/pm", "enable", str};
    }

    public static Result verify(String str, boolean z) {
        String strTrim = str == null ? "" : str.trim();
        String lowerCase = strTrim.toLowerCase(Locale.ROOT);
        boolean z2 = lowerCase.contains("error") || lowerCase.contains("exception") || lowerCase.contains("unknown package") || lowerCase.contains("not installed");
        String str2 = z ? "new state: enabled" : "new state: disabled";
        if (!z2 && lowerCase.contains(str2)) {
            return new Result(true, firstLine(strTrim));
        }
        String str3 = z ? "enable" : "disable";
        if (strTrim.isEmpty()) {
            return new Result(false, "Android did not confirm the " + str3 + " — pm printed nothing.");
        }
        return new Result(false, "Android did not confirm the " + str3 + ": " + cap(strTrim, 300));
    }

    private static String firstLine(String str) {
        int iIndexOf = str.indexOf(10);
        if (iIndexOf >= 0) {
            str = str.substring(0, iIndexOf);
        }
        return cap(str, 300);
    }

    private static String cap(String str, int i) {
        if (str.length() <= i) {
            return str;
        }
        return str.substring(0, i) + "…";
    }
}
