/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsAdminActivity extends ThemedActivity {
    private static final int REQ_ADMIN = 7003;
    private TextView adminStatus;
    private TextView displayStatus;
    private Button ownerSetupButton;
    private boolean ownerSetupRunning;
    private TextView ownerStatus;
    private Button removeOwnerButton;

    public static void openFullscreen(Context context) {
        Intent intent = new Intent(context, (Class<?>) SettingsAdminActivity.class);
        intent.addFlags(268533760);
        try {
            context.startActivity(intent);
        } catch (Exception e) {
        }
    }

    public static boolean isSettingsAdminIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !SettingsAdminActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Device admin"));
        linearLayoutColumn.addView(Ui.body(this, "Device admin lets Control lock this phone for real (the LOCK text command and the button below), and erase it only through the two-step WIPE DEVICE text command. It is not root, it cannot read your messages or files, and it does not affect Deep view or the shell bridge. Turn it off here any time."));
        this.adminStatus = Ui.text(this, "", 15.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.adminStatus, Ui.wrap(0, 8, 0, 0, this));
        Button button = Ui.button(this, "Turn device admin on / off", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Lock this phone now", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "Device Owner setup"), Ui.wrap(0, 18, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Device Owner is Android's strongest management role. Android will not grant it while any account is on the phone, and it gives Control no way to remove accounts for you. Setup tries two roads. First, through the privileged helper: temporarily mark phone setup as unfinished, set Control as device owner, then restore the setup setting exactly — no account is touched. If that is refused, setup temporarily disables every app that creates your accounts (including Google Play services), sets Control as device owner while Android cannot see the accounts, then re-enables everything — on success and on failure, verified each time; Google services and notifications pause for that short window. No account is deleted, no data is wiped, no factory reset. If Android still detects the accounts, setup restores everything and names the accounts to remove by hand instead. Android allows only one device owner."));
        linearLayoutColumn.addView(Ui.body(this, "Samsung warning: while any device owner is set, Secure Folder, Samsung Pass, Smart Switch restore, Samsung Kids, and the Galaxy Store stop working. They come back after the device owner is removed and the phone restarts. Control can remove its own device-owner status with the button below once it is granted."), Ui.wrap(0, 8, 0, 0, this));
        this.ownerStatus = Ui.text(this, "", 14.0f, Ui.ACCENT);
        this.ownerStatus.setTextIsSelectable(true);
        linearLayoutColumn.addView(this.ownerStatus, Ui.wrap(0, 10, 0, 0, this));
        this.ownerSetupButton = Ui.button(this, "Run device owner setup", true);
        this.ownerSetupButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutColumn.addView(this.ownerSetupButton, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Open Android account settings", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutColumn.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        this.removeOwnerButton = Ui.button(this, "Remove Control as device owner", false);
        this.removeOwnerButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutColumn.addView(this.removeOwnerButton, Ui.wrap(0, 8, 0, 0, this));
        Button button4 = Ui.button(this, "Device owner policies (TestDPC)", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutColumn.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        this.displayStatus = Ui.text(this, "", 14.0f, Ui.DIM);
        linearLayoutColumn.addView(this.displayStatus, Ui.wrap(0, 12, 0, 0, this));
        Button button5 = Ui.button(this, "Disable display", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutColumn.addView(button5, Ui.wrap(0, 8, 0, 0, this));
        Button button6 = Ui.button(this, "Add fingerprint", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAdminActivity.this.lambda$onCreate$8(view);
            }
        });
        linearLayoutColumn.addView(button6, Ui.wrap(0, 8, 0, 0, this));
        Switch r9 = new Switch(this);
        r9.setText("Kiosk while display off");
        r9.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_DISPLAY_OFF_KIOSK, true));
        r9.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda9
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                SettingsAdminActivity.this.lambda$onCreate$9(compoundButton, z);
            }
        });
        linearLayoutColumn.addView(r9, Ui.wrap(0, 12, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Display off pins Control in kiosk (lock task) mode so nothing else can come forward while the display is off. Fingerprint unlock exits kiosk and display off together. Needs Control as device owner; without it, display off proceeds unpinned. Releasing the grip also starts display off in kiosk when \"Grip controls display\" is on."), Ui.wrap(0, 4, 0, 0, this));
        AdminAccount.addSettingsRows(this, linearLayoutColumn);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        if (AdminControl.isActive(this)) {
            AdminControl.deactivate(this);
            Toast.makeText(this, "Device admin off.", 0).show();
        } else {
            startActivityForResult(AdminControl.activationIntent(this), REQ_ADMIN);
        }
        refreshStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        if (AdminControl.isActive(this)) {
            new Thread(new Runnable() { // from class: app.control.launcher.SettingsAdminActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsAdminActivity.this.lambda$onCreate$1();
                }
            }, "admin-lock-sleep").start();
            return;
        }
        Prefs.get(this).edit().putBoolean(Prefs.KEY_APP_LOCKED, true).apply();
        Toast.makeText(this, "Device admin is off — locking Control's screens only, not the whole phone.", 1).show();
        startActivity(new Intent(this, (Class<?>) LockActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        boolean z = false;
        try {
            ShellBridgeClient.Response responseInputKey = ShellBridgeClient.inputKey(this, 223);
            if (responseInputKey != null && responseInputKey.ok) {
                z = true;
            }
        } catch (Exception e) {
        }
        if (!z) {
            AdminControl.lockNow(this, BridgeControl.ORIGIN_UI, "");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        runDeviceOwnerSetup();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        if (!DeviceOwnerSetup.openAccountSettings(this)) {
            Toast.makeText(this, "Open Settings → Accounts and backup → Manage accounts.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        boolean z;
        String str;
        DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getSystemService("device_policy");
        String str2 = "";
        if (devicePolicyManager != null) {
            try {
                devicePolicyManager.clearDeviceOwnerApp(getPackageName());
            } catch (Exception e) {
                String simpleName = e.getClass().getSimpleName();
                if (e.getMessage() != null) {
                    str2 = ": " + e.getMessage();
                }
                str2 = simpleName + str2;
                z = false;
            }
        }
        z = !DeviceOwnerSetup.isDeviceOwner(this);
        if (z) {
            str = "Device owner removed. Restart the phone to restore Samsung features.";
        } else {
            str = "Could not remove device owner" + (str2.isEmpty() ? "." : ": " + str2);
        }
        Toast.makeText(this, str, 1).show();
        refreshStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        startActivity(new Intent(this, (Class<?>) DeviceOwnerPoliciesActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        if (!DisplayLockActivity.fingerprintReady(this)) {
            Toast.makeText(this, "Add a fingerprint first — Android stores fingerprints, and Display off uses them to enable the display.", 1).show();
            DisplayLockActivity.openFingerprintEnrollment(this);
        } else {
            DisplayLockActivity.openFullscreen(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        if (!DisplayLockActivity.openFingerprintEnrollment(this)) {
            Toast.makeText(this, "Open Settings → Biometrics and security → Fingerprints.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(CompoundButton compoundButton, boolean z) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_DISPLAY_OFF_KIOSK, z).apply();
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i == REQ_ADMIN) {
            refreshStatus();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        refreshStatus();
        if (!this.ownerSetupRunning && !DeviceOwnerSetup.leftoverDisabled(this).isEmpty()) {
            this.ownerSetupRunning = true;
            if (this.ownerStatus != null) {
                this.ownerStatus.setText("Re-enabling apps an earlier setup left disabled…");
            }
            DeviceOwnerSetup.recoverLeftovers(this, new AnonymousClass1());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.SettingsAdminActivity$1, reason: invalid class name */
    class AnonymousClass1 implements DeviceOwnerSetup.Callback {
        AnonymousClass1() {
        }

        @Override // app.control.launcher.DeviceOwnerSetup.Callback
        public void onStatus(String str) {
        }

        @Override // app.control.launcher.DeviceOwnerSetup.Callback
        public void onDone(boolean z, final String str) {
            SettingsAdminActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsAdminActivity$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onDone$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$0(String str) {
            SettingsAdminActivity.this.ownerSetupRunning = false;
            SettingsAdminActivity.this.refreshStatus();
            if (SettingsAdminActivity.this.ownerStatus != null && str != null && !str.isEmpty()) {
                SettingsAdminActivity.this.ownerStatus.setText(str);
            }
        }
    }

    private void runDeviceOwnerSetup() {
        if (this.ownerSetupRunning) {
            return;
        }
        if (DeviceOwnerSetup.isDeviceOwner(this)) {
            refreshStatus();
            Toast.makeText(this, "Control is already the device owner.", 0).show();
            return;
        }
        this.ownerSetupRunning = true;
        if (this.ownerSetupButton != null) {
            this.ownerSetupButton.setEnabled(false);
        }
        if (this.ownerStatus != null) {
            this.ownerStatus.setText("Starting device owner setup…");
        }
        DeviceOwnerSetup.run(this, new AnonymousClass2());
    }

    /* JADX INFO: renamed from: app.control.launcher.SettingsAdminActivity$2, reason: invalid class name */
    class AnonymousClass2 implements DeviceOwnerSetup.Callback {
        AnonymousClass2() {
        }

        @Override // app.control.launcher.DeviceOwnerSetup.Callback
        public void onStatus(final String str) {
            SettingsAdminActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsAdminActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (SettingsAdminActivity.this.ownerStatus != null) {
                SettingsAdminActivity.this.ownerStatus.setText(str);
            }
        }

        @Override // app.control.launcher.DeviceOwnerSetup.Callback
        public void onDone(boolean z, final String str) {
            SettingsAdminActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsAdminActivity$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onDone$1(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(String str) {
            SettingsAdminActivity.this.ownerSetupRunning = false;
            SettingsAdminActivity.this.refreshStatus();
            if (SettingsAdminActivity.this.ownerStatus != null) {
                SettingsAdminActivity.this.ownerStatus.setText(str);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshStatus() {
        String str;
        String str2;
        boolean zIsActive = AdminControl.isActive(this);
        if (this.adminStatus != null) {
            TextView textView = this.adminStatus;
            if (zIsActive) {
                str2 = "Device admin: on — LOCK locks the phone; WIPE DEVICE can erase it.";
            } else {
                str2 = "Device admin: off — LOCK locks Control's screens only.";
            }
            textView.setText(str2);
        }
        if (this.ownerStatus != null && !this.ownerSetupRunning) {
            boolean zIsDeviceOwner = DeviceOwnerSetup.isDeviceOwner(this);
            TextView textView2 = this.ownerStatus;
            if (zIsDeviceOwner) {
                str = "Device Owner: Control is the device owner.";
            } else {
                str = "Device Owner: not granted. Run setup to make Control the device owner.";
            }
            textView2.setText(str);
            if (this.ownerSetupButton != null) {
                this.ownerSetupButton.setEnabled(!zIsDeviceOwner);
            }
            if (this.removeOwnerButton != null) {
                this.removeOwnerButton.setEnabled(zIsDeviceOwner);
            }
        }
        if (this.displayStatus != null) {
            if (DisplayLockActivity.fingerprintReady(this)) {
                this.displayStatus.setText("Display off: the screen and backlight turn off and fingerprint enables the display. The screen also enables on its own when the phone locks, and turns off whenever the phone is locked, or after 10 seconds with no fingerprint detected. If no sleep road is available, Control holds a black lock at 0% brightness with automatic brightness disabled while held, then returned to automatic when it enables. Add fingerprint enrolls more fingers.\nLast unlock road: " + Prefs.get(this).getString(Prefs.KEY_LAST_UNLOCK_ROAD, "none yet") + "\n\nLast unlock timeline:\n" + UnlockTimeline.read(this));
                this.displayStatus.setTextIsSelectable(true);
                return;
            }
            this.displayStatus.setText("Display off needs a fingerprint. Use Add fingerprint — Android stores fingerprints, and Display off uses them to enable the display.");
        }
    }
}
