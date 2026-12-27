/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import org.bouncycastle.crypto.AsymmetricCipherKeyPair;
import org.bouncycastle.crypto.agreement.X25519Agreement;
import org.bouncycastle.crypto.generators.Ed25519KeyPairGenerator;
import org.bouncycastle.crypto.generators.X25519KeyPairGenerator;
import org.bouncycastle.crypto.params.Ed25519KeyGenerationParameters;
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters;
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters;
import org.bouncycastle.crypto.params.X25519KeyGenerationParameters;
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters;
import org.bouncycastle.crypto.params.X25519PublicKeyParameters;
import org.bouncycastle.crypto.signers.Ed25519Signer;

public final class RelayKeys {
    private RelayKeys() {
    }

    public static byte[][] generate() {
        Ed25519KeyPairGenerator ed25519KeyPairGenerator = new Ed25519KeyPairGenerator();
        ed25519KeyPairGenerator.init(new Ed25519KeyGenerationParameters(new SecureRandom()));
        AsymmetricCipherKeyPair asymmetricCipherKeyPairGenerateKeyPair = ed25519KeyPairGenerator.generateKeyPair();
        return new byte[][]{((Ed25519PrivateKeyParameters) asymmetricCipherKeyPairGenerateKeyPair.getPrivate()).getEncoded(), ((Ed25519PublicKeyParameters) asymmetricCipherKeyPairGenerateKeyPair.getPublic()).getEncoded()};
    }

    public static byte[] publicFromSeed(byte[] bArr) {
        return new Ed25519PrivateKeyParameters(bArr, 0).generatePublicKey().getEncoded();
    }

    public static byte[] sign(byte[] bArr, byte[] bArr2) {
        Ed25519Signer ed25519Signer = new Ed25519Signer();
        ed25519Signer.init(true, new Ed25519PrivateKeyParameters(bArr, 0));
        ed25519Signer.update(bArr2, 0, bArr2.length);
        try {
            return ed25519Signer.generateSignature();
        } catch (Exception e) {
            throw new IllegalStateException("Ed25519 sign failed", e);
        }
    }

    public static boolean verify(byte[] bArr, byte[] bArr2, byte[] bArr3) {
        try {
            Ed25519Signer ed25519Signer = new Ed25519Signer();
            ed25519Signer.init(false, new Ed25519PublicKeyParameters(bArr, 0));
            ed25519Signer.update(bArr2, 0, bArr2.length);
            return ed25519Signer.verifySignature(bArr3);
        } catch (Exception e) {
            return false;
        }
    }

    public static byte[][] generateEnc() {
        X25519KeyPairGenerator x25519KeyPairGenerator = new X25519KeyPairGenerator();
        x25519KeyPairGenerator.init(new X25519KeyGenerationParameters(new SecureRandom()));
        AsymmetricCipherKeyPair asymmetricCipherKeyPairGenerateKeyPair = x25519KeyPairGenerator.generateKeyPair();
        return new byte[][]{((X25519PrivateKeyParameters) asymmetricCipherKeyPairGenerateKeyPair.getPrivate()).getEncoded(), ((X25519PublicKeyParameters) asymmetricCipherKeyPairGenerateKeyPair.getPublic()).getEncoded()};
    }

    public static byte[] encPublicFromPrivate(byte[] bArr) {
        if (bArr == null || bArr.length != 32) {
            return null;
        }
        try {
            return new X25519PrivateKeyParameters(bArr, 0).generatePublicKey().getEncoded();
        } catch (Exception e) {
            return null;
        }
    }

    /* JADX WARN: Code duplicated, block: B:19:0x003a  */
    /* JADX WARN: Code duplicated, block: B:28:? A[RETURN, SYNTHETIC] */
    public static byte[] encAgreement(byte[] bArr, byte[] bArr2) {
        if (bArr == null || bArr2 == null || bArr.length != 32 || bArr2.length != 32) {
            return null;
        }
        try {
            X25519Agreement x25519Agreement = new X25519Agreement();
            boolean z = false;
            x25519Agreement.init(new X25519PrivateKeyParameters(bArr, 0));
            int agreementSize = x25519Agreement.getAgreementSize();
            byte[] bArr3 = new byte[agreementSize];
            x25519Agreement.calculateAgreement(new X25519PublicKeyParameters(bArr2, 0), bArr3, 0);
            for (int i = 0; i < agreementSize; i++) {
                if (bArr3[i] != 0) {
                    if (z) {
                        return null;
                    }
                    return bArr3;
                }
            }
            z = true;
            if (z) {
                return null;
            }
            return bArr3;
        } catch (Exception e) {
            return null;
        }
    }

    public static String b64Url(byte[] bArr) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bArr);
    }

    public static byte[] b64UrlDecode(String str) {
        return Base64.getUrlDecoder().decode(str);
    }

    public static String b64Std(byte[] bArr) {
        return Base64.getEncoder().encodeToString(bArr);
    }

    public static byte[] b64StdDecode(String str) {
        return Base64.getDecoder().decode(str);
    }

    public static byte[] sha256(byte[] bArr) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bArr);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static String sha256Hex(byte[] bArr) {
        return hex(sha256(bArr));
    }

    public static String hex(byte[] bArr) {
        StringBuilder sb = new StringBuilder(bArr.length * 2);
        for (byte b : bArr) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        return sb.toString();
    }

    public static String fingerprint(byte[] bArr) {
        byte[] bArrSha256 = sha256(bArr);
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 8; i++) {
            sb.append(String.format("%02x", Byte.valueOf(bArrSha256[i])));
        }
        return sb.toString();
    }
}
