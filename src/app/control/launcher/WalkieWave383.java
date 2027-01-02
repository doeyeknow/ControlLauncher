package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * 3.383 waveform, 3.384 (Tim): rainbow spectrum
 * inside the channel icon and the talk popup.
 * Low frequencies red on the left, highest
 * purple on the right, bar height = band level.
 * Fed from decoded PCM as it is queued for
 * playback (tuned ring + subscribed background),
 * drawn behind the channel number.
 *
 * Analysis: one 1024-point FFT (64ms at 16kHz)
 * per fed chunk on the caller's thread, Hann
 * window, 36 log-spaced bands 80Hz..7kHz, dB
 * scaled. No allocation after class load: FFT
 * buffers and band tables are static and reused.
 * Feed never blocks playback: it runs before
 * enqueue on already-decoded PCM and costs well
 * under a millisecond, so audio stays instant.
 * Module walkie_waveform default ON; off: no
 * feed, no draw, prior puck exactly.
 */
public final class WalkieWave383 {

    public static final String MARKER =
            "walkie-waveform-3.383";
    public static final String MARKER384 =
            "walkie-spectrum-rainbow-3.384";
    public static final int BANDS = 36;
    private static final int FFT_N = 1024;
    private static final float[] SPECTRUM =
            new float[BANDS];
    private static final float[] RE =
            new float[FFT_N];
    private static final float[] IM =
            new float[FFT_N];
    private static final float[] WINDOW =
            new float[FFT_N];
    private static final int[] BAND_LO =
            new int[BANDS];
    private static final int[] BAND_HI =
            new int[BANDS];
    private static final int[] BAND_COLOR =
            new int[BANDS];
    private static int lastSlot;
    private static long lastAtMs;
    private static boolean moduleChecked;
    private static boolean moduleOn;
    private static long moduleCheckedAt;

    static {
        for (int i = 0; i < FFT_N; i++) {
            WINDOW[i] = 0.5f - 0.5f * (float)
                    Math.cos(2.0 * Math.PI * i
                            / (FFT_N - 1));
        }
        // Log-spaced bands, 80Hz..7kHz at 16kHz
        // sample rate (bin width 15.625Hz).
        double lo = Math.log(80.0);
        double hi = Math.log(7000.0);
        for (int b = 0; b < BANDS; b++) {
            double f0 = Math.exp(lo + (hi - lo)
                    * b / BANDS);
            double f1 = Math.exp(lo + (hi - lo)
                    * (b + 1) / BANDS);
            BAND_LO[b] = Math.max(1,
                    (int) Math.round(f0 / 15.625));
            BAND_HI[b] = Math.max(BAND_LO[b] + 1,
                    (int) Math.round(f1 / 15.625));
            // Rainbow: red (hue 0) low -> purple
            // (hue 270) highest.
            float hue = 270f * b / (BANDS - 1);
            BAND_COLOR[b] = Color.HSVToColor(
                    new float[]{hue, 0.92f, 1.0f});
        }
    }

    private WalkieWave383() {}

    public static boolean moduleOn(Context ctx) {
        long now = System.currentTimeMillis();
        if (!moduleChecked
                || now - moduleCheckedAt > 5000L) {
            moduleChecked = true;
            moduleCheckedAt = now;
            try {
                moduleOn = ctx != null
                        && Modules.isEnabled(ctx,
                                Modules.WALKIE_WAVEFORM);
            } catch (Throwable t) {
                moduleOn = false;
            }
        }
        return moduleOn;
    }

    /** Feed decoded PCM16 mono 16kHz. Cheap. */
    public static void feed(Context ctx, int slot,
            byte[] pcm) {
        if (pcm == null || pcm.length < 64
                || !moduleOn(ctx)) {
            return;
        }
        synchronized (SPECTRUM) {
            int samples = pcm.length / 2;
            // Analyze the newest FFT_N samples so
            // the spectrum tracks what is about
            // to play, zero-padding short chunks.
            int start = Math.max(0,
                    samples - FFT_N);
            int count = samples - start;
            for (int i = 0; i < FFT_N; i++) {
                if (i < count) {
                    int o = (start + i) * 2;
                    int s = (pcm[o] & 0xff)
                            | (pcm[o + 1] << 8);
                    if (s > 32767) s -= 65536;
                    RE[i] = s / 32768.0f
                            * WINDOW[i];
                } else {
                    RE[i] = 0f;
                }
                IM[i] = 0f;
            }
            fft(RE, IM);
            for (int b = 0; b < BANDS; b++) {
                float peak = 0f;
                int end = Math.min(FFT_N / 2,
                        BAND_HI[b]);
                for (int k = BAND_LO[b];
                        k < end; k++) {
                    float m = RE[k] * RE[k]
                            + IM[k] * IM[k];
                    if (m > peak) peak = m;
                }
                // dB scale: -70dB floor .. -6dB
                // full height.
                float db = peak > 1e-12f
                        ? 10f * (float) Math.log10(
                                peak)
                        : -90f;
                float v = (db + 70f) / 64f;
                if (v < 0f) v = 0f;
                if (v > 1f) v = 1f;
                // Fast attack, smooth decay so
                // bars move with speech, no strobe.
                float prev = SPECTRUM[b];
                SPECTRUM[b] = v > prev
                        ? prev * 0.25f + v * 0.75f
                        : prev * 0.68f + v * 0.32f;
            }
            if (slot >= 1 && slot <= 50) {
                lastSlot = slot;
            }
            lastAtMs = System.currentTimeMillis();
        }
    }

