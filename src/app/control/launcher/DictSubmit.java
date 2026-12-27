/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.apache.commons.io.IOUtils;

public final class DictSubmit {
    public static final int MAX_BATCH = 100;
    public static final long SUBMIT_INTERVAL_MS = 3600000;

    private DictSubmit() {
    }

    public static boolean submittable(String str) {
        int length;
        if (str == null || (length = str.length()) < 2 || length > 30) {
            return false;
        }
        int i = -1;
        for (int i2 = 0; i2 < length; i2++) {
            char cCharAt = str.charAt(i2);
            if (cCharAt == '\'') {
                if (i >= 0) {
                    return false;
                }
                i = i2;
            } else if (cCharAt < 'a' || cCharAt > 'z') {
                return false;
            }
        }
        if (i >= 0 && (i == 0 || i == length - 1)) {
            return false;
        }
        return true;
    }

    public static final class Plan {
        public final List<String> batch;
        public final boolean due;

        Plan(boolean z, List<String> list) {
            this.due = z;
            this.batch = list;
        }
    }

    public static Plan plan(List<String> list, Set<String> set, long j, long j2, int i) {
        boolean z = true;
        int iMax = Math.max(1, Math.min(100, i));
        ArrayList arrayList = new ArrayList();
        if (list != null) {
            for (String str : list) {
                if (arrayList.size() >= iMax) {
                    break;
                }
                if (str != null && submittable(str) && (set == null || !set.contains(str))) {
                    if (!arrayList.contains(str)) {
                        arrayList.add(str);
                    }
                }
            }
        }
        if (arrayList.isEmpty() || (j2 > 0 && j - j2 < 3600000)) {
            z = false;
        }
        if (!z) {
            arrayList = new ArrayList();
        }
        return new Plan(z, arrayList);
    }

    public static String proposalBody(List<String> list) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"words\":[");
        if (list != null) {
            boolean z = true;
            for (String str : list) {
                if (!z) {
                    sb.append(',');
                }
                sb.append('\"');
                for (int i = 0; i < str.length(); i++) {
                    char cCharAt = str.charAt(i);
                    if (cCharAt == '\"' || cCharAt == '\\') {
                        sb.append(IOUtils.DIR_SEPARATOR_WINDOWS);
                    }
                    sb.append(cCharAt);
                }
                sb.append('\"');
                z = false;
            }
        }
        sb.append("]}");
        return sb.toString();
    }
}
