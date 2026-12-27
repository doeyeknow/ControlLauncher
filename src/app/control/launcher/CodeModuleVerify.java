/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

final class CodeModuleVerify {
    static final String[] KNOWN_CAPABILITIES = {"settings", "home", "prefs", "toast", "browser", "theme"};
    static final String PUBLIC_KEY_HEX = "6dc5d62f0b0a9a6666d9ca38abe6d0806f4515dfb5fca02797fefb56062eee76";
    static final int SUPPORTED_API = 1;

    private CodeModuleVerify() {
    }

    static final class Manifest {
        final int apiVersion;
        final List<String> capabilities;
        final String description;
        final String dexSha256;
        final String entryClass;
        final String id;
        final String name;
        final String signatureHex;
        final String usage;
        final String version;

        Manifest(String str, String str2, String str3, String str4, String str5, String str6, int i, String str7, String str8, List<String> list) {
            this.id = str;
            this.name = str2;
            this.version = str3;
            this.description = str4;
            this.usage = str5;
            this.entryClass = str6;
            this.apiVersion = i;
            this.dexSha256 = str7;
            this.signatureHex = str8;
            this.capabilities = list;
        }

        boolean hasCapability(String str) {
            return this.capabilities.contains(str);
        }
    }

    static Manifest parse(String str) {
        try {
            JSONObject jSONObject = new JSONObject(str);
            if (!"code".equals(jSONObject.optString(FinderChrome.SORT_TYPE, ""))) {
                return null;
            }
            String strOptString = jSONObject.optString("id", "");
            String strOptString2 = jSONObject.optString("entryClass", "");
            String strOptString3 = jSONObject.optString("dexSha256", "");
            String strOptString4 = jSONObject.optString("signature", "");
            int i = 0;
            int iOptInt = jSONObject.optInt("apiVersion", 0);
            if (strOptString.matches("[A-Za-z0-9._-]{1,64}") && strOptString2.matches("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)+") && UpdateVerify.isValidSha256Hex(strOptString3) && strOptString4.matches("[0-9a-fA-F]{128}") && iOptInt >= 1 && iOptInt <= 1) {
                ArrayList arrayList = new ArrayList();
                JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("capabilities");
                if (jSONArrayOptJSONArray != null) {
                    int i2 = 0;
                    while (i2 < jSONArrayOptJSONArray.length()) {
                        String strOptString5 = jSONArrayOptJSONArray.optString(i2, "");
                        String[] strArr = KNOWN_CAPABILITIES;
                        int length = strArr.length;
                        for (int i3 = i; i3 < length; i3++) {
                            if (strArr[i3].equals(strOptString5) && !arrayList.contains(strOptString5)) {
                                arrayList.add(strOptString5);
                            }
                        }
                        i2++;
                        i = 0;
                    }
                }
                return new Manifest(strOptString, jSONObject.optString(FinderChrome.SORT_NAME, strOptString), jSONObject.optString("version", ""), jSONObject.optString("description", ""), jSONObject.optString("usage", ""), strOptString2, iOptInt, strOptString3.toLowerCase(), strOptString4.toLowerCase(), arrayList);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    static String canonical(Manifest manifest) {
        ArrayList arrayList = new ArrayList(manifest.capabilities);
        Collections.sort(arrayList);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arrayList.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append((String) arrayList.get(i));
        }
        return "control-code-module-v1\n" + manifest.id + StringUtils.LF + manifest.version + StringUtils.LF + manifest.entryClass + StringUtils.LF + manifest.apiVersion + StringUtils.LF + manifest.dexSha256 + StringUtils.LF + String.valueOf(sb);
    }

    static boolean verify(Manifest manifest, byte[] bArr) {
        if (manifest != null && bArr != null) {
            try {
                if (bArr.length == 0 || !sha256Hex(bArr).equals(manifest.dexSha256)) {
                    return false;
                }
                return ed25519Verify(hex(PUBLIC_KEY_HEX), hex(manifest.signatureHex), canonical(manifest).getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    static boolean ed25519Verify(byte[] bArr, byte[] bArr2, byte[] bArr3) {
        if (bArr != null) {
            try {
                if (bArr.length == 32 && bArr2 != null && bArr2.length == 64) {
                    byte[] bArr4 = new byte[32];
                    byte[] bArr5 = new byte[32];
                    System.arraycopy(bArr2, 0, bArr4, 0, 32);
                    System.arraycopy(bArr2, 32, bArr5, 0, 32);
                    BigInteger bigIntegerLeToBig = Ed25519.leToBig(bArr5);
                    if (bigIntegerLeToBig.compareTo(Ed25519.L) >= 0) {
                        return false;
                    }
                    Ed25519.Point pointDecode = Ed25519.decode(bArr);
                    Ed25519.Point pointDecode2 = Ed25519.decode(bArr4);
                    MessageDigest messageDigest = MessageDigest.getInstance("SHA-512");
                    messageDigest.update(bArr4);
                    messageDigest.update(bArr);
                    messageDigest.update(bArr3);
                    return Ed25519.scalarmult(Ed25519.BASE, bigIntegerLeToBig).equals(Ed25519.add(pointDecode2, Ed25519.scalarmult(pointDecode, Ed25519.leToBig(messageDigest.digest()).mod(Ed25519.L))));
                }
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    static String sha256Hex(byte[] bArr) throws Exception {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        StringBuilder sb = new StringBuilder();
        for (byte b : messageDigest.digest(bArr)) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        return sb.toString();
    }

    private static byte[] hex(String str) {
        int length = str.length() / 2;
        byte[] bArr = new byte[length];
        for (int i = 0; i < length; i++) {
            int i2 = i * 2;
            bArr[i] = (byte) Integer.parseInt(str.substring(i2, i2 + 2), 16);
        }
        return bArr;
    }
}
