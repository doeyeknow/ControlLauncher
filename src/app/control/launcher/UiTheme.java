/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class UiTheme {
    public static final String PHOTO_ID = "photo";
    public final int accent;
    public final int accentInk;
    public final int bg;
    public final int dim;
    public final int dotLine;
    public final boolean light;
    public final int line;
    public final int panel;
    public final int pine;
    public final int pineDeep;
    public final int pttBg;
    public final int pttLine;
    public final int signal;
    public final int surface;
    public final int surface2;
    public final int text;
    public static final String[] NAMES = {"BG", "PANEL", "SURFACE", "SURFACE2", "TEXT", "DIM", "ACCENT", "ACCENT_INK", "LINE", "SIGNAL", "PINE", "PINE_DEEP", "PTT_BG", "PTT_LINE", "DOT_LINE"};
    public static final UiTheme DARK = new UiTheme(-15722989, -15459818, -15262182, -14800351, -1511959, -7101543, -11870592, -15986162, -14011603, -278748, -15445203, -15977184, -15062240, -13547974, -13414337, false);
    public static final UiTheme LIGHT = new UiTheme(-854543, -1445912, -1, -1840414, -15722989, -10851490, -14779835, -1, -3550007, -4959479, -15445203, -15977184, -2299428, -6440796, -7362667, true);
    public static final UiTheme FINDER_DARK = new UiTheme(-14803426, -14013908, -13882322, -12961220, -657929, -6776673, -16087809, -1, -12040118, -24822, -15445203, -15977184, -13882322, -12040118, -12040118, false);
    public static final UiTheme FINDER_LIGHT = new UiTheme(-1, -855307, -1, -1513235, -14869217, -9539981, -16748061, -1, -2697509, -27392, -15445203, -15977184, -855307, -2697509, -2697509, true);
    public static final Preset[] PRESETS = {new Preset("dark", "Control Dark", "The calm dark look Control has always had.", DARK, Backgrounds.TYPE_COLOR, Backgrounds.DEFAULT_COLOR, 0), new Preset("light", "Control Light", "Light grounds, same green.", LIGHT, Backgrounds.TYPE_COLOR, "#F2F5F1", 0), new Preset("midnight", "Midnight", "Deep blue grounds, ice-blue text and accents.", new UiTheme(-16051680, -15787984, -15457987, -14996401, -1379585, -6310951, -8530948, -16379361, -14271905, -278748, -15445203, -15977184, -15325633, -13743501, -13414278, false), Backgrounds.TYPE_GRADIENT, "Dusk", 8), new Preset("pine", "Pine", "Forest greens with bright spring text.", new UiTheme(-15982822, -15718369, -15453914, -14925262, -1378321, -5782350, -11870592, -16313588, -14202310, -278748, -15445203, -15977184, -15254998, -13673146, -13146034, false), Backgrounds.TYPE_GRADIENT, "Pine shade", 8), new Preset("plum", "Plum", "Violet grounds, lilac text, pink signals.", new UiTheme(-15267034, -14741453, -14150081, -13295534, -791810, -4216602, -4160260, -15004882, -12375197, -757066, -15445203, -15977184, -13952443, -11848848, -11191683, false), Backgrounds.TYPE_GRADIENT, "Plum wine", 8), new Preset("ember", "Ember", "Warm charcoal and ember-orange accents.", new UiTheme(-14938104, -14412533, -13755634, -12770028, -3610, -2575206, -290244, -14413819, -11915749, -340971, -15445203, -15977184, -13426673, -10864096, -9747162, false), Backgrounds.TYPE_GRADIENT, "Ember", 8), new Preset("paper", "Paper", "Warm paper grounds with dark ink and amber accents.", new UiTheme(-527901, -1055280, -521, -1450814, -14411250, -9741499, -4959479, -1, -2570333, -2349530, -15445203, -15977184, -1055800, -3559293, -4217224, true), Backgrounds.TYPE_COLOR, "#F7F1E3", 0)};

    private UiTheme(int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8, int i9, int i10, int i11, int i12, int i13, int i14, int i15, boolean z) {
        this.bg = i;
        this.panel = i2;
        this.surface = i3;
        this.surface2 = i4;
        this.text = i5;
        this.dim = i6;
        this.accent = i7;
        this.accentInk = i8;
        this.line = i9;
        this.signal = i10;
        this.pine = i11;
        this.pineDeep = i12;
        this.pttBg = i13;
        this.pttLine = i14;
        this.dotLine = i15;
        this.light = z;
    }

    public static UiTheme fromTokens(int[] iArr, boolean z) {
        if (iArr == null || iArr.length < NAMES.length) {
            return of(z);
        }
        return new UiTheme(iArr[0], iArr[1], iArr[2], iArr[3], iArr[4], iArr[5], iArr[6], iArr[7], iArr[8], iArr[9], iArr[10], iArr[11], iArr[12], iArr[13], iArr[14], z);
    }

    public static UiTheme of(boolean z) {
        return z ? LIGHT : DARK;
    }

    public int[] all() {
        return new int[]{this.bg, this.panel, this.surface, this.surface2, this.text, this.dim, this.accent, this.accentInk, this.line, this.signal, this.pine, this.pineDeep, this.pttBg, this.pttLine, this.dotLine};
    }

    public String signature() {
        StringBuilder sb = new StringBuilder(this.light ? "L" : "D");
        for (int i : all()) {
            sb.append('|').append(i);
        }
        return sb.toString();
    }

    public static final class Preset {
        public final String bgType;
        public final String bgValue;
        public final String blurb;
        public final String id;
        public final String name;
        public final int scrim;
        public final UiTheme theme;

        private Preset(String str, String str2, String str3, UiTheme uiTheme, String str4, String str5, int i) {
            this.id = str;
            this.name = str2;
            this.blurb = str3;
            this.theme = uiTheme;
            this.bgType = str4;
            this.bgValue = str5;
            this.scrim = i;
        }
    }

    public static Preset byId(String str) {
        if (str == null) {
            return null;
        }
        for (Preset preset : PRESETS) {
            if (preset.id.equals(str)) {
                return preset;
            }
        }
        return null;
    }
}
