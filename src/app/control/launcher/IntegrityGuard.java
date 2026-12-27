/* M1 provenance: exact-patch-java. Verbatim from patches/src/IntegrityGuard.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.os.Debug;
import java.io.File;
import java.security.MessageDigest;

/**
 * 3.195 (Tim): Control is non-debuggable and
 * certificate-gated. Manifest declares
 * android:debuggable="false"; at earliest startup
 * (content providers + ThemedActivity
 * attachBaseContext) this verifies:
 *  - FLAG_DEBUGGABLE is not set,
 *  - no debugger is connected,
 *  - the signing certificate SHA-256 matches the
 *    release signer (encoded below, not plain text).
 * On a positive tamper signal it wipes Control's
 * private app data (files, caches, shared_prefs,
 * databases, code cache, external app dirs --
 * including any source-like files in app storage)
 * and refuses to run (process killed).
 *
 * Honest ceiling: code inside the installed APK,
 * the APK file itself, and copies/source outside
 * app storage cannot be deleted by the app; a
 * determined attacker can also strip this check.
 * This stops casual debuggable-flag / re-sign
 * tampering from running with Tim's data intact.
 * Unknown cert state (PackageManager failure) does
 * not wipe, so a platform quirk cannot brick a
 * legitimate install; mismatch does.
 */
public final class IntegrityGuard {

    private IntegrityGuard() {
    }

    private static boolean done;

    // Release signer digest, XOR-encoded.
    private static final int[] K = {
        243, 233, 169, 64, 247, 151, 211, 71,
        253, 30, 236, 189, 48, 132, 13, 31,
        92, 229, 190, 83, 193, 103, 115, 72,
        58, 115, 65, 73, 88, 251, 204, 56
    };

    static byte[] expected() {
        byte[] out = new byte[K.length];
        for (int i = 0; i < K.length; i++) {
            out[i] = (byte) (K[i] ^ 0x5a);
        }
        return out;
    }

    private static String s(int[] a) {
        char[] c = new char[a.length];
        for (int i = 0; i < a.length; i++) {
            c[i] = (char) (a[i] ^ 0x3c);
        }
        return new String(c);
    }

    /** Constant-time digest comparison (pure). */
    public static boolean digestMatches(byte[] digest) {
        if (digest == null) return false;
        byte[] want = expected();
        if (digest.length != want.length) return false;
        int diff = 0;
        for (int i = 0; i < want.length; i++) {
            diff |= digest[i] ^ want[i];
        }
        return diff == 0;
    }

    /**
     * Pure verdict. cert: 1 match, 0 unknown,
     * -1 mismatch. Wipe only on positive signals.
     */
    public static boolean shouldWipe(int flags,
            boolean debugger, int cert) {
        if ((flags & ApplicationInfo.FLAG_DEBUGGABLE)
                != 0) {
            return true;
        }
        if (debugger) return true;
        return cert < 0;
    }

    private static int certState(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            String pkg = ctx.getPackageName();
            Signature[] sigs = null;
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(pkg,
                        PackageManager
                                .GET_SIGNING_CERTIFICATES);
                if (pi.signingInfo != null) {
                    sigs = pi.signingInfo
                            .getApkContentsSigners();
                }
            } else {
                @SuppressWarnings("deprecation")
                PackageInfo pi = pm.getPackageInfo(pkg,
                        PackageManager.GET_SIGNATURES);
                sigs = pi.signatures;
            }
            if (sigs == null || sigs.length == 0) {
                return 0;
            }
            MessageDigest md =
                    MessageDigest.getInstance("SHA-256");
            for (Signature sig : sigs) {
                if (sig == null) continue;
                byte[] d = md.digest(sig.toByteArray());
                if (digestMatches(d)) return 1;
            }
            return -1;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static void deleteTree(File f) {
        try {
            if (f == null || !f.exists()) return;
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) deleteTree(k);
            }
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        } catch (Throwable ignored) {
        }
    }

    private static void wipe(Context ctx) {
        try {
            ApplicationInfo ai =
                    ctx.getApplicationInfo();
            if (ai != null && ai.dataDir != null) {
                File[] kids =
                        new File(ai.dataDir).listFiles();
                if (kids != null) {
                    for (File k : kids) deleteTree(k);
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            deleteTree(ctx.getFilesDir());
        } catch (Throwable ignored) {
        }
        try {
            deleteTree(ctx.getCacheDir());
        } catch (Throwable ignored) {
        }
        try {
            deleteTree(ctx.getCodeCacheDir());
        } catch (Throwable ignored) {
        }
        try {
            deleteTree(ctx.getNoBackupFilesDir());
        } catch (Throwable ignored) {
        }
        try {
            deleteTree(ctx.getExternalCacheDir());
        } catch (Throwable ignored) {
        }
        try {
            File[] ext = ctx.getExternalFilesDirs(null);
            if (ext != null) {
                for (File f : ext) deleteTree(f);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Earliest-startup entry; runs once per process. */
    public static void check(Context ctx) {
        if (done || ctx == null) return;
        done = true;
        try {
            int flags = 0;
            try {
                ApplicationInfo ai =
                        ctx.getApplicationInfo();
                if (ai != null) flags = ai.flags;
            } catch (Throwable ignored) {
            }
            boolean debugger = false;
            try {
                debugger = Debug.isDebuggerConnected()
                        || Debug.waitingForDebugger();
            } catch (Throwable ignored) {
            }
            int cert = certState(ctx);
            if (shouldWipe(flags, debugger, cert)) {
                try {
                    StartupGuard.breadcrumb(ctx, s(
                            new int[]{85, 82, 72, 89, 91,
                                    78, 85, 72, 69, 17,
                                    15, 18, 13, 5, 9,
                                    28, 90, 93, 85, 80}));
                } catch (Throwable ignored) {
                }
                wipe(ctx);
                try {
                    android.os.Process.killProcess(
                            android.os.Process.myPid());
                } catch (Throwable ignored) {
                }
                System.exit(1);
            } else {
                try {
                    StartupGuard.breadcrumb(ctx, s(
                            new int[]{85, 82, 72, 89, 91,
                                    78, 85, 72, 69, 17,
                                    15, 18, 13, 5, 9,
                                    28, 83, 87}));
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
            // Never crash-loop a legitimate install
            // on a guard-internal failure.
        }
    }
}
