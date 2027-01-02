/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class ShellBridgeClient {

    public static final class Response {
        public final int bridgePid;
        public final int bridgeUid;
        public final int bridgeVersion;
        public final String data;
        public final String error;
        public final boolean ok;
        public final String text;
        public final String transport;

        Response(boolean z, String str, String str2, int i, int i2, String str3, int i3) {
            this(z, str, str2, i, i2, str3, i3, "");
        }

        Response(boolean z, String str, String str2, int i, int i2, String str3, int i3, String str4) {
            this.ok = z;
            this.text = str == null ? "" : str;
            this.error = str2 == null ? "" : str2;
            this.bridgeUid = i;
            this.bridgePid = i2;
            this.transport = str3 == null ? "" : str3;
            this.bridgeVersion = i3;
            this.data = str4 == null ? "" : str4;
        }
    }

    private ShellBridgeClient() {
    }

    public static String token(Context context) {
        String string = Prefs.get(context).getString(Prefs.KEY_BRIDGE_TOKEN, "");
        if (string != null && string.length() >= 32) {
            return string;
        }
        byte[] bArr = new byte[24];
        new SecureRandom().nextBytes(bArr);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 24; i++) {
            sb.append(String.format("%02x", Byte.valueOf(bArr[i])));
        }
        String string2 = sb.toString();
        Prefs.get(context).edit().putString(Prefs.KEY_BRIDGE_TOKEN, string2).apply();
        return string2;
    }

    public static String shellStarterCommand(Context context) {
        return "CP=$(pm path app.control.launcher | sed \"s/^package://\" | tr \"\\n\" \":\"); CP=${CP%:}; APP_UID=$(cmd package list packages -U app.control.launcher | sed \"s/.*uid://\"); CLASSPATH=\"$CP\" nohup setsid app_process /system/bin app.control.launcher.ShellBridgeMain \"$APP_UID\" \"" + token(context) + "\" >/data/local/tmp/control-bridge.log 2>&1 </dev/null &";
    }

    public static String starterCommand(Context context) {
        return "adb shell '" + shellStarterCommand(context) + "'";
    }

    public static Response ping(Context context) {
        return request(context, "PING", null);
    }

    public static Response holdWatchStatus(Context context) {
        return request(context, "HOLD_WATCH_STATUS", null);
    }

    public static Response listDir(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put("path", str);
        } catch (Exception e) {
        }
        return request(context, "LIST_DIR", jSONObject);
    }

    public static Response processes(Context context) {
        return request(context, "PROCESSES", null);
    }

    public static Response processesDetail(Context context) {
        return request(context, "PROCESSES_DETAIL", null);
    }

    // 3.367 JDWP attach roads via the shell bridge.
    public static Response jdwpPid(Context context,
                                   String pkg) {
        JSONObject j = new JSONObject();
        try { j.put("package", pkg); }
        catch (Exception ignored) {}
        return request(context, "JDWP_PID", j);
    }

    public static Response jdwpRelay(Context context,
                                     int pid) {
        JSONObject j = new JSONObject();
        try { j.put("pid", pid); }
        catch (Exception ignored) {}
        return request(context, "JDWP_RELAY", j);
    }

    public static Response jdwpStop(Context context) {
        return request(context, "JDWP_STOP", null);
    }

    public static Response services(Context context) {
        return request(context, "SERVICES", null);
    }

    public static Response serviceList(Context context) {
        return request(context, "SERVICE_LIST", null);
    }

    public static Response logs(Context context, String str, int i) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put("query", str);
            jSONObject.put("maxLines", i);
        } catch (Exception e) {
        }
        return request(context, "LOGS", jSONObject);
    }

    public static Response grantPermission(Context context, String str, String str2) {
        return packagePermission(context, "GRANT_PERMISSION", str, str2);
    }

    public static Response revokePermission(Context context, String str, String str2) {
        return packagePermission(context, "REVOKE_PERMISSION", str, str2);
    }

    private static Response packagePermission(Context context, String str, String str2, String str3) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("package", str2);
            jSONObject.put("permission", str3);
        } catch (Exception e) {
        }
        return request(context, str, jSONObject);
    }

    public static Response setAppOp(Context context, String str, String str2, String str3) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("package", str);
            jSONObject.put("appOp", str2);
            jSONObject.put("mode", str3);
        } catch (Exception e) {
        }
        return request(context, "SET_APP_OP", jSONObject);
    }

    public static Response forceStop(Context context, String str) {
        return packageOnly(context, "FORCE_STOP", str);
    }

    public static Response clearAppData(Context context, String str) {
        return packageOnly(context, "CLEAR_APP_DATA", str);
    }

    public static Response setAppEnabled(Context context, String str, boolean z) {
        return setAppEnabled(context, str, z, false);
    }

    public static Response setAppEnabled(Context context, String str, boolean z, boolean z2) {
        JSONObject jSONObjectPackageParams = packageParams(str);
        try {
            jSONObjectPackageParams.put("enabled", z);
            jSONObjectPackageParams.put("override", z2);
        } catch (Exception e) {
        }
        return request(context, ProtectedOverride.OVERRIDE_OP, jSONObjectPackageParams);
    }

    public static Response setBackgroundData(Context context, String str, boolean z) {
        JSONObject jSONObjectPackageParams = packageParams(str);
        try {
            jSONObjectPackageParams.put("allowed", z);
        } catch (Exception e) {
        }
        return request(context, "SET_BACKGROUND_DATA", jSONObjectPackageParams);
    }

    public static Response setDeviceIdleWhitelist(Context context, String str, boolean z) {
        JSONObject jSONObjectPackageParams = packageParams(str);
        try {
            jSONObjectPackageParams.put("whitelisted", z);
        } catch (Exception e) {
        }
        return request(context, "SET_DEVICE_IDLE_WHITELIST", jSONObjectPackageParams);
    }

    public static Response setPrivateDns(Context context, String str, String str2) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("mode", str);
            if (str2 == null) {
                str2 = "";
            }
            jSONObject.put("hostname", str2);
        } catch (Exception e) {
        }
        return request(context, "SET_PRIVATE_DNS", jSONObject);
    }

    public static Response setLauncherSetting(Context context, String str, String str2) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("setting", str);
            jSONObject.put("value", str2);
        } catch (Exception e) {
        }
        return request(context, ChangeJournal.OP_LAUNCHER_SETTING, jSONObject);
    }

    public static Response stopBridge(Context context) {
        return request(context, "STOP_BRIDGE", null);
    }

    public static Response setWifi(Context context, boolean z) {
        return radio(context, "SET_WIFI", z);
    }

    public static Response setMobileData(Context context, boolean z) {
        return radio(context, "SET_MOBILE_DATA", z);
    }

    public static Response setBluetooth(Context context, boolean z) {
        return radio(context, "SET_BLUETOOTH", z);
    }

    public static Response setNfc(Context context, boolean z) {
        return radio(context, "SET_NFC", z);
    }

    public static Response setAirplaneMode(Context context, boolean z) {
        return radio(context, "SET_AIRPLANE_MODE", z);
    }

    private static Response radio(Context context, String str, boolean z) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("enabled", z);
        } catch (Exception e) {
        }
        return request(context, str, jSONObject);
    }

    private static Response packageOnly(Context context, String str, String str2) {
        return request(context, str, packageParams(str2));
    }

    private static JSONObject packageParams(String str) {
        String strTrim = ""; // M2: catch road
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            strTrim = "";
        } else {
            try {
                strTrim = str.trim();
            } catch (Exception e) {
            }
        }
        try { jSONObject.put("package", strTrim); } catch (Exception e) { } // M2: put was outside try in jadx
        return jSONObject;
    }

    public static Response appOps(Context context, String str) {
        String strTrim = ""; // M2: catch road
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            strTrim = "";
        } else {
            try {
                strTrim = str.trim();
            } catch (Exception e) {
            }
        }
        try { jSONObject.put("package", strTrim); } catch (Exception e) { } // M2: put was outside try in jadx
        return request(context, "APPOPS", jSONObject);
    }

    public static Response uninstallUser(Context context, String str) {
        return packageOnly(context, "UNINSTALL_USER", str);
    }

    public static Response installExisting(Context context, String str) {
        return packageOnly(context, "INSTALL_EXISTING", str);
    }

    public static Response listRemoved(Context context) {
        return request(context, "LIST_REMOVED", null);
    }

    public static Response installApk(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put("path", str);
        } catch (Exception e) {
        }
        return request(context, "INSTALL_APK", jSONObject);
    }

    public static Response installMultiple(Context context, List<String> list) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("paths", String.join(StringUtils.LF, list));
        } catch (Exception e) {
        }
        return request(context, "INSTALL_MULTIPLE", jSONObject);
    }

    public static Response suspendApp(Context context, String str, boolean z) {
        return packageOnly(context, z ? "SUSPEND_APP" : "UNSUSPEND_APP", str);
    }

    public static Response trimCaches(Context context) {
        return request(context, "TRIM_CACHES", null);
    }

    public static Response wmGet(Context context) {
        return request(context, "WM_GET", null);
    }

    public static Response wmSetSize(Context context, int i, int i2) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("width", i);
            jSONObject.put("height", i2);
        } catch (Exception e) {
        }
        return request(context, "WM_SET_SIZE", jSONObject);
    }

    public static Response wmSetDensity(Context context, int i) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("density", i);
        } catch (Exception e) {
        }
        return request(context, "WM_SET_DENSITY", jSONObject);
    }

    public static Response wmSetOverscan(Context context, int i, int i2, int i3, int i4) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("left", i);
            jSONObject.put("top", i2);
            jSONObject.put("right", i3);
            jSONObject.put("bottom", i4);
        } catch (Exception e) {
        }
        return request(context, "WM_SET_OVERSCAN", jSONObject);
    }

    public static Response settingGet(Context context, String str, String str2) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("namespace", str);
            jSONObject.put("key", str2);
        } catch (Exception e) {
        }
        return request(context, "SETTING_GET", jSONObject);
    }

    public static Response settingPut(Context context, String str, String str2, String str3) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("namespace", str);
            jSONObject.put("key", str2);
            jSONObject.put("value", str3);
        } catch (Exception e) {
        }
        return request(context, ChangeJournal.OP_SETTING_PUT, jSONObject);
    }

    public static Response nightGet(Context context) {
        return request(context, "NIGHT_GET", null);
    }

    public static Response nightSet(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("mode", str);
        } catch (Exception e) {
        }
        return request(context, "NIGHT_SET", jSONObject);
    }

    public static Response installAdbWifiKeepalive(Context context) {
        return request(context, "ADB_WIFI_KEEPALIVE_INSTALL", new JSONObject());
    }

    public static Response tcpip5555(Context context) {
        return request(context, "ADB_TCPIP_5555", new JSONObject());
    }

    public static Response inputKey(Context context, int i) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("code", i);
        } catch (Exception e) {
        }
        return request(context, "INPUT_KEY", jSONObject);
    }

    public static Response inputShiftEnter(Context context) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("code", 66);
            jSONObject.put("shift", true);
        } catch (Exception e) {
        }
        return request(context, "INPUT_KEY", jSONObject);
    }

    public static Response inputTap(Context context, int i, int i2) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("x", i);
            jSONObject.put("y", i2);
        } catch (Exception e) {
        }
        return request(context, "INPUT_TAP", jSONObject);
    }

    public static Response inputSwipe(Context context, int i, int i2, int i3, int i4, int i5) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("x1", i);
            jSONObject.put("y1", i2);
            jSONObject.put("x2", i3);
            jSONObject.put("y2", i4);
            jSONObject.put("durationMs", i5);
        } catch (Exception e) {
        }
        return request(context, "INPUT_SWIPE", jSONObject);
    }

    public static Response inputText(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put("escaped", str);
        } catch (Exception e) {
        }
        return request(context, "INPUT_TEXT", jSONObject);
    }

    public static Response screenshot(Context context) {
        return request(context, "SCREENSHOT", null);
    }

    public static Response screenrecordStart(Context context, int i) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("seconds", i);
        } catch (Exception e) {
        }
        return request(context, "SCREENRECORD_START", jSONObject);
    }

    public static Response screenrecordStatus(Context context) {
        return request(context, "SCREENRECORD_STATUS", null);
    }

    public static Response screenrecordStop(Context context) {
        return request(context, "SCREENRECORD_STOP", null);
    }

    public static Response bugreportStart(Context context) {
        return request(context, "BUGREPORT_START", null);
    }

    public static Response bugreportStatus(Context context) {
        return request(context, "BUGREPORT_STATUS", null);
    }

    public static Response bugreportStop(Context context) {
        return request(context, "BUGREPORT_STOP", null);
    }

    public static Response doze(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("action", str);
        } catch (Exception e) {
        }
        return request(context, "DOZE", jSONObject);
    }

    public static Response deviceIdleState(Context context) {
        return request(context, "DEVICEIDLE_STATE", null);
    }

    public static Response batteryGet(Context context) {
        return request(context, "BATTERY_GET", null);
    }

    public static Response batterySetLevel(Context context, int i) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("level", i);
        } catch (Exception e) {
        }
        return request(context, "BATTERY_SET_LEVEL", jSONObject);
    }

    public static Response batteryUnplug(Context context) {
        return request(context, "BATTERY_UNPLUG", null);
    }

    public static Response batteryReset(Context context) {
        return request(context, "BATTERY_RESET", null);
    }

    public static Response standbyGet(Context context, String str) {
        return packageOnly(context, "STANDBY_GET", str);
    }

    public static Response standbySet(Context context, String str, String str2) {
        JSONObject jSONObjectPackageParams = packageParams(str);
        try {
            jSONObjectPackageParams.put("bucket", str2);
        } catch (Exception e) {
        }
        return request(context, "STANDBY_SET", jSONObjectPackageParams);
    }

    public static Response runJob(Context context, String str, String str2) {
        String strTrim = ""; // M2: catch road
        JSONObject jSONObjectPackageParams = packageParams(str);
        if (str2 == null) {
            strTrim = "";
        } else {
            try {
                strTrim = str2.trim();
            } catch (Exception e) {
            }
        }
        try { jSONObjectPackageParams.put("jobId", strTrim); } catch (Exception e) { } // M2: put was outside try in jadx
        return request(context, "RUN_JOB", jSONObjectPackageParams);
    }

    public static Response deviceConfigList(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put("namespace", str);
        } catch (Exception e) {
        }
        return request(context, "DEVICE_CONFIG_LIST", jSONObject);
    }

    public static Response deviceConfigGet(Context context, String str, String str2) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("namespace", str);
            jSONObject.put("key", str2);
        } catch (Exception e) {
        }
        return request(context, "DEVICE_CONFIG_GET", jSONObject);
    }

    public static Response deviceConfigPut(Context context, String str, String str2, String str3) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("namespace", str);
            jSONObject.put("key", str2);
            jSONObject.put("value", str3);
        } catch (Exception e) {
        }
        return request(context, ChangeJournal.OP_DEVICE_CONFIG_PUT, jSONObject);
    }

    public static Response wifiList(Context context) {
        return request(context, "WIFI_LIST", null);
    }

    public static Response wifiForget(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put("networkId", str);
        } catch (Exception e) {
        }
        return request(context, "WIFI_FORGET", jSONObject);
    }

    public static Response usersList(Context context) {
        return request(context, "USERS_LIST", null);
    }

    public static Response currentUser(Context context) {
        return request(context, "CURRENT_USER", null);
    }

    public static Response userCreate(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put(FinderChrome.SORT_NAME, str);
        } catch (Exception e) {
        }
        return request(context, "USER_CREATE", jSONObject);
    }

    public static Response userRemove(Context context, int i) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("userId", i);
        } catch (Exception e) {
        }
        return request(context, "USER_REMOVE", jSONObject);
    }

    public static Response startHelper(Context context) {
        return request(context, "START_HELPER", null);
    }

    public static Response launchActivity(Context context, String str, String str2) {
        JSONObject jSONObjectPackageParams = packageParams(str);
        if (str2 == null) {
            str2 = "";
        }
        try {
            jSONObjectPackageParams.put("class", str2);
        } catch (Exception e) {
        }
        return request(context, "LAUNCH_ACTIVITY", jSONObjectPackageParams);
    }

    public static Response dumpsys(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        if (str == null) {
            str = "";
        }
        try {
            jSONObject.put("service", str);
        } catch (Exception e) {
        }
        return request(context, "DUMPSYS", jSONObject);
    }

    public static Response request(Context context, String str, JSONObject jSONObject) {
        if (jSONObject == null) {
            jSONObject = new JSONObject();
        }
        try {
            jSONObject.put("op", str);
            jSONObject.put("token", token(context));
        } catch (Exception e) {
        }
        Response responseRequestLocal = requestLocal(jSONObject.toString());
        if (responseRequestLocal != null && responseRequestLocal.ok) {
            saveState(context, responseRequestLocal);
            return responseRequestLocal;
        }
        if (responseRequestLocal == null || "PING".equals(str)) {
            Response responseRequestTcp = requestTcp(jSONObject.toString());
            if (responseRequestTcp.ok || responseRequestLocal == null) {
                saveState(context, responseRequestTcp);
                return responseRequestTcp;
            }
        }
        saveState(context, responseRequestLocal);
        return responseRequestLocal;
    }

    private static Response requestLocal(String str) {
        LocalSocket localSocket = new LocalSocket();
        try {
            localSocket.connect(new LocalSocketAddress(ShellBridgeMain.SOCKET_NAME, LocalSocketAddress.Namespace.ABSTRACT), 2500);
            localSocket.setSoTimeout(15000);
            return exchange(str, localSocket.getOutputStream(), localSocket.getInputStream(), "local socket");
        } catch (Exception e) {
            try {
                return null;
            } catch (Exception e2) {
                return null;
            }
        } finally {
            try {
                localSocket.close();
            } catch (Exception e3) {
            }
        }
    }

    private static Response requestTcp(String str) {
        try {
            Socket socket = new Socket(InetAddress.getByName("127.0.0.1"), ShellBridgeMain.TCP_PORT);
            try {
                socket.setSoTimeout(15000);
                Response responseExchange = exchange(str, socket.getOutputStream(), socket.getInputStream(), "loopback TCP");
                socket.close();
                return responseExchange;
            } catch (Throwable th) {
                try {
                    socket.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
            return new Response(false, "", "Bridge is not running: " + e.getMessage(), -1, -1, HardwarePower.PROFILE_NONE, 0);
        }
    }

    private static Response exchange(String str, OutputStream outputStream, InputStream inputStream, String str2) throws Exception {
        outputStream.write((str + StringUtils.LF).getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
        String line = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8)).readLine();
        if (line == null) {
            throw new Exception("Bridge closed the connection.");
        }
        JSONObject jSONObject = new JSONObject(line);
        return new Response(jSONObject.optBoolean("ok"), jSONObject.optString("text", ""), jSONObject.optString("error", ""), jSONObject.optInt("bridgeUid", -1), jSONObject.optInt("bridgePid", -1), str2, BridgeGate.parseVersion(jSONObject), jSONObject.optString("data", ""));
    }

    private static void saveState(Context context, Response response) {
        String str;
        if (response.ok) {
            str = "running as shell UID " + response.bridgeUid + " (PID " + response.bridgePid + ")";
        } else {
            str = "off — restart needed (also after every reboot)";
        }
        Prefs.get(context).edit().putString(Prefs.KEY_BRIDGE_STATE, str).apply();
    }

    public static final class LogcatTail {
        private volatile boolean finished;
        private LocalSocket localSocket;
        private Thread pumpThread;
        private volatile boolean stopped;
        private Socket tcpSocket;

        public interface Listener {
            void onAck();

            void onDone(String str);

            void onError(String str);

            void onLine(String str);
        }

        private LogcatTail() {
        }

        public void stop() {
            this.stopped = true;
            closeQuietly(this.localSocket);
            closeQuietly(this.tcpSocket);
        }

        public boolean isStopped() {
            return this.stopped || this.finished;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void closeQuietly(LocalSocket localSocket) {
            if (localSocket == null) {
                return;
            }
            try {
                localSocket.close();
            } catch (Exception e) {
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void closeQuietly(Socket socket) {
            if (socket == null) {
                return;
            }
            try {
                socket.close();
            } catch (Exception e) {
            }
        }
    }

    public static LogcatTail startLogcatTail(Context context, String str, int i, final LogcatTail.Listener listener) {
        final LogcatTail logcatTail = new LogcatTail();
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("op", "LOGCAT_TAIL");
            jSONObject.put("token", token(context));
            if (str == null) {
                str = "";
            }
            jSONObject.put("query", str);
            jSONObject.put("maxLines", i);
        } catch (Exception e) {
        }
        final String string = jSONObject.toString();
        logcatTail.pumpThread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeClient$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeClient.pumpTail(logcatTail, string, listener);
            }
        }, "control-logcat-tail");
        logcatTail.pumpThread.setDaemon(true);
        logcatTail.pumpThread.start();
        return logcatTail;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pumpTail(LogcatTail logcatTail, String str, LogcatTail.Listener listener) {
        InputStream inputStream;
        OutputStream outputStream;
        String line;
        try {
            try {
                LocalSocket localSocket = new LocalSocket();
                try {
                    localSocket.connect(new LocalSocketAddress(ShellBridgeMain.SOCKET_NAME, LocalSocketAddress.Namespace.ABSTRACT), 2500);
                    logcatTail.localSocket = localSocket;
                    inputStream = localSocket.getInputStream();
                    outputStream = localSocket.getOutputStream();
                } catch (Exception e) {
                    try {
                        localSocket.close();
                    } catch (Exception e2) {
                    }
                    Socket socket = new Socket(InetAddress.getByName("127.0.0.1"), ShellBridgeMain.TCP_PORT);
                    logcatTail.tcpSocket = socket;
                    inputStream = socket.getInputStream();
                    outputStream = socket.getOutputStream();
                }
                outputStream.write((str + StringUtils.LF).getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
                boolean z = false;
                while (!logcatTail.stopped && (line = bufferedReader.readLine()) != null) {
                    try {
                        JSONObject jSONObject = new JSONObject(line);
                        if (z) {
                            if (jSONObject.has("line")) {
                                listener.onLine(jSONObject.optString("line", ""));
                            } else if (jSONObject.optBoolean("done", false)) {
                                listener.onDone(jSONObject.optString("reason", "The tail ended."));
                                logcatTail.finished = true;
                                logcatTail.closeQuietly(logcatTail.localSocket);
                                logcatTail.closeQuietly(logcatTail.tcpSocket);
                                return;
                            }
                        } else {
                            if (!jSONObject.optBoolean("ok", false)) {
                                listener.onError(jSONObject.optString("error", "The live tail was refused."));
                                logcatTail.finished = true;
                                logcatTail.closeQuietly(logcatTail.localSocket);
                                logcatTail.closeQuietly(logcatTail.tcpSocket);
                                return;
                            }
                            listener.onAck();
                            z = true;
                        }
                    } catch (Exception e3) {
                    }
                }
                if (!logcatTail.stopped) {
                    listener.onDone("The tail ended — the bridge closed the stream.");
                }
            } catch (Throwable th) {
                logcatTail.finished = true;
                logcatTail.closeQuietly(logcatTail.localSocket);
                logcatTail.closeQuietly(logcatTail.tcpSocket);
                throw th;
            }
        } catch (Exception e4) {
            if (!logcatTail.stopped) {
                listener.onError("Live tail failed: " + e4.getMessage());
            }
        }
        logcatTail.finished = true;
        logcatTail.closeQuietly(logcatTail.localSocket);
        logcatTail.closeQuietly(logcatTail.tcpSocket);
    }
}
