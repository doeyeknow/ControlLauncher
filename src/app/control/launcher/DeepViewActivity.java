/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToLongFunction;

public class DeepViewActivity extends ThemedActivity {
    private static final int LIVE_MAX_LINES = 400;
    private TextView adbStatus;
    private LinearLayout appsBox;
    private EditText input;
    private int liveLineCount;
    private Button liveLogButton;
    private ShellBridgeClient.LogcatTail liveTail;
    private TextView output;
    private LinearLayout overviewBox;
    private LinearLayout sensorsBox;
    private SensorsActivity.Panel sensorsPanel;
    private LinearLayout servicesBox;
    private ServicesActivity.Panel servicesPanel;
    private TextView status;
    private Button stopLiveButton;
    private EditText termInput;
    private TextView termOutput;
    private AdbStarter.ShellSession termSession;
    private LinearLayout terminalBox;
    private TextView watchdogLine;
    private final StringBuilder termText = new StringBuilder();
    private final StringBuilder liveLines = new StringBuilder();

    /* JADX INFO: Access modifiers changed from: private */
    interface Operation {
        ShellBridgeClient.Response call();
    }

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) DeepViewActivity.class));
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Deep view"));
        this.status = Ui.text(this, "Checking the bridge…", 16.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 6, 0, 0, this));
        this.watchdogLine = Ui.text(this, "", 14.0f, Ui.DIM);
        linearLayoutColumn.addView(this.watchdogLine, Ui.wrap(0, 4, 0, 0, this));
        LinearLayout linearLayoutRow = Ui.row(this);
        Button buttonSmallButton = Ui.smallButton(this, "Overview");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda26
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "Services");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda37
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this, "Sensors");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda42
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton3);
        Button buttonSmallButton4 = Ui.smallButton(this, "Apps");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda43
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton4);
        Button buttonSmallButton5 = Ui.smallButton(this, "Terminal");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda44
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton5);
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        horizontalScrollView.addView(linearLayoutRow);
        linearLayoutColumn.addView(horizontalScrollView, Ui.wrap(0, 10, 0, 0, this));
        this.overviewBox = Ui.column(this);
        linearLayoutColumn.addView(this.overviewBox);
        this.servicesBox = Ui.column(this);
        this.servicesBox.setVisibility(8);
        linearLayoutColumn.addView(this.servicesBox);
        this.sensorsBox = Ui.column(this);
        this.sensorsBox.setVisibility(8);
        linearLayoutColumn.addView(this.sensorsBox);
        this.appsBox = Ui.column(this);
        this.appsBox.setVisibility(8);
        linearLayoutColumn.addView(this.appsBox);
        this.terminalBox = Ui.column(this);
        this.terminalBox.setVisibility(8);
        linearLayoutColumn.addView(this.terminalBox);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Button buttonSmallButton6 = Ui.smallButton(this, "Governed controls");
        buttonSmallButton6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda45
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton6);
        Button buttonSmallButton7 = Ui.smallButton(this, "Settings & help");
        buttonSmallButton7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton7);
        Button buttonSmallButton8 = Ui.smallButton(this, "Check bridge");
        buttonSmallButton8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda47
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton8);
        this.overviewBox.addView(linearLayoutRow2, Ui.wrap(0, 10, 0, 0, this));
        this.overviewBox.addView(Ui.sectionLabel(this, "Bridge"));
        this.overviewBox.addView(Ui.body(this, "The bridge starts and restarts itself while wireless debugging is on. Pair once with the 6-digit code; after that, no code needed."));
        this.adbStatus = Ui.text(this, "", 14.0f, Ui.ACCENT);
        this.overviewBox.addView(this.adbStatus, Ui.wrap(0, 8, 0, 0, this));
        Button button = Ui.button(this, "Enter pairing code", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda48
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$8(view);
            }
        });
        this.overviewBox.addView(button, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Pair via notification", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$9(view);
            }
        });
        this.overviewBox.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Open Developer options", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda27
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$10(view);
            }
        });
        this.overviewBox.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        this.overviewBox.addView(Ui.sectionLabel(this, "Tools"));
        LinearLayout linearLayoutRow3 = Ui.row(this);
        Button buttonSmallButton9 = Ui.smallButton(this, "Activity Manager");
        buttonSmallButton9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda28
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$11(view);
            }
        });
        linearLayoutRow3.addView(buttonSmallButton9);
        Button buttonSmallButton10 = Ui.smallButton(this, "Window Manager");
        buttonSmallButton10.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda29
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$12(view);
            }
        });
        linearLayoutRow3.addView(buttonSmallButton10);
        Button buttonSmallButton11 = Ui.smallButton(this, "/bin tools");
        buttonSmallButton11.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda30
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$13(view);
            }
        });
        linearLayoutRow3.addView(buttonSmallButton11);
        this.overviewBox.addView(linearLayoutRow3, Ui.wrap(0, 4, 0, 0, this));
        LinearLayout linearLayoutRow4 = Ui.row(this);
        Button buttonSmallButton12 = Ui.smallButton(this, "Terminal");
        buttonSmallButton12.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda31
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$14(view);
            }
        });
        linearLayoutRow4.addView(buttonSmallButton12);
        Button buttonSmallButton13 = Ui.smallButton(this, "Sensors");
        buttonSmallButton13.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$15(view);
            }
        });
        linearLayoutRow4.addView(buttonSmallButton13);
        this.overviewBox.addView(linearLayoutRow4, Ui.wrap(0, 4, 0, 0, this));
        this.overviewBox.addView(Ui.sectionLabel(this, "Look"));
        this.input = Ui.input(this, "Log search text, or a package for AppOps");
        this.overviewBox.addView(this.input, Ui.wrap(0, 4, 0, 0, this));
        LinearLayout linearLayoutRow5 = Ui.row(this);
        Button buttonSmallButton14 = Ui.smallButton(this, "Processes");
        buttonSmallButton14.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$17(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton14);
        Button buttonSmallButton15 = Ui.smallButton(this, "Process detail");
        buttonSmallButton15.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda34
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$19(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton15);
        Button buttonSmallButton16 = Ui.smallButton(this, "Running services");
        buttonSmallButton16.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda35
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$21(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton16);
        this.overviewBox.addView(linearLayoutRow5);
        LinearLayout linearLayoutRow6 = Ui.row(this);
        Button buttonSmallButton17 = Ui.smallButton(this, "System services");
        buttonSmallButton17.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda36
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$22(view);
            }
        });
        linearLayoutRow6.addView(buttonSmallButton17);
        Button buttonSmallButton18 = Ui.smallButton(this, "Device log");
        buttonSmallButton18.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda38
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$24(view);
            }
        });
        linearLayoutRow6.addView(buttonSmallButton18);
        Button buttonSmallButton19 = Ui.smallButton(this, "AppOps");
        buttonSmallButton19.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda39
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$26(view);
            }
        });
        linearLayoutRow6.addView(buttonSmallButton19);
        this.overviewBox.addView(linearLayoutRow6);
        LinearLayout linearLayoutRow7 = Ui.row(this);
        this.liveLogButton = Ui.smallButton(this, "Live log");
        this.liveLogButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda40
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$27(view);
            }
        });
        linearLayoutRow7.addView(this.liveLogButton);
        this.stopLiveButton = Ui.smallButton(this, "Stop live log");
        this.stopLiveButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda41
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$onCreate$28(view);
            }
        });
        this.stopLiveButton.setEnabled(false);
        linearLayoutRow7.addView(this.stopLiveButton);
        this.overviewBox.addView(linearLayoutRow7);
        this.output = Ui.text(this, "Choose a view above.", 12.0f, Ui.TEXT);
        this.output.setTypeface(Typeface.MONOSPACE);
        this.output.setTextIsSelectable(true);
        this.output.setBackgroundColor(Ui.SURFACE);
        this.output.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        this.overviewBox.addView(this.output, Ui.wrap(0, 10, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        showTab(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        showTab(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        showTab(2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        showTab(3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        showTab(4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        startActivity(new Intent(this, (Class<?>) DeepControlActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        DeepViewSettingsActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        ping();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        pairingDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        String strMaybePrompt = PairingNotifier.maybePrompt(this, true);
        this.adbStatus.setText(strMaybePrompt);
        Toast.makeText(this, strMaybePrompt, 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(View view) {
        openDeveloperOptionsPopup();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(View view) {
        startActivity(new Intent(this, (Class<?>) AmActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$12(View view) {
        startActivity(new Intent(this, (Class<?>) WmActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$13(View view) {
        BinToolsActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$14(View view) {
        startActivity(new Intent(this, (Class<?>) TerminalActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$15(View view) {
        showTab(2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$17(View view) {
        runAsync("Processes", new Operation() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda50
            @Override // app.control.launcher.DeepViewActivity.Operation
            public final ShellBridgeClient.Response call() {
                return DeepViewActivity.this.lambda$onCreate$16();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$16() {
        return ShellBridgeClient.processes(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$19(View view) {
        runAsync("Process detail", new Operation() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda12
            @Override // app.control.launcher.DeepViewActivity.Operation
            public final ShellBridgeClient.Response call() {
                return DeepViewActivity.this.lambda$onCreate$18();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$18() {
        return ShellBridgeClient.processesDetail(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$21(View view) {
        runAsync("Running services", new Operation() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda52
            @Override // app.control.launcher.DeepViewActivity.Operation
            public final ShellBridgeClient.Response call() {
                return DeepViewActivity.this.lambda$onCreate$20();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$20() {
        return ShellBridgeClient.services(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$22(View view) {
        ServicesActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$24(View view) {
        final String string = this.input.getText().toString();
        runAsync("Device log", new Operation() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda0
            @Override // app.control.launcher.DeepViewActivity.Operation
            public final ShellBridgeClient.Response call() {
                return DeepViewActivity.this.lambda$onCreate$23(string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$23(String str) {
        return ShellBridgeClient.logs(this, str, 400);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$26(View view) {
        final String string = this.input.getText().toString();
        runAsync("AppOps", new Operation() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda51
            @Override // app.control.launcher.DeepViewActivity.Operation
            public final ShellBridgeClient.Response call() {
                return DeepViewActivity.this.lambda$onCreate$25(string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$25(String str) {
        return ShellBridgeClient.appOps(this, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$27(View view) {
        startLiveTail();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$28(View view) {
        stopLiveTail("Stopped.");
    }

    private void showTab(int i) {
        this.overviewBox.setVisibility(i == 0 ? 0 : 8);
        this.servicesBox.setVisibility(i == 1 ? 0 : 8);
        this.sensorsBox.setVisibility(i == 2 ? 0 : 8);
        this.appsBox.setVisibility(i == 3 ? 0 : 8);
        this.terminalBox.setVisibility(i != 4 ? 8 : 0);
        if (i == 1 && this.servicesPanel == null) {
            this.servicesPanel = new ServicesActivity.Panel(this, this.servicesBox);
        }
        if (i == 2 && this.sensorsPanel == null) {
            this.sensorsPanel = new SensorsActivity.Panel(this, this.sensorsBox);
        }
        if (i == 3 && this.appsBox.getChildCount() == 0) {
            buildApps();
        }
        if (i != 4 || this.terminalBox.getChildCount() != 0) {
            return;
        }
        buildTerminal();
    }

    private void buildApps() {
        LinearLayout linearLayoutRow = Ui.row(this);
        final LinearLayout[] linearLayoutArr = {new LinearLayout(this)};
        linearLayoutRow.addView(linearLayoutArr[0]);
        Button button = FinderChrome.toolbarButton(this, "⇅ Sort", "Sort apps");
        linearLayoutRow.addView(button);
        this.appsBox.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this));
        final EditText editTextInput = Ui.input(this, "🔍 Search apps…");
        this.appsBox.addView(editTextInput, Ui.wrap(0, 8, 0, 0, this));
        final LinearLayout linearLayoutColumn = Ui.column(this);
        this.appsBox.addView(linearLayoutColumn);
        final LinearLayout linearLayoutColumn2 = Ui.column(this);
        this.appsBox.addView(linearLayoutColumn2, Ui.wrap(0, 8, 0, 0, this));
        final ArrayList arrayList = new ArrayList();
        final PackageManager packageManager = getPackageManager();
        HashSet hashSet = new HashSet();
        Iterator<ResolveInfo> it = packageManager.queryIntentActivities(new Intent("android.intent.action.MAIN").addCategory("android.intent.category.LAUNCHER"), 0).iterator();
        while (it.hasNext()) {
            String str = it.next().activityInfo.packageName;
            if (hashSet.add(str)) {
                try {
                    arrayList.add(packageManager.getApplicationInfo(str, 0));
                } catch (Exception e) {
                }
            }
        }
        final Runnable[] runnableArr = new Runnable[1];
        final Runnable runnable = new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$buildApps$30(linearLayoutArr, runnableArr);
            }
        };
        runnableArr[0] = runnable;
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$buildApps$32(runnableArr, view);
            }
        });
        final Runnable runnable2 = new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$buildApps$40(runnable, packageManager, arrayList, linearLayoutColumn2, editTextInput, linearLayoutColumn);
            }
        };
        editTextInput.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.DeepViewActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                runnable2.run();
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        runnable2.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildApps$30(LinearLayout[] linearLayoutArr, final Runnable[] runnableArr) {
        linearLayoutArr[0].removeAllViews();
        linearLayoutArr[0].addView(FinderChrome.segmented(this, new String[][]{new String[]{FinderChrome.VIEW_ICON, "⊞"}, new String[]{FinderChrome.VIEW_LIST, "☰"}}, FinderChrome.viewMode(this, "deep_apps", FinderChrome.VIEW_LIST), new FinderChrome.ModeListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda15
            @Override // app.control.launcher.FinderChrome.ModeListener
            public final void onMode(String str) {
                DeepViewActivity.this.lambda$buildApps$29(runnableArr, str);
            }
        }));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildApps$29(Runnable[] runnableArr, String str) {
        FinderChrome.setViewMode(this, "deep_apps", str);
        runnableArr[0].run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildApps$32(final Runnable[] runnableArr, View view) {
        FinderChrome.showSortMenu(this, "deep_apps", new FinderChrome.SortListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda17
            @Override // app.control.launcher.FinderChrome.SortListener
            public final void onSortChanged() {
                runnableArr[0].run();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:14:0x003f  */
    /* JADX WARN: Code duplicated, block: B:53:0x01e2  */
    /* JADX WARN: Code duplicated, block: B:68:? A[RETURN, SYNTHETIC] */
    public /* synthetic */ void lambda$buildApps$40(Runnable runnable, PackageManager packageManager, List list, LinearLayout linearLayout, EditText editText, final LinearLayout linearLayout2) {
        Comparator comparatorComparingLong;
        LinearLayout linearLayout3;
        int i;
        int i2;
        PackageManager packageManager2 = packageManager;
        runnable.run();
        String strSortKey = FinderChrome.sortKey(this, "deep_apps");
        boolean zSortAscending = FinderChrome.sortAscending(this, "deep_apps");
        int i3 = 1;
        int i4 = 0;
        switch (strSortKey) {
            case "size":
                comparatorComparingLong = Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda1
                    @Override // java.util.function.ToLongFunction
                    public final long applyAsLong(Object obj) {
                        return new File(((ApplicationInfo) obj).sourceDir).length();
                    }
                });
                break;
            case "date":
                comparatorComparingLong = Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda2
                    @Override // java.util.function.ToLongFunction
                    public final long applyAsLong(Object obj) {
                        return DeepViewActivity.lambda$buildApps$34(packageManager2, (ApplicationInfo) obj);
                    }
                });
                break;
            case "type":
                comparatorComparingLong = Comparator.comparing(new Function() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda3
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((ApplicationInfo) obj).packageName;
                    }
                });
                break;
            default:
                comparatorComparingLong = new Comparator() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda4
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        PackageManager packageManager3 = packageManager2;
                        return String.valueOf(((ApplicationInfo) obj).loadLabel(packageManager3)).compareToIgnoreCase(String.valueOf(((ApplicationInfo) obj2).loadLabel(packageManager3)));
                    }
                };
                break;
        }
        if (!zSortAscending) {
            comparatorComparingLong = comparatorComparingLong.reversed();
        }
        Collections.sort(list, comparatorComparingLong);
        boolean zEquals = FinderChrome.VIEW_ICON.equals(FinderChrome.viewMode(this, "deep_apps", FinderChrome.VIEW_LIST));
        linearLayout.removeAllViews();
        String lowerCase = editText.getText().toString().trim().toLowerCase();
        Iterator it = list.iterator();
        LinearLayout linearLayout4 = null;
        int i5 = 0;
        int i6 = 0;
        while (it.hasNext()) {
            final ApplicationInfo applicationInfo = (ApplicationInfo) it.next();
            final String strValueOf = String.valueOf(applicationInfo.loadLabel(packageManager2));
            if (lowerCase.isEmpty() || strValueOf.toLowerCase().contains(lowerCase) || applicationInfo.packageName.toLowerCase().contains(lowerCase)) {
                if (i5 < 60) {
                    if (zEquals) {
                        if (linearLayout4 == null || i6 >= 4) {
                            LinearLayout linearLayoutRow = Ui.row(this);
                            linearLayout.addView(linearLayoutRow);
                            linearLayout3 = linearLayoutRow;
                            i = i4;
                        } else {
                            i = i6;
                            linearLayout3 = linearLayout4;
                        }
                        LinearLayout linearLayoutColumn = Ui.column(this);
                        linearLayoutColumn.setBackgroundColor(i4);
                        linearLayoutColumn.setGravity(i3);
                        boolean z = zEquals;
                        linearLayoutColumn.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 10.0f), Ui.dp(this, 4.0f), Ui.dp(this, 10.0f));
                        ImageView imageView = new ImageView(this);
                        try {
                            imageView.setImageDrawable(IconPacks.wrapAppIcon(this, applicationInfo.loadIcon(packageManager2), applicationInfo.packageName));
                        } catch (Exception e) {
                        }
                        linearLayoutColumn.addView(imageView, new LinearLayout.LayoutParams(Ui.dp(this, 52.0f), Ui.dp(this, 52.0f)));
                        TextView textViewText = Ui.text(this, strValueOf, 12.0f, Ui.TEXT);
                        textViewText.setGravity(17);
                        textViewText.setMaxLines(2);
                        textViewText.setEllipsize(TextUtils.TruncateAt.END);
                        linearLayoutColumn.addView(textViewText);
                        linearLayoutColumn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda5
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                DeepViewActivity.this.lambda$buildApps$37(linearLayout2, applicationInfo, strValueOf, view);
                            }
                        });
                        linearLayout3.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        i5++;
                        i3 = 1;
                        zEquals = z;
                        i4 = 0;
                        LinearLayout linearLayout5 = linearLayout3;
                        i6 = i + 1;
                        linearLayout4 = linearLayout5;
                    } else {
                        boolean z2 = zEquals;
                        LinearLayout linearLayoutRow2 = Ui.row(this);
                        Button buttonSmallButton = Ui.smallButton(this, strValueOf);
                        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda6
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                DeepViewActivity.this.lambda$buildApps$38(linearLayout2, applicationInfo, strValueOf, view);
                            }
                        });
                        linearLayoutRow2.addView(buttonSmallButton, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        final Switch r2 = new Switch(this);
                        r2.setChecked(appEnabled(applicationInfo.packageName));
                        r2.setContentDescription(strValueOf + " enabled");
                        if (applicationInfo.packageName.equals(getPackageName())) {
                            i2 = 0;
                            r2.setEnabled(false);
                        } else {
                            i2 = 0;
                            r2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda7
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public final void onCheckedChanged(CompoundButton compoundButton, boolean z3) {
                                    DeepViewActivity.this.lambda$buildApps$39(applicationInfo, strValueOf, r2, compoundButton, z3);
                                }
                            });
                        }
                        linearLayoutRow2.addView(r2);
                        linearLayout.addView(linearLayoutRow2, Ui.wrap(i2, 2, i2, i2, this));
                        i5++;
                        // M2: jadx register-restore (packageManager2 = packageManager) removed; it broke effective-final capture above
                        i4 = i2;
                        zEquals = z2;
                        i3 = 1;
                    }
                } else if (i5 == 0) {
                    linearLayout.addView(Ui.body(this, "No match — refine the search."));
                }
            }
        }
        if (i5 == 0) {
            linearLayout.addView(Ui.body(this, "No match — refine the search."));
        }
    }

    static /* synthetic */ long lambda$buildApps$34(PackageManager packageManager, ApplicationInfo applicationInfo) {
        try {
            return packageManager.getPackageInfo(applicationInfo.packageName, 0).firstInstallTime;
        } catch (Exception e) {
            return 0L;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildApps$37(LinearLayout linearLayout, ApplicationInfo applicationInfo, String str, View view) {
        showAppDetail(linearLayout, applicationInfo.packageName, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildApps$38(LinearLayout linearLayout, ApplicationInfo applicationInfo, String str, View view) {
        showAppDetail(linearLayout, applicationInfo.packageName, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildApps$39(ApplicationInfo applicationInfo, String str, Switch r4, CompoundButton compoundButton, boolean z) {
        if (Boolean.TRUE.equals(compoundButton.getTag())) {
            return;
        }
        toggleAppFromSwitch(applicationInfo.packageName, str, z, r4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean appEnabled(String str) {
        try {
            int applicationEnabledSetting = getPackageManager().getApplicationEnabledSetting(str);
            return (applicationEnabledSetting == 2 || applicationEnabledSetting == 3 || applicationEnabledSetting == 4) ? false : true;
        } catch (Exception e) {
            return true;
        }
    }

    private void toggleAppFromSwitch(String str, String str2, boolean z, Switch r12) {
        r12.setEnabled(false);
        this.adbStatus.setText("Running…");
        AdbStarter.runShellCommand(this, z ? "pm enable --user 0 " + str : "pm disable-user --user 0 " + str, new AnonymousClass2(str, r12, z, str2));
    }

    /* JADX INFO: renamed from: app.control.launcher.DeepViewActivity$2, reason: invalid class name */
    class AnonymousClass2 implements AdbStarter.ShellCallback {
        final /* synthetic */ String val$label;
        final /* synthetic */ String val$pkg;
        final /* synthetic */ Switch val$sw;
        final /* synthetic */ boolean val$targetOn;

        AnonymousClass2(String str, Switch r3, boolean z, String str2) {
            this.val$pkg = str;
            this.val$sw = r3;
            this.val$targetOn = z;
            this.val$label = str2;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            DeepViewActivity.this.adbStatus.setText(str);
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onStatus$0(str);
                }
            });
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(boolean z, String str, final String str2) {
            DeepViewActivity deepViewActivity = DeepViewActivity.this;
            final String str3 = this.val$pkg;
            final Switch r3 = this.val$sw;
            final boolean z2 = this.val$targetOn;
            final String str4 = this.val$label;
            deepViewActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onDone$1(str3, r3, z2, str4, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(String str, Switch r3, boolean z, String str2, String str3) {
            String str4;
            boolean zAppEnabled = DeepViewActivity.this.appEnabled(str);
            r3.setTag(Boolean.TRUE);
            r3.setChecked(zAppEnabled);
            r3.setTag(null);
            r3.setEnabled(true);
            TextView textView = DeepViewActivity.this.adbStatus;
            if (zAppEnabled == z) {
                str4 = str2 + (zAppEnabled ? " enabled." : " disabled.");
            } else {
                str4 = "✗ " + str2 + " is still " + (zAppEnabled ? "enabled" : "disabled") + ((str3 == null || str3.isEmpty()) ? "" : ": " + str3);
            }
            textView.setText(str4);
        }
    }

    private void showAppDetail(LinearLayout linearLayout, final String str, final String str2) {
        linearLayout.removeAllViews();
        linearLayout.addView(Ui.sectionLabel(this, str2));
        linearLayout.addView(Ui.body(this, str));
        LinearLayout linearLayoutRow = Ui.row(this);
        Button buttonSmallButton = Ui.smallButton(this, "Launch");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$showAppDetail$41(str, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "Activities");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda21
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$showAppDetail$42(str, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Button buttonSmallButton3 = Ui.smallButton(this, "Force stop");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda22
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$showAppDetail$43(str, str2, view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton3);
        Button buttonSmallButton4 = Ui.smallButton(this, "Disable app");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda23
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$showAppDetail$44(str, str2, view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton4);
        Button buttonSmallButton5 = Ui.smallButton(this, "Enable app");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda24
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$showAppDetail$45(str, str2, view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton5);
        linearLayout.addView(linearLayoutRow2, Ui.wrap(0, 4, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAppDetail$41(String str, View view) {
        InstalledApps.launch(this, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAppDetail$42(String str, View view) {
        Intent intent = new Intent(this, (Class<?>) AmActivity.class);
        intent.putExtra(AmActivity.EXTRA_PKG, str);
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAppDetail$43(String str, String str2, View view) {
        appShell("am force-stop " + str, str2 + " force-stopped.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAppDetail$44(String str, String str2, View view) {
        appShell("pm disable-user --user 0 " + str, str2 + " disabled.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAppDetail$45(String str, String str2, View view) {
        appShell("pm enable --user 0 " + str, str2 + " enabled.");
    }

    /* JADX INFO: renamed from: app.control.launcher.DeepViewActivity$3, reason: invalid class name */
    class AnonymousClass3 implements AdbStarter.ShellCallback {
        final /* synthetic */ String val$doneText;

        AnonymousClass3(String str) {
            this.val$doneText = str;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            DeepViewActivity.this.adbStatus.setText(str);
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(boolean z, String str, String str2) {
            TextView textView = DeepViewActivity.this.adbStatus;
            if (!z) {
                str = "✗ " + str2;
            }
            textView.setText(str);
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, String str, final String str2) {
            DeepViewActivity deepViewActivity = DeepViewActivity.this;
            final String str3 = this.val$doneText;
            deepViewActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onDone$1(z, str3, str2);
                }
            });
        }
    }

    private void appShell(String str, String str2) {
        this.adbStatus.setText("Running…");
        AdbStarter.runShellCommand(this, str, new AnonymousClass3(str2));
    }

    private void buildTerminal() {
        this.termOutput = Ui.text(this, "Connecting once…", 12.0f, Ui.TEXT);
        this.termOutput.setTypeface(Typeface.MONOSPACE);
        this.termOutput.setTextIsSelectable(true);
        this.termOutput.setBackgroundColor(Ui.SURFACE);
        int iDp = Ui.dp(this, 18.0f);
        this.termOutput.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        this.terminalBox.addView(this.termOutput, Ui.wrap(0, 8, 0, 0, this));
        this.termInput = Ui.input(this, "Command");
        this.terminalBox.addView(this.termInput, Ui.wrap(0, 8, 0, 0, this));
        Button button = Ui.button(this, "Run", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda53
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepViewActivity.this.lambda$buildTerminal$46(view);
            }
        });
        this.terminalBox.addView(button, Ui.wrap(0, 8, 0, 0, this));
        AdbStarter.openSession(this, new AnonymousClass5());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTerminal$46(View view) {
        String strTrim = this.termInput.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        this.termInput.setText("");
        this.termText.append("$ ").append(strTrim).append('\n');
        this.termOutput.setText(this.termText.toString());
        AnonymousClass4 anonymousClass4 = new AnonymousClass4();
        if (this.termSession == null) {
            AdbStarter.runShellCommand(this, strTrim, anonymousClass4);
        } else {
            this.termSession.exec(strTrim, anonymousClass4);
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.DeepViewActivity$4, reason: invalid class name */
    class AnonymousClass4 implements AdbStarter.ShellCallback {
        AnonymousClass4() {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(String str) {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, final String str, final String str2) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass4.this.lambda$onDone$0(z, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$0(boolean z, String str, String str2) {
            StringBuilder sb = DeepViewActivity.this.termText;
            if (!z) {
                str = "✗ " + str2;
            } else if (str == null || str.isEmpty()) {
                str = "(no output)";
            }
            sb.append(str).append('\n');
            if (DeepViewActivity.this.termText.length() > 12000) {
                DeepViewActivity.this.termText.delete(0, DeepViewActivity.this.termText.length() - 12000);
            }
            DeepViewActivity.this.termOutput.setText(DeepViewActivity.this.termText.toString());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.DeepViewActivity$5, reason: invalid class name */
    class AnonymousClass5 implements AdbStarter.SessionCallback {
        AnonymousClass5() {
        }

        @Override // app.control.launcher.AdbStarter.SessionCallback
        public void onReady(final AdbStarter.ShellSession shellSession) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$5$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass5.this.lambda$onReady$0(shellSession);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReady$0(AdbStarter.ShellSession shellSession) {
            DeepViewActivity.this.termSession = shellSession;
            DeepViewActivity.this.termOutput.setText("Connected — commands run in this session.");
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFailed$1(String str) {
            DeepViewActivity.this.termOutput.setText(str);
        }

        @Override // app.control.launcher.AdbStarter.SessionCallback
        public void onFailed(final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$5$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass5.this.lambda$onFailed$1(str);
                }
            });
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        HelperPanel.onDeepResume(this);
        super.onResume();
        refreshAdbStates();
        BridgeWatchdogService.kick(this);
        PrivilegedHelperClient.ensureAutoStarted(this, BridgeControl.ORIGIN_UI, true, null);
        ping();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshAdbStates() {
        String str;
        if (this.adbStatus == null) {
            return;
        }
        boolean z = Prefs.get(this).getBoolean(Prefs.KEY_ADB_PAIRED, false);
        TextView textView = this.adbStatus;
        if (z) {
            str = "ADB key: paired — the bridge reconnects by itself.";
        } else {
            str = "ADB key: not paired yet — pair once with the code.";
        }
        textView.setText(str);
        new Thread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$refreshAdbStates$48();
            }
        }, "adb-fingerprint").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshAdbStates$48() {
        final String strOwnFingerprint = AdbKeyStore.ownFingerprint(this);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$refreshAdbStates$47(strOwnFingerprint);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshAdbStates$47(String str) {
        if (this.adbStatus != null) {
            this.adbStatus.setText(String.valueOf(this.adbStatus.getText()) + "\nControl's ADB key fingerprint: " + str);
        }
    }

    private void openDeveloperOptionsPopup() {
        Bundle bundleDeveloperOptionsPopupOptions = InstalledApps.developerOptionsPopupOptions(this);
        Intent intentWirelessDebuggingIntent = wirelessDebuggingIntent();
        if (intentWirelessDebuggingIntent != null) {
            try {
                startActivity(intentWirelessDebuggingIntent, bundleDeveloperOptionsPopupOptions);
                return;
            } catch (Exception e) {
            }
        }
        try {
            Intent intent = new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS");
            intent.addFlags(268435456);
            startActivity(intent, bundleDeveloperOptionsPopupOptions);
        } catch (Exception e2) {
        }
        Toast.makeText(this, "Enable Wireless debugging, then select Pair with code.", 1).show();
    }

    private Intent wirelessDebuggingIntent() {
        PackageManager packageManager = getPackageManager();
        Intent intent = new Intent("android.service.quicksettings.action.QS_TILE_PREFERENCES");
        intent.setPackage("com.android.settings");
        intent.putExtra("android.intent.extra.COMPONENT_NAME", new ComponentName("com.android.settings", "com.android.settings.development.qstile.DevelopmentTiles$WirelessDebugging"));
        intent.addFlags(268435456);
        ResolveInfo resolveInfoResolveActivity = packageManager.resolveActivity(intent, 0);
        if (resolveInfoResolveActivity == null || resolveInfoResolveActivity.activityInfo == null || !"com.android.settings".equals(resolveInfoResolveActivity.activityInfo.packageName) || !resolveInfoResolveActivity.activityInfo.exported) {
            try {
                PackageInfo packageInfo = packageManager.getPackageInfo("com.android.settings", 1);
                if (packageInfo.activities != null) {
                    for (ActivityInfo activityInfo : packageInfo.activities) {
                        if (activityInfo != null && activityInfo.exported && activityInfo.name != null) {
                            CharSequence charSequenceLoadLabel = activityInfo.loadLabel(packageManager);
                            String string = charSequenceLoadLabel == null ? "" : charSequenceLoadLabel.toString();
                            if (activityInfo.name.contains("WirelessDebugging") || "Wireless debugging".equalsIgnoreCase(string)) {
                                Intent intent2 = new Intent();
                                intent2.setComponent(new ComponentName(activityInfo.packageName, activityInfo.name));
                                intent2.addFlags(268435456);
                                return intent2;
                            }
                        }
                    }
                    return null;
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
        return intent;
    }

    private void pairingDialog() {
        final EditText editTextInput = Ui.input(this, "6-digit pairing code");
        editTextInput.setInputType(2);
        Ui.dialogBuilder(this).setTitle("Pair with this phone").setMessage("Read the code from Developer options → Wireless debugging → “Pair device with pairing code”, and type it here. Keep that dialog open while Control looks for the pairing service.").setView(editTextInput).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Pair", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda18
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepViewActivity.this.lambda$pairingDialog$49(editTextInput, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pairingDialog$49(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.length() != 6) {
            Toast.makeText(this, "The pairing code is 6 digits.", 1).show();
        } else {
            this.adbStatus.setText("Pairing attempt started…");
            AdbStarter.pair(this, strTrim, new AnonymousClass6());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.DeepViewActivity$6, reason: invalid class name */
    class AnonymousClass6 implements AdbStarter.Callback {
        AnonymousClass6() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            DeepViewActivity.this.adbStatus.setText(str);
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onStatus(final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$6$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass6.this.lambda$onStatus$0(str);
                }
            });
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onDone(boolean z, final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$6$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass6.this.lambda$onDone$1(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(String str) {
            DeepViewActivity.this.adbStatus.setText(str);
            DeepViewActivity.this.refreshAdbStates();
            DeepViewActivity.this.ping();
        }
    }

    private void copyStarter() {
        ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("Control bridge starter", ShellBridgeClient.starterCommand(this)));
        Toast.makeText(this, "Starter command copied. Run it from a computer connected by adb.", 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void ping() {
        this.status.setText("Checking the bridge…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda25
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$ping$51();
            }
        }, "bridge-ping").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ping$51() {
        final ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(this);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$ping$50(responsePing);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ping$50(ShellBridgeClient.Response response) {
        String str;
        if (response.ok) {
            Prefs.get(this).edit().putBoolean(Prefs.KEY_DEEP_VIEW_ON, true).apply();
            TextView textView = this.status;
            String strVersionFragment = BridgeGate.versionFragment(response.bridgeVersion);
            int i = response.bridgeUid;
            int i2 = response.bridgePid;
            String str2 = response.transport;
            if (response.bridgeVersion < 20) {
                str = " This is an old bridge version — restart it for hold-anywhere (it restarts itself onto the new version).";
            } else {
                str = "";
            }
            textView.setText("Deep view is on — bridge " + strVersionFragment + "running as shell UID " + i + " (PID " + i2 + ", via " + str2 + ")." + str);
            OwnLog.log(this, "Deep view", "Bridge ping succeeded as UID " + response.bridgeUid + " (" + BridgeGate.versionName(response.bridgeVersion) + ")");
        } else {
            this.status.setText("Deep view is off — it starts itself while wireless debugging is on.");
        }
        if (this.watchdogLine != null) {
            this.watchdogLine.setText("Auto-restart: " + BridgeWatchdogService.stateLine(this));
        }
        OverlayRingService.reconcile(this);
    }

    private void startLiveTail() {
        stopLiveTail(null);
        this.liveLines.setLength(0);
        this.liveLineCount = 0;
        this.output.setText("Live log — connecting…");
        this.liveLogButton.setEnabled(false);
        this.stopLiveButton.setEnabled(true);
        this.liveTail = ShellBridgeClient.startLogcatTail(this, this.input.getText().toString(), 200, new AnonymousClass7());
    }

    /* JADX INFO: renamed from: app.control.launcher.DeepViewActivity$7, reason: invalid class name */
    class AnonymousClass7 implements ShellBridgeClient.LogcatTail.Listener {
        AnonymousClass7() {
        }

        @Override // app.control.launcher.ShellBridgeClient.LogcatTail.Listener
        public void onAck() {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$7$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass7.this.lambda$onAck$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onAck$0() {
            if (DeepViewActivity.this.liveLineCount == 0) {
                DeepViewActivity.this.output.setText("Live log — connected. Lines appear as Android writes them.");
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onLine$1(String str) {
            DeepViewActivity.this.appendLiveLine(str);
        }

        @Override // app.control.launcher.ShellBridgeClient.LogcatTail.Listener
        public void onLine(final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$7$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass7.this.lambda$onLine$1(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$2(String str) {
            DeepViewActivity.this.endLiveTail(str);
        }

        @Override // app.control.launcher.ShellBridgeClient.LogcatTail.Listener
        public void onDone(final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$7$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass7.this.lambda$onDone$2(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onError$3(String str) {
            DeepViewActivity.this.endLiveTail("Tail failed: " + str);
        }

        @Override // app.control.launcher.ShellBridgeClient.LogcatTail.Listener
        public void onError(final String str) {
            DeepViewActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$7$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass7.this.lambda$onError$3(str);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void appendLiveLine(String str) {
        int i;
        this.liveLines.append(str).append('\n');
        this.liveLineCount++;
        if (this.liveLineCount > 400) {
            int i2 = 0;
            int i3 = 0;
            while (true) {
                if (i2 >= this.liveLines.length()) {
                    i = -1;
                    break;
                } else if (this.liveLines.charAt(i2) != '\n' || (i3 = i3 + 1) != 100) {
                    i2++;
                } else {
                    i = i2 + 1;
                    break;
                }
            }
            if (i > 0) {
                this.liveLines.delete(0, i);
                this.liveLineCount -= 100;
            }
        }
        this.output.setText("Live log\n\n" + this.liveLines.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void endLiveTail(String str) {
        this.liveTail = null;
        this.liveLogButton.setEnabled(true);
        this.stopLiveButton.setEnabled(false);
        this.output.setText("Live log\n\n" + this.liveLines.toString() + "\n[" + str + "]");
    }

    private void stopLiveTail(String str) {
        if (this.liveTail != null) {
            this.liveTail.stop();
            this.liveTail = null;
        }
        this.liveLogButton.setEnabled(true);
        this.stopLiveButton.setEnabled(false);
        if (str != null) {
            this.output.setText("Live log\n\n" + this.liveLines.toString() + "\n[" + str + "]");
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        stopLiveTail(null);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        stopLiveTail(null);
        if (this.servicesPanel != null) {
            this.servicesPanel.destroy();
        }
        if (this.sensorsPanel != null) {
            this.sensorsPanel.destroy();
        }
        if (this.termSession != null) {
            this.termSession.close();
        }
        super.onDestroy();
    }

    private void runAsync(final String str, final Operation operation) {
        stopLiveTail(null);
        this.output.setText("Working…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$runAsync$53(operation, str);
            }
        }, "bridge-operation").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsync$53(Operation operation, final String str) {
        ShellBridgeClient.Response response; // M2: non-final; try/catch both assign, capture copy below
        try {
            response = operation.call();
        } catch (Exception e) {
            response = new ShellBridgeClient.Response(false, "", e.getMessage(), -1, -1, HardwarePower.PROFILE_NONE, 0);
        }
        final ShellBridgeClient.Response responseResult = response; // M2: capture copy
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepViewActivity$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                DeepViewActivity.this.lambda$runAsync$52(str, responseResult);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: showResult, reason: merged with bridge method [inline-methods] */
    public void lambda$runAsync$52(String str, ShellBridgeClient.Response response) {
        if (!response.ok) {
            this.status.setText("Deep view is off — it starts itself while wireless debugging is on.");
            this.output.setText(str + " is unavailable.\n\n" + response.error + "\n\nStart the bridge with the command above, then tap Check again.");
            return;
        }
        this.status.setText("Deep view is on — bridge " + BridgeGate.versionFragment(response.bridgeVersion) + "running as shell UID " + response.bridgeUid + ".");
        String str2 = response.text;
        if (str2.length() > 60000) {
            str2 = str2.substring(str2.length() - 60000) + "\n\n[Only the last 60,000 characters are shown in this screen.]";
        }
        this.output.setText(str + "\n\n" + str2);
    }
}
