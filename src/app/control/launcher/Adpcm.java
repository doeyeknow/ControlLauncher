/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class Adpcm {
    private int predicted;
    private int stepIndex;
    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, NfcShare.INS_PUT_CHUNK, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};
    private static final int[] INDEX_DELTA = {-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};

    public void reset() {
        this.predicted = 0;
        this.stepIndex = 0;
    }

    public byte[] encode(short[] sArr) {
        byte[] bArr = new byte[(sArr.length + 1) / 2];
        for (int i = 0; i < sArr.length; i++) {
            int iEncodeSample = encodeSample(sArr[i]);
            if ((i & 1) == 0) {
                bArr[i / 2] = (byte) (iEncodeSample & 15);
            } else {
                int i2 = i / 2;
                bArr[i2] = (byte) (((byte) (iEncodeSample << 4)) | bArr[i2]);
            }
        }
        return bArr;
    }

    private int encodeSample(short s) {
        int i;
        int i2;
        int i3 = STEP[this.stepIndex];
        int i4 = s - this.predicted;
        if (i4 >= 0) {
            i = 0;
        } else {
            i4 = -i4;
            i = 8;
        }
        if (i4 >= i3) {
            i |= 4;
            i4 -= i3;
            i2 = i3 + 0;
        } else {
            i2 = 0;
        }
        int i5 = i3 >> 1;
        if (i4 >= i5) {
            i |= 2;
            i4 -= i5;
            i2 += i5;
        }
        int i6 = i5 >> 1;
        if (i4 >= i6) {
            i |= 1;
            i2 += i6;
        }
        int i7 = this.predicted;
        if ((i & 8) != 0) {
            i2 = -i2;
        }
        this.predicted = i7 + i2;
        if (this.predicted > 32767) {
            this.predicted = 32767;
        }
        if (this.predicted < -32768) {
            this.predicted = -32768;
        }
        this.stepIndex += INDEX_DELTA[i];
        if (this.stepIndex < 0) {
            this.stepIndex = 0;
        }
        if (this.stepIndex > 88) {
            this.stepIndex = 88;
        }
        return i;
    }

    public short[] decode(byte[] bArr, int i) {
        short[] sArr = new short[i];
        for (int i2 = 0; i2 < i; i2++) {
            int i3 = bArr[i2 / 2] & 255;
            if ((i2 & 1) != 0) {
                i3 >>= 4;
            }
            sArr[i2] = (short) decodeSample(i3 & 15);
        }
        return sArr;
    }

    private int decodeSample(int i) {
        int i2 = STEP[this.stepIndex];
        int i3 = i2 >> 3;
        if ((i & 4) != 0) {
            i3 += i2;
        }
        if ((i & 2) != 0) {
            i3 += i2 >> 1;
        }
        if ((i & 1) != 0) {
            i3 += i2 >> 2;
        }
        int i4 = this.predicted;
        if ((i & 8) != 0) {
            i3 = -i3;
        }
        this.predicted = i4 + i3;
        if (this.predicted > 32767) {
            this.predicted = 32767;
        }
        if (this.predicted < -32768) {
            this.predicted = -32768;
        }
        this.stepIndex += INDEX_DELTA[i];
        if (this.stepIndex < 0) {
            this.stepIndex = 0;
        }
        if (this.stepIndex > 88) {
            this.stepIndex = 88;
        }
        return this.predicted;
    }

    public static byte[] encodeBurst(short[] sArr) {
        Adpcm adpcm = new Adpcm();
        adpcm.reset();
        return adpcm.encode(sArr);
    }

    public static short[] decodeBurst(byte[] bArr, int i) {
        Adpcm adpcm = new Adpcm();
        adpcm.reset();
        return adpcm.decode(bArr, i);
    }

    public static int samplesIn(byte[] bArr) {
        return bArr.length * 2;
    }
}
