/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

final class BackgroundNotifications {
    static final String CHANNEL = "control-background";
    private static final String[] LEGACY = {"bridge-watchdog", "filter", "grip-display", "mesh-internet", "mesh-nat", "orientation-display", "overlay-ring", "psiphon-share", "channel-subscriptions", "torrents", "control-wake", "control-resident", "updates"};
    static final long STALE_MS = 21600000;

    private BackgroundNotifications() {
    }

    static void ensure(Context context) {
        if (context == null) {
            return;
        }
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService(NotificationManager.class);
            if (notificationManager == null) {
                return;
            }
            if (notificationManager.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel notificationChannel = new NotificationChannel(CHANNEL, "Control background", 1);
                notificationChannel.setDescription("Silent minimized notices for Control background services");
                notificationChannel.setShowBadge(false);
                notificationChannel.setSound(null, null);
                notificationChannel.enableVibration(false);
                notificationChannel.enableLights(false);
                notificationManager.createNotificationChannel(notificationChannel);
            }
            for (String str : LEGACY) {
                try {
                    notificationManager.deleteNotificationChannel(str);
                } catch (Throwable th) {
                }
            }
        } catch (Throwable th2) {
        }
    }

    static int pruneStale(NotificationListenerService notificationListenerService) {
        Notification notification;
        int i = 0;
        if (notificationListenerService == null) {
            return 0;
        }
        try {
            long jCurrentTimeMillis = System.currentTimeMillis() - STALE_MS;
            StatusBarNotification[] activeNotifications = notificationListenerService.getActiveNotifications();
            if (activeNotifications == null) {
                return 0;
            }
            int length = activeNotifications.length;
            int i2 = 0;
            while (i < length) {
                try {
                    StatusBarNotification statusBarNotification = activeNotifications[i];
                    if (statusBarNotification != null && statusBarNotification.isClearable() && statusBarNotification.getPostTime() <= jCurrentTimeMillis && ((notification = statusBarNotification.getNotification()) == null || (notification.flags & 2) == 0)) {
                        try {
                            notificationListenerService.cancelNotification(statusBarNotification.getKey());
                            i2++;
                        } catch (Throwable th) {
                        }
                    }
                    i++;
                } catch (Throwable th2) {
                    i = i2;
                }
            }
            return i2;
        } catch (Throwable th3) {
        }
        return i;
    }
}
