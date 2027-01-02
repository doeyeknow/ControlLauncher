package app.control.launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 3.367 component explorer (Tim: explore components /
 * activities, see what they do; same for broadcast
 * receivers with send-test).
 *
 * One detail screen per activity / service / receiver
 * / provider: manifest declaration (attrs, exported,
 * permission, process), intent filters (actions,
 * categories, data) parsed from the binary manifest,
 * PackageManager truth (enabled, exported, launch
 * mode, authorities), and code from the saved tree
 * index (methods of the class, calls it makes, calls
 * into it). Actions: launch activity, start/stop
 * service, send test broadcast (explicit + by
 * action, with extras text), query provider, open
 * class in editor / call tree, JDWP breakpoint on
 * onCreate/onReceive/onStartCommand. Every action
 * reports its exact result or refusal in-window.
 */
public final class ComponentDetail367 {

    public static final String MARKER =
            "component-explorer-3.367";

    private ComponentDetail367() {
    }

    public static Intent intent(Context ctx, String pkg,
                                String label, String kind,
                                String className) {
        Intent i = new Intent(ctx, Panel.class);
        i.putExtra("pkg", pkg);
        i.putExtra("label", label);
        i.putExtra("kind", kind);
        i.putExtra("class", className);
        return i;
    }

    public static final class Panel extends Activity {
        private String pkg = "";
        private String label = "";
        private String kind = "activity";
        private String className = "";
        private TextView out;
        private EditText actionIn;
        private EditText extrasIn;
        private final List<String> filterActions =
                new ArrayList<>();

        @Override
        protected void onCreate(Bundle b) {
            super.onCreate(b);
            pkg = orEmpty(getIntent()
                    .getStringExtra("pkg"));
            label = orEmpty(getIntent()
                    .getStringExtra("label"));
            kind = orEmpty(getIntent()
                    .getStringExtra("kind"));
            if (kind.isEmpty()) kind = "activity";
            className = orEmpty(getIntent()
                    .getStringExtra("class"));
            setTitle(kind + " · " + className);
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(24, 24, 24, 24);
            TextView title = new TextView(this);
            title.setText(kind + " explorer — "
                    + className);
            title.setTextSize(18f);
            root.addView(title);
            TextView sub = new TextView(this);
            sub.setText(MARKER + " · " + pkg
                    + " · manifest / intent filters /"
                    + " exported / code / calls from"
                    + " the saved tree index");
            root.addView(sub);
            actionIn = new EditText(this);
            actionIn.setHint("broadcast action"
                    + " (blank = explicit component)");
            actionIn.setSingleLine(true);
            root.addView(actionIn);
            extrasIn = new EditText(this);
            extrasIn.setHint("extras key=value;key2="
                    + "value2 (test send/launch)");
            extrasIn.setSingleLine(true);
            root.addView(extrasIn);
            LinearLayout row1 = row(root);
            btn(row1, "Launch / start",
                    v -> bg(this::launchOrStart));
            btn(row1, "Send test broadcast",
                    v -> bg(this::sendTest));
            btn(row1, "Stop service",
                    v -> bg(this::stopService367));
            LinearLayout row2 = row(root);
            btn(row2, "Class editor",
                    v -> openClassEditor());
            btn(row2, "Call tree",
                    v -> startActivity(
                            DebuggerTree347.intent(
                                    this, pkg, label)));
            btn(row2, "JDWP breakpoint",
                    v -> openJdwp());
            btn(row2, "Refresh detail",
                    v -> bg(this::detail));
            out = new TextView(this);
            out.setTextIsSelectable(true);
            ScrollView sv = new ScrollView(this);
            sv.addView(out);
            root.addView(sv, new LinearLayout
                    .LayoutParams(-1, 0, 1f));
            setContentView(root);
            StartupGuard.breadcrumb(this,
                    MARKER + " " + pkg + " " + kind
                            + " " + className);
            bg(this::detail);
        }

        private static String orEmpty(String s) {
            return s == null ? "" : s;
        }

        private LinearLayout row(LinearLayout root) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(r);
            return r;
        }

        private void btn(LinearLayout row, String text,
                         android.view.View
                                 .OnClickListener l) {
            Button b = new Button(this);
            b.setText(text);
            b.setOnClickListener(l);
            row.addView(b, new LinearLayout
                    .LayoutParams(0, -2, 1f));
        }

        private interface Work {
            String run() throws Exception;
        }

        private void bg(Work w) {
            new Thread(() -> {
                String result;
                try {
                    result = w.run();
                } catch (Throwable t) {
                    result = "Failed: " + t;
                }
                final String r = result;
                runOnUiThread(() -> out.setText(r));
            }, "component367").start();
        }

