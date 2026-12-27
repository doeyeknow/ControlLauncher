/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.provider.Settings;
import android.view.Window;
import android.view.WindowManager;

public final class PowerSaver {
    private static final String[] ANIMATION_KEYS = {"window_animation_scale", "transition_animation_scale", "animator_duration_scale"};
    private static final float SAVER_BRIGHTNESS = 0.05f;

    private PowerSaver() {
    }

    public static boolean isActive(Context context) {
        try {
            return Prefs.get(context).getBoolean(Prefs.KEY_POWER_SAVER_ON, false);
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean autoOn(Context context) {
        try {
            return Prefs.get(context).getBoolean(Prefs.KEY_POWER_SAVER_AUTO, true);
        } catch (Throwable th) {
            return true;
        }
    }

    public static void setAutoOn(Context context, boolean z) {
        try {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_POWER_SAVER_AUTO, z).apply();
        } catch (Throwable th) {
        }
        if (z) {
            checkBattery(context);
        }
    }

    public static void setActive(Context context, boolean z) {
        try {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_POWER_SAVER_ON, z).apply();
        } catch (Throwable th) {
        }
        try {
            SubscriptionService.reconcile(context);
        } catch (Throwable th2) {
        }
        try {
            MeshInternet.reconcile(context, true);
        } catch (Throwable th3) {
        }
        if (!z) {
            try {
                BridgeWatchdogService.kick(context);
            } catch (Throwable th4) {
            }
        }
        applySystemAnimationScales(context, z);
        try {
            if (z) {
                PowerSuspension.engage(context, PowerSuspension.REASON_SAVER);
            } else {
                PowerSuspension.release(context, PowerSuspension.REASON_SAVER);
            }
        } catch (Throwable th5) {
        }
    }

    private static void applySystemAnimationScales(Context context, final boolean z) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.PowerSaver$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                PowerSaver.lambda$applySystemAnimationScales$0(z, applicationContext);
            }
        }, "saver-animation-scales").start();
    }

    static /* synthetic */ void lambda$applySystemAnimationScales$0(boolean z, Context context) {
        ShellBridgeClient.Response response;
        try {
            for (String str : ANIMATION_KEYS) {
                String str2 = "saver_prev_" + str;
                if (z) {
                    float f = Settings.Global.getFloat(context.getContentResolver(), str, 1.0f);
                    if (Prefs.get(context).getFloat(str2, -1.0f) < SkyCycle.ICE_SOLID_C) {
                        Prefs.get(context).edit().putFloat(str2, f).apply();
                    }
                    ShellBridgeClient.Response response2 = BridgeControl.settingPut(context, BridgeControl.ORIGIN_UI, "global", str, "0");
                    if (response2 == null || !response2.ok) {
                        Prefs.get(context).edit().remove(str2).apply();
                    }
                } else {
                    float f2 = Prefs.get(context).getFloat(str2, -1.0f);
                    if (f2 >= SkyCycle.ICE_SOLID_C && (response = BridgeControl.settingPut(context, BridgeControl.ORIGIN_UI, "global", str, String.valueOf(f2))) != null && response.ok) {
                        Prefs.get(context).edit().remove(str2).apply();
                    }
                }
            }
        } catch (Throwable th) {
        }
    }

    public static void restoreScalesIfNeeded(Context context) {
        try {
            if (isActive(context)) {
                return;
            }
            boolean z = false;
            for (String str : ANIMATION_KEYS) {
                if (Prefs.get(context).getFloat("saver_prev_" + str, -1.0f) >= SkyCycle.ICE_SOLID_C) {
                    z = true;
                }
            }
            if (z) {
                applySystemAnimationScales(context, false);
            }
        } catch (Throwable th) {
        }
    }

    public static int checkBattery(Context context) {
        int i = -1;
        try {
            Intent intentRegisterReceiver = context.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                return -1;
            }
            int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
            int intExtra2 = intentRegisterReceiver.getIntExtra("scale", -1);
            int intExtra3 = intentRegisterReceiver.getIntExtra("status", -1);
            int iLevelPercent = PowerSaverPolicy.levelPercent(intExtra, intExtra2);
            boolean z = intExtra3 == 2 || intExtra3 == 5;
            try {
                int i2 = Prefs.get(context).getInt(Prefs.KEY_POWER_SAVER_LAST_LEVEL, -1);
                if (PowerSaverPolicy.shouldExitForCharging(z)) {
                    if (isActive(context)) {
                        setActive(context, false);
                    }
                } else if (!isActive(context) && PowerSaverPolicy.autoShouldEnable(iLevelPercent, z, autoOn(context), i2)) {
                    setActive(context, true);
                }
                if (iLevelPercent >= 0) {
                    Prefs.get(context).edit().putInt(Prefs.KEY_POWER_SAVER_LAST_LEVEL, iLevelPercent).apply();
                    return iLevelPercent;
                }
                return iLevelPercent;
            } catch (Throwable th) {
                i = iLevelPercent;
            }
        } catch (Throwable th2) {
        }
        return i;
    }

    public static int batteryPercent(Context context) {
        try {
            Intent intentRegisterReceiver = context.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                return -1;
            }
            return PowerSaverPolicy.levelPercent(intentRegisterReceiver.getIntExtra("level", -1), intentRegisterReceiver.getIntExtra("scale", -1));
        } catch (Throwable th) {
            return -1;
        }
    }

    public static void applyWindow(Activity activity) {
        float f;
        try {
            Window window = activity.getWindow();
            if (window == null) {
                return;
            }
            WindowManager.LayoutParams attributes = window.getAttributes();
            if (isActive(activity)) {
                f = 0.05f;
            } else {
                f = -1.0f;
            }
            if (attributes.screenBrightness != f) {
                attributes.screenBrightness = f;
                window.setAttributes(attributes);
            }
        } catch (Throwable th) {
        }
    }
}
