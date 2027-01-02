/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Environment;
import android.os.StatFs;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;

public final class SceneStats {
    public static final String AUTO = "auto";
    public static final String EL_OPEN_SIGN = "open_sign";
    public static final String EL_TOWER = "radio_tower";
    private static volatile boolean charging;
    private static volatile long polledAtMs;
    public static final String BATTERY = "battery";
    public static final String SIGNAL = "signal";
    public static final String TEMPERATURE = "temperature";
    public static final String MEMORY_USED = "memory_used";
    public static final String MEMORY_FREE = "memory_free";
    public static final String STORAGE_USED = "storage_used";
    public static final String STORAGE_FREE = "storage_free";
    public static final String TIME_OF_DAY = "time_of_day";
    public static final String CLOUD_COVER = "cloud_cover";
    public static final String FIXED_LOW = "fixed_low";
    public static final String FIXED_MID = "fixed_mid";
    public static final String FIXED_HIGH = "fixed_high";
    public static final String[][] STAT_OPTIONS = {new String[]{"auto", "Auto (built-in)"}, new String[]{BATTERY, "Battery %"}, new String[]{SIGNAL, "Signal strength"}, new String[]{TEMPERATURE, "Temperature"}, new String[]{MEMORY_USED, "Memory used"}, new String[]{MEMORY_FREE, "Memory free"}, new String[]{STORAGE_USED, "Storage used"}, new String[]{STORAGE_FREE, "Storage free"}, new String[]{TIME_OF_DAY, "Time of day"}, new String[]{CLOUD_COVER, "Cloud cover (weather)"}, new String[]{FIXED_LOW, "Fixed low"}, new String[]{FIXED_MID, "Fixed medium"}, new String[]{FIXED_HIGH, "Fixed high"}};
    public static final String EL_GRASS = "grass";
    public static final String EL_LAKE = "lake";
    public static final String EL_MOUNTAINS = "mountains";
    public static final String EL_TREES = "trees";
    public static final String EL_FLOWERS = "flowers";
    public static final String EL_BODY = "body";
    public static final String EL_STARS = "stars";
    public static final String EL_WILDLIFE = "wildlife";
    public static final String EL_CLOUDS = "clouds";
    public static final String EL_RIPPLES = "ripples";
    public static final String EL_SIGNAL = "signal_tower";
    public static final String[][] ELEMENTS = {new String[]{EL_GRASS, "Grass height", BATTERY, "signal strength"}, new String[]{EL_LAKE, "Lake level / ice", TEMPERATURE, "temperature (cold = ice)"}, new String[]{EL_MOUNTAINS, "Mountain height / snowline", TEMPERATURE, TEMPERATURE}, new String[]{EL_TREES, "Tree fullness", "auto", "season"}, new String[]{EL_FLOWERS, "Flower density", "auto", "grass height"}, new String[]{EL_BODY, "Sun / moon size", "auto", "time of day arc"}, new String[]{EL_STARS, "Stars density", "auto", "darkness and clear sky"}, new String[]{EL_WILDLIFE, "Wildlife activity", "auto", "ambient schedule"}, new String[]{EL_CLOUDS, "Cloud cover", "auto", "real weather"}, new String[]{EL_RIPPLES, "Ripple strength", "auto", "wind and rain"}, new String[]{EL_SIGNAL, "Radio tower / satellite", SIGNAL, "signal strength"}};
    private static volatile float battery = Float.NaN;
    private static volatile float memoryUsed = Float.NaN;
    private static volatile float storageUsed = Float.NaN;
    private static volatile String batteryLabel = "no reading yet";
    private static volatile String memoryLabel = "no reading yet";
    private static volatile String storageLabel = "no reading yet";
    private static final HashMap<String, Float> eased = new HashMap<>();
    private static final HashMap<String, Long> easeLastMs = new HashMap<>();

    public static final class Levels {
        public boolean charging;
        public boolean openWifi;
        public float grass = Float.NaN;
        public float lake = Float.NaN;
        public float mountains = Float.NaN;
        public float trees = Float.NaN;
        public float flowers = Float.NaN;
        public float body = Float.NaN;
        public float stars = Float.NaN;
        public float wildlife = Float.NaN;
        public float clouds = Float.NaN;
        public float ripples = Float.NaN;
        public float battery = Float.NaN;
        public float signalTower = Float.NaN;
    }

