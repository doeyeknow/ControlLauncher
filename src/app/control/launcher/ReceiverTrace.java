/* M1 provenance: exact-patch-java. Verbatim from patches/src/ReceiverTrace.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Automated receiver tracing for the decompiler (new in
 * 3.159). Enumerates an app's broadcast receivers (manifest
 * intent filters supplied by the caller), builds a static
 * call graph over every classes*.dex in the base APK, and
 * walks from each receiver's entry methods (onReceive,
 * constructors, class initializer — including inherited
 * onReceive) through app-internal methods, reporting:
 *
 *   - external calls reached (framework / other-package
 *     APIs not defined in the app's dexes), grouped by
 *     kind: component starts, broadcasts, services,
 *     content-provider ops, network, file, exec,
 *     reflection, native/dynamic loading, other external;
 *   - intent action strings found in reachable methods
 *     (app actions the receiver can trigger);
 *   - an example shortest call path per sink kind;
 *   - dead receivers (class missing, or no entry code).
 *
 * Honest ceilings, also stated in the UI: static analysis
 * only. Virtual/interface dispatch is approximated by
 * following every defined override of the invoked method
 * (labeled approximate, capped). Reflection, native code,
 * dynamic class loading, and lambdas invoked through
 * synthetic bridges beyond the graph are opaque sinks.
 * Split APK dexes are not read (base APK only, mirroring
 * the manifest/class-editor ceiling). Obfuscated apps give
 * obfuscated names. A reachable call is not proof it runs
 * for a given broadcast (branches are not evaluated).
 */
public final class ReceiverTrace {

    public static final int MAX_DEPTH = 14;
    public static final int MAX_OVERRIDES = 24;
    public static final int MAX_EXAMPLES_PER_KIND = 6;
    public static final int MAX_ACTIONS = 80;

    // ---- graph model (dex adapter + harness fixtures) ----

    public static final class Invoke {
        public String targetClass;
        public String targetName;
        public String targetProto;
        /** virtual/super/direct/static/interface/custom */
        public String kind;

        public Invoke(String targetClass, String targetName,
                      String targetProto, String kind) {
            this.targetClass = targetClass;
            this.targetName = targetName;
            this.targetProto = targetProto;
            this.kind = kind;
        }

        public String key() {
            return targetClass + "." + targetName
                    + targetProto;
        }

        public String display() {
            return targetClass + "." + targetName + "()";
        }
    }

    public static final class MethodNode {
        public String className;
        public String name;
        public String proto;
        public int accessFlags;
        public boolean hasCode;
        public final List<Invoke> invokes = new ArrayList<>();
        public final List<String> strings = new ArrayList<>();

        public MethodNode(String className, String name,
                          String proto) {
            this.className = className;
            this.name = name;
            this.proto = proto;
        }

        public String key() {
            return className + "." + name + proto;
        }

        public String display() {
            return shortClass(className) + "." + name + "()";
        }

        public boolean isNative() {
            return (accessFlags & 0x100) != 0;
        }
    }

    public static final class ClassNode {
        public String name;
        public String superclass;
        public final List<String> interfaces =
                new ArrayList<>();
        public final Map<String, MethodNode> methods =
                new LinkedHashMap<>();

        public ClassNode(String name, String superclass) {
            this.name = name;
            this.superclass = superclass;
        }
    }

    public static final class Graph {
        public final Map<String, ClassNode> classes =
                new LinkedHashMap<>();
        public int dexCount;
        public int methodCount;

        public ClassNode addClass(String name,
                                  String superclass) {
            ClassNode node = classes.get(name);
            if (node == null) {
                node = new ClassNode(name, superclass);
                classes.put(name, node);
            } else if (node.superclass == null) {
                node.superclass = superclass;
            }
            return node;
        }
    }

    // ---- receiver input / report output ----

    public static final class ReceiverInfo {
        public String name;
        public boolean exported;
        public boolean enabled = true;
        public String permission;
        public boolean manifestDeclared = true;
        public final List<String> actions = new ArrayList<>();
        public final List<String> categories =
                new ArrayList<>();

        public ReceiverInfo(String name) {
            this.name = name;
        }
    }

    public static final class Sink {
        public String kind;
        public String call;
        public String path;
        public boolean approximate;
    }

