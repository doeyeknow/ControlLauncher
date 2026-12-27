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
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

public class OrientationDisplayService extends Service implements SensorEventListener {
    private static final long CALL_RECHECK_MS = 5000;
    private static final String CHANNEL_ID = "control-background";
    private static final float ENTER_FACE = 7.0f;
    private static final float EXIT_FACE = 5.5f;
    public static final int FACE_DOWN = 2;
    private static final long FACE_DOWN_GRACE_MS = 3000;
    public static final int FACE_TILTED = 3;
    public static final int FACE_UNKNOWN = 0;
    public static final int FACE_UP = 1;
    private static final long FACE_UP_WAKE_MS = 800;
    private static final int NOTIF_ID = 8808;
    private static volatile Sensor cachedSensor;
    private static volatile OrientationDisplayService live;
    private static volatile boolean sensorSearched;
    public static volatile boolean serviceAlive;
    public static volatile long wakeLockHeldSinceMs;
    private long ourSleepAtMs;
    private long ourWakeAtMs;
    private PowerManager.WakeLock partialWakeLock;
    private BroadcastReceiver receiver;
    private boolean registered;
    private Sensor sensor;
    private SensorManager sensorManager;
    private boolean sleepInFlight;
    private boolean sleepPending;
    private boolean suppressUntilFlip;
    private boolean suspensionEngaged;
    private boolean wakePending;
    private boolean weSleptScreen;
    private static volatile String lastFaceLine = "no orientation event yet";
    private static volatile String lastActionLine = "screen/process control not attempted yet";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int face = 0;
    private final Runnable engageRunnable = new Runnable() { // from class: app.control.launcher.OrientationDisplayService$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            OrientationDisplayService.this.engage();
        }
    };
    private final Runnable wakeRunnable = new Runnable() { // from class: app.control.launcher.OrientationDisplayService$$ExternalSyntheticLambda1
        @Override // java.lang.Runnable
        public final void run() {
            OrientationDisplayService.this.wake();
        }
    };

    public static Sensor findSensor(Context context) {
        if (sensorSearched) {
            return cachedSensor;
        }
        if (context == null) {
            return null;
        }
        try {
            SensorManager sensorManager = (SensorManager) context.getApplicationContext().getSystemService("sensor");
            if (sensorManager == null) {
                return null;
            }
            int[] iArr = {9, 1};
            Sensor sensor = null;
            for (int i = 0; i < 2; i++) {
                List<Sensor> sensorList = sensorManager.getSensorList(iArr[i]);
                if (sensorList != null) {
                    for (Sensor sensor2 : sensorList) {
                        if (sensor == null || better(sensor2, sensor)) {
                            sensor = sensor2;
                        }
                    }
                }
            }
            cachedSensor = sensor;
            sensorSearched = true;
            return sensor;
        } catch (Throwable th) {
            return null;
        }
    }

    private static boolean better(Sensor sensor, Sensor sensor2) {
        boolean zIsWakeUp = isWakeUp(sensor);
        if (zIsWakeUp != isWakeUp(sensor2)) {
            return zIsWakeUp;
        }
        float power = sensor.getPower();
        float power2 = sensor2.getPower();
        if (Math.abs(power - power2) > 0.001f) {
            return power < power2;
        }
        return sensor.getType() == 9 && sensor2.getType() != 9;
    }

    public static boolean isWakeUp(Sensor sensor) {
        if (sensor != null) {
            try {
                return sensor.isWakeUpSensor();
            } catch (Throwable th) {
                return false;
            }
        }
        return false;
    }

    public static boolean hasDeviceOrientationSensor(Context context) {
        try {
            SensorManager sensorManager = (SensorManager) context.getApplicationContext().getSystemService("sensor");
            return (sensorManager == null || sensorManager.getDefaultSensor(27) == null) ? false : true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static String sensorLine(Context context) {
        String str;
        Sensor sensorFindSensor = findSensor(context);
        if (sensorFindSensor == null) {
            return "No gravity/accelerometer sensor found on this device";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(sensorFindSensor.getName());
        sb.append(" · ").append(String.format(Locale.US, "%.3f mA", Float.valueOf(sensorFindSensor.getPower())));
        if (isWakeUp(sensorFindSensor)) {
            str = " · wake-up sensor, no continuous wake lock";
        } else {
            str = " · not a wake-up sensor, partial wake lock held while the display is off (uses battery)";
        }
        sb.append(str);
        if (hasDeviceOrientationSensor(context)) {
            sb.append("\nDevice orientation sensor is present and cheaper, but it only reports screen rotation, not face up/down — gravity drives this.");
        }
        return sb.toString();
    }

    public static int classify(float[] fArr, int i) {
        if (fArr == null || fArr.length < 3) {
            return 0;
        }
        float f = fArr[2];
        if (i == 2 && f < -5.5f) {
            return 2;
        }
        if (i == 1 && f > EXIT_FACE) {
            return 1;
        }
        if (f < -7.0f) {
            return 2;
        }
        return f > ENTER_FACE ? 1 : 3;
    }

    public static String faceName(int i) {
        switch (i) {
            case 1:
                return "face up";
            case 2:
                return PowerSuspension.REASON_ORIENTATION;
            case 3:
                return "tilted / upright";
            default:
                return "unknown";
        }
    }

    public static boolean enabled(Context context) {
        try {
            return Prefs.get(context).getBoolean(Prefs.KEY_ORIENTATION_DISPLAY_ON, false);
        } catch (Throwable th) {
            return false;
        }
    }

    public static void setEnabled(Context context, boolean z) {
        try {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_ORIENTATION_DISPLAY_ON, z).apply();
        } catch (Throwable th) {
        }
        reconcile(context);
    }

    public static void reconcile(Context context) {
        if (context == null) {
            return;
        }
        Context applicationContext = context.getApplicationContext();
        Intent intent = new Intent(applicationContext, (Class<?>) OrientationDisplayService.class);
        if (enabled(applicationContext) && findSensor(applicationContext) != null) {
            try {
                applicationContext.startForegroundService(intent);
            } catch (Throwable th) {
            }
        } else {
            try {
                applicationContext.stopService(intent);
            } catch (Throwable th2) {
            }
            try {
                PowerSuspension.release(applicationContext, PowerSuspension.REASON_ORIENTATION);
            } catch (Throwable th3) {
            }
        }
    }

    public static String stateLine(Context context) {
        if (findSensor(context) == null) {
            return sensorLine(context);
        }
        StringBuilder sb = new StringBuilder(sensorLine(context));
        if (!enabled(context)) {
            sb.append("\nOff — flip the phone and watch the live orientation below before trusting it.");
        } else if (!serviceAlive) {
            sb.append("\nOn — waiting for the orientation service to start.");
        } else {
            sb.append("\nOn — face down for 3s: screen off in kiosk + background apps suspended. Face up: wake + resume. Charging and calls are never cut; power button, fingerprint, and grip wake win.");
        }
        sb.append("\nLast: ").append(lastFaceLine);
        sb.append(StringUtils.LF).append(lastActionLine);
        return sb.toString();
    }

    public static void noteExternalWake() {
        final OrientationDisplayService orientationDisplayService = live;
        if (orientationDisplayService != null) {
            Handler handler = orientationDisplayService.handler;
            Objects.requireNonNull(orientationDisplayService);
            handler.post(new Runnable() { // from class: app.control.launcher.OrientationDisplayService$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    orientationDisplayService.onExternalWake();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onExternalWake() {
        this.handler.removeCallbacks(this.engageRunnable);
        this.sleepPending = false;
        if (this.face == 2) {
            this.suppressUntilFlip = true;
        }
        if (this.suspensionEngaged) {
            this.suspensionEngaged = false;
            try {
                PowerSuspension.release(this, PowerSuspension.REASON_ORIENTATION);
            } catch (Throwable th) {
            }
        }
        this.weSleptScreen = false;
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        live = this;
        serviceAlive = true;
        this.sensor = findSensor(this);
        this.sensorManager = (SensorManager) getSystemService(SensorManager.class);
        startForeground(NOTIF_ID, buildNotification());
        registerReceiver();
        if (!registerListener()) {
            lastActionLine = "Orientation listener refused to register " + clockNow();
            stopSelf();
            return;
        }
        updatePartialWakeLock();
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (!enabled(this) || findSensor(this) == null) {
            stopSelf();
            return 2;
        }
        if (!this.registered && !registerListener()) {
            lastActionLine = "Orientation listener refused to register " + clockNow();
            OwnLog.log(this, "Orientation display", "Listener registration refused on restart");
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
        this.handler.removeCallbacks(this.engageRunnable);
        this.handler.removeCallbacks(this.wakeRunnable);
        unregisterListener();
        if (this.receiver != null) {
            try {
                unregisterReceiver(this.receiver);
            } catch (Throwable th) {
            }
            this.receiver = null;
        }
        releasePartialWakeLock();
        if (live == this) {
            live = null;
        }
        serviceAlive = false;
        try {
            stopForeground(1);
        } catch (Throwable th2) {
        }
        super.onDestroy();
        try {
            PowerSuspension.release(this, PowerSuspension.REASON_ORIENTATION);
        } catch (Throwable th3) {
        }
    }

    private boolean registerListener() {
        if (this.sensorManager == null) {
            this.sensorManager = (SensorManager) getSystemService(SensorManager.class);
        }
        if (this.sensor == null) {
            this.sensor = findSensor(this);
        }
        if (this.sensorManager == null || this.sensor == null) {
            return false;
        }
        try {
            this.registered = this.sensorManager.registerListener(this, this.sensor, 500000, 1000000);
        } catch (Throwable th) {
            this.registered = false;
        }
        return this.registered;
    }

    private void unregisterListener() {
        try {
            if (this.sensorManager != null) {
                this.sensorManager.unregisterListener(this);
            }
        } catch (Throwable th) {
        }
        this.registered = false;
    }

    private void registerReceiver() {
        this.receiver = new BroadcastReceiver() { // from class: app.control.launcher.OrientationDisplayService.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent == null ? null : intent.getAction();
                if ("android.intent.action.SCREEN_ON".equals(action)) {
                    OrientationDisplayService.this.onScreenOn();
                    return;
                }
                if ("android.intent.action.SCREEN_OFF".equals(action)) {
                    OrientationDisplayService.this.updatePartialWakeLock();
                } else if ("android.intent.action.USER_PRESENT".equals(action)) {
                    OrientationDisplayService.this.onScreenOn();
                } else if ("android.intent.action.ACTION_POWER_CONNECTED".equals(action)) {
                    OrientationDisplayService.this.onPowerConnected();
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        intentFilter.addAction("android.intent.action.USER_PRESENT");
        intentFilter.addAction("android.intent.action.ACTION_POWER_CONNECTED");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.receiver, intentFilter, 4);
        } else {
            registerReceiver(this.receiver, intentFilter);
        }
    }

    @Override // android.hardware.SensorEventListener
    public void onSensorChanged(SensorEvent sensorEvent) {
        int iClassify;
        if (sensorEvent == null || sensorEvent.values == null || (iClassify = classify(sensorEvent.values, this.face)) == this.face) {
            return;
        }
        this.face = iClassify;
        lastFaceLine = faceName(this.face) + StringUtils.SPACE + clockNow() + String.format(Locale.US, " (z=%.1f)", Float.valueOf(sensorEvent.values[2]));
        if (this.face != 2) {
            this.suppressUntilFlip = false;
            if (this.sleepPending) {
                this.handler.removeCallbacks(this.engageRunnable);
                this.sleepPending = false;
                lastActionLine = "Face-down sleep cancelled: phone moved";
            }
        }
        if (this.face == 2) {
            this.handler.removeCallbacks(this.wakeRunnable);
            this.wakePending = false;
            if (this.suppressUntilFlip) {
                lastActionLine = "Face down, but a manual/grip wake won — flip up and back down to re-arm";
                return;
            } else {
                if (this.weSleptScreen || this.suspensionEngaged) {
                    return;
                }
                this.sleepPending = true;
                lastActionLine = "Face down; screen off + suspend in 3s unless moved";
                this.handler.removeCallbacks(this.engageRunnable);
                this.handler.postDelayed(this.engageRunnable, FACE_DOWN_GRACE_MS);
            }
        } else if (this.face == 1) {
            if ((this.weSleptScreen || this.suspensionEngaged) && !this.wakePending) {
                this.wakePending = true;
                this.handler.removeCallbacks(this.wakeRunnable);
                this.handler.postDelayed(this.wakeRunnable, FACE_UP_WAKE_MS);
            }
        } else if ((this.weSleptScreen || this.suspensionEngaged) && !this.wakePending) {
            this.wakePending = true;
            this.handler.removeCallbacks(this.wakeRunnable);
            this.handler.postDelayed(this.wakeRunnable, FACE_UP_WAKE_MS);
        }
        updateNotification();
    }

    @Override // android.hardware.SensorEventListener
    public void onAccuracyChanged(Sensor sensor, int i) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void engage() {
        this.sleepPending = false;
        if (this.face != 2 || this.suppressUntilFlip || this.sleepInFlight) {
            return;
        }
        if (callActive()) {
            lastActionLine = "Face-down sleep postponed: call active";
            this.sleepPending = true;
            this.handler.postDelayed(this.engageRunnable, 5000L);
        } else {
            if (charging()) {
                lastActionLine = "Face down on charger: screen and apps left alone (charging wins)";
                return;
            }
            this.suspensionEngaged = true;
            try {
                PowerSuspension.engage(this, PowerSuspension.REASON_ORIENTATION);
            } catch (Throwable th) {
            }
            if (!isInteractive()) {
                lastActionLine = "Face down " + clockNow() + ": background apps suspended (screen was already off; flipping up resumes apps only)";
                OwnLog.log(this, "Orientation display", "Face down; apps suspended, screen already off");
                updatePartialWakeLock();
                return;
            }
            this.weSleptScreen = true;
            startDisplayOffKiosk();
        }
    }

    private void startDisplayOffKiosk() {
        if (!Prefs.get(this).getBoolean(Prefs.KEY_DISPLAY_OFF_KIOSK, true) || DisplayLockActivity.ACTIVE) {
            sleepDisplay();
            return;
        }
        acquirePartialWakeLockIfNeeded();
        DisplayLockActivity.openFullscreen(this);
        lastActionLine = "Display off in kiosk starting " + clockNow() + " (face down)";
        OwnLog.log(this, "Orientation display", "Face down; starting display off in kiosk");
        this.handler.postDelayed(new Runnable() { // from class: app.control.launcher.OrientationDisplayService$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                OrientationDisplayService.this.lambda$startDisplayOffKiosk$0();
            }
        }, 1500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startDisplayOffKiosk$0() {
        if (!DisplayLockActivity.ACTIVE && isInteractive() && this.face == 2 && !this.sleepInFlight) {
            lastActionLine = "Display-off launch blocked; falling back to direct screen off";
            sleepDisplay();
        } else if (DisplayLockActivity.ACTIVE) {
            lastActionLine = "Display off in kiosk " + clockNow() + " (face down)";
        }
        updatePartialWakeLock();
    }

    private void sleepDisplay() {
        this.sleepInFlight = true;
        this.ourSleepAtMs = SystemClock.elapsedRealtime();
        acquirePartialWakeLockIfNeeded();
        new Thread(new Runnable() { // from class: app.control.launcher.OrientationDisplayService$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                OrientationDisplayService.this.lambda$sleepDisplay$2();
            }
        }, "orientation-display-sleep").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    public /* synthetic */ void lambda$sleepDisplay$2() {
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
        if (!zLockNow && AdminControl.isActive(this) && !DisplayLockActivity.fingerprintReady(this) && (zLockNow = AdminControl.lockNow(this, "Orientation display", ""))) {
            try {
                Thread.sleep(600L);
            } catch (InterruptedException e2) {
            }
            zLockNow = !isInteractive();
        }
        final boolean zLockNowFinal = zLockNow; // M2: capture copies; both reassigned in retry loop
        final String simpleNameFinal = simpleName;
        this.handler.post(new Runnable() { // from class: app.control.launcher.OrientationDisplayService$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                OrientationDisplayService.this.lambda$sleepDisplay$1(zLockNowFinal, simpleNameFinal);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sleepDisplay$1(boolean z, String str) {
        this.sleepInFlight = false;
        if (z) {
            lastActionLine = "Screen turned off " + clockNow() + " (face down)";
            OwnLog.log(this, "Orientation display", "Face down; screen off, apps suspended");
        } else {
            this.weSleptScreen = false;
            lastActionLine = "Screen-off failed (" + str + "); background apps still suspended";
            OwnLog.log(this, "Orientation display", "No true sleep road (" + str + ")");
        }
        updatePartialWakeLock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void wake() {
        this.wakePending = false;
        if (this.face == 2) {
            return;
        }
        boolean z = this.weSleptScreen;
        this.weSleptScreen = false;
        if (this.suspensionEngaged) {
            this.suspensionEngaged = false;
            try {
                PowerSuspension.release(this, PowerSuspension.REASON_ORIENTATION);
            } catch (Throwable th) {
            }
        }
        if (!z) {
            lastActionLine = "Picked up " + clockNow() + ": background apps resumed";
            updatePartialWakeLock();
            return;
        }
        this.ourWakeAtMs = SystemClock.elapsedRealtime();
        GripDisplayService.noteExternalWake();
        DisplayLockActivity.finishForExternalWake();
        try {
            PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
            if (powerManager != null) {
                PowerManager.WakeLock wakeLockNewWakeLock = powerManager.newWakeLock(805306378, "control:orientation-display-wake");
                wakeLockNewWakeLock.setReferenceCounted(false);
                wakeLockNewWakeLock.acquire(4000L);
            }
        } catch (Throwable th2) {
        }
        lastActionLine = "Face up " + clockNow() + ": display enabled, background apps resumed";
        OwnLog.log(this, "Orientation display", "Face up; display enabled, apps resumed");
        updatePartialWakeLock();
        updateNotification();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onScreenOn() {
        if (!(SystemClock.elapsedRealtime() - this.ourWakeAtMs < FACE_DOWN_GRACE_MS) && (this.weSleptScreen || this.suspensionEngaged || this.sleepPending)) {
            onExternalWake();
            lastActionLine = "Manual wake won " + clockNow() + "; flip up and back down to re-arm";
        }
        updatePartialWakeLock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onPowerConnected() {
        if (this.weSleptScreen || this.suspensionEngaged || this.sleepPending) {
            this.handler.removeCallbacks(this.engageRunnable);
            this.sleepPending = false;
            if (this.face == 2) {
                this.suppressUntilFlip = true;
            }
            this.wakePending = false;
            boolean z = this.weSleptScreen;
            this.weSleptScreen = false;
            if (this.suspensionEngaged) {
                this.suspensionEngaged = false;
                try {
                    PowerSuspension.release(this, PowerSuspension.REASON_ORIENTATION);
                } catch (Throwable th) {
                }
            }
            if (z) {
                this.ourWakeAtMs = SystemClock.elapsedRealtime();
                DisplayLockActivity.finishForExternalWake();
                try {
                    PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
                    if (powerManager != null) {
                        PowerManager.WakeLock wakeLockNewWakeLock = powerManager.newWakeLock(805306378, "control:orientation-charge-wake");
                        wakeLockNewWakeLock.setReferenceCounted(false);
                        wakeLockNewWakeLock.acquire(4000L);
                    }
                } catch (Throwable th2) {
                }
            }
            lastActionLine = "Charger connected " + clockNow() + ": woke and resumed (charging wins)";
        }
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

    private boolean charging() {
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                return false;
            }
            int intExtra = intentRegisterReceiver.getIntExtra("status", -1);
            return intExtra == 2 || intExtra == 5;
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

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePartialWakeLock() {
        if (isInteractive()) {
            releasePartialWakeLock();
        } else {
            acquirePartialWakeLockIfNeeded();
        }
    }

    private void acquirePartialWakeLockIfNeeded() {
        if (this.sensor == null) {
            this.sensor = findSensor(this);
        }
        if (this.sensor == null || isWakeUp(this.sensor)) {
            return;
        }
        try {
            if (this.partialWakeLock == null) {
                PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
                if (powerManager == null) {
                    return;
                }
                this.partialWakeLock = powerManager.newWakeLock(1, "control:orientation-display-listening");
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

    public static boolean listenerRegistered() {
        OrientationDisplayService orientationDisplayService = live;
        return orientationDisplayService != null && orientationDisplayService.registered;
    }

    private static String clockNow() {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
    }

    private Notification buildNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
        if (notificationManager != null && notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Orientation controls screen", 1));
        }
        return new Notification.Builder(this, CHANNEL_ID).setContentTitle("Orientation controls screen is on").setContentText("Face down: screen off + apps suspended. Face up: wake + resume. Now: " + faceName(this.face) + ".").setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setOngoing(true).build();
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
