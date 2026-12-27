/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

public class SettingsFilterActivity extends ThemedActivity {
    static final String RECOMMENDED_PRIVATE_DNS = "dns.adguard-dns.com";
    private static final int REQ_VPN = 7001;
    private FilterPanel panel;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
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
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Ad filter"));
        this.panel = new FilterPanel(this, null);
        linearLayoutColumn.addView(this.panel);
    }

    public static void toggleFilter(Activity activity, Runnable runnable) {
        if (Prefs.get(activity).getBoolean(Prefs.KEY_FILTER_ON, false)) {
            Intent intent = new Intent(activity, (Class<?>) DnsVpnService.class);
            intent.setAction(DnsVpnService.ACTION_STOP);
            activity.startService(intent);
            Prefs.get(activity).edit().putBoolean(Prefs.KEY_FILTER_ON, false).apply();
            if (runnable != null) {
                runnable.run();
                return;
            }
            return;
        }
        MeshInternet.stopNat(activity, false);
        Intent intentPrepare = VpnService.prepare(activity);
        if (intentPrepare != null) {
            activity.startActivityForResult(intentPrepare, REQ_VPN);
            return;
        }
        startFilter(activity);
        if (runnable != null) {
            runnable.run();
        }
    }

    public static void startFilter(Activity activity) {
        Intent intent = new Intent(activity, (Class<?>) DnsVpnService.class);
        intent.setAction(DnsVpnService.ACTION_START);
        activity.startForegroundService(intent);
    }

    public static void onVpnResult(Activity activity, int i, Runnable runnable) {
        if (i == -1) {
            startFilter(activity);
            if (runnable != null) {
                runnable.run();
                return;
            }
            return;
        }
        Toast.makeText(activity, "The filter needs your permission to run.", 1).show();
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i == REQ_VPN) {
            onVpnResult(this, i2, new Runnable() { // from class: app.control.launcher.SettingsFilterActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SettingsFilterActivity.this.lambda$onActivityResult$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$0() {
        if (this.panel != null) {
            this.panel.refreshStatuses();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.panel != null) {
            this.panel.refreshStatuses();
        }
    }

    public static String privateDnsSummary(Context context) {
        try {
            String string = Settings.Global.getString(context.getContentResolver(), "private_dns_mode");
            String string2 = Settings.Global.getString(context.getContentResolver(), "private_dns_specifier");
            if (!"hostname".equals(string) || string2 == null) {
                return "off".equals(string) ? "DNS off" : "DNS automatic";
            }
            return string2;
        } catch (Exception e) {
            return "DNS unknown";
        }
    }
}
