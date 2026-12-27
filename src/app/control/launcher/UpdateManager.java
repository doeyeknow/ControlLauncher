/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.net.ssl.HttpsURLConnection;
import org.apache.commons.io.FileUtils;

public final class UpdateManager {
    public static final String ACTION_CHECK_NOW = "app.control.launcher.UPDATE_CHECK";
    public static final String ACTION_INSTALL_NOW = "app.control.launcher.UPDATE_INSTALL";
    private static final String CHANNEL_UPDATES = "updates-low";
    private static final int DOWNLOAD_CONNECT_MS = 30000;
    private static final int DOWNLOAD_READ_MS = 60000;
    private static final long DOWNLOAD_SLACK_BYTES = 1048576;
    private static final int MANIFEST_CONNECT_MS = 15000;
    private static final int MANIFEST_READ_MS = 20000;
    private static final int MAX_REDIRECTS = 5;
    private static final int NOTIFY_UPDATE_ID = 4711;
    private static final long PROGRESS_POST_MIN_MS = 250;
    private static final String UPDATE_FILE = "control-update.apk";
    private static final String UPDATE_TMP = "control-update.apk.tmp";
    private static volatile Context appContext;
    private static volatile long lastProgressPostMs;
    private static volatile Listener listener;
    private static volatile Handler mainHandler;
    private static volatile long progressBytes;
    private static volatile long totalBytes;
    private static volatile long whaleCommittedAtMs;
    private static volatile long whaleFailureAtMs;
    private static volatile Phase phase = Phase.IDLE;
    private static volatile String activeName = "";
    private static final AtomicBoolean checkInFlight = new AtomicBoolean(false);
    private static final AtomicBoolean downloadInFlight = new AtomicBoolean(false);
    private static final AtomicBoolean installInFlight = new AtomicBoolean(false);

    public interface Listener {
        void onLine(String str);
    }

    public enum Phase {
        IDLE,
        CHECKING,
        DOWNLOADING,
        VERIFYING,
        INSTALLING
    }

    public enum TapAction {
        IGNORE,
        CHECK,
        DOWNLOAD,
        INSTALL,
        OPEN_GRANT_SETTING
    }

    public static final class RowState {
        public final String activeName;
        public final int downloadedCode;
        public final String downloadedName;
        public final String failure;
        public final int installedCode;
        public final String installedName;
        public final UpdateManifest.Manifest known;
        public final long lastCheckAtMs;
        public final boolean lastCheckOk;
        public final String lastError;
        public final Phase phase;
        public final long progressBytes;
        public final long totalBytes;

        public RowState(String str, int i, Phase phase, String str2, long j, long j2, UpdateManifest.Manifest manifest, long j3, boolean z, String str3, int i2, String str4, String str5) {
            this.installedName = str;
            this.installedCode = i;
            this.phase = phase;
            this.activeName = str2 == null ? "" : str2;
            this.progressBytes = j;
            this.totalBytes = j2;
            this.known = manifest;
            this.lastCheckAtMs = j3;
            this.lastCheckOk = z;
            this.lastError = str3 == null ? "" : str3;
            this.downloadedCode = i2;
            this.downloadedName = str4 == null ? "" : str4;
            this.failure = str5 != null ? str5 : "";
        }
    }

    public static String rowLine(RowState rowState, boolean z) {
        String str = "Version " + rowState.installedName;
        switch (rowState.phase) {
            case DOWNLOADING:
                String str2 = "Downloading " + rowState.activeName + "… ";
                if (rowState.totalBytes <= 0) {
                    return str2 + formatBytes(rowState.progressBytes);
                }
                return str2 + ((int) Math.min(100L, (rowState.progressBytes * 100) / rowState.totalBytes)) + "% (" + formatBytes(rowState.progressBytes) + " of " + formatBytes(rowState.totalBytes) + ")";
            case VERIFYING:
                return "Verifying " + rowState.activeName + "…";
            case INSTALLING:
                String str3 = "Installing " + rowState.activeName + "… ";
                if (rowState.totalBytes > 0) {
                    return str3 + ((int) Math.min(100L, (rowState.progressBytes * 100) / rowState.totalBytes)) + "%";
                }
                return str3.trim();
            case CHECKING:
                return "Checking for updates…";
            default:
                if (rowState.downloadedCode > rowState.installedCode) {
                    if (z) {
                        return rowState.downloadedName + " is verified — tap to allow installing it.";
                    }
                    return rowState.downloadedName + " is verified — installing.";
                }
                if (!rowState.failure.isEmpty()) {
                    return str + " — " + rowState.failure + " Tap to try again.";
                }
                if (!UpdateManifest.isUpdate(rowState.known, rowState.installedCode)) {
                    if (rowState.lastCheckAtMs > 0 && !rowState.lastCheckOk && rowState.known == null) {
                        return str + " — the last check " + (rowState.lastError.isEmpty() ? "couldn't reach the update file" : rowState.lastError) + ". Tap to try again.";
                    }
                    if (rowState.known != null) {
                        return str + " — you're on the latest version.";
                    }
                    return str + " — tap to check for updates.";
                }
                UpdateManifest.Patch patchPatchFor = rowState.known.patchFor(rowState.installedCode);
                if (patchPatchFor != null && patchPatchFor.patchSize < rowState.known.size) {
                    return "Update available: " + rowState.known.versionName + " · patch " + formatBytes(patchPatchFor.patchSize) + " instead of " + formatBytes(rowState.known.size) + " — tap to download.";
                }
                return "Update available: " + rowState.known.versionName + " · " + formatBytes(rowState.known.size) + " — tap to download.";
        }
    }

    public static TapAction decideTap(RowState rowState, boolean z) {
        if (rowState.phase != Phase.IDLE) {
            return TapAction.IGNORE;
        }
        if (rowState.downloadedCode > rowState.installedCode) {
            return z ? TapAction.OPEN_GRANT_SETTING : TapAction.INSTALL;
        }
        if (UpdateManifest.isUpdate(rowState.known, rowState.installedCode)) {
            return TapAction.DOWNLOAD;
        }
        return TapAction.CHECK;
    }

