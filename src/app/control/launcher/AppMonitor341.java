package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Environment;
import java.io.File;
import java.io.FileWriter;
import java.util.HashMap;
import java.util.Map;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.341 Beta decompiler App Monitor (Tim: user-friendly
 * modify app, overlay mode, track processes, find functions,
 * text box/button, app monitor).
 *
 * Guided monitor for the debuggable copy: live process /
 * activity, view hierarchy snapshot (accessibility road),
 * tap an element to inspect id/text/class/bounds/clickable/
 * editable + listener/method candidates (find-functions
 * road), text fields + buttons filter, logs/network/files/
 * DB/API shortcuts into the existing decompiler surfaces,
 * edit/repack actions. Overlay mode floats a compact panel
 * over the app (accessibility overlay, or draw-over-apps
 * permission road stated plainly). Helper + injected-helper
 * roads named where used. No signature bypass.
 */
public final class AppMonitor341 {

    public static final String MARKER =
            "beta-app-monitor-overlay-3.344";

    private AppMonitor341() {
    }

    public static Intent intent(Context ctx, String pkg,
                                String label) {
        Intent i = new Intent(ctx, Activity341.class);
        i.putExtra("control.resedit_pkg", pkg);
        i.putExtra("control.resedit_label", label);
        return i;
    }

    /** One hierarchy element snapshot. */
    public static final class Element {
        public String id;
        public String text;
        public String desc;
        public String cls;
        public Rect bounds = new Rect();
        public boolean clickable;
        public boolean editable;
        public boolean enabled;
        public int depth;

