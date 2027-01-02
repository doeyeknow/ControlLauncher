package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.PowerManager;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.json.JSONObject;
import org.webrtc.DataChannel;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;

/**
 * 3.388 WebRTC datachannel notify:
 * instant SMS job/status/inbox wake
 * hints between Control and consenting
 * gateways. Relay brokers presence +
 * signaling only (POST
 * /v1/sms/notify/presence|signal, GET
 * /v1/sms/notify/inbox); it never
 * terminates the datachannel and hints
 * carry NO message content -- a hint
 * only says "go look", authoritative
 * state comes from the signed pool
 * endpoints (SmsGateway386.pollNowForce
 * on any hint). Outbound: after a pool
 * job posts, open channels get
 * {type:sms_notify,event:job}; with no
 * channel up, a relayed kind=notify
 * signal is the fallback hint.
 *
 * Battery/background ceilings: channel
 * only while the SMS gateway is active
 * AND (screen on, charging, or a pool
 * job is pending); presence heartbeat
 * ~40s in that state only, offers to at
 * most 4 gateways, one channel per
 * peer, idle channels closed after
 * 5 min screen-off with nothing
 * pending, reconnect backoff 30s-5min,
 * no wakelock held for the channel.
 * Android Doze/standby/OEM killers can
 * kill either process -- then presence
 * lapses and the slow poll (5s queued /
 * 20s idle) plus FCM wake are the
 * fallback, by design. Sending/claiming
 * never gates on a channel existing.
 * Symmetric NAT/CGNAT needs TURN (relay
 * /v1/turn-credentials); STUN-only
 * peers simply fail to connect and
 * polling covers them.
 *
 * Honest seam: if the WebRTC native lib
 * is unavailable on this device/build,
 * state says so and everything falls
 * back to slow poll; same when the
 * relay notify endpoints 404 (not
 * deployed yet).
 * Marker sms-notify-webrtc-3.388.
 */
public final class SmsNotify388 {

    public static final String MARKER =
            "sms-notify-webrtc-3.388";
    private static final int MAX_PEERS = 4;
    private static final long HEARTBEAT_MS =
            40000;
    private static final long SIGNAL_POLL_MS =
            5000;
    private static final long IDLE_CLOSE_MS =
            5L * 60 * 1000;
    private static final long NOTIFY_MIN_MS =
            10000;

    private static final class Peer {
        String pubkey = "";
        String sessionId = "";
        PeerConnection pc;
        DataChannel dc;
        long startedAt;
        long lastHintAt;
        volatile boolean open;
    }

    private static final Map<String, Peer>
            PEERS = new HashMap<>();
    private static final Map<String, Long>
            FAILED_AT = new HashMap<>();
    private static PeerConnectionFactory
            factory;
    private static List<PeerConnection
            .IceServer> iceServers;
    private static volatile String state =
            "not started (slow poll)";
    private static volatile boolean
            libUnavailable;
    private static volatile long lastTickMs;
    private static volatile long lastPresenceMs;
    private static volatile long backoffUntilMs;
    private static volatile long backoffMs =
            30000;
    private static volatile long signalCursor;
    private static volatile long lastNotifyMs;
    private static volatile long lastHintMs;
    private static volatile String lastHint = "";
    private static final List<String>
            KNOWN_GATEWAYS = new ArrayList<>();

    private SmsNotify388() {
    }

    public static String statusLine(
            Context ctx) {
        int open = 0;
        synchronized (PEERS) {
            for (Peer p : PEERS.values()) {
                if (p.open) open++;
            }
        }
        return state + " · channels open "
                + open + "/" + MAX_PEERS
                + (lastHintMs > 0
                        ? " · last hint "
                                + lastHint
                        : "")
                + " · fallback slow poll";
    }

    private static boolean screenOn(
            Context ctx) {
        try {
            PowerManager pm = (PowerManager)
                    ctx.getSystemService(
                            Context.POWER_SERVICE);
            return pm != null
                    && pm.isInteractive();
        } catch (Throwable t) {
            return true;
        }
    }

