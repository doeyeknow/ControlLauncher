/* M1 provenance: exact-patch-java. Verbatim from patches/src/SearchRingFit.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.util.DisplayMetrics;

/**
 * Search-ring geometry fit (new in 3.152, Tim's screenshots:
 * the search window was a tall ellipse filling the screen,
 * huge overlapping letter pucks stacked vertically, and the
 * active category behind the ring).
 *
 * Root cause: the wheel is an ellipse by design
 * (platformRx 66dp, platformRy 205dp, puckSize 88dp, all
 * times wheelScale 1.5 for search = Rx 99dp, Ry 307dp,
 * puck 132dp). platformRy was capped only by available
 * height and puckSize only by 30% of available height, so
 * on a ~360dp-wide 720p phone the front puck drew ~116dp
 * across while neighbours sat Ry*2pi/count apart vertically
 * (e.g. ~44dp at 32 results): massive overlap. The search
 * divider arcs (Ry + 0.78*puck) and active-category marker
 * (centre cx+Rx+0.95*puck, radius 0.667*puck, label below)
 * also extended past the reserved wheel area into the
 * category strip, whose translucent background let the
 * ring show through over the active category.
 *
 * Fix: for the search ring (parent 14) puck size is capped
 * by result count (front neighbour spacing along the
 * ellipse must clear the drawn puck diameter), by width
 * and by available height; Rx is capped so the active
 * divider marker stays on-screen; Ry is capped so arcs,
 * marker and its label stay above the category strip
 * (wheelAvailHeight already excludes the strip, the bottom
 * spin strip and margins). Base values already include the
 * ring-menu-size setting via wheelScale, and these caps
 * only shrink, so the setting is respected within the fit
 * clamp like RingScale auto-fit. Other rings keep the
 * 3.151 behaviour (RingScale.capPuckPx).
 */
public final class SearchRingFit {

    /** Drawn front puck diameter as a multiple of puckSize
     *  (0.44 radius factor, pulse up to 1.16). */
    static final float FRONT_DIAMETER = 1.02f;
    /** Required neighbour spacing multiple of puckSize. */
    static final float SPACING = 1.08f;
    /** Active divider marker extent past Rx, in pucks:
     *  centre 0.95 + radius 0.46*1.45. */
    static final float MARKER_EXTENT = 1.62f;
    /** Vertical reserve past Ry, in pucks, covering divider
     *  arc (0.78), marker radius (0.667) and label. */
    static final float VERTICAL_RESERVE_PUCKS = 0.95f;
    static final float VERTICAL_RESERVE_DP = 14f;
    static final float MARGIN_DP = 6f;
    static final float MIN_PUCK_DP = 26f;
    static final float MIN_RX_DP = 34f;
    static final float MIN_RY_DP = 70f;

    private SearchRingFit() {}

    // ---- pure math (harness-tested), all dp ----

    /** Rx cap so the active divider marker fits the width. */
    public static float rxCapDp(float baseRxDp, float puckDp,
                                float availWidthDp) {
        float cap = availWidthDp / 2f
                - MARKER_EXTENT * puckDp - MARGIN_DP;
        return Math.max(MIN_RX_DP, Math.min(baseRxDp, cap));
    }

    /** Ry cap so arcs/marker/label stay above the strip. */
    public static float ryCapDp(float baseRyDp, float puckDp,
                                float availHeightDp) {
        float cap = availHeightDp / 2f
                - VERTICAL_RESERVE_PUCKS * puckDp
                - VERTICAL_RESERVE_DP;
        return Math.max(MIN_RY_DP, Math.min(baseRyDp, cap));
    }

    /**
     * Fitted search puck size in dp. basePuckDp/baseRxDp/
     * baseRyDp already include wheelScale (ring-size
     * setting + auto-fit). availHeightDp is
     * wheelAvailHeight (strip/spin/margins excluded).
     */
    public static float puckDp(float basePuckDp,
                               float baseRxDp,
                               float baseRyDp,
                               int itemCount,
                               float availWidthDp,
                               float availHeightDp) {
        if (!Float.isFinite(basePuckDp)) {
            basePuckDp = MIN_PUCK_DP;
        }
        if (!Float.isFinite(availWidthDp)) {
            availWidthDp = 360f;
        }
        if (!Float.isFinite(availHeightDp)) {
            availHeightDp = 600f;
        }
        float initial = Math.min(basePuckDp,
                Math.min(availWidthDp * 0.20f,
                        availHeightDp * 0.16f));
        float puck = Math.max(MIN_PUCK_DP, initial);
        int count = Math.max(1, itemCount);
        for (int i = 0; i < 10; i++) {
            float ry = ryCapDp(baseRyDp, puck, availHeightDp);
            float spacingCap = (float) (2.0 * Math.PI * ry
                    / (SPACING * count));
            float next = Math.max(MIN_PUCK_DP,
                    Math.min(initial, spacingCap));
            if (Math.abs(next - puck) < 0.05f) {
                puck = next;
                break;
            }
            puck = next;
        }
        return puck;
    }

