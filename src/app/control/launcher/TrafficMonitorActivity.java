/* M1 provenance: exact-patch-java. Verbatim from patches/src/TrafficMonitorActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.VpnService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.List;

/**
 * System traffic monitor screen (3.166): live incoming /
 * outgoing feed with per-app attribution, monitor / alert /
 * block-spyware-malware modes, custom allow/block rules,
 * per-app split tunneling, and VPN passthrough chaining
 * (upstream SOCKS5 / HTTP CONNECT / Psiphon).
 *
 * Android ceiling, stated plainly in the UI: only one
 * VpnService can be active system-wide, so another VPN
 * app cannot run at the same time as this monitor.
 * Passthrough means Control's VPN forwards through an
 * upstream proxy/VPN endpoint itself.
 */
public class TrafficMonitorActivity extends Activity {

    private static final int REQ_VPN = 1661;

    private TextView status;
    private TextView feed;
    private EditText filterInput;
    private RadioGroup modeGroup;
    private RadioGroup upstreamGroup;
    private RadioGroup routeGroup;
    private CheckBox failClosedBox;
    private EditText upstreamHost;
    private EditText upstreamPort;
    private EditText upstreamUser;
    private EditText upstreamPass;
    private EditText allowHosts;
    private EditText blockHosts;
    private EditText appRoutes;
    private EditText configImport;
    private final Handler handler =
            new Handler(Looper.getMainLooper());
    private boolean polling;
    // 3.274 proxy-first chaining state.
    private TextView autoStatus;
    // 3.280 remove VPN profile.
    private TextView removeStatus;
    private String lastRemoveSummary;
    private TextView alwaysOnStatus;
    private CheckBox lockdownBox;
    private VpnAutoConfig269.Plan pendingPlan;
    private volatile boolean chainWatching;
    private boolean resumedFlag;

