/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public class SmsDeliverReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        SmsMessage[] messagesFromIntent;
        if (!"android.provider.Telephony.SMS_DELIVER".equals(intent.getAction()) || (messagesFromIntent = Telephony.Sms.Intents.getMessagesFromIntent(intent)) == null || messagesFromIntent.length == 0) {
            return;
        }
        final LinkedHashMap linkedHashMap = new LinkedHashMap();
        final HashMap map = new HashMap();
        for (SmsMessage smsMessage : messagesFromIntent) {
            if (smsMessage != null && smsMessage.getOriginatingAddress() != null) {
                ((StringBuilder) linkedHashMap.computeIfAbsent(smsMessage.getOriginatingAddress(), new Function() { // from class: app.control.launcher.SmsDeliverReceiver$$ExternalSyntheticLambda0
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return SmsDeliverReceiver.lambda$onReceive$0((String) obj);
                    }
                })).append(smsMessage.getMessageBody() == null ? "" : smsMessage.getMessageBody());
                map.put(smsMessage.getOriginatingAddress(), Long.valueOf(smsMessage.getTimestampMillis()));
            }
        }
        final BroadcastReceiver.PendingResult pendingResultGoAsync = goAsync();
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.SmsDeliverReceiver$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SmsDeliverReceiver.lambda$onReceive$1(linkedHashMap, map, applicationContext, pendingResultGoAsync);
            }
        }, "sms-deliver").start();
    }

    static /* synthetic */ StringBuilder lambda$onReceive$0(String str) {
        return new StringBuilder();
    }

    static /* synthetic */ void lambda$onReceive$1(Map<String, StringBuilder> map, Map<String, Long> map2, Context context, BroadcastReceiver.PendingResult pendingResult) {
        try {
            for (Map.Entry<String, StringBuilder> entry : map.entrySet()) {
                String string = ((StringBuilder) entry.getValue()).toString();
                try {
                    ContentValues contentValues = new ContentValues();
                    contentValues.put("address", (String) entry.getKey());
                    contentValues.put(SceneStats.EL_BODY, string);
                    contentValues.put(FinderChrome.SORT_DATE, (Long) map2.getOrDefault(entry.getKey(), Long.valueOf(System.currentTimeMillis())));
                    contentValues.put("read", (Integer) 0);
                    contentValues.put(FinderChrome.SORT_TYPE, (Integer) 1);
                    context.getContentResolver().insert(Telephony.Sms.Inbox.CONTENT_URI, contentValues);
                } catch (Exception e) {
                }
                boolean zHandleText = OneTimeCodes.handleText(context, (CharSequence) entry.getKey(), string);
                MessageLogs.arrived(new MessageLogs.Entry((String) entry.getKey(), zHandleText ? "" : string, (String) entry.getKey(), ""));
                SmsControl.handle(context, (String) entry.getKey(), string);
                String str = (String) entry.getKey();
                if (zHandleText) {
                    string = "";
                }
                MessageNotifier.notifySms(context, str, string);
            }
        } finally {
            pendingResult.finish();
        }
    }
}
