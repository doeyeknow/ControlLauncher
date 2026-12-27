/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathEffect;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.lang3.StringUtils;

final class IconPacks {
    private static volatile String appPackId;
    private static volatile String menuPackId;
    private static List<InstalledApps.Entry> spectrumList;
    private static int spectrumGeneration = -1;
    static final MenuPack[] MENU_PACKS = {new MenuPack("mac", "Mac", "Personal Mac icon pack: edited macOS-style artwork, round in the ring, original in Finder. Credits in About.", null, 1.0f, false, false, 0, 0, 0, false, false, false), new MenuPack("holographic", "Holographic 3D", "Every icon rounded dimensional holographic: clean globe wireframe, rainbow spectrum hue by position. Original Control artwork.", null, 1.0f, false, false, 0, 0, 0, false, false, false), new MenuPack("classic", "Classic Line", "The original Control line glyphs in theme ink.", null, 1.0f, false, false, 0, 0, 0, false, false, false), new MenuPack("bold", "Bold Ink", "Heavy filled strokes that read at a glance.", null, 1.9f, false, true, 0, 0, 0, false, false, false), new MenuPack("neon", "Neon Nights", "Glowing sign colors on the night sky.", new int[]{-13110044, -45096, -4784324, -11557889, -7857}, 1.15f, false, false, 0, 0, 0, true, false, false), new MenuPack("sunset", "Sunset Mesa", "Warm desert dusk: coral, amber, rose.", new int[]{-34215, -19641, -1553793, -11930, -3777137}, 1.1f, false, false, 1, -12968402, 110, false, false, false), new MenuPack("ocean", "Deep Ocean", "Cool lagoon blues over a deep disc.", new int[]{-11544344, -12805121, -13110072, -8408321, -13703512}, 1.1f, false, false, 1, -16045500, 130, false, false, false), new MenuPack("forest", "Forest Trail", "Pine, moss and trail-marker greens.", new int[]{-8660854, -12603798, -4726165, -13726862, -1518997}, 1.1f, false, false, 4, -15587044, 130, false, false, false), new MenuPack("candy", "Candy Pop", "Saturated sweets on pastel discs.", new int[]{-45189, -7712769, -16729895, -30208, -16725933}, 1.25f, false, true, 1, -7186, 190, false, false, false), new MenuPack("blueprint", "Blueprint", "Drafting-table dashes on blueprint blue.", new int[]{-2691841}, 0.95f, true, false, 2, -15448194, NfcShare.INS_COMMIT, false, false, true), new MenuPack("golden", "Golden Hour", "Gilded glyphs inside a thin gold ring.", new int[]{-868018, -1529539, -9846, -2519509, -532342}, 1.05f, false, false, 5, -868018, 220, false, false, false), new MenuPack("papercut", "Paper Cut", "Filled silhouettes with a cut-paper shadow.", new int[]{-38070, -13712202, -15043, -9673729, -1095825}, 1.35f, false, true, 3, -1, 36, false, true, false)};
    static final AppPack[] APP_PACKS = {new AppPack("original", "Original", "App icons exactly as their makers drew them.", 0), new AppPack("circle", "Circle Crop", "Every icon clipped to a clean circle.", 1), new AppPack("squircle", "Squircle", "Soft superellipse corners, uniform grid.", 2), new AppPack("rounded", "Rounded Square", "Gentle corners on a square tile.", 3), new AppPack("diamond", "Diamond", "Icons turned on point, gem-cut.", 4), new AppPack("hexagon", "Hexagon", "Honeycomb cells across the ring.", 5), new AppPack("teardrop", "Teardrop", "One sharp corner, three round.", 6), new AppPack("ring", "Ring Frame", "Circle crop inside an accent ring.", 7), new AppPack("boldframe", "Bold Frame", "Rounded tile with a thick ink border.", 8), new AppPack("shadowcard", "Shadow Card", "Icons lifted on a soft-shadow card.", 9), new AppPack("glyph-spectrum", "Spectrum Glyphs", "Redrawn category glyphs, spectrum ink on a dark tile.", 2, 1), new AppPack("glyph-neon", "Neon Glyphs", "Redrawn category glyphs as glowing neon signs.", 2, 2), new AppPack("glyph-mesa", "Mesa Glyphs", "Redrawn category glyphs in desert dusk colors.", 2, 3), new AppPack("glyph-ocean", "Ocean Glyphs", "Redrawn category glyphs in lagoon blues.", 2, 4), new AppPack("glyph-candy", "Candy Glyphs", "Redrawn category glyphs, saturated on pastel.", 2, 5), new AppPack("glyph-ios", "iOS-Style Glyphs", "Glossy gradient tiles, white glyphs, soft highlight.", 3, 6), new AppPack("glyph-win95", "Windows 95-Style", "Gray beveled tiles, navy title strip, chunky glyphs.", 0, 7), new AppPack("glyph-blackberry", "BlackBerry-Style", "Dark tiles, silver ring, red accent dot.", 1, 8), new AppPack("glyph-android", "Android-Style", "Flat material tiles, bold white glyphs.", 1, 9), new AppPack("glyph-pixel", "Pixelated Glyphs", "Chunky pixel-grid glyphs on a dark tile.", 0, 10)};
    private static volatile boolean spectrum = true;
    private static final Paint BACK_PAINT = new Paint(1);
    private static final int[] SPECTRUM_TABLE = buildSpectrum();
    private static final Path BACK_PATH = new Path();
    private static final RectF BACK_RECT = new RectF();
    private static final HashMap<String, Integer> spectrumIndex = new HashMap<>();

    private IconPacks() {
    }

    static final class MenuPack {
        final int backing;
        final int backingAlpha;
        final int backingColor;
        final String blurb;
        final boolean dash;
        final boolean fill;
        final boolean glow;
        final String id;
        final String name;
        final boolean offsetShadow;
        final int[] palette;
        final boolean squareCap;
        final float strokeFactor;

        MenuPack(String str, String str2, String str3, int[] iArr, float f, boolean z, boolean z2, int i, int i2, int i3, boolean z3, boolean z4, boolean z5) {
            this.id = str;
            this.name = str2;
            this.blurb = str3;
            this.palette = iArr;
            this.strokeFactor = f;
            this.squareCap = z;
            this.fill = z2;
            this.backing = i;
            this.backingColor = i2;
            this.backingAlpha = i3;
            this.glow = z3;
            this.offsetShadow = z4;
            this.dash = z5;
        }
    }

