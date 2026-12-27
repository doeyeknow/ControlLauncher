/* M1 provenance: exact-patch-java. Verbatim from patches/src/TrafficRules.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java rules for the system-wide traffic monitor
 * (3.166). No Android dependencies so the JVM harness can
 * test rule matching, SNI/HTTP-host extraction, DNS answer
 * parsing, split-tunnel routing and upstream config parsing.
 *
 * Modes: MONITOR logs only, ALERT logs + flags matches,
 * BLOCK drops matches (DNS NXDOMAIN / packet drop) with an
 * exact reason. Allowlist always overrides blocklists.
 * Explicit user rules are enforced only in BLOCK mode and
 * flagged in ALERT mode; MONITOR never blocks.
 */
public final class TrafficRules {

    public static final int MODE_MONITOR = 0;
    public static final int MODE_ALERT = 1;
    public static final int MODE_BLOCK = 2;

    public static final int ROUTE_DIRECT = 0;
    public static final int ROUTE_VPN = 1;
    public static final int ROUTE_BLOCK = 2;

    public static final int ACTION_ALLOW = 0;
    public static final int ACTION_ALERT = 1;
    public static final int ACTION_BLOCK = 2;

    public static final int UPSTREAM_NONE = 0;
    public static final int UPSTREAM_SOCKS5 = 1;
    public static final int UPSTREAM_HTTP = 2;
    public static final int UPSTREAM_PSIPHON = 3;
    /** WireGuard/OpenVPN config imported: parsed + stored,
     *  but no tunnel engine is bundled, so it cannot carry
     *  traffic yet. Reported honestly, never faked. */
    public static final int UPSTREAM_CONFIG_ONLY = 4;

    private TrafficRules() {
    }

    public static final class Decision {
        public final int action;
        public final String reason;

        public Decision(int action, String reason) {
            this.action = action;
            this.reason = reason == null ? "" : reason;
        }
    }

    /**
     * Curated category labels for well-known tracker /
     * analytics / cryptomining / ad-fraud endpoints. This
     * is a labelling layer only; the bundled 42k-domain
     * blocklist asset remains the broad blocking list.
     */
    private static final String[][] CURATED = {
        {"doubleclick.net", "tracker/ad"},
        {"google-analytics.com", "tracker/analytics"},
        {"googletagmanager.com", "tracker/analytics"},
        {"connect.facebook.net", "tracker/social"},
        {"graph.facebook.com", "tracker/social"},
        {"scorecardresearch.com", "tracker/analytics"},
        {"quantserve.com", "tracker/analytics"},
        {"criteo.com", "tracker/ad"},
        {"taboola.com", "tracker/ad"},
        {"outbrain.com", "tracker/ad"},
        {"appsflyer.com", "tracker/attribution"},
        {"adjust.com", "tracker/attribution"},
        {"branch.io", "tracker/attribution"},
        {"mixpanel.com", "tracker/analytics"},
        {"amplitude.com", "tracker/analytics"},
        {"segment.io", "tracker/analytics"},
        {"hotjar.com", "tracker/session-replay"},
        {"fullstory.com", "tracker/session-replay"},
        {"coinhive.com", "cryptomining"},
        {"coinimp.com", "cryptomining"},
        {"minero.cc", "cryptomining"},
        {"webmine.cz", "cryptomining"},
        {"popads.net", "ad-fraud/popunder"},
        {"propellerads.com", "ad-fraud/popunder"},
        {"adcash.com", "ad-fraud/popunder"},
    };

    public static String curatedCategory(String host) {
        String h = normalizeHost(host);
        if (h == null) return null;
        for (String[] row : CURATED) {
            if (hostMatches(h, row[0])) return row[1];
        }
        return null;
    }

