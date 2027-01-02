/* M1 provenance: exact-patch-java. Verbatim from patches/src/AdminAccount.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.reflect.Method;
import org.json.JSONObject;

/**
 * Provisioning admin account (3.163).
 *
 * Before 3.163 the provisioning-profile administration
 * panel was hardcoded to Adam's Control account
 * (ProvisioningProfiles.ADAM_NUMBER = "6353522"): only a
 * phone signed in with that Control number (or alias)
 * could list/create/edit/revoke profiles or issue QRs.
 *
 * Now the admin account is a stored, editable value:
 * - Stored in the existing "provisioning_profiles" prefs
 *   under "admin_account".
 * - Migration: when nothing is stored yet, the legacy
 *   hardcoded account still applies, so existing admin
 *   phones keep working until someone explicitly changes
 *   it. Nothing is silently re-pointed.
 * - It is changed only by an explicit action in the
 *   Device admin screen (SettingsAdminActivity): type a
 *   Control number, or tap "Use my current Control
 *   number", then confirm. No silent privilege change.
 * - Provisioning payloads carry the stored admin account
 *   (plus the issuing phone's current Control number) in
 *   the admin-extras bundle, and a newly provisioned
 *   phone adopts that admin account, so the fleet follows
 *   the account instead of the old hardcoded one.
 */
public final class AdminAccount {

    static final String PREFS = "provisioning_profiles";
    static final String KEY_ADMIN = "admin_account";
    /** Pre-3.163 hardcoded admin; migration default only. */
    static final String LEGACY_ADMIN = "6353522";
    private static final String CONTROL_PREFS =
            "control_prefs";

    private AdminAccount() {}

    // ---- pure helpers (harness-tested) ----

    /** 5-digit default; legacy 7-digit aliases still
     *  validate so old admin/alias access is kept. */
    public static boolean validAccount(String value) {
        return value != null
                && value.matches("[1-9][0-9]{4}([0-9]{2})?");
    }

    public static String normalize(String value) {
        if (value == null) return "";
        return value.replaceAll("[^0-9]", "");
    }

    public static boolean isAdminValue(String admin,
                                       String myNumber,
                                       String aliasNumber) {
        if (!validAccount(admin)) return false;
        return admin.equals(myNumber)
                || admin.equals(aliasNumber);
    }

    /** Stored value wins; legacy only when unset/invalid. */
    public static String resolveAdmin(String stored) {
        String n = normalize(stored);
        return validAccount(n) ? n : LEGACY_ADMIN;
    }

    // ---- stored account ----

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    /** True once an admin account has been explicitly set. */
    public static boolean isMigrated(Context c) {
        try {
            return c != null && validAccount(normalize(
                    prefs(c).getString(KEY_ADMIN, null)));
        } catch (Throwable t) {
            return false;
        }
    }

    public static String adminAccount(Context c) {
        try {
            if (c == null) return LEGACY_ADMIN;
            return resolveAdmin(
                    prefs(c).getString(KEY_ADMIN, null));
        } catch (Throwable t) {
            return LEGACY_ADMIN;
        }
    }

    /**
     * 3.389: the admin account follows its identity to
     * the 5-digit default. Only fires on the phone whose
     * own number migrated and only when the stored (or
     * legacy-default) admin is that same old number, so
     * no other phone's admin setting changes. Alias
     * access in isAdminValue is kept regardless.
     */
    public static void onNumberMigrated(Context c,
                                        String oldNumber,
                                        String newNumber) {
        try {
            if (c == null || oldNumber == null
                    || !validAccount(newNumber)
                    || newNumber.length() != 5) return;
            if (adminAccount(c).equals(oldNumber)) {
                prefs(c).edit()
                        .putString(KEY_ADMIN, newNumber)
                        .apply();
            }
        } catch (Throwable t) {}
    }

