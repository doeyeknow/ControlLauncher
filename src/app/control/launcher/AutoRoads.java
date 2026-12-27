/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

public final class AutoRoads {

    public enum InviteRoad {
        CHAT,
        SOUND
    }

    public enum LocalRoad {
        LAN,
        BLUETOOTH,
        NONE
    }

    private AutoRoads() {
    }

    public static LocalRoad chooseLocal(boolean z, boolean z2, boolean z3) {
        if (z) {
            return LocalRoad.LAN;
        }
        return (z2 && z3) ? LocalRoad.BLUETOOTH : LocalRoad.NONE;
    }

    public static InviteRoad inviteRoad(boolean z) {
        return z ? InviteRoad.CHAT : InviteRoad.SOUND;
    }
}
