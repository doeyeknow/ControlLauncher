/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

public class ControlRoomActivity extends ThemedActivity {
    public static final String EXTRA_SECTION = "control.room_section";
    private TextView accessLine;
    private RowAdapter adapter;
    private Button appsButton;
    private Button networkButton;
    private boolean networkSevenDays;
    private Button notificationsButton;
    private Button ownButton;
    private Button periodButton;
    private ActivityDataSource source;
    private Section section = Section.NOTIFICATIONS;
    private final List<Row> rows = new ArrayList();

    /* JADX INFO: Access modifiers changed from: private */
    enum Section {
        NOTIFICATIONS,
        APPS,
        NETWORK,
        OWN
    }

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) ControlRoomActivity.class));
    }

    public static void openFloating(Context context, Intent intent) {
        Intent intent2;
        if (intent == null) {
            intent2 = new Intent(context, (Class<?>) ControlRoomActivity.class);
        } else {
            intent2 = new Intent(intent);
        }
        intent2.setClass(context, ControlRoomActivity.class);
        InstalledApps.startFloatingWindow(context, intent2);
    }

    public static boolean isControlRoomIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !ControlRoomActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    private static final class Row {
        final String detail;
        final boolean header;
        final String subtitle;
        final String title;

        Row(String str, String str2, String str3) {
            this(str, str2, str3, false);
        }

        Row(String str, String str2, String str3, boolean z) {
            this.title = str;
            this.subtitle = str2 == null ? "" : str2;
            this.detail = str3 == null ? "" : str3;
            this.header = z;
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.source = new AndroidActivityDataSource(this);
        OwnLog.log(this, "Activity", "Control Room opened");
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 16.0f), iDp, Ui.dp(this, 12.0f));
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Activity"));
        linearLayoutColumn.addView(Ui.body(this, "What your phone tried to show you, which apps were active, and which ones used the network. Calm facts, in plain words."));
        linearLayoutColumn.addView(Ui.body(this, "Honest limit: Android walls off other apps' internal services and the system-wide log from normal apps. Control shows only what Android grants it — nothing here is guessed."));
        this.accessLine = Ui.text(this, "", 13.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.accessLine, Ui.wrap(0, 8, 0, 0, this));
        LinearLayout linearLayoutRow = Ui.row(this);
        Button buttonSmallButton = Ui.smallButton(this, "Refresh");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "Usage access");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this, "Notification access");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton3);
        this.periodButton = Ui.smallButton(this, "Network: today");
        this.periodButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutRow.addView(this.periodButton);
        linearLayoutColumn.addView(linearLayoutRow);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Button buttonSmallButton4 = Ui.smallButton(this, "Deep view (shell bridge)");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton4);
        Button buttonSmallButton5 = Ui.smallButton(this, "Governed controls");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton5);
        linearLayoutColumn.addView(linearLayoutRow2);
        LinearLayout linearLayoutRow3 = Ui.row(this);
        this.notificationsButton = tabButton("Notifications", Section.NOTIFICATIONS);
        this.appsButton = tabButton("Apps", Section.APPS);
        this.networkButton = tabButton("Network", Section.NETWORK);
        this.ownButton = tabButton("This app", Section.OWN);
        linearLayoutRow3.addView(this.notificationsButton);
        linearLayoutRow3.addView(this.appsButton);
        linearLayoutRow3.addView(this.networkButton);
        linearLayoutRow3.addView(this.ownButton);
        linearLayoutColumn.addView(linearLayoutRow3, Ui.wrap(0, 8, 0, 0, this));
        ListView listView = new ListView(this);
        listView.setDivider(null);
        this.adapter = new RowAdapter();
        listView.setAdapter((ListAdapter) this.adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda9
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                ControlRoomActivity.this.lambda$onCreate$6(adapterView, view, i, j);
            }
        });
        linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayoutRow4 = Ui.row(this);
        Button buttonSmallButton6 = Ui.smallButton(this, "Clear shown history");
        buttonSmallButton6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutRow4.addView(buttonSmallButton6);
        linearLayoutColumn.addView(linearLayoutRow4);
        this.section = sectionFromExtra(getIntent());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        load();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        openUsageAccess();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        try {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Notifications → Device and app notifications", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        this.networkSevenDays = !this.networkSevenDays;
        this.periodButton.setText(this.networkSevenDays ? "Network: 7 days" : "Network: today");
        if (this.section == Section.NETWORK) {
            load();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        startActivity(new Intent(this, (Class<?>) DeepViewActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        startActivity(new Intent(this, (Class<?>) DeepControlActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(AdapterView adapterView, View view, int i, long j) {
        Row row = this.rows.get(i);
        if (row.header) {
            return;
        }
        Ui.dialogBuilder(this).setTitle(row.title).setMessage(row.detail.isEmpty() ? row.subtitle : row.detail).setPositiveButton("Done", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        confirmClear();
    }

    private Section sectionFromExtra(Intent intent) {
        if (intent == null) {
            return Section.NOTIFICATIONS;
        }
        String stringExtra = intent.getStringExtra(EXTRA_SECTION);
        if ("apps".equals(stringExtra)) {
            return Section.APPS;
        }
        if ("network".equals(stringExtra)) {
            return Section.NETWORK;
        }
        return "own".equals(stringExtra) ? Section.OWN : Section.NOTIFICATIONS;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        this.section = sectionFromExtra(intent);
        if (this.source == null || this.adapter == null) {
            return;
        }
        load();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        load();
    }

    private Button tabButton(String str, final Section section) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ControlRoomActivity.this.lambda$tabButton$8(section, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$tabButton$8(Section section, View view) {
        this.section = section;
        load();
    }

    private void styleTabs() {
        styleTab(this.notificationsButton, this.section == Section.NOTIFICATIONS);
        styleTab(this.appsButton, this.section == Section.APPS);
        styleTab(this.networkButton, this.section == Section.NETWORK);
        styleTab(this.ownButton, this.section == Section.OWN);
    }

    private void styleTab(Button button, boolean z) {
        button.setBackgroundColor(z ? Ui.ACCENT : Ui.SURFACE2);
        button.setTextColor(z ? Ui.BG : Ui.TEXT);
    }

    private void openUsageAccess() {
        try {
            startActivity(new Intent("android.settings.USAGE_ACCESS_SETTINGS"));
            Toast.makeText(this, "Turn on usage access for Control.", 1).show();
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Apps → Special app access → Usage access", 1).show();
        }
    }

    private void confirmClear() {
        String str;
        if (this.section == Section.NOTIFICATIONS) {
            str = "Clear the notification timeline stored on this phone?";
        } else if (this.section == Section.OWN) {
            str = "Clear Control's own event log and SMS command audit log?";
        } else {
            Toast.makeText(this, "App and network history belongs to Android and cannot be cleared here.", 1).show();
            return;
        }
        Ui.dialogBuilder(this).setTitle("Clear history").setMessage(str).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Clear", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ControlRoomActivity.this.lambda$confirmClear$9(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmClear$9(DialogInterface dialogInterface, int i) {
        if (this.section == Section.NOTIFICATIONS) {
            NotificationFeedStore.clear(this);
            HeldStore.clear(this);
        } else {
            OwnLog.clear(this);
            SmsControl.clearLog(this);
        }
        load();
    }

    private void load() {
        String str;
        styleTabs();
        boolean zHasUsageAccess = this.source.hasUsageAccess();
        TextView textView = this.accessLine;
        if (zHasUsageAccess) {
            str = "Usage access: granted. Notification history depends on notification access.";
        } else {
            str = "Usage access: not granted — Apps and Network need it. Tap Usage access.";
        }
        textView.setText(str);
        this.rows.clear();
        this.rows.add(new Row("Loading…", "", ""));
        this.adapter.notifyDataSetChanged();
        new Thread(new Runnable() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                ControlRoomActivity.this.lambda$load$11();
            }
        }, "activity-load").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$load$11() {
        List<Row> arrayList = new ArrayList<>();
        try {
            switch (this.section) {
                case NOTIFICATIONS:
                    arrayList = notificationRows();
                    break;
                case APPS:
                    arrayList = appRows();
                    break;
                case NETWORK:
                    arrayList = networkRows();
                    break;
                case OWN:
                    arrayList = ownRows();
                    break;
            }
        } catch (Exception e) {
            arrayList.add(new Row("Not available", e.getMessage(), "Android did not provide this data. Control will not guess or fill it in."));
        }
        final List<Row> rowsResult = arrayList; // M2: capture copy; arrayList is reassigned by the switch above
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ControlRoomActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                ControlRoomActivity.this.lambda$load$10(rowsResult);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$load$10(List list) {
        this.rows.clear();
        this.rows.addAll(list);
        this.adapter.notifyDataSetChanged();
    }

    private List<Row> notificationRows() {
        ArrayList arrayList = new ArrayList();
        List<NotificationFeedStore.Entry> listNotifications = this.source.notifications();
        arrayList.add(new Row("Notifications", listNotifications.size() + " in the rolling timeline (max 500)", "Newest first. HELD means Control removed it from the shade under your muting rules. SHOWN means Android delivered it normally. Title and text are only what the posting app exposed.", true));
        if (listNotifications.isEmpty()) {
            arrayList.add(new Row("Nothing recorded yet", "Grant notification access and notifications will appear here.", "The listener can only record notifications after Android grants notification access."));
        }
        for (NotificationFeedStore.Entry entry : listNotifications) {
            String str = entry.title.isEmpty() ? entry.f11app : entry.f11app + " — " + entry.title;
            String str2 = "HELD";
            String str3 = time(entry.time) + " · " + (entry.held ? "HELD" : "SHOWN") + (entry.text.isEmpty() ? "" : " · " + entry.text);
            String str4 = entry.f11app;
            String str5 = entry.pkg;
            String strFullTime = fullTime(entry.time);
            if (!entry.held) {
                str2 = "SHOWN";
            }
            arrayList.add(new Row(str, str3, "App: " + str4 + "\nPackage: " + str5 + "\nTime: " + strFullTime + "\nState: " + str2 + "\nTitle: " + dash(entry.title) + "\nText: " + dash(entry.text)));
        }
        return arrayList;
    }

    private List<Row> appRows() throws Exception {
        ArrayList arrayList = new ArrayList();
        if (!this.source.hasUsageAccess()) {
            arrayList.add(new Row("Usage access needed", "Tap Usage access above and turn on Control.", "Android requires a separate permission before any app can see foreground time or app transitions."));
            return arrayList;
        }
        List<ActivityDataSource.AppUsage> listAppUsageToday = this.source.appUsageToday();
        arrayList.add(new Row("Foreground time today", listAppUsageToday.size() + " apps reported by Android", "Totals come from UsageStatsManager. Android may round or delay them.", true));
        if (listAppUsageToday.isEmpty()) {
            arrayList.add(new Row("No app usage reported yet", "", ""));
        }
        for (ActivityDataSource.AppUsage appUsage : listAppUsageToday) {
            String str = "Foreground: " + duration(appUsage.foregroundMs) + " · Last used: " + (appUsage.lastUsed > 0 ? time(appUsage.lastUsed) : "not reported");
            arrayList.add(new Row(appUsage.f0app, str, "App: " + appUsage.f0app + "\nPackage: " + appUsage.pkg + StringUtils.LF + str));
        }
        List<ActivityDataSource.Transition> listTransitionsToday = this.source.transitionsToday();
        arrayList.add(new Row("Foreground / background changes today", listTransitionsToday.size() + " shown, newest first", "These are transitions Android chose to report through UsageStatsManager events.", true));
        if (listTransitionsToday.isEmpty()) {
            arrayList.add(new Row("No transitions reported yet", "", ""));
        }
        for (ActivityDataSource.Transition transition : listTransitionsToday) {
            String str2 = time(transition.time) + " · " + (transition.foreground ? "came to foreground" : "went to background");
            arrayList.add(new Row(transition.f2app, str2, "App: " + transition.f2app + "\nPackage: " + transition.pkg + StringUtils.LF + str2));
        }
        return arrayList;
    }

    private List<Row> networkRows() throws Exception {
        ArrayList arrayList = new ArrayList();
        if (!this.source.hasUsageAccess()) {
            arrayList.add(new Row("Usage access needed", "Tap Usage access above and turn on Control.", "NetworkStatsManager is in the same Android permission family."));
            return arrayList;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        List<ActivityDataSource.NetworkUsage> listNetworkUsage = this.source.networkUsage(this.networkSevenDays ? jCurrentTimeMillis - 604800000 : AndroidActivityDataSource.startOfToday(), jCurrentTimeMillis);
        arrayList.add(new Row(this.networkSevenDays ? "Network use — last 7 days" : "Network use — today", listNetworkUsage.size() + " apps/owners with traffic shown", "Wi-Fi and mobile totals combined from NetworkStatsManager. This shows volume, not destinations: Android does not tell normal apps which servers another app contacted.", true));
        if (listNetworkUsage.isEmpty()) {
            arrayList.add(new Row("No network totals reported", "Android returned no positive Wi-Fi/mobile totals for this period.", ""));
        }
        for (ActivityDataSource.NetworkUsage networkUsage : listNetworkUsage) {
            String str = "Total " + bytes(networkUsage.totalBytes()) + " · down " + bytes(networkUsage.rxBytes) + " · up " + bytes(networkUsage.txBytes);
            arrayList.add(new Row(networkUsage.f1app, str, "Owner: " + networkUsage.f1app + "\nIdentifier: " + networkUsage.id + StringUtils.LF + str));
        }
        return arrayList;
    }

    private List<Row> ownRows() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Row("Control's services", "Live state stored by Control on this phone", "The walkie-talkie line reflects the last session state reported by the Walkie screen.", true));
        for (String str : this.source.ownStatus()) {
            int iIndexOf = str.indexOf(58);
            if (iIndexOf > 0) {
                arrayList.add(new Row(str.substring(0, iIndexOf), str.substring(iIndexOf + 1).trim(), str));
            } else {
                arrayList.add(new Row(str, "", str));
            }
        }
        List<SmsControl.Entry> listEntries = SmsControl.entries(this);
        arrayList.add(new Row("Command & bridge audit", listEntries.size() + " entr" + (listEntries.size() == 1 ? "y" : "ies"), "One shared audit log: authenticated SMS commands, rejected controller attempts, and every governed bridge control attempt with its origin, target, parameters, and result. SMS is authenticated, not encrypted.", true));
        if (listEntries.isEmpty()) {
            arrayList.add(new Row("No commands or bridge controls yet", "", ""));
        }
        for (SmsControl.Entry entry : listEntries) {
            String str2 = fullTime(entry.time) + " · origin " + entry.origin + " · " + entry.result;
            arrayList.add(new Row(entry.origin + " · " + entry.command, str2, "Time: " + fullTime(entry.time) + "\nOrigin: " + entry.origin + "\nSender: " + dash(entry.sender) + "\nAction: " + entry.command + "\nTarget: " + dash(entry.target) + "\nParameters: " + dash(entry.parameters) + "\nResult: " + entry.result));
        }
        List<OwnLog.Entry> listOwnLogs = this.source.ownLogs();
        arrayList.add(new Row("Control's own event log", listOwnLogs.size() + " entries (ring buffer)", "Events generated inside Control only. This is not Android's system log, which normal apps cannot read.", true));
        if (listOwnLogs.isEmpty()) {
            arrayList.add(new Row("No Control events yet", "", ""));
        }
        for (OwnLog.Entry entry2 : listOwnLogs) {
            arrayList.add(new Row(entry2.area, time(entry2.time) + " · " + entry2.message, "Time: " + fullTime(entry2.time) + "\nArea: " + entry2.area + "\nEvent: " + entry2.message));
        }
        return arrayList;
    }

    private class RowAdapter extends BaseAdapter {
        private RowAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return ControlRoomActivity.this.rows.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return ControlRoomActivity.this.rows.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            Row row = (Row) ControlRoomActivity.this.rows.get(i);
            LinearLayout linearLayoutColumn = Ui.column(ControlRoomActivity.this);
            int iDp = Ui.dp(ControlRoomActivity.this, 10.0f);
            int iDp2 = Ui.dp(ControlRoomActivity.this, row.header ? 12.0f : 8.0f);
            int iDp3 = Ui.dp(ControlRoomActivity.this, 10.0f);
            ControlRoomActivity controlRoomActivity = ControlRoomActivity.this;
            boolean z = row.header;
            linearLayoutColumn.setPadding(iDp, iDp2, iDp3, Ui.dp(controlRoomActivity, 8.0f));
            linearLayoutColumn.setBackgroundColor(row.header ? Ui.SURFACE2 : Ui.SURFACE);
            linearLayoutColumn.addView(Ui.text(ControlRoomActivity.this, row.title, row.header ? 16.0f : 15.0f, row.header ? Ui.ACCENT : Ui.TEXT));
            if (!row.subtitle.isEmpty()) {
                TextView textViewText = Ui.text(ControlRoomActivity.this, row.subtitle, 13.0f, Ui.DIM);
                textViewText.setMaxLines(3);
                linearLayoutColumn.addView(textViewText);
            }
            return linearLayoutColumn;
        }
    }

    private static String time(long j) {
        return DateFormat.getTimeInstance(3).format(new Date(j));
    }

    private static String fullTime(long j) {
        return DateFormat.getDateTimeInstance(2, 2).format(new Date(j));
    }

    private static String duration(long j) {
        long j2 = j / 1000;
        long j3 = j2 / 3600;
        long j4 = (j2 % 3600) / 60;
        if (j3 > 0) {
            return j3 + "h " + j4 + "m";
        }
        return j4 > 0 ? j4 + "m" : j2 + "s";
    }

    private static String bytes(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        double d = j / 1024.0d;
        if (d < 1024.0d) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(d));
        }
        double d2 = d / 1024.0d;
        return d2 < 1024.0d ? String.format(Locale.US, "%.1f MB", Double.valueOf(d2)) : String.format(Locale.US, "%.2f GB", Double.valueOf(d2 / 1024.0d));
    }

    private static String dash(String str) {
        return (str == null || str.isEmpty()) ? "—" : str;
    }
}
