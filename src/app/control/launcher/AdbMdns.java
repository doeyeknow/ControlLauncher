/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import java.net.InetAddress;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AdbMdns {
    public static final String TYPE_CONNECT = "_adb-tls-connect._tcp";
    public static final String TYPE_PAIRING = "_adb-tls-pairing._tcp";

    public interface Callback {
        void onError(String str);

        void onFound(InetAddress inetAddress, int i, String str);
    }

    public static final class Session {
        private Callback callback;
        private NsdManager.DiscoveryListener listener;
        private NsdManager mgr;
        private WifiManager.MulticastLock multicastLock;
        private boolean resolving;
        private final AtomicBoolean stopped = new AtomicBoolean(false);
        private final Handler main = new Handler(Looper.getMainLooper());
        private final Queue<NsdServiceInfo> pending = new ArrayDeque();
        private final Set<String> resolved = Collections.synchronizedSet(new HashSet());

        public void stop() {
            if (this.stopped.compareAndSet(false, true)) {
                try {
                    if (this.mgr != null && this.listener != null) {
                        this.mgr.stopServiceDiscovery(this.listener);
                    }
                } catch (Exception e) {
                }
                try {
                    if (this.multicastLock != null && this.multicastLock.isHeld()) {
                        this.multicastLock.release();
                    }
                } catch (Exception e2) {
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void enqueue(final NsdServiceInfo nsdServiceInfo) {
            this.main.post(new Runnable() { // from class: app.control.launcher.AdbMdns$Session$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    Session.this.lambda$enqueue$0(nsdServiceInfo);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$enqueue$0(NsdServiceInfo nsdServiceInfo) {
            if (this.stopped.get()) {
                return;
            }
            if (this.pending.size() < 12) {
                this.pending.add(nsdServiceInfo);
            }
            resolveNext();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void resolveNext() {
            NsdServiceInfo nsdServiceInfoPoll;
            if (this.stopped.get() || this.resolving || this.mgr == null || (nsdServiceInfoPoll = this.pending.poll()) == null) {
                return;
            }
            this.resolving = true;
            try {
                this.mgr.resolveService(nsdServiceInfoPoll, new AnonymousClass1());
            } catch (Exception e) {
                this.resolving = false;
                resolveNext();
            }
        }

        /* JADX INFO: renamed from: app.control.launcher.AdbMdns$Session$1, reason: invalid class name */
        class AnonymousClass1 implements NsdManager.ResolveListener {
            AnonymousClass1() {
            }

            @Override // android.net.nsd.NsdManager.ResolveListener
            public void onResolveFailed(final NsdServiceInfo nsdServiceInfo, final int i) {
                Session.this.main.post(new Runnable() { // from class: app.control.launcher.AdbMdns$Session$1$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass1.this.lambda$onResolveFailed$1(i, nsdServiceInfo);
                    }
                });
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onResolveFailed$1(int i, final NsdServiceInfo nsdServiceInfo) {
                Session.this.resolving = false;
                if (i == 3 && !Session.this.stopped.get()) {
                    Session.this.main.postDelayed(new Runnable() { // from class: app.control.launcher.AdbMdns$Session$1$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            AnonymousClass1.this.lambda$onResolveFailed$0(nsdServiceInfo);
                        }
                    }, 350L);
                }
                Session.this.resolveNext();
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onResolveFailed$0(NsdServiceInfo nsdServiceInfo) {
                Session.this.enqueue(nsdServiceInfo);
            }

            @Override // android.net.nsd.NsdManager.ResolveListener
            public void onServiceResolved(final NsdServiceInfo nsdServiceInfo) {
                Session.this.main.post(new Runnable() { // from class: app.control.launcher.AdbMdns$Session$1$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass1.this.lambda$onServiceResolved$2(nsdServiceInfo);
                    }
                });
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onServiceResolved$2(NsdServiceInfo nsdServiceInfo) {
                Session.this.resolving = false;
                InetAddress host = nsdServiceInfo.getHost();
                if (host != null) {
                    if (Session.this.resolved.add(host.getHostAddress() + ":" + nsdServiceInfo.getPort()) && Session.this.callback != null) {
                        Session.this.callback.onFound(host, nsdServiceInfo.getPort(), nsdServiceInfo.getServiceName());
                    }
                }
                Session.this.resolveNext();
            }
        }
    }

    private AdbMdns() {
    }

    public static Session discover(Context context, String str, final Callback callback) {
        final Session session = new Session();
        session.callback = callback;
        final AtomicBoolean atomicBoolean = new AtomicBoolean(false);
        try {
            Context applicationContext = context.getApplicationContext();
            try {
                WifiManager wifiManager = (WifiManager) applicationContext.getSystemService("wifi");
                if (wifiManager != null) {
                    session.multicastLock = wifiManager.createMulticastLock("control-adb-mdns");
                    session.multicastLock.setReferenceCounted(false);
                    session.multicastLock.acquire();
                }
            } catch (Exception e) {
            }
            session.mgr = (NsdManager) applicationContext.getSystemService("servicediscovery");
            if (session.mgr == null) {
                callback.onError("This phone has no mDNS (NSD) service.");
                session.stop();
                return session;
            }
            session.listener = new NsdManager.DiscoveryListener() { // from class: app.control.launcher.AdbMdns.1
                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onDiscoveryStarted(String str2) {
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onServiceFound(NsdServiceInfo nsdServiceInfo) {
                    session.enqueue(nsdServiceInfo);
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onServiceLost(NsdServiceInfo nsdServiceInfo) {
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onDiscoveryStopped(String str2) {
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onStartDiscoveryFailed(String str2, int i) {
                    if (atomicBoolean.compareAndSet(false, true)) {
                        callback.onError("Discovery failed to start (error " + i + ").");
                    }
                }

                @Override // android.net.nsd.NsdManager.DiscoveryListener
                public void onStopDiscoveryFailed(String str2, int i) {
                }
            };
            session.mgr.discoverServices(str, 1, session.listener);
            return session;
        } catch (Exception e2) {
            callback.onError("Discovery failed: " + e2.getMessage());
            session.stop();
            return session; // M2: jadx dropped catch-road return
        }
    }
}
