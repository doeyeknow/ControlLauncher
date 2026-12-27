/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.AlgorithmParameterSpec;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.security.auth.x500.X500Principal;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.bouncycastle.asn1.cmc.BodyPartID;

public final class ApkRepack {
    static final int CHUNK_SIZE = 1048576;
    public static final String DEFAULT_KEY_ALIAS = "control.apk.repack";
    static final int PADDING_BLOCK_ID = 1114793335;
    static final int SIG_ALG_RSA_PKCS1_SHA256 = 259;
    static final byte[] SIG_BLOCK_MAGIC = "APK Sig Block 42".getBytes(StandardCharsets.US_ASCII);
    static final int V2_BLOCK_ID = 1896449818;

    private ApkRepack() {
    }

    public static final class SigningKey {
        public final X509Certificate certificate;
        public final PrivateKey privateKey;

        public SigningKey(PrivateKey privateKey, X509Certificate x509Certificate) {
            this.privateKey = privateKey;
            this.certificate = x509Certificate;
        }
    }

    public static void repackage(File file, Map<String, byte[]> map, Set<String> set, File file2) throws IOException {
        if (map == null) {
            map = Collections.emptyMap();
        }
        if (set == null) {
            set = Collections.emptySet();
        }
        requireDistinct(file, file2);
        for (String str : map.keySet()) {
            requireValidEntryName(str);
            if (isOldSignatureEntry(str)) {
                throw new IllegalArgumentException("replacement is a signature entry: " + str);
            }
            if (map.get(str) == null) {
                throw new IllegalArgumentException("replacement content is null: " + str);
            }
        }
        ArrayList arrayList = new ArrayList();
        HashSet hashSet = new HashSet();
        ZipFile zipFile = new ZipFile(file);
        try {
            try {
                Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
                while (enumerationEntries.hasMoreElements()) {
                    ZipEntry zipEntryNextElement = enumerationEntries.nextElement();
                    String name = zipEntryNextElement.getName();
                    if (hashSet.add(name) && !set.contains(name) && !isOldSignatureEntry(name)) {
                        byte[] bArr = map.get(name);
                        if (bArr != null) {
                            arrayList.add(Plan.forBytes(name, bArr, zipEntryNextElement.getTime()));
                        } else {
                            arrayList.add(Plan.forBase(zipFile, zipEntryNextElement));
                        }
                    }
                }
                for (Map.Entry<String, byte[]> entry : map.entrySet()) {
                    if (!hashSet.contains(entry.getKey()) && !set.contains(entry.getKey())) {
                        arrayList.add(Plan.forBytes(entry.getKey(), entry.getValue(), System.currentTimeMillis()));
                    }
                }
                if (arrayList.size() > 65535) {
                    throw new IOException("too many entries: " + arrayList.size());
                }
                writeZip(zipFile, arrayList, file2);
                try {
                    zipFile.close();
                } catch (IOException e) {
                }
            } catch (Throwable th) {
                try {
                    zipFile.close();
                } catch (IOException e2) {
                }
                throw th;
            }
        } catch (IOException | RuntimeException e3) {
            deleteQuietly(file2);
            throw e3;
        }
    }

    public static boolean isOldSignatureEntry(String str) {
        if (str == null) {
            return false;
        }
        String upperCase = str.toUpperCase(Locale.US);
        if (!upperCase.startsWith("META-INF/")) {
            return false;
        }
        String strSubstring = upperCase.substring("META-INF/".length());
        if (strSubstring.indexOf(47) >= 0) {
            return false;
        }
        return strSubstring.equals("MANIFEST.MF") || strSubstring.endsWith(".SF") || strSubstring.endsWith(".RSA") || strSubstring.endsWith(".DSA") || strSubstring.endsWith(".EC") || strSubstring.startsWith("SIG-");
    }

    private static final class Plan {
        int align;
        ZipEntry baseEntry;
        byte[] bytes;
        long compressedSize;
        long crc;
        int dosDate;
        int dosTime;
        int flags;
        long localOffset;
        int method;
        String name;
        byte[] nameBytes;
        long size;

        private Plan() {
        }

        static Plan forBytes(String str, byte[] bArr, long j) {
            Plan plan = new Plan();
            plan.init(str, j);
            plan.bytes = bArr;
            plan.size = bArr.length;
            CRC32 crc32 = new CRC32();
            crc32.update(bArr);
            plan.crc = crc32.getValue();
            plan.method = plan.mustStore() ? 0 : 8;
            plan.finishMethod();
            return plan;
        }

