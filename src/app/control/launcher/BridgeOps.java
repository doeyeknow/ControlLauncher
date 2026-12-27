/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.BooleanUtils;

public final class BridgeOps {
    public static final String ADB_WIFI_KEEPALIVE_PATH = "/data/local/tmp/adb-wifi-keepalive.sh";
    public static final String ADB_WIFI_KEEPALIVE_PID = "/data/local/tmp/adb-wifi-keepalive.pid";
    public static final String ADB_WIFI_KEEPALIVE_SCRIPT = "#!/system/bin/sh\nPIDFILE=/data/local/tmp/adb-wifi-keepalive.pid\nif [ -f \"$PIDFILE\" ]; then\n  OLDPID=$(cat \"$PIDFILE\" 2>/dev/null)\n  if [ -n \"$OLDPID\" ] && kill -0 \"$OLDPID\" 2>/dev/null; then\n    exit 0\n  fi\nfi\necho $$ > \"$PIDFILE\"\nwhile true; do\n  if [ \"$(getprop service.adb.tcp.port)\" != \"5555\" ]; then\n    setprop service.adb.tcp.port 5555\n  fi\n  sleep 30\ndone\n";
    public static final String[] APP_OP_MODE_WORDS;
    private static final Pattern CONFIG_KEY_PATTERN;
    public static final int COORD_SANITY_MAX = 8192;
    private static final Pattern CREATE_USER_OK;
    public static final String[] DUMPSYS_SERVICES;
    private static final int MAX_ECHO_CHARS = 300;
    private static final Pattern NAMESPACE_PATTERN;
    public static final long TRIM_CACHES_TARGET_BYTES = 1073741824;
    private static final Pattern USER_LINE;
    private static final Pattern WIFI_LINE;
    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$");
    private static final Pattern CLASS_SEGMENT = Pattern.compile("^[A-Za-z_$][A-Za-z0-9_$]*$");
    private static final Pattern REPACK_PATH = Pattern.compile("^/(storage/emulated/0|sdcard)/Download/Control Repack/[A-Za-z0-9._-]+(/[A-Za-z0-9._-]+)?\\.apk$");
    private static final Pattern SIZE_LINE = Pattern.compile("(Physical|Override) size:\\s*(\\d+)x(\\d+)");
    private static final Pattern DENSITY_LINE = Pattern.compile("(Physical|Override) density:\\s*(\\d+)");
    private static final Pattern OVERSCAN_TUPLE = Pattern.compile("(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)");
    private static final Pattern OVERSCAN_NAMED = Pattern.compile("left[=:]\\s*(\\d+).*?top[=:]\\s*(\\d+).*?right[=:]\\s*(\\d+).*?bottom[=:]\\s*(\\d+)", 34);
    public static final SettingDef[] SETTINGS = {new SettingDef("system", "font_scale", "Font scale", "float", 0.85d, 1.3d, null, new String[][]{new String[]{"Smaller", "0.85"}, new String[]{"Default", "1.0"}, new String[]{"Larger", "1.15"}, new String[]{"Largest", "1.3"}}), new SettingDef("global", "window_animation_scale", "Window animation speed", "float", 0.0d, 10.0d, null, new String[][]{new String[]{"Off", "0"}, new String[]{"Half speed", "0.5"}, new String[]{"Normal", "1"}, new String[]{"Double", "2"}}), new SettingDef("global", "transition_animation_scale", "Transition animation speed", "float", 0.0d, 10.0d, null, new String[][]{new String[]{"Off", "0"}, new String[]{"Half speed", "0.5"}, new String[]{"Normal", "1"}, new String[]{"Double", "2"}}), new SettingDef("global", "animator_duration_scale", "Animator duration", "float", 0.0d, 10.0d, null, new String[][]{new String[]{"Off", "0"}, new String[]{"Half speed", "0.5"}, new String[]{"Normal", "1"}, new String[]{"Double", "2"}}), new SettingDef("system", "screen_off_timeout", "Screen timeout", "int", 15000.0d, 1800000.0d, null, new String[][]{new String[]{"30 seconds", "30000"}, new String[]{"1 minute", "60000"}, new String[]{"2 minutes", "120000"}, new String[]{"5 minutes", "300000"}, new String[]{"10 minutes", "600000"}, new String[]{"30 minutes", "1800000"}}), new SettingDef("system", "screen_brightness_mode", "Brightness mode", "enum", 0.0d, 0.0d, new String[]{"0", "1"}, new String[][]{new String[]{"Manual", "0"}, new String[]{"Automatic", "1"}}), new SettingDef("system", "screen_brightness", "Screen brightness", "int", 0.0d, 255.0d, null, new String[][]{new String[]{"Dim", "25"}, new String[]{"Low", "80"}, new String[]{"Medium", "140"}, new String[]{"Bright", "200"}, new String[]{"Max", "255"}}), new SettingDef("system", "screen_brightness_float", "Screen brightness (float)", "float", 0.0d, 1.0d, null, new String[][]{new String[]{"Off", "0.0"}, new String[]{"Dim", "0.1"}, new String[]{"Low", "0.3"}, new String[]{"Medium", "0.55"}, new String[]{"Bright", "0.8"}, new String[]{"Max", "1.0"}}), new SettingDef("global", AdbWifiBoot.SETTING, "Wireless debugging", "enum", 0.0d, 0.0d, new String[]{"0", "1"}, new String[][]{new String[]{"Off", "0"}, new String[]{"On", "1"}}), new SettingDef("global", "captive_portal_mode", "Captive portal mode", "enum", 0.0d, 0.0d, new String[]{"0", "1", "2"}, new String[][]{new String[]{"Disabled", "0"}, new String[]{"Prompt", "1"}, new String[]{"Avoid bad Wi-Fi", "2"}}), new SettingDef("system", "accelerometer_rotation", "Auto-rotate", "enum", 0.0d, 0.0d, new String[]{"0", "1"}, new String[][]{new String[]{"Off", "0"}, new String[]{"On", "1"}}), new SettingDef("system", "peak_refresh_rate", "Peak refresh rate", "float", 30.0d, 120.0d, null, new String[][]{new String[]{"60 Hz", "60"}, new String[]{"90 Hz", "90"}}), new SettingDef("system", "min_refresh_rate", "Min refresh rate", "float", 30.0d, 120.0d, null, new String[][]{new String[]{"60 Hz", "60"}, new String[]{"90 Hz", "90"}}), new SettingDef("secure", "doze_always_on", "Always-on display", "enum", 0.0d, 0.0d, new String[]{"0", "1"}, new String[][]{new String[]{"Off", "0"}, new String[]{"On", "1"}}), new SettingDef("global", "wifi_scan_always_enabled", "Wi-Fi always scanning", "enum", 0.0d, 0.0d, new String[]{"0", "1"}, new String[][]{new String[]{"Off", "0"}, new String[]{"On", "1"}}), new SettingDef("global", "ble_scan_always_enabled", "Bluetooth always scanning", "enum", 0.0d, 0.0d, new String[]{"0", "1"}, new String[][]{new String[]{"Off", "0"}, new String[]{"On", "1"}}), new SettingDef("secure", "location_mode", "Location mode", "enum", 0.0d, 0.0d, new String[]{"0", "1", "2", "3"}, new String[][]{new String[]{"Off", "0"}, new String[]{"Sensors only", "1"}, new String[]{"Battery saving", "2"}, new String[]{"High accuracy", "3"}}), new SettingDef("system", "haptic_feedback_enabled", "Haptic feedback", "enum", 0.0d, 0.0d, new String[]{"0", "1"}, new String[][]{new String[]{"Off", "0"}, new String[]{"On", "1"}})};
    public static final String[][] KEY_CODES = {new String[]{"Back", "4"}, new String[]{"Home", "3"}, new String[]{"Recents", "187"}, new String[]{"Volume up", "24"}, new String[]{"Volume down", "25"}, new String[]{"Power", "26"}, new String[]{"Sleep", "223"}, new String[]{"Play / pause", "85"}, new String[]{"Next track", "87"}, new String[]{"Previous track", "88"}, new String[]{"D-pad up", "19"}, new String[]{"D-pad down", "20"}, new String[]{"D-pad left", "21"}, new String[]{"D-pad right", "22"}, new String[]{"D-pad center", "23"}, new String[]{"Enter", "66"}};
    public static final int[] RECORD_SECONDS = {10, 30, 60};
    private static final Pattern STAGE_PATH = Pattern.compile("^/sdcard/Download/control-install-[A-Za-z0-9_-]+\\.apk$");
    public static final String[] DOZE_ACTIONS = {"force-idle", "force-inactive", "unforce", "step"};
    private static final Pattern DEVICE_IDLE_STATE = Pattern.compile("mState=([A-Z_]+)");
    private static final Pattern BATTERY_LEVEL = Pattern.compile("^\\s*level:\\s*(\\d+)", 8);
    private static final Pattern BATTERY_POWERED = Pattern.compile("^\\s*(AC|USB|Wireless) powered:\\s*(true|false)", 10);
    private static final Pattern BATTERY_STATUS = Pattern.compile("^\\s*status:\\s*(\\d+)", 8);
    public static final Map<String, Integer> STANDBY_BUCKETS = new LinkedHashMap();