    public static final class ReceiverReport {
        public ReceiverInfo receiver;
        public boolean classDefined;
        public boolean dead;
        public String deadReason;
        public int reachableMethods;
        public int internalCalls;
        public int externalCalls;
        public boolean depthCapped;
        public boolean approximateDispatch;
        public final Map<String, List<Sink>> sinksByKind =
                new LinkedHashMap<>();
        public final Map<String, Integer> sinkCounts =
                new LinkedHashMap<>();
        public final List<String> actionStrings =
                new ArrayList<>();
        public final List<String> entryMethods =
                new ArrayList<>();
    }

    public static final class Report {
        public String pkg;
        public int dexCount;
        public int classCount;
        public int methodCount;
        public final List<ReceiverReport> receivers =
                new ArrayList<>();
    }

    // ---- dex adapter ----

    public static Graph graphFromDexes(List<DexFile> dexes)
            throws Exception {
        Graph graph = new Graph();
        graph.dexCount = dexes.size();
        for (DexFile dex : dexes) {
            for (int i = 0; i < dex.classCount; i++) {
                DexFile.ClassInfo info = dex.classInfo(i);
                ClassNode node = graph.addClass(info.name,
                        info.superclass);
                for (String iface : info.interfaces) {
                    if (!node.interfaces.contains(iface)) {
                        node.interfaces.add(iface);
                    }
                }
                for (DexFile.MethodInfo method : info.methods) {
                    MethodNode mn = new MethodNode(info.name,
                            method.name, method.proto);
                    mn.accessFlags = method.accessFlags;
                    mn.hasCode = method.codeOff != 0;
                    if (mn.hasCode) {
                        for (DexFile.Insn insn
                                : dex.instructions(method)) {
                            if (DexFile.isInvoke(insn.opcode)) {
                                String[] parts = dex
                                        .methodRefParts(
                                                dex.insnRefIndex(
                                                        insn));
                                mn.invokes.add(new Invoke(
                                        parts[0], parts[1],
                                        parts[2],
                                        invokeKind(insn.opcode)));
                            } else {
                                String value = dex
                                        .constStringValue(insn);
                                if (value != null) {
                                    mn.strings.add(value);
                                }
                            }
                        }
                    }
                    node.methods.put(mn.name + mn.proto, mn);
                    graph.methodCount++;
                }
            }
        }
        return graph;
    }

    private static String invokeKind(int opcode) {
        switch (opcode) {
            case 0x6e: case 0x74: return "virtual";
            case 0x6f: case 0x75: return "super";
            case 0x70: case 0x76: return "direct";
            case 0x71: case 0x77: return "static";
            case 0x72: case 0x78: return "interface";
            default: return "custom";
        }
    }

    // ---- analysis ----

    public static Report analyze(Graph graph, String pkg,
                                 List<ReceiverInfo> receivers) {
        Report report = new Report();
        report.pkg = pkg;
        report.dexCount = graph.dexCount;
        report.classCount = graph.classes.size();
        report.methodCount = graph.methodCount;
        // subclass index for approximate dispatch
        Map<String, List<String>> subclasses =
                new HashMap<>();
        for (ClassNode node : graph.classes.values()) {
            if (node.superclass != null) {
                List<String> list = subclasses.get(
                        node.superclass);
                if (list == null) {
                    list = new ArrayList<>();
                    subclasses.put(node.superclass, list);
                }
                list.add(node.name);
            }
            for (String iface : node.interfaces) {
                List<String> list = subclasses.get(iface);
                if (list == null) {
                    list = new ArrayList<>();
                    subclasses.put(iface, list);
                }
                list.add(node.name);
            }
        }
        for (ReceiverInfo receiver : receivers) {
            report.receivers.add(traceReceiver(graph,
                    subclasses, receiver));
        }
        return report;
    }

