/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.os.Process;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

public final class BridgeControl {
    public static final String FILTER_DNS_HOSTNAME = "dns.adguard-dns.com";
    public static final String ORIGIN_ENERGY = "ENERGY";
    public static final String ORIGIN_FILTER = "FILTER";
    public static final String ORIGIN_SMS = "SMS";
    public static final String ORIGIN_UI = "UI";
    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$");
    public static final Set<String> REFUSE_ALL = new HashSet(Arrays.asList(ProtectedOverride.OWN_PACKAGE));
    public static final Set<String> REFUSE_DESTRUCTIVE = new HashSet(Arrays.asList("com.android.providers.userdictionary"));
    public static final String[] PERMISSION_LABELS = {"Camera", "Microphone", "Precise location", "Approximate location", "Notifications", "Read SMS", "Send SMS", "Receive SMS", "Read contacts", "Write contacts", "Read calendar", "Write calendar", "Body sensors", "Read call log", "Phone state", "Phone calls", "Read images", "Read video", "Read audio", "Legacy external storage", "External content providers"};
    public static final String[] PERMISSIONS = {"android.permission.CAMERA", "android.permission.RECORD_AUDIO", "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION", "android.permission.POST_NOTIFICATIONS", "android.permission.READ_SMS", "android.permission.SEND_SMS", "android.permission.RECEIVE_SMS", "android.permission.READ_CONTACTS", "android.permission.WRITE_CONTACTS", "android.permission.READ_CALENDAR", "android.permission.WRITE_CALENDAR", "android.permission.BODY_SENSORS", "android.permission.READ_CALL_LOG", "android.permission.READ_PHONE_STATE", "android.permission.CALL_PHONE", "android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO", "android.permission.READ_MEDIA_AUDIO", "android.permission.READ_EXTERNAL_STORAGE", "android.permission.ACCESS_CONTENT_PROVIDERS_EXTERNALLY"};
    public static final String[] APP_OP_LABELS = {"Camera", "Microphone", "Precise location", "Approximate location", "Notifications", "Read SMS", "Send SMS", "Receive SMS", "Read contacts", "Read calendar", "Body sensors", "Read call log", "Phone state", "Phone calls", "Wake lock", "Monitor location", "Usage stats", "Exact alarms"};
    public static final String[] APP_OPS = {"CAMERA", "RECORD_AUDIO", "FINE_LOCATION", "COARSE_LOCATION", "POST_NOTIFICATION", "READ_SMS", "SEND_SMS", "RECEIVE_SMS", "READ_CONTACTS", "READ_CALENDAR", "BODY_SENSORS", "READ_CALL_LOG", "READ_PHONE_STATE", "CALL_PHONE", "WAKE_LOCK", "MONITOR_LOCATION", "GET_USAGE_STATS", "SCHEDULE_EXACT_ALARM"};
    public static final String[] APP_OP_MODES = {"allow", "ignore", "deny", "default", "foreground"};

    /* JADX INFO: Access modifiers changed from: private */
    interface Call {
        ShellBridgeClient.Response run();
    }

    private BridgeControl() {
    }

