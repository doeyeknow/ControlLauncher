/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public final class PrivilegedHelperClient {
    private static volatile int autoFailures;
    private static volatile long autoLastAttemptAt;
    private static volatile long autoNextRetryAt;
    private static volatile IBinder binder;
    private static volatile int helperUid = -1;
    private static volatile int helperPid = -1;
    private static volatile int helperVersion = 0;
    private static volatile String lastStartError = "";
    private static volatile String providerNote = "";
    private static volatile boolean binderArrived = false;
    private static volatile int lastPingCode = PKIFailureInfo.systemUnavail;
    private static final IBinder.DeathRecipient DEATH = new IBinder.DeathRecipient() { // from class: app.control.launcher.PrivilegedHelperClient$$ExternalSyntheticLambda0
        @Override // android.os.IBinder.DeathRecipient
        public final void binderDied() {
            PrivilegedHelperClient.lambda$static$0();
        }
    };
    private static final AtomicBoolean autoInFlight = new AtomicBoolean();
    private static volatile String autoNote = "";

    public static Result shellContent(String str) {
        return call(20, str, (String) null, -1);
    }

    public static final class Result {
        public final String message;
        public final boolean ok;

        Result(boolean z, String str) {
            this.ok = z;
            this.message = str == null ? "" : str;
        }
    }

    static void onProviderNote(String str) {
        if (str == null) {
            str = "";
        }
        providerNote = str;
    }

    static /* synthetic */ void lambda$static$0() {
        binder = null;
        helperUid = -1;
        helperPid = -1;
        helperVersion = 0;
        autoFailures = 0;
        autoNextRetryAt = 0L;
    }

    public static void ensureAutoStarted(Context context, final String str, boolean z, final Runnable runnable) {
        Throwable th = null; // M1: jadx dropped catch-variable declaration
        if (context == null) {
            return;
        }
        final Context applicationContext = context.getApplicationContext();
        if (BridgeWatchdogService.deepViewOn(applicationContext)) {
            if (helperRunning() || ShizukuTransport.isBound()) {
                autoFailures = 0;
                autoNextRetryAt = 0L;
                return;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            if ((jCurrentTimeMillis >= autoNextRetryAt || (z && jCurrentTimeMillis - autoLastAttemptAt >= 60000)) && autoInFlight.compareAndSet(false, true)) {
                autoLastAttemptAt = jCurrentTimeMillis;
                new Thread(new Runnable() { // from class: app.control.launcher.PrivilegedHelperClient$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        PrivilegedHelperClient.lambda$ensureAutoStarted$1(applicationContext, str, runnable);
                    }
                }, "helper-auto-start").start();
            }
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v0 */
    /* JADX WARN: Type inference failed for: r2v1 */
    /* JADX WARN: Type inference failed for: r2v2 */
    /* JADX WARN: Type inference failed for: r2v20, types: [app.control.launcher.BridgeGate$State] */
    /* JADX WARN: Type inference failed for: r2v21 */
    /* JADX WARN: Type inference failed for: r2v23 */
    /* JADX WARN: Type inference failed for: r2v29 */
    /* JADX WARN: Type inference failed for: r2v30, types: [boolean] */
    /* JADX WARN: Type inference failed for: r2v31 */
    /* JADX WARN: Type inference failed for: r2v32 */
    /* JADX WARN: Type inference failed for: r2v33 */
    /* JADX WARN: Type inference failed for: r2v34 */
    /* JADX WARN: Type inference failed for: r2v35 */
    static /* synthetic */ void lambda$ensureAutoStarted$1(Context context, String str, Runnable runnable) {
        boolean ok = false;
        String str3;
        try {
            if (PowerSaver.isActive(context)) {
                str3 = "skipped — extreme power saver is on; the helper starts when it exits";
            } else {
                ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(context);
                BridgeGate.State stateClassify = BridgeGate.classify(responsePing.ok, responsePing.bridgeVersion);
                if (stateClassify != BridgeGate.State.CURRENT) {
                    BridgeWatchdogService.kick(context);
                    if (ShizukuTransport.ready()) {
                        Result resultEnsureBound = ShizukuTransport.ensureBound(context);
                        ok = resultEnsureBound.ok;
                        str3 = ok ? "bridge down — Shizuku fallback bound automatically"
                                : "bridge down and Shizuku fallback failed: " + resultEnsureBound.message;
                    } else {
                        str3 = "bridge " + (stateClassify == BridgeGate.State.STALE ? "running old code" : "down")
                                + " — watchdog restarting it; the helper starts once it answers";
                    }
                } else {
                    Result resultStartHelper = BridgeControl.startHelper(context, str);
                    ok = resultStartHelper.ok;
                    str3 = ok ? "started automatically (" + str + ")" : resultStartHelper.message;
                }
            }
        } catch (Throwable th) {
            ok = false;
            str3 = "auto-start threw " + th.getClass().getSimpleName()
                    + (th.getMessage() != null ? ": " + th.getMessage() : "");
        }
        autoNote = str3;
        if (ok) {
            autoFailures = 0;
            autoNextRetryAt = 0L;
        } else {
            autoFailures++;
            autoNextRetryAt = System.currentTimeMillis() + Math.min(WatchdogPolicy.PING_INTERVAL_MS, 30000 << Math.min(autoFailures - 1, 3));
        }
        try {
            Prefs.get(context).edit().putLong(Prefs.KEY_HELPER_AUTO_AT, autoLastAttemptAt).putString(Prefs.KEY_HELPER_AUTO_NOTE, str3).apply();
        } catch (Exception e) {
        }
        OwnLog.log(context, "Privileged helper", "Auto-start (" + str + "): " + str3);
        autoInFlight.set(false);
        if (runnable != null) {
            try {
                runnable.run();
            } catch (Exception e2) {
            }
        }
    }

    private static String autoStartLine(Context context) {
        long j = autoLastAttemptAt;
        String string = autoNote;
        String str = "";
        if (j == 0 && context != null) {
            try {
                j = Prefs.get(context).getLong(Prefs.KEY_HELPER_AUTO_AT, 0L);
                string = Prefs.get(context).getString(Prefs.KEY_HELPER_AUTO_NOTE, "");
            } catch (Exception e) {
            }
        }
        if (j == 0) {
            return "";
        }
        String str2 = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(j));
        if (string != null && !string.isEmpty()) {
            str = ": " + string;
        }
        String str3 = " Auto-start last tried " + str2 + str;
        long jCurrentTimeMillis = autoNextRetryAt - System.currentTimeMillis();
        if (jCurrentTimeMillis > 0) {
            return str3 + " Next automatic retry in ~" + Math.max(1L, jCurrentTimeMillis / 1000) + "s (opening Deep view retries sooner).";
        }
        return str3;
    }

    private PrivilegedHelperClient() {
    }

    static void onBinderReceived(IBinder iBinder, Bundle bundle) {
        if (iBinder == null) {
            return;
        }
        IBinder iBinder2 = binder;
        if (iBinder2 != null && iBinder2 != iBinder) {
            try {
                iBinder2.unlinkToDeath(DEATH, 0);
            } catch (Exception e) {
            }
        }
        binder = iBinder;
        binderArrived = true;
        if (bundle != null) {
            helperUid = bundle.getInt("uid", -1);
            helperPid = bundle.getInt("pid", -1);
            helperVersion = bundle.getInt("version", 0);
        }
        try {
            iBinder.linkToDeath(DEATH, 0);
        } catch (Exception e2) {
            binder = null;
        }
    }

    public static boolean isRunning() {
        return helperRunning() || ShizukuTransport.isBound();
    }

    public static boolean helperRunning() {
        IBinder iBinder = binder;
        if (iBinder == null || !iBinder.isBinderAlive()) {
            return false;
        }
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        try {
            parcelObtain.writeInterfaceToken(PrivilegedHelperMain.DESCRIPTOR);
            if (!iBinder.transact(1, parcelObtain, parcelObtain2, 0)) {
                return false;
            }
            int i = parcelObtain2.readInt();
            lastPingCode = i;
            if (i != 0) {
                return false;
            }
            helperUid = parcelObtain2.readInt();
            helperPid = parcelObtain2.readInt();
            helperVersion = parcelObtain2.readInt();
            return helperVersion >= 2;
        } catch (Exception e) {
            return false;
        } finally {
            parcelObtain.recycle();
            parcelObtain2.recycle();
        }
    }

    public static String statusLine(Context context) {
        if (helperRunning()) {
            return "Running as shell UID " + helperUid + " (PID " + helperPid + ") — activity starts go through the helper. Starts automatically on boot, unlock, and foreground.";
        }
        if (ShizukuTransport.isBound()) {
            return ShizukuTransport.statusLine() + autoStartLine(context);
        }
        if (autoInFlight.get()) {
            return "Starting automatically…";
        }
        String str = "";
        if (!lastStartError.isEmpty()) {
            String str2 = lastStartError;
            if (!providerNote.isEmpty()) {
                str = " (" + providerNote + ")";
            }
            return "Not running — last start failed: " + str2 + str + autoStartLine(context);
        }
        if (!providerNote.isEmpty()) {
            str = " (" + providerNote + ")";
        }
        return "Not running — starts automatically when the bridge is up; tap to start it now" + str + autoStartLine(context);
    }

    public static Result start(Context context) {
        String str;
        String str2;
        if (helperRunning()) {
            return new Result(true, "Privileged helper already running as shell UID " + helperUid + ".");
        }
        stopHeld();
        ShellBridgeClient.Response responseStartHelper = ShellBridgeClient.startHelper(context);
        if (!responseStartHelper.ok) {
            lastStartError = responseStartHelper.error;
            return shizukuFallback(context, "The bridge could not start the helper: " + responseStartHelper.error + " (the helper needs the bridge — Deep view — to start; it also stops at every reboot).");
        }
        long jCurrentTimeMillis = System.currentTimeMillis() + ((long) (ShizukuTransport.ready() ? CardDetails.MAX_AVATAR_BYTES : 12000));
        while (true) {
            str = "";
            if (System.currentTimeMillis() >= jCurrentTimeMillis) {
                break;
            }
            if (helperRunning()) {
                lastStartError = "";
                autoFailures = 0;
                autoNextRetryAt = 0L;
                return new Result(true, "Privileged helper running as shell UID " + helperUid + " (PID " + helperPid + ").");
            }
            try {
                Thread.sleep(300L);
            } catch (InterruptedException e) {
            }
        }
        if (!binderArrived || binder == null) {
            str2 = "its binder never arrived";
        } else {
            str2 = "its binder arrived, but PING was refused (code " + lastPingCode + " — the helper expected a different app uid)";
        }
        try {
            ShellBridgeClient.Response responseLogs = ShellBridgeClient.logs(context, "ControlHelper", 6);
            if (responseLogs.ok && responseLogs.text != null && !responseLogs.text.trim().isEmpty()) {
                String[] strArrSplit = responseLogs.text.trim().split(StringUtils.LF);
                str = " Helper log: " + strArrSplit[strArrSplit.length - 1].trim();
            }
        } catch (Exception e2) {
        }
        lastStartError = "started, but " + str2 + "." + str;
        return shizukuFallback(context, "The bridge started the helper, but " + str2 + "." + str + " Check Deep view, then try again.");
    }

    private static Result shizukuFallback(Context context, String str) {
        Result resultEnsureBound = ShizukuTransport.ensureBound(context);
        if (resultEnsureBound.ok) {
            return new Result(true, str + " Fell back to Shizuku automatically: " + resultEnsureBound.message);
        }
        return new Result(false, str + " Shizuku fallback unavailable: " + resultEnsureBound.message);
    }

    public static void stopHeld() {
        IBinder iBinder = binder;
        binder = null;
        if (iBinder == null) {
            return;
        }
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        try {
            parcelObtain.writeInterfaceToken(PrivilegedHelperMain.DESCRIPTOR);
            iBinder.transact(3, parcelObtain, parcelObtain2, 0);
        } catch (Exception e) {
        } finally {
            parcelObtain.recycle();
            parcelObtain2.recycle();
        }
        try {
            iBinder.unlinkToDeath(DEATH, 0);
        } catch (Exception e2) {
        }
    }

    public static Result startActivity(String str, String str2) {
        return call(2, str, str2, -1);
    }

    public static Result startActivityRunAs(String str, String str2) {
        return call(10, str, str2, -1);
    }

    public static Result moveTaskToFront(String str, String str2) {
        return call(11, str, str2, -1);
    }

    public static Result moveTaskToBack(String str) {
        return call(12, str, (String) null, -1);
    }

    public static Result forceStop(String str) {
        return call(4, str, (String) null, -1);
    }

    /** 3.338: remove this package's recent
     *  tasks via shell helper, verified by
     *  re-reading getRecentTasks. */
    public static Result removeTasks338(String str) {
        return call(19, str, (String) null, -1);
    }

    public static Result setPackageEnabled(String str, boolean z) {
        return call(5, str, (String) null, z ? 1 : 0);
    }

    public static Result setComponentEnabled(String str, String str2, boolean z) {
        return call(6, str, str2, z ? 1 : 0);
    }

    public static Result dbProbe(String str) {
        return call(7, str, (String) null, -1);
    }

    public static Result dbCopy(String str, String str2, String str3) {
        return call(8, str, str2, str3);
    }

    public static Result runAsList(String str, String str2) {
        return call(13, str, str2, -1);
    }

    public static Result runAsRead(String str, String str2) {
        return call(14, str, str2, -1);
    }

    public static Result runAsWrite(String str, String str2, String str3) {
        return call(15, str, str2, str3);
    }

    public static Result runAsExec(String str, String str2) {
        return call(16, str, str2, -1);
    }

    public static Result amProfile(String str, boolean z) {
        return call(17, str, (String) null, z ? 1 : 0);
    }

    public static Result procNet() {
        return call(18, (String) null, (String) null, -1);
    }

    public static Result setDeviceOwnerViaSetupState() {
        return call(9, (String) null, (String) null, -1);
    }

    private static Result call(int i, String str, String str2, int i2) {
        return call(i, str, str2, i2, null);
    }

    private static Result call(int i, String str, String str2, String str3) {
        return call(i, str, str2, -1, str3);
    }

    private static Result call(int i, String str, String str2, int i2, String str3) {
        String str4;
        IBinder iBinder = binder;
        if (iBinder == null || !iBinder.isBinderAlive()) {
            if (!ShizukuTransport.ready() || !ShizukuTransport.ensureBound().ok) {
                return new Result(false, "Privileged helper is not running" + (ShizukuTransport.serverRunning() ? " and Shizuku fallback is not granted." : " and Shizuku is not running."));
            }
            Result resultCall = ShizukuTransport.call(i, str, str2, i2, str3);
            return new Result(resultCall.ok, resultCall.message + " (via Shizuku fallback)");
        }
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        try {
            parcelObtain.writeInterfaceToken(PrivilegedHelperMain.DESCRIPTOR);
            parcelObtain.writeString(str);
            if (str2 != null) {
                parcelObtain.writeString(str2);
            }
            if (str3 != null) {
                parcelObtain.writeString(str3);
            }
            if (i2 >= 0) {
                parcelObtain.writeInt(i2);
            }
            if (!iBinder.transact(i, parcelObtain, parcelObtain2, 0)) {
                return new Result(false, "The helper did not answer the call.");
            }
            int i3 = parcelObtain2.readInt();
            String string = parcelObtain2.readString();
            boolean z = i3 >= 0;
            if (string == null || string.isEmpty()) {
                string = "Helper result " + i3;
            }
            return new Result(z, string);
        } catch (Exception e) {
            String simpleName = e.getClass().getSimpleName();
            if (e.getMessage() != null) {
                str4 = ": " + e.getMessage();
            } else {
                str4 = "";
            }
            return new Result(false, "Helper call failed: " + simpleName + str4);
        } finally {
            parcelObtain.recycle();
            parcelObtain2.recycle();
        }
    }
}
