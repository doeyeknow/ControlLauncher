/* M1 provenance: exact-patch-java. Verbatim from patches/src/DomeKeyboard.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Dome keyboard model (3.217, Tim: "a new
 * keyboard that is in the shape of a dome").
 *
 * Pure geometry + layout so the harness can
 * test it on the JVM. Keys sit on a hemisphere:
 * each row is a latitude band, keys spread in
 * longitude, projected orthographically with a
 * slight tilt so the apex row is smaller and
 * higher and the edge keys curve down and
 * shrink, like lettering wrapped over a dome.
 *
 * Coordinates are normalized: x in [-1,1]
 * across the dome, y in [0,1] apex to base.
 * The view scales them to pixels.
 */
public final class DomeKeyboard {

    private DomeKeyboard() {
    }

    public static final int LAYER_ALPHA = 0;
    public static final int LAYER_SYMBOLS = 1;

    // Key actions (negative = special).
    public static final int ACT_SHIFT = -1;
    public static final int ACT_DELETE = -2;
    public static final int ACT_ENTER = -3;
    public static final int ACT_SPACE = -4;
    public static final int ACT_SYMBOLS = -5;
    public static final int ACT_ALPHA = -6;
    public static final int ACT_SWITCH_IME = -7;
    public static final int ACT_HIDE = -8;
    public static final int ACT_EMOJI = -9;
    public static final int ACT_VOICE = -10;

    /** One key on the dome surface. */
    public static final class Key {
        public String label;
        /** Character to commit, or 0. */
        public char ch;
        /** ACT_* when ch == 0. */
        public int action;
        /** Center, normalized dome coords. */
        public float x;
        public float y;
        /** Size, normalized (x: of width/2). */
        public float w;
        public float h;
        /** 0 at rim, 1 facing viewer. */
        public float facing;
        /** Tangent tilt following dome contour. */
        public float rotation;
        public int row;
    }

    // Mockup 3 (Tim): four rows under the
    // glowing dome rim, each row arched along
    // the contour of the top of the dome.
    private static final String[] ALPHA_ROWS = {
        "qwertyuiop",
        "asdfghjkl",
        "zxcvbnm",
    };

    private static final String[] SYMBOL_ROWS = {
        "1234567890",
        "@#$%&*()-+",
        "!?\"':;/_=",
        "~`|\\^[]{}",
    };

    // Latitude of each row, degrees from apex.
    private static final double[] ROW_PHI = {
        40, 64, 86, 106};
    private static final double[] SYMBOL_PHI = {
        32, 54, 74, 92, 106};

    private static final double PHI_MAX = 116;

    /**
     * Project a dome point: phi = latitude from
     * apex (deg), lambda = longitude (deg).
     * Returns {x[-1..1], y[0..1], facing[0..1]}.
     */
    public static double[] project(double phiDeg,
            double lambdaDeg) {
        double phi = Math.toRadians(phiDeg);
        double lam = Math.toRadians(lambdaDeg);
        double x = Math.sin(phi) * Math.sin(lam);
        double y = (1 - Math.cos(phi))
                / (1 - Math.cos(
                        Math.toRadians(PHI_MAX)));
        // Edge keys wrap around the dome: they
        // drop lower than the row centre.
        y += 0.17 * Math.sin(phi)
                * (1 - Math.cos(lam));
        double facing = Math.sin(phi)
                * Math.cos(lam);
        if (facing < 0) facing = 0;
        if (facing > 1) facing = 1;
        return new double[]{x, y, facing};
    }

    private static Key key(String label, char ch,
            int action, double phi, double lam,
            double lamSpan, int row) {
        double[] p = project(phi, lam);
        Key k = new Key();
        k.label = label;
        k.ch = ch;
        k.action = action;
        k.x = (float) p[0];
        k.y = (float) p[1];
        k.facing = (float) p[2];
        // Width follows the longitude span at
        // this latitude, foreshortened at rim.
        double w = Math.sin(Math.toRadians(phi))
                * Math.toRadians(lamSpan)
                * (0.55 + 0.45 * Math.cos(
                        Math.toRadians(lam)));
        k.w = (float) (w * 0.94);
        k.h = (float) (0.19
                * (0.74 + 0.26 * k.facing));
        k.rotation = (float) (lam * 0.34);
        k.row = row;
        return k;
    }

