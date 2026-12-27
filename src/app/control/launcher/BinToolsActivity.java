/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;

public class BinToolsActivity extends ThemedActivity {
    private static final String[][] CURATED = {new String[]{"am", "Activity Manager — launch & control activities"}, new String[]{"wm", "Window Manager — size, density, rotation"}, new String[]{"pm", "Package Manager — packages & permissions"}, new String[]{"cmd", "System commands (wifi, appops, …)"}, new String[]{"dumpsys", "System state dumps"}, new String[]{"settings", "System settings get/put"}, new String[]{"service", "Binder services"}, new String[]{"top", "Processes by CPU"}, new String[]{"logcat", "Device log"}, new String[]{"input", "Send taps, keys, text"}, new String[]{"svc", "Radio switches (wifi/data/bluetooth)"}};
    private LinearLayout allList;
    private List<String> allTools = new ArrayList();
    private boolean destroyed;
    private TextView output;
    private EditText search;
    private TextView statusLine;

    /* JADX INFO: Access modifiers changed from: private */
    interface Done {
        void accept(boolean z, String str, String str2);
    }

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) BinToolsActivity.class));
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
        linearLayoutColumn.addView(Ui.screenTitle(this, "/bin tools"));
        this.statusLine = Ui.text(this, "", 13.0f, Ui.DIM);
        linearLayoutColumn.addView(this.statusLine, Ui.wrap(0, 6, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Common tools"));
        for (final String[] strArr : CURATED) {
            Button buttonSmallButton = Ui.smallButton(this, strArr[0] + " — " + strArr[1]);
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BinToolsActivity$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    BinToolsActivity.this.lambda$onCreate$0(strArr, view);
                }
            });
            linearLayoutColumn.addView(buttonSmallButton, Ui.wrap(0, 4, 0, 0, this));
        }
        linearLayoutColumn.addView(Ui.sectionLabel(this, "All /bin apps"));
        this.search = Ui.input(this, "Search /bin…");
        this.search.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.BinToolsActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                BinToolsActivity.this.renderAll();
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        linearLayoutColumn.addView(this.search, Ui.wrap(0, 4, 0, 0, this));
        this.allList = Ui.column(this);
        linearLayoutColumn.addView(this.allList);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Output"));
        this.output = Ui.text(this, "Pick a tool above.", 12.0f, Ui.TEXT);
        this.output.setTypeface(Typeface.MONOSPACE);
        this.output.setTextIsSelectable(true);
        this.output.setBackgroundColor(Ui.SURFACE);
        this.output.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        linearLayoutColumn.addView(this.output, Ui.wrap(0, 4, 0, 0, this));
        loadAll();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(String[] strArr, View view) {
        openTool(strArr[0]);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        super.onDestroy();
    }

    private void loadAll() {
        runShell("ls /system/bin", new Done() { // from class: app.control.launcher.BinToolsActivity$$ExternalSyntheticLambda2
            @Override // app.control.launcher.BinToolsActivity.Done
            public final void accept(boolean z, String str, String str2) {
                BinToolsActivity.this.lambda$loadAll$1(z, str, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadAll$1(boolean z, String str, String str2) {
        if (z) {
            this.allTools.clear();
            for (String str3 : str.split("\\n")) {
                String strTrim = str3.trim();
                if (!strTrim.isEmpty()) {
                    this.allTools.add(strTrim);
                }
            }
            renderAll();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderAll() {
        if (this.allList == null) {
            return;
        }
        this.allList.removeAllViews();
        String lowerCase = this.search == null ? "" : this.search.getText().toString().trim().toLowerCase();
        int i = 0;
        for (final String str : this.allTools) {
            if (lowerCase.isEmpty() || str.toLowerCase().contains(lowerCase)) {
                if (i >= 24) {
                    break;
                }
                Button buttonSmallButton = Ui.smallButton(this, str);
                buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BinToolsActivity$$ExternalSyntheticLambda0
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        BinToolsActivity.this.lambda$renderAll$2(str, view);
                    }
                });
                this.allList.addView(buttonSmallButton, Ui.wrap(0, 2, 0, 0, this));
                i++;
            }
        }
        if (i == 0) {
            this.allList.addView(Ui.body(this, this.allTools.isEmpty() ? "Loading /bin…" : "No match — refine the search."));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAll$2(String str, View view) {
        openTool(str);
    }

    private void openTool(final String str) {
        if (str.equals("am")) {
            startActivity(new Intent(this, (Class<?>) AmActivity.class));
        } else if (str.equals("wm")) {
            startActivity(new Intent(this, (Class<?>) WmActivity.class));
        } else {
            final EditText editTextInput = Ui.input(this, "Arguments for " + str + " (optional)");
            Ui.dialogBuilder(this).setTitle(str).setMessage("Runs as the shell user over ADB.").setView(editTextInput).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setNeutralButton("Help", new DialogInterface.OnClickListener() { // from class: app.control.launcher.BinToolsActivity$$ExternalSyntheticLambda4
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    BinToolsActivity.this.lambda$openTool$3(str, dialogInterface, i);
                }
            }).setPositiveButton("Run", new DialogInterface.OnClickListener() { // from class: app.control.launcher.BinToolsActivity$$ExternalSyntheticLambda5
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    BinToolsActivity.this.lambda$openTool$4(editTextInput, str, dialogInterface, i);
                }
            }).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openTool$3(String str, DialogInterface dialogInterface, int i) {
        runShell(str + " --help", new BinToolsActivity$$ExternalSyntheticLambda3(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openTool$4(EditText editText, String str, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        runShell(str + (strTrim.isEmpty() ? "" : StringUtils.SPACE + strTrim), new BinToolsActivity$$ExternalSyntheticLambda3(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void show(boolean z, String str, String str2) {
        if (!z) {
            str = "✗ " + str2;
        }
        if (str.length() > 6000) {
            str = str.substring(0, CardDetails.MAX_AVATAR_BYTES) + "\n…(trimmed)";
        }
        TextView textView = this.output;
        if (str.isEmpty()) {
            str = "(no output)";
        }
        textView.setText(str);
    }

    /* JADX INFO: renamed from: app.control.launcher.BinToolsActivity$2, reason: invalid class name */
    class AnonymousClass2 implements AdbStarter.ShellCallback {
        final /* synthetic */ Done val$done;

        AnonymousClass2(Done done) {
            this.val$done = done;
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            BinToolsActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.BinToolsActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (!BinToolsActivity.this.destroyed) {
                BinToolsActivity.this.statusLine.setText(str);
            }
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, final String str, final String str2) {
            BinToolsActivity binToolsActivity = BinToolsActivity.this;
            final Done done = this.val$done;
            binToolsActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.BinToolsActivity$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onDone$1(done, z, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(Done done, boolean z, String str, String str2) {
            if (BinToolsActivity.this.destroyed) {
                return;
            }
            BinToolsActivity.this.statusLine.setText("");
            String strTrim = str == null ? "" : str.trim();
            if (str2 == null) {
                str2 = "";
            }
            done.accept(z, strTrim, str2);
        }
    }

    private void runShell(String str, Done done) {
        this.statusLine.setText("Running…");
        AdbStarter.runShellCommand(this, str, new AnonymousClass2(done));
    }
}
