/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Locale;
import org.apache.commons.io.FileUtils;

public final class DeviceMeters {
    public static final String UNAVAILABLE = "Unavailable";

    public static final class Reading {
        public final boolean available;
        public final double fraction;
        public final String numbers;
        public final boolean warn;

        public Reading(boolean z, double d, String str, boolean z2) {
            this.available = z;
            this.fraction = d;
            this.numbers = str;
            this.warn = z2;
        }

        public static Reading unavailable() {
            return new Reading(false, Double.NaN, DeviceMeters.UNAVAILABLE, false);
        }
    }

    private DeviceMeters() {
    }

    public static String formatBytes(long j) {
        if (j < 0) {
            return UNAVAILABLE;
        }
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return Math.round(j / 1024.0d) + " KB";
        }
        if (j < 1073741824) {
            return String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
        }
        return String.format(Locale.US, "%.1f GB", Double.valueOf(j / 1.073741824E9d));
    }

    public static String formatUsedTotal(long j, long j2) {
        if (j < 0 || j2 <= 0 || j > j2) {
            return UNAVAILABLE;
        }
        if (j2 < FileUtils.ONE_MB) {
            return Math.round(j / 1024.0d) + " / " + Math.round(j2 / 1024.0d) + " KB";
        }
        if (j2 < 1073741824) {
            return String.format(Locale.US, "%.1f / %.1f MB", Double.valueOf(j / 1048576.0d), Double.valueOf(j2 / 1048576.0d));
        }
        return String.format(Locale.US, "%.1f / %.1f GB", Double.valueOf(j / 1.073741824E9d), Double.valueOf(j2 / 1.073741824E9d));
    }

    public static double usedFraction(long j, long j2) {
        if (j2 <= 0 || j < 0 || j > j2) {
            return Double.NaN;
        }
        return j / j2;
    }

    public static String formatPercent(double d) {
        if (Double.isNaN(d)) {
            return UNAVAILABLE;
        }
        return Math.round(Math.max(0.0d, Math.min(1.0d, d)) * 100.0d) + "%";
    }

    public static final class CpuSample {
        public final long idle;
        public final long total;

        public CpuSample(long j, long j2) {
            this.total = j;
            this.idle = j2;
        }
    }

    public static CpuSample parseCpuLine(String str) {
        if (str == null) {
            return null;
        }
        String[] strArrSplit = str.trim().split("\\s+");
        if (strArrSplit.length < 5 || !"cpu".equals(strArrSplit[0])) {
            return null;
        }
        long j = 0;
        long j2 = 0;
        for (int i = 1; i < strArrSplit.length; i++) {
            try {
                long j3 = Long.parseLong(strArrSplit[i]);
                if (j3 < 0) {
                    return null;
                }
                j += j3;
                if (i == 4 || i == 5) {
                    j2 += j3;
                }
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (j <= 0 || j2 < 0 || j2 > j) {
            return null;
        }
        return new CpuSample(j, j2);
    }

    public static double cpuUsage(CpuSample cpuSample, CpuSample cpuSample2) {
        if (cpuSample == null || cpuSample2 == null) {
            return Double.NaN;
        }
        long j = cpuSample2.total - cpuSample.total;
        long j2 = cpuSample2.idle - cpuSample.idle;
        if (j <= 0 || j2 < 0 || j2 > j) {
            return Double.NaN;
        }
        return 1.0d - (j2 / j);
    }

    public static String cpuLabel(double d) {
        if (Double.isNaN(d)) {
            return UNAVAILABLE;
        }
        return formatPercent(d) + " · approx";
    }

    public static String batteryLabel(int i, boolean z) {
        if (i < 0 || i > 100) {
            return UNAVAILABLE;
        }
        if (!z || i < 100) {
            return z ? i + "% · Charging" : i + "%";
        }
        return "100% · Full";
    }

    public static boolean batteryWarn(int i, boolean z) {
        return i >= 0 && i < 20 && !z;
    }

    public static String trafficLabel(long j, long j2) {
        if (j < 0 || j2 < 0) {
            return UNAVAILABLE;
        }
        return "RX " + formatBytes(j) + " · TX " + formatBytes(j2);
    }

    public static double mobileShare(long j, long j2, long j3, long j4) {
        if (j < 0 || j2 < 0 || j3 < 0 || j4 < 0) {
            return Double.NaN;
        }
        long j5 = j + j2;
        long j6 = j3 + j4;
        if (j6 <= 0 || j5 > j6) {
            return Double.NaN;
        }
        return j5 / j6;
    }
}
