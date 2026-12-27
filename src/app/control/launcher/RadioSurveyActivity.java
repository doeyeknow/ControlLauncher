/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

public class RadioSurveyActivity extends ThemedActivity {
    private static final int MAX_CELLS_SHOWN = 8;
    private static final int MAX_COMPONENTS_SHOWN = 30;
    private static final int MAX_DETAIL_CHARS = 6000;
    private static final int MAX_NETWORKS_SHOWN = 30;
    private static final int MAX_OUTPUT_CHARS = 6000;
    private static final int MAX_PACKAGES_DETAILED = 10;
    private static final int MAX_RAW_CHARS = 3000;
    private static final Pattern SCAN_ROW = Pattern.compile("^(\\S+)\\s+(\\d+)\\s+(-\\d+)\\s+([\\d.]+)\\s+(.*?)\\s*(\\[.*)?$");
    private boolean binderListFailed;
    private boolean destroyed;
    private LinearLayout resultsBox;
    private Button runButton;
    private boolean running;
    private TextView statusView;
    private final List<PkgDetail> pkgDetails = new ArrayList();
    private final List<Step> steps = new ArrayList();
    private final List<String> fmPackages = new ArrayList();
    private final List<String> radioPackages = new ArrayList();
    private final List<String> binderServices = new ArrayList();

