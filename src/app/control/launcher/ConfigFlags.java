/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.TreeSet;

public final class ConfigFlags {

    public static final class Flag {
        public final String key;
        public final String namespace;
        public final String value;

        Flag(String str, String str2, String str3) {
            this.namespace = str;
            this.key = str2;
            this.value = str3;
        }
    }

    public static final class Group {
        public final List<Flag> flags;
        public final String namespace;

        Group(String str, List<Flag> list) {
            this.namespace = str;
            this.flags = list;
        }
    }

    public static final class ParseResult {
        public final List<Flag> flags;
        public final List<String> namespaces;

        ParseResult(List<Flag> list, List<String> list2) {
            this.flags = list;
            this.namespaces = list2;
        }

        public boolean sawFlags() {
            return !this.flags.isEmpty();
        }

        public boolean sawNamespacesOnly() {
            return this.flags.isEmpty() && !this.namespaces.isEmpty();
        }
    }

    private ConfigFlags() {
    }

    public static ParseResult parse(String str, String str2) {
        String strTrim = null; // M2: no namespace unless prefix or default supplies one
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        ArrayList arrayList = new ArrayList();
        if (str != null) {
            for (String str3 : str.split("\\n")) {
                String strTrim2 = str3.trim();
                if (!strTrim2.isEmpty()) {
                    int iIndexOf = strTrim2.indexOf(61);
                    if (iIndexOf > 0) {
                        String strTrim3 = strTrim2.substring(0, iIndexOf).trim();
                        String strSubstring = strTrim2.substring(iIndexOf + 1);
                        strTrim = null; // M2: namespace is per-line; do not carry previous line's over
                        int iIndexOf2 = strTrim3.indexOf(47);
                        if (iIndexOf2 > 0) {
                            strTrim = strTrim3.substring(0, iIndexOf2).trim();
                            strTrim3 = strTrim3.substring(iIndexOf2 + 1).trim();
                        } else if (str2 != null && !str2.isEmpty()) {
                            strTrim = str2;
                        }
                        if (BridgeOps.validNamespace(strTrim) && BridgeOps.validConfigKey(strTrim3)) {
                            linkedHashMap.put(strTrim + SharePayload.PAGE_PATH + strTrim3, new Flag(strTrim, strTrim3, strSubstring));
                        }
                    } else if (BridgeOps.validNamespace(strTrim2) && !arrayList.contains(strTrim2)) {
                        arrayList.add(strTrim2);
                    }
                }
            }
        }
        return new ParseResult(new ArrayList(linkedHashMap.values()), arrayList);
    }

    public static List<Group> group(List<Flag> list) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (list != null) {
            for (Flag flag : list) {
                List arrayList = (List) linkedHashMap.get(flag.namespace);
                if (arrayList == null) {
                    arrayList = new ArrayList();
                    linkedHashMap.put(flag.namespace, arrayList);
                }
                arrayList.add(flag);
            }
        }
        ArrayList<String> arrayList2 = new ArrayList(linkedHashMap.keySet());
        Collections.sort(arrayList2);
        ArrayList arrayList3 = new ArrayList();
        for (String str : arrayList2) {
            List list2 = (List) linkedHashMap.get(str);
            Collections.sort(list2, new Comparator<Flag>() { // from class: app.control.launcher.ConfigFlags.1
                @Override // java.util.Comparator
                public int compare(Flag flag2, Flag flag3) {
                    return flag2.key.compareTo(flag3.key);
                }
            });
            arrayList3.add(new Group(str, list2));
        }
        return arrayList3;
    }

    public static int totalFlags(List<Group> list) {
        int size = 0;
        if (list != null) {
            Iterator<Group> it = list.iterator();
            while (it.hasNext()) {
                size += it.next().flags.size();
            }
        }
        return size;
    }

    public static String displayValue(String str) {
        if (str == null) {
            return "(not set)";
        }
        return str.isEmpty() ? "(empty)" : str;
    }

    public static boolean isBooleanValue(String str) {
        return "true".equals(str) || "false".equals(str);
    }

    public static String toggleValue(String str) {
        if ("true".equals(str)) {
            return "false";
        }
        if ("false".equals(str)) {
            return "true";
        }
        return null;
    }

    public static List<String> sortedNamespaces(ParseResult parseResult) {
        TreeSet treeSet = new TreeSet();
        if (parseResult != null) {
            for (Flag flag : parseResult.flags) {
                if (flag.namespace != null && !flag.namespace.isEmpty()) {
                    treeSet.add(flag.namespace);
                }
            }
            for (String str : parseResult.namespaces) {
                if (str != null && !str.isEmpty()) {
                    treeSet.add(str);
                }
            }
        }
        return new ArrayList(treeSet);
    }
}
