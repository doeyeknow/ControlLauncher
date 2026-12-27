package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/**
 * Rescue screen (3.167). Exported, minimal dependencies:
 * plain android.app.Activity, programmatic views, no
 * ThemedActivity/Ui, no page constructors, no Profile load
 * until the export button is tapped (reflection). If the
 * home screen crash-loops, this must still open:
 *
 *   adb shell am start -n app.control.launcher/.RescueActivity
 *
 * or long-press the Control icon -> "Rescue".
 *
 * Shows version, startup breadcrumb tail and the last
 * CrashGuard report (read, not deleted). Actions: export
 * profile (encrypted only -- the plaintext profile.json
 * holds the identity key and is never shared), copy/share
 * the rescue report, disable autostart flags, quarantine
 * walkie.json, reset control_prefs only (with backup),
 * open home. Every action is catch-Throwable and reports
 * its exact result in the status line.
 */
public final class RescueActivity extends Activity {

    private static final int REQ_EXPORT = 1671;

    private TextView status;
    private TextView reportView;
    private byte[] pendingExport;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            StartupGuard.breadcrumb(this, "rescue-open");
            buildUi();
            refreshReport();
        } catch (Throwable t) {
            try {
                TextView tv = new TextView(this);
                tv.setText("Control Rescue failed to build: "
                        + t + "\n\nTry: adb shell am start -n "
                        + "app.control.launcher/.RescueActivity");
                tv.setTextSize(16);
                tv.setPadding(48, 48, 48, 48);
                setContentView(tv);
            } catch (Throwable ignored) {}
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(16, 18, 24));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        col.setPadding(pad, pad, pad, pad);
        scroll.addView(col);

        col.addView(text("Control Rescue", 26, Color.WHITE));
        col.addView(text(versionLine(), 15,
                Color.rgb(160, 200, 255)));
        col.addView(text(
                "If home crash-loops, use this screen. "
                + "Nothing here deletes your profile. "
                + "Export is encrypted-only: the raw profile "
                + "holds your identity key and is never shared.",
                14, Color.rgb(200, 205, 215)));

        status = text("", 14, Color.rgb(140, 255, 170));
        col.addView(status);

        col.addView(button("Export profile (encrypted file)",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        askPassphrase();
                    }
                }));
        col.addView(button("Copy rescue report",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        copyReport();
                    }
                }));
        col.addView(button("Share rescue report",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        shareReport();
                    }
                }));
        col.addView(button("Turn off display lock",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        setStatus(DisplayLockGuard311
                                .turnOffDisplayLock311(
                                        RescueActivity.this));
                        refreshReport();
                    }
                }));
        col.addView(button("Unsuspend all apps",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        DisplayLockGuard311
                                .unsuspendAll311(
                                        RescueActivity.this);
                    }
                }));
        col.addView(button("Disable autostart flags",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        setStatus(RescueGuards
                                .disableAutostartFlags(
                                        RescueActivity.this));
                        refreshReport();
                    }
                }));
        col.addView(button("Quarantine walkie.json",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirm("Quarantine walkie.json?",
                                "Moves walkie.json aside (kept, "
                                + "not deleted) and clears the "
                                + "in-memory walkie store. Walkie "
                                + "threads/outbox start empty.",
                                new Runnable() {
                                    @Override public void run() {
                                        setStatus(RescueGuards
                                                .quarantineWalkie(
                                                RescueActivity.this));
                                        refreshReport();
                                    }
                                });
                    }
                }));
        col.addView(button("Reset prefs only (with backup)",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirm("Reset control_prefs only?",
                                "Backs up control_prefs.xml to "
                                + "files/rescue/, then clears "
                                + "settings prefs. Profile, "
                                + "contacts, identity and walkie "
                                + "data are untouched. First-run "
                                + "defaults apply next home load.",
                                new Runnable() {
                                    @Override public void run() {
                                        setStatus(RescueGuards
                                                .resetPrefsOnly(
                                                RescueActivity.this));
                                        refreshReport();
                                    }
                                });
                    }
                }));
        col.addView(button("Open home",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        openHome();
                    }
                }));
        col.addView(button("Open home (force)",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        openHomeForce();
                    }
                }));
        col.addView(button("Re-enable MainActivity",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        reenableMain();
                    }
                }));

        col.addView(text("Rescue report", 18, Color.WHITE));
        reportView = text("", 12, Color.rgb(210, 215, 225));
        reportView.setTextIsSelectable(true);
        col.addView(reportView);

        setContentView(scroll);
    }

    private String versionLine() {
        try {
            PackageInfo pi = getPackageManager()
                    .getPackageInfo(getPackageName(), 0);
            long code = android.os.Build.VERSION.SDK_INT >= 28
                    ? pi.getLongVersionCode() : pi.versionCode;
            return "Control " + pi.versionName
                    + " (" + code + ")  " + getPackageName();
        } catch (Throwable t) {
            return "Control (version unknown: " + t + ")";
        }
    }

    private String report() {
        StringBuilder sb = new StringBuilder();
        sb.append(versionLine()).append("\n\n");
        sb.append(componentStateLine()).append("\n\n");
        sb.append(AppMask.statusLine(this)).append("\n");
        sb.append(HomeScene280
                .holidayDiagnosticLine292(this))
                .append("\n");
        sb.append(RingZoom
                .searchDiagnosticLine292(this))
                .append("\n");
        sb.append(RingZoom.calibrationStatusLine(this)).append("\n");
        sb.append(DisplayLockGuard311
                .diagnostics311(this)).append("\n\n");
        sb.append(CameraModule313
                .diagnostics(this))
                .append("\n\n");
        String crumbs = StartupGuard.breadcrumbTail(this);
        sb.append("Startup breadcrumbs (tail):\n")
          .append(crumbs.isEmpty() ? "(none)\n" : crumbs)
          .append("\n");
        String crash = RescueGuards.tailFile(this,
                CrashGuard.FILE_NAME, 16384);
        sb.append("crash-guard-last.txt:\n")
          .append(crash.isEmpty() ? "(none)\n" : crash)
          .append("\n");
        String quarantine = RescueGuards.tailFile(this,
                RescueGuards.QUARANTINE_LOG, 4096);
        if (!quarantine.isEmpty()) {
            sb.append("prefs-quarantine.log (tail):\n")
              .append(quarantine).append("\n");
        }
        return sb.toString();
    }

    private void refreshReport() {
        try {
            if (reportView != null) reportView.setText(report());
        } catch (Throwable t) {
            setStatus("Report failed: " + t);
        }
    }

    private void setStatus(String msg) {
        try {
            if (status != null) status.setText(msg);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {}
    }

    private void copyReport() {
        try {
            ClipboardManager cm = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) {
                setStatus("No clipboard service.");
                return;
            }
            cm.setPrimaryClip(ClipData.newPlainText(
                    "Control rescue report", report()));
            setStatus("Rescue report copied. Paste it to Ziggy.");
        } catch (Throwable t) {
            setStatus("Copy failed: " + t);
        }
    }

    private void shareReport() {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT,
                    "Control rescue report");
            send.putExtra(Intent.EXTRA_TEXT, report());
            startActivity(Intent.createChooser(send,
                    "Share rescue report"));
        } catch (Throwable t) {
            setStatus("Share failed: " + t);
        }
    }

    private ComponentName mainComponent() {
        return new ComponentName(getPackageName(),
                "app.control.launcher.MainActivity");
    }

    private String componentStateLine() {
        try {
            PackageManager pm = getPackageManager();
            int state = pm.getComponentEnabledSetting(
                    mainComponent());
            String name;
            switch (state) {
                case PackageManager
                        .COMPONENT_ENABLED_STATE_DEFAULT:
                    name = "DEFAULT (manifest: enabled)";
                    break;
                case PackageManager
                        .COMPONENT_ENABLED_STATE_ENABLED:
                    name = "ENABLED";
                    break;
                case PackageManager
                        .COMPONENT_ENABLED_STATE_DISABLED:
                    name = "DISABLED — home will not launch!";
                    break;
                case PackageManager
                        .COMPONENT_ENABLED_STATE_DISABLED_USER:
                    name = "DISABLED_USER — home will not "
                            + "launch!";
                    break;
                case PackageManager
                        .COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED:
                    name = "DISABLED_UNTIL_USED";
                    break;
                default:
                    name = "unknown(" + state + ")";
            }
            boolean appEnabled = true;
            try {
                appEnabled = pm.getApplicationInfo(
                        getPackageName(), 0).enabled;
            } catch (Throwable ignored) {}
            Intent homeIntent = new Intent(
                    Intent.ACTION_MAIN);
            homeIntent.addCategory(Intent.CATEGORY_HOME);
            ComponentName resolved = null;
            try {
                android.content.pm.ResolveInfo ri =
                        pm.resolveActivity(homeIntent,
                                PackageManager.MATCH_DEFAULT_ONLY);
                if (ri != null && ri.activityInfo != null) {
                    resolved = new ComponentName(
                            ri.activityInfo.packageName,
                            ri.activityInfo.name);
                }
            } catch (Throwable ignored) {}
            return "MainActivity component state: " + name
                    + "; app enabled=" + appEnabled
                    + "; default HOME resolves to: "
                    + resolved;
        } catch (Throwable t) {
            return "MainActivity component state: "
                    + "check failed: " + t;
        }
    }

    private void reenableMain() {
        try {
            getPackageManager().setComponentEnabledSetting(
                    mainComponent(),
                    PackageManager
                            .COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
            StartupGuard.breadcrumb(this,
                    "rescue: MainActivity re-enabled");
            setStatus("MainActivity re-enabled. "
                    + componentStateLine());
            refreshReport();
        } catch (Throwable t) {
            setStatus("Re-enable failed: " + t);
        }
    }

    private void openHomeForce() {
        try {
            StartupGuard.breadcrumb(this,
                    "rescue: open-home-force");
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.setComponent(mainComponent());
            home.addCategory(Intent.CATEGORY_HOME);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(home);
            setStatus("Force-open sent. "
                    + componentStateLine());
        } catch (Throwable t) {
            setStatus("Open home (force) failed: " + t
                    + ". " + componentStateLine());
            refreshReport();
        }
    }

    private void openHome() {
        try {
            Intent home = new Intent();
            home.setComponent(new ComponentName(
                    getPackageName(),
                    "app.control.launcher.MainActivity"));
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(home);
        } catch (Throwable t) {
            setStatus("Open home failed: " + t);
        }
    }

    // ---- encrypted profile export (reflection, lazy) ----

    private void askPassphrase() {
        try {
            final EditText field = new EditText(this);
            field.setHint("Passphrase (6+ characters)");
            field.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            new AlertDialog.Builder(this)
                    .setTitle("Export profile (encrypted)")
                    .setMessage("Same encrypted format as "
                            + "Settings -> Profile -> Export. "
                            + "Import asks for this passphrase. "
                            + "Anyone holding the file + "
                            + "passphrase becomes you: guard it.")
                    .setView(field)
                    .setPositiveButton("Encrypt + save file",
                            new DialogInterface.OnClickListener() {
                                @Override public void onClick(
                                        DialogInterface d, int w) {
                                    encryptAndSave(field.getText()
                                            .toString());
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Throwable t) {
            setStatus("Export dialog failed: " + t);
        }
    }

    private void encryptAndSave(final String passphrase) {
        if (passphrase == null || passphrase.length() < 6) {
            setStatus("Use a passphrase of at least 6 characters.");
            return;
        }
        setStatus("Encrypting profile...");
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Class<?> profile = Class.forName(
                            "app.control.launcher.Profile");
                    Method snapshot = profile.getMethod(
                            "snapshot", Context.class);
                    Object json = snapshot.invoke(null,
                            RescueActivity.this);
                    Class<?> crypto = Class.forName(
                            "app.control.launcher.ProfileCrypto");
                    Method encrypt = crypto.getMethod(
                            "encryptWithPassphrase",
                            String.class, char[].class);
                    Object envelope = encrypt.invoke(null,
                            String.valueOf(json),
                            passphrase.toCharArray());
                    pendingExport = String.valueOf(envelope)
                            .getBytes(StandardCharsets.UTF_8);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            createDocument();
                        }
                    });
                } catch (Throwable t) {
                    final Throwable cause = t.getCause() == null
                            ? t : t.getCause();
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            setStatus("Export failed: " + cause);
                        }
                    });
                }
            }
        }).start();
    }

    private void createDocument() {
        try {
            Intent create = new Intent(
                    Intent.ACTION_CREATE_DOCUMENT);
            create.addCategory(Intent.CATEGORY_OPENABLE);
            create.setType("application/json");
            create.putExtra(Intent.EXTRA_TITLE,
                    "control-profile-encrypted.json");
            startActivityForResult(create, REQ_EXPORT);
        } catch (Throwable t) {
            setStatus("No file picker available: " + t
                    + ". Encrypted export not saved.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode,
                                    int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_EXPORT) return;
        try {
            if (resultCode != RESULT_OK || data == null
                    || data.getData() == null) {
                setStatus("Export cancelled; nothing saved.");
                pendingExport = null;
                return;
            }
            Uri uri = data.getData();
            OutputStream out = getContentResolver()
                    .openOutputStream(uri);
            if (out == null) {
                setStatus("Export failed: cannot open " + uri);
                return;
            }
            try {
                out.write(pendingExport);
            } finally { out.close(); }
            setStatus("Encrypted profile saved ("
                    + pendingExport.length + " bytes) to "
                    + uri + ". Keep the passphrase with it "
                    + "in your head, not in the filename.");
            pendingExport = null;
            StartupGuard.breadcrumb(this,
                    "rescue: profile exported");
        } catch (Throwable t) {
            setStatus("Export save failed: " + t);
        }
    }

    // ---- small view helpers (no Ui dependency) ----

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics()
                .density + 0.5f);
    }

    private TextView text(String s, int sp, int color) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(6), 0, dp(6));
        tv.setLayoutParams(lp);
        return tv;
    }

    private Button button(String label,
                          View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        b.setOnClickListener(listener);
        return b;
    }

    private void confirm(String title, String message,
                         final Runnable action) {
        try {
            new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("Do it",
                            new DialogInterface.OnClickListener() {
                                @Override public void onClick(
                                        DialogInterface d, int w) {
                                    action.run();
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Throwable t) {
            setStatus("Confirm dialog failed: " + t);
        }
    }
}
