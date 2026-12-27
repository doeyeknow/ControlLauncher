/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

final class Spake2 {
    private static final byte[] CLIENT_NAME = "adb pair client\u0000".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] SERVER_NAME = "adb pair server\u0000".getBytes(StandardCharsets.US_ASCII);
    private final boolean alice;
    private final byte[] myMsg;
    private final byte[] passwordHash;
    private final BigInteger passwordScalar;
    private final BigInteger privateKey;
    private boolean processed;

    Spake2(boolean z, byte[] bArr, SecureRandom secureRandom) throws Exception {
        this.alice = z;
        this.passwordHash = MessageDigest.getInstance("SHA-512").digest(bArr);
        byte[] bArr2 = new byte[64];
        secureRandom.nextBytes(bArr2);
        this.privateKey = Ed25519.leToBig(bArr2).mod(Ed25519.L).shiftLeft(3);
        BigInteger bigIntegerMod = Ed25519.leToBig(this.passwordHash).mod(Ed25519.L);
        for (int i = 0; i < 3; i++) {
            if (bigIntegerMod.testBit(i)) {
                bigIntegerMod = bigIntegerMod.add(Ed25519.L.shiftLeft(i));
            }
        }
        this.passwordScalar = bigIntegerMod;
        this.myMsg = Ed25519.encode(Ed25519.add(Ed25519.scalarmult(Ed25519.BASE, this.privateKey), Ed25519.scalarmult(z ? Ed25519.M : Ed25519.N, this.passwordScalar)));
    }

    byte[] msg() {
        return (byte[]) this.myMsg.clone();
    }

    byte[] processMsg(byte[] bArr) throws Exception {
        if (this.processed) {
            throw new IllegalStateException("SPAKE2 context already used");
        }
        this.processed = true;
        if (bArr == null || bArr.length != 32) {
            throw new IllegalArgumentException("SPAKE2 message must be 32 bytes");
        }
        byte[] bArrEncode = Ed25519.encode(Ed25519.scalarmult(Ed25519.add(Ed25519.decode(bArr), Ed25519.negate(Ed25519.scalarmult(this.alice ? Ed25519.N : Ed25519.M, this.passwordScalar))), this.privateKey));
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-512");
        updateLp(messageDigest, CLIENT_NAME);
        updateLp(messageDigest, SERVER_NAME);
        updateLp(messageDigest, this.alice ? this.myMsg : bArr);
        if (!this.alice) {
            bArr = this.myMsg;
        }
        updateLp(messageDigest, bArr);
        updateLp(messageDigest, bArrEncode);
        updateLp(messageDigest, this.passwordHash);
        return messageDigest.digest();
    }

    private static void updateLp(MessageDigest messageDigest, byte[] bArr) {
        byte[] bArr2 = new byte[8];
        long length = bArr.length;
        for (int i = 0; i < 8; i++) {
            bArr2[i] = (byte) (255 & length);
            length >>= 8;
        }
        messageDigest.update(bArr2);
        messageDigest.update(bArr);
    }

    static byte[] concat(byte[] bArr, byte[] bArr2) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(bArr.length + bArr2.length);
        byteArrayOutputStream.write(bArr, 0, bArr.length);
        byteArrayOutputStream.write(bArr2, 0, bArr2.length);
        return byteArrayOutputStream.toByteArray();
    }
}
