/* M1 provenance: exact-patch-java. Verbatim from patches/src/PermissionEditor.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/**
 * "Permissions" button in the decompiler top row (new in
 * 3.150): manifest permission editing staged exactly like the
 * per-component exported edits (snapshot + recordManifest +
 * render, reached by reflection; undo from Changes), plus the
 * door to FileAccessActivity for file write access.
 *
 * Roads:
 * - Bulk clear guard permissions on receivers + providers
 *   (pairs with Export all).
 * - Per-component android:permission (receivers/services/
 *   activities) and android:readPermission/writePermission
 *   (providers): view, set, remove. Reference/other stored
 *   forms are shown and refused for rewrite; removal stays
 *   available because dropping the attribute is always safe.
 * - uses-permission entries: list, remove, add (validated).
 * - Declared <permission> protectionLevel: view and set the
 *   base level, preserving flag bits; non-int forms refused.
 *
 * Staged only: applies on repackage + install of the modified
 * copy. The installed original's permissions do not change.
 */
public final class PermissionEditor
        implements View.OnClickListener {

    private final Activity activity;

    public PermissionEditor(Activity activity) {
        this.activity = activity;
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
        } catch (Exception e) {
            error(describe(e));
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle("Permissions")
                .setItems(new String[]{
                        "Clear guard permissions on receivers"
                                + " + providers…",
                        "Edit component permission…",
                        "Uses-permissions…",
                        "Declared permissions"
                                + " (protectionLevel)…",
                        "File write access (chmod / edit files)…"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int which) {
                                switch (which) {
                                    case 0:
                                        confirmBulkClear();
                                        break;
                                    case 1:
                                        pickKind();
                                        break;
                                    case 2:
                                        usesPermissions();
                                        break;
                                    case 3:
                                        declaredPermissions();
                                        break;
                                    default:
                                        openFileAccess();
                                        break;
                                }
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openFileAccess() {
        Intent source = activity.getIntent();
        Intent intent = new Intent(activity,
                FileAccessActivity.class);
        if (source != null) {
            intent.putExtra("control.resedit_pkg",
                    source.getStringExtra("control.resedit_pkg"));
            intent.putExtra("control.resedit_label",
                    source.getStringExtra(
                            "control.resedit_label"));
        }
        activity.startActivity(intent);
    }

    // ---- manifest access (reflection into the editor) ----

    private BinXml manifest() throws Exception {
        return (BinXml) field("manifest");
    }

    private int splitCount() {
        try {
            Object splits = field("splitPaths");
            return splits instanceof List
                    ? ((List<?>) splits).size() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private List<BinXml.Element> applicationChildren(
            String kind) throws Exception {
        List<BinXml.Element> out = new ArrayList<>();
        BinXml manifest = manifest();
        if (manifest == null || manifest.root() == null) {
            return out;
        }
        for (BinXml.Element app : manifest.root()
                .childElements("application")) {
            out.addAll(app.childElements(kind));
        }
        return out;
    }

    private List<BinXml.Element> rootChildren(String kind)
            throws Exception {
        BinXml manifest = manifest();
        if (manifest == null || manifest.root() == null) {
            return new ArrayList<>();
        }
        return manifest.root().childElements(kind);
    }

    private interface Mutation {
        void run() throws Exception;
    }

    /**
     * Stage one manifest mutation with snapshot undo, exactly
     * like ResourceEditorActivity's own edits. On failure the
     * snapshot is restored so no half-mutated manifest is left
     * without an undo record.
     */
    private void stage(String desc, String before, String after,
                       Mutation mutation, String result) {
        byte[] snapshot = null;
        try {
            snapshot = (byte[]) call("manifestSnapshot",
                    new Class<?>[0]);
            mutation.run();
            call("recordManifest",
                    new Class<?>[]{String.class, String.class,
                            String.class, byte[].class},
                    desc, before, after, snapshot);
            call("render", new Class<?>[0]);
            setStatus(desc + " staged — repackage + install "
                    + "the modified copy to apply.");
            show(desc, result);
        } catch (Exception e) {
            if (snapshot != null) {
                try {
                    setField("manifest", BinXml.parse(snapshot));
                    call("render", new Class<?>[0]);
                } catch (Exception ignored) {
                    // Original error is the honest report.
                }
            }
            error(desc + " failed; manifest restored to before "
                    + "the attempt where possible: "
                    + describe(e));
        }
    }

    // ---- bulk clear ----

    private static final class GuardScan {
        final List<PermissionEdit.Guard> guards =
                new ArrayList<>();
        final IdentityHashMap<PermissionEdit.Guard,
                BinXml.Element> elements = new IdentityHashMap<>();
    }

    private GuardScan scanGuards(String[] kinds) throws Exception {
        GuardScan scan = new GuardScan();
        for (String kind : kinds) {
            for (BinXml.Element element
                    : applicationChildren(kind)) {
                String name = element.androidAttrString("name");
                for (String attrName
                        : PermissionEdit.guardAttrs(kind)) {
                    BinXml.Attr attr =
                            element.androidAttr(attrName);
                    String value = attr == null ? null
                            : attr.displayValue();
                    boolean rewritable = PermissionEdit.rewritable(
                            attr == null ? null
                                    : Integer.valueOf(
                                            attr.dataType));
                    PermissionEdit.Guard guard =
                            new PermissionEdit.Guard(kind, name,
                                    attrName, value, rewritable,
                                    attr == null ? "unset"
                                            : "type "
                                                    + attr.dataType);
                    scan.guards.add(guard);
                    scan.elements.put(guard, element);
                }
            }
        }
        return scan;
    }

    private void confirmBulkClear() {
        try {
            GuardScan scan = scanGuards(
                    new String[]{"receiver", "provider"});
            PermissionEdit.ClearPlan plan =
                    PermissionEdit.planClear(scan.guards);
            new AlertDialog.Builder(activity)
                    .setTitle("Clear guard permissions")
                    .setMessage(PermissionEdit
                            .clearConfirmMessage(plan,
                                    splitCount()))
                    .setPositiveButton("Stage removal",
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d, int w) {
                                    applyBulkClear();
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Exception e) {
            error(describe(e));
        }
    }

    private void applyBulkClear() {
        try {
            final GuardScan scan = scanGuards(
                    new String[]{"receiver", "provider"});
            final PermissionEdit.ClearPlan plan =
                    PermissionEdit.planClear(scan.guards);
            if (plan.toClear.isEmpty()) {
                show("Clear guard permissions", PermissionEdit
                        .clearResultMessage(plan, false));
                return;
            }
            stage("Clear guard permissions (receivers"
                            + " + providers)",
                    PermissionEdit.clearChangeSummary(plan),
                    plan.toClear.size()
                            + " guard permission(s) removed",
                    new Mutation() {
                        @Override
                        public void run() {
                            for (PermissionEdit.Guard guard
                                    : plan.toClear) {
                                BinXml.Element element =
                                        scan.elements.get(guard);
                                if (element != null) {
                                    element.removeAttr(
                                            BinXml.ANDROID_NS,
                                            guard.attr);
                                }
                            }
                        }
                    },
                    PermissionEdit.clearResultMessage(plan, true));
        } catch (Exception e) {
            error(describe(e));
        }
    }

    // ---- per-component permission ----

    private void pickKind() {
        final String[] kinds = {"receiver", "provider",
                "service", "activity"};
        new AlertDialog.Builder(activity)
                .setTitle("Edit component permission")
                .setItems(new String[]{"Receivers", "Providers",
                        "Services", "Activities"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int which) {
                                pickComponent(kinds[which]);
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickComponent(final String kind) {
        try {
            final List<BinXml.Element> elements =
                    applicationChildren(kind);
            if (elements.isEmpty()) {
                show("Edit component permission",
                        "No " + kind + "s declared in the base "
                                + "manifest.");
                return;
            }
            String[] labels = new String[elements.size()];
            for (int i = 0; i < elements.size(); i++) {
                BinXml.Element element = elements.get(i);
                StringBuilder sb = new StringBuilder();
                String name = element.androidAttrString("name");
                sb.append(name == null ? "(unnamed)" : name);
                for (String attrName
                        : PermissionEdit.guardAttrs(kind)) {
                    BinXml.Attr attr =
                            element.androidAttr(attrName);
                    sb.append("\n  ").append(attrName).append('=')
                            .append(attr == null ? "(unset)"
                                    : attr.displayValue());
                }
                labels[i] = sb.toString();
            }
            new AlertDialog.Builder(activity)
                    .setTitle(kind + "s · " + elements.size())
                    .setItems(labels,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d,
                                        int which) {
                                    pickAttr(kind,
                                            elements.get(which));
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Exception e) {
            error(describe(e));
        }
    }

    private void pickAttr(final String kind,
                          final BinXml.Element element) {
        final String[] attrs = PermissionEdit.guardAttrs(kind);
        if (attrs.length == 1) {
            editGuard(kind, element, attrs[0]);
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle(element.androidAttrString("name"))
                .setItems(attrs,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int which) {
                                editGuard(kind, element,
                                        attrs[which]);
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void editGuard(final String kind,
                           final BinXml.Element element,
                           final String attrName) {
        final String name = element.androidAttrString("name");
        final BinXml.Attr attr = element.androidAttr(attrName);
        final String current = attr == null ? null
                : attr.displayValue();
        final boolean rewritable = PermissionEdit.rewritable(
                attr == null ? null
                        : Integer.valueOf(attr.dataType));
        final EditText input = new EditText(activity);
        input.setText(current == null ? "" : current);
        input.setHint("permission name, e.g. com.example.GUARD");
        String message = kind + " " + name + "\nandroid:"
                + attrName + " = "
                + (current == null ? "(unset)" : current)
                + (rewritable ? ""
                        : "\n\nStored as a reference/other form "
                                + "(type " + attr.dataType
                                + ") — rewriting it here is "
                                + "refused; removing the "
                                + "attribute is still available.")
                + "\n\nStaged only; applies on repackage + "
                + "install. Clearing it opens this component "
                + "to any app (subject to exported state).";
        AlertDialog.Builder builder =
                new AlertDialog.Builder(activity)
                        .setTitle("android:" + attrName)
                        .setMessage(message)
                        .setView(input)
                        .setNegativeButton("Cancel", null);
        if (rewritable) {
            builder.setPositiveButton("Stage value",
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(
                                DialogInterface d, int w) {
                            final String value = input.getText()
                                    .toString().trim();
                            if (!PermissionEdit
                                    .validPermissionName(value)) {
                                error("Not a valid permission "
                                        + "name: " + value);
                                return;
                            }
                            stage("Set " + kind + " " + name
                                            + " android:" + attrName,
                                    current == null ? "(unset)"
                                            : current,
                                    value,
                                    new Mutation() {
                                        @Override
                                        public void run() {
                                            element
                                                    .setAndroidAttrString(
                                                            attrName,
                                                            value);
                                        }
                                    },
                                    "Staged android:" + attrName
                                            + "=" + value
                                            + " on " + kind + " "
                                            + name + ". Applies on "
                                            + "repackage + install; "
                                            + "undo from Changes.");
                        }
                    });
        }
        if (attr != null) {
            builder.setNeutralButton("Remove attribute",
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(
                                DialogInterface d, int w) {
                            stage("Remove " + kind + " " + name
                                            + " android:" + attrName,
                                    current, "(removed)",
                                    new Mutation() {
                                        @Override
                                        public void run() {
                                            element.removeAttr(
                                                    BinXml.ANDROID_NS,
                                                    attrName);
                                        }
                                    },
                                    "Staged removal of android:"
                                            + attrName + " from "
                                            + kind + " " + name
                                            + ". Applies on "
                                            + "repackage + install; "
                                            + "undo from Changes.");
                        }
                    });
        }
        builder.show();
    }

    // ---- uses-permission ----

    private void usesPermissions() {
        try {
            final List<BinXml.Element> entries =
                    new ArrayList<>();
            entries.addAll(rootChildren("uses-permission"));
            entries.addAll(rootChildren(
                    "uses-permission-sdk-23"));
            entries.addAll(rootChildren(
                    "uses-permission-sdk-m"));
            String[] labels = new String[entries.size() + 1];
            for (int i = 0; i < entries.size(); i++) {
                BinXml.Element element = entries.get(i);
                String name = element.androidAttrString("name");
                String maxSdk = element.androidAttrString(
                        "maxSdkVersion");
                labels[i] = (name == null ? "(unnamed)" : name)
                        + "  [" + element.name
                        + (maxSdk == null ? ""
                                : " maxSdk=" + maxSdk)
                        + "] — tap to remove (staged)";
            }
            labels[entries.size()] = "＋ Add uses-permission…";
            new AlertDialog.Builder(activity)
                    .setTitle("Uses-permissions · "
                            + entries.size())
                    .setItems(labels,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d,
                                        int which) {
                                    if (which == entries.size()) {
                                        addUsesPermission(entries);
                                    } else {
                                        removeUsesPermission(
                                                entries.get(which));
                                    }
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Exception e) {
            error(describe(e));
        }
    }

    private void removeUsesPermission(
            final BinXml.Element element) {
        final String name = element.androidAttrString("name");
        new AlertDialog.Builder(activity)
                .setTitle("Remove uses-permission")
                .setMessage(name + "\n\nStaged only; applies on "
                        + "repackage + install. The app may "
                        + "crash or lose features that need this "
                        + "permission. Undo from Changes.")
                .setPositiveButton("Stage removal",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                stage("Remove uses-permission "
                                                + name,
                                        name, "(removed)",
                                        new Mutation() {
                                            @Override
                                            public void run() {
                                                element
                                                        .removeFromParent();
                                            }
                                        },
                                        "Staged removal of "
                                                + "uses-permission "
                                                + name + ".");
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addUsesPermission(
            final List<BinXml.Element> existing) {
        final EditText input = new EditText(activity);
        input.setHint("android.permission.INTERNET");
        new AlertDialog.Builder(activity)
                .setTitle("Add uses-permission")
                .setMessage("Staged only; applies on repackage "
                        + "+ install. Dangerous permissions "
                        + "still need the runtime grant. Undo "
                        + "from Changes.")
                .setView(input)
                .setPositiveButton("Stage add",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                final String name = input.getText()
                                        .toString().trim();
                                if (!PermissionEdit
                                        .validPermissionName(name)) {
                                    error("Not a valid "
                                            + "permission name: "
                                            + name);
                                    return;
                                }
                                for (BinXml.Element element
                                        : existing) {
                                    if (name.equals(element
                                            .androidAttrString(
                                                    "name"))) {
                                        error(name + " is already "
                                                + "declared.");
                                        return;
                                    }
                                }
                                stage("Add uses-permission " + name,
                                        "(absent)", name,
                                        new Mutation() {
                                            @Override
                                            public void run()
                                                    throws Exception {
                                                BinXml.Element root =
                                                        manifest()
                                                                .root();
                                                BinXml.Element added =
                                                        root.addElement(
                                                                "uses-permission");
                                                added.setAndroidAttrString(
                                                        "name", name);
                                                // Keep it before
                                                // <application>,
                                                // where manifests
                                                // conventionally
                                                // declare it.
                                                root.children.remove(
                                                        added);
                                                int at = root.children
                                                        .size();
                                                for (int i = 0;
                                                     i < root.children
                                                             .size();
                                                     i++) {
                                                    Object child =
                                                            root.children
                                                                    .get(i);
                                                    if (child instanceof
                                                            BinXml.Element
                                                            && "application"
                                                            .equals(((BinXml.Element) child).name)) {
                                                        at = i;
                                                        break;
                                                    }
                                                }
                                                root.children.add(at,
                                                        added);
                                            }
                                        },
                                        "Staged uses-permission "
                                                + name + ".");
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---- declared <permission> protectionLevel ----

    private void declaredPermissions() {
        try {
            final List<BinXml.Element> entries =
                    rootChildren("permission");
            if (entries.isEmpty()) {
                show("Declared permissions",
                        "No <permission> declarations in the "
                                + "base manifest.");
                return;
            }
            String[] labels = new String[entries.size()];
            for (int i = 0; i < entries.size(); i++) {
                BinXml.Element element = entries.get(i);
                BinXml.Attr attr =
                        element.androidAttr("protectionLevel");
                String label = PermissionEdit
                        .protectionLevelLabel(
                                attr == null ? null
                                        : Integer.valueOf(
                                                attr.dataType),
                                attr == null ? 0 : attr.data);
                labels[i] = element.androidAttrString("name")
                        + "\n  protectionLevel="
                        + (label == null
                                ? attr.displayValue()
                                        + " (type "
                                        + attr.dataType
                                        + ", not rewritable here)"
                                : label);
            }
            new AlertDialog.Builder(activity)
                    .setTitle("Declared permissions · "
                            + entries.size())
                    .setItems(labels,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(
                                        DialogInterface d,
                                        int which) {
                                    editProtectionLevel(
                                            entries.get(which));
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Exception e) {
            error(describe(e));
        }
    }

    private void editProtectionLevel(
            final BinXml.Element element) {
        final String name = element.androidAttrString("name");
        final BinXml.Attr attr =
                element.androidAttr("protectionLevel");
        final String label = PermissionEdit.protectionLevelLabel(
                attr == null ? null
                        : Integer.valueOf(attr.dataType),
                attr == null ? 0 : attr.data);
        if (label == null) {
            error(name + ": protectionLevel stored as "
                    + attr.displayValue() + " (type "
                    + attr.dataType + ") — not rewritable here; "
                    + "use the manifest XML editor.");
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle(name)
                .setMessage("Current: " + label
                        + "\n\nLowering protectionLevel lets more "
                        + "apps obtain this permission; signature"
                        + " restricts it to same-signer apps. "
                        + "Flag bits are preserved. Staged only; "
                        + "applies on repackage + install.")
                .setItems(PermissionEdit.PROTECTION_LEVELS,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d,
                                    final int which) {
                                final int oldData = attr == null
                                        ? 0 : attr.data;
                                final int newData =
                                        (oldData & ~0xF) | which;
                                stage("Set protectionLevel "
                                                + name,
                                        label,
                                        PermissionEdit
                                                .PROTECTION_LEVELS[which],
                                        new Mutation() {
                                            @Override
                                            public void run() {
                                                element.setAndroidAttr(
                                                        "protectionLevel",
                                                        Arsc.Value.intDec(
                                                                newData));
                                            }
                                        },
                                        "Staged protectionLevel="
                                                + PermissionEdit
                                                        .PROTECTION_LEVELS[which]
                                                + " on " + name
                                                + ".");
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---- plumbing ----

    private void show(String title, String message) {
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void error(String message) {
        show("Permissions", message);
    }

    private void setStatus(String text) {
        try {
            Object status = field("status");
            if (status instanceof TextView) {
                ((TextView) status).setText(text);
            }
        } catch (Exception ignored) {
            // Cosmetic only.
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