        private String fqcn() {
            if (className.startsWith(".")) {
                return pkg + className;
            }
            if (!className.contains(".")) {
                return pkg + "." + className;
            }
            return className;
        }

        private String descriptor() {
            return "L" + fqcn().replace('.', '/') + ";";
        }

        // ---------- detail ----------

        private String detail() throws Exception {
            StringBuilder sb = new StringBuilder();
            sb.append(kind).append(' ').append(fqcn())
                    .append("\npackage ").append(pkg)
                    .append("\n\n== PackageManager ==\n");
            sb.append(pmDetail());
            sb.append("\n== Manifest declaration ==\n");
            sb.append(manifestDetail());
            sb.append("\n== Code (saved tree index) ==\n");
            sb.append(codeDetail());
            return sb.toString();
        }

        private String pmDetail() {
            StringBuilder sb = new StringBuilder();
            try {
                PackageManager pm = getPackageManager();
                ComponentName cn = new ComponentName(
                        pkg, fqcn());
                int flags = PackageManager.GET_META_DATA;
                if (kind.equals("activity")
                        || kind.equals("receiver")) {
                    ActivityInfo ai = kind.equals(
                            "activity")
                            ? pm.getActivityInfo(cn, flags)
                            : pm.getReceiverInfo(cn,
                                    flags);
                    sb.append("exported=")
                            .append(ai.exported)
                            .append(" enabled=")
                            .append(ai.enabled)
                            .append(" process=")
                            .append(ai.processName)
                            .append("\npermission=")
                            .append(ai.permission)
                            .append(" launchMode=")
                            .append(ai.launchMode)
                            .append(" taskAffinity=")
                            .append(ai.taskAffinity)
                            .append("\nlabel=")
                            .append(ai.loadLabel(pm))
                            .append("\n");
                } else if (kind.equals("service")) {
                    ServiceInfo si = pm.getServiceInfo(
                            cn, flags);
                    sb.append("exported=")
                            .append(si.exported)
                            .append(" enabled=")
                            .append(si.enabled)
                            .append(" process=")
                            .append(si.processName)
                            .append("\npermission=")
                            .append(si.permission)
                            .append(" foregroundServiceType=")
                            .append(si
                                    .getForegroundServiceType())
                            .append("\nlabel=")
                            .append(si.loadLabel(pm))
                            .append("\n");
                } else if (kind.equals("provider")) {
                    ProviderInfo pi = pm.getProviderInfo(
                            cn, flags);
                    sb.append("exported=")
                            .append(pi.exported)
                            .append(" enabled=")
                            .append(pi.enabled)
                            .append(" process=")
                            .append(pi.processName)
                            .append("\nauthority=")
                            .append(pi.authority)
                            .append(" readPermission=")
                            .append(pi.readPermission)
                            .append(" writePermission=")
                            .append(pi.writePermission)
                            .append(" grantUriPermissions=")
                            .append(pi
                                    .grantUriPermissions)
                            .append("\nlabel=")
                            .append(pi.loadLabel(pm))
                            .append("\n");
                }
                ApplicationInfo app = pm
                        .getApplicationInfo(pkg, 0);
                sb.append("app debuggable=")
                        .append((app.flags
                                & ApplicationInfo
                                        .FLAG_DEBUGGABLE)
                                != 0)
                        .append(" uid=").append(app.uid)
                        .append("\n");
                PackageInfo pi = pm.getPackageInfo(pkg,
                        0);
                sb.append("version=")
                        .append(pi.versionName)
                        .append(" (")
                        .append(pi.getLongVersionCode())
                        .append(")\n");
            } catch (Throwable t) {
                sb.append("PackageManager lookup"
                        + " failed: ").append(t)
                        .append("\n");
            }
            return sb.toString();
        }

        private String manifestDetail() {
            StringBuilder sb = new StringBuilder();
            filterActions.clear();
            try {
                ApplicationInfo app = getPackageManager()
                        .getApplicationInfo(pkg, 0);
                List<String> apks = new ArrayList<>();
                if (app.sourceDir != null) {
                    apks.add(app.sourceDir);
                }
                if (app.splitSourceDirs != null) {
                    for (String s
                            : app.splitSourceDirs) {
                        apks.add(s);
                    }
                }
                boolean found = false;
                for (String apk : apks) {
                    try (ZipFile zip = new ZipFile(apk)) {
                        ZipEntry entry = zip.getEntry(
                                "AndroidManifest.xml");
                        if (entry == null) continue;
                        BinXml xml = BinXml.parse(
                                readAll(zip, entry));
                        if (xml == null
                                || xml.root() == null) {
                            continue;
                        }
                        found |= walkManifest(
                                xml.root(), sb);
                    }
                }
                if (!found) {
                    sb.append("not declared in the"
                            + " manifest (runtime-"
                            + "registered or alias"
                            + " target?)\n");
                }
            } catch (Throwable t) {
                sb.append("manifest parse failed: ")
                        .append(t).append("\n");
            }
            return sb.toString();
        }

