/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.CharEncoding;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public final class PrivilegedHelperMain {
    public static final String DESCRIPTOR = "app.control.launcher.IPrivilegedHelper";
    public static final String PROVIDER_AUTHORITY = "app.control.launcher.helperbinder";
    public static final int RESULT_CALLER_REFUSED = -100;
    public static final int RESULT_EXCEPTION = -101;
    private static final String STAGE_DIR = "/sdcard/Download/Control Repack";
    public static final int TX_AM_PROFILE = 17;
    public static final int TX_DB_COPY = 8;
    public static final int TX_DB_PROBE = 7;
    public static final int TX_DEVICE_OWNER_SETUP_STATE = 9;
    public static final int TX_FORCE_STOP = 4;
    public static final int TX_MOVE_TASK_BACK = 12;
    public static final int TX_MOVE_TASK_FRONT = 11;
    public static final int TX_PING = 1;
    public static final int TX_PROC_NET = 18;
    public static final int TX_RUN_AS_EXEC = 16;
    public static final int TX_RUN_AS_LIST = 13;
    public static final int TX_RUN_AS_READ = 14;
    public static final int TX_RUN_AS_WRITE = 15;
    public static final int TX_SET_COMPONENT_ENABLED = 6;
    public static final int TX_SET_PACKAGE_ENABLED = 5;
    public static final int TX_START_ACTIVITY = 2;
    public static final int TX_START_ACTIVITY_RUN_AS = 10;
    public static final int TX_STOP = 3;
    public static final int VERSION = 2;
    private static boolean callSignatureLogged;
    private static int expectedAppUid = -1;

    static StartResult shellContent(String str) {
        if (str == null || !ExternalProviders.validShellContentCommand(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid shell content command (only content query/insert/update/delete/call --uri content://... with quoted values).");
        }
        String strRunCapture = runCapture(new String[]{"/system/bin/sh", "-c", str});
        if (!strRunCapture.startsWith("ERR:")) {
            if (strRunCapture.isEmpty()) {
                strRunCapture = "(no output)";
            }
            return new StartResult(0, strRunCapture);
        }
        String strSubstring = strRunCapture.substring(4);
        StringBuilder sbAppend = new StringBuilder().append("shell content refused/failed: ");
        sbAppend.append(strSubstring);
        return new StartResult(RESULT_EXCEPTION, sbAppend.toString());
    }

    private PrivilegedHelperMain() {
    }

    public static void main(String[] strArr) {
        if (strArr.length < 1) {
            System.err.println("Usage: PrivilegedHelperMain <control-app-uid>");
            return;
        }
        try {
            expectedAppUid = Integer.parseInt(strArr[0]);
            Looper.prepareMainLooper();
            HelperBinder helperBinder = new HelperBinder();
            diag("Control privileged helper starting as uid=" + Process.myUid() + " pid=" + Process.myPid() + " for app uid=" + expectedAppUid);
            if (!deliverBinder(helperBinder)) {
                diag("Binder delivery to Control failed; exiting");
            } else {
                diag("Binder delivered to Control");
                Looper.loop();
            }
        } catch (Exception e) {
            System.err.println("Invalid app UID");
        }
    }

    static class HelperBinder extends Binder {
        HelperBinder() {
        }

        @Override // android.os.Binder
        protected boolean onTransact(int i, Parcel parcel, Parcel parcel2, int i2) throws RemoteException {
            if (i == 1598968902) {
                parcel2.writeString(PrivilegedHelperMain.DESCRIPTOR);
                return true;
            }
            if (i == 16777115 || i == 16777114) {
                int callingUid = Binder.getCallingUid();
                if (callingUid != 2000 && (PrivilegedHelperMain.expectedAppUid < 0 || callingUid != PrivilegedHelperMain.expectedAppUid)) {
                    return false;
                }
                PrivilegedHelperMain.diag("destroy transaction " + i + " from uid " + callingUid + "; exiting");
                new Thread(new Runnable() { // from class: app.control.launcher.PrivilegedHelperMain$HelperBinder$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        PrivilegedHelperMain.HelperBinder.lambda$onTransact$0();
                    }
                }, "helper-destroy").start();
                return true;
            }
            parcel.enforceInterface(PrivilegedHelperMain.DESCRIPTOR);
            if (PrivilegedHelperMain.expectedAppUid < 0) {
                PrivilegedHelperMain.expectedAppUid = PrivilegedHelperMain.resolveControlUid();
            }
            int callingUid2 = Binder.getCallingUid();
            if (callingUid2 != PrivilegedHelperMain.expectedAppUid) {
                parcel2.writeInt(-100);
                parcel2.writeString("Refused: caller uid " + callingUid2 + " is not Control (uid " + PrivilegedHelperMain.expectedAppUid + ").");
                return true;
            }
            switch (i) {
                case 1:
                    parcel2.writeInt(0);
                    parcel2.writeInt(Process.myUid());
                    parcel2.writeInt(Process.myPid());
                    parcel2.writeInt(2);
                    return true;
                case 2:
                    StartResult startResultStartActivity = PrivilegedHelperMain.startActivity(parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultStartActivity.code);
                    parcel2.writeString(startResultStartActivity.message);
                    return true;
                case 3:
                    parcel2.writeInt(0);
                    parcel2.writeString("Helper stopping.");
                    new Thread(new Runnable() { // from class: app.control.launcher.PrivilegedHelperMain$HelperBinder$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            PrivilegedHelperMain.HelperBinder.lambda$onTransact$1();
                        }
                    }, "helper-stop").start();
                    return true;
                case 4:
                    StartResult startResultForceStop = PrivilegedHelperMain.forceStop(parcel.readString());
                    parcel2.writeInt(startResultForceStop.code);
                    parcel2.writeString(startResultForceStop.message);
                    return true;
                case 5:
                    StartResult packageEnabled = PrivilegedHelperMain.setPackageEnabled(parcel.readString(), parcel.readInt() != 0);
                    parcel2.writeInt(packageEnabled.code);
                    parcel2.writeString(packageEnabled.message);
                    return true;
                case 6:
                    StartResult componentEnabled = PrivilegedHelperMain.setComponentEnabled(parcel.readString(), parcel.readString(), parcel.readInt() != 0);
                    parcel2.writeInt(componentEnabled.code);
                    parcel2.writeString(componentEnabled.message);
                    return true;
                case 7:
                    StartResult startResultDbProbe = PrivilegedHelperMain.dbProbe(parcel.readString());
                    parcel2.writeInt(startResultDbProbe.code);
                    parcel2.writeString(startResultDbProbe.message);
                    return true;
                case 8:
                    StartResult startResultDbCopy = PrivilegedHelperMain.dbCopy(parcel.readString(), parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultDbCopy.code);
                    parcel2.writeString(startResultDbCopy.message);
                    return true;
                case 9:
                    StartResult deviceOwnerViaSetupState = PrivilegedHelperMain.setDeviceOwnerViaSetupState();
                    parcel2.writeInt(deviceOwnerViaSetupState.code);
                    parcel2.writeString(deviceOwnerViaSetupState.message);
                    return true;
                case 10:
                    StartResult startResultStartActivityRunAs = PrivilegedHelperMain.startActivityRunAs(parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultStartActivityRunAs.code);
                    parcel2.writeString(startResultStartActivityRunAs.message);
                    return true;
                case 11:
                    StartResult startResultMoveTaskToFront = PrivilegedHelperMain.moveTaskToFront(parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultMoveTaskToFront.code);
                    parcel2.writeString(startResultMoveTaskToFront.message);
                    return true;
                case 12:
                    StartResult startResultMoveTaskToBack = PrivilegedHelperMain.moveTaskToBack(parcel.readString());
                    parcel2.writeInt(startResultMoveTaskToBack.code);
                    parcel2.writeString(startResultMoveTaskToBack.message);
                    return true;
                case 13:
                    StartResult startResultRunAsList = PrivilegedHelperMain.runAsList(parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultRunAsList.code);
                    parcel2.writeString(startResultRunAsList.message);
                    return true;
                case 14:
                    StartResult startResultRunAsRead = PrivilegedHelperMain.runAsRead(parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultRunAsRead.code);
                    parcel2.writeString(startResultRunAsRead.message);
                    return true;
                case 15:
                    StartResult startResultRunAsWrite = PrivilegedHelperMain.runAsWrite(parcel.readString(), parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultRunAsWrite.code);
                    parcel2.writeString(startResultRunAsWrite.message);
                    return true;
                case 16:
                    StartResult startResultRunAsExec = PrivilegedHelperMain.runAsExec(parcel.readString(), parcel.readString());
                    parcel2.writeInt(startResultRunAsExec.code);
                    parcel2.writeString(startResultRunAsExec.message);
                    return true;
                case 17:
                    StartResult startResultAmProfile = PrivilegedHelperMain.amProfile(parcel.readString(), parcel.readInt() != 0);
                    parcel2.writeInt(startResultAmProfile.code);
                    parcel2.writeString(startResultAmProfile.message);
                    return true;
                case 18:
                    StartResult startResultProcNet = PrivilegedHelperMain.procNet();
                    parcel2.writeInt(startResultProcNet.code);
                    parcel2.writeString(startResultProcNet.message);
                    return true;
                case 19:
                    StartResult startResultShellContent = PrivilegedHelperMain.shellContent(parcel.readString());
                    parcel2.writeInt(startResultShellContent.code);
                    parcel2.writeString(startResultShellContent.message);
                    return true;
                case 20:
                    StartResult startResultRemoveTasks = PrivilegedHelperMain.removeTasks338(parcel.readString());
                    parcel2.writeInt(startResultRemoveTasks.code);
                    parcel2.writeString(startResultRemoveTasks.message);
                    return true;
                default:
                    return super.onTransact(i, parcel, parcel2, i2);
            }
        }

        static /* synthetic */ void lambda$onTransact$0() {
            try {
                Thread.sleep(100L);
            } catch (InterruptedException e) {
            }
            System.exit(0);
        }

        static /* synthetic */ void lambda$onTransact$1() {
            try {
                Thread.sleep(250L);
            } catch (InterruptedException e) {
            }
            Process.killProcess(Process.myPid());
        }
    }

    static int resolveControlUid() {
        Method method;
        try {
            Object objPackageManager = packageManager();
            Method[] methods = objPackageManager.getClass().getMethods();
            int length = methods.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    method = null;
                    break;
                }
                method = methods[i];
                if ("getPackageUid".equals(method.getName())) {
                    break;
                }
                i++;
            }
            if (method == null) {
                return -1;
            }
            Class<?>[] parameterTypes = method.getParameterTypes();
            Object[] objArr = new Object[parameterTypes.length];
            for (int i2 = 0; i2 < parameterTypes.length; i2++) {
                if (parameterTypes[i2] == String.class) {
                    objArr[i2] = ProtectedOverride.OWN_PACKAGE;
                } else if (parameterTypes[i2] == Integer.TYPE || parameterTypes[i2] == Long.TYPE) {
                    objArr[i2] = parameterTypes[i2] == Long.TYPE ? 0L : 0;
                } else {
                    objArr[i2] = null;
                }
            }
            Object objInvoke = method.invoke(objPackageManager, objArr);
            if (objInvoke instanceof Integer) {
                return ((Integer) objInvoke).intValue();
            }
            return -1;
        } catch (Exception e) {
            diag("resolveControlUid failed: " + describe(e));
            return -1;
        }
    }

    static final class StartResult {
        final int code;
        final String message;

        StartResult(int i, String str) {
            this.code = i;
            this.message = str;
        }

        boolean ok() {
            return this.code >= 0;
        }
    }

    static StartResult startActivity(String str, String str2) {
        String str3 = "";
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        String strResolveClassName = BridgeOps.resolveClassName(str, str2);
        if (!BridgeOps.validClassName(strResolveClassName)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid activity class name.");
        }
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(str, strResolveClassName));
        intent.addFlags(268435456);
        try {
            Object objActivityManager = activityManager();
            Method methodFindStartActivityAsUser = findStartActivityAsUser(objActivityManager.getClass());
            if (methodFindStartActivityAsUser == null) {
                return new StartResult(RESULT_EXCEPTION, "IActivityManager.startActivityAsUser not found on this Android build.");
            }
            Object objInvoke = methodFindStartActivityAsUser.invoke(objActivityManager, fillStartArgs(methodFindStartActivityAsUser, intent));
            int iIntValue = objInvoke instanceof Integer ? ((Integer) objInvoke).intValue() : -1;
            if (iIntValue < 0) {
                return new StartResult(iIntValue, describeStartCode(iIntValue) + " (" + str + SharePayload.PAGE_PATH + strResolveClassName + ")");
            }
            return new StartResult(iIntValue, describeStartCode(iIntValue) + " (" + str + SharePayload.PAGE_PATH + strResolveClassName + ")");
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            Throwable cause2 = e;
            if (cause != null) {
                cause2 = e.getCause();
            }
            String simpleName = cause2.getClass().getSimpleName();
            if (cause2.getMessage() != null) {
                str3 = ": " + cause2.getMessage();
            }
            return new StartResult(RESULT_EXCEPTION, "startActivityAsUser threw " + simpleName + str3);
        } catch (Exception e2) {
            String simpleName2 = e2.getClass().getSimpleName();
            if (e2.getMessage() != null) {
                str3 = ": " + e2.getMessage();
            }
            return new StartResult(RESULT_EXCEPTION, "Helper start failed: " + simpleName2 + str3);
        }
    }

    static StartResult startActivityRunAs(String str, String str2) {
        String str3;
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        String strResolveClassName = BridgeOps.resolveClassName(str, str2);
        if (!BridgeOps.validClassName(strResolveClassName)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid activity class name.");
        }
        try {
            final java.lang.Process processStart = new ProcessBuilder("/system/bin/run-as", str, "/system/bin/am", "start", "-n", str + SharePayload.PAGE_PATH + strResolveClassName).redirectErrorStream(true).start();
            final StringBuilder sb = new StringBuilder();
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.PrivilegedHelperMain$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    PrivilegedHelperMain.lambda$startActivityRunAs$0(processStart, sb);
                }
            }, "run-as-reader");
            thread.setDaemon(true);
            thread.start();
            final int[] iArr = {-999};
            Thread thread2 = new Thread(new Runnable() { // from class: app.control.launcher.PrivilegedHelperMain$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    PrivilegedHelperMain.lambda$startActivityRunAs$1(iArr, processStart);
                }
            }, "run-as-waiter");
            thread2.setDaemon(true);
            thread2.start();
            thread2.join(12000L);
            if (thread2.isAlive()) {
                processStart.destroy();
                return new StartResult(RESULT_EXCEPTION, "run-as timed out after 12s. Output: " + sb.toString().trim());
            }
            thread.join(1000L);
            String strTrim = sb.toString().trim();
            BridgeOps.Outcome outcomeVerifyAmStart = BridgeOps.verifyAmStart(strTrim, iArr[0]);
            int i = outcomeVerifyAmStart.ok ? 0 : -101;
            String str4 = outcomeVerifyAmStart.ok ? "Started via run-as (app's own uid): " : "run-as refused: ";
            if (strTrim.isEmpty()) {
                strTrim = "(no output, exit " + iArr[0] + ")";
            }
            return new StartResult(i, str4 + strTrim);
        } catch (Exception e) {
            String simpleName = e.getClass().getSimpleName();
            if (e.getMessage() != null) {
                str3 = ": " + e.getMessage();
            } else {
                str3 = "";
            }
            return new StartResult(RESULT_EXCEPTION, "run-as failed: " + simpleName + str3);
        }
    }

    static /* synthetic */ void lambda$startActivityRunAs$0(java.lang.Process process, StringBuilder sb) {
        try {
            InputStream inputStream = process.getInputStream();
            try {
                byte[] bArr = new byte[4096];
                while (true) {
                    int i = inputStream.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    synchronized (sb) {
                        try {
                            if (sb.length() < 8192) {
                                sb.append(new String(bArr, 0, i, CharEncoding.UTF_8));
                            }
                        } catch (Throwable th) {
                            throw th;
                        }
                    }
                }
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (Throwable th2) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th3) {
                        th2.addSuppressed(th3);
                    }
                }
                throw th2;
            }
        } catch (Exception e) {
        }
    }

    static /* synthetic */ void lambda$startActivityRunAs$1(int[] iArr, java.lang.Process process) {
        try {
            iArr[0] = process.waitFor();
        } catch (Exception e) {
        }
    }

    static StartResult moveTaskToFront(String str, String str2) {
        Object obj;
        Method method;
        List list;
        String str3;
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        String strResolveClassName = BridgeOps.resolveClassName(str, str2);
        try {
            try {
                Object objActivityManager = activityManager();
                Method[] methods = objActivityManager.getClass().getMethods();
                int length = methods.length;
                int i = 0;
                while (true) {
                    obj = null;
                    if (i >= length) {
                        method = null;
                        break;
                    }
                    method = methods[i];
                    if ("getRecentTasks".equals(method.getName())) {
                        break;
                    }
                    i++;
                }
                if (method == null) {
                    return new StartResult(RESULT_EXCEPTION, "getRecentTasks not found on this build.");
                }
                Object[] objArr = new Object[method.getParameterTypes().length];
                Class<?>[] parameterTypes = method.getParameterTypes();
                int i2 = 0;
                for (int i3 = 0; i3 < parameterTypes.length; i3++) {
                    if (parameterTypes[i3] == Integer.TYPE) {
                        int i4 = i2 + 1;
                        objArr[i3] = Integer.valueOf(i2 == 0 ? 50 : 0);
                        i2 = i4;
                    } else if (parameterTypes[i3] == Boolean.TYPE) {
                        objArr[i3] = false;
                    }
                }
                Object objInvoke = method.invoke(objActivityManager, objArr);
                if (objInvoke instanceof List) {
                    list = (List) objInvoke;
                } else if (objInvoke != null) {
                    try {
                        Object objInvoke2 = objInvoke.getClass().getMethod("getList", new Class[0]).invoke(objInvoke, new Object[0]);
                        if (!(objInvoke2 instanceof List)) {
                            list = null;
                        } else {
                            list = (List) objInvoke2;
                        }
                    } catch (Exception e) {
                        list = null;
                    }
                } else {
                    list = null;
                }
                if (list == null) {
                    return new StartResult(RESULT_EXCEPTION, "Recent tasks unreadable (" + (objInvoke == null ? "null" : objInvoke.getClass().getName()) + ").");
                }
                Iterator it = list.iterator();
                Object obj2 = null;
                while (true) {
                    boolean z = true;
                    if (!it.hasNext()) {
                        break;
                    }
                    Object next = it.next();
                    if (next != null) {
                        ComponentName componentNameComponentField = componentField(next, "topActivity");
                        ComponentName componentNameComponentField2 = componentField(next, "baseActivity");
                        boolean z2 = matches(componentNameComponentField, str, strResolveClassName) || matches(componentNameComponentField2, str, strResolveClassName);
                        if ((componentNameComponentField == null || !str.equals(componentNameComponentField.getPackageName())) && (componentNameComponentField2 == null || !str.equals(componentNameComponentField2.getPackageName()))) {
                            z = false;
                        }
                        if (z2 && obj == null) {
                            obj = next;
                        } else if (z && obj2 == null) {
                            obj2 = next;
                        }
                    }
                }
                if (obj != null) {
                    obj2 = obj;
                }
                if (obj2 == null) {
                    return new StartResult(RESULT_EXCEPTION, "No existing task for " + str + " in recents (" + list.size() + " tasks checked) — nothing to bring forward.");
                }
                int iIntField = intField(obj2, "taskId", -1);
                if (iIntField < 0) {
                    iIntField = intField(obj2, "id", -1);
                }
                if (iIntField < 0) {
                    return new StartResult(RESULT_EXCEPTION, "Task found but its id was unreadable.");
                }
                Method methodFindMethod = findMethod(objActivityManager.getClass(), "moveTaskToFront");
                if (methodFindMethod == null) {
                    return new StartResult(RESULT_EXCEPTION, "moveTaskToFront not found on this build.");
                }
                Object[] objArr2 = new Object[methodFindMethod.getParameterTypes().length];
                Class<?>[] parameterTypes2 = methodFindMethod.getParameterTypes();
                boolean z3 = false;
                for (int i5 = 0; i5 < parameterTypes2.length; i5++) {
                    if (parameterTypes2[i5] == Integer.TYPE) {
                        objArr2[i5] = Integer.valueOf(z3 ? 0 : iIntField);
                        z3 = true;
                    } else if (parameterTypes2[i5] == Boolean.TYPE) {
                        objArr2[i5] = false;
                    }
                }
                methodFindMethod.invoke(objActivityManager, objArr2);
                if (obj != null) {
                    str3 = "Brought existing task " + iIntField + " forward — " + strResolveClassName + " was already in it.";
                } else {
                    str3 = "Brought " + str + "'s existing task " + iIntField + " forward (exact screen not confirmed in it).";
                }
                return new StartResult(0, str3);
            } catch (InvocationTargetException e2) {
                return thrown("moveTaskToFront/getRecentTasks", e2);
            }
        } catch (Exception e3) {
            return failed("Existing-task road", e3);
        }
    }

    static StartResult moveTaskToBack(String str) {
        List list;
        Method method;
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        try {
            try {
                Object objActivityManager = activityManager();
                Method[] methods = objActivityManager.getClass().getMethods();
                int length = methods.length;
                int i = 0;
                while (true) {
                    list = null;
                    if (i >= length) {
                        method = null;
                        break;
                    }
                    method = methods[i];
                    if ("getRecentTasks".equals(method.getName())) {
                        break;
                    }
                    i++;
                }
                if (method == null) {
                    return new StartResult(RESULT_EXCEPTION, "getRecentTasks not found on this build.");
                }
                Object[] objArr = new Object[method.getParameterTypes().length];
                Class<?>[] parameterTypes = method.getParameterTypes();
                int i2 = 0;
                for (int i3 = 0; i3 < parameterTypes.length; i3++) {
                    if (parameterTypes[i3] == Integer.TYPE) {
                        int i4 = i2 + 1;
                        objArr[i3] = Integer.valueOf(i2 == 0 ? 50 : 0);
                        i2 = i4;
                    } else if (parameterTypes[i3] == Boolean.TYPE) {
                        objArr[i3] = false;
                    }
                }
                Object objInvoke = method.invoke(objActivityManager, objArr);
                if (objInvoke instanceof List) {
                    list = (List) objInvoke;
                } else if (objInvoke != null) {
                    try {
                        Object objInvoke2 = objInvoke.getClass().getMethod("getList", new Class[0]).invoke(objInvoke, new Object[0]);
                        if (objInvoke2 instanceof List) {
                            list = (List) objInvoke2;
                        }
                    } catch (Exception e) {
                    }
                }
                if (list == null) {
                    return new StartResult(RESULT_EXCEPTION, "Recent tasks unreadable.");
                }
                String str2 = "";
                int i5 = 0;
                for (Object obj : list) {
                    if (obj != null) {
                        ComponentName componentNameComponentField = componentField(obj, "topActivity");
                        ComponentName componentNameComponentField2 = componentField(obj, "baseActivity");
                        if ((componentNameComponentField != null && str.equals(componentNameComponentField.getPackageName())) || (componentNameComponentField2 != null && str.equals(componentNameComponentField2.getPackageName()))) {
                            int iIntField = intField(obj, "taskId", -1);
                            if (iIntField < 0) {
                                iIntField = intField(obj, "id", -1);
                            }
                            if (iIntField >= 0) {
                                Method methodFindMethod = findMethod(objActivityManager.getClass(), "moveTaskToBackAsUser");
                                if (methodFindMethod == null) {
                                    methodFindMethod = findMethod(objActivityManager.getClass(), "moveTaskToBack");
                                }
                                if (methodFindMethod == null) {
                                    return new StartResult(RESULT_EXCEPTION, "moveTaskToBack not found on this build.");
                                }
                                Object[] objArr2 = new Object[methodFindMethod.getParameterTypes().length];
                                Class<?>[] parameterTypes2 = methodFindMethod.getParameterTypes();
                                boolean z = false;
                                for (int i6 = 0; i6 < parameterTypes2.length; i6++) {
                                    if (parameterTypes2[i6] == Integer.TYPE) {
                                        objArr2[i6] = Integer.valueOf(z ? 0 : iIntField);
                                        z = true;
                                    } else if (parameterTypes2[i6] == Boolean.TYPE) {
                                        objArr2[i6] = false;
                                    }
                                }
                                try {
                                    Object objInvoke3 = methodFindMethod.invoke(objActivityManager, objArr2);
                                    if (!(objInvoke3 instanceof Boolean) || ((Boolean) objInvoke3).booleanValue()) {
                                        i5++;
                                    } else {
                                        str2 = "moveTaskToBack returned false";
                                    }
                                } catch (InvocationTargetException e2) {
                                    Throwable cause = e2.getCause();
                                    Throwable cause2 = e2;
                                    if (cause != null) {
                                        cause2 = e2.getCause();
                                    }
                                    str2 = cause2.getClass().getSimpleName() + ": " + cause2.getMessage();
                                }
                            }
                        }
                    }
                }
                if (i5 > 0) {
                    return new StartResult(0, "Minimized " + str + " (" + i5 + " task(s) to back).");
                }
                if (str2.isEmpty()) {
                    str2 = "No existing task for " + str + " in recents.";
                }
                return new StartResult(RESULT_EXCEPTION, str2);
            } catch (InvocationTargetException e3) {
                // M2: catches were swapped (outer InvocationTargetException was
                // unreachable behind inner Exception); specific road first, as in
                // the moveTaskToFront road above.
                return thrown("moveTaskToBack/getRecentTasks", e3);
            }
        } catch (Exception e4) {
            return failed("Minimize road", e4);
        }
    }


    /** 3.338: remove every recent task for
     *  a package (shell identity), then
     *  re-read getRecentTasks to verify none
     *  remain. Refuses Control itself. */
    static StartResult removeTasks338(String str) {
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        if (refuseOwn(str)) {
            return new StartResult(RESULT_EXCEPTION, "Refused: Control will not remove its own tasks.");
        }
        try {
            Object am = activityManager();
            java.util.List<Integer> ids = recentTaskIds338(am, str);
            if (ids == null) {
                return new StartResult(RESULT_EXCEPTION, "Recent tasks unreadable.");
            }
            Method remove = findMethod(am.getClass(), "removeTask");
            if (remove == null) {
                return new StartResult(RESULT_EXCEPTION, "removeTask not found on this build.");
            }
            int removed = 0;
            String err = "";
            for (int id : ids) {
                Object[] args = new Object[remove.getParameterTypes().length];
                boolean firstInt = true;
                for (int i = 0; i < args.length; i++) {
                    Class<?> t = remove.getParameterTypes()[i];
                    if (t == Integer.TYPE) {
                        args[i] = Integer.valueOf(firstInt ? id : 0);
                        firstInt = false;
                    } else if (t == Boolean.TYPE) {
                        args[i] = Boolean.FALSE;
                    }
                }
                try {
                    Object r = remove.invoke(am, args);
                    if (!(r instanceof Boolean) || ((Boolean) r).booleanValue()) removed++;
                    else err = "removeTask returned false";
                } catch (InvocationTargetException e) {
                    Throwable c = e.getCause() != null ? e.getCause() : e;
                    err = c.getClass().getSimpleName() + ": " + c.getMessage();
                }
            }
            java.util.List<Integer> left = recentTaskIds338(am, str);
            int remaining = left == null ? -1 : left.size();
            if (remaining == 0) {
                return new StartResult(0, "Removed " + removed + " task(s) for " + str + "; verified none remain.");
            }
            return new StartResult(RESULT_EXCEPTION,
                    "Removed " + removed + " task(s) for " + str + "; " + remaining + " remain. " + err);
        } catch (Exception e) {
            return failed("Remove tasks", e);
        }
    }

    private static java.util.List<Integer> recentTaskIds338(Object am, String pkg) throws Exception {
        Method m = null;
        for (Method cand : am.getClass().getMethods()) {
            if ("getRecentTasks".equals(cand.getName())) { m = cand; break; }
        }
        if (m == null) return null;
        Object[] args = new Object[m.getParameterTypes().length];
        int ints = 0;
        for (int i = 0; i < args.length; i++) {
            Class<?> t = m.getParameterTypes()[i];
            if (t == Integer.TYPE) args[i] = Integer.valueOf(ints++ == 0 ? 50 : 0);
            else if (t == Boolean.TYPE) args[i] = Boolean.FALSE;
        }
        Object out = m.invoke(am, args);
        java.util.List<?> list = null;
        if (out instanceof java.util.List) list = (java.util.List<?>) out;
        else if (out != null) {
            try {
                Object l = out.getClass().getMethod("getList").invoke(out);
                if (l instanceof java.util.List) list = (java.util.List<?>) l;
            } catch (Exception ignored) {}
        }
        if (list == null) return null;
        java.util.List<Integer> ids = new java.util.ArrayList<>();
        for (Object task : list) {
            if (task == null) continue;
            ComponentName top = componentField(task, "topActivity");
            ComponentName base = componentField(task, "baseActivity");
            if ((top != null && pkg.equals(top.getPackageName()))
                    || (base != null && pkg.equals(base.getPackageName()))) {
                int id = intField(task, "taskId", -1);
                if (id < 0) id = intField(task, "id", -1);
                if (id >= 0) ids.add(id);
            }
        }
        return ids;
    }

    private static boolean matches(ComponentName componentName, String str, String str2) {
        return componentName != null && str.equals(componentName.getPackageName()) && str2.equals(componentName.getClassName());
    }

    private static ComponentName componentField(Object obj, String str) {
        try {
            Object obj2 = obj.getClass().getField(str).get(obj);
            if (!(obj2 instanceof ComponentName)) {
                return null;
            }
            return (ComponentName) obj2;
        } catch (Exception e) {
            return null;
        }
    }

    private static int intField(Object obj, String str, int i) {
        try {
            return obj.getClass().getField(str).getInt(obj);
        } catch (Exception e) {
            return i;
        }
    }

    private static boolean refuseOwn(String str) {
        return ProtectedOverride.OWN_PACKAGE.equals(str);
    }

    static StartResult forceStop(String str) {
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        if (refuseOwn(str)) {
            return new StartResult(RESULT_EXCEPTION, "Refused: Control will not force-stop itself.");
        }
        try {
            Object objActivityManager = activityManager();
            Method methodFindMethod = findMethod(objActivityManager.getClass(), "forceStopPackage");
            if (methodFindMethod == null) {
                return new StartResult(RESULT_EXCEPTION, "forceStopPackage not found on this Android build.");
            }
            methodFindMethod.invoke(objActivityManager, fillArgs(methodFindMethod, str, null, 0));
            return new StartResult(0, "Force-stopped " + str + " via helper.");
        } catch (InvocationTargetException e) {
            return thrown("forceStopPackage", e);
        } catch (Exception e2) {
            return failed("Force-stop", e2);
        }
    }

    static StartResult setPackageEnabled(String str, boolean z) {
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        if (refuseOwn(str)) {
            return new StartResult(RESULT_EXCEPTION, "Refused: Control will not disable itself — that would remove the only tool that can re-enable it.");
        }
        try {
            Object objPackageManager = packageManager();
            Method methodFindMethod = findMethod(objPackageManager.getClass(), "setApplicationEnabledSetting");
            if (methodFindMethod == null) {
                return new StartResult(RESULT_EXCEPTION, "setApplicationEnabledSetting not found on this Android build.");
            }
            methodFindMethod.invoke(objPackageManager, fillArgs(methodFindMethod, str, null, z ? 0 : 3));
            return new StartResult(0, (z ? "Enabled " : "Disabled ") + str + " via helper.");
        } catch (InvocationTargetException e) {
            return thrown("setApplicationEnabledSetting", e);
        } catch (Exception e2) {
            return failed(z ? "Enable" : "Disable", e2);
        }
    }

    static StartResult setComponentEnabled(String str, String str2, boolean z) {
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        if (refuseOwn(str)) {
            return new StartResult(RESULT_EXCEPTION, "Refused: Control will not disable its own components.");
        }
        String strResolveClassName = BridgeOps.resolveClassName(str, str2);
        if (!BridgeOps.validClassName(strResolveClassName)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid component class name.");
        }
        try {
            Object objPackageManager = packageManager();
            Method methodFindMethod = findMethod(objPackageManager.getClass(), "setComponentEnabledSetting");
            if (methodFindMethod == null) {
                return new StartResult(RESULT_EXCEPTION, "setComponentEnabledSetting not found on this Android build.");
            }
            methodFindMethod.invoke(objPackageManager, fillArgs(methodFindMethod, str, strResolveClassName, z ? 1 : 2));
            return new StartResult(0, (z ? "Enabled " : "Disabled ") + str + SharePayload.PAGE_PATH + strResolveClassName + " via helper.");
        } catch (InvocationTargetException e) {
            return thrown("setComponentEnabledSetting", e);
        } catch (Exception e2) {
            return failed(z ? "Enable component" : "Disable component", e2);
        }
    }

    static StartResult dbProbe(String str) {
        String strReplace;
        String str2;
        String strReplace2;
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Private databases (/data/data/").append(str).append("/databases): ");
        String strRunCapture = runCapture(new String[]{"/system/bin/ls", "/data/data/" + str + "/databases"});
        if (strRunCapture.startsWith("ERR:")) {
            strReplace = "not reachable as shell — Android's sandbox and SELinux keep other apps' private data closed even to shell. (" + strRunCapture.substring(4) + ")";
        } else {
            strReplace = strRunCapture.replace(StringUtils.LF, ", ");
        }
        sb.append(strReplace);
        sb.append("\nDebuggable (run-as): ");
        String strRunCapture2 = runCapture(new String[]{"/system/bin/run-as", str, "ls", AppInspectorActivity.MODE_DATABASES});
        if (strRunCapture2.startsWith("ERR:")) {
            str2 = "no — " + strRunCapture2.substring(4);
        } else {
            str2 = "yes, databases: " + strRunCapture2.replace(StringUtils.LF, ", ");
        }
        sb.append(str2);
        sb.append("\nExternal storage: ");
        String strRunCapture3 = runCapture(new String[]{"/system/bin/sh", "-c", "find /sdcard/Android/data/" + str + " /sdcard/Android/media/" + str + " -maxdepth 4 -type f \\( -name '*.db' -o -name '*.sqlite' -o -name '*.sqlite3' \\) 2>/dev/null | head -40"});
        if (strRunCapture3.trim().isEmpty() || strRunCapture3.startsWith("ERR:")) {
            strReplace2 = "no database files found";
        } else {
            strReplace2 = strRunCapture3.replace(StringUtils.LF, ", ");
        }
        sb.append(strReplace2);
        return new StartResult(0, sb.toString());
    }

    static StartResult dbCopy(String str, String str2, String str3) {
        String strRunCapture;
        if (!BridgeOps.validPackage(str) || str3 == null) {
            return new StartResult(RESULT_EXCEPTION, "Invalid request.");
        }
        String str4 = "/sdcard/Download/Control Repack/control-db-" + (str + "-" + str3).replaceAll("[^A-Za-z0-9._-]", "_");
        if ("runas".equals(str2)) {
            if (!str3.matches("[A-Za-z0-9._-]+") || str3.contains("..")) {
                return new StartResult(RESULT_EXCEPTION, "Invalid database name.");
            }
            strRunCapture = runCapture(new String[]{"/system/bin/sh", "-c", "mkdir -p '/sdcard/Download/Control Repack' && run-as " + str + " cat databases/" + str3 + " > '" + str4 + "' && chmod 644 '" + str4 + "' && ls -l '" + str4 + "'"});
        } else if ("external".equals(str2)) {
            String str5 = "/sdcard/Android/data/" + str + SharePayload.PAGE_PATH;
            String str6 = "/sdcard/Android/media/" + str + SharePayload.PAGE_PATH;
            if ((!str3.startsWith(str5) && !str3.startsWith(str6)) || str3.contains("..") || str3.contains("'")) {
                return new StartResult(RESULT_EXCEPTION, "Path is outside this app's external folders.");
            }
            strRunCapture = runCapture(new String[]{"/system/bin/sh", "-c", "mkdir -p '/sdcard/Download/Control Repack' && cp '" + str3 + "' '" + str4 + "' && chmod 644 '" + str4 + "' && ls -l '" + str4 + "'"});
        } else {
            return new StartResult(RESULT_EXCEPTION, "Unknown copy kind.");
        }
        if (strRunCapture.startsWith("ERR:")) {
            return new StartResult(RESULT_EXCEPTION, "Copy failed: " + strRunCapture.substring(4));
        }
        return new StartResult(0, str4);
    }

    private static boolean validRunAsPath(String str) {
        return (str == null || str.isEmpty() || str.length() > 512 || str.startsWith(SharePayload.PAGE_PATH) || str.contains("..") || !str.matches("[A-Za-z0-9._+@%/-]+")) ? false : true;
    }

    static StartResult runAsList(String str, String str2) {
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package name.");
        }
        String str3 = (str2 == null || str2.isEmpty()) ? "." : str2;
        if (!".".equals(str3) && !validRunAsPath(str3)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid run-as path: " + str2);
        }
        String strRunCapture = runCapture(new String[]{"/system/bin/run-as", str, "ls", "-la", str3});
        if (strRunCapture.startsWith("ERR:")) {
            return new StartResult(RESULT_EXCEPTION, "run-as ls " + str3 + " refused: " + strRunCapture.substring(4) + " (run-as only works on debuggable apps)");
        }
        return new StartResult(0, strRunCapture);
    }

    static StartResult runAsRead(String str, String str2) {
        if (!BridgeOps.validPackage(str) || !validRunAsPath(str2)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid run-as read.");
        }
        String strReplaceAll = (str + "-" + str2).replaceAll("[^A-Za-z0-9._-]", "_");
        if (strReplaceAll.length() > 120) {
            strReplaceAll = strReplaceAll.substring(strReplaceAll.length() - Voicemail.MAX_SECONDS);
        }
        String str3 = "/sdcard/Download/Control Repack/control-runas-" + strReplaceAll;
        String strRunCapture = runCapture(new String[]{"/system/bin/sh", "-c", "mkdir -p '/sdcard/Download/Control Repack' && run-as " + str + " cat '" + str2 + "' > '" + str3 + "' && chmod 644 '" + str3 + "' && ls -l '" + str3 + "'"});
        if (strRunCapture.startsWith("ERR:")) {
            return new StartResult(RESULT_EXCEPTION, "run-as cat " + str2 + " refused: " + strRunCapture.substring(4));
        }
        runCapture(new String[]{"/system/bin/sh", "-c", "run-as " + str + " cat '" + str2 + "-wal' > '" + str3 + "-wal' 2>/dev/null; run-as " + str + " cat '" + str2 + "-shm' > '" + str3 + "-shm' 2>/dev/null; chmod 644 '" + str3 + "-wal' '" + str3 + "-shm' 2>/dev/null; true"});
        File file = new File(str3);
        if (file.length() > 67108864) {
            file.delete();
            return new StartResult(RESULT_EXCEPTION, str2 + " is over the 64 MB run-as copy cap.");
        }
        return new StartResult(0, str3);
    }

    static StartResult runAsWrite(String str, String str2, String str3) {
        if (!BridgeOps.validPackage(str) || !validRunAsPath(str2)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid run-as write.");
        }
        if (!((str3 == null || (!str3.startsWith("/sdcard/Download/Control Repack/") && !str3.startsWith("/storage/emulated/0/Download/Control Repack/") && !str3.startsWith("/data/local/tmp/control-") && !str3.startsWith("/sdcard/Android/data/app.control.launcher/") && !str3.startsWith("/storage/emulated/0/Android/data/app.control.launcher/")) || str3.contains("..") || str3.contains("'")) ? false : true)) {
            return new StartResult(RESULT_EXCEPTION, "Write source must be staged in Download/Control Repack.");
        }
        File file = new File(str3);
        if (!file.isFile()) {
            return new StartResult(RESULT_EXCEPTION, "Staged file not found: " + str3);
        }
        int iLastIndexOf = str2.lastIndexOf(47);
        String strRunCapture = runCapture(new String[]{"/system/bin/sh", "-c", "cat '" + str3 + "' | run-as " + str + " sh -c 'mkdir -p " + (iLastIndexOf > 0 ? str2.substring(0, iLastIndexOf) : ".") + " && cat > " + str2 + " && ls -l " + str2 + "'"});
        if (strRunCapture.startsWith("ERR:")) {
            return new StartResult(RESULT_EXCEPTION, "run-as write " + str2 + " refused: " + strRunCapture.substring(4));
        }
        return new StartResult(0, "Wrote " + file.length() + " bytes to " + str + SharePayload.PAGE_PATH + str2 + " as the app itself. " + strRunCapture);
    }

    static StartResult runAsExec(String str, String str2) {
        if (!BridgeOps.validPackage(str) || str2 == null || str2.trim().isEmpty() || str2.length() > 2000) {
            return new StartResult(RESULT_EXCEPTION, "Invalid run-as command.");
        }
        String strRunCapture = runCapture(new String[]{"/system/bin/run-as", str, "sh", "-c", str2});
        if (strRunCapture.startsWith("ERR:")) {
            return new StartResult(RESULT_EXCEPTION, "run-as refused/failed: " + strRunCapture.substring(4));
        }
        if (strRunCapture.isEmpty()) {
            strRunCapture = "(no output)";
        }
        return new StartResult(0, strRunCapture);
    }

    static StartResult amProfile(String str, boolean z) {
        String strTrim;
        if (!BridgeOps.validPackage(str)) {
            return new StartResult(RESULT_EXCEPTION, "Invalid package for profiling.");
        }
        String str2 = "/data/local/tmp/control-trace-" + str + ".trace";
        String str3 = "";
        if (z) {
            String strRunCapture = runCapture(new String[]{"/system/bin/am", "profile", "start", str, str2});
            if (strRunCapture.startsWith("ERR:")) {
                return new StartResult(RESULT_EXCEPTION, "am profile start refused/failed: " + strRunCapture.substring(4) + " (app must be running and debuggable or profileable)");
            }
            if (!strRunCapture.trim().isEmpty()) {
                str3 = StringUtils.LF + strRunCapture.trim();
            }
            return new StartResult(0, "Profiling " + str + " → " + str2 + str3);
        }
        String strRunCapture2 = runCapture(new String[]{"/system/bin/am", "profile", "stop", str});
        if (strRunCapture2.startsWith("ERR:")) {
            return new StartResult(RESULT_EXCEPTION, "am profile stop refused/failed: " + strRunCapture2.substring(4));
        }
        String str4 = "/sdcard/Download/Control Repack/" + str + ".trace";
        String strRunCapture3 = runCapture(new String[]{"/system/bin/sh", "-c", "mkdir -p '/sdcard/Download/Control Repack' && cp '" + str2 + "' '" + str4 + "' && ls -l '" + str4 + "'"});
        if (!strRunCapture2.trim().isEmpty()) {
            str3 = StringUtils.LF + strRunCapture2.trim();
        }
        if (strRunCapture3.startsWith("ERR:")) {
            strTrim = "failed — " + strRunCapture3.substring(4) + " (trace stays at " + str2 + ")";
        } else {
            strTrim = strRunCapture3.trim();
        }
        return new StartResult(0, "Profile stopped for " + str + str3 + "\nTrace copy: " + strTrim);
    }

    static StartResult procNet() {
        String strRunCapture = runCapture(new String[]{"/system/bin/sh", "-c", "for f in tcp tcp6 udp udp6; do echo ==$f; cat /proc/net/$f 2>&1; done"});
        if (strRunCapture.startsWith("ERR:")) {
            return new StartResult(RESULT_EXCEPTION, "/proc/net read refused/failed: " + strRunCapture.substring(4));
        }
        return new StartResult(0, strRunCapture);
    }

    static StartResult setDeviceOwnerViaSetupState() {
        boolean z;
        StartResult startResult;
        String str;
        String strRunCapture;
        String str2;
        StartResult startResult2;
        StringBuilder sb = new StringBuilder();
        String strRunCapture2 = runCapture(new String[]{"/system/bin/settings", "get", "secure", "user_setup_complete"});
        boolean zStartsWith = strRunCapture2.startsWith("ERR:");
        int i = RESULT_EXCEPTION;
        if (zStartsWith) {
            return new StartResult(RESULT_EXCEPTION, "Could not read user_setup_complete: " + strRunCapture2.substring(4));
        }
        String strTrim = strRunCapture2.trim();
        try {
            String strRunCapture3 = runCapture(new String[]{"/system/bin/settings", "put", "secure", "user_setup_complete", "0"});
            if (strRunCapture3.startsWith("ERR:")) {
                startResult2 = new StartResult(RESULT_EXCEPTION, "Could not set user_setup_complete=0: " + strRunCapture3.substring(4));
                z = false;
            } else {
                try {
                    String strTrim2 = runCapture(new String[]{"/system/bin/settings", "get", "secure", "user_setup_complete"}).trim();
                    if (!"0".equals(strTrim2)) {
                        startResult2 = new StartResult(RESULT_EXCEPTION, "user_setup_complete did not take 0 (reads " + strTrim2 + ").");
                        z = true;
                    } else {
                        Object objDevicePolicyManager = devicePolicyManager();
                        sb.append("setup-state refresh: ").append(forceUpdateSetupComplete(objDevicePolicyManager)).append("; ");
                        ComponentName componentName = new ComponentName(ProtectedOverride.OWN_PACKAGE, "app.control.launcher.AdminReceiver");
                        sb.append("setActiveAdmin: ").append(callIdpmByName(objDevicePolicyManager, "setActiveAdmin", componentName)).append("; ");
                        String strCallIdpmByName = callIdpmByName(objDevicePolicyManager, "setDeviceOwner", componentName);
                        sb.append("setDeviceOwner: ").append(strCallIdpmByName).append(".");
                        startResult2 = new StartResult(strCallIdpmByName.equals("true") || strCallIdpmByName.startsWith("true ") ? 0 : -101, sb.toString());
                        z = true;
                    }
                } catch (Exception eM1) {
                    z = true;
                    String strValueOf = String.valueOf(sb);
                    String simpleName = eM1.getClass().getSimpleName();
                    if (eM1.getMessage() != null) {
                        str = ": " + eM1.getMessage();
                    } else {
                        str = "";
                    }
                    // M2: was startResult, then overwritten by uninitialized
                    // startResult2 at the tail below; assign the tail variable.
                    startResult2 = new StartResult(RESULT_EXCEPTION, strValueOf + "failed: " + simpleName + str);
                }
            }
            startResult = startResult2;
        } catch (Exception e2) {
            // M2: outer road left startResult uninitialized; report like inner road.
            z = false;
            startResult = new StartResult(RESULT_EXCEPTION, String.valueOf(sb) + "failed: " + e2.getClass().getSimpleName() + (e2.getMessage() != null ? ": " + e2.getMessage() : ""));
        }
        if (z) {
            if (strTrim.isEmpty() || "null".equals(strTrim)) {
                strRunCapture = runCapture(new String[]{"/system/bin/settings", "delete", "secure", "user_setup_complete"});
            } else {
                strRunCapture = runCapture(new String[]{"/system/bin/settings", "put", "secure", "user_setup_complete", strTrim});
            }
            String strTrim3 = runCapture(new String[]{"/system/bin/settings", "get", "secure", "user_setup_complete"}).trim();
            boolean z2 = !strRunCapture.startsWith("ERR:") && strTrim3.equals(strTrim);
            try {
                forceUpdateSetupComplete(devicePolicyManager());
            } catch (Exception e3) {
            }
            if (z2) {
                i = startResult.code;
            }
            String str3 = startResult.message;
            if (z2) {
                str2 = "restored to " + strTrim + ".";
            } else {
                str2 = "RESTORE FAILED (reads " + strTrim3 + ", wanted " + strTrim + "): " + strRunCapture;
            }
            return new StartResult(i, str3 + " Setup setting " + str2);
        }
        return startResult;
    }

    private static Object devicePolicyManager() throws Exception {
        return Class.forName("android.app.admin.IDevicePolicyManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "device_policy"));
    }

    private static String forceUpdateSetupComplete(Object obj) {
        String strCallIdpm = callIdpm(obj, "forceUpdateUserSetupComplete", new Class[]{Integer.TYPE}, new Object[]{0});
        if (strCallIdpm.startsWith("no such method")) {
            return callIdpm(obj, "forceUpdateUserSetupComplete", new Class[0], new Object[0]);
        }
        return strCallIdpm;
    }

    private static String callIdpm(Object obj, String str, Class<?>[] clsArr, Object[] objArr) {
        String str2 = "";
        try {
            Object objInvoke = obj.getClass().getMethod(str, clsArr).invoke(obj, objArr);
            return objInvoke == null ? "void" : String.valueOf(objInvoke);
        } catch (NoSuchMethodException e) {
            return "no such method " + str;
        } catch (InvocationTargetException e2) {
            Throwable cause = e2.getCause();
            Throwable cause2 = e2;
            if (cause != null) {
                cause2 = e2.getCause();
            }
            String simpleName = cause2.getClass().getSimpleName();
            if (cause2.getMessage() != null) {
                str2 = ": " + cause2.getMessage();
            }
            return "threw " + simpleName + str2;
        } catch (Exception e3) {
            String simpleName2 = e3.getClass().getSimpleName();
            if (e3.getMessage() != null) {
                str2 = ": " + e3.getMessage();
            }
            return "failed " + simpleName2 + str2;
        }
    }

    private static String callIdpmByName(Object obj, String str, ComponentName componentName) {
        ArrayList<Method> arrayList = new ArrayList();
        collectMethods(obj.getClass(), arrayList, new HashSet());
        ArrayList arrayList2 = new ArrayList();
        Method method = null;
        int i = PKIFailureInfo.systemUnavail;
        for (Method method2 : arrayList) {
            if (method2.getName().equals(str)) {
                arrayList2.add(signatureOf(method2));
                int iScoreIdpmParams = scoreIdpmParams(method2.getParameterTypes());
                if (iScoreIdpmParams > i) {
                    method = method2;
                    i = iScoreIdpmParams;
                }
            }
        }
        if (method == null || i < 0) {
            StringBuilder sbAppend = new StringBuilder("no such method ").append(str).append(" [candidates: ");
            int i2 = 0;
            if (arrayList2.isEmpty()) {
                sbAppend.append("none with that name; near names: ");
                for (Method method3 : arrayList) {
                    String name = method3.getName();
                    if (name.contains("Owner") || name.contains("Admin")) {
                        if (i2 < 12) {
                            int i3 = i2 + 1;
                            if (i2 > 0) {
                                sbAppend.append(", ");
                            }
                            sbAppend.append(signatureOf(method3));
                            i2 = i3;
                        }
                    }
                }
                if (i2 == 0) {
                    sbAppend.append(HardwarePower.PROFILE_NONE);
                }
            } else {
                while (i2 < arrayList2.size()) {
                    if (i2 > 0) {
                        sbAppend.append(", ");
                    }
                    sbAppend.append((String) arrayList2.get(i2));
                    i2++;
                }
            }
            return sbAppend.append("]").toString();
        }
        try {
            method.setAccessible(true);
            Object objInvoke = method.invoke(obj, buildIdpmArgs(method.getParameterTypes(), componentName));
            return (objInvoke == null ? "void" : String.valueOf(objInvoke)) + " via " + signatureOf(method);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            Throwable cause2 = e;
            if (cause != null) {
                cause2 = e.getCause();
            }
            return "threw " + cause2.getClass().getSimpleName() + (cause2.getMessage() != null ? ": " + cause2.getMessage() : "") + " via " + signatureOf(method);
        } catch (Exception e2) {
            return "failed " + e2.getClass().getSimpleName() + (e2.getMessage() != null ? ": " + e2.getMessage() : "") + " via " + signatureOf(method);
        }
    }

    private static void collectMethods(Class<?> cls, List<Method> list, Set<Class<?>> set) {
        boolean z;
        if (cls == null || !set.add(cls)) {
            return;
        }
        try {
            for (Method method : cls.getDeclaredMethods()) {
                Iterator<Method> it = list.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        z = false;
                        break;
                    }
                    Method next = it.next();
                    if (next.getName().equals(method.getName()) && Arrays.equals(next.getParameterTypes(), method.getParameterTypes())) {
                        z = true;
                        break;
                    }
                }
                if (!z) {
                    list.add(method);
                }
            }
        } catch (Throwable th) {
        }
        for (Class<?> cls2 : cls.getInterfaces()) {
            collectMethods(cls2, list, set);
        }
        collectMethods(cls.getSuperclass(), list, set);
    }

    private static String signatureOf(Method method) {
        StringBuilder sbAppend = new StringBuilder(method.getName()).append("(");
        Class<?>[] parameterTypes = method.getParameterTypes();
        for (int i = 0; i < parameterTypes.length; i++) {
            if (i > 0) {
                sbAppend.append(", ");
            }
            sbAppend.append(parameterTypes[i].getSimpleName());
        }
        return sbAppend.append(")").toString();
    }

    private static int scoreIdpmParams(Class<?>[] clsArr) {
        int i = 0;
        int i2 = 0;
        while (i < clsArr.length) {
            Class<?> cls = clsArr[i];
            if (cls == ComponentName.class) {
                i2 += i == 0 ? 20 : 5;
            } else if (cls == String.class) {
                i2 += 10;
            } else if (cls == Boolean.TYPE || cls == Boolean.class) {
                i2 += 10;
            } else if (cls == Integer.TYPE || cls == Integer.class) {
                i2 += 10;
            } else if (cls == Long.TYPE || cls == Long.class) {
                i2 += 4;
            } else if (cls.getSimpleName().equals("Bundle")) {
                i2 += 2;
            } else if (cls.getSimpleName().equals("UserHandle")) {
                i2 += 2;
            } else {
                return -1;
            }
            i++;
        }
        return i2 - (Math.max(0, clsArr.length - 3) * 3);
    }

    private static Object[] buildIdpmArgs(Class<?>[] clsArr, ComponentName componentName) throws Exception {
        Object[] objArr = new Object[clsArr.length];
        for (int i = 0; i < clsArr.length; i++) {
            Class<?> cls = clsArr[i];
            if (cls == ComponentName.class) {
                objArr[i] = componentName;
            } else if (cls == String.class) {
                objArr[i] = "Control";
            } else if (cls == Boolean.TYPE || cls == Boolean.class) {
                objArr[i] = Boolean.TRUE;
            } else if (cls == Integer.TYPE || cls == Integer.class) {
                objArr[i] = 0;
            } else if (cls == Long.TYPE || cls == Long.class) {
                objArr[i] = 0L;
            } else if (cls.getSimpleName().equals("Bundle")) {
                objArr[i] = new Bundle();
            } else if (cls.getSimpleName().equals("UserHandle")) {
                try {
                    objArr[i] = cls.getMethod("of", Integer.TYPE).invoke(null, 0);
                } catch (Exception e) {
                    Constructor<?> declaredConstructor = cls.getDeclaredConstructor(Integer.TYPE);
                    declaredConstructor.setAccessible(true);
                    objArr[i] = declaredConstructor.newInstance(0);
                }
            } else {
                objArr[i] = null;
            }
        }
        return objArr;
    }

    private static String runCapture(String[] strArr) {
        String str;
        try {
            java.lang.Process processStart = new ProcessBuilder(strArr).redirectErrorStream(true).start();
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[4096];
            InputStream inputStream = processStart.getInputStream();
            do {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            } while (byteArrayOutputStream.size() <= 65536);
            int iWaitFor = processStart.waitFor();
            String strTrim = byteArrayOutputStream.toString(CharEncoding.UTF_8).trim();
            if (iWaitFor != 0) {
                return "ERR:" + (strTrim.isEmpty() ? "exit " + iWaitFor : firstLine(strTrim));
            }
            return strTrim;
        } catch (Exception e) {
            String simpleName = e.getClass().getSimpleName();
            if (e.getMessage() != null) {
                str = ": " + e.getMessage();
            } else {
                str = "";
            }
            return "ERR:" + simpleName + str;
        }
    }

    private static String firstLine(String str) {
        int iIndexOf = str.indexOf(10);
        return iIndexOf < 0 ? str : str.substring(0, iIndexOf);
    }

    private static StartResult thrown(String str, InvocationTargetException invocationTargetException) {
        String str2;
        Throwable cause = invocationTargetException.getCause();
        Throwable cause2 = invocationTargetException;
        if (cause != null) {
            cause2 = invocationTargetException.getCause();
        }
        String simpleName = cause2.getClass().getSimpleName();
        if (cause2.getMessage() != null) {
            str2 = ": " + cause2.getMessage();
        } else {
            str2 = "";
        }
        return new StartResult(RESULT_EXCEPTION, str + " threw " + simpleName + str2);
    }

    private static StartResult failed(String str, Exception exc) {
        String str2;
        String simpleName = exc.getClass().getSimpleName();
        if (exc.getMessage() != null) {
            str2 = ": " + exc.getMessage();
        } else {
            str2 = "";
        }
        return new StartResult(RESULT_EXCEPTION, str + " failed: " + simpleName + str2);
    }

    private static Object packageManager() throws Exception {
        return Class.forName("android.content.pm.IPackageManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "package"));
    }

    private static Method findMethod(Class<?> cls, String str) {
        Method method = null;
        for (Method method2 : cls.getMethods()) {
            if (str.equals(method2.getName()) && (method == null || method2.getParameterTypes().length > method.getParameterTypes().length)) {
                method = method2;
            }
        }
        return method;
    }

    private static Object[] fillArgs(Method method, String str, String str2, int i) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        Object[] objArr = new Object[parameterTypes.length];
        int i2 = 0;
        int i3 = 0;
        for (int i4 = 0; i4 < parameterTypes.length; i4++) {
            Class<?> cls = parameterTypes[i4];
            if (cls == ComponentName.class) {
                objArr[i4] = new ComponentName(str, str2);
            } else if (cls == String.class) {
                int i5 = i2 + 1;
                objArr[i4] = (i2 == 0 && str2 == null) ? str : "com.android.shell";
                i2 = i5;
            } else if (cls == Integer.TYPE) {
                int i6 = i3 + 1;
                objArr[i4] = Integer.valueOf(i3 == 0 ? i : 0);
                i3 = i6;
            } else if (cls == Boolean.TYPE) {
                objArr[i4] = false;
            } else {
                objArr[i4] = null;
            }
        }
        return objArr;
    }

    static String describeStartCode(int i) {
        switch (i) {
            case -9:
                return "Refused: not current user activity";
            case -8:
                return "Refused: virtual display";
            case -7:
                return "Refused: voice session";
            case -6:
                return "Refused: activity not visible";
            case -5:
                return "Refused: not an activity";
            case MainActivity.PAGE_CAMERAS /* -4 */:
                return "Refused: permission denied";
            case MainActivity.PAGE_CHAT /* -3 */:
                return "Refused: forward-and-request conflict";
            case -2:
                return "Refused: activity class not found";
            case -1:
                return "Refused: intent not resolved";
            case 0:
                return "Started";
            case 1:
            default:
                return i >= 0 ? "Started (result " + i + ")" : "Refused (result " + i + ")";
            case 2:
                return "Brought its task to the front";
            case 3:
                return "Already running — delivered to the top instance";
            case 4:
                return "Started (switches canceled)";
            case 5:
                return "Started (intent returned to caller)";
            case 6:
                return "Aborted by the system";
        }
    }

    private static Object activityManager() throws Exception {
        return Class.forName("android.app.IActivityManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "activity"));
    }

    private static Method findStartActivityAsUser(Class<?> cls) {
        Method method = null;
        for (Method method2 : cls.getMethods()) {
            if ("startActivityAsUser".equals(method2.getName())) {
                Class<?>[] parameterTypes = method2.getParameterTypes();
                boolean z = false;
                for (Class<?> cls2 : parameterTypes) {
                    if (cls2 == Intent.class) {
                        z = true;
                    }
                }
                if (z && (method == null || parameterTypes.length > method.getParameterTypes().length)) {
                    method = method2;
                }
            }
        }
        return method;
    }

    private static Object[] fillStartArgs(Method method, Intent intent) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        Object[] objArr = new Object[parameterTypes.length];
        int i = 0;
        for (int i2 = 0; i2 < parameterTypes.length; i2++) {
            Class<?> cls = parameterTypes[i2];
            if (cls == Intent.class) {
                objArr[i2] = intent;
            } else if (cls == String.class) {
                int i3 = i + 1;
                objArr[i2] = i == 0 ? "com.android.shell" : null;
                i = i3;
            } else if (cls == Integer.TYPE) {
                objArr[i2] = 0;
            } else if (cls == Boolean.TYPE) {
                objArr[i2] = false;
            } else if (cls == Long.TYPE) {
                objArr[i2] = 0L;
            } else {
                objArr[i2] = null;
            }
        }
        return objArr;
    }

    static void diag(String str) {
        System.err.println(str);
        try {
            Log.i("ControlHelper", str);
        } catch (Exception e) {
        }
    }

    private static String describe(Throwable th) {
        String str;
        while (th instanceof InvocationTargetException) {
            InvocationTargetException invocationTargetException = (InvocationTargetException) th;
            if (invocationTargetException.getCause() == null) {
                break;
            }
            th = invocationTargetException.getCause();
        }
        String simpleName = th.getClass().getSimpleName();
        if (th.getMessage() != null) {
            str = ": " + th.getMessage();
        } else {
            str = "";
        }
        return simpleName + str;
    }

    /* JADX WARN: Type inference failed for: r5v1, types: [android.os.IBinder] */
    /* JADX WARN: Type inference failed for: r5v13 */
    /* JADX WARN: Type inference failed for: r5v14 */
    /* JADX WARN: Type inference failed for: r5v15 */
    /* JADX WARN: Type inference failed for: r5v16 */
    /* JADX WARN: Type inference failed for: r5v17 */
    /* JADX WARN: Type inference failed for: r5v6 */
    /* JADX WARN: Type inference failed for: r5v7 */
    private static boolean deliverBinder(IBinder iBinder) {
        String strDescribe = "no attempt made";
        int i = 0;
        while (i < 15) {
            try {
                if (deliverOnce(iBinder)) {
                    diag("Binder delivered on attempt " + i + " as uid=" + Process.myUid());
                    return true;
                }
                strDescribe = "provider answered ok=false (rejected — see provider note in Settings)";
            } catch (Exception e) {
                strDescribe = describe(e);
            }
            diag("Binder delivery attempt " + i + " failed: " + strDescribe);
            try {
                Thread.sleep(1000L);
                i++;
            } catch (InterruptedException e2) {
                diag("Binder delivery interrupted; last failure: " + strDescribe);
                return false;
            }
        }
        diag("Binder delivery gave up after 15 attempts; last failure: " + strDescribe);
        return false;
    }

    private static Object attributionSource() throws Exception {
        Class<?> cls = Class.forName("android.content.AttributionSource");
        try {
            Class<?> cls2 = Class.forName("android.content.AttributionSource$Builder");
            Object objNewInstance = cls2.getConstructor(Integer.TYPE).newInstance(Integer.valueOf(Process.myUid()));
            cls2.getMethod("setPackageName", String.class).invoke(objNewInstance, "com.android.shell");
            return cls2.getMethod("build", new Class[0]).invoke(objNewInstance, new Object[0]);
        } catch (Exception e) {
            return cls.getConstructor(Integer.TYPE, String.class, String.class).newInstance(Integer.valueOf(Process.myUid()), "com.android.shell", null);
        }
    }

    private static boolean deliverOnce(IBinder iBinder) throws Exception {
        Method method;
        String[] strArr;
        String str;
        Object objActivityManager = activityManager();
        Method[] methods = objActivityManager.getClass().getMethods();
        int length = methods.length;
        int i = 0;
        while (true) {
            if (i >= length) {
                method = null;
                break;
            }
            method = methods[i];
            if ("getContentProviderExternal".equals(method.getName())) {
                break;
            }
            i++;
        }
        if (method == null) {
            throw new Exception("getContentProviderExternal not found");
        }
        Class<?>[] parameterTypes = method.getParameterTypes();
        Object[] objArr = new Object[parameterTypes.length];
        int i2 = 0;
        int i3 = 0;
        while (true) {
            int length2 = parameterTypes.length;
            String str2 = PROVIDER_AUTHORITY;
            if (i2 >= length2) {
                break;
            }
            Class<?> cls = parameterTypes[i2];
            if (cls == String.class) {
                int i4 = i3 + 1;
                if (i3 != 0) {
                    str2 = "control-helper";
                }
                objArr[i2] = str2;
                i3 = i4;
            } else if (cls == Integer.TYPE) {
                objArr[i2] = 0;
            } else if (cls == IBinder.class) {
                objArr[i2] = new Binder();
            } else {
                objArr[i2] = null;
            }
            i2++;
        }
        Object objInvoke = method.invoke(objActivityManager, objArr);
        if (objInvoke == null) {
            throw new Exception("No provider holder returned");
        }
        Object obj = objInvoke.getClass().getField("provider").get(objInvoke);
        if (obj == null) {
            throw new Exception("Provider holder has no provider");
        }
        int i5 = -1;
        Method method2 = null;
        for (Method method3 : obj.getClass().getMethods()) {
            if ("call".equals(method3.getName())) {
                int i6 = 0;
                for (Class<?> cls2 : method3.getParameterTypes()) {
                    if ("android.content.AttributionSource".equals(cls2.getName())) {
                        i6 += 4;
                    }
                    if (cls2 == String.class) {
                        i6++;
                    }
                }
                if (method3.isDefault()) {
                    i6 -= 8;
                }
                if (i6 > i5) {
                    method2 = method3;
                    i5 = i6;
                }
            }
        }
        if (method2 == null) {
            throw new Exception("IContentProvider.call not found");
        }
        if (!callSignatureLogged) {
            callSignatureLogged = true;
            StringBuilder sb = new StringBuilder("call(");
            Class<?>[] parameterTypes2 = method2.getParameterTypes();
            for (int i7 = 0; i7 < parameterTypes2.length; i7++) {
                if (i7 > 0) {
                    sb.append(", ");
                }
                sb.append(parameterTypes2[i7].getSimpleName());
            }
            diag("Binder delivery using IContentProvider." + String.valueOf(sb.append(") authority=")) + "app.control.launcher.helperbinder method=sendBinder");
        }
        Bundle bundle = new Bundle();
        bundle.putBinder("binder", iBinder);
        bundle.putInt("uid", Process.myUid());
        bundle.putInt("pid", Process.myPid());
        bundle.putInt("version", 2);
        Class<?>[] parameterTypes3 = method2.getParameterTypes();
        boolean z = false;
        int i8 = 0;
        for (Class<?> cls3 : parameterTypes3) {
            if (cls3 == String.class) {
                i8++;
            }
            if ("android.content.AttributionSource".equals(cls3.getName())) {
                z = true;
            }
        }
        if (z) {
            strArr = new String[]{PROVIDER_AUTHORITY, "sendBinder", null};
        } else if (i8 >= 5) {
            strArr = new String[]{"com.android.shell", null, PROVIDER_AUTHORITY, "sendBinder", null};
        } else if (i8 == 4) {
            strArr = new String[]{"com.android.shell", PROVIDER_AUTHORITY, "sendBinder", null};
        } else {
            strArr = new String[]{"com.android.shell", "sendBinder", null};
        }
        Object[] objArr2 = new Object[parameterTypes3.length];
        int i9 = 0;
        for (int i10 = 0; i10 < parameterTypes3.length; i10++) {
            if (parameterTypes3[i10] == String.class) {
                if (i9 < strArr.length) {
                    str = strArr[i9];
                    i9++;
                } else {
                    str = null;
                }
                objArr2[i10] = str;
            } else if (parameterTypes3[i10] == Bundle.class) {
                objArr2[i10] = bundle;
            } else if ("android.content.AttributionSource".equals(parameterTypes3[i10].getName())) {
                objArr2[i10] = attributionSource();
            } else {
                objArr2[i10] = null;
            }
        }
        Object objInvoke2 = method2.invoke(obj, objArr2);
        return (objInvoke2 instanceof Bundle) && ((Bundle) objInvoke2).getBoolean("ok", false);
    }
}
