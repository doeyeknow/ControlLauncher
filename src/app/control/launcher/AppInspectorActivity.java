/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;

public class AppInspectorActivity extends ThemedActivity {
    private static final int ACT_APP_INFO = 9;
    private static final int ACT_BACK_CLASSES = 12;
    private static final int ACT_EXTRACT_APK = 8;
    private static final int ACT_EXTRACT_ENTRY = 4;
    private static final int ACT_HELPER_DB = 13;
    private static final int ACT_LAUNCH_ACTIVITY = 2;
    private static final int ACT_NONE = 0;
    private static final int ACT_OPEN_ACTIVITIES = 1;
    private static final int ACT_OPEN_CLASS = 10;
    private static final int ACT_OPEN_DB = 5;
    private static final int ACT_OPEN_DB_ENTRY = 6;
    private static final int ACT_OPEN_FILES = 7;
    private static final int ACT_OPEN_METHOD = 11;
    private static final int ACT_PREVIEW_ENTRY = 3;
    public static final String EXTRA_LABEL = "control.inspector_label";
    public static final String EXTRA_MODE = "control.inspector_mode";
    public static final String EXTRA_PKG = "control.inspector_pkg";
    public static final String MODE_ACTIVITIES = "activities";
    public static final String MODE_ASSETS = "assets";
    public static final String MODE_DATABASES = "databases";
    public static final String MODE_DECOMPILE = "decompile";
    public static final String MODE_EXTRACT = "extract";
    public static final String MODE_FILES = "files";
    public static final String MODE_PERMISSIONS = "permissions";
    private boolean destroyed;
    private String drillApkPath;
    private String drillClass;
    private String drillDexName;
    private int generation;
    private String label;
    private LinearLayout listBox;
    private String pkg;
    private TextView status;

    public static Intent intent(Context context, String str, String str2, String str3) {
        Intent intent = new Intent(context, (Class<?>) AppInspectorActivity.class);
        intent.putExtra(EXTRA_PKG, str);
        intent.putExtra(EXTRA_LABEL, str2);
        intent.putExtra(EXTRA_MODE, str3);
        return intent;
    }

    public static void openFloating(Context context, Intent intent) {
        InstalledApps.startFloatingWindow(context, intent);
    }

