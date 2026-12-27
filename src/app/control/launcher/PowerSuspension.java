/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.provider.Telephony;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.apache.commons.lang3.StringUtils;

public final class PowerSuspension {
    public static final String REASON_GRIP = "grip sleep";
    public static final String REASON_MANUAL = "manual";
    public static final String REASON_ORIENTATION = "face down";
    public static final String REASON_SAVER = "power saver";
    public static volatile String lastResult = "";

    private PowerSuspension() {
    }

    public static boolean suspendInSaver(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_SUSPEND_IN_SAVER, false);
    }

    public static void setSuspendInSaver(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_SUSPEND_IN_SAVER, z).apply();
        if (z && PowerSaver.isActive(context)) {
            engage(context, REASON_SAVER);
        }
        if (!z) {
            release(context, REASON_SAVER);
        }
    }

    public static boolean suspendInGripSleep(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_SUSPEND_IN_GRIP_SLEEP, false);
    }

    public static void setSuspendInGripSleep(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_SUSPEND_IN_GRIP_SLEEP, z).apply();
        if (!z) {
            release(context, REASON_GRIP);
        }
    }

    public static boolean isDeviceOwner(Context context) {
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService(DevicePolicyManager.class);
            return devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName());
        } catch (Throwable th) {
            return false;
        }
    }

    public static Set<String> suspendedByPower(Context context) {
        return new TreeSet(Prefs.get(context).getStringSet(Prefs.KEY_SUSPENDED_BY_POWER, Collections.emptySet()));
    }

    public static Set<String> activeReasons(Context context) {
        return new TreeSet(Prefs.get(context).getStringSet(Prefs.KEY_SUSPEND_REASONS, Collections.emptySet()));
    }

    public static Set<String> allowlist(Context context) {
        return new TreeSet(Prefs.get(context).getStringSet(Prefs.KEY_SUSPEND_ALLOWLIST, Collections.emptySet()));
    }

    public static void setAllowlisted(Context context, String str, boolean z) {
        Set<String> setAllowlist = allowlist(context);
        if (z) {
            setAllowlist.add(str);
        } else {
            setAllowlist.remove(str);
        }
        Prefs.get(context).edit().putStringSet(Prefs.KEY_SUSPEND_ALLOWLIST, setAllowlist).apply();
        if (z && suspendedByPower(context).contains(str)) {
            unsuspend(context, Collections.singletonList(str));
        }
    }

    public static void freeIfSuspended(Context context, final String str) {
        if (suspendedByPower(context).contains(str)) {
            final Context applicationContext = context.getApplicationContext();
            new Thread(new Runnable() { // from class: app.control.launcher.PowerSuspension$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    PowerSuspension.unsuspend(applicationContext, Collections.singletonList(str), "app locked");
                }
            }, "power-suspension").start();
        }
    }

    public static void engage(Context context, final String str) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.PowerSuspension$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                PowerSuspension.engageSync(applicationContext, str);
            }
        }, "power-suspension").start();
    }

    public static synchronized String engageSync(Context context, String str) {
        boolean zIsPackageSuspended;
        if (!SuspendRecovery281.engageAllowed(context, str)) {
            return "";
        }
        if (REASON_SAVER.equals(str) && !suspendInSaver(context)) {
            return "";
        }
        if (REASON_GRIP.equals(str) && !suspendInGripSleep(context)) {
            return "";
        }
        if (!isDeviceOwner(context)) {
            lastResult = "Not device owner — suspension unavailable";
            return lastResult;
        }
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService(DevicePolicyManager.class);
            ComponentName componentNameComponent = AdminControl.component(context);
            List<String> listSuspendTargets = suspendTargets(context);
            Set<String> setActiveReasons = activeReasons(context);
            setActiveReasons.add(str);
            Prefs.get(context).edit().putStringSet(Prefs.KEY_SUSPEND_REASONS, setActiveReasons).apply();
            if (listSuspendTargets.isEmpty()) {
                lastResult = "Nothing to suspend (" + str + ")";
                return lastResult;
            }
            String[] packagesSuspended = devicePolicyManager.setPackagesSuspended(componentNameComponent, (String[]) listSuspendTargets.toArray(new String[0]), true);
            HashSet hashSet = new HashSet();
            if (packagesSuspended != null) {
                Collections.addAll(hashSet, packagesSuspended);
            }
            Set<String> setSuspendedByPower = suspendedByPower(context);
            int i = 0;
            for (String str2 : listSuspendTargets) {
                try {
                    zIsPackageSuspended = devicePolicyManager.isPackageSuspended(componentNameComponent, str2);
                } catch (Throwable th) {
                    zIsPackageSuspended = false;
                }
                if (zIsPackageSuspended && setSuspendedByPower.add(str2)) {
                    i++;
                }
                if (!zIsPackageSuspended) {
                    hashSet.add(str2);
                }
            }
            Prefs.get(context).edit().putStringSet(Prefs.KEY_SUSPENDED_BY_POWER, setSuspendedByPower).apply();
            lastResult = "Suspended " + setSuspendedByPower.size() + " apps (" + str + ")" + (hashSet.isEmpty() ? "" : "; refused: " + join(hashSet));
            OwnLog.log(context, "Power suspension", lastResult + "; newly suspended " + i);
            return lastResult;
        } catch (Throwable th2) {
            lastResult = "Suspend failed (" + str + "): " + String.valueOf(th2);
            OwnLog.log(context, "Power suspension", lastResult);
            return lastResult;
        }
    }

    public static void release(Context context, final String str) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.PowerSuspension$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                PowerSuspension.releaseSync(applicationContext, str);
            }
        }, "power-suspension").start();
    }

    public static synchronized String releaseSync(Context context, String str) {
        Set<String> setActiveReasons = activeReasons(context);
        setActiveReasons.remove(str);
        Prefs.get(context).edit().putStringSet(Prefs.KEY_SUSPEND_REASONS, setActiveReasons).apply();
        if (!setActiveReasons.isEmpty()) {
            lastResult = "Still suspended for " + join(setActiveReasons);
            return lastResult;
        }
        return resumeAllSync(context, str + " ended");
    }

    public static void suspendNow(Context context) {
        engage(context, "manual");
    }

    public static void resumeAll(Context context) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.PowerSuspension$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                PowerSuspension.lambda$resumeAll$3(applicationContext);
            }
        }, "power-suspension").start();
    }

    static /* synthetic */ void lambda$resumeAll$3(Context context) {
        Prefs.get(context).edit().putStringSet(Prefs.KEY_SUSPEND_REASONS, Collections.emptySet()).apply();
        resumeAllSync(context, "manual resume");
    }

    private static synchronized String resumeAllSync(Context context, String str) {
        Set<String> setSuspendedByPower = suspendedByPower(context);
        if (setSuspendedByPower.isEmpty()) {
            lastResult = "Nothing suspended to resume";
            return lastResult;
        }
        if (!isDeviceOwner(context)) {
            lastResult = "Not device owner — cannot unsuspend " + setSuspendedByPower.size() + " apps";
            OwnLog.log(context, "Power suspension", lastResult);
            return lastResult;
        }
        return unsuspend(context, new ArrayList(setSuspendedByPower), str);
    }

    private static String unsuspend(Context context, List<String> list) {
        return unsuspend(context, list, "allowlisted");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized String unsuspend(Context context, List<String> list, String str) {
        boolean zIsPackageSuspended;
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService(DevicePolicyManager.class);
            ComponentName componentNameComponent = AdminControl.component(context);
            int i = 0;
            String[] packagesSuspended = devicePolicyManager.setPackagesSuspended(componentNameComponent, (String[]) list.toArray(new String[0]), false);
            HashSet hashSet = new HashSet();
            if (packagesSuspended != null) {
                Collections.addAll(hashSet, packagesSuspended);
            }
            Set<String> setSuspendedByPower = suspendedByPower(context);
            for (String str2 : list) {
                try {
                    zIsPackageSuspended = devicePolicyManager.isPackageSuspended(componentNameComponent, str2);
                } catch (Throwable th) {
                    zIsPackageSuspended = true;
                }
                if (!zIsPackageSuspended) {
                    if (setSuspendedByPower.remove(str2)) {
                        i++;
                    }
                } else {
                    hashSet.add(str2);
                }
            }
            Prefs.get(context).edit().putStringSet(Prefs.KEY_SUSPENDED_BY_POWER, setSuspendedByPower).apply();
            lastResult = "Resumed " + i + " apps (" + str + ")" + (hashSet.isEmpty() ? "" : "; still suspended, refused: " + join(hashSet));
            OwnLog.log(context, "Power suspension", lastResult);
        } catch (Throwable th2) {
            lastResult = "Resume failed (" + str + "): " + String.valueOf(th2);
            OwnLog.log(context, "Power suspension", lastResult);
            return lastResult;
        }
        return lastResult;
    }

    public static void reconcile(Context context) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.PowerSuspension$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                PowerSuspension.lambda$reconcile$4(applicationContext);
            }
        }, "power-suspension").start();
    }

    static /* synthetic */ void lambda$reconcile$4(Context context) {
        try {
            Set<String> setActiveReasons = activeReasons(context);
            if (setActiveReasons.remove(REASON_GRIP) | setActiveReasons.remove(REASON_ORIENTATION)) {
                Prefs.get(context).edit().putStringSet(Prefs.KEY_SUSPEND_REASONS, setActiveReasons).apply();
            }
            if (PowerSaver.isActive(context) && suspendInSaver(context)) {
                engageSync(context, REASON_SAVER);
            } else if (setActiveReasons.isEmpty() && !suspendedByPower(context).isEmpty()) {
                resumeAllSync(context, "recovery: no power mode active");
            }
        } catch (Throwable th) {
        }
    }

    public static List<String> suspendTargets(Context context) {
        Set<String> setProtectedPackages = protectedPackages(context);
        Set<String> setAllowlist = allowlist(context);
        ArrayList arrayList = new ArrayList();
        try {
            for (ApplicationInfo applicationInfo : context.getPackageManager().getInstalledApplications(0)) {
                if ((applicationInfo.flags & 1) == 0 && (applicationInfo.flags & 128) == 0 && applicationInfo.enabled && !setProtectedPackages.contains(applicationInfo.packageName) && !setAllowlist.contains(applicationInfo.packageName)) {
                    arrayList.add(applicationInfo.packageName);
                }
            }
        } catch (Throwable th) {
        }
        Collections.sort(arrayList);
        return SuspendRecovery281.filterTargets289(arrayList);
    }

    public static Set<String> protectedPackages(Context context) {
        ComponentName componentNameUnflattenFromString;
        HashSet hashSet = new HashSet();
        hashSet.add(context.getPackageName());
        hashSet.addAll(allowlist(context));
        hashSet.addAll(LockedApps.all(context));
        try {
            String defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage(context);
            if (defaultSmsPackage != null) {
                hashSet.add(defaultSmsPackage);
            }
        } catch (Throwable th) {
        }
        addResolved(context, hashSet, new Intent("android.intent.action.DIAL"));
        addResolved(context, hashSet, new Intent("android.intent.action.MAIN").addCategory("android.intent.category.HOME"));
        addResolved(context, hashSet, new Intent("android.intent.action.MAIN").addCategory("android.intent.category.APP_CALENDAR"));
        try {
            String string = Settings.Secure.getString(context.getContentResolver(), "default_input_method");
            if (string != null && (componentNameUnflattenFromString = ComponentName.unflattenFromString(string)) != null) {
                hashSet.add(componentNameUnflattenFromString.getPackageName());
            }
            String string2 = Settings.Secure.getString(context.getContentResolver(), "enabled_accessibility_services");
            if (string2 != null) {
                for (String str : string2.split(":")) {
                    ComponentName componentNameUnflattenFromString2 = ComponentName.unflattenFromString(str);
                    if (componentNameUnflattenFromString2 != null) {
                        hashSet.add(componentNameUnflattenFromString2.getPackageName());
                    }
                }
            }
        } catch (Throwable th2) {
        }
        hashSet.add("com.google.android.deskclock");
        hashSet.add("com.sec.android.app.clockpackage");
        return hashSet;
    }

    private static void addResolved(Context context, Set<String> set, Intent intent) {
        try {
            ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(intent, 0);
            if (resolveInfoResolveActivity != null && resolveInfoResolveActivity.activityInfo != null) {
                set.add(resolveInfoResolveActivity.activityInfo.packageName);
            }
        } catch (Throwable th) {
        }
    }

    public static String statusLine(Context context) {
        String str;
        Set<String> setSuspendedByPower = suspendedByPower(context);
        Set<String> setActiveReasons = activeReasons(context);
        StringBuilder sb = new StringBuilder();
        if (isDeviceOwner(context)) {
            str = "Device owner ready";
        } else {
            str = "Needs device owner";
        }
        sb.append(str);
        sb.append(" · ").append(setSuspendedByPower.size()).append(" suspended by power management");
        if (!setActiveReasons.isEmpty()) {
            sb.append(" (").append(join(setActiveReasons)).append(")");
        }
        if (!setSuspendedByPower.isEmpty()) {
            sb.append(StringUtils.LF).append(join(setSuspendedByPower));
        }
        if (!lastResult.isEmpty()) {
            sb.append(StringUtils.LF).append(lastResult);
        }
        return sb.toString();
    }

    private static String join(Set<String> set) {
        ArrayList arrayList = new ArrayList(set);
        Collections.sort(arrayList);
        return String.join(", ", arrayList);
    }
}
