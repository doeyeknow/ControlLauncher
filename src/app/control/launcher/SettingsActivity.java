/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public class SettingsActivity extends ThemedActivity {
    private static final int REQ_SMS = 7002;
    private static final int REQ_VPN = 7001;
    private TextView adminSummary;
    private TextView autoUpdateFreqSummary;
    private TextView autoUpdateSummary;
    private BackgroundView backgroundView;
    private TextView bridgeRestartSummary;
    private FrameLayout cardHost;
    private boolean cardShownOnce;
    private LinearLayout cardSlot;
    private TextView chatSummary;
    private Switch clockSwitch;
    private ConnectionsPanel connPanel;
    private TextView connectionsSummary;
    private TextView deepSummary;
    private View developerHeader;
    private TextView dictSummary;
    private FilterPanel filterPanel;
    private TextView filterSummary;
    private Switch filterSwitch;
    private GripSensorRing.Controller gripDiagnostic;
    private TextView gripDisplaySummary;
    private Switch gripDisplaySwitch;
    private TextView gripRingSummary;
    private Switch gripRingSwitch;
    private TextView headerLine;
    private TextView helperSummary;
    private View homeHeader;
    private TextView homeMenuSummary;
    private TextView homeSummary;
    private TextView infoPanel;
    private boolean infoShown;
    private Switch jsSwitch;
    private View lastHeader;
    private TextView lastRowSummary;
    private LinearLayout lastRowTexts;
    private ScrollView listScroll;
    private LinearLayout listWrap;
    private Switch messagesArchiveSwitch;
    private Switch messagesAutoCopyOtpSwitch;
    private TextView messagesCleanupSummary;
    private Switch messagesEmailListsSwitch;
    private Switch messagesOtpSwitch;
    private Switch messagesSpamSwitch;
    private Switch messagesUnsubSmsSwitch;
    private TextView mutedSummary;
    private TextView notifAccessSummary;
    private View openHeader;
    private SensorEventListener orientationDiagnostic;
    private long orientationDiagnosticAtMs;
    private TextView orientationDisplaySummary;
    private Switch orientationDisplaySwitch;
    private TextView overlayDiag;
    private TextView overlayPermissionSummary;
    private TextView overlaySummary;
    private Switch overlaySwitch;
    private TextView pairingSummary;
    private ImageView profileAvatar;
    private View profileCard;
    private TextView profileDetails;
    private TextView profileInitials;
    private TextView profileName;
    private TextView profileSummary;
    private Switch quietSwitch;
    private TextView recentsActionSummary;
    private TextView recentsSummary;
    private TextView recentsTakeoverSummary;
    private Switch recentsTakeoverSwitch;
    private TextView residentSummary;
    private Switch residentSwitch;
    private String restoreCategoryTitle;
    private TextView ringOverAppsPermissionSummary;
    private TextView ringOverAppsSummary;
    private Switch ringOverAppsSwitch;
    private SettingsRingView ringView;
    private LinearLayout ringWrap;
    private TextView saverAutoSummary;
    private Switch saverAutoSwitch;
    private TextView saverSummary;
    private Switch saverSwitch;
    private EditText searchField;
    private View shareHeader;
    private ShareAppPanel sharePanel;
    private TextView shizukuSummary;
    private TextView smsSummary;
    private Switch smsSwitch;
    private LinearLayout store;
    private SettingsStripView stripView;
    private LinearLayout subControls;
    private TextView suspendSummary;
    private boolean syncingSwitches;
    private TextView themeSummary;
    private View themesHeader;
    private ThemesPanel themesPanel;
    private TextView tiltRingSummary;
    private Switch tiltRingSwitch;
    private TextView updateSummary;
    private WhaleUpdateView updateWhale;
    private TextView view3dSummary;
    private Switch view3dSwitch;
    private TextView walkieSummary;
    private TextView watchdogSummary;
    private final List<HubRow> hubRows = new ArrayList();
    private final List<View> groupHeaders = new ArrayList();
    private final Map<View, View> headerCards = new HashMap();
    private final Map<View, List<TextView>> headerSummaries = new HashMap();
    private final Map<View, String> headerInfo = new HashMap();
    private String currentQuery = "";
    private final Map<View, String> headerTitles = new HashMap();
    private final Map<View, Integer> headerGlyphs = new HashMap();
    private final Set<Integer> usedSectionGlyphs = new HashSet();
    private final Map<View, Set<Integer>> usedRowGlyphs = new HashMap();
    private final Map<View, List<Runnable>> headerNavActions = new HashMap();
    private final Set<View> headerHasSwitch = new HashSet();
    private boolean view3d = true;
    private final Map<View, LinearLayout> listContainers = new HashMap();
    private int lastSelectedIndex = -1;
    private int orientationDiagnosticFace = 0;

    public static void openFloating(Context context) {
        SettingsRing.openRing(context);
    }

    private static class HubRow {
        View header;
        View row;
        String search;

        private HubRow() {
        }
    }

    public static boolean isSettingsIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !SettingsActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (bundle != null) {
            this.restoreCategoryTitle = bundle.getString("openCategory");
            String string = bundle.getString("searchQuery");
            if (string != null) {
                this.currentQuery = string;
            }
        }
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Ui.BG);
        try {
            this.backgroundView = new BackgroundView(this);
            frameLayout.addView(this.backgroundView, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable th) {
            this.backgroundView = null;
        }
        final LinearLayout linearLayoutColumn = Ui.column(this);
        frameLayout.addView(linearLayoutColumn, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
        EditText editText = new EditText(this);
        this.searchField = editText;
        editText.setHint("Search settings");
        editText.setSingleLine(true);
        editText.setTextColor(Ui.TEXT);
        try {
            this.view3d = Prefs.settingsView3d(this);
        } catch (Throwable th2) {
            this.view3d = true;
        }
        editText.setHintTextColor(Ui.DIM);
        editText.setTextSize(16.0f);
        editText.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 999.0f, Ui.LINE));
        int iDp = Ui.dp(this, 12.0f);
        editText.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(iDp, Ui.dp(this, 4.0f), iDp, Ui.dp(this, 12.0f));
        editText.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.SettingsActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                SettingsActivity.this.applyFilter(charSequence == null ? "" : charSequence.toString());
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        if (!this.currentQuery.isEmpty()) {
            editText.setText(this.currentQuery);
        }
        int iDp2 = Ui.dp(this, 16.0f);
        this.store = Ui.column(this);
        this.store.setVisibility(8);
        LinearLayout linearLayout = this.store;
        this.subControls = Ui.row(this);
        this.subControls.setGravity(8388613);
        Button button = Ui.button(this, "Info", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.lambda$onCreate$0(view);
            }
        });
        this.subControls.addView(button);
        this.infoPanel = Ui.body(this, "");
        this.infoPanel.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 16.0f, Ui.LINE));
        this.infoPanel.setPadding(iDp2, Ui.dp(this, 12.0f), iDp2, Ui.dp(this, 12.0f));
        this.infoPanel.setVisibility(8);
        LinearLayout linearLayoutRow = Ui.row(this);
        this.profileCard = linearLayoutRow;
        linearLayoutRow.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 16.0f, Ui.LINE));
        linearLayoutRow.setPadding(iDp2, iDp2, iDp2, iDp2);
        FrameLayout frameLayout2 = new FrameLayout(this);
        frameLayout2.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
        this.profileAvatar = new ImageView(this);
        this.profileAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frameLayout2.addView(this.profileAvatar, new FrameLayout.LayoutParams(-1, -1));
        this.profileInitials = Ui.text(this, "?", 17.0f, Ui.ACCENT);
        this.profileInitials.setGravity(17);
        frameLayout2.addView(this.profileInitials, new FrameLayout.LayoutParams(-1, -1));
        linearLayoutRow.addView(frameLayout2, new LinearLayout.LayoutParams(Ui.dp(this, 44.0f), Ui.dp(this, 44.0f)));
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        final TextView textViewText = Ui.text(this, Profile.displayName(this), 19.0f, Ui.TEXT);
        this.profileName = textViewText;
        linearLayoutColumn2.addView(textViewText);
        this.profileDetails = Ui.text(this, "", 13.0f, Ui.DIM);
        linearLayoutColumn2.addView(this.profileDetails);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams2.setMargins(Ui.dp(this, 12.0f), 0, Ui.dp(this, 8.0f), 0);
        linearLayoutRow.addView(linearLayoutColumn2, layoutParams2);
        linearLayoutRow.addView(Ui.text(this, "›", 22.0f, Ui.DIM));
        this.headerLine = Ui.text(this, "…", 13.0f, Ui.DIM);
        this.headerLine.setTypeface(Typeface.MONOSPACE);
        this.headerLine.setVisibility(8);
        linearLayoutRow.addView(this.headerLine, Ui.wrap(0, 4, 0, 0, this));
        linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda27
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(linearLayoutRow, Ui.wrap(16, 4, 16, 0, this));
        linearLayoutColumn.addView(this.subControls, Ui.wrap(16, 6, 16, 4, this));
        linearLayoutColumn.addView(this.infoPanel, Ui.wrap(16, 0, 16, 6, this));
        this.cardHost = new FrameLayout(this);
        try {
            View view = new View(this);
            view.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 16.0f, Ui.LINE));
            view.setAlpha(0.45f);
            view.setRotation(2.0f);
            FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(-1, -1);
            layoutParams3.setMargins(Ui.dp(this, 10.0f), Ui.dp(this, 2.0f), Ui.dp(this, 10.0f), Ui.dp(this, 18.0f));
            this.cardHost.addView(view, layoutParams3);
            View view2 = new View(this);
            view2.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 16.0f, Ui.LINE));
            view2.setAlpha(0.7f);
            view2.setRotation(-2.0f);
            FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(-1, -1);
            layoutParams4.setMargins(Ui.dp(this, 6.0f), Ui.dp(this, 7.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f));
            this.cardHost.addView(view2, layoutParams4);
        } catch (Throwable th3) {
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        this.cardSlot = Ui.column(this);
        this.cardSlot.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f), Ui.dp(this, 6.0f));
        scrollView.addView(this.cardSlot);
        this.cardHost.addView(scrollView, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, -1, 1.0f);
        layoutParams5.setMargins(Ui.dp(this, 16.0f), 0, Ui.dp(this, 2.0f), Ui.dp(this, 10.0f));
        linearLayoutRow2.addView(this.cardHost, layoutParams5);
        linearLayoutColumn.addView(linearLayoutRow2, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayoutColumn.addView(this.store);
        new Thread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda37
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$3(textViewText);
            }
        }, "settings-header").start();
        this.ringWrap = Ui.column(this);
        this.ringView = new SettingsRingView(this);
        this.ringView.setListener(new SettingsRingView.Listener() { // from class: app.control.launcher.SettingsActivity.2
            @Override // app.control.launcher.SettingsRingView.Listener
            public void onSelect(SettingsRingView.Item item, int i) {
                SettingsActivity.this.showCategory(item.header, i);
                if (SettingsActivity.this.stripView != null) {
                    SettingsActivity.this.stripView.setSelected(i);
                }
            }

            @Override // app.control.launcher.SettingsRingView.Listener
            public void onOpen(SettingsRingView.Item item, int i) {
                SettingsActivity.this.openRingItem(item);
            }
        });
        this.ringWrap.addView(this.ringView, new LinearLayout.LayoutParams(-1, -1));
        linearLayoutRow2.addView(this.ringWrap, new LinearLayout.LayoutParams(Ui.dp(this, 118.0f), -1));
        this.listScroll = new ScrollView(this);
        this.listWrap = Ui.column(this);
        this.listWrap.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 6.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f));
        this.listScroll.addView(this.listWrap);
        linearLayoutColumn.addView(this.listScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.stripView = new SettingsStripView(this);
        this.stripView.setListener(new SettingsStripView.Listener() { // from class: app.control.launcher.SettingsActivity.3
            @Override // app.control.launcher.SettingsStripView.Listener
            public void onSelect(int i) {
                if (SettingsActivity.this.ringView != null) {
                    SettingsActivity.this.ringView.animateTo(i, true);
                }
            }

            @Override // app.control.launcher.SettingsStripView.Listener
            public void onOpen(int i) {
                if (SettingsActivity.this.ringView != null) {
                    SettingsActivity.this.ringView.animateTo(i, true);
                }
            }
        });
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams6.setMargins(Ui.dp(this, 12.0f), 0, Ui.dp(this, 12.0f), Ui.dp(this, 2.0f));
        linearLayoutColumn.addView(this.stripView, layoutParams6);
        linearLayoutColumn.addView(editText, layoutParams);
        frameLayout.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda48
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view3, WindowInsets windowInsets) {
                return SettingsActivity.lambda$onCreate$4(linearLayoutColumn, view3, windowInsets);
            }
        });
        frameLayout.requestApplyInsets();
        try {
            this.ringWrap.setVisibility(this.view3d ? 0 : 8);
            this.cardHost.setVisibility(this.view3d ? 0 : 8);
            linearLayoutRow2.setVisibility(this.view3d ? 0 : 8);
            this.listScroll.setVisibility(this.view3d ? 8 : 0);
        } catch (Throwable th4) {
        }
        View viewAddGroup = addGroup(linearLayout, "Home screen", 0);
        LinearLayout linearLayoutGroupCard = groupCard(linearLayout);
        navRow(linearLayoutGroupCard, viewAddGroup, 3, "Choose favorites", "favorites home apps star", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda59
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$5();
            }
        });
        this.clockSwitch = switchRow(linearLayoutGroupCard, viewAddGroup, 12, "Show clock and date", "clock date home", Prefs.showClock(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda70
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$6((Boolean) obj);
            }
        });
        this.gripRingSwitch = switchRow(linearLayoutGroupCard, viewAddGroup, 0, "Grip to open ring", "grip sensor samsung frame squeeze hold ring menu gesture", GripSensorRing.enabled(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda81
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$7((Boolean) obj);
            }
        });
        this.gripRingSummary = lastSummary(linearLayoutGroupCard);
        this.gripRingSummary.setSingleLine(false);
        this.gripRingSummary.setMaxLines(8);
        this.gripRingSwitch.setEnabled(GripSensorRing.findSensor(this) != null);
        this.gripDisplaySwitch = switchRow(linearLayoutGroupCard, viewAddGroup, 0, "Grip controls display", "grip sensor display screen on off sleep wake hold release experiment", GripDisplayService.enabled(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda92
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$8((Boolean) obj);
            }
        });
        this.gripDisplaySummary = lastSummary(linearLayoutGroupCard);
        this.gripDisplaySummary.setSingleLine(false);
        this.gripDisplaySummary.setMaxLines(9);
        this.gripDisplaySwitch.setEnabled(GripSensorRing.findDisplaySensor(this) != null);
        this.orientationDisplaySwitch = switchRow(linearLayoutGroupCard, viewAddGroup, 0, "Orientation controls screen & processes", "orientation face down face up flip gravity sensor screen off suspend processes power", OrientationDisplayService.enabled(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda97
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$9((Boolean) obj);
            }
        });
        this.orientationDisplaySummary = lastSummary(linearLayoutGroupCard);
        this.orientationDisplaySummary.setSingleLine(false);
        this.orientationDisplaySummary.setMaxLines(11);
        this.orientationDisplaySwitch.setEnabled(OrientationDisplayService.findSensor(this) != null);
        this.tiltRingSwitch = switchRow(linearLayoutGroupCard, viewAddGroup, 0, "Tilt to rotate ring", "tilt accelerometer gravity pitch up down rotate spin ring menu gesture gyro", TiltRing.enabled(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda98
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$10((Boolean) obj);
            }
        });
        this.tiltRingSummary = lastSummary(linearLayoutGroupCard);
        this.tiltRingSummary.setSingleLine(false);
        this.tiltRingSummary.setMaxLines(3);
        Switch r1 = this.tiltRingSwitch;
        r1.setEnabled(TiltRing.findSensor(this) != null);
        r1.setVisibility(8);
        this.tiltRingSummary.setVisibility(8);
        RingScaleSettings.addRow(this, linearLayoutGroupCard);
        this.ringOverAppsSwitch = switchRow(linearLayoutGroupCard, viewAddGroup, 0, "Ring over all apps", "ring over all apps overlay grip other apps display permission system wide", OverlayRingService.ringOverAppsOn(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda17
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$11((Boolean) obj);
            }
        });
        this.ringOverAppsSummary = lastSummary(linearLayoutGroupCard);
        this.ringOverAppsSummary.setSingleLine(false);
        this.ringOverAppsSummary.setMaxLines(3);
        this.ringOverAppsPermissionSummary = navRow(linearLayoutGroupCard, viewAddGroup, 6, "Display over other apps", "display over other apps overlay permission ring grip", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$12();
            }
        });
        this.view3dSwitch = switchRow(linearLayoutGroupCard, viewAddGroup, 6, "3D half-ring menu", "3d 2d menu view half ring side basic flat list settings", this.view3d, new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda19
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$13((Boolean) obj);
            }
        });
        this.view3dSummary = lastSummary(linearLayoutGroupCard);
        registerInfo(viewAddGroup, "Grip to open ring is off by default; turn it on here to use Samsung's capacitive grip sensor when Android exposes one on this phone. Grip the frame to open the ring menu, spin to an item while holding, and release the frame to select it — releasing on the Home item just closes the menu. It never opens over the lockscreen, Control's app lock, extreme power saver, or a live call. The row names the exact sensor found, or says plainly when this device exposes none; its full values array updates here while you grip and release the frame. Ring over all apps extends the grip ring beyond Control, but only while Grip to open ring above is on: with Android's “Display over other apps” permission granted, a small foreground service listens only to the grip sensor — an on-change sensor, so it costs little battery and holds no wake lock — and gripping the frame opens the ring over whatever app is in front. It shows a persistent notification while it runs, as Android requires. Nothing it hears leaves the phone. Without the permission it stays inert and the row says so; turning it off stops the outside-Control listener entirely (grip inside Control still works). Tilt to rotate ring is off by default; turn it on here and, while the ring menu is open, pitch the phone up or down — top tipping away moves to the next item, top tipping toward you moves to the previous one. Tilt up/down rotates the ring and tilt left/right changes the wheel perspective; tilt never selects. It calibrates to how you are holding the phone when the ring opens, pitch maps across the calibrated tilt range to at most one full turn, and returning to your starting angle returns to the starting item. Touching the ring pauses tilt until your finger lifts. With grip: grip to open, pitch up/down to spin, release the grip to select. Grip controls display is an experiment and is off by default. While it is on, a foreground service listens to the grip sensor even with the display off and shows a persistent notification. Holding the frame lights the display to the lock screen — fingerprint or PIN still unlocks it. Releasing for about 2.5 seconds starts display off in kiosk (lock task) mode and pauses Control's walkie/chat/call listening; Android does not let an app put every other process to sleep, so Android Doze handles the rest. Regripping cancels, touching Control resets the grace, calls are never cut off, and the power button/fingerprint still work normally without the grip timer fighting you. If this phone's grip sensor is a wake-up sensor, no continuous wake lock is held; if it is not, Control holds a partial wake lock while the display is off so the next grip can be heard, which uses battery. The row below the switch names which case this phone is in. Orientation controls screen & processes is off by default. The device orientation sensor is cheaper but only reports screen rotation, not face up/down, so the lowest-power gravity sensor that can tell them apart drives this; the row names it, its reported power draw, and whether it is a wake-up sensor, with a live orientation readout so you can verify before trusting it. Face down for about 3 seconds starts display off in kiosk and suspends background apps through device owner; face up wakes and resumes. Charging wins (face down on the charger does nothing; plugging in wakes), calls are never cut, and power button, fingerprint, and grip wake win over the orientation timer — last explicit event stands, and re-arming needs a fresh flip. 3D rotating menu switches Settings between the rotating platform and a flat 2D list. Both show every switch inline in the card.");
        this.themesHeader = addGroup(linearLayout, "Themes", 8);
        LinearLayout linearLayoutGroupCard2 = groupCard(linearLayout);
        this.themeSummary = Ui.text(this, "", 12.0f, Ui.DIM);
        registerSummary(this.themesHeader, this.themeSummary);
        try {
            this.themesPanel = new ThemesPanel(this, new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsActivity.this.lambda$onCreate$14();
                }
            });
            linearLayoutGroupCard2.addView(this.themesPanel);
            registerRow(this.themesPanel, this.themesHeader, "themes light dark background wallpaper photo color gradient dim font density navbar appearance");
        } catch (Throwable th5) {
            View viewBody = Ui.body(this, "Themes couldn't load on this card. Close Settings and try again.");
            linearLayoutGroupCard2.addView(viewBody, Ui.wrap(0, 8, 0, 8, this));
            registerRow(viewBody, this.themesHeader, "themes light dark background wallpaper photo color gradient dim font density navbar appearance");
        }
        View viewAddGroup2 = addGroup(linearLayout, "Setup", 6);
        LinearLayout linearLayoutGroupCard3 = groupCard(linearLayout);
        navRow(linearLayoutGroupCard3, viewAddGroup2, 6, "Run setup again", "setup first run adb pairing device owner enable everything permissions name import theme walkthrough", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda21
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$15();
            }
        });
        navRow(linearLayoutGroupCard3, viewAddGroup2, 10, "Provisioning profiles", "provisioning profiles qr device owner factory reset six taps install another phone revoke expiry policies devices web installer adb", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$16();
            }
        });
        navRow(linearLayoutGroupCard3, viewAddGroup2, 10, "Set up another device (USB-C cable)", "usb c cable adb host setup another device install otg debugging", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$17();
            }
        });
        navRow(linearLayoutGroupCard3, viewAddGroup2, 10, "Permissions", "permissions every permission granted denied system signature write settings change network state special access", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$18();
            }
        });
        View viewAddGroup3 = addGroup(linearLayout, "Connections", 7);
        LinearLayout linearLayoutGroupCard4 = groupCard(linearLayout);
        try {
            this.connPanel = new ConnectionsPanel(this);
            linearLayoutGroupCard4.addView(this.connPanel);
            registerRow(this.connPanel, viewAddGroup3, "Connections wifi bluetooth cellular airplane nfc location vpn network radios mesh bridge");
            this.connectionsSummary = Ui.text(this, "", 12.0f, Ui.DIM);
            registerSummary(viewAddGroup3, this.connectionsSummary);
        } catch (Throwable th6) {
            this.connectionsSummary = navRow(linearLayoutGroupCard4, viewAddGroup3, 7, "Connections", "wifi bluetooth cellular airplane nfc location vpn network radios", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda25
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsActivity.this.lambda$onCreate$19();
                }
            });
        }
        navRow(linearLayoutGroupCard4, viewAddGroup3, 7, "Share Psiphon hotspot", "psiphon hotspot share wifi proxy vpn tether siphon", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda26
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$20();
            }
        });
        View viewAddGroup4 = addGroup(linearLayout, "Notifications", 9);
        LinearLayout linearLayoutGroupCard5 = groupCard(linearLayout);
        this.notifAccessSummary = navRow(linearLayoutGroupCard5, viewAddGroup4, 9, "Notification access", "notification listener access shade held", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda28
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$21();
            }
        });
        this.mutedSummary = navRow(linearLayoutGroupCard5, viewAddGroup4, 9, "Muted apps", "muted apps notifications quiet per-app", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda29
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$22();
            }
        });
        this.quietSwitch = switchRow(linearLayoutGroupCard5, viewAddGroup4, 9, "Quiet all", "quiet all hold mute everything notifications", Prefs.get(this).getBoolean(Prefs.KEY_QUIET_ALL, false), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda30
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$23((Boolean) obj);
            }
        });
        navRow(linearLayoutGroupCard5, viewAddGroup4, 9, "Held notifications", "held notifications list shade", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda31
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$24();
            }
        });
        View viewAddGroup5 = addGroup(linearLayout, "Ad filter", 10);
        LinearLayout linearLayoutGroupCard6 = groupCard(linearLayout);
        this.filterSwitch = switchRow(linearLayoutGroupCard6, viewAddGroup5, 10, "Ad filter", "ad filter ads tracker vpn dns block", Prefs.get(this).getBoolean(Prefs.KEY_FILTER_ON, false), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda32
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$25((Boolean) obj);
            }
        });
        this.filterSummary = lastSummary(linearLayoutGroupCard6);
        try {
            this.filterPanel = new FilterPanel(this, new SettingsActivity$$ExternalSyntheticLambda4(this));
            linearLayoutGroupCard6.addView(this.filterPanel);
            registerRow(this.filterPanel, viewAddGroup5, "Filter settings resolver upstream bypass private dns blocklist");
        } catch (Throwable th7) {
            navRow(linearLayoutGroupCard6, viewAddGroup5, 10, "Filter settings", "filter resolver upstream bypass private dns blocklist", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda33
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsActivity.this.lambda$onCreate$26();
                }
            });
        }
        this.walkieSummary = navRow(groupCard(linearLayout), addGroup(linearLayout, "Walkie-talkie", 2), 2, "Walkie-talkie", "walkie radio channel tuner talk", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda34
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$27();
            }
        });
        this.chatSummary = navRow(groupCard(linearLayout), addGroup(linearLayout, "Chat & identity", 23), 4, "Chat", "chat relay messages identity key dm", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda35
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$28();
            }
        });
        View viewAddGroup6 = addGroup(linearLayout, "Messages", 18);
        LinearLayout linearLayoutGroupCard7 = groupCard(linearLayout);
        this.messagesArchiveSwitch = switchRow(linearLayoutGroupCard7, viewAddGroup6, 4, "Archive after 5s in view", "messages cleanup archive seen starred conversations", Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, false), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda36
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$29((Boolean) obj);
            }
        });
        this.messagesCleanupSummary = lastSummary(linearLayoutGroupCard7);
        this.messagesSpamSwitch = switchRow(linearLayoutGroupCard7, viewAddGroup6, 4, "Auto-delete spam-looking messages", "messages cleanup delete spam junk", Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_SPAM, false), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda38
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$30((Boolean) obj);
            }
        });
        this.messagesOtpSwitch = switchRow(linearLayoutGroupCard7, viewAddGroup6, 4, "Auto-delete one-time codes", "messages cleanup delete otp verification codes", Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_OTP, false), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda39
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$31((Boolean) obj);
            }
        });
        this.messagesAutoCopyOtpSwitch = switchRow(linearLayoutGroupCard7, viewAddGroup6, 4, "Auto-copy one-time codes", "messages one-time codes otp clipboard paste first focused textbox", Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_COPY_OTP, true), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda40
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$32((Boolean) obj);
            }
        });
        this.messagesUnsubSmsSwitch = switchRow(linearLayoutGroupCard7, viewAddGroup6, 4, "Auto-unsubscribe SMS (send STOP)", "messages cleanup unsubscribe sms stop subscriptions", Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_UNSUB_SMS, false), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda41
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$33((Boolean) obj);
            }
        });
        this.messagesEmailListsSwitch = switchRow(linearLayoutGroupCard7, viewAddGroup6, 4, "Flag email mailing lists", "messages cleanup email mailing lists unsubscribe newsletters", Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_FLAG_EMAIL_LISTS, false), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda42
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$34((Boolean) obj);
            }
        });
        registerInfo(viewAddGroup6, Ui.body(this, "Cleanup scans the texts and inbox items Control can see. Starred conversations are exempt and stay on the list. Delete removes items from Control; SMS provider deletion needs Control to be the default SMS app. Email mailing lists are flagged because Android notifications do not expose unsubscribe links to Control. Auto-copy one-time codes copies a detected code to the clipboard and pastes it into the first textbox you focus; it needs the app-switch accessibility service on for the paste.").getText().toString());
        View viewAddGroup7 = addGroup(linearLayout, "SMS remote control", 20);
        LinearLayout linearLayoutGroupCard8 = groupCard(linearLayout);
        this.smsSwitch = switchRow(linearLayoutGroupCard8, viewAddGroup7, 4, "SMS remote control", "sms text remote control secret controller commands", Profile.smsControlEnabled(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda43
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$35((Boolean) obj);
            }
        });
        this.smsSummary = lastSummary(linearLayoutGroupCard8);
        try {
            View smsPanel = new SmsPanel(this);
            linearLayoutGroupCard8.addView(smsPanel);
            registerRow(smsPanel, viewAddGroup7, "SMS setup secret controller commands log");
        } catch (Throwable th8) {
            navRow(linearLayoutGroupCard8, viewAddGroup7, 4, "SMS setup", "sms secret controller commands log setup", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda44
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsActivity.this.lambda$onCreate$36();
                }
            });
        }
        View viewAddGroup8 = addGroup(linearLayout, "Notification commands", 33);
        LinearLayout linearLayoutGroupCard9 = groupCard(linearLayout);
        try {
            View notificationCommandPanel = new NotificationCommandPanel(this);
            linearLayoutGroupCard9.addView(notificationCommandPanel);
            registerRow(notificationCommandPanel, viewAddGroup8, "notification commands passcode textfree ring call lock wipe remote parse");
        } catch (Throwable th9) {
        }
        View viewAddGroup9 = addGroup(linearLayout, "Deep view", 5);
        LinearLayout linearLayoutGroupCard10 = groupCard(linearLayout);
        this.deepSummary = navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Deep view (shell bridge)", "deep view shell bridge pairing adb governed activity", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda45
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$37();
            }
        });
        navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Activity / Control Room", "activity control room usage logs notifications", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda46
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$38();
            }
        });
        navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Live sensors", "live sensors sensor data grip sar wake-up accelerometer gyroscope values stream", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda47
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$39();
            }
        });
        navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Deep search", "deep search contact public profiles social websites link tree search.eyeknow.app pairing", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda49
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$40();
            }
        });
        navRow(linearLayoutGroupCard10, viewAddGroup9, 6, "Governed Deep controls", "deep controls permissions appops governed", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda50
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$41();
            }
        });
        navRow(linearLayoutGroupCard10, viewAddGroup9, 11, "Turn off deep control", "deep control off stop bridge kill", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda51
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.confirmStopBridge();
            }
        });
        this.watchdogSummary = navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Bridge auto-restart", "bridge auto restart watchdog reboot wireless debugging", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda52
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$42();
            }
        });
        this.helperSummary = navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Privileged helper", "privileged helper shizuku shell activity start permission denied binder", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda53
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.startHelperFromSettings();
            }
        });
        this.shizukuSummary = navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Shizuku fallback", "shizuku fallback privileged shell grant permission binder", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda54
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.shizukuFromSettings();
            }
        });
        this.pairingSummary = navRow(linearLayoutGroupCard10, viewAddGroup9, 5, "Pair via notification", "pair pairing code notification wireless debugging adb remoteinput", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda55
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$43();
            }
        });
        registerInfo(viewAddGroup9, Ui.body(this, "Once Deep view has run, Control watches the bridge and restarts it by itself if it stops — including after a reboot, while wireless debugging stays on. It checks every few minutes from a foreground service, so it shows a persistent notification and uses a little battery. Turning off deep control stops it. The privileged helper is a second shell process (the Shizuku mechanism, built in): activity starts go through it. Honest ceiling: shell does not hold START_ANY_ACTIVITY, so non-exported screens refuse even shell — only the owning app, the system, or root can start those. Same shell identity as the bridge — not root. It needs the bridge to start and dies at reboot, but Control restarts it by itself — on boot once the bridge answers, on unlock, and whenever Control or Deep view comes to the foreground. Only Control can drive it. Transport order: helper first; if it won't start or its binder never arrives, Control falls back to Shizuku automatically when Shizuku is running and granted, with the bridge underneath both. Shizuku is the same shell identity and ceiling — not root — dies at reboot unless its auto-start is on, and the grant is yours to give or revoke in the Shizuku manager. Results state which transport was used. Pairing can happen from a notification: when wireless debugging is on and Control isn't paired, a prompt with a code field posts, so the 6-digit code can be typed without leaving Android's pairing screen. The helper also force-stops apps and disables/enables packages and components as shell. It cannot read other apps' private databases — shell does not bypass the sandbox or SELinux; reachable databases are external-storage ones and debuggable apps via run-as, shown in the app inspector's Databases view.").getText().toString());
        View viewAddGroup10 = addGroup(linearLayout, "Device admin", 11);
        LinearLayout linearLayoutGroupCard11 = groupCard(linearLayout);
        this.adminSummary = navRow(linearLayoutGroupCard11, viewAddGroup10, 10, "Device admin", "device admin lock wipe display fingerprint screen off device owner setup dpm set-device-owner accounts", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda56
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$44();
            }
        });
        navRow(linearLayoutGroupCard11, viewAddGroup10, 10, "Device owner policies (TestDPC)", "testdpc device owner policies restrictions camera kiosk lock task password wipe dpc", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda57
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$45();
            }
        });
        navRow(groupCard(linearLayout), addGroup(linearLayout, "ROM management", 31), 6, "ROM management (DSU)", "rom management dsu gsi rooted gsi adb dynamic system updates", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda58
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$46();
            }
        });
        navRow(groupCard(linearLayout), addGroup(linearLayout, "Radio", 32), 7, "Radio survey", "radio survey wifi bluetooth cellular fm noise signal shell bridge", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda60
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$47();
            }
        });
        if (!HomeRole.isHeld(this)) {
            this.homeSummary = navRow(groupCard(linearLayout), addGroup(linearLayout, "Default home app", 27), 0, "Make Control your home app", "default home app launcher role", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda61
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsActivity.this.lambda$onCreate$48();
                }
            });
        }
        View viewAddGroup11 = addGroup(linearLayout, "Browser", 1);
        LinearLayout linearLayoutGroupCard12 = groupCard(linearLayout);
        this.jsSwitch = switchRow(linearLayoutGroupCard12, viewAddGroup11, 1, "JavaScript", "browser javascript webview", Prefs.jsOn(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda62
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$49((Boolean) obj);
            }
        });
        navRow(linearLayoutGroupCard12, viewAddGroup11, 1, "Bookmarks", "browser bookmarks saved pages", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda63
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$50();
            }
        });
        this.shareHeader = addGroup(linearLayout, "Share an app", 3);
        LinearLayout linearLayoutGroupCard13 = groupCard(linearLayout);
        try {
            this.sharePanel = new ShareAppPanel(this);
            linearLayoutGroupCard13.addView(this.sharePanel);
            registerRow(this.sharePanel, this.shareHeader, "share app apk nearby hotspot qr bluetooth quick share");
        } catch (Throwable th10) {
            View viewBody2 = Ui.body(this, "Share an app couldn't load on this card. Close Settings and try again.");
            linearLayoutGroupCard13.addView(viewBody2, Ui.wrap(0, 8, 0, 8, this));
            registerRow(viewBody2, this.shareHeader, "share app apk nearby hotspot qr bluetooth quick share");
        }
        View viewAddGroup12 = addGroup(linearLayout, "Downloads", 29);
        LinearLayout linearLayoutGroupCard14 = groupCard(linearLayout);
        navRow(linearLayoutGroupCard14, viewAddGroup12, 6, "Torrents", "torrent magnet download manager bittorrent files", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda64
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$51();
            }
        });
        navRow(linearLayoutGroupCard14, viewAddGroup12, 6, "Files", "files file manager browse storage extract zip 7z tar gzip downloads", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda65
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$52();
            }
        });
        View viewAddGroup13 = addGroup(linearLayout, "Modules", 30);
        LinearLayout linearLayoutGroupCard15 = groupCard(linearLayout);
        navRow(linearLayoutGroupCard15, viewAddGroup13, 6, "Modules & AI requests", "modules ai fix feature github request addons", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda66
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$53();
            }
        });
        try {
            for (final CodeModuleHost.SettingsEntry settingsEntry : CodeModuleHost.settingsEntries(this)) {
                if (settingsEntry.isSwitch) {
                    switchRow(linearLayoutGroupCard15, viewAddGroup13, 6, settingsEntry.title, "module " + settingsEntry.title.toLowerCase(), settingsEntry.initialValue, new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda67
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            settingsEntry.switchListener.onChanged(((Boolean) obj).booleanValue());
                        }
                    });
                } else {
                    navRow(linearLayoutGroupCard15, viewAddGroup13, 6, settingsEntry.title, "module " + settingsEntry.title.toLowerCase(), new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda68
                        @Override // java.lang.Runnable
                        public final void run() {
                            settingsEntry.tapAction.run();
                        }
                    });
                }
            }
        } catch (Throwable th11) {
        }
        View viewAddGroup14 = addGroup(linearLayout, "Power saver", 16);
        LinearLayout linearLayoutGroupCard16 = groupCard(linearLayout);
        this.saverSwitch = switchRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Extreme power saver", "power saver battery extreme bottom screen dim", PowerSaver.isActive(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda69
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$56((Boolean) obj);
            }
        });
        this.saverSummary = lastSummary(linearLayoutGroupCard16);
        this.saverAutoSwitch = switchRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Auto at 5%", "power saver auto battery low five percent", PowerSaver.autoOn(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda71
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$57((Boolean) obj);
            }
        });
        this.saverAutoSummary = lastSummary(linearLayoutGroupCard16);
        switchRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Energy management", "energy battery background apps stop idle drain automatic", EnergyManager.enabled(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda72
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$58((Boolean) obj);
            }
        });
        switchRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Suspend background apps in power saver", "suspend background apps device owner testdpc power saver paused", PowerSuspension.suspendInSaver(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda73
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$59((Boolean) obj);
            }
        });
        switchRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Suspend background apps in grip sleep", "suspend background apps grip sleep device owner paused", PowerSuspension.suspendInGripSleep(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda74
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$60((Boolean) obj);
            }
        });
        navRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Battery diagnostics", "battery diagnostics drain wake lock polling sensors culprits usage", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda75
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$61();
            }
        });
        navRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Power efficiency", "power efficiency refresh rate 60hz 90hz cap display aod scan location sync drain rate", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda76
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$62();
            }
        });
        navRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Hardware power & shutdown profiles", "hardware sensors inventory disable shutdown profile extreme saver balanced radios wifi bluetooth camera", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda77
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$63();
            }
        });
        this.suspendSummary = navRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Suspended apps & allowlist", "suspended apps allowlist never suspend resume testdpc", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda78
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.showSuspensionDialog();
            }
        });
        this.suspendSummary.setSingleLine(false);
        this.suspendSummary.setMaxLines(6);
        this.residentSwitch = switchRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Memory resident", "memory resident ram keep alive foreground service never killed watchdog", ResidentService.enabled(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda79
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$64((Boolean) obj);
            }
        });
        this.residentSummary = lastSummary(linearLayoutGroupCard16);
        navRow(linearLayoutGroupCard16, viewAddGroup14, 16, "Resident setup: battery & Samsung sleeping apps", "resident battery exemption samsung never sleeping apps device care", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda80
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.showResidentSetup();
            }
        });
        registerInfo(viewAddGroup14, "Extreme power saver uses only the bottom 20% of the screen: the top 80% stays black, the strip at the bottom shows the clock, your real battery percent, Phone, Chat, and Walkie. While it is on, Control holds its windows dim, turns animations off, and cuts background processing off — chat polling, walkie listening, mesh, update and dictionary checks, call listening (incoming calls are unavailable while the saver runs), and bridge restarts all pause until it exits. With Auto at 5% on, the saver turns itself on when the real battery reaches 5%; plugging in turns it off. The battery percent is always the real one — nothing is faked. Energy management works all the time: it stops background apps that sit idle while the screen is off or the battery is low, and slows Control's own background polling as the battery drops. It never stops Control, the app on screen, your favorites, or anything used in the last half hour. System apps are managed too. Suspend background apps (on by default) uses device owner: when extreme power saver or grip sleep engages, user apps are suspended — they show as paused, cannot launch, and their background services, notifications, alarms, and widgets stop until the power mode relaxes (plug in, grip wake, or saver off), then exactly those apps resume. Control, phone, SMS, clock, keyboard, and accessibility apps are never suspended, and the allowlist adds your own exceptions. System services cannot all be suspended; this covers apps and their background work. After a reboot nothing stays suspended unless the saver is active.");
        this.developerHeader = addGroup(linearLayout, "Developer options", 28);
        LinearLayout linearLayoutGroupCard17 = groupCard(linearLayout);
        this.updateSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 13, "Check for updates", "update version check download install new version apk developer", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda82
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$65();
            }
        });
        this.updateWhale = new WhaleUpdateView(this);
        linearLayoutGroupCard17.addView(this.updateWhale, new LinearLayout.LayoutParams(-1, -2));
        switchRow(linearLayoutGroupCard17, this.developerHeader, 13, "Auto-update", "auto update automatic check unlock download install", UpdateManager.autoUpdateOn(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda83
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$66((Boolean) obj);
            }
        });
        this.autoUpdateSummary = lastSummary(linearLayoutGroupCard17);
        this.autoUpdateSummary.setSingleLine(false);
        this.autoUpdateSummary.setText(UpdateManager.autoUpdateSummary(this));
        this.autoUpdateFreqSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 12, "Auto-update check frequency", "auto update frequency interval hours check", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda84
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$67();
            }
        });
        this.autoUpdateFreqSummary.setText("Every " + UpdateManager.autoUpdateFreqHours(this) + (UpdateManager.autoUpdateFreqHours(this) == 1 ? " hour" : " hours") + " and on unlock — tap to change");
        switchRow(linearLayoutGroupCard17, this.developerHeader, 13, "Auto-update on metered networks", "auto update metered mobile data wifi download", UpdateManager.autoUpdateMetered(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda85
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$68((Boolean) obj);
            }
        });
        lastSummary(linearLayoutGroupCard17).setText("Off: waits for unmetered Wi-Fi. Power saver pauses checks.");
        this.dictSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 13, "Word dictionary", "dictionary words list check download compress developer", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda86
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$69();
            }
        });
        this.overlaySwitch = switchRow(linearLayoutGroupCard17, this.developerHeader, 6, "Hold-anywhere menu", "hold anywhere menu overlay ring deep view developer", OverlayRingService.switchOn(this), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda87
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$70((Boolean) obj);
            }
        });
        this.overlaySummary = lastSummary(linearLayoutGroupCard17);
        this.overlaySummary.setSingleLine(false);
        this.overlaySummary.setMaxLines(2);
        this.overlayDiag = Ui.text(this, "", 12.0f, Ui.DIM);
        this.overlayDiag.setMaxLines(4);
        this.overlayDiag.setEllipsize(TextUtils.TruncateAt.END);
        this.overlayDiag.setVisibility(8);
        this.lastRowTexts.addView(this.overlayDiag);
        registerSummary(this.developerHeader, this.overlayDiag);
        this.overlayPermissionSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 6, "Overlay permission", "overlay permission draw over other apps display developer", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda88
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$71();
            }
        });
        this.bridgeRestartSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 6, "Restart the bridge", "restart bridge stale old version hold anywhere developer", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda89
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.restartBridgeForHoldAnywhere();
            }
        });
        this.homeMenuSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 0, "Home button menu", "home button menu assistant long press hold developer", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda90
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.requestAssistantRole();
            }
        });
        this.recentsSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 3, "App switch button", "app switch button recents open apps ring accessibility developer", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda91
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$72();
            }
        });
        this.recentsTakeoverSwitch = switchRow(linearLayoutGroupCard17, this.developerHeader, 3, "Recents button opens Control", "recents button opens control app switch takeover overview navigation bar", Prefs.get(this).getBoolean(Prefs.KEY_RECENTS_TAKEOVER, true), new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda93
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SettingsActivity.this.lambda$onCreate$73((Boolean) obj);
            }
        });
        this.recentsTakeoverSummary = lastSummary(linearLayoutGroupCard17);
        this.recentsTakeoverSummary.setSingleLine(false);
        this.recentsTakeoverSummary.setMaxLines(6);
        this.recentsActionSummary = navRow(linearLayoutGroupCard17, this.developerHeader, 3, "Recents button action", "recents button action ring all apps messages system recents", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda94
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$75();
            }
        });
        navRow(linearLayoutGroupCard17, this.developerHeader, 3, "App switching style", "app switching style ring dock edge carousel grid switcher", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda95
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$77();
            }
        });
        registerInfo(this.developerHeader, "Hold your finger still anywhere for a second and the circle menu opens over whatever app is showing. The bottom strip needs the overlay permission; hold-anywhere also needs Deep view running (the bridge reads the hold). Only the hold point is ever used — the touch stream is parsed on this phone, never logged or stored. Inside the launcher, the built-in long-press menu always works, with or without this. A persistent notification shows while the menu is watching. After a Control update, the bridge keeps running its old code until it is restarted — use “Restart the bridge” above when the row says the bridge is running an old version. Home button menu: setting Control as the default assistant app makes Home-hold open Control's menu instead of Google Assistant/Gemini.");
        navRow(groupCard(linearLayout), addGroup(linearLayout, "About", 13), 13, "About Control", "about version build notes", new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda96
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$78();
            }
        });
        refreshSummaries();
        refreshProfileCard();
        applyFilter(this.currentQuery);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        toggleInfo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        startActivity(new Intent(this, (Class<?>) SettingsProfileActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(final TextView textView) {
        String str = "";
        try {
            String strOwnFingerprint = AdbKeyStore.ownFingerprint(this);
            if (strOwnFingerprint != null && strOwnFingerprint.length() > 11) {
                str = strOwnFingerprint.substring(0, 11) + "…";
            }
        } catch (Exception e) {
        }
        final String strHeaderLine2 = headerLine2(str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onCreate$2(textView, strHeaderLine2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(TextView textView, String str) {
        textView.setText(Profile.displayName(this));
        if (this.headerLine != null) {
            this.headerLine.setText(str);
        }
    }

    static /* synthetic */ WindowInsets lambda$onCreate$4(LinearLayout linearLayout, View view, WindowInsets windowInsets) {
        int systemWindowInsetBottom;
        if (Build.VERSION.SDK_INT >= 30) {
            systemWindowInsetBottom = Math.max(windowInsets.getInsets(WindowInsets.Type.ime()).bottom, windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom);
        } else {
            systemWindowInsetBottom = windowInsets.getSystemWindowInsetBottom();
        }
        linearLayout.setPadding(0, 0, 0, systemWindowInsetBottom);
        return windowInsets;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5() {
        startActivity(AppPickerActivity.intent(this, Prefs.KEY_FAVORITES, "Favorites"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(Boolean bool) {
        Profile.setShowClock(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(Boolean bool) {
        GripSensorRing.setEnabled(this, bool.booleanValue());
        OverlayRingService.reconcile(this, new SettingsActivity$$ExternalSyntheticLambda7(this));
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(Boolean bool) {
        GripDisplayService.setEnabled(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(Boolean bool) {
        OrientationDisplayService.setEnabled(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(Boolean bool) {
        TiltRing.setEnabled(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(Boolean bool) {
        OverlayRingService.setRingOverAppsOn(this, bool.booleanValue());
        OverlayRingService.reconcile(this, new SettingsActivity$$ExternalSyntheticLambda7(this));
        refreshSummaries();
        if (bool.booleanValue() && !OverlayRingService.overlayGranted(this)) {
            try {
                startActivity(OverlayRingService.overlaySettingsIntent(this));
            } catch (Exception e) {
                Toast.makeText(this, "Open Settings → Apps → Control → Display over other apps", 1).show();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$12() {
        try {
            startActivity(OverlayRingService.overlaySettingsIntent(this));
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Apps → Control → Display over other apps", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$13(Boolean bool) {
        Prefs.setSettingsView3d(this, bool.booleanValue());
        try {
            recreate();
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$14() {
        try {
            if (this.backgroundView != null) {
                this.backgroundView.refresh();
            }
        } catch (Throwable th) {
        }
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$15() {
        startActivity(new Intent(this, (Class<?>) SetupActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$16() {
        ProvisioningProfiles.showManager(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$17() {
        startActivity(new Intent(this, (Class<?>) UsbAdbSetupActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$18() {
        startActivity(new Intent(this, (Class<?>) PermissionsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$19() {
        startActivity(new Intent(this, (Class<?>) ConnectionsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$20() {
        startActivity(new Intent(this, (Class<?>) PsiphonShareActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$21() {
        try {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Notifications → Device and app notifications", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$22() {
        startActivity(AppPickerActivity.intent(this, Prefs.KEY_MUTED_APPS, "Muted apps"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$23(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_QUIET_ALL, bool.booleanValue()).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$24() {
        startActivity(new Intent(this, (Class<?>) HeldActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$25(Boolean bool) {
        if (bool.booleanValue() != Prefs.get(this).getBoolean(Prefs.KEY_FILTER_ON, false)) {
            SettingsFilterActivity.toggleFilter(this, new SettingsActivity$$ExternalSyntheticLambda4(this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$26() {
        startActivity(new Intent(this, (Class<?>) SettingsFilterActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$27() {
        startActivity(new Intent(this, (Class<?>) WalkieActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$28() {
        ChatActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$29(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, bool.booleanValue()).apply();
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$30(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_SPAM, bool.booleanValue()).apply();
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$31(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_OTP, bool.booleanValue()).apply();
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$32(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESSAGES_AUTO_COPY_OTP, bool.booleanValue()).apply();
        if (bool.booleanValue()) {
            requestSmsPermissionsIfNeeded();
        }
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$33(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESSAGES_AUTO_UNSUB_SMS, bool.booleanValue()).apply();
        if (bool.booleanValue()) {
            requestSmsPermissionsIfNeeded();
        }
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$34(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESSAGES_FLAG_EMAIL_LISTS, bool.booleanValue()).apply();
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$35(Boolean bool) {
        Profile.setSmsControlEnabled(this, bool.booleanValue());
        if (bool.booleanValue()) {
            requestSmsPermissionsIfNeeded();
            if (Profile.smsSecretHash(this).isEmpty()) {
                Toast.makeText(this, "Set a command secret and mark a Controller in SMS setup.", 1).show();
            }
        }
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$36() {
        startActivity(new Intent(this, (Class<?>) SettingsSmsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$37() {
        DeepViewActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$38() {
        ControlRoomActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$39() {
        LiveSensorsActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$40() {
        startActivity(new Intent(this, (Class<?>) DeepSearchSetupActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$41() {
        startActivity(new Intent(this, (Class<?>) DeepControlActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$42() {
        DeepViewActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$43() {
        Toast.makeText(this, PairingNotifier.maybePrompt(this, true), 1).show();
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$44() {
        SettingsAdminActivity.openFullscreen(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$45() {
        startActivity(new Intent(this, (Class<?>) DeviceOwnerPoliciesActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$46() {
        startActivity(new Intent(this, (Class<?>) SettingsRomActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$47() {
        startActivity(new Intent(this, (Class<?>) RadioSurveyActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$48() {
        HomeRole.request(this, MainActivity.REQ_HOME_ROLE);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$49(Boolean bool) {
        Profile.setJsEnabled(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$50() {
        startActivity(new Intent(this, (Class<?>) BookmarksActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$51() {
        startActivity(new Intent(this, (Class<?>) TorrentActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$52() {
        FileManagerActivity.openFloating(this, (String) null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$53() {
        startActivity(new Intent(this, (Class<?>) ModulesActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$56(Boolean bool) {
        PowerSaver.setActive(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$57(Boolean bool) {
        PowerSaver.setAutoOn(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$58(Boolean bool) {
        EnergyManager.setEnabled(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$59(Boolean bool) {
        PowerSuspension.setSuspendInSaver(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$60(Boolean bool) {
        PowerSuspension.setSuspendInGripSleep(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$61() {
        startActivity(new Intent(this, (Class<?>) BatteryDiagnosticsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$62() {
        startActivity(new Intent(this, (Class<?>) PowerEfficiencyActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$63() {
        startActivity(new Intent(this, (Class<?>) HardwarePowerActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$64(Boolean bool) {
        ResidentService.setEnabled(this, bool.booleanValue());
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$65() {
        UpdateManager.onRowTap(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$66(Boolean bool) {
        UpdateManager.setAutoUpdate(this, bool.booleanValue(), UpdateManager.autoUpdateFreqHours(this), UpdateManager.autoUpdateMetered(this));
        if (this.autoUpdateSummary != null) {
            this.autoUpdateSummary.setText(UpdateManager.autoUpdateSummary(this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$67() {
        int iAutoUpdateFreqHours = UpdateManager.autoUpdateFreqHours(this);
        int i = 6;
        if (iAutoUpdateFreqHours != 1) {
            i = iAutoUpdateFreqHours == 6 ? 24 : 1;
        }
        UpdateManager.setAutoUpdate(this, UpdateManager.autoUpdateOn(this), i, UpdateManager.autoUpdateMetered(this));
        if (this.autoUpdateFreqSummary != null) {
            this.autoUpdateFreqSummary.setText("Every " + i + (i == 1 ? " hour" : " hours") + " and on unlock — tap to change");
        }
        if (this.autoUpdateSummary != null) {
            this.autoUpdateSummary.setText(UpdateManager.autoUpdateSummary(this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$68(Boolean bool) {
        UpdateManager.setAutoUpdate(this, UpdateManager.autoUpdateOn(this), UpdateManager.autoUpdateFreqHours(this), bool.booleanValue());
        if (this.autoUpdateSummary != null) {
            this.autoUpdateSummary.setText(UpdateManager.autoUpdateSummary(this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$69() {
        DictStore.checkNow(new SettingsActivity$$ExternalSyntheticLambda7(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$70(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_OVERLAY_RING_ON, bool.booleanValue()).apply();
        OverlayRingService.reconcile(this, new SettingsActivity$$ExternalSyntheticLambda7(this));
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$71() {
        try {
            startActivity(OverlayRingService.overlaySettingsIntent(this));
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Apps → Control → Display over other apps", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$72() {
        try {
            startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));
            Toast.makeText(this, "Turn on Control → App switch ring", 1).show();
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Accessibility → Control", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$73(Boolean bool) {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_RECENTS_TAKEOVER, bool.booleanValue()).apply();
        if (bool.booleanValue() && !RecentsKeyService.isEnabled(this)) {
            try {
                startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));
                Toast.makeText(this, "Turn on Control → App switch ring", 1).show();
            } catch (Exception e) {
                Toast.makeText(this, "Open Settings → Accessibility → Control", 1).show();
            }
        }
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$75() {
        final String[] strArr = {"Open-apps ring", "All apps ring", "Messages", "System recents"};
        final String[] strArr2 = {"ring", "all_apps", "messages", "system"};
        String strRecentsAction = RecentsKeyService.recentsAction(this);
        int i = 0;
        for (int i2 = 0; i2 < 4; i2++) {
            if (strArr2[i2].equals(strRecentsAction)) {
                i = i2;
            }
        }
        Ui.dialogBuilder(this).setTitle("Recents button opens").setSingleChoiceItems(strArr, i, new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda11
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                SettingsActivity.this.lambda$onCreate$74(strArr2, strArr, dialogInterface, i3);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$74(String[] strArr, String[] strArr2, DialogInterface dialogInterface, int i) {
        Prefs.get(this).edit().putString(Prefs.KEY_RECENTS_ACTION, strArr[i]).apply();
        Toast.makeText(this, "Recents button: " + strArr2[i], 0).show();
        refreshSummaries();
        dialogInterface.dismiss();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$77() {
        final String[] strArr = {"Ring menu", "Dock (bottom bar)", "Edge strip", "Carousel", "Grid"};
        final String[] strArr2 = {"ring", "dock", "edge", "carousel", "grid"};
        String string = Prefs.get(this).getString(Prefs.KEY_APP_SWITCH_STYLE, "ring");
        int i = 0;
        for (int i2 = 0; i2 < 5; i2++) {
            if (strArr2[i2].equals(string)) {
                i = i2;
            }
        }
        Ui.dialogBuilder(this).setTitle("App switching style").setSingleChoiceItems(strArr, i, new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda106
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                SettingsActivity.this.lambda$onCreate$76(strArr2, strArr, dialogInterface, i3);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$76(String[] strArr, String[] strArr2, DialogInterface dialogInterface, int i) {
        Prefs.get(this).edit().putString(Prefs.KEY_APP_SWITCH_STYLE, strArr[i]).apply();
        Toast.makeText(this, "App switching: " + strArr2[i], 0).show();
        dialogInterface.dismiss();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$78() {
        startActivity(new Intent(this, (Class<?>) SettingsAboutActivity.class));
    }

    private TextView lastSummary(LinearLayout linearLayout) {
        return this.lastRowSummary;
    }

    private View addGroup(LinearLayout linearLayout, String str, int i) {
        if (this.usedSectionGlyphs.contains(Integer.valueOf(i))) {
            int[] iArr = {27, 28, 29, 30, 31, 32, 33, 21, 22, 24, 12, 14, 15, 17, 19, 25};
            for (int i2 = 0; i2 < 16; i2++) {
                int i3 = iArr[i2];
                if (!this.usedSectionGlyphs.contains(Integer.valueOf(i3))) {
                    i = i3;
                    break;
                }
            }
        }
        this.usedSectionGlyphs.add(Integer.valueOf(i));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 16.0f, Ui.LINE));
        linearLayoutRow.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 9.0f), Ui.dp(this, 10.0f), Ui.dp(this, 9.0f));
        linearLayoutRow.addView(glyphIcon(i), new LinearLayout.LayoutParams(Ui.dp(this, 26.0f), Ui.dp(this, 26.0f)));
        TextView textViewText = Ui.text(this, str, 16.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(this, 1));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 12.0f), 0, 0, 0);
        linearLayoutRow.addView(textViewText, layoutParams);
        Button button = Ui.button(this, "Back", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda111
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.lambda$addGroup$79(view);
            }
        });
        linearLayoutRow.addView(button);
        linearLayoutRow.setVisibility(8);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 6, 0, 6, this));
        this.groupHeaders.add(linearLayoutRow);
        this.headerTitles.put(linearLayoutRow, str);
        this.headerGlyphs.put(linearLayoutRow, Integer.valueOf(i));
        this.lastHeader = linearLayoutRow;
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addGroup$79(View view) {
        backToMainSettings();
    }

    private LinearLayout groupCard(LinearLayout linearLayout) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 16.0f, Ui.LINE));
        linearLayoutColumn.setVisibility(8);
        linearLayout.addView(linearLayoutColumn, Ui.wrap(0, 0, 0, 8, this));
        if (this.lastHeader != null) {
            this.headerCards.put(this.lastHeader, linearLayoutColumn);
        }
        return linearLayoutColumn;
    }

    private void registerSummary(View view, TextView textView) {
        textView.setVisibility(8);
        List<TextView> arrayList = this.headerSummaries.get(view);
        if (arrayList == null) {
            arrayList = new ArrayList<>();
            this.headerSummaries.put(view, arrayList);
        }
        arrayList.add(textView);
    }

    private void registerInfo(View view, String str) {
        String str2 = this.headerInfo.get(view);
        Map<View, String> map = this.headerInfo;
        if (str2 != null && !str2.isEmpty()) {
            str = str2 + StringUtils.LF + str;
        }
        map.put(view, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showCategory(final View view, int i) {
        if (view == null || this.cardSlot == null) {
            return;
        }
        if (view != this.developerHeader || Prefs.developerMode(this)) {
            boolean z = this.openHeader != view;
            this.openHeader = view;
            if (z) {
                this.infoShown = false;
                if (this.infoPanel != null) {
                    this.infoPanel.setVisibility(8);
                }
            }
            final int i2 = i >= this.lastSelectedIndex ? 1 : -1;
            this.lastSelectedIndex = i;
            if (!this.view3d) {
                LinearLayout linearLayout = this.listContainers.get(view);
                if (linearLayout != null) {
                    placeCategoryInto(view, linearLayout);
                }
                refreshSummaries();
                return;
            }
            if (!this.cardShownOnce || !z || !animationsEnabled()) {
                placeCategory(view);
                this.cardShownOnce = true;
                refreshSummaries();
            } else {
                final float fDp = Ui.dp(this, 46.0f) * i2;
                this.cardSlot.animate().cancel();
                this.cardSlot.animate().translationX(fDp).alpha(SkyCycle.ICE_SOLID_C).rotation(i2 * 2.5f).setDuration(150L).withEndAction(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda102
                    @Override // java.lang.Runnable
                    public final void run() {
                        SettingsActivity.this.lambda$showCategory$80(view, fDp, i2);
                    }
                }).start();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showCategory$80(View view, float f, int i) {
        placeCategory(view);
        this.cardSlot.setTranslationX(-f);
        this.cardSlot.setRotation((-i) * 2.5f);
        this.cardSlot.setAlpha(SkyCycle.ICE_SOLID_C);
        this.cardSlot.animate().translationX(SkyCycle.ICE_SOLID_C).alpha(1.0f).rotation(SkyCycle.ICE_SOLID_C).setDuration(190L).start();
        refreshSummaries();
    }

    private void backToMainSettings() {
        if (this.infoShown) {
            this.infoShown = false;
            if (this.infoPanel != null) {
                this.infoPanel.setVisibility(8);
            }
        }
        if (this.sharePanel != null) {
            this.sharePanel.onHidden();
        }
        this.openHeader = null;
        this.cardShownOnce = false;
        for (View view : this.groupHeaders) {
            View view2 = this.headerCards.get(view);
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            if (view2 != null && (view2.getParent() instanceof ViewGroup)) {
                ((ViewGroup) view2.getParent()).removeView(view2);
            }
            view.setVisibility(8);
            this.store.addView(view);
            if (view2 != null) {
                view2.setVisibility(8);
                this.store.addView(view2);
            }
        }
        for (LinearLayout linearLayout : this.listContainers.values()) {
            if (linearLayout != null) {
                linearLayout.removeAllViews();
            }
        }
        if (this.cardSlot != null) {
            this.cardSlot.removeAllViews();
            TextView textViewBody = Ui.body(this, "Settings\nSlide the half-ring — the center icon is the active menu.");
            textViewBody.setGravity(17);
            this.cardSlot.addView(textViewBody, Ui.wrap(0, 24, 0, 0, this));
        }
        refreshSummaries();
    }

    private void placeCategory(View view) {
        placeCategoryInto(view, this.cardSlot);
    }

    private void placeCategoryInto(View view, LinearLayout linearLayout) {
        for (View view2 : this.groupHeaders) {
            View view3 = this.headerCards.get(view2);
            if (view2.getParent() instanceof ViewGroup) {
                ((ViewGroup) view2.getParent()).removeView(view2);
            }
            if (view3 != null && (view3.getParent() instanceof ViewGroup)) {
                ((ViewGroup) view3.getParent()).removeView(view3);
            }
            if (view2 == view) {
                view2.setVisibility(0);
                linearLayout.addView(view2);
                if (view3 != null) {
                    view3.setVisibility(0);
                    if (linearLayout == this.cardSlot) {
                        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, 0, 1.0f);
                        layoutParams.setMargins(0, 0, 0, Ui.dp(this, 8.0f));
                        linearLayout.addView(view3, layoutParams);
                    } else {
                        linearLayout.addView(view3, Ui.wrap(0, 0, 0, 8, this));
                    }
                }
            } else {
                view2.setVisibility(8);
                this.store.addView(view2);
                if (view3 != null) {
                    view3.setVisibility(8);
                    this.store.addView(view3);
                }
            }
        }
        if (this.sharePanel != null) {
            if (view != this.shareHeader) {
                this.sharePanel.onHidden();
            } else {
                this.sharePanel.onShown();
            }
        }
    }

    private boolean animationsEnabled() {
        if (PowerSaver.isActive(this)) {
            return false;
        }
        try {
            return Settings.Global.getFloat(getContentResolver(), "animator_duration_scale", 1.0f) > SkyCycle.ICE_SOLID_C;
        } catch (Throwable th) {
            return true;
        }
    }

    private void toggleInfo() {
        if (this.openHeader == null) {
            return;
        }
        this.infoShown = !this.infoShown;
        if (this.infoShown) {
            refreshSummaries();
            this.infoPanel.setText(buildInfo(this.openHeader));
        }
        this.infoPanel.setVisibility(this.infoShown ? 0 : 8);
    }

    private String buildInfo(View view) {
        StringBuilder sb = new StringBuilder();
        List<TextView> list = this.headerSummaries.get(view);
        if (list != null) {
            Iterator<TextView> it = list.iterator();
            while (it.hasNext()) {
                CharSequence text = it.next().getText();
                if (text != null && text.length() > 0) {
                    sb.append("• ").append(text).append(StringUtils.LF);
                }
            }
        }
        String str = this.headerInfo.get(view);
        if (str != null && !str.isEmpty()) {
            sb.append(str);
        }
        String strTrim = sb.toString().trim();
        return strTrim.isEmpty() ? "No details." : strTrim;
    }

    private void addDividerIfNeeded(LinearLayout linearLayout) {
        if (linearLayout.getChildCount() > 0) {
            View view = new View(this);
            view.setBackgroundColor(Ui.LINE);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, 1);
            layoutParams.setMargins(Ui.dp(this, 52.0f), 0, Ui.dp(this, 12.0f), 0);
            linearLayout.addView(view, layoutParams);
        }
    }

    private View rowIcon(View view, int i, String str) {
        Set<Integer> hashSet = this.usedRowGlyphs.get(view);
        if (hashSet == null) {
            hashSet = new HashSet<>();
            this.usedRowGlyphs.put(view, hashSet);
            Integer num = this.headerGlyphs.get(view);
            if (num != null) {
                hashSet.add(num);
            }
        }
        if (hashSet.add(Integer.valueOf(i))) {
            return glyphIcon(i);
        }
        TextView textViewText = Ui.text(this, (str == null || str.isEmpty()) ? "?" : str.substring(0, 1).toUpperCase(Locale.US), 13.0f, Ui.DIM);
        textViewText.setGravity(17);
        textViewText.setTypeface(Ui.typeface(this, 1));
        return textViewText;
    }

    private ImageView glyphIcon(int i) {
        int iDp = Ui.dp(this, 24.0f);
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(iDp, iDp, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        Paint paint = new Paint(1);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Ui.DIM);
        float f = iDp;
        paint.setStrokeWidth(0.09f * f);
        float f2 = f / 2.0f;
        PageGlyphs.draw(canvas, i, f2, f2, f * 0.92f, paint);
        ImageView imageView = new ImageView(this);
        imageView.setImageBitmap(bitmapCreateBitmap);
        return imageView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showResidentSetup() {
        Ui.dialogBuilder(this).setTitle("Memory resident").setMessage(ResidentService.statusLine(this) + "\n\nResident mode holds a foreground service, so Android ranks Control among the last processes reclaimed under memory pressure, restarts it if killed (START_STICKY), revives it after a recents swipe, and re-asserts it on boot, unlock, and a 15-minute watchdog. It holds no wake lock and does no polling, so idle battery cost is near zero; the visible cost is the small persistent notification Android requires.\n\nHonest limits: no non-system app is unkillable. Extreme memory pressure, Samsung Device Care, and force-stop can still end Control — resident mode makes it last to go and brings it back. For the full effect: grant the battery exemption below, and in Samsung Settings → Battery → Background usage limits → Never sleeping apps, add Control.").setItems(new String[]{"Battery optimization exemption…", "Samsung sleeping apps…", "App battery usage…"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda99
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                SettingsActivity.this.lambda$showResidentSetup$81(dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showResidentSetup$81(DialogInterface dialogInterface, int i) {
        try {
            if (i == 0) {
                startActivity(new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", Uri.parse("package:" + getPackageName())));
            } else if (i == 1) {
                try {
                    startActivity(new Intent().setComponent(new ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")));
                } catch (Throwable th) {
                    startActivity(new Intent("android.settings.BATTERY_SAVER_SETTINGS"));
                }
            } else {
                startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + getPackageName())));
            }
        } catch (Throwable th2) {
            toastLater("Could not open that settings screen");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showSuspensionDialog() {
        Ui.dialogBuilder(this).setTitle("Suspend background apps").setMessage(PowerSuspension.statusLine(this) + "\n\nSuspended apps show as paused; their notifications, alarms, and widgets stop while suspended. System services cannot all be suspended — this covers user apps and their background work. Control, phone, SMS, clock, keyboard, and accessibility apps are never suspended.").setItems(new String[]{"Suspend now (test)", "Resume all", "Edit never-suspend allowlist…"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda14
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                SettingsActivity.this.lambda$showSuspensionDialog$82(dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSuspensionDialog$82(DialogInterface dialogInterface, int i) {
        if (i == 0) {
            PowerSuspension.suspendNow(this);
            toastLater("Suspending background apps…");
        } else if (i == 1) {
            PowerSuspension.resumeAll(this);
            toastLater("Resuming suspended apps…");
        } else {
            showAllowlistDialog();
        }
    }

    private void toastLater(String str) {
        Toast.makeText(this, str, 0).show();
        new Handler(Looper.getMainLooper()).postDelayed(new SettingsActivity$$ExternalSyntheticLambda4(this), 1500L);
    }

    private void showAllowlistDialog() {
        final ArrayList arrayList = new ArrayList();
        PackageManager packageManager = getPackageManager();
        for (ApplicationInfo applicationInfo : packageManager.getInstalledApplications(0)) {
            if ((applicationInfo.flags & 1) == 0 && !applicationInfo.packageName.equals(getPackageName())) {
                arrayList.add(applicationInfo.packageName);
            }
        }
        Collections.sort(arrayList);
        Set<String> setAllowlist = PowerSuspension.allowlist(this);
        CharSequence[] charSequenceArr = new CharSequence[arrayList.size()];
        boolean[] zArr = new boolean[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            String str = (String) arrayList.get(i);
            try {
                str = String.valueOf(packageManager.getApplicationLabel(packageManager.getApplicationInfo((String) arrayList.get(i), 0))) + StringUtils.LF + ((String) arrayList.get(i));
            } catch (Throwable th) {
            }
            charSequenceArr[i] = str;
            zArr[i] = setAllowlist.contains(arrayList.get(i));
        }
        Ui.dialogBuilder(this).setTitle("Never suspend these apps").setMultiChoiceItems(charSequenceArr, zArr, new DialogInterface.OnMultiChoiceClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda108
            @Override // android.content.DialogInterface.OnMultiChoiceClickListener
            public final void onClick(DialogInterface dialogInterface, int i2, boolean z) {
                SettingsActivity.this.lambda$showAllowlistDialog$83(arrayList, dialogInterface, i2, z);
            }
        }).setPositiveButton("Done", new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda109
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                SettingsActivity.this.lambda$showAllowlistDialog$84(dialogInterface, i2);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAllowlistDialog$83(List list, DialogInterface dialogInterface, int i, boolean z) {
        PowerSuspension.setAllowlisted(this, (String) list.get(i), z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAllowlistDialog$84(DialogInterface dialogInterface, int i) {
        refreshSummaries();
    }

    private TextView navRow(LinearLayout linearLayout, View view, int i, String str, String str2, final Runnable runnable) {
        addDividerIfNeeded(linearLayout);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setMinimumHeight(Ui.dp(this, 48.0f));
        linearLayout2.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 4.0f), Ui.dp(this, 10.0f), Ui.dp(this, 4.0f));
        linearLayout2.addView(rowIcon(view, i, str), new LinearLayout.LayoutParams(Ui.dp(this, 24.0f), Ui.dp(this, 24.0f)));
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.addView(Ui.text(this, str, 14.0f, Ui.TEXT));
        TextView textViewText = Ui.text(this, "", 12.0f, Ui.DIM);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutColumn.addView(textViewText);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 14.0f), 0, Ui.dp(this, 8.0f), 0);
        linearLayout2.addView(linearLayoutColumn, layoutParams);
        linearLayout2.addView(Ui.text(this, "›", 22.0f, Ui.DIM));
        linearLayout2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda107
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                runnable.run();
            }
        });
        linearLayout.addView(linearLayout2);
        registerRow(linearLayout2, view, str + StringUtils.SPACE + str2);
        registerSummary(view, textViewText);
        List<Runnable> arrayList = this.headerNavActions.get(view);
        if (arrayList == null) {
            arrayList = new ArrayList<>();
            this.headerNavActions.put(view, arrayList);
        }
        arrayList.add(runnable);
        this.lastRowSummary = textViewText;
        this.lastRowTexts = linearLayoutColumn;
        return textViewText;
    }

    private Switch switchRow(LinearLayout linearLayout, View view, int i, String str, String str2, boolean z, final Consumer<Boolean> consumer) {
        addDividerIfNeeded(linearLayout);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setMinimumHeight(Ui.dp(this, 48.0f));
        linearLayout2.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 4.0f), Ui.dp(this, 10.0f), Ui.dp(this, 4.0f));
        linearLayout2.addView(rowIcon(view, i, str), new LinearLayout.LayoutParams(Ui.dp(this, 24.0f), Ui.dp(this, 24.0f)));
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.addView(Ui.text(this, str, 14.0f, Ui.TEXT));
        TextView textViewText = Ui.text(this, "", 12.0f, Ui.DIM);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutColumn.addView(textViewText);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 14.0f), 0, Ui.dp(this, 8.0f), 0);
        linearLayout2.addView(linearLayoutColumn, layoutParams);
        Switch r1 = new Switch(this);
        r1.setChecked(z);
        r1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda101
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z2) {
                SettingsActivity.this.lambda$switchRow$86(consumer, compoundButton, z2);
            }
        });
        linearLayout2.addView(r1);
        linearLayout.addView(linearLayout2);
        registerRow(linearLayout2, view, str + StringUtils.SPACE + str2);
        registerSummary(view, textViewText);
        this.headerHasSwitch.add(view);
        this.lastRowSummary = textViewText;
        this.lastRowTexts = linearLayoutColumn;
        return r1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchRow$86(Consumer consumer, CompoundButton compoundButton, boolean z) {
        if (!this.syncingSwitches) {
            consumer.accept(Boolean.valueOf(z));
        }
    }

    private void registerRow(View view, View view2, String str) {
        HubRow hubRow = new HubRow();
        hubRow.row = view;
        hubRow.header = view2;
        hubRow.search = str.toLowerCase(Locale.US);
        this.hubRows.add(hubRow);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyFilter(String str) {
        String str2;
        if (str == null) {
            str = "";
        }
        this.currentQuery = str;
        String lowerCase = this.currentQuery.trim().toLowerCase(Locale.US);
        HashMap map = new HashMap();
        Iterator<HubRow> it = this.hubRows.iterator();
        while (true) {
            boolean z = true;
            if (!it.hasNext()) {
                break;
            }
            HubRow next = it.next();
            if (!lowerCase.isEmpty() && !next.search.contains(lowerCase)) {
                z = false;
            }
            next.row.setVisibility(0);
            if (z) {
                map.put(next.header, Boolean.TRUE);
            }
        }
        boolean zDeveloperMode = Prefs.developerMode(this);
        ArrayList arrayList = new ArrayList();
        for (View view : this.groupHeaders) {
            if (map.containsKey(view) && (str2 = this.headerTitles.get(view)) != null) {
                arrayList.add(str2);
            }
        }
        List<String> listVisibleTitles = SettingsItemPolicy.visibleTitles(arrayList, HomeRole.isHeld(this), zDeveloperMode);
        ArrayList<View> arrayList2 = new ArrayList<>();
        for (View view2 : this.groupHeaders) {
            String str3 = this.headerTitles.get(view2);
            boolean z2 = str3 != null && listVisibleTitles.contains(str3);
            view2.setVisibility(8);
            View view3 = this.headerCards.get(view2);
            if (view3 != null) {
                view3.setVisibility(8);
            }
            if (z2) {
                arrayList2.add(view2);
            }
        }
        if (this.profileCard != null) {
            this.profileCard.setVisibility(0);
        }
        if (this.ringWrap != null && this.view3d) {
            this.ringWrap.setVisibility(0);
        }
        if (this.view3d) {
            rebuildRing(arrayList2);
            if (this.ringView != null && this.ringView.selectedItem() == null) {
                this.openHeader = null;
                if (this.cardSlot != null) {
                    this.cardSlot.removeAllViews();
                }
                if (this.sharePanel != null) {
                    this.sharePanel.onHidden();
                    return;
                }
                return;
            }
            restoreCategoryIfNeeded(arrayList2);
            return;
        }
        rebuildList(arrayList2);
        if (arrayList2.isEmpty()) {
            this.openHeader = null;
            if (this.sharePanel != null) {
                this.sharePanel.onHidden();
                return;
            }
            return;
        }
        View viewRestoreHeader = restoreHeader(arrayList2);
        if (viewRestoreHeader != null) {
            this.openHeader = viewRestoreHeader;
        }
        if (this.openHeader == null || !arrayList2.contains(this.openHeader)) {
            showCategory(arrayList2.get(0), 0);
        } else {
            showCategory(this.openHeader, arrayList2.indexOf(this.openHeader));
        }
        this.restoreCategoryTitle = null;
    }

    private View restoreHeader(List<View> list) {
        if (this.restoreCategoryTitle == null || this.groupHeaders.isEmpty()) {
            return null;
        }
        for (View view : list) {
            if (this.restoreCategoryTitle.equals(this.headerTitles.get(view))) {
                return view;
            }
        }
        return null;
    }

    private void restoreCategoryIfNeeded(List<View> list) {
        if (this.restoreCategoryTitle == null || this.groupHeaders.isEmpty()) {
            return;
        }
        View viewRestoreHeader = restoreHeader(list);
        if (viewRestoreHeader != null && this.ringView != null) {
            this.ringView.selectHeader(viewRestoreHeader);
        }
        this.restoreCategoryTitle = null;
    }

    private void rebuildList(List<View> list) {
        if (this.listWrap == null) {
            return;
        }
        try {
            this.listWrap.removeAllViews();
            this.listContainers.clear();
            int i = 0;
            for (final View view : list) {
                int i2 = i + 1;
                String str = this.headerTitles.get(view);
                Integer num = this.headerGlyphs.get(view);
                LinearLayout linearLayoutRow = Ui.row(this);
                linearLayoutRow.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 14.0f, Ui.LINE));
                linearLayoutRow.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
                linearLayoutRow.addView(glyphIcon(num == null ? 6 : num.intValue()), new LinearLayout.LayoutParams(Ui.dp(this, 24.0f), Ui.dp(this, 24.0f)));
                if (str == null) {
                    str = "";
                }
                TextView textViewText = Ui.text(this, str, 15.0f, Ui.TEXT);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                layoutParams.setMargins(Ui.dp(this, 12.0f), 0, Ui.dp(this, 8.0f), 0);
                linearLayoutRow.addView(textViewText, layoutParams);
                linearLayoutRow.addView(Ui.text(this, "›", 20.0f, Ui.DIM));
                final int iCapture = i; // M2: capture copy; i advances each iteration
                linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda5
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view2) {
                        SettingsActivity.this.lambda$rebuildList$87(view, iCapture, view2);
                    }
                });
                this.listWrap.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this));
                LinearLayout linearLayoutColumn = Ui.column(this);
                this.listWrap.addView(linearLayoutColumn);
                this.listContainers.put(view, linearLayoutColumn);
                i = i2;
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rebuildList$87(View view, int i, View view2) {
        showCategory(view, i);
    }

    private Runnable directAction(View view) {
        List<Runnable> list;
        if (SettingsItemPolicy.isPanelBacked(this.headerTitles.get(view)) || (list = this.headerNavActions.get(view)) == null || list.size() != 1 || this.headerHasSwitch.contains(view)) {
            return null;
        }
        return list.get(0);
    }

    private void rebuildRing(List<View> list) {
        if (this.ringView == null) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        for (View view : list) {
            String str = this.headerTitles.get(view);
            Integer num = this.headerGlyphs.get(view);
            if (str == null) {
                str = "";
            }
            arrayList.add(new SettingsRingView.Item(str, num == null ? 6 : num.intValue(), view, directAction(view)));
        }
        this.ringView.setItems(arrayList);
        if (this.stripView != null) {
            this.stripView.setItems(arrayList);
            this.stripView.setSelected(this.ringView.selectedIndex());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRingItem(SettingsRingView.Item item) {
        if (item.direct != null) {
            item.direct.run();
        }
    }

    private String headerLine2(String str) {
        return ((str == null || str.isEmpty()) ? "" : "ADB key \u2022\u2022\u2022\u2022 · ") + "Profile key \u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022"; // 3.365 masked
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshSummaries() {
        String str;
        boolean z;
        boolean z2;
        boolean z3;
        boolean z4;
        boolean z5;
        boolean z6;
        boolean z7;
        String str2;
        String str3;
        String str4;
        CharSequence charSequence;
        String str5;
        String str6;
        int i;
        boolean z8 = true;
        this.syncingSwitches = true;
        try {
            if (this.connectionsSummary != null) {
                this.connectionsSummary.setText(connectionsLine());
            }
            if (this.notifAccessSummary != null) {
                this.notifAccessSummary.setText("Listener " + (listenerEnabled() ? "granted" : "not granted") + " · " + HeldStore.count(this) + " held");
            }
            if (this.mutedSummary != null) {
                this.mutedSummary.setText(Profile.mutedApps(this).size() + " apps muted");
            }
            if (this.filterSwitch != null) {
                this.filterSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_FILTER_ON, false));
            }
            String str7 = "On";
            if (this.filterSummary != null) {
                this.filterSummary.setText((Prefs.get(this).getBoolean(Prefs.KEY_FILTER_ON, false) ? "On" : "Off") + " · " + SettingsFilterActivity.privateDnsSummary(this) + " · " + Prefs.get(this).getLong(Prefs.KEY_BLOCKED_COUNT, 0L) + " blocked");
            }
            if (this.walkieSummary != null) {
                int i2 = Prefs.get(this).getInt("last_channel_number", 1);
                JSONObject jSONObjectSlot = Profile.slot(this, i2);
                String strSlotDisplayName = jSONObjectSlot == null ? "" : Profile.slotDisplayName(jSONObjectSlot);
                this.walkieSummary.setText("Channel " + i2 + (strSlotDisplayName.isEmpty() ? "" : " · " + strSlotDisplayName));
            }
            if (this.chatSummary != null) {
                this.chatSummary.setText("You are your profile key · " + Profile.relayShortFingerprint(this) + " — no account, no sign-in");
            }
            if (this.messagesArchiveSwitch != null) {
                this.messagesArchiveSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, false));
            }
            if (this.messagesSpamSwitch != null) {
                this.messagesSpamSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_SPAM, false));
            }
            if (this.messagesOtpSwitch != null) {
                this.messagesOtpSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_OTP, false));
            }
            if (this.messagesAutoCopyOtpSwitch != null) {
                this.messagesAutoCopyOtpSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_COPY_OTP, true));
            }
            if (this.messagesUnsubSmsSwitch != null) {
                this.messagesUnsubSmsSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_UNSUB_SMS, false));
            }
            if (this.messagesEmailListsSwitch != null) {
                this.messagesEmailListsSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_FLAG_EMAIL_LISTS, false));
            }
            if (this.messagesCleanupSummary != null) {
                if (Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, false)) {
                    i = 1;
                } else {
                    i = 0;
                }
                if (Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_SPAM, false)) {
                    i++;
                }
                if (Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_DELETE_OTP, false)) {
                    i++;
                }
                if (Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_AUTO_UNSUB_SMS, false)) {
                    i++;
                }
                if (Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_FLAG_EMAIL_LISTS, false)) {
                    i++;
                }
                this.messagesCleanupSummary.setText(i == 0 ? "Cleanup off" : "Cleanup: " + i + " on");
            }
            if (this.smsSwitch != null) {
                this.smsSwitch.setChecked(Profile.smsControlEnabled(this));
            }
            if (this.smsSummary != null) {
                TextView textView = this.smsSummary;
                if (Profile.smsControlEnabled(this)) {
                    str6 = "On · secret " + (Profile.smsSecretHash(this).isEmpty() ? "not set" : "set");
                } else {
                    str6 = "Off";
                }
                textView.setText(str6);
            }
            if (this.deepSummary != null) {
                String string = Prefs.get(this).getString(Prefs.KEY_BRIDGE_STATE, "");
                TextView textView2 = this.deepSummary;
                if (string == null || string.isEmpty()) {
                    string = "Bridge state unknown — open to check";
                }
                textView2.setText(string);
            }
            if (this.watchdogSummary != null) {
                this.watchdogSummary.setText(BridgeWatchdogService.stateLine(this));
            }
            if (this.helperSummary != null) {
                this.helperSummary.setText(PrivilegedHelperClient.statusLine(this));
            }
            if (this.shizukuSummary != null) {
                this.shizukuSummary.setText(ShizukuTransport.statusLine());
            }
            if (this.pairingSummary != null) {
                this.pairingSummary.setText(PairingNotifier.statusLine(this));
            }
            if (this.recentsSummary != null) {
                TextView textView3 = this.recentsSummary;
                if (RecentsKeyService.isEnabled(this)) {
                    str5 = "Accessibility on · nav recents, accessibility button and floating button open Open apps";
                } else {
                    str5 = "Accessibility off · tap to turn on App switch ring, then nav/accessibility recents work";
                }
                textView3.setText(str5);
            }
            if (this.recentsTakeoverSummary != null) {
                boolean z9 = Prefs.get(this).getBoolean(Prefs.KEY_RECENTS_TAKEOVER, true);
                String string2 = Prefs.get(this).getString(Prefs.KEY_RECENTS_LAST, "no press recorded yet");
                TextView textView4 = this.recentsTakeoverSummary;
                if (!z9) {
                    str7 = "Off";
                }
                textView4.setText(str7 + " · " + RecentsKeyService.navModeLabel(this) + (RecentsKeyService.isEnabled(this) ? "" : " · needs App switch ring accessibility on") + "\nLast press: " + string2 + "\nSamsung handles the nav-bar tap itself, so Control catches the recents window as it opens and swaps in its own surface (brief flash possible). Long-press a hardware recents key, pick System recents, or switch this off for the stock screen.");
            }
            if (this.recentsActionSummary != null) {
                this.recentsActionSummary.setText("Opens " + RecentsKeyService.actionLabel(RecentsKeyService.recentsAction(this)));
            }
            if (this.overlaySwitch != null) {
                this.overlaySwitch.setChecked(OverlayRingService.switchOn(this));
            }
            if (this.overlaySummary != null) {
                this.overlaySummary.setText(OverlayRingService.stateLine(this));
            }
            if (this.overlayDiag != null) {
                String strStatusLine2 = OverlayRingService.statusLine2(this);
                this.overlayDiag.setText(strStatusLine2);
                this.overlayDiag.setVisibility(strStatusLine2.isEmpty() ? 8 : 0);
            }
            String str8 = "Granted — the ring can open over other apps";
            if (this.overlayPermissionSummary != null) {
                TextView textView5 = this.overlayPermissionSummary;
                if (OverlayRingService.overlayGranted(this)) {
                    charSequence = "Granted — the ring can open over other apps";
                } else {
                    charSequence = "Not granted — tap to allow Control to draw over other apps";
                }
                textView5.setText(charSequence);
            }
            if (this.bridgeRestartSummary != null) {
                this.bridgeRestartSummary.setText(bridgeRestartLine());
            }
            if (this.homeMenuSummary != null) {
                TextView textView6 = this.homeMenuSummary;
                if (AssistantRole.roleHeld(this)) {
                    str4 = "On — assistant role held; tap for diagnosis if Google still opens (Circle to Search)";
                } else {
                    str4 = "Off — tap to make Home-hold open Control's menu instead of Google";
                }
                textView6.setText(str4);
            }
            if (this.adminSummary != null) {
                TextView textView7 = this.adminSummary;
                if (AdminControl.isActive(this)) {
                    str3 = "Active — LOCK locks the phone";
                } else {
                    str3 = "Not active";
                }
                textView7.setText(str3);
            }
            if (this.homeSummary != null) {
                TextView textView8 = this.homeSummary;
                if (HomeRole.isHeld(this)) {
                    str2 = "Control is your home app";
                } else {
                    str2 = "Not your home app yet — tap to set";
                }
                textView8.setText(str2);
            }
            if (this.profileSummary != null) {
                this.profileSummary.setText(Profile.displayName(this) + " · encrypted export / import");
            }
            if (this.dictSummary != null) {
                this.dictSummary.setText(DictStore.statusLine());
            }
            if (this.clockSwitch != null) {
                this.clockSwitch.setChecked(Prefs.showClock(this));
            }
            if (this.gripRingSwitch != null) {
                if (GripSensorRing.findSensor(this) != null) {
                    z6 = true;
                } else {
                    z6 = false;
                }
                this.gripRingSwitch.setEnabled(z6);
                Switch r9 = this.gripRingSwitch;
                if (z6 && GripSensorRing.enabled(this)) {
                    z7 = true;
                } else {
                    z7 = false;
                }
                r9.setChecked(z7);
            }
            if (this.gripRingSummary != null) {
                this.gripRingSummary.setText(GripSensorRing.statusLine(this));
            }
            if (this.gripDisplaySwitch != null) {
                if (GripSensorRing.findDisplaySensor(this) != null) {
                    z4 = true;
                } else {
                    z4 = false;
                }
                this.gripDisplaySwitch.setEnabled(z4);
                Switch r10 = this.gripDisplaySwitch;
                if (z4 && GripDisplayService.enabled(this)) {
                    z5 = true;
                } else {
                    z5 = false;
                }
                r10.setChecked(z5);
            }
            if (this.gripDisplaySummary != null) {
                this.gripDisplaySummary.setText(GripDisplayService.stateLine(this));
            }
            if (this.orientationDisplaySwitch != null) {
                if (OrientationDisplayService.findSensor(this) != null) {
                    z2 = true;
                } else {
                    z2 = false;
                }
                this.orientationDisplaySwitch.setEnabled(z2);
                Switch r11 = this.orientationDisplaySwitch;
                if (z2 && OrientationDisplayService.enabled(this)) {
                    z3 = true;
                } else {
                    z3 = false;
                }
                r11.setChecked(z3);
            }
            if (this.orientationDisplaySummary != null) {
                this.orientationDisplaySummary.setText(OrientationDisplayService.stateLine(this));
            }
            if (this.tiltRingSwitch != null) {
                if (TiltRing.findSensor(this) != null) {
                    z = true;
                } else {
                    z = false;
                }
                this.tiltRingSwitch.setEnabled(z);
                Switch r12 = this.tiltRingSwitch;
                if (!z || !TiltRing.enabled(this)) {
                    z8 = false;
                }
                r12.setChecked(z8);
            }
            if (this.tiltRingSummary != null) {
                this.tiltRingSummary.setText(TiltRing.statusLine(this));
            }
            if (this.ringOverAppsSwitch != null) {
                this.ringOverAppsSwitch.setChecked(OverlayRingService.ringOverAppsOn(this));
            }
            if (this.ringOverAppsSummary != null) {
                this.ringOverAppsSummary.setText(OverlayRingService.ringOverAppsStateLine(this));
            }
            if (this.ringOverAppsPermissionSummary != null) {
                TextView textView9 = this.ringOverAppsPermissionSummary;
                if (!OverlayRingService.overlayGranted(this)) {
                    str8 = "Not granted — tap to allow Control to draw over other apps";
                }
                textView9.setText(str8);
            }
            if (this.themeSummary != null) {
                this.themeSummary.setText(Ui.themeName(this) + " · " + Ui.fontLabel(this) + " · density " + Ui.displayDensity(this) + (Ui.transparentNavbar(this) ? " · transparent navbar" : ""));
            }
            if (this.quietSwitch != null) {
                this.quietSwitch.setChecked(Prefs.get(this).getBoolean(Prefs.KEY_QUIET_ALL, false));
            }
            if (this.jsSwitch != null) {
                this.jsSwitch.setChecked(Prefs.jsOn(this));
            }
            if (this.saverSwitch != null) {
                this.saverSwitch.setChecked(PowerSaver.isActive(this));
            }
            if (this.saverSummary != null) {
                int iBatteryPercent = PowerSaver.batteryPercent(this);
                TextView textView10 = this.saverSummary;
                if (PowerSaver.isActive(this)) {
                    str = "On · bottom 20% only";
                } else {
                    str = "Off" + (iBatteryPercent >= 0 ? " · battery " + iBatteryPercent + "%" : "");
                }
                textView10.setText(str);
            }
            if (this.saverAutoSwitch != null) {
                this.saverAutoSwitch.setChecked(PowerSaver.autoOn(this));
            }
            if (this.saverAutoSummary != null) {
                this.saverAutoSummary.setText(PowerSaver.autoOn(this) ? "On at 5% · charging exits" : "Off");
            }
            if (this.suspendSummary != null) {
                this.suspendSummary.setText(PowerSuspension.statusLine(this));
            }
            if (this.residentSwitch != null) {
                this.residentSwitch.setChecked(ResidentService.enabled(this));
            }
            if (this.residentSummary != null) {
                this.residentSummary.setText(ResidentService.statusLine(this));
            }
            Iterator<List<TextView>> it = this.headerSummaries.values().iterator();
            while (it.hasNext()) {
                for (TextView textView11 : it.next()) {
                    CharSequence text = textView11.getText();
                    textView11.setVisibility((text == null || text.length() <= 0) ? 8 : 0);
                }
            }
            if (this.view3dSwitch != null) {
                this.view3dSwitch.setChecked(this.view3d);
            }
            if (this.view3dSummary != null) {
                this.view3dSummary.setText(this.view3d ? "On · side half-ring" : "Off · flat 2D list");
            }
        } finally {
            this.syncingSwitches = false;
        }
    }

    private String connectionsLine() {
        StringBuilder sb = new StringBuilder();
        try {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService("wifi");
            if (wifiManager != null) {
                if (!wifiManager.isWifiEnabled()) {
                    sb.append("Wi-Fi off");
                } else {
                    WifiInfo connectionInfo = wifiManager.getConnectionInfo();
                    String ssid = connectionInfo == null ? null : connectionInfo.getSSID();
                    if (ssid == null || ssid.isEmpty() || "<unknown ssid>".equals(ssid)) {
                        sb.append("Wi-Fi on");
                    } else {
                        sb.append(ssid.replace("\"", ""));
                    }
                }
            }
        } catch (Exception e) {
        }
        try {
            BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
            if (defaultAdapter != null) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(defaultAdapter.isEnabled() ? "BT on" : "BT off");
            }
        } catch (Exception e2) {
        }
        boolean z = Prefs.get(this).getBoolean(Prefs.KEY_FILTER_ON, false);
        if (sb.length() > 0) {
            sb.append(" · ");
        }
        sb.append(z ? "filter on" : "filter off");
        return sb.toString();
    }

    private boolean listenerEnabled() {
        String string = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (string == null) {
            return false;
        }
        return string.contains(new ComponentName(this, (Class<?>) NotificationHoldService.class).flattenToString()) || string.contains(getPackageName());
    }

    private boolean assistantRoleHeld() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager roleManager = (RoleManager) getSystemService(RoleManager.class);
                return roleManager != null && roleManager.isRoleHeld("android.app.role.ASSISTANT");
            }
            String string = Settings.Secure.getString(getContentResolver(), "voice_interaction_service");
            return string != null && string.contains(getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestAssistantRole() {
        String str;
        final boolean zRoleHeld = AssistantRole.roleHeld(this);
        final boolean zGoogleAssistantDisabled = AssistantRole.googleAssistantDisabled(this);
        AlertDialog.Builder neutralButton = Ui.dialogBuilder(this).setTitle("Home button menu").setMessage(AssistantRole.statusLine(this)).setPositiveButton(zRoleHeld ? "Role held ✓" : "Make Control assistant", new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                SettingsActivity.this.lambda$requestAssistantRole$88(zRoleHeld, dialogInterface, i);
            }
        }).setNeutralButton("Digital assistant settings", new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                SettingsActivity.this.lambda$requestAssistantRole$89(dialogInterface, i);
            }
        });
        if (zGoogleAssistantDisabled) {
            str = "Re-enable Google assistant";
        } else {
            str = "Disable Google assistant";
        }
        neutralButton.setNegativeButton(str, new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda2
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                SettingsActivity.this.lambda$requestAssistantRole$92(zGoogleAssistantDisabled, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$requestAssistantRole$88(boolean z, DialogInterface dialogInterface, int i) {
        if (!z) {
            requestAssistantRoleNow();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$requestAssistantRole$89(DialogInterface dialogInterface, int i) {
        openDefaultAppsSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$requestAssistantRole$92(final boolean z, DialogInterface dialogInterface, int i) {
        String str;
        if (z) {
            str = "Re-enabling Google assistant…";
        } else {
            str = "Disabling Google assistant…";
        }
        Toast.makeText(this, str, 0).show();
        new Thread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$requestAssistantRole$91(z);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$requestAssistantRole$91(boolean z) {
        final String googleAssistantEnabled = AssistantRole.setGoogleAssistantEnabled(this, z);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$requestAssistantRole$90(googleAssistantEnabled);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$requestAssistantRole$90(String str) {
        Toast.makeText(this, str, 1).show();
        refreshSummaries();
    }

    private void requestAssistantRoleNow() {
        try {
            RoleManager roleManager = (RoleManager) getSystemService(RoleManager.class);
            if (roleManager != null && roleManager.isRoleAvailable("android.app.role.ASSISTANT") && !roleManager.isRoleHeld("android.app.role.ASSISTANT")) {
                startActivityForResult(roleManager.createRequestRoleIntent("android.app.role.ASSISTANT"), 1951);
                return;
            }
        } catch (Exception e) {
        }
        openDefaultAppsSettings();
    }

    private void openDefaultAppsSettings() {
        try {
            startActivity(new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"));
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Apps → Default apps → Digital assistant app → Control. Circle to Search: Settings → Display → Navigation bar → off.", 1).show();
        }
    }

    private String bridgeRestartLine() {
        switch (OverlayRingService.lastBridgeState) {
            case STALE:
                return "Bridge is running an old version (" + BridgeGate.versionName(OverlayRingService.lastBridgeVersion) + ") — tap to restart it with the current code";
            case CURRENT:
                return "Bridge is current (" + BridgeGate.versionName(OverlayRingService.lastBridgeVersion) + ") — no restart needed";
            case NOT_RUNNING:
                return "Bridge is not running — tap to start it";
            default:
                return "Checking the bridge…";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restartBridgeForHoldAnywhere() {
        if (this.bridgeRestartSummary != null) {
            this.bridgeRestartSummary.setText("Restarting the bridge…");
        }
        Toast.makeText(this, "Restarting the bridge…", 0).show();
        AdbStarter.restartStaleBridge(this, new AnonymousClass4());
    }

    /* JADX INFO: renamed from: app.control.launcher.SettingsActivity$4, reason: invalid class name */
    class AnonymousClass4 implements AdbStarter.Callback {
        AnonymousClass4() {
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onStatus(String str) {
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onDone(boolean z, final String str) {
            SettingsActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsActivity$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass4.this.lambda$onDone$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$0(String str) {
            Toast.makeText(SettingsActivity.this, str, 1).show();
            SettingsActivity settingsActivity = SettingsActivity.this;
            final SettingsActivity settingsActivity2 = SettingsActivity.this;
            OverlayRingService.reconcile(settingsActivity, new Runnable() { // from class: app.control.launcher.SettingsActivity$4$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    settingsActivity2.refreshSummariesIfAlive();
                }
            });
            SettingsActivity.this.refreshSummaries();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startHelperFromSettings() {
        if (this.helperSummary != null) {
            this.helperSummary.setText("Starting the privileged helper…");
        }
        new Thread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda105
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$startHelperFromSettings$94();
            }
        }, "settings-start-helper").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startHelperFromSettings$94() {
        final PrivilegedHelperClient.Result resultStartHelper = BridgeControl.startHelper(this, BridgeControl.ORIGIN_UI);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda103
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$startHelperFromSettings$93(resultStartHelper);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startHelperFromSettings$93(PrivilegedHelperClient.Result result) {
        Toast.makeText(this, result.message, 1).show();
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void shizukuFromSettings() {
        if (!ShizukuTransport.permissionGranted()) {
            Toast.makeText(this, ShizukuTransport.requestPermission(), 1).show();
            refreshSummaries();
        } else {
            if (this.shizukuSummary != null) {
                this.shizukuSummary.setText("Binding Shizuku user service…");
            }
            new Thread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda15
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsActivity.this.lambda$shizukuFromSettings$96();
                }
            }, "settings-shizuku-bind").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shizukuFromSettings$96() {
        final PrivilegedHelperClient.Result resultEnsureBound = ShizukuTransport.ensureBound(this);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$shizukuFromSettings$95(resultEnsureBound);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shizukuFromSettings$95(PrivilegedHelperClient.Result result) {
        Toast.makeText(this, result.message, 1).show();
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshSummariesIfAlive() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        refreshSummaries();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void confirmStopBridge() {
        Ui.dialogBuilder(this).setTitle("Turn off deep control?").setMessage("This asks Control's shell bridge to stop itself. Deep view and governed controls stop until you start the bridge again (and it always stops at reboot). The hold-anywhere menu stops too. Base Activity view keeps working.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Turn off", new DialogInterface.OnClickListener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda10
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                SettingsActivity.this.lambda$confirmStopBridge$99(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmStopBridge$99(DialogInterface dialogInterface, int i) {
        new Thread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda104
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$confirmStopBridge$98();
            }
        }, "hub-bridge-stop").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmStopBridge$98() {
        final ShellBridgeClient.Response responseStopBridge = BridgeControl.stopBridge(this, BridgeControl.ORIGIN_UI);
        Prefs.get(this).edit().putBoolean(Prefs.KEY_DEEP_VIEW_ON, false).apply();
        BridgeWatchdogService.reconcile(this);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda100
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$confirmStopBridge$97(responseStopBridge);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmStopBridge$97(ShellBridgeClient.Response response) {
        Toast.makeText(this, response.ok ? "Deep control is off." : "The bridge was not running, so deep control is already off.", 1).show();
        OverlayRingService.reconcile(this, new SettingsActivity$$ExternalSyntheticLambda7(this));
        refreshSummaries();
    }

    private void requestSmsPermissionsIfNeeded() {
        ArrayList arrayList = new ArrayList();
        if (checkSelfPermission("android.permission.RECEIVE_SMS") != 0) {
            arrayList.add("android.permission.RECEIVE_SMS");
        }
        if (checkSelfPermission("android.permission.SEND_SMS") != 0) {
            arrayList.add("android.permission.SEND_SMS");
        }
        if (checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0) {
            arrayList.add("android.permission.ACCESS_FINE_LOCATION");
        }
        if (!arrayList.isEmpty()) {
            requestPermissions((String[]) arrayList.toArray(new String[0]), REQ_SMS);
        }
    }

    @Override // android.app.Activity
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        if (this.openHeader != null) {
            bundle.putString("openCategory", this.headerTitles.get(this.openHeader));
        }
        bundle.putString("searchQuery", this.currentQuery);
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        String str;
        super.onActivityResult(i, i2, intent);
        if (i == REQ_VPN) {
            SettingsFilterActivity.onVpnResult(this, i2, new SettingsActivity$$ExternalSyntheticLambda4(this));
        }
        if (i == 1951) {
            refreshSummaries();
            if (AssistantRole.roleHeld(this)) {
                str = "Control is the default assistant — Home-hold opens Control";
            } else {
                str = "Assistant role still not held — see Home button menu diagnosis";
            }
            Toast.makeText(this, str, 1).show();
        }
        if (i == 7100) {
            refreshSummaries();
            applyFilter(this.currentQuery);
        }
        try {
            if (this.connPanel != null) {
                this.connPanel.onActivityResultPanel(i, i2, intent);
            }
            if (this.themesPanel != null) {
                this.themesPanel.onActivityResultPanel(i, i2, intent);
            }
        } catch (Throwable th) {
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        try {
            if (this.connPanel != null) {
                this.connPanel.onRequestPermissionsResultPanel(i);
            }
        } catch (Throwable th) {
        }
    }

    private void refreshProfileCard() {
        String str;
        try {
            String strDisplayName = Profile.displayName(this);
            if (this.profileName != null) {
                this.profileName.setText(strDisplayName);
            }
            CardDetails cardDetails = Profile.cardDetails(this);
            Bitmap bitmapDecode = AvatarImages.decode(cardDetails.avatarB64);
            int i = 8;
            if (this.profileAvatar != null) {
                this.profileAvatar.setImageBitmap(bitmapDecode);
                this.profileAvatar.setVisibility(bitmapDecode == null ? 8 : 0);
            }
            if (this.profileInitials != null) {
                this.profileInitials.setText(AvatarImages.initials(strDisplayName));
                this.profileInitials.setVisibility(bitmapDecode == null ? 0 : 8);
            }
            if (this.profileDetails != null) {
                if (!cardDetails.websites.isEmpty()) {
                    str = cardDetails.websites.get(0);
                } else {
                    str = cardDetails.notes;
                }
                this.profileDetails.setText(str);
                TextView textView = this.profileDetails;
                if (!str.isEmpty()) {
                    i = 0;
                }
                textView.setVisibility(i);
            }
        } catch (Throwable th) {
        }
    }

    private void startGripDiagnostic() {
        if (this.gripDiagnostic == null) {
            this.gripDiagnostic = new GripSensorRing.Controller(this, null, new Consumer() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda110
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    SettingsActivity.this.lambda$startGripDiagnostic$100((String) obj);
                }
            });
        }
        this.gripDiagnostic.start(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startGripDiagnostic$100(String str) {
        if (this.gripRingSummary != null) {
            this.gripRingSummary.setText(str);
            this.gripRingSummary.setVisibility(0);
        }
    }

    private void startOrientationDiagnostic() {
        SensorManager sensorManager;
        try {
            Sensor sensorFindSensor = OrientationDisplayService.findSensor(this);
            if (sensorFindSensor == null || (sensorManager = (SensorManager) getSystemService(SensorManager.class)) == null) {
                return;
            }
            if (this.orientationDiagnostic == null) {
                this.orientationDiagnostic = new SensorEventListener() { // from class: app.control.launcher.SettingsActivity.5
                    @Override // android.hardware.SensorEventListener
                    public void onSensorChanged(SensorEvent sensorEvent) {
                        long jElapsedRealtime = SystemClock.elapsedRealtime();
                        if (jElapsedRealtime - SettingsActivity.this.orientationDiagnosticAtMs < 250) {
                            return;
                        }
                        SettingsActivity.this.orientationDiagnosticAtMs = jElapsedRealtime;
                        SettingsActivity.this.orientationDiagnosticFace = OrientationDisplayService.classify(sensorEvent.values, SettingsActivity.this.orientationDiagnosticFace);
                        if (SettingsActivity.this.orientationDisplaySummary != null) {
                            SettingsActivity.this.orientationDisplaySummary.setText(OrientationDisplayService.stateLine(SettingsActivity.this) + "\nLive now: " + OrientationDisplayService.faceName(SettingsActivity.this.orientationDiagnosticFace) + String.format(Locale.US, " (z=%.1f)", Float.valueOf(sensorEvent.values[2])));
                            SettingsActivity.this.orientationDisplaySummary.setVisibility(0);
                        }
                    }

                    @Override // android.hardware.SensorEventListener
                    public void onAccuracyChanged(Sensor sensor, int i) {
                    }
                };
            }
            sensorManager.registerListener(this.orientationDiagnostic, sensorFindSensor, 2);
        } catch (Throwable th) {
        }
    }

    private void stopOrientationDiagnostic() {
        try {
            SensorManager sensorManager = (SensorManager) getSystemService(SensorManager.class);
            if (sensorManager != null && this.orientationDiagnostic != null) {
                sensorManager.unregisterListener(this.orientationDiagnostic);
            }
        } catch (Throwable th) {
        }
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        if (this.view3d && RingVolumeKeys.dispatch(keyEvent, "settings")) {
            return true;
        }
        return super.dispatchKeyEvent(keyEvent);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        OverlayRingService.reconcile(this, new SettingsActivity$$ExternalSyntheticLambda7(this));
        BridgeWatchdogService.kick(this);
        PrivilegedHelperClient.ensureAutoStarted(this, BridgeControl.ORIGIN_UI, true, new Runnable() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                SettingsActivity.this.lambda$onResume$101();
            }
        });
        try {
            if (this.backgroundView != null) {
                this.backgroundView.refresh();
            }
        } catch (Throwable th) {
        }
        refreshSummaries();
        refreshProfileCard();
        applyFilter(this.currentQuery);
        startGripDiagnostic();
        startOrientationDiagnostic();
        UpdateManager.setListener(new UpdateManager.Listener() { // from class: app.control.launcher.SettingsActivity$$ExternalSyntheticLambda9
            @Override // app.control.launcher.UpdateManager.Listener
            public final void onLine(String str) {
                SettingsActivity.this.lambda$onResume$102(str);
            }
        });
        UpdateManager.refreshRow(this);
        try {
            if (this.connPanel != null) {
                this.connPanel.onResumePanel();
            }
            if (this.filterPanel != null) {
                this.filterPanel.refreshStatuses();
            }
            if (this.themesPanel != null) {
                this.themesPanel.onResumePanel();
            }
        } catch (Throwable th2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onResume$101() {
        runOnUiThread(new SettingsActivity$$ExternalSyntheticLambda7(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onResume$102(String str) {
        if (this.updateSummary != null) {
            this.updateSummary.setText(str);
        }
        if (this.updateWhale != null) {
            UpdateManager.WhaleState whaleState = UpdateManager.whaleState(this);
            this.updateWhale.setState(whaleState.mode, whaleState.progress, whaleState.label);
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        if (this.gripDiagnostic != null) {
            this.gripDiagnostic.stop();
        }
        stopOrientationDiagnostic();
        try {
            if (this.connPanel != null) {
                this.connPanel.onPausePanel();
            }
        } catch (Throwable th) {
        }
        UpdateManager.setListener(null);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.gripDiagnostic != null) {
            this.gripDiagnostic.stop();
        }
        stopOrientationDiagnostic();
        if (this.sharePanel != null) {
            this.sharePanel.closePanel();
        }
        super.onDestroy();
    }

    @Override // app.control.launcher.ThemedActivity
    protected Rect submenuEmbedBounds() {
        try {
            View view = this.view3d ? this.cardHost : this.listScroll;
            if (view != null && view.getWidth() > 0 && view.getHeight() > 0) {
                int[] iArr = new int[2];
                view.getLocationOnScreen(iArr);
                return new Rect(iArr[0], iArr[1], iArr[0] + view.getWidth(), iArr[1] + view.getHeight());
            }
        } catch (Throwable th) {
        }
        return InstalledApps.settingsSubmenuRect(this);
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.openHeader == this.shareHeader && this.sharePanel != null && this.sharePanel.handleBack()) {
            return;
        }
        if (this.openHeader != null) {
            backToMainSettings();
        } else {
            super.onBackPressed();
        }
    }
}
