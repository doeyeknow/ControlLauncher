/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import java.io.File;
import org.json.JSONObject;

public final class Backgrounds {
    private static final String PHOTO_NAME = "background-photo.jpg";
    public static final String TYPE_COLOR = "color";
    public static final String TYPE_GRADIENT = "gradient";
    public static final String TYPE_PHOTO = "photo";
    public static final String TYPE_SKY = "sky";
    public static final String DEFAULT_COLOR = "#0E1116";
    public static final String[][] COLORS = {new String[]{"Default", DEFAULT_COLOR}, new String[]{"Midnight", "#0B1220"}, new String[]{"Slate", "#141C26"}, new String[]{"Deep pine", "#0C1F1A"}, new String[]{"Plum", "#1B1030"}, new String[]{"Wine", "#220F18"}, new String[]{"Espresso", "#201612"}, new String[]{"Charcoal", "#17181C"}};
    public static final String[][] GRADIENTS = {new String[]{"Dusk", "#0B1220", "#33224D"}, new String[]{"Pine shade", "#071510", "#14532D"}, new String[]{"Ember", "#160B06", "#4A1F0E"}, new String[]{"Deep water", "#06121C", "#0E3A4D"}, new String[]{"Plum wine", "#150818", "#3D1230"}, new String[]{"Desert night", "#141005", "#4A3418"}};

    private Backgrounds() {
    }

    public static String type(Context context) {
        return Profile.background(context).optString(FinderChrome.SORT_TYPE, TYPE_SKY);
    }

    public static String value(Context context) {
        return Profile.background(context).optString("value", DEFAULT_COLOR);
    }

    public static int scrim(Context context) {
        return Math.max(0, Math.min(70, Profile.background(context).optInt("scrim", 0)));
    }

    public static void save(Context context, String str, String str2) {
        Profile.saveBackground(context, str, str2, scrim(context));
    }

    public static void saveScrim(Context context, int i) {
        Profile.saveBackground(context, type(context), value(context), i);
    }

    public static boolean skyEnabled(Context context) {
        return TYPE_SKY.equals(type(context));
    }

    public static boolean hourArcEnabled(Context context) {
        return Profile.background(context).optBoolean("hourArc", false);
    }

    public static void setHourArcEnabled(Context context, boolean z) {
        try {
            Profile.background(context).put("hourArc", z);
        } catch (Exception e) {
        }
        Profile.saveBackground(context, type(context), value(context), scrim(context));
    }

    public static boolean tempMountainsEnabled(Context context) {
        return Profile.background(context).optBoolean("tempMountains", true);
    }

    public static void setTempMountainsEnabled(Context context, boolean z) {
        try {
            Profile.background(context).put("tempMountains", z);
        } catch (Exception e) {
        }
        Profile.saveBackground(context, type(context), value(context), scrim(context));
    }

    public static boolean fahrenheitEnabled(Context context) {
        return Profile.background(context).optBoolean("fahrenheit", true);
    }

    public static void setFahrenheitEnabled(Context context, boolean z) {
        try {
            Profile.background(context).put("fahrenheit", z);
        } catch (Exception e) {
        }
        Profile.saveBackground(context, type(context), value(context), scrim(context));
    }

    public static String formatTemp(Context context, float f) {
        if (fahrenheitEnabled(context)) {
            return Math.round(((f * 9.0f) / 5.0f) + 32.0f) + "°F";
        }
        return Math.round(f) + "°C";
    }

    public static boolean landmarkEnabled(Context context) {
        return Profile.background(context).optBoolean("landmark", true);
    }

    public static void setLandmarkEnabled(Context context, boolean z) {
        try {
            Profile.background(context).put("landmark", z);
        } catch (Exception e) {
        }
        Profile.saveBackground(context, type(context), value(context), scrim(context));
    }

    public static String landmarkOverride(Context context) {
        return Profile.background(context).optString("landmarkOverride", "auto");
    }

