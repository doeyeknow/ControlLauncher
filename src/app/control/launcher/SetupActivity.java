/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.role.RoleManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.net.VpnService;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.StringUtils;

public class SetupActivity extends ThemedActivity {
    private static final int REQ_SETUP_HOME = 7505;
    private static final int REQ_SETUP_IMPORT = 7503;
    private static final int REQ_SETUP_PERMS = 7501;
    private static final int REQ_SETUP_SPECIAL = 7504;
    private static final int REQ_SETUP_VPN = 7502;
    private static final String STATE_STEP = "setup_step";
    private boolean busy;
    private TextView checklist;
    private List<SetupEnableAll.Item> enableItems;
    private boolean grantSequence;
    private boolean pairThenOwner;
    private LinearLayout root;
    private TextView statusLine;
    private int tapIndex;
    private int step = 0;
    private final List<EnableRow> enableRows = new ArrayList();
    private final List<SetupEnableAll.Item> tapQueue = new ArrayList();

    private static final class EnableRow {
        Button action;
        SetupEnableAll.Item item;
        TextView status;

        private EnableRow() {
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (bundle != null) {
            this.step = SetupFlow.clampStep(bundle.getInt("setup_step", this.step));
        } else {
            this.step = restoredStep();
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        this.root = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        this.root.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(this.root);
        setContentView(scrollView);
        showStep(this.step);
    }

    private int restoredStep() {
        SharedPreferences sharedPreferences = Prefs.get(this);
        int iMigrateOldStep = 0;
        int i = sharedPreferences.getInt("setup_step", 0);
        if (!sharedPreferences.getBoolean(Prefs.KEY_SETUP_FLOW_V3, false)) {
            if (sharedPreferences.contains("setup_step") && !sharedPreferences.getBoolean(Prefs.KEY_FIRSTRUN_DONE, false)) {
                if (sharedPreferences.getBoolean(Prefs.KEY_SETUP_FLOW_V2, false)) {
                    iMigrateOldStep = SetupFlow.migrateV2Step(i);
                } else {
                    iMigrateOldStep = SetupFlow.migrateOldStep(i);
                }
            }
            sharedPreferences.edit().putBoolean(Prefs.KEY_SETUP_FLOW_V2, true).putBoolean(Prefs.KEY_SETUP_FLOW_V3, true).putInt("setup_step", iMigrateOldStep).apply();
            i = iMigrateOldStep;
        }
        return SetupFlow.clampStep(i);
    }

    @Override // android.app.Activity
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putInt("setup_step", this.step);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.pairThenOwner && !this.busy && this.step == 0 && Prefs.get(this).getBoolean(Prefs.KEY_ADB_PAIRED, false) && !DeviceOwnerSetup.isDeviceOwner(this)) {
            this.pairThenOwner = false;
            runDeviceOwnerSetup();
        }
        refreshChecklist();
        refreshEnableRows();
        if (this.step == 1 || this.step == 0) {
            refreshStatusLine();
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.step > 0) {
            showStep(SetupFlow.prevStep(this.step));
        } else {
            finish();
        }
    }

    private Set<Integer> skippedSteps() {
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        String string = Prefs.get(this).getString(Prefs.KEY_SETUP_SKIPPED, "");
        if (string != null) {
            for (String str : string.split(",")) {
                try {
                    linkedHashSet.add(Integer.valueOf(Integer.parseInt(str.trim())));
                } catch (Exception e) {
                }
            }
        }
        return linkedHashSet;
    }

