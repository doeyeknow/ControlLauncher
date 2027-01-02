package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 3.344 unified decompiler search (Tim): one search over
 * every defined class, method and field in every dex of the
 * base + split APKs, resource-table entries, resource files
 * (layouts/drawables/xml/assets), dex strings, the binary
 * manifest and its components, and databases (names, tables,
 * columns, rows and values) wherever a debuggable run-as
 * copy, the privileged helper, or a readable backup makes
 * them reachable. Grouped results, type filters, regex and
 * case-sensitive options, tap opens the exact location
 * (class/method in the class editor, resource/manifest in
 * the prior decompiler at that entry, table/row in the
 * database viewer).
 *
 * Performance: the APK-side index is built once on a
 * background thread with progress, then cached in memory
 * and on disk keyed by package + APK path/size/mtime, so
 * repeat opens and repeat searches are instant even on
 * large APKs. Database contents are indexed live on each
 * open and are never written to the disk cache (privacy:
 * everything stays on this device; database values live
 * only in memory and in the helper's own copy-out file).
 * Row indexing is capped per database and in total; the
 * cap is named in the status line when it bites.
 */
public final class DecompilerSearch344 {

    public static final String MARKER =
            "decompiler-search-everything-3.344";
    public static final String MARKER_DB =
            "decompiler-search-database-3.344";
    public static final String MARKER_CME =
            "decompiler-search-cme-snapshot-3.346";
    public static final String MARKER_INDEX_DB =
            TreeIndex367.MARKER;

    private DecompilerSearch344() {
    }

    public static Intent intent(Context ctx, String pkg,
                                String label) {
        return intent(ctx, pkg, label, null);
    }

    public static Intent intent(Context ctx, String pkg,
                                String label, String query) {
        Intent i = new Intent(ctx, Activity344.class);
        i.putExtra("control.resedit_pkg", pkg);
        i.putExtra("control.resedit_label", label);
        if (query != null && !query.trim().isEmpty()) {
            i.putExtra("control.search_query", query.trim());
        }
        return i;
    }

    // ---- index entry ----

    static final class Entry {
        String group;      // Classes/Methods/Fields/...
        String title;
        String detail;
        String apkPath;    // source apk (base or split)
        String dexName;    // classesN.dex
        String className;
        String member;     // method/field name+proto/type
        String resMode;    // values/files/activities
        String resQuery;   // exact search in prior decompiler
        String dbPath;     // readable copy path
        String dbRel;      // databases/<name> when run-as
        String dbTable;
        String dbRowQuery; // SELECT for the exact row
        boolean header;
        boolean dbSchema; // 3.367 persistable schema

        String haystack() {
            return title + "\n" + detail + "\n"
                    + (className == null ? "" : className)
                    + "\n" + (member == null ? "" : member)
                    + "\n" + (dexName == null ? "" : dexName)
                    + "\n" + (dbTable == null ? "" : dbTable);
        }
    }

    private static final String[] GROUPS = {
            "Classes", "Methods", "Calls", "Fields",
            "Resources", "Strings", "Manifest",
            "Activities", "Services", "Receivers",
            "Providers", "Database"};
    // 3.367: Calls rows live in the index database;
    // only this many are held in memory for browsing,
    // FTS search reaches every saved call.
    private static final int CALL_MEM_CAP_367 = 60000;

    private static final int DISPLAY_CAP = 500;
    private static final int DB_ROW_CAP_PER_DB = 20000;
    private static final int DB_ROW_CAP_TOTAL = 60000;
    private static final int STRING_CAP = 2000;

    // In-memory APK index cache (DB entries excluded).
    private static volatile String memKey;
    private static volatile List<Entry> memIndex;
    private static volatile String memNote;

    // 3.347 OOM repair: a huge app's index is not
    // retained in memory forever; disk cache still
    // serves reopen. Trim evicts unconditionally.
    private static final int MEM_INDEX_CAP_347 = 120000;

    public static int memIndexSize356() {
        List<Entry> m = memIndex;
        return m == null ? 0 : m.size();
    }
    public static void clearMemCache347() {
        memKey = null;
        memIndex = null;
        memNote = null;
    }

    private static void retainMem347(String key,
                                     List<Entry> index,
                                     String note) {
        if (index != null
                && index.size() <= MEM_INDEX_CAP_347
                && HeapGuard347.pressure()
                        < HeapGuard347.WARN) {
            memKey = key;
            memIndex = immutable(index);
            memNote = note;
        } else {
            clearMemCache347();
        }
    }
    private static List<Entry> immutable(List<Entry> in) {
        return Collections.unmodifiableList(new ArrayList<>(in));
    }

    public static final class Activity344 extends Activity {

        private String pkg;
        private String label;
        private EditText search;
        private TextView status;
        private ListView list;
        private CheckBox regexBox;
        private CheckBox caseBox;
        private final Map<String, CheckBox> filters =
                new LinkedHashMap<>();
        // 3.353 decompiler main tree: collapsible
        // sections + sort toggle, lazy display cap.
        private final java.util.Set<String> collapsed353 =
                new java.util.HashSet<>();
        private CheckBox sortBox353;
        private volatile List<Entry> index = Collections.emptyList();
        private volatile List<Entry> shown = Collections.emptyList();
        private final Handler searchHandler =
                new Handler(Looper.getMainLooper());
        private final Runnable debouncedRefresh = this::refresh;
        private void scheduleRefresh() {
            searchHandler.removeCallbacks(debouncedRefresh);
            searchHandler.postDelayed(debouncedRefresh, 180);
        }
        private String indexNote = "Indexing…";
        private volatile TreeIndex367.Identity identity367;
        private boolean indexing = true;
        private boolean destroyed;

        @Override
        protected void onCreate(Bundle saved) {
            super.onCreate(saved);
            pkg = getIntent().getStringExtra(
                    "control.resedit_pkg");
            label = getIntent().getStringExtra(
                    "control.resedit_label");
            if (pkg == null) pkg = "";
            if (label == null || label.isEmpty()) label = pkg;
            setTitle("Decompiler tree · " + label);

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (12 * getResources()
                    .getDisplayMetrics().density);
            root.setPadding(pad, pad, pad, pad);

            TextView title = new TextView(this);
            title.setText("Decompiler tree — methods/classes/resources/calls/receivers/databases · " + label);
            title.setTextSize(19);
            root.addView(title);
            status = new TextView(this);
            status.setText("Indexing classes, methods, "
                    + "fields, resources, strings, manifest "
                    + "and databases…");
            root.addView(status);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            search = new EditText(this);
            search.setHint("Search classes, methods, fields, "
                    + "resources, strings, manifest, "
                    + "database tables/rows/values…");
            String initial = getIntent().getStringExtra(
                    "control.search_query");
            if (initial != null) search.setText(initial);
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(
                        CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(
                        CharSequence s, int a, int b, int c) {
                    scheduleRefresh();
                }
                @Override public void afterTextChanged(
                        Editable s) {}
            });
            row.addView(search, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f));
            Button go = new Button(this);
            go.setText("Search");
            go.setOnClickListener(v -> refresh());
            row.addView(go);
            Button reindex = new Button(this);
            reindex.setText("Re-index");
            reindex.setOnClickListener(v -> startIndex(true));
            row.addView(reindex);
            Button deleteIndex = new Button(this);
            deleteIndex.setText("Delete index");
            deleteIndex.setOnClickListener(v -> {
                new Thread(() -> {
                    TreeIndex367.deleteIndex(this, pkg);
                    clearMemCache347();
                    runOnUiThread(() -> {
                        if (!destroyed) {
                            status.setText(
                                    "Saved index deleted"
                                    + " — reopen or"
                                    + " Re-index to"
                                    + " rebuild it.");
                        }
                    });
                }, "control-tree-index-delete").start();
            });
            row.addView(deleteIndex);
            root.addView(row);

            LinearLayout filterRow = new LinearLayout(this);
            filterRow.setOrientation(LinearLayout.HORIZONTAL);
            for (String g : GROUPS) {
                CheckBox box = new CheckBox(this);
                box.setText(g);
                box.setChecked(true);
                box.setOnCheckedChangeListener(
                        (b, checked) -> scheduleRefresh());
                filters.put(g, box);
                filterRow.addView(box);
            }
            regexBox = new CheckBox(this);
            regexBox.setText("Regex");
            regexBox.setOnCheckedChangeListener(
                    (b, checked) -> scheduleRefresh());
            filterRow.addView(regexBox);
            sortBox353 = new CheckBox(this);
            sortBox353.setText("Sort A-Z");
            sortBox353.setChecked(true);
            sortBox353.setOnCheckedChangeListener(
                    (b, checked) -> scheduleRefresh());
            filterRow.addView(sortBox353);
            caseBox = new CheckBox(this);
            caseBox.setText("Case");
            caseBox.setOnCheckedChangeListener(
                    (b, checked) -> scheduleRefresh());
            filterRow.addView(caseBox);
            HorizontalScrollView scroll =
                    new HorizontalScrollView(this);
            scroll.addView(filterRow);
            root.addView(scroll);

            list = new ListView(this);
            list.setOnItemClickListener(
                    (parent, view, pos, id) -> {
                        List<Entry> rows = shown;
                        if (pos < 0 || pos >= rows.size()) {
                            return;
                        }
                        Entry e = rows.get(pos);
                        if (e.header) {
                            if (!collapsed353.remove(
                                    e.group)) {
                                collapsed353.add(e.group);
                            }
                            refresh();
                        } else {
                            open(e);
                        }
                    });
            list.setOnItemLongClickListener(
                    (parent, view, pos, id) -> {
                        List<Entry> rows = shown;
                        if (pos < 0 || pos >= rows.size()) {
                            return false;
                        }
                        Entry e = rows.get(pos);
                        if (!e.header) longPressMenu(e);
                        return true;
                    });
            root.addView(list, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0, 1f));
            setContentView(root);
            startIndex(false);
        }

        @Override
        protected void onDestroy() {
            destroyed = true;
            searchHandler.removeCallbacks(debouncedRefresh);
            super.onDestroy();
        }

        private void progress(String text) {
            runOnUiThread(() -> {
                if (!destroyed) status.setText(text);
            });
        }

        private void startIndex(boolean force) {
            indexing = true;
            status.setText("Indexing…");
            new Thread(() -> {
                List<Entry> all = new ArrayList<>();
                String note;
                try {
                    note = buildIndex(all, force);
                } catch (Throwable t) {
                    note = "Index failed: " + t;
                }
                final String done = note;
                final List<Entry> published = immutable(all);
                runOnUiThread(() -> {
                    if (destroyed) return;
                    index = published;
                    indexNote = done;
                    indexing = false;
                    refresh();
                });
            }, "control-decompiler-search").start();
        }

        // ---- indexing ----

        private String buildIndex(List<Entry> out,
                                  boolean force)
                throws Exception {
            // 3.367: persistent SQLite tree index keyed
            // by package + version + APK SHA-256.
            // Unchanged APK files load saved entries;
            // only a changed base/split reindexes.
            TreeIndex367.Identity id =
                    TreeIndex367.identity(this, pkg);
            identity367 = id;
            String memKey367 = id.pkg + "|" + id.apkHash;
            List<Entry> apkIndex = null;
            String apkNote = null;
            if (!force && memKey367.equals(memKey)
                    && memIndex != null) {
                apkIndex = new ArrayList<>(memIndex);
                apkNote = memNote + " (memory cache)";
            } else {
                apkIndex = new ArrayList<>();
                int saved = 0;
                int rebuilt = 0;
                for (TreeIndex367.ApkId apk : id.apks) {
                    List<Entry> perApk = force ? null
                            : TreeIndex367.loadApkEntries(
                                    this, id, apk,
                                    CALL_MEM_CAP_367);
                    if (perApk != null) {
                        saved++;
                    } else {
                        progress("Indexing "
                                + new File(apk.path)
                                        .getName()
                                + " (changed/new)…");
                        perApk = new ArrayList<>();
                        indexOneApk(id, apk, perApk);
                        TreeIndex367.saveApkEntries(
                                this, id, apk, perApk);
                        rebuilt++;
                    }
                    apkIndex.addAll(perApk);
                }
                apkNote = apkIndex.size()
                        + " APK entries (saved index: "
                        + saved + " apk loaded, "
                        + rebuilt + " reindexed)";
                retainMem347(memKey367, apkIndex, apkNote);
            }
            out.addAll(apkIndex);
            // Database schema persists; row values are
            // live-only and never written to the index.
            List<Entry> schema = force ? null
                    : TreeIndex367.loadDbSchema(this, id);
            progress("Indexing databases…");
            String dbNote = indexDatabases(out,
                    schema == null);
            if (schema != null) {
                out.addAll(schema);
                dbNote += " · schema from saved index";
            } else {
                List<Entry> freshSchema =
                        new ArrayList<>();
                for (Entry e : out) {
                    if (e.dbSchema) freshSchema.add(e);
                }
                if (!freshSchema.isEmpty()) {
                    TreeIndex367.saveDbSchema(
                            this, id, freshSchema);
                }
            }
            return apkNote + " · " + dbNote + " · "
                    + TreeIndex367.status(this, pkg);
        }

        private void indexOneApk(
                TreeIndex367.Identity id,
                TreeIndex367.ApkId apkId,
                List<Entry> out) {
            String apk = apkId.path;
            try (ZipFile zip = new ZipFile(apk)) {
                Enumeration<? extends ZipEntry> en =
                        zip.entries();
                while (en.hasMoreElements()) {
                    ZipEntry entry = en.nextElement();
                    String name = entry.getName();
                    if (entry.isDirectory()) continue;
                    if (name.matches("classes\\d*\\.dex")) {
                        progress("Indexing " + name
                                + " (" + out.size()
                                + " entries so far)…");
                        DexFile dex = DexFile.parse(
                                readAll(zip, entry));
                        TreeIndex367.CallSink sink =
                                new TreeIndex367.CallSink(
                                        this, id, apk,
                                        name);
                        try {
                            indexDex(dex, apk, name, out,
                                    sink);
                        } finally {
                            sink.commit();
                        }
                    } else if (name.equals(
                            "resources.arsc")) {
                        indexArsc(readAll(zip, entry),
                                apk, out);
                    } else if (name.equals(
                            "AndroidManifest.xml")) {
                        indexManifest(readAll(zip, entry),
                                apk, out);
                    } else if (name.startsWith("res/")
                            || name.startsWith("assets/")) {
                        Entry e = new Entry();
                        e.group = "Resources";
                        e.title = name;
                        e.detail = resourceKind(name)
                                + " · " + entry.getSize()
                                + " bytes · "
                                + new File(apk).getName();
                        e.apkPath = apk;
                        e.resMode = "files";
                        e.resQuery = name;
                        out.add(e);
                    }
                }
            } catch (Throwable t) {
                Entry e = new Entry();
                e.group = "Resources";
                e.title = "Could not index "
                        + new File(apk).getName();
                e.detail = String.valueOf(t);
                out.add(e);
            }
        }

        private static String resourceKind(String name) {
            if (name.startsWith("res/layout")) return "layout";
            if (name.startsWith("res/drawable")
                    || name.startsWith("res/mipmap")) {
                return "drawable";
            }
            if (name.startsWith("res/values")) return "values";
            if (name.startsWith("res/xml")) return "xml";
            if (name.startsWith("res/raw")) return "raw";
            if (name.startsWith("assets/")) return "asset";
            return "resource file";
        }

        private int indexDex(DexFile dex, String apk,
                             String dexName, List<Entry> out,
                             TreeIndex367.CallSink sink) {
            // Strings first (capped length, printable only).
            for (int i = 0; i < dex.stringCount; i++) {
                String value;
                try {
                    value = dex.stringAt(i);
                } catch (Throwable t) {
                    continue;
                }
                if (value == null || value.length() < 2
                        || value.length() > STRING_CAP
                        || !printable(value)) {
                    continue;
                }
                Entry e = new Entry();
                e.group = "Strings";
                e.title = value;
                e.detail = dexName + " string #" + i;
                e.apkPath = apk;
                e.dexName = dexName;
                out.add(e);
            }
            int classes = 0;
            for (int i = 0; i < dex.classCount; i++) {
                DexFile.ClassInfo cls;
                try {
                    cls = dex.classInfo(i);
                } catch (Throwable t) {
                    continue;
                }
                classes++;
                Entry ce = new Entry();
                ce.group = "Classes";
                ce.title = cls.name;
                ce.detail = DexFile.accessString(
                        cls.accessFlags) + " class"
                        + (cls.superclass == null ? ""
                        : " extends " + cls.superclass)
                        + (cls.interfaces.isEmpty() ? ""
                        : " implements " + cls.interfaces)
                        + " · " + dexName;
                ce.apkPath = apk;
                ce.dexName = dexName;
                ce.className = cls.name;
                out.add(ce);
                for (DexFile.FieldInfo f : cls.fields) {
                    Entry e = new Entry();
                    e.group = "Fields";
                    e.title = cls.name + "#" + f.name;
                    e.detail = DexFile.accessString(
                            f.accessFlags)
                            + (f.isStatic ? " static" : "")
                            + " " + f.type + " " + f.name
                            + (f.staticValue == null ? ""
                            : " = " + f.staticValue)
                            + " · " + dexName;
                    e.apkPath = apk;
                    e.dexName = dexName;
                    e.className = cls.name;
                    e.member = f.name;
                    out.add(e);
                }
                for (DexFile.MethodInfo m : cls.methods) {
                    Entry e = new Entry();
                    e.group = "Methods";
                    e.title = cls.name + "#" + m.name + m.proto;
                    e.detail = DexFile.accessString(
                            m.accessFlags) + " " + m.name
                            + m.proto
                            + (m.codeOff == 0 ? " · no code"
                            : " · code @" + m.codeOff)
                            + " · " + dexName;
                    e.apkPath = apk;
                    e.dexName = dexName;
                    e.className = cls.name;
                    e.member = m.name + m.proto;
                    out.add(e);
                    // 3.367: every invoke site streams
                    // into the saved calls index.
                    if (sink != null && m.codeOff != 0) {
                        try {
                            for (DexFile.Insn insn
                                    : dex.instructions(m)) {
                                if (!DexFile.isInvoke(
                                        insn.opcode)) {
                                    continue;
                                }
                                String[] parts = dex
                                        .methodRefParts(dex
                                                .insnRefIndex(
                                                        insn));
                                sink.add(cls.name,
                                        m.name + m.proto,
                                        parts[0] + "->"
                                                + parts[1]
                                                + parts[2],
                                        DexFile.opcodeName(
                                                insn.opcode),
                                        insn.codeUnitOff);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
            return classes;
        }

        private static boolean printable(String s) {
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c < 0x20 && c != '\n' && c != '\t') {
                    return false;
                }
            }
            return true;
        }

        private void indexArsc(byte[] bytes, String apk,
                               List<Entry> out) {
            try {
                Arsc arsc = Arsc.parse(bytes);
                for (Arsc.Entry r : arsc.entries()) {
                    Entry e = new Entry();
                    e.group = "Resources";
                    e.title = r.typeName + "/" + r.key;
                    e.detail = String.format("0x%08x", r.id)
                            + " · " + r.configDescription
                            + " · " + r.typeNameOfValue()
                            + " = " + r.displayValue
                            + " · " + new File(apk).getName();
                    e.apkPath = apk;
                    e.resMode = "values";
                    e.resQuery = r.typeName + "/" + r.key;
                    out.add(e);
                }
            } catch (Throwable t) {
                Entry e = new Entry();
                e.group = "Resources";
                e.title = "resources.arsc (parse failed)";
                e.detail = String.valueOf(t);
                e.apkPath = apk;
                e.resMode = "values";
                e.resQuery = "";
                out.add(e);
            }
        }

        private void indexManifest(byte[] bytes, String apk,
                                   List<Entry> out) {
            try {
                BinXml manifest = BinXml.parse(bytes);
                if (manifest == null
                        || manifest.root() == null) {
                    return;
                }
                indexElement(manifest.root(), apk, out, "");
            } catch (Throwable ignored) {
            }
        }

        private void indexElement(BinXml.Element el,
                                  String apk, List<Entry> out,
                                  String path) {
            String name = el.androidAttrString("name");
            StringBuilder attrs = new StringBuilder();
            for (BinXml.Attr attr : BinXml.sortedAttrs(el)) {
                if (attrs.length() > 0) attrs.append(" · ");
                attrs.append(attr.name).append("=")
                        .append(attr.displayValue());
                if (attrs.length() > 600) break;
            }
            Entry e = new Entry();
            e.group = "Manifest";
            e.title = "<" + el.name + ">"
                    + (name == null ? "" : " " + name);
            e.detail = (path.isEmpty() ? "" : path + " › ")
                    + attrs + " · "
                    + new File(apk).getName();
            e.apkPath = apk;
            boolean component = el.name.equals("activity")
                    || el.name.equals("activity-alias")
                    || el.name.equals("service")
                    || el.name.equals("receiver")
                    || el.name.equals("provider");
            e.resMode = component ? "activities" : "files";
            e.resQuery = component && name != null
                    ? name : "AndroidManifest.xml";
            e.className = component ? name : null;
            out.add(e);
            String section367 =
                    el.name.equals("activity")
                            || el.name.equals(
                                    "activity-alias")
                            ? "Activities"
                            : el.name.equals("service")
                                    ? "Services"
                                    : el.name.equals(
                                            "receiver")
                                            ? "Receivers"
                                            : el.name.equals(
                                                    "provider")
                                                    ? "Providers"
                                                    : null;
            if (section367 != null) {
                // 3.367: components are their own
                // searchable sections in the tree
                // index; tap opens the explorer.
                Entry r = new Entry();
                r.group = section367;
                r.title = name == null
                        ? "<" + el.name + ">" : name;
                r.detail = e.detail;
                r.apkPath = apk;
                r.resMode = "activities";
                r.resQuery = name;
                r.className = name;
                out.add(r);
            }
            String childPath = path.isEmpty() ? el.name
                    : path + " › " + el.name;
            for (BinXml.Element child : el.childElements()) {
                indexElement(child, apk, out, childPath);
            }
        }

        // ---- databases ----

        private static final class DbSource {
            String displayName;
            String rel;      // databases/<name> or null
            String path;     // readable copy path
            String origin;   // run-as / helper / backup
        }

        private String indexDatabases(List<Entry> out,
                                  boolean includeSchema) {
            List<DbSource> sources = new ArrayList<>();
            List<String> notes = new ArrayList<>();
            // Debuggable / helper road: run-as copy-out.
            try {
                if (!PrivilegedHelperClient.isRunning()) {
                    PrivilegedHelperClient.start(this);
                }
                PrivilegedHelperClient.Result list =
                        PrivilegedHelperClient.runAsList(
                                pkg, "databases");
                if (list.ok) {
                    for (String name : parseDbNames(
                            list.message)) {
                        progress("Copying database " + name
                                + "…");
                        PrivilegedHelperClient.Result read =
                                PrivilegedHelperClient.runAsRead(
                                        pkg, "databases/"
                                                + name);
                        if (read.ok && read.message != null
                                && new File(read.message.trim())
                                        .isFile()) {
                            DbSource s = new DbSource();
                            s.displayName = name;
                            s.rel = "databases/" + name;
                            s.path = read.message.trim();
                            s.origin = "run-as copy";
                            sources.add(s);
                        } else {
                            notes.add(name + " copy-out failed: "
                                    + read.message);
                        }
                    }
                    if (sources.isEmpty()) {
                        notes.add("no databases in "
                                + "databases/");
                    }
                } else {
                    notes.add("run-as databases unavailable ("
                            + trimNote(list.message) + ")");
                }
            } catch (Throwable t) {
                notes.add("database helper road failed: " + t);
            }
            // Readable backups / external data.
            for (File f : backupDbFiles()) {
                DbSource s = new DbSource();
                s.displayName = f.getName();
                s.path = f.getAbsolutePath();
                s.origin = "backup " + f.getParent();
                sources.add(s);
            }
            int rows = 0;
            boolean capped = false;
            for (DbSource s : sources) {
                progress("Indexing database "
                        + s.displayName + "…");
                int[] result = indexDatabase(s, out,
                        DB_ROW_CAP_TOTAL - rows,
                        includeSchema);
                rows += result[0];
                if (result[1] > 0) capped = true;
                if (rows >= DB_ROW_CAP_TOTAL) {
                    capped = true;
                    break;
                }
            }
            StringBuilder note = new StringBuilder();
            note.append(sources.size()).append(" database(s), ")
                    .append(rows).append(" rows indexed");
            if (capped) {
                note.append(" (row cap ")
                        .append(DB_ROW_CAP_PER_DB)
                        .append("/db, ")
                        .append(DB_ROW_CAP_TOTAL)
                        .append(" total — refine by table "
                                + "in the viewer)");
            }
            for (String n : notes) {
                note.append(" · ").append(n);
            }
            return note.toString();
        }

        private static String trimNote(String s) {
            if (s == null) return "";
            s = s.replace('\n', ' ').trim();
            return s.length() > 160
                    ? s.substring(0, 160) + "…" : s;
        }

        private static List<String> parseDbNames(
                String listing) {
            List<String> names = new ArrayList<>();
            if (listing == null) return names;
            for (String line : listing.split("\n")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                // ls -l style: last token is the name.
                String[] parts = trimmed.split("\\s+");
                String name = parts[parts.length - 1];
                if (name.endsWith("-wal")
                        || name.endsWith("-shm")
                        || name.endsWith("-journal")
                        || trimmed.startsWith("d")) {
                    continue;
                }
                if (!names.contains(name)) names.add(name);
            }
            return names;
        }

        private List<File> backupDbFiles() {
            List<File> found = new ArrayList<>();
            List<File> roots = new ArrayList<>();
            try {
                File downloads = Environment
                        .getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS);
                roots.add(new File(downloads,
                        "Control Repack/" + pkg
                                + "-external-data"));
                roots.add(new File(downloads,
                        "Control Repack"));
            } catch (Throwable ignored) {
            }
            try {
                roots.add(new File(Environment
                        .getExternalStorageDirectory(),
                        "Android/data/" + pkg));
            } catch (Throwable ignored) {
            }
            Set<String> seen = new HashSet<>();
            for (File root : roots) {
                collectDbFiles(root, 0, found, seen);
                if (found.size() >= 50) break;
            }
            return found;
        }

        private void collectDbFiles(File dir, int depth,
                                    List<File> found,
                                    Set<String> seen) {
            if (dir == null || depth > 4
                    || found.size() >= 50
                    || !dir.isDirectory()) {
                return;
            }
            File[] children = dir.listFiles();
            if (children == null) return;
            for (File child : children) {
                if (child.isDirectory()) {
                    // Only descend into this app's folders
                    // under the shared Repack dir.
                    if (depth == 0
                            && dir.getName().equals(
                                    "Control Repack")
                            && !child.getName().contains(pkg)) {
                        continue;
                    }
                    collectDbFiles(child, depth + 1, found,
                            seen);
                } else {
                    String lower = child.getName()
                            .toLowerCase(Locale.US);
                    if ((lower.endsWith(".db")
                            || lower.endsWith(".sqlite")
                            || lower.endsWith(".sqlite3"))
                            && seen.add(child
                                    .getAbsolutePath())) {
                        found.add(child);
                    }
                }
            }
        }

        /** Returns {rowsIndexed, cappedFlag}. */
        private int[] indexDatabase(DbSource source,
                                    List<Entry> out,
                                    int budget,
                                    boolean includeSchema) {
            int rows = 0;
            int capped = 0;
            SQLiteDatabase db = null;
            try {
                db = SQLiteDatabase.openDatabase(source.path,
                        null, SQLiteDatabase.OPEN_READONLY);
                Entry dbEntry = new Entry();
                dbEntry.group = "Database";
                dbEntry.title = source.displayName;
                dbEntry.detail = "database · " + source.origin
                        + " · " + source.path;
                dbEntry.dbPath = source.path;
                dbEntry.dbRel = source.rel;
                dbEntry.dbSchema = true;
                if (includeSchema) out.add(dbEntry);
                List<String[]> tables = new ArrayList<>();
                try (Cursor c = db.rawQuery(
                        "SELECT type, name, sql FROM "
                                + "sqlite_master WHERE type IN "
                                + "('table','view','index',"
                                + "'trigger') ORDER BY type, "
                                + "name", null)) {
                    while (c.moveToNext()) {
                        tables.add(new String[]{
                                c.getString(0), c.getString(1),
                                c.getString(2)});
                    }
                }
                for (String[] table : tables) {
                    String type = table[0];
                    String name = table[1];
                    Entry te = new Entry();
                    te.group = "Database";
                    te.title = source.displayName + " · "
                            + name;
                    te.detail = type + " · "
                            + (table[2] == null ? ""
                            : table[2]) + " · "
                            + source.origin;
                    te.dbPath = source.path;
                    te.dbRel = source.rel;
                    te.dbTable = name;
                    te.dbSchema = true;
                    if (includeSchema) out.add(te);
                    if (!type.equals("table")
                            && !type.equals("view")) {
                        continue;
                    }
                    List<String> columns = new ArrayList<>();
                    try (Cursor c = db.rawQuery(
                            "PRAGMA table_info("
                                    + quoteIdent(name) + ")",
                            null)) {
                        while (c.moveToNext()) {
                            String col = c.getString(1);
                            columns.add(col);
                            Entry ce = new Entry();
                            ce.group = "Database";
                            ce.title = source.displayName
                                    + " · " + name + "."
                                    + col;
                            ce.detail = "column · "
                                    + c.getString(2)
                                    + (c.getInt(5) > 0
                                    ? " · PK" : "")
                                    + (c.getInt(3) > 0
                                    ? " · NOT NULL" : "")
                                    + " · " + source.origin;
                            ce.dbPath = source.path;
                            ce.dbRel = source.rel;
                            ce.dbTable = name;
                            ce.dbSchema = true;
                            if (includeSchema) out.add(ce);
                        }
                    } catch (Throwable ignored) {
                    }
                    int limit = Math.min(DB_ROW_CAP_PER_DB,
                            budget - rows);
                    if (limit <= 0) {
                        capped = 1;
                        continue;
                    }
                    try (Cursor c = db.rawQuery(
                            "SELECT rowid, * FROM "
                                    + quoteIdent(name)
                                    + " LIMIT " + (limit + 1),
                            null)) {
                        String[] cols = c.getColumnNames();
                        while (c.moveToNext()) {
                            if (rows >= budget
                                    || rows >= DB_ROW_CAP_PER_DB) {
                                capped = 1;
                                break;
                            }
                            long rowid = -1;
                            try {
                                rowid = c.getLong(0);
                            } catch (Throwable ignored) {
                            }
                            StringBuilder values =
                                    new StringBuilder();
                            for (int i = 1; i < cols.length;
                                    i++) {
                                if (values.length() > 0) {
                                    values.append(" · ");
                                }
                                values.append(cols[i])
                                        .append("=")
                                        .append(cellText(c, i));
                                if (values.length() > 1000) {
                                    break;
                                }
                            }
                            Entry re = new Entry();
                            re.group = "Database";
                            re.title = source.displayName
                                    + " · " + name + " row "
                                    + rowid;
                            re.detail = values.toString()
                                    + " · " + source.origin;
                            re.dbPath = source.path;
                            re.dbRel = source.rel;
                            re.dbTable = name;
                            re.dbRowQuery = "SELECT * FROM "
                                    + quoteIdent(name)
                                    + " WHERE rowid = "
                                    + rowid;
                            out.add(re);
                            rows++;
                        }
                    } catch (Throwable t) {
                        // Views / WITHOUT ROWID tables.
                        try (Cursor c = db.rawQuery(
                                "SELECT * FROM "
                                        + quoteIdent(name)
                                        + " LIMIT " + limit,
                                null)) {
                            String[] cols = c.getColumnNames();
                            int n = 0;
                            while (c.moveToNext()) {
                                StringBuilder values =
                                        new StringBuilder();
                                for (int i = 0;
                                        i < cols.length; i++) {
                                    if (values.length() > 0) {
                                        values.append(" · ");
                                    }
                                    values.append(cols[i])
                                            .append("=")
                                            .append(cellText(c, i));
                                    if (values.length()
                                            > 1000) {
                                        break;
                                    }
                                }
                                Entry re = new Entry();
                                re.group = "Database";
                                re.title = source.displayName
                                        + " · " + name
                                        + " row " + (++n);
                                re.detail = values.toString()
                                        + " · " + source.origin;
                                re.dbPath = source.path;
                                re.dbRel = source.rel;
                                re.dbTable = name;
                                out.add(re);
                                rows++;
                                if (rows >= budget) {
                                    capped = 1;
                                    break;
                                }
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                }
            } catch (Throwable t) {
                Entry e = new Entry();
                e.group = "Database";
                e.title = source.displayName
                        + " (could not open)";
                e.detail = String.valueOf(t) + " · "
                        + source.origin + " · " + source.path;
                e.dbPath = source.path;
                e.dbRel = source.rel;
                out.add(e);
            } finally {
                if (db != null) {
                    try {
                        db.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
            return new int[]{rows, capped};
        }

        private static String cellText(Cursor c, int i) {
            try {
                int type = c.getType(i);
                if (type == Cursor.FIELD_TYPE_NULL) {
                    return "NULL";
                }
                if (type == Cursor.FIELD_TYPE_BLOB) {
                    byte[] blob = c.getBlob(i);
                    return "<blob " + (blob == null ? 0
                            : blob.length) + " bytes>";
                }
                String value = c.getString(i);
                if (value == null) return "NULL";
                return value.length() > 300
                        ? value.substring(0, 300) + "…"
                        : value;
            } catch (Throwable t) {
                return "?";
            }
        }

        private static String quoteIdent(String name) {
            return "\"" + name.replace("\"", "\"\"") + "\"";
        }

        private static byte[] readAll(ZipFile zip,
                                      ZipEntry entry)
                throws Exception {
            try (InputStream in = zip.getInputStream(entry)) {
                java.io.ByteArrayOutputStream out =
                        new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            }
        }

        // ---- search / display ----

        private void refresh() {
            if (indexing || destroyed) return;
            String query = search.getText().toString().trim();
            boolean regex = regexBox.isChecked();
            boolean caseSensitive = caseBox.isChecked();
            Pattern pattern = null;
            if (regex && !query.isEmpty()) {
                try {
                    pattern = Pattern.compile(query,
                            caseSensitive ? 0
                                    : Pattern.CASE_INSENSITIVE);
                } catch (PatternSyntaxException e) {
                    status.setText("Regex error: "
                            + e.getDescription());
                    return;
                }
            }
            String needle = caseSensitive ? query
                    : query.toLowerCase(Locale.US);
            Map<String, List<Entry>> grouped =
                    new LinkedHashMap<>();
            for (String g : GROUPS) {
                grouped.put(g, new ArrayList<>());
            }
            int total = 0;
            List<Entry> source = new ArrayList<>(index);
            // 3.367: plain-word search runs against the
            // saved FTS index (reaches every call, not
            // just the in-memory cap); live database
            // row entries merge in from memory. Regex /
            // case-sensitive keep the in-memory scan.
            if (!query.isEmpty() && !regex
                    && !caseSensitive
                    && identity367 != null) {
                List<Entry> hits = TreeIndex367.search(
                        this, identity367, query, 4000);
                if (hits != null) {
                    List<Entry> merged =
                            new ArrayList<>(hits);
                    for (Entry e : index) {
                        if ("Database".equals(e.group)
                                && !e.dbSchema
                                && e.haystack()
                                        .toLowerCase(
                                                Locale.US)
                                        .contains(needle)) {
                            merged.add(e);
                        }
                    }
                    source = merged;
                }
            }
            for (Entry e : source) {
                CheckBox filter = filters.get(e.group);
                if (filter != null && !filter.isChecked()) {
                    continue;
                }
                if (!query.isEmpty()) {
                    String hay = e.haystack();
                    boolean match = pattern != null
                            ? pattern.matcher(hay).find()
                            : (caseSensitive ? hay
                            : hay.toLowerCase(Locale.US))
                                    .contains(needle);
                    if (!match) continue;
                }
                total++;
                List<Entry> bucket = grouped.get(e.group);
                if (bucket != null
                        && bucket.size() < DISPLAY_CAP) {
                    bucket.add(e);
                }
            }
            List<Entry> newShown = new ArrayList<>();
            List<String> rows = new ArrayList<>();
            int displayed = 0;
            for (String g : GROUPS) {
                List<Entry> bucket = grouped.get(g);
                if (bucket == null || bucket.isEmpty()) {
                    continue;
                }
                if (sortBox353 != null
                        && sortBox353.isChecked()) {
                    bucket.sort((x, y) -> x.title
                            .compareToIgnoreCase(
                                    y.title));
                }
                Entry header = new Entry();
                header.header = true;
                header.group = g;
                header.title = g;
                newShown.add(header);
                boolean collapsed =
                        collapsed353.contains(g);
                rows.add((collapsed ? "▸ " : "▾ ")
                        + g + " (" + bucket.size()
                        + (bucket.size() >= DISPLAY_CAP
                        ? "+ shown, refine search" : "")
                        + ") — tap to "
                        + (collapsed ? "expand"
                                : "collapse"));
                if (collapsed) continue;
                for (Entry e : bucket) {
                    newShown.add(e);
                    rows.add(e.title + "\n" + e.detail);
                    displayed++;
                }
            }
            shown = immutable(newShown);
            status.setText(indexNote + "\n" + total
                    + " match" + (total == 1 ? "" : "es")
                    + (total > displayed
                    ? " (showing " + displayed
                    + ", refine search)" : "")
                    + " · tap opens exact location · "
                    + "long-press actions");
            list.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1,
                    rows));
        }


        // ---- long-press actions (Tim) ----

        private void longPressMenu(Entry e) {
            List<String> labels = new ArrayList<>();
            List<Runnable> actions = new ArrayList<>();
            labels.add("Open exact location");
            actions.add(() -> open(e));
            if (e.group.equals("Resources")
                    || e.group.equals("Manifest")
                    || e.group.equals("Database")
                    || e.group.equals("Fields")
                    || e.group.equals("Strings")) {
                labels.add(e.group.equals("Database")
                        ? "Edit value / row"
                        : "Edit value");
                actions.add(() -> open(e));
            }
            if (e.group.equals("Methods")
                    && e.className != null
                    && e.member != null) {
                labels.add("Call method via inject helper");
                actions.add(() -> confirmCall(e));
                labels.add("Find function");
                actions.add(() -> {
                    search.setText(e.member);
                    refresh();
                });
            }
            if (e.group.equals("Fields")
                    && e.className != null) {
                labels.add("Get / set field via inject helper");
                actions.add(() -> openInject(e));
            }
            labels.add("Discover runtime (inject helper)");
            actions.add(() -> openInject(e));
            labels.add("Find references / callers / callees");
            actions.add(() -> findReferences(e));
            if (e.className != null
                    && (e.group.equals("Classes")
                    || e.group.equals("Manifest"))) {
                labels.add("Launch activity as app");
                actions.add(() -> confirmLaunch(e));
            }
            labels.add("App Monitor / log");
            actions.add(() -> startActivity(
                    AppMonitor341.intent(this, pkg, label)));
            labels.add("Copy");
            actions.add(() -> copy(e.title + "\n" + e.detail));
            new AlertDialog.Builder(this)
                    .setTitle(e.title)
                    .setItems(labels.toArray(new String[0]),
                            (d, which) -> actions.get(which)
                                    .run())
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private void openInject(Entry e) {
            Intent i = new Intent(this,
                    InjectBridgeActivity.class);
            i.putExtra("control.resedit_pkg", pkg);
            i.putExtra("control.resedit_label", label);
            i.putExtra("control.inject_class", e.className);
            String member = e.member == null ? "" : e.member;
            int paren = member.indexOf('(');
            i.putExtra("control.inject_method",
                    paren > 0 ? member.substring(0, paren)
                            : member);
            i.putExtra("control.inject_static",
                    e.detail != null
                            && e.detail.contains(" static "));
            startActivity(i);
        }

        private void confirmCall(Entry e) {
            new AlertDialog.Builder(this)
                    .setTitle("Call method?")
                    .setMessage(e.title + "\n\nRuns inside "
                            + "the debuggable copy via the "
                            + "inject helper and may change "
                            + "app state. Arguments are set "
                            + "on the inject screen.")
                    .setPositiveButton("Open inject helper",
                            (d, w) -> openInject(e))
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private void confirmLaunch(Entry e) {
            new AlertDialog.Builder(this)
                    .setTitle("Launch activity?")
                    .setMessage(e.className + "\n\nStarts "
                            + "this component in " + pkg
                            + "; it may change app state.")
                    .setPositiveButton("Launch", (d, w) -> {
                        try {
                            Intent i = new Intent();
                            i.setClassName(pkg, e.className);
                            i.addFlags(Intent
                                    .FLAG_ACTIVITY_NEW_TASK);
                            startActivity(i);
                        } catch (Throwable t) {
                            Toast.makeText(this,
                                    "Launch failed: " + t,
                                    Toast.LENGTH_LONG).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private static final class Ref {
            String label;
            String apkPath;
            String dexName;
            String className;
            String member;
        }

        private void findReferences(Entry target) {
            status.setText("Finding references for "
                    + target.title + "…");
            new Thread(() -> {
                List<Ref> refs = new ArrayList<>();
                String note;
                try {
                    note = scanReferences(target, refs);
                } catch (Throwable t) {
                    note = "Reference scan failed: " + t;
                }
                final String done = note;
                runOnUiThread(() -> {
                    if (destroyed) return;
                    status.setText(done);
                    if (refs.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle("References")
                                .setMessage(done)
                                .setPositiveButton("Close",
                                        null)
                                .show();
                        return;
                    }
                    String[] labels = new String[refs.size()];
                    for (int i = 0; i < refs.size(); i++) {
                        labels[i] = refs.get(i).label;
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("References / callers / "
                                    + "callees (" + refs.size()
                                    + ")")
                            .setItems(labels, (d, which) -> {
                                Ref ref = refs.get(which);
                                if (ref.className == null) {
                                    copy(ref.label);
                                    return;
                                }
                                Entry e = new Entry();
                                e.group = ref.member == null
                                        ? "Classes" : "Methods";
                                e.title = ref.label;
                                e.detail = ref.dexName;
                                e.apkPath = ref.apkPath;
                                e.dexName = ref.dexName;
                                e.className = ref.className;
                                e.member = ref.member;
                                open(e);
                            })
                            .setNegativeButton("Close", null)
                            .show();
                });
            }, "control-decompiler-refs").start();
        }

        private String scanReferences(Entry target,
                                      List<Ref> refs)
                throws Exception {
            // Index-side references first (resources, DB,
            // manifest, strings mentioning the target).
            String needle = target.member != null
                    ? target.member
                    : target.className != null
                    ? target.className : target.title;
            for (Entry e : new ArrayList<>(index)) {
                if (refs.size() >= 200) break;
                if (e == target) continue;
                if (e.haystack().contains(needle)
                        && !e.group.equals("Methods")) {
                    Ref ref = new Ref();
                    ref.label = e.group + " · " + e.title;
                    ref.apkPath = e.apkPath;
                    ref.dexName = e.dexName;
                    ref.className = e.className;
                    ref.member = e.member;
                    refs.add(ref);
                }
            }
            ApplicationInfo info = getPackageManager()
                    .getApplicationInfo(pkg, 0);
            List<String> apks = new ArrayList<>();
            if (info.sourceDir != null) {
                apks.add(info.sourceDir);
            }
            if (info.splitSourceDirs != null) {
                Collections.addAll(apks, info.splitSourceDirs);
            }
            String targetMethod = null;
            String targetProto = null;
            if (target.member != null) {
                int paren = target.member.indexOf('(');
                if (paren > 0) {
                    targetMethod = target.member
                            .substring(0, paren);
                    targetProto = target.member
                            .substring(paren);
                }
            }
            for (String apk : apks) {
                try (ZipFile zip = new ZipFile(apk)) {
                    Enumeration<? extends ZipEntry> en =
                            zip.entries();
                    while (en.hasMoreElements()
                            && refs.size() < 200) {
                        ZipEntry entry = en.nextElement();
                        if (!entry.getName().matches(
                                "classes\\d*\\.dex")) {
                            continue;
                        }
                        DexFile dex = DexFile.parse(
                                readAll(zip, entry));
                        for (int i = 0;
                                i < dex.classCount
                                        && refs.size() < 200;
                                i++) {
                            DexFile.ClassInfo cls;
                            try {
                                cls = dex.classInfo(i);
                            } catch (Throwable t) {
                                continue;
                            }
                            boolean isTargetClass =
                                    cls.name.equals(
                                            target.className);
                            for (DexFile.MethodInfo m
                                    : cls.methods) {
                                if (m.codeOff == 0) continue;
                                boolean isTargetMethod =
                                        isTargetClass
                                                && targetMethod
                                                != null
                                                && m.name.equals(
                                                        targetMethod)
                                                && m.proto.equals(
                                                        targetProto);
                                List<DexFile.Insn> insns;
                                try {
                                    insns = dex.instructions(m);
                                } catch (Throwable t) {
                                    continue;
                                }
                                for (DexFile.Insn insn : insns) {
                                    if (refs.size() >= 200) {
                                        break;
                                    }
                                    if (DexFile.isInvoke(
                                            insn.opcode)) {
                                        String[] parts = dex
                                                .methodRefParts(
                                                        dex.insnRefIndex(
                                                                insn));
                                        boolean callsTarget =
                                                targetMethod != null
                                                        && parts[0]
                                                        .equals(target
                                                                .className)
                                                        && parts[1]
                                                        .equals(targetMethod)
                                                        && parts[2]
                                                        .equals(targetProto);
                                        if (callsTarget
                                                && !isTargetMethod) {
                                            Ref ref = new Ref();
                                            ref.label = "caller · "
                                                    + cls.name
                                                    + "#" + m.name
                                                    + m.proto
                                                    + " · "
                                                    + entry.getName();
                                            ref.apkPath = apk;
                                            ref.dexName =
                                                    entry.getName();
                                            ref.className =
                                                    cls.name;
                                            ref.member = m.name
                                                    + m.proto;
                                            refs.add(ref);
                                        } else if (isTargetMethod) {
                                            Ref ref = new Ref();
                                            ref.label = "callee · "
                                                    + parts[0]
                                                    + "#" + parts[1]
                                                    + parts[2];
                                            ref.apkPath = apk;
                                            ref.dexName =
                                                    entry.getName();
                                            ref.className =
                                                    parts[0];
                                            ref.member = parts[1]
                                                    + parts[2];
                                            refs.add(ref);
                                        }
                                    } else if (target.group
                                            .equals("Fields")
                                            && insn.opcode >= 0x52
                                            && insn.opcode <= 0x6d) {
                                        String[] parts = dex
                                                .fieldRefParts(
                                                        dex.insnRefIndex(
                                                                insn));
                                        if (parts[0].equals(
                                                target.className)
                                                && parts[1].equals(
                                                        target.member)) {
                                            Ref ref = new Ref();
                                            ref.label = "field ref · "
                                                    + cls.name
                                                    + "#" + m.name
                                                    + m.proto;
                                            ref.apkPath = apk;
                                            ref.dexName =
                                                    entry.getName();
                                            ref.className =
                                                    cls.name;
                                            ref.member = m.name
                                                    + m.proto;
                                            refs.add(ref);
                                        }
                                    } else if (target.group
                                            .equals("Strings")) {
                                        String value = dex
                                                .constStringValue(
                                                        insn);
                                        if (target.title.equals(
                                                value)) {
                                            Ref ref = new Ref();
                                            ref.label = "string use · "
                                                    + cls.name
                                                    + "#" + m.name
                                                    + m.proto;
                                            ref.apkPath = apk;
                                            ref.dexName =
                                                    entry.getName();
                                            ref.className =
                                                    cls.name;
                                            ref.member = m.name
                                                    + m.proto;
                                            refs.add(ref);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return refs.size() + " reference(s) for "
                    + target.title
                    + (refs.size() >= 200
                    ? " (first 200 shown)" : "");
        }

        private void open(Entry e) {
            try {
                if ((e.group.equals("Activities")
                        || e.group.equals("Services")
                        || e.group.equals("Receivers")
                        || e.group.equals("Providers"))
                        && e.className != null) {
                    String kind = e.group.equals(
                            "Activities") ? "activity"
                            : e.group.equals("Services")
                                    ? "service"
                                    : e.group.equals(
                                            "Receivers")
                                            ? "receiver"
                                            : "provider";
                    startActivity(ComponentDetail367
                            .intent(this, pkg, label,
                                    kind, e.className));
                    return;
                }
                if (e.group.equals("Database")
                        && e.dbPath != null) {
                    Intent i = new Intent(this,
                            DatabaseViewerActivity.class);
                    i.putExtra(DatabaseViewerActivity.EXTRA_PATH,
                            e.dbPath);
                    i.putExtra(DatabaseViewerActivity.EXTRA_PKG,
                            pkg);
                    if (e.dbRel != null) {
                        i.putExtra(
                                DatabaseViewerActivity.EXTRA_REL,
                                e.dbRel);
                    }
                    if (e.dbTable != null) {
                        i.putExtra(
                                DatabaseViewerActivity.EXTRA_TABLE,
                                e.dbTable);
                    }
                    if (e.dbRowQuery != null) {
                        i.putExtra(
                                DatabaseViewerActivity.EXTRA_QUERY,
                                e.dbRowQuery);
                    }
                    startActivity(i);
                    return;
                }
                if ((e.group.equals("Classes")
                        || e.group.equals("Methods")
                        || e.group.equals("Calls")
                        || e.group.equals("Fields"))
                        && e.className != null) {
                    Intent i = new Intent(this,
                            ClassEditorActivity.class);
                    i.putExtra("control.resedit_pkg", pkg);
                    i.putExtra("control.resedit_label", label);
                    if (e.apkPath != null) {
                        i.putExtra("classedit_apk", e.apkPath);
                    }
                    if (e.dexName != null) {
                        i.putExtra("classedit_dex", e.dexName);
                    }
                    i.putExtra("classedit_class", e.className);
                    if (e.member != null) {
                        i.putExtra("classedit_member",
                                e.member);
                    }
                    startActivity(i);
                    return;
                }
                if (e.group.equals("Strings")) {
                    new AlertDialog.Builder(this)
                            .setTitle("Dex string")
                            .setMessage(e.title + "\n\n"
                                    + e.detail)
                            .setPositiveButton("Copy",
                                    (d, w) -> copy(e.title))
                            .setNegativeButton("Close", null)
                            .show();
                    return;
                }
                // Resources / Manifest: prior decompiler at
                // the exact entry (mode + prefilled search).
                Intent i = new Intent(this,
                        ResourceEditorActivity.class);
                i.putExtra(ResourceEditorActivity.EXTRA_PKG, pkg);
                i.putExtra(ResourceEditorActivity.EXTRA_LABEL,
                        label);
                i.putExtra(ResourceEditorActivity.EXTRA_MODE,
                        e.resMode == null ? "values" : e.resMode);
                if (e.resQuery != null) {
                    i.putExtra(
                            ResourceEditorActivity.EXTRA_SEARCH,
                            e.resQuery);
                }
                startActivity(i);
            } catch (Throwable t) {
                Toast.makeText(this, "Open failed: " + t,
                        Toast.LENGTH_LONG).show();
            }
        }

        private void copy(String text) {
            try {
                ClipboardManager cm = (ClipboardManager)
                        getSystemService(
                                Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText(
                        "control", text));
                Toast.makeText(this, "Copied",
                        Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "Copy failed: " + t,
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
