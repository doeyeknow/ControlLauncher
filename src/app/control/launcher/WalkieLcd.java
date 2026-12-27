/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.List;

public final class WalkieLcd {
    public static final String EMPTY_TICKER = "NO USERS CONNECTED";

    private WalkieLcd() {
    }

    public static String readoutLine(int i, String str, boolean z) {
        return "CH " + i + " · " + (z ? "PRIVATE" : "OPEN") + " · " + ((str == null || str.trim().isEmpty()) ? "—" : str.trim());
    }

    public static String tickerText(List<String> list) {
        if (list == null || list.isEmpty()) {
            return EMPTY_TICKER;
        }
        StringBuilder sb = new StringBuilder("CONNECTED: ");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append("  •  ");
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    public static boolean scrollEnabled(boolean z, float f) {
        return !z && f > SkyCycle.ICE_SOLID_C;
    }
}
