/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class NotificationReplyActions {
    private static final Map<String, Held> BY_KEY = new ConcurrentHashMap();

    public static final class Held {
        public final PendingIntent actionIntent;
        public final long capturedAt = System.currentTimeMillis();
        public final PendingIntent contentIntent;
        public final String notifKey;
        public final String pkg;
        public final RemoteInput[] remoteInputs;

        Held(String str, String str2, PendingIntent pendingIntent, RemoteInput[] remoteInputArr, PendingIntent pendingIntent2) {
            this.notifKey = str;
            this.pkg = str2;
            this.actionIntent = pendingIntent;
            this.remoteInputs = remoteInputArr;
            this.contentIntent = pendingIntent2;
        }

        public boolean hasReplyAction() {
            return (this.actionIntent == null || this.remoteInputs == null || this.remoteInputs.length <= 0) ? false : true;
        }
    }

    private NotificationReplyActions() {
    }

    public static boolean capture(StatusBarNotification statusBarNotification) {
        Notification notification;
        RemoteInput[] remoteInputs;
        boolean z;
        if (statusBarNotification == null || (notification = statusBarNotification.getNotification()) == null) {
            return false;
        }
        if (notification.actions == null) {
            if (notification.contentIntent == null) {
                return false;
            }
            BY_KEY.put(statusBarNotification.getKey(), new Held(statusBarNotification.getKey(), statusBarNotification.getPackageName(), null, null, notification.contentIntent));
            return false;
        }
        Notification.Action action = null;
        for (Notification.Action action2 : notification.actions) {
            if (action2 != null && action2.actionIntent != null && (remoteInputs = action2.getRemoteInputs()) != null && remoteInputs.length != 0) {
                int length = remoteInputs.length;
                int i = 0;
                while (true) {
                    if (i >= length) {
                        z = false;
                        break;
                    }
                    RemoteInput remoteInput = remoteInputs[i];
                    if (remoteInput == null || !remoteInput.getAllowFreeFormInput()) {
                        i++;
                    } else {
                        z = true;
                        break;
                    }
                }
                if (z) {
                    if (action == null) {
                        action = action2;
                    }
                    if (action2.getSemanticAction() == 1) {
                        action = action2;
                        break;
                    }
                } else {
                    continue;
                }
            }
        }
        if (action == null && notification.contentIntent == null) {
            return false;
        }
        BY_KEY.put(statusBarNotification.getKey(), new Held(statusBarNotification.getKey(), statusBarNotification.getPackageName(), action == null ? null : action.actionIntent, action != null ? action.getRemoteInputs() : null, notification.contentIntent));
        return action != null;
    }

    public static void forget(String str) {
        if (str != null) {
            BY_KEY.remove(str);
        }
    }

    public static Held get(String str) {
        if (str == null) {
            return null;
        }
        return BY_KEY.get(str);
    }

    public static Held getReply(String str) {
        Held held = get(str);
        if (held == null || !held.hasReplyAction()) {
            return null;
        }
        return held;
    }

    public static String openInPopup(Context context, Held held, Bundle bundle) {
        if (held == null || held.contentIntent == null) {
            return "No conversation link from the notification";
        }
        try {
            held.contentIntent.send(context, 0, new Intent(), null, null, null, bundle);
            return null;
        } catch (PendingIntent.CanceledException e) {
            forget(held.notifKey);
            return "That notification has expired";
        } catch (Exception e2) {
            return "Pop-up failed: " + e2.getClass().getSimpleName();
        }
    }

    public static void refreshFromActive() {
        NotificationHoldService notificationHoldServiceInstance = NotificationHoldService.instance();
        if (notificationHoldServiceInstance == null) {
            return;
        }
        try {
            StatusBarNotification[] activeNotifications = notificationHoldServiceInstance.getActiveNotifications();
            if (activeNotifications == null) {
                return;
            }
            for (StatusBarNotification statusBarNotification : activeNotifications) {
                if (statusBarNotification != null && !statusBarNotification.getPackageName().equals(notificationHoldServiceInstance.getPackageName())) {
                    capture(statusBarNotification);
                }
            }
        } catch (Exception e) {
        }
    }

    public static String send(Context context, Held held, String str) {
        if (held == null || !held.hasReplyAction()) {
            return "Reply action expired";
        }
        try {
            Intent intent = new Intent();
            Bundle bundle = new Bundle();
            for (RemoteInput remoteInput : held.remoteInputs) {
                if (remoteInput != null && remoteInput.getAllowFreeFormInput()) {
                    bundle.putCharSequence(remoteInput.getResultKey(), str);
                }
            }
            RemoteInput.addResultsToIntent(held.remoteInputs, intent, bundle);
            held.actionIntent.send(context, 0, intent);
            return null;
        } catch (PendingIntent.CanceledException e) {
            forget(held.notifKey);
            return "Reply action expired — the notification is gone";
        } catch (Exception e2) {
            return "Reply failed: " + e2.getClass().getSimpleName();
        }
    }
}
