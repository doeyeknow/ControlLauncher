package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/**
 * Settings ring (3.213, Tim; 3.214 contained;
 * 3.215 ring submenu): all settings category
 * icons around a circle; each category gets a
 * submenu ring with ALL settings options for
 * that category (every row SettingsActivity
 * builds, panels included as the real panel
 * view); the control for the selected option
 * is centered at the bottom. Two separate
 * forms, like messages/apps: the ring form
 * (main-ring Settings -> categories ring ->
 * category submenu ring, never the Settings
 * window, never a Finder redirect) and the
 * Finder Settings pane form, kept as-is. Nav
 * options run their original destination /
 * action only.
 */
public final class SettingsRing {

    private SettingsRing() {
    }

    // 3.287: Security 11 LOCK (was duplicate
    // 10 shield with Ad filter -> letter S);
    // Device admin 19 person (11 moved to
    // Security, 27 KEY is Default home app).
    // All category glyphs distinct.
    static final int[] CATEGORY_GLYPHS = {
        0, 8, 6, 7, 9, 10, 2, 23, 18, 20, 33,
        5, 19, 31, 32, 27, 1, 3, 29, 30, 16, 28,
        11, 13};

    /** Category to preselect (ring entry). */
    static String pendingCategory;

    /** 3.286 (Tim: Holiday themes OFF did not
     *  work): visible ON/OFF state, whole-row
     *  and whole-control tap targets, no touch
     *  fall-through from the ring overlay into
     *  ring choose (double-toggle), debounced
     *  bool choose, committed write with
     *  read-back, scene invalidated on toggle. */
    public static final String MARKER_286 =
            "holiday-themes-fix-3.286";

    /** Pure: switch state as shown to Tim. */
    public static String boolStateText286(
            boolean on) {
        return on ? "ON" : "OFF";
    }

    /** Pure: a second bool choose for the same
     *  option inside 900ms is the same gesture
     *  arriving by two roads (tap fall-through
     *  + pressure enter), not a deliberate
     *  re-toggle; ignore it so OFF stays OFF. */
    public static boolean boolChooseDebounced286(
            long lastMs, long nowMs,
            boolean sameOption) {
        return sameOption && lastMs > 0
                && nowMs - lastMs >= 0
                && nowMs - lastMs < 900L;
    }

    private static long lastBoolChooseMs286;
    private static String lastBoolChooseKey286;

    /** 3.292 pure: debounce/sync identity is
     *  the stored pref (kind+arg), not
     *  category+label. (3.307 removed the
     *  duplicate Holiday/Volume rows this
     *  guarded against; pref identity stays
     *  so any dynamic/panel copy still
     *  debounces and syncs with the one
     *  canonical row.) */
    public static String boolChooseKey292(
            String cat, String[] opt) {
        if (opt != null && opt.length > 3
                && opt[3] != null
                && !opt[3].isEmpty()) {
            return opt[2] + ":" + opt[3];
        }
        return cat + "/"
                + (opt == null ? "" : opt[0]);
    }

    // Visible bool rows (weak roots; row tag
    // holds {opt,state,switch,syncing,prefix})
    // so toggling one duplicate syncs every
    // other visible row for the same pref.
    private static final List<WeakReference<View>>
            BOOL_ROW_ROOTS292 = new ArrayList<>();

    private static void registerBoolRow292(
            View root, String[] opt,
            TextView state, Switch sw,
            boolean[] syncing, String prefix) {
        try {
            root.setTag(new Object[]{
                    opt.clone(), state, sw,
                    syncing, prefix});
            synchronized (BOOL_ROW_ROOTS292) {
                for (WeakReference<View> r
                        : BOOL_ROW_ROOTS292) {
                    if (r.get() == root) return;
                }
                BOOL_ROW_ROOTS292.add(
                        new WeakReference<>(root));
            }
        } catch (Throwable ignored) {
        }
    }

