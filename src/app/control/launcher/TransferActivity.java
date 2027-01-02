/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.nfc.tech.NdefFormatable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;
import org.json.JSONObject;

public class TransferActivity extends ThemedActivity {
    private static final int REQ_SAVE_ENVELOPE = 7202;
    private static final int REQ_SAVE_PASSPHRASE = 7201;
    private byte[] keyBytes;
    private JSONObject keyEnvelope;
    private String keyPayloadText;
    private byte[] pendingFileBytes;
    private ImageView qrView;
    private Button saveEnvelopeBtn;
    private TextView status;
    private boolean tagWriteArmed;
    private Button writeTagBtn;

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
        linearLayoutColumn.addView(Ui.screenTitle(this, "Export profile"));
        linearLayoutColumn.addView(Ui.body(this, "Your profile is only ever exported encrypted, including contacts, account/identity keys, and your password vault + authenticator (vault stays master-password encrypted inside). Your identity key travels only inside the encrypted profile file; anyone holding it is you — there is no password and no sign-in, because the key IS the account. Guard exports like a key: whoever decrypts one becomes you on chat and walkie."));
        this.status = Ui.text(this, "", 14.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 10, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "Passphrase file"));
        linearLayoutColumn.addView(Ui.body(this, "One file, protected by a passphrase you choose. Import asks for the same passphrase."));
        final EditText editTextPasswordField = passwordField("Passphrase");
        final EditText editTextPasswordField2 = passwordField("Repeat passphrase");
        linearLayoutColumn.addView(editTextPasswordField, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(editTextPasswordField2, Ui.wrap(0, 8, 0, 0, this));
        Button button = Ui.button(this, "Save encrypted file", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TransferActivity.this.lambda$onCreate$3(editTextPasswordField, editTextPasswordField2, view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 10, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "QR / NFC transfer"));
        linearLayoutColumn.addView(Ui.body(this, "Creates a file protected by a random key. The new phone scans the QR (or reads an NFC tag) to get the key, then opens the file — the key checks the file's fingerprint before decrypting, so a swapped file fails."));
        Button button2 = Ui.button(this, "Create transfer QR", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TransferActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutColumn.addView(button2, Ui.wrap(0, 10, 0, 0, this));
        this.qrView = new ImageView(this);
        this.qrView.setBackgroundColor(-1);
        int iDp2 = Ui.dp(this, 260.0f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp2, iDp2);
        layoutParams.gravity = 1;
        layoutParams.setMargins(0, Ui.dp(this, 12.0f), 0, Ui.dp(this, 4.0f));
        this.qrView.setLayoutParams(layoutParams);
        this.qrView.setVisibility(8);
        linearLayoutColumn.addView(this.qrView);
        this.saveEnvelopeBtn = Ui.button(this, "Save the encrypted file", false);
        this.saveEnvelopeBtn.setVisibility(8);
        this.saveEnvelopeBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TransferActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutColumn.addView(this.saveEnvelopeBtn, Ui.wrap(0, 8, 0, 0, this));
        this.writeTagBtn = Ui.button(this, "Write the key to an NFC tag", false);
        this.writeTagBtn.setVisibility(8);
        this.writeTagBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TransferActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutColumn.addView(this.writeTagBtn, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(EditText editText, EditText editText2, View view) {
        final String string = editText.getText().toString();
        String string2 = editText2.getText().toString();
        if (string.length() < 6) {
            this.status.setText("Use at least 6 characters.");
        } else if (!string.equals(string2)) {
            this.status.setText("The passphrases don't match.");
        } else {
            this.status.setText("Encrypting…");
            new Thread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    TransferActivity.this.lambda$onCreate$2(string);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(String str) {
        try {
            this.pendingFileBytes = ProfileCrypto.encryptWithPassphrase(Profile.snapshot(this).toString(), str.toCharArray()).toString().getBytes(StandardCharsets.UTF_8);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    TransferActivity.this.lambda$onCreate$0();
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    TransferActivity.this.lambda$onCreate$1(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        createDocument(REQ_SAVE_PASSPHRASE);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(Exception exc) {
        this.status.setText("Failed: " + exc.getMessage());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        createQrTransfer();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        if (this.keyEnvelope != null) {
            this.pendingFileBytes = this.keyEnvelope.toString().getBytes(StandardCharsets.UTF_8);
            createDocument(REQ_SAVE_ENVELOPE);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        armTagWrite();
    }

    private EditText passwordField(String str) {
        EditText editText = new EditText(this);
        editText.setHint(str);
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.DIM);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setInputType(129);
        editText.setBackgroundColor(Ui.SURFACE);
        editText.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
        return editText;
    }

    private void createQrTransfer() {
        this.status.setText("Encrypting…");
        new Thread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                TransferActivity.this.lambda$createQrTransfer$9();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$createQrTransfer$9() {
        try {
            Object[] objArrEncryptWithRandomKey = ProfileCrypto.encryptWithRandomKey(Profile.snapshot(this).toString());
            boolean z = false;
            this.keyEnvelope = (JSONObject) objArrEncryptWithRandomKey[0];
            this.keyBytes = (byte[]) objArrEncryptWithRandomKey[1];
            this.keyPayloadText = ProfileCrypto.keyPayload(this.keyBytes, ProfileCrypto.ciphertextHash(this.keyEnvelope));
            String strQrFullPayload = ProfileCrypto.qrFullPayload(this.keyEnvelope, this.keyBytes);
            final String str = strQrFullPayload != null ? strQrFullPayload : this.keyPayloadText;
            if (strQrFullPayload != null) {
                z = true;
            }
            final boolean zFull = z; // M2: capture copy for inner class
            runOnUiThread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    TransferActivity.this.lambda$createQrTransfer$7(str, zFull);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda10
                @Override // java.lang.Runnable
                public final void run() {
                    TransferActivity.this.lambda$createQrTransfer$8(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$createQrTransfer$7(String str, boolean z) {
        String str2;
        this.qrView.setImageBitmap(QrRender.render(str, Ui.dp(this, 260.0f)));
        this.qrView.setVisibility(0);
        this.saveEnvelopeBtn.setVisibility(z ? 8 : 0);
        this.writeTagBtn.setVisibility(0);
        TextView textView = this.status;
        if (z) {
            str2 = "This profile is small — the QR carries everything. Scan it on the new phone and you're done.";
        } else {
            str2 = "Show this QR to the new phone, and send it the encrypted file too (save it below).";
        }
        textView.setText(str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$createQrTransfer$8(Exception exc) {
        this.status.setText("Failed: " + exc.getMessage());
    }

    private void createDocument(int i) {
        Intent intent = new Intent("android.intent.action.CREATE_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("application/json");
        intent.putExtra("android.intent.extra.TITLE", "control-profile.json");
        startActivityForResult(intent, i);
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if ((i == REQ_SAVE_PASSPHRASE || i == REQ_SAVE_ENVELOPE) && i2 == -1 && intent != null && intent.getData() != null && this.pendingFileBytes != null) {
            final Uri data = intent.getData();
            new Thread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    TransferActivity.this.lambda$onActivityResult$12(data);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$12(Uri uri) {
        try {
            OutputStream outputStreamOpenOutputStream = getContentResolver().openOutputStream(uri);
            try {
                outputStreamOpenOutputStream.write(this.pendingFileBytes);
                runOnUiThread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda11
                    @Override // java.lang.Runnable
                    public final void run() {
                        TransferActivity.this.lambda$onActivityResult$10();
                    }
                });
                if (outputStreamOpenOutputStream != null) {
                    outputStreamOpenOutputStream.close();
                }
            } catch (Throwable th) {
                if (outputStreamOpenOutputStream != null) {
                    try {
                        outputStreamOpenOutputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    TransferActivity.this.lambda$onActivityResult$11(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$10() {
        this.status.setText("Encrypted file saved.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$11(Exception exc) {
        this.status.setText("Save failed: " + exc.getMessage());
    }

    private void armTagWrite() {
        NfcAdapter defaultAdapter = NfcAdapter.getDefaultAdapter(this);
        if (defaultAdapter == null) {
            this.status.setText("This phone has no NFC.");
        } else {
            if (!defaultAdapter.isEnabled()) {
                this.status.setText("NFC is off — turn it on in system settings.");
                return;
            }
            this.tagWriteArmed = true;
            defaultAdapter.enableForegroundDispatch(this, PendingIntent.getActivity(this, 0, new Intent(this, getClass()).addFlags(PKIFailureInfo.duplicateCertReq), 167772160), new IntentFilter[]{new IntentFilter("android.nfc.action.TAG_DISCOVERED")}, new String[][]{new String[]{Ndef.class.getName()}, new String[]{NdefFormatable.class.getName()}});
            this.status.setText("Now hold an NFC tag against the back of the phone…");
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        final Tag tag;
        super.onNewIntent(intent);
        if (!this.tagWriteArmed || this.keyPayloadText == null || (tag = (Tag) intent.getParcelableExtra("android.nfc.extra.TAG")) == null) {
            return;
        }
        new Thread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                TransferActivity.this.lambda$onNewIntent$14(tag);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onNewIntent$14(Tag tag) {
        String str;
        try {
            NdefMessage ndefMessage = new NdefMessage(new NdefRecord[]{NdefRecord.createTextRecord("en", this.keyPayloadText)});
            Ndef ndef = Ndef.get(tag);
            if (ndef != null) {
                ndef.connect();
                if (!ndef.isWritable()) {
                    throw new Exception("tag is read-only");
                }
                if (ndef.getMaxSize() < ndefMessage.getByteArrayLength()) {
                    throw new Exception("tag too small for the key");
                }
                ndef.writeNdefMessage(ndefMessage);
                ndef.close();
                str = "Key written. On the new phone: Import → pick the file → read this tag.";
            } else {
                NdefFormatable ndefFormatable = NdefFormatable.get(tag);
                if (ndefFormatable == null) {
                    throw new Exception("tag is not NDEF-capable");
                }
                ndefFormatable.connect();
                ndefFormatable.format(ndefMessage);
                ndefFormatable.close();
                str = "Tag formatted and key written.";
            }
        } catch (Exception e) {
            str = "Tag write failed: " + e.getMessage();
        }
        final String strResult = str; // M2: capture copy (blank final was assigned in try and catch)
        runOnUiThread(new Runnable() { // from class: app.control.launcher.TransferActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                TransferActivity.this.lambda$onNewIntent$13(strResult);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onNewIntent$13(String str) {
        this.status.setText(str);
        this.tagWriteArmed = false;
        NfcAdapter defaultAdapter = NfcAdapter.getDefaultAdapter(this);
        if (defaultAdapter != null) {
            defaultAdapter.disableForegroundDispatch(this);
        }
    }
}