    private void recordSkip(int i) {
        Set<Integer> setSkippedSteps = skippedSteps();
        setSkippedSteps.add(Integer.valueOf(i));
        StringBuilder sb = new StringBuilder();
        Iterator<Integer> it = setSkippedSteps.iterator();
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append(iIntValue);
        }
        Prefs.get(this).edit().putString(Prefs.KEY_SETUP_SKIPPED, sb.toString()).apply();
    }

    private boolean stepDone(int i) {
        switch (i) {
            case 0:
                return DeviceOwnerSetup.isDeviceOwner(this);
            case 1:
                return Prefs.get(this).getBoolean(Prefs.KEY_ADB_PAIRED, false);
            case 2:
                Iterator<SetupEnableAll.Item> it = SetupEnableAll.items(this).iterator();
                while (it.hasNext()) {
                    if (!SetupEnableAll.isDone(this, it.next())) {
                        return false;
                    }
                }
                return true;
            default:
                return i < this.step || skippedSteps().contains(Integer.valueOf(i));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshChecklist() {
        String str;
        if (this.checklist == null) {
            return;
        }
        Set<Integer> setSkippedSteps = skippedSteps();
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < 6) {
            if (i > 0) {
                sb.append(StringUtils.LF);
            }
            if (stepDone(i)) {
                str = "✓";
            } else {
                str = setSkippedSteps.contains(Integer.valueOf(i)) ? "–" : "○";
            }
            int i2 = i + 1;
            sb.append(str).append(StringUtils.SPACE).append(i2).append(". ").append(SetupFlow.stepLabel(i));
            if (i == this.step) {
                sb.append("  ← you are here");
            } else if (!stepDone(i) && setSkippedSteps.contains(Integer.valueOf(i))) {
                sb.append(" (skipped)");
            }
            i = i2;
        }
        this.checklist.setText(sb.toString());
    }

    private void showStep(int i) {
        this.step = SetupFlow.clampStep(i);
        Prefs.get(this).edit().putInt("setup_step", this.step).apply();
        this.enableRows.clear();
        this.statusLine = null;
        this.root.removeAllViews();
        this.root.addView(Ui.section(this, "Setup · step " + (this.step + 1) + " of 6 · " + SetupFlow.stepLabel(this.step)));
        this.checklist = Ui.body(this, "");
        this.root.addView(this.checklist, Ui.wrap(0, 8, 0, 0, this));
        switch (this.step) {
            case 0:
                showDeviceOwnerStep();
                break;
            case 1:
                showAdbPairStep();
                break;
            case 2:
                showEnableAllStep();
                break;
            case 3:
                showNameStep();
                break;
            case 4:
                showImportStep();
                break;
            case 5:
                showThemeStep();
                break;
            default:
                showAdbPairStep();
                break;
        }
        refreshChecklist();
    }

    private void advance() {
        if (SetupFlow.completesSetup(this.step)) {
            finishSetup();
        } else {
            showStep(SetupFlow.nextStep(this.step));
        }
    }

    private void skip() {
        recordSkip(this.step);
        advance();
    }

    private void finishSetup() {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_FIRSTRUN_DONE, true).remove("setup_step").apply();
        // 3.389: account creation claims its 5-digit
        // Control number by default, no extra tap.
        NumberMigration389.ensureFiveDigit(this);
        finish();
    }

    private void addContinueSkip(String str, String str2) {
        Button button = Ui.button(this, str, true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda22
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$addContinueSkip$0(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 20, 0, 0, this));
        Button button2 = Ui.button(this, str2, false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda23
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$addContinueSkip$1(view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addContinueSkip$0(View view) {
        advance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addContinueSkip$1(View view) {
        skip();
    }

    private TextView addStatusLine() {
        this.statusLine = Ui.text(this, "", 14.0f, Ui.ACCENT);
        this.statusLine.setTextIsSelectable(true);
        this.root.addView(this.statusLine, Ui.wrap(0, 12, 0, 0, this));
        return this.statusLine;
    }

    private void refreshStatusLine() {
        String str;
        String str2;
        if (this.statusLine == null || this.busy) {
            return;
        }
        if (this.step == 1) {
            boolean z = Prefs.get(this).getBoolean(Prefs.KEY_ADB_PAIRED, false);
            TextView textView = this.statusLine;
            if (z) {
                str2 = "✓ Paired. " + PrivilegedHelperClient.statusLine(this);
            } else {
                str2 = "Not paired yet.";
            }
            textView.setText(str2);
            return;
        }
        if (this.step == 0) {
            TextView textView2 = this.statusLine;
            if (DeviceOwnerSetup.isDeviceOwner(this)) {
                str = "✓ Control is the device owner.";
            } else {
                str = "Control is not the device owner yet.";
            }
            textView2.setText(str);
        }
    }

    private void showAdbPairStep() {
        String str;
        this.root.addView(Ui.screenTitle(this, "Wireless ADB"), Ui.wrap(0, 14, 0, 0, this));
        boolean zIsDeviceOwner = DeviceOwnerSetup.isDeviceOwner(this);
        boolean z = Prefs.get(this).getBoolean(Prefs.KEY_ADB_PAIRED, false);
        LinearLayout linearLayout = this.root;
        if (zIsDeviceOwner) {
            str = "Control is device owner, so it starts wireless debugging itself — no Developer-options trip — and re-asserts it after every reboot. Pairing Control with this phone once lets it run the privileged helper as the shell user; after that the bridge and helper restart by themselves.";
        } else {
            str = "Pairing Control with this phone's wireless debugging lets it run the privileged helper as the shell user — the road deep control uses. Pair once; after that the bridge and helper restart by themselves. With device owner (previous step) wireless debugging also restarts itself after reboot.";
        }
        linearLayout.addView(Ui.body(this, str));
        this.root.addView(Ui.body(this, "1. Turn on Developer options and Wireless debugging (the button below opens it in a popup).\n2. In Wireless debugging, tap “Pair device with pairing code” — a 6-digit code shows.\n3. Type that code here and tap Pair, keeping the code dialog open. Or tap “Pair via notification” and type the code into the notification instead."), Ui.wrap(0, 10, 0, 0, this));
        Button button = Ui.button(this, "Open Wireless debugging", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showAdbPairStep$2(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 14, 0, 0, this));
        final EditText editTextInput = Ui.input(this, "6-digit pairing code");
        editTextInput.setInputType(2);
        this.root.addView(editTextInput, Ui.wrap(0, 12, 0, 0, this));
        Button button2 = Ui.button(this, "Pair", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showAdbPairStep$3(editTextInput, view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 10, 0, 0, this));
        Button button3 = Ui.button(this, "Pair via notification", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showAdbPairStep$4(view);
            }
        });
        this.root.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        Button button4 = Ui.button(this, "Start helper and verify", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showAdbPairStep$5(view);
            }
        });
        this.root.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        addStatusLine();
        refreshStatusLine();
        addContinueSkip("Continue to enable everything", "Skip pairing for now");
        if (zIsDeviceOwner) {
            SetupEnableAll.autoRunIfOwner(this, "wireless ADB step");
        }
        if (!z) {
            String strMaybePrompt = PairingNotifier.maybePrompt(this, false);
            if (this.statusLine != null && strMaybePrompt != null && !strMaybePrompt.isEmpty()) {
                this.statusLine.setText(strMaybePrompt);
                return;
            }
            return;
        }
        verifyHelper();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAdbPairStep$2(View view) {
        openDeveloperOptionsPopup();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAdbPairStep$3(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.length() != 6) {
            Toast.makeText(this, "The pairing code is 6 digits.", 1).show();
        } else {
            runPairing(strTrim);
            editText.setText("");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAdbPairStep$4(View view) {
        String strMaybePrompt = PairingNotifier.maybePrompt(this, true);
        if (this.statusLine != null) {
            this.statusLine.setText(strMaybePrompt);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAdbPairStep$5(View view) {
        verifyHelper();
    }

    private void runPairing(String str) {
        if (this.busy) {
            return;
        }
        this.busy = true;
        if (this.statusLine != null) {
            this.statusLine.setText("Pairing attempt started…");
        }
        AdbStarter.pair(this, str, new AnonymousClass1());
    }

    /* JADX INFO: renamed from: app.control.launcher.SetupActivity$1, reason: invalid class name */
    class AnonymousClass1 implements AdbStarter.Callback {
        AnonymousClass1() {
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onStatus(final String str) {
            SetupActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SetupActivity$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (SetupActivity.this.statusLine != null) {
                SetupActivity.this.statusLine.setText(str);
            }
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onDone(final boolean z, final String str) {
            SetupActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SetupActivity$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onDone$1(str, z);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(String str, boolean z) {
            SetupActivity.this.busy = false;
            if (SetupActivity.this.statusLine != null) {
                SetupActivity.this.statusLine.setText(str);
            }
            SetupActivity.this.refreshChecklist();
            if (z && SetupActivity.this.pairThenOwner) {
                SetupActivity.this.pairThenOwner = false;
                SetupActivity.this.runDeviceOwnerSetup();
            } else if (z) {
                SetupActivity.this.verifyHelper();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void verifyHelper() {
        if (this.busy) {
            return;
        }
        this.busy = true;
        if (this.statusLine != null) {
            this.statusLine.setText("Starting the privileged helper…");
        }
        new Thread(new Runnable() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                SetupActivity.this.lambda$verifyHelper$7();
            }
        }, "setup-verify-helper").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$verifyHelper$7() {
        final PrivilegedHelperClient.Result resultStart = PrivilegedHelperClient.start(this);
        final boolean zIsRunning = PrivilegedHelperClient.isRunning();
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda25
            @Override // java.lang.Runnable
            public final void run() {
                SetupActivity.this.lambda$verifyHelper$6(zIsRunning, resultStart);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$verifyHelper$6(boolean z, PrivilegedHelperClient.Result result) {
        String str;
        this.busy = false;
        if (this.statusLine != null) {
            TextView textView = this.statusLine;
            if (z) {
                str = "✓ Helper answering — " + PrivilegedHelperClient.statusLine(this);
            } else {
                str = "Helper not answering yet: " + result.message;
            }
            textView.setText(str);
        }
        refreshChecklist();
    }

    private void openDeveloperOptionsPopup() {
        Bundle bundleDeveloperOptionsPopupOptions = InstalledApps.developerOptionsPopupOptions(this);
        Intent intentWirelessDebuggingIntent = wirelessDebuggingIntent();
        if (intentWirelessDebuggingIntent != null) {
            try {
                startActivity(intentWirelessDebuggingIntent, bundleDeveloperOptionsPopupOptions);
                return;
            } catch (Exception e) {
            }
        }
        try {
            Intent intent = new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS");
            intent.addFlags(268435456);
            startActivity(intent, bundleDeveloperOptionsPopupOptions);
        } catch (Exception e2) {
        }
        Toast.makeText(this, "Enable Wireless debugging, then select Pair with code.", 1).show();
    }

    private Intent wirelessDebuggingIntent() {
        PackageManager packageManager = getPackageManager();
        Intent intent = new Intent("android.service.quicksettings.action.QS_TILE_PREFERENCES");
        intent.setPackage("com.android.settings");
        intent.putExtra("android.intent.extra.COMPONENT_NAME", new ComponentName("com.android.settings", "com.android.settings.development.qstile.DevelopmentTiles$WirelessDebugging"));
        intent.addFlags(268435456);
        ResolveInfo resolveInfoResolveActivity = packageManager.resolveActivity(intent, 0);
        if (resolveInfoResolveActivity != null && resolveInfoResolveActivity.activityInfo != null && "com.android.settings".equals(resolveInfoResolveActivity.activityInfo.packageName) && resolveInfoResolveActivity.activityInfo.exported) {
            return intent;
        }
        return null;
    }

    private void showDeviceOwnerStep() {
        this.root.addView(Ui.screenTitle(this, "Device owner"), Ui.wrap(0, 14, 0, 0, this));
        this.root.addView(Ui.body(this, "Setup starts with device owner — Android's strongest management role. Once Control has it, wireless ADB starts itself and permissions and settings are set automatically. A QR-provisioned phone already is device owner before first launch. On this phone, setup tries two roads. First, through the privileged helper: temporarily mark phone setup as unfinished, set Control as device owner, then restore the setup setting exactly — no account is touched. If that is refused, setup temporarily disables every app that creates your accounts (including Google Play services), sets Control as device owner while Android cannot see the accounts, then re-enables everything — on success and on failure, verified each time; Google services and notifications pause for that short window. No account is deleted, no data is wiped, no factory reset. If Android still detects the accounts, setup restores everything and names the accounts to remove by hand instead. Android allows only one device owner."));
        this.root.addView(Ui.body(this, "Samsung warning: while any device owner is set, Secure Folder, Samsung Pass, Smart Switch restore, Samsung Kids, and the Galaxy Store stop working. They come back after the device owner is removed and the phone restarts. Control can remove its own device-owner status in Settings → Device admin once it is granted."), Ui.wrap(0, 10, 0, 0, this));
        if (!Prefs.get(this).getBoolean(Prefs.KEY_ADB_PAIRED, false) && !DeviceOwnerSetup.isDeviceOwner(this)) {
            this.root.addView(Ui.body(this, "The in-app road needs the shell bridge once. Open Wireless debugging (button below), tap “Pair device with pairing code”, type the 6-digit code here and tap Pair — device owner setup then runs by itself. Or pair via notification."), Ui.wrap(0, 10, 0, 0, this));
            Button button = Ui.button(this, "Open Wireless debugging", false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda13
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    SetupActivity.this.lambda$showDeviceOwnerStep$8(view);
                }
            });
            this.root.addView(button, Ui.wrap(0, 10, 0, 0, this));
            final EditText editTextInput = Ui.input(this, "6-digit pairing code");
            editTextInput.setInputType(2);
            this.root.addView(editTextInput, Ui.wrap(0, 12, 0, 0, this));
            Button button2 = Ui.button(this, "Pair, then set device owner", true);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda14
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    SetupActivity.this.lambda$showDeviceOwnerStep$9(editTextInput, view);
                }
            });
            this.root.addView(button2, Ui.wrap(0, 10, 0, 0, this));
            Button button3 = Ui.button(this, "Pair via notification, then set device owner", false);
            button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda15
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    SetupActivity.this.lambda$showDeviceOwnerStep$10(view);
                }
            });
            this.root.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        }
        Button button4 = Ui.button(this, "Run device owner setup", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showDeviceOwnerStep$11(view);
            }
        });
        this.root.addView(button4, Ui.wrap(0, 14, 0, 0, this));
        Button button5 = Ui.button(this, "Provisioning profiles (QR for another phone)", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showDeviceOwnerStep$12(view);
            }
        });
        this.root.addView(button5, Ui.wrap(0, 8, 0, 0, this));
        Button button6 = Ui.button(this, "Set up another device (USB-C cable)", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showDeviceOwnerStep$13(view);
            }
        });
        this.root.addView(button6, Ui.wrap(0, 8, 0, 0, this));
        this.root.addView(Ui.body(this, "Fresh phone with developer options blocked? Factory reset it, tap the setup welcome screen six times, and scan this QR — Android installs Control and sets it device owner with no debugging needed. Same QR and a USB web installer are at launcher.eyeknow.app/install.html."), Ui.wrap(0, 8, 0, 0, this));
        Button button7 = Ui.button(this, "Open Android account settings", false);
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showDeviceOwnerStep$14(view);
            }
        });
        this.root.addView(button7, Ui.wrap(0, 8, 0, 0, this));
        addStatusLine();
        refreshStatusLine();
        addContinueSkip("Continue to wireless ADB", "Skip device owner for now");
        if (DeviceOwnerSetup.isDeviceOwner(this)) {
            SetupEnableAll.autoRunIfOwner(this, "device-owner step");
            if (this.statusLine != null) {
                this.statusLine.setText("✓ Control is the device owner — wireless ADB and permissions are being set automatically.");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDeviceOwnerStep$8(View view) {
        openDeveloperOptionsPopup();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDeviceOwnerStep$9(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.length() != 6) {
            Toast.makeText(this, "The pairing code is 6 digits.", 1).show();
            return;
        }
        this.pairThenOwner = true;
        runPairing(strTrim);
        editText.setText("");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDeviceOwnerStep$10(View view) {
        this.pairThenOwner = true;
        String strMaybePrompt = PairingNotifier.maybePrompt(this, true);
        if (this.statusLine != null) {
            this.statusLine.setText(strMaybePrompt);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDeviceOwnerStep$11(View view) {
        runDeviceOwnerSetup();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDeviceOwnerStep$12(View view) {
        ProvisioningProfiles.showManager(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDeviceOwnerStep$13(View view) {
        startActivity(new Intent(this, (Class<?>) UsbAdbSetupActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDeviceOwnerStep$14(View view) {
        if (!DeviceOwnerSetup.openAccountSettings(this)) {
            Toast.makeText(this, "Open Settings → Accounts and backup → Manage accounts.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void runDeviceOwnerSetup() {
        if (this.busy) {
            return;
        }
        if (DeviceOwnerSetup.isDeviceOwner(this)) {
            if (this.statusLine != null) {
                this.statusLine.setText("✓ Control is already the device owner.");
            }
            refreshChecklist();
        } else {
            this.busy = true;
            if (this.statusLine != null) {
                this.statusLine.setText("Starting device owner setup…");
            }
            DeviceOwnerSetup.run(this, new AnonymousClass2());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.SetupActivity$2, reason: invalid class name */
    class AnonymousClass2 implements DeviceOwnerSetup.Callback {
        AnonymousClass2() {
        }

        @Override // app.control.launcher.DeviceOwnerSetup.Callback
        public void onStatus(final String str) {
            SetupActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SetupActivity$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (SetupActivity.this.statusLine != null) {
                SetupActivity.this.statusLine.setText(str);
            }
        }

        @Override // app.control.launcher.DeviceOwnerSetup.Callback
        public void onDone(final boolean z, final String str) {
            SetupActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SetupActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onDone$1(str, z);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(String str, boolean z) {
            SetupActivity.this.busy = false;
            if (SetupActivity.this.statusLine != null) {
                SetupActivity.this.statusLine.setText(str);
            }
            SetupActivity.this.refreshChecklist();
            if (z) {
                SetupEnableAll.autoRunIfOwner(SetupActivity.this, "device owner granted");
            }
        }
    }

    private void showEnableAllStep() {
        String str;
        String str2;
        this.root.addView(Ui.screenTitle(this, "Enable everything"), Ui.wrap(0, 14, 0, 0, this));
        boolean zIsDeviceOwner = DeviceOwnerSetup.isDeviceOwner(this);
        LinearLayout linearLayout = this.root;
        if (zIsDeviceOwner) {
            str = "Control is device owner, so this step already ran automatically — app permissions, wireless debugging, home app, kiosk — each verified by read-back below. The rows still marked “needs your tap” are the ones Android reserves for you, even for the device owner; the button walks you through those screens one at a time.";
        } else {
            str = "Control is not device owner, so Android asks Allow for each permission group and each special access has its own toggle. One tap walks the whole sequence; anything declined can be granted later in Settings. Run the device-owner step first and most of this becomes automatic.";
        }
        linearLayout.addView(Ui.body(this, str));
        if (zIsDeviceOwner) {
            str2 = "Do the remaining manual taps";
        } else {
            str2 = "Grant permissions";
        }
        Button button = Ui.button(this, str2, true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showEnableAllStep$15(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 16, 0, 0, this));
        addStatusLine();
        this.enableItems = SetupEnableAll.items(this);
        Iterator<SetupEnableAll.Item> it = this.enableItems.iterator();
        while (it.hasNext()) {
            this.root.addView(enableRowView(it.next()), Ui.wrap(0, 12, 0, 0, this));
        }
        addContinueSkip("Continue", "Skip the rest");
        refreshEnableRows();
        runEnableAll(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showEnableAllStep$15(View view) {
        runEnableAll(true);
    }

    private View enableRowView(final SetupEnableAll.Item item) {
        LinearLayout linearLayoutCard = Ui.card(this);
        int iDp = Ui.dp(this, 12.0f);
        linearLayoutCard.setPadding(iDp, iDp, iDp, iDp);
        linearLayoutCard.addView(Ui.text(this, item.title, 16.0f, Ui.TEXT));
        linearLayoutCard.addView(Ui.body(this, item.why), Ui.wrap(0, 4, 0, 0, this));
        EnableRow enableRow = new EnableRow();
        enableRow.item = item;
        enableRow.status = Ui.text(this, "", 13.0f, Ui.DIM);
        enableRow.status.setTextIsSelectable(true);
        linearLayoutCard.addView(enableRow.status, Ui.wrap(0, 6, 0, 0, this));
        enableRow.action = Ui.smallButton(this, item.kind == 2 ? "Open setting" : "Enable");
        enableRow.action.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda21
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$enableRowView$16(item, view);
            }
        });
        linearLayoutCard.addView(enableRow.action);
        this.enableRows.add(enableRow);
        return linearLayoutCard;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enableRowView$16(SetupEnableAll.Item item, View view) {
        enableOne(item);
    }

    private void refreshEnableRows() {
        String str;
        for (EnableRow enableRow : this.enableRows) {
            boolean zIsDone = SetupEnableAll.isDone(this, enableRow.item);
            if (zIsDone) {
                str = "✓ Enabled";
            } else if (enableRow.item.kind == 2) {
                str = "Needs your tap";
            } else {
                str = "Not enabled yet";
            }
            if (!enableRow.item.outcome.isEmpty()) {
                str = str + " — " + enableRow.item.outcome;
            }
            enableRow.status.setText(str);
            enableRow.status.setTextColor(zIsDone ? Ui.ACCENT : Ui.DIM);
            enableRow.action.setVisibility(zIsDone ? 8 : 0);
        }
        refreshChecklist();
    }

    private void runEnableAll(final boolean z) {
        if (this.busy || this.enableItems == null) {
            return;
        }
        this.busy = true;
        this.grantSequence = z;
        if (this.statusLine != null) {
            this.statusLine.setText("Enabling automatically…");
        }
        new Thread(new Runnable() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda26
            @Override // java.lang.Runnable
            public final void run() {
                SetupActivity.this.lambda$runEnableAll$18(z);
            }
        }, "setup-enable-all").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runEnableAll$18(final boolean z) {
        final String strRunAutoPass = SetupEnableAll.runAutoPass(this, this.enableItems);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                SetupActivity.this.lambda$runEnableAll$17(z, strRunAutoPass);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runEnableAll$17(boolean z, String str) {
        String str2;
        int i = 0;
        this.busy = false;
        refreshEnableRows();
        if (!z) {
            Iterator<SetupEnableAll.Item> it = this.enableItems.iterator();
            while (it.hasNext()) {
                if (!SetupEnableAll.isDone(this, it.next())) {
                    i++;
                }
            }
            if (this.statusLine != null) {
                TextView textView = this.statusLine;
                if (i == 0) {
                    str2 = " Everything is enabled.";
                } else {
                    str2 = StringUtils.SPACE + i + " row" + (i == 1 ? "" : "s") + " still need" + (i == 1 ? "s" : "") + " your tap — the button walks them.";
                }
                textView.setText(str + str2);
                return;
            }
            return;
        }
        if (this.statusLine != null) {
            this.statusLine.setText(str);
        }
        List<String> listRuntimeGranted = SetupEnableAll.runtimeGranted(this);
        if (!listRuntimeGranted.isEmpty()) {
            requestPermissions((String[]) listRuntimeGranted.toArray(new String[0]), REQ_SETUP_PERMS);
        } else {
            startTapQueue();
        }
    }

    private void enableOne(final SetupEnableAll.Item item) {
        if (item.kind == 2) {
            this.grantSequence = false;
            openTapSetting(item, REQ_SETUP_SPECIAL);
        } else {
            if (this.busy) {
                return;
            }
            this.busy = true;
            new Thread(new Runnable() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SetupActivity.this.lambda$enableOne$20(item);
                }
            }, "setup-enable-one").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enableOne$20(final SetupEnableAll.Item item) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(item);
        SetupEnableAll.runAutoPass(this, arrayList);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                SetupActivity.this.lambda$enableOne$19(item);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enableOne$19(SetupEnableAll.Item item) {
        this.busy = false;
        refreshEnableRows();
        if (!SetupEnableAll.isDone(this, item) && (item.id.equals("home") || item.id.equals("listener") || item.id.equals("accessibility") || item.id.equals("install"))) {
            this.grantSequence = false;
            openTapSetting(item, REQ_SETUP_SPECIAL);
        } else if (item.kind == 1) {
            List<String> listRuntimeGranted = SetupEnableAll.runtimeGranted(this);
            if (!listRuntimeGranted.isEmpty()) {
                this.grantSequence = false;
                requestPermissions((String[]) listRuntimeGranted.toArray(new String[0]), REQ_SETUP_PERMS);
            }
        }
    }

    private void startTapQueue() {
        this.tapQueue.clear();
        this.tapIndex = 0;
        if (this.enableItems != null) {
            for (SetupEnableAll.Item item : this.enableItems) {
                if (item.kind == 2) {
                    this.tapQueue.add(item);
                }
            }
        }
        nextTap();
    }

    private void nextTap() {
        while (this.tapIndex < this.tapQueue.size() && SetupEnableAll.isDone(this, this.tapQueue.get(this.tapIndex))) {
            this.tapIndex++;
        }
        if (this.tapIndex >= this.tapQueue.size()) {
            this.grantSequence = false;
            refreshEnableRows();
            if (this.statusLine != null) {
                this.statusLine.setText("Enable pass done — anything declined can be granted later in Settings, or re-run setup.");
                return;
            }
            return;
        }
        List<SetupEnableAll.Item> list = this.tapQueue;
        int i = this.tapIndex;
        this.tapIndex = i + 1;
        openTapSetting(list.get(i), REQ_SETUP_SPECIAL);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:5:0x000c  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private void openTapSetting(SetupEnableAll.Item item, int i) {
        byte b = -1; // M2: string-switch default (unknown id falls to default case)
        try {
            String str = item.id;
            switch (str.hashCode()) {
                case -1882128253:
                    b = !str.equals("write_settings") ? (byte) -1 : (byte) 9;
                    break;
                case -1091287984:
                    if (str.equals("overlay")) {
                        b = 4;
                    }
                    break;
                case -331239923:
                    if (str.equals(SceneStats.BATTERY)) {
                        b = 6;
                    }
                    break;
                case -213139122:
                    if (str.equals("accessibility")) {
                        b = 3;
                    }
                    break;
                case -101115303:
                    if (str.equals("all_files")) {
                        b = 10;
                    }
                    break;
                case 99610:
                    if (str.equals("dnd")) {
                        b = ConstantPoolEntry.CP_InterfaceMethodref;
                    }
                    break;
                case 116980:
                    if (str.equals("vpn")) {
                        b = 8;
                    }
                    break;
                case 3208415:
                    if (str.equals("home")) {
                        b = 0;
                    }
                    break;
                case 111574433:
                    if (str.equals("usage")) {
                        b = 5;
                    }
                    break;
                case 1346159796:
                    if (str.equals("listener")) {
                        b = 2;
                    }
                    break;
                case 1429828318:
                    if (str.equals("assistant")) {
                        b = 1;
                    }
                    break;
                case 1957569947:
                    if (str.equals("install")) {
                        b = 7;
                    }
                    break;
                default:
                    break;
            }
            switch (b) {
                case 0:
                    HomeRole.request(this, REQ_SETUP_HOME);
                    break;
                case 1:
                    RoleManager roleManager = (RoleManager) getSystemService(RoleManager.class);
                    if (roleManager != null && roleManager.isRoleAvailable("android.app.role.ASSISTANT") && !roleManager.isRoleHeld("android.app.role.ASSISTANT")) {
                        startActivityForResult(roleManager.createRequestRoleIntent("android.app.role.ASSISTANT"), i);
                    } else {
                        startActivityForResult(new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"), i);
                    }
                    break;
                case 2:
                    startActivityForResult(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"), i);
                    break;
                case 3:
                    startActivityForResult(new Intent("android.settings.ACCESSIBILITY_SETTINGS"), i);
                    break;
                case 4:
                    startActivityForResult(OverlayRingService.overlaySettingsIntent(this), i);
                    break;
                case 5:
                    startActivityForResult(new Intent("android.settings.USAGE_ACCESS_SETTINGS"), i);
                    break;
                case 6:
                    startActivityForResult(new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", Uri.parse("package:" + getPackageName())), i);
                    break;
                case 7:
                    startActivityForResult(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + getPackageName())), i);
                    break;
                case 8:
                    Intent intentPrepare = VpnService.prepare(this);
                    if (intentPrepare == null) {
                        refreshEnableRows();
                        if (this.grantSequence) {
                            nextTap();
                        }
                    } else {
                        startActivityForResult(intentPrepare, REQ_SETUP_VPN);
                    }
                    break;
                case 9:
                case 10:
                case 11:
                    startActivityForResult(AllPermissions.specialIntent(this, item.id), i);
                    break;
                default:
                    if (this.grantSequence) {
                        nextTap();
                    }
                    break;
            }
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't open that setting — you can grant it later in Settings.", 1).show();
            if (this.grantSequence) {
                nextTap();
            }
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == REQ_SETUP_PERMS) {
            refreshEnableRows();
            if (this.grantSequence) {
                startTapQueue();
            }
        }
    }

    private void showNameStep() {
        this.root.addView(Ui.screenTitle(this, "What should Control call you?"), Ui.wrap(0, 14, 0, 0, this));
        this.root.addView(Ui.body(this, "This is the name other phones see in chat and on the walkie-talkie — one name for both. It lives in your profile, and you can change it later in Settings → Profile & backup."));
        final EditText editTextInput = Ui.input(this, "Your name");
        String strDisplayNameStored = Profile.displayNameStored(this);
        if (!strDisplayNameStored.isEmpty()) {
            editTextInput.setText(strDisplayNameStored);
        }
        this.root.addView(editTextInput, Ui.wrap(0, 18, 0, 0, this));
        Button button = Ui.button(this, "Continue", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showNameStep$21(editTextInput, view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 16, 0, 0, this));
        Button button2 = Ui.button(this, "Skip for now", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showNameStep$22(view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showNameStep$21(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (!strTrim.isEmpty()) {
            Profile.setDisplayName(this, strTrim);
        }
        advance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showNameStep$22(View view) {
        skip();
    }

    private void showImportStep() {
        this.root.addView(Ui.screenTitle(this, "Bring your profile?"), Ui.wrap(0, 14, 0, 0, this));
        this.root.addView(Ui.body(this, "Moving from another phone? Import the profile you exported there — your home screen, filters, contacts and chat account come with it. Importing replaces this phone's current profile, including the name from the last step: the imported profile's name wins."));
        Button button = Ui.button(this, "Import your profile", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showImportStep$23(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 18, 0, 0, this));
        Button button2 = Ui.button(this, "Start fresh", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showImportStep$24(view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showImportStep$23(View view) {
        startActivityForResult(new Intent(this, (Class<?>) ImportActivity.class), REQ_SETUP_IMPORT);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showImportStep$24(View view) {
        Profile.save(this);
        advance();
    }

    private void showThemeStep() {
        this.root.addView(Ui.screenTitle(this, "Light or dark?"), Ui.wrap(0, 14, 0, 0, this));
        this.root.addView(Ui.body(this, "Pick how Control looks. You can switch any time in Settings → Appearance."));
        boolean zIsLightTheme = Ui.isLightTheme(this);
        this.root.addView(themeCard(UiTheme.DARK, "Dark", "The calm dark look Control has always had.", !zIsLightTheme), Ui.wrap(0, 16, 0, 0, this));
        this.root.addView(themeCard(UiTheme.LIGHT, "Light", "Light grounds, same green.", zIsLightTheme), Ui.wrap(0, 10, 0, 0, this));
        Button button = Ui.button(this, "Done — open Control", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$showThemeStep$25(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 20, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showThemeStep$25(View view) {
        finishSetup();
    }

    private View themeCard(final UiTheme uiTheme, String str, String str2, boolean z) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(Ui.roundedStroke(this, uiTheme.bg, 14.0f, z ? uiTheme.accent : uiTheme.line));
        int iDp = Ui.dp(this, 14.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackground(Ui.roundedStroke(this, uiTheme.surface, 9.0f, uiTheme.line));
        linearLayout2.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        linearLayout2.addView(Ui.text(this, str, 17.0f, uiTheme.text));
        linearLayout2.addView(Ui.text(this, str2, 13.0f, uiTheme.dim));
        Button button = new Button(this);
        button.setText("Button");
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setMinHeight(Ui.dp(this, 40.0f));
        button.setBackground(Ui.rounded(this, uiTheme.accent, 9.0f));
        button.setTextColor(uiTheme.accentInk);
        linearLayout2.addView(button, Ui.wrap(0, 8, 0, 0, this));
        linearLayout.addView(linearLayout2);
        if (z) {
            linearLayout.addView(Ui.text(this, "Selected", 13.0f, uiTheme.accent), Ui.wrap(0, 8, 0, 0, this));
        }
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SetupActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SetupActivity.this.lambda$themeCard$26(uiTheme, view);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$themeCard$26(UiTheme uiTheme, View view) {
        boolean z = uiTheme == UiTheme.LIGHT;
        if (!(z ? "light" : "dark").equals(Ui.themeId(this)) || z != Ui.isLightTheme(this)) {
            Ui.applyDarkLight(this, z);
            recreate();
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i == REQ_SETUP_SPECIAL || i == REQ_SETUP_HOME) {
            refreshEnableRows();
            if (this.grantSequence) {
                nextTap();
            }
        }
        if (i == REQ_SETUP_VPN) {
            refreshEnableRows();
            if (this.grantSequence) {
                nextTap();
                return;
            }
            return;
        }
        if (i == REQ_SETUP_IMPORT && i2 == -1) {
            Prefs.get(this).edit().putBoolean(Prefs.KEY_FIRSTRUN_DONE, false).apply();
            showStep(5);
        }
    }
}
