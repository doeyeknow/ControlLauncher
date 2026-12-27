/* M1 provenance: exact-patch-java. Verbatim from patches/src/ChangeTrackingActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Decompiler extras (new in 3.148): change tracking for the
 * debuggable copy, plus the full receivers list.
 *
 * Change tracking: "Snapshot now" records every file in the
 * target app's private data (path, size, mtime, SHA-256) through
 * run-as, which only answers for a debuggable installed copy.
 * Use the app, come back, "Snapshot + diff" journals what the
 * app added / modified / deleted since the baseline. The journal
 * lives in Control's private storage and records paths and
 * hashes only, never contents.
 *
 * Receivers: every declared broadcast receiver with its
 * effective exported state, enabled state and guard permission.
 * (Intent-filter actions live in the manifest; the decompiler's
 * Components view shows the filter count and the manifest XML
 * road shows the actions — PackageManager does not expose
 * another app's filter actions, and this screen does not guess.)
 *
 * Setting an activity exported already exists in the decompiler
 * (Activities -> tap -> Edit attributes -> exported, staged for
 * repackage); this screen says so instead of duplicating it.
 */
public class ChangeTrackingActivity extends Activity {

    public static final String EXTRA_PKG = "control.resedit_pkg";
    public static final String EXTRA_LABEL = "control.resedit_label";

    private String pkg;
    private String label;
    private TextView status;
    private TextView output;
    private Map<String, DebuggableChangeTracker.Entry> baseline;
    private long baselineAtMs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pkg = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_PKG);
        label = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_LABEL);
        if (label == null || label.isEmpty()) label = pkg;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(16, 22, 19));
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        TextView title = text("Change tracking · " + label, 20, true);
        root.addView(title);
        status = text("Snapshot the debuggable copy's private data, "
                + "use the app, then snapshot again to journal what "
                + "it changed. Needs the debuggable copy installed "
                + "(run-as refuses release apps).", 13, false);
        root.addView(status);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button snapshot = button("Snapshot now");
        snapshot.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                takeSnapshot(false);
            }
        });
        row.addView(snapshot);
        Button diff = button("Snapshot + diff");
        diff.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                takeSnapshot(true);
            }
        });
        row.addView(diff);
        Button journal = button("View journal");
        journal.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showJournal();
            }
        });
        row.addView(journal);
        root.addView(row);

        Button receivers = button("Broadcast receivers");
        receivers.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showReceivers();
            }
        });
        root.addView(receivers);

        ScrollView scroll = new ScrollView(this);
        output = text("", 12, false);
        output.setTypeface(Typeface.MONOSPACE);
        output.setTextIsSelectable(true);
        scroll.addView(output);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private File journalDir() {
        return new File(getFilesDir(), "change-tracking");
    }

    private void takeSnapshot(final boolean diffAgainstBaseline) {
        if (pkg == null || pkg.isEmpty()) {
            toast("No app was given to track.");
            return;
        }
        if (diffAgainstBaseline && baseline == null) {
            toast("Take a baseline snapshot first.");
            return;
        }
        status.setText("Snapshotting " + pkg + " via run-as…");
        new Thread(new Runnable() {
            @Override public void run() {
                if (!PrivilegedHelperClient.isRunning()) {
                    PrivilegedHelperClient.start(
                            ChangeTrackingActivity.this);
                }
                PrivilegedHelperClient.Result result =
                        PrivilegedHelperClient.runAsExec(pkg,
                                DebuggableChangeTracker.snapshotCommand());
                final String text;
                if (!result.ok) {
                    text = "Snapshot refused: " + result.message
                            + "\n\nrun-as only works on a debuggable "
                            + "installed copy. Use Convert to "
                            + "debuggable in the decompiler first.";
                } else {
                    Map<String, DebuggableChangeTracker.Entry> snap =
                            DebuggableChangeTracker.parseSnapshot(
                                    result.message);
                    if (!diffAgainstBaseline) {
                        baseline = snap;
                        baselineAtMs = System.currentTimeMillis();
                        text = "Baseline snapshot: " + snap.size()
                                + " files. Now use " + label
                                + ", come back, and tap Snapshot + diff.";
                    } else {
                        java.util.List<DebuggableChangeTracker.Change>
                                changes = DebuggableChangeTracker.diff(
                                        baseline, snap);
                        long now = System.currentTimeMillis();
                        String block = DebuggableChangeTracker
                                .journalBlock(pkg, now, changes);
                        String journalNote;
                        try {
                            DebuggableChangeTracker.appendJournal(
                                    journalDir(), pkg, now, changes);
                            journalNote = "Journaled to "
                                    + DebuggableChangeTracker.journalFile(
                                            journalDir(), pkg)
                                            .getAbsolutePath();
                        } catch (Exception e) {
                            journalNote = "Journal write failed: "
                                    + e.getMessage();
                        }
                        baseline = snap;
                        baselineAtMs = now;
                        text = block + "\n" + journalNote
                                + "\nBaseline moved to this snapshot.";
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        status.setText("Change tracking · " + label);
                        output.setText(text);
                    }
                });
            }
        }, "control-change-tracking").start();
    }

    private void showJournal() {
        File file = DebuggableChangeTracker.journalFile(journalDir(), pkg);
        if (!file.isFile()) {
            output.setText("No journal yet for " + pkg
                    + ". Snapshot, use the app, then Snapshot + diff.");
            return;
        }
        try {
            FileInputStream in = new FileInputStream(file);
            byte[] bytes = new byte[(int) Math.min(file.length(),
                    512 * 1024)];
            int read = in.read(bytes);
            in.close();
            output.setText(new String(bytes, 0, Math.max(0, read),
                    StandardCharsets.UTF_8));
        } catch (Exception e) {
            output.setText("Journal unreadable: " + e.getMessage());
        }
    }

    private void showReceivers() {
        StringBuilder sb = new StringBuilder();
        try {
            PackageManager pm = getPackageManager();
            PackageInfo info = pm.getPackageInfo(pkg,
                    PackageManager.GET_RECEIVERS);
            int targetSdk = info.applicationInfo == null ? 0
                    : info.applicationInfo.targetSdkVersion;
            ActivityInfo[] receivers = info.receivers;
            sb.append("Broadcast receivers · ")
                    .append(receivers == null ? 0 : receivers.length)
                    .append(" declared\n\n");
            if (receivers != null) {
                for (ActivityInfo receiver : receivers) {
                    sb.append(receiver.name).append('\n');
                    sb.append("  ").append(
                            DebuggableChangeTracker.receiverSummary(
                                    receiver.exported,
                                    receiver.enabled,
                                    receiver.permission,
                                    null, targetSdk))
                            .append("\n\n");
                }
            }
            sb.append("Intent-filter actions are in the manifest: "
                    + "decompiler -> Debug -> Components shows each "
                    + "receiver's filter count, and View / edit "
                    + "manifest XML shows the actions. Tap a receiver "
                    + "there to enable/disable it or edit exported "
                    + "(staged for repackage).\n\n");
            sb.append("Set an activity exported: decompiler -> "
                    + "Activities -> tap the activity -> Edit "
                    + "attributes -> exported -> true, then "
                    + "Repackage + install.");
        } catch (Exception e) {
            sb.append("Receivers unreadable: ").append(e.getMessage());
        }
        output.setText(sb.toString());
    }

    private TextView text(String value, int sizeSp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(Color.rgb(232, 240, 234));
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private Button button(String labelText) {
        Button button = new Button(this);
        button.setText(labelText);
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
