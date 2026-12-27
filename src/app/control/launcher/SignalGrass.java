/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.Settings;
import android.telephony.CellSignalStrength;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import java.util.Iterator;
import java.util.List;

public final class SignalGrass {
    private static final float MIN_SCALE = 0.12f;
    private static final long REFRESH_MS = 20000;
    private static final float FALLBACK_SCALE = 0.35f;
    private static volatile float targetScale = FALLBACK_SCALE;
    private static volatile float shownScale = FALLBACK_SCALE;
    private static volatile String label = "no reading yet";
    private static volatile long lastReadMs = 0;
    private static volatile long lastEaseMs = 0;

    private SignalGrass() {
    }

    public static void pollOnce(Context context) {
        lastReadMs = System.currentTimeMillis();
        try {
            read(context.getApplicationContext());
        } catch (Throwable th) {
        }
    }

    public static void ensureFresh(Context context) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - lastReadMs < 20000) {
            return;
        }
        lastReadMs = jCurrentTimeMillis;
        try {
            read(context.getApplicationContext());
        } catch (Throwable th) {
        }
    }

    public static float currentScale() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        long j = lastEaseMs == 0 ? 0L : jCurrentTimeMillis - lastEaseMs;
        lastEaseMs = jCurrentTimeMillis;
        if (j > 0) {
            shownScale += (targetScale - shownScale) * (1.0f - ((float) Math.exp((-j) / 4000.0d)));
        }
        return shownScale;
    }

    public static String label() {
        return label;
    }

    private static void read(Context context) {
        TelephonyManager telephonyManager;
        SignalStrength signalStrength;
        int i;
        WifiInfo connectionInfo;
        int rssi;
        if (Settings.Global.getInt(context.getContentResolver(), "airplane_mode_on", 0) != 0) {
            targetScale = MIN_SCALE;
            label = "airplane mode — grass at minimum";
            return;
        }
        WifiManager wifiManager = (WifiManager) context.getSystemService("wifi");
        if (wifiManager != null && wifiManager.isWifiEnabled() && (connectionInfo = wifiManager.getConnectionInfo()) != null && connectionInfo.getNetworkId() != -1 && (rssi = connectionInfo.getRssi()) < 0 && rssi > -127) {
            targetScale = map(rssi, -90.0f, -40.0f);
            label = "WiFi " + rssi + " dBm";
            return;
        }
        if (context.checkSelfPermission("android.permission.READ_PHONE_STATE") == 0 && (telephonyManager = (TelephonyManager) context.getSystemService("phone")) != null && Build.VERSION.SDK_INT >= 28 && (signalStrength = telephonyManager.getSignalStrength()) != null) {
            List<CellSignalStrength> cellSignalStrengths = signalStrength.getCellSignalStrengths();
            if (cellSignalStrengths == null) {
                i = Integer.MIN_VALUE;
            } else {
                Iterator<CellSignalStrength> it = cellSignalStrengths.iterator();
                i = Integer.MIN_VALUE;
                while (it.hasNext()) {
                    int dbm = it.next().getDbm();
                    if (dbm != Integer.MAX_VALUE && dbm > i) {
                        i = dbm;
                    }
                }
            }
            if (i != Integer.MIN_VALUE) {
                targetScale = map(i, -120.0f, -70.0f);
                label = "cellular " + i + " dBm";
                return;
            } else {
                int level = signalStrength.getLevel();
                if (level > 0) {
                    targetScale = Math.max(MIN_SCALE, level / 4.0f);
                    label = "cellular level " + level + " of 4";
                    return;
                }
            }
        }
        targetScale = MIN_SCALE;
        label = "no signal reading — grass at minimum";
    }

    private static float map(float f, float f2, float f3) {
        float fMax = Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, (f - f2) / (f3 - f2)));
        return (fMax * fMax * (3.0f - (fMax * 2.0f)) * 0.88f) + MIN_SCALE;
    }
}
