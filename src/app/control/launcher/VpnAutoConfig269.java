/* M1 provenance: exact-patch-java. Verbatim from patches/src/VpnAutoConfig269.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 3.269 (Tim): "Can we auto configure the vpn"
 *
 * One tap (and once automatically on first monitor-screen
 * open) configures everything Control's VPN needs, no
 * manual fields:
 *  1. Detect installed VPN apps (VpnService providers).
 *  2. Probe known local proxy ports on 127.0.0.1 and
 *     verify SOCKS5 with a real greeting handshake, so a
 *     live Psiphon/Orbot/etc endpoint is found, not
 *     guessed.
 *  3. Pick the plan: live known preset first, then
 *     installed known preset, then any live SOCKS5 port,
 *     else direct monitor (no upstream).
 *  4. Apply: upstream type/host/port, upstream app
 *     excluded from TUN, default route via upstream,
 *     fail-closed on, always-on auto-add (3.268 roads).
 *  5. Caller then starts the VPN (consent prompt is the
 *     one thing Android will not let an app skip).
 *
 * Ceilings: one VpnService rule (other VPN chains via
 * its local proxy, cannot hold its own TUN beside
 * Control); a VPN app with no local proxy endpoint and
 * nothing live on a known port cannot be chained, so
 * auto-config falls back to direct monitor and says so.
 */
public final class VpnAutoConfig269 {

    public static final String MARKER =
            "vpn-auto-config-3.269";

    private VpnAutoConfig269() {
    }

    // ---- pure logic (harness) ----

    /** Known local-proxy presets: {upstreamType, port}. */
    public static int[] presetFor(String pkg) {
        if (pkg == null) return null;
        String p = pkg.toLowerCase();
        if (p.contains("psiphon")) {
            return new int[]{
                    TrafficRules.UPSTREAM_PSIPHON, 1080};
        }
        if (p.contains("orbot")
                || p.contains("torproject")) {
            return new int[]{
                    TrafficRules.UPSTREAM_SOCKS5, 9050};
        }
        if (p.contains("shadowsocks")) {
            return new int[]{
                    TrafficRules.UPSTREAM_SOCKS5, 1080};
        }
        if (p.contains("v2ray") || p.contains("nekobox")
                || p.contains("singbox")
                || p.contains("sing-box")) {
            return new int[]{
                    TrafficRules.UPSTREAM_SOCKS5, 10808};
        }
        if (p.contains("clash")) {
            return new int[]{
                    TrafficRules.UPSTREAM_SOCKS5, 7890};
        }
        return null;
    }

    /** Ports worth probing for a live SOCKS5 endpoint. */
    public static int[] candidatePorts() {
        return new int[]{1080, 9050, 7890, 10808,
                10809, 20170, 2080, 9150};
    }

    public static final class Plan {
        public String pkg;        // upstream app or null
        public String label;
        public int upstreamType =
                TrafficRules.UPSTREAM_NONE;
        public String host = "";
        public int port;
        public boolean live;      // endpoint verified
        public String summary = "";
    }

    /**
     * Choose the configuration. pkgs/labels are detected
     * VPN apps; livePorts are SOCKS5-verified ports.
     */
    public static Plan choosePlan(List<String[]> apps,
                                  Set<Integer> livePorts) {
        if (apps == null) apps = new ArrayList<>();
        if (livePorts == null) livePorts = new HashSet<>();
        // 1. Installed known preset, endpoint live.
        for (String[] app : apps) {
            int[] preset = presetFor(app[0]);
            if (preset != null
                    && livePorts.contains(preset[1])) {
                return plan(app, preset, true,
                        "live endpoint verified");
            }
        }
        // 2. Installed known preset, not live yet (app
        //    needs starting in proxy mode).
        for (String[] app : apps) {
            int[] preset = presetFor(app[0]);
            if (preset != null) {
                return plan(app, preset, false,
                        "proxy-first: Control VPN "
                        + "stays off until the proxy "
                        + "answers, so it does not "
                        + "detect another VPN");
            }
        }
        // 3. Any live SOCKS5 port, unknown owner.
        for (int port : candidatePorts()) {
            if (livePorts.contains(port)) {
                Plan p = new Plan();
                p.upstreamType =
                        TrafficRules.UPSTREAM_SOCKS5;
                p.host = "127.0.0.1";
                p.port = port;
                p.live = true;
                if (!apps.isEmpty()) {
                    p.pkg = apps.get(0)[0];
                    p.label = apps.get(0)[1];
                }
                p.summary = "Live SOCKS5 endpoint on "
                        + "127.0.0.1:" + port
                        + " — chaining through it, "
                        + "fail-closed.";
                return p;
            }
        }
        // 4. Nothing chainable: direct monitor.
        Plan p = new Plan();
        p.summary = apps.isEmpty()
                ? "No other VPN app found — Control "
                        + "VPN configured direct "
                        + "(monitor/block, no upstream)."
                : "Other VPN app(s) found but none "
                        + "offers a known local proxy "
                        + "and no live SOCKS5 endpoint — "
                        + "Control VPN configured "
                        + "direct. Start the other VPN "
                        + "in proxy mode and auto-"
                        + "configure again.";
        return p;
    }

