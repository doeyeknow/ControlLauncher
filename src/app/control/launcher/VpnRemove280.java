/* M1 provenance: exact-patch-java. Verbatim from patches/src/VpnRemove280.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.provider.Settings;

/**
 * 3.280 (Tim): "I need to be able to remove the vpn
 * profile"
 *
 * One Remove VPN profile action in the traffic monitor
 * (where VPN setup lives). It, in order:
 *  1. Persists an explicit removed/opt-out flag FIRST,
 *     so nothing can race back in: always-on auto-add
 *     (3.268 ensureAuto, monitor open + VPN start),
 *     first-open auto-configure (3.269), and system
 *     always-on restarts of the service all respect it
 *     until Tim explicitly sets up again (Start monitor,
 *     Auto-configure and start, Use <app> through
 *     Control, or Set Control always-on clear it).
 *  2. Stops Control's VPN tunnel / chaining (the
 *     pending proxy-first chain watch is cancelled by
 *     the activity before calling remove()).
 *  3. Clears always-on + lockdown for Control on every
 *     road available -- device/profile owner
 *     setAlwaysOnVpnPackage(null, false), else the
 *     privileged helper deleting the secure settings
 *     -- then reads the state back and reports what
 *     actually remains. Another app's always-on is
 *     never touched.
 *  4. Clears Control's saved VPN/chaining config
 *     (upstream type/host/port/user/pass/app, Psiphon
 *     preset, route, fail-closed, lockdown pref,
 *     auto-config summary) so next setup starts clean.
 *     Unrelated monitor settings (mode, allow/block
 *     hosts, per-app routes) are kept.
 *
 * Android ceiling, stated in the UI: a regular app
 * cannot delete its own system VPN profile entry.
 * The consent/profile in Settings > Network > VPN is
 * removed only by Forget there, so when the profile
 * is still prepared after steps 1-4 the caller opens
 * the system VPN settings with that instruction.
 * Removal is never claimed beyond what read-back
 * shows.
 */
public final class VpnRemove280 {

    public static final String MARKER =
            "vpn-remove-profile-3.280";
    public static final String PREF_REMOVED =
            "vpn_removed_opt_out";

    private VpnRemove280() {
    }

    // ---- pure logic (harness) ----

    /** Auto-add / auto-configure may run only if Tim
     *  has not removed the profile. */
    public static boolean autoAddAllowed(boolean removed) {
        return !removed;
    }

    /**
     * Opt-out state machine. Events: "remove" sets it,
     * "explicit-setup" clears it, anything automatic
     * ("auto") leaves it exactly as it is -- removal
     * sticks until Tim himself sets up again.
     */
    public static boolean optOutAfter(String event,
                                      boolean current) {
        if ("remove".equals(event)) return true;
        if ("explicit-setup".equals(event)) return false;
        return current;
    }

    /**
     * A system always-on restart (null intent or the
     * VpnService interface action) must not resurrect
     * a removed profile; an explicit ACTION_START from
     * Control's own UI is Tim setting up again.
     */
    public static boolean shouldRefuseStart(
            boolean removed, boolean explicitStart) {
        return removed && !explicitStart;
    }

    /**
     * How always-on can be cleared:
     *  already-clear    Control is not always-on
     *  other-app-leave  another app is always-on; the
     *                   removal must not touch it
     *  clear-owner      device/profile owner road
     *  clear-helper     privileged helper shell road
     *  manual-forget    no road but Settings > VPN >
     *                   Control > Forget
     */
    public static String clearDecision(boolean owner,
                                       String currentPkg,
                                       String ownPkg,
                                       boolean helperRunning) {
        if (currentPkg == null || currentPkg.isEmpty()) {
            return "already-clear";
        }
        if (!currentPkg.equals(ownPkg)) {
            return "other-app-leave";
        }
        if (owner) return "clear-owner";
        if (helperRunning) return "clear-helper";
        return "manual-forget";
    }

    /** Helper road: delete always-on, lockdown off,
     *  then read both back in the same shell call. */
    public static String shellClearCommand() {
        return "settings delete secure "
                + "always_on_vpn_app"
                + "; settings put secure "
                + "always_on_vpn_lockdown 0"
                + "; settings get secure "
                + "always_on_vpn_app"
                + "; settings get secure "
                + "always_on_vpn_lockdown";
    }

    /** Saved chaining config keys removal clears.
     *  Deliberately excludes mode / allow_hosts /
     *  block_hosts / app_routes (unrelated rules). */
    public static String[] configKeysToClear() {
        return new String[]{
                "upstream_type", "upstream_host",
                "upstream_port", "upstream_user",
                "upstream_pass", "upstream_app",
                "upstream_config_summary",
                "default_route", "fail_closed",
                "always_on_lockdown",
                "auto_config_done",
                "auto_config_summary"};
    }

