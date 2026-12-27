/* M1 provenance: exact-patch-java. Verbatim from patches/src/DeepLinks.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.List;

/**
 * Pure helpers for the debugger inventory (3.216, Tim: "the
 * debugger to find all functions and methods and external deep
 * link calls"). Formatting/classification only; manifest and
 * dex reading live in MethodInventoryActivity.
 */
public final class DeepLinks {

    private DeepLinks() {}

    /** Dex access flags -> readable modifiers. */
    public static String accessString(int flags) {
        StringBuilder sb = new StringBuilder();
        if ((flags & 0x0001) != 0) sb.append("public ");
        if ((flags & 0x0002) != 0) sb.append("private ");
        if ((flags & 0x0004) != 0) sb.append("protected ");
        if ((flags & 0x0008) != 0) sb.append("static ");
        if ((flags & 0x0010) != 0) sb.append("final ");
        if ((flags & 0x0020) != 0) sb.append("synchronized ");
        if ((flags & 0x0040) != 0) sb.append("bridge ");
        if ((flags & 0x0080) != 0) sb.append("varargs ");
        if ((flags & 0x0100) != 0) sb.append("native ");
        if ((flags & 0x0400) != 0) sb.append("abstract ");
        if ((flags & 0x0800) != 0) sb.append("strictfp ");
        if ((flags & 0x1000) != 0) sb.append("synthetic ");
        if ((flags & 0x10000) != 0) sb.append("constructor ");
        return sb.toString().trim();
    }

    /**
     * External deep link: a VIEW filter that is BROWSABLE or
     * carries a data scheme (custom scheme links are external
     * entry points even without BROWSABLE).
     */
    public static boolean isDeepLink(List<String> actions,
                                     List<String> categories,
                                     boolean hasScheme) {
        if (actions == null
                || !actions.contains("android.intent.action.VIEW"))
            return false;
        return hasScheme || (categories != null && categories
                .contains("android.intent.category.BROWSABLE"));
    }

    /** scheme://host[:port]path pattern from <data> attrs. */
    public static String uriPattern(String scheme, String host,
                                    String port, String path,
                                    String pathPrefix,
                                    String pathPattern) {
        StringBuilder sb = new StringBuilder();
        sb.append(scheme == null ? "*" : scheme).append("://");
        sb.append(host == null ? "*" : host);
        if (port != null && port.length() > 0)
            sb.append(':').append(port);
        if (path != null) sb.append(path);
        else if (pathPrefix != null) sb.append(pathPrefix).append('*');
        else if (pathPattern != null) sb.append(pathPattern);
        return sb.toString();
    }

    /**
     * Effective exported: explicit attr wins; unset means true
     * when the component has an intent-filter (pre-Android-12
     * default; on 12+ the attr is required at install, so unset
     * in a shipped manifest still means the old default).
     * Providers default false (true only on very old targets).
     */
    public static String exportedLabel(Boolean explicit,
                                       boolean hasFilter,
                                       boolean isProvider) {
        if (explicit != null)
            return explicit.booleanValue() ? "exported" : "not exported";
        if (isProvider) return "exported unset (provider default: no)";
        return hasFilter
                ? "exported unset (filter default: yes)"
                : "exported unset (no filter: no)";
    }

    public static boolean effectivelyExported(Boolean explicit,
                                              boolean hasFilter,
                                              boolean isProvider) {
        if (explicit != null) return explicit.booleanValue();
        return !isProvider && hasFilter;
    }

    /** Resolve a manifest component name against the package. */
    public static String resolveClass(String pkg, String name) {
        if (name == null) return null;
        if (name.startsWith(".")) return pkg + name;
        if (name.indexOf('.') < 0) return pkg + "." + name;
        return name;
    }
}
