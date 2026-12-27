/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

public class PsiphonShareActivity extends ThemedActivity {
    private Button autoOffBtn;
    private TextView body;
    private Button toggle;
    private volatile String probeLine = "Psiphon proxy: checking…";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { // from class: app.control.launcher.PsiphonShareActivity.1
        @Override // java.lang.Runnable
        public void run() {
            PsiphonShareActivity.this.refresh();
            PsiphonShareActivity.this.handler.postDelayed(this, CamProxy.ANNOUNCE_INTERVAL_MS);
        }
    };

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewText = Ui.text(this, "Share Psiphon hotspot", 24.0f, Ui.TEXT);
        Ui.display(textViewText);
        linearLayoutColumn.addView(textViewText);
        linearLayoutColumn.addView(Ui.body(this, "Android hotspot traffic bypasses VPN apps, so a normal hotspot would NOT go through Psiphon — and no device-owner or shell road changes that without root. This instead hosts a WPA2 hotspot and forwards proxy ports to Psiphon's local proxies on this phone. Clients join, set the proxy below, and their proxied traffic exits through Psiphon. Apps that ignore the proxy are not covered."));
        this.body = Ui.text(this, "", 15.0f, Ui.TEXT);
        this.body.setTextIsSelectable(true);
        this.body.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.35f);
        this.body.setPadding(0, Ui.dp(this, 14.0f), 0, Ui.dp(this, 14.0f));
        linearLayoutColumn.addView(this.body);
        this.toggle = Ui.button(this, "Start hotspot share", true);
        this.toggle.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PsiphonShareActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                PsiphonShareActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(this.toggle);
        Button button = Ui.button(this, "Open Psiphon", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PsiphonShareActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                PsiphonShareActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button);
        this.autoOffBtn = Ui.button(this, "", false);
        this.autoOffBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PsiphonShareActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                PsiphonShareActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(this.autoOffBtn);
        Button button2 = Ui.button(this, "Copy client instructions", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PsiphonShareActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                PsiphonShareActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutColumn.addView(button2);
        linearLayoutColumn.addView(Ui.settingsBackButton(this));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        probe();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        if (PsiphonShare.running) {
            PsiphonShare.stop(this);
        } else {
            if (!PsiphonShare.hasPermission(this)) {
                requestPermissions(new String[]{"android.permission.NEARBY_WIFI_DEVICES", "android.permission.ACCESS_FINE_LOCATION"}, 4712);
            }
            PsiphonShare.start(this);
        }
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        String strPsiphonPackage = PsiphonShare.psiphonPackage(this);
        if (strPsiphonPackage == null) {
            Toast.makeText(this, "Psiphon isn't installed.", 1).show();
            return;
        }
        Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(strPsiphonPackage);
        if (launchIntentForPackage != null) {
            startActivity(launchIntentForPackage);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        int i = 30;
        if (PsiphonShare.autoOffMinutes != 0) {
            i = PsiphonShare.autoOffMinutes == 30 ? 60 : 0;
        }
        PsiphonShare.setAutoOff(this, i);
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
        if (clipboardManager != null) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("Psiphon hotspot", PsiphonShare.instructions()));
            Toast.makeText(this, "Copied.", 0).show();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.handler.removeCallbacks(this.tick);
        this.handler.post(this.tick);
        probe();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.handler.removeCallbacks(this.tick);
        super.onPause();
    }

    private void probe() {
        new Thread(new Runnable() { // from class: app.control.launcher.PsiphonShareActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                PsiphonShareActivity.this.lambda$probe$4();
            }
        }, "psiphon-probe").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$probe$4() {
        String str;
        boolean zProbePort = PsiphonShare.probePort(PsiphonShare.PSIPHON_HTTP_PORT);
        boolean zProbePort2 = PsiphonShare.probePort(PsiphonShare.PSIPHON_SOCKS_PORT);
        String str2 = zProbePort ? "answering" : "not answering";
        String str3 = zProbePort2 ? "answering" : "not answering";
        if (zProbePort || zProbePort2) {
            str = ".";
        } else {
            str = " — connect Psiphon first, then start the share.";
        }
        this.probeLine = "Psiphon local proxy: HTTP 127.0.0.1:8080 " + str2 + ", SOCKS 127.0.0.1:1080 " + str3 + str;
        this.handler.post(new Runnable() { // from class: app.control.launcher.PsiphonShareActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                PsiphonShareActivity.this.refresh();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refresh() {
        String str;
        String strPsiphonPackage = PsiphonShare.psiphonPackage(this);
        StringBuilder sb = new StringBuilder();
        sb.append("Status: ").append(PsiphonShare.status).append("\n\n");
        StringBuilder sbAppend = sb.append("Psiphon app: ");
        if (strPsiphonPackage == null) {
            strPsiphonPackage = "not installed";
        }
        sbAppend.append(strPsiphonPackage).append(StringUtils.LF);
        sb.append("VPN active on this phone: ").append(PsiphonShare.vpnActive(this) ? BooleanUtils.YES : BooleanUtils.NO).append(StringUtils.LF);
        sb.append(this.probeLine).append(StringUtils.LF);
        if (PsiphonShare.running) {
            long jCurrentTimeMillis = (System.currentTimeMillis() - PsiphonShare.startedAtMs) / 1000;
            sb.append("\nHotspot SSID: ").append(PsiphonShare.ssid).append("\nPassword: ").append(PsiphonShare.password).append("\nProxy host: ").append(PsiphonShare.gatewayIp.isEmpty() ? "(detecting…)" : PsiphonShare.gatewayIp).append("\nHTTP proxy port: ").append(PsiphonShare.HTTP_FWD_PORT).append("\nSOCKS5 port: ").append(PsiphonShare.SOCKS_FWD_PORT).append("\nRunning: ").append(jCurrentTimeMillis / 60).append("m ").append(jCurrentTimeMillis % 60).append("s").append("\nConnections: ").append(PsiphonShare.connectionsActive.get()).append(" active, ").append(PsiphonShare.connectionsTotal.get()).append(" total").append("\nData: up ").append(human(PsiphonShare.bytesUp.get())).append(", down ").append(human(PsiphonShare.bytesDown.get())).append("\n\nClient instructions:\n").append(PsiphonShare.instructions());
        }
        this.body.setText(sb.toString());
        this.toggle.setText(PsiphonShare.running ? "Stop hotspot share" : "Start hotspot share");
        Button button = this.autoOffBtn;
        if (PsiphonShare.autoOffMinutes == 0) {
            str = "never";
        } else {
            str = PsiphonShare.autoOffMinutes + " minutes";
        }
        button.setText("Auto-off: " + str + " (tap to change)");
    }

    private static String human(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        return String.format(Locale.US, "%.2f MB", Double.valueOf(j / 1048576.0d));
    }
}
