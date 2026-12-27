package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 3.291 custom unique icons (Tim: "create
 * custom icons that relate to the app,
 * setting, or view" + "I don't want them
 * to be duplicate").
 *
 * Every Control-owned catalog item gets a
 * custom icon: the semantic PageGlyphs
 * base glyph already chosen for that item
 * (gear for Settings, pin for Location,
 * tree for Holiday themes, ...) plus a
 * unique distinguishing detail badge --
 * mini motif (16) x tick count (8) x
 * badge corner (4) = 512 unique details,
 * assigned by catalog index so no two
 * catalog items render identical. Similar
 * functions share the base motif and
 * differ by detail, readable at row size.
 *
 * Catalog: main ring items, settings
 * groups, settings categories, every
 * settings row (old catalog + added rows
 * + module rows), Finder views, and the
 * Settings/Messages/Finder surfaces.
 * Third-party apps keep their real icons.
 * Exceptions by design: contact initial
 * with no photo, alphabet letters,
 * dialer digits, walkie channel numbers.
 *
 * Module "custom_icons" default ON; OFF
 * returns the prior plain glyph set
 * (glyphView/sidebar/surfaces check the
 * gate before calling here).
 */
public final class CustomIcons291 {

    private CustomIcons291() {
    }

    public static final String MARKER =
            "custom-unique-icons-3.291";

    /** 3.292: remaining roads covered --
     *  long-press menus, Finder tabs/
     *  toolbar/places/panes, Messages
     *  origin/chips/reply row, Walkie
     *  actions, decompiler buttons, dock
     *  strip badge, dynamic registry for
     *  CodeModuleHost rows + ring items. */
    public static final String MARKER292 =
            "custom-unique-icons-3.292";

    /** Settings group glyphs (was a local
     *  array in SettingsRing list window). */
    static final int[] GROUP_GLYPHS = {
            0, 32, 3, 18, 7, 10, 11, 5, 28,
            16, 29, 30, 13};

    /** Finder sidebar views + base glyphs. */
    static final String[] FINDER_VIEWS = {
            "Files", "Messages", "Settings",
            "Applications", "Decompiler"};
    static final int[] FINDER_GLYPHS = {
            17, 18, 6, 3, 30};

    /** 3.292 extra catalog: {key, glyph}.
     *  Appended AFTER the 3.291 sections
     *  in catalog() so existing indices
     *  (and badges) never renumber.
     *  PageGlyphs: 0 home 1 browser
     *  2 walkie 3 apps 4 chat 5 activity
     *  6 gear 7 connections 8 image
     *  9 bell 10 shield 11 lock 12 clock
     *  13 info 14 wallet 15 camera
     *  16 battery 17 folder 18 message
     *  19 contacts 20 call 21 edit
     *  22 email 23 social 24 map
     *  25 search 26 close 27 key
     *  28 terminal 29 download 30 puzzle
     *  31 layers 32 radio 33 command
     *  34 delete 35 add-contact 36 video
     *  37 music 38 game 39 book 40 shop
     *  41 health 42 bank 43 weather
     *  44 news 45 note. */
    static final String[][] EXTRA292 = {
        // Long-press: Finder file menu
        {"lp-file/open", "17"},
        {"lp-file/edit", "21"},
        {"lp-file/view-database", "31"},
        {"lp-file/run", "33"},
        {"lp-file/extract-here", "29"},
        {"lp-file/copy", "45"},
        {"lp-file/cut", "21"},
        {"lp-file/rename", "45"},
        {"lp-file/share", "7"},
        {"lp-file/share-hotspot", "32"},
        {"lp-file/copy-path", "24"},
        {"lp-file/details", "13"},
        {"lp-file/delete", "34"},
        // Long-press: Finder thread/message
        {"lp-thread/open", "17"},
        {"lp-thread/copy-number", "19"},
        {"lp-thread/delete-thread", "34"},
        {"lp-message/open", "45"},
        {"lp-message/copy-text", "21"},
        {"lp-message/delete-message", "34"},
        // Long-press: Finder app/decompiler
        {"lp-app/lock-app", "11"},
        {"lp-app/unlock-app", "27"},
        {"lp-app/decompile", "33"},
        {"lp-app/activities", "5"},
        {"lp-app/assets", "8"},
        {"lp-app/databases", "31"},
        {"lp-app/files", "17"},
        {"lp-app/permissions", "10"},
        {"lp-app/extract-apk", "29"},
        {"lp-app/app-info", "13"},
        {"lp-app/force-stop", "26"},
        {"lp-app/clear-cache", "34"},
        {"lp-app/clear-storage", "34"},
        {"lp-app/uninstall", "34"},
        {"lp-app/close", "26"},
        // Long-press: message ring
        {"lp-ringmsg/reply", "18"},
        {"lp-ringmsg/copy-text", "45"},
        {"lp-ringmsg/delete-message", "34"},
        {"lp-ringmsg/open-all", "31"},
        {"lp-ringmsg/remove-all-messages", "34"},
        {"lp-ringthread/open", "17"},
        {"lp-ringthread/reply", "18"},
        {"lp-ringthread/copy-number", "19"},
        {"lp-ringthread/delete-thread", "34"},
        {"lp-ringthread/remove-all-messages", "34"},
        // Contact dialog actions
        {"contact/message", "18"},
        {"contact/call", "20"},
        {"contact/view", "19"},
        {"contact/text", "4"},
        {"contact/email", "22"},
        {"contact/social", "23"},
        {"contact/map", "24"},
        {"contact/edit-contact", "21"},
        {"contact/info", "13"},
        // Finder tabs (type icons reuse
        // finder/<type> from 3.291)
        {"finder-tab/close", "26"},
        {"finder-tab/new", "17"},
        // Finder toolbar + view modes
        {"finder-tool/back", "17"},
        {"finder-tool/forward", "5"},
        {"finder-tool/sidebar", "31"},
        {"finder-tool/sort", "31"},
        {"finder-tool/preview", "8"},
        {"finder-tool/new-folder", "17"},
        {"finder-tool/new-file", "45"},
        {"finder-tool/paste", "45"},
        {"finder-tool/hotspot", "32"},
        {"finder-tool/search", "25"},
        {"finder-tool/grant", "27"},
        {"finder-tool/places", "24"},
        {"finder-view/icon", "3"},
        {"finder-view/list", "45"},
        {"finder-view/column", "31"},
        {"finder-view/gallery", "8"},
        {"finder-view/cover", "36"},
        // Finder sidebar places
        {"finder-place/download", "29"},
        {"finder-place/documents", "45"},
        {"finder-place/pictures", "8"},
        {"finder-place/dcim", "15"},
        {"finder-place/music", "37"},
        {"finder-place/movies", "36"},
        {"finder-place/internal-storage",
                "14"},
        {"finder-place/control-downloads",
                "29"},
        {"finder-place/control-private",
                "11"},
        {"finder-place/root", "28"},
        {"finder-place/storage", "17"},
        {"finder-place/sdcard", "17"},
        {"finder-place/system", "28"},
        {"finder-place/vendor", "28"},
        {"finder-place/product", "28"},
        {"finder-place/apex", "28"},
        {"finder-place/tmp", "17"},
        // Finder messages pane items
        {"finder/thread-folder", "17"},
        {"finder/message-file", "45"},
        {"finder-preview/open", "17"},
        {"finder-preview/actions", "33"},
        {"finder-preview/get-info", "13"},
        {"finder-reader/copy", "45"},
        {"finder-reader/share", "7"},
        {"finder-reader/export", "29"},
        {"finder-sort/name", "45"},
        {"finder-sort/date", "12"},
        {"finder-sort/size", "31"},
        {"finder-sort/kind", "3"},
        {"finder-sort/ascending", "5"},
        {"finder-sort/group", "17"},
        // Message origins (folder fallback
        // + Finder origin badges)
        {"origin/sms", "18"},
        {"origin/rcs", "4"},
        {"origin/group", "19"},
        {"origin/byo", "20"},
        {"origin/relay", "10"},
        {"origin/mesh", "7"},
        {"origin/walkie", "2"},
        {"origin/email", "22"},
        {"origin/app", "3"},
        {"origin/sip", "20"},
        {"origin/mms", "8"},
        {"origin/other", "13"},
        // Messages category chips
        {"chip/sms", "18"},
        {"chip/rcs", "4"},
        {"chip/group", "19"},
        {"chip/byo", "20"},
        {"chip/relay", "10"},
        {"chip/mesh", "7"},
        {"chip/walkie", "2"},
        {"chip/email", "22"},
        {"chip/app", "3"},
        {"chip/sip", "20"},
        {"chip/mms", "8"},
        {"chip/other", "13"},
        // Messages reply row + open-all
        {"msg-reply/call", "20"},
        {"msg-reply/reply", "18"},
        {"msg-reply/add-contact", "35"},
        {"msg-reply/delete", "34"},
        {"msg-reply/archive", "31"},
        {"msg/open-all", "31"},
        // Walkie page actions
        {"walkie/channels", "32"},
        {"walkie/configure", "6"},
        {"walkie/invite", "19"},
        {"walkie/listen-for-invite", "9"},
        {"walkie/make-this-channel-private",
                "11"},
        {"walkie/make-private", "11"},
        {"walkie/tune", "32"},
        {"walkie/history", "12"},
        {"walkie/menu", "31"},
        {"walkie/messages", "18"},
        {"walkie/channel-settings", "6"},
        {"walkie/ch-plus", "32"},
        {"walkie/ch-minus", "32"},
        {"walkie/send", "18"},
        {"walkie/talk", "2"},
        {"walkie/stop", "26"},
        {"walkie/open", "17"},
        {"walkie/close", "26"},
        {"walkie/details", "13"},
        {"walkie/bluetooth", "7"},
        {"walkie/internet", "1"},
        {"walkie/lan", "7"},
        {"walkie/mesh-host", "7"},
        {"walkie/nearby-mesh", "24"},
        {"walkie/listen-in-the-background",
                "9"},
        {"walkie/low-data-mode", "16"},
        {"walkie/play-join-sound", "37"},
        {"walkie/play-high-pitched-join-sound",
                "37"},
        {"walkie/share-join-sound", "7"},
        {"walkie/read-aloud", "39"},
        {"walkie/download-the-speech-model",
                "29"},
        {"walkie/cancel-download", "26"},
        {"walkie/view-encoded-message",
                "11"},
        {"walkie/cancel", "26"},
        // Decompiler front/sidebar buttons
        {"decompiler/make-debuggable", "30"},
        {"decompiler/make-original", "30"},
        {"decompiler/functions", "33"},
        {"decompiler/receivers", "32"},
        {"decompiler/classes", "31"},
        {"decompiler/make-exported", "29"},
        {"decompiler/permissions", "10"},
        {"decompiler/inject-receiver", "33"},
        {"decompiler/commands", "33"},
        {"decompiler/trace", "5"},
        {"decompiler/track", "24"},
        {"decompiler/network", "7"},
        {"decompiler/debug-menu", "30"},
        {"decompiler/processes", "5"},
        {"decompiler/database", "31"},
        {"decompiler/tracing", "5"},
        {"decompiler/components", "31"},
        {"decompiler/files", "17"},
        {"decompiler/activities", "5"},
        {"decompiler/run-as", "28"},
        {"decompiler/values", "45"},
        {"decompiler/changes", "21"},
        {"decompiler/repackage", "29"},
        {"decompiler/script-debugger-10-steps",
                "33"},
        {"decompiler/databases", "31"},
        {"decompiler/api-calls", "7"},
        {"decompiler/listeners", "9"},
        {"decompiler/ads", "10"},
        {"decompiler/backup-app-data", "29"},
        {"decompiler/restore-to-clone", "17"},
        {"decompiler/search", "25"},
        // Dialer strip actions (digits are
        // the stated exception)
        {"dialer/delete", "34"},
        {"dialer/add", "35"},
        {"dialer/call", "20"},
    };

    private static Map<String, int[]> catalog;

    /** key -> {baseGlyph, catalogIndex}.
     *  Deterministic enumeration; index is
     *  the unique detail code. */
    public static synchronized
            Map<String, int[]> catalog() {
        if (catalog != null) return catalog;
        Map<String, int[]> map =
                new LinkedHashMap<>();
        // Main ring items (already unique
        // base glyphs; detail makes the set
        // one family with every other icon).
        for (int i = 0;
                i < Modules.LABELS_ON.length;
                i++) {
            put(map, "main/"
                    + Modules.LABELS_ON[i],
                    Modules.GLYPHS_ON[i]);
        }
        String[][] groups =
                SettingsRing.groups289();
        for (int gi = 0;
                gi < groups.length; gi++) {
            put(map, "group/" + groups[gi][0],
                    gi < GROUP_GLYPHS.length
                            ? GROUP_GLYPHS[gi]
                            : 13);
        }
        String[] cats =
                SettingsRing.categories();
        for (int i = 0; i < cats.length;
                i++) {
            put(map, "category/" + cats[i],
                    i < SettingsRing
                            .CATEGORY_GLYPHS
                            .length
                            ? SettingsRing
                                    .CATEGORY_GLYPHS[i]
                            : 13);
        }
        // Every settings row: added rows
        // keyed by group, catalog rows by
        // category -- exactly the cat arg
        // showListRow receives, so rendering
        // and catalog keys cannot drift.
        for (String[] group : groups) {
            for (String[] opt : SettingsRing
                    .addedRows289(group[0])) {
                put(map, group[0] + "/"
                        + opt[0],
                        parseGlyph(opt));
            }
            for (int ci = 1;
                    ci < group.length; ci++) {
                for (String[] opt
                        : SettingsRing
                                .optionsFor(
                                        group[ci])) {
                    put(map, group[ci] + "/"
                            + opt[0],
                            parseGlyph(opt));
                }
            }
        }
        for (int i = 0;
                i < FINDER_VIEWS.length; i++) {
            put(map, "finder/"
                    + FINDER_VIEWS[i],
                    FINDER_GLYPHS[i]);
        }
        put(map, "surface/settings", 6);
        put(map, "surface/messages", 18);
        put(map, "surface/finder", 17);
        put(map, "surface/camera", 15);
        // 3.292 remaining roads, appended
        // last so 3.291 indices stay put.
        for (String[] e : EXTRA292) {
            int g = 13;
            try {
                g = Integer.parseInt(e[1]);
            } catch (Throwable ignored) {
            }
            put(map, e[0], g);
        }
        // 3.294 camera submenu items,
        // appended last; pin badge keys are
        // ring/15/<label> exactly.
        for (int i = 0;
                i < CameraMenu294.LABELS.length;
                i++) {
            put(map, "ring/15/"
                    + CameraMenu294.LABELS[i],
                    CameraMenu294.GLYPHS[i]);
        }
        // 3.299 camera hierarchy main +
        // submenu labels, appended last.
        String[][] cam299 = {
                {"ring/15/Front", "19"},
                {"ring/15/Back", "15"},
                {"ring/15/Settings", "6"},
                {"ring/15/Back photo", "15"},
                {"ring/15/Back video", "36"},
                {"ring/15/Front flash", "5"},
                {"ring/15/Stabilization",
                        "36"},
                {"ring/15/Camera info", "25"}};
        for (String[] e : cam299) {
            put(map, e[0],
                    Integer.parseInt(e[1]));
        }
        // 3.305 Location submenu items,
        // appended last; pin badge keys are
        // ring/16/<label> exactly. Unique
        // detail per option/category/mode.
        String[][] loc305 = {
                {"ring/16/Share location",
                        "7"},
                {"ring/16/Search nearby",
                        "25"},
                {"ring/16/Map mode", "31"},
                {"ring/16/Share address only",
                        "45"},
                {"ring/16/Share exact"
                        + " location pin", "24"},
                {"ring/16/Restaurants",
                        "40"},
                {"ring/16/Coffee", "5"},
                {"ring/16/Gas", "16"},
                {"ring/16/Groceries", "17"},
                {"ring/16/Pharmacy", "41"},
                {"ring/16/ATM/Bank", "42"},
                {"ring/16/Parking", "31"},
                {"ring/16/Hotels", "0"},
                {"ring/16/Search text",
                        "25"},
                {"ring/16/Auto", "5"},
                {"ring/16/Street", "24"},
                {"ring/16/Satellite", "8"},
                {"ring/16/Hybrid", "31"}};
        for (String[] e : loc305) {
            put(map, e[0],
                    Integer.parseInt(e[1]));
        }
        // 3.315 camera icons (Tim: flash,
        // HDR, zoom, focus), appended last
        // so existing indices never move.
        // Modes items keyed ring/15/<label>;
        // quick/arc/state keys unique.
        String[][] cam315 = {
                {"ring/15/Modes", "31"},
                {"ring/15/Night", "5"},
                {"ring/15/HDR", "8"},
                {"ring/15/Portrait", "19"},
                {"ring/15/RAW photo", "15"},
                {"ring/15/System camera",
                        "15"},
                {"ring/15/System camera"
                        + " settings", "6"},
                {"ring/15/Reset camera", "6"},
                {"camera/flash-off", "5"},
                {"camera/flash-auto", "5"},
                {"camera/flash-on", "5"},
                {"camera/hdr-off", "8"},
                {"camera/hdr-on", "8"},
                {"camera/zoom", "25"},
                {"camera/focus-af", "25"},
                {"camera/focus-manual",
                        "25"},
                {"ring/15/FPS", "5"},
                {"camera/fps", "5"},
                {"camera/modes-back-photo",
                        "31"},
                {"camera/modes-back-video",
                        "31"},
                {"camera/modes-front-photo",
                        "31"},
                {"camera/modes-front-video",
                        "31"},
                {"nearby/search-nearby",
                        "25"},
                {"nearby/restaurants", "40"},
                {"nearby/coffee", "5"},
                {"nearby/gas", "16"},
                {"nearby/groceries", "17"},
                {"nearby/pharmacy", "41"},
                {"nearby/atm-bank", "42"},
                {"nearby/parking", "31"},
                {"nearby/hotels", "0"},
                {"nearby/search-text",
                        "25"},
                // 3.316 Street view main
                // option, appended last.
                {"ring/16/Street view",
                        "24"},
                // 3.316 type icon above +
                // record button under
                // viewfinder, appended last.
                {"camera/type-photo", "15"},
                {"camera/type-video", "36"},
                {"camera/shutter", "15"},
                {"camera/record", "36"},
                {"camera/record-stop",
                        "36"}};
        for (String[] e : cam315) {
            put(map, e[0],
                    Integer.parseInt(e[1]));
        }
        catalog = map;
        return map;
    }

    private static void put(
            Map<String, int[]> map,
            String key, int glyph) {
        if (!map.containsKey(key)) {
            map.put(key, new int[]{glyph,
                    map.size()});
        }
    }

    private static int parseGlyph(
            String[] opt) {
        try {
            return Integer.parseInt(opt[1]);
        } catch (Throwable ignored) {
            return 13;
        }
    }

    /** Catalog index for key, or -1. */
    public static int indexOf(String key) {
        int[] v = catalog().get(key);
        return v == null ? -1 : v[1];
    }

    /** Pure detail encoding: unique for
     *  index 0..511. */
    public static int motifOf(int index) {
        return Math.floorMod(index, 16);
    }

    public static int ticksOf(int index) {
        return Math.floorMod(index / 16, 8);
    }

    public static int cornerOf(int index) {
        return Math.floorMod(index / 128, 4);
    }

    /** Badge variant for detail indices
     *  past the first 512: 0 solid ring
     *  (3.291 look, indices 0..511
     *  unchanged), 1 dashed ring,
     *  2 double ring, 3 square badge.
     *  motif/ticks/corner encode
     *  index % 512, so the full space is
     *  4 x 512 unique details. */
    public static int variantOf(int index) {
        return Math.floorMod(index / 512, 4);
    }

    public static int motifOf292(int index) {
        return motifOf(Math.floorMod(index,
                512));
    }

    public static int ticksOf292(int index) {
        return ticksOf(Math.floorMod(index,
                512));
    }

    public static int cornerOf292(
            int index) {
        return cornerOf(Math.floorMod(index,
                512));
    }

    // ---- dynamic registry (3.292) ----
    // Keys outside the static catalog
    // (CodeModuleHost rows, submenu ring
    // items, contextual dock labels,
    // unknown walkie/decompiler buttons)
    // get a persisted sequential detail
    // index allocated above the catalog,
    // so uniqueness is registry-
    // guaranteed, not hash luck. The
    // allocation survives updates; a key
    // keeps its badge forever.

    private static final Map<String, Integer>
            dynamicCache = new HashMap<>();
    private static boolean dynamicLoaded;

    /** Pure allocator: lowest free index
     *  at or above floor. */
    public static int nextFreeIndex(
            Set<Integer> used, int floor) {
        int i = Math.max(0, floor);
        while (used.contains(i)) i++;
        return i;
    }

    private static synchronized void
            loadDynamic(Context ctx) {
        if (dynamicLoaded || ctx == null) {
            return;
        }
        dynamicLoaded = true;
        try {
            SharedPreferences prefs = ctx
                    .getSharedPreferences(
                            "control_prefs",
                            Context.MODE_PRIVATE);
            String raw = prefs.getString(
                    "icon_dyn_292", "");
            if (raw == null) return;
            for (String line
                    : raw.split("\n")) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                try {
                    dynamicCache.put(
                            line.substring(0, tab),
                            Integer.parseInt(line
                                    .substring(
                                            tab + 1)));
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Detail index for key, allocating
     *  and persisting one for dynamic
     *  keys. Catalog keys return their
     *  catalog index. */
    public static synchronized int
            ensureDynamic(Context ctx,
                    String key) {
        int idx = indexOf(key);
        if (idx >= 0) return idx;
        if (key == null) key = "";
        loadDynamic(ctx);
        Integer have = dynamicCache.get(key);
        if (have != null) return have;
        Set<Integer> used = new HashSet<>(
                dynamicCache.values());
        int alloc = nextFreeIndex(used,
                catalog().size());
        dynamicCache.put(key, alloc);
        if (ctx != null) {
            try {
                StringBuilder sb =
                        new StringBuilder();
                for (Map.Entry<String, Integer> e
                        : dynamicCache
                                .entrySet()) {
                    sb.append(e.getKey())
                            .append('\t')
                            .append(e.getValue())
                            .append('\n');
                }
                ctx.getSharedPreferences(
                        "control_prefs",
                        Context.MODE_PRIVATE)
                        .edit()
                        .putString("icon_dyn_292",
                                sb.toString())
                        .apply();
            } catch (Throwable ignored) {
            }
        }
        return alloc;
    }

    /** Detail index for any key: catalog
     *  index when known, registry index
     *  when allocated, else a stable hash
     *  detail (canvas roads that never
     *  registered; render sites with a
     *  Context call ensureDynamic first). */
    public static int detailIndex(
            String key) {
        int idx = indexOf(key);
        if (idx >= 0) return idx;
        synchronized (CustomIcons291.class) {
            Integer dyn = dynamicCache.get(
                    key == null ? "" : key);
            if (dyn != null) return dyn;
        }
        int h = key == null ? 0
                : key.hashCode();
        return catalog().size()
                + Math.floorMod(h, 512);
    }

    /** Base glyph for a catalog key, or
     *  the fallback for dynamic keys. */
    public static int glyphOf(String key,
            int fallback) {
        int[] v = catalog().get(key);
        return v == null ? fallback : v[0];
    }

    /** Label slug for dynamic keys:
     *  "CH +" -> ch-plus, "Channels (3)"
     *  -> channels, symbols stripped. */
    public static String slug(String label) {
        if (label == null) return "item";
        String s = label.toLowerCase(
                java.util.Locale.US);
        s = s.replace("+", " plus ")
                .replace("\u2212", " minus ");
        StringBuilder sb = new StringBuilder();
        boolean dash = false;
        for (int i = 0; i < s.length();
                i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9')) {
                if (dash && sb.length() > 0) {
                    sb.append('-');
                }
                dash = false;
                sb.append(c);
            } else {
                dash = true;
            }
        }
        // Drop a trailing pure-number token
        // (counts in labels: "Channels 3").
        String out = sb.toString();
        int cut = out.lastIndexOf('-');
        if (cut > 0) {
            String tail =
                    out.substring(cut + 1);
            boolean digits = tail.length() > 0;
            for (int i = 0;
                    i < tail.length(); i++) {
                if (!Character.isDigit(
                        tail.charAt(i))) {
                    digits = false;
                    break;
                }
            }
            if (digits) {
                out = out.substring(0, cut);
            }
        }
        return out.isEmpty() ? "item" : out;
    }

    /** Strip dynamic suffixes from menu
     *  labels so the same action keys the
     *  same icon for every contact:
     *  "Call \u00b7 555-1" -> "Call",
     *  "Email: a@b" -> "Email". */
    public static String normalizeLabel(
            String label) {
        if (label == null) return "";
        String s = label;
        int dot = s.indexOf(" \u00b7 ");
        if (dot > 0) s = s.substring(0, dot);
        int colon = s.indexOf(": ");
        if (colon > 0) {
            s = s.substring(0, colon);
        }
        return s.trim();
    }

    /** Draw base glyph + unique detail
     *  badge centred at cx,cy in a size
     *  box. Paint colour is the accent;
     *  paint state is restored-ish (style
     *  STROKE, round cap/join on exit). */
    public static boolean drawIcon(
            Canvas canvas, String key,
            int glyph, float cx, float cy,
            float size, Paint paint) {
        return drawIcon(canvas, key, glyph,
                cx, cy, size, paint,
                paint.getColor());
    }

    /** Badge accent separate from glyph
     *  colour (long-press hot puck: black
     *  glyph on white, badge needs a
     *  light ring on its dark disc). */
    // 3.324 macOSicons-style recreation
    // (original artwork, no downloaded
    // assets): dimensional squircle,
    // gradient, soft shadow, top highlight,
    // detailed semantic glyph + badge.
    private static final Paint squirclePaint324 =
            new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF squircleRect324 =
            new RectF();
    private static float squircleSize324 = -1f;
    private static int squircleColor324;

    /** Marker: squircle-icons-3.324 */
    public static String
            squircleIcons324Marker() {
        return "squircle-icons-3.324";
    }

    private static void drawSquircle324(
            Canvas canvas, float cx, float cy,
            float size, int accent) {
        float half = size * 0.52f;
        float r = size * 0.24f;
        Paint p = squirclePaint324;
        // soft shadow
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55000000);
        squircleRect324.set(cx - half,
                cy - half + size * 0.035f,
                cx + half,
                cy + half + size * 0.035f);
        canvas.drawRoundRect(squircleRect324,
                r, r, p);
        // dimensional gradient body
        if (squircleSize324 != size
                || squircleColor324 != accent) {
            squircleSize324 = size;
            squircleColor324 = accent;
            int top = blend324(accent,
                    0xFFFFFFFF, 0.35f);
            int mid = blend324(accent,
                    0xFF101A24, 0.55f);
            int bot = blend324(accent,
                    0xFF05090E, 0.82f);
            p.setShader(new android.graphics
                    .LinearGradient(0f, -half,
                            0f, half,
                            new int[]{top, mid, bot},
                            new float[]{0f, 0.55f, 1f},
                            android.graphics.Shader
                                    .TileMode.CLAMP));
        }
        canvas.save();
        canvas.translate(cx, cy);
        squircleRect324.set(-half, -half,
                half, half);
        canvas.drawRoundRect(squircleRect324,
                r, r, p);
        // top highlight
        p.setShader(null);
        p.setColor(0x33FFFFFF);
        squircleRect324.set(-half * 0.86f,
                -half * 0.92f, half * 0.86f,
                -half * 0.18f);
        canvas.drawRoundRect(squircleRect324,
                r * 0.8f, r * 0.8f, p);
        // rim
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f,
                size * 0.022f));
        p.setColor(blend324(accent,
                0xFFFFFFFF, 0.25f));
        squircleRect324.set(-half, -half,
                half, half);
        canvas.drawRoundRect(squircleRect324,
                r, r, p);
        canvas.restore();
        p.setStyle(Paint.Style.FILL);
    }

    private static int blend324(int a, int b,
            float f) {
        int r = (int) (((a >> 16) & 255)
                * (1f - f)
                + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255)
                * (1f - f)
                + ((b >> 8) & 255) * f);
        int bl = (int) ((a & 255) * (1f - f)
                + (b & 255) * f);
        return 0xFF000000 | (r << 16)
                | (g << 8) | bl;
    }

    public static boolean drawIcon(
            Canvas canvas, String key,
            int glyph, float cx, float cy,
            float size, Paint paint,
            int badgeAccent) {
        // 3.328 Holographic 3D canvas road
        // (messages, long-press, decompiler
        // and every drawIcon surface).
        if (HolographicIcons328.selectedByPack()) {
            HolographicIcons328.draw(canvas, key, glyph, cx, cy, size * 1.08f, paint.getAlpha(), true, true);
            return true;
        }
        // 3.330 (Tim): no square/squircle tile
        // behind the icon and no small badge
        // overlay. Glyph itself is the icon,
        // full-size on the caller's disc/row.
        return drawBaseGlyph(canvas,
                glyph, cx, cy, size * 0.92f,
                paint);
    }

    static boolean drawBaseGlyph(
            Canvas canvas, int glyph,
            float cx, float cy, float size,
            Paint paint) {
        try {
            Class<?> pg = Class.forName(
                    "app.control.launcher"
                            + ".PageGlyphs");
            Method draw = pg.getDeclaredMethod(
                    "draw", Canvas.class,
                    int.class, float.class,
                    float.class, float.class,
                    Paint.class);
            draw.setAccessible(true);
            draw.invoke(null, canvas, glyph,
                    cx, cy, size, paint);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Unique detail badge: dark disc with
     *  accent ring + mini motif at the
     *  encoded corner, tick dots along the
     *  bottom edge. */
    public static void drawBadge(
            Canvas canvas, String key,
            float cx, float cy, float size,
            int accent) {
        // 3.330 (Tim): detail badge removed on
        // every pack/surface. Meaningful lock /
        // notification badges draw elsewhere.
        if (true) return;
        try {
            int idx = detailIndex(key);
            int corner = cornerOf292(idx);
            int variant = variantOf(idx);
            float sx = (corner == 0
                    || corner == 3) ? 1f : -1f;
            float sy = corner < 2 ? 1f : -1f;
            float bx = cx + sx * size * 0.33f;
            float by = cy + sy * size * 0.33f;
            float br = size * 0.205f;
            Paint p = new Paint(
                    Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF0B141A);
            if (variant == 3) {
                canvas.drawRect(bx - br, by - br,
                        bx + br, by + br, p);
            } else {
                canvas.drawCircle(bx, by, br, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(accent);
            p.setStrokeWidth(Math.max(1.2f,
                    size * 0.038f));
            if (variant == 1) {
                p.setPathEffect(
                        new DashPathEffect(
                                new float[]{
                                        br * 0.55f,
                                        br * 0.38f},
                                0f));
            }
            if (variant == 3) {
                canvas.drawRect(bx - br, by - br,
                        bx + br, by + br, p);
            } else {
                canvas.drawCircle(bx, by, br, p);
                if (variant == 2) {
                    canvas.drawCircle(bx, by,
                            br * 0.78f, p);
                }
            }
            p.setPathEffect(null);
            // 3.324 (Tim): detail badge is
            // semantically relevant where the
            // key names a known action/object;
            // abstract unique motif otherwise.
            if (!drawSemantic324(canvas, key,
                    bx, by, br * 1.15f, p)) {
                drawMotif(canvas,
                        motifOf292(idx),
                        bx, by, br * 1.15f, p);
            }
            int ticks = ticksOf292(idx);
            p.setStyle(Paint.Style.FILL);
            float tr = Math.max(1.1f,
                    size * 0.026f);
            for (int i = 0; i < ticks; i++) {
                float tx = cx - size * 0.36f
                        + i * size * 0.105f;
                canvas.drawCircle(tx,
                        cy + size * 0.455f,
                        tr, p);
            }
        } catch (Throwable ignored) {
        }
    }


    /** Marker: semantic-icons-3.324 */
    public static String
            semanticIcons324Marker() {
        return "semantic-icons-3.324";
    }

    /** Pure 3.324 semantic detail kind for
     *  an icon key, or "" when unknown. */
    public static String semanticKind324(
            String key) {
        String k = key == null ? ""
                : key.toLowerCase(
                        java.util.Locale.US);
        String[][] rules = {
            {"delete", "trash", "remove",
                    "erase", "clear"},
            {"edit", "pencil", "draw",
                    "rename", "write"},
            {"share", "send", "forward"},
            {"search", "find", "nearby",
                    "browse"},
            {"camera", "photo", "capture",
                    "selfie", "image",
                    "gallery", "picture"},
            {"location", "map", "gps",
                    "place", "street"},
            {"message", "chat", "sms",
                    "mail", "email", "inbox"},
            {"call", "phone", "dial",
                    "voicemail", "walkie",
                    "talk", "radio"},
            {"lock", "security", "privacy",
                    "password", "fingerprint",
                    "kiosk", "suspend"},
            {"download", "install",
                    "import", "restore",
                    "backup"},
            {"upload", "export", "publish",
                    "push"},
            {"video", "play", "record",
                    "movie"},
            {"music", "audio", "sound",
                    "volume", "speaker",
                    "mic", "voice"},
            {"file", "folder", "finder",
                    "document", "zip",
                    "archive"},
            {"setting", "config", "option",
                    "module", "toggle",
                    "preference"},
            {"home", "house", "scene",
                    "holiday", "wallpaper"},
            {"back", "return", "undo",
                    "exit", "close"},
            {"add", "plus", "new",
                    "create"},
            {"check", "enable", "allow",
                    "confirm", "done"},
            {"warn", "alert", "error",
                    "block", "filter"},
            {"info", "about", "diagnostic",
                    "detail", "help"},
            {"refresh", "reload", "sync",
                    "update", "restart"},
            {"wifi", "mesh", "hotspot",
                    "network", "vpn",
                    "connection", "bluetooth",
                    "relay", "bridge"},
            {"battery", "power", "charge"},
            {"clock", "time", "timer",
                    "calendar", "schedule",
                    "history", "recent"},
            {"contact", "person", "people",
                    "account", "profile"},
            {"star", "favorite", "pin"},
            {"eye", "view", "preview",
                    "show", "visible"},
            {"flash", "light", "bright",
                    "torch", "hdr"},
            {"zoom", "focus", "lens",
                    "macro", "aspect",
                    "grid", "crop", "layer",
                    "effect", "level",
                    "text", "lasso"},
            {"app", "application",
                    "launcher", "ring",
                    "menu", "dock", "slider",
                    "tilt", "pressure",
                    "keyboard", "gesture"},
        };
        String[] kinds = {"delete", "edit",
                "share", "search", "camera",
                "location", "message", "call",
                "lock", "download", "upload",
                "video", "audio", "file",
                "settings", "home", "back",
                "add", "check", "warn",
                "info", "refresh", "network",
                "battery", "clock", "person",
                "star", "eye", "flash",
                "optics", "app"};
        for (int i = 0; i < rules.length;
                i++) {
            for (String w : rules[i]) {
                if (k.contains(w)) {
                    return kinds[i];
                }
            }
        }
        return "";
    }

    private static boolean drawSemantic324(
            Canvas canvas, String key,
            float cx, float cy, float size,
            Paint p) {
        String kind = semanticKind324(key);
        if (kind.isEmpty()) return false;
        float h = size / 2f;
        Path path = new Path();
        p.setStyle(Paint.Style.STROKE);
        switch (kind) {
            case "delete":
                canvas.drawLine(cx - h * .8f,
                        cy - h * .55f,
                        cx + h * .8f,
                        cy - h * .55f, p);
                path.moveTo(cx - h * .6f,
                        cy - h * .3f);
                path.lineTo(cx + h * .6f,
                        cy - h * .3f);
                path.lineTo(cx + h * .45f,
                        cy + h * .85f);
                path.lineTo(cx - h * .45f,
                        cy + h * .85f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawLine(cx,
                        cy - h * .05f, cx,
                        cy + h * .6f, p);
                break;
            case "edit":
                path.moveTo(cx - h * .7f,
                        cy + h * .8f);
                path.lineTo(cx - h * .45f,
                        cy + h * .25f);
                path.lineTo(cx + h * .55f,
                        cy - h * .75f);
                path.lineTo(cx + h * .8f,
                        cy - h * .5f);
                path.lineTo(cx - h * .2f,
                        cy + h * .5f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawLine(cx - h * .8f,
                        cy + h * .9f,
                        cx + h * .4f,
                        cy + h * .9f, p);
                break;
            case "share":
                canvas.drawLine(cx - h * .55f,
                        cy, cx + h * .5f,
                        cy - h * .65f, p);
                canvas.drawLine(cx - h * .55f,
                        cy, cx + h * .5f,
                        cy + h * .65f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx - h * .6f,
                        cy, h * .28f, p);
                canvas.drawCircle(cx + h * .6f,
                        cy - h * .7f,
                        h * .28f, p);
                canvas.drawCircle(cx + h * .6f,
                        cy + h * .7f,
                        h * .28f, p);
                break;
            case "search":
                canvas.drawCircle(cx - h * .15f,
                        cy - h * .15f,
                        h * .55f, p);
                canvas.drawLine(cx + h * .3f,
                        cy + h * .3f,
                        cx + h * .8f,
                        cy + h * .8f, p);
                break;
            case "camera":
                canvas.drawRoundRect(
                        new RectF(cx - h * .85f,
                                cy - h * .55f,
                                cx + h * .85f,
                                cy + h * .7f),
                        h * .2f, h * .2f, p);
                canvas.drawCircle(cx, cy,
                        h * .38f, p);
                canvas.drawCircle(cx, cy,
                        h * .16f, p);
                canvas.drawLine(cx - h * .3f,
                        cy - h * .55f,
                        cx - h * .15f,
                        cy - h * .85f, p);
                canvas.drawLine(cx + h * .3f,
                        cy - h * .55f,
                        cx + h * .15f,
                        cy - h * .85f, p);
                break;
            case "location":
                path.moveTo(cx, cy + h * .9f);
                path.cubicTo(cx - h * .75f,
                        cy + h * .1f,
                        cx - h * .55f,
                        cy - h * .85f, cx,
                        cy - h * .85f);
                path.cubicTo(cx + h * .55f,
                        cy - h * .85f,
                        cx + h * .75f,
                        cy + h * .1f, cx,
                        cy + h * .9f);
                canvas.drawPath(path, p);
                canvas.drawCircle(cx,
                        cy - h * .25f,
                        h * .28f, p);
                break;
            case "message":
                canvas.drawRoundRect(
                        new RectF(cx - h * .85f,
                                cy - h * .65f,
                                cx + h * .85f,
                                cy + h * .45f),
                        h * .3f, h * .3f, p);
                path.moveTo(cx - h * .3f,
                        cy + h * .45f);
                path.lineTo(cx - h * .45f,
                        cy + h * .9f);
                path.lineTo(cx + h * .1f,
                        cy + h * .45f);
                canvas.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = -1; i <= 1; i++) {
                    canvas.drawCircle(
                            cx + i * h * .42f,
                            cy - h * .1f,
                            h * .11f, p);
                }
                break;
            case "call":
                canvas.drawArc(new RectF(
                        cx - h * .8f,
                        cy - h * .8f,
                        cx + h * .8f,
                        cy + h * .8f),
                        35f, 110f, false, p);
                canvas.drawArc(new RectF(
                        cx - h * .45f,
                        cy - h * .45f,
                        cx + h * .45f,
                        cy + h * .45f),
                        35f, 110f, false, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx, cy,
                        h * .18f, p);
                break;
            case "lock":
                canvas.drawRoundRect(
                        new RectF(cx - h * .65f,
                                cy - h * .1f,
                                cx + h * .65f,
                                cy + h * .85f),
                        h * .18f, h * .18f, p);
                canvas.drawArc(new RectF(
                        cx - h * .45f,
                        cy - h * .9f,
                        cx + h * .45f,
                        cy + h * .15f),
                        180f, 180f, false, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx,
                        cy + h * .3f,
                        h * .16f, p);
                break;
            case "download":
            case "upload": {
                float dir = "download"
                        .equals(kind) ? 1f : -1f;
                canvas.drawLine(cx,
                        cy - dir * h * .8f, cx,
                        cy + dir * h * .45f, p);
                path.moveTo(cx - h * .45f,
                        cy + dir * h * .05f);
                path.lineTo(cx,
                        cy + dir * h * .55f);
                path.lineTo(cx + h * .45f,
                        cy + dir * h * .05f);
                canvas.drawPath(path, p);
                canvas.drawLine(cx - h * .8f,
                        cy + h * .85f,
                        cx + h * .8f,
                        cy + h * .85f, p);
                break;
            }
            case "video":
                path.moveTo(cx - h * .45f,
                        cy - h * .7f);
                path.lineTo(cx + h * .75f, cy);
                path.lineTo(cx - h * .45f,
                        cy + h * .7f);
                path.close();
                p.setStyle(Paint.Style.FILL);
                canvas.drawPath(path, p);
                break;
            case "audio":
                canvas.drawLine(cx + h * .35f,
                        cy - h * .8f,
                        cx + h * .35f,
                        cy + h * .45f, p);
                canvas.drawLine(cx + h * .35f,
                        cy - h * .8f,
                        cx + h * .8f,
                        cy - h * .55f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx + h * .1f,
                        cy + h * .55f,
                        h * .3f, p);
                break;
            case "file":
                path.moveTo(cx - h * .85f,
                        cy + h * .7f);
                path.lineTo(cx - h * .85f,
                        cy - h * .45f);
                path.lineTo(cx - h * .25f,
                        cy - h * .45f);
                path.lineTo(cx, cy - h * .15f);
                path.lineTo(cx + h * .85f,
                        cy - h * .15f);
                path.lineTo(cx + h * .85f,
                        cy + h * .7f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawLine(cx - h * .85f,
                        cy + h * .05f,
                        cx + h * .85f,
                        cy + h * .05f, p);
                break;
            case "settings":
                canvas.drawCircle(cx, cy,
                        h * .38f, p);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    canvas.drawLine(
                            cx + (float) Math.cos(a)
                                    * h * .55f,
                            cy + (float) Math.sin(a)
                                    * h * .55f,
                            cx + (float) Math.cos(a)
                                    * h * .85f,
                            cy + (float) Math.sin(a)
                                    * h * .85f, p);
                }
                break;
            case "home":
                path.moveTo(cx - h * .85f,
                        cy + h * .05f);
                path.lineTo(cx, cy - h * .85f);
                path.lineTo(cx + h * .85f,
                        cy + h * .05f);
                canvas.drawPath(path, p);
                canvas.drawRect(cx - h * .55f,
                        cy + h * .05f,
                        cx + h * .55f,
                        cy + h * .85f, p);
                canvas.drawRect(cx - h * .18f,
                        cy + h * .35f,
                        cx + h * .18f,
                        cy + h * .85f, p);
                break;
            case "back":
                path.moveTo(cx + h * .8f,
                        cy - h * .55f);
                path.lineTo(cx - h * .55f,
                        cy - h * .55f);
                path.lineTo(cx - h * .55f,
                        cy + h * .1f);
                path.lineTo(cx + h * .35f,
                        cy + h * .1f);
                canvas.drawPath(path, p);
                path.reset();
                path.moveTo(cx - h * .15f,
                        cy - h * .9f);
                path.lineTo(cx - h * .75f,
                        cy - h * .55f);
                path.lineTo(cx - h * .15f,
                        cy - h * .2f);
                canvas.drawPath(path, p);
                break;
            case "add":
                canvas.drawLine(cx, cy - h * .8f,
                        cx, cy + h * .8f, p);
                canvas.drawLine(cx - h * .8f,
                        cy, cx + h * .8f,
                        cy, p);
                canvas.drawCircle(cx, cy,
                        h * .92f, p);
                break;
            case "check":
                path.moveTo(cx - h * .75f, cy);
                path.lineTo(cx - h * .2f,
                        cy + h * .6f);
                path.lineTo(cx + h * .8f,
                        cy - h * .65f);
                canvas.drawPath(path, p);
                break;
            case "warn":
                path.moveTo(cx, cy - h * .85f);
                path.lineTo(cx + h * .85f,
                        cy + h * .7f);
                path.lineTo(cx - h * .85f,
                        cy + h * .7f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawLine(cx,
                        cy - h * .3f, cx,
                        cy + h * .25f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx,
                        cy + h * .5f,
                        h * .1f, p);
                break;
            case "info":
                canvas.drawCircle(cx, cy,
                        h * .85f, p);
                canvas.drawLine(cx,
                        cy - h * .05f, cx,
                        cy + h * .55f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx,
                        cy - h * .45f,
                        h * .13f, p);
                break;
            case "refresh":
                canvas.drawArc(new RectF(
                        cx - h * .75f,
                        cy - h * .75f,
                        cx + h * .75f,
                        cy + h * .75f),
                        -60f, 300f, false, p);
                path.moveTo(cx + h * .75f,
                        cy - h * .35f);
                path.lineTo(cx + h * .35f,
                        cy - h * .75f);
                path.lineTo(cx + h * .85f,
                        cy - h * .85f);
                canvas.drawPath(path, p);
                break;
            case "network":
                for (int i = 0; i < 3; i++) {
                    float r = h * (.35f + i * .3f);
                    canvas.drawArc(new RectF(
                            cx - r, cy - r + h * .45f,
                            cx + r, cy + r + h * .45f),
                            215f, 110f, false, p);
                }
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx,
                        cy + h * .55f,
                        h * .14f, p);
                break;
            case "battery":
                canvas.drawRoundRect(
                        new RectF(cx - h * .85f,
                                cy - h * .45f,
                                cx + h * .65f,
                                cy + h * .45f),
                        h * .15f, h * .15f, p);
                canvas.drawLine(cx + h * .85f,
                        cy - h * .2f,
                        cx + h * .85f,
                        cy + h * .2f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawRect(cx - h * .65f,
                        cy - h * .25f,
                        cx + h * .15f,
                        cy + h * .25f, p);
                break;
            case "clock":
                canvas.drawCircle(cx, cy,
                        h * .85f, p);
                canvas.drawLine(cx, cy, cx,
                        cy - h * .55f, p);
                canvas.drawLine(cx, cy,
                        cx + h * .45f,
                        cy + h * .2f, p);
                break;
            case "person":
                canvas.drawCircle(cx,
                        cy - h * .4f,
                        h * .38f, p);
                canvas.drawArc(new RectF(
                        cx - h * .7f,
                        cy - h * .05f,
                        cx + h * .7f,
                        cy + h * .95f),
                        180f, 180f, false, p);
                break;
            case "star":
                for (int i = 0; i < 5; i++) {
                    double a = -Math.PI / 2
                            + i * 2 * Math.PI / 5;
                    double a2 = a + Math.PI / 5;
                    float x1 = cx + (float)
                            Math.cos(a) * h * .9f;
                    float y1 = cy + (float)
                            Math.sin(a) * h * .9f;
                    float x2 = cx + (float)
                            Math.cos(a2) * h * .42f;
                    float y2 = cy + (float)
                            Math.sin(a2) * h * .42f;
                    if (i == 0) path.moveTo(x1, y1);
                    else path.lineTo(x1, y1);
                    path.lineTo(x2, y2);
                }
                path.close();
                canvas.drawPath(path, p);
                break;
            case "eye":
                path.moveTo(cx - h * .9f, cy);
                path.cubicTo(cx - h * .4f,
                        cy - h * .75f,
                        cx + h * .4f,
                        cy - h * .75f,
                        cx + h * .9f, cy);
                path.cubicTo(cx + h * .4f,
                        cy + h * .75f,
                        cx - h * .4f,
                        cy + h * .75f,
                        cx - h * .9f, cy);
                canvas.drawPath(path, p);
                canvas.drawCircle(cx, cy,
                        h * .32f, p);
                break;
            case "flash":
                path.moveTo(cx + h * .15f,
                        cy - h * .9f);
                path.lineTo(cx - h * .55f,
                        cy + h * .15f);
                path.lineTo(cx - h * .05f,
                        cy + h * .15f);
                path.lineTo(cx - h * .2f,
                        cy + h * .9f);
                path.lineTo(cx + h * .6f,
                        cy - h * .2f);
                path.lineTo(cx + h * .1f,
                        cy - h * .2f);
                path.close();
                p.setStyle(Paint.Style.FILL);
                canvas.drawPath(path, p);
                break;
            case "optics":
                canvas.drawCircle(cx, cy,
                        h * .8f, p);
                canvas.drawCircle(cx, cy,
                        h * .45f, p);
                canvas.drawLine(cx - h * .9f,
                        cy, cx - h * .55f,
                        cy, p);
                canvas.drawLine(cx + h * .55f,
                        cy, cx + h * .9f,
                        cy, p);
                canvas.drawLine(cx,
                        cy - h * .9f, cx,
                        cy - h * .55f, p);
                canvas.drawLine(cx,
                        cy + h * .55f, cx,
                        cy + h * .9f, p);
                break;
            default: // app grid
                for (int r = 0; r < 2; r++) {
                    for (int c = 0; c < 2; c++) {
                        canvas.drawRoundRect(
                                new RectF(
                                        cx - h * .8f
                                                + c * h * .9f,
                                        cy - h * .8f
                                                + r * h * .9f,
                                        cx - h * .15f
                                                + c * h * .9f,
                                        cy - h * .15f
                                                + r * h * .9f),
                                h * .12f, h * .12f,
                                p);
                    }
                }
                break;
        }
        p.setStyle(Paint.Style.STROKE);
        return true;
    }

    /** 16 mini motifs in a box of the
     *  given size centred at cx,cy. */
    private static void drawMotif(
            Canvas canvas, int motif,
            float cx, float cy, float size,
            Paint p) {
        float h = size / 2f;
        Path path = new Path();
        switch (motif) {
            case 0: // dot
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx, cy,
                        h * 0.42f, p);
                p.setStyle(Paint.Style.STROKE);
                break;
            case 1: // ring
                canvas.drawCircle(cx, cy,
                        h * 0.72f, p);
                break;
            case 2: // triangle
                path.moveTo(cx, cy - h * 0.8f);
                path.lineTo(cx + h * 0.78f,
                        cy + h * 0.62f);
                path.lineTo(cx - h * 0.78f,
                        cy + h * 0.62f);
                path.close();
                canvas.drawPath(path, p);
                break;
            case 3: // square
                canvas.drawRect(cx - h * 0.68f,
                        cy - h * 0.68f,
                        cx + h * 0.68f,
                        cy + h * 0.68f, p);
                break;
            case 4: // diamond
                path.moveTo(cx, cy - h * 0.85f);
                path.lineTo(cx + h * 0.68f, cy);
                path.lineTo(cx, cy + h * 0.85f);
                path.lineTo(cx - h * 0.68f, cy);
                path.close();
                canvas.drawPath(path, p);
                break;
            case 5: // cross X
                canvas.drawLine(cx - h * 0.62f,
                        cy - h * 0.62f,
                        cx + h * 0.62f,
                        cy + h * 0.62f, p);
                canvas.drawLine(cx + h * 0.62f,
                        cy - h * 0.62f,
                        cx - h * 0.62f,
                        cy + h * 0.62f, p);
                break;
            case 6: // plus
                canvas.drawLine(cx, cy - h * 0.78f,
                        cx, cy + h * 0.78f, p);
                canvas.drawLine(cx - h * 0.78f,
                        cy, cx + h * 0.78f,
                        cy, p);
                break;
            case 7: // bars
                for (int i = -1; i <= 1; i++) {
                    float x = cx + i * h * 0.55f;
                    float top = cy - h
                            * (i == 0 ? 0.8f
                                    : 0.45f);
                    canvas.drawLine(x, top, x,
                            cy + h * 0.72f, p);
                }
                break;
            case 8: // arc
                canvas.drawArc(new RectF(
                        cx - h * 0.78f,
                        cy - h * 0.78f,
                        cx + h * 0.78f,
                        cy + h * 0.78f),
                        200f, 220f, false, p);
                break;
            case 9: // 4-point star
                path.moveTo(cx, cy - h * 0.9f);
                path.lineTo(cx + h * 0.22f,
                        cy - h * 0.22f);
                path.lineTo(cx + h * 0.9f, cy);
                path.lineTo(cx + h * 0.22f,
                        cy + h * 0.22f);
                path.lineTo(cx, cy + h * 0.9f);
                path.lineTo(cx - h * 0.22f,
                        cy + h * 0.22f);
                path.lineTo(cx - h * 0.9f, cy);
                path.lineTo(cx - h * 0.22f,
                        cy - h * 0.22f);
                path.close();
                canvas.drawPath(path, p);
                break;
            case 10: // bolt
                path.moveTo(cx + h * 0.25f,
                        cy - h * 0.9f);
                path.lineTo(cx - h * 0.45f,
                        cy + h * 0.1f);
                path.lineTo(cx - h * 0.02f,
                        cy + h * 0.1f);
                path.lineTo(cx - h * 0.25f,
                        cy + h * 0.9f);
                path.lineTo(cx + h * 0.45f,
                        cy - h * 0.12f);
                path.lineTo(cx + h * 0.02f,
                        cy - h * 0.12f);
                path.close();
                canvas.drawPath(path, p);
                break;
            case 11: // wave
                path.moveTo(cx - h * 0.85f, cy);
                path.quadTo(cx - h * 0.42f,
                        cy - h * 0.75f, cx, cy);
                path.quadTo(cx + h * 0.42f,
                        cy + h * 0.75f,
                        cx + h * 0.85f, cy);
                canvas.drawPath(path, p);
                break;
            case 12: // chevron up
                path.moveTo(cx - h * 0.75f,
                        cy + h * 0.45f);
                path.lineTo(cx, cy - h * 0.55f);
                path.lineTo(cx + h * 0.75f,
                        cy + h * 0.45f);
                canvas.drawPath(path, p);
                break;
            case 13: // grid dots
                p.setStyle(Paint.Style.FILL);
                for (int ix = -1; ix <= 1;
                        ix += 2) {
                    for (int iy = -1; iy <= 1;
                            iy += 2) {
                        canvas.drawCircle(
                                cx + ix
                                        * h * 0.42f,
                                cy + iy
                                        * h * 0.42f,
                                h * 0.2f, p);
                    }
                }
                p.setStyle(Paint.Style.STROKE);
                break;
            case 14: // orbit
                canvas.drawCircle(cx, cy,
                        h * 0.62f, p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(
                        cx + h * 0.62f,
                        cy - h * 0.62f,
                        h * 0.24f, p);
                p.setStyle(Paint.Style.STROKE);
                break;
            default: // leaf
                path.moveTo(cx - h * 0.6f,
                        cy + h * 0.75f);
                path.quadTo(cx - h * 0.65f,
                        cy - h * 0.6f,
                        cx + h * 0.7f,
                        cy - h * 0.75f);
                path.quadTo(cx + h * 0.65f,
                        cy + h * 0.55f,
                        cx - h * 0.6f,
                        cy + h * 0.75f);
                canvas.drawPath(path, p);
                canvas.drawLine(cx - h * 0.6f,
                        cy + h * 0.75f,
                        cx + h * 0.55f,
                        cy - h * 0.6f, p);
                break;
        }
    }

    /** Bitmap icon for list rows/sidebar/
     *  surfaces. Null on failure (caller
     *  falls back to plain glyph/emoji). */
    public static Bitmap bitmap(
            Context ctx, String key, int glyph,
            int px, int accent) {
        try {
            ensureDynamic(ctx, key);
            if (px < 8) px = 8;
            Bitmap personal325 = PersonalIcons325.bitmapOriginal(ctx, key, px);
            if (personal325 != null) return personal325;
            // 3.328 Holographic 3D: Finder /
            // settings / favorites / file
            // kinds / actions bitmap road.
            if (HolographicIcons328.selected(ctx)) {
                return HolographicIcons328.bitmap(key, glyph, px, true, true);
            }
            Bitmap bmp = Bitmap.createBitmap(
                    px, px,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            Paint paint = new Paint(
                    Paint.ANTI_ALIAS_FLAG);
            paint.setColor(accent);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(
                    Paint.Join.ROUND);
            paint.setStrokeWidth(
                    Math.max(1.4f, px * 0.07f));
            drawIcon(canvas, key, glyph,
                    px / 2f, px / 2f, px * 0.94f,
                    paint);
            return bmp;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Puck badge hook (smali
     *  drawLeafGlyph glyph branch): every
     *  glyph puck -- main items and
     *  submenu actions (Connections,
     *  Messages, Walkie, decompiler) --
     *  gets its unique detail badge keyed
     *  by menu+label, so same-glyph
     *  actions no longer render identical.
     *  App-icon/number/letter pucks never
     *  reach the glyph branch. Tiny mini
     *  icons are skipped (clutter). */
    // Same label+glyph twice in one menu:
    // each live Item object keeps its own
    // assigned key (base, base#2, ...),
    // allocated against the keys still
    // held by live items, so duplicates
    // in one menu render distinct badges.
    private static final WeakHashMap<Object,
            String> puckKeys =
            new WeakHashMap<>();

    static synchronized String puckKey292(
            Object item, String base) {
        String have = puckKeys.get(item);
        if (have != null) return have;
        Set<String> taken = new HashSet<>(
                puckKeys.values());
        String key = base;
        int n = 2;
        while (taken.contains(key)) {
            key = base + "#" + n;
            n++;
        }
        puckKeys.put(item, key);
        return key;
    }

    public static void drawPuckBadge291(
            Context ctx, Canvas canvas,
            Object item, int parent,
            float x, float y, float size,
            int color) {
        try {
            if (item == null || size < 28f
                    || !enabled(ctx)) {
                return;
            }
            java.lang.reflect.Field gf =
                    item.getClass()
                            .getField("glyph");
            if (gf.getInt(item) < 0) return;
            Object label = item.getClass()
                    .getField("label")
                    .get(item);
            if (!(label instanceof String)
                    || ((String) label)
                            .isEmpty()) {
                return;
            }
            // 3.292: normalise dynamic labels
            // (Call \u00b7 number) so one
            // action keys one icon; detail /
            // action / lockKey distinguish
            // same-label items; registry
            // allocation guarantees the badge.
            String norm = normalizeLabel(
                    (String) label);
            StringBuilder base =
                    new StringBuilder(
                            parent < 0
                                    ? "main/"
                                    : "ring/"
                                            + parent
                                            + "/")
                            .append(norm);
            try {
                Object detail = item.getClass()
                        .getField("detail")
                        .get(item);
                if (detail instanceof String
                        && !((String) detail)
                                .isEmpty()) {
                    base.append('/')
                            .append(slug(
                                    (String)
                                            detail));
                }
            } catch (Throwable ignored) {
            }
            try {
                Object action = item.getClass()
                        .getField("action")
                        .get(item);
                if (action != null) {
                    base.append('/')
                            .append(slug(String
                                    .valueOf(
                                            action)));
                }
            } catch (Throwable ignored) {
            }
            // 3.328: no neon badge overlay
            // where Mac artwork is present.
            if (PersonalIcons325.selected(ctx)
                    && PersonalIcons325.slugFor(
                            (String) label)
                            != null) {
                return;
            }
            String key = puckKey292(item,
                    base.toString());
            ensureDynamic(ctx, key);
            drawBadge(canvas, key,
                    x, y, size * 1.02f, color);
        } catch (Throwable ignored) {
        }
    }

    /** 3.292 dock strip badge (smali
     *  drawSubmenuStrip glyph branch).
     *  Plain dock: main/<label> catalog
     *  badge, same icon as the puck.
     *  Dialer strip: dialer/<action>.
     *  Search/contextual strips: dynamic
     *  dock-ctx/<label> registry badge.
     *  modeFlags bit0 dialer, bit1
     *  search-divider, bit2 contextual. */
    public static void drawDockBadge292(
            Context ctx, Canvas canvas,
            String label, int index,
            float x, float y, float size,
            int color, int modeFlags) {
        try {
            if (label == null || size < 10f
                    || !enabled(ctx)) {
                return;
            }
            if (PersonalIcons325.selected(ctx)
                    && PersonalIcons325.slugFor(
                            label) != null) {
                return;
            }
            String key;
            if (modeFlags == 0) {
                key = "main/" + label;
            } else if ((modeFlags & 1) != 0) {
                key = "dialer/" + slug(label);
            } else {
                key = "dock-ctx/"
                        + slug(normalizeLabel(
                                label));
            }
            ensureDynamic(ctx, key);
            drawBadge(canvas, key, x, y,
                    size * 1.18f, color);
        } catch (Throwable ignored) {
        }
    }

    /** Compound-drawable icon for button/
     *  row roads. Null when the module is
     *  OFF (caller keeps prior rendering
     *  exactly). */
    public static Drawable compound(
            Context ctx, String key,
            int glyph, int px, int accent) {
        try {
            if (!enabled(ctx)) return null;
            Bitmap bmp = bitmap(ctx, key,
                    glyph, px, accent);
            if (bmp == null) return null;
            BitmapDrawable d =
                    new BitmapDrawable(
                            ctx.getResources(),
                            bmp);
            d.setBounds(0, 0, px, px);
            return d;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Drawable compoundKey(
            Context ctx, String key,
            int fallbackGlyph, int px,
            int accent) {
        return compound(ctx, key,
                glyphOf(key, fallbackGlyph),
                px, accent);
    }

    private static int dpPx(Context ctx,
            float dp) {
        return Math.max(8, Math.round(dp
                * ctx.getResources()
                        .getDisplayMetrics()
                        .density));
    }

    /** Finder toolbar button icon by
     *  contentDescription (smali
     *  FinderChrome.toolbarButton). */
    public static Drawable toolbarIcon(
            Context ctx, String desc) {
        // 3.332: Finder top icons stable
        // original across packs; null keeps
        // the original glyph text.
        if (true) return null;
        if (desc == null) return null;
        String key = null;
        if ("Back".equals(desc)) {
            key = "finder-tool/back";
        } else if ("Forward".equals(desc)) {
            key = "finder-tool/forward";
        } else if ("Toggle sidebar"
                .equals(desc)) {
            key = "finder-tool/sidebar";
        } else if ("Sort and group"
                .equals(desc)) {
            key = "finder-tool/sort";
        } else if ("Toggle preview pane"
                .equals(desc)) {
            key = "finder-tool/preview";
        }
        if (key == null) return null;
        return compoundKey(ctx, key, 31,
                dpPx(ctx, 20f), 0xFF35E0FF);
    }

    /** Finder view-mode segmented icon
     *  (smali FinderChrome.segmented). */
    public static Drawable viewModeIcon(
            Context ctx, String mode) {
        if (true) return null; // 3.332 stable top
        if (mode == null) return null;
        return compoundKey(ctx,
                "finder-view/" + slug(mode),
                31, dpPx(ctx, 20f),
                0xFF35E0FF);
    }

    /** Finder actionButton icon by label
     *  (New Folder/New File/Paste/
     *  Hotspot; smali FileManagerActivity).
     *  Unknown labels get a dynamic
     *  finder-tool registry icon. */
    public static Drawable actionButtonIcon(
            Context ctx, String label) {
        if (label == null
                || label.trim().isEmpty()) {
            return null;
        }
        return compoundKey(ctx,
                "finder-tool/" + slug(label),
                17, dpPx(ctx, 20f),
                0xFF35E0FF);
    }

    /** Finder sidebar place icon by label
     *  (smali FinderChrome.sidebarRow);
     *  null when OFF (emoji row stays).
     *  Root paths key by path name. */
    public static String sidebarPlaceKey292(
            String label) {
        if (label == null) {
            return "finder-place/item";
        }
        String s = label.trim();
        if (s.startsWith("/")) {
            String name = s.equals("/")
                    ? "root"
                    : s.substring(
                            s.lastIndexOf('/')
                                    + 1);
            return "finder-place/"
                    + slug(name);
        }
        return "finder-place/" + slug(s);
    }

    public static Drawable sidebarPlaceIcon(
            Context ctx, String label) {
        if (label == null) return null;
        return compoundKey(ctx,
                sidebarPlaceKey292(label), 17,
                dpPx(ctx, 22f), 0xFF35E0FF);
    }

    /** Finder sidebar row icon view
     *  (smali FinderChrome.sidebarRow):
     *  custom ImageView when ON, the
     *  original emoji TextView untouched
     *  when OFF. Selected rows sit on the
     *  accent background, so their icon
     *  uses dark ink instead of cyan. */
    public static View sidebarPlaceView292(
            TextView emojiView, Context ctx,
            String label, boolean selected) {
        try {
            if (emojiView == null
                    || ctx == null
                    || !enabled(ctx)) {
                return emojiView;
            }
            Drawable d = compoundKey(ctx,
                    sidebarPlaceKey292(label),
                    17, dpPx(ctx, 22f),
                    selected ? 0xFF06222B
                            : 0xFF35E0FF);
            if (d == null) return emojiView;
            ImageView iv = new ImageView(ctx);
            iv.setImageDrawable(d);
            iv.setScaleType(ImageView.ScaleType
                    .CENTER_INSIDE);
            iv.setContentDescription(label);
            return iv;
        } catch (Throwable ignored) {
            return emojiView;
        }
    }

    /** Contact dialog row icon (smali
     *  ContactSubmenu adapter). Dynamic
     *  social/info rows key by kind. */
    public static Drawable contactIcon(
            Context ctx, String label,
            int glyph) {
        String norm = normalizeLabel(label);
        String key;
        if (glyph == 23) {
            key = "contact/social";
        } else if (glyph == 13) {
            key = "contact/info";
        } else {
            key = "contact/" + slug(norm);
        }
        return compound(ctx, key, glyph,
                dpPx(ctx, 26f), 0xFF35E0FF);
    }

    /** Decorate one button with its
     *  custom icon (compound left).
     *  OFF clears a compound we set, so
     *  toggling the module restores the
     *  prior text-only button on the
     *  next decorate pass. Buttons that
     *  already carry a non-ours compound
     *  are left alone when ON. */
    public static void decorateButton(
            Button b, String prefix,
            int fallbackGlyph, int accent) {
        try {
            if (b == null) return;
            CharSequence text = b.getText();
            String label = text == null ? ""
                    : text.toString().trim();
            if (label.isEmpty()) return;
            Context ctx = b.getContext();
            if (!enabled(ctx)) {
                Drawable[] cur = b
                        .getCompoundDrawables();
                if (cur != null
                        && cur[0] != null
                        && cur[0] instanceof
                                BitmapDrawable) {
                    b.setCompoundDrawables(
                            null, cur[1],
                            cur[2], cur[3]);
                }
                return;
            }
            String key = prefix + "/"
                    + slug(normalizeLabel(
                            label));
            Drawable d = compoundKey(ctx,
                    key, fallbackGlyph,
                    dpPx(ctx, 20f), accent);
            if (d == null) return;
            Drawable[] cur =
                    b.getCompoundDrawables();
            b.setCompoundDrawables(d,
                    cur == null ? null : cur[1],
                    cur == null ? null : cur[2],
                    cur == null ? null
                            : cur[3]);
            b.setCompoundDrawablePadding(
                    dpPx(ctx, 6f));
        } catch (Throwable ignored) {
        }
    }

    /** Walk a view tree decorating every
     *  Button under prefix (walkie page,
     *  decompiler rows/sidebar). */
    public static void decorateButtonsIn(
            View root, String prefix,
            int fallbackGlyph, int accent) {
        try {
            if (root == null) return;
            if (root instanceof Button) {
                decorateButton((Button) root,
                        prefix, fallbackGlyph,
                        accent);
            }
            if (root instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) root;
                for (int i = 0;
                        i < vg.getChildCount();
                        i++) {
                    decorateButtonsIn(
                            vg.getChildAt(i),
                            prefix,
                            fallbackGlyph,
                            accent);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Walkie compactButton hook (smali
     *  WalkiePage.compactButton return). */
    public static Button decorateWalkieButton(
            Button b) {
        decorateButton(b, "walkie", 2,
                0xFF35E0FF);
        return b;
    }

    // ---- 3.292 smali-road helpers ----
    // Narrow hooks from FinderChrome /
    // FileManagerActivity smali. Every
    // helper is a no-op (prior rendering
    // exactly) when the module is OFF.

    private static final WeakHashMap<Button,
            String> viewModeByButton292 =
            new WeakHashMap<>();
    private static final WeakHashMap<Button,
            Boolean> previewButtons292 =
            new WeakHashMap<>();
    private static final WeakHashMap<EditText,
            String> searchHints292 =
            new WeakHashMap<>();

    /** Toolbar glyph button -> custom icon
     *  only (contentDescription keeps the
     *  meaning). Original glyph text is
     *  stored so refreshFinderChrome can
     *  restore it when toggled OFF. */
    public static void decorateToolbarButton292(
            Button b, Context ctx,
            String desc) {
        try {
            if (b == null || ctx == null) {
                return;
            }
            Drawable icon = toolbarIcon(ctx,
                    desc);
            if (icon == null) return;
            if (!toolbarGlyphText
                    .containsKey(b)) {
                toolbarGlyphText.put(b,
                        String.valueOf(
                                b.getText()));
            }
            b.setText("");
            b.setCompoundDrawables(icon,
                    null, null, null);
            b.setCompoundDrawablePadding(0);
        } catch (Throwable ignored) {
        }
    }

    /** Segmented view-mode button. Mode is
     *  remembered per button because the
     *  contentDescription carries the
     *  glyph, not the mode name. */
    public static void
            decorateViewModeButton292(
                    Button b, Context ctx,
                    String mode) {
        try {
            if (b == null || ctx == null
                    || mode == null) {
                return;
            }
            viewModeByButton292.put(b, mode);
            Drawable icon = viewModeIcon(ctx,
                    mode);
            if (icon == null) return;
            if (!toolbarGlyphText
                    .containsKey(b)) {
                toolbarGlyphText.put(b,
                        String.valueOf(
                                b.getText()));
            }
            b.setText("");
            b.setCompoundDrawables(icon,
                    null, null, null);
            b.setCompoundDrawablePadding(0);
        } catch (Throwable ignored) {
        }
    }

    /** Finder action buttons (New Folder /
     *  New File / Paste / Hotspot): icon
     *  left of the kept label. */
    public static void decorateActionButton292(
            Button b) {
        decorateButton(b, "finder-tool", 17,
                0xFF35E0FF);
    }

    /** Preview pane Open / Get Info /
     *  Actions. Remembered so a module
     *  toggle refreshes exactly these
     *  buttons, not every "Open" label. */
    public static void decoratePreviewButton292(
            Button b) {
        try {
            if (b != null) {
                previewButtons292.put(b,
                        Boolean.TRUE);
            }
        } catch (Throwable ignored) {
        }
        decorateButton(b, "finder-preview",
                17, 0xFF35E0FF);
    }

    /** Explicit-key button decoration
     *  (grant button label does not slug
     *  to its catalog key). */
    public static void decorateButtonKey292(
            Button b, String key, int glyph,
            int accent) {
        try {
            if (b == null || key == null) {
                return;
            }
            Context ctx = b.getContext();
            if (!enabled(ctx)) {
                Drawable[] cur = b
                        .getCompoundDrawables();
                if (cur != null
                        && cur[0] != null
                        && cur[0] instanceof
                                BitmapDrawable) {
                    b.setCompoundDrawables(
                            null, cur[1],
                            cur[2], cur[3]);
                }
                return;
            }
            Drawable d = compoundKey(ctx, key,
                    glyph, dpPx(ctx, 20f),
                    accent);
            if (d == null) return;
            Drawable[] cur =
                    b.getCompoundDrawables();
            b.setCompoundDrawables(d,
                    cur == null ? null : cur[1],
                    cur == null ? null : cur[2],
                    cur == null ? null
                            : cur[3]);
            b.setCompoundDrawablePadding(
                    dpPx(ctx, 6f));
        } catch (Throwable ignored) {
        }
    }

    public static void decorateGrantButton292(
            Button b) {
        decorateButtonKey292(b,
                "finder-tool/grant", 27,
                0xFF35E0FF);
    }

    /** Finder search field: custom search
     *  icon compound + plain "Search" hint
     *  when ON; original emoji hint and no
     *  compound when OFF. */
    public static void decorateSearch292(
            EditText e) {
        try {
            if (e == null) return;
            Context ctx = e.getContext();
            if (!enabled(ctx)) {
                String orig =
                        searchHints292.remove(e);
                if (orig != null) {
                    e.setHint(orig);
                    e.setCompoundDrawables(
                            null, null, null,
                            null);
                }
                return;
            }
            if (!searchHints292
                    .containsKey(e)) {
                CharSequence hint = e.getHint();
                String h = hint == null ? ""
                        : hint.toString();
                if (!h.contains("Search")) {
                    return;
                }
                searchHints292.put(e, h);
            }
            Drawable d = compoundKey(ctx,
                    "finder-tool/search", 25,
                    dpPx(ctx, 18f),
                    0xFF35E0FF);
            if (d != null) {
                e.setCompoundDrawables(d,
                        null, null, null);
                e.setCompoundDrawablePadding(
                        dpPx(ctx, 6f));
                e.setHint("Search");
            }
        } catch (Throwable ignored) {
        }
    }

    /** Catalog key for a sort-menu label
     *  (checkmark suffix stripped). */
    public static String sortIconKey292(
            String label) {
        if (label == null) {
            return "finder-sort/item";
        }
        String s = label.replace(
                "\u2713", "").trim();
        if (s.equals("Sort by Name")) {
            return "finder-sort/name";
        }
        if (s.equals(
                "Sort by Date Modified")) {
            return "finder-sort/date";
        }
        if (s.equals("Sort by Size")) {
            return "finder-sort/size";
        }
        if (s.equals("Sort by Kind")) {
            return "finder-sort/kind";
        }
        if (s.equals("Ascending")) {
            return "finder-sort/ascending";
        }
        if (s.equals("Group Items")) {
            return "finder-sort/group";
        }
        return "finder-sort/" + slug(s);
    }

    /** Finder sort menu (smali
     *  FinderChrome.showSortMenu tail):
     *  OFF is the prior text-items dialog
     *  through the same Ui builder; ON
     *  adds each item's custom icon as a
     *  compound drawable, labels and
     *  click indices unchanged. */
    public static void showSortMenu292(
            final Activity activity,
            final String[] labels,
            final DialogInterface
                    .OnClickListener listener) {
        try {
            AlertDialog.Builder builder =
                    null;
            try {
                Class<?> ui = Class.forName(
                        "app.control.launcher"
                                + ".Ui");
                Object b = ui.getMethod(
                        "dialogBuilder",
                        Context.class)
                        .invoke(null, activity);
                if (b instanceof
                        AlertDialog.Builder) {
                    builder =
                            (AlertDialog.Builder)
                                    b;
                }
            } catch (Throwable ignored) {
            }
            if (builder == null) {
                builder = new AlertDialog
                        .Builder(activity);
            }
            builder.setTitle("Sort");
            if (!enabled(activity)
                    || labels == null) {
                builder.setItems(labels,
                        listener).show();
                return;
            }
            ArrayAdapter<String> adapter =
                    new ArrayAdapter<String>(
                            activity,
                            android.R.layout
                                    .simple_list_item_1,
                            labels) {
                        @Override
                        public View getView(
                                int position,
                                View convertView,
                                ViewGroup parent) {
                            View v = super.getView(
                                    position,
                                    convertView,
                                    parent);
                            try {
                                if (v instanceof
                                        TextView) {
                                    TextView tv =
                                            (TextView)
                                                    v;
                                    String label =
                                            getItem(
                                                    position);
                                    Drawable d =
                                            compoundKey(
                                                    activity,
                                                    sortIconKey292(
                                                            label),
                                                    31,
                                                    dpPx(activity,
                                                            20f),
                                                    0xFF35E0FF);
                                    tv.setCompoundDrawables(
                                            d, null,
                                            null,
                                            null);
                                    tv.setCompoundDrawablePadding(
                                            dpPx(activity,
                                                    10f));
                                }
                            } catch (Throwable
                                    ignored) {
                            }
                            return v;
                        }
                    };
            builder.setAdapter(adapter,
                    listener).show();
        } catch (Throwable ignored) {
            try {
                new AlertDialog.Builder(activity)
                        .setTitle("Sort")
                        .setItems(labels,
                                listener)
                        .show();
            } catch (Throwable ignored2) {
            }
        }
    }

    /** Contact dialog row (smali
     *  ContactSubmenu adapter): custom
     *  icon compound left of the label
     *  when ON; row untouched when OFF. */
    public static void decorateContactRow292(
            TextView tv, Context ctx,
            String label, int glyph) {
        try {
            if (tv == null || ctx == null) {
                return;
            }
            Drawable d = contactIcon(ctx,
                    label, glyph);
            if (d == null) return;
            tv.setCompoundDrawables(d, null,
                    null, null);
            tv.setCompoundDrawablePadding(
                    dpPx(ctx, 10f));
            tv.setGravity(android.view.Gravity
                    .CENTER_VERTICAL
                    | android.view.Gravity.START);
        } catch (Throwable ignored) {
        }
    }

    /** Walkie page/panel buttons: every
     *  Button (including Switch toggles)
     *  gets its walkie/<slug> icon; the
     *  HOLD TO TALK button keys to the
     *  catalog walkie/talk icon. OFF
     *  clears compounds we set. */
    public static void
            decorateWalkieButtonsIn292(
                    View root) {
        try {
            if (root == null) return;
            if (root instanceof Button) {
                Button b = (Button) root;
                CharSequence text = b.getText();
                String label = text == null
                        ? "" : text.toString()
                                .trim();
                if (label.startsWith(
                        "HOLD TO")) {
                    decorateButtonKey292(b,
                            "walkie/talk", 2,
                            0xFF35E0FF);
                } else if (!label.isEmpty()) {
                    decorateButton(b, "walkie",
                            2, 0xFF35E0FF);
                }
            }
            if (root instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) root;
                for (int i = 0;
                        i < vg.getChildCount();
                        i++) {
                    decorateWalkieButtonsIn292(
                            vg.getChildAt(i));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Standard dialog buttons (Close /
     *  Send / Cancel / ...) get walkie
     *  icons by label after show. */
    public static void
            decorateWalkieDialog292(
                    AlertDialog dialog) {
        try {
            if (dialog == null) return;
            int[] which = {
                    DialogInterface
                            .BUTTON_POSITIVE,
                    DialogInterface
                            .BUTTON_NEGATIVE,
                    DialogInterface
                            .BUTTON_NEUTRAL};
            for (int w : which) {
                Button b = dialog.getButton(w);
                if (b != null) {
                    decorateButton(b, "walkie",
                            2, 0xFF35E0FF);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Re-decorate Finder chrome already
     *  on screen (toolbar/action buttons
     *  by contentDescription/label) so a
     *  module toggle applies on Finder
     *  resume without recreating it.
     *  ON: icon compound, glyph text of
     *  toolbar buttons cleared (stored
     *  for restore). OFF: compound
     *  cleared, glyph text restored. */
    private static final WeakHashMap<Button,
            String> toolbarGlyphText =
            new WeakHashMap<>();

    public static void refreshFinderChrome(
            View root) {
        try {
            if (root == null) return;
            if (root instanceof EditText) {
                EditText e = (EditText) root;
                CharSequence hint = e.getHint();
                if (searchHints292
                        .containsKey(e)
                        || (hint != null
                                && hint.toString()
                                        .startsWith(
                                                "\uD83D\uDD0D"))) {
                    decorateSearch292(e);
                }
                return;
            }
            if (root instanceof Button) {
                Button b = (Button) root;
                CharSequence desc =
                        b.getContentDescription();
                String d = desc == null ? null
                        : desc.toString();
                Drawable icon = d == null
                        ? null
                        : toolbarIcon(
                                b.getContext(),
                                d);
                if (icon == null
                        && viewModeByButton292
                                .containsKey(b)) {
                    // Segmented button: mode
                    // remembered at creation
                    // (description is glyph
                    // + " view", not mode).
                    icon = viewModeIcon(
                            b.getContext(),
                            viewModeByButton292
                                    .get(b));
                }
                if (icon != null) {
                    if (!toolbarGlyphText
                            .containsKey(b)) {
                        toolbarGlyphText.put(b,
                                String.valueOf(
                                        b.getText()));
                    }
                    b.setText("");
                    b.setCompoundDrawables(
                            icon, null, null,
                            null);
                } else if (d != null
                        && toolbarGlyphText
                                .containsKey(b)) {
                    b.setCompoundDrawables(
                            null, null, null,
                            null);
                    b.setText(toolbarGlyphText
                            .remove(b));
                } else {
                    // Action buttons keyed by
                    // label (New Folder etc.).
                    CharSequence text =
                            b.getText();
                    String label = text == null
                            ? ""
                            : text.toString()
                                    .trim();
                    if (previewButtons292
                            .containsKey(b)) {
                        decoratePreviewButton292(
                                b);
                    } else if (label.equals(
                            "Allow access to all"
                                    + " files")) {
                        decorateGrantButton292(
                                b);
                    } else if (label.equals(
                            "New Folder")
                            || label.equals(
                                    "New File")
                            || label.equals(
                                    "Paste")
                            || label.equals(
                                    "Hotspot")) {
                        decorateButton(b,
                                "finder-tool", 17,
                                0xFF35E0FF);
                    }
                }
            }
            if (root instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) root;
                for (int i = 0;
                        i < vg.getChildCount();
                        i++) {
                    refreshFinderChrome(
                            vg.getChildAt(i));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Module gate (default ON). */
    public static boolean enabled(
            Context ctx) {
        return ctx != null && Modules
                .isEnabled(ctx,
                        Modules.CUSTOM_ICONS);
    }
}
