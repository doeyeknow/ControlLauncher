/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public class SubscriptionService extends Service {
    public static final String ACTION_CHAT_MESSAGE = "app.control.launcher.CHAT_MESSAGE";
    public static final String ACTION_MESSAGE = "app.control.launcher.SUBSCRIPTION_MESSAGE";
    public static final String ACTION_STATE = "app.control.launcher.SUBSCRIPTION_STATE";
    private static final String CHANNEL_ID = "control-background";
    public static final String EXTRA_CHANNEL_ID = "channel_id";
    public static final String EXTRA_IDENTITY = "identity";
    public static final String EXTRA_NUMBER = "number";
    private static final int NOTIF_ID = 7;
    private static final int PRIME_MAX_PULLS = 5;
    private static final int PULL_LIMIT = 500;
    static final long SCREEN_OFF_MIN_WAIT_MS = 15000;
    public static volatile long currentWaitMs;
    private static volatile boolean kickPending;
    public static volatile long lastPollAtMs;
    public static volatile long pollCount;
    public static volatile boolean serviceAlive;
    private static volatile boolean sweepAllPending;
    public static volatile long wakeLockHeldSinceMs;
    private PowerManager.WakeLock listenLock;
    private LowDataSpeaker speaker;
    private Thread worker;
    private volatile boolean workerStop;
    private static final Map<String, SubscriptionPolicy.ChannelState> STATES = new ConcurrentHashMap();
    private static final Object WAKE = new Object();
    private static final Set<String> wakeChannels = Collections.synchronizedSet(new HashSet());
    private static volatile String foregroundChannelId = "";
    private static volatile String foregroundChatChannelId = "";
    private String presenceSig = "";
    private long presenceAt = 0;
    private int presenceCounter = 0;
    private final List<ChatTarget> presenceQueue = new ArrayList();
    private String relayPresenceSig = "";
    private long relayPresenceAt = 0;
    private long relayFetchAt = 0;

    public static void onWakeChannel(Context context, String str) {
        if (str != null && !str.isEmpty()) {
            wakeChannels.add(str);
        }
        kick(context);
    }

    public static void kickAll(Context context) {
        sweepAllPending = true;
        kick(context);
    }

    public static void setForegroundChannel(String str) {
        if (str == null) {
            str = "";
        }
        foregroundChannelId = str;
        synchronized (WAKE) {
            WAKE.notifyAll();
        }
    }

    public static boolean isForegroundChannel(String str) {
        return (str == null || str.isEmpty() || !str.equals(foregroundChannelId)) ? false : true;
    }

    public static void setForegroundChatChannel(String str) {
        if (str == null) {
            str = "";
        }
        foregroundChatChannelId = str;
        synchronized (WAKE) {
            WAKE.notifyAll();
        }
    }

    public static boolean isForegroundChatChannel(String str) {
        return (str == null || str.isEmpty() || !str.equals(foregroundChatChannelId)) ? false : true;
    }

    public static boolean hasSubscriptions(Context context) {
        return !ChannelSubscriptions.subscribed(context).isEmpty();
    }

    private static final class ChatTarget {
        final String channelId;
        final String keyB64;
        final byte[] keyBytes;
        final String peerPub;
        final String title;

        ChatTarget(String str, String str2, String str3, String str4) {
            this.channelId = str;
            this.keyB64 = str2;
            this.keyBytes = RelayIds.decodeKey(str2);
            this.title = str3;
            this.peerPub = str4;
        }
    }

    private static List<ChatTarget> buildChatTargets(Context context) {
        String strOptString;
        String strChatChannelId;
        String strDmChannelId;
        ArrayList arrayList = new ArrayList();
        HashSet hashSet = new HashSet();
        for (JSONObject jSONObject : Profile.contactList(context)) {
            String strOptString2 = jSONObject.optString("relayKey", "");
            String strOptString3 = jSONObject.optString("dmKey", "");
            if (!strOptString2.isEmpty() && !strOptString3.isEmpty() && (strDmChannelId = RelayIds.dmChannelId(strOptString3)) != null && hashSet.add(strDmChannelId)) {
                arrayList.add(new ChatTarget(strDmChannelId, strOptString3, jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), strOptString2));
            }
        }
        JSONArray jSONArrayChatChannels = Profile.chatChannels(context);
        for (int i = 0; i < jSONArrayChatChannels.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayChatChannels.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && (strChatChannelId = RelayIds.chatChannelId((strOptString = jSONObjectOptJSONObject.optString("key", "")))) != null && hashSet.add(strChatChannelId)) {
                arrayList.add(new ChatTarget(strChatChannelId, strOptString, jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "Chat"), ""));
            }
        }
        String strDmChannelId2 = RelayIds.dmChannelId(Profile.cardDmKey(context));
        if (strDmChannelId2 != null && hashSet.add(strDmChannelId2)) {
            arrayList.add(new ChatTarget(strDmChannelId2, Profile.cardDmKey(context), "Direct message", ""));
        }
        return arrayList;
    }

    public static boolean hasWork(Context context) {
        // 3.387: SMS gateway pool is work
        // too (no pairing), so pool inbox/
        // statuses poll in this loop even
        // with no subscriptions.
        return hasSubscriptions(context) || !buildChatTargets(context).isEmpty()
                || SmsGateway386.active(context);
    }

    public static SubscriptionPolicy.ChannelState channelState(String str) {
        SubscriptionPolicy.ChannelState channelState;
        return (str == null || (channelState = STATES.get(str)) == null) ? SubscriptionPolicy.ChannelState.UNKNOWN : channelState;
    }

    public static void reconcile(Context context) {
        Context applicationContext = context.getApplicationContext();
        Intent intent = new Intent(applicationContext, (Class<?>) SubscriptionService.class);
        WakeService.reconcile(applicationContext);
        if (PowerSaver.isActive(applicationContext) || GripDisplayService.quiesced) {
            try {
                applicationContext.stopService(intent);
            } catch (Exception e) {
            }
        } else if (hasWork(applicationContext)) {
            try {
                applicationContext.startForegroundService(intent);
            } catch (Exception e2) {
            }
        } else {
            try {
                applicationContext.stopService(intent);
            } catch (Exception e3) {
            }
        }
    }

    public static void kick(Context context) {
        Context applicationContext = context.getApplicationContext();
        if (PowerSaver.isActive(applicationContext) || GripDisplayService.quiesced || !hasWork(applicationContext)) {
            return;
        }
        synchronized (WAKE) {
            kickPending = true;
            WAKE.notifyAll();
        }
        try {
            applicationContext.startForegroundService(new Intent(applicationContext, (Class<?>) SubscriptionService.class));
        } catch (Exception e) {
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        if (PowerSaver.isActive(this) || GripDisplayService.quiesced) {
            stopSelf();
            return;
        }
        serviceAlive = true;
        DictStore.init(this);
        startForeground(7, buildNotification());
        try {
            PowerManager powerManager = (PowerManager) getSystemService("power");
            if (powerManager != null) {
                this.listenLock = powerManager.newWakeLock(1, "control:walkie-listening");
                this.listenLock.setReferenceCounted(false);
            }
        } catch (Exception e) {
        }
        this.speaker = new LowDataSpeaker(this);
        this.worker = new Thread(new Runnable() { // from class: app.control.launcher.SubscriptionService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SubscriptionService.this.workerLoop();
            }
        }, "channel-subscriptions");
        this.worker.setDaemon(true);
        // 3.383: foreground-service worker above
        // background priority; live chunks must
        // not wait behind other apps' work.
        this.worker.setPriority(
                Thread.MAX_PRIORITY - 2);
        this.worker.start();
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            ((NotificationManager) getSystemService("notification")).notify(7, buildNotification());
            return 1;
        } catch (Exception e) {
            return 1;
        }
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.workerStop = true;
        try {
            if (this.listenLock != null && this.listenLock.isHeld()) {
                this.listenLock.release();
            }
        } catch (Exception e) {
        }
        this.listenLock = null;
        wakeLockHeldSinceMs = 0L;
        synchronized (WAKE) {
            WAKE.notifyAll();
        }
        if (this.worker != null) {
            this.worker.interrupt();
        }
        if (this.speaker != null) {
            this.speaker.shutdown();
        }
        serviceAlive = false;
        MessageNotifier.clearTalking(this);
        try {
            stopForeground(1);
        } catch (Exception e2) {
        }
        super.onDestroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Target {
        final String channelId;
        final String identity;
        final byte[] keyBytes;
        final int number;
        final boolean privateChannel;

        Target(int i, String str, String str2, byte[] bArr) {
            this(i, str, str2, bArr, false);
        }

        Target(int i, String str, String str2, byte[] bArr, boolean z) {
            this.number = i;
            this.identity = str;
            this.channelId = str2;
            this.keyBytes = bArr;
            this.privateChannel = z;
        }
    }

    private List<Target> buildTargets() {
        ArrayList arrayList = new ArrayList();
        Iterator<Integer> it = ChannelSubscriptions.subscribed(this).iterator();
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            JSONObject jSONObjectSlot = Profile.slot(this, iIntValue);
            String strWalkieChannelId = RelayIds.walkieChannelId(RelayIds.wireNumber(iIntValue, jSONObjectSlot.optString("wireId", "")), Profile.isPrivate(jSONObjectSlot), jSONObjectSlot.optString("key", ""));
            if (strWalkieChannelId != null) {
                arrayList.add(new Target(iIntValue, Profile.slotIdentity(jSONObjectSlot), strWalkieChannelId, Profile.isPrivate(jSONObjectSlot) ? RelayIds.decodeKey(jSONObjectSlot.optString("key", "")) : null, Profile.isPrivate(jSONObjectSlot)));
            }
        }
        return arrayList;
    }

    private String tunedChannelId() {
        int i = Prefs.get(this).getInt("last_channel_number", 1);
        JSONObject jSONObjectSlot = Profile.slot(this, i);
        return RelayIds.walkieChannelId(RelayIds.wireNumber(i, jSONObjectSlot.optString("wireId", "")), Profile.isPrivate(jSONObjectSlot), jSONObjectSlot.optString("key", ""));
    }

    private boolean screenOn() {
        try {
            PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
            return powerManager != null && powerManager.isInteractive();
        } catch (Throwable th) {
            return true;
        }
    }

    private boolean charging() {
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                return false;
            }
            int intExtra = intentRegisterReceiver.getIntExtra("status", -1);
            return intExtra == 2 || intExtra == 5;
        } catch (Throwable th) {
            return false;
        }
    }

    private void acquireListenLock() {
        try {
            if (this.listenLock != null && !this.listenLock.isHeld()) {
                this.listenLock.acquire(60000L);
                wakeLockHeldSinceMs = SystemClock.elapsedRealtime();
            }
        } catch (Throwable th) {
        }
    }

    private void releaseListenLock() {
        try {
            if (this.listenLock != null && this.listenLock.isHeld()) {
                this.listenLock.release();
            }
        } catch (Throwable th) {
        }
        wakeLockHeldSinceMs = 0L;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void workerLoop() {
        HashSet hashSet;
        HashSet hashSet2;
        boolean z;
        Integer num;
        HashSet hashSet3;
        boolean z2;
        Integer num2;
        String strTunedChannelId;
        HashSet hashSet4 = new HashSet();
        HashMap map = new HashMap();
        HashMap map2 = new HashMap();
        HashSet hashSet5 = new HashSet();
        HashSet hashSet6 = new HashSet();
        boolean z3 = false;
        Integer num3 = 0;
        int i = 0;
        int i2 = 0;
        while (!this.workerStop) {
            try {
                if ((screenOn() || charging()) && (strTunedChannelId = tunedChannelId()) != null) {
                    SfuWalkie.start(this, strTunedChannelId);
                }
            } catch (Exception e) {
            }
            List<Target> listBuildTargets = buildTargets();
            List<ChatTarget> listBuildChatTargets = buildChatTargets(this);
            // 3.387 gateway pool + legacy
            // paired channel poll,
            // bounded/throttled inside.
            SmsGateway386.pollNow(this);
            if (listBuildTargets.isEmpty() && listBuildChatTargets.isEmpty()
                    && !SmsGateway386.active(this)) {
                stopSelf();
                return;
            }
            ArrayList<Target> arrayList = new ArrayList();
            for (Target target : listBuildTargets) {
                if (!isForegroundChannel(target.channelId)) {
                    arrayList.add(target);
                }
            }
            ArrayList<ChatTarget> arrayList2 = new ArrayList();
            for (ChatTarget chatTarget : listBuildChatTargets) {
                if (!isForegroundChatChannel(chatTarget.channelId)) {
                    arrayList2.add(chatTarget);
                }
            }
            int size = arrayList2.size() + arrayList.size();
            if (size == 0) {
                acquireListenLock();
                try {
                    maybeSendPresence(listBuildChatTargets);
                    releaseListenLock();
                    currentWaitMs = screenOn() ? 1000L : NotifyPolicy.TALKING_REFRESH_MS;
                    synchronized (WAKE) {
                        if (!this.workerStop) {
                            try {
                                WAKE.wait(currentWaitMs);
                            } catch (InterruptedException e2) {
                            }
                        }
                    }
                    hashSet = hashSet5;
                    hashSet2 = hashSet6;
                    z = z3;
                    num = num3;
                } catch (Throwable th) {
                    releaseListenLock();
                    throw th;
                }
            } else {
                num = num3;
                hashSet = hashSet5;
                hashSet2 = hashSet6;
                long jMax = Math.max(SubscriptionPolicy.requestSpacingMs(size), SubscriptionPolicy.offlineBackoffMs(i));
                int[] iArrBatteryState = EnergyManager.batteryState(this);
                long jPollScale = jMax * ((long) EnergyPolicy.pollScale(iArrBatteryState[0], iArrBatteryState[1] == 1));
                if (!screenOn() && iArrBatteryState[1] != 1) {
                    jPollScale = Math.max(jPollScale, 15000L);
                }
                if (WakeService.isConnected()) {
                    jPollScale = screenOn() ? 90000L : 270000L;
                }
                // 3.379: while live walkie audio is
                // playing, poll fast or the jitter buffer
                // starves between wake kicks.
                if (LiveAudio379.active()) {
                    jPollScale = Math.min(jPollScale, 60L);
                }
                currentWaitMs = jPollScale;
                EnergyManager.tick(this);
                synchronized (WAKE) {
                    if (!kickPending && !this.workerStop) {
                        try {
                            WAKE.wait(jPollScale);
                        } catch (InterruptedException e3) {
                        }
                    }
                    kickPending = false;
                }
                if (!this.workerStop) {
                    MessageNotifier.talkingTick(this);
                    UpdateManager.onAppLaunch(this);
                    acquireListenLock();
                    if (wakeChannels.isEmpty() && !sweepAllPending && maybeSendPresence(listBuildChatTargets)) {
                        lastPollAtMs = System.currentTimeMillis();
                        pollCount++;
                        releaseListenLock();
                        z = false;
                    } else {
                        synchronized (wakeChannels) {
                            hashSet3 = new HashSet(wakeChannels);
                            wakeChannels.clear();
                        }
                        boolean z4 = sweepAllPending;
                        z = false;
                        sweepAllPending = false;
                        ArrayList<Target> arrayList3 = new ArrayList();
                        ArrayList<ChatTarget> arrayList4 = new ArrayList();
                        if (z4) {
                            arrayList3.addAll(arrayList);
                            arrayList4.addAll(arrayList2);
                        } else if (!hashSet3.isEmpty()) {
                            for (Target target2 : arrayList) {
                                if (hashSet3.contains(target2.channelId)) {
                                    arrayList3.add(target2);
                                }
                            }
                            for (ChatTarget chatTarget2 : arrayList2) {
                                if (hashSet3.contains(chatTarget2.channelId)) {
                                    arrayList4.add(chatTarget2);
                                }
                            }
                            if (arrayList3.isEmpty() && arrayList4.isEmpty()) {
                                releaseListenLock();
                            }
                        } else {
                            int i3 = i2 + 1;
                            int i4 = i2 % size;
                            if (i4 < arrayList.size()) {
                                arrayList3.add((Target) arrayList.get(i4));
                            } else {
                                arrayList4.add((ChatTarget) arrayList2.get(i4 - arrayList.size()));
                            }
                            i2 = i3;
                        }
                        boolean z5 = false;
                        boolean z6 = false;
                        for (Target target3 : arrayList3) {
                            Integer num4 = (Integer) map.get(target3.channelId);
                            if (num4 != null && !SubscriptionPolicy.shouldRetryBlocked(num4.intValue())) {
                                map.put(target3.channelId, Integer.valueOf(num4.intValue() + 1));
                            } else {
                                if (pollTarget(target3, hashSet4, map2)) {
                                    map.remove(target3.channelId);
                                    num2 = num;
                                    z5 = true;
                                } else {
                                    SubscriptionPolicy.ChannelState channelState = channelState(target3.channelId);
                                    if (channelState == SubscriptionPolicy.ChannelState.BLOCKED_NOT_MEMBER || channelState == SubscriptionPolicy.ChannelState.BLOCKED_NOT_FOUND) {
                                        num2 = num;
                                        map.put(target3.channelId, num2);
                                    } else if (channelState != SubscriptionPolicy.ChannelState.OFFLINE) {
                                        num2 = num;
                                    } else {
                                        num2 = num;
                                        z6 = true;
                                    }
                                }
                                num = num2;
                            }
                        }
                        Integer num5 = num;
                        for (ChatTarget chatTarget3 : arrayList4) {
                            // M2: jadx flattened the blocked gate (z2 uninitialized on
                            // the increment road, z5 = z2 overwriting earlier success,
                            // poll running even while blocked). Restored to mirror the
                            // Target loop above: blocked-and-not-retry-due only counts
                            // up; otherwise poll, success sets z5.
                            Integer num6 = (Integer) map.get(chatTarget3.channelId);
                            z2 = num6 == null || SubscriptionPolicy.shouldRetryBlocked(num6.intValue());
                            if (!z2) {
                                map.put(chatTarget3.channelId, Integer.valueOf(num6.intValue() + 1));
                            } else if (pollChatTarget(chatTarget3, hashSet2, hashSet)) {
                                map.remove(chatTarget3.channelId);
                                z5 = true;
                            } else {
                                SubscriptionPolicy.ChannelState channelState2 = channelState(chatTarget3.channelId);
                                if (channelState2 == SubscriptionPolicy.ChannelState.BLOCKED_NOT_MEMBER || channelState2 == SubscriptionPolicy.ChannelState.BLOCKED_NOT_FOUND) {
                                    map.put(chatTarget3.channelId, num5);
                                } else if (channelState2 == SubscriptionPolicy.ChannelState.OFFLINE) {
                                    z6 = true;
                                }
                            }
                        }
                        HashSet hashSet9 = hashSet;
                        HashSet hashSet10 = hashSet2;
                        lastPollAtMs = System.currentTimeMillis();
                        pollCount++;
                        releaseListenLock();
                        if (z5) {
                            i = 0;
                        } else if (z6) {
                            i++;
                        }
                        hashSet6 = hashSet10;
                        num3 = num5;
                        hashSet5 = hashSet9;
                        z3 = false;
                    }
                } else {
                    return;
                }
            }
            z3 = z;
            num3 = num;
            hashSet5 = hashSet;
            hashSet6 = hashSet2;
        }
    }

    private boolean pollTarget(Target target, Set<String> set, Map<String, Set<String>> map) {
        try {
            RelayCore relayCoreCore = RelayClient.core(this);
            long jCursor = RelayClient.cursor(this, target.channelId);
            boolean z = jCursor == 0 && !set.contains(target.channelId);
            try {
                RelayCore.PullResult pullResultPullMessages = relayCoreCore.pullMessages(target.channelId, jCursor, 500);
                if (z) {
                    for (int i = 1; pullResultPullMessages.messages.size() == 500 && i < 5; i++) {
                        RelayClient.setCursor(this, target.channelId, pullResultPullMessages.nextAfter);
                        pullResultPullMessages = relayCoreCore.pullMessages(target.channelId, pullResultPullMessages.nextAfter, 500);
                    }
                    RelayClient.setCursor(this, target.channelId, pullResultPullMessages.nextAfter);
                    set.add(target.channelId);
                } else {
                    RelayClient.setCursor(this, target.channelId, pullResultPullMessages.nextAfter);
                    ingest(target, pullResultPullMessages, map);
                }
                setState(target.channelId, SubscriptionPolicy.ChannelState.OK);
                return true;
            } catch (RelayCore.RelayException e) {
                if ("unregistered_device".equals(e.code)) {
                    RelayClient.ensureRegistered(this);
                    setState(target.channelId, SubscriptionPolicy.ChannelState.OFFLINE);
                    return false;
                }
                SubscriptionPolicy.ChannelState channelStateClassifyError = SubscriptionPolicy.classifyError(e.code);
                setState(target.channelId, channelStateClassifyError);
                if (channelStateClassifyError == SubscriptionPolicy.ChannelState.RATE_LIMITED) {
                    try {
                        Thread.sleep(60000L);
                    } catch (InterruptedException e2) {
                    }
                }
                return false;
            } catch (Exception e3) {
                setState(target.channelId, SubscriptionPolicy.ChannelState.OFFLINE);
                return false;
            }
        } catch (Exception e4) {
            setState(target.channelId, SubscriptionPolicy.ChannelState.OFFLINE);
            return false;
        }
    }

    private boolean onPullError(String str, Exception exc) {
        if (exc instanceof RelayCore.RelayException) {
            RelayCore.RelayException relayException = (RelayCore.RelayException) exc;
            if ("unregistered_device".equals(relayException.code)) {
                RelayClient.ensureRegistered(this);
                setState(str, SubscriptionPolicy.ChannelState.OFFLINE);
                return false;
            }
            SubscriptionPolicy.ChannelState channelStateClassifyError = SubscriptionPolicy.classifyError(relayException.code);
            setState(str, channelStateClassifyError);
            if (channelStateClassifyError == SubscriptionPolicy.ChannelState.RATE_LIMITED) {
                try {
                    Thread.sleep(60000L);
                } catch (InterruptedException e) {
                }
            }
            return false;
        }
        setState(str, SubscriptionPolicy.ChannelState.OFFLINE);
        return false;
    }

    private boolean pollChatTarget(ChatTarget chatTarget, Set<String> set, Set<String> set2) {
        try {
            RelayCore relayCoreCore = RelayClient.core(this);
            long jCursor = RelayClient.cursor(this, chatTarget.channelId);
            boolean z = !set.contains(chatTarget.channelId) && (jCursor == 0 || set2.contains(chatTarget.channelId));
            try {
                RelayCore.PullResult pullResultPullMessages = relayCoreCore.pullMessages(chatTarget.channelId, jCursor, 500);
                if (z) {
                    ingestChat(chatTarget, pullResultPullMessages, true);
                    RelayClient.setCursor(this, chatTarget.channelId, pullResultPullMessages.nextAfter);
                    for (int i = 1; pullResultPullMessages.messages.size() == 500 && i < 5; i++) {
                        pullResultPullMessages = relayCoreCore.pullMessages(chatTarget.channelId, pullResultPullMessages.nextAfter, 500);
                        ingestChat(chatTarget, pullResultPullMessages, true);
                        RelayClient.setCursor(this, chatTarget.channelId, pullResultPullMessages.nextAfter);
                    }
                    if (pullResultPullMessages.messages.size() == 500) {
                        set2.add(chatTarget.channelId);
                    } else {
                        set2.remove(chatTarget.channelId);
                        set.add(chatTarget.channelId);
                    }
                } else {
                    RelayClient.setCursor(this, chatTarget.channelId, pullResultPullMessages.nextAfter);
                    ingestChat(chatTarget, pullResultPullMessages, false);
                }
                setState(chatTarget.channelId, SubscriptionPolicy.ChannelState.OK);
                return true;
            } catch (Exception e) {
                return onPullError(chatTarget.channelId, e);
            }
        } catch (Exception e2) {
            setState(chatTarget.channelId, SubscriptionPolicy.ChannelState.OFFLINE);
            return false;
        }
    }

    private void ingestChat(ChatTarget chatTarget, RelayCore.PullResult pullResult, boolean z) {
        String strPreview;
        String strMyPub = RelayClient.myPub(this);
        Iterator<RelayCore.Msg> it = pullResult.messages.iterator();
        boolean z2 = false;
        RelayCore.Msg msg = null;
        ChatIngest.Decoded decoded = null;
        while (it.hasNext()) {
            RelayCore.Msg next = it.next();
            boolean zEquals = strMyPub.equals(next.sender);
            ChatIngest.Decoded decodedDecode = ChatIngest.decode(chatTarget.keyBytes, next.ciphertext);
            if (decodedDecode.card != null) {
                if (!zEquals) {
                    ContactCard.applyDetails(this, next.sender, CardDetails.fromJson(decodedDecode.card));
                }
            } else if (decodedDecode.presence != null) {
                if (!zEquals && !chatTarget.peerPub.isEmpty()) {
                    PresenceStore.put(this, next.sender, decodedDecode.presence);
                }
            } else {
                if (decodedDecode.dictResult != null) {
                    DictStore.noteReceived(chatTarget.channelId, decodedDecode.dictResult);
                }
                String str = strMyPub;
                Iterator<RelayCore.Msg> it2 = it;
                boolean zAppend = ChatStore.append(this, chatTarget.channelId, ChatStore.entry(next.clientMsgId, next.seq, next.sender, zEquals, parseRelayTs(next.createdAt), decodedDecode.text, decodedDecode.wire, decodedDecode.plainBytes, decodedDecode.coded, decodedDecode.wordNote, decodedDecode.undecryptable ? decodedDecode.ciphertext : null, decodedDecode.undecryptable, false, decodedDecode.invite == null ? null : decodedDecode.invite.toJson().toString()));
                if (zAppend) {
                    z2 = true;
                }
                if (zAppend && !zEquals) {
                    if (!z) {
                        String str2 = chatTarget.title;
                        if (decodedDecode.invite != null) {
                            strPreview = ChatIngest.preview(decodedDecode);
                        } else {
                            strPreview = decodedDecode.text;
                        }
                        MessageLogs.arrived(new MessageLogs.Entry(str2, strPreview, "", "", "", "", chatTarget.channelId));
                    }
                    decoded = decodedDecode;
                    msg = next;
                }
                strMyPub = str;
                it = it2;
            }
        }
        if (z2) {
            Intent intent = new Intent(ACTION_CHAT_MESSAGE);
            intent.setPackage(getPackageName());
            intent.putExtra(EXTRA_CHANNEL_ID, chatTarget.channelId);
            sendBroadcast(intent);
        }
        if (!z && msg != null) {
            MessageNotifier.notifyChat(this, chatTarget.channelId, chatTarget.title, chatTarget.keyB64, chatTarget.peerPub, ContactCard.senderName(this, msg.sender), ChatIngest.preview(decoded), ChatStore.dedupKey(msg.clientMsgId, msg.seq), false, false);
        }
    }

    /* JADX WARN: Code duplicated, block: B:31:0x00d5  */
    private boolean maybeSendPresence(List<ChatTarget> list) {
        String strOptString;
        long jCurrentTimeMillis = System.currentTimeMillis();
        int i = Prefs.get(this).getInt("last_channel_number", 1);
        JSONObject jSONObjectSlot = Profile.slot(this, i);
        boolean zIsPrivate = Profile.isPrivate(jSONObjectSlot);
        String strSlotIdentity = Profile.slotIdentity(jSONObjectSlot);
        boolean z = !MessageNotifier.isWalkieChannelVisible(i);
        String str = i + "|" + zIsPrivate + "|" + strSlotIdentity + "|" + z;
        maybePostRelayPresence(zIsPrivate, jSONObjectSlot, z, jCurrentTimeMillis);
        maybeFetchRelayPresence(jCurrentTimeMillis);
        if (this.presenceQueue.isEmpty() && (!str.equals(this.presenceSig) || jCurrentTimeMillis - this.presenceAt >= 60000)) {
            for (ChatTarget chatTarget : list) {
                if (!chatTarget.peerPub.isEmpty() && chatTarget.keyBytes != null) {
                    this.presenceQueue.add(chatTarget);
                }
            }
            this.presenceSig = str;
            this.presenceAt = jCurrentTimeMillis;
        }
        if (this.presenceQueue.isEmpty()) {
            return false;
        }
        ChatTarget chatTargetRemove = this.presenceQueue.remove(0);
        // M2: jadx left the non-private road outside the try (postMessage throws
        // Exception) and overwrote the member label with "" after the member loop.
        // Restored: private label only when the peer is a member, seal+post
        // best-effort in one try/catch for both roads.
        strOptString = "";
        if (zIsPrivate) {
            JSONArray jSONArrayOptJSONArray = jSONObjectSlot.optJSONArray("members");
            if (jSONArrayOptJSONArray != null) {
                for (int i3 = 0; i3 < jSONArrayOptJSONArray.length(); i3++) {
                    if (chatTargetRemove.peerPub.equals(jSONArrayOptJSONArray.optString(i3))) {
                        strOptString = jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, "");
                        break;
                    }
                }
            }
        }
        try {
            String strSeal = RelayCrypto.seal(chatTargetRemove.keyBytes, Presence.build(i, zIsPrivate, strSlotIdentity, strOptString, z, jCurrentTimeMillis).getBytes(StandardCharsets.UTF_8));
            RelayCore relayCoreCore = RelayClient.core(this);
            String str2 = chatTargetRemove.channelId;
            int i2 = this.presenceCounter;
            this.presenceCounter = i2 + 1;
            relayCoreCore.postMessage(str2, "presence:" + jCurrentTimeMillis + ":" + i2, strSeal);
        } catch (Exception e) {
        }
        return true;
    }

    private void maybePostRelayPresence(boolean z, JSONObject jSONObject, boolean z2, long j) {
        WalkieLiveFix.publishAll(this);
        String strTunedChannelId = tunedChannelId();
        if (strTunedChannelId == null) {
            return;
        }
        String str = "background";
        String str2 = strTunedChannelId + "|" + (z2 ? "background" : "tuned");
        if (str2.equals(this.relayPresenceSig) && j - this.relayPresenceAt < 60000) {
            return;
        }
        this.relayPresenceSig = str2;
        this.relayPresenceAt = j;
        String strOptString = z ? jSONObject.optString(AnnotatedPrivateKey.LABEL, "") : "";
        try {
            RelayCore relayCoreCore = RelayClient.core(this);
            if (!z2) {
                str = "tuned";
            }
            relayCoreCore.postPresence(strTunedChannelId, str, strOptString);
        } catch (Exception e) {
        }
    }

    private void maybeFetchRelayPresence(long j) {
        if (j - this.relayFetchAt < 60000) {
            return;
        }
        this.relayFetchAt = j;
        try {
            List<String> listWatchChannelIds = RelayPresence.watchChannelIds(this);
            if (!listWatchChannelIds.isEmpty()) {
                RelayPresence.putCache(RelayClient.core(this).getPresenceBulk(listWatchChannelIds));
            }
        } catch (Exception e) {
        }
    }

    private static long parseRelayTs(String str) {
        if (str == null || str.isEmpty()) {
            return System.currentTimeMillis();
        }
        try {
            return Instant.parse(str).toEpochMilli();
        } catch (Exception e) {
            return System.currentTimeMillis();
        }
    }

    private void setState(String str, SubscriptionPolicy.ChannelState channelState) {
        if (STATES.put(str, channelState) != channelState) {
            Intent intent = new Intent(ACTION_STATE);
            intent.setPackage(getPackageName());
            intent.putExtra(EXTRA_CHANNEL_ID, str);
            sendBroadcast(intent);
        }
    }

    private void ingest(final Target target, RelayCore.PullResult pullResult, Map<String, Set<String>> map) {
        Set<String> set;
        RelayIngest.Decoded decodedDecode;
        String str;
        Set<String> set2 = map.get(target.channelId);
        String str2 = "";
        if (set2 != null) {
            set = set2;
        } else {
            HashSet hashSet = new HashSet();
            Iterator<JSONObject> it = WalkieStore.thread(this, target.identity).iterator();
            while (it.hasNext()) {
                String strOptString = it.next().optString("cmid", "");
                if (!strOptString.isEmpty()) {
                    hashSet.add(strOptString);
                }
            }
            map.put(target.channelId, hashSet);
            set = hashSet;
        }
        String strMyPub = RelayClient.myPub(this);
        for (RelayCore.Msg msg : pullResult.messages) {
            if (msg.clientMsgId.isEmpty() || set.add(msg.clientMsgId)) {
                if (!WalkieStore.hasCmid(this, target.identity, msg.clientMsgId) && (decodedDecode = RelayIngest.decode(target.keyBytes, msg.ciphertext)) != null) {
                    if (decodedDecode.live != null) {
                        ingestLive(target, msg, decodedDecode, strMyPub);
                    } else {
                        String strRelayArrivalBid = BridgeRule.relayArrivalBid(msg.clientMsgId, decodedDecode.relayed);
                        if (!BridgeRule.entryWithBid(WalkieStore.thread(this, target.identity), strRelayArrivalBid)) {
                            boolean zEquals = strMyPub.equals(msg.sender);
                            String strMyName = zEquals ? myName() : ContactCard.senderName(this, msg.sender);
                            String str3 = msg.sender;
                            if (decodedDecode.isText) {
                                DictStore.noteReceived(target.channelId, new WordDict.Result(decodedDecode.text, decodedDecode.wordNote, decodedDecode.adopted));
                            }
                            final JSONObject jSONObjectEntry = WalkieStore.entry(decodedDecode.isText ? "text" : WalkieMode.STORE_VOICE, strMyName, decodedDecode.isText ? decodedDecode.text : str2, "", decodedDecode.samples, "Internet", zEquals, SentReplies.SENT);
                            RelayIngest.stampEntry(jSONObjectEntry, msg, decodedDecode);
                            if (decodedDecode.relayed != null) {
                                BridgeRule.stampRelayedEntry(jSONObjectEntry, decodedDecode.relayed);
                                try {
                                    jSONObjectEntry.put("viaPub", msg.sender);
                                } catch (Exception e) {
                                }
                                strMyName = decodedDecode.relayed.origName;
                                str = decodedDecode.relayed.origPub;
                            } else {
                                BridgeRule.stampBid(jSONObjectEntry, strRelayArrivalBid);
                                str = str3;
                            }
                            WalkieStore.append(this, target.identity, jSONObjectEntry);
                            broadcastMessage(target);
                            boolean muted381 = WalkieChannel381.isMuted(this, target.number);
                            if (!zEquals && !muted381) {
                                MessageNotifier.notifyWalkieVariant330(this, target.number, channelLabel(target.number), strMyName, decodedDecode.isText ? previewText(decodedDecode.text) : null, msg.clientMsgId.isEmpty() ? strRelayArrivalBid : msg.clientMsgId, false, target.privateChannel ? 1 : 0);
                            }
                            if (decodedDecode.isText && !zEquals && !muted381) {
                                speakEntry(target, jSONObjectEntry, strMyName, str, decodedDecode.text);
                            }
                            if (!decodedDecode.isText && !muted381 && VoiceAutoplay.shouldAutoplay(true, zEquals, false, false, true)) {
                                VoicePlayer.playAdpcmMax(this, decodedDecode.plain, decodedDecode.samples, new Runnable() { // from class: app.control.launcher.SubscriptionService$$ExternalSyntheticLambda1
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        SubscriptionService.this.lambda$ingest$0(jSONObjectEntry, target);
                                    }
                                });
                            }
                            str2 = str2;
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ingest$0(JSONObject jSONObject, Target target) {
        if (HistoryRule.markPlayed(jSONObject)) {
            WalkieStore.saveNow(this);
            broadcastMessage(target);
        }
    }

    private void ingestLive(final Target target, RelayCore.Msg msg, RelayIngest.Decoded decoded, String str) {
        if (str.equals(msg.sender)) {
            return;
        }
        LiveRelay.Result resultAdd = LiveRelay.shared().add(target.channelId, msg.sender, decoded.live);
        boolean muted381 = WalkieChannel381.isMuted(this, target.number);
        if (!muted381) {
            PrivateWalkie271.playBackgroundLive(this, resultAdd, decoded, msg.sender, target.number);
        }
        String strSenderName = ContactCard.senderName(this, msg.sender);
        if (resultAdd.accepted && !resultAdd.duplicate && !muted381) {
            MessageNotifier.talkingChunkVariant330(this, target.number, channelLabel(target.number), strSenderName, decoded.live.spurtId, target.privateChannel ? 1 : 0);
            // 3.383: popup over other apps.
            WalkiePopup383.talking(this, target.number,
                    channelLabel(target.number),
                    strSenderName,
                    target.privateChannel);
            if (VoiceAutoplay.shouldRaiseVolume(false, false, false)) {
                VoicePlayer.raiseToMax(this);
            }
        }
        if (resultAdd.complete && !muted381) {
            MessageNotifier.talkingEndVariant330(this, target.number, strSenderName, decoded.live.spurtId, target.privateChannel ? 1 : 0);
            WalkiePopup383.ended(target.number);
        }
        if (!resultAdd.complete || resultAdd.duplicate || resultAdd.assembled == null) {
            return;
        }
        String strFinalCmid = LiveRelay.finalCmid(decoded.live.spurtId);
        if (WalkieStore.hasCmid(this, target.identity, strFinalCmid)) {
            return;
        }
        String strRelayArrivalBid = BridgeRule.relayArrivalBid(strFinalCmid, null);
        if (!BridgeRule.entryWithBid(WalkieStore.thread(this, target.identity), strRelayArrivalBid)) {
            String strSenderName2 = ContactCard.senderName(this, msg.sender);
            byte[] assembled379 = resultAdd.assembled;
            int totalSamples379 = resultAdd.totalSamples;
            LiveRelay.Converted conv380 =
                    LiveRelay.assembledToStored(resultAdd);
            if (conv380 != null) {
                assembled379 = conv380.adpcm16k;
                totalSamples379 = conv380.samples16k;
            } else if (decoded.live.rate == 8000) {
                byte[] conv = LiveRelay.assembledTo16k(assembled379, totalSamples379);
                if (conv != null) {
                    assembled379 = conv;
                    totalSamples379 = totalSamples379 * 2;
                }
            }
            final byte[] assembledFinal379 = assembled379;
            final int totalSamplesFinal379 = totalSamples379;
            final JSONObject jSONObjectEntry = WalkieStore.entry(WalkieMode.STORE_VOICE, strSenderName2, "", "", totalSamples379, "Internet", false, SentReplies.SENT);
            RelayIngest.stampLiveFinal(jSONObjectEntry, msg, assembled379, decoded.live.spurtId);
            BridgeRule.stampBid(jSONObjectEntry, strRelayArrivalBid);
            WalkieStore.append(this, target.identity, jSONObjectEntry);
            broadcastMessage(target);
            if (!muted381) {
                MessageNotifier.notifyWalkieVariant330(this, target.number, channelLabel(target.number), strSenderName2, null, strFinalCmid, false, target.privateChannel ? 1 : 0);
            }
            boolean zShouldAutoplay = !muted381 && VoiceAutoplay.shouldAutoplay(true, false, resultAdd.duplicate, false, true);
            if (PrivateWalkie271.wasLivePlayed(decoded)) {
                zShouldAutoplay = false;
            }
            if (zShouldAutoplay) {
                VoicePlayer.playAdpcmMax(this, assembledFinal379, totalSamplesFinal379, new Runnable() { // from class: app.control.launcher.SubscriptionService$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        SubscriptionService.this.lambda$ingestLive$1(jSONObjectEntry, target);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ingestLive$1(JSONObject jSONObject, Target target) {
        if (HistoryRule.markPlayed(jSONObject)) {
            WalkieStore.saveNow(this);
            broadcastMessage(target);
        }
    }

    private String channelLabel(int i) {
        return Profile.slot(this, i).optString(AnnotatedPrivateKey.LABEL, "");
    }

    private static String previewText(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.replace('\n', ' ').trim();
        if (strTrim.length() <= 120) {
            return strTrim;
        }
        return strTrim.substring(0, Voicemail.MAX_SECONDS) + "…";
    }

    private void speakEntry(final Target target, final JSONObject jSONObject, String str, String str2, String str3) {
        VoiceProfile voiceProfileVoiceForSenderName;
        if (this.speaker != null && jSONObject.optString("wdNote", "").isEmpty()) {
            if (str2 != null && !str2.isEmpty()) {
                voiceProfileVoiceForSenderName = Profile.voiceForSenderKey(this, str2);
            } else {
                voiceProfileVoiceForSenderName = Profile.voiceForSenderName(this, str);
            }
            this.speaker.speak(this, str3, voiceProfileVoiceForSenderName, false, new Runnable() { // from class: app.control.launcher.SubscriptionService$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    SubscriptionService.this.lambda$speakEntry$2(jSONObject, target);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$speakEntry$2(JSONObject jSONObject, Target target) {
        if (HistoryRule.markPlayed(jSONObject)) {
            WalkieStore.saveNow(this);
            broadcastMessage(target);
        }
    }

    private String myName() {
        return Profile.displayName(this);
    }

    private void broadcastMessage(Target target) {
        Intent intent = new Intent(ACTION_MESSAGE);
        intent.setPackage(getPackageName());
        intent.putExtra(EXTRA_IDENTITY, target.identity);
        intent.putExtra(EXTRA_NUMBER, target.number);
        sendBroadcast(intent);
    }

    private Notification buildNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Channel subscriptions", 1));
        }
        Intent intent = new Intent(this, (Class<?>) MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_PAGE, -2);
        PendingIntent activity = PendingIntent.getActivity(this, 0, intent, 201326592);
        int size = ChannelSubscriptions.subscribed(this).size();
        int size2 = buildChatTargets(this).size();
        return new Notification.Builder(this, CHANNEL_ID).setContentTitle("Listening for messages").setContentText("Watching " + size + (size == 1 ? " subscribed channel" : " subscribed channels") + " and " + size2 + (size2 == 1 ? " conversation" : " conversations") + ". New messages notify you; Quiet silences alerts and read-aloud.").setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(activity).setOngoing(true).build();
    }
}
