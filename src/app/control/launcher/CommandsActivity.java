/* M1 provenance: exact-patch-java. Verbatim from patches/src/CommandsActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Decompiler Commands menu (3.161, Tim: "decompiler to
 * have a menu with all commands and an interface that
 * allows for the data to be changed").
 *
 * Browse/search every debugger command grouped, tap one
 * for a form with editable typed fields (prefilled
 * examples, target package substituted), edit extras as
 * key=value lines, send to the embedded
 * DebugCommandReceiver (arm/token flow integrated),
 * view/edit the response, re-send with changed data,
 * history + saved presets. Commands run as Control's
 * app identity; target-app data is reached via the
 * command arguments (provider URIs, components, shell
 * run-as road).
 */
public final class CommandsActivity extends Activity {

    public static final class Command {
        public final String group;
        public final String name;
        public final String[] fields;
        public final String[] defaults;

        Command(String group, String name, String[] fields,
                String[] defaults) {
            this.group = group;
            this.name = name;
            this.fields = fields;
            this.defaults = defaults;
        }
    }

    private static Command cmd(String group, String name,
                               String... fieldDefaults) {
        String[] fields = new String[fieldDefaults.length / 2];
        String[] defaults = new String[fieldDefaults.length / 2];
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fieldDefaults[i * 2];
            defaults[i] = fieldDefaults[i * 2 + 1];
        }
        return new Command(group, name, fields, defaults);
    }

    public static List<Command> catalog() {
        List<Command> list = new ArrayList<>();
        list.add(cmd("General", "ping"));
        list.add(cmd("General", "status"));
        list.add(cmd("General", "help"));
        list.add(cmd("Helper", "helper.status"));
        list.add(cmd("Helper", "helper.restart"));
        list.add(cmd("Helper", "helper.stop"));
        list.add(cmd("Mesh", "mesh.status"));
        list.add(cmd("Invoke", "reflect.invoke",
                "class", "app.control.launcher.MeshHotspotGuard",
                "method", "shareOnValue",
                "args", ""));
        list.add(cmd("Components", "activity.start",
                "component", "{pkg}/.MainActivity",
                "action", ""));
        list.add(cmd("Components", "service.start",
                "component", "", "action", ""));
        list.add(cmd("Components", "broadcast.send",
                "action", "android.intent.action.BOOT_COMPLETED",
                "component", ""));
        list.add(cmd("Providers", "provider.query",
                "uri", "content://settings/global",
                "limit", "20"));
        list.add(cmd("Providers", "provider.getType",
                "uri", "content://settings/global"));
        list.add(cmd("Providers", "provider.insert",
                "uri", "", "values", "name=value"));
        list.add(cmd("Providers", "provider.update",
                "uri", "", "values", "name=value",
                "selection", ""));
        list.add(cmd("Providers", "provider.delete",
                "uri", "", "selection", ""));
        list.add(cmd("Providers", "provider.call",
                "uri", "", "method", "", "arg", ""));
        list.add(cmd("Files", "file.list",
                "path", "/sdcard/Download"));
        list.add(cmd("Files", "file.read",
                "path", "/sdcard/Download/example.txt"));
        list.add(cmd("Files", "file.write",
                "path", "/sdcard/Download/control-debug.txt",
                "data", "hello from debugger"));
        list.add(cmd("Files", "file.delete",
                "path", "/sdcard/Download/control-debug.txt"));
        list.add(cmd("Prefs", "prefs.list"));
        list.add(cmd("Prefs", "prefs.get", "key", "mesh_share"));
        list.add(cmd("Prefs", "prefs.set",
                "key", "mesh_share", "value", "b:true"));
        list.add(cmd("Prefs", "prefs.remove", "key", ""));
        list.add(cmd("Shell", "shell.exec",
                "command", "id", "pkg", "{pkg}"));
        list.add(cmd("Network", "network.request",
                "url", "https://example.com/",
                "method", "GET", "body", ""));
        list.add(cmd("Device", "notification.post",
                "title", "Debugger", "text", "hello"));
        list.add(cmd("Device", "clipboard.get"));
        list.add(cmd("Device", "clipboard.set",
                "text", "hello from debugger"));
        list.add(cmd("Device", "settings.get",
                "namespace", "global",
                "key", "adb_wifi_enabled"));
        list.add(cmd("Device", "settings.set",
                "namespace", "system", "key", "", "value", ""));
        list.add(cmd("Packages", "package.info",
                "pkg", "{pkg}"));
        list.add(cmd("Packages", "package.list"));
        list.add(cmd("Window", "window.list"));
        list.add(cmd("Window", "window.windows"));
        list.add(cmd("Window", "window.resize",
                "task", "1", "left", "100", "top", "200",
                "right", "900", "bottom", "1000"));
        list.add(cmd("Window", "window.move",
                "task", "1", "x", "100", "y", "200"));
        list.add(cmd("Window", "window.mode",
                "task", "1", "mode", "5"));
        list.add(cmd("Window", "window.circle",
                "task", "1", "fraction", "0.8"));
        list.add(cmd("Window", "window.explain"));
        list.add(cmd("Logs", "log.read"));
        return list;
    }

    public static boolean matches(Command command, String query) {
        if (query == null || query.trim().isEmpty()) return true;
        String q = query.trim().toLowerCase();
        return command.name.toLowerCase().contains(q)
                || command.group.toLowerCase().contains(q);
    }

    /** Extras editor format: one key=value per line. */
    public static Map<String, String> parseExtras(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        if (text == null) return out;
        for (String line : text.split("\n")) {
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            out.put(line.substring(0, eq).trim(),
                    line.substring(eq + 1));
        }
        return out;
    }

    public static String formatExtras(Map<String, String> extras) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : extras.entrySet()) {
            sb.append(entry.getKey()).append('=')
                    .append(entry.getValue()).append('\n');
        }
        return sb.toString();
    }

    private LinearLayout listBox;
    private LinearLayout formBox;
    private EditText responseView;
    private EditText extrasView;
    private final Map<String, EditText> fieldViews =
            new LinkedHashMap<>();
    private Command selected;
    private String targetPkg = "";
    private final List<String> history = new ArrayList<>();

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        String pkg = getIntent() == null ? null : getIntent()
                .getStringExtra("control.resedit_pkg");
        targetPkg = pkg == null ? getPackageName() : pkg;
        ScrollView scroll = new ScrollView(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources()
                .getDisplayMetrics().density);
        column.setPadding(pad, pad, pad, pad);
        scroll.addView(column);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("Commands — target " + targetPkg);
        title.setTextSize(20.0f);
        column.addView(title);
        final TextView armStatus = new TextView(this);
        armStatus.setText(DebugCommandReceiver.statusLine(this));
        column.addView(armStatus);
        LinearLayout armRow = row();
        armRow.addView(button("Arm debugger (30m)",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        DebugCommandReceiver.arm(
                                CommandsActivity.this);
                        armStatus.setText(DebugCommandReceiver
                                .statusLine(CommandsActivity.this));
                    }
                }));
        armRow.addView(button("Disarm",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        DebugCommandReceiver.disarm(
                                CommandsActivity.this);
                        armStatus.setText(DebugCommandReceiver
                                .statusLine(CommandsActivity.this));
                    }
                }));
        column.addView(armRow);

        final EditText search = new EditText(this);
        search.setHint("Search commands");
        column.addView(search);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        column.addView(listBox);
        formBox = new LinearLayout(this);
        formBox.setOrientation(LinearLayout.VERTICAL);
        column.addView(formBox);
        renderList("");
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s,
                                          int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s,
                                      int a, int b, int c) {
                renderList(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private Button button(String text,
                          View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(listener);
        return button;
    }

    private void renderList(String query) {
        listBox.removeAllViews();
        String lastGroup = "";
        for (final Command command : catalog()) {
            if (!matches(command, query)) continue;
            if (!command.group.equals(lastGroup)) {
                lastGroup = command.group;
                TextView header = new TextView(this);
                header.setText(lastGroup);
                header.setTextSize(16.0f);
                listBox.addView(header);
            }
            Button button = button(command.name
                    + (DebugCommandReceiver.isDestructive(
                            command.name) ? "  ⚠" : ""),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showForm(command);
                        }
                    });
            listBox.addView(button);
        }
    }

    private void showForm(final Command command) {
        selected = command;
        formBox.removeAllViews();
        fieldViews.clear();
        TextView title = new TextView(this);
        title.setText(command.group + " / " + command.name
                + (DebugCommandReceiver.isDestructive(
                        command.name)
                        ? " (destructive — journaled)" : ""));
        title.setTextSize(18.0f);
        formBox.addView(title);
        SharedPreferences presets = getSharedPreferences(
                "control_prefs", MODE_PRIVATE);
        for (int i = 0; i < command.fields.length; i++) {
            TextView label = new TextView(this);
            label.setText(command.fields[i]);
            formBox.addView(label);
            EditText field = new EditText(this);
            String preset = presets.getString(
                    "cmd_preset_" + command.name + "_"
                            + command.fields[i], null);
            field.setText(preset != null ? preset
                    : command.defaults[i]
                            .replace("{pkg}", targetPkg));
            formBox.addView(field);
            fieldViews.put(command.fields[i], field);
        }
        TextView extrasLabel = new TextView(this);
        extrasLabel.setText("Extra data (key=value per line, "
                + "editable)");
        formBox.addView(extrasLabel);
        extrasView = new EditText(this);
        extrasView.setMinLines(3);
        formBox.addView(extrasView);
        LinearLayout row = row();
        row.addView(button("Send",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        send();
                    }
                }));
        row.addView(button("Save preset",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        savePreset();
                    }
                }));
        formBox.addView(row);
        TextView responseLabel = new TextView(this);
        responseLabel.setText("Response (editable — change "
                + "data above and re-send)");
        formBox.addView(responseLabel);
        responseView = new EditText(this);
        responseView.setMinLines(5);
        formBox.addView(responseView);
        TextView historyView = new TextView(this);
        StringBuilder sb = new StringBuilder("History:\n");
        for (String entry : history) sb.append(entry).append('\n');
        historyView.setText(sb.toString());
        formBox.addView(historyView);
    }

    private void savePreset() {
        if (selected == null) return;
        SharedPreferences.Editor editor = getSharedPreferences(
                "control_prefs", MODE_PRIVATE).edit();
        for (Map.Entry<String, EditText> entry
                : fieldViews.entrySet()) {
            editor.putString("cmd_preset_" + selected.name
                    + "_" + entry.getKey(),
                    entry.getValue().getText().toString());
        }
        editor.apply();
        Toast.makeText(this, "Preset saved for "
                + selected.name, Toast.LENGTH_SHORT).show();
    }

    private void send() {
        if (selected == null) return;
        if (!DebugCommandReceiver.isArmed(this)) {
            responseView.setText("Not armed. Tap Arm debugger "
                    + "(30m) first — token commands only.");
            return;
        }
        String token = getSharedPreferences("control_prefs",
                MODE_PRIVATE).getString(
                        DebugCommandReceiver.KEY_TOKEN, "");
        Intent intent = new Intent(DebugCommandReceiver.ACTION);
        intent.setClassName(getPackageName(),
                "app.control.launcher.DebugCommandReceiver");
        intent.putExtra("token", token);
        intent.putExtra("cmd", selected.name);
        for (Map.Entry<String, EditText> entry
                : fieldViews.entrySet()) {
            String value = entry.getValue().getText().toString();
            if ("limit".equals(entry.getKey())) {
                try {
                    intent.putExtra("limit",
                            Integer.parseInt(value.trim()));
                    continue;
                } catch (Throwable ignored) {
                }
            }
            intent.putExtra(entry.getKey(), value);
        }
        for (Map.Entry<String, String> entry
                : parseExtras(extrasView.getText().toString())
                        .entrySet()) {
            intent.putExtra(entry.getKey(), entry.getValue());
        }
        final String name = selected.name;
        sendOrderedBroadcast(intent, null,
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context,
                                          Intent result) {
                        String data = getResultData();
                        String line = name + " -> code "
                                + getResultCode() + " "
                                + (data == null ? "" : data);
                        history.add(0, line);
                        if (responseView != null) {
                            responseView.setText(line);
                        }
                    }
                }, null, 0, null, null);
    }
}
