/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.provider.Settings;
import android.view.View;

public final class WhaleUpdateView extends View {
    public static final int MODE_ARC = 1;
    public static final int MODE_DIVE = 3;
    public static final int MODE_HIDDEN = 0;
    public static final int MODE_SPLASH = 2;
    private static long sceneModeStartMs;
    private static float sceneShown;
    private boolean animating;
    private final Runnable frame;
    private String label;
    private int mode;
    private long modeStartMs;
    private final Paint paint;
    private float shownProgress;
    private float targetProgress;
    private static final Paint scenePaint = new Paint(1);
    private static int sceneMode = 0;

    public WhaleUpdateView(Context context) {
        super(context);
        this.paint = new Paint(1);
        this.mode = 0;
        this.label = "";
        this.frame = new Runnable() { // from class: app.control.launcher.WhaleUpdateView.1
            @Override // java.lang.Runnable
            public void run() {
                if (WhaleUpdateView.this.mode == 0 || !WhaleUpdateView.this.isShown()) {
                    WhaleUpdateView.this.animating = false;
                    return;
                }
                float f = WhaleUpdateView.this.targetProgress - WhaleUpdateView.this.shownProgress;
                if (Math.abs(f) < 0.002f) {
                    WhaleUpdateView.this.shownProgress = WhaleUpdateView.this.targetProgress;
                } else {
                    WhaleUpdateView.this.shownProgress += f * 0.18f;
                }
                WhaleUpdateView.this.invalidate();
                long jCurrentTimeMillis = System.currentTimeMillis() - WhaleUpdateView.this.modeStartMs;
                if ((WhaleUpdateView.this.mode == 1 && WhaleUpdateView.this.shownProgress == WhaleUpdateView.this.targetProgress) || (WhaleUpdateView.this.mode != 1 && jCurrentTimeMillis > 4200)) {
                    WhaleUpdateView.this.animating = false;
                } else {
                    WhaleUpdateView.this.postDelayed(this, 33L);
                }
            }
        };
        setVisibility(8);
        setContentDescription("Update progress whale");
    }

