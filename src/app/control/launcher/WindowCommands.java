/* M1 provenance: exact-patch-java. Verbatim from patches/src/WindowCommands.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.graphics.Outline;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;

/**
 * Window constraints + shape (3.187, Tim: how change
 * constraints of a window and change its shape; can we
 * use window management commands?).
 *
 * Routes, honestly:
 * - OWN windows (Control activities/views): full control.
 *   WindowManager.LayoutParams / Window attributes set
 *   size, position, gravity, dim, alpha, flags;
 *   clipToOutline + ViewOutlineProvider clip a view to
 *   oval / rounded-rect (true shape, touches outside
 *   the outline still hit the view unless the parent
 *   handles them). Implemented below.
 * - OVERLAY windows (draw-over-apps): LayoutParams set
 *   size/position/type/flags; shape is visual only via
 *   drawing/clip in the overlay view (AppMask black +
 *   hole). FLAG_NOT_TOUCHABLE passes all touches;
 *   Android has no per-hole touch pass-through for one
 *   overlay window.
 * - OTHER APPS' windows: no public API. Options:
 *   (a) freeform/multi-window launch bounds via
 *       ActivityOptions.setLaunchBounds — a request,
 *       honoured only where freeform is enabled and
 *       the activity is resizeable;
 *   (b) shell window commands via privileged helper
 *       (uid 2000): cmd activity task resize/move,
 *       cmd window, wm, dumpsys window — governed
 *       allowlist below, exact refusals reported;
 *   (c) device-owner / privileged permissions
 *       (MANAGE_ACTIVITY_TASKS etc.) — not available
 *       to a normal app, device owner still cannot
 *       reshape another app's window, only lock-task,
 *       set restrictions, etc.;
 *   (d) accessibility: can read window bounds, cannot
 *       resize/reshape other apps;
 *   (e) Shizuku/helper = same shell road as (b);
 *   (f) SurfaceControl: hidden/system API, needs
 *       system uid; shell cannot reshape surfaces.
 *   A true circle-shaped other-app window is not
 *   possible; best is freeform square bounds + our
 *   black mask overlay with circular hole over it.
 */
public final class WindowCommands {

    public static final int SHAPE_OVAL = 0;
    public static final int SHAPE_ROUND_RECT = 1;
    public static final int SHAPE_RECT = 2;

    private WindowCommands() {}

    // ---- own-window shape / constraints ----

    /** Clip a view to oval/rounded-rect/rect outline. */
    public static void applyOutlineShape(
            View view, final int shape,
            final float cornerRadiusPx) {
        if (view == null) return;
        try {
            view.setOutlineProvider(
                    new ViewOutlineProvider() {
                        @Override
                        public void getOutline(View v,
                                Outline outline) {
                            if (shape == SHAPE_OVAL) {
                                outline.setOval(0, 0,
                                        v.getWidth(),
                                        v.getHeight());
                            } else if (shape
                                    == SHAPE_ROUND_RECT) {
                                outline.setRoundRect(0, 0,
                                        v.getWidth(),
                                        v.getHeight(),
                                        Math.max(0f,
                                                cornerRadiusPx));
                            } else {
                                outline.setRect(0, 0,
                                        v.getWidth(),
                                        v.getHeight());
                            }
                        }
                    });
            view.setClipToOutline(true);
            view.invalidateOutline();
        } catch (Throwable ignored) {
        }
    }

