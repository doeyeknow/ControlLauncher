/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.provider.Telephony;

public final class SmsRole {
    private SmsRole() {
    }

    public static boolean isDefault(Context context) {
        RoleManager roleManager;
        try {
            if (context.getPackageName().equals(Telephony.Sms.getDefaultSmsPackage(context))) {
                return true;
            }
        } catch (Exception e) {
        }
        try {
            return Build.VERSION.SDK_INT >= 29 && (roleManager = (RoleManager) context.getSystemService(RoleManager.class)) != null && roleManager.isRoleAvailable("android.app.role.SMS") && roleManager.isRoleHeld("android.app.role.SMS");
        } catch (Exception e2) {
            return false;
        }
    }

    public static String defaultPackage(Context context) {
        try {
            String defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage(context);
            return defaultSmsPackage == null ? "(none)" : defaultSmsPackage;
        } catch (Exception e) {
            return "(unknown)";
        }
    }

    public static boolean notificationAccess(Context context) {
        try {
            String string = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
            return string != null && string.contains(context.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    public static String request(Activity activity) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager roleManager = (RoleManager) activity.getSystemService(RoleManager.class);
                if (roleManager != null && roleManager.isRoleAvailable("android.app.role.SMS") && !roleManager.isRoleHeld("android.app.role.SMS")) {
                    activity.startActivityForResult(roleManager.createRequestRoleIntent("android.app.role.SMS"), 7711);
                    return "Android is asking which app handles texts — pick Control.";
                }
                if (roleManager != null && roleManager.isRoleHeld("android.app.role.SMS")) {
                    return "Control is already the default SMS app.";
                }
            }
            Intent intent = new Intent("android.provider.Telephony.ACTION_CHANGE_DEFAULT");
            intent.putExtra("package", activity.getPackageName());
            activity.startActivity(intent);
            return "Android is asking which app handles texts — pick Control.";
        } catch (Exception e) {
            try {
                activity.startActivity(new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"));
                return "Opened Default apps — set SMS app to Control.";
            } catch (Exception e2) {
                return "Could not open SMS role picker: " + e.getMessage();
            }
        }
    }

    public static String checklist(Context context) {
        String str;
        if (isDefault(context)) {
            str = "Control ✓";
        } else {
            str = defaultPackage(context) + " (not Control)";
        }
        return "Default SMS app: " + str + "\nNotification access (other apps' messages): " + (notificationAccess(context) ? "granted ✓" : "not granted") + "\nSources in one Messages list: carrier SMS/MMS, Control chat + walkie DMs, provider-number SMS, relay MMSC/IMS/SMS5, and notification messages from WhatsApp/Messenger/Telegram/Signal/TextFree and similar.\nHonest limits: other apps are notification-level only — no history sync, reply only while the notification's reply action lives, encrypted apps show only what their notification shows, and Control cannot send as another app's identity.";
    }
}