    public static String normalizeHost(String host) {
        if (host == null) return null;
        String h = host.trim().toLowerCase();
        if (h.startsWith("*.")) h = h.substring(2);
        if (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        int colon = h.indexOf(':');
        if (colon > 0) h = h.substring(0, colon);
        if (h.isEmpty() || h.indexOf(' ') >= 0) return null;
        return h;
    }

    /** Exact or subdomain match: rule example.com matches
     *  example.com and a.example.com, not badexample.com. */
    public static boolean hostMatches(String host, String rule) {
        String h = normalizeHost(host);
        String r = normalizeHost(rule);
        if (h == null || r == null) return false;
        return h.equals(r) || h.endsWith("." + r);
    }

    public static boolean matchesAny(String host, Set<String> rules) {
        if (host == null || rules == null) return false;
        for (String rule : rules) {
            if (hostMatches(host, rule)) return true;
        }
        return false;
    }

    /** Parse user rule text: one host per line, # comments,
     *  optional *. prefix. Invalid lines are skipped. */
    public static Set<String> parseHostRules(String text) {
        Set<String> out = new LinkedHashSet<>();
        if (text == null) return out;
        for (String line : text.split("\n")) {
            String s = line.trim();
            if (s.isEmpty() || s.startsWith("#")) continue;
            int hash = s.indexOf('#');
            if (hash > 0) s = s.substring(0, hash).trim();
            String h = normalizeHost(s);
            if (h != null && h.indexOf('.') > 0) out.add(h);
        }
        return out;
    }

    /** Parse split-tunnel text: package=direct|vpn|block. */
    public static Map<String, Integer> parseAppRoutes(String text) {
        Map<String, Integer> out = new HashMap<>();
        if (text == null) return out;
        for (String line : text.split("\n")) {
            String s = line.trim();
            if (s.isEmpty() || s.startsWith("#")) continue;
            int eq = s.indexOf('=');
            if (eq <= 0) continue;
            String pkg = s.substring(0, eq).trim();
            String route = s.substring(eq + 1).trim().toLowerCase();
            if (pkg.isEmpty() || pkg.indexOf(' ') >= 0) continue;
            if ("direct".equals(route)) {
                out.put(pkg, ROUTE_DIRECT);
            } else if ("vpn".equals(route)
                    || "upstream".equals(route)
                    || "proxy".equals(route)) {
                out.put(pkg, ROUTE_VPN);
            } else if ("block".equals(route)) {
                out.put(pkg, ROUTE_BLOCK);
            }
        }
        return out;
    }

    public static int routeFor(String pkg,
                               Map<String, Integer> routes,
                               int defaultRoute) {
        if (pkg != null && routes != null) {
            Integer r = routes.get(pkg);
            if (r != null) return r.intValue();
        }
        return defaultRoute;
    }

    public static String routeName(int route) {
        if (route == ROUTE_VPN) return "vpn";
        if (route == ROUTE_BLOCK) return "block";
        return "direct";
    }

    public static String modeName(int mode) {
        if (mode == MODE_BLOCK) return "block";
        if (mode == MODE_ALERT) return "alert";
        return "monitor";
    }

    /**
     * Core decision. bundledBlocked = hit in the bundled
     * blocklist asset (checked by the service, which owns
     * the Context). appRoute = split-tunnel route for the
     * attributed app (ROUTE_BLOCK is an explicit user rule).
     */
    public static Decision decide(int mode, String host,
                                  Set<String> allowHosts,
                                  Set<String> blockHosts,
                                  boolean bundledBlocked,
                                  int appRoute) {
        String h = normalizeHost(host);
        if (h != null && matchesAny(h, allowHosts)) {
            return new Decision(ACTION_ALLOW,
                    "allowlist: " + h);
        }
        String hit = null;
        if (appRoute == ROUTE_BLOCK) {
            hit = "per-app block rule";
        } else if (h != null && matchesAny(h, blockHosts)) {
            hit = "custom block rule: " + h;
        } else if (h != null && curatedCategory(h) != null) {
            hit = curatedCategory(h) + ": " + h;
        } else if (bundledBlocked && h != null) {
            hit = "bundled blocklist: " + h;
        }
        if (hit == null) {
            return new Decision(ACTION_ALLOW, "");
        }
        if (mode == MODE_BLOCK) {
            return new Decision(ACTION_BLOCK, hit);
        }
        if (mode == MODE_ALERT) {
            return new Decision(ACTION_ALERT, hit);
        }
        return new Decision(ACTION_ALLOW, "would-block: " + hit);
    }

    // --------------------------------------------------
    // Packet metadata extraction (pure)
    // --------------------------------------------------

    public static String ipString(int ip) {
        return ((ip >> 24) & 255) + "." + ((ip >> 16) & 255)
                + "." + ((ip >> 8) & 255) + "." + (ip & 255);
    }

    public static int parseIp(String s) {
        if (s == null) return 0;
        String[] parts = s.trim().split("\\.");
        if (parts.length != 4) return 0;
        int ip = 0;
        for (String p : parts) {
            try {
                int v = Integer.parseInt(p);
                if (v < 0 || v > 255) return 0;
                ip = (ip << 8) | v;
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return ip;
    }

    /** TLS ClientHello SNI, or null. Handles one record. */
    public static String parseSni(byte[] b, int off, int len) {
        try {
            if (b == null || len < 43) return null;
            int p = off;
            int end = off + len;
            if ((b[p] & 255) != 22) return null;      // handshake
            p += 5;                                     // record hdr
            if (p >= end || (b[p] & 255) != 1) return null; // ClientHello
            p += 4;                                     // hs hdr
            p += 2 + 32;                                // version+random
            if (p >= end) return null;
            int sidLen = b[p] & 255;
            p += 1 + sidLen;
            if (p + 2 > end) return null;
            int csLen = u16(b, p);
            p += 2 + csLen;
            if (p >= end) return null;
            int compLen = b[p] & 255;
            p += 1 + compLen;
            if (p + 2 > end) return null;
            int extTotal = u16(b, p);
            p += 2;
            int extEnd = Math.min(end, p + extTotal);
            while (p + 4 <= extEnd) {
                int type = u16(b, p);
                int extLen = u16(b, p + 2);
                p += 4;
                if (p + extLen > extEnd) return null;
                if (type == 0) {                        // server_name
                    int q = p;
                    if (q + 2 > p + extLen) return null;
                    q += 2;                             // list length
                    if (q >= p + extLen) return null;
                    int nameType = b[q] & 255;
                    q += 1;
                    if (nameType != 0 || q + 2 > p + extLen) {
                        return null;
                    }
                    int nameLen = u16(b, q);
                    q += 2;
                    if (q + nameLen > p + extLen) return null;
                    String sni = new String(b, q, nameLen,
                            "UTF-8");
                    return normalizeHost(sni);
                }
                p += extLen;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Plain-HTTP Host header / request line host, or null. */
    public static String parseHttpHost(byte[] b, int off, int len) {
        try {
            if (b == null || len < 16) return null;
            String head = new String(b, off,
                    Math.min(len, 2048), "UTF-8");
            if (!head.startsWith("GET ")
                    && !head.startsWith("POST ")
                    && !head.startsWith("PUT ")
                    && !head.startsWith("HEAD ")
                    && !head.startsWith("DELETE ")
                    && !head.startsWith("OPTIONS ")
                    && !head.startsWith("PATCH ")) {
                return null;
            }
            for (String line : head.split("\r\n")) {
                if (line.regionMatches(true, 0, "Host:", 0, 5)) {
                    return normalizeHost(line.substring(5));
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** DNS question name from a query/response payload. */
    public static String parseDnsQName(byte[] b, int off, int len) {
        try {
            if (b == null || len < 13) return null;
            StringBuilder sb = new StringBuilder();
            int p = off + 12;
            int end = off + len;
            while (p < end) {
                int labelLen = b[p] & 255;
                if (labelLen == 0) break;
                if (labelLen > 63) return null;
                p++;
                if (p + labelLen > end) return null;
                if (sb.length() > 0) sb.append('.');
                sb.append(new String(b, p, labelLen, "UTF-8"));
                p += labelLen;
            }
            if (sb.length() == 0) return null;
            return normalizeHost(sb.toString());
        } catch (Exception e) {
            return null;
        }
    }

    /** A-record answers from a DNS response: list of IPs. */
    public static List<Integer> parseDnsAnswersA(byte[] b,
                                                 int off,
                                                 int len) {
        List<Integer> out = new ArrayList<>();
        try {
            if (b == null || len < 12) return out;
            int qd = u16(b, off + 4);
            int an = u16(b, off + 6);
            int p = off + 12;
            int end = off + len;
            for (int i = 0; i < qd; i++) {
                p = skipDnsName(b, p, end);
                if (p < 0 || p + 4 > end) return out;
                p += 4;
            }
            for (int i = 0; i < an; i++) {
                p = skipDnsName(b, p, end);
                if (p < 0 || p + 10 > end) return out;
                int type = u16(b, p);
                int rdLen = u16(b, p + 8);
                p += 10;
                if (p + rdLen > end) return out;
                if (type == 1 && rdLen == 4) {
                    out.add(Integer.valueOf(
                            ((b[p] & 255) << 24)
                            | ((b[p + 1] & 255) << 16)
                            | ((b[p + 2] & 255) << 8)
                            | (b[p + 3] & 255)));
                }
                p += rdLen;
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static int skipDnsName(byte[] b, int p, int end) {
        while (p < end) {
            int labelLen = b[p] & 255;
            if (labelLen == 0) return p + 1;
            if ((labelLen & 0xC0) == 0xC0) {
                return p + 2 <= end ? p + 2 : -1;
            }
            if (labelLen > 63) return -1;
            p += 1 + labelLen;
        }
        return -1;
    }

    private static int u16(byte[] b, int p) {
        return ((b[p] & 255) << 8) | (b[p + 1] & 255);
    }

    // --------------------------------------------------
    // Upstream (VPN passthrough) config parsing
    // --------------------------------------------------

    public static final class Upstream {
        public int type = UPSTREAM_NONE;
        public String host = "";
        public int port = 0;
        public String user = "";
        public String pass = "";
        /** Imported WG/OVPN summary, e.g. endpoint host. */
        public String configSummary = "";

        public boolean usable() {
            if (type == UPSTREAM_PSIPHON) return true;
            if (type == UPSTREAM_SOCKS5
                    || type == UPSTREAM_HTTP) {
                return host != null && !host.isEmpty()
                        && port > 0 && port <= 65535;
            }
            return false;
        }

        public String describe() {
            if (type == UPSTREAM_NONE) return "none (direct)";
            if (type == UPSTREAM_PSIPHON) {
                return "Psiphon SOCKS 127.0.0.1:1080";
            }
            if (type == UPSTREAM_SOCKS5) {
                return "SOCKS5 " + host + ":" + port;
            }
            if (type == UPSTREAM_HTTP) {
                return "HTTP CONNECT " + host + ":" + port;
            }
            return "imported config (no engine bundled): "
                    + configSummary;
        }
    }

    /**
     * Detect an imported WireGuard/OpenVPN config and pull
     * its endpoint for display. Returns summary or null if
     * the text is not a recognisable config. Importing does
     * NOT make it carry traffic: no WG/OVPN engine is
     * bundled in Control, and the UI says so.
     */
    public static String summarizeTunnelConfig(String text) {
        if (text == null) return null;
        String t = text.trim();
        if (t.contains("[Interface]") && t.contains("[Peer]")) {
            String endpoint = findConfigValue(t, "Endpoint");
            return "WireGuard"
                    + (endpoint != null
                            ? " endpoint " + endpoint : "");
        }
        if (t.contains("client")
                && (t.contains("remote ")
                        || t.contains("<ca>"))) {
            String remote = null;
            for (String line : t.split("\n")) {
                String s = line.trim();
                if (s.startsWith("remote ")) {
                    remote = s.substring(7).trim();
                    break;
                }
            }
            return "OpenVPN"
                    + (remote != null ? " remote " + remote : "");
        }
        return null;
    }

    private static String findConfigValue(String text,
                                          String key) {
        for (String line : text.split("\n")) {
            String s = line.trim();
            if (s.startsWith(key)) {
                int eq = s.indexOf('=');
                if (eq > 0) {
                    return s.substring(eq + 1).trim();
                }
            }
        }
        return null;
    }

    /** Fail-open vs fail-closed when upstream is down. */
    public static boolean upstreamFailureBlocks(
            boolean failClosed, int route) {
        return failClosed && route == ROUTE_VPN;
    }
}
