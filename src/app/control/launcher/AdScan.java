/* M1 provenance: exact-patch-java. Verbatim from patches/src/AdScan.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Locale;

/**
 * Ad-call finder (3.270, Tim: "add a feature to the debugger
 * that finds ad calls and bypasses ads").
 *
 * Pure classifiers over dex strings, class names, method names
 * and manifest components: known ad networks/SDKs, ad unit ids,
 * ad hosts, load/show entry points. Matches are leads, not proof
 * of a live call; obfuscated/encrypted strings and runtime-built
 * URLs are invisible statically. The bypass half lives in the
 * injected receiver (ads_bypass: hide ad views, finish ad
 * activities, disable ad components) and, staged per app, in
 * InjectedBridge (disable ad components in the repack manifest).
 */
public final class AdScan {

    public static final String MARKER = "ad-bypass-3.270";
    public static final String MARKER272 = "ad-bypass-fix-3.272";

    /** 3.272: bypass ON by default in a debuggable copy;
     *  only an explicit ads_off (stored false) turns it off.
     *  Null = never set (fresh install) -> on. */
    public static boolean bypassOnByDefault(Boolean stored) {
        return stored == null || stored.booleanValue();
    }

    /** 3.272: same-package debuggable copy cannot install
     *  over the original (different signer); the .clone copy
     *  installs alongside, so target it when present. */
    public static String targetPackage(String pkg,
                                       boolean cloneInstalled) {
        if (pkg == null) return "";
        return cloneInstalled && !pkg.endsWith(".clone")
                ? pkg + ".clone" : pkg;
    }

    private AdScan() {}

    /** Known ad SDK package fragments (lowercase). */
    static final String[] SDK_PACKAGES = {
        "com.google.android.gms.ads", "com.google.ads",
        "com.facebook.ads", "com.applovin", "com.unity3d.ads",
        "com.unity3d.services.ads", "com.ironsource",
        "com.vungle", "com.chartboost", "com.inmobi",
        "com.mopub", "com.startapp", "com.adcolony",
        "com.tapjoy", "com.mintegral", "com.bytedance.sdk",
        "com.pangle", "com.amazon.device.ads",
        "com.smaato", "com.fyber", "com.digitalturbine",
        "com.pubmatic", "com.criteo", "com.yandex.mobile.ads",
        "com.my.target", "com.huawei.hms.ads",
        "com.samsung.android.game.gos",
        "org.prebid", "com.google.android.gms.ads.identifier",
    };

    /** Known ad-serving host fragments (lowercase). */
    static final String[] AD_HOSTS = {
        "doubleclick.net", "googlesyndication.com",
        "googleadservices.com", "googletagservices.com",
        "adservice.google.", "pagead2.googlesyndication",
        "ads.facebook.com", "an.facebook.com",
        "applovin.com", "unityads.unity3d.com",
        "ironsrc.com", "vungle.com", "chartboost.com",
        "inmobi.com", "mopub.com", "startappservice.com",
        "adcolony.com", "tapjoy.com", "mintegral.com",
        "pangleglobal.com", "amazon-adsystem.com",
        "smaato.net", "fyber.com", "pubmatic.com",
        "criteo.com", "yandex.net/ads", "my.com/ads",
        "adsafeprotected.com", "moatads.com",
        "scorecardresearch.com", "adsrvr.org",
        "smartadserver.com", "adnxs.com", "rubiconproject.com",
        "openx.net", "casalemedia.com", "indexww.com",
        "33across.com", "sharethrough.com", "teads.tv",
        "outbrain.com", "taboola.com", "revcontent.com",
    };

    private static String low(String s) {
        return s == null ? "" : s.toLowerCase(Locale.US);
    }

