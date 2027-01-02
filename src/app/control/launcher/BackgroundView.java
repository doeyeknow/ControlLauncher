/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import java.util.Objects;

public class BackgroundView extends View {
    private static final long BURST_FRAME_MS = 50;
    private static final long FRAME_MS = 100;
    private static volatile long lastUnlockPollAtMs;
    private static volatile String lastUnlockPollReason = "never";
    private static volatile BackgroundView liveInstance;
    private long animElapsedMs;
    private boolean animRunning;
    private final BroadcastReceiver batteryReceiver;
    private boolean batteryReceiverRegistered;
    private long budgetDeadlineUptime;
    private boolean covered;
    private int frameCount;
    private final Runnable frameTicker;
    private long lastFrameUptime;
    private String loadedFor;
    private final Paint paint;
    private Bitmap photo;
    private boolean polledThisUnlock;
    private boolean receiverRegistered;
    private boolean sceneVisible;
    private boolean screenOn;
    private final BroadcastReceiver screenReceiver;
    private final Handler skyTick;
    private UpdateManager.WhaleState whaleCache;
    private long whaleCacheAtMs;
    private boolean windowFocused;

    public static String pollLine() {
        if (lastUnlockPollAtMs <= 0) {
            return "scene data poll: not yet this process";
        }
        return "scene data poll: once per unlock, last " + Math.max(0L, (System.currentTimeMillis() - lastUnlockPollAtMs) / 1000) + "s ago (" + lastUnlockPollReason + "); no periodic polling; animation budget 10s default after unlock, then static; anim-resume-3.377 tap/return-home/unlock";
    }

