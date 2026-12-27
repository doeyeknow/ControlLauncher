/* M1 provenance: exact-patch-java. Verbatim from patches/src/InjectBridgeActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Inject-receiver screen (3.216): stage the command receiver
 * into this app's debuggable repack and send it commands once
 * the modified copy is installed. Commands run inside the
 * target app, so call/get_field/set_field/start_activity reach
 * non-exported and private code by reflection.
 */
public final class InjectBridgeActivity extends Activity {

    private String pkg;
    private EditText targetPkg;
    private EditText className;
    private EditText methodName;
    private EditText instance;
    private EditText args;
    private TextView status;
    private TextView result;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        pkg = getIntent().getStringExtra("control.resedit_pkg");
        String label = getIntent().getStringExtra("control.resedit_label");
        if (pkg == null) pkg = "";

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Inject receiver — " + (label == null ? pkg : label));
        title.setTextSize(20);
        root.addView(title);

        TextView explain = new TextView(this);
        explain.setText("Adds " + InjectedBridge.RECEIVER_CLASS
                + " to the debuggable repack (next classesN.dex + "
                + "manifest receiver, exported but gated by a "
                + "per-package token whose hash only is in the APK). "
                + "On by default for debuggable conversions. After "
                + "installing the modified copy, commands below run "
                + "inside that app and can call non-exported/private "
                + "functions by reflection. Exact (possibly "
                + "obfuscated) class/method names required; hidden-API "
                + "and signature checks inside the app still apply.");
        root.addView(explain);

        final CheckBox stage = new CheckBox(this);
        stage.setText("Inject receiver on repackage");
        stage.setChecked(!InjectedBridge.disabled(this, pkg));
        stage.setOnCheckedChangeListener((button, checked) -> {
            InjectedBridge.setStaged(this, pkg, checked);
            refreshStatus();
        });
        root.addView(stage);

        final CheckBox adsStage = new CheckBox(this);
        adsStage.setText("Bypass ads in repack (disable ad "
                + "components in manifest + hide ad views on "
                + "launch, ON by default, ad-bypass-fix-3.272)");
        adsStage.setChecked(
                InjectedBridge.adBypassStaged(this, pkg));
        adsStage.setOnCheckedChangeListener((button, checked) -> {
            InjectedBridge.setAdBypassStaged(this, pkg, checked);
            refreshStatus();
        });
        root.addView(adsStage);

        status = new TextView(this);
        root.addView(status);

        // 3.272 (Tim: ads would not disable): the debuggable
        // copy keeps the SAME package name, so it cannot
        // install over the original (different signer) --
        // uninstall the original first, or install the
        // .clone copy, which sits alongside it. Commands
        // sent to the original do nothing: it has no
        // receiver. Default the target to the clone when
        // one is installed.
        boolean cloneInstalled = isInstalled(pkg + ".clone");
        TextView installNote = new TextView(this);
        installNote.setText("Same package name: the debuggable "
                + "copy cannot install over the original "
                + "(different signer). Uninstall the original "
                + "first, or install the clone (" + pkg
                + ".clone), which installs alongside it. Ad "
                + "bypass is ON by default in the copy -- no "
                + "Bypass ads tap needed. Original installed: "
                + isInstalled(pkg) + ", clone installed: "
                + cloneInstalled + ".");
        root.addView(installNote);
        LinearLayout rowInstall = row(root);
        button(rowInstall, "Uninstall original", v -> {
            try {
                startActivity(new Intent(Intent.ACTION_DELETE,
                        android.net.Uri.parse("package:" + pkg)));
            } catch (Throwable t) {
                Toast.makeText(this, "Uninstall failed: " + t,
                        Toast.LENGTH_LONG).show();
            }
        });
        targetPkg = field(root, "Target package (installed modified copy; "
                + "clone is " + pkg + ".clone)",
                AdScan.targetPackage(pkg, cloneInstalled));
        String preClass = getIntent()
                .getStringExtra("control.inject_class");
        String preMethod = getIntent()
                .getStringExtra("control.inject_method");
        className = field(root, "Class (fully qualified)",
                preClass == null ? pkg + ".MainActivity" : preClass);
        methodName = field(root, "Method / field name",
                preMethod == null ? "" : preMethod);
        instance = field(root, "Instance: static | app | new | "
                + "field:Class#name",
                getIntent().getBooleanExtra(
                        "control.inject_static", true)
                        ? "static" : "app");
        args = field(root, "Args, one typed value per line "
                + "(s:text i:42 l:42 f:1.5 d:1.5 z:true n:)", "");

