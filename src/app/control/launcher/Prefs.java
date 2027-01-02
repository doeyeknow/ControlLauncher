/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.LinkedHashSet;
import java.util.Set;

public final class Prefs {
    private static final String FILE = "control_prefs";
    public static final String KEY_ADB_CONNECT_HOST = "adb_connect_host";
    public static final String KEY_ADB_CONNECT_PORT = "adb_connect_port";
    public static final String KEY_ADB_PAIRED = "adb_paired";
    public static final String KEY_ADB_TCPIP_HOST = "adb_tcpip_host";
    public static final String KEY_ALERT_COLOR = "alert_color";
    public static final String KEY_APP_ICON_PACK = "app_icon_pack";
    public static final String KEY_APP_LOCKED = "app_locked";
    public static final String KEY_APP_SWITCH_STYLE = "app_switch_style";
    public static final String KEY_AUTO_UPDATE_FREQ_HOURS = "auto_update_freq_hours";
    public static final String KEY_AUTO_UPDATE_METERED = "auto_update_metered";
    public static final String KEY_AUTO_UPDATE_ON = "auto_update_on";
    public static final String KEY_BAR_ICONS = "bar_icons";
    public static final String KEY_BLOCKED_COUNT = "blocked_count";
    public static final String KEY_BRIDGE_ON = "bridge_on";
    public static final String KEY_BRIDGE_STATE = "bridge_state";
    public static final String KEY_BRIDGE_TOKEN = "bridge_token";
    public static final String KEY_BYPASS_APPS = "bypass_apps";
    public static final String KEY_CALL_NUMBER = "call_number";
    public static final String KEY_CALL_NUMBER_ALIAS = "call_number_alias";
    public static final String KEY_CALL_NUMBER_LEGACY_MAP = "call_number_legacy_map";
    public static final String KEY_CALL_NUMBER_MIGRATION_ATTEMPT = "call_number_migration_attempt";
    public static final String KEY_CALL_NUMBER_MIGRATION_STATE = "call_number_migration_state";
    public static final String KEY_CALL_SEQ = "call_seq";
    public static final String KEY_CAM_SHARE = "cam_share";
    public static final String KEY_CONTACTS_PERM_DECLINED = "contacts_perm_declined";
    public static final String KEY_DEEP_VIEW_ON = "deep_view_on";
    public static final String KEY_DEMO_CALL_NUMBER = "demo_call_number";
    public static final String KEY_DEMO_CALL_SEED = "demo_call_seed";
    public static final String KEY_DEMO_CALL_SEQ = "demo_call_seq";
    public static final String KEY_DEMO_LAST_ATTEMPT = "demo_last_attempt";
    public static final String KEY_DEVELOPER_MODE = "developer_mode";
    public static final String KEY_DIALOG_COLOR = "dialog_color";
    public static final String KEY_DIALOG_CORNER = "dialog_corner_dp";
    public static final String KEY_DIALOG_STYLE = "dialog_style";
    public static final String KEY_DIALOG_TRANSPARENCY = "dialog_transparency";
    public static final String KEY_DICT_COUNT = "dict_count";
    public static final String KEY_DICT_LAST_CHECK = "dict_last_check";
    public static final String KEY_DICT_LAST_ERROR = "dict_last_error";
    public static final String KEY_DICT_LAST_SUBMIT = "dict_last_submit";
    public static final String KEY_DICT_SHA = "dict_sha";
    public static final String KEY_DICT_SUBMITTED_COUNT = "dict_submitted_count";
    public static final String KEY_DICT_VERSION = "dict_version";
    public static final String KEY_DISPLAY_DENSITY = "display_density";
    public static final String KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS = "display_lock_saved_brightness";
    public static final String KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_FLOAT = "display_lock_saved_brightness_float";
    public static final String KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_MODE = "display_lock_saved_brightness_mode";
    public static final String KEY_DISPLAY_LOCK_SAVED_OVERSCAN = "display_lock_saved_overscan";
    public static final String KEY_DISPLAY_LOCK_SLEPT = "display_lock_slept";
    public static final String KEY_DISPLAY_OFF_KIOSK = "display_off_kiosk";
    public static final String KEY_ENERGY_ON = "energy_on";
    public static final String KEY_FAVORITES = "favorites";
    public static final String KEY_FILTER_ON = "filter_on";
    public static final String KEY_FILTER_PARKED = "filter_parked";
    public static final String KEY_FIRSTRUN_DONE = "firstrun_done";
    public static final String KEY_FONT_FAMILY = "font_family";
    public static final String KEY_GRIP_DISPLAY_ON = "grip_controls_display_on";
    public static final String KEY_GRIP_LAST_EVENT_AGE_MS = "grip_last_event_age_ms";
    public static final String KEY_GRIP_LAST_EVENT_AT = "grip_last_event_at";
    public static final String KEY_GRIP_LAST_STATE = "grip_last_state";
    public static final String KEY_GRIP_LAST_VALUE = "grip_last_value";
    public static final String KEY_GRIP_LAST_VALUES = "grip_last_values";
    public static final String KEY_GRIP_LISTENER_OK = "grip_listener_ok";
    public static final String KEY_GRIP_RING_ON = "grip_ring_on";
    public static final String KEY_GUI_STYLE = "gui_style";
    public static final String KEY_HELPER_AUTO_AT = "helper_auto_at";
    public static final String KEY_HELPER_AUTO_NOTE = "helper_auto_note";
    public static final String KEY_ICON_SPECTRUM = "icon_spectrum_colors";
    public static final String KEY_INTRO_ANIM_MODE = "intro_anim_mode";
    public static final String KEY_INTRO_DONE_FOR_LOCK = "intro_done_for_lock";
    public static final String KEY_INTRO_LAST_BOOT = "intro_last_boot";
    public static final String KEY_INTRO_LAST_OUTCOME = "intro_last_outcome";
    public static final String KEY_INTRO_LOCKED_AT = "intro_locked_at";
    public static final String KEY_INTRO_MODE_EXPLICIT = "intro_mode_explicit";
    public static final String KEY_INTRO_PENDING_AT = "intro_pending_at";
    public static final String KEY_LAST_FLAG_NAMESPACE = "last_flag_namespace";
    public static final String KEY_LAST_UNLOCK_ROAD = "last_unlock_road";
    public static final String KEY_LOCKED_APPS = "locked_apps";
    public static final String KEY_LOWDATA_AUTOREAD = "lowdata_autoread";
    public static final String KEY_LOWDATA_ON = "lowdata_on";
    public static final String KEY_MENU_ICON_PACK = "menu_icon_pack";
    public static final String KEY_ICON_WIREFRAME_GLOBE = "icon_wireframe_globe";
    public static final String KEY_WIGGLE_STEREOSCOPY = "wiggle_stereoscopy";
    public static final String KEY_WIGGLE_RATE_FPS = "wiggle_rate_fps";
    public static final String KEY_WIGGLE_RATE_FPS_X10 = "wiggle_rate_fps_x10";
    public static final String KEY_WIGGLE_AMPLITUDE_DP = "wiggle_amplitude_dp";
    public static final String KEY_WIGGLE_MODE = "wiggle_mode";
    public static final String KEY_MESH_LAST_GW_NAME = "mesh_last_gw_name";
    public static final String KEY_MESH_LAST_GW_P2P = "mesh_last_gw_p2p";
    public static final String KEY_MESH_NAT_ON = "mesh_nat_on";
    public static final String KEY_MESH_SHARE = "mesh_share";
    public static final String KEY_MESH_USE = "mesh_use";
    public static final String KEY_MESSAGES_ARCHIVED_KEYS = "messages_archived_keys";
    public static final String KEY_MESSAGES_ARCHIVE_SEEN_ON = "messages_archive_seen_on";
    public static final String KEY_MESSAGES_AUTO_COPY_OTP = "messages_auto_copy_otp";
    public static final String KEY_MESSAGES_AUTO_DELETE_OTP = "messages_auto_delete_otp";
    public static final String KEY_MESSAGES_AUTO_DELETE_SPAM = "messages_auto_delete_spam";
    public static final String KEY_MESSAGES_AUTO_UNSUB_SMS = "messages_auto_unsub_sms";
    public static final String KEY_MESSAGES_DELETED_KEYS = "messages_deleted_keys";
    public static final String KEY_MESSAGES_FLAG_EMAIL_LISTS = "messages_flag_email_lists";
    public static final String KEY_MESSAGES_SMS_UNSUBSCRIBED = "messages_sms_unsubscribed";
    public static final String KEY_MESSAGES_STARRED_CONVERSATIONS = "messages_starred_conversations";
    public static final String KEY_MUTED_APPS = "muted_apps";
    public static final String KEY_NAVBAR_COLOR = "navbar_color";
    public static final String KEY_NAVBAR_TRANSPARENCY = "navbar_transparency";
    public static final String KEY_NOTIF_CMD_APPS = "notif_cmd_apps";
    public static final String KEY_NOTIF_CMD_ENABLED = "notif_cmd_enabled";
    public static final String KEY_NOTIF_CMD_FAILS = "notif_cmd_fails";
    public static final String KEY_NOTIF_CMD_HASH = "notif_cmd_hash";
    public static final String KEY_NOTIF_CMD_LAST = "notif_cmd_last";
    public static final String KEY_NOTIF_CMD_LOCKOUT_UNTIL = "notif_cmd_lockout_until";
    public static final String KEY_NOTIF_CMD_SALT = "notif_cmd_salt";
    public static final String KEY_ORIENTATION_DISPLAY_ON = "orientation_controls_display_on";
    public static final String KEY_OVERLAY_RING_ON = "overlay_ring_on";
    public static final String KEY_PAIRING_PROMPT_AT = "pairing_prompt_at";
    public static final String KEY_POWER_SAVER_AUTO = "power_saver_auto";
    public static final String KEY_POWER_SAVER_LAST_LEVEL = "power_saver_last_level";
    public static final String KEY_POWER_SAVER_ON = "power_saver_on";
    public static final String KEY_PROTECTED_OVERRIDE = "protected_override";
    public static final String KEY_QUIET_ALL = "quiet_all";
    public static final String KEY_RECENTS_ACTION = "recents_action";
    public static final String KEY_RECENTS_LAST = "recents_last";
    public static final String KEY_RECENTS_TAKEOVER = "recents_takeover";
    public static final String KEY_RELAY_REGISTERED = "relay_registered";
    public static final String KEY_RELAY_REG_ATTEMPT = "relay_reg_attempt";
    public static final String KEY_RINGBACK_TONE = "ringback_tone";
    public static final String KEY_RINGTONE_TONE = "ringtone_tone";
    public static final String KEY_RING_OVER_APPS_ON = "ring_over_apps_on";
    public static final String KEY_SETTINGS_VIEW_3D = "settings_view_3d";
    public static final String KEY_SETUP_ENABLE_LAST = "setup_enable_last";
    public static final String KEY_SETUP_FLOW_V2 = "setup_flow_v2";
    public static final String KEY_SETUP_FLOW_V3 = "setup_flow_v3";
    public static final String KEY_SETUP_SKIPPED = "setup_skipped";
    public static final String KEY_SETUP_STEP = "setup_step";
    public static final String KEY_SHOW_RING_SLIDER = "show_ring_slider";
    public static final String KEY_SKY_ANIM_BUDGET_SEC = "sky_anim_budget_sec";
    public static final String KEY_STATUSBAR_COLOR = "statusbar_color";
    public static final String KEY_STATUSBAR_MODE = "statusbar_mode";
    public static final String KEY_STATUSBAR_TRANSPARENCY = "statusbar_transparency";
    public static final String KEY_SUSPENDED_BY_POWER = "suspended_by_power";
    public static final String KEY_SUSPEND_ALLOWLIST = "suspend_allowlist";
    public static final String KEY_SUSPEND_IN_GRIP_SLEEP = "suspend_in_grip_sleep";
    public static final String KEY_SUSPEND_IN_SAVER = "suspend_in_saver";
    public static final String KEY_SUSPEND_REASONS = "suspend_reasons";
    public static final String KEY_TELECOM_LAST_REGISTER = "telecom_last_register";
    public static final String KEY_TELECOM_LAST_RING = "telecom_last_ring";
    public static final String KEY_TERMINAL_HISTORY = "terminal_history";
    public static final String KEY_THEME_CUSTOM = "theme_custom";
    public static final String KEY_THEME_ID = "theme_id";
    public static final String KEY_THEME_LIGHT = "theme_light";
    public static final String KEY_TILT_RING_ON = "tilt_ring_on";
    public static final String KEY_TRANSPARENT_NAVBAR = "transparent_navbar";
    public static final String KEY_TRANSPARENT_STATUSBAR = "transparent_statusbar";
    public static final String KEY_UNLOCK_TIMELINE = "unlock_timeline";
    public static final String KEY_UPDATE_APK_URL = "update_apk_url";
    public static final String KEY_UPDATE_DOWNLOADED_CODE = "update_downloaded_code";
    public static final String KEY_UPDATE_DOWNLOADED_NAME = "update_downloaded_name";
    public static final String KEY_UPDATE_FAILURE = "update_failure";
    public static final String KEY_UPDATE_KNOWN_CODE = "update_known_code";
    public static final String KEY_UPDATE_KNOWN_NAME = "update_known_name";
    public static final String KEY_UPDATE_KNOWN_SHA = "update_known_sha";
    public static final String KEY_UPDATE_KNOWN_SIZE = "update_known_size";
    public static final String KEY_UPDATE_LAST_CHECK = "update_last_check";
    public static final String KEY_UPDATE_LAST_ERROR = "update_last_error";
    public static final String KEY_UPDATE_LAST_OK = "update_last_ok";
    public static final String KEY_UPDATE_PATCHES_JSON = "update_patches_json";
    public static final String KEY_UPDATE_PENDING_AT = "update_pending_at";
    public static final String KEY_UPDATE_PENDING_CODE = "update_pending_code";
    public static final String KEY_UPDATE_PENDING_NAME = "update_pending_name";
    public static final String KEY_UPDATE_PENDING_SESSION = "update_pending_session";
    public static final String KEY_UPDATE_SUCCESS_AT = "update_success_at";
    public static final String KEY_UPDATE_SUCCESS_CODE = "update_success_code";
    public static final String KEY_UPDATE_SUCCESS_NAME = "update_success_name";
    public static final String KEY_VM_GREETING_TEXT = "vm_greeting_text";
    public static final String KEY_VOICEMAIL_ON = "voicemail_on";
    public static final String KEY_VOLUME_RING_ON = "volume_ring_on";
    public static final String KEY_WALKIE_MODE = "walkie_mode";
    public static final String KEY_WALKIE_STATE = "walkie_state";
    public static final String KEY_WALLET_PAY_APP = "wallet_pay_app";
    public static final String KEY_WIPE_ARMED_FROM = "wipe_armed_from";
    public static final String KEY_WIPE_ARMED_UNTIL = "wipe_armed_until";
    public static final String KEY_WIPE_DEVICE_ARMED_FROM = "wipe_device_armed_from";
    public static final String KEY_WIPE_DEVICE_ARMED_UNTIL = "wipe_device_armed_until";
    public static final String KEY_WM_ORIGINAL_DENSITY = "wm_original_density";
    public static final String KEY_WM_ORIGINAL_OVERSCAN = "wm_original_overscan";
    public static final String KEY_WM_ORIGINAL_SIZE = "wm_original_size";