    public int budgetSeconds() {
        try {
            return Prefs.get(getContext()).getInt(Prefs.KEY_SKY_ANIM_BUDGET_SEC, 10);
        } catch (Throwable th) {
            return 10;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startBudget() {
        int iBudgetSeconds = budgetSeconds();
        this.budgetDeadlineUptime = iBudgetSeconds <= 0 ? Long.MAX_VALUE : SystemClock.uptimeMillis() + (((long) iBudgetSeconds) * 1000);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean budgetLeft() {
        return SystemClock.uptimeMillis() < this.budgetDeadlineUptime;
    }

    private UpdateManager.WhaleState whaleState() {
        long jUptimeMillis = SystemClock.uptimeMillis();
        if (this.whaleCache == null || jUptimeMillis - this.whaleCacheAtMs > 250) {
            this.whaleCacheAtMs = jUptimeMillis;
            try {
                this.whaleCache = UpdateManager.whaleState(getContext());
            } catch (Throwable th) {
                this.whaleCache = null;
            }
        }
        return this.whaleCache;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean chargingPulse() {
        return SceneStats.batteryCharging();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean whaleActive() {
        UpdateManager.WhaleState whaleState = whaleState();
        return (whaleState == null || whaleState.mode == 0) ? false : true;
    }

    // 3.366 (Tim): scene animation not
    // playing on unlock. Every wake road
    // (screen on, user present, resume
    // refresh, focus, visibility, attach)
    // funnels here: clear stale covered/
    // focus flags, restart budget, poll
    // weather, restart loop, and retry
    // after focus/visibility settle.
    public void wake366(String reason) {
        this.screenOn = true;
        this.covered = false;
        if (!isKeyguardLocked()) {
            this.windowFocused = true;
        }
        startBudget();
        if (!isKeyguardLocked()) {
            if ("unlock".equals(reason)) {
                this.polledThisUnlock = false;
            }
            pollOnce(reason);
        }
        updateAnimLoop();
        invalidate();
        postDelayed(new Runnable() {
            @Override public void run() {
                if (deviceInteractive()
                        && !isKeyguardLocked()) {
                    BackgroundView.this
                            .windowFocused = true;
                    BackgroundView.this
                            .covered = false;
                    BackgroundView.this
                            .startBudget();
                    BackgroundView.this
                            .updateAnimLoop();
                    BackgroundView.this
                            .invalidate();
                }
            }
        }, 350L);
        postDelayed(new Runnable() {
            @Override public void run() {
                if (deviceInteractive()
                        && !isKeyguardLocked()
                        && !BackgroundView.this
                                .animRunning) {
                    BackgroundView.this
                            .windowFocused = true;
                    BackgroundView.this
                            .covered = false;
                    BackgroundView.this
                            .startBudget();
                    BackgroundView.this
                            .updateAnimLoop();
                    BackgroundView.this
                            .invalidate();
                }
            }
        }, 1200L);
    }

    // 3.377 (Tim): animations resume on
    // homescreen tap, return home, and
    // unlocking. One road clears stale
    // covered/focus/screen flags, restarts
    // the budget, restarts the loop, and
    // retries after focus settles.
    // Marker anim-resume-3.377.
    public void resume377(String reason) {
        this.screenOn = deviceInteractive();
        this.covered = false;
        if (!isKeyguardLocked()) {
            this.windowFocused = true;
        }
        startBudget();
        updateAnimLoop();
        invalidate();
        postDelayed(new Runnable() {
            @Override public void run() {
                if (deviceInteractive()
                        && !isKeyguardLocked()) {
                    BackgroundView.this
                            .windowFocused = true;
                    BackgroundView.this
                            .covered = false;
                    BackgroundView.this
                            .startBudget();
                    BackgroundView.this
                            .updateAnimLoop();
                    BackgroundView.this
                            .invalidate();
                }
            }
        }, 350L);
    }

    public static void notifyResumeHome377() {
        final BackgroundView bv = liveInstance;
        if (bv != null) {
            bv.post(new Runnable() {
                @Override public void run() {
                    bv.sceneVisible = true;
                    bv.resume377("return home");
                }
            });
        }
    }

    public void sceneVisible377() {
        this.sceneVisible = true;
    }

    public void noteInteraction() {
        resume377("tap");
    }

    public static void notifyInteraction() {
        final BackgroundView backgroundView = liveInstance;
        if (backgroundView != null) {
            Objects.requireNonNull(backgroundView);
            backgroundView.post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    backgroundView.noteInteraction();
                }
            });
        }
    }

    public void refreshStats() {
        if (isSky()) {
            SignalGrass.pollOnce(getContext());
            SceneStats.pollOnce(getContext());
            OpenWifi.pollOnce(getContext(), new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    BackgroundView.this.lambda$refreshStats$1();
                }
            });
            SkyWeather.forceRefresh(getContext(), new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    BackgroundView.this.lambda$refreshStats$3();
                }
            });
            SkyLandmark.pollOnUnlock(getContext(), new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    BackgroundView.this.lambda$refreshStats$5();
                }
            });
            startBudget();
            updateAnimLoop();
            invalidate();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshStats$0() {
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshStats$1() {
        post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$refreshStats$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshStats$2() {
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshStats$3() {
        post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$refreshStats$2();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshStats$4() {
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshStats$5() {
        post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$refreshStats$4();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isKeyguardLocked() {
        try {
            KeyguardManager keyguardManager = (KeyguardManager) getContext().getSystemService("keyguard");
            return keyguardManager != null && keyguardManager.isKeyguardLocked();
        } catch (Throwable th) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean deviceInteractive() {
        try {
            PowerManager powerManager = (PowerManager) getContext().getSystemService("power");
            return powerManager == null || powerManager.isInteractive();
        } catch (Throwable th) {
            return this.screenOn;
        }
    }

    public void pollOnce(String str) {
        if (!isSky() || this.polledThisUnlock) {
            return;
        }
        this.polledThisUnlock = true;
        lastUnlockPollAtMs = System.currentTimeMillis();
        lastUnlockPollReason = str;
        SignalGrass.pollOnce(getContext());
        SceneStats.pollOnce(getContext());
        OpenWifi.pollOnce(getContext(), new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$pollOnce$7();
            }
        });
        SkyWeather.pollOnUnlock(getContext(), new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$pollOnce$9();
            }
        });
        SkyLandmark.pollOnUnlock(getContext(), new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$pollOnce$11();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollOnce$6() {
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollOnce$7() {
        post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$pollOnce$6();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollOnce$8() {
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollOnce$9() {
        post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$pollOnce$8();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollOnce$10() {
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollOnce$11() {
        post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                BackgroundView.this.lambda$pollOnce$10();
            }
        });
    }

    public BackgroundView(Context context) {
        super(context);
        this.paint = new Paint();
        this.loadedFor = "";
        this.skyTick = new Handler();
        this.screenOn = true;
        this.screenReceiver = new BroadcastReceiver() { // from class: app.control.launcher.BackgroundView.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent == null ? null : intent.getAction();
                if ("android.intent.action.SCREEN_OFF".equals(action)) {
                    BackgroundView.this.screenOn = false;
                    BackgroundView.this.polledThisUnlock = false;
                    BackgroundView.this.animRunning = false;
                    BackgroundView.this.skyTick.removeCallbacks(BackgroundView.this.frameTicker);
                    return;
                }
                if ("android.intent.action.SCREEN_ON".equals(action)) {
                    BackgroundView.this.wake366(
                            "screen on");
                    return;
                }
                if ("android.intent.action.USER_PRESENT".equals(action)) {
                    BackgroundView.this.wake366(
                            "unlock");
                }
            }
        };
        this.batteryReceiver = new BroadcastReceiver() { // from class: app.control.launcher.BackgroundView.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                if (SceneStats.updateBattery(intent)) {
                    BackgroundView.this.startBudget();
                    BackgroundView.this.updateAnimLoop();
                    if (BackgroundView.this.screenOn && BackgroundView.this.sceneVisible && BackgroundView.this.isShown()) {
                        BackgroundView.this.invalidate();
                    }
                }
            }
        };
        this.windowFocused = true;
        this.sceneVisible = true;
        this.frameTicker = new Runnable() { // from class: app.control.launcher.BackgroundView.3
            @Override // java.lang.Runnable
            public void run() {
                if (BackgroundView.this.animRunning) {
                    long jUptimeMillis = SystemClock.uptimeMillis();
                    long j = jUptimeMillis - BackgroundView.this.lastFrameUptime;
                    BackgroundView.this.lastFrameUptime = jUptimeMillis;
                    if (BackgroundView.this.covered || BackgroundView.this.ringOpen() || !BackgroundView.this.screenOn || !BackgroundView.this.deviceInteractive()) {
                        BackgroundView.this.animRunning = false;
                        return;
                    }
                    if (!BackgroundView.this.budgetLeft() && !BackgroundView.this.whaleActive() && !BackgroundView.this.chargingPulse()) {
                        BackgroundView.this.animRunning = false;
                        BackgroundView.this.invalidate();
                        return;
                    }
                    BackgroundView.this.animElapsedMs += Math.max(0L, Math.min(j, 250L));
                    BackgroundView backgroundView = BackgroundView.this;
                    int i = backgroundView.frameCount + 1;
                    backgroundView.frameCount = i;
                    if (i % 10 == 0 || BackgroundView.this.getHeight() == 0) {
                        BackgroundView.this.invalidate();
                    } else {
                        BackgroundView.this.invalidate(0, (int) (BackgroundView.this.getHeight() * 0.35f), BackgroundView.this.getWidth(), BackgroundView.this.getHeight());
                    }
                    if (BackgroundView.this.frameCount % 10 == 0 && !BackgroundView.this.shouldAnimate()) {
                        BackgroundView.this.animRunning = false;
                        BackgroundView.this.invalidate();
                    } else {
                        BackgroundView.this.skyTick.postDelayed(this, SkyCycle.wildlifeActive(BackgroundView.this.animElapsedMs) ? BackgroundView.BURST_FRAME_MS : BackgroundView.FRAME_MS);
                    }
                }
            }
        };
    }

    private boolean isSky() {
        return Backgrounds.TYPE_SKY.equals(Backgrounds.effectiveType(getContext()));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean ringOpen() {
        try {
            return CircleMenuView.shared(getContext()).isOpen();
        } catch (Throwable th) {
            return false;
        }
    }

    public void setCovered(boolean z) {
        if (this.covered == z) {
            return;
        }
        this.covered = z;
        if (!z) {
            startBudget();
        }
        updateAnimLoop();
        if (!z) {
            invalidate();
        }
    }

    private boolean motionAllowed() {
        try {
            if (PowerSaver.isActive(getContext())) {
                return false;
            }
            // 3.377: low battery (Tim at 14%)
            // and animator-duration scale no
            // longer freeze the scene -- the
            // frame clock is not a value
            // animator. Power saver still
            // stops it, as the settings say.
            return true;
        } catch (Throwable th) {
            return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean shouldAnimate() {
        return isSky() && this.sceneVisible && !this.covered && this.screenOn && deviceInteractive() && !ringOpen() && (budgetLeft() || whaleActive() || chargingPulse()) && isAttachedToWindow() && isShown() && getWindowVisibility() == 0 && this.windowFocused && motionAllowed();
    }

    public static void notifyRingClosed() {
        final BackgroundView backgroundView = liveInstance;
        if (backgroundView != null) {
            backgroundView.post(new Runnable() { // from class: app.control.launcher.BackgroundView$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    BackgroundView.lambda$notifyRingClosed$12(backgroundView);
                }
            });
        }
    }

    static /* synthetic */ void lambda$notifyRingClosed$12(BackgroundView backgroundView) {
        backgroundView.sceneVisible = true;
        backgroundView.resume377("ring closed");
    }

    public void setSceneVisible(boolean z) {
        boolean was377 = this.sceneVisible;
        this.sceneVisible = z;
        if (z && !was377) {
            resume377("scene visible");
            return;
        }
        updateAnimLoop();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAnimLoop() {
        if (shouldAnimate()) {
            if (!this.animRunning) {
                this.animRunning = true;
                this.frameCount = 0;
                this.lastFrameUptime = SystemClock.uptimeMillis();
                this.skyTick.removeCallbacks(this.frameTicker);
                this.skyTick.post(this.frameTicker);
                return;
            }
            return;
        }
        if (this.animRunning) {
            this.animRunning = false;
            this.skyTick.removeCallbacks(this.frameTicker);
        }
    }

    @Override // android.view.View
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        HomeScene280.registerSceneView292(this);
        liveInstance = this;
        this.screenOn = deviceInteractive();
        startBudget();
        if (!this.receiverRegistered) {
            try {
                IntentFilter intentFilter = new IntentFilter();
                intentFilter.addAction("android.intent.action.SCREEN_OFF");
                intentFilter.addAction("android.intent.action.SCREEN_ON");
                intentFilter.addAction("android.intent.action.USER_PRESENT");
                getContext().registerReceiver(this.screenReceiver, intentFilter);
                this.receiverRegistered = true;
            } catch (Throwable th) {
            }
        }
        if (!this.batteryReceiverRegistered) {
            try {
                getContext().registerReceiver(this.batteryReceiver, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
                this.batteryReceiverRegistered = true;
            } catch (Throwable th2) {
            }
        }
        if (this.screenOn && !isKeyguardLocked()) {
            wake366("first show");
        } else {
            updateAnimLoop();
        }
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        if (liveInstance == this) {
            liveInstance = null;
        }
        if (this.receiverRegistered) {
            try {
                getContext().unregisterReceiver(this.screenReceiver);
            } catch (Throwable th) {
            }
            this.receiverRegistered = false;
        }
        if (this.batteryReceiverRegistered) {
            try {
                getContext().unregisterReceiver(this.batteryReceiver);
            } catch (Throwable th2) {
            }
            this.batteryReceiverRegistered = false;
        }
        this.animRunning = false;
        this.skyTick.removeCallbacks(this.frameTicker);
        super.onDetachedFromWindow();
    }

    @Override // android.view.View
    protected void onWindowVisibilityChanged(int i) {
        super.onWindowVisibilityChanged(i);
        if (i == 0 && deviceInteractive()
                && !isKeyguardLocked()) {
            wake366("window visible");
            return;
        }
        updateAnimLoop();
    }

    @Override // android.view.View
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        this.windowFocused = z;
        if (z) {
            wake366("window focus");
            return;
        }
        updateAnimLoop();
    }

    @Override // android.view.View
    protected void onVisibilityChanged(View view, int i) {
        super.onVisibilityChanged(view, i);
        updateAnimLoop();
    }

    public void refresh() {
        if (isSky()) {
            if (deviceInteractive() && !isKeyguardLocked()) {
                wake366("resume after unlock");
            }
            invalidate();
        }
        updateAnimLoop();
        String str = Backgrounds.type(getContext()) + "|" + Backgrounds.value(getContext()) + "|" + (Backgrounds.photoPresent(getContext()) ? Backgrounds.photoFile(getContext()).lastModified() : 0L);
        if (!str.equals(this.loadedFor)) {
            this.loadedFor = str;
            this.photo = null;
            if ("photo".equals(Backgrounds.effectiveType(getContext()))) {
                this.photo = Backgrounds.loadPhoto(getContext(), Math.max(1, getWidth()), Math.max(1, getHeight()));
            }
            invalidate();
        }
    }

    @Override // android.view.View
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        this.loadedFor = "";
        refresh();
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        Context context;
        int i;
        int i2;
        int i3;
        int i4;
        Context context2;
        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0) {
            HomeScene280.foregroundDraw(this, canvas);
            return;
        }
        Context context3 = getContext();
        String strEffectiveType = Backgrounds.effectiveType(context3);
        Shader shader = null;
        if (Backgrounds.TYPE_SKY.equals(strEffectiveType)) {
            try {
                MessageLogs.previewHidden = Prefs.get(context3).getBoolean(Prefs.KEY_APP_LOCKED, false);
                SkyWeather.Snapshot snapshotCurrent = SkyWeather.current(context3);
                float fCurrentScale = SignalGrass.currentScale();
                context = context3;
                i = height;
                i2 = width;
                try {
                    SkyCycle.draw(canvas, width, height, System.currentTimeMillis(), snapshotCurrent, this.animElapsedMs, Backgrounds.hourArcEnabled(context3), this.animRunning, fCurrentScale, null, Backgrounds.tempMountainsEnabled(context3), SkyLandmark.currentId(context3), SceneStats.resolve(context3, snapshotCurrent, fCurrentScale));
                    UpdateManager.WhaleState whaleState = whaleState();
                    if (whaleState != null) {
                        WhaleUpdateView.drawSceneWhale(canvas, i2, i, whaleState.mode, whaleState.progress, whaleState.label, Settings.Global.getFloat(context.getContentResolver(), "animator_duration_scale", 1.0f) <= SkyCycle.ICE_SOLID_C);
                    }
                    i3 = i2;
                    context2 = context;
                    i4 = i;
                    shader = null;
                } catch (Throwable th) {
                    shader = null;
                    this.paint.setShader(null);
                    this.paint.setColor(-14996918);
                    i3 = i2;
                    i4 = i;
                    canvas.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, i3, i4, this.paint);
                    context2 = context;
                }
            } catch (Throwable th2) {
                context = context3;
                i = height;
                i2 = width;
                context2 = context3; // M2: outer-catch road init for scrim tail
                i3 = width;
                i4 = height;
            }
        } else {
            i4 = height;
            i3 = width;
            if ("photo".equals(strEffectiveType)) {
                if (this.photo != null) {
                    context2 = context3;
                } else {
                    context2 = context3;
                    this.photo = Backgrounds.loadPhoto(context2, i3, i4);
                }
                if (this.photo == null) {
                    this.paint.setShader(null);
                    this.paint.setColor(Ui.BG);
                    canvas.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, i3, i4, this.paint);
                } else {
                    float f = i3;
                    float f2 = i4;
                    float fMax = Math.max(f / this.photo.getWidth(), f2 / this.photo.getHeight());
                    float width2 = this.photo.getWidth() * fMax;
                    float height2 = this.photo.getHeight() * fMax;
                    this.paint.setShader(null);
                    canvas.save();
                    canvas.translate((f - width2) / 2.0f, (f2 - height2) / 2.0f);
                    canvas.scale(fMax, fMax);
                    canvas.drawBitmap(this.photo, SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, this.paint);
                    canvas.restore();
                }
            } else {
                context2 = context3;
                if (Backgrounds.TYPE_GRADIENT.equals(strEffectiveType)) {
                    int[] iArrGradientColors = Backgrounds.gradientColors(Backgrounds.value(context2));
                    if (iArrGradientColors != null) {
                        this.paint.setShader(new LinearGradient(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, i4, iArrGradientColors[0], iArrGradientColors[1], Shader.TileMode.CLAMP));
                    } else {
                        this.paint.setShader(null);
                        this.paint.setColor(Ui.BG);
                    }
                    canvas.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, i3, i4, this.paint);
                    this.paint.setShader(null);
                } else {
                    this.paint.setShader(null);
                    this.paint.setColor(Backgrounds.colorOf(Backgrounds.value(context2), Ui.BG));
                    canvas.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, i3, i4, this.paint);
                }
            }
        }
        int iScrim = Backgrounds.scrim(context2);
        if (iScrim > 0) {
            this.paint.setShader(shader);
            this.paint.setColor(((int) ((iScrim * 255) / 100.0f)) << 24);
            canvas.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, i3, i4, this.paint);
        }
        HomeScene280.foregroundDraw(this, canvas);
    }
}
