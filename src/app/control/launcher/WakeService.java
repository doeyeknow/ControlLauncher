/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import java.util.HashSet;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONObject;

public class WakeService extends Service {
    private static final String ACTION_HEARTBEAT = "app.control.launcher.WAKE_HEARTBEAT";
    private static final String CALL_CHANNEL_ID = "control-calls";
    private static final long CALL_POLL_SCREEN_OFF_MS = 45000;
    private static final long CALL_POLL_SCREEN_ON_MS = 15000;
    private static final String CHANNEL_ID = "control-background";
    static final long HEARTBEAT_SCREEN_OFF_MS = 240000;
    static final long HEARTBEAT_SCREEN_ON_MS = 60000;
    private static final int INCOMING_ID = 8802;
    private static final int NOTIF_ID = 8810;
    public static volatile boolean connected;
    public static volatile long connectedSinceMs;
    public static volatile long heartbeatCount;
    public static volatile long lastCallCheckAtMs;
    public static volatile long lastEventAtMs;
    public static volatile long reconnectCount;
    public static volatile boolean serviceAlive;
    private static volatile WakeService instance;

    /** 3.388: FCM/data wake for incoming
     *  calls: check call signals now (an
     *  offer rings on the same road as the
     *  heartbeat poll; answer stays in
     *  CallActivity/Telecom). Data-only
     *  wake carries no content; fallback
     *  is the heartbeat call poll
     *  (15s screen-on / 45s screen-off).
     *  If the service is dead, reconcile
     *  tries to start it -- a high-
     *  priority FCM wake grants a brief
     *  background FGS-start exemption;
     *  force-stopped apps get neither. */
    public static void wakeCheckCalls(
            Context ctx) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null) return;
        WakeService inst = instance;
        if (inst != null && serviceAlive) {
            new Thread(() -> {
                try {
                    inst.checkCallsNow();
                } catch (Throwable t) {
                }
            }, "wake-check-calls").start();
        } else {
            reconcile(app);
        }
    }
    public static volatile long wakeEventCount;
    public static volatile long wakeLockHeldSinceMs;
    private BroadcastReceiver alarmReceiver;
    private PowerManager.WakeLock eventLock;
    private volatile long lastRxElapsed;
    private ConnectivityManager.NetworkCallback networkCallback;
    private volatile boolean running;
    private WakeSocket socket;
    private long sweepCount;
    private Thread worker;
    public static volatile String lastEventKind = "";
    public static volatile String lastDisconnectReason = "";
    private final Object lock = new Object();
    private final Set<String> seenCalls = new HashSet();

    public static boolean isConnected() {
        return serviceAlive && connected;
    }

    public static void reconcile(Context context) {
        try {
            Context applicationContext = context.getApplicationContext();
            if (!PowerSaver.isActive(applicationContext) && !GripDisplayService.quiesced) {
                applicationContext.startForegroundService(new Intent(applicationContext, (Class<?>) WakeService.class));
                return;
            }
            applicationContext.stopService(new Intent(applicationContext, (Class<?>) WakeService.class));
        } catch (Throwable th) {
        }
    }

    public static boolean batteryExempt(Context context) {
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService(PowerManager.class);
            return powerManager != null && powerManager.isIgnoringBatteryOptimizations(context.getPackageName());
        } catch (Throwable th) {
            return false;
        }
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            ensureChannels();
            startForeground(NOTIF_ID, buildNotification());
        } catch (Throwable th) {
        }
        serviceAlive = true;
        instance = this;
        // 3.389: background road for 5-digit migration
        // (throttled/single-flight inside).
        NumberMigration389.ensureFiveDigit(this);
        if (!this.running) {
            this.running = true;
            registerWakeSources();
            this.worker = new Thread(new Runnable() { // from class: app.control.launcher.WakeService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    WakeService.this.loop();
                }
            }, "wake-service");
            this.worker.setDaemon(true);
            this.worker.start();
        }
        return 1;
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.running = false;
        connected = false;
        serviceAlive = false;
        if (instance == this) instance = null;
        synchronized (this.lock) {
            this.lock.notifyAll();
        }
        WakeSocket wakeSocket = this.socket;
        this.socket = null;
        if (wakeSocket != null) {
            wakeSocket.close();
        }
        releaseEventLock();
        unregisterWakeSources();
        if (this.worker != null) {
            this.worker.interrupt();
        }
        super.onDestroy();
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void registerWakeSources() {
        try {
            this.alarmReceiver = new BroadcastReceiver() { // from class: app.control.launcher.WakeService.1
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    synchronized (WakeService.this.lock) {
                        WakeService.this.lock.notifyAll();
                    }
                }
            };
            registerReceiver(this.alarmReceiver, new IntentFilter(ACTION_HEARTBEAT));
        } catch (Throwable th) {
        }
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(ConnectivityManager.class);
            if (connectivityManager != null) {
                this.networkCallback = new ConnectivityManager.NetworkCallback() { // from class: app.control.launcher.WakeService.2
                    @Override // android.net.ConnectivityManager.NetworkCallback
                    public void onAvailable(Network network) {
                        WakeSocket wakeSocket = WakeService.this.socket;
                        if (wakeSocket != null && WakeService.connected) {
                            wakeSocket.close();
                        }
                        synchronized (WakeService.this.lock) {
                            WakeService.this.lock.notifyAll();
                        }
                    }
                };
                connectivityManager.registerDefaultNetworkCallback(this.networkCallback);
            }
        } catch (Throwable th2) {
        }
    }

    private void unregisterWakeSources() {
        try {
            if (this.alarmReceiver != null) {
                unregisterReceiver(this.alarmReceiver);
            }
        } catch (Throwable th) {
        }
        this.alarmReceiver = null;
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(ConnectivityManager.class);
            if (connectivityManager != null && this.networkCallback != null) {
                connectivityManager.unregisterNetworkCallback(this.networkCallback);
            }
        } catch (Throwable th2) {
        }
        this.networkCallback = null;
        try {
            AlarmManager alarmManager = (AlarmManager) getSystemService(AlarmManager.class);
            if (alarmManager != null) {
                alarmManager.cancel(heartbeatPendingIntent());
            }
        } catch (Throwable th3) {
        }
    }

    private PendingIntent heartbeatPendingIntent() {
        return PendingIntent.getBroadcast(this, 8811, new Intent(ACTION_HEARTBEAT).setPackage(getPackageName()), 201326592);
    }

    private void scheduleHeartbeatAlarm(long j) {
        try {
            AlarmManager alarmManager = (AlarmManager) getSystemService(AlarmManager.class);
            if (alarmManager == null) {
                return;
            }
            alarmManager.setAndAllowWhileIdle(2, SystemClock.elapsedRealtime() + j, heartbeatPendingIntent());
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loop() {
        Throwable th = null; // M1: jadx dropped catch-variable declaration
        String str;
        long jMin = 5000;
        while (this.running) {
            if (PowerSaver.isActive(this) || GripDisplayService.quiesced) {
                stopSelf();
                return;
            }
            WakeSocket wakeSocket = new WakeSocket(Profile.relaySeedBytes(this));
            this.socket = wakeSocket;
            try {
                RelayClient.ensureRegistered(this);
                wakeSocket.connect(new WakeSocket.Listener() { // from class: app.control.launcher.WakeService.3
                    @Override // app.control.launcher.WakeSocket.Listener
                    public void onText(String str2) {
                        WakeService.this.lastRxElapsed = SystemClock.elapsedRealtime();
                        WakeService.this.onSocketText(str2);
                    }

                    @Override // app.control.launcher.WakeSocket.Listener
                    public void onClosed(String str2) {
                        WakeService.lastDisconnectReason = str2;
                        synchronized (WakeService.this.lock) {
                            WakeService.this.lock.notifyAll();
                        }
                    }
                });
                connected = true;
                connectedSinceMs = System.currentTimeMillis();
                this.lastRxElapsed = SystemClock.elapsedRealtime();
                try {
                    updateNotification();
                    SubscriptionService.kickAll(this);
                    checkCallsNow();
                    heartbeatLoop(wakeSocket);
                    jMin = 5000;
                } catch (Throwable thM1) { th = thM1;
                    th = th;
                    jMin = 5000;
                    String simpleName = th.getClass().getSimpleName();
                    if (th.getMessage() != null) {
                        str = ": " + th.getMessage();
                    } else {
                        str = "";
                    }
                    lastDisconnectReason = simpleName + str;
                }
            } catch (Throwable th2) {
                th = th2;
            }
            connected = false;
            connectedSinceMs = 0L;
            if (this.socket == wakeSocket) {
                this.socket = null;
            }
            wakeSocket.close();
            updateNotification();
            if (!this.running) {
                return;
            }
            reconnectCount++;
            long jElapsedRealtime = SystemClock.elapsedRealtime() + jMin;
            while (this.running && SystemClock.elapsedRealtime() < jElapsedRealtime) {
                checkCallsNow();
                long j = screenOn() ? 15000L : CALL_POLL_SCREEN_OFF_MS;
                synchronized (this.lock) {
                    try {
                        this.lock.wait(Math.min(j, Math.max(1L, jElapsedRealtime - SystemClock.elapsedRealtime())));
                    } catch (InterruptedException e) {
                        return;
                    }
                }
                if (PowerSaver.isActive(this) || GripDisplayService.quiesced) {
                    stopSelf();
                    return;
                }
            }
            jMin = Math.min(jMin * 2, WatchdogPolicy.PING_INTERVAL_MS);
        }
    }

    private void heartbeatLoop(WakeSocket wakeSocket) {
        while (this.running && wakeSocket.isOpen()) {
            long j = screenOn() ? 60000L : HEARTBEAT_SCREEN_OFF_MS;
            scheduleHeartbeatAlarm(j);
            synchronized (this.lock) {
                try {
                    this.lock.wait(j);
                } catch (InterruptedException e) {
                    return;
                }
            }
            if (!this.running || !wakeSocket.isOpen()) {
                return;
            }
            if (PowerSaver.isActive(this) || GripDisplayService.quiesced) {
                stopSelf();
                return;
            }
            long jElapsedRealtime = SystemClock.elapsedRealtime() - this.lastRxElapsed;
            if (jElapsedRealtime > (j * 2) + 60000) {
                lastDisconnectReason = "no pong for " + (jElapsedRealtime / 1000) + "s";
                return;
            }
            try {
                wakeSocket.sendText(presenceFrame());
                heartbeatCount++;
                checkCallsNow();
                this.sweepCount++;
                if (this.sweepCount % ((long) (screenOn() ? 2 : 4)) == 0) {
                    SubscriptionService.kickAll(this);
                    SmsGateway386.pollQuiet(this);
                    ByoSms.syncQuiet(this);
                    Voicemail.syncQuiet(this);
                }
            } catch (Throwable th) {
                lastDisconnectReason = "heartbeat send failed";
                return;
            }
        }
    }

    private String presenceFrame() {
        try {
            boolean z = true;
            int i = Prefs.get(this).getInt("last_channel_number", 1);
            JSONObject jSONObjectSlot = Profile.slot(this, i);
            String strWalkieChannelId = RelayIds.walkieChannelId(RelayIds.wireNumber(i, jSONObjectSlot.optString("wireId", "")), Profile.isPrivate(jSONObjectSlot), jSONObjectSlot.optString("key", ""));
            if (strWalkieChannelId == null) {
                return "ping";
            }
            if (MessageNotifier.isWalkieChannelVisible(i)) {
                z = false;
            }
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_TYPE, "presence");
            jSONObject.put("channelId", strWalkieChannelId);
            jSONObject.put("state", z ? "background" : "tuned");
            jSONObject.put(AnnotatedPrivateKey.LABEL, Profile.isPrivate(jSONObjectSlot) ? jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, "") : "");
            return jSONObject.toString();
        } catch (Throwable th) {
            return "ping";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSocketText(String str) {
        if ("pong".equals(str)) {
            return;
        }
        try {
            JSONObject jSONObject = new JSONObject(str);
            String strOptString = jSONObject.optString(FinderChrome.SORT_TYPE, "");
            if ("hello".equals(strOptString)) {
                return;
            }
            lastEventAtMs = System.currentTimeMillis();
            lastEventKind = strOptString;
            wakeEventCount++;
            acquireEventLock("call".equals(strOptString) ? 60000L : 30000L);
            try {
                if ("message".equals(strOptString) || "channel-live".equals(strOptString)) {
                    if (SmsGateway386.channelId(this).equals(jSONObject.optString("channelId", ""))) {
                        SmsGateway386.pollQuiet(this);
                    }
                    SubscriptionService.onWakeChannel(this, jSONObject.optString("channelId", ""));
                } else if ("call".equals(strOptString)) {
                    checkCallsNow();
                } else if ("sms".equals(strOptString)) {
                    ByoSms.syncQuiet(this);
                    // 3.387 pool replies/status.
                    SmsGateway386.pollQuiet(this);
                } else if ("voicemail".equals(strOptString)) {
                    Voicemail.syncQuiet(this);
                } else if ("mms".equals(strOptString) || "sip".equals(strOptString) || "sms5".equals(strOptString)) {
                    MmscIms.syncQuiet(this);
                }
            } finally {
                new Thread(new Runnable() { // from class: app.control.launcher.WakeService$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        WakeService.this.lambda$onSocketText$0();
                    }
                }, "wake-lock-release").start();
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSocketText$0() {
        try {
            Thread.sleep(NotifyPolicy.TALKING_REFRESH_MS);
        } catch (InterruptedException e) {
        }
        releaseEventLock();
    }

    private void acquireEventLock(long j) {
        try {
            if (this.eventLock == null) {
                PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
                if (powerManager == null) {
                    return;
                }
                this.eventLock = powerManager.newWakeLock(1, "control:wake-event");
                this.eventLock.setReferenceCounted(false);
            }
            this.eventLock.acquire(j);
            wakeLockHeldSinceMs = SystemClock.elapsedRealtime();
        } catch (Throwable th) {
        }
    }

    private void releaseEventLock() {
        try {
            if (this.eventLock != null && this.eventLock.isHeld()) {
                this.eventLock.release();
            }
        } catch (Throwable th) {
        }
        wakeLockHeldSinceMs = 0L;
    }

    void checkCallsNow() {
        if (screenOn()) {
            DemoCall.sweepInbox(this);
        }
        lastCallCheckAtMs = System.currentTimeMillis();
        for (RelayCore.Signal signal : CallManager.pollInbox(this)) {
            if ("offer".equals(signal.kind)) {
                synchronized (this.seenCalls) {
                    if (this.seenCalls.add(signal.callId)) {
                        if (CallSession.inCall()) {
                            CallManager.sendSignal(this, signal.callId, signal.sender, "busy", "");
                            CallManager.recordMissedCall(this, signal.sender);
                        } else {
                            ring(signal);
                        }
                    }
                }
            } else {
                CallManager.stashSignal(signal);
            }
        }
    }

    private void ring(RelayCore.Signal signal) {
        acquireEventLock(60000L);
        try {
            TelecomCalls.ensureRegistered(this);
            String strDisplayName = DemoCall.displayName(this, signal.sender);
            String strSenderName = strDisplayName != null ? strDisplayName : ContactCard.senderName(this, signal.sender);
            if (TelecomCalls.ringIncoming(this, signal.callId, signal.sender, strSenderName, strDisplayName != null ? DemoCall.demoNumber(this) : "", signal.payload)) {
                return;
            }
            Intent intent = new Intent(this, (Class<?>) CallActivity.class);
            intent.putExtra("peer_pub", signal.sender);
            intent.putExtra("peer_name", strSenderName);
            intent.putExtra("outgoing", false);
            intent.putExtra("call_id", signal.callId);
            intent.putExtra("offer_payload", signal.payload);
            intent.addFlags(335544320);
            PendingIntent activity = PendingIntent.getActivity(this, 8803, intent, 201326592);
            Notification notificationBuild = new Notification.Builder(this, CALL_CHANNEL_ID).setContentTitle("Incoming call").setContentText(strSenderName + " is calling").setSmallIcon(R.drawable.ic_notify_call).setColor(Ui.alertColor()).setCategory("call").setFullScreenIntent(activity, true).setContentIntent(activity).setAutoCancel(true).build();
            NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.notify(INCOMING_ID, notificationBuild);
            }
            try {
                startActivity(intent);
            } catch (Throwable th) {
            }
        } catch (Throwable th2) {
        }
    }

    private boolean screenOn() {
        try {
            PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
            return powerManager == null || powerManager.isInteractive();
        } catch (Throwable th) {
            return true;
        }
    }

    private Notification buildNotification() {
        String str;
        Notification.Builder contentTitle = new Notification.Builder(this, CHANNEL_ID).setContentTitle("Control wake service");
        if (connected) {
            str = "Sleeping until a channel or call wakes it";
        } else {
            str = "Reconnecting to the relay…";
        }
        return contentTitle.setContentText(str).setSmallIcon(R.drawable.ic_notify_sync).setColor(Ui.alertColor()).setOngoing(true).build();
    }

    private void updateNotification() {
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.notify(NOTIF_ID, buildNotification());
            }
        } catch (Throwable th) {
        }
    }

    private void ensureChannels() {
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
            if (notificationManager == null) {
                return;
            }
            if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel notificationChannel = new NotificationChannel(CHANNEL_ID, "Wake service", 1);
                notificationChannel.setShowBadge(false);
                notificationManager.createNotificationChannel(notificationChannel);
            }
            if (notificationManager.getNotificationChannel(CALL_CHANNEL_ID) == null) {
                notificationManager.createNotificationChannel(new NotificationChannel(CALL_CHANNEL_ID, "Calls", 4));
            }
        } catch (Throwable th) {
        }
    }

    public static String stateLine(Context context) {
        if (!serviceAlive) {
            return "not running";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(connected ? "connected (sleeping between events)" : "disconnected, reconnecting with backoff");
        sb.append(", heartbeats ").append(heartbeatCount);
        sb.append(", wake events ").append(wakeEventCount);
        if (lastEventAtMs > 0) {
            sb.append(", last ").append(lastEventKind).append(StringUtils.SPACE).append(Math.max(0L, (System.currentTimeMillis() - lastEventAtMs) / 1000)).append("s ago");
        }
        if (!connected && !lastDisconnectReason.isEmpty()) {
            sb.append(", last drop: ").append(lastDisconnectReason);
        }
        sb.append(", battery exemption ").append(batteryExempt(context) ? "granted" : "NOT granted (doze may defer the socket)");
        return sb.toString();
    }
}
