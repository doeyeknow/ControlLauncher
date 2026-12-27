/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;

public class WalletActivity extends ThemedActivity {
    private static final String GOOGLE_PAY_PKG = "com.google.android.apps.walletnfcrel";
    private static final long REMASK_MS = 30000;
    private static final int REQ_CONFIRM_CREDENTIAL = 71;
    private static final String SAMSUNG_PAY_PKG = "com.samsung.android.spay";
    private LinearLayout cardList;
    private Button changePayAppButton;
    private TextView payAppLine;
    private Button payButton;
    private TextView pendingNumberView;
    private WalletStore.Card pendingReveal;
    private Button pendingShowButton;
    private String revealedId;
    private TextView revealedNumberView;
    private Button revealedShowButton;
    private TextView statusLine;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String revealedDigits = "";
    private final Runnable remaskRunnable = new Runnable() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda2
        @Override // java.lang.Runnable
        public final void run() {
            WalletActivity.this.remask();
        }
    };

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) WalletActivity.class));
    }

    public static boolean isWalletIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !WalletActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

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
        linearLayoutColumn.addView(Ui.screenTitle(this, "Wallet"));
        linearLayoutColumn.addView(Ui.section(this, "Pay"));
        this.payButton = Ui.button(this, "Pay", true);
        linearLayoutColumn.addView(this.payButton, Ui.wrap(0, 10, 0, 0, this));
        this.payButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalletActivity.this.lambda$onCreate$0(view);
            }
        });
        this.payAppLine = Ui.text(this, "", 13.0f, Ui.DIM);
        Ui.mono(this.payAppLine);
        linearLayoutColumn.addView(this.payAppLine, Ui.wrap(0, 8, 0, 0, this));
        this.changePayAppButton = Ui.smallButton(this, "Change pay app");
        this.changePayAppButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalletActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(this.changePayAppButton);
        refreshPayRow();
        linearLayoutColumn.addView(Ui.section(this, "Cards"));
        this.statusLine = Ui.text(this, "", 13.0f, Ui.DIM);
        Ui.mono(this.statusLine);
        linearLayoutColumn.addView(this.statusLine);
        this.cardList = new LinearLayout(this);
        this.cardList.setOrientation(1);
        linearLayoutColumn.addView(this.cardList);
        Button button = Ui.button(this, "Add a card", false);
        linearLayoutColumn.addView(button, Ui.wrap(0, 14, 0, 0, this));
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalletActivity.this.lambda$onCreate$2(view);
            }
        });
        refreshCards();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        onPayPressed();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        showPayAppChooser();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        showCardForm(null);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
        remask();
    }

    private void refreshCards() {
        remask();
        this.cardList.removeAllViews();
        try {
            List<WalletStore.Card> list = WalletStore.list(this);
            if (list.isEmpty()) {
                this.statusLine.setText("");
                return;
            }
            this.statusLine.setText("");
            Iterator<WalletStore.Card> it = list.iterator();
            while (it.hasNext()) {
                this.cardList.addView(cardRow(it.next()), Ui.wrap(0, 10, 0, 0, this));
            }
        } catch (WalletStore.CorruptException e) {
            this.statusLine.setText("Stored cards couldn't be read. Nothing was changed.");
            Button button = Ui.button(this, "Start fresh (deletes stored cards)", false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    WalletActivity.this.lambda$refreshCards$3(view);
                }
            });
            this.cardList.addView(button, Ui.wrap(0, 10, 0, 0, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshCards$3(View view) {
        WalletStore.clearAll(this);
        OwnLog.log(this, "Wallet", "Wallet data cleared after a read failure, origin UI");
        refreshCards();
    }

    private LinearLayout cardRow(final WalletStore.Card card) {
        LinearLayout linearLayoutCard = Ui.card(this);
        int iDp = Ui.dp(this, 14.0f);
        linearLayoutCard.setPadding(iDp, iDp, iDp, iDp);
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, card.nickname, 17.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutRow.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textViewText2 = Ui.text(this, card.network, 13.0f, Ui.DIM);
        Ui.mono(textViewText2);
        linearLayoutRow.addView(textViewText2);
        linearLayoutCard.addView(linearLayoutRow);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        final TextView textViewText3 = Ui.text(this, WalletCards.masked(card.last4), 16.0f, Ui.TEXT);
        Ui.mono(textViewText3);
        linearLayoutRow2.addView(textViewText3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        final Button buttonSmallButton = Ui.smallButton(this, "Show");
        linearLayoutRow2.addView(buttonSmallButton);
        linearLayoutCard.addView(linearLayoutRow2, Ui.wrap(0, 8, 0, 0, this));
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalletActivity.this.lambda$cardRow$4(card, textViewText3, buttonSmallButton, view);
            }
        });
        linearLayoutCard.addView(Ui.text(this, card.name + "  ·  expires " + WalletCards.expiryDisplay(card.expMonth, card.expYear), 13.0f, Ui.DIM), Ui.wrap(0, 4, 0, 0, this));
        LinearLayout linearLayoutRow3 = Ui.row(this);
        linearLayoutRow3.setGravity(8388613);
        Button buttonSmallButton2 = Ui.smallButton(this, "Edit");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalletActivity.this.lambda$cardRow$5(card, view);
            }
        });
        Button buttonSmallButton3 = Ui.smallButton(this, "Delete");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalletActivity.this.lambda$cardRow$6(card, view);
            }
        });
        linearLayoutRow3.addView(buttonSmallButton2);
        linearLayoutRow3.addView(buttonSmallButton3);
        linearLayoutCard.addView(linearLayoutRow3, Ui.wrap(0, 6, 0, 0, this));
        return linearLayoutCard;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cardRow$4(WalletStore.Card card, TextView textView, Button button, View view) {
        if (card.id.equals(this.revealedId)) {
            remask();
        } else {
            requestReveal(card, textView, button);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cardRow$5(WalletStore.Card card, View view) {
        showCardForm(card);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cardRow$6(WalletStore.Card card, View view) {
        confirmDelete(card);
    }

    private void requestReveal(WalletStore.Card card, TextView textView, Button button) {
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService("keyguard");
        if (keyguardManager == null || !keyguardManager.isDeviceSecure()) {
            Toast.makeText(this, "Set a screen lock first.", 1).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            showBiometricPrompt(card, textView, button);
            return;
        }
        Intent intentCreateConfirmDeviceCredentialIntent = keyguardManager.createConfirmDeviceCredentialIntent("Show card number", card.nickname + " •••• " + card.last4);
        if (intentCreateConfirmDeviceCredentialIntent == null) {
            Toast.makeText(this, "No device credential is set up.", 1).show();
            return;
        }
        this.pendingReveal = card;
        this.pendingNumberView = textView;
        this.pendingShowButton = button;
        startActivityForResult(intentCreateConfirmDeviceCredentialIntent, 71);
    }

    private void showBiometricPrompt(final WalletStore.Card card, final TextView textView, final Button button) {
        BiometricPrompt.Builder subtitle = new BiometricPrompt.Builder(this).setTitle("Show card number").setSubtitle(card.nickname + " •••• " + card.last4);
        if (Build.VERSION.SDK_INT >= 30) {
            subtitle.setAllowedAuthenticators(32783);
        } else {
            subtitle.setDeviceCredentialAllowed(true);
        }
        subtitle.build().authenticate(new CancellationSignal(), getMainExecutor(), new BiometricPrompt.AuthenticationCallback() { // from class: app.control.launcher.WalletActivity.1
            @Override // android.hardware.biometrics.BiometricPrompt.AuthenticationCallback
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult authenticationResult) {
                WalletActivity.this.reveal(card, textView, button);
            }

            @Override // android.hardware.biometrics.BiometricPrompt.AuthenticationCallback
            public void onAuthenticationFailed() {
                Toast.makeText(WalletActivity.this, "Not recognized — try again.", 0).show();
            }

            @Override // android.hardware.biometrics.BiometricPrompt.AuthenticationCallback
            public void onAuthenticationError(int i, CharSequence charSequence) {
                if (i != 10) {
                    Toast.makeText(WalletActivity.this, "Couldn't confirm: " + String.valueOf(charSequence), 1).show();
                }
            }
        });
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i == 71) {
            if (i2 == -1 && this.pendingReveal != null) {
                reveal(this.pendingReveal, this.pendingNumberView, this.pendingShowButton);
            }
            this.pendingReveal = null;
            this.pendingNumberView = null;
            this.pendingShowButton = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reveal(final WalletStore.Card card, final TextView textView, final Button button) {
        new Thread(new Runnable() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                WalletActivity.this.lambda$reveal$9(card, textView, button);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reveal$9(final WalletStore.Card card, final TextView textView, final Button button) {
        try {
            final String strUnseal = WalletStore.unseal(card);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    WalletActivity.this.lambda$reveal$8(card, textView, button, strUnseal);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    WalletActivity.this.lambda$reveal$7();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reveal$7() {
        Toast.makeText(this, "Couldn't unlock that card.", 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reveal$8(WalletStore.Card card, TextView textView, Button button, String str) {
        remask();
        this.revealedId = card.id;
        this.revealedNumberView = textView;
        this.revealedShowButton = button;
        this.revealedDigits = str;
        textView.setText(WalletCards.grouped(str));
        button.setText("Hide");
        this.handler.postDelayed(this.remaskRunnable, REMASK_MS);
        OwnLog.log(this, "Wallet", WalletCards.auditLine("number shown", card.nickname, card.last4));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void remask() {
        this.handler.removeCallbacks(this.remaskRunnable);
        if (this.revealedId != null && this.revealedNumberView != null) {
            this.revealedNumberView.setText(WalletCards.masked(this.revealedDigits));
            if (this.revealedShowButton != null) {
                this.revealedShowButton.setText("Show");
            }
        }
        this.revealedId = null;
        this.revealedNumberView = null;
        this.revealedShowButton = null;
        this.revealedDigits = "";
    }

    private void showCardForm(final WalletStore.Card card) {
        final EditText editText;
        boolean z = card == null;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int iDp = Ui.dp(this, 4.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        final EditText editTextInput = Ui.input(this, "Nickname (e.g. Everyday)");
        final EditText editTextInput2 = Ui.input(this, "Name on card");
        final Spinner spinner = new Spinner(this);
        spinner.setAdapter((SpinnerAdapter) new ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, WalletCards.NETWORKS));
        final EditText editTextInput3 = Ui.input(this, "Expiry month (MM)");
        editTextInput3.setInputType(2);
        final EditText editTextInput4 = Ui.input(this, "Expiry year (YYYY)");
        editTextInput4.setInputType(2);
        if (!z) {
            editText = null;
        } else {
            EditText editTextInput5 = Ui.input(this, "Card number");
            editTextInput5.setInputType(2);
            editText = editTextInput5;
        }
        linearLayout.addView(editTextInput, Ui.wrap(0, 6, 0, 0, this));
        linearLayout.addView(editTextInput2, Ui.wrap(0, 6, 0, 0, this));
        linearLayout.addView(spinner, Ui.wrap(0, 6, 0, 0, this));
        if (z) {
            linearLayout.addView(editText, Ui.wrap(0, 6, 0, 0, this));
        }
        linearLayout.addView(editTextInput3, Ui.wrap(0, 6, 0, 0, this));
        linearLayout.addView(editTextInput4, Ui.wrap(0, 6, 0, 0, this));
        if (!z) {
            editTextInput.setText(card.nickname);
            editTextInput2.setText(card.name);
            spinner.setSelection(indexOfNetwork(card.network));
            editTextInput3.setText(String.valueOf(card.expMonth));
            editTextInput4.setText(String.valueOf(card.expYear));
        }
        Ui.dialogBuilder(this).setTitle(z ? "Add a card" : "Edit card").setView(linearLayout).setPositiveButton(z ? "Add" : "Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                WalletActivity.this.lambda$showCardForm$10(card, editTextInput, editTextInput2, spinner, editTextInput3, editTextInput4, editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showCardForm$10(WalletStore.Card card, EditText editText, EditText editText2, Spinner spinner, EditText editText3, EditText editText4, EditText editText5, DialogInterface dialogInterface, int i) {
        saveCardForm(card, editText, editText2, spinner, editText3, editText4, editText5);
    }

    private static int indexOfNetwork(String str) {
        for (int i = 0; i < WalletCards.NETWORKS.length; i++) {
            if (WalletCards.NETWORKS[i].equals(str)) {
                return i;
            }
        }
        return WalletCards.NETWORKS.length - 1;
    }

    private void saveCardForm(WalletStore.Card card, EditText editText, EditText editText2, Spinner spinner, EditText editText3, EditText editText4, EditText editText5) {
        String strTrim = editText.getText().toString().trim();
        String strTrim2 = editText2.getText().toString().trim();
        String str = (String) spinner.getSelectedItem();
        try {
            int i = Integer.parseInt(editText3.getText().toString().trim());
            int i2 = Integer.parseInt(editText4.getText().toString().trim());
            if (strTrim.isEmpty()) {
                Toast.makeText(this, "Give the card a nickname.", 1).show();
                return;
            }
            if (strTrim2.isEmpty()) {
                Toast.makeText(this, "Enter the name on the card.", 1).show();
                return;
            }
            Calendar calendar = Calendar.getInstance();
            if (!WalletCards.expiryValid(i, i2, calendar.get(1), calendar.get(2) + 1)) {
                Toast.makeText(this, "That expiry date isn't valid or is in the past.", 1).show();
                return;
            }
            if (card == null) {
                String strDigitsOnly = WalletCards.digitsOnly(editText5.getText().toString());
                if (!WalletCards.luhnValid(strDigitsOnly)) {
                    Toast.makeText(this, "That card number doesn't check out.", 1).show();
                    return;
                } else {
                    addCardWithRecovery(strTrim, strTrim2, str, i, i2, strDigitsOnly);
                    return;
                }
            }
            try {
                WalletStore.updateMeta(this, card.id, strTrim, strTrim2, str, i, i2);
                OwnLog.log(this, "Wallet", WalletCards.auditLine("edited", strTrim, card.last4));
                refreshCards();
            } catch (Exception e) {
                showStoreError("save that card", e);
            }
        } catch (NumberFormatException e2) {
            Toast.makeText(this, "Expiry must be a month (1–12) and a 4-digit year.", 1).show();
        }
    }

    private void addCardWithRecovery(final String str, final String str2, final String str3, final int i, final int i2, final String str4) {
        Integer numValueOf;
        try {
            onCardAdded(WalletStore.add(this, str, str2, str3, i, i2, str4));
        } catch (Exception e) {
            if (!(e instanceof WalletCrypto.AllFailedException)) {
                showFullFailure("Couldn't save that card", failureDetail(e));
                return;
            }
            try {
                numValueOf = Integer.valueOf(WalletStore.list(this).size());
            } catch (Exception e2) {
                numValueOf = null;
            }
            WalletKeyRecovery.Action actionDecide = WalletKeyRecovery.decide(true, numValueOf, false);
            if (actionDecide == WalletKeyRecovery.Action.REGENERATE_SILENTLY) {
                retryAfterRegeneration(str, str2, str3, i, i2, str4, failureDetail(e));
            } else if (actionDecide == WalletKeyRecovery.Action.ASK_BEFORE_REGENERATE) {
                final String strFailureDetail = failureDetail(e);
                Ui.dialogBuilder(this).setTitle(WalletKeyRecovery.confirmTitle()).setMessage(WalletKeyRecovery.confirmBody()).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Create new key", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda1
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i3) {
                        WalletActivity.this.lambda$addCardWithRecovery$11(str, str2, str3, i, i2, str4, strFailureDetail, dialogInterface, i3);
                    }
                }).show();
            } else {
                showFullFailure("Couldn't save that card", failureDetail(e));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addCardWithRecovery$11(String str, String str2, String str3, int i, int i2, String str4, String str5, DialogInterface dialogInterface, int i3) {
        retryAfterRegeneration(str, str2, str3, i, i2, str4, str5);
    }

    private void retryAfterRegeneration(String str, String str2, String str3, int i, int i2, String str4, String str5) {
        try {
            WalletStore.regenerateKey();
            try {
                onCardAdded(WalletStore.add(this, str, str2, str3, i, i2, str4));
            } catch (Exception e) {
                showFullFailure("Couldn't save that card", "First attempt:\n" + str5 + "\n\nAfter creating a new key:\n" + failureDetail(e));
            }
        } catch (Exception e2) {
            showFullFailure("Couldn't save that card", "First attempt:\n" + str5 + "\n\nCreating a new key failed:\n" + failureDetail(e2));
        }
    }

    private void onCardAdded(WalletStore.Card card) {
        OwnLog.log(this, "Wallet", WalletCards.auditLine("added", card.nickname, card.last4));
        refreshCards();
    }

    private String failureDetail(Exception exc) {
        StringBuilder sb = new StringBuilder();
        sb.append(exc.getClass().getSimpleName()).append(": ").append(String.valueOf(exc.getMessage()));
        Throwable cause = exc.getCause();
        if (cause != null && cause != exc) {
            sb.append("\nCaused by: ").append(cause.getClass().getSimpleName()).append(": ").append(String.valueOf(cause.getMessage()));
        }
        return sb.toString();
    }

    private void showFullFailure(String str, String str2) {
        Log.e("WalletActivity", str + ": " + str2);
        TextView textView = new TextView(this);
        textView.setText(str2);
        textView.setTextSize(14.0f);
        textView.setTypeface(Typeface.MONOSPACE);
        textView.setTextColor(Ui.TEXT);
        textView.setTextIsSelectable(true);
        int iDp = Ui.dp(this, 20.0f);
        textView.setPadding(iDp, Ui.dp(this, 8.0f), iDp, Ui.dp(this, 8.0f));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(textView);
        Ui.dialogBuilder(this).setTitle(str).setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void showStoreError(String str, Exception exc) {
        String str2 = "Couldn't " + str + ": " + (exc.getClass().getSimpleName() + ": " + String.valueOf(exc.getMessage()));
        if (str2.length() > 160) {
            str2 = str2.substring(0, 157) + "…";
        }
        Log.e("WalletActivity", str2, exc);
        Toast.makeText(this, str2, 1).show();
    }

    private void confirmDelete(final WalletStore.Card card) {
        Ui.dialogBuilder(this).setTitle("Delete this card?").setMessage(card.nickname + " •••• " + card.last4 + " will be removed from this phone. This can't be undone.").setPositiveButton("Delete", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda8
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                WalletActivity.this.lambda$confirmDelete$12(card, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmDelete$12(WalletStore.Card card, DialogInterface dialogInterface, int i) {
        try {
            WalletStore.delete(this, card.id);
            OwnLog.log(this, "Wallet", WalletCards.auditLine("deleted", card.nickname, card.last4));
            refreshCards();
        } catch (Exception e) {
            showStoreError("delete that card", e);
        }
    }

    private static final class PayApp {
        final String label;
        final String pkg;

        PayApp(String str, String str2) {
            this.pkg = str;
            this.label = str2;
        }
    }

    private List<PayApp> installedPayApps() {
        ArrayList arrayList = new ArrayList();
        PackageManager packageManager = getPackageManager();
        if (packageManager.getLaunchIntentForPackage(GOOGLE_PAY_PKG) != null) {
            arrayList.add(new PayApp(GOOGLE_PAY_PKG, "Google Pay"));
        }
        if (packageManager.getLaunchIntentForPackage(SAMSUNG_PAY_PKG) != null) {
            arrayList.add(new PayApp(SAMSUNG_PAY_PKG, "Samsung Wallet"));
        }
        return arrayList;
    }

    private void refreshPayRow() {
        List<PayApp> listInstalledPayApps = installedPayApps();
        String string = Prefs.get(this).getString(Prefs.KEY_WALLET_PAY_APP, "");
        PayApp payApp = null;
        for (PayApp payApp2 : listInstalledPayApps) {
            if (payApp2.pkg.equals(string)) {
                payApp = payApp2;
            }
        }
        if (listInstalledPayApps.isEmpty()) {
            this.payAppLine.setText("No wallet app found on this phone.");
            this.changePayAppButton.setVisibility(8);
        } else if (payApp != null) {
            this.payAppLine.setText("Pay app: " + payApp.label);
            this.changePayAppButton.setVisibility(listInstalledPayApps.size() > 1 ? 0 : 8);
        } else if (listInstalledPayApps.size() == 1) {
            this.payAppLine.setText("Pay app: " + listInstalledPayApps.get(0).label);
            this.changePayAppButton.setVisibility(8);
        } else {
            this.payAppLine.setText("Pay app: not chosen.");
            this.changePayAppButton.setVisibility(8);
        }
    }

    private void onPayPressed() {
        List<PayApp> listInstalledPayApps = installedPayApps();
        if (listInstalledPayApps.isEmpty()) {
            showNoPayAppDialog();
            return;
        }
        String string = Prefs.get(this).getString(Prefs.KEY_WALLET_PAY_APP, "");
        for (PayApp payApp : listInstalledPayApps) {
            if (payApp.pkg.equals(string)) {
                launchPayApp(payApp);
                return;
            }
        }
        if (listInstalledPayApps.size() == 1) {
            launchPayApp(listInstalledPayApps.get(0));
        } else {
            showPayAppChooser();
        }
    }

    private void showPayAppChooser() {
        final List<PayApp> listInstalledPayApps = installedPayApps();
        if (listInstalledPayApps.isEmpty()) {
            showNoPayAppDialog();
            return;
        }
        if (listInstalledPayApps.size() == 1) {
            launchPayApp(listInstalledPayApps.get(0));
            return;
        }
        String[] strArr = new String[listInstalledPayApps.size()];
        for (int i = 0; i < listInstalledPayApps.size(); i++) {
            strArr[i] = listInstalledPayApps.get(i).label;
        }
        Ui.dialogBuilder(this).setTitle("Pay with").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda3
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                WalletActivity.this.lambda$showPayAppChooser$13(listInstalledPayApps, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showPayAppChooser$13(List list, DialogInterface dialogInterface, int i) {
        PayApp payApp = (PayApp) list.get(i);
        Prefs.get(this).edit().putString(Prefs.KEY_WALLET_PAY_APP, payApp.pkg).apply();
        refreshPayRow();
        launchPayApp(payApp);
    }

    private void launchPayApp(PayApp payApp) {
        try {
            if (!InstalledApps.launch(this, payApp.pkg)) {
                Toast.makeText(this, payApp.label + " couldn't be opened.", 1).show();
                refreshPayRow();
            } else {
                OwnLog.log(this, "Wallet", WalletCards.auditLine("pay pressed", "", "") + " — opened " + payApp.label);
            }
        } catch (Exception e) {
            Toast.makeText(this, payApp.label + " couldn't be opened.", 1).show();
        }
    }

    private void showNoPayAppDialog() {
        Ui.dialogBuilder(this).setTitle("No wallet app installed").setPositiveButton("Get Google Pay", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda9
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                WalletActivity.this.lambda$showNoPayAppDialog$14(dialogInterface, i);
            }
        }).setNeutralButton("Get Samsung Wallet", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalletActivity$$ExternalSyntheticLambda10
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                WalletActivity.this.lambda$showNoPayAppDialog$15(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showNoPayAppDialog$14(DialogInterface dialogInterface, int i) {
        openPlayStore(GOOGLE_PAY_PKG);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showNoPayAppDialog$15(DialogInterface dialogInterface, int i) {
        openPlayStore(SAMSUNG_PAY_PKG);
    }

    private void openPlayStore(String str) {
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse("market://details?id=" + str)));
        } catch (Exception e) {
            try {
                startActivity(new Intent("android.intent.action.VIEW", Uri.parse("https://play.google.com/store/apps/details?id=" + str)));
            } catch (Exception e2) {
                Toast.makeText(this, "Couldn't open the Play Store.", 1).show();
            }
        }
    }
}
