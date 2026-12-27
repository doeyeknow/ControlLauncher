/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Environment;
import android.security.KeyChain;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.bouncycastle.asn1.eac.CertificateBody;

public final class NetworkCa {
    public static final String CA_NAME = "Control Network CA";

    private NetworkCa() {
    }

    private static File dir(Context context) {
        File file = new File(context.getFilesDir(), "control-ca");
        file.mkdirs();
        return file;
    }

    private static File certFile(Context context) {
        return new File(dir(context), "ca.der");
    }

    private static File keyFile(Context context) {
        return new File(dir(context), "ca-key.pkcs8");
    }

    public static boolean exists(Context context) {
        return certFile(context).exists() && keyFile(context).exists();
    }

    public static byte[] certDer(Context context) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(certFile(context));
        try {
            byte[] allBytes = fileInputStream.readAllBytes();
            fileInputStream.close();
            return allBytes;
        } catch (Throwable th) {
            try {
                fileInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    public static String fingerprint(Context context) {
        try {
            byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(certDer(context));
            StringBuilder sb = new StringBuilder();
            for (byte b : bArrDigest) {
                sb.append(String.format("%02x", Byte.valueOf(b)));
            }
            return sb.toString();
        } catch (Exception e) {
            return "(unreadable: " + e.getMessage() + ")";
        }
    }

    public static boolean ensureGenerated(Context context) throws Exception {
        if (exists(context)) {
            return false;
        }
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048, new SecureRandom());
        KeyPair keyPairGenerateKeyPair = keyPairGenerator.generateKeyPair();
        byte[] bArrBuildCaCert = buildCaCert(keyPairGenerateKeyPair);
        X509Certificate x509Certificate = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(bArrBuildCaCert));
        x509Certificate.verify(keyPairGenerateKeyPair.getPublic());
        if (x509Certificate.getBasicConstraints() < 0) {
            throw new IllegalStateException("generated cert is not a CA");
        }
        FileOutputStream fileOutputStream = new FileOutputStream(certFile(context));
        try {
            fileOutputStream.write(bArrBuildCaCert);
            fileOutputStream.close();
            FileOutputStream fileOutputStream2 = new FileOutputStream(keyFile(context));
            try {
                fileOutputStream2.write(keyPairGenerateKeyPair.getPrivate().getEncoded());
                fileOutputStream2.close();
                return true;
            } catch (Throwable th) {
                try {
                    fileOutputStream2.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            try {
                fileOutputStream.close();
            } catch (Throwable th4) {
                th3.addSuppressed(th4);
            }
            throw th3;
        }
    }

    private static byte[] buildCaCert(KeyPair keyPair) throws Exception {
        byte[] bArrSeq = seq(concat(oid(new int[]{1, 2, 840, 113549, 1, 1, 11}), new byte[]{5, 0}));
        byte[] bArrSeq2 = seq(concat(rdn(3, CA_NAME), rdn(10, "Control")));
        long jCurrentTimeMillis = System.currentTimeMillis();
        byte[] bArrSeq3 = seq(concat(generalizedTime(new Date(jCurrentTimeMillis - DateUtils.MILLIS_PER_DAY)), generalizedTime(new Date(jCurrentTimeMillis + 315360000000L))));
        byte[] encoded = keyPair.getPublic().getEncoded();
        byte[] bArrExplicit = explicit(3, seq(concat(seq(concat(oid(new int[]{2, 5, 29, 19}), new byte[]{1, 1, -1}, octet(seq(new byte[]{1, 1, -1})))), seq(concat(oid(new int[]{2, 5, 29, 15}), new byte[]{1, 1, -1}, octet(new byte[]{3, 2, 1, 6}))), seq(concat(oid(new int[]{2, 5, 29, 14}), octet(octet(MessageDigest.getInstance("SHA-1").digest(keyPair.getPublic().getEncoded()))))))));
        byte[] bArr = new byte[8];
        new SecureRandom().nextBytes(bArr);
        bArr[0] = (byte) (bArr[0] & 127);
        if (bArr[0] == 0) {
            bArr[0] = 1;
        }
        byte[] bArrSeq4 = seq(concat(explicit(0, integer(new byte[]{2})), integer(bArr), bArrSeq, bArrSeq2, bArrSeq3, bArrSeq2, encoded, bArrExplicit));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(keyPair.getPrivate());
        signature.update(bArrSeq4);
        byte[] bArrSign = signature.sign();
        byte[] bArr2 = new byte[bArrSign.length + 1];
        bArr2[0] = 0;
        System.arraycopy(bArrSign, 0, bArr2, 1, bArrSign.length);
        return seq(concat(bArrSeq4, bArrSeq, tlv(3, bArr2)));
    }

    private static byte[] concat(byte[]... bArr) {
        int length = 0;
        for (byte[] bArr2 : bArr) {
            length += bArr2.length;
        }
        byte[] bArr3 = new byte[length];
        int length2 = 0;
        for (byte[] bArr4 : bArr) {
            System.arraycopy(bArr4, 0, bArr3, length2, bArr4.length);
            length2 += bArr4.length;
        }
        return bArr3;
    }

    private static byte[] tlv(int i, byte[] bArr) {
        byte[] bArr2;
        if (bArr.length < 128) {
            bArr2 = new byte[]{(byte) bArr.length};
        } else if (bArr.length < 256) {
            bArr2 = new byte[]{-127, (byte) bArr.length};
        } else {
            bArr2 = new byte[]{-126, (byte) (bArr.length >> 8), (byte) bArr.length};
        }
        return concat(new byte[]{(byte) i}, bArr2, bArr);
    }

    private static byte[] seq(byte[] bArr) {
        return tlv(48, bArr);
    }

    private static byte[] octet(byte[] bArr) {
        return tlv(4, bArr);
    }

    private static byte[] integer(byte[] bArr) {
        return tlv(2, bArr);
    }

    private static byte[] explicit(int i, byte[] bArr) {
        return tlv(i + 160, bArr);
    }

    private static byte[] oid(int[] iArr) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byteArrayOutputStream.write((iArr[0] * 40) + iArr[1]);
        for (int i = 2; i < iArr.length; i++) {
            int i2 = iArr[i];
            int[] iArr2 = new int[5];
            iArr2[0] = i2 & CertificateBody.profileType;
            int i3 = i2 >> 7;
            int i4 = 1;
            while (i3 > 0) {
                iArr2[i4] = (i3 & CertificateBody.profileType) | 128;
                i3 >>= 7;
                i4++;
            }
            while (i4 > 0) {
                i4--;
                byteArrayOutputStream.write(iArr2[i4]);
            }
        }
        return tlv(6, byteArrayOutputStream.toByteArray());
    }

    private static byte[] rdn(int i, String str) {
        return tlv(49, seq(concat(oid(new int[]{2, 5, 4, i}), tlv(12, str.getBytes(StandardCharsets.UTF_8)))));
    }

    private static byte[] generalizedTime(Date date) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US);
        simpleDateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        return tlv(24, simpleDateFormat.format(date).getBytes(StandardCharsets.US_ASCII));
    }

    public static String pem(String str, byte[] bArr) {
        return "-----BEGIN " + str + "-----\n" + Base64.getMimeEncoder(64, StringUtils.LF.getBytes(StandardCharsets.US_ASCII)).encodeToString(bArr) + "\n-----END " + str + "-----\n";
    }

    private static File repackDir() {
        File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Control Repack");
        file.mkdirs();
        return file;
    }

    public static File exportCertPem(Context context) throws Exception {
        File file = new File(repackDir(), "control-network-ca.pem");
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            fileOutputStream.write(pem("CERTIFICATE", certDer(context)).getBytes(StandardCharsets.US_ASCII));
            fileOutputStream.close();
            return file;
        } catch (Throwable th) {
            try {
                fileOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    public static File exportBundlePem(Context context) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(keyFile(context));
        try {
            byte[] allBytes = fileInputStream.readAllBytes();
            fileInputStream.close();
            File file = new File(repackDir(), "control-network-ca-bundle.pem");
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write(pem("CERTIFICATE", certDer(context)).getBytes(StandardCharsets.US_ASCII));
                fileOutputStream.write(pem("PRIVATE KEY", allBytes).getBytes(StandardCharsets.US_ASCII));
                fileOutputStream.close();
                return file;
            } catch (Throwable th) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            try {
                fileInputStream.close();
            } catch (Throwable th4) {
                th3.addSuppressed(th4);
            }
            throw th3;
        }
    }

    private static DevicePolicyManager dpm(Context context) {
        return (DevicePolicyManager) context.getSystemService("device_policy");
    }

    private static ComponentName admin(Context context) {
        return new ComponentName(context, (Class<?>) AdminReceiver.class);
    }

    public static boolean isInstalled(Context context) {
        DevicePolicyManager devicePolicyManagerDpm;
        try {
            if (!exists(context) || (devicePolicyManagerDpm = dpm(context)) == null) {
                return false;
            }
            return devicePolicyManagerDpm.hasCaCertInstalled(admin(context), certDer(context));
        } catch (Exception e) {
            return false;
        }
    }

    public static final class AddResult {
        public final boolean installed;
        public final String message;
        public final boolean needsUserConfirm;

        AddResult(boolean z, boolean z2, String str) {
            this.installed = z;
            this.needsUserConfirm = z2;
            this.message = str;
        }
    }

    public static AddResult addAutomatically(Context context) {
        String str;
        try {
            boolean zEnsureGenerated = ensureGenerated(context);
            File fileExportCertPem = exportCertPem(context);
            String strFingerprint = fingerprint(context);
            boolean z = true;
            if (isInstalled(context)) {
                return new AddResult(true, false, "Control Network CA already in the user trust store ✓\nSHA-256 " + strFingerprint + "\nCert PEM: " + fileExportCertPem.getAbsolutePath());
            }
            DevicePolicyManager devicePolicyManagerDpm = dpm(context);
            String str2 = "Generated ";
            if (devicePolicyManagerDpm != null && devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
                boolean zInstallCaCert = devicePolicyManagerDpm.installCaCert(admin(context), certDer(context));
                if (!zInstallCaCert || !isInstalled(context)) {
                    z = false;
                }
                if (!zEnsureGenerated) {
                    str2 = "Existing ";
                }
                if (z) {
                    str = " installed silently as device owner ✓ (verified in trust store)";
                } else {
                    str = " installCaCert returned " + zInstallCaCert + ", verified=" + z;
                }
                return new AddResult(z, false, str2 + CA_NAME + str + "\nSHA-256 " + strFingerprint + "\nCert PEM: " + fileExportCertPem.getAbsolutePath() + "\nDebuggable apps trust user CAs by default; release/API24+ apps do not; pinning refuses it outright.");
            }
            if (!zEnsureGenerated) {
                str2 = "Existing ";
            }
            return new AddResult(false, true, str2 + "Control Network CA. Control is not device owner, so Android requires your confirmation (and a screen lock) on the system install screen — no road skips that without device owner.\nSHA-256 " + strFingerprint + "\nCert PEM: " + fileExportCertPem.getAbsolutePath());
        } catch (Exception e) {
            return new AddResult(false, false, "CA add failed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    public static Intent installIntent(Context context) throws Exception {
        Intent intentCreateInstallIntent = KeyChain.createInstallIntent();
        intentCreateInstallIntent.putExtra("CERT", certDer(context));
        intentCreateInstallIntent.putExtra(FinderChrome.SORT_NAME, CA_NAME);
        return intentCreateInstallIntent;
    }

    public static String statusLine(Context context) {
        String str;
        if (!exists(context)) {
            return "Monitoring CA: not generated yet — tap “Add CA automatically”.";
        }
        String strSubstring = fingerprint(context).substring(0, 16);
        if (isInstalled(context)) {
            str = "installed in user trust store ✓";
        } else {
            str = "NOT in trust store yet";
        }
        return "Monitoring CA: generated · SHA-256 " + strSubstring + "… · " + str;
    }
}
