/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.StatFs;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import org.apache.commons.lang3.StringUtils;

public class SettingsRomActivity extends ThemedActivity {
    private static final String DSU_ACTION = "android.os.image.action.START_INSTALL";
    private static final String DSU_ACTIVITY = "com.android.dynsystem.VerificationActivity";
    private static final String DSU_PACKAGE = "com.android.dynsystem";
    private static final String ROOTED_GSI_COMMANDS = "# Put the rooted GSI in Download first, gzipped as system_raw.gz\nadb push system_raw.gz /storage/emulated/0/Download/\nadb shell am start-activity \\\n  -n com.android.dynsystem/com.android.dynsystem.VerificationActivity \\\n  -a android.os.image.action.START_INSTALL \\\n  -d file:///storage/emulated/0/Download/system_raw.gz \\\n  --el KEY_SYSTEM_SIZE <system_raw.img bytes> \\\n  --el KEY_USERDATA_SIZE 8589934592 \\\n  --ez KEY_ENABLE_WHEN_COMPLETED true";
    private TextView status;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "ROM management"));
        linearLayoutColumn.addView(Ui.body(this, "DSU (Dynamic System Updates) can boot a GSI temporarily without replacing the installed ROM. A rooted GSI is loaded the same way, but Android only accepts it when the device supports DSU and its bootloader / verified boot policy allows that image. Control does not unlock the bootloader, flash partitions, or root the phone."));
        this.status = Ui.text(this, "", 14.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 12, 0, 0, this));
        Button button = Ui.button(this, "Check DSU status", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsRomActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsRomActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Open Developer options", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsRomActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsRomActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Try DSU loader", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsRomActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsRomActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "Load a rooted GSI with adb DSU"), Ui.wrap(0, 18, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Use a rooted GSI built for this device family and gzipped as system_raw.gz. Replace <system_raw.img bytes> with the uncompressed system image size. On a locked-bootloader phone, Android will reject an unsigned/rooted image; DSU does not bypass that check."));
        TextView textViewText = Ui.text(this, ROOTED_GSI_COMMANDS, 12.0f, Ui.TEXT);
        textViewText.setTextIsSelectable(true);
        linearLayoutColumn.addView(textViewText, Ui.wrap(0, 8, 0, 0, this));
        Button button4 = Ui.button(this, "Copy adb DSU commands", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsRomActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsRomActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutColumn.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        refreshStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        refreshStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        try {
            startActivity(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"));
        } catch (Exception e) {
            Toast.makeText(this, "Developer options are not available on this device.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(DSU_PACKAGE, DSU_ACTIVITY));
        intent.setAction(DSU_ACTION);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "DSU loader did not open. Use Developer options or the adb DSU commands below.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
        if (clipboardManager != null) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("adb DSU rooted GSI", ROOTED_GSI_COMMANDS));
            Toast.makeText(this, "adb DSU commands copied.", 0).show();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void refreshStatus() {
        String str;
        if (this.status == null) {
            return;
        }
        boolean zPackagePresent = packagePresent(DSU_PACKAGE);
        long jFreeStorageGb = freeStorageGb();
        TextView textView = this.status;
        String str2 = Build.MANUFACTURER;
        String str3 = Build.MODEL;
        String str4 = Build.VERSION.RELEASE;
        int i = Build.VERSION.SDK_INT;
        String strSafe = safe(Build.BOOTLOADER);
        if (zPackagePresent) {
            str = "present (com.android.dynsystem)";
        } else {
            str = "not found on this device";
        }
        textView.setText("Device: " + str2 + StringUtils.SPACE + str3 + "\nAndroid: " + str4 + " (API " + i + ")\nBootloader: " + strSafe + "\nDSU loader: " + str + "\nFree storage: " + jFreeStorageGb + " GB\nRooted GSI: needs DSU support plus a bootloader / verified-boot policy that accepts the image.");
    }

    private boolean packagePresent(String str) {
        try {
            getPackageManager().getPackageInfo(str, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private long freeStorageGb() {
        try {
            File externalFilesDir = getExternalFilesDir(null);
            if (externalFilesDir == null) {
                externalFilesDir = getFilesDir();
            }
            return new StatFs(externalFilesDir.getAbsolutePath()).getAvailableBytes() / 1073741824;
        } catch (Exception e) {
            return 0L;
        }
    }

    private static String safe(String str) {
        return (str == null || str.length() == 0) ? "unknown" : str;
    }
}
