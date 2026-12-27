/* M1 provenance: exact-patch-java. Verbatim from patches/src/ComponentInteract.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java shaping for receiver/provider interaction (3.149):
 * typed key=value parsing for broadcast extras, provider
 * ContentValues and call() extras; content URI building;
 * cursor-row and result formatting; and shell command building
 * for the run-as road (`am broadcast`, `content ...`), which is
 * how a non-exported component of the debuggable copy is reached
 * as the app itself. No Android imports, so the harness proves
 * the exact code the activity runs.
 *
 * Typed input format, one entry per line:
 *   name=value            string
 *   count:int=5           int      (also long/float/double)
 *   enabled:boolean=true  boolean  (true/false only)
 *   note:null=            null
 * Blank lines and lines starting with # are ignored. A bad line
 * is an error naming the line — never a silent guess.
 */
public final class ComponentInteract {

    private ComponentInteract() {}

    /** One typed value: type is string/int/long/float/double/
     *  boolean/null; value is the boxed Java value (null for
     *  type null). */
    public static final class Typed {
        public final String type;
        public final Object value;

        Typed(String type, Object value) {
            this.type = type;
            this.value = value;
        }

        public String display() {
            return value == null ? "null" : String.valueOf(value);
        }
    }

    public static final class ParseResult {
        public final LinkedHashMap<String, Typed> values =
                new LinkedHashMap<>();
        public String error;

        public boolean ok() {
            return error == null;
        }
    }

