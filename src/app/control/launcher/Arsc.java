/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.CharEncoding;
import org.bouncycastle.asn1.BERTags;
import org.bouncycastle.asn1.cmc.BodyPartID;
import org.bouncycastle.asn1.eac.CertificateBody;
import org.bouncycastle.crypto.signers.mldsa.MLDSAEngine;

public final class Arsc {
    static final int CHUNK_STRING_POOL = 1;
    static final int CHUNK_TABLE = 2;
    static final int CHUNK_TABLE_PACKAGE = 512;
    static final int CHUNK_TABLE_TYPE = 513;
    static final int CHUNK_TABLE_TYPE_SPEC = 514;
    private static final int ENTRY_FLAG_COMPACT = 8;
    private static final int ENTRY_FLAG_COMPLEX = 1;
    public static final int TYPE_ATTRIBUTE = 2;
    public static final int TYPE_COLOR_ARGB4 = 30;
    public static final int TYPE_COLOR_ARGB8 = 28;
    public static final int TYPE_COLOR_RGB4 = 31;
    public static final int TYPE_COLOR_RGB8 = 29;
    public static final int TYPE_DIMENSION = 5;
    public static final int TYPE_DYNAMIC_ATTRIBUTE = 8;
    public static final int TYPE_DYNAMIC_REFERENCE = 7;
    private static final int TYPE_FLAG_OFFSET16 = 2;
    private static final int TYPE_FLAG_SPARSE = 1;
    public static final int TYPE_FLOAT = 4;
    public static final int TYPE_FRACTION = 6;
    public static final int TYPE_INT_BOOLEAN = 18;
    public static final int TYPE_INT_DEC = 16;
    public static final int TYPE_INT_HEX = 17;
    public static final int TYPE_NULL = 0;
    public static final int TYPE_REFERENCE = 1;
    public static final int TYPE_STRING = 3;
    private final StringPool globalPool;
    private final int globalPoolOffset;
    private final int globalPoolSize;
    private final byte[] raw;
    private final int tableSize;
    private static final Charset UTF8 = Charset.forName(CharEncoding.UTF_8);
    private static final float[] COMPLEX_DIVISORS = {1.0f, 128.0f, 32768.0f, 8388608.0f};
    private final List<String> packageNames = new ArrayList();
    private final List<Entry> entries = new ArrayList();
    private final Map<Integer, Entry> byValueOffset = new HashMap();

    private Arsc(byte[] bArr, int i, StringPool stringPool, int i2, int i3) {
        this.raw = bArr;
        this.tableSize = i;
        this.globalPool = stringPool;
        this.globalPoolOffset = i2;
        this.globalPoolSize = i3;
    }

    public static final class Value {
        public final int data;
        public final int dataType;
        public final String stringValue;

        public Value(int i, int i2, String str) {
            this.dataType = i;
            this.data = i2;
            this.stringValue = str;
        }

        public static Value string(String str) {
            if (str == null) {
                str = "";
            }
            return new Value(3, -1, str);
        }

        public static Value intDec(int i) {
            return new Value(16, i, null);
        }

        public static Value intHex(int i) {
            return new Value(17, i, null);
        }

        public static Value bool(boolean z) {
            return new Value(18, z ? -1 : 0, null);
        }

        public static Value colorArgb(int i) {
            return new Value(28, i, null);
        }

        public static Value floating(float f) {
            return new Value(4, Float.floatToIntBits(f), null);
        }

        public static Value dimension(float f, int i) {
            return new Value(5, Arsc.encodeComplex(f, i), null);
        }

        public static Value fraction(float f, int i) {
            return new Value(6, Arsc.encodeComplex(f, i), null);
        }

        public static Value reference(int i) {
            return new Value(1, i, null);
        }

        public String display() {
            return this.dataType == 3 ? this.stringValue : Arsc.formatValue(this.dataType, this.data, null);
        }

        public String toString() {
            return Arsc.typeName(this.dataType) + ":" + display();
        }
    }

    public static final class ParseResult {
        public final String error;
        public final Value value;

        private ParseResult(Value value, String str) {
            this.value = value;
            this.error = str;
        }

        public boolean ok() {
            return this.error == null;
        }

        static ParseResult ok(Value value) {
            return new ParseResult(value, null);
        }

        static ParseResult err(String str) {
            return new ParseResult(null, str);
        }
    }

    public static final class BagItem {
        public final int data;
        public final int dataType;
        public final String displayValue;
        public final int nameId;

        BagItem(int i, int i2, int i3, String str) {
            this.nameId = i;
            this.dataType = i2;
            this.data = i3;
            this.displayValue = str;
        }
    }

    public static final class Config {
        public int colorMode;
        public int density;
        public int inputFlags;
        public int keyboard;
        public int mcc;
        public int mnc;
        public int navigation;
        public int orientation;
        public int screenHeight;
        public int screenHeightDp;
        public int screenLayout;
        public int screenLayout2;
        public int screenWidth;
        public int screenWidthDp;
        public int sdkVersion;
        public int smallestScreenWidthDp;
        public int touchscreen;
        public int uiMode;
        public String language = "";
        public String country = "";
        public String script = "";
        public String variant = "";

