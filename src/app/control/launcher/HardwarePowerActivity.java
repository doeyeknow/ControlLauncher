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
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

public class HardwarePowerActivity extends ThemedActivity {
    private LinearLayout inventoryBox;
    private TextView readout;
    private boolean refreshing;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewText = Ui.text(this, "Hardware power", 24.0f, Ui.TEXT);
        Ui.display(textViewText);
        linearLayoutColumn.addView(textViewText);
        linearLayoutColumn.addView(Ui.body(this, "Every sensor and subsystem, what it costs where Android reports it, and whether its disable road actually works on this phone (learned each time a road is tried)."));
        this.readout = Ui.text(this, "", 14.0f, Ui.TEXT);
        this.readout.setTextIsSelectable(true);
        this.readout.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.3f);
        this.readout.setPadding(0, Ui.dp(this, 12.0f), 0, Ui.dp(this, 12.0f));
        linearLayoutColumn.addView(this.readout);
        linearLayoutColumn.addView(Ui.section(this, "Shutdown profiles"));
        linearLayoutColumn.addView(Ui.body(this, "Balanced: scan throttle, adaptive brightness, adaptive refresh.\nSaver: + 60Hz cap, always-on display off, sync off, location battery-saving, NFC off, idle apps restricted.\nExtreme shutdown: + dark theme, 30s timeout, Wi-Fi/Bluetooth/mobile data off, cameras disabled, background apps suspended. Cellular voice and texts stay registered. Applying snapshots everything it touches; restore puts it all back exactly. A reboot also restores — never trapped."));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(profileButton("Balanced", HardwarePower.PROFILE_BALANCED, null));
        linearLayoutRow.addView(profileButton("Saver", HardwarePower.PROFILE_SAVER, null));
        linearLayoutRow.addView(profileButton("Extreme", HardwarePower.PROFILE_EXTREME, "Extreme shutdown turns off Wi-Fi, Bluetooth, mobile data and cameras, and suspends background apps. Calls and texts still work. Restore-all undoes it in one tap."));
        linearLayoutColumn.addView(linearLayoutRow);
        Button button = Ui.button(this, "Restore all (one tap)", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HardwarePowerActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button);
        addToggle(linearLayoutColumn, "Extreme keeps mobile data", "On: Extreme leaves mobile data up (messages and walkie keep flowing, less saving). Off: data shut down with everything else.", new Supplier() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda7
            @Override // java.util.function.Supplier
            public final Object get() {
                return HardwarePowerActivity.this.lambda$onCreate$2();
            }
        }, new Function() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda8
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return HardwarePowerActivity.this.lambda$onCreate$3((Boolean) obj);
            }
        });
        linearLayoutColumn.addView(Ui.section(this, "Automatic trigger"));
        linearLayoutColumn.addView(Ui.body(this, "Manual: profiles only when you tap. Screen-off: chosen profile applies when the screen goes off, restores on wake. Low battery: applies at 15%, restores on charge or above 25%."));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        linearLayoutRow2.addView(triggerButton("Manual", "manual"));
        linearLayoutRow2.addView(triggerButton("Screen-off", HardwarePower.TRIGGER_SCREEN_OFF));
        linearLayoutRow2.addView(triggerButton("Low battery", HardwarePower.TRIGGER_LOW_BATTERY));
        linearLayoutColumn.addView(linearLayoutRow2);
        LinearLayout linearLayoutRow3 = Ui.row(this);
        linearLayoutRow3.addView(Ui.body(this, "Trigger applies: "));
        linearLayoutRow3.addView(triggerProfileButton("Balanced", HardwarePower.PROFILE_BALANCED));
        linearLayoutRow3.addView(triggerProfileButton("Saver", HardwarePower.PROFILE_SAVER));
        linearLayoutRow3.addView(triggerProfileButton("Extreme", HardwarePower.PROFILE_EXTREME));
        linearLayoutColumn.addView(linearLayoutRow3);
        linearLayoutColumn.addView(Ui.section(this, "Hardware inventory"));
        this.inventoryBox = Ui.column(this);
        linearLayoutColumn.addView(this.inventoryBox);
        linearLayoutColumn.addView(Ui.section(this, "Sensors"));
        linearLayoutColumn.addView(Ui.body(this, "Reported mA is Android's own figure for the sensor while active. Control gates its own listeners (grip, orientation, live view); disabling a sensor system-wide for every app needs root, stated per sensor."));
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn.addView(linearLayoutColumn2);
        buildSensors(linearLayoutColumn2);
        linearLayoutColumn.addView(Ui.settingsBackButton(this));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        runAsync(new Supplier() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda3
            @Override // java.util.function.Supplier
            public final Object get() {
                return HardwarePowerActivity.this.lambda$onCreate$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$0() {
        return HardwarePower.restoreProfile(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onCreate$2() {
        return Boolean.valueOf(HardwarePower.extremeKeepData(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$onCreate$3(Boolean bool) {
        HardwarePower.setExtremeKeepData(this, bool.booleanValue());
        return "Extreme keep-data " + (bool.booleanValue() ? BooleanUtils.ON : "off");
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private Button profileButton(final String str, final String str2, final String str3) {
        Button button = Ui.button(this, str, false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HardwarePowerActivity.this.lambda$profileButton$7(str3, str, str2, view);
            }
        });
        return button;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$profileButton$7(String str, String str2, final String str3, View view) {
        if (str != null) {
            Ui.dialogBuilder(this).setTitle(str2 + " shutdown").setMessage(str).setPositiveButton("Apply", new DialogInterface.OnClickListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda0
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    HardwarePowerActivity.this.lambda$profileButton$5(str3, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        } else {
            runAsync(new Supplier() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda1
                @Override // java.util.function.Supplier
                public final Object get() {
                    return HardwarePowerActivity.this.lambda$profileButton$6(str3);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$profileButton$5(final String str, DialogInterface dialogInterface, int i) {
        runAsync(new Supplier() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda4
            @Override // java.util.function.Supplier
            public final Object get() {
                return HardwarePowerActivity.this.lambda$profileButton$4(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$profileButton$4(String str) {
        return HardwarePower.applyProfile(this, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$profileButton$6(String str) {
        return HardwarePower.applyProfile(this, str);
    }

    private Button triggerButton(final String str, final String str2) {
        Button button = Ui.button(this, str, false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HardwarePowerActivity.this.lambda$triggerButton$8(str2, str, view);
            }
        });
        return button;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$triggerButton$8(String str, String str2, View view) {
        HardwarePower.setTrigger(this, str, HardwarePower.triggerProfile(this));
        toast("Trigger: " + str2);
        refresh();
    }

    private Button triggerProfileButton(final String str, final String str2) {
        Button button = Ui.button(this, str, false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HardwarePowerActivity.this.lambda$triggerProfileButton$9(str2, str, view);
            }
        });
        return button;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$triggerProfileButton$9(String str, String str2, View view) {
        HardwarePower.setTrigger(this, HardwarePower.trigger(this), str);
        toast("Trigger applies: " + str2);
        refresh();
    }

    private void addToggle(LinearLayout linearLayout, String str, String str2, Supplier<Boolean> supplier, final Function<Boolean, String> function) {
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, str, 15.0f, Ui.TEXT);
        textViewText.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(textViewText);
        Switch r7 = new Switch(this);
        linearLayoutRow.addView(r7);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this));
        linearLayout.addView(Ui.body(this, str2));
        this.refreshing = true;
        try {
            r7.setChecked(supplier.get().booleanValue());
        } catch (Throwable th) {
            r7.setChecked(false);
        }
        this.refreshing = false;
        r7.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda9
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                HardwarePowerActivity.this.lambda$addToggle$10(function, compoundButton, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addToggle$10(Function function, CompoundButton compoundButton, boolean z) {
        if (this.refreshing) {
            return;
        }
        toast((String) function.apply(Boolean.valueOf(z)));
        refresh();
    }

    private void buildInventory() {
        this.inventoryBox.removeAllViews();
        for (final HardwarePower.Component component : HardwarePower.inventory(this)) {
            this.inventoryBox.addView(Ui.text(this, component.label, 16.0f, Ui.TEXT));
            this.inventoryBox.addView(Ui.body(this, "State: " + component.state + "\nPower: " + component.power + "\nRoad: " + component.road + "\nLearned: " + HardwarePower.roadStatus(this, component.id)));
            if (component.canDisable) {
                LinearLayout linearLayoutRow = Ui.row(this);
                Button button = Ui.button(this, "Disable", false);
                button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda15
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        HardwarePowerActivity.this.lambda$buildInventory$12(component, view);
                    }
                });
                Button button2 = Ui.button(this, "Restore", false);
                button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda16
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        HardwarePowerActivity.this.lambda$buildInventory$14(component, view);
                    }
                });
                linearLayoutRow.addView(button);
                linearLayoutRow.addView(button2);
                this.inventoryBox.addView(linearLayoutRow);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildInventory$12(final HardwarePower.Component component, View view) {
        runAsync(new Supplier() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda13
            @Override // java.util.function.Supplier
            public final Object get() {
                return HardwarePowerActivity.this.lambda$buildInventory$11(component);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$buildInventory$11(HardwarePower.Component component) {
        return HardwarePower.setComponent(this, component.id, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildInventory$14(final HardwarePower.Component component, View view) {
        runAsync(new Supplier() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda5
            @Override // java.util.function.Supplier
            public final Object get() {
                return HardwarePowerActivity.this.lambda$buildInventory$13(component);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$buildInventory$13(HardwarePower.Component component) {
        return HardwarePower.setComponent(this, component.id, false);
    }

    private void buildSensors(LinearLayout linearLayout) {
        List<HardwarePower.Component> listSensors = HardwarePower.sensors(this);
        linearLayout.addView(Ui.body(this, listSensors.size() + " sensors listed by Android on this phone."));
        for (HardwarePower.Component component : listSensors) {
            linearLayout.addView(Ui.text(this, component.label, 14.0f, Ui.TEXT));
            linearLayout.addView(Ui.body(this, component.state + " · " + component.power + StringUtils.LF + component.road));
        }
    }

    private void runAsync(final Supplier<String> supplier) {
        new Thread(new Runnable() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                HardwarePowerActivity.this.lambda$runAsync$16(supplier);
            }
        }, "hardware-power-ui").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsync$16(Supplier supplier) {
        String str; // M2: blank final assigned in both try and catch is illegal; capture copy below
        try {
            str = (String) supplier.get();
        } catch (Throwable th) {
            str = "Failed: " + th.getMessage();
        }
        final String strCapture = str;
        this.ui.post(new Runnable() { // from class: app.control.launcher.HardwarePowerActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                HardwarePowerActivity.this.lambda$runAsync$15(strCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsync$15(String str) {
        toast(str);
        refresh();
    }

    private void toast(String str) {
        if (str != null && !str.isEmpty()) {
            Toast.makeText(this, str, 1).show();
        }
    }

    private void refresh() {
        if (this.readout == null) {
            return;
        }
        this.readout.setText(HardwarePower.statusLine(this) + StringUtils.LF + PowerEfficiency.thermalLine(this));
        buildInventory();
    }
}
