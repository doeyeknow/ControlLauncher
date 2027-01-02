/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.util.ArrayList;
import org.apache.commons.lang3.StringUtils;

public class SettingsProfileActivity extends ThemedActivity {
    private static final int REQ_PHOTO = 7510;
    private TextView avatarInitials;
    private ImageView avatarView;
    private EditText cardNotesField;
    private String pendingAvatarB64;
    private TextView sharePreview;
    private EditText websitesField;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        String str;
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "Profile & backup"));
        linearLayoutColumn.addView(Ui.body(this, "Favorites, mutes, filter, browser, contacts, chat channels — everything lives in one profile file that belongs to you. Export it (always encrypted) and import it on a new phone to bring your whole setup with you."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Identity key"));
        TextView textViewText = Ui.text(this, "You are your profile key · " + Profile.relayShortFingerprint(this), 14.0f, Ui.ACCENT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(textViewText, Ui.wrap(0, 4, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Chat and walkie have no accounts: this Ed25519 key IS the identity. Your identity key travels only inside the encrypted profile file; anyone holding it is you. There is no recovery — lose the key (and every export) and the identity is gone; a fresh profile is a new identity that members must re-add."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Calling number"));
        str = "Your number: " + NumberMigration389.displayLine(this);
        final TextView textViewText2 = Ui.text(this, str, 16.0f, Ui.ACCENT);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(textViewText2, Ui.wrap(0, 4, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Your 5-digit calling number is the default: it is claimed automatically, receives voice and video calls from other Control phones, and rides on your contact card; anyone with your card can call you. An older 7-digit number migrates automatically and keeps working as an alias. " + NumberMigration389.statusLine(this)));
        Button button = Ui.button(this, "Claim / migrate to my 5-digit number", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$0(textViewText2, view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 6, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Your name (chat + walkie-talkie):"), Ui.wrap(0, 12, 0, 0, this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        final EditText editText = new EditText(this);
        editText.setText(Profile.displayName(this).equals("Someone") ? "" : Profile.displayName(this));
        editText.setHint("e.g. Alex");
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.DIM);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackgroundColor(Ui.SURFACE);
        editText.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f), Ui.dp(this, 8.0f));
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = Ui.button(this, "Save", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$1(editText, view);
            }
        });
        linearLayout.addView(button2);
        linearLayoutColumn.addView(linearLayout, Ui.wrap(0, 6, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Contact card details"));
        linearLayoutColumn.addView(Ui.body(this, "Your photo, websites, and notes ride on your contact card. NFC taps and chat card shares carry them; a sound share carries your card and picked channels, then syncs these details by sealed message."));
        CardDetails cardDetails = Profile.cardDetails(this);
        this.pendingAvatarB64 = cardDetails.avatarB64;
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
        this.avatarView = new ImageView(this);
        this.avatarView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frameLayout.addView(this.avatarView, new FrameLayout.LayoutParams(-1, -1));
        this.avatarInitials = Ui.text(this, "?", 22.0f, Ui.ACCENT);
        this.avatarInitials.setGravity(17);
        frameLayout.addView(this.avatarInitials, new FrameLayout.LayoutParams(-1, -1));
        linearLayout2.addView(frameLayout, new LinearLayout.LayoutParams(Ui.dp(this, 72.0f), Ui.dp(this, 72.0f)));
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        Button button3 = Ui.button(this, "Choose photo", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn2.addView(button3);
        Button button4 = Ui.button(this, "Remove photo", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutColumn2.addView(button4, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 12.0f), 0, 0, 0);
        linearLayout2.addView(linearLayoutColumn2, layoutParams);
        linearLayoutColumn.addView(linearLayout2, Ui.wrap(0, 8, 0, 0, this));
        refreshAvatarPreview();
        linearLayoutColumn.addView(Ui.body(this, "Websites (one per line, up to 5):"), Ui.wrap(0, 12, 0, 0, this));
        this.websitesField = new EditText(this);
        this.websitesField.setText(String.join(StringUtils.LF, cardDetails.websites));
        this.websitesField.setHint("https://example.com");
        this.websitesField.setTextColor(Ui.TEXT);
        this.websitesField.setHintTextColor(Ui.DIM);
        this.websitesField.setTextSize(16.0f);
        this.websitesField.setMinLines(2);
        this.websitesField.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
        this.websitesField.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
        linearLayoutColumn.addView(this.websitesField, Ui.wrap(0, 6, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Card notes (shown on your contact card):"), Ui.wrap(0, 12, 0, 0, this));
        this.cardNotesField = new EditText(this);
        this.cardNotesField.setText(cardDetails.notes);
        this.cardNotesField.setHint("Shown on your contact card");
        this.cardNotesField.setTextColor(Ui.TEXT);
        this.cardNotesField.setHintTextColor(Ui.DIM);
        this.cardNotesField.setTextSize(16.0f);
        this.cardNotesField.setMinLines(2);
        this.cardNotesField.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
        this.cardNotesField.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
        linearLayoutColumn.addView(this.cardNotesField, Ui.wrap(0, 6, 0, 0, this));
        Button button5 = Ui.button(this, "Save card details", true);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutColumn.addView(button5, Ui.wrap(0, 8, 0, 0, this));
        this.sharePreview = Ui.body(this, "");
        linearLayoutColumn.addView(this.sharePreview, Ui.wrap(0, 8, 0, 0, this));
        refreshSharePreview();
        Button button6 = Ui.button(this, "Contacts", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutColumn.addView(button6, Ui.wrap(0, 8, 0, 0, this));
        Button button7 = Ui.button(this, "Export profile (encrypted)", true);
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutColumn.addView(button7, Ui.wrap(0, 8, 0, 0, this));
        Button button8 = Ui.button(this, "Import profile", false);
        button8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SettingsProfileActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsProfileActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutColumn.addView(button8, Ui.wrap(0, 8, 0, 0, this));
        // 3.394 (Tim): password manager +
        // authenticator live on this account
        // profile page. Marker:
        // password-vault-3.394
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Passwords & Authenticator"), Ui.wrap(0, 16, 0, 0, this));
        linearLayoutColumn.addView(new VaultPanel394(this));
        handleSharedGoogleCsv(getIntent());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(final TextView textView, View view) {
        CallManager.claimNumber(this, new CallManager.Cb<String>() { // from class: app.control.launcher.SettingsProfileActivity.1
            @Override // app.control.launcher.CallManager.Cb
            public void ok(String str) {
                String str2;
                TextView textView2 = textView;
                str2 = "Your number: " + NumberMigration389.displayLine(SettingsProfileActivity.this);
                textView2.setText(str2);
            }

            @Override // app.control.launcher.CallManager.Cb
            public void err(String str) {
                Toast.makeText(SettingsProfileActivity.this, str, 1).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(EditText editText, View view) {
        Profile.setDisplayName(this, editText.getText().toString().trim());
        Toast.makeText(this, "Name saved", 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        pickPhoto();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        this.pendingAvatarB64 = "";
        refreshAvatarPreview();
        refreshSharePreview();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        saveCardDetails();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        startActivity(new Intent(this, (Class<?>) ContactsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        startActivity(new Intent(this, (Class<?>) TransferActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        startActivity(new Intent(this, (Class<?>) ImportActivity.class));
    }

    private void refreshAvatarPreview() {
        Bitmap bitmapDecode = AvatarImages.decode(this.pendingAvatarB64);
        this.avatarView.setImageBitmap(bitmapDecode);
        this.avatarView.setVisibility(bitmapDecode == null ? 8 : 0);
        this.avatarInitials.setText(AvatarImages.initials(Profile.displayName(this)));
        this.avatarInitials.setVisibility(bitmapDecode == null ? 0 : 8);
    }

    private CardDetails formDetails() {
        ArrayList arrayList = new ArrayList();
        for (String str : this.websitesField.getText().toString().split("\\n")) {
            arrayList.add(str);
        }
        return new CardDetails(this.pendingAvatarB64, arrayList, this.cardNotesField.getText().toString()).sanitized();
    }

    private void refreshSharePreview() {
        this.sharePreview.setText("Your card shares: name, keys, " + formDetails().summary() + ".");
    }

    private void saveCardDetails() {
        ArrayList arrayList = new ArrayList();
        for (String str : this.websitesField.getText().toString().split("\\n")) {
            if (!str.trim().isEmpty()) {
                arrayList.add(str.trim());
            }
        }
        CardDetails cardDetailsFormDetails = formDetails();
        if (cardDetailsFormDetails.websites.size() != arrayList.size()) {
            Toast.makeText(this, "Websites must start with http:// or https:// (up to 5).", 1).show();
            return;
        }
        if (this.cardNotesField.getText().toString().trim().length() > 500) {
            Toast.makeText(this, "Card notes are capped at 500 characters.", 1).show();
            return;
        }
        Profile.setCardDetails(this, cardDetailsFormDetails);
        this.pendingAvatarB64 = cardDetailsFormDetails.avatarB64;
        this.websitesField.setText(String.join(StringUtils.LF, cardDetailsFormDetails.websites));
        this.cardNotesField.setText(cardDetailsFormDetails.notes);
        refreshAvatarPreview();
        refreshSharePreview();
        Toast.makeText(this, "Card details saved", 0).show();
    }

    private void handleSharedGoogleCsv(Intent intent) {
        try {
            if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
            if (!Vault394.unlocked()) {
                Toast.makeText(this, "Unlock the vault below, then share the Google CSV again", 1).show();
                return;
            }
            String text = intent.getStringExtra(Intent.EXTRA_TEXT);
            Uri stream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (stream != null) {
                Intent fake = new Intent();
                fake.setData(stream);
                VaultPanel394.handleGoogleResult(this, VaultPanel394.REQ_GOOGLE_CSV, -1, fake);
            } else if (text != null && Vault394.isGoogleCsv(text)) {
                Toast.makeText(this, Vault394.importGoogleCsv(this, text), 1).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Google import failed: " + t.getMessage(), 1).show();
        }
    }

    private void pickPhoto() {
        try {
            Intent intent = new Intent("android.provider.action.PICK_IMAGES");
            intent.setType("image/*");
            startActivityForResult(intent, REQ_PHOTO);
        } catch (Exception e) {
            try {
                Intent intent2 = new Intent("android.intent.action.GET_CONTENT");
                intent2.setType("image/*");
                startActivityForResult(intent2, REQ_PHOTO);
            } catch (Exception e2) {
                Toast.makeText(this, "No photo picker available on this phone.", 1).show();
            }
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (VaultPanel394.handleGoogleResult(this, i, i2, intent)) {
            return;
        }
        if (i != REQ_PHOTO) {
            return;
        }
        Uri data = intent == null ? null : intent.getData();
        if (i2 != -1 || data == null) {
            return;
        }
        try {
            InputStream inputStreamOpenInputStream = getContentResolver().openInputStream(data);
            try {
                String strCompressToB64 = AvatarImages.compressToB64(BitmapFactory.decodeStream(inputStreamOpenInputStream));
                if (strCompressToB64.isEmpty()) {
                    Toast.makeText(this, "That photo couldn't be used as a card photo.", 1).show();
                    if (inputStreamOpenInputStream != null) {
                        inputStreamOpenInputStream.close();
                        return;
                    }
                    return;
                }
                this.pendingAvatarB64 = strCompressToB64;
                refreshAvatarPreview();
                refreshSharePreview();
                Toast.makeText(this, "Photo ready — Save card details to keep it.", 1).show();
                if (inputStreamOpenInputStream != null) {
                    inputStreamOpenInputStream.close();
                }
            } catch (Throwable th) {
                if (inputStreamOpenInputStream != null) {
                    try {
                        inputStreamOpenInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Toast.makeText(this, "That photo couldn't be read.", 1).show();
        }
    }
}