    private static ReceiverReport traceReceiver(
            Graph graph,
            Map<String, List<String>> subclasses,
            ReceiverInfo receiver) {
        ReceiverReport out = new ReceiverReport();
        out.receiver = receiver;
        ClassNode node = graph.classes.get(receiver.name);
        out.classDefined = node != null;
        if (node == null) {
            out.dead = true;
            out.deadReason = "class not defined in base APK "
                    + "dexes (split APK, dynamic code, or "
                    + "removed class)";
            return out;
        }
        // Entry methods: own + inherited onReceive, own
        // constructors and <clinit>.
        List<MethodNode> entries = new ArrayList<>();
        Set<String> seenEntry = new HashSet<>();
        String cursor = receiver.name;
        Set<String> chainSeen = new HashSet<>();
        while (cursor != null && chainSeen.add(cursor)) {
            ClassNode current = graph.classes.get(cursor);
            if (current == null) break;
            for (MethodNode method
                    : current.methods.values()) {
                boolean entry = method.name.equals("onReceive")
                        || (cursor.equals(receiver.name)
                                && (method.name.equals("<init>")
                                        || method.name.equals(
                                                "<clinit>")));
                if (entry && method.hasCode
                        && seenEntry.add(method.key())) {
                    entries.add(method);
                    out.entryMethods.add(method.display());
                }
            }
            cursor = current.superclass;
        }
        if (entries.isEmpty()) {
            out.dead = true;
            out.deadReason = "no onReceive/constructor code "
                    + "in class or defined superclasses";
            return out;
        }

        // BFS with shortest-path parents.
        Map<String, MethodNode> byKey = new HashMap<>();
        Map<String, String> parent = new HashMap<>();
        Map<String, Integer> depth = new HashMap<>();
        ArrayDeque<MethodNode> queue = new ArrayDeque<>();
        for (MethodNode entry : entries) {
            if (!byKey.containsKey(entry.key())) {
                byKey.put(entry.key(), entry);
                depth.put(entry.key(), 0);
                queue.add(entry);
            }
        }
        Set<String> actionSet = new LinkedHashSet<>();
        while (!queue.isEmpty()) {
            MethodNode method = queue.poll();
            int d = depth.get(method.key());
            for (String value : method.strings) {
                if (isActionString(value)
                        && actionSet.size() < MAX_ACTIONS) {
                    actionSet.add(value);
                }
            }
            for (Invoke invoke : method.invokes) {
                List<MethodNode> targets = resolve(graph,
                        subclasses, invoke, out);
                if (targets.isEmpty()) {
                    out.externalCalls++;
                    recordSink(out, invoke, method, parent,
                            byKey);
                } else {
                    out.internalCalls++;
                    for (MethodNode target : targets) {
                        if (byKey.containsKey(target.key())) {
                            continue;
                        }
                        if (d + 1 > MAX_DEPTH) {
                            out.depthCapped = true;
                            continue;
                        }
                        byKey.put(target.key(), target);
                        parent.put(target.key(), method.key());
                        depth.put(target.key(), d + 1);
                        queue.add(target);
                        if (target.isNative()) {
                            recordSink(out,
                                    new Invoke(target.className,
                                            target.name,
                                            target.proto,
                                            "native"),
                                    method, parent, byKey);
                        }
                    }
                }
            }
        }
        out.reachableMethods = byKey.size();
        out.actionStrings.addAll(actionSet);
        Collections.sort(out.actionStrings);
        return out;
    }

    /**
     * Internal targets of an invoke: exact defined method,
     * inherited definition, plus (virtual/interface only)
     * defined overrides in subclasses — approximate.
     * Empty = external call.
     */
    private static List<MethodNode> resolve(
            Graph graph,
            Map<String, List<String>> subclasses,
            Invoke invoke, ReceiverReport out) {
        List<MethodNode> targets = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        MethodNode exact = lookup(graph, invoke.targetClass,
                invoke.targetName, invoke.targetProto);
        if (exact != null && seen.add(exact.key())) {
            targets.add(exact);
        }
        boolean dispatch = invoke.kind.equals("virtual")
                || invoke.kind.equals("interface");
        if (dispatch) {
            List<String> subs = subclasses.get(
                    invoke.targetClass);
            if (subs != null) {
                int added = 0;
                for (String sub : subs) {
                    if (added >= MAX_OVERRIDES) break;
                    ClassNode node = graph.classes.get(sub);
                    if (node == null) continue;
                    MethodNode override = node.methods.get(
                            invoke.targetName
                                    + invoke.targetProto);
                    if (override != null
                            && seen.add(override.key())) {
                        targets.add(override);
                        added++;
                        out.approximateDispatch = true;
                    }
                }
            }
        }
        return targets;
    }

