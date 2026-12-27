/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.CharUtils;
import org.bouncycastle.crypto.params.Ed448PrivateKeyParameters;

public final class AppListCodec {

    public static final class Entry {
        public final String label;
        public final String pkg;

        public Entry(String str, String str2) {
            if (str == null || str.isEmpty()) {
                throw new IllegalArgumentException("empty package");
            }
            this.pkg = str;
            this.label = str2 != null ? str2 : str;
        }

        public boolean equals(Object obj) {
            if (!(obj instanceof Entry)) {
                return false;
            }
            Entry entry = (Entry) obj;
            return this.pkg.equals(entry.pkg) && this.label.equals(entry.label);
        }

        public int hashCode() {
            return (this.pkg.hashCode() * 31) + this.label.hashCode();
        }

        public String toString() {
            return this.pkg + " [" + this.label + "]";
        }
    }

    public static final class Diff {
        public final List<Entry> added = new ArrayList();
        public final List<Entry> removed = new ArrayList();
        public final List<Entry> relabeled = new ArrayList();

        public boolean isEmpty() {
            return this.added.isEmpty() && this.removed.isEmpty() && this.relabeled.isEmpty();
        }
    }

    private AppListCodec() {
    }

    public static String serialize(List<Entry> list) {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            Entry entry = list.get(i);
            sb.append("{\"p\":");
            appendString(sb, entry.pkg);
            sb.append(",\"l\":");
            appendString(sb, entry.label);
            sb.append('}');
        }
        sb.append(']');
        return sb.toString();
    }

    private static void appendString(StringBuilder sb, String str) {
        sb.append('\"');
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            switch (cCharAt) {
                case '\b':
                    sb.append("\\b");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                default:
                    if (cCharAt < ' ') {
                        sb.append(String.format("\\u%04x", Integer.valueOf(cCharAt)));
                    } else {
                        sb.append(cCharAt);
                    }
                    break;
            }
        }
        sb.append('\"');
    }

    public static List<Entry> parse(String str) {
        String strString;
        char cPeek;
        Parser parser = new Parser(str);
        ArrayList arrayList = new ArrayList();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        parser.ws();
        parser.expect('[');
        parser.ws();
        if (parser.peek() == ']') {
            parser.next();
            parser.ws();
            parser.end();
            return arrayList;
        }
        while (true) {
            parser.ws();
            parser.expect('{');
            parser.ws();
            String strString2 = null;
            if (parser.peek() == '}') {
                strString = null;
            } else {
                strString = null;
                while (true) {
                    parser.ws();
                    String strString3 = parser.string();
                    parser.ws();
                    parser.expect(':');
                    parser.ws();
                    if ("p".equals(strString3)) {
                        strString2 = parser.string();
                    } else if ("l".equals(strString3)) {
                        strString = parser.string();
                    } else {
                        parser.value();
                    }
                    parser.ws();
                    cPeek = parser.peek();
                    if (cPeek != ',') {
                        break;
                    }
                    parser.next();
                }
                if (cPeek != '}') {
                    throw parser.error("expected ',' or '}' in object");
                }
            }
            parser.expect('}');
            if (strString2 == null || strString2.isEmpty() || strString == null) {
                throw parser.error("entry without a package and label");
            }
            if (linkedHashMap.put(strString2, Boolean.TRUE) == null) {
                arrayList.add(new Entry(strString2, strString));
            }
            parser.ws();
            char cPeek2 = parser.peek();
            if (cPeek2 == ',') {
                parser.next();
            } else {
                if (cPeek2 == ']') {
                    parser.next();
                    parser.ws();
                    parser.end();
                    return arrayList;
                }
                throw parser.error("expected ',' or ']' in array");
            }
        }
    }

    public static Diff diff(List<Entry> list, List<Entry> list2) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (Entry entry : list) {
            linkedHashMap.put(entry.pkg, entry.label);
        }
        LinkedHashMap linkedHashMap2 = new LinkedHashMap();
        for (Entry entry2 : list2) {
            linkedHashMap2.put(entry2.pkg, entry2.label);
        }
        Diff diff = new Diff();
        for (Entry entry3 : list2) {
            String str = (String) linkedHashMap.get(entry3.pkg);
            if (str == null) {
                diff.added.add(entry3);
            } else if (!str.equals(entry3.label)) {
                diff.relabeled.add(entry3);
            }
        }
        for (Entry entry4 : list) {
            if (!linkedHashMap2.containsKey(entry4.pkg)) {
                diff.removed.add(entry4);
            }
        }
        return diff;
    }

    public static boolean same(List<Entry> list, List<Entry> list2) {
        return diff(list, list2).isEmpty();
    }

    private static final class Parser {
        private int i;
        private final String s;

        Parser(String str) {
            this.s = str == null ? "" : str;
        }

        void ws() {
            while (this.i < this.s.length()) {
                char cCharAt = this.s.charAt(this.i);
                if (cCharAt != ' ' && cCharAt != '\t' && cCharAt != '\n' && cCharAt != '\r') {
                    return;
                } else {
                    this.i++;
                }
            }
        }

        char peek() {
            if (this.i < this.s.length()) {
                return this.s.charAt(this.i);
            }
            return (char) 0;
        }

        char next() {
            if (this.i >= this.s.length()) {
                return (char) 0;
            }
            String str = this.s;
            int i = this.i;
            this.i = i + 1;
            return str.charAt(i);
        }

        void expect(char c) {
            if (next() != c) {
                throw error("expected '" + c + "'");
            }
        }

        void end() {
            if (this.i != this.s.length()) {
                throw error("trailing content");
            }
        }

        IllegalArgumentException error(String str) {
            return new IllegalArgumentException("corrupt app-list cache at offset " + this.i + ": " + str);
        }

        String string() {
            if (next() != '\"') {
                throw error("expected a string");
            }
            StringBuilder sb = new StringBuilder();
            while (this.i < this.s.length()) {
                String str = this.s;
                int i = this.i;
                this.i = i + 1;
                char cCharAt = str.charAt(i);
                if (cCharAt == '\"') {
                    return sb.toString();
                }
                if (cCharAt == '\\') {
                    if (this.i >= this.s.length()) {
                        throw error("unterminated escape");
                    }
                    String str2 = this.s;
                    int i2 = this.i;
                    this.i = i2 + 1;
                    char cCharAt2 = str2.charAt(i2);
                    switch (cCharAt2) {
                        case '\"':
                            sb.append('\"');
                            break;
                        case '/':
                            sb.append(IOUtils.DIR_SEPARATOR_UNIX);
                            break;
                        case '\\':
                            sb.append(IOUtils.DIR_SEPARATOR_WINDOWS);
                            break;
                        case 'b':
                            sb.append('\b');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'n':
                            sb.append('\n');
                            break;
                        case Ed448PrivateKeyParameters.SIGNATURE_SIZE /* 114 */:
                            sb.append(CharUtils.CR);
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'u':
                            if (this.i + 4 > this.s.length()) {
                                throw error("bad \\u escape");
                            }
                            int i3 = 0;
                            for (int i4 = 0; i4 < 4; i4++) {
                                String str3 = this.s;
                                int i5 = this.i;
                                this.i = i5 + 1;
                                int iDigit = Character.digit(str3.charAt(i5), 16);
                                if (iDigit < 0) {
                                    throw error("bad \\u escape");
                                }
                                i3 = (i3 << 4) | iDigit;
                            }
                            sb.append((char) i3);
                            break; // M2: jadx duplicated break removed
                        default:
                            throw error("bad escape \\" + cCharAt2);
                    }
                } else {
                    if (cCharAt < ' ') {
                        throw error("control character in string");
                    }
                    sb.append(cCharAt);
                }
            }
            throw error("unterminated string");
        }

        void value() {
            char cCharAt;
            char next;
            char next2;
            ws();
            char cPeek = peek();
            if (cPeek == '\"') {
                string();
                return;
            }
            if (cPeek == '{') {
                next();
                ws();
                if (peek() == '}') {
                    next();
                    return;
                }
                do {
                    ws();
                    string();
                    ws();
                    expect(':');
                    value();
                    ws();
                    next2 = next();
                    if (next2 == '}') {
                        return;
                    }
                } while (next2 == ',');
                throw error("expected ',' or '}'");
            }
            if (cPeek == '[') {
                next();
                ws();
                if (peek() == ']') {
                    next();
                    return;
                }
                do {
                    value();
                    ws();
                    next = next();
                    if (next == ']') {
                        return;
                    }
                } while (next == ',');
                throw error("expected ',' or ']'");
            }
            int i = this.i;
            while (this.i < this.s.length() && (cCharAt = this.s.charAt(this.i)) != ',' && cCharAt != '}' && cCharAt != ']' && cCharAt > ' ') {
                this.i++;
            }
            if (this.i == i) {
                throw error("expected a value");
            }
        }
    }
}