    public static String formatBytes(long j) {
        if (j < 0) {
            j = 0;
        }
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < 1048576) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        return String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
    }

    public static final class WhaleState {
        public final String label;
        public final int mode;
        public final float progress;

        WhaleState(int i, float f, String str) {
            this.mode = i;
            this.progress = f;
            this.label = str;
        }
    }

    public static WhaleState whaleState(Context context) {
        reconcilePending(context);
        RowState rowStateSnapshot = snapshot(context);
        switch (rowStateSnapshot.phase) {
            case DOWNLOADING:
                float fMin = (rowStateSnapshot.totalBytes > 0 ? Math.min(1.0f, rowStateSnapshot.progressBytes / rowStateSnapshot.totalBytes) : 0.5f) * 0.9f;
                return new WhaleState(1, fMin, Math.round(100.0f * fMin) + "%");
            case VERIFYING:
                return new WhaleState(1, 0.94f, "94%");
            case INSTALLING:
                float fMin2 = ((rowStateSnapshot.totalBytes > 0 ? Math.min(1.0f, rowStateSnapshot.progressBytes / rowStateSnapshot.totalBytes) : 0.5f) * 0.06f) + 0.94f;
                return new WhaleState(1, fMin2, Math.round(100.0f * fMin2) + "%");
            default:
                long jCurrentTimeMillis = System.currentTimeMillis();
                long j = Prefs.get(context).getLong(Prefs.KEY_UPDATE_SUCCESS_AT, 0L);
                if (j > 0 && jCurrentTimeMillis - j < 90000 && Prefs.get(context).getInt(Prefs.KEY_UPDATE_SUCCESS_CODE, 0) == rowStateSnapshot.installedCode) {
                    return new WhaleState(2, 1.0f, "100%");
                }
                if (rowStateSnapshot.downloadedCode > rowStateSnapshot.installedCode) {
                    if (jCurrentTimeMillis - whaleCommittedAtMs < 90000) {
                        return new WhaleState(2, 1.0f, "100%");
                    }
                    return new WhaleState(1, 0.97f, "97%");
                }
                if (whaleFailureAtMs > 0 && jCurrentTimeMillis - whaleFailureAtMs < 12000 && !rowStateSnapshot.failure.isEmpty()) {
                    return new WhaleState(3, 0.5f, "Update failed");
                }
                return new WhaleState(0, SkyCycle.ICE_SOLID_C, "");
        }
    }

    private UpdateManager() {
    }

    public static void setListener(Listener listener2) {
        listener = listener2;
    }

    private static Handler handler() {
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
        return mainHandler;
    }

    private static Context app(Context context) {
        if (appContext == null && context != null) {
            appContext = context.getApplicationContext();
        }
        return appContext;
    }

    public static boolean autoUpdateOn(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_AUTO_UPDATE_ON, true);
    }

    public static int autoUpdateFreqHours(Context context) {
        int i = Prefs.get(context).getInt(Prefs.KEY_AUTO_UPDATE_FREQ_HOURS, 1);
        if (i == 1 || i == 6 || i == 24) {
            return i;
        }
        return 1;
    }

    public static boolean autoUpdateMetered(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_AUTO_UPDATE_METERED, false);
    }

    public static void setAutoUpdate(Context context, boolean z, int i, boolean z2) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_AUTO_UPDATE_ON, z).putInt(Prefs.KEY_AUTO_UPDATE_FREQ_HOURS, i).putBoolean(Prefs.KEY_AUTO_UPDATE_METERED, z2).apply();
        schedulePeriodic(context);
        if (z) {
            onUnlock(context);
        }
    }

    public static String autoUpdateSummary(Context context) {
        if (!autoUpdateOn(context)) {
            return "Off — updates wait for the Check for updates row.";
        }
        int iAutoUpdateFreqHours = autoUpdateFreqHours(context);
        return "Checks on unlock and every " + iAutoUpdateFreqHours + (iAutoUpdateFreqHours == 1 ? " hour" : " hours") + ", downloads the patch and installs by itself. Paused by power saver" + (autoUpdateMetered(context) ? "; metered networks allowed." : "; waits for unmetered Wi-Fi.") + " Android may still ask to confirm the install.";
    }

    private static boolean meteredNetwork(Context context) {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            return connectivityManager != null && connectivityManager.isActiveNetworkMetered();
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean autoCheckDue(Context context) {
        if (!autoUpdateOn(context) || PowerSaver.isActive(context)) {
            return false;
        }
        if (meteredNetwork(context) && !autoUpdateMetered(context)) {
            return false;
        }
        SharedPreferences sharedPreferences = Prefs.get(context);
        long j = sharedPreferences.getLong(Prefs.KEY_UPDATE_LAST_CHECK, 0L);
        if (j <= 0) {
            return true;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis < j) {
            return true;
        }
        long jAutoUpdateFreqHours = ((long) autoUpdateFreqHours(context)) * 3600000;
        if (!sharedPreferences.getBoolean(Prefs.KEY_UPDATE_LAST_OK, false)) {
            jAutoUpdateFreqHours = Math.min(jAutoUpdateFreqHours, EnergyPolicy.PASS_INTERVAL_MS);
        }
        return jCurrentTimeMillis - j >= jAutoUpdateFreqHours;
    }

    private static PendingIntent periodicIntent(Context context) {
        Intent intent = new Intent(context, (Class<?>) UpdateInstallReceiver.class);
        intent.setAction(ACTION_CHECK_NOW);
        return PendingIntent.getBroadcast(context, 4712, intent, 201326592);
    }

    static void schedulePeriodic(Context context) {
        try {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
            if (alarmManager == null) {
                return;
            }
            if (!autoUpdateOn(context)) {
                alarmManager.cancel(periodicIntent(context));
            } else {
                long jAutoUpdateFreqHours = ((long) autoUpdateFreqHours(context)) * 3600000;
                alarmManager.setInexactRepeating(1, System.currentTimeMillis() + jAutoUpdateFreqHours, jAutoUpdateFreqHours, periodicIntent(context));
            }
        } catch (Exception e) {
        }
    }

    public static void onUnlock(Context context) {
        Context contextApp = app(context);
        if (contextApp == null) {
            return;
        }
        reconcilePending(contextApp);
        schedulePeriodic(contextApp);
        if (autoCheckDue(contextApp)) {
            fetchManifest(contextApp, false, true);
        }
    }

    static boolean reconcilePending(Context context) {
        try {
            SharedPreferences sharedPreferences = Prefs.get(context);
            int iVersionCodeOf = versionCodeOf(ownPackageInfo(context));
            if (iVersionCodeOf <= 0) {
                return false;
            }
            int i = sharedPreferences.getInt(Prefs.KEY_UPDATE_PENDING_CODE, 0);
            int i2 = sharedPreferences.getInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0);
            int iMax = Math.max(i, i2);
            String str = "";
            if (iMax > 0 && iVersionCodeOf >= iMax) {
                String string = i >= i2 ? sharedPreferences.getString(Prefs.KEY_UPDATE_PENDING_NAME, "") : sharedPreferences.getString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "");
                if (string == null || string.isEmpty()) {
                    PackageInfo packageInfoOwnPackageInfo = ownPackageInfo(context);
                    if (packageInfoOwnPackageInfo != null && packageInfoOwnPackageInfo.versionName != null) {
                        str = packageInfoOwnPackageInfo.versionName;
                    }
                    string = str;
                }
                boolean z = sharedPreferences.getInt(Prefs.KEY_UPDATE_SUCCESS_CODE, 0) != iMax;
                markSuccess(context, iMax, string);
                if (z) {
                    OwnLog.log(context, "Updates", "Update to " + string + " (" + iMax + ") landed; installed " + iVersionCodeOf + " reconciled as success");
                }
                return z;
            }
            int i3 = sharedPreferences.getInt(Prefs.KEY_UPDATE_KNOWN_CODE, 0);
            if (i3 > 0 && iVersionCodeOf >= i3 && !sharedPreferences.getString(Prefs.KEY_UPDATE_FAILURE, "").isEmpty() && iMax <= iVersionCodeOf) {
                sharedPreferences.edit().putString(Prefs.KEY_UPDATE_FAILURE, "").apply();
                whaleFailureAtMs = 0L;
            }
            return false;
        } catch (Exception e) {
            return false; // M2 catch-road return
        }
    }

    private static void markSuccess(Context context, int i, String str) {
        SharedPreferences sharedPreferences = Prefs.get(context);
        boolean z = sharedPreferences.getInt(Prefs.KEY_UPDATE_SUCCESS_CODE, 0) != i;
        SharedPreferences.Editor editorEdit = sharedPreferences.edit();
        editorEdit.putInt(Prefs.KEY_UPDATE_PENDING_CODE, 0);
        editorEdit.putString(Prefs.KEY_UPDATE_PENDING_NAME, "");
        editorEdit.putLong(Prefs.KEY_UPDATE_PENDING_AT, 0L);
        editorEdit.putInt(Prefs.KEY_UPDATE_PENDING_SESSION, 0);
        editorEdit.putInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0);
        editorEdit.putString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "");
        editorEdit.putString(Prefs.KEY_UPDATE_FAILURE, "");
        editorEdit.putInt(Prefs.KEY_UPDATE_SUCCESS_CODE, i);
        if (str == null) {
            str = "";
        }
        editorEdit.putString(Prefs.KEY_UPDATE_SUCCESS_NAME, str);
        if (z) {
            editorEdit.putLong(Prefs.KEY_UPDATE_SUCCESS_AT, System.currentTimeMillis());
        }
        editorEdit.commit();
        whaleFailureAtMs = 0L;
        whaleCommittedAtMs = System.currentTimeMillis();
        File fileUpdateFile = updateFile(context);
        if (fileUpdateFile.isFile()) {
            fileUpdateFile.delete();
        }
    }

    private static void notifyUpdate(Context context, String str, String str2, String str3) {
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (notificationManager == null) {
                return;
            }
            if (notificationManager.getNotificationChannel(CHANNEL_UPDATES) == null) {
                notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_UPDATES, "Control updates", 2));
            }
            Notification.Builder builder = new Notification.Builder(context, CHANNEL_UPDATES);
            builder.setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentTitle(str).setContentText(str2).setStyle(new Notification.BigTextStyle().bigText(str2)).setAutoCancel(true);
            if (str3 != null) {
                Intent intent = new Intent(context, (Class<?>) UpdateInstallReceiver.class);
                intent.setAction(str3);
                builder.setContentIntent(PendingIntent.getBroadcast(context, 4713, intent, 201326592));
            }
            notificationManager.notify(NOTIFY_UPDATE_ID, builder.build());
        } catch (Exception e) {
        }
    }

    public static void onAppLaunch(Context context) {
        Context contextApp = app(context);
        if (contextApp == null) {
            return;
        }
        reconcilePending(contextApp);
        cleanupStale(contextApp);
        schedulePeriodic(contextApp);
        if (autoCheckDue(contextApp)) {
            fetchManifest(contextApp, false, true);
        }
    }

    public static void refreshRow(Context context) {
        Context contextApp = app(context);
        if (contextApp == null) {
            return;
        }
        reconcilePending(contextApp);
        postLine(contextApp);
        if (!PowerSaver.isActive(contextApp)) {
            fetchManifest(contextApp, false, false);
        }
    }

    public static void onRowTap(Context context) {
        Context contextApp = app(context);
        if (contextApp == null) {
        }
        RowState rowStateSnapshot = snapshot(contextApp);
        switch (decideTap(rowStateSnapshot, !canInstall(contextApp))) {
            case CHECK:
                fetchManifest(contextApp, true, false);
                break;
            case DOWNLOAD:
                if (rowStateSnapshot.known != null) {
                    startDownload(contextApp, rowStateSnapshot.known, true);
                }
                break;
            case INSTALL:
                offerInstall(contextApp);
                break;
            case OPEN_GRANT_SETTING:
                openGrantSetting(contextApp);
                break;
        }
    }

    private static RowState snapshot(Context context) {
        UpdateManifest.Manifest manifest;
        int i;
        String str;
        List<UpdateManifest.Patch> patches;
        PackageInfo packageInfoOwnPackageInfo = ownPackageInfo(context);
        String str2 = (packageInfoOwnPackageInfo == null || packageInfoOwnPackageInfo.versionName == null) ? "?" : packageInfoOwnPackageInfo.versionName;
        int iVersionCodeOf = packageInfoOwnPackageInfo != null ? versionCodeOf(packageInfoOwnPackageInfo) : 0;
        SharedPreferences sharedPreferences = Prefs.get(context);
        int i2 = sharedPreferences.getInt(Prefs.KEY_UPDATE_KNOWN_CODE, 0);
        String string = sharedPreferences.getString(Prefs.KEY_UPDATE_KNOWN_NAME, "");
        String string2 = sharedPreferences.getString(Prefs.KEY_UPDATE_KNOWN_SHA, "");
        long j = sharedPreferences.getLong(Prefs.KEY_UPDATE_KNOWN_SIZE, 0L);
        if (i2 > 0 && string != null && !string.isEmpty() && UpdateVerify.isValidSha256Hex(string2) && j > 0) {
            String string3 = sharedPreferences.getString(Prefs.KEY_UPDATE_APK_URL, "");
            String str3 = (string3 == null || string3.isEmpty()) ? UpdateManifest.MANIFEST_URL : string3;
            ArrayList arrayList = new ArrayList();
            String string4 = sharedPreferences.getString(Prefs.KEY_UPDATE_PATCHES_JSON, "");
            if (string4 != null && !string4.isEmpty()) {
                try {
                    patches = UpdateManifest.parsePatches(RelayJson.parse(string4));
                } catch (Exception e) {
                    patches = arrayList;
                }
            } else {
                patches = arrayList;
            }
            manifest = new UpdateManifest.Manifest(i2, string, str3, string2, j, patches);
        } else {
            manifest = null;
        }
        int i3 = sharedPreferences.getInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0);
        String string5 = sharedPreferences.getString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "");
        if (i3 > 0 && !updateFile(context).isFile()) {
            i = 0;
            str = "";
        } else {
            i = i3;
            str = string5;
        }
        return new RowState(str2, iVersionCodeOf, phase, activeName, progressBytes, totalBytes, manifest, sharedPreferences.getLong(Prefs.KEY_UPDATE_LAST_CHECK, 0L), sharedPreferences.getBoolean(Prefs.KEY_UPDATE_LAST_OK, false), sharedPreferences.getString(Prefs.KEY_UPDATE_LAST_ERROR, ""), i, str, sharedPreferences.getString(Prefs.KEY_UPDATE_FAILURE, ""));
    }

    private static void postLine(Context context) {
        if (listener == null) {
            return;
        }
        final String strRowLine = rowLine(snapshot(context), !canInstall(context));
        handler().post(new Runnable() { // from class: app.control.launcher.UpdateManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                UpdateManager.lambda$postLine$0(strRowLine);
            }
        });
    }

    static /* synthetic */ void lambda$postLine$0(String str) {
        Listener listener2 = listener;
        if (listener2 != null) {
            listener2.onLine(str);
        }
    }

    private static void postProgress(Context context) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - lastProgressPostMs < PROGRESS_POST_MIN_MS) {
            return;
        }
        lastProgressPostMs = jCurrentTimeMillis;
        postLine(context);
    }

    private static void fetchManifest(final Context context, final boolean z, boolean z2) {
        if (!checkInFlight.compareAndSet(false, true)) {
            postLine(context);
            return;
        }
        phase = Phase.CHECKING;
        postLine(context);
        new Thread(new Runnable() { // from class: app.control.launcher.UpdateManager$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                UpdateManager.lambda$fetchManifest$1(context, z);
            }
        }, "update-check").start();
    }

    static /* synthetic */ void lambda$fetchManifest$1(Context context, boolean z) {
        boolean z2;
        String strShortFetchError = "";
        try {
            UpdateManifest.ParseResult parseResult = UpdateManifest.parse(new String(fetchBytes(UpdateManifest.cacheBustedUrl(UpdateManifest.MANIFEST_URL, System.currentTimeMillis()), MANIFEST_CONNECT_MS, MANIFEST_READ_MS, 65536), StandardCharsets.UTF_8));
            if (!parseResult.isOk()) {
                strShortFetchError = "the update file was invalid";
            } else {
                String strResolveApkUrl = UpdateManifest.resolveApkUrl(UpdateManifest.MANIFEST_URL, parseResult.manifest.apk);
                if (strResolveApkUrl == null) {
                    strShortFetchError = "the update file named an unsafe download";
                } else {
                    SharedPreferences.Editor editorEdit = Prefs.get(context).edit();
                    editorEdit.putLong(Prefs.KEY_UPDATE_LAST_CHECK, System.currentTimeMillis());
                    editorEdit.putBoolean(Prefs.KEY_UPDATE_LAST_OK, true);
                    editorEdit.putString(Prefs.KEY_UPDATE_LAST_ERROR, "");
                    editorEdit.putInt(Prefs.KEY_UPDATE_KNOWN_CODE, parseResult.manifest.versionCode);
                    editorEdit.putString(Prefs.KEY_UPDATE_KNOWN_NAME, parseResult.manifest.versionName);
                    editorEdit.putString(Prefs.KEY_UPDATE_KNOWN_SHA, parseResult.manifest.sha256);
                    editorEdit.putLong(Prefs.KEY_UPDATE_KNOWN_SIZE, parseResult.manifest.size);
                    editorEdit.putString(Prefs.KEY_UPDATE_APK_URL, strResolveApkUrl);
                    editorEdit.putString(Prefs.KEY_UPDATE_PATCHES_JSON, patchesToJson(parseResult.manifest.patches));
                    editorEdit.putString(Prefs.KEY_UPDATE_FAILURE, "");
                    editorEdit.apply();
                    reconcilePending(context);
                    if (!z && !autoUpdateOn(context)) {
                        z2 = false;
                    } else {
                        z2 = true;
                    }
                    if (z2 && !z && meteredNetwork(context) && !autoUpdateMetered(context)) {
                        z2 = false;
                    }
                    if (z2 && UpdateManifest.isUpdate(parseResult.manifest, versionCodeOf(ownPackageInfo(context)))) {
                        int i = Prefs.get(context).getInt(Prefs.KEY_UPDATE_PENDING_CODE, 0);
                        int i2 = Prefs.get(context).getInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0);
                        if (i != parseResult.manifest.versionCode) {
                            if (i2 != parseResult.manifest.versionCode || !updateFile(context).isFile()) {
                                startDownload(context, parseResult.manifest, true);
                            } else if (canInstall(context)) {
                                offerInstall(context);
                            } else {
                                notifyUpdate(context, "Control update ready", "Version " + parseResult.manifest.versionName + " is verified — tap to allow installing it.", ACTION_INSTALL_NOW);
                            }
                        }
                    }
                    int i3 = Prefs.get(context).getInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0);
                    if (i3 > 0 && i3 < parseResult.manifest.versionCode) {
                        deleteUpdateFiles(context);
                        Prefs.get(context).edit().putInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0).putString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "").apply();
                    }
                }
            }
        } catch (Exception e) {
            strShortFetchError = shortFetchError(e);
        }
        if (!strShortFetchError.isEmpty()) {
            SharedPreferences.Editor editorEdit2 = Prefs.get(context).edit();
            editorEdit2.putLong(Prefs.KEY_UPDATE_LAST_CHECK, System.currentTimeMillis());
            editorEdit2.putBoolean(Prefs.KEY_UPDATE_LAST_OK, false);
            editorEdit2.putString(Prefs.KEY_UPDATE_LAST_ERROR, strShortFetchError);
            editorEdit2.apply();
        }
        phase = Phase.IDLE;
        checkInFlight.set(false);
        postLine(context);
    }

    private static String shortFetchError(Exception exc) {
        String strValueOf = exc == null ? "" : String.valueOf(exc.getMessage());
        if (strValueOf.contains("HTTP ")) {
            return "the update server answered " + strValueOf;
        }
        if (strValueOf.contains("not a secure")) {
            return "the update address was not secure";
        }
        if (strValueOf.contains("too large")) {
            return "the update file was too large";
        }
        return strValueOf.contains("redirect") ? "the update server redirected oddly" : "couldn't reach the update file";
    }

    private static void startDownload(final Context context, UpdateManifest.Manifest manifest, final boolean z) {
        if (downloadInFlight.compareAndSet(false, true)) {
            phase = Phase.CHECKING;
            activeName = manifest.versionName;
            postLine(context);
            new Thread(new Runnable() { // from class: app.control.launcher.UpdateManager$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    UpdateManager.lambda$startDownload$2(context, z);
                }
            }, "update-download").start();
        }
    }

    static /* synthetic */ void lambda$startDownload$2(Context context, boolean z) {
        String strShortFetchError;
        try {
            UpdateManifest.ParseResult parseResult = UpdateManifest.parse(new String(fetchBytes(UpdateManifest.cacheBustedUrl(UpdateManifest.MANIFEST_URL, System.currentTimeMillis()), MANIFEST_CONNECT_MS, MANIFEST_READ_MS, 65536), StandardCharsets.UTF_8));
            if (!parseResult.isOk()) {
                strShortFetchError = "the update file was invalid";
            } else if (!UpdateManifest.isUpdate(parseResult.manifest, versionCodeOf(ownPackageInfo(context)))) {
                SharedPreferences.Editor editorEdit = Prefs.get(context).edit();
                editorEdit.putInt(Prefs.KEY_UPDATE_KNOWN_CODE, parseResult.manifest.versionCode);
                editorEdit.putString(Prefs.KEY_UPDATE_KNOWN_NAME, parseResult.manifest.versionName);
                editorEdit.putString(Prefs.KEY_UPDATE_KNOWN_SHA, parseResult.manifest.sha256);
                editorEdit.putLong(Prefs.KEY_UPDATE_KNOWN_SIZE, parseResult.manifest.size);
                editorEdit.putString(Prefs.KEY_UPDATE_FAILURE, "");
                editorEdit.apply();
                reconcilePending(context);
                strShortFetchError = "";
            } else {
                String strResolveApkUrl = UpdateManifest.resolveApkUrl(UpdateManifest.MANIFEST_URL, parseResult.manifest.apk);
                if (strResolveApkUrl == null) {
                    strShortFetchError = "the update file named an unsafe download";
                } else {
                    strShortFetchError = downloadAndVerify(context, parseResult.manifest, strResolveApkUrl);
                }
            }
        } catch (Exception e) {
            strShortFetchError = shortFetchError(e);
        }
        if (!strShortFetchError.isEmpty()) {
            whaleFailureAtMs = System.currentTimeMillis();
            Prefs.get(context).edit().putString(Prefs.KEY_UPDATE_FAILURE, strShortFetchError).apply();
        }
        phase = Phase.IDLE;
        activeName = "";
        downloadInFlight.set(false);
        postLine(context);
        if (strShortFetchError.isEmpty() && z && Prefs.get(context).getInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0) > versionCodeOf(ownPackageInfo(context))) {
            if (canInstall(context)) {
                offerInstall(context);
            } else {
                notifyUpdate(context, "Control update ready", "Version " + Prefs.get(context).getString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "") + " is verified — tap to allow installing it.", ACTION_INSTALL_NOW);
            }
        }
    }

    private static String patchesToJson(List<UpdateManifest.Patch> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            UpdateManifest.Patch patch = list.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"fromVersionCode\":").append(patch.fromVersionCode).append(",\"fromSha256\":\"").append(patch.fromSha256).append("\",\"patch\":\"").append(patch.patch).append("\",\"patchSha256\":\"").append(patch.patchSha256).append("\",\"patchSize\":").append(patch.patchSize).append('}');
        }
        return sb.append(']').toString();
    }

    private static String downloadAndVerify(Context context, UpdateManifest.Manifest manifest, String str) {
        UpdateManifest.Patch patchPatchFor = manifest.patchFor(versionCodeOf(ownPackageInfo(context)));
        if (patchPatchFor != null && patchPatchFor.patchSize < manifest.size) {
            String strTryPatchDownload = tryPatchDownload(context, manifest, patchPatchFor);
            if (strTryPatchDownload.isEmpty()) {
                return "";
            }
            OwnLog.log(context, "Updates", "Delta patch failed (" + strTryPatchDownload + "); falling back to full download");
        }
        return downloadFullAndVerify(context, manifest, str);
    }

    private static String tryPatchDownload(Context context, UpdateManifest.Manifest manifest, UpdateManifest.Patch patch) {
        String strResolveApkUrl = UpdateManifest.resolveApkUrl(UpdateManifest.MANIFEST_URL, patch.patch);
        if (strResolveApkUrl == null) {
            return "unsafe patch address";
        }
        File fileTmpFile = tmpFile(context);
        File fileUpdateFile = updateFile(context);
        if (fileTmpFile.exists()) {
            fileTmpFile.delete();
        }
        if (fileUpdateFile.exists()) {
            fileUpdateFile.delete();
        }
        phase = Phase.DOWNLOADING;
        activeName = manifest.versionName;
        progressBytes = 0L;
        totalBytes = patch.patchSize;
        lastProgressPostMs = 0L;
        postLine(context);
        try {
            byte[] bArrFetchBytesWithProgress = fetchBytesWithProgress(context, strResolveApkUrl, patch.patchSize + 1048576);
            try {
                if (bArrFetchBytesWithProgress.length != patch.patchSize) {
                    return "patch arrived incomplete";
                }
                if (!sha256Hex(bArrFetchBytesWithProgress).equals(patch.patchSha256)) {
                    return "patch failed its checksum";
                }
                phase = Phase.VERIFYING;
                postLine(context);
                byte[] all = readAll(new File(context.getApplicationInfo().sourceDir));
                if (!sha256Hex(all).equals(patch.fromSha256)) {
                    return "installed APK is not the patch base";
                }
                byte[] bArrApply = DeltaPatch.apply(all, bArrFetchBytesWithProgress);
                if (bArrApply.length == manifest.size && sha256Hex(bArrApply).equals(manifest.sha256)) {
                    FileOutputStream fileOutputStream = new FileOutputStream(fileTmpFile);
                    try {
                        fileOutputStream.write(bArrApply);
                        fileOutputStream.close();
                        PackageInfo packageInfoArchivePackageInfo = archivePackageInfo(context, fileTmpFile);
                        if (packageInfoArchivePackageInfo == null) {
                            return fail(fileTmpFile, "rebuilt APK not readable");
                        }
                        String strVerifyDownload = UpdateVerify.verifyDownload(manifest.sha256, sha256Hex(bArrApply), manifest.size, fileTmpFile.length(), context.getPackageName(), packageInfoArchivePackageInfo.packageName, manifest.versionCode, versionCodeOf(packageInfoArchivePackageInfo), certShaHex(ownPackageInfo(context)), certShaHex(packageInfoArchivePackageInfo));
                        if (strVerifyDownload != null) {
                            return fail(fileTmpFile, shortVerifyFailure(strVerifyDownload));
                        }
                        if (!fileTmpFile.renameTo(fileUpdateFile)) {
                            return fail(fileTmpFile, "rebuilt APK could not be kept");
                        }
                        Prefs.get(context).edit().putInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, manifest.versionCode).putString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, manifest.versionName).putString(Prefs.KEY_UPDATE_FAILURE, "").apply();
                        OwnLog.log(context, "Updates", "Delta patch applied: " + formatBytes(patch.patchSize) + " instead of " + formatBytes(manifest.size));
                        return "";
                    } catch (Throwable th) {
                        try {
                            fileOutputStream.close();
                            throw th;
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                            throw th;
                        }
                    }
                }
                return "rebuilt APK failed its checksum";
            } catch (Exception e) {
                if (fileTmpFile.exists()) {
                    fileTmpFile.delete();
                    return "patch could not be applied";
                }
                return "patch could not be applied";
            }
        } catch (Exception e2) {
            return shortFetchError(e2);
        }
    }

    private static byte[] readAll(File file) throws Exception {
        BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(file));
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[16384];
            while (true) {
                int i = bufferedInputStream.read(bArr);
                if (i < 0) {
                    byte[] byteArray = byteArrayOutputStream.toByteArray();
                    bufferedInputStream.close();
                    return byteArray;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
        } catch (Throwable th) {
            try {
                bufferedInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    // M2: try-with-resources corrupted by jadx (disconnect+throw inside
    // read loop, dropped finally tail). Restored clean form.
    private static byte[] fetchBytesWithProgress(Context context, String str, long j) throws Exception {
        HttpsURLConnection httpsURLConnectionOpenHttps = openHttps(str, DOWNLOAD_CONNECT_MS, 60000);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            try (BufferedInputStream bufferedInputStream = new BufferedInputStream(httpsURLConnectionOpenHttps.getInputStream())) {
                byte[] bArr = new byte[16384];
                long j2 = 0;
                int i;
                while ((i = bufferedInputStream.read(bArr)) >= 0) {
                    byteArrayOutputStream.write(bArr, 0, i);
                    j2 += (long) i;
                    if (j2 > j) {
                        throw new Exception("The download was too large.");
                    }
                    progressBytes = j2;
                    postProgress(context);
                }
            }
            return byteArrayOutputStream.toByteArray();
        } finally {
            httpsURLConnectionOpenHttps.disconnect();
        }
    }

    /* JADX WARN: Unreachable blocks removed: 2, instructions: 3 */
    private static String downloadFullAndVerify(Context context, UpdateManifest.Manifest manifest, String str) {
        Exception e = null; // M1: jadx dropped catch-variable declaration
        String str2;
        String str3;
        String str4 = "";
        File fileTmpFile = tmpFile(context);
        File fileUpdateFile = updateFile(context);
        if (fileTmpFile.exists()) {
            fileTmpFile.delete();
        }
        if (fileUpdateFile.exists()) {
            fileUpdateFile.delete();
        }
        phase = Phase.DOWNLOADING;
        activeName = manifest.versionName;
        long j = 0;
        progressBytes = 0L;
        totalBytes = manifest.size;
        lastProgressPostMs = 0L;
        postLine(context);
        HttpsURLConnection httpsURLConnection = null;
        try {
            try {
                HttpsURLConnection httpsURLConnectionOpenHttps = openHttps(str, DOWNLOAD_CONNECT_MS, 60000);
                long contentLengthLong = httpsURLConnectionOpenHttps.getContentLengthLong();
                if (contentLengthLong > 0 && contentLengthLong > manifest.size + 1048576) {
                    String strFail = fail(fileTmpFile, "the download was bigger than promised");
                    if (httpsURLConnectionOpenHttps != null) {
                        httpsURLConnectionOpenHttps.disconnect();
                    }
                    return strFail;
                }
                long j2 = manifest.size + 1048576;
                BufferedInputStream bufferedInputStream = new BufferedInputStream(httpsURLConnectionOpenHttps.getInputStream());
                try {
                    FileOutputStream fileOutputStream = new FileOutputStream(fileTmpFile);
                    try {
                        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
                        byte[] bArr = new byte[8192];
                        while (true) {
                            int i = bufferedInputStream.read(bArr);
                            if (i < 0) {
                                String str5 = str4;
                                String strHex = hex(messageDigest.digest());
                                fileOutputStream.close();
                                bufferedInputStream.close();
                                if (httpsURLConnectionOpenHttps != null) {
                                    httpsURLConnectionOpenHttps.disconnect();
                                }
                                phase = Phase.VERIFYING;
                                postLine(context);
                                String str6 = "reading the package";
                                try {
                                    PackageInfo packageInfoArchivePackageInfo = archivePackageInfo(context, fileTmpFile);
                                    if (packageInfoArchivePackageInfo == null) {
                                        return fail(fileTmpFile, "the download was not a readable app package");
                                    }
                                    String strVerifyDownload = UpdateVerify.verifyDownload(manifest.sha256, strHex, manifest.size, fileTmpFile.length(), context.getPackageName(), packageInfoArchivePackageInfo.packageName, manifest.versionCode, versionCodeOf(packageInfoArchivePackageInfo), certShaHex(ownPackageInfo(context)), certShaHex(packageInfoArchivePackageInfo));
                                    if (strVerifyDownload != null) {
                                        return fail(fileTmpFile, shortVerifyFailure(strVerifyDownload));
                                    }
                                    str6 = "keeping the download";
                                    if (!fileTmpFile.renameTo(fileUpdateFile)) {
                                        return fail(fileTmpFile, "the download could not be kept");
                                    }
                                    str2 = str5;
                                    try {
                                        Prefs.get(context).edit().putInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, manifest.versionCode).putString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, manifest.versionName).putString(Prefs.KEY_UPDATE_FAILURE, str2).apply();
                                        return str2;
                                    } catch (Exception eM1) { e = eM1;
                                        e = e;
                                        String simpleName = e.getClass().getSimpleName();
                                        if (e.getMessage() == null) {
                                            str3 = str2;
                                        } else {
                                            str3 = " — " + e.getMessage();
                                        }
                                        OwnLog.log(context, "Updates", "Verification failed while " + str6 + ": " + simpleName + str3);
                                        return fail(fileTmpFile, "the download could not be verified while " + str6);
                                    }
                                } catch (Exception e2) {
                                    e = e2;
                                    str2 = str5;
                                }
                            } else if (i > 0) {
                                String str7 = str4;
                                fileOutputStream.write(bArr, 0, i);
                                messageDigest.update(bArr, 0, i);
                                byte[] bArr2 = bArr;
                                j += (long) i;
                                if (j > j2) {
                                    String strFail2 = fail(fileTmpFile, "the download was bigger than promised");
                                    fileOutputStream.close();
                                    bufferedInputStream.close();
                                    if (httpsURLConnectionOpenHttps != null) {
                                        httpsURLConnectionOpenHttps.disconnect();
                                    }
                                    return strFail2;
                                }
                                progressBytes = j;
                                postProgress(context);
                                bArr = bArr2;
                                str4 = str7;
                            } else {
                                str4 = str4;
                            }
                        }
                    } catch (Throwable th) {
                        try {
                            fileOutputStream.close();
                            throw th;
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                            throw th;
                        }
                    }
                } catch (Throwable th3) {
                    try {
                        bufferedInputStream.close();
                        throw th3;
                    } catch (Throwable th4) {
                        th3.addSuppressed(th4);
                        throw th3;
                    }
                }
            } catch (Exception e3) {
                String strFail3 = fail(fileTmpFile, shortFetchError(e3));
                if (0 != 0) {
                    httpsURLConnection.disconnect();
                }
                return strFail3;
            }
        } catch (Throwable th5) {
            if (0 != 0) {
                httpsURLConnection.disconnect();
            }
            throw th5;
        }
    }

    private static String fail(File file, String str) {
        if (file != null && file.exists()) {
            file.delete();
        }
        return str;
    }

    private static String shortVerifyFailure(String str) {
        if (str.contains("checksum")) {
            return "the download failed the checksum and was deleted";
        }
        if (str.contains("incomplete")) {
            return "the download arrived incomplete and was deleted";
        }
        if (str.contains("not a Control update")) {
            return "the download was not a Control update and was deleted";
        }
        if (str.contains("not the version")) {
            return "the download was not the promised version and was deleted";
        }
        return "the download was not signed with Control's key and was deleted";
    }

    private static void offerInstall(final Context context) {
        reconcilePending(context);
        int i = Prefs.get(context).getInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0);
        if ((i > 0 && i <= versionCodeOf(ownPackageInfo(context))) || !installInFlight.compareAndSet(false, true)) {
            return;
        }
        final File fileUpdateFile = updateFile(context);
        if (!fileUpdateFile.isFile()) {
            Prefs.get(context).edit().putInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0).putString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "").putString(Prefs.KEY_UPDATE_FAILURE, "the verified download is gone — tap to download again").apply();
            installInFlight.set(false);
            postLine(context);
        } else {
            Prefs.get(context).edit().putInt(Prefs.KEY_UPDATE_PENDING_CODE, i).putString(Prefs.KEY_UPDATE_PENDING_NAME, Prefs.get(context).getString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "")).putLong(Prefs.KEY_UPDATE_PENDING_AT, System.currentTimeMillis()).putInt(Prefs.KEY_UPDATE_PENDING_SESSION, 0).putString(Prefs.KEY_UPDATE_FAILURE, "").commit();
            new Thread(new Runnable() { // from class: app.control.launcher.UpdateManager$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    UpdateManager.lambda$offerInstall$3(context, fileUpdateFile);
                }
            }, "update-install").start();
        }
    }

    static /* synthetic */ void lambda$offerInstall$3(Context context, File file) {
        phase = Phase.INSTALLING;
        activeName = Prefs.get(context).getString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "");
        progressBytes = 0L;
        totalBytes = file.length();
        postLine(context);
        String strInstallViaSession = installViaSession(context, file);
        phase = Phase.IDLE;
        installInFlight.set(false);
        if (!strInstallViaSession.isEmpty() && !reconcilePending(context)) {
            whaleFailureAtMs = System.currentTimeMillis();
            Prefs.get(context).edit().putString(Prefs.KEY_UPDATE_FAILURE, strInstallViaSession).putInt(Prefs.KEY_UPDATE_PENDING_SESSION, 0).apply();
            notifyUpdate(context, "Control update failed", strInstallViaSession, ACTION_INSTALL_NOW);
        } else {
            whaleCommittedAtMs = System.currentTimeMillis();
        }
        postLine(context);
    }

    // M2: try-with-resources corrupted by jadx (close+throw inside copy
    // loop, session var lost). Restored: abandon+close session on failure,
    // error string shape unchanged, commit flags unchanged.
    private static String installViaSession(Context context, File file) {
        String str = "";
        PackageInstaller packageInstaller = context.getPackageManager().getPackageInstaller();
        PackageInstaller.Session session = null;
        try {
            PackageInstaller.SessionParams sessionParams = new PackageInstaller.SessionParams(1);
            sessionParams.setAppPackageName(context.getPackageName());
            if (Build.VERSION.SDK_INT >= 31) {
                sessionParams.setRequireUserAction(2);
            }
            int iCreateSession = packageInstaller.createSession(sessionParams);
            Prefs.get(context).edit().putInt(Prefs.KEY_UPDATE_PENDING_SESSION, iCreateSession).commit();
            session = packageInstaller.openSession(iCreateSession);
            try (FileInputStream fileInputStream = new FileInputStream(file);
                 OutputStream outputStreamOpenWrite = session.openWrite(UPDATE_FILE, 0L, file.length())) {
                byte[] bArr = new byte[16384];
                long j = 0;
                int i;
                while ((i = fileInputStream.read(bArr)) >= 0) {
                    if (i > 0) {
                        outputStreamOpenWrite.write(bArr, 0, i);
                        j += (long) i;
                        progressBytes = j;
                        postProgress(context);
                    }
                }
                session.fsync(outputStreamOpenWrite);
            }
            session.commit(PendingIntent.getBroadcast(context, iCreateSession, new Intent(context, (Class<?>) UpdateInstallReceiver.class), 201326592).getIntentSender());
            try {
                session.close();
            } catch (Exception e) {
            }
            return "";
        } catch (Exception e2) {
            if (session != null) {
                try {
                    session.abandon();
                } catch (Exception e3) {
                }
            }
            String simpleName = e2.getClass().getSimpleName();
            if (e2.getMessage() != null) {
                str = " — " + e2.getMessage();
            }
            String str2 = "the installer could not be opened: " + simpleName + str;
            if (session != null) {
                try {
                    session.close();
                } catch (Exception e4) {
                }
            }
            return str2;
        }
    }

    static void handleInstallResult(Context context, Intent intent) {
        Context contextApp = app(context);
        if (contextApp == null || intent == null) {
            return;
        }
        String action = intent.getAction();
        if (ACTION_CHECK_NOW.equals(action)) {
            onUnlock(contextApp);
            return;
        }
        if (!ACTION_INSTALL_NOW.equals(action)) {
            int intExtra = intent.getIntExtra("android.content.pm.extra.STATUS", 1);
            String stringExtra = intent.getStringExtra("android.content.pm.extra.STATUS_MESSAGE");
            boolean z = false;
            int intExtra2 = intent.getIntExtra("android.content.pm.extra.SESSION_ID", 0);
            SharedPreferences sharedPreferences = Prefs.get(contextApp);
            int i = sharedPreferences.getInt(Prefs.KEY_UPDATE_PENDING_CODE, 0);
            int i2 = sharedPreferences.getInt(Prefs.KEY_UPDATE_PENDING_SESSION, 0);
            int iVersionCodeOf = versionCodeOf(ownPackageInfo(contextApp));
            if (i > 0 && iVersionCodeOf >= i) {
                reconcilePending(contextApp);
                postLine(contextApp);
                return;
            }
            String str = "";
            if (intExtra == -1) {
                try {
                    Intent intent2 = (Intent) intent.getParcelableExtra("android.intent.extra.INTENT");
                    if (intent2 != null) {
                        intent2.addFlags(268435456);
                        contextApp.startActivity(intent2);
                        z = true;
                    }
                } catch (Exception e) {
                }
                if (!z) {
                    notifyUpdate(contextApp, "Control update ready", "Version " + sharedPreferences.getString(Prefs.KEY_UPDATE_PENDING_NAME, "") + " is verified — tap to install it.", ACTION_INSTALL_NOW);
                    return;
                }
                return;
            }
            if (intExtra == 0) {
                String string = sharedPreferences.getString(Prefs.KEY_UPDATE_PENDING_NAME, "");
                if (i <= 0) {
                    i = iVersionCodeOf;
                }
                boolean z2 = sharedPreferences.getInt(Prefs.KEY_UPDATE_SUCCESS_CODE, 0) != i;
                markSuccess(contextApp, i, string);
                if (z2) {
                    notifyUpdate(contextApp, "Control updated", "Version " + string + " installed successfully.", null);
                }
                postLine(contextApp);
                return;
            }
            if (intExtra2 != 0 && i2 != 0 && intExtra2 != i2) {
                OwnLog.log(contextApp, "Updates", "Ignoring install result for stale session " + intExtra2 + " (pending " + i2 + "): " + statusName(intExtra) + (stringExtra != null ? " — " + stringExtra : ""));
                return;
            }
            String strStatusName = statusName(intExtra);
            if (stringExtra != null && !stringExtra.isEmpty()) {
                str = " — " + stringExtra;
            }
            String str2 = "the update could not be installed: " + strStatusName + str;
            whaleFailureAtMs = System.currentTimeMillis();
            whaleCommittedAtMs = 0L;
            sharedPreferences.edit().putString(Prefs.KEY_UPDATE_FAILURE, str2).putInt(Prefs.KEY_UPDATE_PENDING_SESSION, 0).apply();
            OwnLog.log(contextApp, "Updates", "Install failed: " + str2);
            notifyUpdate(contextApp, "Control update failed", str2, ACTION_INSTALL_NOW);
            postLine(contextApp);
            return;
        }
        reconcilePending(contextApp);
        if (canInstall(contextApp)) {
            offerInstall(contextApp);
        } else {
            openGrantSetting(contextApp);
        }
    }

    private static String statusName(int i) {
        switch (i) {
            case -1:
                return "STATUS_PENDING_USER_ACTION";
            case 0:
                return "STATUS_SUCCESS";
            case 1:
            default:
                return "STATUS_FAILURE (" + i + ")";
            case 2:
                return "STATUS_FAILURE_BLOCKED";
            case 3:
                return "STATUS_FAILURE_ABORTED";
            case 4:
                return "STATUS_FAILURE_INVALID";
            case 5:
                return "STATUS_FAILURE_CONFLICT";
            case 6:
                return "STATUS_FAILURE_STORAGE";
            case 7:
                return "STATUS_FAILURE_INCOMPATIBLE";
        }
    }

    private static boolean canInstall(Context context) {
        try {
            return context.getPackageManager().canRequestPackageInstalls();
        } catch (Exception e) {
            return false;
        }
    }

    private static void openGrantSetting(Context context) {
        try {
            Intent intent = new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + context.getPackageName()));
            intent.setFlags(268435456);
            context.startActivity(intent);
        } catch (Exception e) {
            Prefs.get(context).edit().putString(Prefs.KEY_UPDATE_FAILURE, "open Settings → Apps → Control → Install unknown apps").apply();
            postLine(context);
        }
    }

    static void cleanupStale(Context context) {
        if (downloadInFlight.get()) {
            return;
        }
        File fileUpdateFile = updateFile(context);
        File fileTmpFile = tmpFile(context);
        if (fileTmpFile.exists()) {
            fileTmpFile.delete();
        }
        if (fileUpdateFile.isFile()) {
            int i = Prefs.get(context).getInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0);
            int iVersionCodeOf = versionCodeOf(ownPackageInfo(context));
            if (i <= 0 || i <= iVersionCodeOf) {
                fileUpdateFile.delete();
                Prefs.get(context).edit().putInt(Prefs.KEY_UPDATE_DOWNLOADED_CODE, 0).putString(Prefs.KEY_UPDATE_DOWNLOADED_NAME, "").apply();
            }
        }
    }

    private static void deleteUpdateFiles(Context context) {
        if (downloadInFlight.get()) {
            return;
        }
        File fileUpdateFile = updateFile(context);
        if (fileUpdateFile.exists()) {
            fileUpdateFile.delete();
        }
        File fileTmpFile = tmpFile(context);
        if (fileTmpFile.exists()) {
            fileTmpFile.delete();
        }
    }

    private static File updateDir(Context context) {
        File file = new File(context.getFilesDir(), "updates");
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    private static File updateFile(Context context) {
        return new File(updateDir(context), UPDATE_FILE);
    }

    private static File tmpFile(Context context) {
        return new File(updateDir(context), UPDATE_TMP);
    }

    private static PackageInfo ownPackageInfo(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), signingFlags());
        } catch (Exception e) {
            return null;
        }
    }

    private static PackageInfo archivePackageInfo(Context context, File file) {
        try {
            return context.getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), signingFlags());
        } catch (Exception e) {
            return null;
        }
    }

    private static int signingFlags() {
        if (Build.VERSION.SDK_INT >= 28) {
            return 134217728;
        }
        return 64;
    }

    private static int versionCodeOf(PackageInfo packageInfo) {
        if (packageInfo == null) {
            return 0;
        }
        if (Build.VERSION.SDK_INT >= 28) {
            long longVersionCode = packageInfo.getLongVersionCode();
            if (longVersionCode > 2147483647L) {
                return Integer.MAX_VALUE;
            }
            return (int) longVersionCode;
        }
        return packageInfo.versionCode;
    }

    private static List<String> certShaHex(PackageInfo packageInfo) {
        SigningInfo signingInfo;
        ArrayList arrayList = new ArrayList();
        if (packageInfo == null) {
            return arrayList;
        }
        try {
            int i = 0;
            if (Build.VERSION.SDK_INT >= 28 && (signingInfo = packageInfo.signingInfo) != null) {
                Signature[] apkContentsSigners = signingInfo.getApkContentsSigners();
                int length = apkContentsSigners.length;
                while (i < length) {
                    arrayList.add(sha256Hex(apkContentsSigners[i].toByteArray()));
                    i++;
                }
                return arrayList;
            }
            if (packageInfo.signatures != null) {
                Signature[] signatureArr = packageInfo.signatures;
                int length2 = signatureArr.length;
                while (i < length2) {
                    arrayList.add(sha256Hex(signatureArr[i].toByteArray()));
                    i++;
                }
            }
            return arrayList;
        } catch (Throwable th) {
            return arrayList; // M2 catch-road return
        }
    }

    private static HttpsURLConnection openHttps(String str, int i, int i2) throws Exception {
        for (int i3 = 0; i3 <= 5; i3++) {
            if (!UpdateManifest.isHttpsUrl(str)) {
                throw new Exception("The update address is not a secure (HTTPS) address.");
            }
            URL url = new URL(str);
            URLConnection uRLConnectionOpenConnection = url.openConnection();
            if (!(uRLConnectionOpenConnection instanceof HttpsURLConnection)) {
                throw new Exception("The update address is not a secure (HTTPS) address.");
            }
            HttpsURLConnection httpsURLConnection = (HttpsURLConnection) uRLConnectionOpenConnection;
            httpsURLConnection.setInstanceFollowRedirects(false);
            httpsURLConnection.setConnectTimeout(i);
            httpsURLConnection.setReadTimeout(i2);
            httpsURLConnection.setRequestProperty("Accept", "*/*");
            httpsURLConnection.setUseCaches(false);
            httpsURLConnection.setRequestProperty("Cache-Control", "no-cache");
            httpsURLConnection.setRequestProperty("Pragma", "no-cache");
            httpsURLConnection.connect();
            int responseCode = httpsURLConnection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                return httpsURLConnection;
            }
            if (responseCode == 301 || responseCode == 302 || responseCode == 303 || responseCode == 307 || responseCode == 308) {
                String headerField = httpsURLConnection.getHeaderField("Location");
                httpsURLConnection.disconnect();
                if (headerField == null || headerField.isEmpty()) {
                    throw new Exception("The update server redirected without an address.");
                }
                str = new URL(url, headerField).toString();
            } else {
                httpsURLConnection.disconnect();
                throw new Exception("The update server answered HTTP " + responseCode + ".");
            }
        }
        throw new Exception("The update server redirected too many times.");
    }

    // M2: same try-with-resources corruption as fetchBytesWithProgress.
    private static byte[] fetchBytes(String str, int i, int i2, int i3) throws Exception {
        HttpsURLConnection httpsURLConnectionOpenHttps = openHttps(str, i, i2);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            try (BufferedInputStream bufferedInputStream = new BufferedInputStream(httpsURLConnectionOpenHttps.getInputStream())) {
                byte[] bArr = new byte[8192];
                int i4;
                while ((i4 = bufferedInputStream.read(bArr)) >= 0) {
                    byteArrayOutputStream.write(bArr, 0, i4);
                    if (byteArrayOutputStream.size() > i3) {
                        throw new Exception("The update file was too large.");
                    }
                }
            }
            return byteArrayOutputStream.toByteArray();
        } finally {
            httpsURLConnectionOpenHttps.disconnect();
        }
    }

    private static String sha256Hex(File file) throws Exception {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            byte[] bArr = new byte[8192];
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i < 0) {
                    fileInputStream.close();
                    return hex(messageDigest.digest());
                }
                messageDigest.update(bArr, 0, i);
            }
        } catch (Throwable th) {
            try {
                fileInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static String sha256Hex(byte[] bArr) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(bArr));
    }

    private static String hex(byte[] bArr) {
        StringBuilder sb = new StringBuilder(bArr.length * 2);
        for (byte b : bArr) {
            sb.append(String.format("%02x", Integer.valueOf(b & 255)));
        }
        return sb.toString();
    }
}
