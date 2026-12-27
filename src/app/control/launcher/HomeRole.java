/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.widget.Toast;

public final class HomeRole {
    private HomeRole() {
    }

    public static boolean isHeld(Context context) {
        RoleManager roleManager;
        if (Build.VERSION.SDK_INT >= 29 && (roleManager = (RoleManager) context.getSystemService("role")) != null && roleManager.isRoleAvailable("android.app.role.HOME")) {
            return roleManager.isRoleHeld("android.app.role.HOME");
        }
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.HOME");
            ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(intent, 65536);
            return (resolveInfoResolveActivity == null || resolveInfoResolveActivity.activityInfo == null || !context.getPackageName().equals(resolveInfoResolveActivity.activityInfo.packageName)) ? false : true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void request(Activity activity, int i) {
        RoleManager roleManager;
        if (isHeld(activity)) {
            Toast.makeText(activity, "Control is already your home app.", 0).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 29 && (roleManager = (RoleManager) activity.getSystemService("role")) != null && roleManager.isRoleAvailable("android.app.role.HOME")) {
            activity.startActivityForResult(roleManager.createRequestRoleIntent("android.app.role.HOME"), i);
            return;
        }
        try {
            activity.startActivity(new Intent("android.settings.HOME_SETTINGS"));
        } catch (Exception e) {
            Toast.makeText(activity, "Open Settings → Apps → Default apps → Home app", 1).show();
        }
    }
}