    /**
     * Plain status Tim can check removal against.
     * prepared = VpnService.prepare() == null, i.e.
     * Android still holds Control's VPN consent/
     * profile (or another VPN holds the slot, which
     * also reads not-prepared -- wording says so).
     */
    public static String profileStatus(boolean prepared,
                                       String alwaysOn,
                                       String ownPkg,
                                       boolean lockdown,
                                       boolean running,
                                       boolean removed) {
        String ao = ownPkg != null
                && ownPkg.equals(alwaysOn)
                ? "Control"
                : alwaysOn == null || alwaysOn.isEmpty()
                        ? "none" : alwaysOn;
        return "VPN profile: "
                + (prepared
                        ? "present (consent held by "
                                + "Android; Forget in "
                                + "Settings > VPN removes "
                                + "it)"
                        : "not prepared (forgotten, or "
                                + "another VPN holds it)")
                + "\nAlways-on: " + ao
                + " · lockdown: "
                + (lockdown ? "on" : "off")
                + "\nTunnel: "
                + (running ? "running" : "stopped")
                + "\nRemoved/opt-out: "
                + (removed
                        ? "yes -- auto-add and "
                                + "auto-configure will "
                                + "not re-add it until you "
                                + "set up again"
                        : "no")
                + "\n" + MARKER;
    }

    /** Confirm text: consequences named up front. */
    public static String confirmText() {
        return "Remove Control's VPN profile?\n\n"
                + "This stops the VPN tunnel and any "
                + "chaining (Psiphon/upstream proxy), "
                + "clears always-on and lockdown for "
                + "Control where Control is allowed to "
                + "(device owner or privileged helper), "
                + "and clears the saved upstream/"
                + "fail-closed configuration. Auto-add "
                + "and auto-configure will NOT put it "
                + "back -- only you setting up again "
                + "will.\n\n"
                + "Android does not let an app delete "
                + "its own VPN profile entry, so the "
                + "last step is yours: system VPN "
                + "settings will open -- tap Control, "
                + "then Forget. Until you Forget, if "
                + "lockdown was on and could not be "
                + "cleared here, traffic can stay "
                + "blocked.";
    }

