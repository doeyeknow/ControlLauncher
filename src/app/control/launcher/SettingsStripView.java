/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

public class SettingsStripView extends View {
    private int candidate;
    private final Paint fill;
    private final Paint glyphPaint;
    private final List<SettingsRingView.Item> items;
    private long lastTapAt;
    private int lastTapIndex;
    private Listener listener;
    private int selected;
    private final Paint stroke;
    private final Paint textPaint;

    public interface Listener {
        void onOpen(int i);

        void onSelect(int i);
    }

    public SettingsStripView(Context context) {
        super(context);
        this.items = new ArrayList();
        this.fill = new Paint(1);
        this.stroke = new Paint(1);
        this.glyphPaint = new Paint(1);
        this.textPaint = new Paint(1);
        this.selected = 0;
        this.candidate = -1;
        this.lastTapIndex = -1;
        IconPacks.init(context);
        setClickable(true);
        this.glyphPaint.setStyle(Paint.Style.STROKE);
        this.glyphPaint.setStrokeCap(Paint.Cap.ROUND);
        this.textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<SettingsRingView.Item> list) {
        this.items.clear();
        if (list != null) {
            this.items.addAll(list);
        }
        if (this.selected >= this.items.size()) {
            this.selected = 0;
        }
        invalidate();
    }

    public void setSelected(int i) {
        if (i == this.selected) {
            return;
        }
        this.selected = i;
        invalidate();
    }

    @Override // android.view.View
    protected void onMeasure(int i, int i2) {
        setMeasuredDimension(View.MeasureSpec.getSize(i), Ui.dp(getContext(), 48.0f));
    }

    private int indexForX(float f) {
        if (this.items.isEmpty() || getWidth() <= 0) {
            return -1;
        }
        int width = (int) ((f / getWidth()) * this.items.size());
        if (width < 0) {
            width = 0;
        }
        return width >= this.items.size() ? this.items.size() - 1 : width;
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (this.items.isEmpty()) {
            return;
        }
        try {
            drawStrip(canvas);
        } catch (Throwable th) {
        }
    }

    private void drawStrip(Canvas canvas) {
        float f;
        String str;
        float width = getWidth();
        float height = getHeight();
        RectF rectF = new RectF(Ui.dp(getContext(), 8.0f), SkyCycle.ICE_SOLID_C, width - Ui.dp(getContext(), 8.0f), height);
        this.fill.setStyle(Paint.Style.FILL);
        this.fill.setColor(Ui.SURFACE);
        this.fill.setAlpha(150);
        float f2 = height / 2.0f;
        canvas.drawRoundRect(rectF, f2, f2, this.fill);
        this.stroke.setStyle(Paint.Style.STROKE);
        this.stroke.setColor(Ui.LINE);
        int i = 200;
        this.stroke.setAlpha(200);
        this.stroke.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        canvas.drawRoundRect(rectF, f2, f2, this.stroke);
        int size = this.items.size();
        float fWidth = rectF.width() / size;
        int i2 = 0;
        while (i2 < size) {
            float f3 = rectF.left + ((i2 + 0.5f) * fWidth);
            boolean z = i2 == this.selected;
            boolean z2 = i2 == this.candidate;
            Context context = getContext();
            if (z2) {
                f = 30.0f;
            } else {
                f = z ? 26.0f : 15.0f;
            }
            float fDp = Ui.dp(context, f);
            float fDp2 = Ui.dp(getContext(), (z2 || z) ? 17.0f : 15.0f);
            if (z || z2) {
                this.fill.setColor(IconPacks.spectrumEnabled() ? Ui.SURFACE : Ui.ACCENT);
                this.fill.setAlpha(z2 ? 255 : i);
                canvas.drawCircle(f3, fDp2, 0.72f * fDp, this.fill);
            }
            this.glyphPaint.setColor((z || z2) ? Ui.ACCENT_INK : Ui.TEXT);
            this.glyphPaint.setAlpha(255);
            this.glyphPaint.setStrokeWidth(Math.max(1.4f, 0.09f * fDp));
            int i3 = i2;
            PageGlyphs.draw(canvas, this.items.get(i2).glyph, f3, fDp2, fDp * 0.82f, this.glyphPaint, i2, size);
            this.textPaint.setTextSize(Ui.dp(getContext(), (z2 || z) ? 9.5f : 7.5f));
            this.textPaint.setColor((z || z2) ? Ui.ACCENT : Ui.DIM);
            this.textPaint.setAlpha(255);
            if (this.items.get(i3).title != null) {
                str = this.items.get(i3).title;
            } else {
                str = "";
            }
            if (str.length() > 9) {
                str = str.substring(0, 8) + "…";
            }
            canvas.drawText(str, f3, height - Ui.dp(getContext(), 5.0f), this.textPaint);
            i2 = i3 + 1;
            i = 200;
        }
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (this.items.isEmpty()) {
            return super.onTouchEvent(motionEvent);
        }
        switch (motionEvent.getActionMasked()) {
            case 0:
                this.candidate = indexForX(motionEvent.getX());
                invalidate();
                return true;
            case 1:
                int iIndexForX = indexForX(motionEvent.getX());
                this.candidate = -1;
                if (iIndexForX >= 0) {
                    long eventTime = motionEvent.getEventTime();
                    boolean z = iIndexForX == this.lastTapIndex && eventTime - this.lastTapAt < 400;
                    this.lastTapIndex = iIndexForX;
                    this.lastTapAt = eventTime;
                    this.selected = iIndexForX;
                    invalidate();
                    if (this.listener != null) {
                        if (z) {
                            this.listener.onOpen(iIndexForX);
                        } else {
                            this.listener.onSelect(iIndexForX);
                        }
                    }
                } else {
                    invalidate();
                }
                return true;
            case 2:
                this.candidate = indexForX(motionEvent.getX());
                invalidate();
                return true;
            case 3:
                this.candidate = -1;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(motionEvent);
        }
    }
}
