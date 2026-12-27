/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public class TorrentService extends Service {
    private static final String CHANNEL = "control-background";
    private static final int NOTIF_ID = 4207;

    static void start(Context context) {
        try {
            context.startForegroundService(new Intent(context, (Class<?>) TorrentService.class));
        } catch (Throwable th) {
        }
    }

    static void stop(Context context) {
        try {
            context.stopService(new Intent(context, (Class<?>) TorrentService.class));
        } catch (Throwable th) {
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL, "Torrent downloads", 1));
        }
        Notification notificationBuildNotification = buildNotification();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notificationBuildNotification, 1073741824);
            } else {
                startForeground(NOTIF_ID, notificationBuildNotification);
            }
        } catch (Throwable th) {
            stopSelf();
        }
    }

    private Notification buildNotification() {
        return new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_notify_download).setColor(Ui.alertColor()).setContentTitle("Control torrents").setContentText("Downloads are running").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) TorrentActivity.class), 201326592)).setOngoing(true).build();
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (!TorrentEngine.get(this).anyActive()) {
            stopSelf();
            return 2;
        }
        return 1;
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }
}
