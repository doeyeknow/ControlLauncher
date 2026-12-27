/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.eac.EACTags;

public class LiveSensorsActivity extends ThemedActivity implements SensorEventListener {
    private static final long ACTIVE_WINDOW_MS = 10000;
    private static final int FILTER_ACTIVE = 3;
    private static final int FILTER_ALL = 0;
    private static final int FILTER_GRIP = 1;
    private static final int FILTER_WAKE = 2;
    private static final int HISTORY_CAP = 160;
    private Entry detail;
    private LinearLayout detailBox;
    private TextView detailStats;
    private TextView detailValues;
    private LinearLayout gripBox;
    private TextView gripStateView;
    private long lastActiveRerenderMs;
    private LinearLayout listBox;
    private boolean listening;
    private SensorManager manager;
    private LinearLayout root;
    private ScrollView scroll;
    private HandlerThread sensorThread;
    private Sparkline sparkline;
    private TextView statusLine;
    private Handler uiHandler;
    private final List<Entry> entries = new ArrayList();
    private final Map<Sensor, Entry> bySensor = new IdentityHashMap();
    private int filter = 0;
    private String query = "";
    private final List<Button> filterButtons = new ArrayList();
    private final Runnable refreshTick = new Runnable() { // from class: app.control.launcher.LiveSensorsActivity.1
        @Override // java.lang.Runnable
        public void run() {
            LiveSensorsActivity.this.refreshUi();
            if (LiveSensorsActivity.this.uiHandler != null) {
                LiveSensorsActivity.this.uiHandler.postDelayed(this, 150L);
            }
        }
    };
    private final List<Entry> renderedRows = new ArrayList();

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) LiveSensorsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Entry {
        long count;
        long firstEventMs;
        final boolean gripFamily;
        long lastEventMs;
        long lastTimestampNs;
        final boolean mainGrip;
        float[] max;
        TextView metaView;
        float[] min;
        boolean registerFailed;
        final Sensor sensor;
        TextView valueView;
        float[] values;
        int accuracy = -1;
        final ArrayDeque<float[]> history = new ArrayDeque<>();

        Entry(Sensor sensor, boolean z, boolean z2) {
            this.sensor = sensor;
            this.gripFamily = z;
            this.mainGrip = z2;
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.manager = (SensorManager) getSystemService("sensor");
        collectSensors();
        buildUi();
    }

    private void collectSensors() {
        List<Sensor> listEmptyList;
        this.entries.clear();
        this.bySensor.clear();
        if (this.manager == null) {
            return;
        }
        Sensor sensorFindSensor = GripSensorRing.findSensor(this);
        try {
            listEmptyList = this.manager.getSensorList(-1);
        } catch (Throwable th) {
            listEmptyList = Collections.emptyList();
        }
        Iterator<Sensor> it = listEmptyList.iterator();
        while (it.hasNext()) {
            Sensor next = it.next();
            Entry entry = new Entry(next, isGripFamily(next), next == sensorFindSensor);
            this.entries.add(entry);
            this.bySensor.put(next, entry);
        }
        Collections.sort(this.entries, new Comparator() { // from class: app.control.launcher.LiveSensorsActivity$$ExternalSyntheticLambda5
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return LiveSensorsActivity.lambda$collectSensors$0((LiveSensorsActivity.Entry) obj, (LiveSensorsActivity.Entry) obj2);
            }
        });
    }

    static /* synthetic */ int lambda$collectSensors$0(Entry entry, Entry entry2) {
        if (entry.mainGrip != entry2.mainGrip) {
            return entry.mainGrip ? -1 : 1;
        }
        if (entry.gripFamily != entry2.gripFamily) {
            return entry.gripFamily ? -1 : 1;
        }
        int iCompareToIgnoreCase = name(entry.sensor).compareToIgnoreCase(name(entry2.sensor));
        return iCompareToIgnoreCase != 0 ? iCompareToIgnoreCase : typeText(entry.sensor).compareToIgnoreCase(typeText(entry2.sensor));
    }

    static boolean isGripFamily(Sensor sensor) {
        String str = name(sensor).toLowerCase(Locale.US) + StringUtils.SPACE + nullToEmpty(sensor.getStringType()).toLowerCase(Locale.US);
        if (str.contains("grip") || str.contains("sar")) {
            return true;
        }
        return (str.contains("proximity") && (str.contains("touch") || str.contains("sx9"))) || sensor.getType() == 65560;
    }

    private void buildUi() {
        this.root = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        this.root.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        this.scroll = new ScrollView(this);
        this.scroll.setBackgroundColor(Ui.BG);
        this.scroll.addView(this.root);
        setContentView(this.scroll);
        this.root.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        this.root.addView(Ui.screenTitle(this, "Live sensors"));
        this.statusLine = Ui.text(this, "", 13.0f, Ui.DIM);
        this.root.addView(this.statusLine, Ui.wrap(0, 4, 0, 0, this));
        this.root.addView(Ui.body(this, "Values stream while this screen is open; listeners stop when you leave. Tap a sensor for detail and a live graph. Some sensors (heart rate, step counter) need permissions Android may not have granted Control — those simply never fire here."), Ui.wrap(0, 6, 0, 0, this));
        this.gripBox = Ui.column(this);
        this.root.addView(this.gripBox, Ui.wrap(0, 8, 0, 0, this));
        EditText editTextInput = Ui.input(this, "Search sensors, types, vendors…");
        editTextInput.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.LiveSensorsActivity.2
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                LiveSensorsActivity.this.query = charSequence.toString().trim().toLowerCase(Locale.US);
                LiveSensorsActivity.this.renderList();
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        this.root.addView(editTextInput, Ui.wrap(0, 10, 0, 0, this));
        LinearLayout linearLayoutRow = Ui.row(this);
        addFilter(linearLayoutRow, "All", 0);
        addFilter(linearLayoutRow, "Grip family", 1);
        addFilter(linearLayoutRow, "Wake-up", 2);
        addFilter(linearLayoutRow, "Active", 3);
        this.root.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 0, this));
        this.detailBox = Ui.column(this);
        this.detailBox.setVisibility(8);
        this.root.addView(this.detailBox, Ui.wrap(0, 8, 0, 0, this));
        this.listBox = Ui.column(this);
        this.root.addView(this.listBox, Ui.wrap(0, 4, 0, 0, this));
        renderGrip();
        renderList();
    }

    private void addFilter(LinearLayout linearLayout, String str, final int i) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LiveSensorsActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LiveSensorsActivity.this.lambda$addFilter$1(i, view);
            }
        });
        this.filterButtons.add(buttonSmallButton);
        linearLayout.addView(buttonSmallButton);
        paintFilters();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addFilter$1(int i, View view) {
        this.filter = i;
        paintFilters();
        renderList();
    }

    private void paintFilters() {
        String[] strArr = {"All", "Grip family", "Wake-up", "Active"};
        int i = 0;
        while (i < this.filterButtons.size()) {
            Button button = this.filterButtons.get(i);
            boolean z = this.filter == i;
            button.setText(strArr[i]);
            button.setBackground(z ? Ui.rounded(this, Ui.ACCENT, 9.0f) : Ui.roundedStroke(this, Ui.SURFACE, 9.0f, Ui.LINE));
            button.setTextColor(z ? Ui.ACCENT_INK : Ui.TEXT);
            i++;
        }
    }

    private void renderGrip() {
        this.gripBox.removeAllViews();
        this.gripStateView = null;
        ArrayList<Entry> arrayList = new ArrayList();
        for (Entry entry : this.entries) {
            if (entry.gripFamily) {
                arrayList.add(entry);
            }
        }
        this.gripBox.addView(Ui.sectionLabel(this, "Grip family"));
        if (arrayList.isEmpty()) {
            this.gripBox.addView(Ui.body(this, "No grip/SAR sensor is exposed to apps on this phone. That itself is the finding: grip features have nothing to listen to."));
            return;
        }
        for (final Entry entry2 : arrayList) {
            LinearLayout linearLayoutCard = Ui.card(this);
            int iDp = Ui.dp(this, 14.0f);
            linearLayoutCard.setPadding(iDp, Ui.dp(this, 12.0f), iDp, Ui.dp(this, 12.0f));
            if (entry2.mainGrip) {
                this.gripStateView = Ui.text(this, "GRIP: waiting for event…", 26.0f, Ui.ACCENT);
                this.gripStateView.setTypeface(Ui.typeface(this, 1));
                linearLayoutCard.addView(this.gripStateView);
            }
            TextView textViewText = Ui.text(this, (entry2.mainGrip ? "Main grip · " : "") + name(entry2.sensor) + badges(entry2), 16.0f, Ui.TEXT);
            textViewText.setTypeface(Ui.typeface(this, 1));
            linearLayoutCard.addView(textViewText, Ui.wrap(0, entry2.mainGrip ? 6 : 0, 0, 0, this));
            linearLayoutCard.addView(Ui.text(this, typeText(entry2.sensor) + " · " + nullToEmpty(entry2.sensor.getVendor()), 12.0f, Ui.DIM), Ui.wrap(0, 2, 0, 0, this));
            entry2.valueView = monoText(15.0f);
            linearLayoutCard.addView(entry2.valueView, Ui.wrap(0, 6, 0, 0, this));
            entry2.metaView = Ui.text(this, "", 12.0f, Ui.DIM);
            linearLayoutCard.addView(entry2.metaView, Ui.wrap(0, 2, 0, 0, this));
            linearLayoutCard.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LiveSensorsActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    LiveSensorsActivity.this.lambda$renderGrip$2(entry2, view);
                }
            });
            this.gripBox.addView(linearLayoutCard, Ui.wrap(0, 8, 0, 0, this));
        }
        this.gripBox.addView(Ui.body(this, "Grip and release the frame and watch which of these actually fire. Wake-up badges mark sensors that can wake the phone (grip-wake / display-off depend on them)."), Ui.wrap(0, 6, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderGrip$2(Entry entry, View view) {
        openDetail(entry);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderList() {
        String str;
        if (this.listBox == null) {
            return;
        }
        final int scrollY = this.scroll == null ? 0 : this.scroll.getScrollY();
        this.listBox.removeAllViews();
        this.renderedRows.clear();
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        int i = 0;
        for (final Entry entry : this.entries) {
            if (filterMatches(entry, jElapsedRealtime)) {
                if (!this.query.isEmpty()) {
                    if (!(name(entry.sensor) + StringUtils.SPACE + typeText(entry.sensor) + StringUtils.SPACE + nullToEmpty(entry.sensor.getVendor())).toLowerCase(Locale.US).contains(this.query)) {
                    }
                }
                i++;
                LinearLayout linearLayoutCard = Ui.card(this);
                int iDp = Ui.dp(this, 14.0f);
                linearLayoutCard.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
                TextView textViewText = Ui.text(this, name(entry.sensor) + badges(entry), 15.0f, Ui.TEXT);
                textViewText.setTypeface(Ui.typeface(this, 1));
                linearLayoutCard.addView(textViewText);
                linearLayoutCard.addView(Ui.text(this, typeText(entry.sensor) + " · " + nullToEmpty(entry.sensor.getVendor()), 12.0f, Ui.DIM), Ui.wrap(0, 2, 0, 0, this));
                TextView textViewMonoText = monoText(14.0f);
                linearLayoutCard.addView(textViewMonoText, Ui.wrap(0, 4, 0, 0, this));
                TextView textViewText2 = Ui.text(this, "", 12.0f, Ui.DIM);
                linearLayoutCard.addView(textViewText2, Ui.wrap(0, 2, 0, 0, this));
                linearLayoutCard.setTag(new TextView[]{textViewMonoText, textViewText2});
                this.renderedRows.add(entry);
                linearLayoutCard.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LiveSensorsActivity$$ExternalSyntheticLambda0
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        LiveSensorsActivity.this.lambda$renderList$3(entry, view);
                    }
                });
                this.listBox.addView(linearLayoutCard, Ui.wrap(0, 8, 0, 0, this));
            }
        }
        if (i == 0) {
            LinearLayout linearLayout = this.listBox;
            if (this.filter == 3) {
                str = "Nothing has fired in the last 10 seconds yet.";
            } else {
                str = "No sensor matches.";
            }
            linearLayout.addView(Ui.body(this, str));
        }
        if (this.scroll != null) {
            this.scroll.post(new Runnable() { // from class: app.control.launcher.LiveSensorsActivity$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    LiveSensorsActivity.this.lambda$renderList$4(scrollY);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderList$3(Entry entry, View view) {
        openDetail(entry);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderList$4(int i) {
        this.scroll.scrollTo(0, i);
    }

    private boolean filterMatches(Entry entry, long j) {
        boolean z = true;
        switch (this.filter) {
            case 1:
                return entry.gripFamily;
            case 2:
                return entry.sensor.isWakeUpSensor();
            case 3:
                synchronized (entry) {
                    if (entry.count <= 0 || j - entry.lastEventMs > 10000) {
                        z = false;
                    }
                    // M2: jadx's break here exited the switch, skipping the
                    // return below and leaving the method with no return road.
                }
                return z;
            default:
                return true;
        }
    }

    private String badges(Entry entry) {
        StringBuilder sb = new StringBuilder();
        if (entry.gripFamily) {
            sb.append("  [GRIP]");
        }
        if (entry.sensor.isWakeUpSensor()) {
            sb.append("  [WAKE-UP]");
        }
        return sb.toString();
    }

    private TextView monoText(float f) {
        TextView textViewText = Ui.text(this, "— no event yet —", f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        return textViewText;
    }

    private void openDetail(Entry entry) {
        this.detail = entry;
        this.detailBox.removeAllViews();
        this.detailBox.setVisibility(0);
        LinearLayout linearLayoutCard = Ui.card(this);
        int iDp = Ui.dp(this, 14.0f);
        linearLayoutCard.setPadding(iDp, Ui.dp(this, 12.0f), iDp, Ui.dp(this, 12.0f));
        Button buttonSmallButton = Ui.smallButton(this, "Close detail");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LiveSensorsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LiveSensorsActivity.this.lambda$openDetail$5(view);
            }
        });
        linearLayoutCard.addView(buttonSmallButton);
        TextView textViewText = Ui.text(this, name(entry.sensor) + badges(entry), 18.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(this, 1));
        linearLayoutCard.addView(textViewText, Ui.wrap(0, 6, 0, 0, this));
        this.detailValues = monoText(16.0f);
        linearLayoutCard.addView(this.detailValues, Ui.wrap(0, 6, 0, 0, this));
        this.sparkline = new Sparkline(this);
        linearLayoutCard.addView(this.sparkline, new LinearLayout.LayoutParams(-1, Ui.dp(this, 110.0f)));
        this.detailStats = Ui.text(this, "", 13.0f, Ui.DIM);
        this.detailStats.setTypeface(Typeface.MONOSPACE);
        this.detailStats.setTextIsSelectable(true);
        linearLayoutCard.addView(this.detailStats, Ui.wrap(0, 8, 0, 0, this));
        TextView textViewBody = Ui.body(this, metadataText(entry.sensor));
        textViewBody.setTextIsSelectable(true);
        linearLayoutCard.addView(textViewBody, Ui.wrap(0, 8, 0, 0, this));
        this.detailBox.addView(linearLayoutCard);
        this.scroll.post(new Runnable() { // from class: app.control.launcher.LiveSensorsActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                LiveSensorsActivity.this.lambda$openDetail$6();
            }
        });
        refreshUi();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openDetail$5(View view) {
        this.detail = null;
        this.detailBox.setVisibility(8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openDetail$6() {
        this.scroll.smoothScrollTo(0, this.detailBox.getTop());
    }

    private String metadataText(Sensor sensor) {
        StringBuilder sb = new StringBuilder();
        line(sb, "Type", typeText(sensor));
        line(sb, "Vendor", nullToEmpty(sensor.getVendor()));
        line(sb, "Version", String.valueOf(sensor.getVersion()));
        boolean zIsWakeUpSensor = sensor.isWakeUpSensor();
        String str = BooleanUtils.YES;
        line(sb, "Wake-up", zIsWakeUpSensor ? BooleanUtils.YES : BooleanUtils.NO);
        line(sb, "Reporting mode", reportingModeName(sensor.getReportingMode()));
        line(sb, "Maximum range", fmt(sensor.getMaximumRange()));
        line(sb, "Resolution", fmt(sensor.getResolution()));
        line(sb, "Power", fmt(sensor.getPower()) + " mA");
        line(sb, "Min delay", sensor.getMinDelay() + " µs");
        line(sb, "Max delay", sensor.getMaxDelay() + " µs");
        line(sb, "FIFO max / reserved", sensor.getFifoMaxEventCount() + " / " + sensor.getFifoReservedEventCount());
        if (!sensor.isDynamicSensor()) {
            str = BooleanUtils.NO;
        }
        line(sb, "Dynamic", str);
        return sb.toString();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        startListening();
        this.uiHandler = new Handler(getMainLooper());
        this.uiHandler.post(this.refreshTick);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        stopListening();
        if (this.uiHandler != null) {
            this.uiHandler.removeCallbacks(this.refreshTick);
            this.uiHandler = null;
        }
        super.onPause();
    }

    private void startListening() {
        boolean zRegisterListener;
        if (this.listening || this.manager == null) {
            return;
        }
        this.sensorThread = new HandlerThread("live-sensors");
        this.sensorThread.start();
        Handler handler = new Handler(this.sensorThread.getLooper());
        for (Entry entry : this.entries) {
            try {
                zRegisterListener = this.manager.registerListener(this, entry.sensor, 2, handler);
            } catch (Throwable th) {
                zRegisterListener = false;
            }
            entry.registerFailed = true ^ zRegisterListener;
        }
        this.listening = true;
    }

    private void stopListening() {
        if (this.listening) {
            this.listening = false;
            try {
                if (this.manager != null) {
                    this.manager.unregisterListener(this);
                }
            } catch (Throwable th) {
            }
            if (this.sensorThread != null) {
                this.sensorThread.quitSafely();
                this.sensorThread = null;
            }
        }
    }

    @Override // android.hardware.SensorEventListener
    public void onSensorChanged(SensorEvent sensorEvent) {
        Entry entry = this.bySensor.get(sensorEvent.sensor);
        if (entry == null) {
            return;
        }
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        synchronized (entry) {
            if (entry.values == null || entry.values.length != sensorEvent.values.length) {
                entry.values = new float[sensorEvent.values.length];
                entry.min = new float[sensorEvent.values.length];
                entry.max = new float[sensorEvent.values.length];
                for (int i = 0; i < sensorEvent.values.length; i++) {
                    entry.min[i] = Float.POSITIVE_INFINITY;
                    entry.max[i] = Float.NEGATIVE_INFINITY;
                }
            }
            System.arraycopy(sensorEvent.values, 0, entry.values, 0, sensorEvent.values.length);
            for (int i2 = 0; i2 < sensorEvent.values.length; i2++) {
                if (sensorEvent.values[i2] < entry.min[i2]) {
                    entry.min[i2] = sensorEvent.values[i2];
                }
                if (sensorEvent.values[i2] > entry.max[i2]) {
                    entry.max[i2] = sensorEvent.values[i2];
                }
            }
            entry.accuracy = sensorEvent.accuracy;
            if (entry.count == 0) {
                entry.firstEventMs = jElapsedRealtime;
            }
            entry.count++;
            entry.lastEventMs = jElapsedRealtime;
            entry.lastTimestampNs = sensorEvent.timestamp;
            int iMin = Math.min(3, sensorEvent.values.length);
            float[] fArr = new float[iMin];
            System.arraycopy(sensorEvent.values, 0, fArr, 0, iMin);
            entry.history.addLast(fArr);
            while (entry.history.size() > HISTORY_CAP) {
                entry.history.removeFirst();
            }
        }
    }

    @Override // android.hardware.SensorEventListener
    public void onAccuracyChanged(Sensor sensor, int i) {
        Entry entry = this.bySensor.get(sensor);
        if (entry != null) {
            synchronized (entry) {
                entry.accuracy = i;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshUi() {
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        int i = 0;
        int i2 = 0;
        int i3 = 0;
        for (Entry entry : this.entries) {
            if (entry.sensor.isWakeUpSensor()) {
                i2++;
            }
            if (entry.gripFamily) {
                i++;
            }
            synchronized (entry) {
                if (entry.count > 0 && jElapsedRealtime - entry.lastEventMs <= CamProxy.ANNOUNCE_INTERVAL_MS) {
                    i3++;
                }
            }
        }
        this.statusLine.setText(this.entries.size() + " sensors · " + i + " grip family · " + i2 + " wake-up · " + i3 + " firing now · listeners " + (this.listening ? "on (UI rate)" : "off"));
        for (Entry entry2 : this.entries) {
            if (entry2.gripFamily && entry2.valueView != null) {
                entry2.valueView.setText(valuesText(entry2));
                entry2.metaView.setText(metaText(entry2, jElapsedRealtime));
                if (entry2.mainGrip && this.gripStateView != null) {
                    this.gripStateView.setText(gripStateText(entry2, jElapsedRealtime));
                }
            }
        }
        refreshListRows(jElapsedRealtime);
        if (this.filter == 3 && this.detail == null && jElapsedRealtime - this.lastActiveRerenderMs > CamProxy.ANNOUNCE_INTERVAL_MS) {
            this.lastActiveRerenderMs = jElapsedRealtime;
            renderList();
        }
        if (this.detail != null && this.detailValues != null) {
            this.detailValues.setText(valuesText(this.detail));
            this.detailStats.setText(detailStatsText(this.detail, jElapsedRealtime));
            if (this.sparkline != null) {
                this.sparkline.setEntry(this.detail);
            }
        }
    }

    private void refreshListRows(long j) {
        int i = 0;
        for (int i2 = 0; i2 < this.listBox.getChildCount() && i < this.renderedRows.size(); i2++) {
            Object tag = this.listBox.getChildAt(i2).getTag();
            if (tag instanceof TextView[]) {
                TextView[] textViewArr = (TextView[]) tag;
                int i3 = i + 1;
                Entry entry = this.renderedRows.get(i);
                textViewArr[0].setText(valuesText(entry));
                textViewArr[1].setText(metaText(entry, j));
                i = i3;
            }
        }
    }

    private String gripStateText(Entry entry, long j) {
        String str;
        synchronized (entry) {
            if (entry.values != null && entry.values.length != 0) {
                Boolean boolClassify = GripSensorRing.classify(entry.sensor, entry.values[0]);
                if (boolClassify == null) {
                    str = "between thresholds";
                } else {
                    str = boolClassify.booleanValue() ? "GRIPPED" : "RELEASED";
                }
                return "GRIP: " + str + "  (raw " + fmt(entry.values[0]) + ", " + ageText(j - entry.lastEventMs) + " ago)";
            }
            return "GRIP: no event yet";
        }
    }

    private String valuesText(Entry entry) {
        synchronized (entry) {
            if (entry.registerFailed) {
                return "— registration refused —";
            }
            if (entry.values == null) {
                return "— no event yet —";
            }
            String[] strArrAxisLabels = axisLabels(entry.sensor.getType(), entry.values.length);
            String strUnitFor = unitFor(entry.sensor.getType());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < entry.values.length; i++) {
                if (i > 0) {
                    sb.append("   ");
                }
                sb.append(strArrAxisLabels[i]).append('=').append(fmt(entry.values[i]));
                if (!strUnitFor.isEmpty()) {
                    sb.append(' ').append(strUnitFor);
                }
            }
            return sb.toString();
        }
    }

    private String metaText(Entry entry, long j) {
        String str;
        synchronized (entry) {
            if (entry.count == 0) {
                if (entry.registerFailed) {
                    str = "listener registration refused";
                } else {
                    str = "waiting for first event";
                }
                return str;
            }
            return entry.count + " events · " + rateText(entry, j) + " · last " + ageText(j - entry.lastEventMs) + " ago · accuracy " + accuracyName(entry.accuracy);
        }
    }

    private String detailStatsText(Entry entry, long j) {
        String string;
        synchronized (entry) {
            StringBuilder sb = new StringBuilder();
            line(sb, "Events", String.valueOf(entry.count));
            line(sb, "Rate (session avg)", rateText(entry, j));
            line(sb, "Last event", entry.count == 0 ? "never" : ageText(j - entry.lastEventMs) + " ago");
            line(sb, "Accuracy", accuracyName(entry.accuracy));
            if (entry.values != null) {
                String[] strArrAxisLabels = axisLabels(entry.sensor.getType(), entry.values.length);
                String strUnitFor = unitFor(entry.sensor.getType());
                for (int i = 0; i < entry.values.length; i++) {
                    line(sb, strArrAxisLabels[i] + " min / max", fmt(entry.min[i]) + " / " + fmt(entry.max[i]) + (strUnitFor.isEmpty() ? "" : StringUtils.SPACE + strUnitFor));
                }
            }
            string = sb.toString();
        }
        return string;
    }

    private static String rateText(Entry entry, long j) {
        if (entry.count < 2) {
            return "— Hz";
        }
        return String.format(Locale.US, "%.1f Hz", Double.valueOf(entry.count / Math.max(0.001d, (j - entry.firstEventMs) / 1000.0d)));
    }

    private static String ageText(long j) {
        if (j < 1000) {
            return j + " ms";
        }
        if (j < 60000) {
            return String.format(Locale.US, "%.1f s", Double.valueOf(j / 1000.0d));
        }
        return (j / 60000) + " min";
    }

    private static String accuracyName(int i) {
        switch (i) {
            case -1:
                return "no contact";
            case 0:
                return "unreliable";
            case 1:
                return "low";
            case 2:
                return "medium";
            case 3:
                return "high";
            default:
                return String.valueOf(i);
        }
    }

    private static String[] axisLabels(int i, int i2) {
        String[] strArr;
        String[] strArr2 = {"x", "y", CompressorStreamFactory.Z, "w", "v4", "v5"};
        switch (i) {
            case 5:
                strArr = new String[]{"light"};
                break;
            case 6:
                strArr = new String[]{"pressure"};
                break;
            case 7:
            case 13:
                strArr = new String[]{"temp"};
                break;
            case 8:
                strArr = new String[]{"distance"};
                break;
            case 12:
                strArr = new String[]{"humidity"};
                break;
            case 17:
                strArr = new String[]{"motion"};
                break;
            case 18:
                strArr = new String[]{"step"};
                break;
            case 19:
                strArr = new String[]{"steps"};
                break;
            case 21:
                strArr = new String[]{"heart"};
                break;
            case 36:
                strArr = new String[]{"angle"};
                break;
            default:
                strArr = null;
                break;
        }
        String[] strArr3 = new String[i2];
        for (int i3 = 0; i3 < i2; i3++) {
            if (strArr != null && i3 < strArr.length) {
                strArr3[i3] = strArr[i3];
            } else if (i3 < 6) {
                strArr3[i3] = strArr2[i3];
            } else {
                strArr3[i3] = "v" + i3;
            }
        }
        return strArr3;
    }

    private static String unitFor(int i) {
        switch (i) {
            case 1:
            case 9:
            case 10:
            case 35:
            case EACTags.CARD_EFFECTIVE_DATE /* 38 */:
                return "m/s²";
            case 2:
            case 14:
                return "µT";
            case 3:
            case 36:
                return "°";
            case 4:
            case 16:
            case EACTags.INTERCHANGE_CONTROL /* 39 */:
                return "rad/s";
            case 5:
                return "lux";
            case 6:
                return "hPa";
            case 7:
            case 13:
                return "°C";
            case 8:
                return "cm";
            case 12:
                return "%";
            case 21:
                return "bpm";
            default:
                return "";
        }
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

    private static String name(Sensor sensor) {
        String strTrim = nullToEmpty(sensor.getName()).trim();
        return strTrim.isEmpty() ? nullToEmpty(sensor.getStringType()) : strTrim;
    }

    private static String typeText(Sensor sensor) {
        String strNullToEmpty = nullToEmpty(sensor.getStringType());
        if (strNullToEmpty.isEmpty()) {
            return "type " + sensor.getType();
        }
        return strNullToEmpty + " (" + sensor.getType() + ")";
    }

    private static String fmt(float f) {
        if (Float.isNaN(f) || Float.isInfinite(f)) {
            return String.valueOf(f);
        }
        double d = f;
        if (d == Math.rint(d) && Math.abs(f) < 1000000.0f) {
            return String.valueOf((long) f);
        }
        return String.format(Locale.US, "%.3f", Float.valueOf(f));
    }

    private static void line(StringBuilder sb, String str, String str2) {
        if (str2 == null || str2.trim().isEmpty()) {
            return;
        }
        if (sb.length() > 0) {
            sb.append('\n');
        }
        sb.append(str).append(": ").append(str2.trim());
    }

    private static String nullToEmpty(String str) {
        return str == null ? "" : str;
    }

    private static final class Sparkline extends View {
        private Entry entry;
        private final Paint paint;

        Sparkline(Context context) {
            super(context);
            this.paint = new Paint(1);
            this.paint.setStyle(Paint.Style.STROKE);
            this.paint.setStrokeWidth(Ui.dp(context, 2.0f));
        }

        void setEntry(Entry entry) {
            this.entry = entry;
            invalidate();
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            ArrayList arrayList;
            float[] fArr;
            float[] fArr2;
            int i;
            super.onDraw(canvas);
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            this.paint.setColor(Ui.LINE);
            float f = 1.0f;
            this.paint.setStrokeWidth(1.0f);
            float f2 = height / 2.0f;
            canvas.drawLine(SkyCycle.ICE_SOLID_C, f2, width, f2, this.paint);
            if (this.entry == null) {
                return;
            }
            synchronized (this.entry) {
                arrayList = new ArrayList(this.entry.history);
                fArr = this.entry.min == null ? null : (float[]) this.entry.min.clone();
                fArr2 = this.entry.max != null ? (float[]) this.entry.max.clone() : null;
            }
            if (arrayList.size() < 2 || fArr == null) {
                return;
            }
            int i2 = 0;
            int iMin = Math.min(3, ((float[]) arrayList.get(0)).length);
            int[] iArr = {Ui.ACCENT, Ui.SIGNAL, Ui.DIM};
            this.paint.setStrokeWidth(Ui.dp(getContext(), 2.0f));
            int i3 = 0;
            while (i3 < iMin) {
                float f3 = fArr[i3];
                float f4 = fArr2[i3];
                if (f4 <= f3) {
                    f4 = f3 + f;
                }
                this.paint.setColor(iArr[i3 % 3]);
                Path path = new Path();
                int i4 = i2;
                while (i4 < arrayList.size()) {
                    float[] fArr3 = (float[]) arrayList.get(i4);
                    if (i3 >= fArr3.length) {
                        i = width;
                    } else {
                        float size = (width * i4) / (arrayList.size() - 1);
                        i = width;
                        float f5 = (height - 4) - (((fArr3[i3] - f3) / (f4 - f3)) * (height - 8));
                        if (i4 == 0) {
                            path.moveTo(size, f5);
                        } else {
                            path.lineTo(size, f5);
                        }
                    }
                    i4++;
                    width = i;
                }
                canvas.drawPath(path, this.paint);
                i3++;
                width = width;
                i2 = 0;
                f = 1.0f;
            }
        }
    }
}
