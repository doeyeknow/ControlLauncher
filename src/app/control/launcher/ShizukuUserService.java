/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;

public final class ShizukuUserService extends PrivilegedHelperMain.HelperBinder {
    public ShizukuUserService() {
    }

    public ShizukuUserService(Context context) {
    }

    public void destroy() {
        PrivilegedHelperMain.diag("Shizuku user service destroy() called");
        System.exit(0);
    }
}
