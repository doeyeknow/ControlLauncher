/* M1 provenance: exact-patch-java. Verbatim from patches/src/ComponentInteractActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Decompiler extras (new in 3.149): interact with the target
 * app's broadcast receivers and content providers.
 *
 * Receivers: pick one, edit action/data/MIME/categories/extras,
 * send explicit or implicit, normal or ordered (result code,
 * data and extras shown when Android delivers them). Roads:
 * direct sendBroadcast from Control (exported receivers, guard
 * permission permitting) and run-as `am broadcast` as the
 * debuggable copy itself (reaches its non-exported receivers).
 * Action is pre-filled from the receiver's manifest intent
 * filters, parsed from the installed APK's binary manifest.
 *
 * Providers: pick one, build the content URI, then query /
 * getType / insert / update / delete / call / open-read /
 * canonicalize through ContentResolver (exported providers and
 * granted URI permissions), or through run-as `content ...` as
 * the debuggable copy. Writes confirm first and report the
 * exact affected count / returned URI / refusal.
 *
 * Every send and write confirms first, reports the exact
 * outcome (SecurityException and friends are shown, never
 * dressed as success), and appends to an interaction journal
 * in Control's private storage (operation + target + outcome;
 * extra/value contents are not journaled). Last-used inputs
 * persist per target package.
 */
public class ComponentInteractActivity extends Activity {

    public static final String EXTRA_PKG = "control.resedit_pkg";
    public static final String EXTRA_LABEL = "control.resedit_label";

    private static final int CURSOR_CAP = 100;
    private static final int CELL_CAP = 200;
    private static final int STREAM_CAP = 64 * 1024;

    private String pkg;
    private String label;
    private TextView status;
    private TextView output;
    private LinearLayout receiverBox;
    private LinearLayout presetBox;
    private LinearLayout providerBox;

    private ActivityInfo selectedReceiver;
    private ProviderInfo selectedProvider;
    /** receiver class -> filter actions/categories from manifest */
    private final Map<String, List<String>> filterActions =
            new LinkedHashMap<>();
    private final Map<String, List<String>> filterCategories =
            new LinkedHashMap<>();

    private EditText actionField;
    private EditText dataField;
    private EditText mimeField;
    private EditText categoriesField;
    private EditText extrasField;
    private CheckBox explicitBox;
    private CheckBox orderedBox;
    private CheckBox foregroundBox;
    private CheckBox stoppedBox;

