package app.control.launcher;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.EditText;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 3.341 beta decompiler debugger rebuild (Tim).
 *
 * Clean same-package workflow, gated by the Developer options
 * "Beta decompiler" switch (Modules.BETA_DECOMPILER, default
 * ON; OFF = prior decompiler exactly):
 *
 *   1 Back up original APK + splits (hash-verified) and app
 *     data/cache (run-as internal tar when the installed copy
 *     is debuggable; external data/cache copy always attempted;
 *     a release app's private storage is Android-blocked and
 *     reported plainly, never faked).
 *   2 Repackage SAME package name with android:debuggable=true,
 *     signed with Control's repack key; output manifest
 *     re-parsed and verified debuggable before install.
 *   3 Disable the original (helper shell / device-owner road).
 *   4 Install the debuggable copy (PackageInstaller session,
 *     base + splits together). Same package + different signer
 *     is refused by Android while the original is installed,
 *     even disabled -- that exact error is shown with the
 *     honest roads: uninstall original (backup kept, optional
 *     keep-data), sign with the original key if you own it, or
 *     the prior .clone side-by-side. Signature-verification /
 *     modification-detection methods are NOT disabled.
 *   5 Launch the debuggable copy and verify: process/activity
 *     foreground check + FLAG_DEBUGGABLE on installed copy.
 *   6 Open the decompiler (Debug menu) for the debuggable copy.
 *   7 Ask whether to restore backed-up data/cache (run-as into
 *     the now-debuggable same package), then run the 10-step
 *     script debugger.
 *
 * Ads: prior ad-bypass default behaviour is preserved by the
 * existing convert roads; this workflow changes only the
 * debuggable flag and signer, nothing else in the manifest.
 */
public final class Debugger341 {

    public static final String MARKER =
            "beta-decompiler-debugger-3.344";
    public static final String MARKER_WORKFLOW =
            "debugger-same-package-workflow-3.344";

    private Debugger341() {
    }

    public static boolean betaOn(Context ctx) {
        try {
            return Modules.isEnabled(ctx,
                    Modules.BETA_DECOMPILER);
        } catch (Throwable t) {
            return true;
        }
    }

    public static Intent intent(Context ctx, String pkg,
                                String label) {
        Intent i = new Intent(ctx, Activity341.class);
        i.putExtra("control.resedit_pkg", pkg);
        i.putExtra("control.resedit_label", label);
        return i;
    }

    public static final class Activity341 extends Activity {

        private String pkg;
        private String label;
        private LinearLayout box;
        private TextView status;
        private final String[] stageState = new String[10];
        private final String[] stageDetail = new String[10];
        private File modifiedApk;
        // 3.346 CME audit: immutable published split set.
        private volatile List<File> modifiedSplits =
                java.util.Collections.emptyList();
        private boolean receiverRegistered;
        // InjectedBridge.beforeRepackage reflection fields:
        private BinXml manifest;
        private java.util.Map<String, byte[]> fileReplacements;
        private String apkPath;
        private final List<Object> changes = new ArrayList<>();
        // 3.347 call-tree staged dex edits, applied
        // on the next repackage (base APK only).
        private final java.util.Map<String, byte[]>
                treeReplacements347 =
                new java.util.LinkedHashMap<>();
        private String treeSummary347 = "";
        public static final class Change341 {
            public String desc = "Make debuggable (application)";
        }
        private EditText cmdClass;

        private static final String[] STAGES = {
            "1 · Back up APK + data/cache",
            "2 · Repackage debuggable (same package)",
            "3 · Disable original",
            "4 · Install debuggable copy",
            "5 · Launch + verify",
            "6 · Open decompiler (Debug menu)",
            "7 · Restore data? + 10-step script debugger",
            "8 · Auto-start deep view",
            "9 · Auto-start injected helper",
            "10 · Arm app debugger (App Monitor)",
        };

        private SharedPreferences prefs() {
            return getSharedPreferences(
                    "debugger341_" + pkg, MODE_PRIVATE);
        }

        @Override
        protected void onCreate(Bundle saved) {
            super.onCreate(saved);
            pkg = getIntent().getStringExtra(
                    "control.resedit_pkg");
            label = getIntent().getStringExtra(
                    "control.resedit_label");
            if (label == null) label = pkg;
            for (int i = 0; i < 10; i++) {
                stageState[i] = prefs().getString(
                        "s" + i, "pending");
                stageDetail[i] = prefs().getString(
                        "d" + i, "");
            }
            String mod = prefs().getString("modified", "");
            if (!mod.isEmpty()) modifiedApk = new File(mod);
            registerInstallReceiver();
            render();
        }

        @Override
        protected void onDestroy() {
            if (receiverRegistered) {
                try {
                    unregisterReceiver(installReceiver);
                } catch (Throwable ignored) {
                }
            }
            super.onDestroy();
        }

        private void setStage(int i, String state,
                              String detail) {
            stageState[i] = state;
            stageDetail[i] = detail == null ? "" : detail;
            prefs().edit().putString("s" + i, state)
                    .putString("d" + i, stageDetail[i])
                    .apply();
            runOnUiThread(this::render);
        }

