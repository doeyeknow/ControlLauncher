/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class PermissionsActivity extends ThemedActivity {
    private static final int REQ_RUNTIME = 7101;
    private int filter;
    private ListView list;
    private List<AllPermissions.Row> rows = new ArrayList();
    private LinearLayout specialBox;
    private TextView summary;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 16.0f));
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Permissions"));
        this.summary = Ui.body(this, "");
        linearLayoutColumn.addView(this.summary);
        linearLayoutColumn.addView(Ui.body(this, "Control declares every Android permission there is to declare. Android still decides: normal ones grant at install, dangerous ones need your Allow (or device-owner auto-grant), signature/system ones stay denied unless the app is signed with the platform key — no setting changes that. Special access has its own toggles below."));
        Button button = Ui.button(this, "Grant all runtime permissions", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PermissionsActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                PermissionsActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 8, 0, 4, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Special access"));
        this.specialBox = Ui.column(this);
        linearLayoutColumn.addView(this.specialBox);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Every declared permission"));
        LinearLayout linearLayoutRow = Ui.row(this);
        String[] strArr = {"All", "Granted", "Askable", "System-only"};
        for (int i = 0; i < 4; i++) {
            final int fi = i;
            Button buttonSmallButton = Ui.smallButton(this, strArr[i]);
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PermissionsActivity$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    PermissionsActivity.this.lambda$onCreate$1(fi, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton, Ui.wrap(0, 0, 6, 0, this));
        }
        linearLayoutColumn.addView(linearLayoutRow);
        this.list = new ListView(this);
        this.list.setDivider(null);
        linearLayoutColumn.addView(this.list, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        setContentView(linearLayoutColumn);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        grantAllRuntime();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(int i, View view) {
        this.filter = i;
        refreshList();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        this.rows = AllPermissions.declared(this);
        int i = 0;
        int i2 = 0;
        int i3 = 0;
        for (AllPermissions.Row row : this.rows) {
            if (row.granted) {
                i++;
            } else if (row.dangerous) {
                i2++;
            } else {
                i3++;
            }
        }
        this.summary.setText(this.rows.size() + " declared · " + i + " granted · " + i2 + " askable · " + i3 + " system-only/denied" + (DeviceOwnerSetup.isDeviceOwner(this) ? " · device owner" : ""));
        this.specialBox.removeAllViews();
        for (final AllPermissions.Special special : AllPermissions.specials()) {
            boolean zSpecialGranted = AllPermissions.specialGranted(this, special.id);
            LinearLayout linearLayoutRow = Ui.row(this);
            LinearLayout linearLayoutColumn = Ui.column(this);
            linearLayoutColumn.addView(Ui.text(this, (zSpecialGranted ? "● " : "○ ") + special.title, 15.0f, Ui.TEXT));
            linearLayoutColumn.addView(Ui.text(this, special.why, 12.0f, Ui.DIM));
            linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button buttonSmallButton = Ui.smallButton(this, zSpecialGranted ? "On" : "Open");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PermissionsActivity$$ExternalSyntheticLambda2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    PermissionsActivity.this.lambda$refresh$2(special, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
            this.specialBox.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 4, this));
        }
        refreshList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$2(AllPermissions.Special special, View view) {
        try {
            startActivity(AllPermissions.specialIntent(this, special.id));
        } catch (Throwable th) {
            Toast.makeText(this, "Android refused that Settings screen: " + th.getMessage(), 1).show();
        }
    }

    private void refreshList() {
        ArrayList arrayList = new ArrayList();
        for (AllPermissions.Row row : this.rows) {
            if (this.filter != 1 || row.granted) {
                if (this.filter != 2 || (!row.granted && row.dangerous)) {
                    if (this.filter != 3 || (!row.granted && !row.dangerous)) {
                        arrayList.add(row);
                    }
                }
            }
        }
        this.list.setAdapter((ListAdapter) new AnonymousClass1(this, android.R.layout.simple_list_item_1, arrayList));
    }

    /* JADX INFO: renamed from: app.control.launcher.PermissionsActivity$1, reason: invalid class name */
    class AnonymousClass1 extends ArrayAdapter<AllPermissions.Row> {
        AnonymousClass1(Context context, int i, List list) {
            super(context, i, list);
        }

        @Override // android.widget.ArrayAdapter, android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            String str;
            final AllPermissions.Row item = getItem(i);
            LinearLayout linearLayoutRow = Ui.row(PermissionsActivity.this);
            LinearLayout linearLayoutColumn = Ui.column(PermissionsActivity.this);
            if (item.granted) {
                str = "GRANTED";
            } else {
                str = item.dangerous ? "DENIED — askable" : "DENIED — system-only";
            }
            linearLayoutColumn.addView(Ui.text(PermissionsActivity.this, item.name, 13.0f, Ui.TEXT));
            linearLayoutColumn.addView(Ui.text(PermissionsActivity.this, str + " · " + item.protection, 11.0f, item.granted ? Ui.SIGNAL : Ui.DIM));
            linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
            if (!item.granted && item.dangerous) {
                Button buttonSmallButton = Ui.smallButton(PermissionsActivity.this, "Request");
                buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PermissionsActivity$1$$ExternalSyntheticLambda0
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view2) {
                        AnonymousClass1.this.lambda$getView$0(item, view2);
                    }
                });
                linearLayoutRow.addView(buttonSmallButton);
            }
            linearLayoutRow.setPadding(0, Ui.dp(PermissionsActivity.this, 6.0f), 0, Ui.dp(PermissionsActivity.this, 6.0f));
            return linearLayoutRow;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$getView$0(AllPermissions.Row row, View view) {
            PermissionsActivity.this.requestPermissions(new String[]{row.name}, 7101);
        }
    }

    private void grantAllRuntime() {
        boolean permissionGrantState;
        List<String> listMissingDangerous = AllPermissions.missingDangerous(this);
        if (listMissingDangerous.isEmpty()) {
            Toast.makeText(this, "Every runtime permission is already granted.", 1).show();
            return;
        }
        if (DeviceOwnerSetup.isDeviceOwner(this)) {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getSystemService("device_policy");
            ComponentName componentNameComponent = AdminControl.component(this);
            ArrayList arrayList = new ArrayList();
            int i = 0;
            for (String str : listMissingDangerous) {
                try {
                    permissionGrantState = devicePolicyManager.setPermissionGrantState(componentNameComponent, getPackageName(), str, 1);
                } catch (Throwable th) {
                    permissionGrantState = false;
                }
                if (permissionGrantState && checkSelfPermission(str) == 0) {
                    i++;
                } else {
                    arrayList.add(str);
                }
            }
            Toast.makeText(this, "Device owner granted " + i + " of " + listMissingDangerous.size() + (arrayList.isEmpty() ? ", verified." : "; Android refused " + arrayList.size() + " — tap Request on those rows."), 1).show();
            OwnLog.log(this, "Permissions", "Grant-all: " + i + SharePayload.PAGE_PATH + listMissingDangerous.size() + " refused=" + String.valueOf(arrayList));
            refresh();
            return;
        }
        requestPermissions((String[]) listMissingDangerous.toArray(new String[0]), 7101);
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == 7101) {
            int i2 = 0;
            for (int i3 : iArr) {
                if (i3 == 0) {
                    i2++;
                }
            }
            Toast.makeText(this, i2 + " of " + iArr.length + " granted.", 1).show();
            refresh();
        }
    }
}