    private static MethodNode lookup(Graph graph,
                                     String className,
                                     String name,
                                     String proto) {
        String cursor = className;
        Set<String> seen = new HashSet<>();
        while (cursor != null && seen.add(cursor)) {
            ClassNode node = graph.classes.get(cursor);
            if (node == null) return null;
            MethodNode method = node.methods.get(name + proto);
            if (method != null) return method;
            cursor = node.superclass;
        }
        return null;
    }

    private static void recordSink(ReceiverReport out,
                                   Invoke invoke,
                                   MethodNode from,
                                   Map<String, String> parent,
                                   Map<String, MethodNode> byKey) {
        String kind = classify(invoke);
        Integer count = out.sinkCounts.get(kind);
        out.sinkCounts.put(kind,
                count == null ? 1 : count + 1);
        List<Sink> examples = out.sinksByKind.get(kind);
        if (examples == null) {
            examples = new ArrayList<>();
            out.sinksByKind.put(kind, examples);
        }
        if (examples.size() >= MAX_EXAMPLES_PER_KIND) return;
        for (Sink existing : examples) {
            if (existing.call.equals(invoke.display())) {
                return;
            }
        }
        Sink sink = new Sink();
        sink.kind = kind;
        sink.call = invoke.display();
        sink.path = pathTo(from, parent, byKey)
                + " -> " + invoke.display();
        sink.approximate = out.approximateDispatch;
        examples.add(sink);
    }

    private static String pathTo(MethodNode method,
                                 Map<String, String> parent,
                                 Map<String, MethodNode> byKey) {
        List<String> parts = new ArrayList<>();
        String cursor = method.key();
        Set<String> seen = new HashSet<>();
        while (cursor != null && seen.add(cursor)) {
            MethodNode node = byKey.get(cursor);
            parts.add(0, node == null ? cursor
                    : node.display());
            cursor = parent.get(cursor);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(" -> ");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    /** Sink classification for an external invoke. */
    public static String classify(Invoke invoke) {
        String cls = invoke.targetClass;
        String name = invoke.targetName;
        if (invoke.kind.equals("native")) return "native";
        if (cls.equals("java.lang.Runtime")
                && name.startsWith("exec")
                || cls.equals("java.lang.ProcessBuilder")) {
            return "exec";
        }
        if (cls.startsWith("java.lang.reflect.")
                || cls.equals("java.lang.Class")
                && (name.equals("forName")
                        || name.startsWith("getMethod")
                        || name.startsWith("getDeclared")
                        || name.startsWith("newInstance"))
                || cls.contains("DexClassLoader")
                || cls.contains("PathClassLoader")
                || cls.equals("java.lang.System")
                && (name.equals("load")
                        || name.equals("loadLibrary"))) {
            return "reflection/dynamic";
        }
        if (name.equals("startActivity")
                || name.equals("startActivityForResult")
                || name.equals("startActivities")) {
            return "start activity";
        }
        if (name.equals("sendBroadcast")
                || name.equals("sendOrderedBroadcast")
                || name.equals("sendStickyBroadcast")
                || name.equals("sendBroadcastAsUser")) {
            return "send broadcast";
        }
        if (name.equals("startService")
                || name.equals("startForegroundService")
                || name.equals("bindService")
                || name.equals("stopService")) {
            return "service";
        }
        if (cls.equals("android.content.ContentResolver")
                || cls.contains("ContentProviderClient")) {
            return "content provider";
        }
        if (cls.startsWith("java.net.")
                || cls.contains("HttpURLConnection")
                || cls.contains("okhttp")
                || cls.contains("OkHttp")
                || cls.contains("retrofit")
                || cls.startsWith("javax.net.")) {
            return "network";
        }
        if (cls.equals("java.io.File")
                || cls.startsWith("java.io.File")
                || cls.startsWith("java.nio.file.")
                || cls.contains("SharedPreferences")
                || cls.contains("SQLiteDatabase")) {
            return "file/storage";
        }
        if (cls.equals("android.content.Intent")
                || cls.equals("android.content.ComponentName")) {
            return "intent build";
        }
        return "external API";
    }

    /**
     * Action-string heuristic: dotted, no spaces, looks like
     * a package/action name (android.intent.action.X,
     * com.example.DO_THING). Plain words and URLs excluded.
     */
    public static boolean isActionString(String value) {
        if (value == null || value.length() < 8
                || value.length() > 160) {
            return false;
        }
        if (value.indexOf(' ') >= 0
                || value.contains("://")
                || value.startsWith("/")
                || value.endsWith(".xml")
                || value.endsWith(".json")
                || value.endsWith(".png")) {
            return false;
        }
        int dots = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '.') dots++;
            else if (!Character.isLetterOrDigit(c)
                    && c != '_' && c != '$' && c != '-') {
                return false;
            }
        }
        return dots >= 2;
    }

