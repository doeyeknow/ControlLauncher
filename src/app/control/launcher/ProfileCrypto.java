/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.util.Base64;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONObject;

public final class ProfileCrypto {
    public static final String FORMAT = "control-profile";
    private static final int PBKDF_ITERATIONS = 200000;

    private ProfileCrypto() {
    }

    public static class CryptoException extends Exception {
        CryptoException(String str) {
            super(str);
        }
    }

    public static JSONObject encryptWithPassphrase(String str, char[] cArr) throws Exception {
        byte[] bArrRandom = random(16);
        return encrypt(str, pbkdf(cArr, bArrRandom), "passphrase", bArrRandom);
    }

    public static Object[] encryptWithRandomKey(String str) throws Exception {
        byte[] bArrRandom = random(32);
        return new Object[]{encrypt(str, new SecretKeySpec(bArrRandom, "AES"), "key", null), bArrRandom};
    }

    private static JSONObject encrypt(String str, SecretKey secretKey, String str2, byte[] bArr) throws Exception {
        byte[] bArrRandom = random(12);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(1, secretKey, new GCMParameterSpec(128, bArrRandom));
        byte[] bArrDoFinal = cipher.doFinal(gzip(str.getBytes(StandardCharsets.UTF_8)));
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("format", FORMAT);
        jSONObject.put("version", 1);
        jSONObject.put("mode", str2);
        if (bArr != null) {
            jSONObject.put("kdf", "PBKDF2WithHmacSHA256");
            jSONObject.put("iterations", PBKDF_ITERATIONS);
            jSONObject.put("salt", Base64.encodeToString(bArr, 2));
        }
        jSONObject.put("iv", Base64.encodeToString(bArrRandom, 2));
        jSONObject.put("ciphertext", Base64.encodeToString(bArrDoFinal, 2));
        return jSONObject;
    }

    public static String decryptWithPassphrase(JSONObject jSONObject, char[] cArr) throws Exception {
        return decrypt(jSONObject, pbkdf(cArr, Base64.decode(jSONObject.getString("salt"), 0), jSONObject.optInt("iterations", PBKDF_ITERATIONS)));
    }

    public static String decryptWithKey(JSONObject jSONObject, byte[] bArr) throws Exception {
        return decrypt(jSONObject, new SecretKeySpec(bArr, "AES"));
    }

    private static String decrypt(JSONObject jSONObject, SecretKey secretKey) throws Exception {
        byte[] bArrDecode = Base64.decode(jSONObject.getString("iv"), 0);
        byte[] bArrDecode2 = Base64.decode(jSONObject.getString("ciphertext"), 0);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(2, secretKey, new GCMParameterSpec(128, bArrDecode));
        return new String(gunzip(cipher.doFinal(bArrDecode2)), StandardCharsets.UTF_8);
    }

    public static boolean isEnvelope(JSONObject jSONObject) {
        return jSONObject != null && FORMAT.equals(jSONObject.optString("format"));
    }

    public static String ciphertextHash(JSONObject jSONObject) throws Exception {
        byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(Base64.decode(jSONObject.getString("ciphertext"), 0));
        StringBuilder sb = new StringBuilder();
        for (byte b : bArrDigest) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        return sb.toString();
    }

    public static String keyPayload(byte[] bArr, String str) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("app", "control");
        jSONObject.put("k", Base64.encodeToString(bArr, 2));
        jSONObject.put("h", str);
        return jSONObject.toString();
    }

    public static String qrFullPayload(JSONObject jSONObject, byte[] bArr) {
        try {
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("f", "control-qr");
            jSONObject2.put("k", Base64.encodeToString(bArr, 2));
            jSONObject2.put("iv", jSONObject.getString("iv"));
            jSONObject2.put("ct", jSONObject.getString("ciphertext"));
            String string = jSONObject2.toString();
            if (string.length() <= 2200) {
                return string;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isQrFullPayload(JSONObject jSONObject) {
        return jSONObject != null && "control-qr".equals(jSONObject.optString("f"));
    }

    public static String decryptQrPayload(JSONObject jSONObject) throws Exception {
        byte[] bArrDecode = Base64.decode(jSONObject.getString("k"), 0);
        byte[] bArrDecode2 = Base64.decode(jSONObject.getString("iv"), 0);
        byte[] bArrDecode3 = Base64.decode(jSONObject.getString("ct"), 0);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(2, new SecretKeySpec(bArrDecode, "AES"), new GCMParameterSpec(128, bArrDecode2));
        return new String(gunzip(cipher.doFinal(bArrDecode3)), StandardCharsets.UTF_8);
    }

    public static boolean isKeyPayload(JSONObject jSONObject) {
        return jSONObject != null && "control".equals(jSONObject.optString("app")) && jSONObject.has("k") && jSONObject.has("h");
    }

    private static SecretKey pbkdf(char[] cArr, byte[] bArr) throws Exception {
        return pbkdf(cArr, bArr, PBKDF_ITERATIONS);
    }

    private static SecretKey pbkdf(char[] cArr, byte[] bArr, int i) throws Exception {
        return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(cArr, bArr, i, 256)).getEncoded(), "AES");
    }

    private static byte[] random(int i) {
        byte[] bArr = new byte[i];
        new SecureRandom().nextBytes(bArr);
        return bArr;
    }

    private static byte[] gzip(byte[] bArr) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        GZIPOutputStream gZIPOutputStream = new GZIPOutputStream(byteArrayOutputStream);
        try {
            gZIPOutputStream.write(bArr);
            gZIPOutputStream.close();
            return byteArrayOutputStream.toByteArray();
        } catch (Throwable th) {
            try {
                gZIPOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static byte[] gunzip(byte[] bArr) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        GZIPInputStream gZIPInputStream = new GZIPInputStream(new ByteArrayInputStream(bArr));
        try {
            byte[] bArr2 = new byte[4096];
            while (true) {
                int i = gZIPInputStream.read(bArr2);
                if (i <= 0) {
                    gZIPInputStream.close();
                    return byteArrayOutputStream.toByteArray();
                }
                byteArrayOutputStream.write(bArr2, 0, i);
            }
        } catch (Throwable th) {
            try {
                gZIPInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }
}
