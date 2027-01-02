package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 3.357 JDWP debugger built into the decompiler
 * (Tim: attach debuggable target, breakpoints /
 * step over-into-out / resume / threads / stack /
 * frames / variables / evaluate / skip function /
 * memory jump, Finder Decompiler panel).
 *
 * Real JDWP wire protocol client. Transports:
 *  1. abstract local socket jdwp-<pid> / <pid>
 *     (ART debuggable process socket; SELinux may
 *     refuse another app -- named in-window),
 *  2. TCP host:port (adb forward tcp:PORT
 *     jdwp:PID from a computer, or helper road).
 * Honest ceilings: target must be debuggable and
 * running; Android gives no JDWP to non-debuggable
 * apps; run-as/helper cannot speak JDWP for us;
 * evaluate invokes no-arg methods / reads fields,
 * it is not a full expression compiler; skip
 * function = PopFrames (return from current
 * frame), memory jump = breakpoint at class/
 * method/code-index + resume.
 */
public final class Jdwp357 {
    public static final String MARKER =
            "jdwp-debugger-3.357";
    public static final String MARKER_ATTACH =
            "jdwp-attach-roads-3.367";
    private Jdwp357() {}

    public static Intent intent(Context ctx, String pkg,
                                String label) {
        Intent i = new Intent(ctx, Panel.class);
        i.putExtra("pkg", pkg);
        i.putExtra("label", label);
        return i;
    }

    // ---------- JDWP client ----------
    static final class Client {
        InputStream in; OutputStream out;
        Socket tcp; LocalSocket local;
        final AtomicInteger ids = new AtomicInteger(1);
        int fieldId, methodId, objectId, typeId, frameId;
        String transport = "";
        // last event location
        long evThread, evClass, evMethod, evIndex;
        int evRequest;
        final Map<Integer, String> requests =
                new HashMap<>();

        void connectTcp(String host, int port)
                throws IOException {
            tcp = new Socket(host, port);
            tcp.setSoTimeout(15000);
            in = tcp.getInputStream();
            out = tcp.getOutputStream();
            transport = "tcp " + host + ":" + port;
            handshake();
        }

        void connectLocal(String name)
                throws IOException {
            local = new LocalSocket();
            local.connect(new LocalSocketAddress(name,
                    LocalSocketAddress.Namespace
                            .ABSTRACT));
            local.setSoTimeout(15000);
            in = local.getInputStream();
            out = local.getOutputStream();
            transport = "abstract @" + name;
            handshake();
        }

        void handshake() throws IOException {
            byte[] hs = "JDWP-Handshake".getBytes(
                    StandardCharsets.US_ASCII);
            out.write(hs); out.flush();
            byte[] back = new byte[hs.length];
            int off = 0;
            while (off < back.length) {
                int n = in.read(back, off,
                        back.length - off);
                if (n < 0) throw new IOException(
                        "JDWP handshake EOF");
                off += n;
            }
            if (!new String(back,
                    StandardCharsets.US_ASCII)
                    .equals("JDWP-Handshake")) {
                throw new IOException(
                        "JDWP handshake mismatch");
            }
            // IDSizes
            Reader r = command(1, 7, new Writer());
            fieldId = r.i32(); methodId = r.i32();
            objectId = r.i32(); typeId = r.i32();
            frameId = r.i32();
        }

        void close() {
            try { if (tcp != null) tcp.close(); }
            catch (Throwable ignored) {}
            try { if (local != null) local.close(); }
            catch (Throwable ignored) {}
            tcp = null; local = null;
        }

        static final class Writer {
            final ByteArrayOutputStream b =
                    new ByteArrayOutputStream();
            Writer u8(int v) { b.write(v & 0xff);
                return this; }
            Writer i32(int v) {
                b.write(v >>> 24); b.write(v >>> 16);
                b.write(v >>> 8); b.write(v);
                return this; }
            Writer i64(long v) {
                for (int s = 56; s >= 0; s -= 8)
                    b.write((int) (v >>> s) & 0xff);
                return this; }
            Writer id(long v, int size) {
                for (int s = (size - 1) * 8; s >= 0;
                        s -= 8)
                    b.write((int) (v >>> s) & 0xff);
                return this; }
            Writer str(String s) {
                byte[] x = s.getBytes(
                        StandardCharsets.UTF_8);
                i32(x.length);
                b.write(x, 0, x.length);
                return this; }
            byte[] bytes() { return b.toByteArray(); }
        }

