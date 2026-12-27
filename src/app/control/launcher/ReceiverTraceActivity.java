/* M1 provenance: exact-patch-java. Verbatim from patches/src/ReceiverTraceActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Trace receivers (new in 3.159): automatically query all of
 * the target app's broadcast receivers and statically trace
 * what each one can call — external/framework functions,
 * app actions (intent action strings), component starts,
 * broadcasts, services, provider ops, network/file/exec,
 * reflection/native sinks — with example call paths from
 * onReceive. See ReceiverTrace for the analysis and its
 * honest ceilings (static only, approximate dispatch,
 * reflection/native/dynamic opaque, base APK dexes only).
 */
public class ReceiverTraceActivity extends Activity {

    public static final String EXTRA_PKG = "control.resedit_pkg";
    public static final String EXTRA_LABEL =
            "control.resedit_label";

    private String pkg;
    private String label;
    private TextView status;
    private TextView output;
    private String reportText = "";
    private boolean destroyed;
    private boolean running;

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
        root.addView(text("Trace receivers · " + label,
                20, true));
        status = text("Automatically queries every broadcast "
                + "receiver (manifest filters + receiver "
                + "classes in the dex) and traces the call "
                + "graph from onReceive: external functions "
                + "reached, app actions triggered, component "
                + "starts, broadcasts, services, provider "
                + "ops, network/file/exec, reflection/native "
                + "sinks, with example paths. Static only — "
                + "reachable is not proof it runs; virtual "
                + "dispatch is approximate; reflection, "
                + "native and dynamic code are opaque; base "
                + "APK dexes only (splits not read).",
                13, false);
        root.addView(status);

