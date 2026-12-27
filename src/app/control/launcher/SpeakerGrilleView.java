/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

public class SpeakerGrilleView extends View {
    private static final int COLUMNS = 3;
    private static final int ROWS = 5;
    private final Paint paint;

    public SpeakerGrilleView(Context context) {
        super(context);
        this.paint = new Paint(1);
        setImportantForAccessibility(2);
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float fDp = Ui.dp(getContext(), 5.0f);
        float fDp2 = Ui.dp(getContext(), 14.0f);
        float fDp3 = Ui.dp(getContext(), 9.0f);
        float fDp4 = Ui.dp(getContext(), 28.0f);
        float f = ((width - (fDp4 * 2.0f)) - (fDp2 * 2.0f)) / 3.0f;
        if (f <= SkyCycle.ICE_SOLID_C) {
            return;
        }
        float f2 = (height - ((5.0f * fDp) + (4.0f * fDp3))) / 2.0f;
        this.paint.setColor(Ui.PANEL);
        this.paint.setStyle(Paint.Style.FILL);
        float f3 = fDp / 2.0f;
        for (int i = 0; i < 5; i++) {
            float f4 = f2 + (i * (fDp + fDp3));
            for (int i2 = 0; i2 < 3; i2++) {
                float f5 = fDp4 + (i2 * (f + fDp2));
                canvas.drawRoundRect(f5, f4, f5 + f, f4 + fDp, f3, f3, this.paint);
            }
        }
    }
}
