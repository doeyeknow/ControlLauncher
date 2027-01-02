/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Ui {
    public static final int DENSITY_MAX = 400;
    public static final int DENSITY_MIN = 200;
    public static final String STATUSBAR_HIDDEN = "hidden";
    public static final String STATUSBAR_SOLID = "solid";
    public static final String STATUSBAR_TRANSPARENT = "transparent";
    private static volatile Context appContext;
    private static String appliedSignature;
    private static Resources dpRes;
    public static int BG = UiTheme.DARK.bg;
    public static int PANEL = UiTheme.DARK.panel;
    public static int SURFACE = UiTheme.DARK.surface;
    public static int SURFACE2 = UiTheme.DARK.surface2;
    public static int TEXT = UiTheme.DARK.text;
    public static int DIM = UiTheme.DARK.dim;
    public static int ACCENT = UiTheme.DARK.accent;
    public static int ACCENT_INK = UiTheme.DARK.accentInk;
    public static int LINE = UiTheme.DARK.line;
    public static int SIGNAL = UiTheme.DARK.signal;
    public static int PINE = UiTheme.DARK.pine;
    public static int PINE_DEEP = UiTheme.DARK.pineDeep;
    public static int PTT_BG = UiTheme.DARK.pttBg;
    public static int PTT_LINE = UiTheme.DARK.pttLine;
    public static int DOT_LINE = UiTheme.DARK.dotLine;
    public static final String[][] CHROME_COLORS = {new String[]{"theme", "Theme"}, new String[]{"accent", "Accent"}, new String[]{"black", "Black"}, new String[]{"white", "White"}, new String[]{"red", "Red"}, new String[]{"orange", "Orange"}, new String[]{"green", "Green"}, new String[]{"blue", "Blue"}, new String[]{"violet", "Violet"}};
    public static final String[][] FONT_FAMILIES = {new String[]{"sans-serif", "Sans"}, new String[]{"sans-serif-condensed", "Condensed"}, new String[]{"serif", "Serif"}, new String[]{"monospace", "Mono"}};
    private static float dpDensity = 1.0f;
    // 3.395 section-info-3.395: tip bodies right after a section move into its ? modal.
    private static final java.util.WeakHashMap<TextView, StringBuilder> SECTION_TIPS = new java.util.WeakHashMap<>();
    private static TextView pendingSection;
    private static Context pendingSectionCtx;

    private Ui() {
    }

    public static String themeId(Context context) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_THEME_ID, "");
            return string == null ? "" : string;
        } catch (Throwable th) {
            return "";
        }
    }

    public static boolean finderStyle(Context context) {
        try {
            return !"control".equals(Prefs.get(context).getString(Prefs.KEY_GUI_STYLE, "finder"));
        } catch (Throwable th) {
            return true;
        }
    }

    public static void setFinderStyle(Context context, boolean z) {
        Prefs.get(context).edit().putString(Prefs.KEY_GUI_STYLE, z ? "finder" : "control").apply();
        refreshTheme(context);
    }

    public static UiTheme activeTheme(Context context) {
        UiTheme uiThemeCustomTheme;
        try {
            if (finderStyle(context)) {
                return Prefs.get(context).getBoolean(Prefs.KEY_THEME_LIGHT, false) ? UiTheme.FINDER_LIGHT : UiTheme.FINDER_DARK;
            }
            String strThemeId = themeId(context);
            if ("photo".equals(strThemeId) && (uiThemeCustomTheme = customTheme(context)) != null) {
                return uiThemeCustomTheme;
            }
            UiTheme.Preset presetById = UiTheme.byId(strThemeId);
            return presetById != null ? presetById.theme : UiTheme.of(Prefs.get(context).getBoolean(Prefs.KEY_THEME_LIGHT, false));
        } catch (Throwable th) {
            return UiTheme.DARK;
        }
    }

    private static UiTheme customTheme(Context context) {
        JSONObject jSONObject;
        JSONArray jSONArrayOptJSONArray;
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_THEME_CUSTOM, "");
            if (string != null && !string.isEmpty() && (jSONArrayOptJSONArray = (jSONObject = new JSONObject(string)).optJSONArray("tokens")) != null && jSONArrayOptJSONArray.length() >= UiTheme.NAMES.length) {
                int length = UiTheme.NAMES.length;
                int[] iArr = new int[length];
                for (int i = 0; i < length; i++) {
                    iArr[i] = jSONArrayOptJSONArray.optInt(i, 0);
                }
                return UiTheme.fromTokens(iArr, jSONObject.optBoolean("light", false));
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isLightTheme(Context context) {
        return activeTheme(context).light;
    }

    public static String themeName(Context context) {
        if (finderStyle(context)) {
            return isLightTheme(context) ? "Finder Light" : "Finder Dark";
        }
        String strThemeId = themeId(context);
        if ("photo".equals(strThemeId) && customTheme(context) != null) {
            return "Photo theme";
        }
        UiTheme.Preset presetById = UiTheme.byId(strThemeId);
        if (presetById != null) {
            return presetById.name;
        }
        return isLightTheme(context) ? "Control Light" : "Control Dark";
    }

    public static void applyPreset(Context context, UiTheme.Preset preset) {
        if (preset == null) {
            return;
        }
        Prefs.get(context).edit().putString(Prefs.KEY_THEME_ID, preset.id).putBoolean(Prefs.KEY_THEME_LIGHT, preset.theme.light).apply();
        Backgrounds.save(context, preset.bgType, preset.bgValue);
        Backgrounds.saveScrim(context, preset.scrim);
        refreshTheme(context);
    }

    public static void applyDarkLight(Context context, boolean z) {
        applyPreset(context, UiTheme.byId(z ? "light" : "dark"));
    }

    public static boolean refreshTheme(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
        UiTheme uiThemeActiveTheme = activeTheme(context);
        String str = themeId(context) + "|" + (finderStyle(context) ? "finder" : "control") + "|" + uiThemeActiveTheme.signature();
        boolean z = appliedSignature == null || !appliedSignature.equals(str);
        BG = uiThemeActiveTheme.bg;
        PANEL = uiThemeActiveTheme.panel;
        SURFACE = uiThemeActiveTheme.surface;
        SURFACE2 = uiThemeActiveTheme.surface2;
        TEXT = uiThemeActiveTheme.text;
        DIM = uiThemeActiveTheme.dim;
        ACCENT = uiThemeActiveTheme.accent;
        ACCENT_INK = uiThemeActiveTheme.accentInk;
        LINE = uiThemeActiveTheme.line;
        SIGNAL = uiThemeActiveTheme.signal;
        PINE = uiThemeActiveTheme.pine;
        PINE_DEEP = uiThemeActiveTheme.pineDeep;
        PTT_BG = uiThemeActiveTheme.pttBg;
        PTT_LINE = uiThemeActiveTheme.pttLine;
        DOT_LINE = uiThemeActiveTheme.dotLine;
        appliedSignature = str;
        return z;
    }

    public static void applyThemeStyle(Activity activity) {
        activity.setTheme(isLightTheme(activity) ? R.style.AppTheme_Light : R.style.AppTheme);
    }

    public static boolean transparentNavbar(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_TRANSPARENT_NAVBAR, false);
    }

    public static String statusBarMode(Context context) {
        String string = Prefs.get(context).getString(Prefs.KEY_STATUSBAR_MODE, null);
        if (!STATUSBAR_HIDDEN.equals(string) && !STATUSBAR_TRANSPARENT.equals(string) && !STATUSBAR_SOLID.equals(string)) {
            return STATUSBAR_HIDDEN;
        }
        return string;
    }

    public static boolean transparentStatusBar(Context context) {
        return !STATUSBAR_SOLID.equals(statusBarMode(context));
    }

    public static boolean hideStatusBar(Activity activity) {
        return (activity instanceof MainActivity) && STATUSBAR_HIDDEN.equals(statusBarMode(activity));
    }

    static float luminance(int i) {
        double dRed = ((double) Color.red(i)) / 255.0d;
        double dGreen = ((double) Color.green(i)) / 255.0d;
        double dBlue = ((double) Color.blue(i)) / 255.0d;
        return (float) (((dRed <= 0.03928d ? dRed / 12.92d : Math.pow((dRed + 0.055d) / 1.055d, 2.4d)) * 0.2126d) + ((dGreen <= 0.03928d ? dGreen / 12.92d : Math.pow((dGreen + 0.055d) / 1.055d, 2.4d)) * 0.7152d) + ((dBlue <= 0.03928d ? dBlue / 12.92d : Math.pow((dBlue + 0.055d) / 1.055d, 2.4d)) * 0.0722d));
    }

    static boolean darkStatusIcons(Activity activity) {
        if (transparentStatusBar(activity) && (activity instanceof MainActivity)) {
            try {
                String strType = Backgrounds.type(activity);
                if (Backgrounds.TYPE_SKY.equals(strType)) {
                    return luminance(SkyCycle.skyTopColorAt(System.currentTimeMillis())) > 0.35f;
                }
                if (!Backgrounds.TYPE_COLOR.equals(strType) && !Backgrounds.TYPE_GRADIENT.equals(strType)) {
                    return false;
                }
                String strValue = Backgrounds.value(activity);
                if (strValue != null && strValue.startsWith("#")) {
                    return luminance(Color.parseColor(strValue)) > 0.35f;
                }
                for (String[] strArr : Backgrounds.GRADIENTS) {
                    if (strArr[0].equals(strValue)) {
                        return luminance(Color.parseColor(strArr[1])) > 0.35f;
                    }
                }
                return false;
            } catch (Throwable th) {
                return false;
            }
        }
        return isLightTheme(activity);
    }

    public static int chromeColor(Context context, String str, int i) {
        if (str == null || "theme".equals(str)) {
            return i;
        }
        switch (str) {
            case "accent":
                return ACCENT;
            case "black":
                return -16052468;
            case "white":
                return -1;
            case "red":
                return -1754827;
            case "orange":
                return -291840;
            case "green":
                return -12345273;
            case "blue":
                return -14776091;
            case "violet":
                return -7461718;
            default:
                return i;
        }
    }

    static int withTransparency(int i, int i2) {
        return (i & 16777215) | (Math.round(((100 - Math.max(0, Math.min(100, i2))) * 255.0f) / 100.0f) << 24);
    }

    public static String dialogStyle(Context context) {
        String string = Prefs.get(context).getString(Prefs.KEY_DIALOG_STYLE, "glass");
        return string == null ? "glass" : string;
    }

    public static int dialogTransparency(Context context) {
        return Math.max(0, Math.min(100, Prefs.get(context).getInt(Prefs.KEY_DIALOG_TRANSPARENCY, 90)));
    }

    public static int dialogCornerDp(Context context) {
        return Math.max(0, Math.min(40, Prefs.get(context).getInt(Prefs.KEY_DIALOG_CORNER, 28)));
    }

    public static int dialogPanelColor(Context context) {
        return withTransparency(chromeColor(context, Prefs.get(context).getString(Prefs.KEY_DIALOG_COLOR, "theme"), isLightTheme(context) ? -1 : -15459818), dialogTransparency(context));
    }

    public static int alertColor() {
        Context context = appContext;
        return context == null ? ACCENT : alertColor(context);
    }

    public static int alertColor(Context context) {
        return chromeColor(context, Prefs.get(context).getString(Prefs.KEY_ALERT_COLOR, "accent"), ACCENT);
    }

    public static AlertDialog.Builder dialogBuilder(Context context) {
        return new AlertDialog.Builder(context) { // from class: app.control.launcher.Ui.1
            @Override // android.app.AlertDialog.Builder
            public AlertDialog create() {
                AlertDialog alertDialogCreate = super.create();
                Ui.styleDialog(alertDialogCreate);
                return alertDialogCreate;
            }

            @Override // android.app.AlertDialog.Builder
            public AlertDialog show() {
                AlertDialog alertDialogShow = super.show();
                Ui.styleDialog(alertDialogShow);
                return alertDialogShow;
            }
        };
    }

    public static void styleDialog(Dialog dialog) {
        if (dialog == null) {
            return;
        }
        try {
            if (dialog.getWindow() == null) {
                return;
            }
            Context context = dialog.getContext();
            refreshTheme(context);
            // Finder plugin light palette must
            // survive dialog styling while the
            // Finder window is resumed.
            FinderPlugin324.applyLight324(context);
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setShape(0);
            gradientDrawable.setColor(dialogPanelColor(context));
            gradientDrawable.setCornerRadius(dp(context, dialogCornerDp(context)));
            gradientDrawable.setStroke(dp(context, 1.0f), withTransparency(alertColor(context), 30));
            dialog.getWindow().setBackgroundDrawable(gradientDrawable);
            WindowManager.LayoutParams attributes = dialog.getWindow().getAttributes();
            attributes.dimAmount = (((100 - dialogTransparency(context)) * 0.45f) / 100.0f) + 0.15f;
            dialog.getWindow().setAttributes(attributes);
            dialog.getWindow().addFlags(2);
        } catch (Throwable th) {
        }
    }

    public static int statusBarTransparency(Context context) {
        if (Prefs.get(context).contains(Prefs.KEY_STATUSBAR_TRANSPARENCY)) {
            return Math.max(0, Math.min(100, Prefs.get(context).getInt(Prefs.KEY_STATUSBAR_TRANSPARENCY, 100)));
        }
        return transparentStatusBar(context) ? 100 : 0;
    }

    public static int navBarTransparency(Context context) {
        if (Prefs.get(context).contains(Prefs.KEY_NAVBAR_TRANSPARENCY)) {
            return Math.max(0, Math.min(100, Prefs.get(context).getInt(Prefs.KEY_NAVBAR_TRANSPARENCY, 0)));
        }
        return transparentNavbar(context) ? 100 : 0;
    }

    public static int statusBarColorValue(Context context) {
        return withTransparency(chromeColor(context, Prefs.get(context).getString(Prefs.KEY_STATUSBAR_COLOR, "theme"), BG), statusBarTransparency(context));
    }

    public static int navBarColorValue(Context context) {
        return withTransparency(chromeColor(context, Prefs.get(context).getString(Prefs.KEY_NAVBAR_COLOR, "theme"), BG), navBarTransparency(context));
    }

    public static String barIcons(Context context) {
        String string = Prefs.get(context).getString(Prefs.KEY_BAR_ICONS, "auto");
        return string == null ? "auto" : string;
    }

    public static boolean showRingSlider(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_SHOW_RING_SLIDER, true);
    }

    public static void applyWindowChrome(Activity activity) {
        boolean zDarkStatusIcons;
        int i;
        try {
            Window window = activity.getWindow();
            if (window == null) {
                return;
            }
            boolean zIsLightTheme = isLightTheme(activity);
            int iAlpha = Color.alpha(navBarColorValue(activity));
            int iAlpha2 = Color.alpha(statusBarColorValue(activity));
            boolean z = true;
            boolean z2 = iAlpha < 255;
            boolean z3 = iAlpha2 < 255 || transparentStatusBar(activity);
            boolean zHideStatusBar = hideStatusBar(activity);
            String strBarIcons = barIcons(activity);
            if ("dark".equals(strBarIcons)) {
                zDarkStatusIcons = true;
            } else {
                zDarkStatusIcons = "light".equals(strBarIcons) ? false : darkStatusIcons(activity);
            }
            if ("dark".equals(strBarIcons)) {
                zIsLightTheme = true;
            } else if ("light".equals(strBarIcons)) {
                zIsLightTheme = false;
            }
            window.setBackgroundDrawable(new ColorDrawable(BG));
            window.addFlags(PKIFailureInfo.systemUnavail);
            window.setStatusBarColor(statusBarColorValue(activity));
            window.setNavigationBarColor(navBarColorValue(activity));
            if (Build.VERSION.SDK_INT >= 29) {
                window.setStatusBarContrastEnforced(!z3);
                window.setNavigationBarContrastEnforced(!z2);
            }
            if (Build.VERSION.SDK_INT >= 30) {
                if (z2 || z3) {
                    z = false;
                }
                window.setDecorFitsSystemWindows(z);
                WindowInsetsController insetsController = window.getInsetsController();
                if (insetsController != null) {
                    int i2 = zDarkStatusIcons ? 8 : 0;
                    if (zIsLightTheme) {
                        i2 |= 16;
                    }
                    insetsController.setSystemBarsAppearance(i2, 24);
                    insetsController.setSystemBarsBehavior(2);
                    if (zHideStatusBar) {
                        insetsController.hide(WindowInsets.Type.statusBars());
                    } else {
                        insetsController.show(WindowInsets.Type.statusBars());
                    }
                }
                return;
            }
            if (!zHideStatusBar) {
                i = 256;
            } else {
                i = 4356;
            }
            if (z3) {
                i |= 1024;
            }
            if (z2) {
                i |= 512;
            }
            if (zDarkStatusIcons) {
                i |= 8192;
            }
            if (zIsLightTheme) {
                i |= 16;
            }
            window.getDecorView().setSystemUiVisibility(i);
        } catch (Throwable th) {
        }
    }

    public static String fontFamily(Context context) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_FONT_FAMILY, "sans-serif");
            for (String[] strArr : FONT_FAMILIES) {
                if (strArr[0].equals(string)) {
                    return string;
                }
            }
        } catch (Throwable th) {
        }
        return "sans-serif";
    }

    public static String fontLabel(Context context) {
        String strFontFamily = fontFamily(context);
        for (String[] strArr : FONT_FAMILIES) {
            if (strArr[0].equals(strFontFamily)) {
                return strArr[1];
            }
        }
        return "Sans";
    }

    public static Typeface typeface(Context context, int i) {
        return Typeface.create(fontFamily(context), i);
    }

    public static void applyFontFamily(View view) {
        TextView textView;
        Typeface typeface;
        if (view == null) {
            return;
        }
        try {
            if ((view instanceof TextView) && (typeface = (textView = (TextView) view).getTypeface()) != Typeface.MONOSPACE) {
                textView.setTypeface(typeface(view.getContext(), typeface == null ? 0 : typeface.getStyle()));
            }
            if (view instanceof ViewGroup) {
                ViewGroup viewGroup = (ViewGroup) view;
                for (int i = 0; i < viewGroup.getChildCount(); i++) {
                    applyFontFamily(viewGroup.getChildAt(i));
                }
            }
        } catch (Throwable th) {
        }
    }

    public static int storedDisplayDensity(Context context) {
        try {
            int i = Prefs.get(context).getInt(Prefs.KEY_DISPLAY_DENSITY, 0);
            if (i <= 0) {
                return 0;
            }
            return Math.max(200, Math.min(DENSITY_MAX, i));
        } catch (Throwable th) {
            return 0;
        }
    }

    public static int displayDensity(Context context) {
        int iStoredDisplayDensity = storedDisplayDensity(context);
        return iStoredDisplayDensity > 0 ? iStoredDisplayDensity : Math.max(200, Math.min(DENSITY_MAX, context.getResources().getDisplayMetrics().densityDpi));
    }

    public static void setDisplayDensity(Context context, int i) {
        Prefs.get(context).edit().putInt(Prefs.KEY_DISPLAY_DENSITY, Math.max(200, Math.min(DENSITY_MAX, i))).apply();
    }

    public static int dp(Context context, float f) {
        Resources resources = context.getResources();
        if (resources != dpRes) {
            dpRes = resources;
            dpDensity = resources.getDisplayMetrics().density;
        }
        return (int) ((dpDensity * f) + (f >= SkyCycle.ICE_SOLID_C ? 0.5f : -0.5f));
    }

    public static GradientDrawable rounded(Context context, int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(0);
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(context, f));
        return gradientDrawable;
    }

    public static GradientDrawable roundedStroke(Context context, int i, float f, int i2) {
        GradientDrawable gradientDrawableRounded = rounded(context, i, f);
        gradientDrawableRounded.setStroke(Math.max(1, dp(context, 1.0f)), i2);
        return gradientDrawableRounded;
    }

    public static void mono(TextView textView) {
        textView.setTypeface(Typeface.MONOSPACE);
    }

    public static void display(TextView textView) {
        textView.setTypeface(typeface(textView.getContext(), 1));
        textView.setLetterSpacing(-0.02f);
    }

    public static LinearLayout column(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(BG);
        return linearLayout;
    }

    public static LinearLayout card(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundedStroke(context, SURFACE, finderStyle(context) ? 10.0f : 14.0f, LINE));
        return linearLayout;
    }

    public static LinearLayout.LayoutParams wrap(int i, int i2, int i3, int i4, Context context) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(dp(context, i), dp(context, i2), dp(context, i3), dp(context, i4));
        return layoutParams;
    }

    public static TextView text(Context context, String str, float f, int i) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextSize(f);
        textView.setTextColor(i);
        textView.setTypeface(typeface(context, 0));
        return textView;
    }

    public static TextView section(final Context context, final String str) {
        TextView tv;
        if (finderStyle(context)) {
            tv = text(context, str + "  ?", 12.0f, DIM);
            tv.setTypeface(typeface(context, 1));
            tv.setPadding(0, dp(context, 18.0f), 0, dp(context, 5.0f));
        } else {
            tv = text(context, str.toUpperCase() + "  ?", 12.0f, ACCENT);
            tv.setTypeface(typeface(context, 1));
            tv.setLetterSpacing(0.16f);
            tv.setPadding(0, dp(context, 22.0f), 0, dp(context, 6.0f));
        }
        SECTION_TIPS.put(tv, new StringBuilder());
        pendingSection = tv;
        pendingSectionCtx = context;
        tv.setOnClickListener(v -> {
            StringBuilder tips = SECTION_TIPS.get(v);
            dialogBuilder(context)
                    .setTitle(str)
                    .setMessage(tips == null || tips.length() == 0
                            ? "No extra info for this section."
                            : tips.toString().trim())
                    .setPositiveButton("OK", null)
                    .show();
        });
        return tv;
    }

    public static TextView body(Context context, String str) {
        TextView textViewText = text(context, str, finderStyle(context) ? 14.0f : 15.0f, DIM);
        textViewText.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.25f);
        // Long explanatory tip directly under a section: hide inline, ? modal carries it.
        // Short status lines stay visible. Consecutive tip bodies all collect.
        if (pendingSection != null && pendingSectionCtx == context
                && str != null && str.trim().length() >= 110) {
            StringBuilder tips = SECTION_TIPS.get(pendingSection);
            if (tips != null) {
                if (tips.length() > 0) tips.append("\n\n");
                tips.append(str.trim());
            }
            textViewText.setVisibility(View.GONE);
        } else if (str != null && str.trim().length() < 110) {
            // a short status/label ends the tip run only if it is not itself a tip;
            // keep pending so a following long tip still collects
        }
        return textViewText;
    }

    public static void clearPendingSection() {
        pendingSection = null;
        pendingSectionCtx = null;
    }

    public static Button settingsBackButton(final Activity activity) {
        Button button = button(activity, "Back to Settings", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.Ui$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                activity.finish();
            }
        });
        return button;
    }

    public static Button button(Context context, String str, boolean z) {
        clearPendingSection();
        Button button = new Button(context);
        button.setText(str);
        button.setAllCaps(false);
        boolean zFinderStyle = finderStyle(context);
        button.setTextSize(zFinderStyle ? 15.0f : 16.0f);
        button.setMinHeight(dp(context, zFinderStyle ? 42.0f : 52.0f));
        if (z) {
            button.setBackground(rounded(context, ACCENT, zFinderStyle ? 6.0f : 9.0f));
            button.setTextColor(ACCENT_INK);
            button.setTypeface(typeface(context, 1));
        } else {
            button.setBackground(roundedStroke(context, SURFACE2, zFinderStyle ? 6.0f : 9.0f, LINE));
            button.setTextColor(TEXT);
            button.setTypeface(typeface(context, 0));
        }
        return button;
    }

    public static View divider(Context context) {
        View view = new View(context);
        view.setBackgroundColor(LINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(context, 1.0f))));
        return view;
    }

    public static LinearLayout row(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    public static TextView sectionLabel(Context context, String str) {
        return section(context, str);
    }

    public static Button smallButton(Context context, String str) {
        clearPendingSection();
        Button button = new Button(context);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        button.setMinHeight(dp(context, finderStyle(context) ? 34.0f : 40.0f));
        // 3.391: clear default Button min
        // width (88dp) -- "?" help rendered
        // as a huge box over Calls text.
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(context, 12.0f), 0, dp(context, 12.0f), 0);
        button.setBackground(roundedStroke(context, SURFACE, finderStyle(context) ? 6.0f : 9.0f, LINE));
        button.setTextColor(TEXT);
        button.setTypeface(typeface(context, 0));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.setMargins(0, dp(context, 4.0f), dp(context, 6.0f), dp(context, 4.0f));
        button.setLayoutParams(layoutParams);
        return button;
    }

    public static EditText input(Context context, String str) {
        clearPendingSection();
        EditText editText = new EditText(context);
        editText.setHint(str);
        editText.setTextSize(16.0f);
        editText.setTextColor(TEXT);
        editText.setHintTextColor(DIM);
        editText.setBackground(roundedStroke(context, SURFACE, finderStyle(context) ? 999.0f : 12.0f, LINE));
        editText.setTypeface(typeface(context, 0));
        editText.setPadding(dp(context, 12.0f), dp(context, 10.0f), dp(context, 12.0f), dp(context, 10.0f));
        editText.setSingleLine(true);
        return editText;
    }

    public static TextView screenTitle(Activity activity, String str) {
        TextView textViewText = text(activity, str, finderStyle(activity) ? 20.0f : 26.0f, TEXT);
        textViewText.setTypeface(typeface(activity, 1));
        textViewText.setPadding(0, dp(activity, 8.0f), 0, dp(activity, 4.0f));
        textViewText.setGravity(8388611);
        return textViewText;
    }
}