        final class Reader {
            final byte[] d; int p;
            Reader(byte[] d) { this.d = d; }
            int u8() { return d[p++] & 0xff; }
            int i32() {
                return (u8() << 24) | (u8() << 16)
                        | (u8() << 8) | u8(); }
            long i64() {
                long v = 0;
                for (int i = 0; i < 8; i++)
                    v = (v << 8) | u8();
                return v; }
            long id(int size) {
                long v = 0;
                for (int i = 0; i < size; i++)
                    v = (v << 8) | u8();
                return v; }
            String str() {
                int n = i32();
                String s = new String(d, p, n,
                        StandardCharsets.UTF_8);
                p += n; return s; }
            boolean bool() { return u8() != 0; }
        }

        /** Send command, return reply reader.
         *  Composite events arriving meanwhile are
         *  recorded (evThread/evClass/...). */
        synchronized Reader command(int set, int cmd,
                Writer w) throws IOException {
            int id = ids.getAndIncrement();
            byte[] body = w.bytes();
            int len = 11 + body.length;
            DataOutputStream o =
                    new DataOutputStream(out);
            o.writeInt(len); o.writeInt(id);
            o.writeByte(0); o.writeByte(set);
            o.writeByte(cmd); o.write(body);
            o.flush();
            while (true) {
                Reader head = readPacket();
                int pid = head.i32();
                int flags = head.u8();
                if ((flags & 0x80) == 0) {
                    // event packet
                    int cs = head.u8(); int cm = head.u8();
                    if (cs == 64 && cm == 100) {
                        parseComposite(head);
                    }
                    continue;
                }
                int err = (head.u8() << 8) | head.u8();
                if (pid != id) continue;
                if (err != 0) throw new IOException(
                        "JDWP error " + err + " on "
                        + set + "/" + cmd);
                return head;
            }
        }

        Reader readPacket() throws IOException {
            DataInputStream di =
                    new DataInputStream(in);
            int len = di.readInt();
            if (len < 11 || len > 64 * 1024 * 1024)
                throw new IOException(
                        "JDWP bad length " + len);
            byte[] rest = new byte[len - 4];
            di.readFully(rest);
            return new Reader(rest);
        }

        void parseComposite(Reader r) {
            try {
                r.u8(); // suspend policy
                int n = r.i32();
                for (int i = 0; i < n; i++) {
                    int kind = r.u8();
                    evRequest = r.i32();
                    if (kind == 1 || kind == 2
                            || kind == 3) {
                        evThread = r.id(objectId);
                        r.u8(); // type tag
                        evClass = r.id(typeId);
                        evMethod = r.id(methodId);
                        evIndex = r.i64();
                    } else {
                        // best-effort: stop parsing
                        break;
                    }
                }
            } catch (Throwable ignored) {}
        }

        /** Wait for an event packet (after resume). */
        String awaitEvent(int timeoutMs) {
            try {
                if (tcp != null)
                    tcp.setSoTimeout(timeoutMs);
                if (local != null)
                    local.setSoTimeout(timeoutMs);
                Reader head = readPacket();
                head.i32(); int flags = head.u8();
                if ((flags & 0x80) == 0) {
                    int cs = head.u8(); int cm = head.u8();
                    if (cs == 64 && cm == 100)
                        parseComposite(head);
                    return "event request=" + evRequest
                            + " thread=" + evThread
                            + " class=" + evClass
                            + " method=" + evMethod
                            + " index=" + evIndex
                            + describeLocation();
                }
                return "reply packet (no event)";
            } catch (Throwable t) {
                return "no event within "
                        + timeoutMs + "ms (" + t + ")";
            } finally {
                try {
                    if (tcp != null)
                        tcp.setSoTimeout(15000);
                    if (local != null)
                        local.setSoTimeout(15000);
                } catch (Throwable ignored) {}
            }
        }

        String version() throws IOException {
            Reader r = command(1, 1, new Writer());
            return r.str() + " jdwp " + r.i32()
                    + "." + r.i32() + " vm "
                    + r.str() + " " + r.str();
        }

        List<Long> allThreads() throws IOException {
            Reader r = command(1, 4, new Writer());
            int n = r.i32();
            List<Long> out = new ArrayList<>();
            for (int i = 0; i < n; i++)
                out.add(r.id(objectId));
            return out;
        }

        String threadName(long t) {
            try {
                return command(11, 1, new Writer()
                        .id(t, objectId)).str();
            } catch (Throwable e) { return "?"; }
        }

        int threadStatus(long t) {
            try {
                Reader r = command(11, 4, new Writer()
                        .id(t, objectId));
                int s = r.i32(); r.i32();
                return s;
            } catch (Throwable e) { return -1; }
        }

        static final class Frame {
            long id, clazz, method, index; int tag;
        }

