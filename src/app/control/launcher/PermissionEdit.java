/* M1 provenance: exact-patch-java. Verbatim from patches/src/PermissionEdit.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Manifest permission editing for the decompiler (new in
 * 3.150): the pure-Java planning half. Covers guard
 * permissions (android:permission on receivers/services/
 * activities, android:readPermission + android:writePermission
 * on providers), uses-permission entries, and declared
 * <permission> protectionLevel.
 *
 * Everything here is staged in the binary manifest like the
 * existing per-component edits and applies on repackage +
 * install of the modified copy; the installed original's
 * permissions cannot be edited in place. Reference/other
 * stored value forms are skipped and named, never silently
 * overwritten (removing an attribute outright is always safe
 * and stays available per-component).
 */
public final class PermissionEdit {

    /** Guard attributes per component kind, in display order. */
    public static String[] guardAttrs(String kind) {
        if ("provider".equals(kind)) {
            return new String[]{"readPermission", "writePermission",
                    "permission"};
        }
        return new String[]{"permission"};
    }

    /** One guard attribute on one component, as stored. */
    public static final class Guard {
        public final String kind;
        public final String component;
        public final String attr;
        /** Stored permission name, or null when unset. */
        public final String value;
        /** True when the stored form can be rewritten safely. */
        public final boolean rewritable;
        public final String detail;

        public Guard(String kind, String component, String attr,
                     String value, boolean rewritable,
                     String detail) {
            this.kind = kind;
            this.component = component == null
                    || component.isEmpty() ? "(unnamed)" : component;
            this.attr = attr;
            this.value = value;
            this.rewritable = rewritable;
            this.detail = detail == null ? "" : detail;
        }
    }

    /** Bulk-clear plan over receivers + providers. */
    public static final class ClearPlan {
        public int receivers;
        public int providers;
        public final List<Guard> toClear = new ArrayList<>();
        public final List<Guard> alreadyClear = new ArrayList<>();
        public final List<Guard> skipped = new ArrayList<>();
    }

    private PermissionEdit() {}

    /**
     * A stored permission attribute is rewritable when it is
     * absent or a plain string (the form aapt produces for
     * permission names). References and other types are not.
     */
    public static boolean rewritable(Integer dataType) {
        return dataType == null || dataType.intValue() == 3;
    }

    /**
     * Plan bulk-clearing guard permissions on receivers and
     * providers only (activities/services keep theirs unless
     * edited per-component). Unset attributes are already
     * clear; set string values clear; reference/other forms
     * are skipped and named.
     */
    public static ClearPlan planClear(List<Guard> guards) {
        ClearPlan plan = new ClearPlan();
        if (guards == null) return plan;
        java.util.Set<String> seenReceivers =
                new java.util.HashSet<>();
        java.util.Set<String> seenProviders =
                new java.util.HashSet<>();
        for (Guard g : guards) {
            if (g == null) continue;
            if ("receiver".equals(g.kind)) {
                seenReceivers.add(g.component);
            } else if ("provider".equals(g.kind)) {
                seenProviders.add(g.component);
            } else {
                continue;
            }
            if (g.value == null) {
                plan.alreadyClear.add(g);
            } else if (g.rewritable) {
                plan.toClear.add(g);
            } else {
                plan.skipped.add(g);
            }
        }
        plan.receivers = seenReceivers.size();
        plan.providers = seenProviders.size();
        return plan;
    }

    private static String guardNames(List<Guard> list, int cap) {
        StringBuilder sb = new StringBuilder();
        int shown = Math.min(list.size(), cap);
        for (int i = 0; i < shown; i++) {
            Guard g = list.get(i);
            sb.append("\n  · ").append(g.kind).append(' ')
                    .append(g.component).append(" android:")
                    .append(g.attr).append('=').append(g.value);
            if (!g.detail.isEmpty()) {
                sb.append(" (").append(g.detail).append(')');
            }
        }
        if (list.size() > shown) {
            sb.append("\n  · …and ").append(list.size() - shown)
                    .append(" more");
        }
        return sb.toString();
    }

