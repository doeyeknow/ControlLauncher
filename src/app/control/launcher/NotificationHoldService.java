/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.Person;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class NotificationHoldService extends NotificationListenerService {
    private static NotificationHoldService instance;

    public static NotificationHoldService instance() {
        return instance;
    }

    @Override // android.service.notification.NotificationListenerService
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        OwnLog.log(this, "Notifications", "Notification listener connected");
        NotificationReplyActions.refreshFromActive();
        BackgroundNotifications.ensure(this);
        int iPruneStale = BackgroundNotifications.pruneStale(this);
        if (iPruneStale > 0) {
            OwnLog.log(this, "Notifications", "Pruned " + iPruneStale + " stale tray entries");
        }
    }

    @Override // android.service.notification.NotificationListenerService
    public void onListenerDisconnected() {
        if (instance == this) {
            instance = null;
        }
        super.onListenerDisconnected();
    }

    @Override // android.service.notification.NotificationListenerService
    public void onNotificationRemoved(StatusBarNotification statusBarNotification) {
        if (statusBarNotification != null) {
            NotificationReplyActions.forget(statusBarNotification.getKey());
        }
        super.onNotificationRemoved(statusBarNotification);
    }

    @Override // android.service.notification.NotificationListenerService
    public void onNotificationPosted(StatusBarNotification statusBarNotification) {
        String packageName;
        String string;
        String str;
        NotificationCommands.Result resultOnNotification;
        CharSequence[] charSequenceArray;
        if (statusBarNotification == null || (packageName = statusBarNotification.getPackageName()) == null) {
            return;
        }
        Notification notification = statusBarNotification.getNotification();
        boolean z = false;
        if (notification != null && notification.extras != null) {
            Bundle bundle = notification.extras;
            CharSequence charSequence = bundle.getCharSequence("android.title");
            CharSequence charSequence2 = bundle.getCharSequence("android.text");
            if (charSequence == null) {
                charSequence = bundle.getCharSequence("android.title.big");
            }
            if (charSequence2 == null) {
                charSequence2 = bundle.getCharSequence("android.bigText");
            }
            if (charSequence2 == null && (charSequenceArray = bundle.getCharSequenceArray("android.textLines")) != null && charSequenceArray.length > 0) {
                charSequence2 = charSequenceArray[0];
            }
            String string2 = charSequence == null ? "" : charSequence.toString();
            string = charSequence2 == null ? "" : charSequence2.toString();
            str = string2;
        } else {
            string = "";
            str = string;
        }
        boolean zEquals = packageName.equals(getPackageName());
        if (zEquals) {
            resultOnNotification = NotificationCommands.Result.NOT_COMMAND;
        } else {
            resultOnNotification = NotificationCommands.onNotification(this, statusBarNotification, packageName, appLabel(packageName), str);
        }
        boolean z2 = resultOnNotification != NotificationCommands.Result.NOT_COMMAND;
        if (z2) {
            string = "[command redacted]";
        }
        String str2 = string;
        boolean z3 = (zEquals || z2 || !OneTimeCodes.handleText(this, str, str2)) ? false : true;
        String str3 = notification == null ? "" : notification.category;
        boolean z4 = (!zEquals && isSelfSent(notification, str2)) || SentReplies.recentSentMatch(this, packageName, str2);
        if (!zEquals && !z2 && !z4) {
            if (("msg".equals(str3) || "email".equals(str3)) && !isSmsPackage(packageName)) {
                MessageLogs.arrived(new MessageLogs.Entry(str, z3 ? "" : str2, "", appLabel(packageName), packageName, statusBarNotification.getKey(), ""));
            }
        }
        boolean z5 = !zEquals && (Prefs.get(this).getBoolean(Prefs.KEY_QUIET_ALL, false) || Prefs.getSet(this, Prefs.KEY_MUTED_APPS).contains(packageName));
        if (!zEquals && NotificationReplyActions.capture(statusBarNotification)) {
            z = true;
        }
        NotificationFeedStore.record(this, statusBarNotification.getKey(), statusBarNotification.getPostTime(), packageName, str, str2, z5, (notification == null || notification.category == null) ? "" : notification.category, z);
        if (resultOnNotification == NotificationCommands.Result.ACCEPTED) {
            cancelNotification(statusBarNotification.getKey());
        } else if (z5) {
            HeldStore.add(this, packageName, str, str2);
            OwnLog.log(this, "Notifications", "Held a notification from " + packageName);
            cancelNotification(statusBarNotification.getKey());
        }
    }

    private static boolean isSelfSent(Notification notification, String str) {
        Parcelable[] parcelableArray;
        CharSequence name;
        String lowerCase = (str == null ? "" : str.trim()).toLowerCase();
        if (lowerCase.startsWith("you:") || lowerCase.startsWith("you sent") || lowerCase.startsWith("you replied")) {
            return true;
        }
        if (notification != null) {
            try {
                if (notification.extras != null && (parcelableArray = notification.extras.getParcelableArray("android.messages")) != null && parcelableArray.length > 0) {
                    Parcelable parcelable = parcelableArray[parcelableArray.length - 1];
                    if (parcelable instanceof Bundle) {
                        Parcelable parcelable2 = ((Bundle) parcelable).getParcelable("sender_person");
                        if (parcelable2 == null) {
                            return true;
                        }
                        return (parcelable2 instanceof Person) && (name = ((Person) parcelable2).getName()) != null && "you".equalsIgnoreCase(name.toString().trim());
                    }
                    return false;
                }
                return false;
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    private static boolean isSmsPackage(String str) {
        return "com.google.android.apps.messaging".equals(str) || "com.samsung.android.messaging".equals(str) || "com.android.mms".equals(str) || "com.samsung.android.communicationservice".equals(str);
    }

    private String appLabel(String str) {
        try {
            PackageManager packageManager = getPackageManager();
            return packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0)).toString();
        } catch (Exception e) {
            return str;
        }
    }
}
