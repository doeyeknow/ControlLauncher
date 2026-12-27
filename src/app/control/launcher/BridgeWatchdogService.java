/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

public class BridgeWatchdogService extends Service {
    private static final String CHANNEL_ID = "control-background";
    private static final long LOCKED_NO_FINGERPRINT_MS = 10000;
    private static final int NOTIF_ID = 6;
    private static final long RESTART_WAIT_TIMEOUT_MS = 120000;
    public static volatile int consecutiveFailures;
    private static volatile boolean kickPending;
    public static volatile int lastBridgeVersion;
    public static volatile boolean serviceAlive;
    private boolean displayOffArmed;
    private volatile int keepaliveInstalledForVersion;
    private BroadcastReceiver lockReceiver;
    private volatile boolean restartDone;
    private volatile boolean restartInFlight;
    private volatile boolean restartOutcome;
    private BroadcastReceiver unlockReceiver;
    private Thread worker;
    private volatile boolean workerStop;
    public static volatile BridgeGate.State lastBridgeState = BridgeGate.State.UNKNOWN;
    public static volatile WatchdogPolicy.Blocked lastBlocked = WatchdogPolicy.Blocked.NONE;
    public static volatile String lastBlockerText = "";
    private static final Object WAKE = new Object();
    private volatile String restartSummary = "";
    private final Handler lockHandler = new Handler(Looper.getMainLooper());
    private final Runnable lockedSleep = new Runnable() { // from class: app.control.launcher.BridgeWatchdogService$$ExternalSyntheticLambda2
        @Override // java.lang.Runnable
        public final void run() {
            BridgeWatchdogService.this.lambda$new$1();
        }
    };

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
        if (keyguardManager == null || !keyguardManager.isKeyguardLocked()) {
            return;
        }
        OwnLog.log(this, "Display lock", "Phone locked with no fingerprint in time; turning screen off");
        new Thread(new Runnable() { // from class: app.control.launcher.BridgeWatchdogService$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                BridgeWatchdogService.this.lambda$new$0();
            }
        }, "lock-watcher-sleep").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        boolean z = false;
        try {
            ShellBridgeClient.Response responseInputKey = ShellBridgeClient.inputKey(this, 223);
            if (responseInputKey != null && responseInputKey.ok) {
                z = true;
            }
        } catch (Exception e) {
        }
        if (!z) {
            OwnLog.log(this, "Display lock", "Bridge sleep unavailable; admin lock not used (PIN-only unlock)");
        }
    }

    public static boolean deepViewOn(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_DEEP_VIEW_ON, false);
    }

    public static String stateLine(Context context) {
        return WatchdogPolicy.stateLine(deepViewOn(context), serviceAlive, lastBridgeState, lastBlocked, consecutiveFailures, lastBlockerText);
    }

    public static void reconcile(Context context) {
        Context applicationContext = context.getApplicationContext();
        Intent intent = new Intent(applicationContext, (Class<?>) BridgeWatchdogService.class);
        if (deepViewOn(applicationContext)) {
            try {
                applicationContext.startForegroundService(intent);
            } catch (Exception e) {
            }
        } else {
            try {
                applicationContext.stopService(intent);
            } catch (Exception e2) {
            }
        }
    }

    public static void kick(Context context) {
        Context applicationContext = context.getApplicationContext();
        if (!PowerSaver.isActive(applicationContext) && deepViewOn(applicationContext)) {
            synchronized (WAKE) {
                kickPending = true;
                WAKE.notifyAll();
            }
            try {
                applicationContext.startForegroundService(new Intent(applicationContext, (Class<?>) BridgeWatchdogService.class));
            } catch (Exception e) {
            }
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        KeyguardManager keyguardManager;
        super.onCreate();
        serviceAlive = true;
        startForeground(6, buildNotification());
        try {
            if (Build.VERSION.SDK_INT >= 33 && (keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class)) != null) {
                keyguardManager.addKeyguardLockedStateListener(getMainExecutor(), new KeyguardManager.KeyguardLockedStateListener() { // from class: app.control.launcher.BridgeWatchdogService$$ExternalSyntheticLambda0
                    @Override // android.app.KeyguardManager.KeyguardLockedStateListener
                    public final void onKeyguardLockedStateChanged(boolean z) {
                        BridgeWatchdogService.this.lambda$onCreate$2(z);
                    }
                });
            }
        } catch (Throwable th) {
        }
        this.unlockReceiver = new BroadcastReceiver() { // from class: app.control.launcher.BridgeWatchdogService.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                DisplayLockActivity.restoreBrightnessAfterUnlock(context);
                synchronized (BridgeWatchdogService.WAKE) {
                    BridgeWatchdogService.kickPending = true;
                    BridgeWatchdogService.WAKE.notifyAll();
                }
            }
        };
        this.lockReceiver = new BroadcastReceiver() { // from class: app.control.launcher.BridgeWatchdogService.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if ("android.intent.action.SCREEN_OFF".equals(action)) {
                    if (!DisplayLockActivity.ACTIVE) {
                        UnlockTimeline.begin(context, "screen off (no display lock)");
                    } else {
                        UnlockTimeline.event(context, "watchdog: screen off, display lock active");
                    }
                    BridgeWatchdogService.this.displayOffArmed = true;
                    SkyIntroView.noteLocked(context);
                    BridgeWatchdogService.this.lockHandler.removeCallbacks(BridgeWatchdogService.this.lockedSleep);
                    HardwarePower.onScreenOff(context);
                    return;
                }
                if ("android.intent.action.USER_PRESENT".equals(action)) {
                    UnlockTimeline.event(context, "watchdog: USER_PRESENT");
                    BridgeWatchdogService.this.displayOffArmed = false;
                    BridgeWatchdogService.this.lockHandler.removeCallbacks(BridgeWatchdogService.this.lockedSleep);
                    HardwarePower.onWake(context);
                    SkyIntroView.noteUnlocked(context, "keyguard");
                    UpdateManager.onUnlock(context);
                    return;
                }
                if ("android.intent.action.SCREEN_ON".equals(action)) {
                    UnlockTimeline.event(context, "watchdog: screen on");
                    KeyguardManager keyguardManager2 = (KeyguardManager) BridgeWatchdogService.this.getSystemService(KeyguardManager.class);
                    boolean z = keyguardManager2 != null && keyguardManager2.isKeyguardLocked();
                    if (!z && SkyIntroView.lockCyclePending(context)) {
                        SkyIntroView.noteUnlocked(context, "screen on, already unlocked");
                    }
                    if (z) {
                        BridgeWatchdogService.this.lockHandler.removeCallbacks(BridgeWatchdogService.this.lockedSleep);
                        BridgeWatchdogService.this.lockHandler.postDelayed(BridgeWatchdogService.this.lockedSleep, 10000L);
                        OwnLog.log(BridgeWatchdogService.this, "Display lock", "Display off enabled: phone locked");
                        if (!GripDisplayService.enabled(context) && DisplayLockActivity.fingerprintReady(context) && !Prefs.get(context).getBoolean(Prefs.KEY_APP_LOCKED, false)) {
                            DisplayLockActivity.openFullscreenAuto(context, true);
                            return;
                        }
                        return;
                    }
                    if (!GripDisplayService.enabled(context) && BridgeWatchdogService.this.displayOffArmed) {
                        if ((keyguardManager2 == null || !keyguardManager2.isKeyguardSecure()) && DisplayLockActivity.fingerprintReady(context) && !Prefs.get(context).getBoolean(Prefs.KEY_APP_LOCKED, false)) {
                            BridgeWatchdogService.this.displayOffArmed = false;
                            OwnLog.log(BridgeWatchdogService.this, "Display lock", "Display off enabled on wake");
                            DisplayLockActivity.openFullscreenAuto(context, false);
                        }
                    }
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.USER_PRESENT");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.lockReceiver, intentFilter, 4);
        } else {
            registerReceiver(this.lockReceiver, intentFilter);
        }
        IntentFilter intentFilter2 = new IntentFilter("android.intent.action.USER_PRESENT");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.unlockReceiver, intentFilter2, 4);
        } else {
            registerReceiver(this.unlockReceiver, intentFilter2);
        }
        this.worker = new Thread(new Runnable() { // from class: app.control.launcher.BridgeWatchdogService$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                BridgeWatchdogService.this.workerLoop();
            }
        }, "bridge-watchdog");
        this.worker.setDaemon(true);
        this.worker.start();
        OwnLog.log(this, "Bridge watchdog", "Watch started — the bridge restarts itself if it stops.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(boolean z) {
        UnlockTimeline.event(this, "watchdog: keyguard -> " + (z ? "LOCKED" : "UNLOCKED"));
        if (z) {
            SkyIntroView.noteLocked(this);
        } else {
            SkyIntroView.noteUnlocked(this, "keyguard listener");
        }
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        return 1;
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.workerStop = true;
        synchronized (WAKE) {
            WAKE.notifyAll();
        }
        if (this.worker != null) {
            this.worker.interrupt();
        }
        this.lockHandler.removeCallbacks(this.lockedSleep);
        if (this.lockReceiver != null) {
            try {
                unregisterReceiver(this.lockReceiver);
            } catch (Exception e) {
            }
            this.lockReceiver = null;
        }
        if (this.unlockReceiver != null) {
            try {
                unregisterReceiver(this.unlockReceiver);
            } catch (Exception e2) {
            }
            this.unlockReceiver = null;
        }
        serviceAlive = false;
        try {
            stopForeground(1);
        } catch (Exception e3) {
        }
        super.onDestroy();
    }

    private void installKeepaliveIfNeeded() {
        BridgeTcpFallback.ensureAsync(this);
        AdbStarter.ensureTcpip5555(this);
        if (this.keepaliveInstalledForVersion == lastBridgeVersion && lastBridgeVersion > 0) {
            return;
        }
        ShellBridgeClient.Response responseInstallAdbWifiKeepalive = ShellBridgeClient.installAdbWifiKeepalive(this);
        if (responseInstallAdbWifiKeepalive != null && responseInstallAdbWifiKeepalive.ok) {
            this.keepaliveInstalledForVersion = lastBridgeVersion;
            OwnLog.log(this, "Bridge watchdog", "Wireless debugging keepalive installed: " + responseInstallAdbWifiKeepalive.text);
        } else {
            OwnLog.log(this, "Bridge watchdog", "Wireless debugging keepalive install refused: " + (responseInstallAdbWifiKeepalive == null ? "no bridge answer" : responseInstallAdbWifiKeepalive.error));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void workerLoop() {
        long jBackoffDelayMs = 0;
        while (!this.workerStop) {
            synchronized (WAKE) {
                if (!kickPending && !this.workerStop) {
                    if (jBackoffDelayMs < 0) {
                        try {
                            WAKE.wait();
                        } catch (InterruptedException e) {
                        }
                    } else if (jBackoffDelayMs > 0) {
                        try {
                            WAKE.wait(jBackoffDelayMs);
                        } catch (InterruptedException e) {
                            // M2: jadx dropped this catch; wake and re-check
                        }
                    }
                }
                kickPending = false;
            }
            if (!this.workerStop) {
                if (!deepViewOn(this)) {
                    stopSelf();
                    return;
                }
                if (this.restartInFlight) {
                    jBackoffDelayMs = 300000;
                } else {
                    ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(this);
                    lastBridgeVersion = responsePing.bridgeVersion;
                    lastBridgeState = BridgeGate.classify(responsePing.ok, responsePing.bridgeVersion);
                    WatchdogPolicy.Action actionDecide = WatchdogPolicy.decide(true, lastBridgeState, false);
                    if (actionDecide == WatchdogPolicy.Action.NONE) {
                        if (lastBridgeState == BridgeGate.State.CURRENT) {
                            consecutiveFailures = 0;
                            lastBlocked = WatchdogPolicy.Blocked.NONE;
                            lastBlockerText = "";
                            installKeepaliveIfNeeded();
                            PrivilegedHelperClient.ensureAutoStarted(this, BridgeControl.ORIGIN_UI, false, null);
                        }
                        jBackoffDelayMs = 300000;
                    } else {
                        runRestart(actionDecide);
                        if (this.restartOutcome) {
                            consecutiveFailures = 0;
                            lastBlocked = WatchdogPolicy.Blocked.NONE;
                            lastBlockerText = "";
                            ShellBridgeClient.Response responsePing2 = ShellBridgeClient.ping(this);
                            lastBridgeVersion = responsePing2.bridgeVersion;
                            lastBridgeState = BridgeGate.classify(responsePing2.ok, responsePing2.bridgeVersion);
                            OverlayRingService.reconcile(this);
                            if (lastBridgeState == BridgeGate.State.CURRENT) {
                                installKeepaliveIfNeeded();
                                PrivilegedHelperClient.ensureAutoStarted(this, BridgeControl.ORIGIN_UI, true, null);
                            }
                            jBackoffDelayMs = 300000;
                        } else {
                            consecutiveFailures++;
                            lastBlocked = WatchdogPolicy.classifyFailure(this.restartSummary);
                            lastBlockerText = WatchdogPolicy.firstLine(this.restartSummary);
                            jBackoffDelayMs = WatchdogPolicy.backoffDelayMs(consecutiveFailures);
                        }
                    }
                }
            } else {
                return;
            }
        }
    }

    private void runRestart(WatchdogPolicy.Action action) {
        String str;
        String str2;
        if (PowerSaver.isActive(this)) {
            return;
        }
        this.restartInFlight = true;
        this.restartDone = false;
        this.restartOutcome = false;
        this.restartSummary = "";
        if (action == WatchdogPolicy.Action.RESTART_STALE) {
            str = "Bridge is running old code (" + BridgeGate.versionName(lastBridgeVersion) + ") — restarting it for the current version.";
        } else {
            str = "Bridge is down — restarting it.";
        }
        OwnLog.log(this, "Bridge watchdog", str);
        AdbStarter.Callback callback = new AdbStarter.Callback() { // from class: app.control.launcher.BridgeWatchdogService.3
            @Override // app.control.launcher.AdbStarter.Callback
            public void onStatus(String str3) {
            }

            @Override // app.control.launcher.AdbStarter.Callback
            public void onDone(boolean z, String str3) {
                synchronized (BridgeWatchdogService.WAKE) {
                    BridgeWatchdogService.this.restartOutcome = z;
                    BridgeWatchdogService bridgeWatchdogService = BridgeWatchdogService.this;
                    if (str3 == null) {
                        str3 = "";
                    }
                    bridgeWatchdogService.restartSummary = str3;
                    BridgeWatchdogService.this.restartDone = true;
                    BridgeWatchdogService.this.restartInFlight = false;
                    BridgeWatchdogService.WAKE.notifyAll();
                }
            }
        };
        if (action == WatchdogPolicy.Action.RESTART_STALE) {
            AdbStarter.restartStaleBridge(this, callback);
        } else {
            AdbStarter.restartBridge(this, callback);
        }
        long jElapsedRealtime = SystemClock.elapsedRealtime() + RESTART_WAIT_TIMEOUT_MS;
        synchronized (WAKE) {
            while (!this.restartDone && !this.workerStop) {
                long jElapsedRealtime2 = jElapsedRealtime - SystemClock.elapsedRealtime();
                if (jElapsedRealtime2 <= 0) {
                    break;
                } else {
                    try {
                        WAKE.wait(jElapsedRealtime2);
                    } catch (InterruptedException e) {
                    }
                }
            }
        }
        this.restartInFlight = false;
        if (!this.restartDone) {
            this.restartOutcome = false;
            this.restartSummary = "The restart did not report back.";
        }
        if (this.restartOutcome) {
            str2 = "Bridge restarted itself.";
        } else {
            str2 = "Restart failed: " + this.restartSummary;
        }
        OwnLog.log(this, "Bridge watchdog", str2);
    }

    private Notification buildNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Deep view auto-restart", 1));
        }
        return new Notification.Builder(this, CHANNEL_ID).setContentTitle("Deep view auto-restart is on").setContentText("Control restarts the bridge if it stops.").setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) DeepViewActivity.class), 201326592)).setOngoing(true).build();
    }
}
