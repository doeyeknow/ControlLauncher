/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public class GatewayDiscovery {
    public static final String MAGIC = "CONTROL-GATEWAY/1";
    public static final int RELAY_PORT = 8992;
    public static final int UDP_PORT = 8991;
    public static volatile String announceError;
    public static volatile long lastAnnounceMs;
    public static volatile long lastHeardMs;
    public static volatile String listenError;
    private InetAddress announceBind;
    private DatagramSocket announceSocket;
    private volatile boolean announcing;
    private DatagramSocket listenSocket;
    private volatile boolean listening;

    public interface Listener {
        void onGateway(Gateway gateway);
    }

    public static final class Gateway {
        public final InetAddress address;
        public final String name;
        public final String pubB64;
        public final int tcpPort;
        public final String transport;

        public Gateway(String str, String str2, InetAddress inetAddress, int i, String str3) {
            this.name = str;
            this.pubB64 = str2;
            this.address = inetAddress;
            this.tcpPort = i;
            this.transport = str3;
        }
    }

    public void startAnnouncing(final String str, final String str2, final String str3, final InetAddress inetAddress) {
        if (this.announcing && inetAddress != null && inetAddress.equals(this.announceBind)) {
            return;
        }
        stopAnnouncing();
        this.announcing = true;
        this.announceBind = inetAddress;
        new Thread(new Runnable() { // from class: app.control.launcher.GatewayDiscovery$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                GatewayDiscovery.this.lambda$startAnnouncing$0(inetAddress, str, str2, str3);
            }
        }, "gw-announce").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startAnnouncing$0(InetAddress inetAddress, String str, String str2, String str3) {
        try {
            this.announceSocket = new DatagramSocket((SocketAddress) null);
            if (inetAddress != null) {
                this.announceSocket.bind(new InetSocketAddress(inetAddress, 0));
            }
            this.announceSocket.setBroadcast(true);
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("magic", MAGIC);
            jSONObject.put(FinderChrome.SORT_NAME, str);
            jSONObject.put("pub", str2);
            jSONObject.put("tcp", RELAY_PORT);
            jSONObject.put("transport", str3);
            String strAnnounceSsid = MeshHotspotGuard.announceSsid();
            if (strAnnounceSsid != null) {
                jSONObject.put("ssid", strAnnounceSsid);
            }
            String strAnnouncePass = MeshHotspotGuard.announcePass();
            if (strAnnouncePass != null) {
                jSONObject.put("pass", strAnnouncePass);
            }
            byte[] bytes = jSONObject.toString().getBytes(StandardCharsets.UTF_8);
            InetAddress byName = InetAddress.getByName("255.255.255.255");
            InetAddress inetAddressDirectedBroadcast = directedBroadcast(inetAddress);
            while (this.announcing) {
                if (inetAddressDirectedBroadcast != null) {
                    this.announceSocket.send(new DatagramPacket(bytes, bytes.length, inetAddressDirectedBroadcast, UDP_PORT));
                }
                this.announceSocket.send(new DatagramPacket(bytes, bytes.length, byName, UDP_PORT));
                lastAnnounceMs = System.currentTimeMillis();
                announceError = null;
                Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
            }
        } catch (Exception e) {
            announceError = e.toString();
            this.announcing = false;
            this.announceBind = null;
            if (this.announceSocket != null) {
                this.announceSocket.close();
            }
            this.announceSocket = null;
        }
    }

    private static InetAddress directedBroadcast(InetAddress inetAddress) {
        if (inetAddress == null) {
            return null;
        }
        try {
            NetworkInterface byInetAddress = NetworkInterface.getByInetAddress(inetAddress);
            if (byInetAddress == null) {
                return null;
            }
            for (InterfaceAddress interfaceAddress : byInetAddress.getInterfaceAddresses()) {
                if (inetAddress.equals(interfaceAddress.getAddress())) {
                    return interfaceAddress.getBroadcast();
                }
            }
        } catch (Exception e) {
        }
        return null;
    }

    public void stopAnnouncing() {
        this.announcing = false;
        this.announceBind = null;
        if (this.announceSocket != null) {
            this.announceSocket.close();
        }
        this.announceSocket = null;
    }

    public void startListening(final Listener listener) {
        if (this.listening) {
            return;
        }
        this.listening = true;
        new Thread(new Runnable() { // from class: app.control.launcher.GatewayDiscovery$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                GatewayDiscovery.this.lambda$startListening$1(listener);
            }
        }, "gw-listen").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startListening$1(Listener listener) {
        while (this.listening) {
            try {
                this.listenSocket = new DatagramSocket((SocketAddress) null);
                this.listenSocket.setReuseAddress(true);
                this.listenSocket.bind(new InetSocketAddress(UDP_PORT));
                this.listenSocket.setBroadcast(true);
                byte[] bArr = new byte[1024];
                while (this.listening) {
                    DatagramPacket datagramPacket = new DatagramPacket(bArr, 1024);
                    this.listenSocket.receive(datagramPacket);
                    lastHeardMs = System.currentTimeMillis();
                    listenError = null;
                    try {
                        JSONObject jSONObject = new JSONObject(new String(datagramPacket.getData(), 0, datagramPacket.getLength(), StandardCharsets.UTF_8));
                        if (MAGIC.equals(jSONObject.optString("magic"))) {
                            String strOptString = jSONObject.optString("pub", "");
                            if (!strOptString.isEmpty()) {
                                MeshHotspotGuard.onAnnounceCreds(jSONObject, strOptString);
                                listener.onGateway(new Gateway(jSONObject.optString(FinderChrome.SORT_NAME, "Phone"), strOptString, datagramPacket.getAddress(), jSONObject.optInt("tcp", RELAY_PORT), jSONObject.optString("transport", "")));
                            }
                        }
                    } catch (Exception e) {
                    }
                }
            } catch (Exception e2) {
                listenError = e2.toString();
                if (this.listenSocket != null) {
                    this.listenSocket.close();
                }
                this.listenSocket = null;
                if (this.listening) {
                    try {
                        lastAnnounceMs = System.currentTimeMillis();
                        announceError = null;
                        Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
                    } catch (InterruptedException e3) {
                        return;
                    }
                } else {
                    return;
                }
            }
        }
    }

    public void stopListening() {
        this.listening = false;
        if (this.listenSocket != null) {
            this.listenSocket.close();
        }
        this.listenSocket = null;
    }

    public void stop() {
        stopAnnouncing();
        stopListening();
    }
}
