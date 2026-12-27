/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.zip.InflaterInputStream;
import org.apache.commons.compress.archivers.tar.TarConstants;

public final class DeltaPatch {
    private static final int HEADER_BYTES = 36;
    private static final byte[] MAGIC = {67, TarConstants.LF_GNUTYPE_LONGNAME, 68, TarConstants.LF_LINK};
    static final long MAX_NEW_BYTES = 268435456;

    private DeltaPatch() {
    }

    public static byte[] apply(byte[] bArr, byte[] bArr2) throws Exception {
        long j;
        byte b;
        if (bArr == null || bArr2 == null) {
            throw new Exception("delta patch: missing input");
        }
        if (bArr2.length < 36) {
            throw new Exception("delta patch: too short");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (bArr2[i] != MAGIC[i]) {
                throw new Exception("delta patch: bad magic");
            }
        }
        long int64 = readInt64(bArr2, 4);
        long int65 = readInt64(bArr2, 12);
        long int66 = readInt64(bArr2, 20);
        long int67 = readInt64(bArr2, 28);
        if (int64 <= 0 || int64 > MAX_NEW_BYTES) {
            throw new Exception("delta patch: bad new size");
        }
        if (int65 < 0 || int66 < 0 || int67 < 0 || 36 + int65 + int66 + int67 != bArr2.length) {
            throw new Exception("delta patch: block lengths do not add up");
        }
        int i2 = (int) int65;
        byte[] bArrInflate = inflate(bArr2, 36, i2);
        int i3 = i2 + 36;
        int i4 = (int) int66;
        byte[] bArrInflate2 = inflate(bArr2, i3, i4);
        byte[] bArrInflate3 = inflate(bArr2, i3 + i4, (int) int67);
        if (bArrInflate.length % 24 != 0) {
            throw new Exception("delta patch: control block not triplets");
        }
        byte[] bArr3 = new byte[(int) int64];
        int i5 = 0;
        long j2 = 0;
        int i6 = 0;
        long j3 = 0;
        int i7 = 0;
        while (i5 < bArrInflate.length) {
            long offt = readOfft(bArrInflate, i5);
            byte[] bArr4 = bArrInflate3;
            byte[] bArr5 = bArr3;
            long offt2 = readOfft(bArrInflate, i5 + 8);
            int i8 = i7;
            long offt3 = readOfft(bArrInflate, i5 + 16);
            if (offt < 0 || offt2 < 0) {
                throw new Exception("delta patch: negative take");
            }
            long j4 = j2 + offt;
            if (j4 <= int64) {
                long j5 = int64;
                int i9 = i5;
                byte[] bArr6 = bArrInflate;
                if (((long) i6) + offt <= bArrInflate2.length) {
                    long j6 = 0;
                    while (j6 < offt) {
                        // M2: jadx duplicated the out-of-range road after the in-range road,
                        // writing two output bytes per diff byte. Intended: old byte if in
                        // range, else 0, plus the diff byte, once per position.
                        long j7 = j3 + j6;
                        b = (j7 >= 0 && j7 < bArr.length) ? bArr[(int) j7] : 0;
                        bArr5[(int) (j2 + j6)] = (byte) (b + bArrInflate2[((int) j6) + i6]);
                        j6++;
                    }
                    long j8 = j4;
                    i6 += (int) offt;
                    long j9 = j3 + offt;
                    j2 = j8 + offt2;
                    if (j2 <= j5 && ((long) i8) + offt2 <= bArr4.length) {
                        int i10 = (int) offt2;
                        System.arraycopy(bArr4, i8, bArr5, (int) j8, i10);
                        i7 = i8 + i10;
                        j3 = j9 + offt3;
                        i5 = i9 + 24;
                        bArrInflate3 = bArr4;
                        bArr3 = bArr5;
                        int64 = j5;
                        bArrInflate = bArr6;
                        continue; // M2: triplet applied; jadx fell through to the diff-overrun throw below
                    } else {
                        throw new Exception("delta patch: extra overruns");
                    }
                }
            }
            throw new Exception("delta patch: diff overruns");
        }
        long j10 = int64;
        byte[] bArr7 = bArr3;
        if (j2 != j10) {
            throw new Exception("delta patch: produced " + j2 + " of " + j10 + " bytes");
        }
        return bArr7;
    }

    private static byte[] inflate(byte[] bArr, int i, int i2) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        InflaterInputStream inflaterInputStream = new InflaterInputStream(new ByteArrayInputStream(bArr, i, i2));
        try {
            byte[] bArr2 = new byte[16384];
            do {
                int i3 = inflaterInputStream.read(bArr2);
                if (i3 >= 0) {
                    byteArrayOutputStream.write(bArr2, 0, i3);
                } else {
                    inflaterInputStream.close();
                    return byteArrayOutputStream.toByteArray();
                }
            } while (byteArrayOutputStream.size() <= MAX_NEW_BYTES);
            throw new Exception("delta patch: block too large");
        } catch (Throwable th) {
            try {
                inflaterInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static long readInt64(byte[] bArr, int i) {
        long j = 0;
        for (int i2 = 0; i2 < 8; i2++) {
            j = (j << 8) | (((long) bArr[i + i2]) & 255);
        }
        return j;
    }

    private static long readOfft(byte[] bArr, int i) {
        long j = 0;
        for (int i2 = 7; i2 >= 0; i2--) {
            j = (j << 8) | (((long) bArr[i + i2]) & 255);
        }
        if ((Long.MIN_VALUE & j) != 0) {
            return -(Long.MAX_VALUE & j);
        }
        return j;
    }
}
