/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsAboutActivity extends ThemedActivity {
    private int versionTaps;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        int i;
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        String str = "unknown";
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            str = packageInfo.versionName;
            i = packageInfo.versionCode;
        } catch (Exception e) {
            i = 0;
        }
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "About Control"));
        TextView textViewBody = Ui.body(this, "Control " + str + " (build " + i + ")");
        textViewBody.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsAboutActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsAboutActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(textViewBody);
        linearLayoutColumn.addView(Ui.body(this, "One launcher that decides what this phone shows you: three swipe pages (Browser, Home, Messages), all apps in the ring on a bottom-edge swipe up, a hold-anywhere circle menu, notification control, an ad filter, a browser with reader view, chat, and a 50-channel walkie-talkie."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "What's honest in this build"));
        linearLayoutColumn.addView(Ui.body(this, "• Chat runs on Control's own relay: no accounts, your profile key is the identity. Messages are sealed with each conversation's channel key and the relay stores ciphertext only — but it does see who talks and when, and anyone holding a channel key can read that channel. It is not Signal-grade end-to-end encryption.\n• Walkie private channels: the key gates and seals every road — Wi-Fi mesh, Bluetooth, LAN, and the relay alike (membership on the relay is a signed add by a member; the key itself travels only as sound — join sounds and contact cards played aloud). Open channels are public by design.\n• SMS remote control is authenticated, not encrypted — your carrier can read texts.\n• Device admin is not root; Deep view is a fixed, audited set of shell operations, never a general shell, and it stops at every reboot until restarted.\n• Your profile exports encrypted, always. Your identity key travels inside that encrypted file — anyone holding it is you. A background photo stays on this device by design."));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        onVersionTap();
    }

    private void onVersionTap() {
        if (Prefs.developerMode(this)) {
            Toast.makeText(this, "Developer mode is on", 0).show();
            return;
        }
        this.versionTaps++;
        if (this.versionTaps >= 7) {
            Prefs.setDeveloperMode(this, true);
            Toast.makeText(this, "Developer mode on", 0).show();
        } else if (this.versionTaps >= 4) {
            int i = 7 - this.versionTaps;
            Toast.makeText(this, i + (i == 1 ? " more tap" : " more taps") + " to enable developer mode", 0).show();
        }
    }
}