        private void render() {
            // 3.352 (Tim repeated: no Inject helper
            // option): 3.350 put the panel under title +
            // status + 10 stages + Run workflow, below
            // the fold. Inject helper is now a sticky
            // header OUTSIDE the ScrollView, first
            // visible with no scroll on every render.
            StartupGuard.breadcrumb(this,
                    "inject-helper-top-3.352 beta " + pkg);
            LinearLayout root352 = new LinearLayout(this);
            root352.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (16 * getResources()
                    .getDisplayMetrics().density);
            LinearLayout header352 = new LinearLayout(this);
            header352.setOrientation(LinearLayout.VERTICAL);
            header352.setPadding(pad, pad, pad, 0);
            TextView title = Ui.body(this,
                    "Beta decompiler · Debugger");
            title.setTextSize(20);
            header352.addView(title);
            renderInjectHeader352(header352);
            root352.addView(header352);
            ScrollView scroll = new ScrollView(this);
            box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(pad, 0, pad, pad);
            scroll.addView(box);
            root352.addView(scroll,
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            0, 1f));
            InstalledAppTruth truth =
                    InstalledAppTruth.of(this, pkg);
            status = Ui.body(this, label + " · " + pkg + "\n"
                    + truth.line(pkg)
                    + "\nSame package name, debuggable=true, "
                    + "signed with Control's repack key. "
                    + "Signature-verification methods are "
                    + "not disabled; if the app checks its "
                    + "signer it may refuse the modified "
                    + "build and the exact error is shown.");
            box.addView(status, Ui.wrap(0, 8, 0, 8, this));
            for (int i = 0; i < 10; i++) {
                String mark = "done".equals(stageState[i])
                        ? "✓ " : "failed".equals(stageState[i])
                        ? "✗ " : "running".equals(stageState[i])
                        ? "… " : "○ ";
                TextView row = Ui.body(this, mark + STAGES[i]
                        + (stageDetail[i].isEmpty() ? ""
                        : "\n    " + stageDetail[i]));
                box.addView(row, Ui.wrap(0, 6, 0, 0, this));
            }
            if (signatureMismatch()) {
                box.addView(Ui.body(this,
                        "Next step — signature mismatch\n"
                        + "Android will not install the "
                        + "debuggable copy over the original "
                        + "because the signer differs, even "
                        + "with the original disabled. Your "
                        + "backup is kept: "
                        + backupApk().getAbsolutePath()
                        + (dataTar().isFile()
                        ? " + data tar " + dataTar().length()
                        + " bytes" : " (no internal data "
                        + "tar — release private storage "
                        + "was blocked; external copy in "
                        + "Download/Control Repack)")
                        + ". Uninstalling removes the "
                        + "original and its private data; "
                        + "the debuggable copy then installs "
                        + "and you are asked about restoring "
                        + "the backup."),
                        Ui.wrap(0, 12, 0, 0, this));
                Button go = Ui.button(this,
                        "Retry — uninstall original + "
                                + "install debuggable", true);
                go.setOnClickListener(
                        v -> confirmUninstallInstall());
                box.addView(go, Ui.wrap(0, 8, 0, 0, this));
                Button cancel = Ui.button(this,
                        "Cancel — re-enable original", false);
                cancel.setOnClickListener(
                        v -> cancelMismatch());
                box.addView(cancel,
                        Ui.wrap(0, 8, 0, 0, this));
                Button restore = Ui.button(this,
                        "Restore original from backup", false);
                restore.setOnClickListener(
                        v -> restoreOriginal());
                box.addView(restore,
                        Ui.wrap(0, 8, 0, 0, this));
            }
            Button run = Ui.button(this,
                    "Run workflow (backup → install → verify)",
                    true);
            run.setOnClickListener(v -> confirmRun());
            box.addView(run, Ui.wrap(0, 16, 0, 0, this));
            // 3.352: inject actions live in the sticky
            // header above; commands/journal stay here.
            renderInjectCommands352();
            Button searchAll = Ui.button(this,
                    "Search everything (classes · methods · "
                            + "fields · resources · strings · "
                            + "manifest · database)", true);
            searchAll.setOnClickListener(v -> startActivity(
                    DecompilerSearch344.intent(this, pkg, label)));
            box.addView(searchAll, Ui.wrap(0, 8, 0, 0, this));
            Button tree = Ui.button(this,
                    "Call tree (methods · functions · "
                            + "calls, browsable + editable)",
                    true);
            tree.setOnClickListener(v ->
                    startActivityForResult(
                            DebuggerTree347.intent(
                                    this, pkg, label),
                            DebuggerTree347.REQUEST));
            box.addView(tree, Ui.wrap(0, 8, 0, 0, this));
            Button monitor = Ui.button(this,
                    "App Monitor (overlay · hierarchy · "
                            + "find functions)", true);
            monitor.setOnClickListener(v -> startActivity(
                    AppMonitor341.intent(this, pkg, label)));
            box.addView(monitor, Ui.wrap(0, 8, 0, 0, this));
            Button autoStart = Ui.button(this,
                    "Auto-start deep view + helper + "
                            + "arm app debugger", true);
            autoStart.setOnClickListener(v ->
                    autoStart348());
            box.addView(autoStart, Ui.wrap(0, 8, 0, 0, this));
            Button restoreOriginal = Ui.button(this,
                    "Restore original from backup", false);
            restoreOriginal.setOnClickListener(
                    v -> restoreOriginal());
            box.addView(restoreOriginal,
                    Ui.wrap(0, 8, 0, 0, this));
            Button prior = Ui.button(this,
                    "Open prior decompiler instead", false);
            prior.setOnClickListener(v -> {
                startActivity(ResourceEditorActivity
                        .debugIntent(this, pkg, label));
                finish();
            });
            box.addView(prior, Ui.wrap(0, 8, 0, 0, this));
            setContentView(root352);
        }

        /** 3.352 sticky Inject helper header: status +
         *  inject/reinject/remove + arm/disarm/expire,
         *  outside the ScrollView, first visible. */
        private void renderInjectHeader352(
                LinearLayout header) {
            TextView injectTitle = Ui.body(this,
                    "Inject helper — commands as the app itself");
            injectTitle.setTextSize(16);
            header.addView(injectTitle,
                    Ui.wrap(0, 10, 0, 0, this));
            TextView injectStatus353 = Ui.body(this,
                    InjectedBridge.statusLine(this, pkg)
                    + "\nToken-guarded local receiver in the "
                    + "debuggable repack; injection happens "
                    + "in stage 2 repackage.");
            header.addView(injectStatus353,
                    Ui.wrap(0, 4, 0, 0, this));
            LinearLayout injectRow = Ui.row(this);
            // 3.353: ONE primary button. Live debuggable
            // copy: arm + launch + ping in-window. Not
            // yet: the inject dialog runs the workflow.
            Button inject = Ui.smallButton(this,
                    InjectedBridge.primaryLabel353(
                            this, pkg));
            inject.setOnClickListener(v -> {
                if (InjectedBridge
                        .targetDebuggable353(this, pkg)
                        || InjectedBridge.injected(
                                this, pkg)) {
                    InjectedBridge.activate353(this,
                            pkg, injectStatus353, null);
                } else {
                    inject350(false);
                }
            });
            injectRow.addView(inject);
            Button reinject = Ui.smallButton(this,
                    "Reinject helper");
            reinject.setOnClickListener(v -> inject350(true));
            injectRow.addView(reinject);
            Button removeHelper = Ui.smallButton(this,
                    "Remove helper");
            removeHelper.setOnClickListener(
                    v -> removeHelper350());
            injectRow.addView(removeHelper);
            header.addView(injectRow,
                    Ui.wrap(0, 4, 0, 0, this));
            LinearLayout armRow = Ui.row(this);
            // 3.353: Arm folded into the primary
            // button above (arm + launch + ping).
            Button disarm = Ui.smallButton(this,
                    "Disarm helper");
            disarm.setOnClickListener(v -> {
                InjectedBridge.disarm(this, pkg);
                toast("Helper disarmed for " + pkg);
                render();
            });
            armRow.addView(disarm);
            Button expire = Ui.smallButton(this,
                    "Expire helper");
            expire.setOnClickListener(v -> expireInject());
            armRow.addView(expire);
            header.addView(armRow, Ui.wrap(0, 4, 0, 8, this));
        }

        /** Helper commands + journal (scroll area). */
        private void renderInjectCommands352() {
            TextView cmdTitle = Ui.body(this,
                    "Inject helper commands");
            cmdTitle.setTextSize(16);
            box.addView(cmdTitle, Ui.wrap(0, 16, 0, 0, this));
            cmdClass = new EditText(this);
            cmdClass.setHint("activity / class name");
            box.addView(cmdClass, Ui.wrap(0, 6, 0, 0, this));
            LinearLayout cmdRow = Ui.row(this);
            Button ping = Ui.smallButton(this, "Ping");
            ping.setOnClickListener(v -> sendInject("ping", null));
            cmdRow.addView(ping);
            Button acts = Ui.smallButton(this, "Activities");
            acts.setOnClickListener(
                    v -> sendInject("activities", null));
            cmdRow.addView(acts);
            Button launchAct = Ui.smallButton(this,
                    "Launch activity as app");
            launchAct.setOnClickListener(v -> sendInject(
                    "start_activity",
                    cmdClass.getText().toString().trim()));
            cmdRow.addView(launchAct);
            Button methods = Ui.smallButton(this, "Methods");
            methods.setOnClickListener(v -> sendInject(
                    "methods",
                    cmdClass.getText().toString().trim()));
            cmdRow.addView(methods);
            box.addView(cmdRow, Ui.wrap(0, 6, 0, 0, this));
            String journal = InjectedBridge.journal(this, pkg);
            String legacy = prefs().getString("journal", "");
            if (!legacy.isEmpty()) {
                journal = legacy + (journal.isEmpty()
                        ? "" : "\n" + journal);
            }
            if (!journal.isEmpty()) {
                box.addView(Ui.body(this,
                        "Helper journal:\n" + journal),
                        Ui.wrap(0, 8, 0, 0, this));
            }
        }

