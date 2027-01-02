/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.concurrent.AbstractCircuitBreaker;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;

public final class RelayCore {
    public static final String BASE = "https://relay.eyeknow.app";
    private final byte[] pub;
    public final String pubB64;
    private final byte[] seed;

    public static final class ChannelInfo {
        public long lastSeq;
        public int memberCount;
        public boolean open;
        public String id = "";
        public String creator = "";
    }

    public static final class IceServer {
        public final List<String> urls = new ArrayList();
        public String username = "";
        public String credential = "";
    }

    public static final class Msg {
        public long seq;
        public String sender = "";
        public String clientMsgId = "";
        public String ciphertext = "";
        public String createdAt = "";
    }

    public static final class PostResult {
        public boolean duplicate;
        public long seq;
    }

    public static final class PresenceSummary {
        public String channelId = "";
        public int tuned = 0;
        public int background = 0;
        public final List<PresenceUser> users = new ArrayList();
    }

    public static final class PresenceUser {
        public String pubkey = "";
        public String state = "";
        public String label = "";
    }

    public static final class PullResult {
        public final List<Msg> messages = new ArrayList();
        public long nextAfter;
    }

    public static final class SfuPublisher {
        public String pubkey = "";
        public String sessionId = "";
        public String trackName = "";
    }

    public static final class Signal {
        public long seq;
        public String callId = "";
        public String sender = "";
        public String kind = "";
        public String payload = "";
    }

    public static final class RelayException extends Exception {
        public final String code;
        public final int http;

        RelayException(int i, String str, String str2) {
            super(str2);
            this.http = i;
            this.code = str;
        }
    }

    public RelayCore(byte[] bArr) {
        this.seed = (byte[]) bArr.clone();
        this.pub = RelayKeys.publicFromSeed(bArr);
        this.pubB64 = RelayKeys.b64Url(this.pub);
    }

    public byte[] publicKey() {
        return (byte[]) this.pub.clone();
    }

    public boolean register() throws Exception {
        return RelayJson.bool(call("POST", "/v1/devices", "{\"pubkey\":\"" + this.pubB64 + "\"}"), "created");
    }

    public List<ChannelInfo> listChannels() throws Exception {
        Map<String, Object> mapCall = call("GET", "/v1/channels", null);
        ArrayList arrayList = new ArrayList();
        Iterator<Object> it = RelayJson.arr(mapCall.get("channels")).iterator();
        while (it.hasNext()) {
            Map<String, Object> mapObj = RelayJson.obj(it.next());
            ChannelInfo channelInfo = new ChannelInfo();
            channelInfo.id = RelayJson.str(mapObj, "id");
            channelInfo.open = RelayJson.bool(mapObj, AbstractCircuitBreaker.PROPERTY_NAME);
            channelInfo.creator = RelayJson.str(mapObj, "creator");
            channelInfo.memberCount = (int) RelayJson.lng(mapObj, "memberCount", 0L);
            channelInfo.lastSeq = RelayJson.lng(mapObj, "lastSeq", 0L);
            arrayList.add(channelInfo);
        }
        return arrayList;
    }

    public boolean addMember(String str, String str2) throws Exception {
        return RelayJson.bool(call("POST", "/v1/channels/" + encodePath(str) + "/members", "{\"pubkey\":\"" + str2 + "\"}"), "added");
    }

    public PostResult postMessage(String str, String str2, String str3) throws Exception {
        Map<String, Object> mapCall = call("POST", "/v1/channels/" + encodePath(str) + "/messages", "{\"clientMsgId\":\"" + str2 + "\",\"ciphertext\":\"" + str3 + "\"}");
        PostResult postResult = new PostResult();
        postResult.seq = RelayJson.lng(mapCall, "seq", -1L);
        postResult.duplicate = RelayJson.bool(mapCall, "duplicate");
        return postResult;
    }

    public void postPresence(String str, String str2, String str3) throws Exception {
        String strEsc = esc(str);
        String strEsc2 = esc(str2);
        if (str3 == null) {
            str3 = "";
        }
        call("POST", "/v1/presence", "{\"channelId\":\"" + strEsc + "\",\"state\":\"" + strEsc2 + "\",\"label\":\"" + esc(str3) + "\"}");
    }

