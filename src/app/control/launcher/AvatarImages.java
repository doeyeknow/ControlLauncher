/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

public final class AvatarImages {
    private AvatarImages() {
    }

    public static Bitmap decode(String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        try {
            byte[] bArrDecode = Base64.getDecoder().decode(str);
            return BitmapFactory.decodeByteArray(bArrDecode, 0, bArrDecode.length);
        } catch (Exception e) {
            return null;
        }
    }

    public static String initials(String str) {
        if (str == null) {
            return "?";
        }
        String[] strArrSplit = str.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String str2 : strArrSplit) {
            if (!str2.isEmpty()) {
                sb.append(Character.toUpperCase(str2.charAt(0)));
            }
            if (sb.length() >= 2) {
                break;
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }

    public static final class SoundThumb {
        public final byte[] bytes;
        public final int px;

        SoundThumb(byte[] bArr, int i) {
            this.bytes = bArr;
            this.px = i;
        }
    }

    public static SoundThumb soundThumb(String str) {
        int iMin;
        Bitmap bitmapDecode = decode(str);
        if (bitmapDecode == null || (iMin = Math.min(bitmapDecode.getWidth(), bitmapDecode.getHeight())) <= 0) {
            return null;
        }
        Bitmap bitmapCreateScaledBitmap = Bitmap.createScaledBitmap(Bitmap.createBitmap(bitmapDecode, (bitmapDecode.getWidth() - iMin) / 2, (bitmapDecode.getHeight() - iMin) / 2, iMin, iMin), 100, 100, true);
        int[] iArr = {45, 35, 25, 18, 12, 8};
        for (int i = 0; i < 6; i++) {
            int i2 = iArr[i];
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            if (bitmapCreateScaledBitmap.compress(Bitmap.CompressFormat.JPEG, i2, byteArrayOutputStream)) {
                byte[] byteArray = byteArrayOutputStream.toByteArray();
                if (byteArray.length <= 1000 && CardDetails.validAvatarBytes(byteArray)) {
                    return new SoundThumb(byteArray, 100);
                }
            }
        }
        return null;
    }

    public static String compressToB64(Bitmap bitmap) {
        int iMin;
        if (bitmap == null || (iMin = Math.min(bitmap.getWidth(), bitmap.getHeight())) <= 0) {
            return "";
        }
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(bitmap, (bitmap.getWidth() - iMin) / 2, (bitmap.getHeight() - iMin) / 2, iMin, iMin);
        int[] iArr = {256, 192, 128, 96, 64};
        int[] iArr2 = {80, 65, 50, 35};
        for (int i = 0; i < 5; i++) {
            int i2 = iArr[i];
            Bitmap bitmapCreateScaledBitmap = iMin <= i2 ? bitmapCreateBitmap : Bitmap.createScaledBitmap(bitmapCreateBitmap, i2, i2, true);
            for (int i3 = 0; i3 < 4; i3++) {
                int i4 = iArr2[i3];
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                if (bitmapCreateScaledBitmap.compress(Bitmap.CompressFormat.JPEG, i4, byteArrayOutputStream)) {
                    byte[] byteArray = byteArrayOutputStream.toByteArray();
                    if (CardDetails.validAvatarBytes(byteArray)) {
                        return Base64.getEncoder().encodeToString(byteArray);
                    }
                }
            }
        }
        return "";
    }
}