        // M2: jadx duplicated this method's tail 16x (~1,370 lines) with
        // inverted layout/long/round/night arms and unassigned qualifier
        // vars. Restored single road in Android qualifier order; values
        // from the duplicated arms: layoutDir 64=ldltr/128=ldrtl,
        // long 16=notlong/32=long, round 1=notround/2=round,
        // night 16=notnight/32=night. Zero = qualifier omitted.
        public String qualifiers() {
            StringBuilder sb = new StringBuilder();
            if (this.mcc != 0) {
                add(sb, "mcc" + this.mcc);
                if (this.mnc != 0) {
                    add(sb, "mnc" + this.mnc);
                }
            }
            if (this.language.length() > 0) {
                if (this.script.length() > 0 || this.variant.length() > 0) {
                    add(sb, "b+" + this.language
                            + (this.script.length() > 0 ? "+" + this.script : "")
                            + (this.country.length() > 0 ? "+" + this.country : "")
                            + (this.variant.length() > 0 ? "+" + this.variant : ""));
                } else {
                    add(sb, this.language + (this.country.length() > 0 ? "-r" + this.country : ""));
                }
            } else if (this.country.length() > 0) {
                add(sb, "r" + this.country);
            }
            int layoutDir = this.screenLayout & 192;
            if (layoutDir == 64) {
                add(sb, "ldltr");
            } else if (layoutDir == 128) {
                add(sb, "ldrtl");
            }
            if (this.smallestScreenWidthDp != 0) {
                add(sb, "sw" + this.smallestScreenWidthDp + "dp");
            }
            if (this.screenWidthDp != 0) {
                add(sb, "w" + this.screenWidthDp + "dp");
            }
            if (this.screenHeightDp != 0) {
                add(sb, "h" + this.screenHeightDp + "dp");
            }
            switch (this.screenLayout & 15) {
                case 1: add(sb, "small"); break;
                case 2: add(sb, "normal"); break;
                case 3: add(sb, "large"); break;
                case 4: add(sb, "xlarge"); break;
                default: break;
            }
            int screenLong = this.screenLayout & 48;
            if (screenLong == 16) {
                add(sb, "notlong");
            } else if (screenLong == 32) {
                add(sb, "long");
            }
            int round = this.screenLayout2 & 3;
            if (round == 1) {
                add(sb, "notround");
            } else if (round == 2) {
                add(sb, "round");
            }
            if ((this.colorMode & 3) == 2) {
                add(sb, "widecg");
            }
            if ((this.colorMode & 12) == 8) {
                add(sb, "highdr");
            }
            switch (this.orientation) {
                case 1: add(sb, "port"); break;
                case 2: add(sb, "land"); break;
                case 3: add(sb, "square"); break;
                default: break;
            }
            switch (this.uiMode & 15) {
                case 2: add(sb, "desk"); break;
                case 3: add(sb, "car"); break;
                case 4: add(sb, "television"); break;
                case 5: add(sb, "appliance"); break;
                case 6: add(sb, "watch"); break;
                case 7: add(sb, "vrheadset"); break;
                default: break;
            }
            int night = this.uiMode & 48;
            if (night == 16) {
                add(sb, "notnight");
            } else if (night == 32) {
                add(sb, "night");
            }
            if (this.density != 0) {
                add(sb, densityName(this.density));
            }
            switch (this.touchscreen) {
                case 1: add(sb, "notouch"); break;
                case 2: add(sb, "stylus"); break;
                case 3: add(sb, "finger"); break;
                default: break;
            }
            if ((this.inputFlags & 3) == 1) {
                add(sb, "keysexposed");
            } else if ((this.inputFlags & 3) == 2) {
                add(sb, "keyshidden");
            }
            if ((this.inputFlags & 12) == 4) {
                add(sb, "navexposed");
            } else if ((this.inputFlags & 12) == 8) {
                add(sb, "navhidden");
            }
            switch (this.keyboard) {
                case 1: add(sb, "nokeys"); break;
                case 2: add(sb, "qwerty"); break;
                case 3: add(sb, "12key"); break;
                default: break;
            }
            switch (this.navigation) {
                case 1: add(sb, "nonav"); break;
                case 2: add(sb, "dpad"); break;
                case 3: add(sb, "trackball"); break;
                case 4: add(sb, "wheel"); break;
                default: break;
            }
            if (this.screenWidth != 0 && this.screenHeight != 0) {
                add(sb, this.screenWidth + "x" + this.screenHeight);
            }
            if (this.sdkVersion != 0) {
                add(sb, "v" + this.sdkVersion);
            }
            return sb.toString();
        }

        private static void add(StringBuilder sb, String str) {
            if (sb.length() > 0) {
                sb.append('-');
            }
            sb.append(str);
        }

        private static String densityName(int i) {
            switch (i) {
                case Voicemail.MAX_SECONDS /* 120 */:
                    return "ldpi";
                case 160:
                    return "mdpi";
                case 213:
                    return "tvdpi";
                case 240:
                    return "hdpi";
                case MLDSAEngine.DilithiumPolyT1PackedBytes /* 320 */:
                    return "xhdpi";
                case 480:
                    return "xxhdpi";
                case 640:
                    return "xxxhdpi";
                case 65534:
                    return "nodpi";
                case 65535:
                    return "anydpi";
                default:
                    return i + "dpi";
            }
        }

        public String toString() {
            String strQualifiers = qualifiers();
            return strQualifiers.length() == 0 ? "default" : strQualifiers;
        }
    }

    public static final class Entry {
        public final List<BagItem> bagItems;
        public final boolean compact;
        public final boolean complex;
        public final Config config;
        public final String configDescription;
        public final int configIndex;
        public final int data;
        public final int dataType;
        public final String displayValue;
        public final boolean editable;
        public final int entryIndex;
        public final int entryOffset;
        public final int id;
        public final String key;
        public final int packageId;
        public final String packageName;
        public final int parentId;
        public final int typeId;
        public final String typeName;
        public final int valueOffset;

        Entry(int i, int i2, String str, int i3, String str2, int i4, String str3, Config config, int i5, int i6, int i7, boolean z, boolean z2, int i8, int i9, String str4, int i10, List<BagItem> list) {
            this.id = i;
            this.packageId = i2;
            this.packageName = str;
            this.typeId = i3;
            this.typeName = str2;
            this.entryIndex = i4;
            this.key = str3;
            this.config = config;
            this.configIndex = i5;
            this.configDescription = config.toString();
            this.entryOffset = i6;
            this.valueOffset = i7;
            this.complex = z;
            this.compact = z2;
            this.dataType = i8;
            this.data = i9;
            this.displayValue = str4;
            this.editable = !z && Arsc.isEditableType(i8);
            this.parentId = i10;
            this.bagItems = list == null ? Collections.emptyList() : list;
        }

        public String typeNameOfValue() {
            return this.complex ? "bag" : Arsc.typeName(this.dataType);
        }

        public Value value(Arsc arsc) {
            if (this.dataType == 3) {
                String strGlobalString = arsc == null ? this.displayValue : arsc.globalString(this.data);
                int i = this.data;
                if (strGlobalString == null) {
                    strGlobalString = "";
                }
                return new Value(3, i, strGlobalString);
            }
            return new Value(this.dataType, this.data, null);
        }

