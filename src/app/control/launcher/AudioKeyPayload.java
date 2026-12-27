/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import org.apache.commons.compress.harmony.pack200.PackingOptions;
import org.apache.commons.lang3.concurrent.AbstractCircuitBreaker;
import org.bouncycastle.asn1.eac.CertificateBody;

public final class AudioKeyPayload {
    public static final int KIND_ACK = 5;
    public static final int KIND_CHANNEL = 2;
    public static final int KIND_CHAT = 3;
    public static final int KIND_CONTACT = 1;
    public static final int KIND_FILE = 8;
    public static final int KIND_MESH = 4;
    public static final int KIND_PACKAGE = 7;
    public static final int MAX_MESH_ADDR = 24;
    public static final int MAX_MESH_TEXT = 32;
    public static final int MAX_PACKAGE_BYTES = 8192;
    public static final int MAX_SOUND_AVATAR_BYTES = 1000;
    public static final int MAX_SOUND_CHAT_NAME = 24;
    public static final int MAX_SOUND_LABEL = 16;
    public static final int MAX_SOUND_NAME = 16;
    public static final int MAX_TEXT = 64;
    public static final int PACKAGE_CHUNK_DATA = 75;
    public static final int ROAD_LAN = 2;
    public static final int ROAD_P2P = 1;
    public static final int SOUND_FILE_MAGIC0 = 67;
    public static final int SOUND_FILE_MAGIC1 = 70;

    public static final class Decoded {
        public byte[] ackTag;
        public byte[] dm;
        public byte[] encPub;
        public byte[] key;
        public boolean keyed;
        public int kind;
        public int number;
        public String pass;
        public int pkgCount;
        public int pkgCrc;
        public byte[] pkgData;
        public int pkgId;
        public int pkgIndex;
        public int pkgTotal;
        public boolean priv;
        public byte[] pub;
        public int road;
        public int soundChannelCount;
        public boolean soundExchange;
        public SoundPackage soundPackage;
        public boolean soundReply;
        public String ssid;
        public String name = "";
        public String callNumber = "";
        public String label = "";
        public String hostName = "";
        public String address = "";
        public String channelId = "";
        public String channelName = "";
    }

    public static final class SoundPackage {
        public byte[] avatarBytes;
        public byte[] encPub;
        public String fullName = "";
        public final List<String> websites = new ArrayList();
        public String notes = "";
        public final List<Decoded> channels = new ArrayList();
    }

    public static boolean isKnownKind(int i) {
        return i == 1 || i == 2 || i == 3 || i == 4 || i == 5 || i == 7 || i == 8;
    }

    private AudioKeyPayload() {
    }

    private static byte[] textBytes(String str) {
        return textBytes(str, 64);
    }

