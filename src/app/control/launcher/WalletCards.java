/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class WalletCards {
    public static final String NETWORK_VISA = "Visa";
    public static final String NETWORK_MASTERCARD = "Mastercard";
    public static final String NETWORK_AMEX = "Amex";
    public static final String NETWORK_DISCOVER = "Discover";
    public static final String NETWORK_OTHER = "Other";
    public static final String[] NETWORKS = {NETWORK_VISA, NETWORK_MASTERCARD, NETWORK_AMEX, NETWORK_DISCOVER, NETWORK_OTHER};

    private WalletCards() {
    }

    public static String digitsOnly(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(str.length());
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt >= '0' && cCharAt <= '9') {
                sb.append(cCharAt);
            } else if (cCharAt != ' ' && cCharAt != '-') {
                sb.append(cCharAt);
            }
        }
        return sb.toString();
    }

    private static boolean allDigits(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) < '0' || str.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }

    public static boolean luhnValid(String str) {
        if (!allDigits(str) || str.length() < 13 || str.length() > 19) {
            return false;
        }
        int i = 0;
        boolean z = false;
        for (int length = str.length() - 1; length >= 0; length--) {
            int iCharAt = str.charAt(length) - '0';
            if (z && (iCharAt = iCharAt * 2) > 9) {
                iCharAt -= 9;
            }
            i += iCharAt;
            z = !z;
        }
        return i % 10 == 0;
    }

    public static String detectNetwork(String str) {
        int i;
        if (str == null || str.isEmpty()) {
            return NETWORK_OTHER;
        }
        if (str.startsWith("4")) {
            return NETWORK_VISA;
        }
        if (str.length() >= 2) {
            int i2 = Integer.parseInt(str.substring(0, 2));
            if (i2 >= 51 && i2 <= 55) {
                return NETWORK_MASTERCARD;
            }
            if (str.length() >= 4 && (i = Integer.parseInt(str.substring(0, 4))) >= 2221 && i <= 2720) {
                return NETWORK_MASTERCARD;
            }
            if (str.startsWith("34") || str.startsWith("37")) {
                return NETWORK_AMEX;
            }
        }
        return str.startsWith("6") ? NETWORK_DISCOVER : NETWORK_OTHER;
    }

    public static String last4(String str) {
        if (str == null || str.length() < 4) {
            return "";
        }
        return str.substring(str.length() - 4);
    }

    public static String masked(String str) {
        String strLast4 = last4(str);
        return strLast4.isEmpty() ? "••••" : "•••• " + strLast4;
    }

    public static String grouped(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        String strDetectNetwork = detectNetwork(str);
        StringBuilder sb = new StringBuilder();
        if (NETWORK_AMEX.equals(strDetectNetwork) && str.length() == 15) {
            sb.append((CharSequence) str, 0, 4).append(' ');
            sb.append((CharSequence) str, 4, 10).append(' ');
            sb.append((CharSequence) str, 10, 15);
            return sb.toString();
        }
        for (int i = 0; i < str.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                sb.append(' ');
            }
            sb.append(str.charAt(i));
        }
        return sb.toString();
    }

    public static boolean expiryValid(int i, int i2, int i3, int i4) {
        if (i < 1 || i > 12 || i2 < i3 || i2 > i3 + 30) {
            return false;
        }
        return i2 != i3 || i >= i4;
    }

    public static String expiryDisplay(int i, int i2) {
        int i3 = i2 % 100;
        return (i < 10 ? "0" : "") + i + SharePayload.PAGE_PATH + (i3 >= 10 ? "" : "0") + i3;
    }

    public static String auditLine(String str, String str2, String str3) {
        String strTrim = str2 == null ? "" : str2.trim();
        if (str3 == null) {
            str3 = "";
        }
        StringBuilder sb = new StringBuilder("Wallet card ");
        if (str == null) {
            str = "";
        }
        sb.append(str);
        if (!strTrim.isEmpty()) {
            sb.append(": ").append(strTrim);
        }
        if (!str3.isEmpty()) {
            sb.append(" •••• ").append(str3);
        }
        sb.append(", origin UI");
        return sb.toString();
    }
}
