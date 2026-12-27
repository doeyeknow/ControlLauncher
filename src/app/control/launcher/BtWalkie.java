/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.util.Log;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.bouncycastle.asn1.eac.EACTags;
import org.json.JSONObject;

public class BtWalkie {
    static final UUID SERVICE_UUID = UUID.fromString("3f6a1c2e-7b4d-4e8f-9a1c-5d2e8b4f6a70");
    private static final String TAG = "BtWalkie";
    private final String channelId;
    private final Listener listener;
    private final String myName;
    private DataOutputStream out;
    private String peerName = "Bluetooth peer";
    private volatile boolean running;
    private BluetoothServerSocket server;
    private BluetoothSocket socket;

    public interface Listener {
        void onFrame(byte[] bArr);

        void onPeer(String str);

        void onSpurtEnd();

        void onSpurtStart(String str, BridgeRule.Relayed relayed, String str2);

        void onState(String str);

        void onText(String str, String str2, boolean z, BridgeRule.Relayed relayed, String str3, String str4, String str5, boolean z2);
    }

    public BtWalkie(String str, String str2, Listener listener) {
        this.myName = str;
        this.channelId = str2 == null ? "" : str2;
        this.listener = listener;
    }

    public boolean isConnected() {
        return this.socket != null && this.socket.isConnected();
    }

    public String peerName() {
        return this.peerName;
    }

    public void listen(final BluetoothAdapter bluetoothAdapter) {
        this.running = true;
        new Thread(new Runnable() { // from class: app.control.launcher.BtWalkie$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                BtWalkie.this.lambda$listen$0(bluetoothAdapter);
            }
        }, "bt-listen").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$listen$0(BluetoothAdapter bluetoothAdapter) {
        try {
            this.server = bluetoothAdapter.listenUsingRfcommWithServiceRecord("ControlWalkie", SERVICE_UUID);
            this.listener.onState("Bluetooth: listening — a paired phone can connect");
            while (this.running) {
                BluetoothSocket bluetoothSocketAccept = this.server.accept();
                if (bluetoothSocketAccept != null) {
                    attach(bluetoothSocketAccept);
                }
            }
        } catch (IOException e) {
            if (this.running) {
                this.listener.onState("Bluetooth listen failed: " + e.getMessage());
            }
        }
    }

    public void connect(final BluetoothAdapter bluetoothAdapter, final BluetoothDevice bluetoothDevice) {
        this.running = true;
        new Thread(new Runnable() { // from class: app.control.launcher.BtWalkie$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                BtWalkie.this.lambda$connect$1(bluetoothAdapter, bluetoothDevice);
            }
        }, "bt-connect").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$connect$1(BluetoothAdapter bluetoothAdapter, BluetoothDevice bluetoothDevice) {
        try {
            bluetoothAdapter.cancelDiscovery();
            BluetoothSocket bluetoothSocketCreateRfcommSocketToServiceRecord = bluetoothDevice.createRfcommSocketToServiceRecord(SERVICE_UUID);
            bluetoothSocketCreateRfcommSocketToServiceRecord.connect();
            attach(bluetoothSocketCreateRfcommSocketToServiceRecord);
        } catch (IOException e) {
            this.listener.onState("Bluetooth connect failed: " + e.getMessage());
        }
    }

