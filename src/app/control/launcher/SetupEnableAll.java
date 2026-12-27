/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AppOpsManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Build;
import android.os.PowerManager;
import android.os.Process;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.StringUtils;

public final class SetupEnableAll {
    private static final AtomicBoolean AUTO_RUNNING = new AtomicBoolean(false);
    public static final int KIND_AUTO = 0;
    public static final int KIND_RUNTIME = 1;
    public static final int KIND_TAP = 2;

    public static final class Item {
        public final String id;
        public final int kind;
        public String outcome = "";
        public final String[] perms;
        public final String title;
        public final String why;

        Item(String str, String str2, String str3, int i, String[] strArr) {
            this.id = str;
            this.title = str2;
            this.why = str3;
            this.kind = i;
            this.perms = strArr;
        }
    }

    private SetupEnableAll() {
    }

    private static String[] sdkPerms(String[] strArr, int i) {
        return Build.VERSION.SDK_INT >= i ? strArr : new String[0];
    }

    public static List<Item> items(Context context) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Item("runtime", "App permissions", "Every dangerous/runtime permission Control declares — and Control now declares every permission there is. Device owner grants the runtime set in one pass; without it Android asks Allow per group. Signature/system permissions stay denied either way (see Settings → Permissions).", 1, runtimePerms(context)));
        arrayList.add(new Item("adb_wifi_boot", "Wireless debugging on + on boot", "Device owner starts wireless debugging now and re-enables it after every reboot, so the helper and bridge come back by themselves. Android resets it at reboot; this is the road that survives that. Pairing still gates who can connect.", 0, null));
        arrayList.add(new Item("lock_task", "Kiosk (lock task) allowed", "Lets display-off pin Control in kiosk mode. Only allows it — nothing is pinned until display-off or you start it.", 0, null));
        arrayList.add(new Item("home", "Default home app", "Home button and gestures land in Control. As device owner Control sets itself the persistent preferred home activity automatically; without device owner Android shows its picker.", 0, null));
        arrayList.add(new Item("assistant", "Default assistant (Home-hold)", "Long-press Home opens Control's ring instead of Google. Android picker; if Google still opens after, Circle to Search owns the gesture (Settings → Display → Navigation bar) — diagnosis in Settings → Home button menu.", 2, null));
        arrayList.add(new Item("listener", "Notification access", "Hold/mute other apps' notifications, message logs, and passcode commands from TextFree. Device owner enables the listener automatically where Android allows the write; otherwise your tap on its toggle.", 0, null));
        arrayList.add(new Item("accessibility", "Accessibility (recents key)", "The recents/app-switch road and floating ring button. Device owner enables the service automatically where Android allows the write; otherwise your tap, and Android warns about it — that warning is Android's, for every accessibility service.", 0, null));
        arrayList.add(new Item("overlay", "Draw over other apps", "The hold-anywhere ring opens over whatever app is showing. Android requires your tap.", 2, null));
        arrayList.add(new Item("usage", "Usage access", "Which apps you used, and for how long, in Activity and battery diagnostics. Android requires your tap.", 2, null));
        arrayList.add(new Item(SceneStats.BATTERY, "Battery exemption", "Control exempt from battery optimization, so the wake service, helper and watchdog survive doze. Android requires your tap.", 2, null));
        arrayList.add(new Item("install", "Install updates", "Control installs its own verified updates. As device owner installs are silent, no toggle needed; without it Android requires your tap.", 0, null));
        arrayList.add(new Item("write_settings", "Modify system settings", "WRITE_SETTINGS special access: brightness, refresh rate and screen timeout roads, always snapshot/restore. App-op toggle in Android Settings — device owner cannot grant it silently.", 2, null));
        arrayList.add(new Item("all_files", "All-files access", "File manager and database roads across storage. Android requires your tap.", 2, null));
        arrayList.add(new Item("dnd", "Do Not Disturb access", "Notification policy for quiet hours and the RING command. Android requires your tap.", 2, null));
        arrayList.add(new Item("vpn", "VPN permission", "The ad filter and mesh internet run through a local VPN on this phone. Android requires your consent.", 2, null));
        return arrayList;
    }

    public static String[] runtimePerms(Context context) {
        return AllPermissions.dangerousPerms(context);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:5:0x000b  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public static boolean isDone(Context context, Item item) {
        byte b = -1; // M2: string-switch default (unknown id falls to default case)
        try {
            String str = item.id;
            switch (str.hashCode()) {
                case -1882128253:
                    b = !str.equals("write_settings") ? (byte) -1 : ConstantPoolEntry.CP_InterfaceMethodref;
                    break;
                case -1091287984:
                    if (str.equals("overlay")) {
                        b = 7;
                    }
                    break;
                case -929977319:
                    if (str.equals("lock_task")) {
                        b = 2;
                    }
                    break;
                case -331239923:
                    if (str.equals(SceneStats.BATTERY)) {
                        b = 9;
                    }
                    break;
                case -213139122:
                    if (str.equals("accessibility")) {
                        b = 6;
                    }
                    break;
                case -101115303:
                    if (str.equals("all_files")) {
                        b = ConstantPoolEntry.CP_NameAndType;
                    }
                    break;
                case 99610:
                    if (str.equals("dnd")) {
                        b = 13;
                    }
                    break;
                case 116980:
                    if (str.equals("vpn")) {
                        b = 14;
                    }
                    break;
                case 3208415:
                    if (str.equals("home")) {
                        b = 3;
                    }
                    break;
                case 111574433:
                    if (str.equals("usage")) {
                        b = 8;
                    }
                    break;
                case 1346159796:
                    if (str.equals("listener")) {
                        b = 5;
                    }
                    break;
                case 1429828318:
                    if (str.equals("assistant")) {
                        b = 4;
                    }
                    break;
                case 1532224060:
                    if (str.equals("adb_wifi_boot")) {
                        b = 1;
                    }
                    break;
                case 1550962648:
                    if (str.equals("runtime")) {
                        b = 0;
                    }
                    break;
                case 1957569947:
                    if (str.equals("install")) {
                        b = 10;
                    }
                    break;
                default:
                    break;
            }
            switch (b) {
                case 0:
                    return runtimeGranted(context).isEmpty();
                case 1:
                    return AdbWifiBoot.enabled(context) && AdbWifiBoot.wifiDebuggingOn(context);
                case 2:
                    return lockTaskAllowed(context);
                case 3:
                    return HomeRole.isHeld(context);
                case 4:
                    return AssistantRole.roleHeld(context);
                case 5:
                    return listenerEnabled(context);
                case 6:
                    return accessibilityEnabled(context);
                case 7:
                    return OverlayRingService.overlayGranted(context);
                case 8:
                    return usageAccessEnabled(context);
                case 9:
                    return batteryExempt(context);
                case 10:
                    return DeviceOwnerSetup.isDeviceOwner(context) || context.getPackageManager().canRequestPackageInstalls();
                case 11:
                case 12:
                case 13:
                    return AllPermissions.specialGranted(context, item.id);
                case 14:
                    return MeshInternet.vpnConsentGranted(context);
                default:
                    return false;
            }
        } catch (Throwable th) {
            return false;
        }
    }

    public static List<String> runtimeGranted(Context context) {
        ArrayList arrayList = new ArrayList();
        for (String str : runtimePerms(context)) {
            if (context.checkSelfPermission(str) != 0) {
                arrayList.add(str);
            }
        }
        return arrayList;
    }

    public static boolean listenerEnabled(Context context) {
        try {
            String string = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
            if (string == null) {
                return false;
            }
            return string.contains(new ComponentName(context, (Class<?>) NotificationHoldService.class).flattenToString()) || string.contains(context.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean accessibilityEnabled(Context context) {
        try {
            String string = Settings.Secure.getString(context.getContentResolver(), "enabled_accessibility_services");
            if (string == null) {
                return false;
            }
            if (!string.contains(new ComponentName(context, (Class<?>) RecentsKeyService.class).flattenToString())) {
                if (!string.contains(context.getPackageName() + SharePayload.PAGE_PATH)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean usageAccessEnabled(Context context) {
        try {
            return ((AppOpsManager) context.getSystemService("appops")).checkOpNoThrow("android:get_usage_stats", Process.myUid(), context.getPackageName()) == 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean batteryExempt(Context context) {
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            return powerManager != null && powerManager.isIgnoringBatteryOptimizations(context.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean lockTaskAllowed(Context context) {
        try {
            DevicePolicyManager devicePolicyManagerDpm = dpm(context);
            return devicePolicyManagerDpm != null && devicePolicyManagerDpm.isLockTaskPermitted(context.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private static DevicePolicyManager dpm(Context context) {
        return (DevicePolicyManager) context.getSystemService("device_policy");
    }

    public static String runAutoPass(Context context, List<Item> list) {
        boolean zIsDeviceOwner = DeviceOwnerSetup.isDeviceOwner(context);
        int i = 0;
        int i2 = 0;
        for (Item item : list) {
            if (item.kind != 2) {
                i2++;
                item.outcome = runAutoItem(context, item, zIsDeviceOwner);
                if (isDone(context, item)) {
                    i++;
                }
            }
        }
        String str = i + " of " + i2 + " auto items enabled and verified" + (zIsDeviceOwner ? " as device owner." : " — Control is not device owner, so Android's own dialogs cover the rest.");
        Prefs.get(context).edit().putString(Prefs.KEY_SETUP_ENABLE_LAST, System.currentTimeMillis() + StringUtils.SPACE + str).apply();
        OwnLog.log(context, "Setup", "Enable-all pass: " + str);
        return str;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:5:0x000b  */
    private static String runAutoItem(Context context, Item item, boolean z) {
        String str = "";
        try {
            switch (item.id) {
                case "runtime":
                    return grantRuntime(context, z);
                case "adb_wifi_boot":
                    return enableAdbWifiBoot(context, z);
                case "lock_task":
                    return allowLockTask(context, z);
                case "home":
                    return setHomePreferred(context, z);
                case "listener":
                    return enableSecureList(context, z, "enabled_notification_listeners", new ComponentName(context, (Class<?>) NotificationHoldService.class), listenerEnabled(context));
                case "accessibility":
                    return enableSecureList(context, z, "enabled_accessibility_services", new ComponentName(context, (Class<?>) RecentsKeyService.class), accessibilityEnabled(context));
                case "install":
                    if (z) {
                        return "Device owner installs silently — no toggle needed.";
                    }
                    return "Needs your tap (no device owner).";
                default:
                    return "";
            }
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str = ": " + th.getMessage();
            }
            return "Refused: " + simpleName + str;
        }
    }

    private static String grantRuntime(Context context, boolean z) {
        boolean permissionGrantState;
        List<String> listRuntimeGranted = runtimeGranted(context);
        if (listRuntimeGranted.isEmpty()) {
            return "All already granted.";
        }
        if (!z) {
            return listRuntimeGranted.size() + " still need Android's Allow dialogs (no device owner).";
        }
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameComponent = AdminControl.component(context);
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (String str : listRuntimeGranted) {
            try {
                permissionGrantState = devicePolicyManagerDpm.setPermissionGrantState(componentNameComponent, context.getPackageName(), str, 1);
            } catch (Throwable th) {
                permissionGrantState = false;
            }
            if (permissionGrantState && context.checkSelfPermission(str) == 0) {
                i++;
            } else {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(shortPerm(str));
            }
        }
        List<String> listRuntimeGranted2 = runtimeGranted(context);
        if (listRuntimeGranted2.isEmpty()) {
            return "Granted " + i + " as device owner, verified.";
        }
        return "Granted " + i + "; Android refused " + listRuntimeGranted2.size() + " (" + String.valueOf(sb) + ") — grant those from the row below.";
    }

    private static String shortPerm(String str) {
        int iLastIndexOf = str.lastIndexOf(46);
        return iLastIndexOf >= 0 ? str.substring(iLastIndexOf + 1) : str;
    }

    private static String enableAdbWifiBoot(Context context, boolean z) {
        if (!z) {
            return "Needs device owner — skipped.";
        }
        try {
            AdbWifiBoot.setEnabled(context, true);
            if (AdbWifiBoot.enabled(context) && AdbWifiBoot.wifiDebuggingOn(context)) {
                return "On, verified — wireless debugging returns after reboot.";
            }
            return "Set, but wireless debugging still reads off (Wi-Fi off?) — boot re-assert is armed.";
        } catch (Throwable th) {
            return "Refused: " + th.getMessage();
        }
    }

    private static String allowLockTask(Context context, boolean z) {
        if (!z) {
            return "Needs device owner — skipped.";
        }
        if (lockTaskAllowed(context)) {
            return "Already allowed.";
        }
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameComponent = AdminControl.component(context);
        ArrayList arrayList = new ArrayList();
        try {
            String[] lockTaskPackages = devicePolicyManagerDpm.getLockTaskPackages(componentNameComponent);
            if (lockTaskPackages != null) {
                for (String str : lockTaskPackages) {
                    if (!arrayList.contains(str)) {
                        arrayList.add(str);
                    }
                }
            }
        } catch (Throwable th) {
        }
        if (!arrayList.contains(context.getPackageName())) {
            arrayList.add(context.getPackageName());
        }
        devicePolicyManagerDpm.setLockTaskPackages(componentNameComponent, (String[]) arrayList.toArray(new String[0]));
        if (lockTaskAllowed(context)) {
            return "Allowed for Control, verified.";
        }
        return "Android accepted the write but lock task still reads not permitted.";
    }

    private static String setHomePreferred(Context context, boolean z) {
        String str;
        if (HomeRole.isHeld(context)) {
            return "Already the home app.";
        }
        if (!z) {
            return "Needs your tap in Android's picker (no device owner).";
        }
        try {
            DevicePolicyManager devicePolicyManagerDpm = dpm(context);
            IntentFilter intentFilter = new IntentFilter("android.intent.action.MAIN");
            intentFilter.addCategory("android.intent.category.HOME");
            intentFilter.addCategory("android.intent.category.DEFAULT");
            devicePolicyManagerDpm.addPersistentPreferredActivity(AdminControl.component(context), intentFilter, new ComponentName(context, (Class<?>) MainActivity.class));
            if (HomeRole.isHeld(context)) {
                return "Set as home app as device owner, verified.";
            }
            return "Android accepted the write but home still reads elsewhere — the row button opens Android's picker.";
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str = ": " + th.getMessage();
            } else {
                str = "";
            }
            return "Refused: " + simpleName + str + " — the row button opens Android's picker.";
        }
    }

    private static String enableSecureList(Context context, boolean z, String str, ComponentName componentName, boolean z2) {
        String str2;
        boolean zAccessibilityEnabled;
        if (z2) {
            return "Already enabled.";
        }
        if (!z) {
            return "Needs your tap in Android Settings (no device owner).";
        }
        try {
            String strFlattenToString = componentName.flattenToString();
            String string = Settings.Secure.getString(context.getContentResolver(), str);
            if (string != null && !string.isEmpty()) {
                strFlattenToString = string.contains(strFlattenToString) ? string : string + ":" + strFlattenToString;
            }
            dpm(context).setSecureSetting(AdminControl.component(context), str, strFlattenToString);
            if ("enabled_notification_listeners".equals(str)) {
                zAccessibilityEnabled = listenerEnabled(context);
            } else {
                zAccessibilityEnabled = accessibilityEnabled(context);
            }
            if (zAccessibilityEnabled) {
                return "Enabled as device owner, verified.";
            }
            return "Android accepted the write but it still reads off — the row button opens the toggle.";
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str2 = ": " + th.getMessage();
            } else {
                str2 = "";
            }
            return "Android refused the device-owner write (" + simpleName + str2 + ") — the row button opens the toggle.";
        }
    }

    public static void autoRunIfOwner(Context context, final String str) {
        final Context applicationContext = context.getApplicationContext();
        if (DeviceOwnerSetup.isDeviceOwner(applicationContext) && AUTO_RUNNING.compareAndSet(false, true)) {
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.SetupEnableAll$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SetupEnableAll.lambda$autoRunIfOwner$0(applicationContext, str);
                }
            }, "setup-auto-pass");
            thread.setDaemon(true);
            thread.start();
        }
    }

    static /* synthetic */ void lambda$autoRunIfOwner$0(Context context, String str) {
        try {
            OwnLog.log(context, "Setup", "Automatic pass (" + str + "): " + runAutoPass(context, items(context)));
        } catch (Throwable th) {
        }
        AUTO_RUNNING.set(false);
    }
}
