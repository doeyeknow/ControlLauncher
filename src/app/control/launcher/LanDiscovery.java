/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import org.json.JSONObject;

public class LanDiscovery {
    private static final String MAGIC = "CONTROL-WALKIE/1";
    static final int UDP_PORT = 8990;
    private DatagramSocket announceSocket;
    private volatile boolean announcing;
    private DatagramSocket listenSocket;
    private volatile boolean listening;

    public interface FoundListener {
        void onFound(String str, InetAddress inetAddress);
    }

    public void startAnnouncing(final String str) {
        this.announcing = true;
        new Thread(new Runnable() { // from class: app.control.launcher.LanDiscovery$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                LanDiscovery.this.lambda$startAnnouncing$0(str);
            }
        }, "lan-announce").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startAnnouncing$0(String str) {
        try {
            this.announceSocket = new DatagramSocket();
            this.announceSocket.setBroadcast(true);
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("magic", MAGIC);
            jSONObject.put(FinderChrome.SORT_NAME, str);
            jSONObject.put("tcp", 8989);
            byte[] bytes = jSONObject.toString().getBytes(StandardCharsets.UTF_8);
            InetAddress byName = InetAddress.getByName("255.255.255.255");
            while (this.announcing) {
                this.announceSocket.send(new DatagramPacket(bytes, bytes.length, byName, UDP_PORT));
                Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
            }
        } catch (Exception e) {
        }
    }

    public void startListening(final FoundListener foundListener) {
        this.listening = true;
        new Thread(new Runnable() { // from class: app.control.launcher.LanDiscovery$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                LanDiscovery.this.lambda$startListening$1(foundListener);
            }
        }, "lan-listen").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startListening$1(FoundListener foundListener) {
        HashSet hashSet = new HashSet();
        try {
            this.listenSocket = new DatagramSocket(UDP_PORT);
            this.listenSocket.setBroadcast(true);
            byte[] bArr = new byte[1024];
            while (this.listening) {
                DatagramPacket datagramPacket = new DatagramPacket(bArr, 1024);
                this.listenSocket.receive(datagramPacket);
                try {
                    JSONObject jSONObject = new JSONObject(new String(datagramPacket.getData(), 0, datagramPacket.getLength(), StandardCharsets.UTF_8));
                    if (MAGIC.equals(jSONObject.optString("magic")) && hashSet.add(datagramPacket.getAddress().getHostAddress())) {
                        foundListener.onFound(jSONObject.optString(FinderChrome.SORT_NAME, "Host"), datagramPacket.getAddress());
                    }
                } catch (Exception e) {
                }
            }
        } catch (Exception e2) {
        }
    }

    public void stop() {
        this.announcing = false;
        this.listening = false;
        if (this.announceSocket != null) {
            this.announceSocket.close();
        }
        if (this.listenSocket != null) {
            this.listenSocket.close();
        }
    }
}