        static Plan forBase(ZipFile zipFile, ZipEntry zipEntry) throws IOException {
            Plan plan = new Plan();
            plan.init(zipEntry.getName(), zipEntry.getTime());
            plan.baseEntry = zipEntry;
            plan.size = zipEntry.getSize();
            plan.crc = zipEntry.getCrc();
            long j = 0;
            if (plan.size < 0 || plan.crc < 0) {
                CRC32 crc32 = new CRC32();
                InputStream inputStream = zipFile.getInputStream(zipEntry);
                try {
                    byte[] bArr = new byte[65536];
                    while (true) {
                        int i = inputStream.read(bArr);
                        if (i < 0) {
                            break;
                        }
                        crc32.update(bArr, 0, i);
                        j += (long) i;
                    }
                    inputStream.close();
                    plan.size = j;
                    plan.crc = crc32.getValue();
                } catch (Throwable th) {
                    inputStream.close();
                    throw th;
                }
            }
            if (plan.mustStore() || zipEntry.getMethod() == 0) {
                plan.method = 0;
            } else {
                plan.method = 8;
            }
            plan.finishMethod();
            return plan;
        }

        private void init(String str, long j) {
            this.name = str;
            this.nameBytes = str.getBytes(StandardCharsets.UTF_8);
            boolean z = false;
            for (byte b : this.nameBytes) {
                if ((b & 128) != 0) {
                    z = true;
                }
            }
            this.flags = z ? 2048 : 0;
            int[] iArrDosDateTime = ApkRepack.dosDateTime(j);
            this.dosTime = iArrDosDateTime[0];
            this.dosDate = iArrDosDateTime[1];
        }

        private boolean mustStore() {
            return this.name.equals("resources.arsc") || (this.bytes != null && this.name.endsWith(".so")) || this.name.endsWith(SharePayload.PAGE_PATH);
        }

        private void finishMethod() {
            if (!this.name.endsWith(".so") || this.method != 0) {
                if (this.method != 0) {
                    this.align = 1;
                    return;
                } else {
                    this.align = 4;
                    return;
                }
            }
            this.align = 4096;
        }

        InputStream open(ZipFile zipFile) throws IOException {
            return this.bytes != null ? new ByteArrayInputStream(this.bytes) : zipFile.getInputStream(this.baseEntry);
        }
    }