    private SharedPreferences prefs() {
        return getSharedPreferences(
                TrafficMonitorVpnService.PREFS,
                Context.MODE_PRIVATE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences p = prefs();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(16, 22, 19));
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(col);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0,
                1f));

        col.addView(text("System traffic monitor", 20, true));
        status = text("", 13, false);
        col.addView(status);
        col.addView(text(
                "Routes all IPv4 traffic through Control's "
                + "VPN and lists incoming/outgoing "
                + "connections per app, with DNS and TLS "
                + "SNI where visible. Encrypted payloads "
                + "are not readable. IPv6, tethering and "
                + "some system traffic bypass. Battery "
                + "cost while running.\n"
                + "Only ONE VPN can be active on Android: "
                + "starting this stops mesh NAT, the DNS "
                + "ad-filter VPN, or any other VPN app. "
                + "Passthrough below chains Control's VPN "
                + "through an upstream proxy/VPN endpoint "
                + "itself — another VPN app cannot run "
                + "beside it.", 12, false));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button start = button("Start monitor");
        start.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // 3.280: explicit start = setting up
                // again after a profile removal.
                VpnRemove280
                        .clearRemovedForExplicitSetup(
                                TrafficMonitorActivity.this);
                saveConfig();
                Intent prepare = VpnService.prepare(
                        TrafficMonitorActivity.this);
                if (prepare != null) {
                    startActivityForResult(prepare, REQ_VPN);
                } else {
                    startService();
                }
            }
        });
        row.addView(start);
        Button stop = button("Stop");
        stop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(
                        TrafficMonitorActivity.this,
                        TrafficMonitorVpnService.class);
                i.setAction(TrafficMonitorVpnService
                        .ACTION_STOP);
                startService(i);
                refresh();
            }
        });
        row.addView(stop);
        Button apply = button("Apply settings");
        apply.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                saveConfig();
                if (TrafficMonitorVpnService.running) {
                    // Re-start command reloads config.
                    startService();
                }
                toast("Settings saved"
                        + (TrafficMonitorVpnService.running
                                ? " and applied live."
                                : "."));
                refresh();
            }
        });
        row.addView(apply);
        col.addView(row);

        // 3.268 (Tim): always-on + another VPN through
        // Control.
        VpnAlwaysOn268.ensureAuto(this);
        col.addView(text("Always-on VPN", 15, true));
        alwaysOnStatus = text(
                VpnAlwaysOn268.statusLine(this), 12, false);
        col.addView(alwaysOnStatus);
        col.addView(text(
                "Control adds itself as always-on "
                + "automatically when it is device/profile "
                + "owner, or via the privileged helper. "
                + "Otherwise Android requires one manual "
                + "flip: tap below, gear next to Control, "
                + "Always-on VPN on.", 12, false));
        LinearLayout aoRow = new LinearLayout(this);
        aoRow.setOrientation(LinearLayout.HORIZONTAL);
        Button aoSet = button("Set Control always-on");
        aoSet.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // 3.280: explicit setup clears removal.
                VpnRemove280
                        .clearRemovedForExplicitSetup(
                                TrafficMonitorActivity.this);
                String d = VpnAlwaysOn268.ensureAuto(
                        TrafficMonitorActivity.this);
                if ("already".equals(d)
                        || "set-owner".equals(d)) {
                    toast("Control is always-on.");
                } else if ("helper-shell".equals(d)) {
                    toast("Setting via helper; reopen "
                            + "to verify.");
                } else {
                    VpnAlwaysOn268.openVpnSettings(
                            TrafficMonitorActivity.this);
                    toast("Gear next to Control, then "
                            + "Always-on VPN on.");
                }
                alwaysOnStatus.setText(VpnAlwaysOn268
                        .statusLine(
                                TrafficMonitorActivity.this));
            }
        });
        aoRow.addView(aoSet);
        lockdownBox = new CheckBox(this);
        lockdownBox.setText("Lockdown (block traffic "
                + "without VPN)");
        lockdownBox.setTextColor(Color.rgb(232, 240, 234));
        lockdownBox.setChecked(p.getBoolean(
                "always_on_lockdown", false));
        lockdownBox.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
            @Override public void onCheckedChanged(
                    android.widget.CompoundButton b,
                    boolean checked) {
                prefs().edit().putBoolean(
                        "always_on_lockdown", checked)
                        .apply();
                VpnAlwaysOn268.ensureAuto(
                        TrafficMonitorActivity.this);
            }
        });
        aoRow.addView(lockdownBox);
        col.addView(aoRow);

        col.addView(text("Another VPN through Control",
                15, true));
        col.addView(text(
                "One VpnService rule: the other VPN app "
                + "cannot hold its own tunnel beside "
                + "Control. Pick it here: its package is "
                + "excluded from Control's TUN and Control "
                + "chains traffic through its local proxy "
                + "(Psiphon preset included), fail-closed. "
                + "Order matters (3.274): the upstream "
                + "app must connect FIRST in proxy-only "
                + "mode (Psiphon: Tunnel whole device "
                + "OFF) -- if Control VPN is up first, "
                + "Psiphon detects another VPN and will "
                + "not start. Auto-configure enforces "
                + "that order.",
                12, false));
        java.util.List<String[]> vpnApps =
                VpnAlwaysOn268.detectVpnApps(this);
        if (vpnApps.isEmpty()) {
            col.addView(text("No other VPN apps found.",
                    12, false));
        }
        for (final String[] app : vpnApps) {
            Button b = button("Use " + app[1]
                    + " through Control");
            b.setOnClickListener(
                    new View.OnClickListener() {
                @Override public void onClick(View v) {
                    saveConfig();
                    toast(VpnAlwaysOn268.applyUpstreamApp(
                            TrafficMonitorActivity.this,
                            app[0]));
                    upstreamGroup.check(prefs().getInt(
                            "upstream_type",
                            TrafficRules.UPSTREAM_NONE));
                    routeGroup.check(
                            TrafficRules.ROUTE_VPN);
                    failClosedBox.setChecked(true);
                    // 3.274: proxy-first order -- do
                    // not (re)start Control ahead of
                    // the upstream app, or it detects
                    // another VPN and will not start.
                    autoConfigure(autoStatus, true);
                    refresh();
                }
            });
            col.addView(b);
        }

        // 3.269 (Tim): auto configure the VPN — detect
        // other VPN apps, probe live local proxy ports,
        // apply preset/route/fail-closed/always-on, start.
        col.addView(text("Auto-configure VPN", 15, true));
        autoStatus = text(
                prefs().getString("auto_config_summary",
                        "Not auto-configured yet."),
                12, false);
        col.addView(autoStatus);
        Button autoBtn = button(
                "Auto-configure and start VPN");
        autoBtn.setOnClickListener(
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                autoConfigure(autoStatus, true);
            }
        });
        col.addView(autoBtn);
        if (!VpnAutoConfig269.autoConfigDone(this)
                && !VpnRemove280.isRemoved(this)) {
            // First open: configure automatically (no
            // start until Tim taps / consent). 3.280:
            // never after Tim removed the profile.
            autoConfigure(autoStatus, false);
        }

        // 3.280 (Tim): remove the VPN profile -- same
        // screen he sets it up on, status + one button.
        col.addView(text("Remove VPN profile", 15, true));
        removeStatus = text(
                VpnRemove280.statusLine(this), 12, false);
        col.addView(removeStatus);
        Button removeBtn = button("Remove VPN profile");
        removeBtn.setOnClickListener(
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirmRemoveVpnProfile();
            }
        });
        col.addView(removeBtn);

        col.addView(text("Mode", 15, true));
        modeGroup = new RadioGroup(this);
        modeGroup.addView(radio(
                "Monitor — log only, block nothing",
                TrafficRules.MODE_MONITOR));
        modeGroup.addView(radio(
                "Alert — log and flag spyware/malware/"
                        + "tracker matches",
                TrafficRules.MODE_ALERT));
        modeGroup.addView(radio(
                "Block — drop spyware/malware/tracker "
                        + "traffic (bundled 42k blocklist + "
                        + "curated + your rules)",
                TrafficRules.MODE_BLOCK));
        modeGroup.check(p.getInt("mode",
                TrafficRules.MODE_MONITOR));
        col.addView(modeGroup);

        col.addView(text("VPN passthrough (upstream)", 15,
                true));
        upstreamGroup = new RadioGroup(this);
        upstreamGroup.addView(radio("None — direct",
                TrafficRules.UPSTREAM_NONE));
        upstreamGroup.addView(radio("SOCKS5 proxy/VPN endpoint",
                TrafficRules.UPSTREAM_SOCKS5));
        upstreamGroup.addView(radio("HTTP CONNECT proxy",
                TrafficRules.UPSTREAM_HTTP));
        upstreamGroup.addView(radio(
                "Psiphon (SOCKS 127.0.0.1:1080, Psiphon "
                        + "must be running)",
                TrafficRules.UPSTREAM_PSIPHON));
        upstreamGroup.addView(radio(
                "Imported WireGuard/OpenVPN config "
                        + "(inspect only — no engine bundled)",
                TrafficRules.UPSTREAM_CONFIG_ONLY));
        upstreamGroup.check(p.getInt("upstream_type",
                TrafficRules.UPSTREAM_NONE));
        col.addView(upstreamGroup);
        upstreamHost = input("Upstream host",
                p.getString("upstream_host", ""));
        upstreamPort = input("Upstream port",
                p.getInt("upstream_port", 0) > 0
                        ? String.valueOf(p.getInt(
                                "upstream_port", 0)) : "");
        upstreamUser = input("Username (optional)",
                p.getString("upstream_user", ""));
        upstreamPass = input("Password (optional)",
                p.getString("upstream_pass", ""));
        col.addView(upstreamHost);
        col.addView(upstreamPort);
        col.addView(upstreamUser);
        col.addView(upstreamPass);
        failClosedBox = new CheckBox(this);
        failClosedBox.setText(
                "Fail closed: if upstream VPN/proxy is "
                        + "down, block routed traffic instead "
                        + "of leaking direct");
        failClosedBox.setTextColor(
                Color.rgb(232, 240, 234));
        failClosedBox.setChecked(
                p.getBoolean("fail_closed", false));
        col.addView(failClosedBox);

        col.addView(text("Default route (split tunneling)",
                15, true));
        routeGroup = new RadioGroup(this);
        routeGroup.addView(radio("Direct",
                TrafficRules.ROUTE_DIRECT));
        routeGroup.addView(radio("Via upstream VPN/proxy",
                TrafficRules.ROUTE_VPN));
        routeGroup.check(p.getInt("default_route",
                TrafficRules.ROUTE_DIRECT)
                == TrafficRules.ROUTE_VPN
                ? TrafficRules.ROUTE_VPN
                : TrafficRules.ROUTE_DIRECT);
        col.addView(routeGroup);
        appRoutes = input(
                "Per-app routes, one per line:\n"
                + "com.example.app=vpn\n"
                + "com.bank.app=direct\n"
                + "com.spy.app=block",
                p.getString("app_routes", ""));
        appRoutes.setMinLines(3);
        col.addView(appRoutes);

        col.addView(text("Custom rules", 15, true));
        allowHosts = input(
                "Allowlist hosts (override blocking), "
                        + "one per line",
                p.getString("allow_hosts", ""));
        allowHosts.setMinLines(2);
        col.addView(allowHosts);
        blockHosts = input(
                "Blocklist hosts, one per line",
                p.getString("block_hosts", ""));
        blockHosts.setMinLines(2);
        col.addView(blockHosts);

        col.addView(text("Import WireGuard/OpenVPN config",
                15, true));
        col.addView(text(
                "Paste a config to inspect its endpoint. "
                + "Control does not bundle a WireGuard/"
                + "OpenVPN engine, so an imported config "
                + "cannot carry traffic yet — use a "
                + "SOCKS5/HTTP endpoint or Psiphon for "
                + "working passthrough.", 12, false));
        configImport = input("Paste config here", "");
        configImport.setMinLines(3);
        col.addView(configImport);
        Button importBtn = button("Inspect config");
        importBtn.setOnClickListener(
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                String summary = TrafficRules
                        .summarizeTunnelConfig(
                                configImport.getText()
                                        .toString());
                if (summary == null) {
                    toast("Not a recognisable WireGuard/"
                            + "OpenVPN config.");
                    return;
                }
                prefs().edit()
                        .putInt("upstream_type",
                                TrafficRules
                                        .UPSTREAM_CONFIG_ONLY)
                        .putString("upstream_config_summary",
                                summary)
                        .apply();
                upstreamGroup.check(TrafficRules
                        .UPSTREAM_CONFIG_ONLY);
                toast("Imported: " + summary
                        + " (inspect only, no engine)");
                refresh();
            }
        });
        col.addView(importBtn);

        col.addView(text("Live feed", 15, true));
        filterInput = input(
                "Filter by app, host, BLOCKED, DNS…", "");
        col.addView(filterInput);
        LinearLayout feedRow = new LinearLayout(this);
        feedRow.setOrientation(LinearLayout.HORIZONTAL);
        Button clear = button("Clear feed");
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                TrafficMonitorVpnService.clearEvents();
                refresh();
            }
        });
        feedRow.addView(clear);
        Button journal = button("Journal location");
        journal.setOnClickListener(
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                File f = new File(new File(getFilesDir(),
                        "traffic-monitor"), "journal.log");
                toast(f.getAbsolutePath() + " ("
                        + f.length() + " bytes)");
            }
        });
        feedRow.addView(journal);
        col.addView(feedRow);
        feed = text("", 12, false);
        feed.setTypeface(android.graphics.Typeface.MONOSPACE);
        col.addView(feed);

        setContentView(root);
        refresh();
    }

    /** 3.269: probe off-thread, apply, sync UI, start. */
    private void autoConfigure(final TextView autoStatus,
                               final boolean start) {
        autoStatus.setText("Auto-configuring: detecting "
                + "VPN apps, probing local proxy ports…");
        new Thread(new Runnable() {
            @Override public void run() {
                // 3.280: start=true only from Tim's
                // own tap (auto-configure button /
                // Use <app> through Control), so it
                // counts as explicit setup; first-open
                // configure-only must not undo a
                // profile removal.
                final VpnAutoConfig269.Plan plan =
                        VpnAutoConfig269.autoConfigure(
                                TrafficMonitorActivity.this,
                                start);
                handler.post(new Runnable() {
                    @Override public void run() {
                        syncAutoConfigUi(plan);
                        autoStatus.setText(plan.summary);
                        toast(plan.summary);
                        boolean upstream = plan
                                .upstreamType
                                != TrafficRules
                                        .UPSTREAM_NONE;
                        String decision = VpnChain274
                                .decision(start, upstream,
                                        plan.live);
                        if ("proxy-first".equals(
                                decision)) {
                            startProxyFirst(plan,
                                    autoStatus);
                        } else if ("start-control"
                                .equals(decision)) {
                            startControlVpn();
                        }
                        refresh();
                    }
                });
            }
        }, "vpn-auto-config").start();
    }


    /** 3.274: consent (if needed) then start Control. */
    private void startControlVpn() {
        VpnAlwaysOn268.ensureAuto(this);
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) {
            startActivityForResult(prepare, REQ_VPN);
        } else {
            startService();
        }
    }

    private void stopControlVpn() {
        Intent i = new Intent(this,
                TrafficMonitorVpnService.class);
        i.setAction(TrafficMonitorVpnService
                .ACTION_STOP);
        try { startService(i); } catch (Throwable ignored) {
        }
    }

    /**
     * 3.274 proxy-first chaining (Tim: Psiphon detects
     * another VPN and will not start): stop Control so
     * the VPN slot is free, launch the upstream app to
     * connect in proxy-only mode, watch its SOCKS port,
     * and start Control only once the proxy answers.
     */
    private void startProxyFirst(
            final VpnAutoConfig269.Plan plan,
            final TextView statusView) {
        pendingPlan = plan;
        stopControlVpn();
        String steps = VpnChain274.proxyFirstSteps(
                plan.pkg, plan.label, plan.port);
        if (statusView != null) {
            statusView.setText(steps);
        }
        toast(steps);
        if (plan.pkg != null) {
            try {
                Intent launch = getPackageManager()
                        .getLaunchIntentForPackage(
                                plan.pkg);
                if (launch != null) {
                    launch.addFlags(Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                }
            } catch (Throwable ignored) {
            }
        }
        if (chainWatching) return;
        chainWatching = true;
        new Thread(new Runnable() {
            @Override public void run() {
                long deadline = System
                        .currentTimeMillis()
                        + VpnChain274.WAIT_MS;
                boolean live = false;
                while (System.currentTimeMillis()
                        < deadline) {
                    try {
                        Thread.sleep(
                                VpnChain274.POLL_MS);
                    } catch (InterruptedException e) {
                        break;
                    }
                    VpnAutoConfig269.Plan cur =
                            pendingPlan;
                    if (cur == null) break;
                    if (VpnAutoConfig269
                            .probeLivePorts()
                            .contains(cur.port)) {
                        live = true;
                        break;
                    }
                }
                chainWatching = false;
                final boolean found = live;
                handler.post(new Runnable() {
                    @Override public void run() {
                        VpnAutoConfig269.Plan cur =
                                pendingPlan;
                        if (cur == null) return;
                        if (found) {
                            String msg = VpnChain274
                                    .liveMessage(
                                            cur.label,
                                            cur.port);
                            if (autoStatus != null) {
                                autoStatus.setText(msg);
                            }
                            toast(msg);
                            // Start now if we are in
                            // front; otherwise onResume
                            // picks the pending plan up
                            // (consent needs foreground).
                            if (resumedFlag) {
                                pendingPlan = null;
                                startControlVpn();
                            }
                        } else {
                            String msg = VpnChain274
                                    .timeoutMessage(
                                            cur.label,
                                            cur.port);
                            if (autoStatus != null) {
                                autoStatus.setText(msg);
                            }
                            toast(msg);
                            pendingPlan = null;
                        }
                        refresh();
                    }
                });
            }
        }, "vpn-chain-wait").start();
    }

    /**
     * 3.280 (Tim): Remove VPN profile. Confirm names
     * the consequences, then: cancel any pending
     * proxy-first chain (it must not restart Control
     * after removal), stop tunnel/chaining, clear
     * always-on/lockdown on owner/helper roads, clear
     * saved chaining config, persist removed/opt-out
     * so auto-add/auto-configure cannot re-add it.
     * Android ceiling: the profile entry itself is
     * removed only by Forget in system VPN settings,
     * opened here when it still exists.
     */
    private void confirmRemoveVpnProfile() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Remove VPN profile")
                .setMessage(VpnRemove280.confirmText())
                .setPositiveButton("Remove",
                        new android.content.DialogInterface
                                .OnClickListener() {
                    @Override public void onClick(
                            android.content.DialogInterface d,
                            int which) {
                        pendingPlan = null;
                        chainWatching = false;
                        stopControlVpn();
                        if (removeStatus != null) {
                            removeStatus.setText(
                                    "Removing VPN "
                                    + "profile…");
                        }
                        new Thread(new Runnable() {
                            @Override public void run() {
                                final VpnRemove280.Result r =
                                        VpnRemove280.remove(
                                                TrafficMonitorActivity
                                                        .this);
                                handler.post(new Runnable() {
                                    @Override public void run() {
                                        syncRemovedUi();
                                        if (autoStatus != null) {
                                            autoStatus.setText(
                                                    prefs().getString(
                                                            "auto_config_summary",
                                                            ""));
                                        }
                                        lastRemoveSummary =
                                                r.summary;
                                        toast(r.summary);
                                        refresh();
                                        if (r.stillPrepared) {
                                            toast("Tap Control, "
                                                    + "then Forget.");
                                            VpnAlwaysOn268
                                                    .openVpnSettings(
                                                            TrafficMonitorActivity
                                                                    .this);
                                        }
                                    }
                                });
                            }
                        }, "vpn-remove-profile").start();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Reflect cleared chaining config in the form. */
    private void syncRemovedUi() {
        if (upstreamGroup != null) {
            upstreamGroup.check(
                    TrafficRules.UPSTREAM_NONE);
        }
        if (upstreamHost != null) upstreamHost.setText("");
        if (upstreamPort != null) upstreamPort.setText("");
        if (upstreamUser != null) upstreamUser.setText("");
        if (upstreamPass != null) upstreamPass.setText("");
        if (routeGroup != null) {
            routeGroup.check(TrafficRules.ROUTE_DIRECT);
        }
        if (failClosedBox != null) {
            failClosedBox.setChecked(false);
        }
        if (lockdownBox != null) {
            lockdownBox.setChecked(false);
        }
        if (alwaysOnStatus != null) {
            alwaysOnStatus.setText(VpnAlwaysOn268
                    .statusLine(this));
        }
    }

    private void syncAutoConfigUi(
            VpnAutoConfig269.Plan plan) {
        if (upstreamGroup != null) {
            upstreamGroup.check(plan.upstreamType);
        }
        if (upstreamHost != null) {
            upstreamHost.setText(plan.host);
        }
        if (upstreamPort != null) {
            upstreamPort.setText(plan.port > 0
                    ? String.valueOf(plan.port) : "");
        }
        boolean upstream = plan.upstreamType
                != TrafficRules.UPSTREAM_NONE;
        if (routeGroup != null) {
            routeGroup.check(upstream
                    ? TrafficRules.ROUTE_VPN
                    : TrafficRules.ROUTE_DIRECT);
        }
        if (failClosedBox != null) {
            failClosedBox.setChecked(upstream);
        }
    }

    private void startService() {
        Intent i = new Intent(this,
                TrafficMonitorVpnService.class);
        i.setAction(TrafficMonitorVpnService.ACTION_START);
        startService(i);
        handler.postDelayed(new Runnable() {
            @Override public void run() { refresh(); }
        }, 800L);
    }

    @Override
    protected void onActivityResult(int requestCode,
                                    int resultCode,
                                    Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VPN) {
            if (resultCode == RESULT_OK) {
                startService();
            } else {
                toast("VPN consent declined — monitor "
                        + "cannot run without it.");
            }
        }
    }

    private void saveConfig() {
        int port = 0;
        try {
            port = Integer.parseInt(upstreamPort.getText()
                    .toString().trim());
        } catch (Exception ignored) {
        }
        prefs().edit()
                .putInt("mode", modeGroup
                        .getCheckedRadioButtonId())
                .putInt("upstream_type", upstreamGroup
                        .getCheckedRadioButtonId())
                .putString("upstream_host", upstreamHost
                        .getText().toString().trim())
                .putInt("upstream_port", port)
                .putString("upstream_user", upstreamUser
                        .getText().toString().trim())
                .putString("upstream_pass", upstreamPass
                        .getText().toString())
                .putBoolean("fail_closed",
                        failClosedBox.isChecked())
                .putInt("default_route", routeGroup
                        .getCheckedRadioButtonId())
                .putString("app_routes", appRoutes.getText()
                        .toString())
                .putString("allow_hosts", allowHosts.getText()
                        .toString())
                .putString("block_hosts", blockHosts.getText()
                        .toString())
                .apply();
    }

    private void refresh() {
        status.setText(TrafficMonitorVpnService.statusLine
                + "\nUpstream health: "
                + TrafficMonitorVpnService.upstreamHealth);
        // 3.280: removal status stays current, incl.
        // after returning from system VPN settings
        // (Forget flips profile to not prepared).
        if (removeStatus != null) {
            removeStatus.setText(
                    (lastRemoveSummary == null ? ""
                            : lastRemoveSummary + "\n")
                    + VpnRemove280.statusLine(this));
        }
        if (alwaysOnStatus != null) {
            alwaysOnStatus.setText(VpnAlwaysOn268
                    .statusLine(this));
        }
        String filter = filterInput == null ? ""
                : filterInput.getText().toString()
                        .trim().toLowerCase();
        List<String> events =
                TrafficMonitorVpnService.eventsSnapshot();
        StringBuilder sb = new StringBuilder();
        for (int i = events.size() - 1; i >= 0; i--) {
            String line = events.get(i);
            if (!filter.isEmpty()
                    && !line.toLowerCase()
                            .contains(filter)) {
                continue;
            }
            sb.append(line).append('\n');
            if (sb.length() > 30000) break;
        }
        feed.setText(sb.length() == 0
                ? "(no traffic yet — start the monitor, "
                        + "then use any app)"
                : sb.toString());
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumedFlag = true;
        polling = true;
        // 3.274: returning from Psiphon with a pending
        // proxy-first chain -- if its proxy is live
        // now, start Control chaining through it.
        final VpnAutoConfig269.Plan cur = pendingPlan;
        if (cur != null && !chainWatching) {
            new Thread(new Runnable() {
                @Override public void run() {
                    final boolean live = VpnAutoConfig269
                            .probeLivePorts()
                            .contains(cur.port);
                    handler.post(new Runnable() {
                        @Override public void run() {
                            if (!live
                                    || pendingPlan == null) {
                                return;
                            }
                            pendingPlan = null;
                            String msg = VpnChain274
                                    .liveMessage(
                                            cur.label,
                                            cur.port);
                            if (autoStatus != null) {
                                autoStatus.setText(msg);
                            }
                            toast(msg);
                            startControlVpn();
                            refresh();
                        }
                    });
                }
            }, "vpn-chain-resume").start();
        }
        handler.post(new Runnable() {
            @Override public void run() {
                if (!polling) return;
                refresh();
                handler.postDelayed(this, 2000L);
            }
        });
    }

    @Override
    protected void onPause() {
        resumedFlag = false;
        polling = false;
        super.onPause();
    }

    // ---- small view helpers (house style) ----

    private int dp(int v) {
        return (int) (v * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.rgb(232, 240, 234));
        if (bold) {
            t.setTypeface(android.graphics.Typeface
                    .DEFAULT_BOLD);
        }
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        return b;
    }

    private RadioButton radio(String s, int id) {
        RadioButton r = new RadioButton(this);
        r.setText(s);
        r.setId(id);
        r.setTextColor(Color.rgb(232, 240, 234));
        return r;
    }

    private EditText input(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value == null ? "" : value);
        e.setTextColor(Color.rgb(232, 240, 234));
        e.setHintTextColor(Color.rgb(147, 163, 153));
        return e;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
