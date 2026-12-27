/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class UpdateVerify {
    private UpdateVerify() {
    }

    public static boolean isValidSha256Hex(String str) {
        if (str == null || str.length() != 64) {
            return false;
        }
        int i = 0;
        while (true) {
            if (i >= str.length()) {
                return true;
            }
            char cCharAt = str.charAt(i);
            boolean z = cCharAt >= '0' && cCharAt <= '9';
            boolean z2 = cCharAt >= 'a' && cCharAt <= 'f';
            boolean z3 = cCharAt >= 'A' && cCharAt <= 'F';
            if (!z && !z2 && !z3) {
                return false;
            }
            i++;
        }
    }

    public static boolean shaMatches(String str, String str2) {
        if (isValidSha256Hex(str) && isValidSha256Hex(str2)) {
            return str.equalsIgnoreCase(str2);
        }
        return false;
    }

    public static boolean certsMatch(List<String> list, List<String> list2) {
        if (list == null || list2 == null || list.isEmpty() || list2.isEmpty()) {
            return false;
        }
        Set<String> setLowerSet = lowerSet(list);
        Set<String> setLowerSet2 = lowerSet(list2);
        if (setLowerSet.isEmpty() || setLowerSet2.isEmpty()) {
            return false;
        }
        return setLowerSet.equals(setLowerSet2);
    }

    private static Set<String> lowerSet(List<String> list) {
        HashSet hashSet = new HashSet();
        for (String str : list) {
            if (str != null) {
                String lowerCase = str.trim().toLowerCase(Locale.US);
                if (isValidSha256Hex(lowerCase)) {
                    hashSet.add(lowerCase);
                }
            }
        }
        return hashSet;
    }

    public static String verifyDownload(String str, String str2, long j, long j2, String str3, String str4, int i, int i2, List<String> list, List<String> list2) {
        if (!shaMatches(str, str2)) {
            return "The download's checksum did not match the update file, so it was deleted. Nothing was installed.";
        }
        if (j > 0 && j2 != j) {
            return "The download arrived incomplete, so it was deleted. Nothing was installed.";
        }
        if (str3 == null || str4 == null || !str3.equals(str4)) {
            return "The download is not a Control update, so it was deleted. Nothing was installed.";
        }
        if (i2 != i) {
            return "The download is not the version the update file promised, so it was deleted. Nothing was installed.";
        }
        if (!certsMatch(list, list2)) {
            return "The download was not signed with Control's key, so it was deleted. Nothing was installed.";
        }
        return null;
    }
}
