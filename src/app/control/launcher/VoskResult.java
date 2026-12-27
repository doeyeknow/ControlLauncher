/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;

public final class VoskResult {
    public final boolean hasWords;
    public final float meanConf;
    public final Status status;
    public final String text;

    public enum Status {
        OK,
        EMPTY,
        FAILED
    }

    private VoskResult(Status status, String str, float f, boolean z) {
        this.status = status;
        this.text = str;
        this.meanConf = f;
        this.hasWords = z;
    }

    public static VoskResult summarize(String str) {
        if (str == null) {
            return failed();
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty() || !strTrim.startsWith("{") || !strTrim.endsWith("}")) {
            return failed();
        }
        String strExtractString = VoiceProfile.extractString(strTrim, "text");
        if (strExtractString == null) {
            return failed();
        }
        String strTrim2 = strExtractString.trim();
        boolean zIsEmpty = strTrim2.isEmpty();
        boolean z = false;
        z = false;
        float length = SkyCycle.ICE_SOLID_C;
        if (zIsEmpty) {
            return new VoskResult(Status.EMPTY, "", SkyCycle.ICE_SOLID_C, false);
        }
        float[] fArrExtractConfs = extractConfs(strTrim);
        if (fArrExtractConfs != null && fArrExtractConfs.length > 0) {
            for (float f : fArrExtractConfs) {
                length += f;
            }
            length /= fArrExtractConfs.length;
            z = true;
        }
        return new VoskResult(Status.OK, strTrim2, clamp01(length), z);
    }

    public static String partialText(String str) {
        String strExtractString;
        if (str == null) {
            return "";
        }
        String strTrim = str.trim();
        return (strTrim.isEmpty() || !strTrim.startsWith("{") || (strExtractString = VoiceProfile.extractString(strTrim, "partial")) == null) ? "" : strExtractString;
    }

    private static VoskResult failed() {
        return new VoskResult(Status.FAILED, "", SkyCycle.ICE_SOLID_C, false);
    }

    private static float clamp01(float f) {
        if (Float.isNaN(f) || Float.isInfinite(f) || f < SkyCycle.ICE_SOLID_C) {
            return SkyCycle.ICE_SOLID_C;
        }
        if (f > 1.0f) {
            return 1.0f;
        }
        return f;
    }

    static float[] extractConfs(String str) {
        int iIndexOf;
        int iIndexOf2;
        char cCharAt;
        int iIndexOf3 = str.indexOf("\"result\"");
        if (iIndexOf3 < 0 || (iIndexOf = str.indexOf(91, iIndexOf3)) < 0 || (iIndexOf2 = str.indexOf(93, iIndexOf)) < 0) {
            return null;
        }
        String strSubstring = str.substring(iIndexOf, iIndexOf2);
        ArrayList arrayList = new ArrayList();
        int i = 0;
        while (true) {
            int iIndexOf4 = strSubstring.indexOf("\"conf\"", i);
            if (iIndexOf4 < 0) {
                break;
            }
            i = iIndexOf4 + 6;
            int i2 = i;
            while (i2 < strSubstring.length() && (strSubstring.charAt(i2) == ' ' || strSubstring.charAt(i2) == '\t' || strSubstring.charAt(i2) == ':')) {
                i2++;
            }
            int i3 = i2;
            while (i3 < strSubstring.length() && (((cCharAt = strSubstring.charAt(i3)) >= '0' && cCharAt <= '9') || cCharAt == '-' || cCharAt == '+' || cCharAt == '.' || cCharAt == 'e' || cCharAt == 'E')) {
                i3++;
            }
            if (i3 > i2) {
                try {
                    arrayList.add(Float.valueOf(Float.parseFloat(strSubstring.substring(i2, i3))));
                } catch (Exception e) {
                }
            }
        }
        float[] fArr = new float[arrayList.size()];
        for (int i4 = 0; i4 < arrayList.size(); i4++) {
            fArr[i4] = ((Float) arrayList.get(i4)).floatValue();
        }
        return fArr;
    }
}
