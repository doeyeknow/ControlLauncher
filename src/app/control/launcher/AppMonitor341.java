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
            "beta-app-monitor-overlay-3.341";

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
        return out;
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

        @Override
        protected void onCreate(Bundle saved) {
            super.onCreate(saved);
            pkg = getIntent().getStringExtra(
                    "control.resedit_pkg");
            label = getIntent().getStringExtra(
                    "control.resedit_label");
            if (label == null) label = pkg;
            render();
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
            box.addView(Ui.body(this, pkg + "\n"
                    + truth.line(pkg)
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
                    overlayView == null
                            ? "Overlay mode over app"
                            : "Hide overlay", true);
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

        private void toggleOverlay() {
            RecentsKeyService svc =
                    RecentsKeyService.instance();
            Context host = svc != null ? svc : this;
            WindowManager wm = (WindowManager) host
                    .getSystemService(WINDOW_SERVICE);
            if (overlayView != null) {
                try {
                    wm.removeView(overlayView);
                } catch (Throwable ignored) {
                }
                overlayView = null;
                render();
                return;
            }
            if (svc == null && !Settings
                    .canDrawOverlays(this)) {
                Ui.dialogBuilder(this)
                        .setTitle("Overlay permission")
                        .setMessage("Overlay needs Control "
                                + "accessibility ON (preferred, "
                                + "no extra permission) or "
                                + "draw-over-apps permission. "
                                + "Open accessibility settings?")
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
            LinearLayout panel = new LinearLayout(host);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackgroundColor(0xE6111111);
            int pad = (int) (12 * getResources()
                    .getDisplayMetrics().density);
            panel.setPadding(pad, pad, pad, pad);
            TextView head = new TextView(host);
            head.setText("App Monitor · " + label
                    + "\n" + InstalledAppTruth.of(this, pkg)
                    .line(pkg));
            head.setTextColor(Color.WHITE);
            panel.addView(head);
            List<Element> elements = liveElements();
            int shown = 0;
            for (Element e : elements) {
                if (!e.clickable && !e.editable) continue;
                TextView row = new TextView(host);
                row.setText(e.line());
                row.setTextColor(Color.WHITE);
                row.setOnClickListener(v ->
                        Toast.makeText(host, e.inspect(pkg),
                                Toast.LENGTH_LONG).show());
                panel.addView(row);
                if (++shown >= 24) break;
            }
            if (shown == 0) {
                TextView none = new TextView(host);
                none.setText("No buttons/text fields in live "
                        + "hierarchy yet — open the app and "
                        + "reopen overlay.");
                none.setTextColor(Color.WHITE);
                panel.addView(none);
            }
            Button close = new Button(host);
            close.setText("Close overlay");
            close.setOnClickListener(v -> toggleOverlay());
            panel.addView(close);
            ScrollView scroll = new ScrollView(host);
            scroll.addView(panel);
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
                toast("Overlay on — open " + label);
            } catch (Throwable t) {
                toast("Overlay failed: " + t);
            }
            render();
        }

        private void toast(String text) {
            Toast.makeText(this, text, Toast.LENGTH_LONG)
                    .show();
        }
    }
}
