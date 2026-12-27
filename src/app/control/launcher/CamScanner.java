/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.commons.lang3.StringUtils;

public final class CamScanner {
    private static final int ONVIF_LISTEN_MS = 4500;
    private static final int SCAN_WINDOW_MS = 15000;
    private static final int SWEEP_CONNECT_MS = 300;
    private static final int[] SWEEP_PORTS = {80, PsiphonShare.PSIPHON_HTTP_PORT, 8000, 554, 443};
    private static final int SWEEP_READ_MS = 700;
    private static final int SWEEP_THREADS = 32;

    /* JADX INFO: renamed from: app, reason: collision with root package name */
    private final Context f7app;
    private final Listener listener;
    private WifiManager.MulticastLock multicastLock;
    private NsdManager nsd;
    private DatagramSocket onvifSocket;
    private ExecutorService sweepPool;
    private Thread watchdog;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, CamDiscovery.Found> byIp = CamDiscovery.newMap();
    private final AtomicBoolean stopped = new AtomicBoolean(false);
    private final AtomicInteger layersLeft = new AtomicInteger(3);
    private final AtomicBoolean doneFired = new AtomicBoolean(false);
    private final List<NsdManager.DiscoveryListener> nsdListeners = Collections.synchronizedList(new ArrayList());

    public interface Listener {
        void onDone(List<CamDiscovery.Found> list);

        void onFound(CamDiscovery.Found found);
    }

    public CamScanner(Context context, Listener listener) {
        this.f7app = context.getApplicationContext();
        this.listener = listener;
    }

    public void start() {
        startMdns();
        startOnvif();
        startSweep();
        this.watchdog = new Thread(new Runnable() { // from class: app.control.launcher.CamScanner$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                CamScanner.this.lambda$start$0();
            }
        }, "cam-scan-watchdog");
        this.watchdog.setDaemon(true);
        this.watchdog.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$start$0() {
        try {
            Thread.sleep(15000L);
            stop();
        } catch (InterruptedException e) {
        }
    }

