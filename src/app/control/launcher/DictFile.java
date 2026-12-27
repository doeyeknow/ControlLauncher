/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public final class DictFile {
    static final int FORMAT = 1;
    static final byte[] MAGIC = {67, 68, 73, 67};
    static final int MAX_BLOB_BYTES = 33554432;
    static final int MAX_WORDS = 2000000;
    static final int MAX_WORD_CHARS = 64;

    private DictFile() {
    }

    public static final class Parsed {
        final byte[] blob;
        final int blobStart;
        final int count;
        final int[] offsets;

        Parsed(byte[] bArr, int[] iArr, int i) {
            this.blob = bArr;
            this.offsets = iArr;
            this.blobStart = i;
            this.count = iArr.length - 1;
        }

        public int count() {
            return this.count;
        }

        public String wordAt(int i) {
            if (i < 0 || i >= this.count) {
                return null;
            }
            int i2 = this.blobStart + this.offsets[i];
            return new String(this.blob, i2, (this.blobStart + this.offsets[i + 1]) - i2, StandardCharsets.UTF_8);
        }
    }

    public static byte[] build(byte[] bArr) {
        if (bArr == null || bArr.length == 0) {
            return null;
        }
        ArrayList arrayList = new ArrayList();
        int length = bArr.length;
        int i = 0;
        int i2 = 0;
        while (i < length) {
            int i3 = i;
            while (i3 < length && bArr[i3] != 10) {
                i3++;
            }
            int i4 = (i3 <= i || bArr[i3 + (-1)] != 13) ? i3 : i3 - 1;
            if (i4 > i) {
                int i5 = i4 - i;
                byte[] bArr2 = new byte[i5];
                System.arraycopy(bArr, i, bArr2, 0, i5);
                String strDecodeStrict = decodeStrict(bArr2);
                if (strDecodeStrict == null || !validWord(strDecodeStrict) || arrayList.size() >= MAX_WORDS) {
                    return null;
                }
                arrayList.add(bArr2);
                i2 += i5;
                if (i2 > MAX_BLOB_BYTES) {
                    return null;
                }
            }
            i = i3 + 1;
        }
        if (arrayList.isEmpty()) {
            return null;
        }
        int size = arrayList.size();
        int i6 = ((size + 1) * 4) + 12;
        byte[] bArr3 = new byte[i2 + i6];
        System.arraycopy(MAGIC, 0, bArr3, 0, 4);
        putInt(bArr3, 4, 1);
        putInt(bArr3, 8, size);
        int length2 = 0;
        for (int i7 = 0; i7 < size; i7++) {
            putInt(bArr3, (i7 * 4) + 12, length2);
            byte[] bArr4 = (byte[]) arrayList.get(i7);
            System.arraycopy(bArr4, 0, bArr3, i6 + length2, bArr4.length);
            length2 += bArr4.length;
        }
        putInt(bArr3, (size * 4) + 12, length2);
        return bArr3;
    }

    public static Parsed parse(byte[] bArr) {
        int i;
        if (bArr != null) {
            try {
                if (bArr.length >= 12 && bArr[0] == MAGIC[0] && bArr[1] == MAGIC[1] && bArr[2] == MAGIC[2] && bArr[3] == MAGIC[3] && getInt(bArr, 4) == 1 && (i = getInt(bArr, 8)) >= 1 && i <= MAX_WORDS) {
                    int i2 = i + 1;
                    int i3 = (i2 * 4) + 12;
                    if (bArr.length >= i3 && bArr.length <= MAX_BLOB_BYTES + i3) {
                        int[] iArr = new int[i2];
                        int i4 = 0;
                        int i5 = 0;
                        while (i4 <= i) {
                            int i6 = getInt(bArr, (i4 * 4) + 12);
                            if (i6 < i5) {
                                return null;
                            }
                            iArr[i4] = i6;
                            i4++;
                            i5 = i6;
                        }
                        if (iArr[0] != 0 || iArr[i] + i3 != bArr.length) {
                            return null;
                        }
                        Parsed parsed = new Parsed(bArr, iArr, i3);
                        int i7 = 0;
                        while (i7 < i) {
                            int i8 = iArr[i7] + i3;
                            i7++;
                            int i9 = iArr[i7] + i3;
                            if (i9 <= i8) {
                                return null;
                            }
                            int i10 = i9 - i8;
                            byte[] bArr2 = new byte[i10];
                            System.arraycopy(bArr, i8, bArr2, 0, i10);
                            String strDecodeStrict = decodeStrict(bArr2);
                            if (strDecodeStrict == null || !validWord(strDecodeStrict)) {
                                return null;
                            }
                        }
                        return parsed;
                    }
                    return null;
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    static String decodeStrict(byte[] bArr) {
        String str = new String(bArr, StandardCharsets.UTF_8);
        byte[] bytes = str.getBytes(StandardCharsets.UTF_8);
        if (bytes.length != bArr.length) {
            return null;
        }
        for (int i = 0; i < bArr.length; i++) {
            if (bytes[i] != bArr[i]) {
                return null;
            }
        }
        return str;
    }

    public static boolean validWord(String str) {
        int length;
        if (str == null || (length = str.length()) < 1 || length > 64) {
            return false;
        }
        for (int i = 0; i < length; i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt != '\'' && !Character.isLetter(cCharAt)) {
                return false;
            }
        }
        return true;
    }

    static void putInt(byte[] bArr, int i, int i2) {
        bArr[i] = (byte) (i2 >>> 24);
        bArr[i + 1] = (byte) (i2 >>> 16);
        bArr[i + 2] = (byte) (i2 >>> 8);
        bArr[i + 3] = (byte) i2;
    }

    static int getInt(byte[] bArr, int i) {
        return (bArr[i + 3] & 255) | ((bArr[i] & 255) << 24) | ((bArr[i + 1] & 255) << 16) | ((bArr[i + 2] & 255) << 8);
    }
}
