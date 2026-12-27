/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Handler;
import android.os.Looper;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CamProxyClient {
    private Thread listenThread;
    private Listener listener;
    private volatile boolean listening;
    private DatagramSocket socket;
    private Thread sweepThread;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, Proxied> live = new LinkedHashMap();

    public interface Listener {
        void onProxiedChanged(List<Proxied> list);
    }

    public static final class Proxied {
        public final String cameraId;
        public final String cameraName;
        public long lastSeenMs;
        public final String phoneName;
        public final String proxyIp;
        public final int proxyPort;

        Proxied(String str, String str2, String str3, String str4, int i, long j) {
            this.proxyIp = str;
            this.phoneName = str2;
            this.cameraId = str3;
            this.cameraName = str4;
            this.proxyPort = i;
            this.lastSeenMs = j;
        }

        public String url() {
            return "http://" + this.proxyIp + ":" + this.proxyPort + "/cam/" + this.cameraId;
        }

        public String key() {
            return this.proxyIp + "|" + this.cameraId;
        }

        public String displayName() {
            return this.cameraName.isEmpty() ? "Shared camera" : this.cameraName;
        }
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public synchronized void start() {
        if (this.listening) {
            return;
        }
        this.listening = true;
        this.listenThread = new Thread(new Runnable() { // from class: app.control.launcher.CamProxyClient$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                CamProxyClient.this.listenLoop();
            }
        }, "cam-proxy-listen");
        this.listenThread.setDaemon(true);
        this.listenThread.start();
        this.sweepThread = new Thread(new Runnable() { // from class: app.control.launcher.CamProxyClient$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                CamProxyClient.this.sweepLoop();
            }
        }, "cam-proxy-sweep");
        this.sweepThread.setDaemon(true);
        this.sweepThread.start();
    }

    public synchronized void stop() {
        this.listening = false;
        try {
            if (this.socket != null) {
                this.socket.close();
            }
        } catch (Exception e) {
        }
        if (this.listenThread != null) {
            this.listenThread.interrupt();
        }
        if (this.sweepThread != null) {
            this.sweepThread.interrupt();
        }
        synchronized (this.live) {
            this.live.clear();
        }
    }

    public List<Proxied> current() {
        ArrayList arrayList;
        synchronized (this.live) {
            arrayList = new ArrayList(this.live.values());
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenLoop() {
        try {
            this.socket = new DatagramSocket(CamProxy.UDP_PORT);
            this.socket.setBroadcast(true);
            this.socket.setSoTimeout(1000);
            int i = 4096;
            byte[] bArr = new byte[4096];
            while (this.listening) {
                DatagramPacket datagramPacket = new DatagramPacket(bArr, i);
                try {
                    this.socket.receive(datagramPacket);
                    boolean z = false;
                    CamProxy.Announcement announcement = CamProxy.parseAnnouncement(new String(datagramPacket.getData(), 0, datagramPacket.getLength(), StandardCharsets.UTF_8));
                    if (announcement != null) {
                        String hostAddress = datagramPacket.getAddress().getHostAddress();
                        long jCurrentTimeMillis = System.currentTimeMillis();
                        synchronized (this.live) {
                            try {
                                for (CamProxy.Shared shared : announcement.cameras) {
                                    String str = hostAddress + "|" + shared.id;
                                    Proxied proxied = this.live.get(str);
                                    if (proxied == null) {
                                        this.live.put(str, new Proxied(hostAddress, announcement.phoneName, shared.id, shared.name, announcement.tcpPort, jCurrentTimeMillis));
                                        z = true;
                                    } else {
                                        proxied.lastSeenMs = jCurrentTimeMillis;
                                    }
                                }
                            } catch (Throwable th) {
                                throw th;
                            }
                        }
                        if (z) {
                            notifyChanged();
                        }
                        i = 4096;
                    }
                } catch (SocketTimeoutException e) {
                    i = 4096;
                }
            }
        } catch (Exception e2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sweepLoop() {
        boolean z;
        while (this.listening) {
            try {
                Thread.sleep(NotifyPolicy.TALKING_REFRESH_MS);
                if (!this.listening) {
                    return;
                }
                long jCurrentTimeMillis = System.currentTimeMillis();
                synchronized (this.live) {
                    ArrayList arrayList = new ArrayList();
                    for (Map.Entry<String, Proxied> entry : this.live.entrySet()) {
                        if (CamProxy.isStale(entry.getValue().lastSeenMs, jCurrentTimeMillis)) {
                            arrayList.add(entry.getKey());
                        }
                    }
                    Iterator it = arrayList.iterator();
                    z = false;
                    while (it.hasNext()) {
                        this.live.remove((String) it.next());
                        z = true;
                    }
                }
                if (z) {
                    notifyChanged();
                }
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void notifyChanged() {
        final List<Proxied> listCurrent = current();
        this.main.post(new Runnable() { // from class: app.control.launcher.CamProxyClient$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                CamProxyClient.this.lambda$notifyChanged$0(listCurrent);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyChanged$0(List list) {
        if (this.listener != null) {
            this.listener.onProxiedChanged(list);
        }
    }

    public static void fetchProxied(final Proxied proxied, final CamFetcher.SnapshotCallback snapshotCallback) {
        new Thread(new Runnable() { // from class: app.control.launcher.CamProxyClient$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                CamProxyClient.lambda$fetchProxied$1(proxied, snapshotCallback);
            }
        }, "cam-proxy-fetch").start();
    }

    static /* synthetic */ void lambda$fetchProxied$1(Proxied proxied, CamFetcher.SnapshotCallback snapshotCallback) {
        try {
            CamHttp.Response response = CamHttp.get(proxied.url(), null, null, null, AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS, 8000, 8388608);
            if (response.status != 200) {
                snapshotCallback.onFail("The sharing phone answered " + response.status, false);
            } else if (!CamFeed.jpegLooksValid(response.body)) {
                snapshotCallback.onFail("The sharing phone did not send a picture", false);
            } else {
                snapshotCallback.onOk(response.body);
            }
        } catch (CamHttp.FetchException e) {
            snapshotCallback.onFail(e.getMessage(), false);
        } catch (Exception e2) {
            snapshotCallback.onFail("Could not reach the sharing phone", false);
        }
    }
}
