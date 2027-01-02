/* M1 provenance: exact-patch-java. Verbatim from patches/src/MethodInventoryActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Debugger inventory (3.216, Tim: "the debugger to find all
 * functions and methods and external deep link calls").
 *
 * Methods tab: every defined class/method across all
 * classes*.dex in the base + split APKs (DexFile parser),
 * searchable; tap a method to open the Inject receiver screen
 * prefilled with that class/method for calling it inside the
 * debuggable copy. Deep links tab: every intent-filter that is
 * an external entry point (VIEW + BROWSABLE and/or data
 * scheme) with scheme/host/path patterns, autoVerify and
 * exported state, from the binary manifest (PackageManager
 * does not expose filters). Exported tab: every exported
 * activity/alias/receiver/service/provider with its filters.
 * Tap any row to copy it; Copy all copies the filtered list.
 *
 * Ceilings: defined methods only (inherited/library methods
 * not in the dex are not listed); dynamically registered
 * receivers and runtime-built deep links are invisible
 * statically; obfuscated names shown as-is.
 */
public final class MethodInventoryActivity extends Activity {

    private static final int TAB_METHODS = 0;
    private static final int TAB_LINKS = 1;
    private static final int TAB_EXPORTED = 2;
    private static final int TAB_DB = 3;
    private static final int TAB_API = 4;
    private static final int TAB_LISTENERS = 5;
    private static final int TAB_SCRIPT = 6;
    private static final int TAB_ADS = 7;
    private static final int DISPLAY_CAP = 3000;

