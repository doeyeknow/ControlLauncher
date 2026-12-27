/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.IBinder;

public class CallEngineService extends Service {
    public static final String ACTION_END = "app.control.launcher.CALL_END";
    private static final String CHANNEL = "ongoing-calls-min";
    public static final String EXTRA_CALL_ID = "call_id";
    public static final String EXTRA_OFFER = "offer_payload";
    public static final String EXTRA_OUTGOING = "outgoing";
    public static final String EXTRA_PEER_NAME = "peer_name";
    public static final String EXTRA_PEER_PUB = "peer_pub";
    public static final String EXTRA_TELECOM = "telecom";
    public static final String EXTRA_VIDEO = "video";
    private static final int NOTIF_ID = 8819;

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        String stringExtra;
        int i3;
        if (intent != null && ACTION_END.equals(intent.getAction())) {
            CallSession callSessionActive = CallSession.active();
            if (callSessionActive != null) {
                callSessionActive.endLocal();
            }
            stopSelf();
            return 2;
        }
        String str = "Control user";
        if (intent == null) {
            stringExtra = "Control user";
        } else {
            stringExtra = intent.getStringExtra("peer_name");
        }
        if (stringExtra != null && !stringExtra.isEmpty()) {
            str = stringExtra;
        }
        boolean z = false;
        boolean z2 = intent != null && intent.getBooleanExtra("video", false);
        if (intent != null && intent.getBooleanExtra("telecom", false)) {
            z = true;
        }
        ensureChannel();
        Notification notificationBuildNotification = buildNotification(intent, str, z2, z);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                if (z2 && CallSession.hasMediaPermissions(this, true)) {
                    i3 = AudioModem.CHIME_FUNDAMENTAL;
                } else {
                    i3 = 132;
                }
                startForeground(NOTIF_ID, notificationBuildNotification, i3);
            } else {
                startForeground(NOTIF_ID, notificationBuildNotification);
            }
        } catch (Throwable th) {
            OwnLog.log(this, "Call", "engine foreground failed: " + String.valueOf(th));
            try {
                startForeground(NOTIF_ID, notificationBuildNotification);
            } catch (Throwable th2) {
            }
        }
        return 2;
    }

    private Notification buildNotification(Intent intent, String str, boolean z, boolean z2) {
        String str2;
        Intent intent2 = new Intent(this, (Class<?>) CallActivity.class);
        if (intent != null) {
            intent2.putExtra("call_id", intent.getStringExtra("call_id"));
            intent2.putExtra("peer_pub", intent.getStringExtra("peer_pub"));
            intent2.putExtra("peer_name", str);
            intent2.putExtra("video", z);
            intent2.putExtra("outgoing", intent.getBooleanExtra("outgoing", true));
            intent2.putExtra("offer_payload", intent.getStringExtra("offer_payload"));
            intent2.putExtra("telecom", z2);
        }
        intent2.addFlags(335544320);
        PendingIntent activity = PendingIntent.getActivity(this, 8812, intent2, 201326592);
        PendingIntent service = PendingIntent.getService(this, 8813, new Intent(this, (Class<?>) CallEngineService.class).setAction(ACTION_END), 201326592);
        if (z) {
            str2 = "Video call — tap to view video (stock phone app can't show it)";
        } else if (z2) {
            str2 = "Call in progress — controls are in the stock phone app";
        } else {
            str2 = "Call in progress";
        }
        return new Notification.Builder(this, CHANNEL).setContentTitle((z ? "Video call — " : "Voice call — ") + str).setContentText(str2).setSmallIcon(R.drawable.ic_notify_call).setColor(Ui.alertColor()).setCategory("call").setOngoing(true).setContentIntent(activity).addAction(new Notification.Action.Builder((Icon) null, "End call", service).build()).build();
    }

    private void ensureChannel() {
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
            if (notificationManager != null && notificationManager.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel notificationChannel = new NotificationChannel(CHANNEL, "Ongoing calls", 1);
                notificationChannel.setDescription("Keeps a Control call running while the stock phone app shows the call controls");
                notificationManager.createNotificationChannel(notificationChannel);
            }
        } catch (Throwable th) {
        }
    }
}
