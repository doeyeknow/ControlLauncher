/* M1 provenance: exact-patch-java. Verbatim from patches/src/TrafficMonitorVpnService.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * System-wide network traffic monitor + VPN passthrough
 * (3.166, Tim's request).
 *
 * One VpnService routes all IPv4 traffic through Control:
 * packets are logged with per-app attribution
 * (ConnectivityManager.getConnectionOwnerUid, API 29+),
 * DNS questions/answers, TLS SNI and plain-HTTP Host are
 * extracted, and the existing NatEngine does the NAT
 * forwarding so mesh NAT code is untouched. Modes:
 * monitor (log only), alert (log + flag), block (drop
 * spyware/malware/tracker matches with exact reason).
 *
 * Passthrough: Android allows only ONE active VpnService
 * system-wide, so another VPN app cannot run beside this
 * one. Passthrough therefore means Control's VPN chains
 * its traffic through an upstream endpoint itself:
 * SOCKS5, HTTP CONNECT, or the Psiphon SOCKS road
 * (127.0.0.1:1080 when Psiphon is running). WireGuard /
 * OpenVPN configs can be imported and inspected, but no
 * tunnel engine is bundled, so they cannot carry traffic
 * yet — the UI says so instead of faking it. Per-app
 * split tunneling chooses direct vs upstream vs block;
 * monitor/block modes apply over chained traffic too.
 *
 * OFF by default, manual start only, no autostart on
 * home load or boot (3.165 nuclear safe startup kept).
 *
 * Ceilings: VPN consent required; one VPN at a time
 * (conflicts with mesh NAT / ad-filter DNS VPN / any
 * other VPN app); encrypted payloads are not readable
 * (metadata, DNS, SNI only); IPv6, tethering and some
 * system traffic bypass; battery cost while running.
 */
