package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.telephony.ServiceState;
import android.telephony.TelephonyManager;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 3.386 SMS gateway (Tim): a second phone
 * running the gateway app sends/receives
 * carrier SMS for this Control over the
 * relay. Shared protocol, implemented
 * exactly:
 *
 * Relay https://relay.eyeknow.app, signed
 * Ed25519 (RelayCore). Channel id
 * dm:&lt;first16hex sha256(channelKey)&gt;,
 * channelKey 32B generated here. Sealed
 * base64(12B IV + AES-256-GCM JSON) --
 * RelayCrypto.seal/open is exactly that.
 * Envelope {v:1, kind:sms_out|sms_status|
 * sms_in|hello|ack, id:uuid, control:my
 * Control number, conversation:thread
 * key, to:"+1..", from:"+1..", body,
 * status:queued|sending|sent|delivered|
 * failed|received|online, error, ts:ms}.
 *
 * Pairing: enter the gateway's 5-digit
 * code, lookupNumber gives its pubkey,
 * generate channelKey, addMember creates
 * the channel (Control creator/member),
 * show CGW1.&lt;myNumber&gt;.&lt;myPubB64url&gt;.
 * &lt;channelKeyB64std&gt; to type into the
 * gateway. The pairing code contains the
 * channel key: keep private.
 *
 * Thread-as-SMS (Tim): gateway replies
 * land as normal SMS threads (sender =
 * texter number, kind "gateway" in the
 * MmscIms store), and replies from
 * Messages go back through the gateway
 * automatically for those threads, even
 * if service returns, unless mode is Off.
 * Status shows in the thread. The gateway
 * phone itself is invisible here.
 *
 * Hidden map (Tim approved): recipient
 * -&gt; Control/conversation/status, kept
 * only in private prefs and the sealed
 * envelope. The carrier SMS itself is
 * plain: body unchanged, no relay headers
 * ever added to the text. The envelope
 * conversation id (thread key) lands
 * status/inbound in the right
 * conversation; Control stores the map
 * conversation -&gt; recipient/status.
 *
 * 3.387 forward mode (Tim): replies |
 * unmatched | all, default replies,
 * persisted; changing it (and pairing,
 * and every gateway hello) posts sealed
 * sms_config {v:1,id,control,forwardMode,
 * status:"config",ts}; the gateway
 * answers sms_config_ack {forwardMode,
 * status:applied|consent-needed, maybe
 * gatewayMode:coexist|invisible,
 * defaultSmsApp}. Unmatched/ambiguous
 * sms_in lands in the sender thread
 * sms:&lt;from&gt;, gateway-origin, so a
 * reply there routes via the gateway.
 * Coexist (gateway not default SMS app):
 * owner app untouched/notifies own texts,
 * forwarded copies reach Control but rows
 * remain in the owner app (only the
 * default SMS app can delete). Invisible
 * (gateway default): forwarded hidden,
 * owner own texts handled/notified in
 * the gateway app.
 *
 * 3.387 PIVOT (Tim): NO pairing primary.
 * Any consenting gateway grabs an unsent
 * relay text and atomically claims it
 * (status relayed), then sends; reply
 * routing maps back to the Control
 * number. Send posts a signed job to the
 * relay SMS pool POST /v1/sms/jobs
 * {id,control,conversation,to,body,ts,
 * expiry}; status/replies poll GET
 * /v1/sms/jobs/:id and GET
 * /v1/sms/jobs/inbox?since=. If the pool
 * endpoint 404s (relay not deployed yet)
 * the thread stays queued, "waiting for
 * gateway/relay pool", retried with
 * backoff, expiry 24h — never silently
 * carrier-sent. The 3.386 paired channel
 * is legacy fallback only (used when the
 * pool 404s and a pairing exists).
 * Client safeguards: recipient format
 * validation, rate cap 20/hour + 60/day
 * own sends, 24h expiry, STOP opt-out
 * honored locally. Gateway-side consent/
 * rate/abuse + owner SMS preservation
 * are the gateway app's contract.
 * Markers sms-gateway-pool-3.387 +
 * sms-gateway-forward-3.387.
 *
 * 3.388 dictionary bodies: pool job
 * body is WordDict/DictStore-encoded
 * when that is shorter, with an
 * encoding field ("worddict-v1" |
 * "worddict-v2", plus "teach" block
 * when present); otherwise body is
 * plain with encoding:"plain" (plain
 * fallback: encode failure, empty, or
 * wire not shorter). The gateway must
 * decode before carrier-sending; the
 * carrier text stays plain words.
 * Pool claimant is anonymous and can
 * differ per job, so encoding uses the
 * shared base dictionary only (no
 * per-peer taught-word omission: a
 * different gateway could not decode
 * words taught to an earlier one).
 * Local thread + pending-job registry
 * keep the plain body; encoding is
 * applied once and stored in the
 * registry, so reposts are byte-
 * identical (relay idempotency) and
 * the legacy paired
 * fallback still sends plain exactly
 * as 3.387. Inbound sms_in with a
 * worddict encoding is decoded (teach
 * applied) before threading/STOP
 * checks; missing/plain/unknown
 * encoding, or a decode failure, falls
 * back to the body exactly as sent
 * (with the WordDict note in the
 * thread note when decoding failed).
 * Marker sms-gateway-dict-3.388.
 */
public final class SmsGateway386 {

    public static final String MARKER =
            "sms-gateway-pool-3.387";
    public static final String MARKER_FORWARD =
            "sms-gateway-forward-3.387";
    public static final String MARKER_DICT =
            "sms-gateway-dict-3.388";
    public static final String ENC_PLAIN =
            "plain";
    public static final String ENC_WORDDICT =
            "worddict";
    public static final String WAITING_NOTE =
            "waiting for gateway/relay pool";
    public static final long JOB_EXPIRY_MS =
            24L * 60 * 60 * 1000;
    public static final int RATE_PER_HOUR = 20;
    public static final int RATE_PER_DAY = 60;
    public static final String KIND =
            "gateway";
    public static final String PREF_MODE =
            "sms_gateway_mode_386";
    public static final String MODE_AUTO =
            "auto";
    public static final String MODE_ALWAYS =
            "always";
    public static final String MODE_OFF =
            "off";
    // 3.387 gateway forward mode.
    public static final String PREF_FORWARD =
            "sms_gateway_forward_387";
    public static final String FWD_REPLIES =
            "replies";
    public static final String FWD_UNMATCHED =
            "unmatched";
    public static final String FWD_ALL =
            "all";
    public static final String AMBIGUOUS_NOTE =
            "sender matched multiple "
                    + "conversations; reply "
                    + "goes to sender via "
                    + "gateway";

    private static final String PREFS =
            "sms_gateway_386";
    private static final String KS_ALIAS =
            "sms_gateway_386_channel_key";
    private static final Handler MAIN =
            new Handler(Looper.getMainLooper());
    private static volatile long lastPollMs;
    private static volatile boolean polling;

    public interface Cb {
        void done(String result);
    }

    private SmsGateway386() {
    }

