package app.control.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * 3.375 (Tim): Homescreen Themes are animated
 * and replace the whole scene, with more detail
 * and elements. Before this a theme was one
 * landmark silhouette drawn over the same
 * mountains-and-lake scene, and that layer was
 * bitmap-cached, so it could not move at all.
 *
 * Now the themed scene owns everything below the
 * sky: terrain, water/road/desert foreground,
 * landmark, vegetation, wildlife-ish motion.
 * Sky, sun/moon, clouds, weather, signal tower,
 * hour arc, holiday foreground, splash/ripple
 * and favorites stay on their existing roads.
 * Battery grass is drawn here (height/colour by
 * battery, charging pulse) so it survives the
 * scene replacement.
 *
 * Animation time is BackgroundView's animElapsed,
 * so themes play on the same boot/unlock/preview
 * roads and stop on the same animation budget;
 * a frozen budget leaves a still frame.
 * Per-frame cost is bounded: seeded detail is
 * hash-placed, counts are fixed and small, no
 * allocations beyond one Paint/Path per frame.
 */
public final class ThemeScene375 {
    public static final String MARKER =
            "themes-animated-whole-scene-3.375"
            // 3.377 (Tim screenshot): water
            // behind the battery grass is blue,
            // waves animated, fish/birds/
            // dragonflies in water themes.
            + " water-blue-wildlife-3.377";

    private ThemeScene375() {
    }

    private static float hash(int i, int seed) {
        int x = i * 374761393 + seed * 668265263;
        x = (x ^ (x >> 13)) * 1274126177;
        return ((x ^ (x >> 16)) & 0xffffff)
                / (float) 0x1000000;
    }