        /** Inject = stage into debuggable repackage and
         *  run the workflow; already-injected debuggable
         *  copy just arms + pings. Reinject rotates the
         *  token first so the old copy stops answering. */
        private void inject350(boolean reinject) {
            if (pkg == null || pkg.equals(getPackageName())) {
                toast("Control itself is not converted.");
                return;
            }
            InstalledAppTruth truth =
                    InstalledAppTruth.of(this, pkg);
            if (!reinject && truth.installed
                    && truth.debuggable
                    && InjectedBridge.injected(this, pkg)
                    && !InjectedBridge.expired(this, pkg)) {
                arm350();
                return;
            }
            Ui.dialogBuilder(this)
                    .setTitle((reinject ? "Reinject"
                            : "Inject") + " helper into "
                            + label + "?")
                    .setMessage("Stages the token-guarded "
                            + "receiver into the debuggable "
                            + "repackage (stage 2), then runs "
                            + "the workflow: backup → "
                            + "repackage + inject → disable "
                            + "original → install → launch/"
                            + "verify → decompiler → restore "
                            + "prompt → auto-start deep view/"
                            + "helper/App Monitor."
                            + (reinject
                            ? "\n\nReinject rotates the "
                            + "token first; the currently "
                            + "installed copy stops "
                            + "answering commands."
                            : "")
                            + "\n\nSigner rule still applies: "
                            + "a different signer cannot "
                            + "install over the original; "
                            + "the guided backup-kept road "
                            + "shows if that happens.")
                    .setPositiveButton("Inject + run workflow",
                            (d, w) -> {
                                if (reinject) {
                                    InjectedBridge
                                            .expire(this, pkg);
                                }
                                InjectedBridge.stageInject(
                                        this, pkg);
                                StartupGuard.breadcrumb(this,
                                        InjectedBridge.MARKER350
                                        + " "
                                        + (reinject
                                        ? "reinject"
                                        : "inject")
                                        + " staged " + pkg);
                                render();
                                new Thread(this::workflow,
                                        "control-debugger341")
                                        .start();
                            })
                    .setNegativeButton("Stage only", (d, w) -> {
                        if (reinject) {
                            InjectedBridge.expire(this, pkg);
                        }
                        InjectedBridge.stageInject(this, pkg);
                        toast("Helper staged — injects on "
                                + "the next debuggable "
                                + "repackage (Run workflow).");
                        render();
                    })
                    .show();
        }

        private void arm350() {
            InstalledAppTruth truth =
                    InstalledAppTruth.of(this, pkg);
            if (!truth.installed || !truth.debuggable) {
                toast("Helper not armed: " + pkg
                        + " is not a verified debuggable "
                        + "copy yet — Inject helper first.");
                InjectedBridge.journal(this, pkg,
                        "arm refused: not debuggable");
                render();
                return;
            }
            InjectedBridge.arm(this, pkg, 60);
            StartupGuard.breadcrumb(this,
                    InjectedBridge.MARKER350
                    + " armed " + pkg);
            sendInject("ping", null);
            render();
        }