    private static void syncBoolRows292(
            String[] opt) {
        try {
            String key = boolChooseKey292(null, opt);
            List<View> roots = new ArrayList<>();
            synchronized (BOOL_ROW_ROOTS292) {
                java.util.Iterator<
                        WeakReference<View>> it =
                        BOOL_ROW_ROOTS292.iterator();
                while (it.hasNext()) {
                    View v = it.next().get();
                    if (v == null) it.remove();
                    else roots.add(v);
                }
            }
            for (View root : roots) {
                try {
                    Object tag = root.getTag();
                    if (!(tag instanceof Object[])) {
                        continue;
                    }
                    Object[] t = (Object[]) tag;
                    String[] rowOpt = (String[]) t[0];
                    if (!key.equals(boolChooseKey292(
                            null, rowOpt))) {
                        continue;
                    }
                    Context ctx = root.getContext();
                    boolean actual = currentBool(
                            ctx, rowOpt, prefs(ctx));
                    TextView state = (TextView) t[1];
                    Switch sw = (Switch) t[2];
                    boolean[] syncing =
                            (boolean[]) t[3];
                    String prefix = (String) t[4];
                    if (state != null) {
                        state.setText(prefix == null
                                ? boolStateText286(
                                        actual)
                                : prefix
                                        + boolStateText286(
                                                actual));
                    }
                    if (sw != null
                            && sw.isChecked()
                                    != actual) {
                        syncing[0] = true;
                        sw.setChecked(actual);
                        syncing[0] = false;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static String[] o(String label,
            int glyph, String kind, String arg,
            String def, String max) {
        return new String[]{label,
            String.valueOf(glyph), kind, arg, def,
            max};
    }

    private static String[] bool(String label,
            int glyph, String pref, boolean def) {
        return o(label, glyph, "bool", pref,
                def ? "1" : "0", "");
    }

    private static String[] boolCall(String label,
            int glyph, String setter, String getter,
            boolean def) {
        return o(label, glyph, "boolcall",
                setter + "|" + getter,
                def ? "1" : "0", "");
    }

    private static String[] nav(String label,
            int glyph, String activityClass) {
        return o(label, glyph, "nav",
                activityClass, "", "");
    }

    private static String[] call(String label,
            int glyph, String action) {
        return o(label, glyph, "call", action,
                "", "");
    }

    private static String[] panel(String label,
            int glyph, String panelClass) {
        return o(label, glyph, "panel",
                panelClass, "", "");
    }

    /**
     * Every option row for a category, mirroring
     * SettingsActivity.onCreate groups/rows.
     * label, glyph, kind, arg, def/min, max.
     * No "open" kind: nothing escapes to the
     * Settings window.
     */
    static String[][] optionsFor(String cat) {
        if (cat == null) cat = "";
        switch (cat) {
            case "Home screen":
                // 3.307 dedupe: Choose favorites
                // lives only in Apps & Finder,
                // Holiday themes only in
                // Modules, Tilt toggle/sliders
                // and Calibrate only in Ring &
                // Controls (same prefs/roads,
                // search keywords keep them
                // findable from here).
                return new String[][]{
                    boolCall("Show clock and date",
                        12, "Profile.setShowClock",
                        "Profile.showClock", true),
                    boolCall("Grip to open ring", 0,
                        "GripSensorRing.setEnabled",
                        "GripSensorRing.enabled",
                        false),
                    boolCall("Grip controls display",
                        36,
                        "GripDisplayService.setEnabled",
                        "GripDisplayService.enabled",
                        false),
                    boolCall("Orientation controls "
                        + "screen & processes", 24,
                        "OrientationDisplayService"
                            + ".setEnabled",
                        "OrientationDisplayService"
                            + ".enabled", false),
                    boolCall("Ring over all apps",
                        31,
                        "OverlayRingService"
                            + ".setRingOverAppsOn",
                        "OverlayRingService"
                            + ".ringOverAppsOn", true),
                    call("Display over other apps",
                        8, "overlayPermission"),
                    boolCall("3D half-ring menu", 38,
                        "Prefs.setSettingsView3d",
                        "Prefs.settingsView3d",
                        true),
                    nav("Dome keyboard", 28,
                        "DomeKeyboardActivity")};
            case "Themes":
                // 3.227 (Tim: Themes in settings
                // gone -- restore): panel plus
                // explicit Background/Themes
                // activity road, so Themes is
                // reachable even if the embedded
                // panel fails to build.
                return new String[][]{
                    panel("Themes", 8,
                        "ThemesPanel"),
                    nav("Background & themes "
                        + "(full screen)", 8,
                        "BackgroundActivity")};
            case "Setup":
                return new String[][]{
                    nav("Run setup again", 6,
                        "SetupActivity"),
                    call("Provisioning profiles",
                        10,
                        "ProvisioningProfiles"
                            + ".showManager"),
                    nav("Set up another device "
                        + "(USB-C cable)", 32,
                        "UsbAdbSetupActivity"),
                    nav("Permissions", 27,
                        "PermissionsActivity")};
            case "Connections":
                return new String[][]{
                    panel("Connections", 7,
                        "ConnectionsPanel"),
                    bool("Mesh share", 23,
                        "mesh_share", true),
                    bool("Mesh use", 32, "mesh_use",
                        true),
                    nav("Share Psiphon hotspot", 7,
                        "PsiphonShareActivity")};
            case "Notifications":
                return new String[][]{
                    call("Notification access", 9,
                        "action:android.settings"
                        + ".ACTION_NOTIFICATION"
                        + "_LISTENER_SETTINGS"),
                    call("Muted apps", 11,
                        "appPicker:muted_apps"),
                    bool("Quiet all", 12,
                        "quiet_all", false),
                    nav("Held notifications", 17,
                        "HeldActivity")};
            case "Ad filter":
                return new String[][]{
                    o("Ad filter", 10, "filter",
                        "filter_on", "0", ""),
                    panel("Filter settings", 6,
                        "FilterPanel")};
            case "Walkie-talkie":
                return new String[][]{
                    nav("Walkie-talkie", 2,
                        "WalkieActivity")};
            case "Chat & identity":
                return new String[][]{
                    call("Chat", 4,
                        "ChatActivity.openFloating")};
            case "Messages":
                return new String[][]{
                    bool("Archive after 5s in view",
                        4,
                        "messages_archive_seen_on",
                        false),
                    bool("Auto-delete spam-looking "
                        + "messages", 34,
                        "messages_auto_delete_spam",
                        false),
                    bool("Auto-delete one-time "
                        + "codes", 27,
                        "messages_auto_delete_otp",
                        false),
                    bool("Auto-copy one-time codes",
                        21, "messages_auto_copy_otp",
                        true),
                    bool("Auto-unsubscribe SMS "
                        + "(send STOP)", 26,
                        "messages_auto_unsub_sms",
                        false),
                    bool("Flag email mailing lists",
                        22,
                        "messages_flag_email_lists",
                        false)};
            case "SMS remote control":
                return new String[][]{
                    boolCall("SMS remote control",
                        4,
                        "Profile.setSmsControlEnabled",
                        "Profile.smsControlEnabled",
                        false),
                    panel("SMS setup", 20,
                        "SmsPanel")};
            case "Notification commands":
                return new String[][]{
                    bool("Commands enabled", 33,
                        "notif_cmd_enabled", false),
                    panel("Notification commands",
                        9,
                        "NotificationCommandPanel")};
            case "Deep view":
                return new String[][]{
                    bool("Deep view", 5,
                        "deep_view_on", false),
                    call("Deep view (shell bridge)",
                        28,
                        "DeepViewActivity"
                            + ".openFloating"),
                    call("Activity / Control Room",
                        33,
                        "ControlRoomActivity"
                            + ".openFloating"),
                    call("Live sensors", 32,
                        "LiveSensorsActivity"
                            + ".openFloating"),
                    nav("Deep search", 25,
                        "DeepSearchSetupActivity"),
                    nav("Governed Deep controls",
                        6, "DeepControlActivity"),
                    call("Turn off deep control",
                        11, "turnOffDeep"),
                    call("Privileged helper", 10,
                        "startHelper"),
                    call("Shizuku fallback", 27,
                        "shizuku"),
                    call("Pair via notification",
                        9, "pairNotify")};
            case "Device admin":
                return new String[][]{
                    call("Device admin", 10,
                        "SettingsAdminActivity"
                            + ".openFullscreen"),
                    nav("Device owner policies "
                        + "(TestDPC)", 31,
                        "DeviceOwnerPolicies"
                            + "Activity"),
                    call("Unsuspend all apps "
                        + "(clear work policy)",
                        3, "unsuspendWorkPolicy"),
                    call("Suspended apps list",
                        3, "suspendedList289")};
            case "ROM management":
                return new String[][]{
                    nav("ROM management (DSU)", 6,
                        "SettingsRomActivity")};
            case "Radio":
                return new String[][]{
                    nav("Radio survey", 7,
                        "RadioSurveyActivity")};
            case "Default home app":
                return new String[][]{
                    call("Make Control your home "
                        + "app", 0, "homeRole")};
            case "Browser":
                return new String[][]{
                    boolCall("JavaScript", 1,
                        "Profile.setJsEnabled",
                        "Prefs.jsOn", true),
                    nav("Bookmarks", 39,
                        "BookmarksActivity")};
            case "Share an app":
                return new String[][]{
                    panel("Share an app", 3,
                        "ShareAppPanel")};
            case "Downloads":
                return new String[][]{
                    nav("Torrents", 29,
                        "TorrentActivity"),
                    call("Files", 17, "finderFiles")};
            case "Modules":
                // 3.307: renamed from "Modules
                // & AI requests" -- module
                // on/off toggles live in the
                // Modules group; this row is
                // only the AI-requests screen.
                return new String[][]{
                    nav("AI requests", 6,
                        "ModulesActivity")};
            case "Power saver":
                return new String[][]{
                    boolCall("Extreme power saver",
                        16, "PowerSaver.setActive",
                        "PowerSaver.isActive",
                        false),
                    boolCall("Auto at 5%", 12,
                        "PowerSaver.setAutoOn",
                        "PowerSaver.autoOn",
                        true),
                    boolCall("Energy management",
                        5,
                        "EnergyManager.setEnabled",
                        "EnergyManager.enabled",
                        true),
                    boolCall("Suspend background "
                        + "apps in power saver", 11,
                        "PowerSuspension"
                            + ".setSuspendInSaver",
                        "PowerSuspension"
                            + ".suspendInSaver",
                        false),
                    boolCall("Suspend background "
                        + "apps in grip sleep", 0,
                        "PowerSuspension"
                            + ".setSuspendInGripSleep",
                        "PowerSuspension"
                            + ".suspendInGripSleep",
                        false),
                    nav("Battery diagnostics", 13,
                        "BatteryDiagnostics"
                            + "Activity"),
                    nav("Power efficiency", 43,
                        "PowerEfficiencyActivity"),
                    nav("Hardware power & shutdown "
                        + "profiles", 6,
                        "HardwarePowerActivity"),
                    call("Suspended apps & "
                        + "allowlist", 3,
                        "suspensionDialog"),
                    boolCall("Memory resident", 16,
                        "ResidentService.setEnabled",
                        "ResidentService.enabled",
                        true),
                    call("Resident setup: battery "
                        + "& Samsung sleeping apps",
                        16, "residentSetup")};
            case "Developer options":
                return new String[][]{
                    bool("Developer mode", 28,
                        "developer_mode", false),
                    call("Check for updates", 13,
                        "checkUpdates"),
                    o("Auto-update", 29,
                        "autoupdate", "", "1", ""),
                    call("Auto-update check "
                        + "frequency", 12,
                        "autoUpdateFreq"),
                    o("Auto-update on metered "
                        + "networks", 7,
                        "autoupdate_metered", "",
                        "0", ""),
                    call("Word dictionary", 39,
                        "dictionary"),
                    o("Hold-anywhere menu", 23,
                        "overlayring",
                        "overlay_ring_on", "0", ""),
                    call("Home button menu", 0,
                        "homeMenu"),
                    bool("Recents button opens "
                        + "Control", 5,
                        "recents_takeover", false),
                    o("Recents button action", 31,
                        "choice", "recents_action",
                        "ring|Open-apps ring,"
                        + "all_apps|All apps ring,"
                        + "messages|Messages,"
                        + "system|System recents",
                        ""),
                    o("App switching style", 36,
                        "choice", "app_switch_style",
                        "ring|Ring menu,"
                        + "dock|Dock (bottom bar),"
                        + "edge|Edge strip,"
                        + "carousel|Carousel,"
                        + "grid|Grid", "")};
            case "Security":
                // 3.286 stabilization: Security
                // rows were Finder-appendix only --
                // unreachable from ring Settings
                // and unfindable in Finder search.
                // Same catalog now serves both.
                // 3.307 dedupe: Device admin /
                // Unsuspend / Suspended list
                // live only under Device admin
                // below in this same group
                // (search "security" still
                // finds them via keywords).
                return new String[][]{
                    boolCall("Display off until "
                        + "fingerprint", 10,
                        "FingerprintDisplay277"
                            + ".setEnabled",
                        "FingerprintDisplay277"
                            + ".enabled", false),
                    call("Turn off display lock "
                        + "(escape)", 10,
                        "displayLockOff311"),
                    call("Display lock diagnostics",
                        10, "displayLockDiag311"),
                    // 3.320 explicit camera
                    // policy toggle, default OFF
                    // (camera enabled). ON
                    // disables every app's
                    // camera as device owner;
                    // escape is this toggle off,
                    // Camera error-disc Enable
                    // camera, or Unsuspend all.
                    boolCall("Camera disabled "
                        + "(all apps)", 10,
                        "CameraPolicy320"
                            + ".setEnabled",
                        "CameraPolicy320"
                            + ".enabled", false)};
            case "About":
                return new String[][]{
                    nav("About Control", 13,
                        "SettingsAboutActivity")};
            default:
                return new String[][]{
                    o(cat, 13, "info",
                        "No options in this "
                        + "category.", "", "")};
        }
    }

    /** Static catalog + dynamic module entries. */
    static String[][] optionsFor(Context activity,
            String cat) {
        String[][] base = optionsFor(cat);
        if (activity != null) {
            java.util.List<String[]> kept =
                    new ArrayList<>();
            for (String[] row : base) {
                if (!DefaultRoles395.hideOption(
                        activity, row[0])) {
                    kept.add(row);
                }
            }
            base = kept.toArray(new String[0][]);
        }
        if (!"Modules".equals(cat)
                || activity == null) {
            return base;
        }
        try {
            Class<?> host = Class.forName(
                    "app.control.launcher"
                            + ".CodeModuleHost");
            Object entries = host.getMethod(
                    "settingsEntries", Context.class)
                    .invoke(null, activity);
            List<String[]> all =
                    new ArrayList<>();
            for (String[] row : base) all.add(row);
            if (entries instanceof List) {
                for (Object e : (List<?>) entries) {
                    String title = String.valueOf(
                            e.getClass()
                                    .getField("title")
                                    .get(e));
                    boolean isSwitch = e.getClass()
                            .getField("isSwitch")
                            .getBoolean(e);
                    boolean initial = e.getClass()
                            .getField("initialValue")
                            .getBoolean(e);
                    all.add(o(title, 30,
                            isSwitch ? "modulebool"
                                    : "modulenav",
                            title,
                            initial ? "1" : "0",
                            ""));
                }
            }
            return all.toArray(new String[0][]);
        } catch (Throwable ignored) {
            return base;
        }
    }

    static boolean hasOpenEscape(String[][] opts) {
        for (String[] row : opts) {
            if ("open".equals(row[2])) return true;
        }
        return false;
    }

    public static View build(
            final Activity activity,
            final String[] categories) {
        LinearLayout root = new LinearLayout(
                activity);
        root.setOrientation(
                LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        final TextView title = new TextView(
                activity);
        title.setTextColor(Color.WHITE);
        title.setTextSize(17f);
        title.setGravity(Gravity.CENTER);
        title.setPadding(16, 12, 16, 4);
        root.addView(title);
        final LinearLayout controlBox =
                new LinearLayout(activity);
        controlBox.setOrientation(
                LinearLayout.VERTICAL);
        controlBox.setGravity(Gravity.CENTER);
        controlBox.setPadding(24, 8, 24, 16);
        final RingView ring = new RingView(
                activity, categories,
                new RingView.Listener() {
                    @Override
                    public void onSelect(
                            String cat, String[] opt) {
                        title.setText(cat + " · "
                                + opt[0]);
                        showControl(activity, cat,
                                opt, controlBox, false);
                    }
                });
        float density = activity.getResources()
                .getDisplayMetrics().density;
        root.addView(ring,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams
                                .MATCH_PARENT,
                        Math.round(430f * density)));
        // Control centered at the bottom.
        root.addView(controlBox);
        int start = 0;
        if (pendingCategory != null) {
            for (int i = 0;
                    i < categories.length; i++) {
                if (categories[i].equals(
                        pendingCategory)) {
                    start = i;
                    break;
                }
            }
            pendingCategory = null;
        }
        ring.select(start, 0);
        StartupGuard.breadcrumb(activity,
                "settings-ring-3.214 contained "
                        + "categories="
                        + categories.length);
        return root;
    }

    /** Marker: full-settings-finder-3.238 */
    public static String fullSettingsMarker() {
        return "full-settings-finder-3.238";
    }

    /** Pure: total option rows in the full
     * settings view (all categories). */
    public static int fullSettingsRowCount() {
        int n = 0;
        for (String cat : categories()) {
            n += optionsFor(cat).length;
        }
        return n;
    }

    /**
     * Full settings view (3.238, Tim: full
     * settings view like before, modified in
     * Finder settings). The Finder Settings
     * pane shows the ENTIRE settings as a
     * scrolling control-panel list -- every
     * category as a section header with ALL
     * its options as rows with their real
     * controls inline (switch/slider/choice/
     * button), like the original full
     * Settings view -- instead of the ring
     * form. Modified for Finder: contained
     * in the right pane (caller scrolls),
     * panels expand inline on tap instead of
     * all building at once, nothing opens
     * the Settings window. The ring form
     * (main-ring Settings categories ring +
     * submenu rings) is unchanged, separate.
     */
    public static View buildFull(
            final Activity activity) {
        LinearLayout root = new LinearLayout(
                activity);
        root.setOrientation(
                LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        TextView title = new TextView(activity);
        title.setText("Settings");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(16, 12, 16, 8);
        root.addView(title);
        int rows = 0;
        for (final String cat : categories()) {
            if (optionsFor(activity, cat).length == 0) {
                continue;
            }
            TextView header = new TextView(
                    activity);
            header.setText(cat);
            header.setTextColor(0xFF35E0FF);
            header.setTextSize(17f);
            header.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            header.setPadding(16, 22, 16, 6);
            root.addView(header);
            for (final String[] opt
                    : optionsFor(activity, cat)) {
                rows++;
                if ("panel".equals(opt[2])) {
                    final LinearLayout box =
                            new LinearLayout(
                                    activity);
                    box.setOrientation(
                            LinearLayout.VERTICAL);
                    Button open = new Button(
                            activity);
                    open.setText(opt[0]);
                    open.setAllCaps(false);
                    open.setOnClickListener(v -> {
                        if (box.getChildCount()
                                == 0) {
                            showControl(activity,
                                    cat, opt, box, true);
                        } else {
                            box.removeAllViews();
                        }
                    });
                    root.addView(open);
                    root.addView(box);
                } else {
                    LinearLayout box =
                            new LinearLayout(
                                    activity);
                    box.setOrientation(
                            LinearLayout.VERTICAL);
                    box.setPadding(8, 4, 8, 4);
                    try {
                        showControl(activity, cat,
                                opt, box, true);
                    } catch (Throwable t) {
                        box.addView(info(activity,
                                opt[0]));
                    }
                    root.addView(box);
                }
            }
        }
        StartupGuard.breadcrumb(activity,
                fullSettingsMarker()
                        + " categories="
                        + categories().length
                        + " rows=" + rows);
        return root;
    }


    /** Marker: settings-list-window-3.256 */
    public static String listWindowMarker() {
        return "settings-list-window-3.256";
    }

    /** Pure: search match for the list window. */
    public static boolean listWindowMatches(
            String cat, String label,
            String query) {
        if (query == null
                || query.trim().isEmpty()) {
            return true;
        }
        String q = query.trim()
                .toLowerCase(java.util.Locale.US);
        return (cat != null && cat.toLowerCase(
                    java.util.Locale.US)
                    .contains(q))
                || (label != null && label
                    .toLowerCase(
                        java.util.Locale.US)
                    .contains(q));
    }

    private static int uiColor(String name,
            int def) {
        try {
            return Class.forName(
                    "app.control.launcher.Ui")
                    .getField(name).getInt(null);
        } catch (Throwable t) {
            return def;
        }
    }

    private static int uiDp(Context c, float v) {
        try {
            Object r = Class.forName(
                    "app.control.launcher.Ui")
                    .getMethod("dp", Context.class,
                            float.class)
                    .invoke(null, c, v);
            if (r instanceof Number) {
                return ((Number) r).intValue();
            }
        } catch (Throwable ignored) {
        }
        return Math.round(v * c.getResources()
                .getDisplayMetrics().density);
    }

    private static GradientDrawable cardBg(
            Context c, float radius) {
        try {
            Object r = Class.forName(
                    "app.control.launcher.Ui")
                    .getMethod("roundedStroke",
                            Context.class, int.class,
                            float.class, int.class)
                    .invoke(null, c,
                            uiColor("SURFACE",
                                    0xFF1A1A1A),
                            radius,
                            uiColor("LINE",
                                    0xFF333333));
            if (r instanceof GradientDrawable) {
                return (GradientDrawable) r;
            }
        } catch (Throwable ignored) {
        }
        GradientDrawable g =
                new GradientDrawable();
        g.setColor(0xFF1A1A1A);
        g.setCornerRadius(uiDp(c, radius));
        g.setStroke(1, 0xFF333333);
        return g;
    }

    private static TextView listText(Context c,
            String text, float size, int color) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private static ImageView glyphView(
            Context c, int glyph) {
        return glyphView(c, glyph, null);
    }

    /** 3.291 custom unique icons: keyed
     *  rows/groups/categories render base
     *  glyph + unique detail badge when
     *  the Custom icons module is ON;
     *  OFF (or no key) is the prior plain
     *  glyph exactly. */
    private static ImageView glyphView(
            Context c, int glyph, String key) {
        ImageView iv = new ImageView(c);
        try {
            int px = uiDp(c, 52f);
            if (key != null
                    && CustomIcons291
                            .enabled(c)) {
                android.graphics.Bitmap bmp =
                        CustomIcons291.bitmap(c,
                                key, glyph, px,
                                uiColor("ACCENT",
                                        0xFF35E0FF));
                if (bmp != null) {
                    iv.setImageBitmap(bmp);
                    return iv;
                }
            }
            android.graphics.Bitmap bmp =
                    android.graphics.Bitmap
                    .createBitmap(px, px,
                        android.graphics.Bitmap
                            .Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            Paint paint = new Paint(
                    Paint.ANTI_ALIAS_FLAG);
            paint.setColor(uiColor("ACCENT",
                    0xFF35E0FF));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(0.09f * px);
            Class<?> pg = Class.forName(
                    "app.control.launcher"
                            + ".PageGlyphs");
            java.lang.reflect.Method draw =
                    pg.getDeclaredMethod("draw",
                            Canvas.class, int.class,
                            float.class, float.class,
                            float.class, Paint.class);
            draw.setAccessible(true);
            draw.invoke(null, canvas, glyph,
                    px / 2f, px / 2f, px * 0.92f,
                    paint);
            iv.setImageBitmap(bmp);
        } catch (Throwable ignored) {
        }
        return iv;
    }

    private static String profileText(
            Context c, String method) {
        try {
            Object v = Class.forName(
                    "app.control.launcher.Profile")
                    .getMethod(method,
                            Context.class)
                    .invoke(null, c);
            if (v != null) return "" + v;
        } catch (Throwable ignored) {
        }
        return "";
    }

    // ---- 3.289 Finder-only settings ----
    // Tim: "remove the settings submenu and
    // build the entire settings menu into
    // finder settings. Make sure not to lose
    // any of the settings and review the
    // entire settings menu and organize it
    // and add any more settings that you
    // want to add". Ring Settings now opens
    // Finder Settings; the catalog below is
    // the single source. Every old category
    // appears exactly once under a group;
    // every old row renders unchanged (same
    // pref key/default/road). Added rows
    // are marked in addedRows289. 3.307
    // (Tim: duplicate settings everywhere):
    // those duplicate-destination rows are
    // gone -- one canonical row per setting
    // (module toggles only in Modules,
    // everything else only in its group;
    // see finderInventory307 /
    // duplicateGroups307).

    public static final String MARKER_289 =
            "settings-finder-only-3.289";

    /** Group -> old categories, each old
     *  category exactly once. */
    public static String[][] groups289() {
        return new String[][]{
            {"Home & Scene", "Home screen",
                    "Themes"},
            {"Ring & Controls"},
            {"Apps & Finder", "Share an app",
                    "Downloads", "Browser",
                    "Default home app"},
            {"Messages & Walkie", "Messages",
                    "Walkie-talkie",
                    "Chat & identity",
                    "SMS remote control",
                    "Notification commands",
                    "Notifications"},
            {"Connections & Mesh",
                    "Connections", "Radio"},
            {"Network & VPN", "Ad filter"},
            {"Security & Privacy", "Security",
                    "Device admin"},
            {"Accessibility & Helper",
                    "Deep view", "Setup"},
            {"Decompiler & Developer",
                    "Developer options",
                    "Modules", "ROM management"},
            {"Device & Admin", "Power saver"},
            {"Backup & Reset"},
            {"Modules"},
            {"About", "About"}};
    }

    /** Added 3.289 rows per group. Defaults
     *  preserve current behavior: weather
     *  on, tilt on, volume-ring on, label
     *  size 100%, map zoom 16. No label-pin
     *  Always/Touch setting: pin is fixed
     *  slide-touch-only per Tim. */
    static String[][] addedRows289(
            String group) {
        switch (group == null ? "" : group) {
            case "Home & Scene":
                return new String[][]{
                    bool("Scene weather effects",
                            43,
                            HomeScene280
                            .PREF_WEATHER_EFFECTS,
                            true),
                    call("Refresh map now", 24,
                            "locRefresh289"),
                    o("Map zoom", 24, "int",
                            LocationPin287
                                    .PREF_ZOOM,
                            "12", "20"),
                    call("Location permission",
                            24,
                            "locPermission289"),
                    bool("Offline map "
                                    + "auto-download "
                                    + "(Wi-Fi)",
                            24,
                            "offline_map_auto_302",
                            true),
                    call("Download town/city "
                                    + "map pack",
                            24,
                            "offlineDownload302"),
                    call("Offline map storage "
                                    + "cap",
                            24,
                            "offlineCap302"),
                    bool("Offline download "
                                    + "charging only",
                            24,
                            "offline_map_charging_302",
                            false),
                    call("Offline map radius",
                            24,
                            "offlineRadius302"),
                    call("Offline map storage",
                            24,
                            "offlineStatus302"),
                    call("Delete downloaded "
                                    + "map",
                            24,
                            "offlineDelete302"),
                    call("Street map tint "
                                    + "(satellite "
                                    + "natural)",
                            24,
                            "mapTint302"),
                    call("Map mode (Auto / "
                                    + "Street / "
                                    + "Satellite / "
                                    + "Hybrid)",
                            31,
                            "mapMode305"),
                    // 3.307: single navigation
                    // row (not a toggle) for the
                    // module switches that used
                    // to be duplicated here.
                    call("Modules: Holiday, "
                                    + "Location, "
                                    + "Camera \u2192",
                            30,
                            "gotoModules307:home")};
            case "Ring & Controls":
                // 3.307: Volume keys toggle
                // lives only in Modules; tilt
                // sliders moved here from Home
                // screen so all tilt/pressure
                // settings sit in one group.
                return new String[][]{
                    boolCall("Tilt to rotate ring",
                            32,
                            "TiltRing.setEnabled",
                            "TiltRing.enabled",
                            true),
                    o("Tilt range", 5, "int",
                            "ring_tilt_range_deg",
                            "10", "90"),
                    o("Rotation sensitivity", 5,
                            "int",
                            "ring_rotation_"
                                    + "sensitivity_pct",
                            "25", "400"),
                    o("Label size", 13, "int",
                            "label_size_pct",
                            "70", "150"),
                    // 3.392 (Tim): icon spacing
                    // slider, persisted, live
                    // ring geometry (ellipse
                    // radii; 100 = as before).
                    o("Icon spacing", 5, "int",
                            RingScale.KEY_SPACING392,
                            "50", "200"),
                    o("Keyboard height", 5, "int",
                            "keyboard_height_pct",
                            "60", "140"),
                    o("Keyboard frost", 5, "int",
                            "keyboard_frost_pct",
                            "0", "100"),
                    // Pressure bands (3.305, Tim):
                    // ground->head range split by
                    // 5; sensitivity scales the
                    // in/out pressure change.
                    nav("Calibrate pressure "
                                    + "(ground to head)",
                            5,
                            "CalibrationActivity"),
                    o("Pressure sensitivity", 5,
                            "int",
                            RingZoom
                                    .KEY_PRESSURE_SENSITIVITY_305,
                            "25", "300"),
                    call("Pressure calibration "
                                    + "readout",
                            5,
                            "pressureCalInfo305"),
                    // 3.308: diagnostics copy
                    // without Camera info
                    // (snapshot, never blocks).
                    call("Camera diagnostics",
                            5,
                            "cameraDiagnostics308"),
                    call("Modules: Volume keys, "
                                    + "Label pin \u2192",
                            30,
                            "gotoModules307:ring")};
            case "Apps & Finder":
                return new String[][]{
                    call("Choose favorites", 3,
                            "appPicker:favorites")};
            case "Messages & Walkie":
                return new String[][]{
                    o("Walkie voice bitrate", 26,
                        "choice",
                        WalkieAdaptive383.PREF_MODE,
                        "auto|Auto 6kbps (longer chunks on slow "
                        + "connection),"
                        + "fixed12|Fixed 12kbps,"
                        + "low6|Low 6kbps",
                        ""),
                    nav("Message cleanup", 18,
                            "CleanupActivity"),
                    panel("SMS gateway", 18,
                            "SmsGatewayPanel386"),
                    o("SMS gateway mode", 18,
                        "choice",
                        SmsGateway386.PREF_MODE,
                        "auto|Auto when no service,"
                        + "always|Always via gateway,"
                        + "off|Off (never via gateway)",
                        ""),
                    // 3.387 canonical forward row
                    // (panel shows copy/status, no
                    // duplicate control; module
                    // toggle only in Modules).
                    o("Gateway forward", 18,
                        "choice",
                        SmsGateway386.PREF_FORWARD,
                        "replies|Replies only,"
                        + "unmatched|Unmatched too,"
                        + "all|All incoming",
                        "")};
            case "Security & Privacy":
                // 3.392 (Tim: honeypot should
                // have menu): real panel --
                // Monitor / Decoys /
                // Detections / Settings --
                // replacing the toast-only
                // status row. Module toggle
                // stays only in Modules.
                return new String[][]{
                    panel("Honeypot", 24,
                            "HoneypotPanel392")};
            case "Network & VPN":
                return new String[][]{
                    nav("Traffic monitor / "
                            + "Remove VPN profile",
                            10,
                            "TrafficMonitor"
                                    + "Activity")};
            case "Accessibility & Helper":
                return new String[][]{
                    call("Accessibility settings",
                            5, "a11ySettings289"),
                    call("App settings & "
                            + "permissions", 6,
                            "appSettings289")};
            case "Backup & Reset":
                return new String[][]{
                    call("Export settings", 29,
                            "exportSettings289"),
                    call("Import settings", 29,
                            "importSettings289"),
                    call("Reset all settings",
                            11,
                            "resetSettings289")};
            case "Modules": {
                // 3.289 module registry rows;
                // 3.307: ONE row per module --
                // whole-row ON/OFF with the
                // description/version as the
                // row subtitle (opt[5], unused
                // by bool rows), instead of a
                // second info row that read as
                // a duplicate setting. Bug
                // fixes and core structure are
                // not modules (Modules.java).
                java.util.List<String[]> rows =
                        new ArrayList<>();
                for (String[] m
                        : Modules.registry()) {
                    String[] row = bool(m[1],
                            30, m[4], Modules
                                    .defaultOn(
                                            m[0]));
                    row[5] = m[2] + " (since "
                            + m[3] + ")";
                    rows.add(row);
                }
                return rows.toArray(
                        new String[0][]);
            }
            case "About":
                return new String[][]{
                    call("Control version", 13,
                            "version289"),
                    call("Credits", 24,
                            "credits325"),
                    call("Rescue", 11,
                            "rescue289")};
            default:
                return new String[0][];
        }
    }

    /** Pure-ish inventory counts (harness):
     *  old catalog rows, added rows, and
     *  whether every old category is
     *  grouped exactly once. */
    public static int catalogRowCount289() {
        int n = 0;
        for (String cat : categories()) {
            n += optionsFor(cat).length;
        }
        return n;
    }

    public static int addedRowCount289() {
        int n = 0;
        for (String[] g : groups289()) {
            n += addedRows289(g[0]).length;
        }
        return n;
    }

    public static boolean groupsCoverAll289() {
        java.util.List<String> seen =
                new ArrayList<>();
        for (String[] g : groups289()) {
            for (int i = 1; i < g.length;
                    i++) {
                if (seen.contains(g[i])) {
                    return false;
                }
                seen.add(g[i]);
            }
        }
        if (seen.size() != categories().length) {
            return false;
        }
        for (String cat : categories()) {
            if (!seen.contains(cat)) {
                return false;
            }
        }
        return true;
    }


    // ---- 3.307 duplicate settings ----
    // Tim: "there's duplicate setting
    // everywhere" in Finder Settings.
    // Before: 156 catalog rows, 10 exact
    // duplicate canonical ids (13 extra
    // copies) + 15 module description info
    // rows that read as second copies.
    // After: one canonical row per setting
    // -- module toggles only in Modules,
    // non-module settings only in their
    // group, at most one navigation row
    // into Modules per affected group.
    // Removing a duplicate row never
    // removes the setting: pref key,
    // default and action road are the
    // canonical row's, unchanged.

    public static final String MARKER_307 =
            "settings-dedupe-3.307";

    // Set by buildListWindow: opens the
    // Modules group (navigation rows).
    private static Runnable gotoModules307;
    // 3.395 sticky-category-3.395
    private static Runnable closeCategory395;
    public static boolean closeOpenCategory395() {
        if (closeCategory395 == null) return false;
        closeCategory395.run();
        return true;
    }
    private static View modulesGroupRow307;

    /** Pure: canonical identity of a row:
     *  kind + pref key / setter / action id
     *  (title only for dynamic code-module
     *  and info rows, which have no pref).
     *  Semantic aliases that land on the
     *  exact same screen/action fold to one
     *  id, so the inventory cannot call
     *  them distinct settings. */
    public static String canonicalId307(
            String[] opt) {
        if (opt == null || opt.length < 4) {
            return "?:";
        }
        String kind = opt[2] == null ? ""
                : opt[2];
        String arg = opt[3] == null ? ""
                : opt[3];
        if ("modulebool".equals(kind)
                || "modulenav".equals(kind)) {
            return "codemodule:" + opt[0];
        }
        if ("boolcall".equals(kind)) {
            int bar = arg.indexOf('|');
            return "boolcall:" + (bar > 0
                    ? arg.substring(0, bar)
                    : arg);
        }
        if ("restartBridge".equals(arg)) {
            arg = "DeepViewActivity"
                    + ".openFloating";
        }
        if ("accessibility".equals(arg)
                || "a11ySettings289"
                        .equals(arg)) {
            arg = "accessibilitySettings";
        }
        if ("filter".equals(kind)) {
            return "bool:" + arg;
        }
        if ("overlayring".equals(kind)) {
            return "bool:" + arg;
        }
        return kind + ":" + arg;
    }

    /** Pure: true for the browsing-only
     *  navigation rows into Modules. They
     *  are not settings and are suppressed
     *  in search, where the canonical
     *  toggle row itself is the result. */
    public static boolean isModulesNav307(
            String[] opt) {
        return opt != null && opt.length > 3
                && opt[3] != null
                && opt[3].startsWith(
                        "gotoModules307");
    }

    /** Pure inventory of every static
     *  Finder Settings row, in render
     *  order: {group, category-or-"",
     *  label, kind, canonicalId}. Dynamic
     *  CodeModuleHost rows (old Modules
     *  category) are not static; the list
     *  renderer dedupes those at render
     *  time by canonical id + title. Panel
     *  rows count once here; rows inside
     *  an expanded panel belong to that
     *  panel's own code, not this catalog. */
    public static String[][]
            finderInventory307() {
        List<String[]> out = new ArrayList<>();
        for (String[] g : groups289()) {
            for (String[] opt
                    : addedRows289(g[0])) {
                out.add(new String[]{g[0], "",
                        opt[0], opt[2],
                        canonicalId307(opt)});
            }
            for (int ci = 1; ci < g.length;
                    ci++) {
                for (String[] opt
                        : optionsFor(g[ci])) {
                    out.add(new String[]{g[0],
                            g[ci], opt[0],
                            opt[2],
                            canonicalId307(opt)});
                }
            }
        }
        return out.toArray(new String[0][]);
    }

    /** Pure: duplicate canonical ids in
     *  the inventory, one entry per id:
     *  {canonicalId, count, locations}.
     *  Empty = no duplicate settings. */
    public static String[][]
            duplicateGroups307() {
        List<String> ids = new ArrayList<>();
        List<List<String>> places =
                new ArrayList<>();
        for (String[] row
                : finderInventory307()) {
            int at = ids.indexOf(row[4]);
            String where = row[1].isEmpty()
                    ? row[0]
                    : row[0] + " > " + row[1];
            where += " | " + row[2];
            if (at < 0) {
                ids.add(row[4]);
                List<String> one =
                        new ArrayList<>();
                one.add(where);
                places.add(one);
            } else {
                places.get(at).add(where);
            }
        }
        List<String[]> out = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            if (places.get(i).size() > 1) {
                StringBuilder sb =
                        new StringBuilder();
                for (String w : places.get(i)) {
                    if (sb.length() > 0) {
                        sb.append(" ; ");
                    }
                    sb.append(w);
                }
                out.add(new String[]{ids.get(i),
                        String.valueOf(
                                places.get(i)
                                        .size()),
                        sb.toString()});
            }
        }
        return out.toArray(new String[0][]);
    }

    public static boolean
            finderHasNoDuplicates307() {
        return duplicateGroups307().length
                == 0;
    }

    /** Pure: row count per group, aligned
     *  with groups289() order. */
    public static int[] groupRowCounts307() {
        String[][] groups = groups289();
        int[] counts = new int[groups.length];
        for (String[] row
                : finderInventory307()) {
            for (int i = 0;
                    i < groups.length; i++) {
                if (groups[i][0].equals(
                        row[0])) {
                    counts[i]++;
                    break;
                }
            }
        }
        return counts;
    }

    /** Pure: every module pref has exactly
     *  one toggle row and it is in the
     *  Modules group; no module pref is
     *  toggled from any other group. */
    public static boolean
            moduleTogglesOnlyInModules307() {
        for (String[] m : Modules.registry()) {
            int found = 0;
            for (String[] row
                    : finderInventory307()) {
                if (row[4].equals(
                        "bool:" + m[4])) {
                    found++;
                    if (!"Modules".equals(
                            row[0])) {
                        return false;
                    }
                }
            }
            if (found != 1) return false;
        }
        return true;
    }

    /** Pure: extra search terms for a row,
     *  so a setting stays findable from the
     *  place/name its removed duplicate
     *  used (Holiday from Home & Scene,
     *  Calibrate from Developer, App
     *  switch button, Restart the bridge,
     *  ...) without a second row. */
    public static String searchKeywords307(
            String[] opt) {
        String id = canonicalId307(opt);
        StringBuilder sb = new StringBuilder();
        if (opt != null && opt.length > 3
                && Modules.moduleIdForPref307(
                        opt[3]) != null) {
            sb.append(" module modules"
                    + " feature toggle on off");
        }
        switch (id) {
            case "bool:holiday_themes":
                sb.append(" home scene"
                        + " christmas holiday"
                        + " themes");
                break;
            case "bool:volume_ring_on":
                sb.append(" ring controls"
                        + " volume keys");
                break;
            case "nav:CalibrationActivity":
                sb.append(" calibrate"
                        + " pressure tilt home"
                        + " screen developer"
                        + " ground head");
                break;
            case "call:pressureCalInfo305":
                sb.append(" pressure"
                        + " calibration readout"
                        + " range bands");
                break;
            case "call:displayLockOff311":
            case "call:displayLockDiag311":
                sb.append(" security display"
                        + " disabled lock fingerprint"
                        + " kiosk escape turn off"
                        + " diagnostics");
                break;
            case "call:cameraDiagnostics308":
                sb.append(" camera"
                        + " diagnostics copy"
                        + " viewfinder preview"
                        + " error");
                break;
            case "boolcall:CameraPolicy320"
                    + ".setEnabled":
                sb.append(" security camera"
                        + " disabled policy"
                        + " device owner enable");
                break;
            case "call:appPicker:favorites":
                sb.append(" choose favorites"
                        + " home screen apps"
                        + " finder");
                break;
            case "call:overlayPermission":
                sb.append(" overlay"
                        + " permission developer"
                        + " display over other"
                        + " apps");
                break;
            case "call:SettingsAdminActivity"
                    + ".openFullscreen":
            case "call:unsuspendWorkPolicy":
            case "call:suspendedList289":
                sb.append(" security privacy"
                        + " device admin"
                        + " work policy");
                break;
            case "call:DeepViewActivity"
                    + ".openFloating":
                sb.append(" bridge restart"
                        + " auto-restart shell"
                        + " deep view");
                break;
            case "call:accessibilitySettings":
                sb.append(" accessibility"
                        + " app switch button"
                        + " developer");
                break;
            case "nav:ModulesActivity":
                sb.append(" modules ai"
                        + " requests decompiler"
                        + " developer");
                break;
            case "bool:mesh_share":
            case "bool:mesh_use":
                sb.append(" mesh vpn"
                        + " connections share"
                        + " use internet");
                break;
            case "nav:TrafficMonitorActivity":
                sb.append(" vpn remove"
                        + " profile traffic"
                        + " monitor network");
                break;
            case "bool:filter_on":
            case "panel:FilterPanel":
                sb.append(" ad filter vpn"
                        + " network dns");
                break;
            case "call:exportSettings289":
            case "call:importSettings289":
            case "call:resetSettings289":
                sb.append(" backup reset"
                        + " settings");
                break;
            case "int:label_size_pct":
                sb.append(" ring controls"
                        + " label size");
                break;
            case "call:version289":
            case "call:rescue289":
                sb.append(" about version"
                        + " rescue");
                break;
            case "panel:ThemesPanel":
                sb.append(" themes icon pack mac"
                        + " holographic 3d spectrum"
                        + " rainbow personal menu icons"
                        + " finder credits"
                        + " wireframe globe icons");
                break;
            case "call:credits325":
            case "call:mapCredits317":
                sb.append(" about credits icons"
                        + " macosicons creator map"
                        + " esri vantor earthstar"
                        + " openstreetmap nominatim"
                        + " street view attribution");
                break;
            case "bool:offline_map_auto_302":
            case "bool:module_offline_map_area":
                sb.append(" offline map"
                        + " download town city"
                        + " pack home scene"
                        + " location");
                break;
            case "call:mapTint302":
            case "call:mapMode305":
                sb.append(" location map"
                        + " tint mode satellite"
                        + " street hybrid home"
                        + " scene");
                break;
            case "bool:module_camera_menu":
            case "bool:module_camera_"
                    + "viewfinder":
                sb.append(" camera"
                        + " viewfinder photo"
                        + " video selfie flash"
                        + " home scene");
                break;
            default:
                break;
        }
        return sb.toString();
    }

    /** Pure: Finder Settings search match.
     *  Every query token must appear in the
     *  row's label, subtitle, category,
     *  canonical id or keywords. The group
     *  name alone no longer matches every
     *  row in the group (searching
     *  "accessibility" used to return the
     *  whole Accessibility & Helper group);
     *  group words that matter are in the
     *  keywords above. Modules navigation
     *  rows never match: search shows the
     *  canonical toggle, not a shortcut. */
    public static boolean searchMatches307(
            String cat, String[] opt,
            String query) {
        if (opt == null) return false;
        if (query == null
                || query.trim().isEmpty()) {
            return true;
        }
        if (isModulesNav307(opt)) {
            return false;
        }
        StringBuilder hay = new StringBuilder();
        hay.append(opt[0]).append(' ');
        if (cat != null) {
            hay.append(cat).append(' ');
        }
        hay.append(canonicalId307(opt)
                .replace('_', ' ')
                .replace(':', ' '))
                .append(' ');
        if (opt.length > 5 && opt[5] != null
                && "bool".equals(opt[2])) {
            hay.append(opt[5]).append(' ');
        }
        hay.append(searchKeywords307(opt));
        String text = hay.toString()
                .toLowerCase(
                        java.util.Locale.US);
        for (String token : query.trim()
                .toLowerCase(
                        java.util.Locale.US)
                .split("\\s+")) {
            if (!token.isEmpty()
                    && !text.contains(token)) {
                return false;
            }
        }
        return true;
    }

    /** Pure: deduped search results over
     *  the static inventory, in render
     *  order, unique by canonical id:
     *  {group, category, label, kind,
     *  canonicalId}. The list renderer
     *  applies the same first-wins dedupe
     *  to dynamic rows it adds. */
    public static String[][] searchRows307(
            String query) {
        List<String[]> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (String[] g : groups289()) {
            for (String[] opt
                    : addedRows289(g[0])) {
                if (searchMatches307("", opt,
                        query)
                        && !seen.contains(
                                canonicalId307(
                                        opt))) {
                    seen.add(canonicalId307(opt));
                    out.add(new String[]{g[0],
                            "", opt[0], opt[2],
                            canonicalId307(opt)});
                }
            }
            for (int ci = 1; ci < g.length;
                    ci++) {
                for (String[] opt
                        : optionsFor(g[ci])) {
                    if (searchMatches307(
                            g[ci], opt, query)
                            && !seen.contains(
                                    canonicalId307(
                                            opt))) {
                        seen.add(canonicalId307(
                                opt));
                        out.add(new String[]{
                                g[0], g[ci],
                                opt[0], opt[2],
                                canonicalId307(
                                        opt)});
                    }
                }
            }
        }
        return out.toArray(new String[0][]);
    }

    /** Slider default = engine default, so
     *  the slider never shows a value the
     *  engine is not using (3.286 lesson,
     *  extended to added sliders). */
    static int intDefault289(String pref,
            int min) {
        if ("ring_tilt_range_deg".equals(pref)) {
            return RingZoom
                    .TILT_RANGE_DEFAULT_DEG;
        }
        if ("ring_rotation_sensitivity_pct"
                .equals(pref)) {
            return RingZoom
                    .ROTATION_SENS_DEFAULT;
        }
        if ("label_size_pct".equals(pref)) {
            return 100;
        }
        if (RingScale.KEY_SPACING392.equals(pref)) {
            return RingScale.SPACING_DEFAULT392;
        }
        if (RingZoom.KEY_PRESSURE_SENSITIVITY_305
                .equals(pref)) {
            return RingZoom
                    .PRESSURE_SENS_DEFAULT_305;
        }
        if (LocationPin287.PREF_ZOOM
                .equals(pref)) {
            return 16;
        }
        return min;
    }

    /** Live readout under the pressure
     *  sensitivity slider (3.305). */
    static String pressureSensText305(
            Context activity, int sensitivityPct) {
        float range = RingZoom
                .effectiveRangeHpa305(activity);
        float required = RingZoom
                .requiredDeltaHpa305(range,
                        sensitivityPct, 0f, 0f);
        return String.format(
                java.util.Locale.US,
                "%d%% — move in/out needs %.1f%% "
                        + "of calibrated range "
                        + "(%.4f hPa)%s",
                sensitivityPct,
                required / range * 100f,
                required,
                RingZoom.pressureCalibrated305(
                        activity)
                        ? ""
                        : " [uncalibrated "
                                + "estimate]");
    }

    /**
     * Settings window list view (3.256, Tim:
     * settings window like before it was moved
     * into Finder, list view, built into the
     * Finder Settings view). Recreates the
     * original SettingsActivity list form
     * inside the Finder right pane: profile
     * card on top, Search settings field,
     * category list rows (glyph + title + >)
     * that expand inline into the category
     * card with its rows (glyph, label, switch
     * right / chevron, dividers), one category
     * open at a time. Search filters categories
     * and rows like the original. Contained in
     * Finder: no Settings window opens; ring
     * Settings stays its own separate form.
     * Search sits under the profile card
     * (Finder pane scrolls, so a bottom field
     * would be off-screen).
     */
    public static View buildListWindow(
            final Activity activity) {
        final LinearLayout root =
                new LinearLayout(activity);
        root.setOrientation(
                LinearLayout.VERTICAL);
        root.setBackgroundColor(
                uiColor("BG", Color.BLACK));
        // Profile card (original window top).
        LinearLayout profile = new LinearLayout(
                activity);
        profile.setOrientation(
                LinearLayout.HORIZONTAL);
        profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setBackground(cardBg(activity,
                16f));
        int pad = uiDp(activity, 16f);
        profile.setPadding(pad, pad, pad, pad);
        String name = profileText(activity,
                "displayName");
        if (name.isEmpty()) name = "Control";
        TextView initials = listText(activity,
                name.substring(0, 1)
                        .toUpperCase(
                            java.util.Locale.US),
                17f, uiColor("ACCENT",
                        0xFF35E0FF));
        initials.setGravity(Gravity.CENTER);
        initials.setBackground(cardBg(activity,
                12f));
        profile.addView(initials,
                new LinearLayout.LayoutParams(
                        uiDp(activity, 44f),
                        uiDp(activity, 44f)));
        LinearLayout texts = new LinearLayout(
                activity);
        texts.setOrientation(
                LinearLayout.VERTICAL);
        texts.addView(listText(activity, name,
                19f, uiColor("TEXT",
                        Color.WHITE)));
        String fp = profileText(activity,
                "relayShortFingerprint");
        texts.addView(listText(activity,
                fp.isEmpty() ? ""
                        : "Profile key " + fp,
                13f, uiColor("DIM",
                        0xFF999999)));
        LinearLayout.LayoutParams tp =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT,
                        1f);
        tp.setMargins(uiDp(activity, 12f), 0,
                uiDp(activity, 8f), 0);
        profile.addView(texts, tp);
        profile.addView(listText(activity, "›",
                22f, uiColor("DIM", 0xFF999999)));
        profile.setOnClickListener(v ->
                runAction(activity, nav("Profile",
                        13,
                        "SettingsProfileActivity")));
        root.addView(profile);
        // Search settings (original field).
        final EditText search =
                new EditText(activity);
        search.setHint("Search settings");
        search.setSingleLine(true);
        // 3.300: explicit focusable/clickable
        // (Finder resume force-hide used to
        // park focus + hide IME in this
        // window; RingZoom now skips non-Main
        // activities, flags stated anyway).
        search.setEnabled(true);
        search.setFocusable(true);
        search.setFocusableInTouchMode(true);
        search.setClickable(true);
        search.setTextColor(uiColor("TEXT",
                Color.WHITE));
        search.setHintTextColor(uiColor("DIM",
                0xFF999999));
        search.setTextSize(16f);
        search.setBackground(cardBg(activity,
                999f));
        int sp = uiDp(activity, 12f);
        search.setPadding(sp, uiDp(activity,
                10f), sp, uiDp(activity, 10f));
        LinearLayout.LayoutParams slp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams
                                .MATCH_PARENT,
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT);
        slp.setMargins(0, uiDp(activity, 12f),
                0, uiDp(activity, 4f));
        root.addView(search, slp);
        final TextView stickyHeader395 =
                listText(activity, "", 16f,
                        uiColor("TEXT", Color.WHITE));
        stickyHeader395.setPadding(uiDp(activity, 12f),
                uiDp(activity, 10f), uiDp(activity, 12f),
                uiDp(activity, 10f));
        stickyHeader395.setBackground(cardBg(activity, 14f));
        stickyHeader395.setVisibility(View.GONE);
        root.addView(stickyHeader395,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
        final LinearLayout list =
                new LinearLayout(activity);
        list.setOrientation(
                LinearLayout.VERTICAL);
        ScrollView listScroll395 = new ScrollView(activity);
        listScroll395.addView(list);
        root.addView(listScroll395,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        // 3.289: tilt/volume migration runs
        // here too, so the toggles below show
        // their true (reset ON) state.
        Surfaces289.migrateTiltVolume289(
                activity);
        Modules.refresh(activity);
        final String[] openGroup = {null};
        final Runnable[] rebuild = new Runnable[1];
        final int[] groupGlyphs =
                CustomIcons291.GROUP_GLYPHS;
        rebuild[0] = () -> {
            if (openGroup[0] != null) {
                stickyHeader395.setText("\u2039 " + openGroup[0]);
                stickyHeader395.setVisibility(View.VISIBLE);
                stickyHeader395.setOnClickListener(v -> {
                    openGroup[0] = null;
                    rebuild[0].run();
                });
                closeCategory395 = () -> {
                    openGroup[0] = null;
                    closeCategory395 = null;
                    rebuild[0].run();
                };
            } else {
                stickyHeader395.setVisibility(View.GONE);
                closeCategory395 = null;
            }
            list.removeAllViews();
            String q = search.getText() == null
                    ? "" : search.getText()
                            .toString();
            boolean searching = !q.trim()
                    .isEmpty();
            // 3.307 render dedupe, first
            // canonical row wins. Dynamic
            // code-module rows whose title
            // duplicates a registry module
            // are pre-seeded as seen, so the
            // registry toggle is the one
            // that renders.
            final List<String> seenIds307 =
                    new ArrayList<>();
            final List<String> seenModTitles307 =
                    new ArrayList<>();
            for (String[] m
                    : Modules.registry()) {
                seenModTitles307.add(m[1]
                        .toLowerCase(
                                java.util.Locale
                                        .US));
            }
            String[][] groups = groups289();
            for (int gi = 0;
                    gi < groups.length; gi++) {
                final String group =
                        groups[gi][0];
                String[][] added =
                        addedRows289(group);
                boolean any = !searching;
                if (!any) {
                    for (String[] o : added) {
                        if (searchMatches307(
                                "", o, q)
                                && !seenIds307
                                        .contains(
                                                canonicalId307(
                                                        o))) {
                            any = true;
                            break;
                        }
                    }
                }
                if (!any) {
                    for (int ci = 1;
                            ci < groups[gi].length
                                    && !any; ci++) {
                        String cat =
                                groups[gi][ci];
                        for (String[] o
                                : optionsFor(
                                        activity,
                                        cat)) {
                            if (searchMatches307(
                                    cat, o, q)
                                    && !seenIds307
                                            .contains(
                                                    canonicalId307(
                                                            o))) {
                                any = true;
                                break;
                            }
                        }
                    }
                }
                if (!any) continue;
                final boolean open = group.equals(
                        openGroup[0])
                        || searching;
                LinearLayout row =
                        new LinearLayout(activity);
                row.setOrientation(
                        LinearLayout.HORIZONTAL);
                row.setGravity(
                        Gravity.CENTER_VERTICAL);
                row.setBackground(cardBg(
                        activity, 14f));
                row.setPadding(uiDp(activity,
                        12f), uiDp(activity, 10f),
                        uiDp(activity, 10f),
                        uiDp(activity, 10f));
                row.addView(glyphView(activity,
                        gi < groupGlyphs.length
                                ? groupGlyphs[gi]
                                : 13,
                        "group/" + group),
                        new LinearLayout
                                .LayoutParams(
                                uiDp(activity,
                                        24f),
                                uiDp(activity,
                                        24f)));
                TextView title = listText(
                        activity, group, 15f,
                        uiColor("TEXT",
                                Color.WHITE));
                LinearLayout.LayoutParams tlp =
                        new LinearLayout
                                .LayoutParams(0,
                                LinearLayout
                                    .LayoutParams
                                    .WRAP_CONTENT,
                                1f);
                tlp.setMargins(uiDp(activity,
                        12f), 0, uiDp(activity,
                        8f), 0);
                row.addView(title, tlp);
                row.addView(listText(activity,
                        open ? "\u2304" : "\u203a",
                        20f, uiColor("DIM",
                                0xFF999999)));
                row.setOnClickListener(v -> {
                    openGroup[0] = group.equals(
                            openGroup[0])
                            ? null : group;
                    rebuild[0].run();
                });
                LinearLayout.LayoutParams rlp =
                        new LinearLayout
                                .LayoutParams(
                                LinearLayout
                                    .LayoutParams
                                    .MATCH_PARENT,
                                LinearLayout
                                    .LayoutParams
                                    .WRAP_CONTENT);
                rlp.setMargins(0,
                        uiDp(activity, 8f), 0, 0);
                list.addView(row, rlp);
                if ("Modules".equals(group)) {
                    modulesGroupRow307 = row;
                }
                if (!open) continue;
                LinearLayout card =
                        new LinearLayout(activity);
                card.setOrientation(
                        LinearLayout.VERTICAL);
                card.setBackground(cardBg(
                        activity, 16f));
                // Added rows first (3.307:
                // search match + canonical
                // dedupe, first row wins).
                for (String[] opt : added) {
                    if (searching
                            && !searchMatches307(
                                    "", opt, q)) {
                        continue;
                    }
                    if (seenIds307.contains(
                            canonicalId307(opt))) {
                        continue;
                    }
                    seenIds307.add(
                            canonicalId307(opt));
                    try {
                        showListRow(activity,
                                group, opt, card);
                    } catch (Throwable t) {
                        card.addView(info(
                                activity,
                                opt[0]));
                    }
                }
                // Every old category in this
                // group, subheader + all rows.
                for (int ci = 1;
                        ci < groups[gi].length;
                        ci++) {
                    final String cat =
                            groups[gi][ci];
                    String[][] opts = optionsFor(
                            activity, cat);
                    boolean catAny = !searching;
                    if (!catAny) {
                        for (String[] o : opts) {
                            if (searchMatches307(
                                    cat, o, q)
                                    && !seenIds307
                                            .contains(
                                                    canonicalId307(
                                                            o))) {
                                catAny = true;
                                break;
                            }
                        }
                    }
                    if (!catAny) continue;
                    // 3.291: category subheader
                    // carries its custom unique
                    // icon (was text only).
                    LinearLayout subRow =
                            new LinearLayout(
                                    activity);
                    subRow.setOrientation(
                            LinearLayout
                                    .HORIZONTAL);
                    subRow.setGravity(
                            Gravity
                                    .CENTER_VERTICAL);
                    subRow.setPadding(
                            uiDp(activity, 12f),
                            uiDp(activity, 10f),
                            uiDp(activity, 12f),
                            uiDp(activity, 2f));
                    int catGlyph = 13;
                    String[] allCats =
                            categories();
                    for (int cati = 0;
                            cati < allCats.length;
                            cati++) {
                        if (allCats[cati]
                                .equals(cat)
                                && cati
                                < CATEGORY_GLYPHS
                                        .length) {
                            catGlyph =
                                    CATEGORY_GLYPHS
                                            [cati];
                            break;
                        }
                    }
                    subRow.addView(glyphView(
                            activity, catGlyph,
                            "category/" + cat),
                            new LinearLayout
                                    .LayoutParams(
                                    uiDp(activity,
                                            18f),
                                    uiDp(activity,
                                            18f)));
                    TextView sub = listText(
                            activity, cat, 12f,
                            uiColor("ACCENT",
                                    0xFF35E0FF));
                    sub.setPadding(
                            uiDp(activity, 8f),
                            0, 0, 0);
                    subRow.addView(sub);
                    // 3.307: no category
                    // subheader in search
                    // results (group header +
                    // row label is enough; the
                    // subheader read as a
                    // duplicate row), and never
                    // when it repeats the group.
                    if (!searching
                            && !cat.equals(
                                    group)) {
                        card.addView(subRow);
                    }
                    for (String[] opt : opts) {
                        if (searching
                                && !searchMatches307(
                                        cat, opt,
                                        q)) {
                            continue;
                        }
                        if (seenIds307.contains(
                                canonicalId307(
                                        opt))) {
                            continue;
                        }
                        if (("modulebool".equals(
                                opt[2])
                                || "modulenav"
                                        .equals(
                                                opt[2]))
                                && seenModTitles307
                                        .contains(
                                                opt[0]
                                                .toLowerCase(
                                                        java.util.Locale.US))) {
                            continue;
                        }
                        seenIds307.add(
                                canonicalId307(
                                        opt));
                        try {
                            showListRow(activity,
                                    cat, opt,
                                    card);
                        } catch (Throwable t) {
                            card.addView(info(
                                    activity,
                                    opt[0]));
                        }
                    }
                }
                LinearLayout.LayoutParams clp =
                        new LinearLayout
                                .LayoutParams(
                                LinearLayout
                                    .LayoutParams
                                    .MATCH_PARENT,
                                LinearLayout
                                    .LayoutParams
                                    .WRAP_CONTENT);
                clp.setMargins(0, 0, 0,
                        uiDp(activity, 8f));
                list.addView(card, clp);
            }
        };
        gotoModules307 = () -> {
            openGroup[0] = "Modules";
            rebuild[0].run();
            View r = modulesGroupRow307;
            if (r != null) {
                r.post(() -> r
                        .requestRectangleOnScreen(
                                new android.graphics
                                        .Rect(0, 0,
                                        r.getWidth(),
                                        r.getHeight()),
                                false));
            }
        };
        search.addTextChangedListener(
                new TextWatcher() {
            @Override public void
                    beforeTextChanged(
                            CharSequence s,
                            int a, int b,
                            int c) {
            }
            @Override public void
                    onTextChanged(
                            CharSequence s,
                            int a, int b,
                            int c) {
                rebuild[0].run();
            }
            @Override public void
                    afterTextChanged(
                            Editable e) {
            }
        });
        rebuild[0].run();
        StartupGuard.breadcrumb(activity,
                "settings-inline-panel-3.391 "
                        + listWindowMarker() + " "
                        + MARKER_307
                        + " categories="
                        + categories().length
                        + " rows="
                        + finderInventory307()
                                .length
                        + " duplicates="
                        + duplicateGroups307()
                                .length);
        return root;
    }

    /** One list-view row in a category card. */
    private static void showListRow(
            final Context activity,
            final String cat,
            final String[] opt,
            LinearLayout card) {
        if (card.getChildCount() > 0) {
            View div = new View(activity);
            div.setBackgroundColor(uiColor(
                    "LINE", 0xFF333333));
            LinearLayout.LayoutParams dlp =
                    new LinearLayout.LayoutParams(
                            LinearLayout
                                    .LayoutParams
                                    .MATCH_PARENT,
                            Math.max(1,
                                    uiDp(activity,
                                            1f)));
            dlp.setMargins(uiDp(activity, 50f),
                    0, 0, 0);
            card.addView(div, dlp);
        }
        String kind = opt[2];
        boolean isBool = "bool".equals(kind)
                || "boolcall".equals(kind)
                || "filter".equals(kind)
                || "autoupdate".equals(kind)
                || "autoupdate_metered"
                        .equals(kind)
                || "overlayring".equals(kind)
                || "modulebool".equals(kind);
        LinearLayout row = new LinearLayout(
                activity);
        row.setOrientation(
                LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(uiDp(activity,
                48f));
        row.setPadding(uiDp(activity, 12f),
                uiDp(activity, 4f),
                uiDp(activity, 10f),
                uiDp(activity, 4f));
        int glyph = 13;
        try {
            glyph = Integer.parseInt(opt[1]);
        } catch (Throwable ignored) {
        }
        // 3.292: dynamic CodeModuleHost
        // rows key into the persisted
        // registry (codemodule/<title>),
        // never colliding with catalog
        // Modules rows of the same title.
        String iconKey292 =
                "modulebool".equals(kind)
                        || "modulenav".equals(kind)
                        ? "codemodule/" + opt[0]
                        : cat + "/" + opt[0];
        row.addView(glyphView(activity, glyph,
                iconKey292),
                new LinearLayout.LayoutParams(
                        uiDp(activity, 24f),
                        uiDp(activity, 24f)));
        LinearLayout texts = new LinearLayout(
                activity);
        texts.setOrientation(
                LinearLayout.VERTICAL);
        texts.addView(listText(activity, opt[0],
                14f, uiColor("TEXT",
                        Color.WHITE)));
        // 3.307: module description/version
        // as subtitle of the one toggle row
        // (was a separate info row).
        if ("bool".equals(kind)
                && opt.length > 5
                && opt[5] != null
                && !opt[5].isEmpty()) {
            texts.addView(listText(activity,
                    opt[5], 11f,
                    uiColor("DIM",
                            0xFF999999)));
        }
        LinearLayout.LayoutParams tlp =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT,
                        1f);
        tlp.setMargins(uiDp(activity, 14f), 0,
                uiDp(activity, 8f), 0);
        row.addView(texts, tlp);
        if (isBool) {
            // 3.286: state in words next to the
            // switch, and the WHOLE row toggles
            // (before, only the small switch was
            // tappable; tapping the label/row did
            // nothing). The switch consumes its
            // own tap, so no double-toggle.
            final TextView state = listText(
                    activity,
                    boolStateText286(currentBool(
                            activity, opt,
                            prefs(activity))),
                    13f, uiColor("ACCENT",
                            0xFF35E0FF));
            state.setPadding(0, 0,
                    uiDp(activity, 8f), 0);
            row.addView(state);
            final Switch sw = new Switch(activity);
            sw.setChecked(currentBool(activity,
                    opt, prefs(activity)));
            final boolean[] syncing = {false};
            sw.setOnCheckedChangeListener(
                    (v, checked) -> {
                        if (syncing[0]) return;
                        // 3.286: stamp the choose
                        // debounce here too -- a
                        // pressure-enter choose
                        // <900ms after this tap
                        // toggled it straight back.
                        lastBoolChooseMs286 = System
                                .currentTimeMillis();
                        lastBoolChooseKey286 =
                                boolChooseKey292(
                                        cat, opt);
                        setBool(activity, opt,
                                checked,
                                cat + "/" + opt[0]);
                        syncBoolRows292(opt);
                        boolean actual =
                                currentBool(
                                        activity,
                                        opt,
                                        prefs(activity));
                        state.setText(
                                boolStateText286(
                                        actual));
                        // Setter refused (e.g.
                        // fingerprint prereqs):
                        // thumb back to actual.
                        if (actual != checked) {
                            syncing[0] = true;
                            sw.setChecked(actual);
                            syncing[0] = false;
                        }
                    });
            registerBoolRow292(row, opt, state,
                    sw, syncing, null);
            row.addView(sw);
            row.setClickable(true);
            row.setOnClickListener(v -> sw
                    .toggle());
            card.addView(row);
        } else if ("panel".equals(kind)) {
            row.addView(listText(activity, "›",
                    22f, uiColor("DIM",
                            0xFF999999)));
            card.addView(row);
            final LinearLayout box =
                    new LinearLayout(activity);
            box.setOrientation(
                    LinearLayout.VERTICAL);
            card.addView(box);
            row.setOnClickListener(v -> {
                if (box.getChildCount() == 0) {
                    showControl(activity, cat,
                            opt, box, true);
                } else {
                    box.removeAllViews();
                }
            });
        } else if ("int".equals(kind)
                || "choice".equals(kind)
                || "info".equals(kind)) {
            card.addView(row);
            LinearLayout box = new LinearLayout(
                    activity);
            box.setOrientation(
                    LinearLayout.VERTICAL);
            box.setPadding(uiDp(activity, 50f),
                    0, uiDp(activity, 12f),
                    uiDp(activity, 8f));
            // Reuse the real control; its label
            // duplicates the row, so drop it.
            showControl(activity, cat, opt, box, true);
            if (box.getChildCount() > 0
                    && !"info".equals(kind)) {
                box.removeViewAt(0);
            }
            card.addView(box);
        } else {
            row.addView(listText(activity, "›",
                    22f, uiColor("DIM",
                            0xFF999999)));
            row.setOnClickListener(v ->
                    runAction(activity, opt));
            card.addView(row);
        }
    }

    private static SharedPreferences prefs(
            Context activity) {
        // 3.286: always the application context,
        // the same road HomeScene280 reads
        // through, so write and read can never
        // resolve different prefs files via a
        // wrapped/themed/overlay host context.
        Context app = activity
                .getApplicationContext();
        if (app == null) app = activity;
        return app.getSharedPreferences(
                "control_prefs",
                Context.MODE_PRIVATE);
    }

    // 3.391 (Tim: Settings cutoff): inlinePanel
    // = Finder list/full roads, whose outer
    // ScrollView owns scrolling, so panels
    // render full wrap height with NO nested
    // ScrollView. Ring/overlay roads keep the
    // bounded 420dp scroll (no outer scroller).
    private static void showControl(
            final Context activity,
            final String cat, final String[] opt,
            LinearLayout box,
            final boolean inlinePanel391) {
        box.removeAllViews();
        // Reused overlay box: no stale toggle
        // listener from a previous bool option.
        box.setOnClickListener(null);
        final SharedPreferences prefs =
                prefs(activity);
        String kind = opt[2];
        TextView label = new TextView(activity);
        label.setText(opt[0]);
        label.setTextColor(Color.WHITE);
        label.setTextSize(16f);
        label.setGravity(Gravity.CENTER);
        // 3.391: inline panel row already
        // carries the label; duplicate pill
        // above the panel read as stray chrome.
        if (!(inlinePanel391
                && "panel".equals(kind))) {
            box.addView(label);
        }
        if ("bool".equals(kind)
                || "boolcall".equals(kind)
                || "filter".equals(kind)
                || "autoupdate".equals(kind)
                || "autoupdate_metered"
                        .equals(kind)
                || "overlayring".equals(kind)
                || "modulebool".equals(kind)) {
            // 3.286: state in the label, whole
            // control box tappable to toggle.
            // Before, tapping the label/box fell
            // through to the ring underneath and
            // choose() toggled a second time, so
            // OFF flipped straight back ON.
            label.setText(opt[0] + " — "
                    + boolStateText286(
                            currentBool(activity,
                                    opt, prefs)));
            final Switch sw = new Switch(activity);
            sw.setChecked(currentBool(activity,
                    opt, prefs));
            final boolean[] syncing = {false};
            sw.setOnCheckedChangeListener(
                    (v, checked) -> {
                        if (syncing[0]) return;
                        // 3.286: stamp the choose
                        // debounce here too -- a
                        // pressure-enter choose
                        // <900ms after this tap
                        // toggled it straight back.
                        lastBoolChooseMs286 = System
                                .currentTimeMillis();
                        lastBoolChooseKey286 =
                                boolChooseKey292(
                                        cat, opt);
                        setBool(activity, opt,
                                checked,
                                cat + "/" + opt[0]);
                        syncBoolRows292(opt);
                        boolean actual =
                                currentBool(
                                        activity,
                                        opt,
                                        prefs(activity));
                        label.setText(opt[0]
                                + " — "
                                + boolStateText286(
                                        actual));
                        if (actual != checked) {
                            syncing[0] = true;
                            sw.setChecked(actual);
                            syncing[0] = false;
                        }
                    });
            registerBoolRow292(box, opt, label,
                    sw, syncing, opt[0] + " \u2014 ");
            box.addView(sw, centered());
            if (opt.length > 5
                    && opt[5] != null
                    && !opt[5].isEmpty()) {
                box.addView(info(activity,
                        opt[5]), centered());
            }
            box.setClickable(true);
            box.setOnClickListener(v -> sw
                    .toggle());
        } else if ("int".equals(kind)) {
            final int min = Integer.parseInt(
                    opt[4]);
            final int max = Integer.parseInt(
                    opt[5]);
            final TextView val = new TextView(
                    activity);
            val.setTextColor(Color.WHITE);
            val.setGravity(Gravity.CENTER);
            // 3.286 stabilization: slider default
            // must equal the engine default (Tim's
            // 77deg / 158%), not the old 40/100 --
            // otherwise the slider showed a value
            // the ring was not using and the first
            // touch silently retuned tilt.
            // Pressure sensitivity (3.305): seed
            // from explicit legacy value / default
            // 100 via RingZoom, live readout of
            // the required in/out change.
            final boolean pressureSens305 =
                    RingZoom
                            .KEY_PRESSURE_SENSITIVITY_305
                            .equals(opt[3]);
            int cur = pressureSens305
                    ? RingZoom
                            .pressureSensitivityPct305(
                                    activity)
                    : prefs.getInt(opt[3],
                            intDefault289(opt[3],
                                    min));
            cur = Math.max(min,
                    Math.min(max, cur));
            val.setText(pressureSens305
                    ? pressureSensText305(
                            activity, cur)
                    : cur + (opt[3].endsWith("_pct")
                            ? "%" : ""));
            SeekBar bar = new SeekBar(activity);
            bar.setMax(max - min);
            bar.setProgress(cur - min);
            bar.setOnSeekBarChangeListener(
                    new SeekBar
                            .OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(
                                SeekBar b, int p,
                                boolean fromUser) {
                            int v = min + p;
                            val.setText(
                                    pressureSens305
                                            ? pressureSensText305(
                                                    activity,
                                                    v)
                                            : v + (opt[3]
                                                    .endsWith(
                                                            "_pct")
                                                    ? "%"
                                                    : ""));
                            if (fromUser) {
                                if (pressureSens305) {
                                    RingZoom
                                            .notePressureSensitivity305(
                                                    activity,
                                                    v);
                                } else {
                                    prefs.edit()
                                            .putInt(
                                                    opt[3],
                                                    v)
                                            .apply();
                                }
                            }
                        }

                        @Override
                        public void onStartTrackingTouch(
                                SeekBar b) {
                        }

                        @Override
                        public void onStopTrackingTouch(
                                SeekBar b) {
                        }
                    });
            box.addView(bar,
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams
                                    .MATCH_PARENT,
                            LinearLayout.LayoutParams
                                    .WRAP_CONTENT));
            box.addView(val);
        } else if ("panel".equals(kind)) {
            View panel = buildPanel(activity,
                    opt[3]);
            if (panel != null) {
                if (inlinePanel391) {
                    // 3.391: full height inline;
                    // Finder outer scroll reaches
                    // every row (Claim 5-digit
                    // button was clipped below
                    // the old nested 420dp box).
                    box.addView(panel,
                            new LinearLayout
                                    .LayoutParams(
                                    LinearLayout
                                        .LayoutParams
                                        .MATCH_PARENT,
                                    LinearLayout
                                        .LayoutParams
                                        .WRAP_CONTENT));
                } else {
                    ScrollView scroll =
                            new ScrollView(
                                    activity);
                    scroll.addView(panel);
                    float density = activity
                            .getResources()
                            .getDisplayMetrics()
                            .density;
                    box.addView(scroll,
                            new LinearLayout
                                    .LayoutParams(
                                    LinearLayout
                                            .LayoutParams
                                            .MATCH_PARENT,
                                    Math.round(420f
                                            * density)));
                }
            } else {
                // Panel failed: never a dead end
                // (3.227 Themes restore).
                box.addView(info(activity,
                        opt[0] + " panel could "
                        + "not load here."));
                if ("ThemesPanel".equals(opt[3])) {
                    Button open = new Button(
                            activity);
                    open.setText(
                            "Open Background & themes");
                    open.setOnClickListener(v ->
                            runAction(activity,
                                    nav("Background"
                                            + " & themes",
                                            8,
                                            "Background"
                                                    + "Activity")));
                    box.addView(open, centered());
                }
            }
        } else if ("choice".equals(kind)) {
            // 3.395 settings-dropdown-3.395:
            // multi-option items are one
            // dropdown selection box, not a
            // stack of buttons.
            String cur = prefs.getString(opt[3], "");
            java.util.List<String> values = new ArrayList<>();
            java.util.List<String> labels = new ArrayList<>();
            for (String pair : opt[4].split(",")) {
                String[] kv = pair.split("\\|", 2);
                if (kv.length < 2) continue;
                values.add(kv[0]);
                labels.add(kv[1]);
            }
            if (cur.isEmpty() && !values.isEmpty()) {
                cur = values.get(0);
            }
            Spinner spinner = new Spinner(activity);
            ArrayAdapter<String> adapter =
                    new ArrayAdapter<String>(activity,
                            android.R.layout.simple_spinner_item,
                            labels) {
                        @Override public View getView(int pos, View cv, ViewGroup parent) {
                            TextView tv = (TextView) super.getView(pos, cv, parent);
                            tv.setTextColor(Ui.TEXT);
                            tv.setBackgroundColor(Ui.SURFACE);
                            tv.setPadding(24, 18, 24, 18);
                            return tv;
                        }
                        @Override public View getDropDownView(int pos, View cv, ViewGroup parent) {
                            TextView tv = (TextView) super.getDropDownView(pos, cv, parent);
                            tv.setTextColor(Ui.TEXT);
                            tv.setBackgroundColor(Ui.SURFACE);
                            tv.setPadding(24, 18, 24, 18);
                            return tv;
                        }
                    };
            adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);
            int sel = Math.max(0, values.indexOf(cur));
            spinner.setSelection(sel, false);
            spinner.setBackground(Ui.roundedStroke(activity,
                    Ui.SURFACE, 8f, Ui.LINE));
            final boolean[] first = {true};
            spinner.setOnItemSelectedListener(
                    new AdapterView.OnItemSelectedListener() {
                        @Override public void onItemSelected(
                                AdapterView<?> parent, View view,
                                int pos, long id) {
                            if (first[0]) { first[0] = false; return; }
                            String value = values.get(pos);
                            prefs.edit().putString(opt[3], value).apply();
                            if (SmsGateway386.PREF_FORWARD.equals(opt[3])) {
                                SmsGateway386.sendConfig(activity);
                            }
                            Toast.makeText(activity,
                                    opt[0] + ": " + labels.get(pos),
                                    Toast.LENGTH_SHORT).show();
                        }
                        @Override public void onNothingSelected(
                                AdapterView<?> parent) {}
                    });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER;
            box.addView(spinner, lp);
        } else if ("info".equals(kind)) {
            box.addView(info(activity, opt[3]));
        } else {
            Button open = new Button(activity);
            open.setText(opt[0]);
            open.setOnClickListener(v ->
                    runAction(activity, opt));
            box.addView(open, centered());
        }
    }

    private static LinearLayout.LayoutParams
            centered() {
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT,
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        return lp;
    }

    private static TextView info(Context activity,
            String text) {
        TextView t = new TextView(activity);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private static boolean currentBool(
            Context activity, String[] opt,
            SharedPreferences prefs) {
        boolean def = "1".equals(opt[4]);
        // 3.292: holiday row state is read from
        // the scene's exact pref road, so the
        // row can never show a different value
        // than HomeScene280 draws with.
        if (opt.length > 3
                && HomeScene280.PREF_HOLIDAY_THEMES
                        .equals(opt[3])) {
            return HomeScene280
                    .holidayThemesEnabled(activity);
        }
        try {
            if ("boolcall".equals(opt[2])) {
                String getter = opt[3]
                        .split("\\|")[1];
                Object v = callStatic(activity,
                        getter, new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
                if (v instanceof Boolean) {
                    return (Boolean) v;
                }
            }
            if ("autoupdate".equals(opt[2])) {
                Object v = callStatic(activity,
                        "UpdateManager.autoUpdateOn",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
                if (v instanceof Boolean) {
                    return (Boolean) v;
                }
            }
            if ("autoupdate_metered"
                    .equals(opt[2])) {
                Object v = callStatic(activity,
                        "UpdateManager"
                                + ".autoUpdateMetered",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
                if (v instanceof Boolean) {
                    return (Boolean) v;
                }
            }
            if ("overlayring".equals(opt[2])) {
                Object v = callStatic(activity,
                        "OverlayRingService.switchOn",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
                if (v instanceof Boolean) {
                    return (Boolean) v;
                }
            }
        } catch (Throwable ignored) {
        }
        if ("modulebool".equals(opt[2])) {
            // 3.286: re-fetch the module entry so
            // state text/switch reflect the
            // module's current value, not the
            // catalog-captured initialValue.
            try {
                Object entry = moduleEntry(
                        activity, opt[0]);
                if (entry != null) {
                    return entry.getClass()
                            .getField(
                                    "initialValue")
                            .getBoolean(entry);
                }
            } catch (Throwable ignored) {
            }
            return def;
        }
        if (opt[3] != null && !opt[3].isEmpty()
                && !"boolcall".equals(opt[2])) {
            return prefs.getBoolean(opt[3], def);
        }
        return def;
    }

    private static void setBool(Context activity,
            String[] opt, boolean checked) {
        setBool(activity, opt, checked, "settings");
    }

    private static void setBool(Context activity,
            String[] opt, boolean checked,
            String source) {
        try {
            if ("boolcall".equals(opt[2])) {
                String setter = opt[3]
                        .split("\\|")[0];
                callStatic(activity, setter,
                        new Class<?>[]{
                                Context.class,
                                boolean.class},
                        new Object[]{activity,
                                checked});
                // 3.281: turning a suspend toggle
                // back ON is Tim explicitly
                // re-enabling auto-suspend; clear
                // the recovery opt-out.
                if (checked && setter.startsWith(
                        "PowerSuspension.setSuspendIn")) {
                    SuspendRecovery281
                            .noteExplicitToggle(
                                    activity, true);
                }
                return;
            }
            if ("filter".equals(opt[2])) {
                boolean cur = prefs(activity)
                        .getBoolean("filter_on",
                                false);
                if (checked != cur) {
                    // 3.286 stabilization: real
                    // signature is toggleFilter(
                    // Activity, Runnable) -- it
                    // needs the Activity for VPN
                    // consent. The old lookup asked
                    // for (Context, Runnable),
                    // threw NoSuchMethodException,
                    // and the Ad filter toggle did
                    // nothing in Finder and ring.
                    if (!(activity
                            instanceof Activity)) {
                        Toast.makeText(activity,
                                "Ad filter needs "
                                        + "the home "
                                        + "screen",
                                Toast.LENGTH_SHORT)
                                .show();
                        return;
                    }
                    Class<?> c = Class.forName(
                            "app.control.launcher"
                            + ".SettingsFilter"
                            + "Activity");
                    c.getMethod("toggleFilter",
                            Activity.class,
                            Runnable.class)
                            .invoke(null, activity,
                                    (Runnable) () -> {
                                    });
                }
                return;
            }
            if ("autoupdate".equals(opt[2])
                    || "autoupdate_metered"
                            .equals(opt[2])) {
                boolean on = "autoupdate"
                        .equals(opt[2]) ? checked
                        : boolStatic(activity,
                            "UpdateManager"
                                + ".autoUpdateOn");
                boolean metered =
                        "autoupdate_metered"
                                .equals(opt[2])
                                ? checked
                                : boolStatic(activity,
                                    "UpdateManager"
                                    + ".autoUpdate"
                                    + "Metered");
                Object freq = callStatic(
                        activity,
                        "UpdateManager"
                                + ".autoUpdateFreqHours",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
                int hours = freq instanceof Number
                        ? ((Number) freq)
                                .intValue() : 6;
                callStatic(activity,
                        "UpdateManager.setAutoUpdate",
                        new Class<?>[]{
                                Context.class,
                                boolean.class,
                                int.class,
                                boolean.class},
                        new Object[]{activity, on,
                                hours, metered});
                return;
            }
            if ("overlayring".equals(opt[2])) {
                prefs(activity).edit()
                        .putBoolean("overlay_ring_on",
                                checked)
                        .apply();
                try {
                    callStatic(activity,
                            "OverlayRingService"
                                    + ".reconcile",
                            new Class<?>[]{
                                    Context.class,
                                    Runnable.class},
                            new Object[]{activity,
                                    (Runnable) () -> {
                                    }});
                } catch (Throwable ignored) {
                    callStatic(activity,
                            "OverlayRingService"
                                    + ".reconcile",
                            new Class<?>[]{
                                    Context.class},
                            new Object[]{activity});
                }
                return;
            }
            if ("modulebool".equals(opt[2])) {
                Object entry = moduleEntry(
                        activity, opt[0]);
                Object listener = entry == null
                        ? null
                        : entry.getClass()
                                .getField(
                                        "switchListener")
                                .get(entry);
                if (listener == null) {
                    // 3.286: never flip silently.
                    Toast.makeText(activity,
                            opt[0] + ": module "
                                    + "switch "
                                    + "unavailable",
                            Toast.LENGTH_SHORT)
                            .show();
                    return;
                }
                try {
                    listener.getClass()
                            .getMethod("onChanged",
                                    boolean.class)
                            .invoke(listener,
                                    checked);
                } catch (IllegalAccessException
                        | NoSuchMethodException e) {
                    java.lang.reflect.Method m =
                            listener.getClass()
                            .getDeclaredMethod(
                                    "onChanged",
                                    boolean.class);
                    m.setAccessible(true);
                    m.invoke(listener, checked);
                }
                return;
            }
            // 3.289 modules: any row writing
            // a module pref (Modules group,
            // Holiday themes, Volume keys)
            // routes through the registry so
            // dependencies/cache/scene stay
            // in sync; single stored state.
            for (String[] m : Modules
                    .registry()) {
                if (m[4].equals(opt[3])) {
                    boolean ok = Modules
                            .setEnabled(activity,
                                    m[0], checked,
                                    source);
                    if (!ok) {
                        Toast.makeText(activity,
                                m[1] + " is needed "
                                        + "by an "
                                        + "enabled "
                                        + "module",
                                Toast.LENGTH_LONG)
                                .show();
                    }
                    boolean storedM = prefs(
                            activity)
                            .getBoolean(opt[3],
                                    !checked);
                    if (HomeScene280
                            .PREF_HOLIDAY_THEMES
                            .equals(opt[3])) {
                        Toast.makeText(activity,
                                "Holiday themes "
                                        + boolStateText286(
                                                storedM),
                                Toast.LENGTH_SHORT)
                                .show();
                    }
                    return;
                }
            }
            // 3.286: commit (not apply) + read
            // back, so the value Tim sees is the
            // value stored; holiday toggle also
            // invalidates the home scene at once
            // (its anim budget otherwise leaves a
            // static holiday drawn) and confirms
            // visibly.
            SharedPreferences p = prefs(activity);
            p.edit().putBoolean(opt[3], checked)
                    .commit();
            boolean stored = p.getBoolean(opt[3],
                    !checked);
            if (HomeScene280.PREF_HOLIDAY_THEMES
                    .equals(opt[3])) {
                HomeScene280
                        .noteHolidayThemesChanged(
                                activity, source);
                StartupGuard.breadcrumb(activity,
                        MARKER_286 + " holiday="
                                + boolStateText286(
                                        stored));
                Toast.makeText(activity,
                        "Holiday themes "
                                + boolStateText286(
                                        stored),
                        Toast.LENGTH_SHORT)
                        .show();
            }
            // 3.286 stabilization: plain-bool rows
            // whose original Settings road had a
            // side-effect must run it here too, or
            // the switch writes the pref and the
            // running service never changes.
            try {
                if ("mesh_share".equals(opt[3])
                        || "mesh_use"
                                .equals(opt[3])) {
                    // Mesh OFF must stop the AP
                    // (public password), ON start
                    // it -- panel road reconciles.
                    callStatic(activity,
                            "MeshInternet.reconcile",
                            new Class<?>[]{
                                    Context.class,
                                    boolean.class},
                            new Object[]{activity,
                                    true});
                } else if ("deep_view_on"
                        .equals(opt[3])) {
                    callStatic(activity,
                            "BridgeWatchdogService"
                                    + ".reconcile",
                            new Class<?>[]{
                                    Context.class},
                            new Object[]{activity});
                } else if ("recents_takeover"
                        .equals(opt[3]) && checked) {
                    Object en = callStatic(
                            activity,
                            "RecentsKeyService"
                                    + ".isEnabled",
                            new Class<?>[]{
                                    Context.class},
                            new Object[]{activity});
                    if (!Boolean.TRUE
                            .equals(en)) {
                        Toast.makeText(activity,
                                "Turn on Control "
                                        + "in "
                                        + "Accessibility "
                                        + "for the "
                                        + "Recents "
                                        + "button",
                                Toast.LENGTH_LONG)
                                .show();
                        start(activity, new Intent(
                                "android.settings"
                                + ".ACCESSIBILITY"
                                + "_SETTINGS"));
                    }
                }
            } catch (Throwable t) {
                Toast.makeText(activity,
                        opt[0] + ": " + t,
                        Toast.LENGTH_LONG).show();
            }
        } catch (Throwable t) {
            Toast.makeText(activity,
                    opt[0] + ": " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    private static boolean boolStatic(
            Context activity, String spec) {
        try {
            Object v = callStatic(activity, spec,
                    new Class<?>[]{Context.class},
                    new Object[]{activity});
            return v instanceof Boolean
                    && (Boolean) v;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object moduleEntry(
            Context activity, String title) {
        try {
            Class<?> host = Class.forName(
                    "app.control.launcher"
                            + ".CodeModuleHost");
            Object entries = host.getMethod(
                    "settingsEntries", Context.class)
                    .invoke(null, activity);
            if (entries instanceof List) {
                for (Object e : (List<?>) entries) {
                    if (title.equals(e.getClass()
                            .getField("title")
                            .get(e))) {
                        return e;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static View buildPanel(
            Context activity, String panelClass) {
        try {
            Class<?> c = Class.forName(
                    "app.control.launcher."
                            + panelClass);
            // (Activity, Runnable) panels first,
            // then (Activity), then
            // (ThemedActivity) -- Finder host is
            // a ThemedActivity.
            for (Constructor<?> ctor
                    : c.getDeclaredConstructors()) {
                Class<?>[] p =
                        ctor.getParameterTypes();
                try {
                    ctor.setAccessible(true);
                    if (p.length == 2
                            && p[0].isAssignableFrom(
                                    activity
                                            .getClass())
                            && p[1] == Runnable.class) {
                        return (View) ctor
                                .newInstance(activity,
                                        (Runnable) () -> {
                                        });
                    }
                    if (p.length == 1
                            && p[0].isAssignableFrom(
                                    activity
                                            .getClass())) {
                        return (View) ctor
                                .newInstance(activity);
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object callStatic(
            Context context, String spec,
            Class<?>[] types, Object[] args)
            throws Exception {
        int dot = spec.lastIndexOf('.');
        String cls = spec.substring(0, dot);
        String method = spec.substring(dot + 1);
        Class<?> c = Class.forName(
                "app.control.launcher." + cls);
        // 3.286 stabilization: getMethod only
        // finds public methods, so the Energy
        // management toggle (EnergyManager
        // .setEnabled/enabled are package-
        // private) silently failed in BOTH
        // Finder and ring Settings -- same
        // broken-toggle class as Holiday
        // themes. Declared + accessible reaches
        // every catalog target.
        Method m;
        try {
            m = c.getMethod(method, types);
        } catch (NoSuchMethodException e) {
            m = c.getDeclaredMethod(method,
                    types);
            m.setAccessible(true);
        }
        return m.invoke(null, args);
    }

    private static void runAction(
            Context activity, String[] opt) {
        String kind = opt[2];
        String arg = opt[3];
        try {
            if ("nav".equals(kind)) {
                Intent it = new Intent();
                it.setClassName(activity,
                        "app.control.launcher."
                                + arg);
                start(activity, it);
                return;
            }
            if ("modulenav".equals(kind)) {
                Object entry = moduleEntry(
                        activity, opt[0]);
                if (entry != null) {
                    Object tap = entry.getClass()
                            .getField("tapAction")
                            .get(entry);
                    if (tap instanceof Runnable) {
                        ((Runnable) tap).run();
                    }
                }
                return;
            }
            // call actions
            if (arg.startsWith(
                    "gotoModules307")) {
                // 3.307 navigation row: open
                // the Modules group where the
                // one canonical toggle lives.
                if (gotoModules307 != null) {
                    gotoModules307.run();
                } else {
                    Toast.makeText(activity,
                            "Module switches are "
                                    + "in Finder "
                                    + "Settings > "
                                    + "Modules",
                            Toast.LENGTH_LONG)
                            .show();
                }
            } else if (arg.startsWith(
                    "action:")) {
                start(activity, new Intent(
                        arg.substring(7)));
            } else if (arg.startsWith(
                    "appPicker:")) {
                String key = arg.substring(10);
                String title = "favorites"
                        .equals(key) ? "Favorites"
                        : "Muted apps";
                // 3.286 stabilization: real
                // signature intent(Activity,
                // String, String); the (Context,
                // ...) lookup threw, so Choose
                // favorites / Muted apps did
                // nothing in Finder and ring.
                if (!(activity
                        instanceof Activity)) {
                    Toast.makeText(activity,
                            "Open Control to "
                                    + "use this",
                            Toast.LENGTH_SHORT)
                            .show();
                    return;
                }
                Class<?> c = Class.forName(
                        "app.control.launcher"
                                + ".AppPickerActivity");
                Object it = c.getMethod("intent",
                        Activity.class, String.class,
                        String.class)
                        .invoke(null, activity, key,
                                title);
                start(activity, 
                        (Intent) it);
            } else if ("overlayPermission"
                    .equals(arg)) {
                Object it = callStatic(activity,
                        "OverlayRingService"
                                + ".overlaySettingsIntent",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
                start(activity, 
                        (Intent) it);
            } else if ("accessibility"
                    .equals(arg)) {
                start(activity, new Intent(
                        "android.settings"
                        + ".ACCESSIBILITY_SETTINGS"));
                Toast.makeText(activity,
                        "Turn on Control → App "
                        + "switch ring",
                        Toast.LENGTH_LONG).show();
            } else if ("homeRole".equals(arg)) {
                // HomeRole.request(Activity, int)
                Class<?> c = Class.forName(
                        "app.control.launcher"
                                + ".HomeRole");
                boolean done = false;
                for (Method m : c.getMethods()) {
                    if ("request".equals(
                            m.getName())
                            && m.getParameterTypes()
                                    .length == 2) {
                        if (activity
                                instanceof Activity) {
                            m.invoke(null,
                                    activity, 0);
                        }
                        done = true;
                        break;
                    }
                }
                if (!done) {
                    start(activity, 
                            new Intent(
                            "android.settings"
                            + ".HOME_SETTINGS"));
                }
            } else if ("finderFiles".equals(arg)) {
                if (activity instanceof Activity) {
                    FinderEmbed.selectTab(
                            (Activity) activity,
                            "Files");
                } else {
                    Intent fi = new Intent();
                    fi.setClassName(activity,
                            "app.control.launcher"
                                    + ".FileManager"
                                    + "Activity");
                    fi.putExtra("finder_embed",
                            "Files");
                    start(activity, fi);
                }
            } else if ("turnOffDeep".equals(arg)) {
                new AlertDialog.Builder(activity)
                        .setTitle("Turn off deep "
                                + "control?")
                        .setMessage("This asks "
                                + "Control's shell "
                                + "bridge to stop "
                                + "itself. Deep view "
                                + "and governed "
                                + "controls stop until "
                                + "you start the "
                                + "bridge again.")
                        .setNegativeButton("Cancel",
                                null)
                        .setPositiveButton(
                                "Turn off",
                                (d, w) -> new Thread(
                                        () -> {
                                    try {
                                        callStatic(
                                            activity,
                                            "BridgeControl"
                                            + ".stopBridge",
                                            new Class<?>[]{
                                                Context
                                                    .class,
                                                String
                                                    .class},
                                            new Object[]{
                                                activity,
                                                "ui"});
                                    } catch (Throwable
                                            ignored) {
                                    }
                                }).start())
                        .show();
            } else if ("startHelper".equals(arg)) {
                Toast.makeText(activity,
                        "Starting the privileged "
                        + "helper…",
                        Toast.LENGTH_SHORT).show();
                new Thread(() -> {
                    String msg = "Helper start "
                            + "failed";
                    try {
                        Class<?> bc = Class.forName(
                                "app.control.launcher"
                                + ".BridgeControl");
                        String origin = "ui";
                        try {
                            origin = String.valueOf(
                                    bc.getField(
                                            "ORIGIN_UI")
                                            .get(null));
                        } catch (Throwable ignored) {
                        }
                        Object result = bc.getMethod(
                                "startHelper",
                                Context.class,
                                String.class)
                                .invoke(null, activity,
                                        origin);
                        Object m = result.getClass()
                                .getField("message")
                                .get(result);
                        if (m != null) {
                            msg = String.valueOf(m);
                        }
                    } catch (Throwable t) {
                        msg = "Helper: " + t;
                    }
                    final String text = msg;
                    new android.os.Handler(
                                    android.os.Looper
                                            .getMainLooper())
                                    .post(() ->
                            Toast.makeText(activity,
                                    text,
                                    Toast.LENGTH_LONG)
                                    .show());
                }).start();
            } else if ("shizuku".equals(arg)) {
                Object granted = callStatic(
                        activity,
                        "ShizukuTransport"
                                + ".permissionGranted",
                        new Class<?>[0],
                        new Object[0]);
                if (!Boolean.TRUE.equals(
                        granted)) {
                    Object msg = callStatic(
                            activity,
                            "ShizukuTransport"
                                    + ".requestPermission",
                            new Class<?>[0],
                            new Object[0]);
                    Toast.makeText(activity,
                            String.valueOf(msg),
                            Toast.LENGTH_LONG)
                            .show();
                } else {
                    Toast.makeText(activity,
                            "Shizuku granted",
                            Toast.LENGTH_SHORT)
                            .show();
                }
            } else if ("pairNotify".equals(arg)) {
                Object msg = callStatic(activity,
                        "PairingNotifier.maybePrompt",
                        new Class<?>[]{
                                Context.class,
                                boolean.class},
                        new Object[]{activity,
                                true});
                Toast.makeText(activity,
                        String.valueOf(msg),
                        Toast.LENGTH_LONG).show();
            } else if ("checkUpdates"
                    .equals(arg)) {
                callStatic(activity,
                        "UpdateManager.onRowTap",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
            } else if ("autoUpdateFreq"
                    .equals(arg)) {
                Object freq = callStatic(activity,
                        "UpdateManager"
                                + ".autoUpdateFreqHours",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
                int cur = freq instanceof Number
                        ? ((Number) freq)
                                .intValue() : 6;
                int next = cur == 1 ? 6
                        : cur == 6 ? 24 : 1;
                callStatic(activity,
                        "UpdateManager.setAutoUpdate",
                        new Class<?>[]{
                                Context.class,
                                boolean.class,
                                int.class,
                                boolean.class},
                        new Object[]{activity,
                                boolStatic(activity,
                                    "UpdateManager"
                                    + ".autoUpdateOn"),
                                next,
                                boolStatic(activity,
                                    "UpdateManager"
                                    + ".autoUpdate"
                                    + "Metered")});
                Toast.makeText(activity,
                        "Every " + next
                        + (next == 1 ? " hour"
                                : " hours")
                        + " and on unlock",
                        Toast.LENGTH_SHORT).show();
            } else if ("dictionary".equals(arg)) {
                Class<?> c = Class.forName(
                        "app.control.launcher"
                                + ".DictStore");
                c.getMethod("checkNow",
                        Runnable.class)
                        .invoke(null,
                                (Runnable) () -> {
                                });
                Toast.makeText(activity,
                        "Checking dictionary…",
                        Toast.LENGTH_SHORT).show();
            } else if ("restartBridge"
                    .equals(arg)) {
                callStatic(activity,
                        "DeepViewActivity"
                                + ".openFloating",
                        new Class<?>[]{
                                Context.class},
                        new Object[]{activity});
            } else if ("unsuspendWorkPolicy"
                    .equals(arg)) {
                SuspendRecovery281.confirmAndRecover(
                        (Activity) activity);
            } else if ("displayLockOff311"
                    .equals(arg)) {
                String out = DisplayLockGuard311
                        .turnOffDisplayLock311(
                                activity);
                Toast.makeText(activity, out,
                        Toast.LENGTH_LONG).show();
            } else if ("displayLockDiag311"
                    .equals(arg)) {
                new AlertDialog.Builder(activity)
                        .setTitle("Display lock "
                                + "diagnostics")
                        .setMessage(
                                DisplayLockGuard311
                                        .diagnostics311(
                                                activity))
                        .setPositiveButton("OK",
                                null)
                        .show();
            } else if ("suspendedList289"
                    .equals(arg)) {
                SuspendRecovery281
                        .showSuspendedList289(
                                (Activity)
                                        activity);
            } else if ("homeMenu".equals(arg)
                    || "residentSetup"
                            .equals(arg)
                    || "suspensionDialog"
                            .equals(arg)) {
                showSpecialDialog(activity, arg);
            } else if ("honeypotStatus378"
                    .equals(arg)) {
                Toast.makeText(activity,
                        HoneypotMonitor378
                                .statusText(activity),
                        Toast.LENGTH_LONG).show();
            } else if ("locRefresh289"
                    .equals(arg)) {
                boolean ok = LocationPin287
                        .forceRefresh289(activity);
                Toast.makeText(activity,
                        ok ? "Refreshing map\u2026"
                                : Surfaces289
                                        .locationStatus289(
                                                activity),
                        Toast.LENGTH_LONG).show();
            } else if ("offlineDownload302"
                    .equals(arg)) {
                OfflineMap302.startManual(
                        activity);
            } else if ("offlineCap302"
                    .equals(arg)) {
                int mb = OfflineMap302
                        .cycleCapMb(activity);
                Toast.makeText(activity,
                        "Offline map cap: "
                                + mb + " MB "
                                + "(town pack "
                                + "estimate over "
                                + "cap offers "
                                + "raise-cap / "
                                + "smaller area)",
                        Toast.LENGTH_LONG)
                        .show();
            } else if ("offlineRadius302"
                    .equals(arg)) {
                int r = OfflineMap302
                        .cycleRadiusKm(activity);
                Toast.makeText(activity,
                        "Offline fallback "
                                + "radius: " + r
                                + " km (used when "
                                + "no town boundary "
                                + "found, or smaller-"
                                + "area choice; town "
                                + "pack download "
                                + "shows tile/MB "
                                + "estimate)",
                        Toast.LENGTH_LONG)
                        .show();
            } else if ("offlineStatus302"
                    .equals(arg)) {
                Toast.makeText(activity,
                        OfflineMap302
                                .statusText302(
                                        activity),
                        Toast.LENGTH_LONG)
                        .show();
            } else if ("offlineDelete302"
                    .equals(arg)) {
                new AlertDialog.Builder(
                        activity)
                        .setTitle("Delete "
                                + "downloaded "
                                + "map?")
                        .setMessage(OfflineMap302
                                .statusText302(
                                        activity))
                        .setPositiveButton(
                                "Delete",
                                (d, w) -> {
                                    long freed =
                                            OfflineMap302
                                                    .deleteArea(
                                                            activity);
                                    Toast.makeText(
                                            activity,
                                            String.format(
                                                    java.util.Locale.US,
                                                    "Deleted "
                                                            + "offline "
                                                            + "map, "
                                                            + "freed "
                                                            + "%.1f MB",
                                                    freed
                                                            / (1024.0
                                                                    * 1024.0)),
                                            Toast.LENGTH_LONG)
                                            .show();
                                })
                        .setNegativeButton(
                                "Cancel", null)
                        .show();
            } else if ("pressureCalInfo305"
                    .equals(arg)) {
                new AlertDialog.Builder(activity)
                        .setTitle("Pressure "
                                + "calibration")
                        .setMessage(RingZoom
                                .calibrationReadout305(
                                        activity,
                                        Float.NaN)
                                + "\n\nGround = 0%, "
                                + "head = 100%, five "
                                + "20% bands. Entering "
                                + "a submenu sets "
                                + "position +20%, "
                                + "exiting -20%.")
                        .setPositiveButton(
                                "Calibrate",
                                (d, w) -> runAction(
                                        activity,
                                        nav("Calibrate "
                                                        + "pressure",
                                                5,
                                                "Calibration"
                                                        + "Activity")))
                        .setNegativeButton(
                                "Close", null)
                        .show();
            } else if ("cameraDiagnostics308"
                    .equals(arg)) {
                // Snapshot text only; async
                // refresh, dialog instant.
                new AlertDialog.Builder(activity)
                        .setTitle("Camera "
                                + "diagnostics")
                        .setMessage(CameraModule313
                                .diagnostics(
                                        activity))
                        .setNeutralButton(
                                "Copy",
                                (d, w) -> CameraModule313
                                        .copyDiagnostics(
                                                activity))
                        .setNegativeButton(
                                "Reset camera",
                                (d, w) -> CameraModule313
                                        .resetCamera(
                                                activity,
                                                null))
                        .setPositiveButton(
                                "Close", null)
                        .show();
            } else if ("mapTint302"
                    .equals(arg)) {
                int lvl = LocationPin287
                        .cycleTintLevel302(
                                activity);
                Toast.makeText(activity,
                        "Street map tint: "
                                + LocationPin287
                                        .TINT_NAMES_302[lvl]
                                + " (satellite "
                                + "stays natural)",
                        Toast.LENGTH_LONG)
                        .show();
            } else if ("mapMode305"
                    .equals(arg)) {
                int mode = LocationPin287
                        .cycleMapMode305(
                                activity);
                LocationPin287
                        .forceRefresh289(
                                activity);
                Toast.makeText(activity,
                        "Map mode: "
                                + LocationPin287
                                        .modeName305(
                                                mode)
                                + " (Auto = street"
                                + " below z14,"
                                + " satellite z14+;"
                                + " Hybrid ="
                                + " satellite +"
                                + " labels)",
                        Toast.LENGTH_LONG)
                        .show();
            } else if ("locPermission289"
                    .equals(arg)) {
                Toast.makeText(activity,
                        Surfaces289
                                .locationStatus289(
                                        activity),
                        Toast.LENGTH_LONG).show();
                Surfaces289.openAppSettings(
                        activity);
            } else if ("a11ySettings289"
                    .equals(arg)) {
                Surfaces289
                        .openAccessibilitySettings(
                                activity);
            } else if ("appSettings289"
                    .equals(arg)) {
                Surfaces289.openAppSettings(
                        activity);
            } else if ("exportSettings289"
                    .equals(arg)) {
                Surfaces289.exportSettings(
                        activity);
            } else if ("importSettings289"
                    .equals(arg)
                    && activity
                            instanceof Activity) {
                Surfaces289.importSettings(
                        (Activity) activity);
            } else if ("resetSettings289"
                    .equals(arg)
                    && activity
                            instanceof Activity) {
                Surfaces289.resetSettings(
                        (Activity) activity);
            } else if ("version289"
                    .equals(arg)) {
                Toast.makeText(activity,
                        Surfaces289
                                .versionText289(
                                        activity),
                        Toast.LENGTH_LONG).show();
            } else if ("credits325"
                    .equals(arg)
                    && activity
                            instanceof Activity) {
                PersonalIcons325.showCredits(
                        (Activity) activity);
            } else if ("mapCredits317"
                    .equals(arg)) {
                new AlertDialog.Builder(
                        activity)
                        .setTitle(
                                "Map credits")
                        .setMessage(
                                LocationPin287
                                        .mapCredits317())
                        .setPositiveButton(
                                "Close", null)
                        .show();
            } else if ("rescue289"
                    .equals(arg)) {
                Surfaces289.openRescue289(
                        activity);
            } else if (arg.contains(".")) {
                // Class.method(Context) or
                // Class.method(Activity)
                try {
                    callStatic(activity, arg,
                            new Class<?>[]{
                                    Context.class},
                            new Object[]{activity});
                } catch (NoSuchMethodException e) {
                    callStatic(activity, arg,
                            new Class<?>[]{
                                    Activity.class},
                            new Object[]{activity});
                }
            }
            StartupGuard.breadcrumb(activity,
                    "settings-ring-3.214 action "
                            + opt[0]);
        } catch (Throwable t) {
            Toast.makeText(activity,
                    opt[0] + ": " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    private static void showSpecialDialog(
            Context activity, String arg) {
        if (!(activity instanceof Activity)) {
            Toast.makeText(activity,
                    "Open Control to use this",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if ("suspensionDialog".equals(arg)) {
            new AlertDialog.Builder(activity)
                    .setTitle("Suspend background "
                            + "apps")
                    .setItems(new String[]{
                            "Unsuspend apps / clear "
                                    + "work policy",
                            "Suspend now (test)",
                            "Resume all"},
                            (d, w) -> {
                                try {
                                    if (w == 0) {
                                        SuspendRecovery281
                                                .confirmAndRecover(
                                                        (Activity) activity);
                                        return;
                                    }
                                    if (w == 1 && !Modules
                                            .isEnabled(
                                                    activity,
                                                    Modules
                                                            .APP_SUSPENSION)) {
                                        Toast.makeText(
                                                activity,
                                                "App "
                                                + "suspension "
                                                + "module is "
                                                + "OFF "
                                                + "(Finder "
                                                + "Settings "
                                                + "> Modules). "
                                                + "Nothing "
                                                + "suspended.",
                                                Toast
                                                        .LENGTH_LONG)
                                                .show();
                                        return;
                                    }
                                    callStatic(activity,
                                            "PowerSuspension"
                                            + (w == 1
                                                ? ".suspendNow"
                                                : ".resumeAll"),
                                            new Class<?>[]{
                                                Context
                                                    .class},
                                            new Object[]{
                                                activity});
                                } catch (Throwable t) {
                                    Toast.makeText(
                                            activity,
                                            "" + t,
                                            Toast.LENGTH_LONG)
                                            .show();
                                }
                            })
                    .setNegativeButton("Close",
                            null)
                    .show();
        } else if ("residentSetup".equals(arg)) {
            new AlertDialog.Builder(activity)
                    .setTitle("Memory resident")
                    .setItems(new String[]{
                            "Battery optimization "
                            + "exemption…",
                            "Samsung sleeping apps…",
                            "App battery usage…"},
                            (d, w) -> {
                                try {
                                    if (w == 0) {
                                        activity
                                            .startActivity(
                                            new Intent(
                                            "android.settings"
                                            + ".REQUEST_IGNORE"
                                            + "_BATTERY"
                                            + "_OPTIMIZATIONS",
                                            Uri.parse(
                                            "package:"
                                            + activity
                                                .getPackageName())));
                                    } else if (w == 1) {
                                        activity
                                            .startActivity(
                                            new Intent()
                                            .setComponent(
                                            new android
                                                .content
                                                .ComponentName(
                                                "com.samsung"
                                                + ".android.lool",
                                                "com.samsung"
                                                + ".android.sm"
                                                + ".battery.ui"
                                                + ".Battery"
                                                + "Activity")));
                                    } else {
                                        activity
                                            .startActivity(
                                            new Intent(
                                            "android.settings"
                                            + ".APPLICATION"
                                            + "_DETAILS"
                                            + "_SETTINGS",
                                            Uri.parse(
                                            "package:"
                                            + activity
                                                .getPackageName())));
                                    }
                                } catch (Throwable t) {
                                    Toast.makeText(
                                            activity,
                                            "" + t,
                                            Toast.LENGTH_LONG)
                                            .show();
                                }
                            })
                    .show();
        } else {
            // Home button menu: assistant role.
            new AlertDialog.Builder(activity)
                    .setTitle("Home button menu")
                    .setMessage("Make Control "
                            + "the assistant to use "
                            + "the home-button menu.")
                    .setPositiveButton(
                            "Make Control assistant",
                            (d, w) -> {
                                try {
                                    activity
                                        .startActivity(
                                        new Intent(
                                        "android.settings"
                                        + ".MANAGE_DEFAULT"
                                        + "_APPS_SETTINGS"));
                                } catch (Throwable t) {
                                    Toast.makeText(
                                            activity,
                                            "" + t,
                                            Toast.LENGTH_LONG)
                                            .show();
                                }
                            })
                    .setNegativeButton("Cancel",
                            null)
                    .show();
        }
    }


    // ---- Ring form (3.215, Tim) ----

    /** Every SettingsActivity hub category. */
    public static String[] categories() {
        return new String[]{"Home screen",
                "Themes", "Setup", "Connections",
                "Notifications", "Ad filter",
                "Walkie-talkie", "Chat & identity",
                "Messages", "SMS remote control",
                "Notification commands",
                "Deep view", "Device admin",
                "ROM management", "Radio",
                "Default home app", "Browser",
                "Share an app", "Downloads",
                "Modules", "Power saver",
                "Developer options", "Security",
                "About"};
    }

    private static void start(Context context,
            Intent intent) {
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent
                    .FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }

    private static Object glyphItem(String label,
            int glyph, String detail) {
        try {
            Class<?> item = Class.forName(
                    "app.control.launcher"
                            + ".RingItems$Item");
            Object it = item.getMethod("glyph",
                    String.class, int.class,
                    Class.forName(
                            "app.control.launcher"
                                    + ".RingItems"
                                    + "$Action"))
                    .invoke(null, label, glyph,
                            null);
            if (detail != null) {
                item.getField("detail").set(it,
                        detail);
            }
            return it;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Categories ring items: main-ring Settings
     * submenu (itemsFor(6)), also the preloaded
     * outer ring around the Settings icon.
     */
    public static List<Object> categoryItems() {
        // 3.289: settings submenu removed
        // (Tim). Outer mini-ring preview is
        // the single Settings glyph; the
        // catalog itself lives in Finder
        // Settings (buildListWindow groups).
        List<Object> out = new ArrayList<>();
        Object it = glyphItem("Settings", 6,
                "Finder Settings");
        if (it != null) out.add(it);
        return out;
    }

    /** One category's submenu ring items. */
    public static List<Object> optionItems(
            Context context, String cat) {
        List<Object> out = new ArrayList<>();
        for (String[] opt
                : optionsFor(context, cat)) {
            int glyph = 13;
            try {
                glyph = Integer.parseInt(opt[1]);
            } catch (Throwable ignored) {
            }
            // 3.286: bool options show their
            // ON/OFF state as the ring detail, so
            // the submenu itself says whether
            // Holiday themes is off.
            String detail = cat;
            if (context != null
                    && isBoolKind(opt[2])) {
                try {
                    detail = boolStateText286(
                            currentBool(context,
                                    opt,
                                    prefs(context)));
                } catch (Throwable ignored) {
                }
            }
            Object it = glyphItem(opt[0], glyph,
                    detail);
            if (it != null) out.add(it);
        }
        return out;
    }

    private static int intFieldOf(Object o,
            String name, int def) {
        try {
            java.lang.reflect.Field f = o
                    .getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(o);
        } catch (Throwable t) {
            return def;
        }
    }

    private static boolean boolFieldOf(Object o,
            String name, boolean def) {
        try {
            java.lang.reflect.Field f = o
                    .getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            return f.getBoolean(o);
        } catch (Throwable t) {
            return def;
        }
    }

    private static void setFieldOf(Object o,
            String name, Object value) {
        try {
            java.lang.reflect.Field f = o
                    .getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            f.set(o, value);
        } catch (Throwable ignored) {
        }
    }

    private static Context hostContext(View ring) {
        try {
            if (ring.getParent() instanceof View) {
                return ((View) ring.getParent())
                        .getContext();
            }
        } catch (Throwable ignored) {
        }
        return ring.getContext();
    }

    /**
     * Open the ring form (SettingsActivity
     * .openFloating road: dock strip, leaf
     * settings intent). Ring attached -> show
     * categories submenu ring. No ring host
     * (e.g. inside Finder) -> Finder Settings
     * pane form, the separate contained form.
     */
    private static volatile long
            pendingOpenRingAt286;
    private static volatile boolean
            consumingOpenRing286;

    public static void openRing(Context context) {
        // 3.289 (Tim): settings submenu
        // removed; every Settings road
        // (ring item, dock, leaf intent,
        // SettingsActivity) opens Finder
        // Settings as its own Recent entry.
        Surfaces289.openSettings(context);
        StartupGuard.breadcrumb(context,
                MARKER_289 + " openRing->Finder");
    }

    /** MainActivity.onResume hook: pending
     *  settings-ring opens are retired in
     *  3.289 (Settings is a Finder surface
     *  task now); kept as a no-op so the
     *  smali hook stays valid. */
    public static void consumePendingOpenRing286(
            final Activity activity) {
        pendingOpenRingAt286 = 0;
    }

    /**
     * Hook: CircleMenuView.choose(I) entry.
     * Parent 6 = Settings categories ring;
     * optionsParent >= 0 = inside a category
     * submenu ring. Returns true when handled
     * (never falls through to a leaf intent /
     * Settings window).
     */
    public static boolean ringChoose(View ring,
            int index) {
        try {
            int parent289 = intFieldOf(ring,
                    "parent", -1);
            if (parent289 < 0) {
                // 3.289 main ring surfaces:
                // display 7 Settings, 9 Files,
                // 10 Messages open their own
                // Recent-entry tasks; no
                // settings submenu ring.
                boolean locOn289 = Modules
                        .locationOnCached();
                boolean camOn294 = Modules
                        .cameraOnCached();
                int settingsIdx = Modules
                        .internalToDisplay294(6,
                                locOn289,
                                camOn294);
                int filesIdx = Modules
                        .internalToDisplay294(8,
                                locOn289,
                                camOn294);
                int messagesIdx = Modules
                        .internalToDisplay294(9,
                                locOn289,
                                camOn294);
                if (index == settingsIdx
                        || index == filesIdx
                        || index == messagesIdx) {
                    Context host289 =
                            hostContext(ring);
                    // 3.290: host close so search
                    // bar/overlay closes with ring.
                    RingZoom.closeRingHost290(ring);
                    if (index == settingsIdx) {
                        Surfaces289.openSettings(
                                host289);
                    } else if (index
                            == messagesIdx) {
                        Surfaces289.openMessages(
                                host289);
                    } else {
                        Surfaces289
                                .openFinderFiles(
                                        host289);
                    }
                    return true;
                }
                return false;
            }
            if (parent289 == 6) {
                // Legacy settings ring state
                // (stale restore): submenu is
                // gone, go Finder Settings.
                Context host289 =
                        hostContext(ring);
                RingZoom.closeRingHost290(ring);
                Surfaces289.openSettings(host289);
                return true;
            }
            if (parent289 != 6) {
                return false;
            }
            String[] cats = categories();
            int optionsParent = intFieldOf(ring,
                    "optionsParent", -1);
            Context host = hostContext(ring);
            if (optionsParent < 0) {
                if (index < 0
                        || index >= cats.length) {
                    return true;
                }
                // Enter category submenu ring,
                // like other ring submenus:
                // depth level + spin stack so
                // back lands on this category.
                RingZoom.onOpenSubmenu(ring);
                setFieldOf(ring, "optionsParent",
                        index);
                setFieldOf(ring, "items",
                        optionItems(host,
                                cats[index]));
                setFieldOf(ring, "customTitle",
                        cats[index]);
                setFieldOf(ring, "itemsLoading",
                        false);
                resetSpin(ring);
                rebuildIndex(ring);
                ring.invalidate();
                showOverlay(ring, index, 0);
                StartupGuard.breadcrumb(host,
                        "settings-ring-3.215 cat="
                                + cats[index]);
                return true;
            }
            if (optionsParent >= cats.length) {
                return true;
            }
            String cat = cats[optionsParent];
            String[][] opts = optionsFor(host,
                    cat);
            if (index < 0 || index >= opts.length) {
                return true;
            }
            String[] opt = opts[index];
            String kind = opt[2];
            if (isBoolKind(kind)) {
                // 3.286: one gesture can arrive by
                // two choose roads (tap fall-
                // through + pressure enter); a
                // repeat choose of the same bool
                // inside 900ms must not toggle it
                // straight back.
                String key = boolChooseKey292(
                        cat, opt);
                long now = System
                        .currentTimeMillis();
                if (boolChooseDebounced286(
                        lastBoolChooseMs286, now,
                        key.equals(
                                lastBoolChooseKey286))) {
                    showOverlay(ring,
                            optionsParent, index);
                    return true;
                }
                lastBoolChooseMs286 = now;
                lastBoolChooseKey286 = key;
                boolean cur = currentBool(host,
                        opt, prefs(host));
                setBool(host, opt, !cur,
                        cat + "/" + opt[0]);
                syncBoolRows292(opt);
                // Refresh ON/OFF detail in ring.
                setFieldOf(ring, "items",
                        optionItems(host, cat));
                ring.invalidate();
                showOverlay(ring, optionsParent,
                        index);
            } else if ("nav".equals(kind)
                    || "call".equals(kind)
                    || "modulenav".equals(kind)) {
                runAction(host, opt);
            } else {
                // panel / int / choice / info:
                // control centered at bottom.
                showOverlay(ring, optionsParent,
                        index);
            }
            return true;
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(
                        ring.getContext(),
                        "settings-ring-3.215 FAILED "
                                + t);
                // 3.286: never eat the tap
                // silently.
                Toast.makeText(ring.getContext(),
                        "Settings change failed: "
                                + t,
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
            return true;
        }
    }

    static boolean isBoolKind(String kind) {
        return "bool".equals(kind)
                || "boolcall".equals(kind)
                || "filter".equals(kind)
                || "autoupdate".equals(kind)
                || "autoupdate_metered"
                        .equals(kind)
                || "overlayring".equals(kind)
                || "modulebool".equals(kind);
    }

    private static void resetSpin(View ring) {
        try {
            java.lang.reflect.Field f = ring
                    .getClass()
                    .getDeclaredField("spin");
            f.setAccessible(true);
            Object spin = f.get(ring);
            java.lang.reflect.Method m = spin
                    .getClass().getDeclaredMethod(
                            "setOffset",
                            double.class);
            m.setAccessible(true);
            m.invoke(spin, 0.0);
        } catch (Throwable ignored) {
        }
    }

    private static void rebuildIndex(View ring) {
        try {
            java.lang.reflect.Method m = ring
                    .getClass().getDeclaredMethod(
                            "rebuildLetterIndex");
            m.setAccessible(true);
            m.invoke(ring);
        } catch (Throwable ignored) {
        }
    }

    private static final class Overlay {
        LinearLayout box;
        int cat = -1;
        int opt = -1;
        boolean pending;
        Runnable syncTask;
    }

    private static final WeakHashMap<View,
            Overlay> OVERLAYS =
            new WeakHashMap<>();

    /**
     * Selected option's control, centered at
     * the bottom of the ring host.
     */
    private static void showOverlay(View ring,
            int catIndex, int optIndex) {
        try {
            if (!(ring.getParent()
                    instanceof ViewGroup)) {
                return;
            }
            ViewGroup host = (ViewGroup)
                    ring.getParent();
            Overlay ov = OVERLAYS.get(ring);
            if (ov == null) {
                ov = new Overlay();
                OVERLAYS.put(ring, ov);
            }
            if (ov.box == null
                    || ov.box.getParent()
                            != host) {
                if (ov.box != null
                        && ov.box.getParent()
                                instanceof ViewGroup) {
                    ((ViewGroup) ov.box
                            .getParent())
                            .removeView(ov.box);
                }
                Context ctx = hostContext(ring);
                ov.box = new LinearLayout(ctx);
                ov.box.setOrientation(
                        LinearLayout.VERTICAL);
                ov.box.setGravity(Gravity.CENTER);
                ov.box.setBackgroundColor(
                        Color.BLACK);
                ov.box.setPadding(24, 8, 24, 16);
                // 3.286: consume touches on the
                // control box -- before, taps on
                // the label/box fell through to
                // the ring underneath and choose()
                // toggled the bool a second time.
                ov.box.setClickable(true);
                FrameLayout.LayoutParams lp =
                        new FrameLayout
                                .LayoutParams(
                                FrameLayout
                                        .LayoutParams
                                        .MATCH_PARENT,
                                FrameLayout
                                        .LayoutParams
                                        .WRAP_CONTENT);
                lp.gravity = Gravity.BOTTOM
                        | Gravity.CENTER_HORIZONTAL;
                // Sit clear above the search bar
                // at the very bottom, so the
                // switch is visible and tappable
                // instead of under/behind it.
                lp.bottomMargin = uiDp(ctx, 72f);
                host.addView(ov.box, lp);
                ov.cat = -1;
                ov.opt = -1;
            }
            String cat = categories()[catIndex];
            String[][] opts = optionsFor(
                    hostContext(ring), cat);
            int opt = Math.max(0, Math.min(
                    opts.length - 1, optIndex));
            showControl(hostContext(ring), cat,
                    opts[opt], ov.box, false);
            ov.cat = catIndex;
            ov.opt = opt;
            ov.box.setVisibility(View.VISIBLE);
            ov.box.bringToFront();
        } catch (Throwable ignored) {
        }
    }

    public static void removeOverlay(View ring) {
        try {
            Overlay ov = OVERLAYS.remove(ring);
            if (ov != null && ov.syncTask != null
                    && ring != null) {
                // Cancel a draw-scheduled sync so
                // it cannot re-add the overlay
                // after the ring has closed.
                ring.removeCallbacks(ov.syncTask);
                ov.syncTask = null;
                ov.pending = false;
            }
            if (ov != null && ov.box != null
                    && ov.box.getParent()
                            instanceof ViewGroup) {
                ((ViewGroup) ov.box.getParent())
                        .removeView(ov.box);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Hook: ring draw. In a category submenu
     * ring the front option's control stays
     * centered at the bottom (updates as the
     * ring rotates); anywhere else the overlay
     * is removed.
     *
     * 3.219 crash fix: this runs inside
     * CircleMenuView.onDraw, i.e. during
     * ViewGroup.dispatchDraw. Mutating the
     * hierarchy there (host.addView /
     * removeView / box.removeAllViews /
     * bringToFront in showOverlay) shifts the
     * parent's child array mid-iteration and
     * leaves a null child slot, which then
     * NPEs on mViewFlags in dispatchDraw
     * (Tim, 2026-12-20 18:11 MST). So draw
     * only schedules a coalesced post; the
     * posted sync re-reads ring state when it
     * runs, outside draw.
     */
    public static void noteDrawRing(
            final View ring) {
        try {
            if (ring == null) return;
            Overlay ov = OVERLAYS.get(ring);
            if (ov == null) {
                ov = new Overlay();
                OVERLAYS.put(ring, ov);
            }
            if (ov.pending) return;
            ov.pending = true;
            final Overlay pendingOv = ov;
            pendingOv.syncTask = () -> {
                pendingOv.pending = false;
                pendingOv.syncTask = null;
                syncOverlay(ring);
            };
            boolean posted = ring.post(
                    pendingOv.syncTask);
            if (!posted) {
                pendingOv.pending = false;
                pendingOv.syncTask = null;
            }
        } catch (Throwable ignored) {
        }
    }

    /** Overlay sync, never called from draw. */
    private static void syncOverlay(View ring) {
        try {
            boolean inOptions = ring != null
                    && boolFieldOf(ring, "open",
                            false)
                    && intFieldOf(ring, "parent",
                            -1) == 6
                    && intFieldOf(ring,
                            "optionsParent", -1)
                            >= 0;
            if (!inOptions) {
                Overlay existing = ring == null
                        ? null
                        : OVERLAYS.get(ring);
                if (existing != null
                        && existing.box != null) {
                    removeOverlay(ring);
                }
                return;
            }
            int cat = intFieldOf(ring,
                    "optionsParent", -1);
            int front = -1;
            try {
                java.lang.reflect.Method m = ring
                        .getClass()
                        .getDeclaredMethod(
                                "frontIndex");
                m.setAccessible(true);
                Object r = m.invoke(ring);
                if (r instanceof Number) {
                    front = ((Number) r)
                            .intValue();
                }
            } catch (Throwable ignored) {
            }
            Overlay ov = OVERLAYS.get(ring);
            if (front >= 0 && (ov == null
                    || ov.box == null
                    || ov.cat != cat
                    || ov.opt != front)) {
                showOverlay(ring, cat, front);
            }
        } catch (Throwable ignored) {
        }
    }

    static final class RingView extends View {
        interface Listener {
            void onSelect(String cat,
                          String[] opt);
        }

        private final Activity activity;
        private final String[] categories;
        private final Listener listener;
        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        int catIndex;
        int optIndex;

        RingView(Activity activity,
                String[] categories,
                Listener listener) {
            super(activity);
            this.activity = activity;
            this.categories = categories;
            this.listener = listener;
            setBackgroundColor(Color.BLACK);
        }

        void select(int cat, int opt) {
            catIndex = Math.max(0, Math.min(
                    categories.length - 1, cat));
            String[][] opts = optionsFor(
                    activity,
                    categories[catIndex]);
            optIndex = Math.max(0, Math.min(
                    opts.length - 1, opt));
            listener.onSelect(
                    categories[catIndex],
                    opts[optIndex]);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float outerR = Math.min(cx, cy)
                    * 0.86f;
            float innerR = outerR * 0.55f;
            // Category icons around circle.
            for (int i = 0;
                    i < categories.length; i++) {
                double a = -Math.PI / 2
                        + i * 2 * Math.PI
                                / categories.length;
                float x = cx + (float) (outerR
                        * Math.cos(a));
                float y = cy + (float) (outerR
                        * Math.sin(a));
                boolean sel = i == catIndex;
                float r = sel ? 30f : 21f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.BLACK);
                paint.setAlpha(sel ? 255 : 150);
                canvas.drawCircle(x, y, r, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sel ? 3f
                        : 1.5f);
                paint.setColor(RingZoom
                        .spectrumColor(i,
                                categories.length));
                paint.setAlpha(sel ? 255 : 150);
                canvas.drawCircle(x, y, r, paint);
                paint.setStrokeWidth(2.2f);
                RingZoom.drawPageGlyph(canvas,
                        CATEGORY_GLYPHS[Math.min(i,
                                CATEGORY_GLYPHS
                                        .length - 1)],
                        x, y, r * 1.25f, paint, i,
                        categories.length);
                // Category name under icon so
                // Themes (and every category)
                // is findable by name, not
                // glyph alone (3.227).
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setAlpha(sel ? 255 : 170);
                paint.setTextSize(sel ? 26f : 20f);
                paint.setTextAlign(
                        Paint.Align.CENTER);
                canvas.drawText(categories[i],
                        x, y + r + 24f, paint);
            }
            // Option ring: ALL options of the
            // selected category.
            String[][] opts = optionsFor(
                    activity,
                    categories[catIndex]);
            for (int i = 0; i < opts.length; i++) {
                double a = -Math.PI / 2
                        + i * 2 * Math.PI
                                / opts.length;
                float x = cx + (float) (innerR
                        * Math.cos(a));
                float y = cy + (float) (innerR
                        * Math.sin(a));
                boolean sel = i == optIndex;
                float r = sel ? 34f : 24f;
                if (opts.length > 10) {
                    r = sel ? 28f : 19f;
                }
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.BLACK);
                paint.setAlpha(sel ? 255 : 170);
                canvas.drawCircle(x, y, r, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(sel ? 3.5f
                        : 1.8f);
                paint.setColor(RingZoom
                        .spectrumColor(i,
                                opts.length));
                paint.setAlpha(sel ? 255 : 170);
                canvas.drawCircle(x, y, r, paint);
                paint.setStrokeWidth(2.6f);
                int glyph = 13;
                try {
                    glyph = Integer.parseInt(
                            opts[i][1]);
                } catch (Throwable ignored) {
                }
                RingZoom.drawPageGlyph(canvas,
                        glyph, x, y, r * 1.25f,
                        paint, i, opts.length);
            }
            paint.setAlpha(255);
        }

        @Override
        public boolean onTouchEvent(
                MotionEvent e) {
            if (e.getAction()
                    != MotionEvent.ACTION_DOWN) {
                return true;
            }
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float outerR = Math.min(cx, cy)
                    * 0.86f;
            float innerR = outerR * 0.55f;
            float dx = e.getX() - cx;
            float dy = e.getY() - cy;
            double dist = Math.hypot(dx, dy);
            double ang = Math.atan2(dy, dx)
                    + Math.PI / 2;
            if (ang < 0) ang += 2 * Math.PI;
            if (Math.abs(dist - outerR)
                    < Math.abs(dist - innerR)) {
                int i = (int) Math.round(ang
                        / (2 * Math.PI)
                                * categories.length)
                        % categories.length;
                select(i, 0);
            } else {
                String[][] opts = optionsFor(
                        activity,
                        categories[catIndex]);
                int i = (int) Math.round(ang
                        / (2 * Math.PI)
                                * opts.length)
                        % opts.length;
                select(catIndex, i);
            }
            return true;
        }
    }
}