    public static String shortClass(String name) {
        if (name == null) return "?";
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(dot + 1);
    }

    // ---- report text ----

    public static String format(Report report) {
        StringBuilder sb = new StringBuilder();
        sb.append("Receiver trace · ").append(report.pkg)
                .append('\n');
        sb.append(report.dexCount).append(" dex(es), ")
                .append(report.classCount)
                .append(" defined classes, ")
                .append(report.methodCount)
                .append(" defined methods, ")
                .append(report.receivers.size())
                .append(" receiver(s)\n");
        sb.append("Static analysis only: reachable != runs "
                + "for a given broadcast. Virtual/interface "
                + "dispatch is approximate (defined overrides "
                + "followed). Reflection/native/dynamic code "
                + "is opaque. Base APK dexes only (splits not "
                + "read). Depth cap ").append(MAX_DEPTH)
                .append(".\n");
        int dead = 0;
        for (ReceiverReport r : report.receivers) {
            if (r.dead) dead++;
        }
        sb.append("Dead/unreachable receivers: ")
                .append(dead).append("\n");
        for (ReceiverReport r : report.receivers) {
            sb.append("\n== ").append(r.receiver.name)
                    .append(" ==\n");
            if (!r.receiver.manifestDeclared) {
                sb.append("(not in manifest — dynamically "
                        + "registered receiver class, or "
                        + "dead code)\n");
            }
            sb.append("exported=").append(r.receiver.exported)
                    .append(" enabled=")
                    .append(r.receiver.enabled)
                    .append(" permission=")
                    .append(r.receiver.permission == null
                            ? "(none)"
                            : r.receiver.permission)
                    .append('\n');
            sb.append("filter actions: ")
                    .append(r.receiver.actions.isEmpty()
                            ? "(none in manifest)"
                            : join(r.receiver.actions))
                    .append('\n');
            if (!r.receiver.categories.isEmpty()) {
                sb.append("filter categories: ")
                        .append(join(r.receiver.categories))
                        .append('\n');
            }
            if (r.dead) {
                sb.append("DEAD: ").append(r.deadReason)
                        .append('\n');
                continue;
            }
            sb.append("entries: ")
                    .append(join(r.entryMethods))
                    .append('\n');
            sb.append("reachable methods: ")
                    .append(r.reachableMethods)
                    .append(", internal calls: ")
                    .append(r.internalCalls)
                    .append(", external calls: ")
                    .append(r.externalCalls);
            if (r.depthCapped) {
                sb.append(" (depth cap hit)");
            }
            if (r.approximateDispatch) {
                sb.append(" (approximate dispatch used)");
            }
            sb.append('\n');
            if (!r.actionStrings.isEmpty()) {
                sb.append("action strings in reachable "
                        + "code:\n");
                for (String action : r.actionStrings) {
                    sb.append("  ").append(action)
                            .append('\n');
                }
            }
            List<String> kinds = new ArrayList<>(
                    r.sinkCounts.keySet());
            Collections.sort(kinds, new Comparator<String>() {
                @Override public int compare(String a,
                                             String b) {
                    return kindOrder(a) - kindOrder(b);
                }
            });
            for (String kind : kinds) {
                sb.append(kind).append(" (")
                        .append(r.sinkCounts.get(kind))
                        .append(" call site(s)):\n");
                List<Sink> examples =
                        r.sinksByKind.get(kind);
                if (examples != null) {
                    for (Sink sink : examples) {
                        sb.append("  ").append(sink.call)
                                .append("\n    via ")
                                .append(sink.path)
                                .append('\n');
                    }
                }
            }
        }
        return sb.toString();
    }

    private static int kindOrder(String kind) {
        String[] order = {"start activity", "send broadcast",
                "service", "content provider", "network",
                "exec", "reflection/dynamic", "native",
                "file/storage", "intent build",
                "external API"};
        for (int i = 0; i < order.length; i++) {
            if (order[i].equals(kind)) return i;
        }
        return order.length;
    }

    private static String join(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(values.get(i));
        }
        return sb.toString();
    }
}
