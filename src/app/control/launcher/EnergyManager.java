/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.PowerManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.time.DateUtils;

final class EnergyManager {
    private static volatile long lastPassMs = 0;

    private EnergyManager() {
    }

    static boolean enabled(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_ENERGY_ON, true);
    }

    static void setEnabled(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_ENERGY_ON, z).apply();
    }

    static void tick(Context context) {
        if (enabled(context)) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (jCurrentTimeMillis - lastPassMs < EnergyPolicy.PASS_INTERVAL_MS) {
                return;
            }
            lastPassMs = jCurrentTimeMillis;
            final Context applicationContext = context.getApplicationContext();
            new Thread(new Runnable() { // from class: app.control.launcher.EnergyManager$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    EnergyManager.pass(applicationContext);
                }
            }, "energy-manager").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pass(Context context) {
        try {
            int[] iArrBatteryState = batteryState(context);
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            for (String str : EnergyPolicy.chooseStops(candidates(context), iArrBatteryState[0], iArrBatteryState[1] == 1, powerManager == null || !powerManager.isInteractive())) {
                if (!BridgeControl.forceStop(context, BridgeControl.ORIGIN_ENERGY, str).ok) {
                    try {
                        ActivityManager activityManager = (ActivityManager) context.getSystemService("activity");
                        if (activityManager != null) {
                            activityManager.killBackgroundProcesses(str);
                        }
                    } catch (Exception e) {
                    }
                }
            }
        } catch (Exception e2) {
        }
    }

    private static List<EnergyPolicy.Candidate> candidates(Context context) {
        boolean z;
        UsageStats usageStats;
        ArrayList arrayList = new ArrayList();
        UsageStatsManager usageStatsManager = (UsageStatsManager) context.getSystemService("usagestats");
        if (usageStatsManager == null) {
            return arrayList;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        List<UsageStats> listQueryUsageStats = usageStatsManager.queryUsageStats(0, jCurrentTimeMillis - DateUtils.MILLIS_PER_DAY, jCurrentTimeMillis);
        if (listQueryUsageStats == null || listQueryUsageStats.isEmpty()) {
            return arrayList;
        }
        HashMap<String, UsageStats> map = new HashMap<>();
        for (UsageStats usageStats2 : listQueryUsageStats) {
            if (usageStats2.getLastTimeUsed() > 0 && ((usageStats = (UsageStats) map.get(usageStats2.getPackageName())) == null || usageStats2.getLastTimeUsed() > usageStats.getLastTimeUsed())) {
                map.put(usageStats2.getPackageName(), usageStats2);
            }
        }
        String strForegroundPackage = foregroundPackage(usageStatsManager, jCurrentTimeMillis);
        Set<String> set = Prefs.getSet(context, Prefs.KEY_FAVORITES);
        String packageName = context.getPackageName();
        for (UsageStats usageStats3 : map.values()) {
            String packageName2 = usageStats3.getPackageName();
            if (packageName2 != null && context.getPackageManager().getLaunchIntentForPackage(packageName2) != null) {
                try {
                    z = (context.getPackageManager().getApplicationInfo(packageName2, 0).flags & 1) != 0;
                } catch (Exception e) {
                    z = false;
                }
                arrayList.add(new EnergyPolicy.Candidate(packageName2, Math.max(0L, jCurrentTimeMillis - usageStats3.getLastTimeUsed()), usageStats3.getTotalTimeInForeground(), set.contains(packageName2) || LockedApps.isLocked(context, packageName2), packageName2.equals(strForegroundPackage), z, packageName2.equals(packageName)));
            }
        }
        return arrayList;
    }

    private static String foregroundPackage(UsageStatsManager usageStatsManager, long j) {
        try {
            UsageEvents usageEventsQueryEvents = usageStatsManager.queryEvents(j - 600000, j);
            UsageEvents.Event event = new UsageEvents.Event();
            String packageName = "";
            while (usageEventsQueryEvents.hasNextEvent()) {
                usageEventsQueryEvents.getNextEvent(event);
                if (event.getEventType() == 1) {
                    packageName = event.getPackageName();
                } else if (event.getEventType() == 2 && event.getPackageName().equals(packageName)) {
                    packageName = "";
                }
            }
            return packageName;
        } catch (Exception e) {
            return "";
        }
    }

    static int[] batteryState(Context context) {
        try {
            Intent intentRegisterReceiver = context.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                return new int[]{-1, 0};
            }
            int iLevelPercent = PowerSaverPolicy.levelPercent(intentRegisterReceiver.getIntExtra("level", -1), intentRegisterReceiver.getIntExtra("scale", -1));
            int intExtra = intentRegisterReceiver.getIntExtra("status", -1);
            int i = 1;
            if (!(intExtra == 2 || intExtra == 5)) {
                i = 0;
            }
            return new int[]{iLevelPercent, i};
        } catch (Exception e) {
            return new int[]{-1, 0};
        }
    }
}
