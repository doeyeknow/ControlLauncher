/* M1 provenance: exact-patch-java. Verbatim from patches/src/InterferenceDebug.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Interference-lines values (3.240 debug
 * sliders; 3.241 Tim: set the screenshot
 * slider values as the default and remove
 * the debug screen). Defaults below are
 * exactly the values in Tim's 3.240
 * screenshots (master 76%, line width 240%,
 * moire 4/103%/283%, edge rays 114%/0%,
 * selected 10/40/21/109% divisor 12, face
 * 63%/40%/5/9 beat 1.0Hz, outline
 * 82%/53%/289%/200%, reflection
 * 120%/253%, pulse 464ms/27%, ring
 * scanlines 266%/20% (3.243 Tim:
 * spacing 20%, was 83% in screenshots), hues pink 205 /
 * yellow 316 / blue 163 / cyan 212,
 * colour intensity 62%; face/selected
 * rates auto refresh-beat / display/12).
 * No panel, no overlay, no Settings entry:
 * this class is now only the persisted
 * value cache RingZoom reads per frame.
 * Values Tim already saved on his phone
 * (holo_dbg_*) still win over defaults.
 * 3.263 (Tim: "Here's the defaults",
 * screenshots 2026-12-22 21:27-21:28):
 * scanline values from those screenshots
 * are the defaults (screen 98/25/300/1/
 * 267, sections 151/114/38 step 2.4Hz,
 * face 1/13%/65%/0.5Hz/144Hz, selected
 * 5/66%/58Hz, ring 138%/17%, line width
 * 251% latest shot, colour 44%, cyan 212,
 * pink 143; master alpha not visible in
 * shots, kept 76; toggles all on) and the
 * scanline debug pop-up + activity +
 * Settings entries are removed. Saved
 * holo_dbg_* values still win, so Tim's
 * tuned look is unchanged on his phone.
 */
public final class InterferenceDebug {

    public static final String MARKER =
            "scanline-defaults-3.263";

    private InterferenceDebug() {}

    public static String marker() {
        return MARKER;
    }

    private static final String PREFS =
            "control_prefs";
    private static final String PREFIX =
            "holo_dbg_";

    // ---- parameter specs ----
    // key, label, min, max, default, unit
    // unit: % = percent, "" plain, "t" tenths,
    // "deg" hue degrees, "ms" milliseconds.
    static final String[][] SPECS = {
        {"masterAlpha", "Master alpha",
            "0", "200", "76", "%"},
        {"lineWidth", "Line width",
            "10", "300", "251", "%"},
        {"moireLayers", "Moire layers",
            "0", "14", "4", ""},
        {"moireAlpha", "Moire alpha",
            "0", "200", "103", "%"},
        {"moireSpread", "Moire spread",
            "0", "300", "283", "%"},
        {"rayAlpha", "Edge ray alpha",
            "0", "200", "114", "%"},
        {"rayLength", "Edge ray length",
            "0", "300", "0", "%"},
        {"selLayers", "Selected fringe layers",
            "0", "12", "10", ""},
        {"selRays", "Selected rays",
            "0", "40", "40", ""},
        {"selScan", "Selected scanlines",
            "0", "21", "5", ""},
        {"selAlpha", "Selected alpha",
            "0", "200", "66", "%"},
        {"selDivisor", "Selected beat divisor (display/x)",
            "2", "16", "12", ""},
        {"faceAlpha", "Face alpha",
            "0", "200", "13", "%"},
        {"faceSpacing", "Face fringe spacing",
            "40", "250", "65", "%"},
        {"faceScan", "Face scanlines",
            "0", "25", "1", ""},
        {"faceInner", "Face inner layers",
            "0", "10", "9", ""},
        {"faceBeat", "Face beat (refresh - x)",
            "2", "50", "5", "t"},
        {"facePhaseHz", "Face phase rate",
            "1", "240", "144", "hz"},
        {"selPhaseHz", "Selected phase rate",
            "1", "60", "58", "hz"},
        {"outlineAlpha", "Outline alpha",
            "0", "200", "82", "%"},
        {"outlineDepth", "Outline depth offset",
            "0", "300", "53", "%"},
        {"outlineRate", "Outline flash rate",
            "0", "300", "289", "%"},
        {"outlineAmp", "Outline flash depth",
            "0", "200", "200", "%"},
        {"reflAlpha", "Reflection alpha",
            "0", "200", "120", "%"},
        {"reflRate", "Reflection flash rate",
            "0", "300", "253", "%"},
        {"pulsePeriod", "Ring pulse period",
            "300", "3000", "464", "ms"},
        {"pulseAmp", "Ring pulse depth",
            "0", "200", "27", "%"},
        {"scanAlpha", "Ring scanline alpha",
            "0", "300", "138", "%"},
        {"scanSpacing", "Ring scanline spacing",
            "5", "300", "17", "%"},
        {"pinkHue", "Pink hue",
            "0", "359", "143", "deg"},
        {"yellowHue", "Yellow hue",
            "0", "359", "316", "deg"},
        {"blueHue", "Blue hue",
            "0", "359", "163", "deg"},
        {"cyanHue", "Cyan hue",
            "0", "359", "212", "deg"},
        {"colorSat", "Colour intensity",
            "0", "100", "44", "%"},
        // 3.260 scanline debug menu (Tim):
        // full-screen curved scanlines +
        // per-section density/rate. Defaults
        // reproduce the 3.260 look exactly.
        {"scrAlpha", "Screen scanline alpha",
            "0", "300", "98", "%"},
        {"scrSpacing", "Screen scanline spacing",
            "25", "300", "25", "%"},
        {"scrBow", "Screen scanline curve",
            "0", "300", "300", "%"},
        {"scrRate", "Screen flash rate (2x refresh)",
            "0", "300", "1", "%"},
        {"scrSweep", "Screen interference sweep",
            "0", "300", "267", "%"},
        {"secInner", "Inner section density",
            "0", "300", "151", "%"},
        {"secMid", "Mid section density",
            "0", "300", "114", "%"},
        {"secOuter", "Outer section density",
            "0", "300", "38", "%"},
        {"secRateStep", "Section rate step",
            "0", "50", "24", "t"},
    };