    /** Ad network name for a class/string/host, or null. */
    public static String networkOf(String value) {
        String v = low(value);
        if (v.length() == 0) return null;
        if (v.contains("gms.ads") || v.contains("admob")
                || v.contains("doubleclick")
                || v.contains("googlesyndication")
                || v.contains("ca-app-pub-")) return "AdMob/Google";
        if (v.contains("facebook.ads") || v.contains("an.facebook")
                || v.contains("ads.facebook")) return "Meta Audience";
        if (v.contains("applovin")) return "AppLovin";
        if (v.contains("unity3d.ads") || v.contains("unityads"))
            return "Unity Ads";
        if (v.contains("ironsource") || v.contains("ironsrc"))
            return "ironSource";
        if (v.contains("vungle")) return "Vungle/Liftoff";
        if (v.contains("chartboost")) return "Chartboost";
        if (v.contains("inmobi")) return "InMobi";
        if (v.contains("mopub")) return "MoPub";
        if (v.contains("startapp")) return "StartApp";
        if (v.contains("adcolony")) return "AdColony";
        if (v.contains("tapjoy")) return "Tapjoy";
        if (v.contains("mintegral")) return "Mintegral";
        if (v.contains("pangle") || v.contains("bytedance"))
            return "Pangle";
        if (v.contains("amazon") && v.contains("ads"))
            return "Amazon Ads";
        if (v.contains("smaato")) return "Smaato";
        if (v.contains("fyber") || v.contains("digitalturbine"))
            return "Fyber/DT";
        if (v.contains("pubmatic")) return "PubMatic";
        if (v.contains("criteo")) return "Criteo";
        if (v.contains("yandex") && v.contains("ads"))
            return "Yandex Ads";
        if (v.contains("prebid")) return "Prebid";
        return null;
    }

    public static boolean isAdClass(String name) {
        String v = low(name);
        if (v.length() == 0) return false;
        for (String sdk : SDK_PACKAGES)
            if (v.startsWith(sdk) || v.contains("." + sdk)) return true;
        String simple = v.substring(v.lastIndexOf('.') + 1);
        return simple.equals("adview") || simple.equals("adloader")
                || simple.equals("interstitialad")
                || simple.equals("rewarded ad".replace(" ", ""))
                || simple.equals("rewardedad")
                || simple.equals("bannerad") || simple.equals("nativead")
                || simple.equals("appopenad")
                || simple.endsWith("adview") && v.contains("ad")
                || simple.contains("interstitial")
                        && v.contains("ad");
    }

    public static boolean isAdString(String s) {
        if (s == null) return false;
        String v = low(s.trim());
        if (v.length() < 4) return false;
        if (v.contains("ca-app-pub-")) return true;
        for (String host : AD_HOSTS)
            if (v.contains(host)) return true;
        if (networkOf(v) != null
                && (v.contains("://") || v.contains("ads")
                        || v.contains("adunit") || v.contains("ad_unit")))
            return true;
        return v.contains("ad_unit_id") || v.contains("adunitid")
                || v.contains("banner_ad") || v.contains("interstitial_ad")
                || v.contains("rewarded_ad") || v.contains("native_ad")
                || v.contains("app_open_ad");
    }

    /** Load/show entry points, only counted inside ad-ish classes
     *  or with ad in the name (avoid every show() in the app). */
    public static boolean isAdMethod(String className, String method) {
        if (method == null) return false;
        String m = low(method);
        boolean adClass = isAdClass(className);
        if (m.contains("loadad") || m.contains("showad")
                || m.contains("loadinterstitial")
                || m.contains("showinterstitial")
                || m.contains("loadrewarded") || m.contains("showrewarded")
                || m.contains("loadbanner") || m.contains("requestad")
                || m.contains("fetchad")) return true;
        if (!adClass) return false;
        return m.equals("load") || m.equals("show")
                || m.equals("loadad") || m.startsWith("load")
                || m.startsWith("show") || m.equals("initialize")
                || m.equals("onadloaded") || m.equals("onadfailedtoload")
                || m.equals("onadopened") || m.equals("onadclosed");
    }

    /** Manifest component that belongs to an ad SDK. */
    public static boolean isAdComponent(String className) {
        return isAdClass(className) || networkOf(className) != null
                && low(className).contains("ad");
    }

    /** Manifest meta-data key carrying an ad app/unit id. */
    public static boolean isAdMetaData(String name) {
        String v = low(name);
        return v.contains("gms.ads.application_id")
                || v.contains("admob") || v.contains("applovin")
                || v.contains("unityads") || v.contains("ironsource")
                || v.contains("chartboost") || v.contains("vungle")
                || v.contains("inmobi") || v.contains("startapp")
                || v.contains("adcolony") || v.contains("tapjoy")
                || v.contains("mintegral") || v.contains("pangle")
                || v.contains("facebook.ads") || v.contains("ad_unit")
                || v.contains("adunit");
    }

    /** What the bypass does with a found row, for the UI. */
    public static String bypassAction(String row) {
        String v = low(row);
        if (v.startsWith("ad-component"))
            return "disable component";
        if (v.startsWith("ad-class") || v.startsWith("ad-method"))
            return "hide views + finish ad screens";
        if (v.startsWith("ad-host") || v.startsWith("ad-string"))
            return "block host in Control VPN / hide views";
        if (v.startsWith("ad-meta")) return "leave id, disable SDK";
        return "hide views";
    }
}