    /** Own activity window size/position/dim/alpha. */
    public static void setWindowConstraints(
            Activity activity, int widthPx, int heightPx,
            int gravity, int xPx, int yPx,
            float dimAmount, float alpha) {
        if (activity == null) return;
        try {
            Window w = activity.getWindow();
            WindowManager.LayoutParams lp =
                    w.getAttributes();
            if (widthPx > 0) lp.width = widthPx;
            if (heightPx > 0) lp.height = heightPx;
            lp.gravity = gravity == 0
                    ? Gravity.CENTER : gravity;
            lp.x = xPx;
            lp.y = yPx;
            lp.dimAmount = Math.max(0f,
                    Math.min(1f, dimAmount));
            lp.alpha = Math.max(0f,
                    Math.min(1f, alpha));
            w.setAttributes(lp);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Freeform launch-bounds request for another app:
     * square (circle-ish) bounds centred on screen.
     * Honoured only where freeform is enabled.
     */
    /** Pure square bounds {left,top,right,bottom}. */
    public static int[] circleBounds(
            int screenW, int screenH, float fraction) {
        float f = Float.isFinite(fraction)
                ? Math.max(0.1f, Math.min(1f, fraction))
                : 0.8f;
        int side = (int) (Math.min(screenW, screenH) * f);
        int left = (screenW - side) / 2;
        int top = (screenH - side) / 2;
        return new int[]{left, top, left + side,
                top + side};
    }

    public static Rect circleSquareBounds(
            int screenW, int screenH, float fraction) {
        int[] b = circleBounds(screenW, screenH, fraction);
        return new Rect(b[0], b[1], b[2], b[3]);
    }

    /**
     * Circle-window zoom fraction from pressure
     * (3.187): pull closer (fall) grows the circle,
     * lower (rise) shrinks, per 0.01 hPa step ~8%.
     */
    public static float circleFractionForDelta(
            float deltaHpa, float baseFraction) {
        float base = Float.isFinite(baseFraction)
                ? baseFraction : 0.8f;
        if (!Float.isFinite(deltaHpa)) return base;
        float f = base - deltaHpa
                / RingZoom.DEPTH_STEP_DEFAULT_HPA * 0.08f;
        return Math.max(0.15f, Math.min(1f, f));
    }

    /**
     * Zoom a window into a circle frame (approx):
     * freeform mode + square task bounds via helper.
     * 3.188: circular mask overlay removed.
     * Ceiling: WM frames are rectangular; true
     * circular frame for other apps unsupported.
     */
    public static String zoomCircleWindow(
            Context context, int taskId,
            int screenW, int screenH, float fraction) {
        int[] b = circleBounds(screenW, screenH,
                fraction);
        String mode = runViaHelper(context,
                windowingModeCommand(taskId, 5));
        String resize = runViaHelper(context,
                resizeTaskCommand(taskId, b[0], b[1],
                        b[2], b[3]));
        // 3.188: mask overlay removed (Tim); square
        // freeform bounds only, no black circle overlay.
        return "circle window (square bounds "
                + b[0] + "," + b[1] + "-" + b[2] + ","
                + b[3] + ", overlay removed; true "
                + "circular WM frame unsupported) mode="
                + mode + " resize=" + resize;
    }

    public static ActivityOptions launchBoundsOptions(
            Rect bounds) {
        ActivityOptions opts =
                ActivityOptions.makeBasic();
        try {
            if (bounds != null) {
                opts.setLaunchBounds(bounds);
            }
        } catch (Throwable ignored) {
        }
        return opts;
    }

    // ---- governed shell window commands ----

    /**
     * Strict allowlist for helper shell road. Only
     * these exact forms; no shell metacharacters.
     * Pure, harness-tested. Used by
     * ExternalProviders.validShellContentCommand so
     * the helper (shell uid) accepts them.
     */
    public static boolean validWindowCommand(String cmd) {
        if (cmd == null) return false;
        String c = cmd.trim();
        if (c.length() > 300) return false;
        for (int i = 0; i < c.length(); i++) {
            char ch = c.charAt(i);
            if (";&|`$<>\\'\"(){}".indexOf(ch) >= 0
                    || ch == '\n' || ch == '\r') {
                return false;
            }
        }
        return c.matches("cmd activity list")
                || c.matches("cmd activity task list")
                || c.matches("cmd window displays")
                || c.matches("wm size")
                || c.matches("wm density")
                || c.matches("dumpsys window windows")
                || c.matches("dumpsys activity activities")
                || c.matches("cmd activity task resize"
                        + " [0-9]+ [0-9]+ [0-9]+"
                        + " [0-9]+ [0-9]+")
                || c.matches("cmd activity task move"
                        + " [0-9]+ [0-9]+ [0-9]+")
                || c.matches("cmd activity task"
                        + " set-windowing-mode"
                        + " [0-9]+ [0-9]+");
    }

    public static String listTasksCommand() {
        return "cmd activity task list";
    }

    public static String listWindowsCommand() {
        return "dumpsys window windows";
    }

    /** Resize task to bounds (freeform where allowed). */
    public static String resizeTaskCommand(int taskId,
            int left, int top, int right, int bottom) {
        return "cmd activity task resize " + taskId
                + " " + left + " " + top + " " + right
                + " " + bottom;
    }

    public static String moveTaskCommand(int taskId,
            int x, int y) {
        return "cmd activity task move " + taskId
                + " " + x + " " + y;
    }

    /** Windowing mode: 1 fullscreen, 5 freeform. */
    public static String windowingModeCommand(
            int taskId, int mode) {
        return "cmd activity task set-windowing-mode "
                + taskId + " " + mode;
    }

    /**
     * Run a governed window command via privileged
     * helper shell road; exact refusal reported.
     * Helper must be running (Deep view).
     */
    public static String runViaHelper(Context context,
                                      String command) {
        if (!validWindowCommand(command)) {
            return "refused: not an allowlisted window "
                    + "command: " + command;
        }
        try {
            if (!PrivilegedHelperClient.isRunning()) {
                PrivilegedHelperClient.start(context);
            }
            PrivilegedHelperClient.Result r =
                    PrivilegedHelperClient
                            .shellContent(command);
            return (r.ok ? "ok: " : "refused/failed: ")
                    + r.message;
        } catch (Throwable t) {
            return "refused/failed: "
                    + t.getClass().getSimpleName()
                    + ": " + t.getMessage()
                    + " (helper must be running; "
                    + "Deep view panel)";
        }
    }

    public static String explanation() {
        return "Own windows: LayoutParams/attributes "
                + "(size/position/gravity/dim/alpha) + "
                + "clipToOutline/ViewOutlineProvider for "
                + "oval/rounded shape. Overlay: same "
                + "params, shape visual only (mask hole), "
                + "touches pass all-or-nothing. Other "
                + "apps: no public reshape API; freeform "
                + "launch bounds are a request; shell "
                + "window commands via helper (cmd "
                + "activity task resize/move/"
                + "set-windowing-mode, dumpsys window) "
                + "can resize/move tasks where freeform "
                + "allowed; accessibility reads bounds "
                + "only; SurfaceControl needs system "
                + "uid. True circle other-app window: "
                + "not possible — square freeform bounds "
                + "is the closest (mask overlay removed "
                + "in 3.188).";
    }
}
