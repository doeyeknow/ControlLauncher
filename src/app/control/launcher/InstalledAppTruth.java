/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;
import java.security.MessageDigest;

public final class InstalledAppTruth {
    public final boolean debuggable;
    public final boolean installed;
    public final String signerShort;
    public final String sourceDir;
    public final int uid;
    public final long versionCode;
    public final String versionName;

    private InstalledAppTruth(boolean z, boolean z2, String str, long j, int i, String str2, String str3) {
        this.installed = z;
        this.debuggable = z2;
        this.versionName = str;
        this.versionCode = j;
        this.uid = i;
        this.signerShort = str2;
        this.sourceDir = str3;
    }

    public static InstalledAppTruth of(Context context, String str) {
        int i;
        try {
            PackageManager packageManager = context.getPackageManager();
            if (Build.VERSION.SDK_INT >= 28) {
                i = 134217728;
            } else {
                i = 64;
            }
            PackageInfo packageInfo = packageManager.getPackageInfo(str, i);
            ApplicationInfo applicationInfo = packageInfo.applicationInfo;
            return new InstalledAppTruth(true, (applicationInfo == null || (applicationInfo.flags & 2) == 0) ? false : true, packageInfo.versionName, Build.VERSION.SDK_INT >= 28 ? packageInfo.getLongVersionCode() : packageInfo.versionCode, applicationInfo != null ? applicationInfo.uid : -1, signerShort(packageInfo), applicationInfo != null ? applicationInfo.sourceDir : null);
        } catch (Exception e) {
            return new InstalledAppTruth(false, false, null, -1L, -1, null, null);
        }
    }

    private static String signerShort(PackageInfo packageInfo) {
        Signature signature;
        SigningInfo signingInfo;
        try {
            if (Build.VERSION.SDK_INT >= 28 && (signingInfo = packageInfo.signingInfo) != null && signingInfo.getApkContentsSigners().length > 0) {
                signature = signingInfo.getApkContentsSigners()[0];
            } else {
                signature = null;
            }
            if (signature == null && packageInfo.signatures != null && packageInfo.signatures.length > 0) {
                signature = packageInfo.signatures[0];
            }
            if (signature == null) {
                return null;
            }
            byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8 && i < bArrDigest.length; i++) {
                sb.append(String.format("%02x", Byte.valueOf(bArrDigest[i])));
            }
            return sb.toString() + "…";
        } catch (Throwable th) {
            return null;
        }
    }

    public String line(String str) {
        String str2;
        if (!this.installed) {
            return "Installed copy: " + str + " is NOT installed — run-as cannot work until a debuggable copy is installed.";
        }
        boolean z = this.debuggable;
        String str3 = this.versionName != null ? this.versionName : "?";
        long j = this.versionCode;
        String str4 = this.signerShort != null ? this.signerShort : "?";
        int i = this.uid;
        if (this.debuggable) {
            str2 = " — run-as road is open.";
        } else {
            str2 = " — release copy; run-as refuses until the debuggable build is installed.";
        }
        return "Installed copy (single truth): FLAG_DEBUGGABLE=" + z + " · version " + str3 + " (" + j + ") · signer " + str4 + " · uid " + i + str2;
    }
}
