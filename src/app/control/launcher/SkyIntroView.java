/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;

public class SkyIntroView extends View {
    private static final long BODY_MS = 1000;
    private static final long FADE_MS = 200;
    private static final long FRAME_MS = 33;
    private static final long GRASS_MS = 400;
    private static final long MOUNTAIN_MS = 400;
    private long bodyMs;
    private float cycleElapsedMins;
    private float cycleStartMins;
    private final Handler handler;
    private final SkyCycle.Intro intro;
    private Runnable onDone;
    private boolean playing;
    private long startUptime;
    private final Runnable ticker;
    private long totalMs;

    public SkyIntroView(Context context) {
        super(context);
        this.intro = new SkyCycle.Intro();
        this.handler = new Handler(Looper.getMainLooper());
        this.ticker = new Runnable() { // from class: app.control.launcher.SkyIntroView.1
            @Override // java.lang.Runnable
            public void run() {
                if (SkyIntroView.this.playing) {
                    SkyIntroView.this.invalidate();
                    if (SystemClock.uptimeMillis() - SkyIntroView.this.startUptime >= SkyIntroView.this.totalMs) {
                        SkyIntroView.this.finish();
                    } else {
                        SkyIntroView.this.handler.postDelayed(this, SkyIntroView.FRAME_MS);
                    }
                }
            }
        };
        setVisibility(8);
    }

    public boolean isPlaying() {
        return this.playing;
    }