    static final String[][] TOGGLES = {
        {"enabled", "Interference lines"},
        {"moire", "Moire fringe ellipses"},
        {"rays", "Edge fringe rays"},
        {"selected", "Selected-icon lines"},
        {"face", "Face lines"},
        {"outlines", "Pink/yellow/blue outlines"},
        {"reflection", "Reflection + platforms"},
        {"scanlines", "Ring scanlines"},
        {"faceRateAuto",
            "Face rate = refresh - beat"},
        {"selRateAuto",
            "Selected rate = display / divisor"},
        {"screenScanlines",
            "Full-screen scanlines"},
    };

    /** Spec row for the scanline debug menu
     *  (3.260), or null. */
    public static String[] specFor(String key) {
        String[] s = spec(key);
        return s == null ? null : s.clone();
    }

    // ---- live cache (defaults = Tim 3.240 screenshots) ----
    private static final java.util.HashMap<
            String, Integer> VALUES =
            new java.util.HashMap<>();
    private static final java.util.HashMap<
            String, Boolean> FLAGS =
            new java.util.HashMap<>();
    private static volatile boolean loaded;

    static {
        resetCacheToDefaults();
    }

    private static void resetCacheToDefaults() {
        for (String[] s : SPECS) {
            VALUES.put(s[0],
                    Integer.parseInt(s[4]));
        }
        for (String[] t : TOGGLES) {
            FLAGS.put(t[0], Boolean.TRUE);
        }
    }

    /** Load persisted values once; panel
     *  writes keep the cache live after. */
    public static void ensureLoaded(
            Context c) {
        if (loaded || c == null) return;
        synchronized (InterferenceDebug.class) {
            if (loaded) return;
            try {
                SharedPreferences p =
                        c.getSharedPreferences(
                                PREFS,
                                Context.MODE_PRIVATE);
                for (String[] s : SPECS) {
                    int def = Integer.parseInt(
                            s[4]);
                    int v = p.getInt(
                            PREFIX + s[0], def);
                    VALUES.put(s[0], clampSpec(
                            s, v));
                }
                for (String[] t : TOGGLES) {
                    FLAGS.put(t[0],
                            p.getBoolean(
                                    PREFIX + t[0],
                                    true));
                }
                // 3.243 (Tim): ring scanline
                // spacing 20%. One-time
                // migration so the 83% saved
                // from the 3.240 sliders does
                // not win over the new value.
                if (!p.getBoolean(PREFIX
                        + "scanSpacing20_3243",
                        false)) {
                    VALUES.put("scanSpacing", 20);
                    p.edit()
                            .putInt(PREFIX
                                    + "scanSpacing",
                                    20)
                            .putBoolean(PREFIX
                                    + "scanSpacing20_3243",
                                    true)
                            .apply();
                }
            } catch (Throwable ignored) {
            }
            loaded = true;
        }
    }

