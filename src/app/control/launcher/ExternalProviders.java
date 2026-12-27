/* M1 provenance: exact-patch-java. Verbatim from patches/src/ExternalProviders.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import java.lang.reflect.Method;

/**
 * ACCESS_CONTENT_PROVIDERS_EXTERNALLY via bridge/helper (3.158).
 *
 * Reality: the permission is already declared in Control's
 * manifest (Control declares ~710 uses-permissions), but its
 * protection level is signature, so Android only grants it to
 * platform-signed / privileged apps. `pm grant` from the shell
 * bridge can only change runtime (dangerous) permissions and
 * development-flagged ones (e.g. WRITE_SECURE_SETTINGS); for
 * this permission PackageManager refuses. This class attempts
 * the governed bridge grant anyway and reports the exact
 * result + checkPermission state before/after, never faking
 * success. The useful equivalent is the shell-uid road:
 * provider ops run by the privileged helper as shell
 * (uid 2000) via the `content` CLI, which in practice reaches
 * non-exported providers the direct road cannot.
 */
public final class ExternalProviders {

    public static final String PERMISSION =
            "android.permission.ACCESS_CONTENT_PROVIDERS_EXTERNALLY";

    // PermissionInfo protection levels (base, low nibble).
    static final int PROT_NORMAL = 0;
    static final int PROT_DANGEROUS = 1;
    static final int PROT_SIGNATURE = 2;
    static final int PROT_SIGNATURE_OR_SYSTEM = 3;
    // PermissionInfo protection flags.
    static final int FLAG_PRIVILEGED = 0x10;
    static final int FLAG_DEVELOPMENT = 0x20;
    static final int FLAG_APPOP = 0x40;
    static final int FLAG_PREINSTALLED = 0x80;

    private ExternalProviders() {}

    /** Pure: human name for a protectionLevel value. */
    public static String protectionName(int level) {
        String base;
        switch (level & 0xF) {
            case PROT_NORMAL: base = "normal"; break;
            case PROT_DANGEROUS: base = "dangerous (runtime)"; break;
            case PROT_SIGNATURE: base = "signature"; break;
            case PROT_SIGNATURE_OR_SYSTEM:
                base = "signatureOrSystem"; break;
            default: base = "level " + (level & 0xF); break;
        }
        StringBuilder sb = new StringBuilder(base);
        if ((level & FLAG_PRIVILEGED) != 0) {
            sb.append("|privileged");
        }
        if ((level & FLAG_DEVELOPMENT) != 0) {
            sb.append("|development");
        }
        if ((level & FLAG_APPOP) != 0) sb.append("|appop");
        if ((level & FLAG_PREINSTALLED) != 0) {
            sb.append("|preinstalled");
        }
        return sb.toString();
    }

    /** Pure: can `pm grant` change this permission at all?
     *  Runtime permissions yes; development-flagged yes
     *  (WRITE_SECURE_SETTINGS road); pure signature no. */
    public static boolean pmGrantCanChange(int level) {
        return (level & 0xF) == PROT_DANGEROUS
                || (level & FLAG_DEVELOPMENT) != 0;
    }

