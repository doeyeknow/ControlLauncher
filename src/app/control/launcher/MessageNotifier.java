/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class MessageNotifier {
    public static final String CHANNEL_MESSAGES = "control-messages";
    public static final String CHANNEL_WALKIE = "control-walkie-activity";
    private static final int ID_BASE = 4200;
    private static final int ID_RANGE = 400;
    private static final int TALKING_ID = 4101;
    private static final NotifyPolicy.Seen seen = new NotifyPolicy.Seen();
    private static final NotifyPolicy.Talking talking = new NotifyPolicy.Talking();
    private static volatile String openChatChannelId = "";
    private static volatile int visibleWalkieChannel = 0;
    // 3.330 real Walkie activity registry
    // for main-menu mini numbers. Fed
    // only by actual talking chunks /
    // starts / ends and non-duplicate
    // message arrivals (tuned, mesh,
    // Bluetooth, subscribed background).
    // No presence counts, no fake glow.
    private static final long[]
            walkieActivityAt330 = new long[51];
    private static final long[]
            walkieTalkingUntil330 = new long[51];
    private static final int[]
            walkieActivityVariant330 =
            new int[51];
    static {
        java.util.Arrays.fill(
                walkieActivityVariant330, -1);
    }

    public static String
            walkieActivity330Marker() {
        return "walkie-mini-activity-3.330";
    }

    /** variant: 1 private, 0 public,
     *  -1 infer tuned identity. */
    public static void noteWalkieActivity330(
            Context context, int slot,
            int variant, boolean talking,
            boolean ended) {
        if (slot < 1 || slot > 50) return;
        long now = System.currentTimeMillis();
        int v = variant;
        if (v < 0 && context != null) {
            try {
                org.json.JSONObject s =
                        Profile.slot(context,
                                slot);
                v = Profile.isPrivate(s)
                        ? 1 : 0;
            } catch (Throwable ignored) {
                v = -1;
            }
        }
        synchronized (walkieActivityAt330) {
            walkieActivityAt330[slot] = now;
            walkieActivityVariant330[slot] = v;
            if (talking && !ended) {
                walkieTalkingUntil330[slot] =
                        now + 2500L;
            } else if (ended) {
                walkieTalkingUntil330[slot] =
                        Math.min(
                                walkieTalkingUntil330[slot],
                                now + 1200L);
            }
        }
    }

    /** Pure 3.330 glow intensity 0..1:
     *  talking pulses, recent activity
     *  fades over 9s, then dark. */
    public static float
            walkieGlow330(long now,
                    long activityAt,
                    long talkingUntil) {
        if (activityAt <= 0L) return 0f;
        if (now < talkingUntil) {
            double ph = (now % 900L)
                    / 900.0 * Math.PI * 2.0;
            return 0.78f + 0.22f
                    * (float) Math.sin(ph);
        }
        long age = now - activityAt;
        if (age < 0L || age >= 9000L) {
            return 0f;
        }
        return 0.68f * (1f - age / 9000f);
    }

    /** Glow for one mini item variant
     *  (privateItem true/false). */
    public static float walkieGlow330(
            int slot, boolean privateItem,
            long now) {
        if (slot < 1 || slot > 50) return 0f;
        synchronized (walkieActivityAt330) {
            int v =
                    walkieActivityVariant330[slot];
            if (v >= 0
                    && v != (privateItem
                            ? 1 : 0)) {
                return 0f;
            }
            return walkieGlow330(now,
                    walkieActivityAt330[slot],
                    walkieTalkingUntil330[slot]);
        }
    }

    private MessageNotifier() {
    }

    public static void setOpenChatChannel(String str) {
        if (str == null) {
            str = "";
        }
        openChatChannelId = str;
    }

    public static boolean isChatOpenVisible(String str) {
        return (str == null || str.isEmpty() || !str.equals(openChatChannelId)) ? false : true;
    }

    public static void setVisibleWalkieChannel(int i) {
        visibleWalkieChannel = i;
    }

    public static boolean isWalkieChannelVisible(int i) {
        return i > 0 && i == visibleWalkieChannel;
    }

    public static boolean canPost(Context context) {
        NotificationManager notificationManager;
        return (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0) && (notificationManager = (NotificationManager) context.getSystemService("notification")) != null && notificationManager.areNotificationsEnabled();
    }

    public static boolean quietAll(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_QUIET_ALL, false);
    }

    private static NotificationManager manager(Context context) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
        if (notificationManager == null) {
            return null;
        }
        if (notificationManager.getNotificationChannel(CHANNEL_MESSAGES) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_MESSAGES, "Messages", 4));
        }
        if (notificationManager.getNotificationChannel(CHANNEL_WALKIE) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_WALKIE, "Walkie activity", 3));
        }
        return notificationManager;
    }

    private static int idFor(String str) {
        return Math.floorMod(str == null ? 0 : str.hashCode(), 400) + ID_BASE;
    }

    public static void notifyChat(Context context, String str, String str2, String str3, String str4, String str5, String str6, String str7, boolean z, boolean z2) {
        NotificationManager notificationManagerManager;
        String str8;
        if (NotifyPolicy.decideMessage(z, !seen.claim("chat:" + str + ":" + str7), z2, isChatOpenVisible(str), quietAll(context), canPost(context)) == NotifyPolicy.Decision.NOTIFY && (notificationManagerManager = manager(context)) != null) {
            Intent intent = new Intent(context, (Class<?>) MainActivity.class);
            intent.setFlags(805306368);
            intent.putExtra(MainActivity.EXTRA_PAGE, -3);
            intent.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_ID, str);
            intent.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_KEY, str3);
            intent.putExtra(MainActivity.EXTRA_CHAT_NAME, str2);
            intent.putExtra(MainActivity.EXTRA_CHAT_PEER, str4);
            PendingIntent activity = PendingIntent.getActivity(context, idFor(str), intent, 201326592);
            if (str6 == null || str6.isEmpty()) {
                str8 = "New message";
            } else {
                str8 = (str5 == null || str5.isEmpty()) ? str6 : str5 + ": " + str6;
            }
            try {
                notificationManagerManager.notify(idFor(str), new Notification.Builder(context, CHANNEL_MESSAGES).setContentTitle((str2 == null || str2.isEmpty()) ? "Chat" : str2).setContentText(str8).setStyle(new Notification.BigTextStyle().bigText(str8)).setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(activity).setAutoCancel(true).build());
            } catch (Exception e) {
            }
        }
    }

    public static void notifySms(Context context, String str, String str2) {
        NotificationManager notificationManagerManager;
        try {
            if (!canPost(context) || quietAll(context) || (notificationManagerManager = manager(context)) == null) {
                return;
            }
            Intent intent = new Intent(context, (Class<?>) MessagesActivity.class);
            intent.setFlags(805306368);
            PendingIntent activity = PendingIntent.getActivity(context, idFor("sms:" + str), intent, 201326592);
            if (str2 == null || str2.isEmpty()) {
                str2 = "New message";
            }
            notificationManagerManager.notify(idFor("sms:" + str), new Notification.Builder(context, CHANNEL_MESSAGES).setContentTitle((str == null || str.isEmpty()) ? "Text message" : str).setContentText(str2).setStyle(new Notification.BigTextStyle().bigText(str2)).setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(activity).setAutoCancel(true).build());
        } catch (Exception e) {
        }
    }

    public static void notifyWalkie(Context context, int i, String str, String str2, String str3, String str4, boolean z) {
        notifyWalkieVariant330(context, i, str, str2, str3, str4, z, -1);
    }

    public static void notifyWalkieVariant330(Context context, int i, String str, String str2, String str3, String str4, boolean z, int variant330) {
        NotificationManager notificationManagerManager;
        boolean duplicate330 = !seen.claim("walkie:" + str4);
        if (!duplicate330) {
            noteWalkieActivity330(context, i,
                    variant330, false, false);
        }
        if (NotifyPolicy.decideMessage(z, duplicate330, false, isWalkieChannelVisible(i), quietAll(context), canPost(context)) == NotifyPolicy.Decision.NOTIFY && (notificationManagerManager = manager(context)) != null) {
            Intent intent = new Intent(context, (Class<?>) MainActivity.class);
            intent.setFlags(805306368);
            intent.putExtra(MainActivity.EXTRA_TUNE_CHANNEL, i);
            PendingIntent activity = PendingIntent.getActivity(context, idFor("walkie:" + i), intent, 201326592);
            String str5 = (str == null || str.isEmpty()) ? "Channel " + i : "Channel " + i + " — " + str;
            if (str3 == null) {
                str3 = (str2 == null || str2.isEmpty()) ? "Voice message" : str2 + " sent a voice message";
            } else if (str2 != null && !str2.isEmpty()) {
                str3 = str2 + ": " + str3;
            }
            try {
                notificationManagerManager.notify(idFor("walkie:" + i), new Notification.Builder(context, CHANNEL_MESSAGES).setContentTitle(str5).setContentText(str3).setStyle(new Notification.BigTextStyle().bigText(str3)).setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(activity).setAutoCancel(true).build());
            } catch (Exception e) {
            }
        }
    }

    private static String talkingKey(int i, String str, String str2) {
        if (str == null) {
            str = "";
        }
        if (str2 == null) {
            str2 = "";
        }
        return i + "|" + str + "|" + str2;
    }

    public static void talkingStart(Context context, int i, String str, String str2, String str3) {
        noteWalkieActivity330(context, i, -1,
                true, false);
        applyTalking(context, talking.onStart(talkingKey(i, str2, str3), System.currentTimeMillis(), quietAll(context), canPost(context)), i, str, str2);
    }

    public static void talkingChunk(Context context, int i, String str, String str2, String str3) {
        talkingChunkVariant330(context, i, str,
                str2, str3, -1);
    }

    public static void talkingChunkVariant330(Context context, int i, String str, String str2, String str3, int variant330) {
        noteWalkieActivity330(context, i,
                variant330, true, false);
        applyTalking(context, talking.onChunk(talkingKey(i, str2, str3), System.currentTimeMillis(), quietAll(context), canPost(context)), i, str, str2);
    }

    public static void talkingEnd(Context context, int i, String str, String str2) {
        talkingEndVariant330(context, i, str,
                str2, -1);
    }

    public static void talkingEndVariant330(Context context, int i, String str, String str2, int variant330) {
        noteWalkieActivity330(context, i,
                variant330, true, true);
        applyTalking(context, talking.onEnd(talkingKey(i, str, str2)), i, "", str);
    }

    public static void talkingTick(Context context) {
        NotificationManager notificationManagerManager;
        if (talking.tick(System.currentTimeMillis()) == NotifyPolicy.TalkingAction.CLEAR && (notificationManagerManager = manager(context)) != null) {
            try {
                notificationManagerManager.cancel(TALKING_ID);
            } catch (Exception e) {
            }
        }
    }

    public static void clearTalking(Context context) {
        synchronized (walkieActivityAt330) {
            java.util.Arrays.fill(
                    walkieTalkingUntil330, 0L);
        }
        talking.onEnd(talking.currentKey());
        NotificationManager notificationManagerManager = manager(context);
        if (notificationManagerManager != null) {
            try {
                notificationManagerManager.cancel(TALKING_ID);
            } catch (Exception e) {
            }
        }
    }

    private static void applyTalking(Context context, NotifyPolicy.TalkingAction talkingAction, int i, String str, String str2) {
        NotificationManager notificationManagerManager;
        if (talkingAction == NotifyPolicy.TalkingAction.NONE || (notificationManagerManager = manager(context)) == null) {
            return;
        }
        if (talkingAction == NotifyPolicy.TalkingAction.CLEAR) {
            try {
                notificationManagerManager.cancel(TALKING_ID);
                return;
            } catch (Exception e) {
                return;
            }
        }
        Intent intent = new Intent(context, (Class<?>) MainActivity.class);
        intent.setFlags(805306368);
        intent.putExtra(MainActivity.EXTRA_TUNE_CHANNEL, i);
        PendingIntent activity = PendingIntent.getActivity(context, TALKING_ID, intent, 201326592);
        if (str2 == null || str2.isEmpty()) {
            str2 = "Someone";
        }
        try {
            notificationManagerManager.notify(TALKING_ID, new Notification.Builder(context, CHANNEL_WALKIE).setContentTitle(str2 + " is talking").setContentText("On " + ((str == null || str.isEmpty()) ? "channel " + i : "channel " + i + " (" + str + ")")).setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(activity).setOngoing(true).setOnlyAlertOnce(true).setTimeoutAfter(20000L).build());
        } catch (Exception e2) {
        }
    }
}