    private static int shade(int color, float dark) {
        float k = 1f - 0.62f * clamp(dark);
        return Color.rgb(
                (int) (Color.red(color) * k),
                (int) (Color.green(color) * k),
                (int) (Color.blue(color) * k));
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static int alpha(int color, float a) {
        return Color.argb(
                Math.round(255f * clamp(a)),
                Color.red(color), Color.green(color),
                Color.blue(color));
    }

    /**
     * @param horizon  y of the far shore / ground
     *                 line (0.78h in SkyCycle)
     * @param dark     sky darkness 0..1
     * @param ice      frozen fraction 0..1
     * @param elapsed  animation ms (budget clock)
     * @param battery  0..1 or NaN
     */
    public static void draw(Canvas c, int w, int h,
            float horizon, float dark, int dayOfYear,
            float ice, String id, long elapsed,
            float wind, float battery,
            boolean charging, float grassScale) {
        int kind = SkyLandmark.kindFor375(id);
        if (kind == 0 || w <= 0 || h <= 0) {
            return;
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path path = new Path();
        float t = elapsed / 1000f;
        float u = h / 100f; // detail unit
        int seed = id == null ? 7 : id.hashCode();

        switch (kind) {
            case 11: // palms / beach
            case 5:  // lighthouse coast
            case 10: // golden gate
            case 19: // statue harbor
                coast(c, p, path, w, h, horizon,
                        dark, t, seed, kind);
                break;
            case 20: // bayou
                bayou(c, p, path, w, h, horizon,
                        dark, t, seed);
                break;
            case 6:  // skyline
            case 9:  // needle
                city(c, p, path, w, h, horizon,
                        dark, t, seed, kind);
                break;
            case 2:  // gorge
                gorge(c, p, path, w, h, horizon,
                        dark, t, seed);
                break;
            case 1:  // adobe
                adobe(c, p, path, w, h, horizon,
                        dark, t, seed);
                break;
            case 3:  // mesa
            case 4:  // saguaro desert
            case 7:  // gateway arch (riverfront)
            case 8:  // monument
            case 18: // canyon
            case 21: // arches desert
                desert(c, p, path, w, h, horizon,
                        dark, t, seed, kind);
                break;
            case 12: // volcano
                volcano(c, p, path, w, h, horizon,
                        dark, t, seed);
                break;
            case 13: // geyser
                geyser(c, p, path, w, h, horizon,
                        dark, t, seed);
                break;
            case 14: // half dome
            case 15: // peaks
                peaks(c, p, path, w, h, horizon,
                        dark, t, seed, kind, ice);
                break;
            case 16: // forest
                forest(c, p, path, w, h, horizon,
                        dark, t, seed);
                break;
            case 17: // plains
                plains(c, p, path, w, h, horizon,
                        dark, t, seed);
                break;
            default:
                peaks(c, p, path, w, h, horizon,
                        dark, t, seed, kind, ice);
                break;
        }

        // Landmark silhouette, large, on the new
        // terrain (its own detail from 3.371).
        SkyLandmark.draw(c, w, h, horizon, dark,
                dayOfYear, ice, id, 1.0f);

        birds(c, p, w, h, dark, t, seed);
        batteryGrass(c, p, path, w, h, dark, t,
                wind, battery, charging, grassScale);
    }

    // ---------- shared pieces ----------

    private static void ground(Canvas c, Paint p,
            int w, int h, float horizon, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRect(0, horizon, w, h, p);
    }

    private static void ridge(Canvas c, Paint p,
            Path path, int w, float base, float amp,
            int seed, int color, float jag) {
        path.reset();
        path.moveTo(0, base);
        int n = 14;
        for (int i = 0; i <= n; i++) {
            float x = w * i / (float) n;
            float y = base - amp * (0.35f
                    + 0.65f * hash(i + seed, 41));
            if (i == 0 || i == n) {
                y = base - amp * 0.3f;
            }
            path.lineTo(x, y - jag * hash(i, 43));
        }
        path.lineTo(w, base);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawPath(path, p);
    }

    private static void birds(Canvas c, Paint p,
            int w, int h, float dark, float t,
            int seed) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, h / 500f));
        p.setColor(alpha(shade(0xFF22303C, dark),
                0.75f));
        for (int i = 0; i < 5; i++) {
            float speed = 0.008f
                    + 0.004f * hash(i + seed, 51);
            float x = ((hash(i + seed, 52)
                    + t * speed) % 1.15f - 0.07f) * w;
            float y = h * (0.14f
                    + 0.16f * hash(i + seed, 53))
                    + (float) Math.sin(t * 1.7 + i)
                    * h * 0.006f;
            float s = w * 0.012f
                    * (0.7f + hash(i, 54));
            float flap = (float) Math.sin(
                    t * 9 + i * 1.7) * s * 0.55f;
            Path b = new Path();
            b.moveTo(x - s, y + flap);
            b.quadTo(x - s * 0.4f, y - s * 0.4f,
                    x, y);
            b.quadTo(x + s * 0.4f, y - s * 0.4f,
                    x + s, y + flap);
            c.drawPath(b, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /**
     * 3.377: blue water band running to the
     * bottom edge, so the water behind the
     * battery grass reads blue (Tim's coast
     * screenshot had a brown sand band there).
     * Animated wave bands + foam + sparkle,
     * then fish and dragonflies. Grass is
     * drawn after the scene, in front.
     */
    private static void foregroundWater(Canvas c,
            Paint p, Path path, int w, int h,
            float y0, float dark, float t, int seed) {
        // blue water, lighter at the surface
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF1E8FC4, dark));
        path.reset();
        path.moveTo(0, y0);
        for (int x = 0; x <= w; x += 14) {
            path.lineTo(x, y0 + (float) Math.sin(
                    x * 0.016 + t * 1.9)
                    * h * 0.0035f);
        }
        path.lineTo(w, h);
        path.lineTo(0, h);
        path.close();
        c.drawPath(path, p);
        p.setColor(shade(0xFF146B9E, dark));
        c.drawRect(0, y0 + (h - y0) * 0.45f, w, h, p);
        p.setColor(shade(0xFF0E527E, dark));
        c.drawRect(0, y0 + (h - y0) * 0.78f, w, h, p);
        // animated wave bands + foam crests
        for (int band = 0; band < 4; band++) {
            float y = y0 + (h - y0)
                    * (0.10f + 0.24f * band);
            float amp = h * 0.0035f * (band + 1);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.0022f
                    * (band + 1));
            p.setColor(alpha(0xFFFFFFFF,
                    0.28f + 0.15f * band));
            path.reset();
            for (int x = 0; x <= w; x += 14) {
                float yy = y + (float) Math.sin(
                        x * 0.020
                                - t * (1.8 + band * 0.7)
                                + band * 2.4) * amp
                        + (float) Math.sin(
                                t * 1.1 + band * 1.3)
                        * h * 0.0025f;
                if (x == 0) {
                    path.moveTo(x, yy);
                } else {
                    path.lineTo(x, yy);
                }
            }
            c.drawPath(path, p);
        }
        // sparkle glints drifting on the surface
        for (int i = 0; i < 16; i++) {
            float x = ((hash(i + seed, 181)
                    + t * 0.010f * (1 + i % 3)) % 1f)
                    * w;
            float y = y0 + (h - y0)
                    * (0.08f + 0.85f * hash(i, 182));
            float tw = 0.5f + 0.5f * (float)
                    Math.sin(t * 3.1 + i * 2.7);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.002f);
            p.setColor(alpha(0xFFDFF4FF,
                    0.15f + 0.45f * tw));
            c.drawLine(x, y, x + w * 0.018f, y, p);
        }
        fish(c, p, path, w, h, y0, dark, t, seed);
        dragonflies(c, p, w, h, y0, dark, t, seed);
    }

    /** Fish: silhouettes swimming under the
     *  surface with tail wiggle, plus jumpers
     *  arcing out with a splash ring. */
    private static void fish(Canvas c, Paint p,
            Path path, int w, int h, float y0,
            float dark, float t, int seed) {
        float depth = h - y0;
        for (int i = 0; i < 4; i++) {
            boolean right = i % 2 == 0;
            float speed = 0.020f
                    + 0.008f * hash(i + seed, 183);
            float prog = (hash(i + seed, 184)
                    + t * speed) % 1.2f - 0.1f;
            float x = (right ? prog : 1f - prog) * w;
            float y = y0 + depth * (0.35f
                    + 0.45f * hash(i, 185))
                    + (float) Math.sin(t * 2.2 + i * 2)
                    * h * 0.004f;
            float s = w * (0.020f
                    + 0.012f * hash(i, 186));
            float dir = right ? 1f : -1f;
            float wig = (float) Math.sin(
                    t * 10 + i * 1.9) * s * 0.35f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(shade(0xFF0B3D5C, dark),
                    0.75f));
            // body
            path.reset();
            path.moveTo(x + dir * s, y);
            path.quadTo(x, y - s * 0.42f,
                    x - dir * s, y);
            path.quadTo(x, y + s * 0.42f,
                    x + dir * s, y);
            path.close();
            c.drawPath(path, p);
            // tail
            path.reset();
            path.moveTo(x - dir * s * 0.9f, y);
            path.lineTo(x - dir * s * 1.45f,
                    y - s * 0.45f + wig);
            path.lineTo(x - dir * s * 1.45f,
                    y + s * 0.45f + wig);
            path.close();
            c.drawPath(path, p);
            // eye glint
            p.setColor(alpha(0xFFDFF4FF, 0.8f));
            c.drawCircle(x + dir * s * 0.62f,
                    y - s * 0.08f, s * 0.07f, p);
            // bubbles rising
            for (int b = 0; b < 3; b++) {
                float bp = (t * 0.35f
                        + hash(i * 3 + b, 187)) % 1f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.0016f);
                p.setColor(alpha(0xFFDFF4FF,
                        0.5f * (1f - bp)));
                c.drawCircle(
                        x + dir * s * 1.1f
                                + (float) Math.sin(
                                        bp * 9 + b)
                                * w * 0.004f,
                        y - bp * depth * 0.30f,
                        h * (0.002f + 0.003f * bp), p);
            }
        }
        // jumpers arcing out of the surface
        for (int i = 0; i < 2; i++) {
            float cyc = (t * 0.22f
                    + hash(i + seed, 188)) % 1f;
            if (cyc > 0.38f) {
                continue;
            }
            float prog = cyc / 0.38f;
            float x0 = w * (0.22f + 0.45f * i
                    + 0.10f * hash(i, 189));
            float x = x0 + prog * w * 0.10f;
            float y = y0 + depth * 0.12f
                    - (float) Math.sin(prog * Math.PI)
                    * h * 0.035f;
            float s = w * 0.020f;
            double ang = Math.cos(prog * Math.PI);
            float dx = (float) Math.cos(ang) * s;
            float dy = (float) Math.sin(ang) * s
                    * 0.7f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(shade(0xFF2E7FA8, dark),
                    0.95f));
            path.reset();
            path.moveTo(x + dx, y - dy);
            path.quadTo(x, y - s * 0.5f,
                    x - dx, y + dy);
            path.quadTo(x, y + s * 0.5f,
                    x + dx, y - dy);
            path.close();
            c.drawPath(path, p);
            path.reset();
            path.moveTo(x - dx, y + dy);
            path.lineTo(x - dx * 1.6f,
                    y + dy + s * 0.45f);
            path.lineTo(x - dx * 1.6f,
                    y + dy - s * 0.45f);
            path.close();
            c.drawPath(path, p);
            // splash rings at entry/exit
            float ring = Math.min(prog, 1f - prog)
                    * 2f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.002f);
            p.setColor(alpha(0xFFFFFFFF,
                    0.55f * (1f - ring)));
            float rx = prog < 0.5f ? x0
                    : x0 + w * 0.10f;
            c.drawOval(rx - w * 0.03f * ring,
                    y0 + depth * 0.10f
                            - h * 0.004f * ring,
                    rx + w * 0.03f * ring,
                    y0 + depth * 0.10f
                            + h * 0.004f * ring, p);
        }
    }

    /** Dragonflies darting/hovering over the
     *  water and grass line, wings flapping. */
    private static void dragonflies(Canvas c,
            Paint p, int w, int h, float y0,
            float dark, float t, int seed) {
        int[] hues = {0xFF2EC4B6, 0xFF3E7CB1,
                0xFFE4572E, 0xFF7D5BA6};
        for (int i = 0; i < 4; i++) {
            float cx = w * (0.15f + 0.22f * i
                    + 0.06f * hash(i + seed, 191));
            float cy = y0 - h * 0.015f
                    - h * 0.03f * hash(i, 192);
            float x = cx + (float) Math.sin(
                    t * (0.9 + 0.23 * i) + i * 2.1)
                    * w * 0.055f
                    + (float) Math.sin(
                            t * 3.7 + i) * w * 0.006f;
            float y = cy + (float) Math.cos(
                    t * (1.3 + 0.19 * i) + i * 1.4)
                    * h * 0.014f;
            float s = w * 0.016f;
            float flap = 0.35f + 0.65f * Math.abs(
                    (float) Math.sin(t * 34 + i * 3));
            // wings (two pairs, translucent)
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFDFF4FF,
                    0.28f + 0.30f * flap));
            for (int side = -1; side <= 1;
                    side += 2) {
                for (int pair = 0; pair < 2;
                        pair++) {
                    float wx = x + side * s
                            * (0.9f - pair * 0.25f);
                    float wy = y - s * (0.55f
                            - pair * 0.30f) * flap;
                    c.drawOval(
                            Math.min(x, wx),
                            Math.min(y, wy)
                                    - s * 0.16f,
                            Math.max(x, wx),
                            Math.max(y, wy)
                                    + s * 0.16f, p);
                }
            }
            // body + head + tail
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(s * 0.20f);
            p.setColor(alpha(shade(hues[i], dark),
                    0.95f));
            float tilt = (float) Math.sin(
                    t * 2.3 + i) * s * 0.25f;
            c.drawLine(x - s * 0.15f, y - tilt,
                    x + s * 0.15f, y + tilt, p);
            p.setStrokeWidth(s * 0.11f);
            c.drawLine(x + s * 0.15f, y + tilt,
                    x + s * 1.05f,
                    y + tilt + s * 0.35f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x - s * 0.28f, y - tilt,
                    s * 0.20f, p);
        }
    }

    private static void batteryGrass(Canvas c,
            Paint p, Path path, int w, int h,
            float dark, float t, float wind,
            float battery, boolean charging,
            float grassScale) {
        float level = Float.isNaN(battery)
                ? 0.7f : clamp(battery);
        int color = 0xFF3E7D3A;
        if (level < 0.45f) {
            color = 0xFFC98A1B; // amber
        }
        if (level < 0.20f) {
            color = 0xFFB33A2B; // red
        }
        if (charging) {
            float pulse = 0.5f - 0.5f * (float)
                    Math.cos(t * 3.9);
            color = mix(color, 0xFF7DFF8A,
                    0.25f + 0.45f * pulse);
        }
        color = shade(color, dark * 0.7f);
        float maxH = h * 0.085f * grassScale;
        float sway = (0.25f + wind)
                * w * 0.004f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        int blades = 90;
        for (int i = 0; i < blades; i++) {
            float x = (i + hash(i, 61)) / blades * w;
            float bh = maxH * (0.15f + 0.85f * level)
                    * (0.55f + 0.45f * hash(i, 62));
            float lean = (hash(i, 63) - 0.5f)
                    * w * 0.01f
                    + (float) Math.sin(t * 1.9
                            + i * 0.7) * sway;
            p.setStrokeWidth(Math.max(1.6f,
                    w / 320f));
            p.setColor(alpha(color,
                    0.75f + 0.25f * hash(i, 64)));
            path.reset();
            path.moveTo(x, h);
            path.quadTo(x + lean * 0.4f,
                    h - bh * 0.6f,
                    x + lean, h - bh);
            c.drawPath(path, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    private static int mix(int a, int b, float f) {
        f = clamp(f);
        return Color.rgb(
                (int) (Color.red(a)
                        + (Color.red(b)
                                - Color.red(a)) * f),
                (int) (Color.green(a)
                        + (Color.green(b)
                                - Color.green(a)) * f),
                (int) (Color.blue(a)
                        + (Color.blue(b)
                                - Color.blue(a)) * f));
    }

    private static void tree(Canvas c, Paint p,
            float x, float base, float s, int trunk,
            int leaf, float sway) {
        p.setColor(trunk);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s * 0.09f);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x, base, x + sway, base - s, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(leaf);
        c.drawCircle(x + sway, base - s * 1.15f,
                s * 0.42f, p);
        c.drawCircle(x + sway - s * 0.32f,
                base - s * 0.92f, s * 0.3f, p);
        c.drawCircle(x + sway + s * 0.32f,
                base - s * 0.92f, s * 0.3f, p);
    }

    private static void pine(Canvas c, Paint p,
            Path path, float x, float base, float s,
            int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        for (int i = 0; i < 3; i++) {
            float ww = s * (0.62f - 0.16f * i);
            float yb = base - s * 0.28f * i;
            path.reset();
            path.moveTo(x - ww / 2, yb);
            path.lineTo(x, yb - s * 0.55f);
            path.lineTo(x + ww / 2, yb);
            path.close();
            c.drawPath(path, p);
        }
        c.drawRect(x - s * 0.035f, base - s * 0.12f,
                x + s * 0.035f, base, p);
    }

    // ---------- scenes ----------

    private static void coast(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed, int kind) {
        float shore = horizon + h * 0.10f;
        // distant headland
        ridge(c, p, path, w, horizon + h * 0.01f,
                h * 0.10f, seed,
                shade(0xFF33566B, dark), h * 0.01f);
        // ocean (blue, 3.377)
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF146B9E, dark));
        c.drawRect(0, horizon, w, shore, p);
        p.setColor(shade(0xFF1E8FC4, dark));
        c.drawRect(0, horizon, w,
                horizon + h * 0.035f, p);
        // animated wave bands + foam
        for (int band = 0; band < 4; band++) {
            float y = horizon + h * (0.025f
                    + 0.022f * band);
            float amp = h * 0.004f * (band + 1);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.0022f
                    * (band + 1));
            p.setColor(alpha(0xFFFFFFFF,
                    0.20f + 0.16f * band));
            path.reset();
            for (int x = 0; x <= w; x += 14) {
                float yy = y + (float) Math.sin(
                        x * 0.018 + t * (1.6 + band)
                                + band * 2.1) * amp
                        + (float) Math.sin(
                                t * 0.9 + band)
                        * h * 0.003f;
                if (x == 0) {
                    path.moveTo(x, yy);
                } else {
                    path.lineTo(x, yy);
                }
            }
            c.drawPath(path, p);
        }
        // sailboat drifting
        float bx = ((0.18f + t * 0.006f) % 0.9f) * w;
        float by = horizon + h * 0.045f
                + (float) Math.sin(t * 1.8)
                * h * 0.003f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF6B4A2F, dark));
        path.reset();
        path.moveTo(bx - w * 0.03f, by);
        path.lineTo(bx + w * 0.03f, by);
        path.lineTo(bx + w * 0.02f, by + h * 0.012f);
        path.lineTo(bx - w * 0.02f, by + h * 0.012f);
        path.close();
        c.drawPath(path, p);
        p.setColor(alpha(0xFFFFFFFF, 0.92f));
        path.reset();
        path.moveTo(bx, by - h * 0.055f);
        path.lineTo(bx, by);
        path.lineTo(bx + w * 0.026f, by);
        path.close();
        c.drawPath(path, p);
        path.reset();
        path.moveTo(bx - w * 0.004f, by - h * 0.045f);
        path.lineTo(bx - w * 0.004f, by);
        path.lineTo(bx - w * 0.022f, by);
        path.close();
        c.drawPath(path, p);
        // beach
        p.setColor(shade(0xFFE3C98F, dark));
        path.reset();
        path.moveTo(0, shore);
        for (int x = 0; x <= w; x += 16) {
            path.lineTo(x, shore + (float) Math.sin(
                    x * 0.012 + t * 1.1) * h * 0.004f);
        }
        path.lineTo(w, h);
        path.lineTo(0, h);
        path.close();
        c.drawPath(path, p);
        // wet sand sheen + shells/pebbles
        p.setColor(alpha(0xFFFFFFFF, 0.18f));
        c.drawRect(0, shore, w, shore + h * 0.018f, p);
        for (int i = 0; i < 26; i++) {
            float x = hash(i + seed, 71) * w;
            float y = shore + h * 0.03f
                    + hash(i, 72) * h * 0.10f;
            p.setColor(alpha(shade(
                    i % 3 == 0 ? 0xFFF2E4C8
                            : 0xFFB99B6B, dark), 0.8f));
            c.drawOval(x, y, x + w * 0.008f,
                    y + h * 0.004f, p);
        }
        if (kind == 11) {
            // extra palms swaying on the beach
            for (int i = 0; i < 4; i++) {
                float x = w * (0.08f + 0.16f * i
                        + 0.05f * hash(i + seed, 73));
                if (x > w * 0.55f && x < w * 0.85f) {
                    continue; // landmark space
                }
                palm(c, p, path, x,
                        shore + h * 0.055f,
                        h * (0.10f + 0.03f
                                * hash(i, 74)),
                        dark, t + i);
            }
            // beach umbrella
            float ux = w * 0.30f;
            float uy = shore + h * 0.075f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.003f);
            p.setColor(shade(0xFF8A6A45, dark));
            c.drawLine(ux, uy, ux + w * 0.01f,
                    uy - h * 0.045f, p);
            p.setStyle(Paint.Style.FILL);
            for (int sIdx = 0; sIdx < 6; sIdx++) {
                p.setColor(shade(sIdx % 2 == 0
                        ? 0xFFE4572E : 0xFFF7F3E8,
                        dark));
                c.drawArc(ux - w * 0.055f,
                        uy - h * 0.075f,
                        ux + w * 0.075f,
                        uy - h * 0.015f,
                        180 + sIdx * 30, 30, true, p);
            }
        }
        if (kind == 5) {
            // rotating lighthouse beam from the
            // landmark position
            float lx = w * 0.70f;
            float ly = horizon - h * 0.085f;
            double ang = t * 0.45;
            for (int sIdx = 0; sIdx < 2; sIdx++) {
                double a = ang + sIdx * Math.PI;
                float ex = lx + (float) Math.cos(a)
                        * w * 0.55f;
                float ey = ly + (float) Math.sin(a)
                        * h * 0.10f;
                p.setColor(alpha(0xFFFFE9A8,
                        0.10f + 0.10f * dark));
                path.reset();
                path.moveTo(lx, ly);
                path.lineTo(ex, ey - h * 0.035f);
                path.lineTo(ex, ey + h * 0.035f);
                path.close();
                c.drawPath(path, p);
            }
        }
        // 3.377: blue water laps to the bottom
        // edge behind the battery grass, waves
        // animated, fish + dragonflies.
        foregroundWater(c, p, path, w, h,
                h * 0.928f, dark, t, seed);
    }

    private static void palm(Canvas c, Paint p,
            Path path, float x, float base, float s,
            float dark, float t) {
        float sway = (float) Math.sin(t * 1.3)
                * s * 0.05f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.07f);
        p.setColor(shade(0xFF7A5A38, dark));
        path.reset();
        path.moveTo(x, base);
        path.quadTo(x + s * 0.10f, base - s * 0.6f,
                x + s * 0.22f + sway, base - s);
        c.drawPath(path, p);
        float tx = x + s * 0.22f + sway;
        float ty = base - s;
        p.setStrokeWidth(s * 0.045f);
        p.setColor(shade(0xFF2E7D46, dark));
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * (0.05 + 0.15 * i);
            float ex = tx + (float) Math.cos(a)
                    * s * 0.55f;
            float ey = ty - (float) Math.sin(a)
                    * s * 0.30f + s * 0.16f;
            path.reset();
            path.moveTo(tx, ty);
            path.quadTo(tx + (ex - tx) * 0.6f,
                    ty - s * 0.22f, ex, ey);
            c.drawPath(path, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF5C4326, dark));
        c.drawCircle(tx - s * 0.05f, ty + s * 0.05f,
                s * 0.055f, p);
        c.drawCircle(tx + s * 0.06f, ty + s * 0.07f,
                s * 0.05f, p);
    }

    private static void bayou(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed) {
        ridge(c, p, path, w, horizon,
                h * 0.05f, seed,
                shade(0xFF2C4A3A, dark), h * 0.006f);
        // blue bayou water (3.377)
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF14586E, dark));
        c.drawRect(0, horizon, w, h, p);
        for (int i = 0; i < 22; i++) {
            float y = horizon + h * 0.02f
                    + hash(i + seed, 81) * h * 0.16f;
            float x = ((hash(i, 82) + t * 0.004f
                    * (1 + i % 3)) % 1f) * w;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.002f);
            p.setColor(alpha(0xFFCFE8D8, 0.16f));
            c.drawLine(x, y, x + w * 0.05f, y, p);
        }
        // cypress knees + mossy oaks
        for (int i = 0; i < 5; i++) {
            float x = w * (0.06f + 0.18f * i);
            if (x > w * 0.55f && x < w * 0.85f) {
                continue;
            }
            float base = horizon + h * 0.10f
                    + hash(i + seed, 83) * h * 0.05f;
            tree(c, p, x, base,
                    h * (0.13f + 0.04f * hash(i, 84)),
                    shade(0xFF4A3A28, dark),
                    shade(0xFF33543A, dark),
                    (float) Math.sin(t + i)
                            * w * 0.002f);
            // hanging moss strands swaying
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.002f);
            p.setColor(alpha(shade(0xFF8FA98A, dark),
                    0.7f));
            for (int m = 0; m < 5; m++) {
                float mx = x + (m - 2) * w * 0.018f;
                float sway = (float) Math.sin(
                        t * 1.4 + m + i) * w * 0.004f;
                c.drawLine(mx, base - h * 0.13f,
                        mx + sway, base - h * 0.05f, p);
            }
        }
        foregroundWater(c, p, path, w, h,
                h * 0.928f, dark, t, seed);
        // fireflies
        if (dark > 0.25f) {
            for (int i = 0; i < 16; i++) {
                float x = (hash(i + seed, 85)
                        + 0.02f * (float) Math.sin(
                                t * 0.7 + i)) * w;
                float y = horizon - h * 0.04f
                        + hash(i, 86) * h * 0.16f
                        + (float) Math.cos(t + i * 2)
                        * h * 0.008f;
                float glow = 0.35f + 0.65f
                        * (0.5f + 0.5f * (float)
                                Math.sin(t * 2.4 + i * 3));
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFFFF2A0,
                        glow * dark));
                c.drawCircle(x, y, h * 0.0035f, p);
            }
        }
    }

    private static void city(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed, int kind) {
        float roadTop = horizon + h * 0.085f;
        // far + near skyline layers
        skylineLayer(c, p, w, horizon + h * 0.02f,
                h * 0.20f, seed,
                shade(0xFF46586E, dark), dark, t, false);
        skylineLayer(c, p, w, roadTop,
                h * 0.26f, seed + 9,
                shade(0xFF2B3648, dark), dark, t, true);
        // sidewalk + road
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF8B929C, dark));
        c.drawRect(0, roadTop, w,
                roadTop + h * 0.018f, p);
        p.setColor(shade(0xFF33373D, dark));
        c.drawRect(0, roadTop + h * 0.018f, w, h, p);
        // lane dashes scrolling
        p.setColor(alpha(0xFFF5D76E, 0.85f));
        float dashY = roadTop + h * 0.075f;
        float off = (t * w * 0.05f) % (w * 0.09f);
        for (float x = -off; x < w; x += w * 0.09f) {
            c.drawRect(x, dashY, x + w * 0.045f,
                    dashY + h * 0.006f, p);
        }
        // streetlights
        for (int i = 0; i < 4; i++) {
            float x = w * (0.10f + 0.26f * i);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.003f);
            p.setColor(shade(0xFF22262C, dark));
            c.drawLine(x, roadTop + h * 0.02f, x,
                    roadTop - h * 0.055f, p);
            c.drawLine(x, roadTop - h * 0.055f,
                    x + w * 0.035f,
                    roadTop - h * 0.055f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFE6A0,
                    0.25f + 0.75f * dark));
            c.drawCircle(x + w * 0.038f,
                    roadTop - h * 0.052f,
                    h * 0.006f, p);
            if (dark > 0.3f) {
                p.setColor(alpha(0xFFFFE6A0,
                        0.10f * dark));
                path.reset();
                path.moveTo(x + w * 0.038f,
                        roadTop - h * 0.052f);
                path.lineTo(x - w * 0.01f,
                        roadTop + h * 0.03f);
                path.lineTo(x + w * 0.09f,
                        roadTop + h * 0.03f);
                path.close();
                c.drawPath(path, p);
            }
        }
        // traffic both ways
        car(c, p, ((t * 0.055f) % 1.3f - 0.15f) * w,
                roadTop + h * 0.045f, w, h, dark,
                0xFFE4572E, true);
        car(c, p, (1.15f - (t * 0.042f + 0.4f)
                % 1.3f) * w,
                roadTop + h * 0.105f, w, h, dark,
                0xFF3E7CB1, false);
        car(c, p, ((t * 0.055f + 0.55f) % 1.3f
                - 0.15f) * w,
                roadTop + h * 0.045f, w, h, dark,
                0xFFF2C14E, true);
    }

    private static void skylineLayer(Canvas c,
            Paint p, int w, float base, float maxH,
            int seed, int color, float dark,
            float t, boolean windows) {
        float x = -w * 0.02f;
        int i = 0;
        while (x < w) {
            float bw = w * (0.05f
                    + 0.06f * hash(i + seed, 91));
            float bh = maxH * (0.35f
                    + 0.65f * hash(i + seed, 92));
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            c.drawRect(x, base - bh, x + bw, base, p);
            if (hash(i + seed, 93) > 0.7f) {
                // antenna + blinking beacon
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setColor(color);
                c.drawLine(x + bw / 2, base - bh,
                        x + bw / 2,
                        base - bh - maxH * 0.10f, p);
                p.setStyle(Paint.Style.FILL);
                float blink = (Math.sin(t * 2.2
                        + i * 2.4) > 0.4) ? 1f : 0.15f;
                p.setColor(alpha(0xFFFF4444, blink));
                c.drawCircle(x + bw / 2,
                        base - bh - maxH * 0.10f,
                        3f, p);
            }
            if (windows) {
                int cols = Math.max(2,
                        (int) (bw / (w * 0.016f)));
                int rows = Math.max(3,
                        (int) (bh / (maxH * 0.09f)));
                for (int cx = 0; cx < cols; cx++) {
                    for (int ry = 0; ry < rows; ry++) {
                        float lit = hash(i * 31 + cx * 7
                                + ry * 13 + seed, 94);
                        boolean on = lit > 0.45f
                                - 0.35f * dark;
                        p.setColor(on
                                ? alpha(0xFFFFD98A,
                                        0.35f + 0.6f
                                                * dark)
                                : alpha(0xFF9FB6C9,
                                        0.20f));
                        float wx = x + bw * (cx + 0.5f)
                                / cols;
                        float wy = base - bh
                                + bh * (ry + 0.5f)
                                / rows;
                        c.drawRect(wx - w * 0.0035f,
                                wy - maxH * 0.016f,
                                wx + w * 0.0035f,
                                wy + maxH * 0.016f, p);
                    }
                }
            }
            x += bw + w * 0.008f;
            i++;
        }
    }

    private static void car(Canvas c, Paint p,
            float x, float y, int w, int h,
            float dark, int color, boolean right) {
        float cw = w * 0.11f;
        float ch = h * 0.022f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(color, dark));
        c.drawRoundRect(x, y, x + cw, y + ch,
                ch * 0.4f, ch * 0.4f, p);
        c.drawRoundRect(x + cw * 0.22f, y - ch * 0.75f,
                x + cw * 0.72f, y + ch * 0.2f,
                ch * 0.35f, ch * 0.35f, p);
        p.setColor(alpha(0xFFBFE3F2, 0.85f));
        c.drawRect(x + cw * 0.28f, y - ch * 0.62f,
                x + cw * 0.66f, y - ch * 0.08f, p);
        p.setColor(0xFF14171B);
        c.drawCircle(x + cw * 0.24f, y + ch,
                ch * 0.42f, p);
        c.drawCircle(x + cw * 0.76f, y + ch,
                ch * 0.42f, p);
        // headlight / taillight
        float hx = right ? x + cw : x;
        p.setColor(alpha(0xFFFFF2B0,
                0.35f + 0.65f * dark));
        c.drawCircle(hx, y + ch * 0.45f,
                ch * 0.22f, p);
        if (dark > 0.3f) {
            p.setColor(alpha(0xFFFFF2B0,
                    0.12f * dark));
            Path beam = new Path();
            beam.moveTo(hx, y + ch * 0.45f);
            float dir = right ? 1 : -1;
            beam.lineTo(hx + dir * cw * 0.9f,
                    y - ch * 0.2f);
            beam.lineTo(hx + dir * cw * 0.9f,
                    y + ch * 1.3f);
            beam.close();
            c.drawPath(beam, p);
        }
    }

    private static void gorge(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed) {
        // plateau + canyon walls
        ridge(c, p, path, w, horizon,
                h * 0.07f, seed,
                shade(0xFF7A5A44, dark), h * 0.008f);
        float rim = horizon + h * 0.015f;
        float riverY = h * 0.965f;
        p.setStyle(Paint.Style.FILL);
        // left wall strata
        for (int sIdx = 0; sIdx < 5; sIdx++) {
            p.setColor(shade(sIdx % 2 == 0
                    ? 0xFF9C6B4A : 0xFF7E5238, dark));
            float inset = w * (0.06f + 0.045f * sIdx);
            float y0 = rim + (riverY - rim)
                    * sIdx / 5f;
            float y1 = rim + (riverY - rim)
                    * (sIdx + 1) / 5f;
            path.reset();
            path.moveTo(0, y0);
            path.lineTo(w * 0.30f + inset, y0);
            path.lineTo(w * 0.30f + inset
                    + w * 0.045f, y1);
            path.lineTo(0, y1);
            path.close();
            c.drawPath(path, p);
            path.reset();
            path.moveTo(w, y0);
            path.lineTo(w * 0.70f - inset, y0);
            path.lineTo(w * 0.70f - inset
                    - w * 0.045f, y1);
            path.lineTo(w, y1);
            path.close();
            c.drawPath(path, p);
        }
        // flowing river at the bottom
        p.setColor(shade(0xFF1E8FC4, dark));
        path.reset();
        path.moveTo(w * 0.38f, rim + h * 0.06f);
        path.lineTo(w * 0.62f, rim + h * 0.06f);
        path.lineTo(w * 0.72f, h);
        path.lineTo(w * 0.28f, h);
        path.close();
        c.drawPath(path, p);
        // rapids dashes flowing toward viewer
        for (int i = 0; i < 26; i++) {
            float prog = (hash(i + seed, 101)
                    + t * 0.14f) % 1f;
            float y = rim + h * 0.07f
                    + prog * (h - rim - h * 0.07f);
            float half = w * (0.10f + 0.11f * prog);
            float x = w * 0.5f + (hash(i, 102) - 0.5f)
                    * 2 * half;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.0025f
                    * (0.5f + prog));
            p.setColor(alpha(0xFFFFFFFF,
                    0.25f + 0.5f * prog));
            c.drawLine(x, y, x + w * 0.02f
                    * (0.5f + prog), y, p);
        }
        // 3.377 fish + dragonflies on the river
        fish(c, p, path, w, h, h * 0.90f,
                dark, t, seed);
        dragonflies(c, p, w, h, h * 0.93f,
                dark, t, seed);
        // cottonwoods on the banks
        for (int i = 0; i < 4; i++) {
            float x = w * (0.16f + 0.68f * (i % 2)
                    + 0.05f * hash(i + seed, 103));
            tree(c, p, x, rim + h * 0.02f,
                    h * 0.07f,
                    shade(0xFF5C4630, dark),
                    shade(0xFF4A7A3E, dark),
                    (float) Math.sin(t * 1.5 + i)
                            * w * 0.002f);
        }
    }

    private static void adobe(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed) {
        ridge(c, p, path, w, horizon,
                h * 0.13f, seed,
                shade(0xFF6E5A72, dark), h * 0.02f);
        // plaza ground
        ground(c, p, w, h, horizon,
                shade(0xFFC2A06B, dark));
        p.setColor(alpha(shade(0xFFA9834F, dark),
                0.6f));
        c.drawOval(w * 0.08f, horizon + h * 0.05f,
                w * 0.92f, h * 1.02f, p);
        // village blocks left of landmark
        for (int b = 0; b < 4; b++) {
            float bx = w * (0.04f + 0.13f * b);
            float bw = w * 0.12f;
            float bh = h * (0.05f
                    + 0.035f * hash(b + seed, 111));
            float by = horizon + h * 0.015f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(0xFFB98A5E, dark));
            c.drawRect(bx, by - bh, bx + bw, by, p);
            p.setColor(shade(0xFF9A6F47, dark));
            c.drawRect(bx, by - bh, bx + bw,
                    by - bh + h * 0.008f, p);
            // vigas
            p.setColor(shade(0xFF6E4F30, dark));
            for (int v = 0; v < 4; v++) {
                c.drawCircle(bx + bw * (v + 0.5f) / 4,
                        by - bh + h * 0.016f,
                        h * 0.0035f, p);
            }
            // lit windows + door
            for (int win = 0; win < 3; win++) {
                boolean lit = hash(b * 7 + win, 112)
                        > 0.4f;
                p.setColor(lit
                        ? alpha(0xFFFFD98A,
                                0.4f + 0.6f * dark)
                        : shade(0xFF4A3826, dark));
                c.drawRect(bx + bw * (0.15f
                                + 0.28f * win),
                        by - bh * 0.62f,
                        bx + bw * (0.28f
                                + 0.28f * win),
                        by - bh * 0.38f, p);
            }
            // ladder
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.003f);
            p.setColor(shade(0xFF7A5A38, dark));
            float lx = bx + bw * 0.82f;
            c.drawLine(lx, by, lx - w * 0.012f,
                    by - bh - h * 0.02f, p);
            c.drawLine(lx + w * 0.018f, by,
                    lx + w * 0.006f,
                    by - bh - h * 0.02f, p);
            for (int r = 0; r < 4; r++) {
                float ry = by - bh * r / 3.4f;
                c.drawLine(lx - w * 0.012f * r / 3.4f,
                        ry, lx + w * 0.018f
                                - w * 0.012f * r / 3.4f,
                        ry, p);
            }
            // chimney smoke drifting
            if (b % 2 == 0) {
                for (int sIdx = 0; sIdx < 4; sIdx++) {
                    float prog = (t * 0.16f
                            + sIdx * 0.25f) % 1f;
                    float sx = bx + bw * 0.3f
                            + prog * w * 0.05f;
                    float sy = by - bh - prog * h * 0.07f;
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(alpha(0xFFFFFFFF,
                            0.28f * (1 - prog)));
                    c.drawCircle(sx, sy,
                            h * (0.006f + 0.014f * prog),
                            p);
                }
            }
        }
        // sagebrush + fence
        for (int i = 0; i < 18; i++) {
            float x = hash(i + seed, 113) * w;
            float y = horizon + h * 0.06f
                    + hash(i, 114) * h * 0.12f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(shade(0xFF7D8B6A, dark),
                    0.85f));
            c.drawOval(x, y, x + w * 0.03f,
                    y + h * 0.012f, p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(h * 0.003f);
        p.setColor(shade(0xFF6E5233, dark));
        float fy = horizon + h * 0.115f;
        c.drawLine(0, fy, w * 0.5f, fy + h * 0.01f, p);
        c.drawLine(0, fy + h * 0.018f, w * 0.5f,
                fy + h * 0.028f, p);
        for (int i = 0; i < 7; i++) {
            float x = w * 0.07f * i;
            c.drawLine(x, fy - h * 0.012f
                    + h * 0.0014f * i, x,
                    fy + h * 0.032f
                            + h * 0.0014f * i, p);
        }
    }

    private static void desert(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed, int kind) {
        boolean riverfront = kind == 7;
        // layered mesas / canyon walls
        ridge(c, p, path, w, horizon,
                h * 0.16f, seed,
                shade(0xFFA96A4C, dark), h * 0.01f);
        ridge(c, p, path, w, horizon + h * 0.01f,
                h * 0.09f, seed + 3,
                shade(0xFF8C5138, dark), h * 0.008f);
        // strata lines
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(h * 0.0025f);
        for (int i = 0; i < 4; i++) {
            p.setColor(alpha(shade(0xFFE0B48C, dark),
                    0.35f));
            float y = horizon - h * (0.02f + 0.03f * i);
            c.drawLine(0, y, w, y - h * 0.01f, p);
        }
        if (riverfront) {
            // river under the arch
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(0xFF1E8FC4, dark));
            c.drawRect(0, horizon, w,
                    horizon + h * 0.07f, p);
            for (int i = 0; i < 14; i++) {
                float x = ((hash(i + seed, 121)
                        + t * 0.02f) % 1f) * w;
                float y = horizon + h * 0.015f
                        + hash(i, 122) * h * 0.045f;
                p.setStyle(Paint.Style.STROKE);
                p.setColor(alpha(0xFFFFFFFF, 0.3f));
                c.drawLine(x, y, x + w * 0.04f, y, p);
            }
            ground(c, p, w, h, horizon + h * 0.07f,
                    shade(0xFF7D9B5E, dark));
            foregroundWater(c, p, path, w, h,
                    h * 0.928f, dark, t, seed);
        } else {
            // sand with dune ripples
            ground(c, p, w, h, horizon,
                    shade(0xFFD9A868, dark));
            for (int i = 0; i < 5; i++) {
                float y = horizon + h * (0.03f
                        + 0.035f * i);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.003f);
                p.setColor(alpha(shade(0xFFB9834C,
                        dark), 0.55f));
                path.reset();
                for (int x = 0; x <= w; x += 18) {
                    float yy = y + (float) Math.sin(
                            x * 0.01 + i * 2.2
                                    + t * 0.25)
                            * h * 0.004f;
                    if (x == 0) {
                        path.moveTo(x, yy);
                    } else {
                        path.lineTo(x, yy);
                    }
                }
                c.drawPath(path, p);
            }
        }
        // rocks + scrub
        for (int i = 0; i < 20; i++) {
            float x = hash(i + seed, 123) * w;
            float y = horizon + h * 0.04f
                    + hash(i, 124) * h * 0.14f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(shade(i % 2 == 0
                    ? 0xFF9C6B4A : 0xFF7D8B5A, dark),
                    0.9f));
            c.drawOval(x, y, x + w * (0.015f
                    + 0.02f * hash(i, 125)),
                    y + h * 0.010f, p);
        }
        // saguaros
        if (kind == 4 || kind == 3 || kind == 21) {
            for (int i = 0; i < 4; i++) {
                float x = w * (0.07f + 0.15f * i
                        + 0.04f * hash(i + seed, 126));
                if (x > w * 0.55f && x < w * 0.85f) {
                    continue;
                }
                saguaro(c, p, x,
                        horizon + h * 0.09f
                                + hash(i, 127) * h * 0.04f,
                        h * (0.09f + 0.04f
                                * hash(i, 128)), dark);
            }
        }
        // tumbleweed rolling through
        float twx = ((t * 0.045f) % 1.25f - 0.12f)
                * w;
        float twy = horizon + h * 0.14f
                - Math.abs((float) Math.sin(t * 5))
                * h * 0.018f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(h * 0.002f);
        p.setColor(alpha(shade(0xFFA9834F, dark),
                0.9f));
        for (int i = 0; i < 6; i++) {
            double a = t * 6 + i * Math.PI / 3;
            c.drawLine(
                    twx + (float) Math.cos(a)
                            * w * 0.018f,
                    twy + (float) Math.sin(a)
                            * h * 0.014f,
                    twx - (float) Math.cos(a)
                            * w * 0.018f,
                    twy - (float) Math.sin(a)
                            * h * 0.014f, p);
        }
        // heat shimmer / dust motes
        for (int i = 0; i < 12; i++) {
            float x = ((hash(i + seed, 129)
                    + t * 0.01f) % 1f) * w;
            float y = horizon - h * 0.02f
                    + hash(i, 130) * h * 0.10f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFE9C4, 0.18f));
            c.drawCircle(x, y, h * 0.003f, p);
        }
    }

    private static void saguaro(Canvas c, Paint p,
            float x, float base, float s, float dark) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(shade(0xFF3E7D46, dark));
        p.setStrokeWidth(s * 0.16f);
        c.drawLine(x, base, x, base - s, p);
        p.setStrokeWidth(s * 0.11f);
        c.drawLine(x, base - s * 0.55f,
                x - s * 0.30f, base - s * 0.55f, p);
        c.drawLine(x - s * 0.30f, base - s * 0.55f,
                x - s * 0.30f, base - s * 0.82f, p);
        c.drawLine(x, base - s * 0.68f,
                x + s * 0.30f, base - s * 0.68f, p);
        c.drawLine(x + s * 0.30f, base - s * 0.68f,
                x + s * 0.30f, base - s * 0.95f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFFF2C14E, dark));
        c.drawCircle(x, base - s * 1.04f,
                s * 0.045f, p);
    }

    private static void volcano(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed) {
        ridge(c, p, path, w, horizon,
                h * 0.08f, seed,
                shade(0xFF3E5A4A, dark), h * 0.01f);
        // cone
        float cx = w * 0.42f;
        float top = horizon - h * 0.24f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF4A3F3A, dark));
        path.reset();
        path.moveTo(cx - w * 0.34f, horizon);
        path.lineTo(cx - w * 0.045f, top);
        path.lineTo(cx + w * 0.045f, top);
        path.lineTo(cx + w * 0.34f, horizon);
        path.close();
        c.drawPath(path, p);
        // lava glow + flowing streams
        float glow = 0.6f + 0.4f * (float)
                Math.sin(t * 2.1);
        p.setColor(alpha(0xFFFF6B2E, glow));
        c.drawOval(cx - w * 0.045f, top - h * 0.008f,
                cx + w * 0.045f, top + h * 0.010f, p);
        for (int i = 0; i < 3; i++) {
            float sx = cx + (i - 1) * w * 0.03f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.005f);
            p.setColor(alpha(0xFFFF8C42,
                    0.55f + 0.4f * glow));
            path.reset();
            path.moveTo(sx, top + h * 0.01f);
            for (int seg = 1; seg <= 5; seg++) {
                float prog = seg / 5f;
                path.lineTo(sx + (i - 1) * w * 0.05f
                                * prog
                                + (float) Math.sin(
                                        prog * 9 + i)
                                * w * 0.008f,
                        top + (horizon - top) * prog);
            }
            c.drawPath(path, p);
        }
        // smoke plume
        for (int i = 0; i < 7; i++) {
            float prog = (t * 0.10f + i / 7f) % 1f;
            float sx = cx + prog * w * 0.16f
                    + (float) Math.sin(t + i) * w * 0.01f;
            float sy = top - prog * h * 0.16f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFB8BDC4,
                    0.30f * (1 - prog)));
            c.drawCircle(sx, sy,
                    h * (0.014f + 0.035f * prog), p);
        }
        // lush foreground + palms
        ground(c, p, w, h, horizon,
                shade(0xFF3E6B3A, dark));
        for (int i = 0; i < 4; i++) {
            float x = w * (0.08f + 0.22f * i);
            if (x > w * 0.55f && x < w * 0.85f) {
                continue;
            }
            palm(c, p, path, x,
                    horizon + h * 0.08f,
                    h * 0.10f, dark, t + i * 1.3f);
        }
    }

    private static void geyser(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed) {
        ridge(c, p, path, w, horizon,
                h * 0.11f, seed,
                shade(0xFF4A5E52, dark), h * 0.015f);
        ground(c, p, w, h, horizon,
                shade(0xFFB8A888, dark));
        // mineral terraces
        for (int i = 0; i < 4; i++) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(shade(i % 2 == 0
                    ? 0xFFD8C9A3 : 0xFFC4B088, dark),
                    0.9f));
            float y = horizon + h * (0.02f + 0.03f * i);
            c.drawOval(w * (0.18f - 0.04f * i), y,
                    w * (0.82f + 0.04f * i),
                    y + h * 0.045f, p);
        }
        // pool
        p.setColor(shade(0xFF1E8FC4, dark));
        c.drawOval(w * 0.30f, horizon + h * 0.055f,
                w * 0.70f, horizon + h * 0.115f, p);
        // eruption cycle: 6s, jet for ~2.5s
        float cyc = (t % 6f) / 6f;
        float jet = cyc < 0.42f
                ? (float) Math.sin(cyc / 0.42f
                        * Math.PI) : 0f;
        float gx = w * 0.42f;
        float gy = horizon + h * 0.075f;
        if (jet > 0.02f) {
            for (int i = 0; i < 22; i++) {
                float prog = (t * 0.9f
                        + hash(i + seed, 141)) % 1f;
                float spread = (hash(i, 142) - 0.5f)
                        * w * 0.10f * prog;
                float x = gx + spread;
                float y = gy - jet * h * 0.30f
                        * (float) Math.sin(
                                prog * Math.PI);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFFFFFFF,
                        0.75f * jet * (1 - prog * 0.5f)));
                c.drawCircle(x, y,
                        h * (0.004f + 0.008f * prog), p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.010f);
            p.setColor(alpha(0xFFFFFFFF, 0.65f * jet));
            c.drawLine(gx, gy, gx,
                    gy - jet * h * 0.28f, p);
        }
        // steam wisps always
        for (int i = 0; i < 6; i++) {
            float prog = (t * 0.14f + i / 6f) % 1f;
            float sx = gx + (hash(i, 143) - 0.5f)
                    * w * 0.12f + prog * w * 0.06f;
            float sy = gy - prog * h * 0.12f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF,
                    0.20f * (1 - prog)));
            c.drawCircle(sx, sy,
                    h * (0.012f + 0.025f * prog), p);
        }
        dragonflies(c, p, w, h,
                horizon + h * 0.10f, dark, t, seed);
        // pines around
        for (int i = 0; i < 6; i++) {
            float x = w * (0.05f + 0.16f * i);
            if (x > w * 0.55f && x < w * 0.85f) {
                continue;
            }
            pine(c, p, path, x,
                    horizon + h * 0.05f,
                    h * (0.09f + 0.04f * hash(i, 144)),
                    shade(0xFF2E4A34, dark));
        }
    }

    private static void peaks(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed, int kind,
            float ice) {
        // far + near ranges, snow caps
        ridge(c, p, path, w, horizon,
                h * 0.24f, seed,
                shade(0xFF5A6E8C, dark), h * 0.03f);
        ridge(c, p, path, w, horizon + h * 0.01f,
                h * 0.15f, seed + 5,
                shade(0xFF3E5068, dark), h * 0.02f);
        for (int i = 0; i < 7; i++) {
            float x = w * (0.06f + 0.14f * i);
            float y = horizon - h * (0.10f
                    + 0.11f * hash(i + seed, 151));
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF,
                    0.55f + 0.4f * ice));
            path.reset();
            path.moveTo(x - w * 0.035f, y + h * 0.035f);
            path.lineTo(x, y);
            path.lineTo(x + w * 0.035f, y + h * 0.035f);
            path.lineTo(x + w * 0.012f, y + h * 0.026f);
            path.lineTo(x, y + h * 0.034f);
            path.lineTo(x - w * 0.014f, y + h * 0.024f);
            path.close();
            c.drawPath(path, p);
        }
        if (kind == 14) {
            // waterfall off the dome
            float fx = w * 0.38f;
            float fy = horizon - h * 0.10f;
            for (int i = 0; i < 12; i++) {
                float prog = (t * 0.55f
                        + hash(i + seed, 152)) % 1f;
                float y = fy + prog * h * 0.17f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.003f);
                p.setColor(alpha(0xFFDFF2FF,
                        0.7f * (1 - prog * 0.4f)));
                c.drawLine(fx + (hash(i, 153) - 0.5f)
                                * w * 0.02f, y,
                        fx + (hash(i, 153) - 0.5f)
                                * w * 0.02f,
                        y + h * 0.025f, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF, 0.35f));
            c.drawOval(fx - w * 0.05f,
                    horizon + h * 0.055f,
                    fx + w * 0.05f,
                    horizon + h * 0.085f, p);
        }
        // alpine meadow / lake foreground
        ground(c, p, w, h, horizon,
                shade(0xFF4A6E4E, dark));
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(ice > 0.5f
                ? 0xFFDCE9F2 : 0xFF1E8FC4, dark));
        c.drawOval(w * 0.10f, horizon + h * 0.045f,
                w * 0.90f, horizon + h * 0.16f, p);
        if (ice <= 0.5f) {
            // blue lake water behind the grass
            foregroundWater(c, p, path, w, h,
                    h * 0.928f, dark, t, seed);
        }
        if (ice <= 0.5f) {
            for (int i = 0; i < 12; i++) {
                float x = ((hash(i + seed, 154)
                        + t * 0.008f) % 1f) * w;
                float y = horizon + h * 0.06f
                        + hash(i, 155) * h * 0.08f;
                p.setStyle(Paint.Style.STROKE);
                p.setColor(alpha(0xFFFFFFFF, 0.25f));
                c.drawLine(x, y, x + w * 0.04f, y, p);
            }
        }
        for (int i = 0; i < 7; i++) {
            float x = w * (0.04f + 0.14f * i);
            if (x > w * 0.55f && x < w * 0.85f) {
                continue;
            }
            pine(c, p, path, x,
                    horizon + h * 0.055f,
                    h * (0.08f + 0.05f * hash(i, 156)),
                    shade(0xFF274434, dark));
        }
        // drifting mist band
        for (int i = 0; i < 3; i++) {
            float x = ((hash(i + seed, 157)
                    + t * 0.006f) % 1.2f - 0.1f) * w;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF, 0.10f));
            c.drawOval(x, horizon - h * 0.05f,
                    x + w * 0.45f, horizon, p);
        }
    }

    private static void forest(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed) {
        ridge(c, p, path, w, horizon,
                h * 0.10f, seed,
                shade(0xFF33543F, dark), h * 0.012f);
        ground(c, p, w, h, horizon,
                shade(0xFF2E4A30, dark));
        // layered pine rows, nearer = bigger
        for (int row = 0; row < 3; row++) {
            float base = horizon + h * (0.03f
                    + 0.045f * row);
            float s = h * (0.09f + 0.05f * row);
            int n = 9 - row;
            for (int i = 0; i < n; i++) {
                float x = w * (i + 0.5f
                        + 0.4f * (hash(i + seed,
                                161 + row) - 0.5f)) / n;
                if (row == 2 && x > w * 0.55f
                        && x < w * 0.85f) {
                    continue;
                }
                float sway = (float) Math.sin(
                        t * 1.2 + i + row) * w * 0.0015f;
                pine(c, p, path, x + sway, base,
                        s * (0.8f + 0.4f
                                * hash(i, 164 + row)),
                        shade(row == 2 ? 0xFF1F3A26
                                : 0xFF2A4A32, dark));
            }
        }
        // stream winding through
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(h * 0.016f);
        p.setColor(alpha(shade(0xFF1E8FC4, dark),
                0.8f));
        path.reset();
        path.moveTo(w * 0.30f, horizon + h * 0.01f);
        path.cubicTo(w * 0.42f, horizon + h * 0.07f,
                w * 0.20f, horizon + h * 0.12f,
                w * 0.34f, h);
        c.drawPath(path, p);
        for (int i = 0; i < 10; i++) {
            float prog = (hash(i + seed, 167)
                    + t * 0.10f) % 1f;
            float x = w * (0.30f + 0.10f
                    * (float) Math.sin(prog * 6));
            float y = horizon + h * 0.02f
                    + prog * h * 0.20f;
            p.setStrokeWidth(h * 0.003f);
            p.setColor(alpha(0xFFFFFFFF, 0.5f));
            c.drawLine(x, y, x + w * 0.025f, y, p);
        }
        // blue pond behind the grass (3.377)
        foregroundWater(c, p, path, w, h,
                h * 0.928f, dark, t, seed);
        // falling leaves / fireflies
        for (int i = 0; i < 14; i++) {
            float prog = (hash(i + seed, 168)
                    + t * 0.05f) % 1f;
            float x = (hash(i, 169)
                    + 0.03f * (float) Math.sin(
                            t * 2 + i)) * w;
            float y = horizon - h * 0.10f
                    + prog * h * 0.26f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(dark > 0.4f
                    ? 0xFFFFF2A0 : 0xFFE8A33D,
                    0.75f));
            c.drawOval(x, y, x + w * 0.010f,
                    y + h * 0.006f, p);
        }
    }

    private static void plains(Canvas c, Paint p,
            Path path, int w, int h, float horizon,
            float dark, float t, int seed) {
        // rolling hills
        for (int layer = 0; layer < 3; layer++) {
            float base = horizon + h * 0.03f * layer;
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(layer == 0
                    ? 0xFF8FA85E : layer == 1
                            ? 0xFF7D9B4E : 0xFF6B8A42,
                    dark));
            path.reset();
            path.moveTo(0, h);
            path.lineTo(0, base);
            for (int x = 0; x <= w; x += 16) {
                path.lineTo(x, base
                        - (float) Math.sin(x * 0.006
                                + layer * 2.1 + seed)
                        * h * 0.018f);
            }
            path.lineTo(w, h);
            path.close();
            c.drawPath(path, p);
        }
        // wheat field rows swaying
        for (int i = 0; i < 60; i++) {
            float x = hash(i + seed, 171) * w;
            float y = horizon + h * 0.07f
                    + hash(i, 172) * h * 0.13f;
            float sway = (float) Math.sin(
                    t * 2.0 + x * 0.02) * w * 0.004f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.0025f);
            p.setColor(alpha(shade(0xFFE3C05E, dark),
                    0.85f));
            c.drawLine(x, y, x + sway,
                    y - h * 0.028f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x + sway, y - h * 0.030f,
                    h * 0.004f, p);
        }
        // windmill spinning (landmark is barn at
        // right; windmill left)
        float wx = w * 0.20f;
        float wy = horizon + h * 0.02f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(h * 0.004f);
        p.setColor(shade(0xFF5C4A38, dark));
        c.drawLine(wx - w * 0.03f, wy,
                wx, wy - h * 0.13f, p);
        c.drawLine(wx + w * 0.03f, wy,
                wx, wy - h * 0.13f, p);
        c.drawLine(wx - w * 0.02f, wy - h * 0.06f,
                wx + w * 0.02f, wy - h * 0.06f, p);
        float hubY = wy - h * 0.145f;
        p.setStrokeWidth(h * 0.003f);
        p.setColor(shade(0xFF8B929C, dark));
        for (int i = 0; i < 8; i++) {
            double a = t * 1.8 + i * Math.PI / 4;
            c.drawLine(wx, hubY,
                    wx + (float) Math.cos(a)
                            * w * 0.045f,
                    hubY + (float) Math.sin(a)
                            * h * 0.045f, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF5C4A38, dark));
        c.drawCircle(wx, hubY, h * 0.006f, p);
        // fence + hay bales
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(h * 0.003f);
        p.setColor(shade(0xFF6E5233, dark));
        float fy = horizon + h * 0.10f;
        c.drawLine(0, fy, w, fy + h * 0.015f, p);
        for (int i = 0; i < 9; i++) {
            float x = w * 0.11f * i;
            c.drawLine(x, fy - h * 0.014f
                    + h * 0.0017f * i, x,
                    fy + h * 0.026f
                            + h * 0.0017f * i, p);
        }
        for (int i = 0; i < 3; i++) {
            float x = w * (0.12f + 0.30f * i);
            float y = horizon + h * 0.15f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(0xFFD9B45E, dark));
            c.drawCircle(x, y, h * 0.020f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(alpha(shade(0xFFA9834F, dark),
                    0.7f));
            c.drawCircle(x, y, h * 0.013f, p);
            c.drawCircle(x, y, h * 0.006f, p);
        }
    }
}
