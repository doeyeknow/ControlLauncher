package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.telephony.TelephonyManager;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 3.392 (Tim): small identity widget at the
 * top of the homescreen. Contact card
 * (avatar initials, name, Control number),
 * status online / busy / offline-no
 * connection, signal strength + network,
 * and icon roads: messages bubble,
 * satellite (IMS), cloud (relay),
 * notifications, logs. Tap the card for
 * the full contact card: share, copy
 * number, status picker and privacy
 * controls (what the widget shows).
 * Module: Identity widget (default ON;
 * off = no widget, homescreen as before).
 * Marker: identity-widget-3.392
 */
public class IdentityWidget392
        extends LinearLayout {

    public static final String MARKER =
            "identity-widget-3.392";
    static final String PREF_STATUS =
            "identity_status_392";
    static final String PREF_SHOW_NUMBER =
            "identity_show_number_392";
    static final String PREF_SHOW_NAME =
            "identity_show_name_392";
    static final String PREF_SHARE_STATUS =
            "identity_share_status_392";

    private final Activity act;

    public IdentityWidget392(Activity a) {
        super(a);
        this.act = a;
        setOrientation(VERTICAL);
        setPadding(Ui.dp(a, 12f), Ui.dp(a, 6f),
                Ui.dp(a, 12f), Ui.dp(a, 4f));
        setBackground(Ui.roundedStroke(a,
                0xCC101820, 14f, 0x5535E0FF));
        setClickable(true);
        setOnClickListener(v -> {
            // 3.394 (Tim): widget opens the
            // account page (Profile & backup
            // in Settings, with passwords &
            // authenticator). Contact card
            // share/privacy live there too.
            try {
                act.startActivity(new Intent(
                        act,
                        SettingsProfileActivity
                                .class));
            } catch (Throwable t) {
                showCard();
            }
        });
        refresh();
    }

    private SharedPreferences prefs() {
        return act.getSharedPreferences(
                "control_prefs", Context.MODE_PRIVATE);
    }

    private boolean pref(String k, boolean def) {
        try {
            return prefs().getBoolean(k, def);
        } catch (Throwable t) {
            return def;
        }
    }

    /** online / busy / offline (no connection
     *  wins over a manual online/busy). */
    String statusNow() {
        if (!connected()) return "offline";
        String s = prefs().getString(PREF_STATUS,
                "auto");
        if ("busy".equals(s)) return "busy";
        if ("offline".equals(s)) return "offline";
        return "online";
    }

    private boolean connected() {
        try {
            ConnectivityManager cm =
                    (ConnectivityManager) act
                    .getSystemService(Context
                            .CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities cap =
                    cm.getNetworkCapabilities(n);
            return cap != null && cap.hasCapability(
                    NetworkCapabilities
                            .NET_CAPABILITY_INTERNET);
        } catch (Throwable t) {
            return false;
        }
    }

    /** "Wi-Fi ▂▄▆█" / "Cell ▂▄▆_" / "No network". */
    String networkLine() {
        try {
            ConnectivityManager cm =
                    (ConnectivityManager) act
                    .getSystemService(Context
                            .CONNECTIVITY_SERVICE);
            Network n = cm == null ? null
                    : cm.getActiveNetwork();
            NetworkCapabilities cap = n == null
                    ? null
                    : cm.getNetworkCapabilities(n);
            if (cap == null) return "No network";
            if (cap.hasTransport(
                    NetworkCapabilities
                            .TRANSPORT_WIFI)) {
                int level = 2;
                try {
                    WifiManager wm = (WifiManager)
                            act.getApplicationContext()
                            .getSystemService(Context
                                    .WIFI_SERVICE);
                    WifiInfo info = wm == null
                            ? null
                            : wm.getConnectionInfo();
                    if (info != null) {
                        level = WifiManager
                                .calculateSignalLevel(
                                        info.getRssi(),
                                        5);
                    }
                } catch (Throwable ignored) {
                }
                return "Wi-Fi " + bars(level);
            }
            if (cap.hasTransport(
                    NetworkCapabilities
                            .TRANSPORT_CELLULAR)) {
                int level = 2;
                try {
                    TelephonyManager tm =
                            (TelephonyManager) act
                            .getSystemService(Context
                                    .TELEPHONY_SERVICE);
                    if (tm != null
                            && Build.VERSION.SDK_INT
                                    >= 28
                            && tm.getSignalStrength()
                                    != null) {
                        level = tm
                                .getSignalStrength()
                                .getLevel();
                    }
                } catch (Throwable ignored) {
                }
                return "Cell " + bars(level);
            }
            if (cap.hasTransport(
                    NetworkCapabilities
                            .TRANSPORT_ETHERNET)) {
                return "Ethernet " + bars(4);
            }
            return "Network " + bars(2);
        } catch (Throwable t) {
            return "Network ?";
        }
    }

    private static String bars(int level) {
        String[] b = {"▂___", "▂▄__", "▂▄▆_",
                "▂▄▆█", "▂▄▆█"};
        return b[Math.max(0, Math.min(4, level))];
    }

    private String displayName() {
        try {
            String n = Profile.displayName(act);
            if (n != null && !n.trim().isEmpty()) {
                return n.trim();
            }
        } catch (Throwable ignored) {
        }
        return "Control";
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(
                        p.charAt(0)));
            }
        }
        return sb.length() == 0 ? "C"
                : sb.toString();
    }

    public void refresh() {
        removeAllViews();
        Activity a = act;
        boolean showName = pref(PREF_SHOW_NAME,
                true);
        boolean showNumber = pref(PREF_SHOW_NUMBER,
                true);
        String name = displayName();
        String status = statusNow();
        int dot = "online".equals(status)
                ? 0xFF35E065
                : "busy".equals(status)
                        ? 0xFFFFB020 : 0xFF888888;
        String statusText = "online".equals(status)
                ? "Online"
                : "busy".equals(status)
                        ? "Busy"
                        : connected()
                                ? "Offline"
                                : "Offline · "
                                        + "no connection";

        LinearLayout top = Ui.row(a);
        TextView avatar = Ui.text(a,
                initials(name), 16f, Color.WHITE);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(Ui.rounded(a,
                0xFF3875D7, 999f));
        int av = Ui.dp(a, 36f);
        top.addView(avatar, new LinearLayout
                .LayoutParams(av, av));

        LinearLayout mid = Ui.column(a);
        mid.setBackgroundColor(Color.TRANSPARENT);
        mid.setPadding(Ui.dp(a, 10f), 0, 0, 0);
        TextView title = Ui.text(a,
                showName ? name : "Control",
                16f, Color.WHITE);
        title.setTypeface(
                android.graphics.Typeface.DEFAULT_BOLD);
        mid.addView(title);
        String sub = (showNumber
                ? NumberMigration389.displayLine(a)
                : "Control number hidden")
                + "\n● " + statusText
                + "  ·  " + networkLine();
        TextView subView = Ui.text(a, sub, 12f,
                0xFFCCCCCC);
        subView.setTextColor(0xFFCCCCCC);
        mid.addView(subView);
        top.addView(mid, new LinearLayout
                .LayoutParams(0, -2, 1f));
        TextView dotView = Ui.text(a, "●", 18f,
                dot);
        top.addView(dotView);
        addView(top);

        LinearLayout icons = Ui.row(a);
        icons.setGravity(Gravity.CENTER);
        int msgCount = 0;
        int notifCount = 0;
        try {
            msgCount = MmscIms.storedMessages(a)
                    .size();
        } catch (Throwable ignored) {
        }
        try {
            notifCount = NotificationFeedStore
                    .list(a).size();
        } catch (Throwable ignored) {
        }
        icons.addView(iconBtn("💬"
                + (msgCount > 0
                        ? " " + msgCount : ""),
                "Messages", v -> {
                    try {
                        MessagesViews348.openPage(a,
                                null);
                    } catch (Throwable t) {
                        toast("Messages: " + t);
                    }
                }));
        icons.addView(iconBtn("🛰", "Satellite / IMS",
                v -> {
                    MmscIms.syncQuiet(a, () -> {
                        refresh();
                        toast("IMS: "
                                + MmscIms.lastStatus(a));
                    });
                    toast("Syncing IMS…");
                }));
        icons.addView(iconBtn("☁", "Relay cloud",
                v -> toast("Relay: " + statusText
                        + " · " + networkLine()
                        + " · " + NumberMigration389
                                .statusLine(a))));
        icons.addView(iconBtn("🔔"
                + (notifCount > 0
                        ? " " + notifCount : ""),
                "Notifications", v -> {
                    try {
                        MessagesViews348.openPage(a,
                                null);
                    } catch (Throwable t) {
                        toast("Notifications: " + t);
                    }
                }));
        icons.addView(iconBtn("📜", "Logs",
                v -> showLogs()));
        addView(icons);
    }

    private Button iconBtn(String label,
            String desc, OnClickListener click) {
        Button b = new Button(act);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15f);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setContentDescription(desc);
        b.setMinWidth(Ui.dp(act, 48f));
        b.setMinimumWidth(Ui.dp(act, 48f));
        b.setMinHeight(Ui.dp(act, 40f));
        b.setMinimumHeight(Ui.dp(act, 40f));
        b.setPadding(0, 0, 0, 0);
        b.setOnClickListener(click);
        return b;
    }

    private void toast(String s) {
        try {
            Toast.makeText(act, s,
                    Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {
        }
    }

    private void showLogs() {
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (OwnLog.Entry e : OwnLog.entries(act)) {
            if (e == null) continue;
            sb.append(e.area).append(": ")
                    .append(e.message).append("\n");
            if (++shown >= 25) break;
        }
        if (shown == 0) sb.append("No log entries.");
        Ui.dialogBuilder(act)
                .setTitle("Logs")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    /** Full contact card + privacy controls. */
    private void showCard() {
        Activity a = act;
        try {
            StartupGuard.breadcrumb(a,
                    MARKER + " card open");
        } catch (Throwable ignored) {
        }
        LinearLayout box = Ui.column(a);
        int pad = Ui.dp(a, 16f);
        box.setPadding(pad, pad, pad, pad);
        box.setBackgroundColor(Ui.PANEL);
        String name = displayName();
        box.addView(Ui.section(a, name));
        box.addView(Ui.body(a,
                "Control number: "
                + NumberMigration389.displayLine(a)
                + "\nStatus: " + statusNow()
                + " · " + networkLine()));

        LinearLayout btns = Ui.row(a);
        Button share = Ui.smallButton(a, "Share");
        share.setOnClickListener(v -> {
            String text = name
                    + "\nControl: "
                    + CallManager.myNumber(a)
                    + (pref(PREF_SHARE_STATUS, true)
                            ? "\nStatus: "
                                    + statusNow()
                            : "");
            Intent i = new Intent(
                    Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            try {
                a.startActivity(Intent
                        .createChooser(i,
                                "Share contact card"));
            } catch (Throwable t) {
                toast("Share failed: " + t);
            }
        });
        btns.addView(share);
        Button copy = Ui.smallButton(a,
                "Copy number");
        copy.setOnClickListener(v -> {
            try {
                ClipboardManager cm =
                        (ClipboardManager) a
                        .getSystemService(Context
                                .CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData
                            .newPlainText("Control",
                                    CallManager
                                            .myNumber(a)));
                }
                toast("Copied "
                        + CallManager.myNumber(a));
            } catch (Throwable t) {
                toast("Copy failed: " + t);
            }
        });
        btns.addView(copy);
        box.addView(btns);

        box.addView(Ui.section(a, "Status"));
        LinearLayout statusRow = Ui.row(a);
        String[][] statuses = {
                {"Auto", "auto"}, {"Online", "online"},
                {"Busy", "busy"},
                {"Offline", "offline"}};
        String cur = prefs().getString(PREF_STATUS,
                "auto");
        for (String[] st : statuses) {
            Button b = Ui.smallButton(a,
                    (st[1].equals(cur) ? "✓ " : "")
                    + st[0]);
            final String val = st[1];
            b.setOnClickListener(v -> {
                prefs().edit()
                        .putString(PREF_STATUS, val)
                        .apply();
                refresh();
                toast("Status: " + val);
            });
            statusRow.addView(b);
        }
        box.addView(statusRow);

        box.addView(Ui.section(a, "Privacy"));
        box.addView(toggle("Show name on widget",
                PREF_SHOW_NAME));
        box.addView(toggle(
                "Show number on widget",
                PREF_SHOW_NUMBER));
        box.addView(toggle(
                "Include status when sharing",
                PREF_SHARE_STATUS));
        box.addView(Ui.body(a,
                "Privacy controls change only "
                + "what this widget shows and "
                + "what Share includes. Module "
                + "off (Modules > Identity "
                + "widget) removes the widget "
                + "entirely."));

        Ui.dialogBuilder(a)
                .setTitle("Contact card")
                .setView(box)
                .setPositiveButton("Done",
                        (d, w) -> refresh())
                .show();
    }

    private LinearLayout toggle(String label,
            final String key) {
        LinearLayout row = Ui.row(act);
        TextView t = Ui.body(act, label);
        row.addView(t, new LinearLayout
                .LayoutParams(0, -2, 1f));
        Switch sw = new Switch(act);
        sw.setChecked(pref(key, true));
        sw.setOnCheckedChangeListener(
                (v, checked) -> {
                    prefs().edit()
                            .putBoolean(key, checked)
                            .apply();
                    refresh();
                });
        row.addView(sw);
        row.setClickable(true);
        row.setOnClickListener(v -> sw.toggle());
        return row;
    }
}