        private boolean walkManifest(BinXml.Element el,
                                     StringBuilder sb) {
            boolean found = false;
            String name = el.androidAttrString("name");
            boolean component = el.name.equals(
                    "activity")
                    || el.name.equals("activity-alias")
                    || el.name.equals("service")
                    || el.name.equals("receiver")
                    || el.name.equals("provider");
            if (component && name != null
                    && (name.equals(className)
                            || name.equals(fqcn())
                            || (pkg + name)
                                    .equals(fqcn()))) {
                found = true;
                sb.append("<").append(el.name)
                        .append(">\n");
                for (BinXml.Attr attr
                        : BinXml.sortedAttrs(el)) {
                    sb.append("  ").append(attr.name)
                            .append("=")
                            .append(attr.displayValue())
                            .append("\n");
                }
                for (BinXml.Element child
                        : el.childElements()) {
                    if (child.name.equals(
                            "intent-filter")) {
                        sb.append("  intent-filter:\n");
                        for (BinXml.Element f
                                : child.childElements()) {
                            String fname = f
                                    .androidAttrString(
                                            "name");
                            sb.append("    <")
                                    .append(f.name)
                                    .append(">");
                            if (fname != null) {
                                sb.append(" ")
                                        .append(fname);
                                if (f.name.equals(
                                        "action")) {
                                    filterActions
                                            .add(fname);
                                }
                            }
                            for (BinXml.Attr attr
                                    : BinXml
                                            .sortedAttrs(
                                                    f)) {
                                if (!attr.name.equals(
                                        "name")) {
                                    sb.append(" ")
                                            .append(attr
                                                    .name)
                                            .append("=")
                                            .append(attr
                                                    .displayValue());
                                }
                            }
                            sb.append("\n");
                        }
                    } else if (child.name.equals(
                            "meta-data")) {
                        sb.append("  meta-data ")
                                .append(child
                                        .androidAttrString(
                                                "name"))
                                .append("=")
                                .append(child
                                        .androidAttrString(
                                                "value"))
                                .append("\n");
                    }
                }
            }
            for (BinXml.Element child
                    : el.childElements()) {
                found |= walkManifest(child, sb);
            }
            return found;
        }

        private String codeDetail() {
            StringBuilder sb = new StringBuilder();
            try {
                TreeIndex367.Identity id =
                        TreeIndex367.identity(this, pkg);
                sb.append(TreeIndex367.status(this, pkg))
                        .append("\n");
                List<DecompilerSearch344.Entry> hits =
                        TreeIndex367.search(this, id,
                                fqcn(), 4000);
                if (hits == null || hits.isEmpty()) {
                    sb.append("no saved index entries"
                            + " for this class yet —"
                            + " open Tree once to index,"
                            + " then Refresh.\n");
                    return sb.toString();
                }
                int methods = 0;
                int callsOut = 0;
                int callsIn = 0;
                String desc = descriptor();
                for (DecompilerSearch344.Entry e
                        : hits) {
                    if ("Methods".equals(e.group)
                            && desc.equals(e.className)
                            && methods < 60) {
                        sb.append("method ")
                                .append(e.member)
                                .append(" · ")
                                .append(e.detail)
                                .append("\n");
                        methods++;
                    }
                }
                for (DecompilerSearch344.Entry e
                        : hits) {
                    if ("Calls".equals(e.group)
                            && desc.equals(e.className)
                            && callsOut < 40) {
                        sb.append("calls ")
                                .append(e.resQuery)
                                .append(" (from ")
                                .append(e.member)
                                .append(")\n");
                        callsOut++;
                    }
                }
                for (DecompilerSearch344.Entry e
                        : hits) {
                    if ("Calls".equals(e.group)
                            && e.resQuery != null
                            && e.resQuery.startsWith(
                                    desc + "->")
                            && callsIn < 40) {
                        sb.append("called by ")
                                .append(e.className)
                                .append("#")
                                .append(e.member)
                                .append("\n");
                        callsIn++;
                    }
                }
                if (methods == 0 && callsOut == 0
                        && callsIn == 0) {
                    sb.append("index has no methods/"
                            + "calls for ").append(desc)
                            .append(" (alias or"
                            + " manifest-only?)\n");
                }
            } catch (Throwable t) {
                sb.append("code lookup failed: ")
                        .append(t).append("\n");
            }
            return sb.toString();
        }

