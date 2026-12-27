/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bouncycastle.asn1.cmc.BodyPartID;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;

public final class BinXml {
    public static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";
    private static final int CHUNK_END_ELEMENT = 259;
    private static final int CHUNK_END_NAMESPACE = 257;
    private static final int CHUNK_RESOURCE_MAP = 384;
    private static final int CHUNK_START_ELEMENT = 258;
    private static final int CHUNK_START_NAMESPACE = 256;
    private static final int CHUNK_TEXT = 260;
    private static final int CHUNK_XML = 3;
    public static final String RES_AUTO_NS = "http://schemas.android.com/apk/res-auto";
    public static final String TOOLS_NS = "http://schemas.android.com/tools";
    private final Arsc.StringPool pool;
    private final int[] resourceMap;
    private Element root;
    private static final Map<Integer, String> ATTR_NAMES = new LinkedHashMap();
    private static final Map<String, Integer> ATTR_IDS = new HashMap();

    private BinXml(Arsc.StringPool stringPool, int[] iArr) {
        this.pool = stringPool;
        this.resourceMap = iArr;
    }

    public static final class NsDecl {
        public int line;
        public String prefix;
        public String uri;

        public NsDecl(String str, String str2) {
            this.prefix = str;
            this.uri = str2;
        }
    }

    public static final class Attr {
        public int data;
        public int dataType;
        public String name;
        public String nsUri;
        public int offset = -1;
        public String rawValue;
        public int resourceId;
        public String stringValue;

        Attr() {
        }

        public boolean isAndroid(String str) {
            return BinXml.ANDROID_NS.equals(this.nsUri) && this.name.equals(str);
        }

        public String displayValue() {
            if (this.dataType == 3) {
                if (this.stringValue != null) {
                    return this.stringValue;
                }
                return this.rawValue != null ? this.rawValue : "";
            }
            if ((this.dataType == 16 || this.dataType == 17) && BinXml.ANDROID_NS.equals(this.nsUri)) {
                if (this.name.equals("launchMode")) {
                    String[] strArr = {"standard", "singleTop", "singleTask", "singleInstance", "singleInstancePerTask"};
                    if (this.data >= 0 && this.data < 5) {
                        return strArr[this.data];
                    }
                }
                if (this.name.equals("screenOrientation")) {
                    String[] strArr2 = {"unspecified", "landscape", "portrait", "user", "behind", "sensor", "nosensor", "sensorLandscape", "sensorPortrait", "reverseLandscape", "reversePortrait", "fullSensor", "userLandscape", "userPortrait", "fullUser", "locked"};
                    if (this.data >= -1 && this.data < 15) {
                        return strArr2[this.data + 1];
                    }
                }
            }
            return Arsc.formatValue(this.dataType, this.data, null);
        }

        public String toString() {
            String str;
            if (this.nsUri == null) {
                str = "";
            } else {
                str = BinXml.prefixForUri(this.nsUri) + ":";
            }
            return str + this.name + "=\"" + displayValue() + "\"";
        }
    }

    public static final class Text {
        public int line;
        public Element parent;
        public String text;

        Text(String str, int i) {
            this.text = str;
            this.line = i;
        }
    }

    public static final class Element {
        public String comment;
        public int line;
        public String name;
        public String nsUri;
        public Element parent;
        public final List<Attr> attrs = new ArrayList();
        public final List<Object> children = new ArrayList();
        public final List<NsDecl> namespaceDecls = new ArrayList();
        public int offset = -1;

        Element(String str, String str2) {
            this.nsUri = str;
            this.name = str2;
        }

        public Attr attr(String str, String str2) {
            for (Attr attr : this.attrs) {
                if (attr.name.equals(str2) && BinXml.eq(attr.nsUri, str)) {
                    return attr;
                }
            }
            return null;
        }

        public Attr attr(String str) {
            return attr(null, str);
        }

        public Attr androidAttr(String str) {
            return attr(BinXml.ANDROID_NS, str);
        }

        public String androidAttrString(String str) {
            Attr attrAndroidAttr = androidAttr(str);
            if (attrAndroidAttr == null) {
                return null;
            }
            return attrAndroidAttr.displayValue();
        }

        public List<Element> childElements() {
            ArrayList arrayList = new ArrayList();
            for (Object obj : this.children) {
                if (obj instanceof Element) {
                    arrayList.add((Element) obj);
                }
            }
            return arrayList;
        }

        public List<Element> childElements(String str) {
            ArrayList arrayList = new ArrayList();
            for (Object obj : this.children) {
                if (obj instanceof Element) {
                    Element element = (Element) obj;
                    if (element.name.equals(str)) {
                        arrayList.add(element);
                    }
                }
            }
            return arrayList;
        }