    static final class AppPack {
        final String blurb;
        final String id;
        final int imageStyle;
        final String name;
        final int shape;

        AppPack(String str, String str2, String str3, int i) {
            this(str, str2, str3, i, 0);
        }

        AppPack(String str, String str2, String str3, int i, int i2) {
            this.id = str;
            this.name = str2;
            this.blurb = str3;
            this.shape = i;
            this.imageStyle = i2;
        }
    }

    static boolean spectrumEnabled() {
        return spectrum;
    }

    static boolean spectrumEnabled(Context context) {
        spectrum = Prefs.get(context).getBoolean(Prefs.KEY_ICON_SPECTRUM, true);
        return spectrum;
    }

    // 3.331 (Tim): Wireframe globe Themes
    // option, default ON, works on every
    // icon style (Mac/Holographic/Classic/
    // all packs), independent of the Custom
    // icons module. OFF = clean artwork.
    private static Boolean wireframeGlobe;

    static boolean wireframeGlobeEnabled(
            Context context) {
        Boolean cached = wireframeGlobe;
        if (cached != null) {
            return cached.booleanValue();
        }
        boolean on = context == null || Prefs
                .get(context).getBoolean(
                        Prefs.KEY_ICON_WIREFRAME_GLOBE,
                        true);
        wireframeGlobe = Boolean.valueOf(on);
        return on;
    }

    static void setWireframeGlobe(
            Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(
                Prefs.KEY_ICON_WIREFRAME_GLOBE,
                z).apply();
        wireframeGlobe = Boolean.valueOf(z);
    }

    // 3.335 (Tim): Wiggle Stereoscopy
    // Themes mode, default ON, ring uses
    // it. Rapidly alternate 3 views at
    // slightly different horizontal
    // angles (eye distance), locked loop
    // 10-15 fps, each angle ~0.07-0.1s;
    // brain reads depth/parallax pop.
    // Works on all icon styles; OFF =
    // clean still ring.
    private static Boolean wiggleOn;
    private static int wiggleRate = -1;
    private static int wiggleRateX10 = -1;
    private static int wiggleAmp = -1;

    static boolean wiggleEnabled(
            Context context) {
        Boolean cached = wiggleOn;
        if (cached != null) {
            return cached.booleanValue();
        }
        boolean on = context == null || Prefs
                .get(context).getBoolean(
                        Prefs.KEY_WIGGLE_STEREOSCOPY,
                        true);
        wiggleOn = Boolean.valueOf(on);
        return on;
    }

    static void setWiggle(Context context,
            boolean z) {
        Prefs.get(context).edit().putBoolean(
                Prefs.KEY_WIGGLE_STEREOSCOPY,
                z).apply();
        wiggleOn = Boolean.valueOf(z);
    }

    /** 3.337 (Tim): rate slider
     *  10-100 fps in tenths, default
     *  12.0. Migrates the old 10/12/15
     *  choice. Visible steps are capped
     *  by the display refresh rate (and
     *  the ring redraw interval follows
     *  the rate); above refresh the
     *  steps alias to a beat drift. */
    static int wiggleRateTenths337(
            Context context) {
        if (wiggleRateX10 < 0) {
            if (context == null) {
                wiggleRateX10 = 120;
            } else {
                int x10 = Prefs.get(context)
                        .getInt(Prefs
                                .KEY_WIGGLE_RATE_FPS_X10,
                                -1);
                if (x10 < 0) {
                    x10 = Prefs.get(context)
                            .getInt(Prefs
                                    .KEY_WIGGLE_RATE_FPS,
                                    12) * 10;
                }
                wiggleRateX10 = x10;
            }
        }
        return Math.max(100,
                Math.min(1000, wiggleRateX10));
    }

    static float wiggleRateFpsFloat337(
            Context context) {
        return wiggleRateTenths337(context)
                / 10f;
    }

    static void setWiggleRateTenths337(
            Context context, int tenths) {
        int v = Math.max(100,
                Math.min(1000, tenths));
        Prefs.get(context).edit().putInt(
                Prefs.KEY_WIGGLE_RATE_FPS_X10,
                v).apply();
        wiggleRateX10 = v;
        wiggleRate = Math.round(v / 10f);
    }

    /** Rate fps rounded, clamp 10-100. */
    static int wiggleRateFps(
            Context context) {
        return Math.max(10, Math.min(100,
                Math.round(
                        wiggleRateFpsFloat337(
                                context))));
    }

    static void setWiggleRateFps(
            Context context, int fps) {
        setWiggleRateTenths337(context,
                Math.max(10,
                        Math.min(100, fps))
                        * 10);
    }

    /** Amplitude dp, default 4, clamp 0-10. */
    static int wiggleAmplitudeDp(
            Context context) {
        if (wiggleAmp < 0) {
            wiggleAmp = context == null ? 3
                    : Prefs.get(context).getInt(
                            Prefs.KEY_WIGGLE_AMPLITUDE_DP,
                            3);
        }
        return Math.max(0,
                Math.min(10, wiggleAmp));
    }

    static void setWiggleAmplitudeDp(
            Context context, int dp) {
        int v = Math.max(0,
                Math.min(10, dp));
        Prefs.get(context).edit().putInt(
                Prefs.KEY_WIGGLE_AMPLITUDE_DP,
                v).apply();
        wiggleAmp = v;
    }

    /** Pure 3.335: wiggle view index
     *  ping-pong -1,0,+1,0 locked loop,
     *  each angle held 1000/rate ms
     *  (10fps=100ms, 15fps=67ms). */
    public static float wiggleView335(
            long nowMs, int rateFps) {
        return wiggleView337(nowMs,
                (float) rateFps);
    }

    /** Pure 3.337: same ping-pong at a
     *  continuous 10-100 fps rate. */
    public static float wiggleView337(
            long nowMs, float rateFps) {
        float rate = Math.max(10f,
                Math.min(100f,
                        Float.isFinite(rateFps)
                                ? rateFps
                                : 12f));
        long stepMs = Math.max(1L,
                Math.round(1000.0 / rate));
        long idx = (nowMs / stepMs) % 4L;
        if (idx < 0) idx += 4L;
        return idx == 0 ? -1f
                : idx == 2 ? 1f : 0f;
    }