    private EditText uriField;
    private EditText pathField;
    private EditText projectionField;
    private EditText selectionField;
    private EditText selectionArgsField;
    private EditText sortField;
    private EditText valuesField;
    private EditText methodField;
    private EditText argField;
    private EditText callExtrasField;
    private CheckBox runAsProviderBox;
    private CheckBox shellProviderBox;
    private TextView extPermState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pkg = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_PKG);
        label = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_LABEL);
        if (label == null || label.isEmpty()) label = pkg;

        LinearLayout root = column();
        root.setBackgroundColor(Color.rgb(16, 22, 19));
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        root.addView(text("Interact · " + label, 20, true));
        status = text("Send broadcasts to this app's receivers "
                + "and query/call/write its content providers. "
                + "Direct road reaches exported components; the "
                + "run-as road speaks as the debuggable copy "
                + "itself and reaches non-exported ones. Every "
                + "send/write confirms first and reports the "
                + "exact outcome.", 13, false);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = column();
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        body.addView(text("Broadcast receivers", 16, true));
        receiverBox = column();
        body.addView(receiverBox);
        // 3.218: sendable preset options first (tap to send),
        // text boxes below are advanced-only.
        body.addView(text("Tap a receiver, then tap a "
                + "sendable option:", 13, true));
        presetBox = column();
        presetBox.addView(text("(select a receiver above)",
                12, false));
        body.addView(presetBox);
        body.addView(text("Advanced (optional)", 13, true));
        actionField = field(body, "Action (pre-filled from "
                + "intent filters when known)");
        dataField = field(body, "Data URI (optional)");
        mimeField = field(body, "MIME type (optional)");
        categoriesField = field(body, "Categories "
                + "(comma separated, optional)");
        extrasField = multiField(body, "Extras, one per line: "
                + "key=value, count:int=5, on:boolean=true");
        LinearLayout flags = row();
        explicitBox = check(flags, "Explicit", true);
        orderedBox = check(flags, "Ordered", false);
        foregroundBox = check(flags, "Foreground", false);
        stoppedBox = check(flags, "Include stopped", true);
        body.addView(flags);
        LinearLayout sendRow = row();
        sendRow.addView(button("Send broadcast…",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirmSend(false);
                    }
                }));
        sendRow.addView(button("Send via run-as…",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirmSend(true);
                    }
                }));
        body.addView(sendRow);

        body.addView(text("Content providers", 16, true));
        providerBox = column();
        body.addView(providerBox);
        pathField = field(body, "Path under authority "
                + "(optional, e.g. items/1)");
        uriField = field(body, "Content URI");
        projectionField = field(body, "Projection columns "
                + "(comma separated, blank = all)");
        selectionField = field(body, "Selection / where "
                + "(e.g. _id=?)");
        selectionArgsField = multiField(body,
                "Selection args, one per line");
        sortField = field(body, "Sort order (optional)");
        valuesField = multiField(body, "Values for insert/update, "
                + "one per line: name=value, count:int=5");
        methodField = field(body, "call() method");
        argField = field(body, "call() arg (optional)");
        callExtrasField = multiField(body, "call() extras, "
                + "one per line, typed like broadcast extras");
        LinearLayout roadRow = row();
        runAsProviderBox = check(roadRow,
                "Provider ops via run-as (debuggable copy)",
                false);
        body.addView(roadRow);
        LinearLayout shellRow = row();
        shellProviderBox = check(shellRow,
                "Provider ops via shell helper (uid 2000)",
                false);
        body.addView(shellRow);
        // Roads are mutually exclusive; neither = direct.
        runAsProviderBox.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        if (checked) {
                            shellProviderBox.setChecked(false);
                        }
                    }
                });
        shellProviderBox.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        if (checked) {
                            runAsProviderBox.setChecked(false);
                        }
                    }
                });
        body.addView(text("External providers permission",
                16, true));
        extPermState = text(
                ExternalProviders.stateLine(this), 12, false);
        extPermState.setTypeface(Typeface.MONOSPACE);
        body.addView(extPermState);
        LinearLayout grantRow = row();
        grantRow.addView(button(
                "Attempt grant via bridge…",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirmGrantExternal();
                    }
                }));
        grantRow.addView(button("Refresh state",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        extPermState.setText(
                                ExternalProviders.stateLine(
                                        ComponentInteractActivity
                                                .this));
                    }
                }));
        body.addView(grantRow);
        LinearLayout opRow1 = row();
        opRow1.addView(button("Query", opListener("query")));
        opRow1.addView(button("getType", opListener("getType")));
        opRow1.addView(button("Canonicalize",
                opListener("canonicalize")));
        opRow1.addView(button("Open / read", opListener("open")));
        body.addView(opRow1);
        LinearLayout opRow2 = row();
        opRow2.addView(button("Insert…", opListener("insert")));
        opRow2.addView(button("Update…", opListener("update")));
        opRow2.addView(button("Delete…", opListener("delete")));
        opRow2.addView(button("Call…", opListener("call")));
        body.addView(opRow2);

        output = text("", 12, false);
        output.setTypeface(Typeface.MONOSPACE);
        output.setTextIsSelectable(true);
        body.addView(output);

        setContentView(root);
        restoreInputs();
        loadComponents();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveInputs();
    }

    // ---- component lists ----

    private void loadComponents() {
        if (pkg == null || pkg.isEmpty()) {
            output.setText("No app was given to interact with.");
            return;
        }
        new Thread(new Runnable() {
            @Override public void run() {
                readManifestFilters();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        buildLists();
                    }
                });
            }
        }, "control-interact-load").start();
    }

    private void buildLists() {
        try {
            PackageManager pm = getPackageManager();
            int flags = PackageManager.GET_RECEIVERS
                    | PackageManager.GET_PROVIDERS
                    | PackageManager.MATCH_DISABLED_COMPONENTS;
            PackageInfo info = pm.getPackageInfo(pkg, flags);
            receiverBox.removeAllViews();
            ActivityInfo[] receivers = info.receivers;
            if (receivers == null || receivers.length == 0) {
                receiverBox.addView(text(
                        "No broadcast receivers declared.",
                        13, false));
            } else {
                for (final ActivityInfo receiver : receivers) {
                    Button b = button(shortName(receiver.name)
                            + (receiver.exported
                                    ? " · exported"
                                    : " · not exported")
                            + (receiver.enabled
                                    ? "" : " · disabled"),
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    selectReceiver(receiver);
                                }
                            });
                    receiverBox.addView(b);
                }
            }
            providerBox.removeAllViews();
            ProviderInfo[] providers = info.providers;
            if (providers == null || providers.length == 0) {
                providerBox.addView(text(
                        "No content providers declared.",
                        13, false));
            } else {
                for (final ProviderInfo provider : providers) {
                    Button b = button(shortName(provider.name)
                            + " · " + provider.authority
                            + (provider.exported
                                    ? " · exported"
                                    : " · not exported")
                            + (provider.enabled
                                    ? "" : " · disabled"),
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    selectProvider(provider);
                                }
                            });
                    providerBox.addView(b);
                }
            }
        } catch (Exception e) {
            output.setText("Components unreadable: " + describe(e));
        }
    }

    private void selectReceiver(ActivityInfo receiver) {
        selectedReceiver = receiver;
        List<String> actions = filterActions.get(receiver.name);
        if (actions != null && !actions.isEmpty()
                && actionField.getText().toString().trim()
                        .isEmpty()) {
            actionField.setText(actions.get(0));
        }
        List<String> categories =
                filterCategories.get(receiver.name);
        if (categories != null && !categories.isEmpty()
                && categoriesField.getText().toString().trim()
                        .isEmpty()) {
            categoriesField.setText(join(categories, ", "));
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Receiver ").append(receiver.name).append('\n');
        sb.append("exported=").append(receiver.exported)
                .append(" enabled=").append(receiver.enabled)
                .append(" permission=")
                .append(receiver.permission == null
                        ? "(none)" : receiver.permission)
                .append('\n');
        sb.append("intent-filter actions: ")
                .append(actions == null || actions.isEmpty()
                        ? "(none found in manifest)"
                        : join(actions, ", "))
                .append('\n');
        sb.append("intent-filter categories: ")
                .append(categories == null || categories.isEmpty()
                        ? "(none)" : join(categories, ", "))
                .append('\n');
        sb.append(receiver.exported
                ? "Direct send can reach it"
                        + (receiver.permission != null
                                ? " if Control holds the guard "
                                        + "permission."
                                : ".")
                : "Not exported: direct send will be refused; "
                        + "use Send via run-as with the debuggable "
                        + "copy installed.");
        output.setText(sb.toString());
        buildPresets(receiver, actions, categories);
    }

    /** Tap-to-send preset options for the selected receiver. */
    private void buildPresets(final ActivityInfo receiver,
                              List<String> actions,
                              List<String> categories) {
        if (presetBox == null) return;
        presetBox.removeAllViews();
        List<String> options = new ArrayList<>();
        if (actions != null) options.addAll(actions);
        if (options.isEmpty()) {
            options.add("android.intent.action.BOOT_COMPLETED");
            options.add("android.intent.action.MY_PACKAGE_REPLACED");
            options.add("android.intent.action.PACKAGE_REPLACED");
            options.add("android.intent.action.TIME_SET");
            options.add("android.net.conn.CONNECTIVITY_CHANGE");
        }
        for (final String action : options) {
            String label = "▶ Send " + shortAction(action)
                    + (receiver.exported ? "" : " (run-as)");
            presetBox.addView(button(label,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            selectedReceiver = receiver;
                            actionField.setText(action);
                            List<String> cats = filterCategories
                                    .get(receiver.name);
                            categoriesField.setText(cats == null
                                    ? "" : join(cats, ", "));
                            // Non-exported: run-as road speaks
                            // as the debuggable copy itself.
                            confirmSend(!receiver.exported);
                        }
                    }));
        }
    }

    private static String shortAction(String action) {
        if (action == null) return "";
        int dot = action.lastIndexOf('.');
        return dot >= 0 && action.length() - dot > 3
                ? action.substring(dot + 1) + "  (" + action + ")"
                : action;
    }

    private void selectProvider(ProviderInfo provider) {
        selectedProvider = provider;
        uriField.setText(ComponentInteract.buildContentUri(
                provider.authority,
                pathField.getText().toString()));
        StringBuilder sb = new StringBuilder();
        sb.append("Provider ").append(provider.name).append('\n');
        sb.append("authority=").append(provider.authority)
                .append("\nexported=").append(provider.exported)
                .append(" enabled=").append(provider.enabled)
                .append("\nreadPermission=")
                .append(provider.readPermission == null
                        ? "(none)" : provider.readPermission)
                .append("\nwritePermission=")
                .append(provider.writePermission == null
                        ? "(none)" : provider.writePermission)
                .append("\ngrantUriPermissions=")
                .append(provider.grantUriPermissions)
                .append("\nmultiprocess=")
                .append(provider.multiprocess).append('\n');
        sb.append(provider.exported
                ? "Direct ContentResolver road can reach it, "
                        + "subject to its read/write permissions."
                : "Not exported: direct road will be refused "
                        + "unless a URI grant exists; tick run-as "
                        + "with the debuggable copy installed.");
        output.setText(sb.toString());
    }

    /** Receiver intent-filter actions/categories from the
     *  installed APK's binary manifest (PackageManager does not
     *  expose them). Base APK only; split manifests are noted
     *  as a ceiling in the audit. */
    private void readManifestFilters() {
        try {
            ApplicationInfo app = getPackageManager()
                    .getApplicationInfo(pkg, 0);
            if (app.sourceDir == null) return;
            ZipFile zip = new ZipFile(app.sourceDir);
            try {
                ZipEntry entry = zip.getEntry("AndroidManifest.xml");
                if (entry == null) return;
                InputStream in = zip.getInputStream(entry);
                ByteArrayOutputStream bytes =
                        new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bytes.write(buf, 0, n);
                }
                in.close();
                BinXml manifest = BinXml.parse(bytes.toByteArray());
                if (manifest == null || manifest.root() == null) {
                    return;
                }
                for (BinXml.Element receiver
                        : manifest.findAll("receiver")) {
                    String name = ComponentInteract.resolveClass(
                            pkg, receiver.androidAttrString("name"));
                    if (name == null) continue;
                    List<String> actions = new ArrayList<>();
                    List<String> categories = new ArrayList<>();
                    for (BinXml.Element filter : receiver
                            .childElements("intent-filter")) {
                        for (BinXml.Element action : filter
                                .childElements("action")) {
                            String a = action
                                    .androidAttrString("name");
                            if (a != null && !actions.contains(a)) {
                                actions.add(a);
                            }
                        }
                        for (BinXml.Element category : filter
                                .childElements("category")) {
                            String c = category
                                    .androidAttrString("name");
                            if (c != null
                                    && !categories.contains(c)) {
                                categories.add(c);
                            }
                        }
                    }
                    filterActions.put(name, actions);
                    filterCategories.put(name, categories);
                }
            } finally {
                zip.close();
            }
        } catch (Exception e) {
            // Filters are a pre-fill nicety; lists still work.
        }
    }

    // ---- broadcasts ----

    private ComponentInteract.BroadcastSpec readSpec(
            StringBuilder error) {
        ComponentInteract.ParseResult extras =
                ComponentInteract.parseTyped(
                        extrasField.getText().toString());
        if (!extras.ok()) {
            error.append("Extras: ").append(extras.error);
            return null;
        }
        ComponentInteract.BroadcastSpec spec =
                new ComponentInteract.BroadcastSpec();
        spec.pkg = pkg;
        spec.receiverClass = selectedReceiver == null ? null
                : selectedReceiver.name;
        spec.explicit = explicitBox.isChecked();
        spec.action = actionField.getText().toString();
        spec.dataUri = dataField.getText().toString();
        spec.mimeType = mimeField.getText().toString();
        spec.categories = ComponentInteract.splitList(
                categoriesField.getText().toString());
        spec.extras = extras.values;
        spec.includeStopped = stoppedBox.isChecked();
        spec.foreground = foregroundBox.isChecked();
        String problem = spec.validate();
        if (problem != null) {
            error.append(problem);
            return null;
        }
        return spec;
    }

    private void confirmSend(final boolean viaRunAs) {
        StringBuilder error = new StringBuilder();
        final ComponentInteract.BroadcastSpec spec =
                readSpec(error);
        if (spec == null) {
            output.setText(error.toString());
            return;
        }
        final boolean ordered = orderedBox.isChecked();
        String road = viaRunAs
                ? "via run-as as " + pkg
                        + " (debuggable copy; ordered result "
                        + "comes back as am output)"
                : "directly from Control";
        new AlertDialog.Builder(this)
                .setTitle("Send broadcast?")
                .setMessage(spec.summary() + "\n"
                        + (ordered ? "ordered, " : "")
                        + road + ". The receiver will run with "
                        + "these extras.")
                .setPositiveButton("Send",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d,
                                                int w) {
                                if (viaRunAs) {
                                    sendViaRunAs(spec);
                                } else {
                                    sendDirect(spec, ordered);
                                }
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private Intent buildIntent(
            ComponentInteract.BroadcastSpec spec) {
        Intent intent = new Intent();
        if (spec.explicit) {
            intent.setComponent(new ComponentName(spec.pkg,
                    spec.receiverClass));
        } else {
            intent.setPackage(spec.pkg);
        }
        if (ComponentInteract.notBlank(spec.action)) {
            intent.setAction(spec.action.trim());
        }
        boolean hasData = ComponentInteract.notBlank(spec.dataUri);
        boolean hasType = ComponentInteract.notBlank(spec.mimeType);
        if (hasData && hasType) {
            intent.setDataAndType(Uri.parse(spec.dataUri.trim()),
                    spec.mimeType.trim());
        } else if (hasData) {
            intent.setData(Uri.parse(spec.dataUri.trim()));
        } else if (hasType) {
            intent.setType(spec.mimeType.trim());
        }
        for (String category : spec.categories) {
            intent.addCategory(category);
        }
        for (Map.Entry<String, ComponentInteract.Typed> e
                : spec.extras.entrySet()) {
            putExtra(intent, e.getKey(), e.getValue());
        }
        int flags = 0;
        if (spec.includeStopped) {
            flags |= Intent.FLAG_INCLUDE_STOPPED_PACKAGES;
        }
        if (spec.foreground) {
            flags |= Intent.FLAG_RECEIVER_FOREGROUND;
        }
        intent.addFlags(flags);
        return intent;
    }

    private void putExtra(Intent intent, String key,
            ComponentInteract.Typed typed) {
        switch (typed.type) {
            case "int":
                intent.putExtra(key, (Integer) typed.value);
                break;
            case "long":
                intent.putExtra(key, (Long) typed.value);
                break;
            case "float":
                intent.putExtra(key, (Float) typed.value);
                break;
            case "double":
                intent.putExtra(key, (Double) typed.value);
                break;
            case "boolean":
                intent.putExtra(key, (Boolean) typed.value);
                break;
            case "null":
                intent.putExtra(key, (String) null);
                break;
            default:
                intent.putExtra(key, (String) typed.value);
        }
    }

    private void sendDirect(
            final ComponentInteract.BroadcastSpec spec,
            boolean ordered) {
        saveInputs();
        try {
            Intent intent = buildIntent(spec);
            if (ordered) {
                output.setText("Ordered broadcast sent: "
                        + spec.summary()
                        + "\nWaiting for result…");
                sendOrderedBroadcast(intent, null,
                        new BroadcastReceiver() {
                            @Override
                            public void onReceive(Context context,
                                                  Intent result) {
                                Map<String, String> extras =
                                        flattenBundle(
                                                getResultExtras(
                                                        false));
                                String text = ComponentInteract
                                        .formatResult(
                                                "Ordered result · "
                                                        + spec.summary(),
                                                getResultCode(),
                                                getResultData(),
                                                extras);
                                output.setText(text);
                                journal("BROADCAST_ORDERED",
                                        spec.summary(),
                                        "code=" + getResultCode());
                            }
                        }, new Handler(Looper.getMainLooper()),
                        Activity.RESULT_OK, null, null);
                journal("BROADCAST_ORDERED", spec.summary(),
                        "sent, awaiting result");
            } else {
                sendBroadcast(intent);
                String text = "Broadcast sent: " + spec.summary()
                        + "\nAndroid accepted the send. A normal "
                        + "broadcast has no delivery receipt; "
                        + "use Ordered for a result, and check "
                        + "the app's behavior/logs for effect.";
                output.setText(text);
                journal("BROADCAST", spec.summary(), "sent");
            }
        } catch (Exception e) {
            String text = "Broadcast refused: " + describe(e)
                    + "\n" + spec.summary()
                    + "\nNon-exported receivers and guard "
                    + "permissions refuse direct sends; the "
                    + "run-as road speaks as the debuggable "
                    + "copy itself.";
            output.setText(text);
            journal("BROADCAST", spec.summary(),
                    "refused: " + describe(e));
        }
    }

    private void sendViaRunAs(
            final ComponentInteract.BroadcastSpec spec) {
        saveInputs();
        output.setText("Sending via run-as…");
        new Thread(new Runnable() {
            @Override public void run() {
                List<String> notes = new ArrayList<>();
                String command = ComponentInteract
                        .amBroadcastCommand(spec, notes);
                if (!PrivilegedHelperClient.isRunning()) {
                    PrivilegedHelperClient.start(
                            ComponentInteractActivity.this);
                }
                PrivilegedHelperClient.Result result =
                        PrivilegedHelperClient.runAsExec(pkg, command);
                final StringBuilder sb = new StringBuilder();
                sb.append(result.ok
                        ? "run-as broadcast completed: "
                        : "run-as broadcast refused: ");
                sb.append(spec.summary()).append('\n');
                sb.append("$ ").append(command).append('\n');
                sb.append(result.message);
                for (String note : notes) {
                    sb.append("\nnote: ").append(note);
                }
                if (!result.ok) {
                    sb.append("\nrun-as only works on a "
                            + "debuggable installed copy. Use "
                            + "Convert to debuggable first.");
                }
                journal("BROADCAST_RUNAS", spec.summary(),
                        result.ok ? "ok" : "refused");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        output.setText(sb.toString());
                    }
                });
            }
        }, "control-interact-broadcast").start();
    }

    // ---- providers ----

    private String providerRoadName() {
        if (shellProviderBox != null
                && shellProviderBox.isChecked()) {
            return "shell helper (uid 2000, content CLI)";
        }
        if (runAsProviderBox.isChecked()) {
            return "run-as as " + pkg;
        }
        return "direct ContentResolver";
    }

    private void confirmGrantExternal() {
        new AlertDialog.Builder(this)
                .setTitle("Attempt grant via bridge?")
                .setMessage("The shell bridge will run:\n"
                        + "pm grant " + getPackageName() + " "
                        + ExternalProviders.PERMISSION
                        + "\n\nThis is a signature permission; "
                        + "Android will almost certainly "
                        + "refuse on a normal install. The "
                        + "exact bridge words and "
                        + "checkPermission state before/after "
                        + "are shown either way. The bridge "
                        + "must be paired/running (Deep view) "
                        + "and restarted after updating "
                        + "Control, or it will refuse on its "
                        + "old allowlist.")
                .setPositiveButton("Attempt grant",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                runGrantExternal();
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void runGrantExternal() {
        output.setText("Attempting bridge grant of "
                + ExternalProviders.PERMISSION + "…");
        new Thread(new Runnable() {
            @Override public void run() {
                final String text = ExternalProviders
                        .attemptGrantViaBridge(
                                ComponentInteractActivity.this);
                journal("GRANT_EXTERNAL_PROVIDERS",
                        ExternalProviders.PERMISSION,
                        ExternalProviders.isGranted(
                                ComponentInteractActivity.this)
                                ? "granted" : "denied");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        output.setText(text);
                        extPermState.setText(
                                ExternalProviders.stateLine(
                                        ComponentInteractActivity
                                                .this));
                    }
                });
            }
        }, "control-grant-external").start();
    }

    private View.OnClickListener opListener(final String op) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean write = "insert".equals(op)
                        || "update".equals(op)
                        || "delete".equals(op)
                        || "call".equals(op);
                if (write) {
                    confirmProviderOp(op);
                } else {
                    runProviderOp(op);
                }
            }
        };
    }

    private void confirmProviderOp(final String op) {
        String uri = currentUri();
        String warn = "delete".equals(op)
                ? "\n\nDELETE is destructive: matching rows are "
                        + "removed by the provider."
                : "";
        new AlertDialog.Builder(this)
                .setTitle("Provider " + op + "?")
                .setMessage(op + " on " + uri + "\nRoad: "
                        + providerRoadName()
                        + warn)
                .setPositiveButton("Do it",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d,
                                                int w) {
                                runProviderOp(op);
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String currentUri() {
        String uri = uriField.getText().toString().trim();
        if (uri.isEmpty() && selectedProvider != null) {
            uri = ComponentInteract.buildContentUri(
                    selectedProvider.authority,
                    pathField.getText().toString());
            uriField.setText(uri);
        }
        return uri;
    }

    private void runProviderOp(final String op) {
        saveInputs();
        final String uri = currentUri();
        if (uri.isEmpty()) {
            output.setText("Pick a provider or type a content "
                    + "URI first.");
            return;
        }
        final boolean viaRunAs = runAsProviderBox.isChecked();
        final boolean viaShell = shellProviderBox != null
                && shellProviderBox.isChecked();
        output.setText("Provider " + op + " on " + uri + "…");
        new Thread(new Runnable() {
            @Override public void run() {
                String text;
                try {
                    text = viaShell
                            ? providerViaCli(op, uri, true)
                            : viaRunAs
                                    ? providerViaCli(op, uri,
                                            false)
                                    : providerDirect(op, uri);
                } catch (Exception e) {
                    text = "Provider " + op + " refused: "
                            + describe(e) + "\n" + uri
                            + "\nNon-exported providers and "
                            + "read/write permissions refuse the "
                            + "direct road; tick shell helper "
                            + "(bridge/helper paired and "
                            + "running) or run-as with the "
                            + "debuggable copy installed, or "
                            + "check the authority/URI.";
                    journal("PROVIDER_" + op.toUpperCase(Locale.US),
                            uri, "refused: " + describe(e));
                }
                final String shown = text;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        output.setText(shown);
                    }
                });
            }
        }, "control-interact-provider").start();
    }

    private String providerDirect(String op, String uriText)
            throws Exception {
        ContentResolver resolver = getContentResolver();
        Uri uri = Uri.parse(uriText);
        switch (op) {
            case "getType": {
                String type = resolver.getType(uri);
                journal("PROVIDER_GETTYPE", uriText,
                        type == null ? "null" : type);
                return "getType " + uriText + "\n= "
                        + (type == null
                                ? "(null — provider returned no type)"
                                : type);
            }
            case "canonicalize": {
                Uri canonical = resolver.canonicalize(uri);
                journal("PROVIDER_CANONICALIZE", uriText,
                        String.valueOf(canonical));
                return "canonicalize " + uriText + "\n= "
                        + (canonical == null
                                ? "(null — not supported)"
                                : canonical.toString());
            }
            case "query": {
                List<String> projection = ComponentInteract
                        .splitList(projectionField.getText()
                                .toString());
                String selection = blankToNull(selectionField
                        .getText().toString());
                String[] args = ComponentInteract.splitLines(
                        selectionArgsField.getText().toString());
                String sort = blankToNull(sortField.getText()
                        .toString());
                Cursor cursor = resolver.query(uri,
                        projection.isEmpty() ? null
                                : projection.toArray(new String[0]),
                        selection,
                        args.length == 0 ? null : args, sort);
                if (cursor == null) {
                    journal("PROVIDER_QUERY", uriText,
                            "null cursor");
                    return "query " + uriText
                            + "\nProvider returned a null cursor.";
                }
                try {
                    String[] columns = cursor.getColumnNames();
                    int total = cursor.getCount();
                    List<String[]> rows = new ArrayList<>();
                    while (cursor.moveToNext()
                            && rows.size() < CURSOR_CAP) {
                        String[] row = new String[columns.length];
                        for (int i = 0; i < columns.length; i++) {
                            row[i] = cellText(cursor, i);
                        }
                        rows.add(row);
                    }
                    journal("PROVIDER_QUERY", uriText,
                            total + " rows");
                    return "query " + uriText + "\n"
                            + ComponentInteract.formatCursor(
                                    columns, rows, total,
                                    CURSOR_CAP);
                } finally {
                    cursor.close();
                }
            }
            case "insert": {
                ContentValues values = readValues(valuesField);
                Uri inserted = resolver.insert(uri, values);
                journal("PROVIDER_INSERT", uriText,
                        String.valueOf(inserted));
                return "insert " + uriText + "\nreturned: "
                        + (inserted == null
                                ? "(null — provider inserted "
                                        + "nothing it will name)"
                                : inserted.toString());
            }
            case "update": {
                ContentValues values = readValues(valuesField);
                int count = resolver.update(uri, values,
                        blankToNull(selectionField.getText()
                                .toString()),
                        argsOrNull());
                journal("PROVIDER_UPDATE", uriText,
                        count + " rows");
                return "update " + uriText + "\n" + count
                        + (count == 1 ? " row" : " rows")
                        + " updated.";
            }
            case "delete": {
                int count = resolver.delete(uri,
                        blankToNull(selectionField.getText()
                                .toString()),
                        argsOrNull());
                journal("PROVIDER_DELETE", uriText,
                        count + " rows");
                return "delete " + uriText + "\n" + count
                        + (count == 1 ? " row" : " rows")
                        + " deleted.";
            }
            case "call": {
                ComponentInteract.ParseResult extras =
                        ComponentInteract.parseTyped(callExtrasField
                                .getText().toString());
                if (!extras.ok()) {
                    return "call extras: " + extras.error;
                }
                Bundle bundle = new Bundle();
                for (Map.Entry<String, ComponentInteract.Typed> e
                        : extras.values.entrySet()) {
                    putBundle(bundle, e.getKey(), e.getValue());
                }
                Bundle result = resolver.call(uri,
                        methodField.getText().toString().trim(),
                        blankToNull(argField.getText().toString()),
                        bundle);
                Map<String, String> flat = flattenBundle(result);
                journal("PROVIDER_CALL", uriText,
                        methodField.getText().toString().trim());
                return ComponentInteract.formatResult(
                        "call " + uriText + " method="
                                + methodField.getText().toString()
                                        .trim(),
                        0, null, flat)
                        + "\n(resultCode/resultData lines are "
                        + "broadcast-shaped; call() returns the "
                        + "extras bundle above.)";
            }
            case "open": {
                return openDirect(resolver, uri, uriText);
            }
            default:
                return "Unknown operation " + op;
        }
    }

    private String openDirect(ContentResolver resolver, Uri uri,
                              String uriText) throws Exception {
        String type = null;
        try {
            type = resolver.getType(uri);
        } catch (Exception ignored) {
            // Reported via the open attempt below.
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        boolean truncated = false;
        InputStream in = resolver.openInputStream(uri);
        if (in == null) {
            ParcelFileDescriptor fd =
                    resolver.openFileDescriptor(uri, "r");
            if (fd == null) {
                journal("PROVIDER_OPEN", uriText, "null stream");
                return "open " + uriText
                        + "\nProvider returned no stream.";
            }
            in = new ParcelFileDescriptor.AutoCloseInputStream(fd);
        }
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                if (bytes.size() + n > STREAM_CAP) {
                    bytes.write(buf, 0, STREAM_CAP - bytes.size());
                    truncated = true;
                    break;
                }
                bytes.write(buf, 0, n);
            }
        } finally {
            in.close();
        }
        journal("PROVIDER_OPEN", uriText,
                bytes.size() + " bytes previewed");
        return "open " + uriText
                + (type == null ? "" : "\ntype=" + type) + "\n"
                + ComponentInteract.previewBytes(
                        bytes.toByteArray(), bytes.size(),
                        truncated);
    }

    /** content CLI road: run-as as the debuggable copy, or
     *  shell helper as uid 2000 (external-providers
     *  equivalent; reaches non-exported providers in
     *  practice, exact refusal shown when it cannot). */
    private String providerViaCli(String op, String uri,
            boolean shellRoad) throws Exception {
        String road = shellRoad ? "shell helper" : "run-as";
        if ("getType".equals(op) || "canonicalize".equals(op)
                || "open".equals(op)) {
            return "The content CLI has no " + op
                    + " road; use the direct road for " + op
                    + " (exported providers), or query via "
                    + road + " to prove reachability.";
        }
        ComponentInteract.ParseResult values =
                ComponentInteract.parseTyped(
                        valuesField.getText().toString());
        if (!values.ok()) return "Values: " + values.error;
        ComponentInteract.ParseResult extras =
                ComponentInteract.parseTyped(
                        callExtrasField.getText().toString());
        if (!extras.ok()) return "call extras: " + extras.error;
        List<String> notes = new ArrayList<>();
        String command = ComponentInteract.contentCommand(op, uri,
                projectionField.getText().toString(),
                selectionField.getText().toString(),
                ComponentInteract.splitLines(
                        selectionArgsField.getText().toString()),
                sortField.getText().toString(),
                values.values,
                methodField.getText().toString(),
                argField.getText().toString(),
                extras.values, notes);
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        PrivilegedHelperClient.Result result = shellRoad
                ? PrivilegedHelperClient.shellContent(command)
                : PrivilegedHelperClient.runAsExec(pkg, command);
        journal("PROVIDER_" + op.toUpperCase(Locale.US)
                        + (shellRoad ? "_SHELL" : "_RUNAS"), uri,
                result.ok ? "ok" : "refused");
        StringBuilder sb = new StringBuilder();
        sb.append(result.ok
                ? road + " provider " + op + " completed: "
                : road + " provider " + op + " refused: ");
        sb.append(uri).append('\n');
        sb.append("$ ").append(command).append('\n');
        sb.append(result.message);
        for (String note : notes) {
            sb.append("\nnote: ").append(note);
        }
        if (!result.ok) {
            sb.append(shellRoad
                    ? "\nShell road needs the bridge/helper "
                            + "paired and running, restarted "
                            + "after updating Control (old "
                            + "helper has no shell-content "
                            + "op). Provider guard permissions "
                            + "can still refuse shell."
                    : "\nrun-as only works on a debuggable "
                            + "installed copy.");
        }
        return sb.toString();
    }

    private ContentValues readValues(EditText field)
            throws Exception {
        ComponentInteract.ParseResult parsed =
                ComponentInteract.parseTyped(
                        field.getText().toString());
        if (!parsed.ok()) {
            throw new IllegalArgumentException(parsed.error);
        }
        ContentValues values = new ContentValues();
        for (Map.Entry<String, ComponentInteract.Typed> e
                : parsed.values.entrySet()) {
            ComponentInteract.Typed t = e.getValue();
            switch (t.type) {
                case "int":
                    values.put(e.getKey(), (Integer) t.value);
                    break;
                case "long":
                    values.put(e.getKey(), (Long) t.value);
                    break;
                case "float":
                    values.put(e.getKey(), (Float) t.value);
                    break;
                case "double":
                    values.put(e.getKey(), (Double) t.value);
                    break;
                case "boolean":
                    values.put(e.getKey(), (Boolean) t.value);
                    break;
                case "null":
                    values.putNull(e.getKey());
                    break;
                default:
                    values.put(e.getKey(), (String) t.value);
            }
        }
        return values;
    }

    private void putBundle(Bundle bundle, String key,
            ComponentInteract.Typed t) {
        switch (t.type) {
            case "int": bundle.putInt(key, (Integer) t.value); break;
            case "long": bundle.putLong(key, (Long) t.value); break;
            case "float":
                bundle.putFloat(key, (Float) t.value);
                break;
            case "double":
                bundle.putDouble(key, (Double) t.value);
                break;
            case "boolean":
                bundle.putBoolean(key, (Boolean) t.value);
                break;
            case "null": bundle.putString(key, null); break;
            default: bundle.putString(key, (String) t.value);
        }
    }

    private Map<String, String> flattenBundle(Bundle bundle) {
        Map<String, String> out = new LinkedHashMap<>();
        if (bundle == null) return out;
        for (String key : bundle.keySet()) {
            Object value;
            try {
                value = bundle.get(key);
            } catch (Exception e) {
                value = "<unreadable: " + e.getMessage() + ">";
            }
            out.put(key, value == null ? "null"
                    : ComponentInteract.capCell(
                            value.getClass().getSimpleName() + " "
                                    + String.valueOf(value),
                            CELL_CAP));
        }
        return out;
    }

    private String cellText(Cursor cursor, int column) {
        try {
            if (cursor.isNull(column)) return "NULL";
            switch (cursor.getType(column)) {
                case Cursor.FIELD_TYPE_BLOB: {
                    byte[] blob = cursor.getBlob(column);
                    return "<blob " + (blob == null
                            ? 0 : blob.length) + " bytes>";
                }
                case Cursor.FIELD_TYPE_INTEGER:
                    return String.valueOf(cursor.getLong(column));
                case Cursor.FIELD_TYPE_FLOAT:
                    return String.valueOf(cursor.getDouble(column));
                default:
                    return ComponentInteract.capCell(
                            cursor.getString(column), CELL_CAP);
            }
        } catch (Exception e) {
            return "<unreadable: " + e.getMessage() + ">";
        }
    }

    private String[] argsOrNull() {
        String[] args = ComponentInteract.splitLines(
                selectionArgsField.getText().toString());
        return args.length == 0 ? null : args;
    }

    private static String blankToNull(String value) {
        return ComponentInteract.notBlank(value)
                ? value.trim() : null;
    }

    // ---- journal + persistence ----

    private void journal(String op, String target,
                         String outcome) {
        try {
            File dir = new File(getFilesDir(),
                    "component-interact");
            if (!dir.isDirectory()) dir.mkdirs();
            File file = new File(dir, "journal.log");
            String stamp = new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss", Locale.US)
                    .format(new Date());
            String line = stamp + " " + op + " pkg=" + pkg
                    + " target=" + target + " outcome=" + outcome
                    + "\n";
            FileOutputStream out = new FileOutputStream(file, true);
            out.write(line.getBytes(StandardCharsets.UTF_8));
            out.close();
        } catch (Exception ignored) {
            // Journaling must never block the operation itself.
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("component-interact",
                MODE_PRIVATE);
    }

    private void saveInputs() {
        if (pkg == null) return;
        prefs().edit()
                .putString(pkg + ".action",
                        actionField.getText().toString())
                .putString(pkg + ".data",
                        dataField.getText().toString())
                .putString(pkg + ".mime",
                        mimeField.getText().toString())
                .putString(pkg + ".categories",
                        categoriesField.getText().toString())
                .putString(pkg + ".extras",
                        extrasField.getText().toString())
                .putString(pkg + ".uri",
                        uriField.getText().toString())
                .putString(pkg + ".path",
                        pathField.getText().toString())
                .putString(pkg + ".projection",
                        projectionField.getText().toString())
                .putString(pkg + ".selection",
                        selectionField.getText().toString())
                .putString(pkg + ".args",
                        selectionArgsField.getText().toString())
                .putString(pkg + ".sort",
                        sortField.getText().toString())
                .putString(pkg + ".values",
                        valuesField.getText().toString())
                .putString(pkg + ".method",
                        methodField.getText().toString())
                .putString(pkg + ".arg",
                        argField.getText().toString())
                .putString(pkg + ".callExtras",
                        callExtrasField.getText().toString())
                .apply();
    }

    private void restoreInputs() {
        if (pkg == null) return;
        SharedPreferences p = prefs();
        actionField.setText(p.getString(pkg + ".action", ""));
        dataField.setText(p.getString(pkg + ".data", ""));
        mimeField.setText(p.getString(pkg + ".mime", ""));
        categoriesField.setText(
                p.getString(pkg + ".categories", ""));
        extrasField.setText(p.getString(pkg + ".extras", ""));
        uriField.setText(p.getString(pkg + ".uri", ""));
        pathField.setText(p.getString(pkg + ".path", ""));
        projectionField.setText(
                p.getString(pkg + ".projection", ""));
        selectionField.setText(p.getString(pkg + ".selection", ""));
        selectionArgsField.setText(p.getString(pkg + ".args", ""));
        sortField.setText(p.getString(pkg + ".sort", ""));
        valuesField.setText(p.getString(pkg + ".values", ""));
        methodField.setText(p.getString(pkg + ".method", ""));
        argField.setText(p.getString(pkg + ".arg", ""));
        callExtrasField.setText(
                p.getString(pkg + ".callExtras", ""));
    }

    // ---- small view helpers (3.148 extras style) ----

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        return layout;
    }

    private TextView text(String value, int sizeSp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(Color.rgb(232, 240, 234));
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private EditText field(LinearLayout parent, String hint) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setTextColor(Color.rgb(232, 240, 234));
        edit.setHintTextColor(Color.rgb(147, 163, 153));
        edit.setSingleLine(true);
        parent.addView(edit);
        return edit;
    }

    private EditText multiField(LinearLayout parent, String hint) {
        EditText edit = field(parent, hint);
        edit.setSingleLine(false);
        edit.setMinLines(2);
        edit.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        return edit;
    }

    private CheckBox check(LinearLayout parent, String labelText,
                           boolean checked) {
        CheckBox box = new CheckBox(this);
        box.setText(labelText);
        box.setTextColor(Color.rgb(232, 240, 234));
        box.setChecked(checked);
        parent.addView(box);
        return box;
    }

    private Button button(String labelText,
                          View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(labelText);
        button.setOnClickListener(listener);
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics()
                .density);
    }

    private static String shortName(String className) {
        if (className == null) return "(unnamed)";
        int dot = className.lastIndexOf('.');
        return dot >= 0 ? className.substring(dot + 1) : className;
    }

    private static String join(List<String> parts, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    private static String describe(Exception e) {
        String message = e.getMessage();
        return e.getClass().getSimpleName()
                + (message == null || message.isEmpty()
                        ? "" : ": " + message);
    }
}
