/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public class DeviceOwnerPoliciesActivity extends ThemedActivity {
    private static final Restriction[] RESTRICTIONS = {new Restriction("Device", "no_factory_reset", "Disable factory reset", "With factory reset disabled, Settings will refuse a factory reset until you turn this back off here. If Control is ever removed as device owner first, recovery options narrow. Continue?"), new Restriction("Device", "no_safe_boot", "Disable safe boot", null), new Restriction("Device", "no_add_user", "Disable adding users", null), new Restriction("Device", "no_remove_user", "Disable removing users", null), new Restriction("Device", "no_user_switch", "Disable user switching", null), new Restriction("Device", "no_debugging_features", "Disable debugging features (USB / wireless ADB)", "This turns off debugging features system-wide. Control's shell bridge and privileged helper ride wireless debugging — they will stop working until you turn this back off here. Continue?"), new Restriction("Device", "no_usb_file_transfer", "Disable USB file transfer", null), new Restriction("Device", "no_physical_media", "Disable mounting physical media (SD / USB storage)", null), new Restriction("Device", "no_adjust_volume", "Disable volume adjustment", null), new Restriction("Device", "no_config_brightness", "Disable brightness config", null), new Restriction("Device", "no_config_screen_timeout", "Disable screen-timeout config", null), new Restriction("Device", "no_set_wallpaper", "Disable setting wallpaper", null), new Restriction("Apps", "no_install_apps", "Disable installing apps", "No app can be installed while this is on — including Control updates. Turn it off here before updating. Continue?"), new Restriction("Apps", "no_uninstall_apps", "Disable uninstalling apps", null), new Restriction("Apps", "no_install_unknown_sources", "Disable install from unknown sources", null), new Restriction("Apps", "no_control_apps", "Disable app control (force-stop / clear data in Settings)", null), new Restriction("Apps", "no_grant_admin", "Disable granting device admin to other apps", null), new Restriction("Apps", "ensure_verify_apps", "Require app verification (Play Protect verify)", null), new Restriction("Network", "no_config_wifi", "Disable Wi-Fi config", null), new Restriction("Network", "no_add_wifi_config", "Disable adding Wi-Fi networks", null), new Restriction("Network", "no_change_wifi_state", "Disable turning Wi-Fi on/off", null), new Restriction("Network", "no_bluetooth", "Disable Bluetooth", null), new Restriction("Network", "no_config_bluetooth", "Disable Bluetooth config", null), new Restriction("Network", "no_bluetooth_sharing", "Disable Bluetooth sharing", null), new Restriction("Network", "no_config_tethering", "Disable tethering config", null), new Restriction("Network", "no_wifi_tethering", "Disable Wi-Fi tethering", null), new Restriction("Network", "no_airplane_mode", "Disable airplane mode", null), new Restriction("Network", "no_data_roaming", "Disable data roaming", null), new Restriction("Network", "no_config_mobile_networks", "Disable mobile network config", null), new Restriction("Network", "no_config_vpn", "Disable VPN config", null), new Restriction("Network", "no_network_reset", "Disable network settings reset", null), new Restriction("Network", "no_outgoing_calls", "Disable outgoing calls", null), new Restriction("Network", "no_sms", "Disable SMS (send and receive)", "Text messages stop entirely while this is on, including verification codes. Continue?"), new Restriction("Security", "no_share_location", "Disable location sharing", null), new Restriction("Security", "no_config_location", "Disable location config", null), new Restriction("Security", "no_config_credentials", "Disable credential config", null), new Restriction("Security", "no_modify_accounts", "Disable modifying accounts", null), new Restriction("Security", "no_autofill", "Disable autofill", null), new Restriction("Security", "no_content_capture", "Disable content capture", null), new Restriction("Security", "disallow_camera_toggle", "Disable camera toggle (quick settings)", null), new Restriction("Security", "disallow_microphone_toggle", "Disable microphone toggle (quick settings)", null), new Restriction("Security", "no_outgoing_beam", "Disable outgoing NFC beam", null), new Restriction("Security", "no_printing", "Disable printing", null)};
    private ComponentName admin;
    private boolean builtAsOwner;
    private DevicePolicyManager dpm;
    private TextView readout;
    private boolean refreshing;
    private LinearLayout root;

    /* JADX INFO: Access modifiers changed from: private */
    interface AppAction {
        String run(String str, boolean z) throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface AppState {
        boolean isOn(String str) throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface BoolGet {
        boolean get() throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface BoolSet {
        void set(boolean z) throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface IntGet {
        int get() throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface IntSet {
        void set(int i) throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface TextGet {
        String get() throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface TextSet {
        void set(String str) throws Exception;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Restriction {
        final String confirm;
        final String group;
        final String key;
        final String label;

        Restriction(String str, String str2, String str3, String str4) {
            this.group = str;
            this.key = str2;
            this.label = str3;
            this.confirm = str4;
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.dpm = (DevicePolicyManager) getSystemService("device_policy");
        this.admin = AdminControl.component(this);
        this.builtAsOwner = isOwner();
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        this.root = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        this.root.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(this.root);
        setContentView(scrollView);
        this.root.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        this.root.addView(Ui.screenTitle(this, "Device owner policies"));
        this.root.addView(Ui.body(this, "TestDPC-style policy controls for Control as device owner. Every switch shows the state Android reports back, applies immediately, and can be turned off again here. Nothing changes unless you tap it; every change is audit-logged."));
        if (!this.builtAsOwner) {
            this.root.addView(Ui.text(this, "Control is not the device owner, so these policies cannot be applied.", 15.0f, Ui.ACCENT), Ui.wrap(0, 12, 0, 0, this));
            Button button = Ui.button(this, "Open device owner setup", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda29
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeviceOwnerPoliciesActivity.this.lambda$onCreate$0(view);
                }
            });
            this.root.addView(button, Ui.wrap(0, 8, 0, 0, this));
            return;
        }
        buildCurrentPolicies();
        buildRestrictionGroups();
        buildDeviceToggles();
        buildPassword();
        buildAppManagement();
        buildKiosk();
        buildSystem();
        buildLockWipe();
        refreshReadout();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        SettingsAdminActivity.openFullscreen(this);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (isOwner() == this.builtAsOwner) {
            if (this.builtAsOwner) {
                refreshReadout();
                return;
            }
            return;
        }
        recreate();
    }

    private boolean isOwner() {
        try {
            return this.dpm != null && this.dpm.isDeviceOwnerApp(getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private void audit(String str) {
        OwnLog.log(this, "Device owner policy", str);
    }

    private void toast(String str) {
        Toast.makeText(this, str, 1).show();
    }

    private String err(Exception exc) {
        String str;
        String simpleName = exc.getClass().getSimpleName();
        if (exc.getMessage() != null) {
            str = ": " + exc.getMessage();
        } else {
            str = "";
        }
        return simpleName + str;
    }

    private void buildCurrentPolicies() {
        this.root.addView(Ui.section(this, "Current policies"), Ui.wrap(0, 10, 0, 0, this));
        this.readout = Ui.text(this, "", 14.0f, Ui.TEXT);
        this.readout.setTextIsSelectable(true);
        this.root.addView(this.readout, Ui.wrap(0, 4, 0, 0, this));
        Button button = Ui.button(this, "Refresh readout", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda28
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildCurrentPolicies$1(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCurrentPolicies$1(View view) {
        refreshReadout();
    }

    private void refreshReadout() {
        CharSequence organizationName;
        if (this.readout == null || !isOwner()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        try {
            Bundle userRestrictions = this.dpm.getUserRestrictions(this.admin);
            ArrayList arrayList = new ArrayList();
            if (userRestrictions != null) {
                for (String str : userRestrictions.keySet()) {
                    if (userRestrictions.getBoolean(str)) {
                        arrayList.add(str);
                    }
                }
            }
            Collections.sort(arrayList);
            sb.append("User restrictions on (").append(arrayList.size()).append("): ");
            boolean zIsEmpty = arrayList.isEmpty();
            String strJoin = HardwarePower.PROFILE_NONE;
            sb.append(zIsEmpty ? HardwarePower.PROFILE_NONE : join(arrayList)).append('\n');
            sb.append("Camera disabled: ").append(this.dpm.getCameraDisabled(this.admin)).append('\n');
            sb.append("Screen capture disabled: ").append(this.dpm.getScreenCaptureDisabled(this.admin)).append('\n');
            sb.append("Status bar disabled: ").append(this.dpm.isStatusBarDisabled()).append('\n');
            sb.append("Keyguard features disabled mask: ").append(this.dpm.getKeyguardDisabledFeatures(this.admin)).append('\n');
            sb.append("Password quality: ").append(qualityName(this.dpm.getPasswordQuality(this.admin))).append(", min length ").append(this.dpm.getPasswordMinimumLength(this.admin)).append(", expiration ").append(this.dpm.getPasswordExpirationTimeout(this.admin) / DateUtils.MILLIS_PER_DAY).append(" days, max failed before wipe ").append(this.dpm.getMaximumFailedPasswordsForWipe(this.admin)).append('\n');
            sb.append("Permission policy: ").append(permissionPolicyName(this.dpm.getPermissionPolicy(this.admin))).append('\n');
            String[] lockTaskPackages = this.dpm.getLockTaskPackages(this.admin);
            sb.append("Lock task packages: ").append((lockTaskPackages == null || lockTaskPackages.length == 0) ? HardwarePower.PROFILE_NONE : join(Arrays.asList(lockTaskPackages))).append('\n');
            try {
                organizationName = this.dpm.getOrganizationName(this.admin);
            } catch (Exception e) {
                organizationName = null;
            }
            StringBuilder sbAppend = sb.append("Organization name: ");
            CharSequence charSequence = "(none)";
            if (organizationName == null || organizationName.length() == 0) {
                organizationName = "(none)";
            }
            sbAppend.append(organizationName).append('\n');
            CharSequence deviceOwnerLockScreenInfo = this.dpm.getDeviceOwnerLockScreenInfo();
            StringBuilder sbAppend2 = sb.append("Lock screen info: ");
            if (deviceOwnerLockScreenInfo != null && deviceOwnerLockScreenInfo.length() != 0) {
                charSequence = deviceOwnerLockScreenInfo;
            }
            sbAppend2.append(charSequence).append('\n');
            sb.append("Stay on while plugged: ").append(Settings.Global.getInt(getContentResolver(), "stay_on_while_plugged_in", 0)).append(", auto time: ").append(Settings.Global.getInt(getContentResolver(), "auto_time", 0)).append('\n');
            StringBuilder sbAppend3 = sb.append("Wireless debugging: ");
            boolean zWifiDebuggingOn = AdbWifiBoot.wifiDebuggingOn(this);
            String str2 = BooleanUtils.ON;
            StringBuilder sbAppend4 = sbAppend3.append(zWifiDebuggingOn ? BooleanUtils.ON : "off").append(", start on boot: ");
            if (!AdbWifiBoot.enabled(this)) {
                str2 = "off";
            }
            sbAppend4.append(str2);
            String strLastResult = AdbWifiBoot.lastResult(this);
            if (!strLastResult.isEmpty()) {
                sb.append(" — last: ").append(strLastResult);
            }
            sb.append('\n');
            ArrayList arrayList2 = new ArrayList();
            ArrayList arrayList3 = new ArrayList();
            ArrayList arrayList4 = new ArrayList();
            Iterator<ApplicationInfo> it = installedApps().iterator();
            while (it.hasNext()) {
                String str3 = it.next().packageName;
                try {
                    if (this.dpm.isApplicationHidden(this.admin, str3)) {
                        arrayList2.add(str3);
                    }
                } catch (Exception e2) {
                }
                try {
                    if (this.dpm.isPackageSuspended(this.admin, str3)) {
                        arrayList3.add(str3);
                    }
                } catch (Exception e3) {
                }
                try {
                    if (this.dpm.isUninstallBlocked(this.admin, str3)) {
                        arrayList4.add(str3);
                    }
                } catch (Exception e4) {
                }
            }
            sb.append("Hidden apps: ").append(arrayList2.isEmpty() ? HardwarePower.PROFILE_NONE : join(arrayList2)).append('\n');
            sb.append("Suspended apps: ").append(arrayList3.isEmpty() ? HardwarePower.PROFILE_NONE : join(arrayList3)).append('\n');
            StringBuilder sbAppend5 = sb.append("Uninstall-blocked apps: ");
            if (!arrayList4.isEmpty()) {
                strJoin = join(arrayList4);
            }
            sbAppend5.append(strJoin);
        } catch (Exception e5) {
            sb.append("Readout failed: ").append(err(e5));
        }
        this.readout.setText(sb.toString());
    }

    private static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private void addToggle(final String str, final String str2, final BoolGet boolGet, final BoolSet boolSet) {
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, str, 15.0f, Ui.TEXT);
        textViewText.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(textViewText);
        final Switch r8 = new Switch(this);
        linearLayoutRow.addView(r8);
        this.root.addView(linearLayoutRow, Ui.wrap(0, 6, 0, 6, this));
        this.refreshing = true;
        try {
            r8.setChecked(boolGet.get());
        } catch (Exception e) {
            r8.setChecked(false);
        }
        this.refreshing = false;
        r8.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda35
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                DeviceOwnerPoliciesActivity.this.lambda$addToggle$3(str2, r8, str, boolGet, boolSet, compoundButton, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addToggle$3(String str, final Switch r8, final String str2, final BoolGet boolGet, final BoolSet boolSet, CompoundButton compoundButton, boolean z) {
        if (this.refreshing) {
            return;
        }
        if (z && str != null) {
            this.refreshing = true;
            r8.setChecked(false);
            this.refreshing = false;
            Ui.dialogBuilder(this).setTitle(str2).setMessage(str).setPositiveButton("Turn on", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda54
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    DeviceOwnerPoliciesActivity.this.lambda$addToggle$2(str2, r8, boolGet, boolSet, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
            return;
        }
        applyToggle(str2, r8, z, boolGet, boolSet);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addToggle$2(String str, Switch r8, BoolGet boolGet, BoolSet boolSet, DialogInterface dialogInterface, int i) {
        applyToggle(str, r8, true, boolGet, boolSet);
    }

    private void applyToggle(String str, Switch r6, boolean z, BoolGet boolGet, BoolSet boolSet) {
        String strErr;
        String str2;
        try {
            boolSet.set(z);
            strErr = null;
        } catch (Exception e) {
            strErr = err(e);
        }
        boolean z2 = !z;
        try {
            z2 = boolGet.get();
        } catch (Exception e2) {
        }
        this.refreshing = true;
        r6.setChecked(z2);
        this.refreshing = false;
        String str3 = BooleanUtils.ON;
        if (strErr != null || z2 != z) {
            if (strErr != null) {
                str2 = " — " + strErr;
            } else {
                str2 = " (state still " + (z2 ? BooleanUtils.ON : "off") + ")";
            }
            toast(str + ": Android refused" + str2);
            if (!z) {
                str3 = "off";
            }
            if (strErr == null) {
                strErr = "";
            }
            audit(str + " -> " + str3 + " REFUSED " + strErr);
        } else {
            if (!z) {
                str3 = "off";
            }
            audit(str + " -> " + str3);
        }
        refreshReadout();
    }

    private void buildRestrictionGroups() {
        String str = null;
        for (final Restriction restriction : RESTRICTIONS) {
            if (!restriction.group.equals(str)) {
                str = restriction.group;
                this.root.addView(Ui.section(this, str + " restrictions"), Ui.wrap(0, 10, 0, 0, this));
            }
            addToggle(restriction.label, restriction.confirm, new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda58
                @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
                public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                    return DeviceOwnerPoliciesActivity.this.lambda$buildRestrictionGroups$4(restriction);
                }
            }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda59
                @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
                public final void set(boolean z) throws Exception {
                    DeviceOwnerPoliciesActivity.this.lambda$buildRestrictionGroups$5(restriction, z);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildRestrictionGroups$4(Restriction restriction) throws Exception {
        Bundle userRestrictions = this.dpm.getUserRestrictions(this.admin);
        return userRestrictions != null && userRestrictions.getBoolean(restriction.key);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRestrictionGroups$5(Restriction restriction, boolean z) throws Exception {
        if (!z) {
            this.dpm.clearUserRestriction(this.admin, restriction.key);
        } else {
            this.dpm.addUserRestriction(this.admin, restriction.key);
        }
    }

    private void buildDeviceToggles() {
        this.root.addView(Ui.section(this, "Device controls"), Ui.wrap(0, 10, 0, 0, this));
        addToggle("Disable camera (all apps)", null, new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda4
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$6();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda11
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$7(z);
            }
        });
        addToggle("Disable screen capture", null, new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda12
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$8();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda13
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$9(z);
            }
        });
        addToggle("Disable status bar", null, new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda14
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$10();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda15
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$11(z);
            }
        });
        addToggle("Disable keyguard (no lock screen)", "The lock screen is disabled entirely — anyone who picks up the phone is in. Fingerprint/PIN unlock stops protecting the device until you turn this back off here. Continue?", new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda16
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$12();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda17
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$13(z);
            }
        });
        addToggle("Disable keyguard camera & notifications", null, new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda18
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$14();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda19
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$15(z);
            }
        });
        addToggle("Stay on while plugged in", null, new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda5
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$16();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda6
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$17(z);
            }
        });
        addToggle("Automatic date & time", null, new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda7
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$18();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda8
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$19(z);
            }
        });
        addToggle("Start wireless debugging on boot", "Android turns wireless debugging off at every reboot. With this on, Control (as device owner) turns it back on after boot and first unlock, so the bridge, helper, and Shizuku come up without you toggling it. Security: the wireless ADB port will listen on whatever Wi-Fi the phone joins. Only already-paired hosts can connect — a new host still needs the pairing code — but anyone on that network can see the port and try. Turning this off later only stops the boot re-enable; it does not switch wireless debugging off right now. Continue?", new BoolGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda9
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolGet
            public final boolean get() throws Exception { // M2: BoolGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$20();
            }
        }, new BoolSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda10
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.BoolSet
            public final void set(boolean z) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildDeviceToggles$21(z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$6() throws Exception {
        return this.dpm.getCameraDisabled(this.admin);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$7(boolean z) throws Exception {
        this.dpm.setCameraDisabled(this.admin, z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$8() throws Exception {
        return this.dpm.getScreenCaptureDisabled(this.admin);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$9(boolean z) throws Exception {
        this.dpm.setScreenCaptureDisabled(this.admin, z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$10() throws Exception {
        return this.dpm.isStatusBarDisabled();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$11(boolean z) throws Exception {
        if (!this.dpm.setStatusBarDisabled(this.admin, z)) {
            throw new IllegalStateException("setStatusBarDisabled returned false");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$12() throws Exception {
        return Prefs.get(this).getBoolean("do_keyguard_disabled", false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$13(boolean z) throws Exception {
        if (!this.dpm.setKeyguardDisabled(this.admin, z)) {
            throw new IllegalStateException("setKeyguardDisabled returned false (a secure lock may block it)");
        }
        Prefs.get(this).edit().putBoolean("do_keyguard_disabled", z).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$14() throws Exception {
        return this.dpm.getKeyguardDisabledFeatures(this.admin) != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$15(boolean z) throws Exception {
        int i;
        DevicePolicyManager devicePolicyManager = this.dpm;
        ComponentName componentName = this.admin;
        if (z) {
            // 3.332: never disable fingerprint/
            // face/iris keyguard features --
            // that blocked Tim's fingerprint
            // unlock. All other features only.
            i = Integer.MAX_VALUE
                    & ~android.app.admin.DevicePolicyManager.KEYGUARD_DISABLE_FINGERPRINT
                    & ~android.app.admin.DevicePolicyManager.KEYGUARD_DISABLE_FACE
                    & ~android.app.admin.DevicePolicyManager.KEYGUARD_DISABLE_IRIS;
        } else {
            i = 0;
        }
        devicePolicyManager.setKeyguardDisabledFeatures(componentName, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$16() throws Exception {
        return Settings.Global.getInt(getContentResolver(), "stay_on_while_plugged_in", 0) != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$17(boolean z) throws Exception {
        this.dpm.setGlobalSetting(this.admin, "stay_on_while_plugged_in", z ? "7" : "0");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$18() throws Exception {
        return Settings.Global.getInt(getContentResolver(), "auto_time", 0) != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$19(boolean z) throws Exception {
        this.dpm.setGlobalSetting(this.admin, "auto_time", z ? "1" : "0");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildDeviceToggles$20() throws Exception {
        return AdbWifiBoot.enabled(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDeviceToggles$21(boolean z) throws Exception {
        AdbWifiBoot.setEnabled(this, z);
    }

    private String qualityName(int i) {
        switch (i) {
            case 0:
                return "unspecified (none)";
            case 65536:
                return "something (any lock)";
            case PKIFailureInfo.unsupportedVersion /* 131072 */:
                return "numeric PIN";
            case 196608:
                return "numeric complex";
            case PKIFailureInfo.transactionIdInUse /* 262144 */:
                return "alphabetic";
            case 327680:
                return "alphanumeric";
            case 393216:
                return "complex";
            default:
                return "quality " + i;
        }
    }

    private void buildPassword() {
        this.root.addView(Ui.section(this, "Password policy"), Ui.wrap(0, 10, 0, 0, this));
        this.root.addView(Ui.body(this, "Current: " + qualityName(this.dpm.getPasswordQuality(this.admin)) + ", min length " + this.dpm.getPasswordMinimumLength(this.admin) + ". Android enforces these at next password set; a current password that no longer qualifies prompts to change it."));
        Button button = Ui.button(this, "Set password quality…", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda21
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildPassword$23(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 8, 0, 0, this));
        addNumericPolicy("Minimum password length (0 = none)", new IntGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda22
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.IntGet
            public final int get() throws Exception { // M2: IntGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildPassword$24();
            }
        }, new IntSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda23
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.IntSet
            public final void set(int i) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildPassword$25(i);
            }
        }, null);
        addNumericPolicy("Password expiration, days (0 = never)", new IntGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda24
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.IntGet
            public final int get() throws Exception { // M2: IntGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildPassword$26();
            }
        }, new IntSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda25
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.IntSet
            public final void set(int i) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildPassword$27(i);
            }
        }, null);
        addNumericPolicy("Max failed passwords before wipe (0 = never)", new IntGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda26
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.IntGet
            public final int get() throws Exception { // M2: IntGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildPassword$28();
            }
        }, new IntSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda27
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.IntSet
            public final void set(int i) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildPassword$29(i);
            }
        }, "When failed unlock attempts reach this number, Android WIPES THE DEVICE — all data erased, no undo. Anyone holding the phone can trigger it by guessing wrong. Set it anyway?");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPassword$23(View view) {
        final int[] iArr = {0, 65536, PKIFailureInfo.unsupportedVersion, 196608, PKIFailureInfo.transactionIdInUse, 327680, 393216};
        final String[] strArr = new String[7];
        for (int i = 0; i < 7; i++) {
            strArr[i] = qualityName(iArr[i]);
        }
        Ui.dialogBuilder(this).setTitle("Password quality").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda36
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                DeviceOwnerPoliciesActivity.this.lambda$buildPassword$22(iArr, strArr, dialogInterface, i2);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPassword$22(int[] iArr, String[] strArr, DialogInterface dialogInterface, int i) {
        try {
            this.dpm.setPasswordQuality(this.admin, iArr[i]);
            audit("Password quality -> " + strArr[i]);
            toast("Password quality: " + qualityName(this.dpm.getPasswordQuality(this.admin)));
        } catch (Exception e) {
            toast("Refused: " + err(e));
        }
        refreshReadout();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$buildPassword$24() throws Exception {
        return this.dpm.getPasswordMinimumLength(this.admin);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPassword$25(int i) throws Exception {
        this.dpm.setPasswordMinimumLength(this.admin, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$buildPassword$26() throws Exception {
        return (int) (this.dpm.getPasswordExpirationTimeout(this.admin) / DateUtils.MILLIS_PER_DAY);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPassword$27(int i) throws Exception {
        this.dpm.setPasswordExpirationTimeout(this.admin, ((long) i) * DateUtils.MILLIS_PER_DAY);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$buildPassword$28() throws Exception {
        return this.dpm.getMaximumFailedPasswordsForWipe(this.admin);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPassword$29(int i) throws Exception {
        this.dpm.setMaximumFailedPasswordsForWipe(this.admin, i);
    }

    private void addNumericPolicy(final String str, final IntGet intGet, final IntSet intSet, final String str2) {
        this.root.addView(Ui.text(this, str, 15.0f, Ui.TEXT), Ui.wrap(0, 10, 0, 0, this));
        LinearLayout linearLayoutRow = Ui.row(this);
        final EditText editTextInput = Ui.input(this, "value");
        editTextInput.setInputType(2);
        try {
            editTextInput.setText(String.valueOf(intGet.get()));
        } catch (Exception e) {
        }
        editTextInput.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(editTextInput);
        Button buttonSmallButton = Ui.smallButton(this, "Apply");
        linearLayoutRow.addView(buttonSmallButton);
        this.root.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 0, this));
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$addNumericPolicy$32(editTextInput, intSet, intGet, str, str2, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addNumericPolicy$32(final EditText editText, final IntSet intSet, final IntGet intGet, final String str, String str2, View view) {
        try {
            final int i = Integer.parseInt(editText.getText().toString().trim());
            if (i < 0) {
                toast("Value cannot be negative.");
                return;
            }
            final Runnable runnable = new Runnable() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda37
                @Override // java.lang.Runnable
                public final void run() {
                    DeviceOwnerPoliciesActivity.this.lambda$addNumericPolicy$30(intSet, i, intGet, editText, str);
                }
            };
            if (i > 0 && str2 != null) {
                Ui.dialogBuilder(this).setTitle(str).setMessage(str2).setPositiveButton("Set it", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda38
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i2) {
                        runnable.run();
                    }
                }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
            } else {
                runnable.run();
            }
        } catch (Exception e) {
            toast("Enter a number.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addNumericPolicy$30(IntSet intSet, int i, IntGet intGet, EditText editText, String str) {
        try {
            intSet.set(i);
            int i2 = intGet.get();
            editText.setText(String.valueOf(i2));
            audit(str + " -> " + i2);
            toast(str + ": " + i2);
        } catch (Exception e) {
            toast("Refused: " + err(e));
            audit(str + " -> " + i + " REFUSED " + err(e));
        }
        refreshReadout();
    }

    private List<ApplicationInfo> installedApps() {
        try {
            return getPackageManager().getInstalledApplications(PKIFailureInfo.unsupportedVersion);
        } catch (Exception e) {
            return new ArrayList();
        }
    }

    private String permissionPolicyName(int i) {
        switch (i) {
            case 1:
                return "auto-grant";
            case 2:
                return "auto-deny";
            default:
                return "prompt (default)";
        }
    }

    private void buildAppManagement() {
        this.root.addView(Ui.section(this, "App management"), Ui.wrap(0, 10, 0, 0, this));
        this.root.addView(Ui.body(this, "Pick an app to toggle its state. Control itself cannot be hidden or suspended — that would trap you out of this screen."));
        Button button = Ui.button(this, "Hide / unhide app…", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$35(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Suspend / unsuspend app…", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$38(view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Block / unblock uninstall…", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$41(view);
            }
        });
        this.root.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        Button button4 = Ui.button(this, "Default permission grant policy…", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$43(view);
            }
        });
        this.root.addView(button4, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppManagement$35(View view) {
        pickApp("Hide / unhide", "visible", Ui.STATUSBAR_HIDDEN, new AppState() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda50
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.AppState
            public final boolean isOn(String str) throws Exception { // M2: AppState.isOn declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$33(str);
            }
        }, new AppAction() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda51
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.AppAction
            public final String run(String str, boolean z) throws Exception { // M2: AppAction.run declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$34(str, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildAppManagement$33(String str) throws Exception {
        return !this.dpm.isApplicationHidden(this.admin, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$buildAppManagement$34(String str, boolean z) throws Exception {
        boolean applicationHidden = this.dpm.setApplicationHidden(this.admin, str, !z);
        boolean zIsApplicationHidden = this.dpm.isApplicationHidden(this.admin, str);
        audit("Hide " + str + " -> " + zIsApplicationHidden);
        return str + (zIsApplicationHidden ? " hidden" : " visible") + (applicationHidden ? "" : " (Android reported failure)");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppManagement$38(View view) {
        pickApp("Suspend / unsuspend", "unsuspended", "suspended", new AppState() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda30
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.AppState
            public final boolean isOn(String str) throws Exception { // M2: AppState.isOn declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$36(str);
            }
        }, new AppAction() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda31
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.AppAction
            public final String run(String str, boolean z) throws Exception { // M2: AppAction.run declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$37(str, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildAppManagement$36(String str) throws Exception {
        return !this.dpm.isPackageSuspended(this.admin, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$buildAppManagement$37(String str, boolean z) throws Exception {
        String[] packagesSuspended = this.dpm.setPackagesSuspended(this.admin, new String[]{str}, !z);
        boolean zIsPackageSuspended = this.dpm.isPackageSuspended(this.admin, str);
        audit("Suspend " + str + " -> " + zIsPackageSuspended);
        return str + (zIsPackageSuspended ? " suspended" : " unsuspended") + ((packagesSuspended == null || packagesSuspended.length <= 0) ? "" : " (Android reported failure)");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppManagement$41(View view) {
        pickApp("Block uninstall", "uninstall blocked", "uninstall allowed", new AppState() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda52
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.AppState
            public final boolean isOn(String str) throws Exception { // M2: AppState.isOn declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$39(str);
            }
        }, new AppAction() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda53
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.AppAction
            public final String run(String str, boolean z) throws Exception { // M2: AppAction.run declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$40(str, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildAppManagement$39(String str) throws Exception {
        return this.dpm.isUninstallBlocked(this.admin, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$buildAppManagement$40(String str, boolean z) throws Exception {
        this.dpm.setUninstallBlocked(this.admin, str, z);
        boolean zIsUninstallBlocked = this.dpm.isUninstallBlocked(this.admin, str);
        audit("Uninstall blocked " + str + " -> " + zIsUninstallBlocked);
        return str + (zIsUninstallBlocked ? " uninstall blocked" : " uninstall allowed");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppManagement$43(View view) {
        final int[] iArr = {0, 1, 2};
        final String[] strArr = {"Prompt (default)", "Auto-grant", "Auto-deny"};
        Ui.dialogBuilder(this).setTitle("Permission policy").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda20
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeviceOwnerPoliciesActivity.this.lambda$buildAppManagement$42(iArr, strArr, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppManagement$42(int[] iArr, String[] strArr, DialogInterface dialogInterface, int i) {
        try {
            this.dpm.setPermissionPolicy(this.admin, iArr[i]);
            audit("Permission policy -> " + strArr[i]);
            toast("Permission policy: " + permissionPolicyName(this.dpm.getPermissionPolicy(this.admin)));
        } catch (Exception e) {
            toast("Refused: " + err(e));
        }
        refreshReadout();
    }

    private void pickApp(final String str, String str2, String str3, final AppState appState, final AppAction appAction) {
        boolean zIsOn;
        final PackageManager packageManager = getPackageManager();
        List<ApplicationInfo> listInstalledApps = installedApps();
        Collections.sort(listInstalledApps, new Comparator() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda55
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                PackageManager packageManager2 = packageManager;
                return String.valueOf(((ApplicationInfo) obj).loadLabel(packageManager2)).compareToIgnoreCase(String.valueOf(((ApplicationInfo) obj2).loadLabel(packageManager2)));
            }
        });
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 8.0f), iDp, Ui.dp(this, 8.0f));
        linearLayoutColumn.addView(Ui.body(this, "Switch on = " + str2 + " · switch off = " + str3 + "."));
        for (ApplicationInfo applicationInfo : listInstalledApps) {
            final String str4 = applicationInfo.packageName;
            LinearLayout linearLayoutRow = Ui.row(this);
            TextView textViewText = Ui.text(this, String.valueOf(applicationInfo.loadLabel(packageManager)) + StringUtils.LF + str4, 14.0f, Ui.TEXT);
            linearLayoutRow.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
            final Switch r7 = new Switch(this);
            try {
                zIsOn = appState.isOn(str4);
            } catch (Exception e) {
                zIsOn = false;
            }
            r7.setChecked(zIsOn);
            r7.setContentDescription(String.valueOf(applicationInfo.loadLabel(packageManager)) + StringUtils.SPACE + str2);
            if (str4.equals(getPackageName())) {
                r7.setEnabled(false);
            } else {
                // M2: jadx alias r1 (final, reassigned each iteration) dropped; r1 was always r7
                r7.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda56
                    @Override // android.widget.CompoundButton.OnCheckedChangeListener
                    public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                        DeviceOwnerPoliciesActivity.this.lambda$pickApp$45(appAction, str4, str, appState, r7, compoundButton, z);
                    }
                });
                textViewText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda57
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        Switch r0 = r7;
                        r0.setChecked(!r0.isChecked());
                    }
                });
            }
            linearLayoutRow.addView(r7);
            linearLayoutColumn.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 0, this));
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        Ui.dialogBuilder(this).setTitle(str).setView(scrollView).setPositiveButton("Done", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pickApp$45(AppAction appAction, String str, String str2, AppState appState, Switch r7, CompoundButton compoundButton, boolean z) {
        if (Boolean.TRUE.equals(compoundButton.getTag())) {
            return;
        }
        try {
            toast(appAction.run(str, z));
        } catch (Exception e) {
            toast("Refused: " + err(e));
            audit(str2 + StringUtils.SPACE + str + " REFUSED " + err(e));
        }
        try {
            z = appState.isOn(str);
        } catch (Exception e2) {
        }
        r7.setTag(Boolean.TRUE);
        r7.setChecked(z);
        r7.setTag(null);
        refreshReadout();
    }

    private void buildKiosk() {
        this.root.addView(Ui.section(this, "Kiosk / lock task"), Ui.wrap(0, 10, 0, 0, this));
        this.root.addView(Ui.body(this, "Lock task pins Control as the only app. The Stop button stays on this screen, and Android's own exit (hold Back + Recents) also works — you cannot be trapped."));
        Button button = Ui.button(this, "Allow Control in lock task", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda44
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildKiosk$47(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Start lock task (kiosk)", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda45
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildKiosk$48(view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Stop lock task", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildKiosk$49(view);
            }
        });
        this.root.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        Button button4 = Ui.button(this, "Clear lock task packages", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda47
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildKiosk$50(view);
            }
        });
        this.root.addView(button4, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildKiosk$47(View view) {
        try {
            this.dpm.setLockTaskPackages(this.admin, new String[]{getPackageName()});
            audit("Lock task packages -> Control only");
            toast("Lock task allowed for Control.");
        } catch (Exception e) {
            toast("Refused: " + err(e));
        }
        refreshReadout();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildKiosk$48(View view) {
        try {
            if (!this.dpm.isLockTaskPermitted(getPackageName())) {
                this.dpm.setLockTaskPackages(this.admin, new String[]{getPackageName()});
            }
            KioskLock277.apply(this);
            startLockTask();
            audit("Lock task started");
        } catch (Exception e) {
            toast("Could not start lock task: " + err(e));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildKiosk$49(View view) {
        try {
            stopLockTask();
            KioskLock277.restore(this);
            audit("Lock task stopped");
            toast("Lock task stopped.");
        } catch (Exception e) {
            toast("Not in lock task: " + err(e));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildKiosk$50(View view) {
        try {
            this.dpm.setLockTaskPackages(this.admin, new String[0]);
            audit("Lock task packages cleared");
            toast("Lock task packages cleared.");
        } catch (Exception e) {
            toast("Refused: " + err(e));
        }
        refreshReadout();
    }

    private void buildSystem() {
        this.root.addView(Ui.section(this, "System"), Ui.wrap(0, 10, 0, 0, this));
        addTextPolicy("Organization name", new TextGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda40
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.TextGet
            public final String get() throws Exception { // M2: TextGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildSystem$51();
            }
        }, new TextSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda41
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.TextSet
            public final void set(String str) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildSystem$52(str);
            }
        });
        addTextPolicy("Lock screen info text", new TextGet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda42
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.TextGet
            public final String get() throws Exception { // M2: TextGet.get declares throws Exception
                return DeviceOwnerPoliciesActivity.this.lambda$buildSystem$53();
            }
        }, new TextSet() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda43
            @Override // app.control.launcher.DeviceOwnerPoliciesActivity.TextSet
            public final void set(String str) throws Exception {
                DeviceOwnerPoliciesActivity.this.lambda$buildSystem$54(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$buildSystem$51() throws Exception {
        CharSequence organizationName = this.dpm.getOrganizationName(this.admin);
        return organizationName == null ? "" : organizationName.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSystem$52(String str) throws Exception {
        DevicePolicyManager devicePolicyManager = this.dpm;
        ComponentName componentName = this.admin;
        if (str.isEmpty()) {
            str = null;
        }
        devicePolicyManager.setOrganizationName(componentName, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$buildSystem$53() throws Exception {
        CharSequence deviceOwnerLockScreenInfo = this.dpm.getDeviceOwnerLockScreenInfo();
        return deviceOwnerLockScreenInfo == null ? "" : deviceOwnerLockScreenInfo.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSystem$54(String str) throws Exception {
        DevicePolicyManager devicePolicyManager = this.dpm;
        ComponentName componentName = this.admin;
        if (str.isEmpty()) {
            str = null;
        }
        devicePolicyManager.setDeviceOwnerLockScreenInfo(componentName, str);
    }

    private void addTextPolicy(final String str, final TextGet textGet, final TextSet textSet) {
        this.root.addView(Ui.text(this, str, 15.0f, Ui.TEXT), Ui.wrap(0, 10, 0, 0, this));
        LinearLayout linearLayoutRow = Ui.row(this);
        final EditText editTextInput = Ui.input(this, str);
        try {
            editTextInput.setText(textGet.get());
        } catch (Exception e) {
        }
        editTextInput.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(editTextInput);
        Button buttonSmallButton = Ui.smallButton(this, "Apply");
        linearLayoutRow.addView(buttonSmallButton);
        this.root.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 0, this));
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda39
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$addTextPolicy$55(editTextInput, textSet, textGet, str, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addTextPolicy$55(EditText editText, TextSet textSet, TextGet textGet, String str, View view) {
        try {
            textSet.set(editText.getText().toString().trim());
            String str2 = textGet.get();
            editText.setText(str2);
            audit(str + " -> \"" + str2 + "\"");
            toast(str + " set.");
        } catch (Exception e) {
            toast("Refused: " + err(e));
            audit(str + " REFUSED " + err(e));
        }
        refreshReadout();
    }

    private void buildLockWipe() {
        this.root.addView(Ui.section(this, "Lock, wipe, remove"), Ui.wrap(0, 10, 0, 0, this));
        Button button = Ui.button(this, "Lock this phone now", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildLockWipe$56(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Wipe device…", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildLockWipe$58(view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Remove Control as device owner…", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda34
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeviceOwnerPoliciesActivity.this.lambda$buildLockWipe$60(view);
            }
        });
        this.root.addView(button3, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildLockWipe$56(View view) {
        try {
            this.dpm.lockNow();
            audit("Lock now from policy screen");
        } catch (Exception e) {
            toast("Lock refused: " + err(e));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildLockWipe$58(View view) {
        final EditText editText = new EditText(this);
        editText.setHint("Type WIPE to confirm");
        Ui.dialogBuilder(this).setTitle("Wipe this device?").setMessage("This erases the phone — all accounts, apps, photos and files, including external storage. It cannot be undone. Type WIPE to confirm.").setView(editText).setPositiveButton("Wipe device", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda60
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeviceOwnerPoliciesActivity.this.lambda$buildLockWipe$57(editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildLockWipe$57(EditText editText, DialogInterface dialogInterface, int i) {
        if (!"WIPE".equals(editText.getText().toString().trim().toUpperCase(Locale.US))) {
            toast("Not wiped — confirmation did not match.");
            return;
        }
        audit("WIPE confirmed from policy screen");
        try {
            this.dpm.wipeData(1);
        } catch (Exception e) {
            toast("Wipe refused: " + err(e));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildLockWipe$60(View view) {
        Ui.dialogBuilder(this).setTitle("Remove device owner?").setMessage("Control stops being device owner. Policies on this screen stop applying; Samsung features return after a restart. Getting device owner back means running setup again.").setPositiveButton("Remove", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeviceOwnerPoliciesActivity$$ExternalSyntheticLambda48
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeviceOwnerPoliciesActivity.this.lambda$buildLockWipe$59(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildLockWipe$59(DialogInterface dialogInterface, int i) {
        String str;
        try {
            this.dpm.clearDeviceOwnerApp(getPackageName());
            audit("Device owner removed from policy screen");
            if (isOwner()) {
                str = "Android still reports Control as device owner.";
            } else {
                str = "Device owner removed. Restart the phone.";
            }
            toast(str);
            recreate();
        } catch (Exception e) {
            toast("Refused: " + err(e));
        }
    }
}