    /** Pure: honest verdict line from before/after grant
     *  state and the bridge's exact words. */
    public static String grantVerdict(boolean before,
            boolean after, boolean bridgeOk, String bridgeText) {
        String words = bridgeText == null ? ""
                : bridgeText.trim();
        if (after) {
            return "GRANTED — checkPermission now returns "
                    + "granted for " + PERMISSION
                    + (words.isEmpty() ? "."
                            : ".\nBridge said: " + words);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("NOT granted — checkPermission still "
                + "denied");
        if (before) sb.append(" (was granted before?)");
        sb.append(".\nBridge ");
        sb.append(bridgeOk ? "answered: " : "refused: ");
        sb.append(words.isEmpty() ? "(no words)" : words);
        if (words.contains("allowlist")) {
            sb.append("\nThat allowlist refusal means the "
                    + "running bridge is still old code — "
                    + "restart the bridge in Deep view, "
                    + "then retry.");
        }
        sb.append("\nExpected on a normal install: this "
                + "is a signature permission, so pm grant "
                + "cannot grant it to a non-platform app. "
                + "Use the shell (helper) provider road "
                + "instead — it speaks as shell uid 2000.");
        return sb.toString();
    }

    /** Pure: validate a shell-road content command. Only the
     *  exact shape ComponentInteract.contentCommand builds:
     *  content <op> --uri 'content://...' with every value
     *  single-quoted; no unquoted shell metacharacters. */
    public static boolean validShellContentCommand(String cmd) {
        if (cmd == null) return false;
        // 3.187: governed window commands via helper.
        if (WindowCommands.validWindowCommand(cmd)) {
            return true;
        }
        String c = cmd.trim();
        String[] ops = {"query", "insert", "update",
                "delete", "call"};
        boolean opOk = false;
        for (String op : ops) {
            if (c.startsWith("content " + op + " --uri 'content://")) {
                opOk = true;
                break;
            }
        }
        if (!opOk) return false;
        if (c.length() > 8000) return false;
        boolean inQuote = false;
        for (int i = 0; i < c.length(); i++) {
            char ch = c.charAt(i);
            if (!inQuote && ch == '\\' && i + 1 < c.length()
                    && c.charAt(i + 1) == '\'') {
                // shellQuote escape '\'' : close, \', reopen.
                // The escaped quote does not toggle state.
                i++;
                continue;
            }
            if (ch == '\'') {
                inQuote = !inQuote;
                continue;
            }
            if (inQuote) {
                if (ch == '\n' || ch == '\r') return false;
                continue;
            }
            if (";&|`$<>\n\r\\".indexOf(ch) >= 0) {
                return false;
            }
        }
        return !inQuote;
    }

    /** Current grant state + protection, for UI display. */
    public static String stateLine(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            int check = pm.checkPermission(PERMISSION,
                    ctx.getPackageName());
            String prot = "unknown";
            boolean changeable = false;
            try {
                PermissionInfo info =
                        pm.getPermissionInfo(PERMISSION, 0);
                prot = protectionName(info.protectionLevel);
                changeable = pmGrantCanChange(
                        info.protectionLevel);
            } catch (Exception ignored) {
            }
            return PERMISSION + "\nDeclared in manifest: yes"
                    + "\nProtection: " + prot
                    + "\ncheckPermission: "
                    + (check == PackageManager.PERMISSION_GRANTED
                            ? "GRANTED" : "denied")
                    + "\npm grant can change it: "
                    + (changeable ? "yes"
                            : "no (signature — platform/"
                                    + "privileged only)");
        } catch (Throwable t) {
            return PERMISSION + "\nState check failed: "
                    + t.getClass().getSimpleName()
                    + (t.getMessage() == null ? ""
                            : ": " + t.getMessage());
        }
    }

    public static boolean isGranted(Context ctx) {
        try {
            return ctx.getPackageManager().checkPermission(
                    PERMISSION, ctx.getPackageName())
                    == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Attempt the governed bridge grant (pm grant as shell)
     *  via BridgeControl.grantPermission by reflection, then
     *  report exact bridge words + before/after state.
     *  Blocking; call off the UI thread. */
    public static String attemptGrantViaBridge(Context ctx) {
        boolean before = isGranted(ctx);
        boolean ok = false;
        String words;
        try {
            Class<?> bc = Class.forName(
                    "app.control.launcher.BridgeControl");
            Method m = bc.getMethod("grantPermission",
                    Context.class, String.class, String.class,
                    String.class);
            Object resp = m.invoke(null, ctx, "UI",
                    ctx.getPackageName(), PERMISSION);
            ok = resp.getClass().getField("ok")
                    .getBoolean(resp);
            String text = (String) resp.getClass()
                    .getField("text").get(resp);
            String error = (String) resp.getClass()
                    .getField("error").get(resp);
            words = ok ? text : error;
            if (words == null || words.trim().isEmpty()) {
                words = ok ? text : error;
            }
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null
                    ? t.getCause() : t;
            words = cause.getClass().getSimpleName()
                    + (cause.getMessage() == null ? ""
                            : ": " + cause.getMessage())
                    + " (is the bridge paired/running? "
                    + "Deep view starts it)";
        }
        boolean after = isGranted(ctx);
        return grantVerdict(before, after, ok, words)
                + "\n\n" + stateLine(ctx);
    }
}
