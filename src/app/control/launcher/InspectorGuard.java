/* M1 provenance: exact-patch-java. Verbatim from patches/src/InspectorGuard.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.widget.Toast;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;

/**
 * Inspector submenu crash guard (new in 3.155, Tim on
 * 3.152: "When I swipe down on an app in the open apps
 * menu, it crashes").
 *
 * Audit of the exact path (CircleMenuView slide-down ->
 * openItemOptions -> openInspectorMenu -> inspectorItems,
 * then choose -> leaf action) against 3.147 found no
 * patch-introduced defect: the only CircleMenuView smali
 * changes are the guarded RingScale/SearchRingFit geometry
 * hooks and the category-strip alpha, onDraw already
 * catches Throwable, and inspectorItems intent builders
 * are null-safe. The unguarded surface is the touch
 * handler itself: openInspectorMenu / choose run inside
 * onMenuTouchInternal with no try/catch, so any runtime
 * exception there (fresh-install permission/role state,
 * a null package/label/icon from a dying task, a
 * SecurityException or BadToken from a leaf start) kills
 * the process. Smali wrappers in CircleMenuView now route
 * openInspectorMenu, openContactOptions and choose through
 * try/catch into {@link #onFailure}: state is reset by
 * the wrapper, the failure is recorded to the CrashGuard
 * file (shown once next launch, screenshot/Copy) and a
 * Toast says what failed. Submenu opens, or fails
 * visibly — never crashes the process.
 */
public final class InspectorGuard {

    private InspectorGuard() {}

    /**
     * Pure shaping for the Toast, harness-tested. Two
     * short lines: surface, then exception class +
     * message. The 3.155 one-liner put the exception in
     * parentheses mid-sentence and Android ellipsized it
     * away — Tim only saw "Inspector menu failed".
     */
    public static String failureMessage(String where,
                                        Throwable error) {
        String what = (where == null || where.isEmpty())
                ? "That menu" : where;
        StringBuilder text = new StringBuilder();
        text.append(what).append(" failed");
        if (error != null) {
            text.append("\n")
                    .append(error.getClass().getSimpleName());
            String msg = error.getMessage();
            if (msg != null && !msg.isEmpty()) {
                if (msg.length() > 90) {
                    msg = msg.substring(0, 90) + "…";
                }
                text.append(": ").append(msg);
            }
        }
        return text.toString();
    }

