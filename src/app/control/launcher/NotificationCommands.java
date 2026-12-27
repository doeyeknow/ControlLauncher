/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.service.notification.StatusBarNotification;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class NotificationCommands {
    private static final String CHANNEL = "control-commands";
    private static final Set<String> COMMAND_WORDS = new HashSet();
    static final long LOCKOUT_MS = 900000;
    static final int MAX_FAILS = 5;
    static final int NOTIF_ID_CALL = 4303;
    static final int NOTIF_ID_REPLY = 4302;
    static final int NOTIF_ID_RING = 4301;
    static final int RING_SECONDS = 60;
    private static final Handler handler;
    private static MediaPlayer ringPlayer;
    private static Runnable ringTimeout;
    private static int savedAlarmVolume;
    private static int savedRingerMode;
    private static final Set<String> seen;
    private static volatile boolean torchStop;
    private static Thread torchThread;

    public enum Result {
        NOT_COMMAND,
        ACCEPTED,
        REJECTED
    }

    static {
        String[] strArr = {"STATUS", "QUIET", "LOUD", BridgeControl.ORIGIN_FILTER, "TUNE", "LOCATE", "LOCK", "WIPE", "CONFIRM", "RING", "CALL"};
        for (int i = 0; i < 11; i++) {
            COMMAND_WORDS.add(strArr[i]);
        }
        seen = new HashSet();
        savedAlarmVolume = -1;
        savedRingerMode = -1;
        handler = new Handler(Looper.getMainLooper());
    }

    private NotificationCommands() {
    }

    public static boolean enabled(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_NOTIF_CMD_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_NOTIF_CMD_ENABLED, z).apply();
    }

    public static boolean passcodeSet(Context context) {
        return !Prefs.get(context).getString(Prefs.KEY_NOTIF_CMD_HASH, "").isEmpty();
    }

    public static void setPasscode(Context context, String str) {
        byte[] bArr = new byte[16];
        new SecureRandom().nextBytes(bArr);
        String strHex = hex(bArr);
        Prefs.get(context).edit().putString(Prefs.KEY_NOTIF_CMD_SALT, strHex).putString(Prefs.KEY_NOTIF_CMD_HASH, hash(strHex, str)).putInt(Prefs.KEY_NOTIF_CMD_FAILS, 0).putLong(Prefs.KEY_NOTIF_CMD_LOCKOUT_UNTIL, 0L).apply();
    }

    public static void clearPasscode(Context context) {
        Prefs.get(context).edit().remove(Prefs.KEY_NOTIF_CMD_SALT).remove(Prefs.KEY_NOTIF_CMD_HASH).putBoolean(Prefs.KEY_NOTIF_CMD_ENABLED, false).apply();
    }

    public static long lockoutUntil(Context context) {
        return Prefs.get(context).getLong(Prefs.KEY_NOTIF_CMD_LOCKOUT_UNTIL, 0L);
    }

    public static String lastCommand(Context context) {
        return Prefs.get(context).getString(Prefs.KEY_NOTIF_CMD_LAST, "");
    }

    public static Set<String> allowedApps(Context context) {
        Set<String> stringSet = Prefs.get(context).getStringSet(Prefs.KEY_NOTIF_CMD_APPS, null);
        return stringSet == null ? new HashSet() : new HashSet(stringSet);
    }

    public static void setAllowedApps(Context context, Set<String> set) {
        Prefs.get(context).edit().putStringSet(Prefs.KEY_NOTIF_CMD_APPS, set).apply();
    }

    private static boolean passcodeMatches(Context context, String str) {
        SharedPreferences sharedPreferences = Prefs.get(context);
        String string = sharedPreferences.getString(Prefs.KEY_NOTIF_CMD_HASH, "");
        String string2 = sharedPreferences.getString(Prefs.KEY_NOTIF_CMD_SALT, "");
        if (string.isEmpty() || str == null) {
            return false;
        }
        return MessageDigest.isEqual(string.getBytes(StandardCharsets.UTF_8), hash(string2, str).getBytes(StandardCharsets.UTF_8));
    }

    private static String hash(String str, String str2) {
        try {
            return hex(MessageDigest.getInstance("SHA-256").digest((str + ":" + str2).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return "";
        }
    }

    private static String hex(byte[] bArr) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bArr) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        return sb.toString();
    }

    public static Result onNotification(Context context, StatusBarNotification statusBarNotification, String str, String str2, String str3) {
        boolean z;
        Context applicationContext = context.getApplicationContext();
        if (!enabled(applicationContext) || !passcodeSet(applicationContext)) {
            return Result.NOT_COMMAND;
        }
        Set<String> setAllowedApps = allowedApps(applicationContext);
        if (!setAllowedApps.isEmpty() && !setAllowedApps.contains(str)) {
            return Result.NOT_COMMAND;
        }
        Iterator<String> it = candidateTexts(statusBarNotification).iterator();
        while (it.hasNext()) {
            String[] withPrefix = parseWithPrefix(it.next());
            if (withPrefix != null) {
                String str4 = withPrefix[0];
                String str5 = withPrefix[1];
                String upperCase = str5.split("\\s+")[0].toUpperCase(Locale.US);
                if (COMMAND_WORDS.contains(upperCase)) {
                    String str6 = statusBarNotification.getKey() + "|" + statusBarNotification.getPostTime();
                    synchronized (seen) {
                        if (seen.contains(str6)) {
                            return Result.ACCEPTED;
                        }
                        seen.add(str6);
                        if (seen.size() > 200) {
                            seen.clear();
                        }
                        long jCurrentTimeMillis = System.currentTimeMillis();
                        if (jCurrentTimeMillis < lockoutUntil(applicationContext)) {
                            SmsControl.logDetailed(applicationContext, "Notification", senderOf(str2, str3), upperCase, str, "", "Refused — notification commands locked out after repeated wrong passcodes");
                            return Result.REJECTED;
                        }
                        if (!passcodeMatches(applicationContext, str4)) {
                            int i = Prefs.get(applicationContext).getInt(Prefs.KEY_NOTIF_CMD_FAILS, 0) + 1;
                            SharedPreferences.Editor editorPutInt = Prefs.get(applicationContext).edit().putInt(Prefs.KEY_NOTIF_CMD_FAILS, i);
                            if (i < 5) {
                                z = false;
                            } else {
                                z = true;
                            }
                            if (z) {
                                editorPutInt.putLong(Prefs.KEY_NOTIF_CMD_LOCKOUT_UNTIL, jCurrentTimeMillis + 900000).putInt(Prefs.KEY_NOTIF_CMD_FAILS, 0);
                            }
                            editorPutInt.apply();
                            SmsControl.logDetailed(applicationContext, "Notification", senderOf(str2, str3), upperCase, str, "", "Rejected — wrong passcode (failure " + i + " of 5)" + (z ? "; locked out 15 minutes" : ""));
                            OwnLog.log(applicationContext, "Notification commands", "Wrong-passcode " + upperCase + " attempt from " + str2 + (z ? " — locked out 15 minutes" : ""));
                            return Result.REJECTED;
                        }
                        Prefs.get(applicationContext).edit().putInt(Prefs.KEY_NOTIF_CMD_FAILS, 0).apply();
                        String strSenderOf = senderOf(str2, str3);
                        Prefs.get(applicationContext).edit().putString(Prefs.KEY_NOTIF_CMD_LAST, new SimpleDateFormat("MMM d, h:mm a", Locale.US).format(new Date(jCurrentTimeMillis)) + " — " + str5.toUpperCase(Locale.US) + " via " + strSenderOf).apply();
                        SmsControl.handleAuthenticated(applicationContext, strSenderOf, str5, "Notification");
                        return Result.ACCEPTED;
                    }
                }
            }
        }
        return Result.NOT_COMMAND;
    }

    private static String senderOf(String str, String str2) {
        String strTrim = str2 == null ? "" : str2.trim();
        return strTrim.isEmpty() ? str : str + " · " + strTrim;
    }

    private static List<String> candidateTexts(StatusBarNotification statusBarNotification) {
        ArrayList arrayList = new ArrayList();
        try {
            Notification notification = statusBarNotification.getNotification();
            if (notification != null && notification.extras != null) {
                Bundle bundle = notification.extras;
                addText(arrayList, bundle.getCharSequence("android.text"));
                addText(arrayList, bundle.getCharSequence("android.bigText"));
                CharSequence[] charSequenceArray = bundle.getCharSequenceArray("android.textLines");
                if (charSequenceArray != null) {
                    for (CharSequence charSequence : charSequenceArray) {
                        addText(arrayList, charSequence);
                    }
                }
                Parcelable[] parcelableArray = bundle.getParcelableArray("android.messages");
                if (parcelableArray != null && parcelableArray.length > 0) {
                    Parcelable parcelable = parcelableArray[parcelableArray.length - 1];
                    if (parcelable instanceof Bundle) {
                        addText(arrayList, ((Bundle) parcelable).getCharSequence("text"));
                    }
                }
                return arrayList;
            }
            return arrayList;
        } catch (Exception e) {
            return arrayList; // M2: jadx dropped return on catch road
        }
    }

    private static void addText(List<String> list, CharSequence charSequence) {
        if (charSequence == null) {
            return;
        }
        String strTrim = charSequence.toString().trim();
        if (strTrim.isEmpty() || list.contains(strTrim)) {
            return;
        }
        list.add(strTrim);
    }

    private static String[] parse(String str) {
        if (str == null) {
            return null;
        }
        String[] strArrSplit = str.trim().split("\\s+", 2);
        if (strArrSplit.length == 2) {
            return strArrSplit;
        }
        return null;
    }

    static String[] parseWithPrefix(String str) {
        int iIndexOf;
        String[] strArr = parse(str);
        if ((strArr == null || !COMMAND_WORDS.contains(strArr[1].split("\\s+")[0].toUpperCase(Locale.US))) && str != null && (iIndexOf = str.indexOf(": ")) > 0 && iIndexOf <= 40) {
            return parse(str.substring(iIndexOf + 2));
        }
        return strArr;
    }

    public static synchronized String ring(Context context) {
        final Context applicationContext = context.getApplicationContext();
        stopRing(applicationContext, false);
        try {
            AudioManager audioManager = (AudioManager) applicationContext.getSystemService("audio");
            if (audioManager != null) {
                savedAlarmVolume = audioManager.getStreamVolume(4);
                savedRingerMode = audioManager.getRingerMode();
                try {
                    audioManager.setRingerMode(2);
                } catch (Exception e) {
                }
                audioManager.setStreamVolume(4, audioManager.getStreamMaxVolume(4), 0);
            }
            Uri defaultUri = RingtoneManager.getDefaultUri(4);
            if (defaultUri == null) {
                defaultUri = RingtoneManager.getDefaultUri(1);
            }
            ringPlayer = new MediaPlayer();
            ringPlayer.setAudioAttributes(new AudioAttributes.Builder().setUsage(4).setContentType(4).build());
            ringPlayer.setDataSource(applicationContext, defaultUri);
            ringPlayer.setLooping(true);
            ringPlayer.prepare();
            ringPlayer.start();
            Vibrator vibrator = (Vibrator) applicationContext.getSystemService("vibrator");
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 600, 300, 600, 300}, 0));
            }
            startTorch(applicationContext);
            postRingNotification(applicationContext);
            try {
                Intent intent = new Intent(applicationContext, (Class<?>) RingCommandActivity.class);
                intent.addFlags(268435456);
                applicationContext.startActivity(intent);
            } catch (Exception e2) {
            }
            ringTimeout = new Runnable() { // from class: app.control.launcher.NotificationCommands$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    NotificationCommands.stopRing(applicationContext, true);
                }
            };
            handler.postDelayed(ringTimeout, 60000L);
        } catch (Exception e3) {
            stopRing(applicationContext, false);
            return "Ring failed: " + e3.getMessage();
        }
        return "Ringing loud for 60 seconds or until dismissed on the phone";
    }

    public static synchronized void stopRing(Context context, boolean z) {
        Context applicationContext = context.getApplicationContext();
        if (ringTimeout != null) {
            handler.removeCallbacks(ringTimeout);
            ringTimeout = null;
        }
        boolean z2 = ringPlayer != null;
        if (ringPlayer != null) {
            try {
                ringPlayer.stop();
            } catch (Exception e) {
            }
            ringPlayer.release();
            ringPlayer = null;
        }
        try {
            Vibrator vibrator = (Vibrator) applicationContext.getSystemService("vibrator");
            if (vibrator != null) {
                vibrator.cancel();
            }
        } catch (Exception e2) {
        }
        stopTorch(applicationContext);
        if (z2) {
            try {
                AudioManager audioManager = (AudioManager) applicationContext.getSystemService("audio");
                if (audioManager != null && savedAlarmVolume >= 0) {
                    audioManager.setStreamVolume(4, savedAlarmVolume, 0);
                }
                if (audioManager != null && savedRingerMode >= 0) {
                    audioManager.setRingerMode(savedRingerMode);
                }
            } catch (Exception e3) {
            }
            NotificationManager notificationManager = (NotificationManager) applicationContext.getSystemService("notification");
            if (notificationManager != null) {
                notificationManager.cancel(NOTIF_ID_RING);
            }
            if (z) {
                OwnLog.log(applicationContext, "Notification commands", "RING ended (timeout or dismissed)");
            }
        }
        savedAlarmVolume = -1;
        savedRingerMode = -1;
    }

    public static boolean isRinging() {
        return ringPlayer != null;
    }

    private static void startTorch(final Context context) {
        stopTorch(context);
        torchStop = false;
        torchThread = new Thread(new Runnable() { // from class: app.control.launcher.NotificationCommands$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                NotificationCommands.lambda$startTorch$1(context);
            }
        }, "command-ring-torch");
        torchThread.setDaemon(true);
        torchThread.start();
    }

    static /* synthetic */ void lambda$startTorch$1(Context context) {
        String str;
        try {
            CameraManager cameraManager = (CameraManager) context.getSystemService("camera");
            if (cameraManager == null) {
                return;
            }
            String[] cameraIdList = cameraManager.getCameraIdList();
            int length = cameraIdList.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    str = null;
                    break;
                }
                str = cameraIdList[i];
                if (Boolean.TRUE.equals((Boolean) cameraManager.getCameraCharacteristics(str).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    break;
                } else {
                    i++;
                }
            }
            if (str == null) {
                return;
            }
            boolean z = false;
            while (!torchStop) {
                z = !z;
                try {
                    cameraManager.setTorchMode(str, z);
                    Thread.sleep(400L);
                } catch (Exception e) {
                    return;
                }
            }
            try {
                cameraManager.setTorchMode(str, false);
            } catch (Exception e2) {
            }
        } catch (Exception e3) {
        }
    }

    private static void stopTorch(Context context) {
        torchStop = true;
        if (torchThread != null) {
            torchThread.interrupt();
            torchThread = null;
        }
        try {
            CameraManager cameraManager = (CameraManager) context.getSystemService("camera");
            if (cameraManager != null) {
                for (String str : cameraManager.getCameraIdList()) {
                    if (Boolean.TRUE.equals((Boolean) cameraManager.getCameraCharacteristics(str).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                        cameraManager.setTorchMode(str, false);
                        return;
                    }
                }
            }
        } catch (Exception e) {
        }
    }

    public static String call(Context context, String str) {
        Context applicationContext = context.getApplicationContext();
        String strReplaceAll = str != null ? str.replaceAll("[\\s\\-().]", "") : "";
        if (!strReplaceAll.matches("\\+?[0-9]{7,15}")) {
            return "Ignored — CALL needs a number of 7–15 digits (optional leading +)";
        }
        boolean z = true;
        boolean z2 = applicationContext.checkSelfPermission("android.permission.CALL_PHONE") == 0;
        Intent intent = new Intent(z2 ? "android.intent.action.CALL" : "android.intent.action.DIAL", Uri.parse("tel:" + Uri.encode(strReplaceAll)));
        intent.addFlags(268435456);
        try {
            applicationContext.startActivity(intent);
        } catch (Exception e) {
            z = false;
        }
        postCallNotification(applicationContext, strReplaceAll, z2);
        if (!z2) {
            return "Dialer opened for " + strReplaceAll + " — CALL_PHONE permission is off, so Control cannot place the call itself (grant it in Notification commands setup)";
        }
        if (z) {
            return "Calling " + strReplaceAll + " from this phone";
        }
        return "Call to " + strReplaceAll + " requested; tap the notification if it did not start";
    }

    private static NotificationManager manager(Context context) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
        if (notificationManager != null && notificationManager.getNotificationChannel(CHANNEL) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL, "Remote commands", 4));
        }
        return notificationManager;
    }

    private static boolean canPost(Context context) {
        return Build.VERSION.SDK_INT < 33 || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0;
    }

    public static boolean postReply(Context context, String str) {
        try {
            NotificationManager notificationManagerManager = manager(context);
            if (notificationManagerManager != null && canPost(context)) {
                notificationManagerManager.notify(NOTIF_ID_REPLY, new Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notify_info).setColor(Ui.alertColor()).setContentTitle("Control command").setContentText(str).setStyle(new Notification.BigTextStyle().bigText(str)).setAutoCancel(true).build());
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static void postRingNotification(Context context) {
        try {
            NotificationManager notificationManagerManager = manager(context);
            if (notificationManagerManager != null && canPost(context)) {
                PendingIntent broadcast = PendingIntent.getBroadcast(context, 1, new Intent(context, (Class<?>) RingStopReceiver.class), 201326592);
                Intent intent = new Intent(context, (Class<?>) RingCommandActivity.class);
                intent.addFlags(268435456);
                PendingIntent activity = PendingIntent.getActivity(context, 2, intent, 201326592);
                notificationManagerManager.notify(NOTIF_ID_RING, new Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notify_alarm).setColor(Ui.alertColor()).setContentTitle("Control is ringing this phone").setContentText("Remote RING command — tap Stop or open to dismiss").setCategory("alarm").setOngoing(true).setContentIntent(activity).setFullScreenIntent(activity, true).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause, "Stop ringing", broadcast).build()).build());
            }
        } catch (Exception e) {
        }
    }

    private static void postCallNotification(Context context, String str, boolean z) {
        try {
            NotificationManager notificationManagerManager = manager(context);
            if (notificationManagerManager != null && canPost(context)) {
                Intent intent = new Intent(z ? "android.intent.action.CALL" : "android.intent.action.DIAL", Uri.parse("tel:" + Uri.encode(str)));
                intent.addFlags(268435456);
                PendingIntent activity = PendingIntent.getActivity(context, 3, intent, 201326592);
                notificationManagerManager.notify(NOTIF_ID_CALL, new Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notify_call).setColor(Ui.alertColor()).setContentTitle("Control command: call " + str).setContentText("Tap if the call did not start").setCategory("call").setAutoCancel(true).setContentIntent(activity).setFullScreenIntent(activity, true).setTimeoutAfter(30000L).build());
            }
        } catch (Exception e) {
        }
    }

    public static class RingStopReceiver extends BroadcastReceiver {
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            NotificationCommands.stopRing(context, true);
        }
    }
}
