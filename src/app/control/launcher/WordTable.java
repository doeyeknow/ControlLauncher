/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public final class WordTable {
    public static final int LEARNED_BASE = 5000000;
    public static final int MAX_LEARNED = 50000;
    private boolean atCap;
    private final DictFile.Parsed base;
    private final int[] sorted;
    private final Map<String, Integer> learnedByWord = new HashMap();
    private final Map<Integer, String> learnedByIndex = new HashMap();
    private final Map<Integer, String> learnedAliases = new HashMap();
    private int nextLearned = LEARNED_BASE;

    public WordTable(DictFile.Parsed parsed) {
        if (parsed == null) {
            throw new IllegalArgumentException("null base");
        }
        this.base = parsed;
        int iCount = parsed.count();
        Integer[] numArr = new Integer[iCount];
        final String[] strArr = new String[parsed.count()];
        for (int i = 0; i < parsed.count(); i++) {
            numArr[i] = Integer.valueOf(i);
            strArr[i] = parsed.wordAt(i).toLowerCase(Locale.ROOT);
        }
        Arrays.sort(numArr, new Comparator<Integer>() { // from class: app.control.launcher.WordTable.1
            @Override // java.util.Comparator
            public int compare(Integer num, Integer num2) {
                int iCompareTo = strArr[num.intValue()].compareTo(strArr[num2.intValue()]);
                return iCompareTo != 0 ? iCompareTo : Integer.compare(num.intValue(), num2.intValue());
            }
        });
        this.sorted = new int[parsed.count()];
        for (int i2 = 0; i2 < iCount; i2++) {
            this.sorted[i2] = numArr[i2].intValue();
        }
    }

    public static WordTable fromWords(String[] strArr) {
        StringBuilder sb = new StringBuilder();
        for (String str : strArr) {
            sb.append(str).append('\n');
        }
        byte[] bArrBuild = DictFile.build(sb.toString().getBytes(StandardCharsets.UTF_8));
        DictFile.Parsed parsed = bArrBuild == null ? null : DictFile.parse(bArrBuild);
        if (parsed == null) {
            throw new IllegalStateException("builtin list rejected");
        }
        return new WordTable(parsed);
    }

    public synchronized int baseCount() {
        return this.base.count();
    }

    public synchronized String baseWordAt(int i) {
        return this.base.wordAt(i);
    }

    public synchronized Integer baseIndex(String str) {
        if (str != null) {
            if (!str.isEmpty()) {
                int length = this.sorted.length - 1;
                int i = 0;
                int i2 = -1;
                while (i <= length) {
                    int i3 = (i + length) >>> 1;
                    int iCompareTo = this.base.wordAt(this.sorted[i3]).toLowerCase(Locale.ROOT).compareTo(str);
                    if (iCompareTo < 0) {
                        i = i3 + 1;
                    } else if (iCompareTo > 0) {
                        length = i3 - 1;
                    } else {
                        length = i3 - 1;
                        i2 = i3;
                    }
                }
                return i2 >= 0 ? Integer.valueOf(this.sorted[i2]) : null;
            }
        }
        return null;
    }

    public synchronized String wordAt(int i) {
        if (i >= 0) {
            if (i < this.base.count()) {
                return this.base.wordAt(i);
            }
        }
        String str = this.learnedByIndex.get(Integer.valueOf(i));
        if (str != null) {
            return str;
        }
        return this.learnedAliases.get(Integer.valueOf(i));
    }

    public synchronized Integer learnedIndex(String str) {
        return this.learnedByWord.get(str);
    }

    public synchronized int learnedCount() {
        return this.learnedByWord.size();
    }

    public synchronized List<String> learnedWordsByIndex() {
        ArrayList arrayList;
        ArrayList arrayList2 = new ArrayList(this.learnedByIndex.keySet());
        arrayList2.sort(null);
        arrayList = new ArrayList(arrayList2.size());
        Iterator it = arrayList2.iterator();
        while (it.hasNext()) {
            arrayList.add(this.learnedByIndex.get(Integer.valueOf(((Integer) it.next()).intValue())));
        }
        return arrayList;
    }

    public synchronized boolean atCap() {
        return this.atCap;
    }

    public synchronized int learn(String str) {
        if (str != null) {
            if (learnableShape(str)) {
                if (baseIndex(str) != null) {
                    return -1;
                }
                Integer num = this.learnedByWord.get(str);
                if (num != null) {
                    return num.intValue();
                }
                if (this.learnedByWord.size() >= 50000) {
                    this.atCap = true;
                    return -1;
                }
                int i = this.nextLearned;
                this.nextLearned = i + 1;
                this.learnedByWord.put(str, Integer.valueOf(i));
                this.learnedByIndex.put(Integer.valueOf(i), str);
                return i;
            }
        }
        return -1;
    }

    public synchronized boolean adopt(String str, int i) {
        if (str != null) {
            if (learnableShape(str)) {
                if (i >= 5000000 && i < 5050000) {
                    if (baseIndex(str) != null) {
                        if (this.learnedByIndex.containsKey(Integer.valueOf(i))) {
                            return false;
                        }
                        if (str.equals(this.learnedAliases.get(Integer.valueOf(i)))) {
                            return false;
                        }
                        this.learnedAliases.put(Integer.valueOf(i), str);
                        if (i >= this.nextLearned) {
                            this.nextLearned = i + 1;
                        }
                        return true;
                    }
                    Integer num = this.learnedByWord.get(str);
                    if (num != null && num.intValue() == i) {
                        return false;
                    }
                    String str2 = this.learnedByIndex.get(Integer.valueOf(i));
                    if (str2 != null && !str2.equals(str)) {
                        this.learnedByWord.remove(str2);
                    }
                    if (num != null) {
                        this.learnedByIndex.remove(num);
                        this.learnedAliases.put(num, str);
                    }
                    this.learnedByWord.put(str, Integer.valueOf(i));
                    this.learnedByIndex.put(Integer.valueOf(i), str);
                    if (i >= this.nextLearned) {
                        this.nextLearned = i + 1;
                    }
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    public synchronized int learnFromText(String str) {
        int i = 0;
        if (str != null) {
            if (!str.isEmpty()) {
                int length = str.length();
                int i2 = 0;
                while (i < length) {
                    if (WordDict.isWordChar(str.charAt(i))) {
                        int i3 = i + 1;
                        while (i3 < length && WordDict.isWordChar(str.charAt(i3))) {
                            i3++;
                        }
                        String strSubstring = str.substring(i, i3);
                        if (WordDict.hasLetter(strSubstring) && learnableForm(strSubstring)) {
                            String lowerCase = strSubstring.toLowerCase(Locale.ROOT);
                            if (this.learnedByWord.get(lowerCase) == null && baseIndex(lowerCase) == null && learn(lowerCase) >= 5000000) {
                                i2++;
                            }
                        }
                        i = i3;
                    } else {
                        i++;
                    }
                }
                return i2;
            }
        }
        return 0;
    }

    static boolean learnableForm(String str) {
        if (str.length() < 2 || str.length() > 64) {
            return false;
        }
        if (WordDict.isAllLower(str)) {
            return true;
        }
        return WordDict.isCapitalized(str);
    }

    static boolean learnableShape(String str) {
        if (str.length() < 2 || str.length() > 64) {
            return false;
        }
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt != '\'' && !Character.isLetter(cCharAt)) {
                return false;
            }
            if (Character.isLetter(cCharAt) && !Character.isLowerCase(cCharAt)) {
                return false;
            }
        }
        return true;
    }

    public synchronized String serializeLearned() {
        StringBuilder sb;
        ArrayList arrayList = new ArrayList(this.learnedByIndex.keySet());
        arrayList.sort(null);
        sb = new StringBuilder();
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            int iIntValue = ((Integer) it.next()).intValue();
            sb.append(iIntValue).append(' ').append(this.learnedByIndex.get(Integer.valueOf(iIntValue))).append('\n');
        }
        return sb.toString();
    }

    public synchronized int loadLearned(String str) {
        int iIndexOf;
        if (str != null) {
            if (!str.isEmpty()) {
                HashSet hashSet = new HashSet();
                HashSet hashSet2 = new HashSet();
                int i = 0;
                for (String str2 : str.split(StringUtils.LF)) {
                    String strTrim = str2.trim();
                    if (!strTrim.isEmpty() && (iIndexOf = strTrim.indexOf(32)) > 0) {
                        try {
                            int i2 = Integer.parseInt(strTrim.substring(0, iIndexOf));
                            String strTrim2 = strTrim.substring(iIndexOf + 1).trim();
                            if (i2 >= 5000000 && i2 < 5050000 && learnableShape(strTrim2) && hashSet.add(strTrim2) && hashSet2.add(Integer.valueOf(i2))) {
                                if (baseIndex(strTrim2) != null) {
                                    if (!this.learnedByIndex.containsKey(Integer.valueOf(i2)) && !this.learnedAliases.containsKey(Integer.valueOf(i2))) {
                                        this.learnedAliases.put(Integer.valueOf(i2), strTrim2);
                                        if (i2 >= this.nextLearned) {
                                            this.nextLearned = i2 + 1;
                                        }
                                    }
                                } else {
                                    if (this.learnedByWord.size() >= 50000) {
                                        this.atCap = true;
                                        break;
                                    }
                                    this.learnedByWord.put(strTrim2, Integer.valueOf(i2));
                                    this.learnedByIndex.put(Integer.valueOf(i2), strTrim2);
                                    if (i2 >= this.nextLearned) {
                                        this.nextLearned = i2 + 1;
                                    }
                                    i++;
                                }
                            }
                        } catch (Exception e) {
                        }
                    }
                }
                return i;
            }
        }
        return 0;
    }

    public static final class LearnedState {
        final Map<Integer, String> aliases;
        final Map<Integer, String> byIndex;
        final Map<String, Integer> byWord;
        final boolean capped;
        final int next;

        LearnedState(Map<String, Integer> map, Map<Integer, String> map2, Map<Integer, String> map3, int i, boolean z) {
            this.byWord = map;
            this.byIndex = map2;
            this.aliases = map3;
            this.next = i;
            this.capped = z;
        }
    }

    public synchronized LearnedState snapshotLearned() {
        return new LearnedState(new HashMap(this.learnedByWord), new HashMap(this.learnedByIndex), new HashMap(this.learnedAliases), this.nextLearned, this.atCap);
    }

    public synchronized void restoreLearned(LearnedState learnedState) {
        if (learnedState == null) {
            return;
        }
        this.learnedByWord.clear();
        this.learnedByIndex.clear();
        this.learnedAliases.clear();
        for (Map.Entry<String, Integer> entry : learnedState.byWord.entrySet()) {
            if (baseIndex(entry.getKey()) != null) {
                if (!this.learnedByIndex.containsKey(entry.getValue())) {
                    this.learnedAliases.put(entry.getValue(), entry.getKey());
                }
            } else {
                this.learnedByWord.put(entry.getKey(), entry.getValue());
                this.learnedByIndex.put(entry.getValue(), entry.getKey());
            }
        }
        for (Map.Entry<Integer, String> entry2 : learnedState.aliases.entrySet()) {
            if (!this.learnedByIndex.containsKey(entry2.getKey()) && !this.learnedAliases.containsKey(entry2.getKey())) {
                this.learnedAliases.put(entry2.getKey(), entry2.getValue());
            }
        }
        this.nextLearned = learnedState.next;
        this.atCap = learnedState.capped;
    }
}
