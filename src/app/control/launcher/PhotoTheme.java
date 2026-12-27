/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class PhotoTheme {
    private PhotoTheme() {
    }

    public static boolean create(Context context) {
        Bitmap bitmapLoadPhoto = Backgrounds.loadPhoto(context, 512, 512);
        if (bitmapLoadPhoto == null) {
            return false;
        }
        try {
            Result resultFromBitmap = fromBitmap(bitmapLoadPhoto);
            if (resultFromBitmap == null) {
                return false;
            }
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("light", resultFromBitmap.theme.light);
            JSONArray jSONArray = new JSONArray();
            for (int i : resultFromBitmap.theme.all()) {
                jSONArray.put(i);
            }
            jSONObject.put("tokens", jSONArray);
            Prefs.get(context).edit().putString(Prefs.KEY_THEME_CUSTOM, jSONObject.toString()).putString(Prefs.KEY_THEME_ID, "photo").putBoolean(Prefs.KEY_THEME_LIGHT, resultFromBitmap.theme.light).apply();
            Backgrounds.save(context, "photo", "");
            Backgrounds.saveScrim(context, resultFromBitmap.scrim);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    private static final class Result {
        int scrim;
        UiTheme theme;

        private Result() {
        }
    }

    private static Result fromBitmap(Bitmap bitmap) {
        Bitmap bitmapCreateScaledBitmap;
        int iEnsureContrast;
        int iMix;
        int i;
        int i2;
        int iEnsureContrast2;
        int i3;
        int i4;
        int i5;
        int i6;
        int i7;
        int iMax = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (iMax <= 96) {
            bitmapCreateScaledBitmap = bitmap;
        } else {
            float f = 96.0f / iMax;
            bitmapCreateScaledBitmap = Bitmap.createScaledBitmap(bitmap, Math.max(1, Math.round(bitmap.getWidth() * f)), Math.max(1, Math.round(bitmap.getHeight() * f)), true);
        }
        int width = bitmapCreateScaledBitmap.getWidth();
        int height = bitmapCreateScaledBitmap.getHeight();
        if (width <= 0 || height <= 0) {
            return null;
        }
        HashMap map = new HashMap();
        long j = 0;
        long j2 = 0;
        long j3 = 0;
        int i8 = 0;
        for (int i9 = 0; i9 < height; i9++) {
            int i10 = 0;
            while (i10 < width) {
                int pixel = bitmapCreateScaledBitmap.getPixel(i10, i9);
                int iRed = Color.red(pixel);
                int iGreen = Color.green(pixel);
                int iBlue = Color.blue(pixel);
                Bitmap bitmap2 = bitmapCreateScaledBitmap;
                int i11 = width;
                long j4 = iRed;
                long j5 = j + j4;
                long j6 = iGreen;
                long j7 = j2 + j6;
                long j8 = iBlue;
                j3 += j8;
                i8++;
                int i12 = height;
                int i13 = ((iGreen >> 4) << 4) | ((iRed >> 4) << 8) | (iBlue >> 4);
                long[] jArr = (long[]) map.get(Integer.valueOf(i13));
                if (jArr == null) {
                    jArr = new long[4];
                    map.put(Integer.valueOf(i13), jArr);
                }
                jArr[0] = jArr[0] + 1;
                jArr[1] = jArr[1] + j4;
                jArr[2] = jArr[2] + j6;
                jArr[3] = jArr[3] + j8;
                i10++;
                bitmapCreateScaledBitmap = bitmap2;
                width = i11;
                j = j5;
                j2 = j7;
                height = i12;
            }
        }
        if (i8 == 0) {
            return null;
        }
        long j9 = i8;
        int iRgb = Color.rgb((int) (j / j9), (int) (j2 / j9), (int) (j3 / j9));
        int iVibrantOf = vibrantOf(map);
        int iSecondaryOf = secondaryOf(map, iVibrantOf);
        boolean z = ((double) luminance(iRgb)) > 0.5d;
        if (z) {
            int iMix2 = mix(iRgb, -1, 0.8f);
            while (luminance(iMix2) < 0.82f) {
                iMix2 = mix(iMix2, -1, 0.25f);
            }
            int iMix3 = mix(iMix2, -1, 0.3f);
            int iMix4 = mix(iMix2, -1, 0.6f);
            int iMix5 = mix(iMix2, iRgb, 0.22f);
            int iEnsureContrast3 = ensureContrast(mix(iRgb, -16777216, 0.84f), iMix2, 7.0d, false);
            int iEnsureContrast4 = ensureContrast(mix(iEnsureContrast3, iMix2, 0.42f), iMix2, 3.200000047683716d, false);
            iEnsureContrast = ensureContrast(iVibrantOf, iMix2, 3.5d, false);
            iMix = mix(iMix2, iEnsureContrast3, 0.18f);
            i2 = iEnsureContrast3;
            iEnsureContrast2 = ensureContrast(iSecondaryOf, iMix2, 3.200000047683716d, false);
            i3 = iMix3;
            i4 = iEnsureContrast4;
            i = 0;
            i6 = iMix2;
            i5 = iMix4;
            i7 = iMix5;
        } else {
            int iMix6 = mix(iRgb, -16777216, 0.78f);
            while (luminance(iMix6) > 0.16f) {
                iMix6 = mix(iMix6, -16777216, 0.25f);
            }
            int iMix7 = mix(iMix6, -1, 0.05f);
            int iMix8 = mix(mix(iMix6, iVibrantOf, 0.08f), -1, 0.06f);
            int iMix9 = mix(iMix6, -1, 0.16f);
            int iEnsureContrast5 = ensureContrast(mix(iRgb, -1, 0.88f), iMix6, 7.0d, true);
            int iEnsureContrast6 = ensureContrast(mix(iEnsureContrast5, iMix6, 0.38f), iMix6, 3.200000047683716d, true);
            iEnsureContrast = ensureContrast(iVibrantOf, iMix6, 3.5d, true);
            iMix = mix(iMix6, iEnsureContrast5, 0.16f);
            i = 22;
            i2 = iEnsureContrast5;
            iEnsureContrast2 = ensureContrast(iSecondaryOf, iMix6, 3.200000047683716d, true);
            i3 = iMix7;
            i4 = iEnsureContrast6;
            i5 = iMix8;
            i6 = iMix6;
            i7 = iMix9;
        }
        int i14 = contrast(-1, iEnsureContrast) >= contrast(-16777216, iEnsureContrast) ? -1 : -15986162;
        int iMix10 = mix(iEnsureContrast, -16777216, 0.45f);
        int iMix11 = mix(iEnsureContrast, -16777216, 0.65f);
        int iMix12 = mix(iMix, iEnsureContrast, 0.35f);
        int iMix13 = mix(iMix, iEnsureContrast, 0.2f);
        Result result = new Result();
        result.theme = UiTheme.fromTokens(new int[]{i6, i3, i5, i7, i2, i4, iEnsureContrast, i14, iMix, iEnsureContrast2, iMix10, iMix11, i7, iMix12, iMix13}, z);
        result.scrim = i;
        return result;
    }

    private static int vibrantOf(Map<Integer, long[]> map) {
        int i = -11870592;
        double d = -1.0d;
        for (long[] jArr : map.values()) {
            int iAvgOf = avgOf(jArr);
            float[] fArr = new float[3];
            Color.colorToHSV(iAvgOf, fArr);
            double d2 = jArr[0] * (((double) fArr[1]) + 0.2d);
            if (d2 > d) {
                i = iAvgOf;
                d = d2;
            }
        }
        return i;
    }

    private static int secondaryOf(Map<Integer, long[]> map, int i) {
        float[] fArr = new float[3];
        Color.colorToHSV(i, fArr);
        double d = -1.0d;
        int i2 = -1;
        for (long[] jArr : map.values()) {
            int iAvgOf = avgOf(jArr);
            float[] fArr2 = new float[3];
            Color.colorToHSV(iAvgOf, fArr2);
            float fAbs = Math.abs(fArr2[0] - fArr[0]);
            if (fAbs > 180.0f) {
                fAbs = 360.0f - fAbs;
            }
            if (fAbs >= 40.0f && fArr2[1] >= 0.25f) {
                double d2 = jArr[0] * (((double) fArr2[1]) + 0.2d);
                if (d2 > d) {
                    i2 = iAvgOf;
                    d = d2;
                }
            }
        }
        if (i2 != -1) {
            return i2;
        }
        float[] fArr3 = new float[3];
        Color.colorToHSV(i, fArr3);
        fArr3[0] = (fArr3[0] + 45.0f) % 360.0f;
        return Color.HSVToColor(fArr3);
    }

    private static int avgOf(long[] jArr) {
        return Color.rgb((int) (jArr[1] / jArr[0]), (int) (jArr[2] / jArr[0]), (int) (jArr[3] / jArr[0]));
    }

    private static int mix(int i, int i2, float f) {
        return Color.rgb(Math.round(Color.red(i) + ((Color.red(i2) - Color.red(i)) * f)), Math.round(Color.green(i) + ((Color.green(i2) - Color.green(i)) * f)), Math.round(Color.blue(i) + ((Color.blue(i2) - Color.blue(i)) * f)));
    }

    private static float luminance(int i) {
        return (((Color.red(i) * 0.2126f) + (Color.green(i) * 0.7152f)) + (Color.blue(i) * 0.0722f)) / 255.0f;
    }

    private static double linear(int i) {
        double d = ((double) i) / 255.0d;
        return d <= 0.03928d ? d / 12.92d : Math.pow((d + 0.055d) / 1.055d, 2.4d);
    }

    private static double relLuminance(int i) {
        return (linear(Color.red(i)) * 0.2126d) + (linear(Color.green(i)) * 0.7152d) + (linear(Color.blue(i)) * 0.0722d);
    }

    private static double contrast(int i, int i2) {
        double dRelLuminance = relLuminance(i);
        double dRelLuminance2 = relLuminance(i2);
        return (Math.max(dRelLuminance, dRelLuminance2) + 0.05d) / (Math.min(dRelLuminance, dRelLuminance2) + 0.05d);
    }

    private static int ensureContrast(int i, int i2, double d, boolean z) {
        for (int i3 = 0; i3 < 40 && contrast(i, i2) < d; i3++) {
            i = mix(i, z ? -1 : -16777216, 0.1f);
        }
        return i;
    }
}
