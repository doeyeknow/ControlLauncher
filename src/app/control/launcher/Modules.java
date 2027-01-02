package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 3.289 module system (Tim standing rule:
 * "the changes that we make going forward
 * needs to be modularized and should have
 * the ability to turn on or off the
 * module").
 *
 * Every future FEATURE change ships as a
 * registered module: id, name, one-line
 * description, introduced build, default
 * state, dependencies, and a Finder
 * Settings > Modules whole-row ON/OFF
 * toggle that actually gates its code
 * paths with a clean prior-behavior
 * fallback. Bug fixes, safety defaults
 * and core structure are NOT modules
 * (turning them off would reintroduce
 * bugs): settings consolidation into
 * Finder, holiday toggle working, tilt
 * sensor fix/migration, blank pin icon
 * fix, typing pause, pressure timings.
 *
 * Single gate road: isEnabled(ctx, id),
 * persisted in control_prefs (so export/
 * import/reset include module states).
 * Holiday themes and Volume keys move
 * ring keep their existing pref keys as
 * the module pref. 3.307 (Tim: "there's
 * duplicate setting everywhere"): the
 * Modules row is the ONLY toggle row for
 * every module -- the former Home &
 * Scene Holiday themes copy and Ring &
 * Controls Volume keys copy are removed
 * (same pref/default, search still finds
 * the one Modules row; categories carry
 * at most one clearly-labelled
 * navigation row into Modules, never a
 * second toggle).
 */
public final class Modules {

    private Modules() {
    }

    public static final String MARKER =
            "module-system-3.289";

    public static final String LABEL_PIN =
            "label_pin";
    public static final String VOLUME_RING =
            "volume_ring";
    public static final String LOCATION_ITEM =
            "location_item";
    public static final String HOLIDAY =
            "holiday_themes";
    public static final String RECENTS =
            "recents_surfaces";
    public static final String FAVORITES =
            "favorites_surfaces";
    public static final String APP_SUSPENSION =
            "app_suspension";
    public static final String CUSTOM_ICONS =
            "custom_icons";
    public static final String
            LOCATION_TILT_ZOOM =
            "location_tilt_zoom";
    public static final String CAMERA_MENU =
            "camera_menu";
    public static final String
            CAMERA_VIEWFINDER =
            "camera_viewfinder";
    public static final String
            LOCATION_SATELLITE =
            "location_satellite";
    public static final String
            LOCATION_ADDRESS =
            "location_address";
    public static final String OFFLINE_MAP =
            "offline_map_area";
    public static final String
            LOCATION_SUBMENU =
            "location_submenu";
    public static final String
            IMAGE_EDITOR =
            "image_editor";
    public static final String
            FINDER_PLUGIN =
            "finder_plugin";
    public static final String FM_RADIO =
            "fm_radio";
    public static final String BETA_DECOMPILER =
            "beta_decompiler";
    public static final String PHONE_DIALER =
            "phone_dialer";
    public static final String HONEYPOT =
            "honeypot_decoy";
    public static final String
            WALKIE_CHANNEL_SUBMENU =
            "walkie_channel_submenu";
    public static final String
            WALKIE_CHANNEL_LOCK =
            "walkie_channel_lock";
    public static final String
            WALKIE_WAVEFORM =
            "walkie_waveform";
    public static final String
            WALKIE_TALK_POPUP =
            "walkie_talk_popup";
    public static final String
            WALKIE_ADAPTIVE =
            "walkie_adaptive";
    public static final String
            WALKIE_MUTE_CURRENT =
            "walkie_mute_current";
    public static final String SMS_GATEWAY =
            "sms_gateway";
    public static final String IDENTITY_WIDGET =
            "identity_widget";
    public static final String PASSWORD_VAULT =
            "password_vault";
    public static final String KEYBOARD_MODERN =
            "keyboard_modern";
    public static final String BUBBLE_MESSAGES =
            "bubble_messages";

    /** id, name, description, introduced,
     *  prefKey, dependencies(csv or ""). */
    public static String[][] registry() {
        return new String[][]{
            {LABEL_PIN, "Label pin detach/tilt",
                    "Pin on slide touch, pill "
                            + "detaches to centre "
                            + "(Location/Camera "
                            + "submenu labels only "
                            + "while touching the "
                            + "slider); off: centred "
                            + "name label only, no "
                            + "pin, same submenu "
                            + "touch-only rule",
                    "3.289", "module_label_pin",
                    "", "1"},
            {VOLUME_RING, "Volume keys move ring",
                    "Volume rotates the open "
                            + "ring; off: volume "
                            + "buttons adjust media "
                            + "volume everywhere",
                    "3.289", "volume_ring_on", "",
                    "1"},
            {LOCATION_ITEM,
                    "Location main-menu item",
                    "Map item between "
                            + "Connections and "
                            + "Settings; off: item "
                            + "hidden, gap closes",
                    "3.287",
                    "module_location_item", "",
                    "1"},
            {HOLIDAY, "Holiday themes",
                    "Holiday scene elements in "
                            + "holiday weeks; this "
                            + "is the only Holiday "
                            + "themes switch",
                    "3.285", "holiday_themes", "",
                    "1"},
            {RECENTS,
                    "Settings/Messages/Finder "
                            + "Recent entries",
                    "Own Open-apps/system "
                            + "Recents entries; "
                            + "off: excluded, still "
                            + "open normally",
                    "3.289", "module_recents_surfaces",
                    "", "1"},
            {FAVORITES,
                    "Favorite chooser Control "
                            + "surfaces",
                    "Settings/Messages/Finder "
                            + "in Choose favorites; "
                            + "off: removed from "
                            + "chooser, chosen ones "
                            + "hidden until back on",
                    "3.289",
                    "module_favorites_surfaces",
                    "", "1"},
            {APP_SUSPENSION,
                    "App suspension (work policy)",
                    "Power-saver/grip/face-down "
                            + "app suspension; OFF "
                            + "by default: Control "
                            + "never suspends and "
                            + "auto-unsuspends "
                            + "stranded apps",
                    "3.289",
                    "module_app_suspension", "",
                    "0"},
            {CUSTOM_ICONS, "Custom icons",
                    "Unique custom icon for "
                            + "every Control app, "
                            + "setting and view; "
                            + "off: prior plain "
                            + "glyph set",
                    "3.291",
                    "module_custom_icons", "",
                    "1"},
            {LOCATION_TILT_ZOOM,
                    "Location tilt zoom",
                    "Tilt left zooms map in "
                            + "inside Location "
                            + "circle, right out; "
                            + "off: fixed map zoom, "
                            + "left/right perspective "
                            + "only",
                    "3.294",
                    "module_location_tilt_zoom",
                    "", "1"},
            {CAMERA_MENU, "Camera menu",
                    "Camera item after "
                            + "Location, clean "
                            + "3.313 module: Front/"
                            + "Back/Photo/Video/"
                            + "Settings ring; off: "
                            + "item hidden, gap "
                            + "closes",
                    "3.313",
                    "module_camera_menu", "",
                    "1"},
            {CAMERA_VIEWFINDER,
                    "Camera viewfinder",
                    "Live viewfinder disc "
                            + "above slider, clean "
                            + "3.313 module, volume "
                            + "down rotates, volume "
                            + "up shutter; off: "
                            + "icon-only camera "
                            + "submenu using system "
                            + "camera app, no "
                            + "preview",
                    "3.313",
                    "module_camera_viewfinder",
                    "", "1"},
            {LOCATION_SATELLITE,
                    "Location satellite close zoom",
                    "Location zoom z14 "
                            + "and closer shows "
                            + "satellite imagery "
                            + "inside the circle; "
                            + "off: street map at "
                            + "every zoom",
                    "3.295",
                    "module_location_satellite",
                    "", "1"},
            {LOCATION_ADDRESS,
                    "Location address label",
                    "Location pill shows the "
                            + "current street "
                            + "address above zoom/"
                            + "satellite state; "
                            + "address lookup may "
                            + "send coordinates to "
                            + "the device geocoder "
                            + "service; off: "
                            + "\"Location \u00b7 z##\" "
                            + "label only",
                    "3.296",
                    "module_location_address",
                    "", "1"},
            {OFFLINE_MAP, "Offline map area",
                    "Download your town/city "
                            + "map pack on "
                            + "unmetered Wi-Fi "
                            + "(boundary bbox, "
                            + "z10-16 street + "
                            + "satellite pre-"
                            + "downloaded, z17-19 "
                            + "cache-on-view per "
                            + "provider limits, "
                            + "throttled, capped) "
                            + "so Location works "
                            + "offline; off: no "
                            + "prefetch, cache-on-"
                            + "view only, downloaded "
                            + "pack stays readable "
                            + "until deleted in "
                            + "Home & Scene",
                    "3.302",
                    "module_offline_map_area",
                    "", "1"},
            {LOCATION_SUBMENU,
                    "Location submenu",
                    "Entering Location opens"
                            + " a large map circle"
                            + " with Share location"
                            + " / Search nearby /"
                            + " Map mode; Maps opens"
                            + " only by tapping the"
                            + " map itself; off:"
                            + " tapping the main"
                            + " Location map disc"
                            + " opens Maps, pressure"
                            + " enter still opens"
                            + " the submenu",
                    "3.305",
                    "module_location_submenu",
                    "", "1"},
            {IMAGE_EDITOR,
                    "Image editor",
                    "Built-in editor from "
                            + "Camera viewer "
                            + "Edit and Finder "
                            + "image files: "
                            + "effects, layers, "
                            + "text, levels, "
                            + "smart erase, "
                            + "crop, lasso; "
                            + "off: Edit opens "
                            + "system edit "
                            + "intent instead",
                    "3.319",
                    "module_image_editor",
                    "", "1"},
            {FINDER_PLUGIN, "Finder plugin",
                    "Light Finder window like "
                            + "Tim's reference: "
                            + "white content, pale "
                            + "sidebar/preview, "
                            + "traffic lights, blue "
                            + "selection, view modes, "
                            + "group/sort, Sharing/"
                            + "Tags/Actions, slide-"
                            + "out top search, "
                            + "breadcrumb, gallery "
                            + "scrubber + preview "
                            + "info; off: prior "
                            + "Finder theme/layout",
                    "3.324",
                    "module_finder_plugin", "",
                    "1"},
            {BETA_DECOMPILER, "Beta decompiler",
                    "Clean same-package debugger "
                            + "workflow: backup, "
                            + "debuggable repackage, "
                            + "disable original, install, "
                            + "launch-verify, decompiler, "
                            + "restore prompt, 10 steps; "
                            + "off: prior decompiler "
                            + "exactly",
                    "3.341",
                    "module_beta_decompiler", "",
                    "1"},
            {PHONE_DIALER, "Phone dialer",
                    "Ring dialer is the phone app: "
                            + "contact Call, dial "
                            + "intents and live calls "
                            + "open in the existing "
                            + "dialer ring; off: system "
                            + "dialer exactly",
                    "3.353",
                    "module_phone_dialer", "",
                    "1"},
            {HONEYPOT, "Honeypot decoy",
                    "Defensive decoy fake data "
                            + "and canary tokens; "
                            + "tamper/debuggable "
                            + "lands on the decoy, "
                            + "real data zero-wiped, "
                            + "alert logged/notified; "
                            + "no forwarding or "
                            + "remote access; off: "
                            + "decoys removed, no "
                            + "canary checks",
                    "3.378",
                    "module_honeypot_decoy", "",
                    "1"},
            {WALKIE_CHANNEL_SUBMENU,
                    "Walkie channel submenu",
                    "Selecting a walkie channel "
                            + "enters Talk / Private-"
                            + "Public / Listeners / "
                            + "Message board / Invite / "
                            + "Subscribe / Mute / "
                            + "History / Settings; "
                            + "off: tap tunes only, "
                            + "LCD tap opens channel "
                            + "settings as before",
                    "3.381",
                    "module_walkie_channel_submenu",
                    "", "1"},
            {WALKIE_CHANNEL_LOCK,
                    "Walkie channel lock",
                    "Swipe over the selected "
                            + "channel number to "
                            + "lock to it: spin, "
                            + "slider, tilt and "
                            + "volume tuning cannot "
                            + "retune, volume keys "
                            + "adjust media volume, "
                            + "submenu and PTT still "
                            + "work; swipe again to "
                            + "unlock; off: no lock, "
                            + "prior tuning exactly",
                    "3.382",
                    "module_walkie_channel_lock",
                    "", "1"},
            {WALKIE_WAVEFORM,
                    "Walkie channel waveform",
                    "Live waveform of incoming "
                            + "audio inside the "
                            + "selected channel "
                            + "icon, behind the "
                            + "number; off: plain "
                            + "channel puck as "
                            + "before",
                    "3.383",
                    "module_walkie_waveform",
                    "", "1"},
            {WALKIE_TALK_POPUP,
                    "Walkie talk popup",
                    "Popup over other apps "
                            + "when someone talks "
                            + "on a subscribed "
                            + "channel: number icon "
                            + "with waveform, tap "
                            + "opens that channel, "
                            + "X/swipe dismisses, "
                            + "bell mutes; off: "
                            + "notification only",
                    "3.383",
                    "module_walkie_talk_popup",
                    "", "1"},
            {WALKIE_ADAPTIVE,
                    "Walkie adaptive bitrate",
                    "Opus voice at 6kbps "
                            + "(longer chunks on "
                            + "slow links; Fixed "
                            + "12kbps in Settings); "
                            + "off: fixed 6kbps "
                            + "60ms",
                    "3.383",
                    "module_walkie_adaptive",
                    "", "1"},
            {WALKIE_MUTE_CURRENT,
                    "Volume down mutes "
                            + "transmission",
                    "Volume down while a "
                            + "walkie transmission "
                            + "plays mutes only "
                            + "that transmission; "
                            + "the next one plays "
                            + "normally and audio "
                            + "still saves to "
                            + "history; off: volume "
                            + "down tunes/volume "
                            + "as before",
                    "3.383",
                    "module_walkie_mute_current",
                    "", "1"},
            {SMS_GATEWAY, "SMS gateway",
                    "No-pairing relay SMS "
                            + "pool: any consenting "
                            + "gateway claims a "
                            + "queued text (relayed) "
                            + "and sends it; replies "
                            + "land as SMS threads "
                            + "and reply back via "
                            + "the pool unless mode "
                            + "Off; Gateway forward "
                            + "can also forward "
                            + "unmatched/all "
                            + "incoming; paired "
                            + "gateway is legacy "
                            + "fallback; off: no "
                            + "gateway roads, prior "
                            + "send behavior "
                            + "exactly",
                    "3.386",
                    "module_sms_gateway", "",
                    "1"},
            {IDENTITY_WIDGET, "Identity widget",
                    "Small contact-card widget "
                            + "at the top of the "
                            + "homescreen: name, "
                            + "Control number, "
                            + "online/busy/offline "
                            + "status, signal + "
                            + "network, messages / "
                            + "satellite IMS / cloud "
                            + "/ notifications / "
                            + "logs icons; tap for "
                            + "share + privacy "
                            + "controls; off: no "
                            + "widget, homescreen "
                            + "exactly as before",
                    "3.392",
                    "module_identity_widget", "",
                    "1"},
            {PASSWORD_VAULT,
                    "Password vault",
                    "Password manager + TOTP "
                            + "authenticator in "
                            + "Finder Settings > "
                            + "Profile & backup: "
                            + "AES-GCM vault wrapped "
                            + "by master password "
                            + "and biometric key, "
                            + "copy clears in 30s, "
                            + "auto-lock 5 min, "
                            + "import/export, system "
                            + "autofill service; "
                            + "off: panel hidden, "
                            + "autofill refuses, "
                            + "vault data stays "
                            + "encrypted",
                    "3.394",
                    "module_password_vault",
                    "", "1"},
            {KEYBOARD_MODERN,
                    "Modern keyboard",
                    "Dome keyboard toolbar: "
                            + "Control login fill, "
                            + "OTP code, voice "
                            + "typing, paste; swipe "
                            + "typing; transparent "
                            + "over the app, only "
                            + "while typing; off: "
                            + "plain dome keyboard "
                            + "as before",
                    "3.395",
                    "module_keyboard_modern",
                    "", "1"},
            {BUBBLE_MESSAGES,
                    "Bubble messages ring",
                    "Each conversation is a "
                            + "holographic message "
                            + "bubble; pull forward "
                            + "inflates it into the "
                            + "message log, tilt "
                            + "left/right moves "
                            + "through messages, "
                            + "smaller/fainter going "
                            + "back; Delete/Archive "
                            + "at the oldest end, "
                            + "other side is most "
                            + "recent + reply box + "
                            + "keyboard; off: folder "
                            + "ring exactly as before",
                    "3.396",
                    "module_bubble_messages",
                    "", "1"}};
    }

    public static String[] entry(String id) {
        for (String[] e : registry()) {
            if (e[0].equals(id)) return e;
        }
        return null;
    }

    public static String prefKey(String id) {
        String[] e = entry(id);
        return e == null ? "module_" + id
                : e[4];
    }

    /** Pure (3.307 dedupe): module id whose
     *  toggle writes prefKey, or null. The
     *  Finder Settings inventory uses this
     *  to prove every module pref has
     *  exactly one toggle row, in Modules. */
    public static String moduleIdForPref307(
            String prefKey) {
        if (prefKey == null) return null;
        for (String[] e : registry()) {
            if (e[4].equals(prefKey)) {
                return e[0];
            }
        }
        return null;
    }

    /** Pure (3.307): no two registry
     *  entries share an id or a pref key
     *  (a shared pref would be two module
     *  toggles writing one setting). */
    public static boolean
            registryHasNoDuplicates307() {
        java.util.List<String> ids =
                new ArrayList<>();
        java.util.List<String> prefs =
                new ArrayList<>();
        for (String[] e : registry()) {
            if (ids.contains(e[0])
                    || prefs.contains(e[4])) {
                return false;
            }
            ids.add(e[0]);
            prefs.add(e[4]);
        }
        return true;
    }

    /** Feature modules default ON (Tim
     *  requested them); App suspension
     *  defaults OFF (safety: it produced
     *  the work-policy blocks). */
    public static boolean defaultOn(
            String id) {
        String[] e = entry(id);
        return e != null && !"0".equals(e[6]);
    }

    private static SharedPreferences prefs(
            Context ctx) {
        Context app = ctx
                .getApplicationContext();
        if (app == null) app = ctx;
        return app.getSharedPreferences(
                "control_prefs",
                Context.MODE_PRIVATE);
    }

    /** THE gate road. Unknown id = off
     *  (never silently enable). */
    public static boolean isEnabled(
            Context ctx, String id) {
        if (ctx == null || entry(id) == null) {
            return false;
        }
        try {
            return prefs(ctx).getBoolean(
                    prefKey(id), defaultOn(id));
        } catch (Throwable ignored) {
            return defaultOn(id);
        }
    }

    /** Pure: modules that must be enabled
     *  before id (dependencies). */
    public static List<String> dependencies(
            String id) {
        List<String> out = new ArrayList<>();
        String[] e = entry(id);
        if (e != null && !e[5].isEmpty()) {
            for (String d : e[5].split(",")) {
                if (!d.trim().isEmpty()) {
                    out.add(d.trim());
                }
            }
        }
        return out;
    }

    /** Pure: enabled modules depending on
     *  id; disabling id while any exist is
     *  blocked with an explanation, never
     *  a silent break. */
    public static List<String> dependents(
            String id, List<String> enabled) {
        List<String> out = new ArrayList<>();
        for (String[] e : registry()) {
            if (enabled != null
                    && enabled.contains(e[0])
                    && dependencies(e[0])
                            .contains(id)) {
                out.add(e[0]);
            }
        }
        return out;
    }

    public static List<String> enabledIds(
            Context ctx) {
        List<String> out = new ArrayList<>();
        for (String[] e : registry()) {
            if (isEnabled(ctx, e[0])) {
                out.add(e[0]);
            }
        }
        return out;
    }

    /** Set a module, auto-enabling its
     *  dependencies. Returns false when
     *  disabling is blocked by an enabled
     *  dependent (caller explains). Takes
     *  effect immediately: cached gates
     *  refresh, Location arrays swap,
     *  holiday scene invalidates. */
    public static boolean setEnabled(
            Context ctx, String id,
            boolean on) {
        return setEnabled(ctx, id, on, "modules");
    }

    public static boolean setEnabled(
            Context ctx, String id,
            boolean on, String source) {
        if (ctx == null || entry(id) == null) {
            return false;
        }
        if (!on && !dependents(id,
                enabledIds(ctx)).isEmpty()) {
            return false;
        }
        SharedPreferences.Editor e =
                prefs(ctx).edit();
        e.putBoolean(prefKey(id), on);
        if (on) {
            for (String dep
                    : dependencies(id)) {
                e.putBoolean(prefKey(dep),
                        true);
            }
        }
        e.commit();
        refresh(ctx);
        if (APP_SUSPENSION.equals(id) && !on) {
            SuspendRecovery281
                    .sweepOnModuleOff289(ctx);
        }
        if (HOLIDAY.equals(id)) {
            HomeScene280
                    .noteHolidayThemesChanged(
                            ctx, source);
        }
        StartupGuard.breadcrumb(ctx, MARKER
                + " " + id + "="
                + (on ? "ON" : "OFF"));
        return true;
    }

    // Cached gates for smali roads without
    // a Context (choose/parentLabel) and
    // per-frame draw roads. Refreshed on
    // ring open, Settings build and every
    // module toggle.
    private static volatile boolean
            locationOnCached = true;
    private static volatile boolean
            recentsOnCached = true;
    private static volatile boolean
            tiltZoomOnCached = true;
    private static volatile boolean
            cameraOnCached = true;

    public static boolean locationOnCached() {
        return locationOnCached;
    }

    public static boolean recentsOnCached() {
        return recentsOnCached;
    }

    /** Per-accelerometer-event gate for
     *  Location roll zoom (3.294); refreshed
     *  on ring open + module toggle. */
    public static boolean tiltZoomOnCached() {
        return tiltZoomOnCached;
    }

    public static boolean cameraOnCached() {
        return cameraOnCached;
    }

    public static void refresh(Context ctx) {
        if (ctx == null) return;
        locationOnCached = isEnabled(ctx,
                LOCATION_ITEM);
        recentsOnCached = isEnabled(ctx,
                RECENTS);
        tiltZoomOnCached = isEnabled(ctx,
                LOCATION_TILT_ZOOM);
        cameraOnCached = isEnabled(ctx,
                CAMERA_MENU);
        applyMainArrays294(ctx,
                locationOnCached,
                cameraOnCached);
    }

    /** Open-apps gate: surface windows are
     *  hidden from Open apps when the
     *  Recents module is off (they still
     *  open normally; system Recents is
     *  excluded via intent flag in
     *  Surfaces289.openSurface). */
    public static boolean hideOwnWindow289(
            Context ctx, String className) {
        return Surfaces289.idForClass289(
                className) != null
                && !isEnabled(ctx, RECENTS);
    }

    // ---- Location item hide/show ----
    // Main ring LABELS/GLYPHS are static
    // final arrays in CircleMenuView.
    // Swap 13-item (Location at 6) and
    // 12-item (gap closed) versions via
    // Unsafe static-field write; mapping
    // roads (choose smali, ringChoose,
    // mainDisplayToInternal, parentLabel)
    // read locationOnCached so indices
    // stay consistent either way. If the
    // swap ever fails on a device, the
    // item stays visible but inert (map
    // hidden, choose gated) and the
    // breadcrumb says so.

    // 3.294 (Tim: "let's make a camera
    // menu on the ring"): Camera sits after
    // Location, before Settings. Four
    // Location x Camera module states, gap
    // closes for either off. LABELS_ON /
    // GLYPHS_ON = both on (14, catalog
    // order); LABELS_OFF = both off (12).
    static final String[] LABELS_ON = {
            "Home", "Browser", "Walkie",
            "Apps", "Activity",
            "Connections", "Location",
            "Camera", "Settings", "Wallet",
            "Files", "Messages", "Contacts",
            "Dialer"};
    static final int[] GLYPHS_ON = {
            0, 1, 2, 3, 5, 7, 24, 15, 6, 14,
            17, 18, 19, 20};
    static final String[] LABELS_LOC_ONLY = {
            "Home", "Browser", "Walkie",
            "Apps", "Activity",
            "Connections", "Location",
            "Settings", "Wallet", "Files",
            "Messages", "Contacts",
            "Dialer"};
    static final int[] GLYPHS_LOC_ONLY = {
            0, 1, 2, 3, 5, 7, 24, 6, 14,
            17, 18, 19, 20};
    static final String[] LABELS_CAM_ONLY = {
            "Home", "Browser", "Walkie",
            "Apps", "Activity",
            "Connections", "Camera",
            "Settings", "Wallet", "Files",
            "Messages", "Contacts",
            "Dialer"};
    static final int[] GLYPHS_CAM_ONLY = {
            0, 1, 2, 3, 5, 7, 15, 6, 14,
            17, 18, 19, 20};
    static final String[] LABELS_OFF = {
            "Home", "Browser", "Walkie",
            "Apps", "Activity",
            "Connections", "Settings",
            "Wallet", "Files", "Messages",
            "Contacts", "Dialer"};
    static final int[] GLYPHS_OFF = {
            0, 1, 2, 3, 5, 7, 6, 14, 17,
            18, 19, 20};

    public static String[] labels294(
            boolean locationOn,
            boolean cameraOn) {
        return locationOn
                ? cameraOn ? LABELS_ON
                        : LABELS_LOC_ONLY
                : cameraOn ? LABELS_CAM_ONLY
                        : LABELS_OFF;
    }

    public static int[] glyphs294(
            boolean locationOn,
            boolean cameraOn) {
        return locationOn
                ? cameraOn ? GLYPHS_ON
                        : GLYPHS_LOC_ONLY
                : cameraOn ? GLYPHS_CAM_ONLY
                        : GLYPHS_OFF;
    }

    /** Cached-state arrays for draw roads. */
    public static int[] glyphs294() {
        return glyphs294(locationOnCached,
                cameraOnCached);
    }

    /** Pure: main ring item count. */
    public static int mainCount294(
            boolean locationOn,
            boolean cameraOn) {
        return 12 + (locationOn ? 1 : 0)
                + (cameraOn ? 1 : 0);
    }

    public static int mainCount294() {
        return mainCount294(locationOnCached,
                cameraOnCached);
    }

    /** Pure: Camera display index, -1 off.
     *  After Location (or Connections when
     *  Location off), before Settings. */
    public static int cameraDisplay294(
            boolean locationOn,
            boolean cameraOn) {
        return cameraOn
                ? 6 + (locationOn ? 1 : 0)
                : -1;
    }

    /** Pure: display index -> internal
     *  code. Location = -2 (Maps), Camera
     *  = -3 (camera submenu); internal
     *  codes past the main ring (Chat 12,
     *  Cameras 13, Search 14) pass
     *  through unchanged. */
    public static int displayToInternal(
            int display, boolean locationOn,
            boolean cameraOn) {
        int count = mainCount294(locationOn,
                cameraOn);
        if (display < 0 || display >= count) {
            return display;
        }
        if (locationOn && display == 6) {
            return -2;
        }
        int cam = cameraDisplay294(
                locationOn, cameraOn);
        if (cameraOn && display == cam) {
            return -3;
        }
        int internal = display;
        if (locationOn && display > 6) {
            internal--;
        }
        if (cameraOn && display > cam) {
            internal--;
        }
        return internal;
    }

    /** Pure: internal code -> display
     *  index (Settings 6, Files 8,
     *  Messages 9 roads). */
    public static int internalToDisplay294(
            int internal, boolean locationOn,
            boolean cameraOn) {
        int display = internal;
        if (internal >= 6) {
            if (locationOn) display++;
            if (cameraOn) display++;
        }
        return display;
    }

    /** Pure: display index -> internal
     *  code for each Location state
     *  (Camera off; pre-3.294 callers). */
    public static int displayToInternal(
            int display, boolean locationOn) {
        return displayToInternal(display,
                locationOn, false);
    }

    private static void applyMainArrays294(
            Context ctx, boolean locationOn,
            boolean cameraOn) {
        try {
            Class<?> cmv = Class.forName(
                    "app.control.launcher"
                            + ".CircleMenuView");
            Field labels = cmv
                    .getDeclaredField("LABELS");
            labels.setAccessible(true);
            Object current = labels.get(null);
            String[] wantLabels = labels294(
                    locationOn, cameraOn);
            // Length alone is ambiguous (13 =
            // Location-only or Camera-only);
            // compare content.
            if (current instanceof String[]
                    && java.util.Arrays.equals(
                            (String[]) current,
                            wantLabels)) {
                return;
            }
            boolean ok = swapStatic(cmv,
                    "LABELS",
                    wantLabels.clone())
                    && swapStatic(cmv, "GLYPHS",
                            glyphs294(locationOn,
                                    cameraOn)
                                    .clone());
            StartupGuard.breadcrumb(ctx,
                    MARKER + " main arrays loc="
                            + locationOn + " cam="
                            + cameraOn + " n="
                            + wantLabels.length
                            + " swap="
                            + (ok ? "ok"
                                    : "FAILED"));
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    MARKER + " main swap "
                            + "FAILED " + t);
        }
    }

    private static boolean swapStatic(
            Class<?> cls, String name,
            Object value) {
        try {
            Field f = cls.getDeclaredField(name);
            f.setAccessible(true);
            try {
                f.set(null, value);
                return f.get(null) == value;
            } catch (Throwable ignored) {
            }
            Class<?> unsafeCls = Class.forName(
                    "sun.misc.Unsafe");
            Field theUnsafe = unsafeCls
                    .getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            Object unsafe = theUnsafe.get(null);
            Method base = unsafeCls.getMethod(
                    "staticFieldBase",
                    Field.class);
            Method offset = unsafeCls.getMethod(
                    "staticFieldOffset",
                    Field.class);
            Method put = unsafeCls.getMethod(
                    "putObject", Object.class,
                    long.class, Object.class);
            Object b = base.invoke(unsafe, f);
            long o = ((Number) offset.invoke(
                    unsafe, f)).longValue();
            put.invoke(unsafe, b, o, value);
            return f.get(null) == value;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