    public static boolean isInspectorIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !AppInspectorActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Row {
        final int action;
        final String arg1;
        final String arg2;
        final String body;
        final String title;

        Row(String str, String str2) {
            this(str, str2, 0, null, null);
        }

        Row(String str, String str2, int i, String str3, String str4) {
            this.title = str;
            this.body = str2;
            this.action = i;
            this.arg1 = str3;
            this.arg2 = str4;
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.pkg = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PKG);
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_LABEL);
        String stringExtra2 = getIntent() != null ? getIntent().getStringExtra(EXTRA_MODE) : null;
        if (stringExtra2 == null || stringExtra2.isEmpty()) {
            stringExtra2 = MODE_DECOMPILE;
        }
        if (stringExtra == null || stringExtra.isEmpty()) {
            stringExtra = this.pkg == null ? "App inspector" : InstalledApps.label(this, this.pkg);
        }
        this.label = stringExtra;
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        if (this.pkg == null || this.pkg.isEmpty()) {
            linearLayoutColumn.addView(Ui.screenTitle(this, "App inspector"));
            linearLayoutColumn.addView(Ui.body(this, "No app was given to inspect."));
            return;
        }
        LinearLayout linearLayoutRow = Ui.row(this);
        ImageView imageView = new ImageView(this);
        imageView.setImageDrawable(InstalledApps.iconFor(this, this.pkg));
        int iDp2 = Ui.dp(this, 46.0f);
        linearLayoutRow.addView(imageView, new LinearLayout.LayoutParams(iDp2, iDp2));
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn2.setPadding(Ui.dp(this, 12.0f), 0, 0, 0);
        TextView textViewText = Ui.text(this, this.label, 20.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutColumn2.addView(textViewText);
        TextView textViewText2 = Ui.text(this, this.pkg, 13.0f, Ui.DIM);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn2.addView(textViewText2);
        linearLayoutRow.addView(linearLayoutColumn2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.setGravity(16);
        linearLayoutColumn.addView(linearLayoutRow);
        // 3.352: Inject helper first under the app
        // header, before mode rows, live status.
        LinearLayout linearLayoutRow5 = Ui.row(this);
        Button buttonInject350 = Ui.smallButton(this, "Inject helper");
        buttonInject350.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        Intent intent = new Intent(
                                AppInspectorActivity.this,
                                InjectBridgeActivity.class);
                        intent.putExtra("control.resedit_pkg",
                                AppInspectorActivity.this.pkg);
                        intent.putExtra("control.resedit_label",
                                AppInspectorActivity.this.label);
                        startActivity(intent);
                    }
                });
        linearLayoutRow5.addView(buttonInject350);
        linearLayoutColumn.addView(linearLayoutRow5, Ui.wrap(0, 12, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this,
                InjectedBridge.statusLine(this, this.pkg)),
                Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Button buttonSmallButton = Ui.smallButton(this, "Decompile");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AppInspectorActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton);
        addModeButton(linearLayoutRow2, "Activities", MODE_ACTIVITIES);
        addModeButton(linearLayoutRow2, "Assets", MODE_ASSETS);
        addModeButton(linearLayoutRow2, "Databases", MODE_DATABASES);
        linearLayoutColumn.addView(linearLayoutRow2, Ui.wrap(0, 12, 0, 0, this));
        LinearLayout linearLayoutRow3 = Ui.row(this);
        addModeButton(linearLayoutRow3, "Files", MODE_FILES);
        addModeButton(linearLayoutRow3, "Permissions", MODE_PERMISSIONS);
        addModeButton(linearLayoutRow3, "Extract APK", MODE_EXTRACT);
        Button buttonSmallButton2 = Ui.smallButton(this, "Resources");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AppInspectorActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutRow3.addView(buttonSmallButton2);
        linearLayoutColumn.addView(linearLayoutRow3, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutRow4 = Ui.row(this);
        Button buttonSmallButton3 = Ui.smallButton(this, "Make debuggable + repackage");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AppInspectorActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutRow4.addView(buttonSmallButton3);
        Button buttonSmallButton4 = Ui.smallButton(this, "Debug menu");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AppInspectorActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutRow4.addView(buttonSmallButton4);
        linearLayoutColumn.addView(linearLayoutRow4, Ui.wrap(0, 6, 0, 0, this));
        this.status = Ui.text(this, "Reading…", 13.0f, Ui.ACCENT);
        this.status.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 12, 0, 0, this));
        this.listBox = Ui.column(this);
        linearLayoutColumn.addView(this.listBox, Ui.wrap(0, 8, 0, 0, this));
        load(stringExtra2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        startActivity(InspectorGuard.finderWorkspaceIntent(this, this.pkg, this.label, "app-inspector"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        startActivity(ResourceEditorActivity.intent(this, this.pkg, this.label));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        Ui.dialogBuilder(this).setTitle("Make debuggable + repackage?").setMessage("Sets android:debuggable=\"true\" and repackages signed with Control's key.\n\nSignature changes: Android refuses it as an update. The swap flow backs up the original APK first, then uninstalls it (data lost) and installs the modified copy, with rollback to the backup if install fails. Signature / Play Integrity checks may refuse the modified build.\n\nAfter installing the modified copy, run-as roads unlock for it: it can start its own non-exported activities and expose its databases via run-as.").setPositiveButton("Continue", new DialogInterface.OnClickListener() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda14
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AppInspectorActivity.this.lambda$onCreate$2(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(DialogInterface dialogInterface, int i) {
        startActivity(ResourceEditorActivity.debuggableIntent(this, this.pkg, this.label));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        startActivity(ResourceEditorActivity.debugIntent(this, this.pkg, this.label));
    }

    private void addModeButton(LinearLayout linearLayout, String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AppInspectorActivity.this.lambda$addModeButton$5(str2, view);
            }
        });
        linearLayout.addView(buttonSmallButton);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModeButton$5(String str, View view) {
        load(str);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        super.onDestroy();
    }

    private void load(final String str) {
        final int i = this.generation + 1;
        this.generation = i;
        this.drillApkPath = null;
        this.drillDexName = null;
        this.drillClass = null;
        this.status.setText("Reading " + str + "…");
        this.listBox.removeAllViews();
        new Thread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                try {
                    AppInspectorActivity.this.lambda$load$7(str, i);
                } catch (Exception ignored) {
                }
            }
        }, "control-app-inspector").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$load$7(final String str, final int i) throws Exception {
        String str2;
        String str3; // M2 try/catch assign
        List<Row> listBuildRows;
        try {
            listBuildRows = buildRows(str);
            str3 = null;
        } catch (Exception e) {
            ArrayList arrayList = new ArrayList();
            if (e.getMessage() != null) {
                str2 = ": " + e.getMessage();
            } else {
                str2 = ".";
            }
            str3 = "Could not inspect this app" + str2;
            listBuildRows = arrayList;
        }
        final String str3Final = str3;
        final List<Row> listFinal = listBuildRows;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                AppInspectorActivity.this.lambda$load$6(i, str3Final, str, listFinal);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$load$6(int i, String str, String str2, List list) {
        if (this.destroyed || i != this.generation) {
            return;
        }
        if (str != null) {
            this.status.setText(str);
            this.status.setTextColor(Ui.SIGNAL);
            return;
        }
        this.status.setTextColor(Ui.ACCENT);
        this.status.setText(modeTitle(str2) + " · " + list.size() + " rows");
        render(list);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:23:0x0045  */
    private String modeTitle(String str) {
        switch (str) {
            case "activities":
                return "Activities and components";
            case "assets":
                return "Assets";
            case "databases":
                return "Databases";
            case "files":
                return "Files";
            case "permissions":
                return "Permissions";
            case "extract":
                return "Extract APK";
            default:
                return "Decompile";
        }
    }

    private void render(List<Row> list) {
        this.listBox.removeAllViews();
        boolean z = true;
        for (final Row row : list) {
            if (!z) {
                this.listBox.addView(Ui.divider(this));
            }
            LinearLayout linearLayoutColumn = Ui.column(this);
            int iDp = Ui.dp(this, 9.0f);
            linearLayoutColumn.setPadding(0, iDp, 0, iDp);
            TextView textViewText = Ui.text(this, row.title, 15.0f, Ui.TEXT);
            textViewText.setTypeface(Typeface.MONOSPACE);
            linearLayoutColumn.addView(textViewText);
            if (row.body != null && !row.body.isEmpty()) {
                TextView textViewText2 = Ui.text(this, row.body, 12.0f, Ui.DIM);
                textViewText2.setTypeface(Typeface.MONOSPACE);
                linearLayoutColumn.addView(textViewText2, Ui.wrap(0, 3, 0, 0, this));
            }
            if (row.action != 0) {
                linearLayoutColumn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda8
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        AppInspectorActivity.this.lambda$render$8(row, view);
                    }
                });
            }
            this.listBox.addView(linearLayoutColumn);
            z = false;
        }
        if (list.isEmpty()) {
            this.listBox.addView(Ui.body(this, "Nothing found."));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$render$8(Row row, View view) {
        runAction(row);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:23:0x0057  */
    private List<Row> buildRows(String str) throws Exception {
        PackageManager packageManager = getPackageManager();
        byte b = 0;
        ApplicationInfo applicationInfo = packageManager.getApplicationInfo(this.pkg, 0);
        PackageInfo packageInfo = packageManager.getPackageInfo(this.pkg, 4111);
        switch (str.hashCode()) {
            case -1408207997:
                if (!str.equals(MODE_ASSETS)) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case -1305289599:
                if (!str.equals(MODE_EXTRACT)) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case -361161128:
                if (!str.equals(MODE_DATABASES)) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case 97434231:
                if (!str.equals(MODE_FILES)) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 1133704324:
                if (!str.equals(MODE_PERMISSIONS)) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 2048605165:
                if (!str.equals(MODE_ACTIVITIES)) {
                    b = -1;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                return activityRows(packageInfo);
            case 1:
                return assetRows(applicationInfo);
            case 2:
                return databaseRows(applicationInfo);
            case 3:
                return fileRows(applicationInfo);
            case 4:
                return permissionRows(packageInfo);
            case 5:
                return extractRows(applicationInfo);
            default:
                return decompileRows(applicationInfo, packageInfo);
        }
    }

    private List<File> apkFiles(ApplicationInfo applicationInfo) {
        ArrayList arrayList = new ArrayList();
        if (applicationInfo.sourceDir != null) {
            arrayList.add(new File(applicationInfo.sourceDir));
        }
        if (applicationInfo.splitSourceDirs != null) {
            for (String str : applicationInfo.splitSourceDirs) {
                arrayList.add(new File(str));
            }
        }
        return arrayList;
    }

    private List<Row> decompileRows(ApplicationInfo applicationInfo, PackageInfo packageInfo) throws Exception {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Row(this.label + StringUtils.SPACE + (packageInfo.versionName == null ? "" : packageInfo.versionName), this.pkg + "\nAPK: " + applicationInfo.sourceDir + "\nTarget SDK " + applicationInfo.targetSdkVersion + " · min SDK " + applicationInfo.minSdkVersion));
        arrayList.add(new Row("Extract APK for jadx / apktool", "Copies the APK to Downloads/Control Inspector. The class list below is read on-device from DEX." + (DexDis.available() ? " Tap a class to see its methods and smali." : ""), 8, null, null));
        if (!DexDis.available()) {
            arrayList.add(new Row("On-device disassembly unavailable", "The native disassembler did not load on this device, so classes are listed only. Extract the APK above for jadx / apktool on a PC."));
        }
        for (File file : apkFiles(applicationInfo)) {
            arrayList.add(new Row(file.getName(), file.getAbsolutePath() + " · " + size(file.length())));
            ZipFile zipFile = new ZipFile(file);
            try {
                Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
                while (enumerationEntries.hasMoreElements()) {
                    ZipEntry zipEntryNextElement = enumerationEntries.nextElement();
                    String name = zipEntryNextElement.getName();
                    if (name.endsWith(".dex")) {
                        List<String> listDexClasses = dexClasses(zipFile, zipEntryNextElement);
                        arrayList.add(new Row(name, listDexClasses.size() + " classes"));
                        int i = 0;
                        for (String str : listDexClasses) {
                            int i2 = i + 1;
                            if (i >= 160) {
                                arrayList.add(new Row("…", (listDexClasses.size() - 160) + " more classes in " + name));
                                break;
                            }
                            if (DexDis.available()) {
                                arrayList.add(new Row(str, name + " · tap to view methods", 10, file.getAbsolutePath(), name + StringUtils.LF + str));
                            } else {
                                arrayList.add(new Row(str, name));
                            }
                            i = i2;
                        }
                    } else if (name.equals("AndroidManifest.xml") || name.equals("resources.arsc")) {
                        arrayList.add(new Row(name, size(zipEntryNextElement.getSize())));
                    }
                }
                zipFile.close();
            } catch (Throwable th) {
                try {
                    zipFile.close();
                    throw th;
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                    throw th;
                }
            }
        }
        return arrayList;
    }

    private void openMethods(final String str, final String str2, final String str3) {
        final int i = this.generation + 1;
        this.generation = i;
        this.drillApkPath = str;
        this.drillDexName = str2;
        this.drillClass = str3;
        this.status.setText("Reading methods…");
        this.status.setTextColor(Ui.ACCENT);
        this.listBox.removeAllViews();
        new Thread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                AppInspectorActivity.this.lambda$openMethods$10(str, str2, str3, i);
            }
        }, "control-app-inspector-methods").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openMethods$10(String str, String str2, final String str3, final int i) {
        String str4; // M2 try/catch assign
        int i2;
        final ArrayList arrayList = new ArrayList();
        try {
            String[] strArrListMethods = DexDis.listMethods(readDexBytes(str, str2), "L" + str3.replace('.', IOUtils.DIR_SEPARATOR_UNIX) + ";");
            arrayList.add(new Row("‹ All classes", str2 + " · back to the class list", 12, null, null));
            if (strArrListMethods == null || strArrListMethods.length == 0) {
                arrayList.add(new Row("No methods", "This class has no methods, or it was not found in " + str2 + "."));
            } else {
                for (int i3 = 0; i3 < strArrListMethods.length; i3++) {
                    String str5 = strArrListMethods[i3];
                    if (str5 != null) {
                        int iIndexOf = str5.indexOf(9);
                        arrayList.add(new Row(iIndexOf >= 0 ? str5.substring(0, iIndexOf) : str5, ((iIndexOf < 0 || (i2 = iIndexOf + 1) >= str5.length()) ? "" : str5.substring(i2)) + " · tap to view smali", 11, str, str2 + StringUtils.LF + str3 + StringUtils.LF + i3));
                    }
                }
            }
            str4 = null;
        } catch (Exception e) {
            str4 = "Could not read methods" + (e.getMessage() != null ? ": " + e.getMessage() : ".");
        }
        final String str4Final = str4;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                AppInspectorActivity.this.lambda$openMethods$9(i, str4Final, str3, arrayList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openMethods$9(int i, String str, String str2, List list) {
        if (this.destroyed || i != this.generation) {
            return;
        }
        if (str != null) {
            this.status.setText(str);
            this.status.setTextColor(Ui.SIGNAL);
            return;
        }
        this.status.setTextColor(Ui.ACCENT);
        this.status.setText("Methods · " + str2 + " · " + (list.size() - 1));
        render(list);
    }

    private void showSmali(final String str, final String str2, final String str3, final int i, final String str4) {
        new Thread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                AppInspectorActivity.this.lambda$showSmali$12(str, str2, str3, i, str4);
            }
        }, "control-app-inspector-smali").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSmali$12(String str, String str2, String str3, int i, final String str4) {
        String str5;
        String strDisassemble; // M2 try/catch assign
        try {
            strDisassemble = DexDis.disassemble(readDexBytes(str, str2), "L" + str3.replace('.', IOUtils.DIR_SEPARATOR_UNIX) + ";", i);
            if (strDisassemble == null || strDisassemble.isEmpty()) {
                strDisassemble = "No disassembly returned.";
            }
        } catch (Exception e) {
            if (e.getMessage() != null) {
                str5 = ": " + e.getMessage();
            } else {
                str5 = ".";
            }
            strDisassemble = "Could not disassemble this method" + str5;
        }
        final String strDisassembleFinal = strDisassemble;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                AppInspectorActivity.this.lambda$showSmali$11(str4, strDisassembleFinal);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSmali$11(String str, String str2) {
        if (this.destroyed) {
            return;
        }
        showTextDialog(str, str2);
    }

    private byte[] readDexBytes(String str, String str2) throws Exception {
        ZipFile zipFile = new ZipFile(str);
        try {
            ZipEntry entry = zipFile.getEntry(str2);
            if (entry == null) {
                throw new IllegalStateException("DEX entry missing");
            }
            InputStream inputStream = zipFile.getInputStream(entry);
            try {
                byte[] all = readAll(inputStream, 100663296);
                if (inputStream != null) {
                    inputStream.close();
                }
                zipFile.close();
                return all;
            } catch (Throwable th) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Throwable th3) {
            try {
                zipFile.close();
            } catch (Throwable th4) {
                th3.addSuppressed(th4);
            }
            throw th3;
        }
    }

    private void showTextDialog(String str, String str2) {
        TextView textViewText = Ui.text(this, str2, 12.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        int iDp = Ui.dp(this, 14.0f);
        textViewText.setPadding(iDp, iDp, iDp, iDp);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(textViewText);
        Ui.dialogBuilder(this).setTitle(str).setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private List<Row> activityRows(PackageInfo packageInfo) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Row("Open Activities screen", "The full activity list with launch actions.", 1, null, null));
        int i = 0;
        if (packageInfo.activities != null) {
            arrayList.add(new Row("Activities", packageInfo.activities.length + " declared"));
            ActivityInfo[] activityInfoArr = packageInfo.activities;
            int length = activityInfoArr.length;
            int i2 = 0;
            int i3 = 0;
            while (i2 < length) {
                ActivityInfo activityInfo = activityInfoArr[i2];
                int i4 = i3 + 1;
                if (i3 >= 140) {
                    break;
                }
                String str = activityInfo.exported ? "exported" : "not exported";
                String str2 = "";
                String str3 = activityInfo.enabled ? "" : " · disabled";
                if (activityInfo.targetActivity != null) {
                    str2 = " · alias for " + activityInfo.targetActivity;
                }
                arrayList.add(new Row(activityInfo.name, str + str3 + str2, activityInfo.exported ? 2 : 0, activityInfo.name, null));
                i2++;
                i3 = i4;
            }
        }
        if (packageInfo.services != null) {
            arrayList.add(new Row("Services", packageInfo.services.length + " declared"));
            ServiceInfo[] serviceInfoArr = packageInfo.services;
            int length2 = serviceInfoArr.length;
            int i5 = 0;
            int i6 = 0;
            while (i5 < length2) {
                ServiceInfo serviceInfo = serviceInfoArr[i5];
                int i7 = i6 + 1;
                if (i6 >= 50) {
                    break;
                }
                arrayList.add(new Row(serviceInfo.name, serviceInfo.exported ? "exported" : "not exported"));
                i5++;
                i6 = i7;
            }
        }
        if (packageInfo.receivers != null) {
            arrayList.add(new Row("Receivers", packageInfo.receivers.length + " declared"));
            ActivityInfo[] activityInfoArr2 = packageInfo.receivers;
            int length3 = activityInfoArr2.length;
            int i8 = 0;
            int i9 = 0;
            while (i8 < length3) {
                ActivityInfo activityInfo2 = activityInfoArr2[i8];
                int i10 = i9 + 1;
                if (i9 >= 50) {
                    break;
                }
                arrayList.add(new Row(activityInfo2.name, activityInfo2.exported ? "exported" : "not exported"));
                i8++;
                i9 = i10;
            }
        }
        if (packageInfo.providers != null) {
            arrayList.add(new Row("Providers", packageInfo.providers.length + " declared"));
            ProviderInfo[] providerInfoArr = packageInfo.providers;
            int length4 = providerInfoArr.length;
            int i11 = 0;
            while (i < length4) {
                ProviderInfo providerInfo = providerInfoArr[i];
                int i12 = i11 + 1;
                if (i11 >= 50) {
                    break;
                }
                arrayList.add(new Row(providerInfo.name, String.valueOf(providerInfo.authority) + (providerInfo.exported ? " · exported" : " · not exported")));
                i++;
                i11 = i12;
            }
        }
        return arrayList;
    }

    private List<Row> assetRows(ApplicationInfo applicationInfo) throws Exception {
        ArrayList arrayList = new ArrayList();
        for (File file : apkFiles(applicationInfo)) {
            ZipFile zipFile = new ZipFile(file);
            try {
                Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
                while (enumerationEntries.hasMoreElements()) {
                    ZipEntry zipEntryNextElement = enumerationEntries.nextElement();
                    if (!zipEntryNextElement.isDirectory() && zipEntryNextElement.getName().startsWith("assets/")) {
                        if (arrayList.size() >= 220) {
                            arrayList.add(new Row("…", "More assets not shown."));
                            zipFile.close();
                            return arrayList;
                        }
                        int i = (!isTextEntry(zipEntryNextElement.getName()) || zipEntryNextElement.getSize() > 262144) ? 4 : 3;
                        arrayList.add(new Row(zipEntryNextElement.getName(), size(zipEntryNextElement.getSize()) + (i == 3 ? " · tap to preview" : " · tap to extract"), i, file.getAbsolutePath(), zipEntryNextElement.getName()));
                    }
                }
                zipFile.close();
            } catch (Throwable th) {
                try {
                    zipFile.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        }
        if (arrayList.isEmpty()) {
            arrayList.add(new Row("No assets", "This APK has no assets/ entries."));
        }
        return arrayList;
    }

    private List<Row> databaseRows(ApplicationInfo applicationInfo) throws Exception {
        int iIndexOf;
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Row("Private databases", "Android keeps other apps' private databases in their sandbox. Even Control's privileged helper (shell identity) cannot read them — shell does not bypass the sandbox or SELinux on a production build. Reachable roads: external-storage databases below, debuggable apps via run-as (helper probe below), and exported content providers."));
        PrivilegedHelperClient.Result resultDbProbe = BridgeControl.dbProbe(this, BridgeControl.ORIGIN_UI, this.pkg);
        arrayList.add(new Row("Privileged helper probe", resultDbProbe.ok ? resultDbProbe.message : "Helper unavailable: " + resultDbProbe.message + " Start it in Settings → Deep view."));
        if (resultDbProbe.ok && (iIndexOf = resultDbProbe.message.indexOf("yes, databases: ")) >= 0) {
            String strSubstring = resultDbProbe.message.substring(iIndexOf + "yes, databases: ".length());
            int iIndexOf2 = strSubstring.indexOf(10);
            if (iIndexOf2 >= 0) {
                strSubstring = strSubstring.substring(0, iIndexOf2);
            }
            for (String str : strSubstring.split(", ")) {
                String strTrim = str.trim();
                if (isDatabaseName(strTrim)) {
                    arrayList.add(new Row(strTrim, "debuggable app — via run-as through the helper · tap to copy out and open read-only", 13, "runas", strTrim));
                }
            }
        }
        for (File file : apkFiles(applicationInfo)) {
            ZipFile zipFile = new ZipFile(file);
            try {
                Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
                while (enumerationEntries.hasMoreElements()) {
                    ZipEntry zipEntryNextElement = enumerationEntries.nextElement();
                    if (!zipEntryNextElement.isDirectory() && isDatabaseName(zipEntryNextElement.getName())) {
                        arrayList.add(new Row(zipEntryNextElement.getName(), "APK entry · " + size(zipEntryNextElement.getSize()) + " · tap to open read-only", 6, file.getAbsolutePath(), zipEntryNextElement.getName()));
                    }
                }
                zipFile.close();
            } catch (Throwable th) {
                try {
                    zipFile.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        }
        File externalStorageDirectory = Environment.getExternalStorageDirectory();
        if (externalStorageDirectory != null) {
            scanDatabases(new File(externalStorageDirectory, "Android/data/" + this.pkg), arrayList, 0);
            scanDatabases(new File(externalStorageDirectory, "Android/media/" + this.pkg), arrayList, 0);
        }
        File[] fileArrListFiles = new File(applicationInfo.dataDir, MODE_DATABASES).listFiles();
        if (fileArrListFiles != null) {
            for (File file2 : fileArrListFiles) {
                if (file2.isFile() && isDatabaseName(file2.getName())) {
                    arrayList.add(new Row(file2.getName(), file2.getAbsolutePath() + " · " + size(file2.length()), 5, file2.getAbsolutePath(), null));
                }
            }
        }
        return arrayList;
    }

    private void scanDatabases(File file, List<Row> list, int i) {
        File[] fileArrListFiles;
        if (file == null || i > 4 || list.size() >= 220 || (fileArrListFiles = file.listFiles()) == null) {
            return;
        }
        for (File file2 : fileArrListFiles) {
            if (file2.isDirectory()) {
                scanDatabases(file2, list, i + 1);
            } else if (isDatabaseName(file2.getName())) {
                list.add(new Row(file2.getName(), file2.getAbsolutePath() + " · " + size(file2.length()), 5, file2.getAbsolutePath(), null));
            }
        }
    }

    private List<Row> fileRows(ApplicationInfo applicationInfo) throws Exception {
        ArrayList arrayList = new ArrayList();
        for (File file : apkFiles(applicationInfo)) {
            ZipFile zipFile = new ZipFile(file);
            try {
                Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
                int i = 0;
                int i2 = 0;
                int i3 = 0;
                int i4 = 0;
                int i5 = 0;
                while (enumerationEntries.hasMoreElements()) {
                    String name = enumerationEntries.nextElement().getName();
                    if (name.startsWith("assets/")) {
                        i++;
                    } else if (name.startsWith("res/")) {
                        i2++;
                    } else if (name.startsWith("lib/")) {
                        i3++;
                    } else if (name.endsWith(".dex")) {
                        i4++;
                    } else {
                        i5++;
                    }
                }
                zipFile.close();
                arrayList.add(new Row(file.getName(), "assets " + i + " · res " + i2 + " · lib " + i3 + " · dex " + i4 + " · other " + i5));
            } catch (Throwable th) {
                try {
                    zipFile.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        }
        File externalStorageDirectory = Environment.getExternalStorageDirectory();
        if (externalStorageDirectory != null) {
            File file2 = new File(externalStorageDirectory, "Android/data/" + this.pkg);
            if (file2.isDirectory()) {
                arrayList.add(new Row("External data", file2.getAbsolutePath() + " · tap to open", 7, file2.getAbsolutePath(), null));
            }
            File file3 = new File(externalStorageDirectory, "Android/media/" + this.pkg);
            if (file3.isDirectory()) {
                arrayList.add(new Row("External media", file3.getAbsolutePath() + " · tap to open", 7, file3.getAbsolutePath(), null));
            }
        }
        arrayList.add(new Row("Private data", applicationInfo.dataDir + " · Android sandbox; not readable by Control"));
        return arrayList;
    }

    private List<Row> permissionRows(PackageInfo packageInfo) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Row("App info", "Android's app info screen for this app.", 9, null, null));
        if (packageInfo.requestedPermissions != null) {
            int i = 0;
            while (i < packageInfo.requestedPermissions.length) {
                arrayList.add(new Row(packageInfo.requestedPermissions[i], packageInfo.requestedPermissionsFlags != null && i < packageInfo.requestedPermissionsFlags.length && (packageInfo.requestedPermissionsFlags[i] & 2) != 0 ? "granted" : "requested"));
                i++;
            }
        }
        if (arrayList.size() == 1) {
            arrayList.add(new Row("No permissions", "None requested."));
        }
        return arrayList;
    }

    private List<Row> extractRows(ApplicationInfo applicationInfo) throws Exception {
        ArrayList arrayList = new ArrayList();
        File fileExtractDir = extractDir();
        for (File file : apkFiles(applicationInfo)) {
            File file2 = new File(fileExtractDir, file.getName());
            copyFile(file, file2);
            arrayList.add(new Row(file2.getName(), file2.getAbsolutePath() + " · " + size(file2.length()), 7, fileExtractDir.getAbsolutePath(), null));
        }
        return arrayList;
    }

    private void runAction(final Row row) {
        try {
            switch (row.action) {
                case 1:
                    Intent intent = new Intent(this, (Class<?>) AppActivitiesActivity.class);
                    intent.putExtra(AppActivitiesActivity.EXTRA_PACKAGE, this.pkg);
                    intent.putExtra(AppActivitiesActivity.EXTRA_LABEL, this.label);
                    startActivity(intent);
                    break;
                case 2:
                    Intent intent2 = new Intent();
                    intent2.setComponent(new ComponentName(this.pkg, row.arg1));
                    intent2.addFlags(268435456);
                    startActivity(intent2);
                    break;
                case 3:
                    previewEntry(row.arg1, row.arg2);
                    break;
                case 4:
                    Toast.makeText(this, "Extracted to " + extractEntry(row.arg1, row.arg2, extractDir()).getAbsolutePath(), 1).show();
                    break;
                case 5:
                    Intent intent3 = new Intent(this, (Class<?>) DatabaseViewerActivity.class);
                    intent3.putExtra(DatabaseViewerActivity.EXTRA_PATH, row.arg1);
                    startActivity(intent3);
                    break;
                case 6:
                    File fileExtractEntry = extractEntry(row.arg1, row.arg2, getCacheDir());
                    Intent intent4 = new Intent(this, (Class<?>) DatabaseViewerActivity.class);
                    intent4.putExtra(DatabaseViewerActivity.EXTRA_PATH, fileExtractEntry.getAbsolutePath());
                    startActivity(intent4);
                    break;
                case 7:
                    FileManagerActivity.openFloating(this, row.arg1);
                    break;
                case 8:
                    load(MODE_EXTRACT);
                    break;
                case 9:
                    startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + this.pkg)));
                    break;
                case 10:
                    String[] strArrSplit = row.arg2.split(StringUtils.LF);
                    if (strArrSplit.length == 2) {
                        openMethods(row.arg1, strArrSplit[0], strArrSplit[1]);
                    }
                    break;
                case 11:
                    String[] strArrSplit2 = row.arg2.split(StringUtils.LF);
                    if (strArrSplit2.length == 3) {
                        try {
                            showSmali(row.arg1, strArrSplit2[0], strArrSplit2[1], Integer.parseInt(strArrSplit2[2]), row.title);
                        } catch (NumberFormatException e) {
                        }
                    }
                    break;
                case 12:
                    load(MODE_DECOMPILE);
                    break;
                case 13:
                    new Thread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            AppInspectorActivity.this.lambda$runAction$14(row);
                        }
                    }, "inspector-helper-db").start();
                    break;
            }
        } catch (Exception e2) {
            Toast.makeText(this, "Could not do that: " + e2.getClass().getSimpleName(), 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAction$14(Row row) {
        final PrivilegedHelperClient.Result resultDbCopy = BridgeControl.dbCopy(this, BridgeControl.ORIGIN_UI, this.pkg, row.arg1, row.arg2);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.AppInspectorActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                AppInspectorActivity.this.lambda$runAction$13(resultDbCopy);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAction$13(PrivilegedHelperClient.Result result) {
        if (result.ok) {
            Intent intent = new Intent(this, (Class<?>) DatabaseViewerActivity.class);
            intent.putExtra(DatabaseViewerActivity.EXTRA_PATH, result.message);
            startActivity(intent);
            return;
        }
        Toast.makeText(this, result.message, 1).show();
    }

    private void previewEntry(String str, String str2) throws Exception {
        ZipFile zipFile = new ZipFile(str);
        try {
            ZipEntry entry = zipFile.getEntry(str2);
            if (entry == null) {
                throw new IllegalStateException("entry missing");
            }
            InputStream inputStream = zipFile.getInputStream(entry);
            try {
                byte[] bArr = new byte[65536];
                int i = inputStream.read(bArr);
                String str3 = i <= 0 ? "" : new String(bArr, 0, i, StandardCharsets.UTF_8);
                if (inputStream != null) {
                    inputStream.close();
                }
                zipFile.close();
                showTextDialog(str2, str3);
            } catch (Throwable th) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Throwable th3) {
            try {
                zipFile.close();
            } catch (Throwable th4) {
                th3.addSuppressed(th4);
            }
            throw th3;
        }
    }

    private File extractDir() {
        File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Control Inspector/" + this.pkg);
        file.mkdirs();
        return file;
    }

    // M2: extractEntry/copyFile were try-with-resources methods jadx
    // corrupted (close+throw inside the copy loop). Restored clean form;
    // same files, same 64K buffer, same exceptions (throws Exception).
    private File extractEntry(String str, String str2, File file) throws Exception {
        File file2 = new File(file, str2.replace(IOUtils.DIR_SEPARATOR_UNIX, '_').replace(IOUtils.DIR_SEPARATOR_WINDOWS, '_'));
        try (ZipFile zipFile = new ZipFile(str)) {
            ZipEntry entry = zipFile.getEntry(str2);
            if (entry == null) {
                throw new IllegalStateException("entry missing");
            }
            try (InputStream inputStream = zipFile.getInputStream(entry);
                 FileOutputStream fileOutputStream = new FileOutputStream(file2)) {
                byte[] bArr = new byte[65536];
                int i;
                while ((i = inputStream.read(bArr)) > 0) {
                    fileOutputStream.write(bArr, 0, i);
                }
            }
        }
        return file2;
    }

    private void copyFile(File file, File file2) throws Exception {
        try (FileInputStream fileInputStream = new FileInputStream(file);
             FileOutputStream fileOutputStream = new FileOutputStream(file2)) {
            byte[] bArr = new byte[65536];
            int i;
            while ((i = fileInputStream.read(bArr)) > 0) {
                fileOutputStream.write(bArr, 0, i);
            }
        }
    }

    private List<String> dexClasses(ZipFile zipFile, ZipEntry zipEntry) throws Exception {
        String strDescriptorToClass;
        InputStream inputStream = zipFile.getInputStream(zipEntry);
        try {
            byte[] all = readAll(inputStream, 100663296);
            if (inputStream != null) {
                inputStream.close();
            }
            ArrayList arrayList = new ArrayList();
            if (all.length >= 112) {
                if (all[0] == 100 && all[1] == 101 && all[2] == 120) {
                    int iIntLe = intLe(all, 56);
                    int iIntLe2 = intLe(all, 60);
                    int iIntLe3 = intLe(all, 64);
                    int iIntLe4 = intLe(all, 68);
                    for (int i = 0; i < iIntLe3; i++) {
                        int i2 = (i * 4) + iIntLe4;
                        if (i2 + 4 > all.length) {
                            break;
                        }
                        int iIntLe5 = intLe(all, i2);
                        if (iIntLe5 >= 0 && iIntLe5 < iIntLe) {
                            int i3 = (iIntLe5 * 4) + iIntLe2;
                            if (i3 + 4 <= all.length && (strDescriptorToClass = descriptorToClass(dexString(all, intLe(all, i3)))) != null) {
                                arrayList.add(strDescriptorToClass);
                            }
                        }
                    }
                    Collections.sort(arrayList);
                    return arrayList;
                }
            }
            return arrayList;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    private byte[] readAll(InputStream inputStream, int i) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[65536];
        while (true) {
            int i2 = inputStream.read(bArr);
            if (i2 > 0) {
                if (byteArrayOutputStream.size() + i2 > i) {
                    throw new IllegalStateException("DEX too large");
                }
                byteArrayOutputStream.write(bArr, 0, i2);
            } else {
                return byteArrayOutputStream.toByteArray();
            }
        }
    }

    private int intLe(byte[] bArr, int i) {
        return ((bArr[i + 3] & 255) << 24) | (bArr[i] & 255) | ((bArr[i + 1] & 255) << 8) | ((bArr[i + 2] & 255) << 16);
    }

    private String dexString(byte[] bArr, int i) {
        if (i < 0 || i >= bArr.length) {
            return "";
        }
        while (i < bArr.length) {
            int i2 = i + 1;
            if ((bArr[i] & 128) == 0) {
                i = i2;
                break;
            }
            i = i2;
        }
        int i3 = i;
        while (i3 < bArr.length && bArr[i3] != 0) {
            i3++;
        }
        return new String(bArr, i, Math.max(0, i3 - i), StandardCharsets.UTF_8);
    }

    private String descriptorToClass(String str) {
        if (str == null) {
            return null;
        }
        while (str.startsWith("[")) {
            str = str.substring(1);
        }
        if (str.length() < 3 || str.charAt(0) != 'L' || !str.endsWith(";")) {
            return null;
        }
        return str.substring(1, str.length() - 1).replace(IOUtils.DIR_SEPARATOR_UNIX, '.');
    }

    private boolean isTextEntry(String str) {
        String lowerCase = str.toLowerCase(Locale.US);
        return lowerCase.endsWith(".txt") || lowerCase.endsWith(".json") || lowerCase.endsWith(".xml") || lowerCase.endsWith(".html") || lowerCase.endsWith(".htm") || lowerCase.endsWith(".js") || lowerCase.endsWith(".css") || lowerCase.endsWith(".md") || lowerCase.endsWith(".properties") || lowerCase.endsWith(".cfg") || lowerCase.endsWith(".ini") || lowerCase.endsWith(".csv");
    }

    private boolean isDatabaseName(String str) {
        String lowerCase = str.toLowerCase(Locale.US);
        return lowerCase.endsWith(".db") || lowerCase.endsWith(".sqlite") || lowerCase.endsWith(".sqlite3");
    }

    private String size(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        return j < FileUtils.ONE_MB ? String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d)) : String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
    }
}
