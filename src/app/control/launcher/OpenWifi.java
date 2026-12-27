/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.Application;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ResolveInfo;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.RouteInfo;
import android.net.Uri;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSpecifier;
import android.net.wifi.WifiNetworkSuggestion;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.CharEncoding;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public final class OpenWifi {
    private static Context appCtx;
    private static volatile Network boundNetwork;
    private static volatile boolean internetConfirmed;
    private static volatile long lastControlPauseMs;
    private static volatile long lastScanRequestMs;
    private static boolean lifecycleHooked;
    private static ConnectivityManager.NetworkCallback pendingCallback;
    private static volatile boolean portalOpened;
    private static volatile boolean probing;
    private static BroadcastReceiver receiver;
    private static volatile Found strongest;
    private static volatile String state = "not scanned yet";
    private static final StringBuilder DIAG = new StringBuilder();

    public interface Outcome {
        void onResult(String str);
    }

    private OpenWifi() {
    }

    public static final class Found {
        public final int levelDbm;
        public final String ssid;

        Found(String str, int i) {
            this.ssid = str;
            this.levelDbm = i;
        }
    }

    public static Found strongest() {
        return strongest;
    }

    public static String state() {
        return state;
    }

    /* JADX WARN: Code duplicated, block: B:19:0x004d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:8:0x003d A[Catch: all -> 0x006d, TryCatch #1 {, blocks: (B:5:0x0005, B:6:0x000b, B:8:0x003d, B:9:0x0049), top: B:21:0x0005 }] */
    public static synchronized void diag(Context context, String str) {
        // M3 parity: smali guards only the prefs write; append/format
        // failures propagate (monitor catch rethrows).
        if (context != null) {
            appCtx = context.getApplicationContext();
        }
        DIAG.append(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date())).append(' ').append(str).append('\n');
        if (DIAG.length() > 6000) {
            DIAG.delete(0, DIAG.length() - CardDetails.MAX_AVATAR_BYTES);
        }
        if (appCtx != null) {
            try {
                appCtx.getSharedPreferences("openwifi", 0).edit().putString("diag", DIAG.toString()).apply();
            } catch (Throwable th) {
            }
        }
    }

    public static synchronized String diagnostics(Context context) {
        String strTrim;
        if (DIAG.length() == 0 && context != null) {
            try {
                String string = context.getSharedPreferences("openwifi", 0).getString("diag", "");
                if (string != null) {
                    DIAG.append(string);
                }
            } catch (Throwable th) {
            }
        }
        if (DIAG.length() == 0) {
            strTrim = "No open Wi-Fi connect attempt yet. Tap the OPEN sign on the tower, then read this back.";
        } else {
            strTrim = DIAG.toString().trim();
        }
        return strTrim;
    }

    private static void hookLifecycle(Context context) {
        if (lifecycleHooked) {
            return;
        }
        lifecycleHooked = true;
        try {
            ((Application) context.getApplicationContext()).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() { // from class: app.control.launcher.OpenWifi.1
                @Override // android.app.Application.ActivityLifecycleCallbacks
                public void onActivityPaused(Activity activity) {
                    OpenWifi.lastControlPauseMs = System.currentTimeMillis();
                }

                @Override // android.app.Application.ActivityLifecycleCallbacks
                public void onActivityCreated(Activity activity, Bundle bundle) {
                }

                @Override // android.app.Application.ActivityLifecycleCallbacks
                public void onActivityStarted(Activity activity) {
                }

                @Override // android.app.Application.ActivityLifecycleCallbacks
                public void onActivityResumed(Activity activity) {
                }

                @Override // android.app.Application.ActivityLifecycleCallbacks
                public void onActivityStopped(Activity activity) {
                }

                @Override // android.app.Application.ActivityLifecycleCallbacks
                public void onActivitySaveInstanceState(Activity activity, Bundle bundle) {
                }

                @Override // android.app.Application.ActivityLifecycleCallbacks
                public void onActivityDestroyed(Activity activity) {
                }
            });
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Road {
        final String helperCls;
        final String helperPkg;
        final Intent intent;
        final String name;

        Road(String str, Intent intent) {
            this.name = str;
            this.intent = intent;
            this.helperPkg = null;
            this.helperCls = null;
        }

        Road(String str, String str2, String str3) {
            this.name = str;
            this.intent = null;
            this.helperPkg = str2;
            this.helperCls = str3;
        }
    }

    private static Intent actionIntent(Context context, String str) {
        Intent intent = new Intent(str);
        if (!(context instanceof Activity)) {
            intent.addFlags(268435456);
        }
        return intent;
    }

    private static Intent componentIntent(Context context, String str, String str2) {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(str, str2));
        if (!(context instanceof Activity)) {
            intent.addFlags(268435456);
        }
        return intent;
    }

    private static String resolveName(Context context, Intent intent) {
        try {
            ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(intent, PKIFailureInfo.unsupportedVersion);
            if (resolveInfoResolveActivity != null && resolveInfoResolveActivity.activityInfo != null) {
                return resolveInfoResolveActivity.activityInfo.packageName + SharePayload.PAGE_PATH + resolveInfoResolveActivity.activityInfo.name;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static boolean componentExists(Context context, String str, String str2) {
        try {
            context.getPackageManager().getActivityInfo(new ComponentName(str, str2), PKIFailureInfo.unsupportedVersion);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    private static String topPackage(Context context) {
        try {
            UsageStatsManager usageStatsManager = (UsageStatsManager) context.getSystemService("usagestats");
            if (usageStatsManager == null) {
                return null;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            UsageEvents usageEventsQueryEvents = usageStatsManager.queryEvents(jCurrentTimeMillis - SoundExchange.ACK_WINDOW_MS, jCurrentTimeMillis);
            UsageEvents.Event event = new UsageEvents.Event();
            String packageName = null;
            while (usageEventsQueryEvents != null && usageEventsQueryEvents.hasNextEvent()) {
                usageEventsQueryEvents.getNextEvent(event);
                if (event.getEventType() == 1) {
                    packageName = event.getPackageName();
                }
            }
            return packageName;
        } catch (Throwable th) {
            return null;
        }
    }

    public static void openAndroidPanel(final Context context, final Outcome outcome) {
        final Handler handler = new Handler(Looper.getMainLooper());
        hookLifecycle(context);
        diag(context, "wifi panel chain start: " + Build.MANUFACTURER + StringUtils.SPACE + Build.MODEL + " sdk=" + Build.VERSION.SDK_INT + " ctx=" + context.getClass().getSimpleName());
        final ArrayList arrayList = new ArrayList();
        arrayList.add(new Road("Android Wi-Fi panel", actionIntent(context, "android.settings.panel.action.WIFI")));
        arrayList.add(new Road("Android internet panel", actionIntent(context, "android.settings.panel.action.INTERNET_CONNECTIVITY")));
        String[][] strArr = {new String[]{"com.android.settings", "com.android.settings.wifi.WifiSettings"}, new String[]{"com.android.settings", "com.android.settings.Settings$WifiSettingsActivity"}, new String[]{"com.samsung.android.settings", "com.samsung.android.settings.wifi.WifiSettings"}};
        for (int i = 0; i < 3; i++) {
            String[] strArr2 = strArr[i];
            if (componentExists(context, strArr2[0], strArr2[1])) {
                arrayList.add(new Road("Samsung Wi-Fi settings (" + strArr2[1] + ")", componentIntent(context, strArr2[0], strArr2[1])));
            } else {
                diag(context, "explicit absent: " + strArr2[0] + SharePayload.PAGE_PATH + strArr2[1]);
            }
        }
        arrayList.add(new Road("Wi-Fi settings", actionIntent(context, "android.settings.WIFI_SETTINGS")));
        arrayList.add(new Road("Wireless settings", actionIntent(context, "android.settings.WIRELESS_SETTINGS")));
        arrayList.add(new Road("Samsung Wi-Fi settings via helper", "com.android.settings", "com.android.settings.wifi.WifiSettings"));
        arrayList.add(new Road("Android Settings", actionIntent(context, "android.settings.SETTINGS")));
        handler.postDelayed(new Runnable() { // from class: app.control.launcher.OpenWifi$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                OpenWifi.tryRoad(context, arrayList, 0, outcome, handler);
            }
        }, 180L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void tryRoad(final Context context, final List<Road> list, final int i, final Outcome outcome, final Handler handler) {
        if (i >= list.size()) {
            diag(context, "wifi panel chain: ALL roads failed");
            outcome.onResult("No Wi-Fi screen would open — every road failed. Diagnostics: Connections > Wi-Fi.");
            return;
        }
        final Road road = list.get(i);
        final long jCurrentTimeMillis = System.currentTimeMillis();
        try {
            if (road.intent != null) {
                String strResolveName = resolveName(context, road.intent);
                int i2 = i + 1;
                diag(context, "road " + i2 + StringUtils.SPACE + road.name + " resolves=" + strResolveName);
                if (strResolveName == null && road.intent.getComponent() == null) {
                    diag(context, "road skipped: no activity resolves " + road.name);
                    tryRoad(context, list, i2, outcome, handler);
                    return;
                }
                context.startActivity(road.intent);
            } else if (!PrivilegedHelperClient.isRunning()) {
                diag(context, "road skipped: helper not running for " + road.name);
                tryRoad(context, list, i + 1, outcome, handler);
                return;
            } else {
                PrivilegedHelperClient.Result resultStartActivity = PrivilegedHelperClient.startActivity(road.helperPkg, road.helperCls);
                diag(context, "helper road result: " + String.valueOf(resultStartActivity));
                if (resultStartActivity == null || !resultStartActivity.ok) {
                    tryRoad(context, list, i + 1, outcome, handler);
                    return;
                }
            }
            handler.postDelayed(new Runnable() { // from class: app.control.launcher.OpenWifi$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    OpenWifi.lambda$tryRoad$1(jCurrentTimeMillis, context, road, outcome, list, i, handler);
                }
            }, 900L);
        } catch (Throwable th) {
            diag(context, "road " + road.name + " threw " + th.getClass().getSimpleName() + ": " + th.getMessage());
            tryRoad(context, list, i + 1, outcome, handler);
        }
    }

    static /* synthetic */ void lambda$tryRoad$1(long j, Context context, Road road, Outcome outcome, List list, int i, Handler handler) {
        boolean z = false;
        boolean z2 = lastControlPauseMs >= j;
        String str = topPackage(context);
        if (str != null && !str.equals(context.getPackageName())) {
            z = true;
        }
        diag(context, "road " + road.name + " verify: controlPaused=" + z2 + " top=" + str);
        if (!z2 && !z) {
            diag(context, "road " + road.name + " was a no-op (nothing came to front) — next road");
            tryRoad(context, list, i + 1, outcome, handler);
        } else {
            outcome.onResult("Opened: " + road.name + " — pick the network there; portal sign-in then works natively.");
        }
    }

    public static boolean locationGranted(Context context) {
        return context.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
    }

    public static void pollOnce(Context context, Runnable runnable) {
        Context applicationContext = context.getApplicationContext();
        refresh(applicationContext);
        try {
            WifiManager wifiManager = (WifiManager) applicationContext.getSystemService("wifi");
            if (wifiManager != null && wifiManager.isWifiEnabled()) {
                if (!locationGranted(applicationContext)) {
                    state = "location permission needed for Wi-Fi scan results (Android rule)";
                    return;
                }
                long jCurrentTimeMillis = System.currentTimeMillis();
                if (jCurrentTimeMillis - lastScanRequestMs < 30000) {
                    return;
                }
                lastScanRequestMs = jCurrentTimeMillis;
                ensureReceiver(applicationContext, runnable);
                if (!wifiManager.startScan()) {
                    state = "scan throttled by Android; showing last results";
                }
                return;
            }
            state = "Wi-Fi is off";
            strongest = null;
        } catch (Throwable th) {
            state = "scan unavailable: " + th.getMessage();
        }
    }

    private static void ensureReceiver(final Context context, final Runnable runnable) {
        if (receiver != null) {
            return;
        }
        receiver = new BroadcastReceiver() { // from class: app.control.launcher.OpenWifi.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                boolean booleanExtra = intent.getBooleanExtra("resultsUpdated", false);
                OpenWifi.refresh(context);
                if (!booleanExtra && OpenWifi.strongest == null) {
                    OpenWifi.state = "scan throttled by Android; no open network in last results";
                }
                if (runnable != null) {
                    new Handler(Looper.getMainLooper()).post(runnable);
                }
            }
        };
        try {
            context.registerReceiver(receiver, new IntentFilter("android.net.wifi.SCAN_RESULTS"));
        } catch (Throwable th) {
        }
    }

    public static void refresh(Context context) {
        try {
            WifiManager wifiManager = (WifiManager) context.getSystemService("wifi");
            Found found = null;
            if (wifiManager != null && wifiManager.isWifiEnabled()) {
                if (!locationGranted(context)) {
                    state = "location permission needed for Wi-Fi scan results (Android rule)";
                    return;
                }
                List<ScanResult> scanResults = wifiManager.getScanResults();
                if (scanResults != null) {
                    for (ScanResult scanResult : scanResults) {
                        if (scanResult.SSID != null && !scanResult.SSID.isEmpty()) {
                            String str = scanResult.capabilities == null ? "" : scanResult.capabilities;
                            if (!str.contains("WEP") && !str.contains("WPA") && !str.contains("SAE") && !str.contains("EAP")) {
                                if (found == null || scanResult.level > found.levelDbm) {
                                    found = new Found(scanResult.SSID, scanResult.level);
                                }
                            }
                        }
                    }
                }
                strongest = found;
                state = found == null ? "no open network nearby" : "open network nearby: " + found.ssid + " (" + found.levelDbm + " dBm)";
                return;
            }
            state = "Wi-Fi is off";
            strongest = null;
        } catch (SecurityException e) {
            state = "location permission needed for Wi-Fi scan results (Android rule)";
        } catch (Throwable th) {
            state = "scan unavailable: " + th.getMessage();
        }
    }

    public static void connect(Context context, Found found, Outcome outcome) {
        Handler handler = new Handler(Looper.getMainLooper());
        try {
            if (Build.VERSION.SDK_INT < 29) {
                outcome.onResult("Connecting needs Android 10 or newer for the consent dialog.");
                return;
            }
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (connectivityManager == null) {
                outcome.onResult("No connectivity service.");
                return;
            }
            if (pendingCallback != null) {
                try {
                    connectivityManager.unregisterNetworkCallback(pendingCallback);
                } catch (Throwable th) {
                }
                pendingCallback = null;
            }
            portalOpened = false;
            internetConfirmed = false;
            diag(context, "specifier connect start: " + found.ssid + " (" + found.levelDbm + " dBm)");
            NetworkRequest networkRequestBuild = new NetworkRequest.Builder().addTransportType(1).removeCapability(12).setNetworkSpecifier(new WifiNetworkSpecifier.Builder().setSsid(found.ssid).build()).build();
            pendingCallback = new AnonymousClass3(context, connectivityManager, handler, outcome, found);
            connectivityManager.requestNetwork(networkRequestBuild, pendingCallback, 60000);
            outcome.onResult("Android consent dialog for " + found.ssid + " — approve it to connect. Nothing connects silently.");
        } catch (Throwable th2) {
            outcome.onResult("Connect failed: " + th2.getMessage());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.OpenWifi$3, reason: invalid class name */
    static class AnonymousClass3 extends ConnectivityManager.NetworkCallback {
        final /* synthetic */ Context val$c;
        final /* synthetic */ ConnectivityManager val$cm;
        final /* synthetic */ Handler val$main;
        final /* synthetic */ Outcome val$outcome;
        final /* synthetic */ Found val$target;

        AnonymousClass3(Context context, ConnectivityManager connectivityManager, Handler handler, Outcome outcome, Found found) {
            this.val$c = context;
            this.val$cm = connectivityManager;
            this.val$main = handler;
            this.val$outcome = outcome;
            this.val$target = found;
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(Network network) {
            boolean zBindTmp; // M2: blank final assigned in try+catch is rejected; temp + final capture copy
            OpenWifi.boundNetwork = network;
            OpenWifi.diag(this.val$c, "network available: " + String.valueOf(network));
            try {
                zBindTmp = this.val$cm.bindProcessToNetwork(network);
            } catch (Throwable th) {
                zBindTmp = false;
            }
            final boolean zBindProcessToNetwork = zBindTmp;
            OpenWifi.diag(this.val$c, "bindProcessToNetwork: " + zBindProcessToNetwork);
            Handler handler = this.val$main;
            final Outcome outcome = this.val$outcome;
            final Found found = this.val$target;
            handler.post(new Runnable() { // from class: app.control.launcher.OpenWifi$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    OpenWifi.AnonymousClass3.lambda$onAvailable$0(outcome, found, zBindProcessToNetwork);
                }
            });
            OpenWifi.probePortal(this.val$c, this.val$cm, network, this.val$target, this.val$outcome, this.val$main);
        }

        static /* synthetic */ void lambda$onAvailable$0(Outcome outcome, Found found, boolean z) {
            String str;
            String str2 = found.ssid;
            if (z) {
                str = " — checking for a captive portal…";
            } else {
                str = " — could not bind to it; portal check may fail.";
            }
            outcome.onResult("Connected to " + str2 + str);
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onUnavailable() {
            Handler handler = this.val$main;
            final Outcome outcome = this.val$outcome;
            final Found found = this.val$target;
            handler.post(new Runnable() { // from class: app.control.launcher.OpenWifi$3$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    outcome.onResult("Not connected to " + found.ssid + " — consent declined, network gone, or timed out.");
                }
            });
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            if (networkCapabilities.hasCapability(17) && !OpenWifi.portalOpened && !OpenWifi.internetConfirmed) {
                OpenWifi.probePortal(this.val$c, this.val$cm, network, this.val$target, this.val$outcome, this.val$main);
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            if (network.equals(OpenWifi.boundNetwork)) {
                OpenWifi.boundNetwork = null;
                try {
                    this.val$cm.bindProcessToNetwork(null);
                } catch (Throwable th) {
                }
            }
            Handler handler = this.val$main;
            final Outcome outcome = this.val$outcome;
            final Found found = this.val$target;
            handler.post(new Runnable() { // from class: app.control.launcher.OpenWifi$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    outcome.onResult("Disconnected from " + found.ssid + ".");
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void probePortal(final Context context, final ConnectivityManager connectivityManager, final Network network, final Found found, final Outcome outcome, final Handler handler) {
        if (probing || internetConfirmed) {
            return;
        }
        probing = true;
        new Thread(new Runnable() { // from class: app.control.launcher.OpenWifi$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                OpenWifi.lambda$probePortal$5(context, connectivityManager, network, found, outcome, handler);
            }
        }, "openwifi-portal-probe").start();
    }

    static /* synthetic */ void lambda$probePortal$5(final Context context, ConnectivityManager connectivityManager, Network network, final Found found, final Outcome outcome, Handler handler) {
        final String str;
        try {
            String strWaitForLink = waitForLink(context, connectivityManager, network);
            int i = 0;
            boolean z = false;
            while (true) {
                if (i >= 6) {
                    str = null;
                    break;
                }
                if (i > 0) {
                    try {
                        Thread.sleep(2500L);
                    } catch (InterruptedException e) {
                        probing = false;
                        return;
                    }
                }
                ProbeResult probeResultProbeOnce = probeOnce(context, network, strWaitForLink);
                if (probeResultProbeOnce.internet) {
                    onInternet(context, found, outcome, handler, false);
                    probing = false;
                    return;
                } else if (probeResultProbeOnce.portalUrl != null) {
                    str = probeResultProbeOnce.portalUrl;
                    break;
                } else {
                    i++;
                    z = true;
                }
            }
            if (str == null) {
                if (z) {
                    if (network.equals(boundNetwork)) {
                        boundNetwork = null;
                        try {
                            connectivityManager.bindProcessToNetwork(null);
                        } catch (Throwable th) {
                        }
                    }
                    handler.post(new Runnable() { // from class: app.control.launcher.OpenWifi$$ExternalSyntheticLambda3
                        @Override // java.lang.Runnable
                        public final void run() {
                            outcome.onResult("Connected to " + found.ssid + " but its portal/internet is unreachable — unbound so Control keeps working. Try again closer to the access point.");
                        }
                    });
                }
                probing = false;
                return;
            }
            if (!portalOpened) {
                portalOpened = true;
                handler.post(new Runnable() { // from class: app.control.launcher.OpenWifi$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        OpenWifi.lambda$probePortal$3(outcome, found, context, str);
                    }
                });
            }
            for (int i2 = 0; i2 < 36 && !internetConfirmed; i2++) {
                try {
                    Thread.sleep(NotifyPolicy.TALKING_REFRESH_MS);
                    if (!network.equals(boundNetwork)) {
                        probing = false;
                        return;
                    } else {
                        if (probeOnce(context, network, null).internet) {
                            onInternet(context, found, outcome, handler, true);
                            probing = false;
                            return;
                        }
                    }
                } catch (InterruptedException e2) {
                    probing = false;
                    return;
                }
            }
            if (!internetConfirmed) {
                handler.post(new Runnable() { // from class: app.control.launcher.OpenWifi$$ExternalSyntheticLambda5
                    @Override // java.lang.Runnable
                    public final void run() {
                        outcome.onResult("Still no internet through " + found.ssid + " — portal sign-in not completed yet. Control stays bound to it; tap the OPEN sign to retry.");
                    }
                });
            }
            probing = false;
        } catch (Throwable th2) {
            probing = false;
            throw th2;
        }
    }

    static /* synthetic */ void lambda$probePortal$3(Outcome outcome, Found found, Context context, String str) {
        outcome.onResult("Captive portal on " + found.ssid + " — sign-in page opened in Control's browser. Sign in there; I'll confirm when the internet answers.");
        openPortalPage(context, str);
    }

    private static void onInternet(Context context, final Found found, final Outcome outcome, Handler handler, final boolean z) {
        WifiManager wifiManager;
        if (internetConfirmed) {
            return;
        }
        boolean z2 = true;
        internetConfirmed = true;
        boolean z3 = false;
        try {
            if (Build.VERSION.SDK_INT >= 29 && (wifiManager = (WifiManager) context.getSystemService("wifi")) != null) {
                if (wifiManager.addNetworkSuggestions(Collections.singletonList(new WifiNetworkSuggestion.Builder().setSsid(found.ssid).build())) != 0) {
                    z2 = false;
                }
                z3 = z2;
            }
        } catch (Throwable th) {
        }
        final boolean z3Final = z3; // M2: capture copy; z3 assigned in try above
        handler.post(new Runnable() { // from class: app.control.launcher.OpenWifi$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                OpenWifi.lambda$onInternet$6(outcome, z, found, z3Final);
            }
        });
    }

    static /* synthetic */ void lambda$onInternet$6(Outcome outcome, boolean z, Found found, boolean z2) {
        String str;
        String str2;
        if (z) {
            str = "Signed in — internet works ";
        } else {
            str = "Connected — internet works ";
        }
        String str3 = found.ssid;
        if (z2) {
            str2 = " Android can now adopt it as regular Wi-Fi.";
        } else {
            str2 = "";
        }
        outcome.onResult(str + "on " + str3 + "." + str2);
    }

    private static void openPortalPage(Context context, String str) {
        try {
            MainActivity.openBrowserUrl(str);
        } catch (Throwable th) {
        }
        try {
            if (MainActivity.liveActivity() == null) {
                Intent intent = new Intent("android.intent.action.VIEW", Uri.parse(str));
                intent.addFlags(268435456);
                context.startActivity(intent);
            }
        } catch (Throwable th2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class ProbeResult {
        boolean internet;
        String portalUrl;

        private ProbeResult() {
        }
    }

    private static String waitForLink(Context context, ConnectivityManager connectivityManager, Network network) {
        String hostAddress = null;
        for (int i = 0; i < 10; i++) {
            try {
                LinkProperties linkProperties = connectivityManager.getLinkProperties(network);
                if (linkProperties != null) {
                    StringBuilder sb = new StringBuilder("link: ");
                    Iterator<LinkAddress> it = linkProperties.getLinkAddresses().iterator();
                    while (it.hasNext()) {
                        sb.append(it.next().getAddress().getHostAddress()).append(' ');
                    }
                    sb.append("dns=").append(linkProperties.getDnsServers());
                    for (RouteInfo routeInfo : linkProperties.getRoutes()) {
                        if (routeInfo.isDefaultRoute() && routeInfo.getGateway() != null) {
                            hostAddress = routeInfo.getGateway().getHostAddress();
                        }
                    }
                    sb.append(" gateway=").append(hostAddress);
                    diag(context, sb.toString());
                    if (!linkProperties.getLinkAddresses().isEmpty() && hostAddress != null) {
                        return hostAddress;
                    }
                } else {
                    diag(context, "link: no LinkProperties yet");
                }
            } catch (Throwable th) {
                diag(context, "link check error: " + String.valueOf(th));
            }
            try {
                Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
            } catch (InterruptedException e) {
                return hostAddress;
            }
        }
        diag(context, "link: still no IP/gateway after 20s (DHCP not answering on specifier network — panel road recommended)");
        return hostAddress;
    }

    private static ProbeResult probeOnce(Context context, Network network, String str) {
        // M2: jadx mangled the per-URL try/catch/finally (disconnect) into nested
        // catch layers with register resets, leaving str3 uninitialized on some
        // roads; restored one try/catch/finally per URL. Failure diag format is
        // the one jadx kept in the innermost catch.
        ProbeResult probeResult = new ProbeResult();
        String[] strArr = {"connectivitycheck.gstatic.com", "neverssl.com"};
        for (int i = 0; i < 2; i++) {
            String str4 = strArr[i];
            try {
                InetAddress[] allByName = network.getAllByName(str4);
                diag(context, "dns " + str4 + " -> " + (allByName.length > 0 ? allByName[0].getHostAddress() : "empty"));
            } catch (Throwable th) {
                diag(context, "dns " + str4 + " FAILED: " + th.getClass().getSimpleName() + StringUtils.SPACE + th.getMessage());
            }
        }
        ArrayList<String> arrayList = new ArrayList();
        arrayList.add("http://connectivitycheck.gstatic.com/generate_204");
        arrayList.add("http://clients3.google.com/generate_204");
        arrayList.add("http://captive.apple.com/hotspot-detect.html");
        String str5 = "http://neverssl.com/";
        arrayList.add("http://neverssl.com/");
        arrayList.add("http://example.com/");
        if (str != null) {
            arrayList.add("http://" + str + SharePayload.PAGE_PATH);
        }
        for (String str6 : arrayList) {
            HttpURLConnection httpURLConnection = null;
            try {
                httpURLConnection = (HttpURLConnection) network.openConnection(new URL(str6));
                httpURLConnection.setInstanceFollowRedirects(false);
                httpURLConnection.setConnectTimeout(5000);
                httpURLConnection.setReadTimeout(5000);
                httpURLConnection.setUseCaches(false);
                httpURLConnection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) ControlLauncher");
                int responseCode = httpURLConnection.getResponseCode();
                String headerField = httpURLConnection.getHeaderField("Location");
                String str3 = headerField != null ? " Location: " + headerField : "";
                diag(context, "probe " + str6 + " -> " + responseCode + str3);
                if (responseCode == 204) {
                    probeResult.internet = true;
                    return probeResult;
                }
                if (responseCode >= 300 && responseCode < 400) {
                    probeResult.portalUrl = (headerField == null || headerField.isEmpty()) ? str5 : new URL(new URL(str6), headerField).toString();
                    return probeResult;
                }
                if (responseCode == 200) {
                    String snippet = readSnippet(httpURLConnection);
                    String strMetaRefresh = metaRefresh(snippet);
                    diag(context, "probe body snippet: " + snippet.substring(0, Math.min(160, snippet.length())).replace('\n', ' '));
                    if (str6.contains("generate_204") || str6.contains("hotspot-detect") || strMetaRefresh != null) {
                        probeResult.portalUrl = strMetaRefresh != null ? new URL(new URL(str6), strMetaRefresh).toString() : str6;
                        return probeResult;
                    }
                }
            } catch (Throwable th) {
                diag(context, "probe " + str6 + " FAILED: " + th.getClass().getSimpleName() + StringUtils.SPACE + th.getMessage());
            } finally {
                if (httpURLConnection != null) {
                    httpURLConnection.disconnect();
                }
            }
        }
        if (str != null) {
            diag(context, "all probes failed; gateway guess http://" + str + SharePayload.PAGE_PATH);
            probeResult.portalUrl = "http://" + str + SharePayload.PAGE_PATH;
        }
        return probeResult;
    }
    private static String readSnippet(HttpURLConnection httpURLConnection) {
        try {
            InputStream inputStream = httpURLConnection.getInputStream();
            byte[] bArr = new byte[4096];
            int i = inputStream.read(bArr);
            inputStream.close();
            return i > 0 ? new String(bArr, 0, i, CharEncoding.UTF_8) : "";
        } catch (Throwable th) {
            return "";
        }
    }

    private static String metaRefresh(String str) {
        if (str == null) {
            return null;
        }
        Matcher matcher = Pattern.compile("(?i)http-equiv=[\"']?refresh[^>]*url=([^\"'> ]+)").matcher(str);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}
