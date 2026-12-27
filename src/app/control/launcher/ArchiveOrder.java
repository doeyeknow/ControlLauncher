/* M1 provenance: exact-patch-java. Verbatim from patches/src/ArchiveOrder.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.List;

/** Pure next-item selection for archive advance (3.150). */
public final class ArchiveOrder {
    private ArchiveOrder() {}

    /**
     * First eligible index after current, else last eligible
     * before current, else -1. Current is never chosen.
     */
    public static int nextIndex(List<Boolean> eligible,
                                int current) {
        if (eligible == null) return -1;
        for (int i = current + 1; i < eligible.size(); i++) {
            if (Boolean.TRUE.equals(eligible.get(i))) return i;
        }
        for (int i = Math.min(current, eligible.size()) - 1;
             i >= 0; i--) {
            if (Boolean.TRUE.equals(eligible.get(i))) return i;
        }
        return -1;
    }
}
