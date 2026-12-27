/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.TrafficStats;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import java.io.BufferedReader;
import java.io.FileReader;

public final class DeviceMeterReads {
    public static final int CPU_SAMPLE_DELAY_MS = 300;

    private DeviceMeterReads() {
    }

    public static DeviceMeters.Reading readMemory(Context context) {
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService("activity");
            if (activityManager == null) {
                return DeviceMeters.Reading.unavailable();
            }
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            long j = memoryInfo.totalMem;
            long j2 = memoryInfo.availMem;
            if (j > 0 && j2 >= 0 && j2 <= j) {
                long j3 = j - j2;
                return new DeviceMeters.Reading(true, DeviceMeters.usedFraction(j3, j), DeviceMeters.formatUsedTotal(j3, j), false);
            }
            return DeviceMeters.Reading.unavailable();
        } catch (Exception e) {
            return DeviceMeters.Reading.unavailable();
        }
    }

    public static DeviceMeters.Reading readBattery(Context context) {
        int iRound;
        try {
            BatteryManager batteryManager = (BatteryManager) context.getSystemService("batterymanager");
            if (batteryManager == null) {
                iRound = -1;
            } else {
                iRound = batteryManager.getIntProperty(4);
            }
        } catch (Exception e) {
            iRound = -1;
        }
        Intent intentRegisterReceiver = null;
        try {
            intentRegisterReceiver = context.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
        } catch (Exception e2) {
        }
        boolean z = false;
        if (intentRegisterReceiver != null) {
            try {
                int intExtra = intentRegisterReceiver.getIntExtra("status", -1);
                z = intExtra == 2 || intExtra == 5;
                if (iRound < 0 || iRound > 100) {
                    int intExtra2 = intentRegisterReceiver.getIntExtra("level", -1);
                    int intExtra3 = intentRegisterReceiver.getIntExtra("scale", -1);
                    if (intExtra2 >= 0 && intExtra3 > 0) {
                        iRound = Math.round((intExtra2 * 100.0f) / intExtra3);
                    }
                }
            } catch (Exception e3) {
                return DeviceMeters.Reading.unavailable();
            }
        }
        if (iRound >= 0 && iRound <= 100) {
            return new DeviceMeters.Reading(true, ((double) iRound) / 100.0d, DeviceMeters.batteryLabel(iRound, z), DeviceMeters.batteryWarn(iRound, z));
        }
        return DeviceMeters.Reading.unavailable();
    }

    public static DeviceMeters.Reading readStorage() {
        try {
            StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
            long blockSizeLong = statFs.getBlockSizeLong();
            long blockCountLong = statFs.getBlockCountLong() * blockSizeLong;
            long availableBlocksLong = statFs.getAvailableBlocksLong() * blockSizeLong;
            if (blockCountLong > 0 && availableBlocksLong >= 0 && availableBlocksLong <= blockCountLong) {
                long j = blockCountLong - availableBlocksLong;
                return new DeviceMeters.Reading(true, DeviceMeters.usedFraction(j, blockCountLong), DeviceMeters.formatUsedTotal(j, blockCountLong), false);
            }
            return DeviceMeters.Reading.unavailable();
        } catch (Exception e) {
            return DeviceMeters.Reading.unavailable();
        }
    }

    public static DeviceMeters.Reading readData() {
        String str;
        try {
            long totalRxBytes = TrafficStats.getTotalRxBytes();
            long totalTxBytes = TrafficStats.getTotalTxBytes();
            if (totalRxBytes >= 0 && totalTxBytes >= 0) {
                double dMobileShare = DeviceMeters.mobileShare(TrafficStats.getMobileRxBytes(), TrafficStats.getMobileTxBytes(), totalRxBytes, totalTxBytes);
                String str2 = DeviceMeters.trafficLabel(totalRxBytes, totalTxBytes) + " · since boot";
                if (!Double.isNaN(dMobileShare)) {
                    str = str2;
                } else {
                    str = str2 + " · mobile share unknown";
                }
                return new DeviceMeters.Reading(true, dMobileShare, str, false);
            }
            return DeviceMeters.Reading.unavailable();
        } catch (Exception e) {
            return DeviceMeters.Reading.unavailable();
        }
    }

    public static DeviceMeters.Reading readCpu() {
        try {
            DeviceMeters.CpuSample cpuSample = readCpuSample();
            if (cpuSample == null) {
                return DeviceMeters.Reading.unavailable();
            }
            try {
                Thread.sleep(300L);
                double dCpuUsage = DeviceMeters.cpuUsage(cpuSample, readCpuSample());
                return Double.isNaN(dCpuUsage) ? DeviceMeters.Reading.unavailable() : new DeviceMeters.Reading(true, dCpuUsage, DeviceMeters.cpuLabel(dCpuUsage), false);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return DeviceMeters.Reading.unavailable();
            }
        } catch (Exception e2) {
            return DeviceMeters.Reading.unavailable();
        }
    }

    private static DeviceMeters.CpuSample readCpuSample() {
        String line;
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader("/proc/stat"));
            do {
                try {
                    line = bufferedReader.readLine();
                    if (line == null) {
                        bufferedReader.close();
                        return null;
                    }
                } catch (Throwable th) {
                    try {
                        bufferedReader.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
                // M2: jadx stray 'return null' removed; loop reads until the aggregate cpu line
            } while (!line.startsWith("cpu "));
            DeviceMeters.CpuSample cpuLine = DeviceMeters.parseCpuLine(line);
            bufferedReader.close();
            return cpuLine;
        } catch (Exception e) {
            return null;
        }
    }
}