    private static boolean charging(
            Context ctx) {
        try {
            Intent i = ctx.registerReceiver(
                    null, new IntentFilter(
                            Intent
                                    .ACTION_BATTERY_CHANGED));
            int st = i == null ? -1
                    : i.getIntExtra("status",
                            -1);
            return st == 2 || st == 5;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Bounded, battery-gated keep-warm.
     *  Called from the gateway poll loop;
     *  cheap when throttled/paused. */
    public static void ensure(Context ctx) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null) return;
        if (!SmsGateway386.active(app)) {
            closeAll("gateway off");
            return;
        }
        if (libUnavailable) {
            state = "WebRTC lib unavailable "
                    + "on this device/build";
            return;
        }
        boolean pending = SmsGateway386
                .poolPendingCount(app) > 0;
        if (!screenOn(app) && !charging(app)
                && !pending) {
            // Battery ceiling: no heartbeat,
            // no channel held in background.
            closeAll("paused in background "
                    + "(battery)");
            return;
        }
        long now = System.currentTimeMillis();
        if (now < backoffUntilMs) return;
        boolean connecting;
        synchronized (PEERS) {
            connecting = !PEERS.isEmpty();
        }
        long wait = connecting
                ? SIGNAL_POLL_MS
                : HEARTBEAT_MS;
        if (now - lastTickMs < wait) return;
        lastTickMs = now;
        new Thread(() -> tick(app, pending),
                "sms-notify").start();
    }

    private static void tick(Context app,
            boolean pending) {
        try {
            RelayCore core =
                    RelayClient.core(app);
            core.register();
            // Signal inbox first: answers/ICE
            // for offers already out, plus
            // relayed notify hints.
            Map<String, Object> inbox = core
                    .smsNotifyInbox(
                            signalCursor);
            for (Object o : RelayJson.arr(
                    inbox.get("signals"))) {
                Map<String, Object> m =
                        RelayJson.obj(o);
                signalCursor = Math.max(
                        signalCursor,
                        RelayJson.lng(m, "seq",
                                signalCursor));
                handleSignal(app, m);
            }
            long next = RelayJson.lng(inbox,
                    "nextSince", 0);
            if (next > signalCursor) {
                signalCursor = next;
            }
            // Presence heartbeat + gateway
            // list, ~40s.
            long now =
                    System.currentTimeMillis();
            if (now - lastPresenceMs
                    >= HEARTBEAT_MS) {
                lastPresenceMs = now;
                Map<String, Object> pres =
                        core.smsNotifyPresence(
                                "control");
                synchronized (KNOWN_GATEWAYS) {
                    KNOWN_GATEWAYS.clear();
                    for (Object o : RelayJson
                            .arr(pres.get(
                                    "gateways"))) {
                        String pub = RelayJson
                                .str(RelayJson
                                        .obj(o),
                                        "pubkey");
                        if (!pub.isEmpty()) {
                            KNOWN_GATEWAYS
                                    .add(pub);
                        }
                    }
                }
            }
            // Offer to a bounded few.
            List<String> gateways;
            synchronized (KNOWN_GATEWAYS) {
                gateways = new ArrayList<>(
                        KNOWN_GATEWAYS);
            }
            for (String pub : gateways) {
                synchronized (PEERS) {
                    if (PEERS.size()
                            >= MAX_PEERS) {
                        break;
                    }
                    if (PEERS.containsKey(pub)) {
                        continue;
                    }
                }
                Long failed =
                        FAILED_AT.get(pub);
                if (failed != null
                        && now - failed
                                < backoffMs) {
                    continue;
                }
                offer(app, core, pub);
            }
            // Idle close: screen off, nothing
            // pending, channel old.
            if (!screenOn(app) && !pending) {
                List<Peer> stale =
                        new ArrayList<>();
                synchronized (PEERS) {
                    for (Peer p : PEERS
                            .values()) {
                        if (now - p.startedAt
                                > IDLE_CLOSE_MS) {
                            stale.add(p);
                        }
                    }
                }
                for (Peer p : stale) {
                    closePeer(p, "idle");
                }
            }
            backoffMs = 30000;
            int open = 0;
            synchronized (PEERS) {
                for (Peer p : PEERS.values()) {
                    if (p.open) open++;
                }
            }
            state = open > 0
                    ? "datachannel up"
                    : gateways.isEmpty()
                            ? "no gateway online "
                                    + "(presence)"
                            : "connecting to "
                                    + "gateway";
        } catch (Throwable t) {
            if (t instanceof RelayCore
                    .RelayException
                    && ((RelayCore
                            .RelayException) t)
                            .http == 404) {
                state = "relay notify endpoint "
                        + "not deployed yet";
                backoffUntilMs = System
                        .currentTimeMillis()
                        + 5L * 60 * 1000;
            } else {
                state = "notify unreachable: "
                        + t.getMessage();
                backoffUntilMs = System
                        .currentTimeMillis()
                        + backoffMs;
                backoffMs = Math.min(
                        backoffMs * 2,
                        5L * 60 * 1000);
            }
            StartupGuard.breadcrumb(app,
                    MARKER + " " + state);
        }
    }

