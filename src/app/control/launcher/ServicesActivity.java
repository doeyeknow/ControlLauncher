/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

public class ServicesActivity extends ThemedActivity {
    private Panel panel;

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) ServicesActivity.class));
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "System services"));
        this.panel = new Panel(this, linearLayoutColumn);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.panel != null) {
            this.panel.destroy();
        }
        super.onDestroy();
    }

    static final class Panel {
        private final Activity a;
        private boolean binderMode;
        private boolean destroyed;
        private LinearLayout detailBox;
        private LinearLayout listBox;
        private TextView output;
        private EditText search;
        private TextView statusLine;
        private static final Pattern RECORD = Pattern.compile("ServiceRecord\\{[^ ]+ u\\d+ ([^}]+)\\}");
        private static final Pattern PROC = Pattern.compile("ProcessRecord\\{[^ ]+ (\\d+):");
        private List<Svc> services = new ArrayList();
        private List<String> binder = new ArrayList();

        Panel(Activity activity, LinearLayout linearLayout) {
            this.a = activity;
            build(linearLayout);
            load();
        }

        void destroy() {
            this.destroyed = true;
        }

        /* JADX INFO: Access modifiers changed from: private */
        static class Svc {
            String cls;
            int pid;
            String pkg;
            String process;

            private Svc() {
                this.process = "";
                this.pid = -1;
            }
        }

        private void build(LinearLayout linearLayout) {
            int iDp = Ui.dp(this.a, 18.0f);
            this.statusLine = Ui.text(this.a, "", 13.0f, Ui.DIM);
            linearLayout.addView(this.statusLine, Ui.wrap(0, 6, 0, 0, this.a));
            LinearLayout linearLayoutRow = Ui.row(this.a);
            Button buttonSmallButton = Ui.smallButton(this.a, "Running services");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$build$0(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
            Button buttonSmallButton2 = Ui.smallButton(this.a, "Binder services");
            buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$build$1(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton2);
            Button buttonSmallButton3 = Ui.smallButton(this.a, "Refresh");
            buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$build$2(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton3);
            linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.a));
            this.search = Ui.input(this.a, "Search services…");
            this.search.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.ServicesActivity.Panel.1
                @Override // android.text.TextWatcher
                public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                }

                @Override // android.text.TextWatcher
                public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                    Panel.this.render();
                }

                @Override // android.text.TextWatcher
                public void afterTextChanged(Editable editable) {
                }
            });
            linearLayout.addView(this.search, Ui.wrap(0, 8, 0, 0, this.a));
            this.detailBox = Ui.column(this.a);
            linearLayout.addView(this.detailBox);
            this.listBox = Ui.column(this.a);
            linearLayout.addView(this.listBox, Ui.wrap(0, 8, 0, 0, this.a));
            this.output = Ui.text(this.a, "", 12.0f, Ui.TEXT);
            this.output.setTypeface(Typeface.MONOSPACE);
            this.output.setTextIsSelectable(true);
            this.output.setBackgroundColor(Ui.SURFACE);
            this.output.setPadding(iDp, Ui.dp(this.a, 10.0f), iDp, Ui.dp(this.a, 10.0f));
            linearLayout.addView(this.output, Ui.wrap(0, 10, 0, 0, this.a));
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$build$0(View view) {
            this.binderMode = false;
            render();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$build$1(View view) {
            this.binderMode = true;
            render();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$build$2(View view) {
            load();
        }

        private void load() {
            this.statusLine.setText("Loading…");
            new Thread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    Panel.this.lambda$load$4();
                }
            }, "services-load").start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$load$4() {
            final ShellBridgeClient.Response responseServices = ShellBridgeClient.services(this.a);
            final ShellBridgeClient.Response responseServiceList = ShellBridgeClient.serviceList(this.a);
            this.a.runOnUiThread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    Panel.this.lambda$load$3(responseServices, responseServiceList);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$load$3(ShellBridgeClient.Response response, ShellBridgeClient.Response response2) {
            if (this.destroyed) {
                return;
            }
            this.statusLine.setText("");
            this.services = parseServices(response.ok ? response.text : "");
            this.binder = parseBinder(response2.ok ? response2.text : "");
            render();
        }

        private List<Svc> parseServices(String str) {
            ArrayList arrayList = new ArrayList();
            if (str == null) {
                return arrayList;
            }
            Svc svc = null;
            for (String str2 : str.split(StringUtils.LF)) {
                Matcher matcher = RECORD.matcher(str2);
                if (matcher.find()) {
                    svc = new Svc();
                    String strTrim = matcher.group(1).trim();
                    int iIndexOf = strTrim.indexOf(47);
                    if (iIndexOf > 0) {
                        svc.pkg = strTrim.substring(0, iIndexOf);
                        String strSubstring = strTrim.substring(iIndexOf + 1);
                        if (strSubstring.startsWith(".")) {
                            strSubstring = svc.pkg + strSubstring;
                        }
                        svc.cls = strSubstring;
                        arrayList.add(svc);
                    } else {
                        svc = null;
                    }
                } else if (svc != null) {
                    String strTrim2 = str2.trim();
                    if (strTrim2.startsWith("processName=")) {
                        svc.process = strTrim2.substring("processName=".length());
                    }
                    Matcher matcher2 = PROC.matcher(strTrim2);
                    if (matcher2.find()) {
                        try {
                            svc.pid = Integer.parseInt(matcher2.group(1));
                        } catch (Exception e) {
                        }
                    }
                }
            }
            return arrayList;
        }

        private List<String> parseBinder(String str) {
            ArrayList arrayList = new ArrayList();
            if (str == null) {
                return arrayList;
            }
            for (String str2 : str.split(StringUtils.LF)) {
                String strTrim = str2.trim();
                int iIndexOf = strTrim.indexOf(9);
                int iIndexOf2 = strTrim.indexOf(58);
                if (iIndexOf > 0 && iIndexOf2 > iIndexOf) {
                    arrayList.add(strTrim.substring(iIndexOf + 1, iIndexOf2).trim());
                }
            }
            return arrayList;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void render() {
            this.detailBox.removeAllViews();
            this.listBox.removeAllViews();
            String lowerCase = this.search.getText().toString().trim().toLowerCase();
            if (!this.binderMode) {
                int i = 0;
                for (final Svc svc : this.services) {
                    String str = shortName(svc.cls) + " · " + svc.pkg + (svc.pid > 0 ? " · pid " + svc.pid : "");
                    if (lowerCase.isEmpty() || str.toLowerCase().contains(lowerCase)) {
                        if (i >= 30) {
                            break;
                        }
                        LinearLayout linearLayoutRow = Ui.row(this.a);
                        Button buttonSmallButton = Ui.smallButton(this.a, str);
                        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda12
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                Panel.this.lambda$render$5(svc, view);
                            }
                        });
                        linearLayoutRow.addView(buttonSmallButton, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        final Switch r8 = new Switch(this.a);
                        r8.setChecked(!"disabled".equals(enabledState(svc)));
                        r8.setContentDescription(shortName(svc.cls) + " enabled");
                        if (svc.pkg.equals(this.a.getPackageName())) {
                            r8.setEnabled(false);
                        } else {
                            r8.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda13
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                                    Panel.this.lambda$render$6(svc, r8, compoundButton, z);
                                }
                            });
                        }
                        linearLayoutRow.addView(r8);
                        this.listBox.addView(linearLayoutRow, Ui.wrap(0, 2, 0, 0, this.a));
                        i++;
                    }
                }
                if (i == 0) {
                    this.listBox.addView(Ui.body(this.a, this.services.isEmpty() ? "No running services read — is the bridge up?" : "No match — refine the search."));
                    return;
                }
                return;
            }
            this.listBox.addView(Ui.body(this.a, "Binder services live inside system processes; tap to explore with dumpsys. They cannot be disabled individually."));
            int i2 = 0;
            for (final String str2 : this.binder) {
                if (lowerCase.isEmpty() || str2.toLowerCase().contains(lowerCase)) {
                    if (i2 >= 30) {
                        break;
                    }
                    Button buttonSmallButton2 = Ui.smallButton(this.a, str2);
                    buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda14
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            Panel.this.lambda$render$7(str2, view);
                        }
                    });
                    this.listBox.addView(buttonSmallButton2, Ui.wrap(0, 2, 0, 0, this.a));
                    i2++;
                }
            }
            if (i2 == 0) {
                this.listBox.addView(Ui.body(this.a, this.binder.isEmpty() ? "No binder services read — is the bridge up?" : "No match — refine the search."));
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$render$5(Svc svc, View view) {
            showDetail(svc);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$render$6(Svc svc, Switch r3, CompoundButton compoundButton, boolean z) {
            if (Boolean.TRUE.equals(compoundButton.getTag())) {
                return;
            }
            setEnabled(svc, z, r3);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$render$7(String str, View view) {
            runShell("dumpsys " + str);
        }

        private String shortName(String str) {
            int iLastIndexOf = str.lastIndexOf(46);
            return iLastIndexOf >= 0 ? str.substring(iLastIndexOf + 1) : str;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public String enabledState(Svc svc) {
            try {
                switch (this.a.getPackageManager().getComponentEnabledSetting(new ComponentName(svc.pkg, svc.cls))) {
                    case 1:
                        return "enabled";
                    case 2:
                    case 3:
                    case 4:
                        return "disabled";
                    default:
                        return "default (enabled)";
                }
            } catch (Exception e) {
                return "unknown";
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void showDetail(final Svc svc) {
            String str;
            this.detailBox.removeAllViews();
            this.detailBox.addView(Ui.sectionLabel(this.a, shortName(svc.cls)));
            LinearLayout linearLayout = this.detailBox;
            Activity activity = this.a;
            String str2 = svc.pkg;
            String str3 = svc.cls;
            String str4 = svc.process.isEmpty() ? "—" : svc.process;
            if (svc.pid > 0) {
                str = " (pid " + svc.pid + ")";
            } else {
                str = "";
            }
            linearLayout.addView(Ui.body(activity, str2 + SharePayload.PAGE_PATH + str3 + "\nProcess: " + str4 + str + "\nState: " + enabledState(svc)));
            LinearLayout linearLayoutRow = Ui.row(this.a);
            Button buttonSmallButton = Ui.smallButton(this.a, "Disable service");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda7
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$showDetail$8(svc, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
            Button buttonSmallButton2 = Ui.smallButton(this.a, "Enable service");
            buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda8
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$showDetail$9(svc, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton2);
            this.detailBox.addView(linearLayoutRow, Ui.wrap(0, 6, 0, 0, this.a));
            LinearLayout linearLayoutRow2 = Ui.row(this.a);
            Button buttonSmallButton3 = Ui.smallButton(this.a, "Stop now");
            buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda9
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$showDetail$10(svc, view);
                }
            });
            linearLayoutRow2.addView(buttonSmallButton3);
            Button buttonSmallButton4 = Ui.smallButton(this.a, "Process detail");
            buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda10
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$showDetail$11(svc, view);
                }
            });
            linearLayoutRow2.addView(buttonSmallButton4);
            Button buttonSmallButton5 = Ui.smallButton(this.a, "Back");
            buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda11
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$showDetail$12(view);
                }
            });
            linearLayoutRow2.addView(buttonSmallButton5);
            this.detailBox.addView(linearLayoutRow2, Ui.wrap(0, 4, 0, 0, this.a));
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$showDetail$8(Svc svc, View view) {
            setEnabled(svc, false, null);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$showDetail$9(Svc svc, View view) {
            setEnabled(svc, true, null);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$showDetail$10(Svc svc, View view) {
            runShell("am stopservice -n " + svc.pkg + SharePayload.PAGE_PATH + svc.cls);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$showDetail$11(Svc svc, View view) {
            processDetail(svc);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$showDetail$12(View view) {
            this.detailBox.removeAllViews();
        }

        private void setEnabled(Svc svc, boolean z, Switch r7) {
            if (r7 != null) {
                r7.setEnabled(false);
            }
            String str = "pm " + (z ? "enable" : "disable") + " --user 0 " + svc.pkg + SharePayload.PAGE_PATH + svc.cls;
            this.statusLine.setText("Running…");
            AdbStarter.runShellCommand(this.a, str, new AnonymousClass2(str, r7, svc));
        }

        /* JADX INFO: renamed from: app.control.launcher.ServicesActivity$Panel$2, reason: invalid class name */
        class AnonymousClass2 implements AdbStarter.ShellCallback {
            final /* synthetic */ String val$cmd;
            final /* synthetic */ Svc val$s;
            final /* synthetic */ Switch val$sw;

            AnonymousClass2(String str, Switch r3, Svc svc) {
                this.val$cmd = str;
                this.val$sw = r3;
                this.val$s = svc;
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onStatus$0(String str) {
                if (Panel.this.destroyed) {
                    return;
                }
                Panel.this.statusLine.setText(str);
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onStatus(final String str) {
                Panel.this.a.runOnUiThread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$2$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass2.this.lambda$onStatus$0(str);
                    }
                });
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onDone(final boolean z, final String str, final String str2) {
                Activity activity = Panel.this.a;
                final String str3 = this.val$cmd;
                final Switch r7 = this.val$sw;
                final Svc svc = this.val$s;
                activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$2$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass2.this.lambda$onDone$1(str, z, str3, str2, r7, svc);
                    }
                });
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onDone$1(String str, boolean z, String str2, String str3, Switch r10, Svc svc) {
                if (Panel.this.destroyed) {
                    return;
                }
                String str4 = "";
                Panel.this.statusLine.setText("");
                String strTrim = str == null ? "" : str.trim();
                boolean z2 = z && strTrim.toLowerCase().contains("new state");
                TextView textView = Panel.this.output;
                if (z) {
                    if (strTrim.isEmpty()) {
                        strTrim = "(no output)";
                    }
                } else {
                    strTrim = "✗ " + str3;
                }
                if (z && !z2) {
                    str4 = "\n(pm did not confirm a new state — treat as not changed)";
                }
                textView.setText("$ " + str2 + StringUtils.LF + strTrim + str4);
                if (r10 != null) {
                    r10.setTag(Boolean.TRUE);
                    r10.setChecked(!"disabled".equals(Panel.this.enabledState(svc)));
                    r10.setTag(null);
                    r10.setEnabled(true);
                    return;
                }
                Panel.this.showDetail(svc);
            }
        }

        private void processDetail(final Svc svc) {
            new Thread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    Panel.this.lambda$processDetail$14(svc);
                }
            }, "svc-process").start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$processDetail$14(final Svc svc) {
            final ShellBridgeClient.Response responseProcesses = ShellBridgeClient.processes(this.a);
            this.a.runOnUiThread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    Panel.this.lambda$processDetail$13(responseProcesses, svc);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$processDetail$13(ShellBridgeClient.Response response, Svc svc) {
            String str;
            if (this.destroyed) {
                return;
            }
            if (!response.ok || response.text == null) {
                this.output.setText("Bridge not answering.");
                return;
            }
            HashSet<String> hashSet = new HashSet<>();
            Iterator<ApplicationInfo> it = this.a.getPackageManager().getInstalledApplications(0).iterator();
            while (it.hasNext()) {
                hashSet.add(it.next().packageName);
            }
            for (ProcessRules.Row row : ProcessRules.parse(response.text, hashSet)) {
                if (row.pid == svc.pid) {
                    TextView textView = this.output;
                    String str2 = row.name;
                    int i = row.pid;
                    String str3 = row.user;
                    if (row.cpuPercent >= 0.0d) {
                        str = String.format(Locale.US, "\nCPU %.1f%%", Double.valueOf(row.cpuPercent));
                    } else {
                        str = "";
                    }
                    textView.setText("Process " + str2 + "\npid " + i + " · user " + str3 + str + (row.memPercent >= 0.0d ? String.format(Locale.US, "\nMEM %.1f%%", Double.valueOf(row.memPercent)) : "") + "\nState: " + row.state + "\nPackage: " + svc.pkg);
                    return;
                }
            }
            this.output.setText("Process pid " + svc.pid + " not in the top snapshot (it may have exited).");
        }

        private void runShell(String str) {
            this.statusLine.setText("Running…");
            this.output.setText("$ " + str);
            AdbStarter.runShellCommand(this.a, str, new AnonymousClass3(str));
        }

        /* JADX INFO: renamed from: app.control.launcher.ServicesActivity$Panel$3, reason: invalid class name */
        class AnonymousClass3 implements AdbStarter.ShellCallback {
            final /* synthetic */ String val$command;

            AnonymousClass3(String str) {
                this.val$command = str;
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onStatus$0(String str) {
                if (Panel.this.destroyed) {
                    return;
                }
                Panel.this.statusLine.setText(str);
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onStatus(final String str) {
                Panel.this.a.runOnUiThread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$3$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass3.this.lambda$onStatus$0(str);
                    }
                });
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onDone(final boolean z, final String str, final String str2) {
                Activity activity = Panel.this.a;
                final String str3 = this.val$command;
                activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.ServicesActivity$Panel$3$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass3.this.lambda$onDone$1(z, str, str2, str3);
                    }
                });
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onDone$1(boolean z, String str, String str2, String str3) {
                if (Panel.this.destroyed) {
                    return;
                }
                String strTrim = "";
                Panel.this.statusLine.setText("");
                if (!z) {
                    strTrim = "✗ " + str2;
                } else if (str != null) {
                    strTrim = str.trim();
                }
                if (strTrim.length() > 6000) {
                    strTrim = strTrim.substring(0, CardDetails.MAX_AVATAR_BYTES) + "\n…(trimmed)";
                }
                TextView textView = Panel.this.output;
                if (strTrim.isEmpty()) {
                    strTrim = "(no output)";
                }
                textView.setText("$ " + str3 + StringUtils.LF + strTrim);
            }
        }
    }
}