    public static String clearConfirmMessage(ClearPlan plan,
                                             int splitCount) {
        StringBuilder sb = new StringBuilder();
        sb.append(plan.receivers).append(" receiver(s), ")
                .append(plan.providers).append(" provider(s) in ")
                .append("the base manifest.\n")
                .append(plan.toClear.size())
                .append(" guard permission(s) will be removed, ")
                .append(plan.alreadyClear.size())
                .append(" already unset, ")
                .append(plan.skipped.size())
                .append(" skipped (reference/other value form, ")
                .append("left untouched).");
        if (!plan.toClear.isEmpty()) {
            sb.append("\nRemoving:").append(guardNames(
                    plan.toClear, 12));
        }
        if (!plan.skipped.isEmpty()) {
            sb.append("\nSkipped:").append(guardNames(
                    plan.skipped, 12));
        }
        sb.append("\n\n⚠ Clearing a provider's writePermission "
                + "on an exported provider means any app can "
                + "write its data; clearing readPermission "
                + "means any app can read it. Clearing a "
                + "receiver's permission means any app can "
                + "trigger it. This pairs with Export all — "
                + "together they open the components fully.");
        sb.append("\n\nStaged only: the installed original "
                + "does not change. Applies on repackage + "
                + "install of the modified copy. Undo from "
                + "Changes like any other manifest change.");
        if (splitCount > 0) {
            sb.append("\n\nSplit APK (").append(splitCount)
                    .append(" split(s)): only the base manifest "
                    + "is edited, mirroring per-component edits.");
        }
        return sb.toString();
    }

    public static String clearResultMessage(ClearPlan plan,
                                            boolean staged) {
        StringBuilder sb = new StringBuilder();
        if (staged) {
            sb.append("Staged removal of ")
                    .append(plan.toClear.size())
                    .append(" guard permission(s).");
        } else {
            sb.append("Nothing staged: no receiver/provider "
                    + "guard permission to clear.");
        }
        sb.append("\nAlready unset: ")
                .append(plan.alreadyClear.size())
                .append("\nSkipped (reference/other, untouched): ")
                .append(plan.skipped.size());
        if (!plan.skipped.isEmpty()) {
            sb.append(guardNames(plan.skipped, 20));
        }
        if (staged) {
            sb.append("\n\nTakes effect on repackage + install "
                    + "of the modified copy. Undo from Changes "
                    + "(restores the manifest snapshot from "
                    + "before this change, which also undoes "
                    + "later manifest changes).");
        }
        return sb.toString();
    }

    public static String clearChangeSummary(ClearPlan plan) {
        return plan.receivers + " receiver(s), " + plan.providers
                + " provider(s): " + plan.toClear.size()
                + " guard(s) to clear, " + plan.alreadyClear.size()
                + " already unset, " + plan.skipped.size()
                + " skipped";
    }

    /** Permission names: dotted identifiers, no spaces. */
    public static boolean validPermissionName(String name) {
        if (name == null) return false;
        String v = name.trim();
        if (v.isEmpty() || v.length() > 255) return false;
        if (!Character.isLetter(v.charAt(0))
                && v.charAt(0) != '_') {
            return false;
        }
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '.'
                    && c != '_' && c != '-') {
                return false;
            }
        }
        return !v.endsWith(".") && !v.contains("..");
    }

    /** protectionLevel base values (low 4 bits). */
    public static final String[] PROTECTION_LEVELS = {
            "normal", "dangerous", "signature",
            "signatureOrSystem"};

    /**
     * Label for a stored protectionLevel, or null when the
     * stored form is not a plain int this editor rewrites.
     * Flag bits above the base value are named, not hidden.
     */
    public static String protectionLevelLabel(Integer dataType,
                                              int data) {
        if (dataType == null) return "normal (unset)";
        if (dataType.intValue() != 16
                && dataType.intValue() != 17) {
            return null;
        }
        int base = data & 0xF;
        String label = base < PROTECTION_LEVELS.length
                ? PROTECTION_LEVELS[base]
                : "base " + base;
        int flags = data & ~0xF;
        return flags == 0 ? label
                : label + " + flags 0x"
                        + Integer.toHexString(flags);
    }
}
