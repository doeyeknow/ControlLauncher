/* M1 provenance: exact-patch-java. Verbatim from patches/src/BridgeAutoStart.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.lang.reflect.Method;

/**
 * ADB bridge auto-start recovery (new in 3.157, Tim:
 * "The adb bridge isn't starting automatically").
 *
 * Audit of the 3.147 design (unchanged by our patches:
 * AdbStarter / BridgeWatchdogService / BootReceiver /
 * AdbWifiBoot / AdbKeyStore / NativeAdb smali is
 * untouched):
 * - Auto-restart is gated on ONE pref, deep_view_on.
 *   BootReceiver starts BridgeWatchdogService only if
 *   it is true; MainActivity.onCreate and
 *   DeepViewActivity.onResume call
 *   BridgeWatchdogService.kick, which also no-ops
 *   unless deep_view_on. The watchdog then pings the
 *   bridge every 5 min and restarts a dead/stale one
 *   via AdbStarter.restartBridge: localhost:5555
 *   first (adb tcpip 5555 through the wireless-
 *   debugging connect service), then stored endpoint,
 *   then mDNS discovery of the connect service.
 * - deep_view_on is only ever set true by a
 *   successful bridge start / Deep view ping, and
 *   false by Settings "Turn off deep control".
 * - The profile export (Profile.snapshot) does NOT
 *   carry prefs at all: no deep_view_on, no
 *   adb_paired, no endpoints, no adb_wifi_on_boot.
 *   The ADB keys (files/adb-key.pk8/.pub for the
 *   built-in client, files/adb-home/.android for the
 *   bundled native adb) live in app private storage.
 *   So the signer-change uninstall wiped the flag AND
 *   both keys; profile import restored neither. The
 *   phone still trusts the OLD app's key; this
 *   install's fresh key is unpaired. Result: watchdog
 *   never starts, and even a manual start cannot
 *   connect until Tim re-pairs once with the 6-digit
 *   wireless-debugging code. Wireless debugging
 *   itself also resets at reboot unless AdbWifiBoot
 *   is on (device-owner only, pref also wiped).
 *
 * What this class does (all guarded, never throws):
 * 1. onResume (MainActivity): if paired but
 *    deep_view_on was lost, restore it and kick the
 *    watchdog. If deep view is on, kick + record a
 *    clear status line (OwnLog + pref) naming the
 *    blocker: wireless debugging off / not paired.
 * 2. If neither flag survived (fresh signer-line
 *    install) and wireless debugging is on, show a
 *    guided re-pair dialog at most once a day
 *    (Pair now -> Deep view; Not now; Don't ask
 *    again), instead of failing silently.
 * 3. Persist bridge INTENT (deep_view_on, adb_paired,
 *    adb_wifi_on_boot, endpoints — never keys) into
 *    the profile "bridge" section on every resume,
 *    and apply it back on Profile.install, so the
 *    next reinstall at least knows the bridge was
 *    wanted and prompts to re-pair immediately.
 * 4. onBoot (BootReceiver): same paired-but-flag-lost
 *    restore before the watchdog check runs.
 *
 * Reflection for original classes (Prefs file name is
 * replicated directly: control_prefs) keeps this
 * drop-in free of compile-time stubs.
 */
public final class BridgeAutoStart {

    private BridgeAutoStart() {}

    // ---- pure logic (harness-tested) ----

    public static final int ACT_NONE = 0;
    public static final int ACT_KICK = 1;
    public static final int ACT_RESTORE_AND_KICK = 2;
    public static final int ACT_PROMPT_PAIR = 3;
    public static final int ACT_BLOCKED_WIFI_OFF = 4;

    /**
     * Decide what auto-start should do.
     * deepOn: deep_view_on pref. paired: adb_paired
     * pref. wifiOn: Settings.Global adb_wifi_enabled.
     * intentKnown: profile said bridge was wanted.
     */
    public static int decide(boolean deepOn,
                             boolean paired,
                             boolean wifiOn,
                             boolean intentKnown) {
        if (deepOn) {
            return wifiOn || paired
                    ? ACT_KICK : ACT_BLOCKED_WIFI_OFF;
        }
        if (paired) {
            // Pairing survived but the flag was lost
            // (reinstall / pref wipe): intent is clear.
            return ACT_RESTORE_AND_KICK;
        }
        if (intentKnown) {
            return wifiOn
                    ? ACT_PROMPT_PAIR
                    : ACT_BLOCKED_WIFI_OFF;
        }
        // Nothing survived: only prompt when wireless
        // debugging is actually on, so users who never
        // used Deep view are not nagged.
        return wifiOn ? ACT_PROMPT_PAIR : ACT_NONE;
    }

