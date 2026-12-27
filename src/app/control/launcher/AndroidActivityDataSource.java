/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AppOpsManager;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Process;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.BooleanUtils;
import org.json.JSONObject;

public final class AndroidActivityDataSource implements ActivityDataSource {
    private final Context context;

    public AndroidActivityDataSource(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override // app.control.launcher.ActivityDataSource
    public boolean hasUsageAccess() {
        try {
            AppOpsManager appOpsManager = (AppOpsManager) this.context.getSystemService("appops");
            return appOpsManager != null && appOpsManager.checkOpNoThrow("android:get_usage_stats", Process.myUid(), this.context.getPackageName()) == 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Override // app.control.launcher.ActivityDataSource
    public List<NotificationFeedStore.Entry> notifications() {
        return NotificationFeedStore.list(this.context);
    }

    @Override // app.control.launcher.ActivityDataSource
    public List<ActivityDataSource.AppUsage> appUsageToday() throws Exception {
        UsageStatsManager usageStatsManagerManager = manager();
        long jStartOfToday = startOfToday();
        List<UsageStats> listQueryUsageStats = usageStatsManagerManager.queryUsageStats(0, jStartOfToday, System.currentTimeMillis());
        HashMap<String, MutableUsage> map = new HashMap<>();
        if (listQueryUsageStats != null) {
            for (UsageStats usageStats : listQueryUsageStats) {
                if (usageStats.getLastTimeUsed() >= jStartOfToday || usageStats.getTotalTimeInForeground() > 0) {
                    MutableUsage mutableUsage = (MutableUsage) map.get(usageStats.getPackageName());
                    if (mutableUsage == null) {
                        mutableUsage = new MutableUsage();
                        map.put(usageStats.getPackageName(), mutableUsage);
                    }
                    mutableUsage.foregroundMs += usageStats.getTotalTimeInForeground();
                    mutableUsage.lastUsed = Math.max(mutableUsage.lastUsed, usageStats.getLastTimeUsed());
                }
            }
        }
        ArrayList arrayList = new ArrayList();
        for (Map.Entry entry : map.entrySet()) {
            if (((MutableUsage) entry.getValue()).foregroundMs > 0 || ((MutableUsage) entry.getValue()).lastUsed >= jStartOfToday) {
                arrayList.add(new ActivityDataSource.AppUsage((String) entry.getKey(), labelForPackage((String) entry.getKey()), ((MutableUsage) entry.getValue()).foregroundMs, ((MutableUsage) entry.getValue()).lastUsed));
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: app.control.launcher.AndroidActivityDataSource$$ExternalSyntheticLambda2
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(((ActivityDataSource.AppUsage) obj2).foregroundMs, ((ActivityDataSource.AppUsage) obj).foregroundMs);
            }
        });
        return arrayList;
    }

    @Override // app.control.launcher.ActivityDataSource
    public List<ActivityDataSource.Transition> transitionsToday() throws Exception {
        boolean z;
        UsageEvents usageEventsQueryEvents = manager().queryEvents(startOfToday(), System.currentTimeMillis());
        ArrayList arrayList = new ArrayList();
        UsageEvents.Event event = new UsageEvents.Event();
        while (usageEventsQueryEvents != null && usageEventsQueryEvents.hasNextEvent()) {
            usageEventsQueryEvents.getNextEvent(event);
            int eventType = event.getEventType();
            if (eventType == 1 || eventType == 2) {
                String packageName = event.getPackageName();
                if (packageName != null) {
                    long timeStamp = event.getTimeStamp();
                    String strLabelForPackage = labelForPackage(packageName);
                    if (eventType != 1) {
                        z = false;
                    } else {
                        z = true;
                    }
                    arrayList.add(new ActivityDataSource.Transition(timeStamp, packageName, strLabelForPackage, z));
                }
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: app.control.launcher.AndroidActivityDataSource$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(((ActivityDataSource.Transition) obj2).time, ((ActivityDataSource.Transition) obj).time);
            }
        });
        if (arrayList.size() > 120) {
            return new ArrayList(arrayList.subList(0, Voicemail.MAX_SECONDS));
        }
        return arrayList;
    }

    @Override // app.control.launcher.ActivityDataSource
    public List<ActivityDataSource.NetworkUsage> networkUsage(long j, long j2) throws Exception {
        NetworkStatsManager networkStatsManager = (NetworkStatsManager) this.context.getSystemService("netstats");
        if (networkStatsManager == null) {
            throw new Exception("Network stats are unavailable on this phone.");
        }
        LinkedHashMap<Integer, long[]> linkedHashMap = new LinkedHashMap<>();
        addNetworkType(networkStatsManager, 1, j, j2, linkedHashMap);
        addNetworkType(networkStatsManager, 0, j, j2, linkedHashMap);
        ArrayList arrayList = new ArrayList();
        for (Map.Entry<Integer, long[]> entry : linkedHashMap.entrySet()) {
            long j3 = entry.getValue()[0];
            long j4 = entry.getValue()[1];
            if (j3 + j4 > 0) {
                arrayList.add(new ActivityDataSource.NetworkUsage(uidLabelId(entry.getKey().intValue()), labelForUid(entry.getKey().intValue()), j3, j4));
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: app.control.launcher.AndroidActivityDataSource$$ExternalSyntheticLambda1
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(((ActivityDataSource.NetworkUsage) obj2).totalBytes(), ((ActivityDataSource.NetworkUsage) obj).totalBytes());
            }
        });
        return arrayList.size() > 60 ? new ArrayList(arrayList.subList(0, 60)) : arrayList;
    }

