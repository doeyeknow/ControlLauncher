/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.eac.EACTags;

public class FileCoverFlowView extends View {
    public static final int KIND_APK = 6;
    public static final int KIND_ARCHIVE = 5;
    public static final int KIND_AUDIO = 3;
    public static final int KIND_DATABASE = 7;
    public static final int KIND_FOLDER = 0;
    public static final int KIND_IMAGE = 1;
    public static final int KIND_OTHER = 8;
    public static final int KIND_TEXT = 4;
    public static final int KIND_VIDEO = 2;
    private static final int NEIGHBOURS = 4;
    private ValueAnimator animator;
    private final Paint badgePaint;
    private final Paint bitmapPaint;
    private final List<Card> cards;
    private long downTime;
    private float downX;
    private float downY;
    private boolean dragging;
    private String emptyText;
    private final Paint fill;
    private final Runnable flingStep;
    private float flingVelocity;
    private final Paint iconPaint;
    private int lastFocus;
    private long lastFrameMs;
    private float lastX;
    private Listener listener;
    private boolean longFired;
    private final Runnable longPress;
    private final Matrix matrix;
    private final Path path;
    private float position;
    private final RectF rect;
    private final Paint shade;
    private final Paint shadow;
    private final Paint stroke;
    private final Paint subPaint;
    private final Paint titlePaint;
    private boolean upFired;
    private VelocityTracker velocity;

    public interface Listener {
        void onFocus(int i);

        void onLongPress(int i);

        void onOpen(int i);

        void onUpLevel();
    }

    public static final class Card {
        public final String badge;
        public final int kind;
        public final String subtitle;
        public Bitmap thumb;
        public final String title;

        public Card(String str, String str2, String str3, int i) {
            this.title = str == null ? "" : str;
            this.subtitle = str2 == null ? "" : str2;
            this.badge = str3 == null ? "" : str3;
            this.kind = i;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        this.longFired = true;
        int iFocusIndex = focusIndex();
        if (iFocusIndex < 0 || this.listener == null) {
            return;
        }
        this.listener.onLongPress(iFocusIndex);
    }

    public FileCoverFlowView(Context context) {
        super(context);
        this.cards = new ArrayList();
        this.emptyText = "Nothing here.";
        this.lastFocus = -1;
        this.fill = new Paint(1);
        this.stroke = new Paint(1);
        this.shade = new Paint(1);
        this.shadow = new Paint(1);
        this.titlePaint = new Paint(1);
        this.subPaint = new Paint(1);
        this.badgePaint = new Paint(1);
        this.iconPaint = new Paint(1);
        this.bitmapPaint = new Paint(3);
        this.matrix = new Matrix();
        this.path = new Path();
        this.rect = new RectF();
        this.longPress = new Runnable() { // from class: app.control.launcher.FileCoverFlowView$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                FileCoverFlowView.this.lambda$new$0();
            }
        };
        this.flingStep = new Runnable() { // from class: app.control.launcher.FileCoverFlowView.1
            @Override // java.lang.Runnable
            public void run() {
                long jCurrentTimeMillis = System.currentTimeMillis();
                float fMin = Math.min(0.05f, (jCurrentTimeMillis - FileCoverFlowView.this.lastFrameMs) / 1000.0f);
                FileCoverFlowView.this.lastFrameMs = jCurrentTimeMillis;
                FileCoverFlowView.this.position += FileCoverFlowView.this.flingVelocity * fMin;
                FileCoverFlowView.this.flingVelocity *= (float) Math.exp(fMin * (-3.2f));
                float fMax = Math.max(0, FileCoverFlowView.this.cards.size() - 1);
                if (FileCoverFlowView.this.position < SkyCycle.ICE_SOLID_C) {
                    FileCoverFlowView.this.position = SkyCycle.ICE_SOLID_C;
                    FileCoverFlowView.this.flingVelocity = SkyCycle.ICE_SOLID_C;
                }
                if (FileCoverFlowView.this.position > fMax) {
                    FileCoverFlowView.this.position = fMax;
                    FileCoverFlowView.this.flingVelocity = SkyCycle.ICE_SOLID_C;
                }
                FileCoverFlowView.this.notifyFocus();
                FileCoverFlowView.this.invalidate();
                if (Math.abs(FileCoverFlowView.this.flingVelocity) > 0.6f) {
                    FileCoverFlowView.this.postOnAnimation(this);
                } else {
                    FileCoverFlowView.this.snapTo(Math.round(FileCoverFlowView.this.position));
                }
            }
        };
        setFocusable(true);
        this.stroke.setStyle(Paint.Style.STROKE);
        this.titlePaint.setTypeface(Ui.typeface(context, 1));
        this.subPaint.setTypeface(Ui.typeface(context, 0));
        this.badgePaint.setTypeface(Ui.typeface(context, 1));
        this.badgePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setEmptyText(String str) {
        if (str == null) {
            str = "";
        }
        this.emptyText = str;
        invalidate();
    }