    /** In-place iterative radix-2 FFT. */
    private static void fft(float[] re,
            float[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) {
                j ^= bit;
            }
            j ^= bit;
            if (i < j) {
                float t = re[i];
                re[i] = re[j];
                re[j] = t;
                t = im[i];
                im[i] = im[j];
                im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2.0 * Math.PI / len;
            float wr = (float) Math.cos(ang);
            float wi = (float) Math.sin(ang);
            int half = len / 2;
            for (int i = 0; i < n; i += len) {
                float cwr = 1f;
                float cwi = 0f;
                for (int k = 0; k < half; k++) {
                    int a = i + k;
                    int b = a + half;
                    float vr = re[b] * cwr
                            - im[b] * cwi;
                    float vi = re[b] * cwi
                            + im[b] * cwr;
                    re[b] = re[a] - vr;
                    im[b] = im[a] - vi;
                    re[a] += vr;
                    im[a] += vi;
                    float nwr = cwr * wr
                            - cwi * wi;
                    cwi = cwr * wi + cwi * wr;
                    cwr = nwr;
                }
            }
        }
    }

    public static int lastSlot() {
        synchronized (SPECTRUM) {
            return lastSlot;
        }
    }

    public static long lastAtMs() {
        synchronized (SPECTRUM) {
            return lastAtMs;
        }
    }

    /** Audio for slot arrived within windowMs. */
    public static boolean active(int slot,
            long windowMs) {
        synchronized (SPECTRUM) {
            return lastAtMs != 0L
                    && System.currentTimeMillis()
                            - lastAtMs <= windowMs
                    && (slot <= 0 || lastSlot == slot
                            || lastSlot == 0);
        }
    }

    /**
     * Draw rainbow spectrum bars clipped inside
     * the circle, low frequency (red) left to
     * highest (purple) right, mirrored around
     * the centre line. Caller draws the number
     * over this. The color argument is kept for
     * call-site compatibility; bars always use
     * the rainbow band colors (Tim 3.384).
     */
    public static void draw(Canvas canvas,
            float cx, float cy, float radius,
            Paint paint, int color, int alpha) {
        if (canvas == null || radius < 8f) return;
        float[] snap = new float[BANDS];
        synchronized (SPECTRUM) {
            System.arraycopy(SPECTRUM, 0, snap, 0,
                    BANDS);
        }
        int save = canvas.save();
        Path clip = new Path();
        clip.addCircle(cx, cy, radius,
                Path.Direction.CW);
        canvas.clipPath(clip);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float w = radius * 1.72f;
        float x0 = cx - w / 2.0f;
        float step = w / BANDS;
        paint.setStrokeWidth(Math.max(1.5f,
                step * 0.62f));
        for (int i = 0; i < BANDS; i++) {
            float v = snap[i];
            paint.setColor(BAND_COLOR[i]);
            paint.setAlpha(alpha);
            float half = Math.max(radius * 0.035f,
                    v * radius * 0.84f);
            float x = x0 + step * (i + 0.5f);
            canvas.drawLine(x, cy - half, x,
                    cy + half, paint);
        }
        canvas.restoreToCount(save);
        paint.setAlpha(255);
    }

    /** Dim disc + spectrum + number, popup icon. */
    public static void drawIcon(Canvas canvas,
            RectF r, Paint fill, Paint stroke,
            Paint text, int slot, boolean priv) {
        float cx = r.centerX();
        float cy = r.centerY();
        float rad = Math.min(r.width(), r.height())
                / 2.0f;
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xFF0B0E13);
        fill.setAlpha(255);
        canvas.drawCircle(cx, cy, rad, fill);
        draw(canvas, cx, cy, rad * 0.94f, stroke,
                0, 235);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setColor(priv ? 0xFFB388FF
                : 0xFFFFFFFF);
        stroke.setAlpha(220);
        stroke.setStrokeWidth(Math.max(2f,
                rad * 0.035f));
        canvas.drawCircle(cx, cy, rad * 0.98f,
                stroke);
        // Number over the spectrum with a soft
        // dark halo so it stays readable.
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        text.setTextSize(rad * 0.86f);
        Paint.FontMetrics fm = text.getFontMetrics();
        float ty = cy
                - (fm.ascent + fm.descent) / 2.0f;
        text.setColor(0xFF000000);
        text.setAlpha(190);
        float halo = Math.max(1.5f, rad * 0.03f);
        canvas.drawText(String.valueOf(slot),
                cx - halo, ty, text);
        canvas.drawText(String.valueOf(slot),
                cx + halo, ty, text);
        canvas.drawText(String.valueOf(slot),
                cx, ty - halo, text);
        canvas.drawText(String.valueOf(slot),
                cx, ty + halo, text);
        text.setColor(0xFFFFFFFF);
        text.setAlpha(255);
        canvas.drawText(String.valueOf(slot), cx,
                ty, text);
        text.setFakeBoldText(false);
    }
}
