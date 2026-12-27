/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ResidentWatchdogReceiver extends BroadcastReceiver {

    // M2 reconstruction from the jadx pseudo-smali in the M1 tree,
    // cross-checked against dexdump of dex294/classes.dex.
    // NOTE: 3.294 dex has a literal return-void at offset 0x0000
    // (no line info) ahead of this body, i.e. the shipped receiver
    // is disabled and the body below is dead in 3.294. Restoring
    // it would be a behavior change vs 3.294 parity, so M2 keeps
    // it disabled (below) pending Tim's decision; see m2-notes-A.md.
    @Override
    public void onReceive(Context context, Intent intent) {
        // M2 PARITY: 3.294 dex begins this method with a literal
        // return-void (offset 0x0000, no line info); the shipped
        // receiver is disabled. Source parity keeps it disabled.
        // The reconstructed body is preserved below, unused, pending
        // Tim's decision whether the disable was intentional.
        // Re-enabling = call onReceiveBodyDisabledIn3294(context, intent).
        return;
    }

    @SuppressWarnings("unused")
    private static void onReceiveBodyDisabledIn3294(Context context, Intent intent) {
        if (context == null) {
            return;
        }
        Context app = context.getApplicationContext();
        if (!ResidentService.enabled(app)) {
            return;
        }
        ResidentService.reconcile(app);
        try {
            WakeService.reconcile(app);
        } catch (Throwable ignored) {
        }
    }
}