        private static byte[] readAll(ZipFile zip,
                                      ZipEntry entry)
                throws Exception {
            try (InputStream in = zip
                    .getInputStream(entry)) {
                ByteArrayOutputStream out =
                        new ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            }
        }

        // ---------- actions ----------

        private Intent baseIntent() {
            Intent i = new Intent();
            i.setComponent(new ComponentName(pkg,
                    fqcn()));
            String extras = extrasIn.getText()
                    .toString().trim();
            if (!extras.isEmpty()) {
                for (String pair
                        : extras.split(";")) {
                    int eq = pair.indexOf('=');
                    if (eq > 0) {
                        i.putExtra(pair.substring(0, eq)
                                        .trim(),
                                pair.substring(eq + 1)
                                        .trim());
                    }
                }
            }
            return i;
        }

        private String launchOrStart() {
            try {
                if (kind.equals("activity")) {
                    Intent i = baseIntent();
                    i.addFlags(Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    return "launched activity "
                            + fqcn()
                            + " (explicit intent;"
                            + " if it is not exported"
                            + " Android would have"
                            + " refused — no refusal"
                            + " seen)";
                }
                if (kind.equals("service")) {
                    ComponentName started =
                            startService(baseIntent());
                    return "startService -> " + started;
                }
                if (kind.equals("provider")) {
                    return queryProvider();
                }
                return "receiver: use Send test"
                        + " broadcast";
            } catch (Throwable t) {
                return "launch/start refused: " + t
                        + "\n(not exported, permission,"
                        + " or background-start limit"
                        + " are the usual causes;"
                        + " helper launch-as-app road"
                        + " is in Finder Decompiler"
                        + " > Activities)";
            }
        }

        private String stopService367() {
            try {
                boolean stopped = stopService(
                        baseIntent());
                return "stopService -> " + stopped;
            } catch (Throwable t) {
                return "stopService refused: " + t;
            }
        }

        private String sendTest() {
            String action = actionIn.getText()
                    .toString().trim();
            try {
                Intent i = baseIntent();
                if (!action.isEmpty()) {
                    i.setAction(action);
                } else if (!filterActions.isEmpty()) {
                    i.setAction(filterActions.get(0));
                }
                i.addFlags(Intent
                        .FLAG_INCLUDE_STOPPED_PACKAGES);
                sendBroadcast(i);
                return "test broadcast sent: component="
                        + fqcn() + " action="
                        + i.getAction()
                        + " extras=" + i.getExtras()
                        + "\n(explicit component"
                        + " delivery; a non-exported"
                        + " receiver refuses other"
                        + " apps — watch App Monitor /"
                        + " logcat for its reaction)";
            } catch (Throwable t) {
                return "send broadcast refused: " + t;
            }
        }

        private String queryProvider() {
            try {
                ProviderInfo pi = getPackageManager()
                        .getProviderInfo(
                                new ComponentName(pkg,
                                        fqcn()),
                                PackageManager
                                        .GET_META_DATA);
                Uri uri = Uri.parse("content://"
                        + pi.authority);
                try (android.database.Cursor c =
                             getContentResolver()
                                     .query(uri, null,
                                             null, null,
                                             null)) {
                    if (c == null) {
                        return "query " + uri
                                + " -> null cursor";
                    }
                    StringBuilder sb =
                            new StringBuilder();
                    sb.append("query ").append(uri)
                            .append(" rows=")
                            .append(c.getCount())
                            .append(" columns=");
                    for (String col
                            : c.getColumnNames()) {
                        sb.append(col).append(' ');
                    }
                    return sb.toString();
                }
            } catch (Throwable t) {
                return "provider query refused: " + t;
            }
        }

        private void openClassEditor() {
            try {
                Intent i = new Intent(this,
                        ClassEditorActivity.class);
                i.putExtra("control.resedit_pkg", pkg);
                i.putExtra("control.resedit_label",
                        label);
                i.putExtra("classedit_class",
                        descriptor());
                startActivity(i);
            } catch (Throwable t) {
                Toast.makeText(this,
                        "Class editor failed: " + t,
                        Toast.LENGTH_LONG).show();
            }
        }

        private void openJdwp() {
            try {
                Intent i = Jdwp357.intent(this, pkg,
                        label);
                i.putExtra("jdwp_class", fqcn());
                i.putExtra("jdwp_method",
                        kind.equals("receiver")
                                ? "onReceive"
                                : kind.equals("service")
                                        ? "onStartCommand"
                                        : "onCreate");
                startActivity(i);
            } catch (Throwable t) {
                Toast.makeText(this, "JDWP failed: "
                        + t, Toast.LENGTH_LONG).show();
            }
        }
    }
}
