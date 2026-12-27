/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.CharEncoding;

public final class AdbKeyStore {
    private static final String F_CERT = "adb-key.cert";
    private static final String F_PRIV = "adb-key.pk8";
    private static final String F_PUB = "adb-key.pub";
    private static KeyPair cached;
    private static Certificate cachedCert;
    static volatile String lastPeerFingerprint = "";

    private AdbKeyStore() {
    }

    public static synchronized KeyPair keyPair(Context context) throws Exception {
        if (cached != null) {
            return cached;
        }
        File file = new File(context.getFilesDir(), F_PRIV);
        File file2 = new File(context.getFilesDir(), F_PUB);
        if (file.exists() && file2.exists()) {
            try {
                KeyFactory keyFactory = KeyFactory.getInstance("RSA");
                cached = new KeyPair(keyFactory.generatePublic(new X509EncodedKeySpec(readAll(file2))), keyFactory.generatePrivate(new PKCS8EncodedKeySpec(readAll(file))));
                return cached;
            } catch (Exception e) {
            }
        }
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        cached = keyPairGenerator.generateKeyPair();
        writeAll(file, cached.getPrivate().getEncoded());
        writeAll(file2, cached.getPublic().getEncoded());
        new File(context.getFilesDir(), F_CERT).delete();
        cachedCert = null;
        return cached;
    }

    public static synchronized Certificate certificate(Context context) throws Exception {
        if (cachedCert != null) {
            return cachedCert;
        }
        File file = new File(context.getFilesDir(), F_CERT);
        if (file.exists()) {
            try {
                cachedCert = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(readAll(file)));
                return cachedCert;
            } catch (Exception e) {
            }
        }
        byte[] bArrBuildSelfSignedCert = buildSelfSignedCert(keyPair(context));
        writeAll(file, bArrBuildSelfSignedCert);
        cachedCert = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(bArrBuildSelfSignedCert));
        return cachedCert;
    }

    public static String ownFingerprint(Context context) {
        try {
            return fingerprint(keyPair(context).getPublic().getEncoded());
        } catch (Exception e) {
            return "unavailable";
        }
    }

    public static String fingerprint(byte[] bArr) throws Exception {
        byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(bArr);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8 && i < bArrDigest.length; i++) {
            if (i > 0) {
                sb.append(':');
            }
            sb.append(String.format("%02X", Byte.valueOf(bArrDigest[i])));
        }
        return sb.toString();
    }

    private static byte[] buildSelfSignedCert(KeyPair keyPair) throws Exception {
        byte[] bArrTlv = tlv(48, concat(tlv(6, new byte[]{42, -122, 72, -122, -9, 13, 1, 1, ConstantPoolEntry.CP_InterfaceMethodref}), tlv(5, new byte[0])));
        byte[] bArrDerName = derName("Control ADB");
        byte[] bArrTlv2 = tlv(48, concat(tlv(160, tlv(2, new byte[]{2})), tlv(2, new byte[]{1}), bArrTlv, bArrDerName, tlv(48, concat(tlv(23, "240101000000Z".getBytes(CharEncoding.US_ASCII)), tlv(23, "450101000000Z".getBytes(CharEncoding.US_ASCII)))), bArrDerName, keyPair.getPublic().getEncoded()));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(keyPair.getPrivate());
        signature.update(bArrTlv2);
        return tlv(48, concat(bArrTlv2, bArrTlv, tlv(3, concat(new byte[]{0}, signature.sign()))));
    }

    private static byte[] derName(String str) throws Exception {
        return tlv(48, tlv(49, tlv(48, concat(tlv(6, new byte[]{85, 4, 3}), tlv(12, str.getBytes(CharEncoding.UTF_8))))));
    }

    private static byte[] tlv(int i, byte[] bArr) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byteArrayOutputStream.write(i);
        int length = bArr.length;
        if (length < 128) {
            byteArrayOutputStream.write(length);
        } else if (length < 256) {
            byteArrayOutputStream.write(129);
            byteArrayOutputStream.write(length);
        } else {
            byteArrayOutputStream.write(130);
            byteArrayOutputStream.write((length >> 8) & 255);
            byteArrayOutputStream.write(length & 255);
        }
        byteArrayOutputStream.write(bArr, 0, bArr.length);
        return byteArrayOutputStream.toByteArray();
    }

    private static byte[] concat(byte[]... bArr) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        for (byte[] bArr2 : bArr) {
            byteArrayOutputStream.write(bArr2, 0, bArr2.length);
        }
        return byteArrayOutputStream.toByteArray();
    }

    private static byte[] readAll(File file) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[4096];
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i <= 0) {
                    byte[] byteArray = byteArrayOutputStream.toByteArray();
                    fileInputStream.close();
                    return byteArray;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
        } catch (Throwable th) {
            try {
                fileInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static void writeAll(File file, byte[] bArr) throws Exception {
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            fileOutputStream.write(bArr);
            fileOutputStream.close();
        } catch (Throwable th) {
            try {
                fileOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }
}
