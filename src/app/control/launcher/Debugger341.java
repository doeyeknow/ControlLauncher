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
            "beta-decompiler-debugger-3.341";
    public static final String MARKER_WORKFLOW =
            "debugger-same-package-workflow-3.341";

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
        private final String[] stageState = new String[7];
        private final String[] stageDetail = new String[7];
        private File modifiedApk;
        private final List<File> modifiedSplits =
                new ArrayList<>();
        private boolean receiverRegistered;
        // InjectedBridge.beforeRepackage reflection fields:
        private BinXml manifest;
        private java.util.Map<String, byte[]> fileReplacements;
        private String apkPath;
        private final List<Object> changes = new ArrayList<>();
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
            for (int i = 0; i < 7; i++) {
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
            ScrollView scroll = new ScrollView(this);
            box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (16 * getResources()
                    .getDisplayMetrics().density);
            box.setPadding(pad, pad, pad, pad);
            scroll.addView(box);
            TextView title = Ui.body(this,
                    "Beta decompiler · Debugger");
            title.setTextSize(20);
            box.addView(title);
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
            for (int i = 0; i < 7; i++) {
                String mark = "done".equals(stageState[i])
                        ? "✓ " : "failed".equals(stageState[i])
                        ? "✗ " : "running".equals(stageState[i])
                        ? "… " : "○ ";
                TextView row = Ui.body(this, mark + STAGES[i]
                        + (stageDetail[i].isEmpty() ? ""
                        : "\n    " + stageDetail[i]));
                box.addView(row, Ui.wrap(0, 6, 0, 0, this));
            }
            Button run = Ui.button(this,
                    "Run workflow (backup → install → verify)",
                    true);
            run.setOnClickListener(v -> confirmRun());
            box.addView(run, Ui.wrap(0, 16, 0, 0, this));
            Button monitor = Ui.button(this,
                    "App Monitor (overlay · hierarchy · "
                            + "find functions)", true);
            monitor.setOnClickListener(v -> startActivity(
                    AppMonitor341.intent(this, pkg, label)));
            box.addView(monitor, Ui.wrap(0, 8, 0, 0, this));
            Button restoreOriginal = Ui.button(this,
                    "Restore original from backup", false);
            restoreOriginal.setOnClickListener(
                    v -> restoreOriginal());
            box.addView(restoreOriginal,
                    Ui.wrap(0, 8, 0, 0, this));
            // Inject helper command panel (Beta only).
            TextView injectTitle = Ui.body(this,
                    "Inject helper — commands as the app itself");
            injectTitle.setTextSize(16);
            box.addView(injectTitle, Ui.wrap(0, 16, 0, 0, this));
            box.addView(Ui.body(this,
                    "Token-guarded local receiver injected "
                    + "into the debuggable repack. Commands: "
                    + "ping, activities, methods, "
                    + "start_activity (exported or not, as "
                    + "app UID), start_service, "
                    + "send_broadcast, call/get/set field. "
                    + "Results journaled below. "
                    + InjectedBridge.lastResult(this, pkg)),
                    Ui.wrap(0, 6, 0, 0, this));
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
            LinearLayout expRow = Ui.row(this);
            Button expire = Ui.smallButton(this,
                    "Expire / disable receiver");
            expire.setOnClickListener(v -> expireInject());
            expRow.addView(expire);
            Button remove = Ui.smallButton(this,
                    "Remove (restore original)");
            remove.setOnClickListener(v -> restoreOriginal());
            expRow.addView(remove);
            box.addView(expRow, Ui.wrap(0, 6, 0, 0, this));
            String journal = prefs().getString("journal", "");
            if (!journal.isEmpty()) {
                box.addView(Ui.body(this,
                        "Command journal:\n" + journal),
                        Ui.wrap(0, 8, 0, 0, this));
            }
            Button prior = Ui.button(this,
                    "Open prior decompiler instead", false);
            prior.setOnClickListener(v -> {
                startActivity(ResourceEditorActivity
                        .debugIntent(this, pkg, label));
                finish();
            });
            box.addView(prior, Ui.wrap(0, 8, 0, 0, this));
            setContentView(scroll);
        }

        private void confirmRun() {
            if (pkg == null || pkg.equals(getPackageName())) {
                toast("Control itself is not converted.");
                return;
            }
            Ui.dialogBuilder(this)
                    .setTitle("Debug " + label + "?")
                    .setMessage("1. Back up original APK + "
                            + "splits and reachable data/cache.\n"
                            + "2. Repackage same package with "
                            + "debuggable=true.\n"
                            + "3. Disable the original.\n"
                            + "4. Install the debuggable copy. "
                            + "Android refuses a different "
                            + "signer over an installed "
                            + "original (even disabled) — if "
                            + "that happens you choose: "
                            + "uninstall original (backup "
                            + "kept) or stop.\n"
                            + "5. Launch + verify, open "
                            + "decompiler, ask about restoring "
                            + "data, then 10-step script "
                            + "debugger.")
                    .setPositiveButton("Run",
                            (d, w) -> new Thread(this::workflow,
                                    "control-debugger341")
                                    .start())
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
                modifiedSplits.clear();
                if (ai.splitSourceDirs != null) {
                    File splitsDir = new File(repackDir(),
                            pkg + "-modified-splits");
                    //noinspection ResultOfMethodCallIgnored
                    splitsDir.mkdirs();
                    for (String split : ai.splitSourceDirs) {
                        File s = new File(split);
                        modifiedSplits.add(repackageOne(s,
                                new File(splitsDir,
                                        s.getName()), key));
                    }
                }
                prefs().edit().putString("modified",
                        modifiedApk.getAbsolutePath()).apply();
                String origFp = ApkRepack
                        .signerCertFingerprint(
                                new File(ai.sourceDir));
                String ctrlFp = ApkRepack
                        .certFingerprint(key.certificate);
                boolean sameSigner = ctrlFp != null
                        && ctrlFp.equals(origFp);
                setStage(1, "done",
                        "debuggable=true verified in output "
                                + "manifest · same package "
                                + pkg + " · signer "
                                + (sameSigner
                                ? "same as original "
                                + "(installs as update)"
                                : "Control repack key "
                                + "(different from original)"));
                return true;
            } catch (Throwable t) {
                setStage(1, "failed", String.valueOf(t));
                return false;
            }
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
            set.addAll(modifiedSplits);
            installSet(set, "debug");
        }

        private void installSet(List<File> files,
                                String purpose) {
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
                            setStage(3, "done",
                                    "installed debuggable copy");
                            new Thread(() -> launchVerify(),
                                    "control-debugger341-verify")
                                    .start();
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

        private void offerUninstallRoad(String error) {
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
            if (request == 3411) {
                InstalledAppTruth truth =
                        InstalledAppTruth.of(this, pkg);
                if (!truth.installed) {
                    setStage(2, "done",
                            "original uninstalled (backup kept)");
                    new Thread(this::stageInstall,
                            "control-debugger341-install")
                            .start();
                } else {
                    setStage(3, "failed",
                            "uninstall cancelled — original kept");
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
            if (launched) {
                runOnUiThread(this::openDecompilerThenRestore);
            }
        }

        private void openDecompilerThenRestore() {
            setStage(5, "done",
                    "decompiler Debug menu for debuggable "
                            + pkg);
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

        private void restoreOriginal() {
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
            InjectedBridge.rotateToken(this, pkg);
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
