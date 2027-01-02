package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;

/**
 * 3.394: Profile & backup account page.
 * Locked view (create / unlock master
 * password / biometric), unlocked list
 * with search, add/edit/delete, TOTP
 * live codes, generate, copy (30s clear),
 * import/export, autofill setup road.
 * Module toggle stays in Modules only.
 * Marker: password-vault-3.394 google-import-3.395
 */
public class VaultPanel394
        extends LinearLayout {

    private final Activity act;
    private String filter = "";
    private boolean ticking;
    static final int REQ_GOOGLE_CSV = 3951;
    private static VaultPanel394 pendingGoogle;

    public VaultPanel394(Activity a) {
        super(a);
        this.act = a;
        setOrientation(VERTICAL);
        setPadding(Ui.dp(a, 12f), Ui.dp(a, 8f),
                Ui.dp(a, 12f), Ui.dp(a, 10f));
        Vault394.crumb(a, "google-import-3.395 hide-default-options-3.395 section-info-3.395 settings-dropdown-3.395 sticky-category-3.395 profile-vault-3.395 panel open module="
                + Vault394.moduleOn(a)
                + " exists="
                + Vault394.exists(a));
        rebuild();
    }

    private void toast(String s) {
        Toast.makeText(act, s,
                Toast.LENGTH_LONG).show();
    }

    private EditText secretInput(String hint) {
        EditText e = Ui.input(act, hint);
        e.setInputType(InputType
                .TYPE_CLASS_TEXT
                | InputType
                        .TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private void rebuild() {
        removeAllViews();
        Activity a = act;
        addView(Ui.section(a,
                "Passwords & Authenticator"));
        if (!Vault394.moduleOn(a)) {
            addView(Ui.body(a,
                    "Module is OFF (Finder "
                    + "Settings > Modules > "
                    + "Password vault). Vault "
                    + "data stays encrypted on "
                    + "the phone either way."));
            return;
        }
        if (!Vault394.exists(a)) {
            rebuildCreate();
            return;
        }
        if (!Vault394.unlocked()) {
            rebuildLocked();
            return;
        }
        rebuildUnlocked();
    }

    private void rebuildCreate() {
        Activity a = act;
        addView(Ui.body(a,
                "No vault yet. Set a master "
                + "password (8+ characters). "
                + "Entries are encrypted with "
                + "a random key wrapped by "
                + "that password"
                + (Vault394.bioEnrolled(a)
                        ? " and by your "
                                + "fingerprint/"
                                + "face key"
                        : "")
                + ". If you forget the master "
                + "password and biometric "
                + "unlock is not set up, the "
                + "vault cannot be opened -- "
                + "export an encrypted backup "
                + "after setup."));
        EditText p1 = secretInput(
                "Master password");
        EditText p2 = secretInput(
                "Repeat master password");
        addView(p1);
        addView(p2);
        Button create = Ui.smallButton(a,
                "Create vault");
        create.setOnClickListener(v -> {
            String s1 = p1.getText()
                    .toString();
            if (!s1.equals(p2.getText()
                    .toString())) {
                toast("Passwords do not "
                        + "match");
                return;
            }
            String err = Vault394.create(a,
                    s1.toCharArray());
            if (err != null) {
                toast(err);
            } else {
                toast("Vault created");
                rebuild();
            }
        });
        addView(create);
        addView(Ui.section(a,
                "Restore encrypted backup"));
        Button imp = Ui.smallButton(a,
                "Import encrypted backup "
                        + "(paste)");
        imp.setOnClickListener(v ->
                pasteDialog("Paste CONTROL-"
                        + "VAULT-1 backup",
                        text -> {
                            String err = Vault394
                                    .importEncrypted(
                                            a, text);
                            toast(err == null
                                    ? "Backup "
                                            + "restored; "
                                            + "unlock "
                                            + "with its "
                                            + "master "
                                            + "password"
                                    : err);
                            rebuild();
                        }));
        addView(imp);
    }

    private void rebuildLocked() {
        Activity a = act;
        addView(Ui.body(a,
                "Vault locked. Unlock with "
                + "your master password"
                + (Vault394.bioWrapped(a)
                        ? " or biometric."
                        : ". Biometric unlock "
                                + "can be enabled "
                                + "after unlocking.")
                + " Auto-locks after 5 "
                + "minutes."));
        EditText p = secretInput(
                "Master password");
        addView(p);
        LinearLayout row = Ui.row(a);
        Button unlock = Ui.smallButton(a,
                "Unlock");
        unlock.setOnClickListener(v -> {
            String err = Vault394
                    .unlockPassword(a, p
                            .getText().toString()
                            .toCharArray());
            if (err != null) {
                toast(err);
            } else {
                rebuild();
            }
        });
        row.addView(unlock);
        if (Vault394.bioWrapped(a)
                && Vault394.bioEnrolled(a)) {
            Button bio = Ui.smallButton(a,
                    "Biometric unlock");
            bio.setOnClickListener(v ->
                    Vault394.unlockBio(a,
                            err -> {
                                if (err != null
                                        && !"cancelled"
                                                .equals(err)) {
                                    toast(err);
                                }
                                rebuild();
                            }));
            row.addView(bio);
        }
        addView(row);
    }

    private void rebuildUnlocked() {
        Activity a = act;
        Vault394.touch();
        int n = Vault394.entries() == null
                ? 0
                : Vault394.entries().length();
        addView(Ui.body(a, n + " entries · "
                + "auto-lock 5 min · copy "
                + "clears clipboard in 30s"));
        LinearLayout row = Ui.row(a);
        Button add = Ui.smallButton(a,
                "+ Add entry");
        add.setOnClickListener(v ->
                editDialog(-1));
        row.addView(add);
        Button otp = Ui.smallButton(a,
                "+ Authenticator (otpauth)");
        otp.setOnClickListener(v ->
                pasteDialog("Paste otpauth://"
                        + " link or TOTP secret",
                        text -> {
                            JSONObject e = Vault394
                                    .parseOtpAuth(
                                            text);
                            if (e == null) {
                                e = new JSONObject();
                                try {
                                    e.put("title",
                                            "Authenticator");
                                    e.put("username",
                                            "");
                                    e.put("password",
                                            "");
                                    e.put("url",
                                            "");
                                    e.put("notes",
                                            "");
                                    e.put("totp",
                                            text.trim());
                                    e.put("totpAlgo",
                                            "SHA1");
                                    e.put("totpDigits",
                                            6);
                                    e.put("totpPeriod",
                                            30);
                                } catch (Exception
                                        ignored) {
                                }
                            }
                            String err = Vault394
                                    .addOrUpdate(a,
                                            -1, e);
                            toast(err == null
                                    ? "Authenticator "
                                            + "added"
                                    : err);
                            rebuild();
                        }));
        row.addView(otp);
        Button lock = Ui.smallButton(a,
                "Lock now");
        lock.setOnClickListener(v -> {
            Vault394.lock();
            rebuild();
        });
        row.addView(lock);
        addView(row);

        EditText search = Ui.input(a,
                "Search entries");
        search.setText(filter);
        Button go = Ui.smallButton(a,
                "Search");
        go.setOnClickListener(v -> {
            filter = search.getText()
                    .toString().trim()
                    .toLowerCase(
                            java.util.Locale.US);
            rebuild();
        });
        LinearLayout srow = Ui.row(a);
        srow.addView(search,
                new LayoutParams(0, -2, 1f));
        srow.addView(go);
        addView(srow);

        boolean anyTotp = false;
        for (int i = 0; i < n; i++) {
            JSONObject e = Vault394.entry(i);
            String title = Vault394.field(e,
                    "title");
            String user = Vault394.field(e,
                    "username");
            if (!filter.isEmpty()
                    && !(title + " " + user
                            + " " + Vault394
                                    .field(e,
                                            "url"))
                            .toLowerCase(
                                    java.util
                                            .Locale.US)
                            .contains(filter)) {
                continue;
            }
            final int idx = i;
            String totp = Vault394.field(e,
                    "totp");
            addView(Ui.section(a,
                    title.isEmpty()
                            ? "(untitled)"
                            : title));
            StringBuilder sub =
                    new StringBuilder();
            if (!user.isEmpty()) {
                sub.append(user);
            }
            String url = Vault394.field(e,
                    "url");
            if (!url.isEmpty()) {
                if (sub.length() > 0) {
                    sub.append(" · ");
                }
                sub.append(url);
            }
            if (sub.length() > 0) {
                addView(Ui.body(a,
                        sub.toString()));
            }
            if (!totp.isEmpty()) {
                anyTotp = true;
                int period = e.optInt(
                        "totpPeriod", 30);
                String code = Vault394
                        .totpCode(totp,
                                e.optString(
                                        "totpAlgo",
                                        "SHA1"),
                                e.optInt(
                                        "totpDigits",
                                        6),
                                period);
                TextView codeView = Ui.body(a,
                        "Code " + code + "  ("
                        + Vault394
                                .totpSecondsLeft(
                                        period)
                        + "s)");
                codeView.setTextSize(20f);
                addView(codeView);
            }
            LinearLayout btns = Ui.row(a);
            if (!Vault394.field(e, "password")
                    .isEmpty()) {
                Button copyPw = Ui
                        .smallButton(a,
                                "Copy password");
                copyPw.setOnClickListener(v ->
                        Vault394.copySecret(a,
                                "Password",
                                Vault394.field(
                                        Vault394
                                                .entry(idx),
                                        "password")));
                btns.addView(copyPw);
            }
            if (!user.isEmpty()) {
                Button copyUser = Ui
                        .smallButton(a,
                                "Copy username");
                copyUser.setOnClickListener(
                        v -> Vault394
                                .copySecret(a,
                                        "Username",
                                        Vault394.field(
                                                Vault394.entry(
                                                        idx),
                                                "username")));
                btns.addView(copyUser);
            }
            if (!totp.isEmpty()) {
                Button copyCode = Ui
                        .smallButton(a,
                                "Copy code");
                copyCode.setOnClickListener(
                        v -> {
                            JSONObject en =
                                    Vault394.entry(
                                            idx);
                            Vault394.copySecret(
                                    a, "Code",
                                    Vault394.totpCode(
                                            Vault394.field(
                                                    en,
                                                    "totp"),
                                            en.optString(
                                                    "totpAlgo",
                                                    "SHA1"),
                                            en.optInt(
                                                    "totpDigits",
                                                    6),
                                            en.optInt(
                                                    "totpPeriod",
                                                    30)));
                        });
                btns.addView(copyCode);
            }
            Button edit = Ui.smallButton(a,
                    "Edit");
            edit.setOnClickListener(v ->
                    editDialog(idx));
            btns.addView(edit);
            Button del = Ui.smallButton(a,
                    "Delete");
            del.setOnClickListener(v -> {
                String err = Vault394
                        .delete(a, idx);
                toast(err == null
                        ? "Deleted" : err);
                rebuild();
            });
            btns.addView(del);
            addView(btns);
        }
        if (anyTotp && !ticking) {
            ticking = true;
            postDelayed(() -> {
                ticking = false;
                if (Vault394.unlocked()
                        && isShown()) {
                    rebuild();
                }
            }, 1000);
        }

        addView(Ui.section(a, "Autofill"));
        addView(Ui.body(a,
                "Pick Control as the system "
                + "autofill service, then "
                + "login fields in other apps "
                + "can fill from this vault "
                + "(unlock prompt first). "
                + "Matches by site/app name "
                + "in the entry title or URL."));
        Button af = Ui.smallButton(a,
                "Open autofill settings");
        if (DefaultRoles395.held(a, "AUTOFILL")) {
            af.setVisibility(android.view.View.GONE);
        }
        af.setOnClickListener(v -> {
            try {
                Intent i = new Intent(
                        Settings
                                .ACTION_REQUEST_SET_AUTOFILL_SERVICE);
                i.setData(android.net.Uri
                        .parse("package:"
                                + a.getPackageName()));
                a.startActivity(i);
            } catch (Throwable t) {
                try {
                    a.startActivity(new Intent(
                            Settings
                                    .ACTION_SETTINGS));
                } catch (Throwable ignored) {
                    toast("Open Settings > "
                            + "Passwords & "
                            + "accounts > "
                            + "Autofill service");
                }
            }
        });
        addView(af);


        addView(Ui.section(a, "Import from Google"));
        addView(Ui.body(a,
                "Google Password Manager: "
                + "passwords.google.com > "
                + "Settings (gear) > Export "
                + "passwords, or Google "
                + "Takeout > Passwords. Pick "
                + "the exported CSV here. It "
                + "is plaintext -- delete it "
                + "after importing."));
        LinearLayout grow0 = Ui.row(a);
        Button gOpen = Ui.smallButton(a,
                "Open Google export");
        gOpen.setOnClickListener(v -> {
            try {
                a.startActivity(new Intent(
                        Intent.ACTION_VIEW,
                        android.net.Uri.parse(
                        "https://passwords.google.com/settings")));
                toast("Export passwords there, "
                        + "then come back and "
                        + "Pick Google CSV file");
            } catch (Throwable t) {
                toast("Open passwords.google.com"
                        + "/settings in a browser");
            }
        });
        grow0.addView(gOpen);
        Button gTakeout = Ui.smallButton(a,
                "Google Takeout");
        gTakeout.setOnClickListener(v -> {
            try {
                a.startActivity(new Intent(
                        Intent.ACTION_VIEW,
                        android.net.Uri.parse(
                        "https://takeout.google.com/settings/takeout/custom/passwords")));
            } catch (Throwable t) {
                toast("Open takeout.google.com");
            }
        });
        grow0.addView(gTakeout);
        addView(grow0);
        LinearLayout grow = Ui.row(a);
        Button gPick = Ui.smallButton(a,
                "Pick Google CSV file");
        gPick.setOnClickListener(v -> {
            pendingGoogle = this;
            try {
                Intent i = new Intent(
                        Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                i.putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[]{"text/csv",
                                "text/comma-separated-values",
                                "text/plain",
                                "application/octet-stream"});
                a.startActivityForResult(i,
                        REQ_GOOGLE_CSV);
            } catch (Throwable t) {
                pendingGoogle = null;
                toast("No file picker; use Paste Google CSV");
            }
        });
        grow.addView(gPick);
        Button gPaste = Ui.smallButton(a,
                "Paste Google CSV");
        gPaste.setOnClickListener(v ->
                pasteDialog("Paste Google CSV "
                        + "(name,url,username,"
                        + "password,note)",
                        text -> {
                            toast(Vault394
                                    .importGoogleCsv(
                                            a, text));
                            rebuild();
                        }));
        grow.addView(gPaste);
        addView(grow);

        addView(Ui.section(a,
                "Backup / import / export"));
        LinearLayout brow = Ui.row(a);
        Button expEnc = Ui.smallButton(a,
                "Export encrypted");
        expEnc.setOnClickListener(v -> {
            String out = Vault394
                    .exportEncrypted(a);
            if (out == null) {
                toast("Export failed");
                return;
            }
            shareText("Control vault backup",
                    out);
        });
        brow.addView(expEnc);
        Button impPlain = Ui.smallButton(a,
                "Import (paste)");
        impPlain.setOnClickListener(v ->
                pasteDialog("Paste JSON "
                        + "entries, Bitwarden "
                        + "export, or otpauth://"
                        + " lines",
                        text -> {
                            String out = Vault394
                                    .importPlain(
                                            a, text);
                            toast(out);
                            rebuild();
                        }));
        brow.addView(impPlain);
        addView(brow);
        LinearLayout brow2 = Ui.row(a);
        Button expPlain = Ui.smallButton(a,
                "Export plaintext JSON");
        expPlain.setOnClickListener(v ->
                Ui.dialogBuilder(a)
                        .setTitle("Plaintext "
                                + "export")
                        .setMessage("This "
                                + "shares every "
                                + "password and "
                                + "TOTP secret "
                                + "unencrypted. "
                                + "Anyone with "
                                + "the text owns "
                                + "the accounts. "
                                + "Continue?")
                        .setNegativeButton(
                                "Cancel", null)
                        .setPositiveButton(
                                "Share plaintext",
                                (d, w) -> {
                                    String out =
                                            Vault394
                                                    .exportPlain();
                                    if (out != null) {
                                        shareText(
                                                "Control "
                                                        + "vault "
                                                        + "plaintext",
                                                out);
                                    }
                                })
                        .show());
        brow2.addView(expPlain);
        if (Vault394.bioEnrolled(a)
                && !Vault394.bioWrapped(a)) {
            Button bio = Ui.smallButton(a,
                    "Enable biometric unlock");
            bio.setOnClickListener(v ->
                    Vault394.enableBio(a,
                            err -> {
                                toast(err == null
                                        ? "Biometric "
                                                + "unlock "
                                                + "enabled"
                                        : err);
                                rebuild();
                            }));
            brow2.addView(bio);
        }
        addView(brow2);

        addView(Ui.section(a,
                "Master password"));
        EditText np = secretInput(
                "New master password");
        addView(np);
        Button change = Ui.smallButton(a,
                "Change master password");
        change.setOnClickListener(v -> {
            String err = Vault394
                    .changePassword(a, np
                            .getText().toString()
                            .toCharArray());
            toast(err == null
                    ? "Master password changed"
                    : err);
        });
        addView(change);
        addView(Ui.body(a,
                "Ceilings: no QR camera scan "
                + "yet (paste otpauth:// or "
                + "the secret). Encrypted "
                + "backup opens with its "
                + "master password on any "
                + "Control install; biometric "
                + "wrap is device-bound and "
                + "re-enabled after restore."));
    }


    static boolean handleGoogleResult(Activity a,
            int request, int result, Intent data) {
        if (request != REQ_GOOGLE_CSV) return false;
        VaultPanel394 panel = pendingGoogle;
        pendingGoogle = null;
        if (result != Activity.RESULT_OK
                || data == null
                || data.getData() == null) {
            return true;
        }
        new Thread(() -> {
            String out;
            try (java.io.InputStream in = a
                    .getContentResolver()
                    .openInputStream(data.getData())) {
                if (in == null) throw new Exception("file unreadable");
                java.io.ByteArrayOutputStream bos =
                        new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int r;
                while ((r = in.read(buf)) > 0) {
                    bos.write(buf, 0, r);
                    if (bos.size() > 10 * 1024 * 1024)
                        throw new Exception("CSV over 10 MB");
                }
                out = Vault394.importGoogleCsv(a,
                        new String(bos.toByteArray(),
                                java.nio.charset.StandardCharsets.UTF_8));
            } catch (Throwable t) {
                out = "Google import failed: "
                        + t.getMessage();
            }
            final String msg = out;
            a.runOnUiThread(() -> {
                Toast.makeText(a, msg,
                        Toast.LENGTH_LONG).show();
                if (panel != null) panel.rebuild();
            });
        }).start();
        return true;
    }

    private void shareText(String title,
            String text) {
        try {
            Intent i = new Intent(
                    Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_SUBJECT,
                    title);
            i.putExtra(Intent.EXTRA_TEXT, text);
            act.startActivity(Intent
                    .createChooser(i, title));
        } catch (Throwable t) {
            Vault394.copySecret(act, title,
                    text);
        }
    }

    private interface PasteCallback {
        void got(String text);
    }

    private void pasteDialog(String title,
            PasteCallback cb) {
        EditText input = Ui.input(act, title);
        input.setMinLines(4);
        Ui.dialogBuilder(act)
                .setTitle(title)
                .setView(input)
                .setNegativeButton("Cancel",
                        null)
                .setPositiveButton("Import",
                        (d, w) -> cb.got(input
                                .getText()
                                .toString()))
                .show();
    }

    private void editDialog(int index) {
        Activity a = act;
        JSONObject cur = index >= 0
                ? Vault394.entry(index) : null;
        LinearLayout form = new LinearLayout(a);
        form.setOrientation(VERTICAL);
        EditText title = Ui.input(a, "Title");
        EditText user = Ui.input(a,
                "Username / email");
        EditText pass = secretInput(
                "Password");
        EditText url = Ui.input(a,
                "URL / app (autofill match)");
        EditText totp = Ui.input(a,
                "TOTP secret or otpauth://");
        EditText notes = Ui.input(a, "Notes");
        if (cur != null) {
            title.setText(Vault394.field(cur,
                    "title"));
            user.setText(Vault394.field(cur,
                    "username"));
            pass.setText(Vault394.field(cur,
                    "password"));
            url.setText(Vault394.field(cur,
                    "url"));
            totp.setText(Vault394.field(cur,
                    "totp"));
            notes.setText(Vault394.field(cur,
                    "notes"));
        }
        form.addView(title);
        form.addView(user);
        form.addView(pass);
        Button gen = Ui.smallButton(a,
                "Generate password (20)");
        gen.setOnClickListener(v -> pass
                .setText(Vault394
                        .generatePassword(20)));
        form.addView(gen);
        form.addView(url);
        form.addView(totp);
        form.addView(notes);
        ScrollView sv = new ScrollView(a);
        sv.addView(form);
        Ui.dialogBuilder(a)
                .setTitle(index >= 0
                        ? "Edit entry"
                        : "Add entry")
                .setView(sv)
                .setNegativeButton("Cancel",
                        null)
                .setPositiveButton("Save",
                        (d, w) -> {
                            try {
                                JSONObject e =
                                        cur != null
                                                ? new JSONObject(
                                                        cur.toString())
                                                : new JSONObject();
                                e.put("title",
                                        title.getText()
                                                .toString()
                                                .trim());
                                e.put("username",
                                        user.getText()
                                                .toString()
                                                .trim());
                                e.put("password",
                                        pass.getText()
                                                .toString());
                                e.put("url",
                                        url.getText()
                                                .toString()
                                                .trim());
                                String t = totp
                                        .getText()
                                        .toString()
                                        .trim();
                                JSONObject otp =
                                        Vault394
                                                .parseOtpAuth(
                                                        t);
                                if (otp != null) {
                                    e.put("totp",
                                            otp.optString(
                                                    "totp"));
                                    e.put("totpAlgo",
                                            otp.optString(
                                                    "totpAlgo"));
                                    e.put("totpDigits",
                                            otp.optInt(
                                                    "totpDigits",
                                                    6));
                                    e.put("totpPeriod",
                                            otp.optInt(
                                                    "totpPeriod",
                                                    30));
                                } else {
                                    e.put("totp", t);
                                    if (!e.has(
                                            "totpAlgo")) {
                                        e.put("totpAlgo",
                                                "SHA1");
                                        e.put("totpDigits",
                                                6);
                                        e.put("totpPeriod",
                                                30);
                                    }
                                }
                                e.put("notes",
                                        notes.getText()
                                                .toString());
                                String err = Vault394
                                        .addOrUpdate(
                                                a,
                                                index,
                                                e);
                                toast(err == null
                                        ? "Saved"
                                        : err);
                                rebuild();
                            } catch (Throwable t) {
                                toast("Save "
                                        + "failed: "
                                        + t.getMessage());
                            }
                        })
                .show();
    }
}