    private static void writeZip(ZipFile zipFile, List<Plan> list, File file) throws IOException {
        ensureParent(file);
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "rw");
        try {
            randomAccessFile.setLength(0L);
            Iterator<Plan> it = list.iterator();
            while (true) {
                if (it.hasNext()) {
                    Plan next = it.next();
                    next.localOffset = randomAccessFile.getFilePointer();
                    requireZip32(next.localOffset, "local header offset");
                    int iAlignmentPadding = alignmentPadding(next.localOffset + 30 + ((long) next.nameBytes.length), next.align);
                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(30);
                    put32(byteArrayOutputStream, 67324752L);
                    put16(byteArrayOutputStream, next.method == 8 ? 20 : 10);
                    put16(byteArrayOutputStream, next.flags);
                    put16(byteArrayOutputStream, next.method);
                    put16(byteArrayOutputStream, next.dosTime);
                    put16(byteArrayOutputStream, next.dosDate);
                    put32(byteArrayOutputStream, next.crc);
                    put32(byteArrayOutputStream, 0L);
                    put32(byteArrayOutputStream, next.size);
                    put16(byteArrayOutputStream, next.nameBytes.length);
                    put16(byteArrayOutputStream, iAlignmentPadding);
                    randomAccessFile.write(byteArrayOutputStream.toByteArray());
                    randomAccessFile.write(next.nameBytes);
                    if (iAlignmentPadding > 0) {
                        ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream(iAlignmentPadding);
                        put16(byteArrayOutputStream2, 55605);
                        put16(byteArrayOutputStream2, iAlignmentPadding - 4);
                        for (int i = 4; i < iAlignmentPadding; i++) {
                            byteArrayOutputStream2.write(0);
                        }
                        randomAccessFile.write(byteArrayOutputStream2.toByteArray());
                    }
                    long filePointer = randomAccessFile.getFilePointer();
                    if (next.align > 1 && filePointer % ((long) next.align) != 0) {
                        throw new IOException("alignment failed for " + next.name + " at " + filePointer);
                    }
                    next.compressedSize = writeEntryData(zipFile, next, randomAccessFile);
                    requireZip32(next.compressedSize, "compressed size");
                    long filePointer2 = randomAccessFile.getFilePointer();
                    randomAccessFile.seek(next.localOffset + 18);
                    byte[] bArr = new byte[4];
                    put32(bArr, 0, next.compressedSize);
                    randomAccessFile.write(bArr);
                    randomAccessFile.seek(filePointer2);
                } else {
                    long filePointer3 = randomAccessFile.getFilePointer();
                    requireZip32(filePointer3, "central directory offset");
                    for (Plan plan : list) {
                        ByteArrayOutputStream byteArrayOutputStream3 = new ByteArrayOutputStream(46);
                        put32(byteArrayOutputStream3, 33639248L);
                        put16(byteArrayOutputStream3, 20);
                        put16(byteArrayOutputStream3, plan.method == 8 ? 20 : 10);
                        put16(byteArrayOutputStream3, plan.flags);
                        put16(byteArrayOutputStream3, plan.method);
                        put16(byteArrayOutputStream3, plan.dosTime);
                        put16(byteArrayOutputStream3, plan.dosDate);
                        put32(byteArrayOutputStream3, plan.crc);
                        put32(byteArrayOutputStream3, plan.compressedSize);
                        put32(byteArrayOutputStream3, plan.size);
                        put16(byteArrayOutputStream3, plan.nameBytes.length);
                        put16(byteArrayOutputStream3, 0);
                        put16(byteArrayOutputStream3, 0);
                        put16(byteArrayOutputStream3, 0);
                        put16(byteArrayOutputStream3, 0);
                        put32(byteArrayOutputStream3, 0L);
                        put32(byteArrayOutputStream3, plan.localOffset);
                        randomAccessFile.write(byteArrayOutputStream3.toByteArray());
                        randomAccessFile.write(plan.nameBytes);
                    }
                    long filePointer4 = randomAccessFile.getFilePointer() - filePointer3;
                    ByteArrayOutputStream byteArrayOutputStream4 = new ByteArrayOutputStream(22);
                    put32(byteArrayOutputStream4, 101010256L);
                    put16(byteArrayOutputStream4, 0);
                    put16(byteArrayOutputStream4, 0);
                    put16(byteArrayOutputStream4, list.size());
                    put16(byteArrayOutputStream4, list.size());
                    put32(byteArrayOutputStream4, filePointer4);
                    put32(byteArrayOutputStream4, filePointer3);
                    put16(byteArrayOutputStream4, 0);
                    randomAccessFile.write(byteArrayOutputStream4.toByteArray());
                    randomAccessFile.close();
                    return;
                }
            }
        } catch (Throwable th) {
            randomAccessFile.close();
            throw th;
        }
    }

    static int alignmentPadding(long j, int i) {
        if (i <= 1) {
            return 0;
        }
        long j2 = i;
        long j3 = j % j2;
        if (j3 == 0) {
            return 0;
        }
        long j4 = j2 - j3;
        if (j4 < 4) {
            j4 += j2;
        }
        return (int) j4;
    }

    private static long writeEntryData(ZipFile zipFile, Plan plan, RandomAccessFile randomAccessFile) throws IOException {
        CountingOutputStream countingOutputStream = new CountingOutputStream(randomAccessFile);
        CRC32 crc32 = new CRC32();
        InputStream inputStreamOpen = plan.open(zipFile);
        try {
            byte[] bArr = new byte[65536];
            long j = 0;
            if (plan.method == 0) {
                while (true) {
                    int i = inputStreamOpen.read(bArr);
                    if (i < 0) {
                        break;
                    }
                    crc32.update(bArr, 0, i);
                    countingOutputStream.write(bArr, 0, i);
                    j += (long) i;
                }
            } else {
                Deflater deflater = new Deflater(-1, true);
                DeflaterOutputStream deflaterOutputStream = new DeflaterOutputStream(countingOutputStream, deflater, 65536);
                while (true) {
                    try {
                        int i2 = inputStreamOpen.read(bArr);
                        if (i2 < 0) {
                            break;
                        }
                        crc32.update(bArr, 0, i2);
                        deflaterOutputStream.write(bArr, 0, i2);
                        j += (long) i2;
                    } catch (Throwable th) {
                        deflater.end();
                        throw th;
                    }
                }
                deflaterOutputStream.finish();
                deflater.end();
            }
            inputStreamOpen.close();
            if (j != plan.size || crc32.getValue() != plan.crc) {
                throw new IOException("entry changed while copying: " + plan.name);
            }
            return countingOutputStream.count;
        } catch (Throwable th2) {
            inputStreamOpen.close();
            throw th2;
        }
    }

    private static final class CountingOutputStream extends OutputStream {
        long count;
        private final RandomAccessFile raf;

        CountingOutputStream(RandomAccessFile randomAccessFile) {
            this.raf = randomAccessFile;
        }

        @Override // java.io.OutputStream
        public void write(int i) throws IOException {
            this.raf.write(i);
            this.count++;
        }

        @Override // java.io.OutputStream
        public void write(byte[] bArr, int i, int i2) throws IOException {
            this.raf.write(bArr, i, i2);
            this.count += (long) i2;
        }
    }

    public static void signV2(File file, File file2, SigningKey signingKey) throws GeneralSecurityException, IOException {
        signV2(file, file2, signingKey.privateKey, signingKey.certificate);
    }

    public static void signV2(File file, File file2, PrivateKey privateKey, X509Certificate x509Certificate) throws GeneralSecurityException, IOException {
        if (privateKey == null || x509Certificate == null) {
            throw new IllegalArgumentException("key and cert required");
        }
        if (!"RSA".equalsIgnoreCase(privateKey.getAlgorithm())) {
            throw new IllegalArgumentException("v2 signer here is RSA only, got " + privateKey.getAlgorithm());
        }
        requireDistinct(file, file2);
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
        try {
            try {
                Eocd eocd = readEocd(randomAccessFile);
                long j = get32(eocd.bytes, 16);
                long j2 = get32(eocd.bytes, 12);
                if (j + j2 != eocd.offset) {
                    throw new IOException("central directory does not end at EOCD (cdOffset=" + j + " cdSize=" + j2 + " eocd=" + eocd.offset + ")");
                }
                long jSigningBlockStart = signingBlockStart(randomAccessFile, j);
                if (jSigningBlockStart < 0) {
                    jSigningBlockStart = j;
                }
                byte[] range = readRange(randomAccessFile, j, j2);
                byte[] bArr = (byte[]) eocd.bytes.clone();
                put32(bArr, 16, jSigningBlockStart);
                byte[] bArrBuildSignedData = buildSignedData(contentDigest(randomAccessFile, jSigningBlockStart, range, bArr), x509Certificate);
                Signature signature = Signature.getInstance("SHA256withRSA");
                signature.initSign(privateKey);
                signature.update(bArrBuildSignedData);
                byte[] bArrBuildSigningBlock = buildSigningBlock(bArrBuildSignedData, signature.sign(), x509Certificate);
                long length = ((long) bArrBuildSigningBlock.length) + jSigningBlockStart;
                requireZip32(length, "signed CD offset");
                byte[] bArr2 = (byte[]) eocd.bytes.clone();
                put32(bArr2, 16, length);
                ensureParent(file2);
                // 3.333 EOF fix: input and output
                // must be separate handles. The
                // merged variable copied from the
                // just-truncated output file ->
                // "unexpected end of file" on
                // every clone/repackage sign.
                RandomAccessFile out333 =
                        new RandomAccessFile(file2, "rw");
                try {
                    out333.setLength(0L);
                    copyRange(randomAccessFile, 0L, jSigningBlockStart, out333);
                    out333.write(bArrBuildSigningBlock);
                    out333.write(range);
                    out333.write(bArr2);
                } finally {
                    out333.close();
                }
            } catch (Throwable th) {
                randomAccessFile.close();
                throw th;
            }
        } catch (IOException | RuntimeException | GeneralSecurityException e) {
            deleteQuietly(file2);
            throw e;
        }
    }

    private static byte[] buildSignedData(byte[] bArr, X509Certificate x509Certificate) throws GeneralSecurityException, IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        put32(byteArrayOutputStream, 259L);
        writeLengthPrefixed(byteArrayOutputStream, bArr);
        ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream();
        writeLengthPrefixed(byteArrayOutputStream2, byteArrayOutputStream.toByteArray());
        ByteArrayOutputStream byteArrayOutputStream3 = new ByteArrayOutputStream();
        writeLengthPrefixed(byteArrayOutputStream3, x509Certificate.getEncoded());
        ByteArrayOutputStream byteArrayOutputStream4 = new ByteArrayOutputStream();
        writeLengthPrefixed(byteArrayOutputStream4, byteArrayOutputStream2.toByteArray());
        writeLengthPrefixed(byteArrayOutputStream4, byteArrayOutputStream3.toByteArray());
        writeLengthPrefixed(byteArrayOutputStream4, new byte[0]);
        return byteArrayOutputStream4.toByteArray();
    }

    private static byte[] buildSigningBlock(byte[] bArr, byte[] bArr2, X509Certificate x509Certificate) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        put32(byteArrayOutputStream, 259L);
        writeLengthPrefixed(byteArrayOutputStream, bArr2);
        ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream();
        writeLengthPrefixed(byteArrayOutputStream2, byteArrayOutputStream.toByteArray());
        ByteArrayOutputStream byteArrayOutputStream3 = new ByteArrayOutputStream();
        writeLengthPrefixed(byteArrayOutputStream3, bArr);
        writeLengthPrefixed(byteArrayOutputStream3, byteArrayOutputStream2.toByteArray());
        writeLengthPrefixed(byteArrayOutputStream3, x509Certificate.getPublicKey().getEncoded());
        ByteArrayOutputStream byteArrayOutputStream4 = new ByteArrayOutputStream();
        writeLengthPrefixed(byteArrayOutputStream4, byteArrayOutputStream3.toByteArray());
        ByteArrayOutputStream byteArrayOutputStream5 = new ByteArrayOutputStream();
        writeLengthPrefixed(byteArrayOutputStream5, byteArrayOutputStream4.toByteArray());
        byte[] bArrIdValuePair = idValuePair(V2_BLOCK_ID, byteArrayOutputStream5.toByteArray());
        long length = ((long) bArrIdValuePair.length) + 8 + 8 + 16;
        long j = (4096 - (length % 4096)) % 4096;
        if (j > 0 && j < 12) {
            j += 4096;
        }
        byte[] bArrIdValuePair2 = new byte[0];
        if (j > 0) {
            bArrIdValuePair2 = idValuePair(PADDING_BLOCK_ID, new byte[((int) j) - 12]);
        }
        long length2 = length + ((long) bArrIdValuePair2.length);
        ByteArrayOutputStream byteArrayOutputStream6 = new ByteArrayOutputStream((int) length2);
        long j2 = length2 - 8;
        put64(byteArrayOutputStream6, j2);
        byteArrayOutputStream6.write(bArrIdValuePair);
        byteArrayOutputStream6.write(bArrIdValuePair2);
        put64(byteArrayOutputStream6, j2);
        byteArrayOutputStream6.write(SIG_BLOCK_MAGIC);
        return byteArrayOutputStream6.toByteArray();
    }

    private static byte[] idValuePair(int i, byte[] bArr) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(bArr.length + 12);
        put64(byteArrayOutputStream, ((long) bArr.length) + 4);
        put32(byteArrayOutputStream, i);
        byteArrayOutputStream.write(bArr);
        return byteArrayOutputStream.toByteArray();
    }

    private static byte[] contentDigest(RandomAccessFile randomAccessFile, long j, byte[] bArr, byte[] bArr2) throws GeneralSecurityException, IOException {
        ArrayList arrayList = new ArrayList();
        byte[] bArr3 = new byte[1048576];
        long j2 = 0;
        while (j2 < j) {
            int iMin = (int) Math.min(FileUtils.ONE_MB, j - j2);
            randomAccessFile.seek(j2);
            randomAccessFile.readFully(bArr3, 0, iMin);
            arrayList.add(chunkDigest(bArr3, iMin));
            j2 += (long) iMin;
        }
        addSectionDigests(bArr, arrayList);
        addSectionDigests(bArr2, arrayList);
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        messageDigest.update((byte) 90);
        byte[] bArr4 = new byte[4];
        put32(bArr4, 0, arrayList.size());
        messageDigest.update(bArr4);
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            messageDigest.update((byte[]) it.next());
        }
        return messageDigest.digest();
    }

    private static void addSectionDigests(byte[] bArr, List<byte[]> list) throws GeneralSecurityException {
        for (int i = 0; i < bArr.length; i += 1048576) {
            int iMin = Math.min(1048576, bArr.length - i);
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            messageDigest.update((byte) -91);
            byte[] bArr2 = new byte[4];
            put32(bArr2, 0, iMin);
            messageDigest.update(bArr2);
            messageDigest.update(bArr, i, iMin);
            list.add(messageDigest.digest());
        }
    }

    private static byte[] chunkDigest(byte[] bArr, int i) throws GeneralSecurityException {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        messageDigest.update((byte) -91);
        byte[] bArr2 = new byte[4];
        put32(bArr2, 0, i);
        messageDigest.update(bArr2);
        messageDigest.update(bArr, 0, i);
        return messageDigest.digest();
    }

    public static SigningKey getOrCreateSigningKey() throws GeneralSecurityException, IOException {
        return getOrCreateSigningKey(DEFAULT_KEY_ALIAS);
    }

    public static SigningKey getOrCreateSigningKey(String str) throws GeneralSecurityException, IOException {
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            if (keyStore.containsAlias(str)) {
                Key key = keyStore.getKey(str, null);
                Certificate certificate = keyStore.getCertificate(str);
                if ((key instanceof PrivateKey) && (certificate instanceof X509Certificate)) {
                    return new SigningKey((PrivateKey) key, (X509Certificate) certificate);
                }
                throw new GeneralSecurityException("keystore alias exists but is incomplete: " + str);
            }
            try {
                Class<?> cls = Class.forName("android.security.keystore.KeyGenParameterSpec$Builder");
                Object objNewInstance = cls.getConstructor(String.class, Integer.TYPE).newInstance(str, 12);
                call(objNewInstance, "setKeySize", new Class[]{Integer.TYPE}, 2048);
                call(objNewInstance, "setDigests", new Class[]{String[].class}, new String[]{"SHA-256"});
                call(objNewInstance, "setSignaturePaddings", new Class[]{String[].class}, new String[]{"PKCS1"});
                call(objNewInstance, "setCertificateSubject", new Class[]{X500Principal.class}, new X500Principal("CN=Control Repack"));
                call(objNewInstance, "setCertificateSerialNumber", new Class[]{BigInteger.class}, BigInteger.valueOf(System.currentTimeMillis()));
                long jCurrentTimeMillis = System.currentTimeMillis();
                call(objNewInstance, "setCertificateNotBefore", new Class[]{Date.class}, new Date(jCurrentTimeMillis - DateUtils.MILLIS_PER_DAY));
                call(objNewInstance, "setCertificateNotAfter", new Class[]{Date.class}, new Date(jCurrentTimeMillis + 946080000000L));
                Object objInvoke = cls.getMethod("build", new Class[0]).invoke(objNewInstance, new Object[0]);
                KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA", "AndroidKeyStore");
                keyPairGenerator.initialize((AlgorithmParameterSpec) objInvoke);
                keyPairGenerator.generateKeyPair();
                keyStore.load(null);
                Key key2 = keyStore.getKey(str, null);
                Certificate certificate2 = keyStore.getCertificate(str);
                if (!(key2 instanceof PrivateKey) || !(certificate2 instanceof X509Certificate)) {
                    throw new GeneralSecurityException("generated key not readable from keystore: " + str);
                }
                return new SigningKey((PrivateKey) key2, (X509Certificate) certificate2);
            } catch (ReflectiveOperationException e) {
                throw new GeneralSecurityException("AndroidKeyStore key generation failed", e);
            }
        } catch (GeneralSecurityException e2) {
            throw new GeneralSecurityException("AndroidKeyStore unavailable (not on Android?)", e2);
        }
    }

    private static void call(Object obj, String str, Class<?>[] clsArr, Object obj2) throws ReflectiveOperationException {
        obj.getClass().getMethod(str, clsArr).invoke(obj, obj2);
    }

    public static String sha256(File file) throws GeneralSecurityException, IOException {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            byte[] bArr = new byte[65536];
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i < 0) {
                    fileInputStream.close();
                    return hex(messageDigest.digest());
                }
                messageDigest.update(bArr, 0, i);
            }
        } catch (Throwable th) {
            fileInputStream.close();
            throw th;
        }
    }

    public static String sha256(byte[] bArr) throws GeneralSecurityException {
        return hex(MessageDigest.getInstance("SHA-256").digest(bArr));
    }

    public static String certFingerprint(X509Certificate x509Certificate) throws GeneralSecurityException {
        return sha256(x509Certificate.getEncoded());
    }

    public static String signerCertFingerprint(File file) throws GeneralSecurityException, IOException {
        X509Certificate x509CertificateSignerCertificate = signerCertificate(file);
        if (x509CertificateSignerCertificate == null) {
            return null;
        }
        return certFingerprint(x509CertificateSignerCertificate);
    }

    public static X509Certificate signerCertificate(File file) throws GeneralSecurityException, IOException {
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
        try {
            long j = get32(readEocd(randomAccessFile).bytes, 16);
            long jSigningBlockStart = signingBlockStart(randomAccessFile, j);
            if (jSigningBlockStart < 0) {
                randomAccessFile.close();
                return null;
            }
            long j2 = jSigningBlockStart + 8;
            long j3 = (j - 24) - j2;
            if (j3 < 0 || j3 > 16777216) {
                throw new IOException("implausible signing block size");
            }
            Cursor cursor = new Cursor(readRange(randomAccessFile, j2, j3));
            while (cursor.remaining() >= 12) {
                long j4 = cursor.read64();
                if (j4 < 4 || j4 - 4 > cursor.remaining()) {
                    throw new IOException("malformed signing block pair");
                }
                int i = cursor.read32();
                byte[] bytes = cursor.readBytes(((int) j4) - 4);
                if (i == V2_BLOCK_ID) {
                    X509Certificate x509CertificateFirstCertFromV2Value = firstCertFromV2Value(bytes);
                    randomAccessFile.close();
                    return x509CertificateFirstCertFromV2Value;
                }
            }
            randomAccessFile.close();
            return null;
        } catch (Throwable th) {
            randomAccessFile.close();
            throw th;
        }
    }

    private static X509Certificate firstCertFromV2Value(byte[] bArr) throws GeneralSecurityException, IOException {
        try {
            Cursor cursor = new Cursor(bArr);
            if (cursor.remaining() < 4) {
                return null;
            }
            return certFromSigner(new Cursor(new Cursor(cursor.readLengthPrefixed()).readLengthPrefixed()));
        } catch (IOException | GeneralSecurityException e) {
            Cursor cursor2 = new Cursor(bArr);
            if (cursor2.remaining() < 4) {
                return null;
            }
            return certFromSigner(new Cursor(cursor2.readLengthPrefixed()));
        }
    }

    private static X509Certificate certFromSigner(Cursor cursor) throws GeneralSecurityException, IOException {
        Cursor cursor2 = new Cursor(cursor.readLengthPrefixed());
        cursor2.readLengthPrefixed();
        Cursor cursor3 = new Cursor(cursor2.readLengthPrefixed());
        if (cursor3.remaining() < 4) {
            return null;
        }
        Certificate certificateGenerateCertificate = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(cursor3.readLengthPrefixed()));
        if (certificateGenerateCertificate instanceof X509Certificate) {
            return (X509Certificate) certificateGenerateCertificate;
        }
        return null;
    }

    private static long signingBlockStart(RandomAccessFile randomAccessFile, long j) throws IOException {
        if (j < 24 || j > randomAccessFile.length()) {
            return -1L;
        }
        byte[] range = readRange(randomAccessFile, j - 24, 24L);
        for (int i = 0; i < 16; i++) {
            if (range[i + 8] != SIG_BLOCK_MAGIC[i]) {
                return -1L;
            }
        }
        long j2 = get64(range, 0);
        long j3 = j - (j2 + 8);
        if (j3 < 0) {
            throw new IOException("signing block size out of range");
        }
        if (get64(readRange(randomAccessFile, j3, 8L), 0) != j2) {
            throw new IOException("signing block size fields differ");
        }
        return j3;
    }

    private static final class Eocd {
        byte[] bytes;
        long offset;

        private Eocd() {
        }
    }

    private static Eocd readEocd(RandomAccessFile randomAccessFile) throws IOException {
        long length = randomAccessFile.length();
        if (length < 22) {
            throw new IOException("file too small to be a zip");
        }
        int iMin = (int) Math.min(length, 65557L);
        long j = iMin;
        long j2 = length - j;
        byte[] range = readRange(randomAccessFile, j2, j);
        for (int i = iMin - 22; i >= 0; i--) {
            if (get32(range, i) == 101010256) {
                int i2 = get16(range, i + 20);
                if (i + 22 + i2 == iMin) {
                    Eocd eocd = new Eocd();
                    eocd.offset = j2 + ((long) i);
                    eocd.bytes = new byte[i2 + 22];
                    System.arraycopy(range, i, eocd.bytes, 0, eocd.bytes.length);
                    if (get16(eocd.bytes, 4) != 0 || get16(eocd.bytes, 6) != 0) {
                        throw new IOException("multi-disk zip not supported");
                    }
                    return eocd;
                }
            }
        }
        throw new IOException("no zip end-of-central-directory found");
    }

    private static final class Cursor {
        private final byte[] data;
        private int pos;

        Cursor(byte[] bArr) {
            this.data = bArr;
        }

        int remaining() {
            return this.data.length - this.pos;
        }

        int read32() throws IOException {
            if (remaining() < 4) {
                throw new IOException("truncated block");
            }
            int i = (int) ApkRepack.get32(this.data, this.pos);
            this.pos += 4;
            return i;
        }

        long read64() throws IOException {
            if (remaining() < 8) {
                throw new IOException("truncated block");
            }
            long j = ApkRepack.get64(this.data, this.pos);
            this.pos += 8;
            return j;
        }

        byte[] readBytes(int i) throws IOException {
            if (i < 0 || i > remaining()) {
                throw new IOException("truncated block");
            }
            byte[] bArr = new byte[i];
            System.arraycopy(this.data, this.pos, bArr, 0, i);
            this.pos += i;
            return bArr;
        }

        byte[] readLengthPrefixed() throws IOException {
            long j = ApkRepack.get32(this.data, this.pos < this.data.length ? this.pos : 0);
            if (remaining() < 4) {
                throw new IOException("truncated block");
            }
            this.pos += 4;
            if (j > 2147483647L) {
                throw new IOException("length-prefixed field too large");
            }
            return readBytes((int) j);
        }
    }

    private static byte[] readRange(RandomAccessFile randomAccessFile, long j, long j2) throws IOException {
        if (j2 < 0 || j2 > 2147483639) {
            throw new IOException("range too large: " + j2);
        }
        byte[] bArr = new byte[(int) j2];
        randomAccessFile.seek(j);
        randomAccessFile.readFully(bArr);
        return bArr;
    }

    private static void copyRange(RandomAccessFile randomAccessFile, long j, long j2, RandomAccessFile randomAccessFile2) throws IOException {
        randomAccessFile.seek(j);
        byte[] bArr = new byte[65536];
        while (j2 > 0) {
            int i = randomAccessFile.read(bArr, 0, (int) Math.min(65536, j2));
            if (i < 0) {
                throw new IOException("unexpected end of file");
            }
            randomAccessFile2.write(bArr, 0, i);
            j2 -= (long) i;
        }
    }

    private static void writeLengthPrefixed(ByteArrayOutputStream byteArrayOutputStream, byte[] bArr) throws IOException {
        put32(byteArrayOutputStream, bArr.length);
        byteArrayOutputStream.write(bArr);
    }

    private static void put16(ByteArrayOutputStream byteArrayOutputStream, int i) {
        byteArrayOutputStream.write(i & 255);
        byteArrayOutputStream.write((i >>> 8) & 255);
    }

    private static void put32(ByteArrayOutputStream byteArrayOutputStream, long j) {
        byteArrayOutputStream.write(((int) j) & 255);
        byteArrayOutputStream.write(((int) (j >>> 8)) & 255);
        byteArrayOutputStream.write(((int) (j >>> 16)) & 255);
        byteArrayOutputStream.write(((int) (j >>> 24)) & 255);
    }

    private static void put64(ByteArrayOutputStream byteArrayOutputStream, long j) {
        for (int i = 0; i < 8; i++) {
            byteArrayOutputStream.write(((int) (j >>> (i * 8))) & 255);
        }
    }

    private static void put32(byte[] bArr, int i, long j) {
        bArr[i] = (byte) j;
        bArr[i + 1] = (byte) (j >>> 8);
        bArr[i + 2] = (byte) (j >>> 16);
        bArr[i + 3] = (byte) (j >>> 24);
    }

    private static int get16(byte[] bArr, int i) {
        return ((bArr[i + 1] & 255) << 8) | (bArr[i] & 255);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static long get32(byte[] bArr, int i) {
        return ((((long) bArr[i + 3]) & 255) << 24) | (((long) bArr[i]) & 255) | ((((long) bArr[i + 1]) & 255) << 8) | ((((long) bArr[i + 2]) & 255) << 16);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static long get64(byte[] bArr, int i) {
        long j = 0;
        for (int i2 = 7; i2 >= 0; i2--) {
            j = (j << 8) | (((long) bArr[i + i2]) & 255);
        }
        return j;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int[] dosDateTime(long j) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(Math.max(j, 0L));
        int i = calendar.get(1);
        if (i < 1980) {
            return new int[]{0, 33};
        }
        if (i > 2107) {
            i = 2107;
        }
        return new int[]{(calendar.get(11) << 11) | (calendar.get(12) << 5) | (calendar.get(13) / 2), ((calendar.get(2) + 1) << 5) | ((i - 1980) << 9) | calendar.get(5)};
    }

    private static String hex(byte[] bArr) {
        StringBuilder sb = new StringBuilder(bArr.length * 2);
        for (byte b : bArr) {
            sb.append(Character.forDigit((b >>> 4) & 15, 16));
            sb.append(Character.forDigit(b & 15, 16));
        }
        return sb.toString();
    }

    private static void requireValidEntryName(String str) {
        if (str == null || str.isEmpty() || str.startsWith(SharePayload.PAGE_PATH) || str.indexOf(92) >= 0 || str.equals("..") || str.startsWith("../") || str.contains("/../")) {
            throw new IllegalArgumentException("invalid entry name: " + str);
        }
    }

    private static void requireDistinct(File file, File file2) throws IOException {
        if (file.getCanonicalFile().equals(file2.getCanonicalFile())) {
            throw new IllegalArgumentException("input and output are the same file: " + String.valueOf(file));
        }
    }

    private static void requireZip32(long j, String str) throws IOException {
        if (j < 0 || j > BodyPartID.bodyIdMax) {
            throw new IOException(str + " exceeds zip32: " + j);
        }
    }

    private static void ensureParent(File file) throws IOException {
        File parentFile = file.getAbsoluteFile().getParentFile();
        if (parentFile != null && !parentFile.isDirectory() && !parentFile.mkdirs()) {
            throw new IOException("cannot create directory " + String.valueOf(parentFile));
        }
    }

    private static void deleteQuietly(File file) {
        if (file != null) {
            try {
                if (file.exists()) {
                    file.delete();
                }
            } catch (RuntimeException e) {
            }
        }
    }
}
