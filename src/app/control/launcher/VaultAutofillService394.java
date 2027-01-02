package app.control.launcher;

import android.app.PendingIntent;
import android.app.assist.AssistStructure;
import android.content.Intent;
import android.content.IntentSender;
import android.os.Build;
import android.os.CancellationSignal;
import android.service.autofill.AutofillService;
import android.service.autofill.Dataset;
import android.service.autofill.FillCallback;
import android.service.autofill.FillRequest;
import android.service.autofill.FillResponse;
import android.service.autofill.SaveCallback;
import android.service.autofill.SaveInfo;
import android.service.autofill.SaveRequest;
import android.view.View;
import android.view.autofill.AutofillId;
import android.view.autofill.AutofillValue;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/**
 * 3.394: Control as system autofill
 * service for the password vault.
 * Fill: find username/password fields by
 * autofill hint or id/text heuristics,
 * match vault entries by package/domain
 * against title/URL; locked vault ->
 * authentication dataset opening
 * VaultAuthActivity394. Save: capture
 * username/password into the vault when
 * unlocked, else ask to unlock first.
 * Marker: password-vault-3.394
 */
public class VaultAutofillService394
        extends AutofillService {

    static final String EXTRA_USER_ID =
            "vault_user_id";
    static final String EXTRA_PASS_ID =
            "vault_pass_id";
    static final String EXTRA_MATCH =
            "vault_match";

    static class Fields {
        AutofillId userId;
        AutofillId passId;
        String userValue = "";
        String passValue = "";
        String pkg = "";
        String domain = "";
    }

    static Fields scan(AssistStructure s) {
        Fields f = new Fields();
        if (s == null) return f;
        try {
            f.pkg = s.getActivityComponent()
                    .getPackageName();
        } catch (Throwable ignored) {
        }
        for (int i = 0;
                i < s.getWindowNodeCount();
                i++) {
            scanNode(s.getWindowNodeAt(i)
                    .getRootViewNode(), f);
        }
        return f;
    }

    private static void scanNode(
            AssistStructure.ViewNode n,
            Fields f) {
        if (n == null) return;
        try {
            if (n.getWebDomain() != null
                    && !n.getWebDomain()
                            .isEmpty()) {
                f.domain = n.getWebDomain();
            }
            String[] hints =
                    n.getAutofillHints();
            String hint = hints == null
                    ? "" : String.join(" ",
                            hints).toLowerCase(
                                    java.util
                                            .Locale.US);
            String id = n.getIdEntry() == null
                    ? "" : n.getIdEntry()
                            .toLowerCase(
                                    java.util
                                            .Locale.US);
            boolean isPass = hint.contains(
                    View.AUTOFILL_HINT_PASSWORD)
                    || id.contains("pass")
                    || n.getInputType()
                            == (android.text
                                    .InputType
                                    .TYPE_CLASS_TEXT
                                    | android.text
                                            .InputType
                                            .TYPE_TEXT_VARIATION_PASSWORD);
            boolean isUser = hint.contains(
                    View.AUTOFILL_HINT_USERNAME)
                    || hint.contains(
                            View.AUTOFILL_HINT_EMAIL_ADDRESS)
                    || id.contains("user")
                    || id.contains("email")
                    || id.contains("login");
            AutofillValue v =
                    n.getAutofillValue();
            String text = v != null
                    && v.isText()
                            ? v.getTextValue()
                                    .toString()
                            : "";
            if (isPass && f.passId == null) {
                f.passId = n.getAutofillId();
                f.passValue = text;
            } else if (isUser
                    && f.userId == null) {
                f.userId = n.getAutofillId();
                f.userValue = text;
            }
        } catch (Throwable ignored) {
        }
        for (int i = 0;
                i < n.getChildCount(); i++) {
            scanNode(n.getChildAt(i), f);
        }
    }

    private RemoteViews presentation(
            String text) {
        RemoteViews rv = new RemoteViews(
                getPackageName(),
                android.R.layout
                        .simple_list_item_1);
        rv.setTextViewText(android.R.id.text1,
                text);
        return rv;
    }

    static Dataset datasetFor(
            VaultAutofillService394 svc,
            Fields f, JSONObject e) {
        Dataset.Builder b = new Dataset
                .Builder(svc.presentation(
                        "Control vault: "
                        + Vault394.field(e,
                                "title")
                        + " (" + Vault394.field(
                                e, "username")
                        + ")"));
        if (f.userId != null) {
            b.setValue(f.userId,
                    AutofillValue.forText(
                            Vault394.field(e,
                                    "username")));
        }
        if (f.passId != null) {
            b.setValue(f.passId,
                    AutofillValue.forText(
                            Vault394.field(e,
                                    "password")));
        }
        return b.build();
    }

    @Override
    public void onFillRequest(
            FillRequest request,
            CancellationSignal cancel,
            FillCallback callback) {
        try {
            if (!Vault394.moduleOn(this)
                    || !Vault394.exists(this)) {
                callback.onSuccess(null);
                return;
            }
            AssistStructure s = request
                    .getFillContexts()
                    .get(request
                            .getFillContexts()
                            .size() - 1)
                    .getStructure();
            Fields f = scan(s);
            if (f.userId == null
                    && f.passId == null) {
                callback.onSuccess(null);
                return;
            }
            String match = f.domain.isEmpty()
                    ? f.pkg : f.domain;
            FillResponse.Builder rb =
                    new FillResponse.Builder();
            List<AutofillId> ids =
                    new ArrayList<>();
            if (f.userId != null) {
                ids.add(f.userId);
            }
            if (f.passId != null) {
                ids.add(f.passId);
            }
            rb.setSaveInfo(new SaveInfo.Builder(
                    SaveInfo.SAVE_DATA_TYPE_USERNAME
                            | SaveInfo
                                    .SAVE_DATA_TYPE_PASSWORD,
                    ids.toArray(
                            new AutofillId[0]))
                    .build());
            if (!Vault394.unlocked()) {
                Intent i = new Intent(this,
                        VaultAuthActivity394
                                .class);
                i.putExtra(EXTRA_USER_ID,
                        f.userId);
                i.putExtra(EXTRA_PASS_ID,
                        f.passId);
                i.putExtra(EXTRA_MATCH, match);
                int flags = PendingIntent
                        .FLAG_CANCEL_CURRENT;
                if (Build.VERSION.SDK_INT
                        >= 31) {
                    flags |= PendingIntent
                            .FLAG_MUTABLE;
                }
                IntentSender sender =
                        PendingIntent
                                .getActivity(this,
                                        394, i,
                                        flags)
                                .getIntentSender();
                rb.setAuthentication(ids
                        .toArray(
                                new AutofillId[0]),
                        sender,
                        presentation("Unlock "
                                + "Control vault"));
                callback.onSuccess(rb.build());
                Vault394.crumb(this,
                        "autofill locked "
                                + "prompt match="
                                + match);
                return;
            }
            List<Integer> hits = Vault394
                    .matchIndexes(match);
            if (hits.isEmpty()) {
                // Offer every entry; user
                // picks. Capped for sanity.
                int n = Math.min(10,
                        Vault394.entries()
                                .length());
                for (int i = 0; i < n; i++) {
                    hits.add(i);
                }
            }
            for (int idx : hits) {
                rb.addDataset(datasetFor(this,
                        f, Vault394
                                .entry(idx)));
            }
            callback.onSuccess(rb.build());
            Vault394.crumb(this,
                    "autofill fill match="
                            + match + " hits="
                            + hits.size());
        } catch (Throwable t) {
            callback.onFailure(
                    "Control vault autofill "
                            + "failed");
        }
    }

    @Override
    public void onSaveRequest(
            SaveRequest request,
            SaveCallback callback) {
        try {
            AssistStructure s = request
                    .getFillContexts()
                    .get(request
                            .getFillContexts()
                            .size() - 1)
                    .getStructure();
            Fields f = scan(s);
            if (f.passValue.isEmpty()) {
                callback.onSuccess();
                return;
            }
            if (!Vault394.unlocked()) {
                callback.onFailure("Unlock "
                        + "Control vault first "
                        + "(Settings > Profile "
                        + "& backup > Passwords "
                        + "& Authenticator), "
                        + "then save again");
                return;
            }
            JSONObject e = new JSONObject();
            String match = f.domain.isEmpty()
                    ? f.pkg : f.domain;
            e.put("title", match);
            e.put("username", f.userValue);
            e.put("password", f.passValue);
            e.put("url", match);
            e.put("notes", "Saved by "
                    + "autofill");
            e.put("totp", "");
            e.put("totpAlgo", "SHA1");
            e.put("totpDigits", 6);
            e.put("totpPeriod", 30);
            String err = Vault394
                    .addOrUpdate(this, -1, e);
            if (err == null) {
                callback.onSuccess();
                Vault394.crumb(this,
                        "autofill saved match="
                                + match);
            } else {
                callback.onFailure(err);
            }
        } catch (Throwable t) {
            callback.onFailure(
                    "Control vault save "
                            + "failed");
        }
    }
}