    static String wiggleMarker335() {
        return "wiggle-stereoscopy-3.335 wiggle-in-ring-3.336 wiggle-selected-only-3.337 wiggle-rate-slider-3.337";
    }

    // 3.335 (Tim): Wiggle modes selector.
    // off/classic, wireframe-stereowiggle
    // (globe layers wiggle, icons still),
    // wireframe-icon (both wiggle
    // together, default), wireframe-icon-
    // depth (wireframe foreground, depth
    // icon background, opposite parallax).
    public static final String
            WIGGLE_OFF = "off";
    public static final String
            WIGGLE_WIREFRAME =
            "wireframe-stereowiggle";
    public static final String
            WIGGLE_BOTH = "wireframe-icon";
    public static final String
            WIGGLE_DEPTH =
            "wireframe-icon-depth";
    private static String wiggleMode;

    static String wiggleMode335(
            Context context) {
        if (wiggleMode == null) {
            String m = context == null
                    ? WIGGLE_BOTH
                    : Prefs.get(context)
                            .getString(
                                    Prefs.KEY_WIGGLE_MODE,
                                    null);
            if (m == null) {
                // Migrate the on/off toggle:
                // explicit off stays off,
                // otherwise default both.
                m = wiggleEnabled(context)
                        ? WIGGLE_BOTH
                        : WIGGLE_OFF;
            }
            wiggleMode = m;
        }
        return wiggleMode;
    }

    static void setWiggleMode335(
            Context context, String mode) {
        String m = WIGGLE_WIREFRAME.equals(mode)
                || WIGGLE_DEPTH.equals(mode)
                || WIGGLE_OFF.equals(mode)
                ? mode : WIGGLE_BOTH;
        Prefs.get(context).edit()
                .putString(Prefs.KEY_WIGGLE_MODE,
                        m)
                .putBoolean(
                        Prefs.KEY_WIGGLE_STEREOSCOPY,
                        !WIGGLE_OFF.equals(m))
                .apply();
        wiggleMode = m;
        wiggleOn = Boolean.valueOf(
                !WIGGLE_OFF.equals(m));
    }

    /** Current wiggle offset in dp
     *  (view x amplitude), 0 when off. */
    static float wiggleOffsetDp335(
            Context context, long nowMs) {
        if (WIGGLE_OFF.equals(
                wiggleMode335(context))) {
            return 0f;
        }
        return wiggleView337(nowMs,
                wiggleRateFpsFloat337(context))
                * wiggleAmplitudeDp(context);
    }

