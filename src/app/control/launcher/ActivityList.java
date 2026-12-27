/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public final class ActivityList {

    public static final class Raw {
        public final boolean componentEnabled;
        public final boolean debuggable;
        public final boolean exported;
        public final boolean hasShortcut;
        public final String name;
        public final String ownLabel;
        public final boolean packageSuspended;
        public final String permission;
        public final boolean permissionGrantable;
        public final boolean permissionHeld;
        public final String targetActivity;

        public Raw(String str, String str2, boolean z, String str3) {
            this(str, str2, z, str3, null, false, false, true, false, false, false);
        }

        public Raw(String str, String str2, boolean z, String str3, String str4, boolean z2, boolean z3, boolean z4, boolean z5, boolean z6, boolean z7) {
            this.name = str;
            this.ownLabel = str2;
            this.exported = z;
            this.targetActivity = str3;
            this.permission = str4;
            this.permissionHeld = z2;
            this.permissionGrantable = z3;
            this.componentEnabled = z4;
            this.packageSuspended = z5;
            this.debuggable = z6;
            this.hasShortcut = z7;
        }
    }

    public static final class Row {
        public final boolean alias;
        public final String className;
        public final boolean directlyOpenable;
        public final boolean exported;
        public final String label;
        public final String prediction;
        public final String targetShortName;

        Row(String str, String str2, boolean z, boolean z2, String str3, String str4, boolean z3) {
            this.className = str;
            this.label = str2;
            this.exported = z;
            this.alias = z2;
            this.targetShortName = str3;
            this.prediction = str4;
            this.directlyOpenable = z3;
        }
    }

    private ActivityList() {
    }

    public static String shortName(String str) {
        if (str == null) {
            return "";
        }
        int iLastIndexOf = str.lastIndexOf(46);
        if (iLastIndexOf < 0 || iLastIndexOf == str.length() - 1) {
            return str;
        }
        return str.substring(iLastIndexOf + 1);
    }

    public static String displayLabel(String str, String str2) {
        return (str == null || str.trim().length() <= 0) ? shortName(str2) : str;
    }

    public static List<Row> build(List<Raw> list) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        for (Raw raw : list) {
            if (raw != null && raw.name != null && !raw.name.isEmpty()) {
                boolean z = (raw.targetActivity == null || raw.targetActivity.isEmpty()) ? false : true;
                arrayList.add(new Row(raw.name, displayLabel(raw.ownLabel, raw.name), raw.exported, z, z ? shortName(raw.targetActivity) : "", prediction(raw), directlyOpenable(raw)));
            }
        }
        Collections.sort(arrayList, new Comparator<Row>() { // from class: app.control.launcher.ActivityList.1
            @Override // java.util.Comparator
            public int compare(Row row, Row row2) {
                int iCompare = String.CASE_INSENSITIVE_ORDER.compare(row.label, row2.label);
                return iCompare != 0 ? iCompare : row.className.compareTo(row2.className);
            }
        });
        return arrayList;
    }

    public static boolean directlyOpenable(Raw raw) {
        return raw != null && raw.exported && raw.componentEnabled && !raw.packageSuspended && (raw.permission == null || raw.permission.isEmpty() || raw.permissionHeld);
    }

    public static String prediction(Raw raw) {
        if (raw == null) {
            return "";
        }
        if (raw.packageSuspended) {
            return "App suspended — tap: unsuspend (device owner) then launch roads";
        }
        if (!raw.componentEnabled) {
            return "Component disabled — tap: enable via helper, then launch roads";
        }
        if (raw.exported) {
            if (raw.permission == null || raw.permission.isEmpty()) {
                return "Exported — tap to open";
            }
            if (raw.permissionHeld) {
                return "Exported, guard permission held — tap to open";
            }
            if (raw.permissionGrantable) {
                return "Exported, guarded by " + raw.permission + " — tap: grant it to Control, then open";
            }
            return "Exported, guarded by " + raw.permission + " (not grantable — signature-level); tap tries helper/shortcut/task roads";
        }
        if (raw.hasShortcut) {
            return "Not exported, but a launcher shortcut targets it — tap tries shortcut road";
        }
        if (raw.debuggable) {
            return "Not exported, app debuggable — tap tries run-as (app's own identity) road";
        }
        return "Not exported — shell lacks START_ANY_ACTIVITY; tap tries helper/bridge/shortcut/task roads, likely refused";
    }

    public static String summary(List<Row> list) {
        int i = 0;
        int size = list == null ? 0 : list.size();
        if (list != null) {
            Iterator<Row> it = list.iterator();
            while (it.hasNext()) {
                if (it.next().exported) {
                    i++;
                }
            }
        }
        return size + (size == 1 ? " activity · " : " activities · ") + i + " openable";
    }

    public static String refusalDialogBody(String str, String str2, String str3) {
        if (str == null) {
            str = "";
        }
        if (str2 == null) {
            str2 = "";
        }
        String str4 = str + SharePayload.PAGE_PATH + str2;
        String strTrim = str3 != null ? str3.trim() : "";
        if (strTrim.isEmpty()) {
            strTrim = "No reason was given.";
        }
        return str4 + "\n\n" + ceilingNote(strTrim) + strTrim;
    }

    static String ceilingNote(String str) {
        String lowerCase = str == null ? "" : str.toLowerCase();
        if (lowerCase.contains("not exported") || lowerCase.contains("start_not_exported") || lowerCase.contains("not exported from uid")) {
            return "This screen refuses even shell. It is non-exported, and shell (the identity Control's helper, Shizuku, and the bridge all run as) does not hold the START_ANY_ACTIVITY permission — so direct helper starts and bridge `am start` hit the same wall. Non-exported activities can only be started by the owning app, the system, or root. This is a hard Android ceiling, not a Control bug.\n\nExact words from each road tried:\n\n";
        }
        return "This refusal is not the non-exported ceiling — it may be fixable (helper or bridge down, a missing class, or a permission-guarded screen). Exact refusal words:\n\n";
    }
}