    public void stop() {
        if (this.stopped.compareAndSet(false, true)) {
            try {
                if (this.nsd != null) {
                    Iterator<NsdManager.DiscoveryListener> it = this.nsdListeners.iterator();
                    while (it.hasNext()) {
                        try {
                            this.nsd.stopServiceDiscovery(it.next());
                        } catch (Exception e) {
                        }
                    }
                }
            } catch (Exception e2) {
            }
            try {
                if (this.onvifSocket != null) {
                    this.onvifSocket.close();
                }
            } catch (Exception e3) {
            }
            try {
                if (this.multicastLock != null && this.multicastLock.isHeld()) {
                    this.multicastLock.release();
                }
            } catch (Exception e4) {
            }
            if (this.sweepPool != null) {
                this.sweepPool.shutdownNow();
            }
            if (this.watchdog != null) {
                this.watchdog.interrupt();
            }
            finish();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void layerDone() {
        if (this.layersLeft.decrementAndGet() <= 0) {
            finish();
        }
    }

    private void finish() {
        final List<CamDiscovery.Found> listOrdered;
        if (this.doneFired.compareAndSet(false, true)) {
            synchronized (this.byIp) {
                listOrdered = CamDiscovery.ordered(this.byIp);
            }
            this.main.post(new Runnable() { // from class: app.control.launcher.CamScanner$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    CamScanner.this.lambda$finish$1(listOrdered);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$finish$1(List list) {
        this.listener.onDone(list);
    }

    private void report(final CamDiscovery.Found found) {
        this.main.post(new Runnable() { // from class: app.control.launcher.CamScanner$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                CamScanner.this.lambda$report$2(found);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$report$2(CamDiscovery.Found found) {
        if (!this.stopped.get()) {
            this.listener.onFound(found);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public CamDiscovery.Found merge(String str, int i, String str2, int i2, String str3, List<Integer> list, List<String> list2, List<String> list3) {
        CamDiscovery.Found foundMerge;
        synchronized (this.byIp) {
            foundMerge = CamDiscovery.merge(this.byIp, str, i, str2, i2, str3, list, list2, list3);
        }
        report(foundMerge);
        return foundMerge;
    }

    private void startMdns() {
        try {
            this.nsd = (NsdManager) this.f7app.getSystemService("servicediscovery");
        } catch (Exception e) {
            this.nsd = null;
        }
        if (this.nsd == null) {
            layerDone();
            return;
        }
        final AtomicInteger atomicInteger = new AtomicInteger(CamDiscovery.MDNS_SERVICES.length);
        for (final String str : CamDiscovery.MDNS_SERVICES) {
            NsdManager.DiscoveryListener discoveryListener = new NsdManager.DiscoveryListener() { // from class: app.control.launcher.CamScanner.1
                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onDiscoveryStarted(String str2) {
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onDiscoveryStopped(String str2) {
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onServiceFound(NsdServiceInfo nsdServiceInfo) {
                    if (CamScanner.this.stopped.get()) {
                        return;
                    }
                    CamScanner.this.resolveMdns(nsdServiceInfo, str);
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onServiceLost(NsdServiceInfo nsdServiceInfo) {
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onStartDiscoveryFailed(String str2, int i) {
                    if (atomicInteger.decrementAndGet() <= 0) {
                        CamScanner.this.layerDone();
                    }
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onStopDiscoveryFailed(String str2, int i) {
                }
            };
            this.nsdListeners.add(discoveryListener);
            try {
                this.nsd.discoverServices(str, 1, discoveryListener);
            } catch (Exception e2) {
                if (atomicInteger.decrementAndGet() <= 0) {
                    layerDone();
                }
            }
        }
        new Thread(new Runnable() { // from class: app.control.launcher.CamScanner$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                CamScanner.this.lambda$startMdns$3(atomicInteger);
            }
        }, "cam-scan-mdns-timer").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startMdns$3(AtomicInteger atomicInteger) {
        try {
            Thread.sleep(15000L);
        } catch (InterruptedException e) {
        }
        if (atomicInteger.get() > 0) {
            atomicInteger.set(0);
            layerDone();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resolveMdns(NsdServiceInfo nsdServiceInfo, final String str) {
        try {
            this.nsd.resolveService(nsdServiceInfo, new NsdManager.ResolveListener() { // from class: app.control.launcher.CamScanner.2
                @Override // android.net.nsd.NsdManager.ResolveListener
                public void onResolveFailed(NsdServiceInfo nsdServiceInfo2, int i) {
                }

                @Override // android.net.nsd.NsdManager.ResolveListener
                public void onServiceResolved(NsdServiceInfo nsdServiceInfo2) {
                    InetAddress host;
                    if (CamScanner.this.stopped.get() || (host = nsdServiceInfo2.getHost()) == null) {
                        return;
                    }
                    String hostAddress = host.getHostAddress();
                    String serviceName = nsdServiceInfo2.getServiceName();
                    boolean zMdnsMarksCamera = CamDiscovery.mdnsMarksCamera(str);
                    boolean zMdnsInstanceLooksCamera = CamDiscovery.mdnsInstanceLooksCamera(serviceName);
                    if (zMdnsMarksCamera || zMdnsInstanceLooksCamera) {
                        String strDisplayNameFromInstance = CamScanner.displayNameFromInstance(serviceName, str);
                        ArrayList arrayList = new ArrayList();
                        if (nsdServiceInfo2.getPort() > 0) {
                            arrayList.add(Integer.valueOf(nsdServiceInfo2.getPort()));
                        }
                        ArrayList arrayList2 = new ArrayList();
                        arrayList2.add(str);
                        CamScanner.this.merge(hostAddress, 2, strDisplayNameFromInstance, 2, CamDiscovery.guessVendor(serviceName, str), arrayList, null, arrayList2);
                    }
                }
            });
        } catch (Exception e) {
        }
    }

    static String displayNameFromInstance(String str, String str2) {
        if (str == null) {
            return "";
        }
        int iIndexOf = str.indexOf("." + str2);
        if (iIndexOf >= 0) {
            str = str.substring(0, iIndexOf);
        }
        if (str.endsWith(".local")) {
            str = str.substring(0, str.length() - 6);
        }
        return str.replace('_', ' ').trim();
    }

    private void startOnvif() {
        new Thread(new Runnable() { // from class: app.control.launcher.CamScanner$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                CamScanner.this.lambda$startOnvif$4();
            }
        }, "cam-scan-onvif").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startOnvif$4() {
        boolean z;
        try {
            try {
                WifiManager wifiManager = (WifiManager) this.f7app.getSystemService("wifi");
                if (wifiManager != null) {
                    this.multicastLock = wifiManager.createMulticastLock("control-cam-scan");
                    this.multicastLock.setReferenceCounted(true);
                    try {
                        this.multicastLock.acquire();
                    } catch (Exception e) {
                    }
                }
                this.onvifSocket = new DatagramSocket();
                this.onvifSocket.setSoTimeout(500);
                byte[] bytes = CamOnvif.probeEnvelope().getBytes(StandardCharsets.UTF_8);
                InetAddress byName = InetAddress.getByName(CamOnvif.MULTICAST_ADDRESS);
                long jCurrentTimeMillis = System.currentTimeMillis() + 4500;
                long jCurrentTimeMillis2 = System.currentTimeMillis() + 1000;
                DatagramSocket datagramSocket = this.onvifSocket;
                int length = bytes.length;
                int i = CamOnvif.MULTICAST_PORT;
                datagramSocket.send(new DatagramPacket(bytes, length, byName, CamOnvif.MULTICAST_PORT));
                int i2 = 8192;
                byte[] bArr = new byte[8192];
                int i3 = 0;
                boolean z2 = false;
                while (!this.stopped.get() && System.currentTimeMillis() < jCurrentTimeMillis) {
                    if (z2 || System.currentTimeMillis() < jCurrentTimeMillis2) {
                        z = z2;
                    } else {
                        try {
                            this.onvifSocket.send(new DatagramPacket(bytes, bytes.length, byName, i));
                        } catch (Exception e2) {
                        }
                        z = true;
                    }
                    DatagramPacket datagramPacket = new DatagramPacket(bArr, i2);
                    try {
                        this.onvifSocket.receive(datagramPacket);
                        String str = new String(datagramPacket.getData(), i3, datagramPacket.getLength(), StandardCharsets.UTF_8);
                        String hostAddress = datagramPacket.getAddress().getHostAddress();
                        for (CamOnvif.Device device : CamOnvif.parseProbeMatches(str)) {
                            String strNameFromScopes = CamOnvif.nameFromScopes(device.scopes);
                            String strGuessVendor = CamDiscovery.guessVendor(CamOnvif.hardwareFromScopes(device.scopes), String.join(StringUtils.SPACE, device.scopes));
                            ArrayList arrayList = new ArrayList();
                            Iterator<String> it = device.xaddrs.iterator();
                            while (it.hasNext()) {
                                int iPortOf = portOf(it.next());
                                if (iPortOf > 0) {
                                    arrayList.add(Integer.valueOf(iPortOf));
                                }
                            }
                            int i4 = i3;
                            byte[] bArr2 = bArr;
                            int i5 = i2;
                            int i6 = i;
                            merge(hostAddress, 1, strNameFromScopes, 3, strGuessVendor, arrayList, device.xaddrs, null);
                            bArr = bArr2;
                            i2 = i5;
                            i3 = i4;
                            i = i6;
                        }
                    } catch (SocketTimeoutException e3) {
                    }
                    z2 = z;
                    bArr = bArr;
                    i2 = i2;
                    i3 = i3;
                    i = i;
                }
            } catch (Exception e4) {
                try {
                    if (this.onvifSocket != null) {
                        this.onvifSocket.close();
                    }
                } catch (Exception e5) {
                }
                try {
                    if (this.multicastLock != null && this.multicastLock.isHeld()) {
                        this.multicastLock.release();
                    }
                } catch (Exception e6) {
                }
            }
        } finally {
            try {
                if (this.onvifSocket != null) {
                    this.onvifSocket.close();
                }
            } catch (Exception e7) {
            }
            try {
                if (this.multicastLock != null && this.multicastLock.isHeld()) {
                    this.multicastLock.release();
                }
            } catch (Exception e8) {
            }
            layerDone();
        }
    }

    static int portOf(String str) {
        if (str == null) {
            return -1;
        }
        try {
            URI uri = new URI(str);
            int port = uri.getPort();
            if (port > 0) {
                return port;
            }
            String scheme = uri.getScheme();
            if ("http".equalsIgnoreCase(scheme)) {
                return 80;
            }
            return "https".equalsIgnoreCase(scheme) ? 443 : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private void startSweep() {
        new Thread(new Runnable() { // from class: app.control.launcher.CamScanner$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                CamScanner.this.lambda$startSweep$6();
            }
        }, "cam-scan-sweep").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSweep$6() {
        try {
            List<String> listHosts24 = CamDiscovery.hosts24(currentIpv4());
            if (listHosts24.isEmpty()) {
                layerDone();
                return;
            }
            this.sweepPool = Executors.newFixedThreadPool(32);
            final AtomicInteger atomicInteger = new AtomicInteger(listHosts24.size());
            for (final String str : listHosts24) {
                if (this.stopped.get()) {
                    break;
                } else {
                    this.sweepPool.execute(new Runnable() { // from class: app.control.launcher.CamScanner$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            CamScanner.this.lambda$startSweep$5(str, atomicInteger);
                        }
                    });
                }
            }
            this.sweepPool.shutdown();
            try {
                this.sweepPool.awaitTermination(15000L, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
            }
        } catch (Exception e2) {
            layerDone();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSweep$5(String str, AtomicInteger atomicInteger) {
        try {
            probeHost(str);
        } finally {
            if (atomicInteger.decrementAndGet() <= 0) {
                layerDone();
            }
        }
    }

    private void probeHost(String str) {
        if (this.stopped.get()) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        String strHeaderValue = "";
        String strSubstring = "";
        boolean z = false;
        for (int i : SWEEP_PORTS) {
            if (this.stopped.get()) {
                return;
            }
            Socket socket = new Socket();
            try {
                try {
                    socket.connect(new InetSocketAddress(str, i), 300);
                    arrayList.add(Integer.valueOf(i));
                    if (i == 554) {
                        try {
                            socket.close();
                        } catch (Exception e) {
                        }
                        z = true;
                    } else if (i == 443) {
                        try {
                            socket.close();
                        } catch (Exception e2) {
                        }
                    } else {
                        socket.setSoTimeout(SWEEP_READ_MS);
                        OutputStream outputStream = socket.getOutputStream();
                        outputStream.write(("GET / HTTP/1.0\r\nHost: " + str + "\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
                        outputStream.flush();
                        InputStream inputStream = socket.getInputStream();
                        byte[] bArr = new byte[4096];
                        int i2 = 0;
                        while (i2 < 4096) {
                            try {
                                int i3 = inputStream.read(bArr, i2, 4096 - i2);
                                if (i3 < 0 || (i2 = i2 + i3) > 1024) {
                                    break;
                                }
                            } catch (Exception e3) {
                            }
                        }
                        if (i2 > 0) {
                            String str2 = new String(bArr, 0, i2, StandardCharsets.ISO_8859_1);
                            strHeaderValue = headerValue(str2, "Server");
                            if (str2.length() > 2048) {
                                strSubstring = str2.substring(0, 2048);
                            } else {
                                strSubstring = str2;
                            }
                        }
                        try {
                            socket.close();
                        } catch (Exception e4) {
                        }
                    }
                } catch (Exception e5) {
                    // M2: jadx finally rendered as catch+rethrow
                }
            } finally {
                try {
                    socket.close();
                } catch (Exception e6) {
                }
            }
        }
        if (!arrayList.isEmpty() && CamDiscovery.sweepLooksLikeCamera(z, strHeaderValue, strSubstring)) {
            merge(str, 4, "", 0, CamDiscovery.guessVendor(strHeaderValue, strSubstring), arrayList, null, null);
        }
    }

    private static String headerValue(String str, String str2) {
        String lowerCase = str.toLowerCase();
        String str3 = str2.toLowerCase() + ":";
        int iIndexOf = lowerCase.indexOf(str3);
        if (iIndexOf < 0) {
            return "";
        }
        int length = iIndexOf + str3.length();
        while (length < str.length() && (str.charAt(length) == ' ' || str.charAt(length) == '\t')) {
            length++;
        }
        int iIndexOf2 = str.indexOf(13, length);
        if (iIndexOf2 < 0) {
            iIndexOf2 = str.indexOf(10, length);
        }
        if (iIndexOf2 < 0) {
            iIndexOf2 = str.length();
        }
        return str.substring(length, iIndexOf2).trim();
    }

    private String currentIpv4() {
        int ipAddress;
        try {
            WifiManager wifiManager = (WifiManager) this.f7app.getSystemService("wifi");
            if (wifiManager != null && wifiManager.getConnectionInfo() != null && (ipAddress = wifiManager.getConnectionInfo().getIpAddress()) != 0) {
                return (ipAddress & 255) + "." + ((ipAddress >> 8) & 255) + "." + ((ipAddress >> 16) & 255) + "." + ((ipAddress >> 24) & 255);
            }
        } catch (Exception e) {
        }
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterfaceNextElement = networkInterfaces.nextElement();
                if (networkInterfaceNextElement.isUp() && !networkInterfaceNextElement.isLoopback()) {
                    Enumeration<InetAddress> inetAddresses = networkInterfaceNextElement.getInetAddresses();
                    while (inetAddresses.hasMoreElements()) {
                        InetAddress inetAddressNextElement = inetAddresses.nextElement();
                        if ((inetAddressNextElement instanceof Inet4Address) && inetAddressNextElement.isSiteLocalAddress()) {
                            return inetAddressNextElement.getHostAddress();
                        }
                    }
                }
            }
            return "";
        } catch (Exception e2) {
            return "";
        }
    }
}
