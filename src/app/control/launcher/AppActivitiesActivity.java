/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Process;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class AppActivitiesActivity extends ThemedActivity {
    public static final String EXTRA_LABEL = "app.control.launcher.LABEL";
    public static final String EXTRA_PACKAGE = "app.control.launcher.PACKAGE";
    private LinearLayout listBox;
    private TextView statusLine;
    private boolean destroyed = false;
    private boolean bridgeCurrent = false;
    private boolean bridgeAnswered = false;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent().getStringExtra(EXTRA_PACKAGE);
        String stringExtra2 = getIntent().getStringExtra(EXTRA_LABEL);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        if (stringExtra == null || stringExtra.isEmpty()) {
            linearLayoutColumn.addView(Ui.screenTitle(this, "Activities"));
            linearLayoutColumn.addView(Ui.body(this, "No app was given to inspect."));
            return;
        }
        if (stringExtra2 == null || stringExtra2.isEmpty()) {
            stringExtra2 = InstalledApps.label(this, stringExtra);
        }
        LinearLayout linearLayoutRow = Ui.row(this);
        ImageView imageView = new ImageView(this);
        imageView.setImageDrawable(InstalledApps.iconFor(this, stringExtra));
        int iDp2 = Ui.dp(this, 46.0f);
        linearLayoutRow.addView(imageView, new LinearLayout.LayoutParams(iDp2, iDp2));
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn2.setBackgroundColor(0);
        linearLayoutColumn2.setPadding(Ui.dp(this, 12.0f), 0, 0, 0);
        TextView textViewText = Ui.text(this, stringExtra2, 20.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutColumn2.addView(textViewText);
        TextView textViewText2 = Ui.text(this, stringExtra, 13.0f, Ui.DIM);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn2.addView(textViewText2);
        linearLayoutRow.addView(linearLayoutColumn2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.setGravity(16);
        linearLayoutColumn.addView(linearLayoutRow);
        linearLayoutColumn.addView(Ui.body(this, "Android only lets an app open another app's exported screens. Each row predicts launchability before you tap. Tapping tries every road that can work without root — direct, privileged helper and bridge (shell), run-as for debuggable apps, launcher shortcuts, existing recents tasks, plus unsuspend/enable/permission-grant fixes — and reports each road's exact outcome. A non-exported screen in a release app with no shortcut or task still refuses all of them: shell lacks START_ANY_ACTIVITY."), Ui.wrap(0, 12, 0, 0, this));
        this.statusLine = Ui.text(this, "Reading the app's activities…", 13.0f, Ui.ACCENT);
        this.statusLine.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(this.statusLine, Ui.wrap(0, 16, 0, 0, this));
        this.listBox = Ui.column(this);
        this.listBox.setBackgroundColor(0);
        linearLayoutColumn.addView(this.listBox, Ui.wrap(0, 8, 0, 0, this));
        queryAsync(stringExtra);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        super.onDestroy();
    }

    private void queryAsync(final String str) {
        new Thread(new Runnable() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                AppActivitiesActivity.this.lambda$queryAsync$1(str);
            }
        }, "control-app-activities").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Multi-variable type inference failed */
    public /* synthetic */ void lambda$queryAsync$1(final String str) {
        String str2;
        String str3; // M2: try/catch assign
        String str4;
        int i;
        String str5 = str;
        final ArrayList arrayList = new ArrayList();
        int i2 = 1;
        int i3 = 0;
        try {
            try {
                PackageManager packageManager = getPackageManager();
                PackageInfo packageInfoQueryPackage = queryPackage(packageManager, str5);
                ApplicationInfo applicationInfo = packageInfoQueryPackage.applicationInfo;
                boolean z = InstalledAppTruth.of(this, str).debuggable;
                boolean z2 = (applicationInfo == null || (applicationInfo.flags & 1073741824) == 0) ? false : true;
                Set<String> setShortcutTargets = shortcutTargets(str);
                if (packageInfoQueryPackage.activities != null) {
                    ActivityInfo[] activityInfoArr = packageInfoQueryPackage.activities;
                    int length = activityInfoArr.length;
                    int i4 = 0;
                    while (i4 < length) {
                        ActivityInfo activityInfo = activityInfoArr[i4];
                        String str6 = activityInfo.permission;
                        int i5 = (str6 == null || str6.isEmpty() || checkSelfPermission(str6) == 0) ? i2 : i3;
                        if (i5 == 0) {
                            try {
                                i = (packageManager.getPermissionInfo(str6, i3).protectionLevel & 15) == i2 ? i2 : i3;
                            } catch (Exception e) {
                                i = i3;
                            }
                        } else {
                            i = i3;
                        }
                        boolean z3 = activityInfo.enabled && componentEnabledSetting(str5, activityInfo.name);
                        PackageManager packageManager2 = packageManager;
                        int i6 = i4;
                        int i7 = length;
                        ActivityInfo[] activityInfoArr2 = activityInfoArr;
                        Set<String> set = setShortcutTargets;
                        arrayList.add(new ActivityList.Raw(activityInfo.name, ownLabel(packageManager, activityInfo), activityInfo.exported, activityInfo.targetActivity, str6, i5 != 0, i != 0, z3, z2, z, setShortcutTargets.contains(activityInfo.name)));
                        i4 = i6 + 1;
                        str5 = str;
                        setShortcutTargets = set;
                        length = i7;
                        activityInfoArr = activityInfoArr2;
                        packageManager = packageManager2;
                        i2 = 1;
                        i3 = 0;
                    }
                }
                str4 = null;
            } catch (PackageManager.NameNotFoundException e2) {
                str4 = "That app is no longer installed.";
            }
            str3 = str4;
        } catch (Exception e3) {
            if (e3.getMessage() == null || e3.getMessage().isEmpty()) {
                str2 = ".";
            } else {
                str2 = ": " + e3.getMessage();
            }
            str3 = "Couldn't read this app's activities" + str2;
        }
        ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(this);
        final boolean z4 = BridgeGate.classify(responsePing.ok, responsePing.bridgeVersion) == BridgeGate.State.CURRENT;
        final boolean z5 = responsePing.ok;
        final String str3Final = str3;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                AppActivitiesActivity.this.lambda$queryAsync$0(z4, z5, str3Final, str, arrayList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$queryAsync$0(boolean z, boolean z2, String str, String str2, List list) {
        if (this.destroyed) {
            return;
        }
        this.bridgeCurrent = z;
        this.bridgeAnswered = z2;
        if (str != null) {
            this.statusLine.setText(str);
            this.statusLine.setTextColor(Ui.SIGNAL);
        } else {
            showRows(str2, ActivityList.build(list));
        }
    }

    private boolean componentEnabledSetting(String str, String str2) {
        try {
            int componentEnabledSetting = getPackageManager().getComponentEnabledSetting(new ComponentName(str, str2));
            return (componentEnabledSetting == 2 || componentEnabledSetting == 3) ? false : true;
        } catch (Exception e) {
            return true;
        }
    }

    private Set<String> shortcutTargets(String str) {
        HashSet hashSet = new HashSet();
        try {
            LauncherApps launcherApps = (LauncherApps) getSystemService("launcherapps");
            if (launcherApps != null && launcherApps.hasShortcutHostPermission()) {
                LauncherApps.ShortcutQuery shortcutQuery = new LauncherApps.ShortcutQuery();
                shortcutQuery.setPackage(str);
                shortcutQuery.setQueryFlags(27);
                List<ShortcutInfo> shortcuts = launcherApps.getShortcuts(shortcutQuery, Process.myUserHandle());
                if (shortcuts != null) {
                    Iterator<ShortcutInfo> it = shortcuts.iterator();
                    while (it.hasNext()) {
                        Intent intent = it.next().getIntent();
                        ComponentName component = intent != null ? intent.getComponent() : null;
                        if (component != null) {
                            hashSet.add(component.getClassName());
                        }
                    }
                }
                return hashSet;
            }
            return hashSet;
        } catch (Exception e) {
            return hashSet; // M2: jadx dropped catch-road return
        }
    }

    private static PackageInfo queryPackage(PackageManager packageManager, String str) throws PackageManager.NameNotFoundException {
        return packageManager.getPackageInfo(str, 1);
    }

    private static String ownLabel(PackageManager packageManager, ActivityInfo activityInfo) {
        if (activityInfo.labelRes == 0 && activityInfo.nonLocalizedLabel == null) {
            return null;
        }
        try {
            CharSequence charSequenceLoadLabel = activityInfo.loadLabel(packageManager);
            if (charSequenceLoadLabel != null) {
                return charSequenceLoadLabel.toString();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private void showRows(String str, List<ActivityList.Row> list) {
        if (list.isEmpty()) {
            this.statusLine.setText("This app declares no activities.");
            return;
        }
        this.statusLine.setText(ActivityList.summary(list) + StringUtils.LF + InstalledAppTruth.of(this, str).line(str));
        list.sort(new Comparator() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda6
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Boolean.compare(!AppActivitiesActivity.isConversationActivity((ActivityList.Row) obj2), !AppActivitiesActivity.isConversationActivity((ActivityList.Row) obj));
            }
        });
        boolean z = true;
        for (ActivityList.Row row : list) {
            if (!z) {
                this.listBox.addView(Ui.divider(this));
            }
            this.listBox.addView(rowView(str, row));
            z = false;
        }
    }

    private static boolean isConversationActivity(ActivityList.Row row) {
        String lowerCase = (row.className + StringUtils.SPACE + row.label).toLowerCase(Locale.US);
        return lowerCase.contains("conversation") || lowerCase.contains(KeyInvite.KIND_CHAT) || lowerCase.contains("message") || lowerCase.contains("thread") || lowerCase.contains("deeplink") || lowerCase.contains("deep_link") || lowerCase.contains("inbox") || lowerCase.contains("compose");
    }

    private View rowView(final String str, final ActivityList.Row row) {
        String str2;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int iDp = Ui.dp(this, 10.0f);
        linearLayout.setPadding(0, iDp, 0, iDp);
        linearLayout.addView(Ui.text(this, (isConversationActivity(row) ? "★ conversation/deep-link · " : "") + row.label, 16.0f, isConversationActivity(row) ? Ui.ACCENT : Ui.TEXT));
        TextView textViewText = Ui.text(this, row.className, 13.0f, Ui.DIM);
        textViewText.setTypeface(Typeface.MONOSPACE);
        linearLayout.addView(textViewText);
        String str3 = row.prediction;
        int i = row.directlyOpenable ? Ui.ACCENT : Ui.DIM;
        if (!row.directlyOpenable && !this.bridgeCurrent) {
            if (this.bridgeAnswered) {
                str2 = " (bridge old — restart Deep view)";
            } else {
                str2 = " (Deep view off — helper roads unavailable)";
            }
            str3 = str3 + str2;
        }
        if (row.alias) {
            str3 = str3 + " · alias for " + row.targetShortName;
        }
        linearLayout.addView(Ui.text(this, str3, 13.0f, i));
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return AppActivitiesActivity.this.lambda$rowView$5(row, str, view);
            }
        });
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AppActivitiesActivity.this.lambda$rowView$6(row, str, view);
            }
        });
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(linearLayout, new LinearLayout.LayoutParams(0, -2, 1.0f));
        final Switch r0 = new Switch(this);
        r0.setChecked(componentEnabled(str, row));
        r0.setContentDescription(row.label + " enabled");
        if (str.equals(getPackageName())) {
            r0.setEnabled(false);
        } else {
            r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda10
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    AppActivitiesActivity.this.lambda$rowView$7(str, row, r0, compoundButton, z);
                }
            });
        }
        linearLayoutRow.addView(r0);
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$rowView$5(final ActivityList.Row row, final String str, View view) {
        Ui.dialogBuilder(this).setTitle(row.label).setMessage("Disable or enable this component (" + row.className + ") through the privileged helper? Disabling is reversible here. This attempt will be written to the audit log.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setNeutralButton("Enable", new DialogInterface.OnClickListener() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda2
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AppActivitiesActivity.this.lambda$rowView$3(str, row, dialogInterface, i);
            }
        }).setPositiveButton("Disable", new DialogInterface.OnClickListener() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda3
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AppActivitiesActivity.this.lambda$rowView$4(str, row, dialogInterface, i);
            }
        }).show();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rowView$3(String str, ActivityList.Row row, DialogInterface dialogInterface, int i) {
        setComponent(str, row, true, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rowView$4(String str, ActivityList.Row row, DialogInterface dialogInterface, int i) {
        setComponent(str, row, false, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rowView$6(ActivityList.Row row, String str, View view) {
        if (row.directlyOpenable) {
            launch(str, row);
            return;
        }
        if (this.bridgeCurrent) {
            launchViaBridge(str, row);
        } else if (this.bridgeAnswered) {
            Toast.makeText(this, "The running bridge is old code — restart Deep view to launch non-exported activities.", 1).show();
        } else {
            Toast.makeText(this, "Android only lets an app open another app's exported screens — this one isn't exported, and Deep view is off, so the bridge cannot launch it.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rowView$7(String str, ActivityList.Row row, Switch r4, CompoundButton compoundButton, boolean z) {
        if (Boolean.TRUE.equals(compoundButton.getTag())) {
            return;
        }
        setComponent(str, row, z, r4);
    }

    private void launchViaBridge(final String str, final ActivityList.Row row) {
        Ui.dialogBuilder(this).setTitle("Try every launch road?").setMessage("Prediction: " + row.prediction + "\n\nTry to start " + row.label + " (" + row.className + ") through every road that can work without root: fix suspended/disabled/permission preconditions, direct, privileged helper (shell), bridge `am start`, run-as (debuggable apps), launcher shortcut, existing recents task. Each road's exact outcome is reported.\n\nThis attempt will be written to the audit log.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Launch", new DialogInterface.OnClickListener() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AppActivitiesActivity.this.lambda$launchViaBridge$10(str, row, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchViaBridge$10(final String str, final ActivityList.Row row, DialogInterface dialogInterface, int i) {
        new Thread(new Runnable() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                AppActivitiesActivity.this.lambda$launchViaBridge$9(str, row);
            }
        }, "bridge-launch-activity").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchViaBridge$9(final String str, final ActivityList.Row row) {
        final ShellBridgeClient.Response responseLaunchActivity = BridgeControl.launchActivity(this, BridgeControl.ORIGIN_UI, str, row.className);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                AppActivitiesActivity.this.lambda$launchViaBridge$8(responseLaunchActivity, row, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchViaBridge$8(ShellBridgeClient.Response response, ActivityList.Row row, String str) {
        if (this.destroyed) {
            return;
        }
        if (response.ok) {
            Toast.makeText(this, "Launched " + row.label + ". Roads:\n" + response.text, 1).show();
            return;
        }
        showLaunchRefusal(str, row, response.error);
    }

    private boolean componentEnabled(String str, ActivityList.Row row) {
        try {
            int componentEnabledSetting = getPackageManager().getComponentEnabledSetting(new ComponentName(str, row.className));
            return (componentEnabledSetting == 2 || componentEnabledSetting == 3 || componentEnabledSetting == 4) ? false : true;
        } catch (Exception e) {
            return true;
        }
    }

    private void setComponent(final String str, final ActivityList.Row row, final boolean z, final Switch r12) {
        if (r12 != null) {
            r12.setEnabled(false);
        }
        new Thread(new Runnable() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                AppActivitiesActivity.this.lambda$setComponent$12(str, row, z, r12);
            }
        }, "helper-component-toggle").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponent$12(final String str, final ActivityList.Row row, boolean z, final Switch r12) {
        final ShellBridgeClient.Response componentEnabled = BridgeControl.setComponentEnabled(this, BridgeControl.ORIGIN_UI, str, row.className, z);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                AppActivitiesActivity.this.lambda$setComponent$11(componentEnabled, r12, str, row);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponent$11(ShellBridgeClient.Response response, Switch r3, String str, ActivityList.Row row) {
        if (this.destroyed) {
            return;
        }
        Toast.makeText(this, response.ok ? response.text : response.error, 1).show();
        if (r3 != null) {
            r3.setTag(Boolean.TRUE);
            r3.setChecked(componentEnabled(str, row));
            r3.setTag(null);
            r3.setEnabled(true);
        }
    }

    private void showLaunchRefusal(String str, ActivityList.Row row, String str2) {
        TextView textView = new TextView(this);
        textView.setText(ActivityList.refusalDialogBody(str, row.className, str2));
        textView.setTextSize(14.0f);
        textView.setTypeface(Typeface.MONOSPACE);
        textView.setTextColor(Ui.TEXT);
        textView.setTextIsSelectable(true);
        int iDp = Ui.dp(this, 20.0f);
        textView.setPadding(iDp, Ui.dp(this, 8.0f), iDp, Ui.dp(this, 8.0f));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(textView);
        Ui.dialogBuilder(this).setTitle("Android refused to launch this activity").setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void launch(final String str, final ActivityList.Row row) {
        String str2 = ".";
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(str, row.className));
        intent.addFlags(268435456);
        try {
            startActivity(intent, InstalledApps.popupOptions(this));
        } catch (SecurityException e) {
            String message = e.getMessage();
            if (this.bridgeCurrent) {
                AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle("Permission denied");
                String str3 = row.label;
                if (message != null && !message.isEmpty()) {
                    str2 = ": " + truncate(message, 160);
                }
                title.setMessage("Android refused to open " + str3 + str2 + "\n\nLaunch it through the privileged helper instead?").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Launch via helper", new DialogInterface.OnClickListener() { // from class: app.control.launcher.AppActivitiesActivity$$ExternalSyntheticLambda0
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i) {
                        AppActivitiesActivity.this.lambda$launch$13(str, row, dialogInterface, i);
                    }
                }).show();
                return;
            }
            String str4 = row.label;
            if (message != null && !message.isEmpty()) {
                str2 = ": " + truncate(message, 100);
            }
            Toast.makeText(this, "Android refused to open " + str4 + str2, 1).show();
        } catch (Exception e2) {
            Toast.makeText(this, "Couldn't open " + row.label + ".", 0).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launch$13(String str, ActivityList.Row row, DialogInterface dialogInterface, int i) {
        launchViaBridge(str, row);
    }

    private static String truncate(String str, int i) {
        if (str.length() <= i) {
            return str;
        }
        return str.substring(0, i) + "…";
    }
}