    public static String mode(Context context) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_INTRO_ANIM_MODE, "unlock");
            if (!"boot".equals(string) && !"off".equals(string) && !"unlock".equals(string)) {
                string = "unlock";
            }
            if ("boot".equals(string) && !Prefs.get(context).getBoolean(Prefs.KEY_INTRO_MODE_EXPLICIT, false)) {
                Prefs.get(context).edit().putString(Prefs.KEY_INTRO_ANIM_MODE, "unlock").apply();
                recordOutcome(context, "mode reset: Boot only was never chosen, now Every unlock");
                return "unlock";
            }
            return string;
        } catch (Throwable th) {
            return "unlock";
        }
    }

    public static boolean eligible(Context context) {
        return eligibleReason(context) == null;
    }

    public static String eligibleReason(Context context) {
        try {
            if ("off".equals(mode(context))) {
                return "animation set to Off — tap the mode button above to change it";
            }
            if (!Backgrounds.TYPE_SKY.equals(Backgrounds.effectiveType(context))) {
                return "backdrop is not the Sun & moon cycle — turn it on above";
            }
            if (Prefs.get(context).getBoolean(Prefs.KEY_APP_LOCKED, false)) {
                return "app lock is on — unlock Control first";
            }
            if (PowerSaver.isActive(context)) {
                return "power saver is on — turn it off in Settings → Power saver";
            }
            return null;
        } catch (Throwable th) {
            return "check failed: " + String.valueOf(th);
        }
    }

    public static void recordOutcome(Context context, String str) {
        try {
            Prefs.get(context).edit().putString(Prefs.KEY_INTRO_LAST_OUTCOME, str + StringUtils.SPACE + new SimpleDateFormat("HH:mm", Locale.US).format(new Date())).apply();
        } catch (Throwable th) {
        }
    }

    public static String lastOutcome(Context context) {
        try {
            return Prefs.get(context).getString(Prefs.KEY_INTRO_LAST_OUTCOME, "");
        } catch (Throwable th) {
            return "";
        }
    }

    public static String animationScaleState(Context context) {
        try {
            float f = Settings.Global.getFloat(context.getContentResolver(), "window_animation_scale", 1.0f);
            float f2 = Settings.Global.getFloat(context.getContentResolver(), "transition_animation_scale", 1.0f);
            float f3 = Settings.Global.getFloat(context.getContentResolver(), "animator_duration_scale", 1.0f);
            String str = "Animation scales: window " + f + ", transition " + f2 + ", animator " + f3;
            if (f <= SkyCycle.ICE_SOLID_C && f2 <= SkyCycle.ICE_SOLID_C && f3 <= SkyCycle.ICE_SOLID_C) {
                return str + " — system animations are OFF (power saver, Remove animations, or Developer options can do this). The unlock animation still plays; Restore animations turns the rest back on.";
            }
            if (f > SkyCycle.ICE_SOLID_C && f2 > SkyCycle.ICE_SOLID_C && f3 > SkyCycle.ICE_SOLID_C) {
                return str + " — animations on.";
            }
            return str + " — some animations are off.";
        } catch (Throwable th) {
            return "Animation scales: unreadable (" + String.valueOf(th) + ")";
        }
    }

    public static void restoreAnimations(Context context, final Consumer<String> consumer) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.SkyIntroView$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SkyIntroView.lambda$restoreAnimations$1(applicationContext, consumer);
            }
        }, "restore-animations").start();
    }

    static /* synthetic */ void lambda$restoreAnimations$1(Context context, final Consumer consumer) {
        String str;
        try {
            String[] strArr = {"window_animation_scale", "transition_animation_scale", "animator_duration_scale"};
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 3; i++) {
                String str2 = strArr[i];
                ShellBridgeClient.Response response = BridgeControl.settingPut(context, BridgeControl.ORIGIN_UI, "global", str2, "1");
                sb.append(str2).append("=").append(Settings.Global.getFloat(context.getContentResolver(), str2, -1.0f)).append(StringUtils.SPACE);
                if (response == null || !response.ok) {
                    sb.append("(write refused) ");
                }
                Prefs.get(context).edit().remove("saver_prev_" + str2).apply();
            }
            str = "Restore animations: " + sb.toString().trim();
        } catch (Throwable th) {
            str = "Restore animations failed: " + String.valueOf(th);
        }
        final String strResult = str; // M2: capture copy (blank final was assigned in try and catch)
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: app.control.launcher.SkyIntroView$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                consumer.accept(strResult);
            }
        });
    }

    public static void noteLocked(Context context) {
        try {
            Prefs.get(context).edit().putLong(Prefs.KEY_INTRO_LOCKED_AT, System.currentTimeMillis()).apply();
            recordOutcome(context, "locked, waiting for unlock");
        } catch (Throwable th) {
        }
    }

    public static void noteUnlocked(Context context, String str) {
        try {
            long j = Prefs.get(context).getLong(Prefs.KEY_INTRO_LOCKED_AT, 0L);
            long j2 = Prefs.get(context).getLong(Prefs.KEY_INTRO_DONE_FOR_LOCK, 0L);
            if (j <= 0 || j2 < j) {
                Prefs.get(context).edit().putLong(Prefs.KEY_INTRO_PENDING_AT, System.currentTimeMillis()).apply();
                recordOutcome(context, "unlock seen (" + str + "), waiting for Home");
            }
        } catch (Throwable th) {
        }
    }

    public static boolean lockCyclePending(Context context) {
        try {
            long j = Prefs.get(context).getLong(Prefs.KEY_INTRO_LOCKED_AT, 0L);
            return j > 0 && Prefs.get(context).getLong(Prefs.KEY_INTRO_DONE_FOR_LOCK, 0L) < j;
        } catch (Throwable th) {
            return false;
        }
    }

    public static void markCycleDone(Context context) {
        try {
            Prefs.get(context).edit().putLong(Prefs.KEY_INTRO_DONE_FOR_LOCK, Prefs.get(context).getLong(Prefs.KEY_INTRO_LOCKED_AT, 0L)).remove(Prefs.KEY_INTRO_PENDING_AT).apply();
        } catch (Throwable th) {
        }
    }

    public long elapsedMs() {
        if (this.playing) {
            return SystemClock.uptimeMillis() - this.startUptime;
        }
        return -1L;
    }

    public void play(Runnable runnable) {
        float f;
        if (this.playing) {
            return;
        }
        Calendar calendar = Calendar.getInstance();
        float f2 = (calendar.get(11) * 60.0f) + calendar.get(12) + (calendar.get(13) / 60.0f);
        boolean z = f2 >= 360.0f && f2 < 1080.0f;
        this.cycleStartMins = z ? 360.0f : 1080.0f;
        if (z) {
            f = f2 - 360.0f;
        } else {
            f = (((f2 - 1080.0f) % 1440.0f) + 1440.0f) % 1440.0f;
        }
        this.cycleElapsedMins = f;
        this.bodyMs = 1000L;
        this.totalMs = this.bodyMs + 400 + 400 + FADE_MS;
        this.onDone = runnable;
        this.playing = true;
        this.startUptime = SystemClock.uptimeMillis();
        setAlpha(1.0f);
        setVisibility(0);
        this.handler.removeCallbacks(this.ticker);
        this.handler.post(this.ticker);
        invalidate();
    }

    public void finish() {
        if (this.playing) {
            this.playing = false;
            this.handler.removeCallbacks(this.ticker);
            setVisibility(8);
            setAlpha(1.0f);
            Runnable runnable = this.onDone;
            this.onDone = null;
            if (runnable != null) {
                runnable.run();
            }
        }
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (this.playing && motionEvent.getActionMasked() == 0) {
            finish();
            return true;
        }
        return this.playing;
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        if (this.playing) {
            finish();
        }
        super.onDetachedFromWindow();
    }

    private static float easeOutCubic(float f) {
        float f2 = 1.0f - f;
        return 1.0f - ((f2 * f2) * f2);
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        if (this.playing) {
            int width = getWidth();
            int height = getHeight();
            if (width != 0 && height != 0) {
                long jUptimeMillis = SystemClock.uptimeMillis() - this.startUptime;
                if (jUptimeMillis < 400) {
                    this.intro.mountainT = easeOutCubic(jUptimeMillis / 400.0f);
                    this.intro.simMins = this.cycleStartMins;
                    this.intro.grassT = SkyCycle.ICE_SOLID_C;
                } else {
                    if (jUptimeMillis < this.bodyMs + 400) {
                        this.intro.mountainT = 1.0f;
                        this.intro.simMins = this.cycleStartMins + (this.cycleElapsedMins * (this.bodyMs != 0 ? (jUptimeMillis - 400) / this.bodyMs : 1.0f));
                        this.intro.grassT = SkyCycle.ICE_SOLID_C;
                    } else if (jUptimeMillis < this.bodyMs + 400 + 400) {
                        this.intro.mountainT = 1.0f;
                        this.intro.simMins = this.cycleStartMins + this.cycleElapsedMins;
                        this.intro.grassT = easeOutCubic(((jUptimeMillis - 400) - this.bodyMs) / 400.0f);
                    } else {
                        this.intro.mountainT = 1.0f;
                        this.intro.simMins = this.cycleStartMins + this.cycleElapsedMins;
                        this.intro.grassT = 1.0f;
                        setAlpha(Math.max(SkyCycle.ICE_SOLID_C, 1.0f - ((((jUptimeMillis - 400) - this.bodyMs) - 400) / 200.0f)));
                    }
                }
                Context context = getContext();
                try {
                    MessageLogs.previewHidden = Prefs.get(context).getBoolean(Prefs.KEY_APP_LOCKED, false);
                    SkyCycle.draw(canvas, width, height, System.currentTimeMillis(), SkyWeather.current(context), jUptimeMillis, false, true, SignalGrass.currentScale(), this.intro, Backgrounds.tempMountainsEnabled(context), SkyLandmark.currentId(context));
                    HomeScene280.foregroundDraw(this, canvas); // 3.323 parity hook
                } catch (Throwable th) {
                    finish();
                }
            }
        }
    }
}
