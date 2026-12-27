/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.HashSet;
import java.util.Set;

public final class LowDataEnvelope {
    private LowDataEnvelope() {
    }

    public static final class Parsed {
        public final Set<Integer> adopted;
        public final boolean coded;
        public final boolean lowData;
        public final String text;
        public final String wire;
        public final String wordNote;

        Parsed(String str, boolean z, String str2) {
            this(str, z, str2, new HashSet(), str, false);
        }

        Parsed(String str, boolean z, String str2, Set<Integer> set) {
            this(str, z, str2, set, str, false);
        }

        Parsed(String str, boolean z, String str2, Set<Integer> set, String str3, boolean z2) {
            this.text = str;
            this.lowData = z;
            this.wordNote = str2;
            this.adopted = set == null ? new HashSet<>() : set;
            this.wire = str3;
            this.coded = z2;
        }
    }

    public static final class Built {
        public final String envelope;
        public final String wire;

        Built(String str, String str2) {
            this.envelope = str;
            this.wire = str2;
        }
    }

    public static String build(String str, boolean z) {
        return buildDetailed(str, z, null).envelope;
    }

    public static Built buildDetailed(String str, boolean z, String str2) {
        if (str == null) {
            str = "";
        }
        WordDict.Encoded encodedEncodeForScope = DictStore.encodeForScope(str2, str);
        String strEscapeOnly = encodedEncodeForScope == null ? WordDict.escapeOnly(str) : encodedEncodeForScope.wire;
        StringBuilder sb = new StringBuilder();
        sb.append("{\"t\":\"text\",\"w\":\"");
        sb.append(VoiceProfile.escape(strEscapeOnly));
        sb.append("\"");
        if (z) {
            sb.append(",\"ld\":true");
        }
        if (encodedEncodeForScope != null && encodedEncodeForScope.teach != null && !encodedEncodeForScope.teach.isEmpty()) {
            sb.append(",\"wdt\":\"").append(VoiceProfile.escape(encodedEncodeForScope.teach)).append("\"");
        }
        sb.append("}");
        return new Built(sb.toString(), strEscapeOnly);
    }

    public static String build(String str, boolean z, String str2) {
        return buildDetailed(str, z, str2).envelope;
    }

    public static Parsed parse(String str) {
        if (str == null) {
            return null;
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty() || !strTrim.startsWith("{") || !strTrim.endsWith("}") || !"text".equals(VoiceProfile.extractString(strTrim, "t"))) {
            return null;
        }
        String strExtractString = VoiceProfile.extractString(strTrim, "wdt");
        String strExtractString2 = VoiceProfile.extractString(strTrim, "w");
        if (strExtractString2 != null) {
            WordDict.Result resultDecodeCoded = WordDict.decodeCoded(strExtractString2, strExtractString);
            return new Parsed(resultDecodeCoded.text, hasTrueFlag(strTrim, "ld"), resultDecodeCoded.note, resultDecodeCoded.adopted, strExtractString2, true);
        }
        String strExtractString3 = VoiceProfile.extractString(strTrim, "text");
        if (strExtractString3 == null) {
            return null;
        }
        int iExtractInt = extractInt(strTrim, "wd");
        WordDict.Result resultDecodeMarked = WordDict.decodeMarked(strExtractString3, iExtractInt, strExtractString);
        return new Parsed(resultDecodeMarked.text, hasTrueFlag(strTrim, "ld"), resultDecodeMarked.note, resultDecodeMarked.adopted, strExtractString3, iExtractInt > 0);
    }

    static int extractInt(String str, String str2) {
        char cCharAt;
        String str3 = "\"" + str2 + "\"";
        int iIndexOf = str.indexOf(str3);
        if (iIndexOf < 0) {
            return 0;
        }
        int length = iIndexOf + str3.length();
        while (length < str.length() && ((cCharAt = str.charAt(length)) == ' ' || cCharAt == '\t' || cCharAt == '\n' || cCharAt == '\r' || cCharAt == ':')) {
            length++;
        }
        int i = (length >= str.length() || str.charAt(length) != '-') ? length : length + 1;
        while (i < str.length() && str.charAt(i) >= '0' && str.charAt(i) <= '9') {
            i++;
        }
        if (i == length || (i == length + 1 && str.charAt(length) == '-')) {
            return 0;
        }
        try {
            return Integer.parseInt(str.substring(length, i));
        } catch (Exception e) {
            return 0;
        }
    }

    static boolean hasTrueFlag(String str, String str2) {
        int i;
        char cCharAt;
        String str3 = "\"" + str2 + "\"";
        int length = 0;
        while (true) {
            int iIndexOf = str.indexOf(str3, length);
            if (iIndexOf < 0) {
                return false;
            }
            int length2 = str3.length() + iIndexOf;
            while (length2 < str.length() && ((cCharAt = str.charAt(length2)) == ' ' || cCharAt == '\t' || cCharAt == '\n' || cCharAt == '\r' || cCharAt == ':')) {
                length2++;
            }
            if (str.startsWith("true", length2) && ((i = length2 + 4) >= str.length() || str.charAt(i) == ',' || str.charAt(i) == '}' || str.charAt(i) == ' ' || str.charAt(i) == '\t' || str.charAt(i) == '\n' || str.charAt(i) == '\r')) {
                return true;
            }
            length = iIndexOf + str3.length();
        }
    }
}
