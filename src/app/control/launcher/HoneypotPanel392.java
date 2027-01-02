package app.control.launcher;

import android.app.Activity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 3.392 (Tim: "Honeypot should have menu").
 * Finder Settings > Security & Privacy >
 * Honeypot -- a real menu over the 3.378
 * defensive honeypot, replacing the old
 * one-row toast. Sections: Monitor (status,
 * snapshot now), Decoys (planted files,
 * canary check, re-plant), Detections
 * (OwnLog "Honeypot" entries, newest
 * first), Settings (toast/notification
 * alert toggles). The module ON/OFF toggle
 * itself stays canonical in Modules only.
 * Defensive only: no forwarding, no remote
 * access, no install/exploit behavior.
 * Marker: honeypot-menu-3.392
 */
public class HoneypotPanel392
        extends LinearLayout {

    private final Activity act;

    public HoneypotPanel392(Activity a) {
        super(a);
        this.act = a;
        setOrientation(VERTICAL);
        setPadding(Ui.dp(a, 12f), Ui.dp(a, 8f),
                Ui.dp(a, 12f), Ui.dp(a, 10f));
        try {
            StartupGuard.breadcrumb(a,
                    Honeypot378.MARKER392
                    + " menu open");
        } catch (Throwable ignored) {
        }
        rebuild();
    }

    private void rebuild() {
        removeAllViews();
        Activity a = act;
        boolean on = Honeypot378.moduleOn392(a);

        addView(Ui.section(a, "Honeypot"));
        addView(Ui.body(a,
                "Defensive decoy + monitor. "
                + "Fake data and canary tokens "
                + "sit where a snooper looks; "
                + "decoy ports answer probes "
                + "with spoofed fake device / "
                + "hardware / camera / Wi-Fi / "
                + "account data. Detections are "
                + "logged and alerted. No "
                + "forwarding, no remote access, "
                + "nothing installed on any "
                + "device."));
        addView(Ui.body(a,
                "Module: " + (on ? "ON" : "OFF")
                + " (switch in Finder Settings "
                + "> Modules > Honeypot decoy)"
                + "\nDecoys planted: "
                + (Honeypot378.planted392(a)
                        ? "yes" : "no")
                + "\nMonitor running: "
                + (HoneypotMonitor378.running392()
                        ? "yes" : "no")
                + "\nDecoy ports: 2323 (banner), "
                + "18080 (HTTP)"));

        addView(Ui.section(a, "Monitor"));
        addView(Ui.body(a,
                HoneypotMonitor378.statusText(a)));
        Button snap = Ui.smallButton(a,
                "Run outbound/background "
                + "snapshot now");
        snap.setOnClickListener(v -> {
            HoneypotMonitor378.snapshotNow392(a);
            Toast.makeText(a,
                    "Snapshot running; traffic "
                    + "jumps over 1 MB land in "
                    + "Detections below.",
                    Toast.LENGTH_LONG).show();
            postDelayed(this::rebuild, 1500);
        });
        addView(snap);

        addView(Ui.section(a, "Decoys"));
        for (String line
                : Honeypot378.decoyFiles392(a)) {
            addView(Ui.body(a, line));
        }
        LinearLayout decoyBtns = Ui.row(a);
        Button check = Ui.smallButton(a,
                "Check canary now");
        check.setOnClickListener(v -> {
            String out =
                    Honeypot378.checkNow392(a);
            Toast.makeText(a, out,
                    Toast.LENGTH_LONG).show();
            rebuild();
        });
        decoyBtns.addView(check);
        Button replant = Ui.smallButton(a,
                "Re-plant decoys");
        replant.setOnClickListener(v -> {
            String out =
                    Honeypot378.replant392(a);
            Toast.makeText(a, out,
                    Toast.LENGTH_LONG).show();
            rebuild();
        });
        decoyBtns.addView(replant);
        addView(decoyBtns);

        addView(Ui.section(a, "Detections"));
        List<OwnLog.Entry> entries =
                OwnLog.entries(a);
        int shown = 0;
        SimpleDateFormat fmt = new SimpleDateFormat(
                "MMM d HH:mm:ss", Locale.US);
        for (OwnLog.Entry e : entries) {
            if (e == null
                    || !"Honeypot".equals(e.area)) {
                continue;
            }
            addView(Ui.body(a,
                    fmt.format(new Date(e.time))
                    + "  " + e.message));
            if (++shown >= 30) break;
        }
        if (shown == 0) {
            addView(Ui.body(a,
                    "No detections logged yet. "
                    + "Probes, decoy trips and "
                    + "traffic jumps appear here, "
                    + "newest first."));
        }
        Button refresh = Ui.smallButton(a,
                "Refresh detections");
        refresh.setOnClickListener(v -> rebuild());
        addView(refresh);

        addView(Ui.section(a, "Settings"));
        addView(toggleRow(
                "Toast on detection",
                Honeypot378.PREF_TOAST392));
        addView(toggleRow(
                "Notification on detection",
                Honeypot378.PREF_NOTIFY392));
        addView(Ui.body(a,
                "Detections are always logged "
                + "above, whichever alerts are "
                + "on. Turning the module OFF "
                + "in Modules removes the "
                + "decoys and stops canary "
                + "checks."));
    }

    private LinearLayout toggleRow(String label,
            final String prefKey) {
        Activity a = act;
        LinearLayout row = Ui.row(a);
        TextView t = Ui.body(a, label);
        row.addView(t, new LinearLayout
                .LayoutParams(0, -2, 1f));
        Switch sw = new Switch(a);
        sw.setChecked(
                Honeypot378.pref392(a, prefKey));
        sw.setOnCheckedChangeListener(
                (v, checked) -> {
                    Honeypot378.setPref392(a,
                            prefKey, checked);
                    Toast.makeText(a,
                            label + ": "
                            + (checked ? "ON" : "OFF"),
                            Toast.LENGTH_SHORT).show();
                });
        row.addView(sw);
        row.setClickable(true);
        row.setOnClickListener(v -> sw.toggle());
        return row;
    }
}
