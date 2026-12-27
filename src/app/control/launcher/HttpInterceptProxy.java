/* M1 provenance: exact-patch-java. Verbatim from patches/src/HttpInterceptProxy.java. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * A small intercepting HTTP proxy for the decompiler's network
 * monitor (new in 3.148). Pure Java — no Android classes — so the
 * harness runs the exact shipping engine on the JVM.
 *
 * What it can honestly do:
 *  - Plain HTTP: full request/response capture, rules-based
 *    modification (replace / drop), edit-and-resend.
 *  - HTTPS via CONNECT: by default a byte-counting tunnel
 *    (endpoint, bytes in/out, timing — payload stays encrypted).
 *    When a {@link MitmCertificates} CA is supplied and MITM is
 *    enabled, TLS is terminated with a leaf certificate signed by
 *    Control's monitoring CA and the inner HTTP gets the same
 *    capture/modify treatment. That only works for clients that
 *    trust the CA: the debuggable copy (user CAs trusted by
 *    default), not release apps on API 24+, and never apps that
 *    pin certificates. A failed MITM handshake falls back to
 *    reporting the failure on that exchange; it never silently
 *    downgrades the client's TLS.
 *  - Raw IP/UDP packet editing is NOT offered: without root
 *    there is no road to rewrite another app's packets, and this
 *    class does not pretend otherwise.
 *
 * Bodies are capped ({@link #MAX_BODY}) for capture; larger
 * bodies stream through unmodified and are marked truncated.
 * Rules are line-based, phone-friendly:
 * <pre>
 *   old-text =&gt; new-text     replace in request+response text
 *   drop: example.com/ads    answer 403 instead of forwarding
 *   # comment
 * </pre>
 */
public final class HttpInterceptProxy {

    public static final int MAX_BODY = 1024 * 1024;
    private static final int MAX_HEAD = 64 * 1024;

    /** One captured exchange, inbound and outbound. */
    public static final class Exchange {
        public final long id;
        public final long timeMs;
        public volatile String method = "";
        public volatile String host = "";
        public volatile String path = "";
        public volatile boolean tls;
        public volatile boolean mitm;
        public volatile int status = -1;
        public volatile long bytesOut; // client -> origin
        public volatile long bytesIn;  // origin -> client
        public volatile boolean modified;
        public volatile boolean dropped;
        public volatile boolean truncated;
        public volatile String note = "";
        public volatile String requestHead = "";
        public volatile String requestBody = "";
        public volatile String responseHead = "";
        public volatile String responseBody = "";

        Exchange(long id, long timeMs) {
            this.id = id;
            this.timeMs = timeMs;
        }

        public String title() {
            StringBuilder sb = new StringBuilder();
            sb.append(method.isEmpty() ? "CONNECT" : method).append(' ');
            sb.append(tls ? "https://" : "http://").append(host).append(path);
            if (status > 0) sb.append(" -> ").append(status);
            if (dropped) sb.append(" [dropped]");
            else if (modified) sb.append(" [modified]");
            if (tls && !mitm) sb.append(" [tunnel]");
            if (mitm) sb.append(" [mitm]");
            return sb.toString();
        }

        public String detail() {
            return title() + "\nbytes out " + bytesOut + " · in " + bytesIn
                    + (note.isEmpty() ? "" : "\n" + note)
                    + "\n\n--- request ---\n" + requestHead
                    + (requestBody.isEmpty() ? "" : "\n" + requestBody)
                    + "\n\n--- response ---\n" + responseHead
                    + (responseBody.isEmpty() ? "" : "\n" + responseBody);
        }
    }

    /** One modification rule. */
    public static final class Rule {
        public final boolean drop;
        public final String match;
        public final String replacement; // null when drop

        Rule(boolean drop, String match, String replacement) {
            this.drop = drop;
            this.match = match;
            this.replacement = replacement;
        }
    }

