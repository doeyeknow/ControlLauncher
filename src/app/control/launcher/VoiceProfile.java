/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.List;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.CharUtils;
import org.bouncycastle.crypto.params.Ed448PrivateKeyParameters;

public final class VoiceProfile {
    public static final float DEFAULT_PITCH = 1.0f;
    public static final float DEFAULT_RATE = 1.0f;
    public static final float MAX_PITCH = 2.0f;
    public static final float MAX_RATE = 2.0f;
    public static final float MIN_PITCH = 0.5f;
    public static final float MIN_RATE = 0.5f;
    public final float pitch;
    public final float rate;
    public final String voiceName;

    public VoiceProfile(String str, float f, float f2) {
        this.voiceName = str == null ? "" : str;
        this.pitch = clamp(f, 0.5f, 2.0f, 1.0f);
        this.rate = clamp(f2, 0.5f, 2.0f, 1.0f);
    }

    public static VoiceProfile defaults() {
        return new VoiceProfile("", 1.0f, 1.0f);
    }

    private static float clamp(float f, float f2, float f3, float f4) {
        if (Float.isNaN(f) || Float.isInfinite(f)) {
            return f4;
        }
        if (f < f2) {
            return f2;
        }
        return f > f3 ? f3 : f;
    }

    public String toJson() {
        return "{\"voice\":\"" + escape(this.voiceName) + "\",\"pitch\":" + Float.toString(this.pitch) + ",\"rate\":" + Float.toString(this.rate) + "}";
    }

    public static VoiceProfile parse(String str) {
        if (str == null) {
            return defaults();
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty() || !strTrim.startsWith("{") || !strTrim.endsWith("}")) {
            return defaults();
        }
        String strExtractString = extractString(strTrim, WalkieMode.STORE_VOICE);
        Float fExtractNumber = extractNumber(strTrim, "pitch");
        Float fExtractNumber2 = extractNumber(strTrim, "rate");
        if (strExtractString == null) {
            strExtractString = "";
        }
        return new VoiceProfile(strExtractString, fExtractNumber == null ? 1.0f : fExtractNumber.floatValue(), fExtractNumber2 != null ? fExtractNumber2.floatValue() : 1.0f);
    }

    public String resolve(List<String> list) {
        if (this.voiceName.isEmpty()) {
            return "";
        }
        if (list == null || list.isEmpty()) {
            return this.voiceName;
        }
        return list.contains(this.voiceName) ? this.voiceName : "";
    }

    static String escape(String str) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            switch (cCharAt) {
                case '\b':
                    sb.append("\\b");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                default:
                    if (cCharAt < ' ') {
                        sb.append(String.format("\\u%04x", Integer.valueOf(cCharAt)));
                    } else {
                        sb.append(cCharAt);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    static String extractString(String str, String str2) {
        int iSkipWs;
        int i;
        int iFindKey = findKey(str, str2);
        if (iFindKey < 0 || (iSkipWs = skipWs(str, iFindKey)) >= str.length() || str.charAt(iSkipWs) != '\"') {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        int i2 = iSkipWs + 1;
        while (i2 < str.length()) {
            char cCharAt = str.charAt(i2);
            if (cCharAt == '\"') {
                return sb.toString();
            }
            if (cCharAt == '\\' && (i = i2 + 1) < str.length()) {
                switch (str.charAt(i)) {
                    case '\"':
                        sb.append('\"');
                        i2 += 2;
                        break;
                    case '/':
                        sb.append(IOUtils.DIR_SEPARATOR_UNIX);
                        i2 += 2;
                        break;
                    case '\\':
                        sb.append(IOUtils.DIR_SEPARATOR_WINDOWS);
                        i2 += 2;
                        break;
                    case 'b':
                        sb.append('\b');
                        i2 += 2;
                        break;
                    case 'f':
                        sb.append('\f');
                        i2 += 2;
                        break;
                    case 'n':
                        sb.append('\n');
                        i2 += 2;
                        break;
                    case Ed448PrivateKeyParameters.SIGNATURE_SIZE /* 114 */:
                        sb.append(CharUtils.CR);
                        i2 += 2;
                        break;
                    case 't':
                        sb.append('\t');
                        i2 += 2;
                        break;
                    case 'u':
                        if (i2 + 5 < str.length()) {
                            int i3 = i2 + 2;
                            i2 += 6;
                            try {
                                sb.append((char) Integer.parseInt(str.substring(i3, i2), 16));
                                break;
                            } catch (Exception e) {
                            }
                        }
                        return null;
                    default:
                        return null;
                }
            } else {
                if (cCharAt < ' ') {
                    return null;
                }
                sb.append(cCharAt);
                i2++;
            }
        }
        return null;
    }

    static Float extractNumber(String str, String str2) {
        char cCharAt;
        int iFindKey = findKey(str, str2);
        if (iFindKey < 0) {
            return null;
        }
        int iSkipWs = skipWs(str, iFindKey);
        int i = iSkipWs;
        while (i < str.length() && (((cCharAt = str.charAt(i)) >= '0' && cCharAt <= '9') || cCharAt == '-' || cCharAt == '+' || cCharAt == '.' || cCharAt == 'e' || cCharAt == 'E')) {
            i++;
        }
        if (i == iSkipWs) {
            return null;
        }
        try {
            return Float.valueOf(Float.parseFloat(str.substring(iSkipWs, i)));
        } catch (Exception e) {
            return null;
        }
    }

    private static int findKey(String str, String str2) {
        String str3 = "\"" + str2 + "\"";
        int length = 0;
        while (true) {
            int iIndexOf = str.indexOf(str3, length);
            if (iIndexOf < 0) {
                return -1;
            }
            int iSkipWs = skipWs(str, str3.length() + iIndexOf);
            if (iSkipWs < str.length() && str.charAt(iSkipWs) == ':') {
                return iSkipWs + 1;
            }
            length = iIndexOf + str3.length();
        }
    }

    private static int skipWs(String str, int i) {
        char cCharAt;
        while (i < str.length() && ((cCharAt = str.charAt(i)) == ' ' || cCharAt == '\t' || cCharAt == '\n' || cCharAt == '\r')) {
            i++;
        }
        return i;
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof VoiceProfile)) {
            return false;
        }
        VoiceProfile voiceProfile = (VoiceProfile) obj;
        return this.voiceName.equals(voiceProfile.voiceName) && Float.compare(this.pitch, voiceProfile.pitch) == 0 && Float.compare(this.rate, voiceProfile.rate) == 0;
    }

    public int hashCode() {
        return (((this.voiceName.hashCode() * 31) + Float.floatToIntBits(this.pitch)) * 31) + Float.floatToIntBits(this.rate);
    }

    public String toString() {
        return toJson();
    }
}
