/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Display;
import android.view.WindowManager;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;

public final class PowerEfficiency {
    private static final long CLEAN_IDLE_AGE_MS = 3600000;
    private static final long IDLE_RESTRICT_AGE_MS = 604800000;
    private static final int JOB_ID = 20549;
    private static final String K_ADAPTIVE = "pe_adaptive_brightness";
    private static final String K_AIRPLANE_OURS = "pe_airplane_ours";
    private static final String K_AIRPLANE_SCHED = "pe_airplane_sched";
    private static final String K_AOD_OFF = "pe_aod_off";
    private static final String K_CLEAN_LAST = "pe_clean_last_pass";
    private static final String K_DARK = "pe_dark_enforce";
    private static final String K_IDLE_LAST = "pe_idle_last_pass";
    private static final String K_IDLE_RESTRICT = "pe_idle_restrict";
    public static final String K_LAST_RESULT = "pe_last_result";
    private static final String K_LOCATION_SAVER = "pe_location_saver";
    private static final String K_NFC_OFF = "pe_nfc_off";
    private static final String K_REFRESH_MODE = "pe_refresh_mode";
    private static final String K_RESTRICTED = "pe_restricted_pkgs";
    private static final String K_SAMPLES = "pe_drain_samples";
    private static final String K_SAVED_AOD = "pe_saved_aod";
    private static final String K_SAVED_BLE_SCAN = "pe_saved_ble_scan";
    private static final String K_SAVED_BRIGHT_MODE = "pe_saved_bright_mode";
    private static final String K_SAVED_LOCATION = "pe_saved_location_mode";
    private static final String K_SAVED_MIN = "pe_saved_min_refresh";
    private static final String K_SAVED_NIGHT = "pe_saved_night";
    private static final String K_SAVED_PEAK = "pe_saved_peak_refresh";
    private static final String K_SAVED_TIMEOUT = "pe_saved_timeout";
    private static final String K_SAVED_WIFI_SCAN = "pe_saved_wifi_scan";
    private static final String K_SCAN_THROTTLE = "pe_scan_throttle";
    private static final String K_SCREEN_OFF_CLEAN = "pe_screen_off_clean";
    private static final String K_SYNC_OFF = "pe_sync_off";
    private static final String K_TIMEOUT30 = "pe_timeout_30";
    private static final String K_TRACK = "pe_drain_track";
    private static final int MAX_SAMPLES = 800;
    public static final String REFRESH_ADAPTIVE = "adaptive";
    public static final String REFRESH_CAP60 = "cap60";
    public static final String REFRESH_FULL = "full";
    public static volatile String lastResult = "";

    private PowerEfficiency() {
    }

    private static SharedPreferences prefs(Context context) {
        return Prefs.get(context);
    }

    private static boolean flag(Context context, String str, boolean z) {
        return prefs(context).getBoolean(str, z);
    }

    private static void setFlag(Context context, String str, boolean z) {
        prefs(context).edit().putBoolean(str, z).apply();
    }

    private static void note(Context context, String str) {
        lastResult = str;
        prefs(context).edit().putString(K_LAST_RESULT, str).apply();
        OwnLog.log(context, "Power efficiency", str);
    }

