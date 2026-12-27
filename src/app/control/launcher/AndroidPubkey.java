/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.math.BigInteger;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import org.bouncycastle.asn1.cmc.BodyPartID;

final class AndroidPubkey {
    static final int BLOB_SIZE = 524;

    private AndroidPubkey() {
    }

    static String encode(RSAPublicKey rSAPublicKey) {
        BigInteger modulus = rSAPublicKey.getModulus();
        BigInteger publicExponent = rSAPublicKey.getPublicExponent();
        byte[] bArr = new byte[BLOB_SIZE];
        putU32(bArr, 0, 64L);
        BigInteger bigIntegerShiftLeft = BigInteger.ONE.shiftLeft(32);
        putU32(bArr, 4, (bigIntegerShiftLeft.longValue() - BigInteger.valueOf(modulus.mod(bigIntegerShiftLeft).longValue()).modInverse(bigIntegerShiftLeft).longValue()) & BodyPartID.bodyIdMax);
        putLePadded(bArr, 8, modulus, 256);
        putLePadded(bArr, 264, BigInteger.ONE.shiftLeft(4096).mod(modulus), 256);
        putU32(bArr, 520, BodyPartID.bodyIdMax & publicExponent.longValue());
        return Base64.getEncoder().encodeToString(bArr) + " control@phone";
    }

    private static void putU32(byte[] bArr, int i, long j) {
        for (int i2 = 0; i2 < 4; i2++) {
            bArr[i + i2] = (byte) (255 & j);
            j >>= 8;
        }
    }

    private static void putLePadded(byte[] bArr, int i, BigInteger bigInteger, int i2) {
        System.arraycopy(Ed25519.bigToLe(bigInteger, i2), 0, bArr, i, i2);
    }
}
