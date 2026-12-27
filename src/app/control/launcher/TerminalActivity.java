/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;

public class TerminalActivity extends ThemedActivity {
    private static final int BOTTOM_SLOP_DP = 8;
    private static final int MAX_HISTORY = 20;
    private static final String STATE_TRANSCRIPT = "control:transcript";
    private static final int TRANSCRIPT_CAP = 120000;
    private static final int TRANSCRIPT_KEEP = 100000;
    private Button clearButton;
    private EditText input;
    private TextView pairedLine;
    private Button runButton;
    private AdbStarter.ShellSession session;
    private TextView statusLine;
    private ScrollView transcriptScroll;
    private TextView transcriptView;
    private final StringBuilder transcript = new StringBuilder();
    private String token = "";
    private boolean running = false;
    private boolean destroyed = false;
    private boolean pinnedToBottom = true;
    private int bottomSlopPx = 0;
    private final List<String> history = new ArrayList();
    private int histPos = -1;
    private boolean navigatingHistory = false;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.token = ShellBridgeClient.token(this);
        loadHistory();
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Terminal"));
        linearLayoutColumn.addView(Ui.body(this, "Commands here run over the ADB shell channel — the same channel a computer's adb shell uses — as Android's shell user, not as Control. Each command runs on its own connection; there is no persistent shell, so things like cd do not carry over to the next command, and no exit status is reported. Wireless debugging must be on, and Control's key must be paired (Deep view → Enter pairing code). Every command is written to the audit log."));
        this.pairedLine = Ui.text(this, "", 13.0f, Ui.ACCENT);
        Ui.mono(this.pairedLine);
        linearLayoutColumn.addView(this.pairedLine, Ui.wrap(0, 8, 0, 0, this));
        this.transcriptScroll = new ScrollView(this);
        this.transcriptScroll.setBackgroundColor(Ui.SURFACE);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        layoutParams.setMargins(0, Ui.dp(this, 10.0f), 0, 0);
        this.transcriptScroll.setLayoutParams(layoutParams);
        this.transcriptView = Ui.text(this, "", 13.0f, Ui.TEXT);
        this.transcriptView.setTypeface(Typeface.MONOSPACE);
        this.transcriptView.setTextIsSelectable(true);
        this.transcriptView.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        this.transcriptScroll.addView(this.transcriptView);
        this.bottomSlopPx = Ui.dp(this, 8.0f);
        this.transcriptScroll.setOnScrollChangeListener(new View.OnScrollChangeListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnScrollChangeListener
            public final void onScrollChange(View view, int i, int i2, int i3, int i4) {
                TerminalActivity.this.lambda$onCreate$0(view, i, i2, i3, i4);
            }
        });
        View.OnLayoutChangeListener onLayoutChangeListener = new View.OnLayoutChangeListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnLayoutChangeListener
            public final void onLayoutChange(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
                TerminalActivity.this.lambda$onCreate$2(view, i, i2, i3, i4, i5, i6, i7, i8);
            }
        };
        this.transcriptScroll.addOnLayoutChangeListener(onLayoutChangeListener);
        this.transcriptView.addOnLayoutChangeListener(onLayoutChangeListener);
        linearLayoutColumn.addView(this.transcriptScroll);
        this.statusLine = Ui.text(this, "", 13.0f, Ui.DIM);
        Ui.mono(this.statusLine);
        linearLayoutColumn.addView(this.statusLine, Ui.wrap(0, 8, 0, 0, this));
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, "$", 16.0f, Ui.ACCENT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setPadding(0, 0, Ui.dp(this, 8.0f), 0);
        linearLayoutRow.addView(textViewText);
        this.input = Ui.input(this, "shell command");
        this.input.setTypeface(Typeface.MONOSPACE);
        this.input.setImeOptions(2);
        this.input.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.input.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda4
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return TerminalActivity.this.lambda$onCreate$3(textView, i, keyEvent);
            }
        });
        this.input.setOnKeyListener(new View.OnKeyListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnKeyListener
            public final boolean onKey(View view, int i, KeyEvent keyEvent) {
                return TerminalActivity.this.lambda$onCreate$4(view, i, keyEvent);
            }
        });
        this.input.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.TerminalActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                if (!TerminalActivity.this.navigatingHistory) {
                    TerminalActivity.this.histPos = -1;
                }
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        linearLayoutRow.addView(this.input);
        this.runButton = Ui.button(this, "Run", true);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.setMargins(Ui.dp(this, 8.0f), 0, 0, 0);
        this.runButton.setLayoutParams(layoutParams2);
        this.runButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TerminalActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutRow.addView(this.runButton);
        linearLayoutColumn.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 0, this));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Button buttonSmallButton = Ui.smallButton(this, "Recents");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TerminalActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "Pairing help");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TerminalActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton2);
        this.clearButton = Ui.smallButton(this, "Clear");
        this.clearButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TerminalActivity.this.lambda$onCreate$8(view);
            }
        });
        linearLayoutRow2.addView(this.clearButton);
        linearLayoutColumn.addView(linearLayoutRow2);
        String string = bundle == null ? null : bundle.getString(STATE_TRANSCRIPT);
        if (string != null && !string.isEmpty()) {
            this.transcript.append(string);
            renderTranscript();
        } else {
            appendLine("Control terminal — commands run as the shell user over ADB.");
            appendLine("Type a command above.");
        }
        refreshPairedLine();
        this.statusLine.setText("Connecting once…");
        AdbStarter.openSession(this, new AnonymousClass2());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view, int i, int i2, int i3, int i4) {
        this.pinnedToBottom = TranscriptScroll.atBottom(i2, this.transcriptView.getHeight(), this.transcriptScroll.getHeight(), this.bottomSlopPx);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
        if ((i != i5 || i2 != i6 || i3 != i7 || i4 != i8) && this.pinnedToBottom) {
            this.transcriptScroll.post(new Runnable() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda10
                @Override // java.lang.Runnable
                public final void run() {
                    TerminalActivity.this.lambda$onCreate$1();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        this.transcriptScroll.fullScroll(130);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$3(TextView textView, int i, KeyEvent keyEvent) {
        if (i == 2 || (keyEvent != null && keyEvent.getKeyCode() == 66 && keyEvent.getAction() == 0)) {
            runTyped();
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$4(View view, int i, KeyEvent keyEvent) {
        if (keyEvent.getAction() != 0) {
            return false;
        }
        if (i == 19) {
            stepHistory(1);
            return true;
        }
        if (i != 20) {
            return false;
        }
        stepHistory(-1);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        runTyped();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        showRecents();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        showPairingHelp();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        this.transcript.setLength(0);
        renderTranscript();
        appendLine("Control terminal — commands run as the shell user over ADB.");
    }

    /* JADX INFO: renamed from: app.control.launcher.TerminalActivity$2, reason: invalid class name */
    class AnonymousClass2 implements AdbStarter.SessionCallback {
        AnonymousClass2() {
        }

        @Override // app.control.launcher.AdbStarter.SessionCallback
        public void onReady(final AdbStarter.ShellSession shellSession) {
            TerminalActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.TerminalActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onReady$0(shellSession);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReady$0(AdbStarter.ShellSession shellSession) {
            if (TerminalActivity.this.destroyed) {
                shellSession.close();
                return;
            }
            TerminalActivity.this.session = shellSession;
            TerminalActivity.this.statusLine.setText("");
            TerminalActivity.this.appendLine("Connected — commands run in this session.");
        }

        @Override // app.control.launcher.AdbStarter.SessionCallback
        public void onFailed(final String str) {
            TerminalActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.TerminalActivity$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onFailed$1(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFailed$1(String str) {
            if (TerminalActivity.this.destroyed) {
                return;
            }
            TerminalActivity.this.statusLine.setText("");
            TerminalActivity.this.appendLine(str);
        }
    }

    @Override // android.app.Activity
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putString(STATE_TRANSCRIPT, TranscriptScroll.trim(this.transcript.toString(), 120000, 100000));
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        refreshPairedLine();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        if (this.session != null) {
            this.session.close();
        }
        super.onDestroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshPairedLine() {
        String str;
        boolean z = Prefs.get(this).getBoolean(Prefs.KEY_ADB_PAIRED, false);
        TextView textView = this.pairedLine;
        if (z) {
            str = "ADB key: paired — commands can run while Wireless debugging is on.";
        } else {
            str = "ADB key: not paired yet — pair once from Deep view (Enter pairing code).";
        }
        textView.setText(str);
    }

    private void runTyped() {
        if (this.running) {
            return;
        }
        String strTrim = this.input.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        this.input.setText("");
        this.histPos = -1;
        recordHistory(strTrim);
        appendLine(AdbShell.echoLine(strTrim, this.token));
        setRunning(true, "Running…");
        AnonymousClass3 anonymousClass3 = new AnonymousClass3();
        if (this.session != null) {
            this.session.exec(strTrim, anonymousClass3);
        } else {
            AdbStarter.runShellCommand(this, strTrim, anonymousClass3);
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.TerminalActivity$3, reason: invalid class name */
    class AnonymousClass3 implements AdbStarter.ShellCallback {
        AnonymousClass3() {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            TerminalActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.TerminalActivity$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (!TerminalActivity.this.destroyed) {
                TerminalActivity.this.statusLine.setText(str);
            }
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, final String str, final String str2) {
            TerminalActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.TerminalActivity$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onDone$1(z, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(boolean z, String str, String str2) {
            if (TerminalActivity.this.destroyed) {
                return;
            }
            if (z) {
                if (str == null) {
                    str = "";
                }
                TerminalActivity.this.appendLine(str.isEmpty() ? "(no output)" : TerminalActivity.trimTrailingBlank(str));
            } else {
                TerminalActivity.this.appendLine("✗ " + str2);
            }
            TerminalActivity.this.setRunning(false, "");
            TerminalActivity.this.refreshPairedLine();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setRunning(boolean z, String str) {
        this.running = z;
        this.statusLine.setText(str);
        this.runButton.setEnabled(!z);
        this.clearButton.setEnabled(!z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void appendLine(String str) {
        if (this.transcript.length() > 0) {
            this.transcript.append('\n');
        }
        this.transcript.append(str);
        if (this.transcript.length() > 120000) {
            String strTrim = TranscriptScroll.trim(this.transcript.toString(), 120000, 100000);
            this.transcript.setLength(0);
            this.transcript.append(strTrim);
        }
        renderTranscript();
    }

    private void renderTranscript() {
        final boolean z = this.pinnedToBottom;
        final int scrollY = this.transcriptScroll.getScrollY();
        this.transcriptView.setText(this.transcript.toString());
        this.transcriptScroll.post(new Runnable() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                TerminalActivity.this.lambda$renderTranscript$9(z, scrollY);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderTranscript$9(boolean z, int i) {
        if (z) {
            this.transcriptScroll.fullScroll(130);
        } else {
            this.transcriptScroll.scrollTo(0, i);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String trimTrailingBlank(String str) {
        int length = str.length();
        while (length > 0) {
            int i = length - 1;
            if (str.charAt(i) != '\n' && str.charAt(i) != '\r') {
                break;
            }
            length--;
        }
        return str.substring(0, length);
    }

    private void stepHistory(int i) {
        if (this.history.isEmpty()) {
            return;
        }
        int size = this.histPos + i;
        if (size < -1) {
            size = -1;
        }
        if (size >= this.history.size()) {
            size = this.history.size() - 1;
        }
        this.histPos = size;
        this.navigatingHistory = true;
        this.input.setText(this.histPos < 0 ? "" : this.history.get(this.histPos));
        this.input.setSelection(this.input.getText().length());
        this.navigatingHistory = false;
    }

    private void showRecents() {
        if (this.history.isEmpty()) {
            Ui.dialogBuilder(this).setTitle("Recent commands").setMessage("No commands yet this install. Commands you run appear here, most recent first.").setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
        } else {
            Ui.dialogBuilder(this).setTitle("Recent commands").setItems((String[]) this.history.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda1
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    TerminalActivity.this.lambda$showRecents$10(dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showRecents$10(DialogInterface dialogInterface, int i) {
        this.input.setText(this.history.get(i));
        this.input.setSelection(this.input.getText().length());
        this.input.requestFocus();
    }

    private void recordHistory(String str) {
        if (AdbShell.shouldRecord(str, this.token)) {
            this.history.remove(str);
            this.history.add(0, str);
            while (this.history.size() > 20) {
                this.history.remove(this.history.size() - 1);
            }
            saveHistory();
        }
    }

    private void loadHistory() {
        this.history.clear();
        try {
            String string = Prefs.get(this).getString(Prefs.KEY_TERMINAL_HISTORY, "");
            if (string == null) {
                string = "";
            }
            JSONArray jSONArray = new JSONArray(string);
            for (int i = 0; i < jSONArray.length() && this.history.size() < 20; i++) {
                String strOptString = jSONArray.optString(i, "");
                if (!strOptString.isEmpty() && AdbShell.shouldRecord(strOptString, this.token)) {
                    this.history.add(strOptString);
                }
            }
        } catch (Exception e) {
        }
    }

    private void saveHistory() {
        try {
            JSONArray jSONArray = new JSONArray();
            Iterator<String> it = this.history.iterator();
            while (it.hasNext()) {
                jSONArray.put(it.next());
            }
            Prefs.get(this).edit().putString(Prefs.KEY_TERMINAL_HISTORY, jSONArray.toString()).apply();
        } catch (Exception e) {
        }
    }

    private void showPairingHelp() {
        Ui.dialogBuilder(this).setTitle("Pairing Control's key").setMessage("Commands need Control's ADB key paired with this phone — the same one-time setup as the no-computer bridge start:\n\n1. Developer options → Wireless debugging → turn it ON.\n2. Tap “Pair device with pairing code” there and leave the dialog open.\n3. In Deep view, tap “Enter pairing code” and type the 6 digits.\n\nAfter that, each reboot is just step 1 — no code, no computer.").setPositiveButton("Open Deep view", new DialogInterface.OnClickListener() { // from class: app.control.launcher.TerminalActivity$$ExternalSyntheticLambda11
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                TerminalActivity.this.lambda$showPairingHelp$11(dialogInterface, i);
            }
        }).setNegativeButton("Stay here", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showPairingHelp$11(DialogInterface dialogInterface, int i) {
        finish();
    }
}
