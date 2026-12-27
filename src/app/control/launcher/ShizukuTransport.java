/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.Parcel;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import rikka.shizuku.Shizuku;

public final class ShizukuTransport {
    private static final int REQUEST_CODE = 7311;
    private static final int USER_SERVICE_VERSION = 318;
    private static volatile IBinder serviceBinder;
    private static volatile int serviceUid = -1;
    private static volatile int servicePid = -1;
    private static volatile String lastError = "";
    private static boolean listenersInstalled = false;

    private ShizukuTransport() {
    }

    public static boolean serverRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean permissionGranted() {
        if (!serverRunning()) {
            return false;
        }
        try {
            return Shizuku.checkSelfPermission() == 0;
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean ready() {
        return permissionGranted();
    }

    public static String statusLine() {
        String str;
        if (isBound()) {
            return "Fallback active — user service running as shell UID " + serviceUid + " (PID " + servicePid + ") via Shizuku";
        }
        if (!serverRunning()) {
            return "Shizuku not running — start it in the Shizuku app and Control can fall back to it automatically";
        }
        if (!permissionGranted()) {
            return "Shizuku running, Control not granted — tap to request; approve in Shizuku";
        }
        if (lastError.isEmpty()) {
            str = "";
        } else {
            str = " (last bind failed: " + lastError + ")";
        }
        return "Shizuku running and granted — automatic fallback if the helper won't start" + str;
    }

    public static String requestPermission() {
        if (!serverRunning()) {
            return "Shizuku isn't running — start it in the Shizuku app first.";
        }
        if (permissionGranted()) {
            return "Control is already granted in Shizuku.";
        }
        installListeners();
        try {
            Shizuku.requestPermission(REQUEST_CODE);
            return "Approve Control in the Shizuku dialog.";
        } catch (Throwable th) {
            return "Shizuku permission request failed: " + th.getClass().getSimpleName();
        }
    }

    private static synchronized void installListeners() {
        if (listenersInstalled) {
            return;
        }
        listenersInstalled = true;
        try {
            Shizuku.addBinderDeadListener(new Shizuku.OnBinderDeadListener() { // from class: app.control.launcher.ShizukuTransport$$ExternalSyntheticLambda0
                public final void onBinderDead() {
                    ShizukuTransport.lambda$installListeners$0();
                }
            });
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ void lambda$installListeners$0() {
        serviceBinder = null;
        serviceUid = -1;
        servicePid = -1;
    }

    public static boolean isBound() {
        IBinder iBinder = serviceBinder;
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
            if (parcelObtain2.readInt() != 0) {
                return false;
            }
            serviceUid = parcelObtain2.readInt();
            servicePid = parcelObtain2.readInt();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            parcelObtain.recycle();
            parcelObtain2.recycle();
        }
    }

    public static PrivilegedHelperClient.Result ensureBound(Context context) {
        return ensureBound();
    }

    public static PrivilegedHelperClient.Result ensureBound() {
        String str = "";
        if (isBound()) {
            return new PrivilegedHelperClient.Result(true, "Shizuku user service already running as shell UID " + serviceUid + ".");
        }
        if (!serverRunning()) {
            lastError = "Shizuku server not running";
            return new PrivilegedHelperClient.Result(false, "Shizuku is not running.");
        }
        try {
            if (Shizuku.isPreV11()) {
                lastError = "Shizuku pre-v11 unsupported";
                return new PrivilegedHelperClient.Result(false, "This Shizuku version is too old (pre-v11); update Shizuku.");
            }
        } catch (Throwable th) {
        }
        if (!permissionGranted()) {
            lastError = "Control not granted in Shizuku";
            return new PrivilegedHelperClient.Result(false, "Control is not granted in Shizuku — approve it in the Shizuku manager (Settings → Deep view → Shizuku fallback requests it).");
        }
        installListeners();
        CountDownLatch countDownLatch = new CountDownLatch(1);
        try {
            Shizuku.bindUserService(new Shizuku.UserServiceArgs(new ComponentName(ProtectedOverride.OWN_PACKAGE, ShizukuUserService.class.getName())).daemon(false).tag("control-privileged").processNameSuffix("shizuku").version(USER_SERVICE_VERSION), new AnonymousClass1(countDownLatch));
            try {
                countDownLatch.await(10L, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
            }
            if (isBound()) {
                lastError = "";
                return new PrivilegedHelperClient.Result(true, "Shizuku user service running as shell UID " + serviceUid + " (PID " + servicePid + ").");
            }
            lastError = "user service binder never arrived";
            return new PrivilegedHelperClient.Result(false, "Shizuku accepted the bind, but the user service binder never arrived.");
        } catch (Throwable th2) {
            String simpleName = th2.getClass().getSimpleName();
            if (th2.getMessage() != null) {
                str = ": " + th2.getMessage();
            }
            lastError = "bind threw " + simpleName + str;
            return new PrivilegedHelperClient.Result(false, "Shizuku bind failed: " + lastError);
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.ShizukuTransport$1, reason: invalid class name */
    static class AnonymousClass1 implements ServiceConnection {
        final /* synthetic */ CountDownLatch val$latch;

        AnonymousClass1(CountDownLatch countDownLatch) {
            this.val$latch = countDownLatch;
        }

        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName componentName, IBinder iBinder) {
            ShizukuTransport.serviceBinder = iBinder;
            try {
                iBinder.linkToDeath(new IBinder.DeathRecipient() { // from class: app.control.launcher.ShizukuTransport$1$$ExternalSyntheticLambda0
                    @Override // android.os.IBinder.DeathRecipient
                    public final void binderDied() {
                        ShizukuTransport.AnonymousClass1.lambda$onServiceConnected$0();
                    }
                }, 0);
            } catch (Exception e) {
            }
            this.val$latch.countDown();
        }

        static /* synthetic */ void lambda$onServiceConnected$0() {
            ShizukuTransport.serviceBinder = null;
            ShizukuTransport.serviceUid = -1;
            ShizukuTransport.servicePid = -1;
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName componentName) {
            ShizukuTransport.serviceBinder = null;
            this.val$latch.countDown();
        }
    }

    static PrivilegedHelperClient.Result call(int i, String str, String str2, int i2, String str3) {
        String str4;
        IBinder iBinder = serviceBinder;
        if (iBinder == null || !iBinder.isBinderAlive()) {
            return new PrivilegedHelperClient.Result(false, "Shizuku user service is not bound.");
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
                return new PrivilegedHelperClient.Result(false, "The Shizuku user service did not answer the call.");
            }
            int i3 = parcelObtain2.readInt();
            String string = parcelObtain2.readString();
            boolean z = i3 >= 0;
            if (string == null || string.isEmpty()) {
                string = "Shizuku user service result " + i3;
            }
            return new PrivilegedHelperClient.Result(z, string);
        } catch (Exception e) {
            String simpleName = e.getClass().getSimpleName();
            if (e.getMessage() != null) {
                str4 = ": " + e.getMessage();
            } else {
                str4 = "";
            }
            return new PrivilegedHelperClient.Result(false, "Shizuku call failed: " + simpleName + str4);
        } finally {
            parcelObtain.recycle();
            parcelObtain2.recycle();
        }
    }
}
