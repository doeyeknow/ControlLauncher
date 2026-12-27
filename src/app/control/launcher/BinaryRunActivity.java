/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import org.apache.commons.lang3.StringUtils;

public class BinaryRunActivity extends ThemedActivity {
    public static final String EXTRA_PATH = "control.run_path";
    private EditText args;
    private boolean destroyed;
    private File file;
    private TextView output;
    private Button runButton;
    private boolean running;
    private TextView status;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PATH);
        this.file = stringExtra != null ? new File(stringExtra) : null;
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        linearLayoutColumn.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f));
        linearLayoutColumn.addView(Ui.text(this, this.file == null ? "Run" : this.file.getName(), 22.0f, Ui.TEXT));
        linearLayoutColumn.addView(Ui.body(this, this.file == null ? "" : this.file.getAbsolutePath()));
        linearLayoutColumn.addView(Ui.body(this, "Runs as Android's shell user over the ADB channel, like the Terminal. Wireless debugging must be on and Control's key paired. Binaries are copied to /data/local/tmp first because shared storage is noexec."));
        this.args = Ui.input(this, "Arguments (optional)");
        this.args.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(this.args, Ui.wrap(0, 8, 0, 8, this));
        this.runButton = Ui.button(this, "Run", true);
        this.runButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BinaryRunActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BinaryRunActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(this.runButton, Ui.wrap(0, 0, 0, 8, this));
        this.status = Ui.body(this, "");
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 0, 0, 8, this));
        ScrollView scrollView = new ScrollView(this);
        this.output = Ui.text(this, "", 12.0f, Ui.TEXT);
        this.output.setTypeface(Typeface.MONOSPACE);
        this.output.setTextIsSelectable(true);
        this.output.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
        scrollView.addView(this.output);
        linearLayoutColumn.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        setContentView(linearLayoutColumn);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        run();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        super.onDestroy();
    }

    private void run() {
        if (this.file == null || this.running) {
            return;
        }
        this.running = true;
        this.runButton.setEnabled(false);
        this.status.setText("Running…");
        this.output.setText("");
        AdbStarter.runShellCommand(this, buildCommand(), new AnonymousClass1());
    }

    /* JADX INFO: renamed from: app.control.launcher.BinaryRunActivity$1, reason: invalid class name */
    class AnonymousClass1 implements AdbStarter.ShellCallback {
        AnonymousClass1() {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            BinaryRunActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.BinaryRunActivity$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (!BinaryRunActivity.this.destroyed) {
                BinaryRunActivity.this.status.setText(str);
            }
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, final String str, final String str2) {
            BinaryRunActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.BinaryRunActivity$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onDone$1(z, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(boolean z, String str, String str2) {
            if (BinaryRunActivity.this.destroyed) {
                return;
            }
            BinaryRunActivity.this.running = false;
            BinaryRunActivity.this.runButton.setEnabled(true);
            BinaryRunActivity.this.status.setText(z ? "Finished." : "Failed.");
            if (!z) {
                str = "✗ " + str2;
            } else if (str == null || str.isEmpty()) {
                str = "(no output)";
            }
            BinaryRunActivity.this.output.setText(str);
        }
    }

    private String buildCommand() {
        String strTrim = this.args.getText().toString().trim();
        String str = strTrim.isEmpty() ? "" : StringUtils.SPACE + strTrim;
        String strQuote = quote(this.file.getAbsolutePath());
        if (FileKinds.isScript(this.file)) {
            return "sh " + strQuote + str + "; echo \"[exit $?]\"";
        }
        String strQuote2 = quote("/data/local/tmp/control-run-" + sanitize(this.file.getName()));
        return "cp -- " + strQuote + StringUtils.SPACE + strQuote2 + " && chmod 700 " + strQuote2 + " && " + strQuote2 + str + "; echo \"[exit $?]\"";
    }

    private String sanitize(String str) {
        String strReplaceAll = str.replaceAll("[^A-Za-z0-9._-]", "_");
        return strReplaceAll.isEmpty() ? "binary" : strReplaceAll;
    }

    private String quote(String str) {
        return "'" + str.replace("'", "'\\''") + "'";
    }
}
