/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.net.Credentials;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.Process;
import android.os.SystemClock;
import android.util.Base64;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.eac.EACTags;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ShellBridgeMain {
    private static final int MAX_OUTPUT_CHARS = 350000;
    private static final int MAX_REQUEST_CHARS = 16384;
    public static final String SOCKET_NAME = "app.control.launcher.bridge.v1";
    public static final int TCP_PORT = 17391;
    public static final int VERSION = 20;
    private static volatile HoldEventParser activeHoldParser;
    private static String bugreportPath;
    private static java.lang.Process bugreportProcess;
    private static boolean holdStatusActive;
    private static long holdStatusFrames;
    private static long holdStatusHolds;
    private static String recordPath;
    private static java.lang.Process recordProcess;
    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$");
    private static final Pattern HOSTNAME_PATTERN = Pattern.compile("^(?=.{1,253}$)([A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}$");
    private static final Set<String> REFUSE_ALL = ProcessRules.REFUSE_ALL;
    private static final Set<String> REFUSE_DESTRUCTIVE = ProcessRules.REFUSE_DESTRUCTIVE;
    private static final Set<String> PERMISSIONS = new HashSet(Arrays.asList("android.permission.CAMERA", "android.permission.RECORD_AUDIO", "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION", "android.permission.POST_NOTIFICATIONS", "android.permission.READ_SMS", "android.permission.SEND_SMS", "android.permission.RECEIVE_SMS", "android.permission.READ_CONTACTS", "android.permission.WRITE_CONTACTS", "android.permission.READ_CALENDAR", "android.permission.WRITE_CALENDAR", "android.permission.BODY_SENSORS", "android.permission.READ_CALL_LOG", "android.permission.READ_PHONE_STATE", "android.permission.CALL_PHONE", "android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO", "android.permission.READ_MEDIA_AUDIO", "android.permission.READ_EXTERNAL_STORAGE", "android.permission.ACCESS_CONTENT_PROVIDERS_EXTERNALLY"));
    private static final Set<String> APP_OPS = new HashSet(Arrays.asList("CAMERA", "RECORD_AUDIO", "FINE_LOCATION", "COARSE_LOCATION", "POST_NOTIFICATION", "READ_SMS", "SEND_SMS", "RECEIVE_SMS", "READ_CONTACTS", "READ_CALENDAR", "BODY_SENSORS", "READ_CALL_LOG", "READ_PHONE_STATE", "CALL_PHONE", "WAKE_LOCK", "MONITOR_LOCATION", "GET_USAGE_STATS", "SCHEDULE_EXACT_ALARM"));
    private static final Set<String> APP_OP_MODES = new HashSet(Arrays.asList("allow", "ignore", "deny", "default", "foreground"));
    private static int expectedAppUid = -1;
    // 3.367 JDWP relay: bridge runs as shell, which
    // may connect the debuggable app's abstract
    // @jdwp-<pid> socket that SELinux refuses to
    // other apps; relay it to loopback TCP for the
    // JDWP panel. One relay at a time.
    private static ServerSocket jdwpRelayServer;
    private static Socket jdwpRelayTcp;
    private static LocalSocket jdwpRelayLocal;
    private static int jdwpRelayPid = -1;
    private static String bridgeToken = "";
    private static final Object RECORD_LOCK = new Object();
    private static final Object BUGREPORT_LOCK = new Object();
    private static final Object HOLD_STATUS_LOCK = new Object();
    private static String holdStatusDevice = "";
    private static String holdStatusEndReason = "";

    private ShellBridgeMain() {
    }

    public static void main(String[] strArr) {
        if (strArr.length < 2) {
            System.err.println("Usage: ShellBridgeMain <control-app-uid> <bridge-token>");
            return;
        }
        try {
            expectedAppUid = Integer.parseInt(strArr[0]);
            bridgeToken = strArr[1];
            if (bridgeToken.length() < 24) {
                System.err.println("Bridge token is too short");
                return;
            }
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ShellBridgeMain.serveTcp();
                }
            }, "control-bridge-tcp");
            thread.setDaemon(true);
            thread.start();
            serveLocal();
        } catch (Exception e) {
            System.err.println("Invalid app UID");
        }
    }

    private static void serveLocal() {
        try {
            LocalServerSocket localServerSocket = new LocalServerSocket(SOCKET_NAME);
            try {
                System.err.println("Control shell bridge listening as uid=" + Process.myUid());
                while (true) {
                    final LocalSocket localSocketAccept = localServerSocket.accept();
                    Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda7
                        @Override // java.lang.Runnable
                        public final void run() {
                            ShellBridgeMain.handleLocal(localSocketAccept);
                        }
                    }, "control-bridge-local-client");
                    thread.setDaemon(true);
                    thread.start();
                }
            } catch (Throwable th) {
                try {
                    localServerSocket.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
            System.err.println("Local bridge stopped: " + String.valueOf(e));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void serveTcp() {
        try {
            ServerSocket serverSocket = new ServerSocket(TCP_PORT, 8, InetAddress.getByName("127.0.0.1"));
            while (true) {
                try {
                    final Socket socketAccept = serverSocket.accept();
                    Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda12
                        @Override // java.lang.Runnable
                        public final void run() {
                            ShellBridgeMain.handleTcp(socketAccept);
                        }
                    }, "control-bridge-tcp-client");
                    thread.setDaemon(true);
                    thread.start();
                } catch (Throwable th) {
                    try {
                        serverSocket.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            }
        } catch (Exception e) {
            System.err.println("TCP bridge unavailable: " + String.valueOf(e));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void handleLocal(LocalSocket localSocket) {
        try {
            try {
                Credentials peerCredentials = localSocket.getPeerCredentials();
                handleConnection(localSocket.getInputStream(), localSocket.getOutputStream(), peerCredentials != null && peerCredentials.getUid() == expectedAppUid, true);
                if (localSocket != null) {
                    localSocket.close();
                }
            } catch (Throwable th) {
                if (localSocket != null) {
                    try {
                        localSocket.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            System.err.println("Local bridge request failed: " + String.valueOf(e));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void handleTcp(Socket socket) {
        try {
            try {
                handleConnection(socket.getInputStream(), socket.getOutputStream(), socket.getInetAddress() != null && socket.getInetAddress().isLoopbackAddress(), false);
                if (socket != null) {
                    socket.close();
                }
            } catch (Throwable th) {
                if (socket != null) {
                    try {
                        socket.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            System.err.println("TCP bridge request failed: " + String.valueOf(e));
        }
    }

    // 3.367 JDWP attach roads (shell side).
    private static JSONObject jdwpOp367(String op,
            JSONObject req, JSONObject resp) {
        try {
            if ("JDWP_PID".equals(op)) {
                String pkg = req.optString("package", "");
                if (!PACKAGE_PATTERN.matcher(pkg)
                        .matches()) {
                    put(resp, "ok", false);
                    put(resp, "error",
                            "package refused: " + pkg);
                    return resp;
                }
                String out = runFixed(new String[]{
                        "/system/bin/pidof", pkg});
                int pid = -1;
                if (out != null) {
                    for (String tok : out.trim()
                            .split("\\s+")) {
                        try {
                            pid = Integer.parseInt(tok);
                            break;
                        } catch (Throwable ignored) {
                        }
                    }
                }
                put(resp, "ok", pid > 0);
                put(resp, "pid", Integer.valueOf(pid));
                put(resp, "data", String.valueOf(pid));
                put(resp, "text", "pidof " + pkg + " -> "
                        + (pid > 0 ? String.valueOf(pid)
                                : "not running"));
                if (pid <= 0) {
                    put(resp, "error", pkg
                            + " is not running (pidof"
                            + " found no process)");
                }
                return resp;
            }
            if ("JDWP_STOP".equals(op)) {
                jdwpRelayStop367();
                put(resp, "ok", true);
                put(resp, "text", "jdwp relay stopped");
                return resp;
            }
            if ("JDWP_RELAY".equals(op)) {
                int pid = req.optInt("pid", -1);
                if (pid <= 0) {
                    put(resp, "ok", false);
                    put(resp, "error",
                            "JDWP_RELAY needs pid>0");
                    return resp;
                }
                jdwpRelayStop367();
                // Probe the abstract socket first so a
                // refusal is reported exactly, before
                // handing back a port that would hang.
                LocalSocket probe = jdwpConnect367(pid);
                probe.close();
                final ServerSocket server =
                        new ServerSocket(0, 1,
                                InetAddress.getByName(
                                        "127.0.0.1"));
                jdwpRelayServer = server;
                jdwpRelayPid = pid;
                final int relayPid = pid;
                Thread t = new Thread(() -> {
                    try {
                        Socket tcp = server.accept();
                        jdwpRelayTcp = tcp;
                        LocalSocket local =
                                jdwpConnect367(relayPid);
                        jdwpRelayLocal = local;
                        Thread up = new Thread(() ->
                                pump367(tcp, local),
                                "jdwp-relay-up");
                        up.setDaemon(true);
                        up.start();
                        pump367(local, tcp);
                    } catch (Throwable ignored) {
                    } finally {
                        jdwpRelayStop367();
                    }
                }, "jdwp-relay-367");
                t.setDaemon(true);
                t.start();
                put(resp, "ok", true);
                put(resp, "port", Integer.valueOf(
                        server.getLocalPort()));
                put(resp, "data", String.valueOf(
                        server.getLocalPort()));
                put(resp, "pid", Integer.valueOf(pid));
                put(resp, "text", "jdwp relay @jdwp-"
                        + pid + " -> 127.0.0.1:"
                        + server.getLocalPort()
                        + " (shell uid "
                        + Process.myUid() + ")");
                return resp;
            }
            put(resp, "ok", false);
            put(resp, "error", "unknown JDWP op " + op);
            return resp;
        } catch (Throwable t) {
            put(resp, "ok", false);
            put(resp, "error", op + " failed: " + t);
            return resp;
        }
    }

    private static LocalSocket jdwpConnect367(int pid)
            throws Exception {
        Throwable last = null;
        for (String name : new String[]{
                "jdwp-" + pid, String.valueOf(pid)}) {
            LocalSocket local = new LocalSocket();
            try {
                local.connect(new LocalSocketAddress(
                        name, LocalSocketAddress
                                .Namespace.ABSTRACT),
                        4000);
                return local;
            } catch (Throwable t) {
                last = t;
                try { local.close(); }
                catch (Throwable ignored) {}
            }
        }
        throw new Exception("abstract @jdwp-" + pid
                + " refused even as shell: " + last
                + " (target debuggable + running?)");
    }

    private static void pump367(Socket tcp,
            LocalSocket local) {
        try {
            InputStream in = tcp.getInputStream();
            OutputStream out = local.getOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                out.flush();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void pump367(LocalSocket local,
            Socket tcp) {
        try {
            InputStream in = local.getInputStream();
            OutputStream out = tcp.getOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                out.flush();
            }
        } catch (Throwable ignored) {
        }
    }

    private static synchronized void jdwpRelayStop367() {
        try {
            if (jdwpRelayTcp != null) {
                jdwpRelayTcp.close();
            }
        } catch (Throwable ignored) {}
        try {
            if (jdwpRelayLocal != null) {
                jdwpRelayLocal.close();
            }
        } catch (Throwable ignored) {}
        try {
            if (jdwpRelayServer != null) {
                jdwpRelayServer.close();
            }
        } catch (Throwable ignored) {}
        jdwpRelayTcp = null;
        jdwpRelayLocal = null;
        jdwpRelayServer = null;
        jdwpRelayPid = -1;
    }

    private static void handleConnection(InputStream inputStream, OutputStream outputStream, boolean z, boolean z2) throws Exception {
        JSONObject jSONObject;
        String line = readLine(inputStream);
        if (line != null && line.length() <= 16384) {
            try {
                jSONObject = new JSONObject(line);
            } catch (Exception e) {
                jSONObject = null;
            }
        } else {
            jSONObject = null;
        }
        String strOptString = jSONObject == null ? "" : jSONObject.optString("op", "");
        if ("HOLD_WATCH".equals(strOptString) || "LOGCAT_TAIL".equals(strOptString)) {
            if (!z || !bridgeToken.equals(jSONObject.optString("token", ""))) {
                JSONObject jSONObject2 = new JSONObject();
                put(jSONObject2, "version", 20);
                put(jSONObject2, "ok", false);
                put(jSONObject2, "error", "Streaming op refused: transport or token.");
                writeLine(outputStream, jSONObject2.toString());
                return;
            }
            if ("HOLD_WATCH".equals(strOptString)) {
                streamHoldWatch(inputStream, outputStream, jSONObject);
                return;
            } else {
                streamLogcatTail(inputStream, outputStream, jSONObject);
                return;
            }
        }
        writeLine(outputStream, handleRequest(line, z, z2).toString());
    }

    private static void streamHoldWatch(final InputStream inputStream, final OutputStream outputStream, JSONObject jSONObject) {
        TouchDeviceProbe.Device devicePick;
        String line;
        System.err.println("Hold watch starting");
        double dOptDouble = jSONObject.optDouble("radiusNorm", 0.03d);
        double d = (dOptDouble <= 0.0d || dOptDouble > 0.2d) ? 0.03d : dOptDouble;
        long jOptLong = jSONObject.optLong("holdMs", 1000L);
        long j = (jOptLong < 500 || jOptLong > NotifyPolicy.TALKING_REFRESH_MS) ? 1000L : jOptLong;
        try {
            devicePick = TouchDeviceProbe.pick(TouchDeviceProbe.parse(runFixed(new String[]{"/system/bin/getevent", "-p"})));
        } catch (Exception e) {
            devicePick = null;
        }
        if (devicePick == null) {
            writeLineQuiet(outputStream, "{\"ok\":false,\"error\":\"No touchscreen input device found.\"}");
            System.err.println("Hold watch ended: no touchscreen device");
            synchronized (HOLD_STATUS_LOCK) {
                holdStatusActive = false;
                holdStatusDevice = "";
                holdStatusEndReason = "No touchscreen input device found.";
            }
            return;
        }
        if (!Pattern.matches("^/dev/input/event\\d+$", devicePick.path)) {
            writeLineQuiet(outputStream, "{\"ok\":false,\"error\":\"Touchscreen device path refused.\"}");
            System.err.println("Hold watch ended: device path refused");
            synchronized (HOLD_STATUS_LOCK) {
                holdStatusActive = false;
                holdStatusDevice = "";
                holdStatusEndReason = "Touchscreen device path refused.";
            }
            return;
        }
        System.err.println("Hold watch device: " + devicePick.path + " (" + devicePick.name + ")");
        String str = devicePick.path + " (" + devicePick.name + ")";
        synchronized (HOLD_STATUS_LOCK) {
            holdStatusDevice = str;
            holdStatusActive = true;
            holdStatusEndReason = "";
        }
        final boolean[] zArr = {false};
        final java.lang.Process[] processArr = {null};
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeMain.lambda$streamHoldWatch$2(inputStream, zArr, processArr);
            }
        }, "control-bridge-holdwatch-drain");
        thread.setDaemon(true);
        thread.start();
        final HoldEventParser holdEventParser = new HoldEventParser(devicePick.minX, devicePick.maxX, devicePick.minY, devicePick.maxY, d, j, new HoldEventParser.Listener() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda10
            @Override // app.control.launcher.HoldEventParser.Listener
            public final void onHold(HoldEventParser.Hold hold) {
                ShellBridgeMain.lambda$streamHoldWatch$3(zArr, outputStream, hold);
            }
        });
        activeHoldParser = holdEventParser;
        final boolean[] zArr2 = {false};
        Thread thread2 = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeMain.lambda$streamHoldWatch$4(zArr2, zArr, holdEventParser);
            }
        }, "control-bridge-holdwatch-eval");
        thread2.setDaemon(true);
        thread2.start();
        try {
            if (!writeLineQuiet(outputStream, "{\"ok\":true,\"op\":\"HOLD_WATCH\"}")) {
                zArr2[0] = true;
                thread2.interrupt();
                java.lang.Process process = processArr[0];
                if (process != null) {
                    process.destroyForcibly();
                }
                long jFramesSeen = holdEventParser.framesSeen();
                long jHoldsFired = holdEventParser.holdsFired();
                synchronized (HOLD_STATUS_LOCK) {
                    holdStatusFrames = jFramesSeen;
                    holdStatusHolds = jHoldsFired;
                    holdStatusActive = false;
                }
                activeHoldParser = null;
                System.err.println("Hold watch ended");
                return;
            }
            java.lang.Process processStart = new ProcessBuilder("/system/bin/getevent", "-t", devicePick.path).redirectErrorStream(true).start();
            processArr[0] = processStart;
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(processStart.getInputStream(), StandardCharsets.UTF_8));
            while (!zArr[0] && (line = bufferedReader.readLine()) != null) {
                holdEventParser.feedLine(line);
            }
            zArr2[0] = true;
            thread2.interrupt();
            java.lang.Process process2 = processArr[0];
            if (process2 != null) {
                process2.destroyForcibly();
            }
            long jFramesSeen2 = holdEventParser.framesSeen();
            long jHoldsFired2 = holdEventParser.holdsFired();
            synchronized (HOLD_STATUS_LOCK) {
                holdStatusFrames = jFramesSeen2;
                holdStatusHolds = jHoldsFired2;
                holdStatusActive = false;
            }
        } catch (Exception e2) {
            zArr2[0] = true;
            thread2.interrupt();
            java.lang.Process process3 = processArr[0];
            if (process3 != null) {
                process3.destroyForcibly();
            }
            long jFramesSeen3 = holdEventParser.framesSeen();
            long jHoldsFired3 = holdEventParser.holdsFired();
            synchronized (HOLD_STATUS_LOCK) {
                holdStatusFrames = jFramesSeen3;
                holdStatusHolds = jHoldsFired3;
                holdStatusActive = false;
            }
        } catch (Throwable th) {
            zArr2[0] = true;
            thread2.interrupt();
            java.lang.Process process4 = processArr[0];
            if (process4 != null) {
                process4.destroyForcibly();
            }
            long jFramesSeen4 = holdEventParser.framesSeen();
            long jHoldsFired4 = holdEventParser.holdsFired();
            synchronized (HOLD_STATUS_LOCK) {
                holdStatusFrames = jFramesSeen4;
                holdStatusHolds = jHoldsFired4;
                holdStatusActive = false;
                activeHoldParser = null;
                System.err.println("Hold watch ended");
                throw th;
            }
        }
        activeHoldParser = null;
        System.err.println("Hold watch ended");
    }

    static /* synthetic */ void lambda$streamHoldWatch$2(InputStream inputStream, boolean[] zArr, java.lang.Process[] processArr) {
        try {
            do {
            } while (inputStream.read(new byte[64]) >= 0);
        } catch (Exception e) {
        }
        zArr[0] = true;
        java.lang.Process process = processArr[0];
        if (process != null) {
            process.destroyForcibly();
        }
    }

    static /* synthetic */ void lambda$streamHoldWatch$3(boolean[] zArr, OutputStream outputStream, HoldEventParser.Hold hold) {
        if (zArr[0]) {
            return;
        }
        String str = "{\"hold\":true,\"nx\":" + hold.nx + ",\"ny\":" + hold.ny + "}";
        synchronized (outputStream) {
            if (!writeLineQuiet(outputStream, str)) {
                zArr[0] = true;
            }
        }
    }

    static /* synthetic */ void lambda$streamHoldWatch$4(boolean[] zArr, boolean[] zArr2, HoldEventParser holdEventParser) {
        while (!zArr[0] && !zArr2[0]) {
            try {
                Thread.sleep(100L);
                if (!zArr[0] && !zArr2[0]) {
                    holdEventParser.evaluateAt(SystemClock.uptimeMillis());
                } else {
                    return;
                }
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:54:0x011a A[PHI: r10
      0x011a: PHI (r10v5 java.lang.Process) = (r10v4 java.lang.Process), (r10v15 java.lang.Process) binds: [B:53:0x0118, B:43:0x0102] A[DONT_GENERATE, DONT_INLINE]] */
    private static void streamLogcatTail(final InputStream inputStream, OutputStream outputStream, JSONObject jSONObject) {
        java.lang.Process process;
        String line;
        System.err.println("Logcat tail starting");
        int iOptInt = jSONObject.optInt("maxLines", 200);
        if (iOptInt < 50) {
            iOptInt = 50;
        }
        if (iOptInt > 1000) {
            iOptInt = 1000;
        }
        String lowerCase = jSONObject.optString("query", "").trim().toLowerCase();
        final boolean[] zArr = {false};
        final java.lang.Process[] processArr = {null};
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeMain.lambda$streamLogcatTail$5(inputStream, zArr, processArr);
            }
        }, "control-bridge-logcat-drain");
        thread.setDaemon(true);
        thread.start();
        try {
            if (!writeLineQuiet(outputStream, "{\"ok\":true,\"op\":\"LOGCAT_TAIL\"}")) {
                java.lang.Process process2 = processArr[0];
                if (process2 != null) {
                    process2.destroyForcibly();
                }
                System.err.println("Logcat tail ended");
                return;
            }
            java.lang.Process processStart = new ProcessBuilder("/system/bin/logcat", "-T", "20", "-v", "threadtime").redirectErrorStream(true).start();
            processArr[0] = processStart;
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(processStart.getInputStream(), StandardCharsets.UTF_8));
            int i = 0;
            while (!zArr[0] && (line = bufferedReader.readLine()) != null) {
                if (lowerCase.isEmpty() || line.toLowerCase().contains(lowerCase)) {
                    JSONObject jSONObject2 = new JSONObject();
                    put(jSONObject2, "line", line);
                    synchronized (outputStream) {
                        if (!writeLineQuiet(outputStream, jSONObject2.toString())) {
                            zArr[0] = true;
                            break;
                        }
                        i++;
                        if (i >= iOptInt) {
                            JSONObject jSONObject3 = new JSONObject();
                            put(jSONObject3, "done", true);
                            put(jSONObject3, "reason", "Line cap reached (" + iOptInt + " lines).");
                            writeLineQuiet(outputStream, jSONObject3.toString());
                            break;
                        }
                    }
                }
            }
            process = processArr[0];
            if (process != null) {
                process.destroyForcibly();
            }
        } catch (Exception e) {
            process = processArr[0];
            if (process != null) {
                process.destroyForcibly();
            }
        } catch (Throwable th) {
            java.lang.Process process3 = processArr[0];
            if (process3 != null) {
                process3.destroyForcibly();
            }
            System.err.println("Logcat tail ended");
            throw th;
        }
        System.err.println("Logcat tail ended");
    }

    static /* synthetic */ void lambda$streamLogcatTail$5(InputStream inputStream, boolean[] zArr, java.lang.Process[] processArr) {
        try {
            do {
            } while (inputStream.read(new byte[64]) >= 0);
        } catch (Exception e) {
        }
        zArr[0] = true;
        java.lang.Process process = processArr[0];
        if (process != null) {
            process.destroyForcibly();
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:1069:0x1c8c A[Catch: Exception -> 0x1ca9, TryCatch #3 {Exception -> 0x1ca9, blocks: (B:3:0x0008, B:5:0x0030, B:9:0x0042, B:12:0x0048, B:15:0x0052, B:17:0x0068, B:19:0x0079, B:20:0x008e, B:249:0x0408, B:250:0x040b, B:1071:0x1c92, B:1072:0x1c97, B:251:0x040f, B:1067:0x1c71, B:1069:0x1c8c, B:252:0x0422, B:256:0x0465, B:255:0x045f, B:257:0x047a, B:259:0x0491, B:261:0x04a3, B:265:0x04c3, B:267:0x04c9, B:272:0x04ec, B:275:0x050a, B:276:0x0511, B:284:0x051d, B:283:0x051a, B:285:0x051e, B:286:0x052d, B:288:0x053c, B:289:0x0546, B:290:0x054d, B:291:0x054e, B:293:0x056b, B:295:0x0576, B:297:0x058a, B:298:0x058e, B:299:0x0595, B:300:0x0596, B:301:0x059d, B:302:0x059e, B:303:0x05a5, B:304:0x05a6, B:306:0x05b4, B:309:0x05c2, B:310:0x05e0, B:311:0x05e1, B:316:0x05f9, B:318:0x05ff, B:320:0x0613, B:321:0x0617, B:322:0x061e, B:323:0x061f, B:324:0x0624, B:325:0x0625, B:326:0x062c, B:327:0x062d, B:329:0x063c, B:332:0x0654, B:333:0x067d, B:334:0x069b, B:335:0x069c, B:336:0x06a3, B:337:0x06a4, B:338:0x06b6, B:339:0x06c0, B:341:0x06cf, B:343:0x06eb, B:344:0x06ef, B:345:0x06f6, B:346:0x06f7, B:347:0x06fe, B:348:0x06ff, B:349:0x0709, B:351:0x0728, B:353:0x072e, B:355:0x0735, B:357:0x0741, B:359:0x074a, B:361:0x0758, B:363:0x0762, B:370:0x0779, B:371:0x07a8, B:372:0x07af, B:368:0x0773, B:373:0x07b0, B:374:0x07ce, B:375:0x07cf, B:376:0x07d6, B:377:0x07d7, B:378:0x07de, B:379:0x07df, B:380:0x07e6, B:381:0x07e7, B:383:0x07fd, B:385:0x0803, B:386:0x0811, B:387:0x0818, B:388:0x0819, B:389:0x0820, B:390:0x0821, B:392:0x0833, B:395:0x083a, B:396:0x0841, B:397:0x0842, B:400:0x0849, B:401:0x0853, B:403:0x0866, B:405:0x0882, B:406:0x0886, B:407:0x088d, B:408:0x088e, B:409:0x0895, B:410:0x0896, B:412:0x08aa, B:414:0x08b6, B:416:0x08bf, B:418:0x08d1, B:419:0x08f6, B:420:0x0914, B:421:0x0915, B:422:0x0933, B:423:0x0934, B:424:0x093b, B:425:0x093c, B:429:0x0954, B:431:0x0960, B:434:0x096c, B:435:0x098a, B:436:0x098b, B:438:0x0997, B:441:0x09a3, B:442:0x09c1, B:443:0x09c2, B:445:0x09ce, B:447:0x09da, B:449:0x09e2, B:451:0x09f6, B:452:0x09fa, B:453:0x0a01, B:454:0x0a02, B:455:0x0a20, B:456:0x0a21, B:457:0x0a28, B:458:0x0a29, B:459:0x0a33, B:463:0x0a46, B:465:0x0a54, B:470:0x0a6c, B:472:0x0a78, B:473:0x0a7c, B:474:0x0a83, B:475:0x0a84, B:476:0x0a8b, B:477:0x0a8c, B:478:0x0a8e, B:488:0x0acb, B:489:0x0acc, B:490:0x0ace, B:501:0x0aee, B:502:0x0aef, B:503:0x0af1, B:517:0x0b4c, B:518:0x0b4d, B:519:0x0b4f, B:533:0x0b92, B:534:0x0b93, B:535:0x0b95, B:546:0x0bb5, B:547:0x0bb6, B:549:0x0bc3, B:550:0x0bc5, B:564:0x0c1a, B:565:0x0c1b, B:566:0x0c22, B:567:0x0c23, B:569:0x0c31, B:571:0x0c38, B:573:0x0c40, B:575:0x0c48, B:577:0x0c50, B:580:0x0c58, B:581:0x0c81, B:585:0x0ca7, B:586:0x0cbe, B:584:0x0c8e, B:587:0x0cbf, B:589:0x0ccd, B:591:0x0ce3, B:592:0x0d02, B:593:0x0d09, B:594:0x0d0a, B:595:0x0d11, B:596:0x0d12, B:598:0x0d3c, B:600:0x0d42, B:602:0x0d48, B:604:0x0d4e, B:606:0x0d55, B:608:0x0d6b, B:609:0x0d6f, B:610:0x0d76, B:611:0x0d77, B:612:0x0d7e, B:613:0x0d7f, B:614:0x0d86, B:615:0x0d87, B:617:0x0d9d, B:619:0x0da3, B:621:0x0dd4, B:622:0x0dd8, B:623:0x0ddf, B:624:0x0de0, B:625:0x0de7, B:626:0x0de8, B:628:0x0df4, B:633:0x0e02, B:634:0x0e09, B:636:0x0e0c, B:638:0x0e15, B:642:0x0e24, B:644:0x0e47, B:645:0x0e4b, B:646:0x0e52, B:637:0x0e11, B:647:0x0e53, B:648:0x0e5a, B:649:0x0e5b, B:651:0x0e69, B:653:0x0e75, B:655:0x0e7d, B:657:0x0e8f, B:658:0x0eae, B:659:0x0eb5, B:660:0x0eb6, B:661:0x0ed4, B:662:0x0ed5, B:663:0x0edc, B:664:0x0edd, B:668:0x0ef0, B:670:0x0f06, B:672:0x0f16, B:674:0x0f26, B:676:0x0f2e, B:678:0x0f3c, B:679:0x0f67, B:680:0x0f6e, B:681:0x0f6f, B:682:0x0f8d, B:683:0x0f8e, B:684:0x0f93, B:685:0x0f94, B:686:0x0f9b, B:687:0x0f9c, B:689:0x0fb2, B:690:0x0fc0, B:691:0x0fc7, B:692:0x0fc8, B:694:0x0fe9, B:696:0x0ff5, B:698:0x0ffd, B:700:0x1038, B:702:0x1040, B:703:0x105b, B:704:0x1079, B:705:0x107a, B:706:0x1098, B:707:0x1099, B:708:0x10a0, B:709:0x10a1, B:711:0x10ae, B:713:0x10ba, B:715:0x10c2, B:717:0x10dd, B:718:0x10e1, B:719:0x10e8, B:720:0x10e9, B:721:0x1107, B:722:0x1108, B:723:0x110f, B:724:0x1110, B:726:0x1124, B:728:0x1130, B:730:0x1138, B:732:0x1167, B:733:0x116b, B:734:0x1172, B:735:0x1173, B:736:0x1191, B:737:0x1192, B:738:0x1199, B:739:0x119a, B:740:0x11c4, B:742:0x11dc, B:743:0x11e0, B:744:0x11e7, B:745:0x11e8, B:747:0x1206, B:748:0x120a, B:749:0x1211, B:750:0x1212, B:752:0x122a, B:758:0x1248, B:755:0x1237, B:757:0x1241, B:759:0x124b, B:760:0x1263, B:761:0x1264, B:763:0x126b, B:765:0x127f, B:766:0x12a4, B:767:0x12c4, B:768:0x12c5, B:769:0x12cc, B:770:0x12cd, B:772:0x12dc, B:774:0x12f0, B:775:0x1307, B:776:0x130e, B:777:0x130f, B:778:0x1316, B:779:0x1317, B:780:0x1334, B:782:0x133a, B:784:0x1346, B:786:0x134e, B:787:0x1352, B:788:0x1358, B:790:0x136d, B:792:0x1375, B:794:0x1389, B:795:0x13aa, B:796:0x13b1, B:797:0x13b2, B:798:0x13d0, B:799:0x13d1, B:800:0x13d8, B:801:0x13d9, B:803:0x13f1, B:804:0x1418, B:805:0x141f, B:806:0x1420, B:810:0x1433, B:812:0x1447, B:814:0x1450, B:832:0x14cb, B:836:0x14ef, B:835:0x14d8, B:820:0x1468, B:824:0x1484, B:828:0x14b1, B:827:0x149a, B:837:0x1508, B:841:0x1519, B:845:0x1528, B:849:0x154c, B:848:0x1535, B:850:0x1565, B:854:0x1576, B:858:0x1585, B:862:0x15a9, B:861:0x1592, B:863:0x15c2, B:867:0x15d3, B:871:0x15e2, B:875:0x1606, B:874:0x15ef, B:876:0x161f, B:880:0x1631, B:884:0x1640, B:888:0x1664, B:887:0x164d, B:889:0x167d, B:891:0x1698, B:906:0x16cf, B:910:0x1704, B:909:0x16ed, B:896:0x16a9, B:897:0x16b0, B:898:0x16b1, B:911:0x1727, B:912:0x172e, B:914:0x1730, B:915:0x1737, B:916:0x1738, B:917:0x173f, B:918:0x1740, B:920:0x1750, B:922:0x1759, B:925:0x1762, B:926:0x1769, B:927:0x176a, B:929:0x177e, B:932:0x178b, B:933:0x1792, B:934:0x1793, B:936:0x179b, B:937:0x17ac, B:939:0x17c7, B:941:0x17e3, B:945:0x1807, B:944:0x17f0, B:946:0x1824, B:950:0x183d, B:957:0x1864, B:961:0x1888, B:960:0x1871, B:962:0x18a9, B:966:0x18c3, B:970:0x18d9, B:974:0x18fd, B:973:0x18e6, B:975:0x1924, B:977:0x1944, B:978:0x1967, B:979:0x1983, B:980:0x1984, B:982:0x1997, B:984:0x19a0, B:989:0x19b3, B:991:0x19b7, B:995:0x19c2, B:996:0x19e3, B:997:0x19ea, B:983:0x199c, B:998:0x19eb, B:1002:0x1a22, B:1001:0x1a0b, B:1003:0x1a3b, B:1005:0x1a57, B:1007:0x1a5f, B:1011:0x1a96, B:1010:0x1a7f, B:1012:0x1ac3, B:1013:0x1aca, B:1014:0x1acb, B:1015:0x1ad2, B:1016:0x1ad3, B:1018:0x1ae8, B:1022:0x1af8, B:1026:0x1b07, B:1030:0x1b2b, B:1029:0x1b14, B:1031:0x1b4c, B:1032:0x1b53, B:1033:0x1b54, B:1035:0x1b69, B:1036:0x1b79, B:1037:0x1b80, B:1038:0x1b81, B:1039:0x1bad, B:1040:0x1bbb, B:1041:0x1bcc, B:1042:0x1bdd, B:1043:0x1bef, B:1050:0x1c00, B:1051:0x1c07, B:1060:0x1c3c, B:1065:0x1c44, B:1049:0x1bfc, B:1046:0x1bf5, B:1066:0x1c45, B:22:0x0093, B:25:0x009e, B:28:0x00aa, B:31:0x00b6, B:34:0x00c1, B:37:0x00cd, B:40:0x00d8, B:43:0x00e3, B:46:0x00ef, B:49:0x00fb, B:52:0x0107, B:55:0x0113, B:58:0x011f, B:61:0x012a, B:64:0x0136, B:67:0x0142, B:70:0x014e, B:73:0x015a, B:76:0x0166, B:79:0x0172, B:82:0x017e, B:85:0x018a, B:88:0x0196, B:91:0x01a2, B:94:0x01ae, B:97:0x01ba, B:100:0x01c6, B:103:0x01d2, B:106:0x01de, B:109:0x01ea, B:112:0x01f6, B:115:0x0202, B:118:0x020c, B:121:0x0218, B:124:0x0224, B:127:0x0230, B:130:0x023c, B:133:0x0247, B:136:0x0252, B:139:0x025e, B:142:0x026a, B:145:0x0276, B:148:0x0282, B:151:0x028e, B:154:0x029a, B:157:0x02a6, B:160:0x02b2, B:163:0x02be, B:166:0x02ca, B:169:0x02d6, B:172:0x02e2, B:175:0x02ee, B:178:0x02fa, B:181:0x0306, B:184:0x0312, B:187:0x031e, B:190:0x032a, B:193:0x0336, B:196:0x0342, B:199:0x034e, B:202:0x035a, B:205:0x0366, B:208:0x0371, B:211:0x037d, B:214:0x0389, B:217:0x0394, B:220:0x03a0, B:223:0x03ab, B:226:0x03b6, B:229:0x03c1, B:232:0x03cc, B:235:0x03d7, B:238:0x03e2, B:241:0x03ed, B:244:0x03f8, B:1073:0x1c98, B:1052:0x1c08, B:1054:0x1c25, B:1055:0x1c27, B:1057:0x1c32, B:1058:0x1c34, B:1059:0x1c3b, B:901:0x16bb, B:479:0x0a8f, B:481:0x0a93, B:483:0x0ac4, B:482:0x0a9a, B:504:0x0af2, B:506:0x0af6, B:509:0x0aff, B:510:0x0b06, B:511:0x0b07, B:512:0x0b45, B:491:0x0acf, B:493:0x0adb, B:495:0x0ae3, B:496:0x0ae7, B:520:0x0b50, B:522:0x0b54, B:528:0x0b8b, B:523:0x0b5b, B:527:0x0b7a, B:536:0x0b96, B:538:0x0ba2, B:540:0x0baa, B:541:0x0bae, B:258:0x0486, B:551:0x0bc6, B:553:0x0bca, B:556:0x0bd3, B:557:0x0bda, B:558:0x0bdb, B:559:0x0c14, B:279:0x0514), top: B:1091:0x0008, inners: #0, #1, #4, #6, #7, #8, #9, #10, #11, #12 }] */
    /* JADX WARN: Code duplicated, block: B:21:0x0091  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private static JSONObject handleRequest(String str, boolean z, boolean z2) {
        String string;
        String[] strArrDisableCommand;
        String str2;
        String str3;
        String[] strArrKeyEventCommand;
        String strLongTaskStatus;
        String strComposeLongTaskStatus;
        String strComposeLongTaskStatus2;
        String strLongTaskStatus2;
        String strComposeLongTaskStatus3;
        String deviceIdleState;
        boolean zConfigReadbackMatches;
        String str4;
        JSONObject jSONObject = new JSONObject();
        try {
            byte b = 20;
            put(jSONObject, "version", 20);
            put(jSONObject, "bridgeUid", Integer.valueOf(Process.myUid()));
            put(jSONObject, "bridgePid", Integer.valueOf(Process.myPid()));
            if (!z) {
                put(jSONObject, "ok", false);
                if (z2) {
                    str4 = "Caller UID is not Control's app UID.";
                } else {
                    str4 = "Only loopback callers are accepted.";
                }
                put(jSONObject, "error", str4);
                return jSONObject;
            }
            if (str != null && str.length() <= 16384) {
                JSONObject jSONObject2 = new JSONObject(str);
                if (!bridgeToken.equals(jSONObject2.optString("token", ""))) {
                    put(jSONObject, "ok", false);
                    put(jSONObject, "error", "Bridge token rejected.");
                    return jSONObject;
                }
                String strOptString = jSONObject2.optString("op", "");
                if (strOptString.startsWith("JDWP_")) {
                    return jdwpOp367(strOptString,
                            jSONObject2, jSONObject);
                }
                int currentUser = -1;
                switch (strOptString.hashCode()) {
                    case -2133131170:
                        b = strOptString.equals("SERVICES") ? (byte) 4 : (byte) -1;
                        break;
                    case -2067138318:
                        if (strOptString.equals("SET_WIFI")) {
                            b = 18;
                        }
                        break;
                    case -2025693239:
                        if (strOptString.equals("RUN_JOB")) {
                            b = 58;
                        }
                        break;
                    case -2016587526:
                        if (strOptString.equals("CLEAR_APP_DATA")) {
                            b = 13;
                        }
                        break;
                    case -1980171689:
                        if (strOptString.equals("WIFI_FORGET")) {
                            b = 63;
                        }
                        break;
                    case -1868073569:
                        if (strOptString.equals("LIST_REMOVED")) {
                            b = 25;
                        }
                        break;
                    case -1800658993:
                        if (strOptString.equals("INSTALL_EXISTING")) {
                            b = 24;
                        }
                        break;
                    case -1730219443:
                        if (strOptString.equals("WM_GET")) {
                            b = 31;
                        }
                        break;
                    case -1644355289:
                        if (strOptString.equals("WM_SET_SIZE")) {
                            b = 32;
                        }
                        break;
                    case -1590711282:
                        if (strOptString.equals("SET_NFC")) {
                            b = 21;
                        }
                        break;
                    case -1588304888:
                        if (strOptString.equals("SERVICE_LIST")) {
                            b = 5;
                        }
                        break;
                    case -1567204295:
                        if (strOptString.equals("DUMPSYS")) {
                            b = 70;
                        }
                        break;
                    case -1346138840:
                        if (strOptString.equals("UNINSTALL_USER")) {
                            b = 23;
                        }
                        break;
                    case -1336868973:
                        if (strOptString.equals("PROCESSES_DETAIL")) {
                            b = 3;
                        }
                        break;
                    case -1291633515:
                        if (strOptString.equals("USERS_LIST")) {
                            b = 64;
                        }
                        break;
                    case -1238832290:
                        if (strOptString.equals("SUSPEND_APP")) {
                            b = 28;
                        }
                        break;
                    case -1206692568:
                        if (strOptString.equals("REVOKE_PERMISSION")) {
                            b = 9;
                        }
                        break;
                    case -1203291154:
                        if (strOptString.equals("TRIM_CACHES")) {
                            b = 30;
                        }
                        break;
                    case -1189076411:
                        if (strOptString.equals("INPUT_SWIPE")) {
                            b = 41;
                        }
                        break;
                    case -1134306211:
                        if (strOptString.equals("BATTERY_RESET")) {
                            b = TarConstants.LF_CONTIG;
                        }
                        break;
                    case -1133449626:
                        if (strOptString.equals("STOP_BRIDGE")) {
                            b = 74;
                        }
                        break;
                    case -862790775:
                        if (strOptString.equals("BUGREPORT_STATUS")) {
                            b = TarConstants.LF_NORMAL;
                        }
                        break;
                    case -786297106:
                        if (strOptString.equals(ChangeJournal.OP_LAUNCHER_SETTING)) {
                            b = 17;
                        }
                        break;
                    case -709637575:
                        if (strOptString.equals("BATTERY_UNPLUG")) {
                            b = TarConstants.LF_FIFO;
                        }
                        break;
                    case -537142718:
                        if (strOptString.equals("DEVICE_CONFIG_GET")) {
                            b = 60;
                        }
                        break;
                    case -537133573:
                        if (strOptString.equals(ChangeJournal.OP_DEVICE_CONFIG_PUT)) {
                            b = 61;
                        }
                        break;
                    case -479182095:
                        if (strOptString.equals("CURRENT_USER")) {
                            b = 65;
                        }
                        break;
                    case -378733227:
                        if (strOptString.equals("BATTERY_SET_LEVEL")) {
                            b = TarConstants.LF_DIR;
                        }
                        break;
                    case -372805964:
                        if (strOptString.equals("SCREENRECORD_STATUS")) {
                            b = 45;
                        }
                        break;
                    case -223906202:
                        if (strOptString.equals(ProtectedOverride.OVERRIDE_OP)) {
                            b = ConstantPoolEntry.CP_NameAndType;
                        }
                        break;
                    case -155265252:
                        if (strOptString.equals("DEVICEIDLE_STATE")) {
                            b = TarConstants.LF_CHR;
                        }
                        break;
                    case -141364625:
                        if (strOptString.equals("NIGHT_GET")) {
                            b = 37;
                        }
                        break;
                    case -141353093:
                        if (strOptString.equals("NIGHT_SET")) {
                            b = 38;
                        }
                        break;
                    case -122035216:
                        if (strOptString.equals("USER_CREATE")) {
                            b = 66;
                        }
                        break;
                    case -117391900:
                        if (strOptString.equals("BATTERY_GET")) {
                            b = TarConstants.LF_BLK;
                        }
                        break;
                    case -77865080:
                        if (strOptString.equals("WIFI_LIST")) {
                            b = 62;
                        }
                        break;
                    case 2104566:
                        if (strOptString.equals("DOZE")) {
                            b = TarConstants.LF_SYMLINK;
                        }
                        break;
                    case 2342319:
                        if (strOptString.equals("LOGS")) {
                            b = 6;
                        }
                        break;
                    case 2455922:
                        if (strOptString.equals("PING")) {
                            b = 0;
                        }
                        break;
                    case 2795832:
                        if (strOptString.equals("INSTALL_APK")) {
                            b = 26;
                        }
                        break;
                    case 10963511:
                        if (strOptString.equals("ADB_TCPIP_5555")) {
                            b = 73;
                        }
                        break;
                    case 39326041:
                        if (strOptString.equals("BUGREPORT_STOP")) {
                            b = TarConstants.LF_LINK;
                        }
                        break;
                    case 68645222:
                        if (strOptString.equals("SCREENSHOT")) {
                            b = 43;
                        }
                        break;
                    case 85664465:
                        if (strOptString.equals("SET_BLUETOOTH")) {
                        }
                        break;
                    case 127046963:
                        if (strOptString.equals("SET_AIRPLANE_MODE")) {
                            b = 22;
                        }
                        break;
                    case 199871530:
                        if (strOptString.equals("INPUT_KEY")) {
                            b = 39;
                        }
                        break;
                    case 199880046:
                        if (strOptString.equals("INPUT_TAP")) {
                            b = 40;
                        }
                        break;
                    case 233764379:
                        if (strOptString.equals("LAUNCH_ACTIVITY")) {
                            b = 69;
                        }
                        break;
                    case 247632282:
                        if (strOptString.equals("ADB_WIFI_KEEPALIVE_INSTALL")) {
                            b = 72;
                        }
                        break;
                    case 295648120:
                        if (strOptString.equals("USER_REMOVE")) {
                            b = 67;
                        }
                        break;
                    case 341067339:
                        if (strOptString.equals("START_HELPER")) {
                            b = 68;
                        }
                        break;
                    case 381733808:
                        if (strOptString.equals("SET_PRIVATE_DNS")) {
                            b = 16;
                        }
                        break;
                    case 400469879:
                        if (strOptString.equals("WM_SET_OVERSCAN")) {
                            b = 34;
                        }
                        break;
                    case 528597778:
                        if (strOptString.equals("DEVICE_CONFIG_LIST")) {
                            b = 59;
                        }
                        break;
                    case 542163264:
                        if (strOptString.equals("SCREENRECORD_START")) {
                            b = 44;
                        }
                        break;
                    case 573638898:
                        if (strOptString.equals("GRANT_PERMISSION")) {
                            b = 8;
                        }
                        break;
                    case 649407734:
                        if (strOptString.equals("FORCE_STOP")) {
                            b = ConstantPoolEntry.CP_InterfaceMethodref;
                        }
                        break;
                    case 855801314:
                        if (strOptString.equals("WM_SET_DENSITY")) {
                            b = 33;
                        }
                        break;
                    case 975867988:
                        if (strOptString.equals("INSTALL_MULTIPLE")) {
                            b = 27;
                        }
                        break;
                    case 1024782980:
                        if (strOptString.equals("STANDBY_GET")) {
                            b = 56;
                        }
                        break;
                    case 1024794512:
                        if (strOptString.equals("STANDBY_SET")) {
                            b = 57;
                        }
                        break;
                    case 1070233381:
                        if (strOptString.equals("UNSUSPEND_APP")) {
                            b = 29;
                        }
                        break;
                    case 1192135938:
                        if (strOptString.equals("HOLD_WATCH_STATUS")) {
                            b = 1;
                        }
                        break;
                    case 1219093963:
                        if (strOptString.equals("BUGREPORT_START")) {
                            b = 47;
                        }
                        break;
                    case 1264415556:
                        if (strOptString.equals("SCREENRECORD_STOP")) {
                            b = 46;
                        }
                        break;
                    case 1366717000:
                        if (strOptString.equals("SET_DEVICE_IDLE_WHITELIST")) {
                            b = 15;
                        }
                        break;
                    case 1419115690:
                        if (strOptString.equals("SET_MOBILE_DATA")) {
                            b = 19;
                        }
                        break;
                    case 1426879356:
                        if (strOptString.equals("SET_APP_OP")) {
                            b = 10;
                        }
                        break;
                    case 1691835197:
                        if (strOptString.equals("PROCESSES")) {
                            b = 2;
                        }
                        break;
                    case 1761984030:
                        if (strOptString.equals("SET_BACKGROUND_DATA")) {
                            b = 14;
                        }
                        break;
                    case 1901318306:
                        if (strOptString.equals("INPUT_TEXT")) {
                            b = 42;
                        }
                        break;
                    case 1937238257:
                        if (strOptString.equals("APPOPS")) {
                            b = 7;
                        }
                        break;
                    case 2032026791:
                        if (strOptString.equals("SETTING_GET")) {
                            b = 35;
                        }
                        break;
                    case 2032035936:
                        if (strOptString.equals(ChangeJournal.OP_SETTING_PUT)) {
                            b = 36;
                        }
                        break;
                    case 2129551692:
                        if (strOptString.equals("LIST_DIR")) {
                            b = 71;
                        }
                        break;
                    default:
                        break;
                }
                long jHoldsFired = -1;
                String strEncodeToString = null;
                switch (b) {
                    case 0:
                        string = "Control shell bridge is running as UID " + Process.myUid() + " (PID " + Process.myPid() + "). Governed read/control allowlist v20.";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 1:
                        HoldEventParser holdEventParser = activeHoldParser;
                        long jFramesSeen = holdEventParser == null ? -1L : holdEventParser.framesSeen();
                        if (holdEventParser != null) {
                            jHoldsFired = holdEventParser.holdsFired();
                        }
                        JSONObject jSONObject3 = new JSONObject();
                        synchronized (HOLD_STATUS_LOCK) {
                            put(jSONObject3, "active", Boolean.valueOf(holdStatusActive));
                            put(jSONObject3, "device", holdStatusDevice);
                            put(jSONObject3, "endReason", holdStatusEndReason);
                            if (holdEventParser == null) {
                                jFramesSeen = holdStatusFrames;
                            }
                            put(jSONObject3, "frames", Long.valueOf(jFramesSeen));
                            if (holdEventParser == null) {
                                jHoldsFired = holdStatusHolds;
                            }
                            put(jSONObject3, "holds", Long.valueOf(jHoldsFired));
                            // M2: jadx stray break removed (broke the switch; tail below is the real road)
                        }
                        string = jSONObject3.toString();
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 2:
                        string = runFixed(new String[]{"/system/bin/top", "-b", "-n", "1"});
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 3:
                        string = runFixed(new String[]{"/system/bin/dumpsys", "activity", "processes"});
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 4:
                        string = runFixed(new String[]{"/system/bin/dumpsys", "activity", "services"});
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 5:
                        string = runFixed(new String[]{"/system/bin/service", FinderChrome.VIEW_LIST});
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 6:
                        string = filterLog(runFixed(new String[]{"/system/bin/logcat", "-d", "-v", "threadtime", "-t", "2000"}), jSONObject2.optString("query", ""), jSONObject2.optInt("maxLines", Ui.DENSITY_MAX));
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 7:
                        String strOptString2 = jSONObject2.optString("package", "");
                        if (!PACKAGE_PATTERN.matcher(strOptString2).matches()) {
                            throw new Exception("Invalid package name.");
                        }
                        string = runFixed(new String[]{"/system/bin/cmd", "appops", "get", strOptString2});
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 8:
                    case 9:
                        String strCheckedPackage = checkedPackage(jSONObject2, false);
                        String strOptString3 = jSONObject2.optString("permission", "");
                        if (!PERMISSIONS.contains(strOptString3)) {
                            throw new Exception("Permission is not on the bridge allowlist.");
                        }
                        boolean zEquals = "GRANT_PERMISSION".equals(strOptString);
                        String strRunFixed = runFixed(new String[]{"/system/bin/pm", zEquals ? "grant" : "revoke", strCheckedPackage, strOptString3});
                        string = (zEquals ? "Granted " : "Revoked ") + strOptString3 + " for " + strCheckedPackage + (strRunFixed.trim().isEmpty() ? "." : ".\n" + strRunFixed.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 10:
                        String strCheckedPackage2 = checkedPackage(jSONObject2, false);
                        String strOptString4 = jSONObject2.optString("appOp", "");
                        String strOptString5 = jSONObject2.optString("mode", "");
                        if (!APP_OPS.contains(strOptString4)) {
                            throw new Exception("AppOp is not on the bridge allowlist.");
                        }
                        if (!APP_OP_MODES.contains(strOptString5)) {
                            throw new Exception("AppOp mode is not on the bridge allowlist.");
                        }
                        String strRunFixed2 = runFixed(new String[]{"/system/bin/cmd", "appops", "set", strCheckedPackage2, strOptString4, strOptString5});
                        string = "Set AppOp " + strOptString4 + " to " + strOptString5 + " for " + strCheckedPackage2 + (strRunFixed2.trim().isEmpty() ? "." : ".\n" + strRunFixed2.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 11:
                        String strCheckedPackage3 = checkedPackage(jSONObject2, true);
                        String strRunFixed3 = runFixed(new String[]{"/system/bin/cmd", "activity", "force-stop", strCheckedPackage3});
                        string = "Force-stopped " + strCheckedPackage3 + (strRunFixed3.trim().isEmpty() ? "." : ".\n" + strRunFixed3.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 12:
                        boolean zOptBoolean = jSONObject2.optBoolean("override", false);
                        String strCheckedPackageForEnabled = checkedPackageForEnabled(jSONObject2, zOptBoolean);
                        boolean zOptBoolean2 = jSONObject2.optBoolean("enabled", true);
                        if (zOptBoolean2) {
                            strArrDisableCommand = PmOutcome.enableCommand(strCheckedPackageForEnabled);
                        } else {
                            strArrDisableCommand = PmOutcome.disableCommand(strCheckedPackageForEnabled);
                        }
                        PmOutcome.Result resultVerify = PmOutcome.verify(runFixed(strArrDisableCommand), zOptBoolean2);
                        if (!resultVerify.ok) {
                            throw new Exception(resultVerify.message);
                        }
                        String str5 = zOptBoolean2 ? "Enabled " : "Disabled ";
                        String str6 = resultVerify.message;
                        if (zOptBoolean && ProtectedOverride.isProtected(strCheckedPackageForEnabled)) {
                            str2 = " Protected-package override.";
                        } else {
                            str2 = "";
                        }
                        string = str5 + strCheckedPackageForEnabled + ". " + str6 + str2;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 13:
                        String strCheckedPackage4 = checkedPackage(jSONObject2, true);
                        String strRunFixed4 = runFixed(new String[]{"/system/bin/cmd", "package", "clear", strCheckedPackage4});
                        if (!strRunFixed4.toLowerCase().contains("success")) {
                            throw new Exception("Android did not confirm the clear: " + strRunFixed4.trim());
                        }
                        string = "Cleared app data for " + strCheckedPackage4 + ". " + strRunFixed4.trim();
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 14:
                        String strCheckedPackage5 = checkedPackage(jSONObject2, false);
                        boolean zOptBoolean3 = jSONObject2.optBoolean("allowed", true);
                        int iPackageUid = packageUid(strCheckedPackage5);
                        String strRunFixed5 = runFixed(new String[]{"/system/bin/cmd", "netpolicy", zOptBoolean3 ? "remove" : "add", "restrict-background-blacklist", String.valueOf(iPackageUid)});
                        string = (zOptBoolean3 ? "Allowed background data for " : "Restricted background data for ") + strCheckedPackage5 + " (UID " + iPackageUid + ")" + (strRunFixed5.trim().isEmpty() ? "." : ".\n" + strRunFixed5.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 15:
                        String strCheckedPackage6 = checkedPackage(jSONObject2, false);
                        boolean zOptBoolean4 = jSONObject2.optBoolean("whitelisted", true);
                        String strRunFixed6 = runFixed(new String[]{"/system/bin/cmd", "deviceidle", "whitelist", (zOptBoolean4 ? "+" : "-") + strCheckedPackage6});
                        string = (zOptBoolean4 ? "Added " : "Removed ") + strCheckedPackage6 + (zOptBoolean4 ? " to" : " from") + " the device-idle whitelist" + (strRunFixed6.trim().isEmpty() ? "." : ".\n" + strRunFixed6.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 16:
                        String strOptString6 = jSONObject2.optString("mode", "");
                        if (!strOptString6.equals("off") && !strOptString6.equals("opportunistic") && !strOptString6.equals("hostname")) {
                            throw new Exception("Private DNS mode is not on the bridge allowlist.");
                        }
                        String strTrim = jSONObject2.optString("hostname", "").trim();
                        if (strOptString6.equals("hostname") && !HOSTNAME_PATTERN.matcher(strTrim).matches()) {
                            throw new Exception("Invalid Private DNS hostname.");
                        }
                        if (strOptString6.equals("hostname")) {
                            runFixed(new String[]{"/system/bin/settings", "put", "global", "private_dns_specifier", strTrim});
                        }
                        String strRunFixed7 = runFixed(new String[]{"/system/bin/settings", "put", "global", "private_dns_mode", strOptString6});
                        string = "Set Private DNS mode to " + strOptString6 + (strOptString6.equals("hostname") ? " (" + strTrim + ")" : "") + (strRunFixed7.trim().isEmpty() ? "." : ".\n" + strRunFixed7.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 17:
                        String strOptString7 = jSONObject2.optString("setting", "");
                        String strOptString8 = jSONObject2.optString("value", "");
                        if (strOptString7.equals("screen_off_timeout")) {
                            str3 = "screen_off_timeout";
                            int i = parseInt(strOptString8, -1);
                            if (i < 15000 || i > 1800000) {
                                throw new Exception("Screen timeout is outside the allowed range.");
                            }
                        } else if (strOptString7.equals("font_scale")) {
                            str3 = "font_scale";
                            try {
                                float f = Float.parseFloat(strOptString8);
                                if (f < 0.85f || f > 1.3f) {
                                    throw new Exception("Font scale is outside the allowed range.");
                                }
                            } catch (Exception e) {
                                throw new Exception("Invalid font scale.");
                            }
                        } else {
                            throw new Exception("Launcher setting is not on the bridge allowlist.");
                        }
                        String strRunFixed8 = runFixed(new String[]{"/system/bin/settings", "put", "system", str3, strOptString8});
                        string = "Set " + str3 + " to " + strOptString8 + (strRunFixed8.trim().isEmpty() ? "." : ".\n" + strRunFixed8.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 18:
                        boolean zOptBoolean5 = jSONObject2.optBoolean("enabled", false);
                        String strRunFixed9 = runFixed(new String[]{"/system/bin/svc", "wifi", zOptBoolean5 ? "enable" : "disable"});
                        string = "Wi-Fi " + (zOptBoolean5 ? "enabled" : "disabled") + (strRunFixed9.trim().isEmpty() ? "." : ".\n" + strRunFixed9.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 19:
                        boolean zOptBoolean6 = jSONObject2.optBoolean("enabled", false);
                        String strRunFixed10 = runFixed(new String[]{"/system/bin/svc", "data", zOptBoolean6 ? "enable" : "disable"});
                        string = "Mobile data " + (zOptBoolean6 ? "enabled" : "disabled") + (strRunFixed10.trim().isEmpty() ? "." : ".\n" + strRunFixed10.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 20:
                        boolean zOptBoolean7 = jSONObject2.optBoolean("enabled", false);
                        String strRunFixed11 = runFixed(new String[]{"/system/bin/svc", "bluetooth", zOptBoolean7 ? "enable" : "disable"});
                        string = "Bluetooth " + (zOptBoolean7 ? "enabled" : "disabled") + (strRunFixed11.trim().isEmpty() ? "." : ".\n" + strRunFixed11.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 21:
                        boolean zOptBoolean8 = jSONObject2.optBoolean("enabled", false);
                        String strRunFixed12 = runFixed(new String[]{"/system/bin/svc", "nfc", zOptBoolean8 ? "enable" : "disable"});
                        string = "NFC " + (zOptBoolean8 ? "enabled" : "disabled") + (strRunFixed12.trim().isEmpty() ? "." : ".\n" + strRunFixed12.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 22:
                        boolean zOptBoolean9 = jSONObject2.optBoolean("enabled", false);
                        String strRunFixed13 = runFixed(new String[]{"/system/bin/cmd", "connectivity", "airplane-mode", zOptBoolean9 ? "enable" : "disable"});
                        String lowerCase = strRunFixed13.toLowerCase();
                        if (lowerCase.contains("exception") || lowerCase.contains("unknown") || lowerCase.contains("error")) {
                            runFixed(new String[]{"/system/bin/settings", "put", "global", "airplane_mode_on", zOptBoolean9 ? "1" : "0"});
                            String strRunFixed14 = runFixed(new String[]{"/system/bin/am", "broadcast", "-a", "android.intent.action.AIRPLANE_MODE", "--ez", "state", zOptBoolean9 ? "true" : "false"});
                            strRunFixed13 = "Set via the settings + broadcast fallback." + (strRunFixed14.trim().isEmpty() ? "" : StringUtils.LF + strRunFixed14.trim());
                        }
                        string = "Airplane mode " + (zOptBoolean9 ? "ON" : "OFF") + (strRunFixed13.trim().isEmpty() ? "." : ".\n" + strRunFixed13.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 23:
                        String strCheckedPackage7 = checkedPackage(jSONObject2, true);
                        CmdResult cmdResultRunFixedResult = runFixedResult(BridgeOps.uninstallUserCommand(strCheckedPackage7));
                        BridgeOps.Outcome outcomeVerifyUninstall = BridgeOps.verifyUninstall(cmdResultRunFixedResult.out, cmdResultRunFixedResult.exit);
                        if (!outcomeVerifyUninstall.ok) {
                            throw new Exception(outcomeVerifyUninstall.message);
                        }
                        string = "Uninstalled " + strCheckedPackage7 + " for user 0. " + outcomeVerifyUninstall.message + " The app's files stay on the phone — Restore brings it back.";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 24:
                        String strOptString9 = jSONObject2.optString("package", "");
                        if (!PACKAGE_PATTERN.matcher(strOptString9).matches()) {
                            throw new Exception("Invalid package name.");
                        }
                        if (REFUSE_ALL.contains(strOptString9)) {
                            throw new Exception("Refused: " + strOptString9 + " is on the bridge refuse-list.");
                        }
                        CmdResult cmdResultRunFixedResult2 = runFixedResult(BridgeOps.installExistingCommand(strOptString9));
                        BridgeOps.Outcome outcomeVerifyInstallExisting = BridgeOps.verifyInstallExisting(cmdResultRunFixedResult2.out, cmdResultRunFixedResult2.exit);
                        if (!outcomeVerifyInstallExisting.ok) {
                            throw new Exception(outcomeVerifyInstallExisting.message);
                        }
                        string = "Restored " + strOptString9 + " for user 0. " + outcomeVerifyInstallExisting.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 25:
                        List<String> listRemovedPackages = BridgeOps.removedPackages(runFixed(BridgeOps.listPackagesCommand(false)), runFixed(BridgeOps.listPackagesCommand(true)));
                        StringBuilder sb = new StringBuilder();
                        for (String str7 : listRemovedPackages) {
                            if (sb.length() > 0) {
                                sb.append('\n');
                            }
                            sb.append(str7);
                        }
                        string = sb.toString();
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 26:
                        String strOptString10 = jSONObject2.optString("path", "");
                        if (!BridgeOps.validateApkStagePath(strOptString10)) {
                            throw new Exception("Refused: the bridge installs only from its staged path, never from an arbitrary file.");
                        }
                        CmdResult cmdResultRunFixedResult3 = runFixedResult(BridgeOps.installApkCommand(strOptString10));
                        BridgeOps.Outcome outcomeVerifyInstallApk = BridgeOps.verifyInstallApk(cmdResultRunFixedResult3.out, cmdResultRunFixedResult3.exit);
                        if (!outcomeVerifyInstallApk.ok) {
                            throw new Exception(outcomeVerifyInstallApk.message);
                        }
                        string = "Installed from the staged APK. " + outcomeVerifyInstallApk.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 27:
                        String strOptString11 = jSONObject2.optString("paths", "");
                        ArrayList arrayList = new ArrayList();
                        for (String str8 : strOptString11.split(StringUtils.LF)) {
                            if (!str8.trim().isEmpty()) {
                                if (!BridgeOps.validateRepackApkPath(str8.trim())) {
                                    throw new Exception("Refused: bridge installs multiple only from Download/Control Repack, never arbitrary paths: " + str8);
                                }
                                arrayList.add(str8.trim());
                            }
                        }
                        if (arrayList.isEmpty()) {
                            throw new Exception("No APK paths");
                        }
                        CmdResult cmdResultRunFixedResult4 = runFixedResult(BridgeOps.installMultipleCommand(arrayList));
                        BridgeOps.Outcome outcomeVerifyInstallApk2 = BridgeOps.verifyInstallApk(cmdResultRunFixedResult4.out, cmdResultRunFixedResult4.exit);
                        if (!outcomeVerifyInstallApk2.ok) {
                            throw new Exception(outcomeVerifyInstallApk2.message + " | pm output: " + cmdResultRunFixedResult4.out);
                        }
                        string = "Installed " + arrayList.size() + " APKs (base+splits). " + outcomeVerifyInstallApk2.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 28:
                    case 29:
                        String strCheckedPackage8 = checkedPackage(jSONObject2, false);
                        boolean zEquals2 = "SUSPEND_APP".equals(strOptString);
                        CmdResult cmdResultRunFixedResult5 = runFixedResult(BridgeOps.suspendCommand(strCheckedPackage8, zEquals2));
                        BridgeOps.Outcome outcomeVerifySuspend = BridgeOps.verifySuspend(cmdResultRunFixedResult5.out, cmdResultRunFixedResult5.exit, zEquals2);
                        if (!outcomeVerifySuspend.ok) {
                            throw new Exception(outcomeVerifySuspend.message);
                        }
                        string = outcomeVerifySuspend.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 30:
                        CmdResult cmdResultRunFixedResult6 = runFixedResult(BridgeOps.trimCachesCommand(1073741824L));
                        BridgeOps.Outcome outcomeVerifyTrimCaches = BridgeOps.verifyTrimCaches(cmdResultRunFixedResult6.out, cmdResultRunFixedResult6.exit);
                        if (!outcomeVerifyTrimCaches.ok) {
                            throw new Exception(outcomeVerifyTrimCaches.message);
                        }
                        string = outcomeVerifyTrimCaches.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 31:
                        string = BridgeOps.composeWmState(BridgeOps.parseWmSize(runFixed(BridgeOps.wmSizeGetCommand())), BridgeOps.parseWmDensity(runFixed(BridgeOps.wmDensityGetCommand())), BridgeOps.parseWmOverscan(runFixed(BridgeOps.wmOverscanGetCommand())));
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 32:
                        int iOptInt = jSONObject2.optInt("width", -1);
                        int iOptInt2 = jSONObject2.optInt("height", -1);
                        if (!BridgeOps.validSize(iOptInt, iOptInt2)) {
                            throw new Exception("Size is outside the allowed range.");
                        }
                        CmdResult cmdResultRunFixedResult7 = runFixedResult(BridgeOps.wmSizeSetCommand(iOptInt, iOptInt2));
                        if (cmdResultRunFixedResult7.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult7.out)) {
                            throw new Exception("Android did not accept the new size: " + shortOut(cmdResultRunFixedResult7.out));
                        }
                        BridgeOps.Outcome outcomeVerifyWmSet = BridgeOps.verifyWmSet(BridgeOps.parseWmSize(runFixed(BridgeOps.wmSizeGetCommand())), iOptInt + "x" + iOptInt2, FinderChrome.SORT_SIZE);
                        if (!outcomeVerifyWmSet.ok) {
                            throw new Exception(outcomeVerifyWmSet.message);
                        }
                        string = outcomeVerifyWmSet.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 33:
                        int iOptInt3 = jSONObject2.optInt("density", -1);
                        if (!BridgeOps.validDensity(iOptInt3)) {
                            throw new Exception("Density must be 120–640.");
                        }
                        CmdResult cmdResultRunFixedResult8 = runFixedResult(BridgeOps.wmDensitySetCommand(iOptInt3));
                        if (cmdResultRunFixedResult8.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult8.out)) {
                            throw new Exception("Android did not accept the new density: " + shortOut(cmdResultRunFixedResult8.out));
                        }
                        BridgeOps.Outcome outcomeVerifyWmSet2 = BridgeOps.verifyWmSet(BridgeOps.parseWmDensity(runFixed(BridgeOps.wmDensityGetCommand())), String.valueOf(iOptInt3), "density");
                        if (!outcomeVerifyWmSet2.ok) {
                            throw new Exception(outcomeVerifyWmSet2.message);
                        }
                        string = outcomeVerifyWmSet2.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 34:
                        int iOptInt4 = jSONObject2.optInt("left", -1);
                        int iOptInt5 = jSONObject2.optInt("top", -1);
                        int iOptInt6 = jSONObject2.optInt("right", -1);
                        int iOptInt7 = jSONObject2.optInt("bottom", -1);
                        if (!BridgeOps.validOverscan(iOptInt4, iOptInt5, iOptInt6, iOptInt7)) {
                            throw new Exception("Overscan values must be -500–500.");
                        }
                        CmdResult cmdResultRunFixedResult9 = runFixedResult(BridgeOps.wmOverscanSetCommand(iOptInt4, iOptInt5, iOptInt6, iOptInt7));
                        if (cmdResultRunFixedResult9.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult9.out)) {
                            throw new Exception("Android did not accept the new overscan: " + shortOut(cmdResultRunFixedResult9.out));
                        }
                        BridgeOps.WmValue wmOverscan = BridgeOps.parseWmOverscan(runFixed(BridgeOps.wmOverscanGetCommand()));
                        String str9 = iOptInt4 + "," + iOptInt5 + "," + iOptInt6 + "," + iOptInt7;
                        if (wmOverscan.physical == null || !wmOverscan.physical.equals(str9)) {
                            throw new Exception("Android did not confirm the new overscan — the re-read did not show " + str9 + ".");
                        }
                        string = "Overscan set to " + str9 + ".";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 35:
                        BridgeOps.SettingDef settingDefFindSetting = BridgeOps.findSetting(jSONObject2.optString("namespace", ""), jSONObject2.optString("key", ""));
                        if (settingDefFindSetting == null) {
                            throw new Exception("Setting is not on the bridge allowlist.");
                        }
                        string = runFixed(BridgeOps.settingsGetCommand(settingDefFindSetting)).trim();
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 36:
                        BridgeOps.SettingDef settingDefFindSetting2 = BridgeOps.findSetting(jSONObject2.optString("namespace", ""), jSONObject2.optString("key", ""));
                        if (settingDefFindSetting2 == null) {
                            throw new Exception("Setting is not on the bridge allowlist.");
                        }
                        String strOptString12 = jSONObject2.optString("value", "");
                        String strValidateSettingValue = BridgeOps.validateSettingValue(settingDefFindSetting2, strOptString12);
                        if (strValidateSettingValue != null) {
                            throw new Exception(strValidateSettingValue);
                        }
                        CmdResult cmdResultRunFixedResult10 = runFixedResult(BridgeOps.settingsPutCommand(settingDefFindSetting2, strOptString12.trim()));
                        if (cmdResultRunFixedResult10.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult10.out)) {
                            throw new Exception("Android did not accept the setting: " + shortOut(cmdResultRunFixedResult10.out));
                        }
                        String strRunFixed15 = runFixed(BridgeOps.settingsGetCommand(settingDefFindSetting2));
                        if (!BridgeOps.settingReadbackMatches(settingDefFindSetting2, strRunFixed15, strOptString12)) {
                            throw new Exception("Android did not confirm the new value — the re-read did not show it.");
                        }
                        string = "Set " + settingDefFindSetting2.label + " to " + BridgeOps.settingDisplay(settingDefFindSetting2, strRunFixed15) + ".";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.APPLICATION_EFFECTIVE_DATE /* 37 */:
                        string = BridgeOps.parseNightMode(runFixed(BridgeOps.nightModeGetCommand()));
                        if (string == null) {
                            string = "unknown";
                        }
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.CARD_EFFECTIVE_DATE /* 38 */:
                        String strOptString13 = jSONObject2.optString("mode", "");
                        if (!BridgeOps.validNightMode(strOptString13)) {
                            throw new Exception("Night mode must be yes, no, or auto.");
                        }
                        CmdResult cmdResultRunFixedResult11 = runFixedResult(BridgeOps.nightModeSetCommand(strOptString13));
                        if (cmdResultRunFixedResult11.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult11.out)) {
                            throw new Exception("Android did not accept the night mode: " + shortOut(cmdResultRunFixedResult11.out));
                        }
                        if (!strOptString13.equals(BridgeOps.parseNightMode(runFixed(BridgeOps.nightModeGetCommand())))) {
                            throw new Exception("Android did not confirm the night mode change — the current mode could not be read back.");
                        }
                        string = "Night mode set to " + BridgeOps.nightModeDisplay(strOptString13) + ".";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.INTERCHANGE_CONTROL /* 39 */:
                        int iOptInt8 = jSONObject2.optInt("code", -1);
                        if (BridgeOps.validKeyCode(iOptInt8)) {
                            boolean zOptBoolean10 = jSONObject2.optBoolean("shift", false);
                            if (zOptBoolean10 && iOptInt8 != 66) {
                                throw new Exception("Shift chord is Enter-only.");
                            }
                            if (zOptBoolean10) {
                                strArrKeyEventCommand = BridgeOps.shiftEnterCommand();
                            } else {
                                strArrKeyEventCommand = BridgeOps.keyEventCommand(iOptInt8);
                            }
                            CmdResult cmdResultRunFixedResult12 = runFixedResult(strArrKeyEventCommand);
                            BridgeOps.Outcome outcomeVerifyInput = BridgeOps.verifyInput(cmdResultRunFixedResult12.out, cmdResultRunFixedResult12.exit, "Key " + (zOptBoolean10 ? "Shift+" : "") + BridgeOps.keyLabel(iOptInt8));
                            if (!outcomeVerifyInput.ok) {
                                throw new Exception(outcomeVerifyInput.message);
                            }
                            string = outcomeVerifyInput.message;
                            put(jSONObject, "ok", true);
                            put(jSONObject, "op", strOptString);
                            put(jSONObject, "text", cap(string));
                            if (strEncodeToString != null) {
                                put(jSONObject, "data", strEncodeToString);
                            }
                            return jSONObject;
                        }
                        throw new Exception("Key code is not on the bridge menu.");
                    case 40:
                        int iOptInt9 = jSONObject2.optInt("x", -1);
                        int iOptInt10 = jSONObject2.optInt("y", -1);
                        if (!BridgeOps.validCoord(iOptInt9, 8192) || !BridgeOps.validCoord(iOptInt10, 8192)) {
                            throw new Exception("Tap coordinates are outside the allowed range.");
                        }
                        CmdResult cmdResultRunFixedResult13 = runFixedResult(BridgeOps.tapCommand(iOptInt9, iOptInt10));
                        BridgeOps.Outcome outcomeVerifyInput2 = BridgeOps.verifyInput(cmdResultRunFixedResult13.out, cmdResultRunFixedResult13.exit, "Tap at " + iOptInt9 + "," + iOptInt10);
                        if (!outcomeVerifyInput2.ok) {
                            throw new Exception(outcomeVerifyInput2.message);
                        }
                        string = outcomeVerifyInput2.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.INTERCHANGE_PROFILE /* 41 */:
                        int iOptInt11 = jSONObject2.optInt("x1", -1);
                        int iOptInt12 = jSONObject2.optInt("y1", -1);
                        int iOptInt13 = jSONObject2.optInt("x2", -1);
                        int iOptInt14 = jSONObject2.optInt("y2", -1);
                        int iOptInt15 = jSONObject2.optInt("durationMs", -1);
                        if (!BridgeOps.validCoord(iOptInt11, 8192) || !BridgeOps.validCoord(iOptInt12, 8192) || !BridgeOps.validCoord(iOptInt13, 8192) || !BridgeOps.validCoord(iOptInt14, 8192)) {
                            throw new Exception("Swipe coordinates are outside the allowed range.");
                        }
                        if (!BridgeOps.validSwipeDuration(iOptInt15)) {
                            throw new Exception("Swipe duration must be 100–5000 ms.");
                        }
                        CmdResult cmdResultRunFixedResult14 = runFixedResult(BridgeOps.swipeCommand(iOptInt11, iOptInt12, iOptInt13, iOptInt14, iOptInt15));
                        BridgeOps.Outcome outcomeVerifyInput3 = BridgeOps.verifyInput(cmdResultRunFixedResult14.out, cmdResultRunFixedResult14.exit, "Swipe");
                        if (!outcomeVerifyInput3.ok) {
                            throw new Exception(outcomeVerifyInput3.message);
                        }
                        string = outcomeVerifyInput3.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.CURRENCY_CODE /* 42 */:
                        String strOptString14 = jSONObject2.optString("escaped", "");
                        if (!BridgeOps.validEscapedText(strOptString14)) {
                            throw new Exception("Text is empty, too long, or contains characters the input tool cannot type.");
                        }
                        CmdResult cmdResultRunFixedResult15 = runFixedResult(BridgeOps.inputTextCommand(strOptString14));
                        BridgeOps.Outcome outcomeVerifyInput4 = BridgeOps.verifyInput(cmdResultRunFixedResult15.out, cmdResultRunFixedResult15.exit, "Text entry");
                        if (!outcomeVerifyInput4.ok) {
                            throw new Exception(outcomeVerifyInput4.message);
                        }
                        string = "Typed " + strOptString14.length() + " characters.";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.DATE_OF_BIRTH /* 43 */:
                        CmdBytes cmdBytesRunFixedBytes = runFixedBytes(BridgeOps.screencapCommand(), 16777216);
                        if (cmdBytesRunFixedBytes.exit == 0 && cmdBytesRunFixedBytes.data.length >= 8 && cmdBytesRunFixedBytes.data[0] == -119 && cmdBytesRunFixedBytes.data[1] == 80 && cmdBytesRunFixedBytes.data[2] == 78 && cmdBytesRunFixedBytes.data[3] == 71) {
                            strEncodeToString = Base64.encodeToString(cmdBytesRunFixedBytes.data, 2);
                            string = "Screenshot captured (" + BridgeOps.humanSize(cmdBytesRunFixedBytes.data.length) + ").";
                            put(jSONObject, "ok", true);
                            put(jSONObject, "op", strOptString);
                            put(jSONObject, "text", cap(string));
                            if (strEncodeToString != null) {
                                put(jSONObject, "data", strEncodeToString);
                            }
                            return jSONObject;
                        }
                        throw new Exception("screencap did not return a PNG image." + (cmdBytesRunFixedBytes.stderr.isEmpty() ? "" : StringUtils.SPACE + shortOut(cmdBytesRunFixedBytes.stderr)));
                    case EACTags.CARDHOLDER_NATIONALITY /* 44 */:
                        int iOptInt16 = jSONObject2.optInt("seconds", 0);
                        if (!BridgeOps.validRecordSeconds(iOptInt16)) {
                            throw new Exception("Recording length must be 10, 30, or 60 seconds.");
                        }
                        synchronized (RECORD_LOCK) {
                            if (recordProcess != null && recordProcess.isAlive()) {
                                throw new Exception("A recording is already running — stop it before starting another.");
                            }
                            runFixed(new String[]{"/system/bin/mkdir", "-p", "/sdcard/Movies"});
                            String strRecordingPath = BridgeOps.recordingPath(System.currentTimeMillis());
                            java.lang.Process processStart = new ProcessBuilder(BridgeOps.screenrecordCommand(iOptInt16, strRecordingPath)).redirectErrorStream(true).start();
                            drainStream(processStart.getInputStream(), "control-bridge-record-drain");
                            recordProcess = processStart;
                            recordPath = strRecordingPath;
                            string = BridgeOps.composeLongTaskStatus("RUNNING", strRecordingPath, 0L);
                        }
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.LANGUAGE_PREFERENCES /* 45 */:
                        synchronized (RECORD_LOCK) {
                            strLongTaskStatus = longTaskStatus(recordProcess, recordPath);
                            if (recordProcess != null && !recordProcess.isAlive()) {
                                recordProcess = null;
                                recordPath = null;
                            }
                            // M2: jadx stray break removed
                        }
                        string = strLongTaskStatus;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 46:
                        synchronized (RECORD_LOCK) {
                            if (recordProcess == null) {
                                strComposeLongTaskStatus = BridgeOps.composeLongTaskStatus("NONE", null, -1L);
                            } else {
                                boolean zStopProcess = stopProcess(recordProcess);
                                long jFileSize = fileSize(recordPath);
                                String str10 = recordPath;
                                recordProcess = null;
                                recordPath = null;
                                strComposeLongTaskStatus = BridgeOps.composeLongTaskStatus("FINISHED", str10, jFileSize) + (zStopProcess ? "" : "\nnote=The recorder had to be force-stopped — the file may not play.");
                            }
                            // M2: jadx stray break removed
                        }
                        string = strComposeLongTaskStatus;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 47:
                        synchronized (BUGREPORT_LOCK) {
                            if (bugreportProcess != null && bugreportProcess.isAlive()) {
                                throw new Exception("A bugreport is already running — stop it before starting another.");
                            }
                            runFixed(new String[]{"/system/bin/mkdir", "-p", "/sdcard/Download"});
                            String strBugreportPath = BridgeOps.bugreportPath(System.currentTimeMillis());
                            java.lang.Process processStart2 = new ProcessBuilder(BridgeOps.bugreportCommand()).redirectOutput(new File(strBugreportPath)).start();
                            drainStream(processStart2.getErrorStream(), "control-bridge-bugreport-drain");
                            bugreportProcess = processStart2;
                            bugreportPath = strBugreportPath;
                            strComposeLongTaskStatus2 = BridgeOps.composeLongTaskStatus("RUNNING", strBugreportPath, 0L);
                        }
                        string = strComposeLongTaskStatus2;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 48:
                        synchronized (BUGREPORT_LOCK) {
                            strLongTaskStatus2 = longTaskStatus(bugreportProcess, bugreportPath);
                            if (bugreportProcess != null && !bugreportProcess.isAlive()) {
                                bugreportProcess = null;
                                bugreportPath = null;
                            }
                            // M2: jadx stray break removed
                        }
                        string = strLongTaskStatus2;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 49:
                        synchronized (BUGREPORT_LOCK) {
                            if (bugreportProcess == null) {
                                strComposeLongTaskStatus3 = BridgeOps.composeLongTaskStatus("NONE", null, -1L);
                            } else {
                                stopProcess(bugreportProcess);
                                long jFileSize2 = fileSize(bugreportPath);
                                String str11 = bugreportPath;
                                bugreportProcess = null;
                                bugreportPath = null;
                                strComposeLongTaskStatus3 = BridgeOps.composeLongTaskStatus("FINISHED", str11, jFileSize2) + "\nnote=Stopped early — the report is partial.";
                            }
                            // M2: jadx stray break removed
                        }
                        string = strComposeLongTaskStatus3;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 50:
                        String strOptString15 = jSONObject2.optString("action", "");
                        if (!BridgeOps.validDozeAction(strOptString15)) {
                            throw new Exception("Doze action is not on the bridge allowlist.");
                        }
                        CmdResult cmdResultRunFixedResult16 = runFixedResult(BridgeOps.dozeCommand(strOptString15));
                        try {
                            deviceIdleState = BridgeOps.parseDeviceIdleState(runFixed(BridgeOps.deviceIdleStateCommand()));
                            break;
                        } catch (Exception e2) {
                            deviceIdleState = null;
                        }
                        BridgeOps.Outcome outcomeVerifyDoze = BridgeOps.verifyDoze(cmdResultRunFixedResult16.out, cmdResultRunFixedResult16.exit, strOptString15, deviceIdleState);
                        if (!outcomeVerifyDoze.ok) {
                            throw new Exception(outcomeVerifyDoze.message);
                        }
                        string = outcomeVerifyDoze.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.TRANSACTION_DATE /* 51 */:
                        string = BridgeOps.parseDeviceIdleState(runFixed(BridgeOps.deviceIdleStateCommand()));
                        if (string == null) {
                            string = "unknown";
                        }
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.CARD_SEQUENCE_NUMBER /* 52 */:
                        string = runFixed(BridgeOps.batteryGetCommand());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 53:
                        int iOptInt17 = jSONObject2.optInt("level", -1);
                        if (!BridgeOps.validBatteryLevel(iOptInt17)) {
                            throw new Exception("Battery level must be 0–100.");
                        }
                        CmdResult cmdResultRunFixedResult17 = runFixedResult(BridgeOps.batterySetLevelCommand(iOptInt17));
                        if (cmdResultRunFixedResult17.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult17.out)) {
                            throw new Exception("Android did not accept the simulated level: " + shortOut(cmdResultRunFixedResult17.out));
                        }
                        BridgeOps.Outcome outcomeVerifyBatteryLevel = BridgeOps.verifyBatteryLevel(BridgeOps.parseBattery(runFixed(BridgeOps.batteryGetCommand())), iOptInt17);
                        if (!outcomeVerifyBatteryLevel.ok) {
                            throw new Exception(outcomeVerifyBatteryLevel.message);
                        }
                        string = outcomeVerifyBatteryLevel.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 54:
                        CmdResult cmdResultRunFixedResult18 = runFixedResult(BridgeOps.batteryUnplugCommand());
                        if (cmdResultRunFixedResult18.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult18.out)) {
                            throw new Exception("Android did not accept the unplug simulation: " + shortOut(cmdResultRunFixedResult18.out));
                        }
                        string = "Simulated unplug: the battery now reports discharging. Reset returns to the real state.";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 55:
                        CmdResult cmdResultRunFixedResult19 = runFixedResult(BridgeOps.batteryResetCommand());
                        if (cmdResultRunFixedResult19.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult19.out)) {
                            throw new Exception("Android did not accept the battery reset: " + shortOut(cmdResultRunFixedResult19.out));
                        }
                        string = "Battery simulation reset — the real battery state is reported again.";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 56:
                        string = BridgeOps.parseStandbyBucket(runFixed(BridgeOps.standbyGetCommand(checkedPackage(jSONObject2, false))));
                        if (string == null) {
                            string = "unknown";
                        }
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 57:
                        String strCheckedPackage9 = checkedPackage(jSONObject2, false);
                        String strOptString16 = jSONObject2.optString("bucket", "");
                        if (!BridgeOps.STANDBY_BUCKETS.containsKey(strOptString16)) {
                            throw new Exception("Standby bucket is not on the bridge allowlist.");
                        }
                        CmdResult cmdResultRunFixedResult20 = runFixedResult(BridgeOps.standbySetCommand(strCheckedPackage9, strOptString16));
                        if (cmdResultRunFixedResult20.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult20.out)) {
                            throw new Exception("Android did not accept the standby bucket: " + shortOut(cmdResultRunFixedResult20.out));
                        }
                        if (!strOptString16.equals(BridgeOps.parseStandbyBucket(runFixed(BridgeOps.standbyGetCommand(strCheckedPackage9))))) {
                            throw new Exception("Android did not confirm the standby bucket — the re-read did not show " + strOptString16 + ".");
                        }
                        string = "Standby bucket for " + strCheckedPackage9 + " is now " + strOptString16 + ".";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.DYNAMIC_INTERNAL_AUTHENTIFICATION /* 58 */:
                        String strCheckedPackage10 = checkedPackage(jSONObject2, false);
                        String strOptString17 = jSONObject2.optString("jobId", "");
                        if (!BridgeOps.validJobId(strOptString17)) {
                            throw new Exception("Job id must be a non-negative whole number.");
                        }
                        CmdResult cmdResultRunFixedResult21 = runFixedResult(BridgeOps.runJobCommand(strCheckedPackage10, Integer.parseInt(strOptString17.trim())));
                        BridgeOps.Outcome outcomeVerifyRunJob = BridgeOps.verifyRunJob(cmdResultRunFixedResult21.out, cmdResultRunFixedResult21.exit);
                        if (!outcomeVerifyRunJob.ok) {
                            throw new Exception(outcomeVerifyRunJob.message);
                        }
                        string = outcomeVerifyRunJob.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.DYNAMIC_EXTERNAL_AUTHENTIFICATION /* 59 */:
                        String strTrim2 = jSONObject2.optString("namespace", "").trim();
                        if (!strTrim2.isEmpty() && !BridgeOps.validNamespace(strTrim2)) {
                            throw new Exception("Invalid device_config namespace.");
                        }
                        if (strTrim2.isEmpty()) {
                            strTrim2 = null;
                        }
                        string = runFixed(BridgeOps.deviceConfigListCommand(strTrim2));
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 60:
                        String strOptString18 = jSONObject2.optString("namespace", "");
                        String strOptString19 = jSONObject2.optString("key", "");
                        if (!BridgeOps.validNamespace(strOptString18)) {
                            throw new Exception("Invalid device_config namespace.");
                        }
                        if (!BridgeOps.validConfigKey(strOptString19)) {
                            throw new Exception("Invalid device_config key.");
                        }
                        string = runFixed(BridgeOps.deviceConfigGetCommand(strOptString18, strOptString19)).trim();
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 61:
                        String strOptString20 = jSONObject2.optString("namespace", "");
                        String strOptString21 = jSONObject2.optString("key", "");
                        String strOptString22 = jSONObject2.optString("value", "");
                        if (!BridgeOps.validNamespace(strOptString20)) {
                            throw new Exception("Invalid device_config namespace.");
                        }
                        if (!BridgeOps.validConfigKey(strOptString21)) {
                            throw new Exception("Invalid device_config key.");
                        }
                        if (!BridgeOps.validConfigValue(strOptString22)) {
                            throw new Exception("Value must be a single line of at most 512 characters.");
                        }
                        CmdResult cmdResultRunFixedResult22 = runFixedResult(BridgeOps.deviceConfigPutCommand(strOptString20, strOptString21, strOptString22));
                        if (cmdResultRunFixedResult22.exit != 0 || BridgeOps.hasErrorMarker(cmdResultRunFixedResult22.out)) {
                            throw new Exception("Android did not accept the flag: " + shortOut(cmdResultRunFixedResult22.out));
                        }
                        String strRunFixed16 = runFixed(BridgeOps.deviceConfigGetCommand(strOptString20, strOptString21));
                        if (strOptString22.isEmpty()) {
                            zConfigReadbackMatches = strRunFixed16.trim().isEmpty() || "null".equals(strRunFixed16.trim());
                        } else {
                            zConfigReadbackMatches = BridgeOps.configReadbackMatches(strRunFixed16, strOptString22);
                        }
                        if (!zConfigReadbackMatches) {
                            throw new Exception("Android did not confirm the flag — the re-read did not show the new value.");
                        }
                        string = "Set " + strOptString20 + " / " + strOptString21 + " to \"" + strOptString22 + "\" (verified by re-read).";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 62:
                        string = runFixed(BridgeOps.wifiListCommand());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 63:
                        String strOptString23 = jSONObject2.optString("networkId", "");
                        if (!BridgeOps.validNetworkId(strOptString23)) {
                            throw new Exception("Network id must be a non-negative whole number.");
                        }
                        CmdResult cmdResultRunFixedResult23 = runFixedResult(BridgeOps.wifiForgetCommand(Integer.parseInt(strOptString23.trim())));
                        BridgeOps.Outcome outcomeVerifyWifiForget = BridgeOps.verifyWifiForget(cmdResultRunFixedResult23.out, cmdResultRunFixedResult23.exit);
                        if (!outcomeVerifyWifiForget.ok) {
                            throw new Exception(outcomeVerifyWifiForget.message);
                        }
                        string = outcomeVerifyWifiForget.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 64:
                        string = runFixed(BridgeOps.listUsersCommand());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.ELEMENT_LIST /* 65 */:
                        string = String.valueOf(BridgeOps.parseCurrentUser(runFixed(BridgeOps.currentUserCommand())));
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.ADDRESS /* 66 */:
                        String strOptString24 = jSONObject2.optString(FinderChrome.SORT_NAME, "");
                        if (!BridgeOps.validUserName(strOptString24)) {
                            throw new Exception("User name must be 1–40 characters, no leading dash, no newlines.");
                        }
                        CmdResult cmdResultRunFixedResult24 = runFixedResult(BridgeOps.createUserCommand(strOptString24.trim()));
                        int createUser = BridgeOps.parseCreateUser(cmdResultRunFixedResult24.out);
                        if (cmdResultRunFixedResult24.exit != 0 || createUser < 0) {
                            throw new Exception("Android did not confirm the new user: " + shortOut(cmdResultRunFixedResult24.out));
                        }
                        string = "Created user \"" + strOptString24.trim() + "\" (id " + createUser + ").";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 67:
                        int iOptInt18 = jSONObject2.optInt("userId", -1);
                        if (iOptInt18 < 0) {
                            throw new Exception("Invalid user id.");
                        }
                        try {
                            currentUser = BridgeOps.parseCurrentUser(runFixed(BridgeOps.currentUserCommand()));
                            break;
                        } catch (Exception e3) {
                        }
                        String strRefuseRemoveUser = BridgeOps.refuseRemoveUser(iOptInt18, currentUser);
                        if (strRefuseRemoveUser != null) {
                            throw new Exception(strRefuseRemoveUser);
                        }
                        CmdResult cmdResultRunFixedResult25 = runFixedResult(BridgeOps.removeUserCommand(iOptInt18));
                        BridgeOps.Outcome outcomeVerifyRemoveUser = BridgeOps.verifyRemoveUser(cmdResultRunFixedResult25.out, cmdResultRunFixedResult25.exit);
                        if (!outcomeVerifyRemoveUser.ok) {
                            throw new Exception(outcomeVerifyRemoveUser.message);
                        }
                        string = outcomeVerifyRemoveUser.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.APPLICATION_IMAGE /* 68 */:
                        CmdResult cmdResultRunFixedResult26 = runFixedResult(BridgeOps.helperStartCommand(expectedAppUid));
                        if (cmdResultRunFixedResult26.exit != 0 || !cmdResultRunFixedResult26.out.contains("helper-started")) {
                            throw new Exception("Helper start failed: " + cmdResultRunFixedResult26.out.trim());
                        }
                        string = "Privileged helper starting as shell";
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.DISPLAY_IMAGE /* 69 */:
                        String strOptString25 = jSONObject2.optString("package", "");
                        String strOptString26 = jSONObject2.optString("class", "");
                        if (!PACKAGE_PATTERN.matcher(strOptString25).matches()) {
                            throw new Exception("Invalid package name.");
                        }
                        String strResolveClassName = BridgeOps.resolveClassName(strOptString25, strOptString26);
                        if (!BridgeOps.validClassName(strResolveClassName)) {
                            throw new Exception("Invalid activity class name.");
                        }
                        CmdResult cmdResultRunFixedResult27 = runFixedResult(BridgeOps.launchActivityCommand(strOptString25, strResolveClassName));
                        BridgeOps.Outcome outcomeVerifyAmStart = BridgeOps.verifyAmStart(cmdResultRunFixedResult27.out, cmdResultRunFixedResult27.exit);
                        if (!outcomeVerifyAmStart.ok) {
                            throw new Exception(outcomeVerifyAmStart.message);
                        }
                        string = outcomeVerifyAmStart.message;
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 70:
                        String strOptString27 = jSONObject2.optString("service", "");
                        if (!BridgeOps.validDumpsysService(strOptString27)) {
                            throw new Exception("Dumpsys service is not on the bridge menu.");
                        }
                        string = runFixed(BridgeOps.dumpsysCommand(strOptString27), 14);
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.MESSAGE_REFERENCE /* 71 */:
                        string = listDirJson(jSONObject2.optString("path", ""));
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case 72:
                        File file = new File(BridgeOps.ADB_WIFI_KEEPALIVE_PATH);
                        FileOutputStream fileOutputStream = new FileOutputStream(file);
                        try {
                            fileOutputStream.write(BridgeOps.ADB_WIFI_KEEPALIVE_SCRIPT.getBytes(StandardCharsets.UTF_8));
                            fileOutputStream.close();
                            file.setExecutable(true, false);
                            if (runFixedResult(BridgeOps.adbWifiKeepaliveStartCommand()).exit != 0) {
                                throw new Exception("Keepalive start failed.");
                            }
                            Thread.sleep(300L);
                            String strTrim3 = "";
                            try {
                                strTrim3 = new String(Files.readAllBytes(Paths.get(BridgeOps.ADB_WIFI_KEEPALIVE_PID, new String[0])), StandardCharsets.UTF_8).trim();
                                break;
                            } catch (Exception e4) {
                            }
                            if (!strTrim3.isEmpty() && new File(new StringBuilder().append("/proc/").append(strTrim3).toString()).exists()) {
                                string = "Wireless debugging keepalive running (pid " + strTrim3 + ").";
                            } else {
                                string = "Wireless debugging keepalive installed.";
                            }
                            put(jSONObject, "ok", true);
                            put(jSONObject, "op", strOptString);
                            put(jSONObject, "text", cap(string));
                            if (strEncodeToString != null) {
                                put(jSONObject, "data", strEncodeToString);
                            }
                            return jSONObject;
                        } catch (Throwable th) {
                            try {
                                fileOutputStream.close();
                                throw th;
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                                throw th;
                            }
                        }
                    case 73:
                        runFixedResult(new String[]{"/system/bin/setprop", "service.adb.tcp.port", "5555"});
                        runFixedResult(new String[]{"/system/bin/stop", "adbd"});
                        Thread.sleep(500L);
                        runFixedResult(new String[]{"/system/bin/start", "adbd"});
                        CmdResult cmdResultRunFixedResult28 = runFixedResult(new String[]{"/system/bin/getprop", "service.adb.tcp.port"});
                        string = "adbd TCP port: " + (cmdResultRunFixedResult28.out == null ? "" : cmdResultRunFixedResult28.out.trim());
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    case EACTags.CERTIFICATION_AUTHORITY_PUBLIC_KEY /* 74 */:
                        string = "Control shell bridge stopping. Deep view is off until it is started again.";
                        new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda6
                            @Override // java.lang.Runnable
                            public final void run() {
                                ShellBridgeMain.lambda$handleRequest$6();
                            }
                        }, "control-bridge-stop").start();
                        put(jSONObject, "ok", true);
                        put(jSONObject, "op", strOptString);
                        put(jSONObject, "text", cap(string));
                        if (strEncodeToString != null) {
                            put(jSONObject, "data", strEncodeToString);
                        }
                        return jSONObject;
                    default:
                        throw new Exception("Operation is not on the bridge allowlist.");
                }
            }
            put(jSONObject, "ok", false);
            put(jSONObject, "error", "Request missing or too large.");
            return jSONObject;
        } catch (Exception e5) {
            try {
                jSONObject.put("ok", false);
                jSONObject.put("error", e5.getMessage() == null ? "Bridge error" : e5.getMessage());
            } catch (Exception e6) {
            }
            return jSONObject;
        }
    }

    static /* synthetic */ void lambda$handleRequest$6() {
        try {
            Thread.sleep(350L);
        } catch (Exception e) {
        }
        System.exit(0);
    }

    private static String listDirJson(String str) throws Exception {
        if (str != null && str.startsWith(SharePayload.PAGE_PATH) && str.length() <= 1024) {
            if (str.indexOf(0) < 0) {
                File canonicalFile = new File(str).getCanonicalFile();
                if (!canonicalFile.exists()) {
                    throw new Exception("No such folder: " + canonicalFile.getPath());
                }
                if (!canonicalFile.isDirectory()) {
                    throw new Exception("Not a folder: " + canonicalFile.getPath());
                }
                File[] fileArrListFiles = canonicalFile.listFiles();
                if (fileArrListFiles == null) {
                    throw new Exception("The shell user cannot list " + canonicalFile.getPath() + ".");
                }
                Arrays.sort(fileArrListFiles, new Comparator() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda4
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return ShellBridgeMain.lambda$listDirJson$7((File) obj, (File) obj2);
                    }
                });
                JSONArray jSONArray = new JSONArray();
                int iMin = Math.min(fileArrListFiles.length, AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS);
                for (int i = 0; i < iMin; i++) {
                    File file = fileArrListFiles[i];
                    JSONObject jSONObject = new JSONObject();
                    put(jSONObject, FinderChrome.SORT_NAME, file.getName());
                    put(jSONObject, "dir", Boolean.valueOf(file.isDirectory()));
                    put(jSONObject, FinderChrome.SORT_SIZE, Long.valueOf(file.isDirectory() ? 0L : file.length()));
                    put(jSONObject, "modified", Long.valueOf(file.lastModified()));
                    jSONArray.put(jSONObject);
                }
                JSONObject jSONObject2 = new JSONObject();
                put(jSONObject2, "path", canonicalFile.getPath());
                put(jSONObject2, "total", Integer.valueOf(fileArrListFiles.length));
                jSONObject2.put("entries", jSONArray);
                return jSONObject2.toString();
            }
        }
        throw new Exception("Invalid folder path.");
    }

    static /* synthetic */ int lambda$listDirJson$7(File file, File file2) {
        if (file.isDirectory() != file2.isDirectory()) {
            return file.isDirectory() ? -1 : 1;
        }
        return file.getName().compareToIgnoreCase(file2.getName());
    }

    private static String checkedPackage(JSONObject jSONObject, boolean z) throws Exception {
        String strOptString = jSONObject.optString("package", "");
        if (!PACKAGE_PATTERN.matcher(strOptString).matches()) {
            throw new Exception("Invalid package name.");
        }
        if (REFUSE_ALL.contains(strOptString)) {
            throw new Exception("Refused: " + strOptString + " is on the bridge refuse-list.");
        }
        if (z && REFUSE_DESTRUCTIVE.contains(strOptString)) {
            throw new Exception("Refused: destructive control of " + strOptString + " is protected by the bridge refuse-list.");
        }
        requireInstalled(strOptString);
        return strOptString;
    }

    private static String checkedPackageForEnabled(JSONObject jSONObject, boolean z) throws Exception {
        String strOptString = jSONObject.optString("package", "");
        if (!PACKAGE_PATTERN.matcher(strOptString).matches()) {
            throw new Exception("Invalid package name.");
        }
        ProtectedOverride.Decision decisionDecideEnable = ProtectedOverride.decideEnable(strOptString, z);
        if (decisionDecideEnable != ProtectedOverride.Decision.ALLOW) {
            throw new Exception(ProtectedOverride.refusalText(strOptString, decisionDecideEnable));
        }
        requireInstalled(strOptString);
        return strOptString;
    }

    private static void requireInstalled(String str) throws Exception {
        if (!runFixed(new String[]{"/system/bin/pm", "path", str}).trim().startsWith("package:")) {
            throw new Exception("Refused: " + str + " is not installed.");
        }
    }

    private static int packageUid(String str) throws Exception {
        Matcher matcher = Pattern.compile("uid:(\\d+)").matcher(runFixed(new String[]{"/system/bin/cmd", "package", FinderChrome.VIEW_LIST, "packages", "-U", str}));
        if (!matcher.find()) {
            throw new Exception("Could not resolve a UID for " + str + ".");
        }
        return Integer.parseInt(matcher.group(1));
    }

    private static int parseInt(String str, int i) {
        try {
            return Integer.parseInt(str);
        } catch (Exception e) {
            return i;
        }
    }

    private static final class CmdResult {
        final int exit;
        final String out;

        CmdResult(String str, int i) {
            this.out = str;
            this.exit = i;
        }
    }

    private static final class CmdBytes {
        final byte[] data;
        final int exit;
        final String stderr;

        CmdBytes(byte[] bArr, int i, String str) {
            this.data = bArr;
            this.exit = i;
            this.stderr = str;
        }
    }

    private static String runFixed(String[] strArr) throws Exception {
        return runFixedResult(strArr, 12).out;
    }

    private static String runFixed(String[] strArr, int i) throws Exception {
        return runFixedResult(strArr, i).out;
    }

    private static CmdResult runFixedResult(String[] strArr) throws Exception {
        return runFixedResult(strArr, 12);
    }

    private static CmdResult runFixedResult(String[] strArr, int i) throws Exception {
        int iExitValue;
        CmdResult cmdResult;
        final java.lang.Process processStart = new ProcessBuilder(strArr).redirectErrorStream(true).start();
        final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeMain.lambda$runFixedResult$8(processStart, byteArrayOutputStream);
            }
        }, "control-bridge-command-output");
        thread.start();
        if (!processStart.waitFor(i, TimeUnit.SECONDS)) {
            processStart.destroyForcibly();
            throw new Exception("The fixed allowlisted command timed out.");
        }
        thread.join(1000L);
        try {
            iExitValue = processStart.exitValue();
        } catch (Exception e) {
            iExitValue = -1;
        }
        synchronized (byteArrayOutputStream) {
            cmdResult = new CmdResult(new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8), iExitValue);
        }
        return cmdResult;
    }

    static /* synthetic */ void lambda$runFixedResult$8(java.lang.Process process, ByteArrayOutputStream byteArrayOutputStream) {
        try {
            InputStream inputStream = process.getInputStream();
            try {
                byte[] bArr = new byte[8192];
                while (true) {
                    int i = inputStream.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    synchronized (byteArrayOutputStream) {
                        try {
                            if (byteArrayOutputStream.size() < 1200000) {
                                byteArrayOutputStream.write(bArr, 0, Math.min(i, 1200000 - byteArrayOutputStream.size()));
                            }
                        } catch (Throwable th) {
                            throw th;
                        }
                    }
                }
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (Throwable th2) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th3) {
                        th2.addSuppressed(th3);
                    }
                }
                throw th2;
            }
        } catch (Exception e) {
        }
    }

    private static CmdBytes runFixedBytes(String[] strArr, final int i) throws Exception {
        int iExitValue;
        byte[] byteArray;
        String str;
        final java.lang.Process processStart = new ProcessBuilder(strArr).start();
        final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        final ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream();
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeMain.lambda$runFixedBytes$9(processStart, byteArrayOutputStream, i);
            }
        }, "control-bridge-command-bytes");
        Thread thread2 = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeMain.lambda$runFixedBytes$10(processStart, byteArrayOutputStream2);
            }
        }, "control-bridge-command-stderr");
        thread.start();
        thread2.start();
        if (!processStart.waitFor(12L, TimeUnit.SECONDS)) {
            processStart.destroyForcibly();
            throw new Exception("The fixed allowlisted command timed out.");
        }
        thread.join(1000L);
        thread2.join(1000L);
        try {
            iExitValue = processStart.exitValue();
        } catch (Exception e) {
            iExitValue = -1;
        }
        synchronized (byteArrayOutputStream) {
            byteArray = byteArrayOutputStream.toByteArray();
        }
        synchronized (byteArrayOutputStream2) {
            str = new String(byteArrayOutputStream2.toByteArray(), StandardCharsets.UTF_8);
        }
        return new CmdBytes(byteArray, iExitValue, str);
    }

    static /* synthetic */ void lambda$runFixedBytes$9(java.lang.Process process, ByteArrayOutputStream byteArrayOutputStream, int i) {
        try {
            InputStream inputStream = process.getInputStream();
            try {
                byte[] bArr = new byte[8192];
                while (true) {
                    int i2 = inputStream.read(bArr);
                    if (i2 <= 0) {
                        break;
                    }
                    synchronized (byteArrayOutputStream) {
                        try {
                            if (byteArrayOutputStream.size() < i) {
                                byteArrayOutputStream.write(bArr, 0, Math.min(i2, i - byteArrayOutputStream.size()));
                            }
                        } catch (Throwable th) {
                            throw th;
                        }
                    }
                }
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (Throwable th2) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th3) {
                        th2.addSuppressed(th3);
                    }
                }
                throw th2;
            }
        } catch (Exception e) {
        }
    }

    static /* synthetic */ void lambda$runFixedBytes$10(java.lang.Process process, ByteArrayOutputStream byteArrayOutputStream) {
        try {
            InputStream errorStream = process.getErrorStream();
            try {
                byte[] bArr = new byte[8192];
                while (true) {
                    int i = errorStream.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    synchronized (byteArrayOutputStream) {
                        try {
                            if (byteArrayOutputStream.size() < 4096) {
                                byteArrayOutputStream.write(bArr, 0, Math.min(i, 4096 - byteArrayOutputStream.size()));
                            }
                        } catch (Throwable th) {
                            throw th;
                        }
                    }
                }
                if (errorStream != null) {
                    errorStream.close();
                }
            } catch (Throwable th2) {
                if (errorStream != null) {
                    try {
                        errorStream.close();
                    } catch (Throwable th3) {
                        th2.addSuppressed(th3);
                    }
                }
                throw th2;
            }
        } catch (Exception e) {
        }
    }

    private static String shortOut(String str) {
        if (str == null) {
            return "(no output)";
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty()) {
            return "(no output)";
        }
        if (strTrim.length() <= 200) {
            return strTrim;
        }
        return strTrim.substring(0, 200) + "…";
    }

    private static long fileSize(String str) {
        if (str == null) {
            return -1L;
        }
        File file = new File(str);
        if (file.isFile()) {
            return file.length();
        }
        return -1L;
    }

    private static void drainStream(final InputStream inputStream, String str) {
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShellBridgeMain$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                ShellBridgeMain.lambda$drainStream$11(inputStream);
            }
        }, str);
        thread.setDaemon(true);
        thread.start();
    }

    static /* synthetic */ void lambda$drainStream$11(InputStream inputStream) {
        try {
            try {
                do {
                } while (inputStream.read(new byte[8192]) >= 0);
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (Throwable th) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
        }
    }

    private static String longTaskStatus(java.lang.Process process, String str) {
        if (process == null) {
            return BridgeOps.composeLongTaskStatus("NONE", null, -1L);
        }
        if (process.isAlive()) {
            return BridgeOps.composeLongTaskStatus("RUNNING", str, fileSize(str));
        }
        return BridgeOps.composeLongTaskStatus("FINISHED", str, fileSize(str));
    }

    private static boolean stopProcess(java.lang.Process process) {
        process.destroy();
        try {
            if (process.waitFor(3L, TimeUnit.SECONDS)) {
                return true;
            }
        } catch (Exception e) {
        }
        process.destroyForcibly();
        try {
            process.waitFor(2L, TimeUnit.SECONDS);
            return false;
        } catch (Exception e2) {
            return false;
        }
    }

    private static String filterLog(String str, String str2, int i) {
        int iMax = Math.max(25, Math.min(500, i));
        String lowerCase = str2 == null ? "" : str2.trim().toLowerCase();
        String[] strArrSplit = str.split("\\n");
        ArrayList arrayList = new ArrayList();
        for (String str3 : strArrSplit) {
            if (lowerCase.isEmpty() || str3.toLowerCase().contains(lowerCase)) {
                arrayList.add(str3);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int iMax2 = Math.max(0, arrayList.size() - iMax); iMax2 < arrayList.size(); iMax2++) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append((String) arrayList.get(iMax2));
        }
        return sb.toString();
    }

    private static String cap(String str) {
        if (str == null) {
            return "";
        }
        return str.length() <= MAX_OUTPUT_CHARS ? str : str.substring(str.length() - MAX_OUTPUT_CHARS);
    }

    private static String readLine(InputStream inputStream) throws Exception {
        return new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8)).readLine();
    }

    private static void writeLine(OutputStream outputStream, String str) throws Exception {
        outputStream.write((str + StringUtils.LF).getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
    }

    private static boolean writeLineQuiet(OutputStream outputStream, String str) {
        try {
            writeLine(outputStream, str);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void put(JSONObject jSONObject, String str, Object obj) {
        try {
            jSONObject.put(str, obj);
        } catch (Exception e) {
        }
    }
}
