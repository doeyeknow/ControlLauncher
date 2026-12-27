/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.SoftApConfiguration;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class PsiphonShare {
    public static final int HTTP_FWD_PORT = 18080;
    public static final int PSIPHON_HTTP_PORT = 8080;
    public static final int PSIPHON_SOCKS_PORT = 1080;
    public static final int SOCKS_FWD_PORT = 11080;
    private static Runnable autoOff;
    public static volatile boolean boundAllInterfaces;
    private static volatile long egressProbeAt;
    private static volatile boolean egressReady;
    private static WifiManager.LocalOnlyHotspotReservation reservation;
    public static volatile boolean running;
    public static volatile long startedAtMs;
    private static final String[] PSIPHON_PACKAGES = {"com.psiphon3", "com.psiphon3.subscription"};
    public static volatile String status = "Off.";
    public static volatile String ssid = "";
    public static volatile String password = "";
    public static volatile String gatewayIp = "";
    public static volatile int autoOffMinutes = 30;
    public static final AtomicLong bytesUp = new AtomicLong();
    public static final AtomicLong bytesDown = new AtomicLong();
    public static final AtomicInteger connectionsTotal = new AtomicInteger();
    public static final AtomicInteger connectionsActive = new AtomicInteger();
    private static final List<ServerSocket> servers = Collections.synchronizedList(new ArrayList());
    private static final Handler handler = new Handler(Looper.getMainLooper());

    private PsiphonShare() {
    }

    public static String psiphonPackage(Context context) {
        for (String str : PSIPHON_PACKAGES) {
            try {
                context.getPackageManager().getPackageInfo(str, 0);
                return str;
            } catch (Exception e) {
            }
        }
        return null;
    }

    public static boolean vpnActive(Context context) {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (connectivityManager == null) {
                return false;
            }
            for (Network network : connectivityManager.getAllNetworks()) {
                NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(network);
                if (networkCapabilities != null && networkCapabilities.hasTransport(4)) {
                    return true;
                }
            }
        } catch (Exception e) {
        }
        return false;
    }

    public static boolean egressReady(Context context) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - egressProbeAt < SoundExchange.ACK_WINDOW_MS) {
            return egressReady;
        }
        egressProbeAt = jCurrentTimeMillis;
        egressReady = psiphonPackage(context) != null && probePort(PSIPHON_SOCKS_PORT);
        return egressReady;
    }

    public static boolean probePort(int i) {
        try {
            Socket socket = new Socket();
            try {
                socket.connect(new InetSocketAddress("127.0.0.1", i), 700);
                socket.close();
                return true;
            } catch (Throwable th) {
                try {
                    socket.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean hasPermission(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            return context.checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") == 0;
        }
        return context.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
    }

    public static synchronized void start(Context context) {
        Context applicationContext = context.getApplicationContext();
        if (running) {
            return;
        }
        if (!hasPermission(applicationContext)) {
            status = "Nearby Wi-Fi permission is off, so the hotspot can't start. Grant it and try again.";
            return;
        }
        WifiManager wifiManager = (WifiManager) applicationContext.getSystemService("wifi");
        if (wifiManager == null) {
            status = "This phone has no Wi-Fi service.";
            return;
        }
        password = genPassword();
        ssid = "Control-Psiphon";
        status = "Starting hotspot…";
        AnonymousClass1 anonymousClass1 = new AnonymousClass1(applicationContext);
        try {
            if (!startConfigured(wifiManager, applicationContext, anonymousClass1)) {
                wifiManager.startLocalOnlyHotspot(anonymousClass1, handler);
            }
        } catch (Exception e) {
            status = "Hotspot refused: " + e.getMessage();
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.PsiphonShare$1, reason: invalid class name */
    static class AnonymousClass1 extends WifiManager.LocalOnlyHotspotCallback {
        final /* synthetic */ Context val$c;

        AnonymousClass1(Context context) {
            this.val$c = context;
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onStarted(WifiManager.LocalOnlyHotspotReservation localOnlyHotspotReservation) {
            MeshHotspotGuard.lohsStarted("psiphon");
            PsiphonShare.reservation = localOnlyHotspotReservation;
            PsiphonShare.readConfig(localOnlyHotspotReservation);
            PsiphonShare.running = true;
            PsiphonShare.startedAtMs = System.currentTimeMillis();
            PsiphonShare.bytesUp.set(0L);
            PsiphonShare.bytesDown.set(0L);
            PsiphonShare.connectionsTotal.set(0);
            PsiphonShare.connectionsActive.set(0);
            PsiphonShare.status = "Hotspot up. Starting proxy forwarders…";
            OwnLog.log(this.val$c, "psiphon-share", "hotspot started ssid=" + PsiphonShare.ssid);
            PsiphonShare.startService(this.val$c);
            PsiphonShare.scheduleAutoOff(this.val$c);
            final Context context = this.val$c;
            new Thread(new Runnable() { // from class: app.control.launcher.PsiphonShare$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    PsiphonShare.startForwarders(context);
                }
            }, "psiphon-fwd-start").start();
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onStopped() {
            MeshHotspotGuard.lohsStopped("psiphon");
            PsiphonShare.stopInternal(this.val$c, "Hotspot stopped by the system.");
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onFailed(int i) {
            MeshHotspotGuard.lohsStopped("psiphon");
            PsiphonShare.running = false;
            PsiphonShare.status = "Hotspot couldn't start (" + PsiphonShare.failWords(i) + "). If the system hotspot is already on, turn it off and retry.";
            OwnLog.log(this.val$c, "psiphon-share", "hotspot failed reason=" + i);
        }
    }

    private static boolean startConfigured(WifiManager wifiManager, Context context, WifiManager.LocalOnlyHotspotCallback localOnlyHotspotCallback) {
        try {
            Class<?> cls = Class.forName("android.net.wifi.SoftApConfiguration$Builder");
            Object objNewInstance = cls.getConstructor(new Class[0]).newInstance(new Object[0]);
            Object objWifiSsid = wifiSsid(ssid);
            if (objWifiSsid != null) {
                cls.getMethod("setWifiSsid", objWifiSsid.getClass()).invoke(objNewInstance, objWifiSsid);
            }
            cls.getMethod("setPassphrase", String.class, Integer.TYPE).invoke(objNewInstance, password, 1);
            WifiManager.class.getMethod("startLocalOnlyHotspotWithConfiguration", SoftApConfiguration.class, Executor.class, WifiManager.LocalOnlyHotspotCallback.class).invoke(wifiManager, cls.getMethod("build", new Class[0]).invoke(objNewInstance, new Object[0]), context.getMainExecutor(), localOnlyHotspotCallback);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static Object wifiSsid(String str) {
        try {
            Class<?> cls = Class.forName("android.net.wifi.WifiSsid");
            try {
                return cls.getMethod("fromString", String.class).invoke(null, str);
            } catch (Exception e) {
                return cls.getMethod("fromBytes", byte[].class).invoke(null, str.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e2) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void readConfig(WifiManager.LocalOnlyHotspotReservation localOnlyHotspotReservation) {
        try {
            SoftApConfiguration softApConfiguration = localOnlyHotspotReservation.getSoftApConfiguration();
            if (softApConfiguration != null) {
                String ssid2 = softApConfiguration.getSsid();
                if (ssid2 != null && !ssid2.isEmpty() && !"<unknown ssid>".equals(ssid2)) {
                    ssid = ssid2.replace("\"", "");
                }
                String passphrase = softApConfiguration.getPassphrase();
                if (passphrase == null || passphrase.isEmpty()) {
                    return;
                }
                password = passphrase;
            }
        } catch (Exception e) {
        }
    }

    public static synchronized void stop(Context context) {
        stopInternal(context.getApplicationContext(), "Off.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized void stopInternal(Context context, String str) {
        boolean z = running;
        running = false;
        status = str;
        if (autoOff != null) {
            handler.removeCallbacks(autoOff);
        }
        synchronized (servers) {
            Iterator<ServerSocket> it = servers.iterator();
            while (it.hasNext()) {
                try {
                    it.next().close();
                } catch (Exception e) {
                }
            }
            servers.clear();
        }
        if (reservation != null) {
            try {
                reservation.close();
            } catch (Exception e2) {
            }
            reservation = null;
        }
        gatewayIp = "";
        boundAllInterfaces = false;
        try {
            context.stopService(new Intent(context, (Class<?>) PsiphonShareService.class));
        } catch (Exception e3) {
        }
        if (z) {
            OwnLog.log(context, "psiphon-share", "stopped: " + str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void scheduleAutoOff(final Context context) {
        if (autoOff != null) {
            handler.removeCallbacks(autoOff);
        }
        if (autoOffMinutes <= 0) {
            return;
        }
        autoOff = new Runnable() { // from class: app.control.launcher.PsiphonShare$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                PsiphonShare.stopInternal(context, "Auto-off after " + PsiphonShare.autoOffMinutes + " minutes.");
            }
        };
        handler.postDelayed(autoOff, ((long) autoOffMinutes) * 60000);
    }

    public static void setAutoOff(Context context, int i) {
        autoOffMinutes = i;
        if (running) {
            scheduleAutoOff(context.getApplicationContext());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void startService(Context context) {
        try {
            context.startForegroundService(new Intent(context, (Class<?>) PsiphonShareService.class));
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void startForwarders(Context context) {
        String strHotspotIp = null;
        for (int i = 0; i < 20 && running && strHotspotIp == null; i++) {
            strHotspotIp = hotspotIp();
            if (strHotspotIp == null) {
                try {
                    Thread.sleep(500L);
                } catch (Exception e) {
                }
            }
        }
        if (running) {
            String str = "";
            gatewayIp = strHotspotIp == null ? "" : strHotspotIp;
            boundAllInterfaces = strHotspotIp == null;
            boolean zForward = forward(strHotspotIp, HTTP_FWD_PORT, PSIPHON_HTTP_PORT);
            boolean zForward2 = forward(strHotspotIp, SOCKS_FWD_PORT, PSIPHON_SOCKS_PORT);
            if (zForward || zForward2) {
                String str2 = strHotspotIp == null ? "this phone's hotspot IP" : strHotspotIp;
                if (boundAllInterfaces) {
                    str = " Warning: hotspot interface not identified, forwarders listen on all interfaces.";
                }
                status = "Sharing. Clients set proxy to " + str2 + ":18080 (HTTP) or :11080 (SOCKS)." + str;
                OwnLog.log(context, "psiphon-share", "forwarders up ip=" + strHotspotIp + " http=" + zForward + " socks=" + zForward2);
                return;
            }
            status = "Hotspot is up but proxy forwarders couldn't bind. Ports 18080/11080 may be in use.";
        }
    }

    private static boolean forward(String str, int i, final int i2) {
        final ServerSocket serverSocket;
        try {
            if (str == null) {
                serverSocket = new ServerSocket(i);
            } else {
                serverSocket = new ServerSocket(i, 50, InetAddress.getByName(str));
            }
            servers.add(serverSocket);
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.PsiphonShare$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    PsiphonShare.lambda$forward$2(serverSocket, i2);
                }
            }, "psiphon-accept-" + i);
            thread.setDaemon(true);
            thread.start();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static /* synthetic */ void lambda$forward$2(ServerSocket serverSocket, final int i) {
        while (running && !serverSocket.isClosed()) {
            try {
                final Socket socketAccept = serverSocket.accept();
                connectionsTotal.incrementAndGet();
                connectionsActive.incrementAndGet();
                new Thread(new Runnable() { // from class: app.control.launcher.PsiphonShare$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        try {
                            PsiphonShare.relay(socketAccept, i);
                        } catch (Throwable ignored) {
                        }
                    }
                }, "psiphon-relay").start();
            } catch (Exception e) {
                return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void relay(final Socket socket, int i) throws Throwable {
        Throwable th = null; // M1: jadx dropped catch-variable declaration
        Socket socket2 = null;
        try {
            try {
                final Socket socket3 = new Socket("127.0.0.1", i);
                try {
                    Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.PsiphonShare$$ExternalSyntheticLambda3
                        @Override // java.lang.Runnable
                        public final void run() {
                            PsiphonShare.pump(socket, socket3, PsiphonShare.bytesUp);
                        }
                    });
                    thread.setDaemon(true);
                    thread.start();
                    pump(socket3, socket, bytesDown);
                    connectionsActive.decrementAndGet();
                    try {
                        socket.close();
                    } catch (Exception e) {
                    }
                    socket3.close();
                } catch (Exception e2) {
                    socket2 = socket3;
                    connectionsActive.decrementAndGet();
                    try {
                        socket.close();
                    } catch (Exception e3) {
                    }
                    if (socket2 == null) {
                    } else {
                        socket2.close();
                    }
                } catch (Throwable thM1) { th = thM1;
                    th = th;
                    socket2 = socket3;
                    connectionsActive.decrementAndGet();
                    try {
                        socket.close();
                    } catch (Exception e4) {
                    }
                    if (socket2 == null) {
                        throw th;
                    }
                    try {
                        socket2.close();
                        throw th;
                    } catch (Exception e5) {
                        throw th;
                    }
                }
            } catch (Exception e6) {
            }
        } catch (Exception e7) {
        } catch (Throwable th2) {
            th = th2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pump(Socket socket, Socket socket2, AtomicLong atomicLong) {
        try {
            InputStream inputStream = socket.getInputStream();
            OutputStream outputStream = socket2.getOutputStream();
            byte[] bArr = new byte[16384];
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                outputStream.write(bArr, 0, i);
                outputStream.flush();
                atomicLong.addAndGet(i);
            }
        } catch (Exception e) {
        }
        try { // M2: jadx duplicated shutdownOutput outside the try (unhandled IOException)
            socket2.shutdownOutput();
        } catch (Exception e2) {
        }
    }

    static String hotspotIp() {
        String hostAddress;
        String str = null;
        try {
            for (NetworkInterface networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (networkInterface.isUp() && !networkInterface.isLoopback()) {
                    String lowerCase = networkInterface.getName().toLowerCase();
                    boolean z = lowerCase.contains("ap") || lowerCase.contains("swlan") || lowerCase.contains("softap") || lowerCase.contains("p2p") || lowerCase.equals("wlan1") || lowerCase.equals("wlan2");
                    for (InetAddress inetAddress : Collections.list(networkInterface.getInetAddresses())) {
                        if ((inetAddress instanceof Inet4Address) && (hostAddress = inetAddress.getHostAddress()) != null && !hostAddress.startsWith("127.")) {
                            if (z) {
                                return hostAddress;
                            }
                            if (!lowerCase.equals("wlan0") && hostAddress.endsWith(".1")) {
                                str = hostAddress;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
        }
        return str;
    }

    private static String genPassword() {
        SecureRandom secureRandom = new SecureRandom();
        StringBuilder sb = new StringBuilder("control-");
        for (int i = 0; i < 8; i++) {
            sb.append("abcdefghjkmnpqrstuvwxyz23456789".charAt(secureRandom.nextInt("abcdefghjkmnpqrstuvwxyz23456789".length())));
        }
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String failWords(int i) {
        switch (i) {
            case 1:
                return "no Wi-Fi channel free";
            case 4:
                return "tethering not allowed on this phone";
            default:
                return "system gave no reason";
        }
    }

    public static String instructions() {
        String str = gatewayIp.isEmpty() ? "<phone hotspot IP>" : gatewayIp;
        return "1. Join Wi-Fi \"" + ssid + "\" password " + password + "\n2. Set that network's proxy: Manual, host " + str + ", port 18080 (HTTP)\n   SOCKS5 apps: " + str + ":11080\n3. Only apps using the proxy go through Psiphon. Verify on the client: check its public IP matches Psiphon's exit, not your carrier/Wi-Fi IP.";
    }
}