    private void attach(final BluetoothSocket bluetoothSocket) {
        this.socket = bluetoothSocket;
        String strSafeName = safeName(bluetoothSocket.getRemoteDevice());
        this.peerName = strSafeName;
        MeshRouter.noteBluetoothPeer(strSafeName);
        try {
            this.out = new DataOutputStream(bluetoothSocket.getOutputStream());
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_NAME, this.myName);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            send('H', jSONObject.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Log.w(TAG, "hello failed", e);
        }
        this.listener.onState("Bluetooth: connected");
        this.listener.onPeer(this.peerName);
        new Thread(new Runnable() { // from class: app.control.launcher.BtWalkie$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                BtWalkie.this.lambda$attach$2(bluetoothSocket);
            }
        }, "bt-reader").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Type inference fix 'apply assigned field type' failed
    java.lang.UnsupportedOperationException: ArgType.getObject(), call class: class jadx.core.dex.instructions.args.ArgType$UnknownArg
    	at jadx.core.dex.instructions.args.ArgType.getObject(ArgType.java:596)
    	at jadx.core.dex.attributes.nodes.ClassTypeVarsAttr.getTypeVarsMapFor(ClassTypeVarsAttr.java:35)
    	at jadx.core.dex.nodes.utils.TypeUtils.replaceClassGenerics(TypeUtils.java:177)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.insertExplicitUseCast(FixTypesVisitor.java:397)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryFieldTypeWithNewCasts(FixTypesVisitor.java:359)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.applyFieldType(FixTypesVisitor.java:309)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.visit(FixTypesVisitor.java:94)
     */
    public /* synthetic */ void lambda$attach$2(BluetoothSocket bluetoothSocket) {
        String str;
        boolean z;
        WordDict.Result resultDecodeCoded;
        try {
            DataInputStream dataInputStream = new DataInputStream(bluetoothSocket.getInputStream());
            while (this.running && this.socket != null && this.socket.isConnected()) {
                byte b = dataInputStream.readByte();
                int unsignedShort = dataInputStream.readUnsignedShort();
                byte[] bArr = new byte[unsignedShort];
                dataInputStream.readFully(bArr);
                BridgeRule.Relayed relayedRelayedFromJson = null;
                relayedRelayedFromJson = null;
                String strOptString = "";
                switch ((char) b) {
                    case EACTags.APPLICATION_IMAGE /* 68 */:
                    case 'T':
                        try {
                            JSONObject jSONObject = new JSONObject(new String(bArr, StandardCharsets.UTF_8));
                            String strOptString2 = jSONObject.optString(AudioKeyListenActivity.EXPECT_CHANNEL, "");
                            if (strOptString2.isEmpty() || strOptString2.equals(this.channelId)) {
                                String strOptString3 = jSONObject.has("wdt") ? jSONObject.optString("wdt", "") : null;
                                boolean z2 = true;
                                if (b == 68) {
                                    String strOptString4 = jSONObject.optString("w", "");
                                    resultDecodeCoded = WordDict.decodeCoded(strOptString4, strOptString3);
                                    str = strOptString4;
                                    z = true;
                                } else {
                                    String strOptString5 = jSONObject.optString("text", "");
                                    int iOptInt = jSONObject.optInt("wd", 0);
                                    WordDict.Result resultDecodeMarked = WordDict.decodeMarked(strOptString5, iOptInt, strOptString3);
                                    if (iOptInt <= 0) {
                                        z2 = false;
                                    }
                                    str = strOptString5;
                                    z = z2;
                                    resultDecodeCoded = resultDecodeMarked;
                                }
                                DictStore.noteReceived(this.channelId, resultDecodeCoded);
                                this.listener.onText(jSONObject.optString("from", this.peerName), resultDecodeCoded.text, jSONObject.optBoolean("ld", false), BridgeRule.relayedFromJson(jSONObject, "from"), jSONObject.optString("mid", ""), resultDecodeCoded.note, str, z);
                            }
                        } catch (Exception e) {
                        }
                        break;
                    case EACTags.DISPLAY_IMAGE /* 69 */:
                        this.listener.onSpurtEnd();
                        break;
                    case 'H':
                        try {
                            this.peerName = new JSONObject(new String(bArr, StandardCharsets.UTF_8)).optString(FinderChrome.SORT_NAME, this.peerName);
                            this.listener.onPeer(this.peerName);
                        } catch (Exception e2) {
                        }
                        break;
                    case 'S':
                        String strOptString6 = this.peerName;
                        if (unsignedShort > 0) {
                            try {
                                JSONObject jSONObject2 = new JSONObject(new String(bArr, StandardCharsets.UTF_8));
                                strOptString6 = jSONObject2.optString(FinderChrome.SORT_NAME, this.peerName);
                                relayedRelayedFromJson = BridgeRule.relayedFromJson(jSONObject2, FinderChrome.SORT_NAME);
                                strOptString = jSONObject2.optString("mid", "");
                                break;
                            } catch (Exception e3) {
                            }
                        }
                        this.listener.onSpurtStart(strOptString6, relayedRelayedFromJson, strOptString);
                        break;
                    case 'V':
                        this.listener.onFrame(bArr);
                        break;
                }
            }
        } catch (IOException e4) {
        } finally {
            this.listener.onState("Bluetooth: disconnected");
        }
    }

    private String safeName(BluetoothDevice bluetoothDevice) {
        try {
            String name = bluetoothDevice.getName();
            return (name == null || name.isEmpty()) ? "Bluetooth peer" : name;
        } catch (SecurityException e) {
            return "Bluetooth peer";
        }
    }

    public synchronized void sendSpurtStart(String str) {
        try {
            JSONObject jSONObject = new JSONObject();
            if (str == null || str.isEmpty()) {
                str = UUID.randomUUID().toString();
            }
            jSONObject.put("mid", str);
            send('S', jSONObject.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
        }
    }

    public synchronized void sendSpurtStartAs(String str, BridgeRule.Relayed relayed) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_NAME, str);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            BridgeRule.putRelayKeys(jSONObject, relayed);
            send('S', jSONObject.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
        }
    }

    public synchronized void sendFrame(byte[] bArr) {
        send('V', bArr);
    }

    public synchronized void sendSpurtEnd() {
        send('E', new byte[0]);
    }

    public synchronized SentText sendText(String str) {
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

    public synchronized SentText sendText(String str, boolean z) {
        String string;
        String strPutText;
        string = UUID.randomUUID().toString();
        strPutText = "";
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("from", this.myName);
            strPutText = putText(jSONObject, str, this.channelId);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            jSONObject.put("mid", string);
            if (z) {
                jSONObject.put("ld", true);
            }
            send('D', jSONObject.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
        }
        return new SentText(string, strPutText, str);
    }

    public synchronized void sendTextAs(String str, String str2, boolean z, BridgeRule.Relayed relayed) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("from", str);
            putText(jSONObject, str2, this.channelId);
            jSONObject.put(AudioKeyListenActivity.EXPECT_CHANNEL, this.channelId);
            if (z) {
                jSONObject.put("ld", true);
            }
            BridgeRule.putRelayKeys(jSONObject, relayed);
            send('D', jSONObject.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
        }
    }

    private void send(char c, byte[] bArr) {
        if (this.out == null) {
            return;
        }
        try {
            this.out.writeByte(c);
            this.out.writeShort(bArr.length);
            this.out.write(bArr);
            this.out.flush();
        } catch (IOException e) {
            Log.w(TAG, "send failed", e);
        }
    }

    public void shutdown() {
        this.running = false;
        try {
            if (this.server != null) {
                this.server.close();
            }
        } catch (IOException e) {
        }
        try {
            if (this.socket != null) {
                this.socket.close();
            }
        } catch (IOException e2) {
        }
        this.socket = null;
        this.out = null;
    }
}