    private enum Kind {
        NOISE,
        WIFI_SCAN,
        WIFI_STATUS,
        CELLULAR,
        FM_DEVICE,
        FM_PACKAGES,
        RADIO_PACKAGES,
        PACKAGE_DETAIL,
        BINDER_LIST,
        DUMPSYS,
        TOOLS
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Step {
        final String command;
        final Kind kind;
        final String meaning;
        final String service;
        final String title;

        Step(Kind kind, String str, String str2, String str3) {
            this(kind, str, str2, str3, null);
        }

        Step(Kind kind, String str, String str2, String str3, String str4) {
            this.kind = kind;
            this.title = str;
            this.command = str2;
            this.meaning = str3;
            this.service = str4;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Comp {
        final boolean exported;
        final String name;

        Comp(String str, boolean z) {
            this.name = str;
            this.exported = z;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class PkgDetail {
        final List<Comp> activities;
        String error;
        String header;
        String label;
        String pkg;
        int receivers;
        final List<Comp> services;

        private PkgDetail() {
            this.activities = new ArrayList();
            this.services = new ArrayList();
        }
    }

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
        linearLayoutColumn.addView(Ui.section(this, "Radio survey"));
        linearLayoutColumn.addView(Ui.body(this, "A check of the phone's built-in radios, run through the shell bridge. The survey only reads; the rows it finds are interactive — tap an activity to launch it, tap a service for start/stop/disable, tap a binder service for its full report, and use the switch beside each component to enable or disable it. Radio-critical pieces ask first, naming what can break."));
        this.runButton = Ui.button(this, "Run survey", true);
        this.runButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda23
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RadioSurveyActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(this.runButton, Ui.wrap(0, 12, 0, 0, this));
        this.statusView = Ui.text(this, "", 12.0f, Ui.DIM);
        this.statusView.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(this.statusView, Ui.wrap(0, 8, 0, 0, this));
        this.resultsBox = Ui.column(this);
        linearLayoutColumn.addView(this.resultsBox, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        runSurvey();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        super.onDestroy();
    }

    private void runSurvey() {
        if (this.running) {
            return;
        }
        this.running = true;
        this.runButton.setEnabled(false);
        this.runButton.setText("Running…");
        this.resultsBox.removeAllViews();
        this.steps.clear();
        this.fmPackages.clear();
        this.radioPackages.clear();
        this.binderServices.clear();
        this.pkgDetails.clear();
        this.binderListFailed = false;
        this.steps.addAll(initialSteps());
        setStatus("Starting survey…");
        runStep(0);
    }

    private static List<Step> initialSteps() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Step(Kind.NOISE, "Wi-Fi noise floor — /proc/net/wireless", "cat /proc/net/wireless", "The live signal and noise level (dBm) on the connected Wi-Fi channel. The noise number is the one live \"how busy is this band\" reading the normal Android APIs hide. One number for the connected channel only — not a scan of the band."));
        arrayList.add(new Step(Kind.WIFI_SCAN, "Wi-Fi networks in range — cmd wifi list-scan-results", "cmd wifi list-scan-results", "Each access point the phone can hear, strongest first, with its channel and signal strength. Empty space here means \"no network seen\", never \"measured silence\"."));
        arrayList.add(new Step(Kind.WIFI_STATUS, "Wi-Fi connection — cmd wifi status", "cmd wifi status", "The network the phone is connected to right now: name, channel, signal and link speed, as the Wi-Fi service reports them."));
        arrayList.add(new Step(Kind.CELLULAR, "Cellular cells — dumpsys telephony.registry", "dumpsys telephony.registry", "The cells the phone can hear, serving cell first: band channel (EARFCN), cell id (PCI), and the RSRP / RSRQ / SINR measurements. Live per-cell readings — history, not a band scan."));
        arrayList.add(new Step(Kind.FM_DEVICE, "FM radio device — ls /dev/fm*", "ls /dev/fm*", "Whether an FM radio device exists at all. Nothing listed means this phone has no FM radio device — the A16 5G has no FM tuner enabled and no headphone jack for an antenna."));
        arrayList.add(new Step(Kind.FM_PACKAGES, "FM / engineering apps — pm list packages", "pm list packages | grep -i -E \"fm|engineer|mediatek|mtklogger\"", "Whether any FM radio, MediaTek EngineerMode, or MTKLogger app exists on this phone. No matches means none of those are in this firmware. Anything found here gets its screens and services listed further down."));
        arrayList.add(new Step(Kind.RADIO_PACKAGES, "Other radio apps — pm list packages", "pm list packages | grep -i -E \"radio|telephony|bluetooth|wlan|wifi|ims|ril|modem\"", "The rest of the phone's radio-related apps: telephony, Bluetooth, Wi-Fi, IMS (voice-over-LTE) and modem pieces. The next section opens up what each one declares."));
        arrayList.add(new Step(Kind.PACKAGE_DETAIL, "Inside the radio apps — declared components", null, "What each radio app found above declares: its screens (activities), background services and receivers, and whether each is exported — openable from outside the app — or not. Tap an activity to launch it, tap a service for its actions, long-press either for more, and use the switch to enable or disable a component."));
        arrayList.add(new Step(Kind.BINDER_LIST, "Radio binder services — service list", "service list | grep -i -E \"telephony|wifi|bluetooth|connectivity|radio|ims|wlan|phone|fm\"", "The system services behind the radios. Each one found gets a short summary of its own report below."));
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void runStep(final int i) {
        if (this.destroyed) {
            return;
        }
        if (i >= this.steps.size()) {
            this.running = false;
            runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    RadioSurveyActivity.this.lambda$runStep$1();
                }
            });
            return;
        }
        final Step step = this.steps.get(i);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$runStep$2(i, step);
            }
        });
        if (step.command == null) {
            new Thread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    RadioSurveyActivity.this.lambda$runStep$4(step, i);
                }
            }, "radio-survey-packages").start();
        } else {
            AdbStarter.runShellCommand(this, step.command, new AnonymousClass1(step, i));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runStep$1() {
        if (this.destroyed) {
            return;
        }
        this.runButton.setEnabled(true);
        this.runButton.setText("Run survey again");
        setStatus("Survey done — " + this.steps.size() + " checks.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runStep$2(int i, Step step) {
        setStatus("Running check " + (i + 1) + ": " + (step.command == null ? step.title : step.command));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runStep$4(final Step step, final int i) {
        String strPackageDetailTextTmp; // M2: blank finals assigned in try+catch are rejected; temps + final capture copies
        String strValueOfTmp;
        boolean zTmp;
        try {
            strValueOfTmp = "";
            strPackageDetailTextTmp = packageDetailText();
            zTmp = true;
        } catch (Exception e) {
            strPackageDetailTextTmp = "";
            strValueOfTmp = String.valueOf(e);
            zTmp = false;
        }
        final String strPackageDetailText = strPackageDetailTextTmp;
        final String strValueOf = strValueOfTmp;
        final boolean z = zTmp;
        if (this.destroyed) {
            return;
        }
        runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$runStep$3(step, z, strPackageDetailText, strValueOf, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runStep$3(Step step, boolean z, String str, String str2, int i) {
        if (this.destroyed) {
            return;
        }
        addResult(step, z, str, str2);
        runStep(i + 1);
    }

    /* JADX INFO: renamed from: app.control.launcher.RadioSurveyActivity$1, reason: invalid class name */
    class AnonymousClass1 implements AdbStarter.ShellCallback {
        final /* synthetic */ int val$index;
        final /* synthetic */ Step val$step;

        AnonymousClass1(Step step, int i) {
            this.val$step = step;
            this.val$index = i;
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(String str) {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, String str, String str2) {
            if (RadioSurveyActivity.this.destroyed) {
                return;
            }
            final String str3 = str == null ? "" : str;
            final String str4 = str2 == null ? "" : str2;
            RadioSurveyActivity radioSurveyActivity = RadioSurveyActivity.this;
            final Step step = this.val$step;
            final int i = this.val$index;
            radioSurveyActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onDone$0(step, z, str3, str4, i);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$0(Step step, boolean z, String str, String str2, int i) {
            if (RadioSurveyActivity.this.destroyed) {
                return;
            }
            RadioSurveyActivity.this.collect(step, z, str);
            RadioSurveyActivity.this.addResult(step, z, str, str2);
            RadioSurveyActivity.this.runStep(i + 1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collect(Step step, boolean z, String str) {
        try {
            switch (step.kind) {
                case FM_PACKAGES:
                    if (z) {
                        this.fmPackages.addAll(parsePackageList(str));
                    }
                    break;
                case RADIO_PACKAGES:
                    if (z) {
                        for (String str2 : parsePackageList(str)) {
                            if (!this.fmPackages.contains(str2) && !this.radioPackages.contains(str2)) {
                                this.radioPackages.add(str2);
                            }
                        }
                    }
                    break;
                case BINDER_LIST:
                    if (z) {
                        this.binderServices.addAll(parseServiceList(str));
                    } else {
                        this.binderListFailed = true;
                    }
                    enqueueDumpsysSteps();
                    break;
                default:
                    break;
            }
        } catch (Exception e) {
        }
    }

    private void enqueueDumpsysSteps() {
        ArrayList<String> arrayList = new ArrayList();
        String[] strArr = {"wifi", "bluetooth_manager", "connectivity"};
        for (int i = 0; i < 3; i++) {
            String str = strArr[i];
            if (this.binderListFailed || this.binderServices.contains(str)) {
                arrayList.add(str);
            }
        }
        for (String str2 : this.binderServices) {
            if (str2.toLowerCase(Locale.US).contains("fm") && !arrayList.contains(str2)) {
                arrayList.add(str2);
            }
        }
        if (arrayList.size() > 4) {
            arrayList = new ArrayList(arrayList.subList(0, 4));
        }
        for (String str3 : arrayList) {
            this.steps.add(new Step(Kind.DUMPSYS, "Service report — dumpsys " + str3, "dumpsys " + str3, dumpsysMeaning(str3), str3));
        }
        this.steps.add(new Step(Kind.TOOLS, "Low-level Wi-Fi tools — which iw wpa_cli", "which iw wpa_cli", "Whether the low-level iw / wpa_cli tools exist. On Samsung retail builds both are normally absent, so an empty result is the expected answer."));
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:14:0x0027  */
    private static String dumpsysMeaning(String str) {
        switch (str) {
            case "wifi":
                return "The Wi-Fi service's own report, trimmed to the useful lines: connection, signal, score and link statistics the normal APIs hide.";
            case "bluetooth_manager":
                return "The Bluetooth service's own report, trimmed to the useful lines: adapter state and bonded devices. Packet-level detail lives in the HCI snoop log, which is a file, not a live stream.";
            case "connectivity":
                return "The connectivity service's report, trimmed to the useful lines: which network is carrying traffic and what it can do.";
            default:
                return "This service's own report, trimmed to the useful lines.";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setStatus(String str) {
        this.statusView.setText(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addResult(Step step, boolean z, String str, String str2) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.addView(Ui.section(this, step.title));
        linearLayoutColumn.addView(Ui.body(this, step.meaning));
        if (!z) {
            linearLayoutColumn.addView(accentText("Bridge problem — check wireless debugging is on, then run again."), Ui.wrap(0, 4, 0, 0, this));
            if (str2.isEmpty()) {
                str2 = "(no reason given)";
            }
            linearLayoutColumn.addView(monoText("FAILED — nothing ran:\n" + str2), Ui.wrap(0, 4, 0, 12, this));
            this.resultsBox.addView(linearLayoutColumn);
            return;
        }
        if (step.kind == Kind.PACKAGE_DETAIL && !this.pkgDetails.isEmpty()) {
            addPackageRows(linearLayoutColumn);
            this.resultsBox.addView(linearLayoutColumn);
            return;
        }
        if (step.kind == Kind.BINDER_LIST && !this.binderServices.isEmpty()) {
            String strDetailFor = detailFor(step, str);
            if (strDetailFor != null && !strDetailFor.trim().isEmpty()) {
                linearLayoutColumn.addView(accentText(cap(strDetailFor, CardDetails.MAX_AVATAR_BYTES)), Ui.wrap(0, 4, 0, 0, this));
            }
            addBinderRows(linearLayoutColumn);
            String strRawFor = rawFor(step, str);
            if (strRawFor != null) {
                linearLayoutColumn.addView(monoText(strRawFor), Ui.wrap(0, 4, 0, 12, this));
            }
            this.resultsBox.addView(linearLayoutColumn);
            return;
        }
        String strDetailFor2 = detailFor(step, str);
        if (strDetailFor2 != null && !strDetailFor2.trim().isEmpty()) {
            linearLayoutColumn.addView(accentText(cap(strDetailFor2, CardDetails.MAX_AVATAR_BYTES)), Ui.wrap(0, 4, 0, 0, this));
        }
        if (step.kind == Kind.DUMPSYS && step.service != null) {
            Button buttonSmallButton = Ui.smallButton(this, "Full dumpsys " + step.service);
            final String str3 = step.service;
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    RadioSurveyActivity.this.lambda$addResult$5(str3, view);
                }
            });
            linearLayoutColumn.addView(buttonSmallButton, Ui.wrap(0, 6, 0, 0, this));
        }
        String strRawFor2 = rawFor(step, str);
        if (strRawFor2 != null) {
            linearLayoutColumn.addView(monoText(strRawFor2), Ui.wrap(0, 4, 0, 12, this));
        } else if (strDetailFor2 == null || strDetailFor2.trim().isEmpty()) {
            linearLayoutColumn.addView(monoText("(no output)"), Ui.wrap(0, 4, 0, 12, this));
        }
        this.resultsBox.addView(linearLayoutColumn);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addResult$5(String str, View view) {
        showFullDumpsys(str);
    }

    private TextView accentText(String str) {
        TextView textViewText = Ui.text(this, str, 12.0f, Ui.ACCENT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        return textViewText;
    }

    private TextView monoText(String str) {
        TextView textView = new TextView(this);
        textView.setTypeface(Typeface.MONOSPACE);
        textView.setTextSize(11.0f);
        textView.setTextColor(Ui.TEXT);
        textView.setTextIsSelectable(true);
        textView.setText(str);
        return textView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String cap(String str, int i) {
        if (str.length() <= i) {
            return str;
        }
        return str.substring(0, i) + "\n… trimmed (" + str.length() + " chars total)";
    }

    private static String rawFor(Step step, String str) {
        if (str == null) {
            str = "";
        }
        switch (step.kind) {
            case PACKAGE_DETAIL:
            case DUMPSYS:
                return null;
            case WIFI_SCAN:
            case CELLULAR:
                if (str.trim().isEmpty()) {
                    return null;
                }
                return cap(str, 3000);
            default:
                if (str.trim().isEmpty()) {
                    return null;
                }
                return cap(str, CardDetails.MAX_AVATAR_BYTES);
        }
    }

    private String detailFor(Step step, String str) {
        String str2 = "";
        if (str == null) {
            str = "";
        }
        try {
            switch (step.kind) {
                case FM_PACKAGES:
                    if (this.fmPackages.isEmpty()) {
                        return "No FM / EngineerMode / MediaTek / MTKLogger packages found.";
                    }
                    return this.fmPackages.size() + " found — opened up in \"Inside the radio apps\" below.";
                case RADIO_PACKAGES:
                    if (this.radioPackages.isEmpty()) {
                        return "No other radio-related packages found.";
                    }
                    return this.radioPackages.size() + " found — opened up in \"Inside the radio apps\" below.";
                case BINDER_LIST:
                    return binderListDetail();
                case PACKAGE_DETAIL:
                    return str;
                case DUMPSYS:
                    return dumpsysDetail(step.service, str);
                case WIFI_SCAN:
                    return wifiScanDetail(str);
                case CELLULAR:
                    return cellularDetail(str);
                case NOISE:
                    String noise = parseNoise(str);
                    String signalLevel = parseSignalLevel(str);
                    if (noise != null) {
                        if (signalLevel != null) {
                            str2 = " · signal " + signalLevel + " dBm";
                        }
                        return "Noise floor: " + noise + " dBm" + str2 + " on the connected Wi-Fi channel.";
                    }
                    if (str.trim().isEmpty()) {
                        return "No wireless interfaces listed.";
                    }
                    return null;
                case WIFI_STATUS:
                    return wifiStatusDetail(str);
                case FM_DEVICE:
                    if (str.trim().isEmpty() || str.contains("No such file")) {
                        return "No FM device found on this phone.";
                    }
                    return "An FM device entry exists — unexpected on this phone.";
                case TOOLS:
                    if (str.trim().isEmpty()) {
                        return "Neither iw nor wpa_cli is present, as expected on this build.";
                    }
                    return null;
                default:
                    return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static String parseNoise(String str) {
        return wirelessColumn(str, 4);
    }

    private static String parseSignalLevel(String str) {
        return wirelessColumn(str, 3);
    }

    private static String wirelessColumn(String str, int i) {
        for (String str2 : str.split(StringUtils.LF)) {
            if (str2.contains("wlan0")) {
                String[] strArrSplit = str2.trim().split("\\s+");
                if (strArrSplit.length <= i) {
                    return null;
                }
                int i2 = Integer.parseInt(strArrSplit[i].replace(".", "").trim());
                if (i2 > 0) {
                    i2 -= 256;
                }
                return String.valueOf(i2);
            }
        }
        return null;
    }

    private static final class Network {
        String bssid;
        int frequency;
        int rssi;
        String ssid;

        private Network() {
        }
    }

    private static String wifiScanDetail(String str) {
        ArrayList<Network> arrayList = new ArrayList();
        String[] strArrSplit = str.split(StringUtils.LF);
        int length = strArrSplit.length;
        int i = 0;
        int i2 = 0;
        while (true) {
            if (i2 >= length) {
                break;
            }
            Matcher matcher = SCAN_ROW.matcher(strArrSplit[i2].trim());
            if (matcher.matches()) {
                int i3 = Integer.parseInt(matcher.group(2));
                int i4 = Integer.parseInt(matcher.group(3));
                if (i3 >= 2300 && i3 <= 7200 && i4 >= -110 && i4 <= 0) {
                    Network network = new Network();
                    network.bssid = matcher.group(1);
                    network.frequency = i3;
                    network.rssi = i4;
                    String strTrim = matcher.group(5) != null ? matcher.group(5).trim() : "";
                    if (strTrim.isEmpty()) {
                        strTrim = "(hidden network)";
                    }
                    network.ssid = strTrim;
                    arrayList.add(network);
                }
            }
            i2++;
        }
        if (arrayList.isEmpty()) {
            if (str.trim().isEmpty()) {
                return "No networks heard.";
            }
            return "No networks could be read from the scan output.";
        }
        Collections.sort(arrayList, new Comparator<Network>() { // from class: app.control.launcher.RadioSurveyActivity.2
            @Override // java.util.Comparator
            public int compare(Network network2, Network network3) {
                return Integer.compare(network3.rssi, network2.rssi);
            }
        });
        StringBuilder sb = new StringBuilder();
        sb.append(arrayList.size()).append(" network").append(arrayList.size() != 1 ? "s" : "").append(" heard, strongest first:");
        for (Network network2 : arrayList) {
            int i5 = i + 1;
            if (i >= 30) {
                sb.append("\n… ").append(arrayList.size() - 30).append(" more");
                break;
            }
            sb.append(StringUtils.LF).append(network2.ssid).append(" · ").append(channelLabel(network2.frequency)).append(" · ").append(network2.rssi).append(" dBm").append(" · ").append(network2.bssid);
            i = i5;
        }
        return sb.toString();
    }

    private static String channelLabel(int i) {
        int i2;
        String str;
        if (i >= 2400 && i < 2500) {
            i2 = i == 2484 ? 14 : (i - 2407) / 5;
            str = "2.4 GHz";
        } else if (i >= 4900 && i < 5900) {
            i2 = (i - 5000) / 5;
            str = "5 GHz";
        } else if (i >= 5900 && i <= 7125) {
            i2 = (i - 5950) / 5;
            str = "6 GHz";
        } else {
            return i + " MHz";
        }
        return "ch " + i2 + " · " + str + " (" + i + " MHz)";
    }

    private static String firstMatch(String str, String str2) {
        Matcher matcher = Pattern.compile(str2).matcher(str);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    private static String wifiStatusDetail(String str) {
        ArrayList arrayList = new ArrayList();
        if (str.contains("Wifi is enabled")) {
            arrayList.add("Wi-Fi is on.");
        } else if (str.contains("Wifi is disabled")) {
            arrayList.add("Wi-Fi is off.");
        }
        String strFirstMatch = firstMatch(str, "SSID:\\s*\"?([^\",]+)\"?");
        String strFirstMatch2 = firstMatch(str, "BSSID:\\s*([0-9a-fA-F:]{17})");
        String strFirstMatch3 = firstMatch(str, "RSSI:\\s*(-?\\d+)");
        String strFirstMatch4 = firstMatch(str, "Frequency:\\s*(\\d+)");
        String strFirstMatch5 = firstMatch(str, "(?<!Tx )(?<!Rx )Link speed:\\s*(\\d+\\s*Mbps)");
        if (strFirstMatch != null && !strFirstMatch.equals("<unknown ssid>")) {
            StringBuilder sbAppend = new StringBuilder("Connected to ").append(strFirstMatch);
            if (strFirstMatch4 != null) {
                sbAppend.append(" · ").append(channelLabel(Integer.parseInt(strFirstMatch4)));
            }
            if (strFirstMatch3 != null) {
                sbAppend.append(" · ").append(strFirstMatch3).append(" dBm");
            }
            if (strFirstMatch5 != null) {
                sbAppend.append(" · link ").append(strFirstMatch5);
            }
            arrayList.add(sbAppend.toString());
            if (strFirstMatch2 != null) {
                arrayList.add("Access point " + strFirstMatch2);
            }
        } else if (str.contains("Wifi is enabled")) {
            arrayList.add("Not connected to a network right now.");
        }
        if (arrayList.isEmpty()) {
            if (str.trim().isEmpty()) {
                return "The Wi-Fi service reported nothing.";
            }
            return null;
        }
        return join(arrayList);
    }

    private static final class Cell {
        String line;
        String rat;
        boolean registered;

        private Cell() {
        }
    }

    private static String cellularDetail(String str) {
        String strReplace;
        ArrayList arrayList = new ArrayList();
        String strFirstMatch = firstMatch(str, "mOperatorAlphaLong=([^,}]+)");
        String strFirstMatch2 = firstMatch(str, "mOperatorNumeric=(\\d+)");
        String strFirstMatch3 = firstMatch(str, "mVoiceRegState=\\d+\\(([A-Z_]+)\\)");
        String strFirstMatch4 = firstMatch(str, "mDataRegState=\\d+\\(([A-Z_]+)\\)");
        if (strFirstMatch != null && !strFirstMatch.equals("null") && !strFirstMatch.isEmpty()) {
            arrayList.add("Operator: " + strFirstMatch + (strFirstMatch2 == null ? "" : " (" + strFirstMatch2 + ")"));
        }
        if (strFirstMatch3 != null || strFirstMatch4 != null) {
            String strReplace2 = "?";
            if (strFirstMatch3 == null) {
                strReplace = "?";
            } else {
                strReplace = strFirstMatch3.toLowerCase(Locale.US).replace('_', ' ');
            }
            if (strFirstMatch4 != null) {
                strReplace2 = strFirstMatch4.toLowerCase(Locale.US).replace('_', ' ');
            }
            arrayList.add("Registration: voice " + strReplace + " · data " + strReplace2);
        }
        List<Cell> cells = parseCells(str);
        if (cells.isEmpty()) {
            arrayList.add("No cell measurements in the report — the modem may be off, in airplane mode, or out of coverage.");
            return join(arrayList);
        }
        Collections.sort(cells, new Comparator<Cell>() { // from class: app.control.launcher.RadioSurveyActivity.3
            @Override // java.util.Comparator
            public int compare(Cell cell, Cell cell2) {
                return Boolean.compare(cell2.registered, cell.registered);
            }
        });
        int i = 0;
        for (Cell cell : cells) {
            int i2 = i + 1;
            if (i >= 8) {
                arrayList.add("… " + (cells.size() - 8) + " more cells");
                break;
            }
            arrayList.add(cell.line);
            i = i2;
        }
        return join(arrayList);
    }

    private static List<Cell> parseCells(String str) {
        String str2;
        ArrayList arrayList = new ArrayList();
        for (String strSubstring : str.split("CellInfo")) {
            if (strSubstring.startsWith("Lte")) {
                str2 = "LTE";
            } else if (strSubstring.startsWith("Nr")) {
                str2 = "5G NR";
            } else if (strSubstring.startsWith("Wcdma")) {
                str2 = "WCDMA";
            } else if (strSubstring.startsWith("Gsm")) {
                str2 = "GSM";
            } else if (strSubstring.startsWith("Cdma")) {
                str2 = "CDMA";
            } else {
                str2 = strSubstring.startsWith("Tdscdma") ? "TD-SCDMA" : null;
            }
            if (str2 != null) {
                if (strSubstring.length() > 1200) {
                    strSubstring = strSubstring.substring(0, 1200);
                }
                Cell cell = new Cell();
                cell.rat = str2;
                cell.registered = strSubstring.contains("mRegistered=YES");
                ArrayList arrayList2 = new ArrayList();
                addField(arrayList2, strSubstring, "mEarfcn=(\\d+)", "EARFCN ");
                addField(arrayList2, strSubstring, "mNrarfcn=(\\d+)", "NRARFCN ");
                addField(arrayList2, strSubstring, "mUarfcn=(\\d+)", "UARFCN ");
                addField(arrayList2, strSubstring, "mArfcn=(\\d+)", "ARFCN ");
                addField(arrayList2, strSubstring, "mPci=(\\d+)", "PCI ");
                addField(arrayList2, strSubstring, "mPsc=(\\d+)", "PSC ");
                addField(arrayList2, strSubstring, "mTac=(\\d+)", "TAC ");
                addField(arrayList2, strSubstring, "mLac=(\\d+)", "LAC ");
                addField(arrayList2, strSubstring, "mCi=(\\d+)", "cell ");
                addField(arrayList2, strSubstring, "mNci=(\\d+)", "cell ");
                addField(arrayList2, strSubstring, "mCid=(\\d+)", "cell ");
                String strFirstMatch = firstMatch(strSubstring, "mBands=\\[([^\\]]*)\\]");
                if (strFirstMatch != null && !strFirstMatch.trim().isEmpty()) {
                    arrayList2.add("band " + strFirstMatch.trim());
                }
                addDbm(arrayList2, strSubstring, "(?:^|[ {])rsrp=(-?\\d+)", "RSRP ");
                addDbm(arrayList2, strSubstring, "(?:^|[ {])ssRsrp=(-?\\d+)", "SS-RSRP ");
                addDb(arrayList2, strSubstring, "(?:^|[ {])rsrq=(-?\\d+)", "RSRQ ");
                addDb(arrayList2, strSubstring, "(?:^|[ {])ssRsrq=(-?\\d+)", "SS-RSRQ ");
                addDb(arrayList2, strSubstring, "(?:^|[ {])rssnr=(-?\\d+)", "SINR ");
                addDb(arrayList2, strSubstring, "(?:^|[ {])ssSinr=(-?\\d+)", "SS-SINR ");
                addDbm(arrayList2, strSubstring, "(?:^|[ {])rscp=(-?\\d+)", "RSCP ");
                addDb(arrayList2, strSubstring, "(?:^|[ {])ecno=(-?\\d+)", "Ec/No ");
                addDbm(arrayList2, strSubstring, "(?:^|[ {])rssi=(-?\\d+)", "RSSI ");
                StringBuilder sb = new StringBuilder();
                sb.append(cell.registered ? "Serving cell (" : "Neighbour (").append(str2).append(")");
                Iterator it = arrayList2.iterator();
                while (it.hasNext()) {
                    sb.append(" · ").append((String) it.next());
                }
                if (arrayList2.isEmpty()) {
                    sb.append(" — no measurements reported");
                }
                cell.line = sb.toString();
                arrayList.add(cell);
            }
        }
        return arrayList;
    }

    private static void addField(List<String> list, String str, String str2, String str3) {
        String strFirstMatch = firstMatch(str, str2);
        if (strFirstMatch != null) {
            list.add(str3 + strFirstMatch);
        }
    }

    private static void addDbm(List<String> list, String str, String str2, String str3) {
        String strFirstMatch = firstMatch(str, str2);
        if (strFirstMatch != null && !strFirstMatch.equals("2147483647")) {
            list.add(str3 + strFirstMatch + " dBm");
        }
    }

    private static void addDb(List<String> list, String str, String str2, String str3) {
        String strFirstMatch = firstMatch(str, str2);
        if (strFirstMatch != null && !strFirstMatch.equals("2147483647")) {
            list.add(str3 + strFirstMatch + " dB");
        }
    }

    private static List<String> parsePackageList(String str) {
        ArrayList arrayList = new ArrayList();
        for (String str2 : str.split(StringUtils.LF)) {
            String strTrim = str2.trim();
            if (strTrim.startsWith("package:")) {
                String strTrim2 = strTrim.substring("package:".length()).trim();
                if (!strTrim2.isEmpty() && !arrayList.contains(strTrim2)) {
                    arrayList.add(strTrim2);
                }
            }
        }
        return arrayList;
    }

    private String packageDetailText() {
        ArrayList<String> arrayList = new ArrayList();
        arrayList.addAll(this.fmPackages);
        arrayList.addAll(this.radioPackages);
        if (arrayList.isEmpty()) {
            return "No radio apps were found above, so there is nothing to open up. On this phone that is the expected answer for FM and engineering apps.";
        }
        PackageManager packageManager = getPackageManager();
        ArrayList arrayList2 = new ArrayList();
        ArrayList arrayList3 = new ArrayList();
        int i = 0;
        for (String str : arrayList) {
            boolean zContains = this.fmPackages.contains(str);
            if (i >= 10) {
                arrayList2.add(str + " — not opened up (survey cap of 10 apps)");
            } else {
                i++;
                arrayList2.add(packageBlock(packageManager, str, zContains, arrayList3));
            }
        }
        StringBuilder sb = new StringBuilder();
        if (!arrayList3.isEmpty()) {
            sb.append("FM screens found — tap one in the rows below to launch it (exported screens open directly; the rest go through the privileged helper with the honest shell ceiling):");
            Iterator<String> it = arrayList3.iterator();
            while (it.hasNext()) {
                sb.append("\n  ").append(it.next());
            }
            sb.append("\n\n");
        }
        sb.append(join(arrayList2, "\n\n"));
        return sb.toString();
    }

    private String packageBlock(PackageManager packageManager, String str, boolean z, List<String> list) {
        StringBuilder sb = new StringBuilder();
        PkgDetail pkgDetail = new PkgDetail();
        pkgDetail.pkg = str;
        pkgDetail.label = str;
        this.pkgDetails.add(pkgDetail);
        try {
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo(str, 0);
            PackageInfo packageInfo = packageManager.getPackageInfo(str, 7);
            String strValueOf = String.valueOf(packageManager.getApplicationLabel(applicationInfo));
            pkgDetail.label = strValueOf;
            if (packageInfo.activities != null) {
                for (ActivityInfo activityInfo : packageInfo.activities) {
                    pkgDetail.activities.add(new Comp(activityInfo.name, activityInfo.exported));
                }
            }
            if (packageInfo.services != null) {
                for (ServiceInfo serviceInfo : packageInfo.services) {
                    pkgDetail.services.add(new Comp(serviceInfo.name, serviceInfo.exported));
                }
            }
            pkgDetail.receivers = count(packageInfo.receivers);
            sb.append(strValueOf);
            if (packageInfo.versionName != null) {
                sb.append(StringUtils.SPACE).append(packageInfo.versionName);
            }
            sb.append(StringUtils.LF).append(str).append(" · target SDK ").append(applicationInfo.targetSdkVersion).append(" · min SDK ").append(applicationInfo.minSdkVersion).append(applicationInfo.enabled ? "" : " · disabled");
            pkgDetail.header = sb.toString();
            collectFmActivities(str, packageInfo.activities, list);
            if (z) {
                appendComponents(sb, "Activities", str, namesOf(packageInfo.activities), exportedOf(packageInfo.activities));
                appendComponents(sb, "Services", str, namesOf(packageInfo.services), exportedOf(packageInfo.services));
                appendComponents(sb, "Receivers", str, namesOf(packageInfo.receivers), exportedOf(packageInfo.receivers));
            } else {
                sb.append("\nActivities ").append(count(packageInfo.activities)).append(" · Services ").append(count(packageInfo.services)).append(" · Receivers ").append(count(packageInfo.receivers));
                appendExportedActivities(sb, str, packageInfo.activities);
            }
        } catch (Exception e) {
            pkgDetail.error = e.getMessage() == null ? e.toString() : e.getMessage();
            sb.append(str).append("\nCould not be read: ").append(pkgDetail.error);
        }
        return sb.toString();
    }

    private static int count(Object[] objArr) {
        if (objArr == null) {
            return 0;
        }
        return objArr.length;
    }

    private static List<String> namesOf(ActivityInfo[] activityInfoArr) {
        ArrayList arrayList = new ArrayList();
        if (activityInfoArr != null) {
            for (ActivityInfo activityInfo : activityInfoArr) {
                arrayList.add(activityInfo.name);
            }
        }
        return arrayList;
    }

    private static List<String> namesOf(ServiceInfo[] serviceInfoArr) {
        ArrayList arrayList = new ArrayList();
        if (serviceInfoArr != null) {
            for (ServiceInfo serviceInfo : serviceInfoArr) {
                arrayList.add(serviceInfo.name);
            }
        }
        return arrayList;
    }

    private static List<Boolean> exportedOf(ActivityInfo[] activityInfoArr) {
        ArrayList arrayList = new ArrayList();
        if (activityInfoArr != null) {
            for (ActivityInfo activityInfo : activityInfoArr) {
                arrayList.add(Boolean.valueOf(activityInfo.exported));
            }
        }
        return arrayList;
    }

    private static List<Boolean> exportedOf(ServiceInfo[] serviceInfoArr) {
        ArrayList arrayList = new ArrayList();
        if (serviceInfoArr != null) {
            for (ServiceInfo serviceInfo : serviceInfoArr) {
                arrayList.add(Boolean.valueOf(serviceInfo.exported));
            }
        }
        return arrayList;
    }

    private static void collectFmActivities(String str, ActivityInfo[] activityInfoArr, List<String> list) {
        if (activityInfoArr == null) {
            return;
        }
        for (ActivityInfo activityInfo : activityInfoArr) {
            String strShortComponent = shortComponent(str, activityInfo.name);
            if (strShortComponent.toLowerCase(Locale.US).contains("fm")) {
                list.add(str + SharePayload.PAGE_PATH + strShortComponent + (activityInfo.exported ? " [exported]" : " [not exported]"));
            }
        }
    }

    private static String shortComponent(String str, String str2) {
        if (str2 == null) {
            return "?";
        }
        if (str2.startsWith(str + ".")) {
            return str2.substring(str.length());
        }
        return str2;
    }

    private static void appendComponents(StringBuilder sb, String str, String str2, List<String> list, List<Boolean> list2) {
        sb.append(StringUtils.LF).append(str).append(" (").append(list.size()).append("):");
        if (list.isEmpty()) {
            sb.append(" none");
            return;
        }
        int i = 0;
        int i2 = 0;
        while (i < list.size()) {
            int i3 = i2 + 1;
            if (i2 >= 30) {
                sb.append("\n  … ").append(list.size() - 30).append(" more");
                return;
            } else {
                sb.append("\n  ").append(shortComponent(str2, list.get(i))).append(list2.get(i).booleanValue() ? " [exported]" : " [not exported]");
                i++;
                i2 = i3;
            }
        }
    }

    private static void appendExportedActivities(StringBuilder sb, String str, ActivityInfo[] activityInfoArr) {
        if (activityInfoArr == null) {
            return;
        }
        ArrayList<String> arrayList = new ArrayList();
        int i = 0;
        for (ActivityInfo activityInfo : activityInfoArr) {
            if (activityInfo.exported) {
                arrayList.add(shortComponent(str, activityInfo.name));
            }
        }
        if (arrayList.isEmpty()) {
            return;
        }
        sb.append("\nExported screens:");
        for (String str2 : arrayList) {
            int i2 = i + 1;
            if (i >= 30) {
                sb.append("\n  … ").append(arrayList.size() - 30).append(" more");
                return;
            } else {
                sb.append("\n  ").append(str2);
                i = i2;
            }
        }
    }

    private static List<String> parseServiceList(String str) {
        String strTrim;
        int iIndexOf;
        ArrayList arrayList = new ArrayList();
        for (String str2 : str.split(StringUtils.LF)) {
            String strTrim2 = str2.trim();
            int iIndexOf2 = strTrim2.indexOf(9);
            if (iIndexOf2 < 0) {
                iIndexOf2 = strTrim2.indexOf(32);
            }
            if (iIndexOf2 >= 0 && (iIndexOf = (strTrim = strTrim2.substring(iIndexOf2 + 1).trim()).indexOf(58)) > 0) {
                String strTrim3 = strTrim.substring(0, iIndexOf).trim();
                if (!strTrim3.isEmpty() && !arrayList.contains(strTrim3)) {
                    arrayList.add(strTrim3);
                }
            }
        }
        return arrayList;
    }

    private String binderListDetail() {
        if (this.binderListFailed) {
            return "The service list could not be read — the standard radio services are tried below anyway, and a missing one will say so.";
        }
        if (this.binderServices.isEmpty()) {
            return "No radio binder services found — unexpected; telephony, Wi-Fi, Bluetooth and connectivity services should be here.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(this.binderServices.size()).append(" radio binder services found:");
        for (String str : this.binderServices) {
            sb.append("\n  ").append(str);
            if (str.toLowerCase(Locale.US).contains("fm")) {
                sb.append("  ← FM service");
            }
        }
        return sb.toString();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:22:0x0070  */
    private static String dumpsysDetail(String str, String str2) {
        String[] strArr;
        if (str2.trim().isEmpty()) {
            return "The " + str + " service reported nothing.";
        }
        if (str2.contains("Can't find service")) {
            return "No " + str + " service on this phone.";
        }
        switch (str) {
            case "wifi":
                strArr = new String[]{"wifi is", "mwifiinfo", "ssid", "bssid", "rssi", "frequency", "link speed", "score", "state", "connected", "scan"};
                break;
            case "bluetooth_manager":
                strArr = new String[]{"enabled", "state", "bonded", "name:", "address:", "adapter", "status"};
                break;
            case "connectivity":
                strArr = new String[]{"active default network", "networkagentinfo", "type: wifi", "type: mobile", "signalstrength", "validated", "capabilities"};
                break;
            default:
                strArr = new String[]{"state", "enabled", "status", "fm", "radio", "frequency"};
                break;
        }
        return filterLines(str2, strArr, 40, 3500);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v0 */
    /* JADX WARN: Type inference failed for: r2v1, types: [java.lang.Object] */
    /* JADX WARN: Type inference failed for: r2v2 */
    /* JADX WARN: Type inference failed for: r2v4 */
    /* JADX WARN: Type inference failed for: r2v5 */
    /* JADX WARN: Type inference failed for: r6v1, types: [java.lang.Object, java.lang.String] */
    private static String filterLines(String str, String[] strArr, int i, int i2) {
        boolean z;
        ArrayList arrayList = new ArrayList();
        String[] strArrSplit = str.split(StringUtils.LF);
        int length = strArrSplit.length;
        String r2 = null;
        int i3 = 0;
        int i4 = 0;
        while (i3 < length) {
            var Trim = strArrSplit[i3].trim();
            if (!Trim.isEmpty()) {
                i4++;
                String lowerCase = Trim.toLowerCase(Locale.US);
                int length2 = strArr.length;
                int i5 = 0;
                while (true) {
                    if (i5 >= length2) {
                        z = false;
                        break;
                    }
                    if (!lowerCase.contains(strArr[i5])) {
                        i5++;
                    } else {
                        z = true;
                        break;
                    }
                }
                if (z && !Trim.equals(r2)) {
                    if (arrayList.size() < i) {
                        arrayList.add(Trim);
                    }
                    r2 = Trim;
                }
            }
            i3++;
            r2 = r2;
        }
        if (arrayList.isEmpty()) {
            return "Nothing in the report matched the useful lines (" + i4 + " lines total).";
        }
        String strJoin = join(arrayList);
        if (strJoin.length() > i2) {
            strJoin = strJoin.substring(0, i2) + "\n… trimmed";
        }
        if (i4 > arrayList.size()) {
            return strJoin + "\n(" + arrayList.size() + " of " + i4 + " lines shown)";
        }
        return strJoin;
    }

    private static boolean isRadioCritical(String str, String str2) {
        String lowerCase = ((str == null ? "" : str) + SharePayload.PAGE_PATH + (str2 != null ? str2 : "")).toLowerCase(Locale.US);
        String[] strArr = {"telephony", "telecom", "connectivity", "wifi", "wlan", "bluetooth", "ims", "ril", "modem", "radio", "euicc", "phone", "sim", "carrier", "networkstack", "tethering", "hotspot"};
        for (int i = 0; i < 17; i++) {
            if (lowerCase.contains(strArr[i])) {
                return true;
            }
        }
        return false;
    }

    private boolean componentEnabled(String str, String str2) {
        try {
            int componentEnabledSetting = getPackageManager().getComponentEnabledSetting(new ComponentName(str, str2));
            return (componentEnabledSetting == 2 || componentEnabledSetting == 3 || componentEnabledSetting == 4) ? false : true;
        } catch (Exception e) {
            return true;
        }
    }

    private void addPackageRows(LinearLayout linearLayout) {
        ArrayList arrayList = new ArrayList();
        for (PkgDetail pkgDetail : this.pkgDetails) {
            for (Comp comp : pkgDetail.activities) {
                if (shortComponent(pkgDetail.pkg, comp.name).toLowerCase(Locale.US).contains("fm")) {
                    arrayList.add(pkgDetail.pkg + SharePayload.PAGE_PATH + shortComponent(pkgDetail.pkg, comp.name) + (comp.exported ? " [exported]" : " [not exported]"));
                }
            }
        }
        if (!arrayList.isEmpty()) {
            linearLayout.addView(accentText("FM screens found — tap one in the rows below to launch it:\n  " + join(arrayList, "\n  ")), Ui.wrap(0, 4, 0, 8, this));
        }
        for (PkgDetail pkgDetail2 : this.pkgDetails) {
            linearLayout.addView(Ui.sectionLabel(this, pkgDetail2.label));
            if (pkgDetail2.error != null) {
                linearLayout.addView(monoText(pkgDetail2.pkg + "\nCould not be read: " + pkgDetail2.error), Ui.wrap(0, 2, 0, 10, this));
            } else {
                linearLayout.addView(monoText(pkgDetail2.header == null ? pkgDetail2.pkg : pkgDetail2.header), Ui.wrap(0, 2, 0, 4, this));
                addCompRows(linearLayout, pkgDetail2, true);
                addCompRows(linearLayout, pkgDetail2, false);
                linearLayout.addView(Ui.body(this, "Receivers: " + pkgDetail2.receivers), Ui.wrap(0, 2, 0, 12, this));
            }
        }
    }

    private void addCompRows(LinearLayout linearLayout, PkgDetail pkgDetail, boolean z) {
        String str;
        List<Comp> list = z ? pkgDetail.activities : pkgDetail.services;
        String str2 = z ? "Activities (" : "Services (";
        int size = list.size();
        if (list.isEmpty()) {
            str = ": none";
        } else if (z) {
            str = " — tap to launch, long-press for more";
        } else {
            str = " — tap for actions, long-press for more";
        }
        linearLayout.addView(Ui.body(this, str2 + size + ")" + str), Ui.wrap(0, 6, 0, 2, this));
        int i = 0;
        for (Comp comp : list) {
            int i2 = i + 1;
            if (i >= 30) {
                linearLayout.addView(Ui.body(this, "… " + (list.size() - 30) + " more — open the app inspector for the full list"), Ui.wrap(0, 2, 0, 2, this));
                return;
            } else {
                linearLayout.addView(compRow(pkgDetail, comp, z), Ui.wrap(0, 2, 0, 2, this));
                i = i2;
            }
        }
    }

    private View compRow(final PkgDetail pkgDetail, final Comp comp, final boolean z) {
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewMonoText = monoText(shortComponent(pkgDetail.pkg, comp.name) + (comp.exported ? " [exported]" : " [not exported]") + (isRadioCritical(pkgDetail.pkg, comp.name) ? " [radio-critical]" : ""));
        textViewMonoText.setPadding(0, Ui.dp(this, 6.0f), Ui.dp(this, 8.0f), Ui.dp(this, 6.0f));
        textViewMonoText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RadioSurveyActivity.this.lambda$compRow$6(z, pkgDetail, comp, view);
            }
        });
        textViewMonoText.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda20
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return RadioSurveyActivity.this.lambda$compRow$7(pkgDetail, comp, z, view);
            }
        });
        linearLayoutRow.addView(textViewMonoText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        final Switch r9 = new Switch(this);
        r9.setChecked(componentEnabled(pkgDetail.pkg, comp.name));
        r9.setContentDescription(shortComponent(pkgDetail.pkg, comp.name) + " enabled");
        if (ProtectedOverride.isOwnPackage(pkgDetail.pkg)) {
            r9.setEnabled(false);
        } else {
            r9.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda21
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z2) {
                    RadioSurveyActivity.this.lambda$compRow$8(pkgDetail, comp, r9, compoundButton, z2);
                }
            });
        }
        linearLayoutRow.addView(r9);
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$compRow$6(boolean z, PkgDetail pkgDetail, Comp comp, View view) {
        if (z) {
            launchActivityRow(pkgDetail, comp);
        } else {
            showServiceActions(pkgDetail, comp);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$compRow$7(PkgDetail pkgDetail, Comp comp, boolean z, View view) {
        showCompMenu(pkgDetail, comp, z);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$compRow$8(PkgDetail pkgDetail, Comp comp, Switch r4, CompoundButton compoundButton, boolean z) {
        if (Boolean.TRUE.equals(compoundButton.getTag())) {
            return;
        }
        setComponent(pkgDetail, comp, z, r4);
    }

    private void addBinderRows(LinearLayout linearLayout) {
        linearLayout.addView(Ui.body(this, "Tap a binder service for its full report. No blind service calls are guessed — binder transactions need the service's own interface, so the safe actions here are reading its dumpsys and acting on declared components above."), Ui.wrap(0, 6, 0, 2, this));
        for (final String str : this.binderServices) {
            String str2 = "";
            String str3 = str.toLowerCase(Locale.US).contains("fm") ? "  ← FM service" : "";
            if (isRadioCritical(str, "")) {
                str2 = " [radio-critical]";
            }
            TextView textViewMonoText = monoText("  " + str + str3 + str2);
            textViewMonoText.setPadding(0, Ui.dp(this, 6.0f), 0, Ui.dp(this, 6.0f));
            textViewMonoText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda16
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    RadioSurveyActivity.this.lambda$addBinderRows$9(str, view);
                }
            });
            linearLayout.addView(textViewMonoText, Ui.wrap(0, 1, 0, 1, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addBinderRows$9(String str, View view) {
        showBinderActions(str);
    }

    private void guardDestructive(String str, String str2, String str3, final Runnable runnable, final Runnable runnable2) {
        if (ProtectedOverride.isOwnPackage(str)) {
            Toast.makeText(this, ProtectedOverride.lockoutReason(), 1).show();
            if (runnable2 != null) {
                runnable2.run();
                return;
            }
            return;
        }
        boolean zIsRadioCritical = isRadioCritical(str, str2);
        boolean zIsProtected = ProtectedOverride.isProtected(str);
        if (!zIsRadioCritical && !zIsProtected) {
            runnable.run();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(str3).append(StringUtils.SPACE).append(str);
        if (str2 != null) {
            sb.append(SharePayload.PAGE_PATH).append(str2);
        }
        sb.append("?\n\n");
        if (zIsRadioCritical) {
            sb.append("This is a radio-critical piece. Stopping or disabling it can drop calls, mobile data, Wi-Fi or Bluetooth, and the radio may not come back until you re-enable it or reboot.\n\n");
        }
        if (zIsProtected) {
            sb.append("Protected package: ").append(ProtectedOverride.consequenceFor(str)).append(".\n").append(ProtectedOverride.recoveryText(str)).append("\n\n");
        }
        sb.append("This attempt will be written to the audit log.");
        Ui.dialogBuilder(this).setTitle("Radio-critical — are you sure?").setMessage(sb.toString()).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda25
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RadioSurveyActivity.lambda$guardDestructive$10(runnable2, dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda26
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                RadioSurveyActivity.lambda$guardDestructive$11(runnable2, dialogInterface);
            }
        }).setPositiveButton(str3, new DialogInterface.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda27
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                runnable.run();
            }
        }).show();
    }

    static /* synthetic */ void lambda$guardDestructive$10(Runnable runnable, DialogInterface dialogInterface, int i) {
        if (runnable != null) {
            runnable.run();
        }
    }

    static /* synthetic */ void lambda$guardDestructive$11(Runnable runnable, DialogInterface dialogInterface) {
        if (runnable != null) {
            runnable.run();
        }
    }

    private void launchActivityRow(final PkgDetail pkgDetail, final Comp comp) {
        String str;
        if (comp.exported) {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(pkgDetail.pkg, comp.name));
            intent.addFlags(268435456);
            try {
                startActivity(intent);
                OwnLog.log(this, "Radio survey", "LAUNCH_ACTIVITY " + pkgDetail.pkg + SharePayload.PAGE_PATH + comp.name + " -> opened directly");
                return;
            } catch (SecurityException e) {
                AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle("Permission denied");
                String strShortComponent = shortComponent(pkgDetail.pkg, comp.name);
                if (e.getMessage() == null) {
                    str = ".";
                } else {
                    str = ": " + e.getMessage();
                }
                title.setMessage("Android refused to open " + strShortComponent + str + "\n\nLaunch it through the privileged helper instead?").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Launch via helper", new DialogInterface.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda10
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i) {
                        RadioSurveyActivity.this.lambda$launchActivityRow$13(pkgDetail, comp, dialogInterface, i);
                    }
                }).show();
                return;
            } catch (Exception e2) {
                Toast.makeText(this, "Android refused to open " + shortComponent(pkgDetail.pkg, comp.name) + ": " + String.valueOf(e2), 1).show();
                return;
            }
        }
        Ui.dialogBuilder(this).setTitle("Launch via the privileged helper?").setMessage("Try to start " + shortComponent(pkgDetail.pkg, comp.name) + " (" + comp.name + ") through Control's privileged helper and every other road that can work without root (bridge `am start`, run-as for debuggable apps, launcher shortcut, existing recents task, unsuspend/enable/permission fixes), each reported with Android's exact words. Honest ceiling: a non-exported screen in a release app with no shortcut or task refuses all of them — shell lacks START_ANY_ACTIVITY.\n\nThis attempt will be written to the audit log.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Launch", new DialogInterface.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda11
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RadioSurveyActivity.this.lambda$launchActivityRow$14(pkgDetail, comp, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchActivityRow$13(PkgDetail pkgDetail, Comp comp, DialogInterface dialogInterface, int i) {
        launchViaHelper(pkgDetail, comp);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchActivityRow$14(PkgDetail pkgDetail, Comp comp, DialogInterface dialogInterface, int i) {
        launchViaHelper(pkgDetail, comp);
    }

    private void launchViaHelper(final PkgDetail pkgDetail, final Comp comp) {
        new Thread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$launchViaHelper$16(pkgDetail, comp);
            }
        }, "radio-launch-activity").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchViaHelper$16(final PkgDetail pkgDetail, final Comp comp) {
        final ShellBridgeClient.Response responseLaunchActivity = BridgeControl.launchActivity(this, BridgeControl.ORIGIN_UI, pkgDetail.pkg, comp.name);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$launchViaHelper$15(responseLaunchActivity, pkgDetail, comp);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchViaHelper$15(ShellBridgeClient.Response response, PkgDetail pkgDetail, Comp comp) {
        if (this.destroyed) {
            return;
        }
        if (response.ok) {
            Toast.makeText(this, "Launched " + shortComponent(pkgDetail.pkg, comp.name) + ".", 1).show();
        } else {
            showTextDialog("Android refused to launch this activity", ActivityList.refusalDialogBody(pkgDetail.pkg, comp.name, response.error));
        }
    }

    private void showCompMenu(final PkgDetail pkgDetail, final Comp comp, final boolean z) {
        String[] strArr;
        final boolean zComponentEnabled = componentEnabled(pkgDetail.pkg, comp.name);
        if (z) {
            strArr = new String[]{"Launch", zComponentEnabled ? "Disable component" : "Enable component", "Open app inspector"};
        } else {
            strArr = new String[]{"Service actions…", zComponentEnabled ? "Disable component" : "Enable component", "Force-stop owning package", "Open app inspector"};
        }
        Ui.dialogBuilder(this).setTitle(shortComponent(pkgDetail.pkg, comp.name)).setMessage(pkgDetail.pkg + SharePayload.PAGE_PATH + comp.name + (comp.exported ? "\nExported" : "\nNot exported") + "\nState: " + (zComponentEnabled ? "enabled" : "disabled")).setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda18
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RadioSurveyActivity.this.lambda$showCompMenu$17(z, pkgDetail, comp, zComponentEnabled, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showCompMenu$17(boolean z, PkgDetail pkgDetail, Comp comp, boolean z2, DialogInterface dialogInterface, int i) {
        if (z) {
            if (i != 0) {
                if (i == 1) {
                    setComponent(pkgDetail, comp, !z2, null);
                    return;
                } else {
                    openInspector(pkgDetail);
                    return;
                }
            }
            launchActivityRow(pkgDetail, comp);
            return;
        }
        if (i != 0) {
            if (i == 1) {
                setComponent(pkgDetail, comp, !z2, null);
                return;
            } else if (i == 2) {
                forceStopPackage(pkgDetail);
                return;
            } else {
                openInspector(pkgDetail);
                return;
            }
        }
        showServiceActions(pkgDetail, comp);
    }

    private void showServiceActions(final PkgDetail pkgDetail, final Comp comp) {
        String str;
        final boolean zComponentEnabled = componentEnabled(pkgDetail.pkg, comp.name);
        String[] strArr = {"Start service", "Start foreground service", "Stop service", zComponentEnabled ? "Disable component" : "Enable component", "Force-stop owning package", "Open app inspector"};
        AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle(shortComponent(pkgDetail.pkg, comp.name));
        String str2 = pkgDetail.pkg;
        String str3 = comp.name;
        String str4 = comp.exported ? "\nExported" : "\nNot exported — start/stop go through the shell bridge and may refuse";
        String str5 = zComponentEnabled ? "enabled" : "disabled";
        if (isRadioCritical(pkgDetail.pkg, comp.name)) {
            str = "\nRadio-critical: stopping or disabling can drop calls/data until re-enabled or reboot.";
        } else {
            str = "";
        }
        title.setMessage(str2 + SharePayload.PAGE_PATH + str3 + str4 + "\nState: " + str5 + str).setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda3
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RadioSurveyActivity.this.lambda$showServiceActions$19(pkgDetail, comp, zComponentEnabled, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showServiceActions$19(final PkgDetail pkgDetail, final Comp comp, boolean z, DialogInterface dialogInterface, int i) {
        switch (i) {
            case 0:
                runServiceShell("startservice", pkgDetail, comp);
                break;
            case 1:
                runServiceShell("start-foreground-service", pkgDetail, comp);
                break;
            case 2:
                guardDestructive(pkgDetail.pkg, comp.name, "Stop", new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda24
                    @Override // java.lang.Runnable
                    public final void run() {
                        RadioSurveyActivity.this.lambda$showServiceActions$18(pkgDetail, comp);
                    }
                }, null);
                break;
            case 3:
                setComponent(pkgDetail, comp, !z, null);
                break;
            case 4:
                forceStopPackage(pkgDetail);
                break;
            default:
                openInspector(pkgDetail);
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showServiceActions$18(PkgDetail pkgDetail, Comp comp) {
        runServiceShell("stopservice", pkgDetail, comp);
    }

    private static boolean safeShellToken(String str) {
        return str != null && str.matches("[A-Za-z0-9_.$]+");
    }

    private void runServiceShell(String str, PkgDetail pkgDetail, Comp comp) {
        if (!safeShellToken(pkgDetail.pkg) || !safeShellToken(comp.name)) {
            Toast.makeText(this, "Refused: component name is not shell-safe.", 1).show();
            return;
        }
        String str2 = "am " + str + " --user 0 -n " + pkgDetail.pkg + SharePayload.PAGE_PATH + comp.name;
        setStatus("Running: " + str2);
        AdbStarter.runShellCommand(this, str2, new AnonymousClass4(str2, str));
    }

    /* JADX INFO: renamed from: app.control.launcher.RadioSurveyActivity$4, reason: invalid class name */
    class AnonymousClass4 implements AdbStarter.ShellCallback {
        final /* synthetic */ String val$cmd;
        final /* synthetic */ String val$verb;

        AnonymousClass4(String str, String str2) {
            this.val$cmd = str;
            this.val$verb = str2;
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(String str) {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, String str, String str2) {
            String str3;
            if (RadioSurveyActivity.this.destroyed) {
                return;
            }
            final String strTrim = str == null ? "" : str.trim();
            final String strTrim2 = str2 != null ? str2.trim() : "";
            RadioSurveyActivity radioSurveyActivity = RadioSurveyActivity.this;
            String str4 = this.val$cmd;
            if (z) {
                str3 = strTrim.isEmpty() ? "(no output)" : strTrim;
            } else {
                str3 = "FAILED: " + strTrim2;
            }
            OwnLog.log(radioSurveyActivity, "Radio survey", str4 + " -> " + str3);
            RadioSurveyActivity radioSurveyActivity2 = RadioSurveyActivity.this;
            final String str5 = this.val$cmd;
            final String str6 = this.val$verb;
            radioSurveyActivity2.runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass4.this.lambda$onDone$0(str5, z, strTrim, str6, strTrim2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$0(String str, boolean z, String str2, String str3, String str4) {
            if (RadioSurveyActivity.this.destroyed) {
                return;
            }
            RadioSurveyActivity.this.setStatus("");
            RadioSurveyActivity radioSurveyActivity = RadioSurveyActivity.this;
            String str5 = "$ " + str;
            if (!z) {
                str2 = "✗ " + str4;
            } else if (str2.isEmpty()) {
                str2 = "(no output — Android did not confirm; the service may not have " + str3.replace("service", "") + "ed)";
            }
            radioSurveyActivity.showTextDialog(str5, str2);
        }
    }

    private void setComponent(final PkgDetail pkgDetail, final Comp comp, final boolean z, final Switch r11) {
        Runnable runnable = new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$setComponent$22(r11, pkgDetail, comp, z);
            }
        };
        if (z) {
            runnable.run();
        } else {
            guardDestructive(pkgDetail.pkg, comp.name, "Disable", runnable, new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    RadioSurveyActivity.this.lambda$setComponent$23(r11, pkgDetail, comp);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponent$22(final Switch r9, final PkgDetail pkgDetail, final Comp comp, final boolean z) {
        if (r9 != null) {
            r9.setEnabled(false);
        }
        new Thread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$setComponent$21(pkgDetail, comp, z, r9);
            }
        }, "radio-component-toggle").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponent$21(final PkgDetail pkgDetail, final Comp comp, boolean z, final Switch r13) {
        final ShellBridgeClient.Response componentEnabled = BridgeControl.setComponentEnabled(this, BridgeControl.ORIGIN_UI, pkgDetail.pkg, comp.name, z);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$setComponent$20(pkgDetail, comp, componentEnabled, r13);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponent$20(PkgDetail pkgDetail, Comp comp, ShellBridgeClient.Response response, Switch r6) {
        String str;
        if (this.destroyed) {
            return;
        }
        boolean zComponentEnabled = componentEnabled(pkgDetail.pkg, comp.name);
        if (response.ok) {
            str = response.text + " (read back: " + (zComponentEnabled ? "enabled" : "disabled") + ")";
        } else {
            str = response.error;
        }
        Toast.makeText(this, str, 1).show();
        if (r6 != null) {
            r6.setTag(Boolean.TRUE);
            r6.setChecked(zComponentEnabled);
            r6.setTag(null);
            r6.setEnabled(!ProtectedOverride.isOwnPackage(pkgDetail.pkg));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponent$23(Switch r2, PkgDetail pkgDetail, Comp comp) {
        if (r2 != null) {
            r2.setTag(Boolean.TRUE);
            r2.setChecked(componentEnabled(pkgDetail.pkg, comp.name));
            r2.setTag(null);
        }
    }

    private void forceStopPackage(final PkgDetail pkgDetail) {
        guardDestructive(pkgDetail.pkg, null, "Force-stop", new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$forceStopPackage$26(pkgDetail);
            }
        }, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$forceStopPackage$26(final PkgDetail pkgDetail) {
        new Thread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$forceStopPackage$25(pkgDetail);
            }
        }, "radio-force-stop").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$forceStopPackage$25(final PkgDetail pkgDetail) {
        final ShellBridgeClient.Response responseForceStop = BridgeControl.forceStop(this, BridgeControl.ORIGIN_UI, pkgDetail.pkg);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                RadioSurveyActivity.this.lambda$forceStopPackage$24(responseForceStop, pkgDetail);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$forceStopPackage$24(ShellBridgeClient.Response response, PkgDetail pkgDetail) {
        String str;
        if (this.destroyed) {
            return;
        }
        if (response.ok) {
            str = "Force-stopped " + pkgDetail.label + " (" + pkgDetail.pkg + ").";
        } else {
            str = response.error;
        }
        Toast.makeText(this, str, 1).show();
    }

    private void openInspector(PkgDetail pkgDetail) {
        try {
            startActivity(AppInspectorActivity.intent(this, pkgDetail.pkg, pkgDetail.label, AppInspectorActivity.MODE_ACTIVITIES));
        } catch (Exception e) {
            Toast.makeText(this, "Inspector would not open: " + String.valueOf(e), 1).show();
        }
    }

    private void showBinderActions(final String str) {
        Ui.dialogBuilder(this).setTitle(str).setMessage("System binder service" + (isRadioCritical(str, "") ? " — radio-critical." : ".") + "\n\nSafe actions here are reading its report. No blind service call is guessed: binder transactions need this service's own interface codes, and a wrong transact can crash the radio stack. To act on the radio, use the declared activity/service rows above.").setPositiveButton("Full dumpsys", new DialogInterface.OnClickListener() { // from class: app.control.launcher.RadioSurveyActivity$$ExternalSyntheticLambda7
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RadioSurveyActivity.this.lambda$showBinderActions$27(str, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showBinderActions$27(String str, DialogInterface dialogInterface, int i) {
        showFullDumpsys(str);
    }

    private void showFullDumpsys(String str) {
        if (str == null || !str.matches("[A-Za-z0-9_.\\-]+")) {
            Toast.makeText(this, "Refused: service name is not shell-safe.", 1).show();
            return;
        }
        String str2 = "dumpsys " + str;
        setStatus("Running: " + str2);
        AdbStarter.runShellCommand(this, str2, new AnonymousClass5(str2));
    }

    /* JADX INFO: renamed from: app.control.launcher.RadioSurveyActivity$5, reason: invalid class name */
    class AnonymousClass5 implements AdbStarter.ShellCallback {
        final /* synthetic */ String val$cmd;

        AnonymousClass5(String str) {
            this.val$cmd = str;
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(String str) {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, String str, String str2) {
            String str3;
            if (RadioSurveyActivity.this.destroyed) {
                return;
            }
            final String str4 = str == null ? "" : str;
            final String str5 = str2 == null ? "" : str2;
            RadioSurveyActivity radioSurveyActivity = RadioSurveyActivity.this;
            String str6 = this.val$cmd;
            if (z) {
                str3 = str4.length() + " chars";
            } else {
                str3 = "FAILED: " + str5;
            }
            OwnLog.log(radioSurveyActivity, "Radio survey", str6 + " -> " + str3);
            RadioSurveyActivity radioSurveyActivity2 = RadioSurveyActivity.this;
            final String str7 = this.val$cmd;
            radioSurveyActivity2.runOnUiThread(new Runnable() { // from class: app.control.launcher.RadioSurveyActivity$5$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass5.this.lambda$onDone$0(str7, z, str4, str5);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$0(String str, boolean z, String str2, String str3) {
            String strCap;
            if (RadioSurveyActivity.this.destroyed) {
                return;
            }
            RadioSurveyActivity.this.setStatus("");
            RadioSurveyActivity radioSurveyActivity = RadioSurveyActivity.this;
            String str4 = "$ " + str;
            if (z) {
                if (str2.trim().isEmpty()) {
                    str2 = "(no output)";
                }
                strCap = RadioSurveyActivity.cap(str2, 30000);
            } else {
                strCap = "✗ " + str3;
            }
            radioSurveyActivity.showTextDialog(str4, strCap);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showTextDialog(String str, String str2) {
        TextView textView = new TextView(this);
        textView.setText(str2);
        textView.setTextSize(12.0f);
        textView.setTypeface(Typeface.MONOSPACE);
        textView.setTextColor(Ui.TEXT);
        textView.setTextIsSelectable(true);
        int iDp = Ui.dp(this, 20.0f);
        textView.setPadding(iDp, Ui.dp(this, 8.0f), iDp, Ui.dp(this, 8.0f));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(textView);
        Ui.dialogBuilder(this).setTitle(str).setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private static String join(List<String> list) {
        return join(list, StringUtils.LF);
    }

    private static String join(List<String> list, String str) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(str);
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
