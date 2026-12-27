/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.zip.CRC32;

public final class AudioModem {
    private static final double AMP = 0.5d;
    private static final double CHIME_AMP = 0.13d;
    private static final int CHIME_ATTACK = 144;
    public static final int CHIME_FUNDAMENTAL = 196;
    private static final double CHIME_HARMONIC = 0.08d;
    private static final int CHIME_RELEASE = 192;
    public static final int CHIME_SYMBOL_SAMPLES = 720;
    public static final int CHIME_WINDOW_SAMPLES = 720;
    private static final double DOMINANCE = 1.4d;
    private static final double ENERGY_FLOOR = 250.0d;
    private static final double FAST_AMP = 0.22d;
    private static final int FAST_BAND_CHIME = 2;
    private static final int FAST_BAND_HIGH = 1;
    private static final int FAST_BAND_HIGH92 = 4;
    private static final int FAST_BAND_K12 = 6;
    private static final int FAST_BAND_LOW = 0;
    private static final int FAST_BAND_MID93 = 5;
    private static final int FAST_BAND_NEAR = 3;
    private static final double FAST_DOMINANCE = 1.08d;
    public static final int FAST_LEAD_SILENCE = 1152;
    private static final int FAST_RAMP = 48;
    public static final int FAST_SYMBOL_SAMPLES = 576;
    private static final int FAST_SYNC = 165;
    public static final int FAST_TAIL_SILENCE = 960;
    private static final int FAST_WINDOW_SAMPLES = 480;
    private static final int FILE_BLOCK_SYNC = 165;
    private static final int FILE_SYNC = 90;
    private static final int FILE_SYNC_EVERY = 64;
    public static final int FINE_STEP = 192;
    private static final double HIGH92_AMP = 0.23d;
    private static final int HIGH92_RAMP = 96;
    public static final int HIGH92_SYMBOL_SAMPLES = 480;
    public static final int HIGH92_WINDOW_SAMPLES = 480;
    private static final double K12_AMP = 0.23d;
    private static final int K12_RAMP = 48;
    public static final int K12_SYMBOL_SAMPLES = 240;
    public static final int K12_WINDOW_SAMPLES = 240;
    public static final int LEAD_SILENCE = 4800;
    public static final int MAX_FILE_BYTES = 8192;
    public static final int MAX_PAYLOAD = 200;
    private static final double MID93_AMP = 0.23d;
    private static final int MID93_RAMP = 96;
    public static final int MID93_SYMBOL_SAMPLES = 480;
    public static final int MID93_WINDOW_SAMPLES = 480;
    private static final double NEAR_AMP = 0.23d;
    private static final int NEAR_RAMP = 96;
    public static final int NEAR_SYMBOL_SAMPLES = 480;
    public static final int NEAR_WINDOW_SAMPLES = 480;
    private static final int RAMP = 192;
    public static final int SAMPLE_RATE = 48000;
    public static final int SYMBOL_SAMPLES = 1536;
    private static final int SYNC_A = 6;
    private static final int SYNC_B = 9;
    public static final int TAIL_SILENCE = 2400;
    public static final int WINDOW_SAMPLES = 384;
    public static final int[] LOW_TONES = {14000, 14500, 15000, 15500};
    public static final int[] HIGH_TONES = {VoicePlayer.SAMPLE_RATE, 16500, 17000, 17500};
    public static final int[][] FAST_TONES = {new int[]{2000, 2250, 2500, 2750}, new int[]{AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS, 3250, 3500, 3750}, new int[]{LiveRelay.CHUNK_SAMPLES, 4250, 4500, 4750}, new int[]{5000, 5250, 5500, 5750}};
    public static final int[][] FAST_TONES_HIGH = {new int[]{14000, 14250, 14500, 14750}, new int[]{15000, 15250, 15500, 15750}, new int[]{VoicePlayer.SAMPLE_RATE, 16250, 16500, 16750}, new int[]{17000, 17250, 17500, 17750}};
    public static final int[][] NEAR_TONES = {new int[]{18000, 18125, 18250, 18375}, new int[]{18500, 18625, 18750, 18875}, new int[]{19000, 19125, 19250, 19375}, new int[]{19500, 19625, 19750, 19875}};
    public static final int[][] HIGH92_TONES = {new int[]{12000, 12250, 12500, 12750}, new int[]{13000, 13250, 13500, 13750}, new int[]{14000, 14250, 14500, 14750}, new int[]{15000, 15250, 15500, 15750}};
    public static final int[][] MID93_TONES = {new int[]{8000, 8250, 8500, 8750}, new int[]{9000, 9250, 9500, 9750}, new int[]{10000, 10250, 10500, 10750}, new int[]{11000, 11250, 11500, 11750}};
    public static final int[][] K12_TONES = {new int[]{10125, 10375, 10625, 10875}, new int[]{11125, 11375, 11625, 11875}, new int[]{12125, 12375, 12625, 12875}, new int[]{13125, 13375, 13625, 13875}};
    private static final int[] FILE_PREAMBLE = {255, 0, 255, 0};
    private static final int FILE_HEADER_SYMBOLS = (((FILE_PREAMBLE.length + 1) + 1) + 2) + 4;
    public static final int[][] CHIME_TONES = {new int[]{1568, 1764, 1960, 2156}, new int[]{2352, 2548, 2744, 2940}, new int[]{3136, 3332, 3528, 3724}, new int[]{3920, 4116, 4312, 4508}};
    private static final int[] FAST_PREAMBLE = {0, 255, 0, 255};
    private static final double[] FAST_HANN = buildFastHann(480);
    private static final double[] CHIME_HANN = buildFastHann(720);
    private static final double[] NEAR_HANN = buildFastHann(480);
    private static final double[] HIGH92_HANN = buildFastHann(480);
    private static final double[] MID93_HANN = buildFastHann(480);
    private static final double[] K12_HANN = buildFastHann(240);
    private static final double[] FAST_COEFF = buildFastCoeff(FAST_TONES);
    private static final double[] FAST_COEFF_HIGH = buildFastCoeff(FAST_TONES_HIGH);
    private static final double[] CHIME_COEFF = buildFastCoeff(CHIME_TONES);
    private static final double[] NEAR_COEFF = buildFastCoeff(NEAR_TONES);
    private static final double[] HIGH92_COEFF = buildFastCoeff(HIGH92_TONES);
    private static final double[] MID93_COEFF = buildFastCoeff(MID93_TONES);
    private static final double[] K12_COEFF = buildFastCoeff(K12_TONES);
    private static final int[] PREAMBLE = {0, 15, 0, 15, 0, 15, 0, 15};

