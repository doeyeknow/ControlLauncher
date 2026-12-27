/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public class SmsPanel extends LinearLayout {
    private final Activity act;

    public SmsPanel(final Activity activity) {
        super(activity);
        String str;
        this.act = activity;
        setOrientation(1);
        setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 10.0f));
        addView(Ui.body(activity, "Text commands are authenticated, not encrypted — your carrier can read SMS; keep commands to controls, not secrets. A text is obeyed only from a contact marked Controller below and only when its first word is the command secret. Default is off."));
        if (Profile.smsSecretHash(activity).isEmpty()) {
            str = "Command secret: not set";
        } else {
            str = "Command secret: set (only its hash is stored)";
        }
        final TextView textViewBody = Ui.body(activity, str);
        addView(textViewBody, Ui.wrap(0, 8, 0, 0, activity));
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(0);
        final EditText editText = new EditText(activity);
        editText.setHint("New secret — one word, at least 6 characters");
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.DIM);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackgroundColor(Ui.SURFACE);
        editText.setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f));
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = Ui.button(activity, "Set / rotate", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SmsPanel$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SmsPanel.lambda$new$0(editText, activity, textViewBody, view);
            }
        });
        linearLayout.addView(button);
        addView(linearLayout, Ui.wrap(0, 6, 0, 0, activity));
        addView(Ui.body(activity, "Controllers (contacts with a phone number):"));
        List<JSONObject> listContactList = Profile.contactList(activity);
        boolean z = false;
        for (int i = 0; i < listContactList.size(); i++) {
            final int fi = i;
            JSONObject jSONObject = listContactList.get(i);
            String strOptString = jSONObject.optString("phone", "");
            if (!strOptString.isEmpty()) {
                CheckBox checkBox = new CheckBox(activity);
                checkBox.setText(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed") + " · " + strOptString);
                checkBox.setTextColor(Ui.TEXT);
                checkBox.setTextSize(15.0f);
                checkBox.setChecked(jSONObject.optBoolean("controller", false));
                ContactSubmenu.attachLongPress(checkBox, activity, new ContactSubmenu.ContactSource() { // from class: app.control.launcher.SmsPanel$$ExternalSyntheticLambda1
                    @Override // app.control.launcher.ContactSubmenu.ContactSource
                    public final SystemContacts.Contact get() {
                        return ContactSubmenu.forProfile(activity, fi);
                    }
                }, null);
                checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.SmsPanel$$ExternalSyntheticLambda2
                    @Override // android.widget.CompoundButton.OnCheckedChangeListener
                    public final void onCheckedChanged(CompoundButton compoundButton, boolean z2) {
                        Profile.setContactController(activity, fi, z2);
                    }
                });
                addView(checkBox);
                z = true;
            }
        }
        if (!z) {
            addView(Ui.body(activity, "No contacts with phone numbers yet. Add one in Settings → Profile & backup → Contacts, then return here."));
        }
        addView(Ui.body(activity, "Commands: <secret> RING · CALL <number> · STATUS · QUIET · LOUD · FILTER ON · FILTER OFF · TUNE <1–50> · LOCATE · LOCK · WIPE PROFILE (then <secret> CONFIRM WIPE) · WIPE DEVICE (then <secret> CONFIRM WIPE DEVICE — erases the whole phone, and only works while device admin is on). LOCK locks the whole phone when device admin is on; without it, LOCK locks Control's screens only. LOCATE uses Android's last known location and only if location permission is granted."));
        Button button2 = Ui.button(activity, "View command & control log", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.SmsPanel$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Activity activity2 = activity;
                activity2.startActivity(new Intent(activity2, (Class<?>) SmsLogActivity.class));
            }
        });
        addView(button2, Ui.wrap(0, 8, 0, 0, activity));
    }

    static /* synthetic */ void lambda$new$0(EditText editText, Activity activity, TextView textView, View view) {
        try {
            String strTrim = editText.getText().toString().trim();
            if (strTrim.length() >= 6 && !strTrim.contains(StringUtils.SPACE) && !strTrim.contains("\t")) {
                Profile.setSmsSecret(activity, strTrim);
                editText.setText("");
                textView.setText("Command secret: set (only its hash is stored)");
                Toast.makeText(activity, "Command secret updated.", 0).show();
                return;
            }
            Toast.makeText(activity, "Use one word of at least 6 characters.", 1).show();
        } catch (Throwable th) {
        }
    }
}