    private void addNetworkType(NetworkStatsManager networkStatsManager, int i, long j, long j2, Map<Integer, long[]> map) {
        NetworkStats networkStatsQuerySummary = null;
        try {
            networkStatsQuerySummary = networkStatsManager.querySummary(i, null, j, j2);
            NetworkStats.Bucket bucket = new NetworkStats.Bucket();
            while (networkStatsQuerySummary != null && networkStatsQuerySummary.hasNextBucket()) {
                networkStatsQuerySummary.getNextBucket(bucket);
                long[] jArr = map.get(Integer.valueOf(bucket.getUid()));
                if (jArr == null) {
                    jArr = new long[2];
                    map.put(Integer.valueOf(bucket.getUid()), jArr);
                }
                jArr[0] = jArr[0] + bucket.getRxBytes();
                jArr[1] = jArr[1] + bucket.getTxBytes();
            }
            if (networkStatsQuerySummary == null) {
                return;
            }
        } catch (Exception e) {
            if (networkStatsQuerySummary == null) {
                return;
            }
        } catch (Throwable th) {
            if (networkStatsQuerySummary != null) {
                networkStatsQuerySummary.close();
            }
            throw th;
        }
        networkStatsQuerySummary.close();
    }

    @Override // app.control.launcher.ActivityDataSource
    public List<String> ownStatus() {
        ArrayList arrayList = new ArrayList();
        boolean z = Prefs.get(this.context).getBoolean(Prefs.KEY_FILTER_ON, false);
        long j = Prefs.get(this.context).getLong(Prefs.KEY_BLOCKED_COUNT, 0L);
        String str = BooleanUtils.ON;
        arrayList.add("Ad filter VPN: " + (z ? BooleanUtils.ON : "off") + " · " + j + " DNS lookups blocked · resolver " + Prefs.upstreamDns(this.context));
        arrayList.add("Notification listener: " + (listenerEnabled() ? "connected by Android permission" : "access not granted") + " · " + NotificationFeedStore.count(this.context) + " notifications in timeline · " + HeldStore.count(this.context) + " held");
        arrayList.add("Notification mode: " + (Prefs.get(this.context).getBoolean(Prefs.KEY_QUIET_ALL, false) ? "QUIET — all notifications held" : "normal per-app muting"));
        arrayList.add("Relay chat: profile key " + Profile.relayShortFingerprint(this.context) + (Prefs.get(this.context).getBoolean(Prefs.KEY_RELAY_REGISTERED, false) ? " · registered with the relay" : " · not registered yet"));
        int i = Prefs.get(this.context).getInt("last_channel_number", 1);
        JSONObject jSONObjectSlot = Profile.slot(this.context, i);
        arrayList.add("Walkie-talkie: channel " + Profile.slotDisplayName(jSONObjectSlot) + " · " + TunerView.frequencyText(i) + " · " + Prefs.get(this.context).getString(Prefs.KEY_WALKIE_STATE, "no live local session reported"));
        arrayList.add("Walkie outbox on this channel: " + WalkieStore.outbox(this.context, Profile.slotIdentity(jSONObjectSlot)).size() + " queued text(s)");
        if (!Profile.smsControlEnabled(this.context)) {
            str = "off";
        }
        arrayList.add("Text control (SMS): " + str + " · " + SmsControl.entries(this.context).size() + " audited command(s) · authenticated, not encrypted");
        arrayList.add("App lock: " + (Prefs.get(this.context).getBoolean(Prefs.KEY_APP_LOCKED, false) ? "locked" : "unlocked"));
        arrayList.add("Profile: " + (Profile.exists(this.context) ? "present on this phone" : "not created yet"));
        arrayList.add("Deep shell bridge: " + Prefs.get(this.context).getString(Prefs.KEY_BRIDGE_STATE, "not checked yet — open Deep view"));
        return arrayList;
    }

