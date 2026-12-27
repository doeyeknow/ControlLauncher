/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import org.json.JSONObject;

public class SmsReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        SmsMessage[] messagesFromIntent;
        String originatingAddress;
        if (!"android.provider.Telephony.SMS_RECEIVED".equals(intent.getAction()) || (messagesFromIntent = Telephony.Sms.Intents.getMessagesFromIntent(intent)) == null || messagesFromIntent.length == 0) {
            return;
        }
        final LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (SmsMessage smsMessage : messagesFromIntent) {
            if (smsMessage != null && (originatingAddress = smsMessage.getOriginatingAddress()) != null) {
                String messageBody = smsMessage.getMessageBody();
                StringBuilder sb = (StringBuilder) linkedHashMap.computeIfAbsent(originatingAddress, new Function() { // from class: app.control.launcher.SmsReceiver$$ExternalSyntheticLambda0
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return SmsReceiver.lambda$onReceive$0((String) obj);
                    }
                });
                if (messageBody == null) {
                    messageBody = "";
                }
                sb.append(messageBody);
            }
        }
        if (linkedHashMap.isEmpty()) {
            return;
        }
        final BroadcastReceiver.PendingResult pendingResultGoAsync = goAsync();
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.SmsReceiver$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SmsReceiver.lambda$onReceive$1(linkedHashMap, applicationContext, pendingResultGoAsync);
            }
        }, "sms-control").start();
    }

    static /* synthetic */ StringBuilder lambda$onReceive$0(String str) {
        return new StringBuilder();
    }

    static /* synthetic */ void lambda$onReceive$1(Map<String, StringBuilder> map, Context context, BroadcastReceiver.PendingResult pendingResult) {
        try {
            for (Map.Entry<String, StringBuilder> entry : map.entrySet()) {
                MessageLogs.arrived(new MessageLogs.Entry(senderName(context, (String) entry.getKey()), OneTimeCodes.handleText(context, (CharSequence) entry.getKey(), ((StringBuilder) entry.getValue()).toString()) ? "" : ((StringBuilder) entry.getValue()).toString(), (String) entry.getKey(), ""));
                SmsControl.handle(context, (String) entry.getKey(), ((StringBuilder) entry.getValue()).toString());
            }
        } finally {
            pendingResult.finish();
        }
    }

    private static String senderName(Context context, String str) {
        try {
            String strPhoneKey = Profile.phoneKey(str);
            if (strPhoneKey.length() >= 7) {
                for (SystemContacts.Contact contact : RingPreload.contacts(context)) {
                    if (contact.name != null && !contact.name.trim().isEmpty() && strPhoneKey.equals(Profile.phoneKey(contact.phone))) {
                        return contact.name.trim();
                    }
                }
                for (JSONObject jSONObject : Profile.contactList(context)) {
                    String strOptString = jSONObject.optString(FinderChrome.SORT_NAME, "");
                    if (!strOptString.trim().isEmpty() && strPhoneKey.equals(Profile.phoneKey(jSONObject.optString("phone", "")))) {
                        return strOptString.trim();
                    }
                }
            }
        } catch (Exception e) {
        }
        return str;
    }
}
