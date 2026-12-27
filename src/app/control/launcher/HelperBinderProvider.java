/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;

public class HelperBinderProvider extends ContentProvider {
    private static final int SHELL_UID = 2000;

    @Override // android.content.ContentProvider
    public boolean onCreate() {
        Context context = getContext();
        IntegrityGuard.check(context);
        CrashGuard.install(context);
        StartupGuard.breadcrumb(context, "provider-helperbinder-3.172");
        return true;
    }

    @Override // android.content.ContentProvider
    public Bundle call(String str, String str2, Bundle bundle) {
        String str3;
        Bundle bundle2 = new Bundle();
        int callingUid = Binder.getCallingUid();
        if (!"sendBinder".equals(str)) {
            str3 = "unknown method \"" + str + "\"";
        } else if (callingUid != 2000) {
            str3 = "caller uid " + callingUid + " is not shell (2000)";
        } else if (bundle != null) {
            str3 = null;
        } else {
            str3 = "no extras";
        }
        IBinder binder = str3 == null ? bundle.getBinder("binder") : null;
        if (str3 == null && binder == null) {
            str3 = "extras carried no binder";
        }
        if (str3 != null) {
            PrivilegedHelperClient.onProviderNote("provider rejected hand-off: " + str3);
            bundle2.putBoolean("ok", false);
            bundle2.putString("reason", str3);
            return bundle2;
        }
        PrivilegedHelperClient.onProviderNote("provider accepted binder from uid " + callingUid);
        PrivilegedHelperClient.onBinderReceived(binder, bundle);
        bundle2.putBoolean("ok", true);
        return bundle2;
    }

    @Override // android.content.ContentProvider
    public Cursor query(Uri uri, String[] strArr, String str, String[] strArr2, String str2) {
        return null;
    }

    @Override // android.content.ContentProvider
    public String getType(Uri uri) {
        return null;
    }

    @Override // android.content.ContentProvider
    public Uri insert(Uri uri, ContentValues contentValues) {
        return null;
    }

    @Override // android.content.ContentProvider
    public int delete(Uri uri, String str, String[] strArr) {
        return 0;
    }

    @Override // android.content.ContentProvider
    public int update(Uri uri, ContentValues contentValues, String str, String[] strArr) {
        return 0;
    }
}