    private static Plan plan(String[] app, int[] preset,
                             boolean live, String note) {
        Plan p = new Plan();
        p.pkg = app[0];
        p.label = app[1];
        p.upstreamType = preset[0];
        p.host = "127.0.0.1";
        p.port = preset[1];
        p.live = live;
        p.summary = "Auto-configured through " + app[1]
                + " (" + p.host + ":" + p.port + ", "
                + note + "), route via upstream, "
                + "fail-closed, always-on requested.";
        return p;
    }

    /** SOCKS5 greeting reply check (pure). */
    public static boolean isSocks5Reply(byte[] b, int n) {
        return b != null && n >= 2
                && (b[0] & 0xff) == 5
                && (b[1] & 0xff) != 0xff;
    }

    // ---- device work ----

    /** Probe candidate ports; SOCKS5-verify each open one. */
    public static Set<Integer> probeLivePorts() {
        Set<Integer> live = new HashSet<>();
        for (int port : candidatePorts()) {
            Socket s = new Socket();
            try {
                s.connect(new InetSocketAddress(
                        "127.0.0.1", port), 300);
                s.setSoTimeout(400);
                OutputStream out = s.getOutputStream();
                out.write(new byte[]{5, 1, 0});
                out.flush();
                InputStream in = s.getInputStream();
                byte[] buf = new byte[2];
                int n = 0;
                while (n < 2) {
                    int r = in.read(buf, n, 2 - n);
                    if (r < 0) break;
                    n += r;
                }
                if (isSocks5Reply(buf, n)) {
                    live.add(port);
                }
            } catch (Throwable ignored) {
            } finally {
                try { s.close(); } catch (Throwable ignored) {
                }
            }
        }
        return live;
    }

    /**
     * Full auto-configure: detect, probe (call off the UI
     * thread), apply prefs, request always-on. Returns
     * the plan; caller syncs UI and starts the VPN.
     */
    public static Plan autoConfigure(Context ctx) {
        return autoConfigure(ctx, false);
    }

    /**
     * 3.280: explicit=true is Tim tapping
     * Auto-configure / Use <app> through Control --
     * that clears a prior profile removal.
     * explicit=false (first monitor open) must never
     * re-add a removed profile.
     */
    public static Plan autoConfigure(Context ctx,
                                     boolean explicit) {
        if (explicit) {
            VpnRemove280
                    .clearRemovedForExplicitSetup(ctx);
        } else if (!VpnRemove280.autoAddAllowed(
                VpnRemove280.isRemoved(ctx))) {
            Plan p = new Plan();
            p.summary = "VPN profile removed -- "
                    + "auto-configure will not re-add "
                    + "it. Tap Auto-configure and start "
                    + "VPN to set up again. "
                    + VpnRemove280.MARKER;
            return p;
        }
        List<String[]> apps =
                VpnAlwaysOn268.detectVpnApps(ctx);
        Set<Integer> live = probeLivePorts();
        Plan p = choosePlan(apps, live);
        apply(ctx, p);
        return p;
    }

    public static void apply(Context ctx, Plan p) {
        SharedPreferences prefs = ctx.getSharedPreferences(
                TrafficMonitorVpnService.PREFS,
                Context.MODE_PRIVATE);
        boolean upstream = p.upstreamType
                != TrafficRules.UPSTREAM_NONE;
        prefs.edit()
                .putInt("upstream_type", p.upstreamType)
                .putString("upstream_host", p.host)
                .putInt("upstream_port", p.port)
                .putString("upstream_app",
                        p.pkg == null ? "" : p.pkg)
                .putInt("default_route", upstream
                        ? TrafficRules.ROUTE_VPN
                        : TrafficRules.ROUTE_DIRECT)
                .putBoolean("fail_closed", upstream)
                .putBoolean("auto_config_done", true)
                .putString("auto_config_summary",
                        p.summary + " " + MARKER)
                .apply();
        // Always-on auto-add (owner/helper/manual
        // roads) -- deferred while an upstream proxy
        // is not live yet (3.274): always-on would
        // restart Control first and Psiphon would
        // detect another VPN and refuse to start.
        if (!VpnChain274.deferAlwaysOn(upstream,
                p.live)) {
            VpnAlwaysOn268.ensureAuto(ctx);
        }
    }

    public static boolean autoConfigDone(Context ctx) {
        return ctx.getSharedPreferences(
                TrafficMonitorVpnService.PREFS,
                Context.MODE_PRIVATE)
                .getBoolean("auto_config_done", false);
    }
}
