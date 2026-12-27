/* M1 provenance: exact-patch-java. Verbatim from patches/src/BridgeTcpFallback.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Bridge TCP fallback port (3.266, Tim: "the
 * bridge keeps shutting down. It should be
 * setting up another port with adb tcp").
 *
 * Reality: adbd listens on ONE tcp port at a
 * time; `adb tcpip <port>` switches it, it does
 * not add a second listener. And the existing
 * ensureTcpip5555 runs once per process
 * (tcpipDone), so if adbd drops the 5555
 * listener later nothing re-sets it until the
 * app process restarts.
 *
 * This adds a periodic, throttled re-ensure with
 * a second fixed port:
 * 1. Probe localhost:5555. Answering -> done.
 * 2. Probe localhost:5556. Answering -> store it
 *    as the connect endpoint and kick the
 *    watchdog (bridge restarts through it).
 * 3. Neither answering but a stored wireless-
 *    debugging endpoint exists -> NativeAdb.tcpip
 *    that endpoint to 5556 ("another port"),
 *    probe 5556, store it, kick watchdog.
 * 4. Reset AdbStarter.tcpipDone so the original
 *    ensureTcpip5555 can run again instead of
 *    being once-per-process.
 * Only when deep_view_on; never throws.
 */
public final class BridgeTcpFallback {

    public static final int PRIMARY_PORT = 5555;
    public static final int FALLBACK_PORT = 5556;
    static final long THROTTLE_MS = 45000L;

    private static volatile long lastRunMs;
    private static volatile boolean running;

    private BridgeTcpFallback() {}

    public static String marker() {
        return "bridge-tcp-fallback-3.266";
    }

    /** Pure: is a re-ensure due? */
    public static boolean due(long lastMs,
                              long nowMs) {
        return lastMs <= 0L
                || nowMs - lastMs >= THROTTLE_MS;
    }

    /** Pure: which port to use given probes.
     *  0 = need tcpip switch / nothing. */
    public static int choosePort(
            boolean primaryOpen,
            boolean fallbackOpen) {
        if (primaryOpen) return PRIMARY_PORT;
        if (fallbackOpen) return FALLBACK_PORT;
        return 0;
    }

    /** Pure: setprop command Tim asked to try.
     *  Note: bridge tcpip5555 + keepalive script
     *  already setprop 5555 (keepalive every 30s,
     *  no adbd restart); this sets the fallback
     *  port before the tcpip switch so adbd
     *  comes back on 5556 if it restarts. */
    public static String setpropCommand(
            int port) {
        return "setprop service.adb.tcp.port "
                + port
                + "; getprop service.adb.tcp.port";
    }

    /** Pure: stored endpoint usable as the
     *  wireless source for a tcpip switch? */
    public static boolean usableSource(
            String host, int port) {
        return host != null && !host.isEmpty()
                && port > 0
                && port != PRIMARY_PORT
                && port != FALLBACK_PORT;
    }

