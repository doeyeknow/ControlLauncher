/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Bencode {
    private Bencode() {
    }

    static final class Parser {
        final byte[] b;
        int pos;

        Parser(byte[] bArr) {
            this.b = bArr;
        }

        Object parse() throws Exception {
            if (this.pos >= this.b.length) {
                throw new Exception("eof");
            }
            byte b = this.b[this.pos];
            if (b == 105) {
                int iIndexOf = indexOf((byte) 101, this.pos);
                if (iIndexOf < 0) {
                    throw new Exception("bad int");
                }
                long j = Long.parseLong(new String(this.b, this.pos + 1, (iIndexOf - this.pos) - 1, StandardCharsets.US_ASCII));
                this.pos = iIndexOf + 1;
                return Long.valueOf(j);
            }
            if (b == 108) {
                this.pos++;
                ArrayList arrayList = new ArrayList();
                while (this.pos < this.b.length && this.b[this.pos] != 101) {
                    arrayList.add(parse());
                }
                this.pos++;
                return arrayList;
            }
            if (b == 100) {
                this.pos++;
                LinkedHashMap linkedHashMap = new LinkedHashMap();
                while (this.pos < this.b.length && this.b[this.pos] != 101) {
                    linkedHashMap.put(new String((byte[]) parse(), StandardCharsets.UTF_8), parse());
                }
                this.pos++;
                return linkedHashMap;
            }
            if (b >= 48 && b <= 57) {
                int iIndexOf2 = indexOf((byte) 58, this.pos);
                if (iIndexOf2 < 0) {
                    throw new Exception("bad string");
                }
                int i = Integer.parseInt(new String(this.b, this.pos, iIndexOf2 - this.pos, StandardCharsets.US_ASCII));
                int i2 = iIndexOf2 + 1;
                int i3 = i2 + i;
                if (i3 > this.b.length) {
                    throw new Exception("string overrun");
                }
                byte[] bArr = new byte[i];
                System.arraycopy(this.b, i2, bArr, 0, i);
                this.pos = i3;
                return bArr;
            }
            throw new Exception("bad bencode at " + this.pos);
        }

        int indexOf(byte b, int i) {
            while (i < this.b.length) {
                if (this.b[i] == b) {
                    return i;
                }
                i++;
            }
            return -1;
        }
    }

    static Object parse(byte[] bArr) throws Exception {
        return new Parser(bArr).parse();
    }

    static byte[] infoBytes(byte[] bArr) throws Exception {
        Parser parser = new Parser(bArr);
        if (parser.b[parser.pos] != 100) {
            throw new Exception("not a torrent");
        }
        parser.pos++;
        while (parser.pos < parser.b.length && parser.b[parser.pos] != 101) {
            byte[] bArr2 = (byte[]) parser.parse();
            int i = parser.pos;
            parser.parse();
            if ("info".equals(new String(bArr2, StandardCharsets.UTF_8))) {
                int i2 = parser.pos - i;
                byte[] bArr3 = new byte[i2];
                System.arraycopy(bArr, i, bArr3, 0, i2);
                return bArr3;
            }
        }
        throw new Exception("no info dict");
    }

    static byte[] encode(Object obj) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        encodeInto(obj, byteArrayOutputStream);
        return byteArrayOutputStream.toByteArray();
    }

    private static void encodeInto(Object obj, ByteArrayOutputStream byteArrayOutputStream) {
        try {
            if (!(obj instanceof Long) && !(obj instanceof Integer)) {
                if (obj instanceof byte[]) {
                    byte[] bArr = (byte[]) obj;
                    byteArrayOutputStream.write(Integer.toString(bArr.length).getBytes(StandardCharsets.US_ASCII));
                    byteArrayOutputStream.write(58);
                    byteArrayOutputStream.write(bArr);
                    return;
                }
                if (obj instanceof String) {
                    encodeInto(((String) obj).getBytes(StandardCharsets.UTF_8), byteArrayOutputStream);
                    return;
                }
                if (obj instanceof List) {
                    byteArrayOutputStream.write(108);
                    Iterator it = ((List) obj).iterator();
                    while (it.hasNext()) {
                        encodeInto(it.next(), byteArrayOutputStream);
                    }
                    byteArrayOutputStream.write(101);
                    return;
                }
                if (obj instanceof Map) {
                    byteArrayOutputStream.write(100);
                    ArrayList<String> arrayList = new ArrayList();
                    Iterator it2 = ((Map) obj).keySet().iterator();
                    while (it2.hasNext()) {
                        arrayList.add(String.valueOf(it2.next()));
                    }
                    arrayList.sort(new Bencode$$ExternalSyntheticLambda0());
                    for (String str : arrayList) {
                        encodeInto(str, byteArrayOutputStream);
                        encodeInto(((Map) obj).get(str), byteArrayOutputStream);
                    }
                    byteArrayOutputStream.write(101);
                    return;
                }
                return;
            }
            byteArrayOutputStream.write(105);
            byteArrayOutputStream.write(Long.toString(((Number) obj).longValue()).getBytes(StandardCharsets.US_ASCII));
            byteArrayOutputStream.write(101);
        } catch (Exception e) {
        }
    }

    static Map<String, Object> asDict(Object obj) {
        if (obj instanceof Map) {
            return (Map) obj;
        }
        return null;
    }

    static List<Object> asList(Object obj) {
        if (obj instanceof List) {
            return (List) obj;
        }
        return null;
    }

    static String asString(Object obj) {
        if (obj instanceof byte[]) {
            return new String((byte[]) obj, StandardCharsets.UTF_8);
        }
        return null;
    }

    static byte[] asBytes(Object obj) {
        if (obj instanceof byte[]) {
            return (byte[]) obj;
        }
        return null;
    }

    static long asLong(Object obj, long j) {
        return obj instanceof Number ? ((Number) obj).longValue() : j;
    }
}
