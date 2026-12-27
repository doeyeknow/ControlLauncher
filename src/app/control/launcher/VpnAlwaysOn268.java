/* M1 provenance: exact-patch-java. Verbatim from patches/src/VpnAlwaysOn268.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.List;

/**
 * 3.268 (Tim): automatically add Control's VPN to
 * always-on ("always use") in Settings, and use another
 * VPN through Control.
 *
 * Android rules, plainly: a normal app cannot set
 * always-on for itself. The roads that exist:
 *  1. Device/profile owner: DevicePolicyManager
 *     .setAlwaysOnVpnPackage — fully automatic.
 *  2. Privileged helper (ADB shell): settings put secure
 *     always_on_vpn_app — attempted automatically in the
 *     background, read back to verify.
 *  3. Otherwise one tap opens Settings > VPN where the
 *     user flips Always-on for Control (the service
 *     declares SUPPORTS_ALWAYS_ON, TrafficMonitor only,
 *     so the system choice is deterministic).
 *
 * Another VPN through Control: Android allows ONE active
 * VpnService, so the other VPN app cannot hold its own
 * TUN beside Control. It runs through Control instead:
 * its package is excluded from Control's TUN (no loop),
 * and Control chains traffic to its local proxy endpoint
 * (Psiphon SOCKS preset, or SOCKS5/HTTP endpoint entered
 * in the monitor screen), default route via upstream,
 * fail-closed so traffic does not leak direct.
 */
public final class VpnAlwaysOn268 {

    public static final String MARKER = "vpn-always-on-3.268";
    private static final long AUTO_THROTTLE_MS = 6L * 3600L * 1000L;
    private static volatile long lastAutoAttempt;

    private VpnAlwaysOn268() {
    }

    // ---- pure logic (harness) ----

    /** already / set-owner / helper-shell / open-settings */
    public static String decision(boolean owner,
                                  String currentPkg,
                                  String ownPkg,
                                  boolean helperRunning) {
        if (ownPkg != null && ownPkg.equals(currentPkg)) {
            return "already";
        }
        if (owner) return "set-owner";
        if (helperRunning) return "helper-shell";
        return "open-settings";
    }

    /** Upstream type preset for a known VPN app, else -1. */
    public static int upstreamPresetFor(String pkg) {
        if (pkg == null) return -1;
        String p = pkg.toLowerCase();
        if (p.contains("psiphon")) {
            return TrafficRules.UPSTREAM_PSIPHON;
        }
        return -1;
    }

    public static boolean shouldAutoAttempt(long now,
                                            long last) {
        return last <= 0 || now - last >= AUTO_THROTTLE_MS;
    }

    public static String shellCommand(String pkg,
                                      boolean lockdown) {
        return "settings put secure always_on_vpn_app "
                + pkg
                + "; settings put secure "
                + "always_on_vpn_lockdown "
                + (lockdown ? "1" : "0")
                + "; settings get secure "
                + "always_on_vpn_app";
    }

    // ---- device state ----

    private static ComponentName admin(Context ctx) {
        return new ComponentName(ctx,
                "app.control.launcher.AdminReceiver");
    }