public class TrafficMonitorVpnService extends VpnService
        implements NatEngine.Host {

    public static final String ACTION_START =
            "app.control.launcher.START_TRAFFIC_MONITOR";
    public static final String ACTION_STOP =
            "app.control.launcher.STOP_TRAFFIC_MONITOR";
    public static final String PREFS = "traffic_monitor";
    private static final String TAG = "TrafficMonitor";
    private static final int NOTIF_ID = 7;
    private static final int MAX_EVENTS = 500;

    // ---- shared state for the UI (poll-based) ----
    public static volatile boolean running;
    public static volatile String statusLine = "Stopped.";
    public static volatile String upstreamHealth = "n/a";
    private static final ArrayDeque<String> EVENTS =
            new ArrayDeque<>();

    public static List<String> eventsSnapshot() {
        synchronized (EVENTS) {
            return new ArrayList<>(EVENTS);
        }
    }

    public static void clearEvents() {
        synchronized (EVENTS) {
            EVENTS.clear();
        }
    }

    // ---- config snapshot (loaded at start + on change) ----
    static final class Config {
        int mode = TrafficRules.MODE_MONITOR;
        boolean failClosed = false;
        int defaultRoute = TrafficRules.ROUTE_DIRECT;
        Set<String> allowHosts;
        Set<String> blockHosts;
        Map<String, Integer> appRoutes;
        TrafficRules.Upstream upstream =
                new TrafficRules.Upstream();
        String upstreamApp = "";
    }

    static Config loadConfig(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE);
        Config c = new Config();
        c.mode = p.getInt("mode", TrafficRules.MODE_MONITOR);
        c.failClosed = p.getBoolean("fail_closed", false);
        c.defaultRoute = p.getInt("default_route",
                TrafficRules.ROUTE_DIRECT);
        c.allowHosts = TrafficRules.parseHostRules(
                p.getString("allow_hosts", ""));
        c.blockHosts = TrafficRules.parseHostRules(
                p.getString("block_hosts", ""));
        c.appRoutes = TrafficRules.parseAppRoutes(
                p.getString("app_routes", ""));
        c.upstream.type = p.getInt("upstream_type",
                TrafficRules.UPSTREAM_NONE);
        c.upstream.host = p.getString("upstream_host", "");
        c.upstream.port = p.getInt("upstream_port", 0);
        c.upstream.user = p.getString("upstream_user", "");
        c.upstream.pass = p.getString("upstream_pass", "");
        c.upstream.configSummary =
                p.getString("upstream_config_summary", "");
        c.upstreamApp = p.getString("upstream_app", "");
        return c;
    }

    private volatile Config config;
    private NatEngine engine;
    private ParcelFileDescriptor tun;
    private FileOutputStream tunOut;
    private Thread readerThread;
    private Thread tickerThread;
    private Thread healthThread;
    private ExecutorService workers;
    private DatagramSocket udpSocket;
    private Socket udpAssocControl;
    private InetSocketAddress udpRelayAddr;
    private final Object writeLock = new Object();
    private final Map<TcpFlow, Conn> conns =
            new ConcurrentHashMap<>();
    private final Map<String, Flow> flows =
            new ConcurrentHashMap<>();
    private final Map<Integer, String> dnsMap =
            new ConcurrentHashMap<>();
    private final Map<Integer, String> uidLabels =
            new ConcurrentHashMap<>();
    private volatile boolean alive;

    private static final class Flow {
        String key;
        int proto;
        int srcPort;
        int dstIp;
        int dstPort;
        String host;
        String pkg;
        String appLabel;
        int uid = -1;
        int route = TrafficRules.ROUTE_DIRECT;
        boolean blocked;
        boolean hostChecked;
        boolean udpLogged;
        long bytesOut;
        long bytesIn;
        long firstSeen;
    }

    private static final class Conn {
        Socket socket;
        OutputStream out;
        final ArrayDeque<byte[]> queue = new ArrayDeque<>();
        volatile boolean open = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags,
                              int startId) {
        try {
            if (intent != null && ACTION_STOP.equals(
                    intent.getAction())) {
                shutdown("stopped by user");
                return START_NOT_STICKY;
            }
            // 3.280: Tim removed the VPN profile. A
            // system always-on restart (null intent /
            // VpnService interface action) must not
            // resurrect it; only Control's own
            // explicit ACTION_START (Tim setting up
            // again in the monitor screen) may run.
            boolean explicitStart = intent != null
                    && ACTION_START.equals(
                            intent.getAction());
            if (VpnRemove280.shouldRefuseStart(
                    VpnRemove280.isRemoved(this),
                    explicitStart)) {
                shutdown("vpn profile removed");
                statusLine = "VPN profile removed -- "
                        + "not restarting. Forget "
                        + "Control in Settings > VPN, "
                        + "or set up again in the "
                        + "traffic monitor. "
                        + VpnRemove280.MARKER;
                return START_NOT_STICKY;
            }
            if (alive) {
                config = loadConfig(this);
                statusLine = describeStatus();
                return START_STICKY;
            }
            config = loadConfig(this);
            VpnAlwaysOn268.ensureAuto(this);
            startForegroundSafe();
            if (!establish()) {
                statusLine = "Could not create VPN interface "
                        + "(consent missing, or another VPN "
                        + "holds the slot).";
                shutdown("establish failed");
                return START_NOT_STICKY;
            }
            alive = true;
            running = true;
            engine = new NatEngine(this);
            workers = Executors.newCachedThreadPool();
            openUdpSocket();
            readerThread = new Thread(new Runnable() {
                @Override public void run() { readLoop(); }
            }, "traffic-reader");
            readerThread.start();
            tickerThread = new Thread(new Runnable() {
                @Override public void run() { tickLoop(); }
            }, "traffic-ticker");
            tickerThread.start();
            healthThread = new Thread(new Runnable() {
                @Override public void run() { healthLoop(); }
            }, "traffic-health");
            healthThread.start();
            statusLine = describeStatus();
            logEvent("SYSTEM", "monitor started: " + statusLine);
            return START_STICKY;
        } catch (Throwable t) {
            Log.w(TAG, "start failed", t);
            statusLine = "Start failed: " + t;
            try {
                shutdown("start failed");
            } catch (Throwable ignored) {
            }
            return START_NOT_STICKY;
        }
    }

    private String describeStatus() {
        Config c = config;
        if (c == null) return "Running.";
        return "Running · mode "
                + TrafficRules.modeName(c.mode)
                + " · upstream " + c.upstream.describe()
                + " · default route "
                + TrafficRules.routeName(c.defaultRoute)
                + (c.failClosed ? " · fail-closed"
                        : " · fail-open");
    }

    private void startForegroundSafe() {
        NotificationManager nm = (NotificationManager)
                getSystemService(NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(
                "control-background") == null) {
            nm.createNotificationChannel(new NotificationChannel(
                    "control-background", "Control background",
                    NotificationManager.IMPORTANCE_LOW));
        }
        Notification n = new Notification.Builder(
                this, "control-background")
                .setContentTitle("Control traffic monitor is on")
                .setContentText("System traffic is being "
                        + "monitored through Control's VPN.")
                .setSmallIcon(android.R.drawable
                        .stat_sys_download_done)
                .setContentIntent(PendingIntent.getActivity(
                        this, 0, new Intent(this,
                                TrafficMonitorActivity.class),
                        PendingIntent.FLAG_IMMUTABLE))
                .setOngoing(true)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, 1 << 30);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Throwable t) {
            try {
                startForeground(NOTIF_ID, n);
            } catch (Throwable ignored) {
            }
        }
    }

    private boolean establish() {
        try {
            Builder builder = new Builder();
            builder.setSession("Control traffic monitor");
            builder.addAddress("10.0.0.2", 32);
            builder.addDnsServer("10.0.0.1");
            builder.addRoute("0.0.0.0", 0);
            builder.setMtu(NatEngine.MTU);
            try {
                builder.addDisallowedApplication(
                        getPackageName());
            } catch (Exception ignored) {
            }
            // 3.268: another VPN through Control — its
            // package bypasses Control's TUN (no loop)
            // while Control chains to its proxy endpoint.
            try {
                String upApp = config == null ? ""
                        : config.upstreamApp;
                if (upApp != null && !upApp.isEmpty()
                        && !upApp.equals(getPackageName())) {
                    builder.addDisallowedApplication(upApp);
                }
            } catch (Exception ignored) {
            }
            tun = builder.establish();
            if (tun == null) return false;
            tunOut = new FileOutputStream(
                    tun.getFileDescriptor());
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "establish threw", t);
            return false;
        }
    }

    // --------------------------------------------------
    // Packet path: log/attribute/decide, then NatEngine
    // --------------------------------------------------

    private void readLoop() {
        FileInputStream in = new FileInputStream(
                tun.getFileDescriptor());
        byte[] buf = new byte[32767];
        while (alive) {
            try {
                int n = in.read(buf);
                if (n <= 0) continue;
                byte[] packet = new byte[n];
                System.arraycopy(buf, 0, packet, 0, n);
                if (!inspectOutbound(packet, n)) {
                    continue; // blocked: dropped here
                }
                NatEngine e = engine;
                if (e != null) {
                    try {
                        e.onPacket(packet, n,
                                System.currentTimeMillis());
                    } catch (Throwable t) {
                        Log.w(TAG, "engine packet", t);
                    }
                }
            } catch (IOException e) {
                if (alive) Log.w(TAG, "tun read", e);
                return;
            } catch (Throwable t) {
                Log.w(TAG, "read loop", t);
            }
        }
    }

    private void tickLoop() {
        while (alive) {
            try {
                Thread.sleep(1000L);
                NatEngine e = engine;
                if (e != null && alive) {
                    e.onTick(System.currentTimeMillis());
                }
                long cutoff = System.currentTimeMillis()
                        - 600000L;
                for (Flow f : flows.values()) {
                    if (f.firstSeen < cutoff) {
                        flows.remove(f.key);
                    }
                }
            } catch (InterruptedException e) {
                return;
            } catch (Throwable ignored) {
            }
        }
    }

    /** Returns false if the packet must be dropped. */
    private boolean inspectOutbound(byte[] b, int len) {
        try {
            if (len < 20 || (b[0] >> 4) != 4) {
                return true; // engine ignores non-IPv4 too
            }
            int ihl = (b[0] & 15) * 4;
            if (ihl < 20 || len < ihl) return true;
            int proto = b[9] & 255;
            int dstIp = readIp(b, 16);
            if (proto == 6 && len >= ihl + 20) {
                int srcPort = u16(b, ihl);
                int dstPort = u16(b, ihl + 2);
                int flags = b[ihl + 13] & 255;
                int dataOff = ((b[ihl + 12] >> 4) & 15) * 4;
                Flow f = flowFor(6, srcPort, dstIp, dstPort);
                f.bytesOut += len;
                if ((flags & 2) != 0 && (flags & 16) == 0) {
                    attribute(f, 6);
                    if (f.host == null) {
                        f.host = dnsMap.get(
                                Integer.valueOf(dstIp));
                    }
                    TrafficRules.Decision d = decideFor(f);
                    logEvent(dirTag(d) + " TCP",
                            flowLine(f) + reasonSuffix(d));
                    if (d.action
                            == TrafficRules.ACTION_BLOCK) {
                        f.blocked = true;
                        return false;
                    }
                } else if (!f.hostChecked
                        && len > ihl + dataOff) {
                    f.hostChecked = true;
                    int pOff = ihl + dataOff;
                    int pLen = len - pOff;
                    String host = TrafficRules.parseSni(
                            b, pOff, pLen);
                    String via = "SNI";
                    if (host == null) {
                        host = TrafficRules.parseHttpHost(
                                b, pOff, pLen);
                        via = "HTTP Host";
                    }
                    if (host != null) {
                        f.host = host;
                        dnsMap.put(Integer.valueOf(dstIp),
                                host);
                        TrafficRules.Decision d =
                                decideFor(f);
                        logEvent(dirTag(d) + " TCP",
                                flowLine(f) + " via " + via
                                        + reasonSuffix(d));
                        if (d.action
                                == TrafficRules.ACTION_BLOCK) {
                            f.blocked = true;
                            return false;
                        }
                    }
                }
                return !f.blocked;
            }
            if (proto == 17 && len >= ihl + 8) {
                int srcPort = u16(b, ihl);
                int dstPort = u16(b, ihl + 2);
                int pOff = ihl + 8;
                int pLen = len - pOff;
                Flow f = flowFor(17, srcPort, dstIp, dstPort);
                f.bytesOut += len;
                if (dstPort == 53 && pLen >= 12
                        && (b[pOff + 2] & 128) == 0) {
                    String q = TrafficRules.parseDnsQName(
                            b, pOff, pLen);
                    if (q != null) {
                        f.host = q;
                        attribute(f, 17);
                        TrafficRules.Decision d =
                                decideFor(f);
                        logEvent(dirTag(d) + " DNS",
                                appTag(f) + " query " + q
                                        + reasonSuffix(d));
                        // Blocking is done by the engine's
                        // NXDOMAIN via isBlocked(); pass the
                        // packet through either way.
                        return true;
                    }
                }
                if (!f.udpLogged) {
                    f.udpLogged = true;
                    attribute(f, 17);
                    if (f.host == null) {
                        f.host = dnsMap.get(
                                Integer.valueOf(dstIp));
                    }
                    TrafficRules.Decision d = decideFor(f);
                    logEvent(dirTag(d) + " UDP",
                            flowLine(f) + reasonSuffix(d));
                    if (d.action
                            == TrafficRules.ACTION_BLOCK) {
                        f.blocked = true;
                        return false;
                    }
                }
                return !f.blocked;
            }
            return true;
        } catch (Throwable t) {
            return true; // inspection must never break traffic
        }
    }

    private Flow flowFor(int proto, int srcPort, int dstIp,
                         int dstPort) {
        String key = proto + ":" + srcPort + ">"
                + dstIp + ":" + dstPort;
        Flow f = flows.get(key);
        if (f == null) {
            f = new Flow();
            f.key = key;
            f.proto = proto;
            f.srcPort = srcPort;
            f.dstIp = dstIp;
            f.dstPort = dstPort;
            f.firstSeen = System.currentTimeMillis();
            flows.put(key, f);
        }
        return f;
    }

    private TrafficRules.Decision decideFor(Flow f) {
        Config c = config;
        if (c == null) {
            return new TrafficRules.Decision(
                    TrafficRules.ACTION_ALLOW, "");
        }
        boolean bundled = f.host != null
                && Blocklist.isBlocked(this, f.host);
        int route = TrafficRules.routeFor(
                f.pkg, c.appRoutes, c.defaultRoute);
        f.route = route;
        return TrafficRules.decide(c.mode, f.host,
                c.allowHosts, c.blockHosts, bundled, route);
    }

    private void attribute(Flow f, int proto) {
        if (f.uid >= 0) return;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ConnectivityManager cm =
                        (ConnectivityManager) getSystemService(
                                CONNECTIVITY_SERVICE);
                if (cm != null) {
                    int uid = cm.getConnectionOwnerUid(proto,
                            new InetSocketAddress("10.0.0.2",
                                    f.srcPort),
                            new InetSocketAddress(
                                    InetAddress.getByAddress(
                                            ipBytes(f.dstIp)),
                                    f.dstPort));
                    if (uid >= 0) {
                        f.uid = uid;
                        String[] pkgs = getPackageManager()
                                .getPackagesForUid(uid);
                        if (pkgs != null && pkgs.length > 0) {
                            f.pkg = pkgs[0];
                        }
                        f.appLabel = labelForUid(uid, f.pkg);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (f.appLabel == null) {
            f.appLabel = f.pkg != null ? f.pkg : "unknown app";
        }
    }

    private String labelForUid(int uid, String pkg) {
        String cached = uidLabels.get(Integer.valueOf(uid));
        if (cached != null) return cached;
        String label = pkg;
        try {
            if (pkg != null) {
                PackageManager pm = getPackageManager();
                ApplicationInfo ai =
                        pm.getApplicationInfo(pkg, 0);
                CharSequence cs =
                        pm.getApplicationLabel(ai);
                if (cs != null) label = cs.toString();
            }
        } catch (Throwable ignored) {
        }
        if (label == null) label = "uid " + uid;
        uidLabels.put(Integer.valueOf(uid), label);
        return label;
    }

    private String appTag(Flow f) {
        return "[" + (f.appLabel == null
                ? "unknown app" : f.appLabel) + "]";
    }

    private String flowLine(Flow f) {
        return appTag(f) + " "
                + (f.host != null ? f.host + " " : "")
                + TrafficRules.ipString(f.dstIp)
                + ":" + f.dstPort
                + " route=" + TrafficRules.routeName(f.route);
    }

    private String dirTag(TrafficRules.Decision d) {
        if (d.action == TrafficRules.ACTION_BLOCK) {
            return "BLOCKED";
        }
        if (d.action == TrafficRules.ACTION_ALERT) {
            return "ALERT";
        }
        return "OUT";
    }

    private String reasonSuffix(TrafficRules.Decision d) {
        return d.reason == null || d.reason.isEmpty()
                ? "" : " — " + d.reason;
    }

    // --------------------------------------------------
    // NatEngine.Host: forwarding (direct or upstream)
    // --------------------------------------------------

    @Override
    public boolean isBlocked(String qName) {
        Config c = config;
        if (c == null || c.mode != TrafficRules.MODE_BLOCK) {
            return false;
        }
        boolean bundled = Blocklist.isBlocked(this, qName);
        TrafficRules.Decision d = TrafficRules.decide(
                c.mode, qName, c.allowHosts, c.blockHosts,
                bundled, TrafficRules.ROUTE_DIRECT);
        return d.action == TrafficRules.ACTION_BLOCK;
    }

    @Override
    public void onBlockedQuery() {
        // Already logged with reason in inspectOutbound.
    }

    @Override
    public void emit(byte[] packet) {
        try {
            if (packet != null && packet.length >= 20
                    && (packet[0] >> 4) == 4) {
                int ihl = (packet[0] & 15) * 4;
                int proto = packet[9] & 255;
                int srcIp = readIp(packet, 12);
                if ((proto == 6 || proto == 17)
                        && packet.length >= ihl + 4) {
                    int srcPort = u16(packet, ihl);
                    int dstPort = u16(packet, ihl + 2);
                    Flow f = flows.get(proto + ":" + dstPort
                            + ">" + srcIp + ":" + srcPort);
                    if (f != null) f.bytesIn += packet.length;
                }
            }
        } catch (Throwable ignored) {
        }
        synchronized (writeLock) {
            try {
                if (tunOut != null) {
                    tunOut.write(packet);
                    tunOut.flush();
                }
            } catch (IOException e) {
                Log.w(TAG, "tun write", e);
            }
        }
    }

    @Override
    public void openTcp(final TcpFlow flow, final int dstIp,
                        final int dstPort) {
        final int srcPort = reflectInt(flow, "clientPort");
        workers.execute(new Runnable() {
            @Override public void run() {
                connectTcp(flow, srcPort, dstIp, dstPort);
            }
        });
    }

    private void connectTcp(TcpFlow flow, int srcPort,
                            int dstIp, int dstPort) {
        Flow f = flows.get("6:" + srcPort + ">" + dstIp
                + ":" + dstPort);
        int route = f != null ? f.route
                : (config == null
                        ? TrafficRules.ROUTE_DIRECT
                        : config.defaultRoute);
        String host = f != null ? f.host
                : dnsMap.get(Integer.valueOf(dstIp));
        Socket socket = null;
        try {
            if (route == TrafficRules.ROUTE_VPN
                    && config != null
                    && config.upstream.usable()) {
                try {
                    socket = connectViaUpstream(
                            host, dstIp, dstPort);
                    upstreamHealth = "up: "
                            + config.upstream.describe();
                } catch (Exception e) {
                    upstreamHealth = "DOWN: "
                            + config.upstream.describe()
                            + " (" + e.getMessage() + ")";
                    logEvent("UPSTREAM", "connect failed via "
                            + config.upstream.describe()
                            + " to "
                            + TrafficRules.ipString(dstIp)
                            + ":" + dstPort + " — "
                            + e.getMessage());
                    if (TrafficRules.upstreamFailureBlocks(
                            config.failClosed, route)) {
                        throw e;
                    }
                    logEvent("UPSTREAM",
                            "fail-open: retrying direct");
                    socket = connectDirect(dstIp, dstPort);
                }
            } else {
                if (route == TrafficRules.ROUTE_VPN) {
                    String why = config == null
                            ? "no config"
                            : "upstream not usable: "
                                    + config.upstream
                                            .describe();
                    if (config != null && TrafficRules
                            .upstreamFailureBlocks(
                                    config.failClosed,
                                    route)) {
                        throw new IOException(why
                                + " (fail-closed)");
                    }
                    logEvent("UPSTREAM", why
                            + " — fail-open direct");
                }
                socket = connectDirect(dstIp, dstPort);
            }
            final Conn conn = new Conn();
            conn.socket = socket;
            conn.out = socket.getOutputStream();
            conns.put(flow, conn);
            Thread writer = new Thread(new Runnable() {
                @Override public void run() {
                    writerLoop(conn);
                }
            }, "traffic-writer");
            writer.start();
            NatEngine e = engine;
            if (e != null) {
                e.tcpConnected(flow,
                        System.currentTimeMillis());
            }
            InputStream in = socket.getInputStream();
            byte[] buf = new byte[16384];
            int n;
            while (alive && conn.open
                    && (n = in.read(buf)) > 0) {
                NatEngine eng = engine;
                if (eng == null) break;
                eng.tcpData(flow, buf, 0, n,
                        System.currentTimeMillis());
            }
        } catch (Exception e) {
            NatEngine eng = engine;
            if (eng != null && alive) {
                eng.tcpFailed(flow,
                        System.currentTimeMillis());
            }
        } finally {
            Conn conn = conns.remove(flow);
            if (conn != null) conn.open = false;
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            NatEngine eng = engine;
            if (eng != null && alive) {
                eng.tcpClosed(flow,
                        System.currentTimeMillis());
            }
        }
    }

    private Socket connectDirect(int dstIp, int dstPort)
            throws IOException {
        Socket socket = new Socket();
        if (!protect(socket)) {
            socket.close();
            throw new IOException("protect() refused");
        }
        socket.connect(new InetSocketAddress(
                InetAddress.getByAddress(ipBytes(dstIp)),
                dstPort), 15000);
        socket.setTcpNoDelay(true);
        return socket;
    }

    private Socket connectViaUpstream(String host, int dstIp,
                                      int dstPort)
            throws IOException {
        TrafficRules.Upstream up = config.upstream;
        if (up.type == TrafficRules.UPSTREAM_HTTP) {
            return httpConnect(up.host, up.port, up.user,
                    up.pass,
                    host != null ? host
                            : TrafficRules.ipString(dstIp),
                    dstPort);
        }
        String upHost = up.type
                == TrafficRules.UPSTREAM_PSIPHON
                ? "127.0.0.1" : up.host;
        int upPort = up.type == TrafficRules.UPSTREAM_PSIPHON
                ? 1080 : up.port;
        return socks5Connect(upHost, upPort, up.user, up.pass,
                host, dstIp, dstPort);
    }

    private Socket socks5Connect(String upHost, int upPort,
                                 String user, String pass,
                                 String host, int dstIp,
                                 int dstPort)
            throws IOException {
        Socket socket = new Socket();
        if (!protect(socket)) {
            socket.close();
            throw new IOException("protect() refused");
        }
        socket.connect(new InetSocketAddress(upHost, upPort),
                15000);
        socket.setSoTimeout(15000);
        OutputStream out = socket.getOutputStream();
        InputStream in = socket.getInputStream();
        boolean auth = user != null && !user.isEmpty();
        out.write(auth
                ? new byte[]{5, 2, 0, 2}
                : new byte[]{5, 1, 0});
        out.flush();
        byte[] greeting = readFully(in, 2);
        if (greeting[0] != 5) {
            socket.close();
            throw new IOException("SOCKS5 bad greeting");
        }
        if (greeting[1] == 2) {
            if (!auth) {
                socket.close();
                throw new IOException(
                        "SOCKS5 requires auth");
            }
            byte[] u = user.getBytes("UTF-8");
            byte[] p = (pass == null ? "" : pass)
                    .getBytes("UTF-8");
            out.write(1);
            out.write(u.length);
            out.write(u);
            out.write(p.length);
            out.write(p);
            out.flush();
            byte[] authReply = readFully(in, 2);
            if (authReply[1] != 0) {
                socket.close();
                throw new IOException("SOCKS5 auth failed");
            }
        } else if (greeting[1] != 0) {
            socket.close();
            throw new IOException("SOCKS5 no acceptable auth");
        }
        // CONNECT: domain form when host known (remote DNS,
        // so chained traffic keeps names), else IPv4.
        if (host != null && !host.isEmpty()) {
            byte[] h = host.getBytes("UTF-8");
            out.write(new byte[]{5, 1, 0, 3,
                    (byte) h.length});
            out.write(h);
        } else {
            out.write(new byte[]{5, 1, 0, 1});
            out.write(ipBytes(dstIp));
        }
        out.write((dstPort >> 8) & 255);
        out.write(dstPort & 255);
        out.flush();
        byte[] head = readFully(in, 4);
        if (head[1] != 0) {
            socket.close();
            throw new IOException("SOCKS5 CONNECT refused, "
                    + "reply " + (head[1] & 255));
        }
        int atyp = head[3] & 255;
        if (atyp == 1) {
            readFully(in, 4 + 2);
        } else if (atyp == 3) {
            int len = in.read();
            if (len < 0) throw new IOException("SOCKS5 EOF");
            readFully(in, len + 2);
        } else if (atyp == 4) {
            readFully(in, 16 + 2);
        } else {
            socket.close();
            throw new IOException("SOCKS5 bad address type");
        }
        socket.setSoTimeout(0);
        socket.setTcpNoDelay(true);
        return socket;
    }

    private Socket httpConnect(String upHost, int upPort,
                               String user, String pass,
                               String host, int dstPort)
            throws IOException {
        Socket socket = new Socket();
        if (!protect(socket)) {
            socket.close();
            throw new IOException("protect() refused");
        }
        socket.connect(new InetSocketAddress(upHost, upPort),
                15000);
        socket.setSoTimeout(15000);
        OutputStream out = socket.getOutputStream();
        InputStream in = socket.getInputStream();
        StringBuilder req = new StringBuilder();
        req.append("CONNECT ").append(host).append(':')
                .append(dstPort).append(" HTTP/1.1\r\n");
        req.append("Host: ").append(host).append(':')
                .append(dstPort).append("\r\n");
        if (user != null && !user.isEmpty()) {
            String creds = user + ":"
                    + (pass == null ? "" : pass);
            String b64 = android.util.Base64.encodeToString(
                    creds.getBytes("UTF-8"),
                    android.util.Base64.NO_WRAP);
            req.append("Proxy-Authorization: Basic ")
                    .append(b64).append("\r\n");
        }
        req.append("\r\n");
        out.write(req.toString().getBytes("UTF-8"));
        out.flush();
        StringBuilder resp = new StringBuilder();
        int matched = 0;
        while (matched < 4) {
            int ch = in.read();
            if (ch < 0) {
                socket.close();
                throw new IOException("HTTP proxy EOF");
            }
            resp.append((char) ch);
            if (resp.length() > 8192) {
                socket.close();
                throw new IOException("HTTP proxy reply "
                        + "too large");
            }
            if ((matched == 0 || matched == 2) && ch == '\r') {
                matched++;
            } else if ((matched == 1 || matched == 3)
                    && ch == '\n') {
                matched++;
            } else {
                matched = ch == '\r' ? 1 : 0;
            }
        }
        String firstLine = resp.toString().split("\r\n")[0];
        if (!firstLine.contains(" 200")) {
            socket.close();
            throw new IOException("HTTP CONNECT refused: "
                    + firstLine);
        }
        socket.setSoTimeout(0);
        socket.setTcpNoDelay(true);
        return socket;
    }

    private static byte[] readFully(InputStream in, int n)
            throws IOException {
        byte[] buf = new byte[n];
        int got = 0;
        while (got < n) {
            int r = in.read(buf, got, n - got);
            if (r < 0) throw new IOException("EOF");
            got += r;
        }
        return buf;
    }

    private void writerLoop(Conn conn) {
        try {
            while (conn.open) {
                byte[] data;
                synchronized (conn.queue) {
                    while (conn.queue.isEmpty() && conn.open) {
                        conn.queue.wait(1000L);
                    }
                    data = conn.queue.poll();
                }
                if (data != null && conn.out != null) {
                    conn.out.write(data);
                    conn.out.flush();
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void writeRemote(TcpFlow flow, byte[] data) {
        Conn conn = conns.get(flow);
        if (conn == null || data == null) return;
        byte[] copy = new byte[data.length];
        System.arraycopy(data, 0, copy, 0, data.length);
        synchronized (conn.queue) {
            conn.queue.add(copy);
            conn.queue.notifyAll();
        }
    }

    @Override
    public void closeRemote(TcpFlow flow, boolean halfClose) {
        Conn conn = conns.get(flow);
        if (conn == null) return;
        try {
            if (halfClose && conn.socket != null) {
                conn.socket.shutdownOutput();
            } else {
                conn.open = false;
                synchronized (conn.queue) {
                    conn.queue.notifyAll();
                }
                if (conn.socket != null) conn.socket.close();
                conns.remove(flow);
            }
        } catch (IOException ignored) {
        }
    }

    // --------------------------------------------------
    // UDP forwarding (direct, or SOCKS5 UDP ASSOCIATE)
    // --------------------------------------------------

    private void openUdpSocket() {
        try {
            udpSocket = new DatagramSocket();
            protect(udpSocket);
            Thread receiver = new Thread(new Runnable() {
                @Override public void run() { udpLoop(); }
            }, "traffic-udp");
            receiver.start();
        } catch (Exception e) {
            Log.w(TAG, "udp socket", e);
        }
    }

    private void udpLoop() {
        byte[] buf = new byte[65535];
        while (alive && udpSocket != null
                && !udpSocket.isClosed()) {
            try {
                DatagramPacket packet =
                        new DatagramPacket(buf, buf.length);
                udpSocket.receive(packet);
                byte[] data = new byte[packet.getLength()];
                System.arraycopy(buf, 0, data, 0,
                        packet.getLength());
                InetAddress from = packet.getAddress();
                int fromPort = packet.getPort();
                // SOCKS5 UDP relay encapsulation?
                if (udpRelayAddr != null
                        && from.equals(udpRelayAddr
                                .getAddress())
                        && fromPort == udpRelayAddr.getPort()
                        && data.length > 10
                        && data[0] == 0 && data[1] == 0
                        && data[2] == 0) {
                    int atyp = data[3] & 255;
                    int off = 4;
                    int srcIp = 0;
                    if (atyp == 1 && data.length >= 10) {
                        srcIp = readIp(data, 4);
                        off = 8;
                    } else if (atyp == 3
                            && data.length > 5) {
                        int hlen = data[4] & 255;
                        off = 5 + hlen;
                    } else if (atyp == 4) {
                        off = 20;
                    }
                    if (off + 2 <= data.length) {
                        int srcPort = u16(data, off);
                        off += 2;
                        byte[] payload = new byte[
                                data.length - off];
                        System.arraycopy(data, off, payload,
                                0, payload.length);
                        onUdpInbound(srcIp, srcPort, payload);
                    }
                    continue;
                }
                int srcIp = ipToInt(from);
                onUdpInbound(srcIp, fromPort, data);
            } catch (Exception e) {
                if (alive) {
                    Log.w(TAG, "udp receive", e);
                }
                return;
            }
        }
    }

    private void onUdpInbound(int srcIp, int srcPort,
                              byte[] payload) {
        if (srcPort == 53) {
            String q = TrafficRules.parseDnsQName(
                    payload, 0, payload.length);
            List<Integer> answers =
                    TrafficRules.parseDnsAnswersA(
                            payload, 0, payload.length);
            if (q != null) {
                StringBuilder sb = new StringBuilder();
                for (Integer ip : answers) {
                    dnsMap.put(ip, q);
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(TrafficRules.ipString(
                            ip.intValue()));
                }
                logEvent("IN DNS", q + " -> "
                        + (sb.length() == 0
                                ? "(no A answer)"
                                : sb.toString()));
            }
            // Engine expects replies as if from virtual DNS.
            NatEngine e = engine;
            if (e != null) {
                e.onUdpReply(NatEngine.VIRTUAL_DNS_IP, 53,
                        payload, System.currentTimeMillis());
            }
            return;
        }
        NatEngine e = engine;
        if (e != null) {
            e.onUdpReply(srcIp, srcPort, payload,
                    System.currentTimeMillis());
        }
    }

    @Override
    public void sendUdp(int dstIp, int dstPort,
                        byte[] payload) {
        try {
            Config c = config;
            int route = c == null
                    ? TrafficRules.ROUTE_DIRECT
                    : c.defaultRoute;
            boolean isDns = dstPort == 53;
            int realDst = dstIp;
            if (dstIp == NatEngine.VIRTUAL_DNS_IP) {
                realDst = TrafficRules.parseIp(
                        upstreamDns());
                if (realDst == 0) {
                    realDst = TrafficRules.parseIp("1.1.1.1");
                }
            }
            if (route == TrafficRules.ROUTE_VPN
                    && c != null && c.upstream.usable()
                    && c.upstream.type
                            != TrafficRules.UPSTREAM_HTTP) {
                try {
                    sendUdpViaSocks(realDst, dstPort, payload);
                    return;
                } catch (Exception e) {
                    upstreamHealth = "DOWN (UDP): "
                            + c.upstream.describe()
                            + " (" + e.getMessage() + ")";
                    if (TrafficRules.upstreamFailureBlocks(
                            c.failClosed, route)) {
                        logEvent("BLOCKED UDP",
                                "upstream down, fail-closed: "
                                        + TrafficRules
                                                .ipString(
                                                        realDst)
                                        + ":" + dstPort);
                        return;
                    }
                    logEvent("UPSTREAM",
                            "UDP fail-open direct");
                }
            } else if (route == TrafficRules.ROUTE_VPN
                    && c != null
                    && c.upstream.type
                            == TrafficRules.UPSTREAM_HTTP) {
                if (TrafficRules.upstreamFailureBlocks(
                        c.failClosed, route)) {
                    logEvent("BLOCKED UDP",
                            "HTTP proxy cannot carry UDP, "
                                    + "fail-closed");
                    return;
                }
                logEvent("UPSTREAM",
                        "HTTP proxy cannot carry UDP; "
                                + "fail-open direct");
            }
            if (udpSocket != null) {
                udpSocket.send(new DatagramPacket(payload,
                        payload.length,
                        InetAddress.getByAddress(
                                ipBytes(realDst)),
                        dstPort));
            }
            if (isDns) {
                // query already logged in inspectOutbound
            }
        } catch (Exception e) {
            Log.w(TAG, "sendUdp", e);
        }
    }

    private synchronized void sendUdpViaSocks(int dstIp,
                                              int dstPort,
                                              byte[] payload)
            throws IOException {
        if (udpRelayAddr == null) {
            establishUdpAssociate();
        }
        byte[] packet = new byte[10 + payload.length];
        packet[0] = 0;
        packet[1] = 0;
        packet[2] = 0; // FRAG: no fragmentation
        packet[3] = 1; // IPv4
        System.arraycopy(ipBytes(dstIp), 0, packet, 4, 4);
        packet[8] = (byte) (dstPort >> 8);
        packet[9] = (byte) dstPort;
        System.arraycopy(payload, 0, packet, 10,
                payload.length);
        udpSocket.send(new DatagramPacket(packet,
                packet.length, udpRelayAddr));
    }

    private void establishUdpAssociate() throws IOException {
        TrafficRules.Upstream up = config.upstream;
        String upHost = up.type
                == TrafficRules.UPSTREAM_PSIPHON
                ? "127.0.0.1" : up.host;
        int upPort = up.type == TrafficRules.UPSTREAM_PSIPHON
                ? 1080 : up.port;
        Socket control = new Socket();
        if (!protect(control)) {
            control.close();
            throw new IOException("protect() refused");
        }
        control.connect(new InetSocketAddress(upHost, upPort),
                15000);
        control.setSoTimeout(15000);
        OutputStream out = control.getOutputStream();
        InputStream in = control.getInputStream();
        boolean auth = up.user != null && !up.user.isEmpty();
        out.write(auth ? new byte[]{5, 2, 0, 2}
                : new byte[]{5, 1, 0});
        out.flush();
        byte[] greeting = readFully(in, 2);
        if (greeting[1] == 2) {
            if (!auth) {
                control.close();
                throw new IOException("SOCKS5 requires auth");
            }
            byte[] u = up.user.getBytes("UTF-8");
            byte[] p = (up.pass == null ? "" : up.pass)
                    .getBytes("UTF-8");
            out.write(1);
            out.write(u.length);
            out.write(u);
            out.write(p.length);
            out.write(p);
            out.flush();
            if (readFully(in, 2)[1] != 0) {
                control.close();
                throw new IOException("SOCKS5 auth failed");
            }
        }
        // UDP ASSOCIATE, client address 0.0.0.0:0
        out.write(new byte[]{5, 3, 0, 1, 0, 0, 0, 0, 0, 0});
        out.flush();
        byte[] head = readFully(in, 4);
        if (head[1] != 0) {
            control.close();
            throw new IOException("SOCKS5 UDP ASSOCIATE "
                    + "refused, reply " + (head[1] & 255));
        }
        int atyp = head[3] & 255;
        InetAddress relayHost;
        if (atyp == 1) {
            relayHost = InetAddress.getByAddress(
                    readFully(in, 4));
        } else if (atyp == 3) {
            int len = in.read();
            relayHost = InetAddress.getByName(new String(
                    readFully(in, len), "UTF-8"));
        } else {
            control.close();
            throw new IOException(
                    "SOCKS5 UDP bad address type");
        }
        byte[] portBytes = readFully(in, 2);
        int relayPort = ((portBytes[0] & 255) << 8)
                | (portBytes[1] & 255);
        if (relayHost.isAnyLocalAddress()) {
            relayHost = InetAddress.getByName(upHost);
        }
        udpAssocControl = control;
        udpRelayAddr = new InetSocketAddress(relayHost,
                relayPort);
        logEvent("UPSTREAM", "SOCKS5 UDP relay at "
                + relayHost.getHostAddress() + ":"
                + relayPort);
    }

    private String upstreamDns() {
        try {
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            Method m = profile.getMethod("upstreamDns",
                    Context.class);
            Object v = m.invoke(null, this);
            if (v instanceof String
                    && !((String) v).isEmpty()) {
                return (String) v;
            }
        } catch (Throwable ignored) {
        }
        return "1.1.1.1";
    }

    // --------------------------------------------------
    // Upstream health
    // --------------------------------------------------

    private void healthLoop() {
        while (alive) {
            try {
                Config c = config;
                if (c != null && c.upstream.usable()
                        && c.upstream.type
                                != TrafficRules
                                        .UPSTREAM_CONFIG_ONLY) {
                    String host = c.upstream.type
                            == TrafficRules.UPSTREAM_PSIPHON
                            ? "127.0.0.1" : c.upstream.host;
                    int port = c.upstream.type
                            == TrafficRules.UPSTREAM_PSIPHON
                            ? 1080 : c.upstream.port;
                    Socket probe = new Socket();
                    try {
                        protect(probe);
                        probe.connect(new InetSocketAddress(
                                host, port), 5000);
                        upstreamHealth = "up: "
                                + c.upstream.describe();
                    } catch (Exception e) {
                        upstreamHealth = "DOWN: "
                                + c.upstream.describe()
                                + " (" + e.getMessage() + ")";
                    } finally {
                        try {
                            probe.close();
                        } catch (IOException ignored) {
                        }
                    }
                } else if (c != null) {
                    upstreamHealth = c.upstream.type
                            == TrafficRules.UPSTREAM_NONE
                            ? "n/a (direct)"
                            : "not usable: "
                                    + c.upstream.describe();
                }
                Thread.sleep(30000L);
            } catch (InterruptedException e) {
                return;
            } catch (Throwable ignored) {
            }
        }
    }

    // --------------------------------------------------
    // Events / journal
    // --------------------------------------------------

    private void logEvent(String tag, String message) {
        String time = new SimpleDateFormat("HH:mm:ss",
                Locale.US).format(new Date());
        String line = time + " " + tag + " " + message;
        synchronized (EVENTS) {
            EVENTS.addLast(line);
            while (EVENTS.size() > MAX_EVENTS) {
                EVENTS.removeFirst();
            }
        }
        try {
            File dir = new File(getFilesDir(),
                    "traffic-monitor");
            if (!dir.exists()) dir.mkdirs();
            File journal = new File(dir, "journal.log");
            if (journal.length() > 2L * 1024L * 1024L) {
                // simple rotation: keep newest half by
                // truncating (history is a convenience,
                // live feed is primary)
                new FileOutputStream(journal).close();
            }
            FileOutputStream out = new FileOutputStream(
                    journal, true);
            out.write((line + "\n").getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Shutdown
    // --------------------------------------------------

    private void shutdown(String why) {
        boolean wasAlive = alive;
        alive = false;
        running = false;
        if (wasAlive) {
            logEvent("SYSTEM", "monitor stopped: " + why);
        }
        statusLine = "Stopped (" + why + ").";
        try {
            if (engine != null) {
                engine.shutdown(System.currentTimeMillis());
            }
        } catch (Throwable ignored) {
        }
        engine = null;
        for (Conn conn : conns.values()) {
            conn.open = false;
            try {
                if (conn.socket != null) conn.socket.close();
            } catch (IOException ignored) {
            }
        }
        conns.clear();
        if (udpSocket != null) {
            udpSocket.close();
            udpSocket = null;
        }
        if (udpAssocControl != null) {
            try {
                udpAssocControl.close();
            } catch (IOException ignored) {
            }
            udpAssocControl = null;
        }
        udpRelayAddr = null;
        if (workers != null) {
            workers.shutdownNow();
            workers = null;
        }
        try {
            if (tun != null) tun.close();
        } catch (IOException ignored) {
        }
        tun = null;
        tunOut = null;
        try {
            stopForeground(true);
        } catch (Throwable ignored) {
        }
        stopSelf();
    }

    @Override
    public void onRevoke() {
        shutdown("VPN revoked by system/user");
        super.onRevoke();
    }

    @Override
    public void onDestroy() {
        if (alive) shutdown("destroyed");
        super.onDestroy();
    }

    // --------------------------------------------------
    // Helpers
    // --------------------------------------------------

    private static int u16(byte[] b, int p) {
        return ((b[p] & 255) << 8) | (b[p + 1] & 255);
    }

    private static int readIp(byte[] b, int p) {
        return ((b[p] & 255) << 24) | ((b[p + 1] & 255) << 16)
                | ((b[p + 2] & 255) << 8) | (b[p + 3] & 255);
    }

    private static byte[] ipBytes(int ip) {
        return new byte[]{(byte) (ip >> 24),
                (byte) (ip >> 16), (byte) (ip >> 8),
                (byte) ip};
    }

    private static int ipToInt(InetAddress addr) {
        byte[] b = addr.getAddress();
        if (b.length != 4) return 0;
        return readIp(b, 0);
    }

    private static int reflectInt(Object obj, String field) {
        try {
            Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            return f.getInt(obj);
        } catch (Throwable t) {
            return 0;
        }
    }
}
