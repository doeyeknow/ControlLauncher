/* M1 provenance: exact-patch-java. Verbatim from patches/src/BulkExporter.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/**
 * "Export all" button in the decompiler top row (new in
 * 3.150): bulk-stage android:exported=true on every receiver
 * and provider in the target app's base manifest, with the
 * reverse "Unexport all" on the same confirm dialog.
 *
 * This deliberately reuses ResourceEditorActivity's own staged
 * manifest machinery — manifestComponents, manifestSnapshot,
 * recordManifest, render — reached by reflection because those
 * members are private and this code ships in classes3.dex
 * beside the original classes.dex. Staging is therefore
 * identical to the per-component edit-exported road: an
 * in-memory manifest change with a snapshot-backed Change
 * record, undoable from Changes, applied on repackage +
 * install of the modified copy. The installed original is
 * never touched; Android has no live exported-flag road.
 *
 * Reference/other exported value forms are skipped and named,
 * never overwritten. Only the base manifest is edited,
 * mirroring per-component edits; split-manifest components are
 * a stated ceiling in the confirm dialog.
 */
public final class BulkExporter implements View.OnClickListener {

    private final Activity activity;

    public BulkExporter(Activity activity) {
        this.activity = activity;
    }

    /** One scan: planner components plus their live elements. */
    private static final class Scan {
        final List<BulkExport.Component> components =
                new ArrayList<>();
        final IdentityHashMap<BulkExport.Component,
                BinXml.Element> elements = new IdentityHashMap<>();
        int splitCount;
    }