    private static synchronized void
            ensureFactory(Context app)
                    throws Exception {
        if (factory != null
                && iceServers != null) {
            return;
        }
        try {
            PeerConnectionFactory.initialize(
                    PeerConnectionFactory
                            .InitializationOptions
                            .builder(app)
                            .createInitializationOptions());
            factory = PeerConnectionFactory
                    .builder()
                    .createPeerConnectionFactory();
        } catch (Throwable t) {
            // Honest seam: no native lib.
            libUnavailable = true;
            throw new Exception(
                    "WebRTC lib unavailable: "
                            + t);
        }
        iceServers = new ArrayList<>();
        for (RelayCore.IceServer s
                : RelayClient.core(app)
                        .iceServers()) {
            PeerConnection.IceServer.Builder b =
                    PeerConnection.IceServer
                            .builder(s.urls);
            if (s.username != null
                    && !s.username.isEmpty()) {
                b.setUsername(s.username);
            }
            if (s.credential != null
                    && !s.credential.isEmpty()) {
                b.setPassword(s.credential);
            }
            iceServers.add(
                    b.createIceServer());
        }
    }

    private static void offer(Context app,
            RelayCore core, String pubkey) {
        try {
            ensureFactory(app);
        } catch (Throwable t) {
            state = "WebRTC lib unavailable "
                    + "on this device/build";
            StartupGuard.breadcrumb(app,
                    MARKER + " " + state);
            return;
        }
        final Peer peer = new Peer();
        peer.pubkey = pubkey;
        peer.sessionId = UUID.randomUUID()
                .toString();
        peer.startedAt =
                System.currentTimeMillis();
        PeerConnection.RTCConfiguration cfg =
                new PeerConnection
                        .RTCConfiguration(
                                iceServers);
        cfg.sdpSemantics = PeerConnection
                .SdpSemantics.UNIFIED_PLAN;
        peer.pc = factory.createPeerConnection(
                cfg,
                new PeerConnection.Observer() {
                    public void onSignalingChange(
                            PeerConnection
                                    .SignalingState s) {
                    }

                    public void
                            onIceConnectionChange(
                                    PeerConnection
                                            .IceConnectionState s) {
                    }

                    public void
                            onIceConnectionReceivingChange(
                                    boolean receiving) {
                    }

                    public void
                            onIceGatheringChange(
                                    PeerConnection
                                            .IceGatheringState s) {
                    }

                    public void onIceCandidate(
                            IceCandidate c) {
                        try {
                            JSONObject o =
                                    new JSONObject();
                            o.put("candidate",
                                    c.sdp);
                            o.put("sdpMid",
                                    c.sdpMid);
                            o.put("sdpMLineIndex",
                                    c.sdpMLineIndex);
                            core.smsNotifySignal(
                                    peer.sessionId,
                                    peer.pubkey,
                                    "ice",
                                    o.toString());
                        } catch (Throwable t) {
                        }
                    }

                    public void
                            onIceCandidatesRemoved(
                                    IceCandidate[] c) {
                    }

                    public void onAddStream(
                            org.webrtc
                                    .MediaStream s) {
                    }

                    public void onRemoveStream(
                            org.webrtc
                                    .MediaStream s) {
                    }

                    public void onDataChannel(
                            DataChannel dc) {
                        bindChannel(app, peer,
                                dc);
                    }

                    public void
                            onRenegotiationNeeded() {
                    }

                    public void onAddTrack(
                            RtpReceiver r,
                            org.webrtc
                                    .MediaStream[] s) {
                    }

                    public void onConnectionChange(
                            PeerConnection
                                    .PeerConnectionState s) {
                        if (s == PeerConnection
                                .PeerConnectionState
                                .FAILED
                                || s == PeerConnection
                                        .PeerConnectionState
                                        .CLOSED) {
                            FAILED_AT.put(
                                    peer.pubkey,
                                    System
                                            .currentTimeMillis());
                            closePeer(peer,
                                    "connection "
                                            + s);
                        }
                    }
                });
        if (peer.pc == null) {
            FAILED_AT.put(pubkey, System
                    .currentTimeMillis());
            return;
        }
        peer.dc = peer.pc.createDataChannel(
                "control-sms-notify",
                new DataChannel.Init());
        if (peer.dc != null) {
            bindChannel(app, peer, peer.dc);
        }
        synchronized (PEERS) {
            PEERS.put(pubkey, peer);
        }
        peer.pc.createOffer(new SdpObserver() {
            public void onCreateSuccess(
                    SessionDescription sdp) {
                peer.pc.setLocalDescription(
                        new SdpObserver() {
                            public void
                                    onCreateSuccess(
                                            SessionDescription s) {
                            }

                            public void
                                    onSetSuccess() {
                                try {
                                    JSONObject o =
                                            new JSONObject();
                                    o.put("type",
                                            "offer");
                                    o.put("sdp",
                                            sdp.description);
                                    core.smsNotifySignal(
                                            peer.sessionId,
                                            peer.pubkey,
                                            "offer",
                                            o.toString());
                                    StartupGuard
                                            .breadcrumb(
                                                    app,
                                                    MARKER
                                                            + " offer to gateway");
                                } catch (Throwable t) {
                                    closePeer(peer,
                                            "offer signal failed");
                                }
                            }

                            public void
                                    onCreateFailure(
                                            String e) {
                            }

                            public void
                                    onSetFailure(
                                            String e) {
                                closePeer(peer,
                                        "setLocal failed");
                            }
                        }, sdp);
            }

            public void onSetSuccess() {
            }

            public void onCreateFailure(
                    String e) {
                closePeer(peer,
                        "createOffer failed");
            }

            public void onSetFailure(String e) {
            }
        }, new MediaConstraints());
    }

