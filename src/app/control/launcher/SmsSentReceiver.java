/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SmsSentReceiver extends BroadcastReceiver {
    public static final String ACTION = "app.control.launcher.SMS_REPLY_SENT";
    public static final String EXTRA_ID = "reply_id";

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        long longExtra = intent.getLongExtra(EXTRA_ID, 0L);
        if (longExtra == 0) {
            return;
        }
        int resultCode = getResultCode();
        if (resultCode == -1) {
            SentReplies.partResult(context, longExtra, true, "");
        } else {
            SentReplies.partResult(context, longExtra, false, describe(resultCode));
        }
    }

    static String describe(int i) {
        switch (i) {
            case 2:
                return "Phone radio is off (airplane mode?)";
            case 3:
                return "The phone rejected the message format";
            case 4:
                return "No mobile service";
            case 5:
                return "Too many texts sent in a short time";
            case 6:
                return "Blocked by fixed-dialing restrictions";
            case 101:
                return "The network refused the text";
            default:
                return "Send failed (code " + i + ")";
        }
    }
}
