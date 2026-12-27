/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.net.wifi.SoftApConfiguration;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiSsid;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.Executor;

public class ShareAppPanel extends LinearLayout {
    private static final int PHASE_METHODS = 1;
    private static final int PHASE_PICKER = 0;
    private final Activity act;
    private boolean closed;
    private LinearLayout hotspotPanel;
    private final ShareHotspotState hotspotState;
    private TextView hotspotStatus;
    private ShareHttpServer httpServer;
    private LinearLayout listBox;
    private boolean loadedOnce;
    private boolean loading;
    private LinearLayout methodsBox;
    private boolean panelVisible;
    private int phase;
    private WifiManager.LocalOnlyHotspotReservation reservation;
    private SharePicker.Row selected;
    private File selectedApk;
    private TextView statusLine;
    private final Handler ui;

    public ShareAppPanel(Activity activity) {
        super(activity);
        this.ui = new Handler(Looper.getMainLooper());
        this.closed = false;
        this.panelVisible = false;
        this.loadedOnce = false;
        this.loading = false;
        this.phase = 0;
        this.hotspotState = new ShareHotspotState();
        this.act = activity;
        setOrientation(1);
        setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 10.0f));
        addView(Ui.body(activity, "Send an app on this phone to a nearby phone. The other phone needs nothing installed — just the file, straight from this phone."));
        Button button = Ui.button(activity, "Host Control APK", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ShareAppPanel.this.lambda$new$0(view);
            }
        });
        addView(button, Ui.wrap(0, 14, 0, 0, activity));
        addView(Ui.body(activity, "Starts the hotspot and serves this phone's Control APK right away. The other phone joins the hotspot, then the download starts from the code or page."), Ui.wrap(0, 8, 0, 0, activity));
        this.statusLine = Ui.text(activity, "Reading the apps on this phone…", 13.0f, Ui.ACCENT);
        this.statusLine.setTypeface(Typeface.MONOSPACE);
        addView(this.statusLine, Ui.wrap(0, 12, 0, 0, activity));
        this.listBox = Ui.column(activity);
        this.listBox.setBackgroundColor(0);
        addView(this.listBox, Ui.wrap(0, 8, 0, 0, activity));
        this.methodsBox = Ui.column(activity);
        this.methodsBox.setBackgroundColor(0);
        this.methodsBox.setVisibility(8);
        addView(this.methodsBox, Ui.wrap(0, 8, 0, 0, activity));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view) {
        hostControlApk();
    }

    public void onShown() {
        this.panelVisible = true;
        if (!this.loadedOnce) {
            loadAsync();
        }
    }

    public void onHidden() {
        this.panelVisible = false;
        stopSharing();
        if (this.phase == 1) {
            showPicker();
        }
    }

    public void closePanel() {
        this.closed = true;
        this.panelVisible = false;
        stopSharing();
    }

    public boolean handleBack() {
        if (this.phase == 1) {
            stopSharing();
            showPicker();
            return true;
        }
        return false;
    }

    private void showPicker() {
        this.phase = 0;
        this.selected = null;
        this.selectedApk = null;
        this.methodsBox.setVisibility(8);
        this.methodsBox.removeAllViews();
        this.hotspotPanel = null;
        this.hotspotStatus = null;
        this.listBox.setVisibility(0);
        this.statusLine.setVisibility(0);
        this.statusLine.setText("Choose an app to share.");
    }

    private void loadAsync() {
        if (this.loading || this.closed) {
            return;
        }
        this.loadedOnce = true;
        this.loading = true;
        new Thread(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ShareAppPanel.this.lambda$loadAsync$3();
            }
        }, "share-app-scan").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:20:0x004a  */
    /* JADX WARN: Code duplicated, block: B:40:0x008e  */
    public /* synthetic */ void lambda$loadAsync$3() {
        // M2: jadx duplicated the post tail into catch blocks (and an unreachable
        // NameNotFound catch around the file-length read). Restored: defaults are
        // label=package, size=0; any failure still posts whatever was collected.
        ArrayList arrayList = new ArrayList();
        String packageName = this.act.getPackageName();
        String string = packageName;
        long length = 0;
        try {
            PackageManager packageManager = this.act.getPackageManager();
            try {
                ApplicationInfo applicationInfo = packageManager.getApplicationInfo(packageName, 0);
                CharSequence applicationLabel = packageManager.getApplicationLabel(applicationInfo);
                if (applicationLabel != null && applicationLabel.length() > 0) {
                    string = applicationLabel.toString();
                }
                try {
                    if (applicationInfo.sourceDir != null) {
                        File file = new File(applicationInfo.sourceDir);
                        if (file.isFile() && file.canRead()) {
                            length = file.length();
                        }
                    }
                } catch (Exception e) {
                    length = 0;
                }
                try {
                    for (InstalledApps.Entry entry : InstalledApps.all(this.act)) {
                        try {
                            ApplicationInfo applicationInfo2 = packageManager.getApplicationInfo(entry.pkg, 0);
                            long length2 = 0;
                            if (applicationInfo2.sourceDir != null) {
                                File file2 = new File(applicationInfo2.sourceDir);
                                if (file2.isFile() && file2.canRead()) {
                                    length2 = file2.length();
                                }
                            }
                            arrayList.add(new SharePicker.Raw(entry.pkg, entry.label, true, length2));
                        } catch (PackageManager.NameNotFoundException e3) {
                        }
                    }
                } catch (Exception e4) {
                    // M2: keep the partial list (and self label/size) and post below.
                }
            } catch (PackageManager.NameNotFoundException e5) {
                string = packageName;
            }
        } catch (Exception e6) {
            string = packageName;
        }
        final List listShape = SharePicker.shape(SharePicker.prependSelf(arrayList, packageName, string, length), packageName);
        this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                ShareAppPanel.this.lambda$loadAsync$2(listShape);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadAsync$2(List list) {
        this.loading = false;
        if (this.closed) {
            return;
        }
        renderPicker(list);
        AppListStore.refreshAsync(this.act, new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                ShareAppPanel.this.lambda$loadAsync$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadAsync$1() {
        if (this.closed || !this.panelVisible || this.phase != 0) {
            return;
        }
        loadAsync();
    }

    private void renderPicker(List<SharePicker.Row> list) {
        this.listBox.removeAllViews();
        if (list.isEmpty()) {
            this.statusLine.setText("No shareable apps were found on this phone.");
            return;
        }
        this.statusLine.setText("Choose an app to share.");
        boolean z = true;
        for (final SharePicker.Row row : list) {
            if (!z) {
                this.listBox.addView(Ui.divider(this.act));
            }
            LinearLayout linearLayoutRow = Ui.row(this.act);
            linearLayoutRow.setPadding(0, Ui.dp(this.act, 10.0f), 0, Ui.dp(this.act, 10.0f));
            ImageView imageView = new ImageView(this.act);
            imageView.setImageDrawable(InstalledApps.iconFor(this.act, row.pkg));
            int iDp = Ui.dp(this.act, 40.0f);
            linearLayoutRow.addView(imageView, new LinearLayout.LayoutParams(iDp, iDp));
            LinearLayout linearLayoutColumn = Ui.column(this.act);
            linearLayoutColumn.setBackgroundColor(0);
            linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), 0, 0, 0);
            linearLayoutColumn.addView(Ui.text(this.act, row.label, 16.0f, Ui.TEXT));
            TextView textViewText = Ui.text(this.act, row.pkg + "  ·  " + SharePayload.formatSize(row.apkSizeBytes), 12.0f, Ui.DIM);
            textViewText.setTypeface(Typeface.MONOSPACE);
            linearLayoutColumn.addView(textViewText);
            linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ShareAppPanel.this.lambda$renderPicker$4(row, view);
                }
            });
            this.listBox.addView(linearLayoutRow);
            z = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderPicker$4(SharePicker.Row row, View view) {
        showMethods(row);
    }

    /* JADX WARN: Code duplicated, block: B:16:0x0048  */
    private void hostControlApk() {
        long length;
        String packageName = this.act.getPackageName();
        String string = "Control";
        try {
            ApplicationInfo applicationInfo = this.act.getPackageManager().getApplicationInfo(packageName, 0);
            CharSequence applicationLabel = this.act.getPackageManager().getApplicationLabel(applicationInfo);
            if (applicationLabel != null && applicationLabel.length() > 0) {
                string = applicationLabel.toString();
            }
            if (applicationInfo.sourceDir != null) {
                File file = new File(applicationInfo.sourceDir);
                if (file.isFile() && file.canRead()) {
                    length = file.length();
                } else {
                    length = 0;
                }
            } else {
                length = 0;
            }
        } catch (Exception e) {
            length = 0;
        }
        if (length <= 0) {
            Toast.makeText(this.act, "Control's APK file can't be read, so it can't be hosted.", 1).show();
        } else {
            showMethods(new SharePicker.Row(packageName, string, length));
            startHotspot();
        }
    }

    private void showMethods(SharePicker.Row row) {
        File file = null;
        try {
            ApplicationInfo applicationInfo = this.act.getPackageManager().getApplicationInfo(row.pkg, 0);
            if (applicationInfo.sourceDir != null) {
                File file2 = new File(applicationInfo.sourceDir);
                if (file2.isFile() && file2.canRead()) {
                    file = file2;
                }
            }
        } catch (Exception e) {
        }
        if (file == null) {
            Toast.makeText(this.act, "That app's file can't be read, so it can't be shared.", 1).show();
            return;
        }
        this.selected = row;
        this.selectedApk = file;
        this.phase = 1;
        this.listBox.setVisibility(8);
        this.statusLine.setVisibility(8);
        this.methodsBox.removeAllViews();
        this.methodsBox.setVisibility(0);
        LinearLayout linearLayoutRow = Ui.row(this.act);
        ImageView imageView = new ImageView(this.act);
        imageView.setImageDrawable(InstalledApps.iconFor(this.act, row.pkg));
        int iDp = Ui.dp(this.act, 46.0f);
        linearLayoutRow.addView(imageView, new LinearLayout.LayoutParams(iDp, iDp));
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), 0, 0, 0);
        TextView textViewText = Ui.text(this.act, row.label, 20.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutColumn.addView(textViewText);
        TextView textViewText2 = Ui.text(this.act, row.pkg + "  ·  " + SharePayload.formatSize(row.apkSizeBytes), 13.0f, Ui.DIM);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(textViewText2);
        linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.setGravity(16);
        this.methodsBox.addView(linearLayoutRow);
        Button button = Ui.button(this.act, "Share…", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ShareAppPanel.this.lambda$showMethods$5(view);
            }
        });
        this.methodsBox.addView(button, Ui.wrap(0, 20, 0, 0, this.act));
        this.methodsBox.addView(Ui.body(this.act, "Sends the app through Android's share sheet — Bluetooth, Quick Share, or anything else on this phone. The other phone allows the install once when Android asks. The file is the same signed build already on this phone, so updates install cleanly."), Ui.wrap(0, 8, 0, 0, this.act));
        Button button2 = Ui.button(this.act, "Hotspot + QR", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ShareAppPanel.this.lambda$showMethods$6(view);
            }
        });
        this.methodsBox.addView(button2, Ui.wrap(0, 20, 0, 0, this.act));
        this.methodsBox.addView(Ui.body(this.act, "No app needed on the other phone, and no data needed on either end. This phone starts an open hotspot with no password and no internet, then shows two codes: one joins the hotspot, one opens the download page. The hotspot stops when you leave this card or close Settings."), Ui.wrap(0, 8, 0, 0, this.act));
        this.hotspotStatus = Ui.text(this.act, "", 13.0f, Ui.ACCENT);
        this.hotspotStatus.setTypeface(Typeface.MONOSPACE);
        this.methodsBox.addView(this.hotspotStatus, Ui.wrap(0, 12, 0, 0, this.act));
        this.hotspotPanel = Ui.column(this.act);
        this.hotspotPanel.setBackgroundColor(0);
        this.methodsBox.addView(this.hotspotPanel, Ui.wrap(0, 4, 0, 0, this.act));
        Button buttonSmallButton = Ui.smallButton(this.act, "Choose a different app");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ShareAppPanel.this.lambda$showMethods$7(view);
            }
        });
        this.methodsBox.addView(buttonSmallButton, Ui.wrap(0, 16, 0, 0, this.act));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMethods$5(View view) {
        shareViaSheet();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMethods$6(View view) {
        startHotspot();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMethods$7(View view) {
        stopSharing();
        showPicker();
    }

    private void shareViaSheet() {
        if (this.selected == null || this.selectedApk == null) {
            return;
        }
        Uri uriRegister = ApkShareProvider.register(this.selectedApk, this.selected.pkg + ".apk");
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType(SharePayload.APK_MIME);
        intent.putExtra("android.intent.extra.STREAM", uriRegister);
        intent.putExtra("android.intent.extra.SUBJECT", this.selected.label);
        intent.setClipData(ClipData.newRawUri("", uriRegister));
        intent.addFlags(1);
        Intent intentCreateChooser = Intent.createChooser(intent, "Share " + this.selected.label);
        intentCreateChooser.addFlags(1);
        try {
            this.act.startActivity(intentCreateChooser);
        } catch (Exception e) {
            Toast.makeText(this.act, "No app on this phone can share a file.", 1).show();
        }
    }

    private boolean hasHotspotPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            return this.act.checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") == 0;
        }
        return this.act.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
    }

    private void startHotspot() {
        if (this.selected == null || this.selectedApk == null || !this.hotspotState.requestStart()) {
            return;
        }
        if (!hasHotspotPermission()) {
            this.hotspotState.onFailed();
            this.hotspotStatus.setText("Nearby-device permission is off, so the hotspot can't start. Turn it on in Settings and try again — or use Share… above instead.");
            return;
        }
        WifiManager wifiManager = (WifiManager) this.act.getApplicationContext().getSystemService("wifi");
        if (wifiManager == null) {
            this.hotspotState.onFailed();
            this.hotspotStatus.setText("This phone has no Wi-Fi service to start a hotspot with. Use Share… above instead.");
            return;
        }
        this.hotspotStatus.setText("Starting the open hotspot…");
        try {
            if (!startOpenHotspot(wifiManager, new AnonymousClass1())) {
                this.hotspotState.onFailed();
                this.hotspotStatus.setText("Android refused an open hotspot on this phone. Use Share… above instead.");
            }
        } catch (SecurityException e) {
            this.hotspotState.onFailed();
            this.hotspotStatus.setText("Android refused the hotspot. Use Share… above instead.");
        } catch (Exception e2) {
            this.hotspotState.onFailed();
            this.hotspotStatus.setText("The hotspot couldn't start. Use Share… above instead.");
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.ShareAppPanel$1, reason: invalid class name */
    class AnonymousClass1 extends WifiManager.LocalOnlyHotspotCallback {
        AnonymousClass1() {
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onStarted(WifiManager.LocalOnlyHotspotReservation localOnlyHotspotReservation) {
            MeshHotspotGuard.lohsStarted("shareapp");
            ShareAppPanel.this.reservation = localOnlyHotspotReservation;
            ShareAppPanel.this.onHotspotStarted(localOnlyHotspotReservation);
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onStopped() {
            MeshHotspotGuard.lohsStopped("shareapp");
            ShareAppPanel.this.stopServerOnly();
            ShareAppPanel.this.hotspotState.onStopped();
            ShareAppPanel.this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onStopped$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStopped$0() {
            ShareAppPanel.this.setHotspotStatus("The hotspot stopped.");
            if (ShareAppPanel.this.hotspotPanel != null) {
                ShareAppPanel.this.hotspotPanel.removeAllViews();
            }
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onFailed(final int i) {
            MeshHotspotGuard.lohsStopped("shareapp");
            ShareAppPanel.this.hotspotState.onFailed();
            ShareAppPanel.this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onFailed$1(i);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFailed$1(int i) {
            ShareAppPanel.this.setHotspotStatus("The open hotspot couldn't start (" + ShareAppPanel.this.hotspotFailureWords(i) + "). Use Share… above instead.");
        }
    }

    private boolean startOpenHotspot(WifiManager wifiManager, WifiManager.LocalOnlyHotspotCallback localOnlyHotspotCallback) {
        try {
            Object objBuildOpenSoftApConfig = buildOpenSoftApConfig();
            if (objBuildOpenSoftApConfig == null) {
                return false;
            }
            WifiManager.class.getMethod("startLocalOnlyHotspotWithConfiguration", SoftApConfiguration.class, Executor.class, WifiManager.LocalOnlyHotspotCallback.class).invoke(wifiManager, objBuildOpenSoftApConfig, this.act.getMainExecutor(), localOnlyHotspotCallback);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Object buildOpenSoftApConfig() {
        try {
            Class<?> cls = Class.forName("android.net.wifi.SoftApConfiguration$Builder");
            Object objNewInstance = cls.getConstructor(new Class[0]).newInstance(new Object[0]);
            Object objWifiSsid = wifiSsid("Control");
            if (objWifiSsid != null) {
                cls.getMethod("setWifiSsid", objWifiSsid.getClass()).invoke(objNewInstance, objWifiSsid);
            }
            cls.getMethod("setPassphrase", String.class, Integer.TYPE).invoke(objNewInstance, null, 0);
            return cls.getMethod("build", new Class[0]).invoke(objNewInstance, new Object[0]);
        } catch (Exception e) {
            return null;
        }
    }

    private Object wifiSsid(String str) {
        try {
            Class<?> cls = Class.forName("android.net.wifi.WifiSsid");
            try {
                return cls.getMethod("fromString", String.class).invoke(null, str);
            } catch (Exception e) {
                return cls.getMethod("fromBytes", byte[].class).invoke(null, str.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e2) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String hotspotFailureWords(int i) {
        switch (i) {
            case 1:
                return "no Wi-Fi channel is free right now";
            case 4:
                return "tethering is not allowed on this phone";
            default:
                return "the system gave no reason";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:16:0x002e A[Catch: Exception -> 0x0050, TryCatch #0 {Exception -> 0x0050, blocks: (B:12:0x0020, B:14:0x0026, B:19:0x003c, B:16:0x002e, B:18:0x0034), top: B:65:0x0020 }] */
    /* JADX WARN: Code duplicated, block: B:18:0x0034 A[Catch: Exception -> 0x0050, TryCatch #0 {Exception -> 0x0050, blocks: (B:12:0x0020, B:14:0x0026, B:19:0x003c, B:16:0x002e, B:18:0x0034), top: B:65:0x0020 }] */
    /* JADX WARN: Code duplicated, block: B:22:0x004a  */
    /* JADX WARN: Code duplicated, block: B:23:0x004c  */
    /* JADX WARN: Code duplicated, block: B:32:0x005a  */
    /* JADX WARN: Code duplicated, block: B:34:0x0060 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:35:0x0062  */
    /* JADX WARN: Code duplicated, block: B:36:0x0067  */
    /* JADX WARN: Code duplicated, block: B:38:0x006a  */
    /* JADX WARN: Code duplicated, block: B:39:0x006d  */
    /* JADX WARN: Code duplicated, block: B:42:0x0074  */
    /* JADX WARN: Code duplicated, block: B:45:0x007c  */
    /* JADX WARN: Code duplicated, block: B:52:0x0088  */
    /* JADX WARN: Code duplicated, block: B:55:0x008d  */
    public void onHotspotStarted(WifiManager.LocalOnlyHotspotReservation localOnlyHotspotReservation) {
        // M2: jadx duplicated the WifiConfiguration fallback and the fail tail into
        // every catch block and inverted the SSID null checks (ssid != null ||
        // ssid.isEmpty() both NPEs on null and fails every real SSID). Restored:
        // SoftApConfiguration first, legacy WifiConfiguration fallback when the SSID
        // is missing, fail only when there is no SSID or a secured network has no
        // passphrase to share. z/open = security type 0 (open) or empty passphrase.
        String ssid = null;
        String passphrase = "";
        boolean open = false;
        SoftApConfiguration softApConfiguration = null;
        if (localOnlyHotspotReservation != null) {
            try {
                softApConfiguration = localOnlyHotspotReservation.getSoftApConfiguration();
            } catch (Exception e) {
                softApConfiguration = null;
            }
        }
        if (softApConfiguration != null) {
            try {
                ssid = stripQuotes(softApConfiguration.getSsid());
                if (ssid == null || ssid.isEmpty() || "<unknown ssid>".equals(ssid)) {
                    WifiSsid wifiSsid = softApConfiguration.getWifiSsid();
                    if (wifiSsid != null) {
                        ssid = stripQuotes(wifiSsid.toString());
                    }
                }
                passphrase = stripQuotes(softApConfiguration.getPassphrase());
                try {
                    open = softApConfiguration.getSecurityType() == 0;
                } catch (Exception e2) {
                    open = false;
                }
            } catch (Exception e3) {
                ssid = null; // M2: force the WifiConfiguration fallback below
                passphrase = "";
                open = false;
            }
        }
        if (ssid == null || ssid.isEmpty()) {
            WifiConfiguration wifiConfiguration = localOnlyHotspotReservation != null ? localOnlyHotspotReservation.getWifiConfiguration() : null;
            ssid = stripQuotes(wifiConfiguration != null ? wifiConfiguration.SSID : null);
            passphrase = stripQuotes(wifiConfiguration != null ? wifiConfiguration.preSharedKey : null);
            open = passphrase == null || passphrase.isEmpty();
        }
        final String ssidFinal = ssid;
        final String passphraseFinal = passphrase != null ? passphrase : "";
        if (ssidFinal == null || ssidFinal.isEmpty() || (!open && passphraseFinal.isEmpty())) {
            this.hotspotState.onFailed();
            stopReservationOnly();
            this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    ShareAppPanel.this.lambda$onHotspotStarted$8();
                }
            });
            return;
        }
        new Thread(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                ShareAppPanel.this.lambda$onHotspotStarted$12(ssidFinal, passphraseFinal);
            }
        }, "share-hotspot-start").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$8() {
        setHotspotStatus("The hotspot started but gave no name to share. Use Share… above instead.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$12(final String str, final String str2) {
        InetAddress inetAddressResolveHotspotAddress = null;
        for (int i = 0; i < 8 && inetAddressResolveHotspotAddress == null && !this.closed && this.panelVisible; i++) {
            inetAddressResolveHotspotAddress = resolveHotspotAddress();
            if (inetAddressResolveHotspotAddress == null) {
                try {
                    Thread.sleep(500L);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }
        if (inetAddressResolveHotspotAddress == null) {
            this.hotspotState.onFailed();
            stopReservationOnly();
            this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    ShareAppPanel.this.lambda$onHotspotStarted$9();
                }
            });
            return;
        }
        try {
            ShareHttpServer shareHttpServer = new ShareHttpServer(inetAddressResolveHotspotAddress, this.selectedApk, this.selected.label, SharePayload.formatSize(this.selected.apkSizeBytes), this.selected.pkg + ".apk");
            shareHttpServer.start();
            this.httpServer = shareHttpServer;
            if (!this.hotspotState.onStarted()) {
                stopServerOnly();
                stopReservationOnly();
            } else {
                final String strDownloadUrl = SharePayload.downloadUrl(inetAddressResolveHotspotAddress.getHostAddress(), this.httpServer.port());
                this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda7
                    @Override // java.lang.Runnable
                    public final void run() {
                        ShareAppPanel.this.lambda$onHotspotStarted$11(str, str2, strDownloadUrl);
                    }
                });
            }
        } catch (Exception e2) {
            this.hotspotState.onFailed();
            stopReservationOnly();
            this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    ShareAppPanel.this.lambda$onHotspotStarted$10();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$9() {
        setHotspotStatus("The hotspot started but this phone couldn't find its own hotspot address. Use Share… above instead.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$10() {
        setHotspotStatus("The download page couldn't start. Use Share… above instead.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$11(String str, String str2, String str3) {
        if (this.closed || !this.panelVisible || this.phase != 1 || this.hotspotPanel == null) {
            stopSharing();
        } else {
            showHotspotPanel(str, str2, str3);
        }
    }

    private InetAddress resolveHotspotAddress() {
        try {
            ArrayList arrayList = new ArrayList();
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterfaceNextElement = networkInterfaces.nextElement();
                ArrayList arrayList2 = new ArrayList();
                Enumeration<InetAddress> inetAddresses = networkInterfaceNextElement.getInetAddresses();
                while (inetAddresses.hasMoreElements()) {
                    InetAddress inetAddressNextElement = inetAddresses.nextElement();
                    if (inetAddressNextElement instanceof Inet4Address) {
                        arrayList2.add(inetAddressNextElement.getHostAddress());
                    }
                }
                arrayList.add(new ShareHotspotState.Iface(networkInterfaceNextElement.getName(), networkInterfaceNextElement.isUp(), arrayList2));
            }
            String strPickAddress = ShareHotspotState.pickAddress(arrayList);
            if (strPickAddress == null) {
                return null;
            }
            return InetAddress.getByName(strPickAddress);
        } catch (Exception e) {
            return null;
        }
    }

    private static String stripQuotes(String str) {
        return SharePayload.stripQuotes(str);
    }

    private void showHotspotPanel(String str, String str2, String str3) {
        this.hotspotStatus.setText("Hotspot is on and the APK server is running. The other phone joins it, then scans the download code — the download starts right away.");
        this.hotspotPanel.removeAllViews();
        TextView textViewText = Ui.text(this.act, "Network: " + str + "\nPassword: " + ((str2 == null || str2.isEmpty()) ? "none — open network" : str2), 14.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        this.hotspotPanel.addView(textViewText, Ui.wrap(0, 8, 0, 0, this.act));
        this.hotspotPanel.addView(Ui.text(this.act, "1 — Scan this code to join the hotspot", 15.0f, Ui.TEXT), Ui.wrap(0, 16, 0, 6, this.act));
        ImageView imageView = new ImageView(this.act);
        int iDp = Ui.dp(this.act, 260.0f);
        this.hotspotPanel.addView(imageView, new LinearLayout.LayoutParams(iDp, iDp));
        renderQrAsync(SharePayload.wifiConfig(str, str2), iDp, imageView, "Couldn't draw the join code — join the network above by hand.");
        this.hotspotPanel.addView(Ui.text(this.act, "2 — Then scan this code to download", 15.0f, Ui.TEXT), Ui.wrap(0, 16, 0, 6, this.act));
        ImageView imageView2 = new ImageView(this.act);
        int iDp2 = Ui.dp(this.act, 200.0f);
        this.hotspotPanel.addView(imageView2, new LinearLayout.LayoutParams(iDp2, iDp2));
        if (str3 != null) {
            renderQrAsync(str3, iDp2, imageView2, "Couldn't draw the download code — type the address below.");
            TextView textViewText2 = Ui.text(this.act, str3, 13.0f, Ui.DIM);
            textViewText2.setTypeface(Typeface.MONOSPACE);
            this.hotspotPanel.addView(textViewText2, Ui.wrap(0, 6, 0, 0, this.act));
        } else {
            this.hotspotPanel.addView(Ui.body(this.act, "The download address couldn't be built. Stop sharing and try again, or use Share… above."), Ui.wrap(0, 6, 0, 0, this.act));
        }
        Button button = Ui.button(this.act, "Stop sharing", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ShareAppPanel.this.lambda$showHotspotPanel$13(view);
            }
        });
        this.hotspotPanel.addView(button, Ui.wrap(0, 20, 0, 0, this.act));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHotspotPanel$13(View view) {
        stopSharing();
        this.hotspotStatus.setText("The hotspot stopped.");
        this.hotspotPanel.removeAllViews();
    }

    private void renderQrAsync(final String str, final int i, final ImageView imageView, final String str2) {
        new Thread(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                ShareAppPanel.this.lambda$renderQrAsync$15(str, i, imageView, str2);
            }
        }, "share-qr-render").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderQrAsync$15(String str, int i, final ImageView imageView, final String str2) {
        final Bitmap bitmapRender = QrRender.render(str, i);
        this.ui.post(new Runnable() { // from class: app.control.launcher.ShareAppPanel$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                ShareAppPanel.this.lambda$renderQrAsync$14(bitmapRender, imageView, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderQrAsync$14(Bitmap bitmap, ImageView imageView, String str) {
        if (this.closed) {
            return;
        }
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setVisibility(8);
            Toast.makeText(this.act, str, 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setHotspotStatus(String str) {
        if (!this.closed && this.hotspotStatus != null) {
            this.hotspotStatus.setText(str);
        }
    }

    public void stopSharing() {
        if (this.hotspotState.requestStop() || this.hotspotState.state() != ShareHotspotState.State.IDLE) {
            stopServerOnly();
            stopReservationOnly();
            this.hotspotState.onStopped();
        } else {
            stopServerOnly();
            stopReservationOnly();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopServerOnly() {
        ShareHttpServer shareHttpServer = this.httpServer;
        this.httpServer = null;
        if (shareHttpServer != null) {
            shareHttpServer.stop();
        }
    }

    private void stopReservationOnly() {
        WifiManager.LocalOnlyHotspotReservation localOnlyHotspotReservation = this.reservation;
        this.reservation = null;
        if (localOnlyHotspotReservation != null) {
            try {
                localOnlyHotspotReservation.close();
            } catch (Exception e) {
            }
        }
    }
}