    private static double[] buildFastHann(int i) {
        double[] dArr = new double[i];
        for (int i2 = 0; i2 < i; i2++) {
            dArr[i2] = (1.0d - Math.cos((((double) i2) * 6.283185307179586d) / ((double) (i - 1)))) * AMP;
        }
        return dArr;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int fastSymbolSamples(int i) {
        if (i == 6) {
            return 240;
        }
        if (i == 5 || i == 4 || i == 3) {
            return 480;
        }
        if (i == 2) {
            return 720;
        }
        return FAST_SYMBOL_SAMPLES;
    }

    private static int fastWindowSamples(int i) {
        if (i == 6) {
            return 240;
        }
        return (i == 5 || i == 4 || i == 3 || i != 2) ? 480 : 720;
    }

    private static double[] fastHann(int i) {
        if (i == 6) {
            return K12_HANN;
        }
        if (i == 5) {
            return MID93_HANN;
        }
        if (i == 4) {
            return HIGH92_HANN;
        }
        if (i == 3) {
            return NEAR_HANN;
        }
        return i == 2 ? CHIME_HANN : FAST_HANN;
    }

    private static double[] fastCoeffs(int i) {
        if (i == 6) {
            return K12_COEFF;
        }
        if (i == 5) {
            return MID93_COEFF;
        }
        if (i == 4) {
            return HIGH92_COEFF;
        }
        if (i == 3) {
            return NEAR_COEFF;
        }
        if (i == 2) {
            return CHIME_COEFF;
        }
        return i == 1 ? FAST_COEFF_HIGH : FAST_COEFF;
    }

    private static double[] buildFastCoeff(int[][] iArr) {
        double[] dArr = new double[16];
        for (int i = 0; i < 4; i++) {
            for (int i2 = 0; i2 < 4; i2++) {
                dArr[(i * 4) + i2] = Math.cos((((double) iArr[i][i2]) * 6.283185307179586d) / 48000.0d) * 2.0d;
            }
        }
        return dArr;
    }

    private AudioModem() {
    }

    public static int crc16(byte[] bArr, int i, int i2) {
        int i3 = 65535;
        for (int i4 = 0; i4 < i2; i4++) {
            i3 ^= (bArr[i + i4] & 255) << 8;
            for (int i5 = 0; i5 < 8; i5++) {
                int i6 = 32768 & i3;
                int i7 = i3 << 1;
                if (i6 != 0) {
                    i7 ^= 4129;
                }
                i3 = i7 & 65535;
            }
        }
        return i3;
    }

    private static void renderSymbol(short[] sArr, int i, int i2) {
        double d = (((double) LOW_TONES[(i2 >> 2) & 3]) * 6.283185307179586d) / 48000.0d;
        double d2 = (((double) HIGH_TONES[i2 & 3]) * 6.283185307179586d) / 48000.0d;
        for (int i3 = 0; i3 < 1536; i3++) {
            double dCos = 1.0d;
            if (i3 < 192) {
                dCos = (1.0d - Math.cos((((double) i3) * 3.141592653589793d) / 192.0d)) * AMP;
            } else if (i3 >= 1344) {
                dCos = (1.0d - Math.cos((((double) (1535 - i3)) * 3.141592653589793d) / 192.0d)) * AMP;
            }
            double d3 = i3;
            sArr[i + i3] = (short) Math.round((Math.sin(d * d3) + Math.sin(d3 * d2)) * AMP * dCos * 32767.0d);
        }
    }

    public static short[] encode(byte[] bArr) {
        if (bArr == null || bArr.length == 0 || bArr.length > 200) {
            return null;
        }
        int length = bArr.length + 1 + 2;
        byte[] bArr2 = new byte[length];
        bArr2[0] = (byte) bArr.length;
        System.arraycopy(bArr, 0, bArr2, 1, bArr.length);
        int iCrc16 = crc16(bArr2, 0, bArr.length + 1);
        bArr2[length - 2] = (byte) (iCrc16 >> 8);
        bArr2[length - 1] = (byte) iCrc16;
        int i = bArr[0] & 255;
        int length2 = (PREAMBLE.length + 2 + 2 + (length * 2)) * SYMBOL_SAMPLES;
        int i2 = LEAD_SILENCE;
        short[] sArr = new short[length2 + LEAD_SILENCE + TAIL_SILENCE];
        for (int i3 : PREAMBLE) {
            renderSymbol(sArr, i2, i3);
            i2 += SYMBOL_SAMPLES;
        }
        renderSymbol(sArr, i2, 6);
        int i4 = i2 + SYMBOL_SAMPLES;
        renderSymbol(sArr, i4, 9);
        int i5 = i4 + SYMBOL_SAMPLES;
        renderSymbol(sArr, i5, (i >> 4) & 15);
        int i6 = i5 + SYMBOL_SAMPLES;
        renderSymbol(sArr, i6, i & 15);
        int i7 = i6 + SYMBOL_SAMPLES;
        for (int i8 = 0; i8 < length; i8++) {
            renderSymbol(sArr, i7, (bArr2[i8] >> 4) & 15);
            int i9 = i7 + SYMBOL_SAMPLES;
            renderSymbol(sArr, i9, bArr2[i8] & 15);
            i7 = i9 + SYMBOL_SAMPLES;
        }
        return sArr;
    }

    public static int airTimeMs(byte[] bArr) {
        if (bArr == null) {
            return 0;
        }
        return (int) Math.round((((double) ((((((PREAMBLE.length + 2) + 2) + (((bArr.length + 1) + 2) * 2)) * SYMBOL_SAMPLES) + LEAD_SILENCE) + TAIL_SILENCE)) * 1000.0d) / 48000.0d);
    }

    private static void renderFastSymbol(short[] sArr, int i, int i2, int[][] iArr) {
        renderFastSymbol(sArr, i, i2, iArr, FAST_SYMBOL_SAMPLES, 48, FAST_AMP);
    }

    private static void renderFastSymbol(short[] sArr, int i, int i2, int[][] iArr, int i3, int i4, double d) {
        int[] iArr2 = new int[4];
        for (int i5 = 0; i5 < 4; i5++) {
            iArr2[i5] = iArr[i5][(i2 >> (6 - (i5 * 2))) & 3];
        }
        for (int i6 = 0; i6 < i3; i6++) {
            double dCos = 1.0d;
            if (i6 < i4) {
                dCos = (1.0d - Math.cos((((double) i6) * 3.141592653589793d) / ((double) i4))) * AMP;
            } else if (i6 >= i3 - i4) {
                dCos = (1.0d - Math.cos((((double) ((i3 - 1) - i6)) * 3.141592653589793d) / ((double) i4))) * AMP;
            }
            double dSin = 0.0d;
            for (int i7 = 0; i7 < 4; i7++) {
                dSin += Math.sin(((((double) iArr2[i7]) * 6.283185307179586d) * ((double) i6)) / 48000.0d);
            }
            sArr[i + i6] = (short) Math.round(dSin * d * dCos * 32767.0d);
        }
    }

    private static void renderChimeSymbol(short[] sArr, int i, int i2) {
        double dCos;
        int[] iArr = new int[4];
        for (int i3 = 0; i3 < 4; i3++) {
            iArr[i3] = CHIME_TONES[i3][(i2 >> (6 - (i3 * 2))) & 3];
        }
        int i4 = 0;
        while (i4 < 720) {
            double dCos2 = 1.0d;
            if (i4 < CHIME_ATTACK) {
                dCos = (1.0d - Math.cos((((double) i4) * 3.141592653589793d) / 144.0d)) * AMP;
            } else {
                dCos = 1.0d;
            }
            double dExp = (Math.exp(((double) (-Math.max(0, i4 - 144))) / 360.0d) * 0.28d) + 0.72d;
            if (i4 >= 528) {
                dCos2 = (1.0d - Math.cos((((double) (719 - i4)) * 3.141592653589793d) / 192.0d)) * AMP;
            }
            double d = dCos * dExp * dCos2;
            int i5 = i + i4;
            double dSin = 0.0d;
            for (int i6 = 0; i6 < 4; i6++) {
                double d2 = ((((double) iArr[i6]) * 6.283185307179586d) * ((double) i5)) / 48000.0d;
                dSin += Math.sin(d2) + (Math.sin(d2 * 2.0d) * CHIME_HARMONIC);
            }
            sArr[i5] = (short) Math.round(dSin * CHIME_AMP * d * 32767.0d);
            i4++;
            iArr = iArr;
        }
    }

    public static short[] encodeFast(byte[] bArr) {
        return encodeFastBand(bArr, 6);
    }

    public static short[] encodeFastLegacyMid93(byte[] bArr) {
        return encodeFastBand(bArr, 5);
    }

    public static short[] encodeFastLegacyHigh92(byte[] bArr) {
        return encodeFastBand(bArr, 4);
    }

    public static short[] encodeFastLegacyNear(byte[] bArr) {
        return encodeFastBand(bArr, 3);
    }

    public static short[] encodeFastLegacyChime(byte[] bArr) {
        return encodeFastBand(bArr, 2);
    }

    public static short[] encodeFastLegacyLow(byte[] bArr) {
        return encodeFastBand(bArr, 0);
    }

    public static short[] encodeFastHigh(byte[] bArr) {
        return encodeFastBand(bArr, 1);
    }

    private static void renderBandSymbol(short[] sArr, int i, int i2, int i3, int[][] iArr) {
        if (i3 != 2) {
            if (i3 == 6) {
                renderFastSymbol(sArr, i, i2, iArr, 240, 48, 0.23d);
                return;
            }
            if (i3 == 5) {
                renderFastSymbol(sArr, i, i2, iArr, 480, 96, 0.23d);
                return;
            }
            if (i3 == 4) {
                renderFastSymbol(sArr, i, i2, iArr, 480, 96, 0.23d);
                return;
            } else if (i3 == 3) {
                renderFastSymbol(sArr, i, i2, iArr, 480, 96, 0.23d);
                return;
            } else {
                renderFastSymbol(sArr, i, i2, iArr);
                return;
            }
        }
        renderChimeSymbol(sArr, i, i2);
    }

    private static short[] encodeFastBand(byte[] bArr, int i) {
        int[][] iArr;
        if (bArr == null || bArr.length == 0 || bArr.length > 200) {
            return null;
        }
        int length = bArr.length + 1 + 2;
        byte[] bArr2 = new byte[length];
        bArr2[0] = (byte) bArr.length;
        System.arraycopy(bArr, 0, bArr2, 1, bArr.length);
        int iCrc16 = crc16(bArr2, 0, bArr.length + 1);
        bArr2[length - 2] = (byte) (iCrc16 >> 8);
        bArr2[length - 1] = (byte) iCrc16;
        int iFastSymbolSamples = fastSymbolSamples(i);
        if (i == 6) {
            iArr = K12_TONES;
        } else if (i == 5) {
            iArr = MID93_TONES;
        } else if (i == 4) {
            iArr = HIGH92_TONES;
        } else if (i == 3) {
            iArr = NEAR_TONES;
        } else {
            iArr = i == 1 ? FAST_TONES_HIGH : FAST_TONES;
        }
        int length2 = (FAST_PREAMBLE.length + 1 + 1 + length) * iFastSymbolSamples;
        int i2 = FAST_LEAD_SILENCE;
        short[] sArr = new short[length2 + FAST_LEAD_SILENCE + FAST_TAIL_SILENCE];
        for (int i3 : FAST_PREAMBLE) {
            renderBandSymbol(sArr, i2, i3, i, iArr);
            i2 += iFastSymbolSamples;
        }
        renderBandSymbol(sArr, i2, 165, i, iArr);
        int i4 = i2 + iFastSymbolSamples;
        renderBandSymbol(sArr, i4, bArr[0] & 255, i, iArr);
        int i5 = i4 + iFastSymbolSamples;
        for (int i6 = 0; i6 < length; i6++) {
            renderBandSymbol(sArr, i5, bArr2[i6] & 255, i, iArr);
            i5 += iFastSymbolSamples;
        }
        return sArr;
    }

    public static int airTimeFastMs(byte[] bArr) {
        if (bArr == null) {
            return 0;
        }
        return (int) Math.round((((double) ((((((FAST_PREAMBLE.length + 1) + 1) + ((bArr.length + 1) + 2)) * 240) + FAST_LEAD_SILENCE) + FAST_TAIL_SILENCE)) * 1000.0d) / 48000.0d);
    }

    public static short[] encodeCardFile(byte[] bArr) {
        if (bArr == null || bArr.length == 0 || bArr.length > 8192) {
            return null;
        }
        CRC32 crc32 = new CRC32();
        crc32.update(bArr);
        int value = (int) crc32.getValue();
        int length = (FILE_HEADER_SYMBOLS + bArr.length + (((bArr.length + 64) - 1) / 64)) * 240;
        int i = FAST_LEAD_SILENCE;
        short[] sArr = new short[length + FAST_LEAD_SILENCE + FAST_TAIL_SILENCE];
        for (int i2 : FILE_PREAMBLE) {
            renderBandSymbol(sArr, i, i2, 6, K12_TONES);
            i += 240;
        }
        renderBandSymbol(sArr, i, 90, 6, K12_TONES);
        int i3 = i + 240;
        renderBandSymbol(sArr, i3, 8, 6, K12_TONES);
        int i4 = i3 + 240;
        int[] iArr = {(bArr.length >> 8) & 255, bArr.length & 255, (value >> 24) & 255, (value >> 16) & 255, (value >> 8) & 255, value & 255};
        for (int i5 = 0; i5 < 6; i5++) {
            renderBandSymbol(sArr, i4, iArr[i5], 6, K12_TONES);
            i4 += 240;
        }
        for (int i6 = 0; i6 < bArr.length; i6++) {
            if (i6 % 64 == 0) {
                renderBandSymbol(sArr, i4, 165, 6, K12_TONES);
                i4 += 240;
            }
            renderBandSymbol(sArr, i4, bArr[i6] & 255, 6, K12_TONES);
            i4 += 240;
        }
        return sArr;
    }

    public static int airTimeCardFileMs(byte[] bArr) {
        if (bArr == null) {
            return 0;
        }
        return (int) Math.round((((double) (((((FILE_HEADER_SYMBOLS + bArr.length) + (((bArr.length + 64) - 1) / 64)) * 240) + FAST_LEAD_SILENCE) + FAST_TAIL_SILENCE)) * 1000.0d) / 48000.0d);
    }

    static double goertzel(short[] sArr, int i, int i2, int i3) {
        double dCos = Math.cos((((double) i3) * 6.283185307179586d) / 48000.0d) * 2.0d;
        int i4 = 0;
        double d = 0.0d;
        double d2 = 0.0d;
        while (i4 < i2) {
            double dCos2 = ((((double) sArr[i + i4]) * ((1.0d - Math.cos((((double) i4) * 6.283185307179586d) / ((double) (i2 - 1)))) * AMP)) + (dCos * d)) - d2;
            i4++;
            d2 = d;
            d = dCos2;
        }
        return Math.sqrt(Math.max(0.0d, ((d * d) + (d2 * d2)) - ((dCos * d) * d2)));
    }

    static int classify(short[] sArr, int i) {
        double d = 0.0d;
        for (int i2 = 0; i2 < 384; i2++) {
            double d2 = sArr[i + i2];
            d += d2 * d2;
        }
        if (Math.sqrt(d / 384.0d) < ENERGY_FLOOR) {
            return -1;
        }
        double[] dArr = new double[4];
        double[] dArr2 = new double[4];
        for (int i3 = 0; i3 < 4; i3++) {
            dArr[i3] = goertzel(sArr, i, WINDOW_SAMPLES, LOW_TONES[i3]);
        }
        for (int i4 = 0; i4 < 4; i4++) {
            dArr2[i4] = goertzel(sArr, i, WINDOW_SAMPLES, HIGH_TONES[i4]);
        }
        int iArgmax = argmax(dArr);
        int iArgmax2 = argmax(dArr2);
        if (dominant(dArr, iArgmax) && dominant(dArr2, iArgmax2)) {
            return (iArgmax << 2) | iArgmax2;
        }
        return -1;
    }

    private static int argmax(double[] dArr) {
        int i = 0;
        for (int i2 = 1; i2 < dArr.length; i2++) {
            if (dArr[i2] > dArr[i]) {
                i = i2;
            }
        }
        return i;
    }

    private static boolean dominant(double[] dArr, int i) {
        double d = 0.0d;
        for (int i2 = 0; i2 < dArr.length; i2++) {
            if (i2 != i && dArr[i2] > d) {
                d = dArr[i2];
            }
        }
        return dArr[i] > d * DOMINANCE;
    }

    private static boolean dominantFast(double[] dArr, int i) {
        double d = 0.0d;
        for (int i2 = 0; i2 < dArr.length; i2++) {
            if (i2 != i && dArr[i2] > d) {
                d = dArr[i2];
            }
        }
        return dArr[i] > d * FAST_DOMINANCE;
    }

    private static final class FastClass {
        final double conf;
        final long start;
        final int value;

        FastClass(int i, double d, long j) {
            this.value = i;
            this.conf = d;
            this.start = j;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static double fastGoertzel(short[] sArr, int i, int i2, double[] dArr, double[] dArr2) {
        double d = dArr[i2];
        int i3 = 0;
        double d2 = 0.0d;
        double d3 = 0.0d;
        while (i3 < dArr2.length) {
            double d4 = ((((double) sArr[i + i3]) * dArr2[i3]) + (d * d2)) - d3;
            i3++;
            d3 = d2;
            d2 = d4;
        }
        return Math.sqrt(Math.max(0.0d, ((d2 * d2) + (d3 * d3)) - ((d * d2) * d3)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static FastClass classifyFast(short[] sArr, int i, long j, int i2) {
        double[] dArrFastCoeffs = fastCoeffs(i2);
        double[] dArrFastHann = fastHann(i2);
        int iFastWindowSamples = fastWindowSamples(i2);
        int iFastSymbolSamples = i + ((fastSymbolSamples(i2) - iFastWindowSamples) / 2);
        if (iFastSymbolSamples < 0 || iFastSymbolSamples + iFastWindowSamples > sArr.length) {
            return null;
        }
        double d = 0.0d;
        for (int i3 = 0; i3 < iFastWindowSamples; i3++) {
            double d2 = sArr[iFastSymbolSamples + i3];
            d += d2 * d2;
        }
        if (Math.sqrt(d / ((double) iFastWindowSamples)) < ENERGY_FLOOR) {
            return null;
        }
        double dLog = 0.0d;
        int i4 = 0;
        for (int i5 = 0; i5 < 4; i5++) {
            double[] dArr = new double[4];
            for (int i6 = 0; i6 < 4; i6++) {
                dArr[i6] = fastGoertzel(sArr, iFastSymbolSamples, (i5 * 4) + i6, dArrFastCoeffs, dArrFastHann);
            }
            int iArgmax = argmax(dArr);
            if (!dominantFast(dArr, iArgmax)) {
                return null;
            }
            double d3 = 0.0d;
            for (int i7 = 0; i7 < 4; i7++) {
                if (i7 != iArgmax && dArr[i7] > d3) {
                    d3 = dArr[i7];
                }
            }
            dLog += Math.log((dArr[iArgmax] + 1.0d) / (d3 + 1.0d));
            i4 |= iArgmax << (6 - (i5 * 2));
        }
        return new FastClass(i4, dLog, j);
    }

    public static final class Decoder {
        private static final int DATA = 2;
        private static final int SEARCH = 0;
        private static final int SYNC = 1;
        private final Listener listener;
        private short[] buf = new short[65536];
        private long baseAbs = 0;
        private int len = 0;
        private long fed = 0;
        private int state = 0;
        private long nextFine = 0;
        private final List<Integer> fine = new ArrayList();
        private long fineBase = 0;
        private final List<int[]> runs = new ArrayList();
        private double finePerSymbol = 8.0d;
        private long dataStartAbs = -1;
        private long dataDeadlineAbs = -1;
        private int runCursor = 0;
        private boolean typeAnnounced = false;
        private long fastSearchFrom = 0;
        private long fastAnnouncedStart = -1;
        private long fileSearchFrom = 0;
        private long fileAnnouncedStart = -1;
        private long fileActiveStart = -1;
        private double fileNextExpected = 0.0d;
        private double filePeriod = 240.0d;
        private long filePrevSyncStart = -1;
        private long fileSegmentStart = -1;
        private int fileBlockPos = 0;
        private int fileLastBlockLen = 0;
        private boolean fileExpectSync = true;
        private int fileTotalLen = 0;
        private int fileWantCrc = 0;
        private byte[] fileData = null;
        private int fileIndex = 0;
        private double level = 0.0d;

        public interface Listener {
            void onCrcError();

            void onFrame(int i, byte[] bArr);

            void onTypeHeard(int i);
        }

        public Decoder(Listener listener) {
            this.listener = listener;
        }

        public double level() {
            return this.level;
        }

        public void reset() {
            this.len = 0;
            this.baseAbs = this.fed;
            this.state = 0;
            this.nextFine = this.fed;
            this.fine.clear();
            this.fineBase = this.fed;
            this.runs.clear();
            this.finePerSymbol = 8.0d;
            this.dataStartAbs = -1L;
            this.runCursor = 0;
            this.typeAnnounced = false;
            this.fastSearchFrom = this.fed;
            this.fastAnnouncedStart = -1L;
            this.fileSearchFrom = this.fed;
            this.fileAnnouncedStart = -1L;
            this.fileActiveStart = -1L;
            this.fileData = null;
            this.fileIndex = 0;
        }

        public void feed(short[] sArr, int i, int i2) {
            if (sArr == null || i2 <= 0) {
                return;
            }
            ensureCapacity(i2);
            System.arraycopy(sArr, i, this.buf, this.len, i2);
            this.len += i2;
            this.fed += (long) i2;
            double d = 0.0d;
            for (int i3 = 0; i3 < i2; i3++) {
                double d2 = sArr[i + i3];
                d += d2 * d2;
            }
            this.level = (this.level * 0.7d) + (Math.min(1.0d, (Math.sqrt(d / ((double) i2)) / 32768.0d) * 3.0d) * 0.3d);
            process();
            compact();
        }

        private void ensureCapacity(int i) {
            if (this.len + i <= this.buf.length) {
                return;
            }
            int i2 = this.len + i;
            int length = this.buf.length;
            while (length < i2) {
                length *= 2;
            }
            short[] sArr = new short[length];
            System.arraycopy(this.buf, 0, sArr, 0, this.len);
            this.buf = sArr;
        }

        private void compact() {
            int i;
            long jMin = Math.min(Math.min(Math.min(Math.min(this.nextFine, this.dataStartAbs < 0 ? Long.MAX_VALUE : this.dataStartAbs), this.fineBase), this.fastSearchFrom), this.fileSearchFrom) - 2048;
            if (jMin <= this.baseAbs + 8192 || (i = (int) (jMin - this.baseAbs)) <= 0 || i >= this.len) {
                return;
            }
            System.arraycopy(this.buf, i, this.buf, 0, this.len - i);
            this.len -= i;
            this.baseAbs += (long) i;
        }

        private int idx(long j) {
            return (int) (j - this.baseAbs);
        }

        private void process() {
            processFile();
            processFast();
            while (this.nextFine + 384 <= this.fed) {
                this.fine.add(Integer.valueOf(AudioModem.classify(this.buf, idx(this.nextFine))));
                if (this.fine.size() == 1) {
                    this.fineBase = this.nextFine;
                }
                this.nextFine += 192;
                rebuildRuns();
                if (this.state == 0) {
                    tryAcquire();
                } else if (this.state == 1) {
                    trySync();
                } else {
                    tryData();
                }
            }
            if (this.state == 2 && this.dataDeadlineAbs > 0 && this.fed > this.dataDeadlineAbs) {
                toSearch(this.nextFine);
            }
        }

        private FastClass fastAt(long j, int i) {
            int iIdx = idx(j);
            if (iIdx < 0 || AudioModem.fastSymbolSamples(i) + iIdx > this.len) {
                return null;
            }
            return AudioModem.classifyFast(this.buf, iIdx, j, i);
        }

        private FastClass fastNear(long j, int i) {
            int iFastSymbolSamples = AudioModem.fastSymbolSamples(i);
            int i2 = iFastSymbolSamples / 4;
            int iMax = Math.max(12, iFastSymbolSamples / 24);
            FastClass fastClass = null;
            for (long j2 = -i2; j2 <= i2; j2 += (long) iMax) {
                FastClass fastClassFastAt = fastAt(j + j2, i);
                if (fastClassFastAt != null && (fastClass == null || fastClassFastAt.conf > fastClass.conf)) {
                    fastClass = fastClassFastAt;
                }
            }
            return fastClass;
        }

        private int fastHeaderBand(long j) {
            FastClass fastClassFastAt;
            int[] iArr = {6, 5, 4, 3, 2, 0, 1};
            for (int i = 0; i < 7; i++) {
                int i2 = iArr[i];
                boolean z = true;
                long jFastSymbolSamples = AudioModem.fastSymbolSamples(i2);
                if ((((long) (AudioModem.FAST_PREAMBLE.length + 1)) * jFastSymbolSamples) + j <= this.fed) {
                    for (int i3 = 0; i3 < AudioModem.FAST_PREAMBLE.length; i3++) {
                        FastClass fastClassFastAt2 = fastAt((((long) i3) * jFastSymbolSamples) + j, i2);
                        if (fastClassFastAt2 == null || fastClassFastAt2.value != AudioModem.FAST_PREAMBLE[i3]) {
                            z = false;
                            break;
                        }
                    }
                    if (z && (fastClassFastAt = fastAt((((long) AudioModem.FAST_PREAMBLE.length) * jFastSymbolSamples) + j, i2)) != null && fastClassFastAt.value == 165) {
                        return i2;
                    }
                }
            }
            return -1;
        }

        private double fastHeaderScore(long j, int i) {
            int iFastSymbolSamples = AudioModem.fastSymbolSamples(i);
            double d = 0.0d;
            for (int i2 = 0; i2 < AudioModem.FAST_PREAMBLE.length; i2++) {
                FastClass fastClassFastAt = fastAt((((long) i2) * ((long) iFastSymbolSamples)) + j, i);
                if (fastClassFastAt == null || fastClassFastAt.value != AudioModem.FAST_PREAMBLE[i2]) {
                    return -1.0d;
                }
                d += fastClassFastAt.conf;
            }
            long j2 = iFastSymbolSamples;
            FastClass fastClassFastAt2 = fastAt((((long) AudioModem.FAST_PREAMBLE.length) * j2) + j, i);
            if (fastClassFastAt2 == null || fastClassFastAt2.value != 165) {
                return -1.0d;
            }
            double d2 = d + fastClassFastAt2.conf;
            FastClass fastClassFastAt3 = fastAt((((long) (AudioModem.FAST_PREAMBLE.length + 1)) * j2) + j, i);
            FastClass fastClassFastAt4 = fastAt(j + (((long) (AudioModem.FAST_PREAMBLE.length + 2)) * j2), i);
            if (fastClassFastAt3 == null || fastClassFastAt4 == null || fastClassFastAt4.value < 1 || fastClassFastAt4.value > 200) {
                return -1.0d;
            }
            return d2 + fastClassFastAt3.conf + fastClassFastAt4.conf;
        }

        private int refineRange(int i) {
            if (i == 6) {
                return 192;
            }
            if (i == 5 || i == 4 || i == 3) {
                return AudioModem.WINDOW_SAMPLES;
            }
            if (i == 2) {
                return 360;
            }
            return AudioModem.CHIME_ATTACK;
        }

        private long refineFastStart(long j, int i) {
            double dFastHeaderScore = fastHeaderScore(j, i);
            int iRefineRange = refineRange(i);
            long j2 = j;
            for (long j3 = -iRefineRange; j3 <= iRefineRange; j3 += 24) {
                long j4 = j + j3;
                if (j4 >= this.baseAbs) {
                    double dFastHeaderScore2 = fastHeaderScore(j4, i);
                    if (dFastHeaderScore2 > dFastHeaderScore) {
                        j2 = j4;
                        dFastHeaderScore = dFastHeaderScore2;
                    }
                }
            }
            return j2;
        }

        private double fileSyncScoreAt(long j) {
            int iIdx = idx(j);
            if (iIdx < 0 || iIdx + 240 > this.len) {
                return -1.0d;
            }
            int[] iArr = {2, 6, 9, 13};
            double d = 0.0d;
            for (int i = 0; i < 4; i++) {
                for (int i2 = 0; i2 < 4; i2++) {
                    int i3 = (i * 4) + i2;
                    double dFastGoertzel = AudioModem.fastGoertzel(this.buf, iIdx, i3, AudioModem.K12_COEFF, AudioModem.K12_HANN);
                    if (i3 != iArr[i]) {
                        dFastGoertzel *= -0.5d;
                    }
                    d += dFastGoertzel;
                }
            }
            return d;
        }

        private FastClass fileSymbolAt(long j) {
            FastClass fastClassFastAt = fastAt(j, 6);
            return fastClassFastAt != null ? fastClassFastAt : fastNear(j, 6);
        }

        private double fileHeaderScore(long j) {
            double d = 0.0d;
            for (int i : AudioModem.FILE_PREAMBLE) {
                FastClass fastClassFileSymbolAt = fileSymbolAt(j);
                if (fastClassFileSymbolAt == null || fastClassFileSymbolAt.value != i) {
                    return -1.0d;
                }
                d += fastClassFileSymbolAt.conf;
                j = fastClassFileSymbolAt.start + 240;
            }
            FastClass fastClassFileSymbolAt2 = fileSymbolAt(j);
            if (fastClassFileSymbolAt2 == null || fastClassFileSymbolAt2.value != 90) {
                return -1.0d;
            }
            double d2 = d + fastClassFileSymbolAt2.conf;
            FastClass fastClassFileSymbolAt3 = fileSymbolAt(fastClassFileSymbolAt2.start + 240);
            if (fastClassFileSymbolAt3 == null || fastClassFileSymbolAt3.value != 8) {
                return -1.0d;
            }
            double d3 = d2 + fastClassFileSymbolAt3.conf;
            long j2 = fastClassFileSymbolAt3.start + 240;
            int i2 = -1;
            for (int i3 = 0; i3 < 6; i3++) {
                FastClass fastClassFileSymbolAt4 = fileSymbolAt(j2);
                if (fastClassFileSymbolAt4 == null) {
                    return -1.0d;
                }
                d3 += fastClassFileSymbolAt4.conf;
                if (i3 == 0) {
                    i2 = fastClassFileSymbolAt4.value << 8;
                }
                if (i3 == 1) {
                    i2 = fastClassFileSymbolAt4.value | i2;
                }
                j2 = fastClassFileSymbolAt4.start + 240;
            }
            if (i2 < 1 || i2 > 8192) {
                return -1.0d;
            }
            return d3;
        }

        private long refineFileStart(long j) {
            double dFileHeaderScore = fileHeaderScore(j);
            long j2 = j;
            for (long j3 = -192; j3 <= 192; j3 += 24) {
                long j4 = j + j3;
                if (j4 >= this.baseAbs) {
                    double dFileHeaderScore2 = fileHeaderScore(j4);
                    if (dFileHeaderScore2 > dFileHeaderScore) {
                        j2 = j4;
                        dFileHeaderScore = dFileHeaderScore2;
                    }
                }
            }
            return j2;
        }

        private void processFile() {
            boolean z;
            boolean z2;
            int i;
            if (this.fileSearchFrom < this.baseAbs) {
                this.fileSearchFrom = this.baseAbs;
            }
            while (true) {
                long j = 240;
                if (this.fileActiveStart < 0) {
                    long j2 = this.fileSearchFrom;
                    if ((((long) AudioModem.FILE_HEADER_SYMBOLS) * 240) + j2 > this.fed) {
                        return;
                    }
                    if (fileHeaderScore(j2) < 0.0d) {
                        this.fileSearchFrom = j2 + 48;
                    } else {
                        long jRefineFileStart = refineFileStart(j2);
                        int[] iArr = new int[6];
                        long j3 = jRefineFileStart;
                        int i2 = 0;
                        long j4 = -1;
                        while (true) {
                            if (i2 >= AudioModem.FILE_PREAMBLE.length + 2) {
                                z2 = true;
                                break;
                            }
                            FastClass fastClassFileSymbolAt = fileSymbolAt(j3);
                            if (i2 < AudioModem.FILE_PREAMBLE.length) {
                                i = AudioModem.FILE_PREAMBLE[i2];
                            } else {
                                i = i2 == AudioModem.FILE_PREAMBLE.length ? 90 : 8;
                            }
                            if (fastClassFileSymbolAt == null || fastClassFileSymbolAt.value != i) {
                                z2 = false;
                                break;
                            }
                            if (j4 < 0) {
                                j4 = fastClassFileSymbolAt.start;
                            }
                            long j5 = fastClassFileSymbolAt.start;
                            j3 = fastClassFileSymbolAt.start + 240;
                            i2++;
                        }
                        if (z2) {
                            for (int i3 = 0; i3 < 6; i3++) {
                                FastClass fastClassFileSymbolAt2 = fileSymbolAt(j3);
                                if (fastClassFileSymbolAt2 == null) {
                                    z2 = false;
                                    break;
                                }
                                iArr[i3] = fastClassFileSymbolAt2.value;
                                long j6 = fastClassFileSymbolAt2.start;
                                j3 = fastClassFileSymbolAt2.start + 240;
                            }
                        }
                        if (!z2) {
                            this.fileSearchFrom = jRefineFileStart + 48;
                        } else {
                            int i4 = (iArr[0] << 8) | iArr[1];
                            if (i4 < 1 || i4 > 8192) {
                                this.fileSearchFrom = jRefineFileStart + 240;
                            } else {
                                this.fileActiveStart = jRefineFileStart;
                                this.fileSearchFrom = jRefineFileStart;
                                this.fileTotalLen = i4;
                                this.fileWantCrc = iArr[5] | (iArr[2] << 24) | (iArr[3] << 16) | (iArr[4] << 8);
                                this.fileData = new byte[i4];
                                this.fileIndex = 0;
                                this.filePeriod = 240.0d;
                                this.filePrevSyncStart = -1L;
                                this.fileSegmentStart = -1L;
                                this.fileBlockPos = 0;
                                this.fileLastBlockLen = 0;
                                this.fileExpectSync = true;
                                this.fileNextExpected = (((long) AudioModem.FILE_HEADER_SYMBOLS) * 240) + jRefineFileStart;
                                if (this.fileAnnouncedStart != jRefineFileStart) {
                                    this.fileAnnouncedStart = jRefineFileStart;
                                    this.listener.onTypeHeard(8);
                                }
                            }
                        }
                    }
                }
                while (true) {
                    if (this.fileIndex >= this.fileTotalLen) {
                        z = false;
                        break;
                    }
                    long jRound = Math.round(this.fileNextExpected);
                    if (this.fileExpectSync) {
                        if (jRound + j + 120 > this.fed) {
                            return;
                        }
                        double d = -1.0d;
                        long j7 = -120;
                        FastClass fastClass = null;
                        for (long j8 = 120; j7 <= j8; j8 = 120) {
                            long j9 = jRound + j7;
                            FastClass fastClassFastAt = fastAt(j9, 6);
                            if (fastClassFastAt != null && fastClassFastAt.value == 165) {
                                double dFileSyncScoreAt = fileSyncScoreAt(j9);
                                if (fastClass == null || dFileSyncScoreAt > d) {
                                    fastClass = fastClassFastAt;
                                    d = dFileSyncScoreAt;
                                }
                            }
                            j7 += 2;
                        }
                        if (fastClass != null) {
                            if (this.filePrevSyncStart >= 0) {
                                double d2 = (fastClass.start - this.filePrevSyncStart) / ((double) (this.fileLastBlockLen + 1));
                                if (d2 >= 220.8d && d2 <= 259.20000000000005d) {
                                    this.filePeriod = d2;
                                }
                            }
                            this.filePrevSyncStart = fastClass.start;
                            this.fileSegmentStart = fastClass.start;
                            this.fileBlockPos = 0;
                            this.fileExpectSync = false;
                            this.fileNextExpected = fastClass.start + this.filePeriod;
                            j = 240;
                        } else {
                            z = true;
                            break;
                        }
                    } else {
                        long j10 = jRound + 240;
                        if (j10 > this.fed) {
                            return;
                        }
                        FastClass fastClassFastAt2 = fastAt(jRound, 6);
                        if (fastClassFastAt2 == null) {
                            fastClassFastAt2 = fastNear(jRound, 6);
                        }
                        if (fastClassFastAt2 == null) {
                            if (j10 + 192 > this.fed) {
                                return;
                            }
                            z = true;
                            break;
                        }
                        byte[] bArr = this.fileData;
                        int i5 = this.fileIndex;
                        this.fileIndex = i5 + 1;
                        bArr[i5] = (byte) fastClassFastAt2.value;
                        this.fileBlockPos++;
                        this.fileNextExpected = this.fileSegmentStart + (this.filePeriod * ((double) (this.fileBlockPos + 1)));
                        if (this.fileBlockPos == 64 && this.fileIndex < this.fileTotalLen) {
                            this.fileLastBlockLen = this.fileBlockPos;
                            this.fileExpectSync = true;
                        }
                        j = 240;
                    }
                }
                long jRound2 = Math.round(this.fileNextExpected);
                byte[] bArr2 = this.fileData;
                int i6 = this.fileWantCrc;
                this.fileActiveStart = -1L;
                this.fileData = null;
                this.fileIndex = 0;
                this.fileAnnouncedStart = -1L;
                this.fileSearchFrom = jRound2;
                CRC32 crc32 = new CRC32();
                crc32.update(bArr2);
                if (!z && ((int) crc32.getValue()) == i6) {
                    byte[] bArr3 = new byte[bArr2.length + 1];
                    bArr3[0] = 8;
                    System.arraycopy(bArr2, 0, bArr3, 1, bArr2.length);
                    this.listener.onFrame(8, bArr3);
                } else {
                    this.listener.onCrcError();
                }
            }
        }

        private void processFast() {
            boolean z;
            if (this.fastSearchFrom < this.baseAbs) {
                this.fastSearchFrom = this.baseAbs;
            }
            int length = AudioModem.FAST_PREAMBLE.length + 2;
            while (true) {
                long j = this.fastSearchFrom;
                long j2 = length + 1;
                if ((576 * j2) + j > this.fed) {
                    return;
                }
                int iFastHeaderBand = fastHeaderBand(j);
                if (iFastHeaderBand >= 0) {
                    long jFastSymbolSamples = AudioModem.fastSymbolSamples(iFastHeaderBand);
                    long j3 = j2 * jFastSymbolSamples;
                    if (j + j3 > this.fed) {
                        return;
                    }
                    long jRefineFastStart = refineFastStart(j, iFastHeaderBand);
                    this.fastSearchFrom = jRefineFastStart;
                    long j4 = j3 + jRefineFastStart;
                    if (j4 <= this.fed) {
                        FastClass fastClassFastAt = fastAt((((long) (AudioModem.FAST_PREAMBLE.length + 1)) * jFastSymbolSamples) + jRefineFastStart, iFastHeaderBand);
                        FastClass fastClassFastAt2 = fastAt((((long) (AudioModem.FAST_PREAMBLE.length + 2)) * jFastSymbolSamples) + jRefineFastStart, iFastHeaderBand);
                        if (fastClassFastAt == null || fastClassFastAt2 == null) {
                            this.fastSearchFrom = jRefineFastStart + 48;
                        } else {
                            int i = fastClassFastAt2.value;
                            if (i < 1 || i > 200) {
                                this.fastSearchFrom = jRefineFastStart + jFastSymbolSamples;
                            } else {
                                if (this.fed < j4 + ((long) refineRange(iFastHeaderBand))) {
                                    return;
                                }
                                if (this.fastAnnouncedStart != jRefineFastStart) {
                                    this.fastAnnouncedStart = jRefineFastStart;
                                    this.listener.onTypeHeard(fastClassFastAt.value);
                                }
                                int i2 = i + 1;
                                int i3 = i2 + 2;
                                long length2 = (((long) (AudioModem.FAST_PREAMBLE.length + 2 + i3)) * jFastSymbolSamples) + jRefineFastStart;
                                if (length2 > this.fed) {
                                    return;
                                }
                                byte[] bArr = new byte[i3];
                                long length3 = jRefineFastStart + (((long) (AudioModem.FAST_PREAMBLE.length + 2)) * jFastSymbolSamples);
                                int i4 = 0;
                                while (true) {
                                    if (i4 >= i3) {
                                        z = true;
                                        break;
                                    }
                                    FastClass fastClassFastAt3 = fastAt(length3, iFastHeaderBand);
                                    if (fastClassFastAt3 == null) {
                                        fastClassFastAt3 = fastNear(length3, iFastHeaderBand);
                                    }
                                    FastClass fastClass = fastClassFastAt3;
                                    if (fastClass == null) {
                                        z = false;
                                        break;
                                    } else {
                                        bArr[i4] = (byte) fastClass.value;
                                        length3 += jFastSymbolSamples;
                                        i4++;
                                    }
                                }
                                this.fastSearchFrom = length2;
                                this.fastAnnouncedStart = -1L;
                                int i5 = ((bArr[i3 - 2] & 255) << 8) | (bArr[i3 - 1] & 255);
                                int iCrc16 = AudioModem.crc16(bArr, 0, i2);
                                if (z && i5 == iCrc16 && (bArr[1] & 255) == fastClassFastAt.value) {
                                    byte[] bArr2 = new byte[i];
                                    System.arraycopy(bArr, 1, bArr2, 0, i);
                                    this.listener.onFrame(fastClassFastAt.value, bArr2);
                                } else {
                                    this.listener.onCrcError();
                                }
                            }
                        }
                    } else {
                        return;
                    }
                } else if ((j2 * 480) + j <= this.fed) {
                    this.fastSearchFrom = j + 48;
                } else {
                    return;
                }
            }
        }

        private void rebuildRuns() {
            this.runs.clear();
            int i = -2;
            int i2 = 0;
            int i3 = -1;
            int i4 = 0;
            for (int i5 = 0; i5 < this.fine.size(); i5++) {
                int iIntValue = this.fine.get(i5).intValue();
                if (iIntValue >= 0) {
                    if (iIntValue == i) {
                        i2++;
                        i3 = i5;
                    } else {
                        if (i >= 0) {
                            closeRun(i, i5 - i4, i2);
                        }
                        i4 = i5;
                        i3 = i4;
                        i = iIntValue;
                        i2 = 1;
                    }
                }
            }
            if (i >= 0) {
                closeRun(i, (i3 - i4) + 1 + Math.min((this.fine.size() - 1) - i3, 2), i2);
            }
        }

        private void closeRun(int i, int i2, int i3) {
            if (i3 < 3) {
                return;
            }
            if (!this.runs.isEmpty() && this.runs.get(this.runs.size() - 1)[0] == i) {
                int[] iArr = this.runs.get(this.runs.size() - 1);
                iArr[1] = iArr[1] + i2;
                iArr[2] = iArr[2] + i3;
                return;
            }
            this.runs.add(new int[]{i, i2, i3});
        }

        private void tryAcquire() {
            boolean z;
            for (int i = 0; i + 5 < this.runs.size(); i++) {
                int i2 = 0;
                int i3 = 0;
                while (true) {
                    if (i2 >= 6) {
                        z = true;
                        break;
                    }
                    int[] iArr = this.runs.get(i + i2);
                    if (iArr[0] != (i2 % 2 == 0 ? 0 : 15) || iArr[1] < 4 || iArr[1] > 12) {
                        z = false;
                        break;
                    } else {
                        i3 += iArr[1];
                        i2++;
                    }
                }
                if (z) {
                    this.finePerSymbol = Math.max(6.0d, Math.min(10.0d, ((double) i3) / 6.0d));
                    this.runCursor = i + 6;
                    this.state = 1;
                    this.dataDeadlineAbs = this.fed + 9216;
                    return;
                }
            }
            if (this.fine.size() > 400) {
                int size = this.fine.size() - 200;
                for (int i4 = 0; i4 < size; i4++) {
                    this.fine.remove(0);
                }
                this.fineBase += ((long) size) * 192;
            }
        }

        private void trySync() {
            int i = this.runCursor;
            while (true) {
                int i2 = i + 1;
                if (i2 >= this.runs.size() || i >= this.runCursor + 4) {
                    break;
                }
                int[] iArr = this.runs.get(i);
                int[] iArr2 = this.runs.get(i2);
                if (iArr[0] != 6 || iArr2[0] != 9 || iArr[1] < 3 || iArr[1] > 12 || iArr2[1] < 3 || iArr2[1] > 12) {
                    i = i2;
                } else {
                    if (i >= 8) {
                        int[] iArr3 = new int[8];
                        for (int i3 = 0; i3 < 8; i3++) {
                            iArr3[i3] = this.runs.get((i - 8) + i3)[1];
                        }
                        Arrays.sort(iArr3);
                        this.finePerSymbol = Math.max(6.0d, Math.min(10.0d, ((double) (iArr3[3] + iArr3[4])) / 2.0d));
                    }
                    for (int i4 = 0; i4 <= i2; i4++) {
                        int i5 = this.runs.get(i4)[1];
                    }
                    this.dataStartAbs = fineStartOfRun(i2) + (((long) iArr2[1]) * 192);
                    this.runCursor = i + 2;
                    this.state = 2;
                    this.typeAnnounced = false;
                    this.dataDeadlineAbs = this.dataStartAbs + ((long) (this.finePerSymbol * 412.0d * 192.0d));
                    return;
                }
            }
            if (this.fed > this.dataDeadlineAbs) {
                toSearch(this.nextFine);
            }
        }

        private long fineStartOfRun(int i) {
            long j = this.fineBase;
            Iterator<Integer> it = this.fine.iterator();
            int i2 = -1;
            int i3 = -2;
            while (it.hasNext()) {
                int iIntValue = it.next().intValue();
                if (iIntValue < 0) {
                    j += 192;
                } else {
                    if (iIntValue != i3) {
                        i2++;
                        if (i2 == i) {
                            return j;
                        }
                        i3 = iIntValue;
                    }
                    j += 192;
                }
            }
            return j;
        }

        private void tryData() {
            ArrayList arrayList = new ArrayList();
            for (int i = this.runCursor; i < this.runs.size(); i++) {
                int[] iArr = this.runs.get(i);
                int iMax = Math.max(1, (int) Math.round(((double) iArr[1]) / this.finePerSymbol));
                for (int i2 = 0; i2 < iMax; i2++) {
                    arrayList.add(Integer.valueOf(iArr[0]));
                }
            }
            if (arrayList.size() < 4) {
                return;
            }
            int iIntValue = (((Integer) arrayList.get(0)).intValue() << 4) | ((Integer) arrayList.get(1)).intValue();
            int iIntValue2 = (((Integer) arrayList.get(2)).intValue() << 4) | ((Integer) arrayList.get(3)).intValue();
            if (iIntValue2 < 1 || iIntValue2 > 200) {
                toSearch(this.dataStartAbs + 1536);
                return;
            }
            if (!this.typeAnnounced) {
                this.typeAnnounced = true;
                this.listener.onTypeHeard(iIntValue);
            }
            int i3 = iIntValue2 + 1;
            int i4 = i3 + 2;
            int i5 = (i4 * 2) + 2;
            if (arrayList.size() < i5) {
                return;
            }
            int[] iArr2 = this.runs.get(this.runs.size() - 1);
            if (arrayList.size() == i5 && iArr2[1] < this.finePerSymbol - 1.0d) {
                return;
            }
            byte[] bArr = new byte[i4];
            for (int i6 = 0; i6 < i4; i6++) {
                int i7 = (i6 * 2) + 2;
                bArr[i6] = (byte) (((Integer) arrayList.get(i7 + 1)).intValue() | (((Integer) arrayList.get(i7)).intValue() << 4));
            }
            int i8 = ((bArr[i4 - 2] & 255) << 8) | (bArr[i4 - 1] & 255);
            int iCrc16 = AudioModem.crc16(bArr, 0, i3);
            long j = this.dataStartAbs + ((long) (((double) i5) * this.finePerSymbol * 192.0d));
            if (i8 == iCrc16 && (bArr[1] & 255) == iIntValue) {
                byte[] bArr2 = new byte[iIntValue2];
                System.arraycopy(bArr, 1, bArr2, 0, iIntValue2);
                toSearch(j);
                this.listener.onFrame(iIntValue, bArr2);
                return;
            }
            toSearch(j);
            this.listener.onCrcError();
        }

        private void toSearch(long j) {
            this.state = 0;
            this.dataStartAbs = -1L;
            this.runCursor = 0;
            this.typeAnnounced = false;
            long j2 = j - 1536;
            while (!this.fine.isEmpty() && this.fineBase < j2) {
                this.fine.remove(0);
                this.fineBase += 192;
            }
            if (this.nextFine < j) {
                this.nextFine = j;
            }
            rebuildRuns();
        }
    }
}
