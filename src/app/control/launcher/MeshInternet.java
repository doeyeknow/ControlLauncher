/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.VpnService;
import android.util.Log;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;

public final class MeshInternet {
    public static final String ACTION_CONNECT_PEER = "app.control.launcher.MESH_CONNECT_PEER";
    public static final String ACTION_DISCOVER_PEERS = "app.control.launcher.MESH_DISCOVER_PEERS";
    public static final String ACTION_GATEWAY_FAILED = "app.control.launcher.MESH_GATEWAY_FAILED";
    public static final String ACTION_MESH_STATE_CHANGED = "app.control.launcher.MESH_STATE_CHANGED";
    public static final String ACTION_PEERS = "app.control.launcher.MESH_PEERS";
    public static final String ACTION_RECONCILE = "app.control.launcher.MESH_RECONCILE";
    public static final String EXTRA_CLIENTS = "mesh_clients";
    public static final String EXTRA_GATEWAY_NAME = "mesh_gateway_name";
    public static final String EXTRA_GW_PUB = "mesh_gw_pub";
    public static final String EXTRA_PEERS = "mesh_peers";
    public static final String EXTRA_PEER_ADDR = "mesh_peer_addr";
    public static final String EXTRA_STATE = "mesh_state";
    public static final String STATE_IDLE = "idle";
    public static final String STATE_NEEDS_CONSENT = "needs_consent";
    public static final String STATE_NO_PERMISSION = "no_permission";
    public static final String STATE_OFF = "off";
    public static final String STATE_SEARCHING = "searching";
    public static final String STATE_SHARING = "sharing";
    public static final String STATE_SHARING_NO_INTERNET = "sharing_no_internet";
    public static final String STATE_USING = "using";
    public static final String STATE_WIFI_OFF = "wifi_off";
    private static final String TAG = "MeshInternet";
    public static volatile String state = "off";
    public static volatile String gatewayName = null;
    public static volatile int clientCount = 0;
    public static volatile boolean serviceAlive = false;
    private static final ArrayDeque<String> DIAG = new ArrayDeque<>();
    private static String lastDiagLine = "";

    public static boolean hasValidatedInternet(Context context) {
        return MeshHotspotGuard.hasValidatedInternet(context);
    }

    public static boolean shareOn(Context context) {
        return MeshHotspotGuard.shareOn(context);
    }

    public static synchronized void diag(Context context, String str) {
        if (str != null) {
            if (!str.equals(lastDiagLine)) {
                lastDiagLine = str;
                DIAG.addLast(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + StringUtils.SPACE + str);
                while (DIAG.size() > 14) {
                    DIAG.removeFirst();
                }
                if (context != null) {
                    OwnLog.log(context, "Mesh internet", str);
                    broadcastState(context);
                }
            }
        }
    }

    public static synchronized String diagText() {
        if (DIAG.isEmpty()) {
            return "No mesh stages recorded yet — open this on both phones; each names its stage here.";
        }
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = DIAG.iterator();
        while (it.hasNext()) {
            sb.append(it.next()).append('\n');
        }
        return sb.toString().trim();
    }

    private MeshInternet() {
    }

