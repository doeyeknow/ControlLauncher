/* M1 provenance: jadx-synthetic-file. D8 synthetic class emitted by jadx as separate file; referenced by decompiled code. Baseline 3.294/499. */
package app.control.launcher;

import android.net.wifi.p2p.WifiP2pInfo;
import android.net.wifi.p2p.WifiP2pManager;

/* JADX INFO: compiled from: D8$$SyntheticClass */
public final /* synthetic */ class MeshInternetService$6$$ExternalSyntheticLambda0 implements WifiP2pManager.ConnectionInfoListener {
    public final /* synthetic */ MeshInternetService f$0;

    public /* synthetic */ MeshInternetService$6$$ExternalSyntheticLambda0(MeshInternetService meshInternetService) {
        this.f$0 = meshInternetService;
    }

    @Override // android.net.wifi.p2p.WifiP2pManager.ConnectionInfoListener
    public final void onConnectionInfoAvailable(WifiP2pInfo wifiP2pInfo) {
        this.f$0.onP2pInfo(wifiP2pInfo);
    }
}