    public static String displayLine(Context context) {
        try {
            Display defaultDisplay = ((WindowManager) context.getSystemService("window")).getDefaultDisplay();
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.US, "Panel now: %.0f Hz", Float.valueOf(defaultDisplay.getRefreshRate())));
            Display.Mode mode = defaultDisplay.getMode();
            if (mode != null) {
                sb.append(String.format(Locale.US, " (%dx%d @ %.0f Hz)", Integer.valueOf(mode.getPhysicalWidth()), Integer.valueOf(mode.getPhysicalHeight()), Float.valueOf(mode.getRefreshRate())));
            }
            TreeSet treeSet = new TreeSet();
            for (Display.Mode mode2 : defaultDisplay.getSupportedModes()) {
                treeSet.add(String.format(Locale.US, "%.0f", Float.valueOf(mode2.getRefreshRate())));
            }
            sb.append("\nSupported rates: ").append(String.join(", ", treeSet)).append(" Hz");
            String setting = readSetting(context, "system", "peak_refresh_rate");
            String setting2 = readSetting(context, "system", "min_refresh_rate");
            StringBuilder sbAppend = sb.append("\npeak_refresh_rate=");
            if (setting == null) {
                setting = "(unset)";
            }
            StringBuilder sbAppend2 = sbAppend.append(setting).append("  min_refresh_rate=");
            if (setting2 == null) {
                setting2 = "(unset)";
            }
            sbAppend2.append(setting2);
            return sb.toString();
        } catch (Throwable th) {
            return "Display readout unavailable: " + th.getMessage();
        }
    }

    public static String refreshMode(Context context) {
        return prefs(context).getString(K_REFRESH_MODE, REFRESH_FULL);
    }

    public static String applyRefreshMode(Context context, String str) {
        String string;
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        String setting = readSetting(context, "system", "peak_refresh_rate");
        String setting2 = readSetting(context, "system", "min_refresh_rate");
        if (REFRESH_FULL.equals(refreshMode(context)) && !REFRESH_FULL.equals(str)) {
            SharedPreferences.Editor editorEdit = sharedPreferencesPrefs.edit();
            if (setting == null) {
                setting = "";
            }
            SharedPreferences.Editor editorPutString = editorEdit.putString(K_SAVED_PEAK, setting);
            if (setting2 == null) {
                setting2 = "";
            }
            editorPutString.putString(K_SAVED_MIN, setting2).apply();
        }
        String str2 = "60";
        if (REFRESH_CAP60.equals(str)) {
            string = "60";
        } else {
            if (REFRESH_ADAPTIVE.equals(str)) {
                string = "60";
                str2 = "90";
            } else {
                String string2 = sharedPreferencesPrefs.getString(K_SAVED_PEAK, "");
                string = sharedPreferencesPrefs.getString(K_SAVED_MIN, "");
                String str3 = string2.isEmpty() ? "90" : string2;
                if (string.isEmpty()) {
                    string = "60";
                }
                str2 = str3;
            }
        }
        ShellBridgeClient.Response response = ShellBridgeClient.settingPut(context, "system", "peak_refresh_rate", str2);
        if (!response.ok) {
            String str4 = "Refresh cap refused: " + response.error + " (bridge/helper must be running)";
            note(context, str4);
            return str4;
        }
        ShellBridgeClient.Response response2 = ShellBridgeClient.settingPut(context, "system", "min_refresh_rate", string);
        if (!response2.ok) {
            String str5 = "Peak set to " + str2 + " Hz but min refused: " + response2.error;
            note(context, str5);
            return str5;
        }
        sharedPreferencesPrefs.edit().putString(K_REFRESH_MODE, str).apply();
        String str6 = "Refresh mode " + str + ": peak=" + str2 + " Hz, min=" + string + " Hz (read back verified). Panel now reads " + liveRate(context) + ".";
        note(context, str6);
        return str6;
    }

    private static String liveRate(Context context) {
        try {
            return String.format(Locale.US, "%.0f Hz", Float.valueOf(((WindowManager) context.getSystemService("window")).getDefaultDisplay().getRefreshRate()));
        } catch (Throwable th) {
            return "? Hz";
        }
    }

    private static String readSetting(Context context, String str, String str2) {
        String string;
        try {
            if ("global".equals(str)) {
                string = Settings.Global.getString(context.getContentResolver(), str2);
            } else if ("secure".equals(str)) {
                string = Settings.Secure.getString(context.getContentResolver(), str2);
            } else {
                string = Settings.System.getString(context.getContentResolver(), str2);
            }
            if (string == null || "null".equals(string)) {
                return null;
            }
            return string;
        } catch (Throwable th) {
            return null;
        }
    }

    private static String settingToggle(Context context, String str, String str2, String str3, String str4, String str5, boolean z, String str6, String str7) {
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        if (z) {
            String setting = readSetting(context, str4, str5);
            sharedPreferencesPrefs.edit().putString(str3, setting != null ? setting : "").apply();
            ShellBridgeClient.Response response = ShellBridgeClient.settingPut(context, str4, str5, str6);
            if (!response.ok) {
                String str8 = str + " refused: " + response.error + " (bridge/helper must be running)";
                note(context, str8);
                return str8;
            }
            setFlag(context, str2, true);
            if (setting == null) {
                setting = "unset";
            }
            String str9 = str + " ON (" + str5 + "=" + str6 + ", was " + setting + ", read back verified)";
            note(context, str9);
            return str9;
        }
        String string = sharedPreferencesPrefs.getString(str3, "");
        if (!string.isEmpty()) {
            str7 = string;
        }
        ShellBridgeClient.Response response2 = ShellBridgeClient.settingPut(context, str4, str5, str7);
        if (!response2.ok) {
            String str10 = str + " restore refused: " + response2.error;
            note(context, str10);
            return str10;
        }
        setFlag(context, str2, false);
        String str11 = str + " OFF (" + str5 + " restored to " + str7 + ")";
        note(context, str11);
        return str11;
    }

    public static boolean aodOff(Context context) {
        return flag(context, K_AOD_OFF, false);
    }

    public static String setAodOff(Context context, boolean z) {
        return settingToggle(context, "Always-on display off", K_AOD_OFF, K_SAVED_AOD, "secure", "doze_always_on", z, "0", "1");
    }

    public static boolean scanThrottle(Context context) {
        return flag(context, K_SCAN_THROTTLE, false);
    }

    public static String setScanThrottle(Context context, boolean z) {
        String str = settingToggle(context, "Wi-Fi scan throttle", K_SCAN_THROTTLE, K_SAVED_WIFI_SCAN, "global", "wifi_scan_always_enabled", z, "0", "1");
        String str2 = settingToggle(context, "Bluetooth scan throttle", K_SCAN_THROTTLE, K_SAVED_BLE_SCAN, "global", "ble_scan_always_enabled", z, "0", "1");
        if (!z) {
            setFlag(context, K_SCAN_THROTTLE, false);
        }
        return str + StringUtils.LF + str2;
    }

    public static boolean locationSaver(Context context) {
        return flag(context, K_LOCATION_SAVER, false);
    }

    public static String setLocationSaver(Context context, boolean z) {
        return settingToggle(context, "Location battery-saving", K_LOCATION_SAVER, K_SAVED_LOCATION, "secure", "location_mode", z, "2", "3");
    }

    public static boolean timeout30(Context context) {
        return flag(context, K_TIMEOUT30, false);
    }

    public static String setTimeout30(Context context, boolean z) {
        return settingToggle(context, "Screen timeout 30s", K_TIMEOUT30, K_SAVED_TIMEOUT, "system", "screen_off_timeout", z, "30000", "60000");
    }

    public static boolean adaptiveBrightness(Context context) {
        return flag(context, K_ADAPTIVE, false);
    }

    public static String setAdaptiveBrightness(Context context, boolean z) {
        return settingToggle(context, "Adaptive brightness", K_ADAPTIVE, K_SAVED_BRIGHT_MODE, "system", "screen_brightness_mode", z, "1", "0");
    }

    public static boolean darkEnforce(Context context) {
        return flag(context, K_DARK, false);
    }

    public static String setDarkEnforce(Context context, boolean z) {
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        if (z) {
            ShellBridgeClient.Response responseNightGet = ShellBridgeClient.nightGet(context);
            String strTrim = responseNightGet.ok ? responseNightGet.text.trim() : "";
            sharedPreferencesPrefs.edit().putString(K_SAVED_NIGHT, strTrim).apply();
            ShellBridgeClient.Response responseNightSet = BridgeControl.nightSet(context, BridgeControl.ORIGIN_ENERGY, BooleanUtils.YES);
            if (!responseNightSet.ok) {
                String str = "Dark theme refused: " + responseNightSet.error;
                note(context, str);
                return str;
            }
            setFlag(context, K_DARK, true);
            if (strTrim.isEmpty()) {
                strTrim = "unknown";
            }
            String str2 = "Dark theme enforced (night=yes, was " + strTrim + ")";
            note(context, str2);
            return str2;
        }
        String string = sharedPreferencesPrefs.getString(K_SAVED_NIGHT, "");
        if (!BooleanUtils.YES.equals(string) && !BooleanUtils.NO.equals(string) && !"auto".equals(string)) {
            string = "auto";
        }
        ShellBridgeClient.Response responseNightSet2 = BridgeControl.nightSet(context, BridgeControl.ORIGIN_ENERGY, string);
        if (!responseNightSet2.ok) {
            String str3 = "Dark theme restore refused: " + responseNightSet2.error;
            note(context, str3);
            return str3;
        }
        setFlag(context, K_DARK, false);
        String str4 = "Dark theme enforcement OFF (night=" + string + ")";
        note(context, str4);
        return str4;
    }

    public static boolean nfcOff(Context context) {
        return flag(context, K_NFC_OFF, false);
    }

    public static String setNfcOff(Context context, boolean z) {
        String str;
        ShellBridgeClient.Response nfc = BridgeControl.setNfc(context, BridgeControl.ORIGIN_ENERGY, !z);
        if (!nfc.ok) {
            String str2 = "NFC " + (z ? "off" : BooleanUtils.ON) + " refused: " + nfc.error;
            note(context, str2);
            return str2;
        }
        setFlag(context, K_NFC_OFF, z);
        if (z) {
            str = "OFF (tap-to-pay / tag reads paused until restored)";
        } else {
            str = "restored ON";
        }
        String str3 = "NFC " + str;
        note(context, str3);
        return str3;
    }

    public static boolean syncOff(Context context) {
        return flag(context, K_SYNC_OFF, false);
    }

    public static String setSyncOff(Context context, boolean z) {
        String str;
        try {
            ContentResolver.setMasterSyncAutomatically(!z);
            setFlag(context, K_SYNC_OFF, z);
            if (z) {
                str = "OFF (mail/contacts/calendar sync only when an app is opened)";
            } else {
                str = "restored ON";
            }
            String str2 = "Master sync " + str;
            note(context, str2);
            return str2;
        } catch (Throwable th) {
            String str3 = "Master sync change failed: " + th.getMessage();
            note(context, str3);
            return str3;
        }
    }

    public static boolean idleRestrict(Context context) {
        return flag(context, K_IDLE_RESTRICT, false);
    }

    public static Set<String> restrictedPkgs(Context context) {
        return new TreeSet(prefs(context).getStringSet(K_RESTRICTED, Collections.emptySet()));
    }

    public static List<String> idleCandidates(Context context) {
        Long l;
        ArrayList arrayList = new ArrayList();
        try {
            UsageStatsManager usageStatsManager = (UsageStatsManager) context.getSystemService("usagestats");
            if (usageStatsManager == null) {
                return arrayList;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            List<UsageStats> listQueryUsageStats = usageStatsManager.queryUsageStats(4, jCurrentTimeMillis - 2592000000L, jCurrentTimeMillis);
            if (listQueryUsageStats != null && !listQueryUsageStats.isEmpty()) {
                HashMap map = new HashMap();
                for (UsageStats usageStats : listQueryUsageStats) {
                    long lastTimeUsed = usageStats.getLastTimeUsed();
                    Long l2 = (Long) map.get(usageStats.getPackageName());
                    if (l2 == null || lastTimeUsed > l2.longValue()) {
                        map.put(usageStats.getPackageName(), Long.valueOf(lastTimeUsed));
                    }
                }
                Set<String> setProtectedPackages = PowerSuspension.protectedPackages(context);
                Set<String> set = Prefs.getSet(context, Prefs.KEY_FAVORITES);
                for (ApplicationInfo applicationInfo : context.getPackageManager().getInstalledApplications(0)) {
                    String str = applicationInfo.packageName;
                    if ((applicationInfo.flags & 1) == 0 && (applicationInfo.flags & 128) == 0 && applicationInfo.enabled && !setProtectedPackages.contains(str) && !set.contains(str) && ((l = (Long) map.get(str)) == null || jCurrentTimeMillis - l.longValue() >= IDLE_RESTRICT_AGE_MS)) {
                        arrayList.add(str);
                    }
                }
            }
            return arrayList;
        } catch (Throwable th) {
        }
        Collections.sort(arrayList);
        return arrayList;
    }

    public static String restrictIdleNow(Context context) {
        List<String> listIdleCandidates = idleCandidates(context);
        if (listIdleCandidates.isEmpty()) {
            note(context, "Idle restriction: no candidates (usage access may be off, or everything was used this week)");
            return "Idle restriction: no candidates (usage access may be off, or everything was used this week)";
        }
        Set<String> setRestrictedPkgs = restrictedPkgs(context);
        int i = 0;
        int i2 = 0;
        for (String str : listIdleCandidates) {
            ShellBridgeClient.Response responseStandbySet = BridgeControl.standbySet(context, BridgeControl.ORIGIN_ENERGY, str, "RESTRICTED");
            ShellBridgeClient.Response backgroundData = BridgeControl.setBackgroundData(context, BridgeControl.ORIGIN_ENERGY, str, false);
            if (responseStandbySet.ok || backgroundData.ok) {
                setRestrictedPkgs.add(str);
                i++;
            } else {
                i2++;
            }
        }
        prefs(context).edit().putStringSet(K_RESTRICTED, setRestrictedPkgs).putLong(K_IDLE_LAST, System.currentTimeMillis()).apply();
        String str2 = "Idle restriction: " + i + " apps restricted (standby RESTRICTED + background data off)" + (i2 > 0 ? ", " + i2 + " refused" : "") + ". They still open normally; background work and notifications may be delayed.";
        note(context, str2);
        return str2;
    }

    public static String restoreRestricted(Context context) {
        Set<String> setRestrictedPkgs = restrictedPkgs(context);
        if (setRestrictedPkgs.isEmpty()) {
            return "Nothing restricted to restore.";
        }
        int i = 0;
        for (String str : new ArrayList<>(setRestrictedPkgs)) {
            ShellBridgeClient.Response responseStandbySet = BridgeControl.standbySet(context, BridgeControl.ORIGIN_ENERGY, str, "WORKING_SET");
            ShellBridgeClient.Response backgroundData = BridgeControl.setBackgroundData(context, BridgeControl.ORIGIN_ENERGY, str, true);
            if (responseStandbySet.ok && backgroundData.ok) {
                setRestrictedPkgs.remove(str);
                i++;
            }
        }
        prefs(context).edit().putStringSet(K_RESTRICTED, setRestrictedPkgs).apply();
        String str2 = "Restored " + i + " apps to normal standby + background data" + (setRestrictedPkgs.isEmpty() ? "" : "; " + setRestrictedPkgs.size() + " could not be fully restored");
        note(context, str2);
        return str2;
    }

    public static void setIdleRestrict(final Context context, boolean z) {
        setFlag(context, K_IDLE_RESTRICT, z);
        if (z) {
            new Thread(new Runnable() { // from class: app.control.launcher.PowerEfficiency$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    PowerEfficiency.restrictIdleNow(context.getApplicationContext());
                }
            }, "power-efficiency").start();
        }
    }

    public static boolean screenOffClean(Context context) {
        return flag(context, K_SCREEN_OFF_CLEAN, false);
    }

    public static void setScreenOffClean(Context context, boolean z) {
        String str;
        setFlag(context, K_SCREEN_OFF_CLEAN, z);
        if (z) {
            str = "ON (idle user apps force-stopped while screen is off; stricter than Energy management)";
        } else {
            str = "OFF";
        }
        note(context, "Screen-off cleanup " + str);
    }

    static void screenOffCleanPass(Context context) {
        UsageStatsManager usageStatsManager;
        List<UsageStats> listQueryUsageStats;
        Long l;
        try {
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (jCurrentTimeMillis - prefs(context).getLong(K_CLEAN_LAST, 0L) < 3600000 || (usageStatsManager = (UsageStatsManager) context.getSystemService("usagestats")) == null || (listQueryUsageStats = usageStatsManager.queryUsageStats(0, jCurrentTimeMillis - DateUtils.MILLIS_PER_DAY, jCurrentTimeMillis)) == null) {
                return;
            }
            HashMap map = new HashMap();
            for (UsageStats usageStats : listQueryUsageStats) {
                Long l2 = (Long) map.get(usageStats.getPackageName());
                if (l2 == null || usageStats.getLastTimeUsed() > l2.longValue()) {
                    map.put(usageStats.getPackageName(), Long.valueOf(usageStats.getLastTimeUsed()));
                }
            }
            Set<String> setProtectedPackages = PowerSuspension.protectedPackages(context);
            Set<String> set = Prefs.getSet(context, Prefs.KEY_FAVORITES);
            int i = 0;
            for (ApplicationInfo applicationInfo : context.getPackageManager().getInstalledApplications(0)) {
                String str = applicationInfo.packageName;
                if ((applicationInfo.flags & 1) == 0 && applicationInfo.enabled && !setProtectedPackages.contains(str) && !set.contains(str) && (l = (Long) map.get(str)) != null && jCurrentTimeMillis - l.longValue() >= 3600000) {
                    if (BridgeControl.forceStop(context, BridgeControl.ORIGIN_ENERGY, str).ok) {
                        i++;
                    }
                }
            }
            prefs(context).edit().putLong(K_CLEAN_LAST, jCurrentTimeMillis).apply();
            if (i > 0) {
                note(context, "Screen-off cleanup stopped " + i + " idle apps");
            }
        } catch (Throwable th) {
        }
    }

    public static boolean airplaneSched(Context context) {
        return flag(context, K_AIRPLANE_SCHED, false);
    }

    public static void setAirplaneSched(final Context context, boolean z) {
        String str;
        setFlag(context, K_AIRPLANE_SCHED, z);
        if (!z && flag(context, K_AIRPLANE_OURS, false)) {
            new Thread(new Runnable() { // from class: app.control.launcher.PowerEfficiency$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    PowerEfficiency.lambda$setAirplaneSched$1(context);
                }
            }, "power-efficiency").start();
        }
        if (z) {
            str = "ON 23:00-06:00 (calls/texts/data OFF overnight)";
        } else {
            str = "OFF";
        }
        note(context, "Airplane schedule " + str);
    }

    static /* synthetic */ void lambda$setAirplaneSched$1(Context context) {
        BridgeControl.setAirplaneMode(context.getApplicationContext(), BridgeControl.ORIGIN_ENERGY, false);
        setFlag(context, K_AIRPLANE_OURS, false);
    }

    static void airplaneCheck(Context context) {
        if (airplaneSched(context)) {
            int i = Calendar.getInstance().get(11);
            boolean z = i >= 23 || i < 6;
            boolean zFlag = flag(context, K_AIRPLANE_OURS, false);
            if (z && !zFlag) {
                if (BridgeControl.setAirplaneMode(context, BridgeControl.ORIGIN_ENERGY, true).ok) {
                    setFlag(context, K_AIRPLANE_OURS, true);
                    note(context, "Airplane schedule: radios off for the night");
                    return;
                }
                return;
            }
            if (!z && zFlag && BridgeControl.setAirplaneMode(context, BridgeControl.ORIGIN_ENERGY, false).ok) {
                setFlag(context, K_AIRPLANE_OURS, false);
                note(context, "Airplane schedule: radios back on");
            }
        }
    }

    public static boolean drainTrack(Context context) {
        return flag(context, K_TRACK, true);
    }

    public static void setDrainTrack(Context context, boolean z) {
        setFlag(context, K_TRACK, z);
        if (z) {
            scheduleJob(context);
        }
    }

    public static synchronized void recordSample(Context context) {
        boolean z;
        if (drainTrack(context)) {
            try {
                int[] iArrBatteryState = EnergyManager.batteryState(context);
                if (iArrBatteryState[0] < 0) {
                    return;
                }
                PowerManager powerManager = (PowerManager) context.getSystemService("power");
                if (powerManager == null || !powerManager.isInteractive()) {
                    z = false;
                } else {
                    z = true;
                }
                long jCurrentTimeMillis = System.currentTimeMillis();
                List<long[]> listSamples = samples(context);
                if (!listSamples.isEmpty() && jCurrentTimeMillis - listSamples.get(listSamples.size() - 1)[0] < 600000) {
                    return;
                }
                listSamples.add(new long[]{jCurrentTimeMillis, iArrBatteryState[0], iArrBatteryState[1], z ? 1L : 0L});
                while (listSamples.size() > MAX_SAMPLES) {
                    listSamples.remove(0);
                }
                StringBuilder sb = new StringBuilder();
                for (long[] jArr : listSamples) {
                    if (sb.length() > 0) {
                        sb.append(';');
                    }
                    sb.append(jArr[0]).append(',').append(jArr[1]).append(',').append(jArr[2]).append(',').append(jArr[3]);
                }
                prefs(context).edit().putString(K_SAMPLES, sb.toString()).apply();
            } catch (Throwable th) {
            }
        }
    }

    public static List<long[]> samples(Context context) {
        ArrayList arrayList = new ArrayList();
        String string = prefs(context).getString(K_SAMPLES, "");
        if (string.isEmpty()) {
            return arrayList;
        }
        for (String str : string.split(";")) {
            String[] strArrSplit = str.split(",");
            if (strArrSplit.length == 4) {
                try {
                    arrayList.add(new long[]{Long.parseLong(strArrSplit[0]), Long.parseLong(strArrSplit[1]), Long.parseLong(strArrSplit[2]), Long.parseLong(strArrSplit[3])});
                } catch (NumberFormatException e) {
                }
            }
        }
        return arrayList;
    }

    public static double screenOffRatePerHour(Context context, long j) {
        List<long[]> listSamples = samples(context);
        long jCurrentTimeMillis = System.currentTimeMillis() - j;
        double d = 0.0d;
        double d2 = 0.0d;
        for (int i = 1; i < listSamples.size(); i++) {
            long[] jArr = listSamples.get(i - 1);
            long[] jArr2 = listSamples.get(i);
            if (jArr2[0] >= jCurrentTimeMillis && jArr[2] != 1 && jArr2[2] != 1 && jArr[3] != 1 && jArr2[3] != 1) {
                long j2 = jArr2[0] - jArr[0];
                if (j2 > 0 && j2 <= EnergyPolicy.SCREEN_OFF_IDLE_MS && jArr2[1] <= jArr[1]) {
                    d2 += jArr[1] - jArr2[1];
                    d += j2 / 3600000.0d;
                }
            }
        }
        if (d < 0.5d) {
            return -1.0d;
        }
        return d2 / d;
    }

    public static String drainLine(Context context) {
        List<long[]> listSamples = samples(context);
        if (listSamples.size() < 2) {
            return "Drain tracking: collecting samples (every ~15 min). Leave it a few hours, ideally overnight, for a screen-off rate.";
        }
        double dScreenOffRatePerHour = screenOffRatePerHour(context, DateUtils.MILLIS_PER_DAY);
        double dScreenOffRatePerHour2 = screenOffRatePerHour(context, IDLE_RESTRICT_AGE_MS);
        StringBuilder sb = new StringBuilder("Screen-off drain: ");
        sb.append(dScreenOffRatePerHour < 0.0d ? "not enough screen-off data in 24h yet" : String.format(Locale.US, "%.2f%%/hr (24h)", Double.valueOf(dScreenOffRatePerHour)));
        if (dScreenOffRatePerHour2 >= 0.0d) {
            sb.append(String.format(Locale.US, " · %.2f%%/hr (7d)", Double.valueOf(dScreenOffRatePerHour2)));
        }
        sb.append(StringUtils.LF).append(listSamples.size()).append(" samples. Typical good: under 0.5%/hr. Flip one toggle at a time and compare the next night.");
        return sb.toString();
    }

    public static String drainSparkline(Context context) {
        List<long[]> listSamples = samples(context);
        if (listSamples.size() < 2) {
            return "";
        }
        int iMin = Math.min(listSamples.size(), 48);
        StringBuilder sb = new StringBuilder();
        for (int size = listSamples.size() - iMin; size < listSamples.size(); size++) {
            sb.append("▁▂▃▄▅▆▇█".charAt((((int) Math.max(0L, Math.min(100L, listSamples.get(size)[1]))) * 7) / 100));
        }
        return sb.toString();
    }

    public static String thermalLine(Context context) {
        String str;
        try {
            int currentThermalStatus = ((PowerManager) context.getSystemService("power")).getCurrentThermalStatus();
            switch (currentThermalStatus) {
                case 0:
                    str = HardwarePower.PROFILE_NONE;
                    break;
                case 1:
                    str = "light";
                    break;
                case 2:
                    str = "moderate (throttling begins)";
                    break;
                case 3:
                    str = "severe (heavy throttling)";
                    break;
                case 4:
                    str = "critical";
                    break;
                case 5:
                    str = "emergency";
                    break;
                case 6:
                    str = "shutdown imminent";
                    break;
                default:
                    str = "status " + currentThermalStatus;
                    break;
            }
            return "Thermal state: " + str + ". Heat is wasted battery — sustained moderate+ means something is working hard.";
        } catch (Throwable th) {
            return "Thermal state unavailable.";
        }
    }

    public static void scheduleJob(Context context) {
        try {
            JobScheduler jobScheduler = (JobScheduler) context.getSystemService("jobscheduler");
            if (jobScheduler == null) {
                return;
            }
            jobScheduler.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(context, (Class<?>) PowerEfficiencyJobService.class)).setPeriodic(EnergyPolicy.PASS_INTERVAL_MS, WatchdogPolicy.PING_INTERVAL_MS).setPersisted(true).build());
        } catch (Throwable th) {
        }
    }

    static void jobPass(Context context) {
        recordSample(context);
        airplaneCheck(context);
        HardwarePower.jobCheck(context);
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            if ((powerManager == null || !powerManager.isInteractive()) && screenOffClean(context)) {
                screenOffCleanPass(context);
            }
            if (idleRestrict(context) && System.currentTimeMillis() - prefs(context).getLong(K_IDLE_LAST, 0L) > IDLE_RESTRICT_AGE_MS) {
                restrictIdleNow(context);
            }
        } catch (Throwable th) {
        }
    }
}
