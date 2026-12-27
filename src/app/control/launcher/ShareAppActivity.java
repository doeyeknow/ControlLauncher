/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;

public class ShareAppActivity extends ThemedActivity {
    private ShareAppPanel panel;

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
        linearLayoutColumn.addView(Ui.screenTitle(this, "Share an app"));
        this.panel = new ShareAppPanel(this);
        linearLayoutColumn.addView(this.panel);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        this.panel.onShown();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.panel != null) {
            this.panel.closePanel();
        }
        super.onDestroy();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.panel == null || !this.panel.handleBack()) {
            super.onBackPressed();
        }
    }
}
