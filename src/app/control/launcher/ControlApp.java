package app.control.launcher;

import android.app.Application;
import android.content.Context;

/**
 * 3.378: earliest app code in the process.
 * Application.attachBaseContext runs before any
 * content provider, activity, service or receiver,
 * so the integrity gate (debuggable flag / debugger
 * / signer mismatch -> zero-wipe + refuse) fires
 * before anything else can read private data.
 */
public class ControlApp extends Application {
    @Override
    protected void attachBaseContext(Context base) {
        IntegrityGuard.check(base);
        super.attachBaseContext(base);
        Honeypot378.onStartup(this);
    }
}
