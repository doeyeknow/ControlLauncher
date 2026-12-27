/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class DeepViewSettingsActivity extends ThemedActivity {
    private TextView captivePortalStatus;
    private Switch captivePortalSwitch;
    private boolean syncingCaptiveSwitch;

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) DeepViewSettingsActivity.class));
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Deep view settings"));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "How Deep view works"));
        linearLayoutColumn.addView(Ui.body(this, "Deep view uses Control's own shell bridge — a separate process started through adb so it runs as Android's shell user. It exposes fixed reads plus a governed control set, and only Control can ask it for them. A shell process does not survive reboot; once Deep view has run, Control's auto-restart watches the bridge and brings it back by itself after a reboot while wireless debugging stays on. No root is required when adb starts it."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Pairing"));
        linearLayoutColumn.addView(Ui.body(this, "1. Developer options → Wireless debugging → turn it ON.\n2. Tap “Pair device with pairing code” there.\n3. In Deep view, tap Enter pairing code and type the 6-digit code.\n\nPairing runs through the bundled native adb client. The phone stores its key; from then on the bridge restarts itself after every reboot while wireless debugging is on. The code itself is never stored."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "If the bridge is down"));
        linearLayoutColumn.addView(Ui.body(this, "Turn Wireless debugging on and give it a moment — the bridge starts and restarts itself. Deep view shows the live status."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Terminal & tools"));
        linearLayoutColumn.addView(Ui.body(this, "The terminal, Activity Manager, Window Manager, and /bin tools run over the ADB shell channel as the shell user. Wireless debugging must be on and the native adb key paired. They talk to the phone's debugging service, not to the bridge."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Look buttons"));
        linearLayoutColumn.addView(Ui.body(this, "The Look buttons send only an operation name. For AppOps, the field is a package name and is validated. For the log, the field is only a substring filter applied after a fixed logcat read. Live log streams new lines as Android writes them."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Radio switches"));
        linearLayoutColumn.addView(Ui.body(this, "Radio switches (Wi-Fi, Bluetooth, mobile data, NFC, airplane mode) live on the Connections screen — hold anywhere on a launcher page for the circle menu, then Connections. While Deep view is on, the switches there become real; without it, Android keeps radio switches system-only."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Captive portal"));
        linearLayoutColumn.addView(Ui.body(this, "Disable Android's captive-portal login page on this phone. This writes captive_portal_mode=0 through the bridge; turning it back off restores the normal prompt mode."));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(Ui.text(this, "Disable captive portal login page", 16.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.captivePortalSwitch = new Switch(this);
        this.syncingCaptiveSwitch = true;
        this.captivePortalSwitch.setChecked(captivePortalMode() == 0);
        this.syncingCaptiveSwitch = false;
        this.captivePortalSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeepViewSettingsActivity$$ExternalSyntheticLambda2
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                DeepViewSettingsActivity.this.lambda$onCreate$0(compoundButton, z);
            }
        });
        linearLayoutRow.addView(this.captivePortalSwitch);
        linearLayoutColumn.addView(linearLayoutRow, Ui.wrap(0, 10, 0, 0, this));
        this.captivePortalStatus = Ui.text(this, captivePortalStatusText(), 13.0f, Ui.DIM);
        this.captivePortalStatus.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(this.captivePortalStatus, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Security boundary"));
        linearLayoutColumn.addView(Ui.body(this, "Allowlist only: process/service/log/AppOps reads, plus the named governed controls on the Deep controls screen. No general shell command endpoint for other apps. The bridge checks Control's app UID on its local socket and requires Control's private token. Every control attempt is audited."));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(CompoundButton compoundButton, boolean z) {
        if (!this.syncingCaptiveSwitch) {
            setCaptivePortalDisabled(z);
        }
    }

    private int captivePortalMode() {
        try {
            return Settings.Global.getInt(getContentResolver(), "captive_portal_mode", 1);
        } catch (Exception e) {
            return 1;
        }
    }

    private String captivePortalStatusText() {
        int iCaptivePortalMode = captivePortalMode();
        if (iCaptivePortalMode == 0) {
            return "captive_portal_mode=0 — login page disabled";
        }
        return iCaptivePortalMode == 2 ? "captive_portal_mode=2 — avoid bad Wi-Fi" : "captive_portal_mode=1 — normal prompt";
    }

    private void setCaptivePortalDisabled(final boolean z) {
        this.captivePortalSwitch.setEnabled(false);
        this.captivePortalStatus.setText("Writing captive_portal_mode…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepViewSettingsActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewSettingsActivity.this.lambda$setCaptivePortalDisabled$2(z);
            }
        }, "captive-portal-mode").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setCaptivePortalDisabled$2(final boolean z) {
        final ShellBridgeClient.Response response = BridgeControl.settingPut(this, BridgeControl.ORIGIN_UI, "global", "captive_portal_mode", z ? "0" : "1");
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewSettingsActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewSettingsActivity.this.lambda$setCaptivePortalDisabled$1(response, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setCaptivePortalDisabled$1(ShellBridgeClient.Response response, boolean z) {
        this.captivePortalSwitch.setEnabled(true);
        this.syncingCaptiveSwitch = true;
        this.captivePortalSwitch.setChecked(captivePortalMode() == 0);
        this.syncingCaptiveSwitch = false;
        if (response != null && response.ok) {
            this.captivePortalStatus.setText(captivePortalStatusText());
            Toast.makeText(this, z ? "Captive portal login page disabled." : "Captive portal prompt restored.", 0).show();
        } else {
            this.captivePortalStatus.setText("Bridge could not write it: " + ((response == null || response.error == null) ? "no answer" : response.error) + " — restart the bridge once after updating, then try again.");
        }
    }
}
