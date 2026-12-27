/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

public final class VoiceAutoplay {
    private VoiceAutoplay() {
    }

    public static boolean shouldAutoplay(boolean z, boolean z2, boolean z3, boolean z4, boolean z5) {
        return (!z || z2 || z3 || z4 || !z5) ? false : true;
    }

    public static boolean shouldRaiseVolume(boolean z, boolean z2, boolean z3) {
        return (z || z2 || z3) ? false : true;
    }
}