    public static void setLandmarkOverride(Context context, String str) {
        try {
            JSONObject jSONObjectBackground = Profile.background(context);
            if (str == null) {
                str = "auto";
            }
            jSONObjectBackground.put("landmarkOverride", str);
        } catch (Exception e) {
        }
        Profile.saveBackground(context, type(context), value(context), scrim(context));
    }

    public static void setSkyEnabled(Context context, boolean z) {
        String str = DEFAULT_COLOR;
        String str2 = TYPE_COLOR;
        try {
            if (z) {
                if (TYPE_SKY.equals(type(context))) {
                    return;
                }
                JSONObject jSONObjectBackground = Profile.background(context);
                jSONObjectBackground.put("prevType", type(context));
                jSONObjectBackground.put("prevValue", value(context));
                save(context, TYPE_SKY, "Sun & moon cycle");
                return;
            }
            if (TYPE_SKY.equals(type(context))) {
                JSONObject jSONObjectBackground2 = Profile.background(context);
                String strOptString = jSONObjectBackground2.optString("prevType", TYPE_COLOR);
                String strOptString2 = jSONObjectBackground2.optString("prevValue", DEFAULT_COLOR);
                if (TYPE_COLOR.equals(strOptString) || TYPE_GRADIENT.equals(strOptString) || "photo".equals(strOptString)) {
                    str2 = strOptString;
                    str = strOptString2;
                }
                jSONObjectBackground2.remove("prevType");
                jSONObjectBackground2.remove("prevValue");
                save(context, str2, str);
            }
        } catch (Exception e) {
        }
    }

    public static File photoFile(Context context) {
        return new File(context.getFilesDir(), PHOTO_NAME);
    }

    public static boolean photoPresent(Context context) {
        File filePhotoFile = photoFile(context);
        return filePhotoFile.exists() && filePhotoFile.length() > 0;
    }

    public static String effectiveType(Context context) {
        String strType = type(context);
        return (!"photo".equals(strType) || photoPresent(context)) ? strType : TYPE_COLOR;
    }

    public static int colorOf(String str, int i) {
        try {
            return Color.parseColor(str);
        } catch (Exception e) {
            return i;
        }
    }

    public static String colorName(String str) {
        for (String[] strArr : COLORS) {
            if (strArr[1].equalsIgnoreCase(str)) {
                return strArr[0];
            }
        }
        return str;
    }

    public static int[] gradientColors(String str) {
        for (String[] strArr : GRADIENTS) {
            if (strArr[0].equals(str)) {
                return new int[]{colorOf(strArr[1], Ui.BG), colorOf(strArr[2], Ui.BG)};
            }
        }
        return null;
    }

    public static String summary(Context context) {
        String strType = type(context);
        if (TYPE_SKY.equals(strType)) {
            return "Sun & moon cycle" + scrimNote(context);
        }
        if (TYPE_GRADIENT.equals(strType)) {
            return "Gradient · " + value(context);
        }
        if ("photo".equals(strType)) {
            if (photoPresent(context)) {
                return "Photo" + scrimNote(context);
            }
            return "Photo — not on this device (showing default color)";
        }
        return "Solid · " + colorName(value(context)) + scrimNote(context);
    }

    private static String scrimNote(Context context) {
        int iScrim = scrim(context);
        return iScrim > 0 ? " · dimmed " + iScrim + "%" : "";
    }

    public static Bitmap loadPhoto(Context context, int i, int i2) {
        File filePhotoFile = photoFile(context);
        if (!filePhotoFile.exists()) {
            return null;
        }
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            int i3 = 1;
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(filePhotoFile.getAbsolutePath(), options);
            while (true) {
                if (options.outWidth / i3 <= i * 2 && options.outHeight / i3 <= i2 * 2) {
                    BitmapFactory.Options options2 = new BitmapFactory.Options();
                    options2.inSampleSize = i3;
                    return BitmapFactory.decodeFile(filePhotoFile.getAbsolutePath(), options2);
                }
                i3 *= 2;
            }
        } catch (Throwable th) {
            return null;
        }
    }

    public static JSONObject raw(Context context) {
        return Profile.background(context);
    }
}