        LinearLayout row1 = row(root);
        button(row1, "Ping", v -> send("ping"));
        button(row1, "Methods", v -> send("methods"));
        button(row1, "Fields", v -> send("fields"));
        button(row1, "Activities", v -> send("activities"));
        LinearLayout row2 = row(root);
        button(row2, "Call", v -> send("call"));
        button(row2, "Get field", v -> send("get_field"));
        button(row2, "Set field", v -> send("set_field"));
        button(row2, "Start activity", v -> send("start_activity"));
        LinearLayout row3 = row(root);
        button(row3, "Start service", v -> send("start_service"));
        button(row3, "Rotate token", v -> {
            InjectedBridge.rotateToken(this, pkg);
            Toast.makeText(this, "Token rotated — repackage + reinstall "
                    + "the modified copy before sending commands",
                    Toast.LENGTH_LONG).show();
            refreshStatus();
        });

        // 3.277 (Tim: converted apps will not open;
        // fix all, reset debugged apps).
        LinearLayout rowReset = row(root);
        button(rowReset, "Reset all debugged apps", v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Reset all debugged apps?")
                    .setMessage("Every debuggable copy "
                            + "goes back to its original: "
                            + "clone pairs re-enable the "
                            + "original and disable the "
                            + "clone; swap-installed copies "
                            + "with a backup are "
                            + "uninstalled and the original "
                            + "backup reinstalled via the "
                            + "bridge (their data is "
                            + "lost). Anything without a "
                            + "backup or bridge is listed "
                            + "for manual restore.")
                    .setPositiveButton("Reset all",
                            (d, w) -> {
                                result.setText(
                                        "Resetting debugged "
                                        + "apps\u2026");
                                DebugBadgeFix
                                        .resetAllDebugged(
                                                this,
                                                text -> result
                                                        .setText(
                                                                text));
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        LinearLayout rowAds = row(root);
        button(rowAds, "Find ads", v -> send("ads_scan"));
        button(rowAds, "Bypass ads", v -> send("ads_bypass"));
        button(rowAds, "Ads off", v -> send("ads_off"));

        result = new TextView(this);
        result.setTextIsSelectable(true);
        root.addView(result);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
        refreshStatus();
    }

    private boolean isInstalled(String packageName) {
        try {
            getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void refreshStatus() {
        String last = InjectedBridge.lastResult(this, pkg);
        status.setText("Staged: " + InjectedBridge.staged(this, pkg)
                + " · disabled: " + InjectedBridge.disabled(this, pkg)
                + " · token: stored in Control only (hash in APK)"
                + (last.length() == 0 ? "" : "\nLast inject: " + last));
    }

    private EditText field(LinearLayout root, String hint, String value) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setText(value);
        root.addView(edit);
        return edit;
    }

    private LinearLayout row(LinearLayout root) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(row);
        return row;
    }

    private void button(LinearLayout row, String text,
                        View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(listener);
        row.addView(button);
    }

    private void send(String cmd) {
        String target = targetPkg.getText().toString().trim();
        if (target.length() == 0) target = pkg;
        Intent intent = new Intent(InjectedBridge.ACTION);
        intent.setComponent(new ComponentName(target,
                InjectedBridge.RECEIVER_CLASS));
        // Token is keyed by the original package the repack was made
        // from, so clones (pkg.clone) answer to the same token.
        intent.putExtra("token", InjectedBridge.token(this, pkg));
        intent.putExtra("cmd", cmd);
        intent.putExtra("class", className.getText().toString().trim());
        intent.putExtra("method", methodName.getText().toString().trim());
        intent.putExtra("field", methodName.getText().toString().trim());
        intent.putExtra("instance", instance.getText().toString().trim());
        String[] lines = args.getText().toString().split("\n");
        java.util.ArrayList<String> typed = new java.util.ArrayList<>();
        for (String line : lines)
            if (line.trim().length() > 0) typed.add(line.trim());
        intent.putExtra("args", typed.toArray(new String[0]));
        if (typed.size() > 0) intent.putExtra("value", typed.get(0));
        result.setText("Sending " + cmd + " to " + target + " …");
        final String sentCmd = cmd;
        sendOrderedBroadcast(intent, null, new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent received) {
                int code = getResultCode();
                String data = getResultData();
                if (code == 0 && data == null) {
                    result.setText(sentCmd + ": no result — receiver not "
                            + "installed/running in " + targetPkg.getText()
                            + ". The original app has no receiver and "
                            + "the same-package debuggable copy cannot "
                            + "install over it (different signer): "
                            + "uninstall the original first, or install "
                            + "the .clone copy and target that.");
                } else {
                    result.setText(sentCmd + " -> code " + code + "\n"
                            + (data == null ? "(no data)" : data));
                }
            }
        }, null, 0, null, null);
    }
}
