/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class RelayCrypto {
    private RelayCrypto() {
    }

    public static String seal(byte[] bArr, byte[] bArr2) {
        try {
            byte[] bArr3 = new byte[12];
            new SecureRandom().nextBytes(bArr3);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(1, new SecretKeySpec(bArr, "AES"), new GCMParameterSpec(128, bArr3));
            byte[] bArrDoFinal = cipher.doFinal(bArr2);
            byte[] bArr4 = new byte[bArrDoFinal.length + 12];
            System.arraycopy(bArr3, 0, bArr4, 0, 12);
            System.arraycopy(bArrDoFinal, 0, bArr4, 12, bArrDoFinal.length);
            return Base64.getEncoder().encodeToString(bArr4);
        } catch (Exception e) {
            throw new IllegalStateException("seal failed", e);
        }
    }

    public static byte[] open(byte[] bArr, String str) {
        try {
            byte[] bArrDecode = Base64.getDecoder().decode(str);
            if (bArrDecode.length < 28) {
                throw new IllegalArgumentException("blob too short");
            }
            byte[] bArr2 = new byte[12];
            System.arraycopy(bArrDecode, 0, bArr2, 0, 12);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(2, new SecretKeySpec(bArr, "AES"), new GCMParameterSpec(128, bArr2));
            return cipher.doFinal(bArrDecode, 12, bArrDecode.length - 12);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e2) {
            throw new IllegalStateException("open failed (wrong key or tampered blob)", e2);
        }
    }
}