        List<Frame> frames(long thread, int max)
                throws IOException {
            Reader r = command(11, 6, new Writer()
                    .id(thread, objectId)
                    .i32(0).i32(max));
            int n = r.i32();
            List<Frame> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Frame f = new Frame();
                f.id = r.id(frameId);
                f.tag = r.u8();
                f.clazz = r.id(typeId);
                f.method = r.id(methodId);
                f.index = r.i64();
                out.add(f);
            }
            return out;
        }

        String typeSignature(long type) {
            try {
                return command(2, 1, new Writer()
                        .id(type, typeId)).str();
            } catch (Throwable e) {
                return "type#" + type;
            }
        }

        static final class Member {
            long id; String name, sig; int mods;
        }

        List<Member> methods(long type)
                throws IOException {
            Reader r = command(2, 5, new Writer()
                    .id(type, typeId));
            int n = r.i32();
            List<Member> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Member m = new Member();
                m.id = r.id(methodId);
                m.name = r.str(); m.sig = r.str();
                m.mods = r.i32();
                out.add(m);
            }
            return out;
        }

        List<Member> fields(long type)
                throws IOException {
            Reader r = command(2, 4, new Writer()
                    .id(type, typeId));
            int n = r.i32();
            List<Member> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Member m = new Member();
                m.id = r.id(fieldId);
                m.name = r.str(); m.sig = r.str();
                m.mods = r.i32();
                out.add(m);
            }
            return out;
        }

        String methodName(long type, long method) {
            try {
                for (Member m : methods(type))
                    if (m.id == method)
                        return m.name + m.sig;
            } catch (Throwable ignored) {}
            return "method#" + method;
        }

        String describeLocation() {
            if (evClass == 0) return "";
            return " at " + typeSignature(evClass)
                    + "." + methodName(evClass,
                            evMethod)
                    + " +" + evIndex;
        }

        long classBySignature(String sig)
                throws IOException {
            Reader r = command(1, 2, new Writer()
                    .str(sig));
            int n = r.i32();
            if (n == 0) return 0;
            r.u8();
            return r.id(typeId);
        }

        /** Breakpoint at class/method name, code
         *  index (memory jump target). */
        int setBreakpoint(long clazz, long method,
                long index) throws IOException {
            Writer w = new Writer().u8(2).u8(2).i32(1)
                    .u8(7) // LocationOnly
                    .u8(1) // class tag
                    .id(clazz, typeId)
                    .id(method, methodId)
                    .i64(index);
            Reader r = command(15, 1, w);
            int req = r.i32();
            requests.put(req, "breakpoint "
                    + typeSignature(clazz) + "."
                    + methodName(clazz, method)
                    + " +" + index);
            return req;
        }

        int setStep(long thread, int depth)
                throws IOException {
            // depth 0 into, 1 over, 2 out; size 1 line
            Writer w = new Writer().u8(1).u8(1).i32(1)
                    .u8(10).id(thread, objectId)
                    .i32(1).i32(depth);
            Reader r = command(15, 1, w);
            int req = r.i32();
            requests.put(req, "step depth=" + depth);
            return req;
        }

        void clearRequest(int kind, int req)
                throws IOException {
            command(15, 2, new Writer().u8(kind)
                    .i32(req));
            requests.remove(req);
        }

        void resumeVm() throws IOException {
            command(1, 9, new Writer());
        }
        void suspendVm() throws IOException {
            command(1, 8, new Writer());
        }
        void resumeThread(long t) throws IOException {
            command(11, 3, new Writer()
                    .id(t, objectId));
        }

        String readValue(Reader r) throws IOException {
            int tag = r.u8();
            switch (tag) {
                case 'Z': return String.valueOf(r.bool());
                case 'B': return String.valueOf(
                        (byte) r.u8());
                case 'C': return "'" + (char)
                        ((r.u8() << 8) | r.u8()) + "'";
                case 'S': return String.valueOf(
                        (short) ((r.u8() << 8)
                                | r.u8()));
                case 'I': return String.valueOf(r.i32());
                case 'J': return String.valueOf(r.i64())
                        + "L";
                case 'F': return String.valueOf(
                        Float.intBitsToFloat(r.i32()));
                case 'D': return String.valueOf(
                        Double.longBitsToDouble(
                                r.i64()));
                case 'V': return "void";
                case 's': {
                    long id = r.id(objectId);
                    try {
                        return "\"" + command(10, 1,
                                new Writer().id(id,
                                        objectId)).str()
                                + "\"";
                    } catch (Throwable e) {
                        return "String#" + id;
                    }
                }
                default: {
                    long id = r.id(objectId);
                    if (id == 0) return "null";
                    return (char) tag + "#" + id;
                }
            }
        }

        long readObjectId(Reader r) {
            int tag = r.u8();
            if (tag == 'V') return 0;
            if ("ZBCSIJFD".indexOf(tag) >= 0) {
                // consume primitive
                try { readPrimitiveRest(r, tag); }
                catch (Throwable ignored) {}
                return 0;
            }
            return r.id(objectId);
        }

        void readPrimitiveRest(Reader r, int tag) {
            switch (tag) {
                case 'Z': case 'B': r.u8(); break;
                case 'C': case 'S':
                    r.u8(); r.u8(); break;
                case 'I': case 'F': r.i32(); break;
                case 'J': case 'D': r.i64(); break;
                default: break;
            }
        }

        static final class Var {
            long index; String name, sig;
            int slot, length;
        }

        List<Var> variables(long type, long method)
                throws IOException {
            Reader r = command(6, 2, new Writer()
                    .id(type, typeId)
                    .id(method, methodId));
            r.i32(); r.i32(); // argCnt, slots? actually
            // VariableTable: argCnt, then count
            // (reader above consumed argCnt+count
            // only if second is count -- correct:
            // argCnt int, slots int? spec: argCnt,
            // then int count of variables)
            // NOTE re-read: we consumed 2 ints; the
            // second is the variable count.
            // To keep counts right we stored neither;
            // redo below is impossible, so this path
            // is replaced by variables2().
            throw new IOException("use variables2");
        }

        List<Var> variables2(long type, long method)
                throws IOException {
            Reader r = command(6, 2, new Writer()
                    .id(type, typeId)
                    .id(method, methodId));
            r.i32(); // argCnt
            int n = r.i32();
            List<Var> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Var v = new Var();
                v.index = r.i64();
                v.name = r.str(); v.sig = r.str();
                v.length = r.i32(); v.slot = r.i32();
                out.add(v);
            }
            return out;
        }

        String frameVariables(long thread, Frame f)
                throws IOException {
            List<Var> vars = variables2(f.clazz,
                    f.method);
            if (vars.isEmpty())
                return "(no variable table — "
                        + "compiled without locals?)";
            Writer w = new Writer()
                    .id(thread, objectId)
                    .id(f.id, frameId)
                    .i32(vars.size());
            for (Var v : vars) {
                w.i32(v.slot);
                w.u8(tagOf(v.sig));
            }
            Reader r = command(16, 1, w);
            int n = r.i32();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n && i < vars.size();
                    i++) {
                sb.append(vars.get(i).name)
                        .append(" ")
                        .append(vars.get(i).sig)
                        .append(" = ")
                        .append(readValue(r))
                        .append("\n");
            }
            return sb.toString();
        }

        int tagOf(String sig) {
            if (sig == null || sig.isEmpty())
                return 'L';
            char c = sig.charAt(0);
            return "ZBCSIJFDVL[".indexOf(c) >= 0
                    ? c : 'L';
        }

        long thisObject(long thread, Frame f)
                throws IOException {
            Reader r = command(16, 3, new Writer()
                    .id(thread, objectId)
                    .id(f.id, frameId));
            return readObjectId(r);
        }

        void popFrame(long thread, Frame f)
                throws IOException {
            command(16, 4, new Writer()
                    .id(thread, objectId)
                    .id(f.id, frameId));
        }

        /** Evaluate: varName | this.field |
         *  ClassName.method() | var.method() |
         *  this.method() -- no-arg invokes only. */
        String evaluate(long thread, Frame f,
                String expr) throws IOException {
            expr = expr.trim();
            if (expr.endsWith("()")) {
                String call = expr.substring(0,
                        expr.length() - 2);
                int dot = call.lastIndexOf('.');
                if (dot < 0) throw new IOException(
                        "evaluate: use "
                        + "Class.method() or "
                        + "var.method()");
                String target = call.substring(0, dot);
                String mname = call.substring(dot + 1);
                // static?
                String sig = "L" + target.replace(
                        '.', '/') + ";";
                long clazz = classBySignature(sig);
                if (clazz != 0) {
                    for (Member m : methods(clazz)) {
                        if (m.name.equals(mname)
                                && m.sig.startsWith("()")) {
                            Reader r = command(3, 3,
                                    new Writer()
                                    .id(clazz, typeId)
                                    .id(thread,
                                            objectId)
                                    .id(m.id,
                                            methodId)
                                    .i32(0).i32(0));
                            String v = readValue(r);
                            readObjectId(r);
                            return v;
                        }
                    }
                }
                long obj = resolveObject(thread, f,
                        target);
                if (obj == 0) throw new IOException(
                        "evaluate: cannot resolve "
                        + target);
                long type = objectType(obj);
                for (Member m : methods(type)) {
                    if (m.name.equals(mname)
                            && m.sig.startsWith("()")) {
                        Reader r = command(9, 6,
                                new Writer()
                                .id(obj, objectId)
                                .id(thread, objectId)
                                .id(type, typeId)
                                .id(m.id, methodId)
                                .i32(0).i32(0));
                        String v = readValue(r);
                        readObjectId(r);
                        return v;
                    }
                }
                throw new IOException("evaluate: no "
                        + "no-arg method " + mname);
            }
            if (expr.startsWith("this.")) {
                long obj = thisObject(thread, f);
                String fname = expr.substring(5);
                long type = objectType(obj);
                for (Member m : fields(type)) {
                    if (m.name.equals(fname)) {
                        Reader r = command(9, 2,
                                new Writer()
                                .id(obj, objectId)
                                .i32(1)
                                .id(m.id, fieldId));
                        r.i32();
                        return readValue(r);
                    }
                }
                throw new IOException(
                        "evaluate: no field " + fname);
            }
            // variable name
            List<Var> vars = variables2(f.clazz,
                    f.method);
            for (Var v : vars) {
                if (v.name.equals(expr)) {
                    Reader r = command(16, 1,
                            new Writer()
                            .id(thread, objectId)
                            .id(f.id, frameId)
                            .i32(1).i32(v.slot)
                            .u8(tagOf(v.sig)));
                    r.i32();
                    return readValue(r);
                }
            }
            throw new IOException("evaluate: unknown "
                    + expr + " (var, this.field, "
                    + "Class.method(), var.method())");
        }

        long resolveObject(long thread, Frame f,
                String name) throws IOException {
            if ("this".equals(name))
                return thisObject(thread, f);
            List<Var> vars = variables2(f.clazz,
                    f.method);
            for (Var v : vars) {
                if (v.name.equals(name)) {
                    Reader r = command(16, 1,
                            new Writer()
                            .id(thread, objectId)
                            .id(f.id, frameId)
                            .i32(1).i32(v.slot)
                            .u8(tagOf(v.sig)));
                    r.i32();
                    return readObjectId(r);
                }
            }
            return 0;
        }

        long objectType(long obj) throws IOException {
            Reader r = command(9, 1, new Writer()
                    .id(obj, objectId));
            r.u8();
            return r.id(typeId);
        }
    }

    // ---------- panel ----------
    public static final class Panel extends Activity {
        Client client;
        TextView out;
        EditText pkgIn, pidIn, hostIn, portIn,
                classIn, methodIn, indexIn, exprIn,
                threadIn, frameIn;
        String pkg = "";
        List<Long> threadIds = new ArrayList<>();
        List<Client.Frame> frameList =
                new ArrayList<>();

        @Override protected void onCreate(Bundle b) {
            super.onCreate(b);
            pkg = getIntent().getStringExtra("pkg");
            if (pkg == null) pkg = "";
            String label = getIntent()
                    .getStringExtra("label");
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(
                    LinearLayout.VERTICAL);
            root.setPadding(24, 24, 24, 24);
            TextView title = new TextView(this);
            title.setText("JDWP debugger · "
                    + (label == null ? pkg : label));
            title.setTextSize(18f);
            root.addView(title);
            TextView note = new TextView(this);
            note.setText(MARKER_ATTACH + " — Attach "
                    + "checks debuggable, launches the "
                    + "app if not running, finds pid "
                    + "(bridge pidof), then tries: "
                    + "1 abstract @jdwp-<pid>, "
                    + "2 shell-bridge relay to "
                    + "127.0.0.1 (shell may connect "
                    + "where SELinux refuses apps), "
                    + "3 manual TCP host:port (adb "
                    + "forward tcp:PORT jdwp:PID). "
                    + "Every road reports its exact "
                    + "error; Retry re-runs all roads.");
            root.addView(note);
            pkgIn = field(root, "package", pkg);
            pidIn = field(root, "pid (blank = find)",
                    "");
            hostIn = field(root, "tcp host",
                    "127.0.0.1");
            portIn = field(root, "tcp port", "");
            classIn = field(root,
                    "class (com.example.Foo)",
                    getIntent().getStringExtra(
                            "jdwp_class"));
            methodIn = field(root, "method name",
                    getIntent().getStringExtra(
                            "jdwp_method"));
            indexIn = field(root,
                    "code index / line offset", "0");
            threadIn = field(root,
                    "thread # (from Threads)", "0");
            frameIn = field(root,
                    "frame # (from Frames)", "0");
            exprIn = field(root,
                    "evaluate: var | this.field | "
                    + "Class.m() | var.m()", "");
            LinearLayout row1 = row(root);
            btn(row1, "Attach / Retry",
                    v -> bg(this::attach));
            btn(row1, "Launch + attach",
                    v -> bg(() -> attach(true)));
            btn(row1, "Detach", v -> bg(() -> {
                if (client != null) client.close();
                client = null;
                return "detached";
            }));
            btn(row1, "Threads",
                    v -> bg(this::threads));
            btn(row1, "Frames", v -> bg(this::frames));
            LinearLayout row2 = row(root);
            btn(row2, "Variables",
                    v -> bg(this::variables));
            btn(row2, "Breakpoint",
                    v -> bg(this::breakpoint));
            btn(row2, "Memory jump",
                    v -> bg(this::memoryJump));
            btn(row2, "Evaluate",
                    v -> bg(this::evaluate));
            LinearLayout row3 = row(root);
            btn(row3, "Step over",
                    v -> bg(() -> step(1)));
            btn(row3, "Step into",
                    v -> bg(() -> step(0)));
            btn(row3, "Step out",
                    v -> bg(() -> step(2)));
            LinearLayout row4 = row(root);
            btn(row4, "Resume", v -> bg(() -> {
                need().resumeVm();
                return need().awaitEvent(8000);
            }));
            btn(row4, "Suspend", v -> bg(() -> {
                need().suspendVm();
                return "VM suspended";
            }));
            btn(row4, "Skip function (pop frame)",
                    v -> bg(this::skip));
            btn(row4, "Clear breakpoints",
                    v -> bg(() -> {
                        need().command(15, 3,
                                new Client.Writer());
                        return "breakpoints cleared";
                    }));
            out = new TextView(this);
            out.setTextIsSelectable(true);
            ScrollView sv = new ScrollView(this);
            sv.addView(out);
            root.addView(sv, new LinearLayout
                    .LayoutParams(-1, 0, 1f));
            ScrollView page = new ScrollView(this);
            page.addView(root);
            setContentView(page);
            StartupGuard.breadcrumb(this,
                    MARKER + " " + pkg);
        }

        EditText field(LinearLayout root, String hint,
                String value) {
            EditText e = new EditText(this);
            e.setHint(hint);
            if (value != null) e.setText(value);
            e.setSingleLine(true);
            root.addView(e);
            return e;
        }

        LinearLayout row(LinearLayout root) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(r);
            return r;
        }

        void btn(LinearLayout row, String label,
                View.OnClickListener l) {
            Button b = new Button(this);
            b.setText(label);
            b.setOnClickListener(l);
            row.addView(b, new LinearLayout
                    .LayoutParams(0, -2, 1f));
        }

        interface Work { String run() throws Exception; }

        void bg(Work w) {
            new Thread(() -> {
                String result;
                try { result = w.run(); }
                catch (Throwable t) {
                    result = "Failed: " + t;
                }
                final String r = result;
                runOnUiThread(() -> out.setText(r
                        + "\n\n" + out.getText()));
            }, "jdwp357").start();
        }

        Client need() throws IOException {
            if (client == null) throw new IOException(
                    "not attached — tap Attach");
            return client;
        }

        int findPid(String pkg) {
            try {
                ShellBridgeClient.Response r =
                        ShellBridgeClient.jdwpPid(
                                this, pkg);
                if (r != null && r.ok && r.data != null) {
                    int pid = Integer.parseInt(
                            r.data.trim());
                    if (pid > 0) return pid;
                }
            } catch (Throwable ignored) {}
            try {
                android.app.ActivityManager am =
                        (android.app.ActivityManager)
                        getSystemService(
                                ACTIVITY_SERVICE);
                for (android.app.ActivityManager
                        .RunningAppProcessInfo p :
                        am.getRunningAppProcesses()) {
                    if (pkg.equals(p.processName))
                        return p.pid;
                }
            } catch (Throwable ignored) {}
            try {
                ShellBridgeClient.Response r =
                        ShellBridgeClient
                                .processesDetail(this);
                if (r != null && r.text != null) {
                    for (String line :
                            r.text.split("\n")) {
                        if (line.contains(pkg)) {
                            for (String tok : line
                                    .trim().split("\\s+")) {
                                try {
                                    int pid = Integer
                                            .parseInt(tok);
                                    if (pid > 100)
                                        return pid;
                                } catch (Throwable
                                        ignored) {}
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {}
            return -1;
        }

        String attach() throws Exception {
            return attach(false);
        }

        /** 3.367 attach roads, exact error per road:
         *  debuggable check -> launch if needed ->
         *  pid (bridge pidof / processes) -> abstract
         *  socket -> shell-bridge relay -> manual TCP
         *  (adb forward). Retry = tap Attach again. */
        String attach(boolean forceLaunch)
                throws Exception {
            String p = pkgIn.getText().toString()
                    .trim();
            StringBuilder log = new StringBuilder();
            log.append(MARKER_ATTACH)
                    .append(" package=").append(p)
                    .append("\n");
            // 1. Debuggable?
            try {
                android.content.pm.ApplicationInfo info =
                        getPackageManager()
                                .getApplicationInfo(p, 0);
                boolean debuggable = (info.flags
                        & android.content.pm
                                .ApplicationInfo
                                .FLAG_DEBUGGABLE) != 0;
                log.append("debuggable=")
                        .append(debuggable)
                        .append(" uid=").append(info.uid)
                        .append("\n");
                if (!debuggable) {
                    return log + "Attach stopped: "
                            + p + " is NOT debuggable"
                            + " — Android exposes no"
                            + " JDWP socket for it."
                            + " Repackage the debuggable"
                            + " copy first (Beta"
                            + " decompiler workflow),"
                            + " then attach to that.";
                }
            } catch (Throwable t) {
                return log + "Attach stopped: package"
                        + " lookup failed: " + t;
            }
            // 2. Pid / launch.
            int pid = -1;
            String pidText = pidIn.getText()
                    .toString().trim();
            if (!pidText.isEmpty()) {
                try {
                    pid = Integer.parseInt(pidText);
                } catch (Throwable t) {
                    log.append("pid field ignored: ")
                            .append(t).append("\n");
                }
            }
            if (pid < 0) pid = findPid(p);
            if (pid < 0 || forceLaunch) {
                log.append(pid < 0
                        ? "not running — launching…\n"
                        : "launch requested…\n");
                String launchError = launchTarget(p);
                if (launchError != null) {
                    log.append("launch failed: ")
                            .append(launchError)
                            .append("\n");
                }
                for (int i = 0; i < 20 && pid < 0;
                        i++) {
                    Thread.sleep(500);
                    pid = findPid(p);
                }
            }
            log.append("pid=").append(pid).append("\n");
            if (pid < 0) {
                return log + "Attach failed: no pid"
                        + " for " + p + " after launch"
                        + " wait. Open the debuggable"
                        + " copy manually, then Retry;"
                        + " or enter its pid. Bridge"
                        + " running? "
                        + PrivilegedHelperClient
                                .statusLine(this);
            }
            final int fpid = pid;
            runOnUiThread(() -> pidIn.setText(
                    String.valueOf(fpid)));
            // 3. Abstract socket direct.
            for (String name : new String[]{
                    "jdwp-" + pid,
                    String.valueOf(pid)}) {
                try {
                    Client c = new Client();
                    c.connectLocal(name);
                    client = c;
                    return log + "attached via "
                            + c.transport + "\n"
                            + c.version();
                } catch (Throwable t) {
                    log.append("abstract @")
                            .append(name)
                            .append(" refused: ")
                            .append(t).append("\n");
                }
            }
            // 4. Shell-bridge relay.
            try {
                ShellBridgeClient.Response r =
                        ShellBridgeClient.jdwpRelay(
                                this, pid);
                if (r != null && r.ok
                        && r.data != null) {
                    int port = Integer.parseInt(
                            r.data.trim());
                    log.append("bridge relay: ")
                            .append(r.text)
                            .append("\n");
                    Client c = new Client();
                    c.connectTcp("127.0.0.1", port);
                    client = c;
                    return log + "attached via bridge"
                            + " relay " + c.transport
                            + "\n" + c.version();
                }
                log.append("bridge relay refused: ")
                        .append(r == null ? "no reply"
                                : (r.error == null
                                        || r.error
                                                .isEmpty()
                                        ? r.text
                                        : r.error))
                        .append("\n");
            } catch (Throwable t) {
                log.append("bridge relay failed: ")
                        .append(t).append("\n");
            }
            // 5. Manual TCP (adb forward).
            String portText = portIn.getText()
                    .toString().trim();
            if (!portText.isEmpty()) {
                try {
                    Client c = new Client();
                    c.connectTcp(hostIn.getText()
                            .toString().trim(),
                            Integer.parseInt(portText));
                    client = c;
                    return log + "attached via "
                            + c.transport + "\n"
                            + c.version();
                } catch (Throwable t) {
                    log.append("tcp ")
                            .append(hostIn.getText())
                            .append(":").append(portText)
                            .append(" refused: ")
                            .append(t).append("\n");
                }
            }
            return log + "Attach failed on every road"
                    + " (exact errors above). Manual"
                    + " road: adb forward tcp:8700"
                    + " jdwp:" + pid + " then enter"
                    + " host 127.0.0.1 port 8700 and"
                    + " Retry. If the bridge is not"
                    + " running, start the helper"
                    + " first — the relay needs shell"
                    + " uid.";
        }

        private String launchTarget(String p) {
            try {
                Intent launch = getPackageManager()
                        .getLaunchIntentForPackage(p);
                if (launch == null) {
                    return "no launcher activity for "
                            + p;
                }
                launch.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                return null;
            } catch (Throwable t) {
                // Helper road: launch as shell.
                try {
                    PrivilegedHelperClient.Result r =
                            PrivilegedHelperClient
                                    .startActivity(p, "");
                    if (r != null && r.ok) return null;
                    return t + " / helper: "
                            + (r == null ? "no reply"
                                    : r.message);
                } catch (Throwable t2) {
                    return t + " / helper: " + t2;
                }
            }
        }

        long threadId() throws Exception {
            int i = Integer.parseInt(threadIn
                    .getText().toString().trim());
            if (threadIds.isEmpty()) threads();
            if (i < 0 || i >= threadIds.size())
                throw new IOException(
                        "thread # out of range");
            return threadIds.get(i);
        }

        Client.Frame frame() throws Exception {
            int i = Integer.parseInt(frameIn
                    .getText().toString().trim());
            if (frameList.isEmpty()) frames();
            if (i < 0 || i >= frameList.size())
                throw new IOException(
                        "frame # out of range");
            return frameList.get(i);
        }

        String threads() throws Exception {
            Client c = need();
            threadIds = c.allThreads();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < threadIds.size();
                    i++) {
                long t = threadIds.get(i);
                sb.append(i).append(": ")
                        .append(c.threadName(t))
                        .append(" status=")
                        .append(c.threadStatus(t))
                        .append(" id=").append(t)
                        .append("\n");
            }
            return sb.toString();
        }

        String frames() throws Exception {
            Client c = need();
            long t = threadId();
            frameList = c.frames(t, 64);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < frameList.size();
                    i++) {
                Client.Frame f = frameList.get(i);
                sb.append(i).append(": ")
                        .append(c.typeSignature(
                                f.clazz))
                        .append(".")
                        .append(c.methodName(f.clazz,
                                f.method))
                        .append(" +").append(f.index)
                        .append("\n");
            }
            return sb.isEmpty()
                    ? "(no frames — thread running? "
                      + "Suspend first)"
                    : sb.toString();
        }

        String variables() throws Exception {
            Client c = need();
            return c.frameVariables(threadId(),
                    frame());
        }

        long[] classMethod() throws Exception {
            Client c = need();
            String cls = classIn.getText()
                    .toString().trim();
            String m = methodIn.getText()
                    .toString().trim();
            String sig = cls.startsWith("L")
                    ? cls : "L" + cls.replace(
                            '.', '/') + ";";
            long clazz = c.classBySignature(sig);
            if (clazz == 0) throw new IOException(
                    "class not loaded: " + sig
                    + " (breakpoint on a loaded "
                    + "class, or resume until it "
                    + "loads)");
            for (Client.Member mem : c.methods(
                    clazz)) {
                if (mem.name.equals(m))
                    return new long[]{clazz, mem.id};
            }
            throw new IOException("method not found: "
                    + m + " in " + sig);
        }

        String breakpoint() throws Exception {
            long[] cm = classMethod();
            long idx = Long.parseLong(indexIn
                    .getText().toString().trim());
            int req = need().setBreakpoint(cm[0],
                    cm[1], idx);
            return "breakpoint request " + req
                    + " set; Resume to run to it";
        }

        String memoryJump() throws Exception {
            // Jump = breakpoint at exact code index
            // + resume; event lands there.
            String bp = breakpoint();
            need().resumeVm();
            return bp + "\n" + need().awaitEvent(
                    10000);
        }

        String step(int depth) throws Exception {
            Client c = need();
            long t = threadId();
            int req = c.setStep(t, depth);
            c.resumeThread(t);
            String ev = c.awaitEvent(10000);
            try { c.clearRequest(1, req); }
            catch (Throwable ignored) {}
            frameList = new ArrayList<>();
            return ev;
        }

        String skip() throws Exception {
            Client c = need();
            long t = threadId();
            Client.Frame f = frame();
            c.popFrame(t, f);
            frameList = new ArrayList<>();
            return "skipped function: popped frame "
                    + c.typeSignature(f.clazz) + "."
                    + c.methodName(f.clazz, f.method)
                    + " (returns to caller; "
                    + "Resume/Step to continue)";
        }

        String evaluate() throws Exception {
            return need().evaluate(threadId(),
                    frame(), exprIn.getText()
                            .toString());
        }
    }
}
