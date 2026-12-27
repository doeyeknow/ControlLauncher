/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class AppPickerActivity extends ThemedActivity {
    public static final String EXTRA_KEY = "pref_key";
    public static final String EXTRA_TITLE = "title";
    private PickerAdapter adapter;
    private final List<InstalledApps.Entry> apps = new ArrayList();
    private String prefKey;
    private Set<String> selected;

    void notifyChanged() {
        if (this.adapter != null) {
            this.adapter.notifyDataSetChanged();
        }
    }

    public static Intent intent(Activity activity, String str, String str2) {
        Intent intent = new Intent(activity, (Class<?>) AppPickerActivity.class);
        intent.putExtra(EXTRA_KEY, str);
        intent.putExtra("title", str2);
        return intent;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.prefKey = getIntent().getStringExtra(EXTRA_KEY);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 16.0f), iDp, 0);
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, getIntent().getStringExtra("title")));
        linearLayoutColumn.addView(Ui.body(this, "Changes save as you tap."));
        this.selected = Prefs.getSet(this, this.prefKey);
        List<InstalledApps.Entry> list = this.apps;
        list.addAll(InstalledApps.all(this));
        Surfaces289.prependChooserItems(this, list, this.prefKey);
        ListView listView = new ListView(this);
        listView.setDivider(null);
        this.adapter = new PickerAdapter();
        listView.setAdapter((ListAdapter) this.adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.AppPickerActivity$$ExternalSyntheticLambda0
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                AppPickerActivity.this.lambda$onCreate$0(adapterView, view, i, j);
            }
        });
        linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(AdapterView adapterView, View view, int i, long j) {
        String str = this.apps.get(i).pkg;
        if (!this.selected.remove(str)) {
            this.selected.add(str);
        }
        Prefs.putSet(this, this.prefKey, this.selected);
        this.adapter.notifyDataSetChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    class PickerAdapter extends BaseAdapter {
        private PickerAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return AppPickerActivity.this.apps.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return AppPickerActivity.this.apps.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            final InstalledApps.Entry entry = (InstalledApps.Entry) AppPickerActivity.this.apps.get(i);
            LinearLayout linearLayout = new LinearLayout(AppPickerActivity.this);
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
            linearLayout.setPadding(0, Ui.dp(AppPickerActivity.this, 8.0f), 0, Ui.dp(AppPickerActivity.this, 8.0f));
            CheckBox checkBox = new CheckBox(AppPickerActivity.this);
            checkBox.setChecked(AppPickerActivity.this.selected.contains(entry.pkg));
            checkBox.setClickable(false);
            checkBox.setFocusable(false);
            checkBox.setFocusableInTouchMode(false);
            linearLayout.addView(checkBox);
            ImageView imageView = new ImageView(AppPickerActivity.this);
            imageView.setImageDrawable(InstalledApps.iconFor(AppPickerActivity.this, entry.pkg));
            int iDp = Ui.dp(AppPickerActivity.this, 36.0f);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp, iDp);
            layoutParams.setMargins(Ui.dp(AppPickerActivity.this, 8.0f), 0, Ui.dp(AppPickerActivity.this, 12.0f), 0);
            linearLayout.addView(imageView, layoutParams);
            linearLayout.addView(Ui.text(AppPickerActivity.this, entry.label, 16.0f, Ui.TEXT));
            linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppPickerActivity$PickerAdapter$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    PickerAdapter.this.lambda$getView$0(entry, view2);
                }
            });
            return linearLayout;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$getView$0(InstalledApps.Entry entry, View view) {
            String str = entry.pkg;
            if (!AppPickerActivity.this.selected.remove(str)) {
                AppPickerActivity.this.selected.add(str);
            }
            Prefs.putSet(AppPickerActivity.this, AppPickerActivity.this.prefKey, AppPickerActivity.this.selected);
            AppPickerActivity.this.notifyChanged();
        }
    }
}
