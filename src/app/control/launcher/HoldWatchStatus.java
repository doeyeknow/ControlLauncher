/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class HoldWatchStatus {
    public final boolean active;
    public final String device;
    public final String endReason;
    public final long frames;
    public final long holds;

    public HoldWatchStatus(boolean z, String str, long j, long j2, String str2) {
        this.active = z;
        this.device = str == null ? "" : str;
        this.frames = j;
        this.holds = j2;
        this.endReason = str2 == null ? "" : str2;
    }

    public static HoldWatchStatus parse(String str) {
        if (str == null) {
            return null;
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty()) {
            return null;
        }
        try {
            JSONObject jSONObject = new JSONObject(strTrim);
            return new HoldWatchStatus(jSONObject.optBoolean("active", false), jSONObject.optString("device", ""), jSONObject.optLong("frames", -1L), jSONObject.optLong("holds", -1L), jSONObject.optString("endReason", ""));
        } catch (Exception e) {
            return null;
        }
    }

    public static String deviceShort(String str) {
        int i;
        String strTrim;
        if (str == null) {
            return "";
        }
        String strTrim2 = str.trim();
        if (strTrim2.isEmpty()) {
            return "";
        }
        int iLastIndexOf = strTrim2.lastIndexOf(40);
        if (iLastIndexOf >= 0) {
            int iLastIndexOf2 = strTrim2.lastIndexOf(41);
            int i2 = iLastIndexOf + 1;
            if (iLastIndexOf2 <= i2) {
                strTrim = "";
            } else {
                strTrim = strTrim2.substring(i2, iLastIndexOf2).trim();
            }
            if (!strTrim.isEmpty()) {
                return strTrim;
            }
            strTrim2 = strTrim2.substring(0, iLastIndexOf).trim();
            if (strTrim2.isEmpty()) {
                return "";
            }
        }
        int iLastIndexOf3 = strTrim2.lastIndexOf(47);
        if (iLastIndexOf3 >= 0 && (i = iLastIndexOf3 + 1) < strTrim2.length()) {
            return strTrim2.substring(i).trim();
        }
        return strTrim2;
    }

    public static String formatLine(boolean z, boolean z2, String str, long j, long j2, String str2, HoldWatchStatus holdWatchStatus, long j3) {
        String str3;
        String str4;
        if (!z) {
            return "";
        }
        if (str == null) {
            str = "";
        }
        if (z2) {
            str3 = "watch running";
        } else if (str.isEmpty()) {
            str3 = "watch not started";
        } else if (j == 0) {
            str3 = "watch ended: " + str;
        } else {
            str3 = "watch ended " + ago(j, j3) + ": " + str;
        }
        if (str2 == null) {
            str2 = "";
        }
        if (holdWatchStatus == null) {
            if (j2 == 0) {
                str4 = "no hold seen yet";
            } else {
                str4 = "last hold " + ago(j2, j3);
            }
            return str3 + " · " + str4 + " · " + (str2.isEmpty() ? "window ok" : "window failed: " + str2);
        }
        String strDeviceShort = deviceShort(holdWatchStatus.device);
        StringBuilder sb = new StringBuilder(str3);
        StringBuilder sbAppend = sb.append(" · ");
        if (strDeviceShort.isEmpty()) {
            strDeviceShort = "no device";
        }
        sbAppend.append(strDeviceShort);
        sb.append(" · ").append(count(holdWatchStatus.holds, "hold"));
        sb.append(" · ").append(count(holdWatchStatus.frames, "frame"));
        if (!str2.isEmpty()) {
            sb.append(" · window failed: ").append(str2);
        }
        return sb.toString();
    }

    private static String count(long j, String str) {
        if (j < 0) {
            return str + "s ?";
        }
        return j == 1 ? "1 " + str : j + StringUtils.SPACE + str + "s";
    }

    private static String ago(long j, long j2) {
        long j3 = j2 - j;
        if (j3 < 60000) {
            return "just now";
        }
        if (j3 < 3600000) {
            return (j3 / 60000) + "m ago";
        }
        return (j3 / 3600000) + "h ago";
    }
}