        public String line() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < depth; i++) sb.append("  ");
            sb.append(cls == null ? "?" : cls);
            if (id != null) sb.append("  id=").append(id);
            if (text != null && !text.isEmpty()) {
                sb.append("  \"").append(text).append('"');
            }
            if (desc != null && !desc.isEmpty()) {
                sb.append("  desc=\"").append(desc)
                        .append('"');
            }
            sb.append("  ").append(bounds.toShortString());
            if (clickable) sb.append("  [button/clickable]");
            if (editable) sb.append("  [text field]");
            if (!enabled) sb.append("  [disabled]");
            return sb.toString();
        }

        public String inspect(String pkg) {
            return "Element\nclass: " + cls
                    + "\nid: " + id
                    + "\ntext: " + text
                    + "\ncontentDescription: " + desc
                    + "\nbounds: " + bounds.toShortString()
                    + "\nclickable/button: " + clickable
                    + "\neditable/text field: " + editable
                    + "\nenabled: " + enabled
                    + "\n\nListener/method candidates: use "
                    + "Find functions (methods inventory) "
                    + "searching the id/text above, or "
                    + "Inject helper → Methods on the "
                    + "activity class. Accessibility cannot "
                    + "see private listeners directly — "
                    + "candidates are named, not faked."
                    + "\nPackage: " + pkg;
        }
    }

    public static List<Element> snapshot(
            AccessibilityNodeInfo root) {
        List<Element> out = new ArrayList<>();
        walk(root, 0, out);
        // 3.346 CME audit: callers iterate an immutable snapshot.
        return java.util.Collections.unmodifiableList(
                new ArrayList<>(out));
    }

    private static void walk(AccessibilityNodeInfo node,
                             int depth, List<Element> out) {
        if (node == null || out.size() > 600) return;
        Element e = new Element();
        e.id = node.getViewIdResourceName();
        e.text = node.getText() == null ? null
                : node.getText().toString();
        e.desc = node.getContentDescription() == null ? null
                : node.getContentDescription().toString();
        e.cls = node.getClassName() == null ? null
                : node.getClassName().toString();
        node.getBoundsInScreen(e.bounds);
        e.clickable = node.isClickable();
        e.editable = node.isEditable();
        e.enabled = node.isEnabled();
        e.depth = depth;
        out.add(e);
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            walk(child, depth + 1, out);
            if (child != null) child.recycle();
        }
    }

    public static final class Activity341 extends Activity {

        private String pkg;
        private String label;
        private LinearLayout box;
        private String filter = "";
        private static View overlayView;
        private static View overlayButton;
        private static String overlayTarget;
        private static String overlayBase;
        private static String overlayLabel;
        private String basePkg;

        @Override
        protected void onCreate(Bundle saved) {
            super.onCreate(saved);
            pkg = getIntent().getStringExtra(
                    "control.resedit_pkg");
            label = getIntent().getStringExtra(
                    "control.resedit_label");
            if (label == null) label = pkg;
            basePkg = pkg;
            pkg = resolveTarget(pkg);
            render();
        }

        private String resolveTarget(String base) {
            if (base == null) return base;
            if (base.equals(getPackageName())) return base;
            InstalledAppTruth clone =
                    InstalledAppTruth.of(this, base + ".clone");
            if (clone.installed && clone.debuggable) {
                return base + ".clone";
            }
            return base;
        }

        private void render() {
            ScrollView scroll = new ScrollView(this);
            box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (16 * getResources()
                    .getDisplayMetrics().density);
            box.setPadding(pad, pad, pad, pad);
            scroll.addView(box);
            TextView title = Ui.body(this,
                    "App Monitor · " + label);
            title.setTextSize(20);
            box.addView(title);
            InstalledAppTruth truth =
                    InstalledAppTruth.of(this, pkg);
            RecentsKeyService svc =
                    RecentsKeyService.instance();
            box.addView(Ui.body(this, "Target debuggable app: "
                    + pkg + (pkg.equals(basePkg) ? ""
                    : " (clone of " + basePkg + ")")
                    + "\nControl/debugger excluded from "
                    + "monitoring.\n" + truth.line(pkg)
                    + "\nAccessibility road: "
                    + (svc == null
                    ? "service OFF — enable Control "
                    + "accessibility for live hierarchy/"
                    + "overlay; helper + inject roads "
                    + "still work below"
                    : "service ON — live hierarchy "
                    + "snapshot + overlay available")
                    + "\nDraw-over-apps permission: "
                    + (Settings.canDrawOverlays(this)
                    ? "granted" : "not granted (overlay "
                    + "uses accessibility window instead)")),
                    Ui.wrap(0, 8, 0, 8, this));

            // Guided modify actions.
            LinearLayout row1 = Ui.row(this);
            row1.addView(small("Find functions", v ->
                    openInventory(0)));
            row1.addView(small("Script debugger 10 steps",
                    v -> openInventory(6)));
            row1.addView(small("Databases", v ->
                    openInventory(3)));
            box.addView(row1, Ui.wrap(0, 8, 0, 0, this));
            LinearLayout row2 = Ui.row(this);
            row2.addView(small("API calls", v ->
                    openInventory(4)));
            row2.addView(small("Listeners", v ->
                    openInventory(5)));
            row2.addView(small("Ads", v -> openInventory(7)));
            box.addView(row2, Ui.wrap(0, 6, 0, 0, this));
            LinearLayout row3 = Ui.row(this);
            row3.addView(small("Processes / logs / network",
                    v -> {
                        startActivity(ResourceEditorActivity
                                .debugIntent(this, pkg, label));
                    }));
            row3.addView(small("Edit / repack", v -> {
                startActivity(Debugger341.intent(
                        this, pkg, label));
            }));
            row3.addView(small("Inject helper commands",
                    v -> {
                        startActivity(Debugger341.intent(
                                this, pkg, label));
                    }));
            box.addView(row3, Ui.wrap(0, 6, 0, 0, this));

            Button overlay = Ui.button(this,
                    overlayButton == null
                            ? "Floating overlay button in app"
                            : "Stop floating overlay", true);
            overlay.setOnClickListener(v -> toggleOverlay());
            box.addView(overlay, Ui.wrap(0, 12, 0, 0, this));
            Button refresh = Ui.button(this,
                    "Refresh live hierarchy", false);
            refresh.setOnClickListener(v -> render());
            box.addView(refresh, Ui.wrap(0, 8, 0, 0, this));

            EditText filterBox = new EditText(this);
            filterBox.setHint(
                    "filter: text box / button / id / text");
            filterBox.setText(filter);
            box.addView(filterBox, Ui.wrap(0, 12, 0, 0, this));
            Button apply = Ui.smallButton(this,
                    "Apply filter");
            apply.setOnClickListener(v -> {
                filter = filterBox.getText().toString()
                        .trim().toLowerCase();
                render();
            });
            box.addView(apply, Ui.wrap(0, 6, 0, 0, this));

            List<Element> elements = liveElements();
            TextView head = Ui.body(this,
                    "View hierarchy · " + elements.size()
                            + " elements (tap to inspect)");
            head.setTextSize(16);
            box.addView(head, Ui.wrap(0, 14, 0, 0, this));
            if (elements.isEmpty()) {
                box.addView(Ui.body(this,
                        "No live hierarchy yet. Open the app, "
                                + "then Refresh. Needs Control "
                                + "accessibility ON; the app "
                                + "must be foreground."),
                        Ui.wrap(0, 6, 0, 0, this));
            }
            for (Element e : elements) {
                String line = e.line();
                if (!filter.isEmpty()
                        && !line.toLowerCase()
                        .contains(filter)
                        && !(filter.contains("text box")
                        && e.editable)
                        && !(filter.contains("button")
                        && e.clickable)) {
                    continue;
                }
                TextView row = Ui.body(this, line);
                row.setOnClickListener(v ->
                        Ui.dialogBuilder(this)
                                .setTitle("Inspect element")
                                .setMessage(e.inspect(pkg))
                                .setPositiveButton(
                                        "Find functions",
                                        (d, w) ->
                                                openInventory(0))
                                .setNegativeButton("Close",
                                        null)
                                .show());
                box.addView(row, Ui.wrap(0, 4, 0, 0, this));
            }
            // Event + DB log (local only).
            TextView logHead = Ui.body(this,
                    "Event log · clicks / text / activity / DB");
            logHead.setTextSize(16);
            box.addView(logHead, Ui.wrap(0, 16, 0, 0, this));
            LinearLayout logRow = Ui.row(this);
            logRow.addView(small("DB snapshot + diff", v ->
                    new Thread(this::dbDiff,
                            "control-monitor-db").start()));
            logRow.addView(small("Export log", v ->
                    exportLog()));
            logRow.addView(small("Clear log", v -> {
                MonitorLog341.clear(this, pkg);
                render();
            }));
            box.addView(logRow, Ui.wrap(0, 6, 0, 0, this));
            String log = MonitorLog341.log(this, pkg);
            if (!filter.isEmpty()) {
                StringBuilder kept = new StringBuilder();
                for (String line : log.split("\n")) {
                    if (line.toLowerCase().contains(filter)) {
                        kept.append(line).append("\n");
                    }
                }
                log = kept.toString();
            }
            box.addView(Ui.body(this, log.isEmpty()
                    ? "No events yet. Use the app (clicks/text "
                    + "log here), then DB snapshot + diff "
                    + "reports inserted/modified/deleted rows."
                    : log), Ui.wrap(0, 6, 0, 0, this));

            // Network packets / flows.
            TextView netHead = Ui.body(this,
                    "Network traffic · packets / flows");
            netHead.setTextSize(16);
            box.addView(netHead, Ui.wrap(0, 16, 0, 0, this));
            box.addView(Ui.body(this,
                    "Easy view: start the proxy, point Wi-Fi "
                    + "proxy at 127.0.0.1:8899. HTTP "
                    + "request/response headers+body shown; "
                    + "HTTPS host/SNI + sizes, body only "
                    + "with monitoring CA on the debuggable "
                    + "copy. TLS pinning/encryption refuses "
                    + "— honest ceiling, no bypass. "
                    + "Flows below also list live sockets "
                    + "(helper /proc/net) for this uid."),
                    Ui.wrap(0, 6, 0, 0, this));
            LinearLayout netRow = Ui.row(this);
            netRow.addView(small("Open packet proxy", v -> {
                Intent i = new Intent(this,
                        NetworkMonitorActivity.class);
                i.putExtra("control.resedit_pkg", pkg);
                i.putExtra("control.resedit_label", label);
                startActivity(i);
            }));
            netRow.addView(small("Live flows", v ->
                    new Thread(this::liveFlows,
                            "control-monitor-net").start()));
            netRow.addView(small("Export HAR", v ->
                    exportHar()));
            box.addView(netRow, Ui.wrap(0, 6, 0, 0, this));
            String flows = getSharedPreferences(
                    "monitor341_" + pkg, MODE_PRIVATE)
                    .getString("flows", "");
            if (!flows.isEmpty()) {
                box.addView(Ui.body(this, flows),
                        Ui.wrap(0, 6, 0, 0, this));
            }
            setContentView(scroll);
        }

        private void exportLog() {
            try {
                File dir = new File(Environment
                        .getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS),
                        "Control Repack");
                dir.mkdirs();
                File out = new File(dir,
                        pkg + "-monitor-log.txt");
                try (FileWriter w = new FileWriter(out)) {
                    w.write(MonitorLog341.log(this, pkg));
                }
                toast("Log exported: " + out.getAbsolutePath());
            } catch (Throwable t) {
                toast("Export failed: " + t);
            }
        }

        private void liveFlows() {
            String text;
            try {
                PrivilegedHelperClient.Result r =
                        PrivilegedHelperClient.procNet();
                int uid = InstalledAppTruth.of(this, pkg).uid;
                StringBuilder sb = new StringBuilder(
                        "Live flows (uid " + uid + ")\n");
                if (r == null || r.message == null) {
                    sb.append("helper: no answer");
                } else {
                    int shown = 0;
                    for (String line
                            : r.message.split("\n")) {
                        if (line.contains(" " + uid + " ")
                                || shown < 40) {
                            sb.append(line).append("\n");
                            shown++;
                        }
                        if (shown > 120) break;
                    }
                    sb.append("time/app/host/IP/port/"
                            + "protocol/size/direction per "
                            + "socket row above; proxy list "
                            + "adds HTTP/DNS/TLS SNI detail.");
                }
                text = sb.toString();
            } catch (Throwable t) {
                text = "Live flows failed: " + t;
            }
            getSharedPreferences("monitor341_" + pkg,
                    MODE_PRIVATE).edit()
                    .putString("flows", text).apply();
            MonitorLog341.add(this, pkg, "network",
                    "live flows snapshot");
            runOnUiThread(this::render);
        }

        private void exportHar() {
            try {
                File dir = new File(Environment
                        .getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS),
                        "Control Repack");
                dir.mkdirs();
                File out = new File(dir, pkg + "-traffic.har");
                String flows = getSharedPreferences(
                        "monitor341_" + pkg, MODE_PRIVATE)
                        .getString("flows", "");
                try (FileWriter w = new FileWriter(out)) {
                    w.write("{\"log\":{\"version\":\"1.2\","
                            + "\"creator\":{\"name\":"
                            + "\"Control App Monitor\"},"
                            + "\"comment\":\"flows snapshot; "
                            + "full HTTP exchanges export from "
                            + "packet proxy\",\"entries\":[]},"
                            + "\"flows\":\""
                            + flows.replace("\\", "\\\\")
                            .replace("\"", "\\\"")
                            .replace("\n", "\\n")
                            + "\"}");
                }
                File pcap = new File(dir,
                        pkg + "-traffic.pcap.txt");
                try (FileWriter w = new FileWriter(pcap)) {
                    w.write("PCAP road: raw packets need "
                            + "VPN/root capture; Control "
                            + "exports flow/HAR + proxy "
                            + "exchanges instead.\n" + flows);
                }
                toast("HAR + flow export: "
                        + out.getAbsolutePath());
            } catch (Throwable t) {
                toast("HAR export failed: " + t);
            }
        }

        /** DB insert/update/delete diff (debuggable/helper). */
        private void dbDiff() {
            try {
                PrivilegedHelperClient.Result list =
                        PrivilegedHelperClient.runAsList(
                                pkg, "databases");
                if (list == null || !list.ok) {
                    MonitorLog341.add(this, pkg, "db",
                            "snapshot failed: "
                            + (list == null ? "helper no answer"
                            : list.message)
                            + " (needs debuggable copy)");
                    runOnUiThread(this::render);
                    return;
                }
                Map<String, String> now = new HashMap<>();
                for (String name
                        : list.message.split("\\s+")) {
                    name = name.trim();
                    if (name.isEmpty()
                            || name.endsWith("-journal")
                            || name.endsWith("-wal")
                            || name.endsWith("-shm")) {
                        continue;
                    }
                    PrivilegedHelperClient.Result copy =
                            PrivilegedHelperClient.dbCopy(
                                    pkg, "runas", name);
                    if (copy == null || !copy.ok) continue;
                    File dbFile = new File(copy.message.trim());
                    if (!dbFile.isFile()) continue;
                    snapshotDb(name, dbFile, now);
                }
                android.content.SharedPreferences prefs =
                        getSharedPreferences(
                                "monitor341_" + pkg,
                                MODE_PRIVATE);
                Map<String, String> before = new HashMap<>();
                String saved = prefs.getString("dbsnap", "");
                for (String line : saved.split("\n")) {
                    int eq = line.indexOf('=');
                    if (eq > 0) {
                        before.put(line.substring(0, eq),
                                line.substring(eq + 1));
                    }
                }
                int ins = 0, upd = 0, del = 0;
                for (Map.Entry<String, String> e
                        : now.entrySet()) {
                    String old = before.get(e.getKey());
                    if (old == null) {
                        ins++;
                        MonitorLog341.add(this, pkg,
                                "db insert",
                                e.getKey() + " → "
                                        + e.getValue());
                    } else if (!old.equals(e.getValue())) {
                        upd++;
                        MonitorLog341.add(this, pkg,
                                "db update",
                                e.getKey() + "\n  before: "
                                        + old + "\n  after: "
                                        + e.getValue());
                    }
                }
                for (String key : before.keySet()) {
                    if (!now.containsKey(key)) {
                        del++;
                        MonitorLog341.add(this, pkg,
                                "db delete",
                                key + " was "
                                        + before.get(key));
                    }
                }
                StringBuilder snap = new StringBuilder();
                for (Map.Entry<String, String> e
                        : now.entrySet()) {
                    snap.append(e.getKey()).append('=')
                            .append(e.getValue()
                                    .replace("\n", " "))
                            .append("\n");
                    if (snap.length() > 200000) break;
                }
                prefs.edit().putString("dbsnap",
                        snap.toString()).apply();
                MonitorLog341.add(this, pkg, "db",
                        "snapshot diff: insert=" + ins
                                + " update=" + upd
                                + " delete=" + del
                                + " rows=" + now.size());
            } catch (Throwable t) {
                MonitorLog341.add(this, pkg, "db",
                        "diff failed: " + t);
            }
            runOnUiThread(this::render);
        }

        private void snapshotDb(String dbName, File file,
                                Map<String, String> out) {
            SQLiteDatabase db = null;
            try {
                db = SQLiteDatabase.openDatabase(
                        file.getAbsolutePath(), null,
                        SQLiteDatabase.OPEN_READONLY);
                Cursor tables = db.rawQuery(
                        "SELECT name FROM sqlite_master "
                                + "WHERE type='table'", null);
                List<String> names = new ArrayList<>();
                while (tables.moveToNext()) {
                    names.add(tables.getString(0));
                }
                tables.close();
                for (String table : names) {
                    Cursor rows = db.rawQuery(
                            "SELECT rowid,* FROM \""
                                    + table.replace("\"",
                                    "\"\"") + "\" LIMIT 2000",
                            null);
                    while (rows.moveToNext()) {
                        StringBuilder val =
                                new StringBuilder();
                        for (int i = 1;
                             i < rows.getColumnCount(); i++) {
                            if (val.length() > 240) break;
                            val.append(rows.getColumnName(i))
                                    .append('=')
                                    .append(rows.isNull(i)
                                            ? "null"
                                            : rows.getString(i))
                                    .append("; ");
                        }
                        out.put(dbName + "/" + table
                                        + "#" + rows.getLong(0),
                                val.toString());
                    }
                    rows.close();
                }
            } catch (Throwable t) {
                MonitorLog341.add(this, pkg, "db",
                        dbName + " read failed: " + t);
            } finally {
                if (db != null) db.close();
            }
        }

        private Button small(String text,
                             View.OnClickListener click) {
            Button b = Ui.smallButton(this, text);
            b.setOnClickListener(click);
            return b;
        }

        private List<Element> liveElements() {
            RecentsKeyService svc =
                    RecentsKeyService.instance();
            if (svc == null) return new ArrayList<>();
            try {
                AccessibilityNodeInfo root =
                        svc.getRootInActiveWindow();
                if (root == null) return new ArrayList<>();
                CharSequence rootPkg = root.getPackageName();
                if (rootPkg == null
                        || !rootPkg.toString().equals(pkg)
                        || rootPkg.toString().equals(
                                getPackageName())) {
                    root.recycle();
                    return new ArrayList<>();
                }
                List<Element> out = snapshot(root);
                root.recycle();
                return out;
            } catch (Throwable t) {
                return new ArrayList<>();
            }
        }

        private void openInventory(int tab) {
            try {
                Intent i = new Intent(this,
                        MethodInventoryActivity.class);
                i.putExtra("control.resedit_pkg", pkg);
                i.putExtra("control.resedit_label", label);
                i.putExtra("control.inventory_tab", tab);
                startActivity(i);
            } catch (Throwable t) {
                Toast.makeText(this, "Open failed: " + t,
                        Toast.LENGTH_LONG).show();
            }
        }

        /** 3.348 arm App Monitor overlay on the
         *  verified debuggable target (idempotent:
         *  same target already armed = no duplicate
         *  button/panel). Returns status line. */
        public static String arm348(Context ctx,
                                    String targetPkg,
                                    String targetLabel) {
            try {
                if (targetPkg == null
                        || targetPkg.equals(
                                ctx.getPackageName())) {
                    return "refused: never targets "
                            + "Control/debugger";
                }
                if (overlayButton != null
                        && targetPkg.equals(overlayTarget)) {
                    return "already armed on " + targetPkg;
                }
                InstalledAppTruth truth =
                        InstalledAppTruth.of(ctx, targetPkg);
                if (!truth.installed || !truth.debuggable) {
                    return "not armed: " + targetPkg
                            + " installed=" + truth.installed
                            + " debuggable="
                            + truth.debuggable;
                }
                RecentsKeyService svc =
                        RecentsKeyService.instance();
                Context host = svc != null ? svc : ctx;
                WindowManager wm = (WindowManager) host
                        .getSystemService(
                                Context.WINDOW_SERVICE);
                if (overlayButton != null) {
                    // Different target: replace, never stack.
                    try {
                        wm.removeView(overlayButton);
                    } catch (Throwable ignored) {
                    }
                    overlayButton = null;
                    overlayView = null;
                }
                if (svc == null && !Settings
                        .canDrawOverlays(ctx)) {
                    return "not armed: needs Control "
                            + "accessibility ON or "
                            + "draw-over-apps permission";
                }
                overlayTarget = targetPkg;
                overlayBase = targetPkg;
                overlayLabel = targetLabel == null
                        ? targetPkg : targetLabel;
                Button button = new Button(host);
                button.setText("Monitor");
                button.setTextSize(12);
                final Context hostF = host;
                final WindowManager wmF = wm;
                button.setOnClickListener(v ->
                        togglePanelStatic348(hostF, wmF));
                button.setOnLongClickListener(v -> {
                    try {
                        wmF.removeView(button);
                    } catch (Throwable ignored) {
                    }
                    if (overlayButton == button) {
                        overlayButton = null;
                        overlayTarget = null;
                    }
                    return true;
                });
                int type = svc != null
                        ? WindowManager.LayoutParams
                                .TYPE_ACCESSIBILITY_OVERLAY
                        : WindowManager.LayoutParams
                                .TYPE_APPLICATION_OVERLAY;
                WindowManager.LayoutParams params =
                        new WindowManager.LayoutParams(
                                WindowManager.LayoutParams
                                        .WRAP_CONTENT,
                                WindowManager.LayoutParams
                                        .WRAP_CONTENT,
                                type,
                                WindowManager.LayoutParams
                                        .FLAG_NOT_FOCUSABLE,
                                PixelFormat.TRANSLUCENT);
                params.gravity = Gravity.TOP | Gravity.END;
                params.x = 12;
                params.y = 160;
                wm.addView(button, params);
                overlayButton = button;
                return "armed on " + targetPkg
                        + " (Monitor button in app)";
            } catch (Throwable t) {
                return "arm failed: " + t;
            }
        }

        /** 3.348 disarm on cancel/restore. */
        public static void disarm348(Context ctx) {
            try {
                RecentsKeyService svc =
                        RecentsKeyService.instance();
                Context host = svc != null ? svc : ctx;
                WindowManager wm = (WindowManager) host
                        .getSystemService(
                                Context.WINDOW_SERVICE);
                if (overlayView != null) {
                    try { wm.removeView(overlayView); }
                    catch (Throwable ignored) {}
                    overlayView = null;
                }
                if (overlayButton != null) {
                    try { wm.removeView(overlayButton); }
                    catch (Throwable ignored) {}
                    overlayButton = null;
                }
                overlayTarget = null;
            } catch (Throwable ignored) {
            }
        }

        private static void togglePanelStatic348(
                Context host, WindowManager wm) {
            // Panel road lives on the activity
            // instance; from the auto-armed button
            // open App Monitor for the target.
            try {
                Intent i = AppMonitor341.intent(host,
                        overlayTarget, overlayLabel);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                host.startActivity(i);
            } catch (Throwable ignored) {
            }
        }

        private void toggleOverlay() {
            RecentsKeyService svc =
                    RecentsKeyService.instance();
            Context host = svc != null ? svc : this;
            WindowManager wm = (WindowManager) host
                    .getSystemService(WINDOW_SERVICE);
            if (overlayButton != null) {
                removeOverlay(wm);
                render();
                return;
            }
            if (pkg == null || pkg.equals(getPackageName())) {
                toast("App Monitor never targets Control/"
                        + "debugger itself.");
                return;
            }
            InstalledAppTruth truth =
                    InstalledAppTruth.of(this, pkg);
            if (!truth.installed || !truth.debuggable) {
                Ui.dialogBuilder(this)
                        .setTitle("Debuggable target required")
                        .setMessage(pkg + " is "
                                + (truth.installed
                                ? "installed but not debuggable"
                                : "not installed")
                                + ". Install the debuggable "
                                + "copy/clone first; overlay "
                                + "monitoring targets only that "
                                + "app, never Control/debugger.")
                        .setPositiveButton("Open debugger",
                                (d, w) -> startActivity(
                                        Debugger341.intent(this,
                                                basePkg, label)))
                        .setNegativeButton("Cancel", null)
                        .show();
                return;
            }
            if (svc == null && !Settings
                    .canDrawOverlays(this)) {
                Ui.dialogBuilder(this)
                        .setTitle("Overlay permission")
                        .setMessage("Floating button needs "
                                + "Control accessibility ON "
                                + "(preferred) or draw-over-apps "
                                + "permission.")
                        .setPositiveButton("Accessibility",
                                (d, w) -> startActivity(
                                        new Intent(Settings
                                                .ACTION_ACCESSIBILITY_SETTINGS)))
                        .setNeutralButton("Draw over apps",
                                (d, w) -> startActivity(
                                        new Intent(Settings
                                                .ACTION_MANAGE_OVERLAY_PERMISSION)))
                        .setNegativeButton("Cancel", null)
                        .show();
                return;
            }
            overlayTarget = pkg;
            overlayBase = basePkg;
            overlayLabel = label;
            Button button = new Button(host);
            button.setText("Monitor");
            button.setTextSize(12);
            button.setOnClickListener(v ->
                    togglePanel(host, wm));
            button.setOnLongClickListener(v -> {
                removeOverlay(wm);
                Toast.makeText(host,
                        "App Monitor overlay stopped",
                        Toast.LENGTH_SHORT).show();
                return true;
            });
            int type = svc != null
                    ? WindowManager.LayoutParams
                    .TYPE_ACCESSIBILITY_OVERLAY
                    : WindowManager.LayoutParams
                    .TYPE_APPLICATION_OVERLAY;
            WindowManager.LayoutParams params =
                    new WindowManager.LayoutParams(
                            WindowManager.LayoutParams
                                    .WRAP_CONTENT,
                            WindowManager.LayoutParams
                                    .WRAP_CONTENT,
                            type,
                            WindowManager.LayoutParams
                                    .FLAG_NOT_FOCUSABLE,
                            PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.END;
            params.x = 12;
            params.y = 160;
            try {
                wm.addView(button, params);
                overlayButton = button;
            } catch (Throwable t) {
                toast("Overlay button failed: " + t);
                return;
            }
            Intent launch = getPackageManager()
                    .getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                toast("Monitor button is in " + label
                        + " — tap it to show/hide panel, "
                        + "long-press to stop");
            } else {
                toast("Monitor button on — open " + label
                        + " and tap Monitor");
            }
            render();
        }

        private void removeOverlay(WindowManager wm) {
            if (overlayView != null) {
                try {
                    wm.removeView(overlayView);
                } catch (Throwable ignored) {
                }
                overlayView = null;
            }
            if (overlayButton != null) {
                try {
                    wm.removeView(overlayButton);
                } catch (Throwable ignored) {
                }
                overlayButton = null;
            }
            overlayTarget = null;
        }

        private void togglePanel(Context host,
                                 WindowManager wm) {
            if (overlayView != null) {
                try {
                    wm.removeView(overlayView);
                } catch (Throwable ignored) {
                }
                overlayView = null;
                return;
            }
            showPanel(host, wm, null, null);
        }

        private void showPanel(Context host, WindowManager wm,
                               String heading, String body) {
            if (overlayView != null) {
                try {
                    wm.removeView(overlayView);
                } catch (Throwable ignored) {
                }
                overlayView = null;
            }
            LinearLayout panel = new LinearLayout(host);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackgroundColor(0xE6111111);
            int pad = (int) (12 * getResources()
                    .getDisplayMetrics().density);
            panel.setPadding(pad, pad, pad, pad);
            TextView head = new TextView(host);
            head.setText("App Monitor · " + overlayLabel
                    + "\nTarget: " + overlayTarget
                    + " (debuggable only; Control excluded)"
                    + (heading == null ? ""
                    : "\n" + heading));
            head.setTextColor(Color.WHITE);
            panel.addView(head);
            LinearLayout actions = new LinearLayout(host);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.addView(panelButton(host, "Inspect", v ->
                    showPanel(host, wm, "Inspect", null)));
            actions.addView(panelButton(host, "Log", v ->
                    showPanel(host, wm, "Event log",
                            MonitorLog341.log(this,
                                    overlayBase))));
            actions.addView(panelButton(host, "API", v ->
                    helperCommand(host, wm, "api_log", "")));
            actions.addView(panelButton(host, "DB", v -> {
                Intent i = DecompilerSearch344.intent(
                        this, overlayBase, overlayLabel);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }));
            panel.addView(actions);
            LinearLayout actions2 = new LinearLayout(host);
            actions2.setOrientation(LinearLayout.HORIZONTAL);
            actions2.addView(panelButton(host, "Classes", v ->
                    helperCommand(host, wm, "discover", "")));
            actions2.addView(panelButton(host, "Stacks", v ->
                    helperCommand(host, wm, "stacks", "")));
            actions2.addView(panelButton(host, "Search", v -> {
                Intent i = DecompilerSearch344.intent(
                        this, overlayBase, overlayLabel);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }));
            actions2.addView(panelButton(host, "Hide", v ->
                    togglePanel(host, wm)));
            panel.addView(actions2);
            if (body != null) {
                TextView text = new TextView(host);
                text.setText(body.isEmpty()
                        ? "No data yet." : body);
                text.setTextColor(Color.WHITE);
                text.setTextIsSelectable(true);
                panel.addView(text);
            } else {
                List<Element> elements = liveElements();
                int shown = 0;
                for (Element e : elements) {
                    if (!e.clickable && !e.editable) {
                        continue;
                    }
                    TextView row = new TextView(host);
                    row.setText(e.line());
                    row.setTextColor(Color.WHITE);
                    row.setOnClickListener(v ->
                            showPanel(host, wm,
                                    "Inspect element",
                                    e.inspect(overlayTarget)));
                    panel.addView(row);
                    if (++shown >= 24) break;
                }
                if (shown == 0) {
                    TextView none = new TextView(host);
                    none.setText("No target hierarchy — "
                            + overlayTarget + " must be "
                            + "foreground. Control/debugger "
                            + "windows are excluded.");
                    none.setTextColor(Color.WHITE);
                    panel.addView(none);
                }
            }
            ScrollView scroll = new ScrollView(host);
            scroll.addView(panel);
            RecentsKeyService svc =
                    RecentsKeyService.instance();
            int type = svc != null
                    ? WindowManager.LayoutParams
                    .TYPE_ACCESSIBILITY_OVERLAY
                    : WindowManager.LayoutParams
                    .TYPE_APPLICATION_OVERLAY;
            WindowManager.LayoutParams params =
                    new WindowManager.LayoutParams(
                            WindowManager.LayoutParams
                                    .MATCH_PARENT,
                            WindowManager.LayoutParams
                                    .WRAP_CONTENT,
                            type,
                            WindowManager.LayoutParams
                                    .FLAG_NOT_FOCUSABLE,
                            PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.BOTTOM;
            try {
                wm.addView(scroll, params);
                overlayView = scroll;
            } catch (Throwable t) {
                Toast.makeText(host, "Panel failed: " + t,
                        Toast.LENGTH_LONG).show();
            }
        }

        private Button panelButton(Context host, String text,
                                   View.OnClickListener click) {
            Button b = new Button(host);
            b.setText(text);
            b.setTextSize(12);
            b.setOnClickListener(click);
            return b;
        }

        /** Token-local ordered broadcast to injected helper. */
        private void helperCommand(Context host,
                                   WindowManager wm,
                                   String cmd, String query) {
            showPanel(host, wm, "Inject helper · " + cmd,
                    "Sending to " + overlayTarget + "…");
            Intent i = new Intent(InjectedBridge.ACTION);
            i.setComponent(new android.content.ComponentName(
                    overlayTarget,
                    InjectedBridge.RECEIVER_CLASS));
            i.putExtra("token",
                    InjectedBridge.token(this, overlayBase));
            i.putExtra("cmd", cmd);
            i.putExtra("class", query);
            i.putExtra("method", "");
            i.putExtra("field", "");
            i.putExtra("instance", "static");
            i.putExtra("args", new String[0]);
            sendOrderedBroadcast(i, null,
                    new android.content.BroadcastReceiver() {
                @Override public void onReceive(
                        Context context, Intent received) {
                    String data = getResultData();
                    String result = data == null
                            ? "No result — injected helper "
                            + "not running in "
                            + overlayTarget
                            + ". Repackage with inject "
                            + "helper and launch the "
                            + "debuggable copy."
                            : data;
                    MonitorLog341.add(
                            Activity341.this, overlayBase,
                            "inject " + cmd,
                            result.length() > 2000
                                    ? result.substring(0, 2000)
                                    : result);
                    showPanel(host, wm,
                            "Inject helper · " + cmd, result);
                }
            }, null, 0, null, null);
        }

        private void toast(String text) {
            Toast.makeText(this, text, Toast.LENGTH_LONG)
                    .show();
        }
    }
}
