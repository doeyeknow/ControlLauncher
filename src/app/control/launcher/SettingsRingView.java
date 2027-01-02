/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class SettingsRingView extends View implements RingVolumeKeys.Handler {
    private ValueAnimator animator;
    private float downOffset;
    private long downTime;
    private float downX;
    private float downY;
    private final Paint fill;
    private boolean fingerDown;
    private final Paint glyphPaint;
    private final List<Hit> hits;
    private final List<Item> items;
    private float lastX;
    private float lastY;
    private Listener listener;
    private float offset;
    private final Paint ringPaint;
    private boolean slid;
    private final Paint stroke;
    private final Paint textPaint;
    private int volumeDir;
    private long volumeDownAt;
    private final Handler volumeHandler;
    private final Runnable volumeRepeat;

    public interface Listener {
        void onOpen(Item item, int i);

        void onSelect(Item item, int i);
    }

    @Override // android.view.View
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        RingVolumeKeys.register(this);
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        RingVolumeKeys.unregister(this);
        super.onDetachedFromWindow();
    }

    public static class Item {
        public final Runnable direct;
        public final int glyph;
        public final View header;
        public final String title;

        public Item(String str, int i, View view, Runnable runnable) {
            this.title = str;
            this.glyph = i;
            this.header = view;
            this.direct = runnable;
        }
    }

    private static class Hit {
        float depth;
        int index;
        RectF rect;

        private Hit() {
        }
    }

    public SettingsRingView(Context context) {
        super(context);
        this.items = new ArrayList();
        this.hits = new ArrayList();
        this.fill = new Paint(1);
        this.stroke = new Paint(1);
        this.glyphPaint = new Paint(1);
        this.textPaint = new Paint(1);
        this.ringPaint = new Paint(1);
        this.lastX = -1.0f;
        this.lastY = -1.0f;
        this.volumeHandler = new Handler(Looper.getMainLooper());
        this.volumeRepeat = new Runnable() { // from class: app.control.launcher.SettingsRingView.2
            @Override // java.lang.Runnable
            public void run() {
                long j;
                if (SettingsRingView.this.volumeDir == 0) {
                    return;
                }
                SettingsRingView.this.stepVolume(SettingsRingView.this.volumeDir);
                long jUptimeMillis = SystemClock.uptimeMillis() - SettingsRingView.this.volumeDownAt;
                if (jUptimeMillis < 600) {
                    j = 320;
                } else if (jUptimeMillis < WalkieMode.TEXT_MIN_RTT_MS) {
                    j = 200;
                } else if (jUptimeMillis < CamProxy.ANNOUNCE_INTERVAL_MS) {
                    j = 120;
                } else {
                    j = jUptimeMillis < 3200 ? 70L : 40L;
                }
                SettingsRingView.this.volumeHandler.postDelayed(this, j);
            }
        };
        IconPacks.init(context);
        setClickable(true);
        this.glyphPaint.setStyle(Paint.Style.STROKE);
        this.glyphPaint.setStrokeCap(Paint.Cap.ROUND);
        this.textPaint.setTextAlign(Paint.Align.CENTER);
        this.ringPaint.setStyle(Paint.Style.STROKE);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Item> list) {
        int iSelectedIndex = selectedIndex();
        View view = (iSelectedIndex < 0 || iSelectedIndex >= this.items.size()) ? null : this.items.get(iSelectedIndex).header;
        this.items.clear();
        this.items.addAll(list);
        int i = 0;
        if (view != null) {
            for (int i2 = 0; i2 < this.items.size(); i2++) {
                if (this.items.get(i2).header == view) {
                    i = i2;
                    break;
                }
            }
        }
        this.offset = i;
        notifySelect();
        invalidate();
    }

    public void selectHeader(View view) {
        if (view == null) {
            return;
        }
        for (int i = 0; i < this.items.size(); i++) {
            if (this.items.get(i).header == view) {
                this.offset = i;
                notifySelect();
                invalidate();
                return;
            }
        }
    }

    public int selectedIndex() {
        if (this.items.isEmpty()) {
            return -1;
        }
        int size = this.items.size();
        int iRound = Math.round(this.offset) % size;
        return iRound < 0 ? iRound + size : iRound;
    }

    public Item selectedItem() {
        int iSelectedIndex = selectedIndex();
        if (iSelectedIndex < 0) {
            return null;
        }
        return this.items.get(iSelectedIndex);
    }

    @Override // android.view.View
    protected void onMeasure(int i, int i2) {
        int size = View.MeasureSpec.getSize(i);
        int size2 = View.MeasureSpec.getSize(i2);
        if (size2 <= 0) {
            size2 = Ui.dp(getContext(), 420.0f);
        }
        setMeasuredDimension(size, size2);
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (this.items.isEmpty()) {
            return;
        }
        try {
            drawPlatform(canvas);
        } catch (Throwable th) {
        }
    }

    private void drawPlatform(Canvas canvas) {
        float fCos;
        int iSpectrumColor;
        int iSpectrumColor2;
        float width = getWidth();
        float height = getHeight();
        float fDp = Ui.dp(getContext(), 6.0f);
        float f = height / 2.0f;
        float fMax = Math.max(Ui.dp(getContext(), 52.0f), width - Ui.dp(getContext(), 46.0f));
        float fMin = Math.min(height * 0.44f, Ui.dp(getContext(), 330.0f));
        this.ringPaint.setStyle(Paint.Style.STROKE);
        this.ringPaint.setStrokeWidth(Ui.dp(getContext(), 2.0f));
        this.ringPaint.setColor(Ui.LINE);
        this.ringPaint.setAlpha(WalkieLayout.CHANNEL_RING_MIN_DP);
        float f2 = fDp - fMax;
        float f3 = f - fMin;
        float f4 = fDp + fMax;
        float f5 = f + fMin;
        canvas.drawArc(new RectF(f2, f3, f4, f5), -90.0f, 180.0f, false, this.ringPaint);
        this.ringPaint.setColor(Ui.ACCENT);
        this.ringPaint.setAlpha(110);
        canvas.drawArc(new RectF(f2, f3, f4, f5), -38.0f, 76.0f, false, this.ringPaint);
        this.fill.setStyle(Paint.Style.FILL);
        this.fill.setColor(Ui.ACCENT);
        this.fill.setAlpha(70);
        canvas.drawCircle(f4, f, Ui.dp(getContext(), 40.0f), this.fill);
        int size = this.items.size();
        double d = 6.283185307179586d / ((double) size);
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < size; i++) {
            arrayList.add(Integer.valueOf(i));
        }
        final double dCapture = d; // M2: capture copy; d is reassigned in the draw loop below
        arrayList.sort(new Comparator() { // from class: app.control.launcher.SettingsRingView$$ExternalSyntheticLambda1
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return SettingsRingView.this.lambda$drawPlatform$0(dCapture, (Integer) obj, (Integer) obj2);
            }
        });
        this.hits.clear();
        int iSelectedIndex = selectedIndex();
        float fDp2 = Ui.dp(getContext(), 66.0f);
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            int iIntValue = ((Integer) it.next()).intValue();
            double dAngle = angle(iIntValue, d);
            fMax = fMax;
            float fCos2 = (float) Math.cos(dAngle);
            if (fCos2 >= -0.12f) {
                float fMax2 = Math.max(SkyCycle.ICE_SOLID_C, fCos2);
                float f6 = ((0.45f * fMax2) + 0.55f) * fDp2;
                float f7 = fDp + (fCos2 * fMax);
                float fSin = f + (((float) Math.sin(dAngle)) * fMin);
                float f8 = f6 / 2.0f;
                float f9 = fDp2;
                double d2 = d;
                float f10 = fDp;
                RectF rectF = new RectF(f7 - f8, fSin - f8, f7 + f8, fSin + f8);
                Hit hit = new Hit();
                hit.rect = rectF;
                hit.index = iIntValue;
                hit.depth = fCos2;
                this.hits.add(hit);
                int i2 = (int) ((fMax2 * 185.0f) + 70.0f);
                boolean z = iIntValue == iSelectedIndex || (this.fingerDown && hit.rect.contains(this.lastX, this.lastY));
                double dUptimeMillis = (SystemClock.uptimeMillis() % 1600) / 1600.0d;
                if (z) {
                    fCos = (float) (0.5d - (Math.cos((dUptimeMillis * 3.141592653589793d) * 2.0d) * 0.5d));
                } else {
                    fCos = SkyCycle.ICE_SOLID_C;
                }
                if (z) {
                    f6 *= (0.08f * fCos) + 1.16f;
                    if (IconPacks.spectrumEnabled()) {
                        iSpectrumColor2 = IconPacks.spectrumColor(iIntValue, this.items.size());
                    } else {
                        iSpectrumColor2 = Ui.ACCENT;
                    }
                    int i3 = 3;
                    for (int i4 = 1; i3 >= i4; i4 = 1) {
                        this.fill.setStyle(Paint.Style.FILL);
                        this.fill.setColor(iSpectrumColor2);
                        float f11 = i3;
                        this.fill.setAlpha((int) (((44.0f * fCos) + 26.0f) / f11));
                        canvas.drawCircle(f7, fSin, ((f11 * 0.13f) + 0.56f + (0.05f * fCos)) * f6, this.fill);
                        i3--;
                    }
                    this.stroke.setStyle(Paint.Style.STROKE);
                    this.stroke.setColor(iSpectrumColor2);
                    this.stroke.setAlpha((int) ((110.0f * fCos) + 120.0f));
                    this.stroke.setStrokeWidth(Ui.dp(getContext(), (1.6f * fCos) + 2.0f));
                    canvas.drawCircle(f7, fSin, f6 * ((fCos * 0.03f) + 0.54f), this.stroke);
                    postInvalidateDelayed(33L);
                }
                this.fill.setStyle(Paint.Style.FILL);
                this.fill.setColor(Ui.ACCENT);
                this.fill.setAlpha(z ? 90 : 30);
                canvas.drawCircle(f7, (0.1f * f6) + fSin, 0.52f * f6, this.fill);
                this.fill.setColor((!z || IconPacks.spectrumEnabled()) ? Ui.SURFACE : Ui.ACCENT);
                this.fill.setAlpha(i2);
                float f12 = f6 / 2.0f;
                canvas.drawCircle(f7, fSin, f12, this.fill);
                this.stroke.setStyle(Paint.Style.STROKE);
                this.stroke.setStrokeWidth(z ? Ui.dp(getContext(), 2.2f) : Ui.dp(getContext(), 1.2f));
                Paint paint = this.stroke;
                if (IconPacks.spectrumEnabled()) {
                    iSpectrumColor = IconPacks.spectrumColor(iIntValue, this.items.size());
                } else {
                    iSpectrumColor = z ? Ui.ACCENT : Ui.LINE;
                }
                paint.setColor(iSpectrumColor);
                this.stroke.setAlpha(i2);
                canvas.drawCircle(f7, fSin, f12, this.stroke);
                this.glyphPaint.setColor(z ? Ui.ACCENT_INK : Ui.TEXT);
                this.glyphPaint.setAlpha(i2);
                this.glyphPaint.setStrokeWidth(Math.max(1.4f, 0.07f * f6));
                PageGlyphs.draw(canvas, this.items.get(iIntValue).glyph, f7, fSin, f6 * 0.58f, this.glyphPaint, iIntValue, this.items.size());
                fDp2 = f9;
                iSelectedIndex = iSelectedIndex;
                d = d2;
                fDp = f10;
            }
        }
        Item itemSelectedItem = selectedItem();
        if (itemSelectedItem != null) {
            this.textPaint.setColor(Ui.TEXT);
            this.textPaint.setAlpha(235);
            this.textPaint.setTextSize(Ui.dp(getContext(), 11.0f));
            this.textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText(itemSelectedItem.title, f4, f + Ui.dp(getContext(), 52.0f), this.textPaint);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$drawPlatform$0(double d, Integer num, Integer num2) {
        return Float.compare(depth(num.intValue(), d), depth(num2.intValue(), d));
    }

    private double angle(int i, double d) {
        double d2 = ((double) (i - this.offset)) * d;
        while (d2 > 3.141592653589793d) {
            d2 -= 6.283185307179586d;
        }
        while (d2 < -3.141592653589793d) {
            d2 += 6.283185307179586d;
        }
        return d2;
    }

    private float depth(int i, double d) {
        return (float) Math.cos(angle(i, d));
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (motionEvent.getActionMasked()
                        == MotionEvent.ACTION_DOWN
                || motionEvent.getActionMasked()
                        == MotionEvent.ACTION_UP) {
            RingZoom.resetPressureTouch373(
                    this, "settings-ring");
        }
        if (this.items.isEmpty()) {
            return super.onTouchEvent(motionEvent);
        }
        switch (motionEvent.getActionMasked()) {
            case 0:
                if (this.animator != null) {
                    this.animator.cancel();
                }
                this.fingerDown = true;
                this.lastX = motionEvent.getX();
                this.lastY = motionEvent.getY();
                this.downX = motionEvent.getX();
                this.downY = motionEvent.getY();
                this.downOffset = this.offset;
                this.downTime = motionEvent.getEventTime();
                this.slid = false;
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return true;
            case 1:
                this.fingerDown = false;
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                if (!this.slid) {
                    int iHitIndex = hitIndex(motionEvent.getX(), motionEvent.getY());
                    if (iHitIndex >= 0 && iHitIndex != selectedIndex()) {
                        this.slid = true;
                        animateTo(iHitIndex, true);
                        return true;
                    }
                    animateTo(selectedIndex(), false);
                    return true;
                }
                animateTo(selectedIndex(), true);
                return true;
            case 2:
                this.lastX = motionEvent.getX();
                this.lastY = motionEvent.getY();
                float fDp = Ui.dp(getContext(), 64.0f);
                float y = motionEvent.getY() - this.downY;
                if (Math.abs(y) > Ui.dp(getContext(), 8.0f)) {
                    this.slid = true;
                }
                this.offset = this.downOffset - (y / fDp);
                notifySelect();
                invalidate();
                return true;
            case 3:
                this.fingerDown = false;
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                animateTo(selectedIndex(), this.slid);
                return true;
            default:
                return super.onTouchEvent(motionEvent);
        }
    }

    private int hitIndex(float f, float f2) {
        int i = -1;
        float f3 = -2.0f;
        for (Hit hit : this.hits) {
            if (hit.rect.contains(f, f2) && hit.depth > f3) {
                i = hit.index;
                f3 = hit.depth;
            }
        }
        return i;
    }

    public void animateTo(int i) {
        animateTo(i, false);
    }

    public void animateTo(int i, final boolean z) {
        if (this.items.isEmpty() || i < 0) {
            return;
        }
        int size = this.items.size();
        int iSelectedIndex = i - selectedIndex();
        if (iSelectedIndex > size / 2) {
            iSelectedIndex -= size;
        }
        if (iSelectedIndex < (-size) / 2) {
            iSelectedIndex += size;
        }
        float f = this.offset + iSelectedIndex;
        if (this.animator != null) {
            this.animator.cancel();
        }
        if (PowerSaver.isActive(getContext())) {
            this.offset = f;
            this.offset = selectedIndex();
            notifySelect();
            invalidate();
            if (z) {
                openSelected();
                return;
            }
            return;
        }
        this.animator = ValueAnimator.ofFloat(this.offset, f);
        this.animator.setDuration(240L);
        this.animator.setInterpolator(new DecelerateInterpolator());
        this.animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: app.control.launcher.SettingsRingView$$ExternalSyntheticLambda0
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                SettingsRingView.this.lambda$animateTo$1(valueAnimator);
            }
        });
        this.animator.addListener(new AnimatorListenerAdapter() { // from class: app.control.launcher.SettingsRingView.1
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                SettingsRingView.this.offset = SettingsRingView.this.selectedIndex();
                SettingsRingView.this.notifySelect();
                SettingsRingView.this.invalidate();
                if (z) {
                    SettingsRingView.this.openSelected();
                }
            }
        });
        this.animator.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$animateTo$1(ValueAnimator valueAnimator) {
        this.offset = ((Float) valueAnimator.getAnimatedValue()).floatValue();
        notifySelect();
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stepVolume(int i) {
        if (this.items.isEmpty()) {
            return;
        }
        int size = this.items.size();
        animateTo((((selectedIndex() + i) % size) + size) % size, true);
    }

    @Override // app.control.launcher.RingVolumeKeys.Handler
    public boolean handleVolumeKey(int i, int i2, int i3) {
        int i4;
        if (getVisibility() != 0 || !Prefs.get(getContext()).getBoolean(Prefs.KEY_VOLUME_RING_ON, true)) {
            return false;
        }
        if (i == 24) {
            i4 = 1;
        } else {
            i4 = i == 25 ? -1 : 0;
        }
        if (i4 == 0) {
            return false;
        }
        if (i2 == 0) {
            if (i3 == 0 || this.volumeDir != i4) {
                this.volumeDir = i4;
                this.volumeDownAt = SystemClock.uptimeMillis();
                stepVolume(i4);
                this.volumeHandler.removeCallbacks(this.volumeRepeat);
                this.volumeHandler.postDelayed(this.volumeRepeat, 420L);
            }
            return true;
        }
        if (i2 == 1 && this.volumeDir == i4) {
            this.volumeDir = 0;
            this.volumeHandler.removeCallbacks(this.volumeRepeat);
        }
        return true;
    }

    public void openSelected() {
        Item itemSelectedItem = selectedItem();
        if (itemSelectedItem != null && this.listener != null) {
            this.listener.onOpen(itemSelectedItem, selectedIndex());
        }
    }

    @Override // android.view.View
    public boolean performClick() {
        super.performClick();
        openSelected();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifySelect() {
        Item itemSelectedItem = selectedItem();
        if (itemSelectedItem != null) {
            setContentDescription(itemSelectedItem.title);
            if (this.listener != null) {
                this.listener.onSelect(itemSelectedItem, selectedIndex());
            }
        }
    }
}
