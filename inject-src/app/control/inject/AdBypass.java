package app.control.inject;

import android.app.Activity;
import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ad bypass inside a debuggable repack (3.270, Tim: debugger
 * "finds ad calls and bypasses ads").
 *
 * ads_scan reports what is in the running app: ad SDK classes
 * present, ad components in the manifest, ad views currently on
 * screen. ads_bypass turns the bypass on and persists it (the
 * AdBypassProvider re-arms it on every app start):
 *  - ad views are hidden (GONE) wherever they appear, rescanned
 *    on a short timer and on every activity resume;
 *  - ad activities (interstitial/rewarded screens) are finished
 *    as soon as they come to the front;
 *  - known ad SDK components are disabled through
 *    PackageManager so their services/receivers/providers never
 *    start. ads_off restores them and stops the rescans.
 *
 * Ceilings: this cannot stop an app's own code from asking for
 * an ad, and a rewarded ad that is finished may not grant the
 * reward; network-level blocking is Control's VPN/blocklist.
 * Hiding is by class-name match, so fully obfuscated ad views
 * with no SDK class names can slip through.
 */
public final class AdBypass {

    private static final String TAG = "ControlInject";
    private static final String PREFS = "control_ad_bypass";
    private static final String KEY_ON = "on";
    private static final String KEY_DISABLED = "disabled";

    private static final String[] SDK_PACKAGES = {
        "com.google.android.gms.ads", "com.google.ads",
        "com.facebook.ads", "com.applovin", "com.unity3d.ads",
        "com.unity3d.services.ads", "com.ironsource",
        "com.vungle", "com.chartboost", "com.inmobi",
        "com.mopub", "com.startapp", "com.adcolony",
        "com.tapjoy", "com.mintegral", "com.bytedance.sdk",
        "com.pangle", "com.amazon.device.ads", "com.smaato",
        "com.fyber", "com.digitalturbine", "com.pubmatic",
        "com.criteo", "com.yandex.mobile.ads", "com.my.target",
        "com.huawei.hms.ads", "org.prebid",
    };

    private static boolean armed;
    private static Application
            .ActivityLifecycleCallbacks callbacks286;
    private static Handler handler;
    private static final List<Activity> activities =
            new ArrayList<>();
    private static int hiddenTotal;
    private static int finishedTotal;

    private AdBypass() {}

