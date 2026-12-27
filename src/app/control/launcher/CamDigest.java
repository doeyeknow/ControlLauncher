/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bouncycastle.asn1.cmc.BodyPartID;

public final class CamDigest {

    public static final class Challenge {
        public String algorithm;
        public String charset;
        public String nonce;
        public String opaque;
        public String qop;
        public String realm;
        public boolean stale;
        public boolean userhash;
    }

    private CamDigest() {
    }

    public static Challenge parse(String str) {
        int iFindDigest;
        if (str == null || (iFindDigest = findDigest(str)) < 0) {
            return null;
        }
        Map<String, String> params = parseParams(str, iFindDigest + 6);
        Challenge challenge = new Challenge();
        challenge.realm = params.get("realm");
        challenge.nonce = params.get("nonce");
        challenge.opaque = params.get("opaque");
        challenge.qop = params.get("qop");
        challenge.algorithm = params.get("algorithm");
        challenge.charset = params.get("charset");
        challenge.stale = "true".equalsIgnoreCase(params.get("stale"));
        challenge.userhash = "true".equalsIgnoreCase(params.get("userhash"));
        if (challenge.realm == null || challenge.realm.isEmpty() || challenge.nonce == null || challenge.nonce.isEmpty()) {
            return null;
        }
        return challenge;
    }

    private static int findDigest(String str) {
        String lowerCase = str.toLowerCase();
        int i = 0;
        while (true) {
            int iIndexOf = lowerCase.indexOf("digest", i);
            if (iIndexOf < 0) {
                return -1;
            }
            int i2 = iIndexOf + 6;
            if (i2 >= str.length() || str.charAt(i2) == ' ' || str.charAt(i2) == '\t') {
                return iIndexOf;
            }
            i = i2;
        }
    }

    private static Map<String, String> parseParams(String str, int i) {
        int iIndexOf;
        String strSubstring;
        int i2;
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        int length = str.length();
        while (i < length) {
            while (i < length && (str.charAt(i) == ' ' || str.charAt(i) == '\t' || str.charAt(i) == ',')) {
                i++;
            }
            if (i >= length || (iIndexOf = str.indexOf(61, i)) < 0) {
                break;
            }
            String lowerCase = str.substring(i, iIndexOf).trim().toLowerCase();
            if (lowerCase.isEmpty() || lowerCase.indexOf(32) >= 0 || lowerCase.indexOf(9) >= 0) {
                break;
            }
            int i3 = iIndexOf + 1;
            while (i3 < length && (str.charAt(i3) == ' ' || str.charAt(i3) == '\t')) {
                i3++;
            }
            if (i3 < length && str.charAt(i3) == '\"') {
                StringBuilder sb = new StringBuilder();
                i2 = i3 + 1;
                boolean z = false;
                while (i2 < length) {
                    int i4 = i2 + 1;
                    char cCharAt = str.charAt(i2);
                    if (z) {
                        sb.append(cCharAt);
                        z = false;
                    } else if (cCharAt == '\\') {
                        z = true;
                    } else {
                        if (cCharAt == '\"') {
                            i2 = i4;
                            break;
                        }
                        sb.append(cCharAt);
                    }
                    i2 = i4;
                }
                strSubstring = sb.toString();
            } else {
                int i5 = i3;
                while (i5 < length && str.charAt(i5) != ',' && str.charAt(i5) != ' ' && str.charAt(i5) != '\t') {
                    i5++;
                }
                strSubstring = str.substring(i3, i5);
                i2 = i5;
            }
            linkedHashMap.put(lowerCase, strSubstring);
            i = i2;
        }
        return linkedHashMap;
    }

    public static boolean answerable(Challenge challenge) {
        if (challenge == null) {
            return false;
        }
        String strTrim = challenge.algorithm == null ? "MD5" : challenge.algorithm.trim();
        return ("MD5".equalsIgnoreCase(strTrim) || "MD5-sess".equalsIgnoreCase(strTrim)) && qopChoice(challenge) != null;
    }

