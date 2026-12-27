/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.telephony.SmsManager;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.UUID;

public final class LogPopup {
    private LogPopup() {
    }

    public static void show(Activity activity, MessageLogs.Entry entry, Runnable runnable) {
        show(activity, entry, runnable, null);
    }

    public static void show(final Activity activity, final MessageLogs.Entry entry, final Runnable runnable, final Runnable runnable2) {
        if (activity == null || entry == null || activity.isFinishing()) {
            return;
        }
        boolean z = Prefs.get(activity).getBoolean(Prefs.KEY_APP_LOCKED, false) || MessageLogs.previewHidden;
        final Dialog dialog = new Dialog(activity);
        Ui.styleDialog(dialog);
        dialog.requestWindowFeature(1);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout linearLayoutCard = Ui.card(activity);
        int iDp = Ui.dp(activity, 18.0f);
        linearLayoutCard.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewText = Ui.text(activity, entry.nameText(z), 19.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(activity, 1));
        linearLayoutCard.addView(textViewText);
        int i = entry.count;
        entry.count = 1;
        String strCaption = caption(entry, z);
        if (!z && i > 1) {
            strCaption = (strCaption.isEmpty() ? "" : strCaption + " · ") + i + " new messages — latest below";
        }
        if (!strCaption.isEmpty()) {
            TextView textViewBody = Ui.body(activity, strCaption);
            textViewBody.setTextSize(12.0f);
            textViewBody.setAlpha(0.7f);
            linearLayoutCard.addView(textViewBody, Ui.wrap(0, 2, 0, 0, activity));
        }
        String strTrim = (z || entry.preview == null) ? "" : entry.preview.trim();
        if (z) {
            strTrim = "Unlock Control to read and reply.";
        } else if (strTrim.isEmpty()) {
            strTrim = "(No message preview — open in Messages to read it.)";
        }
        TextView textViewBody2 = Ui.body(activity, strTrim);
        textViewBody2.setTextColor(Ui.TEXT);
        textViewBody2.setTextSize(16.0f);
        textViewBody2.setTextIsSelectable(!z);
        final ScrollView scrollView = new ScrollView(activity);
        scrollView.addView(textViewBody2);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, Ui.dp(activity, 10.0f), 0, 0);
        linearLayoutCard.addView(scrollView, layoutParams);
        scrollView.post(new Runnable() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                LogPopup.lambda$show$0(activity, scrollView);
            }
        });
        final TextView textViewBody3 = Ui.body(activity, "");
        textViewBody3.setVisibility(8);
        if (!z) {
            final EditText editTextInput = Ui.input(activity, hint(entry));
            editTextInput.setSingleLine(false);
            editTextInput.setMinLines(1);
            editTextInput.setMaxLines(4);
            linearLayoutCard.addView(editTextInput, Ui.wrap(0, 14, 0, 0, activity));
            String strRoadCaption = roadCaption(activity, entry);
            if (!strRoadCaption.isEmpty()) {
                TextView textViewBody4 = Ui.body(activity, strRoadCaption);
                textViewBody4.setTextSize(11.0f);
                textViewBody4.setAlpha(0.65f);
                linearLayoutCard.addView(textViewBody4, Ui.wrap(0, 4, 0, 0, activity));
            }
            Button button = Ui.button(activity, "Send reply", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    LogPopup.lambda$show$1(editTextInput, activity, dialog, entry, textViewBody3, runnable2, view);
                }
            });
            linearLayoutCard.addView(button, Ui.wrap(0, 10, 0, 0, activity));
        }
        linearLayoutCard.addView(textViewBody3, Ui.wrap(0, 8, 0, 0, activity));
        Button button2 = Ui.button(activity, "Open in Messages", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LogPopup.lambda$show$2(dialog, runnable, view);
            }
        });
        linearLayoutCard.addView(button2, Ui.wrap(0, 8, 0, 0, activity));
        Button button3 = Ui.button(activity, "Close", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                dialog.dismiss();
            }
        });
        linearLayoutCard.addView(button3, Ui.wrap(0, 8, 0, 0, activity));
        dialog.setContentView(linearLayoutCard);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.gravity = 17;
            attributes.width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.92f);
            attributes.height = -2;
            attributes.softInputMode = 16;
            window.setAttributes(attributes);
            window.setDimAmount(0.45f);
            window.addFlags(2);
        }
        dialog.show();
    }

    static /* synthetic */ void lambda$show$0(Activity activity, ScrollView scrollView) {
        int iDp = Ui.dp(activity, 220.0f);
        if (scrollView.getHeight() > iDp) {
            scrollView.getLayoutParams().height = iDp;
            scrollView.requestLayout();
        }
    }

    static /* synthetic */ void lambda$show$1(EditText editText, Activity activity, Dialog dialog, MessageLogs.Entry entry, TextView textView, Runnable runnable, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        sendReply(activity, dialog, entry, strTrim, editText, textView, runnable);
    }

    static /* synthetic */ void lambda$show$2(Dialog dialog, Runnable runnable, View view) {
        dialog.dismiss();
        if (runnable != null) {
            runnable.run();
        }
    }

    private static String caption(MessageLogs.Entry entry, boolean z) {
        if (z) {
            return "";
        }
        if (!entry.channelId.isEmpty()) {
            return "Control chat";
        }
        if (!entry.appName.isEmpty()) {
            return entry.appName;
        }
        if (entry.address.isEmpty() || entry.address.equals(entry.sender)) {
            return "";
        }
        return entry.address;
    }

    private static String hint(MessageLogs.Entry entry) {
        if (!entry.address.isEmpty()) {
            return "Reply by text to " + entry.nameText(false);
        }
        if (!entry.channelId.isEmpty()) {
            return "Reply in Control chat";
        }
        if (entry.pkg.isEmpty()) {
            return "Reply";
        }
        return "Reply via " + (entry.appName.isEmpty() ? "the app" : entry.appName);
    }

    private static String roadCaption(Context context, MessageLogs.Entry entry) {
        if (!entry.pkg.isEmpty() && entry.address.isEmpty() && entry.channelId.isEmpty()) {
            if (NotificationReplyActions.getReply(entry.notifKey) != null) {
                return "via notification reply";
            }
            if (InstalledApps.hasSecondaryDisplay(context)) {
                return "via accessibility reply — second-display workspace, minimizes after send";
            }
            return "via accessibility reply — pop-up workspace, minimizes after send";
        }
        return "";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void showStatus(TextView textView, String str) {
        textView.setText(str);
        textView.setVisibility(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void finishReply(Activity activity, Dialog dialog, TextView textView, String str, Runnable runnable) {
        if (runnable == null) {
            showStatus(textView, str);
            return;
        }
        Toast.makeText(activity, str, 0).show();
        try {
            dialog.dismiss();
        } catch (Exception e) {
        }
        activity.runOnUiThread(runnable);
    }

    private static void sendReply(Activity activity, Dialog dialog, MessageLogs.Entry entry, String str, EditText editText, TextView textView, Runnable runnable) {
        if (!entry.address.isEmpty()) {
            sendSms(activity, dialog, entry, str, editText, textView, runnable);
            return;
        }
        if (!entry.channelId.isEmpty()) {
            sendChat(activity, dialog, entry, str, editText, textView, runnable);
            return;
        }
        if (!entry.pkg.isEmpty()) {
            NotificationReplyActions.Held reply = NotificationReplyActions.getReply(entry.notifKey);
            if (reply != null) {
                sendNotif(activity, dialog, entry, reply, str, editText, textView, runnable);
                return;
            } else {
                sendA11y(activity, dialog, entry, str, textView, runnable);
                return;
            }
        }
        showStatus(textView, "No reply road for this message — open it in Messages.");
    }

    private static void sendSms(Activity activity, Dialog dialog, MessageLogs.Entry entry, String str, EditText editText, TextView textView, Runnable runnable) {
        ArrayList<String> arrayList;
        String simpleName;
        String strTrim = entry.address.trim();
        if (!strTrim.contains(";") && !strTrim.contains(",")) {
            if (activity.checkSelfPermission("android.permission.SEND_SMS") != 0) {
                showStatus(textView, "Control needs SMS permission to send this reply as a text. Allow it, then tap Send reply again — your draft is kept.");
                activity.requestPermissions(new String[]{"android.permission.SEND_SMS"}, 78);
                return;
            }
            SmsManager smsManager = SmsManager.getDefault();
            ArrayList<String> arrayListDivideMessage = smsManager.divideMessage(str);
            if (arrayListDivideMessage == null || arrayListDivideMessage.isEmpty()) {
                ArrayList<String> arrayList2 = new ArrayList<>();
                arrayList2.add(str);
                arrayList = arrayList2;
            } else {
                arrayList = arrayListDivideMessage;
            }
            SentReplies.Entry entryAdd = SentReplies.add(activity, "sms", strTrim, "", "Text messages", entry.sender.isEmpty() ? strTrim : entry.sender, "", str, SentReplies.PENDING, arrayList.size());
            try {
                ArrayList<PendingIntent> arrayList3 = new ArrayList<>();
                for (int i = 0; i < arrayList.size(); i++) {
                    Intent intent = new Intent(activity, (Class<?>) SmsSentReceiver.class);
                    intent.setAction(SmsSentReceiver.ACTION);
                    intent.putExtra(SmsSentReceiver.EXTRA_ID, entryAdd.id);
                    arrayList3.add(PendingIntent.getBroadcast(activity, (((int) (entryAdd.id % 100000)) * 10) + i, intent, 201326592));
                }
                if (arrayList.size() == 1) {
                    smsManager.sendTextMessage(strTrim, null, str, arrayList3.get(0), null);
                } else {
                    smsManager.sendMultipartTextMessage(strTrim, null, arrayList, arrayList3, null);
                }
                editText.setText("");
                finishReply(activity, dialog, textView, "Text sent to " + entry.nameText(false) + ".", runnable);
                return;
            } catch (Exception e) {
                boolean z = e instanceof SecurityException;
                SentReplies.setState(activity, entryAdd.id, SentReplies.FAILED, z ? "SMS permission not granted" : "Send failed: " + e.getClass().getSimpleName());
                if (z) {
                    simpleName = "SMS permission not granted.";
                } else {
                    simpleName = e.getClass().getSimpleName();
                }
                showStatus(textView, "Not sent — " + simpleName + " Draft kept.");
                return;
            }
        }
        showStatus(textView, "This thread lists several numbers, and Control can't tell who a group reply should go to. Open your texting app for this one.");
    }

    private static void sendChat(Activity activity, Dialog dialog, MessageLogs.Entry entry, String str, EditText editText, TextView textView, Runnable runnable) {
        String strB64Std;
        String str2 = entry.channelId;
        String string = UUID.randomUUID().toString();
        ChatEnvelope.Built builtBuild = ChatEnvelope.build(str, str2);
        ChatStore.append(activity, str2, ChatStore.entry(string, 0L, RelayClient.myPub(activity), true, System.currentTimeMillis(), str, builtBuild.wire, str.getBytes(StandardCharsets.UTF_8).length, builtBuild.coded, null, null, false, false, null));
        String strChatKeyFor = Profile.chatKeyFor(activity, str2);
        byte[] bArrDecodeKey = strChatKeyFor.isEmpty() ? null : RelayIds.decodeKey(strChatKeyFor);
        byte[] bytes = builtBuild.envelope.getBytes(StandardCharsets.UTF_8);
        if (bArrDecodeKey != null) {
            strB64Std = RelayCrypto.seal(bArrDecodeKey, bytes);
        } else {
            strB64Std = RelayKeys.b64Std(bytes);
        }
        showStatus(textView, "Sending…");
        RelayClient.post(activity, str2, string, strB64Std, new AnonymousClass1(activity, str2, string, editText, dialog, textView, runnable));
    }

    /* JADX INFO: renamed from: app.control.launcher.LogPopup$1, reason: invalid class name */
    static class AnonymousClass1 implements RelayClient.Cb<RelayCore.PostResult> {
        final /* synthetic */ Activity val$act;
        final /* synthetic */ String val$channelId;
        final /* synthetic */ String val$cmid;
        final /* synthetic */ Dialog val$dialog;
        final /* synthetic */ EditText val$reply;
        final /* synthetic */ Runnable val$returnHome;
        final /* synthetic */ TextView val$status;

        AnonymousClass1(Activity activity, String str, String str2, EditText editText, Dialog dialog, TextView textView, Runnable runnable) {
            this.val$act = activity;
            this.val$channelId = str;
            this.val$cmid = str2;
            this.val$reply = editText;
            this.val$dialog = dialog;
            this.val$status = textView;
            this.val$returnHome = runnable;
        }

        @Override // app.control.launcher.RelayClient.Cb
        public void ok(RelayCore.PostResult postResult) {
            ChatStore.markSent(this.val$act, this.val$channelId, this.val$cmid, postResult.seq);
            Activity activity = this.val$act;
            final EditText editText = this.val$reply;
            final Activity activity2 = this.val$act;
            final Dialog dialog = this.val$dialog;
            final TextView textView = this.val$status;
            final Runnable runnable = this.val$returnHome;
            activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.LogPopup$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    LogPopup.AnonymousClass1.lambda$ok$0(editText, activity2, dialog, textView, runnable);
                }
            });
        }

        static /* synthetic */ void lambda$ok$0(EditText editText, Activity activity, Dialog dialog, TextView textView, Runnable runnable) {
            editText.setText("");
            LogPopup.finishReply(activity, dialog, textView, "Sent in Control chat.", runnable);
        }

        @Override // app.control.launcher.RelayClient.Cb
        public void err(final String str, final String str2) {
            ChatStore.markFailed(this.val$act, this.val$channelId, this.val$cmid);
            Activity activity = this.val$act;
            final TextView textView = this.val$status;
            activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.LogPopup$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    LogPopup.showStatus(textView, "Not sent (" + str + "): " + str2 + " Draft kept.");
                }
            });
        }
    }

    private static void sendNotif(Activity activity, Dialog dialog, MessageLogs.Entry entry, NotificationReplyActions.Held held, String str, EditText editText, TextView textView, Runnable runnable) {
        String strSend = NotificationReplyActions.send(activity, held, str);
        SentReplies.Entry entryAdd = SentReplies.add(activity, "notif", "", entry.pkg, entry.appName, entry.sender, entry.notifKey, str, strSend == null ? SentReplies.SENT : SentReplies.FAILED, 0);
        if (strSend != null) {
            SentReplies.setState(activity, entryAdd.id, SentReplies.FAILED, strSend);
            showStatus(textView, strSend + ". Your draft is kept — tap Send reply again to use the accessibility road.");
        } else {
            editText.setText("");
            finishReply(activity, dialog, textView, "Reply sent via " + (entry.appName.isEmpty() ? "the app" : entry.appName) + ".", runnable);
        }
    }

    private static void sendA11y(final Activity activity, final Dialog dialog, final MessageLogs.Entry entry, final String str, final TextView textView, final Runnable runnable) {
        final String str2 = entry.appName.isEmpty() ? entry.pkg : entry.appName;
        final String str3 = str2;
        final Runnable runnable2 = new Runnable() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                LogPopup.lambda$sendA11y$5(dialog, activity, str3, entry, str, runnable);
            }
        };
        if (A11yReply.enabled(activity, entry.pkg)) {
            runnable2.run();
        } else {
            Ui.dialogBuilder(activity).setTitle("Reply via accessibility?").setMessage("The notification reply for " + str2 + " has expired, so Control can send this by driving " + str2 + "'s screen. " + A11yReply.warning() + " Allow it for " + str2 + " from now on?").setPositiveButton("Allow and send", new DialogInterface.OnClickListener() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda1
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    LogPopup.lambda$sendA11y$6(activity, entry, runnable2, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda2
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    LogPopup.showStatus(textView, "Not sent — accessibility reply not allowed for " + str2 + ". Draft kept.");
                }
            }).show();
        }
    }

    static /* synthetic */ void lambda$sendA11y$5(Dialog dialog, final Activity activity, String str, MessageLogs.Entry entry, String str2, final Runnable runnable) {
        dialog.dismiss();
        Toast.makeText(activity, "Opening " + str + "…", 0).show();
        A11yReply.reply((Context) activity, entry.pkg, str, entry.sender, str2, entry.notifKey, true, new A11yReply.Cb() { // from class: app.control.launcher.LogPopup$$ExternalSyntheticLambda7
            @Override // app.control.launcher.A11yReply.Cb
            public final void done(String str3) {
                LogPopup.lambda$sendA11y$4(activity, runnable, str3);
            }
        });
    }

    static /* synthetic */ void lambda$sendA11y$4(Activity activity, Runnable runnable, String str) {
        Toast.makeText(activity, str, 1).show();
        if (str != null && str.startsWith("Sent via") && runnable != null) {
            activity.runOnUiThread(runnable);
        }
    }

    static /* synthetic */ void lambda$sendA11y$6(Activity activity, MessageLogs.Entry entry, Runnable runnable, DialogInterface dialogInterface, int i) {
        A11yReply.setEnabled(activity, entry.pkg, true);
        runnable.run();
    }
}