    /** Prompt at most once per interval unless the
     *  user opted out permanently. */
    public static boolean shouldPrompt(long nowMs,
                                       long lastPromptMs,
                                       boolean optedOut) {
        if (optedOut) return false;
        if (lastPromptMs <= 0) return true;
        return nowMs - lastPromptMs >= 24L * 3600 * 1000;
    }

    /** One clear status line for log / Deep view. */
    public static String statusLine(boolean deepOn,
                                    boolean paired,
                                    boolean wifiOn) {
        if (!paired && !deepOn) {
            return "ADB bridge: not set up on this "
                    + "install — pair once in Deep view "
                    + "(Developer options → Wireless "
                    + "debugging → Pair device with "
                    + "pairing code).";
        }
        if (!wifiOn) {
            return "ADB bridge: wireless debugging "
                    + "is off — turn it on in Developer "
                    + "options and the bridge restarts "
                    + "itself (port 5555 is tried first).";
        }
        if (!paired) {
            return "ADB bridge: this install's ADB "
                    + "key is not paired yet — re-pair "
                    + "once in Deep view with the "
                    + "6-digit code.";
        }
        return "ADB bridge: auto-restart armed "
                + "(watchdog reconnects via "
                + "localhost:5555).";
    }

    // ---- Android side ----

