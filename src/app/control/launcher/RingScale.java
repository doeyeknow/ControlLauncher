/* M1 provenance: exact-patch-java. Verbatim from patches/src/RingScale.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.DisplayMetrics;

/**
 * Ring menu size setting + low-resolution auto-fit (new in
 * 3.151, Tim: "on devices with lower resolution, the icons
 * don't fit and they look bunched together").
 *
 * CircleMenuView.wheelScale() is the coherent geometry lever:
 * platformRx (66dp), platformRy (205dp) and puckSize (88dp)
 * all multiply by it, and hit testing (insideWheel, reachX,
 * clampCenter) derives from those, so scaling wheelScale
 * scales radius, icon/puck size, hub and touch targets
 * together. The smali hook wraps wheelScale's return with
 * {@link #apply}. Home ring, apps sub-ring and the overlay
 * ring all share CircleMenuView, so all scale; the settings
 * nav ring (SettingsRingView) is a different surface and is
 * not scaled.
 *
 * Auto-fit: at 100% the normal ring needs ~343dp of width
 * (2 * (99dp radius + 0.55 * 132dp puck)). On narrower
 * screens platformRx was clamped by width while puckSize was
 * not, so icons bunched. Effective scale is now clamped to
 * fit the smallest width with margins, and puckSize is
 * additionally capped relative to width so angular spacing
 * opens up instead of overlapping. The manual setting wins
 * within the fit clamp.
 */
public final class RingScale {

    public static final String KEY = "ring_menu_scale_percent";
    public static final int MIN_PERCENT = 60;
    public static final int MAX_PERCENT = 500;
    public static final int STEP_PERCENT = 5;
    public static final int DEFAULT_PERCENT = 205;
    /** 3.372 ring geometry fit marker. */
    public static String marker372() {
        return "ring-geometry-fit-3.372";
    }

    /** Full ring width in dp at base wheelScale 1.5, 100%. */
    static final float BASE_FULL_WIDTH_DP = 343f;
    static final float FIT_MARGIN_DP = 16f;

    private RingScale() {}

    // ---- pure math (harness-tested) ----

    public static int clampPercent(int percent) {
        int stepped = Math.round(
                percent / (float) STEP_PERCENT) * STEP_PERCENT;
        return Math.max(MIN_PERCENT,
                Math.min(MAX_PERCENT, stepped));
    }

    /**
     * Fit clamp for a base wheelScale on a screen whose
     * smallest width is {@code smallestWidthDp}: the largest
     * scale whose full ring width fits with margins.
     */
    public static float fitScale(float baseWheelScale,
                                 float smallestWidthDp) {
        if (!(smallestWidthDp > 0)
                || !Float.isFinite(baseWheelScale)) {
            return 1f;
        }
        float fullWidth = BASE_FULL_WIDTH_DP
                * (baseWheelScale / 1.5f);
        float fit = (smallestWidthDp - FIT_MARGIN_DP)
                / fullWidth;
        return Math.max(0.4f, Math.min(1f, fit));
    }

    /** Effective scale: manual percent within the fit clamp. */
    public static float effectiveScale(int percent,
                                       float baseWheelScale,
                                       float smallestWidthDp) {
        float manual = clampPercent(percent) / 100f;
        // 3.185 (Tim): above 130% is intentional oversize
        // (up to 500%, only 3-4 icons visible); the fit
        // clamp must not shrink it back to fit. Geometry
        // hooks design the oversize ellipse instead.
        if (clampPercent(percent) > 130) return manual;
        return Math.min(manual,
                fitScale(baseWheelScale, smallestWidthDp));
    }

    /** Oversize factor 0 at 130%, 1 at 500% (3.185). */
    public static float oversizeT(int percent) {
        int p = clampPercent(percent);
        if (p <= 130) return 0f;
        return Math.min(1f, (p - 130) / 370f);
    }

    /**
     * Oversize geometry {puck, rx, ry} in dp (3.185):
     * front puck centred, max 46% of width (3.198; was 70%, icons overlapped off-screen), neighbours
     * recede far above/below so only ~3-4 icons show.
     */
    public static float[] oversizeGeometryDp(int percent,
            float widthDp, float heightDp) {
        float t = oversizeT(percent);
        float w = Float.isFinite(widthDp) && widthDp > 0
                ? widthDp : 360f;
        float h = Float.isFinite(heightDp) && heightDp > 0
                ? heightDp : 640f;
        float puck = w * (0.34f + 0.12f * t);
        float rx = Math.max(30f, w * 0.5f - puck * 0.25f);
        // 3.372 (Tim screenshot): ry was
        // 0.62-1.40x avail height, arcs
        // offscreen and neighbour puck
        // over slider/search. Cap ry so
        // ellipse + neighbours fit the
        // wheel area above the slider.
        float ry = Math.min(h * 0.44f,
                h * (0.42f + 0.98f * t));
        return new float[]{puck, rx, ry};
    }

    public static int effectivePercent(int percent,
                                       float baseWheelScale,
                                       float smallestWidthDp) {
        return Math.round(effectiveScale(percent,
                baseWheelScale, smallestWidthDp) * 100f);
    }

