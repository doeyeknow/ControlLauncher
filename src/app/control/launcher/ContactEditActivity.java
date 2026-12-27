/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public class ContactEditActivity extends ThemedActivity {
    private EditText city;
    private Switch controller;
    private LinearLayout deepSection;
    private EditText email;
    private JSONObject existing;
    private EditText handle;
    private int index;
    private EditText meshKey;
    private EditText name;
    private EditText notes;
    private EditText phone;
    private EditText relayKey;
    private EditText website;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        String str;
        CardDetails cardDetailsFromJson;
        super.onCreate(bundle);
        this.index = getIntent().getIntExtra("index", -1);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.screenTitle(this, this.index < 0 ? "Add contact" : "Contact"));
        this.existing = null;
        if (this.index >= 0) {
            JSONArray jSONArrayContacts = Profile.contacts(this);
            if (this.index < jSONArrayContacts.length()) {
                this.existing = jSONArrayContacts.optJSONObject(this.index);
            }
        }
        if (this.existing != null && (cardDetailsFromJson = CardDetails.fromJson(this.existing)) != null && !cardDetailsFromJson.isEmpty()) {
            FrameLayout frameLayout = new FrameLayout(this);
            frameLayout.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
            Bitmap bitmapDecode = AvatarImages.decode(cardDetailsFromJson.avatarB64);
            ImageView imageView = new ImageView(this);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setImageBitmap(bitmapDecode);
            imageView.setVisibility(bitmapDecode == null ? 8 : 0);
            frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
            TextView textViewText = Ui.text(this, AvatarImages.initials(this.existing.optString(FinderChrome.SORT_NAME, "")), 22.0f, Ui.ACCENT);
            textViewText.setGravity(17);
            textViewText.setVisibility(bitmapDecode == null ? 0 : 8);
            frameLayout.addView(textViewText, new FrameLayout.LayoutParams(-1, -1));
            linearLayoutColumn.addView(frameLayout, new LinearLayout.LayoutParams(Ui.dp(this, 72.0f), Ui.dp(this, 72.0f)));
            for (final String str2 : cardDetailsFromJson.websites) {
                TextView textViewText2 = Ui.text(this, str2, 15.0f, Ui.ACCENT);
                textViewText2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda14
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        ContactEditActivity.this.lambda$onCreate$0(str2, view);
                    }
                });
                linearLayoutColumn.addView(textViewText2, Ui.wrap(0, 6, 0, 0, this));
            }
            if (!cardDetailsFromJson.notes.isEmpty()) {
                linearLayoutColumn.addView(Ui.body(this, cardDetailsFromJson.notes), Ui.wrap(0, 6, 0, 0, this));
            }
        }
        this.name = field(linearLayoutColumn, "Name", this.existing, FinderChrome.SORT_NAME);
        this.relayKey = field(linearLayoutColumn, "Relay public key (from their contact card)", this.existing, "relayKey");
        if (this.existing == null || this.existing.optString("relayKey", "").isEmpty()) {
            linearLayoutColumn.addView(Ui.text(this, "No relay key yet — re-exchange a contact card to chat. The key fills itself in when you listen for their card (Contacts → Listen for a card); typing it by hand works too.", 13.0f, Ui.SIGNAL), Ui.wrap(0, 2, 0, 0, this));
        } else {
            if (this.existing.optString("dmKey", "").isEmpty()) {
                str = "Relay key on file. No DM key yet — the exchange card below creates one for this contact.";
            } else {
                str = "Relay key + DM key on file — direct messages are ready.";
            }
            linearLayoutColumn.addView(Ui.text(this, str, 13.0f, Ui.DIM), Ui.wrap(0, 2, 0, 0, this));
        }
        this.phone = field(linearLayoutColumn, "Phone", this.existing, "phone");
        if (this.existing == null) {
            String stringExtra = getIntent().getStringExtra("prefillName");
            if (stringExtra != null && !stringExtra.isEmpty()) {
                this.name.setText(stringExtra);
            }
            String stringExtra2 = getIntent().getStringExtra("prefillPhone");
            if (stringExtra2 != null && !stringExtra2.isEmpty()) {
                this.phone.setText(stringExtra2);
            }
        }
        this.email = field(linearLayoutColumn, "Email", this.existing, "email");
        this.city = field(linearLayoutColumn, "City (helps Deep search match)", this.existing, "city");
        this.handle = field(linearLayoutColumn, "Known handle (helps Deep search match)", this.existing, "handle");
        this.website = field(linearLayoutColumn, "Known website (helps Deep search match)", this.existing, "website");
        this.meshKey = field(linearLayoutColumn, "Walkie-talkie channel key (optional)", this.existing, "meshKey");
        this.notes = field(linearLayoutColumn, "Notes", this.existing, "notes");
        this.controller = new Switch(this);
        this.controller.setText("Controller — may send authenticated SMS commands to Control");
        this.controller.setTextColor(Ui.TEXT);
        this.controller.setTextSize(15.0f);
        this.controller.setChecked(this.existing != null && this.existing.optBoolean("controller", false));
        this.controller.setPadding(0, Ui.dp(this, 14.0f), 0, Ui.dp(this, 4.0f));
        linearLayoutColumn.addView(this.controller);
        linearLayoutColumn.addView(Ui.body(this, "A controller still needs the command secret. SMS is authenticated, not encrypted — carriers can read texts."));
        Button button = Ui.button(this, "Save contact", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactEditActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 18, 0, 0, this));
        if (this.existing != null && !this.existing.optString("relayKey", "").isEmpty()) {
            final String strOptString = this.existing.optString("relayKey");
            final String strOptString2 = this.existing.optString("dmKey", "");
            final String strOptString3 = this.existing.optString(FinderChrome.SORT_NAME, "Chat");
            Button button2 = Ui.button(this, "Message", true);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda16
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$onCreate$2(strOptString, strOptString2, strOptString3, view);
                }
            });
            linearLayoutColumn.addView(button2, Ui.wrap(0, 8, 0, 0, this));
            String strOptString4 = this.existing.optString("callNumber", "");
            if (!strOptString4.isEmpty()) {
                linearLayoutColumn.addView(Ui.text(this, "Calling number: " + strOptString4, 14.0f, Ui.DIM), Ui.wrap(0, 8, 0, 0, this));
            }
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(0);
            Button button3 = Ui.button(this, "Voice call", true);
            button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda17
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$onCreate$3(strOptString, strOptString3, view);
                }
            });
            linearLayout.addView(button3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button button4 = Ui.button(this, "Video call", false);
            button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda18
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$onCreate$4(strOptString, strOptString3, view);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.setMargins(Ui.dp(this, 8.0f), 0, 0, 0);
            linearLayout.addView(button4, layoutParams);
            linearLayoutColumn.addView(linearLayout, Ui.wrap(0, 8, 0, 0, this));
        }
        if (this.existing != null) {
            final String strOptString5 = this.existing.optString(FinderChrome.SORT_NAME, "them");
            Button button5 = Ui.button(this, "Exchange card for " + strOptString5, false);
            button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda19
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$onCreate$5(strOptString5, view);
                }
            });
            linearLayoutColumn.addView(button5, Ui.wrap(0, 8, 0, 0, this));
            Button button6 = Ui.button(this, "Walkie voice profile", false);
            button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda20
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$onCreate$6(view);
                }
            });
            linearLayoutColumn.addView(button6, Ui.wrap(0, 8, 0, 0, this));
        }
        this.deepSection = Ui.column(this);
        linearLayoutColumn.addView(this.deepSection, Ui.wrap(0, 16, 0, 0, this));
        renderDeepSearch();
        if (this.index >= 0) {
            Button button7 = Ui.button(this, "Delete contact", false);
            button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda21
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$onCreate$7(view);
                }
            });
            linearLayoutColumn.addView(button7, Ui.wrap(0, 8, 0, 0, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(String str, View view) {
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
        } catch (Exception e) {
            Toast.makeText(this, "No browser could open that link.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        if (this.name.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "A contact needs a name.", 0).show();
        } else {
            save();
            finish();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(String str, String str2, String str3, View view) {
        startDm(str, str2, str3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(String str, String str2, View view) {
        CallManager.startCall(this, str, str2, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(String str, String str2, View view) {
        CallManager.startCall(this, str, str2, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(String str, View view) {
        showExchangeCard(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        save();
        Intent intent = new Intent(this, (Class<?>) VoiceProfileActivity.class);
        intent.putExtra("index", this.index);
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        JSONArray jSONArrayContacts = Profile.contacts(this);
        JSONArray jSONArray = new JSONArray();
        for (int i = 0; i < jSONArrayContacts.length(); i++) {
            if (i != this.index) {
                jSONArray.put(jSONArrayContacts.opt(i));
            }
        }
        Profile.saveContacts(this, jSONArray);
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderDeepSearch() {
        int i;
        int i2;
        if (this.deepSection == null) {
            return;
        }
        this.deepSection.removeAllViews();
        this.deepSection.addView(Ui.section(this, "Deep search — public profiles"));
        if (!DeepSearch.paired(this)) {
            this.deepSection.addView(Ui.body(this, "Pair this phone in Settings → Deep search to search public profiles, websites and media for this contact."));
            Button button = Ui.button(this, "Deep search setup", false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$renderDeepSearch$8(view);
                }
            });
            this.deepSection.addView(button, Ui.wrap(0, 8, 0, 0, this));
            return;
        }
        final Button button2 = Ui.button(this, (this.existing == null || this.existing.optJSONObject("deepSearch") == null) ? "Deep search" : "Run Deep search again", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactEditActivity.this.lambda$renderDeepSearch$11(button2, view);
            }
        });
        this.deepSection.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        JSONObject jSONObjectOptJSONObject = this.existing == null ? null : this.existing.optJSONObject("deepSearch");
        if (jSONObjectOptJSONObject == null) {
            this.deepSection.addView(Ui.body(this, "No search yet. Adding a contact searches automatically; confirmed links build a private link-tree page."), Ui.wrap(0, 6, 0, 0, this));
            return;
        }
        String strOptString = jSONObjectOptJSONObject.optString("sources", "");
        if (!strOptString.isEmpty()) {
            this.deepSection.addView(Ui.text(this, "Sources: " + strOptString, 13.0f, Ui.DIM), Ui.wrap(0, 6, 0, 0, this));
        }
        String strOptString2 = jSONObjectOptJSONObject.optString("contextUsed", "");
        if (!strOptString2.isEmpty()) {
            this.deepSection.addView(Ui.text(this, "Contact info used as search context: " + strOptString2, 13.0f, Ui.DIM), Ui.wrap(0, 4, 0, 0, this));
        }
        JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject.optJSONArray("results");
        if (jSONArrayOptJSONArray == null) {
            i = 0;
            i2 = 0;
        } else {
            i = 0;
            i2 = 0;
            for (int i3 = 0; i3 < jSONArrayOptJSONArray.length(); i3++) {
                JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i3);
                if (jSONObjectOptJSONObject2 != null) {
                    String strOptString3 = jSONObjectOptJSONObject2.optString("status", SentReplies.PENDING);
                    if (!"rejected".equals(strOptString3)) {
                        if ("confirmed".equals(strOptString3)) {
                            i2++;
                        } else {
                            i++;
                        }
                        this.deepSection.addView(resultRow(jSONObjectOptJSONObject2, strOptString3), Ui.wrap(0, 10, 0, 0, this));
                    }
                }
            }
        }
        if (i == 0 && i2 == 0) {
            this.deepSection.addView(Ui.body(this, "No public results found. Adding a city, handle, or known website above improves matching."), Ui.wrap(0, 6, 0, 0, this));
        }
        final String strOptString4 = jSONObjectOptJSONObject.optString("linkTree", "");
        if (!strOptString4.isEmpty()) {
            Button button3 = Ui.button(this, "Open link tree (" + i2 + " confirmed)", false);
            button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda6
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$renderDeepSearch$12(strOptString4, view);
                }
            });
            this.deepSection.addView(button3, Ui.wrap(0, 12, 0, 0, this));
            Button button4 = Ui.button(this, "Share link tree", false);
            button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda7
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$renderDeepSearch$13(strOptString4, view);
                }
            });
            this.deepSection.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        }
        Button button5 = Ui.button(this, "Delete this search", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactEditActivity.this.lambda$renderDeepSearch$16(view);
            }
        });
        this.deepSection.addView(button5, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$8(View view) {
        startActivity(new Intent(this, (Class<?>) DeepSearchSetupActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$11(Button button, View view) {
        if (this.name.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "A contact needs a name first.", 0).show();
            return;
        }
        save();
        button.setEnabled(false);
        button.setText("Searching public sources…");
        DeepSearch.searchContact(this, this.existing, new DeepSearch.Callback() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda3
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str, JSONObject jSONObject) {
                ContactEditActivity.this.lambda$renderDeepSearch$10(z, str, jSONObject);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$10(boolean z, final String str, JSONObject jSONObject) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ContactEditActivity.this.lambda$renderDeepSearch$9(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$9(String str) {
        Toast.makeText(this, str, 1).show();
        renderDeepSearch();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$12(String str, View view) {
        openUrl(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$13(String str, View view) {
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType("text/plain");
        intent.putExtra("android.intent.extra.TEXT", str);
        startActivity(Intent.createChooser(intent, "Share link tree"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$16(View view) {
        DeepSearch.deleteSearch(this, this.existing, new DeepSearch.Callback() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda2
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str, JSONObject jSONObject) {
                ContactEditActivity.this.lambda$renderDeepSearch$15(z, str, jSONObject);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$15(boolean z, final String str, JSONObject jSONObject) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                ContactEditActivity.this.lambda$renderDeepSearch$14(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDeepSearch$14(String str) {
        Toast.makeText(this, str, 1).show();
        renderDeepSearch();
    }

    private LinearLayout resultRow(JSONObject jSONObject, String str) {
        LinearLayout linearLayoutCard = Ui.card(this);
        int iDp = Ui.dp(this, 12.0f);
        linearLayoutCard.setPadding(iDp, iDp, iDp, iDp);
        final String strOptString = jSONObject.optString("url", "");
        TextView textViewText = Ui.text(this, ("confirmed".equals(str) ? "✓ " : "") + jSONObject.optString("title", strOptString), 15.0f, Ui.ACCENT);
        textViewText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactEditActivity.this.lambda$resultRow$17(strOptString, view);
            }
        });
        linearLayoutCard.addView(textViewText);
        linearLayoutCard.addView(Ui.text(this, jSONObject.optString(AnnotatedPrivateKey.LABEL, "") + " · " + jSONObject.optString("kind", "") + " · match " + jSONObject.optInt("score") + " · via " + jSONObject.optString("source", ""), 13.0f, Ui.DIM), Ui.wrap(0, 2, 0, 0, this));
        String strOptString2 = jSONObject.optString("snippet", "");
        if (!strOptString2.isEmpty()) {
            linearLayoutCard.addView(Ui.body(this, strOptString2), Ui.wrap(0, 4, 0, 0, this));
        }
        if (!"confirmed".equals(str)) {
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(0);
            Button buttonSmallButton = Ui.smallButton(this, "This is them");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda11
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$resultRow$19(strOptString, view);
                }
            });
            linearLayout.addView(buttonSmallButton);
            Button buttonSmallButton2 = Ui.smallButton(this, "Not them");
            buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda12
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ContactEditActivity.this.lambda$resultRow$21(strOptString, view);
                }
            });
            linearLayout.addView(buttonSmallButton2);
            linearLayoutCard.addView(linearLayout, Ui.wrap(0, 4, 0, 0, this));
        }
        return linearLayoutCard;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultRow$17(String str, View view) {
        openUrl(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultRow$19(String str, View view) {
        DeepSearch.mark(this, this.existing, str, "confirmed", new DeepSearch.Callback() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda13
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str2, JSONObject jSONObject) {
                ContactEditActivity.this.lambda$resultRow$18(z, str2, jSONObject);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultRow$18(boolean z, String str, JSONObject jSONObject) {
        runOnUiThread(new ContactEditActivity$$ExternalSyntheticLambda9(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultRow$21(String str, View view) {
        DeepSearch.mark(this, this.existing, str, "rejected", new DeepSearch.Callback() { // from class: app.control.launcher.ContactEditActivity$$ExternalSyntheticLambda1
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str2, JSONObject jSONObject) {
                ContactEditActivity.this.lambda$resultRow$20(z, str2, jSONObject);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultRow$20(boolean z, String str, JSONObject jSONObject) {
        runOnUiThread(new ContactEditActivity$$ExternalSyntheticLambda9(this));
    }

    private void openUrl(String str) {
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
        } catch (Exception e) {
            Toast.makeText(this, "No browser could open that link.", 1).show();
        }
    }

    private EditText field(LinearLayout linearLayout, String str, JSONObject jSONObject, String str2) {
        EditText editText = new EditText(this);
        editText.setHint(str);
        if (jSONObject != null) {
            editText.setText(jSONObject.optString(str2, ""));
        }
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.DIM);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
        editText.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
        linearLayout.addView(editText, Ui.wrap(0, 10, 0, 0, this));
        return editText;
    }

    private void save() {
        try {
            JSONObject jSONObject = this.existing != null ? new JSONObject(this.existing.toString()) : new JSONObject();
            jSONObject.put(FinderChrome.SORT_NAME, this.name.getText().toString().trim());
            jSONObject.put("relayKey", this.relayKey.getText().toString().trim());
            jSONObject.put("phone", this.phone.getText().toString().trim());
            jSONObject.put("email", this.email.getText().toString().trim());
            jSONObject.put("city", this.city.getText().toString().trim());
            jSONObject.put("handle", this.handle.getText().toString().trim());
            jSONObject.put("website", this.website.getText().toString().trim());
            jSONObject.put("meshKey", this.meshKey.getText().toString().trim());
            jSONObject.put("notes", this.notes.getText().toString().trim());
            jSONObject.put("controller", this.controller.isChecked());
            JSONArray jSONArrayContacts = Profile.contacts(this);
            JSONArray jSONArray = new JSONArray();
            int i = 0;
            while (i < jSONArrayContacts.length()) {
                jSONArray.put(i == this.index ? jSONObject : jSONArrayContacts.get(i));
                i++;
            }
            boolean z = this.index < 0;
            if (z) {
                jSONArray.put(jSONObject);
            }
            Profile.saveContacts(this, jSONArray);
            this.existing = jSONObject;
            DeepSearch.onContactSaved(this, jSONObject);
            if (z) {
                if (jSONArray.length() > 0) {
                    this.index = jSONArray.length() - 1;
                }
                DeepSearch.onContactAdded(this, jSONObject);
            }
        } catch (Exception e) {
        }
    }

    private void showExchangeCard(String str) {
        save();
        try {
            JSONArray jSONArrayContacts = Profile.contacts(this);
            if (this.index >= 0 && this.index < jSONArrayContacts.length()) {
                JSONObject jSONObject = jSONArrayContacts.getJSONObject(this.index);
                String strOptString = jSONObject.optString("dmKey", "");
                if (strOptString.isEmpty()) {
                    strOptString = Profile.newChannelKey();
                    jSONObject.put("dmKey", strOptString);
                    Profile.saveContacts(this, jSONArrayContacts);
                }
                startActivity(AudioKeyPlayActivity.exchangeCardIntent(this, str, strOptString));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't build the card.", 1).show();
        }
    }

    private void startDm(String str, String str2, String str3) {
        if (str2 == null || str2.isEmpty()) {
            Toast.makeText(this, "No DM key for this contact yet — play them the exchange card below and have them listen, or listen for theirs. If they already heard YOUR card, the conversation is waiting in Chat.", 1).show();
            return;
        }
        String strDmChannelId = RelayIds.dmChannelId(str2);
        if (strDmChannelId == null) {
            Toast.makeText(this, "That DM key isn't usable — re-exchange a contact card.", 1).show();
            return;
        }
        Intent intent = new Intent(this, (Class<?>) RoomActivity.class);
        intent.putExtra("channelId", strDmChannelId);
        intent.putExtra("channelKey", str2);
        intent.putExtra(FinderChrome.SORT_NAME, str3);
        intent.putExtra("peerPub", str);
        startActivity(intent);
    }
}
