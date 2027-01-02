package app.control.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 3.328 (Tim): "make an icon pack for
 * every icon that appears 3dimensional
 * and holographic and also make the mac
 * icons follow the rainbow spectrum
 * rules".
 *
 * Holographic 3D is an original Control
 * pack (no downloaded artwork): every
 * icon surface that already routes
 * through CustomIcons291 / IconPacks /
 * PersonalIcons325 roads renders a
 * dimensional extruded glyph on a
 * translucent cyan/magenta/yellow
 * interference disc/squircle with bevel,
 * glow and reflection. Ring scanlines
 * stay selected-only (existing globe
 * wireframe); non-ring surfaces get
 * faint interference lines in the tile.
 * Bitmaps are cached by key+glyph+size
 * bucket so ring spin draws bitmaps,
 * never paths per frame.
 *
 * Rainbow spectrum rules (existing):
 * hue order follows item position --
 * main ring LABELS order, Finder
 * sidebar order, app-list index for
 * packages, glyph/detail index
 * otherwise -- spectrumColor(index,
 * count) across the full 360 hue wheel.
 * The Mac personal pack now carries
 * that spectrum color as rim + glow +
 * harmonizing wash over its artwork
 * (PersonalIcons325), artwork still
 * recognizable underneath.
 */
public final class HolographicIcons328 {

    private HolographicIcons328() {
    }

    public static final String PACK_ID =
            "holographic";
    public static final String MARKER =
            "holographic-3d-icons-3.328";
    public static final String MARKER_MAC =
            "mac-spectrum-3.328";
    public static final String MARKER_CLEAN =
            "holo-clean-spectrum-3.329";

    /** Main ring order = spectrum order. */
    static final String[] MAIN_ORDER = {
            "home", "browser", "walkie",
            "apps", "activity",
            "connections", "location",
            "camera", "settings", "wallet",
            "files", "messages",
            "contacts", "dialer"};

    /** Finder sidebar order = spectrum. */
    static final String[] FINDER_ORDER = {
            "downloads", "documents",
            "pictures", "music", "movies",
            "files", "messages",
            "settings", "applications",
            "decompiler", "recents",
            "storage", "home"};

    private static final Map<String, Bitmap>
            cache = new HashMap<>();
    // 3.347 OOM repair: entry-count cap alone was
    // byte-unbounded (384 entries x up to 384px
    // buckets). Cap retained bytes at 24MB.
    private static long cacheBytes347;
    private static final long CACHE_BYTE_CAP_347 =
            12L * 1024 * 1024;

    public static long cacheBytes356() {
        synchronized (cache) { return cacheBytes347; }
    }
    public static void clearCache347() {
        synchronized (cache) {
            cache.clear();
            cacheBytes347 = 0;
        }
    }
    private static final Paint drawPaint =
            new Paint(Paint.ANTI_ALIAS_FLAG
                    | Paint.FILTER_BITMAP_FLAG);
    private static final RectF drawRect =
            new RectF();

    /** Holographic pack applies only when
     *  selected in Themes AND the Custom
     *  icons module is ON (same gate as
     *  the Mac pack). */
    public static boolean selected(
            Context ctx) {
        return ctx != null
                && CustomIcons291.enabled(ctx)
                && PACK_ID.equals(
                        IconPacks.menuPackId(
                                ctx));
    }

    /** Pack-id check for canvas roads
     *  without a Context (drawIcon /
     *  drawGlyph); callers on those roads
     *  already gate the Custom icons
     *  module. */
    public static boolean selectedByPack() {
        return PACK_ID.equals(
                IconPacks.menuPack().id);
    }

    /** Rainbow spectrum color for any
     *  icon key: position in its home
     *  list when known, else stable
     *  detail/glyph index. Same hue
     *  while spinning -- color is tied
     *  to the item, never the screen
     *  slot it passes through. */
    public static int spectrumForKey(
            String key) {
        if (key != null) {
            String k = key.trim()
                    .toLowerCase(Locale.US);
            int slash = k.lastIndexOf('/');
            String last = slash >= 0
                    ? k.substring(slash + 1)
                    : k;
            for (int i = 0;
                    i < MAIN_ORDER.length;
                    i++) {
                if (MAIN_ORDER[i].equals(last)) {
                    return IconPacks
                            .spectrumColor(i,
                                    MAIN_ORDER
                                            .length);
                }
            }
            for (int i = 0;
                    i < FINDER_ORDER.length;
                    i++) {
                if (FINDER_ORDER[i]
                        .equals(last)) {
                    return IconPacks
                            .spectrumColor(i,
                                    FINDER_ORDER
                                            .length);
                }
            }
            return IconPacks
                    .spectrumColorForGlyph(
                            CustomIcons291
                                    .detailIndex(
                                            key));
        }
        return IconPacks.spectrumColor(0, 14);
    }

