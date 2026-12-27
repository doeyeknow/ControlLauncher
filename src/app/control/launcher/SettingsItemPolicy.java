/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;

public final class SettingsItemPolicy {
    private SettingsItemPolicy() {
    }

    public static boolean showHomeAppItem(boolean z) {
        return !z;
    }

    public static boolean isPanelBacked(String str) {
        return "Themes".equals(str) || "Share an app".equals(str);
    }

    public static List<String> visibleTitles(List<String> list, boolean z, boolean z2) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        for (String str : list) {
            if (str != null && (!"Default home app".equals(str) || showHomeAppItem(z))) {
                if (!"Developer options".equals(str) || z2) {
                    arrayList.add(str);
                }
            }
        }
        return arrayList;
    }
}
