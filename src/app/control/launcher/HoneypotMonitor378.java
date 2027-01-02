package app.control.launcher;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.TrafficStats;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 3.378 honeypot monitor (Tim, defensive only).
 * Inbound: decoy listeners answer probes with
 * SPOOFED fake device/hardware/camera/wifi/
 * account data, log + alert, then close. No
 * forwarding, no remote access, no exploit.
 * Outbound/background: periodic snapshot of
 * per-app traffic totals (TrafficStats) and
 * running processes/services visible to Control;
 * changes logged. Honest ceilings: Android
 * sandbox -- other apps' traffic content and
 * destinations are not visible without being
 * the active VPN (single slot, user-granted);
 * process list is limited without usage-access;
 * inbound only reaches ports Control binds and
 * carrier NAT may block unsolicited inbound.
 */
public final class HoneypotMonitor378 {

    private HoneypotMonitor378() {
    }

    static final String MARKER =
            "honeypot-monitor-3.378";
    private static volatile boolean started;
    private static final Map<Integer, Long>
            lastRx = new HashMap<>();
    private static final Map<Integer, Long>
            lastTx = new HashMap<>();

    static String spoofJson(String canary) {
        return "{\"device\":{\"model\":\"DecoyPhone X1\","
                + "\"manufacturer\":\"Decoy\","
                + "\"android\":\"14\",\"serial\":\"DECOY0001\"},"
                + "\"hardware\":{\"cpu\":\"decoy-8core\","
                + "\"ram_mb\":8192,\"storage_gb\":128},"
                + "\"cameras\":[{\"id\":\"0\",\"facing\":\"back\","
                + "\"mp\":50},{\"id\":\"1\",\"facing\":\"front\","
                + "\"mp\":16}],"
                + "\"wifi\":[{\"ssid\":\"DecoyNet\","
                + "\"bssid\":\"02:00:00:00:00:01\"},"
                + "{\"ssid\":\"GuestDecoy\","
                + "\"bssid\":\"02:00:00:00:00:02\"}],"
                + "\"accounts\":[{\"type\":\"decoy\","
                + "\"name\":\"decoy@example.invalid\"}],"
                + "\"canary\":\"" + canary + "\"}\n";
    }

    public static synchronized void start(
            final Context ctx) {
        if (started) return;
        started = true;
        final Context app =
                ctx.getApplicationContext();
        Thread t = new Thread(() -> {
            serve(app, 2323, false);
        }, "honeypot-banner");
        t.setDaemon(true);
        t.start();
        Thread t2 = new Thread(() -> {
            serve(app, 18080, true);
        }, "honeypot-http");
        t2.setDaemon(true);
        t2.start();
        Thread t3 = new Thread(() -> {
            while (true) {
                try {
                    snapshot(app);
                    Thread.sleep(60000);
                } catch (Throwable ignored) {
                }
            }
        }, "honeypot-monitor");
        t3.setDaemon(true);
        t3.start();
    }

    private static void serve(Context ctx,
            int port, boolean http) {
        ServerSocket ss = null;
        try {
            ss = new ServerSocket(port);
            while (true) {
                Socket s = ss.accept();
                try {
                    String from = String.valueOf(
                            s.getRemoteSocketAddress());
                    Honeypot378.alert(ctx,
                            "Honeypot probe on port "
                                    + port + " from "
                                    + from);
                    s.setSoTimeout(3000);
                    try {
                        InputStream in =
                                s.getInputStream();
                        byte[] buf = new byte[1024];
                        in.read(buf);
                    } catch (Throwable ignored) {
                    }
                    String body = spoofJson(
                            Honeypot378.canary(ctx));
                    OutputStream out =
                            s.getOutputStream();
                    String resp = http
                            ? "HTTP/1.1 200 OK\r\n"
                                    + "Content-Type: "
                                    + "application/json\r\n"
                                    + "Content-Length: "
                                    + body.length()
                                    + "\r\n\r\n" + body
                            : "DecoyPhone X1 ready\r\n"
                                    + body;
                    out.write(resp.getBytes("UTF-8"));
                    out.flush();
                } catch (Throwable ignored) {
                } finally {
                    try {
                        s.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable t) {
            try {
                OwnLog.log(ctx, "Honeypot",
                        "decoy port " + port
                                + " unavailable: "
                                + t.getMessage());
            } catch (Throwable ignored) {
            }
        } finally {
            try {
                if (ss != null) ss.close();
            } catch (Throwable ignored) {
            }
        }
    }

    /** Outbound + background snapshot. */
    static void snapshot(Context ctx) {
        try {
            PackageManager pm =
                    ctx.getPackageManager();
            List<ApplicationInfo> apps = pm
                    .getInstalledApplications(0);
            StringBuilder sb = new StringBuilder();
            for (ApplicationInfo ai : apps) {
                long rx = TrafficStats
                        .getUidRxBytes(ai.uid);
                long tx = TrafficStats
                        .getUidTxBytes(ai.uid);
                if (rx < 0 || tx < 0) continue;
                Long prx = lastRx.get(ai.uid);
                Long ptx = lastTx.get(ai.uid);
                lastRx.put(ai.uid, rx);
                lastTx.put(ai.uid, tx);
                if (prx == null) continue;
                long drx = rx - prx;
                long dtx = tx - ptx;
                if (drx > 1048576 || dtx > 1048576) {
                    sb.append(ai.packageName)
                            .append(" rx+")
                            .append(drx / 1024)
                            .append("KB tx+")
                            .append(dtx / 1024)
                            .append("KB; ");
                }
            }
            ActivityManager am = (ActivityManager)
                    ctx.getSystemService(
                            Context.ACTIVITY_SERVICE);
            int procs = 0;
            if (am != null) {
                List<ActivityManager
                        .RunningAppProcessInfo> ps =
                        am.getRunningAppProcesses();
                if (ps != null) procs = ps.size();
            }
            if (sb.length() > 0) {
                OwnLog.log(ctx, "Honeypot",
                        "outbound/background: "
                                + sb + "procs="
                                + procs);
            }
        } catch (Throwable ignored) {
        }
    }

    public static boolean running392() {
        return started;
    }

    public static void snapshotNow392(
            final Context ctx) {
        final Context app =
                ctx.getApplicationContext();
        Thread t = new Thread(() -> snapshot(app),
                "honeypot-snapshot-392");
        t.setDaemon(true);
        t.start();
    }

    public static String statusText(Context ctx) {
        return MARKER + "\nDecoy ports 2323/18080 "
                + "answer probes with spoofed fake "
                + "device/hardware/camera/wifi/"
                + "account data; probes logged + "
                + "alerted. Outbound/background "
                + "snapshot every 60s (per-app "
                + "traffic totals, visible "
                + "processes).\nCeilings: Android "
                + "sandbox hides other apps' "
                + "traffic content/destinations "
                + "unless Control is the active "
                + "VPN (one slot, your grant); "
                + "process list limited without "
                + "usage access; inbound only on "
                + "ports Control binds, carrier "
                + "NAT may block it. No "
                + "forwarding/remote access.";
    }
}
