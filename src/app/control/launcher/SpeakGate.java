/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class SpeakGate {

    public enum Decision {
        SPEAK,
        SKIP_QUIET,
        SKIP_MUTED
    }

    private SpeakGate() {
    }

    public static Decision decide(boolean z, boolean z2, boolean z3) {
        if (z2) {
            return Decision.SKIP_QUIET;
        }
        if (z3) {
            return Decision.SPEAK;
        }
        return !z ? Decision.SKIP_MUTED : Decision.SPEAK;
    }
}
