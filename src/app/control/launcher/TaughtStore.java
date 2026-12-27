/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public final class TaughtStore {
    public static final int MAX_SCOPES = 500;
    private final Map<String, Set<Integer>> taught = new HashMap();

    public synchronized Set<Integer> forScope(String str) {
        if (!validScope(str)) {
            return Collections.emptySet();
        }
        Set<Integer> set = this.taught.get(str);
        return set == null ? Collections.emptySet() : new HashSet(set);
    }

    public synchronized boolean markTaught(String str, Collection<Integer> collection) {
        boolean zAdd = false;
        if (validScope(str) && collection != null && !collection.isEmpty()) {
            Set<Integer> hashSet = this.taught.get(str);
            if (hashSet == null) {
                if (this.taught.size() >= 500) {
                    return false;
                }
                hashSet = new HashSet<>();
                this.taught.put(str, hashSet);
            }
            for (Integer num : collection) {
                if (num != null && num.intValue() >= 5000000 && num.intValue() < 5050000) {
                    zAdd |= hashSet.add(num);
                }
            }
            return zAdd;
        }
        return false;
    }

    public static boolean validScope(String str) {
        if (str == null || str.isEmpty() || str.length() > 256) {
            return false;
        }
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) <= ' ') {
                return false;
            }
        }
        return true;
    }

    public synchronized String serialize() {
        StringBuilder sb;
        ArrayList<String> arrayList = new ArrayList(this.taught.keySet());
        Collections.sort(arrayList);
        sb = new StringBuilder();
        for (String str : arrayList) {
            Set<Integer> set = this.taught.get(str);
            if (set != null && !set.isEmpty()) {
                ArrayList arrayList2 = new ArrayList(set);
                Collections.sort(arrayList2);
                sb.append(str).append('\t');
                for (int i = 0; i < arrayList2.size(); i++) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append(arrayList2.get(i));
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    public synchronized void load(String str) {
        this.taught.clear();
        if (str != null && !str.isEmpty()) {
            for (String str2 : str.split(StringUtils.LF)) {
                if (this.taught.size() >= 500) {
                    break;
                }
                int iIndexOf = str2.indexOf(9);
                if (iIndexOf > 0) {
                    String strSubstring = str2.substring(0, iIndexOf);
                    if (validScope(strSubstring)) {
                        HashSet hashSet = new HashSet();
                        for (String str3 : str2.substring(iIndexOf + 1).split(",")) {
                            String strTrim = str3.trim();
                            if (!strTrim.isEmpty()) {
                                try {
                                    int i = Integer.parseInt(strTrim);
                                    if (i >= 5000000 && i < 5050000) {
                                        hashSet.add(Integer.valueOf(i));
                                        if (hashSet.size() >= 50000) {
                                            break;
                                        }
                                    }
                                } catch (Exception e) {
                                }
                            }
                        }
                        if (!hashSet.isEmpty()) {
                            this.taught.put(strSubstring, hashSet);
                        }
                    }
                }
            }
        }
    }
}