    private static byte[] textBytes(String str, int i) {
        if (str == null) {
            str = "";
        }
        byte[] bytes = str.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= i) {
            return bytes;
        }
        while (i > 0 && (bytes[i] & 192) == 128) {
            i--;
        }
        byte[] bArr = new byte[i];
        System.arraycopy(bytes, 0, bArr, 0, i);
        return bArr;
    }

    private static byte[] key32(String str, boolean z) {
        if (str == null) {
            return null;
        }
        try {
            String strTrim = str.trim();
            if (z) {
                while (strTrim.length() % 4 != 0) {
                    strTrim = strTrim + "=";
                }
                byte[] bArrDecode = Base64.getUrlDecoder().decode(strTrim);
                if (bArrDecode.length == 32) {
                    return bArrDecode;
                }
                return null;
            }
            byte[] bArrDecode2 = Base64.getDecoder().decode(strTrim);
            if (bArrDecode2.length == 32) {
                return bArrDecode2;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] contact(String str, String str2, String str3) {
        return contact(str, str2, str3, null);
    }

    public static byte[] contact(String str, String str2, String str3, String str4) {
        byte[] bArrKey32 = key32(str2, true);
        byte[] bArrKey33 = key32(str3, false);
        byte[] bArrKey34 = null;
        if (bArrKey32 == null || bArrKey33 == null) {
            return null;
        }
        if (str4 != null) {
            bArrKey34 = key32(str4, true);
        }
        byte[] bArrTextBytes = textBytes(str);
        byte[] bArr = new byte[bArrTextBytes.length + 2 + 32 + 32 + (bArrKey34 == null ? 0 : 32)];
        bArr[0] = 1;
        bArr[1] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr, 2, bArrTextBytes.length);
        int length = 2 + bArrTextBytes.length;
        System.arraycopy(bArrKey32, 0, bArr, length, 32);
        int i = length + 32;
        System.arraycopy(bArrKey33, 0, bArr, i, 32);
        int i2 = i + 32;
        if (bArrKey34 != null) {
            System.arraycopy(bArrKey34, 0, bArr, i2, 32);
        }
        return bArr;
    }

    public static byte[] contactForSound(String str, String str2, String str3, String str4, int i, boolean z) {
        byte[] bArrKey32 = null;
        if (i < 0 || i > 50) {
            return null;
        }
        byte[] bArrKey33 = key32(str2, true);
        byte[] bArrKey34 = key32(str3, false);
        if (bArrKey33 == null || bArrKey34 == null) {
            return null;
        }
        if (str4 != null) {
            bArrKey32 = key32(str4, true);
        }
        byte[] bArrTextBytes = textBytes(str, 16);
        byte[] bArr = new byte[bArrTextBytes.length + 2 + 32 + 32 + (bArrKey32 == null ? 0 : 32) + 2];
        bArr[0] = 1;
        bArr[1] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr, 2, bArrTextBytes.length);
        int length = 2 + bArrTextBytes.length;
        System.arraycopy(bArrKey33, 0, bArr, length, 32);
        int i2 = length + 32;
        System.arraycopy(bArrKey34, 0, bArr, i2, 32);
        int i3 = i2 + 32;
        if (bArrKey32 != null) {
            System.arraycopy(bArrKey32, 0, bArr, i3, 32);
            i3 += 32;
        }
        int i4 = i3 + 1;
        bArr[i3] = -63;
        bArr[i4] = (byte) (i | (z ? 128 : 0));
        return bArr;
    }

    public static byte[] contactForPackage(String str, String str2, String str3, boolean z, int i, int i2) {
        if (i < 0 || i > 127) {
            return null;
        }
        byte[] bArrKey32 = key32(str2, true);
        byte[] bArrKey33 = key32(str3, false);
        if (bArrKey32 == null || bArrKey33 == null) {
            return null;
        }
        byte[] bArrTextBytes = textBytes(str, 16);
        byte[] bArr = new byte[bArrTextBytes.length + 2 + 64 + 4];
        bArr[0] = 1;
        bArr[1] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr, 2, bArrTextBytes.length);
        int length = 2 + bArrTextBytes.length;
        System.arraycopy(bArrKey32, 0, bArr, length, 32);
        int i3 = length + 32;
        System.arraycopy(bArrKey33, 0, bArr, i3, 32);
        int i4 = i3 + 32;
        int i5 = i4 + 1;
        bArr[i4] = -61;
        int i6 = i5 + 1;
        bArr[i5] = (byte) ((i & CertificateBody.profileType) | (z ? 128 : 0));
        bArr[i6] = (byte) ((i2 >> 8) & 255);
        bArr[i6 + 1] = (byte) (i2 & 255);
        return bArr;
    }

    public static byte[] buildSoundPackage(String str, String str2, byte[] bArr, List<String> list, String str3, List<Decoded> list2) {
        byte[] bArrKey32;
        int i;
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            if (str == null) {
                bArrKey32 = null;
            } else {
                bArrKey32 = key32(str, true);
            }
            int length = 0;
            if (bArrKey32 != null) {
                i = 1;
            } else {
                i = 0;
            }
            byteArrayOutputStream.write(i);
            if (bArrKey32 != null) {
                byteArrayOutputStream.write(bArrKey32);
            }
            if (str2 == null) {
                str2 = "";
            }
            byte[] bytes = str2.getBytes(StandardCharsets.UTF_8);
            if (bytes.length > 64) {
                return null;
            }
            byteArrayOutputStream.write(bytes.length);
            byteArrayOutputStream.write(bytes);
            if (bArr != null && bArr.length > 1000) {
                return null;
            }
            if (bArr != null) {
                length = bArr.length;
            }
            byteArrayOutputStream.write((length >> 8) & 255);
            byteArrayOutputStream.write(length & 255);
            if (length > 0) {
                byteArrayOutputStream.write(bArr);
            }
            if (list == null) {
                list = Collections.emptyList();
            }
            if (list.size() > 5) {
                return null;
            }
            byteArrayOutputStream.write(list.size());
            for (String str4 : list) {
                if (str4 == null) {
                    str4 = "";
                }
                byte[] bytes2 = str4.getBytes(StandardCharsets.UTF_8);
                if (bytes2.length > 200) {
                    return null;
                }
                byteArrayOutputStream.write(bytes2.length);
                byteArrayOutputStream.write(bytes2);
            }
            if (str3 == null) {
                str3 = "";
            }
            byte[] bytes3 = str3.getBytes(StandardCharsets.UTF_8);
            if (bytes3.length > 2000) {
                return null;
            }
            byteArrayOutputStream.write((bytes3.length >> 8) & 255);
            byteArrayOutputStream.write(bytes3.length & 255);
            byteArrayOutputStream.write(bytes3);
            if (list2 == null) {
                list2 = Collections.emptyList();
            }
            if (list2.size() > 50) {
                return null;
            }
            byteArrayOutputStream.write(list2.size());
            for (Decoded decoded : list2) {
                if (decoded != null && decoded.number >= 1 && decoded.number <= 50 && decoded.key != null && decoded.key.length == 32) {
                    byte[] bArrTextBytes = textBytes(decoded.label, 16);
                    byteArrayOutputStream.write(decoded.number);
                    byteArrayOutputStream.write(bArrTextBytes.length);
                    byteArrayOutputStream.write(bArrTextBytes);
                    byteArrayOutputStream.write(decoded.key);
                }
                return null;
            }
            byte[] byteArray = byteArrayOutputStream.toByteArray();
            if (byteArray.length <= 8192) {
                return byteArray;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] compressSoundPackage(byte[] bArr) {
        if (bArr == null || bArr.length == 0 || bArr.length > 8192) {
            return null;
        }
        try {
            int i = 1;
            Deflater deflater = new Deflater(9, true);
            deflater.setInput(bArr);
            deflater.finish();
            byte[] bArr2 = new byte[bArr.length + 64];
            int iDeflate = deflater.deflate(bArr2);
            deflater.end();
            boolean z = iDeflate > 0 && iDeflate + 3 < bArr.length + 3;
            if (!z) {
                iDeflate = bArr.length;
            }
            int i2 = iDeflate + 3;
            if (i2 > 8192) {
                return null;
            }
            byte[] bArr3 = new byte[i2];
            bArr3[0] = 67;
            bArr3[1] = 70;
            if (!z) {
                i = 0;
            }
            bArr3[2] = (byte) i;
            if (z) {
                bArr = bArr2;
            }
            System.arraycopy(bArr, 0, bArr3, 3, iDeflate);
            return bArr3;
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] buildSoundFile(String str, String str2, String str3, String str4, boolean z, byte[] bArr, List<String> list, String str5, List<Decoded> list2) {
        int i;
        int i2;
        try {
            byte[] bArrKey32 = key32(str2, true);
            int length = 0;
            byte[] bArrKey33 = key32(str3, false);
            if (bArrKey32 != null && bArrKey33 != null) {
                byte[] bArrKey34 = str4 == null ? null : key32(str4, true);
                if (bArr != null && bArr.length > 1000) {
                    return null;
                }
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                byteArrayOutputStream.write(1);
                if (z) {
                    i = 1;
                } else {
                    i = 0;
                }
                byteArrayOutputStream.write(i);
                byte[] bArrTextBytes = textBytes(str, 64);
                byteArrayOutputStream.write(bArrTextBytes.length);
                byteArrayOutputStream.write(bArrTextBytes);
                byteArrayOutputStream.write(bArrKey32);
                byteArrayOutputStream.write(bArrKey33);
                if (bArrKey34 != null) {
                    i2 = 1;
                } else {
                    i2 = 0;
                }
                byteArrayOutputStream.write(i2);
                if (bArrKey34 != null) {
                    byteArrayOutputStream.write(bArrKey34);
                }
                if (bArr != null) {
                    length = bArr.length;
                }
                byteArrayOutputStream.write((length >> 8) & 255);
                byteArrayOutputStream.write(length & 255);
                if (length > 0) {
                    byteArrayOutputStream.write(bArr);
                }
                if (list == null) {
                    list = Collections.emptyList();
                }
                if (list.size() > 5) {
                    return null;
                }
                byteArrayOutputStream.write(list.size());
                Iterator<String> it = list.iterator();
                while (true) {
                    String str6 = "";
                    if (it.hasNext()) {
                        String next = it.next();
                        if (next != null) {
                            str6 = next;
                        }
                        byte[] bytes = str6.getBytes(StandardCharsets.UTF_8);
                        if (bytes.length > 200) {
                            return null;
                        }
                        byteArrayOutputStream.write(bytes.length);
                        byteArrayOutputStream.write(bytes);
                    } else {
                        if (str5 == null) {
                            str5 = "";
                        }
                        byte[] bytes2 = str5.getBytes(StandardCharsets.UTF_8);
                        if (bytes2.length > 2000) {
                            return null;
                        }
                        byteArrayOutputStream.write((bytes2.length >> 8) & 255);
                        byteArrayOutputStream.write(bytes2.length & 255);
                        byteArrayOutputStream.write(bytes2);
                        if (list2 == null) {
                            list2 = Collections.emptyList();
                        }
                        if (list2.size() > 50) {
                            return null;
                        }
                        byteArrayOutputStream.write(list2.size());
                        for (Decoded decoded : list2) {
                            if (decoded != null && decoded.number >= 1 && decoded.number <= 50 && decoded.key != null && decoded.key.length == 32) {
                                byte[] bArrTextBytes2 = textBytes(decoded.label, 16);
                                byteArrayOutputStream.write(decoded.number);
                                byteArrayOutputStream.write(bArrTextBytes2.length);
                                byteArrayOutputStream.write(bArrTextBytes2);
                                byteArrayOutputStream.write(decoded.key);
                            }
                            return null;
                        }
                        byte[] byteArray = byteArrayOutputStream.toByteArray();
                        if (byteArray.length <= 8192) {
                            return compressSoundPackage(byteArray);
                        }
                        return null;
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static Decoded parseSoundFile(byte[] bArr) {
        int iNextByte;
        byte[] bArrTakeBytes;
        byte[] bArrTakeBytes2;
        byte[] bArrUnwrapSoundFile = unwrapSoundFile(bArr);
        if (bArrUnwrapSoundFile == null || bArrUnwrapSoundFile.length == 0 || bArrUnwrapSoundFile.length > 8192) {
            return null;
        }
        try {
            int[] iArr = {0};
            if (nextByte(bArrUnwrapSoundFile, iArr) != 1) {
                return null;
            }
            int iNextByte2 = nextByte(bArrUnwrapSoundFile, iArr);
            if ((iNextByte2 != 0 && iNextByte2 != 1) || (iNextByte = nextByte(bArrUnwrapSoundFile, iArr)) > 64) {
                return null;
            }
            byte[] bArrTakeBytes3 = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte);
            byte[] bArrTakeBytes4 = takeBytes(bArrUnwrapSoundFile, iArr, 32);
            byte[] bArrTakeBytes5 = takeBytes(bArrUnwrapSoundFile, iArr, 32);
            if (bArrTakeBytes3 != null && bArrTakeBytes4 != null && bArrTakeBytes5 != null) {
                Decoded decoded = new Decoded();
                decoded.kind = 1;
                decoded.name = new String(bArrTakeBytes3, StandardCharsets.UTF_8);
                decoded.pub = bArrTakeBytes4;
                decoded.dm = bArrTakeBytes5;
                decoded.soundExchange = true;
                decoded.soundReply = iNextByte2 == 1;
                SoundPackage soundPackage = new SoundPackage();
                soundPackage.fullName = decoded.name;
                int iNextByte3 = nextByte(bArrUnwrapSoundFile, iArr);
                if (iNextByte3 == 1) {
                    decoded.encPub = takeBytes(bArrUnwrapSoundFile, iArr, 32);
                    if (decoded.encPub == null) {
                        return null;
                    }
                    soundPackage.encPub = decoded.encPub;
                } else if (iNextByte3 != 0) {
                    return null;
                }
                int iNextByte4 = (nextByte(bArrUnwrapSoundFile, iArr) << 8) | nextByte(bArrUnwrapSoundFile, iArr);
                if (iNextByte4 > 1000) {
                    return null;
                }
                if (iNextByte4 > 0) {
                    soundPackage.avatarBytes = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte4);
                    if (soundPackage.avatarBytes == null) {
                        return null;
                    }
                }
                int iNextByte5 = nextByte(bArrUnwrapSoundFile, iArr);
                if (iNextByte5 > 5) {
                    return null;
                }
                for (int i = 0; i < iNextByte5; i++) {
                    int iNextByte6 = nextByte(bArrUnwrapSoundFile, iArr);
                    if (iNextByte6 > 200 || (bArrTakeBytes2 = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte6)) == null) {
                        return null;
                    }
                    soundPackage.websites.add(new String(bArrTakeBytes2, StandardCharsets.UTF_8));
                }
                int iNextByte7 = (nextByte(bArrUnwrapSoundFile, iArr) << 8) | nextByte(bArrUnwrapSoundFile, iArr);
                if (iNextByte7 > 2000 || (bArrTakeBytes = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte7)) == null) {
                    return null;
                }
                soundPackage.notes = new String(bArrTakeBytes, StandardCharsets.UTF_8);
                int iNextByte8 = nextByte(bArrUnwrapSoundFile, iArr);
                if (iNextByte8 > 50) {
                    return null;
                }
                for (int i2 = 0; i2 < iNextByte8; i2++) {
                    int iNextByte9 = nextByte(bArrUnwrapSoundFile, iArr);
                    int iNextByte10 = nextByte(bArrUnwrapSoundFile, iArr);
                    if (iNextByte9 >= 1 && iNextByte9 <= 50 && iNextByte10 <= 16) {
                        byte[] bArrTakeBytes6 = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte10);
                        byte[] bArrTakeBytes7 = takeBytes(bArrUnwrapSoundFile, iArr, 32);
                        if (bArrTakeBytes6 != null && bArrTakeBytes7 != null) {
                            Decoded decoded2 = new Decoded();
                            decoded2.kind = 2;
                            decoded2.number = iNextByte9;
                            decoded2.priv = true;
                            decoded2.label = new String(bArrTakeBytes6, StandardCharsets.UTF_8);
                            decoded2.key = bArrTakeBytes7;
                            soundPackage.channels.add(decoded2);
                        }
                        return null;
                    }
                    return null;
                }
                if (iArr[0] != bArrUnwrapSoundFile.length) {
                    return null;
                }
                decoded.soundPackage = soundPackage;
                decoded.callNumber = deriveCallNumber(decoded.pub);
                return decoded;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] unwrapSoundFile(byte[] bArr) {
        if (bArr == null || bArr.length == 0 || bArr.length > 8192) {
            return null;
        }
        if (bArr.length < 3 || (bArr[0] & 255) != 67 || (bArr[1] & 255) != 70) {
            return bArr;
        }
        int i = bArr[2] & 255;
        if (i == 0) {
            int length = bArr.length - 3;
            byte[] bArr2 = new byte[length];
            System.arraycopy(bArr, 3, bArr2, 0, length);
            return bArr2;
        }
        if (i != 1) {
            return null;
        }
        try {
            Inflater inflater = new Inflater(true);
            inflater.setInput(bArr, 3, bArr.length - 3);
            byte[] bArr3 = new byte[8193];
            int iInflate = inflater.inflate(bArr3);
            boolean zFinished = inflater.finished();
            inflater.end();
            if (zFinished && iInflate > 0 && iInflate <= 8192) {
                byte[] bArr4 = new byte[iInflate];
                System.arraycopy(bArr3, 0, bArr4, 0, iInflate);
                return bArr4;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static Decoded channelDecoded(int i, String str, String str2) {
        byte[] bArrKey32 = str2 == null ? null : key32(str2, false);
        if (i < 1 || i > 50 || bArrKey32 == null) {
            return null;
        }
        Decoded decoded = new Decoded();
        decoded.kind = 2;
        decoded.number = i;
        decoded.priv = true;
        if (str == null) {
            str = "";
        }
        decoded.label = str;
        decoded.key = bArrKey32;
        return decoded;
    }

    public static long crc32(byte[] bArr) {
        CRC32 crc32 = new CRC32();
        crc32.update(bArr);
        return crc32.getValue();
    }

    public static int packageId(byte[] bArr) {
        if (bArr == null) {
            return 0;
        }
        return (int) (crc32(bArr) & 65535);
    }

    public static List<byte[]> packageFrames(byte[] bArr) {
        int length;
        ArrayList arrayList = new ArrayList();
        if (bArr == null || bArr.length == 0 || bArr.length > 8192 || (length = ((bArr.length + 75) - 1) / 75) > 127) {
            return arrayList;
        }
        int iPackageId = packageId(bArr);
        int iCrc32 = (int) crc32(bArr);
        for (int i = 0; i < length; i++) {
            int i2 = i * 75;
            int iMin = Math.min(75, bArr.length - i2);
            byte[] bArr2 = new byte[iMin + 11];
            bArr2[0] = 7;
            bArr2[1] = (byte) ((iPackageId >> 8) & 255);
            bArr2[2] = (byte) (iPackageId & 255);
            bArr2[3] = (byte) i;
            bArr2[4] = (byte) length;
            bArr2[5] = (byte) ((bArr.length >> 8) & 255);
            bArr2[6] = (byte) (bArr.length & 255);
            bArr2[7] = (byte) ((iCrc32 >> 24) & 255);
            bArr2[8] = (byte) ((iCrc32 >> 16) & 255);
            bArr2[9] = (byte) ((iCrc32 >> 8) & 255);
            bArr2[10] = (byte) (iCrc32 & 255);
            System.arraycopy(bArr, i2, bArr2, 11, iMin);
            arrayList.add(bArr2);
        }
        return arrayList;
    }

    public static SoundPackage parseSoundPackage(byte[] bArr) {
        byte[] bArrTakeBytes;
        byte[] bArrTakeBytes2;
        byte[] bArrTakeBytes3;
        byte[] bArrUnwrapSoundFile = unwrapSoundFile(bArr);
        if (bArrUnwrapSoundFile == null || bArrUnwrapSoundFile.length == 0 || bArrUnwrapSoundFile.length > 8192) {
            return null;
        }
        try {
            int[] iArr = {0};
            SoundPackage soundPackage = new SoundPackage();
            int iNextByte = nextByte(bArrUnwrapSoundFile, iArr);
            if (iNextByte == 1) {
                soundPackage.encPub = takeBytes(bArrUnwrapSoundFile, iArr, 32);
                if (soundPackage.encPub == null) {
                    return null;
                }
            } else if (iNextByte != 0) {
                return null;
            }
            int iNextByte2 = nextByte(bArrUnwrapSoundFile, iArr);
            if (iNextByte2 > 64 || (bArrTakeBytes = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte2)) == null) {
                return null;
            }
            soundPackage.fullName = new String(bArrTakeBytes, StandardCharsets.UTF_8);
            int iNextByte3 = (nextByte(bArrUnwrapSoundFile, iArr) << 8) | nextByte(bArrUnwrapSoundFile, iArr);
            if (iNextByte3 > 1000) {
                return null;
            }
            if (iNextByte3 > 0) {
                soundPackage.avatarBytes = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte3);
                if (soundPackage.avatarBytes == null) {
                    return null;
                }
            }
            int iNextByte4 = nextByte(bArrUnwrapSoundFile, iArr);
            if (iNextByte4 > 5) {
                return null;
            }
            for (int i = 0; i < iNextByte4; i++) {
                int iNextByte5 = nextByte(bArrUnwrapSoundFile, iArr);
                if (iNextByte5 > 200 || (bArrTakeBytes3 = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte5)) == null) {
                    return null;
                }
                soundPackage.websites.add(new String(bArrTakeBytes3, StandardCharsets.UTF_8));
            }
            int iNextByte6 = (nextByte(bArrUnwrapSoundFile, iArr) << 8) | nextByte(bArrUnwrapSoundFile, iArr);
            if (iNextByte6 > 2000 || (bArrTakeBytes2 = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte6)) == null) {
                return null;
            }
            soundPackage.notes = new String(bArrTakeBytes2, StandardCharsets.UTF_8);
            int iNextByte7 = nextByte(bArrUnwrapSoundFile, iArr);
            if (iNextByte7 > 50) {
                return null;
            }
            for (int i2 = 0; i2 < iNextByte7; i2++) {
                int iNextByte8 = nextByte(bArrUnwrapSoundFile, iArr);
                int iNextByte9 = nextByte(bArrUnwrapSoundFile, iArr);
                if (iNextByte8 >= 1 && iNextByte8 <= 50 && iNextByte9 <= 16) {
                    byte[] bArrTakeBytes4 = takeBytes(bArrUnwrapSoundFile, iArr, iNextByte9);
                    byte[] bArrTakeBytes5 = takeBytes(bArrUnwrapSoundFile, iArr, 32);
                    if (bArrTakeBytes4 != null && bArrTakeBytes5 != null) {
                        Decoded decoded = new Decoded();
                        decoded.kind = 2;
                        decoded.number = iNextByte8;
                        decoded.priv = true;
                        decoded.label = new String(bArrTakeBytes4, StandardCharsets.UTF_8);
                        decoded.key = bArrTakeBytes5;
                        soundPackage.channels.add(decoded);
                    }
                    return null;
                }
                return null;
            }
            if (iArr[0] == bArrUnwrapSoundFile.length) {
                return soundPackage;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private static int nextByte(byte[] bArr, int[] iArr) {
        if (iArr[0] >= bArr.length) {
            throw new IllegalStateException();
        }
        int i = iArr[0];
        iArr[0] = i + 1;
        return bArr[i] & 255;
    }

    private static byte[] takeBytes(byte[] bArr, int[] iArr, int i) {
        if (i < 0 || iArr[0] + i > bArr.length) {
            return null;
        }
        byte[] bArr2 = new byte[i];
        System.arraycopy(bArr, iArr[0], bArr2, 0, i);
        iArr[0] = iArr[0] + i;
        return bArr2;
    }

    public static byte[] channelForSound(int i, boolean z, String str, String str2) {
        byte[] bArr = null;
        if (i < 1 || i > 50) {
            return null;
        }
        if (z) {
            byte[] bArrKey32 = key32(str2, false);
            if (bArrKey32 == null) {
                return null;
            }
            bArr = bArrKey32;
        }
        byte[] bArrTextBytes = textBytes(str, 16);
        byte[] bArr2 = new byte[bArrTextBytes.length + 4 + (z ? 32 : 0)];
        bArr2[0] = 2;
        bArr2[1] = (byte) i;
        bArr2[2] = z ? (byte) 1 : (byte) 0;
        bArr2[3] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr2, 4, bArrTextBytes.length);
        int length = 4 + bArrTextBytes.length;
        if (z) {
            System.arraycopy(bArr, 0, bArr2, length, 32);
        }
        return bArr2;
    }

    public static byte[] chatForSound(String str, String str2) {
        byte[] bArrKey32 = key32(str2, false);
        if (bArrKey32 == null) {
            return null;
        }
        byte[] bArrTextBytes = textBytes(str, 24);
        byte[] bArr = new byte[bArrTextBytes.length + 2 + 32];
        bArr[0] = 3;
        bArr[1] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr, 2, bArrTextBytes.length);
        System.arraycopy(bArrKey32, 0, bArr, 2 + bArrTextBytes.length, 32);
        return bArr;
    }

    public static byte[] ackTag(byte[] bArr, byte[] bArr2) {
        if (bArr == null || bArr2 == null || bArr.length != 32 || bArr2.length != 32) {
            return null;
        }
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            messageDigest.update(bArr);
            messageDigest.update(bArr2);
            messageDigest.update("control-sound-ack-v1".getBytes(StandardCharsets.US_ASCII));
            byte[] bArrDigest = messageDigest.digest();
            byte[] bArr3 = new byte[8];
            System.arraycopy(bArrDigest, 0, bArr3, 0, 8);
            return bArr3;
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] ack(byte[] bArr, byte[] bArr2) {
        byte[] bArrAckTag = ackTag(bArr, bArr2);
        if (bArrAckTag == null) {
            return null;
        }
        byte[] bArr3 = new byte[9];
        bArr3[0] = 5;
        System.arraycopy(bArrAckTag, 0, bArr3, 1, 8);
        return bArr3;
    }

    public static byte[] channel(int i, boolean z, String str, String str2) {
        byte[] bArr = null;
        if (i < 1 || i > 50) {
            return null;
        }
        if (z) {
            byte[] bArrKey32 = key32(str2, false);
            if (bArrKey32 == null) {
                return null;
            }
            bArr = bArrKey32;
        }
        byte[] bArrTextBytes = textBytes(str);
        byte[] bArr2 = new byte[bArrTextBytes.length + 4 + (z ? 32 : 0)];
        bArr2[0] = 2;
        bArr2[1] = (byte) i;
        bArr2[2] = z ? (byte) 1 : (byte) 0;
        bArr2[3] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr2, 4, bArrTextBytes.length);
        int length = 4 + bArrTextBytes.length;
        if (z) {
            System.arraycopy(bArr, 0, bArr2, length, 32);
        }
        return bArr2;
    }

    public static byte[] chat(String str, String str2) {
        byte[] bArrKey32 = key32(str2, false);
        if (bArrKey32 == null) {
            return null;
        }
        byte[] bArrTextBytes = textBytes(str);
        byte[] bArr = new byte[bArrTextBytes.length + 2 + 32];
        bArr[0] = 3;
        bArr[1] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr, 2, bArrTextBytes.length);
        System.arraycopy(bArrKey32, 0, bArr, 2 + bArrTextBytes.length, 32);
        return bArr;
    }

    public static byte[] mesh(int i, String str, String str2, String str3, String str4, boolean z) {
        if ((i != 1 && i != 2) || str2 == null || str2.trim().isEmpty() || str3 == null || str3.trim().isEmpty()) {
            return null;
        }
        byte[] bArrTextBytes = textBytes(str, 32);
        byte[] bArrTextBytes2 = textBytes(str2.trim(), 24);
        byte[] bArrTextBytes3 = textBytes(str3.trim(), 32);
        byte[] bArrTextBytes4 = textBytes(str4, 32);
        if (bArrTextBytes2.length == 0 || bArrTextBytes3.length == 0) {
            return null;
        }
        byte[] bArr = new byte[bArrTextBytes.length + 3 + 1 + bArrTextBytes2.length + 1 + bArrTextBytes3.length + 1 + bArrTextBytes4.length + 1];
        bArr[0] = 4;
        bArr[1] = (byte) i;
        bArr[2] = (byte) bArrTextBytes.length;
        System.arraycopy(bArrTextBytes, 0, bArr, 3, bArrTextBytes.length);
        int length = 3 + bArrTextBytes.length;
        int i2 = length + 1;
        bArr[length] = (byte) bArrTextBytes2.length;
        System.arraycopy(bArrTextBytes2, 0, bArr, i2, bArrTextBytes2.length);
        int length2 = i2 + bArrTextBytes2.length;
        int i3 = length2 + 1;
        bArr[length2] = (byte) bArrTextBytes3.length;
        System.arraycopy(bArrTextBytes3, 0, bArr, i3, bArrTextBytes3.length);
        int length3 = i3 + bArrTextBytes3.length;
        int i4 = length3 + 1;
        bArr[length3] = (byte) bArrTextBytes4.length;
        System.arraycopy(bArrTextBytes4, 0, bArr, i4, bArrTextBytes4.length);
        bArr[i4 + bArrTextBytes4.length] = z ? (byte) 1 : (byte) 0;
        return bArr;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static Decoded decode(byte[] bArr) {
        int i;
        int i2;
        int i3;
        int i4;
        int i5;
        int i6;
        int i7;
        int i8;
        int i9;
        int i10;
        if (bArr == null || bArr.length < 2) {
            return null;
        }
        try {
            int i11 = bArr[0] & 255;
            boolean z = true;
            if (i11 == 8) {
                int length = bArr.length - 1;
                byte[] bArr2 = new byte[length];
                System.arraycopy(bArr, 1, bArr2, 0, length);
                return parseSoundFile(bArr2);
            }
            Decoded decoded = new Decoded();
            decoded.kind = i11;
            if (i11 == 1) {
                int i12 = bArr[1] & 255;
                if (i12 > 64) {
                    return null;
                }
                int i13 = i12 + 2;
                int i14 = i13 + 64;
                int i15 = i13 + 96;
                boolean hasEncPub = bArr.length == i15 || bArr.length == i15 + 2 || bArr.length == i15 + 4;
                boolean noEncPub = bArr.length == i14 || bArr.length == i14 + 2 || bArr.length == i14 + 4;
                if (!hasEncPub && !noEncPub) {
                    return null;
                }
                decoded.name = new String(bArr, 2, i12, StandardCharsets.UTF_8);
                int i16 = i12 + 2;
                decoded.pub = copy(bArr, i16, 32);
                int i17 = i16 + 32;
                decoded.dm = copy(bArr, i17, 32);
                int i18 = i17 + 32;
                if (hasEncPub) {
                    decoded.encPub = copy(bArr, i18, 32);
                    i18 += 32;
                }
                if (i18 < bArr.length) {
                    int length2 = bArr.length - i18;
                    if (length2 != 4 || (bArr[i18] & 255) != 195) {
                        if (length2 != 2 || (bArr[i18] & 255) != 193 || (i10 = (i9 = bArr[i18 + 1] & 255) & CertificateBody.profileType) > 50) {
                            return null;
                        }
                        decoded.soundExchange = true;
                        decoded.soundReply = (i9 & 128) != 0;
                        decoded.soundChannelCount = i10;
                    } else {
                        int i19 = bArr[i18 + 1] & 255;
                        decoded.soundExchange = true;
                        if ((i19 & 128) == 0) {
                            z = false;
                        }
                        decoded.soundReply = z;
                        decoded.pkgCount = i19 & CertificateBody.profileType;
                        decoded.pkgId = (bArr[i18 + 3] & 255) | ((bArr[i18 + 2] & 255) << 8);
                        decoded.soundChannelCount = 0;
                    }
                }
                decoded.callNumber = deriveCallNumber(decoded.pub);
                return decoded;
            }
            if (i11 == 7) {
                if (bArr.length < 11) {
                    return null;
                }
                decoded.pkgId = (bArr[2] & 255) | ((bArr[1] & 255) << 8);
                decoded.pkgIndex = bArr[3] & 255;
                decoded.pkgCount = bArr[4] & 255;
                int i20 = ((bArr[5] & 255) << 8) | (bArr[6] & 255);
                if (i20 > 0 && i20 <= 8192) {
                    decoded.pkgTotal = i20;
                    decoded.pkgCrc = ((bArr[7] & 255) << 24) | ((bArr[8] & 255) << 16) | ((bArr[9] & 255) << 8) | (bArr[10] & 255);
                    int length3 = bArr.length - 11;
                    if (decoded.pkgCount > 0 && decoded.pkgIndex < decoded.pkgCount) {
                        if (decoded.pkgCount == 1) {
                            if (length3 != i20) {
                                return null;
                            }
                        } else if (length3 > 75) {
                            return null;
                        }
                        decoded.pkgData = new byte[length3];
                        System.arraycopy(bArr, 11, decoded.pkgData, 0, length3);
                        return decoded;
                    }
                    return null;
                }
                return null;
            }
            if (i11 == 2) {
                if (bArr.length < 4) {
                    return null;
                }
                decoded.number = bArr[1] & 255;
                decoded.priv = (bArr[2] & 255) == 1;
                if (decoded.number < 1 || decoded.number > 50 || (i8 = bArr[3] & 255) > 64) {
                    return null;
                }
                if (bArr.length != i8 + 4 + (decoded.priv ? 32 : 0)) {
                    return null;
                }
                decoded.label = new String(bArr, 4, i8, StandardCharsets.UTF_8);
                int i21 = 4 + i8;
                if (decoded.priv) {
                    decoded.key = copy(bArr, i21, 32);
                }
                return decoded;
            }
            if (i11 == 3) {
                int i22 = bArr[1] & 255;
                if (i22 <= 64 && bArr.length == i22 + 2 + 32) {
                    decoded.name = new String(bArr, 2, i22, StandardCharsets.UTF_8);
                    decoded.key = copy(bArr, 2 + i22, 32);
                    return decoded;
                }
                return null;
            }
            if (i11 == 5) {
                if (bArr.length != 9) {
                    return null;
                }
                decoded.ackTag = copy(bArr, 1, 8);
                return decoded;
            }
            if (i11 != 4 || bArr.length < 6) {
                return null;
            }
            decoded.road = bArr[1] & 255;
            if ((decoded.road == 1 || decoded.road == 2) && (i = bArr[2] & 255) <= 32 && (i3 = (i2 = 3 + i) + 1) <= bArr.length) {
                decoded.hostName = new String(bArr, 3, i, StandardCharsets.UTF_8);
                int i23 = bArr[i2] & 255;
                if (i23 != 0 && i23 <= 24 && (i5 = (i4 = i3 + i23) + 1) <= bArr.length) {
                    decoded.address = new String(bArr, i3, i23, StandardCharsets.UTF_8);
                    int i24 = bArr[i4] & 255;
                    if (i24 != 0 && i24 <= 32 && (i7 = (i6 = i5 + i24) + 1) <= bArr.length) {
                        decoded.channelId = new String(bArr, i5, i24, StandardCharsets.UTF_8);
                        int i25 = bArr[i6] & 255;
                        if (i25 <= 32) {
                            int i26 = i7 + i25;
                            if (i26 + 1 <= bArr.length) {
                                decoded.channelName = new String(bArr, i7, i25, StandardCharsets.UTF_8);
                                decoded.keyed = (bArr[i26] & 255) == 1;
                                MeshHotspotGuard.fillMeshCreds(decoded, bArr, i26 + 1);
                                return decoded;
                            }
                        }
                        return null;
                    }
                    return null;
                }
                return null;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] copy(byte[] bArr, int i, int i2) {
        byte[] bArr2 = new byte[i2];
        System.arraycopy(bArr, i, bArr2, 0, i2);
        return bArr2;
    }

    private static String esc(String str) {
        StringBuilder sb = new StringBuilder(str.length() + 2);
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            switch (cCharAt) {
                case '\t':
                    sb.append("\\t");
                    break;
                case '\n':
                    sb.append("\\n");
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
        return sb.toString();
    }

    private static String b64Std(byte[] bArr) {
        return Base64.getEncoder().encodeToString(bArr);
    }

    private static String b64Url(byte[] bArr) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bArr);
    }

    public static String deriveCallNumber(byte[] bArr) {
        if (bArr == null || bArr.length != 32) {
            return "";
        }
        try {
            byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(bArr);
            return String.valueOf(((((((((long) bArrDigest[0]) & 255) << 24) | ((((long) bArrDigest[1]) & 255) << 16)) | ((((long) bArrDigest[2]) & 255) << 8)) | (255 & ((long) bArrDigest[3]))) % 9000000) + PackingOptions.SEGMENT_LIMIT);
        } catch (Exception e) {
            return "";
        }
    }

    public static String toJsonText(Decoded decoded) {
        if (decoded == null) {
            return "";
        }
        if (decoded.kind == 1) {
            if (decoded.encPub != null) {
                return "{\"app\":\"control-contact\",\"v\":3,\"name\":\"" + esc(decoded.name) + "\",\"pub\":\"" + b64Url(decoded.pub) + "\",\"dm\":\"" + b64Std(decoded.dm) + "\",\"enc\":\"" + b64Url(decoded.encPub) + "\",\"number\":\"" + esc(decoded.callNumber) + "\"}";
            }
            return "{\"app\":\"control-contact\",\"v\":2,\"name\":\"" + esc(decoded.name) + "\",\"pub\":\"" + b64Url(decoded.pub) + "\",\"dm\":\"" + b64Std(decoded.dm) + "\",\"number\":\"" + esc(decoded.callNumber) + "\"}";
        }
        if (decoded.kind == 2) {
            return "{\"app\":\"control-channel\",\"v\":1,\"number\":" + decoded.number + ",\"label\":\"" + esc(decoded.label) + "\",\"mode\":\"" + (decoded.priv ? "private" : AbstractCircuitBreaker.PROPERTY_NAME) + "\",\"key\":\"" + (decoded.priv ? b64Std(decoded.key) : "") + "\"}";
        }
        if (decoded.kind == 3) {
            return "{\"app\":\"control-chat\",\"v\":1,\"name\":\"" + esc(decoded.name) + "\",\"key\":\"" + b64Std(decoded.key) + "\"}";
        }
        if (decoded.kind != 4) {
            return "";
        }
        return "{\"app\":\"control-mesh-join\",\"v\":1,\"road\":\"" + (decoded.road == 2 ? "lan" : "p2p") + "\",\"host\":\"" + esc(decoded.hostName) + "\",\"address\":\"" + esc(decoded.address) + "\",\"channelId\":\"" + esc(decoded.channelId) + "\",\"channelName\":\"" + esc(decoded.channelName) + "\",\"keyed\":" + decoded.keyed + MeshHotspotGuard.meshJsonSuffix(decoded) + "}";
    }

    public static String kindName(int i) {
        switch (i) {
            case 1:
                return "contact card";
            case 2:
                return "channel invite";
            case 3:
                return "chat key";
            case 4:
                return "mesh invite";
            case 5:
                return "exchange confirmation";
            case 6:
            default:
                return "a type this version doesn't know";
            case 7:
                return "card file";
            case 8:
                return "contact card";
        }
    }
}
