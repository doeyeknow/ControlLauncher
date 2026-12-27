/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

public class PsiphonShareService extends Service {
    private static final String CHANNEL = "control-background";

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
        if (notificationManager != null && notificationManager.getNotificationChannel(CHANNEL) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL, "Psiphon hotspot share", 1));
        }
        startForeground(4711, new Notification.Builder(this, CHANNEL).setContentTitle("Sharing Psiphon hotspot").setContentText(PsiphonShare.ssid + " — proxy " + PsiphonShare.gatewayIp + ":18080").setSmallIcon(R.drawable.ic_notify_upload).setColor(Ui.alertColor()).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) PsiphonShareActivity.class), 67108864)).setOngoing(true).build());
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        return 1;
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }
}
