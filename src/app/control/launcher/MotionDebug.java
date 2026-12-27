/* M1 provenance: exact-patch-java. Verbatim from patches/src/MotionDebug.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Pressure / zoom / rotation values
 * (3.241 debug sliders; 3.245 Tim: "Here's
 * the default pressure setting now remove
 * the debug"). Defaults below are exactly
 * Tim's 3.244 screenshot values: sensitivity
 * 282%, enter/back depth 8%, enter sustain
 * 283ms, back sustain 451ms, cooldown
 * 1142ms, baseline delay 892ms, deadzone
 * 20%, drift band 28%, hysteresis 88%,
 * smoothing 386%, pressure zoom preview
 * 64%, zoom animation 513ms, tilt
 * perspective 259%. Ring size 205%, zoom
 * amount 165%, tilt range 77deg and
 * rotation sensitivity 158% are defaults
 * in RingScale/RingZoom (same screenshot).
 * No panel, no overlay, no Settings entry:
 * this class is now only the persisted
 * value cache RingZoom reads per sample.
 * Values already saved on Tim's phone
 * (motion_dbg_*) still win over defaults.
 */
public final class MotionDebug {

    public static final String MARKER =
            "motion-defaults-3.245";

    public static String marker() {
        return MARKER;
    }

    private static final String PREFS =
            "control_prefs";
    private static final String PREFIX =
            "motion_dbg_";

    // key, label, min, max, default, unit
    static final String[][] SPECS = {
        {"sensitivityPct",
            "Pressure sensitivity",
            "25", "400", "282", "%"},
        {"enterPercent",
            "Enter/back depth",
            "4", "30", "8", "%"},
        {"sustainMs", "Enter sustain",
            "50", "1000", "283", "ms"},
        {"backSustainMs", "Back sustain",
            "50", "1500", "451", "ms"},
        {"cooldownMs", "Action cooldown",
            "0", "2000", "1142", "ms"},
        {"baselineDelayMs",
            "Baseline delay after menu",
            "0", "5000", "1500", "ms"},
        {"deadzonePct",
            "Deadzone (% of enter)",
            "0", "20", "20", "%"},
        {"driftBandPct",
            "Drift band (% of enter)",
            "0", "30", "28", "%"},
        {"hysteresisPct",
            "Candidate hysteresis",
            "50", "100", "88", "%"},
        {"smoothingPct",
            "Pressure smoothing",
            "25", "400", "386", "%"},
        {"previewZoomPct",
            "Pressure zoom preview",
            "0", "100", "64", "%"},
        {"animDurationMs",
            "Zoom animation time",
            "0", "1000", "513", "ms"},
        {"perspectivePct",
            "Tilt perspective",
            "0", "300", "259", "%"},
    };

    static final String[][] TOGGLES = {
        {"stableBaseline",
            "Stable-pressure baseline capture"},
        {"pressureEnter",
            "Pressure enter/back enabled"},
    };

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

    public static void ensureLoaded(Context c) {
        if (loaded || c == null) return;
        synchronized (MotionDebug.class) {
            if (loaded) return;
            try {
                SharedPreferences p =
                        c.getSharedPreferences(
                                PREFS,
                                Context.MODE_PRIVATE);
                for (String[] s : SPECS) {
                    int def = Integer.parseInt(
                            s[4]);
                    VALUES.put(s[0], clampSpec(s,
                            p.getInt(PREFIX + s[0],
                                    def)));
                }
                for (String[] t : TOGGLES) {
                    FLAGS.put(t[0],
                            p.getBoolean(
                                    PREFIX + t[0],
                                    true));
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

    public static boolean flag(String key) {
        Boolean b = FLAGS.get(key);
        return b == null || b;
    }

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

    public static int sliderCount() {
        return SPECS.length;
    }

    private MotionDebug() {}
}
