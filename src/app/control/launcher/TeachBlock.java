/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;

public final class TeachBlock {
    public static final int MAX_ENTRIES = 200;

    private TeachBlock() {
    }

    public static final class Entry {
        public final int index;
        public final String word;

        public Entry(String str, int i) {
            this.word = str;
            this.index = i;
        }
    }

    public static String build(List<Entry> list) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (Entry entry : list) {
            if (entry != null && entry.word != null && WordTable.learnableShape(entry.word) && entry.index >= 5000000 && entry.index < 5050000) {
                String strCodeFor = WordDict.codeFor(entry.index);
                if (!strCodeFor.isEmpty()) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append(entry.word).append(':').append(strCodeFor);
                    i++;
                    if (i >= 200) {
                        break;
                    }
                } else {
                    continue;
                }
            }
        }
        return sb.toString();
    }

    public static List<Entry> parse(String str) {
        int codeString;
        ArrayList arrayList = new ArrayList();
        if (str == null || str.isEmpty()) {
            return arrayList;
        }
        for (String str2 : str.split(",", -1)) {
            if (arrayList.size() >= 200) {
                break;
            }
            int iIndexOf = str2.indexOf(58);
            if (iIndexOf > 0 && iIndexOf != str2.length() - 1) {
                String strSubstring = str2.substring(0, iIndexOf);
                if (WordTable.learnableShape(strSubstring) && (codeString = WordDict.parseCodeString(str2.substring(iIndexOf + 1))) >= 5000000 && codeString < 5050000) {
                    arrayList.add(new Entry(strSubstring, codeString));
                }
            }
        }
        return arrayList;
    }
}