        public String toString() {
            return String.format("0x%08x %s/%s (%s) %s=%s%s", Integer.valueOf(this.id), this.typeName, this.key, this.configDescription, typeNameOfValue(), this.displayValue, this.editable ? "" : " [view-only]");
        }
    }

    public static final class Edit {
        public final Value value;
        public final int valueOffset;

        public Edit(int i, Value value) {
            this.valueOffset = i;
            this.value = value;
        }

        public static Edit of(Entry entry, Value value) {
            return new Edit(entry.valueOffset, value);
        }
    }

    public static Arsc parse(byte[] bArr) {
        int i;
        if (bArr == null || bArr.length < 12) {
            throw new IllegalArgumentException("resources.arsc too short");
        }
        byte[] bArr2 = (byte[]) bArr.clone();
        if (u16(bArr2, 0) != 2) {
            throw new IllegalArgumentException("not a ResTable (chunk type 0x" + Integer.toHexString(u16(bArr2, 0)) + ")");
        }
        int iU16 = u16(bArr2, 2);
        int iI32 = i32(bArr2, 4);
        if (iU16 < 12 || iI32 < iU16 || iI32 > bArr2.length) {
            throw new IllegalArgumentException("bad ResTable header size=" + iI32);
        }
        ArrayList<int[]> arrayList = new ArrayList();
        int i2 = 0;
        int i3 = -1;
        StringPool stringPool = null;
        while (iU16 + 8 <= iI32) {
            int iU17 = u16(bArr2, iU16);
            int iI33 = i32(bArr2, iU16 + 4);
            if (iI33 < 8 || (i = iU16 + iI33) > iI32) {
                throw new IllegalArgumentException("bad chunk at " + iU16 + " type=0x" + Integer.toHexString(iU17) + " size=" + iI33);
            }
            if (iU17 == 1 && stringPool == null) {
                stringPool = StringPool.parse(bArr2, iU16);
                i3 = iU16;
                i2 = iI33;
            } else if (iU17 == 512) {
                arrayList.add(new int[]{iU16, iI33});
            }
            iU16 = i;
        }
        Arsc arsc = new Arsc(bArr2, iI32, stringPool, i3, i2);
        HashMap map = new HashMap();
        for (int[] iArr : arrayList) {
            arsc.parsePackage(iArr[0], iArr[1], map);
        }
        for (Entry entry : arsc.entries) {
            arsc.byValueOffset.put(Integer.valueOf(entry.valueOffset), entry);
        }
        return arsc;
    }

    private void parsePackage(int i, int i2, Map<Integer, Integer> map) {
        StringPool stringPool;
        int i3;
        int iU16;
        if (i2 < 288) {
            throw new IllegalArgumentException("package chunk too small at " + i);
        }
        int iU17 = u16(this.raw, i + 2);
        int iI32 = i32(this.raw, i + 8);
        StringBuilder sb = new StringBuilder();
        int iI33 = 0;
        for (int i4 = 0; i4 < 128 && (iU16 = u16(this.raw, i + 12 + (i4 * 2))) != 0; i4++) {
            sb.append((char) iU16);
        }
        String string = sb.toString();
        this.packageNames.add(string);
        int iI34 = i32(this.raw, i + 268);
        int iI35 = i32(this.raw, i + 276);
        if (iU17 >= 288) {
            iI33 = i32(this.raw, i + 284);
        }
        int i5 = iI33;
        StringPool stringPool2 = null;
        if (iI34 == 0) {
            stringPool = null;
        } else {
            stringPool = StringPool.parse(this.raw, iI34 + i);
        }
        if (iI35 != 0) {
            stringPool2 = StringPool.parse(this.raw, i + iI35);
        }
        StringPool stringPool3 = stringPool2;
        int i6 = i + i2;
        int i7 = i + iU17;
        while (i7 + 8 <= i6) {
            int iU18 = u16(this.raw, i7);
            int iI36 = i32(this.raw, i7 + 4);
            if (iI36 < 8 || (i3 = i7 + iI36) > i6) {
                throw new IllegalArgumentException("bad package sub-chunk at " + i7 + " type=0x" + Integer.toHexString(iU18) + " size=" + iI36);
            }
            if (iU18 == CHUNK_TABLE_TYPE) {
                parseTypeChunk(i7, iI36, iI32, string, i5, stringPool, stringPool3, map);
            }
            i7 = i3;
        }
    }

