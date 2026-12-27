/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

public class NatVpnService extends VpnService implements NatEngine.Host {
    public static final String ACTION_START = "app.control.launcher.START_MESH_NAT";
    public static final String ACTION_STOP = "app.control.launcher.STOP_MESH_NAT";
    private static final int BACKPRESSURE_BYTES = 262144;
    public static final String EXTRA_GW_ADDR = "mesh_gw_addr";
    public static final String EXTRA_GW_NAME = "mesh_gw_name";
    public static final String EXTRA_GW_PORT = "mesh_gw_port";
    public static final String EXTRA_GW_PUB = "mesh_gw_pub";
    private static final int NOTIF_ID = 4;
    private static final String TAG = "NatVpnService";
    private NatEngine engine;
    private boolean failed;
    private String gwPubB64;
    private Thread readerThread;
    private volatile boolean running;
    private SocksClient socks;
    private boolean stopLogged;
    private Thread tickerThread;
    private ParcelFileDescriptor tun;
    private FileOutputStream tunOut;
    private SocksClient.UdpRelay udpRelay;
    private final Object writeLock = new Object();
    private final Map<TcpFlow, SocksClient.TcpConn> conns = new IdentityHashMap();
    private String gwName = "a nearby phone";

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            shutdown();
            return 2;
        }
        if (this.running) {
            return 1;
        }
        final String stringExtra = intent != null ? intent.getStringExtra(EXTRA_GW_ADDR) : null;
        final int intExtra = intent != null ? intent.getIntExtra(EXTRA_GW_PORT, 0) : 0;
        this.gwPubB64 = intent != null ? intent.getStringExtra("mesh_gw_pub") : null;
        String stringExtra2 = intent != null ? intent.getStringExtra(EXTRA_GW_NAME) : null;
        if (stringExtra2 != null && !stringExtra2.isEmpty()) {
            this.gwName = stringExtra2;
        }
        if (stringExtra == null || intExtra <= 0 || this.gwPubB64 == null) {
            fail("missing gateway details");
            return 2;
        }
        startForeground(4, buildNotification());
        try {
            InetAddress byName = InetAddress.getByName(stringExtra);
            byte[] bArrRelaySeedBytes = Profile.relaySeedBytes(this);
            this.socks = new SocksClient(byName, intExtra, bArrRelaySeedBytes, RelayKeys.publicFromSeed(bArrRelaySeedBytes), RelayKeys.b64UrlDecode(this.gwPubB64), new SocksClient.Protector() { // from class: app.control.launcher.NatVpnService.1
                @Override // app.control.launcher.SocksClient.Protector
                public void protect(Socket socket) throws IOException {
                    if (!NatVpnService.this.protect(socket)) {
                        throw new IOException("protect() refused socket");
                    }
                }

                @Override // app.control.launcher.SocksClient.Protector
                public void protect(DatagramSocket datagramSocket) throws IOException {
                    if (!NatVpnService.this.protect(datagramSocket)) {
                        throw new IOException("protect() refused datagram socket");
                    }
                }
            });
            this.running = true;
            new Thread(new Runnable() { // from class: app.control.launcher.NatVpnService$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    NatVpnService.this.lambda$onStartCommand$0(stringExtra, intExtra);
                }
            }, "nat-probe").start();
            return 1;
        } catch (Exception e) {
            fail("bad gateway identity: " + e.getMessage());
            return 2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStartCommand$0(String str, int i) {
        MeshInternet.diag(this, "Client: probing gateway " + this.gwName + " at " + str + ":" + i + "…");
        String strProbe = this.socks.probe();
        if (strProbe != null) {
            fail("gateway probe failed (" + str + ":" + i + "): " + strProbe);
            return;
        }
        if (this.running) {
            MeshInternet.diag(this, "Client: gateway probe OK (auth + SOCKS), establishing TUN…");
            if (!establish()) {
                fail("could not create the VPN interface (VPN consent / slot)");
            } else {
                startEngine();
            }
        }
    }

    private void startEngine() {
        this.engine = new NatEngine(this);
        this.udpRelay = this.socks.openUdp(new SocksClient.UdpCallback() { // from class: app.control.launcher.NatVpnService.2
            @Override // app.control.launcher.SocksClient.UdpCallback
            public void onDatagram(int i, int i2, byte[] bArr) {
                NatEngine natEngine = NatVpnService.this.engine;
                if (natEngine != null) {
                    natEngine.onUdpReply(i, i2, bArr, System.currentTimeMillis());
                }
            }

            @Override // app.control.launcher.SocksClient.UdpCallback
            public void onClosed() {
                if (NatVpnService.this.running) {
                    NatVpnService.this.fail("gateway connection lost");
                }
            }
        });
        this.readerThread = new Thread(new Runnable() { // from class: app.control.launcher.NatVpnService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                NatVpnService.this.readLoop();
            }
        }, "nat-reader");
        this.readerThread.start();
        this.tickerThread = new Thread(new Runnable() { // from class: app.control.launcher.NatVpnService$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                NatVpnService.this.tickLoop();
            }
        }, "nat-ticker");
        this.tickerThread.start();
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESH_NAT_ON, true).apply();
        OwnLog.log(this, "Mesh internet", "Using mesh internet via " + this.gwName + " (ad blocking included)");
        Log.i(TAG, "NAT running via gateway");
        MeshInternet.diag(this, "Client: TUN up, routing via " + this.gwName + ".");
    }

    private Notification buildNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager.getNotificationChannel("control-background") == null) {
            notificationManager.createNotificationChannel(new NotificationChannel("control-background", "Mesh internet (VPN)", 1));
        }
        return new Notification.Builder(this, "control-background").setContentTitle("Using mesh internet via " + this.gwName).setContentText("Internet is coming through a nearby phone. Ad blocking is on.").setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setOngoing(true).build();
    }

    private boolean establish() {
        VpnService.Builder builder = new Builder();
        builder.setSession("Control mesh internet");
        builder.addAddress("10.0.0.2", 32);
        builder.addDnsServer("10.0.0.1");
        builder.addRoute("0.0.0.0", 0);
        builder.setMtu(NatEngine.MTU);
        for (String str : Prefs.getSet(this, Prefs.KEY_BYPASS_APPS)) {
            try {
                builder.addDisallowedApplication(str);
            } catch (Exception e) {
                Log.w(TAG, "bypass failed for " + str, e);
            }
        }
        try {
            builder.addDisallowedApplication(getPackageName());
        } catch (Exception e2) {
        }
        try {
            this.tun = builder.establish();
            if (this.tun == null) {
                Log.e(TAG, "establish() returned null");
                return false;
            }
            this.tunOut = new FileOutputStream(this.tun.getFileDescriptor());
            return true;
        } catch (IllegalStateException | SecurityException e3) {
            Log.e(TAG, "establish() threw", e3);
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readLoop() {
        NatEngine natEngine;
        FileInputStream fileInputStream = new FileInputStream(this.tun.getFileDescriptor());
        byte[] bArr = new byte[32767];
        while (this.running) {
            try {
                int i = fileInputStream.read(bArr);
                if (i > 0 && (natEngine = this.engine) != null) {
                    byte[] bArr2 = new byte[i];
                    System.arraycopy(bArr, 0, bArr2, 0, i);
                    try {
                        natEngine.onPacket(bArr2, i, System.currentTimeMillis());
                    } catch (Exception e) {
                        Log.w(TAG, "engine packet failed: " + e.getMessage());
                    }
                }
            } catch (IOException e2) {
                if (this.running) {
                    Log.w(TAG, "tun read failed", e2);
                    return;
                }
                return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tickLoop() {
        while (this.running) {
            try {
                Thread.sleep(NotifyPolicy.TALKING_REFRESH_MS);
                NatEngine natEngine = this.engine;
                if (natEngine != null && this.running) {
                    try {
                        natEngine.onTick(System.currentTimeMillis());
                    } catch (Exception e) {
                        Log.w(TAG, "engine tick failed: " + e.getMessage());
                    }
                }
            } catch (InterruptedException e2) {
                return;
            }
        }
    }

    @Override // app.control.launcher.NatEngine.Host
    public void openTcp(final TcpFlow tcpFlow, int i, int i2) {
        SocksClient socksClient = this.socks;
        if (socksClient == null) {
            this.engine.tcpFailed(tcpFlow, System.currentTimeMillis());
            return;
        }
        SocksClient.TcpConn tcpConnConnectTcp = socksClient.connectTcp(i, i2, new SocksClient.TcpCallbacks() { // from class: app.control.launcher.NatVpnService.3
            @Override // app.control.launcher.SocksClient.TcpCallbacks
            public void onConnected() {
                NatEngine natEngine = NatVpnService.this.engine;
                if (natEngine != null) {
                    natEngine.tcpConnected(tcpFlow, System.currentTimeMillis());
                }
            }

            @Override // app.control.launcher.SocksClient.TcpCallbacks
            public void onFailed() {
                NatEngine natEngine = NatVpnService.this.engine;
                if (natEngine != null) {
                    natEngine.tcpFailed(tcpFlow, System.currentTimeMillis());
                }
            }

            @Override // app.control.launcher.SocksClient.TcpCallbacks
            public void onData(byte[] bArr, int i3, int i4) {
                while (NatVpnService.this.running && tcpFlow.backlogBytes() > 262144) {
                    try {
                        Thread.sleep(20L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                NatEngine natEngine = NatVpnService.this.engine;
                if (natEngine != null) {
                    natEngine.tcpData(tcpFlow, bArr, i3, i4, System.currentTimeMillis());
                }
            }

            @Override // app.control.launcher.SocksClient.TcpCallbacks
            public void onClosed() {
                NatEngine natEngine = NatVpnService.this.engine;
                if (natEngine != null) {
                    natEngine.tcpClosed(tcpFlow, System.currentTimeMillis());
                }
            }
        });
        synchronized (this.conns) {
            this.conns.put(tcpFlow, tcpConnConnectTcp);
        }
    }

    @Override // app.control.launcher.NatEngine.Host
    public void writeRemote(TcpFlow tcpFlow, byte[] bArr) {
        SocksClient.TcpConn tcpConn;
        synchronized (this.conns) {
            tcpConn = this.conns.get(tcpFlow);
        }
        if (tcpConn == null) {
            return;
        }
        try {
            tcpConn.write(bArr);
        } catch (IOException e) {
        }
    }

    @Override // app.control.launcher.NatEngine.Host
    public void closeRemote(TcpFlow tcpFlow, boolean z) {
        SocksClient.TcpConn tcpConnRemove;
        synchronized (this.conns) {
            try {
                tcpConnRemove = z ? this.conns.get(tcpFlow) : this.conns.remove(tcpFlow);
            } catch (Throwable th) {
                throw th;
            }
        }
        if (tcpConnRemove == null) {
            return;
        }
        if (z) {
            tcpConnRemove.shutdownOutput();
        } else {
            tcpConnRemove.close();
        }
    }

    @Override // app.control.launcher.NatEngine.Host
    public void sendUdp(int i, int i2, byte[] bArr) {
        SocksClient.UdpRelay udpRelay = this.udpRelay;
        if (udpRelay != null) {
            udpRelay.send(i, i2, bArr);
        }
    }

    @Override // app.control.launcher.NatEngine.Host
    public boolean isBlocked(String str) {
        return Blocklist.isBlocked(this, str);
    }

    @Override // app.control.launcher.NatEngine.Host
    public void emit(byte[] bArr) {
        synchronized (this.writeLock) {
            try {
                if (this.tunOut != null) {
                    this.tunOut.write(bArr);
                    this.tunOut.flush();
                }
            } catch (IOException e) {
                Log.w(TAG, "tun write failed", e);
            }
        }
    }

    @Override // app.control.launcher.NatEngine.Host
    public void onBlockedQuery() {
        Prefs.get(this).edit().putLong(Prefs.KEY_BLOCKED_COUNT, Prefs.get(this).getLong(Prefs.KEY_BLOCKED_COUNT, 0L) + 1).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fail(String str) {
        if (this.failed) {
            return;
        }
        this.failed = true;
        this.stopLogged = true;
        Log.w(TAG, "NAT failed: " + str);
        OwnLog.log(this, "Mesh internet", "Mesh internet stopped (" + str + ")");
        MeshInternet.onNatFailed(this, this.gwPubB64);
        shutdown();
    }

    private void shutdown() {
        boolean z = this.running;
        this.running = false;
        if (z && !this.stopLogged) {
            OwnLog.log(this, "Mesh internet", "Mesh internet stopped");
        }
        if (this.engine != null) {
            try {
                this.engine.shutdown(System.currentTimeMillis());
            } catch (Exception e) {
            }
            this.engine = null;
        }
        if (this.udpRelay != null) {
            this.udpRelay.close();
            this.udpRelay = null;
        }
        synchronized (this.conns) {
            Iterator<SocksClient.TcpConn> it = this.conns.values().iterator();
            while (it.hasNext()) {
                it.next().close();
            }
            this.conns.clear();
        }
        try {
            if (this.tun != null) {
                this.tun.close();
            }
        } catch (IOException e2) {
        }
        this.tun = null;
        this.tunOut = null;
        stopForeground(true);
        stopSelf();
    }

    @Override // android.net.VpnService
    public void onRevoke() {
        MeshInternet.onNatRevoked(this);
        shutdown();
        super.onRevoke();
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.running = false;
        super.onDestroy();
    }
}