    static String qopChoice(Challenge challenge) {
        if (challenge.qop == null || challenge.qop.trim().isEmpty()) {
            return "";
        }
        boolean z = false;
        for (String str : challenge.qop.split(",")) {
            String strTrim = str.trim();
            if ("auth".equalsIgnoreCase(strTrim)) {
                return "auth";
            }
            if ("auth-int".equalsIgnoreCase(strTrim)) {
                z = true;
            }
        }
        if (z) {
            return "auth-int";
        }
        return null;
    }

    public static String formatNc(long j) {
        return String.format("%08x", Long.valueOf(j & BodyPartID.bodyIdMax));
    }

    public static String freshCnonce() {
        byte[] bArr = new byte[8];
        new SecureRandom().nextBytes(bArr);
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 8; i++) {
            sb.append(String.format("%02x", Integer.valueOf(bArr[i] & 255)));
        }
        return sb.toString();
    }

    public static String response(Challenge challenge, String str, String str2, String str3, String str4, long j, String str5) {
        String strMd5Hex;
        if (!answerable(challenge)) {
            return null;
        }
        String strQopChoice = qopChoice(challenge);
        boolean zEqualsIgnoreCase = "MD5-sess".equalsIgnoreCase(challenge.algorithm == null ? "MD5" : challenge.algorithm.trim());
        String strMd5Hex2 = md5Hex(str + ":" + challenge.realm + ":" + str2);
        if (zEqualsIgnoreCase) {
            strMd5Hex2 = md5Hex(strMd5Hex2 + ":" + challenge.nonce + ":" + str5);
        }
        if ("auth-int".equals(strQopChoice)) {
            strMd5Hex = md5Hex(str3 + ":" + str4 + ":" + md5Hex(""));
        } else {
            strMd5Hex = md5Hex(str3 + ":" + str4);
        }
        if (strQopChoice.isEmpty()) {
            return md5Hex(strMd5Hex2 + ":" + challenge.nonce + ":" + strMd5Hex);
        }
        return md5Hex(strMd5Hex2 + ":" + challenge.nonce + ":" + formatNc(j) + ":" + str5 + ":" + strQopChoice + ":" + strMd5Hex);
    }

    public static String authorization(Challenge challenge, String str, String str2, String str3, String str4, long j, String str5) {
        String strResponse = response(challenge, str, str2, str3, str4, j, str5);
        if (strResponse == null) {
            return null;
        }
        String strQopChoice = qopChoice(challenge);
        StringBuilder sb = new StringBuilder("Digest ");
        sb.append("username=\"").append(escape(str)).append("\", ");
        sb.append("realm=\"").append(escape(challenge.realm)).append("\", ");
        sb.append("nonce=\"").append(escape(challenge.nonce)).append("\", ");
        sb.append("uri=\"").append(escape(str4)).append("\", ");
        sb.append("response=\"").append(strResponse).append("\"");
        if (challenge.algorithm != null && !challenge.algorithm.trim().isEmpty()) {
            sb.append(", algorithm=").append(challenge.algorithm.trim());
        }
        if (challenge.opaque != null) {
            sb.append(", opaque=\"").append(escape(challenge.opaque)).append("\"");
        }
        if (!strQopChoice.isEmpty()) {
            sb.append(", qop=").append(strQopChoice);
            sb.append(", nc=").append(formatNc(j));
            sb.append(", cnonce=\"").append(escape(str5)).append("\"");
        }
        if (challenge.charset != null && !challenge.charset.trim().isEmpty()) {
            sb.append(", charset=").append(challenge.charset.trim());
        }
        return sb.toString();
    }

    private static String escape(String str) {
        return str.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    static String md5Hex(String str) {
        return md5Hex(str.getBytes(StandardCharsets.ISO_8859_1));
    }

    static String md5Hex(byte[] bArr) {
        try {
            byte[] bArrDigest = MessageDigest.getInstance("MD5").digest(bArr);
            StringBuilder sb = new StringBuilder(32);
            for (byte b : bArrDigest) {
                sb.append(String.format("%02x", Integer.valueOf(b & 255)));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("MD5 unavailable", e);
        }
    }
}