    /** Parse rules text; blank lines and # comments are skipped,
     *  malformed lines are ignored (the UI shows the count). */
    public static List<Rule> parseRules(String text) {
        List<Rule> out = new ArrayList<>();
        if (text == null) return out;
        for (String line : text.split("\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            if (t.toLowerCase(Locale.US).startsWith("drop:")) {
                String m = t.substring(5).trim();
                if (!m.isEmpty()) out.add(new Rule(true, m, null));
                continue;
            }
            int arrow = t.indexOf("=>");
            if (arrow > 0) {
                String m = t.substring(0, arrow).trim();
                String r = t.substring(arrow + 2).trim();
                if (!m.isEmpty()) out.add(new Rule(false, m, r));
            }
        }
        return out;
    }

    /** Apply replace rules to text; returns the result and sets
     *  {@code changed[0]} when anything was replaced. */
    public static String applyRules(String text, List<Rule> rules,
                                    boolean[] changed) {
        if (text == null || rules == null) return text;
        String out = text;
        for (Rule r : rules) {
            if (!r.drop && out.contains(r.match)) {
                out = out.replace(r.match, r.replacement);
                if (changed != null) changed[0] = true;
            }
        }
        return out;
    }

    public static boolean isDropped(String hostAndPath, List<Rule> rules) {
        if (rules == null) return false;
        for (Rule r : rules) {
            if (r.drop && hostAndPath.contains(r.match)) return true;
        }
        return false;
    }

    public interface Listener {
        void onExchange(Exchange exchange);
    }

    /** How origin connections are opened. The default opens real
     *  sockets (TLS via the platform default factory); the JVM
     *  harness injects in-memory pipes because its sandbox blocks
     *  TCP, exercising the same capture/modify code. */
    public interface OriginConnector {
        Socket connect(String host, int port, boolean tls)
                throws IOException;
    }

    private static final OriginConnector REAL_CONNECTOR =
            new OriginConnector() {
                @Override public Socket connect(String host, int port,
                                                boolean tls)
                        throws IOException {
                    return tls
                            ? SSLSocketFactory.getDefault()
                                    .createSocket(host, port)
                            : new Socket(host, port);
                }
            };

    private volatile OriginConnector connector = REAL_CONNECTOR;

    public void setOriginConnector(OriginConnector connector) {
        this.connector = connector == null ? REAL_CONNECTOR : connector;
    }

    private final int port;
    private final MitmCertificates mitm; // null = tunnel only
    private volatile boolean mitmEnabled;
    private volatile List<Rule> rules = Collections.emptyList();
    private final List<Exchange> exchanges = new CopyOnWriteArrayList<>();
    private volatile Listener listener;
    private ServerSocket server;
    private ExecutorService pool;
    private volatile boolean running;
    private long nextId = 1;

    public HttpInterceptProxy(int port, MitmCertificates mitm) {
        this.port = port;
        this.mitm = mitm;
    }

    public void setRules(List<Rule> rules) {
        this.rules = rules == null ? Collections.<Rule>emptyList() : rules;
    }

    public void setMitmEnabled(boolean enabled) {
        this.mitmEnabled = enabled && mitm != null;
    }

