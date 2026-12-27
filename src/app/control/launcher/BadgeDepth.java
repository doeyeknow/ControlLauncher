/* M1 provenance: exact-patch-java. Verbatim from patches/src/BadgeDepth.java. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * 3.248: depth for badges on app icons (Tim).
 *
 * The D/O debug badge and the lock badge on ring app
 * icons, the Finder icon count badge, and the message
 * folder badges were flat filled circles/pills. They now
 * draw as raised chips: extruded back layers offset
 * down-right in progressively darker shades of the badge
 * colour, a soft drop shadow, a vertical gradient face
 * (lighter top, darker bottom), a bright top rim /
 * highlight and a darker bottom rim, so the badge sits
 * proud of the icon instead of painted on it. The front
 * face keeps the exact original centre, radius and base
 * colour, so glyphs, text and tap rects are unchanged.
 */
public final class BadgeDepth {

    public static final String MARKER = "badge-depth-3.248";

    /** Extrusion depth as a fraction of badge radius. */
    public static final float DEPTH_FRACTION = 0.22f;
    /** Back layers drawn behind the front face. */
    public static final int LAYERS = 4;

    private static Paint paint;

    private static Paint paint() {
        if (paint == null) {
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        }
        return paint;
    }
    private static RectF rect;

    private static RectF rect() {
        if (rect == null) {
            rect = new RectF();
        }
        return rect;
    }

    private BadgeDepth() {
    }

    /** Pure: shade a colour toward white (>1) or black (<1). */
    public static int shade(int color, float factor) {
        int a = (color >>> 24) & 0xFF;
        int r = clamp255(Math.round(((color >> 16) & 0xFF) * factor
                + (factor > 1f ? (factor - 1f) * 160f : 0f)));
        int g = clamp255(Math.round(((color >> 8) & 0xFF) * factor
                + (factor > 1f ? (factor - 1f) * 160f : 0f)));
        int b = clamp255(Math.round((color & 0xFF) * factor
                + (factor > 1f ? (factor - 1f) * 160f : 0f)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /** Pure: extrusion offset for a back layer (1..LAYERS). */
    public static float layerOffset(float radius, int layer) {
        if (radius <= 0f || layer <= 0) {
            return 0f;
        }
        return radius * DEPTH_FRACTION
                * Math.min(layer, LAYERS) / (float) LAYERS;
    }

    /** Pure: back layers get darker the deeper they sit. */
    public static float layerShade(int layer) {
        return 1f - 0.16f * Math.min(Math.max(layer, 0), LAYERS);
    }

    /** Raised circular badge face centred at (cx, cy). */
    public static void drawCircle(Canvas canvas, float cx,
            float cy, float radius, int baseColor) {
        if (canvas == null || radius <= 0f) {
            return;
        }
        Paint PAINT = paint();
        RectF RECT = rect();
        synchronized (PAINT) {
            // Drop shadow.
            PAINT.setShader(null);
            PAINT.setStyle(Paint.Style.FILL);
            PAINT.setColor(Color.argb(110, 0, 0, 0));
            float shadow = layerOffset(radius, LAYERS);
            canvas.drawCircle(cx + shadow * 0.9f,
                    cy + shadow * 1.25f, radius, PAINT);
            // Extruded back layers, deepest first.
            for (int layer = LAYERS; layer >= 1; layer--) {
                float off = layerOffset(radius, layer);
                PAINT.setColor(shade(baseColor, layerShade(layer)));
                canvas.drawCircle(cx + off,
                        cy + off * 1.15f, radius, PAINT);
            }
            // Gradient front face.
            PAINT.setShader(new LinearGradient(cx, cy - radius,
                    cx, cy + radius,
                    shade(baseColor, 1.35f),
                    shade(baseColor, 0.72f),
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius, PAINT);
            PAINT.setShader(null);
            // Bottom rim (shade) then top rim (highlight).
            PAINT.setStyle(Paint.Style.STROKE);
            PAINT.setStrokeWidth(Math.max(1f, radius * 0.10f));
            PAINT.setColor(shade(baseColor, 0.55f));
            RECT.set(cx - radius, cy - radius,
                    cx + radius, cy + radius);
            canvas.drawArc(RECT, 15f, 150f, false, PAINT);
            PAINT.setColor(shade(baseColor, 1.55f));
            canvas.drawArc(RECT, 195f, 150f, false, PAINT);
            // Gloss highlight, upper-left.
            PAINT.setStyle(Paint.Style.FILL);
            PAINT.setColor(Color.argb(70, 255, 255, 255));
            RECT.set(cx - radius * 0.62f, cy - radius * 0.78f,
                    cx + radius * 0.30f, cy - radius * 0.18f);
            canvas.drawOval(RECT, PAINT);
            PAINT.setStyle(Paint.Style.FILL);
        }
    }

    /** Raised pill badge face filling rect (count badges). */
    public static void drawPill(Canvas canvas, RectF rect,
            int baseColor) {
        if (canvas == null || rect == null
                || rect.width() <= 0f || rect.height() <= 0f) {
            return;
        }
        float radius = rect.height() / 2f;
        Paint PAINT = paint();
        RectF RECT = rect();
        synchronized (PAINT) {
            PAINT.setShader(null);
            PAINT.setStyle(Paint.Style.FILL);
            float shadow = layerOffset(radius, LAYERS);
            PAINT.setColor(Color.argb(110, 0, 0, 0));
            RECT.set(rect.left + shadow * 0.9f,
                    rect.top + shadow * 1.25f,
                    rect.right + shadow * 0.9f,
                    rect.bottom + shadow * 1.25f);
            canvas.drawRoundRect(RECT, radius, radius, PAINT);
            for (int layer = LAYERS; layer >= 1; layer--) {
                float off = layerOffset(radius, layer);
                PAINT.setColor(shade(baseColor, layerShade(layer)));
                RECT.set(rect.left + off,
                        rect.top + off * 1.15f,
                        rect.right + off,
                        rect.bottom + off * 1.15f);
                canvas.drawRoundRect(RECT, radius, radius, PAINT);
            }
            PAINT.setShader(new LinearGradient(rect.left, rect.top,
                    rect.left, rect.bottom,
                    shade(baseColor, 1.35f),
                    shade(baseColor, 0.72f),
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, radius, radius, PAINT);
            PAINT.setShader(null);
            PAINT.setStyle(Paint.Style.STROKE);
            PAINT.setStrokeWidth(Math.max(1f, radius * 0.12f));
            PAINT.setColor(shade(baseColor, 1.55f));
            RECT.set(rect.left + radius * 0.35f,
                    rect.top + radius * 0.16f,
                    rect.right - radius * 0.35f,
                    rect.top + radius * 0.16f);
            canvas.drawLine(RECT.left, RECT.top,
                    RECT.right, RECT.top, PAINT);
            PAINT.setStyle(Paint.Style.FILL);
        }
    }
}