    static int clampSpec(String[] s, int v) {
        int min = Integer.parseInt(s[2]);
        int max = Integer.parseInt(s[3]);
        return Math.max(min, Math.min(max, v));
    }

    private static String[] spec(String key) {
        for (String[] s : SPECS) {
            if (s[0].equals(key)) return s;
        }
        return null;
    }

    public static int get(String key) {
        Integer v = VALUES.get(key);
        if (v != null) return v;
        String[] s = spec(key);
        return s == null ? 0
                : Integer.parseInt(s[4]);
    }

    /** Percent parameter as a multiplier. */
    public static float pct(String key) {
        return get(key) / 100f;
    }

    public static boolean flag(String key) {
        Boolean b = FLAGS.get(key);
        return b == null || b;
    }

    /** Set + persist one slider value (live). */
    public static void set(Context c,
            String key, int value) {
        String[] s = spec(key);
        if (s == null) return;
        int v = clampSpec(s, value);
        VALUES.put(key, v);
        loaded = true;
        try {
            if (c != null) {
                c.getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE)
                        .edit()
                        .putInt(PREFIX + key, v)
                        .apply();
            }
        } catch (Throwable ignored) {
        }
    }

    public static void setFlag(Context c,
            String key, boolean on) {
        FLAGS.put(key, on);
        loaded = true;
        try {
            if (c != null) {
                c.getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean(PREFIX + key, on)
                        .apply();
            }
        } catch (Throwable ignored) {
        }
    }

    /** Reset every value to the 3.263
     *  screenshot defaults. */
    public static void resetAll(Context c) {
        resetCacheToDefaults();
        loaded = true;
        try {
            if (c != null) {
                SharedPreferences.Editor e = c
                        .getSharedPreferences(PREFS,
                                Context.MODE_PRIVATE)
                        .edit();
                for (String[] s : SPECS) {
                    e.remove(PREFIX + s[0]);
                }
                for (String[] t : TOGGLES) {
                    e.remove(PREFIX + t[0]);
                }
                e.apply();
            }
        } catch (Throwable ignored) {
        }
    }

    // ---- colours ----
    private static final String[] HUE_KEYS = {
        "pinkHue", "yellowHue", "blueHue"};

    /** Outline colour 0=pink 1=yellow 2=blue
     *  with debug hue/intensity applied.
     *  Defaults return the exact 3.239
     *  constants. */
    public static int outlineColor(int layer) {
        int c = Math.max(0, Math.min(2, layer));
        return hsv(get(HUE_KEYS[c]),
                get("colorSat"));
    }

    public static int cyanColor() {
        return hsv(get("cyanHue"),
                get("colorSat"));
    }

    private static int hsv(int hueDeg,
            int satPct) {
        // Pure HSV->RGB (value 1, neon):
        // no android.graphics.Color stub, so
        // the JVM harness can verify colours.
        float h = ((hueDeg % 360) + 360) % 360;
        float sat = Math.max(0f,
                Math.min(1f, satPct / 100f));
        float c = sat;
        float x = c * (1f - Math.abs(
                (h / 60f) % 2f - 1f));
        float m = 1f - c;
        float r, g, b;
        if (h < 60f) { r = c; g = x; b = 0f; }
        else if (h < 120f) { r = x; g = c; b = 0f; }
        else if (h < 180f) { r = 0f; g = c; b = x; }
        else if (h < 240f) { r = 0f; g = x; b = c; }
        else if (h < 300f) { r = x; g = 0f; b = c; }
        else { r = c; g = 0f; b = x; }
        return 0xFF000000
                | (Math.round((r + m) * 255f) << 16)
                | (Math.round((g + m) * 255f) << 8)
                | Math.round((b + m) * 255f);
    }

    /** Scale an alpha by master + a named
     *  percent, clamped 0..cap. 100/100 is
     *  identity. */
    public static int scaleAlpha(int alpha,
            String key, int cap) {
        float f = pct("masterAlpha")
                * ("masterAlpha".equals(key)
                        ? 1f : pct(key));
        int a = Math.round(alpha * f);
        return Math.max(0, Math.min(cap, a));
    }

    public static int sliderCount() {
        return SPECS.length;
    }

    public static int toggleCount() {
        return TOGGLES.length;
    }
}
