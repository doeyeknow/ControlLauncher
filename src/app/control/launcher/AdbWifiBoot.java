/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;

public final class AdbWifiBoot {
    public static final String KEY_LAST_RESULT = "adb_wifi_on_boot_last";
    public static final String KEY_ON_BOOT = "adb_wifi_on_boot";
    public static final String SETTING = "adb_wifi_enabled";

    private AdbWifiBoot() {
    }

    public static boolean enabled(Context context) {
        return Prefs.get(context).getBoolean(KEY_ON_BOOT, false);
    }

    public static boolean wifiDebuggingOn(Context context) {
        try {
            return Settings.Global.getInt(context.getContentResolver(), SETTING, 0) == 1;
        } catch (Exception e) {
            return false;
        }
    }

    public static String lastResult(Context context) {
        return Prefs.get(context).getString(KEY_LAST_RESULT, "");
    }

    public static void setEnabled(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(KEY_ON_BOOT, z).apply();
        if (!z) {
            record(context, "Off — wireless debugging will not be re-enabled at boot (current state unchanged).");
            return;
        }
        String strApplyNow = applyNow(context, "toggle");
        if (!wifiDebuggingOn(context)) {
            Prefs.get(context).edit().putBoolean(KEY_ON_BOOT, false).apply();
            throw new IllegalStateException(strApplyNow);
        }
    }

    public static void onBoot(Context context) {
        if (enabled(context)) {
            final Context applicationContext = context.getApplicationContext();
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.AdbWifiBoot$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AdbWifiBoot.lambda$onBoot$0(applicationContext);
                }
            }, "adb-wifi-boot");
            thread.setDaemon(true);
            thread.start();
        }
    }

    static /* synthetic */ void lambda$onBoot$0(Context context) {
        long[] jArr = {0, 15000, 45000, 90000, 180000};
        for (int i = 0; i < 5; i++) {
            long j = jArr[i];
            if (j > 0) {
                try {
                    Thread.sleep(j);
                } catch (InterruptedException e) {
                    return;
                }
            }
            if (!enabled(context)) {
                return;
            }
            applyNow(context, "boot");
            if (wifiDebuggingOn(context)) {
                return;
            }
        }
    }

    public static String applyNow(Context context, String str) {
        String str2;
        String str3;
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            ComponentName componentName = new ComponentName(context, (Class<?>) AdminReceiver.class);
            if (devicePolicyManager == null || !devicePolicyManager.isDeviceOwnerApp(context.getPackageName())) {
                str3 = "Refused: Control is not the device owner.";
            } else if (debuggingDisallowed(devicePolicyManager, componentName)) {
                str3 = "Refused: the \"Disable debugging features\" restriction is on — turn it off in Device owner policies first.";
            } else {
                devicePolicyManager.setGlobalSetting(componentName, SETTING, "1");
                if (wifiDebuggingOn(context)) {
                    str3 = "Wireless debugging is on (" + str + ").";
                } else {
                    str3 = "Android accepted the write but adb_wifi_enabled still reads 0 (" + str + ") — Wi-Fi off, or Samsung discarded it.";
                }
            }
        } catch (Exception e) {
            String simpleName = e.getClass().getSimpleName();
            if (e.getMessage() != null) {
                str2 = ": " + e.getMessage();
            } else {
                str2 = "";
            }
            str3 = "Refused: " + simpleName + str2;
        }
        record(context, str3);
        return str3;
    }

    private static boolean debuggingDisallowed(DevicePolicyManager devicePolicyManager, ComponentName componentName) {
        try {
            Bundle userRestrictions = devicePolicyManager.getUserRestrictions(componentName);
            return userRestrictions != null && userRestrictions.getBoolean("no_debugging_features");
        } catch (Exception e) {
            return false;
        }
    }

    private static void record(Context context, String str) {
        Prefs.get(context).edit().putString(KEY_LAST_RESULT, str).apply();
        OwnLog.log(context, "Wireless debugging on boot", str);
    }
}
