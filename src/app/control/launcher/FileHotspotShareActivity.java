/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;

public class FileHotspotShareActivity extends ThemedActivity {
    public static final String EXTRA_PATH = "control.files_share_path";
    private boolean closed;
    private LinearLayout panel;
    private WifiManager.LocalOnlyHotspotReservation reservation;
    private File root;
    private FileShareServer server;
    private TextView status;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ShareHotspotState hotspotState = new ShareHotspotState();

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PATH);
        this.root = stringExtra != null ? new File(stringExtra) : null;
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        linearLayoutColumn.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f));
        linearLayoutColumn.addView(Ui.text(this, "Share over hotspot", 24.0f, Ui.TEXT));
        this.status = Ui.body(this, "");
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 6, 0, 8, this));
        ScrollView scrollView = new ScrollView(this);
        this.panel = Ui.column(this);
        scrollView.addView(this.panel);
        linearLayoutColumn.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        setContentView(linearLayoutColumn);
        if (this.root == null || !this.root.exists()) {
            this.status.setText("That file or folder is gone. Go back and pick another.");
        } else {
            this.status.setText("Sharing " + this.root.getName() + ". Starting the hotspot…");
            startHotspot();
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.closed = true;
        stopSharing();
        super.onDestroy();
    }

    private boolean hasHotspotPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            return checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") == 0;
        }
        return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
    }

    private void startHotspot() {
        if (this.hotspotState.requestStart()) {
            if (!hasHotspotPermission()) {
                this.hotspotState.onFailed();
                this.status.setText("Nearby-device permission is off, so the hotspot can't start. Turn it on in Settings and try again.");
                return;
            }
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService("wifi");
            if (wifiManager == null) {
                this.hotspotState.onFailed();
                this.status.setText("This phone has no Wi-Fi service to start a hotspot with.");
            } else {
                try {
                    wifiManager.startLocalOnlyHotspot(new AnonymousClass1(), new Handler(Looper.getMainLooper()));
                } catch (Exception e) {
                    this.hotspotState.onFailed();
                    this.status.setText("Android refused the hotspot.");
                }
            }
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.FileHotspotShareActivity$1, reason: invalid class name */
    class AnonymousClass1 extends WifiManager.LocalOnlyHotspotCallback {
        AnonymousClass1() {
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onStarted(WifiManager.LocalOnlyHotspotReservation localOnlyHotspotReservation) {
            MeshHotspotGuard.lohsStarted("fileshare");
            FileHotspotShareActivity.this.reservation = localOnlyHotspotReservation;
            FileHotspotShareActivity.this.onHotspotStarted(localOnlyHotspotReservation.getWifiConfiguration());
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onStopped() {
            MeshHotspotGuard.lohsStopped("fileshare");
            FileHotspotShareActivity.this.stopServerOnly();
            FileHotspotShareActivity.this.hotspotState.onStopped();
            FileHotspotShareActivity.this.ui.post(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onStopped$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStopped$0() {
            if (!FileHotspotShareActivity.this.closed) {
                FileHotspotShareActivity.this.status.setText("The hotspot stopped.");
            }
        }

        @Override // android.net.wifi.WifiManager.LocalOnlyHotspotCallback
        public void onFailed(int i) {
            MeshHotspotGuard.lohsStopped("fileshare");
            FileHotspotShareActivity.this.hotspotState.onFailed();
            FileHotspotShareActivity.this.ui.post(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onFailed$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFailed$1() {
            if (!FileHotspotShareActivity.this.closed) {
                FileHotspotShareActivity.this.status.setText("The hotspot couldn't start.");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onHotspotStarted(WifiConfiguration wifiConfiguration) {
        final String strStripQuotes = SharePayload.stripQuotes(wifiConfiguration != null ? wifiConfiguration.SSID : null);
        final String strStripQuotes2 = SharePayload.stripQuotes(wifiConfiguration != null ? wifiConfiguration.preSharedKey : null);
        if (strStripQuotes == null || strStripQuotes.isEmpty() || strStripQuotes2 == null || strStripQuotes2.isEmpty()) {
            this.hotspotState.onFailed();
            stopReservationOnly();
            this.ui.post(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    FileHotspotShareActivity.this.lambda$onHotspotStarted$0();
                }
            });
            return;
        }
        new Thread(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                FileHotspotShareActivity.this.lambda$onHotspotStarted$4(strStripQuotes, strStripQuotes2);
            }
        }, "file-hotspot-start").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$0() {
        if (!this.closed) {
            this.status.setText("The hotspot started but gave no name or password to share.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$4(final String str, final String str2) {
        InetAddress inetAddressResolveHotspotAddress = null;
        for (int i = 0; i < 8 && inetAddressResolveHotspotAddress == null && !this.closed; i++) {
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
            this.ui.post(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    FileHotspotShareActivity.this.lambda$onHotspotStarted$1();
                }
            });
            return;
        }
        try {
            FileShareServer fileShareServer = new FileShareServer(InetAddress.getByName("0.0.0.0"), this.root, "");
            fileShareServer.start();
            this.server = fileShareServer;
            if (!this.hotspotState.onStarted()) {
                stopServerOnly();
                stopReservationOnly();
            } else {
                final String str3 = "http://" + inetAddressResolveHotspotAddress.getHostAddress() + ":" + this.server.port() + SharePayload.PAGE_PATH;
                this.ui.post(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        FileHotspotShareActivity.this.lambda$onHotspotStarted$3(str, str2, str3);
                    }
                });
            }
        } catch (Exception e2) {
            this.hotspotState.onFailed();
            stopReservationOnly();
            this.ui.post(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    FileHotspotShareActivity.this.lambda$onHotspotStarted$2();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$1() {
        if (!this.closed) {
            this.status.setText("The hotspot started but this phone couldn't find its own hotspot address.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$2() {
        if (!this.closed) {
            this.status.setText("The file page couldn't start.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHotspotStarted$3(String str, String str2, String str3) {
        if (this.closed) {
            stopSharing();
        } else {
            showPanel(str, str2, str3);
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

    private void showPanel(String str, String str2, String str3) {
        this.status.setText("Hotspot is on. The other device joins it, then opens the file page — no internet involved.");
        this.panel.removeAllViews();
        TextView textViewText = Ui.text(this, "Network: " + str + "\nPassword: " + str2, 14.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        this.panel.addView(textViewText, Ui.wrap(0, 8, 0, 0, this));
        this.panel.addView(Ui.text(this, "1 — Scan to join the hotspot", 15.0f, Ui.TEXT), Ui.wrap(0, 16, 0, 6, this));
        ImageView imageView = new ImageView(this);
        int iDp = Ui.dp(this, 260.0f);
        this.panel.addView(imageView, new LinearLayout.LayoutParams(iDp, iDp));
        renderQrAsync(SharePayload.wifiConfig(str, str2), iDp, imageView);
        this.panel.addView(Ui.text(this, "2 — Then scan to open the files", 15.0f, Ui.TEXT), Ui.wrap(0, 16, 0, 6, this));
        ImageView imageView2 = new ImageView(this);
        int iDp2 = Ui.dp(this, 200.0f);
        this.panel.addView(imageView2, new LinearLayout.LayoutParams(iDp2, iDp2));
        renderQrAsync(str3, iDp2, imageView2);
        TextView textViewText2 = Ui.text(this, str3, 13.0f, Ui.DIM);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        this.panel.addView(textViewText2, Ui.wrap(0, 6, 0, 0, this));
        this.panel.addView(Ui.body(this, "If the other device shows a different gateway address, open http://<that gateway>:" + this.server.port() + "/ instead."), Ui.wrap(0, 6, 0, 0, this));
        Button button = Ui.button(this, "Stop sharing", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileHotspotShareActivity.this.lambda$showPanel$5(view);
            }
        });
        this.panel.addView(button, Ui.wrap(0, 20, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showPanel$5(View view) {
        stopSharing();
        this.status.setText("The hotspot stopped.");
        this.panel.removeAllViews();
    }

    private void renderQrAsync(final String str, final int i, final ImageView imageView) {
        new Thread(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                FileHotspotShareActivity.this.lambda$renderQrAsync$7(str, i, imageView);
            }
        }, "file-share-qr").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderQrAsync$7(String str, int i, final ImageView imageView) {
        final Bitmap bitmapRender = QrRender.render(str, i);
        this.ui.post(new Runnable() { // from class: app.control.launcher.FileHotspotShareActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                FileHotspotShareActivity.this.lambda$renderQrAsync$6(bitmapRender, imageView);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderQrAsync$6(Bitmap bitmap, ImageView imageView) {
        if (this.closed) {
            return;
        }
        if (bitmap == null) {
            imageView.setVisibility(8);
        } else {
            imageView.setImageBitmap(bitmap);
        }
    }

    private void stopSharing() {
        stopServerOnly();
        stopReservationOnly();
        this.hotspotState.onStopped();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopServerOnly() {
        if (this.server != null) {
            this.server.stop();
            this.server = null;
        }
    }

    private void stopReservationOnly() {
        if (this.reservation != null) {
            try {
                this.reservation.close();
            } catch (Exception e) {
            }
            this.reservation = null;
        }
    }
}
