package app.control.launcher;

import android.content.Context;
import android.content.ContextWrapper;
import java.io.File;

/**
 * 3.324 Finder plugin (Tim reference images):
 * light window themed like the reference --
 * white content, pale gray sidebar/preview,
 * rounded corners, traffic lights, blue
 * selection, alternating rows, gray toolbar
 * icons, clean sans. Layout/function
 * reference only; no Apple assets.
 * Module ON by default; OFF restores the
 * prior Finder theme/layout.
 */
public final class FinderPlugin324 {
    public static final int CONTENT = 0xFFFFFFFF;
    public static final int SIDEBAR = 0xFFF2F2F5;
    public static final int PREVIEW = 0xFFF7F7F9;
    public static final int TOOLBAR = 0xFFFFFFFF;
    public static final int TEXT = 0xFF1D1D1F;
    public static final int DIM = 0xFF6E6E73;
    public static final int SEPARATOR = 0xFFD8D8DC;
    public static final int SELECTION = 0xFF0066E0;
    public static final int ALT_ROW = 0xFFF5F5F7;
    public static final int SIDEBAR_SEL = 0xFFE3E3E8;
    public static final int ICON_GRAY = 0xFF55565A;

    private FinderPlugin324() {
    }

    public static boolean on(Context ctx) {
        return Modules.isEnabled(ctx,
                Modules.FINDER_PLUGIN);
    }

    /** Marker: finder-plugin-3.324 */
    public static String marker324() {
        return "finder-plugin-3.324";
    }

    /** Apply light Finder palette to the Ui
     *  statics while the Finder window is
     *  resumed; restore() on pause so the
     *  dark ring/home theme is untouched. */
    public static void applyLight324(
            Context ctx) {
        if (!on(ctx) || !isFinderContext326(ctx)) return;
        UiTheme t = UiTheme.FINDER_LIGHT;
        Ui.BG = CONTENT;
        Ui.PANEL = TOOLBAR;
        Ui.SURFACE = CONTENT;
        Ui.SURFACE2 = SIDEBAR;
        Ui.TEXT = TEXT;
        Ui.DIM = DIM;
        Ui.ACCENT = SELECTION;
        Ui.ACCENT_INK = 0xFFFFFFFF;
        Ui.LINE = SEPARATOR;
        Ui.SIGNAL = t.signal;
        Ui.PINE = t.pine;
        Ui.PINE_DEEP = t.pineDeep;
        Ui.PTT_BG = SIDEBAR;
        Ui.PTT_LINE = SEPARATOR;
        Ui.DOT_LINE = SEPARATOR;
    }

    /** Light palette is Finder-window scoped.
     *  3.325 applied it from every dialog when
     *  the module was on, leaking white/blue Ui
     *  statics into the dark ring/home. */
    static boolean isFinderContext326(Context ctx) {
        Context c = ctx;
        while (c != null) {
            if (c instanceof FileManagerActivity) {
                return true;
            }
            if (!(c instanceof ContextWrapper)) break;
            Context base = ((ContextWrapper) c)
                    .getBaseContext();
            if (base == c) break;
            c = base;
        }
        return false;
    }

    public static void restore324(
            Context ctx) {
        Ui.refreshTheme(ctx);
    }

    /** Pure: slide-out search width (dp) at
     *  animation fraction 0..1. */
    public static float searchWidthDp324(
            float fraction) {
        float f = Math.max(0f,
                Math.min(1f, fraction));
        return 190f * f;
    }

    /** Tags stored per absolute path. */
    public static String tags324(
            Context ctx, File file) {
        if (ctx == null || file == null) {
            return "";
        }
        String v = Prefs.get(ctx).getString(
                "finder_tags_324:"
                        + file.getAbsolutePath(),
                "");
        return v == null ? "" : v;
    }

    public static void setTags324(
            Context ctx, File file,
            String tags) {
        if (ctx == null || file == null) {
            return;
        }
        Prefs.get(ctx).edit().putString(
                "finder_tags_324:"
                        + file.getAbsolutePath(),
                tags == null ? ""
                        : tags.trim()).apply();
    }
}