    private static final String PREFS = "control_prefs";
    private static final String KEY_DEEP = "deep_view_on";
    private static final String KEY_PAIRED = "adb_paired";
    private static final String KEY_WIFI_BOOT =
            "adb_wifi_on_boot";
    private static final String KEY_HOST =
            "adb_connect_host";
    private static final String KEY_PORT =
            "adb_connect_port";
    private static final String KEY_TCPIP_HOST =
            "adb_tcpip_host";
    private static final String KEY_PROMPT_AT =
            "bridge_autostart_prompt_at";
    private static final String KEY_PROMPT_OFF =
            "bridge_autostart_prompt_off";
    private static final String KEY_STATUS =
            "bridge_autostart_status";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    private static boolean wifiOn(Context c) {
        try {
            return Settings.Global.getInt(
                    c.getContentResolver(),
                    "adb_wifi_enabled", 0) == 1;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void callStatic(String cls,
                                   String method,
                                   Context c) {
        try {
            Class<?> k = Class.forName(
                    "app.control.launcher." + cls);
            Method m = k.getMethod(method, Context.class);
            m.invoke(null, c);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Privileged helper chain (Tim: "Privileged helper
     * is also not starting on its own"): helper
     * auto-start is gated on the SAME deep_view_on
     * flag (PrivilegedHelperClient.ensureAutoStarted
     * returns immediately unless deepViewOn), and the
     * helper itself is started BY the shell bridge
     * (BridgeControl.startHelper ->
     * ShellBridgeClient START_HELPER -> app_process
     * PrivilegedHelperMain as shell uid, binder handed
     * back via HelperBinderProvider, caller must be
     * uid 2000; Shizuku is the fallback). So the
     * chain is: deep_view_on -> watchdog -> ADB
     * connect (paired key) -> shell bridge (token +
     * app uid from starter) -> helper. The signer-
     * change reinstall broke link 1 (flag wiped, not
     * in profile) and link 3 (keys wiped); any old
     * bridge/helper still running as shell also holds
     * the OLD app uid + bridge token, so the new
     * install's ping/helper PING is refused until the
     * bridge is restarted with the new starter.
     * Restoring the flag (above) re-arms every
     * existing ensureAutoStarted call site (boot,
     * MainActivity.onResume, watchdog bridge-up,
     * Deep view); this explicit kick covers the
     * resume where we just restored it.
     */
    private static void kickHelper(Context c) {
        try {
            Class<?> k = Class.forName(
                    "app.control.launcher."
                    + "PrivilegedHelperClient");
            k.getMethod("ensureAutoStarted",
                    Context.class, String.class,
                    boolean.class, Runnable.class)
                    .invoke(null, c, "UI", true, null);
        } catch (Throwable ignored) {
        }
    }

    private static void log(Context c, String msg) {
        try {
            Class<?> k = Class.forName(
                    "app.control.launcher.OwnLog");
            k.getMethod("log", Context.class,
                    String.class, String.class)
                    .invoke(null, c, "ADB bridge", msg);
        } catch (Throwable ignored) {
        }
    }

    /** Keys present on disk (either client). */
    static boolean keyFilesExist(Context c) {
        try {
            File files = c.getFilesDir();
            if (new File(files, "adb-key.pk8").exists()) {
                return true;
            }
            File home = new File(files, "adb-home");
            return new File(home,
                    ".android/adbkey").exists();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Write bridge intent into profile.json "bridge"
     * section (export then carries it). Keys are
     * deliberately NOT exported.
     */
    public static void syncProfileIntent(Context c) {
        try {
            SharedPreferences p = prefs(c);
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            Object root = profile
                    .getMethod("load", Context.class)
                    .invoke(null, c);
            if (!(root instanceof JSONObject)) return;
            JSONObject bridge = new JSONObject();
            bridge.put(KEY_DEEP,
                    p.getBoolean(KEY_DEEP, false));
            bridge.put(KEY_PAIRED,
                    p.getBoolean(KEY_PAIRED, false));
            bridge.put(KEY_WIFI_BOOT,
                    p.getBoolean(KEY_WIFI_BOOT, false));
            bridge.put(KEY_HOST,
                    p.getString(KEY_HOST, ""));
            bridge.put(KEY_PORT,
                    p.getInt(KEY_PORT, 0));
            bridge.put(KEY_TCPIP_HOST,
                    p.getString(KEY_TCPIP_HOST, ""));
            ((JSONObject) root).put("bridge", bridge);
            profile.getMethod("save", Context.class)
                    .invoke(null, c);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Apply bridge intent from an imported profile
     * (hooked from Profile.install). Restores flags
     * and endpoints; pairing itself still needs the
     * one-time code because keys never leave the
     * old install.
     */
    public static void applyProfileIntent(
            Context c, JSONObject root) {
        try {
            if (c == null || root == null) return;
            JSONObject bridge =
                    root.optJSONObject("bridge");
            if (bridge == null) return;
            SharedPreferences.Editor e = prefs(c).edit();
            if (bridge.optBoolean(KEY_DEEP, false)) {
                e.putBoolean(KEY_DEEP, true);
            }
            if (bridge.optBoolean(KEY_WIFI_BOOT, false)) {
                e.putBoolean(KEY_WIFI_BOOT, true);
            }
            String host = bridge.optString(KEY_HOST, "");
            if (!host.isEmpty()) {
                e.putString(KEY_HOST, host);
            }
            int port = bridge.optInt(KEY_PORT, 0);
            if (port > 0) e.putInt(KEY_PORT, port);
            String tcpip =
                    bridge.optString(KEY_TCPIP_HOST, "");
            if (!tcpip.isEmpty()) {
                e.putString(KEY_TCPIP_HOST, tcpip);
            }
            e.apply();
            log(c, "Profile carried bridge intent; "
                    + "auto-restart re-armed. Re-pair "
                    + "once in Deep view if the bridge "
                    + "does not connect (ADB keys do "
                    + "not transfer between installs).");
            callStatic("BridgeWatchdogService",
                    "kick", c);
        } catch (Throwable ignored) {
        }
    }

    private static boolean profileIntentKnown(
            Context c) {
        try {
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            Object root = profile
                    .getMethod("load", Context.class)
                    .invoke(null, c);
            if (root instanceof JSONObject) {
                JSONObject bridge = ((JSONObject) root)
                        .optJSONObject("bridge");
                return bridge != null
                        && (bridge.optBoolean(KEY_DEEP,
                                false)
                            || bridge.optBoolean(
                                    KEY_PAIRED, false));
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** BootReceiver hook: restore lost flag early. */
    public static void onBoot(Context c) {
        try {
            if (c == null) return;
            SharedPreferences p = prefs(c);
            boolean deep = p.getBoolean(KEY_DEEP, false);
            boolean paired =
                    p.getBoolean(KEY_PAIRED, false);
            if (!deep && (paired
                    || profileIntentKnown(c))) {
                p.edit().putBoolean(KEY_DEEP, true)
                        .apply();
                log(c, "Boot: deep_view_on restored "
                        + "from pairing/profile intent; "
                        + "watchdog will start.");
            }
        } catch (Throwable ignored) {
        }
    }

    /** MainActivity.onResume hook. */
    public static void onResume(final Activity a) {
        try {
            if (a == null) return;
            final Context c = a.getApplicationContext();
            SharedPreferences p = prefs(c);
            boolean deep = p.getBoolean(KEY_DEEP, false);
            boolean paired =
                    p.getBoolean(KEY_PAIRED, false);
            boolean wifi = wifiOn(c);
            boolean intent = profileIntentKnown(c);
            int action = decide(deep, paired, wifi,
                    intent);
            String status = statusLine(deep, paired,
                    wifi);
            p.edit().putString(KEY_STATUS, status)
                    .apply();
            switch (action) {
                case ACT_RESTORE_AND_KICK:
                    p.edit().putBoolean(KEY_DEEP, true)
                            .apply();
                    log(c, "deep_view_on was lost but "
                            + "ADB pairing exists; "
                            + "restored and kicking "
                            + "watchdog. " + status);
                    callStatic("BridgeWatchdogService",
                            "kick", c);
                    kickHelper(c);
                    BridgeTcpFallback.ensureAsync(c);
                    break;
                case ACT_KICK:
                    callStatic("BridgeWatchdogService",
                            "kick", c);
                    kickHelper(c);
                    BridgeTcpFallback.ensureAsync(c);
                    break;
                case ACT_BLOCKED_WIFI_OFF:
                    log(c, status);
                    break;
                case ACT_PROMPT_PAIR:
                    log(c, status);
                    maybePrompt(a, p);
                    break;
                default:
                    break;
            }
            syncProfileIntent(c);
        } catch (Throwable ignored) {
        }
    }

    private static void maybePrompt(
            final Activity a, SharedPreferences p) {
        try {
            long now = System.currentTimeMillis();
            if (!shouldPrompt(now,
                    p.getLong(KEY_PROMPT_AT, 0),
                    p.getBoolean(KEY_PROMPT_OFF,
                            false))) {
                return;
            }
            p.edit().putLong(KEY_PROMPT_AT, now).apply();
            new AlertDialog.Builder(a)
                    .setTitle("ADB bridge not set up")
                    .setMessage(
                            "The bridge can't start "
                            + "automatically on this "
                            + "install yet: its ADB key "
                            + "isn't paired (keys don't "
                            + "survive a reinstall).\n\n"
                            + "Pair once: Developer "
                            + "options → Wireless "
                            + "debugging → “Pair device "
                            + "with pairing code”, then "
                            + "enter the 6-digit code in "
                            + "Deep view. After that the "
                            + "bridge restarts itself.")
                    .setPositiveButton("Open Deep view",
                            new DialogInterface
                                    .OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d,
                                        int w) {
                                    try {
                                        Intent i = new Intent();
                                        i.setClassName(a,
                                                "app.control."
                                                + "launcher."
                                                + "DeepView"
                                                + "Activity");
                                        a.startActivity(i);
                                    } catch (Throwable t) {
                                        Toast.makeText(a,
                                                "Open Deep "
                                                + "view from "
                                                + "the ring",
                                                Toast.LENGTH_LONG)
                                                .show();
                                    }
                                }
                            })
                    .setNegativeButton("Not now", null)
                    .setNeutralButton("Don't ask again",
                            new DialogInterface
                                    .OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d,
                                        int w) {
                                    try {
                                        prefs(a).edit()
                                                .putBoolean(
                                                    KEY_PROMPT_OFF,
                                                    true)
                                                .apply();
                                    } catch (Throwable t) {
                                    }
                                }
                            })
                    .show();
        } catch (Throwable ignored) {
        }
    }
}
