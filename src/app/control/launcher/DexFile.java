/* M1 provenance: exact-patch-java. Verbatim from patches/src/DexFile.java. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.Adler32;

/**
 * Pure-Java dex parser + in-place patch editor (new in
 * 3.151). No dexlib/smali library is bundled in Control, and
 * bundling one was judged not clean for this build (size,
 * method count, license notices), so this is the honest
 * tier: browse/search classes across classes*.dex, inspect
 * superclass/interfaces/fields/methods/strings, list method
 * instructions with common opcodes decoded, and apply
 * in-place patches — string constant edit (same-or-shorter
 * MUTF-8, longer refused by name), method return presets
 * (true/false/0/null/void), nop-out an invoke — with dex
 * header SHA-1 + Adler32 fixups and mandatory re-parse
 * verification before anything is staged. Full smali text
 * editing is NOT in this tier; it would take bundling
 * dexlib2 + the smali assembler as an extra dex.
 *
 * In-place means untouched regions stay byte-identical
 * outside the patched instruction/string bytes and the
 * 24 header checksum/signature bytes.
 */
public final class DexFile {

    public final byte[] bytes;
    public final int stringCount;
    public final int typeCount;
    public final int protoCount;
    public final int fieldCount;
    public final int methodCount;
    public final int classCount;

    private final int stringIdsOff;
    private final int typeIdsOff;
    private final int protoIdsOff;
    private final int fieldIdsOff;
    private final int methodIdsOff;
    private final int classDefsOff;

    public static final class FieldInfo {
        public String name;
        public String type;
        public int accessFlags;
        public boolean isStatic;
        public String staticValue;
    }

    public static final class MethodInfo {
        public String name;
        public String proto;
        public int accessFlags;
        public int codeOff;
        public boolean isDirect;
    }

    public static final class ClassInfo {
        public String name;
        public String superclass;
        public final List<String> interfaces =
                new ArrayList<>();
        public int accessFlags;
        public int annotationsOff;
        public final List<FieldInfo> fields = new ArrayList<>();
        public final List<MethodInfo> methods =
                new ArrayList<>();
    }

    public static final class Insn {
        public int offset;      // byte offset in dex
        public int codeUnitOff; // offset within insns
        public int opcode;
        public int lengthUnits;
        public String text;
    }

    private DexFile(byte[] bytes) throws Exception {
        this.bytes = bytes;
        if (bytes.length < 112
                || bytes[0] != 'd' || bytes[1] != 'e'
                || bytes[2] != 'x' || bytes[3] != '\n') {
            throw new Exception("not a dex file (bad magic)");
        }
        stringCount = u32(56);
        stringIdsOff = u32(60);
        typeCount = u32(64);
        typeIdsOff = u32(68);
        protoCount = u32(72);
        protoIdsOff = u32(76);
        fieldCount = u32(80);
        fieldIdsOff = u32(84);
        methodCount = u32(88);
        methodIdsOff = u32(92);
        classCount = u32(96);
        classDefsOff = u32(100);
        checkRange(stringIdsOff, stringCount * 4, "string_ids");
        checkRange(typeIdsOff, typeCount * 4, "type_ids");
        checkRange(fieldIdsOff, fieldCount * 8, "field_ids");
        checkRange(methodIdsOff, methodCount * 8, "method_ids");
        checkRange(classDefsOff, classCount * 32, "class_defs");
    }

    public static DexFile parse(byte[] bytes) throws Exception {
        return new DexFile(bytes);
    }

    private void checkRange(int off, int len, String what)
            throws Exception {
        if (off < 0 || len < 0
                || (long) off + len > bytes.length) {
            throw new Exception(what + " out of range");
        }
    }

    private int u16(int off) {
        return (bytes[off] & 0xFF)
                | ((bytes[off + 1] & 0xFF) << 8);
    }

    private int u32(int off) {
        return (bytes[off] & 0xFF)
                | ((bytes[off + 1] & 0xFF) << 8)
                | ((bytes[off + 2] & 0xFF) << 16)
                | ((bytes[off + 3] & 0xFF) << 24);
    }

