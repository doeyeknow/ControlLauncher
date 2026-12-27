/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;

public class FingerprintEnrollActivity extends Activity {
    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (!DisplayLockActivity.launchEnrollmentNow(this)) {
            Toast.makeText(this, "Open Settings → Biometrics and security → Fingerprints.", 1).show();
        }
        finish();
    }
}