        LinearLayout row = row();
        row.addView(button("Trace all receivers",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        runTrace();
                    }
                }));
        row.addView(button("Copy report",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        copyReport();
                    }
                }));
        row.addView(button("Share report",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        shareReport();
                    }
                }));
        root.addView(row);

        ScrollView scroll = new ScrollView(this);
        output = text("", 12, false);
        output.setTypeface(Typeface.MONOSPACE);
        output.setTextIsSelectable(true);
        scroll.addView(output);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        runTrace();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        super.onDestroy();
    }

    private void runTrace() {
        if (running) return;
        if (pkg == null || pkg.isEmpty()) {
            output.setText("No app was given to trace.");
            return;
        }
        running = true;
        status.setText("Tracing receivers in " + pkg + "…");
        new Thread(new Runnable() {
            @Override public void run() {
                String result;
                String outcome;
                try {
                    result = trace();
                    outcome = "ok";
                } catch (Throwable t) {
                    result = "Trace failed: " + t;
                    outcome = String.valueOf(t);
                }
                final String text = result;
                journal("TRACE_RECEIVERS", pkg, outcome);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        running = false;
                        if (destroyed) return;
                        reportText = text;
                        output.setText(text);
                        status.setText("Done. Copy or share "
                                + "the report below.");
                    }
                });
            }
        }, "control-receiver-trace").start();
    }

    private String trace() throws Exception {
        ApplicationInfo app = getPackageManager()
                .getApplicationInfo(pkg, 0);
        if (app.sourceDir == null) {
            throw new Exception("no base APK path");
        }
        // Manifest receivers + filters.
        Map<String, ReceiverTrace.ReceiverInfo> receivers =
                new LinkedHashMap<>();
        PackageInfo info = getPackageManager().getPackageInfo(
                pkg, PackageManager.GET_RECEIVERS
                        | PackageManager
                                .MATCH_DISABLED_COMPONENTS);
        if (info.receivers != null) {
            for (ActivityInfo receiver : info.receivers) {
                ReceiverTrace.ReceiverInfo entry =
                        new ReceiverTrace.ReceiverInfo(
                                receiver.name);
                entry.exported = receiver.exported;
                entry.enabled = receiver.enabled;
                entry.permission = receiver.permission;
                receivers.put(receiver.name, entry);
            }
        }
        List<DexFile> dexes = new ArrayList<>();
        ZipFile zip = new ZipFile(app.sourceDir);
        try {
            readManifestFilters(zip, receivers);
            List<String> dexNames = new ArrayList<>();
            Enumeration<? extends ZipEntry> entries =
                    zip.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (name.matches("classes\\d*\\.dex")) {
                    dexNames.add(name);
                }
            }
            Collections.sort(dexNames);
            for (String dexName : dexNames) {
                dexes.add(DexFile.parse(readEntry(zip,
                        dexName)));
            }
        } finally {
            zip.close();
        }
        if (dexes.isEmpty()) {
            throw new Exception("no classes*.dex in base APK");
        }
        ReceiverTrace.Graph graph =
                ReceiverTrace.graphFromDexes(dexes);
        // Receiver classes defined in dex but not manifest:
        // dynamically registered, or dead.
        for (String className : receiverClasses(graph)) {
            if (!receivers.containsKey(className)) {
                ReceiverTrace.ReceiverInfo entry =
                        new ReceiverTrace.ReceiverInfo(
                                className);
                entry.manifestDeclared = false;
                entry.exported = false;
                receivers.put(className, entry);
            }
        }
        ReceiverTrace.Report report = ReceiverTrace.analyze(
                graph, pkg,
                new ArrayList<>(receivers.values()));
        String text = ReceiverTrace.format(report);
        if (app.splitSourceDirs != null
                && app.splitSourceDirs.length > 0) {
            text += "\nNote: " + app.splitSourceDirs.length
                    + " split APK(s) not read (base only).\n";
        }
        return text;
    }

    /** Defined classes whose superclass chain reaches
     *  android.content.BroadcastReceiver. */
    private List<String> receiverClasses(
            ReceiverTrace.Graph graph) {
        List<String> out = new ArrayList<>();
        for (String name : graph.classes.keySet()) {
            String cursor = name;
            Set<String> seen = new HashSet<>();
            while (cursor != null && seen.add(cursor)) {
                ReceiverTrace.ClassNode node =
                        graph.classes.get(cursor);
                if (node == null) break;
                if ("android.content.BroadcastReceiver"
                        .equals(node.superclass)) {
                    out.add(name);
                    break;
                }
                cursor = node.superclass;
            }
        }
        Collections.sort(out);
        return out;
    }

    private void readManifestFilters(
            ZipFile zip,
            Map<String, ReceiverTrace.ReceiverInfo> receivers) {
        try {
            ZipEntry entry = zip.getEntry("AndroidManifest.xml");
            if (entry == null) return;
            BinXml manifest = BinXml.parse(
                    readEntry(zip, "AndroidManifest.xml"));
            if (manifest == null || manifest.root() == null) {
                return;
            }
            for (BinXml.Element receiver
                    : manifest.findAll("receiver")) {
                String name = ComponentInteract.resolveClass(
                        pkg, receiver.androidAttrString("name"));
                if (name == null) continue;
                ReceiverTrace.ReceiverInfo info =
                        receivers.get(name);
                if (info == null) {
                    info = new ReceiverTrace.ReceiverInfo(name);
                    receivers.put(name, info);
                }
                for (BinXml.Element filter : receiver
                        .childElements("intent-filter")) {
                    for (BinXml.Element action : filter
                            .childElements("action")) {
                        String a = action
                                .androidAttrString("name");
                        if (a != null
                                && !info.actions.contains(a)) {
                            info.actions.add(a);
                        }
                    }
                    for (BinXml.Element category : filter
                            .childElements("category")) {
                        String c = category
                                .androidAttrString("name");
                        if (c != null && !info.categories
                                .contains(c)) {
                            info.categories.add(c);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // PackageManager list still works without filters.
        }
    }

    private byte[] readEntry(ZipFile zip, String name)
            throws Exception {
        InputStream in = zip.getInputStream(zip.getEntry(name));
        ByteArrayOutputStream bytes =
                new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) {
            bytes.write(buf, 0, n);
        }
        in.close();
        return bytes.toByteArray();
    }

    private void copyReport() {
        if (reportText.isEmpty()) {
            toast("No report yet");
            return;
        }
        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(
                    "receiver trace", reportText));
            toast("Report copied");
        }
    }

    private void shareReport() {
        if (reportText.isEmpty()) {
            toast("No report yet");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT,
                "Receiver trace · " + pkg);
        send.putExtra(Intent.EXTRA_TEXT, reportText);
        startActivity(Intent.createChooser(send,
                "Share receiver trace"));
    }

    private void journal(String op, String target,
                         String outcome) {
        try {
            File dir = new File(getFilesDir(),
                    "receiver-trace");
            if (!dir.isDirectory()) dir.mkdirs();
            File file = new File(dir, "journal.log");
            String stamp = new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss", Locale.US)
                    .format(new Date());
            String line = stamp + " " + op + " pkg=" + pkg
                    + " target=" + target + " outcome="
                    + outcome + "\n";
            FileOutputStream out =
                    new FileOutputStream(file, true);
            out.write(line.getBytes(StandardCharsets.UTF_8));
            out.close();
        } catch (Exception ignored) {
            // Journaling must never block the trace.
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT)
                .show();
    }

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

    private TextView text(String value, int sizeSp,
                          boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(Color.rgb(232, 240, 234));
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private Button button(String labelText,
                          View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(labelText);
        button.setOnClickListener(listener);
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }
}
