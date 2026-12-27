/* M1 provenance: exact-patch-java. Verbatim from patches/src/ThemeShape.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Theme icon shape (3.224, Tim: icon outline
 * shape based on icon shape in themes;
 * keyboard button shape follows theme).
 *
 * The shape is the app icon pack's shape
 * (IconPacks.AppPack.shape, pref
 * app_icon_pack in control_prefs):
 * 0 original (rect), 1 circle, 2 squircle,
 * 3 rounded square, 4 diamond, 5 hexagon,
 * 6 teardrop, 7 ring frame (circle),
 * 8 bold frame (rounded), 9 shadow card
 * (rounded). Glyph packs carry the shape of
 * their tile (spectrum/neon/mesa/ocean/
 * candy 2, ios 3, win95/pixel 0,
 * blackberry/android 1).
 *
 * path() mirrors IconPacks.appShapePath
 * exactly so outlines/keys match the shape
 * app icons are masked to.
 */
public final class ThemeShape {

    private ThemeShape() {}

    /** Pure: shape for an app icon pack id. */
    public static int shapeForPack(String id) {
        if (id == null) return 0;
        switch (id) {
            case "circle":
            case "ring":
            case "glyph-blackberry":
            case "glyph-android":
                return 1;
            case "squircle":
            case "glyph-spectrum":
            case "glyph-neon":
            case "glyph-mesa":
            case "glyph-ocean":
            case "glyph-candy":
                return 2;
            case "rounded":
            case "glyph-ios":
                return 3;
            case "diamond":
                return 4;
            case "hexagon":
                return 5;
            case "teardrop":
                return 6;
            case "boldframe":
                return 8;
            case "shadowcard":
                return 9;
            case "glyph-win95":
            case "glyph-pixel":
                return 0;
            case "original":
            default:
                // 3.330: original pack outlines /
                // backing are round, never the
                // weird square behind the icon.
                return 1;
        }
    }

    /** Current theme icon shape; never throws.
     *  Call once per draw, not per icon. */
    // 3.283 perf: current() was a prefs read per
    // ring parent per frame in the outer-ring
    // draw. 1s TTL cache; an icon-pack change
    // applies within a second / on ring reopen.
    private static volatile int cachedShape = -1;
    private static volatile long cachedShapeMs;

    public static int current(Context c) {
        try {
            if (c == null) return 0;
            long now = android.os.SystemClock
                    .uptimeMillis();
            int hit = cachedShape;
            if (hit >= 0
                    && now - cachedShapeMs < 1000L) {
                return hit;
            }
            String id = c.getSharedPreferences(
                    "control_prefs",
                    Context.MODE_PRIVATE)
                    .getString("app_icon_pack",
                            "original");
            int shape = shapeForPack(id);
            cachedShape = shape;
            cachedShapeMs = now;
            return shape;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Shape path in rect, mirroring
     *  IconPacks.appShapePath. Reuses out. */
    public static Path path(int shape, RectF r,
                            Path out) {
        Path path = out == null ? new Path() : out;
        path.reset();
        float cx = r.centerX();
        float cy = r.centerY();
        float min = Math.min(r.width(),
                r.height()) / 2f;
        switch (shape) {
            case 1:
            case 7:
                path.addCircle(cx, cy, min,
                        Path.Direction.CW);
                return path;
            case 2: {
                float f = min * 0.72f;
                path.addRoundRect(r, f, f,
                        Path.Direction.CW);
                return path;
            }
            case 3:
            case 8:
            case 9: {
                float f = min * 0.34f;
                path.addRoundRect(r, f, f,
                        Path.Direction.CW);
                return path;
            }
            case 4:
                path.moveTo(cx, r.top);
                path.lineTo(r.right, cy);
                path.lineTo(cx, r.bottom);
                path.lineTo(r.left, cy);
                path.close();
                return path;
            case 5:
                for (int i = 0; i < 6; i++) {
                    double d = i * 1.0471975511965976
                            - 1.5707963267948966;
                    float x = (float) (Math.cos(d)
                            * min) + cx;
                    float y = (float) (Math.sin(d)
                            * min) + cy;
                    if (i == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
                path.close();
                return path;
            case 6: {
                float f = min * 0.62f;
                path.moveTo(r.right, r.top);
                path.lineTo(r.right, r.bottom - f);
                path.quadTo(r.right, r.bottom,
                        r.right - f, r.bottom);
                path.lineTo(r.left + f, r.bottom);
                path.quadTo(r.left, r.bottom,
                        r.left, r.bottom - f);
                path.lineTo(r.left, r.top + f);
                path.quadTo(r.left, r.top,
                        r.left + f, r.top);
                path.close();
                return path;
            }
            default:
                path.addRect(r, Path.Direction.CW);
                return path;
        }
    }

    /** Shape stretched to fill a wide rect
     *  (keyboard buttons: space/shift/enter
     *  are wider than tall; a plain circle/
     *  diamond/hexagon would shrink to the
     *  height). Builds in the square of side
     *  min(w,h) then scales to the rect. */
    public static Path pathStretched(int shape,
            RectF r, Path out, RectF scratch) {
        float min = Math.min(r.width(),
                r.height());
        if (min <= 0f) {
            Path p = out == null
                    ? new Path() : out;
            p.reset();
            return p;
        }
        Path p = pathAt(shape, r.centerX(),
                r.centerY(), min / 2f, out,
                scratch);
        float sx = r.width() / min;
        float sy = r.height() / min;
        if (sx != 1f || sy != 1f) {
            android.graphics.Matrix m =
                    new android.graphics.Matrix();
            m.setScale(sx, sy, r.centerX(),
                    r.centerY());
            p.transform(m);
        }
        return p;
    }

    /** Convenience: shape path centred x,y
     *  with half-extent rad (square bounds,
     *  like an icon tile). */
    public static Path pathAt(int shape, float x,
                              float y, float rad,
                              Path out, RectF scratch) {
        RectF r = scratch == null
                ? new RectF() : scratch;
        r.set(x - rad, y - rad, x + rad, y + rad);
        return path(shape, r, out);
    }
}