    private SceneStats() {
    }

    private static String prefKey(String str) {
        return "scene_stat_" + str;
    }

    public static String assignment(Context context, String str) {
        String str2 = "auto";
        for (String[] strArr : ELEMENTS) {
            if (strArr[0].equals(str)) {
                str2 = strArr[2];
            }
        }
        try {
            return Prefs.get(context).getString(prefKey(str), str2);
        } catch (Throwable th) {
            return str2;
        }
    }

    public static void setAssignment(Context context, String str, String str2) {
        try {
            Prefs.get(context).edit().putString(prefKey(str), str2).apply();
        } catch (Throwable th) {
        }
    }

    public static String statLabel(String str) {
        for (String[] strArr : STAT_OPTIONS) {
            if (strArr[0].equals(str)) {
                return strArr[1];
            }
        }
        return str;
    }

    public static String batteryGrass330Marker() {
        return "battery-grass-live-3.330 battery-grass-scale-3.348";
    }

    /** Pure 3.330: battery fraction.
     *  Root cause was int/int division
     *  (level/scale = 0 below 100%), so
     *  grass stayed at minimum height
     *  and low-battery colour. */
    public static float batteryFraction330(
            int level, int scale) {
        if (level < 0 || scale <= 0) {
            return Float.NaN;
        }
        return clamp01(level / (float) scale);
    }

    public static boolean updateBattery(Intent intent) {
        if (intent == null) {
            return false;
        }
        try {
            int intExtra = intent.getIntExtra("level", -1);
            int intExtra2 = intent.getIntExtra("scale", 100);
            int intExtra3 = intent.getIntExtra("status", -1);
            if (intExtra >= 0 && intExtra2 > 0) {
                float fClamp01 = batteryFraction330(intExtra, intExtra2);
                boolean z = true;
                boolean z2 = intExtra3 == 2 || intExtra3 == 5;
                String str = Math.round(100.0f * fClamp01) + "%" + (z2 ? ", charging" : "");
                if (!Float.isNaN(battery) && Math.abs(fClamp01 - battery) <= 1.0E-4f && z2 == charging && str.equals(batteryLabel)) {
                    z = false;
                }
                battery = fClamp01;
                charging = z2;
                batteryLabel = str;
                return z;
            }
            return false;
        } catch (Throwable th) {
            return false;
        }
    }

    public static float batteryLevel() {
        return battery;
    }

    public static boolean batteryCharging() {
        return charging;
    }

    public static void pollOnce(Context context) {
        polledAtMs = System.currentTimeMillis();
        try {
            updateBattery(context.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED")));
        } catch (Throwable th) {
        }
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService("activity");
            if (activityManager != null) {
                ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
                activityManager.getMemoryInfo(memoryInfo);
                if (memoryInfo.totalMem > 0) {
                    memoryUsed = clamp01(1.0f - (memoryInfo.availMem / (float) memoryInfo.totalMem));
                    memoryLabel = gb(memoryInfo.totalMem - memoryInfo.availMem) + " of " + gb(memoryInfo.totalMem) + " used (" + Math.round(memoryUsed * 100.0f) + "%)";
                }
            }
        } catch (Throwable th2) {
        }
        try {
            StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
            long totalBytes = statFs.getTotalBytes();
            long availableBytes = statFs.getAvailableBytes();
            if (totalBytes > 0) {
                storageUsed = clamp01(1.0f - (availableBytes / (float) totalBytes));
                storageLabel = gb(totalBytes - availableBytes) + " of " + gb(totalBytes) + " used (" + Math.round(storageUsed * 100.0f) + "%)";
            }
        } catch (Throwable th3) {
        }
    }

    private static String gb(long j) {
        return String.format(Locale.US, "%.1f GB", Double.valueOf(j / 1.0E9d));
    }

