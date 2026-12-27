package app.control.inject;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

/**
 * Auto-init hook for the ad bypass (3.270): providers run before
 * Application.onCreate, so a persisted ads_bypass re-arms on
 * every app start without another command. Exported=false;
 * serves no data.
 */
public final class AdBypassProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        // 3.277 (Tim: converted apps will not open):
        // providers instantiate in EVERY process before
        // Application.onCreate. Arming there (prefs,
        // lifecycle callbacks, sweeps) in secondary
        // processes and before app init can kill the
        // converted app at launch. Main process only,
        // deferred until after Application.onCreate.
        try {
            final android.content.Context ctx = getContext();
            if (ctx == null) return true;
            String process = android.app.Application
                    .getProcessName();
            if (process != null && !process.equals(
                    ctx.getPackageName())) {
                return true;
            }
            new android.os.Handler(
                    android.os.Looper.getMainLooper())
                    .postDelayed(new Runnable() {
                        @Override public void run() {
                            try {
                                if (AdBypass.enabled(ctx))
                                    AdBypass.arm(ctx);
                            } catch (Throwable ignored) {
                            }
                        }
                    }, 1500L);
        } catch (Throwable ignored) {
        }
        return true;
    }

    @Override public Cursor query(Uri uri, String[] projection,
            String selection, String[] selectionArgs, String sort) {
        return null;
    }

    @Override public String getType(Uri uri) { return null; }

    @Override public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override public int delete(Uri uri, String selection,
            String[] selectionArgs) {
        return 0;
    }

    @Override public int update(Uri uri, ContentValues values,
            String selection, String[] selectionArgs) {
        return 0;
    }
}
