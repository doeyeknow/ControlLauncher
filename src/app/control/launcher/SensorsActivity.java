/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;

public class SensorsActivity extends ThemedActivity {
    private Panel panel;

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) SensorsActivity.class));
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Sensors"));
        this.panel = new Panel(this, linearLayoutColumn);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.panel != null) {
            this.panel.destroy();
        }
        super.onDestroy();
    }

    static final class Panel {
        private static final int FILTER_ACTIVE = 1;
        private static final int FILTER_ALL = 0;
        private static final int FILTER_VENDOR = 2;
        private static final int FILTER_WAKE = 3;
        private static final int MAX_REGISTRATIONS = 40;
        private static final int MAX_SENSOR_CARDS = 120;
        private static final int RAW_CAP = 60000;
        private final Activity a;
        private LinearLayout contentBox;
        private boolean destroyed;
        private SensorServiceDump dump;
        private int loadGeneration;
        private boolean rawExpanded;
        private EditText search;
        private TextView statusLine;
        private final List<Button> filterButtons = new ArrayList();
        private int filter = 0;
        private String sourceLine = "";
        private String rawText = "";

        Panel(Activity activity, LinearLayout linearLayout) {
            this.a = activity;
            build(linearLayout);
            load();
        }

        void destroy() {
            this.destroyed = true;
            this.loadGeneration++;
        }

        private void build(LinearLayout linearLayout) {
            this.statusLine = Ui.text(this.a, "", 13.0f, Ui.DIM);
            linearLayout.addView(this.statusLine, Ui.wrap(0, 6, 0, 0, this.a));
            LinearLayout linearLayoutRow = Ui.row(this.a);
            Button buttonSmallButton = Ui.smallButton(this.a, "Refresh");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SensorsActivity$Panel$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$build$0(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
            Button buttonSmallButton2 = Ui.smallButton(this.a, "Live sensor data");
            buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SensorsActivity$Panel$$ExternalSyntheticLambda2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$build$1(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton2);
            linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.a));
            this.search = Ui.input(this.a, "Search sensors, types, clients…");
            this.search.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.SensorsActivity.Panel.1
                @Override // android.text.TextWatcher
                public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                }

                @Override // android.text.TextWatcher
                public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                    Panel.this.render();
                }

                @Override // android.text.TextWatcher
                public void afterTextChanged(Editable editable) {
                }
            });
            linearLayout.addView(this.search, Ui.wrap(0, 8, 0, 0, this.a));
            LinearLayout linearLayoutRow2 = Ui.row(this.a);
            addFilter(linearLayoutRow2, "All", 0);
            addFilter(linearLayoutRow2, "Active", 1);
            addFilter(linearLayoutRow2, "Vendor", 2);
            addFilter(linearLayoutRow2, "Wake-up", 3);
            linearLayout.addView(linearLayoutRow2, Ui.wrap(0, 4, 0, 0, this.a));
            this.contentBox = Ui.column(this.a);
            linearLayout.addView(this.contentBox, Ui.wrap(0, 4, 0, 0, this.a));
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$build$0(View view) {
            load();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$build$1(View view) {
            LiveSensorsActivity.openFloating(this.a);
        }

        private void addFilter(LinearLayout linearLayout, String str, final int i) {
            Button buttonSmallButton = Ui.smallButton(this.a, str);
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SensorsActivity$Panel$$ExternalSyntheticLambda3
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$addFilter$2(i, view);
                }
            });
            this.filterButtons.add(buttonSmallButton);
            linearLayout.addView(buttonSmallButton);
            paintFilters();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$addFilter$2(int i, View view) {
            this.filter = i;
            paintFilters();
            render();
        }

        private void paintFilters() {
            String[] strArr = {"All", "Active", "Vendor", "Wake-up"};
            int i = 0;
            while (i < this.filterButtons.size()) {
                Button button = this.filterButtons.get(i);
                boolean z = this.filter == i;
                button.setText(strArr[i]);
                button.setBackground(z ? Ui.rounded(this.a, Ui.ACCENT, 9.0f) : Ui.roundedStroke(this.a, Ui.SURFACE, 9.0f, Ui.LINE));
                button.setTextColor(z ? Ui.ACCENT_INK : Ui.TEXT);
                i++;
            }
        }

        private void load() {
            int i = this.loadGeneration + 1;
            this.loadGeneration = i;
            this.statusLine.setText("Running dumpsys sensorservice through the bridge…");
            AdbStarter.runShellCommand(this.a, "dumpsys sensorservice", new AnonymousClass2(i));
        }

        /* JADX INFO: renamed from: app.control.launcher.SensorsActivity$Panel$2, reason: invalid class name */
        class AnonymousClass2 implements AdbStarter.ShellCallback {
            final /* synthetic */ int val$generation;

            AnonymousClass2(int i) {
                this.val$generation = i;
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onStatus(final String str) {
                Activity activity = Panel.this.a;
                final int i = this.val$generation;
                activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.SensorsActivity$Panel$2$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass2.this.lambda$onStatus$0(i, str);
                    }
                });
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onStatus$0(int i, String str) {
                if (!Panel.this.destroyed && i == Panel.this.loadGeneration) {
                    Panel.this.statusLine.setText(str);
                }
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onDone(boolean z, String str, String str2) {
                String strTrim;
                String str3 = "";
                if (str == null) {
                    str = "";
                }
                SensorServiceDump sensorServiceDump = z ? SensorServiceDump.parse(str) : null;
                if (sensorServiceDump != null && !sensorServiceDump.sensors.isEmpty()) {
                    if (!sensorServiceDump.capturedAt.isEmpty()) {
                        str3 = " · captured " + sensorServiceDump.capturedAt;
                    }
                    Panel.this.show(this.val$generation, sensorServiceDump, "Source: dumpsys sensorservice via the shell bridge" + str3, str);
                    return;
                }
                if (!z) {
                    if (str2 == null || str2.trim().isEmpty()) {
                        strTrim = "the bridge command failed";
                    } else {
                        strTrim = str2.trim();
                    }
                } else {
                    strTrim = "the bridge returned no sensor list";
                }
                SensorServiceDump sensorServiceDumpFallbackDump = Panel.this.fallbackDump();
                String str4 = "Bridge dump unavailable (" + strTrim + "). Showing the fallback source: SensorManager enumeration. Active sensors, clients, fusion, recent events, and registrations need the bridge dump.";
                Panel panel = Panel.this;
                int i = this.val$generation;
                if (str.isEmpty()) {
                    str = strTrim;
                }
                panel.show(i, sensorServiceDumpFallbackDump, str4, str);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void show(final int i, final SensorServiceDump sensorServiceDump, final String str, final String str2) {
            this.a.runOnUiThread(new Runnable() { // from class: app.control.launcher.SensorsActivity$Panel$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    Panel.this.lambda$show$3(i, sensorServiceDump, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$show$3(int i, SensorServiceDump sensorServiceDump, String str, String str2) {
            if (this.destroyed || i != this.loadGeneration) {
                return;
            }
            this.dump = sensorServiceDump;
            this.sourceLine = str;
            if (str2 == null) {
                str2 = "";
            }
            this.rawText = str2;
            this.rawExpanded = false;
            this.statusLine.setText("");
            render();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public SensorServiceDump fallbackDump() {
            SensorServiceDump sensorServiceDump = new SensorServiceDump();
            try {
                SensorManager sensorManager = (SensorManager) this.a.getSystemService("sensor");
                if (sensorManager == null) {
                    return sensorServiceDump;
                }
                for (Sensor sensor : sensorManager.getSensorList(-1)) {
                    SensorServiceDump.SensorInfo sensorInfo = new SensorServiceDump.SensorInfo();
                    sensorInfo.handle = sensor.getId() == 0 ? "" : String.format(Locale.US, "0x%08x", Integer.valueOf(sensor.getId()));
                    sensorInfo.name = nullToEmpty(sensor.getName());
                    sensorInfo.vendor = nullToEmpty(sensor.getVendor());
                    sensorInfo.version = String.valueOf(sensor.getVersion());
                    sensorInfo.stringType = nullToEmpty(sensor.getStringType());
                    sensorInfo.numericType = String.valueOf(sensor.getType());
                    sensorInfo.maxRange = formatFloat(sensor.getMaximumRange());
                    sensorInfo.resolution = formatFloat(sensor.getResolution());
                    sensorInfo.power = formatFloat(sensor.getPower()) + " mA";
                    sensorInfo.minDelay = sensor.getMinDelay() + "us";
                    sensorInfo.maxDelay = sensor.getMaxDelay() + "us";
                    sensorInfo.reportingMode = reportingModeName(sensor.getReportingMode());
                    sensorInfo.wakeUp = sensor.isWakeUpSensor() ? "wakeUp" : "non-wakeUp";
                    if (sensor.getFifoMaxEventCount() > 0 || sensor.getFifoReservedEventCount() > 0) {
                        sensorInfo.batching = "FIFO (max,reserved) = (" + sensor.getFifoMaxEventCount() + ", " + sensor.getFifoReservedEventCount() + ") events";
                    } else {
                        sensorInfo.batching = "no batching";
                    }
                    if (sensor.isDynamicSensor()) {
                        sensorInfo.extras.add("dynamic");
                    }
                    if (sensor.isAdditionalInfoSupported()) {
                        sensorInfo.extras.add("has-additional-info");
                    }
                    sensorServiceDump.sensors.add(sensorInfo);
                }
            } catch (Exception e) {
            }
            return sensorServiceDump;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void render() {
            this.contentBox.removeAllViews();
            if (this.dump == null) {
                this.contentBox.addView(Ui.body(this.a, "Loading sensors…"));
                return;
            }
            String lowerCase = this.search.getText().toString().trim().toLowerCase(Locale.US);
            addCard("Overview", overviewText(), true);
            renderActive(lowerCase);
            renderClients(lowerCase);
            renderSensors(lowerCase);
            renderFusion(lowerCase);
            renderRecent(lowerCase);
            renderRegistrations(lowerCase);
            renderOther(lowerCase);
            renderRaw();
        }

        private String overviewText() {
            StringBuilder sb = new StringBuilder(this.sourceLine);
            sb.append("\n\n").append(this.dump.sensors.size()).append(" sensors listed");
            if (!this.dump.activeSensors.isEmpty()) {
                sb.append(" · ").append(this.dump.activeSensors.size()).append(" active");
            }
            if (!this.dump.clients.isEmpty()) {
                sb.append(" · ").append(this.dump.clients.size()).append(" client connections");
            }
            if (!this.dump.deviceSummary.isEmpty()) {
                sb.append(StringUtils.LF).append(this.dump.deviceSummary);
            }
            Iterator<String> it = this.dump.serviceState.iterator();
            while (it.hasNext()) {
                sb.append(StringUtils.LF).append(it.next());
            }
            if (!this.dump.directConnectionCount.isEmpty()) {
                sb.append("\nDirect connections: ").append(this.dump.directConnectionCount);
            }
            return sb.toString();
        }

        private void renderActive(String str) {
            boolean z;
            if (this.dump.activeSensors.isEmpty() && this.dump.deviceActive.isEmpty()) {
                return;
            }
            this.contentBox.addView(Ui.sectionLabel(this.a, "Active sensors"));
            boolean z2 = false;
            for (SensorServiceDump.ActiveSensor activeSensor : this.dump.activeSensors) {
                String strActiveText = activeText(activeSensor, sensorFor(activeSensor.handle));
                if (matches(str, activeSensor.name + StringUtils.SPACE + activeSensor.handle + StringUtils.SPACE + strActiveText)) {
                    addCard(activeSensor.name, strActiveText, false);
                    z2 = true;
                }
            }
            for (SensorServiceDump.DeviceActive deviceActive : this.dump.deviceActive) {
                Iterator<SensorServiceDump.ActiveSensor> it = this.dump.activeSensors.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        z = false;
                        break;
                    } else if (it.next().handle.equalsIgnoreCase(deviceActive.handle)) {
                        z = true;
                        break;
                    }
                }
                if (!z) {
                    SensorServiceDump.SensorInfo sensorInfoSensorFor = sensorFor(deviceActive.handle);
                    String str2 = (sensorInfoSensorFor == null || sensorInfoSensorFor.name.isEmpty()) ? deviceActive.handle : sensorInfoSensorFor.name;
                    String strDeviceActiveText = deviceActiveText(deviceActive);
                    if (matches(str, str2 + StringUtils.SPACE + deviceActive.handle + StringUtils.SPACE + strDeviceActiveText)) {
                        addCard(str2, strDeviceActiveText, false);
                        z2 = true;
                    }
                }
            }
            if (!z2) {
                this.contentBox.addView(Ui.body(this.a, "No active sensor matches the search."));
            }
        }

        private String activeText(SensorServiceDump.ActiveSensor activeSensor, SensorServiceDump.SensorInfo sensorInfo) {
            StringBuilder sb = new StringBuilder();
            appendLine(sb, "Handle", activeSensor.handle);
            appendLine(sb, "Connections", activeSensor.connections);
            if (sensorInfo != null) {
                appendLine(sb, "Type", typeText(sensorInfo));
                appendLine(sb, "Vendor", sensorInfo.vendor);
            }
            SensorServiceDump.DeviceActive deviceActiveDeviceActiveFor = this.dump.deviceActiveFor(activeSensor.handle);
            if (deviceActiveDeviceActiveFor != null) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(deviceActiveText(deviceActiveDeviceActiveFor));
            }
            return sb.toString();
        }

        private String deviceActiveText(SensorServiceDump.DeviceActive deviceActive) {
            StringBuilder sb = new StringBuilder();
            appendLine(sb, "Device active count", deviceActive.activeCount);
            appendLine(sb, "Requested sampling periods", periodsText(deviceActive.samplingPeriodsMs, "ms"));
            appendLine(sb, "Selected sampling period", deviceActive.selectedSamplingMs);
            appendLine(sb, "Requested batching periods", periodsText(deviceActive.batchingPeriodsMs, "ms"));
            appendLine(sb, "Selected batching period", deviceActive.selectedBatchingMs);
            return sb.toString();
        }

        private void renderClients(String str) {
            renderClientGroup("Sensor clients", this.dump.clients, str);
            renderClientGroup("Direct connections", this.dump.directClients, str);
        }

        private void renderClientGroup(String str, List<SensorServiceDump.Client> list, String str2) {
            if (list.isEmpty()) {
                return;
            }
            this.contentBox.addView(Ui.sectionLabel(this.a, str));
            boolean z = false;
            for (SensorServiceDump.Client client : list) {
                String strClientText = clientText(client);
                String str3 = client.name.isEmpty() ? "Connection " + client.number : client.name;
                if (matches(str2, str3 + StringUtils.SPACE + strClientText)) {
                    addCard(str3, strClientText, false);
                    z = true;
                }
            }
            if (!z) {
                this.contentBox.addView(Ui.body(this.a, "No client matches the search."));
            }
        }

        private String clientText(SensorServiceDump.Client client) {
            StringBuilder sb = new StringBuilder();
            appendLine(sb, "Connection", client.number);
            appendLine(sb, "Operating mode", client.operatingMode);
            appendLine(sb, "UID", client.uid);
            appendLine(sb, "Wake-lock references", client.wakeLockRefCount);
            if (!client.cacheSize.isEmpty() || !client.maxCacheSize.isEmpty()) {
                appendLine(sb, "Event cache", client.cacheSize + " / " + client.maxCacheSize);
            }
            for (SensorServiceDump.ClientSensor clientSensor : client.sensors) {
                if (sb.length() > 0) {
                    sb.append("\n\n");
                }
                sb.append(clientSensor.name.isEmpty() ? clientSensor.handle : clientSensor.name);
                if (!clientSensor.handle.isEmpty()) {
                    sb.append(" (").append(clientSensor.handle).append(')');
                }
                appendLine(sb, "Status", clientSensor.status);
                appendLine(sb, "Pending flush events", clientSensor.pendingFlushEvents);
                SensorServiceDump.DeviceActive deviceActiveDeviceActiveFor = this.dump.deviceActiveFor(clientSensor.handle);
                if (deviceActiveDeviceActiveFor != null) {
                    appendLine(sb, "Selected sampling period", deviceActiveDeviceActiveFor.selectedSamplingMs);
                    appendLine(sb, "Selected batching period", deviceActiveDeviceActiveFor.selectedBatchingMs);
                }
                SensorServiceDump.Registration registrationLatestRegistration = this.dump.latestRegistration(client.name, clientSensor.handle);
                if (registrationLatestRegistration != null && !registrationLatestRegistration.samplingPeriodUs.isEmpty()) {
                    appendLine(sb, "Latest registration sampling", periodUsText(registrationLatestRegistration.samplingPeriodUs) + " at " + registrationLatestRegistration.time);
                    appendLine(sb, "Latest registration batching", periodUsText(registrationLatestRegistration.batchingPeriodUs));
                }
            }
            return sb.toString();
        }

        private void renderSensors(String str) {
            String str2;
            this.contentBox.addView(Ui.sectionLabel(this.a, "Sensor list"));
            ArrayList<SensorServiceDump.SensorInfo> arrayList = new ArrayList(this.dump.sensors);
            Collections.sort(arrayList, new Comparator() { // from class: app.control.launcher.SensorsActivity$Panel$$ExternalSyntheticLambda0
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return SensorsActivity.Panel.lambda$renderSensors$4((SensorServiceDump.SensorInfo) obj, (SensorServiceDump.SensorInfo) obj2);
                }
            });
            int i = 0;
            int i2 = 0;
            for (SensorServiceDump.SensorInfo sensorInfo : arrayList) {
                if (filterMatches(sensorInfo) && matches(str, sensorInfo.searchText())) {
                    i++;
                    if (i2 < 120) {
                        String str3 = sensorInfo.name.isEmpty() ? sensorInfo.stringType : sensorInfo.name;
                        if (this.dump.isActive(sensorInfo)) {
                            str3 = str3 + "  ·  ACTIVE";
                        }
                        addCard(str3, sensorText(sensorInfo), false);
                        i2++;
                    }
                }
            }
            if (i == 0) {
                LinearLayout linearLayout = this.contentBox;
                Activity activity = this.a;
                if (this.dump.sensors.isEmpty()) {
                    str2 = "No sensors were reported.";
                } else {
                    str2 = "No sensor matches the search/filter.";
                }
                linearLayout.addView(Ui.body(activity, str2));
                return;
            }
            if (i > i2) {
                this.contentBox.addView(Ui.body(this.a, "Showing " + i2 + " of " + i + " matching sensors — refine the search to see the rest."));
            }
        }

        static /* synthetic */ int lambda$renderSensors$4(SensorServiceDump.SensorInfo sensorInfo, SensorServiceDump.SensorInfo sensorInfo2) {
            int iCompareToIgnoreCase = sensorInfo.name.compareToIgnoreCase(sensorInfo2.name);
            if (iCompareToIgnoreCase != 0) {
                return iCompareToIgnoreCase;
            }
            int iCompareToIgnoreCase2 = sensorInfo.stringType.compareToIgnoreCase(sensorInfo2.stringType);
            return iCompareToIgnoreCase2 != 0 ? iCompareToIgnoreCase2 : sensorInfo.handle.compareToIgnoreCase(sensorInfo2.handle);
        }

        private boolean filterMatches(SensorServiceDump.SensorInfo sensorInfo) {
            switch (this.filter) {
                case 1:
                    return this.dump.isActive(sensorInfo);
                case 2:
                    return sensorInfo.isVendor();
                case 3:
                    return "wakeUp".equalsIgnoreCase(sensorInfo.wakeUp);
                default:
                    return true;
            }
        }

        private String sensorText(SensorServiceDump.SensorInfo sensorInfo) {
            StringBuilder sb = new StringBuilder();
            appendLine(sb, "Type", typeText(sensorInfo));
            appendLine(sb, "Vendor", sensorInfo.vendor);
            appendLine(sb, "Version", sensorInfo.version);
            appendLine(sb, "Handle", sensorInfo.handle);
            appendLine(sb, "Reporting mode", sensorInfo.reportingMode);
            appendLine(sb, "Wake-up", wakeText(sensorInfo.wakeUp));
            appendLine(sb, "Maximum range", sensorInfo.maxRange);
            appendLine(sb, "Resolution", sensorInfo.resolution);
            appendLine(sb, "Power", sensorInfo.power);
            appendLine(sb, "Minimum delay", delayText(sensorInfo.minDelay));
            appendLine(sb, "Maximum delay", delayText(sensorInfo.maxDelay));
            appendLine(sb, "Minimum rate", sensorInfo.minRate);
            appendLine(sb, "Maximum rate", sensorInfo.maxRate);
            appendLine(sb, "Batching / FIFO", sensorInfo.batching);
            appendLine(sb, "Required permission", sensorInfo.permission);
            appendLine(sb, "Flags", sensorInfo.flags);
            Iterator<String> it = sensorInfo.extras.iterator();
            while (it.hasNext()) {
                appendLine(sb, "Also reported", it.next());
            }
            SensorServiceDump.DeviceActive deviceActiveDeviceActiveFor = this.dump.deviceActiveFor(sensorInfo.handle);
            if (deviceActiveDeviceActiveFor != null) {
                appendLine(sb, "Device active count", deviceActiveDeviceActiveFor.activeCount);
                appendLine(sb, "Selected sampling period", deviceActiveDeviceActiveFor.selectedSamplingMs);
                appendLine(sb, "Selected batching period", deviceActiveDeviceActiveFor.selectedBatchingMs);
            }
            return sb.toString();
        }

        private void renderFusion(String str) {
            String string;
            if (this.dump.fusionStates.isEmpty()) {
                return;
            }
            this.contentBox.addView(Ui.sectionLabel(this.a, "Fusion states"));
            boolean z = false;
            for (SensorServiceDump.FusionState fusionState : this.dump.fusionStates) {
                String str2 = fusionState.name.isEmpty() ? "Fusion" : fusionState.name;
                if (fusionState.state.isEmpty()) {
                    string = fusionState.raw;
                } else {
                    StringBuilder sb = new StringBuilder();
                    appendLine(sb, "State", fusionState.state);
                    appendLine(sb, "Clients", fusionState.clients);
                    appendLine(sb, "Gyro rate", fusionState.gyroRate);
                    appendLine(sb, "Quaternion q", fusionState.quaternion);
                    appendLine(sb, "Bias b", fusionState.bias);
                    string = sb.toString();
                }
                if (matches(str, str2 + StringUtils.SPACE + string)) {
                    addCard(str2, string, false);
                    z = true;
                }
            }
            if (!z) {
                this.contentBox.addView(Ui.body(this.a, "No fusion state matches the search."));
            }
        }

        private void renderRecent(String str) {
            String strValueOf;
            if (this.dump.recentEvents.isEmpty()) {
                return;
            }
            this.contentBox.addView(Ui.sectionLabel(this.a, "Recent sensor events"));
            this.contentBox.addView(Ui.body(this.a, "Latest reported event per sensor; the full event history is in Raw output below."));
            boolean z = false;
            for (SensorServiceDump.RecentEvents recentEvents : this.dump.recentEvents) {
                StringBuilder sb = new StringBuilder();
                if (recentEvents.declaredCount.isEmpty()) {
                    strValueOf = String.valueOf(recentEvents.seenCount);
                } else {
                    strValueOf = recentEvents.declaredCount;
                }
                appendLine(sb, "Events in dump", strValueOf);
                appendLine(sb, "Latest wall time", recentEvents.latestWallTime);
                appendLine(sb, "Latest timestamp", recentEvents.latestTimestamp);
                appendLine(sb, "Latest values", recentEvents.latestValues);
                String string = sb.toString();
                if (matches(str, recentEvents.sensorName + StringUtils.SPACE + string)) {
                    addCard(recentEvents.sensorName, string, false);
                    z = true;
                }
            }
            if (!z) {
                this.contentBox.addView(Ui.body(this.a, "No recent-event sensor matches the search."));
            }
        }

        private void renderRegistrations(String str) {
            if (this.dump.registrations.isEmpty()) {
                return;
            }
            this.contentBox.addView(Ui.sectionLabel(this.a, "Previous registrations"));
            int i = 0;
            int i2 = 0;
            for (SensorServiceDump.Registration registration : this.dump.registrations) {
                SensorServiceDump.SensorInfo sensorInfoSensorFor = sensorFor(registration.handle);
                String str2 = sensorInfoSensorFor == null ? "" : sensorInfoSensorFor.name;
                String str3 = "+".equals(registration.action) ? "Registered " : "Unregistered ";
                if (str2.isEmpty()) {
                    str2 = registration.handle;
                }
                String str4 = str3 + str2;
                StringBuilder sb = new StringBuilder();
                appendLine(sb, "Time", registration.time);
                appendLine(sb, "Package", registration.packageName);
                appendLine(sb, "Handle", registration.handle);
                appendLine(sb, "PID / UID", registration.pid + " / " + registration.uid);
                if (!registration.samplingPeriodUs.isEmpty()) {
                    appendLine(sb, "Requested sampling period", periodUsText(registration.samplingPeriodUs));
                    appendLine(sb, "Requested batching period", periodUsText(registration.batchingPeriodUs));
                }
                String string = sb.toString();
                if (matches(str, str4 + StringUtils.SPACE + string)) {
                    i++;
                    if (i2 < 40) {
                        addCard(str4, string, false);
                        i2++;
                    }
                }
            }
            if (i == 0) {
                this.contentBox.addView(Ui.body(this.a, "No registration matches the search."));
            } else if (i > i2) {
                this.contentBox.addView(Ui.body(this.a, "Showing the latest " + i2 + " of " + i + " matching registrations; the rest are in Raw output below."));
            }
        }

        private void renderOther(String str) {
            if (this.dump.otherLineCount == 0) {
                return;
            }
            this.contentBox.addView(Ui.sectionLabel(this.a, "Other dump sections"));
            StringBuilder sb = new StringBuilder();
            int i = 0;
            for (String str2 : this.dump.otherLines) {
                if (matches(str, str2)) {
                    if (i >= 40) {
                        break;
                    }
                    if (sb.length() > 0) {
                        sb.append('\n');
                    }
                    sb.append(str2);
                    i++;
                }
            }
            if (i == 0) {
                this.contentBox.addView(Ui.body(this.a, "No other dump line matches the search."));
                return;
            }
            if (this.dump.otherLineCount > i) {
                sb.append("\n\nShowing ").append(i).append(" of ").append(this.dump.otherLineCount).append(" ungrouped lines; all of them are in Raw output below.");
            }
            addCard("Ungrouped lines", sb.toString(), false);
        }

        private void renderRaw() {
            String str;
            this.contentBox.addView(Ui.sectionLabel(this.a, "Raw output"));
            if (this.rawText.isEmpty()) {
                this.contentBox.addView(Ui.body(this.a, "No raw dump was returned."));
                return;
            }
            Button buttonSmallButton = Ui.smallButton(this.a, this.rawExpanded ? "Hide raw output" : "Show raw output");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SensorsActivity$Panel$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    Panel.this.lambda$renderRaw$5(view);
                }
            });
            this.contentBox.addView(buttonSmallButton, Ui.wrap(0, 4, 0, 0, this.a));
            if (!this.rawExpanded) {
                this.contentBox.addView(Ui.body(this.a, this.rawText.length() + " characters captured. Expand to inspect the complete dump text."));
                return;
            }
            String strSubstring = this.rawText;
            if (strSubstring.length() <= 60000) {
                str = "";
            } else {
                strSubstring = strSubstring.substring(0, 60000);
                str = "\n\n[Raw display capped at 60000 of " + this.rawText.length() + " characters.]";
            }
            TextView textViewText = Ui.text(this.a, strSubstring + str, 11.0f, Ui.TEXT);
            textViewText.setTypeface(Typeface.MONOSPACE);
            textViewText.setTextIsSelectable(true);
            textViewText.setBackgroundColor(Ui.SURFACE);
            int iDp = Ui.dp(this.a, 12.0f);
            textViewText.setPadding(iDp, Ui.dp(this.a, 10.0f), iDp, Ui.dp(this.a, 10.0f));
            this.contentBox.addView(textViewText, Ui.wrap(0, 8, 0, 0, this.a));
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$renderRaw$5(View view) {
            this.rawExpanded = !this.rawExpanded;
            render();
        }

        private void addCard(String str, String str2, boolean z) {
            LinearLayout linearLayoutCard = Ui.card(this.a);
            int iDp = Ui.dp(this.a, 14.0f);
            linearLayoutCard.setPadding(iDp, Ui.dp(this.a, 12.0f), iDp, Ui.dp(this.a, 12.0f));
            TextView textViewText = Ui.text(this.a, str, 16.0f, z ? Ui.ACCENT : Ui.TEXT);
            textViewText.setTypeface(Ui.typeface(this.a, 1));
            linearLayoutCard.addView(textViewText);
            if (str2 != null && !str2.trim().isEmpty()) {
                TextView textViewBody = Ui.body(this.a, str2);
                textViewBody.setTextIsSelectable(true);
                linearLayoutCard.addView(textViewBody, Ui.wrap(0, 6, 0, 0, this.a));
            }
            this.contentBox.addView(linearLayoutCard, Ui.wrap(0, 8, 0, 0, this.a));
        }

        private SensorServiceDump.SensorInfo sensorFor(String str) {
            if (str == null) {
                return null;
            }
            return this.dump.sensorsByHandle().get(str.toLowerCase(Locale.US));
        }

        private static boolean matches(String str, String str2) {
            return str.isEmpty() || str2.toLowerCase(Locale.US).contains(str);
        }

        private static void appendLine(StringBuilder sb, String str, String str2) {
            if (str2 == null || str2.trim().isEmpty()) {
                return;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(str).append(": ").append(str2.trim());
        }

        private static String typeText(SensorServiceDump.SensorInfo sensorInfo) {
            if (sensorInfo.stringType.isEmpty()) {
                return sensorInfo.numericType;
            }
            if (sensorInfo.numericType.isEmpty()) {
                return sensorInfo.stringType;
            }
            return sensorInfo.stringType + " (" + sensorInfo.numericType + ")";
        }

        private static String wakeText(String str) {
            if ("wakeUp".equalsIgnoreCase(str)) {
                return "yes (wakeUp)";
            }
            return "non-wakeUp".equalsIgnoreCase(str) ? "no (non-wakeUp)" : str;
        }

        private static String delayText(String str) {
            if (str == null || str.isEmpty()) {
                return "";
            }
            String strTrim = str.trim();
            try {
                long j = Long.parseLong(strTrim.replace("us", "").trim());
                if (j > 0) {
                    return strTrim + " (" + formatRate(1000000.0d / j) + " max)";
                }
                if (j < 0) {
                    return strTrim + " (no fixed delay)";
                }
                return strTrim;
            } catch (Exception e) {
                return strTrim; // M2: jadx dropped the catch-road return
            }
        }

        private static String periodUsText(String str) {
            if (str == null || str.isEmpty()) {
                return "";
            }
            try {
                long j = Long.parseLong(str.trim());
                if (j == 0) {
                    return "0 us (as fast as available / on-change)";
                }
                return j + " us (" + formatRate(1000000.0d / j) + ")";
            } catch (Exception e) {
                return str + " us";
            }
        }

        private static String periodsText(String str, String str2) {
            if (str == null || str.trim().isEmpty()) {
                return "";
            }
            return "{" + str.trim() + "} " + str2;
        }

        private static String formatRate(double d) {
            if (d >= 100.0d) {
                return String.format(Locale.US, "%.0f Hz", Double.valueOf(d));
            }
            return d >= 10.0d ? String.format(Locale.US, "%.1f Hz", Double.valueOf(d)) : String.format(Locale.US, "%.2f Hz", Double.valueOf(d));
        }

        private static String formatFloat(float f) {
            double d = f;
            if (d == Math.rint(d)) {
                return String.format(Locale.US, "%.0f", Float.valueOf(f));
            }
            return String.format(Locale.US, "%.6g", Float.valueOf(f));
        }

        private static String reportingModeName(int i) {
            switch (i) {
                case 0:
                    return "continuous";
                case 1:
                    return "on-change";
                case 2:
                    return "one-shot";
                case 3:
                    return "special-trigger";
                default:
                    return "mode " + i;
            }
        }

        private static String nullToEmpty(String str) {
            return str == null ? "" : str;
        }
    }
}