    /**
     * Puck cap in dp: never wider than 36% of the smallest
     * width, so on low-res screens icons shrink relative to
     * the ring instead of bunching.
     */
    public static float puckCapDp(float smallestWidthDp) {
        return puckCapDp(smallestWidthDp, DEFAULT_PERCENT);
    }

    public static float puckCapDp(float smallestWidthDp,
                                  int percent) {
        if (!(smallestWidthDp > 0)) return Float.MAX_VALUE;
        return smallestWidthDp
                * (0.36f + 0.10f * oversizeT(percent));
    }

    /** Label text size in dp at an effective scale. */
    public static float labelDp(float baseDp,
                                float effectiveScale) {
        return Math.max(9f, baseDp * effectiveScale);
    }

    // ---- Android side ----

    public static int percent(Context context) {
        try {
            if (context == null) return DEFAULT_PERCENT;
            SharedPreferences prefs =
                    context.getSharedPreferences(
                            "control_prefs",
                            Context.MODE_PRIVATE);
            return clampPercent(prefs.getInt(KEY,
                    DEFAULT_PERCENT));
        } catch (Throwable t) {
            // Geometry hooks run in draw/touch; never crash
            // the ring over a prefs read (3.153 hardening).
            return DEFAULT_PERCENT;
        }
    }

    // 3.392 (Tim): icon spacing slider in
    // Ring settings. Spacing = ellipse radii
    // multiplier (icons farther apart /
    // closer together along the ring, puck
    // size unchanged), applied after the
    // fit/oversize caps in platformRx/Ry so
    // draw, hit testing and clamping all
    // move together, live.
    public static final String KEY_SPACING392 =
            "ring_icon_spacing_pct";
    public static final int SPACING_MIN392 = 50;
    public static final int SPACING_MAX392 = 200;
    public static final int SPACING_DEFAULT392 = 100;
    public static final String MARKER392 =
            "ring-icon-spacing-3.392";
    private static volatile int spacingCache392 =
            SPACING_DEFAULT392;
    private static volatile long spacingCacheMs392;

    public static int clampSpacing392(int percent) {
        return Math.max(SPACING_MIN392,
                Math.min(SPACING_MAX392, percent));
    }

    public static int spacingPercent392(
            Context context) {
        long now = System.currentTimeMillis();
        if (now - spacingCacheMs392 < 250) {
            return spacingCache392;
        }
        int v = SPACING_DEFAULT392;
        try {
            if (context != null) {
                v = clampSpacing392(context
                        .getSharedPreferences(
                                "control_prefs",
                                Context.MODE_PRIVATE)
                        .getInt(KEY_SPACING392,
                                SPACING_DEFAULT392));
            }
        } catch (Throwable ignored) {
        }
        spacingCache392 = v;
        spacingCacheMs392 = now;
        return v;
    }

    public static float spacingFactor392(
            Context context) {
        return spacingPercent392(context) / 100f;
    }

    public static void setPercent(Context context, int percent) {
        context.getSharedPreferences("control_prefs",
                Context.MODE_PRIVATE)
                .edit().putInt(KEY, clampPercent(percent))
                .apply();
    }

    public static float smallestWidthDp(Context context) {
        try {
            if (context == null) return 0f;
            DisplayMetrics metrics = context.getResources()
                    .getDisplayMetrics();
            if (metrics.density <= 0) return 0f;
            float widthDp =
                    metrics.widthPixels / metrics.density;
            float heightDp =
                    metrics.heightPixels / metrics.density;
            float smallest = Math.min(widthDp, heightDp);
            return Float.isFinite(smallest) ? smallest : 0f;
        } catch (Throwable t) {
            return 0f;
        }
    }

    /** Smali hook: wrap CircleMenuView.wheelScale() return. */
    public static float apply(Context context,
                              float baseWheelScale) {
        try {
            if (!Float.isFinite(baseWheelScale)
                    || baseWheelScale <= 0) {
                return baseWheelScale;
            }
            float scaled = baseWheelScale * effectiveScale(
                    percent(context), baseWheelScale,
                    smallestWidthDp(context));
            return Float.isFinite(scaled) && scaled > 0
                    ? scaled : baseWheelScale;
        } catch (Throwable t) {
            return baseWheelScale;
        }
    }

    /** Smali hook: cap CircleMenuView.puckSize() return (px). */
    public static float capPuckPx(Context context,
                                  float puckPx) {
        try {
            if (context == null
                    || !Float.isFinite(puckPx)) {
                return puckPx;
            }
            DisplayMetrics metrics = context.getResources()
                    .getDisplayMetrics();
            if (metrics.density <= 0) return puckPx;
            float capPx = puckCapDp(
                    smallestWidthDp(context),
                    percent(context))
                    * metrics.density;
            float capped = Math.min(puckPx, capPx);
            return Float.isFinite(capped) && capped > 0
                    ? capped : puckPx;
        } catch (Throwable t) {
            return puckPx;
        }
    }

    /** Effective percent on this device, for settings. */
    public static int effectivePercentHere(Context context) {
        return effectivePercent(percent(context), 1.5f,
                smallestWidthDp(context));
    }
}