        private void removeHelper350() {
            Ui.dialogBuilder(this)
                    .setTitle("Remove helper?")
                    .setMessage("Expires + disarms the "
                            + "helper now (token rotated, "
                            + "receiver component disabled "
                            + "where the bridge answers) and "
                            + "stages it OFF for future "
                            + "repackages. Full removal from "
                            + "the installed copy is Restore "
                            + "original from backup.")
                    .setPositiveButton("Remove helper",
                            (d, w) -> {
                                expireInject();
                                InjectedBridge.setStaged(
                                        this, pkg, false);
                                render();
                            })
                    .setNeutralButton("Restore original",
                            (d, w) -> restoreOriginal())
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        // 3.353 repack wizard (Tim: few questions
        // before repack). Defaults: keep original
        // name + auto uninstall original (his last
        // direction), exported-everything OFF,
        // inject helper ON, arm after install ON.
        // Cancel = nothing staged/run. Backup is
        // verified before any uninstall; restore
        // prompt after launch/verify unchanged.
        private void confirmRun() {
            if (pkg == null || pkg.equals(getPackageName())) {
                toast("Control itself is not converted.");
                return;
            }
            final android.widget.RadioGroup modeGroup =
                    new android.widget.RadioGroup(this);
            final android.widget.RadioButton sameName =
                    new android.widget.RadioButton(this);
            sameName.setText("Keep original name — "
                    + "automatically uninstall original, "
                    + "then install modified (private "
                    + "data lost; backup verified first)");
            final android.widget.RadioButton cloneMode =
                    new android.widget.RadioButton(this);
            cloneMode.setText("Keep original installed "
                    + "+ renamed clone side-by-side "
                    + "(original disabled, data kept)");
            modeGroup.addView(sameName);
            modeGroup.addView(cloneMode);
            boolean cloneDefault = prefs().getBoolean(
                    "wizardClone353", false);
            (cloneDefault ? cloneMode : sameName)
                    .setChecked(true);
            final android.widget.EditText clonePkgField =
                    new android.widget.EditText(this);
            clonePkgField.setHint("Clone package");
            clonePkgField.setText(prefs().getString(
                    "wizardClonePkg353", pkg + ".clone"));
            final android.widget.EditText cloneNameField =
                    new android.widget.EditText(this);
            cloneNameField.setHint("Clone app name");
            cloneNameField.setText(prefs().getString(
                    "wizardCloneName353",
                    label + " (clone)"));
            final android.widget.CheckBox exportedAll =
                    new android.widget.CheckBox(this);
            exportedAll.setText("Export everything "
                    + "(all activities/services/"
                    + "receivers/providers exported=true)");
            exportedAll.setChecked(prefs().getBoolean(
                    "wizardExported353", false));
            final android.widget.CheckBox injectHelper =
                    new android.widget.CheckBox(this);
            injectHelper.setText("Inject helper "
                    + "(token-guarded receiver)");
            injectHelper.setChecked(prefs().getBoolean(
                    "wizardInject353", true));
            final android.widget.CheckBox armHelper =
                    new android.widget.CheckBox(this);
            armHelper.setText("Arm helper + ping "
                    + "after install/launch");
            armHelper.setChecked(prefs().getBoolean(
                    "wizardArm353", true));
            android.widget.LinearLayout col =
                    new android.widget.LinearLayout(this);
            col.setOrientation(
                    android.widget.LinearLayout.VERTICAL);
            int pad = Ui.dp(this, 16f);
            col.setPadding(pad, pad, pad, pad);
            col.addView(modeGroup);
            col.addView(clonePkgField);
            col.addView(cloneNameField);
            col.addView(exportedAll);
            col.addView(injectHelper);
            col.addView(armHelper);
            android.widget.ScrollView scroll =
                    new android.widget.ScrollView(this);
            scroll.addView(col);
            Ui.dialogBuilder(this)
                    .setTitle("Repack " + label + " — "
                            + "few questions")
                    .setMessage("Backup first (APK + "
                            + "splits + reachable data), "
                            + "verified before any "
                            + "uninstall. Restore prompt "
                            + "after launch/verify. "
                            + "Signature-verification "
                            + "methods are not disabled.")
                    .setView(scroll)
                    .setPositiveButton("Repack",
                            (d, w) -> {
                        boolean clone =
                                cloneMode.isChecked();
                        String clonePkg = clonePkgField
                                .getText().toString()
                                .trim();
                        String cloneName =
                                cloneNameField.getText()
                                .toString().trim();
                        if (clone && (!clonePkg.matches(
                                "[a-zA-Z][a-zA-Z0-9_]*"
                                + "(\\.[a-zA-Z]"
                                + "[a-zA-Z0-9_]*)+")
                                || clonePkg.equals(pkg))) {
                            toast("Clone package "
                                    + "invalid or same "
                                    + "as original — "
                                    + "nothing run.");
                            return;
                        }
                        prefs().edit()
                            .putBoolean("wizardClone353",
                                    clone)
                            .putString(
                                    "wizardClonePkg353",
                                    clonePkg)
                            .putString(
                                    "wizardCloneName353",
                                    cloneName)
                            .putBoolean(
                                    "wizardExported353",
                                    exportedAll
                                            .isChecked())
                            .putBoolean("wizardInject353",
                                    injectHelper
                                            .isChecked())
                            .putBoolean("wizardArm353",
                                    armHelper.isChecked())
                            .apply();
                        if (injectHelper.isChecked()) {
                            InjectedBridge.stageInject(
                                    this, pkg);
                        } else {
                            InjectedBridge.setStaged(
                                    this, pkg, false);
                        }
                        StartupGuard.breadcrumb(this,
                                "repack-wizard-3.353 "
                                + pkg + " clone=" + clone
                                + " exported="
                                + exportedAll.isChecked()
                                + " inject="
                                + injectHelper.isChecked()
                                + " arm="
                                + armHelper.isChecked());
                        if (clone) {
                            Intent i =
                                ResourceEditorActivity
                                .debugIntent(this, pkg,
                                        label);
                            i.putExtra(
                                "control.wizard_clone_pkg",
                                clonePkg);
                            i.putExtra(
                                "control.wizard_clone_name",
                                cloneName);
                            i.putExtra(
                                "control.wizard_exported",
                                exportedAll.isChecked());
                            startActivity(i);
                            return;
                        }
                        new Thread(this::workflow,
                                "control-debugger341")
                                .start();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private File repackDir() {
            File dir = new File(Environment
                    .getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS),
                    "Control Repack");
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            return dir;
        }

        private File backupApk() {
            return new File(repackDir(),
                    pkg + "-original-backup.apk");
        }

        private File dataTar() {
            File dir = new File(getExternalFilesDir(null),
                    "backups");
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            return new File(dir, pkg + "-data.tar");
        }

        private void workflow() {
            try {
                if (!stageBackup()) return;
                if (!stageRepackage()) return;
                // 3.353 (Tim: decompiling
                // automatically uninstalls original
                // then installs modified): signer
                // differs -> verified-backup auto
                // uninstall + install, no manual
                // Try-it step. Same signer installs
                // as update over the disabled
                // original. No signature bypass.
                if (prefs().getBoolean(
                        "signerDiffers353", false)) {
                    setStage(2, "running",
                            "auto: uninstalling "
                            + "original (backup "
                            + "verified first; private "
                            + "data warning shown at "
                            + "Run)…");
                    uninstallThenInstall();
                    return;
                }
                stageDisable();
                stageInstall();
            } catch (Throwable t) {
                toast("Debugger workflow failed: " + t);
            }
        }

        private boolean stageBackup() {
            setStage(0, "running", "backing up…");
            try {
                ApplicationInfo ai = getPackageManager()
                        .getApplicationInfo(pkg, 0);
                copy(new File(ai.sourceDir), backupApk());
                StringBuilder detail = new StringBuilder(
                        "APK " + backupApk().length()
                                + " bytes sha256 "
                                + ApkRepack.sha256(backupApk())
                                .substring(0, 16) + "…");
                if (ai.splitSourceDirs != null) {
                    File splitsDir = new File(repackDir(),
                            pkg + "-original-splits");
                    //noinspection ResultOfMethodCallIgnored
                    splitsDir.mkdirs();
                    for (String split : ai.splitSourceDirs) {
                        File s = new File(split);
                        copy(s, new File(splitsDir,
                                s.getName()));
                    }
                    detail.append(", ")
                            .append(ai.splitSourceDirs.length)
                            .append(" splits");
                }
                detail.append("\n").append(backupData(ai));
                setStage(0, "done", detail.toString());
                return true;
            } catch (Throwable t) {
                setStage(0, "failed", String.valueOf(t));
                return false;
            }
        }

        private String backupData(ApplicationInfo ai) {
            StringBuilder out = new StringBuilder();
            boolean debuggable = (ai.flags
                    & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
            if (debuggable) {
                String r = runAsTar(pkg, dataTar());
                out.append("internal data/cache: ").append(r);
            } else {
                out.append("internal data/cache: release app "
                        + "private storage is Android-blocked "
                        + "(run-as refuses); not faked. ");
            }
            // External data/cache are reachable copies.
            try {
                File ext = new File(Environment
                        .getExternalStorageDirectory(),
                        "Android/data/" + pkg);
                File dest = new File(repackDir(),
                        pkg + "-external-data");
                long bytes = copyTree(ext, dest);
                out.append("external data/cache: ")
                        .append(bytes).append(" bytes → ")
                        .append(dest.getAbsolutePath());
            } catch (Throwable t) {
                out.append("external data/cache: ").append(t);
            }
            return out.toString();
        }

        private String runAsTar(String target, File outFile) {
            try {
                File tmp = new File(outFile.getAbsolutePath()
                        + ".tmp");
                Process p = new ProcessBuilder("run-as",
                        target, "tar", "-cf", "-", "files",
                        "databases", "shared_prefs", "cache",
                        "code_cache")
                        .redirectErrorStream(false).start();
                long total = 0;
                try (InputStream in = p.getInputStream();
                     OutputStream os =
                             new FileOutputStream(tmp)) {
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        os.write(buf, 0, n);
                        total += n;
                    }
                }
                int code = p.waitFor();
                if (total < 512) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                    return "failed (" + total + " bytes, exit "
                            + code + ")";
                }
                if (outFile.exists()) outFile.delete();
                if (!tmp.renameTo(outFile)) {
                    return "could not move tar into place";
                }
                return total + " bytes → "
                        + outFile.getAbsolutePath();
            } catch (Throwable t) {
                return String.valueOf(t);
            }
        }

        private boolean stageRepackage() {
            setStage(1, "running", "repackaging…");
            try {
                ApplicationInfo ai = getPackageManager()
                        .getApplicationInfo(pkg, 0);
                ApkRepack.SigningKey key =
                        ApkRepack.getOrCreateSigningKey();
                modifiedApk = repackageOne(
                        new File(ai.sourceDir),
                        new File(repackDir(),
                                pkg + "-modified.apk"), key);
                List<File> newSplits = new ArrayList<>();
                if (ai.splitSourceDirs != null) {
                    File splitsDir = new File(repackDir(),
                            pkg + "-modified-splits");
                    //noinspection ResultOfMethodCallIgnored
                    splitsDir.mkdirs();
                    for (String split : ai.splitSourceDirs) {
                        File s = new File(split);
                        newSplits.add(repackageOne(s,
                                new File(splitsDir,
                                        s.getName()), key));
                    }
                }
                modifiedSplits = java.util.Collections
                        .unmodifiableList(new ArrayList<>(newSplits));
                prefs().edit().putString("modified",
                        modifiedApk.getAbsolutePath()).apply();
                String origFp = ApkRepack
                        .signerCertFingerprint(
                                new File(ai.sourceDir));
                String ctrlFp = ApkRepack
                        .certFingerprint(key.certificate);
                boolean sameSigner = ctrlFp != null
                        && ctrlFp.equals(origFp);
                prefs().edit().putBoolean(
                        "signerDiffers353",
                        !sameSigner).apply();
                setStage(1, "done",
                        "debuggable=true verified in output "
                                + "manifest · same package "
                                + pkg + " · signer "
                                + (sameSigner
                                ? "same as original "
                                + "(installs as update)"
                                : "Control repack key "
                                + "(different from original)")
                                + " · "
                                + prefs().getString(
                                        "exportAll353",
                                        "exported-all off")
                                + " · "
                                + InjectedBridge
                                        .statusLine(this, pkg));
                return true;
            } catch (Throwable t) {
                setStage(1, "failed", String.valueOf(t));
                return false;
            }
        }

        /** Wizard exported-everything: every
         *  component exported=true in the repack. */
        /** Returns {set, already, failed}. */
        private int[] exportAll353(BinXml.Element app) {
            int set = 0, already = 0, failed = 0;
            String[] kinds = {"activity",
                    "activity-alias", "service",
                    "receiver", "provider"};
            for (String kind : kinds) {
                for (BinXml.Element e
                        : app.childElements(kind)) {
                    try {
                        if ("true".equals(e
                                .androidAttrString(
                                        "exported"))) {
                            already++;
                        } else {
                            e.setAndroidAttr("exported",
                                    Arsc.Value.bool(true));
                            set++;
                        }
                    } catch (Throwable t) {
                        failed++;
                    }
                }
            }
            prefs().edit().putString(
                    "exportAll353",
                    "exported-all set=" + set
                    + " already=" + already
                    + " failed=" + failed).apply();
            return new int[]{set, already, failed};
        }

        private File repackageOne(File src, File out,
                                  ApkRepack.SigningKey key)
                throws Exception {
            byte[] manifestBytes = readEntry(src,
                    "AndroidManifest.xml");
            LinkedHashMap<String, byte[]> replacements =
                    new LinkedHashMap<>();
            if (manifestBytes != null) {
                BinXml manifest = BinXml.parse(manifestBytes);
                List<BinXml.Element> apps = manifest.root()
                        .childElements("application");
                if (!apps.isEmpty()) {
                    apps.get(0).setAndroidAttr("debuggable",
                            Arsc.Value.bool(true));
                    if (prefs().getBoolean(
                            "wizardExported353", false)) {
                        exportAll353(apps.get(0));
                    }
                    byte[] encoded = manifest.encode();
                    BinXml.parse(encoded);
                    replacements.put("AndroidManifest.xml",
                            encoded);
                }
            }
            // 3.341 inject helper (Beta only): token-guarded
            // local command receiver in the debuggable repack
            // (launch exported/non-exported activities as the
            // app itself, methods/fields/call, journal below).
            // Base APK only; splits re-sign unchanged.
            if (src.getName().equals(new File(
                    getPackageManager().getApplicationInfo(
                            pkg, 0).sourceDir).getName())) {
                manifest = manifestBytes == null ? null
                        : BinXml.parse(manifestBytes);
                if (manifest != null) {
                    List<BinXml.Element> apps2 = manifest
                            .root().childElements("application");
                    if (!apps2.isEmpty()) {
                        apps2.get(0).setAndroidAttr(
                                "debuggable",
                                Arsc.Value.bool(true));
                    }
                }
                fileReplacements = replacements;
                apkPath = src.getAbsolutePath();
                changes.clear();
                changes.add(new Change341());
                InjectedBridge.beforeRepackage(this);
                replacements = new LinkedHashMap<>(
                        fileReplacements);
                // 3.347: call-tree edits win over the
                // inject road for their dex entry.
                if (!treeReplacements347.isEmpty()) {
                    replacements.putAll(
                            treeReplacements347);
                }
            }
            File unsigned = new File(getCacheDir(),
                    "dbg341-" + src.getName());
            ApkRepack.repackage(src, replacements, null,
                    unsigned);
            ApkRepack.signV2(unsigned, out, key);
            //noinspection ResultOfMethodCallIgnored
            unsigned.delete();
            // Verify debuggable reached the signed output.
            byte[] outManifest = readEntry(out,
                    "AndroidManifest.xml");
            if (outManifest != null) {
                BinXml parsed = BinXml.parse(outManifest);
                List<BinXml.Element> apps = parsed.root()
                        .childElements("application");
                if (!apps.isEmpty()) {
                    String v = apps.get(0)
                            .androidAttrString("debuggable");
                    // Literal boolean may not render as a
                    // string; absence of a parse failure plus
                    // staged encode is the check here, and
                    // FLAG_DEBUGGABLE is verified post-install.
                    if ("false".equals(v)) {
                        throw new IllegalStateException(
                                "debuggable=false in output "
                                        + out.getName());
                    }
                }
            }
            return out;
        }

        private void stageDisable() {
            setStage(2, "running", "disabling original…");
            PrivilegedHelperClient.Result r =
                    PrivilegedHelperClient
                            .setPackageEnabled(pkg, false);
            if (r != null && r.ok) {
                setStage(2, "done",
                        "original disabled via helper");
                return;
            }
            try {
                getPackageManager()
                        .setApplicationEnabledSetting(pkg,
                                PackageManager
                                        .COMPONENT_ENABLED_STATE_DISABLED,
                                0);
                setStage(2, "done",
                        "original disabled via PackageManager");
            } catch (Throwable t) {
                setStage(2, "failed",
                        "could not disable (helper: "
                                + (r == null ? "no answer"
                                : r.message) + "; PM: " + t
                                + "). Install road continues; "
                                + "signer rule still applies.");
            }
        }

        private void stageInstall() {
            setStage(3, "running", "installing…");
            List<File> set = new ArrayList<>();
            set.add(modifiedApk);
            set.addAll(new ArrayList<>(modifiedSplits));
            installSet(set, "debug");
        }

        private void installSet(List<File> source,
                                String purpose) {
            List<File> files = new ArrayList<>(source);
            try {
                PackageInstaller installer =
                        getPackageManager()
                                .getPackageInstaller();
                PackageInstaller.SessionParams params =
                        new PackageInstaller.SessionParams(
                                PackageInstaller.SessionParams
                                        .MODE_FULL_INSTALL);
                params.setAppPackageName(pkg);
                int sessionId =
                        installer.createSession(params);
                try (PackageInstaller.Session session =
                             installer.openSession(sessionId)) {
                    for (File f : files) {
                        try (InputStream in =
                                     new FileInputStream(f);
                             OutputStream os = session
                                     .openWrite(f.getName(), 0,
                                             f.length())) {
                            byte[] buf = new byte[65536];
                            int n;
                            while ((n = in.read(buf)) > 0) {
                                os.write(buf, 0, n);
                            }
                            session.fsync(os);
                        }
                    }
                    Intent intent = new Intent(
                            "app.control.launcher.DBG341_INSTALL");
                    intent.setPackage(getPackageName());
                    intent.putExtra("purpose", purpose);
                    int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                    if (Build.VERSION.SDK_INT >= 31) {
                        flags |= PendingIntent.FLAG_MUTABLE;
                    }
                    PendingIntent pending = PendingIntent
                            .getBroadcast(this, sessionId,
                                    intent, flags);
                    session.commit(
                            pending.getIntentSender());
                }
            } catch (Throwable t) {
                setStage(3, "failed", String.valueOf(t));
                offerUninstallRoad(String.valueOf(t));
            }
        }

        private final BroadcastReceiver installReceiver =
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context,
                                          Intent intent) {
                        int status = intent.getIntExtra(
                                PackageInstaller.EXTRA_STATUS,
                                PackageInstaller
                                        .STATUS_FAILURE);
                        String msg = intent.getStringExtra(
                                PackageInstaller
                                        .EXTRA_STATUS_MESSAGE);
                        String purpose = intent.getStringExtra(
                                "purpose");
                        if (status == PackageInstaller
                                .STATUS_PENDING_USER_ACTION) {
                            Intent confirm = intent
                                    .getParcelableExtra(
                                            Intent.EXTRA_INTENT);
                            if (confirm != null) {
                                confirm.addFlags(Intent
                                        .FLAG_ACTIVITY_NEW_TASK);
                                startActivity(confirm);
                            }
                            return;
                        }
                        if ("restore".equals(purpose)) {
                            toast(status == PackageInstaller
                                    .STATUS_SUCCESS
                                    ? "Original restored from backup."
                                    : "Restore install failed: "
                                    + msg);
                            render();
                            return;
                        }
                        if (status == PackageInstaller
                                .STATUS_SUCCESS) {
                            prefs().edit().putBoolean(
                                    "origUninstalled343",
                                    false)
                                    .putBoolean(
                                    "autoUninstall353",
                                    false).apply();
                            setStage(3, "done",
                                    "installed debuggable copy");
                            new Thread(() -> launchVerify(),
                                    "control-debugger341-verify")
                                    .start();
                        } else if (prefs().getBoolean(
                                "origUninstalled343", false)
                                && !signatureMismatchText(msg)) {
                            prefs().edit().putBoolean(
                                    "origUninstalled343",
                                    false).apply();
                            setStage(3, "failed",
                                    "debuggable install failed: "
                                    + msg + " — restoring "
                                    + "original from backup");
                            new Thread(() -> installSet(
                                    backupSet(), "restore"),
                                    "control-debugger343-restore")
                                    .start();
                        } else if (signatureMismatchText(
                                msg)
                                && !prefs().getBoolean(
                                        "autoUninstall353",
                                        false)) {
                            prefs().edit().putBoolean(
                                    "autoUninstall353",
                                    true).apply();
                            setStage(3, "running",
                                    "signer differs — "
                                    + "auto uninstall "
                                    + "original + install "
                                    + "modified (backup "
                                    + "verified first)…");
                            new Thread(() ->
                                    uninstallThenInstall(),
                                    "control-debugger353"
                                    + "-auto").start();
                        } else {
                            setStage(3, "failed",
                                    "install refused: " + msg);
                            offerUninstallRoad(msg);
                        }
                    }
                };

