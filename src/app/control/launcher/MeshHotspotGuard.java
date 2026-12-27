/* M1 provenance: exact-patch-java. Verbatim from patches/src/MeshHotspotGuard.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.net.wifi.p2p.WifiP2pConfig;
import android.net.wifi.p2p.WifiP2pManager;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Enumeration;
import java.util.Random;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Hotspot/mesh loop fix (3.160, Tim: "it sets up many
 * different hotspots and I think the mesh is setting up a
 * failing hotspot" / "or doesn't provide the password to
 * the mesh" / "I want the mesh to share over its own
 * protocol that can share its wifi connection or mobile
 * data connection").
 *
 * Design (see HOTSPOT-MESH-REVIEW.md section 1):
 * - Mesh internet sharing is ON by default (mesh_share;
 *   Tim, 3.161: "Mesh share is on default"). The pref
 *   was dead before 3.160; an explicit toggle-off is
 *   persisted and respected. Mobile-data sharing stays
 *   a separate metered opt-in, default OFF.
 * - Sharing runs over Control's own protocol first:
 *   GatewayRelay SOCKS5 + UDP announce on the LAN /
 *   mesh interface, client NatVpnService TUN. That road
 *   shares whichever upstream the host has (validated
 *   Wi-Fi or mobile data; cellular needs its own opt-in
 *   because it is metered). A Wi-Fi Direct group is
 *   only a last-resort transport when peers have no
 *   common network: when a LAN address exists, group
 *   creation is deferred (LAN-first grace) so same-LAN
 *   peers connect over the protocol with no AP at all.
 * - One arbitrator for AP ownership: mesh group creation
 *   is refused while a manual LocalOnlyHotspot
 *   (Psiphon/file/app share) or a Walkie group is
 *   active, while Wi-Fi is off, or while another group
 *   attempt is in flight. Starting a manual hotspot
 *   pauses (removes) a mesh-created group; mesh does
 *   not recreate it until the manual hotspot stops.
 *   Failure backoff doubles 15s -> 300s cap, reset on
 *   success or upstream change.
 * - Fixed persisted group credentials: SSID/passphrase
 *   generated once, stored in private prefs, reused via
 *   WifiP2pConfig.Builder.setNetworkName/setPassphrase
 *   (API 29+), advertised consistently in DNS-SD TXT.
 *   The passphrase is deliberately NOT put in the UDP
 *   broadcast announce (whole-LAN plaintext); the SSID
 *   is, so LAN peers can identify the gateway group.
 *   API 26-28 cannot set group credentials; the actual
 *   Android-generated credentials are persisted and
 *   advertised truthfully instead (SSID may still churn
 *   on those versions — stated ceiling).
 * - Client credentials are bound to the gateway peer,
 *   timestamped, expired on join failure or age, and
 *   re-discovered; retries back off and are bounded per
 *   credential fingerprint instead of retrying a stale
 *   password every 15s forever. Stored-peer WPS connect
 *   fetches TXT credentials first.
 * - Walkie group ownership is tracked; stopLocalSessions
 *   removes a Walkie-created/joined group (never a
 *   mesh-owned one). Walkie host uses fixed persisted
 *   credentials and the join sound carries SSID +
 *   passphrase (payload extension; older decoders reject
 *   the extended payload — see AUDIT). Without
 *   credentials the join UI states explicitly that it
 *   is waiting for the owner to accept.
 * - Gateway use requires a known contact by default
 *   (mesh_gateway_known_only, default ON): the SOCKS
 *   gateway previously accepted any self-generated
 *   Ed25519 key. Exchange contact cards first, or turn
 *   the switch off in the mesh panel.
 *
 * Reflection for original classes keeps this drop-in
 * free of compile-time stubs. All entry points are
 * guarded and never throw into callers.
 */
public final class MeshHotspotGuard {

    static final String PREFS = "control_prefs";
    static final String KEY_SHARE = "mesh_share";
    static final String KEY_SHARE_CELLULAR = "mesh_share_cellular";
    static final String KEY_KNOWN_ONLY = "mesh_gateway_known_only";
    static final String KEY_GROUP_SSID = "mesh_group_ssid";
    static final String KEY_GROUP_PASS = "mesh_group_pass";
    static final String KEY_WALKIE_SSID = "walkie_group_ssid";
    static final String KEY_WALKIE_PASS = "walkie_group_pass";

    // 3.267 (Tim): mesh AP renamed ControlMesh, password
    // shared so other devices can join, test whether the
    // mesh AP satisfies the wireless-debugging Wi-Fi
    // check, and no hotspot popup/dialog about turning
    // Wi-Fi off. A Wi-Fi Direct group SSID must start
    // DIRECT- (Android enforces it), so the P2P group is
    // DIRECT-ControlMesh; the exact ControlMesh name is
    // a configured LocalOnlyHotspot (SoftApConfiguration
    // road PsiphonShare already uses, API 30+), which
    // starts with no dialog and never turns station
    // Wi-Fi off. Same persisted passphrase for both.
    public static final String MESH_AP_SSID = "ControlMesh";
    public static final String MESH_P2P_SSID =
            "DIRECT-ControlMesh";
    static final String MARKER_267 = "mesh-ap-3.267";
    static final long AP_RETRY_MS = 60000L;

    static final long GROUP_GAP_MIN_MS = 15000L;
    static final long GROUP_GAP_MAX_MS = 300000L;
    static final long IN_FLIGHT_STALE_MS = 30000L;
    static final long LAN_FIRST_GRACE_MS = 25000L;
    static final long CLIENT_CRED_TTL_MS = 10L * 60L * 1000L;
    static final int CLIENT_MAX_FAILURES = 5;

    private static final char[] PASS_ALPHABET =
            "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"
                    .toCharArray();

    // --- arbitration state ---
    private static String lohsOwner;
    private static boolean walkieActive;
    private static boolean walkieOwned;
    private static boolean walkieJoined;
    private static boolean walkiePendingHost;
    private static boolean groupInFlight;
    private static long groupInFlightSince;
    private static long lastGroupAttempt;
    private static long groupGapMs = GROUP_GAP_MIN_MS;
    private static int groupFailures;
    private static long shareSince;
    private static String lastUpstream = "";
    private static WeakReference<Object> meshServiceRef;
    private static WeakReference<Context> appContextRef;
    private static String lastDiag = "";

    // --- ControlMesh AP state (3.267) ---
    private static Object meshApReservation;
    private static boolean meshApUp;
    private static boolean meshApInFlight;
    private static long meshApInFlightSince;
    private static long meshApLastFailureAt;
    private static String meshApActualSsid;
    private static String meshApActualPass;
    private static int lastAdbWifi = -1;
    private static long lastApDiagAt;

    // --- client credential state ---
    private static String clientPeer;
    private static String clientSsid;
    private static String clientPass;
    private static long clientCredAt;
    private static int clientFailures;
    private static long clientLastFailureAt;
    private static String clientFailedFingerprint = "";
    private static long lastCredDiscoveryAt;
    private static String lastGatewayName = "";
    private static String lastGatewayTransport = "";
    private static String lastGatewayPub = "";
    private static long lastGatewayHeardAt;
    private static String lastRelayTransport = "";
    private static long lastRelayWakeAt;
    private static String lastGatewayAddress = "";
    private static int lastGatewayPort;
    private static boolean relayQueueFlushing;

    // --- UI switch refs ---
    private static Switch shareSwitch;
    private static Switch cellularSwitch;
    private static Switch knownOnlySwitch;
    private static boolean syncingSwitches;

    private MeshHotspotGuard() {
    }

    // --------------------------------------------------
    // Pure logic (harness-tested)
    // --------------------------------------------------

    /** Default ON (3.161): no pref = on; explicit off wins. */
    public static boolean shareOnValue(Boolean pref) {
        return pref == null || pref.booleanValue();
    }

    public static long nextBackoff(long gapMs) {
        long next = gapMs <= 0 ? GROUP_GAP_MIN_MS : gapMs * 2L;
        return Math.min(GROUP_GAP_MAX_MS, Math.max(GROUP_GAP_MIN_MS, next));
    }

    public static long joinGapForFailures(int failures) {
        long gap = GROUP_GAP_MIN_MS;
        for (int i = 0; i < failures; i++) {
            gap = nextBackoff(gap);
        }
        return gap;
    }

    public static String credFingerprint(String ssid, String pass) {
        if (ssid == null || pass == null) return "";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((ssid + "\n" + pass).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(String.format("%02x", digest[i] & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            return ssid;
        }
    }

    /**
     * Stored client credentials are usable only while fresh,
     * present, and not repeatedly rejected. A fingerprint
     * that already failed CLIENT_MAX_FAILURES times stays
     * unusable until different credentials are discovered.
     */
    public static boolean credsUsable(String ssid, String pass,
                                      long receivedAt, long now,
                                      int failures,
                                      String failedFingerprint,
                                      long lastFailureAt) {
        if (ssid == null || pass == null || ssid.isEmpty()
                || pass.isEmpty()) {
            return false;
        }
        if (receivedAt <= 0 || now - receivedAt > CLIENT_CRED_TTL_MS) {
            return false;
        }
        if (failures >= CLIENT_MAX_FAILURES
                && credFingerprint(ssid, pass).equals(failedFingerprint)
                && now - lastFailureAt < 5L * 60L * 1000L) {
            return false;
        }
        return true;
    }

    /**
     * Arbitration decision for creating the mesh P2P group.
     * Returns "ok" or the refusal reason.
     */
    public static String arbitrationDecision(boolean shareOn,
                                             boolean wifiOn,
                                             boolean manualHotspot,
                                             boolean walkie,
                                             boolean inFlight,
                                             boolean upstreamOk,
                                             boolean lanFirstDefer,
                                             long now,
                                             long lastAttempt,
                                             long gapMs) {
        if (!shareOn) return "sharing off";
        if (!wifiOn) return "wi-fi off";
        if (manualHotspot) return "manual hotspot active";
        if (walkie) return "walkie group active";
        if (inFlight) return "group attempt in flight";
        if (!upstreamOk) return "no shareable upstream";
        if (lanFirstDefer) return "lan-first grace";
        if (lastAttempt > 0 && now - lastAttempt < gapMs) {
            return "backoff";
        }
        return "ok";
    }

    /**
     * Upstream sharing policy: Wi-Fi/ethernet share when
     * sharing is on; cellular (mobile data) additionally
     * needs the metered opt-in. No upstream = no share.
     */
    public static boolean upstreamShareAllowed(String upstreamType,
                                               boolean cellularOptIn) {
        if ("wifi".equals(upstreamType)
                || "ethernet".equals(upstreamType)) {
            return true;
        }
        if ("cellular".equals(upstreamType)) {
            return cellularOptIn;
        }
        return false;
    }

    /**
     * Relay transport selection: direct internet first,
     * then the mesh gateway (relay HTTPS rides the mesh
     * NAT/SOCKS road to the host's upstream), then wake
     * the mesh client when a gateway is heard, else
     * offline store-and-forward.
     */
    public static String relayTransport(String upstreamType,
                                        boolean natOn,
                                        boolean gatewayHeard) {
        if (upstreamType != null && !"none".equals(upstreamType)) {
            return "direct-" + upstreamType;
        }
        if (natOn) return "mesh-gateway";
        if (gatewayHeard) return "mesh-waking";
        return "offline-store";
    }

    public static boolean validGroupSsid(String ssid) {
        return ssid != null && ssid.startsWith("DIRECT-")
                && ssid.length() >= 10 && ssid.length() <= 32;
    }

    public static String generatePassphrase(Random random, int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(PASS_ALPHABET[random.nextInt(PASS_ALPHABET.length)]);
        }
        return sb.toString();
    }

    public static String generateSsid(String tag, Random random) {
        StringBuilder sb = new StringBuilder("DIRECT-");
        sb.append(tag).append('-');
        for (int i = 0; i < 4; i++) {
            sb.append(PASS_ALPHABET[random.nextInt(PASS_ALPHABET.length)]);
        }
        return sb.toString();
    }

    /** 3.267: mesh P2P SSID is fixed, old generated
     *  DIRECT-CL-XXXX names migrate to it. */
    public static String fixedMeshP2pSsid(String stored) {
        return MESH_P2P_SSID;
    }

    /** ControlMesh AP start decision (pure). No dialog
     *  road exists here: refusal is a diag line only,
     *  station Wi-Fi is never turned off. */
    public static String meshApDecision(boolean shareOn,
                                        boolean wifiOn,
                                        boolean manualHotspot,
                                        boolean walkie,
                                        boolean up,
                                        boolean inFlight,
                                        long now,
                                        long lastFailureAt) {
        if (!shareOn) return "sharing off";
        if (!wifiOn) return "wi-fi off";
        if (manualHotspot) return "manual hotspot active";
        if (walkie) return "walkie group active";
        if (up) return "already up";
        if (inFlight) return "start in flight";
        if (lastFailureAt > 0
                && now - lastFailureAt < AP_RETRY_MS) {
            return "retry backoff";
        }
        return "ok";
    }

    /** Wireless-debugging Wi-Fi check verdict (pure):
     *  does the ControlMesh AP alone satisfy it? */
    public static String wifiDebugVerdict(boolean apUp,
                                          boolean stationWifi,
                                          boolean adbWifiOn) {
        if (!apUp) return "ControlMesh AP not up yet";
        if (adbWifiOn && !stationWifi) {
            return "YES - wireless debugging is ON with "
                    + "no station Wi-Fi, only the "
                    + "ControlMesh AP: the AP satisfies "
                    + "the Wi-Fi check";
        }
        if (adbWifiOn) {
            return "wireless debugging ON, but station "
                    + "Wi-Fi is also connected, so the AP "
                    + "test is inconclusive";
        }
        return "wireless debugging still OFF - turn it "
                + "on in Developer options now; if it "
                + "stays on, the ControlMesh AP "
                + "satisfies the Wi-Fi check";
    }

    // --------------------------------------------------
    // Prefs / switches
    // --------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean shareOn(Context context) {
        MeshRouter.noteContext(context);
        try {
            SharedPreferences p = prefs(context);
            if (!p.contains(KEY_SHARE)) return shareOnValue(null);
            return shareOnValue(p.getBoolean(KEY_SHARE, false));
        } catch (Throwable t) {
            return false;
        }
    }