    static int glyphFor(String key,
            int glyph) {
        if (glyph >= 0) return glyph;
        int fallback = key == null ? 30
                : Math.floorMod(
                        key.hashCode(), 46);
        return CustomIcons291.glyphOf(key,
                fallback);
    }

    /** Cached holographic bitmap. round =
     *  ring disc; else squircle tile
     *  (Finder/settings/actions).
     *  scanlines only off-ring. */
    public static Bitmap bitmap(String key,
            int glyph, int px, boolean round,
            boolean scanlines) {
        return bitmap(key, glyph, px, round,
                scanlines, 0);
    }

    /** 3.329: position spectrum override so
     *  ring/dock hue matches the puck stroke
     *  exactly (item position, holds while
     *  spinning). 0 = key-derived. */
    public static Bitmap bitmap(String key,
            int glyph, int px, boolean round,
            boolean scanlines,
            int spectrumOverride) {
        if (px < 16) px = 16;
        if (px > 384) px = 384;
        int bucket = (px + 15) & ~15;
        int g = glyphFor(key, glyph);
        String cacheKey = (key == null
                ? "glyph/" + g : key)
                + "|" + g + "|" + bucket
                + (round ? "|r" : "|s")
                + (scanlines ? "|l" : "")
                + "|" + spectrumOverride;
        synchronized (cache) {
            Bitmap hit = cache.get(cacheKey);
            if (hit != null) return hit;
        }
        Bitmap bmp = render(key, g, bucket,
                round, scanlines,
                spectrumOverride);
        synchronized (cache) {
            long bytes = (long) bucket * bucket * 4L;
            if (cache.size() > 384
                    || cacheBytes347 + bytes
                            > CACHE_BYTE_CAP_347) {
                cache.clear();
                cacheBytes347 = 0;
            }
            cache.put(cacheKey, bmp);
            cacheBytes347 += bytes;
        }
        return bmp;
    }

    /** Draw holographic icon centred.
     *  False only on bad size. */
    public static boolean draw(Canvas canvas,
            String key, int glyph, float cx,
            float cy, float size, int alpha,
            boolean round,
            boolean scanlines) {
        return draw(canvas, key, glyph, cx,
                cy, size, alpha, round,
                scanlines, 0);
    }

    public static boolean draw(Canvas canvas,
            String key, int glyph, float cx,
            float cy, float size, int alpha,
            boolean round, boolean scanlines,
            int spectrumOverride) {
        if (canvas == null || size <= 0f) {
            return false;
        }
        Bitmap bmp = bitmap(key, glyph,
                Math.round(size), round,
                scanlines, spectrumOverride);
        float half = size / 2f;
        drawPaint.setAlpha(alpha);
        drawRect.set(cx - half, cy - half,
                cx + half, cy + half);
        canvas.drawBitmap(bmp, null,
                drawRect, drawPaint);
        return true;
    }

