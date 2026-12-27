/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.function.Function;
import java.util.function.Supplier;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

public class PowerEfficiencyActivity extends ThemedActivity {
    private TextView readout;
    private boolean refreshing;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        PowerEfficiency.scheduleJob(this);
        PowerEfficiency.recordSample(this);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewText = Ui.text(this, "Power efficiency", 24.0f, Ui.TEXT);
        Ui.display(textViewText);
        linearLayoutColumn.addView(textViewText);
        linearLayoutColumn.addView(Ui.body(this, "Whole-phone controls, biggest impact first. Every toggle is off until you turn it on, reversible in one tap, and audit-logged. Flip one at a time and watch the screen-off drain rate below to see what actually helps on this phone."));
        this.readout = Ui.text(this, "", 14.0f, Ui.TEXT);
        this.readout.setTextIsSelectable(true);
        this.readout.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.3f);
        this.readout.setPadding(0, Ui.dp(this, 12.0f), 0, Ui.dp(this, 12.0f));
        linearLayoutColumn.addView(this.readout);
        linearLayoutColumn.addView(Ui.section(this, "Screen refresh rate"));
        linearLayoutColumn.addView(Ui.body(this, "Your panel runs up to 90Hz. Capping at 60Hz is one of the biggest display savings — scrolling feels slightly less smooth. Adaptive keeps 90Hz while things move and drops toward 60Hz when still. Full restores your original settings. Writes go through the bridge and are read back verified; the live rate above shows what the panel is actually doing right now."));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(modeButton("Cap 60Hz", PowerEfficiency.REFRESH_CAP60));
        linearLayoutRow.addView(modeButton("Adaptive", PowerEfficiency.REFRESH_ADAPTIVE));
        linearLayoutRow.addView(modeButton("Full 90Hz", PowerEfficiency.REFRESH_FULL));
        linearLayoutColumn.addView(linearLayoutRow);
        linearLayoutColumn.addView(Ui.section(this, "Display"));
        addToggle(linearLayoutColumn, "Always-on display off", "Kills the always-on clock — a steady overnight drain on AMOLED. Wake the phone to see time.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda0
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$0();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda11
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$1((Boolean) obj);
            }
        }, null);
        addToggle(linearLayoutColumn, "Screen timeout 30 seconds", "Screen turns itself off sooner when left alone.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda17
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$2();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda18
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$3((Boolean) obj);
            }
        }, null);
        addToggle(linearLayoutColumn, "Adaptive brightness", "Brightness follows ambient light instead of sitting high indoors.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda19
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$4();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda20
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$5((Boolean) obj);
            }
        }, null);
        addToggle(linearLayoutColumn, "Enforce dark theme", "System-wide night mode. Dark pixels on AMOLED use near-zero power.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda21
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$6();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda22
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$7((Boolean) obj);
            }
        }, null);
        linearLayoutColumn.addView(Ui.section(this, "Background apps"));
        addToggle(linearLayoutColumn, "Restrict idle apps (7+ days unused)", "Apps you have not opened in a week go to the RESTRICTED standby bucket with background data off. They still open normally; their notifications may arrive late. Favorites, dialer, SMS, keyboard, alarms and your allowlist are never touched. Restore button below undoes all of it. Needs usage access to know what is idle.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda23
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$8();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda24
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$9((Boolean) obj);
            }
        }, null);
        Button button = Ui.button(this, "Restore all restricted apps", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                PowerEfficiencyActivity.this.lambda$onCreate$11(view);
            }
        });
        linearLayoutColumn.addView(button);
        addToggle(linearLayoutColumn, "Screen-off cleanup", "While the screen is off, force-stop user apps idle over an hour (checked hourly). Stricter than Energy management; reopening an app is a cold start. Protected apps exempt.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda2
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$12();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda3
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$13((Boolean) obj);
            }
        }, null);
        linearLayoutColumn.addView(Ui.section(this, "Radios, location, sync"));
        addToggle(linearLayoutColumn, "Throttle Wi-Fi/Bluetooth scanning", "Stops always-on location scanning by Wi-Fi and Bluetooth. Some location features get less precise indoors.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda4
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$14();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda5
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$15((Boolean) obj);
            }
        }, null);
        addToggle(linearLayoutColumn, "Location battery-saving mode", "Network location instead of GPS. Maps and navigation get slower/less precise fixes.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda6
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$16();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda7
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$17((Boolean) obj);
            }
        }, null);
        addToggle(linearLayoutColumn, "NFC off", "Tap-to-pay and tag reads pause until restored.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda8
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$18();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda9
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$19((Boolean) obj);
            }
        }, null);
        addToggle(linearLayoutColumn, "Master sync off", "Mail/contacts/calendar sync only when you open the app. New mail waits.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda10
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$20();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda12
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$21((Boolean) obj);
            }
        }, null);
        addToggle(linearLayoutColumn, "Airplane mode 23:00–06:00", "Radios fully off overnight — the single biggest overnight saving, but calls, texts and data are OFF until 06:00. Alarms still ring. Turning this toggle off restores radios immediately.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda13
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$22();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda14
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$23((Boolean) obj);
            }
        }, "Calls, texts and data will be OFF every night 23:00–06:00. Alarms still ring. Turn on?");
        linearLayoutColumn.addView(Ui.section(this, "Measure it"));
        addToggle(linearLayoutColumn, "Track battery drain", "Records percent/charging/screen every ~15 minutes so the screen-off %/hour above is real. Measurement only; negligible cost.", new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda15
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$24();
            }
        }, new Function() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda16
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return PowerEfficiencyActivity.this.lambda$onCreate$25((Boolean) obj);
            }
        }, null);
        linearLayoutColumn.addView(Ui.body(this, "Before/after: note tonight's screen-off rate, flip ONE toggle, compare tomorrow night. Two or three nights each beats guessing."));
        linearLayoutColumn.addView(Ui.section(this, "What cannot be done here"));
        linearLayoutColumn.addView(Ui.body(this, "Device owner + shell cannot set the CPU governor, undervolt, cap CPU frequency, or force LTE-only over 5G — those need root or a privileged telephony app, and this phone's bootloader is locked. 5G→LTE can be set by hand in system Settings → Connections → Mobile networks → Network mode, and it does save power where 5G signal is weak. UWB has no app road at all. Everything above is the real, reachable surface."));
        linearLayoutColumn.addView(Ui.settingsBackButton(this));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        refreshReadout();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$0() {
        return Boolean.valueOf(PowerEfficiency.aodOff(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$1(Boolean bool) {
        return PowerEfficiency.setAodOff(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$2() {
        return Boolean.valueOf(PowerEfficiency.timeout30(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$3(Boolean bool) {
        return PowerEfficiency.setTimeout30(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$4() {
        return Boolean.valueOf(PowerEfficiency.adaptiveBrightness(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$5(Boolean bool) {
        return PowerEfficiency.setAdaptiveBrightness(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$6() {
        return Boolean.valueOf(PowerEfficiency.darkEnforce(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$7(Boolean bool) {
        return PowerEfficiency.setDarkEnforce(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$8() {
        return Boolean.valueOf(PowerEfficiency.idleRestrict(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$9(Boolean bool) {
        PowerEfficiency.setIdleRestrict(this, bool.booleanValue());
        return bool.booleanValue() ? "Restricting idle apps in background…" : "Idle restriction off (already-restricted apps stay until restored below)";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(View view) {
        runAsync(new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda25
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$onCreate$10();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$10() {
        return PowerEfficiency.restoreRestricted(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$12() {
        return Boolean.valueOf(PowerEfficiency.screenOffClean(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$13(Boolean bool) {
        PowerEfficiency.setScreenOffClean(this, bool.booleanValue());
        return "Screen-off cleanup " + (bool.booleanValue() ? BooleanUtils.ON : "off");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$14() {
        return Boolean.valueOf(PowerEfficiency.scanThrottle(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$15(Boolean bool) {
        return PowerEfficiency.setScanThrottle(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$16() {
        return Boolean.valueOf(PowerEfficiency.locationSaver(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$17(Boolean bool) {
        return PowerEfficiency.setLocationSaver(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$18() {
        return Boolean.valueOf(PowerEfficiency.nfcOff(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$19(Boolean bool) {
        return PowerEfficiency.setNfcOff(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$20() {
        return Boolean.valueOf(PowerEfficiency.syncOff(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$21(Boolean bool) {
        return PowerEfficiency.setSyncOff(this, bool.booleanValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$22() {
        return Boolean.valueOf(PowerEfficiency.airplaneSched(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$23(Boolean bool) {
        PowerEfficiency.setAirplaneSched(this, bool.booleanValue());
        return "Airplane schedule " + (bool.booleanValue() ? BooleanUtils.ON : "off");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$24() {
        return Boolean.valueOf(PowerEfficiency.drainTrack(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$25(Boolean bool) {
        PowerEfficiency.setDrainTrack(this, bool.booleanValue());
        return "Drain tracking " + (bool.booleanValue() ? BooleanUtils.ON : "off");
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        refreshReadout();
    }

    private Button modeButton(String str, final String str2) {
        Button button = Ui.button(this, str, false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                PowerEfficiencyActivity.this.lambda$modeButton$27(str2, view);
            }
        });
        return button;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$modeButton$27(final String str, View view) {
        runAsync(new Supplier() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda30
            @Override // java.util.function.Supplier
            public final Object get() {
                return PowerEfficiencyActivity.this.lambda$modeButton$26(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$modeButton$26(String str) {
        return PowerEfficiency.applyRefreshMode(this, str);
    }

    private void addToggle(LinearLayout linearLayout, final String str, String str2, final Supplier<Boolean> supplier, final Function<Boolean, String> function, final String str3) {
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, str, 15.0f, Ui.TEXT);
        textViewText.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(textViewText);
        final Switch r9 = new Switch(this);
        linearLayoutRow.addView(r9);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this));
        linearLayout.addView(Ui.body(this, str2));
        this.refreshing = true;
        try {
            r9.setChecked(supplier.get().booleanValue());
        } catch (Throwable th) {
            r9.setChecked(false);
        }
        this.refreshing = false;
        r9.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda31
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                PowerEfficiencyActivity.this.lambda$addToggle$29(str3, r9, str, supplier, function, compoundButton, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addToggle$29(String str, final Switch r2, String str2, final Supplier supplier, final Function function, CompoundButton compoundButton, boolean z) {
        if (this.refreshing) {
            return;
        }
        if (z && str != null) {
            this.refreshing = true;
            r2.setChecked(false);
            this.refreshing = false;
            Ui.dialogBuilder(this).setTitle(str2).setMessage(str).setPositiveButton("Turn on", new DialogInterface.OnClickListener() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda27
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    PowerEfficiencyActivity.this.lambda$addToggle$28(r2, supplier, function, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
            return;
        }
        applyToggle(r2, z, supplier, function);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addToggle$28(Switch r1, Supplier supplier, Function function, DialogInterface dialogInterface, int i) {
        applyToggle(r1, true, supplier, function);
    }

    private void applyToggle(final Switch r9, final boolean z, final Supplier<Boolean> supplier, final Function<Boolean, String> function) {
        r9.setEnabled(false);
        new Thread(new Runnable() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda28
            @Override // java.lang.Runnable
            public final void run() {
                PowerEfficiencyActivity.this.lambda$applyToggle$31(function, z, r9, supplier);
            }
        }, "power-efficiency-ui").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyToggle$31(Function function, final boolean z, final Switch r10, final Supplier supplier) {
        String strTmp; // M2: blank final assigned in try+catch is rejected; temp + final capture copy
        try {
            strTmp = (String) function.apply(Boolean.valueOf(z));
        } catch (Throwable th) {
            strTmp = "Failed: " + th.getMessage();
        }
        final String str = strTmp;
        this.ui.post(new Runnable() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda26
            @Override // java.lang.Runnable
            public final void run() {
                PowerEfficiencyActivity.this.lambda$applyToggle$30(r10, supplier, z, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyToggle$30(Switch r2, Supplier supplier, boolean z, String str) {
        this.refreshing = true;
        try {
            r2.setChecked(((Boolean) supplier.get()).booleanValue());
        } catch (Throwable th) {
            r2.setChecked(!z);
        }
        this.refreshing = false;
        r2.setEnabled(true);
        toast(str);
        refreshReadout();
    }

    private void runAsync(final Supplier<String> supplier) {
        new Thread(new Runnable() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda29
            @Override // java.lang.Runnable
            public final void run() {
                PowerEfficiencyActivity.this.lambda$runAsync$33(supplier);
            }
        }, "power-efficiency-ui").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsync$33(Supplier supplier) {
        String strTmp; // M2: blank final assigned in try+catch is rejected; temp + final capture copy
        try {
            strTmp = (String) supplier.get();
        } catch (Throwable th) {
            strTmp = "Failed: " + th.getMessage();
        }
        final String str = strTmp;
        this.ui.post(new Runnable() { // from class: app.control.launcher.PowerEfficiencyActivity$$ExternalSyntheticLambda33
            @Override // java.lang.Runnable
            public final void run() {
                PowerEfficiencyActivity.this.lambda$runAsync$32(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsync$32(String str) {
        toast(str);
        refreshReadout();
    }

    private void toast(String str) {
        if (str != null && !str.isEmpty()) {
            Toast.makeText(this, str, 1).show();
        }
    }

    private void refreshReadout() {
        if (this.readout == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(PowerEfficiency.displayLine(this));
        sb.append("\nRefresh mode: ").append(PowerEfficiency.refreshMode(this));
        sb.append("\n\n").append(PowerEfficiency.drainLine(this));
        String strDrainSparkline = PowerEfficiency.drainSparkline(this);
        if (!strDrainSparkline.isEmpty()) {
            sb.append(StringUtils.LF).append(strDrainSparkline);
        }
        sb.append("\n\n").append(PowerEfficiency.thermalLine(this));
        sb.append("\nIdle-restricted apps: ").append(PowerEfficiency.restrictedPkgs(this).size());
        String string = PowerEfficiency.lastResult;
        if (string == null || string.isEmpty()) {
            string = Prefs.get(this).getString(PowerEfficiency.K_LAST_RESULT, "");
        }
        if (string != null && !string.isEmpty()) {
            sb.append("\nLast action: ").append(string);
        }
        this.readout.setText(sb.toString());
    }
}
