/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ElfSo {
    public final byte[] bytes;
    public final boolean is64;
    public final boolean littleEndian;
    public final int machine;
    public final List<Section> sections = new ArrayList();
    public final int type;

    public static final class FoundString {
        public int byteLength;
        public int offset;
        public String text;
        public boolean utf16;
    }

    public static final class Section {
        public long addr;
        public String name;
        public long offset;
        public long size;
        public long type;
    }

    private ElfSo(byte[] bArr, boolean z, boolean z2, int i, int i2) {
        this.bytes = bArr;
        this.is64 = z;
        this.littleEndian = z2;
        this.machine = i;
        this.type = i2;
    }

    public static boolean isElf(byte[] bArr) {
        return bArr != null && bArr.length >= 16 && bArr[0] == 127 && bArr[1] == 69 && bArr[2] == 76 && bArr[3] == 70;
    }

    public static ElfSo parse(byte[] bArr) {
        if (!isElf(bArr)) {
            throw new IllegalArgumentException("not an ELF file (no \\x7fELF magic)");
        }
        boolean z = bArr[4] == 2;
        boolean z2 = bArr[5] != 2;
        ElfSo elfSo = new ElfSo(bArr, z, z2, (int) u16(bArr, z2, 18), (int) u16(bArr, z2, 16));
        elfSo.parseSections();
        return elfSo;
    }

    public String machineName() {
        switch (this.machine) {
            case 3:
                return "x86";
            case 40:
                return "ARM";
            case 62:
                return "x86-64";
            case 183:
                return "AArch64";
            case 243:
                return "RISC-V";
            default:
                return "machine " + this.machine;
        }
    }

    public String typeName() {
        switch (this.type) {
            case 1:
                return "relocatable";
            case 2:
                return "executable";
            case 3:
                return "shared object";
            default:
                return "type " + this.type;
        }
    }

    private void parseSections() {
        long j;
        long j2;
        try {
            long jU64 = this.is64 ? u64(40L) : u32(32L);
            int iU16 = (int) u16(this.is64 ? 58L : 46L);
            int iU17 = (int) u16(this.is64 ? 60L : 48L);
            int iU18 = (int) u16(this.is64 ? 62L : 50L);
            if (jU64 <= 0 || iU16 <= 0 || iU17 <= 0 || iU17 > 4096 || iU17 == 0) {
                return;
            }
            ArrayList arrayList = new ArrayList();
            ArrayList arrayList2 = new ArrayList();
            for (int i = 0; i < iU17; i++) {
                long j3 = iU16;
                long j4 = (((long) i) * j3) + jU64;
                if (j3 + j4 > this.bytes.length) {
                    break;
                }
                Section section = new Section();
                arrayList2.add(Long.valueOf(u32(j4)));
                if (this.is64) {
                    section.type = u32(j4 + 4);
                    section.addr = u64(16 + j4);
                    section.offset = u64(24 + j4);
                    section.size = u64(j4 + 32);
                } else {
                    section.type = u32(j4 + 4);
                    section.addr = u32(12 + j4);
                    section.offset = u32(16 + j4);
                    section.size = u32(j4 + 20);
                }
                arrayList.add(section);
            }
            if (iU18 >= 0 && iU18 < arrayList.size()) {
                j = ((Section) arrayList.get(iU18)).offset;
                j2 = ((Section) arrayList.get(iU18)).size;
            } else {
                j = 0;
                j2 = 0;
            }
            for (int i2 = 0; i2 < arrayList.size(); i2++) {
                Section section2 = (Section) arrayList.get(i2);
                section2.name = cstr(((Long) arrayList2.get(i2)).longValue() + j, j + j2);
                if (section2.name == null || section2.name.isEmpty()) {
                    section2.name = "(section " + i2 + ")";
                }
                this.sections.add(section2);
            }
        } catch (Exception e) {
        }
    }

    private String cstr(long j, long j2) {
        if (j < 0 || j >= this.bytes.length) {
            return null;
        }
        long length = this.bytes.length;
        if (j2 <= j) {
            j2 = this.bytes.length;
        }
        int iMin = (int) Math.min(length, j2);
        int i = (int) j;
        int i2 = i;
        while (i2 < iMin && this.bytes[i2] != 0) {
            i2++;
        }
        return new String(this.bytes, i, i2 - i, StandardCharsets.UTF_8);
    }

    public List<FoundString> strings(String str, int i) {
        ArrayList arrayList = new ArrayList();
        String lowerCase = str == null ? "" : str.toLowerCase();
        int i2 = 0;
        int i3 = 0;
        while (i3 < this.bytes.length && arrayList.size() < i) {
            if (printable(this.bytes[i3])) {
                int i4 = i3;
                while (i4 < this.bytes.length && printable(this.bytes[i4])) {
                    i4++;
                }
                int i5 = i4 - i3;
                if (i5 >= 4) {
                    String str2 = new String(this.bytes, i3, i5, StandardCharsets.US_ASCII);
                    if (lowerCase.isEmpty() || str2.toLowerCase().contains(lowerCase)) {
                        FoundString foundString = new FoundString();
                        foundString.offset = i3;
                        foundString.text = str2;
                        foundString.utf16 = false;
                        foundString.byteLength = i5;
                        arrayList.add(foundString);
                    }
                }
                i3 = i4;
            } else {
                i3++;
            }
        }
        while (true) {
            int i6 = i2 + 1;
            if (i6 >= this.bytes.length || arrayList.size() >= i) {
                break;
            }
            if (printable(this.bytes[i2]) && this.bytes[i6] == 0) {
                StringBuilder sb = new StringBuilder();
                int i7 = i2;
                while (true) {
                    int i8 = i7 + 1;
                    if (i8 >= this.bytes.length || !printable(this.bytes[i7]) || this.bytes[i8] != 0) {
                        break;
                    }
                    sb.append((char) this.bytes[i7]);
                    i7 += 2;
                }
                if (sb.length() >= 4) {
                    String string = sb.toString();
                    if (lowerCase.isEmpty() || string.toLowerCase().contains(lowerCase)) {
                        FoundString foundString2 = new FoundString();
                        foundString2.offset = i2;
                        foundString2.text = string;
                        foundString2.utf16 = true;
                        foundString2.byteLength = sb.length() * 2;
                        arrayList.add(foundString2);
                    }
                }
                i2 = i7;
            } else {
                i2 = i6;
            }
        }
        arrayList.sort(new Comparator() { // from class: app.control.launcher.ElfSo$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Integer.compare(((ElfSo.FoundString) obj).offset, ((ElfSo.FoundString) obj2).offset);
            }
        });
        return arrayList;
    }

    private static boolean printable(byte b) {
        return b >= 32 && b < 127;
    }

    public byte[] patchString(FoundString foundString, String str) {
        byte[] bytes;
        if (foundString.utf16) {
            bytes = str.getBytes(StandardCharsets.UTF_16LE);
        } else {
            bytes = str.getBytes(StandardCharsets.US_ASCII);
        }
        if (bytes.length > foundString.byteLength) {
            throw new IllegalArgumentException("new text is " + bytes.length + " bytes, old slot is " + foundString.byteLength + " — in-place patching cannot grow a string (headers and relocations point at fixed offsets). Use same-or-shorter text.");
        }
        byte[] bArr = (byte[]) this.bytes.clone();
        int i = 0;
        while (i < foundString.byteLength) {
            bArr[foundString.offset + i] = i < bytes.length ? bytes[i] : (byte) 0;
            i++;
        }
        return bArr;
    }

    public byte[] patchHex(int i, byte[] bArr) {
        if (i < 0 || bArr == null || bArr.length == 0 || bArr.length + i > this.bytes.length) {
            throw new IllegalArgumentException("patch range 0x" + Integer.toHexString(i) + " +" + (bArr != null ? bArr.length : 0) + " is outside the file (" + this.bytes.length + " bytes)");
        }
        byte[] bArr2 = (byte[]) this.bytes.clone();
        System.arraycopy(bArr, 0, bArr2, i, bArr.length);
        return bArr2;
    }

    public static byte[] parseHex(String str) {
        String strReplaceAll = str.replaceAll("[^0-9a-fA-F]", "");
        if (strReplaceAll.isEmpty() || strReplaceAll.length() % 2 != 0) {
            throw new IllegalArgumentException("hex must be whole bytes, e.g. 90 90 or 1f2003d5");
        }
        int length = strReplaceAll.length() / 2;
        byte[] bArr = new byte[length];
        for (int i = 0; i < length; i++) {
            int i2 = i * 2;
            bArr[i] = (byte) Integer.parseInt(strReplaceAll.substring(i2, i2 + 2), 16);
        }
        return bArr;
    }

    public String hexDump(int i, int i2) {
        int iMax = Math.max(0, i - (i % 16));
        int iMin = Math.min(this.bytes.length, i2 + iMax);
        StringBuilder sb = new StringBuilder();
        while (iMax < iMin) {
            sb.append(String.format("%08x  ", Integer.valueOf(iMax)));
            StringBuilder sb2 = new StringBuilder();
            for (int i3 = 0; i3 < 16; i3++) {
                int i4 = iMax + i3;
                if (i4 < iMin) {
                    sb.append(String.format("%02x ", Byte.valueOf(this.bytes[i4])));
                    sb2.append(printable(this.bytes[i4]) ? (char) this.bytes[i4] : '.');
                } else {
                    sb.append("   ");
                }
                if (i3 == 7) {
                    sb.append(' ');
                }
            }
            sb.append(" |").append((CharSequence) sb2).append("|\n");
            iMax += 16;
        }
        return sb.toString();
    }

    private long u16(long j) {
        return u16(this.bytes, this.littleEndian, (int) j);
    }

    private static long u16(byte[] bArr, boolean z, int i) {
        int i2 = bArr[i] & 255;
        int i3 = bArr[i + 1] & 255;
        return z ? (i3 << 8) | i2 : i3 | (i2 << 8);
    }

    private long u32(long j) {
        int i = (int) j;
        long j2 = 0;
        if (this.littleEndian) {
            for (int i2 = 3; i2 >= 0; i2--) {
                j2 = (j2 << 8) | ((long) (this.bytes[i + i2] & 255));
            }
        } else {
            for (int i3 = 0; i3 < 4; i3++) {
                j2 = (j2 << 8) | ((long) (this.bytes[i + i3] & 255));
            }
        }
        return j2;
    }

    private long u64(long j) {
        int i = (int) j;
        long j2 = 0;
        if (this.littleEndian) {
            for (int i2 = 7; i2 >= 0; i2--) {
                j2 = (j2 << 8) | ((long) (this.bytes[i + i2] & 255));
            }
        } else {
            for (int i3 = 0; i3 < 8; i3++) {
                j2 = (j2 << 8) | ((long) (this.bytes[i + i3] & 255));
            }
        }
        return j2;
    }
}