    /**
     * Full fitted geometry {puck, rx, ry} in dp for tests
     * and documentation; the smali hooks apply the same
     * caps individually.
     */
    public static float[] geometryDp(float basePuckDp,
                                     float baseRxDp,
                                     float baseRyDp,
                                     int itemCount,
                                     float availWidthDp,
                                     float availHeightDp) {
        float puck = puckDp(basePuckDp, baseRxDp, baseRyDp,
                itemCount, availWidthDp, availHeightDp);
        return new float[]{puck,
                rxCapDp(baseRxDp, puck, availWidthDp),
                ryCapDp(baseRyDp, puck, availHeightDp)};
    }

    // ---- Android side (smali hooks, px) ----

    private static float density(Context context) {
        try {
            if (context == null) return 1f;
            DisplayMetrics metrics = context.getResources()
                    .getDisplayMetrics();
            return metrics.density > 0
                    && Float.isFinite(metrics.density)
                    ? metrics.density : 1f;
        } catch (Throwable t) {
            return 1f;
        }
    }

    private static float finiteOr(float value,
                                  float fallback) {
        return Float.isFinite(value) && value > 0
                ? value : fallback;
    }

    /**
     * Smali hook replacing the RingScale.capPuckPx call in
     * CircleMenuView.puckSize(): search ring gets the
     * count-aware fit, everything else the 3.151 cap.
     */
    public static float capPuckPx(Context context,
                                  float puckPx, int parent,
                                  int itemCount,
                                  float boundsWidthPx,
                                  float availHeightPx) {
        try {
            if (parent == 2 || parent == 11) {
                // 3.245 (Tim screenshots): walkie
                // (2) / dialer (11) fit -- no
                // oversize geometry at the 205%
                // default; puck capped to 36% of
                // width so the ring fits and the
                // selected item can centre.
                return finiteOr(Math.min(puckPx,
                        boundsWidthPx * 0.36f),
                        puckPx);
            }
            if (parent != 14) {
                int pct = RingScale.percent(context);
                if (pct > 130) {
                    float d0 = density(context);
                    return RingScale.oversizeGeometryDp(pct,
                            boundsWidthPx / d0,
                            availHeightPx / d0)[0] * d0;
                }
                return RingScale.capPuckPx(context, puckPx);
            }
            if (!Float.isFinite(puckPx) || puckPx <= 0) {
                return puckPx;
            }
            float d = density(context);
            float scale = (puckPx / d) / 88f;
            float fitted = puckDp(puckPx / d, 66f * scale,
                    205f * scale, itemCount,
                    boundsWidthPx / d, availHeightPx / d);
            return finiteOr(Math.min(puckPx, fitted * d),
                    puckPx);
        } catch (Throwable t) {
            // Draw/touch geometry must never crash the ring.
            return puckPx;
        }
    }

    /** Smali hook at the end of platformRx(). */
    public static float capRxPx(Context context, float rxPx,
                                int parent, float puckPx,
                                float boundsWidthPx) {
        try {
            if (!Float.isFinite(rxPx)) return rxPx;
            float d = density(context);
            if (parent == 2 || parent == 11) {
                // 3.245: rx fit cap (was oversize
                // 0.41*width, selected puck at the
                // right edge).
                return finiteOr(Math.min(rxPx,
                        boundsWidthPx * 0.30f),
                        rxPx);
            }
            if (parent != 14) {
                int pct = RingScale.percent(context);
                if (pct <= 130) return rxPx;
                return RingScale.oversizeGeometryDp(pct,
                        boundsWidthPx / d,
                        boundsWidthPx / d * 1.8f)[1] * d;
            }
            return finiteOr(Math.min(rxPx,
                    rxCapDp(rxPx / d, puckPx / d,
                            boundsWidthPx / d) * d), rxPx);
        } catch (Throwable t) {
            return rxPx;
        }
    }

    /** Smali hook at the end of platformRy(). */
    public static float capRyPx(Context context, float ryPx,
                                int parent, float puckPx,
                                float availHeightPx) {
        try {
            if (!Float.isFinite(ryPx)) return ryPx;
            float d = density(context);
            if (parent == 2 || parent == 11) {
                // 3.245: ry fit cap (dialer was a
                // huge vertical column, ry ~0.62
                // of height at 205%).
                return finiteOr(Math.min(ryPx,
                        availHeightPx * 0.36f),
                        ryPx);
            }
            if (parent != 14) {
                int pct = RingScale.percent(context);
                if (pct <= 130) return ryPx;
                return RingScale.oversizeGeometryDp(pct,
                        availHeightPx / d * 0.55f,
                        availHeightPx / d)[2] * d;
            }
            return finiteOr(Math.min(ryPx,
                    ryCapDp(ryPx / d, puckPx / d,
                            availHeightPx / d) * d), ryPx);
        } catch (Throwable t) {
            return ryPx;
        }
    }
}