    public static boolean isOwner(Context ctx) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                    ctx.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            return dpm != null
                    && (dpm.isDeviceOwnerApp(
                            ctx.getPackageName())
                        || dpm.isProfileOwnerApp(
                            ctx.getPackageName()));
        } catch (Throwable t) {
            return false;
        }
    }

    public static String currentAlwaysOn(Context ctx) {
        try {
            if (isOwner(ctx)) {
                DevicePolicyManager dpm =
                        (DevicePolicyManager)
                        ctx.getSystemService(Context
                                .DEVICE_POLICY_SERVICE);
                String pkg = dpm.getAlwaysOnVpnPackage(
                        admin(ctx));
                if (pkg != null) return pkg;
            }
        } catch (Throwable ignored) {
        }
        try {
            return Settings.Secure.getString(
                    ctx.getContentResolver(),
                    "always_on_vpn_app");
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean lockdownPref(Context ctx) {
        return ctx.getSharedPreferences(
                TrafficMonitorVpnService.PREFS,
                Context.MODE_PRIVATE)
                .getBoolean("always_on_lockdown", false);
    }

    public static String statusLine(Context ctx) {
        String cur = currentAlwaysOn(ctx);
        boolean own = ctx.getPackageName().equals(cur);
        return "Always-on VPN: "
                + (own ? "Control (set)"
                        : cur == null || cur.isEmpty()
                                ? "none set"
                                : cur)
                + " · owner: " + (isOwner(ctx) ? "yes" : "no")
                + " · lockdown: "
                + (lockdownPref(ctx) ? "on" : "off")
                + " · " + MARKER;
    }

    /**
     * Automatic attempt (Tim): owner road immediately,
     * helper-shell road in background, throttled. Never
     * opens Settings unasked. Returns decision taken.
     */
    /** 3.280: explicit setup/removal resets the
     *  auto-attempt throttle so Tim's own tap is
     *  never swallowed by it. */
    public static void resetAutoThrottle() {
        lastAutoAttempt = 0;
    }

    public static String ensureAuto(final Context ctx) {
        try {
            // 3.280: Tim removed the VPN profile --
            // auto-add must not silently put always-on
            // back. Only explicit setup clears this.
            if (!VpnRemove280.autoAddAllowed(
                    VpnRemove280.isRemoved(ctx))) {
                return "removed-opt-out";
            }
            boolean helper = false;
            try {
                helper = PrivilegedHelperClient.isRunning();
            } catch (Throwable ignored) {
            }
            String d = decision(isOwner(ctx),
                    currentAlwaysOn(ctx),
                    ctx.getPackageName(), helper);
            if ("already".equals(d)) return d;
            long now = System.currentTimeMillis();
            if (!shouldAutoAttempt(now, lastAutoAttempt)) {
                return "throttled";
            }
            lastAutoAttempt = now;
            if ("set-owner".equals(d)) {
                return setViaOwner(ctx) ? "set-owner"
                        : "owner-failed";
            }
            if ("helper-shell".equals(d)) {
                final Context app =
                        ctx.getApplicationContext();
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            PrivilegedHelperClient
                                    .shellContent(
                                            shellCommand(
                                                    app.getPackageName(),
                                                    lockdownPref(app)));
                        } catch (Throwable ignored) {
                        }
                    }
                }, "vpn-always-on").start();
                return d;
            }
            return d;
        } catch (Throwable t) {
            return "error";
        }
    }

    public static boolean setViaOwner(Context ctx) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                    ctx.getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            if (dpm == null) return false;
            dpm.setAlwaysOnVpnPackage(admin(ctx),
                    ctx.getPackageName(), lockdownPref(ctx));
            return ctx.getPackageName().equals(
                    dpm.getAlwaysOnVpnPackage(admin(ctx)));
        } catch (Throwable t) {
            return false;
        }
    }

    public static void openVpnSettings(Context ctx) {
        try {
            Intent i = new Intent(
                    Settings.ACTION_VPN_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Throwable t) {
            try {
                Intent i = new Intent(
                        Settings.ACTION_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Throwable ignored) {
            }
        }
    }

    // ---- another VPN through Control ----

    /** Installed VPN apps (VpnService providers), not us. */
    public static List<String[]> detectVpnApps(Context ctx) {
        List<String[]> out = new ArrayList<>();
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent probe = new Intent(
                    "android.net.VpnService");
            List<ResolveInfo> found =
                    pm.queryIntentServices(probe, 0);
            if (found == null) return out;
            for (ResolveInfo ri : found) {
                if (ri.serviceInfo == null) continue;
                String pkg = ri.serviceInfo.packageName;
                if (pkg == null || pkg.equals(
                        ctx.getPackageName())) {
                    continue;
                }
                boolean dup = false;
                for (String[] e : out) {
                    if (e[0].equals(pkg)) dup = true;
                }
                if (dup) continue;
                String label = pkg;
                try {
                    label = String.valueOf(pm
                            .getApplicationLabel(pm
                                    .getApplicationInfo(pkg,
                                            0)));
                } catch (Throwable ignored) {
                }
                out.add(new String[]{pkg, label});
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /**
     * Route through another VPN app: exclude its package
     * from Control's TUN, apply known proxy preset,
     * default route via upstream, fail-closed.
     */
    public static String applyUpstreamApp(Context ctx,
                                          String pkg) {
        // 3.280: picking an upstream app is Tim
        // explicitly setting up again.
        VpnRemove280.clearRemovedForExplicitSetup(ctx);
        SharedPreferences p = ctx.getSharedPreferences(
                TrafficMonitorVpnService.PREFS,
                Context.MODE_PRIVATE);
        SharedPreferences.Editor e = p.edit()
                .putString("upstream_app", pkg)
                .putInt("default_route",
                        TrafficRules.ROUTE_VPN)
                .putBoolean("fail_closed", true);
        int preset = upstreamPresetFor(pkg);
        if (preset >= 0) {
            e.putInt("upstream_type", preset);
        }
        e.apply();
        if (preset == TrafficRules.UPSTREAM_PSIPHON) {
            return pkg + " excluded from Control TUN; "
                    + "traffic chains via Psiphon SOCKS "
                    + "127.0.0.1:1080, fail-closed. "
                    + "Start Psiphon in proxy mode, then "
                    + "Start/Apply the monitor.";
        }
        return pkg + " excluded from Control TUN "
                + "(no loop). Enter its SOCKS5/HTTP "
                + "endpoint below if it offers one; "
                + "a VPN app with no local proxy cannot "
                + "carry traffic beside Control (one "
                + "VpnService rule).";
    }
}