    private void parseTypeChunk(int i, int i2, int i3, String str, int i4, StringPool stringPool, StringPool stringPool2, Map<Integer, Integer> map) {
        Config config;
        StringPool stringPool3;
        StringPool stringPool4 = stringPool2;
        int iU16 = u16(this.raw, i + 2);
        int i5 = this.raw[i + 8] & 255;
        int i6 = this.raw[i + 9] & 255;
        int iI32 = i32(this.raw, i + 12);
        int iI33 = i32(this.raw, i + 16);
        Config config2 = parseConfig(i + 20, iU16 - 20);
        int i7 = i5 + i4;
        String str2 = stringPool != null ? stringPool.get(i5 - 1) : null;
        if (str2 == null) {
            str2 = FinderChrome.SORT_TYPE + i7;
        }
        ArrayList arrayList = new ArrayList();
        int i8 = i + iU16;
        if ((i6 & 1) != 0) {
            for (int i9 = 0; i9 < iI32; i9++) {
                int i10 = (i9 * 4) + i8;
                arrayList.add(new int[]{u16(this.raw, i10), u16(this.raw, i10 + 2) * 4});
            }
        } else if ((i6 & 2) != 0) {
            for (int i11 = 0; i11 < iI32; i11++) {
                int iU17 = u16(this.raw, (i11 * 2) + i8);
                if (iU17 != 65535) {
                    arrayList.add(new int[]{i11, iU17 * 4});
                }
            }
        } else {
            for (int i12 = 0; i12 < iI32; i12++) {
                int iI34 = i32(this.raw, (i12 * 4) + i8);
                if (iI34 != -1) {
                    arrayList.add(new int[]{i12, iI34});
                }
            }
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            int[] iArr = (int[]) it.next();
            int i13 = iArr[0];
            int i14 = iArr[1] + i + iI33;
            int i15 = i14 + 8;
            int i16 = i + i2;
            if (i15 > i16) {
                throw new IllegalArgumentException("entry out of bounds at " + i14);
            }
            int iU18 = u16(this.raw, i14);
            int iU19 = u16(this.raw, i14 + 2);
            boolean z = (iU19 & 8) != 0;
            boolean z2 = (iU19 & 1) != 0;
            int i17 = (i3 << 24) | (i7 << 16) | i13;
            Iterator it2 = it;
            Integer num = map.get(Integer.valueOf(i17));
            int iIntValue = num == null ? 0 : num.intValue();
            int i18 = iI33;
            map.put(Integer.valueOf(i17), Integer.valueOf(iIntValue + 1));
            if (z && !z2) {
                int i19 = (iU19 >> 8) & 255;
                int iI35 = i32(this.raw, i14 + 4);
                String str3 = stringPool4 != null ? stringPool4.get(iU18) : null;
                this.entries.add(new Entry(i17, i3, str, i7, str2, i13, str3 == null ? "#" + i13 : str3, config2, iIntValue, i14, i14, false, true, i19, iI35, formatValue(i19, iI35, this), 0, null));
                config = config2;
                stringPool3 = stringPool4;
            } else if (z2) {
                int iI36 = i32(this.raw, i14 + 4);
                int iI37 = i32(this.raw, i15);
                int iI38 = i32(this.raw, i14 + 12);
                String str4 = stringPool4 != null ? stringPool4.get(iI36) : null;
                ArrayList arrayList2 = new ArrayList();
                int i20 = i14 + 16;
                int i21 = 0;
                while (i21 < iI38) {
                    int i22 = i20 + 12;
                    if (i22 > i16) {
                        break;
                    }
                    int iI39 = i32(this.raw, i20);
                    int i23 = this.raw[i20 + 4 + 3] & 255;
                    int i24 = i16;
                    int iI310 = i32(this.raw, i20 + 8);
                    arrayList2.add(new BagItem(iI39, i23, iI310, formatValue(i23, iI310, this)));
                    i21++;
                    i20 = i22;
                    i16 = i24;
                    config2 = config2;
                }
                config = config2;
                StringBuilder sb = new StringBuilder("(bag");
                if (iI37 != 0) {
                    sb.append(" parent=").append(refDisplay(iI37));
                }
                sb.append(" items=").append(iI38).append(')');
                List<Entry> list = this.entries;
                if (str4 == null) {
                    str4 = "#" + i13;
                }
                list.add(new Entry(i17, i3, str, i7, str2, i13, str4, config, iIntValue, i14, i14 + iU18, true, false, -1, 0, sb.toString(), iI37, arrayList2));
                stringPool3 = stringPool2;
            } else {
                config = config2;
                int iI311 = i32(this.raw, i14 + 4);
                int i25 = i14 + iU18;
                if (i25 + 8 > i16) {
                    throw new IllegalArgumentException("value out of bounds at " + i25);
                }
                int i26 = this.raw[i25 + 3] & 255;
                int iI312 = i32(this.raw, i25 + 4);
                stringPool3 = stringPool2;
                String str5 = stringPool3 != null ? stringPool3.get(iI311) : null;
                List<Entry> list2 = this.entries;
                if (str5 == null) {
                    str5 = "#" + i13;
                }
                list2.add(new Entry(i17, i3, str, i7, str2, i13, str5, config, iIntValue, i14, i25, false, false, i26, iI312, formatValue(i26, iI312, this), 0, null));
            }
            it = it2;
            stringPool4 = stringPool3;
            iI33 = i18;
            config2 = config;
        }
    }

    private Config parseConfig(int i, int i2) {
        Config config = new Config();
        if (i2 < 4) {
            return config;
        }
        int iMin = Math.min(i32(this.raw, i), i2);
        if (iMin >= 8) {
            config.mcc = u16(this.raw, i + 4);
            config.mnc = u16(this.raw, i + 6);
        }
        if (iMin >= 12) {
            config.language = unpackLocale(this.raw, i + 8);
            config.country = unpackLocale(this.raw, i + 10);
        }
        if (iMin >= 16) {
            config.orientation = this.raw[i + 12] & 255;
            config.touchscreen = this.raw[i + 13] & 255;
            config.density = u16(this.raw, i + 14);
        }
        if (iMin >= 20) {
            config.keyboard = this.raw[i + 16] & 255;
            config.navigation = this.raw[i + 17] & 255;
            config.inputFlags = this.raw[i + 18] & 255;
        }
        if (iMin >= 24) {
            config.screenWidth = u16(this.raw, i + 20);
            config.screenHeight = u16(this.raw, i + 22);
        }
        if (iMin >= 28) {
            config.sdkVersion = u16(this.raw, i + 24);
        }
        if (iMin >= 32) {
            config.screenLayout = this.raw[i + 28] & 255;
            config.uiMode = this.raw[i + 29] & 255;
            config.smallestScreenWidthDp = u16(this.raw, i + 30);
        }
        if (iMin >= 36) {
            config.screenWidthDp = u16(this.raw, i + 32);
            config.screenHeightDp = u16(this.raw, i + 34);
        }
        if (iMin >= 48) {
            config.script = asciiZ(this.raw, i + 36, 4);
            config.variant = asciiZ(this.raw, i + 40, 8);
        }
        if (iMin >= 50) {
            config.screenLayout2 = this.raw[i + 48] & 255;
            config.colorMode = this.raw[i + 49] & 255;
        }
        return config;
    }

    private static String unpackLocale(byte[] bArr, int i) {
        int i2 = bArr[i] & 255;
        int i3 = bArr[i + 1] & 255;
        if (i2 == 0 && i3 == 0) {
            return "";
        }
        if ((i2 & 128) != 0) {
            return new String(new char[]{(char) (((i2 & 124) >> 2) + 96), (char) ((((i2 & 3) << 3) | ((i3 & BERTags.FLAGS) >> 5)) + 96), (char) ((i3 & 31) + 96)});
        }
        StringBuilder sb = new StringBuilder();
        if (i2 != 0) {
            sb.append((char) i2);
        }
        if (i3 != 0) {
            sb.append((char) i3);
        }
        return sb.toString();
    }

