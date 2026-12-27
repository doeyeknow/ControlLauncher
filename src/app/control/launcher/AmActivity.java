/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.eac.EACTags;

public class AmActivity extends ThemedActivity {
    public static final String EXTRA_PKG = "extra_pkg";
    private LinearLayout activityList;
    private boolean destroyed;
    private TextView output;
    private TextView preview;
    private boolean running;
    private LinearLayout runningList;
    private TextView selectedLine;
    private TextView statusLine;
    private final Handler autoHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoRefresh = new Runnable() { // from class: app.control.launcher.AmActivity.1
        @Override // java.lang.Runnable
        public void run() {
            AmActivity.this.loadRunning();
            AmActivity.this.autoHandler.postDelayed(this, 15000L);
        }
    };
    private String selectedPkg = "";
    private String selectedComponent = "";
    private String mode = "start-activity";
    private String action = "";
    private String category = "";
    private String windowing = "";
    private String bucket = "active";
    private String trimLevel = "COMPLETE";
    private String bgLevel = "unrestricted";
    private String userId = "current";
    private String process = "";
    private final Set<String> flags = new HashSet();

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        String strValueOf;
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Activity Manager"));
        linearLayoutColumn.addView(Ui.body(this, "Pick an app, pick an activity, pick a command and its options — nothing to type. The exact line previews below; Run sends it over the ADB shell channel as the shell user. Wireless debugging must be on and Control's key paired."));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(modeButton("Print am help", "help"));
        linearLayoutRow.addView(modeButton("Kill all", "kill-all"));
        linearLayoutRow.addView(modeButton("Idle maintenance", "idle-maintenance"));
        linearLayoutColumn.addView(linearLayoutRow);
        this.selectedLine = Ui.text(this, "No app selected yet.", 13.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.selectedLine, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Running now (auto)"));
        linearLayoutColumn.addView(Ui.body(this, "Tap an app to manage it; long-press force-stops it. Refreshes itself every 15 seconds."));
        this.runningList = Ui.column(this);
        linearLayoutColumn.addView(this.runningList);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "1 · Pick an app"));
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn.addView(linearLayoutColumn2);
        buildAppList(linearLayoutColumn2);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "2 · Pick an activity"));
        this.activityList = Ui.column(this);
        this.activityList.addView(Ui.body(this, "Pick an app above first."));
        linearLayoutColumn.addView(this.activityList);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "3 · Pick a command"));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        linearLayoutRow2.addView(modeButton("Start activity", "start-activity"));
        linearLayoutRow2.addView(modeButton("Start in vsync", "start-in-vsync"));
        linearLayoutRow2.addView(modeButton("Broadcast", "broadcast"));
        linearLayoutColumn.addView(linearLayoutRow2);
        LinearLayout linearLayoutRow3 = Ui.row(this);
        linearLayoutRow3.addView(modeButton("Start service", "start-service"));
        linearLayoutRow3.addView(modeButton("Foreground service", "start-foreground-service"));
        linearLayoutRow3.addView(modeButton("Stop service", "stop-service"));
        linearLayoutColumn.addView(linearLayoutRow3);
        LinearLayout linearLayoutRow4 = Ui.row(this);
        linearLayoutRow4.addView(modeButton("Force-stop", "force-stop"));
        linearLayoutRow4.addView(modeButton("Stop app", "stop-app"));
        linearLayoutRow4.addView(modeButton("Kill", "kill"));
        linearLayoutRow4.addView(modeButton("Crash", "crash"));
        linearLayoutColumn.addView(linearLayoutRow4);
        LinearLayout linearLayoutRow5 = Ui.row(this);
        linearLayoutRow5.addView(modeButton("Make UID idle", "make-uid-idle"));
        linearLayoutRow5.addView(modeButton("Importance", "package-importance"));
        linearLayoutRow5.addView(modeButton("Get standby bucket", "get-standby-bucket"));
        linearLayoutColumn.addView(linearLayoutRow5);
        LinearLayout linearLayoutRow6 = Ui.row(this);
        linearLayoutRow6.addView(modeButton("Set standby bucket", "set-standby-bucket"));
        linearLayoutRow6.addView(modeButton("Get inactive", "get-inactive"));
        linearLayoutRow6.addView(modeButton("Set inactive on", "set-inactive-true"));
        linearLayoutRow6.addView(modeButton("Set inactive off", "set-inactive-false"));
        linearLayoutColumn.addView(linearLayoutRow6);
        LinearLayout linearLayoutRow7 = Ui.row(this);
        linearLayoutRow7.addView(modeButton("Screen compat on", "screen-compat-on"));
        linearLayoutRow7.addView(modeButton("Screen compat off", "screen-compat-off"));
        linearLayoutRow7.addView(modeButton("Clear start info", "clear-start-info"));
        linearLayoutColumn.addView(linearLayoutRow7);
        LinearLayout linearLayoutRow8 = Ui.row(this);
        linearLayoutRow8.addView(modeButton("Clear exit info", "clear-exit-info"));
        linearLayoutRow8.addView(modeButton("Send trim memory", "send-trim-memory"));
        linearLayoutRow8.addView(modeButton("Get bg restriction", "get-bg-restriction-level"));
        linearLayoutColumn.addView(linearLayoutRow8);
        LinearLayout linearLayoutRow9 = Ui.row(this);
        linearLayoutRow9.addView(modeButton("Set bg restriction", "set-bg-restriction-level"));
        linearLayoutRow9.addView(modeButton("To URI", "to-uri"));
        linearLayoutRow9.addView(modeButton("To intent URI", "to-intent-uri"));
        linearLayoutColumn.addView(linearLayoutRow9);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "4 · Options"));
        LinearLayout linearLayoutRow10 = Ui.row(this);
        linearLayoutRow10.addView(flagButton("Wait (-W)", "-W"));
        linearLayoutRow10.addView(flagButton("Stop first (-S)", "-S"));
        linearLayoutRow10.addView(flagButton("Debug (-D)", "-D"));
        linearLayoutRow10.addView(flagButton("Suspend", "--suspend"));
        linearLayoutColumn.addView(linearLayoutRow10);
        LinearLayout linearLayoutRow11 = Ui.row(this);
        linearLayoutRow11.addView(flagButton("Native debug (-N)", "-N"));
        linearLayoutRow11.addView(flagButton("Track allocation", "--track-allocation"));
        linearLayoutRow11.addView(flagButton("Splash icon", "--splashscreen-show-icon"));
        linearLayoutColumn.addView(linearLayoutRow11);
        LinearLayout linearLayoutRow12 = Ui.row(this);
        linearLayoutRow12.addView(flagButton("Grant read URI", "--grant-read-uri-permission"));
        linearLayoutRow12.addView(flagButton("Grant write URI", "--grant-write-uri-permission"));
        linearLayoutColumn.addView(linearLayoutRow12);
        LinearLayout linearLayoutRow13 = Ui.row(this);
        linearLayoutRow13.addView(flagButton("Clear top", "--activity-clear-top"));
        linearLayoutRow13.addView(flagButton("Single top", "--activity-single-top"));
        linearLayoutRow13.addView(flagButton("No history", "--activity-no-history"));
        linearLayoutColumn.addView(linearLayoutRow13);
        LinearLayout linearLayoutRow14 = Ui.row(this);
        linearLayoutRow14.addView(flagButton("Clear task", "--activity-clear-task"));
        linearLayoutRow14.addView(flagButton("Exclude recents", "--activity-exclude-from-recents"));
        linearLayoutRow14.addView(flagButton("No animation", "--activity-no-animation"));
        linearLayoutColumn.addView(linearLayoutRow14);
        LinearLayout linearLayoutRow15 = Ui.row(this);
        linearLayoutRow15.addView(flagButton("Include stopped", "--include-stopped-packages"));
        linearLayoutRow15.addView(flagButton("Exclude stopped", "--exclude-stopped-packages"));
        linearLayoutRow15.addView(flagButton("Receiver foreground", "--receiver-foreground"));
        linearLayoutColumn.addView(linearLayoutRow15);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Windowing mode"));
        LinearLayout linearLayoutRow16 = Ui.row(this);
        linearLayoutRow16.addView(choiceButton("Default", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$0();
            }
        }));
        linearLayoutRow16.addView(choiceButton("Fullscreen", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$1();
            }
        }));
        linearLayoutRow16.addView(choiceButton("Freeform", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$2();
            }
        }));
        linearLayoutRow16.addView(choiceButton("Multi-window", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$3();
            }
        }));
        linearLayoutColumn.addView(linearLayoutRow16);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Action"));
        LinearLayout linearLayoutRow17 = Ui.row(this);
        linearLayoutRow17.addView(choiceButton("None", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$4();
            }
        }));
        linearLayoutRow17.addView(choiceButton("VIEW", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda25
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$5();
            }
        }));
        linearLayoutRow17.addView(choiceButton("MAIN", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda26
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$6();
            }
        }));
        linearLayoutRow17.addView(choiceButton("SEND", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda27
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$7();
            }
        }));
        linearLayoutColumn.addView(linearLayoutRow17);
        LinearLayout linearLayoutRow18 = Ui.row(this);
        linearLayoutRow18.addView(choiceButton("DIAL", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda28
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$8();
            }
        }));
        linearLayoutRow18.addView(choiceButton("EDIT", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda29
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$9();
            }
        }));
        linearLayoutRow18.addView(choiceButton("PICK", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$10();
            }
        }));
        linearLayoutRow18.addView(choiceButton("SEARCH", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$11();
            }
        }));
        linearLayoutColumn.addView(linearLayoutRow18);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Category"));
        LinearLayout linearLayoutRow19 = Ui.row(this);
        linearLayoutRow19.addView(choiceButton("None", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$12();
            }
        }));
        linearLayoutRow19.addView(choiceButton("DEFAULT", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$13();
            }
        }));
        linearLayoutRow19.addView(choiceButton("BROWSABLE", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$14();
            }
        }));
        linearLayoutRow19.addView(choiceButton("LAUNCHER", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$15();
            }
        }));
        linearLayoutColumn.addView(linearLayoutRow19);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Standby bucket / trim / background level"));
        LinearLayout linearLayoutRow20 = Ui.row(this);
        String[] strArr = {"active", "working_set", "frequent", "rare", "restricted"};
        for (int i = 0; i < 5; i++) {
            final String str = strArr[i];
            linearLayoutRow20.addView(choiceButton(str, new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    AmActivity.this.lambda$onCreate$16(str);
                }
            }));
        }
        linearLayoutColumn.addView(linearLayoutRow20);
        LinearLayout linearLayoutRow21 = Ui.row(this);
        String[] strArr2 = {"HIDDEN", "BACKGROUND", "MODERATE", "COMPLETE"};
        for (int i2 = 0; i2 < 4; i2++) {
            final String str2 = strArr2[i2];
            linearLayoutRow21.addView(choiceButton(str2, new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda15
                @Override // java.lang.Runnable
                public final void run() {
                    AmActivity.this.lambda$onCreate$17(str2);
                }
            }));
        }
        linearLayoutColumn.addView(linearLayoutRow21);
        LinearLayout linearLayoutRow22 = Ui.row(this);
        String[] strArr3 = {"unrestricted", "exempted", "adaptive_bucket", "restricted_bucket", "background_restricted", "hibernation"};
        for (int i3 = 0; i3 < 6; i3++) {
            final String str3 = strArr3[i3];
            linearLayoutRow22.addView(choiceButton(str3, new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda16
                @Override // java.lang.Runnable
                public final void run() {
                    AmActivity.this.lambda$onCreate$18(str3);
                }
            }));
        }
        linearLayoutColumn.addView(linearLayoutRow22);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "User"));
        LinearLayout linearLayoutRow23 = Ui.row(this);
        linearLayoutRow23.addView(choiceButton("Current", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$19();
            }
        }));
        linearLayoutRow23.addView(choiceButton("User 0", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$20();
            }
        }));
        linearLayoutRow23.addView(choiceButton("All", new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$onCreate$21();
            }
        }));
        linearLayoutColumn.addView(linearLayoutRow23);
        LinearLayout linearLayoutRow24 = Ui.row(this);
        linearLayoutRow24.addView(modeButton("Current user", "get-current-user"));
        linearLayoutRow24.addView(modeButton("Switch user", "switch-user"));
        linearLayoutRow24.addView(modeButton("Start user", "start-user"));
        linearLayoutColumn.addView(linearLayoutRow24);
        LinearLayout linearLayoutRow25 = Ui.row(this);
        linearLayoutRow25.addView(modeButton("Stop user", "stop-user"));
        linearLayoutRow25.addView(modeButton("Unlock user", "unlock-user"));
        linearLayoutRow25.addView(modeButton("User stopped?", "is-user-stopped"));
        linearLayoutColumn.addView(linearLayoutRow25);
        LinearLayout linearLayoutRow26 = Ui.row(this);
        linearLayoutRow26.addView(modeButton("User state", "get-started-user-state"));
        linearLayoutRow26.addView(modeButton("Logout user", "logout-user"));
        linearLayoutRow26.addView(modeButton("List user displays", "list-displays-for-starting-users"));
        linearLayoutColumn.addView(linearLayoutRow26);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Processes"));
        LinearLayout linearLayoutColumn3 = Ui.column(this);
        linearLayoutColumn.addView(linearLayoutColumn3);
        buildProcessList(linearLayoutColumn3);
        LinearLayout linearLayoutRow27 = Ui.row(this);
        linearLayoutRow27.addView(modeButton("Compact some", "compact-some"));
        linearLayoutRow27.addView(modeButton("Compact full", "compact-full"));
        linearLayoutRow27.addView(modeButton("Freeze", "freeze"));
        linearLayoutRow27.addView(modeButton("Unfreeze", "unfreeze"));
        linearLayoutColumn.addView(linearLayoutRow27);
        LinearLayout linearLayoutRow28 = Ui.row(this);
        linearLayoutRow28.addView(modeButton("Is frozen?", "isfrozen"));
        linearLayoutRow28.addView(modeButton("Profile stop", "profile-stop"));
        linearLayoutRow28.addView(modeButton("Dump heap", "dumpheap"));
        linearLayoutRow28.addView(modeButton("Compact system", "compact-system"));
        linearLayoutColumn.addView(linearLayoutRow28);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "System"));
        LinearLayout linearLayoutRow29 = Ui.row(this);
        linearLayoutRow29.addView(modeButton("Stack list", "stack-list"));
        linearLayoutRow29.addView(modeButton("Task lock stop", "task-lock-stop"));
        linearLayoutRow29.addView(modeButton("Supports multiwindow", "supports-multiwindow"));
        linearLayoutColumn.addView(linearLayoutRow29);
        LinearLayout linearLayoutRow30 = Ui.row(this);
        linearLayoutRow30.addView(modeButton("Supports split screen", "supports-split-screen-multi-window"));
        linearLayoutRow30.addView(modeButton("Get config", "get-config"));
        linearLayoutRow30.addView(modeButton("Capabilities", "capabilities"));
        linearLayoutColumn.addView(linearLayoutRow30);
        LinearLayout linearLayoutRow31 = Ui.row(this);
        linearLayoutRow31.addView(modeButton("Bug report", "bug-report"));
        linearLayoutRow31.addView(modeButton("Write state", "write"));
        linearLayoutRow31.addView(modeButton("Clear debug app", "clear-debug-app"));
        linearLayoutColumn.addView(linearLayoutRow31);
        LinearLayout linearLayoutRow32 = Ui.row(this);
        linearLayoutRow32.addView(modeButton("Set debug app", "set-debug-app"));
        linearLayoutRow32.addView(modeButton("Track associations", "track-associations"));
        linearLayoutRow32.addView(modeButton("Untrack associations", "untrack-associations"));
        linearLayoutColumn.addView(linearLayoutRow32);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Command line"));
        this.preview = Ui.text(this, "", 13.0f, Ui.ACCENT);
        this.preview.setTypeface(Typeface.MONOSPACE);
        this.preview.setBackgroundColor(Ui.SURFACE);
        this.preview.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        this.preview.setTextIsSelectable(true);
        linearLayoutColumn.addView(this.preview, Ui.wrap(0, 4, 0, 0, this));
        Button button = Ui.button(this, "Run command", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda21
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AmActivity.this.lambda$onCreate$22(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 12, 0, 0, this));
        this.statusLine = Ui.text(this, "", 13.0f, Ui.DIM);
        linearLayoutColumn.addView(this.statusLine, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Output"));
        this.output = Ui.text(this, "Nothing run yet. Pick an app to begin.", 13.0f, Ui.TEXT);
        this.output.setTypeface(Typeface.MONOSPACE);
        this.output.setBackgroundColor(Ui.SURFACE);
        this.output.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        this.output.setTextIsSelectable(true);
        linearLayoutColumn.addView(this.output, Ui.wrap(0, 4, 0, 0, this));
        refreshPreview();
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PKG);
        if (stringExtra != null && !stringExtra.isEmpty()) {
            try {
                strValueOf = String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(stringExtra, 0)));
            } catch (Exception e) {
                strValueOf = stringExtra;
            }
            selectApp(stringExtra, strValueOf);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        this.windowing = "";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        this.windowing = "1";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2() {
        this.windowing = "5";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3() {
        this.windowing = "6";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4() {
        this.action = "";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5() {
        this.action = "android.intent.action.VIEW";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6() {
        this.action = "android.intent.action.MAIN";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7() {
        this.action = "android.intent.action.SEND";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8() {
        this.action = "android.intent.action.DIAL";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9() {
        this.action = "android.intent.action.EDIT";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10() {
        this.action = "android.intent.action.PICK";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11() {
        this.action = "android.intent.action.SEARCH";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$12() {
        this.category = "";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$13() {
        this.category = "android.intent.category.DEFAULT";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$14() {
        this.category = "android.intent.category.BROWSABLE";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$15() {
        this.category = "android.intent.category.LAUNCHER";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$16(String str) {
        this.bucket = str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$17(String str) {
        this.trimLevel = str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$18(String str) {
        this.bgLevel = str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$19() {
        this.userId = "current";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$20() {
        this.userId = "0";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$21() {
        this.userId = "all";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$22(View view) {
        runCommand();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.autoHandler.removeCallbacks(this.autoRefresh);
        this.autoHandler.post(this.autoRefresh);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.autoHandler.removeCallbacks(this.autoRefresh);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        this.autoHandler.removeCallbacks(this.autoRefresh);
        super.onDestroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadRunning() {
        new Thread(new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$loadRunning$26();
            }
        }, "am-running").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadRunning$26() {
        final ShellBridgeClient.Response responseProcesses = ShellBridgeClient.processes(this);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                AmActivity.this.lambda$loadRunning$25(responseProcesses);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadRunning$25(ShellBridgeClient.Response response) {
        String str;
        if (this.destroyed || this.runningList == null) {
            return;
        }
        this.runningList.removeAllViews();
        if (!response.ok || response.text == null) {
            this.runningList.addView(Ui.body(this, "Bridge not answering — start Deep view first."));
            return;
        }
        PackageManager packageManager = getPackageManager();
        HashSet<String> hashSet = new HashSet<>();
        Iterator<ApplicationInfo> it = packageManager.getInstalledApplications(0).iterator();
        while (it.hasNext()) {
            hashSet.add(it.next().packageName);
        }
        HashSet hashSet2 = new HashSet();
        int i = 0;
        for (ProcessRules.Row row : ProcessRules.parse(response.text, hashSet)) {
            if (row.packageName != null && hashSet2.add(row.packageName)) {
                if (i >= 12) {
                    break;
                }
                String strLabel; // M2: per-iteration label (final was hoisted out of loop by jadx)
                try {
                    strLabel = String.valueOf(packageManager.getApplicationLabel(packageManager.getApplicationInfo(row.packageName, 0)));
                } catch (Exception e) {
                    strLabel = row.packageName;
                }
                final String strValueOf = strLabel;
                if (row.cpuPercent >= 0.0d) {
                    str = String.format(Locale.US, " · %.0f%% CPU", Double.valueOf(row.cpuPercent));
                } else {
                    str = "";
                }
                Button buttonSmallButton = Ui.smallButton(this, strValueOf + str);
                final String str2 = row.packageName;
                buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda30
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        AmActivity.this.lambda$loadRunning$23(str2, strValueOf, view);
                    }
                });
                buttonSmallButton.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda31
                    @Override // android.view.View.OnLongClickListener
                    public final boolean onLongClick(View view) {
                        return AmActivity.this.lambda$loadRunning$24(strValueOf, str2, view);
                    }
                });
                this.runningList.addView(buttonSmallButton, Ui.wrap(0, 2, 0, 0, this));
                i++;
            }
        }
        if (i == 0) {
            this.runningList.addView(Ui.body(this, "No running apps found."));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadRunning$23(String str, String str2, View view) {
        selectApp(str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$loadRunning$24(String str, String str2, View view) {
        this.statusLine.setText("Force-stopping " + str + "…");
        AdbStarter.runShellCommand(this, "am force-stop " + str2, new AnonymousClass2(str));
        return true;
    }

    /* JADX INFO: renamed from: app.control.launcher.AmActivity$2, reason: invalid class name */
    class AnonymousClass2 implements AdbStarter.ShellCallback {
        final /* synthetic */ String val$lbl;

        AnonymousClass2(String str) {
            this.val$lbl = str;
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            AmActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.AmActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (!AmActivity.this.destroyed) {
                AmActivity.this.statusLine.setText(str);
            }
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, String str, final String str2) {
            AmActivity amActivity = AmActivity.this;
            final String str3 = this.val$lbl;
            amActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.AmActivity$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onDone$1(z, str3, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(boolean z, String str, String str2) {
            String str3;
            if (AmActivity.this.destroyed) {
                return;
            }
            TextView textView = AmActivity.this.statusLine;
            if (z) {
                str3 = "Force-stopped " + str + ".";
            } else {
                str3 = "✗ " + str2;
            }
            textView.setText(str3);
            AmActivity.this.loadRunning();
        }
    }

    private void buildAppList(LinearLayout linearLayout) {
        final PackageManager packageManager = getPackageManager();
        ArrayList<ApplicationInfo> arrayList = new ArrayList(packageManager.getInstalledApplications(0));
        Collections.sort(arrayList, new Comparator() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda3
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                PackageManager packageManager2 = packageManager;
                return String.valueOf(((ApplicationInfo) obj).loadLabel(packageManager2)).compareToIgnoreCase(String.valueOf(((ApplicationInfo) obj2).loadLabel(packageManager2)));
            }
        });
        for (final ApplicationInfo applicationInfo : arrayList) {
            final String strValueOf = String.valueOf(applicationInfo.loadLabel(packageManager));
            Button buttonSmallButton = Ui.smallButton(this, strValueOf);
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    AmActivity.this.lambda$buildAppList$28(applicationInfo, strValueOf, view);
                }
            });
            linearLayout.addView(buttonSmallButton);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppList$28(ApplicationInfo applicationInfo, String str, View view) {
        selectApp(applicationInfo.packageName, str);
    }

    private void selectApp(final String str, final String str2) {
        this.selectedPkg = str;
        this.selectedComponent = "";
        this.selectedLine.setText("App: " + str2 + " (" + str + ")");
        this.activityList.removeAllViews();
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(str, 1);
            if (packageInfo.activities == null || packageInfo.activities.length == 0) {
                this.activityList.addView(Ui.body(this, "No activities declared."));
            } else {
                for (ActivityInfo activityInfo : packageInfo.activities) {
                    final String str3 = activityInfo.name;
                    final String strSubstring = str3.startsWith(str) ? str3.substring(str.length()) : str3;
                    Button buttonSmallButton = Ui.smallButton(this, strSubstring + (activityInfo.exported ? "" : " (not exported)"));
                    buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda33
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            AmActivity.this.lambda$selectApp$29(str, str3, str2, strSubstring, view);
                        }
                    });
                    this.activityList.addView(buttonSmallButton);
                }
            }
        } catch (Exception e) {
            this.activityList.addView(Ui.body(this, "Could not read activities: " + e.getMessage()));
        }
        refreshPreview();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$selectApp$29(String str, String str2, String str3, String str4, View view) {
        this.selectedComponent = str + SharePayload.PAGE_PATH + str2;
        this.selectedLine.setText("App: " + str3 + " · Activity: " + str4);
        refreshPreview();
    }

    private void buildProcessList(LinearLayout linearLayout) {
        try {
            List<ActivityManager.RunningAppProcessInfo> runningAppProcesses = ((ActivityManager) getSystemService("activity")).getRunningAppProcesses();
            if (runningAppProcesses != null && !runningAppProcesses.isEmpty()) {
                for (final ActivityManager.RunningAppProcessInfo runningAppProcessInfo : runningAppProcesses) {
                    Button buttonSmallButton = Ui.smallButton(this, runningAppProcessInfo.processName + " (" + runningAppProcessInfo.pid + ")");
                    buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda1
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            AmActivity.this.lambda$buildProcessList$30(runningAppProcessInfo, view);
                        }
                    });
                    linearLayout.addView(buttonSmallButton);
                }
                return;
            }
            linearLayout.addView(Ui.body(this, "No running processes listed."));
        } catch (Exception e) {
            linearLayout.addView(Ui.body(this, "Could not list processes: " + e.getMessage()));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildProcessList$30(ActivityManager.RunningAppProcessInfo runningAppProcessInfo, View view) {
        this.process = runningAppProcessInfo.processName;
        refreshPreview();
    }

    private Button modeButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AmActivity.this.lambda$modeButton$31(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$modeButton$31(String str, View view) {
        this.mode = str;
        refreshPreview();
    }

    private Button flagButton(final String str, final String str2) {
        final Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AmActivity.this.lambda$flagButton$32(str2, buttonSmallButton, str, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$flagButton$32(String str, Button button, String str2, View view) {
        if (!this.flags.remove(str)) {
            this.flags.add(str);
        }
        button.setText((this.flags.contains(str) ? "✓ " : "") + str2);
        refreshPreview();
    }

    private Button choiceButton(String str, final Runnable runnable) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AmActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AmActivity.this.lambda$choiceButton$33(runnable, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$choiceButton$33(Runnable runnable, View view) {
        runnable.run();
        refreshPreview();
    }

    private static String q(String str) {
        return "'" + str.replace("'", "'\\''") + "'";
    }

    private String intentSpec() {
        StringBuilder sb = new StringBuilder();
        if (!this.action.isEmpty()) {
            sb.append(" -a ").append(q(this.action));
        }
        if (!this.category.isEmpty()) {
            sb.append(" -c ").append(q(this.category));
        }
        if (!this.selectedComponent.isEmpty()) {
            sb.append(" -n ").append(q(this.selectedComponent));
        }
        for (String str : this.flags) {
            if (str.startsWith("--grant") || str.startsWith("--activity") || str.startsWith("--receiver") || str.startsWith("--include") || str.startsWith("--exclude")) {
                sb.append(' ').append(str);
            }
        }
        return sb.toString();
    }

    private String userArg() {
        return " --user " + this.userId;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:179:0x02d1  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private String buildCommand() {
        byte b;
        String str = this.mode;
        switch (str.hashCode()) {
            case -2121667104:
                if (str.equals("dumpheap")) {
                    b = 19;
                } else {
                    b = -1;
                }
                break;
            case -2031345787:
                if (str.equals("set-inactive-true")) {
                    b = 41;
                } else {
                    b = -1;
                }
                break;
            case -1969672196:
                if (str.equals("set-debug-app")) {
                    b = 29;
                } else {
                    b = -1;
                }
                break;
            case -1719979774:
                if (str.equals("get-inactive")) {
                    b = 40;
                } else {
                    b = -1;
                }
                break;
            case -1710503333:
                if (str.equals("package-importance")) {
                    b = 37;
                } else {
                    b = -1;
                }
                break;
            case -1667670943:
                if (str.equals("get-standby-bucket")) {
                    b = 38;
                } else {
                    b = -1;
                }
                break;
            case -1619282346:
                if (str.equals("start-user")) {
                    b = 5;
                } else {
                    b = -1;
                }
                break;
            case -1618876223:
                if (str.equals("broadcast")) {
                    b = TarConstants.LF_CONTIG;
                } else {
                    b = -1;
                }
                break;
            case -1514943892:
                if (str.equals("list-displays-for-starting-users")) {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                } else {
                    b = -1;
                }
                break;
            case -1487597642:
                if (str.equals("capabilities")) {
                    b = 25;
                } else {
                    b = -1;
                }
                break;
            case -1303445945:
                if (str.equals("send-trim-memory")) {
                    b = 47;
                } else {
                    b = -1;
                }
                break;
            case -1266402665:
                if (str.equals("freeze")) {
                    b = 15;
                } else {
                    b = -1;
                }
                break;
            case -1131287478:
                if (str.equals("start-service")) {
                    b = TarConstants.LF_BLK;
                } else {
                    b = -1;
                }
                break;
            case -907667276:
                if (str.equals("unlock-user")) {
                    b = 7;
                } else {
                    b = -1;
                }
                break;
            case -892396682:
                if (str.equals("start-foreground-service")) {
                    b = TarConstants.LF_DIR;
                } else {
                    b = -1;
                }
                break;
            case -878494906:
                if (str.equals("set-bg-restriction-level")) {
                    b = TarConstants.LF_LINK;
                } else {
                    b = -1;
                }
                break;
            case -870018278:
                if (str.equals("to-uri")) {
                    b = TarConstants.LF_SYMLINK;
                } else {
                    b = -1;
                }
                break;
            case -812219210:
                if (str.equals("get-current-user")) {
                    b = 3;
                } else {
                    b = -1;
                }
                break;
            case -747637291:
                if (str.equals("set-standby-bucket")) {
                    b = 39;
                } else {
                    b = -1;
                }
                break;
            case -699625063:
                if (str.equals("get-config")) {
                    b = 24;
                } else {
                    b = -1;
                }
                break;
            case -656088391:
                if (str.equals("clear-start-info")) {
                    b = 45;
                } else {
                    b = -1;
                }
                break;
            case -606123342:
                if (str.equals("kill-all")) {
                    b = 1;
                } else {
                    b = -1;
                }
                break;
            case -548621938:
                if (str.equals("is-user-stopped")) {
                    b = 8;
                } else {
                    b = -1;
                }
                break;
            case -387147436:
                if (str.equals("track-associations")) {
                    b = 30;
                } else {
                    b = -1;
                }
                break;
            case -379899280:
                if (str.equals("unfreeze")) {
                    b = 16;
                } else {
                    b = -1;
                }
                break;
            case -138040195:
                if (str.equals("clear-exit-info")) {
                    b = 46;
                } else {
                    b = -1;
                }
                break;
            case -103598939:
                if (str.equals("screen-compat-off")) {
                    b = 44;
                } else {
                    b = -1;
                }
                break;
            case -74413870:
                if (str.equals("get-bg-restriction-level")) {
                    b = TarConstants.LF_NORMAL;
                } else {
                    b = -1;
                }
                break;
            case -27715536:
                if (str.equals("make-uid-idle")) {
                    b = 36;
                } else {
                    b = -1;
                }
                break;
            case 3198785:
                if (str.equals("help")) {
                    b = 0;
                } else {
                    b = -1;
                }
                break;
            case 3291998:
                if (str.equals("kill")) {
                    b = 34;
                } else {
                    b = -1;
                }
                break;
            case 67733241:
                if (str.equals("compact-full")) {
                    b = 13;
                } else {
                    b = -1;
                }
                break;
            case 68114782:
                if (str.equals("compact-some")) {
                    b = ConstantPoolEntry.CP_NameAndType;
                } else {
                    b = -1;
                }
                break;
            case 88586660:
                if (str.equals("force-stop")) {
                    b = 32;
                } else {
                    b = -1;
                }
                break;
            case 94921639:
                if (str.equals("crash")) {
                    b = 35;
                } else {
                    b = -1;
                }
                break;
            case 113399775:
                if (str.equals("write")) {
                    b = 27;
                } else {
                    b = -1;
                }
                break;
            case 324081738:
                if (str.equals("isfrozen")) {
                    b = 17;
                } else {
                    b = -1;
                }
                break;
            case 524459292:
                if (str.equals("task-lock-stop")) {
                    b = 21;
                } else {
                    b = -1;
                }
                break;
            case 549617690:
                if (str.equals("start-activity")) {
                    b = 57;
                } else {
                    b = -1;
                }
                break;
            case 622433197:
                if (str.equals("untrack-associations")) {
                    b = 31;
                } else {
                    b = -1;
                }
                break;
            case 667014829:
                if (str.equals("bug-report")) {
                    b = 26;
                } else {
                    b = -1;
                }
                break;
            case 680834441:
                if (str.equals("supports-split-screen-multi-window")) {
                    b = 23;
                } else {
                    b = -1;
                }
                break;
            case 759066228:
                if (str.equals("start-in-vsync")) {
                    b = 56;
                } else {
                    b = -1;
                }
                break;
            case 764545184:
                if (str.equals("supports-multiwindow")) {
                    b = 22;
                } else {
                    b = -1;
                }
                break;
            case 808179021:
                if (str.equals("to-intent-uri")) {
                    b = TarConstants.LF_CHR;
                } else {
                    b = -1;
                }
                break;
            case 1043227673:
                if (str.equals("compact-system")) {
                    b = 14;
                } else {
                    b = -1;
                }
                break;
            case 1078591527:
                if (str.equals("clear-debug-app")) {
                    b = 28;
                } else {
                    b = -1;
                }
                break;
            case 1177698726:
                if (str.equals("profile-stop")) {
                    b = 18;
                } else {
                    b = -1;
                }
                break;
            case 1219773618:
                if (str.equals("get-started-user-state")) {
                    b = 9;
                } else {
                    b = -1;
                }
                break;
            case 1439346188:
                if (str.equals("set-inactive-false")) {
                    b = 42;
                } else {
                    b = -1;
                }
                break;
            case 1583986358:
                if (str.equals("stop-user")) {
                    b = 6;
                } else {
                    b = -1;
                }
                break;
            case 1659226089:
                if (str.equals("screen-compat-on")) {
                    b = 43;
                } else {
                    b = -1;
                }
                break;
            case 1683676718:
                if (str.equals("logout-user")) {
                    b = 10;
                } else {
                    b = -1;
                }
                break;
            case 1713645014:
                if (str.equals("stop-app")) {
                    b = 33;
                } else {
                    b = -1;
                }
                break;
            case 1861559962:
                if (str.equals("idle-maintenance")) {
                    b = 2;
                } else {
                    b = -1;
                }
                break;
            case 1863290858:
                if (str.equals("stop-service")) {
                    b = TarConstants.LF_FIFO;
                } else {
                    b = -1;
                }
                break;
            case 1990091971:
                if (str.equals("stack-list")) {
                    b = 20;
                } else {
                    b = -1;
                }
                break;
            case 2083239620:
                if (str.equals("switch-user")) {
                    b = 4;
                } else {
                    b = -1;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                return "am help";
            case 1:
                return "am kill-all";
            case 2:
                return "am idle-maintenance";
            case 3:
                return "am get-current-user";
            case 4:
                return "am switch-user " + this.userId;
            case 5:
                return "am start-user -w " + this.userId;
            case 6:
                return "am stop-user -w " + this.userId;
            case 7:
                return "am unlock-user " + this.userId;
            case 8:
                return "am is-user-stopped " + this.userId;
            case 9:
                return "am get-started-user-state " + this.userId;
            case 10:
                return "am logout-user " + this.userId;
            case 11:
                return "am list-displays-for-starting-users";
            case 12:
                return "am compact some " + q(this.process);
            case 13:
                return "am compact full " + q(this.process);
            case 14:
                return "am compact system";
            case 15:
                return "am freeze " + q(this.process);
            case 16:
                return "am unfreeze " + q(this.process);
            case 17:
                return "am isfrozen " + q(this.process);
            case 18:
                return "am profile stop " + q(this.process);
            case 19:
                return "am dumpheap " + q(this.process) + " /sdcard/heap.hprof";
            case 20:
                return "am stack list";
            case 21:
                return "am task lock stop";
            case 22:
                return "am supports-multiwindow";
            case 23:
                return "am supports-split-screen-multi-window";
            case 24:
                return "am get-config";
            case 25:
                return "am capabilities";
            case 26:
                return "am bug-report --progress";
            case 27:
                return "am write";
            case 28:
                return "am clear-debug-app";
            case 29:
                return "am set-debug-app -w " + q(this.selectedPkg);
            case 30:
                return "am track-associations";
            case 31:
                return "am untrack-associations";
            case 32:
                return "am force-stop" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case 33:
                return "am stop-app" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case 34:
                return "am kill" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case 35:
                return "am crash " + q(this.selectedPkg);
            case 36:
                return "am make-uid-idle" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case EACTags.APPLICATION_EFFECTIVE_DATE /* 37 */:
                return "am package-importance " + q(this.selectedPkg);
            case EACTags.CARD_EFFECTIVE_DATE /* 38 */:
                return "am get-standby-bucket" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case EACTags.INTERCHANGE_CONTROL /* 39 */:
                return "am set-standby-bucket" + userArg() + StringUtils.SPACE + q(this.selectedPkg) + StringUtils.SPACE + this.bucket;
            case 40:
                return "am get-inactive" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case EACTags.INTERCHANGE_PROFILE /* 41 */:
                return "am set-inactive" + userArg() + StringUtils.SPACE + q(this.selectedPkg) + " true";
            case EACTags.CURRENCY_CODE /* 42 */:
                return "am set-inactive" + userArg() + StringUtils.SPACE + q(this.selectedPkg) + " false";
            case EACTags.DATE_OF_BIRTH /* 43 */:
                return "am screen-compat on " + q(this.selectedPkg);
            case EACTags.CARDHOLDER_NATIONALITY /* 44 */:
                return "am screen-compat off " + q(this.selectedPkg);
            case EACTags.LANGUAGE_PREFERENCES /* 45 */:
                return "am clear-start-info" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case 46:
                return "am clear-exit-info" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case 47:
                return "am send-trim-memory" + userArg() + StringUtils.SPACE + q(this.selectedPkg) + StringUtils.SPACE + this.trimLevel;
            case 48:
                return "am get-bg-restriction-level" + userArg() + StringUtils.SPACE + q(this.selectedPkg);
            case 49:
                return "am set-bg-restriction-level" + userArg() + StringUtils.SPACE + q(this.selectedPkg) + StringUtils.SPACE + this.bgLevel;
            case 50:
                return "am to-uri" + intentSpec();
            case EACTags.TRANSACTION_DATE /* 51 */:
                return "am to-intent-uri" + intentSpec();
            case EACTags.CARD_SEQUENCE_NUMBER /* 52 */:
            case 53:
            case 54:
                return "am " + this.mode + userArg() + intentSpec();
            case 55:
                return "am broadcast" + userArg() + intentSpec();
            default:
                StringBuilder sbAppend = new StringBuilder("am ").append(this.mode);
                for (String str2 : this.flags) {
                    if (str2.equals("-W") || str2.equals("-S") || str2.equals("-D") || str2.equals("-N") || str2.equals("--suspend") || str2.equals("--track-allocation") || str2.equals("--splashscreen-show-icon")) {
                        sbAppend.append(' ').append(str2);
                    }
                }
                if (!this.windowing.isEmpty()) {
                    sbAppend.append(" --windowingMode ").append(this.windowing);
                }
                sbAppend.append(userArg()).append(intentSpec());
                return sbAppend.toString();
        }
    }

    private String validationError() {
        if (((this.mode.equals("help") || this.mode.equals("kill-all") || this.mode.equals("idle-maintenance") || this.mode.equals("get-current-user") || (this.mode.contains("user") && !this.mode.equals("userArg")) || this.mode.startsWith("compact") || this.mode.equals("freeze") || this.mode.equals("unfreeze") || this.mode.equals("isfrozen") || this.mode.equals("profile-stop") || this.mode.equals("dumpheap") || this.mode.equals("stack-list") || this.mode.equals("task-lock-stop") || this.mode.startsWith("supports") || this.mode.equals("get-config") || this.mode.equals("capabilities") || this.mode.equals("bug-report") || this.mode.equals("write") || this.mode.equals("clear-debug-app") || this.mode.contains("associations") || this.mode.equals("list-displays-for-starting-users")) ? false : true) && this.selectedPkg.isEmpty()) {
            return "Pick an app first.";
        }
        if ((this.mode.equals("compact-some") || this.mode.equals("compact-full") || this.mode.equals("freeze") || this.mode.equals("unfreeze") || this.mode.equals("isfrozen") || this.mode.equals("profile-stop") || this.mode.equals("dumpheap")) && this.process.isEmpty()) {
            return "Pick a process first.";
        }
        if ((this.mode.equals("start-activity") || this.mode.equals("start-in-vsync") || this.mode.contains("service") || this.mode.equals("broadcast")) && this.selectedComponent.isEmpty() && this.action.isEmpty()) {
            return "Pick an activity or an action first.";
        }
        return "";
    }

    private void refreshPreview() {
        String strBuildCommand;
        String strValidationError = validationError();
        TextView textView = this.preview;
        if (strValidationError.isEmpty()) {
            strBuildCommand = buildCommand();
        } else {
            strBuildCommand = buildCommand() + "\n(" + strValidationError + ")";
        }
        textView.setText(strBuildCommand);
    }

    private void runCommand() {
        if (this.running) {
            return;
        }
        String strValidationError = validationError();
        if (!strValidationError.isEmpty()) {
            this.statusLine.setText(strValidationError);
            return;
        }
        String strBuildCommand = buildCommand();
        this.running = true;
        this.statusLine.setText("Running…");
        this.output.setText("$ " + strBuildCommand);
        AdbStarter.runShellCommand(this, strBuildCommand, new AnonymousClass3(strBuildCommand));
    }

    /* JADX INFO: renamed from: app.control.launcher.AmActivity$3, reason: invalid class name */
    class AnonymousClass3 implements AdbStarter.ShellCallback {
        final /* synthetic */ String val$command;

        AnonymousClass3(String str) {
            this.val$command = str;
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            AmActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.AmActivity$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (!AmActivity.this.destroyed) {
                AmActivity.this.statusLine.setText(str);
            }
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, final String str, final String str2) {
            AmActivity amActivity = AmActivity.this;
            final String str3 = this.val$command;
            amActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.AmActivity$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onDone$1(z, str, str3, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(boolean z, String str, String str2, String str3) {
            if (AmActivity.this.destroyed) {
                return;
            }
            AmActivity.this.running = false;
            AmActivity.this.statusLine.setText("");
            if (!z) {
                AmActivity.this.output.setText("$ " + str2 + "\n✗ " + str3);
                return;
            }
            String strTrim = str != null ? str.trim() : "";
            TextView textView = AmActivity.this.output;
            if (strTrim.isEmpty()) {
                strTrim = "(no output)";
            }
            textView.setText("$ " + str2 + StringUtils.LF + strTrim);
        }
    }
}