    public static boolean developerMode(Context context) {
        return get(context).getBoolean(KEY_DEVELOPER_MODE, false);
    }

    public static void setDeveloperMode(Context context, boolean z) {
        get(context).edit().putBoolean(KEY_DEVELOPER_MODE, z).apply();
    }

    public static boolean settingsView3d(Context context) {
        try {
            return get(context).getBoolean(KEY_SETTINGS_VIEW_3D, true);
        } catch (Throwable th) {
            return true;
        }
    }

    public static void setSettingsView3d(Context context, boolean z) {
        try {
            get(context).edit().putBoolean(KEY_SETTINGS_VIEW_3D, z).apply();
        } catch (Throwable th) {
        }
    }

    private Prefs() {
    }

    public static SharedPreferences get(Context context) {
        return context.getSharedPreferences(FILE, 0);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:14:0x0027  */
    public static Set<String> getSet(Context context, String str) {
        switch (str) {
            case "favorites":
                return Profile.favorites(context);
            case "muted_apps":
                return Profile.mutedApps(context);
            case "bypass_apps":
                return Profile.bypassApps(context);
            default:
                String string = get(context).getString(str, "");
                LinkedHashSet linkedHashSet = new LinkedHashSet();
                if (string != null && !string.isEmpty()) {
                    for (String str2 : string.split(",")) {
                        if (!str2.isEmpty()) {
                            linkedHashSet.add(str2.trim());
                        }
                    }
                }
                return linkedHashSet;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:14:0x0026  */
    public static void putSet(Context context, String str, Set<String> set) {
        switch (str) {
            case "favorites":
                Profile.setFavorites(context, set);
                break;
            case "muted_apps":
                Profile.setMutedApps(context, set);
                break;
            case "bypass_apps":
                Profile.setBypassApps(context, set);
                break;
            default:
                StringBuilder sb = new StringBuilder();
                for (String str2 : set) {
                    if (sb.length() > 0) {
                        sb.append(',');
                    }
                    sb.append(str2);
                }
                get(context).edit().putString(str, sb.toString()).apply();
                break;
        }
    }

    public static String upstreamDns(Context context) {
        return Profile.upstreamDns(context);
    }

    public static boolean showClock(Context context) {
        return Profile.showClock(context);
    }

    public static boolean jsOn(Context context) {
        return Profile.jsEnabled(context);
    }
}