        public Element firstChild(String str) {
            for (Object obj : this.children) {
                if (obj instanceof Element) {
                    Element element = (Element) obj;
                    if (element.name.equals(str)) {
                        return element;
                    }
                }
            }
            return null;
        }

        public Attr setAttr(String str, String str2, Arsc.Value value) {
            Attr attr = attr(str, str2);
            if (attr != null) {
                for (int size = this.attrs.size() - 1; size >= 0; size--) {
                    Attr attr2 = this.attrs.get(size);
                    if (attr2 != attr && attr2.name.equals(str2) && BinXml.eq(attr2.nsUri, str)) {
                        this.attrs.remove(size);
                    }
                }
            }
            if (attr == null) {
                attr = new Attr();
                attr.nsUri = str;
                attr.name = str2;
                attr.resourceId = BinXml.ANDROID_NS.equals(str) ? BinXml.attrIdForName(str2) : 0;
                this.attrs.add(attr);
            }
            attr.dataType = value.dataType;
            if (value.dataType == 3) {
                attr.stringValue = value.stringValue == null ? "" : value.stringValue;
                attr.rawValue = attr.stringValue;
                attr.data = -1;
            } else {
                attr.stringValue = null;
                attr.data = value.data;
                if (value.dataType != 1 && value.dataType != 2 && value.dataType != 7 && value.dataType != 8 && value.dataType != 0) {
                    attr.rawValue = Arsc.formatValue(value.dataType, value.data, null);
                } else {
                    attr.rawValue = null;
                }
            }
            return attr;
        }

        public Attr setAttrString(String str, String str2, String str3) {
            return setAttr(str, str2, Arsc.Value.string(str3));
        }

        public Attr setAndroidAttr(String str, Arsc.Value value) {
            return setAttr(BinXml.ANDROID_NS, str, value);
        }

        public Attr setAndroidAttrString(String str, String str2) {
            return setAttrString(BinXml.ANDROID_NS, str, str2);
        }

        public boolean removeAttr(String str, String str2) {
            Attr attr = attr(str, str2);
            return attr != null && this.attrs.remove(attr);
        }

        public Element addElement(String str, String str2) {
            Element element = new Element(str, str2);
            element.line = this.line;
            element.parent = this;
            this.children.add(element);
            return element;
        }

        public Element addElement(String str) {
            return addElement(null, str);
        }

        public boolean removeChild(Element element) {
            if (!this.children.remove(element)) {
                return false;
            }
            element.parent = null;
            return true;
        }

        public boolean removeFromParent() {
            return this.parent != null && this.parent.removeChild(this);
        }