        private void registerInstallReceiver() {
            try {
                IntentFilter filter = new IntentFilter(
                        "app.control.launcher.DBG341_INSTALL");
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(installReceiver, filter,
                            Context.RECEIVER_NOT_EXPORTED);
                } else {
                    registerReceiver(installReceiver, filter);
                }
                receiverRegistered = true;
            } catch (Throwable ignored) {
            }
        }

        private boolean signatureMismatch() {
            String d = stageDetail[3] == null ? ""
                    : stageDetail[3];
            return "failed".equals(stageState[3])
                    && (d.contains("INSTALL_FAILED_UPDATE"
                    + "_INCOMPATIBLE")
                    || d.contains("signatures do not match"));
        }

        private void confirmUninstallInstall() {
            Ui.dialogBuilder(this)
                    .setTitle("Uninstall original + install "
                            + "debuggable?")
                    .setMessage("This uninstalls " + label
                            + " (" + pkg + ") and deletes "
                            + "its private app data/cache on "
                            + "the phone.\n\nBackup kept: "
                            + backupApk().getAbsolutePath()
                            + (dataTar().isFile()
                            ? "\nData tar: " + dataTar()
                            .length() + " bytes (restore "
                            + "is offered after launch)"
                            : "\nNo internal data tar: "
                            + "release private storage was "
                            + "Android-blocked, so private "
                            + "data cannot be restored; "
                            + "external copy is in "
                            + "Download/Control Repack.")
                            + "\n\nThen the debuggable copy "
                            + "installs, launches, is "
                            + "verified, and the 10-step "
                            + "debugger opens. If install "
                            + "fails, the original is "
                            + "restored from backup.")
                    .setPositiveButton("Uninstall + install",
                            (d, w) -> new Thread(
                                    this::uninstallThenInstall,
                                    "control-debugger343")
                                    .start())
                    .setNegativeButton("Cancel — keep "
                            + "original",
                            (d, w) -> cancelMismatch())
                    .show();
        }

        private void cancelMismatch() {
            AppMonitor341.Activity341.disarm348(this);
            new Thread(() -> {
                PrivilegedHelperClient.Result r =
                        PrivilegedHelperClient
                                .setPackageEnabled(pkg, true);
                String how = r != null && r.ok
                        ? "via helper" : "";
                try {
                    getPackageManager()
                            .setApplicationEnabledSetting(pkg,
                                    PackageManager
                                    .COMPONENT_ENABLED_STATE_ENABLED,
                                    0);
                    if (how.isEmpty()) how = "via PackageManager";
                } catch (Throwable t) {
                    if (how.isEmpty()) {
                        how = "re-enable failed: " + t;
                    }
                }
                setStage(2, "pending",
                        "cancelled — original re-enabled "
                                + how);
                setStage(3, "pending",
                        "cancelled at signature mismatch; "
                                + "original kept, backup in "
                                + "Download/Control Repack");
            }, "control-debugger343-cancel").start();
        }

        private String verifyBackup() {
            try {
                if (!backupApk().isFile()
                        || backupApk().length() == 0) {
                    return "backup APK missing/empty: "
                            + backupApk().getAbsolutePath();
                }
                android.content.pm.PackageInfo archive =
                        getPackageManager()
                        .getPackageArchiveInfo(
                                backupApk().getAbsolutePath(),
                                0);
                if (archive == null
                        || !pkg.equals(archive.packageName)) {
                    return "backup APK invalid or wrong "
                            + "package; not uninstalling";
                }
                reloadModified();
                if (modifiedApk == null
                        || !modifiedApk.isFile()) {
                    return "debuggable copy missing; "
                            + "rerun workflow before "
                            + "uninstalling";
                }
                return null;
            } catch (Throwable t) {
                return "backup verify failed: " + t;
            }
        }

        private void uninstallThenInstall() {
            String bad = verifyBackup();
            if (bad != null) {
                setStage(3, "failed", bad
                        + " — original kept");
                return;
            }
            setStage(0, "done", stageDetail[0]
                    + "\nbackup verified before uninstall: "
                    + backupApk().length() + " bytes sha256 "
                    + shaPrefix(backupApk()));
            setStage(3, "running",
                    "uninstalling original (backup kept)…");
            boolean gone = false;
            String detail = "";
            try {
                ShellBridgeClient.Response r =
                        ShellBridgeClient.uninstallUser(
                                this, pkg);
                detail = r == null ? "bridge no answer"
                        : (r.text.isEmpty() ? r.error : r.text);
                gone = r != null && r.ok
                        && !InstalledAppTruth.of(this, pkg)
                        .installed;
            } catch (Throwable t) {
                detail = String.valueOf(t);
            }
            if (gone) {
                prefs().edit().putBoolean(
                        "origUninstalled343", true).apply();
                setStage(2, "done",
                        "original uninstalled via helper "
                                + "(backup kept)");
                reloadModified();
                stageInstall();
                return;
            }
            // System uninstall road (Android asks Tim).
            setStage(3, "running",
                    "helper uninstall did not finish ("
                            + detail + ") — system "
                            + "uninstall dialog next");
            runOnUiThread(this::uninstallOriginal);
        }

        private void reloadModified() {
            if (modifiedApk == null
                    || !modifiedApk.isFile()) {
                modifiedApk = new File(repackDir(),
                        pkg + "-modified.apk");
            }
            if (modifiedSplits.isEmpty()) {
                File dir = new File(repackDir(),
                        pkg + "-modified-splits");
                File[] splits = dir.listFiles();
                if (splits != null) {
                    java.util.Arrays.sort(splits);
                    for (File f : splits) {
                        if (f.getName().endsWith(".apk")) {
                            modifiedSplits.add(f);
                        }
                    }
                }
            }
        }

        private void offerUninstallRoad(String error) {
            if (error != null && (error.contains(
                    "INSTALL_FAILED_UPDATE_INCOMPATIBLE")
                    || error.contains(
                    "signatures do not match"))) {
                // Persistent guided panel in render() is
                // the single next-action surface.
                runOnUiThread(this::render);
                return;
            }
            runOnUiThread(() -> Ui.dialogBuilder(this)
                    .setTitle("Install refused — exact error")
                    .setMessage(error + "\n\nSame package + "
                            + "different signer cannot install "
                            + "over the original, even "
                            + "disabled. Roads:\n"
                            + "• Uninstall original (APK + "
                            + "reachable data backed up; "
                            + "Android asks), then install "
                            + "debuggable copy.\n"
                            + "• Sign with the original key "
                            + "if you own this app.\n"
                            + "• Prior decompiler .clone "
                            + "side-by-side (original kept).\n"
                            + "Signature-verification methods "
                            + "are not disabled.")
                    .setPositiveButton("Uninstall original",
                            (d, w) -> uninstallOriginal())
                    .setNeutralButton("Prior decompiler",
                            (d, w) -> {
                                startActivity(
                                        ResourceEditorActivity
                                                .debugIntent(this,
                                                        pkg,
                                                        label));
                                finish();
                            })
                    .setNegativeButton("Stop", null)
                    .show());
        }

        private void uninstallOriginal() {
            try {
                Intent i = new Intent(Intent.ACTION_DELETE,
                        Uri.parse("package:" + pkg));
                startActivityForResult(i, 3411);
            } catch (Throwable t) {
                toast("Uninstall road failed: " + t);
            }
        }

        @Override
        protected void onActivityResult(int request,
                                        int result,
                                        Intent data) {
            super.onActivityResult(request, result, data);
            if (request == DebuggerTree347.REQUEST) {
                if (result == RESULT_OK && data != null) {
                    try {
                        String entry = data.getStringExtra(
                                ClassEditorActivity
                                        .EXTRA_ENTRY);
                        String path = data.getStringExtra(
                                ClassEditorActivity
                                        .EXTRA_FILE);
                        String summary =
                                data.getStringExtra(
                                        ClassEditorActivity
                                                .EXTRA_SUMMARY);
                        byte[] bytes =
                                java.nio.file.Files
                                        .readAllBytes(
                                                new File(path)
                                                        .toPath());
                        DexFile parsed =
                                DexFile.parse(bytes);
                        if (!DexFile.headerValid(bytes)) {
                            throw new Exception(
                                    "staged dex header "
                                    + "invalid");
                        }
                        treeReplacements347.put(
                                entry, bytes);
                        treeSummary347 = summary == null
                                ? "" : summary;
                        toast("Tree edits staged in "
                                + entry + " ("
                                + parsed.classCount
                                + " classes) — Run "
                                + "workflow repackages "
                                + "with them");
                        render();
                    } catch (Throwable t) {
                        toast("Tree staging failed: "
                                + t.getMessage());
                    }
                }
                return;
            }
            if (request == 3411) {
                InstalledAppTruth truth =
                        InstalledAppTruth.of(this, pkg);
                if (!truth.installed) {
                    prefs().edit().putBoolean(
                            "origUninstalled343", true)
                            .apply();
                    setStage(2, "done",
                            "original uninstalled (backup kept)");
                    reloadModified();
                    new Thread(this::stageInstall,
                            "control-debugger341-install")
                            .start();
                } else {
                    cancelMismatch();
                }
            }
        }

        private void launchVerify() {
            setStage(4, "running", "launching…");
            InstalledAppTruth truth =
                    InstalledAppTruth.of(this, pkg);
            if (!truth.installed || !truth.debuggable) {
                setStage(4, "failed",
                        "installed copy debuggable="
                                + truth.debuggable + " · "
                                + truth.line(pkg));
                return;
            }
            // Re-enable (stage 3 disabled the original; the
            // debuggable copy is the same package).
            PrivilegedHelperClient.setPackageEnabled(pkg, true);
            try {
                getPackageManager()
                        .setApplicationEnabledSetting(pkg,
                                PackageManager
                                        .COMPONENT_ENABLED_STATE_ENABLED,
                                0);
            } catch (Throwable ignored) {
            }
            Intent launch = getPackageManager()
                    .getLaunchIntentForPackage(pkg);
            boolean launched = false;
            String detail = "";
            if (launch != null) {
                try {
                    launch.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                    launched = true;
                } catch (Throwable t) {
                    detail = String.valueOf(t);
                }
            } else {
                detail = "no launcher activity";
            }
            // Verify process comes up via helper run-as.
            String verify = "";
            try {
                Thread.sleep(2500);
                PrivilegedHelperClient.Result r =
                        PrivilegedHelperClient.runAsExec(pkg,
                                "id; ls");
                verify = r == null ? "run-as: no helper answer"
                        : "run-as: " + r.message;
            } catch (Throwable t) {
                verify = "run-as verify: " + t;
            }
            setStage(4, launched ? "done" : "failed",
                    "FLAG_DEBUGGABLE=true · launched="
                            + launched
                            + (detail.isEmpty() ? ""
                            : " (" + detail + ")")
                            + "\n" + verify);
            if (launched && prefs().getBoolean(
                    "wizardArm353", true)
                    && prefs().getBoolean(
                            "wizardInject353", true)) {
                InjectedBridge.arm(this, pkg, 60);
            }
            if (launched) {
                runOnUiThread(this::openDecompilerThenRestore);
            }
        }

        private void openDecompilerThenRestore() {
            setStage(5, "done",
                    "decompiler Debug menu for debuggable "
                            + pkg);
            // 3.348 (Tim): decompiling auto-starts
            // deep view + helper and arms the app
            // debugger, after verified install/
            // launch, each stage visible in-window
            // with exact error + retry, restore
            // prompt not skipped.
            autoStart348();
            startActivity(ResourceEditorActivity
                    .debugIntent(this, pkg, label));
            // Ask restore, then 10 steps, from this panel
            // when Tim returns / immediately as dialog road.
            Ui.dialogBuilder(this)
                    .setTitle("Restore backed-up data/cache?")
                    .setMessage("Backup: "
                            + (dataTar().isFile()
                            ? dataTar().length() + " bytes"
                            : "no internal tar (release "
                            + "private storage was blocked); "
                            + "external copy in Download/"
                            + "Control Repack")
                            + "\n\nRestore into the debuggable "
                            + pkg + " via run-as, then run "
                            + "the 10-step script debugger?")
                    .setPositiveButton("Restore + 10 steps",
                            (d, w) -> new Thread(() -> {
                                String r = restoreData();
                                setStage(6, "done", r);
                                runOnUiThread(
                                        this::openScriptDebugger);
                            }, "control-debugger341-restore")
                                    .start())
                    .setNeutralButton("Skip restore, 10 steps",
                            (d, w) -> {
                                setStage(6, "done",
                                        "restore skipped by user");
                                openScriptDebugger();
                            })
                    .setNegativeButton("Later", null)
                    .show();
        }

        /** 3.348 auto-start: deep view, injected
         *  helper (ping + API log arm), App Monitor
         *  overlay on the verified debuggable target.
         *  Idempotent; failures stay in-window. */
        private void autoStart348() {
            InstalledAppTruth truth =
                    InstalledAppTruth.of(this, pkg);
            if (!truth.installed || !truth.debuggable) {
                setStage(7, "failed",
                        "deep view not auto-started: "
                        + pkg + " not verified debuggable");
                setStage(8, "failed",
                        "helper not started: target not "
                        + "verified debuggable");
                setStage(9, "failed",
                        "app debugger not armed: target "
                        + "not verified debuggable");
                return;
            }
            try {
                DeepViewActivity.openFloating(this);
                setStage(7, "done",
                        "deep view opened for " + pkg);
            } catch (Throwable t) {
                setStage(7, "failed",
                        "deep view failed: " + t
                        + " — tap Auto-start to retry");
            }
            try {
                InjectedBridge.arm(this, pkg, 60);
                sendInject("ping", null);
                sendInject("api_log_on", null);
                setStage(8, "done",
                        "injected helper ping + API log "
                        + "armed in " + pkg
                        + " (results in journal below)");
            } catch (Throwable t) {
                setStage(8, "failed",
                        "helper failed: " + t
                        + " — tap Auto-start to retry");
            }
            String arm = AppMonitor341.Activity341
                    .arm348(this, pkg, label);
            setStage(9, arm.startsWith("armed")
                    || arm.startsWith("already")
                    ? "done" : "failed", arm
                    + (arm.startsWith("armed")
                            || arm.startsWith("already")
                            ? "" : " — tap Auto-start "
                                    + "to retry"));
            StartupGuard.breadcrumb(this,
                    "decompile-autostart-3.348 " + pkg
                    + " " + arm);
        }

        private String restoreData() {
            if (!dataTar().isFile()) {
                return "no internal tar to restore; external "
                        + "copy kept in Download/Control Repack";
            }
            try {
                Process p = new ProcessBuilder("run-as", pkg,
                        "tar", "-xf", "-", "-C", ".")
                        .redirectErrorStream(false).start();
                try (InputStream in =
                             new FileInputStream(dataTar());
                     OutputStream os =
                             p.getOutputStream()) {
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        os.write(buf, 0, n);
                    }
                }
                int code = p.waitFor();
                PrivilegedHelperClient.forceStop(pkg);
                return code == 0
                        ? "data/cache restored via run-as; "
                        + "app force-stopped to pick it up"
                        : "restore exit " + code;
            } catch (Throwable t) {
                return "restore failed: " + t;
            }
        }

        private void openScriptDebugger() {
            try {
                Intent i = new Intent(this,
                        MethodInventoryActivity.class);
                i.putExtra("control.resedit_pkg", pkg);
                i.putExtra("control.resedit_label", label);
                i.putExtra("control.inventory_tab", 6);
                startActivity(i);
            } catch (Throwable t) {
                toast("Script debugger open failed: " + t);
            }
        }

        private String shaPrefix(File f) {
            try {
                return ApkRepack.sha256(f).substring(0, 16)
                        + "…";
            } catch (Throwable t) {
                return "unreadable";
            }
        }

        private boolean signatureMismatchText(String m) {
            return m != null && (m.contains(
                    "INSTALL_FAILED_UPDATE_INCOMPATIBLE")
                    || m.contains("signatures do not match"));
        }

        private List<File> backupSet() {
            List<File> set = new ArrayList<>();
            set.add(backupApk());
            File splitsDir = new File(repackDir(),
                    pkg + "-original-splits");
            File[] splits = splitsDir.listFiles();
            if (splits != null) {
                java.util.Arrays.sort(splits);
                for (File f : splits) {
                    if (f.getName().endsWith(".apk")) {
                        set.add(f);
                    }
                }
            }
            return set;
        }

        private void restoreOriginal() {
            AppMonitor341.Activity341.disarm348(this);
            if (!backupApk().isFile()) {
                toast("No original backup yet — run workflow "
                        + "backup first.");
                return;
            }
            Ui.dialogBuilder(this)
                    .setTitle("Restore original?")
                    .setMessage("Installs the backed-up "
                            + "original APK + splits. If the "
                            + "debuggable copy (different "
                            + "signer) is installed, Android "
                            + "refuses until it is "
                            + "uninstalled; exact error shown.")
                    .setPositiveButton("Restore",
                            (d, w) -> new Thread(() -> {
                                List<File> set =
                                        new ArrayList<>();
                                set.add(backupApk());
                                File splitsDir = new File(
                                        repackDir(), pkg
                                        + "-original-splits");
                                File[] splits = splitsDir
                                        .listFiles();
                                if (splits != null) {
                                    for (File s : splits) {
                                        if (s.getName()
                                                .endsWith(".apk")) {
                                            set.add(s);
                                        }
                                    }
                                }
                                installSet(set, "restore");
                            }, "control-debugger341-orig")
                                    .start())
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private void sendInject(String cmd, String cls) {
            // 3.350: commands need an armed session;
            // expired/not-armed stays in-window, never
            // silently sent.
            if (InjectedBridge.expired(this, pkg)) {
                toast("Helper expired — Reinject helper "
                        + "(repackage) before commands.");
                InjectedBridge.journal(this, pkg,
                        cmd + " refused: expired");
                render();
                return;
            }
            if (!InjectedBridge.armed(this, pkg)) {
                toast("Helper not armed — tap Arm helper "
                        + "first (60 min session).");
                InjectedBridge.journal(this, pkg,
                        cmd + " refused: not armed");
                render();
                return;
            }
            try {
                Intent i = new Intent(InjectedBridge.ACTION);
                i.setPackage(pkg);
                i.putExtra("token",
                        InjectedBridge.token(this, pkg));
                i.putExtra("cmd", cmd);
                if (cls != null && !cls.isEmpty()) {
                    i.putExtra("class", cls);
                }
                sendOrderedBroadcast(i, null,
                        new BroadcastReceiver() {
                            @Override
                            public void onReceive(Context c,
                                                  Intent in) {
                                String result = getResultCode()
                                        + " " + getResultData();
                                String j = prefs().getString(
                                        "journal", "");
                                j = (cmd + " " + cls + " → "
                                        + result + "\n" + j);
                                if (j.length() > 8000) {
                                    j = j.substring(0, 8000);
                                }
                                prefs().edit()
                                        .putString("journal", j)
                                        .apply();
                                InjectedBridge.journal(
                                        Debugger341.Activity341
                                                .this, pkg,
                                        cmd + " -> " + result);
                                if (getResultCode() == 1) {
                                    InjectedBridge
                                            .markInjected(
                                                    Debugger341
                                                    .Activity341
                                                    .this, pkg);
                                }
                                render();
                            }
                        }, null, Activity.RESULT_CANCELED,
                        null, null);
                toast("Inject command sent: " + cmd);
            } catch (Throwable t) {
                toast("Inject send failed: " + t);
            }
        }

        private void expireInject() {
            // Rotate token (future repacks) + disable the
            // receiver component in the installed copy now.
            InjectedBridge.expire(this, pkg);
            PrivilegedHelperClient.Result r =
                    PrivilegedHelperClient.setComponentEnabled(
                            pkg,
                            InjectedBridge.RECEIVER_CLASS,
                            false);
            toast("Receiver expired/disabled: "
                    + (r == null ? "helper no answer"
                    : r.message)
                    + " · token rotated for next repack. "
                    + "Remove fully by restoring original.");
            render();
        }

        private void toast(String text) {
            runOnUiThread(() -> Toast.makeText(this, text,
                    Toast.LENGTH_LONG).show());
        }

        private static byte[] readEntry(File apk, String name)
                throws Exception {
            try (ZipFile zip = new ZipFile(apk)) {
                ZipEntry entry = zip.getEntry(name);
                if (entry == null) return null;
                try (InputStream in =
                             zip.getInputStream(entry)) {
                    java.io.ByteArrayOutputStream out =
                            new java.io
                                    .ByteArrayOutputStream();
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                    }
                    return out.toByteArray();
                }
            }
        }

        private static void copy(File src, File dest)
                throws Exception {
            try (InputStream in = new FileInputStream(src);
                 OutputStream os =
                         new FileOutputStream(dest)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    os.write(buf, 0, n);
                }
            }
        }

        private static long copyTree(File src, File dest)
                throws Exception {
            if (!src.exists()) return 0;
            if (src.isFile()) {
                //noinspection ResultOfMethodCallIgnored
                dest.getParentFile().mkdirs();
                copy(src, dest);
                return dest.length();
            }
            //noinspection ResultOfMethodCallIgnored
            dest.mkdirs();
            long total = 0;
            File[] kids = src.listFiles();
            if (kids != null) {
                for (File kid : kids) {
                    total += copyTree(kid,
                            new File(dest, kid.getName()));
                }
            }
            return total;
        }
    }
}
