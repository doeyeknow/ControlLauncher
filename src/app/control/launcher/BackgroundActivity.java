/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;

public class BackgroundActivity extends ThemedActivity {
    private ThemesPanel panel;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Themes"));
        this.panel = new ThemesPanel(this, null);
        linearLayoutColumn.addView(this.panel);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.panel != null) {
            this.panel.onResumePanel();
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (this.panel != null) {
            this.panel.onActivityResultPanel(i, i2, intent);
        }
    }
}
