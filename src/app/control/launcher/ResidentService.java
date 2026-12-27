/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Debug;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

public class ResidentService extends Service {
    private static final String ACTION_WATCHDOG = "app.control.launcher.RESIDENT_WATCHDOG";
    private static final String CHANNEL_ID = "control-background";
    private static final int NOTIF_ID = 8811;
    private static final long WATCHDOG_MS = 900000;
    public static volatile boolean alive;
    public static volatile int restartCount;
    public static volatile long startedAtMs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    public static boolean enabled(Context context) {
        return Prefs.get(context).getBoolean("resident_mode", true);
    }

    public static void setEnabled(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean("resident_mode", z).apply();
        reconcile(context);
    }

    public static void reconcile(Context context) {
        Context applicationContext = context.getApplicationContext();
        try {
            if (enabled(applicationContext)) {
                applicationContext.startForegroundService(new Intent(applicationContext, (Class<?>) ResidentService.class));
                scheduleWatchdog(applicationContext);
            } else {
                applicationContext.stopService(new Intent(applicationContext, (Class<?>) ResidentService.class));
                cancelWatchdog(applicationContext);
            }
        } catch (Throwable th) {
            if (enabled(applicationContext)) {
                scheduleWatchdog(applicationContext);
            }
        }
    }

    private static PendingIntent watchdogIntent(Context context) {
        return PendingIntent.getBroadcast(context, NOTIF_ID, new Intent(context, (Class<?>) ResidentWatchdogReceiver.class).setAction(ACTION_WATCHDOG), 201326592);
    }

    private static void scheduleWatchdog(Context context) {
        try {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
            if (alarmManager == null) {
                return;
            }
            alarmManager.setInexactRepeating(3, SystemClock.elapsedRealtime() + 900000, 900000L, watchdogIntent(context));
        } catch (Throwable th) {
        }
    }

    private static void cancelWatchdog(Context context) {
        try {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
            if (alarmManager != null) {
                alarmManager.cancel(watchdogIntent(context));
            }
        } catch (Throwable th) {
        }
    }

    static void scheduleRevival(Context context, long j) {
        try {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
            if (alarmManager == null) {
                return;
            }
            alarmManager.set(3, SystemClock.elapsedRealtime() + j, watchdogIntent(context));
        } catch (Throwable th) {
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        int i;
        super.onCreate();
        alive = true;
        startedAtMs = System.currentTimeMillis();
        restartCount++;
        Notification notificationBuildNotification = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            i = 1073741824;
        } else {
            i = 0;
        }
        startForeground(NOTIF_ID, notificationBuildNotification, i);
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (!enabled(this)) {
            stopSelf();
            return 2;
        }
        this.handler.post(new Runnable() { // from class: app.control.launcher.ResidentService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ResidentService.this.lambda$onStartCommand$0();
            }
        });
        return 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStartCommand$0() {
        try {
            WakeService.reconcile(this);
        } catch (Throwable th) {
        }
    }

    @Override // android.app.Service
    public void onTaskRemoved(Intent intent) {
        if (enabled(this)) {
            scheduleRevival(this, CamProxy.ANNOUNCE_INTERVAL_MS);
        }
        super.onTaskRemoved(intent);
    }

    @Override // android.app.Service
    public void onDestroy() {
        alive = false;
        super.onDestroy();
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    private Notification buildNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager != null && notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel notificationChannel = new NotificationChannel(CHANNEL_ID, "Control resident", 1);
            notificationChannel.setDescription("Keeps Control in memory");
            notificationChannel.setShowBadge(false);
            notificationManager.createNotificationChannel(notificationChannel);
        }
        return new Notification.Builder(this, CHANNEL_ID).setSmallIcon(R.drawable.ic_notify_sync).setColor(Ui.alertColor()).setContentTitle("Control is resident").setContentText("Kept in memory · tap to open").setContentIntent(PendingIntent.getActivity(this, NOTIF_ID, new Intent(this, (Class<?>) MainActivity.class).addFlags(268435456), 201326592)).setOngoing(true).setCategory("service").build();
    }

    public static boolean batteryExempt(Context context) {
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            return powerManager != null && powerManager.isIgnoringBatteryOptimizations(context.getPackageName());
        } catch (Throwable th) {
            return false;
        }
    }

    public static String statusLine(Context context) {
        String str;
        if (!enabled(context)) {
            return "Off";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(alive ? "Resident" : "Starting…");
        try {
            Debug.MemoryInfo memoryInfo = new Debug.MemoryInfo();
            Debug.getMemoryInfo(memoryInfo);
            int totalPss = memoryInfo.getTotalPss();
            if (totalPss > 0) {
                sb.append(" · ").append(totalPss / 1024).append(" MB");
            }
        } catch (Throwable th) {
        }
        try {
            ActivityManager.RunningAppProcessInfo runningAppProcessInfo = new ActivityManager.RunningAppProcessInfo();
            ActivityManager.getMyMemoryState(runningAppProcessInfo);
            sb.append(" · importance ").append(runningAppProcessInfo.importance);
        } catch (Throwable th2) {
        }
        if (batteryExempt(context)) {
            str = " · battery exempt";
        } else {
            str = " · not battery-exempt";
        }
        sb.append(str);
        return sb.toString();
    }
}
