/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {

    // M2 reconstruction from the jadx pseudo-smali in the M1 tree,
    // cross-checked against dexdump of dex294/classes.dex and the
    // 1.44 original (same guards, same deep-view start, same
    // subscription/overlay reconciles; the rest is 3.x additions).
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
        if (context == null || intent == null) {
            return;
        }
        if (!"android.intent.action.BOOT_COMPLETED".equals(intent.getAction())) {
            return;
        }
        Context app = context.getApplicationContext();
        AdbWifiBoot.onBoot(app);
        if (!Prefs.get(app).getBoolean("firstrun_done", false)) {
            SetupEnableAll.autoRunIfOwner(app, "boot, setup unfinished");
        }
        if (BridgeWatchdogService.deepViewOn(app)) {
            try {
                app.startForegroundService(new Intent(app, BridgeWatchdogService.class));
            } catch (Exception ignored) {
                // Refused in this state; the next kick retries.
            }
        }
        PowerSaver.checkBattery(app);
        PowerSuspension.reconcile(app);
        SubscriptionService.reconcile(app);
        WakeService.reconcile(app);
        OverlayRingService.reconcile(app);
        PrivilegedHelperClient.ensureAutoStarted(app, "UI", false, null);
        GripDisplayService.reconcile(app);
        OrientationDisplayService.reconcile(app);
        ModuleDockService.reconcile(app);
        PowerEfficiency.scheduleJob(app);
        HardwarePower.reconcileOnBoot(app);
        ResidentService.reconcile(app);
    }
}