    /** Explicit admin action only; validated. */
    public static boolean setAdminAccount(Context c,
                                          String value) {
        String n = normalize(value);
        if (c == null || !validAccount(n)) return false;
        try {
            prefs(c).edit().putString(KEY_ADMIN, n).apply();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String prefNumber(Context c, String key) {
        try {
            String v = c.getSharedPreferences(CONTROL_PREFS,
                    Context.MODE_PRIVATE).getString(key, "");
            return v == null ? "" : v;
        } catch (Throwable t) {
            return "";
        }
    }

    public static String myNumber(Context c) {
        return c == null ? ""
                : prefNumber(c, "call_number");
    }

    public static String aliasNumber(Context c) {
        return c == null ? ""
                : prefNumber(c, "call_number_alias");
    }

    public static boolean isAdmin(Context c) {
        try {
            return c != null && isAdminValue(
                    adminAccount(c), myNumber(c),
                    aliasNumber(c));
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Replacement gate for ProvisioningProfiles.requireAdam.
     * Same denial behaviour, but names the stored admin
     * account and where to change it.
     */
    public static boolean requireAdmin(Activity activity) {
        try {
            if (activity == null) return false;
            if (isAdmin(activity)) return true;
            String my = myNumber(activity);
            String alias = aliasNumber(activity);
            String signedIn = my.isEmpty()
                    ? "no Control number claimed on this phone"
                    : "Control number " + my
                            + (alias.isEmpty() ? ""
                                    : " (alias " + alias + ")");
            new AlertDialog.Builder(activity)
                    .setTitle("Administration panel"
                            + " — access denied")
                    .setMessage("Provisioning profile "
                            + "administration is restricted to "
                            + "the provisioning admin account ("
                            + adminAccount(activity) + ").\n\n"
                            + "This phone is signed in as "
                            + signedIn + ", so profile "
                            + "list/create/edit/revoke, QR "
                            + "issuing, and device records are "
                            + "not available here.\n\n"
                            + "To move administration to a new "
                            + "Control account, open Settings "
                            + "→ Device admin → Provisioning "
                            + "admin account and set it there.")
                    .setPositiveButton("Close",
                            (DialogInterface.OnClickListener)
                                    null)
                    .show();
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- provisioning payload ----

    /**
     * Add admin account + issuing identity to a
     * provisioning payload's admin-extras bundle. Returns
     * the original payload unchanged on any failure, so QR
     * issuing never breaks because of this.
     */
    public static String decoratePayload(Context c,
                                         String payload) {
        try {
            if (c == null || payload == null) return payload;
            JSONObject root = new JSONObject(payload);
            String key =
                    "android.app.extra"
                            + ".PROVISIONING_ADMIN_EXTRAS_BUNDLE";
            JSONObject extras = root.optJSONObject(key);
            if (extras == null) {
                extras = new JSONObject();
                root.put(key, extras);
            }
            extras.put("control_admin_account",
                    adminAccount(c));
            String my = myNumber(c);
            if (validAccount(my)) {
                extras.put("control_admin_issuer", my);
            }
            return root.toString();
        } catch (Throwable t) {
            return payload;
        }
    }

    /**
     * Hook: ProvisioningProfiles.onProvisioned entry.
     * extras is the IntentExtras interface instance; read
     * via reflection to avoid a compile stub. A valid
     * provisioned admin account is adopted as stored.
     */
    public static void onProvisioned(Context c,
                                     Object extras) {
        try {
            if (c == null || extras == null) return;
            Method get = extras.getClass()
                    .getMethod("get", String.class);
            Object v = get.invoke(extras,
                    "control_admin_account");
            if (v instanceof String) {
                setAdminAccount(c, (String) v);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---- Device admin screen rows ----

    public static void addSettingsRows(
            final Activity activity, LinearLayout column) {
        if (activity == null || column == null) return;
        try {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 32, 0, 16);

            TextView title = new TextView(activity);
            title.setText("Provisioning admin account");
            title.setTextSize(17f);
            row.addView(title);

            final TextView summary = new TextView(activity);
            summary.setTextSize(13f);
            row.addView(summary);

            final EditText input = new EditText(activity);
            input.setHint("5-digit Control number (old 7-digit alias accepted)");
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            input.setSingleLine(true);
            row.addView(input);

            Button useMine = new Button(activity);
            useMine.setText("Use my current Control number");
            row.addView(useMine);

            Button save = new Button(activity);
            save.setText("Set provisioning admin account");
            row.addView(save);

            column.addView(row);
            // 3.277 security tab: display only on
            // after fingerprint.
            FingerprintDisplay277.addSettingsRows(
                    activity, column);
            refresh(activity, summary, input);

            useMine.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String my = myNumber(activity);
                            if (validAccount(my)) {
                                input.setText(my);
                            } else {
                                Toast.makeText(activity,
                                        "No Control number "
                                                + "claimed on "
                                                + "this phone yet",
                                        Toast.LENGTH_LONG)
                                        .show();
                            }
                        }
                    });
            save.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            confirmSet(activity, summary,
                                    input);
                        }
                    });
        } catch (Throwable ignored) {
        }
    }

    private static void refresh(Activity activity,
                                TextView summary,
                                EditText input) {
        String admin = adminAccount(activity);
        String my = myNumber(activity);
        summary.setText("Only the admin account can manage "
                + "provisioning profiles and issue "
                + "device-owner QRs.\nCurrent admin: "
                + admin
                + (isMigrated(activity) ? ""
                        : " (legacy default — not yet "
                                + "moved to a new account)")
                + "\nThis phone: "
                + (my.isEmpty() ? "no Control number claimed"
                        : my)
                + (isAdmin(activity)
                        ? " — this phone is the admin"
                        : " — this phone is not the admin")
                + "\nChanging this does not grant device "
                + "owner or any new privilege; it only "
                + "moves who may administer provisioning.");
        if (input.getText().toString().trim().isEmpty()) {
            input.setText(admin);
        }
    }

    private static void confirmSet(
            final Activity activity,
            final TextView summary, final EditText input) {
        final String value =
                normalize(input.getText().toString());
        if (!validAccount(value)) {
            Toast.makeText(activity,
                    "Enter a valid Control number "
                            + "(5 digits; old 7-digit alias "
                            + "accepted, no leading 0)",
                    Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle("Move provisioning admin?")
                .setMessage("Provisioning administration "
                        + "will move from "
                        + adminAccount(activity) + " to "
                        + value + ".\n\nPhones signed in as "
                        + value + " will be able to manage "
                        + "provisioning profiles and issue "
                        + "device-owner QRs; the old account "
                        + "will lose that access on this "
                        + "phone. New provisioning QRs will "
                        + "carry " + value + " as admin.")
                .setPositiveButton("Set admin account",
                        new DialogInterface
                                .OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d,
                                    int which) {
                                boolean ok = setAdminAccount(
                                        activity, value);
                                Toast.makeText(activity,
                                        ok ? "Provisioning "
                                                + "admin is now "
                                                + value
                                                : "Could not "
                                                + "save admin "
                                                + "account",
                                        Toast.LENGTH_LONG)
                                        .show();
                                refresh(activity, summary,
                                        input);
                            }
                        })
                .setNegativeButton("Cancel",
                        (DialogInterface.OnClickListener)
                                null)
                .show();
    }
}
