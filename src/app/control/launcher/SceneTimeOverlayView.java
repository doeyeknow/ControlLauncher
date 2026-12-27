/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SceneTimeOverlayView extends View {
    private static final long DISPLAY_MS = 10000;
    private static final long FADE_IN_MS = 220;
    private static final long FADE_OUT_MS = 650;
    private static final long TICK_MS = 50;
    private boolean animate;
    private final RectF card;
    private final Handler handler;
    private final Paint paint;
    private long shownAtUptimeMs;
    private final Runnable ticker;

    public SceneTimeOverlayView(Context context) {
        super(context);
        this.paint = new Paint(1);
        this.card = new RectF();
        this.handler = new Handler(Looper.getMainLooper());
        this.ticker = new Runnable() { // from class: app.control.launcher.SceneTimeOverlayView.1
            @Override // java.lang.Runnable
            public void run() {
                if (SceneTimeOverlayView.this.shownAtUptimeMs <= 0) {
                    return;
                }
                if (SystemClock.uptimeMillis() - SceneTimeOverlayView.this.shownAtUptimeMs >= 10000) {
                    SceneTimeOverlayView.this.dismiss();
                } else {
                    SceneTimeOverlayView.this.invalidate();
                    SceneTimeOverlayView.this.handler.postDelayed(this, SceneTimeOverlayView.TICK_MS);
                }
            }
        };
        setClickable(false);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setImportantForAccessibility(1);
    }

    public void showTime() {
        this.shownAtUptimeMs = SystemClock.uptimeMillis();
        this.animate = motionAllowed();
        String str = new SimpleDateFormat("h:mm", Locale.getDefault()).format(new Date());
        setContentDescription("Time " + str);
        announceForAccessibility("Time " + str);
        this.handler.removeCallbacks(this.ticker);
        this.handler.postDelayed(this.ticker, TICK_MS);
        invalidate();
    }

    public void dismiss() {
        this.shownAtUptimeMs = 0L;
        this.handler.removeCallbacks(this.ticker);
        invalidate();
    }

    public boolean isShowing() {
        return this.shownAtUptimeMs > 0 && SystemClock.uptimeMillis() - this.shownAtUptimeMs < 10000;
    }

    private boolean motionAllowed() {
        try {
            return !PowerSaver.isActive(getContext()) && Settings.Global.getFloat(getContext().getContentResolver(), "animator_duration_scale", 1.0f) > SkyCycle.ICE_SOLID_C;
        } catch (Throwable th) {
            return true;
        }
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        this.handler.removeCallbacks(this.ticker);
        this.shownAtUptimeMs = 0L;
        super.onDetachedFromWindow();
    }

    /* JADX WARN: Code duplicated, block: B:17:0x0054  */
    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        float fMax;
        float f;
        super.onDraw(canvas);
        if (isShowing()) {
            int width = getWidth();
            int height = getHeight();
            if (width > 0 && height > 0) {
                long jUptimeMillis = SystemClock.uptimeMillis() - this.shownAtUptimeMs;
                if (!this.animate) {
                    fMax = 1.0f;
                    f = 1.0f;
                } else if (jUptimeMillis < FADE_IN_MS) {
                    fMax = jUptimeMillis / 220.0f;
                    f = (0.06f * fMax) + 0.94f;
                } else if (jUptimeMillis > 9350) {
                    fMax = Math.max(SkyCycle.ICE_SOLID_C, (10000 - jUptimeMillis) / 650.0f);
                    f = 1.0f;
                } else {
                    fMax = 1.0f;
                    f = 1.0f;
                }
                Date date = new Date();
                String str = new SimpleDateFormat("h:mm", Locale.getDefault()).format(date);
                String str2 = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(date);
                float f2 = width;
                float fMin = Math.min(f2 * 0.72f, Ui.dp(getContext(), 340.0f));
                float f3 = f2 / 2.0f;
                float f4 = height * 0.34f;
                float f5 = fMin / 2.0f;
                float fDp = Ui.dp(getContext(), 132.0f) / 2.0f;
                this.card.set(f3 - f5, f4 - fDp, f3 + f5, fDp + f4);
                canvas.save();
                canvas.scale(f, f, f3, f4);
                this.paint.setStyle(Paint.Style.FILL);
                this.paint.setShader(null);
                this.paint.setShadowLayer(Ui.dp(getContext(), 18.0f), SkyCycle.ICE_SOLID_C, Ui.dp(getContext(), 5.0f), Color.argb(Math.round(105.0f * fMax), 0, 0, 0));
                this.paint.setColor(withAlpha(Ui.SURFACE, 0.78f * fMax));
                canvas.drawRoundRect(this.card, Ui.dp(getContext(), 28.0f), Ui.dp(getContext(), 28.0f), this.paint);
                this.paint.clearShadowLayer();
                this.paint.setStyle(Paint.Style.STROKE);
                this.paint.setStrokeWidth(Math.max(1.0f, Ui.dp(getContext(), 1.0f)));
                this.paint.setColor(withAlpha(Ui.ACCENT, 0.72f * fMax));
                canvas.drawRoundRect(this.card, Ui.dp(getContext(), 28.0f), Ui.dp(getContext(), 28.0f), this.paint);
                this.paint.setStyle(Paint.Style.FILL);
                this.paint.setTextAlign(Paint.Align.CENTER);
                this.paint.setTypeface(Typeface.create("sans-serif", 1));
                this.paint.setTextSize(Math.min(Ui.dp(getContext(), 76.0f), fMin * 0.34f));
                this.paint.setShadowLayer(Ui.dp(getContext(), 7.0f), SkyCycle.ICE_SOLID_C, Ui.dp(getContext(), 2.0f), Color.argb(Math.round(150.0f * fMax), 0, 0, 0));
                this.paint.setColor(withAlpha(Ui.TEXT, fMax));
                Paint.FontMetrics fontMetrics = this.paint.getFontMetrics();
                canvas.drawText(str, f3, (f4 - Ui.dp(getContext(), 8.0f)) - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f), this.paint);
                this.paint.clearShadowLayer();
                this.paint.setTypeface(Typeface.MONOSPACE);
                this.paint.setTextSize(Ui.dp(getContext(), 15.0f));
                this.paint.setColor(withAlpha(Ui.DIM, fMax));
                canvas.drawText(str2, f3, f4 + Ui.dp(getContext(), 43.0f), this.paint);
                canvas.restore();
            }
        }
    }

    private static int withAlpha(int i, float f) {
        return Color.argb(Math.round(Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, f)) * 255.0f), Color.red(i), Color.green(i), Color.blue(i));
    }
}
