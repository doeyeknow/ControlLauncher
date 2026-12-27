/* M1 provenance: exact-patch-java. Verbatim from patches/src/DebugBadgeFix.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.view.View;
import android.widget.Toast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 3.244: D/O debug badge switch fix (Tim: selecting
 * the D badge isn't switching the app back to the
 * original).
 *
 * Root causes in the 3.147 badge code:
 * 1. Clone toggle used ONE road: device-owner
 *    hide/suspend OR shell bridge pm enable/disable.
 *    If the original had been pm-disabled by the
 *    clone/swap flow, the device-owner road only
 *    unhid/unsuspended it -- it stayed disabled and
 *    never came back. Now both roads run and the
 *    result is verified against PackageManager
 *    before the other copy is touched.
 * 2. Swap-installed debuggable (state 3, D badge)
 *    only opened the decompiler with a toast; it
 *    never switched back. Now it opens the
 *    decompiler straight into the existing
 *    "Restore original?" confirm (data-loss warning
 *    kept), and state 4 (O badge) into the swap
 *    confirm when a modified APK is staged.
 * 3. debugStateFor cached by original package, so
 *    the clone and original icons shared one state
 *    (fixed in smali: cache key is the item pkg).
 * 4. Ring items were never rebuilt after a toggle,
 *    so the re-enabled original did not appear and
 *    the disabled clone stayed on screen until the
 *    ring was reopened. Now refreshSubRing runs.
 */
public final class DebugBadgeFix {

    public static final String MARKER =
            "debug-badge-switch-3.244";
    public static final String MARKER277 =
            "debug-badge-reset-3.277";
    public static final String EXTRA_RESTORE =
            "control.restore_original";
    public static final String EXTRA_SWAP =
            "control.swap_debuggable";

    private static final java.util.concurrent
            .atomic.AtomicBoolean
            badgeToggleInFlight286 =
            new java.util.concurrent.atomic
                    .AtomicBoolean(false);

    private DebugBadgeFix() {
    }

    /** Pure: which package a badge state activates. */
    public static String targetForState(
            String origPkg, int state) {
        if (origPkg == null) {
            return null;
        }
        // 1 = original active, O badge -> debuggable.
        // 2 = debuggable active, D badge -> original.
        if (state == 1) {
            return origPkg + ".clone";
        }
        if (state == 2) {
            return origPkg;
        }
        return null;
    }

    /** Pure: cache key must differ clone vs original. */
    public static String cacheKey(String itemPkg) {
        return itemPkg;
    }

    /** Pure: enable target before disabling other. */
    public static boolean enableFirst() {
        return true;
    }

    /** Pure 3.277: O badge (1 clone-off, 4 swap-off)
     *  flips icon TO debuggable (upside down); D badge
     *  (2 clone-on, 3 swap-on) flips back to original. */
    public static boolean flipToDebuggableForState(
            int state) {
        return state == 1 || state == 4;
    }

    /** Pure 3.277: reset classification.
     *  1=clone pair (enable orig, disable clone),
     *  2=swap debuggable with backup (reinstall orig),
     *  3=debuggable no backup (manual), 0=leave. */
    public static int classifyReset(boolean isClone,
            boolean debuggable, boolean origInstalled,
            boolean hasBackup) {
        if (!debuggable) return 0;
        if (isClone) return origInstalled ? 1 : 3;
        return hasBackup ? 2 : 3;
    }

    /** Pure 3.277: editor switch may proceed only when
     *  the file it needs exists (backup for restore,
     *  modified for swap); otherwise keep waiting for
     *  the async APK load instead of toasting
     *  "Repackage first" / "No backup found". */
    public static boolean switchFileReady(boolean restore,
            boolean backupExists, boolean modifiedExists) {
        return restore ? backupExists : modifiedExists;
    }