    public static ParseResult parseTyped(String text) {
        ParseResult out = new ParseResult();
        if (text == null) return out;
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int eq = line.indexOf('=');
            if (eq <= 0) {
                out.error = "Line " + (i + 1)
                        + ": expected key=value or key:type=value";
                return out;
            }
            String keyPart = line.substring(0, eq).trim();
            String raw = line.substring(eq + 1);
            String key = keyPart;
            String type = "string";
            int colon = keyPart.lastIndexOf(':');
            if (colon > 0) {
                key = keyPart.substring(0, colon).trim();
                type = keyPart.substring(colon + 1).trim()
                        .toLowerCase(java.util.Locale.US);
            }
            if (key.isEmpty()) {
                out.error = "Line " + (i + 1) + ": empty key";
                return out;
            }
            try {
                out.values.put(key, convert(type, raw));
            } catch (IllegalArgumentException e) {
                out.error = "Line " + (i + 1) + " (" + key + "): "
                        + e.getMessage();
                return out;
            }
        }
        return out;
    }

    private static Typed convert(String type, String raw) {
        String v = raw.trim();
        switch (type) {
            case "string":
            case "s":
                return new Typed("string", raw);
            case "int":
            case "i":
                try {
                    return new Typed("int", Integer.valueOf(v));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "'" + v + "' is not an int");
                }
            case "long":
            case "l":
                try {
                    return new Typed("long", Long.valueOf(v));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "'" + v + "' is not a long");
                }
            case "float":
            case "f":
                try {
                    return new Typed("float", Float.valueOf(v));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "'" + v + "' is not a float");
                }
            case "double":
            case "d":
                try {
                    return new Typed("double", Double.valueOf(v));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "'" + v + "' is not a double");
                }
            case "boolean":
            case "bool":
            case "b":
                if ("true".equalsIgnoreCase(v)) {
                    return new Typed("boolean", Boolean.TRUE);
                }
                if ("false".equalsIgnoreCase(v)) {
                    return new Typed("boolean", Boolean.FALSE);
                }
                throw new IllegalArgumentException(
                        "'" + v + "' is not true/false");
            case "null":
            case "n":
                return new Typed("null", null);
            default:
                throw new IllegalArgumentException("unknown type '"
                        + type + "' (string/int/long/float/double/"
                        + "boolean/null)");
        }
    }

    /** Comma/space/newline separated list (categories, projection
     *  columns, selection args are NOT split this way — args keep
     *  one-per-line so values may contain commas). */
    public static List<String> splitList(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String part : text.split("[,\\s]+")) {
            String p = part.trim();
            if (!p.isEmpty()) out.add(p);
        }
        return out;
    }

    public static String[] splitLines(String text) {
        List<String> out = new ArrayList<>();
        if (text != null) {
            for (String line : text.split("\n", -1)) {
                if (!line.trim().isEmpty()) out.add(line);
            }
        }
        return out.toArray(new String[0]);
    }

    /** content://authority[/path] with each path segment
     *  percent-encoded for the characters that would break the
     *  URI. Authority is taken as-is (first authority when the
     *  provider declares several, separated by ';'). */
    public static String buildContentUri(String authority,
                                         String path) {
        String auth = authority == null ? "" : authority.trim();
        int semi = auth.indexOf(';');
        if (semi >= 0) auth = auth.substring(0, semi).trim();
        StringBuilder sb = new StringBuilder("content://").append(auth);
        if (path != null) {
            for (String segment : path.split("/")) {
                String seg = segment.trim();
                if (seg.isEmpty()) continue;
                sb.append('/').append(encodeSegment(seg));
            }
        }
        return sb.toString();
    }

    static String encodeSegment(String segment) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            boolean safe = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || "-._~!$&'()*+,;=:@".indexOf(c) >= 0;
            if (safe) {
                sb.append(c);
            } else {
                for (byte b : String.valueOf(c).getBytes(
                        java.nio.charset.StandardCharsets.UTF_8)) {
                    sb.append('%').append(String.format("%02X",
                            b & 0xff));
                }
            }
        }
        return sb.toString();
    }

    /** Shell single-quote: safe inside `sh -c` command strings
     *  handed to run-as. */
    public static String shellQuote(String value) {
        if (value == null) return "''";
        return "'" + value.replace("'", "'\\''") + "'";
    }

    /** Broadcast spec shared by the direct and run-as roads. */
    public static final class BroadcastSpec {
        public String pkg;
        public String receiverClass;
        public boolean explicit = true;
        public String action;
        public String dataUri;
        public String mimeType;
        public List<String> categories = new ArrayList<>();
        public LinkedHashMap<String, Typed> extras =
                new LinkedHashMap<>();
        public boolean includeStopped;
        public boolean foreground;

        public String validate() {
            if (explicit && (pkg == null || pkg.isEmpty()
                    || receiverClass == null
                    || receiverClass.isEmpty())) {
                return "Explicit broadcast needs a receiver selected.";
            }
            if (!explicit && (action == null
                    || action.trim().isEmpty())) {
                return "Implicit broadcast needs an action.";
            }
            if (mimeType != null && !mimeType.trim().isEmpty()
                    && (dataUri == null || dataUri.trim().isEmpty())
                    && !mimeType.contains("/")) {
                return "MIME type should look like text/plain.";
            }
            return null;
        }

        public String summary() {
            StringBuilder sb = new StringBuilder();
            sb.append(explicit
                    ? "explicit -> " + pkg + "/" + receiverClass
                    : "implicit");
            if (action != null && !action.trim().isEmpty()) {
                sb.append(" action=").append(action.trim());
            }
            if (dataUri != null && !dataUri.trim().isEmpty()) {
                sb.append(" data=").append(dataUri.trim());
            }
            if (!extras.isEmpty()) {
                sb.append(" extras=").append(extras.keySet());
            }
            return sb.toString();
        }
    }

    /** `am broadcast` command for the run-as road. Extras use
     *  am's typed flags: --es/--ei/--el/--ef/--ez. Double and
     *  null have no am flag; they are reported, not dropped
     *  silently, via the returned note list. */
    public static String amBroadcastCommand(BroadcastSpec spec,
                                            List<String> notes) {
        StringBuilder sb = new StringBuilder("am broadcast");
        if (spec.explicit) {
            sb.append(" -n ").append(shellQuote(
                    spec.pkg + "/" + spec.receiverClass));
        }
        if (spec.action != null && !spec.action.trim().isEmpty()) {
            sb.append(" -a ").append(shellQuote(spec.action.trim()));
        }
        if (spec.dataUri != null && !spec.dataUri.trim().isEmpty()) {
            sb.append(" -d ").append(shellQuote(spec.dataUri.trim()));
        }
        if (spec.mimeType != null && !spec.mimeType.trim().isEmpty()) {
            sb.append(" -t ").append(shellQuote(spec.mimeType.trim()));
        }
        for (String category : spec.categories) {
            sb.append(" -c ").append(shellQuote(category));
        }
        if (spec.includeStopped) sb.append(" --include-stopped-packages");
        if (spec.foreground) sb.append(" --receiver-foreground");
        for (Map.Entry<String, Typed> e : spec.extras.entrySet()) {
            Typed t = e.getValue();
            String flag;
            switch (t.type) {
                case "string": flag = "--es"; break;
                case "int": flag = "--ei"; break;
                case "long": flag = "--el"; break;
                case "float": flag = "--ef"; break;
                case "boolean": flag = "--ez"; break;
                default:
                    if (notes != null) {
                        notes.add("extra '" + e.getKey() + "' ("
                                + t.type + ") has no am flag and "
                                + "was left out of the run-as send");
                    }
                    continue;
            }
            sb.append(' ').append(flag).append(' ')
                    .append(shellQuote(e.getKey())).append(' ')
                    .append(shellQuote(t.display()));
        }
        return sb.toString();
    }

    /** `content` CLI command for the run-as provider road.
     *  op is query/insert/update/delete/call. Values use the
     *  CLI's key:type:value bind syntax. */
    public static String contentCommand(String op, String uri,
            String projection, String selection,
            String[] selectionArgs, String sortOrder,
            LinkedHashMap<String, Typed> values,
            String method, String arg,
            LinkedHashMap<String, Typed> extras,
            List<String> notes) {
        StringBuilder sb = new StringBuilder("content ").append(op);
        sb.append(" --uri ").append(shellQuote(uri));
        if ("query".equals(op)) {
            if (notBlank(projection)) {
                sb.append(" --projection ")
                        .append(shellQuote(projection.trim()));
            }
            if (notBlank(selection)) {
                sb.append(" --where ")
                        .append(shellQuote(selection.trim()));
            }
            if (selectionArgs != null) {
                for (String a : selectionArgs) {
                    sb.append(" --arg ").append(shellQuote(a));
                }
            }
            if (notBlank(sortOrder)) {
                sb.append(" --sort ")
                        .append(shellQuote(sortOrder.trim()));
            }
        }
        if (("insert".equals(op) || "update".equals(op))
                && values != null) {
            for (Map.Entry<String, Typed> e : values.entrySet()) {
                String bind = bindValue(e.getKey(), e.getValue(),
                        notes);
                if (bind != null) {
                    sb.append(" --bind ").append(shellQuote(bind));
                }
            }
        }
        if (("update".equals(op) || "delete".equals(op))
                && notBlank(selection)) {
            sb.append(" --where ")
                    .append(shellQuote(selection.trim()));
            if (selectionArgs != null) {
                for (String a : selectionArgs) {
                    sb.append(" --arg ").append(shellQuote(a));
                }
            }
        }
        if ("call".equals(op)) {
            if (notBlank(method)) {
                sb.append(" --method ")
                        .append(shellQuote(method.trim()));
            }
            if (notBlank(arg)) {
                sb.append(" --arg ").append(shellQuote(arg.trim()));
            }
            if (extras != null) {
                for (Map.Entry<String, Typed> e : extras.entrySet()) {
                    String bind = bindValue(e.getKey(),
                            e.getValue(), notes);
                    if (bind != null) {
                        sb.append(" --extra ")
                                .append(shellQuote(bind));
                    }
                }
            }
        }
        return sb.toString();
    }

    private static String bindValue(String key, Typed t,
                                    List<String> notes) {
        String cliType;
        switch (t.type) {
            case "string": cliType = "s"; break;
            case "int": cliType = "i"; break;
            case "long": cliType = "l"; break;
            case "float": cliType = "f"; break;
            case "double": cliType = "d"; break;
            case "boolean": cliType = "b"; break;
            case "null": cliType = "n"; break;
            default:
                if (notes != null) {
                    notes.add("value '" + key + "' (" + t.type
                            + ") has no content-CLI type and was "
                            + "left out of the run-as send");
                }
                return null;
        }
        return key + ":" + cliType + ":"
                + (t.value == null ? "" : t.display());
    }

    static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    /** Cursor display: header, capped rows, honest counts. Cell
     *  text is pre-shaped by the caller (blobs already labeled). */
    public static String formatCursor(String[] columns,
            List<String[]> rows, int totalRows, int cap) {
        StringBuilder sb = new StringBuilder();
        sb.append(totalRows).append(totalRows == 1
                ? " row" : " rows");
        if (totalRows > rows.size()) {
            sb.append(" (showing first ").append(rows.size())
                    .append(')');
        }
        sb.append('\n');
        if (columns != null && columns.length > 0) {
            sb.append(join(columns, " | ")).append('\n');
        }
        int shown = Math.min(rows.size(), cap);
        for (int i = 0; i < shown; i++) {
            sb.append(i).append(": ")
                    .append(join(rows.get(i), " | ")).append('\n');
        }
        return sb.toString();
    }

    private static String join(String[] parts, String sep) {
        StringBuilder sb = new StringBuilder();
        if (parts == null) return "";
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(sep);
            sb.append(parts[i] == null ? "NULL" : parts[i]);
        }
        return sb.toString();
    }

    public static String capCell(String value, int max) {
        if (value == null) return "NULL";
        String flat = value.replace('\n', ' ').replace('\r', ' ');
        if (flat.length() <= max) return flat;
        return flat.substring(0, max) + "…(" + flat.length()
                + " chars)";
    }

    /** Ordered-broadcast / call() result formatting from a plain
     *  key->display map (caller flattens the Bundle). */
    public static String formatResult(String title, int code,
            String data, Map<String, String> extras) {
        StringBuilder sb = new StringBuilder(title);
        sb.append("\nresultCode=").append(code);
        sb.append("\nresultData=")
                .append(data == null ? "(null)" : data);
        if (extras == null || extras.isEmpty()) {
            sb.append("\nextras: (none)");
        } else {
            sb.append("\nextras:");
            for (Map.Entry<String, String> e : extras.entrySet()) {
                sb.append("\n  ").append(e.getKey()).append(" = ")
                        .append(e.getValue());
            }
        }
        return sb.toString();
    }

    /** Head preview of a provider file/stream: hex + printable
     *  text, capped. */
    public static String previewBytes(byte[] bytes, int totalRead,
                                      boolean truncated) {
        StringBuilder sb = new StringBuilder();
        sb.append(totalRead).append(" bytes read");
        if (truncated) sb.append(" (preview capped, stream longer)");
        sb.append("\nhex: ");
        int n = Math.min(bytes.length, 128);
        for (int i = 0; i < n; i++) {
            sb.append(String.format("%02x", bytes[i] & 0xff));
            if (i % 2 == 1 && i + 1 < n) sb.append(' ');
        }
        if (bytes.length > n) sb.append(" …");
        sb.append("\ntext: ");
        int m = Math.min(bytes.length, 512);
        for (int i = 0; i < m; i++) {
            int b = bytes[i] & 0xff;
            sb.append(b >= 0x20 && b < 0x7f ? (char) b : '.');
        }
        if (bytes.length > m) sb.append(" …");
        return sb.toString();
    }

    /** Resolve a manifest component name against its package:
     *  ".Foo" and "Foo" are package-relative. */
    public static String resolveClass(String pkg, String name) {
        if (name == null) return null;
        if (name.startsWith(".")) return pkg + name;
        if (!name.contains(".")) return pkg + "." + name;
        return name;
    }
}
