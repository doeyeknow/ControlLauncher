/* M1 provenance: exact-patch-java. Verbatim from patches/src/MeshRouter.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.util.Base64;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Multi-transport mesh routing core (3.161, Tim: "build
 * the mesh" — cellular overlay mesh).
 *
 * Roads, cheapest first: local Wi-Fi/LAN, Wi-Fi Direct
 * group, Bluetooth (existing BtWalkie RFCOMM road,
 * bridged by WalkiePage/BridgeRule), Wi-Fi internet,
 * cellular data, relay rendezvous. Cellular is a data
 * transport leg only: carrier NAT means inbound direct
 * cellular connections are never assumed; cellular legs
 * reach peers through the relay rendezvous or a gateway
 * host. No direct cellular-radio claims.
 *
 * Forwarding: MeshNet nodes that are both host and
 * client now forward between uplink and clients
 * (multi-hop tree), with envelope TTL/hop count and
 * message-ID dedupe for JSON packets. Example path:
 * off-grid peer -> Wi-Fi Direct -> friend with cellular
 * (gateway, known-contact gated, metered opt-in + cap)
 * -> relay -> contact on Wi-Fi. Relay crypto/auth are
 * untouched; this layer only chooses roads and forwards
 * already-formed packets.
 */
public final class MeshRouter {

    static final String PREFS = "control_prefs";
    static final String KEY_FORWARD_CELLULAR =
            "mesh_forward_cellular";
    static final String KEY_CELLULAR_CAP_MB =
            "mesh_cellular_cap_mb";
    static final String KEY_CELLULAR_USED =
            "mesh_cellular_used_bytes";
    static final String KEY_CELLULAR_DAY =
            "mesh_cellular_used_day";
    static final String KEY_QUEUE = "mesh_router_queue";
    static final int DEFAULT_TTL = 8;
    static final int DEFAULT_CAP_MB = 100;
    static final int BATTERY_FLOOR_PCT = 20;
    static final int QUEUE_CAP = 200;
    static final int SEEN_CAP = 512;
    static final long ROUTE_TTL_MS = 5L * 60L * 1000L;

    private static Context appContext;
    private static final LinkedHashMap<String, Route> routes =
            new LinkedHashMap<>();
    private static final LinkedHashMap<String, Long> seen =
            new LinkedHashMap<>();
    private static String lastForwardDiag = "";

    private MeshRouter() {
    }

    public static final class Route {
        public final String peer;
        public final String transport;
        public final int hops;
        public final long lastSeenMs;

        Route(String peer, String transport, int hops,
              long lastSeenMs) {
            this.peer = peer;
            this.transport = transport;
            this.hops = hops;
            this.lastSeenMs = lastSeenMs;
        }

        public int cost() {
            return transportCost(transport) + hops * 10;
        }
    }

    // --------------------------------------------------
    // Pure routing logic (harness-tested)
    // --------------------------------------------------

    /** Cheapest/local road first; cellular is long-haul. */
    public static int transportCost(String transport) {
        if (transport == null) return 999;
        String t = transport.toLowerCase();
        if (t.contains("lan") || t.equals("wifi-lan")) return 10;
        if (t.contains("direct") || t.contains("p2p")) return 20;
        if (t.contains("bluetooth") || t.equals("bt")) return 30;
        if (t.contains("wifi")) return 40;
        if (t.contains("cellular") || t.contains("mobile")) {
            return 50;
        }
        if (t.contains("relay")) return 60;
        if (t.contains("mesh")) return 25;
        return 100;
    }

    public static boolean isMeteredTransport(String transport) {
        return transport != null
                && (transport.toLowerCase().contains("cellular")
                || transport.toLowerCase().contains("mobile"));
    }

    /**
     * Pick the best road to a peer from candidate routes:
     * lowest cost, metered roads only when allowed,
     * stale routes ignored.
     */
    public static Route bestRoute(List<Route> candidates,
                                  boolean meteredAllowed,
                                  long nowMs) {
        Route best = null;
        if (candidates == null) return null;
        for (Route route : candidates) {
            if (route == null) continue;
            if (nowMs - route.lastSeenMs > ROUTE_TTL_MS) continue;
            if (isMeteredTransport(route.transport)
                    && !meteredAllowed) {
                continue;
            }
            if (best == null || route.cost() < best.cost()) {
                best = route;
            }
        }
        return best;
    }

