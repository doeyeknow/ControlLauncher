/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HeldActivity extends ThemedActivity {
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
        linearLayoutColumn.addView(Ui.screenTitle(this, "Held notifications"));
        List<HeldStore.Held> list = HeldStore.list(this);
        linearLayoutColumn.addView(Ui.body(this, list.isEmpty() ? "Nothing held. Notifications from apps you mute in Settings will be kept here instead of the shade." : list.size() + " held. These never reached your shade."));
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("MMM d, h:mm a", Locale.getDefault());
        for (HeldStore.Held held : list) {
            InstalledApps.Entry entryOne = InstalledApps.one(this, held.pkg);
            linearLayoutColumn.addView(Ui.text(this, (entryOne != null ? entryOne.label : held.pkg) + "  ·  " + simpleDateFormat.format(new Date(held.time)), 13.0f, Ui.ACCENT), Ui.wrap(0, 16, 0, 0, this));
            if (!held.title.isEmpty()) {
                linearLayoutColumn.addView(Ui.text(this, held.title, 16.0f, Ui.TEXT));
            }
            if (!held.text.isEmpty()) {
                linearLayoutColumn.addView(Ui.body(this, held.text));
            }
        }
        if (!list.isEmpty()) {
            Button button = Ui.button(this, "Clear held list", false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HeldActivity$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    HeldActivity.this.lambda$onCreate$0(view);
                }
            });
            linearLayoutColumn.addView(button, Ui.wrap(0, 24, 0, 0, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        HeldStore.clear(this);
        recreate();
    }
}
