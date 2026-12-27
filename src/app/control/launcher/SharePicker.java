/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

public final class SharePicker {

    public static final class Raw {
        public final long apkSizeBytes;
        public final String label;
        public final boolean launchable;
        public final String pkg;

        public Raw(String str, String str2, boolean z, long j) {
            this.pkg = str;
            this.label = str2;
            this.launchable = z;
            this.apkSizeBytes = j;
        }
    }

    public static final class Row {
        public final long apkSizeBytes;
        public final String label;
        public final String pkg;

        Row(String str, String str2, long j) {
            this.pkg = str;
            this.label = str2;
            this.apkSizeBytes = j;
        }
    }

    private SharePicker() {
    }

    public static List<Raw> prependSelf(List<Raw> list, String str, String str2, long j) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Raw(str, str2, true, j));
        if (list != null) {
            arrayList.addAll(list);
        }
        return arrayList;
    }

    public static List<Row> shape(List<Raw> list, String str) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        HashSet hashSet = new HashSet();
        for (Raw raw : list) {
            if (raw != null && raw.pkg != null && !raw.pkg.trim().isEmpty() && raw.launchable && raw.apkSizeBytes > 0 && hashSet.add(raw.pkg)) {
                arrayList.add(new Row(raw.pkg, (raw.label == null || raw.label.trim().isEmpty()) ? raw.pkg : raw.label, raw.apkSizeBytes));
            }
        }
        final String strSelf = str == null ? "" : str; // M2: capture copy for comparator

        Collections.sort(arrayList, new Comparator<Row>() { // from class: app.control.launcher.SharePicker.1
            @Override // java.util.Comparator
            public int compare(Row row, Row row2) {
                boolean zEquals = strSelf.equals(row.pkg);
                if (zEquals != strSelf.equals(row2.pkg)) {
                    return zEquals ? -1 : 1;
                }
                int iCompareToIgnoreCase = row.label.compareToIgnoreCase(row2.label);
                return iCompareToIgnoreCase != 0 ? iCompareToIgnoreCase : row.pkg.compareTo(row2.pkg);
            }
        });
        return arrayList;
    }
}
