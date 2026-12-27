/* M1 provenance: exact-patch-java. Verbatim from patches/src/BulkExport.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Bulk exported-flag staging for the decompiler (new in 3.150):
 * the pure-Java planning half. Given the receivers and providers
 * declared in the target app's base manifest, decide which ones
 * a bulk "export all" (or "unexport all") would change, which
 * already carry the target value, and which must be skipped
 * because their exported value is not a literal this editor can
 * safely rewrite (a resource reference like @bool/…, an
 * attribute reference, or an unrecognized value type).
 *
 * Nothing here touches a live app: Android cannot flip a
 * manifest exported flag on an installed package. The plan is
 * staged in the binary manifest exactly like the existing
 * per-component edit-exported road and takes effect when the
 * modified copy is repackaged and installed.
 */
public final class BulkExport {

    /** How one component's android:exported value is stored. */
    public enum State {
        /** No android:exported attribute at all. */
        ABSENT,
        /** Literal true (boolean, "true" string, or int 1). */
        TRUE,
        /** Literal false (boolean, "false" string, or int 0). */
        FALSE,
        /** Reference value (@bool/…, ?attr/…): not rewritten. */
        REFERENCE,
        /** Any other stored form: not rewritten. */
        OTHER
    }

    /** One declared component, as read from the manifest. */
    public static final class Component {
        /** "receiver", "provider", or anything else (ignored). */
        public final String kind;
        public final String name;
        public final State state;
        /** Stored form for display, e.g. "@bool/exported". */
        public final String detail;

        public Component(String kind, String name, State state,
                         String detail) {
            this.kind = kind;
            this.name = name == null || name.isEmpty()
                    ? "(unnamed)" : name;
            this.state = state == null ? State.OTHER : state;
            this.detail = detail == null ? "" : detail;
        }

        public boolean isReceiver() {
            return "receiver".equals(kind);
        }

        public boolean isProvider() {
            return "provider".equals(kind);
        }

        public boolean isActivity() {
            return "activity".equals(kind)
                    || "activity-alias".equals(kind);
        }

        public boolean isService() {
            return "service".equals(kind);
        }

        public boolean inScope() {
            return isReceiver() || isProvider()
                    || isActivity() || isService();
        }
    }

    /** The outcome of planning one bulk pass. */
    public static final class Plan {
        public final boolean target;
        public int receivers;
        public int providers;
        public int activities;
        public int services;
        public final List<Component> toChange = new ArrayList<>();
        public final List<Component> already = new ArrayList<>();
        public final List<Component> skipped = new ArrayList<>();

        Plan(boolean target) {
            this.target = target;
        }

        public int total() {
            return receivers + providers + activities + services;
        }
    }

    private BulkExport() {}

    /**
     * Classify a stored exported attribute. A null dataType means
     * the attribute is absent. Types follow the binary XML value
     * types the existing editor produces/consumes: 18 boolean,
     * 3 string, 16/17 int, 1 reference, 2 attribute reference,
     * 7/8 dynamic reference.
     */
    public static State classify(Integer dataType, int data,
                                 String stringValue) {
        if (dataType == null) return State.ABSENT;
        switch (dataType.intValue()) {
            case 18: // boolean
                return data != 0 ? State.TRUE : State.FALSE;
            case 3: // string
                if (stringValue == null) return State.OTHER;
                String v = stringValue.trim();
                if ("true".equalsIgnoreCase(v)) return State.TRUE;
                if ("false".equalsIgnoreCase(v)) return State.FALSE;
                return State.OTHER;
            case 16: // int (dec)
            case 17: // int (hex)
                if (data == 0) return State.FALSE;
                if (data == 1) return State.TRUE;
                return State.OTHER;
            case 1: // reference
            case 2: // attribute reference
            case 7: // dynamic reference
            case 8: // dynamic attribute
                return State.REFERENCE;
            default:
                return State.OTHER;
        }
    }

    /**
     * Plan a bulk pass toward {@code target}. Only receivers and
     * providers are in scope; activities, services, aliases and
     * anything else in the list are ignored entirely. Absent and
     * opposite-literal values change (an explicit literal is
     * staged even when the platform default might already match,
     * so the installed copy's state is unambiguous); matching
     * literals are already done; reference/other forms are
     * skipped and named, never silently overwritten.
     */
    public static Plan plan(List<Component> components,
                            boolean target) {
        Plan plan = new Plan(target);
        if (components == null) return plan;
        for (Component c : components) {
            if (c == null || !c.inScope()) {
                continue;
            }
            if (c.isReceiver()) plan.receivers++;
            else if (c.isProvider()) plan.providers++;
            else if (c.isActivity()) plan.activities++;
            else plan.services++;
            switch (c.state) {
                case TRUE:
                    if (target) plan.already.add(c);
                    else plan.toChange.add(c);
                    break;
                case FALSE:
                    if (target) plan.toChange.add(c);
                    else plan.already.add(c);
                    break;
                case ABSENT:
                    plan.toChange.add(c);
                    break;
                default: // REFERENCE, OTHER
                    plan.skipped.add(c);
                    break;
            }
        }
        return plan;
    }

