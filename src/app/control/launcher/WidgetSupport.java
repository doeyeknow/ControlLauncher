/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public final class WidgetSupport {
    private static final int HOST_ID = 1024;
    public static final int REQ_BIND = 7102;
    public static final int REQ_CONFIGURE = 7103;
    public static final int REQ_PICK = 7101;
    private static AppWidgetHost host;
    private static int pendingId = -1;

    private WidgetSupport() {
    }

    private static AppWidgetHost host(Context context) {
        if (host == null) {
            host = new AppWidgetHost(context.getApplicationContext(), 1024);
        }
        return host;
    }

    public static void startListening(Context context) {
        try {
            host(context).startListening();
        } catch (Exception e) {
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("widgets", 0);
    }

    public static List<Integer> ids(Context context) {
        List<Integer> listDedupe;
        boolean z;
        boolean z2;
        try {
            AppWidgetManager appWidgetManager = null;
            String string = prefs(context).getString("ids_ordered", null);
            if (string != null) {
                listDedupe = WidgetOrder.parse(string);
                z = false;
            } else {
                Set<String> stringSet = prefs(context).getStringSet("ids", new HashSet());
                ArrayList arrayList = new ArrayList();
                Iterator<String> it = stringSet.iterator();
                while (it.hasNext()) {
                    try {
                        arrayList.add(Integer.valueOf(Integer.parseInt(it.next())));
                    } catch (Exception e) {
                    }
                }
                listDedupe = WidgetOrder.dedupe(arrayList);
                z = true;
            }
            try {
                appWidgetManager = AppWidgetManager.getInstance(context);
            } catch (Throwable th) {
            }
            if (appWidgetManager == null) {
                if (z) {
                    saveIds(context, listDedupe);
                }
                return listDedupe;
            }
            HashSet hashSet = new HashSet();
            Iterator<Integer> it2 = listDedupe.iterator();
            boolean z3 = false;
            while (it2.hasNext()) {
                int iIntValue = it2.next().intValue();
                try {
                    z2 = appWidgetManager.getAppWidgetInfo(iIntValue) != null;
                } catch (Throwable th2) {
                    z2 = false;
                }
                if (z2) {
                    hashSet.add(Integer.valueOf(iIntValue));
                } else {
                    try {
                        host(context).deleteAppWidgetId(iIntValue);
                    } catch (Throwable th3) {
                    }
                    z3 = true;
                }
            }
            List<Integer> listRetainValid = WidgetOrder.retainValid(listDedupe, hashSet);
            if (z3 || z) {
                saveIds(context, listRetainValid);
            }
            return listRetainValid;
        } catch (Throwable th4) {
            return new ArrayList();
        }
    }

    private static void saveIds(Context context, List<Integer> list) {
        try {
            List<Integer> listDedupe = WidgetOrder.dedupe(list);
            HashSet hashSet = new HashSet();
            Iterator<Integer> it = listDedupe.iterator();
            while (it.hasNext()) {
                hashSet.add(String.valueOf(it.next().intValue()));
            }
            prefs(context).edit().putString("ids_ordered", WidgetOrder.serialize(listDedupe)).putStringSet("ids", hashSet).apply();
        } catch (Throwable th) {
        }
    }

    private static void addId(Context context, int i) {
        saveIds(context, WidgetOrder.add(ids(context), i));
    }

    public static void pick(Activity activity) {
        try {
            if (pendingId > 0) {
                try {
                    host(activity).deleteAppWidgetId(pendingId);
                } catch (Exception e) {
                }
                pendingId = -1;
            }
            pendingId = host(activity).allocateAppWidgetId();
            Intent intent = new Intent("android.appwidget.action.APPWIDGET_PICK");
            intent.putExtra("appWidgetId", pendingId);
            activity.startActivityForResult(intent, REQ_PICK);
        } catch (Exception e2) {
            Toast.makeText(activity, "No widget picker available", 1).show();
        }
    }

    public static boolean handleResult(Activity activity, int i, int i2, Intent intent, Runnable runnable) {
        ComponentName componentName;
        String strFlattenToShortString = HardwarePower.PROFILE_NONE; // M2: default if flatten throws
        ComponentName componentName2;
        if (i != 7101 && i != 7102 && i != 7103) {
            return false;
        }
        if (i2 != -1 && i == 7103 && pendingId > 0) {
            addId(activity, pendingId);
            pendingId = -1;
            Toast.makeText(activity, "Widget added", 0).show();
            if (runnable != null) {
                runnable.run();
            }
            return true;
        }
        if (i2 != -1) {
            if (i == 7102 && pendingId > 0) {
                AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(activity);
                AppWidgetProviderInfo appWidgetInfo = appWidgetManager.getAppWidgetInfo(pendingId);
                if (appWidgetInfo == null && intent != null && (componentName2 = (ComponentName) intent.getParcelableExtra("appWidgetProvider")) != null) {
                    for (AppWidgetProviderInfo appWidgetProviderInfo : appWidgetManager.getInstalledProviders()) {
                        if (componentName2.equals(appWidgetProviderInfo.provider)) {
                            appWidgetInfo = appWidgetProviderInfo;
                            break;
                        }
                    }
                }
                boolean zBindAllowed = appWidgetInfo != null && bindAllowed(activity, pendingId, appWidgetInfo);
                if (!zBindAllowed && appWidgetInfo != null) {
                    zBindAllowed = bindAllowed(activity, pendingId, appWidgetInfo);
                }
                if (!zBindAllowed) {
                    zBindAllowed = appWidgetManager.getAppWidgetInfo(pendingId) != null;
                }
                if (appWidgetInfo == null) {
                    strFlattenToShortString = HardwarePower.PROFILE_NONE;
                } else {
                    try {
                        strFlattenToShortString = appWidgetInfo.provider.flattenToShortString();
                    } catch (Throwable th) {
                    }
                }
                OwnLog.log(activity, "Widgets", "bind canceled: provider=" + strFlattenToShortString + " recheck=" + zBindAllowed);
                if (zBindAllowed && appWidgetInfo != null) {
                    return finishAdd(activity, pendingId, appWidgetInfo, runnable, true);
                }
                Toast.makeText(activity, "Widget permission was declined by Android", 1).show();
            }
            if (pendingId > 0) {
                try {
                    host(activity).deleteAppWidgetId(pendingId);
                } catch (Exception e) {
                }
                pendingId = -1;
            }
            return true;
        }
        int i3 = pendingId;
        if (i3 <= 0) {
            return true;
        }
        AppWidgetManager appWidgetManager2 = AppWidgetManager.getInstance(activity);
        AppWidgetProviderInfo appWidgetInfo2 = appWidgetManager2.getAppWidgetInfo(i3);
        if (appWidgetInfo2 == null && intent != null && (componentName = (ComponentName) intent.getParcelableExtra("appWidgetProvider")) != null) {
            for (AppWidgetProviderInfo appWidgetProviderInfo2 : appWidgetManager2.getInstalledProviders()) {
                if (componentName.equals(appWidgetProviderInfo2.provider)) {
                    appWidgetInfo2 = appWidgetProviderInfo2;
                    break;
                }
            }
        }
        if (appWidgetInfo2 == null) {
            try {
                OwnLog.log(activity, "Widgets", "pick returned no provider for id " + i3);
            } catch (Throwable th2) {
            }
            Toast.makeText(activity, "Widget picker returned no provider", 1).show();
            try {
                host(activity).deleteAppWidgetId(i3);
            } catch (Exception e2) {
            }
            pendingId = -1;
            return true;
        }
        if (i != 7101 || bindAllowed(activity, i3, appWidgetInfo2)) {
            return finishAdd(activity, i3, appWidgetInfo2, runnable, i != 7103);
        }
        Intent intent2 = new Intent("android.appwidget.action.APPWIDGET_BIND");
        intent2.putExtra("appWidgetId", i3);
        intent2.putExtra("appWidgetProvider", appWidgetInfo2.provider);
        if (Build.VERSION.SDK_INT >= 31) {
            intent2.putExtra("appWidgetProviderProfile", appWidgetInfo2.getProfile());
        }
        activity.startActivityForResult(intent2, REQ_BIND);
        return true;
    }

    private static boolean bindAllowed(Activity activity, int i, AppWidgetProviderInfo appWidgetProviderInfo) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(activity);
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                return appWidgetManager.bindAppWidgetIdIfAllowed(i, appWidgetProviderInfo.getProfile(), appWidgetProviderInfo.provider, null);
            }
        } catch (Exception e) {
        }
        return appWidgetManager.bindAppWidgetIdIfAllowed(i, appWidgetProviderInfo.provider);
    }

    private static boolean finishAdd(Activity activity, int i, AppWidgetProviderInfo appWidgetProviderInfo, Runnable runnable, boolean z) {
        if (z && appWidgetProviderInfo != null && appWidgetProviderInfo.configure != null) {
            Intent intent = new Intent("android.appwidget.action.APPWIDGET_CONFIGURE");
            intent.setComponent(appWidgetProviderInfo.configure);
            intent.putExtra("appWidgetId", i);
            try {
                activity.startActivityForResult(intent, REQ_CONFIGURE);
                return true;
            } catch (Exception e) {
            }
        }
        addId(activity, i);
        pendingId = -1;
        Toast.makeText(activity, "Widget added", 0).show();
        if (runnable != null) {
            runnable.run();
        }
        return true;
    }

    public static void remove(Context context, int i) {
        try {
            host(context).deleteAppWidgetId(i);
        } catch (Throwable th) {
        }
        saveIds(context, WidgetOrder.remove(ids(context), i));
    }

    public static void move(Context context, int i, int i2) {
        try {
            saveIds(context, WidgetOrder.moveBy(ids(context), i, i2));
        } catch (Throwable th) {
        }
    }

    public static void render(Activity activity, LinearLayout linearLayout) {
        render(activity, linearLayout, false, null);
    }

    public static void render(Activity activity, LinearLayout linearLayout, boolean z, Runnable runnable) {
        try {
            renderInner(activity, linearLayout, z, runnable);
        } catch (Throwable th) {
            try {
                linearLayout.removeAllViews();
            } catch (Throwable th2) {
            }
        }
    }

    private static void renderInner(Activity activity, LinearLayout linearLayout, boolean z, Runnable runnable) {
        AppWidgetProviderInfo appWidgetInfo;
        AppWidgetManager appWidgetManager;
        HashSet hashSet;
        Activity activity2 = activity;
        linearLayout.removeAllViews();
        AppWidgetManager appWidgetManager2 = AppWidgetManager.getInstance(activity);
        final int i = ((int) (activity.getResources().getDisplayMetrics().widthPixels / activity.getResources().getDisplayMetrics().density)) - 48;
        List<Integer> listIds = ids(activity);
        HashSet hashSet2 = new HashSet();
        Iterator<Integer> it = listIds.iterator();
        int i2 = 0;
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            if (hashSet2.add(Integer.valueOf(iIntValue)) && (appWidgetInfo = appWidgetManager2.getAppWidgetInfo(iIntValue)) != null) {
                try {
                    final AppWidgetHostView appWidgetHostViewCreateView = host(activity).createView(activity2, iIntValue, appWidgetInfo);
                    final int iMax = Math.max(80, appWidgetInfo.minHeight);
                    int iDp = Ui.dp(activity2, iMax);
                    final Bundle bundle = new Bundle();
                    bundle.putInt("appWidgetMinWidth", i);
                    bundle.putInt("appWidgetMaxWidth", i);
                    bundle.putInt("appWidgetMinHeight", iMax);
                    bundle.putInt("appWidgetMaxHeight", iMax);
                    try {
                        appWidgetManager2.updateAppWidgetOptions(iIntValue, bundle);
                    } catch (Throwable th) {
                    }
                    appWidgetManager = appWidgetManager2;
                    hashSet = hashSet2;
                    try {
                        appWidgetHostViewCreateView.updateAppWidgetSize(bundle, i, iMax, i, iMax);
                        appWidgetHostViewCreateView.post(new Runnable() { // from class: app.control.launcher.WidgetSupport$$ExternalSyntheticLambda4
                            @Override // java.lang.Runnable
                            public final void run() {
                                AppWidgetHostView appWidgetHostView = appWidgetHostViewCreateView;
                                Bundle bundle2 = bundle;
                                int i3 = i;
                                int i4 = iMax;
                                appWidgetHostView.updateAppWidgetSize(bundle2, i3, i4, i3, i4);
                            }
                        });
                        if (z) {
                            linearLayout.addView(editWrap(activity, linearLayout, appWidgetHostViewCreateView, iIntValue, i2, listIds.size(), runnable), new LinearLayout.LayoutParams(-1, iDp));
                        } else {
                            linearLayout.addView(appWidgetHostViewCreateView, new LinearLayout.LayoutParams(-1, iDp));
                        }
                    } catch (Throwable th2) {
                    }
                } catch (Throwable th3) {
                    appWidgetManager = appWidgetManager2;
                    hashSet = hashSet2;
                }
                i2++;
                activity2 = activity;
                appWidgetManager2 = appWidgetManager;
                hashSet2 = hashSet;
            }
        }
        startListening(activity);
    }

    private static View editWrap(final Activity activity, final LinearLayout linearLayout, AppWidgetHostView appWidgetHostView, final int i, int i2, int i3, final Runnable runnable) {
        FrameLayout frameLayout = new FrameLayout(activity);
        frameLayout.addView(appWidgetHostView, new FrameLayout.LayoutParams(-1, -1));
        View view = new View(activity);
        view.setClickable(true);
        view.setFocusable(true);
        view.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WidgetSupport$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                WidgetSupport.lambda$editWrap$1(view2);
            }
        });
        frameLayout.addView(view, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout linearLayoutRow = Ui.row(activity);
        linearLayoutRow.setBackground(Ui.roundedStroke(activity, Ui.SURFACE, 9.0f, Ui.LINE));
        linearLayoutRow.setPadding(Ui.dp(activity, 6.0f), Ui.dp(activity, 2.0f), Ui.dp(activity, 6.0f), Ui.dp(activity, 2.0f));
        Button buttonSmallButton = Ui.smallButton(activity, "✕");
        buttonSmallButton.setContentDescription("Remove widget");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WidgetSupport$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                WidgetSupport.lambda$editWrap$2(activity, i, linearLayout, runnable, view2);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        linearLayoutRow.addView(new View(activity), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button buttonSmallButton2 = Ui.smallButton(activity, "↑");
        buttonSmallButton2.setContentDescription("Move widget up");
        buttonSmallButton2.setEnabled(i2 > 0);
        if (i2 <= 0) {
            buttonSmallButton2.setAlpha(0.4f);
        }
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WidgetSupport$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                WidgetSupport.lambda$editWrap$3(activity, i, linearLayout, runnable, view2);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(activity, "↓");
        buttonSmallButton3.setContentDescription("Move widget down");
        int i4 = i3 - 1;
        buttonSmallButton3.setEnabled(i2 < i4);
        if (i2 >= i4) {
            buttonSmallButton3.setAlpha(0.4f);
        }
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WidgetSupport$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                WidgetSupport.lambda$editWrap$4(activity, i, linearLayout, runnable, view2);
            }
        });
        linearLayoutRow.addView(buttonSmallButton3);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -2);
        layoutParams.gravity = 48;
        frameLayout.addView(linearLayoutRow, layoutParams);
        return frameLayout;
    }

    static /* synthetic */ void lambda$editWrap$1(View view) {
    }

    static /* synthetic */ void lambda$editWrap$2(Activity activity, int i, LinearLayout linearLayout, Runnable runnable, View view) {
        try {
            remove(activity, i);
            render(activity, linearLayout, true, runnable);
            if (runnable != null) {
                runnable.run();
            }
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ void lambda$editWrap$3(Activity activity, int i, LinearLayout linearLayout, Runnable runnable, View view) {
        try {
            move(activity, i, -1);
            render(activity, linearLayout, true, runnable);
            if (runnable != null) {
                runnable.run();
            }
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ void lambda$editWrap$4(Activity activity, int i, LinearLayout linearLayout, Runnable runnable, View view) {
        try {
            move(activity, i, 1);
            render(activity, linearLayout, true, runnable);
            if (runnable != null) {
                runnable.run();
            }
        } catch (Throwable th) {
        }
    }
}