    public void setState(int i, float f, String str) {
        if (i != this.mode) {
            this.mode = i;
            this.modeStartMs = System.currentTimeMillis();
            if (this.mode == 1 && this.shownProgress > f) {
                this.shownProgress = f;
            }
        }
        this.targetProgress = Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, f));
        if (str == null) {
            str = "";
        }
        this.label = str;
        setVisibility(this.mode == 0 ? 8 : 0);
        if (this.mode != 0) {
            setContentDescription(this.label.isEmpty() ? "Update progress" : this.label);
            kick();
        }
        invalidate();
    }

    private boolean reducedMotion() {
        try {
            return Settings.Global.getFloat(getContext().getContentResolver(), "animator_duration_scale", 1.0f) <= SkyCycle.ICE_SOLID_C;
        } catch (Throwable th) {
            return false;
        }
    }

    private void kick() {
        if (this.animating || reducedMotion()) {
            this.shownProgress = this.targetProgress;
        } else {
            this.animating = true;
            postDelayed(this.frame, 33L);
        }
    }

    @Override // android.view.View
    protected void onMeasure(int i, int i2) {
        setMeasuredDimension(View.MeasureSpec.getSize(i), Ui.dp(getContext(), 150.0f));
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0 || this.mode == 0) {
            return;
        }
        float f = height;
        float f2 = f * 0.68f;
        float f3 = f2 + (0.1f * f);
        this.paint.setStyle(Paint.Style.FILL);
        this.paint.setShader(new LinearGradient(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, f2, Ui.ACCENT, Ui.DIM, Shader.TileMode.CLAMP));
        this.paint.setAlpha(46);
        float f4 = width;
        canvas.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, f4, f2, this.paint);
        this.paint.setShader(null);
        this.paint.setAlpha(255);
        this.paint.setColor(Ui.DIM);
        this.paint.setAlpha(90);
        Path path = new Path();
        path.moveTo(SkyCycle.ICE_SOLID_C, f2);
        path.lineTo(0.16f * f4, f * 0.34f);
        path.lineTo(f4 * 0.3f, f2);
        path.lineTo(0.52f * f4, 0.26f * f);
        path.lineTo(0.72f * f4, f2);
        path.lineTo(0.88f * f4, 0.4f * f);
        path.lineTo(f4, f2);
        path.close();
        canvas.drawPath(path, this.paint);
        this.paint.setAlpha(255);
        this.paint.setShader(new LinearGradient(SkyCycle.ICE_SOLID_C, f2, SkyCycle.ICE_SOLID_C, f, -13734258, -15582638, Shader.TileMode.CLAMP));
        canvas.drawRect(SkyCycle.ICE_SOLID_C, f2, f4, f, this.paint);
        this.paint.setShader(null);
        this.paint.setColor(-2299146);
        for (int i = 0; i < 22; i++) {
            float f5 = i;
            float fFrac = frac(0.618f * f5) * f4;
            float fFrac2 = f2 + (frac(f5 * 0.381f) * (f - f2));
            this.paint.setAlpha(((i * 37) % 70) + 50);
            canvas.drawRect(fFrac, fFrac2, fFrac + (f4 * 0.03f), fFrac2 + 1.6f, this.paint);
        }
        this.paint.setAlpha(255);
        float f6 = f4 * 0.24f;
        float f7 = f4 * 0.76f;
        float f8 = f4 * 0.34f;
        long jCurrentTimeMillis = System.currentTimeMillis() - this.modeStartMs;
        boolean zReducedMotion = reducedMotion();
        if (this.mode != 1) {
            if (this.mode != 2) {
                if (this.mode == 3) {
                    float fMin = zReducedMotion ? 1.0f : Math.min(1.0f, jCurrentTimeMillis / 1100.0f);
                    float fMax = Math.max(0.06f, Math.min(0.94f, this.shownProgress));
                    float f9 = f6 + ((f7 - f6) * fMax);
                    drawWhaleBody(this.paint, canvas, f9, (f3 - (((arcHeight(height) * 4.0f) * fMax) * (1.0f - fMax))) + (f * fMin * 0.3f), f8, (40.0f * fMin) + 55.0f, 1.0f - fMin);
                    drawSplash(this.paint, canvas, f9, f3, height, fMin, 1.1f);
                    drawRipples(this.paint, canvas, f9, f3, width, fMin * 0.6f);
                }
            } else {
                float fMin2 = zReducedMotion ? 1.0f : Math.min(1.0f, jCurrentTimeMillis / 1600.0f);
                if (fMin2 < 0.7f) {
                    drawFluke(this.paint, canvas, f7, f3, f8, 1.0f - (fMin2 / 0.7f));
                }
                drawSplash(this.paint, canvas, f7, f3, height, fMin2, 3.2f);
                drawRipples(this.paint, canvas, f7, f3, width, zReducedMotion ? 0.8f : Math.min(1.0f, jCurrentTimeMillis / 3400.0f));
            }
        } else {
            float f10 = zReducedMotion ? this.targetProgress : this.shownProgress;
            drawArcWhale(this.paint, canvas, f6, f7, f3, f8, arcHeight(height), f10);
            if (f10 < 0.18f) {
                drawSplash(this.paint, canvas, f6, f3, height, f10 / 0.18f, 1.5f);
            }
            if (f10 > 0.86f) {
                drawRipples(this.paint, canvas, f7, f3, width, ((f10 - 0.86f) / 0.14f) * 0.5f);
            }
        }
        if (!this.label.isEmpty()) {
            this.paint.setColor(Ui.ACCENT);
            this.paint.setTextAlign(Paint.Align.CENTER);
            this.paint.setFakeBoldText(true);
            this.paint.setTextSize(Ui.dp(getContext(), 22.0f));
            canvas.drawText(this.label, f4 / 2.0f, Ui.dp(getContext(), 30.0f), this.paint);
            this.paint.setFakeBoldText(false);
        }
    }

    private static float arcHeight(int i) {
        return i * 0.46f;
    }

    private static void drawArcWhale(Paint paint, Canvas canvas, float f, float f2, float f3, float f4, float f5, float f6) {
        float f7 = f2 - f;
        float f8 = 1.0f - f6;
        drawWhaleBody(paint, canvas, f + (f7 * f6), (f3 - (((4.0f * f5) * f6) * f8)) + (0.08f * f4), f4, ((float) Math.toDegrees(Math.atan2(f5 * (-4.0f) * (1.0f - (2.0f * f6)), f7))) + (((float) Math.sin(((double) f6) * 3.141592653589793d)) * 12.0f), Math.min(1.0f, (Math.min(f6, f8) / 0.05f) + 0.35f));
    }

    private static void drawWhaleBody(Paint paint, Canvas canvas, float f, float f2, float f3, float f4, float f5) {
        if (f5 <= 0.02f) {
            return;
        }
        int iMax = (int) (Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, f5)) * 255.0f);
        float f6 = f3 * 0.185f;
        canvas.save();
        canvas.translate(f, f2);
        canvas.rotate(f4);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-13412754);
        paint.setAlpha(iMax);
        Path path = new Path();
        float f7 = -f3;
        float f8 = f7 * 0.42f;
        path.moveTo(f8, SkyCycle.ICE_SOLID_C);
        float f9 = 0.54f * f7;
        float f10 = -f6;
        float f11 = f7 * 0.62f;
        path.quadTo(f9, f10 * 1.15f, f11, f10 * 1.3f);
        float f12 = f7 * 0.5f;
        path.quadTo(f12, f10 * 0.3f, f7 * 0.52f, SkyCycle.ICE_SOLID_C);
        float f13 = f6 * 0.3f;
        path.quadTo(f12, f13, f11, f6 * 1.3f);
        path.quadTo(f9, 1.15f * f6, f8, SkyCycle.ICE_SOLID_C);
        path.close();
        canvas.drawPath(path, paint);
        Path path2 = new Path();
        float f14 = f3 * 0.5f;
        float f15 = 0.22f * f6;
        path2.moveTo(f14, f15);
        path2.quadTo(f14, f10 * 0.75f, f3 * 0.28f, f10);
        path2.quadTo(f7 * 0.05f, f10 * 1.05f, f7 * 0.3f, f10 * 0.55f);
        float f16 = f7 * 0.44f;
        path2.quadTo(f16, f10 * 0.28f, 0.46f * f7, SkyCycle.ICE_SOLID_C);
        float f17 = f6 * 0.62f;
        path2.quadTo(f16, f13, 0.28f * f7, f17);
        float f18 = f3 * 0.05f;
        float f19 = f6 * 1.05f;
        path2.quadTo(f18, f19, 0.34f * f3, 0.85f * f6);
        float f20 = f3 * 0.48f;
        path2.quadTo(f20, f6 * 0.65f, f14, f15);
        path2.close();
        canvas.drawPath(path2, paint);
        paint.setColor(-4599842);
        float f21 = iMax;
        paint.setAlpha((int) (0.75f * f21));
        Path path3 = new Path();
        path3.moveTo(f20, f13);
        path3.quadTo(0.2f * f3, f19, f7 * 0.12f, 0.72f * f6);
        path3.quadTo(f3 * 0.18f, f17, f3 * 0.42f, 0.42f * f6);
        path3.close();
        canvas.drawPath(path3, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.0f, 0.006f * f3));
        paint.setColor(-13412754);
        paint.setAlpha((int) (f21 * 0.5f));
        for (int i = 0; i < 4; i++) {
            float f22 = f6 * ((i * 0.14f) + 0.48f);
            canvas.drawLine(f3 * 0.44f, f22, f18, f22 + (f6 * 0.18f), paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-13412754);
        paint.setAlpha(iMax);
        Path path4 = new Path();
        path4.moveTo(0.26f * f3, f6 * 0.55f);
        float f23 = 0.02f * f3;
        path4.quadTo(f23, 2.1f * f6, f7 * 0.1f, 2.35f * f6);
        path4.quadTo(f23, 1.1f * f6, f3 * 0.12f, f6 * 0.5f);
        path4.close();
        canvas.drawPath(path4, paint);
        paint.setColor(-16447217);
        paint.setAlpha(iMax);
        canvas.drawCircle(0.38f * f3, f6 * 0.05f, Math.max(1.6f, 0.012f * f3), paint);
        drawBodyText(paint, canvas, f3, f6, iMax);
        canvas.restore();
        paint.setAlpha(255);
    }

    private static void drawBodyText(Paint paint, Canvas canvas, float f, float f2, int i) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-1050885);
        int i2 = 1;
        paint.setFakeBoldText(true);
        paint.setTextAlign(Paint.Align.CENTER);
        String str = "updating";
        int length = "updating".length();
        int i3 = 0;
        while (i3 < length) {
            float f3 = length == i2 ? 0.5f : i3 / (length - 1);
            float f4 = -f2;
            double d = ((double) ((f3 * 0.72f) + 0.12f)) * 3.141592653589793d;
            String str2 = str;
            float fSin = ((((float) Math.sin(d)) * 0.52f) + 0.18f) * f4;
            float degrees = (float) Math.toDegrees(Math.atan(((((f4 * 0.52f) * 3.1415927f) * 0.72f) * ((float) Math.cos(d))) / (f * 0.68f)));
            float fSin2 = 1.05f * f2 * ((((float) Math.sin(((double) ((f3 * 0.75f) + 0.1f)) * 3.141592653589793d)) * 0.55f) + 0.45f);
            paint.setTextSize(fSin2);
            paint.setAlpha((int) (i * 0.92f));
            canvas.save();
            canvas.translate(f * ((f3 * 0.68f) - 0.34f), fSin + (fSin2 * 0.36f));
            canvas.rotate(degrees);
            int i4 = i3 + 1;
            str = str2;
            canvas.drawText(str.substring(i3, i4), SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, paint);
            canvas.restore();
            i3 = i4;
            i2 = 1;
        }
        paint.setFakeBoldText(false);
        paint.setAlpha(255);
    }

    private static void drawFluke(Paint paint, Canvas canvas, float f, float f2, float f3, float f4) {
        float f5 = 0.185f * f3;
        float f6 = 2.2f * f5 * f4;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-13412754);
        Path path = new Path();
        float f7 = f2 - f6;
        path.moveTo(f, f7);
        float f8 = 0.16f * f3;
        float f9 = f7 - (1.5f * f5);
        float f10 = 0.24f * f3;
        float f11 = f7 - (1.7f * f5);
        path.quadTo(f - f8, f9, f - f10, f11);
        float f12 = f3 * 0.1f;
        float f13 = f7 - (0.4f * f5);
        path.quadTo(f - f12, f13, f, f7 - (f5 * 0.2f));
        path.quadTo(f12 + f, f13, f10 + f, f11);
        path.quadTo(f8 + f, f9, f, f7);
        path.close();
        canvas.drawPath(path, paint);
    }

    private static void drawSplash(Paint paint, Canvas canvas, float f, float f2, int i, float f3, float f4) {
        if (f3 <= SkyCycle.ICE_SOLID_C || f3 >= 1.0f) {
            return;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-2299146);
        int i2 = (int) (26.0f * f4);
        for (int i3 = 0; i3 < i2; i3++) {
            float f5 = i3;
            float fFrac = (frac(0.7548777f * f5) - 0.5f) * 2.0f;
            float fFrac2 = ((frac(0.5698403f * f5) * 0.75f) + 0.45f) * f3;
            float f6 = i;
            float f7 = (fFrac * f6 * 0.16f * f4 * fFrac2) + f;
            float f8 = (f2 - (((0.2f * f6) * f4) * fFrac2)) + (0.24f * f6 * f4 * fFrac2 * fFrac2);
            if (f8 <= 2.0f + f2) {
                paint.setAlpha((int) ((1.0f - f3) * 210.0f));
                canvas.drawCircle(f7, f8, Math.max(1.2f, f6 * 0.012f * (frac(f5 * 0.381966f) + 0.6f)), paint);
            }
        }
        paint.setAlpha(255);
    }

    private static void drawRipples(Paint paint, Canvas canvas, float f, float f2, int i, float f3) {
        if (f3 <= SkyCycle.ICE_SOLID_C) {
            return;
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(-2299146);
        for (int i2 = 0; i2 < 4; i2++) {
            float f4 = f3 - (i2 * 0.16f);
            if (f4 > SkyCycle.ICE_SOLID_C && f4 <= 1.0f) {
                float f5 = i;
                float f6 = (0.05f * f5) + (f5 * f4 * 0.3f);
                float f7 = 0.2f * f6;
                float f8 = 1.0f - f4;
                paint.setStrokeWidth(Math.max(1.0f, 2.6f * f8));
                paint.setAlpha((int) (f8 * 190.0f));
                canvas.drawOval(new RectF(f - f6, f2 - f7, f6 + f, f7 + f2), paint);
            }
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
    }

    public static boolean drawSceneWhale(Canvas canvas, int i, int i2, int i3, float f, String str, boolean z) {
        float f2;
        long j;
        if (i3 == 0 || i <= 0 || i2 <= 0) {
            sceneMode = 0;
            return false;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (i3 != sceneMode) {
            sceneMode = i3;
            sceneModeStartMs = jCurrentTimeMillis;
            if (i3 == 1 && sceneShown > f) {
                sceneShown = f;
            }
        }
        float fMax = Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, f));
        if (z) {
            sceneShown = fMax;
        } else {
            float f3 = fMax - sceneShown;
            if (Math.abs(f3) >= 0.002f) {
                f2 = sceneShown + (f3 * 0.18f);
            } else {
                f2 = fMax;
            }
            sceneShown = f2;
        }
        float f4 = i2;
        float f5 = f4 * 0.815f;
        float f6 = i;
        float f7 = f6 * 0.26f;
        float f8 = f6 * 0.74f;
        float f9 = 0.44f * f6;
        long j2 = jCurrentTimeMillis - sceneModeStartMs;
        Paint paint = scenePaint;
        if (i3 == 1) {
            float f10 = sceneShown;
            drawArcWhale(paint, canvas, f7, f8, f5, f9, f4 * 0.3f, f10);
            if (f10 < 0.18f) {
                drawSplash(paint, canvas, f7, f5, i2, f10 / 0.18f, 1.8f);
            }
            if (f10 > 0.86f) {
                drawRipples(paint, canvas, f8, f5, i, ((f10 - 0.86f) / 0.14f) * 0.5f);
            }
            j = j2;
        } else {
            paint = paint;
            f6 = f6;
            f4 = f4;
            if (i3 == 2) {
                float fMin = z ? 1.0f : Math.min(1.0f, j2 / 1600.0f);
                if (fMin < 0.7f) {
                    drawFluke(paint, canvas, f8, f5, f9, 1.0f - (fMin / 0.7f));
                }
                j = j2;
                drawSplash(paint, canvas, f8, f5, i2, fMin, 3.6f);
                drawRipples(paint, canvas, f8, f5, i, z ? 0.8f : Math.min(1.0f, j / 3400.0f));
            } else {
                j = j2;
                if (i3 == 3) {
                    float fMin2 = z ? 1.0f : Math.min(1.0f, j / 1100.0f);
                    float fMax2 = Math.max(0.06f, Math.min(0.94f, sceneShown));
                    float f11 = f7 + ((f8 - f7) * fMax2);
                    drawWhaleBody(paint, canvas, f11, (f5 - ((((f4 * 0.3f) * 4.0f) * fMax2) * (1.0f - fMax2))) + (fMin2 * f4 * 0.16f), f9, (40.0f * fMin2) + 55.0f, 1.0f - fMin2);
                    drawSplash(paint, canvas, f11, f5, i2, fMin2, 1.2f);
                    drawRipples(paint, canvas, f11, f5, i, fMin2 * 0.6f);
                }
            }
        }
        if (str != null && !str.isEmpty()) {
            Paint paint2 = paint;
            paint2.setStyle(Paint.Style.FILL);
            paint2.setColor(Ui.ACCENT);
            paint2.setTextAlign(Paint.Align.CENTER);
            paint2.setFakeBoldText(true);
            paint2.setTextSize(Math.max(20.0f, f6 * 0.055f));
            paint2.setAlpha(235);
            canvas.drawText(str, f6 / 2.0f, f4 * 0.4f, paint2);
            paint2.setFakeBoldText(false);
            paint2.setAlpha(255);
        }
        return !z && (i3 != 1 ? j < 4200 : sceneShown != fMax);
    }

    private static float frac(float f) {
        return f - ((float) Math.floor(f));
    }
}
