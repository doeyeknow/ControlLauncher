/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;

public final class ContactChannelShare {
    private static final byte DETAILS_MARKER = -47;
    public static final int MAX_BUNDLE_BYTES = 8192;
    public static final int MAX_CHANNELS = 50;
    private static final byte[] SEAL_MAGIC = "CTL-SEAL1".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PLAIN_MAGIC = "CTL-CHB1".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] KDF_CONTEXT = "control-contact-channels-v1".getBytes(StandardCharsets.US_ASCII);
    private static final int HEADER_LEN = (((SEAL_MAGIC.length + 32) + 32) + 32) + 64;

    public static final class BundleResult {
        public final List<ChannelShare> channels;
        public final CardDetails details;

        BundleResult(List<ChannelShare> list, CardDetails cardDetails) {
            this.channels = list;
            this.details = cardDetails;
        }
    }

    private ContactChannelShare() {
    }

    public static final class ChannelShare {
        public final String channelId;
        public final String keyB64;
        public final String label;
        public final int number;

        ChannelShare(int i, String str, String str2, String str3) {
            this.number = i;
            this.label = str == null ? "" : str;
            this.keyB64 = str2;
            this.channelId = str3;
        }
    }

    public static ChannelShare of(int i, String str, String str2) {
        KeyInvite.Invite inviteWalkie = KeyInvite.walkie(i, str, str2);
        if (inviteWalkie == null) {
            return null;
        }
        return new ChannelShare(i, inviteWalkie.label, inviteWalkie.keyB64, inviteWalkie.channelId);
    }

    public static List<ChannelShare> selected(List<ChannelShare> list, Set<Integer> set) {
        ArrayList arrayList = new ArrayList();
        if (list == null || set == null) {
            return arrayList;
        }
        for (ChannelShare channelShare : list) {
            if (channelShare != null && set.contains(Integer.valueOf(channelShare.number))) {
                arrayList.add(channelShare);
            }
        }
        arrayList.sort(Comparator.comparingInt(new ToIntFunction() { // from class: app.control.launcher.ContactChannelShare$$ExternalSyntheticLambda0
            @Override // java.util.function.ToIntFunction
            public final int applyAsInt(Object obj) {
                return ((ContactChannelShare.ChannelShare) obj).number;
            }
        }));
        return arrayList;
    }

    public static boolean backgroundListenAfterCardAdd(boolean z, boolean z2) {
        if (z) {
            return z2;
        }
        return true;
    }

    public static boolean backgroundListenAfterSoundAdd(boolean z, boolean z2) {
        return backgroundListenAfterCardAdd(z, z2);
    }

    public static ChannelShare fromAudioDecoded(AudioKeyPayload.Decoded decoded) {
        if (decoded == null || decoded.kind != 2 || !decoded.priv || decoded.key == null || decoded.key.length != 32) {
            return null;
        }
        return of(decoded.number, decoded.label, Base64.getEncoder().encodeToString(decoded.key));
    }

    public static List<KeyInvite.Invite> autoAddPlan(List<ChannelShare> list) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        for (ChannelShare channelShare : list) {
            KeyInvite.Invite inviteWalkie = KeyInvite.walkie(channelShare.number, channelShare.label, channelShare.keyB64);
            if (inviteWalkie != null) {
                arrayList.add(inviteWalkie);
            }
        }
        return arrayList;
    }

    private static byte[] plainBytes(byte[] bArr, byte[] bArr2, List<ChannelShare> list) {
        return plainBytes(bArr, bArr2, list, null);
    }

    private static byte[] plainBytes(byte[] bArr, byte[] bArr2, List<ChannelShare> list, CardDetails cardDetails) {
        int length = PLAIN_MAGIC.length + 32 + 32 + 1;
        ArrayList arrayList = new ArrayList();
        Iterator<ChannelShare> it = list.iterator();
        while (it.hasNext()) {
            byte[] bytes = it.next().label.getBytes(StandardCharsets.UTF_8);
            if (bytes.length > 64) {
                bytes = Arrays.copyOf(bytes, 64);
            }
            arrayList.add(bytes);
            length += bytes.length + 2 + 32;
        }
        byte[] bArrAvatarBytes = new byte[0];
        ArrayList<byte[]> arrayList2 = new ArrayList();
        byte[] bytes2 = new byte[0];
        boolean z = (cardDetails == null || cardDetails.isEmpty()) ? false : true;
        if (z) {
            bArrAvatarBytes = cardDetails.avatarBytes();
            Iterator<String> it2 = cardDetails.websites.iterator();
            while (it2.hasNext()) {
                arrayList2.add(it2.next().getBytes(StandardCharsets.UTF_8));
            }
            bytes2 = cardDetails.notes.getBytes(StandardCharsets.UTF_8);
            length += bArrAvatarBytes.length + 3 + 1 + 2 + bytes2.length;
            Iterator it3 = arrayList2.iterator();
            while (it3.hasNext()) {
                length += ((byte[]) it3.next()).length + 1;
            }
        }
        byte[] bArr3 = new byte[length];
        System.arraycopy(PLAIN_MAGIC, 0, bArr3, 0, PLAIN_MAGIC.length);
        int length2 = PLAIN_MAGIC.length + 0;
        System.arraycopy(bArr, 0, bArr3, length2, 32);
        int i = length2 + 32;
        System.arraycopy(bArr2, 0, bArr3, i, 32);
        int i2 = i + 32;
        int i3 = i2 + 1;
        bArr3[i2] = (byte) list.size();
        for (int i4 = 0; i4 < list.size(); i4++) {
            ChannelShare channelShare = list.get(i4);
            byte[] bArr4 = (byte[]) arrayList.get(i4);
            int i5 = i3 + 1;
            bArr3[i3] = (byte) channelShare.number;
            int i6 = i5 + 1;
            bArr3[i5] = (byte) bArr4.length;
            System.arraycopy(bArr4, 0, bArr3, i6, bArr4.length);
            int length3 = i6 + bArr4.length;
            System.arraycopy(Base64.getDecoder().decode(channelShare.keyB64), 0, bArr3, length3, 32);
            i3 = length3 + 32;
        }
        if (z) {
            int i7 = i3 + 1;
            bArr3[i3] = DETAILS_MARKER;
            int i8 = i7 + 1;
            bArr3[i7] = (byte) (bArrAvatarBytes.length >> 8);
            int i9 = i8 + 1;
            bArr3[i8] = (byte) bArrAvatarBytes.length;
            System.arraycopy(bArrAvatarBytes, 0, bArr3, i9, bArrAvatarBytes.length);
            int length4 = i9 + bArrAvatarBytes.length;
            int length5 = length4 + 1;
            bArr3[length4] = (byte) arrayList2.size();
            for (byte[] bArr5 : arrayList2) {
                int i10 = length5 + 1;
                bArr3[length5] = (byte) bArr5.length;
                System.arraycopy(bArr5, 0, bArr3, i10, bArr5.length);
                length5 = bArr5.length + i10;
            }
            int i11 = length5 + 1;
            bArr3[length5] = (byte) (bytes2.length >> 8);
            bArr3[i11] = (byte) bytes2.length;
            System.arraycopy(bytes2, 0, bArr3, i11 + 1, bytes2.length);
            int length6 = bytes2.length;
        }
        return bArr3;
    }

    private static List<ChannelShare> parsePlain(byte[] bArr, byte[] bArr2, byte[] bArr3) {
        BundleResult plainBundle = parsePlainBundle(bArr, bArr2, bArr3);
        if (plainBundle == null) {
            return null;
        }
        return plainBundle.channels;
    }

    private static BundleResult parsePlainBundle(byte[] bArr, byte[] bArr2, byte[] bArr3) {
        int i;
        int i2;
        int i3;
        int i4;
        int i5;
        int i6;
        ChannelShare channelShareOf;
        if (bArr == null || bArr.length < PLAIN_MAGIC.length + 65) {
            return null;
        }
        int i7 = 0;
        for (int i8 = 0; i8 < PLAIN_MAGIC.length; i8++) {
            if (bArr[i8] != PLAIN_MAGIC[i8]) {
                return null;
            }
        }
        int length = PLAIN_MAGIC.length;
        int i9 = length + 32;
        if (!Arrays.equals(Arrays.copyOfRange(bArr, length, i9), bArr2)) {
            return null;
        }
        int i10 = i9 + 32;
        if (!Arrays.equals(Arrays.copyOfRange(bArr, i9, i10), bArr3)) {
            return null;
        }
        int i11 = i10 + 1;
        int i12 = bArr[i10] & 255;
        if (i12 > 50) {
            return null;
        }
        ArrayList arrayList = new ArrayList();
        int i13 = 0;
        while (i13 < i12) {
            if (i11 + 2 > bArr.length) {
                return null;
            }
            int i14 = i11 + 1;
            int i15 = bArr[i11] & 255;
            int i16 = i14 + 1;
            int i17 = bArr[i14] & 255;
            if (i17 > 64 || (i6 = (i5 = i16 + i17) + 32) > bArr.length || (channelShareOf = of(i15, new String(bArr, i16, i17, StandardCharsets.UTF_8), Base64.getEncoder().encodeToString(Arrays.copyOfRange(bArr, i5, i6)))) == null) {
                return null;
            }
            arrayList.add(channelShareOf);
            i13++;
            i11 = i6;
        }
        if (i11 == bArr.length) {
            return new BundleResult(arrayList, null);
        }
        int i18 = i11 + 1;
        if (bArr[i11] != -47 || i18 + 2 > bArr.length) {
            return null;
        }
        int i19 = i18 + 1;
        int i20 = i19 + 1;
        int i21 = ((bArr[i18] & 255) << 8) | (bArr[i19] & 255);
        if (i21 > 6000 || (i2 = (i = i20 + i21) + 1) > bArr.length) {
            return null;
        }
        String strEncodeToString = i21 == 0 ? "" : Base64.getEncoder().encodeToString(Arrays.copyOfRange(bArr, i20, i));
        int i22 = bArr[i] & 255;
        if (i22 > 5) {
            return null;
        }
        ArrayList arrayList2 = new ArrayList();
        while (i7 < i22) {
            int i23 = i2 + 1;
            if (i23 > bArr.length || (i4 = i23 + (i3 = bArr[i2] & 255)) > bArr.length) {
                return null;
            }
            arrayList2.add(new String(bArr, i23, i3, StandardCharsets.UTF_8));
            i7++;
            i2 = i4;
        }
        if (i2 + 2 > bArr.length) {
            return null;
        }
        int i24 = i2 + 1;
        int i25 = (bArr[i2] & 255) << 8;
        int i26 = i24 + 1;
        int i27 = (bArr[i24] & 255) | i25;
        if (i26 + i27 != bArr.length) {
            return null;
        }
        return new BundleResult(arrayList, new CardDetails(strEncodeToString, arrayList2, new String(bArr, i26, i27, StandardCharsets.UTF_8)).sanitized());
    }

    private static byte[] deriveKey(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            messageDigest.update(bArr);
            messageDigest.update(bArr2);
            messageDigest.update(bArr3);
            messageDigest.update(bArr4);
            messageDigest.update(KDF_CONTEXT);
            return messageDigest.digest();
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] seal(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4, List<ChannelShare> list) {
        return seal(bArr, bArr2, bArr3, bArr4, list, null);
    }

    public static byte[] seal(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4, List<ChannelShare> list, CardDetails cardDetails) {
        byte[] bArrDeriveKey;
        if (bArr == null || bArr2 == null || bArr3 == null || bArr4 == null || bArr2.length != 32 || bArr3.length != 32 || bArr4.length != 32) {
            return null;
        }
        if (list == null) {
            list = new ArrayList<>();
        }
        if (list.size() > 50) {
            return null;
        }
        byte[][] bArrGenerateEnc = RelayKeys.generateEnc();
        byte[] bArrEncAgreement = RelayKeys.encAgreement(bArrGenerateEnc[0], bArr4);
        if (bArrEncAgreement == null || (bArrDeriveKey = deriveKey(bArrEncAgreement, bArrGenerateEnc[1], bArr4, bArr2)) == null) {
            return null;
        }
        try {
            byte[] bArrDecode = Base64.getDecoder().decode(RelayCrypto.seal(bArrDeriveKey, plainBytes(bArr2, bArr3, list, cardDetails == null ? null : cardDetails.sanitized())));
            int length = HEADER_LEN + bArrDecode.length;
            byte[] bArr5 = new byte[length];
            if (length > 8192) {
                return null;
            }
            System.arraycopy(SEAL_MAGIC, 0, bArr5, 0, SEAL_MAGIC.length);
            int length2 = SEAL_MAGIC.length + 0;
            System.arraycopy(bArrGenerateEnc[1], 0, bArr5, length2, 32);
            int i = length2 + 32;
            System.arraycopy(bArr2, 0, bArr5, i, 32);
            System.arraycopy(bArr3, 0, bArr5, i + 32, 32);
            System.arraycopy(bArrDecode, 0, bArr5, HEADER_LEN, bArrDecode.length);
            byte[] bArr6 = new byte[length - 64];
            System.arraycopy(bArr5, 0, bArr6, 0, SEAL_MAGIC.length + 96);
            System.arraycopy(bArrDecode, 0, bArr6, SEAL_MAGIC.length + 96, bArrDecode.length);
            System.arraycopy(RelayKeys.sign(bArr, bArr6), 0, bArr5, HEADER_LEN - 64, 64);
            return bArr5;
        } catch (Exception e) {
            return null;
        }
    }

    public static List<ChannelShare> open(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4) {
        BundleResult bundleResultOpenBundle = openBundle(bArr, bArr2, bArr3, bArr4);
        if (bundleResultOpenBundle == null) {
            return null;
        }
        return bundleResultOpenBundle.channels;
    }

    public static BundleResult openBundle(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4) {
        byte[] bArrEncPublicFromPrivate;
        byte[] bArrEncAgreement;
        byte[] bArrDeriveKey;
        if (bArr == null || bArr2 == null || bArr3 == null || bArr4 == null || bArr4.length < HEADER_LEN || bArr4.length > 8192) {
            return null;
        }
        for (int i = 0; i < SEAL_MAGIC.length; i++) {
            if (bArr4[i] != SEAL_MAGIC[i]) {
                return null;
            }
        }
        int length = SEAL_MAGIC.length;
        int i2 = length + 32;
        byte[] bArrCopyOfRange = Arrays.copyOfRange(bArr4, length, i2);
        int i3 = i2 + 32;
        byte[] bArrCopyOfRange2 = Arrays.copyOfRange(bArr4, i2, i3);
        int i4 = i3 + 32;
        byte[] bArrCopyOfRange3 = Arrays.copyOfRange(bArr4, i3, i4);
        int i5 = i4 + 64;
        byte[] bArrCopyOfRange4 = Arrays.copyOfRange(bArr4, i4, i5);
        if (!Arrays.equals(bArrCopyOfRange2, bArr3) || !Arrays.equals(bArrCopyOfRange3, bArr2)) {
            return null;
        }
        byte[] bArrCopyOfRange5 = Arrays.copyOfRange(bArr4, i5, bArr4.length);
        byte[] bArr5 = new byte[SEAL_MAGIC.length + 96 + bArrCopyOfRange5.length];
        System.arraycopy(bArr4, 0, bArr5, 0, SEAL_MAGIC.length + 96);
        System.arraycopy(bArrCopyOfRange5, 0, bArr5, SEAL_MAGIC.length + 96, bArrCopyOfRange5.length);
        if (!RelayKeys.verify(bArrCopyOfRange2, bArr5, bArrCopyOfRange4) || (bArrEncPublicFromPrivate = RelayKeys.encPublicFromPrivate(bArr)) == null || (bArrEncAgreement = RelayKeys.encAgreement(bArr, bArrCopyOfRange)) == null || (bArrDeriveKey = deriveKey(bArrEncAgreement, bArrCopyOfRange, bArrEncPublicFromPrivate, bArrCopyOfRange2)) == null) {
            return null;
        }
        try {
            return parsePlainBundle(RelayCrypto.open(bArrDeriveKey, Base64.getEncoder().encodeToString(bArrCopyOfRange5)), bArrCopyOfRange2, bArr2);
        } catch (Exception e) {
            return null;
        }
    }
}