    public static final class Outcome {
        public final String message;
        public final boolean ok;

        Outcome(boolean z, String str) {
            this.ok = z;
            this.message = str;
        }
    }

    static {
        STANDBY_BUCKETS.put("ACTIVE", 10);
        STANDBY_BUCKETS.put("WORKING_SET", 20);
        STANDBY_BUCKETS.put("FREQUENT", 30);
        STANDBY_BUCKETS.put("RARE", 40);
        STANDBY_BUCKETS.put("RESTRICTED", 50);
        NAMESPACE_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,63}$");
        CONFIG_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_][A-Za-z0-9_.\\-]{0,127}$");
        WIFI_LINE = Pattern.compile("(?i)\\bID\\s*[:=]\\s*(\\d+)\\b.*?\\bSSID\\s*[:=]\\s*\"?([^\",\\n]+)\"?");
        USER_LINE = Pattern.compile("UserInfo\\{(\\d+):([^:}]*):(\\d+)\\}\\s*(running)?");
        CREATE_USER_OK = Pattern.compile("created user id (\\d+)", 2);
        DUMPSYS_SERVICES = new String[]{"activity", "window", SceneStats.BATTERY, "wifi", "notification", "power", "package", "meminfo", "usagestats", "deviceidle", "jobscheduler"};
        APP_OP_MODE_WORDS = new String[]{"allow", "ignore", "deny", "default", "foreground"};
    }

    private BridgeOps() {
    }

    public static boolean hasErrorMarker(String str) {
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        return lowerCase.contains("error") || lowerCase.contains("exception") || lowerCase.contains("failure") || lowerCase.contains("permission denial") || lowerCase.contains("not allowed") || lowerCase.contains("unknown command") || lowerCase.contains("unknown package") || lowerCase.contains("denied") || lowerCase.contains("invalid");
    }

    static String cap(String str, int i) {
        if (str == null) {
            return "";
        }
        if (str.length() <= i) {
            return str;
        }
        return str.substring(0, i) + "…";
    }

    private static Outcome fail(String str, String str2) {
        String strTrim = str2 == null ? "" : str2.trim();
        if (strTrim.isEmpty()) {
            return new Outcome(false, "Android did not confirm the " + str + " — the tool printed nothing.");
        }
        return new Outcome(false, "Android did not confirm the " + str + ": " + cap(strTrim, 300));
    }

    public static String[] uninstallUserCommand(String str) {
        return new String[]{"/system/bin/pm", "uninstall", "--user", "0", str};
    }

    public static String[] installExistingCommand(String str) {
        return new String[]{"/system/bin/pm", "install-existing", "--user", "0", str};
    }

    public static String[] installApkCommand(String str) {
        return new String[]{"/system/bin/pm", "install", "-r", str};
    }

    public static String[] installMultipleCommand(List<String> list) {
        String[] strArr = new String[list.size() + 4];
        strArr[0] = "/system/bin/pm";
        strArr[1] = "install-multiple";
        strArr[2] = "-r";
        strArr[3] = "-d";
        for (int i = 0; i < list.size(); i++) {
            strArr[i + 4] = list.get(i);
        }
        return strArr;
    }

    public static boolean validateRepackApkPath(String str) {
        return (str == null || str.contains("..") || !REPACK_PATH.matcher(str).matches()) ? false : true;
    }

    public static String[] suspendCommand(String str, boolean z) {
        return new String[]{"/system/bin/pm", z ? "suspend" : "unsuspend", str};
    }

    public static String[] trimCachesCommand(long j) {
        return new String[]{"/system/bin/pm", "trim-caches", String.valueOf(j)};
    }

    public static String[] listPackagesCommand(boolean z) {
        if (z) {
            return new String[]{"/system/bin/pm", FinderChrome.VIEW_LIST, "packages", "-u"};
        }
        return new String[]{"/system/bin/pm", FinderChrome.VIEW_LIST, "packages"};
    }

    public static Outcome verifyUninstall(String str, int i) {
        if (str == null) {
            str = "";
        }
        if (i == 0 && str.contains("Success") && !str.contains("Failure")) {
            return new Outcome(true, "Success");
        }
        return fail("uninstall", str);
    }

    public static Outcome verifyInstallExisting(String str, int i) {
        if (str == null) {
            str = "";
        }
        if (i == 0 && str.contains("installed for user") && !str.contains("Failure")) {
            return new Outcome(true, firstLine(str));
        }
        return fail("restore", str);
    }

    public static Outcome verifyInstallApk(String str, int i) {
        if (str == null) {
            str = "";
        }
        if (i == 0 && str.contains("Success") && !str.contains("Failure")) {
            return new Outcome(true, "Success");
        }
        return fail("install", str);
    }

    public static Outcome verifySuspend(String str, int i, boolean z) {
        String strFirstLine;
        String str2 = z ? "suspend" : "unsuspend";
        String strTrim = str == null ? "" : str.trim();
        if (i == 0 && !hasErrorMarker(strTrim)) {
            if (strTrim.isEmpty()) {
                strFirstLine = "pm printed nothing and exited 0 — treated as applied; check the app's state to confirm.";
            } else {
                strFirstLine = firstLine(strTrim);
            }
            return new Outcome(true, strFirstLine);
        }
        return fail(str2, strTrim);
    }

    public static Outcome verifyTrimCaches(String str, int i) {
        String strTrim = str == null ? "" : str.trim();
        if (i == 0 && !hasErrorMarker(strTrim)) {
            return new Outcome(true, strTrim.isEmpty() ? "Cache trim ran." : firstLine(strTrim));
        }
        return fail("cache trim", strTrim);
    }

    public static Set<String> parsePackageList(String str) {
        HashSet hashSet = new HashSet();
        if (str == null) {
            return hashSet;
        }
        for (String str2 : str.split("\\n")) {
            String strTrim = str2.trim();
            if (strTrim.startsWith("package:")) {
                String strTrim2 = strTrim.substring("package:".length()).trim();
                if (PACKAGE_PATTERN.matcher(strTrim2).matches()) {
                    hashSet.add(strTrim2);
                }
            }
        }
        return hashSet;
    }

    public static List<String> removedPackages(String str, String str2) {
        Set<String> packageList = parsePackageList(str);
        Set<String> packageList2 = parsePackageList(str2);
        ArrayList arrayList = new ArrayList();
        for (String str3 : packageList2) {
            if (!packageList.contains(str3)) {
                arrayList.add(str3);
            }
        }
        Collections.sort(arrayList);
        return arrayList;
    }

    private static String firstLine(String str) {
        String strTrim = str.trim();
        int iIndexOf = strTrim.indexOf(10);
        if (iIndexOf >= 0) {
            strTrim = strTrim.substring(0, iIndexOf);
        }
        return cap(strTrim, 300);
    }

    public static final class WmValue {
        public final String override;
        public final String physical;
        public final String raw;

        WmValue(String str, String str2, String str3) {
            this.physical = str;
            this.override = str2;
            this.raw = str3;
        }
    }

    public static String[] wmSizeGetCommand() {
        return new String[]{"/system/bin/wm", FinderChrome.SORT_SIZE};
    }

    public static String[] wmSizeSetCommand(int i, int i2) {
        return new String[]{"/system/bin/wm", FinderChrome.SORT_SIZE, i + "x" + i2};
    }

    public static String[] wmSizeResetCommand() {
        return new String[]{"/system/bin/wm", FinderChrome.SORT_SIZE, "reset"};
    }

    public static String[] wmDensityGetCommand() {
        return new String[]{"/system/bin/wm", "density"};
    }

    public static String[] wmDensitySetCommand(int i) {
        return new String[]{"/system/bin/wm", "density", String.valueOf(i)};
    }

    public static String[] wmDensityResetCommand() {
        return new String[]{"/system/bin/wm", "density", "reset"};
    }

    public static String[] wmOverscanGetCommand() {
        return new String[]{"/system/bin/wm", "overscan"};
    }

    public static String[] wmOverscanSetCommand(int i, int i2, int i3, int i4) {
        return new String[]{"/system/bin/wm", "overscan", i + "," + i2 + "," + i3 + "," + i4};
    }

    public static String[] wmOverscanResetCommand() {
        return new String[]{"/system/bin/wm", "overscan", "reset"};
    }

    public static boolean validDensity(int i) {
        return i >= 120 && i <= 640;
    }

    public static boolean validSize(int i, int i2) {
        return i >= 240 && i <= 4096 && i2 >= 240 && i2 <= 4096;
    }

    public static boolean validOverscan(int i, int i2, int i3, int i4) {
        return i >= -500 && i <= 500 && i2 >= -500 && i2 <= 500 && i3 >= -500 && i3 <= 500 && i4 >= -500 && i4 <= 500;
    }

    public static WmValue parseWmSize(String str) {
        String strTrim = str == null ? "" : str.trim();
        Matcher matcher = SIZE_LINE.matcher(strTrim);
        String str2 = null;
        String str3 = null;
        while (matcher.find()) {
            String str4 = matcher.group(2) + "x" + matcher.group(3);
            if ("Physical".equals(matcher.group(1))) {
                str2 = str4;
            } else {
                str3 = str4;
            }
        }
        return new WmValue(str2, str3, strTrim);
    }

    public static WmValue parseWmDensity(String str) {
        String strTrim = str == null ? "" : str.trim();
        Matcher matcher = DENSITY_LINE.matcher(strTrim);
        String strGroup = null;
        String strGroup2 = null;
        while (matcher.find()) {
            if ("Physical".equals(matcher.group(1))) {
                strGroup = matcher.group(2);
            } else {
                strGroup2 = matcher.group(2);
            }
        }
        return new WmValue(strGroup, strGroup2, strTrim);
    }

    public static WmValue parseWmOverscan(String str) {
        String strTrim = str == null ? "" : str.trim();
        Matcher matcher = OVERSCAN_TUPLE.matcher(strTrim);
        if (matcher.find()) {
            return new WmValue(matcher.group(1) + "," + matcher.group(2) + "," + matcher.group(3) + "," + matcher.group(4), null, strTrim);
        }
        Matcher matcher2 = OVERSCAN_NAMED.matcher(strTrim);
        if (matcher2.find()) {
            return new WmValue(matcher2.group(1) + "," + matcher2.group(2) + "," + matcher2.group(3) + "," + matcher2.group(4), null, strTrim);
        }
        return new WmValue(null, null, strTrim);
    }

    public static Outcome verifyWmSet(WmValue wmValue, String str, String str2) {
        String str3;
        if (wmValue != null && str.equals(wmValue.override)) {
            return new Outcome(true, "Now " + str + " (override).");
        }
        if (wmValue != null && wmValue.override == null && str.equals(wmValue.physical)) {
            return new Outcome(true, "Now " + str + " (no override — matches the physical value).");
        }
        if (wmValue == null || wmValue.raw.isEmpty()) {
            str3 = ".";
        } else {
            str3 = ": " + cap(wmValue.raw, 300);
        }
        return new Outcome(false, "Android did not confirm the new " + str2 + " — the re-read did not show " + str + str3);
    }

    public static Outcome verifyOverscanSet(String str, int i) {
        String str2;
        if (i == 0 && !hasErrorMarker(str)) {
            String strTrim = str == null ? "" : str.trim();
            if (strTrim.isEmpty()) {
                str2 = "Overscan command ran.";
            } else {
                str2 = "Overscan set. Re-read: " + firstLine(strTrim);
            }
            return new Outcome(true, str2);
        }
        return fail("overscan change", str);
    }

    public static String wmDisplay(WmValue wmValue, String str) {
        if (wmValue == null || wmValue.physical == null) {
            return str;
        }
        if (wmValue.override == null) {
            return wmValue.physical;
        }
        return wmValue.override + " (override; physical " + wmValue.physical + ")";
    }

    public static String[] grantWriteSecureSettingsCommand() {
        return new String[]{"/system/bin/pm", "grant", ProtectedOverride.OWN_PACKAGE, "android.permission.WRITE_SECURE_SETTINGS"};
    }

    public static String[] adbWifiKeepaliveStartCommand() {
        return new String[]{"/system/bin/sh", "-c", "nohup sh /data/local/tmp/adb-wifi-keepalive.sh >/dev/null 2>&1 &"};
    }

    public static final class SettingDef {
        public final String[] allowed;
        public final String key;
        public final String kind;
        public final String label;
        public final double max;
        public final double min;
        public final String namespace;
        public final String[][] presets;

        SettingDef(String str, String str2, String str3, String str4, double d, double d2, String[] strArr, String[][] strArr2) {
            this.namespace = str;
            this.key = str2;
            this.label = str3;
            this.kind = str4;
            this.min = d;
            this.max = d2;
            this.allowed = strArr;
            this.presets = strArr2;
        }
    }

    public static SettingDef findSetting(String str, String str2) {
        if (str == null || str2 == null) {
            return null;
        }
        for (SettingDef settingDef : SETTINGS) {
            if (settingDef.namespace.equals(str) && settingDef.key.equals(str2)) {
                return settingDef;
            }
        }
        return null;
    }

    public static String[] settingsGetCommand(SettingDef settingDef) {
        return new String[]{"/system/bin/settings", "get", settingDef.namespace, settingDef.key};
    }

    public static String[] settingsPutCommand(SettingDef settingDef, String str) {
        return new String[]{"/system/bin/settings", "put", settingDef.namespace, settingDef.key, str};
    }

    public static String validateSettingValue(SettingDef settingDef, String str) {
        if (settingDef == null) {
            return "Setting is not on the bridge allowlist.";
        }
        if (str == null) {
            return "No value was given.";
        }
        String strTrim = str.trim();
        if ("enum".equals(settingDef.kind)) {
            for (String str2 : settingDef.allowed) {
                if (str2.equals(strTrim)) {
                    return null;
                }
            }
            return "Value is not one of the allowed choices.";
        }
        if ("int".equals(settingDef.kind)) {
            try {
                double d = Long.parseLong(strTrim);
                if (d < settingDef.min || d > settingDef.max) {
                    return "Value is outside the allowed range.";
                }
                return null;
            } catch (Exception e) {
                return "Value must be a whole number.";
            }
        }
        try {
            double d2 = Double.parseDouble(strTrim);
            if (Double.isNaN(d2) || Double.isInfinite(d2) || d2 < settingDef.min || d2 > settingDef.max) {
                return "Value is outside the allowed range.";
            }
            return null;
        } catch (Exception e2) {
            return "Value must be a number.";
        }
    }

    public static boolean settingReadbackMatches(SettingDef settingDef, String str, String str2) {
        if (settingDef == null || str == null || str2 == null) {
            return false;
        }
        String strTrim = str.trim();
        if ("null".equals(strTrim) || strTrim.isEmpty()) {
            return false;
        }
        if ("float".equals(settingDef.kind)) {
            try {
                return Math.abs(Double.parseDouble(strTrim) - Double.parseDouble(str2.trim())) < 0.001d;
            } catch (Exception e) {
                return false;
            }
        }
        return strTrim.equals(str2.trim());
    }

    public static String settingDisplay(SettingDef settingDef, String str) {
        if (str == null) {
            return "not set";
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty() || "null".equals(strTrim)) {
            return "not set";
        }
        if (settingDef != null && settingDef.presets != null) {
            for (String[] strArr : settingDef.presets) {
                if (settingReadbackMatches(settingDef, strTrim, strArr[1])) {
                    return strArr[0];
                }
            }
        }
        return strTrim;
    }

    public static String[] nightModeGetCommand() {
        return new String[]{"/system/bin/cmd", "uimode", "night"};
    }

    public static String[] nightModeSetCommand(String str) {
        return new String[]{"/system/bin/cmd", "uimode", "night", str};
    }

    public static boolean validNightMode(String str) {
        return BooleanUtils.YES.equals(str) || BooleanUtils.NO.equals(str) || "auto".equals(str);
    }

    public static String parseNightMode(String str) {
        if (str == null) {
            return null;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        if (lowerCase.contains("auto")) {
            return "auto";
        }
        if (lowerCase.contains(BooleanUtils.YES)) {
            return BooleanUtils.YES;
        }
        if (!lowerCase.contains(BooleanUtils.NO)) {
            return null;
        }
        return BooleanUtils.NO;
    }

    public static String nightModeDisplay(String str) {
        if (BooleanUtils.YES.equals(str)) {
            return "Night";
        }
        if (BooleanUtils.NO.equals(str)) {
            return "Day";
        }
        return "auto".equals(str) ? "Automatic" : "unknown";
    }

    public static boolean validKeyCode(int i) {
        for (String[] strArr : KEY_CODES) {
            if (Integer.parseInt(strArr[1]) == i) {
                return true;
            }
        }
        return false;
    }

    public static String keyLabel(int i) {
        for (String[] strArr : KEY_CODES) {
            if (Integer.parseInt(strArr[1]) == i) {
                return strArr[0];
            }
        }
        return null;
    }

    public static String[] keyEventCommand(int i) {
        return new String[]{"/system/bin/input", "keyevent", String.valueOf(i)};
    }

    public static String[] shiftEnterCommand() {
        return new String[]{"/system/bin/input", "keycombination", "59", "66"};
    }

    public static String[] tapCommand(int i, int i2) {
        return new String[]{"/system/bin/input", "tap", String.valueOf(i), String.valueOf(i2)};
    }

    public static String[] swipeCommand(int i, int i2, int i3, int i4, int i5) {
        return new String[]{"/system/bin/input", "swipe", String.valueOf(i), String.valueOf(i2), String.valueOf(i3), String.valueOf(i4), String.valueOf(i5)};
    }

    public static String[] inputTextCommand(String str) {
        return new String[]{"/system/bin/input", "text", str};
    }

    public static boolean validCoord(int i, int i2) {
        return i >= 0 && i < i2;
    }

    public static boolean validSwipeDuration(int i) {
        return i >= 100 && i <= 5000;
    }

    public static String escapeInputText(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(str.length());
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt == '%') {
                sb.append("%%");
            } else if (cCharAt == ' ') {
                sb.append("%s");
            } else if (cCharAt >= ' ' && cCharAt != 127) {
                sb.append(cCharAt);
            }
        }
        return sb.toString();
    }

    public static boolean validEscapedText(String str) {
        if (str == null || str.isEmpty() || str.length() > 2000) {
            return false;
        }
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt < ' ' || cCharAt == 127) {
                return false;
            }
        }
        return true;
    }

    public static Outcome verifyInput(String str, int i, String str2) {
        if (i == 0 && !hasErrorMarker(str)) {
            return new Outcome(true, str2 + " sent.");
        }
        return fail(str2.toLowerCase(Locale.ROOT), str);
    }

    public static String[] screencapCommand() {
        return new String[]{"/system/bin/screencap", "-p"};
    }

    public static boolean validRecordSeconds(int i) {
        for (int i2 : RECORD_SECONDS) {
            if (i2 == i) {
                return true;
            }
        }
        return false;
    }

    public static String[] screenrecordCommand(int i, String str) {
        return new String[]{"/system/bin/screenrecord", "--time-limit", String.valueOf(i), str};
    }

    public static String recordingPath(long j) {
        return "/sdcard/Movies/control-record-" + j + ".mp4";
    }

    public static String bugreportPath(long j) {
        return "/sdcard/Download/control-bugreport-" + j + ".txt";
    }

    public static String[] bugreportCommand() {
        return new String[]{"/system/bin/bugreport"};
    }

    public static boolean validateApkStagePath(String str) {
        return str != null && STAGE_PATH.matcher(str).matches();
    }

    public static String stageFileName(String str) {
        return "control-install-" + str + ".apk";
    }

    public static boolean validDozeAction(String str) {
        for (String str2 : DOZE_ACTIONS) {
            if (str2.equals(str)) {
                return true;
            }
        }
        return false;
    }

    public static String[] dozeCommand(String str) {
        return new String[]{"/system/bin/dumpsys", "deviceidle", str};
    }

    public static String[] deviceIdleStateCommand() {
        return new String[]{"/system/bin/dumpsys", "deviceidle"};
    }

    public static String parseDeviceIdleState(String str) {
        if (str == null) {
            return null;
        }
        Matcher matcher = DEVICE_IDLE_STATE.matcher(str);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    public static Outcome verifyDoze(String str, int i, String str2, String str3) {
        if (i == 0 && !hasErrorMarker(str)) {
            return new Outcome(true, "Doze " + str2 + " ran." + (str3 == null ? "" : " State now: " + str3 + "."));
        }
        return fail("doze " + str2, str);
    }

    public static String[] batterySetLevelCommand(int i) {
        return new String[]{"/system/bin/dumpsys", SceneStats.BATTERY, "set", "level", String.valueOf(i)};
    }

    public static String[] batteryUnplugCommand() {
        return new String[]{"/system/bin/dumpsys", SceneStats.BATTERY, "unplug"};
    }

    public static String[] batteryResetCommand() {
        return new String[]{"/system/bin/dumpsys", SceneStats.BATTERY, "reset"};
    }

    public static String[] batteryGetCommand() {
        return new String[]{"/system/bin/dumpsys", SceneStats.BATTERY};
    }

    public static boolean validBatteryLevel(int i) {
        return i >= 0 && i <= 100;
    }

    public static final class BatteryInfo {
        public final int level;
        public final Boolean powered;
        public final String status;

        BatteryInfo(int i, Boolean bool, String str) {
            this.level = i;
            this.powered = bool;
            this.status = str;
        }
    }

    public static BatteryInfo parseBattery(String str) {
        int i;
        String str2 = null;
        if (str == null) {
            return new BatteryInfo(-1, null, null);
        }
        Matcher matcher = BATTERY_LEVEL.matcher(str);
        if (matcher.find()) {
            try {
                i = Integer.parseInt(matcher.group(1));
            } catch (Exception e) {
                i = -1;
            }
        } else {
            i = -1;
        }
        Matcher matcher2 = BATTERY_POWERED.matcher(str);
        Boolean boolValueOf = null;
        while (true) {
            boolean z = false;
            if (!matcher2.find()) {
                break;
            }
            boolean z2 = Boolean.parseBoolean(matcher2.group(2).toLowerCase(Locale.ROOT));
            if (boolValueOf == null) {
                z = z2;
            } else if (boolValueOf.booleanValue() || z2) {
                z = true;
            }
            boolValueOf = Boolean.valueOf(z);
        }
        Matcher matcher3 = BATTERY_STATUS.matcher(str);
        if (matcher3.find()) {
            switch (matcher3.group(1)) {
                case "1":
                    str2 = "Unknown";
                    break;
                case "2":
                    str2 = "Charging";
                    break;
                case "3":
                    str2 = "Discharging";
                    break;
                case "4":
                    str2 = "Not charging";
                    break;
                case "5":
                    str2 = "Full";
                    break;
                default:
                    str2 = "Status " + matcher3.group(1);
                    break;
            }
        }
        return new BatteryInfo(i, boolValueOf, str2);
    }

    public static String batteryDisplay(BatteryInfo batteryInfo) {
        if (batteryInfo == null) {
            return "Battery state could not be read.";
        }
        StringBuilder sb = new StringBuilder();
        if (batteryInfo.level >= 0) {
            sb.append("Level ").append(batteryInfo.level).append("%");
        }
        if (batteryInfo.status != null) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(batteryInfo.status);
        }
        if (batteryInfo.powered != null) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(batteryInfo.powered.booleanValue() ? "Plugged in" : "On battery");
        }
        return sb.length() > 0 ? sb.toString() : "Battery state could not be read.";
    }

    public static Outcome verifyBatteryLevel(BatteryInfo batteryInfo, int i) {
        if (batteryInfo != null && batteryInfo.level == i) {
            return new Outcome(true, "Battery level now reads " + i + "% (simulated — Reset returns to the real battery).");
        }
        return new Outcome(false, "Android did not confirm the simulated level — the re-read did not show " + i + "%.");
    }

    public static String[] standbyGetCommand(String str) {
        return new String[]{"/system/bin/am", "get-standby-bucket", str};
    }

    public static String[] standbySetCommand(String str, String str2) {
        return new String[]{"/system/bin/am", "set-standby-bucket", str, str2.toLowerCase(Locale.ROOT)};
    }

    public static String parseStandbyBucket(String str) {
        if (str == null) {
            return null;
        }
        Matcher matcher = Pattern.compile("\\b(10|20|30|40|50)\\b").matcher(str);
        if (matcher.find()) {
            int i = Integer.parseInt(matcher.group(1));
            for (Map.Entry<String, Integer> entry : STANDBY_BUCKETS.entrySet()) {
                if (entry.getValue().intValue() == i) {
                    return entry.getKey();
                }
            }
        }
        String upperCase = str.toUpperCase(Locale.ROOT);
        for (String str2 : STANDBY_BUCKETS.keySet()) {
            if (upperCase.contains(str2)) {
                return str2;
            }
        }
        return null;
    }

    public static boolean validJobId(String str) {
        if (str == null) {
            return false;
        }
        try {
            long j = Long.parseLong(str.trim());
            return j >= 0 && j <= 2147483647L;
        } catch (Exception e) {
            return false;
        }
    }

    public static String[] runJobCommand(String str, int i) {
        return new String[]{"/system/bin/cmd", "jobscheduler", "run", "-f", str, String.valueOf(i)};
    }

    public static Outcome verifyRunJob(String str, int i) {
        String strTrim = str == null ? "" : str.trim();
        if (i == 0 && !hasErrorMarker(strTrim)) {
            return new Outcome(true, strTrim.isEmpty() ? "Job run requested." : firstLine(strTrim));
        }
        return fail("job run", strTrim);
    }

    public static String[] deviceConfigListCommand(String str) {
        if (str == null || str.isEmpty()) {
            return new String[]{"/system/bin/cmd", "device_config", FinderChrome.VIEW_LIST};
        }
        return new String[]{"/system/bin/cmd", "device_config", FinderChrome.VIEW_LIST, str};
    }

    public static String[] deviceConfigGetCommand(String str, String str2) {
        return new String[]{"/system/bin/cmd", "device_config", "get", str, str2};
    }

    public static String[] deviceConfigPutCommand(String str, String str2, String str3) {
        return new String[]{"/system/bin/cmd", "device_config", "put", str, str2, str3};
    }

    public static boolean validNamespace(String str) {
        return str != null && NAMESPACE_PATTERN.matcher(str).matches();
    }

    public static boolean validConfigKey(String str) {
        return str != null && CONFIG_KEY_PATTERN.matcher(str).matches();
    }

    public static boolean validConfigValue(String str) {
        if (str == null || str.length() > 512) {
            return false;
        }
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt < ' ' || cCharAt == 127) {
                return false;
            }
        }
        return true;
    }

    public static boolean configReadbackMatches(String str, String str2) {
        if (str == null || str2 == null) {
            return false;
        }
        String strTrim = str.trim();
        return (strTrim.isEmpty() || "null".equals(strTrim) || !strTrim.equals(str2)) ? false : true;
    }

    public static String[] wifiListCommand() {
        return new String[]{"/system/bin/cmd", "wifi", "list-networks"};
    }

    public static String[] wifiForgetCommand(int i) {
        return new String[]{"/system/bin/cmd", "wifi", "forget-network", String.valueOf(i)};
    }

    public static boolean validNetworkId(String str) {
        if (str == null) {
            return false;
        }
        try {
            long j = Long.parseLong(str.trim());
            return j >= 0 && j <= 2147483647L;
        } catch (Exception e) {
            return false;
        }
    }

    public static final class WifiNetwork {
        public final int id;
        public final String ssid;

        WifiNetwork(int i, String str) {
            this.id = i;
            this.ssid = str;
        }
    }

    public static List<WifiNetwork> parseWifiNetworks(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        for (String str2 : str.split("\\n")) {
            Matcher matcher = WIFI_LINE.matcher(str2);
            if (matcher.find()) {
                try {
                    int i = Integer.parseInt(matcher.group(1));
                    String strTrim = matcher.group(2).trim();
                    if (!strTrim.isEmpty()) {
                        arrayList.add(new WifiNetwork(i, strTrim));
                    }
                } catch (Exception e) {
                }
            }
        }
        return arrayList;
    }

    public static Outcome verifyWifiForget(String str, int i) {
        String strTrim = str == null ? "" : str.trim();
        if (i == 0 && !hasErrorMarker(strTrim)) {
            return new Outcome(true, strTrim.isEmpty() ? "Forget command ran." : firstLine(strTrim));
        }
        return fail("forget network", strTrim);
    }

    public static String[] listUsersCommand() {
        return new String[]{"/system/bin/pm", FinderChrome.VIEW_LIST, "users"};
    }

    public static String[] createUserCommand(String str) {
        return new String[]{"/system/bin/pm", "create-user", str};
    }

    public static String[] removeUserCommand(int i) {
        return new String[]{"/system/bin/pm", "remove-user", String.valueOf(i)};
    }

    public static String[] currentUserCommand() {
        return new String[]{"/system/bin/am", "get-current-user"};
    }

    public static boolean validUserName(String str) {
        if (str == null) {
            return false;
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty() || strTrim.length() > 40 || strTrim.startsWith("-")) {
            return false;
        }
        for (int i = 0; i < strTrim.length(); i++) {
            char cCharAt = strTrim.charAt(i);
            if (cCharAt < ' ' || cCharAt == 127) {
                return false;
            }
        }
        return true;
    }

    public static final class UserInfo {
        public final int id;
        public final String name;
        public final boolean running;

        UserInfo(int i, String str, boolean z) {
            this.id = i;
            this.name = str;
            this.running = z;
        }
    }

    public static List<UserInfo> parseUsers(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        Matcher matcher = USER_LINE.matcher(str);
        while (matcher.find()) {
            boolean z = true;
            try {
                int i = Integer.parseInt(matcher.group(1));
                String strTrim = matcher.group(2).trim();
                if (matcher.group(4) == null) {
                    z = false;
                }
                if (strTrim.isEmpty()) {
                    strTrim = "User " + i;
                }
                arrayList.add(new UserInfo(i, strTrim, z));
            } catch (Exception e) {
            }
        }
        return arrayList;
    }

    public static int parseCreateUser(String str) {
        if (str == null) {
            return -1;
        }
        Matcher matcher = CREATE_USER_OK.matcher(str);
        if (!matcher.find()) {
            return -1;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (Exception e) {
            return -1;
        }
    }

    public static int parseCurrentUser(String str) {
        if (str == null) {
            return -1;
        }
        try {
            return Integer.parseInt(str.trim());
        } catch (Exception e) {
            return -1;
        }
    }

    public static String refuseRemoveUser(int i, int i2) {
        if (i == 0) {
            return "Refused: user 0 is the owner — it cannot be removed.";
        }
        if (i2 >= 0 && i == i2) {
            return "Refused: user " + i + " is the currently-running user.";
        }
        return null;
    }

    public static Outcome verifyRemoveUser(String str, int i) {
        if (str == null) {
            str = "";
        }
        if (i == 0 && str.contains("Success") && !str.contains("Failure")) {
            return new Outcome(true, firstLine(str));
        }
        return fail("remove user", str);
    }

    public static String resolveClassName(String str, String str2) {
        if (str2 == null) {
            return "";
        }
        if (!str2.startsWith(".")) {
            return str2;
        }
        if (str == null) {
            str = "";
        }
        return str + str2;
    }

    public static boolean validClassName(String str) {
        if (str == null || str.isEmpty() || str.length() > 512 || str.startsWith(".") || str.endsWith(".")) {
            return false;
        }
        for (String str2 : str.split("\\.", -1)) {
            if (!CLASS_SEGMENT.matcher(str2).matches()) {
                return false;
            }
        }
        return true;
    }

    public static String[] launchActivityCommand(String str, String str2) {
        return new String[]{"/system/bin/am", "start", "-n", str + SharePayload.PAGE_PATH + str2};
    }

    public static String[] helperStartCommand(int i) {
        return new String[]{"/system/bin/sh", "-c", "CP=$(pm path app.control.launcher | sed \"s/^package://\" | tr \"\\n\" \":\"); CP=${CP%:}; for p in $(pidof app_process 2>/dev/null); do if tr '\\0' ' ' </proc/$p/cmdline 2>/dev/null | grep -q PrivilegedHelperMain; then kill $p 2>/dev/null; fi; done; CLASSPATH=\"$CP\" nohup setsid app_process /system/bin app.control.launcher.PrivilegedHelperMain " + i + " >/data/local/tmp/control-helper.log 2>&1 </dev/null & echo helper-started"};
    }

    public static Outcome verifyAmStart(String str, int i) {
        if (str == null) {
            str = "";
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        if (i == 0 && !lowerCase.contains("error") && !lowerCase.contains("exception")) {
            if (str.contains("Starting: Intent")) {
                return new Outcome(true, firstLine(str));
            }
            if (lowerCase.contains("delivered to currently running top-most instance")) {
                return new Outcome(true, "Already running — brought to the front: " + firstLine(str));
            }
        }
        return fail("launch", str);
    }

    public static boolean validDumpsysService(String str) {
        if (str == null) {
            return false;
        }
        for (String str2 : DUMPSYS_SERVICES) {
            if (str2.equals(str)) {
                return true;
            }
        }
        return false;
    }

    public static String[] dumpsysCommand(String str) {
        return new String[]{"/system/bin/dumpsys", str};
    }

    public static boolean validPackage(String str) {
        return str != null && PACKAGE_PATTERN.matcher(str).matches();
    }

    public static String parseAppOpMode(String str, String str2) {
        if (str == null || str2 == null || str2.isEmpty()) {
            return null;
        }
        for (String str3 : str.split("\\n")) {
            String strTrim = str3.trim();
            if (strTrim.startsWith("Uid mode:")) {
                strTrim = strTrim.substring("Uid mode:".length()).trim();
            }
            if (strTrim.startsWith(str2 + ":")) {
                String strTrim2 = strTrim.substring(str2.length() + 1).trim();
                int length = strTrim2.length();
                for (int i = 0; i < strTrim2.length(); i++) {
                    char cCharAt = strTrim2.charAt(i);
                    if (cCharAt == ';' || cCharAt == ' ' || cCharAt == '\t') {
                        length = i;
                        break;
                    }
                }
                String strSubstring = strTrim2.substring(0, length);
                for (String str4 : APP_OP_MODE_WORDS) {
                    if (str4.equals(strSubstring)) {
                        return strSubstring;
                    }
                }
                return null;
            }
        }
        return null;
    }

    public static final class WmState {
        public final String densityOverride;
        public final String densityPhysical;
        public final String overscan;
        public final String sizeOverride;
        public final String sizePhysical;

        WmState(String str, String str2, String str3, String str4, String str5) {
            this.sizePhysical = str;
            this.sizeOverride = str2;
            this.densityPhysical = str3;
            this.densityOverride = str4;
            this.overscan = str5;
        }

        public boolean hasOverride() {
            return ((this.sizeOverride == null || this.sizeOverride.isEmpty()) && (this.densityOverride == null || this.densityOverride.isEmpty()) && (this.overscan == null || "0,0,0,0".equals(this.overscan))) ? false : true;
        }
    }

    public static String composeWmState(WmValue wmValue, WmValue wmValue2, WmValue wmValue3) {
        StringBuilder sb = new StringBuilder();
        sb.append("sizePhysical=").append(wmValue == null ? "" : emptyForNull(wmValue.physical));
        sb.append("\nsizeOverride=").append(wmValue == null ? "" : emptyForNull(wmValue.override));
        sb.append("\ndensityPhysical=").append(wmValue2 == null ? "" : emptyForNull(wmValue2.physical));
        sb.append("\ndensityOverride=").append(wmValue2 == null ? "" : emptyForNull(wmValue2.override));
        sb.append("\noverscan=").append(wmValue3 != null ? emptyForNull(wmValue3.physical) : "");
        return sb.toString();
    }

    private static String emptyForNull(String str) {
        return str == null ? "" : str;
    }

    public static WmState parseWmState(String str) {
        Map<String, String> keyValues = parseKeyValues(str);
        return new WmState(nullForEmpty(keyValues.get("sizePhysical")), nullForEmpty(keyValues.get("sizeOverride")), nullForEmpty(keyValues.get("densityPhysical")), nullForEmpty(keyValues.get("densityOverride")), nullForEmpty(keyValues.get("overscan")));
    }

    private static String nullForEmpty(String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        return str;
    }

    public static Map<String, String> parseKeyValues(String str) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (str == null) {
            return linkedHashMap;
        }
        for (String str2 : str.split("\\n")) {
            int iIndexOf = str2.indexOf(61);
            if (iIndexOf > 0) {
                linkedHashMap.put(str2.substring(0, iIndexOf).trim(), str2.substring(iIndexOf + 1).trim());
            }
        }
        return linkedHashMap;
    }

    public static final class LongTaskStatus {
        public final String path;
        public final long size;
        public final String state;

        LongTaskStatus(String str, String str2, long j) {
            this.state = str;
            this.path = str2;
            this.size = j;
        }

        public boolean isRunning() {
            return "RUNNING".equals(this.state);
        }

        public boolean exists() {
            return !"NONE".equals(this.state);
        }
    }

    public static LongTaskStatus parseLongTaskStatus(String str) {
        long j = -1;
        if (str == null || str.trim().isEmpty()) {
            return new LongTaskStatus("NONE", null, -1L);
        }
        String[] strArrSplit = str.split("\\n", 2);
        String strTrim = strArrSplit[0].trim();
        String str2 = ("RUNNING".equals(strTrim) || "FINISHED".equals(strTrim)) ? strTrim : "NONE";
        Map keyValues = strArrSplit.length > 1 ? parseKeyValues(strArrSplit[1]) : new LinkedHashMap();
        String strNullForEmpty = nullForEmpty((String) keyValues.get("path"));
        String str3 = (String) keyValues.get(FinderChrome.SORT_SIZE);
        if (str3 != null) {
            try {
                j = Long.parseLong(str3);
            } catch (Exception e) {
            }
        }
        return new LongTaskStatus(str2, strNullForEmpty, j);
    }

    public static String composeLongTaskStatus(String str, String str2, long j) {
        if (str2 == null) {
            str2 = "";
        }
        return str + "\npath=" + str2 + "\nsize=" + j;
    }

    public static String humanSize(long j) {
        if (j < 0) {
            return "unknown size";
        }
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        return j < FileUtils.ONE_MB ? String.format(Locale.ROOT, "%.0f KB", Double.valueOf(j / 1024.0d)) : String.format(Locale.ROOT, "%.1f MB", Double.valueOf(j / 1048576.0d));
    }
}
