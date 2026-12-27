/* M1 provenance: exact-patch-java. Verbatim from patches/src/VpnChain274.java. Baseline 3.294/499. */
package app.control.launcher;

/**
 * 3.274 (Tim): "Psiphon is detecting another vpn and
 * wont start"
 *
 * Root cause: chaining order. Auto-configure (3.269)
 * started Control's VPN even when the upstream proxy
 * was not live yet, and always-on could bring Control
 * up first. Psiphon then sees an active VPN (Android
 * allows ONE VpnService) and refuses to start -- and
 * in its default whole-device mode it wants that same
 * slot itself, so it can never come up beside Control.
 *
 * Correct order, now enforced:
 *  1. Stop Control's VPN (free the VPN slot).
 *  2. Start the upstream app in PROXY-ONLY mode
 *     (Psiphon: Tunnel whole device OFF) and connect,
 *     so its local SOCKS endpoint comes up without
 *     holding a TUN.
 *  3. Only when the SOCKS endpoint answers live does
 *     Control's VPN start, chaining through it with
 *     the upstream package excluded from Control's TUN.
 * Always-on is deferred until step 3 so the system
 * cannot restart Control ahead of Psiphon.
 *
 * Ceiling: an upstream build with no proxy-only mode
 * (no Tunnel-whole-device-off / local proxy) cannot
 * chain beside Control at all -- one VpnService rule.
 * Then it is that app alone, or Control alone.
 */
public final class VpnChain274 {

    public static final String MARKER =
            "vpn-chain-order-3.274";

    /** Watch for the proxy endpoint this long. */
    public static final long WAIT_MS = 180000L;
    public static final long POLL_MS = 2000L;

    private VpnChain274() {
    }

    // ---- pure logic (harness) ----

    /**
     * What auto-configure-and-start should do:
     *  start-control  proxy already live, or direct plan
     *  proxy-first    upstream configured but not live:
     *                 stop Control, launch upstream
     *                 proxy-only, wait, then start
     *  configure-only no start requested
     */
    public static String decision(boolean startRequested,
                                  boolean hasUpstream,
                                  boolean proxyLive) {
        if (!startRequested) return "configure-only";
        if (hasUpstream && !proxyLive) {
            return "proxy-first";
        }
        return "start-control";
    }

    /** Always-on must not pre-empt the upstream app. */
    public static boolean deferAlwaysOn(
            boolean hasUpstream, boolean proxyLive) {
        return hasUpstream && !proxyLive;
    }

    public static boolean isPsiphon(String pkg) {
        return pkg != null
                && pkg.toLowerCase().contains("psiphon");
    }

    /** Exact steps shown to Tim for proxy-only mode. */
    public static String proxyFirstSteps(String pkg,
                                         String label,
                                         int port) {
        String name = label == null || label.isEmpty()
                ? "the upstream app" : label;
        if (isPsiphon(pkg)) {
            return "Control VPN stopped so Psiphon "
                    + "does not detect another VPN. In "
                    + "Psiphon: Options -> turn OFF "
                    + "\"Tunnel whole device\" "
                    + "(proxy-only mode), then Connect. "
                    + "Control is watching 127.0.0.1:"
                    + port + " and will start its VPN, "
                    + "chaining through Psiphon, as soon "
                    + "as the proxy answers. If this "
                    + "Psiphon build has no Tunnel-whole-"
                    + "device-off / proxy-only option, it "
                    + "cannot run beside Control (one VPN "
                    + "rule) -- use Psiphon alone or "
                    + "Control alone.";
        }
        return "Control VPN stopped so " + name
                + " does not detect another VPN. Start "
                + name + " in proxy-only mode (no "
                + "whole-device tunnel) and connect. "
                + "Control is watching 127.0.0.1:" + port
                + " and will start its VPN, chaining "
                + "through it, as soon as the proxy "
                + "answers.";
    }

    public static String liveMessage(String label,
                                     int port) {
        String name = label == null || label.isEmpty()
                ? "Upstream proxy" : label;
        return name + " proxy is live on 127.0.0.1:"
                + port + " -- starting Control VPN "
                + "chaining through it now. " + MARKER;
    }

    public static String timeoutMessage(String label,
                                        int port) {
        String name = label == null || label.isEmpty()
                ? "The upstream app" : label;
        return name + " proxy never answered on "
                + "127.0.0.1:" + port + ", so Control "
                + "VPN was NOT started (starting it first "
                + "is what made " + name + " detect "
                + "another VPN). Connect it in "
                + "proxy-only mode, then tap "
                + "Auto-configure again. " + MARKER;
    }
}
