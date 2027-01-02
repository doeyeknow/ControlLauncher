package app.control.launcher;

import android.content.Context;

/**
 * 3.383 (Tim): drop walkie bitrate depending on
 * connection speed. Sender measures relay chunk
 * post round-trip + failures; level picks Opus
 * bitrate and chunk length:
 *
 *   fast   RTT < 300ms         6kbps, 60ms chunks
 *   ok     RTT 300-700ms       6kbps, 80ms
 *   slow   RTT 700-1400ms      6kbps, 120ms
 *   poor   RTT > 1400ms/fails  6kbps, 160ms
 *
 * 3.385 (Tim): try transmitting at 6kbps
 * instead of 12. Auto/default ceiling is now
 * 6kbps at every level (was 12/10/8/6); link
 * level only grows chunk length on slow links.
 * Fixed 12kbps stays an explicit setting.
 *
 * Longer chunks on slow links cut per-post
 * overhead (base64 + HTTP) so fewer, bigger
 * posts keep up; receivers already accept any
 * chunk length and any Opus bitrate. Step down
 * is immediate on failures, step up needs a
 * run of fast posts (hysteresis, no flapping
 * mid-spurt: bitrate applies at spurt start,
 * chunk length may grow mid-spurt).
 *
 * Setting walkie_bitrate_mode_383 (Finder
 * Settings > Messages & Walkie): auto (default,
 * 6kbps ceiling) / fixed12 / low6. Module
 * walkie_adaptive default ON; off = fixed
 * 6kbps 60ms. Codec failure still falls back
 * to 8kHz ADPCM per spurt.
 */
public final class WalkieAdaptive383 {

    public static final String MARKER =
            "walkie-adaptive-bitrate-3.383";
    public static final String MARKER385 =
            "walkie-opus-6k-ceiling-3.385";
    public static final String PREF_MODE =
            "walkie_bitrate_mode_383";
    private static final String PREF_RTT =
            "walkie_post_rtt_ema_383";

    private static double rttEma = -1;
    private static int failRun;
    private static int fastRun;
    private static int level = -1; // 0..3

    private WalkieAdaptive383() {}

    public static boolean moduleOn(Context ctx) {
        try {
            return ctx != null && Modules.isEnabled(
                    ctx, Modules.WALKIE_ADAPTIVE);
        } catch (Throwable t) {
            return false;
        }
    }

    public static String mode(Context ctx) {
        try {
            String m = Prefs.get(ctx)
                    .getString(PREF_MODE, "auto");
            return m == null ? "auto" : m;
        } catch (Throwable t) {
            return "auto";
        }
    }

    /** A chunk post finished. rttMs < 0 = failed. */
    public static synchronized void notePost(
            Context ctx, long rttMs) {
        if (rttMs < 0) {
            failRun++;
            fastRun = 0;
            if (failRun >= 2) {
                level = 3;
            } else if (level < 2) {
                level = 2;
            }
            return;
        }
        failRun = 0;
        if (rttEma < 0) {
            // Seed from last session so the first
            // spurt already matches the link.
            try {
                rttEma = Prefs.get(ctx)
                        .getFloat(PREF_RTT, -1f);
            } catch (Throwable ignored) {
            }
        }
        rttEma = rttEma < 0 ? rttMs
                : rttEma * 0.65 + rttMs * 0.35;
        try {
            Prefs.get(ctx).edit()
                    .putFloat(PREF_RTT, (float) rttEma)
                    .apply();
        } catch (Throwable ignored) {
        }
        int want = rttEma < 300 ? 0
                : rttEma < 700 ? 1
                : rttEma < 1400 ? 2 : 3;
        if (level < 0) {
            level = want;
        } else if (want > level) {
            level = want; // drop fast
            fastRun = 0;
        } else if (want < level) {
            // Rise slow: 6 fast posts per step.
            if (++fastRun >= 6) {
                level--;
                fastRun = 0;
            }
        } else {
            fastRun = 0;
        }
    }

    private static synchronized int level(
            Context ctx) {
        if (!moduleOn(ctx)) return 0;
        String m = mode(ctx);
        if ("fixed12".equals(m)) return 0;
        if ("low6".equals(m)) return 3;
        if (level < 0) {
            try {
                float saved = Prefs.get(ctx)
                        .getFloat(PREF_RTT, -1f);
                if (saved >= 0) {
                    rttEma = saved;
                    level = saved < 300 ? 0
                            : saved < 700 ? 1
                            : saved < 1400 ? 2 : 3;
                }
            } catch (Throwable ignored) {
            }
        }
        return level < 0 ? 0 : level;
    }

    public static int bitrate(Context ctx) {
        // 3.385: 6kbps ceiling for auto/default
        // and module-off; only explicit fixed12
        // setting transmits above it.
        if (moduleOn(ctx)
                && "fixed12".equals(mode(ctx))) {
            return 12000;
        }
        return 6000;
    }

    /** Samples per relay chunk at 16kHz. */
    public static int chunkSamples(Context ctx) {
        switch (level(ctx)) {
            case 1: return 1280; // 80ms
            case 2: return 1920; // 120ms
            case 3: return 2560; // 160ms
            // Fast link: 60ms chunks, as live as
            // the relay road gets (3 Opus frames).
            default: return 960;
        }
    }

    public static synchronized String describe(
            Context ctx) {
        return MARKER385 + " " + MARKER + " mode=" + mode(ctx)
                + " level=" + level(ctx)
                + " bitrate=" + bitrate(ctx)
                + " chunkMs="
                + chunkSamples(ctx) / 16
                + " rttEmaMs="
                + (rttEma < 0 ? -1 : (int) rttEma)
                + " fails=" + failRun;
    }
}