    private static void bindChannel(
            Context app, Peer peer,
            DataChannel dc) {
        peer.dc = dc;
        dc.registerObserver(
                new DataChannel.Observer() {
                    public void
                            onBufferedAmountChange(
                                    long amount) {
                    }

                    public void onStateChange() {
                        peer.open = dc.state()
                                == DataChannel
                                        .State.OPEN;
                        if (peer.open) {
                            state = "datachannel up";
                            StartupGuard
                                    .breadcrumb(
                                            app,
                                            MARKER
                                                    + " channel open");
                            // Catch up at once:
                            // anything queued
                            // while connecting.
                            SmsGateway386
                                    .pollNowForce(
                                            app);
                        }
                    }

                    public void onMessage(
                            DataChannel
                                    .Buffer buffer) {
                        try {
                            ByteBuffer data =
                                    buffer.data;
                            byte[] bytes =
                                    new byte[data
                                            .remaining()];
                            data.get(bytes);
                            onHint(app, new String(
                                    bytes,
                                    StandardCharsets
                                            .UTF_8));
                        } catch (Throwable t) {
                        }
                    }
                });
    }

    /** Any hint (job/status/inbox/reply)
     *  = poll the signed endpoints now.
     *  Content is never carried/trusted. */
    private static void onHint(Context app,
            String payload) {
        String event = "inbox";
        try {
            JSONObject o =
                    new JSONObject(payload);
            String e = o.optString("event",
                    o.optString("kind", ""));
            if (!e.isEmpty()) event = e;
        } catch (Throwable t) {
            if (payload != null
                    && !payload.trim()
                            .isEmpty()) {
                event = payload.trim();
            }
        }
        lastHint = event;
        lastHintMs =
                System.currentTimeMillis();
        StartupGuard.breadcrumb(app, MARKER
                + " hint " + event
                + " -> instant poll");
        SmsGateway386.pollNowForce(app);
    }