    public static boolean useOn(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_MESH_USE, true);
    }

    public static boolean natOn(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_MESH_NAT_ON, false);
    }

    public static void setUse(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_MESH_USE, z).apply();
    }

    public static String transportType(Context context) {
        Network activeNetwork;
        NetworkCapabilities networkCapabilities;
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (connectivityManager == null || (activeNetwork = connectivityManager.getActiveNetwork()) == null || (networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork)) == null) {
                return "other";
            }
            if (networkCapabilities.hasTransport(0)) {
                return "cellular";
            }
            return networkCapabilities.hasTransport(1) ? "wifi" : "other";
        } catch (Exception e) {
            return "other";
        }
    }

    public static boolean vpnConsentGranted(Context context) {
        try {
            return VpnService.prepare(context) == null;
        } catch (Exception e) {
            return false;
        }
    }

    public static void reconcile(Context context, boolean z) {
        if (!natOn(context) && Prefs.get(context).getBoolean(Prefs.KEY_FILTER_PARKED, false)) {
            restoreParkedFilter(context);
        }
        if (PowerSaver.isActive(context)) {
            try {
                if (natOn(context)) {
                    stopNat(context, true);
                }
            } catch (Throwable th) {
            }
            if (serviceAlive) {
                Intent intent = new Intent(context, (Class<?>) MeshInternetService.class);
                intent.setAction(ACTION_RECONCILE);
                try {
                    context.startService(intent);
                    return;
                } catch (Throwable th2) {
                    return;
                }
            }
            return;
        }
        if (!shareOn(context) && !useOn(context)) {
            if (serviceAlive) {
                Intent intent2 = new Intent(context, (Class<?>) MeshInternetService.class);
                intent2.setAction(ACTION_RECONCILE);
                context.startService(intent2);
                return;
            }
            return;
        }
        Intent intent3 = new Intent(context, (Class<?>) MeshInternetService.class);
        intent3.setAction(ACTION_RECONCILE);
        try {
            context.startForegroundService(intent3);
        } catch (Exception e) {
            Log.w(TAG, "reconcile start failed: " + e.getMessage());
        }
    }

    public static void broadcastState(Context context) {
        Intent intent = new Intent(ACTION_MESH_STATE_CHANGED);
        intent.putExtra(EXTRA_STATE, state);
        intent.putExtra(EXTRA_GATEWAY_NAME, gatewayName);
        intent.putExtra(EXTRA_CLIENTS, clientCount);
        context.sendBroadcast(intent);
    }

    public static void startNat(Context context, String str, int i, String str2, String str3) {
        if (PowerSaver.isActive(context)) {
            return;
        }
        if (Prefs.get(context).getBoolean(Prefs.KEY_FILTER_ON, false)) {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_FILTER_PARKED, true).apply();
            Intent intent = new Intent(context, (Class<?>) DnsVpnService.class);
            intent.setAction(DnsVpnService.ACTION_STOP);
            context.startService(intent);
        }
        Prefs.get(context).edit().putBoolean(Prefs.KEY_MESH_NAT_ON, true).apply();
        Prefs.get(context).edit().putString(Prefs.KEY_MESH_LAST_GW_NAME, str3).apply();
        Intent intent2 = new Intent(context, (Class<?>) NatVpnService.class);
        intent2.setAction(NatVpnService.ACTION_START);
        intent2.putExtra(NatVpnService.EXTRA_GW_ADDR, str);
        intent2.putExtra(NatVpnService.EXTRA_GW_PORT, i);
        intent2.putExtra("mesh_gw_pub", str2);
        intent2.putExtra(NatVpnService.EXTRA_GW_NAME, str3);
        try {
            context.startForegroundService(intent2);
        } catch (Exception e) {
            Log.w(TAG, "startNat failed: " + e.getMessage());
            onNatFailed(context);
        }
    }

    public static void stopNat(Context context, boolean z) {
        if (!natOn(context) && !Prefs.get(context).getBoolean(Prefs.KEY_FILTER_PARKED, false)) {
            return;
        }
        Prefs.get(context).edit().putBoolean(Prefs.KEY_MESH_NAT_ON, false).apply();
        Intent intent = new Intent(context, (Class<?>) NatVpnService.class);
        intent.setAction(NatVpnService.ACTION_STOP);
        context.startService(intent);
        if (Prefs.get(context).getBoolean(Prefs.KEY_FILTER_PARKED, false)) {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_FILTER_PARKED, false).apply();
            if (z) {
                startFilterIfConsented(context);
            }
        }
        broadcastState(context);
    }

    public static void onNatFailed(Context context) {
        onNatFailed(context, null);
    }

    public static void onNatFailed(Context context, String str) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_MESH_NAT_ON, false).apply();
        if (Prefs.get(context).getBoolean(Prefs.KEY_FILTER_PARKED, false)) {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_FILTER_PARKED, false).apply();
            startFilterIfConsented(context);
        }
        if (str != null && serviceAlive) {
            Intent intent = new Intent(context, (Class<?>) MeshInternetService.class);
            intent.setAction(ACTION_GATEWAY_FAILED);
            intent.putExtra("mesh_gw_pub", str);
            context.startService(intent);
        }
        broadcastState(context);
    }

    public static void onNatRevoked(Context context) {
        onNatFailed(context);
    }

    public static void restoreParkedFilter(Context context) {
        if (Prefs.get(context).getBoolean(Prefs.KEY_FILTER_PARKED, false)) {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_FILTER_PARKED, false).apply();
            startFilterIfConsented(context);
        }
    }

    private static void startFilterIfConsented(Context context) {
        if (VpnRemove280.isRemoved(context)) {
            return;
        }
        if (PsiphonShare.vpnActive(context) && PsiphonShare.psiphonPackage(context) != null) {
            diag(context, "Filter restore skipped: Psiphon VPN is active and Android allows one VPN at a time — starting Control's filter would kill Psiphon.");
            return;
        }
        if (!vpnConsentGranted(context)) {
            OwnLog.log(context, "Mesh internet", "Ad filter was parked for mesh internet but VPN permission is gone — the filter stays off until you turn it on.");
            return;
        }
        Intent intent = new Intent(context, (Class<?>) DnsVpnService.class);
        intent.setAction(DnsVpnService.ACTION_START);
        try {
            context.startForegroundService(intent);
        } catch (Exception e) {
            Log.w(TAG, "filter restore failed: " + e.getMessage());
        }
    }
}
