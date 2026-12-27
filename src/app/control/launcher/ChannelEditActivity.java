/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.apache.commons.lang3.concurrent.AbstractCircuitBreaker;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public class ChannelEditActivity extends ThemedActivity {
    private TextView keyText;
    private EditText labelInput;
    private final List<CheckBox> memberBoxes = new ArrayList();
    private final List<JSONObject> memberContacts = new ArrayList();
    private int number;
    private LinearLayout privateBox;
    private Switch privateSwitch;
    private TextView relayText;
    private JSONObject slot;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.number = getIntent().getIntExtra(SubscriptionService.EXTRA_NUMBER, 1);
        this.slot = Profile.slot(this, this.number);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Channel " + this.number));
        linearLayoutColumn.addView(Ui.body(this, TunerView.frequencyText(this.number) + " — the number is the channel's identity, like a real radio."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Label"));
        this.labelInput = Ui.input(this, "Label (optional), e.g. Worksite");
        this.labelInput.setText(this.slot.optString(AnnotatedPrivateKey.LABEL, ""));
        linearLayoutColumn.addView(this.labelInput, Ui.wrap(0, 0, 0, 4, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Mode"));
        this.privateSwitch = new Switch(this);
        this.privateSwitch.setText("Private — only members with this channel's key");
        this.privateSwitch.setTextColor(Ui.TEXT);
        this.privateSwitch.setTextSize(15.0f);
        this.privateSwitch.setChecked(Profile.isPrivate(this.slot));
        linearLayoutColumn.addView(this.privateSwitch, Ui.wrap(0, 0, 0, 4, this));
        linearLayoutColumn.addView(Ui.body(this, "Open: any nearby device tuned to channel " + this.number + " can join, like a real radio channel. Private: the key below works like a privacy code — same number, different group."));
        this.privateBox = Ui.column(this);
        linearLayoutColumn.addView(this.privateBox);
        this.keyText = Ui.body(this, "");
        this.privateBox.addView(this.keyText);
        Button button = Ui.button(this, "Generate a new key", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChannelEditActivity.this.lambda$onCreate$0(view);
            }
        });
        this.privateBox.addView(button, Ui.wrap(0, 6, 0, 0, this));
        Button button2 = Ui.button(this, "Play join sound for this channel", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChannelEditActivity.this.lambda$onCreate$1(view);
            }
        });
        this.privateBox.addView(button2, Ui.wrap(0, 6, 0, 0, this));
        Button button3 = Ui.button(this, "Invite a contact by chat", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChannelEditActivity.this.lambda$onCreate$2(view);
            }
        });
        this.privateBox.addView(button3, Ui.wrap(0, 6, 0, 0, this));
        this.privateBox.addView(Ui.body(this, "A chat invite sends the key sealed in a DM and adds them to the relay room automatically. The join sound joins the local channel; relay admission still needs a member's chat invite or manual add."));
        this.privateBox.addView(Ui.sectionLabel(this, "Manual members (fallback)"));
        JSONArray jSONArrayOptJSONArray = this.slot.optJSONArray("members");
        HashSet hashSet = new HashSet();
        if (jSONArrayOptJSONArray != null) {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                hashSet.add(jSONArrayOptJSONArray.optString(i));
            }
        }
        List<JSONObject> listContactList = Profile.contactList(this);
        for (int i2 = 0; i2 < listContactList.size(); i2++) {
            final int fi2 = i2;
            JSONObject jSONObject = listContactList.get(i2);
            String strOptString = jSONObject.optString("relayKey", "");
            String strOptString2 = jSONObject.optString(FinderChrome.SORT_NAME, "");
            CheckBox checkBox = new CheckBox(this);
            checkBox.setText(strOptString2 + (strOptString.isEmpty() ? " (no relay key yet — exchange a contact card to add them on the internet road)" : " · key " + shortKey(strOptString)));
            checkBox.setTextColor(Ui.TEXT);
            checkBox.setTextSize(15.0f);
            if (strOptString.isEmpty()) {
                strOptString = "name:" + strOptString2;
            }
            checkBox.setChecked(hashSet.contains(strOptString));
            ContactSubmenu.attachLongPress(checkBox, this, new ContactSubmenu.ContactSource() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda3
                @Override // app.control.launcher.ContactSubmenu.ContactSource
                public final SystemContacts.Contact get() {
                    return ChannelEditActivity.this.lambda$onCreate$3(fi2);
                }
            }, null);
            this.memberBoxes.add(checkBox);
            this.memberContacts.add(jSONObject);
            this.privateBox.addView(checkBox);
        }
        if (Profile.contactList(this).isEmpty()) {
            this.privateBox.addView(Ui.body(this, "No contacts yet — add some in Settings → Contacts."));
        }
        this.privateSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda4
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ChannelEditActivity.this.lambda$onCreate$4(compoundButton, z);
            }
        });
        this.privateBox.setVisibility(Profile.isPrivate(this.slot) ? 0 : 8);
        refreshKey();
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Internet (Control Relay)"));
        this.relayText = Ui.body(this, "");
        linearLayoutColumn.addView(this.relayText);
        refreshRelay();
        Switch r0 = new Switch(this);
        r0.setText("Listen to this channel in the background");
        r0.setTextColor(Ui.TEXT);
        r0.setTextSize(15.0f);
        r0.setChecked(ChannelSubscriptions.isSubscribed(this, this.number));
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda5
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ChannelEditActivity.this.lambda$onCreate$5(compoundButton, z);
            }
        });
        linearLayoutColumn.addView(r0, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Applies right away — no need to tap Save. Background listening uses a little data and battery, and more subscriptions means each channel is checked less often. Private channels need relay membership: if this phone isn't a member, the radio screen says so and background listening waits."));
        Button button4 = Ui.button(this, "Save channel", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChannelEditActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutColumn.addView(button4, Ui.wrap(0, 16, 0, 0, this));
        Button button5 = Ui.button(this, "Reset to open, unlabeled default", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChannelEditActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChannelEditActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutColumn.addView(button5, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        try {
            this.slot.put("key", Profile.newChannelKey());
        } catch (Exception e) {
        }
        refreshKey();
        Toast.makeText(this, "New key. Members need the new invite.", 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        showInvite();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        saveSlot();
        ChatInviteUi.pickAndSend(this, KeyInvite.walkie(RelayIds.wireNumber(this.number, this.slot.optString("wireId", "")), this.slot.optString(AnnotatedPrivateKey.LABEL, ""), this.slot.optString("key", "")));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ SystemContacts.Contact lambda$onCreate$3(int i) {
        return ContactSubmenu.forProfile(this, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(CompoundButton compoundButton, boolean z) {
        this.privateBox.setVisibility(z ? 0 : 8);
        if (z && this.slot.optString("key", "").isEmpty()) {
            try {
                this.slot.put("key", Profile.newChannelKey());
            } catch (Exception e) {
            }
            refreshKey();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(CompoundButton compoundButton, boolean z) {
        String str;
        ChannelSubscriptions.setSubscribed(this, this.number, z);
        if (z) {
            JSONObject jSONObjectSlot = Profile.slot(this, this.number);
            RelayMembership.sync(this, jSONObjectSlot, RelayIds.walkieChannelId(RelayIds.wireNumber(this.number, jSONObjectSlot.optString("wireId", "")), Profile.isPrivate(jSONObjectSlot), jSONObjectSlot.optString("key", "")));
            SubscriptionService.reconcile(this);
            SubscriptionService.kick(this);
        } else {
            SubscriptionService.reconcile(this);
        }
        if (z) {
            str = "Channel " + this.number + " will keep arriving in the background.";
        } else {
            str = "Channel " + this.number + " will only be heard while tuned here.";
        }
        Toast.makeText(this, str, 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        saveSlot();
        Toast.makeText(this, "Channel " + this.number + " saved.", 0).show();
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        Profile.resetSlot(this, this.number);
        Toast.makeText(this, "Channel " + this.number + " reset.", 0).show();
        finish();
    }

    private void refreshKey() {
        String str;
        String strOptString = this.slot.optString("key", "");
        TextView textView = this.keyText;
        if (strOptString.isEmpty()) {
            str = "No key yet.";
        } else {
            if (strOptString.length() > 18) {
                strOptString = strOptString.substring(0, 18) + "…";
            }
            str = "Channel key: " + strOptString + "\nShare it only via the join sound or a profile exchange.";
        }
        textView.setText(str);
    }

    private static String shortKey(String str) {
        try {
            return RelayKeys.fingerprint(RelayKeys.b64UrlDecode(str));
        } catch (Exception e) {
            return "…";
        }
    }

    private void refreshRelay() {
        if (Profile.isPrivate(this.slot)) {
            String strWalkieChannelId = RelayIds.walkieChannelId(RelayIds.wireNumber(this.number, this.slot.optString("wireId", "")), true, this.slot.optString("key", ""));
            TextView textView = this.relayText;
            if (strWalkieChannelId == null) {
                strWalkieChannelId = "(no valid key)";
            }
            textView.setText("On the internet road this channel rides the Control relay as " + strWalkieChannelId + ". Chat invites add their recipient automatically; checked manual members with relay keys are added when the channel is tuned. Bursts and texts are sealed with the channel key, and the relay stores ciphertext only.");
            return;
        }
        this.relayText.setText("Open channels ride the relay as open:" + this.number + " — public by design, no membership and no sealing, like a real radio channel.");
    }

    private void saveSlot() {
        try {
            this.slot.put(AnnotatedPrivateKey.LABEL, this.labelInput.getText().toString().trim());
            this.slot.put("mode", this.privateSwitch.isChecked() ? "private" : AbstractCircuitBreaker.PROPERTY_NAME);
            JSONArray jSONArray = new JSONArray();
            for (int i = 0; i < this.memberBoxes.size(); i++) {
                if (this.memberBoxes.get(i).isChecked()) {
                    JSONObject jSONObject = this.memberContacts.get(i);
                    String strOptString = jSONObject.optString("relayKey", "");
                    if (strOptString.isEmpty()) {
                        strOptString = "name:" + jSONObject.optString(FinderChrome.SORT_NAME, "");
                    }
                    jSONArray.put(strOptString);
                }
            }
            this.slot.put("members", jSONArray);
        } catch (Exception e) {
        }
        Profile.saveSlot(this, this.slot);
    }

    private void showInvite() {
        saveSlot();
        startActivity(AudioKeyPlayActivity.channelIntent(this, this.slot));
    }
}