    private static String names(List<Component> list, int cap) {
        StringBuilder sb = new StringBuilder();
        int shown = Math.min(list.size(), cap);
        for (int i = 0; i < shown; i++) {
            Component c = list.get(i);
            sb.append("\n  · ").append(c.kind).append(' ')
                    .append(c.name);
            if (!c.detail.isEmpty()) {
                sb.append(" (").append(c.detail).append(')');
            }
        }
        if (list.size() > shown) {
            sb.append("\n  · …and ")
                    .append(list.size() - shown).append(" more");
        }
        return sb.toString();
    }

    /**
     * Confirm-dialog text: counts, the security warning, the
     * staged-not-live truth, and the split ceiling.
     */
    public static String confirmMessage(Plan plan, int splitCount) {
        StringBuilder sb = new StringBuilder();
        sb.append(plan.activities).append(" activity/alias, ")
                .append(plan.receivers).append(" receiver(s), ")
                .append(plan.providers).append(" provider(s), ")
                .append(plan.services).append(" service(s) in ")
                .append("the base manifest.\n")
                .append(plan.toChange.size())
                .append(" will be staged to exported=")
                .append(plan.target).append(", ")
                .append(plan.already.size())
                .append(" already exported=").append(plan.target)
                .append(", ").append(plan.skipped.size())
                .append(" skipped (reference/other value form, ")
                .append("left untouched).");
        if (!plan.skipped.isEmpty()) {
            sb.append("\nSkipped:").append(names(plan.skipped, 12));
        }
        if (plan.target) {
            sb.append("\n\n⚠ Exported activities/receivers/services "
                    + "can be started by other apps, and exported "
                    + "providers expose their data to other apps. Any "
                    + "android:permission / readPermission / "
                    + "writePermission still declared keeps "
                    + "guarding them — permissions are NOT "
                    + "removed by this.");
        } else {
            sb.append("\n\nUnexporting can break other apps (and "
                    + "this app's own cross-process flows) that "
                    + "reach these components from outside.");
        }
        sb.append("\n\nStaged only: the installed original does "
                + "not change. This applies when the modified "
                + "copy is repackaged + installed (pairs with "
                + "Make debuggable, then Interact reaches them "
                + "directly). Undo from Changes like any other "
                + "manifest change.");
        if (splitCount > 0) {
            sb.append("\n\nSplit APK (").append(splitCount)
                    .append(" split(s)): only the base manifest "
                    + "is edited, mirroring per-component edits. "
                    + "Components declared only in a split "
                    + "manifest are not covered.");
        }
        return sb.toString();
    }

    /** Result text after staging (or after a no-op pass). */
    public static String resultMessage(Plan plan, boolean staged) {
        StringBuilder sb = new StringBuilder();
        if (staged) {
            sb.append("Staged exported=").append(plan.target)
                    .append(" on ").append(plan.toChange.size())
                    .append(" component(s).");
        } else {
            sb.append("Nothing staged: no receiver/provider "
                    + "needed exported=").append(plan.target)
                    .append(".");
        }
        sb.append("\nAlready exported=").append(plan.target)
                .append(": ").append(plan.already.size())
                .append("\nSkipped (reference/other, untouched): ")
                .append(plan.skipped.size());
        if (!plan.skipped.isEmpty()) {
            sb.append(names(plan.skipped, 20));
        }
        if (staged) {
            sb.append("\n\nTakes effect on repackage + install "
                    + "of the modified copy. Undo from Changes "
                    + "(restores the manifest snapshot from "
                    + "before this bulk change, which also "
                    + "undoes later manifest changes).");
        }
        return sb.toString();
    }

    /** One-line before/after for the staged Change record. */
    public static String changeSummary(Plan plan) {
        return plan.activities + " activity/alias, "
                + plan.receivers + " receiver(s), " + plan.providers
                + " provider(s), " + plan.services
                + " service(s): " + plan.toChange.size()
                + " to change, " + plan.already.size()
                + " already, " + plan.skipped.size() + " skipped";
    }
}
