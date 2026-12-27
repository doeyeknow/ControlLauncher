/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;

public class BatteryDiagnosticsActivity extends ThemedActivity {
    private TextView body;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { // from class: app.control.launcher.BatteryDiagnosticsActivity.1
        @Override // java.lang.Runnable
        public void run() {
            BatteryDiagnosticsActivity.this.refresh();
            BatteryDiagnosticsActivity.this.handler.postDelayed(this, NotifyPolicy.TALKING_REFRESH_MS);
        }
    };

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewText = Ui.text(this, "Battery diagnostics", 24.0f, Ui.TEXT);
        Ui.display(textViewText);
        linearLayoutColumn.addView(textViewText);
        linearLayoutColumn.addView(Ui.body(this, "What Control is actually running right now, refreshed every 5 seconds while this screen is open."));
        this.body = Ui.text(this, "", 14.0f, Ui.TEXT);
        this.body.setTextIsSelectable(true);
        this.body.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.3f);
        this.body.setPadding(0, Ui.dp(this, 14.0f), 0, Ui.dp(this, 14.0f));
        linearLayoutColumn.addView(this.body);
        Button button = Ui.button(this, "Open usage access settings", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BatteryDiagnosticsActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BatteryDiagnosticsActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button);
        Button button2 = Ui.button(this, "Exempt Control from battery optimization", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BatteryDiagnosticsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BatteryDiagnosticsActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button2);
        Button button3 = Ui.button(this, "Open system battery settings", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BatteryDiagnosticsActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BatteryDiagnosticsActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(button3);
        Button button4 = Ui.button(this, "Power efficiency", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BatteryDiagnosticsActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BatteryDiagnosticsActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutColumn.addView(button4);
        Button button5 = Ui.button(this, "Hardware power & shutdown profiles", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BatteryDiagnosticsActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BatteryDiagnosticsActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutColumn.addView(button5);
        linearLayoutColumn.addView(Ui.settingsBackButton(this));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        try {
            startActivity(new Intent("android.settings.USAGE_ACCESS_SETTINGS"));
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        try {
            Intent intent = new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS");
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } catch (Throwable th) {
            try {
                startActivity(new Intent("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"));
            } catch (Throwable th2) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        try {
            startActivity(new Intent("android.settings.BATTERY_SAVER_SETTINGS"));
        } catch (Throwable th) {
            try {
                startActivity(new Intent("android.settings.SETTINGS"));
            } catch (Throwable th2) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        startActivity(new Intent(this, (Class<?>) PowerEfficiencyActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        startActivity(new Intent(this, (Class<?>) HardwarePowerActivity.class));
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.handler.removeCallbacks(this.tick);
        this.handler.post(this.tick);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.handler.removeCallbacks(this.tick);
        super.onPause();
    }

    private static String heldLine(String str, long j) {
        if (j <= 0) {
            return str + ": not held";
        }
        return str + ": HELD for " + dur(Math.max(0L, (SystemClock.elapsedRealtime() - j) / 1000)) + " (CPU cannot sleep while held)";
    }

    private static String dur(long j) {
        if (j < 60) {
            return j + "s";
        }
        if (j < 3600) {
            return (j / 60) + "m " + (j % 60) + "s";
        }
        return (j / 3600) + "h " + ((j % 3600) / 60) + "m";
    }

    private static String ago(long j) {
        if (j <= 0) {
            return "never this process";
        }
        return dur(Math.max(0L, (System.currentTimeMillis() - j) / 1000)) + " ago";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refresh() {
        try {
            this.body.setText(buildReport());
        } catch (Throwable th) {
            this.body.setText("Diagnostics failed: " + String.valueOf(th));
        }
    }

    private String buildReport() {
        boolean z;
        String str;
        String str2;
        String str3;
        String str4;
        String str5;
        StringBuilder sb = new StringBuilder();
        int iBatteryPercent = PowerSaver.batteryPercent(this);
        boolean z2 = true;
        int i = 0;
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                z = false;
            } else {
                int intExtra = intentRegisterReceiver.getIntExtra("status", -1);
                z = intExtra == 2 || intExtra == 5;
            }
        } catch (Throwable th) {
            z = false;
        }
        try {
            PowerManager powerManager = (PowerManager) getSystemService(PowerManager.class);
            if (powerManager != null && !powerManager.isInteractive()) {
                z2 = false;
            }
        } catch (Throwable th2) {
        }
        sb.append("Battery: ").append(iBatteryPercent >= 0 ? iBatteryPercent + "%" : "unknown").append(z ? ", charging" : ", not charging").append("\nScreen: ").append(z2 ? BooleanUtils.ON : "off").append("\nExtreme power saver: ").append(PowerSaver.isActive(this) ? "ON" : "off").append("\nSuspended background apps: ").append(PowerSuspension.suspendedByPower(this).size()).append(" (reasons: ").append(PowerSuspension.activeReasons(this)).append(")\n");
        sb.append(PowerEfficiency.displayLine(this)).append(StringUtils.LF);
        sb.append("Refresh mode: ").append(PowerEfficiency.refreshMode(this)).append(StringUtils.LF);
        sb.append(HardwarePower.statusLine(this)).append(StringUtils.LF);
        sb.append(PowerEfficiency.thermalLine(this)).append(StringUtils.LF);
        ArrayList arrayList = new ArrayList();
        if (SubscriptionService.wakeLockHeldSinceMs > 0) {
            arrayList.add("Walkie/chat listening wake lock is held right now (normal only during a poll cycle; held for minutes = a wedged poll).");
        }
        if (GripDisplayService.wakeLockHeldSinceMs > 0) {
            arrayList.add("Grip-display wake lock held: the grip sensor has no wake-up twin, so the CPU stays awake while the screen is off. Turning off \"Grip controls display\" stops this.");
        }
        if (OrientationDisplayService.wakeLockHeldSinceMs > 0) {
            arrayList.add("Orientation wake lock held: the orientation sensor has no wake-up twin, so the CPU stays awake while the screen is off. Turning off orientation control stops this.");
        }
        if (SubscriptionService.serviceAlive) {
            if (WakeService.isConnected()) {
                str5 = "Walkie/chat listening is event-driven: the relay pushes activity over the wake socket, no polling while connected.";
            } else {
                str5 = "Walkie/chat background listening is running: network poll every " + (SubscriptionService.currentWaitMs / 1000) + "s (fallback while the wake socket is down). Unsubscribing channels stops it.";
            }
            arrayList.add(str5);
        }
        if (WakeService.serviceAlive && !WakeService.connected) {
            arrayList.add("Wake service is DISCONNECTED: fallback polling is running (calls every 15s/45s, subscriptions on the old schedule) until the socket reconnects. Last drop: " + WakeService.lastDisconnectReason);
        }
        if (WakeService.serviceAlive && WakeService.connected && !WakeService.batteryExempt(this)) {
            arrayList.add("Control is not exempt from battery optimization: doze may defer the wake socket's heartbeat and delay channel/call wakeups. The exemption button below fixes that; the socket itself holds no wake lock.");
        }
        if (OrientationDisplayService.serviceAlive) {
            arrayList.add("Orientation control keeps a gravity/accelerometer listener registered around the clock (2Hz, batched).");
        }
        if (MeshInternet.serviceAlive) {
            arrayList.add("Mesh internet service is running (reconcile every 30s, Wi-Fi P2P watch).");
        }
        if (DeepSearch.bulkRunning() || DeepSearch.bulkRemaining(this) > 0) {
            arrayList.add("Deep Search bulk queue: " + DeepSearch.bulkSummary(this) + " Network searches drain until it finishes or is paused/cancelled in Deep search setup.");
        }
        if (GripDisplayService.serviceAlive) {
            arrayList.add("Grip-controls-display service is running (grip listener registered; cheap if the sensor is a wake-up sensor).");
        }
        if (OverlayRingService.serviceAlive) {
            arrayList.add("Hold-anywhere overlay service is running (edge strip + grip listener).");
        }
        sb.append("\nLIKELY CULPRITS (ranked, from live state)\n");
        if (arrayList.isEmpty()) {
            sb.append("Nothing heavy is running in Control right now. Check system battery settings for other apps.\n");
        } else {
            while (i < arrayList.size()) {
                int i2 = i + 1;
                sb.append(i2).append(". ").append((String) arrayList.get(i)).append(StringUtils.LF);
                i = i2;
            }
        }
        sb.append("\nWAKE LOCKS\n").append(heldLine("Walkie/chat listening", SubscriptionService.wakeLockHeldSinceMs)).append(StringUtils.LF).append(heldLine("Grip display listening", GripDisplayService.wakeLockHeldSinceMs)).append(StringUtils.LF).append(heldLine("Orientation listening", OrientationDisplayService.wakeLockHeldSinceMs)).append(StringUtils.LF);
        StringBuilder sbAppend = sb.append("\nPOLLING & SERVICES\n").append("Walkie/chat listener: ");
        if (SubscriptionService.serviceAlive) {
            str = "running, poll wait " + (SubscriptionService.currentWaitMs / 1000) + "s, last poll " + ago(SubscriptionService.lastPollAtMs) + ", " + SubscriptionService.pollCount + " polls this process";
        } else {
            str = "not running";
        }
        StringBuilder sbAppend2 = sbAppend.append(str).append("\nWake service: ").append(WakeService.stateLine(this)).append("\n  heartbeat 60s screen-on / 240s screen-off (alarm-based); call inbox each heartbeat, chat/SMS sweeps every ~2m screen-on / ~16m screen-off, demo inbox screen-on only; no wake lock while idle; last call check ").append(ago(WakeService.lastCallCheckAtMs)).append("\nBridge watchdog: ").append(BridgeWatchdogService.serviceAlive ? "running (ping every 5m)" : "not running").append("\n  ").append(BridgeWatchdogService.stateLine(this)).append("\nPrivileged helper: ").append(PrivilegedHelperClient.statusLine(this)).append("\nMesh internet: ").append(MeshInternet.serviceAlive ? "running" : "not running").append("\nHold-anywhere overlay: ").append(OverlayRingService.serviceAlive ? "running" : "not running").append("\nApp-switch accessibility service: ").append(RecentsKeyService.isEnabled(this) ? "enabled" : "off").append("\nDeep Search bulk: ").append(DeepSearch.bulkSummary(this));
        String strPollLine = BackgroundView.pollLine();
        if (SkyCycle.avgDrawMs() < SkyCycle.ICE_SOLID_C) {
            str2 = "not drawn yet this run";
        } else {
            str2 = String.format(Locale.US, "%.1f ms/frame avg over %d frames", Float.valueOf(SkyCycle.avgDrawMs()), Long.valueOf(SkyCycle.drawFrames()));
        }
        sbAppend2.append("\nSky animation: ~10fps ambient (~20fps while wildlife is on screen) ONLY for the animation budget (default 10s after screen-on/unlock, Themes setting) while screen on, Home visible, focused and uncovered; after the budget it freezes static. Screen off / covered / ring open / other app = zero frames, zero timers. Scene data (weather, temperature, signal grass) polls ONCE per unlock; no periodic polling. " + strPollLine + ". Measured scene draw: " + str2 + ".\n").append("\nSCREEN-OFF: WHAT STILL RUNS\n").append("Wake socket heartbeat every 240s (alarm; call check + ping, chat/SMS sweep ~16m). Grip/orientation listeners only if those features are on — and a held wake lock above means the CPU cannot sleep at all, the single biggest screen-off drain. Hotspot/call-engine services run only while a hotspot/call is active. Deep Search bulk only while its queue runs. Sky animation and scene data: nothing screen-off.\n").append("\nDRAIN COMPARISON\n").append(PowerEfficiency.drainLine(this)).append("\nTo judge this update: note the screen-off %/hr tonight vs the 7d figure; one night is noisy, two nights at similar use is a verdict. If still high and a wake lock above shows HELD, that feature is the cause, not the homescreen.\n");
        Sensor sensorFindSensor = GripSensorRing.findSensor(this);
        Sensor sensorFindDisplaySensor = GripSensorRing.findDisplaySensor(this);
        Sensor sensorFindSensor2 = OrientationDisplayService.findSensor(this);
        StringBuilder sbAppend3 = sb.append("\nSENSOR LISTENERS\n").append("Grip listeners registered: ").append(GripSensorRing.liveListenerCount()).append(" (ring/overlay/grip-display/diagnostic; on-change sensor, FASTEST delivery)\n").append("Grip sensor: ");
        String str6 = "none found";
        if (sensorFindSensor == null) {
            str3 = "none found";
        } else {
            str3 = sensorFindSensor.getName() + ", wake-up=" + GripSensorRing.isWakeUpSensor(sensorFindSensor) + ", " + sensorFindSensor.getPower() + " mA";
        }
        StringBuilder sbAppend4 = sbAppend3.append(str3).append("\nGrip display sensor: ").append(sensorFindDisplaySensor == null ? "none found" : sensorFindDisplaySensor.getName() + ", wake-up=" + GripSensorRing.isWakeUpSensor(sensorFindDisplaySensor)).append("\nGrip controls display: ").append(GripDisplayService.stateLine(this)).append("\nOrientation listener: ");
        if (OrientationDisplayService.listenerRegistered()) {
            str4 = "registered (500ms sampling, 1s batching)";
        } else {
            str4 = "not registered";
        }
        StringBuilder sbAppend5 = sbAppend4.append(str4).append("\nOrientation sensor: ");
        if (sensorFindSensor2 != null) {
            str6 = sensorFindSensor2.getName() + ", wake-up=" + OrientationDisplayService.isWakeUp(sensorFindSensor2) + ", " + sensorFindSensor2.getPower() + " mA";
        }
        sbAppend5.append(str6).append("\nLive sensors screen: listeners register only while that screen is resumed.\n");
        sb.append("\nOTHER APPS (foreground time, last 24h)\n");
        sb.append(usageReport());
        sb.append("\nAndroid does not let Control read other apps' actual battery use. Foreground time above is a proxy only; system battery settings are the authority for per-app drain.");
        return sb.toString();
    }

    private String usageReport() {
        try {
            UsageStatsManager usageStatsManager = (UsageStatsManager) getSystemService(UsageStatsManager.class);
            if (usageStatsManager == null) {
                return "Usage stats unavailable.\n";
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            List<UsageStats> listQueryUsageStats = usageStatsManager.queryUsageStats(0, jCurrentTimeMillis - DateUtils.MILLIS_PER_DAY, jCurrentTimeMillis);
            if (listQueryUsageStats != null && !listQueryUsageStats.isEmpty()) {
                ArrayList<UsageStats> arrayList = new ArrayList(listQueryUsageStats);
                Collections.sort(arrayList, new Comparator() { // from class: app.control.launcher.BatteryDiagnosticsActivity$$ExternalSyntheticLambda0
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return Long.compare(((UsageStats) obj2).getTotalTimeInForeground(), ((UsageStats) obj).getTotalTimeInForeground());
                    }
                });
                StringBuilder sb = new StringBuilder();
                PackageManager packageManager = getPackageManager();
                int i = 0;
                for (UsageStats usageStats : arrayList) {
                    long totalTimeInForeground = usageStats.getTotalTimeInForeground();
                    if (totalTimeInForeground >= 60000 && i < 10) {
                        String packageName = usageStats.getPackageName();
                        try {
                            packageName = packageManager.getApplicationLabel(packageManager.getApplicationInfo(usageStats.getPackageName(), 0)).toString();
                        } catch (Throwable th) {
                        }
                        sb.append(String.format(Locale.US, "%s: %s foreground\n", packageName, dur(totalTimeInForeground / 1000)));
                        i++;
                    }
                }
                if (i == 0) {
                    sb.append("No app over a minute of foreground time in the last day (or usage access not granted).\n");
                }
                return sb.toString();
            }
            return "No usage data — usage access is probably not granted to Control. Use \"Open usage access settings\" below and allow Control.\n";
        } catch (Throwable th2) {
            return "Usage stats failed: " + String.valueOf(th2) + StringUtils.LF;
        }
    }
}
