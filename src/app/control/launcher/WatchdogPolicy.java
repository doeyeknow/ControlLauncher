/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import org.apache.commons.lang3.StringUtils;

public final class WatchdogPolicy {
    public static final long NO_SCHEDULED_RETRY = -1;
    public static final long PING_INTERVAL_MS = 300000;
    private static final long[] BACKOFF_MS = {30000, 60000, 120000, PING_INTERVAL_MS, 600000};

    public enum Action {
        NONE,
        RESTART_DEAD,
        RESTART_STALE
    }

    public enum Blocked {
        NONE,
        WIRELESS_OFF,
        OTHER
    }

    private WatchdogPolicy() {
    }

    public static Action decide(boolean z, BridgeGate.State state, boolean z2) {
        if (z && !z2) {
            if (state == BridgeGate.State.NOT_RUNNING) {
                return Action.RESTART_DEAD;
            }
            return state == BridgeGate.State.STALE ? Action.RESTART_STALE : Action.NONE;
        }
        return Action.NONE;
    }

    public static long backoffDelayMs(int i) {
        if (i <= 0) {
            return 0L;
        }
        if (i > BACKOFF_MS.length) {
            return -1L;
        }
        return BACKOFF_MS[i - 1];
    }

    public static boolean isBackoffExhausted(int i) {
        return i > BACKOFF_MS.length;
    }

    public static int scheduledRetries() {
        return BACKOFF_MS.length;
    }

    public static Blocked classifyFailure(String str) {
        if (str != null && (str.contains("No ADB endpoint found") || str.contains("No wireless-debugging service found"))) {
            return Blocked.WIRELESS_OFF;
        }
        return Blocked.OTHER;
    }

    public static String firstLine(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.trim();
        int iIndexOf = strTrim.indexOf(10);
        return iIndexOf >= 0 ? strTrim.substring(0, iIndexOf).trim() : strTrim;
    }

    public static String stateLine(boolean z, boolean z2, BridgeGate.State state, Blocked blocked, int i, String str) {
        if (!z) {
            return "Off — Deep view is off";
        }
        if (blocked == Blocked.WIRELESS_OFF) {
            return "Waiting — no ADB endpoint answered. Port 5555 is tried first; for first setup, turn on Wireless debugging and the bridge restarts itself.";
        }
        if (state == BridgeGate.State.CURRENT) {
            if (z2) {
                return "Watching — the bridge is up, and restarts itself if it stops";
            }
            return "Starting the watch…";
        }
        if (state == BridgeGate.State.STALE) {
            return "Bridge is running old code — restarting it for the current version…";
        }
        if (state == BridgeGate.State.NOT_RUNNING) {
            if (isBackoffExhausted(i)) {
                return "Bridge down — will retry on the next unlock or when Deep view opens.";
            }
            if (i > 0) {
                return (blocked != Blocked.OTHER || str == null || str.isEmpty()) ? "Bridge down — retrying…" : "Bridge down — retrying…" + StringUtils.SPACE + str;
            }
            return "Bridge down — restarting it…";
        }
        return "Checking the bridge…";
    }
}
