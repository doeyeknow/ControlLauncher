/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class AllPermissions {

    public static final class Row {
        public boolean dangerous;
        public boolean granted;
        public String name;
        public String protection = "unknown";
        public boolean systemOnly;
    }

    private AllPermissions() {
    }

    public static List<Row> declared(Context context) {
        ArrayList arrayList = new ArrayList();
        PackageManager packageManager = context.getPackageManager();
        try {
            PackageInfo packageInfo = packageManager.getPackageInfo(context.getPackageName(), 4096);
            if (packageInfo.requestedPermissions == null) {
                return arrayList;
            }
            int i = 0;
            while (i < packageInfo.requestedPermissions.length) {
                Row row = new Row();
                row.name = packageInfo.requestedPermissions[i];
                row.granted = (packageInfo.requestedPermissionsFlags == null || i >= packageInfo.requestedPermissionsFlags.length || (packageInfo.requestedPermissionsFlags[i] & 2) == 0) ? false : true;
                try {
                    PermissionInfo permissionInfo = packageManager.getPermissionInfo(row.name, 0);
                    int i2 = permissionInfo.protectionLevel & 15;
                    row.dangerous = i2 == 1;
                    row.systemOnly = i2 == 2 || i2 == 3;
                    row.protection = baseName(i2) + flagsName(permissionInfo.protectionLevel);
                } catch (Exception e) {
                    row.protection = "not defined on this device";
                    row.systemOnly = true;
                }
                arrayList.add(row);
                i++;
            }
            arrayList.sort(new Comparator() { // from class: app.control.launcher.AllPermissions$$ExternalSyntheticLambda0
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return ((AllPermissions.Row) obj).name.compareTo(((AllPermissions.Row) obj2).name);
                }
            });
            return arrayList;
        } catch (Exception e2) {
            return arrayList; // M2: jadx dropped catch-road return
        }
    }

    private static String baseName(int i) {
        switch (i) {
            case 0:
                return "normal";
            case 1:
                return "dangerous";
            case 2:
                return "signature";
            case 3:
                return "signature|system";
            default:
                return "level " + i;
        }
    }

    private static String flagsName(int i) {
        StringBuilder sb = new StringBuilder();
        if ((i & 16) != 0) {
            sb.append("|privileged");
        }
        if ((i & 64) != 0) {
            sb.append("|appop");
        }
        if ((i & 1024) != 0) {
            sb.append("|preinstalled");
        }
        if ((i & 32) != 0) {
            sb.append("|development");
        }
        return sb.toString();
    }

    public static List<String> missingDangerous(Context context) {
        ArrayList arrayList = new ArrayList();
        for (Row row : declared(context)) {
            if (row.dangerous && !row.granted) {
                arrayList.add(row.name);
            }
        }
        return arrayList;
    }

    public static String[] dangerousPerms(Context context) {
        ArrayList arrayList = new ArrayList();
        for (Row row : declared(context)) {
            if (row.dangerous) {
                arrayList.add(row.name);
            }
        }
        return (String[]) arrayList.toArray(new String[0]);
    }

    public static final class Special {
        public final String id;
        public final String title;
        public final String why;

        Special(String str, String str2, String str3) {
            this.id = str;
            this.title = str2;
            this.why = str3;
        }
    }

    public static List<Special> specials() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Special("write_settings", "Modify system settings", "WRITE_SETTINGS: brightness, refresh rate, screen timeout and other system settings, always with snapshot/restore. App-op special access — Android's toggle, not a runtime dialog, and device owner cannot grant it silently."));
        arrayList.add(new Special("overlay", "Draw over other apps", "SYSTEM_ALERT_WINDOW: the hold-anywhere ring over any app."));
        arrayList.add(new Special("listener", "Notification access", "Read/hold other apps' notifications, message logs, unified messaging."));
        arrayList.add(new Special("accessibility", "Accessibility", "Recents key, floating ring, accessibility reply."));
        arrayList.add(new Special("usage", "Usage access", "App usage stats for Activity and battery diagnostics."));
        arrayList.add(new Special(SceneStats.BATTERY, "Battery exemption", "Wake service, helper and watchdog survive doze."));
        arrayList.add(new Special("install", "Install unknown apps", "Control installs its own verified updates and repackaged apps."));
        arrayList.add(new Special("all_files", "All-files access", "File manager and database roads across storage."));
        arrayList.add(new Special("dnd", "Do Not Disturb access", "Notification policy: quiet hours and RING command volume control."));
        arrayList.add(new Special("exact_alarm", "Exact alarms", "SCHEDULE_EXACT_ALARM: precise reminders/timers."));
        arrayList.add(new Special("full_screen", "Full-screen notifications", "USE_FULL_SCREEN_INTENT: incoming calls ring over the lock screen."));
        return arrayList;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:5:0x0009  */
    public static boolean specialGranted(Context context, String str) {
        try {
            switch (str) {
                case "write_settings":
                    return Settings.System.canWrite(context);
                case "overlay":
                    return Settings.canDrawOverlays(context);
                case "listener":
                    return SetupEnableAll.listenerEnabled(context);
                case "accessibility":
                    return SetupEnableAll.accessibilityEnabled(context);
                case "usage":
                    return SetupEnableAll.usageAccessEnabled(context);
                case "battery":
                    return SetupEnableAll.batteryExempt(context);
                case "install":
                    return context.getPackageManager().canRequestPackageInstalls();
                case "all_files":
                    return Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager();
                case "dnd":
                    NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
                    return notificationManager != null && notificationManager.isNotificationPolicyAccessGranted();
                case "exact_alarm":
                    if (Build.VERSION.SDK_INT < 31) {
                        return true;
                    }
                    AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
                    return alarmManager != null && alarmManager.canScheduleExactAlarms();
                case "full_screen":
                    if (Build.VERSION.SDK_INT < 34) {
                        return true;
                    }
                    NotificationManager notificationManager2 = (NotificationManager) context.getSystemService("notification");
                    return notificationManager2 != null && notificationManager2.canUseFullScreenIntent();
                default:
                    return false;
            }
        } catch (Throwable th) {
            return false;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:38:0x009a  */
    public static Intent specialIntent(Context context, String str) {
        Uri uri = Uri.parse("package:" + context.getPackageName());
        switch (str) {
            case "write_settings":
                return new Intent("android.settings.action.MANAGE_WRITE_SETTINGS", uri);
            case "overlay":
                return new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", uri);
            case "listener":
                return new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            case "accessibility":
                return new Intent("android.settings.ACCESSIBILITY_SETTINGS");
            case "usage":
                return new Intent("android.settings.USAGE_ACCESS_SETTINGS");
            case "battery":
                return new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", uri);
            case "install":
                return new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", uri);
            case "all_files":
                return new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", uri);
            case "dnd":
                return new Intent("android.settings.NOTIFICATION_POLICY_ACCESS_SETTINGS");
            case "exact_alarm":
                return new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", uri);
            case "full_screen":
                return new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", uri);
            default:
                return new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", uri);
        }
    }
}
