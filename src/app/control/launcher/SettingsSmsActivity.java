/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.Toast;
import java.util.ArrayList;

public class SettingsSmsActivity extends ThemedActivity {
    private static final int REQ_SMS = 7002;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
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
        linearLayoutColumn.addView(Ui.screenTitle(this, "SMS remote control"));
        Switch r5 = new Switch(this);
        r5.setText("Enable SMS remote control");
        r5.setTextColor(Ui.TEXT);
        r5.setTextSize(16.0f);
        r5.setChecked(Profile.smsControlEnabled(this));
        r5.setPadding(0, Ui.dp(this, 10.0f), 0, Ui.dp(this, 10.0f));
        r5.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.SettingsSmsActivity$$ExternalSyntheticLambda0
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                SettingsSmsActivity.this.lambda$onCreate$0(compoundButton, z);
            }
        });
        linearLayoutColumn.addView(r5);
        linearLayoutColumn.addView(new SmsPanel(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(CompoundButton compoundButton, boolean z) {
        Profile.setSmsControlEnabled(this, z);
        if (z) {
            requestSmsPermissionsIfNeeded();
            if (Profile.smsSecretHash(this).isEmpty()) {
                Toast.makeText(this, "Set a command secret and mark at least one contact as Controller.", 1).show();
            }
        }
    }

    private void requestSmsPermissionsIfNeeded() {
        ArrayList arrayList = new ArrayList();
        if (checkSelfPermission("android.permission.RECEIVE_SMS") != 0) {
            arrayList.add("android.permission.RECEIVE_SMS");
        }
        if (checkSelfPermission("android.permission.SEND_SMS") != 0) {
            arrayList.add("android.permission.SEND_SMS");
        }
        if (checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0) {
            arrayList.add("android.permission.ACCESS_FINE_LOCATION");
        }
        if (!arrayList.isEmpty()) {
            requestPermissions((String[]) arrayList.toArray(new String[0]), REQ_SMS);
        }
    }
}
