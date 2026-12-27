/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.util.Base64;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.asn1.eac.EACTags;
import org.json.JSONArray;
import org.json.JSONObject;

public class MeshNet {
    static final int PORT = 8989;
    private static final String TAG = "MeshNet";
    private final String channelId;
    private final String channelName;
    private String floorOwner;
    private int ivCounter;
    private final byte[] key;
    private final Listener listener;
    private final String myName;
    private volatile boolean running;
    private Conn selfAsClient;
    private ServerSocket server;
    private Conn uplink;
    private final List<Conn> clients = new CopyOnWriteArrayList();
    private final byte[] sessionSalt = makeSalt();

    public interface Listener {
        void onChannel(String str, String str2);

        void onMembers(List<String> list);

        void onSpurtEnd();

        void onState(String str);

        void onTalker(String str, BridgeRule.Relayed relayed, String str2);

        void onText(String str, String str2, boolean z, BridgeRule.Relayed relayed, String str3, String str4, String str5, boolean z2);

        void onVoice(byte[] bArr);
    }

    public MeshNet(String str, String str2, String str3, String str4, Listener listener) {
        this.myName = str;
        this.listener = listener;
        this.key = (str2 == null || str2.isEmpty()) ? null : sha256(str2.getBytes(StandardCharsets.UTF_8));
        this.channelId = str3 == null ? "" : str3;
        this.channelName = str4 == null ? "" : str4;
    }

    public String channelId() {
        return this.channelId;
    }

    public boolean isKeyed() {
        return this.key != null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String keyCheck() {
        if (this.key == null) {
            return "";
        }
        byte[] bArr = new byte[this.key.length + 12];
        System.arraycopy(this.key, 0, bArr, 0, this.key.length);
        System.arraycopy("control-mesh".getBytes(StandardCharsets.UTF_8), 0, bArr, this.key.length, 12);
        return Base64.encodeToString(sha256(bArr), 2);
    }

    public void startHost() {
        this.running = true;
        new Thread(new Runnable() { // from class: app.control.launcher.MeshNet$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                MeshNet.this.lambda$startHost$0();
            }
        }, "mesh-server").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startHost$0() {
        try {
            this.server = new ServerSocket(PORT);
            this.listener.onState("Hosting — waiting for people to join");
            while (this.running) {
                Conn conn = new Conn(this.server.accept(), true);
                this.clients.add(conn);
                conn.startReader();
            }
        } catch (IOException e) {
            if (this.running) {
                this.listener.onState("Hosting failed: " + e.getMessage());
            }
        }
    }

    public void connectToHost(final InetAddress inetAddress) {
        this.running = true;
        new Thread(new Runnable() { // from class: app.control.launcher.MeshNet$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                MeshNet.this.lambda$connectToHost$1(inetAddress);
            }
        }, "mesh-connect").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$connectToHost$1(InetAddress inetAddress) {
        Exception e = null;
        for (int i = 0; i < 12 && this.running; i++) {
            try {
                this.uplink = new Conn(new Socket(inetAddress, PORT), false);
                this.uplink.sendHello();
                this.uplink.startReader();
                this.listener.onState("Connected");
                return;
            } catch (Exception e2) {
                e = e2;
                try {
                    Thread.sleep(500L);
                } catch (InterruptedException e3) {
                }
            }
        }
        this.listener.onState("Could not reach the channel host" + (e != null ? ": " + e.getMessage() : ""));
    }

    public void beginSpurt(String str) {
        broadcastOrSend(new Packet('S', jsonName(str)));
    }

    public void beginSpurtAs(String str, BridgeRule.Relayed relayed) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_NAME, str);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            BridgeRule.putRelayKeys(jSONObject, relayed);
            broadcastOrSend(new Packet('S', jSONObject.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
        }
    }

    public void sendVoice(byte[] bArr) {
        if (this.key == null || (bArr = encrypt(bArr)) != null) {
            broadcastOrSend(new Packet('V', bArr));
        }
    }