    private static String asciiZ(byte[] bArr, int i, int i2) {
        StringBuilder sb = new StringBuilder();
        for (int i3 = 0; i3 < i2; i3++) {
            int i4 = bArr[i + i3] & 255;
            if (i4 == 0) {
                break;
            }
            sb.append((char) i4);
        }
        return sb.toString();
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(this.entries);
    }

    public List<String> packageNames() {
        return Collections.unmodifiableList(this.packageNames);
    }

    public byte[] rawBytes() {
        return (byte[]) this.raw.clone();
    }

    public List<String> globalStrings() {
        return this.globalPool == null ? Collections.emptyList() : Collections.unmodifiableList(this.globalPool.strings);
    }

    public String globalString(int i) {
        if (this.globalPool == null) {
            return null;
        }
        return this.globalPool.get(i);
    }

    public List<Entry> find(int i) {
        ArrayList arrayList = new ArrayList();
        for (Entry entry : this.entries) {
            if (entry.id == i) {
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    public List<Entry> find(String str, String str2) {
        ArrayList arrayList = new ArrayList();
        for (Entry entry : this.entries) {
            if (entry.typeName.equals(str) && entry.key.equals(str2)) {
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    public Entry entryAtValueOffset(int i) {
        return this.byValueOffset.get(Integer.valueOf(i));
    }

    public static boolean isEditableType(int i) {
        switch (i) {
            case 3:
            case 4:
            case 5:
            case 6:
            case 16:
            case 17:
            case 18:
            case 28:
            case 29:
            case 30:
            case 31:
                return true;
            default:
                return false;
        }
    }

    private static boolean compatible(int i, int i2) {
        if (i == i2) {
            return true;
        }
        boolean z = i == 16 || i == 17;
        boolean z2 = i2 == 16 || i2 == 17;
        if (z && z2) {
            return true;
        }
        return isColor(i) && isColor(i2);
    }

    static boolean isColor(int i) {
        return i >= 28 && i <= 31;
    }

    public byte[] applyEdits(List<Edit> list) {
        byte[] bArr;
        int length;
        if (list == null || list.isEmpty()) {
            return (byte[]) this.raw.clone();
        }
        LinkedHashMap<Integer, Edit> linkedHashMap = new LinkedHashMap<>();
        for (Edit edit : list) {
            linkedHashMap.put(Integer.valueOf(edit.valueOffset), edit);
        }
        HashMap map = new HashMap();
        ArrayList arrayList = new ArrayList();
        if (this.globalPool != null) {
            for (int i = 0; i < this.globalPool.strings.size(); i++) {
                if (!map.containsKey(this.globalPool.strings.get(i))) {
                    map.put(this.globalPool.strings.get(i), Integer.valueOf(i));
                }
            }
        }
        HashMap map2 = new HashMap();
        for (Edit edit2 : linkedHashMap.values()) {
            Entry entry = this.byValueOffset.get(Integer.valueOf(edit2.valueOffset));
            if (entry == null) {
                throw new IllegalArgumentException("no entry at valueOffset " + edit2.valueOffset);
            }
            if (!entry.editable) {
                throw new IllegalArgumentException(entry.typeName + SharePayload.PAGE_PATH + entry.key + " is view-only (" + entry.typeNameOfValue() + ")");
            }
            if (!compatible(entry.dataType, edit2.value.dataType)) {
                throw new IllegalArgumentException("cannot change " + entry.typeName + SharePayload.PAGE_PATH + entry.key + " from " + typeName(entry.dataType) + " to " + typeName(edit2.value.dataType));
            }
            if (edit2.value.dataType == 3) {
                if (this.globalPool == null) {
                    throw new IllegalArgumentException("no global string pool to append to");
                }
                String str = edit2.value.stringValue == null ? "" : edit2.value.stringValue;
                Integer numValueOf = (Integer) map.get(str);
                if (numValueOf == null) {
                    numValueOf = Integer.valueOf(this.globalPool.strings.size() + arrayList.size());
                    map.put(str, numValueOf);
                    arrayList.add(str);
                }
                map2.put(Integer.valueOf(edit2.valueOffset), numValueOf);
            } else {
                map2.put(Integer.valueOf(edit2.valueOffset), Integer.valueOf(edit2.value.data));
            }
        }
        if (!arrayList.isEmpty()) {
            ArrayList arrayList2 = new ArrayList(this.globalPool.strings);
            arrayList2.addAll(arrayList);
            byte[] bArrEncode = this.globalPool.encode(arrayList2, true);
            length = bArrEncode.length - this.globalPoolSize;
            bArr = new byte[this.raw.length + length];
            System.arraycopy(this.raw, 0, bArr, 0, this.globalPoolOffset);
            System.arraycopy(bArrEncode, 0, bArr, this.globalPoolOffset, bArrEncode.length);
            int i2 = this.globalPoolOffset + this.globalPoolSize;
            System.arraycopy(this.raw, i2, bArr, i2 + length, this.raw.length - i2);
            put32(bArr, 4, this.tableSize + length);
        } else {
            bArr = (byte[]) this.raw.clone();
            length = 0;
        }
        for (Edit edit3 : linkedHashMap.values()) {
            Entry entry2 = this.byValueOffset.get(Integer.valueOf(edit3.valueOffset));
            int i3 = edit3.valueOffset + ((edit3.valueOffset < this.globalPoolOffset + this.globalPoolSize || this.globalPoolOffset < 0) ? 0 : length);
            int iIntValue = ((Integer) map2.get(Integer.valueOf(edit3.valueOffset))).intValue();
            if (entry2.compact) {
                int i4 = i3 + 2;
                put16(bArr, i4, (edit3.value.dataType << 8) | (u16(bArr, i4) & 255));
                put32(bArr, i3 + 4, iIntValue);
            } else {
                put16(bArr, i3, 8);
                bArr[i3 + 2] = 0;
                bArr[i3 + 3] = (byte) edit3.value.dataType;
                put32(bArr, i3 + 4, iIntValue);
            }
        }
        return bArr;
    }

    public static String typeName(int i) {
        switch (i) {
            case 0:
                return "null";
            case 1:
                return "reference";
            case 2:
                return "attribute";
            case 3:
                return "string";
            case 4:
                return "float";
            case 5:
                return "dimension";
            case 6:
                return "fraction";
            case 7:
                return "dynamicReference";
            case 8:
                return "dynamicAttribute";
            case 16:
                return "int";
            case 17:
                return "intHex";
            case 18:
                return "bool";
            case 28:
                return "colorARGB";
            case 29:
                return "colorRGB";
            case 30:
                return "colorARGB4";
            case 31:
                return "colorRGB4";
            default:
                return "type0x" + Integer.toHexString(i);
        }
    }

    static String refDisplay(int i) {
        return String.format("@0x%08x", Integer.valueOf(i));
    }

    public static String formatValue(int i, int i2, Arsc arsc) {
        switch (i) {
            case 0:
                return i2 == 0 ? "@null" : "@empty";
            case 1:
            case 7:
                return refDisplay(i2);
            case 2:
            case 8:
                return String.format("?0x%08x", Integer.valueOf(i2));
            case 3:
                String strGlobalString = arsc == null ? null : arsc.globalString(i2);
                return strGlobalString == null ? "<string #" + i2 + ">" : strGlobalString;
            case 4:
                return trimFloat(Float.intBitsToFloat(i2));
            case 5:
                return trimFloat(decodeComplex(i2)) + dimensionUnit(i2 & 15);
            case 6:
                return trimFloat(decodeComplex(i2) * 100.0f) + ((i2 & 15) == 1 ? "%p" : "%");
            case 16:
                return Integer.toString(i2);
            case 17:
                return "0x" + Integer.toHexString(i2);
            case 18:
                return i2 != 0 ? "true" : "false";
            case 28:
                return String.format("#%08x", Integer.valueOf(i2));
            case 29:
                return String.format("#%06x", Integer.valueOf(16777215 & i2));
            case 30:
                int i3 = (i2 >> 12) & 15;
                int i4 = (i2 >> 8) & 15;
                int i5 = (i2 >> 4) & 15;
                int i6 = i2 & 15;
                return String.format("#%02x%02x%02x%02x", Integer.valueOf(i3 | (i3 << 4)), Integer.valueOf(i4 | (i4 << 4)), Integer.valueOf(i5 | (i5 << 4)), Integer.valueOf(i6 | (i6 << 4)));
            case 31:
                int i7 = (i2 >> 8) & 15;
                int i8 = (i2 >> 4) & 15;
                int i9 = i2 & 15;
                return String.format("#%02x%02x%02x", Integer.valueOf(i7 | (i7 << 4)), Integer.valueOf(i8 | (i8 << 4)), Integer.valueOf(i9 | (i9 << 4)));
            default:
                return String.format("0x%08x", Integer.valueOf(i2));
        }
    }

    static String trimFloat(float f) {
        double d = f;
        if (d == Math.floor(d) && !Float.isInfinite(f) && Math.abs(f) < 9.9999999E14f) {
            return Long.toString((long) f);
        }
        return Float.toString(f);
    }

    public static String dimensionUnit(int i) {
        switch (i) {
            case 0:
                return "px";
            case 1:
                return "dp";
            case 2:
                return "sp";
            case 3:
                return "pt";
            case 4:
                return "in";
            case 5:
                return "mm";
            default:
                return "unit" + i;
        }
    }

    public static int dimensionUnitFromName(String str) {
        if (str.equals("px")) {
            return 0;
        }
        if (str.equals("dp") || str.equals("dip")) {
            return 1;
        }
        if (str.equals("sp")) {
            return 2;
        }
        if (str.equals("pt")) {
            return 3;
        }
        if (str.equals("in")) {
            return 4;
        }
        return str.equals("mm") ? 5 : -1;
    }

    public static float decodeComplex(int i) {
        return (i >> 8) / COMPLEX_DIVISORS[(i >> 4) & 3];
    }

    public static int encodeComplex(float f, int i) {
        if (Float.isNaN(f) || Float.isInfinite(f)) {
            throw new IllegalArgumentException("not a finite number: " + f);
        }
        float f2 = Float.MAX_VALUE;
        int i2 = -1;
        int i3 = 0;
        for (int i4 = 0; i4 < 4; i4++) {
            float f3 = COMPLEX_DIVISORS[i4] * f;
            if (f3 < 8388608.0f && f3 >= -8388608.0f) {
                int iRound = Math.round(f3);
                float fAbs = Math.abs((iRound / COMPLEX_DIVISORS[i4]) - f);
                if (fAbs < f2) {
                    i2 = i4;
                    i3 = iRound;
                    f2 = fAbs;
                }
            }
        }
        if (i2 < 0) {
            throw new IllegalArgumentException("value out of range for dimension/fraction: " + f);
        }
        return (i3 << 8) | (i2 << 4) | (i & 15);
    }

    public static ParseResult parseUserValue(Entry entry, String str) {
        return entry.complex ? ParseResult.err("bag entries are view-only") : parseUserValue(entry.dataType, str);
    }

    public static ParseResult parseUserValue(int i, String str) {
        String strSubstring;
        boolean z;
        String strSubstring2;
        boolean z2;
        long j;
        if (str == null) {
            return ParseResult.err("empty value");
        }
        String strTrim = str.trim();
        try {
            switch (i) {
                case 3:
                    return ParseResult.ok(Value.string(str));
                case 4:
                    float f = Float.parseFloat(strTrim);
                    if (!Float.isNaN(f) && !Float.isInfinite(f)) {
                        return ParseResult.ok(Value.floating(f));
                    }
                    return ParseResult.err("enter a finite number");
                case 5:
                    int i2 = 0;
                    while (i2 < strTrim.length() && "+-0123456789.eE".indexOf(strTrim.charAt(i2)) >= 0) {
                        i2++;
                    }
                    if (i2 == 0) {
                        return ParseResult.err("enter a dimension like 16dp");
                    }
                    String strSubstring3 = strTrim.substring(0, i2);
                    String lowerCase = strTrim.substring(i2).trim().toLowerCase();
                    if (lowerCase.length() == 0) {
                        return ParseResult.err("missing unit (px, dp, sp, pt, in, mm)");
                    }
                    int iDimensionUnitFromName = dimensionUnitFromName(lowerCase);
                    return iDimensionUnitFromName < 0 ? ParseResult.err("unknown unit '" + lowerCase + "' (px, dp, sp, pt, in, mm)") : ParseResult.ok(Value.dimension(Float.parseFloat(strSubstring3), iDimensionUnitFromName));
                case 6:
                    if (strTrim.endsWith("%p")) {
                        strSubstring = strTrim.substring(0, strTrim.length() - 2);
                        z = true;
                    } else {
                        if (!strTrim.endsWith("%")) {
                            return ParseResult.err("enter a fraction like 50% or 50%p");
                        }
                        strSubstring = strTrim.substring(0, strTrim.length() - 1);
                        z = false;
                    }
                    return ParseResult.ok(Value.fraction(Float.parseFloat(strSubstring.trim()) / 100.0f, z ? 1 : 0));
                case 16:
                case 17:
                    if (strTrim.length() == 0) {
                        return ParseResult.err("enter an integer");
                    }
                    if (strTrim.startsWith("-")) {
                        strSubstring2 = strTrim.substring(1);
                        z2 = true;
                    } else {
                        strSubstring2 = strTrim.startsWith("+") ? strTrim.substring(1) : strTrim;
                        z2 = false;
                    }
                    int i3 = (strSubstring2.startsWith("0x") || strSubstring2.startsWith("0X")) ? 1 : 0;
                    if (i3 != 0) {
                        if (strSubstring2.length() == 2) {
                            return ParseResult.err("enter hex digits after 0x");
                        }
                        j = Long.parseLong(strSubstring2.substring(2), 16);
                    } else {
                        j = Long.parseLong(strSubstring2, 10);
                    }
                    if (z2) {
                        j = -j;
                    }
                    int i4 = 17;
                    if (j <= 2147483647L && j >= -2147483648L) {
                        if (i3 == 0) {
                            i4 = i;
                        }
                        return ParseResult.ok(new Value(i4, (int) j, null));
                    }
                    if (i3 != 0 && !z2 && j <= BodyPartID.bodyIdMax) {
                        return ParseResult.ok(new Value(17, (int) j, null));
                    }
                    return ParseResult.err("integer out of 32-bit range");
                case 18:
                    String lowerCase2 = strTrim.toLowerCase();
                    if (!lowerCase2.equals("true") && !lowerCase2.equals("1")) {
                        if (!lowerCase2.equals("false") && !lowerCase2.equals("0")) {
                            return ParseResult.err("enter true or false");
                        }
                        return ParseResult.ok(Value.bool(false));
                    }
                    return ParseResult.ok(Value.bool(true));
                case 28:
                case 29:
                case 30:
                case 31:
                    String strSubstring4 = strTrim.startsWith("#") ? strTrim.substring(1) : strTrim;
                    if (!strSubstring4.matches("[0-9a-fA-F]+")) {
                        return ParseResult.err("enter a color like #RRGGBB or #AARRGGBB");
                    }
                    long j2 = Long.parseLong(strSubstring4, 16);
                    switch (strSubstring4.length()) {
                        case 3:
                            return ParseResult.ok(new Value(31, (int) j2, null));
                        case 4:
                            return ParseResult.ok(new Value(30, (int) j2, null));
                        case 5:
                        case 7:
                        default:
                            return ParseResult.err("color needs 3, 4, 6 or 8 hex digits");
                        case 6:
                            if (i == 28) {
                                return ParseResult.ok(Value.colorArgb((-16777216) | ((int) j2)));
                            }
                            return ParseResult.ok(new Value(29, (int) j2, null));
                        case 8:
                            return ParseResult.ok(new Value(28, (int) j2, null));
                    }
                default:
                    return ParseResult.err(typeName(i) + " values are view-only");
            }
        } catch (NumberFormatException e) {
            return ParseResult.err("not a valid " + typeName(i) + ": '" + strTrim + "'");
        } catch (IllegalArgumentException e2) {
            return ParseResult.err(e2.getMessage());
        }
    }

    static final class StringPool {
        static final int FLAG_SORTED = 1;
        static final int FLAG_UTF8 = 256;
        final int chunkSize;
        final int flags;
        final List<String> strings;
        final byte[] styleData;
        final int[] styleOffsets;
        final boolean utf8;

        private StringPool(List<String> list, boolean z, int i, int[] iArr, byte[] bArr, int i2) {
            this.strings = list;
            this.utf8 = z;
            this.flags = i;
            this.styleOffsets = iArr;
            this.styleData = bArr;
            this.chunkSize = i2;
        }

        String get(int i) {
            if (i < 0 || i >= this.strings.size()) {
                return null;
            }
            return this.strings.get(i);
        }

        int indexOf(String str) {
            return this.strings.indexOf(str);
        }

        static StringPool parse(byte[] bArr, int i) {
            int i2;
            byte[] bArrCopyOfRange;
            if (Arsc.u16(bArr, i) != 1) {
                throw new IllegalArgumentException("expected string pool at " + i);
            }
            int iU16 = Arsc.u16(bArr, i + 2);
            int iI32 = Arsc.i32(bArr, i + 4);
            int iI33 = Arsc.i32(bArr, i + 8);
            int iI34 = Arsc.i32(bArr, i + 12);
            int iI35 = Arsc.i32(bArr, i + 16);
            int iI36 = Arsc.i32(bArr, i + 20);
            int iI37 = Arsc.i32(bArr, i + 24);
            boolean z = (iI35 & 256) != 0;
            if (iI32 < iU16 || (i2 = i + iI32) > bArr.length || iI33 < 0 || iI34 < 0) {
                throw new IllegalArgumentException("bad string pool at " + i);
            }
            ArrayList arrayList = new ArrayList(iI33);
            for (int i3 = 0; i3 < iI33; i3++) {
                arrayList.add(decodeString(bArr, i + iI36 + Arsc.i32(bArr, i + iU16 + (i3 * 4)), z));
            }
            int[] iArr = new int[iI34];
            for (int i4 = 0; i4 < iI34; i4++) {
                iArr[i4] = Arsc.i32(bArr, i + iU16 + ((iI33 + i4) * 4));
            }
            byte[] bArr2 = new byte[0];
            if (iI34 > 0 && iI37 > 0 && iI37 < iI32) {
                bArrCopyOfRange = Arrays.copyOfRange(bArr, i + iI37, i2);
            } else {
                bArrCopyOfRange = bArr2;
            }
            return new StringPool(arrayList, z, iI35, iArr, bArrCopyOfRange, iI32);
        }

        private static String decodeString(byte[] bArr, int i, boolean z) {
            if (z) {
                int[] iArr = {i};
                readUtf8Len(bArr, iArr);
                int utf8Len = readUtf8Len(bArr, iArr);
                if (iArr[0] + utf8Len > bArr.length) {
                    throw new IllegalArgumentException("utf8 string out of bounds at " + i);
                }
                return new String(bArr, iArr[0], utf8Len, Arsc.UTF8);
            }
            int iU16 = Arsc.u16(bArr, i);
            int i2 = i + 2;
            if ((32768 & iU16) != 0) {
                iU16 = ((iU16 & 32767) << 16) | Arsc.u16(bArr, i2);
                i2 += 2;
            }
            if ((iU16 * 2) + i2 > bArr.length) {
                throw new IllegalArgumentException("utf16 string out of bounds at " + i);
            }
            char[] cArr = new char[iU16];
            for (int i3 = 0; i3 < iU16; i3++) {
                cArr[i3] = (char) Arsc.u16(bArr, (i3 * 2) + i2);
            }
            return new String(cArr);
        }

        private static int readUtf8Len(byte[] bArr, int[] iArr) {
            int i = iArr[0];
            iArr[0] = i + 1;
            int i2 = bArr[i] & 255;
            if ((i2 & 128) != 0) {
                int i3 = (i2 & CertificateBody.profileType) << 8;
                int i4 = iArr[0];
                iArr[0] = i4 + 1;
                return i3 | (bArr[i4] & 255);
            }
            return i2;
        }

        byte[] encode(List<String> list, boolean z) {
            int i;
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            int size = list.size();
            int[] iArr = new int[size];
            for (int i2 = 0; i2 < list.size(); i2++) {
                iArr[i2] = byteArrayOutputStream.size();
                writeString(byteArrayOutputStream, list.get(i2), this.utf8);
            }
            int size2 = ((list.size() + this.styleOffsets.length) * 4) + 28;
            int size3 = byteArrayOutputStream.size() + size2;
            if (this.styleOffsets.length <= 0) {
                i = 0;
            } else {
                int iAlign4 = Arsc.align4(size3);
                i = iAlign4;
                size3 = this.styleData.length + iAlign4;
            }
            int iAlign5 = Arsc.align4(size3);
            byte[] bArr = new byte[iAlign5];
            Arsc.put16(bArr, 0, 1);
            Arsc.put16(bArr, 2, 28);
            Arsc.put32(bArr, 4, iAlign5);
            Arsc.put32(bArr, 8, list.size());
            Arsc.put32(bArr, 12, this.styleOffsets.length);
            int i3 = this.flags;
            if (z) {
                i3 &= -2;
            }
            Arsc.put32(bArr, 16, i3);
            Arsc.put32(bArr, 20, size2);
            Arsc.put32(bArr, 24, i);
            for (int i4 = 0; i4 < size; i4++) {
                Arsc.put32(bArr, (i4 * 4) + 28, iArr[i4]);
            }
            for (int i5 = 0; i5 < this.styleOffsets.length; i5++) {
                Arsc.put32(bArr, ((size + i5) * 4) + 28, this.styleOffsets[i5]);
            }
            byte[] byteArray = byteArrayOutputStream.toByteArray();
            System.arraycopy(byteArray, 0, bArr, size2, byteArray.length);
            if (i > 0) {
                System.arraycopy(this.styleData, 0, bArr, i, this.styleData.length);
            }
            return bArr;
        }

        private static void writeString(ByteArrayOutputStream byteArrayOutputStream, String str, boolean z) {
            if (z) {
                byte[] bytes = str.getBytes(Arsc.UTF8);
                writeUtf8Len(byteArrayOutputStream, str.length());
                writeUtf8Len(byteArrayOutputStream, bytes.length);
                byteArrayOutputStream.write(bytes, 0, bytes.length);
                byteArrayOutputStream.write(0);
                return;
            }
            int length = str.length();
            if (length >= 32768) {
                writeU16(byteArrayOutputStream, 32768 | (length >> 16));
                writeU16(byteArrayOutputStream, 65535 & length);
            } else {
                writeU16(byteArrayOutputStream, length);
            }
            for (int i = 0; i < length; i++) {
                writeU16(byteArrayOutputStream, str.charAt(i));
            }
            writeU16(byteArrayOutputStream, 0);
        }

        private static void writeUtf8Len(ByteArrayOutputStream byteArrayOutputStream, int i) {
            if (i >= 32768) {
                throw new IllegalArgumentException("string too long for UTF-8 pool (" + i + " >= 32768)");
            }
            if (i >= 128) {
                byteArrayOutputStream.write(128 | (i >> 8));
                byteArrayOutputStream.write(i & 255);
            } else {
                byteArrayOutputStream.write(i);
            }
        }

        private static void writeU16(ByteArrayOutputStream byteArrayOutputStream, int i) {
            byteArrayOutputStream.write(i & 255);
            byteArrayOutputStream.write((i >> 8) & 255);
        }
    }

    static int u16(byte[] bArr, int i) {
        return ((bArr[i + 1] & 255) << 8) | (bArr[i] & 255);
    }

    static int i32(byte[] bArr, int i) {
        return (bArr[i + 3] << 24) | (bArr[i] & 255) | ((bArr[i + 1] & 255) << 8) | ((bArr[i + 2] & 255) << 16);
    }

    static void put16(byte[] bArr, int i, int i2) {
        bArr[i] = (byte) i2;
        bArr[i + 1] = (byte) (i2 >> 8);
    }

    static void put32(byte[] bArr, int i, int i2) {
        bArr[i] = (byte) i2;
        bArr[i + 1] = (byte) (i2 >> 8);
        bArr[i + 2] = (byte) (i2 >> 16);
        bArr[i + 3] = (byte) (i2 >> 24);
    }

    static int align4(int i) {
        return (i + 3) & (-4);
    }
}
