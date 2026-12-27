/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import android.view.WindowInsets;
import android.view.WindowManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public final class InstalledApps {
    public static final String EXTRA_EMBED_BOUNDS = "control.settings_embed_bounds";
    public static final String EXTRA_SETTINGS_EMBED = "control.settings_embed";
    private static final int MAX_ICONS = 128;
    private static final Map<String, Drawable> ICONS = new LinkedHashMap<String, Drawable>(64, 0.75f, true) { // from class: app.control.launcher.InstalledApps.1
        @Override // java.util.LinkedHashMap
        protected boolean removeEldestEntry(Map.Entry<String, Drawable> entry) {
            return size() > 128;
        }
    };
    private static final Map<String, Long> ICON_STAMPS = new HashMap();
    private static final AtomicBoolean PRELOADING = new AtomicBoolean();

    public static final class Entry {
        public final String label;
        public final String pkg;

        Entry(String str, String str2) {
            this.pkg = str;
            this.label = str2;
        }
    }

    private InstalledApps() {
    }

    public static List<Entry> all(Context context) {
        return AppListStore.cached(context);
    }

    public static String label(Context context, String str) {
        try {
            PackageManager packageManager = context.getPackageManager();
            CharSequence applicationLabel = packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0));
            return applicationLabel != null ? applicationLabel.toString() : str;
        } catch (Exception e) {
            return str;
        }
    }

    public static Entry one(Context context, String str) {
        PackageManager packageManager = context.getPackageManager();
        try {
            CharSequence applicationLabel = packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0));
            return new Entry(str, applicationLabel != null ? applicationLabel.toString() : str);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    public static Drawable iconFor(Context context, String str) {
        Drawable defaultActivityIcon;
        Long l;
        Drawable drawableIconForId = Surfaces289.iconForId(context, str);
        if (drawableIconForId != null) {
            return drawableIconForId;
        }
        synchronized (ICONS) {
            defaultActivityIcon = ICONS.get(str);
        }
        long jPackageStamp = packageStamp(context, str);
        Drawable applicationIcon = null;
        if (defaultActivityIcon != null) {
            synchronized (ICONS) {
                l = ICON_STAMPS.get(str);
            }
            if (l == null || l.longValue() != jPackageStamp) {
                evictIcon(str);
                defaultActivityIcon = null;
            }
        }
        if (defaultActivityIcon == null) {
            try {
                applicationIcon = context.getPackageManager().getApplicationIcon(str);
            } catch (Exception e) {
            }
            if (applicationIcon != null) {
                defaultActivityIcon = applicationIcon;
            } else {
                defaultActivityIcon = context.getPackageManager().getDefaultActivityIcon();
            }
            synchronized (ICONS) {
                ICONS.put(str, defaultActivityIcon);
                ICON_STAMPS.put(str, Long.valueOf(jPackageStamp));
            }
        }
        Drawable.ConstantState constantState = defaultActivityIcon.getConstantState();
        if (constantState != null) {
            defaultActivityIcon = constantState.newDrawable();
        }
        return IconPacks.wrapAppIcon(context, defaultActivityIcon, str);
    }

    private static long packageStamp(Context context, String str) {
        try {
            return context.getPackageManager().getPackageInfo(str, 0).lastUpdateTime;
        } catch (Exception e) {
            return -1L;
        }
    }

    public static void refreshIcons(Context context) {
        ArrayList<String> arrayList;
        Long l;
        synchronized (ICONS) {
            arrayList = new ArrayList(ICONS.keySet());
        }
        for (String str : arrayList) {
            long jPackageStamp = packageStamp(context, str);
            synchronized (ICONS) {
                l = ICON_STAMPS.get(str);
            }
            if (jPackageStamp < 0 || l == null || l.longValue() != jPackageStamp) {
                evictIcon(str);
            }
        }
    }

    public static void preload(Context context) {
        if (PRELOADING.compareAndSet(false, true)) {
            final Context applicationContext = context.getApplicationContext();
            new Thread(new Runnable() { // from class: app.control.launcher.InstalledApps$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    InstalledApps.lambda$preload$0(applicationContext);
                }
            }, "app-preload").start();
        }
    }

    static /* synthetic */ void lambda$preload$0(Context context) {
        try {
            Iterator<Entry> it = all(context).iterator();
            while (it.hasNext()) {
                iconFor(context, it.next().pkg);
            }
        } catch (Exception e) {
        }
    }

    public static void evictIcon(String str) {
        if (str == null) {
            return;
        }
        synchronized (ICONS) {
            ICONS.remove(str);
            ICON_STAMPS.remove(str);
        }
    }

    public static Rect settingsSubmenuRect(Context context) {
        int i = context.getResources().getDisplayMetrics().widthPixels;
        int i2 = context.getResources().getDisplayMetrics().heightPixels;
        return new Rect(0, windowTop(context), Math.max(1, i - Ui.dp(context, 118.0f)), windowBottom(context, i2));
    }

    public static Bundle settingsSubmenuOptions(Context context) {
        return freeformOptions(settingsSubmenuRect(context));
    }

    public static Bundle embedOptions(Rect rect) {
        return freeformOptions(rect);
    }

    public static Bundle popupOptions(Context context) {
        return freeformOptions(new Rect(0, 0, context.getResources().getDisplayMetrics().widthPixels, context.getResources().getDisplayMetrics().heightPixels));
    }

    public static Bundle developerOptionsPopupOptions(Context context) {
        int i = context.getResources().getDisplayMetrics().widthPixels;
        int i2 = context.getResources().getDisplayMetrics().heightPixels;
        int iMax = Math.max(1, Math.round(i2 * 0.2f));
        int iMax2 = Math.max(0, windowBottom(context, i2) - iMax);
        return freeformOptions(new Rect(0, iMax2, i, iMax + iMax2));
    }

    private static Bundle freeformOptions(Rect rect) {
        ActivityOptions activityOptionsMakeBasic = ActivityOptions.makeBasic();
        activityOptionsMakeBasic.setLaunchBounds(rect);
        try {
            activityOptionsMakeBasic.getClass().getMethod("setLaunchWindowingMode", Integer.TYPE).invoke(activityOptionsMakeBasic, 5);
        } catch (Exception e) {
        }
        return activityOptionsMakeBasic.toBundle();
    }

    public static Bundle floatingWindowOptions(Context context) {
        return freeformOptions(new Rect(0, 0, context.getResources().getDisplayMetrics().widthPixels, context.getResources().getDisplayMetrics().heightPixels));
    }

    private static int windowBottom(Context context, int i) {
        WindowManager windowManager;
        int iHeight;
        int iNavigationBarHeight = navigationBarHeight(context);
        try {
            if (Build.VERSION.SDK_INT >= 30 && (windowManager = (WindowManager) context.getSystemService("window")) != null && (iHeight = windowManager.getMaximumWindowMetrics().getBounds().height()) > 0) {
                i = iHeight;
            }
        } catch (Exception e) {
        }
        int i2 = i - iNavigationBarHeight;
        return i2 > 0 ? i2 : i;
    }

    private static int windowTop(Context context) {
        return statusBarHeight(context);
    }

    static int statusBarHeight(Context context) {
        WindowManager windowManager;
        try {
            if (Build.VERSION.SDK_INT >= 30 && (windowManager = (WindowManager) context.getSystemService("window")) != null) {
                WindowInsets windowInsets = windowManager.getCurrentWindowMetrics().getWindowInsets();
                int i = windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top;
                if (i > 0) {
                    return i;
                }
                int i2 = windowInsets.getInsets(WindowInsets.Type.systemBars()).top;
                if (i2 > 0) {
                    return i2;
                }
            }
        } catch (Exception e) {
        }
        try {
            int identifier = context.getResources().getIdentifier("status_bar_height", "dimen", "android");
            if (identifier > 0) {
                return context.getResources().getDimensionPixelSize(identifier);
            }
            return 0;
        } catch (Exception e2) {
            return 0;
        }
    }

    static int navigationBarHeight(Context context) {
        WindowManager windowManager;
        try {
            if (Build.VERSION.SDK_INT >= 30 && (windowManager = (WindowManager) context.getSystemService("window")) != null) {
                WindowInsets windowInsets = windowManager.getCurrentWindowMetrics().getWindowInsets();
                int i = windowInsets.getInsets(WindowInsets.Type.systemBars()).bottom;
                if (i > 0) {
                    return i;
                }
                int i2 = windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()).bottom;
                if (i2 > 0) {
                    return i2;
                }
            }
        } catch (Exception e) {
        }
        try {
            int identifier = context.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
            if (identifier > 0) {
                return context.getResources().getDimensionPixelSize(identifier);
            }
            return 0;
        } catch (Exception e2) {
            return 0;
        }
    }

    public static void startFloatingWindow(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        intent.addFlags(268566528);
        try {
            context.startActivity(intent, floatingWindowOptions(context));
        } catch (Exception e) {
            try {
                context.startActivity(intent);
            } catch (Exception e2) {
            }
        }
    }

    public static Bundle threadPopupOptions(Context context) {
        int i = context.getResources().getDisplayMetrics().widthPixels;
        int i2 = context.getResources().getDisplayMetrics().heightPixels;
        int iRound = Math.round(i * 0.04f);
        float f = i2;
        int iRound2 = Math.round(0.07f * f);
        int iWindowBottom = windowBottom(context, i2) - Math.round(f * 0.03f);
        if (iWindowBottom <= iRound2) {
            iWindowBottom = windowBottom(context, i2);
        }
        return freeformOptions(new Rect(iRound, iRound2, i - iRound, iWindowBottom));
    }

    public static Bundle replyWorkspaceOptions(Context context) {
        int i = context.getResources().getDisplayMetrics().widthPixels;
        int i2 = context.getResources().getDisplayMetrics().heightPixels;
        int iRound = Math.round(i * 0.04f);
        float f = i2;
        int iRound2 = Math.round(0.07f * f);
        int iWindowBottom = windowBottom(context, i2) - Math.round(f * 0.03f);
        if (iWindowBottom <= iRound2) {
            iWindowBottom = windowBottom(context, i2);
        }
        ActivityOptions activityOptionsMakeBasic = ActivityOptions.makeBasic();
        activityOptionsMakeBasic.setLaunchBounds(new Rect(iRound, iRound2, i - iRound, iWindowBottom));
        try {
            activityOptionsMakeBasic.getClass().getMethod("setLaunchWindowingMode", Integer.TYPE).invoke(activityOptionsMakeBasic, 5);
        } catch (Exception e) {
        }
        try {
            DisplayManager displayManager = (DisplayManager) context.getSystemService("display");
            if (displayManager != null) {
                for (Display display : displayManager.getDisplays()) {
                    if (display.getDisplayId() != 0 && display.getState() == 2) {
                        activityOptionsMakeBasic.setLaunchDisplayId(display.getDisplayId());
                        break;
                    }
                }
            }
        } catch (Exception e2) {
        }
        return activityOptionsMakeBasic.toBundle();
    }

    public static boolean hasSecondaryDisplay(Context context) {
        try {
            DisplayManager displayManager = (DisplayManager) context.getSystemService("display");
            if (displayManager != null) {
                for (Display display : displayManager.getDisplays()) {
                    if (display.getDisplayId() != 0 && display.getState() == 2) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
        }
        return false;
    }

    public static boolean launchWithOptions(Context context, String str, Bundle bundle) {
        if (AppMask.maybeLaunchMasked(context, str)) {
            return true;
        }
        Intent launchIntentForPackage = context.getPackageManager().getLaunchIntentForPackage(str);
        if (launchIntentForPackage == null) {
            return false;
        }
        launchIntentForPackage.addFlags(268500992);
        context.startActivity(launchIntentForPackage, bundle);
        return true;
    }

    public static boolean launch(Context context, String str) {
        if (AppMask.maybeLaunchMasked(context, str)) {
            return true;
        }
        Intent launchIntentForPackage = context.getPackageManager().getLaunchIntentForPackage(str);
        if (launchIntentForPackage == null) {
            return false;
        }
        launchIntentForPackage.addFlags(268500992);
        context.startActivity(launchIntentForPackage, popupOptions(context));
        return true;
    }
}