    public static ShellBridgeClient.Response grantPermission(final Context context, String str, final String str2, final String str3) {
        return executePackage(context, str, "GRANT_PERMISSION", str2, "permission=" + str3, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda0
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.grantPermission(context, str2, str3);
            }
        });
    }

    public static ShellBridgeClient.Response revokePermission(final Context context, String str, final String str2, final String str3) {
        return executePackage(context, str, "REVOKE_PERMISSION", str2, "permission=" + str3, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda12
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.revokePermission(context, str2, str3);
            }
        });
    }

    public static ShellBridgeClient.Response setAppOp(final Context context, String str, final String str2, final String str3, final String str4) {
        return executePackage(context, str, "SET_APP_OP", str2, "op=" + str3 + ", mode=" + str4, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda4
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.setAppOp(context, str2, str3, str4);
            }
        });
    }

    public static ShellBridgeClient.Response forceStop(final Context context, String str, final String str2) {
        if (PrivilegedHelperClient.isRunning() && validatePackage(context, str2, true) == null) {
            PrivilegedHelperClient.Result resultForceStop = PrivilegedHelperClient.forceStop(str2);
            ShellBridgeClient.Response responseHelperResponse = helperResponse(resultForceStop);
            audit(context, str, "FORCE_STOP (helper)", str2, "", responseHelperResponse);
            if (resultForceStop.ok) {
                return responseHelperResponse;
            }
        }
        return executePackage(context, str, "FORCE_STOP", str2, "", true, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda7
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.forceStop(context, str2);
            }
        });
    }

    private static ShellBridgeClient.Response helperResponse(PrivilegedHelperClient.Result result) {
        return new ShellBridgeClient.Response(result.ok, result.ok ? result.message : "", result.ok ? "" : result.message, 2000, -1, "privileged helper", 20);
    }

    public static ShellBridgeClient.Response setAppEnabled(final Context context, String str, final String str2, final boolean z) {
        if (ProtectedOverride.isOwnPackage(str2)) {
            ShellBridgeClient.Response response = new ShellBridgeClient.Response(false, "", ProtectedOverride.lockoutReason(), 0, 0, "", 0);
            audit(context, str, ProtectedOverride.OVERRIDE_OP, str2, "enabled=" + z, response);
            return response;
        }
        final boolean zOverrideApplies = ProtectedOverride.overrideApplies(str2, Prefs.get(context).getBoolean(Prefs.KEY_PROTECTED_OVERRIDE, false));
        if (!zOverrideApplies && PrivilegedHelperClient.isRunning() && validatePackage(context, str2, true) == null) {
            PrivilegedHelperClient.Result packageEnabled = PrivilegedHelperClient.setPackageEnabled(str2, z);
            ShellBridgeClient.Response responseHelperResponse = helperResponse(packageEnabled);
            audit(context, str, "SET_APP_ENABLED (helper)", str2, "enabled=" + z, responseHelperResponse);
            if (packageEnabled.ok) {
                return responseHelperResponse;
            }
        }
        return executePackage(context, str, ProtectedOverride.OVERRIDE_OP, str2, "enabled=" + z + (zOverrideApplies ? ", override=protected-disable" : ""), true, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda1
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.setAppEnabled(context, str2, z, zOverrideApplies);
            }
        });
    }

    public static void logOverrideToggle(Context context, String str, boolean z) {
        audit(context, str, "PROTECTED_OVERRIDE", "Protected packages", "override=" + (z ? BooleanUtils.ON : "off"), new ShellBridgeClient.Response(true, z ? "Protected-package override enabled." : "Protected-package override disabled.", "", 0, 0, "", 0));
    }

    public static ShellBridgeClient.Response clearAppData(final Context context, String str, final String str2) {
        return executePackage(context, str, "CLEAR_APP_DATA", str2, "", true, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda11
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.clearAppData(context, str2);
            }
        });
    }

    public static ShellBridgeClient.Response setBackgroundData(final Context context, String str, final String str2, final boolean z) {
        return executePackage(context, str, "SET_BACKGROUND_DATA", str2, "allowed=" + z, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda6
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.setBackgroundData(context, str2, z);
            }
        });
    }

    public static ShellBridgeClient.Response setDeviceIdleWhitelist(final Context context, String str, final String str2, final boolean z) {
        return executePackage(context, str, "SET_DEVICE_IDLE_WHITELIST", str2, "whitelisted=" + z, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda2
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.setDeviceIdleWhitelist(context, str2, z);
            }
        });
    }

    public static ShellBridgeClient.Response setPrivateDns(Context context, String str, String str2, String str3) {
        String str4 = "mode=" + str2 + ((str3 == null || str3.isEmpty()) ? "" : ", hostname=" + str3);
        ShellBridgeClient.Response privateDns = ShellBridgeClient.setPrivateDns(context, str2, str3);
        audit(context, str, "SET_PRIVATE_DNS", "Private DNS", str4, privateDns);
        return privateDns;
    }

    public static String trySetFilterDns(Context context, String str) {
        if (!ShellBridgeClient.ping(context).ok) {
            return "bridge off; Private DNS unchanged";
        }
        ShellBridgeClient.Response privateDns = setPrivateDns(context, str, "hostname", FILTER_DNS_HOSTNAME);
        if (privateDns.ok) {
            return "Private DNS set to dns.adguard-dns.com by the bridge";
        }
        return "Private DNS bridge write refused: " + privateDns.error;
    }

    public static ShellBridgeClient.Response setWifi(Context context, String str, boolean z) {
        ShellBridgeClient.Response wifi = ShellBridgeClient.setWifi(context, z);
        audit(context, str, "SET_WIFI", "Wi-Fi radio", "enabled=" + z, wifi);
        return wifi;
    }

    public static ShellBridgeClient.Response setMobileData(Context context, String str, boolean z) {
        ShellBridgeClient.Response mobileData = ShellBridgeClient.setMobileData(context, z);
        audit(context, str, "SET_MOBILE_DATA", "Mobile data", "enabled=" + z, mobileData);
        return mobileData;
    }

    public static ShellBridgeClient.Response setBluetooth(Context context, String str, boolean z) {
        ShellBridgeClient.Response bluetooth = ShellBridgeClient.setBluetooth(context, z);
        audit(context, str, "SET_BLUETOOTH", "Bluetooth radio", "enabled=" + z, bluetooth);
        return bluetooth;
    }

    public static ShellBridgeClient.Response setNfc(Context context, String str, boolean z) {
        ShellBridgeClient.Response nfc = ShellBridgeClient.setNfc(context, z);
        audit(context, str, "SET_NFC", "NFC radio", "enabled=" + z, nfc);
        return nfc;
    }

    public static ShellBridgeClient.Response setAirplaneMode(Context context, String str, boolean z) {
        ShellBridgeClient.Response airplaneMode = ShellBridgeClient.setAirplaneMode(context, z);
        audit(context, str, "SET_AIRPLANE_MODE", "Airplane mode", "enabled=" + z, airplaneMode);
        return airplaneMode;
    }

    public static ShellBridgeClient.Response setLauncherSetting(Context context, String str, String str2, String str3) {
        ShellBridgeClient.Response launcherSetting = ShellBridgeClient.setLauncherSetting(context, str2, str3);
        audit(context, str, ChangeJournal.OP_LAUNCHER_SETTING, str2, "value=" + str3, launcherSetting);
        return launcherSetting;
    }

    public static ShellBridgeClient.Response uninstallUser(final Context context, String str, final String str2) {
        return executePackage(context, str, "UNINSTALL_USER", str2, "user=0", true, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda3
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.uninstallUser(context, str2);
            }
        });
    }

    public static ShellBridgeClient.Response installExisting(final Context context, String str, final String str2) {
        return executePackage(context, str, "INSTALL_EXISTING", str2, "user=0", false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda9
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.installExisting(context, str2);
            }
        });
    }

    public static ShellBridgeClient.Response suspendApp(final Context context, String str, final String str2, final boolean z) {
        return executePackage(context, str, z ? "SUSPEND_APP" : "UNSUSPEND_APP", str2, "suspend=" + z, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda8
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.suspendApp(context, str2, z);
            }
        });
    }

    public static ShellBridgeClient.Response standbySet(final Context context, String str, final String str2, final String str3) {
        return executePackage(context, str, "STANDBY_SET", str2, "bucket=" + str3, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda10
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.standbySet(context, str2, str3);
            }
        });
    }

    public static ShellBridgeClient.Response runJob(final Context context, String str, final String str2, final String str3) {
        return executePackage(context, str, "RUN_JOB", str2, "jobId=" + str3, false, new Call() { // from class: app.control.launcher.BridgeControl$$ExternalSyntheticLambda5
            @Override // app.control.launcher.BridgeControl.Call
            public final ShellBridgeClient.Response run() {
                return ShellBridgeClient.runJob(context, str2, str3);
            }
        });
    }

    /* JADX WARN: Code duplicated, block: B:107:0x0247  */
    /* JADX WARN: Code duplicated, block: B:108:0x025d  */
    /* JADX WARN: Code duplicated, block: B:111:0x0273  */
    /* JADX WARN: Code duplicated, block: B:113:0x0281  */
    /* JADX WARN: Code duplicated, block: B:114:0x0284  */
    /* JADX WARN: Code duplicated, block: B:118:0x029f  */
    /* JADX WARN: Code duplicated, block: B:119:0x02a1  */
    /* JADX WARN: Code duplicated, block: B:122:0x02b5  */
    /* JADX WARN: Code duplicated, block: B:140:0x035d  */
    /* JADX WARN: Code duplicated, block: B:143:0x036b  */
    /* JADX WARN: Code duplicated, block: B:145:0x0373  */
    /* JADX WARN: Code duplicated, block: B:146:0x0376  */
    /* JADX WARN: Code duplicated, block: B:149:0x037f  */
    /* JADX WARN: Code duplicated, block: B:151:0x0391  */
    /* JADX WARN: Code duplicated, block: B:152:0x0393  */
    /* JADX WARN: Code duplicated, block: B:155:0x03ca  */
    /* JADX WARN: Code duplicated, block: B:158:0x03d2  */
    /* JADX WARN: Code duplicated, block: B:161:0x03f0  */
    /* JADX WARN: Code duplicated, block: B:162:0x0404  */
    /* JADX WARN: Code duplicated, block: B:165:0x043f  */
    /* JADX WARN: Code duplicated, block: B:167:0x0444 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:168:0x0446  */
    /* JADX WARN: Code duplicated, block: B:170:0x044c  */
    /* JADX WARN: Code duplicated, block: B:173:0x0462  */
    /* JADX WARN: Code duplicated, block: B:174:0x0464  */
    /* JADX WARN: Code duplicated, block: B:177:0x0494  */
    /* JADX WARN: Code duplicated, block: B:180:0x049c  */
    /* JADX WARN: Code duplicated, block: B:183:0x04b0  */
    /* JADX WARN: Code duplicated, block: B:184:0x04c4  */
    /* JADX WARN: Code duplicated, block: B:187:0x04ff  */
    /* JADX WARN: Code duplicated, block: B:189:0x0504  */
    /* JADX WARN: Code duplicated, block: B:191:0x050b  */
    /* JADX WARN: Code duplicated, block: B:193:0x051d  */
    /* JADX WARN: Code duplicated, block: B:194:0x051f  */
    /* JADX WARN: Code duplicated, block: B:197:0x054f  */
    /* JADX WARN: Code duplicated, block: B:204:0x0566  */
    /* JADX WARN: Code duplicated, block: B:207:0x0577  */
    /* JADX WARN: Code duplicated, block: B:208:0x058b  */
    /* JADX WARN: Code duplicated, block: B:211:0x05c6  */
    /* JADX WARN: Code duplicated, block: B:215:0x05d2  */
    /* JADX WARN: Code duplicated, block: B:216:0x05d8  */
    public static ShellBridgeClient.Response launchActivity(Context context, String str, String str2, String str3) {
        Exception e = null; // M1: jadx dropped catch-variable declaration
        ActivityInfo activityInfo;
        String str4;
        ActivityInfo activityInfo2 = null; // M2 outer-catch road
        boolean z;
        String str5;
        String str6;
        boolean z2;
        boolean z3;
        String str7;
        String str8;
        String str9;
        ShellBridgeClient.Response responseLaunchActivity;
        String str10;
        ShellBridgeClient.Response responseShortcutRoad;
        String str11;
        ShellBridgeClient.Response responseDirectRoad;
        String str12;
        PrivilegedHelperClient.Result resultMoveTaskToFront;
        ShellBridgeClient.Response responseHelperResponse;
        String str13;
        PrivilegedHelperClient.Result resultStartActivityRunAs;
        ShellBridgeClient.Response responseHelperResponse2;
        String str14;
        PrivilegedHelperClient.Result resultStartActivity;
        ShellBridgeClient.Response responseHelperResponse3;
        String str15;
        PrivilegedHelperClient.Result resultStart;
        boolean z4;
        boolean permissionGrantState = false; // M2 catch road
        String str16;
        String str17 = ""; // M2 already-granted road
        boolean z5;
        ShellBridgeClient.Response responseGrantPermission;
        String str18;
        String str19;
        String strResolveClassName = BridgeOps.resolveClassName(str2, str3);
        StringBuilder sb = new StringBuilder();
        try {
            activityInfo = context.getPackageManager().getActivityInfo(new ComponentName(str2, strResolveClassName), 512);
            try {
                context.getPackageManager().getApplicationInfo(str2, 0);
                activityInfo2 = activityInfo;
            } catch (Exception eM1) { e = eM1;
                e = e;
                StringBuilder sbAppend = sb.append("Lookup: ").append(e.getClass().getSimpleName());
                if (e.getMessage() != null) {
                    str4 = ": " + e.getMessage();
                } else {
                    str4 = "";
                }
                sbAppend.append(str4).append(StringUtils.LF);
                activityInfo2 = activityInfo;
            }
        } catch (Exception e2) {
            e = e2;
            activityInfo = null;
        }
        if (activityInfo2 == null || !activityInfo2.exported) {
            z = false;
        } else {
            z = true;
        }
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(context, str2);
        boolean z6 = installedAppTruthOf.debuggable;
        sb.append(installedAppTruthOf.line(str2)).append(StringUtils.LF);
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            ComponentName componentNameComponent = AdminControl.component(context);
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName()) && devicePolicyManager.isPackageSuspended(componentNameComponent, str2)) {
                String[] packagesSuspended = devicePolicyManager.setPackagesSuspended(componentNameComponent, new String[]{str2}, false);
                StringBuilder sbAppend2 = sb.append("Precondition — unsuspend (device owner): ").append(devicePolicyManager.isPackageSuspended(componentNameComponent, str2) ? "REFUSED, still suspended" : "unsuspended " + str2);
                if (packagesSuspended == null || packagesSuspended.length <= 0) {
                    str19 = "";
                } else {
                    str19 = " (failed: " + Arrays.toString(packagesSuspended) + ")";
                }
                sbAppend2.append(str19).append(StringUtils.LF);
            }
        } catch (Exception e3) {
            StringBuilder sbAppend3 = sb.append("Precondition — unsuspend check: ").append(e3.getClass().getSimpleName());
            if (e3.getMessage() != null) {
                str5 = ": " + e3.getMessage();
            } else {
                str5 = "";
            }
            sbAppend3.append(str5).append(StringUtils.LF);
        }
        boolean z7 = (activityInfo2 == null || activityInfo2.enabled) ? false : true;
        if (!z7) {
            try {
                int componentEnabledSetting = context.getPackageManager().getComponentEnabledSetting(new ComponentName(str2, strResolveClassName));
                z7 = componentEnabledSetting == 2 || componentEnabledSetting == 3;
            } catch (Exception e4) {
            }
        }
        if (!z7) {
            str6 = "class=";
            z2 = false;
        } else {
            if (!PrivilegedHelperClient.isRunning()) {
                PrivilegedHelperClient.start(context);
            }
            PrivilegedHelperClient.Result componentEnabled = PrivilegedHelperClient.setComponentEnabled(str2, strResolveClassName, true);
            sb.append("Precondition — enable component (helper): ").append(componentEnabled.ok ? "enabled" : "REFUSED").append(" — ").append(componentEnabled.message).append(StringUtils.LF);
            str6 = "class=";
            z2 = false;
            audit(context, str, "LAUNCH_ENABLE_COMPONENT", str2, "class=" + strResolveClassName, helperResponse(componentEnabled));
        }
        String str20 = activityInfo2 != null ? activityInfo2.permission : null;
        boolean z8 = (str20 == null || str20.isEmpty() || context.checkSelfPermission(str20) == 0) ? true : z2;
        if (!z8 && isGrantable(context, str20)) {
            try {
                DevicePolicyManager devicePolicyManager2 = (DevicePolicyManager) context.getSystemService("device_policy");
                if (devicePolicyManager2 == null || !devicePolicyManager2.isDeviceOwnerApp(context.getPackageName())) {
                    z4 = true;
                    permissionGrantState = z2;
                    str17 = "";
                } else {
                    z4 = true;
                    try {
                        permissionGrantState = devicePolicyManager2.setPermissionGrantState(AdminControl.component(context), context.getPackageName(), str20, 1);
                        try {
                            str17 = "device-owner grant returned " + permissionGrantState;
                        } catch (Exception e5) {
                            e = e5;
                            String simpleName = e.getClass().getSimpleName();
                            if (e.getMessage() != null) {
                                str16 = ": " + e.getMessage();
                            } else {
                                str16 = "";
                            }
                            str17 = simpleName + str16;
                        }
                    } catch (Exception e6) {
                        e = e6;
                        permissionGrantState = z2;
                        String simpleName2 = e.getClass().getSimpleName();
                        if (e.getMessage() != null) {
                            str16 = ": " + e.getMessage();
                        } else {
                            str16 = "";
                        }
                        str17 = simpleName2 + str16;
                        if (!permissionGrantState) {
                            responseGrantPermission = ShellBridgeClient.grantPermission(context, context.getPackageName(), str20);
                            boolean z9 = responseGrantPermission.ok;
                            if (responseGrantPermission.ok) {
                                str18 = responseGrantPermission.text;
                            } else {
                                str18 = responseGrantPermission.error;
                            }
                            str17 = "bridge pm grant: " + str18;
                        }
                        if (context.checkSelfPermission(str20) == 0) {
                            z5 = z4;
                        } else {
                            z5 = z2;
                        }
                        sb.append("Precondition — grant guard permission ").append(str20).append(" to Control: ").append(z5 ? "granted" : "REFUSED").append(" — ").append(str17).append(StringUtils.LF);
                        z3 = z5;
                        if (!z) {
                            str7 = str2;
                            str8 = str6;
                        } else {
                            str7 = str2;
                            str8 = str6;
                        }
                        if (!PrivilegedHelperClient.isRunning()) {
                            resultStart = PrivilegedHelperClient.start(context);
                            if (resultStart.ok) {
                                str9 = "";
                            } else {
                                str9 = resultStart.message;
                            }
                        } else {
                            str9 = "";
                        }
                        if (PrivilegedHelperClient.isRunning()) {
                            resultStartActivity = PrivilegedHelperClient.startActivity(str7, strResolveClassName);
                            responseHelperResponse3 = helperResponse(resultStartActivity);
                            StringBuilder sbAppend4 = sb.append("Road — privileged helper startActivityAsUser (shell uid 2000): ");
                            if (resultStartActivity.ok) {
                                str15 = "OK — ";
                            } else {
                                str15 = "REFUSED — ";
                            }
                            sbAppend4.append(str15).append(resultStartActivity.message).append(StringUtils.LF);
                            audit(context, str, "LAUNCH_ACTIVITY (helper)", str2, str8 + strResolveClassName, responseHelperResponse3);
                            if (resultStartActivity.ok) {
                                return finish(sb, responseHelperResponse3);
                            }
                        } else {
                            sb.append("Road — privileged helper: NOT RUNNING — ").append(str9).append(StringUtils.LF);
                        }
                        responseLaunchActivity = ShellBridgeClient.launchActivity(context, str7, strResolveClassName);
                        StringBuilder sbAppend5 = sb.append("Road — bridge `am start` (shell): ");
                        if (responseLaunchActivity.ok) {
                            str10 = "OK — " + responseLaunchActivity.text;
                        } else {
                            str10 = "REFUSED — " + responseLaunchActivity.error;
                        }
                        sbAppend5.append(str10).append(StringUtils.LF);
                        audit(context, str, "LAUNCH_ACTIVITY (bridge)", str2, str8 + strResolveClassName, responseLaunchActivity);
                        if (responseLaunchActivity.ok) {
                            return finish(sb, responseLaunchActivity);
                        }
                        if (z6) {
                            if (!PrivilegedHelperClient.isRunning()) {
                                PrivilegedHelperClient.start(context);
                            }
                            resultStartActivityRunAs = PrivilegedHelperClient.startActivityRunAs(str7, strResolveClassName);
                            responseHelperResponse2 = helperResponse(resultStartActivityRunAs);
                            StringBuilder sbAppend6 = sb.append("Road — run-as (debuggable app, own uid): ");
                            if (resultStartActivityRunAs.ok) {
                                str14 = "OK — ";
                            } else {
                                str14 = "REFUSED — ";
                            }
                            sbAppend6.append(str14).append(resultStartActivityRunAs.message).append(StringUtils.LF);
                            audit(context, str, "LAUNCH_ACTIVITY (run-as)", str2, str8 + strResolveClassName, responseHelperResponse2);
                            if (resultStartActivityRunAs.ok) {
                                return finish(sb, responseHelperResponse2);
                            }
                        } else {
                            sb.append("Road — run-as: SKIPPED, installed copy is not debuggable (FLAG_DEBUGGABLE=false; run-as refuses release apps). Make it debuggable + repackage and swap-install the modified copy first.\n");
                        }
                        responseShortcutRoad = shortcutRoad(context, str7, strResolveClassName);
                        StringBuilder sbAppend7 = sb.append("Road — launcher shortcut (home role): ");
                        if (responseShortcutRoad.ok) {
                            str11 = "OK — " + responseShortcutRoad.text;
                        } else {
                            str11 = "REFUSED — " + responseShortcutRoad.error;
                        }
                        sbAppend7.append(str11).append(StringUtils.LF);
                        audit(context, str, "LAUNCH_ACTIVITY (shortcut)", str2, str8 + strResolveClassName, responseShortcutRoad);
                        if (responseShortcutRoad.ok) {
                            return finish(sb, responseShortcutRoad);
                        }
                        if (PrivilegedHelperClient.isRunning()) {
                            resultMoveTaskToFront = PrivilegedHelperClient.moveTaskToFront(str7, strResolveClassName);
                            responseHelperResponse = helperResponse(resultMoveTaskToFront);
                            StringBuilder sbAppend8 = sb.append("Road — existing recents task (shell): ");
                            if (resultMoveTaskToFront.ok) {
                                str13 = "OK — ";
                            } else {
                                str13 = "REFUSED — ";
                            }
                            sbAppend8.append(str13).append(resultMoveTaskToFront.message).append(StringUtils.LF);
                            audit(context, str, "LAUNCH_ACTIVITY (task)", str2, str8 + strResolveClassName, responseHelperResponse);
                            if (resultMoveTaskToFront.ok) {
                                return finish(sb, responseHelperResponse);
                            }
                        }
                        if (!z) {
                            responseDirectRoad = directRoad(context, str7, strResolveClassName);
                            StringBuilder sbAppend9 = sb.append("Road — direct (Control identity): ");
                            if (responseDirectRoad.ok) {
                                str12 = "OK — " + responseDirectRoad.text;
                            } else {
                                str12 = "REFUSED — " + responseDirectRoad.error;
                            }
                            sbAppend9.append(str12).append(StringUtils.LF);
                            audit(context, str, "LAUNCH_ACTIVITY (direct)", str2, str8 + strResolveClassName, responseDirectRoad);
                            if (responseDirectRoad.ok) {
                                return finish(sb, responseDirectRoad);
                            }
                        } else {
                            responseDirectRoad = directRoad(context, str7, strResolveClassName);
                            StringBuilder sbAppend10 = sb.append("Road — direct (Control identity): ");
                            if (responseDirectRoad.ok) {
                                str12 = "OK — " + responseDirectRoad.text;
                            } else {
                                str12 = "REFUSED — " + responseDirectRoad.error;
                            }
                            sbAppend10.append(str12).append(StringUtils.LF);
                            audit(context, str, "LAUNCH_ACTIVITY (direct)", str2, str8 + strResolveClassName, responseDirectRoad);
                            if (responseDirectRoad.ok) {
                                return finish(sb, responseDirectRoad);
                            }
                        }
                        sb.append("Verdict: every road available without root refused. ");
                        if (!z) {
                            sb.append("This activity is non-exported; shell lacks START_ANY_ACTIVITY (signature-level), device owner grants no activity-start power, and accessibility/assistant/companion roles do not bypass the exported check. Only the owning app, the system, or root can start it — unless it becomes debuggable, gains a shortcut, or is already in a recents task.");
                        } else {
                            sb.append("See each road's exact words above.");
                        }
                        return new ShellBridgeClient.Response(false, "", sb.toString().trim(), 2000, -1, "launch roads", 20);
                    }
                }
            } catch (Exception e7) {
                e = e7;
                z4 = true;
            }
            if (!permissionGrantState) {
                responseGrantPermission = ShellBridgeClient.grantPermission(context, context.getPackageName(), str20);
                boolean z10 = responseGrantPermission.ok;
                if (responseGrantPermission.ok) {
                    str18 = responseGrantPermission.text;
                } else {
                    str18 = responseGrantPermission.error;
                }
                str17 = "bridge pm grant: " + str18;
            }
            if (context.checkSelfPermission(str20) == 0) {
                z5 = z4;
            } else {
                z5 = z2;
            }
            sb.append("Precondition — grant guard permission ").append(str20).append(" to Control: ").append(z5 ? "granted" : "REFUSED").append(" — ").append(str17).append(StringUtils.LF);
            z3 = z5;
        } else {
            if (!z8) {
                sb.append("Precondition — guard permission ").append(str20).append(" not held and not grantable (signature-level).\n");
            }
            z3 = z8;
        }
        if (!z && z3 && ORIGIN_UI.equals(str)) {
            ShellBridgeClient.Response responseDirectRoad2 = directRoad(context, str2, strResolveClassName);
            sb.append("Road — direct (Control identity): ").append(responseDirectRoad2.ok ? "OK — " + responseDirectRoad2.text : "REFUSED — " + responseDirectRoad2.error).append(StringUtils.LF);
            String str21 = str6;
            str8 = str21;
            str7 = str2;
            audit(context, str, "LAUNCH_ACTIVITY (direct)", str2, str21 + strResolveClassName, responseDirectRoad2);
            if (responseDirectRoad2.ok) {
                return finish(sb, responseDirectRoad2);
            }
        } else {
            str7 = str2;
            str8 = str6;
        }
        if (!PrivilegedHelperClient.isRunning()) {
            resultStart = PrivilegedHelperClient.start(context);
            if (resultStart.ok) {
                str9 = resultStart.message;
            } else {
                str9 = "";
            }
        } else {
            str9 = "";
        }
        if (PrivilegedHelperClient.isRunning()) {
            resultStartActivity = PrivilegedHelperClient.startActivity(str7, strResolveClassName);
            responseHelperResponse3 = helperResponse(resultStartActivity);
            StringBuilder sbAppend11 = sb.append("Road — privileged helper startActivityAsUser (shell uid 2000): ");
            if (resultStartActivity.ok) {
                str15 = "OK — ";
            } else {
                str15 = "REFUSED — ";
            }
            sbAppend11.append(str15).append(resultStartActivity.message).append(StringUtils.LF);
            audit(context, str, "LAUNCH_ACTIVITY (helper)", str2, str8 + strResolveClassName, responseHelperResponse3);
            if (resultStartActivity.ok) {
                return finish(sb, responseHelperResponse3);
            }
        } else {
            sb.append("Road — privileged helper: NOT RUNNING — ").append(str9).append(StringUtils.LF);
        }
        responseLaunchActivity = ShellBridgeClient.launchActivity(context, str7, strResolveClassName);
        StringBuilder sbAppend12 = sb.append("Road — bridge `am start` (shell): ");
        if (responseLaunchActivity.ok) {
            str10 = "OK — " + responseLaunchActivity.text;
        } else {
            str10 = "REFUSED — " + responseLaunchActivity.error;
        }
        sbAppend12.append(str10).append(StringUtils.LF);
        audit(context, str, "LAUNCH_ACTIVITY (bridge)", str2, str8 + strResolveClassName, responseLaunchActivity);
        if (responseLaunchActivity.ok) {
            return finish(sb, responseLaunchActivity);
        }
        if (z6) {
            if (!PrivilegedHelperClient.isRunning()) {
                PrivilegedHelperClient.start(context);
            }
            resultStartActivityRunAs = PrivilegedHelperClient.startActivityRunAs(str7, strResolveClassName);
            responseHelperResponse2 = helperResponse(resultStartActivityRunAs);
            StringBuilder sbAppend13 = sb.append("Road — run-as (debuggable app, own uid): ");
            if (resultStartActivityRunAs.ok) {
                str14 = "OK — ";
            } else {
                str14 = "REFUSED — ";
            }
            sbAppend13.append(str14).append(resultStartActivityRunAs.message).append(StringUtils.LF);
            audit(context, str, "LAUNCH_ACTIVITY (run-as)", str2, str8 + strResolveClassName, responseHelperResponse2);
            if (resultStartActivityRunAs.ok) {
                return finish(sb, responseHelperResponse2);
            }
        } else {
            sb.append("Road — run-as: SKIPPED, installed copy is not debuggable (FLAG_DEBUGGABLE=false; run-as refuses release apps). Make it debuggable + repackage and swap-install the modified copy first.\n");
        }
        responseShortcutRoad = shortcutRoad(context, str7, strResolveClassName);
        StringBuilder sbAppend14 = sb.append("Road — launcher shortcut (home role): ");
        if (responseShortcutRoad.ok) {
            str11 = "OK — " + responseShortcutRoad.text;
        } else {
            str11 = "REFUSED — " + responseShortcutRoad.error;
        }
        sbAppend14.append(str11).append(StringUtils.LF);
        audit(context, str, "LAUNCH_ACTIVITY (shortcut)", str2, str8 + strResolveClassName, responseShortcutRoad);
        if (responseShortcutRoad.ok) {
            return finish(sb, responseShortcutRoad);
        }
        if (PrivilegedHelperClient.isRunning()) {
            resultMoveTaskToFront = PrivilegedHelperClient.moveTaskToFront(str7, strResolveClassName);
            responseHelperResponse = helperResponse(resultMoveTaskToFront);
            StringBuilder sbAppend15 = sb.append("Road — existing recents task (shell): ");
            if (resultMoveTaskToFront.ok) {
                str13 = "OK — ";
            } else {
                str13 = "REFUSED — ";
            }
            sbAppend15.append(str13).append(resultMoveTaskToFront.message).append(StringUtils.LF);
            audit(context, str, "LAUNCH_ACTIVITY (task)", str2, str8 + strResolveClassName, responseHelperResponse);
            if (resultMoveTaskToFront.ok) {
                return finish(sb, responseHelperResponse);
            }
        }
        if (!z && z3) {
            if (!ORIGIN_UI.equals(str)) {
            }
            sb.append("Verdict: every road available without root refused. ");
            if (!z) {
                sb.append("This activity is non-exported; shell lacks START_ANY_ACTIVITY (signature-level), device owner grants no activity-start power, and accessibility/assistant/companion roles do not bypass the exported check. Only the owning app, the system, or root can start it — unless it becomes debuggable, gains a shortcut, or is already in a recents task.");
            } else {
                sb.append("See each road's exact words above.");
            }
            return new ShellBridgeClient.Response(false, "", sb.toString().trim(), 2000, -1, "launch roads", 20);
        }
        responseDirectRoad = directRoad(context, str7, strResolveClassName);
        StringBuilder sbAppend16 = sb.append("Road — direct (Control identity): ");
        if (responseDirectRoad.ok) {
            str12 = "OK — " + responseDirectRoad.text;
        } else {
            str12 = "REFUSED — " + responseDirectRoad.error;
        }
        sbAppend16.append(str12).append(StringUtils.LF);
        audit(context, str, "LAUNCH_ACTIVITY (direct)", str2, str8 + strResolveClassName, responseDirectRoad);
        if (responseDirectRoad.ok) {
            return finish(sb, responseDirectRoad);
        }
        sb.append("Verdict: every road available without root refused. ");
        if (!z) {
            sb.append("This activity is non-exported; shell lacks START_ANY_ACTIVITY (signature-level), device owner grants no activity-start power, and accessibility/assistant/companion roles do not bypass the exported check. Only the owning app, the system, or root can start it — unless it becomes debuggable, gains a shortcut, or is already in a recents task.");
        } else {
            sb.append("See each road's exact words above.");
        }
        return new ShellBridgeClient.Response(false, "", sb.toString().trim(), 2000, -1, "launch roads", 20);
    }

    private static ShellBridgeClient.Response finish(StringBuilder sb, ShellBridgeClient.Response response) {
        return new ShellBridgeClient.Response(true, sb.toString().trim(), "", response.bridgeUid, response.bridgePid, response.transport, response.bridgeVersion);
    }

    private static boolean isGrantable(Context context, String str) {
        try {
            return (context.getPackageManager().getPermissionInfo(str, 0).protectionLevel & 15) == 1;
        } catch (Exception e) {
            return false;
        }
    }

    private static ShellBridgeClient.Response directRoad(Context context, String str, String str2) {
        String str3;
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(str, str2));
        intent.addFlags(268435456);
        try {
            context.startActivity(intent);
            return new ShellBridgeClient.Response(true, "started " + str + SharePayload.PAGE_PATH + str2, "", -1, -1, "direct", 20);
        } catch (Exception e) {
            String simpleName = e.getClass().getSimpleName();
            if (e.getMessage() != null) {
                str3 = ": " + e.getMessage();
            } else {
                str3 = "";
            }
            return new ShellBridgeClient.Response(false, "", simpleName + str3, -1, -1, "direct", 20);
        }
    }

    private static ShellBridgeClient.Response shortcutRoad(Context context, String str, String str2) {
        ComponentName component;
        try {
            LauncherApps launcherApps = (LauncherApps) context.getSystemService("launcherapps");
            if (launcherApps != null && launcherApps.hasShortcutHostPermission()) {
                LauncherApps.ShortcutQuery shortcutQuery = new LauncherApps.ShortcutQuery();
                shortcutQuery.setPackage(str);
                shortcutQuery.setQueryFlags(27);
                List<ShortcutInfo> shortcuts = launcherApps.getShortcuts(shortcutQuery, Process.myUserHandle());
                if (shortcuts != null && !shortcuts.isEmpty()) {
                    for (ShortcutInfo shortcutInfo : shortcuts) {
                        Intent intent = shortcutInfo.getIntent();
                        if (intent == null) {
                            component = null;
                        } else {
                            component = intent.getComponent();
                        }
                        if (component != null && str.equals(component.getPackageName()) && str2.equals(component.getClassName())) {
                            launcherApps.startShortcut(shortcutInfo, null, null);
                            return new ShellBridgeClient.Response(true, "started via shortcut \"" + String.valueOf(shortcutInfo.getShortLabel()) + "\" (" + shortcutInfo.getId() + ")", "", -1, -1, "shortcut", 20);
                        }
                    }
                    return new ShellBridgeClient.Response(false, "", shortcuts.size() + " shortcut(s) checked, none targets " + str2 + ".", -1, -1, "shortcut", 20);
                }
                return new ShellBridgeClient.Response(false, "", str + " publishes no launcher shortcuts.", -1, -1, "shortcut", 20);
            }
            return new ShellBridgeClient.Response(false, "", "Control does not hold shortcut-host (home role) permission.", -1, -1, "shortcut", 20);
        } catch (Exception e) {
            return new ShellBridgeClient.Response(false, "", e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : ""), -1, -1, "shortcut", 20);
        }
    }

    public static PrivilegedHelperClient.Result startHelper(Context context, String str) {
        PrivilegedHelperClient.Result resultStart = PrivilegedHelperClient.start(context);
        audit(context, str, "START_HELPER", "privileged helper", "", new ShellBridgeClient.Response(resultStart.ok, resultStart.ok ? resultStart.message : "", resultStart.ok ? "" : resultStart.message, 2000, -1, "privileged helper", 20));
        return resultStart;
    }

    public static ShellBridgeClient.Response setComponentEnabled(Context context, String str, String str2, String str3, boolean z) {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(context);
        }
        ShellBridgeClient.Response responseHelperResponse = helperResponse(PrivilegedHelperClient.setComponentEnabled(str2, str3, z));
        audit(context, str, "SET_COMPONENT_ENABLED (helper)", str2, "class=" + str3 + ", enabled=" + z, responseHelperResponse);
        return responseHelperResponse;
    }

    public static PrivilegedHelperClient.Result dbProbe(Context context, String str, String str2) {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(context);
        }
        PrivilegedHelperClient.Result resultDbProbe = PrivilegedHelperClient.dbProbe(str2);
        audit(context, str, "DB_PROBE (helper)", str2, "", helperResponse(resultDbProbe));
        return resultDbProbe;
    }

    public static PrivilegedHelperClient.Result dbCopy(Context context, String str, String str2, String str3, String str4) {
        PrivilegedHelperClient.Result resultDbCopy = PrivilegedHelperClient.dbCopy(str2, str3, str4);
        audit(context, str, "DB_COPY (helper)", str2, "kind=" + str3 + ", name=" + str4, helperResponse(resultDbCopy));
        return resultDbCopy;
    }

    public static ShellBridgeClient.Response installApk(Context context, String str, String str2, String str3) {
        ShellBridgeClient.Response responseInstallApk = ShellBridgeClient.installApk(context, str2);
        if (str3 == null) {
            str3 = "(staged APK)";
        }
        audit(context, str, "INSTALL_APK", str3, "staged install", responseInstallApk);
        return responseInstallApk;
    }

    public static ShellBridgeClient.Response installMultiple(Context context, String str, List<String> list, String str2) {
        ShellBridgeClient.Response responseInstallMultiple = ShellBridgeClient.installMultiple(context, list);
        if (str2 == null) {
            str2 = "(staged APKs)";
        }
        audit(context, str, "INSTALL_MULTIPLE", str2, list.size() + " APKs in one session", responseInstallMultiple);
        return responseInstallMultiple;
    }

    public static ShellBridgeClient.Response trimCaches(Context context, String str) {
        ShellBridgeClient.Response responseTrimCaches = ShellBridgeClient.trimCaches(context);
        audit(context, str, "TRIM_CACHES", "all apps", "target=1GB", responseTrimCaches);
        return responseTrimCaches;
    }

    public static ShellBridgeClient.Response wmSetSize(Context context, String str, int i, int i2) {
        ShellBridgeClient.Response responseWmSetSize = ShellBridgeClient.wmSetSize(context, i, i2);
        audit(context, str, "WM_SET_SIZE", "display", "size=" + i + "x" + i2, responseWmSetSize);
        return responseWmSetSize;
    }

    public static ShellBridgeClient.Response wmSetDensity(Context context, String str, int i) {
        ShellBridgeClient.Response responseWmSetDensity = ShellBridgeClient.wmSetDensity(context, i);
        audit(context, str, "WM_SET_DENSITY", "display", "density=" + i, responseWmSetDensity);
        return responseWmSetDensity;
    }

    public static ShellBridgeClient.Response wmSetOverscan(Context context, String str, int i, int i2, int i3, int i4) {
        ShellBridgeClient.Response responseWmSetOverscan = ShellBridgeClient.wmSetOverscan(context, i, i2, i3, i4);
        audit(context, str, "WM_SET_OVERSCAN", "display", "overscan=" + i + "," + i2 + "," + i3 + "," + i4, responseWmSetOverscan);
        return responseWmSetOverscan;
    }

    public static ShellBridgeClient.Response settingPut(Context context, String str, String str2, String str3, String str4) {
        ShellBridgeClient.Response response = ShellBridgeClient.settingPut(context, str2, str3, str4);
        audit(context, str, ChangeJournal.OP_SETTING_PUT, str2 + SharePayload.PAGE_PATH + str3, "value=" + str4, response);
        return response;
    }

    public static ShellBridgeClient.Response nightSet(Context context, String str, String str2) {
        ShellBridgeClient.Response responseNightSet = ShellBridgeClient.nightSet(context, str2);
        audit(context, str, "NIGHT_SET", "night mode", "mode=" + str2, responseNightSet);
        return responseNightSet;
    }

    public static ShellBridgeClient.Response inputKey(Context context, String str, int i, String str2) {
        ShellBridgeClient.Response responseInputKey = ShellBridgeClient.inputKey(context, i);
        audit(context, str, "INPUT_KEY", "key event", "key=" + str2, responseInputKey);
        return responseInputKey;
    }

    public static ShellBridgeClient.Response inputShiftEnter(Context context, String str) {
        ShellBridgeClient.Response responseInputShiftEnter = ShellBridgeClient.inputShiftEnter(context);
        audit(context, str, "INPUT_KEY", "key event", "key=Shift+Enter", responseInputShiftEnter);
        return responseInputShiftEnter;
    }

    public static ShellBridgeClient.Response inputTap(Context context, String str, int i, int i2) {
        ShellBridgeClient.Response responseInputTap = ShellBridgeClient.inputTap(context, i, i2);
        audit(context, str, "INPUT_TAP", "touch", "at=" + i + "," + i2, responseInputTap);
        return responseInputTap;
    }

    public static ShellBridgeClient.Response inputSwipe(Context context, String str, int i, int i2, int i3, int i4, int i5) {
        ShellBridgeClient.Response responseInputSwipe = ShellBridgeClient.inputSwipe(context, i, i2, i3, i4, i5);
        audit(context, str, "INPUT_SWIPE", "touch", "from=" + i + "," + i2 + " to=" + i3 + "," + i4 + " ms=" + i5, responseInputSwipe);
        return responseInputSwipe;
    }

    public static ShellBridgeClient.Response inputText(Context context, String str, String str2) {
        ShellBridgeClient.Response responseInputText = ShellBridgeClient.inputText(context, str2);
        audit(context, str, "INPUT_TEXT", "text entry", "length=" + (str2 == null ? 0 : str2.length()), responseInputText);
        return responseInputText;
    }

    public static ShellBridgeClient.Response screenshot(Context context, String str) {
        ShellBridgeClient.Response responseScreenshot = ShellBridgeClient.screenshot(context);
        audit(context, str, "SCREENSHOT", "screen", "", responseScreenshot);
        return responseScreenshot;
    }

    public static ShellBridgeClient.Response screenrecordStart(Context context, String str, int i) {
        ShellBridgeClient.Response responseScreenrecordStart = ShellBridgeClient.screenrecordStart(context, i);
        audit(context, str, "SCREENRECORD_START", "screen recording", "seconds=" + i, responseScreenrecordStart);
        return responseScreenrecordStart;
    }

    public static ShellBridgeClient.Response screenrecordStop(Context context, String str) {
        ShellBridgeClient.Response responseScreenrecordStop = ShellBridgeClient.screenrecordStop(context);
        audit(context, str, "SCREENRECORD_STOP", "screen recording", "", responseScreenrecordStop);
        return responseScreenrecordStop;
    }

    public static ShellBridgeClient.Response bugreportStart(Context context, String str) {
        ShellBridgeClient.Response responseBugreportStart = ShellBridgeClient.bugreportStart(context);
        audit(context, str, "BUGREPORT_START", "bugreport", "", responseBugreportStart);
        return responseBugreportStart;
    }

    public static ShellBridgeClient.Response bugreportStop(Context context, String str) {
        ShellBridgeClient.Response responseBugreportStop = ShellBridgeClient.bugreportStop(context);
        audit(context, str, "BUGREPORT_STOP", "bugreport", "", responseBugreportStop);
        return responseBugreportStop;
    }

    public static ShellBridgeClient.Response doze(Context context, String str, String str2) {
        ShellBridgeClient.Response responseDoze = ShellBridgeClient.doze(context, str2);
        audit(context, str, "DOZE", "device idle", "action=" + str2, responseDoze);
        return responseDoze;
    }

    public static ShellBridgeClient.Response batterySetLevel(Context context, String str, int i) {
        ShellBridgeClient.Response responseBatterySetLevel = ShellBridgeClient.batterySetLevel(context, i);
        audit(context, str, "BATTERY_SET_LEVEL", SceneStats.BATTERY, "level=" + i, responseBatterySetLevel);
        return responseBatterySetLevel;
    }

    public static ShellBridgeClient.Response batteryUnplug(Context context, String str) {
        ShellBridgeClient.Response responseBatteryUnplug = ShellBridgeClient.batteryUnplug(context);
        audit(context, str, "BATTERY_UNPLUG", SceneStats.BATTERY, "", responseBatteryUnplug);
        return responseBatteryUnplug;
    }

    public static ShellBridgeClient.Response batteryReset(Context context, String str) {
        ShellBridgeClient.Response responseBatteryReset = ShellBridgeClient.batteryReset(context);
        audit(context, str, "BATTERY_RESET", SceneStats.BATTERY, "", responseBatteryReset);
        return responseBatteryReset;
    }

    public static ShellBridgeClient.Response deviceConfigPut(Context context, String str, String str2, String str3, String str4) {
        ShellBridgeClient.Response responseDeviceConfigPut = ShellBridgeClient.deviceConfigPut(context, str2, str3, str4);
        audit(context, str, ChangeJournal.OP_DEVICE_CONFIG_PUT, str2 + SharePayload.PAGE_PATH + str3, "value=" + str4, responseDeviceConfigPut);
        return responseDeviceConfigPut;
    }

    public static ShellBridgeClient.Response wifiForget(Context context, String str, String str2, String str3) {
        ShellBridgeClient.Response responseWifiForget = ShellBridgeClient.wifiForget(context, str2);
        if (str3 == null) {
            str3 = "network " + str2;
        }
        audit(context, str, "WIFI_FORGET", str3, "networkId=" + str2, responseWifiForget);
        return responseWifiForget;
    }

    public static ShellBridgeClient.Response userCreate(Context context, String str, String str2) {
        ShellBridgeClient.Response responseUserCreate = ShellBridgeClient.userCreate(context, str2);
        audit(context, str, "USER_CREATE", "user", "name=" + str2, responseUserCreate);
        return responseUserCreate;
    }

    public static ShellBridgeClient.Response userRemove(Context context, String str, int i, String str2) {
        ShellBridgeClient.Response responseUserRemove = ShellBridgeClient.userRemove(context, i);
        String str3 = "user " + i;
        if (str2 == null) {
            str2 = "";
        }
        audit(context, str, "USER_REMOVE", str3, "name=" + str2, responseUserRemove);
        return responseUserRemove;
    }

    public static ShellBridgeClient.Response stopBridge(Context context, String str) {
        ShellBridgeClient.Response responseStopBridge = ShellBridgeClient.stopBridge(context);
        audit(context, str, "STOP_BRIDGE", "Control shell bridge", "", responseStopBridge);
        if (responseStopBridge.ok) {
            Prefs.get(context).edit().putString(Prefs.KEY_BRIDGE_STATE, "off — turned off from Control settings").apply();
        }
        return responseStopBridge;
    }

    private static ShellBridgeClient.Response executePackage(Context context, String str, String str2, String str3, String str4, boolean z, Call call) {
        validatePackage(context, str3, z);
        ShellBridgeClient.Response responseRun = call.run();
        audit(context, str, str2, str3, str4, responseRun);
        return responseRun;
    }

    private static String validatePackage(Context context, String str, boolean z) {
        if (str == null || !PACKAGE_PATTERN.matcher(str).matches()) {
            return "Refused by Control: invalid package name.";
        }
        try {
            context.getPackageManager().getApplicationInfo(str, 0);
            return null;
        } catch (PackageManager.NameNotFoundException e) {
            return "Refused by Control: " + str + " is not installed.";
        } catch (Exception e2) {
            return "Refused by Control: could not verify " + str + ".";
        }
    }

    private static void audit(Context context, String str, String str2, String str3, String str4, ShellBridgeClient.Response response) {
        String str5;
        if (response.ok) {
            str5 = response.text.isEmpty() ? "Success" : response.text;
        } else {
            str5 = "Refused/failed: " + response.error;
        }
        SmsControl.logDetailed(context, str, "", str2, str3, str4, str5);
        if (response.ok) {
            str5 = "success";
        }
        OwnLog.log(context, "Bridge control", str2 + " → " + str3 + ": " + str5);
    }
}
