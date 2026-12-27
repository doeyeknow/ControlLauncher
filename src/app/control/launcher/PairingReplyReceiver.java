/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

public class PairingReplyReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !"app.control.launcher.PAIRING_CODE".equals(intent.getAction())) {
            return;
        }
        Context applicationContext = context.getApplicationContext();
        Bundle resultsFromIntent = RemoteInput.getResultsFromIntent(intent);
        CharSequence charSequence = resultsFromIntent == null ? null : resultsFromIntent.getCharSequence("pairing_code");
        String strTrim = charSequence == null ? "" : charSequence.toString().trim();
        if (!strTrim.matches("\\d{6}")) {
            PairingNotifier.postResult(applicationContext, false, "That wasn't a 6-digit pairing code.", true);
        } else {
            PairingNotifier.postResult(applicationContext, true, "Pairing… discovering the pairing service.", false);
            AdbStarter.pair(applicationContext, strTrim, new AnonymousClass1(applicationContext));
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.PairingReplyReceiver$1, reason: invalid class name */
    class AnonymousClass1 implements AdbStarter.Callback {
        final /* synthetic */ Context val$app;

        AnonymousClass1(Context context) {
            this.val$app = context;
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onStatus(String str) {
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onDone(boolean z, String str) {
            if (!z) {
                Context context = this.val$app;
                if (str == null || str.isEmpty()) {
                    str = "Pairing failed — the code may have expired.";
                }
                PairingNotifier.postResult(context, false, str, true);
                return;
            }
            final Context context2 = this.val$app;
            new Thread(new Runnable() { // from class: app.control.launcher.PairingReplyReceiver$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    PairingReplyReceiver.AnonymousClass1.lambda$onDone$0(context2);
                }
            }, "pairing-helper-start").start();
        }

        static /* synthetic */ void lambda$onDone$0(Context context) {
            String str;
            PrivilegedHelperClient.Result resultStartHelper = BridgeControl.startHelper(context, BridgeControl.ORIGIN_UI);
            if (resultStartHelper.ok) {
                str = "Privileged helper running; activity starts go through it.";
            } else {
                str = "Helper not started yet: " + resultStartHelper.message;
            }
            PairingNotifier.postResult(context, true, "Paired — the bridge is up. " + str, false);
        }
    }
}
