/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import org.json.JSONObject;

public class ContactsActivity extends ThemedActivity {
    private static final int REQ_LISTEN = 7500;
    private ContactAdapter adapter;
    private List<JSONObject> contacts;
    private TextView nfcStatus;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        String str;
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 16.0f));
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Contacts"));
        linearLayoutColumn.addView(Ui.body(this, "Your people, stored in your profile — they travel with it to your next phone. Exchange contact cards to swap relay keys: the card carries your public key and a DM key, so chat works with no accounts anywhere. To exchange by tap, touch the backs of two Control phones together — the cards exchange automatically."));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        Button button = Ui.button(this, "My contact card", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactsActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = Ui.button(this, "Listen for a card", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactsActivity.this.lambda$onCreate$1(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 8.0f), 0, 0, 0);
        linearLayout.addView(button2, layoutParams);
        linearLayoutColumn.addView(linearLayout, Ui.wrap(0, 10, 0, 0, this));
        Button button3 = Ui.button(this, "Deep search all contacts", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactsActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        this.nfcStatus = Ui.text(this, "", 13.0f, Ui.DIM);
        linearLayoutColumn.addView(this.nfcStatus, Ui.wrap(0, 8, 0, 0, this));
        str = "Your calling number: " + NumberMigration389.displayLine(this);
        final TextView textViewText = Ui.text(this, str, 14.0f, Ui.ACCENT);
        linearLayoutColumn.addView(textViewText, Ui.wrap(0, 8, 0, 0, this));
        // 3.389: opening Contacts claims/migrates to the
        // 5-digit default; already-5-digit accounts are
        // not re-claimed on every open.
        if (!NumberMigration389.isFiveDigit(CallManager.myNumber(this))) {
            CallManager.claimNumber(this, new CallManager.Cb<String>() { // from class: app.control.launcher.ContactsActivity.1
                @Override // app.control.launcher.CallManager.Cb
                public void ok(String str2) {
                    textViewText.setText("Your calling number: " + NumberMigration389.displayLine(ContactsActivity.this));
                }

                @Override // app.control.launcher.CallManager.Cb
                public void err(String str2) {
                }
            });
        }
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        final EditText editText = new EditText(this);
        editText.setHint("Dial a 5-digit Control number");
        editText.setInputType(2);
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.DIM);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
        editText.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
        linearLayout2.addView(editText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button4 = Ui.button(this, "Call", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactsActivity.this.lambda$onCreate$3(editText, view);
            }
        });
        linearLayout2.addView(button4);
        Button button5 = Ui.button(this, "Video", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactsActivity.this.lambda$onCreate$4(editText, view);
            }
        });
        linearLayout2.addView(button5);
        linearLayoutColumn.addView(linearLayout2, Ui.wrap(0, 8, 0, 0, this));
        ListView listView = new ListView(this);
        listView.setDivider(null);
        this.adapter = new ContactAdapter();
        listView.setAdapter((ListAdapter) this.adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda5
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                ContactsActivity.this.lambda$onCreate$5(adapterView, view, i, j);
            }
        });
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda6
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return ContactsActivity.this.lambda$onCreate$6(adapterView, view, i, j);
            }
        });
        linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        Button button6 = Ui.button(this, "Add contact", true);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ContactsActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ContactsActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutColumn.addView(button6, Ui.wrap(0, 10, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        startActivity(AudioKeyPlayActivity.myCardIntent(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        startActivityForResult(AudioKeyListenActivity.contactIntent(this), REQ_LISTEN);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        startActivity(new Intent(this, (Class<?>) DeepSearchSetupActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.matches("[1-9][0-9]{4}([0-9]{2})?")) {
            CallManager.dialNumber(this, strTrim, false);
        } else {
            Toast.makeText(this, "Enter a 5-digit Control number (old 7-digit aliases still work).", 0).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.matches("[1-9][0-9]{4}([0-9]{2})?")) {
            CallManager.dialNumber(this, strTrim, true);
        } else {
            Toast.makeText(this, "Enter a 5-digit Control number (old 7-digit aliases still work).", 0).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(AdapterView adapterView, View view, int i, long j) {
        Intent intent = new Intent(this, (Class<?>) ContactEditActivity.class);
        intent.putExtra("index", i);
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$6(AdapterView adapterView, View view, int i, long j) {
        if (this.contacts == null || i < 0 || i >= this.contacts.size()) {
            return false;
        }
        ContactSubmenu.show(this, ContactSubmenu.forProfile(this, i), null);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        Intent intent = new Intent(this, (Class<?>) ContactEditActivity.class);
        intent.putExtra("index", -1);
        startActivity(intent);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.contacts = Profile.contactList(this);
        this.adapter.notifyDataSetChanged();
        setNfcStatus("Tap exchange ready — touch the backs of two Control phones together.");
    }

    private void setNfcStatus(String str) {
        if (this.nfcStatus != null) {
            this.nfcStatus.setText(str);
        }
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // app.control.launcher.ThemedActivity
    /* JADX INFO: renamed from: onNfcExchangeResult */
    public void lambda$onNfcTagDiscovered$4(NfcExchangeClient.Result result) {
        super.lambda$onNfcTagDiscovered$4(result);
        this.contacts = Profile.contactList(this);
        if (this.adapter != null) {
            this.adapter.notifyDataSetChanged();
        }
        if (result != null && result.status == 1) {
            setNfcStatus("Contacts exchanged.");
        } else if (result != null && result.status == 2) {
            setNfcStatus("Tap heard — the other phone needs a Control profile to exchange.");
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i != REQ_LISTEN || i2 != -1 || intent == null) {
            return;
        }
        JSONObject jSONObject = ContactCard.parse(intent.getStringExtra(AudioKeyListenActivity.RESULT_TEXT));
        if (jSONObject != null) {
            Toast.makeText(this, ContactCard.apply(this, jSONObject), 1).show();
            this.contacts = Profile.contactList(this);
            this.adapter.notifyDataSetChanged();
            return;
        }
        Toast.makeText(this, "That sound wasn't a contact card.", 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String shortKey(String str) {
        try {
            return RelayKeys.fingerprint(RelayKeys.b64UrlDecode(str));
        } catch (Exception e) {
            return "…";
        }
    }

    private class ContactAdapter extends BaseAdapter {
        private ContactAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            if (ContactsActivity.this.contacts == null) {
                return 0;
            }
            return Math.max(1, ContactsActivity.this.contacts.size());
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return ContactsActivity.this.contacts.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            int i2;
            if (ContactsActivity.this.contacts == null || ContactsActivity.this.contacts.isEmpty()) {
                return Ui.body(ContactsActivity.this, "No contacts yet.");
            }
            JSONObject jSONObject = (JSONObject) ContactsActivity.this.contacts.get(i);
            LinearLayout linearLayout = new LinearLayout(ContactsActivity.this);
            linearLayout.setOrientation(0);
            linearLayout.setPadding(0, Ui.dp(ContactsActivity.this, 10.0f), 0, Ui.dp(ContactsActivity.this, 10.0f));
            FrameLayout frameLayout = new FrameLayout(ContactsActivity.this);
            frameLayout.setBackground(Ui.roundedStroke(ContactsActivity.this, Ui.SURFACE, 10.0f, Ui.LINE));
            Bitmap bitmapDecode = AvatarImages.decode(jSONObject.optString("avatar", ""));
            ImageView imageView = new ImageView(ContactsActivity.this);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setImageBitmap(bitmapDecode);
            int i3 = 8;
            if (bitmapDecode != null) {
                i2 = 0;
            } else {
                i2 = 8;
            }
            imageView.setVisibility(i2);
            frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
            TextView textViewText = Ui.text(ContactsActivity.this, AvatarImages.initials(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed")), 15.0f, Ui.ACCENT);
            textViewText.setGravity(17);
            if (bitmapDecode == null) {
                i3 = 0;
            }
            textViewText.setVisibility(i3);
            frameLayout.addView(textViewText, new FrameLayout.LayoutParams(-1, -1));
            linearLayout.addView(frameLayout, new LinearLayout.LayoutParams(Ui.dp(ContactsActivity.this, 40.0f), Ui.dp(ContactsActivity.this, 40.0f)));
            LinearLayout linearLayoutColumn = Ui.column(ContactsActivity.this);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.setMargins(Ui.dp(ContactsActivity.this, 12.0f), 0, 0, 0);
            linearLayout.addView(linearLayoutColumn, layoutParams);
            linearLayoutColumn.addView(Ui.text(ContactsActivity.this, jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), 17.0f, Ui.TEXT));
            CardDetails cardDetailsFromJson = CardDetails.fromJson(jSONObject);
            if (cardDetailsFromJson != null && !cardDetailsFromJson.isEmpty()) {
                String str = !cardDetailsFromJson.websites.isEmpty() ? cardDetailsFromJson.websites.get(0) : cardDetailsFromJson.notes;
                if (!str.isEmpty()) {
                    linearLayoutColumn.addView(Ui.text(ContactsActivity.this, str, 13.0f, Ui.DIM));
                }
            }
            String strOptString = jSONObject.optString("relayKey", "");
            if (strOptString.isEmpty()) {
                linearLayoutColumn.addView(Ui.text(ContactsActivity.this, "No relay key yet — re-exchange a contact card to chat", 13.0f, Ui.SIGNAL));
            } else {
                TextView textViewText2 = Ui.text(ContactsActivity.this, "relay key " + ContactsActivity.shortKey(strOptString) + (jSONObject.optString("dmKey", "").isEmpty() ? " · no DM key yet" : " · DM ready"), 13.0f, Ui.DIM);
                textViewText2.setTypeface(Typeface.MONOSPACE);
                linearLayoutColumn.addView(textViewText2);
            }
            return linearLayout;
        }
    }
}