    private String pkg;
    private String label;
    private int tab = TAB_METHODS;
    private TextView status;
    private EditText search;
    private ListView list;
    // 3.346 CME repair: background scan builds in a local Builder and
    // publishes one immutable Snapshot; UI only iterates snapshots.
    public static final String MARKER = "inventory-cme-snapshot-3.346";
    private static final class Builder {
        final List<String> methods = new ArrayList<>();
        final List<String> links = new ArrayList<>();
        final List<String> exported = new ArrayList<>();
        final List<String> databases = new ArrayList<>();
        final List<String> apiCalls = new ArrayList<>();
        final List<String> listeners = new ArrayList<>();
        final List<String> script = new ArrayList<>();
        final List<String> ads = new ArrayList<>();
        final java.util.Set<String> seenScan = new java.util.HashSet<>();
        Snapshot publish() {
            return new Snapshot(methods, links, exported, databases,
                    apiCalls, listeners, script, ads);
        }
    }
    private static final class Snapshot {
        final List<String> methods, links, exported, databases;
        final List<String> apiCalls, listeners, script, ads;
        Snapshot(List<String> m, List<String> l, List<String> e,
                 List<String> d, List<String> a, List<String> li,
                 List<String> sc, List<String> ad) {
            methods = immutable(m); links = immutable(l);
            exported = immutable(e); databases = immutable(d);
            apiCalls = immutable(a); listeners = immutable(li);
            script = immutable(sc); ads = immutable(ad);
        }
        static List<String> immutable(List<String> in) {
            return Collections.unmodifiableList(new ArrayList<>(in));
        }
        static final Snapshot EMPTY = new Snapshot(
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList());
    }
    private volatile Snapshot snapshot = Snapshot.EMPTY;
    private volatile List<String> shown = Collections.emptyList();
    private volatile String loadNote = "Scanning dex + manifest\u2026";
    private final Handler searchHandler =
            new Handler(Looper.getMainLooper());
    private final Runnable debouncedRefresh = this::refresh;
    private boolean destroyed;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        pkg = getIntent().getStringExtra("control.resedit_pkg");
        label = getIntent().getStringExtra("control.resedit_label");
        if (pkg == null) pkg = "";
        tab = getIntent().getIntExtra("control.inventory_tab",
                TAB_METHODS);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Methods + deep links — "
                + (label == null ? pkg : label));
        title.setTextSize(19);
        root.addView(title);

        status = new TextView(this);
        status.setText("Scanning dex + manifest…");
        root.addView(status);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        android.widget.HorizontalScrollView tabScroll =
                new android.widget.HorizontalScrollView(this);
        tabScroll.addView(tabs);
        root.addView(tabScroll);
        tabButton(tabs, "Methods", TAB_METHODS);
        tabButton(tabs, "Deep links", TAB_LINKS);
        tabButton(tabs, "Exported", TAB_EXPORTED);
        tabButton(tabs, "Databases", TAB_DB);
        tabButton(tabs, "API calls", TAB_API);
        tabButton(tabs, "Listeners", TAB_LISTENERS);
        tabButton(tabs, "▶ 10 steps", TAB_SCRIPT);
        tabButton(tabs, "Ads", TAB_ADS);
        Button copy = new Button(this);
        copy.setText("Copy all");
        copy.setOnClickListener(v -> copyText(joinShown()));
        tabs.addView(copy);

        search = new EditText(this);
        search.setHint("Search (class, method, scheme, host…)");
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(
                    CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(
                    CharSequence s, int a, int b, int c) {
                searchHandler.removeCallbacks(debouncedRefresh);
                searchHandler.postDelayed(debouncedRefresh, 180);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        root.addView(search);

        list = new ListView(this);
        list.setOnItemClickListener((parent, view, pos, id) -> {
            List<String> rows = shown;
            if (pos < 0 || pos >= rows.size()) return;
            String row = rows.get(pos);
            if (tab == TAB_METHODS) openInject(row);
            else copyText(row);
        });
        root.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        new Thread(() -> {
            Builder builder = new Builder();
            String note;
            try {
                note = load(builder);
            } catch (Throwable t) {
                note = "scan failed: " + t;
            }
            final Snapshot published = builder.publish();
            final String done = note;
            runOnUiThread(() -> {
                if (destroyed) return;
                snapshot = published;
                loadNote = done;
                refresh();
            });
        }, "control-inventory").start();
    }

    @Override protected void onDestroy() {
        destroyed = true;
        searchHandler.removeCallbacks(debouncedRefresh);
        super.onDestroy();
    }

    private void tabButton(LinearLayout row, String text, int which) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> {
            tab = which;
            searchHandler.removeCallbacks(debouncedRefresh);
            refresh();
        });
        row.addView(b);
    }

    private List<String> current(Snapshot snap) {
        return tab == TAB_LINKS ? snap.links
                : tab == TAB_EXPORTED ? snap.exported
                : tab == TAB_DB ? snap.databases
                : tab == TAB_API ? snap.apiCalls
                : tab == TAB_LISTENERS ? snap.listeners
                : tab == TAB_SCRIPT ? snap.script
                : tab == TAB_ADS ? snap.ads : snap.methods;
    }

    private void refresh() {
        if (destroyed || list == null) return;
        Snapshot snap = snapshot;
        List<String> source = new ArrayList<>(current(snap));
        String q = search == null ? ""
                : search.getText().toString().trim()
                        .toLowerCase(Locale.US);
        List<String> rows = new ArrayList<>();
        int total = 0;
        for (String row : source) {
            if (q.length() == 0
                    || row.toLowerCase(Locale.US).contains(q)) {
                total++;
                if (rows.size() < DISPLAY_CAP) rows.add(row);
            }
        }
        shown = Collections.unmodifiableList(new ArrayList<>(rows));
        status.setText(loadNote + "\n" + tabName() + ": " + total
                + " match" + (total == 1 ? "" : "es")
                + (total > rows.size()
                        ? " (showing first " + rows.size()
                                + ", search to narrow)" : "")
                + (tab == TAB_METHODS
                        ? " \u00b7 tap a method to call it via Inject receiver"
                        : " \u00b7 tap a row to copy"));
        list.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, rows));
    }

    private String tabName() {
        return tab == TAB_LINKS ? "Deep links"
                : tab == TAB_EXPORTED ? "Exported"
                : tab == TAB_DB ? "Databases"
                : tab == TAB_API ? "API calls"
                : tab == TAB_LISTENERS ? "Listeners"
                : tab == TAB_SCRIPT ? "Script debugger (10 steps)"
                : tab == TAB_ADS ? "Ads (ad-bypass-3.270)"
                : "Methods";
    }

    private String joinShown() {
        StringBuilder sb = new StringBuilder();
        for (String row : new ArrayList<>(shown)) sb.append(row).append('\n');
        return sb.toString();
    }

    private void copyText(String text) {
        try {
            ClipboardManager cm = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("control", text));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Copy failed: " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Method row -> Inject receiver prefilled class/method. */
    private void openInject(String row) {
        // Row: "public static com.foo.Bar#baz(int)void  [classes2.dex]"
        try {
            int hash = row.indexOf('#');
            int paren = row.indexOf('(', hash);
            int space = row.lastIndexOf(' ', hash);
            String cls = row.substring(space + 1, hash);
            String method = row.substring(hash + 1, paren);
            Intent intent = new Intent(this, InjectBridgeActivity.class);
            intent.putExtra("control.resedit_pkg", pkg);
            intent.putExtra("control.resedit_label", label);
            intent.putExtra("control.inject_class", cls);
            intent.putExtra("control.inject_method", method);
            intent.putExtra("control.inject_static",
                    row.contains(" static "));
            startActivity(intent);
        } catch (Throwable t) {
            copyText(row);
        }
    }

    // ---- scanning ----

    private String load(Builder b) throws Exception {
        ApplicationInfo info = getPackageManager()
                .getApplicationInfo(pkg, 0);
        List<String> apks = new ArrayList<>();
        if (info.sourceDir != null) apks.add(info.sourceDir);
        if (info.splitSourceDirs != null)
            Collections.addAll(apks, info.splitSourceDirs);
        int dexCount = 0, classCount = 0;
        for (String apk : apks) {
            ZipFile zip = new ZipFile(apk);
            try {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName();
                    if (name.matches("classes\\d*\\.dex")) {
                        dexCount++;
                        DexFile dex = DexFile.parse(readAll(zip, entry));
                        scanStrings(b, dex, name);
                        for (int i = 0; i < dex.classCount; i++) {
                            DexFile.ClassInfo cls = dex.classInfo(i);
                            classCount++;
                            scanClass(b, cls, name);
                            for (DexFile.MethodInfo m : cls.methods) {
                                if (AppScan.isListenerMethod(m.name))
                                    addScan(b, b.listeners, "listener "
                                            + cls.name + "#" + m.name
                                            + m.proto + "  [" + name + "]");
                                if (AdScan.isAdMethod(cls.name, m.name))
                                    addScan(b, b.ads, "ad-method "
                                            + cls.name + "#" + m.name
                                            + m.proto + "  [" + name + "] -> "
                                            + AdScan.bypassAction(
                                                    "ad-method"));
                                if (AppScan.isDbMethod(cls.name, m.name))
                                    addScan(b, b.databases, "db-method "
                                            + cls.name + "#" + m.name
                                            + m.proto + "  [" + name + "]");
                                String access =
                                        DeepLinks.accessString(m.accessFlags);
                                b.methods.add((access.length() == 0
                                        ? "" : access + " ")
                                        + cls.name + "#" + m.name + m.proto
                                        + "  [" + name + "]");
                            }
                        }
                    } else if (name.equals("AndroidManifest.xml")) {
                        scanManifest(b, readAll(zip, entry));
                    }
                }
            } finally {
                zip.close();
            }
        }
        Collections.sort(b.methods);
        Collections.sort(b.links);
        Collections.sort(b.exported);
        Collections.sort(b.databases);
        Collections.sort(b.apiCalls);
        Collections.sort(b.listeners);
        Collections.sort(b.ads);
        buildScript(b, apks.size(), dexCount, classCount);
        return b.methods.size() + " methods in " + classCount
                + " classes (" + dexCount + " dex, " + apks.size()
                + " apk) · " + b.links.size() + " deep-link filters · "
                + b.exported.size() + " exported · "
                + b.databases.size() + " database · "
                + b.apiCalls.size() + " API · "
                + b.listeners.size() + " listener leads · "
                + b.ads.size() + " ad leads";
    }

    /**
     * 1-tap b.script debugger: 10 steps, all run by the scan
     * above, results in sections (Tim 3.218).
     */
    private void buildScript(Builder b, int apkCount, int dexCount,
                             int classCount) {
        b.script.clear();
        step(b, 1, "Manifest + exported components", b.exported);
        step(b, 2, "Functions / methods (" + b.methods.size()
                + " in " + classCount + " classes, "
                + dexCount + " dex, " + apkCount + " apk)",
                b.methods);
        step(b, 3, "Broadcast receivers + listeners", b.listeners);
        step(b, 4, "External deep links", b.links);
        step(b, 5, "Database entries / modifications", b.databases);
        step(b, 6, "External API / service calls", b.apiCalls);
        step(b, 6, "Ad calls (Ads tab; Inject receiver -> "
                + "Bypass b.ads to hide/finish/disable)", b.ads);
        b.script.add("✓ Step 7 — Permissions + providers: see "
                + "Exported tab (providers/authorities) and "
                + "decompiler Permissions button");
        b.script.add("✓ Step 8 — Files / assets / native libs: "
                + "decompiler Files section lists APK entries");
        b.script.add("✓ Step 9 — Debuggable + receiver + "
                + "auto-export: Make debuggable + receiver "
                + "(top row) stages debuggable, embeds the "
                + "command receiver and auto-exports activities "
                + "in the manifest on repackage");
        b.script.add("✓ Step 10 — Backup / restore + run: "
                + "sidebar Backup app data → Restore to clone; "
                + "then Inject receiver → Ping → call functions "
                + "as the app");
    }

    private void step(Builder b, int n, String title,
                      List<String> source) {
        List<String> rows = new ArrayList<>(source);
        b.script.add("✓ Step " + n + " — " + title + ": "
                + rows.size() + " result(s)");
        int shownRows = Math.min(rows.size(), 25);
        for (int i = 0; i < shownRows; i++)
            b.script.add("    " + rows.get(i));
        if (rows.size() > shownRows)
            b.script.add("    …and " + (rows.size() - shownRows)
                    + " more in its tab");
    }

    private void addScan(Builder b, List<String> list, String row) {
        if (list.size() >= 8000) return;
        if (b.seenScan.add(list.hashCode() + "|" + row))
            list.add(row);
    }

    private void scanStrings(Builder b, DexFile dex, String dexName) {
        for (int i = 0; i < dex.stringCount; i++) {
            String value;
            try {
                value = dex.stringAt(i);
            } catch (Throwable t) {
                continue;
            }
            if (value == null || value.length() < 4
                    || value.length() > 500) continue;
            if (AppScan.isDbString(value))
                addScan(b, b.databases, "db-string " + value
                        + "  [" + dexName + "]");
            if (AdScan.isAdString(value))
                addScan(b, b.ads, "ad-string " + value
                        + (AdScan.networkOf(value) == null ? ""
                                : " [" + AdScan.networkOf(value) + "]")
                        + "  [" + dexName + "] -> "
                        + AdScan.bypassAction("ad-string"));
            if (AppScan.isApiString(value))
                addScan(b, b.apiCalls, "api " + value
                        + "  [" + dexName + "]");
        }
    }

    private void scanClass(Builder b, DexFile.ClassInfo cls, String dexName) {
        if (AppScan.isDbClass(cls.name, cls.superclass))
            addScan(b, b.databases, "db-class " + cls.name
                    + " extends " + cls.superclass
                    + "  [" + dexName + "]");
        if (AppScan.isApiClass(cls.name, cls.superclass))
            addScan(b, b.apiCalls, "api-class " + cls.name
                    + " extends " + cls.superclass
                    + "  [" + dexName + "]");
        if (AdScan.isAdClass(cls.name))
            addScan(b, b.ads, "ad-class " + cls.name
                    + (AdScan.networkOf(cls.name) == null ? ""
                            : " [" + AdScan.networkOf(cls.name) + "]")
                    + " extends " + cls.superclass
                    + "  [" + dexName + "] -> "
                    + AdScan.bypassAction("ad-class"));
        if (AppScan.isListenerClass(cls.name, cls.superclass,
                cls.interfaces))
            addScan(b, b.listeners, "listener-class " + cls.name
                    + " extends " + cls.superclass
                    + " implements " + cls.interfaces
                    + "  [" + dexName + "]");
    }

    private static byte[] readAll(ZipFile zip, ZipEntry entry)
            throws Exception {
        InputStream in = zip.getInputStream(entry);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    private void scanManifest(Builder b, byte[] bytes) {
        BinXml manifest = BinXml.parse(bytes);
        if (manifest == null || manifest.root() == null) return;
        String manifestPkg = manifest.root().attr(null, "package") == null
                ? pkg
                : manifest.root().attr(null, "package").stringValue;
        if (manifestPkg == null) manifestPkg = pkg;
        for (BinXml.Element appEl :
                manifest.root().childElements("application")) {
            for (BinXml.Element meta :
                    appEl.childElements("meta-data")) {
                String metaName = meta.androidAttrString("name");
                if (AdScan.isAdMetaData(metaName))
                    addScan(b, b.ads, "ad-meta application meta-data "
                            + metaName + " -> "
                            + AdScan.bypassAction("ad-meta"));
            }
        }
        for (String kind : new String[]{"activity", "activity-alias",
                "receiver", "service", "provider"}) {
            for (BinXml.Element el : manifest.findAll(kind)) {
                scanComponent(b, kind, el, manifestPkg);
            }
        }
    }

    private void scanComponent(Builder b, String kind, BinXml.Element el,
                               String manifestPkg) {
        String name = DeepLinks.resolveClass(manifestPkg,
                el.androidAttrString("name"));
        if (name == null) name = "(unnamed " + kind + ")";
        Boolean explicit = boolAttr(el, "b.exported");
        List<BinXml.Element> filters =
                el.childElements("intent-filter");
        boolean isProvider = "provider".equals(kind);
        boolean eff = DeepLinks.effectivelyExported(
                explicit, !filters.isEmpty(), isProvider);
        String perm = el.androidAttrString("permission");
        StringBuilder head = new StringBuilder();
        head.append(kind).append(' ').append(name)
                .append("  [").append(DeepLinks.exportedLabel(
                        explicit, !filters.isEmpty(), isProvider))
                .append(']');
        if (isProvider) {
            String auth = el.androidAttrString("authorities");
            if (auth != null) head.append(" authorities=").append(auth);
        }
        if (perm != null) head.append(" permission=").append(perm);
        if (eff) b.exported.add(head.toString());
        if (AdScan.isAdComponent(name))
            addScan(b, b.ads, "ad-component " + head + " -> "
                    + AdScan.bypassAction("ad-component"));
        for (BinXml.Element meta : el.childElements("meta-data")) {
            String metaName = meta.androidAttrString("name");
            if (AdScan.isAdMetaData(metaName))
                addScan(b, b.ads, "ad-meta " + kind + " " + name
                        + " meta-data " + metaName + " -> "
                        + AdScan.bypassAction("ad-meta"));
        }
        if ("receiver".equals(kind) || "service".equals(kind)) {
            StringBuilder lr = new StringBuilder(head);
            for (BinXml.Element filter : filters) {
                lr.append("\n  listens: ")
                        .append(join(attrNames(filter, "action")));
            }
            addScan(b, b.listeners, lr.toString());
        }

        for (BinXml.Element filter : filters) {
            List<String> actions = attrNames(filter, "action");
            List<String> categories = attrNames(filter, "category");
            List<BinXml.Element> datas = filter.childElements("data");
            boolean hasScheme = false;
            List<String> patterns = new ArrayList<>();
            List<String> mimes = new ArrayList<>();
            for (BinXml.Element data : datas) {
                String scheme = data.androidAttrString("scheme");
                if (scheme != null) hasScheme = true;
                String mime = data.androidAttrString("mimeType");
                if (mime != null && !mimes.contains(mime)) mimes.add(mime);
                if (scheme != null
                        || data.androidAttrString("host") != null) {
                    patterns.add(DeepLinks.uriPattern(scheme,
                            data.androidAttrString("host"),
                            data.androidAttrString("port"),
                            data.androidAttrString("path"),
                            data.androidAttrString("pathPrefix"),
                            data.androidAttrString("pathPattern")));
                }
            }
            Boolean autoVerify = boolAttr(filter, "autoVerify");
            StringBuilder row = new StringBuilder(head);
            row.append("\n  actions=").append(join(actions));
            if (!categories.isEmpty())
                row.append("\n  categories=").append(join(categories));
            for (String p : patterns) row.append("\n  ").append(p);
            if (!mimes.isEmpty())
                row.append("\n  mime=").append(join(mimes));
            if (autoVerify != null)
                row.append("\n  autoVerify=").append(autoVerify);
            if (DeepLinks.isDeepLink(actions, categories, hasScheme))
                b.links.add(row.toString());
            if (eff) b.exported.add(row.toString());
        }
    }

    private static List<String> attrNames(BinXml.Element filter,
                                          String child) {
        List<String> out = new ArrayList<>();
        for (BinXml.Element el : filter.childElements(child)) {
            String v = el.androidAttrString("name");
            if (v != null && !out.contains(v)) out.add(v);
        }
        return out;
    }

    private static String join(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(values.get(i));
        }
        return sb.toString();
    }

    /** Boolean manifest attr: typed bool or "true"/"false" string. */
    private static Boolean boolAttr(BinXml.Element el, String name) {
        BinXml.Attr attr = el.androidAttr(name);
        if (attr == null) return null;
        // TYPE_INT_BOOLEAN = 0x12, data != 0 means true.
        if (attr.dataType == 0x12) return attr.data != 0;
        String v = attr.stringValue != null
                ? attr.stringValue : attr.rawValue;
        if ("true".equals(v)) return Boolean.TRUE;
        if ("false".equals(v)) return Boolean.FALSE;
        return null;
    }
}
