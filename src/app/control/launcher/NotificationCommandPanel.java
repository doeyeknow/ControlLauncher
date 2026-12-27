/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

public class NotificationCommandPanel extends LinearLayout {
    private final Activity act;
    private TextView lastLine;
    private TextView stateLine;

    public NotificationCommandPanel(final Activity activity) {
        super(activity);
        this.act = activity;
        setOrientation(1);
        setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 10.0f));
        addView(Ui.body(activity, "For TextFree and other apps whose messages arrive as notifications instead of SMS: Control reads every notification and obeys \"<passcode> <COMMAND>\" — for example, text yourself your passcode followed by RING. Off until you set a passcode and turn it on."));
        Switch r2 = new Switch(activity);
        r2.setText("Parse notifications for commands");
        r2.setTextColor(Ui.TEXT);
        r2.setTextSize(16.0f);
        r2.setChecked(NotificationCommands.enabled(activity));
        r2.setPadding(0, Ui.dp(activity, 10.0f), 0, Ui.dp(activity, 6.0f));
        r2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.NotificationCommandPanel$$ExternalSyntheticLambda0
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                NotificationCommandPanel.this.lambda$new$0(activity, compoundButton, z);
            }
        });
        addView(r2);
        this.stateLine = Ui.body(activity, "");
        addView(this.stateLine, Ui.wrap(0, 4, 0, 0, activity));
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(0);
        final EditText editText = new EditText(activity);
        editText.setHint("New passcode — one word, at least 6 characters");
        editText.setInputType(129);
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.DIM);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackgroundColor(Ui.SURFACE);
        editText.setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f));
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = Ui.button(activity, "Set / change", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.NotificationCommandPanel$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NotificationCommandPanel.this.lambda$new$1(editText, activity, view);
            }
        });
        linearLayout.addView(button);
        addView(linearLayout, Ui.wrap(0, 6, 0, 0, activity));
        addView(Ui.body(activity, "Only these apps (package names, comma separated; blank = all notifications):"), Ui.wrap(0, 10, 0, 0, activity));
        LinearLayout linearLayout2 = new LinearLayout(activity);
        linearLayout2.setOrientation(0);
        final EditText editText2 = new EditText(activity);
        editText2.setHint("blank = all apps");
        editText2.setText(String.join(", ", NotificationCommands.allowedApps(activity)));
        editText2.setTextColor(Ui.TEXT);
        editText2.setHintTextColor(Ui.DIM);
        editText2.setTextSize(15.0f);
        editText2.setSingleLine(true);
        editText2.setBackgroundColor(Ui.SURFACE);
        editText2.setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f));
        linearLayout2.addView(editText2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = Ui.button(activity, "Save", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.NotificationCommandPanel$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NotificationCommandPanel.this.lambda$new$2(editText2, activity, view);
            }
        });
        linearLayout2.addView(button2);
        addView(linearLayout2, Ui.wrap(0, 4, 0, 0, activity));
        addView(Ui.body(activity, "Commands: <passcode> RING (rings loud for 60s or until dismissed, even if the ringer was silent) · <passcode> CALL <number> (dials that number FROM this phone) · LOCK · WIPE DEVICE (then <passcode> CONFIRM WIPE DEVICE — same two-step safeguard as SMS) · STATUS · QUIET · LOUD · LOCATE. Replies appear as Control notifications. An accepted command's notification is removed from the shade so the passcode doesn't sit there."), Ui.wrap(0, 10, 0, 0, activity));
        this.lastLine = Ui.body(activity, "");
        addView(this.lastLine, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "Security, plainly: anyone who learns the passcode can command this phone from any app that can put a notification on it — pick a passcode you don't use elsewhere and don't share it. Wrong passcodes are ignored; 5 wrong attempts lock commands out for 15 minutes. Every accepted command is written to the command log with its source app and sender — never the passcode. This needs notification access for Control (Settings → Notifications) and, for CALL to dial by itself, the phone-call permission."), Ui.wrap(0, 8, 0, 0, activity));
        Button button3 = Ui.button(activity, "View command & control log", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.NotificationCommandPanel$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Activity activity2 = activity;
                activity2.startActivity(new Intent(activity2, (Class<?>) SmsLogActivity.class));
            }
        });
        addView(button3, Ui.wrap(0, 8, 0, 0, activity));
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(Activity activity, CompoundButton compoundButton, boolean z) {
        NotificationCommands.setEnabled(activity, z);
        if (z) {
            requestPermissionsIfNeeded();
            if (!NotificationCommands.passcodeSet(activity)) {
                Toast.makeText(activity, "Set a passcode below — nothing is obeyed until one exists.", 1).show();
            }
        }
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(EditText editText, Activity activity, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.length() < 6 || strTrim.contains(StringUtils.SPACE) || strTrim.contains("\t")) {
            Toast.makeText(activity, "Use one word of at least 6 characters.", 1).show();
            return;
        }
        NotificationCommands.setPasscode(activity, strTrim);
        editText.setText("");
        Toast.makeText(activity, "Passcode set (only a salted hash is stored).", 0).show();
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$2(EditText editText, Activity activity, View view) {
        HashSet hashSet = new HashSet();
        for (String str : editText.getText().toString().split(",")) {
            String strTrim = str.trim();
            if (!strTrim.isEmpty()) {
                hashSet.add(strTrim);
            }
        }
        NotificationCommands.setAllowedApps(activity, hashSet);
        Toast.makeText(activity, hashSet.isEmpty() ? "All apps' notifications are parsed." : "Only " + hashSet.size() + " app(s) parsed.", 0).show();
        refresh();
    }

    private void refresh() {
        String str;
        boolean zPasscodeSet = NotificationCommands.passcodeSet(this.act);
        long jLockoutUntil = NotificationCommands.lockoutUntil(this.act);
        String str2 = "Passcode: " + (zPasscodeSet ? "set (only a salted hash is stored)" : "not set") + " · Parsing: " + ((NotificationCommands.enabled(this.act) && zPasscodeSet) ? BooleanUtils.ON : "off");
        if (jLockoutUntil > System.currentTimeMillis()) {
            str2 = str2 + " · LOCKED OUT for ~" + Math.max(1L, (jLockoutUntil - System.currentTimeMillis()) / 60000) + " more minute(s) after wrong passcodes";
        }
        this.stateLine.setText(str2);
        String strLastCommand = NotificationCommands.lastCommand(this.act);
        TextView textView = this.lastLine;
        if (strLastCommand.isEmpty()) {
            str = "Last notification command: none yet";
        } else {
            str = "Last notification command: " + strLastCommand;
        }
        textView.setText(str);
    }

    private void requestPermissionsIfNeeded() {
        ArrayList arrayList = new ArrayList();
        if (this.act.checkSelfPermission("android.permission.CALL_PHONE") != 0) {
            arrayList.add("android.permission.CALL_PHONE");
        }
        if (Build.VERSION.SDK_INT >= 33 && this.act.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            arrayList.add("android.permission.POST_NOTIFICATIONS");
        }
        if (!arrayList.isEmpty()) {
            this.act.requestPermissions((String[]) arrayList.toArray(new String[0]), 7003);
        }
    }
}