    public static void setShare(Context context, boolean on) {
        try {
            prefs(context).edit().putBoolean(KEY_SHARE, on).apply();
        } catch (Throwable ignored) {
        }
    }

    public static boolean shareCellularOn(Context context) {
        try {
            return prefs(context).getBoolean(KEY_SHARE_CELLULAR, false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void setShareCellular(Context context, boolean on) {
        try {
            prefs(context).edit()
                    .putBoolean(KEY_SHARE_CELLULAR, on).apply();
        } catch (Throwable ignored) {
        }
    }

    public static boolean knownOnlyOn(Context context) {
        try {
            return prefs(context).getBoolean(KEY_KNOWN_ONLY, true);
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setKnownOnly(Context context, boolean on) {
        try {
            prefs(context).edit().putBoolean(KEY_KNOWN_ONLY, on).apply();
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Upstream detection (own-protocol sharing)
    // --------------------------------------------------

    /**
     * Validated internet on a non-VPN network. Excludes the
     * client's own TUN (oscillation in the review) and does
     * not count Psiphon SOCKS alone as internet.
     */
    public static boolean hasValidatedInternet(Context context) {
        return !"none".equals(upstreamType(context));
    }

    /** wifi / cellular / ethernet / other / none (validated, non-VPN). */
    public static String upstreamType(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "none";
            String found = "none";
            for (Network network : cm.getAllNetworks()) {
                NetworkCapabilities caps =
                        cm.getNetworkCapabilities(network);
                if (caps == null) continue;
                if (!caps.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        || !caps.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    continue;
                }
                if (caps.hasTransport(
                        NetworkCapabilities.TRANSPORT_VPN)) {
                    continue;
                }
                if (caps.hasTransport(
                        NetworkCapabilities.TRANSPORT_WIFI)) {
                    return "wifi";
                }
                if (caps.hasTransport(
                        NetworkCapabilities.TRANSPORT_CELLULAR)) {
                    found = "cellular";
                } else if (caps.hasTransport(
                        NetworkCapabilities.TRANSPORT_ETHERNET)) {
                    if ("none".equals(found)) found = "ethernet";
                } else if ("none".equals(found)) {
                    found = "other";
                }
            }
            return found;
        } catch (Throwable t) {
            return "none";
        }
    }

    public static boolean upstreamMetered(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            for (Network network : cm.getAllNetworks()) {
                NetworkCapabilities caps =
                        cm.getNetworkCapabilities(network);
                if (caps == null
                        || caps.hasTransport(
                        NetworkCapabilities.TRANSPORT_VPN)
                        || !caps.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    continue;
                }
                if (!caps.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Sharing branch gate: upstream present + policy allows it. */
    public static boolean shareUpstreamOk(Context context) {
        try {
            return upstreamShareAllowed(upstreamType(context),
                    shareCellularOn(context));
        } catch (Throwable t) {
            return false;
        }
    }

    public static String upstreamDiag(Context context) {
        String type = upstreamType(context);
        StringBuilder sb = new StringBuilder("Mesh upstream: ");
        sb.append(type);
        if (upstreamMetered(context)) sb.append(" (metered)");
        sb.append(", sharing=").append(shareOn(context) ? "on" : "off");
        if ("cellular".equals(type) && !shareCellularOn(context)) {
            sb.append(" — mobile-data sharing is off (metered opt-in "
                    + "in Mesh internet panel), so nothing is shared");
        }
        sb.append(". Transport: own protocol (gateway SOCKS5 / "
                + "announce) first; Wi-Fi Direct group only as "
                + "last resort.");
        return sb.toString();
    }

    private static boolean hasLanAddress() {
        try {
            Enumeration<NetworkInterface> ifaces =
                    NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface iface = ifaces.nextElement();
                if (!iface.isUp() || iface.isLoopback()) continue;
                String name = iface.getName();
                if (name == null || !name.startsWith("wlan")) continue;
                Enumeration<InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address
                            && !addr.isLoopbackAddress()) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean wifiOn(Context context) {
        try {
            WifiManager wm = (WifiManager) context
                    .getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    // --------------------------------------------------
    // Service registration / reconcile hook
    // --------------------------------------------------

    public static void registerService(Object service) {
        try {
            meshServiceRef = new WeakReference<Object>(service);
            if (service instanceof Context) {
                appContextRef = new WeakReference<Context>(
                        ((Context) service).getApplicationContext());
            }
        } catch (Throwable ignored) {
        }
    }

    public static void unregisterService(Object service) {
        try {
            if (meshServiceRef != null
                    && meshServiceRef.get() == service) {
                meshServiceRef = null;
            }
            groupInFlight = false;
            shareSince = 0;
        } catch (Throwable ignored) {
        }
    }

    /** Called at the top of MeshInternetService.reconcileLocked. */
    public static void onReconcile(Object service) {
        try {
            registerService(service);
            Context context = (Context) service;
            long now = System.currentTimeMillis();
            boolean share = shareOn(context);
            if (share && shareSince == 0) shareSince = now;
            if (!share) {
                shareSince = 0;
                stopMeshGroup(service);
                stopMeshAp(context, "sharing off");
            } else {
                // 3.267: ControlMesh AP up whenever mesh
                // sharing is on, upstream or not (Tim:
                // no-Wi-Fi wireless-debugging test, other
                // devices join with the shared password).
                ensureMeshAp(context);
                watchAdbWifi(context);
                broadcastMeshPasswordOverRelay(context);
                ensureBluetoothRelay(context);
            }
            String upstream = upstreamType(context);
            if (!upstream.equals(lastUpstream)) {
                boolean first = lastUpstream.isEmpty();
                lastUpstream = upstream;
                if (!first) {
                    // Upstream switch (e.g. Wi-Fi -> mobile data):
                    // keep group/relay sessions where possible,
                    // just clear group-creation backoff.
                    resetGroupBackoff();
                    if (!"none".equals(upstream) || natOn(context)) {
                        flushRelayQueues(context);
                    }
                }
                diag(context, upstreamDiag(context));
            }
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Arbitration
    // --------------------------------------------------

    public static void lohsStarted(String owner) {
        try {
            lohsOwner = owner;
            // Manual hotspot wins: pause a mesh-created group
            // so the two APs don't knock each other down.
            Object service = meshServiceRef == null
                    ? null : meshServiceRef.get();
            if (service != null) {
                stopMeshGroup(service);
                stopMeshAp((Context) service,
                        "manual hotspot took the radio");
            }
        } catch (Throwable ignored) {
        }
    }

    public static void lohsStopped(String owner) {
        try {
            if (owner != null && owner.equals(lohsOwner)) {
                lohsOwner = null;
            }
            resetGroupBackoff();
        } catch (Throwable ignored) {
        }
    }

    public static boolean manualHotspotActive() {
        if (lohsOwner != null) return true;
        try {
            Class<?> psiphon = Class.forName(
                    "app.control.launcher.PsiphonShare");
            Field running = psiphon.getField("running");
            return running.getBoolean(null);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean walkieActive() {
        return walkieActive;
    }

    /**
     * Gate for MeshInternetService.ensureP2pGroup, called
     * after the service's own gap check, before
     * requestConnectionInfo. Sets the in-flight flag when
     * the attempt may proceed.
     */
    public static boolean canAttemptGroup(Object service) {
        try {
            Context context = (Context) service;
            long now = System.currentTimeMillis();
            boolean inFlight = groupInFlight
                    && now - groupInFlightSince < IN_FLIGHT_STALE_MS;
            if (groupInFlight && !inFlight) groupInFlight = false;
            boolean lanDefer = false;
            if (shareSince > 0
                    && now - shareSince < LAN_FIRST_GRACE_MS
                    && hasLanAddress()
                    && relayClientCount(service) == 0
                    && !groupAlreadyFormed(service)) {
                lanDefer = true;
            }
            if (meshApUp) {
                // 3.267: ControlMesh AP is the joinable
                // mesh transport; a P2P group on top
                // would fight it for the radio.
                if (now - lastApDiagAt > 60000L) {
                    lastApDiagAt = now;
                    diag(context, "Gateway: ControlMesh AP "
                            + "is up, Wi-Fi Direct group "
                            + "deferred. Other devices join "
                            + MESH_AP_SSID + " with the "
                            + "password in the Mesh panel.");
                }
                return false;
            }
            String decision = arbitrationDecision(
                    shareOn(context), wifiOn(context),
                    manualHotspotActive(), walkieActive, inFlight,
                    shareUpstreamOk(context), lanDefer,
                    now, lastGroupAttempt, groupGapMs);
            if (!"ok".equals(decision)) {
                if (!"backoff".equals(decision)
                        && !"group attempt in flight".equals(decision)) {
                    diag(context, "Gateway: not creating Wi-Fi Direct "
                            + "group (" + decision + "). Own-protocol "
                            + "sharing over LAN/mesh continues if a "
                            + "peer is reachable.");
                }
                return false;
            }
            groupInFlight = true;
            groupInFlightSince = now;
            lastGroupAttempt = now;
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static int relayClientCount(Object service) {
        try {
            Field clientCount = Class.forName(
                    "app.control.launcher.MeshInternet")
                    .getField("clientCount");
            return clientCount.getInt(null);
        } catch (Throwable t) {
            return 0;
        }
    }

    private static boolean groupAlreadyFormed(Object service) {
        try {
            Object owner = getField(service, "groupOwnerAddr");
            boolean isOwner = Boolean.TRUE.equals(
                    getField(service, "isGroupOwner"));
            return isOwner && owner != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void groupAttemptDone(boolean success) {
        try {
            groupInFlight = false;
            if (success) {
                groupFailures = 0;
                groupGapMs = GROUP_GAP_MIN_MS;
            }
        } catch (Throwable ignored) {
        }
    }

    public static void groupCreated() {
        groupAttemptDone(true);
    }

    public static void groupFailed() {
        try {
            groupInFlight = false;
            groupFailures++;
            groupGapMs = nextBackoff(groupGapMs);
        } catch (Throwable ignored) {
        }
    }

    public static void resetGroupBackoff() {
        try {
            groupGapMs = GROUP_GAP_MIN_MS;
            groupFailures = 0;
        } catch (Throwable ignored) {
        }
    }

    /** Remove the P2P group only if mesh created it. */
    public static void stopMeshGroup(Object service) {
        try {
            if (!Boolean.TRUE.equals(
                    getField(service, "groupCreatedByUs"))) {
                return;
            }
            Object p2p = getField(service, "p2p");
            Object channel = getField(service, "p2pChannel");
            if (p2p != null && channel != null) {
                Method remove = p2p.getClass().getMethod("removeGroup",
                        WifiP2pManager.Channel.class,
                        WifiP2pManager.ActionListener.class);
                remove.invoke(p2p, channel, null);
            }
            setField(service, "groupCreatedByUs", Boolean.FALSE);
            setField(service, "isGroupOwner", Boolean.FALSE);
            groupInFlight = false;
            diag((Context) service, "Gateway: mesh Wi-Fi Direct group "
                    + "removed (sharing off or manual hotspot took "
                    + "the radio).");
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Fixed persisted group credentials
    // --------------------------------------------------

    public static String[] meshCreds(Context context) {
        return creds(context, KEY_GROUP_SSID, KEY_GROUP_PASS, "CL");
    }

    public static String[] walkieCreds(Context context) {
        return creds(context, KEY_WALKIE_SSID, KEY_WALKIE_PASS, "CW");
    }

    private static String[] creds(Context context, String ssidKey,
                                  String passKey, String tag) {
        try {
            SharedPreferences p = prefs(context);
            String ssid = p.getString(ssidKey, null);
            String pass = p.getString(passKey, null);
            SecureRandom random = new SecureRandom();
            boolean changed = false;
            if ("CL".equals(tag)) {
                // 3.267 rename: fixed DIRECT-ControlMesh,
                // migrating any old generated name. The
                // passphrase is kept, so devices that
                // already have it still join.
                if (!MESH_P2P_SSID.equals(ssid)) {
                    ssid = fixedMeshP2pSsid(ssid);
                    changed = true;
                }
            } else if (!validGroupSsid(ssid)) {
                ssid = generateSsid(tag, random);
                changed = true;
            }
            if (pass == null || pass.length() < 8
                    || pass.length() > 63) {
                pass = generatePassphrase(random, 16);
                changed = true;
            }
            if (changed) {
                p.edit().putString(ssidKey, ssid)
                        .putString(passKey, pass).apply();
            }
            return new String[]{ssid, pass};
        } catch (Throwable t) {
            return new String[]{null, null};
        }
    }

    private static void persistCreds(Context context, String ssidKey,
                                     String passKey, String ssid,
                                     String pass) {
        try {
            if (validGroupSsid(ssid) && pass != null
                    && pass.length() >= 8) {
                prefs(context).edit().putString(ssidKey, ssid)
                        .putString(passKey, pass).apply();
            }
        } catch (Throwable ignored) {
        }
    }

    /** Fixed-credential group config, or null below API 29. */
    public static WifiP2pConfig meshGroupConfig(Context context) {
        return groupConfig(meshCreds(context));
    }

    public static WifiP2pConfig walkieGroupConfig(Context context) {
        return groupConfig(walkieCreds(context));
    }

    private static WifiP2pConfig groupConfig(String[] creds) {
        try {
            if (Build.VERSION.SDK_INT < 29 || creds[0] == null
                    || creds[1] == null) {
                return null;
            }
            return new WifiP2pConfig.Builder()
                    .setNetworkName(creds[0])
                    .setPassphrase(creds[1])
                    .enablePersistentMode(true)
                    .build();
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Before advertising: make the service's credential
     * fields the fixed persisted ones (API 29+). Returns
     * true only when both credentials are known, so the
     * TXT record never advertises a hotspot without its
     * password.
     */
    public static boolean applyPersistedCreds(Object service) {
        try {
            Context context = (Context) service;
            if (Build.VERSION.SDK_INT >= 29) {
                String[] creds = meshCreds(context);
                if (creds[0] != null && creds[1] != null) {
                    setField(service, "groupNetworkName", creds[0]);
                    setField(service, "groupPassphrase", creds[1]);
                }
            }
            Object ssid = getField(service, "groupNetworkName");
            Object pass = getField(service, "groupPassphrase");
            boolean groupLive = groupAlreadyFormed(service)
                    || Boolean.TRUE.equals(
                    getField(service, "groupCreatedByUs"));
            return groupLive && ssid != null && pass != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Actual group credentials returned by Android. */
    public static void onGroupCreds(Object service, String ssid,
                                    String pass) {
        try {
            if (ssid == null || pass == null) return;
            Context context = (Context) service;
            String[] stored = meshCreds(context);
            if (!ssid.equals(stored[0]) || !pass.equals(stored[1])) {
                // Android/OEM used different credentials than
                // requested (or API <29 generated them): persist
                // the truth so advertising and the next attempt
                // match reality instead of a stale password.
                persistCreds(context, KEY_GROUP_SSID, KEY_GROUP_PASS,
                        ssid, pass);
                diag(context, "Gateway: group credentials are "
                        + ssid + " (persisted; same SSID/password "
                        + "will be reused).");
            }
        } catch (Throwable ignored) {
        }
    }

    /** SSID for the UDP announce. 3.267: the joinable
     *  ControlMesh AP name when it is up. */
    public static String announceSsid() {
        try {
            Context context = appContextRef == null
                    ? null : appContextRef.get();
            if (context == null || !shareOn(context)) return null;
            return meshApUp ? MESH_AP_SSID
                    : meshCreds(context)[0];
        } catch (Throwable t) {
            return null;
        }
    }

    /** 3.267 (Tim confirmed public broadcast to
     *  everyone): passphrase in the LAN announce, so
     *  any device in range can join ControlMesh. Also
     *  broadcast over relay DM to known contacts and
     *  over Bluetooth to anyone who connects (below);
     *  relay-post forwarding over Bluetooth stays
     *  known-contact gated so it is not an open relay. */
    public static String announcePass() {
        try {
            Context context = appContextRef == null
                    ? null : appContextRef.get();
            if (context == null || !shareOn(context)) return null;
            return meshCreds(context)[1];
        } catch (Throwable t) {
            return null;
        }
    }

    /** Announce receiver hook: store shared credentials
     *  so this device can join the gateway's mesh. */
    public static void onAnnounceCreds(JSONObject json,
                                       String pub) {
        try {
            if (json == null) return;
            String ssid = json.optString("ssid", "");
            String pass = json.optString("pass", "");
            if (!ssid.isEmpty() && !pass.isEmpty()) {
                onClientCreds(pub, ssid, pass);
            }
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Client credential expiry / bounded retry
    // --------------------------------------------------

    public static void onClientCreds(String peer, String ssid,
                                     String pass) {
        try {
            long now = System.currentTimeMillis();
            if (ssid == null || pass == null) {
                // TXT without credentials from the same peer:
                // treat stored credentials as expired rather
                // than retrying them forever.
                if (peer != null && peer.equals(clientPeer)) {
                    clientCredAt = 0;
                }
                return;
            }
            String fingerprint = credFingerprint(ssid, pass);
            if (!fingerprint.equals(
                    credFingerprint(clientSsid, clientPass))
                    || now - clientLastFailureAt > 5L * 60L * 1000L) {
                clientFailures = 0;
            }
            clientPeer = peer;
            clientSsid = ssid;
            clientPass = pass;
            clientCredAt = now;
        } catch (Throwable ignored) {
        }
    }

    public static boolean clientCredsUsable(String ssid, String pass) {
        try {
            return credsUsable(ssid, pass, clientCredAt,
                    System.currentTimeMillis(), clientFailures,
                    clientFailedFingerprint, clientLastFailureAt);
        } catch (Throwable t) {
            return false;
        }
    }

    public static long joinGapMs() {
        return joinGapForFailures(clientFailures);
    }

    public static void onJoinSuccess() {
        clientFailures = 0;
        clientFailedFingerprint = "";
    }

    /** Join failure: expire credentials, back off, re-discover. */
    public static void onJoinFailure(Object service, int reason) {
        try {
            clientFailures++;
            clientLastFailureAt = System.currentTimeMillis();
            clientFailedFingerprint =
                    credFingerprint(clientSsid, clientPass);
            clientCredAt = 0;
            clearServiceCreds(service);
            Context context = (Context) service;
            diag(context, "Client: group join failed (reason " + reason
                    + ") — stored group password expired, "
                    + "re-discovering instead of retrying it. "
                    + "Next attempt in at least "
                    + (joinGapMs() / 1000) + "s"
                    + (clientFailures >= CLIENT_MAX_FAILURES
                    ? "; auto-join paused for these credentials "
                    + "until new ones are discovered." : "."));
            rediscover(service);
        } catch (Throwable ignored) {
        }
    }

    /** Expire whatever the service is holding and re-discover. */
    public static void expireClientCreds(Object service) {
        try {
            clientCredAt = 0;
            clearServiceCreds(service);
            rediscover(service);
        } catch (Throwable ignored) {
        }
    }

    private static void clearServiceCreds(Object service) {
        setField(service, "serviceNetworkName", null);
        setField(service, "servicePassphrase", null);
    }

    private static void rediscover(Object service) {
        lastCredDiscoveryAt = System.currentTimeMillis();
        callPrivate(service, "discoverGatewayServices");
        callPrivate(service, "discoverPeers");
    }

    /**
     * Stored-peer WPS connect gate: fetch TXT credentials
     * first. Returns true only when a discovery round has
     * already happened recently without credentials (older
     * gateway / API limits), so the invitation road remains
     * as fallback instead of the first move.
     */
    public static boolean beforeStoredPeerConnect(Object service,
                                                  String peer) {
        try {
            long now = System.currentTimeMillis();
            if (clientSsid != null && clientPass != null
                    && clientCredsUsable(clientSsid, clientPass)) {
                return false; // caller should use credentials road
            }
            if (now - lastCredDiscoveryAt < 20000L
                    && lastCredDiscoveryAt > 0) {
                return true;
            }
            diag((Context) service, "Client: fetching gateway group "
                    + "credentials before invitation connect.");
            rediscover(service);
            return false;
        } catch (Throwable t) {
            return true;
        }
    }

    public static void onGatewaySeen(String name, String transport,
                                     String pub, String address,
                                     int port) {
        try {
            if (name != null) lastGatewayName = name;
            if (transport != null) lastGatewayTransport = transport;
            if (pub != null) lastGatewayPub = pub;
            if (address != null) lastGatewayAddress = address;
            if (port > 0) lastGatewayPort = port;
            lastGatewayHeardAt = System.currentTimeMillis();
            MeshRouter.learnRoute(
                    name == null || name.isEmpty()
                            ? "gateway" : name,
                    transport == null || transport.isEmpty()
                            ? "mesh" : transport, 1);
        } catch (Throwable ignored) {
        }
    }

    /** Append host upstream type to a status builder (client UI). */
    public static void appendUpstream(StringBuilder sb) {
        try {
            if (sb != null && lastGatewayTransport != null
                    && !lastGatewayTransport.isEmpty()) {
                sb.append(" Host upstream: ")
                        .append(lastGatewayTransport).append('.');
            }
            Context context = appContextRef == null
                    ? null : appContextRef.get();
            if (sb != null && context != null) {
                sb.append(" Relay: ")
                        .append(relayTransportLine(context)).append('.');
                sb.append(' ').append(MeshRouter.statusLine(context));
                // 3.267: share the password where Tim and
                // other devices can use it, and report
                // the wireless-debugging Wi-Fi check.
                if (shareOn(context)) {
                    ensureMeshAp(context);
                    String[] creds = meshCreds(context);
                    sb.append(" Mesh AP: ").append(MESH_AP_SSID)
                            .append(meshApUp ? " up" : " starting")
                            .append(", password: ")
                            .append(creds[1] == null
                                    ? "?" : creds[1])
                            .append(" (join from other devices "
                                    + "with this password; "
                                    + "Wi-Fi Direct name ")
                            .append(MESH_P2P_SSID).append(").");
                    sb.append(" Wireless-debug Wi-Fi check: ")
                            .append(wifiDebugVerdict(meshApUp,
                                    stationWifiConnected(context),
                                    adbWifiEnabled(context)))
                            .append('.');
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Relay <-> mesh transport
    // --------------------------------------------------

    private static boolean natOn(Context context) {
        try {
            return prefs(context).getBoolean("mesh_nat_on", false);
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean gatewayHeard() {
        return lastGatewayHeardAt > 0
                && System.currentTimeMillis() - lastGatewayHeardAt
                < 30000L;
    }

    public static String relayTransportLine(Context context) {
        String transport = relayTransport(upstreamType(context),
                natOn(context), gatewayHeard());
        if ("mesh-gateway".equals(transport)) {
            return "via mesh gateway"
                    + (lastGatewayName.isEmpty() ? ""
                    : " " + lastGatewayName)
                    + (lastGatewayTransport.isEmpty() ? ""
                    : " (host upstream " + lastGatewayTransport + ")");
        }
        if ("mesh-waking".equals(transport)) {
            return "waking mesh gateway"
                    + (lastGatewayName.isEmpty() ? ""
                    : " " + lastGatewayName);
        }
        if ("offline-store".equals(transport)) {
            return "offline — queued work flushes when a mesh "
                    + "gateway or upstream appears";
        }
        int queued = relayQueueCount(context);
        return transport + (queued > 0
                ? ", " + queued + " post(s) queued" : "");
    }

    /**
     * RelayCore.callRaw hook: record which transport the
     * relay call rides, and if offline with a mesh gateway
     * in earshot, wake the mesh client so relay traffic
     * can ride the gateway host's upstream. Crypto/auth
     * are untouched: the same signed HTTPS request runs
     * over whichever road Android routes it.
     */
    public static void noteRelayCall() {
        try {
            Context context = appContextRef == null
                    ? null : appContextRef.get();
            if (context == null) return;
            String transport = relayTransport(upstreamType(context),
                    natOn(context), gatewayHeard());
            if (!transport.equals(lastRelayTransport)) {
                lastRelayTransport = transport;
                diag(context, "Relay transport: "
                        + relayTransportLine(context) + ".");
            }
            long now = System.currentTimeMillis();
            if ("mesh-waking".equals(transport)
                    && now - lastRelayWakeAt > 15000L) {
                lastRelayWakeAt = now;
                reconcile(context);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Store-and-forward flush when an upstream or mesh
     * gateway road appears: relay registration + join
     * queue. Walkie live bridging remains live-only
     * (documented remaining work).
     */
    public static void flushRelayQueues(Context context) {
        try {
            Class<?> client = Class.forName(
                    "app.control.launcher.RelayClient");
            client.getMethod("ensureRegistered", Context.class)
                    .invoke(null, context);
            Class<?> queue = Class.forName(
                    "app.control.launcher.RelayJoinQueue");
            queue.getMethod("flush", Context.class)
                    .invoke(null, context);
            flushRelayPostQueue(context);
        } catch (Throwable ignored) {
        }
    }


    // --------------------------------------------------
    // Relay transport over mesh (full integration)
    // --------------------------------------------------

    /** SOCKS5 CONNECT request with domain address. Pure. */
    public static byte[] socksDomainRequest(String host, int port) {
        try {
            byte[] hostBytes = host.getBytes("US-ASCII");
            byte[] out = new byte[7 + hostBytes.length];
            out[0] = 5;
            out[1] = 1;
            out[2] = 0;
            out[3] = 3;
            out[4] = (byte) hostBytes.length;
            System.arraycopy(hostBytes, 0, out, 5, hostBytes.length);
            out[5 + hostBytes.length] = (byte) (port >> 8);
            out[6 + hostBytes.length] = (byte) port;
            return out;
        } catch (Throwable t) {
            return new byte[0];
        }
    }

    /**
     * Parse an HTTP response (status, headers, body with
     * chunked or content-length framing). Pure framing;
     * returns {Integer status, byte[] body}.
     */
    public static Object[] readHttpResponse(InputStream in)
            throws IOException {
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        int matched = 0;
        int b;
        while ((b = in.read()) >= 0) {
            head.write(b);
            if ((matched == 0 || matched == 2) && b == '\r') {
                matched++;
            } else if ((matched == 1 || matched == 3) && b == '\n') {
                matched++;
                if (matched == 4) break;
            } else {
                matched = b == '\r' ? 1 : 0;
            }
            if (head.size() > 65536) {
                throw new IOException("HTTP head too large");
            }
        }
        String headText = new String(head.toByteArray(), "US-ASCII");
        String[] lines = headText.split("\r\n");
        if (lines.length == 0 || !lines[0].startsWith("HTTP/")) {
            throw new IOException("bad HTTP response");
        }
        String[] statusParts = lines[0].split(" ");
        int status = statusParts.length > 1
                ? Integer.parseInt(statusParts[1]) : 0;
        Map<String, String> headers = new LinkedHashMap<>();
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0) {
                headers.put(lines[i].substring(0, colon)
                                .trim().toLowerCase(),
                        lines[i].substring(colon + 1).trim());
            }
        }
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        String transfer = headers.get("transfer-encoding");
        if (transfer != null && transfer.contains("chunked")) {
            while (true) {
                String sizeLine = readAsciiLine(in);
                int size = Integer.parseInt(
                        sizeLine.split(";")[0].trim(), 16);
                if (size == 0) {
                    // trailers until empty line
                    while (!readAsciiLine(in).isEmpty()) {
                        // discard
                    }
                    break;
                }
                copyExact(in, body, size);
                readAsciiLine(in); // CRLF after chunk
            }
        } else if (headers.containsKey("content-length")) {
            int length = Integer.parseInt(
                    headers.get("content-length"));
            copyExact(in, body, length);
        } else {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                body.write(buffer, 0, read);
            }
        }
        return new Object[]{Integer.valueOf(status),
                body.toByteArray()};
    }

    private static String readAsciiLine(InputStream in)
            throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) >= 0) {
            if (b == '\n') break;
            if (b != '\r') line.write(b);
            if (line.size() > 8192) {
                throw new IOException("HTTP line too large");
            }
        }
        return new String(line.toByteArray(), "US-ASCII");
    }

    private static void copyExact(InputStream in,
                                  ByteArrayOutputStream out,
                                  int length) throws IOException {
        byte[] buffer = new byte[Math.min(8192, Math.max(1, length))];
        int remaining = length;
        while (remaining > 0) {
            int read = in.read(buffer, 0,
                    Math.min(buffer.length, remaining));
            if (read < 0) throw new IOException("short HTTP body");
            out.write(buffer, 0, read);
            remaining -= read;
        }
    }

    private static byte[] readExactBytes(InputStream in, int length)
            throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        copyExact(in, out, length);
        return out.toByteArray();
    }

    /**
     * RelayCore transport hook: when a mesh gateway endpoint
     * is known and this phone is not already routing via
     * the mesh NAT, return a connection that tries direct
     * internet first (when an upstream exists) and falls
     * back to the authenticated mesh gateway SOCKS road,
     * TLS to the relay server end to end. Otherwise the
     * plain direct connection.
     */
    public static HttpURLConnection openRelayConnection(
            URL url, byte[] seed, String pubB64) throws IOException {
        Context context = appContextRef == null
                ? null : appContextRef.get();
        if (context == null || !gatewayHeard()
                || lastGatewayAddress.isEmpty()
                || lastGatewayPort <= 0 || natOn(context)) {
            return (HttpURLConnection) url.openConnection();
        }
        boolean directFirst = !"none".equals(upstreamType(context));
        return new MeshHttpURLConnection(url, seed, pubB64,
                lastGatewayAddress, lastGatewayPort, lastGatewayPub,
                directFirst, context);
    }

    static final class MeshHttpURLConnection
            extends HttpURLConnection {
        private final byte[] seed;
        private final String pubB64;
        private final String gatewayAddress;
        private final int gatewayPort;
        private final String gatewayPub;
        private final boolean directFirst;
        private final Context context;
        private final Map<String, String> headers =
                new LinkedHashMap<>();
        private final ByteArrayOutputStream requestBody =
                new ByteArrayOutputStream();
        private int status = -1;
        private byte[] responseBody;
        private Socket socket;
        private boolean meshUsed;

        MeshHttpURLConnection(URL url, byte[] seed, String pubB64,
                              String gatewayAddress, int gatewayPort,
                              String gatewayPub, boolean directFirst,
                              Context context) {
            super(url);
            this.seed = seed == null ? null : seed.clone();
            this.pubB64 = pubB64;
            this.gatewayAddress = gatewayAddress;
            this.gatewayPort = gatewayPort;
            this.gatewayPub = gatewayPub;
            this.directFirst = directFirst;
            this.context = context;
        }

        @Override
        public void setRequestProperty(String key, String value) {
            headers.put(key, value);
        }

        @Override
        public String getRequestProperty(String key) {
            return headers.get(key);
        }

        @Override
        public OutputStream getOutputStream() {
            return requestBody;
        }

        @Override
        public void connect() throws IOException {
            execute();
        }

        @Override
        public void disconnect() {
            try {
                if (socket != null) socket.close();
            } catch (Throwable ignored) {
            }
        }

        @Override
        public boolean usingProxy() {
            return meshUsed;
        }

        @Override
        public int getResponseCode() throws IOException {
            execute();
            return status;
        }

        @Override
        public InputStream getInputStream() throws IOException {
            execute();
            return new ByteArrayInputStream(
                    responseBody == null ? new byte[0] : responseBody);
        }

        @Override
        public InputStream getErrorStream() {
            try {
                execute();
            } catch (Throwable t) {
                return null;
            }
            return new ByteArrayInputStream(
                    responseBody == null ? new byte[0] : responseBody);
        }

        private synchronized void execute() throws IOException {
            if (status >= 0) return;
            IOException directError = null;
            if (directFirst) {
                try {
                    executeDirect();
                    return;
                } catch (IOException e) {
                    directError = e;
                }
            }
            try {
                executeMesh();
                meshUsed = true;
                diag(context, "Relay transport: via mesh gateway "
                        + lastGatewayName + " (" + gatewayAddress
                        + ":" + gatewayPort + ", host upstream "
                        + lastGatewayTransport + ").");
            } catch (IOException e) {
                if (directError != null) {
                    throw new IOException("direct relay failed ("
                            + directError.getMessage()
                            + "); mesh gateway road failed ("
                            + e.getMessage() + ")", e);
                }
                throw e;
            }
        }

        private void executeDirect() throws IOException {
            HttpURLConnection direct =
                    (HttpURLConnection) url.openConnection();
            direct.setRequestMethod(getRequestMethod());
            direct.setConnectTimeout(getConnectTimeout());
            direct.setReadTimeout(getReadTimeout());
            for (Map.Entry<String, String> header
                    : headers.entrySet()) {
                direct.setRequestProperty(header.getKey(),
                        header.getValue());
            }
            byte[] body = requestBody.toByteArray();
            if (getDoOutput() || body.length > 0) {
                direct.setDoOutput(true);
                OutputStream out = direct.getOutputStream();
                out.write(body);
                out.close();
            }
            status = direct.getResponseCode();
            InputStream in = status >= 200 && status < 300
                    ? direct.getInputStream()
                    : direct.getErrorStream();
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            if (in != null) {
                byte[] chunk = new byte[8192];
                int read;
                while ((read = in.read(chunk)) >= 0) {
                    buffer.write(chunk, 0, read);
                }
                in.close();
            }
            responseBody = buffer.toByteArray();
            direct.disconnect();
        }

        private void executeMesh() throws IOException {
            String host = url.getHost();
            int port = url.getPort() > 0 ? url.getPort() : 443;
            socket = new Socket();
            socket.connect(new InetSocketAddress(gatewayAddress,
                    gatewayPort),
                    getConnectTimeout() > 0
                            ? getConnectTimeout() : 5000);
            socket.setSoTimeout(getReadTimeout() > 0
                    ? getReadTimeout() : 20000);
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();
            // GatewayAuth challenge-response (same as SocksClient).
            byte[] challengeFrame = readExactBytes(in, 36);
            if (challengeFrame[0] != 'C' || challengeFrame[1] != 'G'
                    || challengeFrame[2] != 'W'
                    || challengeFrame[3] != 1) {
                throw new IOException("bad gateway challenge");
            }
            byte[] challenge = new byte[32];
            System.arraycopy(challengeFrame, 4, challenge, 0, 32);
            byte[] response = buildGatewayResponse(challenge);
            out.write(response);
            out.flush();
            // SOCKS5 greeting + CONNECT domain.
            out.write(new byte[]{5, 1, 0});
            out.flush();
            byte[] greeting = readExactBytes(in, 2);
            if (greeting[0] != 5 || greeting[1] != 0) {
                throw new IOException("gateway refused SOCKS greeting");
            }
            out.write(socksDomainRequest(host, port));
            out.flush();
            byte[] replyHead = readExactBytes(in, 4);
            if (replyHead[0] != 5 || replyHead[1] != 0) {
                throw new IOException("mesh gateway CONNECT refused"
                        + " rep=" + (replyHead[1] & 0xff));
            }
            int atyp = replyHead[3] & 0xff;
            if (atyp == 1) {
                readExactBytes(in, 6);
            } else if (atyp == 3) {
                int length = readExactBytes(in, 1)[0] & 0xff;
                readExactBytes(in, length + 2);
            } else if (atyp == 4) {
                readExactBytes(in, 18);
            } else {
                throw new IOException("bad SOCKS reply atyp=" + atyp);
            }
            // TLS end to end to the relay server.
            SSLSocketFactory factory =
                    (SSLSocketFactory) SSLSocketFactory.getDefault();
            SSLSocket tls = (SSLSocket) factory.createSocket(
                    socket, host, port, true);
            SSLParameters params = tls.getSSLParameters();
            params.setEndpointIdentificationAlgorithm("HTTPS");
            tls.setSSLParameters(params);
            tls.startHandshake();
            InputStream tlsIn = tls.getInputStream();
            OutputStream tlsOut = tls.getOutputStream();
            byte[] body = requestBody.toByteArray();
            StringBuilder request = new StringBuilder();
            request.append(getRequestMethod()).append(' ')
                    .append(url.getFile().isEmpty()
                            ? "/" : url.getFile())
                    .append(" HTTP/1.1\r\n");
            request.append("Host: ").append(host).append("\r\n");
            for (Map.Entry<String, String> header
                    : headers.entrySet()) {
                request.append(header.getKey()).append(": ")
                        .append(header.getValue()).append("\r\n");
            }
            request.append("Content-Length: ").append(body.length)
                    .append("\r\n");
            request.append("Connection: close\r\n\r\n");
            tlsOut.write(request.toString().getBytes("US-ASCII"));
            tlsOut.write(body);
            tlsOut.flush();
            Object[] parsed = readHttpResponse(tlsIn);
            status = ((Integer) parsed[0]).intValue();
            responseBody = (byte[]) parsed[1];
            try {
                tls.close();
            } catch (Throwable ignored) {
            }
        }

        private byte[] buildGatewayResponse(byte[] challenge)
                throws IOException {
            try {
                Class<?> auth = Class.forName(
                        "app.control.launcher.GatewayAuth");
                Class<?> keys = Class.forName(
                        "app.control.launcher.RelayKeys");
                byte[] pub = (byte[]) keys.getMethod(
                        "b64UrlDecode", String.class)
                        .invoke(null, pubB64);
                byte[] gatewayPubBytes = (byte[]) keys.getMethod(
                        "b64UrlDecode", String.class)
                        .invoke(null, gatewayPub);
                return (byte[]) auth.getMethod("buildResponse",
                        byte[].class, byte[].class, byte[].class,
                        byte[].class)
                        .invoke(null, seed, pub, gatewayPubBytes,
                                challenge);
            } catch (Exception e) {
                throw new IOException("gateway auth failed: " + e, e);
            }
        }
    }

    // --------------------------------------------------
    // Relay post store-and-forward queue
    // --------------------------------------------------

    static final String KEY_RELAY_POST_QUEUE = "relay_post_queue_v1";
    static final int RELAY_QUEUE_MAX = 200;

    /** Queue entry: channel, clientMsgId, ciphertext, attempts, created. */
    public static String encodeRelayQueueEntry(String channel,
                                               String clientMsgId,
                                               String ciphertext,
                                               int attempts,
                                               long createdAt) {
        return channel + "\t" + clientMsgId + "\t" + ciphertext
                + "\t" + attempts + "\t" + createdAt;
    }

    public static List<String[]> decodeRelayQueue(String stored) {
        List<String[]> entries = new ArrayList<>();
        if (stored == null || stored.isEmpty()) return entries;
        for (String line : stored.split("\n")) {
            String[] parts = line.split("\t", -1);
            if (parts.length == 5 && !parts[0].isEmpty()
                    && !parts[1].isEmpty()) {
                entries.add(parts);
            }
        }
        return entries;
    }

    public static String encodeRelayQueue(List<String[]> entries) {
        StringBuilder sb = new StringBuilder();
        for (String[] entry : entries) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(encodeRelayQueueEntry(entry[0], entry[1],
                    entry[2], Integer.parseInt(entry[3]),
                    Long.parseLong(entry[4])));
        }
        return sb.toString();
    }

    /** Add with dedupe by channel+clientMsgId and a hard cap. Pure. */
    public static List<String[]> relayQueueAdd(List<String[]> entries,
                                               String channel,
                                               String clientMsgId,
                                               String ciphertext,
                                               long now) {
        List<String[]> out = new ArrayList<>(entries);
        for (String[] entry : out) {
            if (entry[0].equals(channel)
                    && entry[1].equals(clientMsgId)) {
                return out;
            }
        }
        out.add(new String[]{channel, clientMsgId, ciphertext,
                "0", String.valueOf(now)});
        while (out.size() > RELAY_QUEUE_MAX) {
            out.remove(0);
        }
        return out;
    }

    public static int relayQueueCount(Context context) {
        try {
            return decodeRelayQueue(prefs(context).getString(
                    KEY_RELAY_POST_QUEUE, "")).size();
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * RelayClient.post failure hook: queue for
     * store-and-forward unless the relay server itself
     * rejected the post (4xx other than 429).
     */
    public static void queueRelayPost(Context context, String channel,
                                      String clientMsgId,
                                      String ciphertext,
                                      Exception error) {
        try {
            if (error != null && error.getClass().getName()
                    .endsWith("RelayException")) {
                int http = error.getClass().getField("http")
                        .getInt(error);
                if (http >= 400 && http < 500 && http != 429) {
                    return;
                }
            }
            synchronized (MeshHotspotGuard.class) {
                List<String[]> entries = decodeRelayQueue(
                        prefs(context).getString(
                                KEY_RELAY_POST_QUEUE, ""));
                entries = relayQueueAdd(entries, channel, clientMsgId,
                        ciphertext, System.currentTimeMillis());
                prefs(context).edit().putString(KEY_RELAY_POST_QUEUE,
                        encodeRelayQueue(entries)).apply();
            }
            diag(context, "Relay post queued for store-and-forward "
                    + "(" + relayQueueCount(context)
                    + " waiting); it flushes when direct or mesh "
                    + "gateway road appears.");
        } catch (Throwable ignored) {
        }
    }

    public static void flushRelayPostQueue(final Context context) {
        try {
            synchronized (MeshHotspotGuard.class) {
                if (relayQueueFlushing) return;
                if (relayQueueCount(context) == 0) return;
                relayQueueFlushing = true;
            }
            Thread thread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        flushRelayPostQueueNow(context);
                    } finally {
                        synchronized (MeshHotspotGuard.class) {
                            relayQueueFlushing = false;
                        }
                    }
                }
            }, "relay-mesh-queue");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable ignored) {
            relayQueueFlushing = false;
        }
    }

    private static void flushRelayPostQueueNow(Context context) {
        try {
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            byte[] seed = (byte[]) profile.getMethod(
                    "relaySeedBytes", Context.class)
                    .invoke(null, context);
            Class<?> coreClass = Class.forName(
                    "app.control.launcher.RelayCore");
            Object core = coreClass.getConstructor(byte[].class)
                    .newInstance(seed);
            Method post = coreClass.getMethod("postMessage",
                    String.class, String.class, String.class);
            List<String[]> entries;
            synchronized (MeshHotspotGuard.class) {
                entries = decodeRelayQueue(prefs(context).getString(
                        KEY_RELAY_POST_QUEUE, ""));
            }
            List<String[]> remaining = new ArrayList<>();
            int sent = 0;
            for (String[] entry : entries) {
                try {
                    post.invoke(core, entry[0], entry[1], entry[2]);
                    sent++;
                } catch (Throwable t) {
                    entry[3] = String.valueOf(
                            Integer.parseInt(entry[3]) + 1);
                    remaining.add(entry);
                }
            }
            synchronized (MeshHotspotGuard.class) {
                prefs(context).edit().putString(KEY_RELAY_POST_QUEUE,
                        encodeRelayQueue(remaining)).apply();
            }
            if (sent > 0) {
                diag(context, "Relay store-and-forward flushed "
                        + sent + " queued post(s) over "
                        + relayTransportLine(context) + ".");
            }
        } catch (Throwable ignored) {
        }
    }


    // --------------------------------------------------
    // Mesh data in contact exchange
    // --------------------------------------------------

    /**
     * Contact cards are plaintext JSON (QR/NFC/share), so
     * mesh data on the card is public identifiers only:
     * peer pubkey, gateway capability, preferred transport,
     * fixed mesh SSID, relay endpoint. Never the Wi-Fi
     * passphrase or any channel secret.
     */
    public static Map<String, String> meshCardFields(
            String pub, boolean gateway, String transport,
            String ssid) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("v", "1");
        fields.put("pub", pub == null ? "" : pub);
        fields.put("gateway", gateway ? "1" : "0");
        fields.put("transport", "mesh-gateway".equals(transport)
                ? "mesh-gateway" : "direct");
        fields.put("ssid", ssid != null
                && ssid.startsWith("DIRECT-") ? ssid : "");
        fields.put("relay", "https://relay.eyeknow.app");
        return fields;
    }

    /** Validate/normalize mesh card fields. Pure. */
    public static Map<String, String> parseMeshCardFields(
            Map<String, String> raw) {
        if (raw == null) return null;
        if (raw.containsKey("pass") || raw.containsKey("passphrase")
                || raw.containsKey("password")) {
            return null;
        }
        String pub = raw.get("pub");
        if (pub == null || pub.trim().isEmpty()) return null;
        return meshCardFields(pub.trim(),
                "1".equals(raw.get("gateway"))
                        || "true".equals(raw.get("gateway")),
                raw.get("transport"), raw.get("ssid"));
    }

    public static void addMeshToCard(Context context, Object card) {
        try {
            JSONObject json = (JSONObject) card;
            String pub = json.optString("pub", "");
            boolean gateway = shareOn(context);
            String ssid = gateway
                    ? meshCreds(context)[0] : "";
            Map<String, String> fields = meshCardFields(pub, gateway,
                    gateway ? "mesh-gateway" : "direct", ssid);
            JSONObject mesh = new JSONObject();
            mesh.put("v", 1);
            mesh.put("pub", fields.get("pub"));
            mesh.put("gateway", gateway);
            mesh.put("transport", fields.get("transport"));
            if (!fields.get("ssid").isEmpty()) {
                mesh.put("ssid", fields.get("ssid"));
            }
            mesh.put("relay", fields.get("relay"));
            json.put("mesh", mesh);
        } catch (Throwable ignored) {
        }
    }

    public static void applyMeshFromCard(Context context, Object card,
                                         Object contact) {
        try {
            JSONObject cardJson = (JSONObject) card;
            JSONObject contactJson = (JSONObject) contact;
            JSONObject mesh = cardJson.optJSONObject("mesh");
            if (mesh == null) return;
            Map<String, String> raw = new LinkedHashMap<>();
            raw.put("pub", mesh.optString("pub", ""));
            raw.put("gateway", mesh.optBoolean("gateway", false)
                    ? "1" : "0");
            raw.put("transport", mesh.optString("transport", ""));
            raw.put("ssid", mesh.optString("ssid", ""));
            if (mesh.has("pass") || mesh.has("passphrase")) {
                raw.put("pass", "present");
            }
            Map<String, String> fields = parseMeshCardFields(raw);
            if (fields == null) return;
            contactJson.put("meshKey", fields.get("pub"));
            contactJson.put("meshGateway",
                    "1".equals(fields.get("gateway")));
            contactJson.put("meshTransport",
                    fields.get("transport"));
            contactJson.put("meshSsid", fields.get("ssid"));
            contactJson.put("meshRelay", fields.get("relay"));
            contactJson.put("meshUpdatedAt",
                    System.currentTimeMillis());
            diag(context, "Contact mesh data saved: peer "
                    + contactJson.optString("name", "contact")
                    + ", gateway=" + fields.get("gateway")
                    + ", transport=" + fields.get("transport")
                    + (fields.get("ssid").isEmpty() ? ""
                            : ", ssid=" + fields.get("ssid"))
                    + ". Relay-over-mesh can reach them as a "
                    + "known contact.");
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Walkie group ownership
    // --------------------------------------------------

    public static void walkieGroupCreating() {
        walkieActive = true;
    }

    public static void walkieGroupCreated() {
        walkieActive = true;
        walkieOwned = true;
        walkieJoined = false;
        walkiePendingHost = true;
    }

    public static void walkieGroupCreateFailed() {
        if (!walkieOwned && !walkieJoined) walkieActive = false;
    }

    public static void walkieJoinedGroup() {
        walkieActive = true;
        walkieJoined = true;
        walkieOwned = false;
    }

    public static void walkieJoinFailed() {
        if (!walkieOwned) {
            walkieJoined = false;
            walkieActive = false;
        }
    }

    /**
     * stopLocalSessions hook. startMeshHost calls
     * stopLocalSessions right after group creation, so a
     * pending-host group is kept exactly once. Otherwise a
     * Walkie-created/joined group is removed; a mesh-owned
     * group is never touched here.
     */
    public static void walkieStop(Object page) {
        try {
            if (walkiePendingHost) {
                walkiePendingHost = false;
                return;
            }
            if (!walkieOwned && !walkieJoined) {
                walkieActive = false;
                return;
            }
            Object p2p = getField(page, "p2p");
            Object channel = getField(page, "p2pChannel");
            if (p2p != null && channel != null) {
                Method remove = p2p.getClass().getMethod("removeGroup",
                        WifiP2pManager.Channel.class,
                        WifiP2pManager.ActionListener.class);
                remove.invoke(p2p, channel, null);
            }
            walkieOwned = false;
            walkieJoined = false;
            walkieActive = false;
            resetGroupBackoff();
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Walkie join payload credentials
    // --------------------------------------------------

    /**
     * Append group credentials to a mesh join payload:
     * [ssidLen][ssid][passLen][pass] after the legacy
     * keyed byte. Pure; harness-tested.
     */
    public static byte[] appendMeshCreds(byte[] base, String ssid,
                                         String pass) {
        try {
            if (base == null || ssid == null || pass == null
                    || ssid.isEmpty() || pass.isEmpty()) {
                return base;
            }
            byte[] ssidBytes = ssid.getBytes("UTF-8");
            byte[] passBytes = pass.getBytes("UTF-8");
            if (ssidBytes.length > 32 || passBytes.length > 63) {
                return base;
            }
            byte[] out = new byte[base.length + 2
                    + ssidBytes.length + passBytes.length];
            System.arraycopy(base, 0, out, 0, base.length);
            int at = base.length;
            out[at++] = (byte) ssidBytes.length;
            System.arraycopy(ssidBytes, 0, out, at, ssidBytes.length);
            at += ssidBytes.length;
            out[at++] = (byte) passBytes.length;
            System.arraycopy(passBytes, 0, out, at, passBytes.length);
            return out;
        } catch (Throwable t) {
            return base;
        }
    }

    /** Parse appended credentials at offset; null if absent/bad. */
    public static String[] parseMeshCreds(byte[] payload, int offset) {
        try {
            if (payload == null || offset < 0
                    || offset + 2 > payload.length) {
                return null;
            }
            int ssidLen = payload[offset] & 0xff;
            if (ssidLen == 0 || ssidLen > 32
                    || offset + 1 + ssidLen + 1 > payload.length) {
                return null;
            }
            String ssid = new String(payload, offset + 1, ssidLen,
                    "UTF-8");
            int passAt = offset + 1 + ssidLen;
            int passLen = payload[passAt] & 0xff;
            if (passLen == 0 || passLen > 63
                    || passAt + 1 + passLen != payload.length) {
                return null;
            }
            String pass = new String(payload, passAt + 1, passLen,
                    "UTF-8");
            return new String[]{ssid, pass};
        } catch (Throwable t) {
            return null;
        }
    }

    /** AudioKeyPayload.decode hook: fill ssid/pass fields. */
    public static void fillMeshCreds(Object decoded, byte[] payload,
                                     int offset) {
        try {
            String[] creds = parseMeshCreds(payload, offset);
            if (creds == null) return;
            setField(decoded, "ssid", creds[0]);
            setField(decoded, "pass", creds[1]);
        } catch (Throwable ignored) {
        }
    }

    /** JSON suffix for toJsonText mesh-join (leading comma). */
    public static String meshJsonSuffix(Object decoded) {
        try {
            Object ssid = getField(decoded, "ssid");
            Object pass = getField(decoded, "pass");
            if (ssid == null || pass == null) return "";
            return ",\"ssid\":\"" + jsonEsc(String.valueOf(ssid))
                    + "\",\"pass\":\"" + jsonEsc(String.valueOf(pass))
                    + "\"";
        } catch (Throwable t) {
            return "";
        }
    }

    private static String jsonEsc(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * Walkie share-by-sound: read the actual group
     * credentials and build the join sound carrying them.
     * Falls back to the legacy payload (owner-accept road)
     * when group info is unavailable. Returns true when
     * handled (async), false to run the original path.
     */
    public static boolean walkieShareBySound(final Object page,
                                             final String deviceAddress) {
        try {
            Object p2p = getField(page, "p2p");
            Object channel = getField(page, "p2pChannel");
            if (p2p == null || channel == null
                    || Build.VERSION.SDK_INT < 29) {
                return false;
            }
            Method request = p2p.getClass().getMethod("requestGroupInfo",
                    WifiP2pManager.Channel.class,
                    WifiP2pManager.GroupInfoListener.class);
            request.invoke(p2p, channel,
                    new WifiP2pManager.GroupInfoListener() {
                        @Override
                        public void onGroupInfoAvailable(
                                android.net.wifi.p2p.WifiP2pGroup group) {
                            String ssid = group == null ? null
                                    : group.getNetworkName();
                            String pass = group == null ? null
                                    : group.getPassphrase();
                            startWalkieShare(page, deviceAddress,
                                    ssid, pass);
                        }
                    });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void startWalkieShare(Object page,
                                         String deviceAddress,
                                         String ssid, String pass) {
        try {
            Context act = (Context) getField(page, "act");
            if (act == null) return;
            String identity = String.valueOf(getField(page, "identity"));
            Object slot = getField(page, "slot");
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            String channelName = String.valueOf(profile
                    .getMethod("slotDisplayName", JSONObject.class)
                    .invoke(null, slot));
            boolean keyed = Boolean.TRUE.equals(profile
                    .getMethod("isPrivate", JSONObject.class)
                    .invoke(null, slot));
            String host = String.valueOf(profile
                    .getMethod("displayName", Context.class)
                    .invoke(null, act));
            Class<?> payload = Class.forName(
                    "app.control.launcher.AudioKeyPayload");
            byte[] base = (byte[]) payload.getMethod("mesh",
                    int.class, String.class, String.class,
                    String.class, String.class, boolean.class)
                    .invoke(null, 1, host, deviceAddress, identity,
                            channelName, keyed);
            if (base == null) return;
            byte[] bytes = appendMeshCreds(base, ssid, pass);
            android.content.Intent intent =
                    new android.content.Intent();
            intent.setClassName(act,
                    "app.control.launcher.AudioKeyPlayActivity");
            intent.putExtra("title", "Mesh sound — " + channelName);
            intent.putExtra("message",
                    "This sound tells another Control phone how to "
                    + "join this mesh (Wi-Fi Direct group, channel "
                    + channelName + "). "
                    + (bytes.length > base.length
                    ? "It carries the group name and password, so "
                    + "the other phone joins without a system tap."
                    : "Wi-Fi Direct still needs one system tap: "
                    + "when the other phone asks to connect, "
                    + "accept it on this phone.")
                    + (keyed ? "\n\nThis channel is keyed — the "
                    + "other phone needs the channel invite first."
                    : ""));
            intent.putExtra("payload", bytes);
            intent.putExtra("audit", "Mesh join sound for "
                    + channelName + " via Wi-Fi Direct");
            act.startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Walkie handleMeshJoin p2p road: join with the group
     * credentials from the payload when present. Returns
     * false for the legacy WPS owner-accept road.
     */
    public static boolean connectWalkiePeer(Object page,
                                            JSONObject json) {
        try {
            if (json == null || Build.VERSION.SDK_INT < 29) {
                return false;
            }
            String ssid = json.optString("ssid", "");
            String pass = json.optString("pass", "");
            if (ssid.isEmpty() || pass.isEmpty()) return false;
            Object p2p = getField(page, "p2p");
            Object channel = getField(page, "p2pChannel");
            if (p2p == null || channel == null) return false;
            WifiP2pConfig config = new WifiP2pConfig.Builder()
                    .setNetworkName(ssid)
                    .setPassphrase(pass)
                    .enablePersistentMode(true)
                    .build();
            walkieActive = true;
            setWalkieStatus(page, "Joining group " + ssid
                    + " with the password from the sound…");
            Method connect = p2p.getClass().getMethod("connect",
                    WifiP2pManager.Channel.class, WifiP2pConfig.class,
                    WifiP2pManager.ActionListener.class);
            connect.invoke(p2p, channel, config,
                    new WifiP2pManager.ActionListener() {
                        @Override
                        public void onSuccess() {
                            walkieJoinedGroup();
                            setWalkieStatus(page,
                                    "Group join accepted — waiting "
                                    + "for the mesh link…");
                        }

                        @Override
                        public void onFailure(int reason) {
                            walkieJoinFailed();
                            setWalkieStatus(page,
                                    "Group join failed (reason "
                                    + reason + "). Ask the host to "
                                    + "play the mesh sound again — "
                                    + "the group password may have "
                                    + "changed.");
                        }
                    });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void setWalkieStatus(Object page, String text) {
        try {
            Object status = getField(page, "statusText");
            if (status != null) {
                Method setText = status.getClass()
                        .getMethod("setText", CharSequence.class);
                setText.invoke(status, text);
            }
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Gateway known-contact gate
    // --------------------------------------------------

    /**
     * GatewayRelay client gate after Ed25519 verification.
     * Known-only (default): client public key must belong
     * to a saved contact (relayKey) or be this phone.
     */
    public static boolean gatewayClientAllowed(Context context,
                                               byte[] clientPub) {
        try {
            if (!MeshRouter.gatewayForwardAllowed(context)) {
                return false;
            }
            if (!knownOnlyOn(context)) return true;
            if (clientPub == null || clientPub.length != 32) {
                return false;
            }
            String pub = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(clientPub);
            // Own key (loopback/self test) is allowed.
            try {
                Class<?> profile = Class.forName(
                        "app.control.launcher.Profile");
                Method relayPub = profile.getMethod("relayPub",
                        Context.class);
                Object own = relayPub.invoke(null, context);
                if (pub.equals(normalizePub(String.valueOf(own)))) {
                    return true;
                }
                Method contacts = profile.getMethod("contacts",
                        Context.class);
                JSONArray array = (JSONArray) contacts.invoke(null,
                        context);
                if (array != null) {
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject contact = array.optJSONObject(i);
                        if (contact == null) continue;
                        if (pub.equals(normalizePub(
                                contact.optString("relayKey", "")))) {
                            return true;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            diag(context, "Gateway: refused a mesh client that is "
                    + "not a known contact. Exchange contact cards "
                    + "first, or turn off \"Only known contacts\" in "
                    + "Mesh internet.");
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String normalizePub(String pub) {
        if (pub == null) return "";
        String trimmed = pub.trim();
        while (trimmed.endsWith("=")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    // --------------------------------------------------
    // Mesh panel switches
    // --------------------------------------------------

    /** Adds share / cellular / known-only switches to the modal. */
    public static void addMeshSwitches(final Object panel,
                                       LinearLayout layout) {
        try {
            final Context host = panelHost(panel);
            if (host == null || layout == null) return;
            shareSwitch = makeSwitch(host,
                    "Share my connection with the mesh (on by default)",
                    shareOn(host),
                    new CompoundButton.OnCheckedChangeListener() {
                        @Override
                        public void onCheckedChanged(
                                CompoundButton button, boolean checked) {
                            if (syncingSwitches) return;
                            setShare(host, checked);
                            reconcile(host);
                            refreshPanel(panel);
                        }
                    });
            layout.addView(shareSwitch);
            cellularSwitch = makeSwitch(host,
                    "Share mobile data too (metered)",
                    shareCellularOn(host),
                    new CompoundButton.OnCheckedChangeListener() {
                        @Override
                        public void onCheckedChanged(
                                CompoundButton button, boolean checked) {
                            if (syncingSwitches) return;
                            setShareCellular(host, checked);
                            reconcile(host);
                            refreshPanel(panel);
                        }
                    });
            layout.addView(cellularSwitch);
            knownOnlySwitch = makeSwitch(host,
                    "Only known contacts can use my mesh",
                    knownOnlyOn(host),
                    new CompoundButton.OnCheckedChangeListener() {
                        @Override
                        public void onCheckedChanged(
                                CompoundButton button, boolean checked) {
                            if (syncingSwitches) return;
                            setKnownOnly(host, checked);
                            refreshPanel(panel);
                        }
                    });
            layout.addView(knownOnlySwitch);
        } catch (Throwable ignored) {
        }
    }

    public static void syncMeshSwitches(Object panel) {
        try {
            Context host = panelHost(panel);
            if (host == null) return;
            syncingSwitches = true;
            if (shareSwitch != null) {
                shareSwitch.setChecked(shareOn(host));
            }
            if (cellularSwitch != null) {
                cellularSwitch.setChecked(shareCellularOn(host));
            }
            if (knownOnlySwitch != null) {
                knownOnlySwitch.setChecked(knownOnlyOn(host));
            }
            syncingSwitches = false;
        } catch (Throwable ignored) {
            syncingSwitches = false;
        }
    }

    private static Switch makeSwitch(Context host, String text,
                                     boolean checked,
                                     CompoundButton
                                             .OnCheckedChangeListener
                                             listener) {
        Switch sw = new Switch(host);
        sw.setText(text);
        sw.setTextSize(15.0f);
        try {
            Class<?> ui = Class.forName("app.control.launcher.Ui");
            Field textColor = ui.getField("TEXT");
            sw.setTextColor(textColor.getInt(null));
        } catch (Throwable ignored) {
        }
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(listener);
        sw.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return sw;
    }

    private static Context panelHost(Object panel) {
        try {
            Object host = getField(panel, "host");
            return host instanceof Context ? (Context) host : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void reconcile(Context host) {
        try {
            Class<?> mesh = Class.forName(
                    "app.control.launcher.MeshInternet");
            Method reconcile = mesh.getMethod("reconcile",
                    Context.class, boolean.class);
            reconcile.invoke(null, host, Boolean.TRUE);
        } catch (Throwable ignored) {
        }
    }

    private static void refreshPanel(Object panel) {
        try {
            Method refresh = panel.getClass()
                    .getDeclaredMethod("refreshMesh");
            refresh.setAccessible(true);
            refresh.invoke(panel);
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Mesh password broadcast: relay + Bluetooth (3.267)
    // Tim confirmed public broadcast to everyone.
    // --------------------------------------------------

    static final java.util.UUID BT_RELAY_UUID =
            java.util.UUID.fromString(
                    "3f6a1c2e-7b4d-4e8f-9a1c-5d2e8b4f6a71");
    private static long lastRelayBroadcastAt;
    private static String lastRelayBroadcastFp = "";
    private static boolean btRelayListening;
    private static long lastBtExchangeAt;

    /** Pure: relay DM text carrying the mesh password. */
    public static String meshPasswordMessage(String pass) {
        return "ControlMesh mesh AP is up. Join Wi-Fi "
                + MESH_AP_SSID + " with password " + pass
                + " (Wi-Fi Direct name " + MESH_P2P_SSID
                + ", same password).";
    }

    /** Pure: Bluetooth hello/request line. */
    public static String btHelloJson(String pub,
                                     String request) {
        return "{\"magic\":\"CONTROL-MESH-RELAY/1\""
                + ",\"pub\":\"" + jsonEsc(pub == null
                        ? "" : pub)
                + "\",\"request\":\"" + jsonEsc(request == null
                        ? "mesh-creds" : request) + "\"}";
    }

    private static String ownRelayPub(Context context) {
        try {
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            Object own = profile.getMethod("relayPub",
                    Context.class).invoke(null, context);
            return own == null ? "" : String.valueOf(own);
        } catch (Throwable t) {
            return "";
        }
    }

    private static JSONArray knownContacts(Context context) {
        try {
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            Object array = profile.getMethod("contacts",
                    Context.class).invoke(null, context);
            return array instanceof JSONArray
                    ? (JSONArray) array : new JSONArray();
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    static boolean isKnownContactPub(Context context,
                                     String pub) {
        try {
            if (pub == null || pub.isEmpty()) return false;
            String wanted = normalizePub(pub);
            if (wanted.equals(normalizePub(
                    ownRelayPub(context)))) {
                return true;
            }
            JSONArray array = knownContacts(context);
            for (int i = 0; i < array.length(); i++) {
                JSONObject contact = array.optJSONObject(i);
                if (contact != null && wanted.equals(
                        normalizePub(contact.optString(
                                "relayKey", "")))) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Broadcast the mesh password over the relay: a
     * sealed DM to every known contact with a DM key
     * (the relay has no public broadcast channel; the
     * LAN announce + Bluetooth roads are the public
     * ones Tim confirmed). Throttled: once per
     * password, then at most every 6 hours.
     */
    public static void broadcastMeshPasswordOverRelay(
            final Context context) {
        try {
            if (context == null || !shareOn(context)) return;
            final Context app = context.getApplicationContext();
            String[] creds = meshCreds(app);
            if (creds[1] == null) return;
            final String fp = credFingerprint(
                    MESH_AP_SSID, creds[1]);
            long now = System.currentTimeMillis();
            if (fp.equals(lastRelayBroadcastFp)
                    && now - lastRelayBroadcastAt
                    < 6L * 60L * 60L * 1000L) {
                return;
            }
            lastRelayBroadcastFp = fp;
            lastRelayBroadcastAt = now;
            final String message =
                    meshPasswordMessage(creds[1]);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    int sent = 0;
                    try {
                        Class<?> relayClient = Class.forName(
                                "app.control.launcher.RelayClient");
                        relayClient.getMethod(
                                        "ensureRegistered",
                                        Context.class)
                                .invoke(null, app);
                        Class<?> relayIds = Class.forName(
                                "app.control.launcher.RelayIds");
                        Class<?> relayCrypto = Class.forName(
                                "app.control.launcher.RelayCrypto");
                        Class<?> envelope = Class.forName(
                                "app.control.launcher.ChatEnvelope");
                        JSONArray contacts =
                                knownContacts(app);
                        for (int i = 0;
                             i < contacts.length(); i++) {
                            JSONObject contact =
                                    contacts.optJSONObject(i);
                            if (contact == null) continue;
                            String relayKey = contact
                                    .optString("relayKey", "");
                            String dmKey = contact
                                    .optString("dmKey", "");
                            if (relayKey.isEmpty()
                                    || dmKey.isEmpty()) {
                                continue;
                            }
                            Object channel = relayIds
                                    .getMethod("dmChannelId",
                                            String.class)
                                    .invoke(null, dmKey);
                            Object key = relayIds
                                    .getMethod("decodeKey",
                                            String.class)
                                    .invoke(null, dmKey);
                            if (channel == null
                                    || key == null) {
                                continue;
                            }
                            Object built = envelope
                                    .getMethod("build",
                                            String.class,
                                            String.class)
                                    .invoke(null, message,
                                            String.valueOf(
                                                    channel));
                            Object env = built.getClass()
                                    .getField("envelope")
                                    .get(built);
                            Object sealed = relayCrypto
                                    .getMethod("seal",
                                            byte[].class,
                                            byte[].class)
                                    .invoke(null, key,
                                            String.valueOf(env)
                                                    .getBytes(
                                                            "UTF-8"));
                            Class<?> cbCls = Class.forName(
                                    "app.control.launcher"
                                            + ".RelayClient$Cb");
                            Object cb = java.lang.reflect.Proxy
                                    .newProxyInstance(
                                            MeshHotspotGuard.class
                                                    .getClassLoader(),
                                            new Class<?>[]{cbCls},
                                            new java.lang.reflect
                                                    .InvocationHandler() {
                                                @Override
                                                public Object invoke(
                                                        Object proxy,
                                                        Method method,
                                                        Object[] args) {
                                                    return null;
                                                }
                                            });
                            relayClient.getMethod("post",
                                            Context.class,
                                            String.class,
                                            String.class,
                                            String.class, cbCls)
                                    .invoke(null, app,
                                            String.valueOf(
                                                    channel),
                                            java.util.UUID
                                                    .randomUUID()
                                                    .toString(),
                                            String.valueOf(sealed),
                                            cb);
                            sent++;
                        }
                    } catch (Throwable ignored) {
                    }
                    diag(app, "Mesh password broadcast over "
                            + "relay to " + sent
                            + " known contact(s) (sealed DM; "
                            + "public roads are the LAN "
                            + "announce and Bluetooth).");
                }
            }, "mesh-relay-broadcast").start();
        } catch (Throwable ignored) {
        }
    }

    /** Pure: BT auto-connect cadence. No password yet
     *  = try every minute; have one = every 10. */
    public static boolean shouldBtAutoConnect(
            boolean havePassword, long now,
            long lastExchangeAt) {
        long gap = havePassword ? 10L * 60L * 1000L
                : 60L * 1000L;
        return lastExchangeAt <= 0
                || now - lastExchangeAt > gap;
    }

    private static boolean hasBtPermission(Context context) {
        try {
            return Build.VERSION.SDK_INT < 31
                    || context.checkSelfPermission(
                            "android.permission"
                                    + ".BLUETOOTH_CONNECT") == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Relay available over Bluetooth: RFCOMM server
     * (insecure socket, public broadcast) answering
     * mesh-creds requests from anyone who connects,
     * and relay-post forwarding for known contacts
     * only. Also a client exchange with bonded devices
     * so this phone can pick up a peer's ControlMesh
     * credentials over Bluetooth when Wi-Fi is down.
     */
    public static void ensureBluetoothRelay(
            final Context context) {
        try {
            if (context == null || !shareOn(context)) return;
            final Context app = context.getApplicationContext();
            if (!hasBtPermission(app)) return;
            android.bluetooth.BluetoothManager manager =
                    (android.bluetooth.BluetoothManager) app
                            .getSystemService(
                                    Context.BLUETOOTH_SERVICE);
            if (manager == null) return;
            final android.bluetooth.BluetoothAdapter adapter =
                    manager.getAdapter();
            if (adapter == null || !adapter.isEnabled()) {
                return;
            }
            if (!btRelayListening) {
                btRelayListening = true;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        btRelayServerLoop(app, adapter);
                    }
                }, "mesh-bt-relay").start();
            }
            long now = System.currentTimeMillis();
            // Tim: Bluetooth mesh auto-connect if no
            // password - retry every minute until usable
            // credentials arrive, then every 10 minutes.
            boolean havePassword = clientSsid != null
                    && clientPass != null
                    && clientCredsUsable(clientSsid,
                            clientPass);
            if (shouldBtAutoConnect(havePassword, now,
                    lastBtExchangeAt)) {
                lastBtExchangeAt = now;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        btClientExchange(app, adapter);
                    }
                }, "mesh-bt-client").start();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void btRelayServerLoop(
            Context app,
            android.bluetooth.BluetoothAdapter adapter) {
        android.bluetooth.BluetoothServerSocket server = null;
        try {
            server = adapter
                    .listenUsingInsecureRfcommWithServiceRecord(
                            "ControlMeshRelay", BT_RELAY_UUID);
            diag(app, "Relay available over Bluetooth: "
                    + "ControlMeshRelay listening (public "
                    + "mesh password; relay-post forwarding "
                    + "known contacts only).");
            while (shareOn(app) && adapter.isEnabled()) {
                final android.bluetooth.BluetoothSocket socket =
                        server.accept(30000);
                if (socket == null) continue;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        btHandleClient(app, socket);
                    }
                }, "mesh-bt-client-handler").start();
            }
        } catch (Throwable t) {
            // accept timeout / BT off: loop ends, next
            // reconcile restarts it.
        } finally {
            btRelayListening = false;
            try {
                if (server != null) server.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void btHandleClient(
            Context app,
            android.bluetooth.BluetoothSocket socket) {
        try {
            java.io.BufferedReader reader =
                    new java.io.BufferedReader(
                            new java.io.InputStreamReader(
                                    socket.getInputStream(),
                                    "UTF-8"));
            OutputStream out = socket.getOutputStream();
            String line = reader.readLine();
            JSONObject request = line == null
                    ? new JSONObject() : new JSONObject(line);
            String pub = request.optString("pub", "");
            String kind = request.optString("request",
                    "mesh-creds");
            JSONObject reply = new JSONObject();
            if ("relay-post".equals(kind)) {
                if (!isKnownContactPub(app, pub)) {
                    reply.put("error",
                            "known contacts only");
                } else {
                    boolean ok = relayPostFromBluetooth(app,
                            request.optString("channel", ""),
                            request.optString("clientMsgId",
                                    java.util.UUID.randomUUID()
                                            .toString()),
                            request.optString("ciphertext",
                                    ""));
                    reply.put("ok", ok);
                }
            } else {
                // Public broadcast (Tim confirmed).
                String[] creds = meshCreds(app);
                reply.put("ssid", MESH_AP_SSID);
                reply.put("p2pSsid", MESH_P2P_SSID);
                reply.put("pass",
                        creds[1] == null ? "" : creds[1]);
                reply.put("pub", ownRelayPub(app));
            }
            out.write((reply.toString() + "\n")
                    .getBytes("UTF-8"));
            out.flush();
        } catch (Throwable ignored) {
        } finally {
            try {
                socket.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean relayPostFromBluetooth(
            Context app, String channel, String clientMsgId,
            String ciphertext) {
        try {
            if (channel.isEmpty() || ciphertext.isEmpty()) {
                return false;
            }
            Class<?> relayClient = Class.forName(
                    "app.control.launcher.RelayClient");
            relayClient.getMethod("ensureRegistered",
                    Context.class).invoke(null, app);
            Class<?> cbCls = Class.forName(
                    "app.control.launcher.RelayClient$Cb");
            final boolean[] done = new boolean[1];
            final boolean[] ok = new boolean[1];
            Object cb = java.lang.reflect.Proxy
                    .newProxyInstance(
                            MeshHotspotGuard.class
                                    .getClassLoader(),
                            new Class<?>[]{cbCls},
                            new java.lang.reflect
                                    .InvocationHandler() {
                                @Override
                                public Object invoke(
                                        Object proxy,
                                        Method method,
                                        Object[] args) {
                                    if ("ok".equals(
                                            method.getName())) {
                                        ok[0] = true;
                                    }
                                    synchronized (done) {
                                        done[0] = true;
                                        done.notifyAll();
                                    }
                                    return null;
                                }
                            });
            relayClient.getMethod("post", Context.class,
                            String.class, String.class,
                            String.class, cbCls)
                    .invoke(null, app, channel, clientMsgId,
                            ciphertext, cb);
            synchronized (done) {
                long end = System.currentTimeMillis()
                        + 15000L;
                while (!done[0]
                        && System.currentTimeMillis() < end) {
                    done.wait(1000L);
                }
            }
            return ok[0];
        } catch (Throwable t) {
            return false;
        }
    }

    private static void btClientExchange(
            Context app,
            android.bluetooth.BluetoothAdapter adapter) {
        try {
            java.util.Set<android.bluetooth.BluetoothDevice>
                    bonded = adapter.getBondedDevices();
            if (bonded == null) return;
            for (android.bluetooth.BluetoothDevice device
                    : bonded) {
                android.bluetooth.BluetoothSocket socket =
                        null;
                try {
                    socket = device
                            .createInsecureRfcommSocketToServiceRecord(
                                    BT_RELAY_UUID);
                    socket.connect();
                    OutputStream out =
                            socket.getOutputStream();
                    out.write((btHelloJson(
                            ownRelayPub(app), "mesh-creds")
                            + "\n").getBytes("UTF-8"));
                    out.flush();
                    java.io.BufferedReader reader =
                            new java.io.BufferedReader(
                                    new java.io.InputStreamReader(
                                            socket.getInputStream(),
                                            "UTF-8"));
                    String line = reader.readLine();
                    if (line != null) {
                        JSONObject reply =
                                new JSONObject(line);
                        String ssid = reply.optString(
                                "ssid", "");
                        String pass = reply.optString(
                                "pass", "");
                        if (!ssid.isEmpty()
                                && !pass.isEmpty()) {
                            onClientCreds(reply.optString(
                                    "pub", ""), ssid, pass);
                            autoJoinMeshAp(app, ssid, pass);
                            MeshRouter.noteBluetoothPeer(
                                    device.getName());
                            diag(app, "Bluetooth mesh relay: "
                                    + "got " + ssid
                                    + " credentials from "
                                    + device.getName() + ".");
                        }
                    }
                } catch (Throwable ignored) {
                    // Peer not running ControlMeshRelay.
                } finally {
                    try {
                        if (socket != null) socket.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Auto-join ControlMesh with credentials learned
     *  over Bluetooth: network suggestion, no dialog
     *  (Android may still prefer a known network with
     *  internet - stated ceiling in diag). */
    private static void autoJoinMeshAp(Context app,
                                       String ssid,
                                       String pass) {
        try {
            if (Build.VERSION.SDK_INT < 29
                    || ssid == null || pass == null
                    || ssid.startsWith("DIRECT-")) {
                return;
            }
            WifiManager wm = (WifiManager) app
                    .getSystemService(Context.WIFI_SERVICE);
            if (wm == null) return;
            Class<?> suggestionCls = Class.forName(
                    "android.net.wifi.WifiNetworkSuggestion"
                            + "$Builder");
            Object builder = suggestionCls
                    .getConstructor().newInstance();
            suggestionCls.getMethod("setSsid", String.class)
                    .invoke(builder, ssid);
            suggestionCls.getMethod("setWpa2Passphrase",
                            String.class)
                    .invoke(builder, pass);
            Object suggestion = suggestionCls
                    .getMethod("build").invoke(builder);
            java.util.List<Object> list =
                    new ArrayList<Object>();
            list.add(suggestion);
            Object result = WifiManager.class
                    .getMethod("addNetworkSuggestions",
                            java.util.List.class)
                    .invoke(wm, list);
            diag(app, "Bluetooth mesh auto-connect: "
                    + "suggested joining " + ssid
                    + " (result " + result + "); Android "
                    + "connects when it picks the "
                    + "suggestion, no dialog.");
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // ControlMesh AP (3.267)
    // --------------------------------------------------

    public static boolean meshApUp() {
        return meshApUp;
    }

    private static boolean hasApPermission(Context context) {
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                return context.checkSelfPermission(
                        "android.permission.NEARBY_WIFI_DEVICES")
                        == 0;
            }
            return context.checkSelfPermission(
                    "android.permission.ACCESS_FINE_LOCATION")
                    == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Start the ControlMesh LocalOnlyHotspot if mesh
     * sharing is on. No dialog, ever (Tim): this road
     * has no confirmation popup and does not turn
     * station Wi-Fi off; refusal is a diag line only.
     * API 30+ configured SSID/passphrase; below that
     * the DIRECT-ControlMesh P2P group is the mesh AP.
     */
    public static void ensureMeshAp(Context context) {
        try {
            if (context == null) return;
            final Context app = context.getApplicationContext();
            long now = System.currentTimeMillis();
            if (meshApInFlight
                    && now - meshApInFlightSince
                    > IN_FLIGHT_STALE_MS) {
                meshApInFlight = false;
            }
            String decision = meshApDecision(shareOn(app),
                    wifiOn(app), manualHotspotActive(),
                    walkieActive, meshApUp, meshApInFlight,
                    now, meshApLastFailureAt);
            if (!"ok".equals(decision)) {
                if ("wi-fi off".equals(decision)
                        && now - lastApDiagAt > 60000L) {
                    lastApDiagAt = now;
                    diag(app, "Mesh AP: Wi-Fi radio is off, "
                            + "so " + MESH_AP_SSID + " can't "
                            + "start. No dialog - turn Wi-Fi "
                            + "on and it starts itself.");
                }
                return;
            }
            if (Build.VERSION.SDK_INT < 30) {
                diag(app, "Mesh AP: Android below 11 can't "
                        + "name a hotspot " + MESH_AP_SSID
                        + "; Wi-Fi Direct group "
                        + MESH_P2P_SSID + " is the mesh AP, "
                        + "password in the Mesh panel.");
                meshApLastFailureAt = now;
                return;
            }
            if (!hasApPermission(app)) {
                diag(app, "Mesh AP: nearby-Wi-Fi permission "
                        + "is off, so " + MESH_AP_SSID
                        + " can't start. Grant it and it "
                        + "starts itself.");
                meshApLastFailureAt = now;
                return;
            }
            WifiManager wm = (WifiManager) app
                    .getSystemService(Context.WIFI_SERVICE);
            if (wm == null) return;
            String[] creds = meshCreds(app);
            if (creds[1] == null) return;
            meshApInFlight = true;
            meshApInFlightSince = now;
            WifiManager.LocalOnlyHotspotCallback callback =
                    new WifiManager.LocalOnlyHotspotCallback() {
                        @Override
                        public void onStarted(
                                WifiManager
                                        .LocalOnlyHotspotReservation
                                        reservation) {
                            meshApReservation = reservation;
                            meshApInFlight = false;
                            meshApUp = true;
                            readApConfig(reservation);
                            String[] c = meshCreds(app);
                            diag(app, "Mesh AP up (" + MARKER_267
                                    + "): SSID "
                                    + (meshApActualSsid == null
                                            ? MESH_AP_SSID
                                            : meshApActualSsid)
                                    + ", password "
                                    + (meshApActualPass == null
                                            ? c[1]
                                            : meshApActualPass)
                                    + " - other devices join "
                                    + "with that password. "
                                    + "Wireless-debug Wi-Fi "
                                    + "check: "
                                    + wifiDebugVerdict(true,
                                            stationWifiConnected(
                                                    app),
                                            adbWifiEnabled(app))
                                    + ".");
                            watchAdbWifi(app);
                        }

                        @Override
                        public void onStopped() {
                            meshApReservation = null;
                            meshApInFlight = false;
                            meshApUp = false;
                            diag(app, "Mesh AP stopped by the "
                                    + "system; it restarts "
                                    + "while sharing is on.");
                        }

                        @Override
                        public void onFailed(int reason) {
                            meshApInFlight = false;
                            meshApUp = false;
                            meshApLastFailureAt =
                                    System.currentTimeMillis();
                            diag(app, "Mesh AP couldn't start "
                                    + "(reason " + reason
                                    + "). No dialog shown; "
                                    + "retrying in "
                                    + (AP_RETRY_MS / 1000)
                                    + "s while sharing is on. "
                                    + "Wi-Fi Direct "
                                    + MESH_P2P_SSID
                                    + " remains the fallback.");
                        }
                    };
            if (!startConfiguredAp(wm, app, creds[1],
                    callback)) {
                meshApInFlight = false;
                meshApLastFailureAt = now;
                diag(app, "Mesh AP: configured hotspot "
                        + "refused on this phone; Wi-Fi "
                        + "Direct " + MESH_P2P_SSID
                        + " remains the mesh AP, password "
                        + "in the Mesh panel.");
            }
        } catch (Throwable t) {
            meshApInFlight = false;
        }
    }

    /** SoftApConfiguration road (PsiphonShare pattern):
     *  exact SSID ControlMesh, WPA2 passphrase. */
    private static boolean startConfiguredAp(
            WifiManager wm, Context app, String pass,
            WifiManager.LocalOnlyHotspotCallback callback) {
        try {
            Class<?> builderCls = Class.forName(
                    "android.net.wifi.SoftApConfiguration$Builder");
            Object builder = builderCls
                    .getConstructor().newInstance();
            Object wifiSsid = wifiSsid(MESH_AP_SSID);
            if (wifiSsid != null) {
                builderCls.getMethod("setWifiSsid",
                                wifiSsid.getClass())
                        .invoke(builder, wifiSsid);
            } else {
                builderCls.getMethod("setSsid", String.class)
                        .invoke(builder, MESH_AP_SSID);
            }
            // 1 = SECURITY_TYPE_WPA2_PSK
            builderCls.getMethod("setPassphrase",
                            String.class, Integer.TYPE)
                    .invoke(builder, pass, 1);
            Object config = builderCls.getMethod("build")
                    .invoke(builder);
            try {
                WifiManager.class.getMethod(
                                "startLocalOnlyHotspot",
                                config.getClass(),
                                java.util.concurrent.Executor.class,
                                WifiManager
                                        .LocalOnlyHotspotCallback
                                        .class)
                        .invoke(wm, config,
                                app.getMainExecutor(),
                                callback);
            } catch (NoSuchMethodException e) {
                WifiManager.class.getMethod(
                                "startLocalOnlyHotspotWithConfiguration",
                                config.getClass(),
                                java.util.concurrent.Executor.class,
                                WifiManager
                                        .LocalOnlyHotspotCallback
                                        .class)
                        .invoke(wm, config,
                                app.getMainExecutor(),
                                callback);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Object wifiSsid(String ssid) {
        try {
            Class<?> cls = Class.forName(
                    "android.net.wifi.WifiSsid");
            try {
                return cls.getMethod("fromString",
                        String.class).invoke(null, ssid);
            } catch (Throwable t) {
                return cls.getMethod("fromBytes", byte[].class)
                        .invoke(null,
                                ssid.getBytes("UTF-8"));
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private static void readApConfig(Object reservation) {
        try {
            Object config = reservation.getClass()
                    .getMethod("getSoftApConfiguration")
                    .invoke(reservation);
            if (config == null) return;
            Object ssid = config.getClass()
                    .getMethod("getSsid").invoke(config);
            if (ssid != null
                    && !String.valueOf(ssid).isEmpty()) {
                meshApActualSsid = String.valueOf(ssid)
                        .replace("\"", "");
            }
            Object pass = config.getClass()
                    .getMethod("getPassphrase")
                    .invoke(config);
            if (pass != null
                    && !String.valueOf(pass).isEmpty()) {
                meshApActualPass = String.valueOf(pass);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void stopMeshAp(Context context,
                                  String why) {
        try {
            Object reservation = meshApReservation;
            meshApReservation = null;
            boolean wasUp = meshApUp;
            meshApUp = false;
            meshApInFlight = false;
            if (reservation != null) {
                reservation.getClass().getMethod("close")
                        .invoke(reservation);
            }
            if (wasUp && context != null) {
                diag(context, "Mesh AP " + MESH_AP_SSID
                        + " stopped (" + why + ").");
            }
        } catch (Throwable ignored) {
        }
    }

    // --- wireless-debugging Wi-Fi check (3.267) ---

    static boolean adbWifiEnabled(Context context) {
        try {
            return Settings.Global.getInt(
                    context.getContentResolver(),
                    "adb_wifi_enabled", 0) == 1;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean stationWifiConnected(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    context.getSystemService(
                            Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            for (Network network : cm.getAllNetworks()) {
                NetworkCapabilities caps =
                        cm.getNetworkCapabilities(network);
                if (caps != null
                        && caps.hasTransport(
                                NetworkCapabilities
                                        .TRANSPORT_WIFI)
                        && !caps.hasTransport(
                                NetworkCapabilities
                                        .TRANSPORT_VPN)) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Log the verdict when adb_wifi_enabled flips
     *  while the ControlMesh AP is up: that flip is
     *  the test result Tim asked for. */
    static void watchAdbWifi(Context context) {
        try {
            int now = adbWifiEnabled(context) ? 1 : 0;
            if (lastAdbWifi == -1) {
                lastAdbWifi = now;
                return;
            }
            if (now != lastAdbWifi) {
                lastAdbWifi = now;
                diag(context, "Wireless-debug Wi-Fi check: "
                        + wifiDebugVerdict(meshApUp,
                                stationWifiConnected(context),
                                now == 1) + ".");
            }
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Reflection / diag helpers
    // --------------------------------------------------

    private static Object getField(Object target, String name) {
        try {
            Field field = findField(target.getClass(), name);
            if (field == null) return null;
            field.setAccessible(true);
            return field.get(target);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void setField(Object target, String name,
                                 Object value) {
        try {
            Field field = findField(target.getClass(), name);
            if (field == null) return;
            field.setAccessible(true);
            field.set(target, value);
        } catch (Throwable ignored) {
        }
    }

    private static Field findField(Class<?> cls, String name) {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private static void callPrivate(Object target, String name) {
        try {
            Method method = target.getClass().getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(target);
        } catch (Throwable ignored) {
        }
    }

    private static void diag(Context context, String line) {
        try {
            if (line == null || line.equals(lastDiag)) return;
            lastDiag = line;
            Class<?> mesh = Class.forName(
                    "app.control.launcher.MeshInternet");
            Method diag = mesh.getMethod("diag", Context.class,
                    String.class);
            diag.invoke(null, context, line);
        } catch (Throwable ignored) {
        }
    }
}
