package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.service.autofill.Dataset;
import android.view.autofill.AutofillId;
import android.view.autofill.AutofillManager;
import android.view.autofill.AutofillValue;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;
import android.widget.Toast;
import java.util.List;
import org.json.JSONObject;

/**
 * 3.394: autofill unlock road. Opened by
 * the system when a login field asks
 * Control vault to fill and the vault is
 * locked. Unlock (biometric or master
 * password), pick the matching entry,
 * return it as the authentication result
 * dataset. Marker: password-vault-3.394
 */
public class VaultAuthActivity394
        extends Activity {

    private AutofillId userId;
    private AutofillId passId;
    private String match = "";

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        try {
            userId = getIntent()
                    .getParcelableExtra(
                            VaultAutofillService394
                                    .EXTRA_USER_ID);
            passId = getIntent()
                    .getParcelableExtra(
                            VaultAutofillService394
                                    .EXTRA_PASS_ID);
            match = getIntent().getStringExtra(
                    VaultAutofillService394
                            .EXTRA_MATCH);
            if (match == null) match = "";
        } catch (Throwable ignored) {
        }
        rebuild();
        if (!Vault394.unlocked()
                && Vault394.bioWrapped(this)
                && Vault394.bioEnrolled(this)) {
            Vault394.unlockBio(this, err -> {
                if (err == null) {
                    rebuild();
                }
            });
        }
    }

    private void rebuild() {
        LinearLayout root =
                new LinearLayout(this);
        root.setOrientation(
                LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16f),
                Ui.dp(this, 16f),
                Ui.dp(this, 16f),
                Ui.dp(this, 16f));
        root.addView(Ui.section(this,
                "Control vault"));
        if (!Vault394.exists(this)) {
            root.addView(Ui.body(this,
                    "No vault yet. Create one "
                    + "in Finder Settings > "
                    + "Profile & backup > "
                    + "Passwords & "
                    + "Authenticator."));
            setContentView(wrap(root));
            return;
        }
        if (!Vault394.unlocked()) {
            root.addView(Ui.body(this,
                    "Unlock to fill "
                    + (match.isEmpty()
                            ? "this login"
                            : match)
                    + "."));
            EditText p = Ui.input(this,
                    "Master password");
            p.setInputType(android.text
                    .InputType.TYPE_CLASS_TEXT
                    | android.text.InputType
                            .TYPE_TEXT_VARIATION_PASSWORD);
            root.addView(p);
            Button unlock = Ui.smallButton(
                    this, "Unlock");
            unlock.setOnClickListener(v -> {
                String err = Vault394
                        .unlockPassword(this,
                                p.getText()
                                        .toString()
                                        .toCharArray());
                if (err != null) {
                    Toast.makeText(this, err,
                            Toast.LENGTH_LONG)
                            .show();
                } else {
                    rebuild();
                }
            });
            root.addView(unlock);
            if (Vault394.bioWrapped(this)
                    && Vault394
                            .bioEnrolled(this)) {
                Button bio = Ui.smallButton(
                        this,
                        "Biometric unlock");
                bio.setOnClickListener(v ->
                        Vault394.unlockBio(
                                this, err -> {
                                    if (err != null
                                            && !"cancelled"
                                                    .equals(err)) {
                                        Toast.makeText(
                                                this,
                                                err,
                                                Toast.LENGTH_LONG)
                                                .show();
                                    }
                                    rebuild();
                                }));
                root.addView(bio);
            }
            setContentView(wrap(root));
            return;
        }
        root.addView(Ui.body(this,
                "Pick the entry to fill"
                + (match.isEmpty() ? ""
                        : " for " + match)
                + ":"));
        List<Integer> hits =
                Vault394.matchIndexes(match);
        boolean matched = !hits.isEmpty();
        int total = Vault394.entries()
                .length();
        int count = matched ? hits.size()
                : Math.min(20, total);
        if (count == 0) {
            root.addView(Ui.body(this,
                    "Vault is empty. Add an "
                    + "entry in Passwords & "
                    + "Authenticator first."));
        }
        for (int k = 0; k < count; k++) {
            int idx = matched ? hits.get(k)
                    : k;
            JSONObject e =
                    Vault394.entry(idx);
            Button b = Ui.smallButton(this,
                    Vault394.field(e, "title")
                    + " (" + Vault394.field(
                            e, "username")
                    + ")");
            b.setOnClickListener(v ->
                    finishWith(e));
            root.addView(b);
        }
        setContentView(wrap(root));
    }

    private ScrollView wrap(LinearLayout root) {
        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        return sv;
    }

    private void finishWith(JSONObject e) {
        try {
            RemoteViews rv = new RemoteViews(
                    getPackageName(),
                    android.R.layout
                            .simple_list_item_1);
            rv.setTextViewText(
                    android.R.id.text1,
                    "Control vault: "
                    + Vault394.field(e,
                            "title"));
            Dataset.Builder b =
                    new Dataset.Builder(rv);
            if (userId != null) {
                b.setValue(userId,
                        AutofillValue.forText(
                                Vault394.field(e,
                                        "username")));
            }
            if (passId != null) {
                b.setValue(passId,
                        AutofillValue.forText(
                                Vault394.field(e,
                                        "password")));
            }
            Intent result = new Intent();
            result.putExtra(AutofillManager
                    .EXTRA_AUTHENTICATION_RESULT,
                    b.build());
            setResult(RESULT_OK, result);
            Vault394.crumb(this,
                    "autofill auth fill match="
                            + match);
        } catch (Throwable t) {
            setResult(RESULT_CANCELED);
        }
        finish();
    }
}
