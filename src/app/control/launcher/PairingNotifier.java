/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

public final class PairingNotifier {
    static final String ACTION_CODE = "app.control.launcher.PAIRING_CODE";
    static final String CHANNEL_ID = "bridge-pairing";
    private static final long COOLDOWN_MS = 1800000;
    static final String KEY_CODE = "pairing_code";
    static final int NOTIF_ID = 8818;

    private PairingNotifier() {
    }

    public static boolean wirelessDebuggingOn(Context context) {
        try {
            return Settings.Global.getInt(context.getContentResolver(), AdbWifiBoot.SETTING, 0) == 1;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean pairingNeeded(Context context) {
        return !Prefs.get(context).getBoolean(Prefs.KEY_ADB_PAIRED, false);
    }

    public static boolean notificationsAllowed(Context context) {
        NotificationManager notificationManager;
        return (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0) && (notificationManager = (NotificationManager) context.getSystemService(NotificationManager.class)) != null && notificationManager.areNotificationsEnabled();
    }

    public static String statusLine(Context context) {
        if (!pairingNeeded(context)) {
            return "Paired — the bridge reconnects by itself";
        }
        if (!notificationsAllowed(context)) {
            return "Not paired — notifications are off for Control, so the code prompt can't post; pair in Deep view";
        }
        if (!wirelessDebuggingOn(context)) {
            return "Not paired — turn on Wireless debugging and Control will post a code prompt";
        }
        return "Not paired — code prompt posted; open “Pair device with pairing code” and type the code into the notification";
    }

    public static String maybePrompt(Context context, boolean z) {
        if (!pairingNeeded(context)) {
            return "Already paired — no code needed.";
        }
        if (!wirelessDebuggingOn(context)) {
            return "Wireless debugging is off — turn it on in Developer options, then Control can pair.";
        }
        if (!notificationsAllowed(context)) {
            return "Notifications are off for Control, so the code prompt can't post. Allow notifications, or pair with the dialog in Deep view.";
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        long j = Prefs.get(context).getLong(Prefs.KEY_PAIRING_PROMPT_AT, 0L);
        if (!z && jCurrentTimeMillis - j < 1800000) {
            return "Code prompt already posted — check notifications.";
        }
        Prefs.get(context).edit().putLong(Prefs.KEY_PAIRING_PROMPT_AT, jCurrentTimeMillis).apply();
        postInput(context, "Pair Control with this phone", "Open Developer options → Wireless debugging → “Pair device with pairing code”, then type the 6-digit code here.");
        return "Code prompt posted — type the pairing code into the notification.";
    }

    static void postInput(Context context, String str, String str2) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(NotificationManager.class);
        if (notificationManager == null) {
            return;
        }
        ensureChannel(notificationManager);
        notificationManager.notify(NOTIF_ID, new Notification.Builder(context, CHANNEL_ID).setSmallIcon(R.drawable.ic_notify_info).setColor(Ui.alertColor()).setContentTitle(str).setContentText(str2).setStyle(new Notification.BigTextStyle().bigText(str2)).setContentIntent(PendingIntent.getActivity(context, 1, new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"), 201326592)).addAction(new Notification.Action.Builder(android.R.drawable.ic_dialog_info, "Enter pairing code", PendingIntent.getBroadcast(context, 0, new Intent(context, (Class<?>) PairingReplyReceiver.class).setAction(ACTION_CODE), 167772160)).addRemoteInput(new RemoteInput.Builder(KEY_CODE).setLabel("Enter pairing code").build()).setAllowGeneratedReplies(false).build()).setOngoing(true).setCategory("service").build());
    }

    static void postResult(Context context, boolean z, String str, boolean z2) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(NotificationManager.class);
        if (notificationManager == null) {
            return;
        }
        ensureChannel(notificationManager);
        if (!z && z2) {
            postInput(context, "Pairing didn't finish", str + " Open a fresh pairing code and try again here.");
        } else {
            notificationManager.notify(NOTIF_ID, new Notification.Builder(context, CHANNEL_ID).setSmallIcon(R.drawable.ic_notify_info).setColor(Ui.alertColor()).setContentTitle(z ? "Paired" : "Pairing didn't finish").setContentText(str).setStyle(new Notification.BigTextStyle().bigText(str)).setAutoCancel(true).build());
        }
    }

    private static void ensureChannel(NotificationManager notificationManager) {
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Bridge pairing", 4));
        }
    }
}
