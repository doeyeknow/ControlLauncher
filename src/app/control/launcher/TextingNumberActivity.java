/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import org.apache.commons.lang3.StringUtils;

public class TextingNumberActivity extends ThemedActivity {
    private EditText accountSidInput;
    private String chosenProvider = ByoSms.TELNYX;
    private LinearLayout resultsBox;
    private EditText secretInput;
    private TextView status;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        int i;
        super.onCreate(bundle);
        this.chosenProvider = ByoSms.provider(this);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewText = Ui.text(this, "Texting number", 24.0f, Ui.TEXT);
        Ui.display(textViewText);
        linearLayoutColumn.addView(textViewText);
        linearLayoutColumn.addView(Ui.body(this, "Rent a real phone number on your own Telnyx or Twilio account and text from Control — no carrier plan needed. Incoming texts wake this phone through the relay and land in Messages; replies send from your number.\n\nCosts are billed by the provider to you: roughly $1-2/month for a US local number plus fractions of a cent per message. Control takes nothing.\n\nYour provider key is encrypted on this phone (Android Keystore), never sent to the relay, and never shown again after you enter it."));
        this.status = Ui.text(this, "", 15.0f, Ui.TEXT);
        this.status.setPadding(0, Ui.dp(this, 14.0f), 0, Ui.dp(this, 6.0f));
        linearLayoutColumn.addView(this.status);
        linearLayoutColumn.addView(Ui.section(this, "1. Provider account"));
        linearLayoutColumn.addView(Ui.body(this, "Create a free account at telnyx.com or twilio.com, add a payment method, then paste your API key here. Telnyx: Mission Control → API Keys. Twilio: Console home page shows Account SID + Auth Token."));
        final Button button = Ui.button(this, "", false);
        final Runnable runnable = new Runnable() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                TextingNumberActivity.this.lambda$onCreate$0(button);
            }
        };
        runnable.run();
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$1(runnable, view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 8, 0, 0, this));
        this.accountSidInput = Ui.input(this, "Twilio Account SID (AC…)");
        this.accountSidInput.setText(ByoSms.accountSid(this));
        EditText editText = this.accountSidInput;
        if (!ByoSms.TWILIO.equals(this.chosenProvider)) {
            i = 8;
        } else {
            i = 0;
        }
        editText.setVisibility(i);
        linearLayoutColumn.addView(this.accountSidInput, Ui.wrap(0, 8, 0, 0, this));
        this.secretInput = Ui.input(this, ByoSms.hasKey(this) ? "Key saved — paste to replace" : "API key / Auth Token");
        this.secretInput.setInputType(129);
        linearLayoutColumn.addView(this.secretInput, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Save key & validate", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "2. Buy a number"));
        final EditText editTextInput = Ui.input(this, "Area code (e.g. 505)");
        editTextInput.setInputType(2);
        linearLayoutColumn.addView(editTextInput, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Search available numbers", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$3(editTextInput, view);
            }
        });
        linearLayoutColumn.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        Button button4 = Ui.button(this, "Attach a number I already own", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayoutColumn.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        this.resultsBox = Ui.column(this);
        linearLayoutColumn.addView(this.resultsBox);
        linearLayoutColumn.addView(Ui.section(this, "3. Test it"));
        final EditText editTextInput2 = Ui.input(this, "Text this number (e.g. +15055551234)");
        editTextInput2.setInputType(3);
        linearLayoutColumn.addView(editTextInput2, Ui.wrap(0, 8, 0, 0, this));
        Button button5 = Ui.button(this, "Send test text", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$5(editTextInput2, view);
            }
        });
        linearLayoutColumn.addView(button5, Ui.wrap(0, 8, 0, 0, this));
        Button button6 = Ui.button(this, "Check for incoming texts now", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutColumn.addView(button6, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "4. US sending registration (A2P 10DLC)"));
        linearLayoutColumn.addView(Ui.body(this, "Receiving works immediately. Sending to US numbers needs A2P 10DLC registration at your provider, or carriers may filter your texts:\n1. Register a Brand (sole proprietor works: name, address, SSN or EIN, mobile verification).\n2. Register a Campaign (low-volume / personal use, sample messages, how people opt in).\n3. Assign your number to the campaign.\nSTOP replies are honored automatically here; HELP and START are recorded in the thread."));
        Button button7 = Ui.button(this, "Open provider console", false);
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutColumn.addView(button7, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "Remove"));
        Button button8 = Ui.button(this, "Remove number from Control", false);
        button8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$8(view);
            }
        });
        linearLayoutColumn.addView(button8, Ui.wrap(0, 8, 0, 0, this));
        Button button9 = Ui.button(this, "Disconnect provider & delete saved key", false);
        button9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TextingNumberActivity.this.lambda$onCreate$10(view);
            }
        });
        linearLayoutColumn.addView(button9, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.settingsBackButton(this));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        refreshStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(Button button) {
        button.setText("Provider: " + (ByoSms.TELNYX.equals(this.chosenProvider) ? "Telnyx" : "Twilio") + " (tap to switch)");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(Runnable runnable, View view) {
        int i;
        String str = this.chosenProvider;
        String str2 = ByoSms.TELNYX;
        if (ByoSms.TELNYX.equals(str)) {
            str2 = ByoSms.TWILIO;
        }
        this.chosenProvider = str2;
        runnable.run();
        EditText editText = this.accountSidInput;
        if (ByoSms.TWILIO.equals(this.chosenProvider)) {
            i = 0;
        } else {
            i = 8;
        }
        editText.setVisibility(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        saveAndValidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(EditText editText, View view) {
        setStatus("Searching…");
        ByoSms.search(this, editText.getText().toString(), new ByoSms.Cb<List<ByoSms.Available>>() { // from class: app.control.launcher.TextingNumberActivity.1
            @Override // app.control.launcher.ByoSms.Cb
            public void ok(List<ByoSms.Available> list) {
                TextingNumberActivity.this.showAvailable(list);
            }

            @Override // app.control.launcher.ByoSms.Cb
            public void err(String str) {
                TextingNumberActivity.this.setStatus(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        setStatus("Listing your numbers…");
        ByoSms.owned(this, new ByoSms.Cb<List<ByoSms.Owned>>() { // from class: app.control.launcher.TextingNumberActivity.2
            @Override // app.control.launcher.ByoSms.Cb
            public void ok(List<ByoSms.Owned> list) {
                TextingNumberActivity.this.showOwned(list);
            }

            @Override // app.control.launcher.ByoSms.Cb
            public void err(String str) {
                TextingNumberActivity.this.setStatus(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(EditText editText, View view) {
        if (!ByoSms.configured(this)) {
            setStatus("Buy or attach a number first.");
            return;
        }
        setStatus("Sending…");
        ByoSms.send(this, editText.getText().toString(), "Test text from my Control number " + ByoSms.number(this), new ByoSms.Cb<String>() { // from class: app.control.launcher.TextingNumberActivity.3
            @Override // app.control.launcher.ByoSms.Cb
            public void ok(String str) {
                TextingNumberActivity.this.setStatus("Test sent. Reply to it and the answer should land in Messages.");
            }

            @Override // app.control.launcher.ByoSms.Cb
            public void err(String str) {
                TextingNumberActivity.this.setStatus(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        ByoSms.syncQuiet(this);
        setStatus("Checking the relay inbox…");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        String str;
        if (ByoSms.TELNYX.equals(this.chosenProvider)) {
            str = "https://portal.telnyx.com/";
        } else {
            str = "https://console.twilio.com/";
        }
        startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        confirmRemove();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(View view) {
        Ui.dialogBuilder(this).setTitle("Disconnect provider?").setMessage("The saved key is deleted from this phone. Your number stays on your provider account.").setPositiveButton("Disconnect", new DialogInterface.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda15
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                TextingNumberActivity.this.lambda$onCreate$9(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(DialogInterface dialogInterface, int i) {
        ByoSms.forgetLocal(this);
        this.secretInput.setText("");
        refreshStatus();
        setStatus("Disconnected. Key deleted.");
    }

    private void refreshStatus() {
        this.status.setText(ByoSms.statusLine(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setStatus(String str) {
        this.status.setText(str);
        Toast.makeText(this, str, 1).show();
    }

    private void saveAndValidate() {
        String strTrim = this.secretInput.getText().toString().trim();
        try {
            if (!strTrim.isEmpty()) {
                ByoSms.saveCredentials(this, this.chosenProvider, this.accountSidInput.getText().toString(), strTrim);
                this.secretInput.setText("");
            } else if (!ByoSms.hasKey(this)) {
                setStatus("Paste your provider key first.");
                return;
            } else if (!this.chosenProvider.equals(ByoSms.provider(this))) {
                setStatus("Provider switched — paste that provider's key.");
                return;
            }
            setStatus("Validating…");
            ByoSms.validate(this, new ByoSms.Cb<String>() { // from class: app.control.launcher.TextingNumberActivity.4
                @Override // app.control.launcher.ByoSms.Cb
                public void ok(String str) {
                    TextingNumberActivity.this.setStatus(str + StringUtils.LF + ByoSms.statusLine(TextingNumberActivity.this));
                }

                @Override // app.control.launcher.ByoSms.Cb
                public void err(String str) {
                    TextingNumberActivity.this.setStatus(str);
                }
            });
        } catch (Exception e) {
            setStatus("Could not save key: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showAvailable(List<ByoSms.Available> list) {
        this.resultsBox.removeAllViews();
        if (list.isEmpty()) {
            setStatus("No numbers found for that area code. Try another.");
            return;
        }
        setStatus(list.size() + " numbers available — tap one to buy it on your provider account.");
        for (final ByoSms.Available available : list) {
            Button button = Ui.button(this, available.number + "  ·  " + available.priceLine, false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TextingNumberActivity.this.lambda$showAvailable$12(available, view);
                }
            });
            this.resultsBox.addView(button, Ui.wrap(0, 8, 0, 0, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAvailable$12(final ByoSms.Available available, View view) {
        Ui.dialogBuilder(this).setTitle("Buy " + available.number + "?").setMessage("This charges your " + (ByoSms.TELNYX.equals(this.chosenProvider) ? "Telnyx" : "Twilio") + " account (" + available.priceLine + ") and wires the number to Control. You can release it later to stop the rental.").setPositiveButton("Buy it", new DialogInterface.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda4
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                TextingNumberActivity.this.lambda$showAvailable$11(available, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAvailable$11(ByoSms.Available available, DialogInterface dialogInterface, int i) {
        setStatus("Buying " + available.number + "…");
        ByoSms.buy(this, available.number, new ByoSms.Cb<String>() { // from class: app.control.launcher.TextingNumberActivity.5
            @Override // app.control.launcher.ByoSms.Cb
            public void ok(String str) {
                TextingNumberActivity.this.resultsBox.removeAllViews();
                TextingNumberActivity.this.setStatus(str);
            }

            @Override // app.control.launcher.ByoSms.Cb
            public void err(String str) {
                TextingNumberActivity.this.setStatus(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showOwned(List<ByoSms.Owned> list) {
        this.resultsBox.removeAllViews();
        if (list.isEmpty()) {
            setStatus("No numbers on that provider account yet.");
            return;
        }
        setStatus("Tap a number to attach it to Control. Its messaging webhook will point at the relay.");
        for (final ByoSms.Owned owned : list) {
            Button button = Ui.button(this, owned.number, false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TextingNumberActivity.this.lambda$showOwned$13(owned, view);
                }
            });
            this.resultsBox.addView(button, Ui.wrap(0, 8, 0, 0, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOwned$13(ByoSms.Owned owned, View view) {
        setStatus("Attaching " + owned.number + "…");
        ByoSms.attach(this, owned, new ByoSms.Cb<String>() { // from class: app.control.launcher.TextingNumberActivity.6
            @Override // app.control.launcher.ByoSms.Cb
            public void ok(String str) {
                TextingNumberActivity.this.resultsBox.removeAllViews();
                TextingNumberActivity.this.setStatus(str);
            }

            @Override // app.control.launcher.ByoSms.Cb
            public void err(String str) {
                TextingNumberActivity.this.setStatus(str);
            }
        });
    }

    private void confirmRemove() {
        if (ByoSms.number(this).isEmpty()) {
            setStatus("No number attached.");
            return;
        }
        Ui.dialogBuilder(this).setTitle("Remove " + ByoSms.number(this) + "?").setMessage("Remove from Control only (number keeps renting at your provider), or also release it at the provider to stop the rental?").setPositiveButton("Remove + release", new DialogInterface.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda2
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                TextingNumberActivity.this.lambda$confirmRemove$14(dialogInterface, i);
            }
        }).setNeutralButton("Remove only", new DialogInterface.OnClickListener() { // from class: app.control.launcher.TextingNumberActivity$$ExternalSyntheticLambda3
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                TextingNumberActivity.this.lambda$confirmRemove$15(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRemove$14(DialogInterface dialogInterface, int i) {
        doRemove(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRemove$15(DialogInterface dialogInterface, int i) {
        doRemove(false);
    }

    private void doRemove(boolean z) {
        setStatus("Removing…");
        ByoSms.remove(this, z, new ByoSms.Cb<String>() { // from class: app.control.launcher.TextingNumberActivity.7
            @Override // app.control.launcher.ByoSms.Cb
            public void ok(String str) {
                TextingNumberActivity.this.setStatus(str);
            }

            @Override // app.control.launcher.ByoSms.Cb
            public void err(String str) {
                TextingNumberActivity.this.setStatus(str);
            }
        });
    }
}
