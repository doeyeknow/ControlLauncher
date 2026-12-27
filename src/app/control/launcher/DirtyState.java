/* M1 provenance: exact-patch-java. Verbatim from patches/src/DirtyState.java. Baseline 3.294/499. */
package app.control.launcher;

/** Pure dirty-state logic for editor Save bars (3.150). */
public final class DirtyState {
    private DirtyState() {}

    public static boolean isDirty(String baseline, String current) {
        if (baseline == null) baseline = "";
        if (current == null) current = "";
        return !baseline.equals(current);
    }
}
