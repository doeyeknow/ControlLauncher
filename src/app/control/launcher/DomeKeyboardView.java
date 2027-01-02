/* M1 provenance: exact-patch-java. Verbatim from patches/src/DomeKeyboardView.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;

/**
 * Dome keyboard surface (3.217). Draws a shaded
 * hemisphere on solid black with the keys laid
 * over its curved surface (see DomeKeyboard for
 * the projection), latitude/longitude wireframe,
 * an apex highlight, and a press-preview bubble.
 * Used by the IME service and by the in-app
 * setup/test screen, so Control's own search and
 * message reply get the same dome once it is
 * the chosen keyboard.
 *
 * No haptics (Tim: haptic feedback disabled).
 */
public final class DomeKeyboardView extends View
        implements SensorEventListener {

    public interface Listener {
        void onChar(char ch);

        void onAction(int action);

        void onText(String text);
    }

    private Listener listener;
    private int layer = DomeKeyboard.LAYER_ALPHA;
    private int shift = DomeKeyboard.SHIFT_OFF;
    private long lastShiftTap;
    private List<DomeKeyboard.Key> keys;
    private DomeKeyboard.Key pressed;
    // 3.224 (Tim): keyboard button shape
    // follows theme icon shape; refreshed
    // once per onDraw.
    private int themeShape;
    private final Path shapePath = new Path();
    private final RectF shapeRect = new RectF();
    private final Handler handler =
            new Handler(Looper.getMainLooper());
    private Runnable repeatDelete;
    private String enterLabel = "⏎";
    private final StringBuilder swipePath395 = new StringBuilder();
    private DomeKeyboard.Key swipeStart395;
    private float swipeDownX395, swipeDownY395;

    // Revolutionary input (3.217): tilt hover,
    // pull closer presses, push away deletes,
    // deeper pull shifts, predicted letters
    // rise/grow, completion word at the peak.
    private SensorManager sensors;
    private boolean sensorBaseSet;
    private float basePitch;
    private float baseRoll;
    private float basePressure = -1f;
    private float smoothPressure = -1f;
    private int hoverIndex = -1;
    private boolean hoverPeak;
    private int depthState;
    private long depthSince;
    // 3.221: pull thresholds in hPa. 0.028 was
    // ~23cm of raise -- Tim: "keyboard isn't
    // selecting letters when I pull closer".
    // 0.008 hPa ~= 6-7cm. Baseline drift-tracks
    // while idle so weather/hand drift can't
    // pin depthState away from rearm.
    static final float PRESS_HPA =
            DomeKeyboard.PRESS_HPA;
    static final float DEEP_HPA =
            DomeKeyboard.DEEP_HPA;
    static final float REARM_HPA =
            DomeKeyboard.REARM_HPA;
    private final DomeKeyboard.DepthSelector
            depthSelector =
            new DomeKeyboard.DepthSelector();
    private final DomeKeyboard.VelocityGesture
            velocityGesture =
            new DomeKeyboard.VelocityGesture();
    private String lastAction = "-";
    private int selectCount;
    // 3.227 false-trigger guard state.
    private long armedAtMs;
    private long lastSelectMs;
    private long proxNearSinceMs;
    private float lastDelta;
    private boolean hasBarometer;
    private float proxCm = -1f;
    private boolean proxNear;
    private final StringBuilder wordBuf =
            new StringBuilder();
    private String peakWord;
    private java.util.List<String> peakWords =
            new java.util.ArrayList<>();
    private int hoverWord;
    // 3.223: tappable suggestion pills,
    // rects recorded at draw time.
    private final java.util.List<RectF>
            pillRects = new java.util.ArrayList<>();
    private java.util.Set<Character> predicted =
            new java.util.HashSet<>();

    private final Paint paint = new Paint(
            Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG);

    public DomeKeyboardView(Context context) {
        super(context);
        setBackgroundColor(Color.TRANSPARENT);
        relayout();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setEnterLabel(String label) {
        enterLabel = label == null
                || label.isEmpty() ? "⏎" : label;
        invalidate();
    }

    private void relayout() {
        keys = DomeKeyboard.layout(layer,
                DomeKeyboard.isShifted(shift));
        if (hoverIndex < 0
                || hoverIndex >= keys.size()) {
            hoverIndex = defaultHover();
        }
        invalidate();
    }

    private int defaultHover() {
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i).ch == 'g'
                    || keys.get(i).ch == 'G') {
                return i;
            }
        }
        return keys.isEmpty() ? -1 : 0;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        if (w <= 0) {
            w = getResources().getDisplayMetrics()
                    .widthPixels;
        }
        float density = getResources()
                .getDisplayMetrics().density;
        int pct = 100;
        try {
            pct = Prefs.get(getContext()).getInt(
                    "keyboard_height_pct", 100);
        } catch (Throwable ignored) {}
        pct = Math.max(60, Math.min(140, pct));
        int h = (int) (Math.min(w * 0.82f,
                360 * density) * pct / 100f);
        setMeasuredDimension(w, h);
    }

    // Normalized dome coords -> pixels.
    private float px(float x) {
        return getWidth() / 2f
                + x * getWidth() * 0.52f;
    }

    private float py(float y) {
        return getHeight() * 0.03f
                + y * getHeight() * 0.94f;
    }

    private RectF keyRect(DomeKeyboard.Key k) {
        float cx = px(k.x);
        float cy = py(k.y);
        float w = k.w * getWidth() * 0.52f;
        float h = k.h * getHeight();
        return new RectF(cx - w / 2, cy - h / 2,
                cx + w / 2, cy + h / 2);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        // 3.395 keyboard-frosted-themed-3.395:
        // frosted translucent theme background
        // over the app, only while typing;
        // colors follow Control theme/icon
        // pack live (refresh each draw).
        Ui.refreshTheme(getContext());
        if (Modules.isEnabled(getContext(),
                Modules.KEYBOARD_MODERN)) {
            int frost = 65;
            try {
                frost = Prefs.get(getContext()).getInt(
                        "keyboard_frost_pct", 65);
            } catch (Throwable ignored) {}
            int alpha = 60 + Math.max(0, Math.min(100, frost)) * 195 / 100;
            int bg = Ui.BG;
            canvas.drawColor(Color.argb(alpha,
                    Color.red(bg), Color.green(bg), Color.blue(bg)));
            // frost sheen
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    Color.argb(70, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
        } else {
            canvas.drawColor(Color.BLACK);
        }
        themeShape = ThemeShape.current(
                getContext());

        // Dome body: radial shading, lit from
        // upper centre, rim falling to black.
        Path dome = new Path();
        dome.moveTo(px(-1.02f), py(1.02f));
        for (int i = 0; i <= 40; i++) {
            double lam = -82 + 164.0 * i / 40;
            double[] p = DomeKeyboard.project(
                    116, lam);
            dome.lineTo(px((float) p[0]),
                    py((float) p[1]));
        }
        for (int i = 40; i >= 0; i--) {
            double phi = 116.0 * i / 40;
            double[] p = DomeKeyboard.project(
                    phi, 82);
            dome.lineTo(px((float) p[0]),
                    py((float) p[1]));
        }
        for (int i = 0; i <= 40; i++) {
            double phi = 116.0 * i / 40;
            double[] p = DomeKeyboard.project(
                    phi, -82);
            dome.lineTo(px((float) p[0]),
                    py((float) p[1]));
        }
        dome.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(
                w / 2f, h * 0.16f, w * 0.72f,
                new int[]{0xFF000000, 0xFF000000,
                        0xFF000000},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawPath(dome, paint);
        paint.setShader(null);

        // Wireframe: latitude + longitude arcs.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(0x00000000); // 3.223 solid black bg (Tim)
        for (double phi : new double[]{
                30, 52, 72, 90, 106, 116}) {
            Path arc = new Path();
            for (int i = 0; i <= 40; i++) {
                double lam = -80 + 160.0 * i / 40;
                double[] p = DomeKeyboard
                        .project(phi, lam);
                float x = px((float) p[0]);
                float y = py((float) p[1]);
                if (i == 0) arc.moveTo(x, y);
                else arc.lineTo(x, y);
            }
            canvas.drawPath(arc, paint);
        }
        for (double lam = -75; lam <= 75;
                lam += 15) {
            Path arc = new Path();
            for (int i = 0; i <= 30; i++) {
                double phi = 8 + 108.0 * i / 30;
                double[] p = DomeKeyboard
                        .project(phi, lam);
                float x = px((float) p[0]);
                float y = py((float) p[1]);
                if (i == 0) arc.moveTo(x, y);
                else arc.lineTo(x, y);
            }
            canvas.drawPath(arc, paint);
        }

        // Apex highlight.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(
                w / 2f, h * 0.10f, w * 0.30f,
                new int[]{0x00FFFFFF, 0x00FFFFFF},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawOval(new RectF(w * 0.22f,
                -h * 0.10f, w * 0.78f,
                h * 0.34f), paint);
        paint.setShader(null);

        // Glowing rim along the top contour of
        // the dome (mockup 3), cyan to purple,
        // with an apex flare. Keys arc beneath it.
        for (int pass = 0; pass < 3; pass++) {
            Path rim = new Path();
            for (int i = 0; i <= 48; i++) {
                double lam = -84 + 168.0 * i / 48;
                double[] pp = DomeKeyboard
                        .project(26, lam);
                float x = px((float) pp[0]);
                float y = py((float) pp[1]);
                if (i == 0) rim.moveTo(x, y);
                else rim.lineTo(x, y);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setShader(new LinearGradient(
                    0, 0, w, 0,
                    new int[]{Ui.ACCENT,
                            Ui.SIGNAL,
                            Ui.PINE},
                    null, Shader.TileMode.CLAMP));
            paint.setStrokeWidth(pass == 0
                    ? 13f : pass == 1 ? 6f : 2.6f);
            paint.setAlpha(pass == 0 ? 46
                    : pass == 1 ? 110 : 255);
            canvas.drawPath(rim, paint);
            paint.setAlpha(255);
            paint.setShader(null);
        }
        double[] apex = DomeKeyboard.project(26, 0);
        float ax = px((float) apex[0]);
        float ay = py((float) apex[1]);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(
                ax, ay, w * 0.16f,
                new int[]{0xCCFFFFFF, 0x5522D3EE,
                        0x00000000},
                new float[]{0f, 0.35f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawCircle(ax, ay, w * 0.16f,
                paint);
        paint.setShader(null);

        // Reflection glow under the base row.
        paint.setShader(new RadialGradient(
                w / 2f, h * 1.02f, w * 0.55f,
                new int[]{0x0022D3EE, 0x00A855F7,
                        0x00000000},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawOval(new RectF(w * 0.04f,
                h * 0.90f, w * 0.96f, h * 1.14f),
                paint);
        paint.setShader(null);

        // Keys.
        textPaint.setTextAlign(
                Paint.Align.CENTER);
        for (int i = 0; i < keys.size(); i++) {
            DomeKeyboard.Key k = keys.get(i);
            boolean isPred = k.ch != 0
                    && predicted.contains(
                            Character.toLowerCase(
                                    k.ch));
            canvas.save();
            RectF kr = keyRect(k);
            if (isPred) {
                // Predicted letters rise + grow.
                canvas.translate(0,
                        -getHeight() * 0.028f);
                canvas.scale(1.20f, 1.20f,
                        kr.centerX(), kr.centerY());
            }
            if (i == hoverIndex) {
                canvas.scale(1.24f, 1.24f,
                        kr.centerX(), kr.centerY());
            }
            drawKey(canvas, k,
                    k == pressed || i == hoverIndex,
                    isPred);
            canvas.restore();
        }
        drawPeakWord(canvas, w, h);
        // Diagnostics (3.221): pull delta, hover,
        // state -- one screenshot names the fault.
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(h * 0.030f);
        textPaint.setColor(0xFF7EE787);
        String hover = hoverPeak ? "peak"
                : hoverIndex >= 0
                        && hoverIndex < keys.size()
                        ? keys.get(hoverIndex).label
                        : "-";
        canvas.drawText(String.format(
                "dP %+.4f vz %+.2f hover %s st %d "
                + "last %s n %d baro %s",
                lastDelta, velocityGesture.vz,
                hover, depthState, lastAction,
                selectCount,
                hasBarometer ? "y" : "n"),
                12, h * 0.045f, textPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);

        // Press preview bubble above the key.
        if (pressed != null
                && pressed.ch != 0) {
            RectF r = keyRect(pressed);
            float bw = Math.max(r.width() * 1.5f,
                    getHeight() * 0.16f);
            float bh = getHeight() * 0.17f;
            RectF b = new RectF(
                    r.centerX() - bw / 2,
                    r.top - bh - 6,
                    r.centerX() + bw / 2,
                    r.top - 6);
            if (b.top < 2) {
                b.offset(0, 2 - b.top);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF2E4A7A);
            canvas.drawPath(ThemeShape.pathStretched(
                    themeShape, b, shapePath,
                    shapeRect),
                    paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFF8FB4E8);
            paint.setStrokeWidth(2f);
            canvas.drawPath(ThemeShape.pathStretched(
                    themeShape, b, shapePath,
                    shapeRect),
                    paint);
            textPaint.setColor(Ui.TEXT);
            textPaint.setTextSize(bh * 0.62f);
            canvas.drawText(pressed.label,
                    b.centerX(),
                    b.centerY() + bh * 0.22f,
                    textPaint);
        }
    }

    private void drawPeakWord(Canvas canvas,
            int w, int h) {
        if (peakWords.isEmpty()) return;
        // Multiple suggested words across dome top;
        // tilt L/R while at peak chooses, pull selects.
        textPaint.setTextSize(h * 0.046f);
        float total = 0;
        for (String word : peakWords) {
            total += textPaint.measureText(word) + 44;
        }
        float x = w / 2f - total / 2f;
        float top = h * 0.055f;
        pillRects.clear();
        for (int i = 0; i < peakWords.size(); i++) {
            String word = peakWords.get(i);
            float tw = textPaint.measureText(word);
            RectF pill = new RectF(x, top,
                    x + tw + 36, top + h * 0.075f);
            pillRects.add(new RectF(pill));
            boolean sel = i == hoverWord;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(sel ? 0xFF1D3A66
                    : 0xCC0B1226);
            canvas.drawPath(ThemeShape.pathStretched(
                    themeShape, pill, shapePath,
                    shapeRect),
                    paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(sel ? 3.4f : 2f);
            paint.setShader(new LinearGradient(
                    pill.left, 0, pill.right, 0,
                    Ui.ACCENT, Ui.SIGNAL,
                    Shader.TileMode.CLAMP));
            canvas.drawPath(ThemeShape.pathStretched(
                    themeShape, pill, shapePath,
                    shapeRect),
                    paint);
            paint.setShader(null);
            textPaint.setColor(Ui.TEXT);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(word, pill.centerX(),
                    pill.centerY() + h * 0.017f,
                    textPaint);
            x += tw + 44;
        }
        if (true) return;
        double[] apex = DomeKeyboard
                .project(26, 0);
        float ax = px((float) apex[0]);
        float ay = py((float) apex[1]);
        textPaint.setTextSize(h * 0.052f);
        float tw = textPaint.measureText(peakWord);
        RectF pill = new RectF(
                ax - tw / 2 - 26,
                ay - h * 0.085f,
                ax + tw / 2 + 26,
                ay - h * 0.012f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(hoverPeak
                ? 0xFF1D3A66 : 0xCC0B1226);
        canvas.drawPath(ThemeShape.pathStretched(
                    themeShape, pill, shapePath,
                    shapeRect),
                    paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(hoverPeak ? 3.4f : 2f);
        paint.setShader(new LinearGradient(
                pill.left, 0, pill.right, 0,
                Ui.ACCENT, Ui.SIGNAL,
                Shader.TileMode.CLAMP));
        canvas.drawPath(ThemeShape.pathStretched(
                    themeShape, pill, shapePath,
                    shapeRect),
                    paint);
        paint.setShader(null);
        textPaint.setColor(Ui.TEXT);
        textPaint.setTextAlign(
                Paint.Align.CENTER);
        canvas.drawText(peakWord, ax,
                pill.centerY() + h * 0.019f,
                textPaint);
    }

    private void drawKey(Canvas canvas,
            DomeKeyboard.Key k, boolean isPressed,
            boolean isPredicted) {
        RectF r = keyRect(k);
        canvas.save();
        // Keys tilt tangent to the dome contour.
        canvas.rotate(k.rotation, r.centerX(),
                r.centerY());
        int neon = isPredicted
                ? 0xFF67E8F9
                : neonFor(r.centerX());
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(
                r.left, r.top, r.left, r.bottom,
                isPressed ? 0xFF1D3A66
                        : 0xFF0B1226,
                isPressed ? 0xFF12264A
                        : 0xFF05080F,
                Shader.TileMode.CLAMP));
        // 3.224 (Tim): button shape follows
        // theme icon shape (space bar too,
        // stretched to its wide rect).
        Path keyPath = ThemeShape.pathStretched(
                themeShape, r, shapePath,
                shapeRect);
        canvas.drawPath(keyPath, paint);
        paint.setShader(null);
        // Neon glow + outline, cyan at the
        // left rim to purple at the right.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(7f);
        paint.setColor(neon);
        paint.setAlpha(isPressed ? 130 : 55);
        canvas.drawPath(keyPath, paint);
        paint.setAlpha(255);
        paint.setStrokeWidth(2.1f);
        if (k.action == DomeKeyboard.ACT_SPACE) {
            paint.setShader(new LinearGradient(
                    r.left, 0, r.right, 0,
                    Ui.ACCENT, Ui.SIGNAL,
                    Shader.TileMode.CLAMP));
        } else {
            paint.setColor(isPressed
                    ? 0xFFFFFFFF : neon);
        }
        canvas.drawPath(keyPath, paint);
        paint.setShader(null);

        String label = k.label;
        if (k.action == DomeKeyboard.ACT_ENTER) {
            label = enterLabel;
        }
        if (k.action == DomeKeyboard.ACT_SHIFT
                && shift == DomeKeyboard
                        .SHIFT_CAPS) {
            label = "⇪";
        }
        float size = r.height()
                * (label.length() > 3 ? 0.36f
                        : label.length() > 1
                                ? 0.46f : 0.58f);
        textPaint.setTextSize(size);
        int alpha = 170 + (int) (85 * k.facing);
        textPaint.setColor(Color.argb(alpha,
                255, 255, 255));
        if (k.action == DomeKeyboard.ACT_SHIFT
                && shift != DomeKeyboard
                        .SHIFT_OFF) {
            textPaint.setColor(0xFF67E8F9);
        }
        canvas.drawText(label, r.centerX(),
                r.centerY() + size * 0.36f,
                textPaint);
        canvas.restore();
    }

    private int neonFor(float cx) {
        float t = getWidth() <= 0 ? 0.5f
                : Math.max(0f, Math.min(1f,
                        cx / getWidth()));
        int r = (int) (0x22 + t * (0xA8 - 0x22));
        int g = (int) (0xD3 + t * (0x55 - 0xD3));
        int b = (int) (0xEE + t * (0xF7 - 0xEE));
        return Color.rgb(r, g, b);
    }

    private DomeKeyboard.Key keyAt(float x,
            float y) {
        DomeKeyboard.Key best = null;
        double bestDist = Double.MAX_VALUE;
        for (DomeKeyboard.Key k : keys) {
            RectF r = keyRect(k);
            // Generous hit area: nearest centre
            // within an expanded rect, so rim
            // keys stay tappable.
            RectF hit = new RectF(r);
            hit.inset(-r.width() * 0.22f,
                    -r.height() * 0.30f);
            if (hit.contains(x, y)) {
                double dx = x - r.centerX();
                double dy = y - r.centerY();
                double d = dx * dx + dy * dy;
                if (d < bestDist) {
                    bestDist = d;
                    best = k;
                }
            }
        }
        return best;
    }

    private void fire(DomeKeyboard.Key k) {
        if (listener == null || k == null) return;
        if (k.ch != 0) {
            listener.onChar(k.ch);
            if (Character.isLetter(k.ch)) {
                wordBuf.append(Character
                        .toLowerCase(k.ch));
            } else {
                wordBuf.setLength(0);
            }
            hoverWord = 0;
            refreshPrediction();
            int next = DomeKeyboard
                    .shiftAfterLetter(shift);
            if (next != shift) {
                shift = next;
                relayout();
            }
            return;
        }
        switch (k.action) {
            case DomeKeyboard.ACT_SHIFT: {
                long now = System
                        .currentTimeMillis();
                shift = DomeKeyboard.nextShift(
                        shift, now, lastShiftTap);
                lastShiftTap = now;
                relayout();
                break;
            }
            case DomeKeyboard.ACT_SYMBOLS:
                layer = DomeKeyboard
                        .LAYER_SYMBOLS;
                relayout();
                break;
            case DomeKeyboard.ACT_ALPHA:
                layer = DomeKeyboard.LAYER_ALPHA;
                relayout();
                break;
            default:
                listener.onAction(k.action);
                if (k.action
                        == DomeKeyboard.ACT_DELETE
                        && wordBuf.length() > 0) {
                    wordBuf.deleteCharAt(
                            wordBuf.length() - 1);
                } else if (k.action
                        != DomeKeyboard.ACT_DELETE) {
                    wordBuf.setLength(0);
                }
                refreshPrediction();
                break;
        }
    }

    private void refreshPrediction() {
        String prefix = wordBuf.toString();
        peakWords = DomeKeyboard.completions(
                prefix, 5);
        peakWord = peakWords.isEmpty() ? null
                : peakWords.get(Math.min(hoverWord,
                        peakWords.size() - 1));
        predicted = DomeKeyboard
                .nextLetters(prefix);
        invalidate();
    }

    private void acceptPeakWord() {
        if (peakWord == null
                || listener == null) {
            return;
        }
        String suffix = peakWord.length()
                > wordBuf.length()
                ? peakWord.substring(
                        wordBuf.length()) : "";
        listener.onText(suffix + " ");
        wordBuf.setLength(0);
        hoverPeak = false;
        refreshPrediction();
    }

    // ---- Sensors: tilt hover + pressure depth

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        sensors = (SensorManager) getContext()
                .getSystemService(
                        Context.SENSOR_SERVICE);
        if (sensors != null) {
            Sensor grav = sensors
                    .getDefaultSensor(
                            Sensor.TYPE_GRAVITY);
            if (grav == null) {
                grav = sensors.getDefaultSensor(
                        Sensor.TYPE_ACCELEROMETER);
            }
            if (grav != null) {
                sensors.registerListener(this,
                        grav, SensorManager
                                .SENSOR_DELAY_GAME);
            }
            Sensor pressure = sensors
                    .getDefaultSensor(
                            Sensor.TYPE_PRESSURE);
            hasBarometer = pressure != null;
            if (pressure != null) {
                sensors.registerListener(this,
                        pressure, SensorManager
                                .SENSOR_DELAY_GAME);
            }
            Sensor lin = sensors.getDefaultSensor(
                    Sensor.TYPE_LINEAR_ACCELERATION);
            if (lin != null) {
                sensors.registerListener(this,
                        lin, SensorManager
                                .SENSOR_DELAY_GAME);
            }
            Sensor prox = sensors.getDefaultSensor(
                    Sensor.TYPE_PROXIMITY);
            if (prox != null) {
                sensors.registerListener(this,
                        prox, SensorManager
                                .SENSOR_DELAY_GAME);
            }
        }
        sensorBaseSet = false;
        basePressure = -1f;
        smoothPressure = -1f;
        depthState = 0;
        depthSelector.state = 0;
        lastDelta = 0;
        proxNear = false;
        proxNearSinceMs = 0;
        lastSelectMs = 0;
        armedAtMs = System.currentTimeMillis();
        if (hoverIndex < 0) {
            hoverIndex = defaultHover();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor,
            int accuracy) {
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor
                .TYPE_LINEAR_ACCELERATION) {
            int act = velocityGesture.feed(
                    e.values[2], e.timestamp,
                    System.currentTimeMillis());
            if (act == 1) pullSelect("vz");
            else if (act == -1) pushSelect("vz");
            invalidate();
            return;
        }
        if (e.sensor.getType()
                == Sensor.TYPE_PROXIMITY) {
            proxCm = e.values[0];
            float max = e.sensor.getMaximumRange();
            boolean near = proxCm < Math.min(
                    max, 5f);
            // Pull right up to face = press,
            // sustained 350ms (3.227: a hand
            // passing the sensor must not type).
            long nowMs = System.currentTimeMillis();
            if (near && !proxNear) {
                proxNearSinceMs = nowMs;
            } else if (near && proxNearSinceMs > 0
                    && nowMs - proxNearSinceMs
                            >= 350L) {
                proxNearSinceMs = 0;
                pullSelect("prox");
            }
            if (!near) proxNearSinceMs = 0;
            proxNear = near;
            invalidate();
            return;
        }
        if (e.sensor.getType()
                == Sensor.TYPE_PRESSURE) {
            float p = e.values[0];
            if (smoothPressure < 0) {
                smoothPressure = p;
                basePressure = p;
            } else {
                smoothPressure +=
                        (p - smoothPressure)
                                * 0.5f;
            }
            float dP = smoothPressure
                    - basePressure;
            // Idle drift tracking: slow baseline
            // follow only inside rearm band, so a
            // real pull (fast, larger) still fires
            // and state can always rearm.
            if (depthState == 0
                    && Math.abs(dP) < REARM_HPA) {
                basePressure +=
                        (smoothPressure
                                - basePressure)
                                * 0.001f;
                dP = smoothPressure
                        - basePressure;
            }
            lastDelta = dP;
            onDepth(dP);
            invalidate();
            return;
        }
        float gx = e.values[0];
        float gy = e.values[1];
        float gz = e.values[2];
        float pitch = (float) Math.toDegrees(
                Math.atan2(-gz,
                        Math.sqrt(gx * gx
                                + gy * gy)));
        float roll = (float) Math.toDegrees(
                Math.atan2(gx, gy));
        if (!sensorBaseSet) {
            basePitch = pitch;
            baseRoll = roll;
            sensorBaseSet = true;
            return;
        }
        onTilt(roll - baseRoll,
                pitch - basePitch);
    }

    /**
     * Tilt left/right moves hover across the
     * row; tilt up/down moves between rows,
     * up past the top row reaches the peak word.
     */
    private void onTilt(float dRoll, float dPitch) {
        // 3.227 (Tim: remove tilt selection):
        // tilt no longer moves hover / peak
        // word. Touch selects keys and word
        // pills; push/pull selects hover.
        if (true) return;
        if (Math.abs(dRoll) < 3f
                && Math.abs(dPitch) < 3f) {
            return;
        }
        // Rows present in current layout.
        int maxRow = 0;
        for (DomeKeyboard.Key k : keys) {
            maxRow = Math.max(maxRow, k.row);
        }
        int row;
        if (dPitch > 14f && !peakWords.isEmpty()) {
            hoverPeak = true;
            hoverIndex = -1;
            // 3.223: L/R reversed (Tim).
            float u = DomeKeyboard.tiltU(dRoll);
            hoverWord = Math.round(u
                    * (peakWords.size() - 1));
            peakWord = peakWords.get(hoverWord);
            invalidate();
            return;
        }
        hoverPeak = false;
        float t = (dPitch + 18f) / 36f;
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        row = Math.round(t * maxRow);
        java.util.List<Integer> inRow =
                new java.util.ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i).row == row) {
                inRow.add(i);
            }
        }
        if (inRow.isEmpty()) return;
        // 3.223: L/R reversed (Tim).
        float u = DomeKeyboard.tiltU(dRoll);
        int idx = Math.round(
                u * (inRow.size() - 1));
        int next = inRow.get(idx);
        if (next != hoverIndex) {
            hoverIndex = next;
            invalidate();
        }
    }

    /**
     * Pressure depth: pulling the phone closer
     * (raise, pressure drop) presses the hover
     * key; deeper pull toggles shift; pushing
     * away (pressure rise) deletes. One action
     * per excursion, rearm near baseline.
     * Ceiling: needs a barometer; without one
     * touch typing still works.
     */
    private void pressHover() {
        if (hoverPeak) {
            acceptPeakWord();
            return;
        }
        if (hoverIndex < 0
                || hoverIndex >= keys.size()) {
            hoverIndex = defaultHover();
        }
        if (hoverIndex < 0) return;
        pressed = keys.get(hoverIndex);
        fire(pressed);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                pressed = null;
                invalidate();
            }
        }, 180);
        invalidate();
    }

    /** Pull closer = select word (letter
     * if no suggestion). */
    private boolean guardAllows(String src) {
        long nowMs = System.currentTimeMillis();
        if (!DomeKeyboard.selectGuardAllows(
                nowMs, armedAtMs, lastSelectMs)) {
            lastAction = "guard:" + src;
            return false;
        }
        lastSelectMs = nowMs;
        return true;
    }

    private void pullSelect(String src) {
        if (!guardAllows(src)) return;
        selectCount++;
        lastAction = "pull:" + src;
        if (!peakWords.isEmpty()) {
            acceptPeakWord();
        } else {
            pressHover();
        }
        invalidate();
    }

    /** Push away = select hover letter. */
    private void pushSelect(String src) {
        if (!guardAllows(src)) return;
        selectCount++;
        lastAction = "push:" + src;
        pressHover();
        invalidate();
    }

    private void onDepth(float dP) {
        int act = depthSelector.feed(dP,
                System.currentTimeMillis());
        depthState = depthSelector.state;
        if (act == 1) {
            pullSelect("hPa");
        } else if (act == -1) {
            pushSelect("hPa");
        } else if (act == -2
                && guardAllows("deep")) {
            selectCount++;
            lastAction = "deep:delete";
            if (listener != null) {
                listener.onAction(
                        DomeKeyboard.ACT_DELETE);
                if (wordBuf.length() > 0) {
                    wordBuf.deleteCharAt(
                            wordBuf.length() - 1);
                }
                refreshPrediction();
            }
        }
    }

    private void stopRepeat() {
        if (repeatDelete != null) {
            handler.removeCallbacks(
                    repeatDelete);
            repeatDelete = null;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                // 3.223 (Tim: can't tap word
                // suggestions): pills first.
                for (int i = 0;
                        i < pillRects.size()
                        && i < peakWords.size();
                        i++) {
                    RectF pr = pillRects.get(i);
                    RectF hit = new RectF(pr);
                    hit.inset(-8f, -14f);
                    if (hit.contains(e.getX(),
                            e.getY())) {
                        hoverWord = i;
                        peakWord = peakWords.get(i);
                        lastAction = "tap:word";
                        selectCount++;
                        acceptPeakWord();
                        invalidate();
                        return true;
                    }
                }
                pressed = keyAt(e.getX(),
                        e.getY());
                swipePath395.setLength(0);
                swipeStart395 = null;
                swipeDownX395 = e.getX();
                swipeDownY395 = e.getY();
                if (pressed != null && pressed.ch != 0
                        && Character.isLetter(pressed.ch)
                        && Modules.isEnabled(getContext(),
                                Modules.KEYBOARD_MODERN)) {
                    swipeStart395 = pressed;
                    swipePath395.append(Character.toLowerCase(pressed.ch));
                } else if (pressed != null) {
                    fire(pressed);
                    if (pressed.action
                            == DomeKeyboard
                                    .ACT_DELETE) {
                        stopRepeat();
                        repeatDelete =
                                new Runnable() {
                            @Override
                            public void run() {
                                if (listener != null) {
                                    listener.onAction(
                                            DomeKeyboard
                                                    .ACT_DELETE);
                                }
                                handler.postDelayed(
                                        this, 55);
                            }
                        };
                        handler.postDelayed(
                                repeatDelete, 380);
                    }
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                // Slide to correct: preview
                // follows the finger, commit
                // already happened on down for
                // letters, so only track visuals
                // for special keys.
                DomeKeyboard.Key k = keyAt(
                        e.getX(), e.getY());
                if (swipeStart395 != null && k != null
                        && k.ch != 0 && Character.isLetter(k.ch)) {
                    char lc = Character.toLowerCase(k.ch);
                    if (swipePath395.length() == 0
                            || swipePath395.charAt(swipePath395.length() - 1) != lc) {
                        swipePath395.append(lc);
                    }
                    pressed = k;
                    invalidate();
                    return true;
                }
                if (k != pressed
                        && (pressed == null
                                || pressed.ch == 0)) {
                    pressed = k;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (swipeStart395 != null
                        && e.getActionMasked() == MotionEvent.ACTION_UP) {
                    float dx = e.getX() - swipeDownX395;
                    float dy = e.getY() - swipeDownY395;
                    String word = (dx * dx + dy * dy > 4000
                            && swipePath395.length() >= 3)
                            ? DomeKeyboard.swipeWord(swipePath395.toString())
                            : null;
                    if (word != null && listener != null) {
                        listener.onText(word + " ");
                        wordBuf.setLength(0);
                        refreshPrediction();
                    } else {
                        fire(swipeStart395);
                    }
                }
                swipeStart395 = null;
                swipePath395.setLength(0);
                pressed = null;
                stopRepeat();
                invalidate();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopRepeat();
        if (sensors != null) {
            sensors.unregisterListener(this);
            sensors = null;
        }
        super.onDetachedFromWindow();
    }
}