    /**
     * Forwarding decision for one envelope.
     * Returns "deliver", "forward", "store", or "drop".
     */
    public static String forwardDecision(boolean alreadySeen,
                                         int ttl,
                                         boolean hasNextHop,
                                         boolean meteredNextHop,
                                         boolean meteredAllowed) {
        if (alreadySeen) return "drop";
        if (!hasNextHop) return "store";
        if (ttl <= 0) return "drop";
        if (meteredNextHop && !meteredAllowed) return "store";
        return "forward";
    }

    /** Dedupe set with bounded size. True if newly seen. */
    public static boolean markSeen(Map<String, Long> seenMap,
                                   String id, long nowMs) {
        if (id == null || id.isEmpty()) return true;
        if (seenMap.containsKey(id)) return false;
        seenMap.put(id, nowMs);
        while (seenMap.size() > SEEN_CAP) {
            Iterator<String> it = seenMap.keySet().iterator();
            if (!it.hasNext()) break;
            it.next();
            it.remove();
        }
        return true;
    }

    /**
     * Metered cellular forwarding policy: explicit opt-in
     * (the share-mobile-data switch), daily byte cap, and
     * battery floor unless charging.
     */
    public static boolean cellularForwardAllowed(
            boolean cellularOptIn, long usedBytesToday,
            long capBytes, int batteryPct, boolean charging) {
        if (!cellularOptIn) return false;
        if (capBytes > 0 && usedBytesToday >= capBytes) {
            return false;
        }
        return charging || batteryPct < 0
                || batteryPct >= BATTERY_FLOOR_PCT;
    }

    /** Envelope fields, parsed without org.json (pure). */
    public static String envelopeId(String json) {
        String mid = jsonString(json, "mid");
        return mid.isEmpty() ? jsonString(json, "bid") : mid;
    }

    private static String jsonString(String json, String key) {
        if (json == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"")
                .matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static int jsonInt(String json, String key, int def) {
        if (json == null) return def;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + key + "\"\\s*:\\s*(-?\\d+)")
                .matcher(json);
        if (!m.find()) return def;
        try {
            return Integer.parseInt(m.group(1));
        } catch (Throwable t) {
            return def;
        }
    }

    public static int envelopeTtl(String json) {
        return jsonInt(json, "ttl", DEFAULT_TTL);
    }

    public static int envelopeHops(String json) {
        return jsonInt(json, "hops", 0);
    }

    /** Payload for the next hop: ttl-1, hops+1. */
    public static String forwardedPayload(String json) {
        if (json == null || !json.startsWith("{")) return json;
        int ttl = Math.max(0, envelopeTtl(json) - 1);
        int hops = envelopeHops(json) + 1;
        String out = json.replaceAll(
                "\"ttl\"\\s*:\\s*-?\\d+", "\"ttl\":" + ttl);
        out = out.replaceAll(
                "\"hops\"\\s*:\\s*-?\\d+", "\"hops\":" + hops);
        if (!out.contains("\"ttl\"")) {
            out = "{\"ttl\":" + ttl + ",\"hops\":" + hops
                    + "," + out.substring(1);
        } else if (!out.contains("\"hops\"")) {
            out = "{\"hops\":" + hops + "," + out.substring(1);
        }
        return out;
    }

    // --------------------------------------------------
    // Routing table / status
    // --------------------------------------------------

    public static void noteContext(Context context) {
        try {
            if (context != null) {
                appContext = context.getApplicationContext();
            }
        } catch (Throwable ignored) {
        }
    }

