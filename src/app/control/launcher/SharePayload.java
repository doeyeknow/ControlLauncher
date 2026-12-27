/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.bouncycastle.asn1.eac.EACTags;

public final class SharePayload {
    public static final String APK_MIME = "application/vnd.android.package-archive";
    public static final String APK_PATH = "/app.apk";
    public static final String PAGE_PATH = "/";

    private SharePayload() {
    }

    public static String wifiConfig(String str, String str2) {
        if (str == null) {
            str = "";
        }
        StringBuilder sb = new StringBuilder("WIFI:T:");
        if (str2 == null || str2.isEmpty()) {
            sb.append("nopass;S:").append(escape(str)).append(";;");
        } else {
            sb.append("WPA;S:").append(escape(str)).append(";P:").append(escape(str2)).append(";H:false;;");
        }
        return sb.toString();
    }

    static String escape(String str) {
        StringBuilder sb = new StringBuilder(str.length() + 4);
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt == '\\' || cCharAt == ';' || cCharAt == ',' || cCharAt == ':' || cCharAt == '\"') {
                sb.append(IOUtils.DIR_SEPARATOR_WINDOWS);
            }
            sb.append(cCharAt);
        }
        return sb.toString();
    }

    public static String downloadUrl(String str, int i) {
        if (!isIpv4(str) || i < 1 || i > 65535) {
            return null;
        }
        return "http://" + str + ":" + i + APK_PATH;
    }

    static boolean isIpv4(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        String[] strArrSplit = str.split("\\.", -1);
        if (strArrSplit.length != 4) {
            return false;
        }
        for (String str2 : strArrSplit) {
            if (str2.isEmpty() || str2.length() > 3) {
                return false;
            }
            int i = 0;
            for (int i2 = 0; i2 < str2.length(); i2++) {
                char cCharAt = str2.charAt(i2);
                if (cCharAt < '0' || cCharAt > '9') {
                    return false;
                }
                i = (i * 10) + (cCharAt - '0');
            }
            if (i > 255) {
                return false;
            }
        }
        return true;
    }

    public static String pageHtml(String str, String str2) {
        if (str == null || str.isEmpty()) {
            str = "app";
        }
        String strEscapeHtml = escapeHtml(str);
        if (str2 == null) {
            str2 = "";
        }
        return "<!doctype html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><meta http-equiv=\"refresh\" content=\"1;url=/app.apk\"><title>Install " + strEscapeHtml + "</title></head><body style=\"font-family:sans-serif;background:#101613;color:#e8efe9;margin:0;padding:32px 24px\"><h1 style=\"font-size:22px\">" + strEscapeHtml + "</h1><p style=\"color:#93a399\">" + escapeHtml(str2) + " &middot; sent straight from a nearby phone. This hotspot has no internet — the file comes from the phone you are connected to.</p><p style=\"color:#e8efe9\">The download starts automatically. If it does not, tap the button.</p><p><a href=\"/app.apk\" style=\"display:inline-block;background:#4ade80;color:#0c120e;padding:14px 28px;border-radius:10px;font-weight:bold;text-decoration:none\">Download the app</a></p><script>setTimeout(function(){window.location.href='/app.apk';},700);</script><p style=\"color:#93a399;font-size:14px\">After the download, open the file and allow the install once when Android asks.</p></body></html>";
    }

    static String escapeHtml(String str) {
        StringBuilder sb = new StringBuilder(str.length());
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            switch (cCharAt) {
                case '\"':
                    sb.append("&quot;");
                    break;
                case EACTags.CARD_EFFECTIVE_DATE /* 38 */:
                    sb.append("&amp;");
                    break;
                case EACTags.INTERCHANGE_CONTROL /* 39 */:
                    sb.append("&#39;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                default:
                    sb.append(cCharAt);
                    break;
            }
        }
        return sb.toString();
    }

    public static String stripQuotes(String str) {
        if (str == null) {
            return null;
        }
        if (str.length() >= 2 && str.startsWith("\"") && str.endsWith("\"")) {
            return str.substring(1, str.length() - 1);
        }
        return str;
    }

    public static String formatSize(long j) {
        if (j <= 0) {
            return "0 B";
        }
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return (j / FileUtils.ONE_KB) + " KB";
        }
        if (j < 1073741824) {
            return String.format("%.1f MB", Double.valueOf(j / 1048576.0d));
        }
        return String.format("%.1f GB", Double.valueOf(j / 1.073741824E9d));
    }
}