    private static float clamp01(float f) {
        float f2 = SkyCycle.ICE_SOLID_C;
        if (f >= SkyCycle.ICE_SOLID_C) {
            f2 = 1.0f;
            if (f <= 1.0f) {
                return f;
            }
        }
        return f2;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:44:0x0092  */
    public static float level(Context context, String str, SkyWeather.Snapshot snapshot, float f) {
        if (str == null) {
            return Float.NaN;
        }
        switch (str) {
            case "battery":
                return battery;
            case "signal":
                return clamp01((f - 0.12f) / 0.88f);
            case "temperature":
                if (snapshot == null || Float.isNaN(snapshot.tempC)) {
                    return Float.NaN;
                }
                return clamp01((snapshot.tempC + 10.0f) / 40.0f);
            case "memory_used":
                return memoryUsed;
            case "memory_free":
                if (Float.isNaN(memoryUsed)) {
                    return Float.NaN;
                }
                return 1.0f - memoryUsed;
            case "storage_used":
                return storageUsed;
            case "storage_free":
                if (Float.isNaN(storageUsed)) {
                    return Float.NaN;
                }
                return 1.0f - storageUsed;
            case "time_of_day":
                Calendar calendar = Calendar.getInstance();
                return ((calendar.get(11) * 60.0f) + calendar.get(12)) / 1440.0f;
            case "cloud_cover":
                if (snapshot == null || snapshot.cloudCover < 0) {
                    return Float.NaN;
                }
                return snapshot.cloudCover / 100.0f;
            case "fixed_low":
                return 0.15f;
            case "fixed_mid":
                return 0.5f;
            case "fixed_high":
                return 0.9f;
            default:
                return Float.NaN;
        }
    }

    private static float easedLevel(String str, float f) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        Long l = easeLastMs.get(str);
        float fExp = SkyCycle.ICE_SOLID_C;
        float fLongValue = l == null ? 0.0f : jCurrentTimeMillis - l.longValue();
        easeLastMs.put(str, Long.valueOf(jCurrentTimeMillis));
        Float f2 = eased.get(str);
        if (f2 == null || Float.isNaN(f)) {
            if (!Float.isNaN(f)) {
                eased.put(str, Float.valueOf(f));
            }
            return f;
        }
        if (fLongValue > SkyCycle.ICE_SOLID_C) {
            fExp = 1.0f - ((float) Math.exp(((double) (-fLongValue)) / 3000.0d));
        }
        float fFloatValue = f2.floatValue() + ((f - f2.floatValue()) * fExp);
        if (Math.abs(f - fFloatValue) >= 0.004f) {
            f = fFloatValue;
        }
        eased.put(str, Float.valueOf(f));
        return Math.round(f * 50.0f) / 50.0f;
    }

    public static Levels resolve(Context context, SkyWeather.Snapshot snapshot, float f) {
        Levels levels = new Levels();
        levels.grass = resolveOne(context, EL_GRASS, snapshot, f);
        levels.lake = resolveOne(context, EL_LAKE, snapshot, f);
        levels.mountains = resolveOne(context, EL_MOUNTAINS, snapshot, f);
        levels.trees = resolveOne(context, EL_TREES, snapshot, f);
        levels.flowers = resolveOne(context, EL_FLOWERS, snapshot, f);
        levels.body = resolveOne(context, EL_BODY, snapshot, f);
        levels.stars = resolveOne(context, EL_STARS, snapshot, f);
        levels.wildlife = resolveOne(context, EL_WILDLIFE, snapshot, f);
        levels.clouds = resolveOne(context, EL_CLOUDS, snapshot, f);
        levels.ripples = resolveOne(context, EL_RIPPLES, snapshot, f);
        levels.signalTower = resolveOne(context, EL_SIGNAL, snapshot, f);
        levels.openWifi = OpenWifi.strongest() != null;
        levels.battery = Float.isNaN(battery) ? Float.NaN : easedLevel("battery_color", battery);
        levels.charging = charging;
        return levels;
    }

    private static float resolveOne(Context context, String str, SkyWeather.Snapshot snapshot, float f) {
        String strAssignment = assignment(context, str);
        if ("auto".equals(strAssignment)) {
            return Float.NaN;
        }
        float fLevel = level(context, strAssignment, snapshot, f);
        if (Float.isNaN(fLevel)) {
            return Float.NaN;
        }
        if (EL_GRASS.equals(str) && SIGNAL.equals(strAssignment)) {
            return fLevel;
        }
        return easedLevel(str, fLevel);
    }