    static void setSpectrum(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_ICON_SPECTRUM, z).apply();
        spectrum = z;
    }

    private static int[] buildSpectrum() {
        int[] iArr = new int[360];
        float[] fArr = {SkyCycle.ICE_SOLID_C, 0.85f, 1.0f};
        for (int i = 0; i < 360; i++) {
            fArr[0] = i;
            iArr[i] = Color.HSVToColor(fArr);
        }
        return iArr;
    }

    static int spectrumColor(int i, int i2) {
        int iMax = Math.max(1, i2);
        return SPECTRUM_TABLE[(((((i % iMax) + iMax) % iMax) * 360) / iMax) % 360];
    }

    static int spectrumColorForGlyph(int i) {
        return spectrumColor(Math.max(0, i), 46);
    }

    static String menuPackId(Context context) {
        // 3.327: personal build defaults to the
        // Mac pack (its 3.325/326 look); shipping
        // builds without the pack default Classic.
        // An explicit Themes choice always wins.
        String string = Prefs.get(context).getString(Prefs.KEY_MENU_ICON_PACK,
                PersonalIcons325.present(context) ? PersonalIcons325.PACK_ID : "classic");
        // 3.339 public: a saved Mac choice from a
        // personal build migrates to Classic when
        // the personal pack is not in this APK
        // (public-recreated-icons-3.339).
        if (PersonalIcons325.PACK_ID.equals(string)
                && !PersonalIcons325.present(context)) {
            string = "classic";
        }
        menuPackId = string;
        return string;
    }

    static String appPackId(Context context) {
        String string = Prefs.get(context).getString(Prefs.KEY_APP_ICON_PACK, "original");
        appPackId = string;
        return string;
    }

    static void setMenuPack(Context context, String str) {
        Prefs.get(context).edit().putString(Prefs.KEY_MENU_ICON_PACK, str).apply();
        menuPackId = str;
    }

    static void setAppPack(Context context, String str) {
        Prefs.get(context).edit().putString(Prefs.KEY_APP_ICON_PACK, str).apply();
        appPackId = str;
    }

    static MenuPack menuPack() {
        String str = menuPackId;
        if (str != null) {
            for (MenuPack menuPack : MENU_PACKS) {
                if (menuPack.id.equals(str)) {
                    return menuPack;
                }
            }
        }
        return MENU_PACKS[0];
    }

    static AppPack appPack() {
        String str = appPackId;
        if (str != null) {
            for (AppPack appPack : APP_PACKS) {
                if (appPack.id.equals(str)) {
                    return appPack;
                }
            }
        }
        return APP_PACKS[0];
    }

    static void init(Context context) {
        menuPackId(context);
        appPackId(context);
        spectrumEnabled(context);
    }

    static void drawGlyph(Canvas canvas, int i, float f, float f2, float f3, Paint paint) {
        drawGlyph(canvas, menuPack(), i, f, f2, f3, paint, spectrum ? spectrumColorForGlyph(i) : 0);
    }

    static void drawGlyph(Canvas canvas, int i, float f, float f2, float f3, Paint paint, int i2, int i3) {
        drawGlyph(canvas, menuPack(), i, f, f2, f3, paint, spectrum ? spectrumColor(i2, i3) : 0);
    }

    static void drawGlyph(Canvas canvas, MenuPack menuPack, int i, float f, float f2, float f3, Paint paint) {
        drawGlyph(canvas, menuPack, i, f, f2, f3, paint, 0);
    }

    private static void drawGlyph(Canvas canvas, MenuPack menuPack, int i, float f, float f2, float f3, Paint paint, int i2) {
        // 3.328 Holographic 3D: every glyph
        // road (ring, camera, search nearby,
        // editor, walkie, messages) renders
        // the dimensional holographic tile.
        // No scanlines here -- ring keeps
        // selected-only globe wireframe.
        if (HolographicIcons328.PACK_ID.equals(menuPack.id) && i >= 0) {
            HolographicIcons328.draw(canvas, "glyph/" + i, i, f, f2, f3 * 1.55f, paint.getAlpha(), true, false);
            return;
        }
        if (menuPack.backing != 0) {
            Paint paint2 = BACK_PAINT;
            paint2.setColor(menuPack.backingColor);
            paint2.setAlpha(menuPack.backingAlpha);
            if (menuPack.backing == 5) {
                paint2.setStyle(Paint.Style.STROKE);
                paint2.setStrokeWidth(Math.max(1.2f, 0.045f * f3));
            } else {
                paint2.setStyle(Paint.Style.FILL);
            }
            canvas.drawPath(backingPath(menuPack.backing, f, f2, 0.6f * f3), paint2);
        }
        int color = paint.getColor();
        int alpha = paint.getAlpha();
        float strokeWidth = paint.getStrokeWidth();
        Paint.Style style = paint.getStyle();
        Paint.Cap strokeCap = paint.getStrokeCap();
        PathEffect pathEffect = paint.getPathEffect();
        if (menuPack.palette != null && i >= 0) {
            paint.setColor(menuPack.palette[Math.abs(i) % menuPack.palette.length]);
            paint.setAlpha(alpha);
        }
        if (i2 != 0) {
            paint.setColor(i2);
            paint.setAlpha(alpha);
        }
        paint.setStrokeWidth(menuPack.strokeFactor * strokeWidth);
        if (menuPack.squareCap) {
            paint.setStrokeCap(Paint.Cap.SQUARE);
        }
        if (menuPack.fill) {
            paint.setStyle(Paint.Style.FILL_AND_STROKE);
        }
        if (menuPack.dash) {
            float fMax = Math.max(2.0f, 0.09f * f3);
            paint.setPathEffect(new DashPathEffect(new float[]{fMax, 0.55f * fMax}, SkyCycle.ICE_SOLID_C));
        }
        if (menuPack.glow) {
            paint.setShadowLayer(0.16f * f3, SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, paint.getColor());
        }
        if (menuPack.offsetShadow) {
            int color2 = paint.getColor();
            paint.setColor(1711276032);
            PageGlyphs.drawRaw(canvas, i, f + (0.055f * f3), f2 + (0.07f * f3), f3, paint);
            paint.setColor(color2);
            paint.setAlpha(alpha);
        }
        PageGlyphs.drawRaw(canvas, i, f, f2, f3, paint);
        paint.setColor(color);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(strokeWidth);
        paint.setStyle(style);
        paint.setStrokeCap(strokeCap);
        paint.setPathEffect(pathEffect);
        paint.clearShadowLayer();
    }

    private static Path backingPath(int i, float f, float f2, float f3) {
        Path path = BACK_PATH;
        path.reset();
        switch (i) {
            case 2:
                // 3.330: no square backing behind
                // ring glyphs; round disc only.
                path.addCircle(f, f2, f3, Path.Direction.CW);
                return path;
            case 3:
                float f5 = f3 * 1.08f;
                path.moveTo(f, f2 - f5);
                path.lineTo(f + f5, f2);
                path.lineTo(f, f2 + f5);
                path.lineTo(f - f5, f2);
                path.close();
                return path;
            case 4:
                for (int i2 = 0; i2 < 6; i2++) {
                    double d = ((double) i2) * 1.0471975511965976d;
                    float fCos = (((float) Math.cos(d)) * f3 * 1.05f) + f;
                    float fSin = (((float) Math.sin(d)) * f3 * 1.05f) + f2;
                    if (i2 == 0) {
                        path.moveTo(fCos, fSin);
                    } else {
                        path.lineTo(fCos, fSin);
                    }
                }
                path.close();
                return path;
            default:
                path.addCircle(f, f2, f3, Path.Direction.CW);
                return path;
        }
    }

    static int spectrumColorForPackage(Context context, String str) {
        int iSpectrumColor;
        if (str == null || str.isEmpty() || context == null) {
            return spectrumColor(0, 1);
        }
        if (str.endsWith(".clone")) {
            str = str.substring(0, str.length() - 6);
        }
        int generation = AppListStore.snapshotGeneration();
        // 3.324: fast path -- index already built
        // for this snapshot generation: lookup
        // only. Was InstalledApps.all() (a fresh
        // ArrayList copy of the whole app list,
        // synchronized) on EVERY puck EVERY frame.
        synchronized (spectrumIndex) {
            if (spectrumGeneration == generation
                    && spectrumList != null
                    && !spectrumList.isEmpty()
                    && spectrumIndex.size()
                            == spectrumList.size()) {
                Integer hit = spectrumIndex.get(str);
                return spectrumColor(hit == null
                        ? spectrumList.size() - 1
                        : hit.intValue(),
                        spectrumList.size());
            }
        }
        List<InstalledApps.Entry> listAll = InstalledApps.all(context);
        if (listAll == null || listAll.isEmpty()) {
            return spectrumColor(0, 1);
        }
        synchronized (spectrumIndex) {
            // 3.323: cached() returns a fresh copy each call, so
            // identity never hit and the index rebuilt per puck/frame.
            if (spectrumGeneration != generation || spectrumIndex.size() != listAll.size()) {
                spectrumGeneration = generation;
                spectrumList = listAll;
                spectrumIndex.clear();
                for (int i = 0; i < listAll.size(); i++) {
                    spectrumIndex.put(listAll.get(i).pkg, Integer.valueOf(i));
                }
            }
            Integer num = spectrumIndex.get(str);
            iSpectrumColor = spectrumColor(num == null ? listAll.size() - 1 : num.intValue(), listAll.size());
        }
        return iSpectrumColor;
    }

    static Drawable wrapAppIcon(Context context, Drawable drawable) {
        return wrapAppIcon(context, drawable, null);
    }

    static Drawable wrapAppIcon(Context context, Drawable drawable, String str) {
        if (drawable == null) {
            return null;
        }
        AppPack appPack = APP_PACKS[0];
        String strAppPackId = appPackId(context);
        for (AppPack appPack2 : APP_PACKS) {
            if (appPack2.id.equals(strAppPackId)) {
                appPack = appPack2;
            }
        }
        boolean zSpectrumEnabled = spectrumEnabled(context);
        int iSpectrumColorForPackage = zSpectrumEnabled ? spectrumColorForPackage(context, str) : 0;
        // 3.328: Holographic 3D menu pack
        // also styles installed-app icons:
        // circle clip, interference wash,
        // spectrum rim by app-list index.
        if (HolographicIcons328.selected(context)) {
            int rim328 = iSpectrumColorForPackage != 0 ? iSpectrumColorForPackage
                    : spectrumColorForPackage(context, str);
            return new MaskedIcon(drawable, 7, rim328);
        }
        if (appPack.imageStyle == 0 || str == null || str.isEmpty()) {
            return (appPack.shape != 0 || zSpectrumEnabled) ? new MaskedIcon(drawable, appPack.shape, iSpectrumColorForPackage) : drawable;
        }
        int iGlyphForApp = glyphForApp(context, str);
        if (iGlyphForApp >= 0) {
            return new GlyphIcon(iGlyphForApp, appPack.imageStyle, iSpectrumColorForPackage);
        }
        return new MaskedIcon(drawable, appPack.shape, iSpectrumColorForPackage);
    }

    static Path appShapePath(int i, RectF rectF) {
        Path path = new Path();
        float fCenterX = rectF.centerX();
        float fCenterY = rectF.centerY();
        float fMin = Math.min(rectF.width(), rectF.height()) / 2.0f;
        switch (i) {
            case 1:
            case 7:
                path.addCircle(fCenterX, fCenterY, fMin, Path.Direction.CW);
                return path;
            case 2:
                float f = fMin * 0.72f;
                path.addRoundRect(rectF, f, f, Path.Direction.CW);
                return path;
            case 3:
            case 8:
            case 9:
                float f2 = fMin * 0.34f;
                path.addRoundRect(rectF, f2, f2, Path.Direction.CW);
                return path;
            case 4:
                path.moveTo(fCenterX, rectF.top);
                path.lineTo(rectF.right, fCenterY);
                path.lineTo(fCenterX, rectF.bottom);
                path.lineTo(rectF.left, fCenterY);
                path.close();
                return path;
            case 5:
                for (int i2 = 0; i2 < 6; i2++) {
                    double d = (((double) i2) * 1.0471975511965976d) - 1.5707963267948966d;
                    float fCos = (((float) Math.cos(d)) * fMin) + fCenterX;
                    float fSin = (((float) Math.sin(d)) * fMin) + fCenterY;
                    if (i2 == 0) {
                        path.moveTo(fCos, fSin);
                    } else {
                        path.lineTo(fCos, fSin);
                    }
                }
                path.close();
                return path;
            case 6:
                float f3 = fMin * 0.62f;
                path.moveTo(rectF.right, rectF.top);
                path.lineTo(rectF.right, rectF.bottom - f3);
                path.quadTo(rectF.right, rectF.bottom, rectF.right - f3, rectF.bottom);
                path.lineTo(rectF.left + f3, rectF.bottom);
                path.quadTo(rectF.left, rectF.bottom, rectF.left, rectF.bottom - f3);
                path.lineTo(rectF.left, rectF.top + f3);
                path.quadTo(rectF.left, rectF.top, rectF.left + f3, rectF.top);
                path.close();
                return path;
            default:
                path.addRect(rectF, Path.Direction.CW);
                return path;
        }
    }

    static final class MaskedIcon extends Drawable {
        private int alpha;
        private final int borderColor;
        private final Drawable inner;
        private final int shape;

        MaskedIcon(Drawable drawable, int i) {
            this(drawable, i, 0);
        }

        MaskedIcon(Drawable drawable, int i, int i2) {
            this.alpha = 255;
            this.inner = drawable;
            this.shape = i;
            this.borderColor = i2;
        }

        @Override // android.graphics.drawable.Drawable
        public void draw(Canvas canvas) {
            int i;
            Rect bounds = getBounds();
            if (bounds.isEmpty()) {
                return;
            }
            RectF rectF = new RectF(bounds);
            float f = 0.055f;
            float fMin = this.shape == 9 ? Math.min(bounds.width(), bounds.height()) * 0.055f : 0.0f;
            if (this.borderColor != 0) {
                fMin = Math.max(fMin, Math.min(bounds.width(), bounds.height()) * 0.035f);
            }
            rectF.inset(fMin, fMin);
            Path pathAppShapePath = IconPacks.appShapePath(this.shape == 0 ? 1 : this.shape, rectF);
            if (this.shape == 9) {
                Paint paint = new Paint(1);
                paint.setColor(1426063360);
                canvas.save();
                canvas.translate(SkyCycle.ICE_SOLID_C, fMin * 0.9f);
                canvas.drawPath(pathAppShapePath, paint);
                canvas.restore();
            }
            int iSave = canvas.save();
            canvas.clipPath(pathAppShapePath);
            float f2 = (this.shape == 4 || this.shape == 5) ? 1.18f : 1.02f;
            int iWidth = (int) (bounds.width() * f2);
            int iHeight = (int) (bounds.height() * f2);
            int iCenterX = bounds.centerX() - (iWidth / 2);
            int iCenterY = bounds.centerY() - (iHeight / 2);
            this.inner.setBounds(iCenterX, iCenterY, iWidth + iCenterX, iHeight + iCenterY);
            this.inner.setAlpha(this.alpha);
            this.inner.draw(canvas);
            canvas.restoreToCount(iSave);
            if (this.shape == 7 || this.shape == 8 || this.borderColor != 0) {
                Paint paint2 = new Paint(1);
                paint2.setStyle(Paint.Style.STROKE);
                if (this.borderColor != 0) {
                    i = this.borderColor;
                } else {
                    i = this.shape == 7 ? Ui.ACCENT : Ui.TEXT;
                }
                paint2.setColor(i);
                paint2.setAlpha(this.alpha);
                float fMin2 = Math.min(bounds.width(), bounds.height());
                if (this.borderColor != 0) {
                    f = 0.07f;
                } else if (this.shape != 7) {
                    f = 0.085f;
                }
                paint2.setStrokeWidth(fMin2 * f);
                RectF rectF2 = new RectF(rectF);
                float strokeWidth = paint2.getStrokeWidth() / 2.0f;
                rectF2.inset(strokeWidth, strokeWidth);
                canvas.drawPath(IconPacks.appShapePath(this.shape != 0 ? this.shape : 1, rectF2), paint2);
            }
        }

        @Override // android.graphics.drawable.Drawable
        public void setAlpha(int i) {
            this.alpha = i;
        }

        @Override // android.graphics.drawable.Drawable
        public void setColorFilter(ColorFilter colorFilter) {
            this.inner.setColorFilter(colorFilter);
        }

        @Override // android.graphics.drawable.Drawable
        public int getOpacity() {
            return -3;
        }

        @Override // android.graphics.drawable.Drawable
        public int getIntrinsicWidth() {
            return this.inner.getIntrinsicWidth();
        }

        @Override // android.graphics.drawable.Drawable
        public int getIntrinsicHeight() {
            return this.inner.getIntrinsicHeight();
        }
    }

    static int glyphForApp(Context context, String str) {
        String str2 = "";
        try {
            List<InstalledApps.Entry> listAll = InstalledApps.all(context);
            if (listAll != null) {
                for (InstalledApps.Entry entry : listAll) {
                    if (entry.pkg.equals(str)) {
                        str2 = entry.label;
                        break;
                    }
                }
            }
        } catch (Exception e) {
        }
        return glyphForName(str, str2);
    }

    static int glyphForName(String str, String str2) {
        String lowerCase = ((str == null ? "" : str) + StringUtils.SPACE + (str2 != null ? str2 : "")).toLowerCase(Locale.ROOT);
        if (lowerCase.contains(ProtectedOverride.OWN_PACKAGE)) {
            return 6;
        }
        String str3 = lowerCase;
        Object[][] objArr = {new Object[]{15, new String[]{"camera", "gcam", "opencamera"}}, new Object[]{22, new String[]{"gmail", "mail", "outlook", "protonmail", "inbox"}}, new Object[]{1, new String[]{"chrome", "browser", "firefox", "opera", "brave", "duckduckgo", "edge", "samsung.internet", "webview"}}, new Object[]{36, new String[]{"youtube", "netflix", "hulu", "twitch", "tiktok", "video", "movie", "plex", "vlc", "disney", "primevideo", "hbomax", "paramount", "peacock"}}, new Object[]{37, new String[]{"spotify", "music", "podcast", "soundcloud", "pandora", "deezer", "tidal", "audio", "playerpro", "shazam"}}, new Object[]{18, new String[]{"whatsapp", "telegram", SceneStats.SIGNAL, "messenger", "textfree", "textnow", "messages", "messaging", ".sms", "mms", "viber", "skype", "groupme", "kik"}}, new Object[]{4, new String[]{"discord", "slack", KeyInvite.KIND_CHAT, "teams", "zoom", "meet", "webex"}}, new Object[]{20, new String[]{"dialer", "phone", "calling", WalkieMode.STORE_VOICE, "telecom", "truecaller"}}, new Object[]{19, new String[]{"contacts", "people", "addressbook"}}, new Object[]{8, new String[]{"instagram", "snapchat", "pinterest", FinderChrome.VIEW_GALLERY, "photos", "photo", "picsart", "canva", "lightroom", "flickr"}}, new Object[]{23, new String[]{"facebook", "twitter", "threads", "reddit", "linkedin", "mastodon", "bluesky", "social", "tumblr"}}, new Object[]{24, new String[]{"maps", ".map", "navigation", "waze", "uber", "lyft", "doordash", "grubhub", "airbnb", "booking", "expedia", "tripadvisor", "gasbuddy", "transit"}}, new Object[]{42, new String[]{"bank", "chase", "wellsfargo", "capitalone", "citibank", "usaa", "fidelity", "schwab", "vanguard", "robinhood", "coinbase", "creditkarma", "mint"}}, new Object[]{14, new String[]{"wallet", "paypal", "venmo", "cashapp", "zelle", "gpay", "samsungpay", "pay"}}, new Object[]{40, new String[]{"amazon", "ebay", "walmart", "target", "etsy", "shop", "store", "market", "playstore", "vending", "bestbuy", "homedepot", "lowes", "costco", "shein", "temu", "aliexpress", "wish"}}, new Object[]{38, new String[]{"game", "minecraft", "roblox", "fortnite", "candy", "solitaire", "chess", "poker", "casino", "playgames", "steam", "xbox", "playstation"}}, new Object[]{39, new String[]{"kindle", "books", "book", "audible", "libby", "reader", "ebook", "wattpad", "duolingo", "khan", "quizlet"}}, new Object[]{41, new String[]{"health", "fitness", "fitbit", "strava", "myfitnesspal", "meditation", "calm", "headspace", "sleep", "doctor", "pharmacy", "cvs", "walgreens", "medical"}}, new Object[]{43, new String[]{"weather", "accuweather", "radar", "forecast"}}, new Object[]{44, new String[]{"news", "cnn", "bbc", "nytimes", "flipboard", "feedly", "apnews", "foxnews"}}, new Object[]{12, new String[]{"clock", "alarm", "calendar", "timer", "stopwatch", "reminder", "todo", "tasks", "planner"}}, new Object[]{45, new String[]{"notes", "note", "keep", "evernote", "notion", "onenote", "memo", "journal", "writer", "docs", "word"}}, new Object[]{17, new String[]{AppInspectorActivity.MODE_FILES, "filemanager", "drive", "dropbox", "documents", "explorer", "sheets", "slides", "office", "pdf", "archive", ArchiveStreamFactory.ZIP}}, new Object[]{10, new String[]{"vpn", "psiphon", "antivirus", "security", "authenticator", "password", "1password", "lastpass", "bitwarden", "nord", "expressvpn", "surfshark", "protonvpn", "tor"}}, new Object[]{28, new String[]{"termux", "terminal", "console", "shell", "developer", "github", "code"}}, new Object[]{32, new String[]{"radio", "scanner", KeyInvite.KIND_WALKIE, "zello"}}, new Object[]{9, new String[]{"alarmclock", "alert", "notify"}}, new Object[]{29, new String[]{"download", "torrent", "utorrent", "bittorrent"}}, new Object[]{25, new String[]{"search", "googlequicksearch", "assistant", "gemini", "chatgpt", "copilot"}}, new Object[]{6, new String[]{"settings", "setup", "installer", "packageinstaller"}}, new Object[]{0, new String[]{"launcher", "home", "nest", "ring", "smartthings", "alexa", "hue"}}, new Object[]{2, new String[]{KeyInvite.KIND_WALKIE, "ptt"}}, new Object[]{5, new String[]{"activity", "tracker", "steps", "run", "workout"}}};
        for (int i = 0; i < 33; i++) {
            Object[] objArr2 = objArr[i];
            String[] strArr = (String[]) objArr2[1];
            int length = strArr.length;
            int i2 = 0;
            while (i2 < length) {
                String str4 = str3;
                if (str4.contains(strArr[i2])) {
                    return ((Integer) objArr2[0]).intValue();
                }
                i2++;
                str3 = str4;
            }
        }
        return -1;
    }

    static final class GlyphIcon extends Drawable {
        private int alpha = 255;
        private final int borderColor;
        private final int glyph;
        private final int style;

        GlyphIcon(int i, int i2, int i3) {
            this.glyph = i;
            this.style = i2;
            this.borderColor = i3;
        }

        @Override // android.graphics.drawable.Drawable
        public void draw(Canvas canvas) {
            int iSpectrumColorForGlyph;
            int[] iArr;
            boolean z;
            Paint.Style style;
            Rect bounds = getBounds();
            if (bounds.isEmpty()) {
                return;
            }
            float fMin = Math.min(bounds.width(), bounds.height());
            RectF rectF = new RectF(bounds);
            float f = 0.035f * fMin;
            rectF.inset(f, f);
            if (this.style >= 6) {
                drawEra(canvas, rectF, fMin);
                return;
            }
            boolean z2 = false;
            switch (this.style) {
                case 2:
                    iSpectrumColorForGlyph = new int[]{-13110044, -45096, -4784324, -11557889, -7857}[Math.abs(this.glyph) % 5];
                    iArr = new int[]{-16053474, -15004882};
                    z = true;
                    break;
                case 3:
                    iSpectrumColorForGlyph = new int[]{-34215, -19641, -1553793, -11930, -3777137}[Math.abs(this.glyph) % 5];
                    iArr = new int[]{-12968402, -8769985};
                    z = false;
                    break;
                case 4:
                    iSpectrumColorForGlyph = new int[]{-11544344, -12805121, -13110072, -8408321, -13703512}[Math.abs(this.glyph) % 5];
                    iArr = new int[]{-16045500, -15840658};
                    z = false;
                    break;
                case 5:
                    iSpectrumColorForGlyph = new int[]{-45189, -7712769, -16729895, -30208, -16725933}[Math.abs(this.glyph) % 5];
                    iArr = new int[]{-7186, -3114};
                    z = false;
                    z2 = true;
                    break;
                default:
                    int[] iArr2 = {-15460321, -14472650};
                    if (this.borderColor != 0) {
                        iSpectrumColorForGlyph = this.borderColor;
                    } else {
                        iSpectrumColorForGlyph = IconPacks.spectrumColorForGlyph(this.glyph);
                    }
                    iArr = iArr2;
                    z = false;
                    break;
            }
            Paint paint = new Paint(1);
            paint.setShader(new LinearGradient(rectF.left, rectF.top, rectF.right, rectF.bottom, iArr, (float[]) null, Shader.TileMode.CLAMP));
            paint.setAlpha(this.alpha);
            canvas.drawPath(IconPacks.appShapePath(2, rectF), paint);
            Paint paint2 = new Paint(1);
            if (z2) {
                style = Paint.Style.FILL_AND_STROKE;
            } else {
                style = Paint.Style.STROKE;
            }
            paint2.setStyle(style);
            paint2.setStrokeCap(Paint.Cap.ROUND);
            paint2.setStrokeJoin(Paint.Join.ROUND);
            paint2.setColor(iSpectrumColorForGlyph);
            paint2.setAlpha(this.alpha);
            paint2.setStrokeWidth(0.075f * fMin);
            if (z) {
                paint2.setShadowLayer(0.14f * fMin, SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, iSpectrumColorForGlyph);
            }
            PageGlyphs.drawRaw(canvas, this.glyph, rectF.centerX(), rectF.centerY(), fMin * 0.68f, paint2);
            paint2.clearShadowLayer();
            if (this.borderColor != 0) {
                Paint paint3 = new Paint(1);
                paint3.setStyle(Paint.Style.STROKE);
                paint3.setColor(this.borderColor);
                paint3.setAlpha(this.alpha);
                paint3.setStrokeWidth(fMin * 0.07f);
                RectF rectF2 = new RectF(rectF);
                float strokeWidth = paint3.getStrokeWidth() / 2.0f;
                rectF2.inset(strokeWidth, strokeWidth);
                canvas.drawPath(IconPacks.appShapePath(2, rectF2), paint3);
            }
        }

        private void drawEra(Canvas canvas, RectF rectF, float f) {
            int iSpectrumColorForGlyph;
            int i;
            Paint paint = new Paint(1);
            paint.setAlpha(this.alpha);
            if (this.borderColor != 0) {
                iSpectrumColorForGlyph = this.borderColor;
            } else {
                iSpectrumColorForGlyph = IconPacks.spectrumColorForGlyph(this.glyph);
            }
            switch (this.style) {
                case 6:
                    paint.setShader(new LinearGradient(rectF.left, rectF.top, rectF.left, rectF.bottom, new int[]{lighten(iSpectrumColorForGlyph, 0.45f), iSpectrumColorForGlyph, darken(iSpectrumColorForGlyph, 0.25f)}, (float[]) null, Shader.TileMode.CLAMP));
                    canvas.drawPath(IconPacks.appShapePath(3, rectF), paint);
                    paint.setShader(null);
                    paint.setColor(1442840575);
                    new RectF(rectF.left, rectF.top, rectF.right, rectF.centerY());
                    canvas.save();
                    i = 3;
                    canvas.clipPath(IconPacks.appShapePath(3, rectF));
                    canvas.drawOval(new RectF(rectF.left - (rectF.width() * 0.2f), rectF.top - (rectF.height() * 0.55f), rectF.right + (rectF.width() * 0.2f), rectF.centerY() + (rectF.height() * 0.12f)), paint);
                    canvas.restore();
                    drawGlyphInk(canvas, rectF, f, -1, 0.085f, true);
                    break;
                case 7:
                    paint.setColor(-4144960);
                    canvas.drawRect(rectF, paint);
                    float fMax = Math.max(2.0f, f * 0.045f);
                    paint.setColor(-1);
                    canvas.drawRect(rectF.left, rectF.top, rectF.right, rectF.top + fMax, paint);
                    canvas.drawRect(rectF.left, rectF.top, rectF.left + fMax, rectF.bottom, paint);
                    paint.setColor(-12566464);
                    canvas.drawRect(rectF.left, rectF.bottom - fMax, rectF.right, rectF.bottom, paint);
                    canvas.drawRect(rectF.right - fMax, rectF.top, rectF.right, rectF.bottom, paint);
                    paint.setColor(-16777088);
                    float f2 = 0.2f * f;
                    canvas.drawRect(rectF.left + fMax, rectF.top + fMax, rectF.right - fMax, rectF.top + f2, paint);
                    paint.setColor(-1);
                    canvas.drawRect(rectF.right - f2, (0.07f * f) + rectF.top, rectF.right - (0.08f * f), (0.15f * f) + rectF.top, paint);
                    drawGlyphInk(canvas, new RectF(rectF.left, rectF.top + (0.16f * f), rectF.right, rectF.bottom), f, -16777088, 0.1f, true);
                    i = 3;
                    break;
                case 8:
                    paint.setShader(new LinearGradient(rectF.left, rectF.top, rectF.left, rectF.bottom, new int[]{-12959930, -15987183}, (float[]) null, Shader.TileMode.CLAMP));
                    canvas.drawPath(IconPacks.appShapePath(1, rectF), paint);
                    paint.setShader(null);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(-3617582);
                    paint.setStrokeWidth(0.05f * f);
                    RectF rectF2 = new RectF(rectF);
                    float f3 = f * 0.045f;
                    rectF2.inset(f3, f3);
                    canvas.drawPath(IconPacks.appShapePath(1, rectF2), paint);
                    paint.setStyle(Paint.Style.FILL);
                    drawGlyphInk(canvas, rectF, f, -854794, 0.08f, false);
                    paint.setColor(-2090206);
                    float f4 = 0.3f * f;
                    canvas.drawCircle(rectF.centerX() + f4, rectF.centerY() + f4, 0.075f * f, paint);
                    i = 3;
                    break;
                case 9:
                    paint.setColor(iSpectrumColorForGlyph);
                    canvas.drawPath(IconPacks.appShapePath(1, rectF), paint);
                    canvas.save();
                    canvas.clipPath(IconPacks.appShapePath(1, rectF));
                    paint.setColor(570425344);
                    Path path = new Path();
                    path.moveTo(rectF.centerX(), rectF.centerY());
                    path.lineTo(rectF.right, rectF.bottom);
                    path.lineTo(rectF.centerX(), rectF.bottom);
                    path.close();
                    canvas.drawPath(path, paint);
                    canvas.restore();
                    drawGlyphInk(canvas, rectF, f, -1, 0.09f, true);
                    i = 3;
                    break;
                default:
                    i = 3;
                    paint.setColor(-15723496);
                    canvas.drawRect(rectF, paint);
                    drawPixelGlyph(canvas, rectF, f, iSpectrumColorForGlyph);
                    break;
            }
            if (this.borderColor != 0 && this.style != 7 && this.style != 10) {
                Paint paint2 = new Paint(1);
                paint2.setStyle(Paint.Style.STROKE);
                paint2.setColor(this.borderColor);
                paint2.setAlpha(this.alpha);
                paint2.setStrokeWidth(0.055f * f);
                RectF rectF3 = new RectF(rectF);
                float strokeWidth = paint2.getStrokeWidth() / 2.0f;
                rectF3.inset(strokeWidth, strokeWidth);
                canvas.drawPath(IconPacks.appShapePath(this.style == 6 ? i : 1, rectF3), paint2);
            }
        }

        private void drawGlyphInk(Canvas canvas, RectF rectF, float f, int i, float f2, boolean z) {
            Paint paint = new Paint(1);
            paint.setStyle(z ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(i);
            paint.setAlpha(this.alpha);
            paint.setStrokeWidth(f2 * f);
            PageGlyphs.drawRaw(canvas, this.glyph, rectF.centerX(), rectF.centerY(), f * 0.66f, paint);
        }

        private void drawPixelGlyph(Canvas canvas, RectF rectF, float f, int i) {
            Bitmap bitmapCreateBitmap = Bitmap.createBitmap(14, 14, Bitmap.Config.ARGB_8888);
            Canvas canvas2 = new Canvas(bitmapCreateBitmap);
            Paint paint = new Paint();
            paint.setStyle(Paint.Style.FILL_AND_STROKE);
            paint.setStrokeCap(Paint.Cap.SQUARE);
            paint.setColor(i);
            paint.setStrokeWidth(1.6f);
            float f2 = 14;
            float f3 = f2 / 2.0f;
            PageGlyphs.drawRaw(canvas2, this.glyph, f3, f3, f2 * 0.86f, paint);
            Paint paint2 = new Paint();
            paint2.setFilterBitmap(false);
            paint2.setAlpha(this.alpha);
            RectF rectF2 = new RectF(rectF);
            float f4 = f * 0.1f;
            rectF2.inset(f4, f4);
            canvas.drawBitmap(bitmapCreateBitmap, (Rect) null, rectF2, paint2);
            bitmapCreateBitmap.recycle();
        }

        private static int lighten(int i, float f) {
            return Color.rgb((int) (Color.red(i) + ((255 - Color.red(i)) * f)), (int) (Color.green(i) + ((255 - Color.green(i)) * f)), (int) (Color.blue(i) + ((255 - Color.blue(i)) * f)));
        }

        private static int darken(int i, float f) {
            float f2 = 1.0f - f;
            return Color.rgb((int) (Color.red(i) * f2), (int) (Color.green(i) * f2), (int) (Color.blue(i) * f2));
        }

        @Override // android.graphics.drawable.Drawable
        public void setAlpha(int i) {
            this.alpha = i;
        }

        @Override // android.graphics.drawable.Drawable
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override // android.graphics.drawable.Drawable
        public int getOpacity() {
            return -3;
        }

        @Override // android.graphics.drawable.Drawable
        public int getIntrinsicWidth() {
            return 192;
        }

        @Override // android.graphics.drawable.Drawable
        public int getIntrinsicHeight() {
            return 192;
        }
    }
}
