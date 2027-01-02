/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.net.Uri;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.json.JSONObject;

public class ImportActivity extends ThemedActivity {
    private static final int REQ_PICK_FILE = 7301;
    private static final int REQ_SCAN = 7302;
    private LinearLayout keyBox;
    private LinearLayout passphraseBox;
    private EditText passphraseField;
    private EditText pasteField;
    private JSONObject pendingEnvelope;
    private String pendingKeyPayload;
    private TextView status;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Import profile"));
        linearLayoutColumn.addView(Ui.body(this, "Bring a profile from another phone, including contacts, account/identity keys, and password vault + authenticator. Importing replaces this phone's current profile — including its identity key: after import, this phone IS the imported identity, and its chat and walkie memberships come with it. There is no sign-in to redo, because there is no account."));
        this.status = Ui.text(this, "", 14.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 10, 0, 0, this));
        Button button = Ui.button(this, "Pick the encrypted profile file", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ImportActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 14, 0, 0, this));
        Button button2 = Ui.button(this, "Scan a QR code", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ImportActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Read the key from an NFC tag", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ImportActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        this.passphraseBox = Ui.column(this);
        this.passphraseBox.setVisibility(8);
        this.passphraseBox.addView(Ui.section(this, "Passphrase"));
        this.passphraseField = new EditText(this);
        this.passphraseField.setHint("Passphrase for this file");
        this.passphraseField.setTextColor(Ui.TEXT);
        this.passphraseField.setHintTextColor(Ui.DIM);
        this.passphraseField.setTextSize(16.0f);
        this.passphraseField.setSingleLine(true);
        this.passphraseField.setInputType(129);
        this.passphraseField.setBackgroundColor(Ui.SURFACE);
        this.passphraseField.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
        this.passphraseBox.addView(this.passphraseField);
        Button button4 = Ui.button(this, "Decrypt and import", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ImportActivity.this.lambda$onCreate$6(view);
            }
        });
        this.passphraseBox.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(this.passphraseBox);
        this.keyBox = Ui.column(this);
        this.keyBox.setVisibility(8);
        this.keyBox.addView(Ui.section(this, "Unlock with the key"));
        this.keyBox.addView(Ui.body(this, "Scan the transfer QR, read the NFC tag, or paste the key payload here. The key checks the file's fingerprint before anything is decrypted."));
        this.pasteField = new EditText(this);
        this.pasteField.setHint("Paste key payload");
        this.pasteField.setTextColor(Ui.TEXT);
        this.pasteField.setHintTextColor(Ui.DIM);
        this.pasteField.setTextSize(14.0f);
        this.pasteField.setBackgroundColor(Ui.SURFACE);
        this.pasteField.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
        this.keyBox.addView(this.pasteField, Ui.wrap(0, 8, 0, 0, this));
        Button button5 = Ui.button(this, "Use pasted key", true);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ImportActivity.this.lambda$onCreate$7(view);
            }
        });
        this.keyBox.addView(button5, Ui.wrap(0, 8, 0, 0, this));
        Button button6 = Ui.button(this, "Scan the key QR", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ImportActivity.this.lambda$onCreate$8(view);
            }
        });
        this.keyBox.addView(button6, Ui.wrap(0, 8, 0, 0, this));
        Button button7 = Ui.button(this, "Read the key from an NFC tag", false);
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ImportActivity.this.lambda$onCreate$9(view);
            }
        });
        this.keyBox.addView(button7, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(this.keyBox);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("*/*");
        startActivityForResult(intent, REQ_PICK_FILE);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        startActivityForResult(new Intent(this, (Class<?>) ScanActivity.class), REQ_SCAN);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        armNfcRead();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        final char[] charArray = this.passphraseField.getText().toString().toCharArray();
        if (charArray.length == 0 || this.pendingEnvelope == null) {
            return;
        }
        this.status.setText("Decrypting…");
        new Thread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() {
                ImportActivity.this.lambda$onCreate$5(charArray);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(char[] cArr) {
        try {
            final String strDecryptWithPassphrase = ProfileCrypto.decryptWithPassphrase(this.pendingEnvelope, cArr);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$onScanned$13(strDecryptWithPassphrase);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$onCreate$4();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4() {
        this.status.setText("That passphrase didn't work for this file.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        onKeyPayload(this.pasteField.getText().toString().trim());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        startActivityForResult(new Intent(this, (Class<?>) ScanActivity.class), REQ_SCAN);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        armNfcRead();
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i2 != -1 || intent == null) {
            return;
        }
        if (i == REQ_SCAN) {
            String stringExtra = intent.getStringExtra(ScanActivity.RESULT_TEXT);
            if (stringExtra != null) {
                onScanned(stringExtra);
                return;
            }
            return;
        }
        if (i == REQ_PICK_FILE && intent.getData() != null) {
            readPickedFile(intent.getData());
        }
    }

    private void readPickedFile(final Uri uri) {
        new Thread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                ImportActivity.this.lambda$readPickedFile$12(uri);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:32:0x004f A[EXC_TOP_SPLITTER, SYNTHETIC] */
    public /* synthetic */ void lambda$readPickedFile$12(Uri uri) {
        try (InputStream inputStreamOpenInputStream = getContentResolver().openInputStream(uri);
                BufferedReader bufferedReader = new BufferedReader(
                        new InputStreamReader(inputStreamOpenInputStream, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            char[] cArr = new char[8192];
            int i;
            while ((i = bufferedReader.read(cArr)) > 0) {
                sb.append(cArr, 0, i);
            }
            final JSONObject jSONObject = new JSONObject(sb.toString());
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda19
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$readPickedFile$10(jSONObject);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$readPickedFile$11();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readPickedFile$11() {
        this.status.setText("That file isn't a Control profile export.");
    }

    private void onScanned(String str) {
        if (ChannelInvite.isInvite(str)) {
            this.status.setText("That's a channel invite, and invites travel by sound now — ask the other phone to play the join sound and listen from the Walkie page (Listen for invite). This screen only takes profile codes.");
            return;
        }
        if (ContactCard.parse(str) != null) {
            this.status.setText("That's a contact card, and cards travel by sound now — ask the other phone to play it and listen from Contacts (Listen for a card). This screen only takes profile codes.");
            return;
        }
        if (ChatPage.parseChatKey(str) != null) {
            this.status.setText("That's a chat key, and keys travel by sound now — ask the other phone to play it and listen from Chat (Listen). This screen only takes profile codes.");
            return;
        }
        try {
            final JSONObject jSONObject = new JSONObject(str);
            if (ProfileCrypto.isQrFullPayload(jSONObject)) {
                this.status.setText("Decrypting…");
                new Thread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda14
                    @Override // java.lang.Runnable
                    public final void run() {
                        ImportActivity.this.lambda$onScanned$15(jSONObject);
                    }
                }).start();
            } else if (ProfileCrypto.isKeyPayload(jSONObject)) {
                onKeyPayload(str);
            } else if (!ProfileCrypto.isEnvelope(jSONObject)) {
                this.status.setText("That QR isn't a Control profile code.");
            } else {
                lambda$readPickedFile$10(jSONObject);
            }
        } catch (Exception e) {
            this.status.setText("That QR isn't a Control profile code.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onScanned$15(JSONObject jSONObject) {
        try {
            final String strDecryptQrPayload = ProfileCrypto.decryptQrPayload(jSONObject);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$onScanned$13(strDecryptQrPayload);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$onScanned$14();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onScanned$14() {
        this.status.setText("That QR didn't decrypt — is it a Control profile QR?");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: onEnvelope, reason: merged with bridge method [inline-methods] */
    public void lambda$readPickedFile$10(JSONObject jSONObject) {
        if (!ProfileCrypto.isEnvelope(jSONObject)) {
            this.status.setText("That file isn't an encrypted Control export.");
            return;
        }
        this.pendingEnvelope = jSONObject;
        String strOptString = jSONObject.optString("mode", "");
        this.passphraseBox.setVisibility("passphrase".equals(strOptString) ? 0 : 8);
        this.keyBox.setVisibility("key".equals(strOptString) ? 0 : 8);
        if ("passphrase".equals(strOptString)) {
            this.status.setText("File loaded. Enter its passphrase.");
            return;
        }
        if ("key".equals(strOptString)) {
            this.status.setText("File loaded. It needs its key — scan, tap, or paste it.");
            if (this.pendingKeyPayload != null) {
                onKeyPayload(this.pendingKeyPayload);
                return;
            }
            return;
        }
        this.status.setText("Unknown export mode in that file.");
    }

    private void onKeyPayload(String str) {
        try {
            JSONObject jSONObject = new JSONObject(str);
            if (!ProfileCrypto.isKeyPayload(jSONObject)) {
                this.status.setText("That isn't a Control key.");
                return;
            }
            this.pendingKeyPayload = str;
            if (this.pendingEnvelope == null) {
                this.keyBox.setVisibility(0);
                this.status.setText("Key received. Now pick the encrypted profile file.");
            } else {
                if (!jSONObject.getString("h").equals(ProfileCrypto.ciphertextHash(this.pendingEnvelope))) {
                    this.status.setText("This key doesn't match the file (fingerprint mismatch) — nothing was imported.");
                    return;
                }
                final byte[] bArrDecode = Base64.decode(jSONObject.getString("k"), 0);
                this.status.setText("Fingerprint matches. Decrypting…");
                new Thread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda13
                    @Override // java.lang.Runnable
                    public final void run() {
                        ImportActivity.this.lambda$onKeyPayload$18(bArrDecode);
                    }
                }).start();
            }
        } catch (Exception e) {
            this.status.setText("That isn't a Control key.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onKeyPayload$18(byte[] bArr) {
        try {
            final String strDecryptWithKey = ProfileCrypto.decryptWithKey(this.pendingEnvelope, bArr);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda16
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$onScanned$13(strDecryptWithKey);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda17
                @Override // java.lang.Runnable
                public final void run() {
                    ImportActivity.this.lambda$onKeyPayload$17();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onKeyPayload$17() {
        this.status.setText("Decryption failed.");
    }

    private void armNfcRead() {
        NfcAdapter defaultAdapter = NfcAdapter.getDefaultAdapter(this);
        if (defaultAdapter == null) {
            this.status.setText("This phone has no NFC.");
        } else if (!defaultAdapter.isEnabled()) {
            this.status.setText("NFC is off — turn it on in system settings.");
        } else {
            this.status.setText("Hold the tag against the back of the phone…");
            defaultAdapter.enableReaderMode(this, new NfcAdapter.ReaderCallback() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda3
                @Override // android.nfc.NfcAdapter.ReaderCallback
                public final void onTagDiscovered(Tag tag) {
                    ImportActivity.this.lambda$armNfcRead$20(tag);
                }
            }, TarConstants.PREFIXLEN_XSTAR, null);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$armNfcRead$20(Tag tag) {
        String strTextFromRecord = null;
        try {
            Ndef ndef = Ndef.get(tag);
            if (ndef != null) {
                ndef.connect();
                NdefMessage ndefMessage = ndef.getNdefMessage();
                ndef.close();
                if (ndefMessage != null && ndefMessage.getRecords().length > 0) {
                    strTextFromRecord = textFromRecord(ndefMessage.getRecords()[0]);
                }
            }
        } catch (Exception e) {
        }
        final String strTextFromRecordCapture = strTextFromRecord; // M2: capture copy; assigned in the try above
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ImportActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ImportActivity.this.lambda$armNfcRead$19(strTextFromRecordCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$armNfcRead$19(String str) {
        if (str == null) {
            this.status.setText("Couldn't read a key from that tag.");
        } else {
            onKeyPayload(str);
        }
    }

    private static String textFromRecord(NdefRecord ndefRecord) {
        byte[] payload = ndefRecord.getPayload();
        if (payload.length == 0) {
            return null;
        }
        int i = payload[0] & 63;
        try {
            return new String(payload, i + 1, (payload.length - 1) - i, (payload[0] & 128) != 0 ? StandardCharsets.UTF_16 : StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: install, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$onScanned$13(String str) {
        try {
            String strInstall = Profile.install(this, new JSONObject(str));
            if (strInstall != null) {
                this.status.setText(strInstall);
                return;
            }
            // 3.389: identity changed, so the previous
            // identity's number must not carry over. Clear
            // it and claim/migrate this identity's 5-digit
            // default (relay re-reads its existing number,
            // old number kept as alias).
            Prefs.get(this).edit().remove(Prefs.KEY_RELAY_REGISTERED).remove(Prefs.KEY_RELAY_REG_ATTEMPT).remove(Prefs.KEY_CALL_NUMBER).remove(Prefs.KEY_CALL_NUMBER_ALIAS).remove(Prefs.KEY_CALL_NUMBER_LEGACY_MAP).remove(Prefs.KEY_CALL_NUMBER_MIGRATION_STATE).remove(Prefs.KEY_CALL_NUMBER_MIGRATION_ATTEMPT).putBoolean(Prefs.KEY_FIRSTRUN_DONE, true).apply();
            NumberMigration389.ensureFiveDigit(this);
            Toast.makeText(this, "Profile imported — this phone now carries that profile's identity key.", 1).show();
            setResult(-1);
            finish();
        } catch (Exception e) {
            this.status.setText("The decrypted file wasn't a valid profile.");
        }
    }
}
