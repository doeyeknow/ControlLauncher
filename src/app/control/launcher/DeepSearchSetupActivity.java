/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Iterator;
import java.util.List;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public class DeepSearchSetupActivity extends ThemedActivity {
    private Button bulkCancel;
    private TextView bulkCounts;
    private Button bulkPauseResume;
    private TextView bulkProgress;
    private LinearLayout resultsSection;
    private TextView syncStatus;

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
        linearLayoutColumn.addView(Ui.screenTitle(this, "Deep search"));
        linearLayoutColumn.addView(Ui.body(this, "When you add a contact, Control searches public sources (public social profiles, personal websites, public posts and media links) and shows matches in their contact card for you to confirm. Confirmed links automatically build a private link-tree page for that contact. No home addresses, private emails, age records, or data-broker data — ever."), Ui.wrap(0, 8, 0, 0, this));
        if (DeepSearch.paired(this)) {
            str = "Paired with search.eyeknow.app.";
        } else {
            str = "Not paired yet. Enter the pairing code to connect this phone.";
        }
        final TextView textViewText = Ui.text(this, str, 15.0f, Ui.ACCENT);
        linearLayoutColumn.addView(textViewText, Ui.wrap(0, 14, 0, 0, this));
        final EditText editTextInput = Ui.input(this, "Pairing code");
        linearLayoutColumn.addView(editTextInput, Ui.wrap(0, 10, 0, 0, this));
        final Button button = Ui.button(this, "Pair this phone", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$2(editTextInput, button, textViewText, view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 10, 0, 0, this));
        Switch r10 = new Switch(this);
        r10.setText("Search automatically when a contact is added");
        r10.setTextColor(Ui.TEXT);
        r10.setTextSize(15.0f);
        r10.setChecked(DeepSearch.autoOnAdd(this));
        r10.setPadding(0, Ui.dp(this, 16.0f), 0, Ui.dp(this, 4.0f));
        r10.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda14
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                DeepSearchSetupActivity.this.lambda$onCreate$3(compoundButton, z);
            }
        });
        linearLayoutColumn.addView(r10);
        linearLayoutColumn.addView(Ui.body(this, "You can also run a search any time from a contact card's \"Deep search\" button. Results stay pending until you confirm them; rejected matches are dropped, and a search can be deleted from the card."));
        linearLayoutColumn.addView(Ui.section(this, "Pair web session"), Ui.wrap(0, 18, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Open search.eyeknow.app in a browser — it shows a 6-character code. Enter that code here to authorize that browser to display all your contacts. The code expires in 10 minutes and works once. (Separate from the pairing code above, which connects Control itself to the service.)"));
        final EditText editTextInput2 = Ui.input(this, "Code from the web page");
        linearLayoutColumn.addView(editTextInput2, Ui.wrap(0, 10, 0, 0, this));
        final Button button2 = Ui.button(this, "Pair web session", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$6(editTextInput2, button2, view);
            }
        });
        linearLayoutColumn.addView(button2, Ui.wrap(0, 10, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "Search all contacts"), Ui.wrap(0, 18, 0, 0, this));
        linearLayoutColumn.addView(Ui.body(this, "Submit every contact at once. Each contact's own info drives its search — name, phone number, city/state, organization, job title, known website, handle, and notes keywords — against public sources only. Results land in each contact card for you to confirm, and each contact automatically gets its private link-tree page. Contacts are searched one every ~7 seconds so the public sources stay inside their limits; the queue survives app restarts and pauses itself if the service rate limit is hit."));
        this.bulkCounts = Ui.text(this, "", 15.0f, Ui.ACCENT);
        linearLayoutColumn.addView(this.bulkCounts, Ui.wrap(0, 10, 0, 0, this));
        Button button3 = Ui.button(this, "Search unsearched contacts", true);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutColumn.addView(button3, Ui.wrap(0, 10, 0, 0, this));
        Button button4 = Ui.button(this, "Re-search all contacts", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$8(view);
            }
        });
        linearLayoutColumn.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        this.bulkProgress = Ui.body(this, "");
        linearLayoutColumn.addView(this.bulkProgress, Ui.wrap(0, 12, 0, 0, this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        this.bulkPauseResume = Ui.button(this, "Pause", false);
        this.bulkPauseResume.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$9(view);
            }
        });
        linearLayout.addView(this.bulkPauseResume, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.bulkCancel = Ui.button(this, "Cancel queue", false);
        this.bulkCancel.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$10(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 8.0f), 0, 0, 0);
        linearLayout.addView(this.bulkCancel, layoutParams);
        linearLayoutColumn.addView(linearLayout, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "Contact database"), Ui.wrap(0, 18, 0, 0, this));
        this.syncStatus = Ui.body(this, "");
        linearLayoutColumn.addView(this.syncStatus, Ui.wrap(0, 6, 0, 0, this));
        Button button5 = Ui.button(this, "Sync contacts now", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$14(view);
            }
        });
        linearLayoutColumn.addView(button5, Ui.wrap(0, 8, 0, 0, this));
        Button button6 = Ui.button(this, "Export contact database", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda21
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$17(view);
            }
        });
        linearLayoutColumn.addView(button6, Ui.wrap(0, 8, 0, 0, this));
        Button button7 = Ui.button(this, "Delete all data from search.eyeknow.app", false);
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda22
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepSearchSetupActivity.this.lambda$onCreate$21(view);
            }
        });
        linearLayoutColumn.addView(button7, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.section(this, "Deep search results"), Ui.wrap(0, 18, 0, 0, this));
        this.resultsSection = Ui.column(this);
        linearLayoutColumn.addView(this.resultsSection, Ui.wrap(0, 6, 0, 0, this));
        DeepSearch.setBulkListener(new DeepSearch.BulkListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda13
            @Override // app.control.launcher.DeepSearch.BulkListener
            public final void progress(String str2) {
                DeepSearchSetupActivity.this.lambda$onCreate$22(str2);
            }
        });
        refreshBulk();
        renderResults();
        refreshCountsAsync();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(EditText editText, final Button button, final TextView textView, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            Toast.makeText(this, "Enter the pairing code.", 0).show();
        } else {
            button.setEnabled(false);
            DeepSearch.pair(this, strTrim, new DeepSearch.Callback() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda32
                @Override // app.control.launcher.DeepSearch.Callback
                public final void done(boolean z, String str, JSONObject jSONObject) {
                    DeepSearchSetupActivity.this.lambda$onCreate$1(button, textView, z, str, jSONObject);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(final Button button, final TextView textView, final boolean z, final String str, JSONObject jSONObject) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearchSetupActivity.this.lambda$onCreate$0(button, str, z, textView);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(Button button, String str, boolean z, TextView textView) {
        button.setEnabled(true);
        Toast.makeText(this, str, 1).show();
        if (z) {
            textView.setText("Paired with search.eyeknow.app.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(CompoundButton compoundButton, boolean z) {
        DeepSearch.setAutoOnAdd(this, z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(final EditText editText, final Button button, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            Toast.makeText(this, "Enter the code shown on the web page.", 0).show();
        } else if (!DeepSearch.paired(this)) {
            Toast.makeText(this, "Pair Control first (above).", 1).show();
        } else {
            button.setEnabled(false);
            DeepSearch.approveWebSession(this, strTrim, new DeepSearch.Callback() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda8
                @Override // app.control.launcher.DeepSearch.Callback
                public final void done(boolean z, String str, JSONObject jSONObject) {
                    DeepSearchSetupActivity.this.lambda$onCreate$5(button, editText, z, str, jSONObject);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(final Button button, final EditText editText, final boolean z, final String str, JSONObject jSONObject) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearchSetupActivity.this.lambda$onCreate$4(button, z, editText, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(Button button, boolean z, EditText editText, String str) {
        button.setEnabled(true);
        if (z) {
            editText.setText("");
        }
        Toast.makeText(this, str, 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        confirmBulk(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        confirmBulk(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        if (DeepSearch.bulkState(this).optBoolean("paused")) {
            DeepSearch.resumeBulk(this);
        } else {
            DeepSearch.pauseBulk(this);
        }
        refreshBulk();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(View view) {
        DeepSearch.cancelBulk(this);
        refreshBulk();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$14(View view) {
        if (!DeepSearch.paired(this)) {
            Toast.makeText(this, "Pair this phone first (above).", 1).show();
        } else {
            this.syncStatus.setText("Syncing all contacts…");
            new Thread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda10
                @Override // java.lang.Runnable
                public final void run() {
                    DeepSearchSetupActivity.this.lambda$onCreate$13();
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$13() {
        try {
            final List<JSONObject> listMergedContacts = DeepSearch.mergedContacts(this);
            final int iSyncContactsSync = DeepSearch.syncContactsSync(this, listMergedContacts);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda29
                @Override // java.lang.Runnable
                public final void run() {
                    DeepSearchSetupActivity.this.lambda$onCreate$11(listMergedContacts, iSyncContactsSync);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda30
                @Override // java.lang.Runnable
                public final void run() {
                    DeepSearchSetupActivity.this.lambda$onCreate$12(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(List list, int i) {
        this.syncStatus.setText("Synced: " + list.size() + " contacts on phone, " + i + " records in the database at search.eyeknow.app.");
        refreshBulk();
        renderResults();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$12(Exception exc) {
        this.syncStatus.setText("Sync failed (offline cache kept): " + exc.getMessage());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$17(View view) {
        DeepSearch.exportContacts(this, new DeepSearch.Callback() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda11
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str, JSONObject jSONObject) {
                DeepSearchSetupActivity.this.lambda$onCreate$16(z, str, jSONObject);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$16(final boolean z, final String str, JSONObject jSONObject) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearchSetupActivity.this.lambda$onCreate$15(z, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$15(boolean z, String str) {
        if (!z) {
            Toast.makeText(this, str, 1).show();
            return;
        }
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType("application/json");
        intent.putExtra("android.intent.extra.SUBJECT", "Control contacts export");
        intent.putExtra("android.intent.extra.TEXT", str);
        startActivity(Intent.createChooser(intent, "Export contacts"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$21(View view) {
        Ui.dialogBuilder(this).setTitle("Delete all server data?").setMessage("Deletes every contact record and search stored at search.eyeknow.app for this phone. Contacts on the phone itself are untouched.").setPositiveButton("Delete all", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepSearchSetupActivity.this.lambda$onCreate$20(dialogInterface, i);
            }
        }).setNegativeButton("Keep", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$20(DialogInterface dialogInterface, int i) {
        DeepSearch.deleteAllServerData(this, new DeepSearch.Callback() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda5
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str, JSONObject jSONObject) {
                DeepSearchSetupActivity.this.lambda$onCreate$19(z, str, jSONObject);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$19(boolean z, final String str, JSONObject jSONObject) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda31
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearchSetupActivity.this.lambda$onCreate$18(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$18(String str) {
        Toast.makeText(this, str, 1).show();
        refreshBulk();
        renderResults();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$22(String str) {
        refreshBulk();
        renderResults();
    }

    private void refreshCountsAsync() {
        this.bulkCounts.setText("Counting all phone + Control contacts…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearchSetupActivity.this.lambda$refreshCountsAsync$23();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshCountsAsync$23() {
        DeepSearch.mergedContacts(this);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearchSetupActivity.this.refreshBulk();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderResults() {
        if (this.resultsSection == null) {
            return;
        }
        this.resultsSection.removeAllViews();
        List<JSONObject> listSearchedRecords = DeepSearch.searchedRecords(this);
        if (listSearchedRecords.isEmpty()) {
            this.resultsSection.addView(Ui.body(this, "No searched contacts yet. Results for every contact — phone-only ones included — appear here and in their contact card."));
            return;
        }
        Iterator<JSONObject> it = listSearchedRecords.iterator();
        while (it.hasNext()) {
            this.resultsSection.addView(resultCard(it.next()), Ui.wrap(0, 10, 0, 0, this));
        }
    }

    private LinearLayout resultCard(final JSONObject jSONObject) {
        int i;
        char c;
        char c2;
        LinearLayout linearLayoutCard = Ui.card(this);
        int iDp = Ui.dp(this, 12.0f);
        linearLayoutCard.setPadding(iDp, iDp, iDp, iDp);
        JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("deepSearch");
        linearLayoutCard.addView(Ui.text(this, jSONObject.optString(FinderChrome.SORT_NAME, ""), 16.0f, Ui.TEXT));
        String strOptString = jSONObjectOptJSONObject == null ? "" : jSONObjectOptJSONObject.optString("contextUsed", "");
        char c3 = 2;
        char c4 = 0;
        if (!strOptString.isEmpty()) {
            linearLayoutCard.addView(Ui.text(this, "Context used: " + strOptString, 13.0f, Ui.DIM), Ui.wrap(0, 2, 0, 0, this));
        }
        JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject == null ? null : jSONObjectOptJSONObject.optJSONArray("results");
        if (jSONArrayOptJSONArray == null) {
            i = 0;
        } else {
            int i2 = 0;
            i = 0;
            while (i2 < jSONArrayOptJSONArray.length() && i < 8) {
                JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i2);
                if (jSONObjectOptJSONObject2 == null) {
                    c = c4;
                    c2 = c3;
                } else if ("rejected".equals(jSONObjectOptJSONObject2.optString("status"))) {
                    c = c4;
                    c2 = c3;
                } else {
                    i++;
                    final String strOptString2 = jSONObjectOptJSONObject2.optString("url", "");
                    boolean zEquals = "confirmed".equals(jSONObjectOptJSONObject2.optString("status"));
                    TextView textViewText = Ui.text(this, (zEquals ? "✓ " : "") + jSONObjectOptJSONObject2.optString("title", strOptString2), 15.0f, Ui.ACCENT);
                    textViewText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda23
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            DeepSearchSetupActivity.this.lambda$resultCard$24(strOptString2, view);
                        }
                    });
                    linearLayoutCard.addView(textViewText, Ui.wrap(0, 8, 0, 0, this));
                    c = 0;
                    View viewText = Ui.text(this, jSONObjectOptJSONObject2.optString(AnnotatedPrivateKey.LABEL, "") + " · " + jSONObjectOptJSONObject2.optString("kind", "") + " · match " + jSONObjectOptJSONObject2.optInt("score") + " · via " + jSONObjectOptJSONObject2.optString("source", ""), 13.0f, Ui.DIM);
                    c2 = 2;
                    linearLayoutCard.addView(viewText, Ui.wrap(0, 2, 0, 0, this));
                    if (!zEquals) {
                        LinearLayout linearLayout = new LinearLayout(this);
                        linearLayout.setOrientation(0);
                        Button buttonSmallButton = Ui.smallButton(this, "This is them");
                        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda24
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                DeepSearchSetupActivity.this.lambda$resultCard$26(jSONObject, strOptString2, view);
                            }
                        });
                        linearLayout.addView(buttonSmallButton);
                        Button buttonSmallButton2 = Ui.smallButton(this, "Not them");
                        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda25
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                DeepSearchSetupActivity.this.lambda$resultCard$28(jSONObject, strOptString2, view);
                            }
                        });
                        linearLayout.addView(buttonSmallButton2);
                        linearLayoutCard.addView(linearLayout, Ui.wrap(0, 4, 0, 0, this));
                    }
                }
                i2++;
                c3 = c2;
                c4 = c;
            }
        }
        if (i == 0) {
            linearLayoutCard.addView(Ui.body(this, "No public results found."), Ui.wrap(0, 4, 0, 0, this));
        }
        final String strOptString3 = jSONObjectOptJSONObject != null ? jSONObjectOptJSONObject.optString("linkTree", "") : "";
        if (!strOptString3.isEmpty()) {
            Button button = Ui.button(this, "Open link tree", false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda26
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepSearchSetupActivity.this.lambda$resultCard$29(strOptString3, view);
                }
            });
            linearLayoutCard.addView(button, Ui.wrap(0, 10, 0, 0, this));
        }
        return linearLayoutCard;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultCard$24(String str, View view) {
        openUrl(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultCard$26(JSONObject jSONObject, String str, View view) {
        DeepSearch.mark(this, jSONObject, str, "confirmed", new DeepSearch.Callback() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda3
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str2, JSONObject jSONObject2) {
                DeepSearchSetupActivity.this.lambda$resultCard$25(z, str2, jSONObject2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultCard$25(boolean z, String str, JSONObject jSONObject) {
        runOnUiThread(new DeepSearchSetupActivity$$ExternalSyntheticLambda9(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultCard$28(JSONObject jSONObject, String str, View view) {
        DeepSearch.mark(this, jSONObject, str, "rejected", new DeepSearch.Callback() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda28
            @Override // app.control.launcher.DeepSearch.Callback
            public final void done(boolean z, String str2, JSONObject jSONObject2) {
                DeepSearchSetupActivity.this.lambda$resultCard$27(z, str2, jSONObject2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultCard$27(boolean z, String str, JSONObject jSONObject) {
        runOnUiThread(new DeepSearchSetupActivity$$ExternalSyntheticLambda9(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultCard$29(String str, View view) {
        openUrl(str);
    }

    private void openUrl(String str) {
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
        } catch (Exception e) {
            Toast.makeText(this, "No browser could open that link.", 1).show();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        DeepSearch.resumeBulkIfPending(this);
        refreshBulk();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        DeepSearch.setBulkListener(null);
        super.onDestroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshBulk() {
        if (this.bulkCounts == null) {
            return;
        }
        int[] iArrBulkCounts = DeepSearch.bulkCounts(this);
        boolean z = true;
        this.bulkCounts.setText(iArrBulkCounts[1] + " contacts (phone + Control, merged) · " + iArrBulkCounts[0] + " not searched yet · " + (iArrBulkCounts[1] - iArrBulkCounts[0]) + " already searched." + (SystemContacts.hasPermission(this) ? "" : " Phone contacts need the Contacts permission — grant it to Control in Android Settings to include them."));
        this.bulkProgress.setText(DeepSearch.bulkSummary(this));
        if (DeepSearch.bulkRemaining(this) <= 0 && !DeepSearch.bulkRunning()) {
            z = false;
        }
        this.bulkPauseResume.setVisibility(z ? 0 : 8);
        this.bulkCancel.setVisibility(z ? 0 : 8);
        this.bulkPauseResume.setText(DeepSearch.bulkState(this).optBoolean("paused") ? "Resume" : "Pause");
    }

    private void confirmBulk(final boolean z) {
        String str;
        if (!DeepSearch.paired(this)) {
            Toast.makeText(this, "Pair this phone first (above).", 1).show();
            return;
        }
        if (DeepSearch.bulkRemaining(this) > 0 || DeepSearch.bulkRunning()) {
            Toast.makeText(this, "A bulk search is already queued — pause or cancel it first.", 1).show();
            return;
        }
        int[] iArrBulkCounts = DeepSearch.bulkCounts(this);
        int i = z ? iArrBulkCounts[1] : iArrBulkCounts[0];
        if (i == 0) {
            if (z) {
                str = "No contacts with names to search.";
            } else {
                str = "Every contact has already been searched. Use Re-search all to run them again.";
            }
            Toast.makeText(this, str, 1).show();
            return;
        }
        Ui.dialogBuilder(this).setTitle(z ? "Re-search all contacts?" : "Search unsearched contacts?").setMessage("Submit " + i + " contact" + (i == 1 ? "" : "s") + " to search.eyeknow.app? Each contact's own info (name, phone, city/state, organization, title, website, handle, notes keywords) is used as search context against public sources only, one contact every ~7 seconds — about " + Math.max(1L, Math.round(((double) (i * 7)) / 60.0d)) + " min total. You can pause or cancel any time; results wait in each contact card for your confirmation.").setPositiveButton("Submit " + i, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepSearchSetupActivity$$ExternalSyntheticLambda27
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                DeepSearchSetupActivity.this.lambda$confirmBulk$30(z, dialogInterface, i2);
            }
        }).setNegativeButton("Not now", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmBulk$30(boolean z, DialogInterface dialogInterface, int i) {
        DeepSearch.startBulk(this, z);
        refreshBulk();
    }
}
