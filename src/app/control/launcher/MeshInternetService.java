/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.net.wifi.p2p.WifiP2pConfig;
import android.net.wifi.p2p.WifiP2pDevice;
import android.net.wifi.p2p.WifiP2pDeviceList;
import android.net.wifi.p2p.WifiP2pGroup;
import android.net.wifi.p2p.WifiP2pInfo;
import android.net.wifi.p2p.WifiP2pManager;
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceInfo;
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceRequest;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public class MeshInternetService extends Service {
    private static final long CONNECT_MIN_GAP_MS = 15000;
    private static final long GROUP_MIN_GAP_MS = 15000;
    private static final long GW_EXPIRY_MS = 10000;
    private static final long GW_FAIL_SKIP_MS = 30000;
    private static final int NOTIF_ID = 3;
    private static final String TAG = "MeshInternetService";
    private ScheduledExecutorService coord;
    private String currentGwPub;
    private GatewayDiscovery discovery;
    private boolean gatewayServiceAdded;
    private String gatewayServiceKey;
    private boolean groupCreatedByUs;
    private String groupNetworkName;
    private InetAddress groupOwnerAddr;
    private String groupPassphrase;
    private boolean isGroupOwner;
    private long lastConnectAttempt;
    private long lastDiscoverAttempt;
    private long lastGroupAttempt;
    private long lastServiceDiscoverAttempt;
    private WifiManager.MulticastLock multicastLock;
    private ConnectivityManager.NetworkCallback netCallback;
    private WifiP2pManager p2p;
    private WifiP2pManager.Channel p2pChannel;
    private BroadcastReceiver p2pReceiver;
    private GatewayRelay relay;
    private InetAddress relayBindAddr;
    private String serviceGatewayPeer;
    private String serviceNetworkName;
    private String servicePassphrase;
    private final List<WifiP2pDevice> peers = new ArrayList();
    private long groupFailGapMs = 15000;
    private final Map<String, Tracked> gateways = new HashMap();

    private static final class Tracked {
        long firstSeen;
        GatewayDiscovery.Gateway gw;
        long lastFail;
        long lastSeen;

        private Tracked() {
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        MeshHotspotGuard.registerService(this);
        super.onCreate();
        MeshInternet.serviceAlive = true;
        this.coord = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda10
            @Override // java.util.concurrent.ThreadFactory
            public final Thread newThread(Runnable runnable) {
                return MeshInternetService.lambda$onCreate$0(runnable);
            }
        });
        StartupGuard.startForegroundSafe(this, 3, buildNotification("Mesh internet is watching."));
        StartupGuard.callPrivateGuarded(this, "ensureP2p");
        StartupGuard.callPrivateGuarded(this, "registerP2pReceiver");
        try {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService("wifi");
            if (wifiManager != null) {
                this.multicastLock = wifiManager.createMulticastLock("control-mesh");
                this.multicastLock.setReferenceCounted(false);
                this.multicastLock.acquire();
            }
        } catch (Exception e) {
            MeshInternet.diag(this, "Multicast lock failed: " + String.valueOf(e));
        }
        this.discovery = new GatewayDiscovery();
        this.discovery.startListening(new GatewayDiscovery.Listener() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda11
            @Override // app.control.launcher.GatewayDiscovery.Listener
            public final void onGateway(GatewayDiscovery.Gateway gateway) {
                MeshInternetService.this.lambda$onCreate$2(gateway);
            }
        });
        registerNetCallback();
        this.coord.scheduleWithFixedDelay(new Runnable() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                MeshInternetService.this.lambda$onCreate$3();
            }
        }, 5L, 30L, TimeUnit.SECONDS);
        this.coord.execute(new MeshInternetService$$ExternalSyntheticLambda3(this));
    }

    static /* synthetic */ Thread lambda$onCreate$0(Runnable runnable) {
        Thread thread = new Thread(runnable, "mesh-coord");
        thread.setDaemon(true);
        return thread;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(final GatewayDiscovery.Gateway gateway) {
        this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                MeshInternetService.this.lambda$onCreate$1(gateway);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3() {
        try {
            reconcileLocked();
        } catch (Throwable th) {
            Log.w(TAG, "periodic reconcile failed: " + th.getMessage());
        }
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (intent == null) {
            return 1;
        }
        String action = intent.getAction();
        if (MeshInternet.ACTION_DISCOVER_PEERS.equals(action)) {
            this.coord.execute(new MeshInternetService$$ExternalSyntheticLambda0(this));
        } else if (MeshInternet.ACTION_CONNECT_PEER.equals(action)) {
            final String stringExtra = intent.getStringExtra(MeshInternet.EXTRA_PEER_ADDR);
            if (stringExtra != null) {
                this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        MeshInternetService.this.lambda$onStartCommand$4(stringExtra);
                    }
                });
            }
        } else if (MeshInternet.ACTION_GATEWAY_FAILED.equals(action)) {
            final String stringExtra2 = intent.getStringExtra("mesh_gw_pub");
            if (stringExtra2 != null) {
                this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        MeshInternetService.this.lambda$onStartCommand$5(stringExtra2);
                    }
                });
            }
        } else {
            this.coord.execute(new MeshInternetService$$ExternalSyntheticLambda3(this));
        }
        return 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStartCommand$5(String str) {
        Tracked tracked = this.gateways.get(str);
        if (tracked != null) {
            tracked.lastFail = System.currentTimeMillis();
        }
        if (str.equals(this.currentGwPub)) {
            this.currentGwPub = null;
        }
        reconcileLocked();
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onDestroy() {
        MeshHotspotGuard.unregisterService(this);
        MeshInternet.serviceAlive = false;
        if (this.coord != null) {
            this.coord.shutdownNow();
        }
        if (this.netCallback != null) {
            try {
                ((ConnectivityManager) getSystemService("connectivity")).unregisterNetworkCallback(this.netCallback);
            } catch (Exception e) {
            }
        }
        if (this.multicastLock != null) {
            try {
                this.multicastLock.release();
            } catch (Exception e2) {
            }
            this.multicastLock = null;
        }
        if (this.discovery != null) {
            this.discovery.stop();
        }
        stopRelay();
        if (this.p2pReceiver != null) {
            try {
                unregisterReceiver(this.p2pReceiver);
            } catch (Exception e3) {
            }
        }
        if (this.groupCreatedByUs && this.p2p != null && this.p2pChannel != null) {
            try {
                this.p2p.removeGroup(this.p2pChannel, null);
            } catch (SecurityException e4) {
            }
        }
        MeshInternet.state = "off";
        MeshInternet.gatewayName = null;
        MeshInternet.clientCount = 0;
        super.onDestroy();
    }

    private Notification buildNotification(String str) {
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager.getNotificationChannel("control-background") == null) {
            notificationManager.createNotificationChannel(new NotificationChannel("control-background", "Mesh internet", 1));
        }
        return new Notification.Builder(this, "control-background").setContentTitle("Mesh internet").setContentText(str).setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setOngoing(true).build();
    }

    private void updateNotification(String str) {
        try {
            ((NotificationManager) getSystemService("notification")).notify(3, buildNotification(str));
        } catch (Exception e) {
        }
    }

    private void registerNetCallback() {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
            this.netCallback = new AnonymousClass1();
            connectivityManager.registerDefaultNetworkCallback(this.netCallback);
        } catch (Exception e) {
            Log.w(TAG, "net callback failed: " + e.getMessage());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.MeshInternetService$1, reason: invalid class name */
    class AnonymousClass1 extends ConnectivityManager.NetworkCallback {
        AnonymousClass1() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onAvailable$0() {
            MeshInternetService.this.reconcileLocked();
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(Network network) {
            MeshInternetService.this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onAvailable$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onLost$1() {
            MeshInternetService.this.reconcileLocked();
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            MeshInternetService.this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$1$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onLost$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCapabilitiesChanged$2() {
            MeshInternetService.this.reconcileLocked();
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            MeshInternetService.this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onCapabilitiesChanged$2();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: onGateway, reason: merged with bridge method [inline-methods] */
    public void lambda$onCreate$1(GatewayDiscovery.Gateway gateway) {
        MeshHotspotGuard.onGatewaySeen(gateway.name, gateway.transport, gateway.pubB64, gateway.address.getHostAddress(), gateway.tcpPort);
        String strRelayPub = Profile.relayPub(this);
        if (strRelayPub == null || !strRelayPub.equals(gateway.pubB64)) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            Tracked tracked = this.gateways.get(gateway.pubB64);
            if (tracked == null) {
                tracked = new Tracked();
                tracked.firstSeen = jCurrentTimeMillis;
                this.gateways.put(gateway.pubB64, tracked);
            }
            tracked.gw = gateway;
            tracked.lastSeen = jCurrentTimeMillis;
            MeshInternet.diag(this, "Client: heard gateway " + gateway.name + " at " + gateway.address.getHostAddress() + ":" + gateway.tcpPort + " (" + gateway.transport + ").");
            reconcileLocked();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reconcileLocked() {
        MeshHotspotGuard.onReconcile(this);
        boolean zShareOn = MeshInternet.shareOn(this);
        boolean zUseOn = MeshInternet.useOn(this);
        if (!zShareOn && !zUseOn) {
            stopRelay();
            if (MeshInternet.natOn(this)) {
                MeshInternet.stopNat(this, true);
            }
            MeshInternet.state = "off";
            MeshInternet.gatewayName = null;
            MeshInternet.clientCount = 0;
            MeshInternet.broadcastState(this);
            stopSelf();
            return;
        }
        boolean zHasValidatedInternet = MeshInternet.hasValidatedInternet(this);
        MeshInternet.diag(this, "Stage: validated internet=" + zHasValidatedInternet + " (" + MeshInternet.transportType(this) + "), Wi-Fi on=" + wifiEnabled() + ", nearby permission=" + hasP2pPermission() + ", VPN consent=" + MeshInternet.vpnConsentGranted(this) + ", use-when-offline=" + zUseOn + ", Psiphon VPN=" + PsiphonShare.vpnActive(this) + ", Psiphon SOCKS egress=" + PsiphonShare.egressReady(this) + ".");
        long jCurrentTimeMillis = System.currentTimeMillis();
        for (Map.Entry<String, Tracked> entry : new ArrayList<>(this.gateways.entrySet())) {
            if (jCurrentTimeMillis - ((Tracked) entry.getValue()).lastSeen > 10000) {
                this.gateways.remove(entry.getKey());
            }
        }
        if (zShareOn && MeshHotspotGuard.shareUpstreamOk(this)) {
            ensureP2pGroup();
            ensureRelay();
            ensureAnnouncing();
        } else {
            if (zShareOn && !zHasValidatedInternet) {
                MeshInternet.diag(this, "Gateway: NOT sharing — no validated internet on this phone (captive portal / no route counts as none), so nothing is announced.");
            }
            stopRelay();
        }
        boolean zNatOn = MeshInternet.natOn(this);
        if (zUseOn && !zHasValidatedInternet) {
            Tracked trackedPickGateway = pickGateway(jCurrentTimeMillis);
            if (trackedPickGateway != null && !trackedPickGateway.gw.pubB64.equals(this.currentGwPub)) {
                if (zNatOn) {
                    stopNatServiceOnly();
                }
                if (!MeshInternet.vpnConsentGranted(this)) {
                    MeshInternet.diag(this, "Client: gateway found but VPN consent missing — grant it in Mesh internet.");
                    publishState(MeshInternet.STATE_NEEDS_CONSENT, trackedPickGateway.gw.name);
                    return;
                } else {
                    this.currentGwPub = trackedPickGateway.gw.pubB64;
                    MeshInternet.startNat(this, trackedPickGateway.gw.address.getHostAddress(), trackedPickGateway.gw.tcpPort, trackedPickGateway.gw.pubB64, trackedPickGateway.gw.name);
                    publishState(MeshInternet.STATE_USING, trackedPickGateway.gw.name);
                    return;
                }
            }
            if (trackedPickGateway != null) {
                publishState(MeshInternet.STATE_USING, trackedPickGateway.gw.name);
                return;
            }
            if (zNatOn && this.currentGwPub != null && !this.gateways.containsKey(this.currentGwPub)) {
                publishState(MeshInternet.STATE_USING, MeshInternet.gatewayName);
                return;
            }
            maybeReconnectP2p();
            if (!wifiEnabled() && !zNatOn) {
                publishState(MeshInternet.STATE_WIFI_OFF, null);
                return;
            }
            if (!hasP2pPermission() && !zNatOn) {
                publishState(MeshInternet.STATE_NO_PERMISSION, null);
                return;
            } else if (zNatOn) {
                publishState(MeshInternet.STATE_USING, MeshInternet.gatewayName);
                return;
            } else {
                publishState(MeshInternet.STATE_SEARCHING, null);
                return;
            }
        }
        if (zNatOn) {
            MeshInternet.stopNat(this, true);
            this.currentGwPub = null;
        }
        if (!wifiEnabled() && zShareOn) {
            publishState(MeshInternet.STATE_WIFI_OFF, null);
            return;
        }
        if (this.relay != null) {
            publishState(MeshInternet.STATE_SHARING, null);
        } else if (zShareOn) {
            publishState(MeshInternet.STATE_SHARING_NO_INTERNET, null);
        } else {
            publishState(MeshInternet.STATE_IDLE, null);
        }
    }

    private Tracked pickGateway(long j) {
        Tracked tracked = null;
        for (Tracked tracked2 : this.gateways.values()) {
            if (j - tracked2.lastSeen <= 10000 && j - tracked2.lastFail >= GW_FAIL_SKIP_MS && (tracked == null || tracked2.firstSeen < tracked.firstSeen)) {
                tracked = tracked2;
            }
        }
        return tracked;
    }

    /* JADX WARN: Code duplicated, block: B:12:0x0019  */
    private void publishState(String str, String str2) {
        boolean z;
        if (str.equals(MeshInternet.state)) {
            String str3 = MeshInternet.gatewayName;
            if (str2 != null ? str2.equals(str3) : str3 == null) {
                z = false;
            } else {
                z = true;
            }
        } else {
            z = true;
        }
        MeshInternet.state = str;
        MeshInternet.gatewayName = str2;
        if (this.relay == null) {
            MeshInternet.clientCount = 0;
        }
        if (z) {
            MeshInternet.broadcastState(this);
            updateNotification(stateText(str, str2));
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:26:0x0053  */
    private String stateText(String str, String str2) {
        switch (str) {
            case "sharing":
                if (MeshInternet.clientCount > 0) {
                    return "Sharing with " + MeshInternet.clientCount + " phone(s).";
                }
                return "Sharing your connection with the mesh.";
            case "using":
                if (str2 == null) {
                    str2 = "a nearby phone";
                }
                return "Using mesh internet via " + str2 + " — ad blocking included.";
            case "searching":
                return "Connecting automatically to a nearby phone sharing its connection.";
            case "needs_consent":
                return "A gateway is nearby — VPN permission is needed to use it.";
            case "no_permission":
                return "Nearby-device permission is needed to find mesh phones.";
            case "wifi_off":
                return "Turn Wi-Fi on so phones can find each other on the mesh.";
            case "sharing_no_internet":
                return "Sharing is on, but this phone has no internet to share.";
            default:
                return "Mesh internet is watching.";
        }
    }

    private void stopNatServiceOnly() {
        Intent intent = new Intent(this, (Class<?>) NatVpnService.class);
        intent.setAction(NatVpnService.ACTION_STOP);
        startService(intent);
    }

    private void ensureRelay() {
        InetAddress inetAddressRelayBindAddress = relayBindAddress();
        if (inetAddressRelayBindAddress == null) {
            MeshInternet.diag(this, "Gateway: no P2P/Wi-Fi interface address yet — relay cannot bind, nothing announced. P2P group formed=" + (this.groupOwnerAddr != null) + ", group owner=" + this.isGroupOwner + ".");
            return;
        }
        if (this.relay == null || !inetAddressRelayBindAddress.equals(this.relayBindAddr)) {
            stopRelay();
            try {
                this.relay = new GatewayRelay(this, RelayKeys.b64UrlDecode(Profile.relayPub(this)), Prefs.upstreamDns(this), new GatewayRelay.Listener() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda5
                    @Override // app.control.launcher.GatewayRelay.Listener
                    public final void onClientCountChanged(int i) {
                        MeshInternetService.this.lambda$ensureRelay$6(i);
                    }
                });
                this.relay.start(inetAddressRelayBindAddress, GatewayDiscovery.RELAY_PORT);
                this.relayBindAddr = inetAddressRelayBindAddress;
                MeshInternet.diag(this, "Gateway: relay listening on " + inetAddressRelayBindAddress.getHostAddress() + ":8992, announcing every 2s. Other phone must join this Wi-Fi Direct group or same LAN to hear it.");
            } catch (Exception e) {
                MeshInternet.diag(this, "Gateway: relay start FAILED on " + inetAddressRelayBindAddress.getHostAddress() + ": " + String.valueOf(e));
                this.relay = null;
                this.relayBindAddr = null;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensureRelay$6(int i) {
        MeshInternet.clientCount = i;
        MeshInternet.broadcastState(this);
        updateNotification(stateText(MeshInternet.state, MeshInternet.gatewayName));
    }

    private void stopRelay() {
        removeGatewayService();
        if (this.relay != null) {
            this.relay.stop();
            this.relay = null;
            this.relayBindAddr = null;
            MeshInternet.clientCount = 0;
            if (this.discovery != null) {
                this.discovery.stopAnnouncing();
            }
            OwnLog.log(this, "Mesh internet", "Gateway relay stopped");
            return;
        }
        if (this.discovery != null) {
            this.discovery.stopAnnouncing();
        }
    }

    private void ensureAnnouncing() {
        if (this.relay == null || this.discovery == null) {
            return;
        }
        if (GatewayDiscovery.announceError != null) {
            MeshInternet.diag(this, "Gateway: announcement FAILED: " + GatewayDiscovery.announceError);
        }
        if (GatewayDiscovery.listenError != null) {
            MeshInternet.diag(this, "Client: announcement listener FAILED: " + GatewayDiscovery.listenError);
        }
        this.discovery.startAnnouncing(Profile.displayName(this), Profile.relayPub(this), MeshInternet.transportType(this), this.relayBindAddr);
        ensureGatewayService();
    }

    private void ensureGatewayService() {
        if (this.p2p == null || this.p2pChannel == null || !hasP2pPermission() || !MeshHotspotGuard.applyPersistedCreds(this)) {
            return;
        }
        final String str = Profile.displayName(this) + "|" + Profile.relayPub(this) + "|" + this.groupNetworkName + "|" + this.groupPassphrase;
        if (this.gatewayServiceAdded && str.equals(this.gatewayServiceKey)) {
            return;
        }
        this.gatewayServiceAdded = true;
        this.gatewayServiceKey = str;
        try {
            HashMap map = new HashMap();
            map.put(FinderChrome.SORT_NAME, Profile.displayName(this));
            map.put("pub", Profile.relayPub(this));
            if (this.groupNetworkName != null && this.groupPassphrase != null) {
                map.put("ssid", this.groupNetworkName);
                map.put("pass", this.groupPassphrase);
            }
            final WifiP2pDnsSdServiceInfo wifiP2pDnsSdServiceInfoNewInstance = WifiP2pDnsSdServiceInfo.newInstance("control-gateway", "_control-gw._tcp", map);
            this.p2p.clearLocalServices(this.p2pChannel, new WifiP2pManager.ActionListener() { // from class: app.control.launcher.MeshInternetService.2
                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onSuccess() {
                    MeshInternetService.this.addGatewayService(wifiP2pDnsSdServiceInfoNewInstance, str);
                }

                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onFailure(int i) {
                    MeshInternetService.this.addGatewayService(wifiP2pDnsSdServiceInfoNewInstance, str);
                }
            });
        } catch (Exception e) {
            this.gatewayServiceAdded = false;
            this.gatewayServiceKey = null;
            Log.w(TAG, "gateway service failed: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addGatewayService(WifiP2pDnsSdServiceInfo wifiP2pDnsSdServiceInfo, final String str) {
        try {
            this.p2p.addLocalService(this.p2pChannel, wifiP2pDnsSdServiceInfo, new WifiP2pManager.ActionListener() { // from class: app.control.launcher.MeshInternetService.3
                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onSuccess() {
                    MeshInternet.diag(MeshInternetService.this, "Gateway: Wi-Fi Direct service advertised (offline phones can discover + auto-join).");
                }

                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onFailure(int i) {
                    MeshInternet.diag(MeshInternetService.this, "Gateway: service advertise FAILED: " + MeshInternetService.p2pReason(i));
                    if (str.equals(MeshInternetService.this.gatewayServiceKey)) {
                        MeshInternetService.this.gatewayServiceAdded = false;
                        MeshInternetService.this.gatewayServiceKey = null;
                    }
                    Log.w(MeshInternetService.TAG, "gateway service add failed: reason " + i);
                }
            });
        } catch (Exception e) {
            this.gatewayServiceAdded = false;
            this.gatewayServiceKey = null;
            Log.w(TAG, "gateway service add failed: " + e.getMessage());
        }
    }

    private void removeGatewayService() {
        if (this.gatewayServiceAdded) {
            this.gatewayServiceAdded = false;
            this.gatewayServiceKey = null;
            try {
                if (this.p2p != null && this.p2pChannel != null) {
                    this.p2p.clearLocalServices(this.p2pChannel, null);
                }
            } catch (Exception e) {
            }
        }
    }

    private void discoverGatewayServices() {
        if (this.p2p == null || this.p2pChannel == null || !hasP2pPermission()) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.lastServiceDiscoverAttempt < 15000) {
            return;
        }
        this.lastServiceDiscoverAttempt = jCurrentTimeMillis;
        try {
            this.p2p.setDnsSdResponseListeners(this.p2pChannel, new WifiP2pManager.DnsSdServiceResponseListener() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda7
                @Override // android.net.wifi.p2p.WifiP2pManager.DnsSdServiceResponseListener
                public final void onDnsSdServiceAvailable(String str, String str2, WifiP2pDevice wifiP2pDevice) {
                    MeshInternetService.this.lambda$discoverGatewayServices$7(str, str2, wifiP2pDevice);
                }
            }, new WifiP2pManager.DnsSdTxtRecordListener() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda8
                @Override // android.net.wifi.p2p.WifiP2pManager.DnsSdTxtRecordListener
                public final void onDnsSdTxtRecordAvailable(String str, Map map, WifiP2pDevice wifiP2pDevice) {
                    MeshInternetService.this.lambda$discoverGatewayServices$8(str, map, wifiP2pDevice);
                }
            });
            this.p2p.clearServiceRequests(this.p2pChannel, new WifiP2pManager.ActionListener() { // from class: app.control.launcher.MeshInternetService.4
                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onSuccess() {
                    MeshInternetService.this.p2p.addServiceRequest(MeshInternetService.this.p2pChannel, WifiP2pDnsSdServiceRequest.newInstance(), new WifiP2pManager.ActionListener() { // from class: app.control.launcher.MeshInternetService.4.1
                        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                        public void onSuccess() {
                            MeshInternetService.this.p2p.discoverServices(MeshInternetService.this.p2pChannel, null);
                        }

                        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                        public void onFailure(int i) {
                            MeshInternet.diag(MeshInternetService.this, "Client: service discovery FAILED: " + MeshInternetService.p2pReason(i));
                        }
                    });
                }

                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onFailure(int i) {
                    onSuccess();
                }
            });
        } catch (Exception e) {
            Log.w(TAG, "service discovery failed: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$discoverGatewayServices$7(String str, String str2, WifiP2pDevice wifiP2pDevice) {
        if (wifiP2pDevice == null) {
            return;
        }
        this.serviceGatewayPeer = wifiP2pDevice.deviceAddress;
        MeshInternet.diag(this, "Client: discovered gateway service from " + wifiP2pDevice.deviceName + ".");
        this.coord.execute(new MeshInternetService$$ExternalSyntheticLambda0(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$discoverGatewayServices$8(String str, Map map, WifiP2pDevice wifiP2pDevice) {
        if (wifiP2pDevice == null) {
            return;
        }
        this.serviceGatewayPeer = wifiP2pDevice.deviceAddress;
        if (map != null) {
            this.serviceNetworkName = (String) map.get("ssid");
            String str2 = (String) map.get("pass");
            this.servicePassphrase = str2;
            MeshHotspotGuard.onClientCreds(this.serviceGatewayPeer, this.serviceNetworkName, str2);
        }
        MeshInternet.diag(this, "Client: gateway group credentials received=" + (this.serviceNetworkName != null) + " — joining group.");
        this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                MeshInternetService.this.maybeReconnectP2p();
            }
        });
    }

    private InetAddress relayBindAddress() {
        if (this.isGroupOwner && this.groupOwnerAddr != null) {
            return this.groupOwnerAddr;
        }
        InetAddress inetAddressFirstInterfaceAddress = firstInterfaceAddress("p2p");
        if (inetAddressFirstInterfaceAddress != null) {
            return inetAddressFirstInterfaceAddress;
        }
        InetAddress inetAddressFirstInterfaceAddress2 = firstInterfaceAddress("wlan");
        if (inetAddressFirstInterfaceAddress2 != null) {
            return inetAddressFirstInterfaceAddress2;
        }
        if (this.groupOwnerAddr != null) {
            return this.groupOwnerAddr;
        }
        return null;
    }

    private InetAddress firstInterfaceAddress(String str) {
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterfaceNextElement = networkInterfaces.nextElement();
                if (networkInterfaceNextElement.getName().startsWith(str) && networkInterfaceNextElement.isUp()) {
                    Enumeration<InetAddress> inetAddresses = networkInterfaceNextElement.getInetAddresses();
                    while (inetAddresses.hasMoreElements()) {
                        InetAddress inetAddressNextElement = inetAddresses.nextElement();
                        if ((inetAddressNextElement instanceof Inet4Address) && !inetAddressNextElement.isLoopbackAddress()) {
                            return inetAddressNextElement;
                        }
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean wifiEnabled() {
        try {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService("wifi");
            return wifiManager != null && wifiManager.isWifiEnabled();
        } catch (Exception e) {
            return true;
        }
    }

    private boolean hasP2pPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            return checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") == 0;
        }
        return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
    }

    private void ensureP2p() {
        if (this.p2p != null) {
            return;
        }
        try {
            this.p2p = (WifiP2pManager) getSystemService("wifip2p");
            if (this.p2p != null) {
                this.p2pChannel = this.p2p.initialize(this, getMainLooper(), null);
            }
        } catch (Exception e) {
            Log.w(TAG, "p2p init failed: " + e.getMessage());
        }
    }

    private void registerP2pReceiver() {
        if (this.p2p == null || this.p2pReceiver != null) {
            return;
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.net.wifi.p2p.PEERS_CHANGED");
        intentFilter.addAction("android.net.wifi.p2p.CONNECTION_STATE_CHANGE");
        this.p2pReceiver = new AnonymousClass5();
        try {
            registerReceiver(this.p2pReceiver, intentFilter);
        } catch (Exception e) {
            Log.w(TAG, "p2p receiver failed: " + e.getMessage());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.MeshInternetService$5, reason: invalid class name */
    class AnonymousClass5 extends BroadcastReceiver {
        AnonymousClass5() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.net.wifi.p2p.PEERS_CHANGED".equals(action)) {
                try {
                    MeshInternetService.this.p2p.requestPeers(MeshInternetService.this.p2pChannel, new WifiP2pManager.PeerListListener() { // from class: app.control.launcher.MeshInternetService$5$$ExternalSyntheticLambda1
                        @Override // android.net.wifi.p2p.WifiP2pManager.PeerListListener
                        public final void onPeersAvailable(WifiP2pDeviceList wifiP2pDeviceList) {
                            AnonymousClass5.this.lambda$onReceive$1(wifiP2pDeviceList);
                        }
                    });
                } catch (SecurityException e) {
                }
            } else if ("android.net.wifi.p2p.CONNECTION_STATE_CHANGE".equals(action)) {
                try {
                    WifiP2pManager wifiP2pManager = MeshInternetService.this.p2p;
                    WifiP2pManager.Channel channel = MeshInternetService.this.p2pChannel;
                    final MeshInternetService meshInternetService = MeshInternetService.this;
                    wifiP2pManager.requestConnectionInfo(channel, new WifiP2pManager.ConnectionInfoListener() { // from class: app.control.launcher.MeshInternetService$5$$ExternalSyntheticLambda2
                        @Override // android.net.wifi.p2p.WifiP2pManager.ConnectionInfoListener
                        public final void onConnectionInfoAvailable(WifiP2pInfo wifiP2pInfo) {
                            meshInternetService.onP2pInfo(wifiP2pInfo);
                        }
                    });
                } catch (SecurityException e2) {
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$1(WifiP2pDeviceList wifiP2pDeviceList) {
            synchronized (MeshInternetService.this.peers) {
                MeshInternetService.this.peers.clear();
                MeshInternetService.this.peers.addAll(wifiP2pDeviceList.getDeviceList());
            }
            MeshInternetService.this.broadcastPeers();
            if (MeshInternetService.this.coord != null && !MeshInternetService.this.coord.isShutdown()) {
                MeshInternetService.this.coord.execute(new Runnable() { // from class: app.control.launcher.MeshInternetService$5$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass5.this.lambda$onReceive$0();
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0() {
            MeshInternetService.this.maybeReconnectP2p();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onP2pInfo(WifiP2pInfo wifiP2pInfo) {
        try {
            this.groupOwnerAddr = wifiP2pInfo.groupOwnerAddress;
            this.isGroupOwner = wifiP2pInfo.isGroupOwner;
            if (wifiP2pInfo.groupFormed) {
                MeshInternet.diag(this, "P2P link formed: group owner=" + this.isGroupOwner + ", owner address=" + (this.groupOwnerAddr != null ? this.groupOwnerAddr.getHostAddress() : "unknown") + ".");
                requestGroupCredentials();
                if (this.coord != null && !this.coord.isShutdown()) {
                    this.coord.execute(new MeshInternetService$$ExternalSyntheticLambda3(this));
                    return;
                }
                return;
            }
            this.groupNetworkName = null;
            this.groupPassphrase = null;
        } catch (Exception e) {
        }
    }

    private void requestGroupCredentials() {
        if (this.p2p == null || this.p2pChannel == null || !hasP2pPermission()) {
            return;
        }
        try {
            this.p2p.requestGroupInfo(this.p2pChannel, new WifiP2pManager.GroupInfoListener() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda13
                @Override // android.net.wifi.p2p.WifiP2pManager.GroupInfoListener
                public final void onGroupInfoAvailable(WifiP2pGroup wifiP2pGroup) {
                    MeshInternetService.this.lambda$requestGroupCredentials$9(wifiP2pGroup);
                }
            });
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$requestGroupCredentials$9(WifiP2pGroup wifiP2pGroup) {
        if (wifiP2pGroup == null) {
            return;
        }
        this.groupNetworkName = wifiP2pGroup.getNetworkName();
        String passphrase = wifiP2pGroup.getPassphrase();
        this.groupPassphrase = passphrase;
        MeshHotspotGuard.onGroupCreds(this, this.groupNetworkName, passphrase);
        if (this.coord != null && !this.coord.isShutdown()) {
            this.coord.execute(new MeshInternetService$$ExternalSyntheticLambda3(this));
        }
    }

    private void ensureP2pGroup() {
        if (this.p2p == null || this.p2pChannel == null || !hasP2pPermission()) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.lastGroupAttempt >= this.groupFailGapMs && MeshHotspotGuard.canAttemptGroup(this)) {
            this.lastGroupAttempt = jCurrentTimeMillis;
            try {
                this.p2p.requestConnectionInfo(this.p2pChannel, new WifiP2pManager.ConnectionInfoListener() { // from class: app.control.launcher.MeshInternetService$$ExternalSyntheticLambda4
                    @Override // android.net.wifi.p2p.WifiP2pManager.ConnectionInfoListener
                    public final void onConnectionInfoAvailable(WifiP2pInfo wifiP2pInfo) {
                        MeshInternetService.this.lambda$ensureP2pGroup$10(wifiP2pInfo);
                    }
                });
            } catch (Exception e) {
                MeshHotspotGuard.groupFailed();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensureP2pGroup$10(WifiP2pInfo wifiP2pInfo) {
        if (wifiP2pInfo.groupFormed) {
            MeshHotspotGuard.groupAttemptDone(true);
            onP2pInfo(wifiP2pInfo);
            return;
        }
        try {
            AnonymousClass6 anonymousClass6 = new AnonymousClass6();
            if (Build.VERSION.SDK_INT >= 29) {
                try {
                    WifiP2pConfig wifiP2pConfigMeshGroupConfig = MeshHotspotGuard.meshGroupConfig(this);
                    if (wifiP2pConfigMeshGroupConfig == null) {
                        MeshHotspotGuard.groupFailed();
                        return;
                    } else {
                        this.p2p.createGroup(this.p2pChannel, wifiP2pConfigMeshGroupConfig, anonymousClass6);
                        return;
                    }
                } catch (Exception e) {
                    Log.w(TAG, "persistent group config failed: " + e.getMessage());
                    WifiP2pManager wifiP2pManager = this.p2p;
                    WifiP2pManager.Channel channel = this.p2pChannel;
                    MeshHotspotGuard.groupFailed();
                    return;
                }
            }
            this.p2p.createGroup(this.p2pChannel, anonymousClass6);
        } catch (Exception e2) {
            MeshHotspotGuard.groupFailed();
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.MeshInternetService$6, reason: invalid class name */
    class AnonymousClass6 implements WifiP2pManager.ActionListener {
        AnonymousClass6() {
        }

        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
        public void onSuccess() {
            MeshHotspotGuard.groupCreated();
            MeshInternetService.this.groupCreatedByUs = true;
            MeshInternetService.this.groupFailGapMs = 15000L;
            MeshInternet.diag(MeshInternetService.this, "Gateway: Wi-Fi Direct group created.");
            try {
                MeshInternetService.this.p2p.requestConnectionInfo(MeshInternetService.this.p2pChannel, new MeshInternetService$6$$ExternalSyntheticLambda0(MeshInternetService.this));
            } catch (SecurityException e) {
            }
        }

        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
        public void onFailure(int i) {
            MeshHotspotGuard.groupFailed();
            MeshInternetService.this.groupFailGapMs = Math.min(120000L, MeshInternetService.this.groupFailGapMs * 2);
            MeshInternet.diag(MeshInternetService.this, "Gateway: group creation FAILED: " + MeshInternetService.p2pReason(i) + " — retry in " + (MeshInternetService.this.groupFailGapMs / 1000) + "s. If this phone is on a Wi-Fi AP, some radios can't run AP + Direct group together.");
            try {
                MeshInternetService.this.p2p.requestConnectionInfo(MeshInternetService.this.p2pChannel, new MeshInternetService$6$$ExternalSyntheticLambda0(MeshInternetService.this));
            } catch (SecurityException e) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void maybeReconnectP2p() {
        ArrayList arrayList;
        if (!MeshInternet.useOn(this) || MeshInternet.hasValidatedInternet(this) || MeshInternet.natOn(this) || !hasP2pPermission() || this.p2p == null || this.p2pChannel == null) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.lastConnectAttempt < MeshHotspotGuard.joinGapMs()) {
            return;
        }
        if (this.serviceNetworkName != null && this.servicePassphrase != null) {
            if (!MeshHotspotGuard.clientCredsUsable(this.serviceNetworkName, this.servicePassphrase)) {
                MeshHotspotGuard.expireClientCreds(this);
                return;
            } else {
                this.lastConnectAttempt = jCurrentTimeMillis;
                connectToGatewayGroup(this.serviceNetworkName, this.servicePassphrase, this.serviceGatewayPeer);
                return;
            }
        }
        String string = Prefs.get(this).getString(Prefs.KEY_MESH_LAST_GW_P2P, "");
        if (string == null || string.isEmpty()) {
            if (this.serviceGatewayPeer != null) {
                string = this.serviceGatewayPeer;
            } else {
                discoverGatewayServices();
                discoverPeers();
                return;
            }
        }
        synchronized (this.peers) {
            arrayList = new ArrayList(this.peers);
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            if (string.equals(((WifiP2pDevice) it.next()).deviceAddress)) {
                if (MeshHotspotGuard.beforeStoredPeerConnect(this, string)) {
                    this.lastConnectAttempt = jCurrentTimeMillis;
                    lambda$onStartCommand$4(string);
                    return;
                }
                return;
            }
        }
        discoverGatewayServices();
        discoverPeers();
    }

    private void connectToGatewayGroup(String str, String str2, String str3) {
        if (this.p2p == null || this.p2pChannel == null || !hasP2pPermission()) {
            return;
        }
        if (str3 != null) {
            Prefs.get(this).edit().putString(Prefs.KEY_MESH_LAST_GW_P2P, str3).apply();
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                WifiP2pConfig wifiP2pConfigBuild = new WifiP2pConfig.Builder().setNetworkName(str).setPassphrase(str2).enablePersistentMode(true).build();
                MeshInternet.diag(this, "Client: joining gateway group " + str + "…");
                this.p2p.connect(this.p2pChannel, wifiP2pConfigBuild, new AnonymousClass7(str3));
            } else if (str3 != null) {
                lambda$onStartCommand$4(str3);
            }
        } catch (Exception e) {
            Log.w(TAG, "p2p group join failed: " + e.getMessage());
            if (str3 != null) {
                lambda$onStartCommand$4(str3);
            }
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.MeshInternetService$7, reason: invalid class name */
    class AnonymousClass7 implements WifiP2pManager.ActionListener {
        final /* synthetic */ String val$peerAddress;

        AnonymousClass7(String str) {
            this.val$peerAddress = str;
        }

        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
        public void onSuccess() {
            MeshHotspotGuard.onJoinSuccess();
            MeshInternet.diag(MeshInternetService.this, "Client: group join accepted, waiting for link…");
        }

        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
        public void onFailure(int i) {
            MeshInternetService meshInternetService = MeshInternetService.this;
            MeshHotspotGuard.onJoinFailure(meshInternetService, i);
            MeshInternet.diag(meshInternetService, "Client: group join FAILED: " + MeshInternetService.p2pReason(i));
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFailure$0(String str) {
            MeshInternetService.this.lambda$onStartCommand$4(str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void discoverPeers() {
        if (this.p2p == null || this.p2pChannel == null) {
            broadcastPeers();
            return;
        }
        if (!hasP2pPermission()) {
            broadcastPeers();
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.lastDiscoverAttempt < 15000) {
            broadcastPeers();
            return;
        }
        this.lastDiscoverAttempt = jCurrentTimeMillis;
        try {
            this.p2p.discoverPeers(this.p2pChannel, new WifiP2pManager.ActionListener() { // from class: app.control.launcher.MeshInternetService.8
                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onSuccess() {
                    MeshInternetService.this.broadcastPeers();
                }

                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onFailure(int i) {
                    MeshInternetService.this.broadcastPeers();
                }
            });
        } catch (SecurityException e) {
            broadcastPeers();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void broadcastPeers() {
        ArrayList arrayList;
        synchronized (this.peers) {
            arrayList = new ArrayList(this.peers);
        }
        String[] strArr = new String[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            strArr[i] = ((WifiP2pDevice) arrayList.get(i)).deviceName + "|" + ((WifiP2pDevice) arrayList.get(i)).deviceAddress;
        }
        Intent intent = new Intent(MeshInternet.ACTION_PEERS);
        intent.putExtra(MeshInternet.EXTRA_PEERS, strArr);
        sendBroadcast(intent);
    }

    static String p2pReason(int i) {
        switch (i) {
            case 1:
                return "P2P_UNSUPPORTED";
            case 2:
                return "BUSY (radio busy / another discovery or group operation in flight)";
            case 3:
                return "NO_SERVICE_REQUESTS";
            default:
                return "ERROR(" + i + ")";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: connectToPeerAddress, reason: merged with bridge method [inline-methods] */
    public void lambda$onStartCommand$4(String str) {
        if (this.p2p == null || this.p2pChannel == null || !hasP2pPermission()) {
            return;
        }
        Prefs.get(this).edit().putString(Prefs.KEY_MESH_LAST_GW_P2P, str).apply();
        WifiP2pConfig wifiP2pConfig = new WifiP2pConfig();
        wifiP2pConfig.deviceAddress = str;
        wifiP2pConfig.wps.setup = 0;
        try {
            this.p2p.connect(this.p2pChannel, wifiP2pConfig, new WifiP2pManager.ActionListener() { // from class: app.control.launcher.MeshInternetService.9
                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onSuccess() {
                }

                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onFailure(int i) {
                    MeshInternetService meshInternetService = MeshInternetService.this;
                    MeshHotspotGuard.onJoinFailure(meshInternetService, i);
                    MeshInternet.diag(meshInternetService, "Client: peer connect FAILED: " + MeshInternetService.p2pReason(i) + " (invitation road may need a tap on the other phone).");
                }
            });
        } catch (SecurityException e) {
        }
    }
}
