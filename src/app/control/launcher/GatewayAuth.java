/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import org.apache.commons.compress.archivers.tar.TarConstants;

public final class GatewayAuth {
    public static final int CHALLENGE_LEN = 36;
    public static final int NONCE_LEN = 32;
    public static final int RESPONSE_LEN = 96;
    public static final byte[] MAGIC = {67, 71, 87, TarConstants.LF_LINK};
    private static final byte[] LABEL = "control-gateway/v1".getBytes(StandardCharsets.US_ASCII);

    private GatewayAuth() {
    }

    public static byte[] newNonce(SecureRandom secureRandom) {
        byte[] bArr = new byte[32];
        secureRandom.nextBytes(bArr);
        return bArr;
    }

    public static byte[] challenge(byte[] bArr) {
        byte[] bArr2 = new byte[36];
        System.arraycopy(MAGIC, 0, bArr2, 0, 4);
        System.arraycopy(bArr, 0, bArr2, 4, 32);
        return bArr2;
    }

    public static byte[] parseChallenge(byte[] bArr, int i) {
        if (bArr == null || i < 36) {
            return null;
        }
        for (int i2 = 0; i2 < 4; i2++) {
            if (bArr[i2] != MAGIC[i2]) {
                return null;
            }
        }
        byte[] bArr2 = new byte[32];
        System.arraycopy(bArr, 4, bArr2, 0, 32);
        return bArr2;
    }

    public static byte[] signedMessage(byte[] bArr, byte[] bArr2, byte[] bArr3) {
        byte[] bArr4 = new byte[LABEL.length + 32 + 32 + 32];
        System.arraycopy(LABEL, 0, bArr4, 0, LABEL.length);
        int length = LABEL.length + 0;
        System.arraycopy(bArr, 0, bArr4, length, 32);
        int i = length + 32;
        System.arraycopy(bArr2, 0, bArr4, i, 32);
        System.arraycopy(bArr3, 0, bArr4, i + 32, 32);
        return bArr4;
    }

    public static byte[] buildResponse(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4) {
        byte[] bArrSign = RelayKeys.sign(bArr, signedMessage(bArr4, bArr2, bArr3));
        byte[] bArr5 = new byte[96];
        System.arraycopy(bArr2, 0, bArr5, 0, 32);
        System.arraycopy(bArrSign, 0, bArr5, 32, 64);
        return bArr5;
    }

    public static byte[] verifyResponse(byte[] bArr, byte[] bArr2, byte[] bArr3, int i) {
        if (bArr3 == null || i < 96 || bArr == null || bArr.length != 32 || bArr2 == null || bArr2.length != 32) {
            return null;
        }
        byte[] bArr4 = new byte[32];
        byte[] bArr5 = new byte[64];
        System.arraycopy(bArr3, 0, bArr4, 0, 32);
        System.arraycopy(bArr3, 32, bArr5, 0, 64);
        try {
            if (!RelayKeys.verify(bArr4, signedMessage(bArr, bArr4, bArr2), bArr5)) {
                return null;
            }
            return bArr4;
        } catch (Exception e) {
            return null;
        }
    }
}
