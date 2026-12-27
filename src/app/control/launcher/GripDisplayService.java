/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

public class GripDisplayService extends Service {
    private static final long CALL_RECHECK_MS = 5000;
    private static final String CHANNEL_ID = "control-background";
    private static final int NOTIF_ID = 8807;
    private static final long RELEASE_GRACE_MS = 2500;
    private static final long WAKE_RING_SUPPRESS_MS = 2000;
    private static volatile String lastGripLine = "no grip event yet";
    private static volatile String lastSleepLine = "screen-off not attempted yet";
    private static volatile GripDisplayService live;
    public static volatile boolean quiesced;
    public static volatile boolean serviceAlive;
    private static volatile long suppressRingUntilMs;
    public static volatile long wakeLockHeldSinceMs;
    private View blankOverlay;
    private long blankTouchDownMs;
    private GripSensorRing.Controller controller;
    private Sensor displaySensor;
    private long gripWakeAtMs;
    private Boolean held;
    private boolean manualOffOverride;
    private long ourSleepAtMs;
    private PowerManager.WakeLock partialWakeLock;
    private boolean releasePending;
    private BroadcastReceiver screenReceiver;
    private boolean sleepInFlight;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable releaseSleep = new Runnable() { // from class: app.control.launcher.GripDisplayService$$ExternalSyntheticLambda6
        @Override // java.lang.Runnable
        public final void run() {
            GripDisplayService.this.sleepAfterRelease();
        }
    };

    public static boolean enabled(Context context) {
        try {
            return Prefs.get(context).getBoolean(Prefs.KEY_GRIP_DISPLAY_ON, false);
        } catch (Throwable th) {
            return false;
        }
    }