    private static Bitmap render(String key,
            int glyph, int px, boolean round,
            boolean scanlines,
            int spectrumOverride) {
        Bitmap bmp = Bitmap.createBitmap(px,
                px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float s = px;
        float cx = s / 2f;
        float cy = s / 2f;
        float half = s * 0.44f;
        int spectrum = spectrumOverride != 0
                ? spectrumOverride
                : spectrumForKey(key);
        Paint p = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        Path shape = new Path();
        RectF rect = new RectF(cx - half,
                cy - half, cx + half,
                cy + half);
        if (round) {
            shape.addCircle(cx, cy, half,
                    Path.Direction.CW);
        } else {
            shape.addRoundRect(rect,
                    half * 0.52f, half * 0.52f,
                    Path.Direction.CW);
        }
        // Extrusion: stacked offset copies
        // down-right in deep interference
        // colors = dimensional depth.
        int[] extrude = {
                shade(spectrum, 0.22f),
                shade(spectrum, 0.38f)};
        for (int i = extrude.length;
                i >= 1; i--) {
            float off = s * 0.010f * i;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(extrude[i - 1]);
            c.save();
            c.translate(off, off * 1.25f);
            c.drawPath(shape, p);
            c.restore();
        }
        // Translucent hologram body:
        // cyan -> spectrum -> magenta ->
        // yellow interference gradient.
        // 3.329 cleaner: spectrum hue is
        // dominant; neighbours are small
        // hue shifts of the same spectrum
        // colour, not cyan/magenta/yellow
        // on every icon.
        p.setShader(new LinearGradient(
                cx - half, cy - half,
                cx + half, cy + half,
                new int[]{
                        withAlpha(hueShift(
                                spectrum, -26f),
                                0x8C),
                        withAlpha(spectrum,
                                0xA6),
                        withAlpha(hueShift(
                                spectrum, 26f),
                                0x8C)},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.FILL);
        c.drawPath(shape, p);
        p.setShader(null);
        // Dark glass core so the glyph
        // reads over the interference.
        p.setColor(0xB80A1622);
        RectF core = new RectF(rect);
        core.inset(half * 0.13f,
                half * 0.13f);
        if (round) {
            c.drawCircle(cx, cy,
                    half * 0.87f, p);
        } else {
            c.drawRoundRect(core,
                    half * 0.42f, half * 0.42f,
                    p);
        }
        // 3.329 (Tim): rounded icon with
        // clean globe wireframe lat/long
        // interference in the spectrum hue.
        // Subtle in the cached tile; the
        // selected ring icon gets the
        // denser/brighter globe overlay
        // from RingZoom (selected-only
        // scanlines rule preserved there).
        {
            int save = c.save();
            c.clipPath(shape);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,
                    s * 0.010f));
            // 3.333 (Tim): clean single
            // Location-form globe, faint --
            // ring overlay is the primary.
            p.setColor(withAlpha(spectrum,
                    scanlines ? 0x1E : 0x16));
            float gr = half * 0.92f;
            for (float f : new float[]{
                    0.30f, 0.60f, 0.86f}) {
                c.drawOval(new RectF(
                        cx - gr * f, cy - gr,
                        cx + gr * f, cy + gr),
                        p);
                c.drawOval(new RectF(
                        cx - gr, cy - gr * f,
                        cx + gr, cy + gr * f),
                        p);
            }
            c.restoreToCount(save);
        }
        // Glyph extrusion: magenta/cyan
        // chromatic offsets, deep shadow,
        // then bright spectrum-white face.
        Paint glyphPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        glyphPaint.setStyle(
                Paint.Style.STROKE);
        glyphPaint.setStrokeCap(
                Paint.Cap.ROUND);
        glyphPaint.setStrokeJoin(
                Paint.Join.ROUND);
        glyphPaint.setStrokeWidth(
                Math.max(1.6f, s * 0.072f));
        float glyphSize = s * 0.56f;
        // One soft spectrum-dark offset for
        // depth; no magenta/cyan chromatic
        // copies (3.329 cleaner).
        glyphPaint.setColor(withAlpha(
                shade(spectrum, 0.30f), 0xCC));
        PageGlyphs.drawRaw(c, glyph,
                cx + s * 0.012f,
                cy + s * 0.018f, glyphSize,
                glyphPaint);
        glyphPaint.setColor(blend(spectrum,
                0xFFFFFFFF, 0.72f));
        glyphPaint.setShadowLayer(s * 0.020f,
                0f, 0f, withAlpha(spectrum,
                        0x55));
        PageGlyphs.drawRaw(c, glyph, cx, cy,
                glyphSize, glyphPaint);
        glyphPaint.clearShadowLayer();
        // 3.330 (Tim): no small detail/badge
        // icon overlaying the artwork.
        // Bevel rim: bright top-left,
        // spectrum bottom-right, plus
        // glass reflection sweep.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f,
                s * 0.022f));
        p.setShader(new LinearGradient(
                cx - half, cy - half,
                cx + half, cy + half,
                new int[]{0xE6FFFFFF,
                        spectrum,
                        shade(spectrum, 0.55f)},
                null, Shader.TileMode.CLAMP));
        c.drawPath(shape, p);
        p.setShader(null);
        int save2 = c.save();
        c.clipPath(shape);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x1FFFFFFF);
        Path sweep = new Path();
        sweep.moveTo(cx - half, cy + half);
        sweep.lineTo(cx - half * 0.15f,
                cy - half);
        sweep.lineTo(cx + half * 0.45f,
                cy - half);
        sweep.lineTo(cx - half * 0.35f,
                cy + half);
        sweep.close();
        c.drawPath(sweep, p);
        // Top glass highlight.
        p.setColor(0x1AFFFFFF);
        c.drawOval(new RectF(
                cx - half * 0.72f,
                cy - half * 0.95f,
                cx + half * 0.72f,
                cy - half * 0.25f), p);
        c.restoreToCount(save2);
        return bmp;
    }

    static int hueShift(int color,
            float deg) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[0] = (hsv[0] + deg + 360f)
                % 360f;
        return Color.HSVToColor(hsv);
    }

    static int shade(int color, float f) {
        return Color.rgb(
                (int) (Color.red(color) * f),
                (int) (Color.green(color) * f),
                (int) (Color.blue(color) * f));
    }

    static int withAlpha(int color,
            int alpha) {
        return (alpha << 24)
                | (color & 0x00FFFFFF);
    }

    static int blend(int a, int b, float f) {
        int r = (int) (Color.red(a)
                * (1f - f) + Color.red(b) * f);
        int g = (int) (Color.green(a)
                * (1f - f)
                + Color.green(b) * f);
        int bl = (int) (Color.blue(a)
                * (1f - f)
                + Color.blue(b) * f);
        return Color.rgb(r, g, bl);
    }
}
