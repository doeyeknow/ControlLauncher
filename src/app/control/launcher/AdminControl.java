/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

public final class AdminControl {
    public static final String EXPLANATION = "Device admin lets Control lock this phone when you text LOCK, and erase the phone only if you send the two-step WIPE DEVICE text command (arm, then confirm). It is not root, it cannot read your messages or files, and it does not change Deep view or the shell bridge. You can turn it off in Settings at any time.";

    private AdminControl() {
    }

    public static ComponentName component(Context context) {
        return new ComponentName(context, (Class<?>) AdminReceiver.class);
    }

    private static DevicePolicyManager dpm(Context context) {
        return (DevicePolicyManager) context.getSystemService("device_policy");
    }

    public static boolean isActive(Context context) {
        try {
            DevicePolicyManager devicePolicyManagerDpm = dpm(context);
            return devicePolicyManagerDpm != null && devicePolicyManagerDpm.isAdminActive(component(context));
        } catch (Exception e) {
            return false;
        }
    }

    public static Intent activationIntent(Context context) {
        Intent intent = new Intent("android.app.action.ADD_DEVICE_ADMIN");
        intent.putExtra("android.app.extra.DEVICE_ADMIN", component(context));
        intent.putExtra("android.app.extra.ADD_EXPLANATION", EXPLANATION);
        return intent;
    }

    public static void deactivate(Context context) {
        try {
            DevicePolicyManager devicePolicyManagerDpm = dpm(context);
            if (devicePolicyManagerDpm != null) {
                devicePolicyManagerDpm.removeActiveAdmin(component(context));
            }
        } catch (Exception e) {
        }
    }

    public static boolean lockNow(Context context, String str, String str2) {
        if (!isActive(context)) {
            SmsControl.logDetailed(context, str, str2, "LOCK", "Device admin", "", "Refused — device admin is not active");
            return false;
        }
        try {
            dpm(context).lockNow();
            SmsControl.logDetailed(context, str, str2, "LOCK", "Device admin", "", "Device locked (lockNow)");
            OwnLog.log(context, "Device admin", "Phone locked via lockNow, origin " + str);
            return true;
        } catch (Exception e) {
            SmsControl.logDetailed(context, str, str2, "LOCK", "Device admin", "", "lockNow failed: " + e.getMessage());
            return false;
        }
    }

    public static boolean wipeDevice(Context context, String str, String str2) {
        if (!isActive(context)) {
            SmsControl.logDetailed(context, str, str2, "WIPE DEVICE", "Device admin", "", "Refused — device admin is not active");
            return false;
        }
        SmsControl.logDetailed(context, str, str2, "WIPE DEVICE", "Device admin", "", "wipeData called — device erase started");
        OwnLog.log(context, "Device admin", "WIPE DEVICE executed, origin " + str);
        try {
            dpm(context).wipeData(1);
            return true;
        } catch (Exception e) {
            SmsControl.logDetailed(context, str, str2, "WIPE DEVICE", "Device admin", "", "wipeData failed: " + e.getMessage());
            return false;
        }
    }
}
