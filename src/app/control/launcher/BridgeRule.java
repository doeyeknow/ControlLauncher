/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.CharUtils;
import org.bouncycastle.crypto.params.Ed448PrivateKeyParameters;
import org.json.JSONObject;

public final class BridgeRule {
    static final String BURST_TYPE = "rburst";

    private BridgeRule() {
    }

    public enum Transport {
        MESH(AudioKeyListenActivity.EXPECT_MESH),
        BLUETOOTH("bt"),
        RELAY("relay");

        public final String token;

        Transport(String str) {
            this.token = str;
        }

        static Transport fromToken(String str) {
            if (str == null) {
                return null;
            }
            for (Transport transport : values()) {
                if (transport.token.equals(str)) {
                    return transport;
                }
            }
            return null;
        }
    }

    public static final class Relayed {
        public final String bid;
        public final String origName;
        public final String origPub;
        public final long origTs;
        public final Set<Transport> traversed;
        public final String viaName;

        private Relayed(String str, String str2, String str3, long j, String str4, Set<Transport> set) {
            this.bid = str;
            this.origName = str2;
            this.origPub = str3;
            this.origTs = j;
            this.viaName = str4;
            this.traversed = Collections.unmodifiableSet(EnumSet.copyOf((Collection) (set.isEmpty() ? EnumSet.noneOf(Transport.class) : set)));
        }

        public static Relayed of(String str, String str2, String str3, long j, String str4, Set<Transport> set) {
            if (str == null || str.isEmpty() || str2 == null || str2.isEmpty()) {
                return null;
            }
            return new Relayed(str, str2, str3 == null ? "" : str3, j, str4 == null ? "" : str4, set == null ? EnumSet.noneOf(Transport.class) : set);
        }

        public Relayed forwarded(String str, Transport transport) {
            EnumSet enumSetCopyOf;
            if (this.traversed.isEmpty()) {
                enumSetCopyOf = EnumSet.noneOf(Transport.class);
            } else {
                enumSetCopyOf = EnumSet.copyOf((Collection) this.traversed);
            }
            if (transport != null) {
                enumSetCopyOf.add(transport);
            }
            String str2 = this.bid;
            String str3 = this.origName;
            String str4 = this.origPub;
            long j = this.origTs;
            if (str == null) {
                str = "";
            }
            return new Relayed(str2, str3, str4, j, str, enumSetCopyOf);
        }
    }

    public static String newBid() {
        return UUID.randomUUID().toString();
    }

    public static String relayArrivalBid(String str, Relayed relayed) {
        if (relayed != null) {
            return relayed.bid;
        }
        if (str == null || str.isEmpty()) {
            return newBid();
        }
        return str.startsWith("m:") ? str : "r:" + str;
    }

    public static String localArrivalBid(String str, Relayed relayed) {
        if (relayed != null) {
            return relayed.bid;
        }
        return (str == null || str.isEmpty()) ? newBid() : "m:" + str;
    }

