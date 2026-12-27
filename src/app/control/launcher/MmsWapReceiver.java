/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsManager;
import java.io.File;
import java.nio.charset.StandardCharsets;

public class MmsWapReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, final Intent intent) {
        if (!"android.provider.Telephony.WAP_PUSH_DELIVER".equals(intent.getAction())) {
            return;
        }
        final Context applicationContext = context.getApplicationContext();
        final BroadcastReceiver.PendingResult pendingResultGoAsync = goAsync();
        new Thread(new Runnable() { // from class: app.control.launcher.MmsWapReceiver$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                MmsWapReceiver.lambda$onReceive$0(intent, applicationContext, pendingResultGoAsync);
            }
        }, "mms-wap").start();
    }

    static /* synthetic */ void lambda$onReceive$0(Intent intent, Context context, BroadcastReceiver.PendingResult pendingResult) {
        Uri uriInsert;
        try {
            String strExtractLocation = extractLocation(intent.getByteArrayExtra("data"));
            ContentValues contentValues = new ContentValues();
            contentValues.put(FinderChrome.SORT_DATE, Long.valueOf(System.currentTimeMillis() / 1000));
            contentValues.put("read", (Integer) 0);
            contentValues.put("msg_box", (Integer) 1);
            contentValues.put("sub", strExtractLocation == null ? "MMS received" : "MMS (downloading…)");
            try {
                uriInsert = context.getContentResolver().insert(Telephony.Mms.CONTENT_URI, contentValues);
            } catch (Exception e) {
                uriInsert = null;
            }
            if (strExtractLocation != null) {
                File file = new File(context.getCacheDir(), "mms-" + System.currentTimeMillis() + ".pdu");
                Uri uriFromFile = Uri.fromFile(file);
                Intent intent2 = new Intent(context, (Class<?>) MmsDownloadReceiver.class);
                if (uriInsert != null) {
                    intent2.putExtra("row", uriInsert.toString());
                }
                intent2.putExtra("file", file.getAbsolutePath());
                try {
                    SmsManager.getDefault().downloadMultimediaMessage(context, strExtractLocation, uriFromFile, null, PendingIntent.getBroadcast(context, (int) System.currentTimeMillis(), intent2, 201326592));
                } catch (Exception e2) {
                    MessageNotifier.notifySms(context, "MMS", "MMS download refused by carrier: " + e2.getMessage());
                }
            }
            MessageNotifier.notifySms(context, "MMS", "New picture/group message");
            pendingResult.finish();
        } catch (Throwable th) {
            pendingResult.finish();
            throw th;
        }
    }

    static String extractLocation(byte[] bArr) {
        String str;
        int iIndexOf;
        if (bArr == null || (iIndexOf = (str = new String(bArr, StandardCharsets.ISO_8859_1)).indexOf("http")) < 0) {
            return null;
        }
        int i = iIndexOf;
        while (i < str.length() && str.charAt(i) > ' ' && str.charAt(i) < 127) {
            i++;
        }
        return str.substring(iIndexOf, i);
    }
}