    private int uleb(int[] cursor) {
        int result = 0;
        int shift = 0;
        while (true) {
            int b = bytes[cursor[0]++] & 0xFF;
            result |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) return result;
            shift += 7;
        }
    }

    // ---- strings / types / protos ----

    public String stringAt(int index) {
        if (index < 0 || index >= stringCount) {
            return "<string " + index + ">";
        }
        int off = u32(stringIdsOff + index * 4);
        int[] cursor = {off};
        uleb(cursor); // utf16 length
        int start = cursor[0];
        int end = start;
        while (end < bytes.length && bytes[end] != 0) end++;
        return new String(bytes, start, end - start,
                StandardCharsets.UTF_8);
    }

    /** Byte range [start,end) of a string's MUTF-8 data. */
    private int[] stringDataRange(int index) {
        int off = u32(stringIdsOff + index * 4);
        int[] cursor = {off};
        uleb(cursor);
        int start = cursor[0];
        int end = start;
        while (end < bytes.length && bytes[end] != 0) end++;
        return new int[]{off, start, end};
    }

    public String typeAt(int index) {
        if (index < 0 || index >= typeCount) {
            return "<type " + index + ">";
        }
        return prettyType(stringAt(
                u32(typeIdsOff + index * 4)));
    }

    public static String prettyType(String descriptor) {
        if (descriptor == null) return "?";
        int dims = 0;
        while (descriptor.startsWith("[")) {
            dims++;
            descriptor = descriptor.substring(1);
        }
        String base;
        switch (descriptor) {
            case "V": base = "void"; break;
            case "Z": base = "boolean"; break;
            case "B": base = "byte"; break;
            case "C": base = "char"; break;
            case "S": base = "short"; break;
            case "I": base = "int"; break;
            case "J": base = "long"; break;
            case "F": base = "float"; break;
            case "D": base = "double"; break;
            default:
                base = descriptor;
                if (base.startsWith("L") && base.endsWith(";")) {
                    base = base.substring(1, base.length() - 1)
                            .replace('/', '.');
                }
                break;
        }
        StringBuilder sb = new StringBuilder(base);
        for (int i = 0; i < dims; i++) sb.append("[]");
        return sb.toString();
    }

    private String protoAt(int index) {
        if (index < 0 || index >= protoCount) return "(?)";
        int off = protoIdsOff + index * 12;
        String returnType = typeAt(u32(off + 4));
        int paramsOff = u32(off + 8);
        StringBuilder sb = new StringBuilder("(");
        if (paramsOff != 0) {
            int size = u32(paramsOff);
            for (int i = 0; i < size; i++) {
                if (i > 0) sb.append(", ");
                sb.append(typeAt(u16(paramsOff + 4 + i * 2)));
            }
        }
        return sb.append(")").append(returnType).toString();
    }

    private String fieldRef(int index) {
        if (index < 0 || index >= fieldCount) {
            return "<field " + index + ">";
        }
        int off = fieldIdsOff + index * 8;
        return typeAt(u16(off)) + "."
                + stringAt(u32(off + 4)) + ":"
                + typeAt(u16(off + 2));
    }

    private String methodRef(int index) {
        if (index < 0 || index >= methodCount) {
            return "<method " + index + ">";
        }
        int off = methodIdsOff + index * 8;
        return typeAt(u16(off)) + "."
                + stringAt(u32(off + 4))
                + protoAt(u16(off + 2));
    }

    // ---- classes ----

    public List<String> classNames() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < classCount; i++) {
            names.add(typeAt(u32(classDefsOff + i * 32)));
        }
        return names;
    }

    public ClassInfo classInfo(int classIndex) throws Exception {
        int off = classDefsOff + classIndex * 32;
        ClassInfo info = new ClassInfo();
        info.name = typeAt(u32(off));
        info.accessFlags = u32(off + 4);
        int superclassIdx = u32(off + 8);
        info.superclass = superclassIdx == -1 ? null
                : typeAt(superclassIdx);
        int interfacesOff = u32(off + 12);
        if (interfacesOff != 0) {
            int size = u32(interfacesOff);
            for (int i = 0; i < size; i++) {
                info.interfaces.add(typeAt(
                        u16(interfacesOff + 4 + i * 2)));
            }
        }
        info.annotationsOff = u32(off + 20);
        int classDataOff = u32(off + 24);
        int staticValuesOff = u32(off + 28);
        List<String> staticValues = staticValuesOff == 0
                ? new ArrayList<String>()
                : parseEncodedArray(staticValuesOff);
        if (classDataOff == 0) return info;
        int[] cursor = {classDataOff};
        int staticFields = uleb(cursor);
        int instanceFields = uleb(cursor);
        int directMethods = uleb(cursor);
        int virtualMethods = uleb(cursor);
        int fieldIdx = 0;
        for (int i = 0; i < staticFields + instanceFields; i++) {
            fieldIdx += uleb(cursor);
            int access = uleb(cursor);
            FieldInfo field = new FieldInfo();
            int foff = fieldIdsOff + fieldIdx * 8;
            field.name = stringAt(u32(foff + 4));
            field.type = typeAt(u16(foff + 2));
            field.accessFlags = access;
            field.isStatic = i < staticFields;
            if (field.isStatic && i < staticValues.size()) {
                field.staticValue = staticValues.get(i);
            }
            info.fields.add(field);
        }
        int methodIdx = 0;
        for (int i = 0;
             i < directMethods + virtualMethods; i++) {
            if (i == directMethods) methodIdx = 0;
            methodIdx += uleb(cursor);
            int access = uleb(cursor);
            int codeOff = uleb(cursor);
            MethodInfo method = new MethodInfo();
            int moff = methodIdsOff + methodIdx * 8;
            method.name = stringAt(u32(moff + 4));
            method.proto = protoAt(u16(moff + 2));
            method.accessFlags = access;
            method.codeOff = codeOff;
            method.isDirect = i < directMethods;
            info.methods.add(method);
        }
        return info;
    }

    private List<String> parseEncodedArray(int off) {
        List<String> values = new ArrayList<>();
        int[] cursor = {off};
        int size = uleb(cursor);
        for (int i = 0; i < size; i++) {
            values.add(parseEncodedValue(cursor));
        }
        return values;
    }

    private String parseEncodedValue(int[] cursor) {
        int header = bytes[cursor[0]++] & 0xFF;
        int type = header & 0x1F;
        int arg = (header >> 5) & 0x7;
        int size = arg + 1;
        switch (type) {
            case 0x00: // byte
                return String.valueOf(
                        (byte) readEncoded(cursor, size, true));
            case 0x02: // short
                return String.valueOf(
                        (short) readEncoded(cursor, size, true));
            case 0x03: // char
                return "'" + (char) readEncoded(
                        cursor, size, false) + "'";
            case 0x04: // int
                return String.valueOf(
                        (int) readEncoded(cursor, size, true));
            case 0x06: // long
                return readEncoded(cursor, size, true) + "L";
            case 0x10: { // float
                long bits = readEncoded(cursor, size, false)
                        << ((4 - size) * 8);
                return Float.intBitsToFloat((int) bits) + "f";
            }
            case 0x11: { // double
                long bits = readEncoded(cursor, size, false)
                        << ((8 - size) * 8);
                return String.valueOf(
                        Double.longBitsToDouble(bits));
            }
            case 0x17: // string
                return "\"" + stringAt((int) readEncoded(
                        cursor, size, false)) + "\"";
            case 0x18: // type
                return typeAt((int) readEncoded(
                        cursor, size, false)) + ".class";
            case 0x19: // field
                return fieldRef((int) readEncoded(
                        cursor, size, false));
            case 0x1a: // method
                return methodRef((int) readEncoded(
                        cursor, size, false));
            case 0x1c: { // array
                int count = uleb(cursor);
                StringBuilder sb = new StringBuilder("{");
                for (int i = 0; i < count; i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(parseEncodedValue(cursor));
                }
                return sb.append("}").toString();
            }
            case 0x1d: { // annotation
                int typeIdx = uleb(cursor);
                int count = uleb(cursor);
                for (int i = 0; i < count; i++) {
                    uleb(cursor);
                    parseEncodedValue(cursor);
                }
                return "@" + typeAt(typeIdx);
            }
            case 0x1e:
                return "null";
            case 0x1f:
                return arg != 0 ? "true" : "false";
            default:
                cursor[0] += size;
                return "<value type 0x"
                        + Integer.toHexString(type) + ">";
        }
    }

    private long readEncoded(int[] cursor, int size,
                             boolean signExtend) {
        long value = 0;
        for (int i = 0; i < size; i++) {
            value |= (long) (bytes[cursor[0]++] & 0xFF)
                    << (i * 8);
        }
        if (signExtend && size < 8
                && (value & (1L << (size * 8 - 1))) != 0) {
            value |= -1L << (size * 8);
        }
        return value;
    }

    public static String accessString(int flags) {
        StringBuilder sb = new StringBuilder();
        if ((flags & 0x1) != 0) sb.append("public ");
        if ((flags & 0x2) != 0) sb.append("private ");
        if ((flags & 0x4) != 0) sb.append("protected ");
        if ((flags & 0x8) != 0) sb.append("static ");
        if ((flags & 0x10) != 0) sb.append("final ");
        if ((flags & 0x100) != 0) sb.append("native ");
        if ((flags & 0x400) != 0) sb.append("abstract ");
        if ((flags & 0x1000) != 0) sb.append("synthetic ");
        return sb.toString().trim();
    }

    // ---- instructions ----

    private static final int[] OPCODE_LENGTHS =
            buildOpcodeLengths();

    private static int[] buildOpcodeLengths() {
        int[] lengths = new int[256];
        Arrays.fill(lengths, 1);
        int[][] ranges = {
                {0x02, 0x02, 2}, {0x03, 0x03, 3},
                {0x05, 0x05, 2}, {0x06, 0x06, 3},
                {0x08, 0x08, 2}, {0x09, 0x09, 3},
                {0x13, 0x13, 2}, {0x14, 0x14, 3},
                {0x15, 0x16, 2}, {0x17, 0x17, 3},
                {0x18, 0x18, 5}, {0x19, 0x1c, 2},
                {0x1f, 0x26, 2}, {0x29, 0x29, 2},
                {0x2a, 0x2c, 3}, {0x2d, 0x3d, 2},
                {0x44, 0x6d, 2}, {0x6e, 0x72, 3},
                {0x74, 0x78, 3}, {0x90, 0xaf, 2},
                {0xd0, 0xe2, 2}, {0xfa, 0xfa, 4},
                {0xfb, 0xfb, 3}, {0xfc, 0xfd, 2},
        };
        for (int[] range : ranges) {
            for (int op = range[0]; op <= range[1]; op++) {
                lengths[op] = range[2];
            }
        }
        lengths[0x1b] = 3;
        lengths[0x24] = 3;
        lengths[0x25] = 3;
        lengths[0x26] = 3;
        return lengths;
    }

    public static int opcodeLength(int opcode) {
        return OPCODE_LENGTHS[opcode & 0xFF];
    }

    public static String opcodeName(int opcode) {
        switch (opcode) {
            case 0x00: return "nop";
            case 0x01: return "move";
            case 0x0a: return "move-result";
            case 0x0b: return "move-result-wide";
            case 0x0c: return "move-result-object";
            case 0x0d: return "move-exception";
            case 0x0e: return "return-void";
            case 0x0f: return "return";
            case 0x10: return "return-wide";
            case 0x11: return "return-object";
            case 0x12: return "const/4";
            case 0x13: return "const/16";
            case 0x14: return "const";
            case 0x15: return "const/high16";
            case 0x16: return "const-wide/16";
            case 0x17: return "const-wide/32";
            case 0x18: return "const-wide";
            case 0x19: return "const-wide/high16";
            case 0x1a: return "const-string";
            case 0x1b: return "const-string/jumbo";
            case 0x1c: return "const-class";
            case 0x1d: return "monitor-enter";
            case 0x1e: return "monitor-exit";
            case 0x1f: return "check-cast";
            case 0x20: return "instance-of";
            case 0x21: return "array-length";
            case 0x22: return "new-instance";
            case 0x23: return "new-array";
            case 0x24: return "filled-new-array";
            case 0x27: return "throw";
            case 0x28: return "goto";
            case 0x29: return "goto/16";
            case 0x2a: return "goto/32";
            case 0x2b: return "packed-switch";
            case 0x2c: return "sparse-switch";
            case 0x52: return "iget";
            case 0x54: return "iget-object";
            case 0x59: return "iput";
            case 0x5b: return "iput-object";
            case 0x60: return "sget";
            case 0x62: return "sget-object";
            case 0x67: return "sput";
            case 0x69: return "sput-object";
            case 0x6e: return "invoke-virtual";
            case 0x6f: return "invoke-super";
            case 0x70: return "invoke-direct";
            case 0x71: return "invoke-static";
            case 0x72: return "invoke-interface";
            case 0x74: return "invoke-virtual/range";
            case 0x75: return "invoke-super/range";
            case 0x76: return "invoke-direct/range";
            case 0x77: return "invoke-static/range";
            case 0x78: return "invoke-interface/range";
            default:
                if (opcode >= 0x32 && opcode <= 0x37) {
                    return "if-test";
                }
                if (opcode >= 0x38 && opcode <= 0x3d) {
                    return "if-testz";
                }
                if (opcode >= 0x44 && opcode <= 0x51) {
                    return "array-op";
                }
                if (opcode >= 0x7b && opcode <= 0x8f) {
                    return "unary-op";
                }
                if (opcode >= 0x90 && opcode <= 0xaf) {
                    return "binop";
                }
                if (opcode >= 0xb0 && opcode <= 0xcf) {
                    return "binop/2addr";
                }
                if (opcode >= 0xd0 && opcode <= 0xe2) {
                    return "binop/lit";
                }
                return "op_" + Integer.toHexString(opcode);
        }
    }

    public static boolean isInvoke(int opcode) {
        return (opcode >= 0x6e && opcode <= 0x72)
                || (opcode >= 0x74 && opcode <= 0x78)
                || opcode == 0xfa || opcode == 0xfb;
    }

    /** Code item header: registers/ins/outs/insns size. */
    public int[] codeHeader(int codeOff) {
        return new int[]{u16(codeOff), u16(codeOff + 2),
                u16(codeOff + 4), u32(codeOff + 12)};
    }

    public List<Insn> instructions(MethodInfo method) {
        List<Insn> out = new ArrayList<>();
        if (method.codeOff == 0) return out;
        int insnsSize = u32(method.codeOff + 12);
        int base = method.codeOff + 16;
        int unit = 0;
        while (unit < insnsSize) {
            int off = base + unit * 2;
            int unit0 = u16(off);
            int opcode = unit0 & 0xFF;
            // Payload pseudo-instructions.
            int length = opcodeLength(opcode);
            if (opcode == 0x00 && unit0 != 0) {
                int ident = (unit0 >> 8) & 0xFF;
                if (ident == 0x01) { // packed-switch payload
                    length = 4 + u16(off + 2) * 2;
                } else if (ident == 0x02) { // sparse
                    length = 2 + u16(off + 2) * 4;
                } else if (ident == 0x03) { // fill-array
                    int width = u16(off + 2);
                    int size = u32(off + 4);
                    length = 4 + (size * width + 1) / 2;
                }
            }
            Insn insn = new Insn();
            insn.offset = off;
            insn.codeUnitOff = unit;
            insn.opcode = opcode;
            insn.lengthUnits = length;
            insn.text = describeInsn(off, unit0, opcode);
            out.add(insn);
            unit += Math.max(1, length);
        }
        return out;
    }

    private String describeInsn(int off, int unit0, int opcode) {
        String name = opcodeName(opcode);
        int regA = (unit0 >> 8) & 0xF;
        int regB = (unit0 >> 12) & 0xF;
        switch (opcode) {
            case 0x12:
                return name + " v" + regA + ", "
                        + (regB > 7 ? regB - 16 : regB);
            case 0x1a:
                return name + " v" + ((unit0 >> 8) & 0xFF)
                        + ", \"" + stringAt(u16(off + 2))
                        + "\"";
            case 0x1c:
            case 0x1f:
            case 0x20:
            case 0x22:
                return name + " v" + ((unit0 >> 8) & 0xFF)
                        + ", " + typeAt(u16(off + 2));
            case 0x52:
            case 0x54:
            case 0x59:
            case 0x5b:
            case 0x60:
            case 0x62:
            case 0x67:
            case 0x69:
                return name + " " + fieldRef(u16(off + 2));
            default:
                if (isInvoke(opcode)) {
                    return name + " "
                            + methodRef(u16(off + 2));
                }
                return name;
        }
    }

    // ---- structured refs (3.159 receiver tracing) ----

    /** Reference index operand of an invoke/field/type insn. */
    public int insnRefIndex(Insn insn) {
        return u16(insn.offset + 2);
    }

    /** [class, name, proto] for a method_ids index. */
    public String[] methodRefParts(int index) {
        if (index < 0 || index >= methodCount) {
            return new String[]{"<method " + index + ">",
                    "?", "(?)void"};
        }
        int off = methodIdsOff + index * 8;
        return new String[]{typeAt(u16(off)),
                stringAt(u32(off + 4)),
                protoAt(u16(off + 2))};
    }

    /** [class, name, type] for a field_ids index. */
    public String[] fieldRefParts(int index) {
        if (index < 0 || index >= fieldCount) {
            return new String[]{"<field " + index + ">",
                    "?", "?"};
        }
        int off = fieldIdsOff + index * 8;
        return new String[]{typeAt(u16(off)),
                stringAt(u32(off + 4)),
                typeAt(u16(off + 2))};
    }

    /** String value of a const-string insn, else null. */
    public String constStringValue(Insn insn) {
        if (insn.opcode == 0x1a) {
            return stringAt(u16(insn.offset + 2));
        }
        if (insn.opcode == 0x1b) {
            return stringAt(u32(insn.offset + 2));
        }
        return null;
    }

    /** Strings referenced by const-string in a method. */
    public List<Integer> methodStringIndexes(
            MethodInfo method) {
        List<Integer> indexes = new ArrayList<>();
        for (Insn insn : instructions(method)) {
            if (insn.opcode == 0x1a) {
                indexes.add(u16(insn.offset + 2));
            }
        }
        return indexes;
    }

    // ---- patches (return new verified bytes) ----

    /**
     * Edit a string constant in place. New MUTF-8 must fit
     * the old byte length; longer is refused (appending would
     * need section rebuild — dexlib territory).
     */
    public byte[] patchString(int stringIndex, String newValue)
            throws Exception {
        byte[] encoded = newValue.getBytes(
                StandardCharsets.UTF_8);
        int[] range = stringDataRange(stringIndex);
        int oldLength = range[2] - range[1];
        if (encoded.length > oldLength) {
            throw new Exception("new string is "
                    + encoded.length + " bytes, old slot is "
                    + oldLength + " — longer strings need a "
                    + "dex rebuild (smali/dexlib tier, not "
                    + "bundled). Shorten it or keep the length.");
        }
        int prefixWidth = range[1] - range[0];
        byte[] prefix = encodeUleb(newValue.length());
        if (prefix.length != prefixWidth) {
            throw new Exception("utf16 length prefix width "
                    + "changes (" + prefixWidth + " -> "
                    + prefix.length + ") — in-place edit "
                    + "refused; keep a similar length.");
        }
        byte[] out = bytes.clone();
        Arrays.fill(out, range[0], range[2] + 1, (byte) 0);
        System.arraycopy(prefix, 0, out, range[0],
                prefix.length);
        System.arraycopy(encoded, 0, out, range[1],
                encoded.length);
        out[range[1] + encoded.length] = 0;
        return finishPatch(out);
    }

    private static byte[] encodeUleb(int value) {
        byte[] tmp = new byte[5];
        int count = 0;
        int remaining = value;
        do {
            int b = remaining & 0x7F;
            remaining >>>= 7;
            if (remaining != 0) b |= 0x80;
            tmp[count++] = (byte) b;
        } while (remaining != 0);
        return Arrays.copyOf(tmp, count);
    }

    public enum ReturnPreset { TRUE, FALSE, ZERO, NULL, VOID }

    /**
     * Replace a method body with a return preset, nopping
     * the rest. Needs at least 1 register for value presets
     * and 2 code units of body.
     */
    public byte[] patchReturn(MethodInfo method,
                              ReturnPreset preset)
            throws Exception {
        if (method.codeOff == 0) {
            throw new Exception("method has no code "
                    + "(abstract/native)");
        }
        int[] header = codeHeader(method.codeOff);
        int registers = header[0];
        int insnsSize = header[3];
        if (preset != ReturnPreset.VOID && registers < 1) {
            throw new Exception("method has no registers "
                    + "for a value return");
        }
        if (insnsSize < 2 && preset != ReturnPreset.VOID) {
            throw new Exception("method body too small ("
                    + insnsSize + " code units)");
        }
        byte[] out = bytes.clone();
        int base = method.codeOff + 16;
        for (int i = 0; i < insnsSize * 2; i++) {
            out[base + i] = 0;
        }
        if (preset == ReturnPreset.VOID) {
            out[base] = 0x0e; // return-void
        } else {
            int value = preset == ReturnPreset.TRUE ? 1 : 0;
            out[base] = 0x12; // const/4 v0, value
            out[base + 1] = (byte) (value << 4);
            out[base + 2] = (byte) (preset
                    == ReturnPreset.NULL ? 0x11 : 0x0f);
            out[base + 3] = 0; // v0
        }
        return finishPatch(out);
    }

    /** Nop out one invoke instruction in place. */
    public byte[] patchNopInvoke(MethodInfo method,
                                 int codeUnitOff)
            throws Exception {
        for (Insn insn : instructions(method)) {
            if (insn.codeUnitOff == codeUnitOff) {
                if (!isInvoke(insn.opcode)) {
                    throw new Exception("instruction at +"
                            + codeUnitOff + " is "
                            + opcodeName(insn.opcode)
                            + ", not an invoke");
                }
                byte[] out = bytes.clone();
                Arrays.fill(out, insn.offset,
                        insn.offset + insn.lengthUnits * 2,
                        (byte) 0);
                return finishPatch(out);
            }
        }
        throw new Exception("no instruction at +"
                + codeUnitOff);
    }

    /**
     * Fix header signature/checksum, then re-parse and check
     * counts and header validity. Never returns unverified
     * bytes.
     */
    private byte[] finishPatch(byte[] out) throws Exception {
        fixHeader(out);
        DexFile reparsed = DexFile.parse(out);
        if (reparsed.classCount != classCount
                || reparsed.methodCount != methodCount
                || reparsed.stringCount != stringCount) {
            throw new Exception("patched dex re-parse count "
                    + "mismatch — refusing to stage");
        }
        if (!headerValid(out)) {
            throw new Exception("patched dex header checksum "
                    + "invalid — refusing to stage");
        }
        return out;
    }

    public static void fixHeader(byte[] dex) throws Exception {
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        sha1.update(dex, 32, dex.length - 32);
        byte[] signature = sha1.digest();
        System.arraycopy(signature, 0, dex, 12, 20);
        Adler32 adler = new Adler32();
        adler.update(dex, 12, dex.length - 12);
        long checksum = adler.getValue();
        dex[8] = (byte) checksum;
        dex[9] = (byte) (checksum >> 8);
        dex[10] = (byte) (checksum >> 16);
        dex[11] = (byte) (checksum >> 24);
    }

    public static boolean headerValid(byte[] dex) {
        try {
            MessageDigest sha1 =
                    MessageDigest.getInstance("SHA-1");
            sha1.update(dex, 32, dex.length - 32);
            byte[] signature = sha1.digest();
            for (int i = 0; i < 20; i++) {
                if (dex[12 + i] != signature[i]) return false;
            }
            Adler32 adler = new Adler32();
            adler.update(dex, 12, dex.length - 12);
            long stored = (dex[8] & 0xFFL)
                    | ((dex[9] & 0xFFL) << 8)
                    | ((dex[10] & 0xFFL) << 16)
                    | ((dex[11] & 0xFFL) << 24);
            return stored == adler.getValue();
        } catch (Exception e) {
            return false;
        }
    }
}
