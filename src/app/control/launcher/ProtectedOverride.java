/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.HashMap;
import java.util.Map;

public final class ProtectedOverride {
    public static final String AUDIT_MARKER = "override=protected-disable";
    private static final Map<String, String> CONSEQUENCES = new HashMap();
    public static final String OVERRIDE_OP = "SET_APP_ENABLED";
    public static final String OWN_PACKAGE = "app.control.launcher";

    public enum Decision {
        ALLOW,
        REFUSE_PROTECTED,
        REFUSE_LOCKOUT
    }

    static {
        CONSEQUENCES.put("android", "the Android system package itself — the phone may not boot or run until it is re-enabled");
        CONSEQUENCES.put("com.android.systemui", "the status bar, notifications, and navigation buttons disappear until it is re-enabled");
        CONSEQUENCES.put("com.android.settings", "the Settings app disappears until it is re-enabled");
        CONSEQUENCES.put("com.android.shell", "the shell the bridge runs on stops — the bridge itself may stop working until it is re-enabled from a computer");
        CONSEQUENCES.put("com.android.phone", "phone calls stop working until it is re-enabled");
        CONSEQUENCES.put("com.android.server.telecom", "phone calls stop working until it is re-enabled");
        CONSEQUENCES.put("com.android.packageinstaller", "installing apps through the system installer stops working until it is re-enabled");
        CONSEQUENCES.put("com.google.android.packageinstaller", "installing apps through the system installer stops working until it is re-enabled");
        CONSEQUENCES.put("com.android.permissioncontroller", "permission prompts stop working until it is re-enabled");
        CONSEQUENCES.put("com.google.android.permissioncontroller", "permission prompts stop working until it is re-enabled");
        CONSEQUENCES.put("com.google.android.gms", "Google Play services stops — apps that depend on it, including the Play Store and push notifications, break until it is re-enabled");
        CONSEQUENCES.put("com.google.android.gsf", "the Google services framework stops — Google sign-in and sync break until it is re-enabled");
        CONSEQUENCES.put("com.android.vending", "the Play Store disappears until it is re-enabled");
        CONSEQUENCES.put("com.android.providers.settings", "system settings storage stops — apps and the system itself misbehave until it is re-enabled");
        CONSEQUENCES.put("com.android.providers.telephony", "carrier and messaging storage stops — calls and texts may break until it is re-enabled");
        CONSEQUENCES.put("com.android.providers.media", "the media library stops — photos, music, and files may vanish from apps until it is re-enabled");
        CONSEQUENCES.put("com.android.providers.downloads", "the download manager stops — downloads stall until it is re-enabled");
        CONSEQUENCES.put("com.android.bluetooth", "Bluetooth stops working until it is re-enabled");
        CONSEQUENCES.put("com.android.nfc", "NFC stops working until it is re-enabled");
        CONSEQUENCES.put("com.android.networkstack", "networking stops working until it is re-enabled");
        CONSEQUENCES.put("com.android.networkstack.tethering", "networking and tethering stop working until it is re-enabled");
        CONSEQUENCES.put("com.google.android.networkstack", "networking stops working until it is re-enabled");
        CONSEQUENCES.put("com.android.wifi.resources", "Wi-Fi stops working until it is re-enabled");
        CONSEQUENCES.put("com.google.android.wifi.resources", "Wi-Fi stops working until it is re-enabled");
        CONSEQUENCES.put("com.android.ons", "carrier network services stop until it is re-enabled");
        CONSEQUENCES.put("com.android.stk", "SIM toolkit services stop until it is re-enabled");
        CONSEQUENCES.put("com.google.android.euicc", "eSIM management stops until it is re-enabled");
        CONSEQUENCES.put("com.android.providers.blockednumber", "call blocking stops until it is re-enabled");
        CONSEQUENCES.put("com.android.providers.userdictionary", "the user dictionary stops until it is re-enabled");
    }

    private ProtectedOverride() {
    }

    public static boolean isProtected(String str) {
        if (str == null) {
            return false;
        }
        return ProcessRules.REFUSE_ALL.contains(str) || ProcessRules.REFUSE_DESTRUCTIVE.contains(str);
    }

    public static boolean isOwnPackage(String str) {
        return OWN_PACKAGE.equals(str);
    }

    public static Decision decideEnable(String str, boolean z) {
        if (str == null || str.isEmpty()) {
            return Decision.REFUSE_PROTECTED;
        }
        if (OWN_PACKAGE.equals(str)) {
            return Decision.REFUSE_LOCKOUT;
        }
        return (!isProtected(str) || z) ? Decision.ALLOW : Decision.REFUSE_PROTECTED;
    }

    public static String refusalText(String str, Decision decision) {
        if (decision == Decision.REFUSE_LOCKOUT) {
            return lockoutReason();
        }
        if (decision == Decision.REFUSE_PROTECTED) {
            if (str != null && ProcessRules.REFUSE_ALL.contains(str)) {
                return "Refused: " + str + " is on the bridge refuse-list.";
            }
            return "Refused: destructive control of " + str + " is protected by the bridge refuse-list.";
        }
        return "";
    }

    public static String lockoutReason() {
        return "Refused: disabling Control itself would remove the only tool that can re-enable it. Control can never be disabled from here.";
    }

    public static String consequenceFor(String str) {
        String str2 = CONSEQUENCES.get(str);
        return str2 != null ? str2 : "a system-critical package — parts of the phone may stop working until it is re-enabled";
    }

    public static String recoveryText(String str) {
        return "Recovery — re-enable here, or: adb shell pm enable " + str;
    }

    public static boolean overrideApplies(String str, boolean z) {
        return z && isProtected(str) && !OWN_PACKAGE.equals(str);
    }

    public static String disableConfirmBody(String str) {
        return str + "\nDisabling means " + consequenceFor(str) + ".\n\n" + recoveryText(str);
    }

    public static String enableConfirmBody(String str) {
        return str + "\nThis re-enables a protected package — it can run again.\n\n" + recoveryText(str);
    }

    public static String switchConfirmTitle() {
        return "Allow disabling protected packages?";
    }

    public static String switchConfirmBody() {
        return "Protected packages are the system-critical ones: System UI (status bar and navigation), Settings, Phone, and Google Play services among them. Disabling one can remove the status bar, Settings, phone calls, or Play services until it is re-enabled.\n\nRecovery is re-enabling the package from this screen while the bridge runs, or from a computer with adb. Control itself can never be disabled — that stays refused.\n\nEvery protected disable still asks first, names the package and what will break, and is written to the audit log.";
    }

    public static String switchOnText() {
        return "On — strong confirmation each time. Control itself can never be disabled.";
    }

    public static String switchOffText() {
        return "Off — protected system packages stay refused.";
    }

    public static String menuLabel(boolean z, boolean z2) {
        if (z2) {
            return z ? "Disable app — protected" : "Enable app — protected";
        }
        return z ? "Disable app" : "Enable app";
    }
}