    public void setCards(List<Card> list, int i) {
        cancelMotion();
        this.cards.clear();
        if (list != null) {
            this.cards.addAll(list);
        }
        this.position = this.cards.isEmpty() ? 0 : Math.max(0, Math.min(i, this.cards.size() - 1));
        this.lastFocus = -1;
        notifyFocus();
        invalidate();
    }

    public int focusIndex() {
        if (this.cards.isEmpty()) {
            return -1;
        }
        return Math.max(0, Math.min(Math.round(this.position), this.cards.size() - 1));
    }

    public void setThumb(int i, Bitmap bitmap) {
        if (i < 0 || i >= this.cards.size() || bitmap == null) {
            return;
        }
        this.cards.get(i).thumb = bitmap;
        if (Math.abs(i - this.position) <= 5.0f) {
            invalidate();
        }
    }

    public void focusCard(int i) {
        if (this.cards.isEmpty()) {
            return;
        }
        snapTo(Math.max(0, Math.min(i, this.cards.size() - 1)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyFocus() {
        int iFocusIndex = focusIndex();
        if (iFocusIndex != this.lastFocus) {
            this.lastFocus = iFocusIndex;
            if (iFocusIndex >= 0) {
                setContentDescription(this.cards.get(iFocusIndex).title + ", " + (iFocusIndex + 1) + " of " + this.cards.size());
            }
            if (this.listener != null) {
                this.listener.onFocus(iFocusIndex);
            }
        }
    }

    private void cancelMotion() {
        if (this.animator != null) {
            this.animator.cancel();
        }
        this.animator = null;
        this.flingVelocity = SkyCycle.ICE_SOLID_C;
        removeCallbacks(this.flingStep);
        removeCallbacks(this.longPress);
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        cancelMotion();
        super.onDetachedFromWindow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void snapTo(int i) {
        cancelMotion();
        if (this.cards.isEmpty()) {
            return;
        }
        float fMax = Math.max(0, Math.min(i, this.cards.size() - 1));
        if (Math.abs(this.position - fMax) < 0.001f) {
            this.position = fMax;
            notifyFocus();
            invalidate();
        } else {
            this.animator = ValueAnimator.ofFloat(this.position, fMax);
            this.animator.setDuration(280L);
            this.animator.setInterpolator(new DecelerateInterpolator(1.6f));
            this.animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: app.control.launcher.FileCoverFlowView$$ExternalSyntheticLambda0
                @Override // android.animation.ValueAnimator.AnimatorUpdateListener
                public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                    FileCoverFlowView.this.lambda$snapTo$1(valueAnimator);
                }
            });
            this.animator.start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$snapTo$1(ValueAnimator valueAnimator) {
        this.position = ((Float) valueAnimator.getAnimatedValue()).floatValue();
        notifyFocus();
        invalidate();
    }

    private float dp(float f) {
        return TypedValue.applyDimension(1, f, getResources().getDisplayMetrics());
    }

    private float sp(float f) {
        return TypedValue.applyDimension(2, f, getResources().getDisplayMetrics());
    }

    private float cardWidth() {
        return Math.min(getWidth() * 0.62f, dp(340.0f));
    }

    private float cardHeight() {
        return Math.min(getHeight() * 0.78f, cardWidth() * 1.28f);
    }

    private float spacing() {
        return cardWidth() * 0.54f;
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        float f;
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0) {
            return;
        }
        float f2 = width;
        float f3 = f2 / 2.0f;
        float fCardWidth = cardWidth();
        float fCardHeight = cardHeight();
        float f4 = height;
        float fDp = (f4 / 2.0f) - dp(6.0f);
        float fDp2 = (fCardHeight / 2.0f) + fDp + dp(14.0f);
        this.shade.setColor(Ui.ACCENT);
        this.shade.setAlpha(46);
        canvas.drawRect(SkyCycle.ICE_SOLID_C, fDp2, f2, fDp2 + dp(1.5f), this.shade);
        this.shade.setAlpha(20);
        int i = -4;
        while (i <= 4) {
            float f5 = i;
            canvas.drawLine(f3 + (spacing() * f5 * 0.72f), fDp2, (f5 * spacing() * 1.5f) + f3, f4, this.shade);
            i++;
            fDp = fDp;
        }
        float f6 = fDp;
        if (!this.cards.isEmpty()) {
            int iRound = Math.round(this.position);
            int i2 = 4;
            while (i2 >= 0) {
                if (i2 == 0) {
                    f = f6;
                    drawCard(canvas, iRound, f3, f6, fCardWidth, fCardHeight, fDp2);
                } else {
                    f = f6;
                    drawCard(canvas, iRound - i2, f3, f, fCardWidth, fCardHeight, fDp2);
                    drawCard(canvas, iRound + i2, f3, f, fCardWidth, fCardHeight, fDp2);
                }
                i2--;
                f6 = f;
            }
            return;
        }
        this.subPaint.setColor(Ui.DIM);
        this.subPaint.setTextSize(sp(16.0f));
        this.subPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(this.emptyText, f3, f6, this.subPaint);
        this.subPaint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawCard(Canvas canvas, int i, float f, float f2, float f3, float f4, float f5) {
        if (i < 0 || i >= this.cards.size()) {
            return;
        }
        float f6 = i - this.position;
        if (Math.abs(f6) > 4.6f) {
            return;
        }
        float fAbs = Math.abs(f6);
        float fMin = 1.0f - (Math.min(fAbs, 4.0f) * 0.115f);
        float fSpacing = f + (spacing() * f6);
        float fMin2 = Math.min(fAbs, 1.0f);
        float f7 = f3 / 2.0f;
        float f8 = f7 * fMin * (1.0f - (0.4f * fMin2));
        float f9 = f4 / 2.0f;
        float f10 = f9 * fMin;
        float f11 = (1.0f - (fMin2 * 0.24f)) * f10;
        float fDp = f2 + (dp(5.0f) * fAbs);
        float[] fArr = new float[8];
        if (f6 >= SkyCycle.ICE_SOLID_C) {
            float f12 = fSpacing - f8;
            fArr[0] = f12;
            fArr[1] = fDp - f10;
            float f13 = fSpacing + f8;
            fArr[2] = f13;
            fArr[3] = fDp - f11;
            fArr[4] = f13;
            fArr[5] = fDp + f11;
            fArr[6] = f12;
            fArr[7] = fDp + f10;
        } else {
            float f14 = fSpacing - f8;
            fArr[0] = f14;
            fArr[1] = fDp - f11;
            float f15 = fSpacing + f8;
            fArr[2] = f15;
            fArr[3] = fDp - f10;
            fArr[4] = f15;
            fArr[5] = fDp + f10;
            fArr[6] = f14;
            fArr[7] = fDp + f11;
        }
        this.shadow.setColor(-16777216);
        this.shadow.setAlpha((int) (fMin * 90.0f));
        float f16 = f8 * 0.92f;
        this.rect.set(fSpacing - f16, f5 - dp(5.0f), fSpacing + f16, f5 + dp(9.0f));
        canvas.drawOval(this.rect, this.shadow);
        float f17 = (-f3) / 2.0f;
        float f18 = (-f4) / 2.0f;
        this.matrix.reset();
        this.matrix.setPolyToPoly(new float[]{f17, f18, f7, f18, f7, f9, f17, f9}, 0, fArr, 0, 4);
        canvas.save();
        canvas.concat(this.matrix);
        drawCardFace(canvas, this.cards.get(i), f3, f4, fAbs < 0.5f);
        canvas.restore();
        if (fAbs > 0.03f) {
            this.path.reset();
            this.path.moveTo(fArr[0], fArr[1]);
            this.path.lineTo(fArr[2], fArr[3]);
            this.path.lineTo(fArr[4], fArr[5]);
            this.path.lineTo(fArr[6], fArr[7]);
            this.path.close();
            this.shade.setColor(-16777216);
            this.shade.setAlpha((int) Math.min(150.0f, fAbs * 52.0f));
            canvas.drawPath(this.path, this.shade);
        }
    }

    private void drawCardFace(Canvas canvas, Card card, float f, float f2, boolean z) {
        float f3;
        float f4 = f / 2.0f;
        float f5 = f2 / 2.0f;
        float fDp = dp(16.0f);
        float f6 = -f4;
        float f7 = -f5;
        this.rect.set(f6, f7, f4, f5);
        this.fill.setColor(z ? Ui.SURFACE2 : Ui.SURFACE);
        canvas.drawRoundRect(this.rect, fDp, fDp, this.fill);
        this.stroke.setColor(z ? Ui.ACCENT : Ui.LINE);
        this.stroke.setStrokeWidth(dp(z ? 2.2f : 1.0f));
        canvas.drawRoundRect(this.rect, fDp, fDp, this.stroke);
        float fDp2 = dp(14.0f);
        float f8 = f7 + fDp2;
        float fDp3 = f5 - dp(86.0f);
        float f9 = f6 + fDp2;
        this.rect.set(f9, f8, f4 - fDp2, fDp3);
        this.fill.setColor(Ui.PANEL);
        canvas.drawRoundRect(this.rect, dp(12.0f), dp(12.0f), this.fill);
        if (card.thumb == null || card.thumb.isRecycled()) {
            drawKindIcon(canvas, card, this.rect);
        } else {
            canvas.save();
            this.path.reset();
            this.path.addRoundRect(this.rect, dp(12.0f), dp(12.0f), Path.Direction.CW);
            canvas.clipPath(this.path);
            float width = card.thumb.getWidth();
            float height = card.thumb.getHeight();
            float fMax = Math.max(this.rect.width() / width, this.rect.height() / height);
            float f10 = (width * fMax) / 2.0f;
            float f11 = (height * fMax) / 2.0f;
            canvas.drawBitmap(card.thumb, (Rect) null, new RectF(this.rect.centerX() - f10, this.rect.centerY() - f11, this.rect.centerX() + f10, this.rect.centerY() + f11), this.bitmapPaint);
            canvas.restore();
            if (card.kind == 2) {
                drawPlayBadge(canvas, this.rect);
            }
        }
        if (!card.badge.isEmpty()) {
            this.badgePaint.setTextSize(sp(11.0f));
            float fMeasureText = this.badgePaint.measureText(card.badge) + dp(16.0f);
            float fDp4 = dp(22.0f);
            this.rect.set(dp(8.0f) + f9, dp(8.0f) + f8, f9 + dp(8.0f) + fMeasureText, f8 + dp(8.0f) + fDp4);
            this.fill.setColor(Ui.ACCENT);
            float f12 = fDp4 / 2.0f;
            canvas.drawRoundRect(this.rect, f12, f12, this.fill);
            this.badgePaint.setColor(Ui.ACCENT_INK);
            Paint.FontMetrics fontMetrics = this.badgePaint.getFontMetrics();
            String str = card.badge;
            float fCenterX = this.rect.centerX();
            float fCenterY = this.rect.centerY();
            float f13 = fontMetrics.ascent + fontMetrics.descent;
            f3 = 2.0f;
            canvas.drawText(str, fCenterX, fCenterY - (f13 / 2.0f), this.badgePaint);
        } else {
            f3 = 2.0f;
        }
        float f14 = f - (fDp2 * f3);
        this.titlePaint.setColor(Ui.TEXT);
        this.titlePaint.setTextSize(sp(17.0f));
        float fDp5 = fDp3 + dp(30.0f);
        String strTrim = card.title;
        for (int i = 0; i < 2 && !strTrim.isEmpty(); i++) {
            int iBreakText = this.titlePaint.breakText(strTrim, true, f14, null);
            if (iBreakText <= 0) {
                break;
            }
            String strSubstring = strTrim.substring(0, iBreakText);
            strTrim = strTrim.substring(iBreakText).trim();
            if (i == 1 && !strTrim.isEmpty()) {
                strSubstring = ellipsize(this.titlePaint, strSubstring + StringUtils.SPACE + strTrim, f14);
                strTrim = "";
            }
            canvas.drawText(strSubstring, f9, fDp5, this.titlePaint);
            fDp5 += sp(21.0f);
        }
        if (!card.subtitle.isEmpty()) {
            this.subPaint.setColor(Ui.DIM);
            this.subPaint.setTextSize(sp(13.0f));
            this.subPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(ellipsize(this.subPaint, card.subtitle, f14), f9, f5 - dp(16.0f), this.subPaint);
        }
    }

    private String ellipsize(Paint paint, String str, float f) {
        if (paint.measureText(str) <= f) {
            return str;
        }
        int iBreakText = paint.breakText(str, true, f - paint.measureText("…"), null);
        return (iBreakText > 0 ? str.substring(0, iBreakText) : "") + "…";
    }

    private void drawPlayBadge(Canvas canvas, RectF rectF) {
        float fDp = dp(26.0f);
        this.fill.setColor(-16777216);
        this.fill.setAlpha(140);
        canvas.drawCircle(rectF.centerX(), rectF.centerY(), fDp, this.fill);
        this.fill.setAlpha(255);
        this.fill.setColor(-1);
        this.path.reset();
        this.path.moveTo(rectF.centerX() - dp(8.0f), rectF.centerY() - dp(12.0f));
        this.path.lineTo(rectF.centerX() - dp(8.0f), rectF.centerY() + dp(12.0f));
        this.path.lineTo(rectF.centerX() + dp(14.0f), rectF.centerY());
        this.path.close();
        canvas.drawPath(this.path, this.fill);
    }

    private void drawKindIcon(Canvas canvas, Card card, RectF rectF) {
        float fCenterX = rectF.centerX();
        float fCenterY = rectF.centerY();
        float fMin = Math.min(rectF.width(), rectF.height()) / 2.0f;
        this.iconPaint.setStyle(Paint.Style.FILL);
        switch (card.kind) {
            case 0:
                float f = 1.5f * fMin;
                float f2 = fMin * 1.05f;
                this.fill.setColor(Ui.PINE);
                this.path.reset();
                float f3 = f / 2.0f;
                float f4 = fCenterX - f3;
                float f5 = f2 / 2.0f;
                float f6 = fCenterY + f5;
                this.path.moveTo(f4, f6);
                float f7 = fCenterY - f5;
                this.path.lineTo(f4, f7);
                float f8 = f * 0.08f;
                this.path.lineTo(fCenterX - f8, f7);
                float f9 = fCenterY - (0.28f * f2);
                this.path.lineTo(f8 + fCenterX, f9);
                float f10 = fCenterX + f3;
                this.path.lineTo(f10, f9);
                this.path.lineTo(f10, f6);
                this.path.close();
                canvas.drawPath(this.path, this.fill);
                this.fill.setColor(Ui.ACCENT);
                this.rect.set(f4, fCenterY - (f2 * 0.12f), f10, f6);
                canvas.drawRoundRect(this.rect, dp(6.0f), dp(6.0f), this.fill);
                break;
            case 1:
                float f11 = 1.45f * fMin;
                float f12 = 1.1f * fMin;
                this.stroke.setColor(Ui.ACCENT);
                this.stroke.setStrokeWidth(dp(3.0f));
                float f13 = f11 / 2.0f;
                float f14 = fCenterX - f13;
                float f15 = f12 / 2.0f;
                float f16 = fCenterY - f15;
                float f17 = f13 + fCenterX;
                float f18 = f15 + fCenterY;
                this.rect.set(f14, f16, f17, f18);
                canvas.drawRoundRect(this.rect, dp(8.0f), dp(8.0f), this.stroke);
                this.fill.setColor(Ui.SIGNAL);
                canvas.drawCircle(fCenterX - (0.24f * f11), fCenterY - (0.2f * f12), fMin * 0.13f, this.fill);
                this.fill.setColor(Ui.PINE);
                this.path.reset();
                this.path.moveTo(f14 + dp(4.0f), f18 - dp(4.0f));
                this.path.lineTo(fCenterX - (f11 * 0.05f), fCenterY - (0.05f * f12));
                this.path.lineTo((0.16f * f11) + fCenterX, (0.18f * f12) + fCenterY);
                this.path.lineTo(fCenterX + (f11 * 0.3f), fCenterY + (f12 * 0.02f));
                this.path.lineTo(f17 - dp(4.0f), f18 - dp(4.0f));
                this.path.close();
                canvas.drawPath(this.path, this.fill);
                break;
            case 2:
                this.fill.setColor(Ui.SURFACE2);
                float f19 = (1.5f * fMin) / 2.0f;
                float f20 = (fMin * 1.05f) / 2.0f;
                this.rect.set(fCenterX - f19, fCenterY - f20, fCenterX + f19, fCenterY + f20);
                canvas.drawRoundRect(this.rect, dp(10.0f), dp(10.0f), this.fill);
                drawPlayBadge(canvas, this.rect);
                break;
            case 3:
                this.fill.setColor(Ui.ACCENT);
                float f21 = 0.42f * fMin;
                float f22 = fCenterY + f21;
                float f23 = 0.24f * fMin;
                canvas.drawCircle(fCenterX - (0.32f * fMin), f22, f23, this.fill);
                float f24 = 0.28f * fMin;
                float f25 = fCenterY + f24;
                canvas.drawCircle(fCenterX + f21, f25, f23, this.fill);
                float f26 = fCenterX - (0.14f * fMin);
                float f27 = fCenterY - (0.62f * fMin);
                this.rect.set(f26, f27, fCenterX - (0.02f * fMin), f22);
                canvas.drawRect(this.rect, this.fill);
                float f28 = (0.6f * fMin) + fCenterX;
                float f29 = fCenterY - (0.76f * fMin);
                float f30 = fCenterX + (fMin * 0.72f);
                this.rect.set(f28, f29, f30, f25);
                canvas.drawRect(this.rect, this.fill);
                this.path.reset();
                this.path.moveTo(f26, f27);
                this.path.lineTo(f30, f29);
                this.path.lineTo(f30, fCenterY - f21);
                this.path.lineTo(f26, fCenterY - f24);
                this.path.close();
                canvas.drawPath(this.path, this.fill);
                break;
            case 4:
            default:
                float f31 = fMin * 1.0f;
                float f32 = fMin * 1.32f;
                float f33 = fMin * 0.3f;
                this.fill.setColor(Ui.SURFACE2);
                this.path.reset();
                float f34 = f31 / 2.0f;
                float f35 = fCenterX - f34;
                float f36 = f32 / 2.0f;
                float f37 = fCenterY - f36;
                this.path.moveTo(f35, f37);
                float f38 = f34 + fCenterX;
                float f39 = f38 - f33;
                this.path.lineTo(f39, f37);
                float f40 = f33 + f37;
                this.path.lineTo(f38, f40);
                float f41 = f36 + fCenterY;
                this.path.lineTo(f38, f41);
                this.path.lineTo(f35, f41);
                this.path.close();
                canvas.drawPath(this.path, this.fill);
                this.fill.setColor(Ui.LINE);
                this.path.reset();
                this.path.moveTo(f39, f37);
                this.path.lineTo(f39, f40);
                this.path.lineTo(f38, f40);
                this.path.close();
                canvas.drawPath(this.path, this.fill);
                this.stroke.setColor(Ui.DIM);
                this.stroke.setStrokeWidth(dp(2.4f));
                for (int i = 0; i < 3; i++) {
                    float fDp = (fCenterY - (f32 * 0.08f)) + (i * dp(15.0f));
                    float f42 = f31 * 0.3f;
                    canvas.drawLine(fCenterX - f42, fDp, fCenterX + f42, fDp, this.stroke);
                }
                break;
            case 5:
                this.fill.setColor(Ui.SURFACE2);
                float f43 = (1.05f * fMin) / 2.0f;
                float f44 = (fMin * 1.3f) / 2.0f;
                float f45 = fCenterY - f44;
                this.rect.set(fCenterX - f43, f45, f43 + fCenterX, fCenterY + f44);
                canvas.drawRoundRect(this.rect, dp(8.0f), dp(8.0f), this.fill);
                this.fill.setColor(Ui.ACCENT);
                for (int i2 = 0; i2 < 5; i2++) {
                    float fDp2 = dp(10.0f) + f45 + (i2 * dp(13.0f));
                    this.rect.set(fCenterX - dp(7.0f), fDp2, dp(7.0f) + fCenterX, dp(7.0f) + fDp2);
                    canvas.drawRect(this.rect, this.fill);
                }
                break;
        }
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        float xVelocity;
        if (this.cards.isEmpty()) {
            return super.onTouchEvent(motionEvent);
        }
        float scaledTouchSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        switch (motionEvent.getActionMasked()) {
            case 0:
                cancelMotion();
                float x = motionEvent.getX();
                this.lastX = x;
                this.downX = x;
                this.downY = motionEvent.getY();
                this.downTime = motionEvent.getEventTime();
                this.dragging = false;
                this.upFired = false;
                this.longFired = false;
                if (this.velocity != null) {
                    this.velocity.recycle();
                }
                this.velocity = VelocityTracker.obtain();
                this.velocity.addMovement(motionEvent);
                postDelayed(this.longPress, ViewConfiguration.getLongPressTimeout());
                return true;
            case 1:
                removeCallbacks(this.longPress);
                if (this.velocity == null) {
                    xVelocity = SkyCycle.ICE_SOLID_C;
                } else {
                    this.velocity.addMovement(motionEvent);
                    this.velocity.computeCurrentVelocity(1000);
                    xVelocity = this.velocity.getXVelocity();
                    this.velocity.recycle();
                    this.velocity = null;
                }
                if (this.upFired || this.longFired) {
                    return true;
                }
                if (!this.dragging && motionEvent.getEventTime() - this.downTime < 400) {
                    int iMax = Math.max(0, Math.min(Math.round(this.position + ((motionEvent.getX() - (getWidth() / 2.0f)) / spacing())), this.cards.size() - 1));
                    if (iMax == focusIndex() && Math.abs(this.position - iMax) < 0.5f) {
                        if (this.listener != null) {
                            this.listener.onOpen(iMax);
                        }
                    } else {
                        snapTo(iMax);
                    }
                    return true;
                }
                float fSpacing = (-xVelocity) / spacing();
                if (Math.abs(fSpacing) > 1.1f) {
                    this.flingVelocity = Math.max(-14.0f, Math.min(14.0f, fSpacing));
                    this.lastFrameMs = System.currentTimeMillis();
                    postOnAnimation(this.flingStep);
                } else {
                    snapTo(Math.round(this.position));
                }
                return true;
            case 2:
                if (this.velocity != null) {
                    this.velocity.addMovement(motionEvent);
                }
                float x2 = motionEvent.getX() - this.downX;
                float y = motionEvent.getY() - this.downY;
                if (!this.dragging && Math.hypot(x2, y) > scaledTouchSlop) {
                    this.dragging = true;
                    removeCallbacks(this.longPress);
                }
                if (this.dragging && !this.upFired) {
                    if (y < (-dp(84.0f)) && Math.abs(y) > Math.abs(x2) * 1.6f) {
                        this.upFired = true;
                        if (this.listener != null) {
                            this.listener.onUpLevel();
                        }
                        return true;
                    }
                    this.position -= (motionEvent.getX() - this.lastX) / spacing();
                    float fMax = Math.max(0, this.cards.size() - 1);
                    if (this.position < -0.35f) {
                        this.position = -0.35f;
                    }
                    float f = fMax + 0.35f;
                    if (this.position > f) {
                        this.position = f;
                    }
                    notifyFocus();
                    invalidate();
                }
                this.lastX = motionEvent.getX();
                return true;
            case 3:
                removeCallbacks(this.longPress);
                if (this.velocity != null) {
                    this.velocity.recycle();
                    this.velocity = null;
                }
                if (!this.upFired) {
                    snapTo(Math.round(this.position));
                }
                return true;
            default:
                return super.onTouchEvent(motionEvent);
        }
    }

    @Override // android.view.View, android.view.KeyEvent.Callback
    public boolean onKeyDown(int i, KeyEvent keyEvent) {
        int iFocusIndex = focusIndex();
        if (iFocusIndex < 0) {
            return super.onKeyDown(i, keyEvent);
        }
        switch (i) {
            case 21:
                focusCard(iFocusIndex - 1);
                return true;
            case 22:
                focusCard(iFocusIndex + 1);
                return true;
            case 23:
            case EACTags.ADDRESS /* 66 */:
                if (this.listener != null) {
                    this.listener.onOpen(iFocusIndex);
                }
                return true;
            default:
                return super.onKeyDown(i, keyEvent);
        }
    }
}
