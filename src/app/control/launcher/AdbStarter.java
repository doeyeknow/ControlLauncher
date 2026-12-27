/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class AdbStarter {
    private static final String DIAGNOSE_COMMAND = "echo '=== Android version ==='; getprop ro.build.version.release; getprop ro.build.version.sdk; echo '=== bridge log: /data/local/tmp/control-bridge.log (last 60 lines) ==='; tail -n 60 /data/local/tmp/control-bridge.log 2>&1; echo '=== app_process / bridge processes (ps -A) ==='; ps -A 2>/dev/null | grep -i -e app_process -e shellbridge -e control; echo '=== pm path app.control.launcher (the starter classpath source) ==='; pm path app.control.launcher; echo '=== end of diagnostics ==='";
    private static final String KILL_BRIDGE_COMMAND = "for p in $(pidof app_process 2>/dev/null); do if tr '\\0' ' ' </proc/$p/cmdline 2>/dev/null | grep -q ShellBridgeMain; then kill $p 2>/dev/null; fi; done; echo bridge-stop-sent";
    private static final AtomicBoolean TCPIP_IN_FLIGHT = new AtomicBoolean(false);
    static final int TCPIP_PORT = 5555;
    private static volatile String lastDiscoverError;
    private static volatile boolean tcpipDone;

    public interface Callback {
        void onDone(boolean z, String str);

        void onStatus(String str);
    }

    public interface DiagnoseCallback {
        void onDone(String str);

        void onStatus(String str);
    }

    public interface SessionCallback {
        void onFailed(String str);

        void onReady(ShellSession shellSession);
    }

    public interface ShellCallback {
        void onDone(boolean z, String str, String str2);

        void onStatus(String str);
    }

    private AdbStarter() {
    }

    public static void restartBridge(Context context, final Callback callback) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                AdbStarter.lambda$restartBridge$0(applicationContext, callback);
            }
        }, "adb-starter").start();
    }

    static /* synthetic */ void lambda$restartBridge$0(Context context, Callback callback) {
        AdbClient.Result result;
        String strSubstring;
        ShellBridgeClient.Response responseWaitForBridge;
        ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(context);
        if (responsePing.ok) {
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE START (ADB)", "Shell bridge", "", "Already running (UID " + responsePing.bridgeUid + ")");
            Prefs.get(context).edit().putBoolean(Prefs.KEY_DEEP_VIEW_ON, true).apply();
            BridgeWatchdogService.kick(context);
            callback.onDone(true, "Deep view is already on — the bridge is running.");
            return;
        }
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE START (ADB)", "Shell bridge", "", "Start requested from Deep view");
        callback.onStatus("Stage 1/3 — preparing localhost:5555 (adb tcpip 5555, then adb connect localhost:5555)…");
        List<Found> listPrepareLocalhost5555 = prepareLocalhost5555(context, callback);
        if (listPrepareLocalhost5555 == null) {
            listPrepareLocalhost5555 = connectCandidates(context);
        }
        String str = "";
        if (listPrepareLocalhost5555.isEmpty()) {
            String str2 = "No ADB endpoint found. Port 5555 is tried first; for first setup, turn on Developer options → Wireless debugging, then tap Restart deep view again." + (lastDiscoverError != null ? " Discovery said: " + lastDiscoverError : "");
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE START (ADB)", "Shell bridge", "", "FAILED at stage DISCOVER: no connect service (wireless debugging off?)");
            callback.onDone(false, str2);
            return;
        }
        Found[] foundArr = new Found[1];
        callback.onStatus("Stage 1/3 ✓ ADB endpoint at " + listPrepareLocalhost5555.get(0).host.getHostAddress() + ":" + listPrepareLocalhost5555.get(0).port + (listPrepareLocalhost5555.size() > 1 ? " (+" + (listPrepareLocalhost5555.size() - 1) + " more)" : ""));
        callback.onStatus("Stage 2/3 — connecting with Control's key and sending the starter…");
        AdbClient.Result resultTryStarter = tryStarter(context, listPrepareLocalhost5555, foundArr, callback);
        if (resultTryStarter != null && !resultTryStarter.connected && !resultTryStarter.authorized) {
            callback.onStatus("Stage 2/3 — connect failed; re-discovering once (ports rotate)…");
            List<Found> listPrepareLocalhost5556 = prepareLocalhost5555(context, callback);
            if (listPrepareLocalhost5556 == null) {
                listPrepareLocalhost5556 = connectCandidates(context);
            }
            if (!listPrepareLocalhost5556.isEmpty()) {
                resultTryStarter = tryStarter(context, listPrepareLocalhost5556, foundArr, callback);
            }
        }
        Found found = foundArr[0] != null ? foundArr[0] : listPrepareLocalhost5555.get(0);
        if (resultTryStarter != null) {
            result = resultTryStarter;
        } else {
            AdbClient.Result result2 = new AdbClient.Result();
            result2.error = "No debugging service could be tried.";
            result = result2;
        }
        if (!result.authorized) {
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE START (ADB)", "Shell bridge", found.host.getHostAddress() + ":" + found.port, "FAILED at stage CONNECT: " + result.error);
            callback.onDone(false, "Stage 2 (connect) failed: " + result.error);
            return;
        }
        Prefs.get(context).edit().putBoolean(Prefs.KEY_ADB_PAIRED, true).apply();
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE START (ADB)", "Shell bridge", found.host.getHostAddress() + ":" + found.port, "Stages DISCOVER + CONNECT ok — starter delivered over in-app ADB via " + AdbEndpoints.describe(result.usedHost));
        callback.onStatus("Stage 2/3 ✓ Connected to debugging service via " + AdbEndpoints.describe(result.usedHost) + " — starter sent");
        callback.onStatus("Stage 3/3 — waiting for the bridge to answer (up to ~10 seconds)…");
        ShellBridgeClient.Response responseWaitForBridge2 = waitForBridge(context, 10);
        if (responseWaitForBridge2 != null) {
            finishBridgeStart(context, callback, "BRIDGE START (ADB)", result, responseWaitForBridge2);
            return;
        }
        callback.onStatus("Stage 3/3 — no answer yet; reading the bridge log over ADB…");
        AdbClient.Result resultTryShell = tryShell(context, listPrepareLocalhost5555, DIAGNOSE_COMMAND, 25000, foundArr, null);
        if (resultTryShell != null && resultTryShell.authorized && resultTryShell.output != null) {
            strSubstring = resultTryShell.output.trim();
        } else {
            strSubstring = "";
        }
        if (strSubstring.toLowerCase(Locale.US).contains("shellbridge") || strSubstring.contains("app_process")) {
            callback.onStatus("Stage 3/3 — a bridge process is holding the socket without answering; stopping it and starting once more…");
            tryShell(context, listPrepareLocalhost5555, KILL_BRIDGE_COMMAND, 15000, foundArr, null);
            try {
                Thread.sleep(1000L);
            } catch (Exception e) {
            }
            AdbClient.Result resultTryStarter2 = tryStarter(context, listPrepareLocalhost5555, foundArr, callback);
            if (resultTryStarter2 != null && resultTryStarter2.authorized && (responseWaitForBridge = waitForBridge(context, 10)) != null) {
                finishBridgeStart(context, callback, "BRIDGE START (ADB)", resultTryStarter2, responseWaitForBridge);
                return;
            }
        }
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE START (ADB)", "Shell bridge", "", "FAILED at stage BRIDGE-ANSWER: starter delivered but the bridge did not answer within ~10s");
        if (!strSubstring.isEmpty()) {
            if (strSubstring.length() > 1800) {
                strSubstring = strSubstring.substring(strSubstring.length() - 1800);
            }
            str = "\n\nBridge log / diagnostics:\n" + strSubstring;
        }
        callback.onDone(false, "Stages 1–2 worked — Control connected and the starter was sent — but the bridge did not answer within ~10 seconds." + str);
    }

    private static ShellBridgeClient.Response waitForBridge(Context context, int i) {
        for (int i2 = 0; i2 < i; i2++) {
            try {
                Thread.sleep(1000L);
            } catch (Exception e) {
            }
            ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(context);
            if (responsePing.ok) {
                return responsePing;
            }
        }
        return null;
    }

    private static void finishBridgeStart(Context context, Callback callback, String str, AdbClient.Result result, ShellBridgeClient.Response response) {
        BridgeTcpFallback.onWirelessConnected(context);
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", str, "Shell bridge", "", "Stage BRIDGE-ANSWER ok (UID " + response.bridgeUid + ")");
        callback.onStatus("Stage 3/3 ✓ Bridge answered — running as shell UID " + response.bridgeUid);
        Prefs.get(context).edit().putBoolean(Prefs.KEY_DEEP_VIEW_ON, true).apply();
        BridgeWatchdogService.kick(context);
        callback.onDone(true, "Deep view is on — bridge started from this phone, no computer (ADB via " + AdbEndpoints.describe(result.usedHost) + "). (It still stops at reboot; auto-restart reconnects through localhost:5555.)");
    }

    public static void restartStaleBridge(Context context, final Callback callback) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                AdbStarter.lambda$restartStaleBridge$1(applicationContext, callback);
            }
        }, "adb-stale-restart").start();
    }

    static /* synthetic */ void lambda$restartStaleBridge$1(final Context context, final Callback callback) {
        ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(context);
        boolean z = true;
        if (responsePing.ok && responsePing.bridgeVersion >= 20) {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_DEEP_VIEW_ON, true).apply();
            BridgeWatchdogService.kick(context);
            callback.onDone(true, "Deep view is already on — the bridge is current (" + BridgeGate.versionName(responsePing.bridgeVersion) + ").");
            return;
        }
        if (responsePing.ok) {
            callback.onStatus("Checking the debugging connection before touching the running bridge…");
            List<Found> listConnectCandidates = connectCandidates(context);
            if (listConnectCandidates.isEmpty()) {
                callback.onDone(false, "The bridge is running old code (" + BridgeGate.versionName(responsePing.bridgeVersion) + "), but no ADB endpoint answered, so it was left running. For first setup, turn on Developer options → Wireless debugging, then restart deep view.");
                return;
            }
            if (!tryShell(context, listConnectCandidates, "echo control-ok", 15000, new Found[1], null).authorized) {
                callback.onDone(false, "The bridge is running old code (" + BridgeGate.versionName(responsePing.bridgeVersion) + "), but the debugging connection was refused, so it was left running. Re-pair: Developer options → Wireless debugging → Pair device with pairing code, then enter the code in Deep view.");
                return;
            }
            callback.onStatus("The bridge is running old code (" + BridgeGate.versionName(responsePing.bridgeVersion) + ") — stopping it so the current code can start…");
            BridgeControl.stopBridge(context, BridgeControl.ORIGIN_UI);
            int i = 0;
            while (true) {
                if (i >= 16) {
                    z = false;
                    break;
                }
                try {
                    Thread.sleep(250L);
                } catch (Exception e) {
                }
                if (!ShellBridgeClient.ping(context).ok) {
                    break;
                } else {
                    i++;
                }
            }
            if (!z) {
                callback.onDone(false, "The old bridge did not stop. Turn it off in Settings → Deep view → “Turn off deep control”, then restart it from Deep view.");
                return;
            }
        }
        restartBridge(context, new Callback() { // from class: app.control.launcher.AdbStarter.1
            @Override // app.control.launcher.AdbStarter.Callback
            public void onStatus(String str) {
                callback.onStatus(str);
            }

            @Override // app.control.launcher.AdbStarter.Callback
            public void onDone(boolean z2, String str) {
                if (!z2) {
                    callback.onDone(false, str);
                    return;
                }
                ShellBridgeClient.Response responsePing2 = ShellBridgeClient.ping(context);
                if (responsePing2.ok && responsePing2.bridgeVersion >= 20) {
                    callback.onDone(true, str);
                } else {
                    if (!responsePing2.ok) {
                        callback.onDone(false, "The bridge answered during the restart but is not answering now. Try the restart again from Deep view.");
                        return;
                    }
                    callback.onDone(false, "The bridge came back up but is still running old code (" + BridgeGate.versionName(responsePing2.bridgeVersion) + "). Stop it in Settings → Deep view, then restart it from Deep view.");
                }
            }
        });
    }

    public static void diagnose(Context context, final DiagnoseCallback diagnoseCallback) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                AdbStarter.lambda$diagnose$2(applicationContext, diagnoseCallback);
            }
        }, "adb-diagnose").start();
    }

    static /* synthetic */ void lambda$diagnose$2(Context context, DiagnoseCallback diagnoseCallback) {
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE DIAGNOSE (ADB)", "Shell bridge", "", "Diagnose requested from Deep view");
        ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(context);
        if (responsePing.ok) {
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE DIAGNOSE (ADB)", "Shell bridge", "", "Diagnose skipped: bridge is answering (UID " + responsePing.bridgeUid + ")");
            diagnoseCallback.onDone("The bridge is answering (shell UID " + responsePing.bridgeUid + ", PID " + responsePing.bridgePid + ") — there is nothing to diagnose. If a control misbehaves, its own result line says what happened.");
            return;
        }
        diagnoseCallback.onStatus("Diagnose: looking for an ADB endpoint (port 5555 first)…");
        List<Found> listConnectCandidates = connectCandidates(context);
        if (listConnectCandidates.isEmpty()) {
            String str = lastDiscoverError != null ? lastDiscoverError : "no ADB endpoint answered — port 5555 is tried first; for first setup, is Wireless debugging ON?";
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE DIAGNOSE (ADB)", "Shell bridge", "", "Diagnose could not discover: " + str);
            diagnoseCallback.onDone("Diagnose could not run: " + str);
            return;
        }
        Found[] foundArr = new Found[1];
        diagnoseCallback.onStatus("Diagnose: running read-only checks over ADB at " + listConnectCandidates.get(0).host.getHostAddress() + ":" + listConnectCandidates.get(0).port + "…");
        AdbClient.Result resultTryShell = tryShell(context, listConnectCandidates, DIAGNOSE_COMMAND, 25000, foundArr, null);
        Found found = foundArr[0] != null ? foundArr[0] : listConnectCandidates.get(0);
        if (resultTryShell == null) {
            resultTryShell = new AdbClient.Result();
            resultTryShell.error = "No debugging service could be tried.";
        }
        if (!resultTryShell.authorized) {
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE DIAGNOSE (ADB)", "Shell bridge", found.host.getHostAddress() + ":" + found.port, "Diagnose blocked at ADB connect: " + resultTryShell.error);
            diagnoseCallback.onDone("Diagnose could not open the ADB shell channel: " + resultTryShell.error);
            return;
        }
        String strTrim = resultTryShell.output == null ? "" : resultTryShell.output.trim();
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "BRIDGE DIAGNOSE (ADB)", "Shell bridge", found.host.getHostAddress() + ":" + found.port, "Diagnose ran read-only checks via " + AdbEndpoints.describe(resultTryShell.usedHost) + " (" + strTrim.length() + " chars of output shown on screen)");
        if (strTrim.isEmpty()) {
            strTrim = "Diagnose ran, but the shell returned no output at all.";
        }
        diagnoseCallback.onDone(strTrim);
    }

    public static void runShellCommand(Context context, final String str, final ShellCallback shellCallback) {
        final Context applicationContext = context.getApplicationContext();
        final String str2 = ShellBridgeClient.token(applicationContext);
        final String strRedact = AdbShell.redact(str, str2);
        new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                AdbStarter.lambda$runShellCommand$3(applicationContext, strRedact, shellCallback, str, str2);
            }
        }, "adb-terminal").start();
    }

    static /* synthetic */ void lambda$runShellCommand$3(Context context, String str, ShellCallback shellCallback, String str2, String str3) {
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "TERMINAL (ADB)", "Shell (ADB)", str, "Terminal command requested");
        shellCallback.onStatus("Looking for an ADB endpoint (port 5555 first)…");
        List<Found> listConnectCandidates = connectCandidates(context);
        if (listConnectCandidates.isEmpty()) {
            String str4 = lastDiscoverError != null ? lastDiscoverError : "No ADB endpoint found. Port 5555 is tried first; for first setup, turn on Developer options → Wireless debugging, then run the command again.";
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "TERMINAL (ADB)", "Shell (ADB)", str, "FAILED at discovery: " + str4);
            shellCallback.onDone(false, "", str4);
            return;
        }
        Found[] foundArr = new Found[1];
        shellCallback.onStatus("Connected to the debugging service at " + listConnectCandidates.get(0).host.getHostAddress() + ":" + listConnectCandidates.get(0).port + " — running…");
        AdbClient.Result resultTryShell = tryShell(context, listConnectCandidates, str2, 25000, foundArr, null);
        if (resultTryShell != null && !resultTryShell.connected && !resultTryShell.authorized) {
            shellCallback.onStatus("Connect failed; re-discovering once (ports rotate)…");
            List<Found> listConnectCandidates2 = connectCandidates(context);
            if (!listConnectCandidates2.isEmpty()) {
                resultTryShell = tryShell(context, listConnectCandidates2, str2, 25000, foundArr, null);
            }
        }
        if (resultTryShell == null) {
            resultTryShell = new AdbClient.Result();
            resultTryShell.error = "No debugging service could be tried.";
        }
        if (resultTryShell.authorized) {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_ADB_PAIRED, true).apply();
            String str5 = resultTryShell.output == null ? "" : resultTryShell.output;
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "TERMINAL (ADB)", "Shell (ADB)", str, "Ran over in-app ADB via " + AdbEndpoints.describe(resultTryShell.usedHost) + " (" + str5.length() + " chars of output shown on screen)");
            shellCallback.onDone(true, AdbShell.redact(str5, str3), "");
            return;
        }
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "TERMINAL (ADB)", "Shell (ADB)", str, "FAILED at ADB connect: " + AdbShell.redact(resultTryShell.error, str3));
        shellCallback.onDone(false, "", resultTryShell.error);
    }

    public static final class ShellSession {

        /* JADX INFO: renamed from: app, reason: collision with root package name */
        private final Context f3app;
        private volatile boolean closed;
        private NativeAdb.Session nativeSession;

        private ShellSession(Context context, NativeAdb.Session session) {
            this.f3app = context;
            this.nativeSession = session;
        }

        public void exec(final String str, final ShellCallback shellCallback) {
            if (this.closed || this.nativeSession == null || !this.nativeSession.alive()) {
                AdbStarter.runShellCommand(this.f3app, str, shellCallback);
            } else {
                new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$ShellSession$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        ShellSession.this.lambda$exec$0(str, shellCallback);
                    }
                }, "adb-session-exec").start();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$exec$0(String str, ShellCallback shellCallback) {
            String str2 = ShellBridgeClient.token(this.f3app);
            String strExec = this.nativeSession.exec(str, 30000L);
            if (strExec == null) {
                this.nativeSession = null;
                AdbStarter.runShellCommand(this.f3app, str, shellCallback);
            } else {
                Prefs.get(this.f3app).edit().putBoolean(Prefs.KEY_ADB_PAIRED, true).apply();
                shellCallback.onDone(true, AdbShell.redact(strExec, str2), "");
            }
        }

        public void close() {
            this.closed = true;
            if (this.nativeSession != null) {
                this.nativeSession.close();
            }
        }
    }

    public static void openSession(Context context, final SessionCallback sessionCallback) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                AdbStarter.lambda$openSession$4(applicationContext, sessionCallback);
            }
        }, "adb-session-open").start();
    }

    static /* synthetic */ void lambda$openSession$4(Context context, SessionCallback sessionCallback) {
        String str;
        List<Found> listConnectCandidates = connectCandidates(context);
        for (Found found : listConnectCandidates) {
            NativeAdb.Session sessionOpen = NativeAdb.Session.open(context, found.host, found.port);
            if (sessionOpen != null) {
                if (found.port == TCPIP_PORT) {
                    storeTcpipHost(context, found.host);
                }
                sessionCallback.onReady(new ShellSession(context, sessionOpen));
                return;
            }
        }
        if (listConnectCandidates.isEmpty()) {
            str = "No ADB endpoint found — port 5555 is tried first; for first setup, turn Wireless debugging on, then reopen the terminal.";
        } else {
            str = "Could not open a persistent shell — commands will connect one at a time.";
        }
        sessionCallback.onFailed(str);
    }

    public static void pair(Context context, final String str, final Callback callback) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                AdbStarter.lambda$pair$6(applicationContext, callback, str);
            }
        }, "adb-pairing").start();
    }

    static /* synthetic */ void lambda$pair$6(Context context, final Callback callback, String str) {
        String str2;
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "ADB PAIR", "This phone", "", "Pairing requested from Deep view");
        callback.onStatus("Looking for this phone's pairing service…");
        Found foundDiscover = discover(context, AdbMdns.TYPE_PAIRING, 15000L);
        if (foundDiscover.error != null) {
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "ADB PAIR", "This phone", "", "Discovery failed: " + foundDiscover.error);
            callback.onDone(false, foundDiscover.error);
            return;
        }
        if (foundDiscover.host == null) {
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "ADB PAIR", "This phone", "", "No pairing service discovered (pairing dialog not open?)");
            callback.onDone(false, "No pairing service found. Open Developer options → Wireless debugging → “Pair device with pairing code” and leave that dialog open while you try again — the pairing service only exists while it is showing.");
            return;
        }
        callback.onStatus("✓ Pairing service discovered — " + foundDiscover.host.getHostAddress() + ":" + foundDiscover.port);
        if (NativeAdb.available(context)) {
            callback.onStatus("Pairing with the bundled native adb client…");
            NativeAdb.Output outputPair = NativeAdb.pair(context, foundDiscover.host, foundDiscover.port, str);
            if (NativeAdb.pairSucceeded(outputPair)) {
                Prefs.get(context).edit().putBoolean(Prefs.KEY_ADB_PAIRED, true).apply();
                SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "ADB PAIR", "This phone", foundDiscover.host.getHostAddress() + ":" + foundDiscover.port, "Paired via native adb — phone accepted the native client's key");
                callback.onStatus("✓ Paired via native adb. Starting the bridge — the connect service is re-discovered fresh (ports rotate)…");
                restartBridge(context, new Callback() { // from class: app.control.launcher.AdbStarter.2
                    @Override // app.control.launcher.AdbStarter.Callback
                    public void onStatus(String str3) {
                        callback.onStatus(str3);
                    }

                    @Override // app.control.launcher.AdbStarter.Callback
                    public void onDone(boolean z, String str3) {
                        if (z) {
                            callback.onStatus("✓ Bridge started");
                            callback.onDone(true, str3);
                        } else {
                            callback.onDone(false, "Paired — the native adb key is stored on this phone. The bridge didn't start yet: " + str3);
                        }
                    }
                });
                return;
            }
            callback.onStatus("Native adb pairing failed (" + ((outputPair.text == null || outputPair.text.isEmpty()) ? outputPair.error : outputPair.text) + ") — trying Control's built-in pairing…");
        }
        AdbPairing.Result resultPair = AdbPairing.pair(context, foundDiscover.host, foundDiscover.port, str, new AdbPairing.Listener() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda3
            @Override // app.control.launcher.AdbPairing.Listener
            public final void onStage(String str3, boolean z, String str4) {
                callback.onStatus((z ? "✓ " : "✗ ") + str3 + " — " + str4);
            }
        });
        if (!resultPair.success) {
            SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "ADB PAIR", "This phone", foundDiscover.host.getHostAddress() + ":" + foundDiscover.port, "Pairing failed at stage '" + resultPair.failedStage + "': " + resultPair.error);
            callback.onDone(false, "Pairing failed at: " + resultPair.failedStage + ". " + resultPair.error + " Nothing was paired; see the pairing log.");
            return;
        }
        Prefs.get(context).edit().putBoolean(Prefs.KEY_ADB_PAIRED, true).apply();
        String str3 = foundDiscover.host.getHostAddress() + ":" + foundDiscover.port;
        String strDescribe = AdbEndpoints.describe(resultPair.usedHost);
        if (resultPair.deviceGuid.isEmpty()) {
            str2 = "";
        } else {
            str2 = " (device " + resultPair.deviceGuid + ")";
        }
        SmsControl.logDetailed(context, BridgeControl.ORIGIN_UI, "", "ADB PAIR", "This phone", str3, "Paired via " + strDescribe + " — phone accepted Control's key" + str2);
        callback.onStatus("✓ Paired via " + AdbEndpoints.describe(resultPair.usedHost) + ". Starting the bridge — the connect service is re-discovered fresh (ports rotate)…");
        restartBridge(context, new Callback() { // from class: app.control.launcher.AdbStarter.3
            @Override // app.control.launcher.AdbStarter.Callback
            public void onStatus(String str4) {
                callback.onStatus(str4);
            }

            @Override // app.control.launcher.AdbStarter.Callback
            public void onDone(boolean z, String str4) {
                if (z) {
                    callback.onStatus("✓ First connection — Control's key authorized");
                    callback.onStatus("✓ Bridge started");
                    callback.onDone(true, str4);
                    return;
                }
                callback.onDone(false, "Paired — Control's key is stored on this phone, so this was the last code you'll need. The bridge didn't start yet: " + str4);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Found {
        String error;
        InetAddress host;
        int port;

        private Found() {
        }
    }

    private static Found discover(Context context, String str, long j) {
        List<Found> listDiscoverAll = discoverAll(context, str, j);
        if (!listDiscoverAll.isEmpty()) {
            return listDiscoverAll.get(0);
        }
        Found found = new Found();
        found.error = lastDiscoverError;
        return found;
    }

    private static List<Found> discoverAll(Context context, String str, long j) {
        int i = AdbMdns.TYPE_CONNECT.equals(str) ? 3 : 1;
        int i2 = 0;
        while (i2 < i) {
            List<Found> listDiscoverOnce = discoverOnce(context, str, i2 == 0 ? j : SoundExchange.ACK_WINDOW_MS);
            if (!listDiscoverOnce.isEmpty()) {
                if (AdbMdns.TYPE_CONNECT.equals(str)) {
                    Found found = listDiscoverOnce.get(0);
                    Prefs.get(context).edit().putString(Prefs.KEY_ADB_CONNECT_HOST, found.host == null ? "" : found.host.getHostAddress()).putInt(Prefs.KEY_ADB_CONNECT_PORT, found.port).apply();
                }
                return listDiscoverOnce;
            }
            i2++;
            if (i2 < i) {
                try {
                    Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
                } catch (InterruptedException e) {
                }
            }
        }
        return new ArrayList();
    }

    private static List<Found> connectCandidates(Context context) {
        ArrayList arrayList = new ArrayList();
        addCandidate(arrayList, localhost5555Host(), TCPIP_PORT);
        Iterator<InetAddress> it = tcpipHosts(context).iterator();
        while (it.hasNext()) {
            addCandidate(arrayList, it.next(), TCPIP_PORT);
        }
        for (Found found : storedConnectCandidates(context)) {
            if (found.port != TCPIP_PORT) {
                addCandidate(arrayList, found.host, found.port);
            }
        }
        for (Found found2 : discoverAll(context, AdbMdns.TYPE_CONNECT, 15000L)) {
            addCandidate(arrayList, found2.host, found2.port);
        }
        return arrayList;
    }

    private static void addCandidate(List<Found> list, InetAddress inetAddress, int i) {
        if (inetAddress == null || i <= 0) {
            return;
        }
        for (Found found : list) {
            if (found.port == i && found.host != null && found.host.equals(inetAddress)) {
                return;
            }
        }
        Found found2 = new Found();
        found2.host = inetAddress;
        found2.port = i;
        list.add(found2);
    }

    private static InetAddress localhost5555Host() {
        try {
            return InetAddress.getByName("127.0.0.1");
        } catch (Exception e) {
            return InetAddress.getLoopbackAddress();
        }
    }

    private static Found localhost5555Candidate() {
        Found found = new Found();
        found.host = localhost5555Host();
        found.port = TCPIP_PORT;
        return found;
    }

    private static List<Found> prepareLocalhost5555(Context context, Callback callback) {
        if (!NativeAdb.available(context)) {
            return null;
        }
        InetAddress inetAddressLocalhost5555Host = localhost5555Host();
        AdbClient.Result resultShell = NativeAdb.shell(context, inetAddressLocalhost5555Host, TCPIP_PORT, "id", 15000);
        if (resultShell != null && resultShell.authorized) {
            storeTcpipHost(context, inetAddressLocalhost5555Host);
            if (callback != null) {
                callback.onStatus("Stage 1/3 — localhost:5555 already answers");
            }
            ArrayList arrayList = new ArrayList();
            arrayList.add(localhost5555Candidate());
            return arrayList;
        }
        if (resultShell != null && resultShell.connected) {
            ArrayList arrayList2 = new ArrayList();
            arrayList2.add(localhost5555Candidate());
            return arrayList2;
        }
        ArrayList<Found> arrayList3 = new ArrayList();
        for (Found found : storedConnectCandidates(context)) {
            if (found.port != TCPIP_PORT) {
                addCandidate(arrayList3, found.host, found.port);
            }
        }
        for (Found found2 : discoverAll(context, AdbMdns.TYPE_CONNECT, 15000L)) {
            if (found2.port != TCPIP_PORT) {
                addCandidate(arrayList3, found2.host, found2.port);
            }
        }
        for (Found found3 : arrayList3) {
            if (callback != null) {
                callback.onStatus("Stage 1/3 — running adb tcpip 5555 via " + found3.host.getHostAddress() + ":" + found3.port + ", then connecting to localhost:5555…");
            }
            NativeAdb.Output outputTcpip = NativeAdb.tcpip(context, found3.host, found3.port, TCPIP_PORT);
            OwnLog.log(context, "Bridge watchdog", "adb tcpip 5555 via " + found3.host.getHostAddress() + ":" + found3.port + " -> " + ((outputTcpip == null || outputTcpip.text == null) ? "" : outputTcpip.text.trim()));
            NativeAdb.disconnect(context, found3.host, found3.port);
            try {
                Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
            } catch (Exception e) {
            }
            AdbClient.Result resultShell2 = NativeAdb.shell(context, inetAddressLocalhost5555Host, TCPIP_PORT, "id", 20000);
            if (resultShell2 != null && resultShell2.authorized) {
                storeTcpipHost(context, inetAddressLocalhost5555Host);
                OwnLog.log(context, "Bridge watchdog", "ADB connected on localhost:5555 after adb tcpip 5555");
                ArrayList arrayList4 = new ArrayList();
                arrayList4.add(localhost5555Candidate());
                return arrayList4;
            }
            if (resultShell2 == null || !resultShell2.connected) {
                AdbClient.Result resultShell3 = NativeAdb.shell(context, found3.host, TCPIP_PORT, "id", 20000);
                if (resultShell3 != null && resultShell3.authorized) {
                    storeTcpipHost(context, found3.host);
                    ArrayList arrayList5 = new ArrayList();
                    Found found4 = new Found();
                    found4.host = found3.host;
                    found4.port = TCPIP_PORT;
                    arrayList5.add(found4);
                    return arrayList5;
                }
            } else {
                ArrayList arrayList6 = new ArrayList();
                arrayList6.add(localhost5555Candidate());
                return arrayList6;
            }
        }
        return null;
    }

    private static List<Found> storedConnectCandidates(Context context) {
        InetAddress loopbackAddress;
        ArrayList arrayList = new ArrayList();
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_ADB_TCPIP_HOST, "");
            if (string == null || string.isEmpty()) {
                string = Prefs.get(context).getString(Prefs.KEY_ADB_CONNECT_HOST, "");
            }
            if (string != null && !string.isEmpty()) {
                Found found = new Found();
                found.port = TCPIP_PORT;
                found.host = InetAddress.getByName(string);
                arrayList.add(found);
            }
            int i = Prefs.get(context).getInt(Prefs.KEY_ADB_CONNECT_PORT, 0);
            if (i > 0 && i != TCPIP_PORT) {
                String string2 = Prefs.get(context).getString(Prefs.KEY_ADB_CONNECT_HOST, "");
                Found found2 = new Found();
                found2.port = i;
                if (string2 == null || string2.isEmpty()) {
                    loopbackAddress = InetAddress.getLoopbackAddress();
                } else {
                    loopbackAddress = InetAddress.getByName(string2);
                }
                found2.host = loopbackAddress;
                arrayList.add(found2);
                return arrayList;
            }
            return arrayList;
        } catch (Exception e) {
            return arrayList; // M2: jadx dropped catch-road return
        }
    }

    static void ensureTcpip5555(Context context) {
        if (tcpipDone || !TCPIP_IN_FLIGHT.compareAndSet(false, true)) {
            return;
        }
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                AdbStarter.lambda$ensureTcpip5555$7(applicationContext);
            }
        }, "adb-tcpip-5555").start();
    }

    static /* synthetic */ void lambda$ensureTcpip5555$7(Context context) {
        try {
            tcpipDone = doEnsureTcpip5555(context);
        } catch (Exception e) {
        } finally {
            TCPIP_IN_FLIGHT.set(false);
        }
    }

    private static boolean doEnsureTcpip5555(Context context) {
        if (!NativeAdb.available(context)) {
            return false;
        }
        for (InetAddress inetAddress : tcpipHosts(context)) {
            AdbClient.Result resultShell = NativeAdb.shell(context, inetAddress, TCPIP_PORT, "id", 15000);
            if (resultShell != null && resultShell.authorized) {
                storeTcpipHost(context, inetAddress);
                OwnLog.log(context, "Bridge watchdog", "ADB fixed port 5555 already answering at " + inetAddress.getHostAddress());
                BridgeWatchdogService.kick(context);
                return true;
            }
        }
        ShellBridgeClient.Response responseTcpip5555 = ShellBridgeClient.tcpip5555(context);
        if (responseTcpip5555 != null && responseTcpip5555.ok) {
            OwnLog.log(context, "Bridge watchdog", "Bridge switched adbd to TCP 5555: " + responseTcpip5555.text);
            try {
                Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
            } catch (Exception e) {
            }
            for (InetAddress inetAddress2 : tcpipHosts(context)) {
                AdbClient.Result resultShell2 = NativeAdb.shell(context, inetAddress2, TCPIP_PORT, "id", 20000);
                if (resultShell2 != null && resultShell2.authorized) {
                    storeTcpipHost(context, inetAddress2);
                    OwnLog.log(context, "Bridge watchdog", "ADB reconnected on fixed port 5555 at " + inetAddress2.getHostAddress());
                    BridgeWatchdogService.kick(context);
                    return true;
                }
            }
            OwnLog.log(context, "Bridge watchdog", "Bridge set TCP 5555 but the reconnect is not authorized yet — accept the debugging prompt on the phone if shown");
            return false;
        }
        for (Found found : connectCandidates(context)) {
            if (found.port != TCPIP_PORT) {
                NativeAdb.Output outputTcpip = NativeAdb.tcpip(context, found.host, found.port, TCPIP_PORT);
                OwnLog.log(context, "Bridge watchdog", "adb tcpip 5555 via " + found.host.getHostAddress() + ":" + found.port + " -> " + ((outputTcpip == null || outputTcpip.text == null) ? "" : outputTcpip.text.trim()));
                NativeAdb.disconnect(context, found.host, found.port);
                try {
                    Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
                } catch (Exception e2) {
                }
                AdbClient.Result result = null;
                for (InetAddress inetAddress3 : tcpipHosts(context)) {
                    AdbClient.Result resultShell3 = NativeAdb.shell(context, inetAddress3, TCPIP_PORT, "id", 20000);
                    if (resultShell3 != null && resultShell3.authorized) {
                        storeTcpipHost(context, inetAddress3);
                        OwnLog.log(context, "Bridge watchdog", "ADB reconnected on fixed port 5555 at " + inetAddress3.getHostAddress());
                        BridgeWatchdogService.kick(context);
                        return true;
                    }
                    if (resultShell3 != null && resultShell3.connected) {
                        result = resultShell3;
                        break;
                    }
                    result = resultShell3;
                }
                OwnLog.log(context, "Bridge watchdog", "ADB port 5555 not authorized yet: " + (result == null ? "no result" : result.error) + " — accept the debugging prompt on the phone if shown");
                return false;
            }
        }
        OwnLog.log(context, "Bridge watchdog", "adb tcpip 5555: no wireless-debugging connection to switch from");
        return false;
    }

    private static List<InetAddress> tcpipHosts(Context context) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(localhost5555Host());
        for (Found found : storedConnectCandidates(context)) {
            if (found.port == TCPIP_PORT && found.host != null && !arrayList.contains(found.host)) {
                arrayList.add(found.host);
            }
        }
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces != null && networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterfaceNextElement = networkInterfaces.nextElement();
                if (networkInterfaceNextElement.isUp() && !networkInterfaceNextElement.isLoopback()) {
                    Enumeration<InetAddress> inetAddresses = networkInterfaceNextElement.getInetAddresses();
                    while (inetAddresses.hasMoreElements()) {
                        InetAddress inetAddressNextElement = inetAddresses.nextElement();
                        if ((inetAddressNextElement instanceof Inet4Address) && !inetAddressNextElement.isLoopbackAddress() && !arrayList.contains(inetAddressNextElement)) {
                            arrayList.add(inetAddressNextElement);
                        }
                    }
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private static void storeTcpipHost(Context context, InetAddress inetAddress) {
        if (inetAddress == null) {
            return;
        }
        Prefs.get(context).edit().putString(Prefs.KEY_ADB_TCPIP_HOST, inetAddress.getHostAddress()).apply();
    }

    private static List<Found> discoverOnce(final Context context, final String str, long j) {
        final List<Found> listSynchronizedList = Collections.synchronizedList(new ArrayList<Found>());
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        final AtomicReference atomicReference = new AtomicReference();
        lastDiscoverError = null;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: app.control.launcher.AdbStarter$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                atomicReference.set(AdbMdns.discover(context, str, new AdbMdns.Callback() { // from class: app.control.launcher.AdbStarter.4
                    @Override // app.control.launcher.AdbMdns.Callback
                    public void onFound(InetAddress inetAddress, int i, String str2) {
                        synchronized (listSynchronizedList) {
                            for (Found found : listSynchronizedList) {
                                if (found.port == i && found.host != null && found.host.equals(inetAddress)) {
                                    return;
                                }
                            }
                            Found found2 = new Found();
                            found2.host = inetAddress;
                            found2.port = i;
                            listSynchronizedList.add(found2);
                            countDownLatch.countDown();
                        }
                    }

                    @Override // app.control.launcher.AdbMdns.Callback
                    public void onError(String str2) {
                        AdbStarter.lastDiscoverError = str2;
                        countDownLatch.countDown();
                    }
                }));
            }
        });
        try {
            countDownLatch.await(j, TimeUnit.MILLISECONDS);
            if (!listSynchronizedList.isEmpty()) {
                Thread.sleep(1500L);
            }
        } catch (InterruptedException e) {
        }
        AdbMdns.Session session = (AdbMdns.Session) atomicReference.get();
        if (session != null) {
            session.stop();
        }
        return new ArrayList(listSynchronizedList);
    }

    private static AdbClient.Result tryStarter(Context context, List<Found> list, Found[] foundArr, Callback callback) {
        return tryShell(context, list, ShellBridgeClient.shellStarterCommand(context), 25000, foundArr, callback);
    }

    static List<String> forceStopViaAdb(Context context, List<String> list) {
        ArrayList arrayList = new ArrayList();
        Context applicationContext = context.getApplicationContext();
        StringBuilder sb = new StringBuilder();
        for (String str : list) {
            if (str != null && !str.equals(applicationContext.getPackageName()) && !BridgeControl.REFUSE_ALL.contains(str) && !BridgeControl.REFUSE_DESTRUCTIVE.contains(str) && str.matches("[A-Za-z0-9._]+")) {
                sb.append("am force-stop ").append(str).append("; ");
                arrayList.add(str);
            }
        }
        if (arrayList.isEmpty()) {
            return arrayList;
        }
        List<Found> listConnectCandidates = connectCandidates(applicationContext);
        if (listConnectCandidates.isEmpty()) {
            return new ArrayList();
        }
        AdbClient.Result resultTryShell = tryShell(applicationContext, listConnectCandidates, sb.toString(), 25000, new Found[1], null);
        boolean z = resultTryShell != null && resultTryShell.authorized;
        SmsControl.logDetailed(applicationContext, BridgeControl.ORIGIN_UI, "", "CLOSE ALL (ADB)", "Shell bridge", String.join(",", arrayList), z ? "Force-stopped over in-app ADB via " + AdbEndpoints.describe(resultTryShell.usedHost) : "ADB force-stop failed: " + (resultTryShell == null ? "no result" : resultTryShell.error));
        return z ? arrayList : new ArrayList();
    }

    private static AdbClient.Result tryShell(Context context, List<Found> list, String str, int i, Found[] foundArr, Callback callback) {
        AdbClient.Result resultShell;
        AdbClient.Result resultRunShell = null;
        for (Found found : list) {
            if (callback != null) {
                callback.onStatus("Trying " + found.host.getHostAddress() + ":" + found.port + "…");
            }
            if (NativeAdb.available(context)) {
                resultShell = NativeAdb.shell(context, found.host, found.port, str, i);
                if (resultShell.authorized || resultShell.connected) {
                    if (found.port == TCPIP_PORT && resultShell.authorized) {
                        storeTcpipHost(context, found.host);
                    }
                    foundArr[0] = found;
                    return resultShell;
                }
                if (callback != null) {
                    String strSubstring = resultShell.error == null ? "" : resultShell.error;
                    if (strSubstring.length() > 220) {
                        strSubstring = strSubstring.substring(0, 220);
                    }
                    callback.onStatus("Native adb failed: " + strSubstring + " — trying Control's built-in client…");
                }
            } else {
                resultShell = null;
            }
            if (found.port != TCPIP_PORT) {
                resultRunShell = AdbClient.runShell(context, found.host, found.port, str, i);
                foundArr[0] = found;
                if (resultRunShell.authorized || resultRunShell.connected) {
                    return resultRunShell;
                }
                if (callback != null) {
                    String strSubstring2 = resultRunShell.error != null ? resultRunShell.error : "";
                    if (strSubstring2.length() > 220) {
                        strSubstring2 = strSubstring2.substring(0, 220);
                    }
                    callback.onStatus("Trying " + found.host.getHostAddress() + ":" + found.port + " failed: " + strSubstring2);
                }
            } else if (resultShell != null) {
                foundArr[0] = found;
                resultRunShell = resultShell;
            }
        }
        return resultRunShell;
    }
}
