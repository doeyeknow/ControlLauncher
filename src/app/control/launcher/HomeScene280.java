package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import java.util.Calendar;
import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 3.280 (Tim): "Remove the wallpaper changes" /
 * "It messed everything up" -- full clean removal of
 * the 3.273-3.278 wallpaper layer. No galaxy or photo
 * wallpaper bitmap/cache, no sky-colour tint, no
 * day/night wash, no wallpaper tilt parallax or
 * accelerometer listener, no translucent sky fill.
 * BackgroundView.onDraw renders the home background /
 * original SkyCycle scene opaque exactly as before
 * 3.273 (sky/photo/gradient/color untouched, scrim
 * untouched), and the only hook left is
 * foregroundDraw AFTER that draw, sky-type only,
 * painting the scene elements Tim separately asked
 * for: 1-2 detailed trees, pueblo with luminaria /
 * string lights, detailed snowman (no gaps), snow
 * piles, river to lake with rain ripples, wind-gust
 * grass/branches, local weather, holiday themes
 * default on, Christmas/pueblo light brightness by
 * battery with flicker/fade at 10% and below.
 * Ring/search/finder solid black unchanged.
 *
 * 3.282 (Tim): "the things added to the scene
 * for the holiday to be moved to behind the
 * lake" -- every holiday-theme element (Christmas
 * tree/gifts/snowman, fireworks, hearts, shamrocks,
 * rainbow, eggs/bunny, pumpkins/ghost/bats,
 * turkey, flags/bunting/stars, ...) now stands on
 * the far shore (ground 0.972h, inside the lake
 * band 0.955-1.03h) and draws BEFORE the
 * river/lake, so the water overlaps their bases.
 * Pueblo + luminarias, detailed pine(s), mountains,
 * river/lake/ripples, logs, grass, weather keep
 * their places in front. Animations and battery
 * light brightness/flicker unchanged.
 */
public final class HomeScene280 {
    public static final String MARKER =
            "home-scene-3.280-no-wallpaper";
    public static final String MARKER_282 =
            "holiday-behind-lake-3.282";
    public static final String MARKER_283 =
            "holiday-behind-lake-strong-3.283";
    public static final String MARKER_284 =
            "holiday-far-shore-flat-lake-3.284";
    public static final String MARKER_285 =
            "holiday-themes-switch-3.285";
    public static final String MARKER_286 =
            "holiday-themes-fix-3.286";
    public static final String MARKER_292 =
            "holiday-search-close-3.292";
    public static final String MARKER_293 =
            "holiday-lights-off-3.293";
    public static final String MARKER_295 =
            "holiday-entrance-gate-3.295";
    public static final String MARKER_296 =
            "scene-composition-3.296";
    /** 3.362 (Tim): close app goes back
     *  shrinks, water splash on the
     *  homescreen lake returning home. */
    public static final String MARKER_362 =
            "lake-splash-return-3.362";
    public static final long SPLASH_MS362 = 2200L;
    public static final String MARKER_370 =
            "lake-splash-touch-3.370";
    /** 3.371 (Tim): ripple only showed on
     *  Close all; show it returning home
     *  from ANY app, every road, once. */
    public static final String MARKER_371 =
            "lake-ripple-return-home-3.371";
    // 3.366 (Tim): tap the homescreen lake,
    // splash ripples at the exact tap point;
    // frozen lake cracks spread from it.
    // Up to 4 concurrent splashes (return
    // splash + taps).
    public static final String MARKER_366 =
            "lake-tap-splash-ice-crack-3.366";
    private static final long[] splashStarts366
            = new long[4];
    private static final float[] splashXs366
            = new float[4];
    private static final float[] splashYs366
            = new float[4];
    private static int splashNext366;
    private static volatile long
            splashPendingMs362;
    private static volatile String
            splashPendingRoad371;
    private static volatile long
            splashLastPlayedMs371;

    private static synchronized void
            pushSplash366(Context ctx,
                    float xFrac, float yFrac) {
        int i = splashNext366;
        splashNext366 = (splashNext366 + 1) % 4;
        splashStarts366[i] =
                System.currentTimeMillis();
        splashXs366[i] = Math.max(0f,
                Math.min(1f, xFrac));
        splashYs366[i] = Math.max(
                lakeTopFrac() + 0.004f,
                Math.min(0.995f, yFrac));
        invalidateAllScenes292(ctx);
    }

    /** Lake tapped at exact point: ripples
     *  there; frozen, cracks spread there. */
    public static void noteLakeTap366(
            Context ctx, float xFrac,
            float yFrac) {
        pushSplash366(ctx, xFrac, yFrac);
    }

    /** 3.371: arm the return-home ripple.
     *  Arming never draws: the ring (solid
     *  black) covers the lake on Back /
     *  lower / recents landings, so the
     *  splash plays once when the home
     *  scene is actually visible (ring
     *  close, Home reset, home resume).
     *  No expiry: staying in the Open apps
     *  ring past the old 30s window was
     *  why only Close all (ring closes at
     *  once) ever showed it. Duplicate
     *  arms/plays inside 1.5s collapse to
     *  one ripple (Home delivers
     *  onNewIntent + onResume + foreground
     *  event for a single return). */
    public static synchronized void
            armReturnSplash371(Context ctx,
                    String road) {
        long now = System.currentTimeMillis();
        if (splashPendingMs362 != 0L) return;
        if (now - splashLastPlayedMs371
                < 1500L) {
            return;
        }
        splashPendingMs362 = now;
        splashPendingRoad371 = road;
    }

    /** Pure: pending ripple may play. */
    public static boolean splashPlayable371(
            long armedMs, long lastPlayedMs,
            long nowMs) {
        return armedMs != 0L
                && armedMs > lastPlayedMs;
    }

    /** Home scene visible: play the armed
     *  return ripple exactly once. */
    public static synchronized boolean
            playPendingReturnSplash371(
                    Context ctx) {
        long armed = splashPendingMs362;
        if (!splashPlayable371(armed,
                splashLastPlayedMs371,
                System.currentTimeMillis())) {
            return false;
        }
        splashPendingMs362 = 0L;
        splashPendingRoad371 = null;
        splashLastPlayedMs371 =
                System.currentTimeMillis();
        pushSplash366(ctx, 0.5f, 0.962f);
        return true;
    }

    /** App shrink landed returning home:
     *  arm only; plays on home visible. */
    public static void noteAppReturnSplash362(
            Context ctx) {
        armReturnSplash371(ctx, "app-return");
    }

    /** Ring closed / home front: replay
     *  the armed return ripple once. */
    public static void noteRingClosedSplash362(
            Context ctx) {
        playPendingReturnSplash371(ctx);
    }

    /** App launched: no home splash. */
    public static synchronized void
            clearPendingSplash362() {
        splashPendingMs362 = 0L;
        splashPendingRoad371 = null;
    }

    /** Pure: splash phase 0..1, -1 inactive. */
    public static float splashPhase362(
            long elapsedMs) {
        if (elapsedMs < 0L
                || elapsedMs > SPLASH_MS362) {
            return -1f;
        }
        return elapsedMs / (float) SPLASH_MS362;
    }

    /** Pure: ripple ring radius fraction of
     *  width; rings staggered, ease-out. */
    public static float splashRippleRx362(
            float phase, int ring) {
        float t = phase * 1.35f - ring * 0.18f;
        if (t <= 0f) return 0f;
        t = Math.min(1f, t);
        float eased = 1f - (1f - t) * (1f - t);
        return 0.03f + 0.42f * eased;
    }

    /** Pure: droplet height fraction of
     *  height at phase; parabola, gone by
     *  55% (droplets fall back to lake). */
    public static float splashDropletH362(
            float phase, float seed) {
        if (phase < 0f || phase > 0.55f) {
            return 0f;
        }
        float t = phase / 0.55f;
        float peak = 0.035f + 0.045f
                * Math.max(0f, Math.min(1f, seed));
        return peak * 4f * t * (1f - t);
    }
    /** Settings -> Home screen -> Holiday themes
     *  (ring submenu + Finder list, same row in
     *  SettingsRing catalog, control_prefs). */
    public static final String PREF_HOLIDAY_THEMES =
            "holiday_themes";

    // 3.292 (Tim, 3.291: "The holiday theme
    // is still on" after 3.286/3.289 claimed
    // fixes): BackgroundView.liveInstance is
    // whichever scene attached LAST (Main home,
    // SettingsActivity and ThemesPanel each
    // build one) and is cleared when that one
    // detaches, even though the home instance
    // stays attached underneath and never
    // reattaches. Invalidating only
    // liveInstance could therefore redraw a
    // Settings/Themes preview, or nothing,
    // while the visible home scene kept its
    // static holiday frame (anim budget
    // expired). Registry of EVERY scene view
    // that attached or drew; toggle/home
    // resume invalidates all of them. The
    // pref/gate were already single-source
    // and re-read per draw -- the missed
    // redraw was the leak.
    private static final Set<View> SCENE_VIEWS292 =
            Collections.newSetFromMap(
                    new WeakHashMap<View, Boolean>());
    private static volatile String
            lastHolidayToggle292 = "never";

    public static void registerSceneView292(
            View view) {
        if (view == null) return;
        synchronized (SCENE_VIEWS292) {
            SCENE_VIEWS292.add(view);
        }
    }

    public static int sceneViewCount292() {
        synchronized (SCENE_VIEWS292) {
            return SCENE_VIEWS292.size();
        }
    }

    /** Pure: gate name for diagnostics. */
    public static String holidayGateName292(
            boolean enabled, int month, int day) {
        if (!enabled) return "none";
        String name = holidayName(month, day);
        return name == null ? "none" : name;
    }

    /** Pure: Rescue diagnostic line. */
    public static String formatHolidayDiagnostic292(
            boolean enabled, String gate,
            String lastToggle, int sceneViews) {
        return "holidayThemes="
                + (enabled ? "ON" : "OFF")
                + " sceneGate=" + gate
                + " lastToggle=" + lastToggle
                + " sceneViews=" + sceneViews;
    }