    /**
     * Build the full key list for a layer.
     * shifted only affects letter labels/output.
     */
    public static List<Key> layout(int layer,
            boolean shifted) {
        List<Key> out = new ArrayList<>();
        String[] rows = layer == LAYER_SYMBOLS
                ? SYMBOL_ROWS : ALPHA_ROWS;
        double[] phis = layer == LAYER_SYMBOLS
                ? SYMBOL_PHI : ROW_PHI;
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int n = row.length();
            // Bottom letter row carries shift +
            // delete flanking the letters.
            boolean flanked = r == rows.length - 1;
            double span = flanked ? 118 : 132;
            double step = span / (flanked
                    ? n + 2 : n);
            double start = -span / 2 + step / 2;
            if (flanked) {
                out.add(key(shifted ? "⇪" : "⇧",
                        (char) 0, ACT_SHIFT,
                        phis[r], start,
                        step * 1.15, r));
            }
            for (int i = 0; i < n; i++) {
                char c = row.charAt(i);
                char outCh = c;
                String label = String.valueOf(c);
                if (layer == LAYER_ALPHA
                        && shifted
                        && c >= 'a' && c <= 'z') {
                    outCh = Character
                            .toUpperCase(c);
                    label = String.valueOf(outCh);
                }
                double lam = start + step
                        * (i + (flanked ? 1 : 0));
                out.add(key(label, outCh, 0,
                        phis[r], lam, step, r));
            }
            if (flanked) {
                out.add(key("⌫", (char) 0,
                        ACT_DELETE, phis[r],
                        start + step * (n + 1),
                        step * 1.15, r));
            }
        }
        // Base row on the dome skirt: layer
        // switch, comma, wide space, period,
        // enter. Longitudes hand-placed so the
        // space bar spans the front of the dome.
        double phi = phis[phis.length - 1];
        boolean sym = layer == LAYER_SYMBOLS;
        out.add(key(sym ? "ABC" : "?123",
                (char) 0,
                sym ? ACT_ALPHA : ACT_SYMBOLS,
                phi, -60, 24, 4));
        out.add(key("🙂", (char) 0, ACT_EMOJI,
                phi, -40, 15, 4));
        Key space = key("space",
                (char) 0, ACT_SPACE, phi, 0, 62, 4);
        space.w = 0.80f;
        space.rotation = 0;
        out.add(space);
        out.add(key("🎤", (char) 0, ACT_VOICE,
                phi, 40, 15, 4));
        out.add(key("⏎", (char) 0, ACT_ENTER,
                phi, 60, 24, 4));
        return out;
    }

    // Push/pull selection (3.223 debug, Tim:
    // keyboard still isn't selecting).
    // Root causes in 3.221: PRESS 0.008 hPa
    // is ~7cm of pure height change, the
    // idle baseline chased slow pulls at
    // 0.005/sample so delta never reached
    // threshold, and a horizontal push/pull
    // toward/away from the face changes
    // height hardly at all -- barometer
    // alone cannot see it. Fix: threshold
    // 0.003 hPa (~2.5cm), drift only inside
    // 0.0015 at 0.001/sample, plus a
    // linear-acceleration velocity gesture
    // along screen-normal Z (pull = +Z
    // toward face, push = -Z away).
    // 3.227 (Tim: keyboard typing by itself):
    // 0.003 hPa was inside barometer noise /
    // hand drift, velocity 0.30 m/s fired on
    // ordinary tilt/walking. Raised thresholds
    // + sustain + deadzone + arm/cooldown
    // guard below. Deliberate push/pull still
    // fires; noise does not.
    public static final float PRESS_HPA = 0.006f;
    public static final float DEEP_HPA = 0.016f;
    public static final float REARM_HPA = 0.0025f;
    public static final long DEPTH_SUSTAIN_MS = 160L;
    public static final float VZ_THRESHOLD = 0.50f;
    public static final float VZ_DEADZONE = 0.6f;
    public static final long SELECT_COOLDOWN_MS = 900L;
    public static final long ARM_DELAY_MS = 900L;

    /** Pure false-trigger guard: no select
     * during arm delay after keyboard opens,
     * and at most one push/pull select per
     * cooldown across ALL sources (pressure,
     * velocity, proximity). Tap typing is
     * never guarded. */
    public static boolean selectGuardAllows(
            long nowMs, long armedAtMs,
            long lastSelectMs) {
        if (armedAtMs > 0
                && nowMs - armedAtMs < ARM_DELAY_MS) {
            return false;
        }
        return lastSelectMs <= 0
                || nowMs - lastSelectMs
                        >= SELECT_COOLDOWN_MS;
    }

    /** Pure depth selector state machine.
     * feed(deltaHpa) -> 1 pull(word),
     * -1 push(letter), -2 deep push(delete),
     * 0 none. One action per excursion,
     * rearm near baseline. */
    public static final class DepthSelector {
        public int state;
        private int candidate;
        private long candidateSinceMs;
        /** Timed feed: a threshold crossing
         * must SUSTAIN DEPTH_SUSTAIN_MS before
         * firing, so a noise spike / bump
         * never types. One action per
         * excursion, rearm near baseline. */
        public int feed(float dP, long nowMs) {
            if (!Float.isFinite(dP)) return 0;
            if (Math.abs(dP) < REARM_HPA) {
                state = 0;
                candidate = 0;
                return 0;
            }
            int want = 0;
            if (dP < -PRESS_HPA && state == 0) {
                want = 1;
            } else if (dP > DEEP_HPA
                    && state > -2) {
                want = -2;
            } else if (dP > PRESS_HPA
                    && state == 0) {
                want = -1;
            }
            if (want == 0) {
                candidate = 0;
                return 0;
            }
            if (candidate != want) {
                candidate = want;
                candidateSinceMs = nowMs;
                return 0;
            }
            if (nowMs - candidateSinceMs
                    < DEPTH_SUSTAIN_MS) {
                return 0;
            }
            candidate = 0;
            state = want;
            return want;
        }
        public int feed(float dP) {
            // Legacy untimed path: two-step
            // sustain via synthetic clock.
            return feed(dP, candidate == 0
                    ? 1000L
                    : 1000L + DEPTH_SUSTAIN_MS);
        }
    }

    /** Pure push/pull velocity gesture:
     * integrates linear-accel Z (m/s^2,
     * + toward face) into a decaying
     * velocity; crossing +-0.30 m/s fires
     * pull(+1)/push(-1) once per 700ms. */
    public static final class VelocityGesture {
        public float vz;
        private long lastNs;
        private long lastFireMs;
        public int feed(float az, long eventNs,
                long nowMs) {
            if (!Float.isFinite(az)) return 0;
            if (lastNs > 0 && eventNs > lastNs) {
                float dt = (eventNs - lastNs)
                        / 1e9f;
                if (dt > 0f && dt < 0.2f) {
                    vz *= (float) Math.exp(
                            -dt / 0.18f);
                    // Deadzone: tilt gravity leak /
                    // hand tremor never integrates.
                    if (Math.abs(az) > VZ_DEADZONE) {
                        vz += az * dt;
                    }
                }
            }
            lastNs = eventNs;
            if (nowMs - lastFireMs < 1200L) {
                return 0;
            }
            if (vz > VZ_THRESHOLD) {
                vz = 0f;
                lastFireMs = nowMs;
                return 1;
            }
            if (vz < -VZ_THRESHOLD) {
                vz = 0f;
                lastFireMs = nowMs;
                return -1;
            }
            return 0;
        }
    }

    /** Pure: left/right tilt -> row position
     * 0..1 (3.223, Tim: keyboard left/right
     * tilt selection reversed). Exact
     * opposite of the 3.217 mapping
     * u=(dRoll+24)/48: positive roll delta
     * now selects toward the left end of
     * the row (u->0), negative toward the
     * right end (u->1). Full span at
     * +-24 degrees. */
    public static float tiltU(float dRollDeg) {
        if (!Float.isFinite(dRollDeg)) return 0.5f;
        float u = (24f - dRollDeg) / 48f;
        if (u < 0f) u = 0f;
        if (u > 1f) u = 1f;
        return u;
    }

    /** Shift state machine: off -> on -> caps. */
    public static final int SHIFT_OFF = 0;
    public static final int SHIFT_ON = 1;
    public static final int SHIFT_CAPS = 2;

    public static int nextShift(int state,
            long nowMs, long lastTapMs) {
        if (state == SHIFT_OFF) return SHIFT_ON;
        if (state == SHIFT_ON
                && nowMs - lastTapMs < 400) {
            return SHIFT_CAPS;
        }
        return SHIFT_OFF;
    }

    /** After typing a letter, one-shot shift drops. */
    public static int shiftAfterLetter(int state) {
        return state == SHIFT_ON
                ? SHIFT_OFF : state;
    }

    public static boolean isShifted(int state) {
        return state != SHIFT_OFF;
    }

    // ---- Prediction (3.217 revolutionary) ----
    // Small built-in dictionary; no learning,
    // no network. Prefix completion shown at
    // the dome peak; likely next letters rise.
    static final String[] WORDS = {
        "the","and","you","that","was","for","are",
        "with","his","they","this","have","from",
        "one","had","word","but","not","what",
        "all","were","when","your","can","said",
        "there","use","each","which","she","how",
        "their","will","other","about","out","many",
        "then","them","these","so","some","her",
        "would","make","like","him","into","time",
        "has","look","two","more","write","go",
        "see","number","no","way","could","people",
        "my","than","first","water","been","call",
        "who","oil","its","now","find","long",
        "down","day","did","get","come","made",
        "may","part","over","new","sound","take",
        "only","little","work","know","place","year",
        "live","me","back","give","most","very",
        "after","thing","our","just","name","good",
        "sentence","man","think","say","great",
        "where","help","through","much","before",
        "line","right","too","mean","old","any",
        "same","tell","boy","follow","came","want",
        "show","also","around","form","three",
        "small","set","put","end","does","another",
        "well","large","must","big","even","such",
        "because","turn","here","why","ask","went",
        "men","read","need","land","different",
        "home","us","move","try","kind","hand",
        "picture","again","change","off","play",
        "spell","air","away","animal","house",
        "point","page","letter","mother","answer",
        "found","study","still","learn","should",
        "world","high","every","near","add","food",
        "between","own","below","country","plant",
        "last","school","father","keep","tree",
        "never","start","city","earth","eye",
        "light","thought","head","under","story",
        "saw","left","few","while","along","might",
        "close","something","seem","next","hard",
        "open","example","begin","life","always",
        "those","both","paper","together","got",
        "group","often","run","thanks","thank",
        "please","hello","yes","okay","today",
        "tomorrow","tonight","love","rocky","tim",
        "control","dome","keyboard","message",
        "call","later","soon","good","morning",
        "night","see","you","soon",
    };

    /** Best completion for a typed prefix. */
    public static String complete(String prefix) {
        if (prefix == null || prefix.length() < 2) {
            return null;
        }
        String p = prefix.toLowerCase();
        String best = null;
        for (String w : WORDS) {
            if (w.startsWith(p)
                    && w.length() > p.length()
                    && (best == null
                            || w.length()
                                    < best.length())) {
                best = w;
            }
        }
        return best;
    }

    /** Multiple suggested words (3.221). */
    public static java.util.List<String> completions(
            String prefix, int limit) {
        java.util.List<String> out =
                new java.util.ArrayList<>();
        if (prefix == null || prefix.isEmpty()) {
            return out;
        }
        String pf = prefix.toLowerCase();
        java.util.List<String> cand =
                new java.util.ArrayList<>();
        for (String w : WORDS) {
            if (w.startsWith(pf) && !cand.contains(w)) {
                cand.add(w);
            }
        }
        cand.sort((a, b) -> a.length() != b.length()
                ? a.length() - b.length()
                : a.compareTo(b));
        for (String w : cand) {
            if (out.size() >= limit) break;
            out.add(w);
        }
        return out;
    }

    /** Swipe decode: dictionary word whose
     *  letters are a subsequence of the swipe
     *  path, same first/last letter. */
    public static String swipeWord(String path) {
        if (path == null || path.length() < 3) return null;
        String pth = path.toLowerCase();
        String best = null;
        for (String w : WORDS) {
            if (w.length() < 3 || w.charAt(0) != pth.charAt(0)
                    || w.charAt(w.length() - 1) != pth.charAt(pth.length() - 1)) continue;
            int i = 0;
            for (int j = 0; j < pth.length() && i < w.length(); j++) {
                if (pth.charAt(j) == w.charAt(i)) i++;
            }
            if (i == w.length() && (best == null || w.length() > best.length())) best = w;
        }
        return best;
    }

    /** Likely next letters for a prefix. */
    public static java.util.Set<Character>
            nextLetters(String prefix) {
        java.util.Set<Character> out =
                new java.util.HashSet<>();
        if (prefix == null || prefix.isEmpty()) {
            return out;
        }
        String p = prefix.toLowerCase();
        for (String w : WORDS) {
            if (w.startsWith(p)
                    && w.length() > p.length()) {
                out.add(w.charAt(p.length()));
            }
        }
        return out;
    }
}
