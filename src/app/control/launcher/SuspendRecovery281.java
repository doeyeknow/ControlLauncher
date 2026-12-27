package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 3.281 (Tim: "Why are a bunch of apps being
 * suspended by the work policy").
 *
 * Root cause: the original PowerSuspension feature.
 * As device owner, engageSync() calls
 * DevicePolicyManager.setPackagesSuspended(admin,
 * targets, true) where targets = EVERY enabled
 * non-system app that is not protected/allowlisted
 * -- a bunch of apps by design. Android shows that
 * suspension with its generic "suspended by your
 * work policy" wording even though there is no work
 * profile; Control itself is the policy.
 *
 * Why it fired without Tim choosing it:
 *  - suspend_in_saver and suspend_in_grip_sleep
 *    defaulted TRUE in PowerSuspension (pref absent
 *    = on), so power saver / grip sleep suspended
 *    everything out of the box.
 *  - "face down" (OrientationDisplayService) and
 *    "extreme shutdown" (HardwarePower) engaged
 *    with no toggle at all.
 *  - Reasons persist in prefs (suspend_reasons);
 *    release only unsuspends when the LAST reason
 *    clears, reconcile() only runs at boot and
 *    only drops grip/face-down, so one stuck
 *    reason (service died, mode never exited)
 *    leaves the whole list suspended indefinitely.
 *
 * Fix, scoped and opt-in:
 *  1. engageSync is gated here (smali hook at its
 *     top): automatic reasons need Tim's explicit
 *     toggle on (saver/grip prefs, now default
 *     OFF in smali); face-down/extreme need one of
 *     those toggles on as the opt-in; "manual"
 *     (Suspend now test tap) is explicit and
 *     clears the opt-out.
 *  2. Recovery ("Unsuspend apps / clear work
 *     policy", Device admin + Suspended apps
 *     dialog): opt-out persisted FIRST, saver/grip
 *     toggles forced off, reasons cleared, then
 *     unsuspends the suspended_by_power list plus
 *     every other suspended user app found (clone
 *     pairs left alone -- D/O badge owns those),
 *     clears the app-related user restrictions
 *     Control's policy screen can add, and reports
 *     count + names with read-back. Android does
 *     not tell an owner which admin suspended an
 *     app, so the confirm says plainly that apps
 *     another admin suspended in this profile
 *     would also be unsuspended.
 *  3. One-time auto-recovery on first 3.281 home
 *     launch if power-suspended apps/reasons are
 *     stuck: same recovery, toast with count, so
 *     Tim is not left hunting a button while his
 *     apps are suspended. Runs once (pref), never
 *     re-applies suspension, and the opt-out it
 *     sets sticks until Tim explicitly turns a
 *     suspend toggle back on or taps Suspend now.
 *
 * Lock task / kiosk (3.277) is not the cause: it
 * only whitelists Control + IME in lock task and
 * never suspends packages; apps outside lock task
 * are unaffected once lock task exits. D/O badge
 * and Reset debugged apps suspend only the one
 * copy being turned off, never a list.
 */
public final class SuspendRecovery281 {

    public static final String MARKER =
            "work-policy-unsuspend-3.281";
    public static final String MARKER_282 =
            "suspend-foreground-guard-3.282";
    public static final String PREF_OPT_OUT =
            "suspend_opt_out_281";
    private static final String PREF_AUTO_DONE =
            "suspend_auto_recovery_281_done";
    private static final String PREFS = "control_prefs";

    private SuspendRecovery281() {
    }

    // ---- pure logic (harness) ----

    /**
     * May PowerSuspension engage for this reason?
     * manual = Tim tapped Suspend now (explicit).
     * Automatic reasons need his toggle on; the
     * recovery opt-out blocks every automatic road
     * until he explicitly re-enables one.
     */
    public static boolean engageAllowed(String reason,
                                        boolean optOut,
                                        boolean saverOn,
                                        boolean gripOn) {
        return engageAllowed(reason, optOut,
                saverOn, gripOn, false);
    }

    /** 3.282 (Tim: something triggering app
     *  close): suspendTargets has no foreground
     *  exclusion, so an automatic engage while an
     *  app is open suspends the foreground app
     *  itself -- it closes with the work-policy
     *  message. Automatic engage is refused while
     *  the return watcher is armed for an open
     *  app; manual Suspend now stays explicit. */
    public static boolean engageAllowed(String reason,
                                        boolean optOut,
                                        boolean saverOn,
                                        boolean gripOn,
                                        boolean appOpen) {
        if ("manual".equals(reason)) return true;
        if (appOpen) return false;
        if (optOut) return false;
        if ("power saver".equals(reason)) return saverOn;
        if ("grip sleep".equals(reason)) return gripOn;
        // face down / extreme shutdown / anything
        // else automatic: only with an explicit
        // suspend toggle on as the opt-in.
        return saverOn || gripOn;
    }

    /** Opt-out state machine: recovery sets it,
     *  explicit re-enable (toggle on / Suspend now)
     *  clears it, automatic events never touch it. */
    public static boolean optOutAfter(String event,
                                      boolean current) {
        if ("recover".equals(event)) return true;
        if ("explicit-enable".equals(event)) {
            return false;
        }
        return current;
    }

    /** Recovery scope for one package: never Control
     *  itself, never a debuggable clone copy, never
     *  an original whose clone is installed (the
     *  D/O badge owns that pair's suspended state),
     *  never a system app. Everything else that is
     *  suspended (or on the power list) is freed. */
    public static boolean shouldUnsuspend(String pkg,
                                          String ownPkg,
                                          boolean system,
                                          boolean cloneInstalled) {
        if (pkg == null || pkg.equals(ownPkg)) {
            return false;
        }
        if (pkg.endsWith(".clone")) return false;
        if (cloneInstalled) return false;
        return !system;
    }

    /** 3.289: never suspend/hide/disable.
     *  Tim 2026-12-24: Maps blocked by work
     *  policy on 3.287. PowerSuspension
     *  targets exclude FLAG_SYSTEM and
     *  FLAG_UPDATED_SYSTEM_APP, so a
     *  preinstalled Maps was NOT classified
     *  suspendable there (a user-installed
     *  Maps would be); the D/O setPkgEnabled
     *  road and Device-owner policies screen
     *  suspend any package, and recovery
     *  excluded every system/updated-system
     *  app, so a suspended Maps was never
     *  freed -- why 3.281 recovery failed
     *  for Maps. Protected packages are now
     *  excluded from every suspend road and
     *  always freed by recovery/launch
     *  guard. Suspension protection only;
     *  no certification spoofing. */
    public static final String[] PROTECTED_289 = {
            "com.google.android.apps.maps",
            "com.android.vending",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.android.chrome",
            "com.google.android.webview",
            "com.android.webview",
            "com.google.android.inputmethod.latin",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.android.settings",
            "com.android.systemui",
            // 3.320: camera packages are
            // protected core -- never
            // suspended/hidden/disabled,
            // always freed by recovery.
            "com.motorola.camera5",
            "com.motorola.camera3",
            "com.motorola.camera2",
            "com.android.camera2",
            "com.android.camera",
            "com.google.android.GoogleCamera",
            "com.google.android.apps.camera",
            "org.codeaurora.snapcam",
            "com.sec.android.app.camera"};

    public static boolean isProtected289(
            String pkg) {
        if (pkg == null) return false;
        for (String p : PROTECTED_289) {
            if (p.equals(pkg)) return true;
        }
        return false;
    }

    /** Recovery scope 3.289: protected always
     *  freed (even system/updated-system,
     *  even with a debuggable clone);
     *  power-listed freed; non-system freed;
     *  other system apps and non-protected
     *  clone-pair originals left alone. */
    public static boolean shouldUnsuspend289(
            String pkg, String ownPkg,
            boolean system,
            boolean cloneInstalled,
            boolean powerListed) {
        if (pkg == null || pkg.equals(ownPkg)) {
            return false;
        }
        if (pkg.endsWith(".clone")) return false;
        if (isProtected289(pkg)) return true;
        if (cloneInstalled) return false;
        if (powerListed) return true;
        return !system;
    }

    /** Filter PowerSuspension targets:
     *  protected packages can never be
     *  suspended even when user-installed
     *  (no system flag). Hooked in smali at
     *  suspendTargets return. */
    public static java.util.List<String>
            filterTargets289(
                    java.util.List<String> in) {
        java.util.List<String> out =
                new ArrayList<>();
        if (in != null) {
            for (String pkg : in) {
                if (!isProtected289(pkg)) {
                    out.add(pkg);
                }
            }
        }
        return out;
    }

    /** Pure module gate: suspension module
     *  OFF (default) blocks every reason,
     *  manual included. ON still needs the
     *  existing explicit toggle/opt-out
     *  rules. */
    public static boolean engageAllowed289(
            boolean moduleOn, String reason,
            boolean optOut, boolean saverOn,
            boolean gripOn, boolean appOpen) {
        if (!moduleOn) return false;
        return engageAllowed(reason, optOut,
                saverOn, gripOn, appOpen);
    }

    /** App-related restrictions the Device owner
     *  policies screen can add; recovery clears
     *  exactly these, nothing else (factory-reset /
     *  safe-boot / user restrictions are left as
     *  Tim set them). */
    public static String[] appRestrictionsToClear() {
        return new String[]{
                "no_install_apps",
                "no_uninstall_apps",
                "no_install_unknown_sources",
                "no_control_apps",
                "ensure_verify_apps"};
    }

    public static String confirmText() {
        return "Unsuspend apps and clear Control's "
                + "work policy?\n\n"
                + "Control suspended a bunch of apps "
                + "as device owner (power saver / "
                + "grip sleep / face down -- Android "
                + "calls that \"suspended by your "
                + "work policy\"). This unsuspends "
                + "every app Control suspended that "
                + "way, plus any other suspended "
                + "user app it finds, turns the "
                + "auto-suspend toggles off, and "
                + "clears the app install/uninstall/"
                + "control restrictions Control's "
                + "policy screen can add. It also "
                + "re-enables the camera if "
                + "Control's device-owner policy "
                + "disabled it (extreme power "
                + "profile / policy toggle).\n\n"
                + "It will NOT re-suspend anything on "
                + "its own -- only you turning a "
                + "suspend toggle back on, or tapping "
                + "Suspend now, re-enables it. "
                + "Debuggable clone copies are left "
                + "alone (the D/O badge owns those). "
                + "Android does not say which admin "
                + "suspended an app, so if another "
                + "admin or work profile suspended "
                + "apps in this profile, those would "
                + "be unsuspended too.";
    }

    // ---- device state ----

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    public static boolean isOptedOut(Context ctx) {
        try {
            return prefs(ctx).getBoolean(PREF_OPT_OUT,
                    false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Gate hooked at the top of
     *  PowerSuspension.engageSync. Manual engage
     *  is Tim explicitly asking, so it clears the
     *  opt-out; automatic engage reads the toggles
     *  with default OFF (absent pref = never chose
     *  it = off, matching the smali default fix). */
    public static boolean engageAllowed(Context ctx,
                                        String reason) {
        try {
            prefs(ctx).edit().putString(
                    "suspend_last_trigger_289",
                    reason + " @ "
                            + System
                                    .currentTimeMillis())
                    .apply();
            if (!Modules.isEnabled(ctx,
                    Modules.APP_SUSPENSION)) {
                // Module OFF (default): Control
                // never suspends, manual
                // included. Sweep stranded apps.
                sweepOnModuleOff289(ctx);
                return false;
            }
            if ("manual".equals(reason)) {
                if (isOptedOut(ctx)) {
                    prefs(ctx).edit()
                            .putBoolean(PREF_OPT_OUT,
                                    false)
                            .apply();
                }
                return true;
            }
            SharedPreferences p = prefs(ctx);
            return engageAllowed(reason,
                    p.getBoolean(PREF_OPT_OUT, false),
                    p.getBoolean("suspend_in_saver",
                            false),
                    p.getBoolean("suspend_in_grip_sleep",
                            false),
                    AppMask.watchingPackage()
                            != null);
        } catch (Throwable t) {
            // Fail closed: never suspend a bunch of
            // apps because the gate itself broke.
            return false;
        }
    }

    /** Tim turning a suspend toggle ON is explicit
     *  re-enable; hooked from the ring setter path
     *  via SettingsRing. Turning one off changes
     *  nothing about the opt-out. */
    public static void noteExplicitToggle(Context ctx,
                                          boolean on) {
        try {
            if (on && isOptedOut(ctx)) {
                prefs(ctx).edit()
                        .putBoolean(PREF_OPT_OUT, false)
                        .apply();
            }
        } catch (Throwable ignored) {
        }
    }

    private static ComponentName admin(Context ctx) {
        return new ComponentName(ctx,
                "app.control.launcher.AdminReceiver");
    }

    private static DevicePolicyManager dpm(Context ctx) {
        return (DevicePolicyManager) ctx.getSystemService(
                Context.DEVICE_POLICY_SERVICE);
    }

    private static boolean isOwner(Context ctx) {
        try {
            DevicePolicyManager d = dpm(ctx);
            return d != null && (d.isDeviceOwnerApp(
                    ctx.getPackageName())
                    || d.isProfileOwnerApp(
                            ctx.getPackageName()));
        } catch (Throwable t) {
            return false;
        }
    }

    /** Packages recovery would free right now:
     *  suspended_by_power list union FLAG_SUSPENDED
     *  user apps, clone pairs excluded. */
    public static List<String> suspendedTargets(
            Context ctx) {
        LinkedHashSet<String> out =
                new LinkedHashSet<>();
        try {
            PackageManager pm = ctx.getPackageManager();
            Set<String> power = prefs(ctx).getStringSet(
                    "suspended_by_power",
                    Collections.<String>emptySet());
            List<ApplicationInfo> apps = pm
                    .getInstalledApplications(
                            PackageManager
                                    .MATCH_UNINSTALLED_PACKAGES);
            Set<String> installed = new TreeSet<>();
            for (ApplicationInfo info : apps) {
                if (info.packageName != null) {
                    installed.add(info.packageName);
                }
            }
            for (ApplicationInfo info : apps) {
                String pkg = info.packageName;
                boolean suspended = (info.flags
                        & ApplicationInfo.FLAG_SUSPENDED)
                        != 0;
                if (!suspended && !power.contains(pkg)
                        && !(isProtected289(pkg)
                                && isHidden289(ctx,
                                        pkg))) {
                    continue;
                }
                boolean system = (info.flags
                        & ApplicationInfo.FLAG_SYSTEM) != 0
                        || (info.flags
                        & ApplicationInfo
                                .FLAG_UPDATED_SYSTEM_APP)
                                != 0;
                if (shouldUnsuspend289(pkg,
                        ctx.getPackageName(), system,
                        installed.contains(pkg
                                + ".clone"),
                        power.contains(pkg))) {
                    out.add(pkg);
                }
            }
            // Power-list entries no longer installed
            // need no unsuspend; installed ones are
            // already covered above.
        } catch (Throwable ignored) {
        }
        List<String> list = new ArrayList<>(out);
        Collections.sort(list);
        return list;
    }

    public static final class Result {
        public String summary = "";
        public int unsuspended;
        public List<String> names =
                new ArrayList<>();
        public List<String> stillSuspended =
                new ArrayList<>();
    }

    /**
     * The recovery. Call off the UI thread.
     * Opt-out + toggles off + reasons cleared FIRST
     * so no automatic road can race back in, then
     * unsuspend with read-back, then clear the
     * app restrictions. Never claims more than
     * read-back shows.
     */
    public static Result recover(Context ctx) {
        Result r = new Result();
        Context app = ctx.getApplicationContext();
        StringBuilder sb = new StringBuilder();

        List<String> targets = suspendedTargets(app);

        prefs(app).edit()
                .putBoolean(PREF_OPT_OUT, true)
                .putBoolean("suspend_in_saver", false)
                .putBoolean("suspend_in_grip_sleep",
                        false)
                .putStringSet("suspend_reasons",
                        Collections.<String>emptySet())
                .apply();

        // 3.320: Unsuspend-all also
        // re-enables the camera (explicit
        // toggle off + Control policy
        // cleared). Another admin's policy
        // stays, named in the summary.
        String camera320 = CameraPolicy320
                .enableCamera320(app,
                        "unsuspend all");
        if (!isOwner(app)) {
            sb.append("Control is not device/profile "
                    + "owner here, so it cannot "
                    + "unsuspend apps itself. "
                    + targets.size()
                    + " suspended user app(s) found. "
                    + "If a work profile or another "
                    + "admin suspended them, remove "
                    + "that profile/admin in Android "
                    + "Settings > Passwords & accounts "
                    + "> Work profile, or Settings > "
                    + "Security > Device admin apps. "
                    + "Auto-suspend is now off and "
                    + "opted out either way. ");
            sb.append(camera320).append(". ");
            r.summary = sb.toString() + MARKER;
            return r;
        }

        DevicePolicyManager d = dpm(app);
        ComponentName admin = admin(app);
        for (String pkg : targets) {
            if (isProtected289(pkg)) {
                try {
                    d.setApplicationHidden(admin,
                            pkg, false);
                } catch (Throwable ignored) {
                }
            }
        }
        if (!targets.isEmpty()) {
            try {
                String[] refused = d.setPackagesSuspended(
                        admin,
                        targets.toArray(new String[0]),
                        false);
                if (refused != null) {
                    for (String p : refused) {
                        r.stillSuspended.add(p);
                    }
                }
            } catch (Throwable t) {
                sb.append("Unsuspend call failed: ")
                        .append(t).append(". ");
            }
            // Read back: count only what is really
            // no longer suspended.
            for (String pkg : targets) {
                boolean still;
                try {
                    still = d.isPackageSuspended(admin,
                            pkg);
                } catch (Throwable t) {
                    still = r.stillSuspended
                            .contains(pkg);
                }
                if (still) {
                    if (!r.stillSuspended.contains(pkg)) {
                        r.stillSuspended.add(pkg);
                    }
                } else {
                    r.unsuspended++;
                    r.names.add(pkg);
                }
            }
        }
        // Power list cleared only for what freed;
        // anything still suspended stays listed so
        // a later recovery/boot reconcile sees it.
        prefs(app).edit()
                .putStringSet("suspended_by_power",
                        new TreeSet<>(r.stillSuspended))
                .apply();

        int cleared = 0;
        for (String restriction
                : appRestrictionsToClear()) {
            try {
                d.clearUserRestriction(admin,
                        restriction);
                cleared++;
            } catch (Throwable ignored) {
            }
        }

        sb.append(camera320).append(". ");
        sb.append("Unsuspended ").append(r.unsuspended)
                .append(" app(s)");
        if (!r.names.isEmpty()) {
            sb.append(": ");
            int show = Math.min(r.names.size(), 12);
            for (int i = 0; i < show; i++) {
                if (i > 0) sb.append(", ");
                sb.append(r.names.get(i));
            }
            if (r.names.size() > show) {
                sb.append(", +")
                        .append(r.names.size() - show)
                        .append(" more");
            }
        }
        sb.append(". Auto-suspend toggles off, "
                + "opt-out set -- nothing re-suspends "
                + "until you turn a toggle back on or "
                + "tap Suspend now. Cleared ")
                .append(cleared)
                .append(" app restriction(s).");
        if (!r.stillSuspended.isEmpty()) {
            sb.append(" Still suspended (Android "
                    + "refused): ")
                    .append(r.stillSuspended)
                    .append('.');
        }
        r.summary = sb.toString() + " " + MARKER;
        return r;
    }

    /** Confirm-then-recover UI, shared by Device
     *  admin category and the Suspended apps
     *  dialog. Result shown as a dialog so the
     *  count/names are readable, not a toast flash. */
    public static void confirmAndRecover(
            final Activity activity) {
        if (activity == null) return;
        new AlertDialog.Builder(activity)
                .setTitle("Unsuspend apps / clear "
                        + "work policy")
                .setMessage(confirmText())
                .setPositiveButton("Unsuspend",
                        (dialog, which) -> {
                            new Thread(() -> {
                                final Result r = recover(
                                        activity);
                                activity.runOnUiThread(
                                        () -> new AlertDialog
                                                .Builder(
                                                        activity)
                                                .setTitle(
                                                        "Work "
                                                        + "policy "
                                                        + "cleared")
                                                .setMessage(
                                                        r.summary)
                                                .setPositiveButton(
                                                        "OK",
                                                        null)
                                                .show());
                            }, "control-unsuspend-281")
                                    .start();
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static boolean isHidden289(
            Context ctx, String pkg) {
        try {
            DevicePolicyManager d = dpm(ctx);
            return d != null
                    && d.isApplicationHidden(
                            admin(ctx), pkg);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isSuspended289(
            Context ctx, String pkg) {
        try {
            ApplicationInfo info = ctx
                    .getPackageManager()
                    .getApplicationInfo(pkg, 0);
            if ((info.flags
                    & ApplicationInfo.FLAG_SUSPENDED)
                    != 0) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            DevicePolicyManager d = dpm(ctx);
            return d != null
                    && d.isPackageSuspended(
                            admin(ctx), pkg);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Launch guard (Maps first): if the
     *  package is suspended/hidden and it is
     *  protected or the suspension module is
     *  off, unsuspend+unhide now and report
     *  true when launchable afterwards. */
    public static boolean ensureLaunchable289(
            Context ctx, String pkg) {
        try {
            boolean blocked = isSuspended289(ctx,
                    pkg) || isHidden289(ctx, pkg);
            if (!blocked) return true;
            if (!isProtected289(pkg) && Modules
                    .isEnabled(ctx,
                            Modules.APP_SUSPENSION)) {
                return false;
            }
            DevicePolicyManager d = dpm(ctx);
            if (d == null || !isOwner(ctx)) {
                return false;
            }
            d.setApplicationHidden(admin(ctx),
                    pkg, false);
            d.setPackagesSuspended(admin(ctx),
                    new String[]{pkg}, false);
            boolean ok = !isSuspended289(ctx, pkg)
                    && !isHidden289(ctx, pkg);
            StartupGuard.breadcrumb(ctx,
                    "launch-guard-3.289 " + pkg
                            + " unsuspend="
                            + (ok ? "ok" : "FAILED"));
            if (ok) {
                Toast.makeText(ctx,
                        pkg + " was suspended by "
                                + "work policy -- "
                                + "unsuspended it",
                        Toast.LENGTH_LONG).show();
            }
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }

    private static volatile long lastSweep289;

    /** Module-off sweep: on update/home
     *  launch (MainActivity hook) and on
     *  module toggle off, free every
     *  stranded package recovery covers.
     *  Throttled 5 min in-process; only
     *  toasts when something was freed.
     *  3.281's one-time flag is retired --
     *  a later suspension (saved toggle,
     *  Suspend now, D/O pair) stranded
     *  apps with no second sweep. */
    public static void sweepOnModuleOff289(
            final Context ctx) {
        try {
            if (ctx == null || Modules.isEnabled(
                    ctx, Modules.APP_SUSPENSION)) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - lastSweep289 < 300000L) {
                return;
            }
            lastSweep289 = now;
            final Context app =
                    ctx.getApplicationContext();
            new Thread(() -> {
                try {
                    if (suspendedTargets(app)
                            .isEmpty()) {
                        return;
                    }
                    Result r = recover(app);
                    if (r.unsuspended > 0) {
                        new android.os.Handler(
                                android.os.Looper
                                        .getMainLooper())
                                .post(() -> Toast
                                        .makeText(app,
                                                "Unsuspended "
                                                + r.unsuspended
                                                + " app(s) "
                                                + "blocked by "
                                                + "work "
                                                + "policy. App "
                                                + "suspension "
                                                + "module is "
                                                + "off.",
                                                Toast
                                                        .LENGTH_LONG)
                                        .show());
                    }
                } catch (Throwable ignored) {
                }
            }, "control-unsuspend-sweep-289")
                    .start();
        } catch (Throwable ignored) {
        }
    }

    /** MainActivity.onCreate hook (smali). */
    public static void maybeAutoRecover(
            Context ctx) {
        // 3.320 one-time camera-policy
        // migration on home launch: force
        // camera enabled unless Tim set
        // the explicit Security toggle.
        try {
            CameraPolicy320.migrate320(ctx);
        } catch (Throwable ignored) {
        }
        sweepOnModuleOff289(ctx);
    }

    /** Suspended apps list with per-app
     *  resume + module/toggle/trigger state
     *  (also the Rescue-visible summary). */
    public static String suspendedSummary289(
            Context ctx) {
        java.util.List<String> targets =
                suspendedTargets(ctx);
        SharedPreferences p = prefs(ctx);
        return "App suspension module: "
                + (Modules.isEnabled(ctx,
                        Modules.APP_SUSPENSION)
                        ? "ON" : "OFF (default)")
                + "\nSuspend in power saver: "
                + p.getBoolean("suspend_in_saver",
                        false)
                + "\nSuspend in grip sleep: "
                + p.getBoolean(
                        "suspend_in_grip_sleep",
                        false)
                + "\nOpt-out: "
                + p.getBoolean(PREF_OPT_OUT, false)
                + "\nLast suspend trigger: "
                + p.getString(
                        "suspend_last_trigger_289",
                        "none recorded")
                + "\nSuspended/blocked apps ("
                + targets.size() + "): "
                + (targets.isEmpty() ? "none"
                        : targets.toString());
    }

    public static void showSuspendedList289(
            final Activity activity) {
        if (activity == null) return;
        final java.util.List<String> targets =
                suspendedTargets(activity);
        String[] items = targets.isEmpty()
                ? new String[]{"No suspended apps"}
                : targets.toArray(new String[0]);
        new AlertDialog.Builder(activity)
                .setTitle("Suspended apps")
                .setMessage(suspendedSummary289(
                        activity)
                        + "\n\nTap an app to "
                        + "resume it, or Unsuspend "
                        + "all.")
                .setItems(items, (d, w) -> {
                    if (w < targets.size()) {
                        String pkg = targets.get(w);
                        boolean ok =
                                ensureLaunchable289(
                                        activity, pkg);
                        Toast.makeText(activity,
                                ok ? pkg + " resumed"
                                        : pkg
                                                + " still "
                                                + "blocked "
                                                + "(another "
                                                + "admin/"
                                                + "profile?)",
                                Toast.LENGTH_LONG)
                                .show();
                    }
                })
                .setPositiveButton("Unsuspend all",
                        (d, w) -> confirmAndRecover(
                                activity))
                .setNegativeButton("Close", null)
                .show();
    }
}