    public static String travString(Set<Transport> set) {
        if (set == null || set.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Transport transport : Transport.values()) {
            if (set.contains(transport)) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(transport.token);
            }
        }
        return sb.toString();
    }

    public static EnumSet<Transport> parseTrav(String str) {
        EnumSet<Transport> enumSetNoneOf = EnumSet.noneOf(Transport.class);
        if (str == null) {
            return enumSetNoneOf;
        }
        for (String str2 : str.split(",")) {
            Transport transportFromToken = Transport.fromToken(str2.trim());
            if (transportFromToken != null) {
                enumSetNoneOf.add(transportFromToken);
            }
        }
        return enumSetNoneOf;
    }

    public static EnumSet<Transport> targets(Transport transport, EnumSet<Transport> enumSet, boolean z, boolean z2, boolean z3, boolean z4, boolean z5, Set<Transport> set) {
        EnumSet<Transport> enumSetNoneOf = EnumSet.noneOf(Transport.class);
        if (!z || z4 || z5) {
            return enumSetNoneOf;
        }
        if ((z2 && !z3) || enumSet == null) {
            return enumSetNoneOf;
        }
        enumSetNoneOf.addAll(enumSet);
        if (transport != null) {
            enumSetNoneOf.remove(transport);
        }
        if (set != null) {
            enumSetNoneOf.removeAll(set);
        }
        return enumSetNoneOf;
    }

    public static String buildRelayedText(String str, boolean z, Relayed relayed) {
        return buildRelayedText(str, z, relayed, null);
    }

    public static String buildRelayedText(String str, boolean z, Relayed relayed, String str2) {
        if (str == null) {
            str = "";
        }
        WordDict.Encoded encodedEncodeForScope = DictStore.encodeForScope(str2, str);
        String strEscapeOnly = encodedEncodeForScope == null ? WordDict.escapeOnly(str) : encodedEncodeForScope.wire;
        StringBuilder sb = new StringBuilder();
        sb.append("{\"t\":\"text\",\"w\":\"");
        sb.append(escape(strEscapeOnly));
        sb.append("\"");
        if (z) {
            sb.append(",\"ld\":true");
        }
        if (encodedEncodeForScope != null && encodedEncodeForScope.teach != null && !encodedEncodeForScope.teach.isEmpty()) {
            sb.append(",\"wdt\":\"").append(escape(encodedEncodeForScope.teach)).append("\"");
        }
        sb.append(",\"relayed\":true");
        sb.append(",\"bid\":\"").append(escape(relayed.bid)).append("\"");
        sb.append(",\"orig\":\"").append(escape(relayed.origName)).append("\"");
        sb.append(",\"origPub\":\"").append(escape(relayed.origPub)).append("\"");
        sb.append(",\"ots\":\"").append(relayed.origTs).append("\"");
        sb.append(",\"via\":\"").append(escape(relayed.viaName)).append("\"");
        sb.append(",\"trav\":\"").append(travString(relayed.traversed)).append("\"");
        sb.append("}");
        return sb.toString();
    }

    public static Relayed relayedFromTextPayload(String str) {
        if (str == null || !"text".equals(extractString(str, "t")) || !hasTrueFlag(str, "relayed")) {
            return null;
        }
        return relayedFromKeys(str);
    }

    public static byte[] buildRelayedBurstPayload(Relayed relayed, byte[] bArr) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"t\":\"").append(BURST_TYPE).append("\"");
        sb.append(",\"bid\":\"").append(escape(relayed.bid)).append("\"");
        sb.append(",\"orig\":\"").append(escape(relayed.origName)).append("\"");
        sb.append(",\"origPub\":\"").append(escape(relayed.origPub)).append("\"");
        sb.append(",\"ots\":\"").append(relayed.origTs).append("\"");
        sb.append(",\"via\":\"").append(escape(relayed.viaName)).append("\"");
        sb.append(",\"trav\":\"").append(travString(relayed.traversed)).append("\"");
        sb.append("}\n");
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] bArr2 = new byte[bytes.length + bArr.length];
        System.arraycopy(bytes, 0, bArr2, 0, bytes.length);
        System.arraycopy(bArr, 0, bArr2, bytes.length, bArr.length);
        return bArr2;
    }

    public static final class BurstHeader {
        public final int bodyOffset;
        public final Relayed relayed;

        BurstHeader(Relayed relayed, int i) {
            this.relayed = relayed;
            this.bodyOffset = i;
        }
    }

    public static BurstHeader parseBurstHeader(byte[] bArr) {
        Relayed relayedRelayedFromKeys;
        if (bArr == null) {
            return null;
        }
        byte[] bytes = "{\"t\":\"rburst\"".getBytes(StandardCharsets.UTF_8);
        if (bArr.length < bytes.length) {
            return null;
        }
        for (int i = 0; i < bytes.length; i++) {
            if (bArr[i] != bytes[i]) {
                return null;
            }
        }
        int length = bytes.length;
        while (true) {
            if (length >= bArr.length) {
                length = -1;
                break;
            }
            if (bArr[length] == 10) {
                break;
            }
            length++;
        }
        if (length < 0) {
            return null;
        }
        String str = new String(bArr, 0, length, StandardCharsets.UTF_8);
        if (!BURST_TYPE.equals(extractString(str, "t")) || (relayedRelayedFromKeys = relayedFromKeys(str)) == null) {
            return null;
        }
        return new BurstHeader(relayedRelayedFromKeys, length + 1);
    }

    private static Relayed relayedFromKeys(String str) {
        long j;
        String strExtractString = extractString(str, "bid");
        String strExtractString2 = extractString(str, "orig");
        if (strExtractString == null || strExtractString.isEmpty() || strExtractString2 == null || strExtractString2.isEmpty()) {
            return null;
        }
        String strExtractString3 = extractString(str, "origPub");
        String strExtractString4 = extractString(str, "via");
        String strExtractString5 = extractString(str, "ots");
        if (strExtractString5 != null) {
            try {
                j = Long.parseLong(strExtractString5);
            } catch (Exception e) {
                j = 0;
            }
        } else {
            j = 0;
        }
        if (strExtractString3 == null) {
            strExtractString3 = "";
        }
        return Relayed.of(strExtractString, strExtractString2, strExtractString3, j, strExtractString4 != null ? strExtractString4 : "", parseTrav(extractString(str, "trav")));
    }

    public static void putRelayKeys(JSONObject jSONObject, Relayed relayed) {
        if (jSONObject == null || relayed == null) {
            return;
        }
        try {
            jSONObject.put("bid", relayed.bid);
            jSONObject.put("relayed", true);
            jSONObject.put("origPub", relayed.origPub);
            jSONObject.put("ots", String.valueOf(relayed.origTs));
            jSONObject.put("via", relayed.viaName);
            jSONObject.put("trav", travString(relayed.traversed));
        } catch (Exception e) {
        }
    }

    public static Relayed relayedFromJson(JSONObject jSONObject, String str) {
        long jLongValue;
        if (jSONObject == null || !jSONObject.optBoolean("relayed", false)) {
            return null;
        }
        String strOptString = jSONObject.optString("bid", "");
        String strOptString2 = jSONObject.optString(str, "");
        if (strOptString.isEmpty() || strOptString2.isEmpty()) {
            return null;
        }
        Object objOpt = jSONObject.opt("ots");
        if (objOpt instanceof Number) {
            jLongValue = ((Number) objOpt).longValue();
        } else if (objOpt instanceof String) {
            try {
                jLongValue = Long.parseLong((String) objOpt);
            } catch (Exception e) {
                jLongValue = 0;
            }
        } else {
            jLongValue = 0;
        }
        return Relayed.of(strOptString, strOptString2, jSONObject.optString("origPub", ""), jLongValue, jSONObject.optString("via", ""), parseTrav(jSONObject.optString("trav", "")));
    }

    public static void stampBid(JSONObject jSONObject, String str) {
        if (jSONObject == null || str == null || str.isEmpty()) {
            return;
        }
        try {
            jSONObject.put("bid", str);
        } catch (Exception e) {
        }
    }

    public static void stampRelayedEntry(JSONObject jSONObject, Relayed relayed) {
        if (jSONObject == null || relayed == null) {
            return;
        }
        try {
            jSONObject.put("from", relayed.origName);
            jSONObject.put("sender", relayed.origPub);
            if (relayed.origTs > 0) {
                jSONObject.put("ts", relayed.origTs);
            }
            jSONObject.put("bid", relayed.bid);
            jSONObject.put("relayed", true);
            jSONObject.put("via", relayed.viaName);
            jSONObject.put("trav", travString(relayed.traversed));
        } catch (Exception e) {
        }
    }

    public static Relayed relayedFromEntry(JSONObject jSONObject) {
        if (jSONObject == null || !jSONObject.optBoolean("relayed", false)) {
            return null;
        }
        return Relayed.of(jSONObject.optString("bid", ""), jSONObject.optString("from", ""), jSONObject.optString("sender", ""), jSONObject.optLong("ts", 0L), jSONObject.optString("via", ""), parseTrav(jSONObject.optString("trav", "")));
    }

    public static boolean entryWithBid(List<JSONObject> list, String str) {
        if (list == null || str == null || str.isEmpty()) {
            return false;
        }
        for (JSONObject jSONObject : list) {
            if (jSONObject != null && str.equals(jSONObject.optString("bid", ""))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isBridgeSeen(JSONObject jSONObject) {
        return jSONObject != null && jSONObject.optBoolean("bridgeSeen", false);
    }

    public static void markBridgeSeen(JSONObject jSONObject) {
        if (jSONObject == null) {
            return;
        }
        try {
            jSONObject.put("bridgeSeen", true);
        } catch (Exception e) {
        }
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

    private static int findKey(String str, String str2) {
        char cCharAt;
        String str3 = "\"" + str2 + "\"";
        int length = 0;
        while (true) {
            int iIndexOf = str.indexOf(str3, length);
            if (iIndexOf < 0) {
                return -1;
            }
            int length2 = str3.length() + iIndexOf;
            while (length2 < str.length() && ((cCharAt = str.charAt(length2)) == ' ' || cCharAt == '\t' || cCharAt == '\n' || cCharAt == '\r' || cCharAt == ':')) {
                length2++;
            }
            if (length2 < str.length()) {
                return length2;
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
}
