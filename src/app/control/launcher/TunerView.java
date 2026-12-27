/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

public class TunerView extends View {
    private static final long ANIM_MS = 140;
    private double animFrom;
    private long animStart;
    private double animTo;
    private final Handler animator;
    private int current;
    private float downX;
    private float downY;
    private boolean dragging;
    private int lastTickChannel;
    private OnTuneListener listener;
    private boolean moved;
    private double offsetItems;
    private final Paint paint;
    private double startOffset;

    public interface OnTuneListener {
        void onPreview(int i);

        void onSettled(int i);
    }

    public TunerView(Context context) {
        super(context);
        this.paint = new Paint(1);
        this.animator = new Handler();
        init();
    }

    public TunerView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.paint = new Paint(1);
        this.animator = new Handler();
        init();
    }

    private void init() {
        this.current = 1;
        this.offsetItems = 0.0d;
        this.lastTickChannel = 1;
        setContentDescription("Channel ring. Slide horizontally to tune.");
    }

    public void setOnTuneListener(OnTuneListener onTuneListener) {
        this.listener = onTuneListener;
    }

    public int getChannel() {
        return this.current;
    }

    public void tuneTo(int i, boolean z) {
        int iClamp = clamp(i);
        double dNearestEquivalent = nearestEquivalent(iClamp - 1, this.offsetItems);
        if (z) {
            startGlide(dNearestEquivalent);
        } else {
            this.animator.removeCallbacksAndMessages(null);
            this.offsetItems = dNearestEquivalent;
            invalidate();
        }
        if (iClamp != this.current) {
            this.current = iClamp;
            if (this.listener != null) {
                this.listener.onPreview(iClamp);
                this.listener.onSettled(iClamp);
            }
        }
    }

    private int clamp(int i) {
        return Math.max(1, Math.min(50, i));
    }

    private int wrapIndex(int i) {
        int i2 = i % 50;
        return i2 < 0 ? i2 + 50 : i2;
    }

    private int nearestChannel() {
        return wrapIndex((int) Math.round(this.offsetItems)) + 1;
    }

    private double nearestEquivalent(int i, double d) {
        double d2 = i;
        return d2 + (Math.round((d - d2) / 50.0d) * 50.0d);
    }

    private float hiddenSliderHeight() {
        return Math.min(Ui.dp(getContext(), 36.0f), getHeight() * 0.18f);
    }

    private float ringAreaHeight() {
        return Math.max(1.0f, getHeight() - hiddenSliderHeight());
    }

    private float centerX() {
        return getWidth() / 2.0f;
    }

    private float centerY() {
        return ringAreaHeight() / 2.0f;
    }

    private float ringRx() {
        return Math.max(Ui.dp(getContext(), 40.0f), Math.min(getWidth() * 0.34f, Ui.dp(getContext(), 132.0f)));
    }

    private float ringRy() {
        return Math.max(Ui.dp(getContext(), 52.0f), Math.min(ringAreaHeight() * 0.38f, Ui.dp(getContext(), 190.0f)));
    }

    private double angleFor(int i) {
        double d = (((double) i) - this.offsetItems) * 0.12566370614359174d;
        while (d > 3.141592653589793d) {
            d -= 6.283185307179586d;
        }
        while (d < -3.141592653589793d) {
            d += 6.283185307179586d;
        }
        return d;
    }

    private float puckX(int i) {
        return centerX() + (((float) Math.cos(angleFor(i))) * ringRx());
    }

    private float puckY(int i) {
        return centerY() + (((float) Math.sin(angleFor(i))) * ringRy());
    }

    private float puckSize(int i) {
        return Ui.dp(getContext(), 38.0f) * ((((((float) Math.cos(angleFor(i))) + 1.0f) / 2.0f) * 0.48f) + 0.52f);
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        float fMax;
        boolean z;
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float fCenterX = centerX();
        float fCenterY = centerY();
        float fRingRx = ringRx();
        float fRingRy = ringRy();
        this.paint.setStyle(Paint.Style.STROKE);
        this.paint.setColor(Ui.LINE);
        this.paint.setAlpha(90);
        float f = 1.0f;
        boolean z2 = true;
        this.paint.setStrokeWidth(Math.max(1, Ui.dp(getContext(), 1.0f)));
        canvas.drawOval(fCenterX - fRingRx, fCenterY - fRingRy, fCenterX + fRingRx, fCenterY + fRingRy, this.paint);
        int i = 50;
        Integer[] numArr = new Integer[50];
        for (int i2 = 0; i2 < 50; i2++) {
            numArr[i2] = Integer.valueOf(i2);
        }
        Arrays.sort(numArr, new Comparator() { // from class: app.control.launcher.TunerView$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return TunerView.this.lambda$onDraw$0((Integer) obj, (Integer) obj2);
            }
        });
        int iNearestChannel = nearestChannel() - 1;
        int i3 = 0;
        while (i3 < i) {
            int iIntValue = numArr[i3].intValue();
            int i4 = iIntValue + 1;
            float fCos = (((float) Math.cos(angleFor(iIntValue))) + f) / 2.0f;
            float fPuckSize = puckSize(iIntValue);
            float fPuckX = puckX(iIntValue);
            float fPuckY = puckY(iIntValue);
            boolean z3 = iIntValue == iNearestChannel ? z2 : false;
            int i5 = (int) ((fCos * 185.0f) + 70.0f);
            this.paint.setStyle(Paint.Style.FILL);
            this.paint.setColor(z3 ? Ui.ACCENT : Ui.SURFACE);
            this.paint.setAlpha(z3 ? 245 : i5);
            float f2 = fPuckSize / 2.0f;
            canvas.drawCircle(fPuckX, fPuckY, f2, this.paint);
            this.paint.setStyle(Paint.Style.STROKE);
            this.paint.setColor(z3 ? Ui.ACCENT : Ui.LINE);
            this.paint.setAlpha(i5);
            Paint paint = this.paint;
            if (z3) {
                fMax = Ui.dp(getContext(), 2.0f);
            } else {
                fMax = Math.max(1, Ui.dp(getContext(), 1.0f));
            }
            paint.setStrokeWidth(fMax);
            canvas.drawCircle(fPuckX, fPuckY, f2, this.paint);
            int i6 = iIntValue - iNearestChannel;
            int iMin = Math.min(Math.abs(i6), 50 - Math.abs(i6));
            if (z3 || i4 % 5 == 0) {
                z = true;
            } else {
                z = true;
                if (i4 == 1 || iMin <= 3) {
                }
                i3++;
                z2 = z;
                i = 50;
                f = 1.0f;
            }
            this.paint.setStyle(Paint.Style.FILL);
            this.paint.setColor(z3 ? Ui.ACCENT_INK : Ui.TEXT);
            Paint paint2 = this.paint;
            if (z3) {
                i5 = 255;
            }
            paint2.setAlpha(i5);
            this.paint.setTextAlign(Paint.Align.CENTER);
            this.paint.setTextSize(0.42f * fPuckSize);
            this.paint.setFakeBoldText(z3);
            canvas.drawText(String.valueOf(i4), fPuckX, fPuckY + (fPuckSize * 0.15f), this.paint);
            this.paint.setFakeBoldText(false);
            i3++;
            z2 = z;
            i = 50;
            f = 1.0f;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$onDraw$0(Integer num, Integer num2) {
        return Float.compare((float) Math.cos(angleFor(num.intValue())), (float) Math.cos(angleFor(num2.intValue())));
    }

    private int hitChannel(float f, float f2) {
        int i = -1;
        float f3 = -2.0f;
        for (int i2 = 0; i2 < 50; i2++) {
            float fPuckX = f - puckX(i2);
            float fPuckY = f2 - puckY(i2);
            float fMax = Math.max(puckSize(i2) / 2.0f, Ui.dp(getContext(), 18.0f));
            if ((fPuckX * fPuckX) + (fPuckY * fPuckY) <= fMax * fMax) {
                float fCos = (float) Math.cos(angleFor(i2));
                if (fCos > f3) {
                    i = i2 + 1;
                    f3 = fCos;
                }
            }
        }
        return i;
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        int iHitChannel;
        switch (motionEvent.getAction()) {
            case 0:
                this.animator.removeCallbacksAndMessages(null);
                this.dragging = true;
                this.moved = false;
                this.downX = motionEvent.getX();
                this.downY = motionEvent.getY();
                this.startOffset = this.offsetItems;
                this.lastTickChannel = nearestChannel();
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case 1:
            case 3:
                this.dragging = false;
                if (!this.moved && (iHitChannel = hitChannel(motionEvent.getX(), motionEvent.getY())) > 0) {
                    tuneTo(iHitChannel, true);
                    return true;
                }
                double dRound = Math.round(this.offsetItems);
                startGlide(dRound);
                int iWrapIndex = wrapIndex((int) dRound) + 1;
                if (iWrapIndex != this.current) {
                    this.current = iWrapIndex;
                    if (this.listener != null) {
                        this.listener.onSettled(iWrapIndex);
                    }
                }
                return true;
            case 2:
                if (!this.dragging) {
                    return true;
                }
                float x = motionEvent.getX() - this.downX;
                if (Math.abs(x) > Ui.dp(getContext(), 6.0f) || Math.abs(motionEvent.getY() - this.downY) > Ui.dp(getContext(), 6.0f)) {
                    this.moved = true;
                }
                this.offsetItems = this.startOffset + ((double) (x / Ui.dp(getContext(), 28.0f)));
                int iNearestChannel = nearestChannel();
                if (iNearestChannel != this.lastTickChannel) {
                    this.lastTickChannel = iNearestChannel;
                    tick();
                    if (this.listener != null) {
                        this.listener.onPreview(iNearestChannel);
                    }
                }
                invalidate();
                return true;
            default:
                return super.onTouchEvent(motionEvent);
        }
    }

    private void startGlide(double d) {
        this.animFrom = this.offsetItems;
        this.animTo = d;
        this.animStart = System.currentTimeMillis();
        this.animator.removeCallbacksAndMessages(null);
        this.animator.post(new Runnable() { // from class: app.control.launcher.TunerView.1
            @Override // java.lang.Runnable
            public void run() {
                float fMin = Math.min(1.0f, (System.currentTimeMillis() - TunerView.this.animStart) / 140.0f);
                float f = 1.0f - fMin;
                TunerView.this.offsetItems = TunerView.this.animFrom + ((TunerView.this.animTo - TunerView.this.animFrom) * ((double) (1.0f - (f * f))));
                TunerView.this.invalidate();
                if (fMin < 1.0f) {
                    TunerView.this.animator.postDelayed(this, 16L);
                }
            }
        });
    }

    private void tick() {
        Vibrator vibrator;
        try {
            Context context = getContext();
            if (RingZoom.hapticsEnabled(context) && (vibrator = (Vibrator) context.getSystemService("vibrator")) != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(12L, 60));
            }
        } catch (Exception e) {
        }
    }

    public static double frequencyMHz(int i) {
        if (i >= 1 && i <= 7) {
            return (((double) (i - 1)) * 0.025d) + 462.5625d;
        }
        if (i < 8 || i > 14) {
            return (i < 15 || i > 22) ? (((double) (i - 23)) * 0.025d) + 462.75d : (((double) (i - 15)) * 0.025d) + 462.55d;
        }
        return (((double) (i - 8)) * 0.025d) + 467.5625d;
    }

    public static String frequencyText(int i) {
        return String.format(Locale.US, "%.4f MHz", Double.valueOf(frequencyMHz(i)));
    }
}