    public boolean isMitmEnabled() {
        return mitmEnabled;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public List<Exchange> exchanges() {
        return exchanges;
    }

    public boolean isRunning() {
        return running;
    }

    public int port() {
        return server != null ? server.getLocalPort() : port;
    }

    public synchronized void start() throws IOException {
        if (running) return;
        server = new ServerSocket(port, 50,
                InetAddress.getByName("127.0.0.1"));
        pool = Executors.newCachedThreadPool();
        running = true;
        Thread accept = new Thread(new Runnable() {
            @Override public void run() {
                while (running) {
                    try {
                        final Socket client = server.accept();
                        pool.execute(new Runnable() {
                            @Override public void run() {
                                handle(client);
                            }
                        });
                    } catch (IOException e) {
                        if (running) {
                            // one failed accept must not kill the proxy
                            try { Thread.sleep(50); }
                            catch (InterruptedException ignored) {}
                        }
                    }
                }
            }
        }, "control-intercept-proxy");
        accept.setDaemon(true);
        accept.start();
    }

    public synchronized void stop() {
        running = false;
        if (server != null) {
            try { server.close(); } catch (IOException ignored) {}
            server = null;
        }
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
    }

    private Exchange newExchange() {
        Exchange e;
        synchronized (this) {
            e = new Exchange(nextId++, System.currentTimeMillis());
        }
        exchanges.add(e);
        if (exchanges.size() > 300) exchanges.remove(0);
        return e;
    }

    private void publish(Exchange e) {
        Listener l = listener;
        if (l != null) l.onExchange(e);
    }

    /** Harness entry: run one client connection synchronously. */
    void handleForTest(Socket client) {
        handle(client);
    }

    private void handle(Socket client) {
        Exchange exchange = newExchange();
        try {
            client.setSoTimeout(30000);
            InputStream in = client.getInputStream();
            String head = readHead(in);
            if (head == null) {
                exchanges.remove(exchange);
                return;
            }
            String firstLine = head.split("\r\n", 2)[0];
            String[] parts = firstLine.split(" ");
            if (parts.length < 2) {
                exchanges.remove(exchange);
                return;
            }
            exchange.method = parts[0];
            if ("CONNECT".equalsIgnoreCase(parts[0])) {
                handleConnect(client, in, parts[1], exchange);
            } else {
                handleHttp(client, in, head, exchange, false, null);
            }
        } catch (Exception e) {
            exchange.note = "proxy error: " + e.getClass().getSimpleName()
                    + ": " + e.getMessage();
            publish(exchange);
        } finally {
            try { client.close(); } catch (IOException ignored) {}
        }
    }

    private void handleConnect(Socket client, InputStream in,
                               String authority, Exchange exchange)
            throws Exception {
        String host = authority;
        int targetPort = 443;
        int colon = authority.lastIndexOf(':');
        if (colon > 0) {
            host = authority.substring(0, colon);
            targetPort = parseInt(authority.substring(colon + 1), 443);
        }
        exchange.host = host;
        exchange.tls = true;
        exchange.requestHead = "CONNECT " + authority;
        if (isDropped(host, rules)) {
            exchange.dropped = true;
            exchange.status = 403;
            writeAscii(client.getOutputStream(),
                    "HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\n\r\n");
            publish(exchange);
            return;
        }
        OutputStream out = client.getOutputStream();
        writeAscii(out, "HTTP/1.1 200 Connection Established\r\n\r\n");
        out.flush();
        if (mitmEnabled && mitm != null) {
            try {
                SSLContext ctx = mitm.serverContextFor(host);
                SSLSocketFactory f = ctx.getSocketFactory();
                SSLSocket tlsClient = (SSLSocket) f.createSocket(
                        client, host, targetPort, false);
                tlsClient.setUseClientMode(false);
                tlsClient.setSoTimeout(30000);
                tlsClient.startHandshake();
                exchange.mitm = true;
                InputStream tlsIn = tlsClient.getInputStream();
                String innerHead = readHead(tlsIn);
                if (innerHead != null) {
                    handleHttp(tlsClient, tlsIn, innerHead, exchange,
                            true, host);
                }
                publish(exchange);
                return;
            } catch (Exception e) {
                exchange.note = "MITM handshake failed (client does not "
                        + "trust the monitoring CA, or pins certificates): "
                        + e.getMessage();
                publish(exchange);
                return;
            }
        }
        // Tunnel: count bytes both ways, payload stays encrypted.
        Socket origin = new Socket(host, targetPort);
        try {
            origin.setSoTimeout(30000);
            final InputStream originIn = origin.getInputStream();
            final OutputStream clientOut = out;
            Thread pump = new Thread(new Runnable() {
                @Override public void run() {
                    exchange.bytesIn += pumpBytes(originIn, clientOut);
                }
            }, "control-proxy-tunnel-in");
            pump.setDaemon(true);
            pump.start();
            exchange.bytesOut += pumpBytes(in, origin.getOutputStream());
            pump.join(2000);
        } finally {
            try { origin.close(); } catch (IOException ignored) {}
        }
        publish(exchange);
    }

    /**
     * One HTTP request/response, plain or inside MITM TLS.
     * {@code tlsHost} non-null means the request target is a path
     * and the origin is that host over TLS.
     */
    private void handleHttp(Socket client, InputStream in, String head,
                            Exchange exchange, boolean tls,
                            String tlsHost) throws Exception {
        String firstLine = head.split("\r\n", 2)[0];
        String[] parts = firstLine.split(" ");
        exchange.method = parts[0];
        String target = parts.length > 1 ? parts[1] : "/";
        String host;
        int targetPort;
        String path;
        if (tls) {
            host = tlsHost;
            targetPort = 443;
            path = target;
        } else {
            // absolute-form: http://host[:port]/path
            String rest = target.replaceFirst("(?i)^http://", "");
            int slash = rest.indexOf('/');
            String authority = slash < 0 ? rest : rest.substring(0, slash);
            path = slash < 0 ? "/" : rest.substring(slash);
            int colon = authority.lastIndexOf(':');
            if (colon > 0) {
                host = authority.substring(0, colon);
                targetPort = parseInt(authority.substring(colon + 1), 80);
            } else {
                host = authority;
                targetPort = 80;
            }
        }
        exchange.host = host;
        exchange.path = path;
        exchange.tls = tls;

        int contentLength = headerInt(head, "Content-Length", 0);
        byte[] requestBody = readBody(in, contentLength, exchange);
        String requestHead = rewriteHead(head, exchange.method, path);
        boolean[] changed = {false};
        String newHead = applyRules(requestHead, rules, changed);
        String bodyText = new String(requestBody, StandardCharsets.UTF_8);
        String newBody = applyRules(bodyText, rules, changed);
        if (changed[0]) {
            exchange.modified = true;
            requestHead = fixContentLength(newHead,
                    newBody.getBytes(StandardCharsets.UTF_8).length);
            requestBody = newBody.getBytes(StandardCharsets.UTF_8);
        }
        exchange.requestHead = requestHead.trim();
        exchange.requestBody = bodyText;

        if (isDropped(host + path, rules)) {
            exchange.dropped = true;
            exchange.status = 403;
            byte[] resp = ("HTTP/1.1 403 Forbidden\r\n"
                    + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8);
            client.getOutputStream().write(resp);
            exchange.bytesIn += resp.length;
            publish(exchange);
            return;
        }

        Socket origin = connector.connect(host, targetPort, tls);
        try {
            origin.setSoTimeout(30000);
            OutputStream originOut = origin.getOutputStream();
            byte[] headBytes = requestHead.getBytes(StandardCharsets.UTF_8);
            originOut.write(headBytes);
            originOut.write(requestBody);
            originOut.flush();
            exchange.bytesOut += headBytes.length + requestBody.length;

            InputStream originIn = origin.getInputStream();
            String responseHead = readHead(originIn);
            if (responseHead == null) {
                exchange.note = "origin closed without a response";
                publish(exchange);
                return;
            }
            exchange.status = statusOf(responseHead);
            int respLength = headerInt(responseHead, "Content-Length", -1);
            boolean chunked = responseHead.toLowerCase(Locale.US)
                    .contains("transfer-encoding: chunked");
            byte[] responseBody;
            if (chunked) {
                responseBody = readChunked(originIn, exchange);
            } else if (respLength >= 0) {
                responseBody = readBody(originIn, respLength, exchange);
            } else {
                responseBody = readToEnd(originIn, exchange);
            }
            String respBodyText = new String(responseBody,
                    StandardCharsets.UTF_8);
            boolean[] respChanged = {false};
            String newRespBody = applyRules(respBodyText, rules,
                    respChanged);
            String outHead = responseHead;
            if (respChanged[0]) {
                exchange.modified = true;
                responseBody = newRespBody.getBytes(StandardCharsets.UTF_8);
                outHead = fixContentLength(
                        stripChunked(outHead), responseBody.length);
            } else if (chunked) {
                outHead = fixContentLength(
                        stripChunked(outHead), responseBody.length);
            }
            exchange.responseHead = responseHead.trim();
            exchange.responseBody = respBodyText;
            OutputStream clientOut = client.getOutputStream();
            byte[] outHeadBytes = outHead.getBytes(StandardCharsets.UTF_8);
            clientOut.write(outHeadBytes);
            clientOut.write(responseBody);
            clientOut.flush();
            exchange.bytesIn += outHeadBytes.length + responseBody.length;
        } finally {
            try { origin.close(); } catch (IOException ignored) {}
        }
        publish(exchange);
    }

    /**
     * Edit-and-resend: send a raw (possibly user-edited) request
     * head+body to an origin and return the raw response text.
     * Used by the monitor UI's replay action.
     */
    public static String resend(String host, int port, boolean tls,
                                String rawRequest) throws IOException {
        return resend(host, port, tls, rawRequest, REAL_CONNECTOR);
    }

    static String resend(String host, int port, boolean tls,
                         String rawRequest, OriginConnector connector)
            throws IOException {
        Socket socket = connector.connect(host, port, tls);
        try {
            socket.setSoTimeout(30000);
            OutputStream out = socket.getOutputStream();
            out.write(rawRequest.getBytes(StandardCharsets.UTF_8));
            out.flush();
            InputStream in = socket.getInputStream();
            String head = readHead(in);
            if (head == null) return "(no response)";
            int len = headerInt(head, "Content-Length", -1);
            boolean chunked = head.toLowerCase(Locale.US)
                    .contains("transfer-encoding: chunked");
            Exchange scratch = new Exchange(0, 0);
            byte[] body = chunked ? readChunked(in, scratch)
                    : len >= 0 ? readBody(in, len, scratch)
                    : readToEnd(in, scratch);
            return head + new String(body, StandardCharsets.UTF_8);
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    // ---- HTTP wire helpers ----

    static String readHead(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int matched = 0;
        int b;
        while ((b = in.read()) >= 0) {
            buf.write(b);
            if (buf.size() > MAX_HEAD) throw new IOException("head too large");
            // match \r\n\r\n
            if ((matched == 0 && b == '\r') || (matched == 1 && b == '\n')
                    || (matched == 2 && b == '\r')
                    || (matched == 3 && b == '\n')) {
                matched++;
                if (matched == 4) {
                    return new String(buf.toByteArray(),
                            StandardCharsets.UTF_8);
                }
            } else {
                matched = b == '\r' ? 1 : 0;
            }
        }
        return buf.size() == 0 ? null
                : new String(buf.toByteArray(), StandardCharsets.UTF_8);
    }

    static byte[] readBody(InputStream in, int length, Exchange exchange)
            throws IOException {
        int toRead = Math.min(length, MAX_BODY);
        if (length > MAX_BODY) exchange.truncated = true;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int remaining = toRead;
        while (remaining > 0) {
            int n = in.read(chunk, 0, Math.min(chunk.length, remaining));
            if (n < 0) break;
            buf.write(chunk, 0, n);
            remaining -= n;
        }
        // Drain (and discard) anything past the capture cap so the
        // origin is not left mid-request on a reused connection.
        int drain = length - toRead;
        while (drain > 0) {
            int n = in.read(chunk, 0, Math.min(chunk.length, drain));
            if (n < 0) break;
            drain -= n;
        }
        return buf.toByteArray();
    }

    static byte[] readChunked(InputStream in, Exchange exchange)
            throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        while (true) {
            String sizeLine = readLine(in);
            if (sizeLine == null) break;
            int size;
            try {
                size = Integer.parseInt(sizeLine.trim().split(";")[0], 16);
            } catch (NumberFormatException e) {
                break;
            }
            if (size <= 0) {
                // trailers until blank line
                String line;
                while ((line = readLine(in)) != null && !line.isEmpty()) {
                    // discard
                }
                break;
            }
            byte[] part = readBody(in, size, exchange);
            if (buf.size() + part.length <= MAX_BODY) {
                buf.write(part);
            } else {
                exchange.truncated = true;
            }
            readLine(in); // trailing CRLF after chunk
        }
        return buf.toByteArray();
    }

    static byte[] readToEnd(InputStream in, Exchange exchange)
            throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int n;
        while ((n = in.read(chunk)) >= 0) {
            if (buf.size() + n <= MAX_BODY) {
                buf.write(chunk, 0, n);
            } else {
                exchange.truncated = true;
            }
        }
        return buf.toByteArray();
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int b;
        boolean any = false;
        while ((b = in.read()) >= 0) {
            any = true;
            if (b == '\n') break;
            if (b != '\r') buf.write(b);
            if (buf.size() > MAX_HEAD) break;
        }
        return any ? new String(buf.toByteArray(), StandardCharsets.UTF_8)
                : null;
    }

    static int headerInt(String head, String name, int fallback) {
        for (String line : head.split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim()
                    .equalsIgnoreCase(name)) {
                return parseInt(line.substring(colon + 1).trim(), fallback);
            }
        }
        return fallback;
    }