    /**
     * LockedApps.isLocked that cannot throw (3.156):
     * Prefs.getStringSet can ClassCastException / the
     * TreeSet copy can NPE on odd pref state, and that
     * must not take the whole inspector menu down.
     * Reflection keeps this class free of a compile-time
     * dependency on the package-private original.
     */
    public static boolean isLockedSafe(Context context,
                                       String key) {
        try {
            if (context == null || key == null) return false;
            Class<?> locked = Class.forName(
                    "app.control.launcher.LockedApps");
            Method isLocked = locked.getDeclaredMethod(
                    "isLocked", Context.class, String.class);
            isLocked.setAccessible(true);
            Object result = isLocked.invoke(null, context, key);
            return Boolean.TRUE.equals(result);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Decompile intent built by component NAME (3.156),
     * not by loading ResourceEditorActivity: building
     * the inspector menu must not force-load (and
     * verify) the decompiler activity class. Root cause
     * of Tim's 3.152-3.155 crash/toast: the 3.150
     * EditorSaveBar smali hook in
     * lambda$editXmlAsText$98 passed p1 — by then the
     * 12.0f text-size float — as wrapXmlEditor's String
     * originalXml argument, so ResourceEditorActivity
     * failed dex verification (VerifyError) the first
     * time inspectorItems() invoked autoConvertIntent.
     * The register bug is fixed in smali; this keeps
     * menu construction class-load-free regardless, and
     * a broken leaf now fails at tap time via
     * startSafely with the exception named.
     */
    public static Intent decompileIntent(Context context,
                                         String pkg,
                                         String label) {
        Intent intent = new Intent();
        if (context != null) {
            intent.setClassName(context,
                    "app.control.launcher"
                            + ".ResourceEditorActivity");
        }
        intent.putExtra("control.resedit_pkg", pkg);
        intent.putExtra("control.resedit_label", label);
        intent.putExtra("control.resedit_auto_convert", true);
        return intent;
    }

    /** 3.363: new decompiler view = Finder workspace.
     *  Every Decompile entry (swipe-down inspector,
     *  Finder long-press, AppInspector) lands in the
     *  Finder Decompiler tab workspace first --
     *  Inject/tree/JDWP visible -- instead of the
     *  old ResourceEditor/Beta activity directly.
     *  Class-name only, no class load. */
    public static Intent finderWorkspaceIntent(
            Context context, String pkg,
            String label, String road) {
        Intent intent = new Intent();
        if (context != null) {
            intent.setClassName(context,
                    "app.control.launcher"
                            + ".FileManagerActivity");
        }
        intent.putExtra("finder_embed", "Decompiler");
        intent.putExtra("control.decompiler_pkg", pkg);
        intent.putExtra("control.decompiler_label",
                label);
        intent.putExtra("control.decompiler_road",
                road);
        return intent;
    }

    /** Called from smali catch blocks; never throws. */
    public static void onFailure(Context context,
                                 String where,
                                 Throwable error) {
        try {
            CrashGuard.recordNonFatal(context, where, error);
        } catch (Throwable ignored) {
        }
        try {
            if (context != null) {
                Toast.makeText(context,
                        failureMessage(where, error),
                        Toast.LENGTH_LONG).show();
            }
        } catch (Throwable ignored) {
        }
        // If we have an Activity, show the recorded stack
        // right away (Copy button) instead of relying on
        // a cold relaunch Tim may never do — the launcher
        // activity is rarely recreated. The on-disk
        // record is cleared once shown; otherwise
        // MainActivity.onResume surfaces it (3.156).
        try {
            if (context instanceof Activity) {
                Activity activity = (Activity) context;
                if (!activity.isFinishing()
                        && showFailureDialog(activity, where,
                                error)) {
                    CrashGuard.clearRecord(context);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean showFailureDialog(
            final Activity activity, String where,
            Throwable error) {
        try {
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            pw.println((where == null ? "Menu" : where)
                    + " failed");
            if (error != null) error.printStackTrace(pw);
            pw.flush();
            final String report =
                    CrashGuard.summarize(sw.toString());
            AlertDialog dialog =
                    new AlertDialog.Builder(activity)
                    .setTitle("Inspector menu failed")
                    .setMessage(report
                            + "\n\nScreenshot this or tap Copy"
                            + " and send it to Ziggy.")
                    .setPositiveButton("OK", null)
                    .setNeutralButton("Copy",
                            new DialogInterface
                                    .OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d,
                                        int which) {
                                    try {
                                        ClipboardManager cm =
                                                (ClipboardManager)
                                                activity
                                                .getSystemService(
                                                Context
                                                .CLIPBOARD_SERVICE);
                                        if (cm != null) {
                                            cm.setPrimaryClip(
                                                    ClipData
                                                    .newPlainText(
                                                    "Control failure",
                                                    report));
                                        }
                                    } catch (Throwable ignored) {
                                    }
                                }
                            })
                    .create();
            dialog.setCanceledOnTouchOutside(true);
            dialog.show();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Pure (3.246): explicit component with no
     *  class -- Tim's "Menu action failed
     *  ActivityNotFound {app.control.launcher/}".
     *  Such an intent can never start; it must be
     *  repaired before startActivity, not reported
     *  as a menu failure. */
    public static boolean emptyComponentClass(
            String pkg, String className) {
        return className == null
                || className.trim().isEmpty();
    }

    /** Pure (3.246): package a repaired intent
     *  should launch -- the component's own package
     *  when present, else Control itself. */
    public static String repairPackage(String pkg,
                                       String ownPkg) {
        if (pkg != null && !pkg.trim().isEmpty()) {
            return pkg;
        }
        return ownPkg;
    }

    private static String describeIntent(
            Intent intent) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("action=")
                    .append(intent.getAction());
            sb.append(" data=")
                    .append(intent.getDataString());
            sb.append(" type=")
                    .append(intent.getType());
            if (intent.getExtras() != null) {
                sb.append(" extras=")
                        .append(intent.getExtras()
                                .keySet());
            }
            return sb.toString();
        } catch (Throwable t) {
            return "undescribable";
        }
    }

    /**
     * Repair an explicit intent whose component
     * class is empty (3.246): fall back to that
     * package's launch intent (Control's own
     * MainActivity for {app.control.launcher/}),
     * preserving extras and flags, and breadcrumb
     * the original shape so the producer is
     * identifiable. Returns the intent to start.
     */
    private static Intent repairEmptyComponent(
            Context context, Intent intent) {
        try {
            android.content.ComponentName comp =
                    intent.getComponent();
            if (comp == null || !emptyComponentClass(
                    comp.getPackageName(),
                    comp.getClassName())) {
                return intent;
            }
            String pkg = repairPackage(
                    comp.getPackageName(),
                    context.getPackageName());
            StartupGuard.breadcrumb(context,
                    "empty-component-3.246 pkg=" + pkg
                            + " " + describeIntent(
                                    intent));
            Intent launch = context.getPackageManager()
                    .getLaunchIntentForPackage(pkg);
            if (launch == null) {
                launch = new Intent();
                launch.setClassName(context,
                        "app.control.launcher"
                                + ".MainActivity");
            }
            if (intent.getExtras() != null) {
                launch.putExtras(intent.getExtras());
            }
            launch.addFlags(intent.getFlags());
            return launch;
        } catch (Throwable t) {
            return intent;
        }
    }

    /**
     * Leaf-action startActivity that cannot crash the
     * ring: ActivityNotFound / SecurityException /
     * BadToken (overlay host, fresh-install role resets)
     * become a visible failure + recorded stack.
     * Returns true if the activity was started.
     */
    public static boolean startSafely(Context context,
                                      Intent intent,
                                      String where) {
        try {
            if (context == null || intent == null) {
                onFailure(context, where,
                        new IllegalStateException(
                                "no context or intent"));
                return false;
            }
            intent = repairEmptyComponent(context,
                    intent);
            // 3.179: external app launches go through
            // icon-mask transition + return watcher.
            try {
                String pkg = intent.getPackage();
                if (pkg == null && intent.getComponent() != null)
                    pkg = intent.getComponent().getPackageName();
                if (pkg != null && !pkg.equals(context.getPackageName())) {
                    android.graphics.Bitmap icon = null;
                    try { icon = AppMask.bitmapOf(context.getPackageManager().getApplicationIcon(pkg)); } catch (Throwable ignored) {}
                    float cx = context.getResources().getDisplayMetrics().widthPixels / 2f;
                    float cy = context.getResources().getDisplayMetrics().heightPixels / 2f;
                    if (AppMask.launchWithMask(context, intent, pkg, icon, cx, cy, 64f)) return true;
                }
            } catch (Throwable ignored) {}
            context.startActivity(intent);
            return true;
        } catch (Throwable t) {
            onFailure(context, where, t);
            return false;
        }
    }
}