    @Override
    public void onClick(View view) {
        try {
            if (field("manifest") == null) {
                Toast.makeText(activity,
                        "APK still loading or no manifest",
                        Toast.LENGTH_LONG).show();
                return;
            }
            final Scan scan = scan();
            BulkExport.Plan exportPlan =
                    BulkExport.plan(scan.components, true);
            BulkExport.Plan unexportPlan =
                    BulkExport.plan(scan.components, false);
            String message = BulkExport.confirmMessage(
                    exportPlan, scan.splitCount)
                    + "\n\nUnexport all instead would stage "
                    + "exported=false on "
                    + unexportPlan.toChange.size()
                    + " component(s) ("
                    + unexportPlan.already.size()
                    + " already false, "
                    + unexportPlan.skipped.size() + " skipped).";
            new AlertDialog.Builder(activity)
                    .setTitle("Make exported — activities, receivers, providers, services")
                    .setMessage(message)
                    .setPositiveButton("Stage exported=true",
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d, int w) {
                                    apply(true);
                                }
                            })
                    .setNeutralButton("Unexport all",
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d, int w) {
                                    apply(false);
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Exception e) {
            error("Export all failed before staging: " + describe(e));
        }
    }

    private Scan scan() throws Exception {
        Scan scan = new Scan();
        Object splits = field("splitPaths");
        if (splits instanceof List) {
            scan.splitCount = ((List<?>) splits).size();
        }
        for (String kind : new String[]{"activity",
                "activity-alias", "receiver", "provider", "service"}) {
            Object result = call("manifestComponents",
                    new Class<?>[]{String.class}, kind);
            if (!(result instanceof List)) continue;
            for (Object item : (List<?>) result) {
                if (!(item instanceof BinXml.Element)) continue;
                BinXml.Element element = (BinXml.Element) item;
                BinXml.Attr attr = element.androidAttr("exported");
                BulkExport.State state = attr == null
                        ? BulkExport.classify(null, 0, null)
                        : BulkExport.classify(
                                Integer.valueOf(attr.dataType),
                                attr.data,
                                attr.stringValue != null
                                        ? attr.stringValue
                                        : attr.rawValue);
                String detail = attr == null
                        ? "exported unset"
                        : "exported=" + attr.displayValue()
                                + " (type " + attr.dataType + ")";
                BulkExport.Component component =
                        new BulkExport.Component(kind,
                                element.androidAttrString("name"),
                                state, detail);
                scan.components.add(component);
                scan.elements.put(component, element);
            }
        }
        return scan;
    }

    private void apply(boolean target) {
        byte[] snapshot = null;
        try {
            // Re-scan at apply time so the plan matches the
            // manifest as it stands now, not as it stood when
            // the confirm dialog opened.
            Scan scan = scan();
            BulkExport.Plan plan =
                    BulkExport.plan(scan.components, target);
            if (plan.toChange.isEmpty()) {
                showResult(BulkExport.resultMessage(plan, false));
                return;
            }
            snapshot = (byte[]) call("manifestSnapshot",
                    new Class<?>[0]);
            List<String> failed = new ArrayList<>();
            for (BulkExport.Component component : plan.toChange) {
                BinXml.Element element =
                        scan.elements.get(component);
                if (element == null) {
                    failed.add(component.kind + " "
                            + component.name);
                    continue;
                }
                element.setAndroidAttr("exported",
                        Arsc.Value.bool(target));
                BinXml.Attr after =
                        element.androidAttr("exported");
                BulkExport.State state = after == null
                        ? BulkExport.State.ABSENT
                        : BulkExport.classify(
                                Integer.valueOf(after.dataType),
                                after.data, after.stringValue);
                if (state != (target ? BulkExport.State.TRUE
                        : BulkExport.State.FALSE)) {
                    failed.add(component.kind + " "
                            + component.name);
                }
            }
            String desc = (target ? "Export all" : "Unexport all")
                    + " activities/receivers/providers/services";
            call("recordManifest",
                    new Class<?>[]{String.class, String.class,
                            String.class, byte[].class},
                    desc,
                    BulkExport.changeSummary(plan),
                    "exported=" + target + " staged on "
                            + (plan.toChange.size() - failed.size())
                            + " component(s)"
                            + (failed.isEmpty() ? ""
                                    : "; failed: " + failed),
                    snapshot);
            call("render", new Class<?>[0]);
            setStatus(desc + " staged — repackage + install "
                    + "the modified copy to apply.");
            String result = BulkExport.resultMessage(plan, true);
            if (!failed.isEmpty()) {
                result += "\n\n⚠ Did not take the new value: "
                        + failed;
            }
            showResult(result);
        } catch (Exception e) {
            // Never leave a half-mutated manifest without its
            // undo record: restore the snapshot if we took one.
            if (snapshot != null) {
                try {
                    setField("manifest", BinXml.parse(snapshot));
                    call("render", new Class<?>[0]);
                } catch (Exception ignored) {
                    // Original error below is the honest report.
                }
            }
            error("Bulk export failed; manifest restored to "
                    + "before the attempt where possible: "
                    + describe(e));
        }
    }

    private void showResult(String message) {
        new AlertDialog.Builder(activity)
                .setTitle("Make exported — activities, receivers, providers, services")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void error(String message) {
        new AlertDialog.Builder(activity)
                .setTitle("Make exported — activities, receivers, providers, services")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void setStatus(String text) {
        try {
            Object status = field("status");
            if (status instanceof TextView) {
                ((TextView) status).setText(text);
            }
        } catch (Exception ignored) {
            // Status line is cosmetic; staging already recorded.
        }
    }

    private static String describe(Exception e) {
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        String message = cause.getMessage();
        return cause.getClass().getSimpleName()
                + (message == null || message.isEmpty()
                        ? "" : ": " + message);
    }

    private Object field(String name) throws Exception {
        Field field = activity.getClass()
                .getDeclaredField(name);
        field.setAccessible(true);
        return field.get(activity);
    }

    private void setField(String name, Object value)
            throws Exception {
        Field field = activity.getClass()
                .getDeclaredField(name);
        field.setAccessible(true);
        field.set(activity, value);
    }

    private Object call(String name, Class<?>[] types,
                        Object... args) throws Exception {
        Method method = activity.getClass()
                .getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }
}
