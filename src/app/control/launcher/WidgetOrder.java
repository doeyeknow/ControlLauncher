/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public final class WidgetOrder {
    private WidgetOrder() {
    }

    public static List<Integer> parse(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        HashSet hashSet = new HashSet();
        for (String str2 : str.split(",")) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                try {
                    int i = Integer.parseInt(strTrim);
                    if (i > 0 && hashSet.add(Integer.valueOf(i))) {
                        arrayList.add(Integer.valueOf(i));
                    }
                } catch (NumberFormatException e) {
                }
            }
        }
        return arrayList;
    }

    public static String serialize(List<Integer> list) {
        StringBuilder sb = new StringBuilder();
        Iterator<Integer> it = dedupe(list).iterator();
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(iIntValue);
        }
        return sb.toString();
    }

    public static List<Integer> dedupe(List<Integer> list) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        HashSet hashSet = new HashSet();
        for (Integer num : list) {
            if (num != null && num.intValue() > 0 && hashSet.add(num)) {
                arrayList.add(num);
            }
        }
        return arrayList;
    }

    public static List<Integer> add(List<Integer> list, int i) {
        List<Integer> listDedupe = dedupe(list);
        if (i > 0 && !listDedupe.contains(Integer.valueOf(i))) {
            listDedupe.add(Integer.valueOf(i));
        }
        return listDedupe;
    }

    public static List<Integer> remove(List<Integer> list, int i) {
        List<Integer> listDedupe = dedupe(list);
        listDedupe.remove(Integer.valueOf(i));
        return listDedupe;
    }

    public static List<Integer> moveBy(List<Integer> list, int i, int i2) {
        int iMax;
        List<Integer> listDedupe = dedupe(list);
        int iIndexOf = listDedupe.indexOf(Integer.valueOf(i));
        if (iIndexOf < 0 || i2 == 0 || (iMax = Math.max(0, Math.min(listDedupe.size() - 1, i2 + iIndexOf))) == iIndexOf) {
            return listDedupe;
        }
        listDedupe.remove(iIndexOf);
        listDedupe.add(iMax, Integer.valueOf(i));
        return listDedupe;
    }

    public static List<Integer> retainValid(List<Integer> list, Set<Integer> set) {
        ArrayList arrayList = new ArrayList();
        if (list == null || set == null) {
            return arrayList;
        }
        Iterator<Integer> it = dedupe(list).iterator();
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            if (set.contains(Integer.valueOf(iIntValue))) {
                arrayList.add(Integer.valueOf(iIntValue));
            }
        }
        return arrayList;
    }
}
