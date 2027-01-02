package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

/**
 * 3.383 popup, 3.384 (Tim): just a bigger
 * circle over other apps whenever someone
 * talks on a subscribed walkie channel:
 * channel number and sender name inside, live
 * rainbow spectrum behind them (low red,
 * highest purple). Tap opens walkie on that
 * channel, swipe or X dismisses, bell mutes
 * this transmission only, auto-hide ~2.5s
 * after the spurt ends (7s after the last
 * chunk if no end arrives).
 *
 * Module walkie_talk_popup default ON; off,
 * muted channel, or that channel already
 * visible in the ring: no popup (talking
 * notification + puck waveform still work).
 * Needs "display over other apps"; without it
 * the popup stays off and the notification is
 * the fallback, named once in the log.
 */
public final class WalkiePopup383 {

    public static final String MARKER =
            "walkie-talk-popup-3.383";
    public static final String MARKER384 =
            "walkie-popup-circle-spectrum-3.384";
    private static final Handler MAIN =
            new Handler(Looper.getMainLooper());
    private static View view;
    private static WindowManager wm;
    private static int slot;
    private static String sender = "";
    private static String label = "";
    private static boolean priv;
    private static long lastChunkAt;
    private static long endedAt;
    private static boolean loggedNoOverlay;

    private WalkiePopup383() {}

    public static boolean moduleOn(Context ctx) {
        try {
            return ctx != null && Modules.isEnabled(
                    ctx, Modules.WALKIE_TALK_POPUP);
        } catch (Throwable t) {
            return false;
        }
    }

    /** A subscribed-channel chunk arrived. */
    public static void talking(final Context ctx,
            final int ch, final String chLabel,
            final String who, final boolean isPriv) {
        if (ctx == null || ch < 1 || ch > 50
                || !moduleOn(ctx)
                || WalkieChannel381.isMuted(ctx, ch)
                || MessageNotifier
                        .isWalkieChannelVisible(ch)) {
            return;
        }
        final Context app =
                ctx.getApplicationContext();
        MAIN.post(new Runnable() {
            @Override public void run() {
                slot = ch;
                label = chLabel == null ? ""
                        : chLabel;
                sender = who == null ? "" : who;
                priv = isPriv;
                lastChunkAt =
                        System.currentTimeMillis();
                endedAt = 0L;
                showLocked(app);
            }
        });
    }

    public static void ended(final int ch) {
        MAIN.post(new Runnable() {
            @Override public void run() {
                if (ch == slot && view != null) {
                    endedAt =
                            System.currentTimeMillis();
                }
            }
        });
    }

    public static void dismiss() {
        MAIN.post(new Runnable() {
            @Override public void run() {
                hideLocked();
            }
        });
    }

