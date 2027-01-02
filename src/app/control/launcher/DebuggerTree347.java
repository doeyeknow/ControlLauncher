package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 3.347 debugger call tree (Tim: "The debugger should
 * make a tree of the methods and functions and calls
 * and create a structure that is browsable and
 * editable").
 *
 * package > class > method/function > calls > target
 * method > its calls, lazily loaded from an immutable
 * snapshot so a large app stays responsive and typing
 * or reindexing cannot mutate the list being drawn.
 * Recursive/mutual calls are cycle leaves; unresolved
 * and external calls are leaves with full descriptor.
 * Search hits show the ancestor path; selecting one
 * expands that path; clearing search restores the
 * prior expansion, scroll and selection. Expandable
 * nodes show child counts.
 *
 * Editing distinguishes the call site (nop this
 * invoke) from the target definition (return preset
 * on the method it points to), with jump to
 * definition from a call node. Edited nodes are
 * marked dirty; original dex is backed up before the
 * first edit, undo restores prior bytes, every edit
 * is validated by re-parse + header check before it
 * is kept, and a failed edit stays in-window with
 * the original intact. Staging returns the patched
 * dex through the same result road as the class
 * editor; the Beta workflow applies it on repackage
 * and restore-original remains the way back.
 * Split-APK dexes browse but do not edit (staging
 * road is base-dex only) — refused in-window.
 */
public final class DebuggerTree347 {

    public static final String MARKER =
            "debugger-call-tree-3.347";
    public static final String MARKER_INDEX_DB =
            TreeIndex367.MARKER;
    public static final int REQUEST = 3471;

    private DebuggerTree347() {
    }

    public static Intent intent(Context ctx, String pkg,
                                String label) {
        Intent i = new Intent(ctx, Activity347.class);
        i.putExtra("control.resedit_pkg", pkg);
        i.putExtra("control.resedit_label", label);
        return i;
    }

    // ---------- snapshot model ----------

    static final class DexRef {
        String apkPath;
        String entry;
        boolean base;
    }

    static final class MethodData {
        String classDesc;
        String name;
        String proto;
        int access;
        int codeOff;
        int callCount = -1;
        int dexIdx;

        String key() {
            return classDesc + "->" + name + proto;
        }
    }

    static final class ClassData {
        String desc;
        String pkg;
        int dexIdx;
        final List<MethodData> methods = new ArrayList<>();
    }

    static final class Snapshot {
        final List<DexRef> dexes = new ArrayList<>();
        final TreeMap<String, List<ClassData>> packages =
                new TreeMap<>();
        final Map<String, ClassData> classByDesc =
                new HashMap<>();
        final Map<String, MethodData> methodByKey =
                new HashMap<>();
        int classCount;
        int methodCount;
        String note = "";
    }

    // ---------- tree node ----------

    static final int PKG = 0;
    static final int CLASS = 1;
    static final int METHOD = 2;
    static final int CALL = 3;

    static final class Node {
        int kind;
        String key;          // path identity
        String label;
        String sub = "";
        int depth;
        int childCount = -1; // -1 = leaf
        String leafReason;   // cycle/external/no-code
        // payloads
        String pkg;
        ClassData cls;
        MethodData method;   // METHOD node / call target
        MethodData caller;   // CALL node
        String callDesc;     // CALL full descriptor
        String opcodeName;
        int codeUnitOff = -1;
        List<Node> children; // lazy
        Node parent;
    }

    public static final class Activity347 extends Activity {

        private String pkg;
        private String label;
        private TextView status;
        private EditText searchBox;
        private ListView list;
        private ArrayAdapter<String> adapter;
        private volatile Snapshot snapshot;
        private volatile boolean indexing;
        private volatile TreeIndex367.Identity identity367;
        private boolean destroyed;

        private final List<Node> roots = new ArrayList<>();
        private final List<Node> visible = new ArrayList<>();
        private final Set<String> expanded = new HashSet<>();
        private final Set<String> dirtyKeys = new HashSet<>();

        // Search state: saved browsing state to restore.
        private boolean searching;
        private Set<String> savedExpanded;
        private int savedScroll;
        private int savedSelection;
        private final List<Node> searchHits =
                new ArrayList<>();
        private final List<String> searchPaths =
                new ArrayList<>();

        // Editing state: one dex dirty at a time.
        private String dirtyEntry;
        private byte[] dirtyBytes;
        private byte[] dirtyOriginal;
        private final ArrayDeque<byte[]> undoStack =
                new ArrayDeque<>();
        private final List<String> editLog =
                new ArrayList<>();

        @Override
        protected void onCreate(Bundle saved) {
            super.onCreate(saved);
            pkg = getIntent().getStringExtra(
                    "control.resedit_pkg");
            label = getIntent().getStringExtra(
                    "control.resedit_label");
            if (pkg == null) pkg = "";
            if (label == null || label.isEmpty()) {
                label = pkg;
            }
            setTitle("Call tree · " + label);

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (12 * getResources()
                    .getDisplayMetrics().density);
            root.setPadding(pad, pad, pad, pad);

            TextView title = new TextView(this);
            title.setText("Methods · functions · calls — "
                    + label);
            title.setTextSize(19);
            root.addView(title);
            status = new TextView(this);
            status.setText("Indexing packages, classes, "
                    + "methods and call counts…");
            root.addView(status);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            searchBox = new EditText(this);
            searchBox.setHint("Search class / method…");
            row.addView(searchBox,
                    new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams
                                    .WRAP_CONTENT, 1f));
            Button go = new Button(this);
            go.setText("Search");
            go.setOnClickListener(v -> runSearch());
            row.addView(go);
            Button clear = new Button(this);
            clear.setText("Clear");
            clear.setOnClickListener(v -> clearSearch());
            row.addView(clear);
            root.addView(row);

            LinearLayout row2 = new LinearLayout(this);
            row2.setOrientation(LinearLayout.HORIZONTAL);
            Button undo = new Button(this);
            undo.setText("Undo edit");
            undo.setOnClickListener(v -> undoEdit());
            row2.addView(undo);
            Button stage = new Button(this);
            stage.setText("Stage edited dex");
            stage.setOnClickListener(v -> stageEdited());
            row2.addView(stage);
            Button reindex = new Button(this);
            reindex.setText("Re-index");
            reindex.setOnClickListener(
                    v -> startIndex(true));
            row2.addView(reindex);
            Button deleteIndex = new Button(this);
            deleteIndex.setText("Delete index");
            deleteIndex.setOnClickListener(v -> {
                new Thread(() -> {
                    TreeIndex367.deleteIndex(this, pkg);
                    runOnUiThread(() -> {
                        if (!destroyed) {
                            status.setText(
                                    "Saved index deleted"
                                    + " — Re-index to"
                                    + " rebuild it.");
                        }
                    });
                }, "control-tree-index-delete").start();
            });
            row2.addView(deleteIndex);
            root.addView(row2);

            list = new ListView(this);
            adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1,
                    new ArrayList<>());
            list.setAdapter(adapter);
            list.setOnItemClickListener(
                    (parent, view, pos, id) -> onTap(pos));
            list.setOnItemLongClickListener(
                    (parent, view, pos, id) -> {
                        onLongPress(pos);
                        return true;
                    });
            root.addView(list,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams
                                    .MATCH_PARENT, 0, 1f));
            setContentView(root);
            startIndex(false);
        }

        @Override
        protected void onDestroy() {
            destroyed = true;
            super.onDestroy();
        }

        // ---------- indexing ----------

        private void startIndex(boolean force) {
            if (indexing) return;
            indexing = true;
            new Thread(() -> {
                try {
                    // 3.367: saved SQLite tree index
                    // first — no dex rescan when the
                    // APK hash still matches.
                    TreeIndex367.Identity id =
                            TreeIndex367.identity(
                                    this, pkg);
                    identity367 = id;
                    Snapshot snap = force ? null
                            : TreeIndex367.loadSnapshot(
                                    this, id);
                    if (snap == null) {
                        snap = buildSnapshot();
                        TreeIndex367.saveSnapshot(
                                this, id, snap);
                        snap.note += " · saved to index"
                                + " db (next open loads"
                                + " it, no reindex)";
                    }
                    final Snapshot snapFinal = snap;
                    runOnUiThread(() -> {
                        indexing = false;
                        if (destroyed) return;
                        snapshot = snapFinal;
                        buildRoots();
                        status.setText(snapFinal.note
                                + " · tap to expand, "
                                + "long-press to edit / "
                                + "jump / copy. "
                                + HeapGuard347
                                        .breadcrumb());
                        render();
                    });
                } catch (final Throwable t) {
                    runOnUiThread(() -> {
                        indexing = false;
                        if (destroyed) return;
                        status.setText("Index failed: "
                                + t.getMessage()
                                + " — original app "
                                + "untouched.");
                    });
                }
            }, "control-tree347-index").start();
        }

        private Snapshot buildSnapshot() throws Exception {
            ApplicationInfo info = getPackageManager()
                    .getApplicationInfo(pkg, 0);
            List<String> apks = new ArrayList<>();
            List<Boolean> bases = new ArrayList<>();
            if (info.sourceDir != null) {
                apks.add(info.sourceDir);
                bases.add(true);
            }
            if (info.splitSourceDirs != null) {
                for (String s : info.splitSourceDirs) {
                    apks.add(s);
                    bases.add(false);
                }
            }
            Snapshot snap = new Snapshot();
            Map<String, String> protoPool = new HashMap<>();
            int dexTotal = 0;
            for (int a = 0; a < apks.size(); a++) {
                ZipFile zip = new ZipFile(apks.get(a));
                try {
                    List<String> entries = new ArrayList<>();
                    java.util.Enumeration<? extends ZipEntry>
                            en = zip.entries();
                    while (en.hasMoreElements()) {
                        String name = en.nextElement()
                                .getName();
                        if (name.matches(
                                "classes\\d*\\.dex")) {
                            entries.add(name);
                        }
                    }
                    Collections.sort(entries);
                    for (String entry : entries) {
                        ZipEntry ze = zip.getEntry(entry);
                        if (ze.getSize() > 96L * 1024 * 1024) {
                            snap.note += entry
                                    + " skipped (>96MB); ";
                            continue;
                        }
                        byte[] bytes = readEntry(zip, ze);
                        DexFile dex = DexFile.parse(bytes);
                        DexRef ref = new DexRef();
                        ref.apkPath = apks.get(a);
                        ref.entry = entry;
                        ref.base = bases.get(a);
                        int dexIdx = snap.dexes.size();
                        snap.dexes.add(ref);
                        dexTotal++;
                        TreeIndex367.CallSink sink =
                                identity367 == null ? null
                                : new TreeIndex367
                                        .CallSink(this,
                                                identity367,
                                                apks.get(a),
                                                entry);
                        try {
                            indexDex(snap, dex, dexIdx,
                                    protoPool, sink);
                        } finally {
                            if (sink != null) {
                                sink.commit();
                            }
                        }
                        // bytes/dex go out of scope here;
                        // only compact metadata is kept.
                        if (HeapGuard347.pressure()
                                >= HeapGuard347.CRITICAL) {
                            throw new Exception(
                                    "heap pressure while "
                                    + "indexing — aborted, "
                                    + "nothing retained");
                        }
                    }
                } finally {
                    zip.close();
                }
            }
            for (List<ClassData> classes
                    : snap.packages.values()) {
                classes.sort(Comparator.comparing(
                        c -> c.desc));
                for (ClassData c : classes) {
                    c.methods.sort(Comparator.comparing(
                            m -> m.name + m.proto));
                }
            }
            snap.note = snap.classCount + " classes · "
                    + snap.methodCount + " methods · "
                    + dexTotal + " dex · "
                    + snap.packages.size() + " packages"
                    + (snap.note.isEmpty() ? ""
                            : " · " + snap.note);
            return snap;
        }

        private void indexDex(Snapshot snap, DexFile dex,
                              int dexIdx,
                              Map<String, String> protoPool,
                              TreeIndex367.CallSink sink)
                throws Exception {
            List<String> names = dex.classNames();
            for (int i = 0; i < names.size(); i++) {
                DexFile.ClassInfo info = dex.classInfo(i);
                ClassData cd = new ClassData();
                cd.desc = info.name;
                cd.pkg = packageOf(info.name);
                cd.dexIdx = dexIdx;
                for (DexFile.MethodInfo mi : info.methods) {
                    MethodData md = new MethodData();
                    md.classDesc = info.name;
                    md.name = mi.name;
                    String proto = protoPool.get(mi.proto);
                    if (proto == null) {
                        if (protoPool.size() > 8192) {
                            protoPool.clear();
                        }
                        proto = mi.proto;
                        protoPool.put(proto, proto);
                    }
                    md.proto = proto;
                    md.access = mi.accessFlags;
                    md.codeOff = mi.codeOff;
                    md.dexIdx = dexIdx;
                    md.callCount = mi.codeOff == 0 ? 0
                            : countCalls(dex, mi, sink,
                                    info.name);
                    cd.methods.add(md);
                    snap.methodByKey.putIfAbsent(
                            md.key(), md);
                    snap.methodCount++;
                }
                snap.classCount++;
                snap.classByDesc.putIfAbsent(cd.desc, cd);
                List<ClassData> inPkg =
                        snap.packages.get(cd.pkg);
                if (inPkg == null) {
                    inPkg = new ArrayList<>();
                    snap.packages.put(cd.pkg, inPkg);
                }
                inPkg.add(cd);
            }
        }

        private static int countCalls(DexFile dex,
                                      DexFile.MethodInfo mi,
                                      TreeIndex367.CallSink
                                              sink,
                                      String classDesc) {
            int n = 0;
            for (DexFile.Insn insn : dex.instructions(mi)) {
                if (!DexFile.isInvoke(insn.opcode)) {
                    continue;
                }
                n++;
                if (sink != null) {
                    try {
                        String[] parts = dex
                                .methodRefParts(dex
                                        .insnRefIndex(insn));
                        sink.add(classDesc,
                                mi.name + mi.proto,
                                parts[0] + "->" + parts[1]
                                        + parts[2],
                                DexFile.opcodeName(
                                        insn.opcode),
                                insn.codeUnitOff);
                    } catch (Throwable ignored) {
                    }
                }
            }
            return n;
        }

        private static String packageOf(String desc) {
            // Lcom/example/Foo; -> com.example
            String s = desc;
            if (s.startsWith("L") && s.endsWith(";")) {
                s = s.substring(1, s.length() - 1);
            }
            int slash = s.lastIndexOf('/');
            if (slash < 0) return "(default)";
            return s.substring(0, slash)
                    .replace('/', '.');
        }

        private static String simpleOf(String desc) {
            String s = desc;
            if (s.startsWith("L") && s.endsWith(";")) {
                s = s.substring(1, s.length() - 1);
            }
            int slash = s.lastIndexOf('/');
            return slash < 0 ? s
                    : s.substring(slash + 1);
        }

        private static byte[] readEntry(ZipFile zip,
                                        ZipEntry ze)
                throws Exception {
            InputStream in = zip.getInputStream(ze);
            try {
                ByteArrayOutputStream out =
                        new ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int read;
                while ((read = in.read(buf)) > 0) {
                    out.write(buf, 0, read);
                }
                return out.toByteArray();
            } finally {
                in.close();
            }
        }

        // ---------- tree building ----------

        private void buildRoots() {
            roots.clear();
            Snapshot snap = snapshot;
            if (snap == null) return;
            for (Map.Entry<String, List<ClassData>> e
                    : snap.packages.entrySet()) {
                Node n = new Node();
                n.kind = PKG;
                n.pkg = e.getKey();
                n.key = "pkg:" + e.getKey();
                n.label = e.getKey();
                n.childCount = e.getValue().size();
                n.sub = e.getValue().size() + " classes";
                roots.add(n);
            }
        }

        private List<Node> childrenOf(Node node) {
            if (node.children != null) return node.children;
            List<Node> out = new ArrayList<>();
            Snapshot snap = snapshot;
            if (snap == null) {
                node.children = out;
                return out;
            }
            if (node.kind == PKG) {
                List<ClassData> classes =
                        snap.packages.get(node.pkg);
                if (classes != null) {
                    for (ClassData cd : classes) {
                        Node n = new Node();
                        n.kind = CLASS;
                        n.cls = cd;
                        n.parent = node;
                        n.depth = node.depth + 1;
                        n.key = node.key + "|" + cd.desc;
                        n.label = simpleOf(cd.desc);
                        n.childCount = cd.methods.size();
                        n.sub = cd.methods.size()
                                + " methods · "
                                + snap.dexes.get(cd.dexIdx)
                                        .entry;
                        out.add(n);
                    }
                }
            } else if (node.kind == CLASS) {
                for (MethodData md : node.cls.methods) {
                    out.add(methodNode(node, md));
                }
            } else if (node.kind == METHOD) {
                out.addAll(callNodes(node, node.method));
            } else if (node.kind == CALL
                    && node.method != null
                    && node.leafReason == null) {
                out.add(methodNode(node, node.method));
            }
            node.children = out;
            return out;
        }

        private Node methodNode(Node parent, MethodData md) {
            Node n = new Node();
            n.kind = METHOD;
            n.method = md;
            n.cls = snapshot.classByDesc.get(md.classDesc);
            n.parent = parent;
            n.depth = parent.depth + 1;
            n.key = parent.key + "|m:" + md.key();
            n.label = md.name + md.proto;
            if (md.codeOff == 0) {
                n.childCount = -1;
                n.leafReason = "no code (abstract/native)";
                n.sub = n.leafReason;
            } else {
                n.childCount = md.callCount;
                n.sub = md.callCount + " calls · "
                        + DexFile.accessString(md.access)
                                .trim();
            }
            return n;
        }

        private List<Node> callNodes(Node parent,
                                     MethodData caller) {
            List<Node> out = new ArrayList<>();
            // 3.367: saved call sites from the index
            // db; dex read only when none are saved.
            List<String[]> saved = TreeIndex367.callsFor(
                    this, identity367, caller.classDesc,
                    caller.name + caller.proto);
            if (saved != null) {
                Set<String> ancestors = new HashSet<>();
                for (Node p = parent; p != null;
                        p = p.parent) {
                    if (p.method != null) {
                        ancestors.add(p.method.key());
                    }
                }
                for (String[] row : saved) {
                    String desc = row[0];
                    int arrow = desc.indexOf("->");
                    String targetClass = arrow > 0
                            ? desc.substring(0, arrow)
                            : desc;
                    String targetMember = arrow > 0
                            ? desc.substring(arrow + 2)
                            : desc;
                    int paren = targetMember.indexOf('(');
                    Node n = new Node();
                    n.kind = CALL;
                    n.parent = parent;
                    n.depth = parent.depth + 1;
                    n.caller = caller;
                    n.callDesc = desc;
                    n.opcodeName = row[1];
                    try {
                        n.codeUnitOff =
                                Integer.parseInt(row[2]);
                    } catch (Throwable ignored) {
                    }
                    n.key = parent.key + "|c@"
                            + n.codeUnitOff + ":" + desc;
                    n.label = "→ "
                            + simpleOf(targetClass) + "."
                            + targetMember;
                    MethodData target =
                            snapshot.methodByKey.get(desc);
                    n.method = target;
                    if (target == null) {
                        n.childCount = -1;
                        n.leafReason = "external";
                        n.sub = n.opcodeName + " @+"
                                + n.codeUnitOff
                                + " · external · " + desc;
                    } else if (ancestors.contains(desc)) {
                        n.childCount = -1;
                        n.leafReason = "cycle";
                        n.sub = n.opcodeName + " @+"
                                + n.codeUnitOff
                                + " · cycle ↺ " + desc;
                    } else {
                        n.childCount = 1;
                        n.sub = n.opcodeName + " @+"
                                + n.codeUnitOff + " · "
                                + desc;
                    }
                    out.add(n);
                }
                return out;
            }
            try {
                DexFile dex = loadDex(caller.dexIdx);
                DexFile.MethodInfo mi = findMethodInfo(
                        dex, caller);
                if (mi == null) {
                    Node leaf = new Node();
                    leaf.kind = CALL;
                    leaf.parent = parent;
                    leaf.depth = parent.depth + 1;
                    leaf.key = parent.key + "|missing";
                    leaf.label = "(method not in dex)";
                    leaf.leafReason = "unresolved";
                    leaf.sub = "unresolved";
                    out.add(leaf);
                    return out;
                }
                Set<String> ancestors = new HashSet<>();
                for (Node p = parent; p != null;
                        p = p.parent) {
                    if (p.method != null) {
                        ancestors.add(p.method.key());
                    }
                }
                for (DexFile.Insn insn
                        : dex.instructions(mi)) {
                    if (!DexFile.isInvoke(insn.opcode)) {
                        continue;
                    }
                    String[] parts = dex.methodRefParts(
                            dex.insnRefIndex(insn));
                    String desc = parts[0] + "->"
                            + parts[1] + parts[2];
                    Node n = new Node();
                    n.kind = CALL;
                    n.parent = parent;
                    n.depth = parent.depth + 1;
                    n.caller = caller;
                    n.callDesc = desc;
                    n.opcodeName =
                            DexFile.opcodeName(insn.opcode);
                    n.codeUnitOff = insn.codeUnitOff;
                    n.key = parent.key + "|c@"
                            + insn.codeUnitOff + ":"
                            + desc;
                    n.label = "→ " + simpleOf(parts[0])
                            + "." + parts[1] + parts[2];
                    MethodData target =
                            snapshot.methodByKey.get(desc);
                    n.method = target;
                    if (target == null) {
                        n.childCount = -1;
                        n.leafReason = "external";
                        n.sub = n.opcodeName + " @+"
                                + insn.codeUnitOff
                                + " · external · " + desc;
                    } else if (ancestors.contains(desc)) {
                        n.childCount = -1;
                        n.leafReason = "cycle";
                        n.sub = n.opcodeName + " @+"
                                + insn.codeUnitOff
                                + " · cycle ↺ " + desc;
                    } else {
                        n.childCount = 1;
                        n.sub = n.opcodeName + " @+"
                                + insn.codeUnitOff + " · "
                                + target.callCount
                                + " calls in target";
                    }
                    out.add(n);
                }
            } catch (Throwable t) {
                Node leaf = new Node();
                leaf.kind = CALL;
                leaf.parent = parent;
                leaf.depth = parent.depth + 1;
                leaf.key = parent.key + "|error";
                leaf.label = "(calls unavailable)";
                leaf.leafReason = "error";
                leaf.sub = String.valueOf(t.getMessage());
                out.add(leaf);
            }
            return out;
        }

        /** Load one dex (patched bytes win). Caller
         *  drops the reference; nothing is retained. */
        private DexFile loadDex(int dexIdx) throws Exception {
            DexRef ref = snapshot.dexes.get(dexIdx);
            if (dirtyEntry != null
                    && dirtyEntry.equals(ref.entry)
                    && dirtyBytes != null
                    && ref.base) {
                return DexFile.parse(dirtyBytes);
            }
            ZipFile zip = new ZipFile(ref.apkPath);
            try {
                return DexFile.parse(readEntry(zip,
                        zip.getEntry(ref.entry)));
            } finally {
                zip.close();
            }
        }

        private byte[] loadDexBytes(int dexIdx)
                throws Exception {
            DexRef ref = snapshot.dexes.get(dexIdx);
            if (dirtyEntry != null
                    && dirtyEntry.equals(ref.entry)
                    && dirtyBytes != null && ref.base) {
                return dirtyBytes;
            }
            ZipFile zip = new ZipFile(ref.apkPath);
            try {
                return readEntry(zip,
                        zip.getEntry(ref.entry));
            } finally {
                zip.close();
            }
        }

        private DexFile.MethodInfo findMethodInfo(
                DexFile dex, MethodData md) throws Exception {
            List<String> names = dex.classNames();
            for (int i = 0; i < names.size(); i++) {
                if (!names.get(i).equals(md.classDesc)) {
                    continue;
                }
                DexFile.ClassInfo info = dex.classInfo(i);
                for (DexFile.MethodInfo mi : info.methods) {
                    if (mi.name.equals(md.name)
                            && mi.proto.equals(md.proto)) {
                        return mi;
                    }
                }
                return null;
            }
            return null;
        }

        // ---------- rendering ----------

        private void render() {
            visible.clear();
            if (searching) {
                visible.addAll(searchHits);
            } else {
                for (Node root : roots) {
                    appendVisible(root);
                }
            }
            List<String> rows = new ArrayList<>();
            for (int i = 0; i < visible.size(); i++) {
                Node n = visible.get(i);
                StringBuilder sb = new StringBuilder();
                for (int d = 0; d < n.depth; d++) {
                    sb.append("    ");
                }
                if (searching) {
                    sb.append(searchPaths.get(i))
                            .append("\n");
                }
                boolean expandable = n.childCount > 0
                        || (n.kind == CALL
                                && n.method != null
                                && n.leafReason == null);
                sb.append(expandable
                        ? (expanded.contains(n.key)
                                ? "▾ " : "▸ ")
                        : "· ");
                if (dirtyKeys.contains(dirtyKeyOf(n))) {
                    sb.append("● ");
                }
                sb.append(n.label);
                if (n.childCount >= 0) {
                    sb.append("  [").append(n.childCount)
                            .append("]");
                }
                if (!n.sub.isEmpty()) {
                    sb.append("\n");
                    for (int d = 0; d < n.depth; d++) {
                        sb.append("    ");
                    }
                    sb.append("    ").append(n.sub);
                }
                rows.add(sb.toString());
            }
            adapter.clear();
            adapter.addAll(rows);
            adapter.notifyDataSetChanged();
        }

        private void appendVisible(Node node) {
            visible.add(node);
            if (expanded.contains(node.key)) {
                for (Node child : childrenOf(node)) {
                    appendVisible(child);
                }
            }
        }

        private String dirtyKeyOf(Node n) {
            if (n.kind == METHOD && n.method != null) {
                return "m:" + n.method.key();
            }
            if (n.kind == CALL && n.caller != null) {
                return "c:" + n.caller.key() + "@"
                        + n.codeUnitOff;
            }
            return "";
        }

        private void onTap(int pos) {
            if (pos < 0 || pos >= visible.size()) return;
            Node n = visible.get(pos);
            if (searching) {
                selectSearchHit(pos);
                return;
            }
            boolean expandable = n.childCount > 0
                    || (n.kind == CALL && n.method != null
                            && n.leafReason == null);
            if (!expandable) {
                status.setText(n.label + " — "
                        + (n.leafReason == null
                                ? "leaf" : n.leafReason)
                        + (n.callDesc == null ? ""
                                : " · " + n.callDesc));
                return;
            }
            if (expanded.contains(n.key)) {
                expanded.remove(n.key);
            } else {
                expanded.add(n.key);
                childrenOf(n);
            }
            render();
            list.setSelection(pos);
        }

        // ---------- search ----------

        private void runSearch() {
            Snapshot snap = snapshot;
            if (snap == null) {
                status.setText("Still indexing…");
                return;
            }
            String q = searchBox.getText().toString()
                    .trim().toLowerCase(Locale.US);
            if (q.isEmpty()) {
                clearSearch();
                return;
            }
            if (!searching) {
                savedExpanded = new HashSet<>(expanded);
                savedScroll = list.getFirstVisiblePosition();
                savedSelection =
                        list.getCheckedItemPosition();
            }
            searching = true;
            searchHits.clear();
            searchPaths.clear();
            int cap = 200;
            for (Map.Entry<String, List<ClassData>> e
                    : snap.packages.entrySet()) {
                for (ClassData cd : e.getValue()) {
                    if (searchHits.size() >= cap) break;
                    if (cd.desc.toLowerCase(Locale.US)
                            .contains(q)) {
                        Node n = new Node();
                        n.kind = CLASS;
                        n.cls = cd;
                        n.pkg = cd.pkg;
                        n.key = "pkg:" + cd.pkg + "|"
                                + cd.desc;
                        n.label = simpleOf(cd.desc);
                        n.childCount = cd.methods.size();
                        n.sub = cd.methods.size()
                                + " methods";
                        searchHits.add(n);
                        searchPaths.add(cd.pkg + " › "
                                + simpleOf(cd.desc));
                    }
                    for (MethodData md : cd.methods) {
                        if (searchHits.size() >= cap) break;
                        if ((md.name + md.proto)
                                .toLowerCase(Locale.US)
                                .contains(q)) {
                            Node n = new Node();
                            n.kind = METHOD;
                            n.method = md;
                            n.cls = cd;
                            n.pkg = cd.pkg;
                            n.key = "pkg:" + cd.pkg + "|"
                                    + cd.desc + "|m:"
                                    + md.key();
                            n.label = md.name + md.proto;
                            n.childCount = md.codeOff == 0
                                    ? -1 : md.callCount;
                            n.sub = md.callCount + " calls";
                            searchHits.add(n);
                            searchPaths.add(cd.pkg + " › "
                                    + simpleOf(cd.desc)
                                    + " › " + md.name);
                        }
                    }
                }
                if (searchHits.size() >= cap) break;
            }
            status.setText(searchHits.size()
                    + " hit(s) for \"" + q
                    + "\" — tap to expand its path, "
                    + "Clear restores browsing.");
            render();
        }

        private void selectSearchHit(int pos) {
            Node hit = visible.get(pos);
            searching = false;
            searchHits.clear();
            searchPaths.clear();
            // Expand ancestor path: package, class,
            // and the method itself when it has calls.
            if (hit.pkg != null) {
                expanded.add("pkg:" + hit.pkg);
            }
            if (hit.cls != null) {
                expanded.add("pkg:" + hit.cls.pkg + "|"
                        + hit.cls.desc);
            }
            if (hit.kind == METHOD) {
                expanded.add(hit.key);
            }
            render();
            for (int i = 0; i < visible.size(); i++) {
                if (visible.get(i).key.equals(hit.key)) {
                    list.setSelection(i);
                    status.setText("› "
                            + visible.get(i).label
                            + " · " + visible.get(i).sub);
                    return;
                }
            }
            status.setText("Hit not in tree: " + hit.label);
        }

        private void clearSearch() {
            if (!searching) {
                searchBox.setText("");
                return;
            }
            searching = false;
            searchHits.clear();
            searchPaths.clear();
            searchBox.setText("");
            if (savedExpanded != null) {
                expanded.clear();
                expanded.addAll(savedExpanded);
                savedExpanded = null;
            }
            render();
            list.setSelection(Math.max(0,
                    savedSelection >= 0 ? savedSelection
                            : savedScroll));
            status.setText("Search cleared — browsing "
                    + "state restored.");
        }

        // ---------- long-press actions ----------

        private void onLongPress(int pos) {
            if (pos < 0 || pos >= visible.size()) return;
            final Node n = visible.get(pos);
            List<String> actions = new ArrayList<>();
            if (n.kind == CALL) {
                actions.add("Edit call site (nop invoke)…");
                if (n.method != null) {
                    actions.add("Jump to definition");
                    actions.add(
                            "Edit target definition…");
                }
                actions.add("Memory jump (dex/offset/hex)");
                actions.add("Breakpoint / step-over…");
                actions.add("Copy descriptor");
            } else if (n.kind == METHOD) {
                actions.add("Show callers");
                actions.add("Memory jump (dex/offset/hex)");
                actions.add("Breakpoint / step-over…");
                actions.add("Edit definition…");
                actions.add("Copy descriptor");
            } else if (n.kind == CLASS) {
                actions.add("Copy descriptor");
            } else {
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle(n.label)
                    .setItems(actions.toArray(
                            new String[0]),
                            (d, which) -> {
                                String a = actions.get(which);
                                if (a.startsWith(
                                        "Edit call site")) {
                                    confirmNopCall(n);
                                } else if (a.startsWith(
                                        "Jump")) {
                                    jumpToDefinition(n);
                                } else if (a.startsWith(
                                        "Edit target")) {
                                    returnPreset(n.method);
                                } else if (a.startsWith(
                                        "Edit definition")) {
                                    returnPreset(n.method);
                                } else if (a.startsWith(
                                        "Show callers")) {
                                    showCallers353(n);
                                } else if (a.startsWith(
                                        "Memory jump")) {
                                    memoryJump353(n);
                                } else if (a.startsWith(
                                        "Breakpoint")) {
                                    breakpointCeiling353(n);
                                } else if (a.startsWith(
                                        "Copy")) {
                                    copyDescriptor(n);
                                }
                            })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        /** 3.353 callers: lazy reverse scan,
         *  capped, background; tap jumps. */
        private void showCallers353(final Node n) {
            if (n.method == null) return;
            final String target = n.method.key();
            status.setText("Scanning callers of "
                    + target + "…");
            new Thread(() -> {
                List<String> hits = new ArrayList<>();
                try {
                    for (MethodData md : snapshot
                            .methodByKey.values()) {
                        if (md.codeOff == 0
                                || hits.size() >= 200) {
                            continue;
                        }
                        DexFile dex = loadDex(md.dexIdx);
                        DexFile.MethodInfo mi =
                                findMethodInfo(dex, md);
                        if (mi == null) continue;
                        for (DexFile.Insn insn
                                : dex.instructions(mi)) {
                            if (!DexFile.isInvoke(
                                    insn.opcode)) {
                                continue;
                            }
                            String[] parts = dex
                                    .methodRefParts(dex
                                            .insnRefIndex(
                                                    insn));
                            String desc = parts[0]
                                    + "->" + parts[1]
                                    + parts[2];
                            if (target.equals(desc)) {
                                hits.add(md.key()
                                        + " @+"
                                        + insn.codeUnitOff);
                            }
                        }
                    }
                } catch (Throwable t) {
                    hits.add("scan failed: " + t);
                }
                runOnUiThread(() -> {
                    if (hits.isEmpty()) {
                        show("Callers", "No call sites "
                                + "found in this app "
                                + "for " + target);
                        return;
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("Callers ("
                                    + hits.size() + ")")
                            .setItems(hits.toArray(
                                    new String[0]),
                                    (d, w) -> {
                                String hit = hits.get(w);
                                String callerKey = hit
                                        .substring(0, hit
                                                .lastIndexOf(
                                                        " @+"));
                                MethodData md = snapshot
                                        .methodByKey
                                        .get(callerKey);
                                if (md != null) {
                                    Node fake = new Node();
                                    fake.method = md;
                                    jumpToDefinition(
                                            fake);
                                }
                            })
                            .setNegativeButton("Close",
                                    null)
                            .show();
                });
            }, "control-tree-callers-353").start();
        }

        /** 3.353 memory jump: dex entry, code
         *  offset, instruction offset, hex. */
        private void memoryJump353(Node n) {
            try {
                MethodData md = n.kind == CALL
                        ? n.caller : n.method;
                if (md == null) {
                    show("Memory jump",
                            "No method payload.");
                    return;
                }
                DexRef ref = snapshot.dexes
                        .get(md.dexIdx);
                byte[] bytes = loadDexBytes(md.dexIdx);
                int at = md.codeOff;
                StringBuilder hex = new StringBuilder();
                for (int i = 0; i < 64
                        && at + i < bytes.length; i++) {
                    if (i % 16 == 0) {
                        hex.append(String.format(
                                "\n%08x  ", at + i));
                    }
                    hex.append(String.format(
                            "%02x ", bytes[at + i]));
                }
                show("Memory jump",
                        "dex: " + ref.entry
                        + "\nmethod: " + md.key()
                        + "\ncodeOff: " + md.codeOff
                        + " (0x" + Integer.toHexString(
                                md.codeOff) + ")"
                        + (n.codeUnitOff >= 0
                            ? "\ncall site codeUnitOff: +"
                              + n.codeUnitOff
                              + " opcode: "
                              + n.opcodeName
                            : "")
                        + "\nhex at codeOff:" + hex);
            } catch (Throwable t) {
                show("Memory jump", "Failed: " + t);
            }
        }

        private void breakpointCeiling353(Node n) {
            // 3.357: real JDWP panel, prefilled.
            try {
                Intent i = Jdwp357.intent(this, pkg, label);
                if (n != null && n.method != null) {
                    i.putExtra("jdwp_class",
                            n.method.classDesc);
                    i.putExtra("jdwp_method",
                            n.method.name);
                }
                startActivity(i);
            } catch (Throwable t) {
                show("JDWP", "Open failed: " + t);
            }
        }

        private void copyDescriptor(Node n) {
            String text = n.kind == CALL ? n.callDesc
                    : n.kind == METHOD ? n.method.key()
                    : n.cls != null ? n.cls.desc : n.label;
            ClipboardManager cm = (ClipboardManager)
                    getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(
                        ClipData.newPlainText("descriptor",
                                text));
            }
            Toast.makeText(this, "Copied " + text,
                    Toast.LENGTH_SHORT).show();
        }

        private void jumpToDefinition(Node call) {
            if (call.method == null) return;
            MethodData md = call.method;
            ClassData cd =
                    snapshot.classByDesc.get(md.classDesc);
            if (cd == null) {
                show("Jump failed", "Class not in "
                        + "snapshot: " + md.classDesc);
                return;
            }
            searching = false;
            expanded.add("pkg:" + cd.pkg);
            expanded.add("pkg:" + cd.pkg + "|" + cd.desc);
            String methodKey = "pkg:" + cd.pkg + "|"
                    + cd.desc + "|m:" + md.key();
            expanded.add(methodKey);
            render();
            for (int i = 0; i < visible.size(); i++) {
                if (visible.get(i).key.equals(methodKey)) {
                    list.setSelection(i);
                    status.setText("Definition: "
                            + md.key());
                    return;
                }
            }
            status.setText("Definition in tree: "
                    + md.key());
        }

        // ---------- editing ----------

        private void confirmNopCall(final Node call) {
            new AlertDialog.Builder(this)
                    .setTitle("Edit call site?")
                    .setMessage(call.opcodeName + " "
                            + call.callDesc + " @+"
                            + call.codeUnitOff + " in "
                            + call.caller.key()
                            + "\n\nReplaced with nops in "
                            + "place. If the result was "
                            + "used, the following "
                            + "move-result reads a stale "
                            + "register — check first. "
                            + "Original dex is backed up; "
                            + "Undo restores.")
                    .setPositiveButton("Nop call site",
                            (d, w) -> applyNopCall(call))
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private void applyNopCall(Node call) {
            try {
                DexRef ref = snapshot.dexes.get(
                        call.caller.dexIdx);
                checkEditable(ref);
                byte[] bytes = loadDexBytes(
                        call.caller.dexIdx);
                DexFile dex = DexFile.parse(bytes);
                DexFile.MethodInfo mi = findMethodInfo(
                        dex, call.caller);
                if (mi == null) {
                    throw new Exception("caller method "
                            + "not found in " + ref.entry);
                }
                byte[] patched = dex.patchNopInvoke(
                        mi, call.codeUnitOff);
                commitEdit(ref, bytes, patched,
                        "nop " + call.callDesc + " in "
                                + call.caller.name);
                dirtyKeys.add("c:" + call.caller.key()
                        + "@" + call.codeUnitOff);
                refreshCalls(call.parent);
            } catch (Throwable t) {
                show("Edit refused — original intact",
                        String.valueOf(t.getMessage()));
            }
        }

        private void returnPreset(final MethodData md) {
            if (md == null) return;
            final String[] labels = {"return true",
                    "return false", "return 0",
                    "return null", "return void"};
            final DexFile.ReturnPreset[] presets = {
                    DexFile.ReturnPreset.TRUE,
                    DexFile.ReturnPreset.FALSE,
                    DexFile.ReturnPreset.ZERO,
                    DexFile.ReturnPreset.NULL,
                    DexFile.ReturnPreset.VOID};
            new AlertDialog.Builder(this)
                    .setTitle("Edit definition: "
                            + md.name + md.proto)
                    .setMessage("Replaces the whole "
                            + "body of " + md.key()
                            + "; rest nopped. Validated "
                            + "by re-parse before kept. "
                            + "Original backed up; Undo "
                            + "restores.")
                    .setItems(labels, (d, which) -> {
                        try {
                            DexRef ref = snapshot.dexes
                                    .get(md.dexIdx);
                            checkEditable(ref);
                            byte[] bytes = loadDexBytes(
                                    md.dexIdx);
                            DexFile dex =
                                    DexFile.parse(bytes);
                            DexFile.MethodInfo mi =
                                    findMethodInfo(dex, md);
                            if (mi == null) {
                                throw new Exception(
                                        "method not "
                                        + "found in "
                                        + ref.entry);
                            }
                            byte[] patched =
                                    dex.patchReturn(mi,
                                            presets[which]);
                            commitEdit(ref, bytes, patched,
                                    md.key() + " -> "
                                            + labels[which]);
                            dirtyKeys.add("m:" + md.key());
                            render();
                        } catch (Throwable t) {
                            show("Edit refused — "
                                    + "original intact",
                                    String.valueOf(
                                            t.getMessage()));
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private void checkEditable(DexRef ref)
                throws Exception {
            if (!ref.base) {
                throw new Exception(ref.entry
                        + " is in a split APK; staging "
                        + "road is base-dex only. "
                        + "Browse/search still work.");
            }
            if (dirtyEntry != null
                    && !dirtyEntry.equals(ref.entry)) {
                throw new Exception("Edits pending in "
                        + dirtyEntry + " — stage or "
                        + "undo them before editing "
                        + ref.entry + ".");
            }
        }

        /** Validate, back up original once, keep edit. */
        private void commitEdit(DexRef ref, byte[] before,
                                byte[] patched,
                                String summary)
                throws Exception {
            DexFile reparsed = DexFile.parse(patched);
            if (!DexFile.headerValid(patched)) {
                throw new Exception("patched dex header "
                        + "invalid — not kept");
            }
            if (dirtyEntry == null) {
                dirtyEntry = ref.entry;
                dirtyOriginal = before;
                File dir = new File(getCacheDir(),
                        "debugger-tree347");
                if (!dir.exists()) dir.mkdirs();
                File backup = new File(dir,
                        pkg + "-" + ref.entry
                                + ".original");
                writeFile(backup, before);
            }
            undoStack.push(before);
            dirtyBytes = patched;
            editLog.add(summary);
            status.setText("Edited ● " + summary + " · "
                    + editLog.size() + " edit(s) in "
                    + ref.entry + " (" + reparsed.classCount
                    + " classes re-validated) — Stage "
                    + "edited dex to apply on repackage, "
                    + "Undo to revert.");
            Toast.makeText(this, "Edited ●",
                    Toast.LENGTH_SHORT).show();
        }

        private void refreshCalls(Node methodNode) {
            if (methodNode != null) {
                methodNode.children = null;
            }
            render();
        }

        private void undoEdit() {
            if (undoStack.isEmpty() || dirtyEntry == null) {
                show("Nothing to undo",
                        "No tree edits pending.");
                return;
            }
            dirtyBytes = undoStack.pop();
            String undone = editLog.isEmpty() ? ""
                    : editLog.remove(editLog.size() - 1);
            if (undoStack.isEmpty()) {
                dirtyEntry = null;
                dirtyBytes = null;
                dirtyOriginal = null;
                dirtyKeys.clear();
            }
            // Rebuild visible call children from bytes.
            for (Node n : visible) {
                if (n.kind == METHOD) n.children = null;
            }
            status.setText("Undid: " + undone
                    + (dirtyEntry == null
                            ? " · dex back to original"
                            : " · " + editLog.size()
                                    + " edit(s) remain"));
            render();
        }

        private void stageEdited() {
            if (dirtyEntry == null || dirtyBytes == null
                    || editLog.isEmpty()) {
                show("Nothing to stage",
                        "Long-press a call or method "
                                + "and apply an edit "
                                + "first.");
                return;
            }
            try {
                DexFile parsed = DexFile.parse(dirtyBytes);
                if (!DexFile.headerValid(dirtyBytes)) {
                    throw new Exception("staged dex "
                            + "header invalid");
                }
                File dir = new File(getCacheDir(),
                        "debugger-tree347");
                if (!dir.exists()) dir.mkdirs();
                File staged = new File(dir,
                        pkg + "-" + dirtyEntry
                                + ".patched");
                writeFile(staged, dirtyBytes);
                Intent result = new Intent();
                result.putExtra(
                        ClassEditorActivity.EXTRA_ENTRY,
                        dirtyEntry);
                result.putExtra(
                        ClassEditorActivity.EXTRA_FILE,
                        staged.getAbsolutePath());
                result.putExtra(
                        ClassEditorActivity.EXTRA_BEFORE,
                        dirtyOriginal == null ? 0
                                : dirtyOriginal.length);
                StringBuilder summary =
                        new StringBuilder();
                for (String line : editLog) {
                    if (summary.length() > 0) {
                        summary.append("; ");
                    }
                    summary.append(line);
                }
                result.putExtra(
                        ClassEditorActivity.EXTRA_SUMMARY,
                        summary.toString());
                // 3.367: staged edit makes the saved
                // index stale; next open reindexes.
                TreeIndex367.invalidate(this, pkg,
                        "tree edit staged in "
                                + dirtyEntry);
                setResult(RESULT_OK, result);
                Toast.makeText(this,
                        "Tree edits staged in "
                                + dirtyEntry + " ("
                                + parsed.classCount
                                + " classes) — repackage "
                                + "to ship",
                        Toast.LENGTH_LONG).show();
                finish();
            } catch (Throwable t) {
                show("Stage failed — edits kept here",
                        String.valueOf(t.getMessage()));
            }
        }

        private static void writeFile(File file,
                                      byte[] bytes)
                throws Exception {
            FileOutputStream out =
                    new FileOutputStream(file);
            try {
                out.write(bytes);
            } finally {
                out.close();
            }
        }

        private void show(String title, String message) {
            new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show();
        }
    }
}