    public static void learnRoute(String peer, String transport,
                                  int hops) {
        try {
            if (peer == null || peer.isEmpty()
                    || transport == null) {
                return;
            }
            synchronized (routes) {
                routes.put(peer + "|" + transport,
                        new Route(peer, transport,
                                Math.max(0, hops),
                                System.currentTimeMillis()));
                while (routes.size() > 128) {
                    Iterator<String> it =
                            routes.keySet().iterator();
                    it.next();
                    it.remove();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void noteBluetoothPeer(String name) {
        learnRoute(name == null || name.isEmpty()
                ? "Bluetooth peer" : name, "bluetooth", 1);
    }

    public static Route bestRouteTo(String peer,
                                    boolean meteredAllowed) {
        List<Route> candidates = new ArrayList<>();
        synchronized (routes) {
            for (Route route : routes.values()) {
                if (route.peer.equals(peer)) {
                    candidates.add(route);
                }
            }
        }
        return bestRoute(candidates, meteredAllowed,
                System.currentTimeMillis());
    }

    /** Status line: transport + hops per known peer. */
    public static String statusLine(Context context) {
        try {
            noteContext(context);
            StringBuilder sb = new StringBuilder("Mesh routes: ");
            long now = System.currentTimeMillis();
            Map<String, Route> bestByPeer = new LinkedHashMap<>();
            synchronized (routes) {
                for (Route route : routes.values()) {
                    Route current = bestByPeer.get(route.peer);
                    if (current == null
                            || route.cost() < current.cost()) {
                        bestByPeer.put(route.peer, route);
                    }
                }
            }
            int shown = 0;
            for (Route route : bestByPeer.values()) {
                if (now - route.lastSeenMs > ROUTE_TTL_MS) {
                    continue;
                }
                if (shown > 0) sb.append("; ");
                sb.append(route.peer).append(" via ")
                        .append(route.transport)
                        .append(" (").append(route.hops)
                        .append(route.hops == 1 ? " hop" : " hops")
                        .append(')');
                shown++;
                if (shown >= 6) break;
            }
            if (shown == 0) sb.append("none heard yet");
            sb.append(". Upstream: ")
                    .append(MeshHotspotGuard.upstreamType(context))
                    .append("; cellular forwarding ")
                    .append(cellularForwardAllowedNow(context)
                            ? "allowed" : "off/capped")
                    .append(" (")
                    .append(cellularUsedToday(context)
                            / (1024 * 1024))
                    .append('/').append(cellularCapMb(context))
                    .append(" MB today).");
            int queued = queueCount(context);
            if (queued > 0) {
                sb.append(' ').append(queued)
                        .append(" mesh packet(s) stored.");
            }
            return sb.toString();
        } catch (Throwable t) {
            return "Mesh routes: unavailable.";
        }
    }

    // --------------------------------------------------
    // Cellular forwarding budget
    // --------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    public static int cellularCapMb(Context context) {
        try {
            return Math.max(0, prefs(context).getInt(
                    KEY_CELLULAR_CAP_MB, DEFAULT_CAP_MB));
        } catch (Throwable t) {
            return DEFAULT_CAP_MB;
        }
    }

    private static long todayBucket() {
        return System.currentTimeMillis() / (24L * 60L * 60L * 1000L);
    }

    public static long cellularUsedToday(Context context) {
        try {
            SharedPreferences p = prefs(context);
            if (p.getLong(KEY_CELLULAR_DAY, -1) != todayBucket()) {
                return 0;
            }
            return p.getLong(KEY_CELLULAR_USED, 0);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void noteCellularForwarded(Context context,
                                             long bytes) {
        try {
            if (context == null || bytes <= 0) return;
            SharedPreferences p = prefs(context);
            long used = cellularUsedToday(context) + bytes;
            p.edit().putLong(KEY_CELLULAR_DAY, todayBucket())
                    .putLong(KEY_CELLULAR_USED, used).apply();
        } catch (Throwable ignored) {
        }
    }

    public static boolean cellularForwardAllowedNow(
            Context context) {
        try {
            int pct = -1;
            boolean charging = false;
            Intent battery = context.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                int level = battery.getIntExtra(
                        BatteryManager.EXTRA_LEVEL, -1);
                int scale = battery.getIntExtra(
                        BatteryManager.EXTRA_SCALE, -1);
                if (level >= 0 && scale > 0) {
                    pct = level * 100 / scale;
                }
                int status = battery.getIntExtra(
                        BatteryManager.EXTRA_STATUS, -1);
                charging = status
                        == BatteryManager.BATTERY_STATUS_CHARGING
                        || status
                        == BatteryManager.BATTERY_STATUS_FULL;
            }
            return cellularForwardAllowed(
                    MeshHotspotGuard.shareCellularOn(context),
                    cellularUsedToday(context),
                    (long) cellularCapMb(context) * 1024L * 1024L,
                    pct, charging);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Gateway gate addition: when the host upstream is
     * cellular, forwarding for peers needs the metered
     * opt-in + cap + battery policy. Wi-Fi upstream is
     * unaffected. Known-contact gating stays in
     * MeshHotspotGuard.gatewayClientAllowed.
     */
    public static boolean gatewayForwardAllowed(Context context) {
        try {
            noteContext(context);
            if (!"cellular".equals(
                    MeshHotspotGuard.upstreamType(context))) {
                return true;
            }
            boolean allowed = cellularForwardAllowedNow(context);
            if (allowed) {
                // Session estimate toward the daily cap;
                // accept-time policy gate, not a hard
                // mid-stream cutoff.
                noteCellularForwarded(context, 65536L);
            }
            if (!allowed) {
                diag(context, "Mesh gateway: cellular "
                        + "forwarding refused (mobile-data "
                        + "sharing off, daily cap reached, or "
                        + "battery low).");
            }
            return allowed;
        } catch (Throwable t) {
            return false;
        }
    }

    // --------------------------------------------------
    // Store-and-forward queue (mesh text packets)
    // --------------------------------------------------

    static List<String[]> decodeQueue(String encoded) {
        List<String[]> out = new ArrayList<>();
        if (encoded == null || encoded.isEmpty()) return out;
        for (String line : encoded.split("\n")) {
            String[] parts = line.split("\t", -1);
            if (parts.length == 3) out.add(parts);
        }
        return out;
    }

    static String encodeQueue(List<String[]> queue) {
        StringBuilder sb = new StringBuilder();
        for (String[] entry : queue) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(entry[0].replaceAll("[\t\n]", ""))
                    .append('\t').append(entry[1])
                    .append('\t').append(entry[2]);
        }
        return sb.toString();
    }

    static List<String[]> queueAdd(List<String[]> queue, String id,
                                   String type, String payloadB64) {
        for (String[] entry : queue) {
            if (entry[0].equals(id) && !id.isEmpty()) {
                return queue;
            }
        }
        queue.add(new String[]{id, type, payloadB64});
        while (queue.size() > QUEUE_CAP) queue.remove(0);
        return queue;
    }

    private static int queueCount(Context context) {
        try {
            return decodeQueue(prefs(context).getString(
                    KEY_QUEUE, "")).size();
        } catch (Throwable t) {
            return 0;
        }
    }

    private static void storePacket(char type, byte[] payload,
                                    String id) {
        try {
            Context context = appContext;
            if (context == null || payload == null) return;
            List<String[]> queue = decodeQueue(
                    prefs(context).getString(KEY_QUEUE, ""));
            queueAdd(queue, id, String.valueOf(type),
                    Base64.encodeToString(payload, Base64.NO_WRAP));
            prefs(context).edit().putString(KEY_QUEUE,
                    encodeQueue(queue)).apply();
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // MeshNet multi-hop forwarding (smali hooks)
    // --------------------------------------------------

    private static Object getField(Object target, String name) {
        try {
            Class<?> cls = target.getClass();
            while (cls != null) {
                try {
                    Field field = cls.getDeclaredField(name);
                    field.setAccessible(true);
                    return field.get(target);
                } catch (NoSuchFieldException e) {
                    cls = cls.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object makePacket(char type, byte[] payload) {
        try {
            Class<?> packetClass = Class.forName(
                    "app.control.launcher.MeshNet$Packet");
            Constructor<?> ctor = packetClass
                    .getDeclaredConstructor(char.class, byte[].class);
            ctor.setAccessible(true);
            return ctor.newInstance(type, payload);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void sendToConn(Object conn, Object packet) {
        try {
            Method send = conn.getClass().getDeclaredMethod(
                    "send", packet.getClass());
            send.setAccessible(true);
            send.invoke(conn, packet);
        } catch (Throwable ignored) {
        }
    }

    private static boolean connGreeted(Object conn) {
        Object greeted = getField(conn, "greeted");
        return greeted instanceof Boolean
                && ((Boolean) greeted).booleanValue();
    }

    private static String connName(Object conn) {
        Object name = getField(conn, "name");
        return name == null ? "peer" : String.valueOf(name);
    }

    /**
     * MeshNet.handle hook. Returns true to deliver locally
     * (original handling continues), false to drop a
     * duplicate. When this node has an uplink (original
     * code would not relay), forwards between uplink and
     * hosted clients so chains multi-hop:
     * client -> this node -> uplink host -> ... and
     * uplink -> this node -> clients.
     */
    public static boolean onMeshPacket(Object mesh, Object packet,
                                       Object conn) {
        try {
            char type = ((Character) getField(packet, "type"))
                    .charValue();
            byte[] payload = (byte[]) getField(packet, "payload");
            if (payload == null) payload = new byte[0];
            Object uplink = getField(mesh, "uplink");
            Object clientsObj = getField(mesh, "clients");
            List<?> clients = clientsObj instanceof List
                    ? (List<?>) clientsObj : new ArrayList<>();
            boolean fromUplink = conn != null && conn == uplink;
            learnRoute(connName(conn),
                    fromUplink ? "wifi-direct" : "lan", 1);

            boolean jsonPacket = type == 'D' || type == 'T'
                    || type == 'S' || type == 'E';
            String json = jsonPacket
                    ? new String(payload, StandardCharsets.UTF_8)
                    : "";
            String id = jsonPacket ? envelopeId(json) : "";
            int ttl = jsonPacket ? envelopeTtl(json) : DEFAULT_TTL;
            if (!id.isEmpty()) {
                synchronized (seen) {
                    if (!markSeen(seen, type + ":" + id,
                            System.currentTimeMillis())) {
                        return false;
                    }
                }
            }
            if (type == 'H' || type == 'W' || type == 'M'
                    || type == 'X') {
                flushQueueTo(mesh, conn);
                return true;
            }
            // Host-only node: original relay() already fans
            // out to clients; nothing extra to forward.
            if (uplink == null) return true;
            if (ttl <= 0) return true;
            byte[] forwarded = jsonPacket
                    ? forwardedPayload(json)
                            .getBytes(StandardCharsets.UTF_8)
                    : payload;
            Object outPacket = makePacket(type, forwarded);
            if (outPacket == null) return true;
            if (fromUplink) {
                for (Object client : clients) {
                    if (connGreeted(client)) {
                        sendToConn(client, outPacket);
                    }
                }
            } else {
                sendToConn(uplink, outPacket);
                for (Object client : clients) {
                    if (client != conn && connGreeted(client)) {
                        sendToConn(client, outPacket);
                    }
                }
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    /**
     * MeshNet.broadcastOrSend hook: returns true when the
     * packet has a road (uplink or hosted clients) and
     * original sending should proceed; when no road
     * exists, text packets are stored for later flush
     * and false tells the caller we handled it. Also
     * fans out to hosted clients when an uplink exists
     * (original sent uplink-only), so a mid-chain node
     * reaches both directions.
     */
    public static boolean onMeshSend(Object mesh, Object packet) {
        try {
            char type = ((Character) getField(packet, "type"))
                    .charValue();
            byte[] payload = (byte[]) getField(packet, "payload");
            if (payload == null) payload = new byte[0];
            Object uplink = getField(mesh, "uplink");
            Object clientsObj = getField(mesh, "clients");
            List<?> clients = clientsObj instanceof List
                    ? (List<?>) clientsObj : new ArrayList<>();
            boolean hasClients = false;
            for (Object client : clients) {
                if (connGreeted(client)) hasClients = true;
            }
            if (uplink == null && !hasClients) {
                if (type == 'D' || type == 'T') {
                    String json = new String(payload,
                            StandardCharsets.UTF_8);
                    storePacket(type, payload, envelopeId(json));
                    return false;
                }
                return true;
            }
            if (uplink != null && hasClients) {
                for (Object client : clients) {
                    if (connGreeted(client)) {
                        sendToConn(client, packet);
                    }
                }
            }
            flushQueue(mesh);
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    private static void flushQueueTo(Object mesh, Object conn) {
        // A new peer greeted: stored packets can ride out
        // through the normal send paths.
        flushQueue(mesh);
    }

    private static void flushQueue(Object mesh) {
        try {
            Context context = appContext;
            if (context == null) return;
            List<String[]> queue = decodeQueue(
                    prefs(context).getString(KEY_QUEUE, ""));
            if (queue.isEmpty()) return;
            Object uplink = getField(mesh, "uplink");
            Object clientsObj = getField(mesh, "clients");
            List<?> clients = clientsObj instanceof List
                    ? (List<?>) clientsObj : new ArrayList<>();
            List<Object> targets = new ArrayList<>();
            if (uplink != null) targets.add(uplink);
            for (Object client : clients) {
                if (connGreeted(client)) targets.add(client);
            }
            if (targets.isEmpty()) return;
            for (String[] entry : queue) {
                char type = entry[1].isEmpty()
                        ? 'D' : entry[1].charAt(0);
                byte[] payload = Base64.decode(entry[2],
                        Base64.NO_WRAP);
                Object packet = makePacket(type, payload);
                if (packet == null) continue;
                for (Object target : targets) {
                    sendToConn(target, packet);
                }
            }
            prefs(context).edit().putString(KEY_QUEUE, "")
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    private static void diag(Context context, String line) {
        try {
            if (line.equals(lastForwardDiag)) return;
            lastForwardDiag = line;
            Class<?> mesh = Class.forName(
                    "app.control.launcher.MeshInternet");
            Method diag = mesh.getMethod("diag", Context.class,
                    String.class);
            diag.invoke(null, context, line);
        } catch (Throwable ignored) {
        }
    }
}