    @Override // app.control.launcher.ActivityDataSource
    public List<OwnLog.Entry> ownLogs() {
        return OwnLog.entries(this.context);
    }

    private UsageStatsManager manager() throws Exception {
        UsageStatsManager usageStatsManager = (UsageStatsManager) this.context.getSystemService("usagestats");
        if (usageStatsManager == null) {
            throw new Exception("Usage stats are unavailable on this phone.");
        }
        if (!hasUsageAccess()) {
            throw new Exception("Usage access has not been granted.");
        }
        return usageStatsManager;
    }

    private boolean listenerEnabled() {
        String string = Settings.Secure.getString(this.context.getContentResolver(), "enabled_notification_listeners");
        if (string == null) {
            return false;
        }
        return string.contains(new ComponentName(this.context, (Class<?>) NotificationHoldService.class).flattenToString()) || string.contains(this.context.getPackageName());
    }

    private String labelForPackage(String str) {
        try {
            PackageManager packageManager = this.context.getPackageManager();
            CharSequence applicationLabel = packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0));
            return applicationLabel != null ? applicationLabel.toString() : str;
        } catch (Exception e) {
            return str;
        }
    }

    private String labelForUid(int i) {
        if (i == 0) {
            return "Android root / kernel accounting";
        }
        if (i == 1000) {
            return "Android system";
        }
        if (i == -4) {
            return "Removed apps";
        }
        if (i == -5) {
            return "Tethering";
        }
        try {
            String[] packagesForUid = this.context.getPackageManager().getPackagesForUid(i);
            if (packagesForUid != null && packagesForUid.length != 0) {
                ArrayList arrayList = new ArrayList();
                for (String str : packagesForUid) {
                    arrayList.add(labelForPackage(str));
                }
                return String.join(", ", arrayList);
            }
            return "UID " + i;
        } catch (Exception e) {
            return "UID " + i;
        }
    }

    private String uidLabelId(int i) {
        try {
            String[] packagesForUid = this.context.getPackageManager().getPackagesForUid(i);
            if (packagesForUid != null && packagesForUid.length > 0) {
                return String.join(", ", packagesForUid);
            }
        } catch (Exception e) {
        }
        return "uid " + i;
    }

    public static long startOfToday() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(11, 0);
        calendar.set(12, 0);
        calendar.set(13, 0);
        calendar.set(14, 0);
        return calendar.getTimeInMillis();
    }

    private static final class MutableUsage {
        long foregroundMs;
        long lastUsed;

        private MutableUsage() {
        }
    }
}