        public String toString() {
            String strAndroidAttrString = androidAttrString(FinderChrome.SORT_NAME);
            return "<" + this.name + (strAndroidAttrString == null ? "" : " android:name=\"" + strAndroidAttrString + "\"") + ">";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean eq(String str, String str2) {
        if (str == null) {
            return str2 == null;
        }
        return str.equals(str2);
    }

    public static BinXml parse(byte[] bArr) {
        int i;
        if (bArr == null || bArr.length < 8) {
            throw new IllegalArgumentException("binary XML too short");
        }
        if (Arsc.u16(bArr, 0) != 3) {
            throw new IllegalArgumentException("not binary XML (chunk type 0x" + Integer.toHexString(Arsc.u16(bArr, 0)) + ")");
        }
        int iI32 = Arsc.i32(bArr, 4);
        if (iI32 < 8 || iI32 > bArr.length) {
            throw new IllegalArgumentException("bad binary XML size " + iI32);
        }
        int[] iArr = new int[0];
        int iU16 = Arsc.u16(bArr, 2);
        if (iU16 < 8) {
            iU16 = 8;
        }
        ArrayList<int[]> arrayList = new ArrayList();
        Arsc.StringPool stringPool = null;
        while (true) {
            int i2 = iU16 + 8;
            if (i2 <= iI32) {
                int iU17 = Arsc.u16(bArr, iU16);
                int iI33 = Arsc.i32(bArr, iU16 + 4);
                if (iI33 < 8 || (i = iU16 + iI33) > iI32) {
                    throw new IllegalArgumentException("bad chunk at " + iU16 + " type=0x" + Integer.toHexString(iU17) + " size=" + iI33);
                }
                arrayList.add(new int[]{iU16, iU17, iI33});
                if (iU17 == 1 && stringPool == null) {
                    stringPool = Arsc.StringPool.parse(bArr, iU16);
                } else if (iU17 == 384) {
                    int i3 = (iI33 - 8) / 4;
                    iArr = new int[i3];
                    for (int i4 = 0; i4 < i3; i4++) {
                        iArr[i4] = Arsc.i32(bArr, (i4 * 4) + i2);
                    }
                }
                iU16 = i;
            } else {
                if (stringPool == null) {
                    throw new IllegalArgumentException("no string pool in binary XML");
                }
                BinXml binXml = new BinXml(stringPool, iArr);
                ArrayList arrayList2 = new ArrayList();
                ArrayList arrayList3 = new ArrayList();
                for (int[] iArr2 : arrayList) {
                    int i5 = iArr2[0];
                    switch (iArr2[1]) {
                        case 256:
                            NsDecl nsDecl = new NsDecl(stringPool.get(Arsc.i32(bArr, i5 + 16)), stringPool.get(Arsc.i32(bArr, i5 + 20)));
                            nsDecl.line = Arsc.i32(bArr, i5 + 8);
                            arrayList2.add(nsDecl);
                            break;
                        case 258:
                            Element startElement = parseStartElement(bArr, i5, stringPool, iArr);
                            startElement.namespaceDecls.addAll(arrayList2);
                            arrayList2.clear();
                            if (!arrayList3.isEmpty()) {
                                Element element = (Element) arrayList3.get(arrayList3.size() - 1);
                                startElement.parent = element;
                                element.children.add(startElement);
                            } else if (binXml.root == null) {
                                binXml.root = startElement;
                            } else {
                                throw new IllegalArgumentException("multiple root elements at " + i5);
                            }
                            arrayList3.add(startElement);
                            break;
                        case CHUNK_END_ELEMENT /* 259 */:
                            if (arrayList3.isEmpty()) {
                                throw new IllegalArgumentException("unbalanced end element at " + i5);
                            }
                            arrayList3.remove(arrayList3.size() - 1);
                            break; // M2: jadx duplicated break removed
                        case CHUNK_TEXT /* 260 */:
                            String str = stringPool.get(Arsc.i32(bArr, i5 + 16));
                            if (str == null) {
                                str = "";
                            }
                            Text text = new Text(str, Arsc.i32(bArr, i5 + 8));
                            if (!arrayList3.isEmpty()) {
                                Element element2 = (Element) arrayList3.get(arrayList3.size() - 1);
                                text.parent = element2;
                                element2.children.add(text);
                            }
                            break;
                    }
                }
                if (binXml.root == null) {
                    throw new IllegalArgumentException("no root element");
                }
                return binXml;
            }
        }
    }

    private static Element parseStartElement(byte[] bArr, int i, Arsc.StringPool stringPool, int[] iArr) {
        int i2;
        int iAttrIdForName;
        int iI32 = Arsc.i32(bArr, i + 8);
        int iI33 = Arsc.i32(bArr, i + 12);
        int i3 = i + 16;
        int iI34 = Arsc.i32(bArr, i3);
        int iI35 = Arsc.i32(bArr, i + 20);
        int iU16 = Arsc.u16(bArr, i + 24);
        int iU17 = Arsc.u16(bArr, i + 26);
        int iU18 = Arsc.u16(bArr, i + 28);
        Element element = new Element(iI34 < 0 ? null : stringPool.get(iI34), stringPool.get(iI35));
        if (element.name == null) {
            throw new IllegalArgumentException("element with no name at " + i);
        }
        element.line = iI32;
        element.offset = i;
        element.comment = iI33 < 0 ? null : stringPool.get(iI33);
        int i4 = i3 + iU16;
        for (int i5 = 0; i5 < iU18; i5++) {
            int i6 = (i5 * iU17) + i4;
            Attr attr = new Attr();
            attr.offset = i6;
            int iI36 = Arsc.i32(bArr, i6);
            int iI37 = Arsc.i32(bArr, i6 + 4);
            int iI38 = Arsc.i32(bArr, i6 + 8);
            attr.nsUri = iI36 < 0 ? null : stringPool.get(iI36);
            attr.name = stringPool.get(iI37);
            if (attr.name == null) {
                attr.name = "#" + iI37;
            }
            attr.rawValue = iI38 < 0 ? null : stringPool.get(iI38);
            attr.dataType = bArr[i6 + 12 + 3] & 255;
            attr.data = Arsc.i32(bArr, i6 + 16);
            if (attr.dataType == 3) {
                attr.stringValue = stringPool.get(attr.data);
                if (attr.stringValue == null) {
                    attr.stringValue = attr.rawValue;
                }
            }
            if (iI37 < 0 || iI37 >= iArr.length) {
                i2 = 0;
            } else {
                i2 = iArr[iI37];
            }
            attr.resourceId = i2;
            if (ANDROID_NS.equals(attr.nsUri) && (iAttrIdForName = attrIdForName(attr.name)) != 0) {
                attr.resourceId = iAttrIdForName;
            }
            element.attrs.add(attr);
        }
        return element;
    }

    public Element root() {
        return this.root;
    }

    public List<String> poolStrings() {
        return Collections.unmodifiableList(this.pool.strings);
    }

    public List<Element> findAll(String str) {
        ArrayList arrayList = new ArrayList();
        collect(this.root, str, arrayList);
        return arrayList;
    }

    private static void collect(Element element, String str, List<Element> list) {
        if (element.name.equals(str)) {
            list.add(element);
        }
        for (Object obj : element.children) {
            if (obj instanceof Element) {
                collect((Element) obj, str, list);
            }
        }
    }

    public Element findFirst(String str) {
        List<Element> listFindAll = findAll(str);
        if (listFindAll.isEmpty()) {
            return null;
        }
        return listFindAll.get(0);
    }

    public List<Element> activities() {
        ArrayList arrayList = new ArrayList();
        collectActivities(this.root, arrayList);
        return arrayList;
    }

    private static void collectActivities(Element element, List<Element> list) {
        if (element.name.equals("activity") || element.name.equals("activity-alias")) {
            list.add(element);
        }
        for (Object obj : element.children) {
            if (obj instanceof Element) {
                collectActivities((Element) obj, list);
            }
        }
    }

    public Element findActivity(String str) {
        for (Element element : activities()) {
            if (str.equals(element.androidAttrString(FinderChrome.SORT_NAME))) {
                return element;
            }
        }
        return null;
    }

    public Element addIntentFilter(Element element) {
        return element.addElement("intent-filter");
    }

    public Element addAction(Element element, String str) {
        Element elementAddElement = element.addElement("action");
        elementAddElement.setAndroidAttrString(FinderChrome.SORT_NAME, str);
        return elementAddElement;
    }

    public Element addCategory(Element element, String str) {
        Element elementAddElement = element.addElement("category");
        elementAddElement.setAndroidAttrString(FinderChrome.SORT_NAME, str);
        return elementAddElement;
    }

    public Element addData(Element element) {
        return element.addElement("data");
    }

    public boolean removeIntentFilter(Element element, Element element2) {
        return element.removeChild(element2);
    }

    public boolean removeElement(Element element) {
        return element.removeFromParent();
    }

    public String toXml() {
        StringBuilder sb = new StringBuilder();
        writeXml(this.root, 0, new HashMap(), sb);
        return sb.toString();
    }

    private void writeXml(Element element, int i, Map<String, String> map, StringBuilder sb) {
        HashMap map2 = new HashMap(map);
        for (NsDecl nsDecl : element.namespaceDecls) {
            if (nsDecl.uri != null && nsDecl.prefix != null) {
                map2.put(nsDecl.uri, nsDecl.prefix);
            }
        }
        indent(sb, i);
        sb.append('<').append(qualified(element.nsUri, element.name, map2));
        for (NsDecl nsDecl2 : element.namespaceDecls) {
            sb.append(" xmlns:").append(nsDecl2.prefix).append("=\"").append(escape(nsDecl2.uri)).append('\"');
        }
        for (Attr attr : element.attrs) {
            sb.append(' ').append(qualified(attr.nsUri, attr.name, map2)).append("=\"").append(escape(attr.displayValue())).append('\"');
        }
        ArrayList arrayList = new ArrayList();
        for (Object obj : element.children) {
            if (!(obj instanceof Text) || ((Text) obj).text.trim().length() != 0) {
                arrayList.add(obj);
            }
        }
        if (arrayList.isEmpty()) {
            sb.append(" />\n");
            return;
        }
        if (arrayList.size() == 1 && (arrayList.get(0) instanceof Text)) {
            sb.append('>').append(escape(((Text) arrayList.get(0)).text.trim())).append("</").append(qualified(element.nsUri, element.name, map2)).append(">\n");
            return;
        }
        sb.append(">\n");
        for (Object obj2 : arrayList) {
            if (obj2 instanceof Element) {
                writeXml((Element) obj2, i + 1, map2, sb);
            } else {
                indent(sb, i + 1);
                sb.append(escape(((Text) obj2).text.trim())).append('\n');
            }
        }
        indent(sb, i);
        sb.append("</").append(qualified(element.nsUri, element.name, map2)).append(">\n");
    }

    private static void indent(StringBuilder sb, int i) {
        for (int i2 = 0; i2 < i; i2++) {
            sb.append("  ");
        }
    }

    private static String qualified(String str, String str2, Map<String, String> map) {
        if (str == null) {
            return str2;
        }
        String strPrefixForUri = map.get(str);
        if (strPrefixForUri == null) {
            strPrefixForUri = prefixForUri(str);
        }
        return strPrefixForUri + ":" + str2;
    }

    static String prefixForUri(String str) {
        if (ANDROID_NS.equals(str)) {
            return "android";
        }
        if (RES_AUTO_NS.equals(str)) {
            return "app";
        }
        return TOOLS_NS.equals(str) ? "tools" : "ns";
    }

    private static String escape(String str) {
        return str == null ? "" : str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    public byte[] encode() {
        if (this.root == null) {
            throw new IllegalStateException("no root element");
        }
        ensureNamespaceDecls();
        ArrayList arrayList = new ArrayList(this.pool.strings);
        HashMap map = new HashMap();
        boolean z = false;
        for (int i = 0; i < arrayList.size(); i++) {
            if (!map.containsKey(arrayList.get(i))) {
                map.put((String) arrayList.get(i), Integer.valueOf(i));
            }
        }
        ArrayList arrayList2 = new ArrayList();
        int i2 = 0;
        while (i2 < arrayList.size()) {
            arrayList2.add(Integer.valueOf(i2 < this.resourceMap.length ? this.resourceMap[i2] : 0));
            i2++;
        }
        StringTable stringTable = new StringTable(arrayList, map, arrayList2);
        collectStrings(this.root, stringTable);
        byte[] bArrEncode = this.pool.encode(arrayList, arrayList.size() > this.pool.strings.size());
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        writeU16(byteArrayOutputStream, 3);
        writeU16(byteArrayOutputStream, 8);
        writeU32(byteArrayOutputStream, 0);
        byteArrayOutputStream.write(bArrEncode, 0, bArrEncode.length);
        Iterator it = arrayList2.iterator();
        while (it.hasNext()) {
            if (((Integer) it.next()).intValue() != 0) {
                z = true;
                break;
            }
        }
        if (this.resourceMap.length > 0 || z) {
            writeU16(byteArrayOutputStream, 384);
            writeU16(byteArrayOutputStream, 8);
            writeU32(byteArrayOutputStream, (arrayList2.size() * 4) + 8);
            Iterator it2 = arrayList2.iterator();
            while (it2.hasNext()) {
                writeU32(byteArrayOutputStream, ((Integer) it2.next()).intValue());
            }
        }
        writeElement(byteArrayOutputStream, this.root, stringTable);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        Arsc.put32(byteArray, 4, byteArray.length);
        return byteArray;
    }

    private void ensureNamespaceDecls() {
        HashMap map = new HashMap();
        ArrayList<String> arrayList = new ArrayList();
        collectNamespaces(this.root, map, arrayList);
        int i = 1;
        for (String str : arrayList) {
            if (!map.containsKey(str)) {
                String strPrefixForUri = prefixForUri(str);
                if (strPrefixForUri.equals("ns")) {
                    strPrefixForUri = "ns" + i;
                    i++;
                }
                NsDecl nsDecl = new NsDecl(strPrefixForUri, str);
                nsDecl.line = this.root.line;
                this.root.namespaceDecls.add(nsDecl);
                map.put(str, Boolean.TRUE);
            }
        }
    }

    private static void collectNamespaces(Element element, Map<String, Boolean> map, List<String> list) {
        for (NsDecl nsDecl : element.namespaceDecls) {
            if (nsDecl.uri != null) {
                map.put(nsDecl.uri, Boolean.TRUE);
            }
        }
        if (element.nsUri != null && !list.contains(element.nsUri)) {
            list.add(element.nsUri);
        }
        for (Attr attr : element.attrs) {
            if (attr.nsUri != null && !list.contains(attr.nsUri)) {
                list.add(attr.nsUri);
            }
        }
        for (Object obj : element.children) {
            if (obj instanceof Element) {
                collectNamespaces((Element) obj, map, list);
            }
        }
    }

    private static final class StringTable {
        final Map<String, Integer> index;
        final List<Integer> resIds;
        final List<String> strings;

        StringTable(List<String> list, Map<String, Integer> map, List<Integer> list2) {
            this.strings = list;
            this.index = map;
            this.resIds = list2;
        }

        int ensure(String str) {
            return ensure(str, 0);
        }

        int ensure(String str, int i) {
            if (str == null) {
                return -1;
            }
            Integer numValueOf = this.index.get(str);
            if (numValueOf == null) {
                numValueOf = Integer.valueOf(this.strings.size());
                this.strings.add(str);
                this.index.put(str, numValueOf);
                this.resIds.add(Integer.valueOf(i));
            } else if (i != 0) {
                this.resIds.set(numValueOf.intValue(), Integer.valueOf(i));
            }
            return numValueOf.intValue();
        }
    }

    private static void collectStrings(Element element, StringTable stringTable) {
        for (NsDecl nsDecl : element.namespaceDecls) {
            stringTable.ensure(nsDecl.prefix);
            stringTable.ensure(nsDecl.uri);
        }
        stringTable.ensure(element.nsUri);
        stringTable.ensure(element.name);
        stringTable.ensure(element.comment);
        for (Attr attr : element.attrs) {
            stringTable.ensure(attr.nsUri);
            int iAttrIdForName = ANDROID_NS.equals(attr.nsUri) ? attrIdForName(attr.name) : 0;
            if (iAttrIdForName == 0) {
                iAttrIdForName = attr.resourceId;
            }
            stringTable.ensure(attr.name, iAttrIdForName);
            stringTable.ensure(attr.rawValue);
            if (attr.dataType == 3) {
                stringTable.ensure(attr.stringValue);
            }
        }
        for (Object obj : element.children) {
            if (obj instanceof Element) {
                collectStrings((Element) obj, stringTable);
            } else {
                stringTable.ensure(((Text) obj).text);
            }
        }
    }

    private static void writeElement(ByteArrayOutputStream byteArrayOutputStream, Element element, StringTable stringTable) {
        int iEnsure;
        for (NsDecl nsDecl : element.namespaceDecls) {
            writeNodeHeader(byteArrayOutputStream, 256, 24, nsDecl.line, -1);
            writeU32(byteArrayOutputStream, stringTable.ensure(nsDecl.prefix));
            writeU32(byteArrayOutputStream, stringTable.ensure(nsDecl.uri));
        }
        List<Attr> listSortedAttrs = sortedAttrs(element);
        int size = listSortedAttrs.size();
        writeNodeHeader(byteArrayOutputStream, 258, (size * 20) + 36, element.line, stringTable.ensure(element.comment));
        writeU32(byteArrayOutputStream, stringTable.ensure(element.nsUri));
        writeU32(byteArrayOutputStream, stringTable.ensure(element.name));
        writeU16(byteArrayOutputStream, 20);
        writeU16(byteArrayOutputStream, 20);
        writeU16(byteArrayOutputStream, size);
        writeU16(byteArrayOutputStream, indexOfAttr(listSortedAttrs, "id"));
        writeU16(byteArrayOutputStream, indexOfAttr(listSortedAttrs, "class"));
        writeU16(byteArrayOutputStream, indexOfAttr(listSortedAttrs, "style"));
        for (Attr attr : listSortedAttrs) {
            writeU32(byteArrayOutputStream, stringTable.ensure(attr.nsUri));
            writeU32(byteArrayOutputStream, stringTable.ensure(attr.name));
            writeU32(byteArrayOutputStream, stringTable.ensure(attr.rawValue));
            writeU16(byteArrayOutputStream, 8);
            byteArrayOutputStream.write(0);
            byteArrayOutputStream.write(attr.dataType);
            if (attr.dataType == 3) {
                iEnsure = stringTable.ensure(attr.stringValue == null ? "" : attr.stringValue);
            } else {
                iEnsure = attr.data;
            }
            writeU32(byteArrayOutputStream, iEnsure);
        }
        for (Object obj : element.children) {
            if (obj instanceof Element) {
                writeElement(byteArrayOutputStream, (Element) obj, stringTable);
            } else {
                Text text = (Text) obj;
                writeNodeHeader(byteArrayOutputStream, CHUNK_TEXT, 28, text.line, -1);
                int iEnsure2 = stringTable.ensure(text.text);
                writeU32(byteArrayOutputStream, iEnsure2);
                writeU16(byteArrayOutputStream, 8);
                byteArrayOutputStream.write(0);
                byteArrayOutputStream.write(3);
                writeU32(byteArrayOutputStream, iEnsure2);
            }
        }
        writeNodeHeader(byteArrayOutputStream, CHUNK_END_ELEMENT, 24, element.line, -1);
        writeU32(byteArrayOutputStream, stringTable.ensure(element.nsUri));
        writeU32(byteArrayOutputStream, stringTable.ensure(element.name));
        for (int size2 = element.namespaceDecls.size() - 1; size2 >= 0; size2--) {
            NsDecl nsDecl2 = element.namespaceDecls.get(size2);
            writeNodeHeader(byteArrayOutputStream, 257, 24, nsDecl2.line, -1);
            writeU32(byteArrayOutputStream, stringTable.ensure(nsDecl2.prefix));
            writeU32(byteArrayOutputStream, stringTable.ensure(nsDecl2.uri));
        }
    }

    public static int effectiveAttrId(Attr attr) {
        int iAttrIdForName;
        return (!ANDROID_NS.equals(attr.nsUri) || (iAttrIdForName = attrIdForName(attr.name)) == 0) ? attr.resourceId : iAttrIdForName;
    }

    public static List<Attr> sortedAttrs(Element element) {
        boolean z;
        ArrayList arrayList = new ArrayList();
        for (Attr attr : element.attrs) {
            Iterator it = arrayList.iterator();
            while (true) {
                if (!it.hasNext()) {
                    z = false;
                    break;
                }
                Attr attr2 = (Attr) it.next();
                if (attr2.name.equals(attr.name) && eq(attr2.nsUri, attr.nsUri)) {
                    z = true;
                    break;
                }
            }
            if (!z) {
                arrayList.add(attr);
            }
        }
        Collections.sort(arrayList, new Comparator<Attr>() { // from class: app.control.launcher.BinXml.1
            @Override // java.util.Comparator
            public int compare(Attr attr3, Attr attr4) {
                int iEffectiveAttrId = BinXml.effectiveAttrId(attr3);
                int iEffectiveAttrId2 = BinXml.effectiveAttrId(attr4);
                long j = iEffectiveAttrId == 0 ? Long.MAX_VALUE : ((long) iEffectiveAttrId) & BodyPartID.bodyIdMax;
                long j2 = iEffectiveAttrId2 != 0 ? ((long) iEffectiveAttrId2) & BodyPartID.bodyIdMax : Long.MAX_VALUE;
                if (j < j2) {
                    return -1;
                }
                return j > j2 ? 1 : 0;
            }
        });
        return arrayList;
    }

    public static boolean attrsSortedForApplyStyle(Element element) {
        Iterator<Attr> it = element.attrs.iterator();
        long j = -1;
        while (it.hasNext()) {
            int iEffectiveAttrId = effectiveAttrId(it.next());
            long j2 = iEffectiveAttrId == 0 ? Long.MAX_VALUE : ((long) iEffectiveAttrId) & BodyPartID.bodyIdMax;
            if (j2 < j) {
                return false;
            }
            j = j2;
        }
        return true;
    }

    private static int indexOfAttr(List<Attr> list, String str) {
        for (int i = 0; i < list.size(); i++) {
            Attr attr = list.get(i);
            if (attr.name.equals(str) && (attr.nsUri == null || ANDROID_NS.equals(attr.nsUri))) {
                return i + 1;
            }
        }
        return 0;
    }

    private static void writeNodeHeader(ByteArrayOutputStream byteArrayOutputStream, int i, int i2, int i3, int i4) {
        writeU16(byteArrayOutputStream, i);
        writeU16(byteArrayOutputStream, 16);
        writeU32(byteArrayOutputStream, i2);
        writeU32(byteArrayOutputStream, i3);
        writeU32(byteArrayOutputStream, i4);
    }

    private static void writeU16(ByteArrayOutputStream byteArrayOutputStream, int i) {
        byteArrayOutputStream.write(i & 255);
        byteArrayOutputStream.write((i >> 8) & 255);
    }

    private static void writeU32(ByteArrayOutputStream byteArrayOutputStream, int i) {
        byteArrayOutputStream.write(i & 255);
        byteArrayOutputStream.write((i >> 8) & 255);
        byteArrayOutputStream.write((i >> 16) & 255);
        byteArrayOutputStream.write((i >> 24) & 255);
    }

    static {
        put(android.R.attr.theme, "theme");
        put(android.R.attr.label, AnnotatedPrivateKey.LABEL);
        put(android.R.attr.icon, FinderChrome.VIEW_ICON);
        put(android.R.attr.name, FinderChrome.SORT_NAME);
        put(android.R.attr.permission, "permission");
        put(android.R.attr.readPermission, "readPermission");
        put(android.R.attr.writePermission, "writePermission");
        put(android.R.attr.enabled, "enabled");
        put(android.R.attr.debuggable, "debuggable");
        put(android.R.attr.exported, "exported");
        put(android.R.attr.process, "process");
        put(android.R.attr.taskAffinity, "taskAffinity");
        put(android.R.attr.multiprocess, "multiprocess");
        put(android.R.attr.finishOnTaskLaunch, "finishOnTaskLaunch");
        put(android.R.attr.clearTaskOnLaunch, "clearTaskOnLaunch");
        put(android.R.attr.stateNotNeeded, "stateNotNeeded");
        put(android.R.attr.excludeFromRecents, "excludeFromRecents");
        put(android.R.attr.authorities, "authorities");
        put(android.R.attr.initOrder, "initOrder");
        put(android.R.attr.grantUriPermissions, "grantUriPermissions");
        put(android.R.attr.priority, "priority");
        put(android.R.attr.launchMode, "launchMode");
        put(android.R.attr.screenOrientation, "screenOrientation");
        put(android.R.attr.configChanges, "configChanges");
        put(android.R.attr.description, "description");
        put(android.R.attr.value, "value");
        put(android.R.attr.resource, "resource");
        put(android.R.attr.mimeType, "mimeType");
        put(android.R.attr.scheme, "scheme");
        put(android.R.attr.host, "host");
        put(android.R.attr.port, "port");
        put(android.R.attr.path, "path");
        put(android.R.attr.gravity, "gravity");
        put(android.R.attr.orientation, "orientation");
        put(android.R.attr.id, "id");
        put(android.R.attr.background, "background");
        put(android.R.attr.padding, "padding");
        put(android.R.attr.focusable, "focusable");
        put(android.R.attr.visibility, "visibility");
        put(android.R.attr.clickable, "clickable");
        put(android.R.attr.layout_width, "layout_width");
        put(android.R.attr.layout_height, "layout_height");
        put(android.R.attr.foreground, "foreground");
        put(android.R.attr.src, "src");
        put(android.R.attr.tint, "tint");
        put(android.R.attr.text, "text");
        put(android.R.attr.hint, "hint");
        put(android.R.attr.alwaysRetainTaskState, "alwaysRetainTaskState");
        put(android.R.attr.allowTaskReparenting, "allowTaskReparenting");
        put(android.R.attr.minSdkVersion, "minSdkVersion");
        put(android.R.attr.versionCode, "versionCode");
        put(android.R.attr.versionName, "versionName");
        put(android.R.attr.inputType, "inputType");
        put(android.R.attr.windowSoftInputMode, "windowSoftInputMode");
        put(android.R.attr.noHistory, "noHistory");
        put(android.R.attr.targetSdkVersion, "targetSdkVersion");
        put(android.R.attr.maxSdkVersion, "maxSdkVersion");
        put(android.R.attr.contentDescription, "contentDescription");
        put(android.R.attr.allowBackup, "allowBackup");
        put(android.R.attr.glEsVersion, "glEsVersion");
        put(android.R.attr.required, "required");
        put(android.R.attr.logo, "logo");
        put(android.R.attr.hardwareAccelerated, "hardwareAccelerated");
        put(android.R.attr.alpha, "alpha");
        put(android.R.attr.largeHeap, "largeHeap");
        put(android.R.attr.isolatedProcess, "isolatedProcess");
        put(android.R.attr.supportsRtl, "supportsRtl");
        put(android.R.attr.banner, "banner");
        put(android.R.attr.isGame, "isGame");
        put(android.R.attr.elevation, "elevation");
        put(android.R.attr.extractNativeLibs, "extractNativeLibs");
        put(android.R.attr.usesCleartextTraffic, "usesCleartextTraffic");
        put(android.R.attr.autoVerify, "autoVerify");
        put(android.R.attr.defaultToDeviceProtectedStorage, "defaultToDeviceProtectedStorage");
        put(android.R.attr.directBootAware, "directBootAware");
        put(android.R.attr.networkSecurityConfig, "networkSecurityConfig");
        put(android.R.attr.roundIcon, "roundIcon");
        put(android.R.attr.visibleToInstantApps, "visibleToInstantApps");
        put(android.R.attr.appCategory, "appCategory");
        put(0x01010572, "compileSdkVersion"); // android.R.attr.compileSdkVersion (hidden, not in public SDK)
        put(0x01010573, "compileSdkVersionCodename"); // android.R.attr.compileSdkVersionCodename (hidden)
        put(android.R.attr.foregroundServiceType, "foregroundServiceType");
        put(android.R.attr.requestLegacyExternalStorage, "requestLegacyExternalStorage");
        put(android.R.attr.preserveLegacyExternalStorage, "preserveLegacyExternalStorage");
    }

    private static void put(int i, String str) {
        ATTR_NAMES.put(Integer.valueOf(i), str);
        ATTR_IDS.put(str, Integer.valueOf(i));
    }

    public static String attrNameForId(int i) {
        return ATTR_NAMES.get(Integer.valueOf(i));
    }

    public static int attrIdForName(String str) {
        Integer num = ATTR_IDS.get(str);
        if (num == null) {
            return 0;
        }
        return num.intValue();
    }
}