    private static void handleSignal(
            Context app,
            Map<String, Object> m) {
        String kind = RelayJson.str(m, "kind");
        String from = RelayJson.str(m, "from");
        String sessionId = RelayJson.str(m,
                "sessionId");
        String payload = RelayJson.str(m,
                "payload");
        if ("notify".equals(kind)) {
            onHint(app, payload);
            return;
        }
        Peer peer;
        synchronized (PEERS) {
            peer = PEERS.get(from);
        }
        if (peer == null || peer.pc == null
                || (!sessionId.isEmpty()
                        && !sessionId.equals(
                                peer.sessionId))) {
            return;
        }
        try {
            if ("answer".equals(kind)) {
                String sdp = payload;
                try {
                    JSONObject o = new JSONObject(
                            payload);
                    sdp = o.optString("sdp",
                            payload);
                } catch (Throwable t) {
                }
                peer.pc.setRemoteDescription(
                        new SdpObserver() {
                            public void
                                    onCreateSuccess(
                                            SessionDescription s) {
                            }

                            public void
                                    onSetSuccess() {
                            }

                            public void
                                    onCreateFailure(
                                            String e) {
                            }

                            public void
                                    onSetFailure(
                                            String e) {
                                closePeer(peer,
                                        "setRemote failed");
                            }
                        },
                        new SessionDescription(
                                SessionDescription
                                        .Type.ANSWER,
                                sdp));
            } else if ("ice".equals(kind)) {
                JSONObject o =
                        new JSONObject(payload);
                JSONObject ice = o.optJSONObject(
                        "ice");
                if (ice != null) o = ice;
                peer.pc.addIceCandidate(
                        new IceCandidate(
                                o.optString(
                                        "sdpMid"),
                                o.optInt(
                                        "sdpMLineIndex",
                                        0),
                                o.optString(
                                        "candidate")));
            } else if ("bye".equals(kind)) {
                closePeer(peer, "bye");
            }
        } catch (Throwable t) {
            StartupGuard.breadcrumb(app,
                    MARKER + " signal " + kind
                            + " bad " + t);
        }
    }

    /** Outbound instant wake after a pool
     *  job posts: datachannel hint to open
     *  peers, else relayed notify signal
     *  to known gateways. No content. */
    public static void notifyJob(Context ctx) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null) return;
        long now = System.currentTimeMillis();
        if (now - lastNotifyMs
                < NOTIFY_MIN_MS) {
            return;
        }
        lastNotifyMs = now;
        ensure(app);
        new Thread(() -> {
            String hint = "{\"type\":"
                    + "\"sms_notify\","
                    + "\"event\":\"job\","
                    + "\"ts\":" + now + "}";
            boolean sent = false;
            List<Peer> peers;
            synchronized (PEERS) {
                peers = new ArrayList<>(
                        PEERS.values());
            }
            for (Peer p : peers) {
                if (p.open && p.dc != null) {
                    try {
                        p.dc.send(
                                new DataChannel
                                        .Buffer(
                                                ByteBuffer
                                                        .wrap(hint
                                                                .getBytes(
                                                                        StandardCharsets.UTF_8)),
                                                false));
                        sent = true;
                    } catch (Throwable t) {
                    }
                }
            }
            if (sent) {
                StartupGuard.breadcrumb(app,
                        MARKER + " job hint "
                                + "sent (datachannel)");
                return;
            }
            // Fallback: relayed notify hint.
            try {
                List<String> gateways;
                synchronized (KNOWN_GATEWAYS) {
                    gateways = new ArrayList<>(
                            KNOWN_GATEWAYS);
                }
                RelayCore core =
                        RelayClient.core(app);
                int n = 0;
                for (String pub : gateways) {
                    if (n++ >= MAX_PEERS) break;
                    core.smsNotifySignal(
                            "sms-notify", pub,
                            "notify", hint);
                }
                if (n > 0) {
                    StartupGuard.breadcrumb(
                            app, MARKER
                                    + " job hint "
                                    + "relayed to "
                                    + n
                                    + " gateway(s)");
                }
            } catch (Throwable t) {
                // Slow poll covers it.
            }
        }, "sms-notify-job").start();
    }

    private static void closePeer(Peer peer,
            String why) {
        synchronized (PEERS) {
            PEERS.remove(peer.pubkey, peer);
        }
        peer.open = false;
        try {
            if (peer.dc != null) {
                peer.dc.close();
            }
        } catch (Throwable t) {
        }
        try {
            if (peer.pc != null) {
                peer.pc.close();
            }
        } catch (Throwable t) {
        }
    }

    private static void closeAll(String why) {
        List<Peer> peers;
        synchronized (PEERS) {
            if (PEERS.isEmpty()) {
                state = why;
                return;
            }
            peers = new ArrayList<>(
                    PEERS.values());
        }
        for (Peer p : peers) {
            closePeer(p, why);
        }
        state = why;
    }
}