    public List<PresenceSummary> getPresenceBulk(List<String> list) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (String str : list) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(encodePath(str));
        }
        Map<String, Object> mapCall = call("GET", "/v1/presence?channels=" + String.valueOf(sb), null);
        ArrayList arrayList = new ArrayList();
        Iterator<Object> it = RelayJson.arr(mapCall.get("channels")).iterator();
        while (it.hasNext()) {
            Map<String, Object> mapObj = RelayJson.obj(it.next());
            PresenceSummary presenceSummary = new PresenceSummary();
            presenceSummary.channelId = RelayJson.str(mapObj, "channelId");
            presenceSummary.tuned = (int) RelayJson.lng(mapObj, "tuned", 0L);
            presenceSummary.background = (int) RelayJson.lng(mapObj, "background", 0L);
            Iterator<Object> it2 = RelayJson.arr(mapObj.get("users")).iterator();
            while (it2.hasNext()) {
                Map<String, Object> mapObj2 = RelayJson.obj(it2.next());
                PresenceUser presenceUser = new PresenceUser();
                presenceUser.pubkey = RelayJson.str(mapObj2, "pubkey");
                presenceUser.state = RelayJson.str(mapObj2, "state");
                presenceUser.label = RelayJson.str(mapObj2, AnnotatedPrivateKey.LABEL);
                presenceSummary.users.add(presenceUser);
            }
            arrayList.add(presenceSummary);
        }
        return arrayList;
    }

    public int proposeWords(List<String> list) throws Exception {
        return (int) RelayJson.lng(call("POST", "/v1/dict/proposals", DictSubmit.proposalBody(list)), "accepted", 0L);
    }

    public PullResult pullMessages(String str, long j, int i) throws Exception {
        Map<String, Object> mapCall = call("GET", "/v1/channels/" + encodePath(str) + "/messages?after=" + j + "&limit=" + i, null);
        PullResult pullResult = new PullResult();
        pullResult.nextAfter = RelayJson.lng(mapCall, "nextAfter", j);
        Iterator<Object> it = RelayJson.arr(mapCall.get("messages")).iterator();
        while (it.hasNext()) {
            Map<String, Object> mapObj = RelayJson.obj(it.next());
            Msg msg = new Msg();
            msg.seq = RelayJson.lng(mapObj, "seq", 0L);
            msg.sender = RelayJson.str(mapObj, "sender");
            msg.clientMsgId = RelayJson.str(mapObj, "clientMsgId");
            msg.ciphertext = RelayJson.str(mapObj, "ciphertext");
            msg.createdAt = RelayJson.str(mapObj, "createdAt");
            pullResult.messages.add(msg);
        }
        return pullResult;
    }

    public Map<String, Object> claimNumber(int i) throws Exception {
        // 3.389 five-digit-default-3.389: every account
        // creation/claim road asks for a 5-digit number,
        // whatever a legacy caller passes. Old numbers
        // stay on the account as aliases (see "numbers").
        return call("POST", "/v1/numbers/claim", "{\"digits\":5}");
    }

    public String claimNumber() throws Exception {
        return RelayJson.str(claimNumber(5), SubscriptionService.EXTRA_NUMBER);
    }

    public String lookupNumber(String str) throws Exception {
        try {
            return RelayJson.str(call("GET", "/v1/numbers/lookup?number=" + str, null), "pubkey");
        } catch (RelayException e) {
            if ("unknown_number".equals(e.code)) {
                return "";
            }
            throw e;
        }
    }

    public Map<String, Object> smsRegister(String str, String str2, String str3) throws Exception {
        String strEsc = esc(str);
        String strEsc2 = esc(str2);
        if (str3 == null) {
            str3 = "";
        }
        return call("POST", "/v1/sms/numbers", "{\"provider\":\"" + strEsc + "\",\"number\":\"" + strEsc2 + "\",\"providerNumberId\":\"" + esc(str3) + "\"}");
    }

    public Map<String, Object> smsInbox(long j) throws Exception {
        return call("GET", "/v1/sms/inbox?since=" + j, null);
    }

    public void smsAck(long j) throws Exception {
        call("POST", "/v1/sms/ack", "{\"upToSeq\":" + j + "}");
    }

    public boolean smsOptedOut(String str, String str2) throws Exception {
        return RelayJson.bool(call("GET", "/v1/sms/optout?numberId=" + encodePath(str) + "&peer=" + encodePath(str2), null), "optedOut");
    }

    public void smsRemoveNumber(String str) throws Exception {
        call("DELETE", "/v1/sms/numbers/" + encodePath(str), null);
    }

    public long postSignal(String str, String str2, String str3, String str4) throws Exception {
        String strEsc = esc(str);
        String strEsc2 = esc(str2);
        String strEsc3 = esc(str3);
        if (str4 == null) {
            str4 = "";
        }
        return RelayJson.lng(call("POST", "/v1/calls/signal", "{\"callId\":\"" + strEsc + "\",\"to\":\"" + strEsc2 + "\",\"kind\":\"" + strEsc3 + "\",\"payload\":\"" + esc(str4) + "\"}"), "seq", -1L);
    }

    public List<Signal> inboxSignals(long j) throws Exception {
        Map<String, Object> mapCall = call("GET", "/v1/calls/inbox?since=" + j, null);
        ArrayList arrayList = new ArrayList();
        Iterator<Object> it = RelayJson.arr(mapCall.get("signals")).iterator();
        while (it.hasNext()) {
            Map<String, Object> mapObj = RelayJson.obj(it.next());
            Signal signal = new Signal();
            signal.seq = RelayJson.lng(mapObj, "seq", 0L);
            signal.callId = RelayJson.str(mapObj, "callId");
            signal.sender = RelayJson.str(mapObj, "sender");
            signal.kind = RelayJson.str(mapObj, "kind");
            signal.payload = RelayJson.str(mapObj, AudioKeyPlayActivity.EXTRA_PAYLOAD);
            arrayList.add(signal);
        }
        return arrayList;
    }

    public Map<String, Object> voicemailGreeting(String str) throws Exception {
        return call("GET", "/v1/voicemail/greeting?pubkey=" + encodePath(str), null);
    }

    public void voicemailPutGreeting(String str, String str2, String str3) throws Exception {
        if (str == null) {
            str = "";
        }
        String strEsc = esc(str);
        if (str2 == null) {
            str2 = "";
        }
        String strEsc2 = esc(str2);
        if (str3 == null) {
            str3 = "";
        }
        call("POST", "/v1/voicemail/greeting", "{\"text\":\"" + strEsc + "\",\"mime\":\"" + strEsc2 + "\",\"audio\":\"" + esc(str3) + "\"}");
    }

    public Map<String, Object> voicemailDeposit(String str, String str2, String str3, int i, String str4, String str5, String str6) throws Exception {
        return callLong("POST", "/v1/voicemail", "{\"to\":\"" + esc(str) + "\",\"callId\":\"" + esc(str2) + "\",\"reason\":\"" + esc(str3) + "\",\"durationSec\":" + i + ",\"senderNumber\":\"" + esc(str4) + "\",\"mime\":\"" + esc(str5) + "\",\"audio\":\"" + esc(str6) + "\"}");
    }

    public Map<String, Object> voicemailList() throws Exception {
        return call("GET", "/v1/voicemail", null);
    }

    public Map<String, Object> voicemailAudio(String str) throws Exception {
        return call("GET", "/v1/voicemail/" + encodePath(str), null);
    }

    public void voicemailHeard(String str) throws Exception {
        call("POST", "/v1/voicemail/" + encodePath(str) + "/heard", "{}");
    }

    public void voicemailDelete(String str) throws Exception {
        call("DELETE", "/v1/voicemail/" + encodePath(str), null);
    }

    public Map<String, Object> mmscStatus() throws Exception {
        return call("GET", "/v1/mmsc/status", null);
    }

    public Map<String, Object> mmsSubmit(String str, String str2, String str3) throws Exception {
        return call("POST", "/v1/mmsc/submit", "{\"to\":\"" + esc(str) + "\",\"subject\":\"" + esc(str2) + "\",\"parts\":[{\"name\":\"note.txt\",\"contentType\":\"text/plain\",\"text\":\"" + esc(str3) + "\"}]}");
    }

    public Map<String, Object> mmsInbox() throws Exception {
        return call("GET", "/v1/mmsc/inbox", null);
    }

    public void mmsReport(String str, String str2) throws Exception {
        call("POST", "/v1/mmsc/" + encodePath(str) + SharePayload.PAGE_PATH + str2, "{}");
    }

    public Map<String, Object> imsRegister(String str) throws Exception {
        return call("POST", "/v1/ims/register", "{\"contact\":\"" + esc(str) + "\",\"expiresSec\":86400}");
    }

    public Map<String, Object> imsSend(String str, String str2, String str3) throws Exception {
        return call("POST", "/v1/ims/send", "{\"to\":\"" + esc(str) + "\",\"method\":\"" + esc(str2) + "\",\"body\":\"" + esc(str3) + "\"}");
    }

    public Map<String, Object> imsInbox() throws Exception {
        return call("GET", "/v1/ims/inbox", null);
    }

    public void imsAck(String str) throws Exception {
        call("POST", "/v1/ims/" + encodePath(str) + "/ack", "{}");
    }

    // 3.387 SMS gateway pool (no pairing):
    // signed job post / status / inbox.
    // POST /v1/sms/jobs {id,control,
    // conversation,to,body,ts,expiry};
    // GET /v1/sms/jobs/:id status;
    // GET /v1/sms/jobs/inbox?since= for
    // statuses + sms_in replies addressed
    // to this pubkey/control number (server
    // must route "inbox" before ":id").
    public Map<String, Object> smsJobPost(
            String json) throws Exception {
        return call("POST", "/v1/sms/jobs", json);
    }

    public Map<String, Object> smsJobGet(
            String id) throws Exception {
        return call("GET", "/v1/sms/jobs/"
                + encodePath(id), null);
    }

    public Map<String, Object> smsPoolInbox(
            long since) throws Exception {
        return call("GET",
                "/v1/sms/jobs/inbox?since="
                        + since, null);
    }

    // 3.388 WebRTC datachannel notify
    // (relay brokers presence + signaling
    // only; hints carry no content) and
    // FCM data-only wake token registry.
    public Map<String, Object>
            smsNotifyPresence(String role)
                    throws Exception {
        return call("POST",
                "/v1/sms/notify/presence",
                "{\"role\":\"" + esc(role)
                        + "\",\"ttlSeconds\":90}");
    }

    public Map<String, Object>
            smsNotifySignal(String sessionId,
                    String to, String kind,
                    String payload)
                    throws Exception {
        return call("POST",
                "/v1/sms/notify/signal",
                "{\"sessionId\":\""
                        + esc(sessionId)
                        + "\",\"to\":\"" + esc(to)
                        + "\",\"kind\":\""
                        + esc(kind)
                        + "\",\"payload\":\""
                        + esc(payload) + "\"}");
    }

    public Map<String, Object>
            smsNotifyInbox(long since)
                    throws Exception {
        return call("GET",
                "/v1/sms/notify/inbox?since="
                        + since, null);
    }

    public Map<String, Object>
            pushTokenRegister(String token)
                    throws Exception {
        return call("POST",
                "/v1/push/tokens",
                "{\"token\":\"" + esc(token)
                        + "\",\"platform\":"
                        + "\"android\","
                        + "\"categories\":["
                        + "\"messaging\","
                        + "\"walkie\","
                        + "\"sms\"]}");
    }

    public Map<String, Object> pushStatus()
            throws Exception {
        return call("GET", "/v1/push/status",
                null);
    }

    public Map<String, Object> sms5Send(String str, String str2) throws Exception {
        return call("POST", "/v1/sms5/send", "{\"to\":\"" + esc(str) + "\",\"text\":\"" + esc(str2) + "\"}");
    }

    public Map<String, Object> sms5Inbox() throws Exception {
        return call("GET", "/v1/sms5/inbox", null);
    }

    public void sms5Ack(String str) throws Exception {
        call("POST", "/v1/sms5/" + encodePath(str) + "/ack", "{}");
    }

    public List<IceServer> iceServers() throws Exception {
        Map<String, Object> mapCall = call("GET", "/v1/turn-credentials", null);
        ArrayList arrayList = new ArrayList();
        Iterator<Object> it = RelayJson.arr(mapCall.get("iceServers")).iterator();
        while (it.hasNext()) {
            Map<String, Object> mapObj = RelayJson.obj(it.next());
            IceServer iceServer = new IceServer();
            Object obj = mapObj.get("urls");
            if (obj instanceof List) {
                Iterator<Object> it2 = RelayJson.arr(obj).iterator();
                while (it2.hasNext()) {
                    iceServer.urls.add(String.valueOf(it2.next()));
                }
            } else if (obj != null) {
                iceServer.urls.add(String.valueOf(obj));
            }
            iceServer.username = RelayJson.str(mapObj, "username");
            iceServer.credential = RelayJson.str(mapObj, "credential");
            if (!iceServer.urls.isEmpty()) {
                arrayList.add(iceServer);
            }
        }
        return arrayList;
    }

    public String sfuCreateSession(String str) throws Exception {
        String str2 = RelayJson.str(call("POST", "/v1/sfu/sessions", "{\"channelId\":\"" + esc(str) + "\"}"), "sessionId");
        if (str2.isEmpty()) {
            throw new RelayException(502, "sfu_upstream", "SFU returned no sessionId.");
        }
        return str2;
    }

    public Map<String, Object> sfuTracks(String str, String str2) throws Exception {
        return call("POST", "/v1/sfu/sessions/" + str + "/tracks", str2);
    }

    public void sfuRenegotiate(String str, String str2) throws Exception {
        call("PUT", "/v1/sfu/sessions/" + str + "/renegotiate", "{\"sessionDescription\":{\"type\":\"answer\",\"sdp\":\"" + esc(str2) + "\"}}");
    }

    public void sfuDeleteSession(String str) throws Exception {
        call("DELETE", "/v1/sfu/sessions/" + str + "/renegotiate", null);
    }

    public void sfuAnnounce(String str, String str2, String str3) throws Exception {
        call("POST", "/v1/sfu/publishers", "{\"channelId\":\"" + esc(str) + "\",\"sessionId\":\"" + esc(str2) + "\",\"trackName\":\"" + esc(str3) + "\"}");
    }

    public List<SfuPublisher> sfuPublishers(String str) throws Exception {
        Map<String, Object> mapCall = call("GET", "/v1/sfu/publishers?channelId=" + encodePath(str), null);
        ArrayList arrayList = new ArrayList();
        Iterator<Object> it = RelayJson.arr(mapCall.get("publishers")).iterator();
        while (it.hasNext()) {
            Map<String, Object> mapObj = RelayJson.obj(it.next());
            SfuPublisher sfuPublisher = new SfuPublisher();
            sfuPublisher.pubkey = RelayJson.str(mapObj, "pubkey");
            sfuPublisher.sessionId = RelayJson.str(mapObj, "sessionId");
            sfuPublisher.trackName = RelayJson.str(mapObj, "trackName");
            if (!sfuPublisher.sessionId.isEmpty() && !sfuPublisher.trackName.isEmpty()) {
                arrayList.add(sfuPublisher);
            }
        }
        return arrayList;
    }

    public static String esc(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            switch (cCharAt) {
                case '\t':
                    sb.append("\\t");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                default:
                    if (cCharAt < ' ') {
                        sb.append(String.format("\\u%04x", Integer.valueOf(cCharAt)));
                    } else {
                        sb.append(cCharAt);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    private static final class CallResult {
        final long elapsedMs;
        final int http;
        final Map<String, Object> map;

        CallResult(int i, Map<String, Object> map, long j) {
            this.http = i;
            this.map = map;
            this.elapsedMs = j;
        }
    }

    private CallResult callRaw(String str, String str2, String str3, int i, int i2) throws Exception {
        Object obj;
        MeshHotspotGuard.noteRelayCall();
        byte[] bytes = str3 == null ? new byte[0] : str3.getBytes(StandardCharsets.UTF_8);
        String strValueOf = String.valueOf(System.currentTimeMillis());
        String strB64Url = RelayKeys.b64Url(RelayKeys.sign(this.seed, (str + StringUtils.LF + str2 + StringUtils.LF + RelayKeys.sha256Hex(bytes) + StringUtils.LF + strValueOf).getBytes(StandardCharsets.UTF_8)));
        HttpURLConnection httpURLConnectionOpenRelayConnection = MeshHotspotGuard.openRelayConnection(new URL(BASE + str2), this.seed, this.pubB64);
        httpURLConnectionOpenRelayConnection.setRequestMethod(str);
        httpURLConnectionOpenRelayConnection.setConnectTimeout(i);
        httpURLConnectionOpenRelayConnection.setReadTimeout(i2);
        httpURLConnectionOpenRelayConnection.setRequestProperty("x-relay-pubkey", this.pubB64);
        httpURLConnectionOpenRelayConnection.setRequestProperty("x-relay-timestamp", strValueOf);
        httpURLConnectionOpenRelayConnection.setRequestProperty("x-relay-signature", strB64Url);
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (str3 != null) {
            httpURLConnectionOpenRelayConnection.setDoOutput(true);
            httpURLConnectionOpenRelayConnection.setRequestProperty("Content-Type", "application/json");
            OutputStream outputStream = httpURLConnectionOpenRelayConnection.getOutputStream();
            try {
                outputStream.write(bytes);
                if (outputStream != null) {
                    outputStream.close();
                }
            } catch (Throwable th) {
                if (outputStream != null) {
                    try {
                        outputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        }
        int responseCode = httpURLConnectionOpenRelayConnection.getResponseCode();
        String all = readAll((responseCode < 200 || responseCode >= 300) ? httpURLConnectionOpenRelayConnection.getErrorStream() : httpURLConnectionOpenRelayConnection.getInputStream());
        long jCurrentTimeMillis2 = System.currentTimeMillis() - jCurrentTimeMillis;
        try {
            obj = RelayJson.parse(all);
        } catch (Exception e) {
            obj = null;
        }
        return new CallResult(responseCode, RelayJson.obj(obj), jCurrentTimeMillis2);
    }

    private Map<String, Object> call(String str, String str2, String str3) throws Exception {
        return callTimeout(str, str2, str3, 15000, 20000);
    }

    private Map<String, Object> callLong(String str, String str2, String str3) throws Exception {
        return callTimeout(str, str2, str3, 15000, 90000);
    }

    private Map<String, Object> callTimeout(String str, String str2, String str3, int i, int i2) throws Exception {
        CallResult callResultCallRaw = callRaw(str, str2, str3, i, i2);
        if (callResultCallRaw.http < 200 || callResultCallRaw.http >= 300) {
            String str4 = RelayJson.str(callResultCallRaw.map, "error");
            String str5 = RelayJson.str(callResultCallRaw.map, "message");
            int i3 = callResultCallRaw.http;
            if (str4.isEmpty()) {
                str4 = "http_" + callResultCallRaw.http;
            }
            if (str5.isEmpty()) {
                str5 = "Relay answered HTTP " + callResultCallRaw.http;
            }
            throw new RelayException(i3, str4, str5);
        }
        return callResultCallRaw.map;
    }

    public long probeRoundTrip() throws Exception {
        return callRaw("GET", "/v1/channels", null, 5000, 5000).elapsedMs;
    }

    private static String readAll(InputStream inputStream) throws Exception {
        if (inputStream == null) {
            return "";
        }
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
            String string = byteArrayOutputStream.toString(StandardCharsets.UTF_8.name());
            if (inputStream != null) {
                inputStream.close();
            }
            return string;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    public static String encodePath(String str) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if ((cCharAt >= 'A' && cCharAt <= 'Z') || (cCharAt >= 'a' && cCharAt <= 'z') || ((cCharAt >= '0' && cCharAt <= '9') || cCharAt == '-' || cCharAt == '_' || cCharAt == '.' || cCharAt == '~')) {
                sb.append(cCharAt);
            } else {
                sb.append(String.format("%%%02X", Integer.valueOf(cCharAt)));
            }
        }
        return sb.toString();
    }
}
