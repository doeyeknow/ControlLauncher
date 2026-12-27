/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

final class LockedApps {
    private LockedApps() {
    }

    static Set<String> all(Context context) {
        return new TreeSet(Prefs.get(context).getStringSet(Prefs.KEY_LOCKED_APPS, Collections.emptySet()));
    }

    static boolean isLocked(Context context, String str) {
        return str != null && all(context).contains(str);
    }

    static boolean toggle(Context context, String str) {
        boolean z;
        Set<String> setAll = all(context);
        if (setAll.contains(str)) {
            setAll.remove(str);
            z = false;
        } else {
            setAll.add(str);
            z = true;
        }
        Prefs.get(context).edit().putStringSet(Prefs.KEY_LOCKED_APPS, setAll).apply();
        if (z) {
            PowerSuspension.freeIfSuspended(context, str);
        }
        OwnLog.log(context, "Locked apps", (z ? "Locked " : "Unlocked ") + str);
        return z;
    }
}