    static boolean isAdClass(String name) {
        if (name == null) return false;
        String v = name.toLowerCase(Locale.US);
        for (String sdk : SDK_PACKAGES)
            if (v.startsWith(sdk)) return true;
        String simple = v.substring(v.lastIndexOf('.') + 1);
        return simple.equals("adview")
                || simple.equals("interstitialad")
                || simple.equals("rewardedad")
                || simple.equals("bannerad")
                || simple.equals("nativead")
                || simple.equals("appopenad")
                || (simple.endsWith("adview") && v.contains("ad"));
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** 3.272: ON by default on first launch of the
     *  debuggable copy; only explicit ads_off (stored
     *  false) turns it off. Previously default-off meant
     *  nothing disabled until a broadcast arrived -- and
     *  the same-package copy cannot even install over the
     *  original (different signer), so that broadcast went
     *  to the original app, which has no receiver. */
    public static boolean enabled(Context ctx) {
        SharedPreferences p = prefs(ctx);
        if (!p.contains(KEY_ON)) return true;
        return p.getBoolean(KEY_ON, true);
    }

    /** Called by the provider on app start + by ads_bypass. */
    public static synchronized String arm(Context ctx) {
        Context app = ctx.getApplicationContext();
        if (armed) return status(app);
        armed = true;
        if (app instanceof Application
                && callbacks286 == null) {
            callbacks286 =
                    new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityCreated(
                        Activity a, Bundle b) { track(a); }
                @Override public void onActivityStarted(Activity a) {
                    track(a);
                }
                @Override public void onActivityResumed(Activity a) {
                    track(a);
                    sweep();
                }
                @Override public void onActivityPaused(Activity a) {}
                @Override public void onActivityStopped(Activity a) {}
                @Override public void onActivitySaveInstanceState(
                        Activity a, Bundle b) {}
                @Override public void onActivityDestroyed(Activity a) {
                    synchronized (activities) { activities.remove(a); }
                }
            };
            ((Application) app)
                    .registerActivityLifecycleCallbacks(
                            callbacks286);
        }
        harvestExistingActivities();
        handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!armed) return;
                sweep();
                handler.postDelayed(this, 700);
            }
        }, 300);
        return status(app);
    }

    private static void track(Activity a) {
        synchronized (activities) {
            if (!activities.contains(a)) activities.add(a);
        }
    }

    /** 3.272: activities already resumed before arm()
     *  (bypass pressed while the app is open) never fire
     *  lifecycle callbacks, so the tracked list was empty
     *  and sweep hid nothing. Harvest them reflectively. */
    private static void harvestExistingActivities() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object thread = at.getMethod("currentActivityThread")
                    .invoke(null);
            if (thread == null) return;
            java.lang.reflect.Field f =
                    at.getDeclaredField("mActivities");
            f.setAccessible(true);
            Object map = f.get(thread);
            if (!(map instanceof java.util.Map)) return;
            for (Object rec :
                    ((java.util.Map<?, ?>) map).values()) {
                if (rec == null) continue;
                try {
                    java.lang.reflect.Field af = rec.getClass()
                            .getDeclaredField("activity");
                    af.setAccessible(true);
                    Object a = af.get(rec);
                    if (a instanceof Activity) track((Activity) a);
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void sweep() {
        // 3.286: ads_off must actually stop the
        // sweep -- lifecycle resumes kept
        // finishing ad activities / hiding views
        // after disable because sweep never
        // checked armed.
        if (!armed) return;
        // 3.272: view work must run on the main thread;
        // ads_bypass arrives on the receiver worker thread
        // and off-thread setVisibility silently failed.
        if (Looper.myLooper() != Looper.getMainLooper()) {
            new Handler(Looper.getMainLooper()).post(
                    new Runnable() {
                        @Override public void run() { sweep(); }
                    });
            return;
        }
        harvestExistingActivities();
        List<Activity> copy;
        synchronized (activities) { copy = new ArrayList<>(activities); }
        for (Activity a : copy) {
            try {
                if (isAdClass(a.getClass().getName())
                        && !a.isTaskRoot()) {
                    // 3.277: never finish the task-root
                    // (main) activity -- that reads as
                    // "converted app will not open".
                    a.finish();
                    finishedTotal++;
                    continue;
                }
                View decor = a.getWindow() == null ? null
                        : a.getWindow().getDecorView();
                if (decor != null) hiddenTotal += hide(decor);
            } catch (Throwable ignored) {
            }
        }
    }

    private static int hide(View view) {
        int hidden = 0;
        if (isAdClass(view.getClass().getName())
                && view.getVisibility() != View.GONE) {
            view.setVisibility(View.GONE);
            hidden++;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                hidden += hide(group.getChildAt(i));
        }
        return hidden;
    }

    /** Ad components declared in the manifest. */
    static List<String> adComponents(Context ctx) {
        List<String> out = new ArrayList<>();
        try {
            PackageInfo info = ctx.getPackageManager().getPackageInfo(
                    ctx.getPackageName(),
                    PackageManager.GET_ACTIVITIES
                            | PackageManager
                                    .MATCH_DISABLED_COMPONENTS
                            | PackageManager.GET_SERVICES
                            | PackageManager.GET_RECEIVERS
                            | PackageManager.GET_PROVIDERS
                            | PackageManager.GET_META_DATA);
            String launcher286 = null;
            try {
                android.content.Intent li = ctx
                        .getPackageManager()
                        .getLaunchIntentForPackage(
                                ctx.getPackageName());
                if (li != null && li.getComponent()
                        != null) {
                    launcher286 = li.getComponent()
                            .getClassName();
                }
            } catch (Throwable ignored) {
            }
            if (info.activities != null)
                for (ActivityInfo a : info.activities)
                    // 3.286: never the launcher
                    // activity or an activity-alias
                    // (targetActivity set) -- entry
                    // point must survive.
                    if (isAdClass(a.name)
                            && a.targetActivity == null
                            && !a.name.equals(
                                    launcher286))
                        out.add("activity " + a.name);
            if (info.services != null)
                for (ServiceInfo s : info.services)
                    if (isAdClass(s.name)) out.add("service " + s.name);
            if (info.receivers != null)
                for (ActivityInfo r : info.receivers)
                    if (isAdClass(r.name)) out.add("receiver " + r.name);
            if (info.providers != null)
                for (ProviderInfo p : info.providers)
                    if (isAdClass(p.name)) out.add("provider " + p.name);
            if (info.applicationInfo != null
                    && info.applicationInfo.metaData != null) {
                for (String key :
                        info.applicationInfo.metaData.keySet()) {
                    String v = key.toLowerCase(Locale.US);
                    if (v.contains("gms.ads") || v.contains("admob")
                            || v.contains("applovin")
                            || v.contains("unityads")
                            || v.contains("ironsource")
                            || v.contains("chartboost")
                            || v.contains("facebook.ads"))
                        out.add("meta-data " + key);
                }
            }
        } catch (Throwable t) {
            out.add("(manifest scan failed: " + t + ")");
        }
        return out;
    }

    public static String scan(Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("debug-badge-reset-3.277 scan of ")
                .append(ctx.getPackageName()).append('\n');
        sb.append("bypass on=").append(enabled(ctx))
                .append(" armed=").append(armed)
                .append(" hiddenViews=").append(hiddenTotal)
                .append(" finishedAdScreens=").append(finishedTotal)
                .append('\n');
        String[] probes = {
            "com.google.android.gms.ads.MobileAds",
            "com.google.android.gms.ads.AdView",
            "com.facebook.ads.AdView",
            "com.applovin.sdk.AppLovinSdk",
            "com.unity3d.ads.UnityAds",
            "com.ironsource.mediationsdk.IronSource",
            "com.vungle.warren.Vungle",
            "com.chartboost.sdk.Chartboost",
            "com.inmobi.sdk.InMobiSdk",
            "com.startapp.sdk.adsbase.StartAppAd",
            "com.adcolony.sdk.AdColony",
            "com.tapjoy.Tapjoy",
            "com.mintegral.msdk.MintegralSDK",
            "com.bytedance.sdk.openadsdk.TTAdSdk",
            "com.amazon.device.ads.AdRegistration",
        };
        for (String probe : probes) {
            try {
                Class.forName(probe, false, ctx.getClassLoader());
                sb.append("ad-sdk present: ").append(probe).append('\n');
            } catch (Throwable ignored) {
            }
        }
        for (String row : adComponents(ctx))
            sb.append("ad-component ").append(row).append('\n');
        synchronized (activities) {
            for (Activity a : activities) {
                try {
                    View decor = a.getWindow() == null ? null
                            : a.getWindow().getDecorView();
                    if (decor != null)
                        sb.append("on screen ")
                                .append(a.getClass().getName())
                                .append(": ").append(countAdViews(decor))
                                .append(" ad view(s)\n");
                } catch (Throwable ignored) {
                }
            }
        }
        sb.append("Run ads_bypass to hide ad views, finish ad "
                + "screens and disable ad components; ads_off "
                + "restores.");
        return sb.toString();
    }

    private static int countAdViews(View view) {
        int n = isAdClass(view.getClass().getName()) ? 1 : 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                n += countAdViews(group.getChildAt(i));
        }
        return n;
    }

    public static synchronized String enable(Context ctx) {
        prefs(ctx).edit().putBoolean(KEY_ON, true).apply();
        // 3.286: union with the previously
        // disabled list -- a second ads_bypass
        // overwrote KEY_DISABLED with only what
        // the second scan could still see, so
        // ads_off restored nothing.
        List<String> disabled = new ArrayList<>();
        String prev286 = prefs(ctx)
                .getString(KEY_DISABLED, "");
        if (prev286 != null && prev286.length() > 0) {
            for (String cls : prev286.split("\n")) {
                if (!cls.isEmpty()
                        && !disabled.contains(cls)) {
                    if (!disabled.contains(cls)) {
                    disabled.add(cls);
                }
                }
            }
        }
        for (String row : adComponents(ctx)) {
            int space = row.indexOf(' ');
            if (space < 0 || row.startsWith("meta-data")
                    || row.startsWith("provider ")) continue;
            // 3.277: providers are init hooks; disabling
            // them crashes converted apps on launch.
            String cls = row.substring(space + 1);
            try {
                ctx.getPackageManager().setComponentEnabledSetting(
                        new ComponentName(ctx.getPackageName(), cls),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP);
                disabled.add(cls);
            } catch (Throwable t) {
                Log.w(TAG, "ad component disable failed " + cls, t);
            }
        }
        StringBuilder joined = new StringBuilder();
        for (String cls : disabled) {
            if (joined.length() > 0) joined.append('\n');
            joined.append(cls);
        }
        prefs(ctx).edit().putString(KEY_DISABLED, joined.toString())
                .apply();
        arm(ctx);
        sweep();
        return "ads bypass ON (debug-badge-reset-3.277): "
                + disabled.size()
                + " ad component(s) disabled, ad views hidden as "
                + "they appear, ad screens finished. Persists "
                + "across restarts (provider re-arms). "
                + status(ctx);
    }

    public static synchronized String disable(Context ctx) {
        prefs(ctx).edit().putBoolean(KEY_ON, false).apply();
        armed = false;
        if (handler != null) handler.removeCallbacksAndMessages(null);
        // 3.286: unregister lifecycle callbacks
        // (re-arm registered a second set) and
        // drop tracked activities.
        try {
            Context app = ctx.getApplicationContext();
            if (callbacks286 != null
                    && app instanceof Application) {
                ((Application) app)
                        .unregisterActivityLifecycleCallbacks(
                                callbacks286);
            }
        } catch (Throwable ignored) {
        }
        callbacks286 = null;
        synchronized (activities) {
            activities.clear();
        }
        String saved = prefs(ctx).getString(KEY_DISABLED, "");
        int restored = 0;
        if (saved != null && saved.length() > 0) {
            for (String cls : saved.split("\n")) {
                try {
                    ctx.getPackageManager().setComponentEnabledSetting(
                            new ComponentName(ctx.getPackageName(), cls),
                            PackageManager
                                    .COMPONENT_ENABLED_STATE_DEFAULT,
                            PackageManager.DONT_KILL_APP);
                    restored++;
                } catch (Throwable ignored) {
                }
            }
        }
        prefs(ctx).edit().remove(KEY_DISABLED).apply();
        return "ads bypass OFF: " + restored
                + " component(s) restored, rescans stopped. "
                + "Already-hidden views stay hidden until the "
                + "screen redraws.";
    }

    public static String status(Context ctx) {
        return "on=" + enabled(ctx) + " armed=" + armed
                + " hiddenViews=" + hiddenTotal
                + " finishedAdScreens=" + finishedTotal;
    }
}