    public static String[] describeElement(Context context, String str, SkyWeather.Snapshot snapshot, float f) {
        String str2 = "";
        String str3 = str;
        String str4 = "";
        for (String[] strArr : ELEMENTS) {
            if (strArr[0].equals(str)) {
                str3 = strArr[1];
                str4 = strArr[3];
            }
        }
        String strAssignment = assignment(context, str);
        if ("auto".equals(strAssignment)) {
            float fAutoLevel = autoLevel(str, snapshot, f);
            return new String[]{str, Float.isNaN(fAutoLevel) ? "Auto" : Math.round(clamp01(fAutoLevel) * 100.0f) + "%", str3 + " · Auto (" + str4 + ")"};
        }
        if (TEMPERATURE.equals(strAssignment)) {
            if (snapshot == null || Float.isNaN(snapshot.tempC)) {
                return new String[]{strAssignment, "—", str3 + " · Temperature, no reading yet"};
            }
            return new String[]{strAssignment, Backgrounds.formatTemp(context, snapshot.tempC), str3 + " · Temperature"};
        }
        float fLevel = level(context, strAssignment, snapshot, f);
        if (Float.isNaN(fLevel)) {
            return new String[]{strAssignment, "—", str3 + " · " + statLabel(strAssignment) + ", no reading yet (Auto for now)"};
        }
        if (BATTERY.equals(strAssignment)) {
            str2 = " (" + batteryLabel + ")";
        } else if (SIGNAL.equals(strAssignment)) {
            str2 = " (" + SignalGrass.label() + ")";
        } else if (MEMORY_USED.equals(strAssignment) || MEMORY_FREE.equals(strAssignment)) {
            str2 = " (" + memoryLabel + ")";
        } else if (STORAGE_USED.equals(strAssignment) || STORAGE_FREE.equals(strAssignment)) {
            str2 = " (" + storageLabel + ")";
        }
        return new String[]{strAssignment, Math.round(clamp01(fLevel) * 100.0f) + "%", str3 + " · " + statLabel(strAssignment) + str2};
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:20:0x003e  */
    private static float autoLevel(String str, SkyWeather.Snapshot snapshot, float f) {
        switch (str) {
            case "trees":
                return SkyCycle.leafDensity(Calendar.getInstance().get(6));
            case "flowers":
                return clamp01((f - 0.12f) / 0.88f);
            case "clouds":
                if (snapshot == null || snapshot.cloudCover < 0) {
                    return Float.NaN;
                }
                return snapshot.cloudCover / 100.0f;
            case "body":
            case "stars":
                Calendar calendar = Calendar.getInstance();
                float f2 = (calendar.get(11) * 60.0f) + calendar.get(12);
                if (EL_BODY.equals(str)) {
                    return f2 / 1440.0f;
                }
                if (f2 < 360.0f || f2 >= 1080.0f) {
                    return 1.0f;
                }
                return SkyCycle.ICE_SOLID_C;
            default:
                return Float.NaN;
        }
    }

    public static String describe(Context context) {
        String temp;
        String str;
        SkyWeather.Snapshot snapshotCurrent = SkyWeather.current(context);
        String str2 = "no reading yet";
        if (snapshotCurrent == null || Float.isNaN(snapshotCurrent.tempC)) {
            temp = "no reading yet";
        } else {
            temp = Backgrounds.formatTemp(context, snapshotCurrent.tempC);
        }
        if (snapshotCurrent != null && snapshotCurrent.cloudCover >= 0) {
            str2 = snapshotCurrent.cloudCover + "%";
        }
        if (polledAtMs <= 0) {
            str = "not yet this process";
        } else {
            str = Math.max(0L, (System.currentTimeMillis() - polledAtMs) / 1000) + "s ago";
        }
        return "Battery " + batteryLabel + " · Signal " + SignalGrass.label() + " · Temperature " + temp + " · Memory " + memoryLabel + " · Storage " + storageLabel + " · Cloud cover " + str2 + ". Polled once per unlock and on any homescreen tap (last " + str + "); battery also updates live as it changes. Opening this screen reads once too.";
    }
}