    private static boolean probe(int port) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(
                    "127.0.0.1", port), 800);
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            try { s.close(); } catch (Throwable i) {}
        }
    }

    private static void log(Context c, String msg) {
        try {
            Class<?> k = Class.forName(
                    "app.control.launcher.OwnLog");
            k.getMethod("log", Context.class,
                    String.class, String.class)
                    .invoke(null, c, "ADB bridge",
                            msg);
        } catch (Throwable ignored) {
        }
        try {
            StartupGuard.breadcrumb(c,
                    marker() + " " + msg);
        } catch (Throwable ignored) {
        }
    }

    private static void kickWatchdog(Context c) {
        try {
            Class.forName("app.control.launcher"
                    + ".BridgeWatchdogService")
                    .getMethod("kick", Context.class)
                    .invoke(null, c);
        } catch (Throwable ignored) {
        }
    }

    /** Allow ensureTcpip5555 to run again. */
    static void resetTcpipDone() {
        try {
            Class<?> k = Class.forName(
                    "app.control.launcher"
                            + ".AdbStarter");
            Field f = k.getDeclaredField(
                    "tcpipDone");
            f.setAccessible(true);
            f.setBoolean(null, false);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Tim correction: start TCP as soon as a
     * wireless-debug connection is gained, not
     * on the next watchdog cycle. Called from
     * AdbStarter.finishBridgeStart (bridge just
     * answered over the wireless connection):
     * clear the once-per-process tcpipDone gate,
     * run ensureTcpip5555 immediately, and run
     * the fallback-port ensure unthrottled.
     */
    public static void onWirelessConnected(
            Context context) {
        if (context == null) return;
        try {
            resetTcpipDone();
            Class<?> k = Class.forName(
                    "app.control.launcher"
                            + ".AdbStarter");
            Method m = k.getDeclaredMethod(
                    "ensureTcpip5555",
                    Context.class);
            m.setAccessible(true);
            m.invoke(null, context);
            log(context.getApplicationContext(),
                    "wireless-debug connection "
                            + "gained; starting adb "
                            + "tcp immediately "
                            + "(5555, fallback "
                            + FALLBACK_PORT + ")");
        } catch (Throwable ignored) {
        }
        synchronized (BridgeTcpFallback.class) {
            lastRunMs = 0L;
        }
        ensureAsync(context);
    }

    public static void ensureAsync(
            final Context context) {
        if (context == null) return;
        long now = System.currentTimeMillis();
        synchronized (BridgeTcpFallback.class) {
            if (running || !due(lastRunMs, now)) {
                return;
            }
            running = true;
            lastRunMs = now;
        }
        final Context app =
                context.getApplicationContext();
        new Thread(() -> {
            try {
                run(app);
            } catch (Throwable ignored) {
            } finally {
                running = false;
            }
        }, "bridge-tcp-fallback").start();
    }

    private static void run(Context app) {
        SharedPreferences p =
                app.getSharedPreferences(
                        "control_prefs",
                        Context.MODE_PRIVATE);
        if (!p.getBoolean("deep_view_on", false)) {
            return;
        }
        int port = choosePort(probe(PRIMARY_PORT),
                probe(FALLBACK_PORT));
        if (port == PRIMARY_PORT) return;
        if (port == FALLBACK_PORT) {
            storeAndKick(app, p,
                    "5555 dead, fallback port "
                            + FALLBACK_PORT
                            + " answering; bridge "
                            + "restarts through it");
            return;
        }
        // Neither fixed port answering.
        resetTcpipDone();
        String host = p.getString(
                "adb_connect_host", "");
        int srcPort = p.getInt(
                "adb_connect_port", 0);
        if (!usableSource(host, srcPort)) {
            log(app, "5555 and " + FALLBACK_PORT
                    + " both dead and no stored "
                    + "wireless endpoint to switch "
                    + "from; watchdog/mDNS restart "
                    + "is the road back");
            return;
        }
        // Tim: try setprop service.adb.tcp.port
        // first (via the wireless shell), then
        // the tcpip switch that restarts adbd.
        try {
            Class<?> na0 = Class.forName(
                    "app.control.launcher"
                            + ".NativeAdb");
            Method shell = na0.getDeclaredMethod(
                    "shell", Context.class,
                    InetAddress.class, int.class,
                    String.class, int.class);
            shell.setAccessible(true);
            Object res = shell.invoke(null, app,
                    InetAddress.getByName(host),
                    srcPort,
                    setpropCommand(FALLBACK_PORT),
                    15000);
            String out = res == null ? ""
                    : String.valueOf(res.getClass()
                            .getField("output")
                            .get(res));
            log(app, "setprop service.adb.tcp"
                    + ".port " + FALLBACK_PORT
                    + " -> getprop: "
                    + out.trim());
        } catch (Throwable t) {
            log(app, "setprop service.adb.tcp"
                    + ".port failed: " + t);
        }
        try {
            Class<?> na = Class.forName(
                    "app.control.launcher"
                            + ".NativeAdb");
            Method tcpip = na.getDeclaredMethod(
                    "tcpip", Context.class,
                    InetAddress.class, int.class,
                    int.class);
            tcpip.setAccessible(true);
            tcpip.invoke(null, app,
                    InetAddress.getByName(host),
                    srcPort, FALLBACK_PORT);
        } catch (Throwable t) {
            log(app, "adb tcpip " + FALLBACK_PORT
                    + " via " + host + ":"
                    + srcPort + " failed: " + t);
            return;
        }
        for (int i = 0; i < 10; i++) {
            if (probe(FALLBACK_PORT)) {
                storeAndKick(app, p,
                        "adb tcpip set another "
                                + "port "
                                + FALLBACK_PORT
                                + " via " + host
                                + ":" + srcPort
                                + "; bridge restarts "
                                + "through it");
                return;
            }
            try { Thread.sleep(700L); }
            catch (Throwable ignored) {}
        }
        log(app, "adb tcpip " + FALLBACK_PORT
                + " issued via " + host + ":"
                + srcPort + " but the port is "
                + "not answering yet (accept the "
                + "debugging prompt if shown)");
    }

    private static void storeAndKick(
            Context app, SharedPreferences p,
            String msg) {
        p.edit()
                .putString("adb_connect_host",
                        "127.0.0.1")
                .putInt("adb_connect_port",
                        FALLBACK_PORT)
                .apply();
        log(app, msg);
        kickWatchdog(app);
    }
}