    private static void showLocked(Context app) {
        if (view != null) {
            view.invalidate();
            return;
        }
        if (Build.VERSION.SDK_INT >= 23
                && !Settings.canDrawOverlays(app)) {
            if (!loggedNoOverlay) {
                loggedNoOverlay = true;
                try {
                    OwnLog.log(app, "walkie", MARKER
                            + " no overlay permission,"
                            + " notification fallback");
                } catch (Throwable ignored) {
                }
            }
            return;
        }
        try {
            wm = (WindowManager) app.getSystemService(
                    Context.WINDOW_SERVICE);
            if (wm == null) return;
            final PopupView v = new PopupView(app);
            WindowManager.LayoutParams lp =
                    new WindowManager.LayoutParams(
                            Ui.dp(app, 236f),
                            Ui.dp(app, 236f),
                            Build.VERSION.SDK_INT >= 26
                                    ? WindowManager
                                            .LayoutParams
                                            .TYPE_APPLICATION_OVERLAY
                                    : WindowManager
                                            .LayoutParams
                                            .TYPE_PHONE,
                            WindowManager.LayoutParams
                                    .FLAG_NOT_FOCUSABLE
                                    | WindowManager
                                            .LayoutParams
                                            .FLAG_LAYOUT_IN_SCREEN,
                            PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP
                    | Gravity.CENTER_HORIZONTAL;
            lp.y = Ui.dp(app, 36f);
            wm.addView(v, lp);
            view = v;
            MAIN.postDelayed(tick, 50L);
        } catch (Throwable t) {
            view = null;
        }
    }

    private static final Runnable tick =
            new Runnable() {
        @Override public void run() {
            if (view == null) return;
            long now = System.currentTimeMillis();
            boolean done = endedAt != 0L
                    ? now - endedAt > 2500L
                    : now - lastChunkAt > 7000L;
            if (done) {
                hideLocked();
                return;
            }
            view.invalidate();
            MAIN.postDelayed(this, 50L);
        }
    };

    private static void hideLocked() {
        MAIN.removeCallbacks(tick);
        if (view != null && wm != null) {
            try {
                wm.removeView(view);
            } catch (Throwable ignored) {
            }
        }
        view = null;
        endedAt = 0L;
    }

    private static final class PopupView
            extends View {
        private final Paint fill = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private float downX;
        private float downY;

        PopupView(Context c) {
            super(c);
        }

        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            float w = getWidth();
            float h = getHeight();
            float cx = w / 2f;
            float cy = h / 2f;
            float rad = Math.min(w, h) / 2f
                    - Ui.dp(c, 4f);
            // Just the big circle: spectrum
            // behind number + sender name.
            RectF ir = new RectF(cx - rad, cy - rad,
                    cx + rad, cy + rad);
            WalkieWave383.drawIcon(cv, ir, fill,
                    stroke, text, slot, priv);
            String who = sender.isEmpty()
                    ? "Someone" : sender;
            if (LiveAudio379.mutedCurrent()) {
                who = who + " (muted)";
            }
            text.setTextAlign(Paint.Align.CENTER);
            text.setFakeBoldText(true);
            text.setTextSize(Ui.dp(c, 19f));
            String shown = ellipsize(who, text,
                    rad * 1.45f);
            float ny = cy + rad * 0.52f;
            text.setColor(0xFF000000);
            text.setAlpha(200);
            float halo = Ui.dp(c, 1.6f);
            cv.drawText(shown, cx - halo, ny, text);
            cv.drawText(shown, cx + halo, ny, text);
            cv.drawText(shown, cx, ny - halo, text);
            cv.drawText(shown, cx, ny + halo, text);
            text.setColor(0xFFFFFFFF);
            text.setAlpha(255);
            cv.drawText(shown, cx, ny, text);
            text.setFakeBoldText(false);
            if (priv) {
                text.setTextSize(Ui.dp(c, 12f));
                text.setColor(0xFFD1C4E9);
                cv.drawText("Private", cx,
                        cy + rad * 0.70f, text);
            }
            // Small mute + dismiss targets on
            // the lower rim of the circle.
            text.setTextSize(Ui.dp(c, 20f));
            text.setColor(0xFFFFCC80);
            cv.drawText("\uD83D\uDD15",
                    cx - rad * 0.62f,
                    cy + rad * 0.80f, text);
            text.setColor(0xFFFFFFFF);
            cv.drawText("\u2715",
                    cx + rad * 0.62f,
                    cy + rad * 0.80f, text);
        }

        private String ellipsize(String s, Paint p,
                float max) {
            if (p.measureText(s) <= max) return s;
            while (s.length() > 3
                    && p.measureText(s + "…") > max) {
                s = s.substring(0, s.length() - 1);
            }
            return s + "…";
        }

        @Override public boolean onTouchEvent(
                MotionEvent e) {
            Context c = getContext();
            if (e.getAction()
                    == MotionEvent.ACTION_DOWN) {
                downX = e.getX();
                downY = e.getY();
                return true;
            }
            if (e.getAction()
                    != MotionEvent.ACTION_UP) {
                return true;
            }
            float x = e.getX();
            float y = e.getY();
            if (Math.abs(x - downX) > Ui.dp(c, 24f)
                    || Math.abs(y - downY)
                            > Ui.dp(c, 24f)) {
                hideLocked(); // swipe dismisses
                return true;
            }
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float rad = Math.min(getWidth(),
                    getHeight()) / 2f
                    - Ui.dp(c, 4f);
            float bellX = cx - rad * 0.62f;
            float bellY = cy + rad * 0.72f;
            float xX = cx + rad * 0.62f;
            float hit = Ui.dp(c, 30f);
            if (Math.hypot(x - xX, y - bellY)
                    < hit) {
                hideLocked();
                return true;
            }
            if (Math.hypot(x - bellX, y - bellY)
                    < hit) {
                // Bell mutes this transmission
                // only; channel mute lives in the
                // channel submenu. Next
                // transmission plays normally.
                LiveAudio379.muteCurrentSpurt(c);
                Toast.makeText(c,
                        "Muted this transmission"
                                + " — next one plays",
                        Toast.LENGTH_SHORT).show();
                invalidate();
                return true;
            }
            int ch = slot;
            hideLocked();
            try {
                Intent i = new Intent(c,
                        MainActivity.class);
                i.setFlags(805306368);
                i.putExtra(
                        MainActivity.EXTRA_TUNE_CHANNEL,
                        ch);
                c.startActivity(i);
            } catch (Throwable ignored) {
            }
            return true;
        }
    }
}
