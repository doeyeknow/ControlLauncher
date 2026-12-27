/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

public class AdminReceiver extends DeviceAdminReceiver {
    @Override // android.app.admin.DeviceAdminReceiver
    public void onProfileProvisioningComplete(Context context, Intent intent) {
        Bundle bundleExtra;
        super.onProfileProvisioningComplete(context, intent);
        SetupEnableAll.autoRunIfOwner(context, "provisioning complete");
        if (intent != null) {
            try {
                bundleExtra = intent.getBundleExtra("android.app.extra.PROVISIONING_ADMIN_EXTRAS_BUNDLE");
            } catch (Exception e) {
                return;
            }
        } else {
            bundleExtra = null;
        }
        if (bundleExtra != null) {
            ProvisioningProfiles.onProvisioned(context, ProvisioningProfiles.fromBundle(bundleExtra));
        }
    }

    @Override // android.app.admin.DeviceAdminReceiver
    public CharSequence onDisableRequested(Context context, Intent intent) {
        return super.onDisableRequested(context, intent);
    }
}