    public static void setEnabled(Context context, boolean z) {
        try {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_GRIP_DISPLAY_ON, z).apply();
        } catch (Throwable th) {
        }
        reconcile(context);
    }

    public static void reconcile(Context context) {
        if (context == null) {
            return;
        }
        Context applicationContext = context.getApplicationContext();
        Intent intent = new Intent(applicationContext, (Class<?>) GripDisplayService.class);
        if (enabled(applicationContext) && GripSensorRing.findDisplaySensor(applicationContext) != null) {
            try {
                applicationContext.startForegroundService(intent);
            } catch (Throwable th) {
            }
        } else {
            quiesced = false;
            try {
                applicationContext.stopService(intent);
            } catch (Throwable th2) {
            }
            SubscriptionService.reconcile(applicationContext);
            WakeService.reconcile(applicationContext);
        }
    }

    public static String stateLine(Context context) {
        String str;
        String str2;
        Sensor sensorFindDisplaySensor = GripSensorRing.findDisplaySensor(context);
        if (sensorFindDisplaySensor == null) {
            return "No grip sensor found on this device";
        }
        String name = sensorFindDisplaySensor.getName();
        if (!enabled(context)) {
            if (GripSensorRing.isWakeUpSensor(sensorFindDisplaySensor)) {
                str2 = " is a wake-up sensor";
            } else {
                str2 = " is not a wake-up sensor";
            }
            return "Off — " + name + str2;
        }
        if (!serviceAlive) {
            return "On — waiting for the grip display service to start\nLast: " + lastGripLine + StringUtils.LF + lastSleepLine;
        }
        if (GripSensorRing.isWakeUpSensor(sensorFindDisplaySensor)) {
            str = "On — release turns the screen fully off; wake-up grip sensor, no continuous wake lock";
        } else {
            str = "On — release turns the screen fully off; non-wake-up sensor, partial wake lock held while the display is off (uses battery)";
        }
        return str + "\nWhether wake asks for fingerprint follows Android's lock timeout setting, not Control.\nLast: " + lastGripLine + StringUtils.LF + lastSleepLine;
    }

    public static boolean shouldSuppressRingOpen() {
        return SystemClock.elapsedRealtime() < suppressRingUntilMs;
    }

    public static void noteUserInteraction() {
        final GripDisplayService gripDisplayService = live;
        if (gripDisplayService != null) {
            Handler handler = gripDisplayService.handler;
            Objects.requireNonNull(gripDisplayService);
            handler.post(new Runnable() { // from class: app.control.launcher.GripDisplayService$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    gripDisplayService.resetReleaseGrace();
                }
            });
        }
    }

    public static void noteExternalWake() {
        final GripDisplayService gripDisplayService = live;
        if (gripDisplayService != null) {
            gripDisplayService.handler.post(new Runnable() { // from class: app.control.launcher.GripDisplayService$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    GripDisplayService.lambda$noteExternalWake$0(gripDisplayService);
                }
            });
        }
    }

    static /* synthetic */ void lambda$noteExternalWake$0(GripDisplayService gripDisplayService) {
        gripDisplayService.handler.removeCallbacks(gripDisplayService.releaseSleep);
        gripDisplayService.releasePending = false;
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        live = this;
        serviceAlive = true;
        this.displaySensor = GripSensorRing.findDisplaySensor(this);
        startForeground(NOTIF_ID, buildNotification());
        this.controller = new GripSensorRing.Controller(this, new GripDisplayService$$ExternalSyntheticLambda1(this), new GripDisplayService$$ExternalSyntheticLambda2(this), new GripDisplayService$$ExternalSyntheticLambda3(this), true);
        registerScreenReceiver();
        if (!this.controller.start(false)) {
            stopSelf();
        } else {
            updatePartialWakeLock();
        }
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (!enabled(this) || GripSensorRing.findDisplaySensor(this) == null) {
            stopSelf();
            return 2;
        }
        if (this.controller == null) {
            this.controller = new GripSensorRing.Controller(this, new GripDisplayService$$ExternalSyntheticLambda1(this), new GripDisplayService$$ExternalSyntheticLambda2(this), new GripDisplayService$$ExternalSyntheticLambda3(this), true);
        }
        if (!this.controller.isRegistered() && !this.controller.start(false)) {
            lastGripLine = "grip listener refused to register " + clockNow();
            OwnLog.log(this, "Grip display", "Grip listener registration refused on restart");
        }
        updateNotification();
        updatePartialWakeLock();
        return 1;
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.handler.removeCallbacks(this.releaseSleep);
        removeBlankOverlay();
        if (this.controller != null) {
            this.controller.stop();
            this.controller = null;
        }
        if (this.screenReceiver != null) {
            try {
                unregisterReceiver(this.screenReceiver);
            } catch (Throwable th) {
            }
            this.screenReceiver = null;
        }
        releasePartialWakeLock();
        if (live == this) {
            live = null;
        }
        serviceAlive = false;
        boolean z = quiesced;
        quiesced = false;
        try {
            stopForeground(1);
        } catch (Throwable th2) {
        }
        super.onDestroy();
        if (z) {
            SubscriptionService.reconcile(this);
            WakeService.reconcile(this);
        }
    }

    private void registerScreenReceiver() {
        this.screenReceiver = new BroadcastReceiver() { // from class: app.control.launcher.GripDisplayService.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent == null ? null : intent.getAction();
                if ("android.intent.action.SCREEN_ON".equals(action)) {
                    GripDisplayService.this.onScreenOn();
                } else if ("android.intent.action.SCREEN_OFF".equals(action)) {
                    GripDisplayService.this.onScreenOff();
                } else if ("android.intent.action.USER_PRESENT".equals(action)) {
                    GripDisplayService.this.onUserPresent();
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        intentFilter.addAction("android.intent.action.USER_PRESENT");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.screenReceiver, intentFilter, 4);
        } else {
            registerReceiver(this.screenReceiver, intentFilter);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onInitialOrTransitionState(boolean z) {
        if (this.held == null) {
            this.held = Boolean.valueOf(z);
        }
    }

    private static String clockNow() {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onGrip() {
        this.held = true;
        lastGripLine = "gripped " + clockNow();
        OrientationDisplayService.noteExternalWake();
        this.handler.removeCallbacks(this.releaseSleep);
        this.releasePending = false;
        if (this.manualOffOverride) {
            lastSleepLine = "Wake skipped: power button turned the screen off while held";
            return;
        }
        removeBlankOverlay();
        if (!isInteractive()) {
            suppressRingUntilMs = SystemClock.elapsedRealtime() + 2000;
            this.gripWakeAtMs = SystemClock.elapsedRealtime();
            wakeDisplay();
        } else {
            resumeControl();
        }
        updatePartialWakeLock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onRelease() {
        this.held = false;
        this.manualOffOverride = false;
        lastGripLine = "released " + clockNow();
        if (!isInteractive()) {
            lastSleepLine = "Screen-off skipped: display already off";
            updatePartialWakeLock();
        } else {
            this.releasePending = true;
            lastSleepLine = "Released; screen off in 2s unless regripped";
            this.handler.removeCallbacks(this.releaseSleep);
            this.handler.postDelayed(this.releaseSleep, RELEASE_GRACE_MS);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetReleaseGrace() {
        if (!this.releasePending || Boolean.TRUE.equals(this.held) || !isInteractive()) {
            return;
        }
        this.handler.removeCallbacks(this.releaseSleep);
        this.handler.postDelayed(this.releaseSleep, RELEASE_GRACE_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sleepAfterRelease() {
        this.releasePending = false;
        if (Boolean.TRUE.equals(this.held) || !isInteractive() || this.sleepInFlight) {
            if (Boolean.TRUE.equals(this.held)) {
                lastSleepLine = "Screen-off skipped: still gripped";
            }
        } else {
            if (callActive()) {
                lastSleepLine = "Screen-off postponed: call active";
                this.releasePending = true;
                this.handler.postDelayed(this.releaseSleep, 5000L);
                return;
            }
            startDisplayOffKiosk();
        }
    }

    private void startDisplayOffKiosk() {
        if (!Prefs.get(this).getBoolean(Prefs.KEY_DISPLAY_OFF_KIOSK, true) || DisplayLockActivity.ACTIVE) {
            sleepDisplay();
            return;
        }
        quiesceControl();
        acquirePartialWakeLockIfNeeded();
        try {
            PowerSuspension.engage(this, PowerSuspension.REASON_GRIP);
        } catch (Throwable th) {
        }
        DisplayLockActivity.openFullscreen(this);
        lastSleepLine = "Display off in kiosk starting " + clockNow() + " (grip released)";
        OwnLog.log(this, "Grip display", "Grip released; starting display off in kiosk");
        this.handler.postDelayed(new Runnable() { // from class: app.control.launcher.GripDisplayService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                GripDisplayService.this.lambda$startDisplayOffKiosk$1();
            }
        }, 1500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startDisplayOffKiosk$1() {
        if (!DisplayLockActivity.ACTIVE && isInteractive() && !Boolean.TRUE.equals(this.held) && !this.sleepInFlight) {
            lastSleepLine = "Display-off launch blocked; falling back to direct screen off";
            OwnLog.log(this, "Grip display", "Display-off activity never became active; direct sleep fallback");
            sleepDisplay();
        } else if (DisplayLockActivity.ACTIVE) {
            lastSleepLine = "Display off in kiosk " + clockNow() + " (grip released)";
        }
        updatePartialWakeLock();
    }

    private void wakeDisplay() {
        try {
            PowerSuspension.release(this, PowerSuspension.REASON_GRIP);
        } catch (Throwable th) {
        }
        resumeControl();
        DisplayLockActivity.finishForGripWake();
        try {
            PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
            if (powerManager != null) {
                PowerManager.WakeLock wakeLockNewWakeLock = powerManager.newWakeLock(805306378, "control:grip-display-wake");
                wakeLockNewWakeLock.setReferenceCounted(false);
                wakeLockNewWakeLock.acquire(4000L);
            }
        } catch (Throwable th2) {
        }
        OwnLog.log(this, "Grip display", "Grip held; display enabled");
    }

    private void sleepDisplay() {
        this.sleepInFlight = true;
        this.ourSleepAtMs = SystemClock.elapsedRealtime();
        quiesceControl();
        acquirePartialWakeLockIfNeeded();
        new Thread(new Runnable() { // from class: app.control.launcher.GripDisplayService$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                GripDisplayService.this.lambda$sleepDisplay$3();
            }
        }, "grip-display-sleep").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    public /* synthetic */ void lambda$sleepDisplay$3() {
        boolean zLockNow = false;
        String simpleName = "";
        for (int i = 0; i < 3 && !zLockNow; i++) {
            try {
                ShellBridgeClient.Response responseInputKey = ShellBridgeClient.inputKey(this, 223);
                if (responseInputKey != null && responseInputKey.ok) {
                    Thread.sleep(900L);
                    boolean zIsInteractive = isInteractive();
                    boolean z = !zIsInteractive;
                    if (!zIsInteractive) {
                        zLockNow = z;
                    } else {
                        simpleName = "bridge accepted the sleep key but the display stayed on";
                        zLockNow = z;
                    }
                } else if (responseInputKey != null) {
                    simpleName = responseInputKey.error;
                }
            } catch (Throwable th) {
                boolean z2 = zLockNow;
                simpleName = th.getClass().getSimpleName();
                zLockNow = z2;
            }
            if (!zLockNow && i < 2) {
                try {
                    Thread.sleep(700L);
                } catch (InterruptedException e) {
                }
            }
        }
        if (!zLockNow && AdminControl.isActive(this) && !DisplayLockActivity.fingerprintReady(this) && (zLockNow = AdminControl.lockNow(this, "Grip display", ""))) {
            try {
                Thread.sleep(600L);
            } catch (InterruptedException e2) {
            }
            zLockNow = !isInteractive();
        }
        final boolean zLockNowCapture = zLockNow; // M2: capture copies; both are mutated above
        final String simpleNameCapture = simpleName;
        this.handler.post(new Runnable() { // from class: app.control.launcher.GripDisplayService$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                GripDisplayService.this.lambda$sleepDisplay$2(zLockNowCapture, simpleNameCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sleepDisplay$2(boolean z, String str) {
        String str2;
        this.sleepInFlight = false;
        if (z) {
            try {
                PowerSuspension.engage(this, PowerSuspension.REASON_GRIP);
            } catch (Throwable th) {
            }
            lastSleepLine = "Screen turned off " + clockNow() + " (grip released)";
            OwnLog.log(this, "Grip display", "Grip released; screen off and Control quiesced");
        } else {
            boolean zShowBlankOverlay = showBlankOverlay();
            if (zShowBlankOverlay) {
                str2 = "Fallback black blank (no true screen-off road: " + str + ")";
            } else {
                str2 = "Screen-off failed (" + str + "); grant Display over other apps for the fallback blank";
            }
            lastSleepLine = str2;
            OwnLog.log(this, "Grip display", "No true sleep road (" + str + "); fallback blank=" + zShowBlankOverlay);
            if (!zShowBlankOverlay) {
                resumeControl();
            }
        }
        updatePartialWakeLock();
    }

    private boolean showBlankOverlay() {
        if (this.blankOverlay != null) {
            return true;
        }
        if (!Settings.canDrawOverlays(this)) {
            return false;
        }
        try {
            WindowManager windowManager = (WindowManager) getSystemService(WindowManager.class);
            if (windowManager == null) {
                return false;
            }
            View view = new View(this);
            view.setBackgroundColor(-16777216);
            view.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.GripDisplayService$$ExternalSyntheticLambda7
                @Override // android.view.View.OnTouchListener
                public final boolean onTouch(View view2, MotionEvent motionEvent) {
                    return GripDisplayService.this.lambda$showBlankOverlay$4(view2, motionEvent);
                }
            });
            WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-1, -1, 2038, 1920, -1);
            layoutParams.screenBrightness = SkyCycle.ICE_SOLID_C;
            windowManager.addView(view, layoutParams);
            UnlockTimeline.event(this, "grip blank overlay shown (window brightness 0, system brightness untouched)");
            this.blankOverlay = view;
            return true;
        } catch (Throwable th) {
            OwnLog.log(this, "Grip display", "Fallback blank failed: " + th.getClass().getSimpleName());
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showBlankOverlay$4(View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() == 0) {
            this.blankTouchDownMs = SystemClock.elapsedRealtime();
        } else if (motionEvent.getActionMasked() == 1 && SystemClock.elapsedRealtime() - this.blankTouchDownMs > 800) {
            lastSleepLine = "Fallback blank dismissed by long touch";
            removeBlankOverlay();
            resumeControl();
        }
        return true;
    }

    private void removeBlankOverlay() {
        View view = this.blankOverlay;
        this.blankOverlay = null;
        if (view == null) {
            return;
        }
        try {
            WindowManager windowManager = (WindowManager) getSystemService(WindowManager.class);
            if (windowManager != null) {
                windowManager.removeView(view);
            }
            UnlockTimeline.event(this, "grip blank overlay removed (window brightness override gone with the window)");
        } catch (Throwable th) {
        }
    }

    private void quiesceControl() {
        quiesced = true;
        try {
            CircleMenuView.closeShared();
        } catch (Throwable th) {
        }
        SubscriptionService.reconcile(this);
        WakeService.reconcile(this);
    }

    private void resumeControl() {
        if (quiesced) {
            quiesced = false;
            SubscriptionService.reconcile(this);
            WakeService.reconcile(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onScreenOn() {
        if (!(SystemClock.elapsedRealtime() - this.gripWakeAtMs < 3000)) {
            this.handler.removeCallbacks(this.releaseSleep);
            this.releasePending = false;
        }
        resumeControl();
        updatePartialWakeLock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onScreenOff() {
        this.handler.removeCallbacks(this.releaseSleep);
        this.releasePending = false;
        boolean z = SystemClock.elapsedRealtime() - this.ourSleepAtMs < 3000;
        removeBlankOverlay();
        if (!z) {
            this.manualOffOverride = Boolean.TRUE.equals(this.held);
        }
        quiesceControl();
        acquirePartialWakeLockIfNeeded();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onUserPresent() {
        if (!(SystemClock.elapsedRealtime() - this.gripWakeAtMs < 15000)) {
            this.handler.removeCallbacks(this.releaseSleep);
            this.releasePending = false;
        }
        resumeControl();
        updatePartialWakeLock();
    }

    private boolean callActive() {
        try {
            if (CallActivity.inCall()) {
                return true;
            }
            AudioManager audioManager = (AudioManager) getSystemService(AudioManager.class);
            if (audioManager != null) {
                return audioManager.getMode() == 2 || audioManager.getMode() == 3;
            }
            return false;
        } catch (Throwable th) {
            return false;
        }
    }

    private boolean isInteractive() {
        try {
            PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
            return powerManager != null && powerManager.isInteractive();
        } catch (Throwable th) {
            return false;
        }
    }

    private void updatePartialWakeLock() {
        if (isInteractive()) {
            releasePartialWakeLock();
        } else {
            acquirePartialWakeLockIfNeeded();
        }
    }

    private void acquirePartialWakeLockIfNeeded() {
        if (this.displaySensor == null) {
            this.displaySensor = GripSensorRing.findDisplaySensor(this);
        }
        if (this.displaySensor == null || GripSensorRing.isWakeUpSensor(this.displaySensor)) {
            return;
        }
        try {
            if (this.partialWakeLock == null) {
                PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
                if (powerManager == null) {
                    return;
                }
                this.partialWakeLock = powerManager.newWakeLock(1, "control:grip-display-listening");
                this.partialWakeLock.setReferenceCounted(false);
            }
            if (!this.partialWakeLock.isHeld()) {
                this.partialWakeLock.acquire();
                wakeLockHeldSinceMs = SystemClock.elapsedRealtime();
            }
        } catch (Throwable th) {
        }
    }

    private void releasePartialWakeLock() {
        try {
            if (this.partialWakeLock != null && this.partialWakeLock.isHeld()) {
                this.partialWakeLock.release();
            }
        } catch (Throwable th) {
        }
        wakeLockHeldSinceMs = 0L;
    }

    private Notification buildNotification() {
        String str;
        NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
        if (notificationManager != null && notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Grip controls display", 1));
        }
        PendingIntent activity = PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592);
        boolean zIsWakeUpSensor = GripSensorRing.isWakeUpSensor(this.displaySensor);
        Notification.Builder contentTitle = new Notification.Builder(this, CHANNEL_ID).setContentTitle("Grip controls display is on");
        if (zIsWakeUpSensor) {
            str = "Hold the frame for display on; release turns the screen off.";
        } else {
            str = "Hold for display on; release turns the screen off. Wake lock held while display is off.";
        }
        return contentTitle.setContentText(str).setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(activity).setOngoing(true).build();
    }

    private void updateNotification() {
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.notify(NOTIF_ID, buildNotification());
            }
        } catch (Throwable th) {
        }
    }
}
