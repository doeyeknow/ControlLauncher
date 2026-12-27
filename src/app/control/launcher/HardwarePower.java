/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.location.LocationManager;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.provider.Settings;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class HardwarePower {
    private static final String K_ACTIVE = "hp_active_profile";
    private static final String K_GATED_SENSORS = "hp_gated_sensors";
    private static final String K_KEEP_DATA = "hp_extreme_keep_data";
    private static final String K_LEARNED = "hp_learned";
    private static final String K_SNAPSHOT = "hp_snapshot";
    private static final String K_TRIGGER = "hp_trigger";
    private static final String K_TRIGGER_PROFILE = "hp_trigger_profile";
    public static final String PROFILE_BALANCED = "balanced";
    public static final String PROFILE_EXTREME = "extreme";
    public static final String PROFILE_NONE = "none";
    public static final String PROFILE_SAVER = "saver";
    public static final String TRIGGER_LOW_BATTERY = "low_battery";
    public static final String TRIGGER_MANUAL = "manual";
    public static final String TRIGGER_SCREEN_OFF = "screen_off";

    private HardwarePower() {
    }

    private static SharedPreferences prefs(Context context) {
        return Prefs.get(context);
    }

    public static final class Component {
        public final boolean canDisable;
        public final String id;
        public final String label;
        public final String power;
        public final String road;
        public final String state;

        Component(String str, String str2, String str3, String str4, String str5, boolean z) {
            this.id = str;
            this.label = str2;
            this.state = str3;
            this.power = str4;
            this.road = str5;
            this.canDisable = z;
        }
    }

    public static List<Component> inventory(Context context) {
        String str;
        String str2;
        String str3;
        String str4;
        String str5;
        String str6;
        String str7 = BooleanUtils.ON;
        ArrayList arrayList = new ArrayList();
        PackageManager packageManager = context.getPackageManager();
        String str8 = "unknown";
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager != null) {
                str6 = wifiManager.isWifiEnabled() ? BooleanUtils.ON : "off";
            } else {
                str6 = "unknown";
            }
            str = str6;
        } catch (Throwable th) {
            str = "unknown";
        }
        arrayList.add(new Component("wifi", "Wi-Fi radio", str, "unknown (Android does not report per-radio mA)", "bridge svc wifi", true));
        try {
            BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
            if (defaultAdapter != null) {
                str5 = defaultAdapter.isEnabled() ? BooleanUtils.ON : "off";
            } else {
                str5 = "unknown";
            }
            str2 = str5;
        } catch (Throwable th2) {
            str2 = "unknown";
        }
        arrayList.add(new Component("bluetooth", "Bluetooth radio", str2, "unknown", "bridge svc bluetooth", true));
        try {
            NfcAdapter defaultAdapter2 = NfcAdapter.getDefaultAdapter(context);
            if (defaultAdapter2 != null) {
                str4 = defaultAdapter2.isEnabled() ? BooleanUtils.ON : "off";
            } else {
                str4 = "not present";
            }
            str3 = str4;
        } catch (Throwable th3) {
            str3 = "not present";
        }
        arrayList.add(new Component("nfc", "NFC", str3, "unknown", "bridge svc nfc", !"not present".equals(str3)));
        boolean zHasSystemFeature = packageManager.hasSystemFeature("android.hardware.uwb");
        arrayList.add(new Component("uwb", "UWB (ultra-wideband)", zHasSystemFeature ? "present, state unknown" : "not present", "unknown", zHasSystemFeature ? "cannot disable without root — no app, device-owner, or shell road" : "—", false));
        try {
            LocationManager locationManager = (LocationManager) context.getSystemService("location");
            if (locationManager == null) {
                str7 = "unknown";
            } else if (!locationManager.isLocationEnabled()) {
                str7 = "off";
            }
            try {
                String string = Settings.Secure.getString(context.getContentResolver(), "location_mode");
                if (string != null) {
                    str7 = str7 + " (mode " + string + ")";
                }
            } catch (Throwable th4) {
            }
        } catch (Throwable th5) {
            str7 = "unknown";
        }
        arrayList.add(new Component("location", "GPS / location", str7, "unknown; GPS is among the hungriest radios when actively fixing", "settings location_mode (battery-saving / off)", true));
        arrayList.add(new Component("mobile_data", "Mobile data", "unknown", "unknown; 5G under weak signal is a top drain", "bridge svc data (voice/SMS stay registered)", true));
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService(DevicePolicyManager.class);
            if (devicePolicyManager != null) {
                str8 = devicePolicyManager.getCameraDisabled(AdminControl.component(context)) ? "disabled by policy" : "enabled";
            }
        } catch (Throwable th6) {
        }
        arrayList.add(new Component("camera", "Cameras", str8, "unknown; draws only while in use", "device-owner setCameraDisabled", true));
        arrayList.add(new Component("microphone", "Microphone", "state unknown", "unknown; draws only while in use", "cannot disable system-wide without root — per-app RECORD_AUDIO app-op only", false));
        boolean zHasSystemFeature2 = packageManager.hasSystemFeature("android.hardware.fingerprint");
        arrayList.add(new Component("fingerprint", "Fingerprint reader", zHasSystemFeature2 ? "present" : "not present", "unknown; negligible", zHasSystemFeature2 ? "keyguard feature road exists but disabling it locks Adam out of fingerprint unlock — not offered as a power switch" : "—", false));
        arrayList.add(new Component("display", "Display", PowerEfficiency.displayLine(context).replace(StringUtils.LF, "; "), "largest single consumer while on", "refresh-rate cap + AOD off + timeout (Power efficiency screen)", true));
        arrayList.add(new Component("vibrator", "Vibrator / haptics", "state unknown", "unknown; brief bursts only", "settings haptic_feedback_enabled", true));
        arrayList.add(new Component("usb", "USB", "state unknown", "unknown; negligible unless charging/hosting", "device-owner can block file transfer, not USB power — not a power switch", false));
        arrayList.add(new Component("sensor_hub", "Sensor hub (always-on co-processor)", "running", "unknown", "cannot disable without root — it is what lets wake-up sensors sip instead of gulp", false));
        arrayList.add(new Component("grip", "Grip sensors (Control listener)", "gated by Control settings", "binary sensor, low", "Control listener gating (grip settings)", true));
        return arrayList;
    }

    public static List<Component> sensors(Context context) {
        String str;
        String str2;
        ArrayList arrayList = new ArrayList();
        try {
            SensorManager sensorManager = (SensorManager) context.getSystemService("sensor");
            if (sensorManager == null) {
                return arrayList;
            }
            for (Sensor sensor : sensorManager.getSensorList(-1)) {
                if (sensor.getPower() > SkyCycle.ICE_SOLID_C) {
                    str = String.format(Locale.US, "%.2f mA reported", Float.valueOf(sensor.getPower()));
                } else {
                    str = "mA not reported";
                }
                if (sensor.isWakeUpSensor()) {
                    str2 = "wake-up sensor: Control gates its own listeners; system-wide disable needs root";
                } else {
                    str2 = "Control gates its own listeners; system-wide disable needs root";
                }
                arrayList.add(new Component("sensor:" + sensor.getType() + ":" + sensor.getName(), sensor.getName() + " [" + sensor.getStringType() + "]", (sensor.isWakeUpSensor() ? "wake-up" : "non-wake-up") + " · " + sensor.getVendor(), str, str2, false));
            }
        } catch (Throwable th) {
        }
        return arrayList;
    }

    private static JSONObject learned(Context context) {
        try {
            return new JSONObject(prefs(context).getString(K_LEARNED, "{}"));
        } catch (Throwable th) {
            return new JSONObject();
        }
    }

    public static void recordRoad(Context context, String str, boolean z, String str2) {
        try {
            JSONObject jSONObjectLearned = learned(context);
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("worked", z);
            if (str2 == null) {
                str2 = "";
            }
            jSONObject.put("detail", str2);
            jSONObject.put("at", System.currentTimeMillis());
            jSONObjectLearned.put(str, jSONObject);
            prefs(context).edit().putString(K_LEARNED, jSONObjectLearned.toString()).apply();
        } catch (Throwable th) {
        }
    }

    public static String roadStatus(Context context, String str) {
        try {
            JSONObject jSONObjectOptJSONObject = learned(context).optJSONObject(str);
            if (jSONObjectOptJSONObject == null) {
                return "untested on this phone";
            }
            String str2 = new SimpleDateFormat("MMM d HH:mm", Locale.US).format(new Date(jSONObjectOptJSONObject.optLong("at")));
            if (jSONObjectOptJSONObject.optBoolean("worked")) {
                return "WORKS on this phone (" + str2 + ")";
            }
            return "REFUSED (" + str2 + "): " + jSONObjectOptJSONObject.optString("detail");
        } catch (Throwable th) {
            return "untested on this phone";
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:26:0x0051  */
    public static String setComponent(Context context, String str, boolean z) {
        byte b;
        boolean zContains;
        String nfcOff;
        switch (str) {
            case "camera":
                b = 5;
                break;
            case "mobile_data":
                b = 2;
                break;
            case "nfc":
                b = 3;
                break;
            case "wifi":
                b = 0;
                break;
            case "vibrator":
                b = 6;
                break;
            case "location":
                b = 4;
                break;
            case "bluetooth":
                b = 1;
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                ShellBridgeClient.Response wifi = BridgeControl.setWifi(context, BridgeControl.ORIGIN_ENERGY, !z);
                zContains = wifi.ok;
                nfcOff = "Wi-Fi " + (z ? "off" : BooleanUtils.ON) + (wifi.ok ? "" : " refused: " + wifi.error);
                break;
            case 1:
                ShellBridgeClient.Response bluetooth = BridgeControl.setBluetooth(context, BridgeControl.ORIGIN_ENERGY, !z);
                zContains = bluetooth.ok;
                nfcOff = "Bluetooth " + (z ? "off" : BooleanUtils.ON) + (bluetooth.ok ? "" : " refused: " + bluetooth.error);
                break;
            case 2:
                ShellBridgeClient.Response mobileData = BridgeControl.setMobileData(context, BridgeControl.ORIGIN_ENERGY, !z);
                zContains = mobileData.ok;
                nfcOff = "Mobile data " + (z ? "off" : BooleanUtils.ON) + (mobileData.ok ? " (voice/SMS unaffected)" : " refused: " + mobileData.error);
                break;
            case 3:
                nfcOff = PowerEfficiency.setNfcOff(context, z);
                zContains = true ^ nfcOff.contains("refused");
                break;
            case 4:
                nfcOff = PowerEfficiency.setLocationSaver(context, z);
                zContains = true ^ nfcOff.contains("refused");
                break;
            case 5:
                zContains = setCameraDisabled(context, z);
                nfcOff = "Cameras " + (z ? "disabled" : "enabled") + (zContains ? " by device-owner policy" : " refused (needs device owner)");
                break;
            case 6:
                ShellBridgeClient.Response response = ShellBridgeClient.settingPut(context, "system", "haptic_feedback_enabled", z ? "0" : "1");
                zContains = response.ok;
                nfcOff = "Haptics " + (z ? "off" : BooleanUtils.ON) + (response.ok ? "" : " refused: " + response.error);
                break;
            default:
                return "No disable road for " + str + " — see inventory note.";
        }
        recordRoad(context, str, zContains, nfcOff);
        OwnLog.log(context, "Hardware power", nfcOff);
        return nfcOff;
    }

    static boolean setCameraDisabled(Context context, boolean z) {
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService(DevicePolicyManager.class);
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName())) {
                devicePolicyManager.setCameraDisabled(AdminControl.component(context), z);
                return devicePolicyManager.getCameraDisabled(AdminControl.component(context)) == z;
            }
            return false;
        } catch (Throwable th) {
            return false;
        }
    }

    public static String activeProfile(Context context) {
        return prefs(context).getString(K_ACTIVE, PROFILE_NONE);
    }

    public static String trigger(Context context) {
        return prefs(context).getString(K_TRIGGER, "manual");
    }

    public static void setTrigger(Context context, String str, String str2) {
        prefs(context).edit().putString(K_TRIGGER, str).putString(K_TRIGGER_PROFILE, str2).apply();
        OwnLog.log(context, "Hardware power", "Trigger " + str + " -> " + str2);
    }

    public static String triggerProfile(Context context) {
        return prefs(context).getString(K_TRIGGER_PROFILE, PROFILE_EXTREME);
    }

    public static boolean extremeKeepData(Context context) {
        return prefs(context).getBoolean(K_KEEP_DATA, false);
    }

    public static void setExtremeKeepData(Context context, boolean z) {
        prefs(context).edit().putBoolean(K_KEEP_DATA, z).apply();
    }

    public static synchronized String applyProfile(Context context, String str) {
        String str2;
        if (PROFILE_NONE.equals(str)) {
            return restoreProfile(context);
        }
        if (!PROFILE_NONE.equals(activeProfile(context))) {
            restoreProfile(context);
        }
        JSONObject jSONObject = new JSONObject();
        StringBuilder sb = new StringBuilder();
        try {
            jSONObject.put("refreshMode", PowerEfficiency.refreshMode(context));
            jSONObject.put("aodOff", PowerEfficiency.aodOff(context));
            jSONObject.put("scanThrottle", PowerEfficiency.scanThrottle(context));
            jSONObject.put("locationSaver", PowerEfficiency.locationSaver(context));
            jSONObject.put("dark", PowerEfficiency.darkEnforce(context));
            jSONObject.put("timeout30", PowerEfficiency.timeout30(context));
            jSONObject.put(PowerEfficiency.REFRESH_ADAPTIVE, PowerEfficiency.adaptiveBrightness(context));
            jSONObject.put("nfcOff", PowerEfficiency.nfcOff(context));
            jSONObject.put("syncOff", PowerEfficiency.syncOff(context));
            jSONObject.put("idleRestrict", PowerEfficiency.idleRestrict(context));
            jSONObject.put("wifiOn", wifiOn(context));
            jSONObject.put("btOn", btOn(context));
            jSONObject.put("cameraDisabled", cameraDisabled(context));
        } catch (Throwable th) {
        }
        prefs(context).edit().putString(K_SNAPSHOT, jSONObject.toString()).putString(K_ACTIVE, str).apply();
        boolean z = PROFILE_SAVER.equals(str) || PROFILE_EXTREME.equals(str);
        boolean zEquals = PROFILE_EXTREME.equals(str);
        sb.append(PowerEfficiency.setScanThrottle(context, true)).append(StringUtils.LF);
        sb.append(PowerEfficiency.setAdaptiveBrightness(context, true)).append(StringUtils.LF);
        if (zEquals || z) {
            str2 = PowerEfficiency.REFRESH_CAP60;
        } else {
            str2 = PowerEfficiency.REFRESH_ADAPTIVE;
        }
        sb.append(PowerEfficiency.applyRefreshMode(context, str2)).append(StringUtils.LF);
        if (z) {
            sb.append(PowerEfficiency.setAodOff(context, true)).append(StringUtils.LF);
            sb.append(PowerEfficiency.setSyncOff(context, true)).append(StringUtils.LF);
            sb.append(PowerEfficiency.setLocationSaver(context, true)).append(StringUtils.LF);
            sb.append(PowerEfficiency.setNfcOff(context, true)).append(StringUtils.LF);
            PowerEfficiency.setIdleRestrict(context, true);
            sb.append("Idle app restriction on\n");
        }
        if (zEquals) {
            sb.append(PowerEfficiency.setDarkEnforce(context, true)).append(StringUtils.LF);
            sb.append(PowerEfficiency.setTimeout30(context, true)).append(StringUtils.LF);
            sb.append(setComponent(context, "wifi", true)).append(StringUtils.LF);
            sb.append(setComponent(context, "bluetooth", true)).append(StringUtils.LF);
            if (!extremeKeepData(context)) {
                sb.append(setComponent(context, "mobile_data", true)).append(StringUtils.LF);
            } else {
                sb.append("Mobile data kept (Adam's choice)\n");
            }
            sb.append(setComponent(context, "camera", true)).append(StringUtils.LF);
            PowerSuspension.engage(context, "extreme shutdown");
            sb.append("Background apps suspended (cellular voice/SMS path preserved)\n");
        }
        String str3 = "Profile " + str + " applied:\n" + String.valueOf(sb);
        OwnLog.log(context, "Hardware power", str3);
        return str3;
    }

    public static synchronized String restoreProfile(Context context) {
        JSONObject jSONObject;
        String strActiveProfile = activeProfile(context);
        try {
            jSONObject = new JSONObject(prefs(context).getString(K_SNAPSHOT, "{}"));
        } catch (Throwable th) {
            jSONObject = new JSONObject();
        }
        prefs(context).edit().putString(K_ACTIVE, PROFILE_NONE).remove(K_SNAPSHOT).apply();
        if (PROFILE_NONE.equals(strActiveProfile) && jSONObject.length() == 0) {
            return "No profile active; nothing to restore.";
        }
        StringBuilder sb = new StringBuilder();
        if (jSONObject.optBoolean("wifiOn", true)) {
            sb.append(setComponent(context, "wifi", false)).append(StringUtils.LF);
        }
        if (jSONObject.optBoolean("btOn", true)) {
            sb.append(setComponent(context, "bluetooth", false)).append(StringUtils.LF);
        }
        sb.append(setComponent(context, "mobile_data", false)).append(StringUtils.LF);
        if (!jSONObject.optBoolean("cameraDisabled", false)) {
            sb.append(setComponent(context, "camera", false)).append(StringUtils.LF);
        }
        PowerSuspension.release(context, "extreme shutdown");
        sb.append(PowerEfficiency.applyRefreshMode(context, jSONObject.optString("refreshMode", PowerEfficiency.REFRESH_FULL))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setAodOff(context, jSONObject.optBoolean("aodOff", false))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setScanThrottle(context, jSONObject.optBoolean("scanThrottle", false))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setLocationSaver(context, jSONObject.optBoolean("locationSaver", false))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setDarkEnforce(context, jSONObject.optBoolean("dark", false))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setTimeout30(context, jSONObject.optBoolean("timeout30", false))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setAdaptiveBrightness(context, jSONObject.optBoolean(PowerEfficiency.REFRESH_ADAPTIVE, false))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setNfcOff(context, jSONObject.optBoolean("nfcOff", false))).append(StringUtils.LF);
        sb.append(PowerEfficiency.setSyncOff(context, jSONObject.optBoolean("syncOff", false))).append(StringUtils.LF);
        if (!jSONObject.optBoolean("idleRestrict", false)) {
            PowerEfficiency.setIdleRestrict(context, false);
        }
        String str = "Profile " + strActiveProfile + " restored:\n" + String.valueOf(sb);
        OwnLog.log(context, "Hardware power", str);
        return str;
    }

    private static boolean wifiOn(Context context) {
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            return wifiManager != null && wifiManager.isWifiEnabled();
        } catch (Throwable th) {
            return true;
        }
    }

    private static boolean btOn(Context context) {
        try {
            BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
            return defaultAdapter != null && defaultAdapter.isEnabled();
        } catch (Throwable th) {
            return false;
        }
    }

    private static boolean cameraDisabled(Context context) {
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService(DevicePolicyManager.class);
            return devicePolicyManager != null && devicePolicyManager.getCameraDisabled(AdminControl.component(context));
        } catch (Throwable th) {
            return false;
        }
    }

    public static void onScreenOff(Context context) {
        if (TRIGGER_SCREEN_OFF.equals(trigger(context)) && PROFILE_NONE.equals(activeProfile(context))) {
            final Context applicationContext = context.getApplicationContext();
            new Thread(new Runnable() { // from class: app.control.launcher.HardwarePower$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    Context context2 = applicationContext;
                    HardwarePower.applyProfile(context2, HardwarePower.triggerProfile(context2));
                }
            }, "hardware-power").start();
        }
    }

    public static void onWake(Context context) {
        if (TRIGGER_SCREEN_OFF.equals(trigger(context)) && !PROFILE_NONE.equals(activeProfile(context))) {
            final Context applicationContext = context.getApplicationContext();
            new Thread(new Runnable() { // from class: app.control.launcher.HardwarePower$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    HardwarePower.restoreProfile(applicationContext);
                }
            }, "hardware-power").start();
        }
    }

    static void jobCheck(Context context) {
        if (TRIGGER_LOW_BATTERY.equals(trigger(context))) {
            int[] iArrBatteryState = EnergyManager.batteryState(context);
            if (iArrBatteryState[0] >= 0 && iArrBatteryState[0] <= 15 && iArrBatteryState[1] == 0 && PROFILE_NONE.equals(activeProfile(context))) {
                applyProfile(context, triggerProfile(context));
            } else if ((iArrBatteryState[1] == 1 || iArrBatteryState[0] > 25) && !PROFILE_NONE.equals(activeProfile(context))) {
                restoreProfile(context);
            }
        }
    }

    public static void reconcileOnBoot(Context context) {
        if (PROFILE_NONE.equals(activeProfile(context))) {
            return;
        }
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.HardwarePower$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                Context context2 = applicationContext;
                OwnLog.log(context2, "Hardware power", "Boot reconcile restored profile: " + HardwarePower.restoreProfile(context2));
            }
        }, "hardware-power").start();
    }

    public static String statusLine(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("Active profile: ").append(activeProfile(context));
        sb.append(" · trigger: ").append(trigger(context));
        if (!"manual".equals(trigger(context))) {
            sb.append(" -> ").append(triggerProfile(context));
        }
        sb.append(StringUtils.LF).append(PowerEfficiency.drainLine(context));
        return sb.toString();
    }
}
