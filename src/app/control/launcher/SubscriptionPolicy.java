/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Collection;
import java.util.TreeSet;

public final class SubscriptionPolicy {
    public static final int BASE_PERIOD_MS = 2000;
    public static final int BLOCKED_SKIP_CYCLES = 10;
    public static final int MAX_OFFLINE_BACKOFF_MS = 60000;
    public static final int MAX_SLOT = 50;
    public static final int MIN_SPACING_MS = 1000;
    public static final int RATE_LIMIT_PAUSE_MS = 60000;
    public static final int RATE_LIMIT_PER_MIN = 600;

    public enum ChannelState {
        OK,
        BLOCKED_NOT_MEMBER,
        BLOCKED_NOT_FOUND,
        RATE_LIMITED,
        OFFLINE,
        UNKNOWN
    }

    private SubscriptionPolicy() {
    }

    public static TreeSet<Integer> normalizeSet(Collection<Integer> collection) {
        TreeSet<Integer> treeSet = new TreeSet<>();
        if (collection == null) {
            return treeSet;
        }
        for (Integer num : collection) {
            if (num != null && num.intValue() >= 1 && num.intValue() <= 50) {
                treeSet.add(num);
            }
        }
        return treeSet;
    }

    public static TreeSet<Integer> toggle(Collection<Integer> collection, int i, boolean z) {
        TreeSet<Integer> treeSetNormalizeSet = normalizeSet(collection);
        if (i < 1 || i > 50) {
            return treeSetNormalizeSet;
        }
        if (z) {
            treeSetNormalizeSet.add(Integer.valueOf(i));
        } else {
            treeSetNormalizeSet.remove(Integer.valueOf(i));
        }
        return treeSetNormalizeSet;
    }

    public static long requestSpacingMs(int i) {
        return i <= 0 ? CamProxy.ANNOUNCE_INTERVAL_MS : Math.max(1000L, (((long) (i + 2000)) - 1) / ((long) i));
    }

    public static int requestsPerMinute(int i) {
        return (int) (60000 / requestSpacingMs(i));
    }

    public static long channelPeriodMs(int i) {
        return i <= 0 ? CamProxy.ANNOUNCE_INTERVAL_MS : requestSpacingMs(i) * ((long) i);
    }

    public static long offlineBackoffMs(int i) {
        if (i <= 0) {
            return 0L;
        }
        if (i == 1) {
            return 15000L;
        }
        return i == 2 ? 30000L : 60000L;
    }

    public static boolean shouldRetryBlocked(int i) {
        return i >= 10;
    }

    public static ChannelState classifyError(String str) {
        if ("not_a_member".equals(str)) {
            return ChannelState.BLOCKED_NOT_MEMBER;
        }
        if ("channel_not_found".equals(str)) {
            return ChannelState.BLOCKED_NOT_FOUND;
        }
        return "rate_limited".equals(str) ? ChannelState.RATE_LIMITED : ChannelState.OFFLINE;
    }
}
