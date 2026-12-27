/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class BridgeGate {
    public static final int HOLD_WATCH_VERSION = 20;

    public enum State {
        UNKNOWN,
        NOT_RUNNING,
        STALE,
        CURRENT
    }

    private BridgeGate() {
    }

    public static int parseVersion(JSONObject jSONObject) {
        if (jSONObject == null) {
            return 0;
        }
        return jSONObject.optInt("version", 0);
    }

    public static State classify(boolean z, int i) {
        if (z) {
            return i >= 20 ? State.CURRENT : State.STALE;
        }
        return State.NOT_RUNNING;
    }

    public static boolean wantService(boolean z, boolean z2, State state) {
        return z && z2;
    }

    public static boolean wantHoldWatch(boolean z, boolean z2, State state) {
        return z && z2 && state == State.CURRENT;
    }

    public static boolean isStaleRefusal(JSONObject jSONObject) {
        if (jSONObject == null || jSONObject.optBoolean("ok", false)) {
            return false;
        }
        int version = parseVersion(jSONObject);
        if (version <= 0 || version >= 20) {
            return jSONObject.optString("error", "").contains("not on the bridge allowlist");
        }
        return true;
    }

    public static String stateLine(boolean z, boolean z2, State state, boolean z3) {
        if (!z) {
            return "Off — the switch is off";
        }
        if (!z2) {
            return "Off — overlay permission not granted (tap below to allow it)";
        }
        if (z3) {
            if (state == State.CURRENT) {
                return "On — bottom strip or hold anywhere opens the ring";
            }
            if (state == State.STALE) {
                return "On — bottom strip opens the ring; restart the bridge for hold-anywhere";
            }
            if (state == State.NOT_RUNNING) {
                return "On — bottom strip opens the ring; Deep view is off for hold-anywhere";
            }
            return "On — bottom strip opens the ring";
        }
        return "Starting — the bottom strip is starting…";
    }

    public static String versionFragment(int i) {
        return i > 0 ? "v" + i + StringUtils.SPACE : "";
    }

    public static String versionName(int i) {
        return i > 0 ? "v" + i : "unversioned";
    }
}
