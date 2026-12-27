/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class FilterPanel extends LinearLayout {
    private final Activity act;
    private final Runnable afterToggle;
    private TextView curPdns;
    private TextView filterStatus;

    public FilterPanel(final Activity activity, final Runnable runnable) {
        super(activity);
        this.act = activity;
        this.afterToggle = runnable;
        setOrientation(1);
        setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 10.0f));
        addView(Ui.body(activity, "A local filter on this phone answers ad and tracker lookups with \"no such domain\" before they load — in the browser and in apps. Nothing about your traffic leaves the phone except the lookups themselves, which go to the resolver below."));
        this.filterStatus = Ui.text(activity, "", 15.0f, Ui.ACCENT);
        addView(this.filterStatus, Ui.wrap(0, 8, 0, 0, activity));
        Button button = Ui.button(activity, "Turn filter on / off", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FilterPanel.this.lambda$new$1(activity, runnable, view);
            }
        });
        addView(button, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "Upstream resolver (for allowed lookups):"), Ui.wrap(0, 14, 0, 0, activity));
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(0);
        final EditText editText = new EditText(activity);
        editText.setText(Prefs.upstreamDns(activity));
        editText.setTextColor(Ui.TEXT);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackgroundColor(Ui.SURFACE);
        editText.setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f));
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = Ui.button(activity, "Save", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FilterPanel.lambda$new$2(editText, activity, view);
            }
        });
        linearLayout.addView(button2);
        addView(linearLayout, Ui.wrap(0, 6, 0, 0, activity));
        Button button3 = Ui.button(activity, "Apps that bypass the filter", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Activity activity2 = activity;
                activity2.startActivity(AppPickerActivity.intent(activity2, Prefs.KEY_BYPASS_APPS, "Filter bypass"));
            }
        });
        addView(button3, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "Blocklist: " + Blocklist.size(activity) + " ad/tracker domains (StevenBlack unified hosts)."), Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.section(activity, "Whole network (Private DNS)"));
        addView(Ui.body(activity, "Android's Private DNS routes every app's lookups through one encrypted resolver. Point it at a filtering resolver and ads disappear even outside this app. Recommended:"));
        addView(Ui.text(activity, BridgeControl.FILTER_DNS_HOSTNAME, 17.0f, Ui.TEXT), Ui.wrap(0, 6, 0, 0, activity));
        LinearLayout linearLayout2 = new LinearLayout(activity);
        linearLayout2.setOrientation(0);
        Button button4 = Ui.button(activity, "Copy hostname", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FilterPanel.lambda$new$4(activity, view);
            }
        });
        linearLayout2.addView(button4, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button5 = Ui.button(activity, "Open settings", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FilterPanel.lambda$new$5(activity, view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(activity, 8.0f), 0, 0, 0);
        linearLayout2.addView(button5, layoutParams);
        addView(linearLayout2, Ui.wrap(0, 8, 0, 0, activity));
        Button button6 = Ui.button(activity, "Set it with the shell bridge (when Deep view is on)", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FilterPanel.this.lambda$new$9(activity, view);
            }
        });
        addView(button6, Ui.wrap(0, 8, 0, 0, activity));
        this.curPdns = Ui.body(activity, "");
        addView(this.curPdns, Ui.wrap(0, 6, 0, 0, activity));
        refreshStatuses();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(Activity activity, final Runnable runnable, View view) {
        try {
            SettingsFilterActivity.toggleFilter(activity, new Runnable() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    FilterPanel.this.lambda$new$0(runnable);
                }
            });
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(Runnable runnable) {
        refreshStatuses();
        if (runnable != null) {
            runnable.run();
        }
    }

    static /* synthetic */ void lambda$new$2(EditText editText, Activity activity, View view) {
        try {
            String strTrim = editText.getText().toString().trim();
            if (strTrim.matches("\\d+\\.\\d+\\.\\d+\\.\\d+")) {
                Profile.setUpstreamDns(activity, strTrim);
                Toast.makeText(activity, "Resolver saved. Restart the filter to apply.", 1).show();
            } else {
                Toast.makeText(activity, "Enter an IPv4 address, e.g. 1.1.1.1", 1).show();
            }
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ void lambda$new$4(Activity activity, View view) {
        try {
            ((ClipboardManager) activity.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("Private DNS", BridgeControl.FILTER_DNS_HOSTNAME));
            Toast.makeText(activity, "Copied", 0).show();
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ void lambda$new$5(Activity activity, View view) {
        try {
            activity.startActivity(new Intent("android.settings.WIRELESS_SETTINGS"));
            Toast.makeText(activity, "Connections → More connection settings → Private DNS → enter the hostname and save.", 1).show();
        } catch (Throwable th) {
            Toast.makeText(activity, "Open Settings → Network → Private DNS", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$9(final Activity activity, View view) {
        try {
            Ui.dialogBuilder(activity).setTitle("Set Private DNS to dns.adguard-dns.com?").setMessage("Control's governed bridge will write Android's Private DNS settings directly. This attempt is audited with origin FILTER. If the bridge is off, use Open settings instead.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Set DNS", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda0
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    FilterPanel.this.lambda$new$8(activity, dialogInterface, i);
                }
            }).show();
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$8(final Activity activity, DialogInterface dialogInterface, int i) {
        new Thread(new Runnable() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                FilterPanel.this.lambda$new$7(activity);
            }
        }, "settings-bridge-dns").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$7(final Activity activity) {
        final ShellBridgeClient.Response privateDns = BridgeControl.setPrivateDns(activity, BridgeControl.ORIGIN_FILTER, "hostname", BridgeControl.FILTER_DNS_HOSTNAME);
        activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.FilterPanel$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                FilterPanel.this.lambda$new$6(activity, privateDns);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$6(Activity activity, ShellBridgeClient.Response response) {
        String str;
        if (response.ok) {
            str = "Private DNS set by the bridge.";
        } else {
            str = "Bridge did not set it: " + response.error;
        }
        Toast.makeText(activity, str, 1).show();
        refreshStatuses();
    }

    public void refreshStatuses() {
        String str;
        try {
            boolean z = Prefs.get(this.act).getBoolean(Prefs.KEY_FILTER_ON, false);
            long j = Prefs.get(this.act).getLong(Prefs.KEY_BLOCKED_COUNT, 0L);
            if (this.filterStatus != null) {
                TextView textView = this.filterStatus;
                if (z) {
                    str = "Status: on — " + j + " lookups blocked so far";
                } else {
                    str = "Status: off";
                }
                textView.setText(str);
            }
            if (this.curPdns != null) {
                this.curPdns.setText("Current Private DNS: " + currentPrivateDns());
            }
        } catch (Throwable th) {
        }
    }

    private String currentPrivateDns() {
        try {
            String string = Settings.Global.getString(this.act.getContentResolver(), "private_dns_mode");
            String string2 = Settings.Global.getString(this.act.getContentResolver(), "private_dns_specifier");
            if ("hostname".equals(string) && string2 != null) {
                return string2;
            }
            if ("opportunistic".equals(string)) {
                return "automatic (not filtered)";
            }
            if ("off".equals(string)) {
                return "off";
            }
            return string == null ? "unknown" : string;
        } catch (Throwable th) {
            return "unknown";
        }
    }
}