    public static String holidayDiagnosticLine292(
            Context ctx) {
        try {
            boolean enabled =
                    holidayThemesEnabled(ctx);
            Calendar cal = Calendar.getInstance();
            String gate = holidayGateName292(
                    enabled,
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH));
            String last = lastHolidayToggle292;
            if ("never".equals(last) && ctx != null) {
                try {
                    Context app = ctx
                            .getApplicationContext();
                    if (app == null) app = ctx;
                    last = app.getSharedPreferences(
                            "control_prefs",
                            Context.MODE_PRIVATE)
                            .getString(
                            "holiday_diag_last_toggle",
                            "never");
                } catch (Throwable ignored) {
                }
            }
            return formatHolidayDiagnostic292(
                    enabled, gate, last,
                    sceneViewCount292());
        } catch (Throwable t) {
            return "holidayThemes=unknown"
                    + " sceneGate=unknown"
                    + " lastToggle=unknown";
        }
    }

    /** Invalidate every registered scene host
     *  (home + Settings + Themes preview),
     *  now and after Finder-exit/home-resume
     *  transitions. */
    public static void invalidateAllScenes292(
            Context ctx) {
        try {
            Class<?> bv = Class.forName(
                    "app.control.launcher"
                            + ".BackgroundView");
            try {
                bv.getMethod("notifyInteraction")
                        .invoke(null);
            } catch (Throwable ignored) {
            }
            java.util.List<View> views =
                    new java.util.ArrayList<>();
            synchronized (SCENE_VIEWS292) {
                views.addAll(SCENE_VIEWS292);
            }
            try {
                java.lang.reflect.Field f = bv
                        .getDeclaredField(
                                "liveInstance");
                f.setAccessible(true);
                Object live = f.get(null);
                if (live instanceof View
                        && !views.contains(live)) {
                    views.add((View) live);
                }
            } catch (Throwable ignored) {
            }
            for (final View v : views) {
                try {
                    v.post(() -> {
                        try {
                            v.invalidate();
                        } catch (Throwable ignored) {
                        }
                    });
                    v.postDelayed(() -> {
                        try {
                            v.invalidate();
                        } catch (Throwable ignored) {
                        }
                    }, 400L);
                    v.postDelayed(() -> {
                        try {
                            v.invalidate();
                        } catch (Throwable ignored) {
                        }
                    }, 1500L);
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static volatile float batteryPct = 100f;
    private static volatile boolean batteryCharging330;
    private static volatile long batteryReadAt;

    private HomeScene280() {}

    // ---- pure day/night model (harness-tested) ----

    /** 0 = full day, 1 = full night (mirrors skyDarkness). */
    public static float darknessForHour(float hour) {
        float h = ((hour % 24f) + 24f) % 24f;
        float d;
        if (h >= 7f && h < 17f) {
            d = 0f;
        } else if (h >= 17f && h < 18f) {
            d = (h - 17f) * 0.15f;
        } else if (h >= 18f && h < 19f) {
            d = (h - 18f) * 0.45f + 0.15f;
        } else if (h >= 19f && h < 20f) {
            d = (h - 19f) * 0.35f + 0.6f;
        } else if (h >= 5f && h < 6f) {
            d = 1f - (h - 5f) * 0.4f;
        } else if (h >= 6f && h < 7f) {
            d = 0.6f - (h - 6f) * 0.45f;
        } else {
            d = 1f;
        }
        return Math.max(0f, Math.min(1f, d));
    }

    /** Scene draws fully opaque (3.280: wallpaper
     * layer removed, nothing translucent over/under). */
    public static int sceneAlphaForDarkness(float d) {
        return 255;
    }

    /** Snow pile height fraction at x (0..1), mounded. */
    public static float snowPile(float x) {
        float v = 0.55f
                + 0.28f * (float) Math.sin(x * 19.0)
                + 0.17f * (float) Math.sin(x * 47.0 + 1.7);
        return Math.max(0.15f, Math.min(1f, v));
    }

    /** Rain ripple radius fraction for phase 0..1. */
    public static float rippleRadius(float phase) {
        float c = phase - (float) Math.floor(phase);
        return 0.15f + 0.85f * c;
    }

    public static float rippleAlpha(float phase) {
        float c = phase - (float) Math.floor(phase);
        return 1f - c;
    }

    /** Wind gust 0..~1.6 from local wind + time. */
    public static float gust(long timeMs, float windKmh) {
        float base = Math.max(0f, Math.min(1f,
                windKmh / 45f));
        double t = timeMs / 1000.0;
        double wave = 0.55 + 0.45 * Math.sin(t * 0.9)
                * Math.sin(t * 0.37 + 1.3);
        double burst = Math.max(0.0,
                Math.sin(t * 0.23 + 0.5));
        return (float) (base * (0.35 + wave * 0.65)
                + base * burst * burst * 0.6);
    }

    /** Sway px for grass/branches at height fraction. */
    public static float sway(float gust, float heightFrac,
            float maxPx) {
        return gust * Math.max(0f,
                Math.min(1f, heightFrac)) * maxPx;
    }

    public static boolean isRainCondition(int condition,
            float precipMm) {
        // 3.377: precipitation is a
        // preceding-hour sum; alone it does
        // not mean it is raining now.
        return condition == 5 || condition == 7;
    }

    public static boolean isSnowCondition(int condition,
            float tempC) {
        return condition == 6
                || (!Float.isNaN(tempC) && tempC <= 0.5f);
    }

    /** 3.285 (Tim: "I want to be able to turn
     *  off the holiday theme"): master switch,
     *  default ON (all major holidays activated
     *  by default in their week). Read from
     *  control_prefs on every scene draw so
     *  toggling takes effect on the next home
     *  redraw; persisted across reboot/update.
     *  Off removes holiday decoration incl.
     *  pueblo luminarias/string lights
     *  (3.293); plain pueblo + warm windows,
     *  pine, lake, grass, logs, weather stay. */
    public static boolean holidayThemesEnabled(
            Context ctx) {
        try {
            if (ctx == null) return true;
            // 3.286: read via the application
            // context, the same road SettingsRing
            // writes through, so a wrapped/themed
            // activity or overlay-host context can
            // never resolve a different prefs file.
            Context app = ctx
                    .getApplicationContext();
            if (app == null) app = ctx;
            return app.getSharedPreferences(
                    "control_prefs",
                    Context.MODE_PRIVATE)
                    .getBoolean(PREF_HOLIDAY_THEMES,
                            true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    /** 3.289 added setting: scene weather
     *  effects (rain/snow/wind) on/off,
     *  default ON = current behavior. Off
     *  calms the scene; holiday themes,
     *  pueblo, lake and grass battery
     *  height are separate roads. */
    public static final String
            PREF_WEATHER_EFFECTS =
            "scene_weather_effects";

    // 3.366 scenes (Tim: review scenes, palm
    // ones, beach, ocean; all scenes more
    // detail; duplicate scenes dedupe
    // unique): one canonical variant list,
    // deduped, single settings row cycles it.
    public static final String PREF_SCENE_366 =
            "home_scene_variant_366";
    public static final String[] SCENES_366 = {
            "Pueblo lake", "Palm", "Beach",
            "Ocean"};
    public static String[] uniqueScenes366() {
        java.util.LinkedHashSet<String> set =
                new java.util.LinkedHashSet<>(
                        java.util.Arrays.asList(
                                SCENES_366));
        return set.toArray(new String[0]);
    }
    public static String sceneVariant366(
            Context ctx) {
        try {
            Context app = ctx == null ? null
                    : ctx.getApplicationContext();
            if (app == null) app = ctx;
            String v = app == null ? null : app
                    .getSharedPreferences(
                            "control_prefs",
                            Context.MODE_PRIVATE)
                    .getString(PREF_SCENE_366,
                            SCENES_366[0]);
            for (String name : uniqueScenes366()) {
                if (name.equals(v)) return name;
            }
        } catch (Throwable ignored) {
        }
        return SCENES_366[0];
    }
    public static String cycleScene366(
            Context ctx) {
        String[] scenes = uniqueScenes366();
        String cur = sceneVariant366(ctx);
        int idx = 0;
        for (int i = 0; i < scenes.length; i++) {
            if (scenes[i].equals(cur)) idx = i;
        }
        String next = scenes[(idx + 1)
                % scenes.length];
        try {
            Context app = ctx
                    .getApplicationContext();
            if (app == null) app = ctx;
            app.getSharedPreferences(
                    "control_prefs",
                    Context.MODE_PRIVATE).edit()
                    .putString(PREF_SCENE_366, next)
                    .apply();
        } catch (Throwable ignored) {
        }
        invalidateAllScenes292(ctx);
        return next;
    }

    public static boolean weatherEffectsEnabled(
            Context ctx) {
        try {
            if (ctx == null) return true;
            Context app = ctx
                    .getApplicationContext();
            if (app == null) app = ctx;
            return app.getSharedPreferences(
                    "control_prefs",
                    Context.MODE_PRIVATE)
                    .getBoolean(
                            PREF_WEATHER_EFFECTS,
                            true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    /**
     * 3.286 (Tim: turned Holiday themes off,
     * scene still showed): the switch wrote the
     * pref but nothing invalidated the scene,
     * and BackgroundView only animates for a
     * ~10s budget after unlock/ring-close, then
     * sits static -- so a successful OFF could
     * leave the holiday drawn indefinitely.
     * Force the live scene view to redraw now
     * (and restart its anim budget), whatever
     * surface toggled the switch.
     */
    public static void noteHolidayThemesChanged(
            Context ctx) {
        noteHolidayThemesChanged(ctx, "settings");
    }

    /** 3.292: record who toggled + stored
     *  value for Rescue, then invalidate
     *  EVERY scene instance (see registry
     *  note above), not only liveInstance. */
    public static void noteHolidayThemesChanged(
            Context ctx, String source) {
        try {
            boolean enabled =
                    holidayThemesEnabled(ctx);
            String src = source == null
                    || source.isEmpty()
                    ? "settings" : source;
            lastHolidayToggle292 =
                    System.currentTimeMillis()
                    + "/" + src + "/"
                    + (enabled ? "ON" : "OFF");
            try {
                if (ctx != null) {
                    Context app = ctx
                            .getApplicationContext();
                    if (app == null) app = ctx;
                    app.getSharedPreferences(
                            "control_prefs",
                            Context.MODE_PRIVATE)
                            .edit().putString(
                            "holiday_diag_last_toggle",
                            lastHolidayToggle292)
                            .apply();
                }
            } catch (Throwable ignored) {
            }
            invalidateAllScenes292(ctx);
        } catch (Throwable ignored) {
        }
    }

    /** Holiday elements draw only when the
     *  switch is on AND in a holiday week. */
    public static boolean holidayActive(
            boolean enabled, int month, int day) {
        return enabled && isHolidayWeek(month, day);
    }

    /** 3.293 (Tim confirmed "Yes"): pueblo
     *  luminarias + coloured string lights
     *  are holiday decoration and go off
     *  with Holiday themes. Existing spec
     *  had them year-round, so ON keeps them
     *  year-round (battery brightness /
     *  flicker as before); OFF removes them
     *  in every week. Plain pueblo + warm
     *  windows, pines, snow, lake, grass,
     *  logs, mountains, weather remain. */
    public static boolean
            puebloDecorativeLights293(
                    boolean holidayEnabled,
                    int month, int day) {
        return holidayEnabled;
    }

    /** Pure scene draw list (harness):
     *  what the home scene draws for a
     *  holiday state/date. */
    public static String[] sceneDrawList293(
            boolean holidayEnabled, int month,
            int day) {
        java.util.List<String> out =
                new java.util.ArrayList<>();
        out.add("mountains");
        // 3.293 (Tim: "The one that is in the
        // center"): centre-foreground pueblo
        // removed entirely, always. Original
        // SkyLandmark adobe building (back,
        // cx~0.70w) remains; no centre pueblo.
        out.add("original-pueblo");
        out.add("pueblo-windows");
        if (puebloDecorativeLights293(
                holidayEnabled, month, day)) {
            out.add("luminarias");
            out.add("string-lights");
        }
        out.add("pines");
        if (holidayActive(holidayEnabled,
                month, day)) {
            String name = holidayName(month, day);
            if ("Christmas".equals(name)) {
                out.add("christmas-tree");
                out.add("gifts");
                out.add("snowman");
                out.add("star");
            } else if (name != null) {
                out.add("holiday-elements");
            }
        }
        out.add("shore-logs");
        out.add("river");
        out.add("lake");
        out.add("weather");
        out.add("grass");
        out.add("floating-logs");
        return out.toArray(new String[0]);
    }

    /** 3.295 (Tim: "the holiday scene that
     *  you added is in front of the grass that
     *  shows the battery level. Anything in
     *  front of that grass should be part of
     *  the holiday scene"): the added
     *  foreground layer drawn over the
     *  SkyCycle battery grass -- far-shore
     *  snow strip, detailed green pines,
     *  shore log/stump bases with snow caps,
     *  foreground snow piles + duplicate
     *  grass blades -- is holiday layer,
     *  gated by ACTIVE holiday (themes on
     *  AND in a holiday week). OFF, and ON
     *  out of season: none of it at any
     *  entrance stage; front scenic layer is
     *  the battery grass itself. Kept always
     *  (behind/at the grass plane or lake
     *  surface, prior specs): far snow
     *  mountains, original pueblo + warm
     *  windows, bare branch trees (Tim:
     *  stay, year-round), river, flat
     *  lake band + ripples, weather,
     *  floating logs on the lake. Pueblo
     *  luminaria/string lights keep the
     *  3.293 rule (themes ON, year-round);
     *  centre pueblo never. UI (favorites,
     *  clock, floating button, nav) is not
     *  scene and never gated. */
    public static boolean
            foregroundHolidayLayer295(
                    boolean holidayEnabled,
                    int month, int day) {
        return holidayActive(holidayEnabled,
                month, day);
    }

    /** Pure draw list 3.295, back to front
     *  relative to the battery grass: SkyCycle
     *  scene + battery grass first, then the
     *  added foreground layer (gated parts
     *  only when active holiday). */
    public static String[] sceneDrawList295(
            boolean holidayEnabled, int month,
            int day) {
        java.util.List<String> out =
                new java.util.ArrayList<>();
        out.add("mountains");
        // 3.296 (Tim: "Black triangle
        // shouldn't be there"): black
        // triangle ridge/silhouette layer
        // removed entirely, always. Far
        // snow mountains are SkyCycle's.
        out.add("original-pueblo");
        out.add("pueblo-windows");
        // Bare branch trees bottom corners
        // stay year-round (Tim explicit
        // exception to foreground rule).
        out.add("bare-branch-trees");
        boolean fg = foregroundHolidayLayer295(
                holidayEnabled, month, day);
        if (fg) out.add("far-shore-snow-strip");
        if (puebloDecorativeLights293(
                holidayEnabled, month, day)) {
            out.add("luminarias");
            out.add("string-lights");
        }
        if (fg) {
            out.add("detailed-pines");
            String name = holidayName(month, day);
            if ("Christmas".equals(name)) {
                out.add("christmas-tree");
                out.add("gifts");
                out.add("snowman");
                out.add("star");
            } else if (name != null) {
                out.add("holiday-elements");
            }
            out.add("shore-logs");
        }
        out.add("river");
        out.add("lake");
        out.add("weather");
        // 3.296 (Tim: "the water blocking
        // the grass"): battery grass drawn
        // IN FRONT of the lake band, blades
        // overlapping the waterline roots
        // to tips. Was painted by SkyCycle
        // first, then the foreground lake
        // band covered its roots.
        out.add("battery-grass");
        if (fg) {
            out.add("foreground-snow-piles");
            out.add("foreground-grass-blades");
        }
        out.add("floating-logs");
        return out.toArray(new String[0]);
    }

    /** 3.296 pure: black triangle ridge
     *  layer present? Never -- removed
     *  entirely (Tim), holiday on or off,
     *  every entrance stage. */
    public static boolean
            blackTriangleRidge296() {
        return false;
    }

    /** 3.296 pure: bare branch trees are
     *  year-round scene (Tim: "The bare
     *  trees stay"), explicit exception
     *  to the foreground holiday rule. */
    public static boolean bareTreesAlways296() {
        return true;
    }

    /** 3.296 pure: battery-grass front
     *  segment clip top (h fraction): just
     *  above the shoreline, so redrawn
     *  blades cross the waterline in front
     *  of the lake and join the SkyCycle
     *  blade tips above. Grass bounds
     *  (clip top .. 1.0h roots) overlap
     *  the full lake band 0.952-0.998h. */
    public static float grassFrontClipTopFrac296() {
        return lakeTopFrac() - 0.006f;
    }

    /** 3.296 pure: SkyCycle battery grass
     *  blade height (h fraction), same
     *  mapping as drawShoreDressing: tuft
     *  (0.05..0.115h) x (1.25*grassClamp
     *  +0.38), grassClamp=0.12+0.88*level,
     *  blade 0.7..1.2 of tuft. Battery
     *  height model unchanged. */
    public static float grassBladeHeightFrac296(
            float batteryPct, float tuftHash,
            float bladeHash) {
        float level = Math.max(0f, Math.min(100f,
                batteryPct)) / 100f;
        float grassClamp = 0.12f + 0.88f * level;
        // 3.348: mirror SkyCycle rescale so
        // height visibly tracks battery
        // (screenshot: amber low-battery grass
        // still near-full height).
        float tuft = (0.05f + tuftHash * 0.065f)
                * (1.12f * grassClamp + 0.18f);
        return tuft * (0.7f + bladeHash * 0.5f);
    }

    /** 3.296 pure: hash01 identical to
     *  SkyCycle's, so front grass segment
     *  lands on the same tufts/blades. */
    public static float grassHash296(int i,
            int seed) {
        long j = (((long) seed * 40503L)
                ^ ((long) i * 2654435761L))
                ^ 2654435769L;
        long j2 = (j ^ (j >> 13)) * 25214903917L;
        return (((j2 ^ (j2 >> 17)) >> 16)
                & 65535L) / 65535f;
    }

    /** 3.295 (Tim, wake: "I can see the
     *  original scene when the screen first
     *  turns on" / "It's the last thing that
     *  enters the scene"): SkyIntroView entrance
     *  overlay staged mountains (0-400ms),
     *  sun/moon cycle (bodyMs), grass/shore
     *  (last 400ms), fade -- drawing ONLY the
     *  original SkyCycle scene, no gated
     *  foregroundDraw. The original scene
     *  therefore completed itself last (grass
     *  stage) before fading to the gated home.
     *  Fix: every SkyCycle host (BackgroundView,
     *  SkyIntroView, SkyGuide preview) draws
     *  foregroundDraw after SkyCycle.draw, so
     *  the holiday gate + centre-pueblo removal
     *  apply at every entrance stage. Pure
     *  stage list (harness): foreground gate is
     *  part of every stage, never a late add. */
    public static String[] entranceStages295() {
        return new String[] {"mountains",
                "body-cycle", "grass", "fade"};
    }

    public static boolean
            entranceStageGated295(String stage) {
        for (String s : entranceStages295()) {
            if (s.equals(stage)) return true;
        }
        return false;
    }

    /** Pure: may this element appear at ANY
     *  entrance stage for the holiday state?
     *  Centre pueblo never; decorative lights
     *  and holiday elements only when on. */
    public static boolean
            entranceElementAllowed295(String el,
                    boolean holidayEnabled,
                    int month, int day) {
        if ("centre-pueblo".equals(el)) {
            return false;
        }
        for (String s : sceneDrawList295(
                holidayEnabled, month, day)) {
            if (s.equals(el)) return true;
        }
        return false;
    }

    /** Holiday themes week, all major holidays, default on. */
    public static boolean isHolidayWeek(int month, int day) {
        return holidayName(month, day) != null;
    }

    /** Holiday name in its theme week, else null. */
    public static String holidayName(int month, int day) {
        // month 1..12; week leading into / around the day.
        if (month == 12 && day >= 18) return "Christmas";
        if (month == 1 && day <= 2) return "New Year";
        if (month == 1 && day >= 12 && day <= 20) return "MLK Day";
        if (month == 2 && day >= 8 && day <= 15) return "Valentine's Day";
        if (month == 2 && day >= 14 && day <= 21) return "Presidents Day";
        if (month == 3 && day >= 11 && day <= 18) return "St Patrick's Day";
        if (month == 5 && day >= 4 && day <= 14) return "Mother's Day";
        if (month == 5 && day >= 23) return "Memorial Day";
        if (month == 6 && day >= 12 && day <= 21) return "Father's Day";
        if (month == 6 && day >= 13 && day <= 20) return "Juneteenth";
        if (month == 7 && day >= 1 && day <= 7) return "Independence Day";
        if (month == 9 && day <= 8) return "Labor Day";
        if (month == 10 && day >= 25) return "Halloween";
        if (month == 11 && day >= 5 && day <= 12) return "Veterans Day";
        if (month == 11 && day >= 20 && day <= 29) return "Thanksgiving";
        // Easter week (computus for current year range).
        if (isEasterWeek(month, day)) return "Easter";
        return null;
    }

    public static boolean isEasterWeek(int month, int day) {
        // Easter Sunday dates 2026-2030, week before to day.
        int[][] easter = {{4, 5}, {3, 28}, {4, 16},
                {4, 1}, {4, 21}};
        for (int[] e : easter) {
            int startDay = e[1] - 7;
            int startMonth = e[0];
            if (startDay < 1) {
                startMonth--;
                startDay += 31;
            }
            if (month == startMonth && day >= startDay
                    && (startMonth != e[0] || day <= e[1])) {
                return true;
            }
            if (month == e[0] && startMonth != e[0]
                    && day <= e[1]) {
                return true;
            }
        }
        return false;
    }

    public static boolean isChristmasWeek(int month, int day) {
        return (month == 12 && day >= 18)
                || (month == 1 && day <= 2);
    }

    /** 3.275 (Tim): scene had too many trees -- 1-2 total. */
    public static int sceneTreeCount(boolean christmas) {
        // Christmas tree + one pine, else two pines.
        return 2;
    }

    public static int puebloLevels() { return 3; }

    // ---- 3.283 holiday behind the lake, strong ----
    // 3.282 read as in front on device: the lake
    // was an oval band 0.955-1.03h, so at the tree
    // x=0.32 its top edge sat at ~0.979h, below the
    // 0.972h holiday ground (no overlap at all),
    // and at the snowman x=0.76 only ~0.008h of
    // overlap (~4% of his height). Now the lake is
    // a broad foreground shape with a curved
    // shoreline: edge 0.942h, mid 0.902h, spanning
    // x 0.16-0.92. Shoreline at tree/snowman x is
    // ~0.928h; holiday ground is 0.958h, so the
    // water drawn AFTER the holiday elements
    // crosses ~0.030h in front of their bases:
    // ~13% of the (smaller, farther) tree and
    // ~18% of the snowman, gifts crossed at
    // 40-57% of their height with tops clear.
    // Pure, harness-tested.
    // 3.284 (Tim: "The holiday scene is in the
    // middle of the lake" + screenshot: lake was a
    // tall blue semicircle/dome rising centre,
    // holiday ground 0.958h well below the
    // ~0.929h shoreline so tree/snowman/gifts
    // stood in the water; "It should be back by
    // the original pueblo building"). Now: flat
    // horizontal lake band across the full width,
    // shoreline near-horizontal (centre 0.952h,
    // edges 0.956h, rise only 0.004h -- no dome),
    // holiday ground = pueblo base 0.945h (same
    // depth plane, flanking the pueblo), visible
    // far-shore land strip between bases and
    // shoreline, water overlaps nothing but the
    // shoreline edge. Pure, harness-tested.
    public static float lakeLeftFrac() { return -0.02f; }
    public static float lakeRightFrac() { return 1.02f; }
    /** Highest shoreline point (curve middle). */
    public static float lakeTopFrac() { return 0.952f; }
    public static float lakeShoreEdgeFrac() {
        return 0.956f;
    }
    public static float lakeBottomFrac() {
        return 0.998f;
    }
    /** Dome rise: edge minus centre shoreline.
     *  3.283 was 0.040h (dome); 3.284 is 0.004h
     *  (flat water, slight curve only). */
    public static float lakeShoreRiseFrac() {
        return lakeShoreEdgeFrac() - lakeTopFrac();
    }
    /** Top of the visible far-shore land/snow
     *  strip the pueblo/holiday/pine stand on. */
    public static float farShoreStripTopFrac() {
        return 0.926f;
    }
    /** Shoreline y (h fraction) at x (w fraction):
     *  quadratic curve edge->mid->edge. Outside the
     *  lake span returns the edge value. */
    public static float lakeTopAtFrac(float xFrac) {
        float t = (xFrac - lakeLeftFrac())
                / (lakeRightFrac() - lakeLeftFrac());
        t = Math.max(0f, Math.min(1f, t));
        float u = 1f - t;
        // Matches the drawn quadTo: control point
        // 2*top-edge, so the curve itself passes
        // through lakeTopFrac at the centre.
        return u * u * lakeShoreEdgeFrac()
                + 2f * u * t * (2f * lakeTopFrac()
                        - lakeShoreEdgeFrac())
                + t * t * lakeShoreEdgeFrac();
    }
    /** Far-shore ground line for holiday elements:
     *  exactly the pueblo base line (Tim: back by
     *  the original pueblo building, same depth
     *  plane), above the 0.952-0.956h shoreline,
     *  so bodies stand on land behind the lake. */
    public static float holidayGroundFrac() {
        return puebloBaseFrac();
    }
    /** 3.293: holiday group by the ORIGINAL
     *  adobe building (SkyLandmark cx~0.70w,
     *  back right), not the removed centre
     *  pueblo: tree left of it, gifts under
     *  it, snowman right of it, all on the
     *  far-shore ground behind the lake. */
    public static float originalPuebloXFrac() {
        return 0.70f;
    }
    public static float christmasTreeXFrac() {
        return 0.52f;
    }
    public static float snowmanXFrac() { return 0.80f; }
    /** Holiday scale vs pueblo (height 0.20h):
     *  tree 0.175h + star rays reach ~pueblo
     *  roofline, snowman 0.155h clearly shorter,
     *  gifts small at the base. */
    public static float christmasTreeHeightFrac() {
        return 0.175f;
    }
    public static float snowmanScale283() {
        return 0.80f;
    }
    /** Snowman drawn height: hat top is 0.194h
     *  above base unscaled, times the far-shore
     *  scale. */
    public static float snowmanHeightFrac() {
        return 0.194f * snowmanScale283();
    }
    /** Signed water overlap at an element base:
     *  negative in 3.284 = clearance, the base
     *  sits that far above the shoreline on land. */
    public static float holidayOverlapFrac(
            float xFrac) {
        return holidayGroundFrac()
                - lakeTopAtFrac(xFrac);
    }
    public static float snowmanOverlapShare() {
        return holidayOverlapFrac(snowmanXFrac())
                / snowmanHeightFrac();
    }
    public static float treeOverlapShare() {
        return holidayOverlapFrac(
                christmasTreeXFrac())
                / christmasTreeHeightFrac();
    }
    /** Gifts: {xFrac, topFrac, sizeWFrac}. Height
     *  drawn is size*0.75 in w units. */
    public static float[][] giftGeometry283() {
        // {xFrac, unusedTop, sizeWFrac}; gifts are
        // bottom-anchored on the holiday ground
        // line (see giftBottomFrac), fully above
        // the waterline, small at the tree base.
        return new float[][] {
                {0.455f, 0f, 0.044f},
                {0.505f, 0f, 0.036f},
                {0.555f, 0f, 0.040f}};
    }
    public static float giftHeightFrac(int i,
                                       float aspect) {
        return giftGeometry283()[i][2] * 0.75f
                / aspect;
    }
    public static float giftBottomFrac(int i,
                                       float aspect) {
        return holidayGroundFrac();
    }
    public static float giftTopFrac(int i,
                                    float aspect) {
        return giftBottomFrac(i, aspect)
                - giftHeightFrac(i, aspect);
    }
    /** Share of gift height behind the shoreline
     *  (water in front), at its centre x. */
    public static float giftOverlapShare(int i,
                                         float aspect) {
        float[] g = giftGeometry283()[i];
        float shore = lakeTopAtFrac(
                g[0] + g[2] / 2f);
        return (giftBottomFrac(i, aspect) - shore)
                / giftHeightFrac(i, aspect);
    }
    /** Gift top clearance above the shoreline. */
    public static float giftTopClearanceFrac(
            int i) {
        float[] g = giftGeometry283()[i];
        return lakeTopAtFrac(g[0] + g[2] / 2f)
                - giftTopFrac(i, 2.2f);
    }
    /** Scene draw order, back to front: holiday
     *  elements (tree/lights/star/gifts/snowman/
     *  shadows/mounds/glows) before the river/lake,
     *  pueblo and pine in front of it. */
    public static String[] sceneDrawOrder282() {
        return new String[] {"mountains", "holiday",
                "river-lake", "pine", "logs-grass",
                "weather", "pueblo"};
    }
    public static int drawOrderIndex282(String el) {
        String[] order = sceneDrawOrder282();
        for (int i = 0; i < order.length; i++) {
            if (order[i].equals(el)) return i;
        }
        return -1;
    }

    // ---- 3.283 z-order (Tim): only grass in
    // front of the lake; floating logs on the
    // surface, nothing blocking them ----
    // Back-to-front: mountains, pueblo, pine,
    // holiday, shore logs, river, lake+ripples,
    // weather atmosphere (drawn before the
    // floating logs so streaks never cover them),
    // grass at its existing battery-height form
    // (only scene element in front of the lake
    // water), then floating logs on the surface
    // drawn after grass so no blade covers them.
    public static String[] sceneDrawOrder283() {
        return new String[] {"mountains", "pueblo",
                "pine", "holiday", "shore-logs",
                "river", "lake", "weather",
                "grass", "floating-logs"};
    }
    public static int drawOrderIndex283(String el) {
        String[] order = sceneDrawOrder283();
        for (int i = 0; i < order.length; i++) {
            if (order[i].equals(el)) return i;
        }
        return -1;
    }
    public static float puebloBaseFrac() {
        return 0.945f;
    }
    public static float puebloHeightFrac() {
        return 0.20f;
    }
    public static float puebloOverlapShare() {
        return (puebloBaseFrac()
                - lakeTopAtFrac(0.50f))
                / puebloHeightFrac();
    }
    public static float pineBaseFrac() {
        // Same far-shore plane as pueblo/holiday
        // (3.283 pine base 0.958h stood in water).
        return puebloBaseFrac();
    }
    public static float pineOverlapFrac(float x) {
        return pineBaseFrac() - lakeTopAtFrac(x);
    }
    /** Floating logs: {laneCenterYFrac,
     *  lengthWFrac, heightHFrac, periodMs,
     *  phaseOffset}. Drawn after grass (grass
     *  keeps its existing battery height, never
     *  shortened for the logs); tops stay below
     *  the shoreline so they sit on the lake. */
    public static float[][] floatingLogGeometry283() {
        return new float[][] {
                {0.967f, 0.17f, 0.016f, 95000f, 0.12f},
                {0.976f, 0.21f, 0.018f, 72000f, 0.55f},
                {0.971f, 0.13f, 0.015f, 115000f, 0.82f}};
    }
    public static float floatingLogBottomMaxFrac() {
        float max = 0f;
        for (float[] log : floatingLogGeometry283()) {
            // + bob amplitude 0.002h.
            max = Math.max(max,
                    log[0] + log[2] / 2f + 0.002f);
        }
        return max;
    }
    public static float floatingLogTopMinFrac() {
        float min = 1f;
        for (float[] log : floatingLogGeometry283()) {
            min = Math.min(min,
                    log[0] - log[2] / 2f - 0.002f);
        }
        return min;
    }
    /** Grass exactly as before 3.283 (Tim: height
     *  based on battery level -- the SkyCycle/
     *  SceneStats grass mapping is untouched, and
     *  these foreground snow piles/blades keep
     *  their original geometry): pile top
     *  1.005h - snowPile*0.035h, 90 blades
     *  0.012-0.030h with gust sway. */
    public static float grassPileTopMinFrac() {
        return 1.005f - 0.035f;
    }
    public static float grassBladeMaxFrac() {
        return 0.030f;
    }
    public static float grassBladeTopMinFrac() {
        return grassPileTopMinFrac()
                - grassBladeMaxFrac();
    }
    /** Floating log left-edge x fraction, drifting
     *  left-to-right and wrapping; wind speeds the
     *  drift within a clamped range. */
    public static float floatingLogXFrac(int i,
            long now, float windKmh) {
        float[] log = floatingLogGeometry283()[i];
        float speed = Math.max(0.5f, Math.min(1.8f,
                0.55f + windKmh / 28f));
        double phase = (now * speed / log[3]
                + log[4]) % 1.0;
        if (phase < 0) phase += 1.0;
        return (float) (-0.24 + phase * 1.42);
    }

    /**
     * 3.276 (Tim): Christmas lights resemble the
     * battery -- brightness tracks battery level, and
     * at 10% and below they flicker and fade out
     * toward empty. Returns 0..1 for one bulb.
     */
    public static float lightBrightnessForBattery(
            float pct, int index, long now) {
        float level = Math.max(0f,
                Math.min(100f, pct)) / 100f;
        // Full battery full brightness; dimmer as it
        // drains (still clearly lit mid-charge).
        float base = 0.22f + 0.78f * level;
        if (level > 0.10f) {
            return base;
        }
        // 10% and below: fade toward out as it empties,
        // with per-bulb flicker that deepens.
        float fade = level / 0.10f;
        float severity = 1f - fade;
        long bucket = now / 90L;
        long hash = (bucket * 2654435761L)
                ^ ((index + 1L) * 40503L)
                ^ (bucket << 7);
        float roll = ((hash >>> 8) & 0xFFFFL)
                / 65535f;
        float flicker = 1f;
        if (roll < 0.15f + 0.55f * severity) {
            // Dropout: deeper and more often near empty.
            flicker = 0.08f + 0.35f * roll;
        } else if (roll < 0.45f + 0.30f * severity) {
            flicker = 0.45f + 0.40f * roll;
        }
        return Math.max(0f, Math.min(1f,
                base * (0.12f + 0.88f * fade) * flicker));
    }

    /** True when lights are in flicker/fade territory. */
    public static boolean lightsFlickering(float pct) {
        return pct <= 10f;
    }

    /**
     * 3.276 (Tim): snowman with no gaps -- snowball
     * centres/radii overlap at any aspect (radius in
     * width units, centre height in height units;
     * worst case tall phone h/w ~2.2).
     */
    public static float[][] snowmanBalls() {
        return new float[][] {
                {0.070f, 0.034f}, {0.056f, 0.082f},
                {0.040f, 0.118f}};
    }

    /** Overlap check: centre gap < sum of radii. */
    public static boolean snowmanNoGaps(float aspect) {
        float[][] b = snowmanBalls();
        for (int i = 0; i + 1 < b.length; i++) {
            float gap = (b[i + 1][1] - b[i][1])
                    * aspect;
            if (gap >= b[i][0] + b[i + 1][0]) {
                return false;
            }
        }
        // Bottom ball reaches the ground line.
        return b[0][1] * aspect <= b[0][0] + 0.02f;
    }

    /** Refresh cached battery % (sticky intent). */
    private static void refreshBattery(Context ctx,
            long now) {
        if (ctx == null
                || now - batteryReadAt < 5000L) {
            return;
        }
        batteryReadAt = now;
        try {
            Intent intent = ctx.registerReceiver(null,
                    new IntentFilter(
                            Intent.ACTION_BATTERY_CHANGED));
            if (intent != null) {
                int level = intent.getIntExtra(
                        BatteryManager.EXTRA_LEVEL, -1);
                int scale = intent.getIntExtra(
                        BatteryManager.EXTRA_SCALE, -1);
                if (level >= 0 && scale > 0) {
                    batteryPct = 100f * level / scale;
                }
                int status330 = intent.getIntExtra(
                        BatteryManager.EXTRA_STATUS, -1);
                batteryCharging330 =
                        status330 == BatteryManager
                                .BATTERY_STATUS_CHARGING
                        || status330 == BatteryManager
                                .BATTERY_STATUS_FULL;
            }
        } catch (Throwable ignored) {
        }
    }

    public static int holidayLightColor(int index) {
        int[] colors = {0xFFFF4444, 0xFFFFCC33, 0xFF44DD66,
                0xFF4488FF, 0xFFFF66CC};
        return colors[((index % colors.length)
                + colors.length) % colors.length];
    }

    /** Animated elements per holiday (Tim: list + create). */
    public static String[] holidayElements(String holiday) {
        if (holiday == null) return new String[0];
        switch (holiday) {
            case "Christmas":
                return new String[] {"tree", "lights",
                        "landmark", "gifts", "snowman",
                        "snow"};
            case "New Year":
            case "Independence Day":
                return new String[] {"fireworks", "stars",
                        "bunting"};
            case "Valentine's Day":
                return new String[] {"hearts", "roses"};
            case "St Patrick's Day":
                return new String[] {"shamrocks", "rainbow",
                        "gold"};
            case "Easter":
                return new String[] {"eggs", "bunny",
                        "flowers"};
            case "Halloween":
                return new String[] {"pumpkins", "ghost",
                        "bats", "moon"};
            case "Thanksgiving":
                return new String[] {"turkey", "leaves",
                        "pumpkins"};
            case "Mother's Day":
            case "Father's Day":
                return new String[] {"flowers", "hearts",
                        "sun"};
            case "Memorial Day":
            case "Veterans Day":
            case "Presidents Day":
            case "MLK Day":
            case "Juneteenth":
            case "Labor Day":
                return new String[] {"flags", "bunting",
                        "stars"};
            default:
                return new String[] {"bunting", "stars"};
        }
    }

    public static boolean isSkyType(String type) {
        return "sky".equals(type);
    }

    // ---- draw hook (foreground only, 3.280) ----

    /**
     * Called from BackgroundView.onDraw AFTER the
     * original opaque background/scene draw, on both
     * return paths. Sky-type home only; photo /
     * gradient / color backgrounds render exactly as
     * before 3.273 with nothing added. No wallpaper
     * bitmap, tint, wash, parallax or alpha state.
     */
    public static void foregroundDraw(View view,
                                      Canvas canvas) {
        try {
            if (view == null || canvas == null
                    || view.getWidth() <= 0
                    || view.getHeight() <= 0) {
                return;
            }
            registerSceneView292(view);
            if (!isSkyType(Backgrounds.effectiveType(
                    view.getContext()))) {
                return;
            }
            // 3.283: canvas state must never leak
            // into pager/clock siblings if the
            // foreground draw throws mid-save --
            // a leaked clip/transform can leave
            // home clipped/black while the ring
            // (separate top layer) still works.
            int save = canvas.save();
            try {
                drawSnowForeground(view, canvas);
            } finally {
                canvas.restoreToCount(save);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void drawDetailedPine(Canvas canvas,
            int w, int h, float tx, float base, float th,
            float dim, float gustNow, long seed,
            boolean christmasLights, long now) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Random rnd = new Random(seed);
        // Ground shadow + snow mound at roots.
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(Math.round(90f * dim),
                20, 30, 45));
        canvas.drawOval(new RectF(tx - w * 0.09f,
                base - h * 0.008f, tx + w * 0.09f,
                base + h * 0.012f), p);
        p.setColor(shade(0xFFF4F8FF, dim));
        canvas.drawOval(new RectF(tx - w * 0.07f,
                base - h * 0.014f, tx + w * 0.07f,
                base + h * 0.006f), p);
        // Tapered trunk with bark lines + roots.
        android.graphics.Path trunk =
                new android.graphics.Path();
        trunk.moveTo(tx - w * 0.011f, base);
        trunk.lineTo(tx - w * 0.004f, base - th * 0.92f);
        trunk.lineTo(tx + w * 0.004f, base - th * 0.92f);
        trunk.lineTo(tx + w * 0.011f, base);
        trunk.close();
        p.setColor(shade(0xFF4A3320, dim));
        canvas.drawPath(trunk, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(shade(0xFF2E1F12, dim));
        p.setStrokeWidth(Math.max(1f, w * 0.0016f));
        for (int i = 0; i < 5; i++) {
            float bx = tx + (i - 2) * w * 0.0035f;
            canvas.drawLine(bx, base - th * 0.02f,
                    bx * 0.4f + tx * 0.6f,
                    base - th * (0.35f + i * 0.1f), p);
        }
        canvas.drawLine(tx, base - th * 0.03f,
                tx - w * 0.035f, base + h * 0.004f, p);
        canvas.drawLine(tx, base - th * 0.03f,
                tx + w * 0.035f, base + h * 0.004f, p);
        // Layered drooping branches, bottom widest.
        int tiers = 8;
        for (int tier = 0; tier < tiers; tier++) {
            float f = tier / (float) (tiers - 1);
            float ty = base - th * (0.14f + f * 0.78f);
            float tw = w * (0.095f * (1f - f * 0.78f));
            float swayT = sway(gustNow, 0.3f + f * 0.7f,
                    w * 0.01f);
            // Foliage mass: overlapping ellipses,
            // dark underside to lit top.
            for (int layer = 0; layer < 3; layer++) {
                float lf = layer / 2f;
                p.setStyle(Paint.Style.FILL);
                int col = layer == 0 ? 0xFF0F2E1E
                        : layer == 1 ? 0xFF17452C
                        : 0xFF22663E;
                p.setColor(shade(col, dim));
                float ew = tw * (1f - lf * 0.22f);
                float ey = ty - th * 0.035f * lf;
                canvas.drawOval(new RectF(
                        tx - ew + swayT * lf,
                        ey - th * 0.045f,
                        tx + ew + swayT * lf,
                        ey + th * 0.035f), p);
            }
            // Individual drooping branch strokes +
            // needle ticks + snow on top of branches.
            for (int side = -1; side <= 1; side += 2) {
                for (int b = 0; b < 4; b++) {
                    float bf = 0.35f + b * 0.2f;
                    float ex = tx + side * tw * bf
                            + swayT;
                    float ey = ty + th * 0.028f * bf
                            - th * 0.02f;
                    p.setStyle(Paint.Style.STROKE);
                    p.setColor(shade(0xFF2A5A38, dim));
                    p.setStrokeWidth(Math.max(1.5f,
                            w * 0.0028f * (1f - f * 0.5f)));
                    android.graphics.Path br =
                            new android.graphics.Path();
                    br.moveTo(tx, ty - th * 0.03f);
                    br.quadTo(tx + side * tw * bf * 0.55f,
                            ty - th * 0.045f, ex, ey);
                    canvas.drawPath(br, p);
                    // Needles.
                    p.setColor(shade(0xFF35804E, dim));
                    p.setStrokeWidth(Math.max(1f,
                            w * 0.0013f));
                    for (int n = 0; n < 4; n++) {
                        float nx = tx + side * tw * bf
                                * (0.55f + n * 0.13f)
                                + swayT;
                        float ny = ty - th * 0.03f
                                + n * th * 0.008f;
                        canvas.drawLine(nx, ny,
                                nx + side * w * 0.008f,
                                ny + th * 0.018f, p);
                    }
                    // Snow resting on branch top.
                    if (b >= 2) {
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(shade(0xF2F7FCFF, dim));
                        canvas.drawOval(new RectF(
                                ex - w * 0.018f,
                                ey - th * 0.016f,
                                ex + w * 0.018f,
                                ey - th * 0.002f), p);
                    }
                }
            }
        }
        // Tip.
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF22663E, dim));
        float tipSway = sway(gustNow, 1f, w * 0.01f);
        android.graphics.Path tip =
                new android.graphics.Path();
        tip.moveTo(tx - w * 0.016f, base - th * 0.90f);
        tip.lineTo(tx + tipSway, base - th * 1.02f);
        tip.lineTo(tx + w * 0.016f, base - th * 0.90f);
        tip.close();
        canvas.drawPath(tip, p);
        if (christmasLights) {
            // Garland spirals + ornaments + lights.
            p.setStyle(Paint.Style.STROKE);
            p.setColor(shade(0xFFC9A227, dim));
            p.setStrokeWidth(Math.max(1.5f, w * 0.002f));
            for (int g = 0; g < 5; g++) {
                float gy = base - th * (0.22f + g * 0.15f);
                float gw = w * 0.085f
                        * (1f - g * 0.16f);
                android.graphics.Path gar =
                        new android.graphics.Path();
                gar.moveTo(tx - gw, gy);
                gar.quadTo(tx, gy + th * 0.07f,
                        tx + gw, gy);
                canvas.drawPath(gar, p);
            }
            for (int i = 0; i < 54; i++) {
                float fy = base - th * (0.16f
                        + rnd.nextFloat() * 0.80f);
                float spread = w * 0.09f
                        * (base - fy) / th;
                float fx = tx + (rnd.nextFloat() - 0.5f)
                        * 2f * spread;
                boolean on = ((now / 380L) + i) % 3L != 0L;
                int col = holidayLightColor(i);
                float bright = lightBrightnessForBattery(
                        batteryPct, i, now);
                // Glow halo then bulb / ornament.
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb(Math.round(
                        (on ? 70 : 18) * bright),
                        Color.red(col), Color.green(col),
                        Color.blue(col)));
                canvas.drawCircle(fx, fy, w * 0.011f, p);
                p.setColor(Color.argb(Math.round(
                        (on ? 255 : 90) * bright),
                        Color.red(col), Color.green(col),
                        Color.blue(col)));
                canvas.drawCircle(fx, fy,
                        Math.max(2f, w * 0.0048f), p);
                p.setColor(Color.argb(Math.round(
                        (on ? 220 : 60) * bright),
                        255, 255, 255));
                canvas.drawCircle(fx - w * 0.0015f,
                        fy - w * 0.0015f,
                        Math.max(1f, w * 0.0016f), p);
            }
            // Star with rays.
            float starY = base - th * 1.05f;
            float starBright = lightBrightnessForBattery(
                    batteryPct, 999, now);
            p.setColor(Color.argb(Math.round(
                    255f * starBright), 255, 217, 74));
            canvas.drawCircle(tx + tipSway, starY,
                    w * 0.010f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.5f, w * 0.003f));
            canvas.drawLine(tx + tipSway - w * 0.024f,
                    starY, tx + tipSway + w * 0.024f,
                    starY, p);
            canvas.drawLine(tx + tipSway,
                    starY - h * 0.016f, tx + tipSway,
                    starY + h * 0.016f, p);
            canvas.drawLine(tx + tipSway - w * 0.015f,
                    starY - h * 0.010f,
                    tx + tipSway + w * 0.015f,
                    starY + h * 0.010f, p);
            canvas.drawLine(tx + tipSway + w * 0.015f,
                    starY - h * 0.010f,
                    tx + tipSway - w * 0.015f,
                    starY + h * 0.010f, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** 3.275: pueblo with luminarias (Tim: lights pueblo). */
    private static void drawPueblo(Canvas canvas, int w,
            int h, float cx, float base, float dim,
            long now, boolean decorativeLights) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Shadow.
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(Math.round(90f * dim),
                20, 30, 45));
        canvas.drawOval(new RectF(cx - w * 0.19f,
                base - h * 0.008f, cx + w * 0.19f,
                base + h * 0.014f), p);
        // Stepped adobe levels, widest at bottom.
        float[][] levels = {
                {0.34f, 0.075f, 0xFF9A6B4A},
                {0.26f, 0.065f, 0xFFA97A55},
                {0.17f, 0.060f, 0xFFB8895F}};
        float y = base;
        float[] roofY = new float[levels.length];
        float[] roofHalf = new float[levels.length];
        for (int i = 0; i < levels.length; i++) {
            float lw = w * levels[i][0];
            float lh = h * levels[i][1];
            float x0 = cx - lw / 2f
                    + (i == 1 ? w * 0.02f : 0f);
            float top = y - lh;
            roofY[i] = top;
            roofHalf[i] = lw / 2f;
            // Adobe wall with rounded corners.
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade((int) levels[i][2], dim));
            canvas.drawRoundRect(new RectF(x0, top,
                    x0 + lw, y + h * 0.004f),
                    w * 0.012f, w * 0.012f, p);
            // Sunlit left face / shaded right face.
            p.setColor(Color.argb(
                    Math.round(46f * dim), 255, 220, 180));
            canvas.drawRoundRect(new RectF(x0, top,
                    x0 + lw * 0.45f, y),
                    w * 0.012f, w * 0.012f, p);
            p.setColor(Color.argb(
                    Math.round(52f * dim), 40, 24, 16));
            canvas.drawRect(x0 + lw * 0.78f, top,
                    x0 + lw, y, p);
            // Adobe texture speckles (deterministic).
            Random tex = new Random(500L + i);
            p.setColor(Color.argb(
                    Math.round(40f * dim), 70, 45, 30));
            for (int t = 0; t < 26; t++) {
                canvas.drawCircle(
                        x0 + tex.nextFloat() * lw,
                        top + tex.nextFloat() * lh,
                        Math.max(1f, w * 0.0016f), p);
            }
            // Parapet + snow on roof edge.
            p.setColor(shade(0xFF8A5F40, dim));
            canvas.drawRoundRect(new RectF(
                    x0 - w * 0.004f, top - h * 0.008f,
                    x0 + lw + w * 0.004f, top + h * 0.006f),
                    w * 0.006f, w * 0.006f, p);
            p.setColor(shade(0xFFF4F8FF, dim));
            canvas.drawOval(new RectF(x0 - w * 0.002f,
                    top - h * 0.013f, x0 + lw + w * 0.002f,
                    top - h * 0.002f), p);
            // Vigas: beam ends under the parapet.
            p.setColor(shade(0xFF5A3D24, dim));
            int vigas = 5 + i;
            for (int v = 0; v < vigas; v++) {
                float vx = x0 + lw * (0.10f
                        + 0.80f * v / (vigas - 1f));
                canvas.drawCircle(vx, top + h * 0.016f,
                        w * 0.006f, p);
                p.setColor(shade(0xFF7A5636, dim));
                canvas.drawCircle(vx, top + h * 0.016f,
                        w * 0.003f, p);
                p.setColor(shade(0xFF5A3D24, dim));
            }
            y = top;
        }
        float topY = y;
        // Warm lit windows with frames + cross bars.
        float[][] wins = {
                {-0.11f, 0.045f}, {0.09f, 0.045f},
                {-0.07f, 0.115f}, {0.08f, 0.115f},
                {0.0f, 0.172f}};
        for (int i = 0; i < wins.length; i++) {
            float wx = cx + w * wins[i][0];
            float wy = base - h * wins[i][1];
            float ww = w * 0.030f;
            float wh = h * 0.034f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(80, 255, 190, 90));
            canvas.drawOval(new RectF(wx - ww,
                    wy - wh * 0.7f, wx + ww,
                    wy + wh * 0.9f), p);
            p.setColor(shade(0xFF4A3320, dim));
            canvas.drawRoundRect(new RectF(
                    wx - ww / 2f - w * 0.004f,
                    wy - wh / 2f - h * 0.004f,
                    wx + ww / 2f + w * 0.004f,
                    wy + wh / 2f + h * 0.004f),
                    w * 0.004f, w * 0.004f, p);
            boolean flicker = ((now / 700L) + i) % 5L != 0L;
            p.setColor(flicker ? 0xFFFFC766 : 0xFFE8A84B);
            canvas.drawRect(wx - ww / 2f, wy - wh / 2f,
                    wx + ww / 2f, wy + wh / 2f, p);
            p.setColor(shade(0xFF4A3320, dim));
            canvas.drawRect(wx - w * 0.0018f,
                    wy - wh / 2f, wx + w * 0.0018f,
                    wy + wh / 2f, p);
            canvas.drawRect(wx - ww / 2f,
                    wy - h * 0.002f, wx + ww / 2f,
                    wy + h * 0.002f, p);
        }
        // Turquoise door + step + ristras.
        float dx = cx - w * 0.018f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF2E7D86, dim));
        canvas.drawRoundRect(new RectF(dx, base - h * 0.062f,
                dx + w * 0.040f, base),
                w * 0.008f, w * 0.008f, p);
        p.setColor(shade(0xFF1F5A61, dim));
        for (int i = 0; i < 3; i++) {
            canvas.drawRect(dx + w * (0.008f + i * 0.011f),
                    base - h * 0.058f,
                    dx + w * (0.010f + i * 0.011f),
                    base - h * 0.004f, p);
        }
        p.setColor(0xFFFFD94A);
        canvas.drawCircle(dx + w * 0.033f,
                base - h * 0.030f, w * 0.0035f, p);
        // Ristras: strings of red chiles by the door.
        for (int side = 0; side < 2; side++) {
            float rx = dx - w * 0.016f
                    + side * w * 0.072f;
            for (int c = 0; c < 7; c++) {
                float cy2 = base - h * (0.058f
                        - c * 0.007f);
                p.setColor(shade(c % 2 == 0
                        ? 0xFFC0392B : 0xFFA93226, dim));
                canvas.drawOval(new RectF(
                        rx - w * 0.005f, cy2 - h * 0.005f,
                        rx + w * 0.005f, cy2 + h * 0.005f),
                        p);
            }
        }
        // Ladder to the roof.
        p.setStyle(Paint.Style.STROKE);
        p.setColor(shade(0xFF6B4A2C, dim));
        p.setStrokeWidth(Math.max(2f, w * 0.004f));
        float ladX = cx + w * 0.125f;
        canvas.drawLine(ladX, base,
                ladX - w * 0.018f, topY - h * 0.028f, p);
        canvas.drawLine(ladX + w * 0.032f, base,
                ladX + w * 0.014f, topY - h * 0.028f, p);
        p.setStrokeWidth(Math.max(1.5f, w * 0.003f));
        for (int r = 0; r < 7; r++) {
            float f = r / 6f;
            float ry = base - (base - topY
                    + h * 0.02f) * f;
            float rx0 = ladX - w * 0.018f * f;
            canvas.drawLine(rx0, ry, rx0 + w * 0.032f,
                    ry, p);
        }
        // Luminarias + string lights: holiday
        // decoration (3.293, Tim confirmed) --
        // off with Holiday themes. Warm windows
        // above stay either way.
        if (decorativeLights) {
        // Luminarias: glowing paper bags along every
        // roofline, flickering.
        for (int i = 0; i < levels.length; i++) {
            float x0 = cx - roofHalf[i]
                    + (i == 1 ? w * 0.02f : 0f);
            int bags = 7 - i;
            for (int b = 0; b < bags; b++) {
                float bx = x0 + (roofHalf[i] * 2f)
                        * (b + 0.5f) / bags;
                float by = roofY[i] - h * 0.010f;
                boolean on = ((now / 520L) + b * 3 + i)
                        % 6L != 0L;
                float bright = lightBrightnessForBattery(
                        batteryPct, 200 + i * 10 + b, now);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb(Math.round(
                        (on ? 90 : 30) * bright),
                        255, 180, 80));
                canvas.drawCircle(bx, by - h * 0.008f,
                        w * 0.016f, p);
                p.setColor(Color.argb(Math.round(
                        255f * (0.35f + 0.65f * bright)),
                        on ? 255 : 216, on ? 217 : 185,
                        on ? 160 : 138));
                android.graphics.Path bag =
                        new android.graphics.Path();
                bag.moveTo(bx - w * 0.009f, by);
                bag.lineTo(bx - w * 0.007f,
                        by - h * 0.018f);
                bag.lineTo(bx + w * 0.007f,
                        by - h * 0.018f);
                bag.lineTo(bx + w * 0.009f, by);
                bag.close();
                canvas.drawPath(bag, p);
                p.setColor(Color.argb(Math.round(
                        (on ? 255 : 120) * bright),
                        255, 240, 200));
                canvas.drawCircle(bx, by - h * 0.009f,
                        w * 0.0035f, p);
            }
        }
        // String lights sagging across the front.
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.argb(160, 30, 30, 30));
        p.setStrokeWidth(Math.max(1f, w * 0.0016f));
        float sy0 = base - h * 0.082f;
        android.graphics.Path wire =
                new android.graphics.Path();
        wire.moveTo(cx - w * 0.16f, sy0);
        wire.quadTo(cx, sy0 + h * 0.035f,
                cx + w * 0.16f, sy0);
        canvas.drawPath(wire, p);
        for (int i = 0; i < 13; i++) {
            float f = i / 12f;
            float bx = cx - w * 0.16f + w * 0.32f * f;
            float by = sy0 + h * 0.035f
                    * 4f * f * (1f - f) * 0.5f
                    + h * 0.006f;
            boolean on = ((now / 420L) + i) % 2L == 0L;
            int col = holidayLightColor(i);
            float bright = lightBrightnessForBattery(
                    batteryPct, 100 + i, now);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(Math.round(
                    (on ? 80 : 20) * bright),
                    Color.red(col), Color.green(col),
                    Color.blue(col)));
            canvas.drawCircle(bx, by, w * 0.012f, p);
            p.setColor(Color.argb(Math.round(
                    (on ? 255 : 90) * bright),
                    Color.red(col), Color.green(col),
                    Color.blue(col)));
            canvas.drawCircle(bx, by, w * 0.005f, p);
        }
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** 3.293: luminarias + coloured string
     *  lights on the ORIGINAL adobe building
     *  (SkyLandmark drawAdobe, cx~0.70w, roof
     *  lines ~0.71-0.77h in Tim's screenshot
     *  composition). Holiday decoration only:
     *  caller gates by holiday_themes pref.
     *  Battery brightness/flicker as before.
     *  Alignment is approximate -- landmark
     *  position is location/biome dependent;
     *  not device-confirmed. */
    private static void
            drawOriginalPuebloLights293(
                    Canvas canvas, int w, int h,
                    float dim, long now) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx = w * originalPuebloXFrac();
        // Luminaria bags along two roof lines.
        float[][] rows = {
                {0.715f, 0.085f, 7f},
                {0.748f, 0.105f, 9f}};
        for (int r = 0; r < rows.length; r++) {
            float by = h * rows[r][0];
            float half = w * rows[r][1];
            int bags = (int) rows[r][2];
            for (int b = 0; b < bags; b++) {
                float bx = cx - half
                        + 2f * half * (b + 0.5f)
                                / bags;
                boolean on = ((now / 520L)
                        + b * 3 + r) % 6L != 0L;
                float bright =
                        lightBrightnessForBattery(
                                batteryPct,
                                200 + r * 10 + b,
                                now);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb(Math.round(
                        (on ? 90 : 30) * bright),
                        255, 180, 80));
                canvas.drawCircle(bx,
                        by - h * 0.008f,
                        w * 0.014f, p);
                p.setColor(Color.argb(Math.round(
                        255f * (0.35f
                                + 0.65f * bright)),
                        on ? 255 : 216,
                        on ? 217 : 185,
                        on ? 160 : 138));
                android.graphics.Path bag =
                        new android.graphics.Path();
                bag.moveTo(bx - w * 0.008f, by);
                bag.lineTo(bx - w * 0.006f,
                        by - h * 0.016f);
                bag.lineTo(bx + w * 0.006f,
                        by - h * 0.016f);
                bag.lineTo(bx + w * 0.008f, by);
                bag.close();
                canvas.drawPath(bag, p);
                p.setColor(Color.argb(Math.round(
                        (on ? 255 : 120) * bright),
                        255, 240, 200));
                canvas.drawCircle(bx,
                        by - h * 0.008f,
                        w * 0.0032f, p);
            }
        }
        // Coloured string lights sagging across
        // the original building front.
        float sy0 = h * 0.772f;
        float half = w * 0.115f;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.argb(160, 30, 30, 30));
        p.setStrokeWidth(Math.max(1f,
                w * 0.0016f));
        android.graphics.Path wire =
                new android.graphics.Path();
        wire.moveTo(cx - half, sy0);
        wire.quadTo(cx, sy0 + h * 0.030f,
                cx + half, sy0);
        canvas.drawPath(wire, p);
        for (int i = 0; i < 13; i++) {
            float f = i / 12f;
            float bx = cx - half + 2f * half * f;
            float by = sy0 + h * 0.030f
                    * 4f * f * (1f - f) * 0.5f
                    + h * 0.005f;
            boolean on = ((now / 420L) + i)
                    % 2L == 0L;
            int col = holidayLightColor(i);
            float bright =
                    lightBrightnessForBattery(
                            batteryPct, 100 + i,
                            now);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(Math.round(
                    (on ? 80 : 20) * bright),
                    Color.red(col),
                    Color.green(col),
                    Color.blue(col)));
            canvas.drawCircle(bx, by,
                    w * 0.011f, p);
            p.setColor(Color.argb(Math.round(
                    (on ? 255 : 90) * bright),
                    Color.red(col),
                    Color.green(col),
                    Color.blue(col)));
            canvas.drawCircle(bx, by,
                    w * 0.0045f, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** 3.275: detailed snowman (Tim: snowman detail). */
    private static void drawDetailedSnowman(
            Canvas canvas, int w, int h, float sx,
            float base, float dim, float gustNow,
            long now) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        // Shadow + snow mound.
        p.setColor(Color.argb(Math.round(90f * dim),
                20, 30, 45));
        canvas.drawOval(new RectF(sx - w * 0.075f,
                base - h * 0.006f, sx + w * 0.085f,
                base + h * 0.012f), p);
        p.setColor(shade(0xFFF4F8FF, dim));
        canvas.drawOval(new RectF(sx - w * 0.065f,
                base - h * 0.012f, sx + w * 0.065f,
                base + h * 0.006f), p);
        // Three shaded snowballs, overlapping so
        // there are no gaps between them (3.276).
        float[][] balls = snowmanBalls();
        for (int i = 0; i < balls.length; i++) {
            float r = w * balls[i][0];
            float cy = base - h * balls[i][1];
            // Body, cool shadow side, lit side, sparkle.
            p.setColor(shade(0xFFE8F0FA, dim));
            canvas.drawCircle(sx, cy, r, p);
            p.setColor(Color.argb(
                    Math.round(70f * dim), 140, 170, 210));
            canvas.drawOval(new RectF(sx + r * 0.15f,
                    cy - r * 0.85f, sx + r * 0.98f,
                    cy + r * 0.85f), p);
            p.setColor(Color.argb(
                    Math.round(150f * dim), 255, 255, 255));
            canvas.drawOval(new RectF(sx - r * 0.85f,
                    cy - r * 0.80f, sx - r * 0.05f,
                    cy + r * 0.25f), p);
            Random spark = new Random(900L + i);
            p.setColor(Color.argb(
                    Math.round(200f * dim), 255, 255, 255));
            for (int s2 = 0; s2 < 9; s2++) {
                float a = spark.nextFloat()
                        * (float) Math.PI * 2f;
                float d = spark.nextFloat() * r * 0.8f;
                canvas.drawCircle(
                        sx + (float) Math.cos(a) * d,
                        cy + (float) Math.sin(a) * d,
                        Math.max(1f, w * 0.0016f), p);
            }
        }
        float headY = base - h * 0.118f;
        float headR = w * 0.040f;
        // Coal eyes with highlights, smile, cheeks.
        p.setColor(shade(0xFF1A1A1A, dim));
        canvas.drawCircle(sx - w * 0.010f,
                headY - h * 0.008f, w * 0.0038f, p);
        canvas.drawCircle(sx + w * 0.010f,
                headY - h * 0.008f, w * 0.0038f, p);
        p.setColor(0xFFFFFFFF);
        canvas.drawCircle(sx - w * 0.011f,
                headY - h * 0.0095f, w * 0.0014f, p);
        canvas.drawCircle(sx + w * 0.009f,
                headY - h * 0.0095f, w * 0.0014f, p);
        p.setColor(shade(0xFF1A1A1A, dim));
        for (int i = 0; i < 5; i++) {
            float a = (float) Math.PI
                    * (0.20f + i * 0.15f);
            canvas.drawCircle(
                    sx + (float) Math.cos(a) * headR * 0.55f,
                    headY + h * 0.004f
                            + (float) Math.sin(a)
                                    * headR * 0.42f,
                    w * 0.0022f, p);
        }
        p.setColor(Color.argb(Math.round(110f * dim),
                244, 140, 150));
        canvas.drawOval(new RectF(sx - w * 0.024f,
                headY + h * 0.002f, sx - w * 0.012f,
                headY + h * 0.010f), p);
        canvas.drawOval(new RectF(sx + w * 0.012f,
                headY + h * 0.002f, sx + w * 0.024f,
                headY + h * 0.010f), p);
        // Carrot nose with ridges.
        android.graphics.Path nose =
                new android.graphics.Path();
        nose.moveTo(sx - w * 0.002f, headY - h * 0.002f);
        nose.lineTo(sx + w * 0.040f, headY + h * 0.004f);
        nose.lineTo(sx - w * 0.002f, headY + h * 0.008f);
        nose.close();
        p.setColor(shade(0xFFE67E22, dim));
        canvas.drawPath(nose, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(shade(0xFFB95E14, dim));
        p.setStrokeWidth(Math.max(1f, w * 0.0016f));
        for (int i = 0; i < 3; i++) {
            float nx = sx + w * (0.010f + i * 0.009f);
            canvas.drawLine(nx, headY - h * 0.001f
                    + i * h * 0.001f, nx,
                    headY + h * 0.007f
                            - i * h * 0.001f, p);
        }
        p.setStyle(Paint.Style.FILL);
        // Top hat, tilted, with band + snow.
        canvas.save();
        canvas.rotate(-8f, sx, headY - headR);
        p.setColor(shade(0xFF22262E, dim));
        canvas.drawOval(new RectF(sx - w * 0.038f,
                headY - headR - h * 0.008f,
                sx + w * 0.038f,
                headY - headR + h * 0.006f), p);
        canvas.drawRoundRect(new RectF(sx - w * 0.024f,
                headY - headR - h * 0.052f,
                sx + w * 0.024f,
                headY - headR + h * 0.002f),
                w * 0.005f, w * 0.005f, p);
        p.setColor(shade(0xFFC0392B, dim));
        canvas.drawRect(sx - w * 0.024f,
                headY - headR - h * 0.016f,
                sx + w * 0.024f,
                headY - headR - h * 0.004f, p);
        p.setColor(shade(0xFFF7FAFF, dim));
        canvas.drawOval(new RectF(sx - w * 0.026f,
                headY - headR - h * 0.058f,
                sx + w * 0.026f,
                headY - headR - h * 0.046f), p);
        canvas.restore();
        // Striped scarf with fringe, fluttering.
        float scarfY = headY + headR * 0.82f;
        float flutter = sway(gustNow, 1f, w * 0.012f);
        for (int i = 0; i < 4; i++) {
            p.setColor(shade(i % 2 == 0
                    ? 0xFFC0392B : 0xFFF2E3C9, dim));
            canvas.drawRect(sx - w * 0.028f
                    + i * w * 0.014f, scarfY,
                    sx - w * 0.014f + i * w * 0.014f,
                    scarfY + h * 0.014f, p);
        }
        android.graphics.Path tail =
                new android.graphics.Path();
        tail.moveTo(sx + w * 0.018f, scarfY + h * 0.010f);
        tail.lineTo(sx + w * 0.040f + flutter,
                scarfY + h * 0.052f);
        tail.lineTo(sx + w * 0.022f + flutter,
                scarfY + h * 0.058f);
        tail.lineTo(sx + w * 0.006f, scarfY + h * 0.014f);
        tail.close();
        p.setColor(shade(0xFFC0392B, dim));
        canvas.drawPath(tail, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(shade(0xFFF2E3C9, dim));
        p.setStrokeWidth(Math.max(1.5f, w * 0.002f));
        for (int i = 0; i < 3; i++) {
            float fx = sx + w * (0.026f + i * 0.006f)
                    + flutter;
            canvas.drawLine(fx, scarfY + h * 0.056f,
                    fx, scarfY + h * 0.066f, p);
        }
        p.setStyle(Paint.Style.FILL);
        // Coal buttons.
        p.setColor(shade(0xFF1A1A1A, dim));
        for (int i = 0; i < 3; i++) {
            canvas.drawCircle(sx,
                    base - h * (0.070f + i * 0.015f),
                    w * 0.0042f, p);
        }
        // Twig arms with finger branches, waving in gust.
        p.setStyle(Paint.Style.STROKE);
        p.setColor(shade(0xFF4A3320, dim));
        p.setStrokeWidth(Math.max(2f, w * 0.004f));
        float armSway = sway(gustNow, 1f, w * 0.012f);
        float[][] arms = {{-1f, armSway}, {1f, -armSway}};
        for (float[] arm : arms) {
            float side = arm[0];
            float ex = sx + side * w * 0.085f;
            float ey = base - h * 0.112f + arm[1];
            android.graphics.Path a =
                    new android.graphics.Path();
            a.moveTo(sx + side * w * 0.034f,
                    base - h * 0.086f);
            a.quadTo(sx + side * w * 0.062f,
                    base - h * 0.096f, ex, ey);
            canvas.drawPath(a, p);
            p.setStrokeWidth(Math.max(1.5f, w * 0.0026f));
            canvas.drawLine(ex, ey,
                    ex + side * w * 0.018f,
                    ey - h * 0.018f, p);
            canvas.drawLine(ex, ey,
                    ex + side * w * 0.020f,
                    ey + h * 0.004f, p);
            canvas.drawLine(ex, ey,
                    ex + side * w * 0.006f,
                    ey - h * 0.022f, p);
            p.setStrokeWidth(Math.max(2f, w * 0.004f));
        }
        p.setStyle(Paint.Style.FILL);
    }

    /**
     * Snow piles on trees, mountain, logs and grass:
     * foreground silhouettes along the bottom with snow
     * caps/piles. Fixed position (3.280: no parallax).
     */
    /** 3.296 (Tim: "the water blocking the
     *  grass"): SkyCycle paints battery grass,
     *  then this foreground lake band
     *  (0.952-0.998h) painted over the blade
     *  roots, leaving a grey water strip
     *  across the grass. Redraw the same
     *  48 tufts x 6 blades (identical hash01
     *  seeds 331/332/333, same battery height
     *  mapping) clipped to just above the
     *  shoreline down to the roots, in front
     *  of the lake: blades overlap the
     *  waterline, full height roots to tips,
     *  tips above the clip stay SkyCycle's.
     *  Colour follows SkyCycle: green, amber
     *  under 45% battery, red under 20%.
     *  Floating logs still draw after grass. */
    private static void drawBatteryGrassFront296(
            Canvas canvas, int w, int h, float dim,
            float gustNow) {
        int save = canvas.save();
        try {
            canvas.clipRect(0f,
                    h * grassFrontClipTopFrac296(),
                    w, h + 2f);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.4f,
                    w * 0.003f));
            int col = 0xFF1E5B3A;
            if (batteryPct < 45f) {
                float t = Math.max(0f, Math.min(1f,
                        (45f - batteryPct) / 15f));
                col = blend296(col, 0xFFFFC400, t);
            }
            if (batteryPct < 20f) {
                float t = Math.max(0f, Math.min(1f,
                        (20f - batteryPct) / 10f));
                col = blend296(col, 0xFFE5392F, t);
            }
            if (batteryCharging330) {
                col = blend296(col, 0xFF35D46A,
                        0.45f);
            }
            p.setColor(shade(col, dim));
            float lean = sway(gustNow, 1f,
                    w * 0.008f);
            for (int i = 0; i < 48; i++) {
                float tx = grassHash296(i, 331) * w;
                float tuftHash = grassHash296(i, 332);
                for (int j = 0; j < 6; j++) {
                    float bx = tx + (j - 2.5f)
                            * w * 0.006f;
                    float bladeH = h
                            * grassBladeHeightFrac296(
                                    batteryPct,
                                    tuftHash,
                                    grassHash296(
                                            i * 6 + j,
                                            333));
                    float tipX = bx + lean
                            * (0.6f + grassHash296(
                                    i * 6 + j, 334)
                                    * 0.8f)
                            + (j - 2.5f) * w * 0.003f;
                    android.graphics.Path blade =
                            new android.graphics.Path();
                    blade.moveTo(bx, h + 2f);
                    blade.quadTo(
                            bx + (tipX - bx) * 0.25f,
                            h - bladeH * 0.6f,
                            tipX, h - bladeH);
                    canvas.drawPath(blade, p);
                }
            }
        } finally {
            canvas.restoreToCount(save);
        }
    }

    private static int blend296(int a, int b,
            float t) {
        return Color.argb(255,
                Math.round(Color.red(a)
                        + (Color.red(b)
                                - Color.red(a)) * t),
                Math.round(Color.green(a)
                        + (Color.green(b)
                                - Color.green(a)) * t),
                Math.round(Color.blue(a)
                        + (Color.blue(b)
                                - Color.blue(a)) * t));
    }

    private static void drawSnowForeground(
            View view, Canvas canvas) {
        int w = view.getWidth();
        int h = view.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Calendar cal = Calendar.getInstance();
        float darkness = darknessForHour(
                cal.get(Calendar.HOUR_OF_DAY)
                        + cal.get(Calendar.MINUTE)
                                / 60f);
        float dim = 1f - 0.55f * darkness;
        refreshBattery(view.getContext(),
                System.currentTimeMillis());
        SkyWeather.Snapshot wx = null;
        try {
            wx = SkyWeather.current(view.getContext());
        } catch (Throwable ignored) {
        }
        // 3.377 (Tim: raining displayed but
        // isn't): the old parity code folded
        // condition/temp/precip/cloud to
        // constants and set raining = wx==null,
        // so no/stale/unreachable weather
        // (airplane mode in his screenshot)
        // drew default rain. Now real fresh
        // snapshot fields only: no snapshot =
        // no weather effects. SkyCycle owns
        // rain/snow streaks; foreground keeps
        // fog/cloud/lightning + splash ripples
        // from the same fresh condition.
        // Marker weather-no-default-rain-3.377.
        int condition = wx == null ? 0
                : wx.condition;
        float windKmh = wx == null ? 4f
                : wx.windKmh;
        float tempC = wx == null ? Float.NaN
                : wx.tempC;
        float precip = wx == null ? 0f
                : wx.precipMm;
        int cloud = wx == null ? 0
                : wx.cloudCover;
        boolean raining = wx != null
                && isRainCondition(condition, precip);
        boolean snowing = wx != null
                && condition == 6;
        if (!weatherEffectsEnabled(
                view.getContext())) {
            // 3.289 Scene weather effects OFF:
            // no rain/snow, calm wind. Scene
            // composition otherwise unchanged.
            raining = false;
            snowing = false;
            windKmh = Math.min(windKmh, 4f);
        }
        float gustNow = gust(System.currentTimeMillis(),
                windKmh);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.save();

        // 3.296 (Tim: "There's still the
        // mountains in the middle" / "Black
        // triangle shouldn't be there"):
        // the foreground sawtooth ridge
        // (peaks x0.08-0.96w, y0.66-0.76h,
        // base horizon 0.86h, dark
        // 0xFF24344A + snow caps) drawn
        // over SkyCycle is REMOVED entirely,
        // always. Centre opens to SkyCycle
        // far snow mountains, original
        // pueblo building and tower behind.
        // 3.283 z-order (Tim: "only the grass
        // should be in front of the lake";
        // floating logs unblocked): mountains,
        // pueblo, pine, holiday, shore logs,
        // river, lake+ripples, weather, floating
        // logs on the surface, grass only in
        // front. Every scenic base sits behind
        // the shoreline with water overlapping it.
        int month = cal.get(Calendar.MONTH) + 1;
        int day = cal.get(Calendar.DAY_OF_MONTH);
        long sceneNow = System.currentTimeMillis();
        boolean holidayOn = holidayThemesEnabled(
                view.getContext());
        // 3.295 foreground holiday layer gate
        // (Tim: anything in front of the
        // battery grass is holiday scene).
        boolean fgHoliday295 =
                foregroundHolidayLayer295(
                        holidayOn, month, day);
        // 3.284 far-shore land/snow strip: the
        // ground plane the pueblo, pine and
        // holiday elements stand on, visible
        // between their bases (0.945h) and the
        // flat shoreline (0.952-0.956h), so the
        // eye reads land -> shoreline -> lake ->
        // grass. Drawn before the buildings.
        // 3.295: holiday layer, active only.
        if (fgHoliday295) {
            android.graphics.Path strip =
                    new android.graphics.Path();
            strip.moveTo(-w * 0.02f,
                    h * (farShoreStripTopFrac()
                            + 0.006f));
            strip.quadTo(w * 0.50f,
                    h * (farShoreStripTopFrac()
                            - 0.006f),
                    w * 1.02f,
                    h * (farShoreStripTopFrac()
                            + 0.006f));
            strip.lineTo(w * lakeRightFrac(),
                    h * lakeShoreEdgeFrac());
            strip.quadTo(w * 0.50f,
                    h * (2f * lakeTopFrac()
                            - lakeShoreEdgeFrac()),
                    w * lakeLeftFrac(),
                    h * lakeShoreEdgeFrac());
            strip.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(0xFF8FA6B8, dim));
            canvas.drawPath(strip, p);
            // Snow dusting along the strip top.
            p.setColor(shade(0xFFD9E6F0, dim));
            android.graphics.Path stripSnow =
                    new android.graphics.Path();
            stripSnow.moveTo(-w * 0.02f,
                    h * (farShoreStripTopFrac()
                            + 0.006f));
            stripSnow.quadTo(w * 0.50f,
                    h * (farShoreStripTopFrac()
                            - 0.006f),
                    w * 1.02f,
                    h * (farShoreStripTopFrac()
                            + 0.006f));
            stripSnow.lineTo(w * 1.02f,
                    h * (farShoreStripTopFrac()
                            + 0.014f));
            stripSnow.quadTo(w * 0.50f,
                    h * (farShoreStripTopFrac()
                            + 0.002f),
                    -w * 0.02f,
                    h * (farShoreStripTopFrac()
                            + 0.014f));
            stripSnow.close();
            canvas.drawPath(stripSnow, p);
        }
        // Pueblo is the landmark and stays;
        // its luminaria/string lights are
        // holiday decoration (3.293, Tim
        // confirmed "Yes") and go off with
        // Holiday themes. ON keeps them
        // year-round as before (battery
        // brightness); warm windows always.
        // 3.293 (Tim: "The one that is in the
        // center"): centre-foreground pueblo
        // removed entirely, always -- it was a
        // duplicate in front of the original
        // SkyLandmark adobe building (back,
        // cx~0.70w, drawn by SkyCycle before
        // this foreground). Original building
        // stays; decorative luminaria/string
        // lights overlay it only when Holiday
        // themes on (battery brightness).
        if (puebloDecorativeLights293(
                holidayOn, month, day)) {
            drawOriginalPuebloLights293(canvas,
                    w, h, dim, sceneNow);
        }
        // Detailed pine(s) on the far shore at
        // the pueblo plane (base 0.945h), behind
        // the flat lake, trunks above shoreline.
        // Christmas tree counts as the second
        // tree only when holiday themes are on;
        // switched off, the plain two-pine
        // scene returns even in Christmas week.
        boolean christmas0 = holidayOn
                && isChristmasWeek(month, day);
        // 3.295: detailed pines are foreground
        // holiday layer (in front of battery
        // grass); absent OFF / out of season.
        if (!fgHoliday295) {
            // no detailed pines
        } else if (christmas0) {
            drawDetailedPine(canvas, w, h, w * 0.88f,
                    h * pineBaseFrac(), h * 0.23f, dim,
                    gustNow, 2751L, false, sceneNow);
        } else {
            drawDetailedPine(canvas, w, h, w * 0.14f,
                    h * pineBaseFrac(), h * 0.24f, dim,
                    gustNow, 2750L, false, sceneNow);
            drawDetailedPine(canvas, w, h, w * 0.88f,
                    h * pineBaseFrac(), h * 0.22f, dim,
                    gustNow, 2751L, false, sceneNow);
        }
        if (holidayActive(holidayOn, month, day)) {
            drawHolidayBehindLake(canvas, w, h, dim,
                    gustNow, sceneNow, month, day);
        }
        // Shore logs with snow piles, far shore
        // behind the lake (floating logs are a
        // separate surface layer below).
        float[][] shoreLogs = {
                {0.035f, 0.926f, 0.125f},
                {0.845f, 0.926f, 0.135f}};
        // 3.295: shore log/stump bases + snow
        // caps are foreground holiday layer.
        for (float[] log : fgHoliday295
                ? shoreLogs : new float[0][]) {
            float lx = w * log[0];
            float ly = h * log[1];
            float lw = w * log[2];
            float lh = h * 0.021f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(0xFF4A3320, dim));
            canvas.drawRoundRect(new RectF(lx, ly,
                    lx + lw, ly + lh), lh / 2f, lh / 2f, p);
            p.setColor(shade(0xFF6B4A2C, dim));
            canvas.drawRoundRect(new RectF(lx + lw * 0.04f,
                    ly + lh * 0.18f, lx + lw * 0.96f,
                    ly + lh * 0.45f), lh / 3f, lh / 3f, p);
            p.setColor(shade(0xFFF4F8FF, dim));
            canvas.drawOval(new RectF(lx + lw * 0.04f,
                    ly - lh * 0.55f, lx + lw * 0.96f,
                    ly + lh * 0.35f), p);
        }
        // 3.330 (Tim screenshot): river line
        // removed entirely, and no second
        // blue lake band at the bottom. The
        // SkyCycle lake surface (frozen by
        // temperature) runs continuous to
        // the screen edge behind the battery
        // grass; foreground paints no strip
        // over it.
        // Weather atmosphere over the scene but
        // BEFORE the floating logs, so rain/snow/
        // fog/lightning never cover them.
        long wxNow = sceneNow;
        Random wxRnd = new Random(777L);
        // 3.377: no foreground rain/snow
        // streaks here -- SkyCycle draws them
        // once from the fresh condition, so
        // they cannot appear by default or
        // double up when it really rains.
        if (condition == 4) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                float fy = h * (0.55f + i * 0.11f);
                p.setColor(Color.argb(
                        Math.round(52f * dim),
                        210, 220, 230));
                canvas.drawOval(new RectF(-w * 0.1f, fy,
                        w * 1.1f, fy + h * 0.09f), p);
            }
        }
        if (condition == 2 || condition == 3
                || cloud > 25) {
            p.setStyle(Paint.Style.FILL);
            int clouds = condition == 3 ? 7 : 4;
            for (int i = 0; i < clouds; i++) {
                float cx = ((wxRnd.nextFloat() * w
                        + (wxNow % 120000L) / 120000f
                                * w * (0.2f + gustNow))
                        % (w * 1.3f)) - w * 0.15f;
                float cy = h * (0.06f
                        + wxRnd.nextFloat() * 0.2f);
                float cr = w * (0.10f
                        + wxRnd.nextFloat() * 0.10f);
                p.setColor(Color.argb(
                        Math.round((condition == 3
                                ? 105f : 70f) * dim),
                        200, 208, 220));
                canvas.drawOval(new RectF(cx - cr,
                        cy - cr * 0.32f, cx + cr,
                        cy + cr * 0.32f), p);
            }
        }
        if (condition == 7) {
            if ((wxNow / 7000L) % 3L == 0L
                    && (wxNow % 7000L) < 140L) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb(70, 230, 238, 255));
                canvas.drawRect(0f, 0f, w, h, p);
            }
        }
        // 3.296: battery grass segment in
        // front of the lake band (roots to
        // waterline), same tufts as SkyCycle.
        drawBatteryGrassFront296(canvas, w, h,
                dim, gustNow);
        // Grass in front of the lake, exactly as
        // it was (Tim: height based on battery
        // level): snow piles along the bottom,
        // 90 blades 0.012-0.030h poking through,
        // wind-gust sway. Not shortened/thinned/
        // moved for the logs.
        // 3.295: snow piles + duplicate blades
        // in front of the battery grass are
        // foreground holiday layer; OFF the
        // battery grass is the front layer.
        if (fgHoliday295) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFFF7FAFF, dim));
        android.graphics.Path piles =
                new android.graphics.Path();
        piles.moveTo(-w * 0.05f, h * 1.02f);
        for (int i = 0; i <= 24; i++) {
            float x = -0.05f + i * (1.1f / 24f);
            float y = 1.005f - snowPile(x) * 0.035f;
            piles.lineTo(w * x, h * y);
        }
        piles.lineTo(w * 1.05f, h * 1.02f);
        piles.close();
        canvas.drawPath(piles, p);
        p.setColor(shade(0xFF2E6B3E, dim));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, w * 0.002f));
        Random rnd = new Random(273L);
        for (int i = 0; i < 90; i++) {
            float x = rnd.nextFloat() * w;
            float baseY = h * (1.005f
                    - snowPile(x / w) * 0.035f);
            float blade = h * (0.012f
                    + rnd.nextFloat() * 0.018f);
            canvas.drawLine(x, baseY, x
                    + (rnd.nextFloat() - 0.5f) * w * 0.01f
                    + sway(gustNow, 1f, w * 0.02f),
                    baseY - blade, p);
        }
        }
        p.setStyle(Paint.Style.FILL);
        // 3.362 lake splash at shrink landing:
        // after grass (visible on lake band),
        // before floating logs (logs stay
        // unblocked, float over ripples).
        drawSceneVariant366(view, canvas, w, h,
                dim, sceneNow, gustNow);
        drawLakeSplash362(view, canvas, w, h,
                dim, sceneNow, month, day,
                holidayOn, raining, wx);
        // Floating logs on the lake surface,
        // drifting by, fully visible: drawn after
        // lake, ripples, weather AND grass, so
        // nothing blocks them. Grass remains the
        // only scene element in front of the lake
        // water itself; logs float on the water
        // in front of the grass line.
        drawFloatingLogs(canvas, w, h, dim, gustNow,
                windKmh, snowing, sceneNow);
        canvas.restore();
    }

    /**
     * 3.282: all holiday-added elements on the far
     * shore, drawn before the river/lake. Christmas
     * tree (detailed pine + garland/lights/star,
     * battery brightness unchanged) left of the
     * pueblo, gifts at its base, snowman right;
     * every other holiday's elements via
     * drawHolidayElements, repositioned to the far
     * shore / sky behind the water.
     */
    /** 3.362 splash: expanding ellipse
     *  ripples + droplets in the lake band
     *  at the shrink landing x. Consistent
     *  with lake state: frozen lake (ice by
     *  temperature, same SkyCycle rule) gets
     *  pale ice-crack ripples, no droplets;
     *  holiday active mixes warm sparkle;
     *  rain adds mini ripples. Smooth:
     *  postInvalidateOnAnimation while live. */
    private static void drawLakeSplash362(
            View view, Canvas canvas, int w,
            int h, float dim, long now,
            int month, int day,
            boolean holidayOn, boolean raining,
            SkyWeather.Snapshot wx) {
        for (int e = 0; e < 4; e++) {
            long start = splashStarts366[e];
            if (start == 0L) continue;
            float phase = splashPhase362(
                    now - start);
            if (phase < 0f) continue;
            drawOneSplash366(view, canvas, w, h,
                    dim, month, day, holidayOn,
                    raining, wx, phase,
                    splashXs366[e],
                    splashYs366[e]);
        }
    }

    private static void drawOneSplash366(
            View view, Canvas canvas, int w,
            int h, float dim, int month,
            int day, boolean holidayOn,
            boolean raining,
            SkyWeather.Snapshot wx, float phase,
            float xFrac, float yFrac) {
        try {
            view.postInvalidateOnAnimation();
        } catch (Throwable ignored) {
        }
        float ice = wx == null ? 0f
                : SkyCycle.iceForTemp(wx.tempC);
        boolean frozen = ice > 0.65f;
        boolean holiday = holidayActive(
                holidayOn, month, day);
        float cx = w * xFrac;
        float cy = h * yFrac;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Ripples: 3 staggered ellipses.
        p.setStyle(Paint.Style.STROKE);
        for (int ring = 0; ring < 3; ring++) {
            float rx = w * splashRippleRx362(
                    phase, ring);
            if (rx <= 0f) continue;
            float fade = (1f - phase)
                    * (1f - ring * 0.22f);
            int alpha = Math.round(200f * fade
                    * dim * (frozen ? 0.55f : 1f));
            if (alpha <= 0) continue;
            p.setColor(frozen
                    ? Color.argb(alpha, 225, 240, 250)
                    : Color.argb(alpha, 170, 215, 245));
            p.setStrokeWidth(Math.max(1.2f,
                    w * 0.004f * (1f - phase * 0.6f)));
            canvas.drawOval(new RectF(cx - rx,
                    cy - rx * 0.16f, cx + rx,
                    cy + rx * 0.16f), p);
        }
        if (frozen) {
            // Ice cracks radiating from landing.
            p.setStyle(Paint.Style.STROKE);
            int alpha = Math.round(150f
                    * (1f - phase) * dim);
            p.setColor(Color.argb(alpha,
                    235, 245, 252));
            p.setStrokeWidth(Math.max(1f,
                    w * 0.0018f));
            // Cracks spread from the tap point:
            // jagged main branches grow with
            // phase, side branches fork off.
            Random cr = new Random(362L
                    + Math.round(xFrac * 1000f));
            for (int i = 0; i < 9; i++) {
                double ang = Math.PI * 2.0
                        * cr.nextFloat();
                float len = w * (0.03f
                        + 0.20f * phase)
                        * (0.55f + cr.nextFloat()
                        * 0.8f);
                float px = cx, py = cy;
                int segs = 3;
                for (int sg = 0; sg < segs; sg++) {
                    double a = ang + (cr.nextFloat()
                            - 0.5f) * 0.7f;
                    float segLen = len / segs;
                    float nx = px + (float) Math
                            .cos(a) * segLen;
                    float ny = py + (float) Math
                            .sin(a) * segLen * 0.22f;
                    canvas.drawLine(px, py, nx,
                            ny, p);
                    if (sg == 1) {
                        double ba = a + (cr
                                .nextBoolean()
                                ? 0.8f : -0.8f);
                        float bl = segLen * 0.7f;
                        canvas.drawLine(nx, ny,
                                nx + (float) Math
                                        .cos(ba) * bl,
                                ny + (float) Math
                                        .sin(ba) * bl
                                        * 0.22f, p);
                    }
                    px = nx; py = ny;
                }
            }
            // Broken ice segments float around
            // the tap point: shards drift out,
            // bob and tilt, then fade.
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2.0
                        * cr.nextFloat();
                float dist = w * (0.03f
                        + 0.17f * phase)
                        * (0.5f + cr.nextFloat());
                float sx = cx + (float) Math.cos(
                        ang) * dist;
                float sy = cy + (float) Math.sin(
                        ang) * dist * 0.20f
                        + (float) Math.sin(
                                phase * 9f + i * 2f)
                                * h * 0.0018f;
                float sz = w * (0.016f
                        + cr.nextFloat() * 0.024f);
                float tilt = (cr.nextFloat() - 0.5f)
                        + phase * (cr.nextBoolean()
                                ? 0.6f : -0.6f);
                int a2 = Math.round(190f
                        * (1f - phase) * dim);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb(a2,
                        225, 242, 252));
                android.graphics.Path shard =
                        new android.graphics.Path();
                for (int v = 0; v < 5; v++) {
                    double va = tilt + v
                            * Math.PI * 2.0 / 5.0;
                    float vx = sx + (float) Math
                            .cos(va) * sz;
                    float vy = sy + (float) Math
                            .sin(va) * sz * 0.35f;
                    if (v == 0) shard.moveTo(vx, vy);
                    else shard.lineTo(vx, vy);
                }
                shard.close();
                canvas.drawPath(shard, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(Color.argb(a2,
                        160, 200, 225));
                p.setStrokeWidth(Math.max(0.8f,
                        w * 0.0012f));
                canvas.drawPath(shard, p);
            }
            return;
        }
        // Droplets: deterministic arcs.
        p.setStyle(Paint.Style.FILL);
        Random dr = new Random(3620L);
        for (int i = 0; i < 18; i++) {
            float seed = dr.nextFloat();
            float spread = (dr.nextFloat() - 0.5f)
                    * 2f;
            float dh = splashDropletH362(
                    phase, seed) * (1f - ice);
            if (dh <= 0f) continue;
            float t = Math.min(1f, phase / 0.55f);
            float x = cx + spread * w * 0.10f * t;
            float y = cy - h * dh;
            int alpha = Math.round(220f
                    * (1f - t * 0.5f) * dim);
            boolean sparkle = holiday
                    && i % 3 == 0;
            p.setColor(sparkle
                    ? Color.argb(alpha, 255, 205, 120)
                    : Color.argb(alpha, 190, 225, 250));
            canvas.drawCircle(x, y,
                    Math.max(1.4f, w * 0.0035f
                    * (0.6f + seed * 0.7f)), p);
        }
        // Crown at impact, early phase.
        if (phase < 0.30f) {
            float cw = w * (0.03f + 0.10f * phase);
            int alpha = Math.round(160f
                    * (1f - phase / 0.30f) * dim);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Color.argb(alpha,
                    200, 232, 252));
            p.setStrokeWidth(Math.max(1.4f,
                    w * 0.003f));
            canvas.drawArc(new RectF(cx - cw,
                    cy - h * 0.030f, cx + cw,
                    cy + h * 0.012f),
                    180f, 180f, false, p);
        }
        if (raining) {
            // Rain mini-ripples around splash.
            p.setStyle(Paint.Style.STROKE);
            Random rr = new Random(777362L);
            for (int i = 0; i < 6; i++) {
                float mx = w * (0.15f
                        + rr.nextFloat() * 0.7f);
                float my = h * (0.960f
                        + rr.nextFloat() * 0.028f);
                float mr = w * 0.018f
                        * rippleRadius(phase * 2f
                        + rr.nextFloat());
                int alpha = Math.round(90f
                        * (1f - phase) * dim);
                p.setColor(Color.argb(alpha,
                        180, 220, 245));
                p.setStrokeWidth(Math.max(1f,
                        w * 0.0016f));
                canvas.drawOval(new RectF(
                        mx - mr, my - mr * 0.16f,
                        mx + mr, my + mr * 0.16f), p);
            }
        }
    }

    /** 3.366 scene variants + detail for
     *  every scene: birds, shore pebbles,
     *  lake sparkle, fireflies at dark;
     *  Palm adds palms/coconuts, Beach sand
     *  + shells + foam, Ocean foam lines +
     *  deeper water + palms. Pueblo lake
     *  keeps the confirmed scene, detailed. */
    private static void drawSceneVariant366(
            View view, Canvas canvas, int w,
            int h, float dim, long now,
            float gustNow) {
        String scene = sceneVariant366(
                view.getContext());
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Random rnd = new Random(366L);
        // Birds drifting across the sky.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f, w * 0.002f));
        p.setColor(Color.argb(
                Math.round(150f * dim), 30, 40, 55));
        for (int i = 0; i < 5; i++) {
            float bx = ((rnd.nextFloat()
                    + now / 240000f) % 1.1f - 0.05f)
                    * w;
            float by = h * (0.16f
                    + rnd.nextFloat() * 0.18f)
                    + (float) Math.sin(now / 700f
                            + i) * h * 0.004f;
            float flap = (float) Math.sin(
                    now / 180f + i * 1.7f)
                    * h * 0.006f;
            float bw = w * 0.016f;
            canvas.drawLine(bx - bw, by + flap,
                    bx, by, p);
            canvas.drawLine(bx, by, bx + bw,
                    by + flap, p);
        }
        // Lake sparkle glints.
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 26; i++) {
            float gx = rnd.nextFloat() * w;
            float gy = h * (0.956f
                    + rnd.nextFloat() * 0.036f);
            float tw = 0.5f + 0.5f * (float)
                    Math.sin(now / 500f + i * 2.3f);
            p.setColor(Color.argb(Math.round(
                    120f * tw * dim),
                    220, 240, 255));
            canvas.drawCircle(gx, gy,
                    Math.max(0.8f, w * 0.0012f), p);
        }
        // Shore pebbles / shells.
        for (int i = 0; i < 18; i++) {
            float px = rnd.nextFloat() * w;
            float py = h * (0.948f
                    + rnd.nextFloat() * 0.008f);
            p.setColor(shade(i % 3 == 0
                    ? 0xFFF2E4C8 : 0xFF9AA7B4, dim));
            canvas.drawOval(new RectF(
                    px - w * 0.004f, py - h * 0.0016f,
                    px + w * 0.004f,
                    py + h * 0.0016f), p);
        }
        // Fireflies when dark.
        if (dim < 0.75f) {
            for (int i = 0; i < 12; i++) {
                float fx = (rnd.nextFloat()
                        + 0.02f * (float) Math.sin(
                                now / 3000f + i))
                        * w;
                float fy = h * (0.82f
                        + rnd.nextFloat() * 0.12f)
                        + (float) Math.sin(
                                now / 900f + i * 2f)
                                * h * 0.006f;
                float tw = 0.5f + 0.5f * (float)
                        Math.sin(now / 600f + i * 3f);
                p.setColor(Color.argb(Math.round(
                        160f * tw), 255, 230, 140));
                canvas.drawCircle(fx, fy,
                        Math.max(1f, w * 0.0018f), p);
            }
        }
        boolean palm = "Palm".equals(scene)
                || "Beach".equals(scene)
                || "Ocean".equals(scene);
        if ("Beach".equals(scene)
                || "Ocean".equals(scene)) {
            // Sand band along the shore.
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(0xFFE8D29A, dim));
            android.graphics.Path sand =
                    new android.graphics.Path();
            sand.moveTo(0, h * 0.962f);
            sand.quadTo(w * 0.5f, h * 0.952f,
                    w, h * 0.962f);
            sand.lineTo(w, h * 0.978f);
            sand.quadTo(w * 0.5f, h * 0.968f,
                    0, h * 0.978f);
            sand.close();
            canvas.drawPath(sand, p);
            // Foam edge, breathing with time.
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.4f,
                    w * 0.003f));
            for (int i = 0; i < 3; i++) {
                float fy = h * (0.976f + i * 0.007f
                        + 0.002f * (float) Math.sin(
                                now / 1400f + i));
                p.setColor(Color.argb(Math.round(
                        (170f - i * 45f) * dim),
                        245, 252, 255));
                android.graphics.Path foam =
                        new android.graphics.Path();
                foam.moveTo(0, fy);
                foam.quadTo(w * 0.5f,
                        fy - h * 0.004f, w, fy);
                canvas.drawPath(foam, p);
            }
            // Shells + starfish on the sand.
            for (int i = 0; i < 8; i++) {
                float sx = rnd.nextFloat() * w;
                float sy = h * (0.960f
                        + rnd.nextFloat() * 0.014f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(shade(i % 2 == 0
                        ? 0xFFFFB37A : 0xFFF6E7D8,
                        dim));
                canvas.drawCircle(sx, sy,
                        Math.max(1.2f, w * 0.0022f),
                        p);
            }
        }
        if ("Ocean".equals(scene)) {
            // Deeper water tint + whitecaps.
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(Math.round(
                    70f * dim), 10, 70, 110));
            canvas.drawRect(0, h * 0.978f, w, h, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,
                    w * 0.0018f));
            for (int i = 0; i < 10; i++) {
                float cx2 = ((rnd.nextFloat()
                        + now / 180000f) % 1f) * w;
                float cy2 = h * (0.982f
                        + rnd.nextFloat() * 0.014f);
                p.setColor(Color.argb(Math.round(
                        130f * dim), 235, 248, 255));
                canvas.drawArc(new RectF(
                        cx2 - w * 0.012f, cy2,
                        cx2 + w * 0.012f,
                        cy2 + h * 0.006f),
                        180f, 180f, false, p);
            }
        }
        if (palm) {
            drawPalm366(canvas, w, h, w * 0.07f,
                    h * 0.965f, h * 0.20f, dim,
                    gustNow, now, 1f);
            drawPalm366(canvas, w, h, w * 0.94f,
                    h * 0.968f, h * 0.16f, dim,
                    gustNow, now, -1f);
            if ("Palm".equals(scene)) {
                drawPalm366(canvas, w, h,
                        w * 0.20f, h * 0.962f,
                        h * 0.13f, dim, gustNow,
                        now, 1f);
            }
        }
    }

    /** Palm: curved trunk, fronds, coconuts. */
    private static void drawPalm366(
            Canvas canvas, int w, int h,
            float bx, float by, float th,
            float dim, float gustNow, long now,
            float lean) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float swayPx = sway(gustNow, 1f, w * 0.008f);
        float tx = bx + lean * w * 0.045f + swayPx;
        float ty = by - th;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(shade(0xFF6B4A2A, dim));
        p.setStrokeWidth(Math.max(2f, w * 0.008f));
        android.graphics.Path trunk =
                new android.graphics.Path();
        trunk.moveTo(bx, by);
        trunk.quadTo(bx + lean * w * 0.01f,
                by - th * 0.55f, tx, ty);
        canvas.drawPath(trunk, p);
        // Trunk rings.
        p.setStrokeWidth(Math.max(1f, w * 0.002f));
        p.setColor(shade(0xFF4E3419, dim));
        for (int i = 1; i < 6; i++) {
            float t = i / 6f;
            float rx = bx + (tx - bx) * t * t;
            float ry = by - th * t;
            canvas.drawLine(rx - w * 0.006f, ry,
                    rx + w * 0.006f, ry, p);
        }
        // Fronds.
        p.setColor(shade(0xFF1E6B3A, dim));
        p.setStrokeWidth(Math.max(1.6f,
                w * 0.004f));
        for (int i = 0; i < 9; i++) {
            double ang = Math.PI * (0.05
                    + 0.9 * i / 8.0);
            float len = w * (0.075f
                    + 0.02f * (float) Math.sin(i));
            float ex = tx + (float) Math.cos(ang)
                    * len * (i < 4 ? -1 : 1);
            float ey = ty - (float) Math.sin(ang)
                    * len * 0.45f + h * 0.018f;
            android.graphics.Path frond =
                    new android.graphics.Path();
            frond.moveTo(tx, ty);
            frond.quadTo(tx + (ex - tx) * 0.6f,
                    ty - h * 0.030f, ex, ey);
            canvas.drawPath(frond, p);
        }
        // Coconuts.
        p.setStyle(Paint.Style.FILL);
        p.setColor(shade(0xFF7A5A30, dim));
        canvas.drawCircle(tx - w * 0.008f,
                ty + h * 0.008f, w * 0.007f, p);
        canvas.drawCircle(tx + w * 0.008f,
                ty + h * 0.009f, w * 0.006f, p);
        canvas.drawCircle(tx, ty + h * 0.013f,
                w * 0.006f, p);
    }

    /**
     * Floating logs drifting by on the lake
     * surface (3.283, Tim: nothing should block
     * the view of logs floating by). Drawn after
     * lake water, shoreline, ripples, weather
     * and grass (grass keeps battery height).
     * Reflection/wake under each hull, bark lines,
     * end rings, snow cap when snowing, gentle
     * bob/roll, drift speed from local wind.
     */
    private static void drawFloatingLogs(
            Canvas canvas, int w, int h, float dim,
            float gustNow, float windKmh,
            boolean snowing, long now) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float[][] logs = floatingLogGeometry283();
        for (int i = 0; i < logs.length; i++) {
            float lx = w * floatingLogXFrac(i, now,
                    windKmh);
            float lw = w * logs[i][1];
            if (lx + lw < -w * 0.02f || lx > w * 1.02f) {
                continue;
            }
            float lh = h * logs[i][2];
            float bob = (float) Math.sin(
                    now / 900.0 + i * 2.1) * h * 0.002f;
            float cy = h * logs[i][0] + bob;
            float top = cy - lh / 2f;
            int save = canvas.save();
            canvas.rotate((float) Math.sin(
                    now / 1300.0 + i * 1.7) * 0.8f,
                    lx + lw / 2f, cy);
            // Reflection / shadow on the water.
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(
                    Math.round(80f * dim), 18, 42, 66));
            canvas.drawOval(new RectF(lx + lw * 0.03f,
                    cy + lh * 0.28f, lx + lw * 0.97f,
                    cy + lh * 0.95f), p);
            // Wake arcs trailing behind (drift is
            // left-to-right).
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int k = 0; k < 2; k++) {
                float wr = lw * (0.16f + k * 0.13f)
                        * (0.8f + 0.2f * (float) Math.sin(
                                now / 700.0 + i + k));
                p.setColor(Color.argb(Math.round(
                        (130f - k * 45f) * dim),
                        220, 242, 255));
                p.setStrokeWidth(Math.max(1.5f,
                        w * 0.0022f));
                canvas.drawArc(new RectF(
                        lx - wr, cy - lh * 0.55f,
                        lx + wr * 0.4f,
                        cy + lh * 0.75f),
                        115f, 130f, false, p);
            }
            // Hull: bark body, lit top, dark waterline.
            p.setStyle(Paint.Style.FILL);
            p.setColor(shade(0xFF5A3D24, dim));
            canvas.drawRoundRect(new RectF(lx, top,
                    lx + lw, top + lh),
                    lh / 2f, lh / 2f, p);
            p.setColor(shade(0xFF7A5636, dim));
            canvas.drawRoundRect(new RectF(
                    lx + lw * 0.02f, top + lh * 0.08f,
                    lx + lw * 0.98f, top + lh * 0.48f),
                    lh / 3f, lh / 3f, p);
            p.setColor(Color.argb(
                    Math.round(120f * dim), 24, 52, 78));
            canvas.drawRoundRect(new RectF(
                    lx + lw * 0.02f, top + lh * 0.72f,
                    lx + lw * 0.98f, top + lh),
                    lh / 3f, lh / 3f, p);
            // Bark lines.
            p.setStyle(Paint.Style.STROKE);
            p.setColor(shade(0xFF3E2A18, dim));
            p.setStrokeWidth(Math.max(1f, w * 0.0016f));
            Random bark = new Random(610L + i);
            for (int b = 0; b < 7; b++) {
                float by = top + lh * (0.22f
                        + bark.nextFloat() * 0.5f);
                float bx = lx + lw * (0.06f
                        + bark.nextFloat() * 0.2f);
                canvas.drawLine(bx, by,
                        bx + lw * (0.35f
                                + bark.nextFloat() * 0.4f),
                        by + (bark.nextFloat() - 0.5f)
                                * lh * 0.14f, p);
            }
            // Cut end with growth rings (right end).
            p.setStyle(Paint.Style.FILL);
            float ex = lx + lw - lh * 0.32f;
            p.setColor(shade(0xFFC8A06A, dim));
            canvas.drawOval(new RectF(ex - lh * 0.30f,
                    top + lh * 0.06f, ex + lh * 0.30f,
                    top + lh * 0.94f), p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(shade(0xFF8A6A3E, dim));
            for (int r = 1; r <= 3; r++) {
                float rr = lh * 0.11f * r;
                canvas.drawOval(new RectF(ex - rr * 0.62f,
                        cy - rr, ex + rr * 0.62f,
                        cy + rr), p);
            }
            // Snow cap on top when snowing (light
            // dusting otherwise in winter scene).
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(Math.round(
                    (snowing ? 245f : 150f) * dim),
                    247, 250, 255));
            canvas.drawOval(new RectF(lx + lw * 0.05f,
                    top - lh * 0.30f, lx + lw * 0.92f,
                    top + lh * 0.30f), p);
            canvas.restoreToCount(save);
        }
    }

    private static void drawHolidayBehindLake(
            Canvas canvas, int w, int h, float dim,
            float gustNow, long now, int month,
            int day) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float ground = h * holidayGroundFrac();
        if (isChristmasWeek(month, day)) {
            // Christmas tree beside the pueblo at
            // its depth plane (ground = pueblo
            // base, 0.175h + star to ~roofline,
            // x-scaled 0.88); detailed pine far
            // right on the same shore. Tree,
            // garland, lights, star, shadow and
            // snow mound all draw here, BEFORE
            // the flat lake, on land.
            float treeX = w * christmasTreeXFrac();
            int treeSave = canvas.save();
            canvas.translate(treeX, ground);
            canvas.scale(0.88f, 1f);
            canvas.translate(-treeX, -ground);
            drawDetailedPine(canvas, w, h,
                    treeX, ground,
                    h * christmasTreeHeightFrac(),
                    dim, gustNow, 1225L, true, now);
            canvas.restoreToCount(treeSave);
            // Gift boxes at the tree base on far-
            // shore land, bottom-anchored on the
            // pueblo ground line, fully above the
            // waterline (geometry harness-tested).
            float[][] gifts = giftGeometry283();
            int[] giftColors = {0xFFC0392B,
                    0xFF2471A3, 0xFF7D3C98};
            for (int i = 0; i < gifts.length; i++) {
                float gx = w * gifts[i][0];
                float gs = w * gifts[i][2];
                float gy = ground - gs * 0.75f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(shade(giftColors[i], dim));
                canvas.drawRect(gx, gy, gx + gs,
                        gy + gs * 0.75f, p);
                p.setColor(shade(0xFFFFD94A, dim));
                canvas.drawRect(gx + gs * 0.42f, gy,
                        gx + gs * 0.58f,
                        gy + gs * 0.75f, p);
                canvas.drawRect(gx, gy + gs * 0.30f,
                        gx + gs, gy + gs * 0.45f, p);
            }
            // Detailed snowman beside the pueblo
            // on the far shore, scaled 0.80
            // (0.155h, clearly shorter than the
            // 0.20h pueblo); shadow/mound on shore
            // land, body fully above shoreline.
            float snowX = w * snowmanXFrac();
            int snowSave = canvas.save();
            canvas.translate(snowX, ground);
            canvas.scale(snowmanScale283(),
                    snowmanScale283());
            canvas.translate(-snowX, -ground);
            drawDetailedSnowman(canvas, w, h,
                    snowX, ground, dim, gustNow, now);
            canvas.restoreToCount(snowSave);
        }
        drawHolidayElements(canvas, w, h, dim, now,
                holidayName(month, day), gustNow);
    }

    private static void drawHolidayElements(
            Canvas canvas, int w, int h, float dim,
            long now, String holiday, float gustNow) {
        if (holiday == null) {
            return;
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Random rnd = new Random(999L);
        String[] elements = holidayElements(holiday);
        for (String el : elements) {
            if ("fireworks".equals(el)) {
                for (int f = 0; f < 5; f++) {
                    float cx = w * (0.15f + rnd.nextFloat()
                            * 0.7f);
                    float cy = h * (0.12f + rnd.nextFloat()
                            * 0.25f);
                    float phase = ((now % 1600L) / 1600f
                            + rnd.nextFloat()) % 1f;
                    float r = w * 0.09f * phase;
                    p.setColor(Color.argb(Math.round(
                            220f * (1f - phase) * dim),
                            Color.red(holidayLightColor(f)),
                            Color.green(holidayLightColor(f)),
                            Color.blue(holidayLightColor(f))));
                    p.setStrokeWidth(Math.max(2f, w * 0.004f));
                    for (int i = 0; i < 12; i++) {
                        double a = i * Math.PI / 6;
                        canvas.drawLine(cx, cy,
                                cx + (float) Math.cos(a) * r,
                                cy + (float) Math.sin(a) * r,
                                p);
                    }
                }
            } else if ("hearts".equals(el)
                    || "roses".equals(el)
                    || "flowers".equals(el)) {
                for (int i = 0; i < 22; i++) {
                    float x = (rnd.nextFloat() * w
                            + sway(gustNow, 1f, w * 0.04f)
                            * rnd.nextFloat()) % w;
                    float y = ((rnd.nextFloat() * h
                            + (now % 9000L) / 9000f * h)
                            % h);
                    float r = w * (0.008f
                            + rnd.nextFloat() * 0.012f);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.argb(
                            Math.round(200f * dim),
                            "flowers".equals(el) ? 255 : 240,
                            "flowers".equals(el) ? 180 : 80,
                            "flowers".equals(el) ? 220 : 120));
                    canvas.drawCircle(x - r * 0.5f, y,
                            r * 0.65f, p);
                    canvas.drawCircle(x + r * 0.5f, y,
                            r * 0.65f, p);
                    android.graphics.Path heart =
                            new android.graphics.Path();
                    heart.moveTo(x - r, y + r * 0.2f);
                    heart.lineTo(x, y + r * 1.5f);
                    heart.lineTo(x + r, y + r * 0.2f);
                    heart.close();
                    canvas.drawPath(heart, p);
                }
            } else if ("shamrocks".equals(el)
                    || "leaves".equals(el)) {
                for (int i = 0; i < 26; i++) {
                    float x = (rnd.nextFloat() * w
                            + sway(gustNow, 1f, w * 0.06f)
                            * rnd.nextFloat()) % w;
                    float y = ((rnd.nextFloat() * h
                            + (now % 8000L) / 8000f * h)
                            % h);
                    float r = w * 0.012f;
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.argb(
                            Math.round(210f * dim),
                            "leaves".equals(el) ? 220 : 40,
                            "leaves".equals(el) ? 120 : 180,
                            60));
                    canvas.drawCircle(x, y - r * 0.6f, r, p);
                    canvas.drawCircle(x - r * 0.7f,
                            y + r * 0.3f, r, p);
                    canvas.drawCircle(x + r * 0.7f,
                            y + r * 0.3f, r, p);
                }
            } else if ("rainbow".equals(el)) {
                p.setStyle(Paint.Style.STROKE);
                int[] cols = {0xFFFF4444, 0xFFFF9933,
                        0xFFFFDD33, 0xFF44CC66, 0xFF4488FF,
                        0xFF8844CC};
                for (int i = 0; i < cols.length; i++) {
                    p.setColor(Color.argb(
                            Math.round(130f * dim),
                            Color.red(cols[i]),
                            Color.green(cols[i]),
                            Color.blue(cols[i])));
                    p.setStrokeWidth(w * 0.012f);
                    float rr = w * (0.40f - i * 0.014f);
                    // 3.282: rainbow feet on the far
                    // shore, behind the lake.
                    float shoreY = h
                            * holidayGroundFrac();
                    canvas.drawArc(new RectF(
                            w * 0.5f - rr, shoreY - rr,
                            w * 0.5f + rr, shoreY + rr),
                            180f, 180f, false, p);
                }
                p.setStyle(Paint.Style.FILL);
            } else if ("eggs".equals(el)
                    || "pumpkins".equals(el)
                    || "gold".equals(el)) {
                for (int i = 0; i < 10; i++) {
                    // Row along the far shore at the
                    // pueblo ground line, bases on
                    // land above the shoreline.
                    float x = w * (0.30f + i * 0.045f);
                    float bounce = (float) Math.abs(
                            Math.sin(now / 500.0 + i))
                            * h * 0.008f;
                    float y = h * holidayGroundFrac()
                            - bounce;
                    float r = w * 0.024f;
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(shade("pumpkins".equals(el)
                            ? 0xFFE67E22
                            : "gold".equals(el)
                                    ? 0xFFFFD94A
                                    : holidayLightColor(i),
                            dim));
                    canvas.drawOval(new RectF(x - r,
                            y - r * 1.25f, x + r, y), p);
                    if ("pumpkins".equals(el)) {
                        p.setColor(shade(0xFF222222, dim));
                        canvas.drawCircle(x - r * 0.35f,
                                y - r * 0.75f, r * 0.14f, p);
                        canvas.drawCircle(x + r * 0.35f,
                                y - r * 0.75f, r * 0.14f, p);
                    }
                }
            } else if ("ghost".equals(el)
                    || "bunny".equals(el)
                    || "turkey".equals(el)) {
                float bob = (float) Math.sin(now / 600.0)
                        * h * 0.006f;
                float x = w * 0.78f;
                float r = w * 0.045f;
                // 3.282: standing on the far shore
                // behind the lake (body bottom at the
                // holiday ground line), gentle bob.
                float y = h * holidayGroundFrac()
                        - r * 1.3f + bob;
                p.setStyle(Paint.Style.FILL);
                p.setColor(shade("ghost".equals(el)
                        ? 0xFFF4F6FF
                        : "bunny".equals(el)
                                ? 0xFFE8E0D8 : 0xFF8B5A2B,
                        dim));
                canvas.drawCircle(x, y, r, p);
                canvas.drawRect(x - r, y, x + r,
                        y + r * 1.3f, p);
                if ("bunny".equals(el)) {
                    canvas.drawOval(new RectF(x - r * 0.7f,
                            y - r * 2.4f, x - r * 0.15f,
                            y - r * 0.7f), p);
                    canvas.drawOval(new RectF(x + r * 0.15f,
                            y - r * 2.4f, x + r * 0.7f,
                            y - r * 0.7f), p);
                }
                if ("turkey".equals(el)) {
                    for (int i = 0; i < 7; i++) {
                        double a = Math.PI * (0.15
                                + i * 0.12);
                        p.setColor(shade(
                                holidayLightColor(i), dim));
                        canvas.drawCircle(x + (float)
                                Math.cos(a) * r * 1.5f,
                                y - (float) Math.sin(a)
                                        * r * 1.5f,
                                r * 0.42f, p);
                    }
                }
                p.setColor(shade(0xFF222222, dim));
                canvas.drawCircle(x - r * 0.35f,
                        y - r * 0.15f, r * 0.12f, p);
                canvas.drawCircle(x + r * 0.35f,
                        y - r * 0.15f, r * 0.12f, p);
            } else if ("bats".equals(el)) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(shade(0xFF1A1A2E, dim));
                for (int i = 0; i < 8; i++) {
                    float x = ((rnd.nextFloat() * w
                            + (now % 12000L) / 12000f * w)
                            % (w * 1.2f)) - w * 0.1f;
                    float y = h * (0.12f
                            + rnd.nextFloat() * 0.25f)
                            + (float) Math.sin(now / 300.0
                                    + i) * h * 0.01f;
                    float flap = (float) Math.abs(
                            Math.sin(now / 180.0 + i));
                    float bw = w * 0.035f;
                    android.graphics.Path bat =
                            new android.graphics.Path();
                    bat.moveTo(x - bw, y - flap * h * 0.015f);
                    bat.lineTo(x, y);
                    bat.lineTo(x + bw, y - flap * h * 0.015f);
                    bat.lineTo(x, y + h * 0.012f);
                    bat.close();
                    canvas.drawPath(bat, p);
                }
            } else if ("flags".equals(el)
                    || "bunting".equals(el)
                    || "stars".equals(el)
                    || "sun".equals(el)
                    || "moon".equals(el)) {
                // Bunting string with flags/stars swaying.
                p.setStyle(Paint.Style.STROKE);
                p.setColor(Color.argb(
                        Math.round(160f * dim),
                        240, 240, 240));
                p.setStrokeWidth(Math.max(1.5f, w * 0.003f));
                android.graphics.Path string =
                        new android.graphics.Path();
                string.moveTo(0f, h * 0.07f);
                string.quadTo(w * 0.5f, h * 0.16f
                        + sway(gustNow, 1f, h * 0.01f),
                        w, h * 0.07f);
                canvas.drawPath(string, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 14; i++) {
                    float fx = w * (i + 0.5f) / 14f;
                    float fy = h * 0.07f + (float) Math.sin(
                            Math.PI * i / 13.0) * h * 0.045f;
                    p.setColor(shade(holidayLightColor(i),
                            dim));
                    android.graphics.Path flag =
                            new android.graphics.Path();
                    flag.moveTo(fx - w * 0.022f, fy);
                    flag.lineTo(fx + w * 0.022f, fy);
                    flag.lineTo(fx + sway(gustNow, 1f,
                            w * 0.01f), fy + h * 0.035f);
                    flag.close();
                    canvas.drawPath(flag, p);
                }
            }
        }
    }

    private static int shade(int color, float f) {
        return Color.argb(Color.alpha(color),
                Math.min(255, Math.round(
                        Color.red(color) * f)),
                Math.min(255, Math.round(
                        Color.green(color) * f)),
                Math.min(255, Math.round(
                        Color.blue(color) * f)));
    }

}
