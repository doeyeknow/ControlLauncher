/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;

public final class ChannelListGroups {
    public static final int HEADER_PRIVATE = -1;
    public static final int HEADER_PUBLIC = -2;

    private ChannelListGroups() {
    }

    public static List<Integer> rows(boolean[] zArr, int i) {
        ArrayList arrayList = new ArrayList();
        boolean z = false;
        boolean z2 = false;
        for (int i2 = 1; i2 <= i; i2++) {
            if (isPrivate(zArr, i2)) {
                z = true;
            } else {
                z2 = true;
            }
        }
        if (z) {
            arrayList.add(-1);
            for (int i3 = 1; i3 <= i; i3++) {
                if (isPrivate(zArr, i3)) {
                    arrayList.add(Integer.valueOf(i3));
                }
            }
        }
        if (z2) {
            arrayList.add(-2);
            for (int i4 = 1; i4 <= i; i4++) {
                if (!isPrivate(zArr, i4)) {
                    arrayList.add(Integer.valueOf(i4));
                }
            }
        }
        return arrayList;
    }

    private static boolean isPrivate(boolean[] zArr, int i) {
        return zArr != null && i < zArr.length && zArr[i];
    }

    public static int slotAt(List<Integer> list, int i) {
        int iIntValue;
        if (list == null || i < 0 || i >= list.size() || (iIntValue = list.get(i).intValue()) <= 0) {
            return -1;
        }
        return iIntValue;
    }
}
