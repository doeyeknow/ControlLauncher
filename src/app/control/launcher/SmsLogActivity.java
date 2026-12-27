/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public class SmsLogActivity extends ThemedActivity {
    private LogAdapter adapter;
    private List<SmsControl.Entry> entries;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 16.0f));
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Command & control log"));
        linearLayoutColumn.addView(Ui.body(this, "SMS commands Control obeyed, rejected controller attempts, and every governed bridge control attempt (origin, target, parameters, result). SMS is authenticated, not encrypted."));
        ListView listView = new ListView(this);
        listView.setDivider(null);
        this.adapter = new LogAdapter();
        listView.setAdapter((ListAdapter) this.adapter);
        linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        Button button = Ui.button(this, "Clear log", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SmsLogActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SmsLogActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 10, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        SmsControl.clearLog(this);
        this.entries = SmsControl.entries(this);
        this.adapter.notifyDataSetChanged();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.entries = SmsControl.entries(this);
        this.adapter.notifyDataSetChanged();
    }

    private class LogAdapter extends BaseAdapter {
        private LogAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            if (SmsLogActivity.this.entries == null) {
                return 0;
            }
            return Math.max(1, SmsLogActivity.this.entries.size());
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return SmsLogActivity.this.entries.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            String str;
            String str2;
            if (SmsLogActivity.this.entries == null || SmsLogActivity.this.entries.isEmpty()) {
                return Ui.body(SmsLogActivity.this, "No commands or controls have been logged.");
            }
            SmsControl.Entry entry = (SmsControl.Entry) SmsLogActivity.this.entries.get(i);
            LinearLayout linearLayoutColumn = Ui.column(SmsLogActivity.this);
            linearLayoutColumn.setBackgroundColor(Ui.SURFACE);
            linearLayoutColumn.setPadding(Ui.dp(SmsLogActivity.this, 10.0f), Ui.dp(SmsLogActivity.this, 8.0f), Ui.dp(SmsLogActivity.this, 10.0f), Ui.dp(SmsLogActivity.this, 8.0f));
            linearLayoutColumn.addView(Ui.text(SmsLogActivity.this, entry.origin + " · " + entry.command + " · " + DateFormat.getDateTimeInstance(3, 3).format(new Date(entry.time)), 14.0f, Ui.TEXT));
            String str3 = "";
            if (entry.sender.isEmpty()) {
                str = "";
            } else {
                str = "From " + entry.sender + " · ";
            }
            if (entry.target.isEmpty()) {
                str2 = "";
            } else {
                str2 = "Target " + entry.target + " · ";
            }
            if (!entry.parameters.isEmpty()) {
                str3 = entry.parameters + " · ";
            }
            linearLayoutColumn.addView(Ui.text(SmsLogActivity.this, str + str2 + str3 + entry.result, 13.0f, Ui.DIM));
            return linearLayoutColumn;
        }
    }
}
