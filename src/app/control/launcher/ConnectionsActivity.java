/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

public class ConnectionsActivity extends ThemedActivity {
    public static final String EXTRA_SECTION = "control.conn_section";
    private ConnectionsPanel panel;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        final ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Connections"));
        this.panel = new ConnectionsPanel(this);
        linearLayoutColumn.addView(this.panel);
        final String stringExtra = getIntent().getStringExtra(EXTRA_SECTION);
        if (stringExtra != null) {
            scrollView.post(new Runnable() { // from class: app.control.launcher.ConnectionsActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ConnectionsActivity.this.lambda$onCreate$0(stringExtra, scrollView);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(String str, ScrollView scrollView) {
        View viewSectionView = this.panel.sectionView(str);
        if (viewSectionView != null) {
            scrollView.scrollTo(0, this.panel.getTop() + viewSectionView.getTop());
            this.panel.highlightSection(str);
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        try {
            if (this.panel != null) {
                this.panel.onResumePanel();
            }
        } catch (Throwable th) {
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        try {
            if (this.panel != null) {
                this.panel.onPausePanel();
            }
        } catch (Throwable th) {
        }
        super.onPause();
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        try {
            if (this.panel != null) {
                this.panel.onRequestPermissionsResultPanel(i);
            }
        } catch (Throwable th) {
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        try {
            if (this.panel != null) {
                this.panel.onActivityResultPanel(i, i2, intent);
            }
        } catch (Throwable th) {
        }
    }
}
