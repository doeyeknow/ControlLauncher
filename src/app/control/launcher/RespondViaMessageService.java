/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.telephony.SmsManager;

public class RespondViaMessageService extends Service {
    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        String schemeSpecificPart;
        if (intent != null) {
            try {
                Uri data = intent.getData();
                String stringExtra = intent.getStringExtra("android.intent.extra.TEXT");
                if (data != null && stringExtra != null && !stringExtra.isEmpty() && (schemeSpecificPart = data.getSchemeSpecificPart()) != null) {
                    SmsManager.getDefault().sendTextMessage(schemeSpecificPart.split("\\?")[0], null, stringExtra, null, null);
                }
            } catch (Exception e) {
            }
        }
        stopSelf(i2);
        return 2;
    }
}