    private static SharedPreferences prefs(
            Context ctx) {
        Context app = ctx
                .getApplicationContext();
        if (app == null) app = ctx;
        return app.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    // ---- state ----

    public static boolean moduleOn(
            Context ctx) {
        try {
            return ctx != null
                    && Modules.isEnabled(ctx,
                            Modules.SMS_GATEWAY);
        } catch (Throwable t) {
            return false;
        }
    }

    public static String mode(Context ctx) {
        try {
            String m = Prefs.get(ctx)
                    .getString(PREF_MODE,
                            MODE_AUTO);
            if (MODE_ALWAYS.equals(m)
                    || MODE_OFF.equals(m)) {
                return m;
            }
            return MODE_AUTO;
        } catch (Throwable t) {
            return MODE_AUTO;
        }
    }

    /** 3.387 forward mode: replies
     *  (default) | unmatched | all. */
    public static String forwardMode(
            Context ctx) {
        try {
            String m = Prefs.get(ctx)
                    .getString(PREF_FORWARD,
                            FWD_REPLIES);
            if (FWD_UNMATCHED.equals(m)
                    || FWD_ALL.equals(m)) {
                return m;
            }
            return FWD_REPLIES;
        } catch (Throwable t) {
            return FWD_REPLIES;
        }
    }

    public static String forwardLabel(
            String mode) {
        if (FWD_UNMATCHED.equals(mode)) {
            return "Unmatched too";
        }
        if (FWD_ALL.equals(mode)) {
            return "All incoming";
        }
        return "Replies only";
    }

    public static String gatewayCode(
            Context ctx) {
        return prefs(ctx).getString("code",
                "");
    }

    public static String gatewayPub(
            Context ctx) {
        return prefs(ctx).getString(
                "gateway_pub", "");
    }

    public static String channelId(
            Context ctx) {
        return prefs(ctx).getString(
                "channel_id", "");
    }

    public static boolean paired(
            Context ctx) {
        return !gatewayCode(ctx).isEmpty()
                && !gatewayPub(ctx).isEmpty()
                && !channelId(ctx).isEmpty()
                && channelKey(ctx) != null;
    }

    /** 3.387 pool: module on + mode not
     *  Off = gateway roads live, NO pairing
     *  required. Pairing is legacy fallback
     *  only. Mode Off / module off = prior
     *  behavior, no pool polling. */
    public static boolean active(
            Context ctx) {
        return moduleOn(ctx)
                && !MODE_OFF.equals(mode(ctx));
    }

    public static String pairingCode(
            Context ctx) {
        byte[] key = channelKey(ctx);
        if (key == null) return "";
        return "CGW1."
                + CallManager.myNumber(ctx)
                + "." + RelayClient.myPub(ctx)
                + "." + RelayKeys.b64Std(key);
    }

    /** dm:<first16hex sha256(channelKey)> */
    public static String channelIdFor(
            byte[] channelKey) {
        try {
            byte[] d = MessageDigest
                    .getInstance("SHA-256")
                    .digest(channelKey);
            StringBuilder sb =
                    new StringBuilder("dm:");
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(
                        "%02x", d[i] & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- hidden conversation map ----
    // conversation -> {recipient, control,
    // status, updated}; recipient index in
    // the same object under "byRecipient".
    // Private prefs only, never in the
    // carrier SMS body.

    private static synchronized JSONObject
            convMap(Context ctx) {
        try {
            return new JSONObject(prefs(ctx)
                    .getString("conversations",
                            "{}"));
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    private static synchronized void
            saveConvMap(Context ctx,
                    JSONObject map) {
        prefs(ctx).edit().putString(
                "conversations", map.toString())
                .apply();
    }

    /** Thread key for a recipient, created
     *  and stored in the hidden map on
     *  first use: "sms:+1...". */
    public static synchronized String
            conversationFor(Context ctx,
                    String address) {
        String recipient = normalize(address);
        JSONObject map = convMap(ctx);
        JSONObject byRecipient = map
                .optJSONObject("byRecipient");
        if (byRecipient == null) {
            byRecipient = new JSONObject();
        }
        String conv = byRecipient
                .optString(recipient, "");
        if (conv.isEmpty()) {
            conv = "sms:" + recipient;
            try {
                byRecipient.put(recipient, conv);
                map.put("byRecipient",
                        byRecipient);
            } catch (Throwable t) {
            }
        }
        noteConversationLocked(ctx, map, conv,
                recipient, null);
        return conv;
    }

    public static synchronized String
            recipientFor(Context ctx,
                    String conversation) {
        JSONObject entry = convMap(ctx)
                .optJSONObject(conversation);
        return entry == null ? ""
                : entry.optString("recipient",
                        "");
    }

    /** 3.387: true when this address has
     *  a gateway-origin thread in the
     *  hidden map (outbound, reply, or
     *  unmatched-created). Reply roads OR
     *  this with their stored-kind check so
     *  a thread merged into carrier SMS
     *  still replies via the gateway. */
    public static synchronized boolean
            isGatewayThread(Context ctx,
                    String address) {
        try {
            if (address == null
                    || address.isEmpty()) {
                return false;
            }
            JSONObject map = convMap(ctx);
            JSONObject byRecipient = map
                    .optJSONObject("byRecipient");
            if (byRecipient == null) {
                return false;
            }
            String conv = byRecipient
                    .optString(normalize(address),
                            "");
            if (conv.isEmpty()) return false;
            JSONObject entry = map
                    .optJSONObject(conv);
            return entry != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 3.387: record route/unmatched/
     *  ambiguous on the conversation map
     *  entry for status display. */
    public static synchronized void
            noteGatewayThread(Context ctx,
                    String conversation,
                    String recipient,
                    String route,
                    boolean unmatched,
                    boolean ambiguous) {
        noteConversation(ctx, conversation,
                recipient, "received");
        try {
            JSONObject map = convMap(ctx);
            JSONObject entry = map
                    .optJSONObject(conversation);
            if (entry == null) return;
            entry.put("gatewayOrigin", true);
            if (route != null
                    && !route.isEmpty()) {
                entry.put("route", route);
            }
            entry.put("unmatched", unmatched);
            entry.put("ambiguous", ambiguous);
            map.put(conversation, entry);
            saveConvMap(ctx, map);
        } catch (Throwable t) {
        }
    }

    public static synchronized void
            noteConversation(Context ctx,
                    String conversation,
                    String recipient,
                    String status) {
        if (conversation == null
                || conversation.isEmpty()) {
            return;
        }
        noteConversationLocked(ctx,
                convMap(ctx), conversation,
                recipient, status);
    }

    private static void noteConversationLocked(
            Context ctx, JSONObject map,
            String conversation,
            String recipient, String status) {
        try {
            JSONObject entry = map
                    .optJSONObject(conversation);
            if (entry == null) {
                entry = new JSONObject();
            }
            if (recipient != null
                    && !recipient.isEmpty()) {
                entry.put("recipient",
                        normalize(recipient));
                JSONObject byRecipient = map
                        .optJSONObject(
                                "byRecipient");
                if (byRecipient == null) {
                    byRecipient = new JSONObject();
                }
                byRecipient.put(
                        normalize(recipient),
                        conversation);
                map.put("byRecipient",
                        byRecipient);
            }
            entry.put("control",
                    CallManager.myNumber(ctx));
            // 3.387: every map entry is a
            // gateway-origin thread, incl.
            // unmatched-created ones, so
            // replies route via gateway
            // even merged with carrier SMS.
            entry.put("gatewayOrigin", true);
            if (status != null
                    && !status.isEmpty()) {
                entry.put("status", status);
            }
            entry.put("updated",
                    System.currentTimeMillis());
            map.put(conversation, entry);
            saveConvMap(ctx, map);
        } catch (Throwable t) {
        }
    }

    // ---- channel key storage ----
    // Keystore-wrapped (AES-GCM key in
    // AndroidKeyStore) when available;
    // plain private prefs only as fallback.

    private static SecretKey wrapKey()
            throws Exception {
        KeyStore ks = KeyStore.getInstance(
                "AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KS_ALIAS)) {
            return (SecretKey) ks.getKey(
                    KS_ALIAS, null);
        }
        KeyGenerator kg = KeyGenerator
                .getInstance(KeyProperties
                        .KEY_ALGORITHM_AES,
                        "AndroidKeyStore");
        kg.init(new KeyGenParameterSpec
                .Builder(KS_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT
                                | KeyProperties
                                        .PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties
                        .BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                        KeyProperties
                                .ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return kg.generateKey();
    }

    private static void storeKey(
            Context ctx, byte[] key) {
        SharedPreferences.Editor e =
                prefs(ctx).edit();
        try {
            Cipher c = Cipher.getInstance(
                    "AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE,
                    wrapKey());
            byte[] iv = c.getIV();
            byte[] ct = c.doFinal(key);
            byte[] blob =
                    new byte[iv.length
                            + ct.length];
            System.arraycopy(iv, 0, blob, 0,
                    iv.length);
            System.arraycopy(ct, 0, blob,
                    iv.length, ct.length);
            e.putString("key_wrapped",
                    Base64.getEncoder()
                            .encodeToString(blob));
            e.remove("key_plain");
        } catch (Throwable t) {
            // Honest fallback: private prefs.
            e.putString("key_plain",
                    RelayKeys.b64Std(key));
            e.remove("key_wrapped");
        }
        e.apply();
    }

    public static byte[] channelKey(
            Context ctx) {
        try {
            SharedPreferences p = prefs(ctx);
            String wrapped = p.getString(
                    "key_wrapped", "");
            if (!wrapped.isEmpty()) {
                byte[] blob = Base64
                        .getDecoder()
                        .decode(wrapped);
                Cipher c = Cipher.getInstance(
                        "AES/GCM/NoPadding");
                c.init(Cipher.DECRYPT_MODE,
                        wrapKey(),
                        new GCMParameterSpec(128,
                                blob, 0, 12));
                byte[] key = c.doFinal(blob, 12,
                        blob.length - 12);
                return key.length == 32
                        ? key : null;
            }
            String plain = p.getString(
                    "key_plain", "");
            if (!plain.isEmpty()) {
                byte[] key = RelayKeys
                        .b64StdDecode(plain);
                return key.length == 32
                        ? key : null;
            }
        } catch (Throwable t) {
        }
        return null;
    }

    // ---- numbers / service ----

    /** E.164-ish: 10 digits -> +1..., 11
     *  starting 1 -> +1..., leading + kept. */
    public static String normalize(
            String address) {
        if (address == null) return "";
        String s = address.trim();
        boolean plus = s.startsWith("+");
        String digits =
                s.replaceAll("[^0-9]", "");
        if (digits.length() == 10) {
            return "+1" + digits;
        }
        if (digits.length() == 11
                && digits.startsWith("1")) {
            return "+" + digits;
        }
        if (plus && digits.length() >= 7
                && digits.length() <= 15) {
            return "+" + digits;
        }
        return s;
    }

    /** A real phone number, not a 5/7-digit
     *  Control number. */
    public static boolean isPhoneNumber(
            String address) {
        if (address == null) return false;
        String s = address.trim();
        String digits =
                s.replaceAll("[^0-9]", "");
        if (s.startsWith("+")) {
            return digits.length() >= 10
                    && digits.length() <= 15;
        }
        return digits.length() == 10
                || (digits.length() == 11
                        && digits
                                .startsWith("1"));
    }

    private static volatile String
            lastService = "unknown";

    public static String serviceText(
            Context ctx) {
        hasService(ctx);
        return lastService;
    }

    /** Honest no-service detection: SIM
     *  absent/not ready, or service state
     *  out/emergency/power-off. Unknown
     *  (permission) assumes service, so
     *  Auto never reroutes on a guess. */
    public static boolean hasService(
            Context ctx) {
        try {
            TelephonyManager tm =
                    (TelephonyManager) ctx
                            .getSystemService(
                                    Context
                                            .TELEPHONY_SERVICE);
            if (tm == null) {
                lastService = "no telephony";
                return false;
            }
            int sim = tm.getSimState();
            if (sim != TelephonyManager
                    .SIM_STATE_READY) {
                lastService = sim
                        == TelephonyManager
                                .SIM_STATE_ABSENT
                        ? "no SIM"
                        : "SIM not ready ("
                                + sim + ")";
                return false;
            }
            try {
                ServiceState ss =
                        tm.getServiceState();
                if (ss != null) {
                    int st = ss.getState();
                    if (st == ServiceState
                            .STATE_IN_SERVICE) {
                        lastService = "in service";
                        return true;
                    }
                    lastService = st
                            == ServiceState
                                    .STATE_POWER_OFF
                            ? "radio off"
                            : st == ServiceState
                                            .STATE_EMERGENCY_ONLY
                                    ? "emergency only"
                                    : "out of service";
                    return false;
                }
            } catch (Throwable t) {
                // No phone-state permission:
                // operator name is the fallback.
                String op = tm
                        .getNetworkOperatorName();
                if (op != null
                        && !op.isEmpty()) {
                    lastService =
                            "in service (" + op
                                    + ")";
                    return true;
                }
                lastService = "unknown "
                        + "(grant phone-state "
                        + "permission to detect "
                        + "no service)";
                return true;
            }
            lastService = "unknown";
            return true;
        } catch (Throwable t) {
            lastService = "unknown";
            return true;
        }
    }

    /**
     * The send road decision. Gateway pool
     * when module on + mode allows (no
     * pairing): Always, or Auto with no
     * service, or replying in a gateway
     * thread (even if service returned).
     * Mode Off never reroutes. Anything
     * else falls back to the prior SMS/BYO
     * road untouched. Once this returns
     * true the text is a pool job: queued
     * waiting for a gateway, never silently
     * carrier-sent instead.
     */
    public static boolean shouldUse(
            Context ctx, String address,
            boolean gatewayThread) {
        if (!active(ctx)
                || !isPhoneNumber(address)) {
            return false;
        }
        String m = mode(ctx);
        if (MODE_OFF.equals(m)) return false;
        if (gatewayThread) return true;
        if (MODE_ALWAYS.equals(m)) return true;
        return !hasService(ctx);
    }

    // ---- pairing ----

    public static void pair(Context ctx,
            String code, Cb cb) {
        final Context app =
                ctx.getApplicationContext();
        final String digits = code == null
                ? "" : code.replaceAll(
                        "[^0-9]", "");
        new Thread(() -> {
            String result;
            try {
                if (digits.length() != 5) {
                    throw new Exception(
                            "Gateway code is "
                                    + "5 digits.");
                }
                String mine = CallManager
                        .myNumber(app);
                if (mine.isEmpty()) {
                    throw new Exception(
                            "Claim a Control "
                                    + "number first "
                                    + "(Connections "
                                    + "→ Calls).");
                }
                RelayCore core =
                        RelayClient.core(app);
                core.register();
                String gwPub = core
                        .lookupNumber(digits);
                if (gwPub == null
                        || gwPub.isEmpty()) {
                    throw new Exception(
                            "No gateway is "
                                    + "registered "
                                    + "with code "
                                    + digits + " yet. "
                                    + "Open the "
                                    + "gateway app "
                                    + "first so it "
                                    + "claims that "
                                    + "number.");
                }
                byte[] key = new byte[32];
                new SecureRandom()
                        .nextBytes(key);
                String channel =
                        channelIdFor(key);
                // Creates the channel;
                // Control is creator/member.
                core.addMember(channel, gwPub);
                prefs(app).edit()
                        .putString("code", digits)
                        .putString("gateway_pub",
                                gwPub)
                        .putString("channel_id",
                                channel)
                        .putLong("cursor", 0)
                        .putString("seen_ids",
                                "[]")
                        .remove("hello_at")
                        .remove("sim_number")
                        .remove("gateway_status")
                        .remove("forward_ack_mode")
                        .remove("forward_ack_status")
                        .remove("gateway_mode")
                        .remove("default_sms_app")
                        .remove("last_route")
                        .apply();
                storeKey(app, key);
                StartupGuard.breadcrumb(app,
                        MARKER + " paired code="
                                + digits
                                + " channel="
                                + channel);
                SubscriptionService
                        .reconcile(app);
                // 3.387: resync forward mode
                // to the newly paired gateway.
                sendConfig(app);
                result = "Paired with gateway "
                        + digits + ". Now enter "
                        + "the pairing code on "
                        + "the gateway phone.";
            } catch (Throwable t) {
                result = "Pairing failed: "
                        + msg(t);
                StartupGuard.breadcrumb(app,
                        MARKER + " pair failed "
                                + t);
            }
            final String r = result;
            if (cb != null) {
                MAIN.post(() -> cb.done(r));
            }
        }, "sms-gateway-pair").start();
    }

    public static void unpair(Context ctx) {
        prefs(ctx).edit().clear().apply();
        try {
            KeyStore ks = KeyStore
                    .getInstance("AndroidKeyStore");
            ks.load(null);
            if (ks.containsAlias(KS_ALIAS)) {
                ks.deleteEntry(KS_ALIAS);
            }
        } catch (Throwable t) {
        }
        StartupGuard.breadcrumb(ctx,
                MARKER + " unpaired (pairing "
                        + "and conversation map "
                        + "wiped; thread history "
                        + "kept)");
        try {
            SubscriptionService.reconcile(ctx);
        } catch (Throwable t) {
        }
    }

    // ---- envelope ----
    // Relay headers (control, conversation,
    // ids, status) live only inside this
    // sealed envelope. The carrier SMS the
    // gateway sends is plain, body
    // unchanged.

    private static JSONObject envelope(
            Context ctx, String kind,
            String id, String conversation,
            String to, String from,
            String body, String status,
            String error) throws Exception {
        JSONObject o = new JSONObject();
        o.put("v", 1);
        o.put("kind", kind);
        o.put("id", id);
        o.put("control",
                CallManager.myNumber(ctx));
        o.put("conversation",
                conversation == null ? ""
                        : conversation);
        o.put("to", to == null ? "" : to);
        o.put("from",
                from == null ? "" : from);
        o.put("body",
                body == null ? "" : body);
        o.put("status",
                status == null ? "" : status);
        o.put("error",
                error == null ? "" : error);
        o.put("ts", System.currentTimeMillis());
        return o;
    }

    private static void post(Context ctx,
            JSONObject env) throws Exception {
        byte[] key = channelKey(ctx);
        if (key == null) {
            throw new Exception(
                    "Gateway pairing key "
                            + "missing — pair "
                            + "again.");
        }
        String sealed = RelayCrypto.seal(key,
                env.toString().getBytes(
                        StandardCharsets.UTF_8));
        RelayCore core = RelayClient.core(ctx);
        core.register();
        core.postMessage(channelId(ctx),
                env.optString("id")
                        + ":" + env
                                .optString("kind"),
                sealed);
    }

    /** 3.387: post sealed sms_config
     *  {v:1,id,control,forwardMode,
     *  status:"config",ts} to the paired
     *  gateway channel. Called when the
     *  forward setting changes, on pair,
     *  and on every gateway hello, so the
     *  gateway resyncs. No-op unpaired or
     *  module off; the persisted setting
     *  is sent on the next pair/hello. */
    public static void sendConfig(
            Context ctx) {
        final Context app = ctx == null ? null
                : ctx.getApplicationContext();
        if (app == null || !moduleOn(app)
                || !paired(app)) {
            // Pool primary needs no config;
            // sms_config is paired-legacy only.
            return;
        }
        new Thread(() -> {
            try {
                JSONObject o = new JSONObject();
                o.put("v", 1);
                o.put("kind", "sms_config");
                o.put("id", UUID.randomUUID()
                        .toString());
                o.put("control", CallManager
                        .myNumber(app));
                o.put("forwardMode",
                        forwardMode(app));
                o.put("status", "config");
                o.put("ts", System
                        .currentTimeMillis());
                post(app, o);
                StartupGuard.breadcrumb(app,
                        MARKER + " "
                                + MARKER_FORWARD
                                + " sms_config "
                                + forwardMode(app));
            } catch (Throwable t) {
                StartupGuard.breadcrumb(app,
                        MARKER + " sms_config "
                                + "failed " + t);
            }
        }, "sms-gateway-config").start();
    }

    // ---- 3.387 relay SMS pool ----
    // No pairing: signed job to the pool,
    // any consenting gateway atomically
    // claims it (relayed) and sends; reply
    // routing maps back to my Control
    // number/pubkey. Registry of pending
    // jobs in private prefs so queued jobs
    // repost after 404/network failure and
    // expire honestly at 24h.

    private static synchronized JSONObject
            poolJobs(Context ctx) {
        try {
            return new JSONObject(prefs(ctx)
                    .getString("pool_jobs", "{}"));
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    private static synchronized void
            savePoolJobs(Context ctx,
                    JSONObject jobs) {
        prefs(ctx).edit().putString(
                "pool_jobs", jobs.toString())
                .apply();
    }

    private static synchronized void
            putPoolJob(Context ctx, String id,
                    String to, String conversation,
                    String body, long ts,
                    long expiry, boolean posted) {
        try {
            JSONObject jobs = poolJobs(ctx);
            JSONObject j = jobs.optJSONObject(id);
            if (j == null) j = new JSONObject();
            j.put("to", to);
            j.put("conversation", conversation);
            j.put("body", body);
            // 3.388: encode once, store wire
            // form so reposts of the same id
            // are byte-identical (relay
            // idempotent repost; changed
            // fields would 409).
            if (!j.has("encBody")) {
                String[] enc =
                        encodePoolBody(body);
                j.put("encBody", enc[0]);
                j.put("encoding", enc[1]);
                j.put("teach", enc[2]);
            }
            j.put("ts", ts);
            j.put("expiry", expiry);
            j.put("posted", posted);
            jobs.put(id, j);
            savePoolJobs(ctx, jobs);
        } catch (Throwable t) {
        }
    }

    private static synchronized void
            dropPoolJob(Context ctx, String id) {
        try {
            JSONObject jobs = poolJobs(ctx);
            jobs.remove(id);
            savePoolJobs(ctx, jobs);
        } catch (Throwable t) {
        }
    }

    public static int poolPendingCount(
            Context ctx) {
        return poolJobs(ctx).length();
    }

    /** Recipient validation: E.164-ish,
     *  10-15 digits, leading +; short
     *  codes / emergency numbers rejected
     *  (isPhoneNumber already gates). */
    public static boolean validRecipient(
            String normalized) {
        return normalized != null
                && normalized.matches(
                        "\\+[1-9][0-9]{9,14}");
    }

    private static boolean isStopWord(
            String body) {
        if (body == null) return false;
        String b = body.trim()
                .toUpperCase(java.util.Locale.US);
        return b.equals("STOP")
                || b.equals("STOPALL")
                || b.equals("END")
                || b.equals("QUIT")
                || b.equals("UNSUBSCRIBE")
                || b.equals("CANCEL");
    }

    private static boolean isStartWord(
            String body) {
        if (body == null) return false;
        String b = body.trim()
                .toUpperCase(java.util.Locale.US);
        return b.equals("START")
                || b.equals("UNSTOP")
                || b.equals("YES");
    }

    private static synchronized boolean
            optedOut(Context ctx, String dest) {
        try {
            JSONArray a = new JSONArray(
                    prefs(ctx).getString(
                            "optouts", "[]"));
            for (int i = 0; i < a.length();
                    i++) {
                if (dest.equals(
                        a.optString(i))) {
                    return true;
                }
            }
        } catch (Throwable t) {
        }
        return false;
    }

    /** STOP handling: an inbound STOP from
     *  a number blocks future gateway texts
     *  to it locally; START clears it. */
    static synchronized void noteOptWord(
            Context ctx, String from,
            String body) {
        try {
            String dest = normalize(from);
            JSONArray a = new JSONArray(
                    prefs(ctx).getString(
                            "optouts", "[]"));
            JSONArray keep = new JSONArray();
            boolean present = false;
            for (int i = 0; i < a.length();
                    i++) {
                String v = a.optString(i);
                if (dest.equals(v)) {
                    present = true;
                    if (isStartWord(body)) {
                        continue;
                    }
                }
                keep.put(v);
            }
            if (isStopWord(body) && !present) {
                keep.put(dest);
            }
            prefs(ctx).edit().putString(
                    "optouts", keep.toString())
                    .apply();
        } catch (Throwable t) {
        }
    }

    /** Client rate cap on own gateway
     *  sends: 20/hour, 60/day, persisted
     *  timestamps. Returns "" if allowed,
     *  else the honest block reason. */
    private static synchronized String
            rateCheckAndRecord(Context ctx) {
        try {
            long now = System.currentTimeMillis();
            JSONArray a = new JSONArray(
                    prefs(ctx).getString(
                            "send_times", "[]"));
            JSONArray keep = new JSONArray();
            int hour = 0;
            for (int i = 0; i < a.length();
                    i++) {
                long t = a.optLong(i, 0);
                if (now - t < 24L * 60 * 60
                        * 1000) {
                    keep.put(t);
                    if (now - t < 60L * 60
                            * 1000) {
                        hour++;
                    }
                }
            }
            if (hour >= RATE_PER_HOUR) {
                prefs(ctx).edit().putString(
                        "send_times",
                        keep.toString()).apply();
                return "rate cap: "
                        + RATE_PER_HOUR
                        + " gateway texts/hour "
                        + "reached — try later";
            }
            if (keep.length() >= RATE_PER_DAY) {
                prefs(ctx).edit().putString(
                        "send_times",
                        keep.toString()).apply();
                return "rate cap: "
                        + RATE_PER_DAY
                        + " gateway texts/day "
                        + "reached — try tomorrow";
            }
            keep.put(now);
            prefs(ctx).edit().putString(
                    "send_times", keep.toString())
                    .apply();
            return "";
        } catch (Throwable t) {
            return "";
        }
    }

    /** Apply a pool/legacy status to the
     *  local thread entry, clearing the
     *  waiting note once claimed/sent. */
    private static void applyStatus(
            Context ctx, String id,
            String status, String error,
            String route, String note) {
        try {
            for (MmscIms.Stored st : MmscIms
                    .storedMessages(ctx)) {
                if (id.equals(st.id)) {
                    if (status != null
                            && !status.isEmpty()) {
                        st.status = status;
                    }
                    st.error = error == null
                            ? "" : error;
                    if (route != null
                            && !route.isEmpty()) {
                        st.route = route;
                    }
                    st.note = note == null
                            ? "" : note;
                    MmscIms.storeOne(ctx, st);
                    noteConversation(ctx,
                            st.conversation,
                            st.from, st.status);
                    return;
                }
            }
        } catch (Throwable t) {
        }
    }

    private static boolean is404(Throwable t) {
        return t instanceof RelayCore
                .RelayException
                && ((RelayCore.RelayException) t)
                        .http == 404;
    }

    /** 3.388: dictionary-encode a pool
     *  job body. Returns {wireBody,
     *  encoding, teach}. Plain fallback
     *  ({body, "plain", ""}) when encoding
     *  fails, is empty, or is not shorter
     *  than the plain body. Scope is
     *  deliberately not the conversation:
     *  DictStore taught-word omission is
     *  per-peer, but any gateway may claim
     *  a pool job, so only the shared base
     *  dictionary is relied on. */
    private static String[] encodePoolBody(
            String body) {
        String plain = body == null
                ? "" : body;
        try {
            WordDict.Encoded enc = DictStore
                    .encodeForScope(null, plain);
            if (enc != null
                    && enc.wire != null
                    && !enc.wire.isEmpty()
                    && enc.wire.length()
                            < plain.length()) {
                return new String[] {
                        enc.wire,
                        ENC_WORDDICT + "-v"
                                + enc.version,
                        enc.teach == null
                                ? "" : enc.teach };
            }
        } catch (Throwable t) {
        }
        return new String[] { plain,
                ENC_PLAIN, "" };
    }

    /** 3.388: decode an inbound body per
     *  its encoding field. Missing, plain
     *  or unknown encoding = body exactly
     *  as sent (3.387 plain road).
     *  worddict / worddict-vN decodes via
     *  WordDict with the teach block
     *  ("teach", legacy "wdt" accepted);
     *  on failure Result.text is the raw
     *  body and Result.note says why
     *  (plain fallback, shown as sent). */
    private static WordDict.Result
            decodeBody(JSONObject env) {
        String body = env.optString("body");
        String enc = env.optString(
                "encoding", "").trim()
                .toLowerCase(java.util.Locale.US);
        if (!enc.startsWith(ENC_WORDDICT)) {
            return new WordDict.Result(
                    body, null);
        }
        int version = WordDict.VERSION;
        String suffix = enc.substring(
                ENC_WORDDICT.length());
        if (suffix.startsWith("-v")) {
            try {
                version = Integer.parseInt(
                        suffix.substring(2));
            } catch (Throwable t) {
                return new WordDict.Result(
                        body, null);
            }
        } else if (!suffix.isEmpty()) {
            return new WordDict.Result(
                    body, null);
        }
        try {
            return WordDict.decodeMarked(body,
                    version,
                    env.has("teach")
                            ? env.optString(
                                    "teach", "")
                            : env.has("wdt")
                                    ? env.optString(
                                            "wdt",
                                            "")
                                    : null);
        } catch (Throwable t) {
            return new WordDict.Result(
                    body, null);
        }
    }

    /**
     * Post one pool job. Returns a result
     * string for the thread/toast. 404 =
     * relay pool not deployed yet: legacy
     * paired channel if a pairing exists,
     * else stays queued waiting (reposted
     * by poll with backoff). Never falls
     * back to carrier SMS.
     */
    private static String postPoolJob(
            Context app, String id, String dest,
            String conversation, String body,
            long ts, long expiry) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("control",
                    CallManager.myNumber(app));
            o.put("conversation", conversation);
            o.put("to", dest);
            // 3.388: dictionary-encoded body
            // + encoding field (plain
            // fallback). Registry/thread keep
            // plain; legacy paired fallback
            // below still posts plain.
            JSONObject reg = poolJobs(app)
                    .optJSONObject(id);
            String[] encBody = reg != null
                    && reg.has("encBody")
                    ? new String[] {
                            reg.optString(
                                    "encBody"),
                            reg.optString(
                                    "encoding",
                                    ENC_PLAIN),
                            reg.optString(
                                    "teach", "") }
                    : encodePoolBody(body);
            o.put("body", encBody[0]);
            o.put("encoding", encBody[1]);
            if (!encBody[2].isEmpty()) {
                o.put("teach", encBody[2]);
            }
            o.put("ts", ts);
            o.put("expiry", expiry);
            RelayCore core = RelayClient.core(app);
            core.register();
            Map<String, Object> r =
                    core.smsJobPost(o.toString());
            String status = RelayJson.str(r,
                    "status");
            if (status.isEmpty()) {
                status = "queued";
            }
            putPoolJob(app, id, dest,
                    conversation, body, ts,
                    expiry, true);
            prefs(app).edit()
                    .putString("pool_state",
                            "reachable")
                    .putLong("pool_last_ok",
                            System
                                    .currentTimeMillis())
                    .remove("pool_next_try")
                    .remove("last_error")
                    .apply();
            applyStatus(app, id, status, "",
                    "relay pool",
                    "relayed".equals(status)
                            || "sent".equals(status)
                            || "delivered".equals(
                                    status)
                            ? ""
                            : WAITING_NOTE);
            StartupGuard.breadcrumb(app,
                    MARKER + " " + MARKER_DICT
                            + " pool job " + dest
                            + " status=" + status
                            + " encoding="
                            + encBody[1]
                            + " body "
                            + (body == null ? 0
                                    : body.length())
                            + "->"
                            + encBody[0].length());
            // 3.388: instant wake hint to
            // connected gateways (datachannel,
            // relayed notify fallback); the
            // job itself is already posted,
            // hint carries no content.
            SmsNotify388.notifyJob(app);
            return "Sending via gateway pool "
                    + "to " + dest + " — "
                    + status
                    + ("queued".equals(status)
                            ? ", " + WAITING_NOTE
                            : "")
                    + ".";
        } catch (Throwable t) {
            if (is404(t)) {
                prefs(app).edit()
                        .putString("pool_state",
                                "not-deployed")
                        .putLong("pool_next_try",
                                System
                                        .currentTimeMillis()
                                        + 5L * 60
                                                * 1000)
                        .apply();
                if (paired(app)) {
                    // Legacy fallback only.
                    try {
                        post(app, envelope(app,
                                "sms_out", id,
                                conversation, dest,
                                "", body, "queued",
                                ""));
                        dropPoolJob(app, id);
                        applyStatus(app, id,
                                "sending", "",
                                "paired gateway",
                                "relay pool not "
                                        + "deployed; "
                                        + "legacy paired "
                                        + "gateway");
                        StartupGuard.breadcrumb(
                                app, MARKER
                                        + " pool 404, "
                                        + "legacy "
                                        + "paired "
                                        + "fallback "
                                        + dest);
                        return "Sending via "
                                + "legacy paired "
                                + "gateway to "
                                + dest
                                + " (relay pool "
                                + "not deployed "
                                + "yet)…";
                    } catch (Throwable t2) {
                        // fall through to queued
                    }
                }
                applyStatus(app, id, "queued",
                        "", "relay pool",
                        WAITING_NOTE
                                + " (relay pool "
                                + "endpoint not "
                                + "deployed yet; "
                                + "retrying, expires "
                                + "in 24h)");
                StartupGuard.breadcrumb(app,
                        MARKER + " pool 404 queued "
                                + dest);
                return "Sending via gateway "
                        + "pool to " + dest
                        + " — queued, "
                        + WAITING_NOTE
                        + " (relay endpoint not "
                        + "deployed yet; will "
                        + "retry, expires in "
                        + "24h). Not sent by "
                        + "carrier.";
            }
            prefs(app).edit()
                    .putString("pool_state",
                            "unreachable")
                    .putString("last_error",
                            msg(t))
                    .putLong("pool_next_try",
                            System
                                    .currentTimeMillis()
                                    + 60L * 1000)
                    .apply();
            applyStatus(app, id, "queued", "",
                    "relay pool",
                    WAITING_NOTE + " (relay "
                            + "unreachable: "
                            + msg(t)
                            + "; retrying)");
            StartupGuard.breadcrumb(app,
                    MARKER + " pool post failed "
                            + t);
            return "Sending via gateway pool "
                    + "to " + dest
                    + " — queued, " + WAITING_NOTE
                    + " (relay unreachable; "
                    + "will retry).";
        }
    }

    /** Poll pool inbox + pending job
     *  statuses; repost unposted jobs;
     *  expire at 24h. Bounded. */
    private static void pollPool(Context ctx) {
        long now = System.currentTimeMillis();
        // Expire / repost first.
        JSONObject jobs = poolJobs(ctx);
        List<String> ids = new ArrayList<>();
        java.util.Iterator<String> it =
                jobs.keys();
        while (it.hasNext()) ids.add(it.next());
        int reposted = 0;
        for (String id : ids) {
            JSONObject j = jobs
                    .optJSONObject(id);
            if (j == null) continue;
            long expiry = j.optLong("expiry",
                    now + JOB_EXPIRY_MS);
            if (now > expiry) {
                applyStatus(ctx, id, "failed",
                        "expired " + WAITING_NOTE
                                + " (24h)",
                        "relay pool", "");
                dropPoolJob(ctx, id);
                continue;
            }
            if (!j.optBoolean("posted", false)
                    && reposted < 5
                    && now >= prefs(ctx).getLong(
                            "pool_next_try", 0)) {
                reposted++;
                postPoolJob(ctx, id,
                        j.optString("to"),
                        j.optString(
                                "conversation"),
                        j.optString("body"),
                        j.optLong("ts", now),
                        expiry);
            }
        }
        if (now < prefs(ctx).getLong(
                "pool_next_try", 0)
                && "not-deployed".equals(
                        prefs(ctx).getString(
                                "pool_state", ""))) {
            return; // backoff until deploy
        }
        try {
            RelayCore core = RelayClient.core(ctx);
            core.register();
            long since = prefs(ctx).getLong(
                    "pool_cursor", 0);
            Map<String, Object> inbox =
                    core.smsPoolInbox(since);
            prefs(ctx).edit()
                    .putString("pool_state",
                            "reachable")
                    .putLong("pool_last_ok", now)
                    .remove("last_error")
                    .apply();
            long cursor = since;
            // Job status updates.
            for (String key : new String[] {
                    "jobs", "statuses",
                    "updates" }) {
                for (Object o : RelayJson.arr(
                        inbox.get(key))) {
                    Map<String, Object> m =
                            RelayJson.obj(o);
                    String id = RelayJson.str(m,
                            "id");
                    String status = RelayJson
                            .str(m, "status");
                    if (!id.isEmpty()
                            && !status.isEmpty()) {
                        applyPoolStatusMap(ctx, id,
                                m);
                    }
                    cursor = Math.max(cursor,
                            RelayJson.lng(m, "seq",
                                    cursor));
                }
            }
            // Inbound replies sms_in addressed
            // to my pubkey/control number.
            String mine = CallManager
                    .myNumber(ctx);
            for (String key : new String[] {
                    "messages", "inbox",
                    "replies" }) {
                for (Object o : RelayJson.arr(
                        inbox.get(key))) {
                    Map<String, Object> m =
                            RelayJson.obj(o);
                    cursor = Math.max(cursor,
                            RelayJson.lng(m, "seq",
                                    cursor));
                    try {
                        JSONObject env =
                                new JSONObject();
                        env.put("v", 1);
                        env.put("kind", "sms_in");
                        env.put("id", RelayJson
                                .str(m, "id"));
                        env.put("control",
                                RelayJson.str(m,
                                        "control"));
                        env.put("conversation",
                                RelayJson.str(m,
                                        "conversation"));
                        env.put("from", RelayJson
                                .str(m, "from"));
                        env.put("body", RelayJson
                                .str(m, "body"));
                        // 3.388: pass dictionary
                        // encoding through to
                        // handle(), which decodes
                        // (plain when absent).
                        env.put("encoding",
                                RelayJson.str(m,
                                        "encoding"));
                        env.put("teach", RelayJson
                                .str(m, "teach"));
                        env.put("wdt", RelayJson
                                .str(m, "wdt"));
                        env.put("unmatched",
                                RelayJson.bool(m,
                                        "unmatched"));
                        env.put("ambiguous",
                                RelayJson.bool(m,
                                        "ambiguous"));
                        env.put("route", RelayJson
                                .str(m, "route")
                                .isEmpty()
                                ? "relay pool"
                                : RelayJson.str(m,
                                        "route"));
                        env.put("ts", RelayJson
                                .lng(m, "ts", now));
                        handle(ctx, env, mine);
                    } catch (Throwable t) {
                        StartupGuard.breadcrumb(
                                ctx, MARKER
                                        + " pool sms_in"
                                        + " bad " + t);
                    }
                }
            }
            long next = RelayJson.lng(inbox,
                    "nextSince", 0);
            if (next == 0) {
                next = RelayJson.lng(inbox,
                        "cursor", 0);
            }
            if (next > cursor) cursor = next;
            if (cursor > since) {
                prefs(ctx).edit().putLong(
                        "pool_cursor", cursor)
                        .apply();
            }
            // Per-job status for still-pending
            // jobs the inbox didn't cover.
            JSONObject pending = poolJobs(ctx);
            int checked = 0;
            java.util.Iterator<String> pit =
                    pending.keys();
            while (pit.hasNext()
                    && checked < 10) {
                String id = pit.next();
                JSONObject j = pending
                        .optJSONObject(id);
                if (j == null || !j.optBoolean(
                        "posted", false)) {
                    continue;
                }
                checked++;
                try {
                    Map<String, Object> r = core
                            .smsJobGet(id);
                    Map<String, Object> job =
                            RelayJson.obj(
                                    r.get("job"));
                    applyPoolStatusMap(ctx, id,
                            job.isEmpty() ? r
                                    : job);
                } catch (Throwable t) {
                    if (is404(t)) break;
                }
            }
        } catch (Throwable t) {
            if (is404(t)) {
                prefs(ctx).edit()
                        .putString("pool_state",
                                "not-deployed")
                        .putLong("pool_next_try",
                                now + 5L * 60 * 1000)
                        .apply();
            } else {
                prefs(ctx).edit()
                        .putString("pool_state",
                                "unreachable")
                        .putString("last_error",
                                msg(t))
                        .apply();
            }
            StartupGuard.breadcrumb(ctx,
                    MARKER + " pool poll failed "
                            + t);
        }
    }

    private static void applyPoolStatusMap(
            Context ctx, String id,
            Map<String, Object> m) {
        String status = RelayJson.str(m,
                "status");
        if (status.isEmpty()) return;
        String route = RelayJson.str(m, "route");
        if (route.isEmpty()) route = "relay pool";
        boolean waiting = "queued".equals(status);
        applyStatus(ctx, id, status,
                RelayJson.str(m, "error"), route,
                waiting ? WAITING_NOTE : "");
        if ("delivered".equals(status)
                || "failed".equals(status)) {
            dropPoolJob(ctx, id);
        }
        StartupGuard.breadcrumb(ctx,
                MARKER + " pool status " + status
                        + " id=" + id);
    }

    // ---- send ----

    /** 3.387 pool send: local entry
     *  stored first (queued, waiting for
     *  gateway/relay pool), signed job
     *  posted to the pool; status moves
     *  queued -> relayed (atomically
     *  claimed) -> sent/delivered/failed.
     *  Safeguards first: recipient format,
     *  STOP opt-out, rate cap, body cap.
     *  Blocked sends land failed in thread
     *  with the honest reason; queued pool
     *  jobs are never carrier-sent. */
    public static void send(Context ctx,
            String to, String body, Cb cb) {
        final Context app =
                ctx.getApplicationContext();
        final String dest = normalize(to);
        final String conversation =
                conversationFor(app, dest);
        final String id =
                UUID.randomUUID().toString();
        final long ts =
                System.currentTimeMillis();
        final long expiry = ts + JOB_EXPIRY_MS;
        MmscIms.Stored st =
                new MmscIms.Stored();
        st.kind = KIND;
        st.from = dest;
        st.body = body;
        st.time = ts;
        st.mine = true;
        st.id = id;
        st.status = "queued";
        st.conversation = conversation;
        st.route = "relay pool";
        st.note = WAITING_NOTE;
        MmscIms.storeOne(app, st);
        noteConversation(app, conversation,
                dest, "queued");
        String block = "";
        if (!validRecipient(dest)) {
            block = "recipient " + dest
                    + " is not a valid phone "
                    + "number for the gateway "
                    + "pool";
        } else if (body == null
                || body.trim().isEmpty()) {
            block = "empty text";
        } else if (body.length() > 1600) {
            block = "text too long for "
                    + "gateway pool (1600 "
                    + "character cap)";
        } else if (optedOut(app, dest)
                && !isStartWord(body)) {
            block = dest + " sent STOP and "
                    + "opted out; gateway texts "
                    + "to them are blocked "
                    + "(START clears it)";
        } else {
            block = rateCheckAndRecord(app);
        }
        if (!block.isEmpty()) {
            applyStatus(app, id, "failed",
                    block, "relay pool", "");
            StartupGuard.breadcrumb(app,
                    MARKER + " pool send blocked "
                            + dest + ": " + block);
            if (cb != null) {
                final String r =
                        "Gateway send blocked: "
                                + block;
                MAIN.post(() -> cb.done(r));
            }
            return;
        }
        putPoolJob(app, id, dest, conversation,
                body, ts, expiry, false);
        new Thread(() -> {
            String result = postPoolJob(app, id,
                    dest, conversation, body,
                    ts, expiry);
            if (cb != null) {
                MAIN.post(() -> cb.done(result));
            }
            pollQuiet(app);
        }, "sms-gateway-send").start();
    }

    // ---- inbound poll ----

    public static void pollQuiet(
            Context ctx) {
        final Context app =
                ctx.getApplicationContext();
        if (app == null || !active(app)) {
            return;
        }
        new Thread(() -> pollNow(app),
                "sms-gateway-poll").start();
    }

    /** Bounded poll, throttled: 5s while a
     *  send is queued/sending/relayed, else
     *  20s. Called from the subscription
     *  poll loop, wake heartbeat, Messages
     *  open and after sends. Pool inbox/
     *  statuses first (no pairing); legacy
     *  paired channel second, only when a
     *  pairing exists. Cursors persisted,
     *  ids deduped. */
    /** 3.388: instant wake (WebRTC
     *  datachannel notify / FCM data
     *  wake): poll now, bypassing the
     *  slow-poll throttle. Authoritative
     *  state still comes from the signed
     *  pool endpoints; hint = "go look". */
    public static void pollNowForce(
            Context ctx) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null || !active(app)) {
            return;
        }
        lastPollMs = 0;
        new Thread(() -> pollNow(app),
                "sms-gateway-wake").start();
    }

    public static synchronized void pollNow(
            Context ctx) {
        if (polling || !active(ctx)) return;
        long now = System.currentTimeMillis();
        long wait = queueCount(ctx) > 0
                ? 5000 : 20000;
        if (now - lastPollMs < wait) return;
        polling = true;
        lastPollMs = now;
        try {
            // 3.388: keep notify channel /
            // FCM registration warm (bounded,
            // battery-gated inside).
            try {
                SmsNotify388.ensure(ctx);
                FcmWake388.ensure(ctx);
            } catch (Throwable t) {
            }
            // 3.387 pool primary: inbox +
            // job statuses + repost/expire,
            // no pairing needed.
            pollPool(ctx);
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    MARKER + " pool poll error "
                            + t);
        }
        if (!paired(ctx)) {
            polling = false;
            return;
        }
        try {
            RelayCore core =
                    RelayClient.core(ctx);
            core.register();
            String channel = channelId(ctx);
            String gwPub = gatewayPub(ctx);
            byte[] key = channelKey(ctx);
            String mine =
                    CallManager.myNumber(ctx);
            long cursor = prefs(ctx)
                    .getLong("cursor", 0);
            for (int page = 0; page < 5;
                    page++) {
                RelayCore.PullResult pull =
                        core.pullMessages(
                                channel, cursor,
                                100);
                for (RelayCore.Msg m
                        : pull.messages) {
                    if (m.seq > cursor) {
                        cursor = m.seq;
                    }
                    if (!gwPub.equals(m.sender)) {
                        continue; // ours/others
                    }
                    try {
                        String json = new String(
                                RelayCrypto.open(key,
                                        m.ciphertext),
                                StandardCharsets
                                        .UTF_8);
                        handle(ctx,
                                new JSONObject(json),
                                mine);
                    } catch (Throwable t) {
                        StartupGuard.breadcrumb(
                                ctx, MARKER
                                        + " bad "
                                        + "envelope "
                                        + t);
                    }
                }
                prefs(ctx).edit()
                        .putLong("cursor", cursor)
                        .apply();
                if (pull.messages.size() < 100) {
                    break;
                }
            }
            prefs(ctx).edit()
                    .putLong("last_poll", now)
                    .remove("last_error")
                    .apply();
        } catch (Throwable t) {
            prefs(ctx).edit()
                    .putString("last_error",
                            msg(t))
                    .apply();
            StartupGuard.breadcrumb(ctx,
                    MARKER + " poll failed "
                            + t);
        } finally {
            polling = false;
        }
    }

    private static boolean seen(Context ctx,
            String id) {
        try {
            JSONArray a = new JSONArray(
                    prefs(ctx).getString(
                            "seen_ids", "[]"));
            for (int i = 0; i < a.length();
                    i++) {
                if (id.equals(a.optString(i))) {
                    return true;
                }
            }
            a.put(id);
            JSONArray keep = new JSONArray();
            for (int i = Math.max(0,
                    a.length() - 300);
                    i < a.length(); i++) {
                keep.put(a.optString(i));
            }
            prefs(ctx).edit().putString(
                    "seen_ids", keep.toString())
                    .apply();
        } catch (Throwable t) {
        }
        return false;
    }

    private static void handle(Context ctx,
            JSONObject env, String mine) {
        if (env.optInt("v", 0) != 1) return;
        if (!mine.isEmpty()
                && !mine.equals(env
                        .optString("control"))) {
            return;
        }
        String kind = env.optString("kind");
        String id = env.optString("id");
        String status = env.optString("status");
        String conversation = env
                .optString("conversation", "");
        long ts = env.optLong("ts",
                System.currentTimeMillis());
        if ("hello".equals(kind)) {
            prefs(ctx).edit()
                    .putLong("hello_at", ts)
                    .putString("sim_number",
                            env.optString("from"))
                    .putString("gateway_status",
                            status.isEmpty()
                                    ? "online"
                                    : status)
                    .apply();
            StartupGuard.breadcrumb(ctx,
                    MARKER + " hello sim="
                            + env.optString("from")
                            + " status=" + status);
            // 3.387: hello = gateway (re)join;
            // resend forward config to resync.
            sendConfig(ctx);
            return;
        }
        if ("sms_config_ack".equals(kind)) {
            // 3.387: gateway applied the
            // forward mode, or its owner has
            // not consented there yet. May
            // carry gatewayMode coexist|
            // invisible + defaultSmsApp label.
            SharedPreferences.Editor e =
                    prefs(ctx).edit()
                            .putString(
                                    "forward_ack_mode",
                                    env.optString(
                                            "forwardMode"))
                            .putString(
                                    "forward_ack_status",
                                    status)
                            .putLong(
                                    "forward_ack_at",
                                    ts);
            String gm = env.optString(
                    "gatewayMode", "");
            if (!gm.isEmpty()) {
                e.putString("gateway_mode", gm);
            }
            String dsa = env.optString(
                    "defaultSmsApp", "");
            if (!dsa.isEmpty()) {
                e.putString("default_sms_app",
                        dsa);
            }
            e.apply();
            StartupGuard.breadcrumb(ctx,
                    MARKER + " sms_config_ack "
                            + env.optString(
                                    "forwardMode")
                            + " " + status
                            + " gatewayMode=" + gm);
            return;
        }
        if ("sms_status".equals(kind)) {
            String recipient = normalize(env
                    .optString("to"));
            if (conversation.isEmpty()
                    && !recipient.isEmpty()) {
                conversation = conversationFor(
                        ctx, recipient);
            }
            if (recipient.isEmpty()
                    && !conversation.isEmpty()) {
                recipient = recipientFor(ctx,
                        conversation);
            }
            boolean found = MmscIms
                    .updateStatus(ctx, id,
                            status,
                            env.optString("error"));
            if (!found
                    && !env.optString("body")
                            .isEmpty()) {
                MmscIms.Stored st =
                        new MmscIms.Stored();
                st.kind = KIND;
                st.from = recipient;
                st.body = decodeBody(env).text;
                st.time = ts;
                st.mine = true;
                st.id = id;
                st.status = status;
                st.error =
                        env.optString("error");
                st.conversation = conversation;
                MmscIms.storeOne(ctx, st);
            }
            noteConversation(ctx, conversation,
                    recipient, status);
            StartupGuard.breadcrumb(ctx,
                    MARKER + " sms_status "
                            + status + " conv="
                            + conversation);
            return;
        }
        if ("sms_in".equals(kind)) {
            if (!id.isEmpty() && seen(ctx, id)) {
                return;
            }
            String from = normalize(env
                    .optString("from"));
            // 3.387: unmatched (not tied to a
            // Control conversation) and
            // ambiguous (sender matched
            // several) land in the sender
            // thread sms:<from> as a normal
            // SMS thread, gateway-origin, so
            // replying there goes to the
            // sender via the gateway.
            boolean unmatched = env
                    .optBoolean("unmatched",
                            false);
            boolean ambiguous = env
                    .optBoolean("ambiguous",
                            false);
            String route = env.optString(
                    "route", "");
            if (unmatched || ambiguous
                    || conversation.isEmpty()) {
                conversation = "sms:" + from;
            }
            String recipient = (unmatched
                    || ambiguous) ? from
                    : recipientFor(ctx,
                            conversation);
            if (recipient.isEmpty()) {
                recipient = from;
            }
            // 3.388: decode dictionary-
            // encoded sms_in; plain fallback
            // is the body exactly as sent.
            WordDict.Result decoded =
                    decodeBody(env);
            if (env.optString("encoding", "")
                    .toLowerCase(
                            java.util.Locale.US)
                    .startsWith(ENC_WORDDICT)) {
                try {
                    DictStore.noteReceived(
                            conversation, decoded);
                } catch (Throwable t) {
                }
            }
            MmscIms.Stored st =
                    new MmscIms.Stored();
            st.kind = KIND;
            st.from = recipient;
            st.body = decoded.text;
            st.time = ts > 0 ? ts
                    : System.currentTimeMillis();
            st.mine = false;
            st.id = id;
            st.status = "received";
            st.conversation = conversation;
            st.route = route;
            st.note = ambiguous
                    ? AMBIGUOUS_NOTE : "";
            if (decoded.note != null
                    && !decoded.note.isEmpty()) {
                st.note = (st.note.isEmpty()
                        ? "" : st.note + " · ")
                        + decoded.note;
            }
            // 3.387 STOP/START opt-out words.
            noteOptWord(ctx, recipient,
                    st.body);
            if (isStopWord(st.body)) {
                st.note = (st.note.isEmpty()
                        ? "" : st.note + " · ")
                        + "recipient opted out "
                        + "(STOP); future "
                        + "gateway texts blocked";
            }
            MmscIms.storeOne(ctx, st);
            noteGatewayThread(ctx, conversation,
                    recipient, route, unmatched,
                    ambiguous);
            prefs(ctx).edit()
                    .putString("last_route",
                            route)
                    .putBoolean("last_unmatched",
                            unmatched)
                    .putBoolean("last_ambiguous",
                            ambiguous)
                    .apply();
            notifyIncoming(ctx, recipient,
                    st.body);
            StartupGuard.breadcrumb(ctx,
                    MARKER + " " + MARKER_DICT
                            + " sms_in "
                            + recipient + " conv="
                            + conversation
                            + " unmatched="
                            + unmatched
                            + " ambiguous="
                            + ambiguous
                            + " route=" + route);
            if (paired(ctx)) {
                try {
                    post(ctx, envelope(ctx,
                            "ack", id,
                            conversation,
                            recipient, "", "",
                            "received", ""));
                } catch (Throwable t) {
                }
            }
            return;
        }
        // ack and anything else: record only.
        prefs(ctx).edit()
                .putLong("last_ack", ts).apply();
    }

    private static void notifyIncoming(
            Context ctx, String from,
            String body) {
        try {
            NotificationManager nm =
                    (NotificationManager) ctx
                            .getSystemService(
                                    Context
                                            .NOTIFICATION_SERVICE);
            if (nm == null) return;
            nm.createNotificationChannel(
                    new NotificationChannel(
                            "sms_gateway_386",
                            "Text messages",
                            NotificationManager
                                    .IMPORTANCE_DEFAULT));
            nm.notify(9386,
                    new Notification.Builder(ctx,
                            "sms_gateway_386")
                            .setSmallIcon(R.drawable
                                    .ic_notify_chat)
                            .setColor(Ui
                                    .alertColor())
                            .setContentTitle(from)
                            .setContentText(body)
                            .setStyle(new Notification
                                    .BigTextStyle()
                                    .bigText(body))
                            .setAutoCancel(true)
                            .build());
        } catch (Throwable t) {
        }
    }

    // ---- status ----

    public static int queueCount(
            Context ctx) {
        int n = 0;
        try {
            for (MmscIms.Stored st : MmscIms
                    .storedMessages(ctx)) {
                if (KIND.equals(st.kind)
                        && st.mine
                        && ("queued".equals(
                                st.status)
                                || "sending"
                                        .equals(st
                                                .status)
                                || "relayed"
                                        .equals(st
                                                .status))) {
                    n++;
                }
            }
        } catch (Throwable t) {
        }
        return n;
    }

    public static String statusText(
            Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("Module: ")
                .append(moduleOn(ctx)
                        ? "on" : "off")
                .append(" · Mode: ")
                .append(modeLabel(mode(ctx)))
                .append("\nThis phone: ")
                .append(serviceText(ctx));
        // 3.387 pool state (primary, no
        // pairing needed).
        String poolState = prefs(ctx)
                .getString("pool_state", "");
        sb.append("\nGateway pool: no "
                + "pairing needed — any "
                + "consenting gateway can "
                + "claim a queued text");
        if ("not-deployed".equals(poolState)) {
            sb.append("\nPool: "
                    + WAITING_NOTE
                    + " — relay pool endpoint "
                    + "not deployed yet; jobs "
                    + "stay queued, retry with "
                    + "backoff, expire in 24h, "
                    + "never carrier-sent");
        } else if ("reachable".equals(
                poolState)) {
            sb.append("\nPool: relay "
                    + "reachable");
            long ok = prefs(ctx).getLong(
                    "pool_last_ok", 0);
            if (ok > 0) {
                sb.append(" · last pool poll ")
                        .append(ago(ok));
            }
        } else if ("unreachable".equals(
                poolState)) {
            sb.append("\nPool: relay "
                    + "unreachable — jobs stay "
                    + "queued, " + WAITING_NOTE);
        } else {
            sb.append("\nPool: not polled "
                    + "yet — queued texts wait "
                    + "for a gateway to claim "
                    + "them (relayed)");
        }
        sb.append("\nPool job bodies: "
                + "dictionary-encoded "
                + "(worddict, plain fallback); "
                + "dictionary-encoded replies "
                + "decoded, plain replies "
                + "unchanged");
        sb.append("\nInstant wake: ")
                .append(SmsNotify388
                        .statusLine(ctx));
        sb.append("\nFCM wake: ")
                .append(FcmWake388
                        .statusLine(ctx));
        sb.append("\nWake work: ")
                .append(WakeWork388
                        .statusLine(ctx));
        sb.append("\nPool jobs pending: ")
                .append(poolPendingCount(ctx))
                .append(" · rate cap ")
                .append(RATE_PER_HOUR)
                .append("/hour, ")
                .append(RATE_PER_DAY)
                .append("/day · expiry 24h");
        if (!paired(ctx)) {
            sb.append("\nLegacy paired "
                    + "gateway: none (optional "
                    + "fallback only)");
            sb.append("\nGateway forward: ")
                    .append(forwardLabel(
                            forwardMode(ctx)))
                    .append(" (gateway-side "
                            + "consent setting; "
                            + "sent to a legacy "
                            + "paired gateway if "
                            + "one is paired)");
            sb.append("\nQueue: ")
                    .append(queueCount(ctx))
                    .append(" waiting");
            String err0 = prefs(ctx)
                    .getString("last_error", "");
            if (!err0.isEmpty()) {
                sb.append("\nLast poll error: ")
                        .append(err0);
            }
            return sb.toString();
        }
        sb.append("\nLegacy paired gateway: ")
                .append(gatewayCode(ctx))
                .append(" (fallback if pool "
                        + "endpoint unavailable)");
        String sim = prefs(ctx).getString(
                "sim_number", "");
        long hello = prefs(ctx)
                .getLong("hello_at", 0);
        if (hello > 0) {
            sb.append("\nGateway: ")
                    .append(prefs(ctx)
                            .getString(
                                    "gateway_status",
                                    "online"));
            if (!sim.isEmpty()) {
                sb.append(" · SIM ").append(sim);
            }
            sb.append(" · last hello ")
                    .append(ago(hello));
        } else {
            sb.append("\nLegacy gateway: "
                    + "no hello yet.");
        }
        // 3.387 forward mode + ack state.
        String fwd = forwardMode(ctx);
        sb.append("\nGateway forward: ")
                .append(forwardLabel(fwd));
        String ackStatus = prefs(ctx)
                .getString("forward_ack_status",
                        "");
        String ackMode = prefs(ctx).getString(
                "forward_ack_mode", "");
        if ("consent-needed".equals(ackStatus)) {
            sb.append("\nForward status: "
                    + "gateway consent needed "
                    + "on gateway phone");
        } else if ("applied".equals(ackStatus)
                && !ackMode.isEmpty()) {
            sb.append("\nForward status: "
                    + "applied on gateway (")
                    .append(forwardLabel(ackMode))
                    .append(")");
            if (!ackMode.equals(fwd)) {
                sb.append(" — resyncing to ")
                        .append(forwardLabel(fwd));
            }
        } else {
            sb.append("\nForward status: "
                    + "waiting for gateway to "
                    + "apply (sent on pair, "
                    + "hello and change)");
        }
        String gwMode = prefs(ctx).getString(
                "gateway_mode", "");
        String defApp = prefs(ctx).getString(
                "default_sms_app", "");
        if ("coexist".equals(gwMode)) {
            sb.append("\nGateway mode: "
                    + "coexist — owner SMS app "
                    + "untouched and notifies "
                    + "their own texts; "
                    + "forwarded copies come "
                    + "here but rows remain in "
                    + "that app");
            if (!defApp.isEmpty()) {
                sb.append(" (default SMS "
                        + "app: ")
                        .append(defApp)
                        .append(")");
            }
        } else if ("invisible".equals(gwMode)) {
            sb.append("\nGateway mode: "
                    + "invisible — gateway is "
                    + "the default SMS app; "
                    + "forwarded texts hidden "
                    + "there, owner's own texts "
                    + "handled/notified in the "
                    + "gateway app");
            if (!defApp.isEmpty()) {
                sb.append(" (default SMS "
                        + "app: ")
                        .append(defApp)
                        .append(")");
            }
        } else if (!defApp.isEmpty()) {
            sb.append("\nGateway default SMS "
                    + "app: ").append(defApp);
        }
        String lastRoute = prefs(ctx)
                .getString("last_route", "");
        if (!lastRoute.isEmpty()) {
            sb.append("\nLast forwarded route: ")
                    .append(lastRoute);
            if (prefs(ctx).getBoolean(
                    "last_unmatched", false)) {
                sb.append(" (unmatched)");
            }
            if (prefs(ctx).getBoolean(
                    "last_ambiguous", false)) {
                sb.append(" (ambiguous)");
            }
        }
        sb.append("\nQueue: ")
                .append(queueCount(ctx))
                .append(" waiting");
        String err = prefs(ctx).getString(
                "last_error", "");
        if (!err.isEmpty()) {
            sb.append("\nLast poll error: ")
                    .append(err);
        }
        return sb.toString();
    }

    public static String modeLabel(
            String mode) {
        if (MODE_ALWAYS.equals(mode)) {
            return "Always via gateway";
        }
        if (MODE_OFF.equals(mode)) {
            return "Off";
        }
        return "Auto when no service";
    }

    private static String ago(long ts) {
        long s = Math.max(0,
                (System.currentTimeMillis() - ts)
                        / 1000);
        if (s < 60) return s + "s ago";
        if (s < 3600) return (s / 60) + "m ago";
        return (s / 3600) + "h ago";
    }

    private static String msg(Throwable t) {
        String m = t.getMessage();
        return m == null || m.isEmpty()
                ? t.getClass().getSimpleName()
                : m;
    }

    /** Status line shown under a gateway
     *  bubble in thread. */
    public static String bubbleStatus(
            MmscIms.Stored st) {
        if (st == null || st.status == null
                || st.status.isEmpty()) {
            return "SMS via gateway";
        }
        String s = "SMS via gateway · "
                + st.status;
        if ("failed".equals(st.status)
                && st.error != null
                && !st.error.isEmpty()) {
            s += " — " + st.error;
        }
        // 3.387: ambiguous note + route.
        if (st.note != null
                && !st.note.isEmpty()) {
            s += " — " + st.note;
        }
        if (st.route != null
                && !st.route.isEmpty()) {
            s += " · route " + st.route;
        }
        return s;
    }
}