    // ---- device state ----

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(
                TrafficMonitorVpnService.PREFS,
                Context.MODE_PRIVATE);
    }

    public static boolean isRemoved(Context ctx) {
        try {
            return prefs(ctx).getBoolean(PREF_REMOVED,
                    false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Tim explicitly setting up again clears removal. */
    public static void clearRemovedForExplicitSetup(
            Context ctx) {
        try {
            if (isRemoved(ctx)) {
                prefs(ctx).edit()
                        .putBoolean(PREF_REMOVED, false)
                        .apply();
            }
            VpnAlwaysOn268.resetAutoThrottle();
        } catch (Throwable ignored) {
        }
    }

    public static boolean profilePrepared(Context ctx) {
        try {
            return VpnService.prepare(ctx) == null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean lockdownSecure(Context ctx) {
        try {
            return Settings.Secure.getInt(
                    ctx.getContentResolver(),
                    "always_on_vpn_lockdown", 0) != 0;
        } catch (Throwable t) {
            return VpnAlwaysOn268.lockdownPref(ctx);
        }
    }

    public static String statusLine(Context ctx) {
        return profileStatus(profilePrepared(ctx),
                VpnAlwaysOn268.currentAlwaysOn(ctx),
                ctx.getPackageName(),
                lockdownSecure(ctx),
                TrafficMonitorVpnService.running,
                isRemoved(ctx));
    }

    public static final class Result {
        public String summary = "";
        public boolean stillPrepared;
        public boolean alwaysOnCleared;
    }

    /**
     * The removal flow. Call off the UI thread (the
     * helper shell road can block). Caller cancels any
     * pending proxy-first chain first, then opens
     * system VPN settings if stillPrepared.
     */
    public static Result remove(Context ctx) {
        Result r = new Result();
        StringBuilder sb = new StringBuilder();
        Context app = ctx.getApplicationContext();
        String own = app.getPackageName();

        // 1. Opt-out first: no auto road or system
        //    restart can race the removal.
        SharedPreferences.Editor e = prefs(app).edit()
                .putBoolean(PREF_REMOVED, true);
        // 4. Clear saved chaining config (clean next
        //    setup); unrelated rules kept.
        e.putInt("upstream_type",
                        TrafficRules.UPSTREAM_NONE)
                .putString("upstream_host", "")
                .putInt("upstream_port", 0)
                .putString("upstream_user", "")
                .putString("upstream_pass", "")
                .putString("upstream_app", "")
                .putString("upstream_config_summary", "")
                .putInt("default_route",
                        TrafficRules.ROUTE_DIRECT)
                .putBoolean("fail_closed", false)
                .putBoolean("always_on_lockdown", false)
                .putBoolean("auto_config_done", false)
                .putString("auto_config_summary",
                        "VPN profile removed. "
                                + "Auto-configure will "
                                + "not re-add it until "
                                + "you tap Auto-configure "
                                + "or Start again. "
                                + MARKER);
        e.apply();
        VpnAlwaysOn268.resetAutoThrottle();

        // 2. Stop tunnel / chaining.
        try {
            Intent stop = new Intent(app,
                    TrafficMonitorVpnService.class);
            stop.setAction(TrafficMonitorVpnService
                    .ACTION_STOP);
            app.startService(stop);
            sb.append("Tunnel stop sent. ");
        } catch (Throwable t) {
            sb.append("Tunnel stop failed: ")
                    .append(t).append(". ");
        }

        // 2b. 3.286 stabilization: Control has
        //     three VpnServices (traffic monitor,
        //     ad-filter Dns, mesh Nat). Removal
        //     used to stop only the monitor, so
        //     the VPN returned via parked-filter
        //     restore / mesh NAT. Stop and clear
        //     all three; explicit re-enable of
        //     filter/mesh by Tim still works.
        try {
            Class<?> mesh = Class.forName(
                    "app.control.launcher"
                            + ".MeshInternet");
            mesh.getMethod("stopNat",
                    Context.class, boolean.class)
                    .invoke(null, app, false);
        } catch (Throwable ignored) {
        }
        try {
            Intent stopFilter = new Intent();
            stopFilter.setClassName(app,
                    "app.control.launcher"
                            + ".DnsVpnService");
            stopFilter.setAction(
                    "app.control.launcher"
                            + ".STOP_FILTER");
            app.startService(stopFilter);
        } catch (Throwable ignored) {
        }
        try {
            app.getSharedPreferences(
                    "control_prefs",
                    Context.MODE_PRIVATE).edit()
                    .putBoolean("filter_on", false)
                    .putBoolean("filter_parked",
                            false)
                    .putBoolean("mesh_nat_on",
                            false)
                    .commit();
            sb.append("Ad-filter and mesh-NAT "
                    + "VPNs stopped and cleared. ");
        } catch (Throwable t) {
            sb.append("Filter/mesh VPN clear "
                    + "failed: ").append(t)
                    .append(". ");
        }

        // 3. Clear always-on + lockdown, every road,
        //    then read back what actually remains.
        boolean helper = false;
        try {
            helper = PrivilegedHelperClient.isRunning();
        } catch (Throwable ignored) {
        }
        String before = VpnAlwaysOn268
                .currentAlwaysOn(app);
        String decision = clearDecision(
                VpnAlwaysOn268.isOwner(app), before, own,
                helper);
        if ("clear-owner".equals(decision)) {
            try {
                DevicePolicyManager dpm =
                        (DevicePolicyManager)
                        app.getSystemService(Context
                                .DEVICE_POLICY_SERVICE);
                ComponentName admin = new ComponentName(
                        app, "app.control.launcher"
                                + ".AdminReceiver");
                dpm.setAlwaysOnVpnPackage(admin, null,
                        false);
                sb.append("Always-on cleared via "
                        + "device owner. ");
            } catch (Throwable t) {
                sb.append("Owner clear failed: ")
                        .append(t).append(". ");
            }
        } else if ("clear-helper".equals(decision)) {
            try {
                PrivilegedHelperClient.Result res =
                        PrivilegedHelperClient
                                .shellContent(
                                        shellClearCommand());
                sb.append("Always-on clear sent via "
                        + "helper (read-back: ")
                        .append(res == null ? "?"
                                : res.message.trim())
                        .append("). ");
            } catch (Throwable t) {
                sb.append("Helper clear failed: ")
                        .append(t).append(". ");
            }
        } else if ("other-app-leave".equals(decision)) {
            sb.append("Always-on belongs to ")
                    .append(before)
                    .append(" -- left untouched. ");
        } else if ("manual-forget".equals(decision)) {
            sb.append("Always-on is Control but no "
                    + "owner/helper road can clear it "
                    + "from here -- Forget in system "
                    + "VPN settings clears it. ");
        } else {
            sb.append("Always-on was not set to "
                    + "Control. ");
        }
        String after = VpnAlwaysOn268
                .currentAlwaysOn(app);
        r.alwaysOnCleared = !own.equals(after);
        sb.append("Always-on now: ")
                .append(after == null || after.isEmpty()
                        ? "none" : after)
                .append(", lockdown ")
                .append(lockdownSecure(app)
                        ? "on" : "off")
                .append(". Saved upstream/fail-closed "
                        + "config cleared; removal will "
                        + "stick (no auto re-add). ");

        r.stillPrepared = profilePrepared(app);
        if (r.stillPrepared) {
            sb.append("Android still holds the VPN "
                    + "profile entry -- tap Control, "
                    + "then Forget, in the system VPN "
                    + "settings now opening. That last "
                    + "step cannot be done by the app.");
        } else {
            sb.append("Profile no longer prepared -- "
                    + "nothing left to Forget.");
        }
        r.summary = sb.toString();
        return r;
    }
}
