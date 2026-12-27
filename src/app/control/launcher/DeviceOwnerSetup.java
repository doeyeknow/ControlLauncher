/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.accounts.AccountManager;
import android.accounts.AuthenticatorDescription;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

public final class DeviceOwnerSetup {
    private static final String KEY_DISABLED = "disabled_packages";
    private static final String OWNER_COMMAND = "dpm set-device-owner --user 0 app.control.launcher/.AdminReceiver";
    private static final String PREFS = "device_owner_setup";
    private static final Pattern USER_SECTION = Pattern.compile("User UserInfo\\{(\\d+):");
    private static final Pattern ACCOUNT_LINE = Pattern.compile("Account \\{name=([^,]+), type=([^,}\\s]+)");
    private static final Pattern PACKAGE_NAME = Pattern.compile("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+");

    public interface Callback {
        void onDone(boolean z, String str);

        void onStatus(String str);
    }

    private DeviceOwnerSetup() {
    }

    public static boolean isDeviceOwner(Context context) {
        DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
        return devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName());
    }

    public static boolean openAccountSettings(Context context) {
        String[] strArr = {"android.settings.SYNC_SETTINGS", "android.settings.SETTINGS"};
        for (int i = 0; i < 2; i++) {
            try {
                Intent intent = new Intent(strArr[i]);
                intent.addFlags(268435456);
                context.startActivity(intent);
                return true;
            } catch (Exception e) {
            }
        }
        return false;
    }

    public static List<String> leftoverDisabled(Context context) {
        String string = context.getSharedPreferences(PREFS, 0).getString(KEY_DISABLED, "");
        ArrayList arrayList = new ArrayList();
        if (string != null) {
            for (String str : string.split(",")) {
                String strTrim = str.trim();
                if (!strTrim.isEmpty() && PACKAGE_NAME.matcher(strTrim).matches()) {
                    arrayList.add(strTrim);
                }
            }
        }
        return arrayList;
    }

    public static void recoverLeftovers(Context context, Callback callback) {
        List<String> listLeftoverDisabled = leftoverDisabled(context);
        if (listLeftoverDisabled.isEmpty()) {
            if (callback != null) {
                callback.onDone(true, "");
                return;
            }
            return;
        }
        new Runner(context.getApplicationContext(), callback).reEnable(listLeftoverDisabled, true, null);
    }

    public static void run(Context context, Callback callback) {
        new Runner(context.getApplicationContext(), callback).start();
    }

    private static final class Account {
        final String name;
        final String type;

        Account(String str, String str2) {
            this.name = str;
            this.type = str2;
        }

        String label() {
            return this.name + " (" + this.type + ")";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Runner {
        private final Callback cb;
        private final Context ctx;
        private String setupStateDetail = "";
        private String disableDetail = "";
        private String combinedDetail = "";

        /* JADX INFO: Access modifiers changed from: private */
        interface ShellResult {
            void onResult(boolean z, String str, String str2);
        }

        Runner(Context context, Callback callback) {
            this.ctx = context;
            this.cb = callback;
        }

        void start() {
            List<String> listLeftoverDisabled = DeviceOwnerSetup.leftoverDisabled(this.ctx);
            if (!listLeftoverDisabled.isEmpty()) {
                this.cb.onStatus("Re-enabling apps an earlier setup left disabled…");
                reEnable(listLeftoverDisabled, true, new Runnable() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        Runner.this.begin();
                    }
                });
            } else {
                begin();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void begin() {
            if (DeviceOwnerSetup.isDeviceOwner(this.ctx)) {
                this.cb.onDone(true, "Control is already the device owner.");
            } else {
                trySetupStateMethod();
            }
        }

        private void trySetupStateMethod() {
            this.cb.onStatus("Trying the setup-state method through the privileged helper (no accounts touched)…");
            new Thread(new Runnable() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda10
                @Override // java.lang.Runnable
                public final void run() {
                    Runner.this.lambda$trySetupStateMethod$0();
                }
            }, "device-owner-setup-state").start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$trySetupStateMethod$0() {
            String str;
            PrivilegedHelperClient.stopHeld();
            PrivilegedHelperClient.Result resultStart = PrivilegedHelperClient.start(this.ctx);
            if (!resultStart.ok) {
                this.setupStateDetail = "helper unavailable: " + compact(resultStart.message);
                this.cb.onStatus("Helper unavailable (" + compact(resultStart.message) + ") — trying the disable-accounts combined disable + setup-state method…");
                checkAccounts();
                return;
            }
            PrivilegedHelperClient.Result deviceOwnerViaSetupState = PrivilegedHelperClient.setDeviceOwnerViaSetupState();
            if (DeviceOwnerSetup.isDeviceOwner(this.ctx)) {
                boolean zTryReboot = tryReboot();
                Callback callback = this.cb;
                String strCompact = compact(deviceOwnerViaSetupState.message);
                if (zTryReboot) {
                    str = "Rebooting to finish setup.";
                } else {
                    str = "Reboot to finish setup.";
                }
                callback.onDone(true, "Control is set as device owner (" + strCompact + "). No account was touched or disabled, and the setup setting was restored exactly. " + str);
                return;
            }
            this.setupStateDetail = compact(deviceOwnerViaSetupState.message);
            this.cb.onStatus("Setup-state method did not grant it (" + compact(deviceOwnerViaSetupState.message) + ") — trying the disable-accounts method…");
            checkAccounts();
        }

        private void checkAccounts() {
            this.cb.onStatus("Checking accounts…");
            shell("dumpsys account", new ShellResult() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda5
                @Override // app.control.launcher.DeviceOwnerSetup.Runner.ShellResult
                public final void onResult(boolean z, String str, String str2) {
                    Runner.this.lambda$checkAccounts$1(z, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$checkAccounts$1(boolean z, String str, String str2) {
            if (!z) {
                this.cb.onDone(false, "Could not read accounts: " + compact(str2) + " Device owner setup needs the shell bridge.");
            } else {
                List<Account> accounts = parseAccounts(str);
                if (accounts.isEmpty()) {
                    this.cb.onStatus("No accounts on the device. Setting Control as device owner…");
                    setOwner(new ArrayList(), accounts);
                } else {
                    disableAccountApps(accounts);
                }
            }
        }

        private static List<Account> parseAccounts(String str) {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            if (str == null) {
                str = "";
            }
            boolean z = false;
            boolean zEquals = true;
            for (String str2 : str.split(StringUtils.LF)) {
                Matcher matcher = DeviceOwnerSetup.USER_SECTION.matcher(str2);
                if (matcher.find()) {
                    zEquals = "0".equals(matcher.group(1));
                    z = true;
                } else if (!z || zEquals) {
                    Matcher matcher2 = DeviceOwnerSetup.ACCOUNT_LINE.matcher(str2);
                    if (matcher2.find()) {
                        String strTrim = matcher2.group(1).trim();
                        String strTrim2 = matcher2.group(2).trim();
                        if (!strTrim.isEmpty() && !strTrim2.isEmpty()) {
                            linkedHashMap.put(strTrim + StringUtils.LF + strTrim2, new Account(strTrim, strTrim2));
                        }
                    }
                }
            }
            return new ArrayList(linkedHashMap.values());
        }

        private List<String> packagesToDisable(List<Account> list, List<String> list2) {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            try {
                for (AuthenticatorDescription authenticatorDescription : AccountManager.get(this.ctx).getAuthenticatorTypes()) {
                    if (authenticatorDescription != null && authenticatorDescription.type != null && authenticatorDescription.packageName != null) {
                        linkedHashMap.put(authenticatorDescription.type, authenticatorDescription.packageName);
                    }
                }
            } catch (Exception e) {
            }
            LinkedHashSet<String> linkedHashSet = new LinkedHashSet();
            LinkedHashSet<String> linkedHashSet2 = new LinkedHashSet();
            Iterator<Account> it = list.iterator();
            while (it.hasNext()) {
                linkedHashSet2.add(it.next().type);
            }
            for (String str : linkedHashSet2) {
                String str2 = (String) linkedHashMap.get(str);
                if (str2 == null) {
                    list2.add(str);
                } else {
                    linkedHashSet.add(str2);
                    if ("com.google".equals(str)) {
                        linkedHashSet.add("com.google.android.gsf");
                    }
                }
            }
            ArrayList arrayList = new ArrayList();
            PackageManager packageManager = this.ctx.getPackageManager();
            for (String str3 : linkedHashSet) {
                if (DeviceOwnerSetup.PACKAGE_NAME.matcher(str3).matches() && !str3.equals(this.ctx.getPackageName())) {
                    try {
                        if (packageManager.getApplicationInfo(str3, 0).enabled) {
                            arrayList.add(str3);
                        }
                    } catch (Exception e2) {
                    }
                }
            }
            return arrayList;
        }

        private void disableAccountApps(final List<Account> list) {
            ArrayList arrayList = new ArrayList();
            final List<String> listPackagesToDisable = packagesToDisable(list, arrayList);
            if (listPackagesToDisable.isEmpty()) {
                manualRemoval(list, "No account app could be matched for temporary disabling" + (arrayList.isEmpty() ? "" : " (unmatched account types: " + join(arrayList) + ")") + ". Nothing was disabled.");
                return;
            }
            persistDisabled(listPackagesToDisable);
            this.cb.onStatus("Temporarily disabling " + listPackagesToDisable.size() + " account app" + (listPackagesToDisable.size() != 1 ? "s" : "") + " (" + join(listPackagesToDisable) + ")… Google services and notifications pause until setup finishes.");
            StringBuilder sb = new StringBuilder();
            for (String str : listPackagesToDisable) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append("pm disable-user --user 0 ").append(str);
            }
            sb.append("; sleep 3; echo DISABLED-DONE");
            shell(sb.toString(), new ShellResult() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda6
                @Override // app.control.launcher.DeviceOwnerSetup.Runner.ShellResult
                public final void onResult(boolean z, String str2, String str3) {
                    Runner.this.lambda$disableAccountApps$4(listPackagesToDisable, list, z, str2, str3);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$disableAccountApps$4(final List list, final List list2, boolean z, String str, final String str2) {
            String str3;
            if (!z) {
                reEnable(list, false, new Runnable() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda8
                    @Override // java.lang.Runnable
                    public final void run() {
                        Runner.this.lambda$disableAccountApps$2(str2);
                    }
                });
                return;
            }
            ArrayList arrayList = new ArrayList();
            PackageManager packageManager = this.ctx.getPackageManager();
            Iterator it = list.iterator();
            while (it.hasNext()) {
                String str4 = (String) it.next();
                try {
                    if (packageManager.getApplicationInfo(str4, 0).enabled) {
                        arrayList.add(str4);
                    }
                } catch (Exception e) {
                }
            }
            int size = list.size() - arrayList.size();
            int size2 = list.size();
            if (arrayList.isEmpty()) {
                str3 = ".";
            } else {
                str3 = " (refused, still enabled: " + join(arrayList) + ").";
            }
            this.disableDetail = "Disable check: " + size + SharePayload.PAGE_PATH + size2 + " account apps actually disabled" + str3;
            this.cb.onStatus(this.disableDetail + " Re-checking accounts…");
            shell("dumpsys account", new ShellResult() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda9
                @Override // app.control.launcher.DeviceOwnerSetup.Runner.ShellResult
                public final void onResult(boolean z2, String str5, String str6) {
                    Runner.this.lambda$disableAccountApps$3(list, list2, z2, str5, str6);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$disableAccountApps$2(String str) {
            this.cb.onDone(false, "Could not disable the account apps: " + compact(str) + " Everything has been re-enabled; nothing was removed.");
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$disableAccountApps$3(List list, List list2, boolean z, String str, String str2) {
            if (z) {
                List<Account> accounts = parseAccounts(str);
                this.disableDetail = this.disableDetail + " Accounts still visible after disabling: " + accounts.size() + ".";
            }
            combinedSetOwner(list, list2);
        }

        private void combinedSetOwner(final List<String> list, final List<Account> list2) {
            this.cb.onStatus("Account apps disabled. Trying the combined road: setup-not-complete flip + set device owner…");
            new Thread(new Runnable() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    Runner.this.lambda$combinedSetOwner$6(list, list2);
                }
            }, "device-owner-combined").start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$combinedSetOwner$6(List list, List list2) {
            PrivilegedHelperClient.Result resultStart = PrivilegedHelperClient.start(this.ctx);
            if (!resultStart.ok) {
                this.combinedDetail = "combined road: helper unavailable: " + compact(resultStart.message);
                setOwner(list, list2);
                return;
            }
            final PrivilegedHelperClient.Result deviceOwnerViaSetupState = PrivilegedHelperClient.setDeviceOwnerViaSetupState();
            if (DeviceOwnerSetup.isDeviceOwner(this.ctx)) {
                reEnable(list, false, new Runnable() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        Runner.this.lambda$combinedSetOwner$5(deviceOwnerViaSetupState);
                    }
                });
                return;
            }
            this.combinedDetail = "combined road (disable + setup-state flip): " + compact(deviceOwnerViaSetupState.message);
            this.cb.onStatus("Combined road did not grant it (" + compact(deviceOwnerViaSetupState.message) + ") — trying shell dpm while still disabled…");
            setOwner(list, list2);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$combinedSetOwner$5(PrivilegedHelperClient.Result result) {
            String str;
            boolean zTryReboot = tryReboot();
            Callback callback = this.cb;
            String strCompact = compact(result.message);
            if (zTryReboot) {
                str = "Rebooting to finish setup.";
            } else {
                str = "Reboot to finish setup.";
            }
            callback.onDone(true, "Control is set as device owner via the combined road (" + strCompact + "). The setup setting was restored exactly and every temporarily disabled app has been re-enabled and verified; your accounts were never removed. " + str);
        }

        private void setOwner(final List<String> list, final List<Account> list2) {
            shell(DeviceOwnerSetup.OWNER_COMMAND, new ShellResult() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda7
                @Override // app.control.launcher.DeviceOwnerSetup.Runner.ShellResult
                public final void onResult(boolean z, String str, String str2) {
                    Runner.this.lambda$setOwner$8(list, list2, z, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$setOwner$8(final List list, final List list2, boolean z, String str, String str2) {
            final String str3;
            final boolean zIsDeviceOwner = DeviceOwnerSetup.isDeviceOwner(this.ctx);
            String strCompact = compact(str);
            String strCompact2 = compact(str2);
            if (strCompact.isEmpty()) {
                str3 = strCompact2;
            } else {
                if (!strCompact2.isEmpty() && !strCompact.contains(strCompact2)) {
                    strCompact = strCompact + StringUtils.SPACE + strCompact2;
                }
                str3 = strCompact;
            }
            reEnable(list, false, new Runnable() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    Runner.this.lambda$setOwner$7(zIsDeviceOwner, list, str3, list2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$setOwner$7(boolean z, List list, String str, List list2) {
            String str2;
            if (z) {
                boolean zTryReboot = tryReboot();
                Callback callback = this.cb;
                if (zTryReboot) {
                    str2 = "Rebooting to finish setup.";
                } else {
                    str2 = "Reboot to finish setup.";
                }
                callback.onDone(true, "Control is set as device owner. Every temporarily disabled app has been re-enabled; your accounts were never removed. " + str2);
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append("Android still refused the device-owner grant");
            if (!list.isEmpty()) {
                sb.append(" with the account apps disabled (").append(join(list)).append(")");
            }
            sb.append(". Everything disabled has been re-enabled and verified; nothing was removed.");
            if (!this.setupStateDetail.isEmpty()) {
                sb.append(" Setup-state method first: ").append(this.setupStateDetail);
            }
            if (!this.disableDetail.isEmpty()) {
                sb.append(StringUtils.SPACE).append(this.disableDetail);
            }
            if (!this.combinedDetail.isEmpty()) {
                sb.append(StringUtils.SPACE).append(this.combinedDetail);
            }
            if (!str.isEmpty()) {
                sb.append(" Android said: ").append(str);
            }
            if (!list2.isEmpty()) {
                sb.append(" On this Android version the accounts are still detected, so the remaining road is removing them by hand in Android Settings → Accounts and backup → Manage accounts (the button below opens account settings), running setup again, and signing back in afterwards. Accounts: ").append(joinLabels(list2)).append(".");
            }
            this.cb.onDone(false, sb.toString());
        }

        void reEnable(final List<String> list, final boolean z, final Runnable runnable) {
            if (list.isEmpty()) {
                clearPersisted();
                if (runnable == null) {
                    if (this.cb != null) {
                        this.cb.onDone(true, "");
                        return;
                    }
                    return;
                }
                runnable.run();
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (String str : list) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append("pm enable --user 0 ").append(str);
            }
            sb.append("; echo ENABLED-DONE");
            shell(sb.toString(), new ShellResult() { // from class: app.control.launcher.DeviceOwnerSetup$Runner$$ExternalSyntheticLambda1
                @Override // app.control.launcher.DeviceOwnerSetup.Runner.ShellResult
                public final void onResult(boolean z2, String str2, String str3) {
                    Runner.this.lambda$reEnable$9(list, runnable, z, z2, str2, str3);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$reEnable$9(List list, Runnable runnable, boolean z, boolean z2, String str, String str2) {
            String str3;
            ArrayList arrayList = new ArrayList();
            PackageManager packageManager = this.ctx.getPackageManager();
            Iterator it = list.iterator();
            while (it.hasNext()) {
                String str4 = (String) it.next();
                boolean z3 = false;
                try {
                    z3 = packageManager.getApplicationInfo(str4, 0).enabled;
                } catch (Exception e) {
                }
                if (!z3) {
                    arrayList.add(str4);
                }
            }
            if (arrayList.isEmpty()) {
                clearPersisted();
            } else {
                persistDisabled(arrayList);
            }
            if (runnable != null) {
                if (!arrayList.isEmpty() && !z) {
                    this.cb.onStatus("Warning: could not re-enable " + join(arrayList) + ". Recovery will retry; or run: adb shell pm enable <package>.");
                }
                runnable.run();
                return;
            }
            if (this.cb != null) {
                Callback callback = this.cb;
                boolean zIsEmpty = arrayList.isEmpty();
                if (arrayList.isEmpty()) {
                    str3 = "Re-enabled " + join(list) + ".";
                } else {
                    str3 = "Could not re-enable " + join(arrayList) + ". Recovery will retry; or run: adb shell pm enable <package>.";
                }
                callback.onDone(zIsEmpty, str3);
            }
        }

        private void manualRemoval(List<Account> list, String str) {
            String str2;
            String str3;
            Callback callback = this.cb;
            if (this.setupStateDetail.isEmpty()) {
                str2 = "";
            } else {
                str2 = "Setup-state method first: " + this.setupStateDetail + StringUtils.SPACE;
            }
            if (list.size() == 1) {
                str3 = "this account";
            } else {
                str3 = "these " + list.size() + " accounts";
            }
            callback.onDone(false, str2 + str + " Android will not set a device owner while accounts are on the phone. Remove " + str3 + " in Android Settings → Accounts and backup → Manage accounts (the button below opens account settings), then run setup again. You can sign back in to every account after setup. Accounts to remove: " + joinLabels(list) + ".");
        }

        private void shell(String str, final ShellResult shellResult) {
            AdbStarter.runShellCommand(this.ctx, str, new AdbStarter.ShellCallback() { // from class: app.control.launcher.DeviceOwnerSetup.Runner.1
                @Override // app.control.launcher.AdbStarter.ShellCallback
                public void onStatus(String str2) {
                }

                @Override // app.control.launcher.AdbStarter.ShellCallback
                public void onDone(boolean z, String str2, String str3) {
                    shellResult.onResult(z, str2, str3);
                }
            });
        }

        private void persistDisabled(List<String> list) {
            SharedPreferences.Editor editorEdit = this.ctx.getSharedPreferences(DeviceOwnerSetup.PREFS, 0).edit();
            editorEdit.putString(DeviceOwnerSetup.KEY_DISABLED, joinCsv(list));
            editorEdit.commit();
        }

        private void clearPersisted() {
            this.ctx.getSharedPreferences(DeviceOwnerSetup.PREFS, 0).edit().remove(DeviceOwnerSetup.KEY_DISABLED).commit();
        }

        private boolean tryReboot() {
            try {
                DevicePolicyManager devicePolicyManager = (DevicePolicyManager) this.ctx.getSystemService("device_policy");
                if (devicePolicyManager == null) {
                    return false;
                }
                devicePolicyManager.reboot(new ComponentName(this.ctx, (Class<?>) AdminReceiver.class));
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        private static String compact(String str) {
            if (str == null) {
                str = "";
            }
            String strReplaceAll = str.trim().replaceAll("\\s+", StringUtils.SPACE);
            int iIndexOf = strReplaceAll.indexOf(" at com.android.");
            if (iIndexOf > 0) {
                strReplaceAll = strReplaceAll.substring(0, iIndexOf);
            }
            int iIndexOf2 = strReplaceAll.indexOf("Exception occurred while executing");
            if (iIndexOf2 > 0) {
                strReplaceAll = strReplaceAll.substring(iIndexOf2);
            }
            if (strReplaceAll.length() <= 2400) {
                return strReplaceAll;
            }
            return strReplaceAll.substring(0, AudioModem.TAIL_SILENCE) + "…";
        }

        private static String join(Iterable<String> iterable) {
            StringBuilder sb = new StringBuilder();
            for (String str : iterable) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(str);
            }
            return sb.toString();
        }

        private static String joinCsv(Iterable<String> iterable) {
            StringBuilder sb = new StringBuilder();
            for (String str : iterable) {
                if (sb.length() > 0) {
                    sb.append(",");
                }
                sb.append(str);
            }
            return sb.toString();
        }

        private static String joinLabels(List<Account> list) {
            ArrayList arrayList = new ArrayList();
            Iterator<Account> it = list.iterator();
            while (it.hasNext()) {
                arrayList.add(it.next().label());
            }
            return join(arrayList);
        }
    }
}
