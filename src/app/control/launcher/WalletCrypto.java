/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.apache.commons.lang3.CharUtils;

public final class WalletCrypto {
    private static final int FAILURE_DETAIL_CHARS = 120;
    private static final int IV_BYTES = 12;
    private static final int MESSAGE_CAP_CHARS = 2000;
    private static final int TAG_BITS = 128;
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final CipherSupplier DEFAULT_SUPPLIER = new CipherSupplier() { // from class: app.control.launcher.WalletCrypto.1
        @Override // app.control.launcher.WalletCrypto.CipherSupplier
        public String name() {
            return "default";
        }

        @Override // app.control.launcher.WalletCrypto.CipherSupplier
        public Cipher get() throws Exception {
            return Cipher.getInstance(WalletCrypto.TRANSFORMATION);
        }
    };
    private static final CipherSupplier KEYSTORE_SUPPLIER = new CipherSupplier() { // from class: app.control.launcher.WalletCrypto.2
        @Override // app.control.launcher.WalletCrypto.CipherSupplier
        public String name() {
            return "keystore";
        }

        @Override // app.control.launcher.WalletCrypto.CipherSupplier
        public Cipher get() throws Exception {
            return Cipher.getInstance(WalletCrypto.TRANSFORMATION, "AndroidKeyStore");
        }
    };
    private static final CipherSupplier OPENSSL_SUPPLIER = new CipherSupplier() { // from class: app.control.launcher.WalletCrypto.3
        @Override // app.control.launcher.WalletCrypto.CipherSupplier
        public String name() {
            return "androidopenssl";
        }

        @Override // app.control.launcher.WalletCrypto.CipherSupplier
        public Cipher get() throws Exception {
            return Cipher.getInstance(WalletCrypto.TRANSFORMATION, "AndroidOpenSSL");
        }
    };
    private static final CipherSupplier[] SUPPLIERS = {DEFAULT_SUPPLIER, OPENSSL_SUPPLIER, KEYSTORE_SUPPLIER};

    interface CipherSupplier {
        Cipher get() throws Exception;

        String name();
    }

    public static final class AllFailedException extends Exception {
        AllFailedException(String str, Throwable th) {
            super(str, th);
        }
    }

    private WalletCrypto() {
    }

    static CipherSupplier[] suppliers() {
        return (CipherSupplier[]) SUPPLIERS.clone();
    }

    private static String failureShort(Exception exc) {
        String simpleName = exc.getClass().getSimpleName();
        String message = exc.getMessage();
        if (message == null) {
            return simpleName;
        }
        String strTrim = message.replace('\n', ' ').replace(CharUtils.CR, ' ').trim();
        if (strTrim.isEmpty()) {
            return simpleName;
        }
        if (strTrim.length() > 120) {
            strTrim = strTrim.substring(0, 120);
        }
        return simpleName + ": " + strTrim;
    }

    public static byte[] encrypt(SecretKey secretKey, byte[] bArr) throws Exception {
        return encrypt(secretKey, bArr, SUPPLIERS);
    }

    static byte[] encrypt(SecretKey secretKey, byte[] bArr, CipherSupplier[] cipherSupplierArr) throws Exception {
        StringBuilder sb = new StringBuilder();
        int length = cipherSupplierArr.length;
        Exception exc = null;
        int i = 0;
        while (i < length) {
            CipherSupplier cipherSupplier = cipherSupplierArr[i];
            try {
                return encryptOnce(cipherSupplier, secretKey, bArr);
            } catch (Exception e) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(cipherSupplier.name()).append('=').append(failureShort(e));
                i++;
                exc = e;
            }
        }
        throw allFailed(sb.toString(), exc);
    }

    private static byte[] encryptOnce(CipherSupplier cipherSupplier, SecretKey secretKey, byte[] bArr) throws Exception {
        Cipher cipher = cipherSupplier.get();
        cipher.init(1, secretKey);
        byte[] iv = cipher.getIV();
        if (iv == null || iv.length != 12) {
            throw new IllegalStateException("cipher did not generate a 12-byte IV");
        }
        byte[] bArrDoFinal = cipher.doFinal(bArr);
        byte[] bArr2 = new byte[bArrDoFinal.length + 12];
        System.arraycopy(iv, 0, bArr2, 0, 12);
        System.arraycopy(bArrDoFinal, 0, bArr2, 12, bArrDoFinal.length);
        return bArr2;
    }

    public static byte[] decrypt(SecretKey secretKey, byte[] bArr) throws Exception {
        return decrypt(secretKey, bArr, SUPPLIERS);
    }

    static byte[] decrypt(SecretKey secretKey, byte[] bArr, CipherSupplier[] cipherSupplierArr) throws Exception {
        if (bArr == null || bArr.length <= 12) {
            throw new IllegalArgumentException("ciphertext too short");
        }
        byte[] bArr2 = new byte[12];
        int i = 0;
        System.arraycopy(bArr, 0, bArr2, 0, 12);
        StringBuilder sb = new StringBuilder();
        int length = cipherSupplierArr.length;
        Exception exc = null;
        while (i < length) {
            CipherSupplier cipherSupplier = cipherSupplierArr[i];
            try {
                Cipher cipher = cipherSupplier.get();
                cipher.init(2, secretKey, new GCMParameterSpec(128, bArr2));
                return cipher.doFinal(bArr, 12, bArr.length - 12);
            } catch (Exception e) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(cipherSupplier.name()).append('=').append(failureShort(e));
                i++;
                exc = e;
            }
        }
        throw allFailed(sb.toString(), exc);
    }

    private static Exception allFailed(String str, Exception exc) {
        String strSubstring = "No cipher worked: " + str;
        if (strSubstring.length() > 2000) {
            strSubstring = strSubstring.substring(0, 2000);
        }
        return new AllFailedException(strSubstring, exc);
    }
}
