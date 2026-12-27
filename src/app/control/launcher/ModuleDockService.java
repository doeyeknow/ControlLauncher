/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;

public class ModuleDockService extends Service {
    private LinearLayout dock;
    private WindowManager wm;

    public static void reconcile(Context context) {
        try {
            Intent intent = new Intent(context, (Class<?>) ModuleDockService.class);
            if (ModuleStore.dockEnabled(context) && Settings.canDrawOverlays(context)) {
                context.startService(intent);
            } else {
                context.stopService(intent);
            }
        } catch (Exception e) {
        }
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        showDock();
        return 1;
    }

    @Override // android.app.Service
    public void onDestroy() {
        removeDock();
        super.onDestroy();
    }

    private void showDock() {
        removeDock();
        if (Settings.canDrawOverlays(this)) {
            this.wm = (WindowManager) getSystemService("window");
            this.dock = new LinearLayout(this);
            this.dock.setOrientation(0);
            this.dock.setGravity(17);
            this.dock.setBackgroundColor(-871296751);
            this.dock.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 8.0f), Ui.dp(this, 10.0f), Ui.dp(this, 8.0f));
            ArrayList<String> arrayList = new ArrayList(Profile.favorites(this));
            if (arrayList.isEmpty()) {
                arrayList.add(getPackageName());
            }
            for (final String str : arrayList) {
                ImageView imageView = new ImageView(this);
                try {
                    imageView.setImageDrawable(IconPacks.wrapAppIcon(this, getPackageManager().getApplicationIcon(str), str));
                } catch (Exception e) {
                }
                imageView.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModuleDockService$$ExternalSyntheticLambda2
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        ModuleDockService.this.lambda$showDock$0(str, view);
                    }
                });
                imageView.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.ModuleDockService$$ExternalSyntheticLambda3
                    @Override // android.view.View.OnLongClickListener
                    public final boolean onLongClick(View view) {
                        return ModuleDockService.this.lambda$showDock$1(str, view);
                    }
                });
                this.dock.addView(imageView, new LinearLayout.LayoutParams(Ui.dp(this, 44.0f), Ui.dp(this, 44.0f)));
            }
            WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-2, -2, 2038, 8, -3);
            layoutParams.gravity = 81;
            layoutParams.y = Ui.dp(this, 18.0f);
            try {
                this.wm.addView(this.dock, layoutParams);
            } catch (Exception e2) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDock$0(String str, View view) {
        launch(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showDock$1(String str, View view) {
        closeApp(str);
        return true;
    }

    private void removeDock() {
        try {
            if (this.wm != null && this.dock != null) {
                this.wm.removeView(this.dock);
            }
        } catch (Exception e) {
        }
        this.dock = null;
    }

    private void closeApp(final String str) {
        if (getPackageName().equals(str)) {
            Toast.makeText(this, "Control stays open", 0).show();
        } else {
            new Thread(new Runnable() { // from class: app.control.launcher.ModuleDockService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ModuleDockService.this.lambda$closeApp$3(str);
                }
            }, "dock-close").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$closeApp$3(String str) {
        String string;
        final String str2;
        ShellBridgeClient.Response responseForceStop = BridgeControl.forceStop(this, BridgeControl.ORIGIN_UI, str);
        try {
            string = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(str, 0)).toString();
        } catch (Exception e) {
            string = str;
        }
        if (responseForceStop.ok) {
            str2 = string + " closed";
        } else {
            try {
                ActivityManager activityManager = (ActivityManager) getSystemService("activity");
                if (activityManager != null) {
                    activityManager.killBackgroundProcesses(str);
                }
            } catch (Exception e2) {
            }
            if (responseForceStop.error.isEmpty()) {
                str2 = "Could not close " + string;
            } else {
                str2 = responseForceStop.error;
            }
        }
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: app.control.launcher.ModuleDockService$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                ModuleDockService.this.lambda$closeApp$2(str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$closeApp$2(String str) {
        Toast.makeText(this, str, 0).show();
    }

    private boolean isForeground(String str) {
        try {
            UsageStatsManager usageStatsManager = (UsageStatsManager) getSystemService("usagestats");
            if (usageStatsManager == null) {
                return false;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            UsageEvents usageEventsQueryEvents = usageStatsManager.queryEvents(jCurrentTimeMillis - 600000, jCurrentTimeMillis);
            UsageEvents.Event event = new UsageEvents.Event();
            String packageName = "";
            while (usageEventsQueryEvents.hasNextEvent()) {
                usageEventsQueryEvents.getNextEvent(event);
                if (event.getEventType() == 1) {
                    packageName = event.getPackageName();
                } else if (event.getEventType() == 2 && event.getPackageName().equals(packageName)) {
                    packageName = "";
                }
            }
            return str.equals(packageName);
        } catch (Exception e) {
            return false;
        }
    }

    private void minimize() {
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.HOME");
            intent.addFlags(268435456);
            startActivity(intent);
        } catch (Exception e) {
        }
    }

    private void launch(String str) {
        if (isForeground(str)) {
            minimize();
        } else {
            try {
                InstalledApps.launch(this, str);
            } catch (Exception e) {
            }
        }
    }
}