    static int statusOf(String responseHead) {
        String first = responseHead.split("\r\n", 2)[0];
        String[] parts = first.split(" ");
        return parts.length > 1 ? parseInt(parts[1], -1) : -1;
    }

    /** Origin-form request line + Connection: close, so one
     *  exchange maps to one origin connection. */
    static String rewriteHead(String head, String method, String path) {
        String[] lines = head.split("\r\n");
        StringBuilder sb = new StringBuilder();
        sb.append(method).append(' ').append(path)
                .append(" HTTP/1.1\r\n");
        for (int i = 1; i < lines.length; i++) {
            String lower = lines[i].toLowerCase(Locale.US);
            if (lower.startsWith("proxy-connection:")
                    || lower.startsWith("connection:")) {
                continue;
            }
            if (!lines[i].isEmpty()) sb.append(lines[i]).append("\r\n");
        }
        sb.append("Connection: close\r\n\r\n");
        return sb.toString();
    }

    static String fixContentLength(String head, int length) {
        String[] lines = head.split("\r\n");
        StringBuilder sb = new StringBuilder();
        boolean done = false;
        for (String line : lines) {
            if (line.isEmpty()) continue;
            if (line.toLowerCase(Locale.US).startsWith("content-length:")) {
                sb.append("Content-Length: ").append(length).append("\r\n");
                done = true;
            } else {
                sb.append(line).append("\r\n");
            }
        }
        if (!done) {
            sb.append("Content-Length: ").append(length).append("\r\n");
        }
        sb.append("\r\n");
        return sb.toString();
    }

    static String stripChunked(String head) {
        StringBuilder sb = new StringBuilder();
        for (String line : head.split("\r\n")) {
            if (line.toLowerCase(Locale.US)
                    .startsWith("transfer-encoding:")) {
                continue;
            }
            if (!line.isEmpty()) sb.append(line).append("\r\n");
        }
        sb.append("\r\n");
        return sb.toString();
    }

    private static long pumpBytes(InputStream in, OutputStream out) {
        long total = 0;
        byte[] buf = new byte[8192];
        try {
            int n;
            while ((n = in.read(buf)) >= 0) {
                out.write(buf, 0, n);
                out.flush();
                total += n;
            }
        } catch (IOException ignored) {
            // peer closed; byte count stands
        }
        return total;
    }

    private static void writeAscii(OutputStream out, String s)
            throws IOException {
        out.write(s.getBytes(StandardCharsets.US_ASCII));
    }

    static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }
}
