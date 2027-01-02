package app.control.launcher;

import android.content.ComponentCallbacks2;
import android.content.Context;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 3.347 OOM repair (Tim crash 2026-12-30:
 * OutOfMemoryError on binder thread allocating an
 * AccessibilityEvent, heap 256MB full).
 *
 * One place that knows heap pressure, drops
 * nonessential work under pressure, and evicts the
 * big retained caches on trim. Accessibility service
 * must survive pressure: essential roads (recents
 * window, key events) always run; monitor logging,
 * text/focus sampling and other extras drop first.
 */
public final class HeapGuard347 {

    public static final String MARKER =
            "heap-guard-oom-3.347 relay-presence-oom-guard-3.356 largeHeap-3.356";

    public static final int NORMAL = 0;
    public static final int WARN = 1;
    public static final int CRITICAL = 2;

    private static final AtomicLong droppedEvents =
            new AtomicLong();
    private static final AtomicLong droppedLogs =
            new AtomicLong();
    private static volatile long lastTrimAtMs;
    private static volatile int lastTrimLevel = -1;

    private HeapGuard347() {
    }

    /** Used heap as a fraction of the growth limit. */
    public static double usedFraction() {
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory();
        if (max <= 0) return 0;
        long used = rt.totalMemory() - rt.freeMemory();
        return (double) used / (double) max;
    }

    public static long freeBytes() {
        Runtime rt = Runtime.getRuntime();
        return rt.maxMemory()
                - (rt.totalMemory() - rt.freeMemory());
    }

    public static int pressure() {
        double f = usedFraction();
        if (f >= 0.92 || freeBytes() < 12L * 1024 * 1024) {
            return CRITICAL;
        }
        if (f >= 0.82) return WARN;
        return NORMAL;
    }

    /** Nonessential work (monitor log, sampling) drops
     *  at WARN and above; essential roads never ask. */
    public static boolean dropNonessential() {
        return pressure() >= WARN;
    }

    public static void noteDroppedEvent() {
        droppedEvents.incrementAndGet();
    }

    public static void noteDroppedLog() {
        droppedLogs.incrementAndGet();
    }

    /** Heap line for crash breadcrumbs / diagnostics. */
    public static String breadcrumb() {
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory();
        long used = rt.totalMemory() - rt.freeMemory();
        return "heap-3.347 used=" + (used / 1048576)
                + "MB max=" + (max / 1048576)
                + "MB free=" + (freeBytes() / 1048576)
                + "MB pressure=" + pressure()
                + " droppedEvents=" + droppedEvents.get()
                + " droppedLogs=" + droppedLogs.get()
                + " lastTrim=" + lastTrimLevel
                + " caches356 holoMB="
                + (HolographicIcons328.cacheBytes356()
                        / 1048576)
                + " searchIdx="
                + DecompilerSearch344.memIndexSize356()
                + " personalIcons="
                + PersonalIcons325.cacheSize356()
                + " windowIcons="
                + WindowIcons.cacheSize356()
                + " taskShots="
                + TaskShots.cacheSize356()
                + " presence="
                + RelayPresence.cacheSize356()
                + " presenceSkipped="
                + RelayPresence.skipped356();
    }

    /**
     * Evict retained caches. Called from
     * onTrimMemory / onLowMemory on long-lived hosts
     * (accessibility service) and before big indexing
     * when pressure is already high.
     */
    public static void trim(Context ctx, int level) {
        lastTrimAtMs = System.currentTimeMillis();
        lastTrimLevel = level;
        try {
            DecompilerSearch344.clearMemCache347();
        } catch (Throwable ignored) {
        }
        try {
            HolographicIcons328.clearCache347();
        } catch (Throwable ignored) {
        }
        try {
            PersonalIcons325.clearCache347();
        } catch (Throwable ignored) {
        }
        try {
            WindowIcons.clearCache347();
        } catch (Throwable ignored) {
        }
        try {
            TaskShots.clearCache347();
        } catch (Throwable ignored) {
        }
        try {
            RelayPresence.clearCache356();
        } catch (Throwable ignored) {
        }
        try {
            MonitorLog341.flushAll347(ctx);
        } catch (Throwable ignored) {
        }
        if (level >= ComponentCallbacks2
                .TRIM_MEMORY_RUNNING_CRITICAL) {
            try {
                System.gc();
            } catch (Throwable ignored) {
            }
        }
    }

    public static long lastTrimAtMs() {
        return lastTrimAtMs;
    }
}
