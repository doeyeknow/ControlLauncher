/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class PairingCipher {
    private static final byte[] HKDF_INFO = "adb pairing_auth aes-128-gcm key".getBytes(StandardCharsets.US_ASCII);
    private long decSeq;
    private long encSeq;
    private final SecretKeySpec key;

    PairingCipher(byte[] bArr) throws Exception {
        this.key = new SecretKeySpec(hkdfSha256(bArr), "AES");
    }

    static byte[] hkdfSha256(byte[] bArr) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(new byte[32], "HmacSHA256"));
        mac.init(new SecretKeySpec(mac.doFinal(bArr), "HmacSHA256"));
        mac.update(HKDF_INFO);
        mac.update((byte) 1);
        return Arrays.copyOf(mac.doFinal(), 16);
    }

    byte[] seal(byte[] bArr) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(1, this.key, new GCMParameterSpec(128, nonce(this.encSeq)));
        byte[] bArrDoFinal = cipher.doFinal(bArr);
        this.encSeq++;
        return bArrDoFinal;
    }

    byte[] open(byte[] bArr) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(2, this.key, new GCMParameterSpec(128, nonce(this.decSeq)));
        byte[] bArrDoFinal = cipher.doFinal(bArr);
        this.decSeq++;
        return bArrDoFinal;
    }

    private static byte[] nonce(long j) {
        byte[] bArr = new byte[12];
        for (int i = 0; i < 8; i++) {
            bArr[i] = (byte) (255 & j);
            j >>= 8;
        }
        return bArr;
    }
}
