/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.CharUtils;
import org.bouncycastle.crypto.params.Ed448PrivateKeyParameters;

public final class RelayJson {
    private int pos;
    private final String s;

    private RelayJson(String str) {
        this.s = str == null ? "" : str;
    }

    public static Object parse(String str) {
        RelayJson relayJson = new RelayJson(str);
        relayJson.ws();
        Object objValue = relayJson.value();
        relayJson.ws();
        return objValue;
    }

    public static Map<String, Object> obj(Object obj) {
        return obj instanceof Map ? (Map) obj : new LinkedHashMap();
    }

    public static List<Object> arr(Object obj) {
        return obj instanceof List ? (List) obj : new ArrayList();
    }

    public static String str(Map<String, Object> map, String str) {
        Object obj = map.get(str);
        return obj == null ? "" : String.valueOf(obj);
    }

    public static long lng(Map<String, Object> map, String str, long j) {
        Object obj = map.get(str);
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        if (obj == null) {
            return j;
        }
        try {
            return Long.parseLong(String.valueOf(obj));
        } catch (Exception e) {
            return j;
        }
    }

    public static boolean bool(Map<String, Object> map, String str) {
        Object obj = map.get(str);
        return obj instanceof Boolean ? ((Boolean) obj).booleanValue() : Boolean.parseBoolean(str(map, str));
    }

    private void ws() {
        while (this.pos < this.s.length() && Character.isWhitespace(this.s.charAt(this.pos))) {
            this.pos++;
        }
    }

    private Object value() {
        if (this.pos >= this.s.length()) {
            return null;
        }
        switch (this.s.charAt(this.pos)) {
            case '\"':
                return string();
            case '[':
                return array();
            case 'f':
                expect("false");
                return Boolean.FALSE;
            case 'n':
                expect("null");
                return null;
            case 't':
                expect("true");
                return Boolean.TRUE;
            case '{':
                return object();
            default:
                return number();
        }
    }

    private void expect(String str) {
        if (!this.s.startsWith(str, this.pos)) {
            throw new IllegalArgumentException("bad JSON at " + this.pos);
        }
        this.pos += str.length();
    }

    private Map<String, Object> object() {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        this.pos++;
        ws();
        if (this.pos < this.s.length() && this.s.charAt(this.pos) == '}') {
            this.pos++;
            return linkedHashMap;
        }
        while (true) {
            ws();
            String strString = string();
            ws();
            if (this.pos < this.s.length() && this.s.charAt(this.pos) == ':') {
                this.pos++;
            }
            ws();
            linkedHashMap.put(strString, value());
            ws();
            if (this.pos >= this.s.length() || this.s.charAt(this.pos) != ',') {
                break;
            }
            this.pos++;
        }
        if (this.pos < this.s.length() && this.s.charAt(this.pos) == '}') {
            this.pos++;
        }
        return linkedHashMap;
    }

    private List<Object> array() {
        ArrayList arrayList = new ArrayList();
        this.pos++;
        ws();
        if (this.pos < this.s.length() && this.s.charAt(this.pos) == ']') {
            this.pos++;
            return arrayList;
        }
        while (true) {
            ws();
            arrayList.add(value());
            ws();
            if (this.pos >= this.s.length() || this.s.charAt(this.pos) != ',') {
                break;
            }
            this.pos++;
        }
        if (this.pos < this.s.length() && this.s.charAt(this.pos) == ']') {
            this.pos++;
        }
        return arrayList;
    }

    private String string() {
        StringBuilder sb = new StringBuilder();
        this.pos++;
        while (this.pos < this.s.length()) {
            String str = this.s;
            int i = this.pos;
            this.pos = i + 1;
            char cCharAt = str.charAt(i);
            if (cCharAt == '\"') {
                return sb.toString();
            }
            if (cCharAt == '\\' && this.pos < this.s.length()) {
                String str2 = this.s;
                int i2 = this.pos;
                this.pos = i2 + 1;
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
                        if (this.pos + 4 <= this.s.length()) {
                            sb.append((char) Integer.parseInt(this.s.substring(this.pos, this.pos + 4), 16));
                            this.pos += 4;
                        }
                        break;
                    default:
                        sb.append(cCharAt2);
                        break;
                }
            } else {
                sb.append(cCharAt);
            }
        }
        return sb.toString();
    }

    private Object number() {
        int i = this.pos;
        while (this.pos < this.s.length() && "+-0123456789.eE".indexOf(this.s.charAt(this.pos)) >= 0) {
            this.pos++;
        }
        String strSubstring = this.s.substring(i, this.pos);
        try {
            if (!strSubstring.contains(".") && !strSubstring.contains("e") && !strSubstring.contains("E")) {
                return Long.valueOf(Long.parseLong(strSubstring));
            }
            return Double.valueOf(Double.parseDouble(strSubstring));
        } catch (Exception e) {
            return 0L;
        }
    }
}