    public void endSpurt() {
        broadcastOrSend(new Packet('E', new byte[0]));
    }

    public SentText sendText(String str) {
        return sendText(str, false);
    }

    static String putText(JSONObject jSONObject, String str) throws Exception {
        return putText(jSONObject, str, null);
    }

    static String putText(JSONObject jSONObject, String str, String str2) throws Exception {
        String strEscapeOnly;
        WordDict.Encoded encodedEncodeForScope = DictStore.encodeForScope(str2, str);
        if (encodedEncodeForScope == null) {
            if (str == null) {
                str = "";
            }
            strEscapeOnly = WordDict.escapeOnly(str);
        } else {
            strEscapeOnly = encodedEncodeForScope.wire;
        }
        jSONObject.put("w", strEscapeOnly);
        if (encodedEncodeForScope != null && encodedEncodeForScope.teach != null && !encodedEncodeForScope.teach.isEmpty()) {
            jSONObject.put("wdt", encodedEncodeForScope.teach);
        }
        return strEscapeOnly;
    }

    public SentText sendText(String str, boolean z) {
        String string = UUID.randomUUID().toString();
        String strPutText = "";
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("from", this.myName);
            strPutText = putText(jSONObject, str, this.channelId);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            jSONObject.put("mid", string);
            if (z) {
                jSONObject.put("ld", true);
            }
            broadcastOrSend(new Packet('D', jSONObject.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
        }
        return new SentText(string, strPutText, str);
    }

    public void sendTextAs(String str, String str2, boolean z, BridgeRule.Relayed relayed) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("from", str);
            putText(jSONObject, str2, this.channelId);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            if (z) {
                jSONObject.put("ld", true);
            }
            BridgeRule.putRelayKeys(jSONObject, relayed);
            broadcastOrSend(new Packet('D', jSONObject.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
        }
    }

    private byte[] jsonName(String str) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_NAME, this.myName);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            if (str == null || str.isEmpty()) {
                str = UUID.randomUUID().toString();
            }
            jSONObject.put("mid", str);
            return jSONObject.toString().getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            return this.myName.getBytes(StandardCharsets.UTF_8);
        }
    }

    private void broadcastOrSend(Packet packet) {
        if (MeshRouter.onMeshSend(this, packet)) {
            if (this.uplink != null) {
                this.uplink.send(packet);
                return;
            }
            synchronized (this) {
                if (packet.type == 'S') {
                    this.floorOwner = "self";
                }
                if (packet.type == 'E') {
                    this.floorOwner = null;
                }
            }
            Iterator<Conn> it = this.clients.iterator();
            while (it.hasNext()) {
                it.next().send(packet);
            }
            if (packet.type == 'S') {
                this.listener.onTalker(this.myName, null, "");
            }
            if (packet.type == 'E') {
                this.listener.onTalker(null, null, "");
            }
        }
    }

    public synchronized boolean floorFree() {
        return this.floorOwner == null;
    }

    public void shutdown() {
        this.running = false;
        try {
            if (this.server != null) {
                this.server.close();
            }
        } catch (IOException e) {
        }
        Iterator<Conn> it = this.clients.iterator();
        while (it.hasNext()) {
            it.next().close();
        }
        this.clients.clear();
        if (this.uplink != null) {
            this.uplink.close();
        }
        this.uplink = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    class Conn {
        boolean greeted;
        final boolean inbound;
        String name = "Someone";
        final DataOutputStream out;
        final Socket socket;

        Conn(Socket socket, boolean z) throws IOException {
            this.socket = socket;
            this.inbound = z;
            this.out = new DataOutputStream(socket.getOutputStream());
        }

        void sendHello() {
            try {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put(FinderChrome.SORT_NAME, MeshNet.this.myName);
                jSONObject.put("keycheck", MeshNet.this.keyCheck());
                send(new Packet('H', jSONObject.toString().getBytes(StandardCharsets.UTF_8)));
            } catch (Exception e) {
            }
        }

        synchronized void send(Packet packet) {
            try {
                this.out.writeByte(packet.type);
                this.out.writeShort(packet.payload.length);
                this.out.write(packet.payload);
                this.out.flush();
            } catch (IOException e) {
                close();
            }
        }

        void startReader() {
            new Thread(new Runnable() { // from class: app.control.launcher.MeshNet$Conn$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    Conn.this.lambda$startReader$0();
                }
            }, "mesh-conn").start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$startReader$0() {
            try {
                DataInputStream dataInputStream = new DataInputStream(this.socket.getInputStream());
                while (MeshNet.this.running) {
                    byte b = dataInputStream.readByte();
                    byte[] bArr = new byte[dataInputStream.readUnsignedShort()];
                    dataInputStream.readFully(bArr);
                    MeshNet.this.handle(new Packet((char) b, bArr), this);
                }
                close();
                if (this.inbound) {
                    MeshNet.this.clients.remove(this);
                    MeshNet.this.broadcastMembers();
                    synchronized (MeshNet.this) {
                        if (this.name.equals(MeshNet.this.floorOwner)) {
                            MeshNet.this.floorOwner = null;
                        }
                    }
                }
            } catch (IOException e) {
                close();
                if (this.inbound) {
                    MeshNet.this.clients.remove(this);
                    MeshNet.this.broadcastMembers();
                    synchronized (MeshNet.this) {
                        if (this.name.equals(MeshNet.this.floorOwner)) {
                            MeshNet.this.floorOwner = null;
                        }
                    }
                }
            } catch (Throwable th) {
                close();
                if (this.inbound) {
                    MeshNet.this.clients.remove(this);
                    MeshNet.this.broadcastMembers();
                    synchronized (MeshNet.this) {
                        if (this.name.equals(MeshNet.this.floorOwner)) {
                            MeshNet.this.floorOwner = null;
                        }
                    }
                }
                throw th;
            }
        }

        void close() {
            try {
                this.socket.close();
            } catch (IOException e) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handle(Packet packet, Conn conn) {
        if (MeshRouter.onMeshPacket(this, packet, conn)) {
            boolean z = this.uplink == null;
            switch (packet.type) {
                case EACTags.APPLICATION_IMAGE /* 68 */:
                    handleText(packet, conn, z, true);
                    return;
                case EACTags.DISPLAY_IMAGE /* 69 */:
                    if (z) {
                        synchronized (this) {
                            if (!conn.name.equals(this.floorOwner)) {
                                return;
                            }
                            this.floorOwner = null;
                            relay(packet, conn);
                        }
                    }
                    this.listener.onTalker(null, null, "");
                    this.listener.onSpurtEnd();
                    return;
                case 'H':
                    if (!z || !conn.inbound) {
                        return;
                    }
                    try {
                        JSONObject jSONObject = new JSONObject(new String(packet.payload, StandardCharsets.UTF_8));
                        String strOptString = jSONObject.optString("keycheck", "");
                        if (this.key != null && !keyCheck().equals(strOptString)) {
                            conn.send(new Packet('X', "Wrong channel key".getBytes(StandardCharsets.UTF_8)));
                            conn.close();
                            return;
                        }
                        if (this.key == null && !strOptString.isEmpty()) {
                            conn.send(new Packet('X', "This channel is open; your key doesn't apply".getBytes(StandardCharsets.UTF_8)));
                            conn.close();
                            return;
                        }
                        conn.name = jSONObject.optString(FinderChrome.SORT_NAME, "Someone");
                        conn.greeted = true;
                        try {
                            JSONObject jSONObject2 = new JSONObject();
                            jSONObject2.put("channelId", this.channelId);
                            jSONObject2.put("channelName", this.channelName);
                            jSONObject2.put("keyed", this.key != null);
                            conn.send(new Packet('W', jSONObject2.toString().getBytes(StandardCharsets.UTF_8)));
                            break;
                        } catch (Exception e) {
                        }
                        broadcastMembers();
                        return;
                    } catch (Exception e2) {
                        return;
                    }
                case EACTags.INTEGRATED_CIRCUIT_MANUFACTURER_ID /* 77 */:
                    try {
                        JSONArray jSONArrayOptJSONArray = new JSONObject(new String(packet.payload, StandardCharsets.UTF_8)).optJSONArray("members");
                        ArrayList arrayList = new ArrayList();
                        if (jSONArrayOptJSONArray != null) {
                            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                                arrayList.add(jSONArrayOptJSONArray.optString(i));
                            }
                        }
                        this.listener.onMembers(arrayList);
                        return;
                    } catch (Exception e3) {
                        return;
                    }
                case 'S':
                    if (z) {
                        synchronized (this) {
                            if (this.floorOwner == null) {
                                this.floorOwner = conn.name;
                                relay(packet, conn);
                                for (Conn conn2 : this.clients) {
                                }
                                this.listener.onTalker(conn.name, spurtMeta(packet), spurtMid(packet));
                            }
                            // M2: jadx's break here exited the switch, making the
                            // return below unreachable (same end state, but illegal).
                        }
                        return;
                    }
                    try {
                        JSONObject jSONObject3 = new JSONObject(new String(packet.payload, StandardCharsets.UTF_8));
                        this.listener.onTalker(jSONObject3.optString(FinderChrome.SORT_NAME, "Someone"), BridgeRule.relayedFromJson(jSONObject3, FinderChrome.SORT_NAME), jSONObject3.optString("mid", ""));
                        return;
                    } catch (Exception e4) {
                        this.listener.onTalker("Someone", null, "");
                        return;
                    }
                case 'T':
                    handleText(packet, conn, z, false);
                    return;
                case 'V':
                    if (z) {
                        synchronized (this) {
                            if (!conn.name.equals(this.floorOwner)) {
                                return;
                            } else {
                                relay(packet, conn);
                            }
                        }
                    }
                    byte[] bArrDecrypt = packet.payload;
                    if (this.key == null || (bArrDecrypt = decrypt(bArrDecrypt)) != null) {
                        this.listener.onVoice(bArrDecrypt);
                        return;
                    }
                    return;
                case 'W':
                    try {
                        JSONObject jSONObject4 = new JSONObject(new String(packet.payload, StandardCharsets.UTF_8));
                        this.listener.onChannel(jSONObject4.optString("channelId", ""), jSONObject4.optString("channelName", ""));
                        return;
                    } catch (Exception e5) {
                        return;
                    }
                case WalkieLayout.DISPLAY_DP /* 88 */:
                    this.listener.onState("Host refused: " + new String(packet.payload, StandardCharsets.UTF_8));
                    return;
                default:
                    return;
            }
        }
    }

    private void handleText(Packet packet, Conn conn, boolean z, boolean z2) {
        WordDict.Result resultDecodeMarked;
        boolean z3;
        String str;
        if (z) {
            relay(packet, conn);
        }
        try {
            JSONObject jSONObject = new JSONObject(new String(packet.payload, StandardCharsets.UTF_8));
            String strOptString = jSONObject.optString(AudioKeyListenActivity.EXPECT_CHANNEL, "");
            if (strOptString.isEmpty() || strOptString.equals(this.channelId)) {
                String strOptString2 = jSONObject.has("wdt") ? jSONObject.optString("wdt", "") : null;
                boolean z4 = true;
                if (z2) {
                    String strOptString3 = jSONObject.optString("w", "");
                    resultDecodeMarked = WordDict.decodeCoded(strOptString3, strOptString2);
                    z3 = true;
                    str = strOptString3;
                } else {
                    String strOptString4 = jSONObject.optString("text", "");
                    int iOptInt = jSONObject.optInt("wd", 0);
                    resultDecodeMarked = WordDict.decodeMarked(strOptString4, iOptInt, strOptString2);
                    if (iOptInt <= 0) {
                        z4 = false;
                    }
                    z3 = z4;
                    str = strOptString4;
                }
                DictStore.noteReceived(this.channelId, resultDecodeMarked);
                this.listener.onText(jSONObject.optString("from", "Someone"), resultDecodeMarked.text, jSONObject.optBoolean("ld", false), BridgeRule.relayedFromJson(jSONObject, "from"), jSONObject.optString("mid", ""), resultDecodeMarked.note, str, z3);
            }
        } catch (Exception e) {
        }
    }

    private BridgeRule.Relayed spurtMeta(Packet packet) {
        try {
            return BridgeRule.relayedFromJson(new JSONObject(new String(packet.payload, StandardCharsets.UTF_8)), FinderChrome.SORT_NAME);
        } catch (Exception e) {
            return null;
        }
    }

    private String spurtMid(Packet packet) {
        try {
            return new JSONObject(new String(packet.payload, StandardCharsets.UTF_8)).optString("mid", "");
        } catch (Exception e) {
            return "";
        }
    }

    private void relay(Packet packet, Conn conn) {
        for (Conn conn2 : this.clients) {
            if (conn2 != conn && conn2.greeted) {
                conn2.send(packet);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void broadcastMembers() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(this.myName);
        for (Conn conn : this.clients) {
            if (conn.greeted) {
                arrayList.add(conn.name);
            }
        }
        this.listener.onMembers(arrayList);
        try {
            JSONObject jSONObject = new JSONObject();
            JSONArray jSONArray = new JSONArray();
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                jSONArray.put((String) it.next());
            }
            jSONObject.put("members", jSONArray);
            Packet packet = new Packet('M', jSONObject.toString().getBytes(StandardCharsets.UTF_8));
            for (Conn conn2 : this.clients) {
                if (conn2.greeted) {
                    conn2.send(packet);
                }
            }
        } catch (Exception e) {
        }
    }

    private byte[] encrypt(byte[] bArr) {
        try {
            byte[] bArr2 = new byte[12];
            int i = this.ivCounter + 1;
            this.ivCounter = i;
            bArr2[8] = (byte) (i >> 24);
            bArr2[9] = (byte) (i >> 16);
            bArr2[10] = (byte) (i >> 8);
            bArr2[11] = (byte) i;
            System.arraycopy(this.sessionSalt, 0, bArr2, 0, 8);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(1, new SecretKeySpec(this.key, "AES"), new GCMParameterSpec(128, bArr2));
            byte[] bArrDoFinal = cipher.doFinal(bArr);
            byte[] bArr3 = new byte[bArrDoFinal.length + 12];
            System.arraycopy(bArr2, 0, bArr3, 0, 12);
            System.arraycopy(bArrDoFinal, 0, bArr3, 12, bArrDoFinal.length);
            return bArr3;
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] decrypt(byte[] bArr) {
        try {
            if (bArr.length < 13) {
                return null;
            }
            byte[] bArr2 = new byte[12];
            System.arraycopy(bArr, 0, bArr2, 0, 12);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(2, new SecretKeySpec(this.key, "AES"), new GCMParameterSpec(128, bArr2));
            return cipher.doFinal(bArr, 12, bArr.length - 12);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] makeSalt() {
        byte[] bArr = new byte[8];
        new SecureRandom().nextBytes(bArr);
        return bArr;
    }

    private static byte[] sha256(byte[] bArr) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bArr);
        } catch (Exception e) {
            return new byte[32];
        }
    }

    private static final class Packet {
        final byte[] payload;
        final char type;

        Packet(char c, byte[] bArr) {
            this.type = c;
            this.payload = bArr;
        }
    }
}