    /**
     * Hooked at the top of CircleMenuView
     * .toggleDebugCopy. Returns true when handled
     * (states 1-4), so the old one-road toggle and
     * the toast-only state 3/4 path do not run.
     */
    public static boolean handleBadge(
            final View ring, final String origPkg,
            final int state) {
        try {
            if (ring == null || origPkg == null
                    || state < 1 || state > 4) {
                return false;
            }
            final Context ctx = ring.getContext();
            // 3.277: flip the icon. handleBadge returns
            // true before toggleDebugCopy sets the flip
            // fields, so the flip animation never ran.
            startFlip(ring, origPkg, state);
            if (state == 3 || state == 4) {
                openEditorForSwitch(ctx, ring, origPkg,
                        state);
                return true;
            }
            // 3.286: one badge toggle at a time --
            // opposite taps on orig/clone icons
            // interleaved enable/disable and could
            // strand both off.
            if (!badgeToggleInFlight286
                    .compareAndSet(false, true)) {
                toast(ctx, "Switch already running");
                return true;
            }
            final boolean toOriginal = state == 2;
            toast(ctx, toOriginal
                    ? "Switching to original\u2026"
                    : "Switching to debuggable\u2026");
            new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        doToggle(ctx, ring, origPkg,
                                toOriginal);
                    } finally {
                        badgeToggleInFlight286
                                .set(false);
                    }
                }
            }, "control-debug-toggle-3244").start();
            return true;
        } catch (Throwable t) {
            // Fall through to the old path rather
            // than eating the tap silently.
            return false;
        }
    }

    private static void startFlip(View ring,
            String origPkg, int state) {
        try {
            Class<?> c = ring.getClass();
            Field f = c.getDeclaredField("flipOrigPkg");
            f.setAccessible(true);
            f.set(ring, origPkg);
            Field fs = c.getDeclaredField("flipStart");
            fs.setAccessible(true);
            fs.setLong(ring,
                    android.os.SystemClock.uptimeMillis());
            Field ft = c.getDeclaredField(
                    "flipToDebuggable");
            ft.setAccessible(true);
            ft.setBoolean(ring,
                    flipToDebuggableForState(state));
            try {
                Method pulse = c.getDeclaredMethod(
                        "startPulse");
                pulse.setAccessible(true);
                pulse.invoke(ring);
            } catch (Throwable ignored) {
            }
            ring.invalidate();
        } catch (Throwable ignored) {
        }
    }

    private static File repackFile(String name) {
        return new File(new File(
                android.os.Environment
                        .getExternalStoragePublicDirectory(
                        android.os.Environment
                                .DIRECTORY_DOWNLOADS),
                "Control Repack"), name);
    }

    /**
     * 3.277 (Tim: converted apps will not open; fix all,
     * reset debugged apps): every debuggable copy back
     * to its original. Clone pairs: enable original on
     * both roads, verify, then disable the clone.
     * Swap-installed debuggable with a backup: bridge
     * uninstall + install backup (data lost, caller
     * confirms first); without bridge/backup it is
     * listed for the manual restore confirm instead of
     * being silently stranded.
     */
    public static void resetAllDebugged(
            final Activity a,
            final Consumer<String> done) {
        new Thread(new Runnable() {
            @Override public void run() {
                String report;
                try {
                    report = doResetAll(a);
                } catch (Throwable t) {
                    report = "Reset failed: " + msg(t);
                }
                final String text = report;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (done != null) done.accept(text);
                        toast(a, text);
                    }
                });
            }
        }, "control-reset-debugged-3277").start();
    }

    private static String doResetAll(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<ApplicationInfo> apps;
        try {
            apps = pm.getInstalledApplications(
                    PackageManager.MATCH_UNINSTALLED_PACKAGES);
        } catch (Throwable t) {
            apps = pm.getInstalledApplications(0);
        }
        int clonesReset = 0, swapsReset = 0;
        List<String> manual = new ArrayList<>();
        for (ApplicationInfo info : apps) {
            String pkg = info.packageName;
            if (pkg == null || pkg.equals(
                    ctx.getPackageName())) {
                continue;
            }
            boolean debuggable = (info.flags
                    & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
            boolean isClone = pkg.endsWith(".clone");
            String orig = isClone
                    ? pkg.substring(0, pkg.length() - 6)
                    : pkg;
            boolean origInstalled = false;
            try {
                // 3.286: device-owner-hidden
                // original must still classify as
                // a clone pair, not manual.
                pm.getApplicationInfo(orig,
                        PackageManager
                                .MATCH_UNINSTALLED_PACKAGES);
                origInstalled = true;
            } catch (Throwable ignored) {
            }
            File backup = repackFile(
                    orig + "-original-backup.apk");
            int kind = classifyReset(isClone, debuggable,
                    origInstalled, backup.isFile());
            // 3.286: non-debuggable clone active
            // with the original disabled/hidden
            // was classified "leave" and stranded.
            if (kind == 0 && isClone && origInstalled
                    && isActive(ctx, pkg)
                    && !isActive(ctx, orig)) {
                kind = 1;
            }
            if (kind == 1) {
                StringBuilder err = new StringBuilder();
                setEnabledBoth(ctx, orig, true, err);
                if (waitActive(ctx, orig, true)) {
                    StringBuilder err2 =
                            new StringBuilder();
                    setEnabledBoth(ctx, pkg, false, err2);
                    if (waitActive(ctx, pkg, false)) {
                        clonesReset++;
                    } else {
                        manual.add(pkg
                                + " (clone still enabled"
                                + suffix(err2) + ")");
                    }
                } else {
                    manual.add(pkg + " (original "
                            + orig + " would not enable"
                            + suffix(err) + ")");
                }
            } else if (kind == 2) {
                String err = bridgeSwapRestore(ctx, pkg,
                        backup);
                if (err == null) {
                    swapsReset++;
                } else {
                    manual.add(pkg + " (" + err
                            + "; use D badge / Restore "
                            + "original in decompiler)");
                }
            } else if (kind == 3) {
                manual.add(pkg + (isClone
                        ? " (original not installed)"
                        : " (no original backup found)"));
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Reset debugged apps (")
                .append(MARKER277).append("): ")
                .append(clonesReset)
                .append(" clone(s) back to original, ")
                .append(swapsReset)
                .append(" swap(s) restored from backup.");
        if (!manual.isEmpty()) {
            sb.append(" Needs manual restore: ");
            for (int i = 0; i < manual.size(); i++) {
                if (i > 0) sb.append("; ");
                sb.append(manual.get(i));
            }
            sb.append('.');
        }
        return sb.toString();
    }

    /** Bridge uninstall + install backup; null = ok. */
    private static String bridgeSwapRestore(Context ctx,
            String pkg, File backup) {
        try {
            // 3.286: validate the backup BEFORE
            // uninstalling -- stale/corrupt/
            // wrong-package/downgrade backup
            // meant app + data gone, then install
            // refused.
            PackageInfo archive = ctx
                    .getPackageManager()
                    .getPackageArchiveInfo(
                            backup.getAbsolutePath(),
                            0);
            if (archive == null
                    || !pkg.equals(
                            archive.packageName)) {
                return "backup APK invalid or "
                        + "wrong package; not "
                        + "uninstalling";
            }
            try {
                PackageInfo installed = ctx
                        .getPackageManager()
                        .getPackageInfo(pkg, 0);
                if (archive.versionCode
                        < installed.versionCode) {
                    return "backup is older than "
                            + "installed (downgrade "
                            + "would be refused); "
                            + "not uninstalling";
                }
            } catch (Throwable ignored) {
            }
            Class<?> client = Class.forName(
                    "app.control.launcher."
                            + "ShellBridgeClient");
            Method uninstall = client.getMethod(
                    "uninstallUser", Context.class,
                    String.class);
            Object r1 = uninstall.invoke(null, ctx, pkg);
            if (!bridgeOk(r1)) {
                return "bridge uninstall refused";
            }
            Method install = client.getMethod(
                    "installApk", Context.class,
                    String.class);
            Object r2 = install.invoke(null, ctx,
                    backup.getAbsolutePath());
            if (!bridgeOk(r2)) {
                return "bridge install of backup refused"
                        + " (app may now be uninstalled;"
                        + " install " + backup.getName()
                        + " manually)";
            }
            ApplicationInfo info = ctx.getPackageManager()
                    .getApplicationInfo(pkg, 0);
            if ((info.flags
                    & ApplicationInfo.FLAG_DEBUGGABLE)
                    != 0) {
                return "still debuggable after restore";
            }
            return null;
        } catch (Throwable t) {
            return "bridge unavailable: " + msg(t);
        }
    }

    private static boolean bridgeOk(Object response)
            throws Exception {
        if (response == null) return false;
        Field ok = response.getClass().getField("ok");
        return ok.getBoolean(response);
    }

    private static void openEditorForSwitch(
            Context ctx, View ring, String origPkg,
            int state) throws Exception {
        Class<?> editor = Class.forName(
                "app.control.launcher."
                        + "ResourceEditorActivity");
        Method intent = editor.getMethod("intent",
                Context.class, String.class,
                String.class);
        Intent in = (Intent) intent.invoke(null, ctx,
                origPkg, origPkg);
        in.putExtra(state == 3
                ? EXTRA_RESTORE : EXTRA_SWAP, true);
        if (!(ctx instanceof Activity)) {
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            Method close = ring.getClass()
                    .getDeclaredMethod("close");
            close.setAccessible(true);
            close.invoke(ring);
        } catch (Throwable ignored) {
        }
        ctx.startActivity(in);
        toast(ctx, state == 3
                ? "Debuggable copy active \u2014 "
                        + "confirm restore to switch "
                        + "back to the original"
                : "Original active \u2014 confirm "
                        + "swap to switch to the "
                        + "debuggable copy");
    }

    /**
     * Hooked at the end of ResourceEditorActivity
     * .onCreate and .onNewIntent: if the badge sent
     * us here to switch, go straight to the existing
     * confirm dialog (restore keeps its data-loss
     * warning; swap keeps its backup warning).
     */
    public static void maybeSwitch(final Activity a) {
        try {
            if (a == null || a.getIntent() == null) {
                return;
            }
            final boolean restore = a.getIntent()
                    .getBooleanExtra(EXTRA_RESTORE,
                            false);
            final boolean swap = a.getIntent()
                    .getBooleanExtra(EXTRA_SWAP, false);
            if (!restore && !swap) {
                return;
            }
            a.getIntent().removeExtra(EXTRA_RESTORE);
            a.getIntent().removeExtra(EXTRA_SWAP);
            // 3.277: the editor loads the APK async;
            // firing confirmSwap after a fixed 450ms
            // hit repackedOut == null on big apps and
            // only toasted "Repackage first" -- the O
            // badge appeared to do nothing. Wait for
            // the file the confirm needs (and seed
            // repackedOut from the staged modified
            // APK), retrying up to ~15s.
            final int[] tries = {0};
            final Runnable[] step = new Runnable[1];
            step[0] = new Runnable() {
                @Override public void run() {
                    try {
                        if (a.isFinishing()
                                || a.isDestroyed()) {
                            return;
                        }
                        String pkg = editorPkg(a);
                        File backup = pkg == null ? null
                                : repackFile(pkg
                                + "-original-backup.apk");
                        File modified = pkg == null ? null
                                : repackFile(pkg
                                + "-modified.apk");
                        boolean ready = switchFileReady(
                                restore,
                                backup != null
                                        && backup.isFile(),
                                modified != null
                                        && modified.isFile());
                        if (!ready && tries[0]++ < 30) {
                            a.getWindow().getDecorView()
                                    .postDelayed(step[0],
                                            500L);
                            return;
                        }
                        if (!ready) {
                            toast(a, restore
                                    ? "No original backup "
                                            + "found for "
                                            + pkg + " -- "
                                            + "cannot switch "
                                            + "back until a "
                                            + "backup exists "
                                            + "in Downloads/"
                                            + "Control Repack"
                                    : "No modified APK "
                                            + "staged for "
                                            + pkg + " -- "
                                            + "repackage "
                                            + "debuggable "
                                            + "first, then "
                                            + "tap the O "
                                            + "badge");
                            return;
                        }
                        if (swap && modified != null) {
                            seedRepackedOut(a, modified);
                        }
                        Method m = a.getClass()
                                .getDeclaredMethod(
                                        restore
                                        ? "confirmRestore"
                                        : "confirmSwap");
                        m.setAccessible(true);
                        m.invoke(a);
                    } catch (Throwable t) {
                        toast(a, "Switch failed: "
                                + msg(t));
                    }
                }
            };
            a.getWindow().getDecorView().postDelayed(
                    step[0], 450L);
        } catch (Throwable ignored) {
        }
    }

    private static String editorPkg(Activity a) {
        try {
            Field f = a.getClass()
                    .getDeclaredField("pkg");
            f.setAccessible(true);
            Object v = f.get(a);
            if (v instanceof String) return (String) v;
        } catch (Throwable ignored) {
        }
        try {
            return a.getIntent().getStringExtra(
                    "control.resedit_pkg");
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void seedRepackedOut(Activity a,
            File modified) {
        try {
            Field f = a.getClass().getDeclaredField(
                    "repackedOut");
            f.setAccessible(true);
            Object cur = f.get(a);
            if (!(cur instanceof File)
                    || !((File) cur).isFile()) {
                f.set(a, modified);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void doToggle(Context ctx,
            View ring, String origPkg,
            boolean toOriginal) {
        String clonePkg = origPkg + ".clone";
        String target = toOriginal ? origPkg : clonePkg;
        String other = toOriginal ? clonePkg : origPkg;
        StringBuilder errors = new StringBuilder();
        // Enable the target first, on BOTH roads,
        // and verify. Never disable the other copy
        // until the target is really active, so a
        // failed switch cannot strand both off.
        setEnabledBoth(ctx, target, true, errors);
        if (!waitActive(ctx, target, true)) {
            toast(ctx, "Switch failed: " + target
                    + " is still disabled/hidden"
                    + suffix(errors)
                    + " Other copy left active.");
            refresh(ring);
            return;
        }
        StringBuilder errors2 = new StringBuilder();
        setEnabledBoth(ctx, other, false, errors2);
        boolean otherOff = waitActive(ctx, other,
                false);
        if (otherOff) {
            toast(ctx, toOriginal
                    ? "Original active "
                            + "(debuggable disabled)"
                    : "Debuggable copy active "
                            + "(original disabled)");
        } else {
            toast(ctx, (toOriginal
                    ? "Original active, but the "
                            + "debuggable copy could "
                            + "not be disabled"
                    : "Debuggable copy active, but "
                            + "the original could not "
                            + "be disabled")
                    + suffix(errors2));
        }
        refresh(ring);
    }

    private static String suffix(StringBuilder e) {
        return e.length() == 0
                ? "." : " (" + e.toString().trim() + ").";
    }

    /**
     * Both roads, always: device-owner unhide/
     * unsuspend (or hide/suspend) AND shell bridge
     * pm enable/disable. Either alone can leave a
     * package in the wrong state (pm-disabled vs
     * hidden/suspended are independent switches).
     */
    private static void setEnabledBoth(Context ctx,
            String pkg, boolean enabled,
            StringBuilder errors) {
        // 3.289: protected packages (Maps,
        // Google core, keyboard, Settings...)
        // are never hidden/suspended/disabled
        // by the D/O road. Enabling is fine.
        if (!enabled && SuspendRecovery281
                .isProtected289(pkg)) {
            errors.append("protected package "
                    + "kept enabled: ")
                    .append(pkg).append(' ');
            return;
        }
        // Road 1: device owner.
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager) ctx
                            .getSystemService(Context
                                    .DEVICE_POLICY_SERVICE);
            if (dpm != null && dpm.isDeviceOwnerApp(
                    ctx.getPackageName())) {
                ComponentName admin = adminComponent(
                        ctx);
                if (admin != null) {
                    dpm.setApplicationHidden(admin, pkg,
                            !enabled);
                    dpm.setPackagesSuspended(admin,
                            new String[]{pkg}, !enabled);
                }
            }
        } catch (Throwable t) {
            errors.append("device-owner: ")
                    .append(msg(t)).append(' ');
        }
        // Road 2: shell bridge (pm enable/disable).
        try {
            Class<?> client = Class.forName(
                    "app.control.launcher."
                            + "ShellBridgeClient");
            Method m = client.getMethod(
                    "setAppEnabled", Context.class,
                    String.class, boolean.class);
            Object response = m.invoke(null, ctx, pkg,
                    enabled);
            if (response != null) {
                Field ok = response.getClass()
                        .getField("ok");
                if (!ok.getBoolean(response)) {
                    Field error = response.getClass()
                            .getField("error");
                    Object e = error.get(response);
                    errors.append("bridge: ")
                            .append(e == null
                                    ? "refused" : e)
                            .append(' ');
                }
            }
        } catch (Throwable t) {
            errors.append("bridge: ").append(msg(t))
                    .append(' ');
        }
    }

    private static ComponentName adminComponent(
            Context ctx) {
        try {
            Class<?> admin = Class.forName(
                    "app.control.launcher.AdminControl");
            Method m = admin.getMethod("component",
                    Context.class);
            return (ComponentName) m.invoke(null, ctx);
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean waitActive(Context ctx,
            String pkg, boolean wantActive) {
        for (int i = 0; i < 4; i++) {
            if (isActive(ctx, pkg) == wantActive) {
                return true;
            }
            try {
                Thread.sleep(300L);
            } catch (InterruptedException e) {
                return isActive(ctx, pkg) == wantActive;
            }
        }
        return isActive(ctx, pkg) == wantActive;
    }

    /** Same active test as CircleMenuView.pkgActive. */
    static boolean isActive(Context ctx, String pkg) {
        try {
            ApplicationInfo info = ctx
                    .getPackageManager()
                    .getApplicationInfo(pkg,
                            PackageManager
                                    .MATCH_UNINSTALLED_PACKAGES);
            if (info == null || !info.enabled) {
                return false;
            }
            if ((info.flags
                    & ApplicationInfo.FLAG_SUSPENDED)
                    != 0) {
                return false;
            }
            DevicePolicyManager dpm =
                    (DevicePolicyManager) ctx
                            .getSystemService(Context
                                    .DEVICE_POLICY_SERVICE);
            if (dpm != null && dpm.isDeviceOwnerApp(
                    ctx.getPackageName())) {
                ComponentName admin = adminComponent(
                        ctx);
                if (admin != null && dpm
                        .isApplicationHidden(admin,
                                pkg)) {
                    return false;
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void refresh(final View ring) {
        try {
            ring.post(new Runnable() {
                @Override public void run() {
                    try {
                        Field cache = ring.getClass()
                                .getDeclaredField(
                                        "debugStateCache");
                        cache.setAccessible(true);
                        Object map = cache.get(ring);
                        if (map instanceof Map) {
                            ((Map<?, ?>) map).clear();
                        }
                    } catch (Throwable ignored) {
                    }
                    try {
                        Method m = ring.getClass()
                                .getMethod(
                                        "refreshSubRing");
                        m.invoke(ring);
                    } catch (Throwable ignored) {
                    }
                    ring.invalidate();
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void toast(final Context ctx,
            final String text) {
        try {
            android.os.Handler h = new android.os.Handler(
                    android.os.Looper.getMainLooper());
            h.post(new Runnable() {
                @Override public void run() {
                    try {
                        Toast.makeText(ctx, text,
                                Toast.LENGTH_LONG)
                                .show();
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static String msg(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String m = cause.getMessage();
        return m == null
                ? cause.getClass().getSimpleName() : m;
    }
}
