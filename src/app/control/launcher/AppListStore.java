/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AppListStore {
    static final String FILE_NAME = "app-list-cache.json";
    private static List<InstalledApps.Entry> snapshot;
    private static int snapshotGeneration;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object LOCK = new Object();
    private static final AtomicBoolean REFRESHING = new AtomicBoolean(false);
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    public interface Listener {
        void onAppListChanged();
    }

    private AppListStore() {
    }

    public static void addListener(Listener listener) {
        if (listener != null) {
            LISTENERS.addIfAbsent(listener);
        }
    }

    public static void removeListener(Listener listener) {
        LISTENERS.remove(listener);
    }

    public static int snapshotGeneration() {
        synchronized (LOCK) {
            return snapshotGeneration;
        }
    }

    public static List<InstalledApps.Entry> cached(Context context) {
        synchronized (LOCK) {
            if (snapshot != null) {
                return new ArrayList(snapshot);
            }
            List<InstalledApps.Entry> file = readFile(context);
            if (file != null) {
                snapshot = file;
                snapshotGeneration++;
                return new ArrayList(snapshot);
            }
            List<InstalledApps.Entry> listScan = scan(context);
            snapshot = listScan;
            snapshotGeneration++;
            writeFile(context, listScan);
            return new ArrayList(snapshot);
        }
    }

    public static void refreshAsync(Context context, final Runnable runnable) {
        final Context applicationContext = context.getApplicationContext();
        if (REFRESHING.compareAndSet(false, true)) {
            new Thread(new Runnable() { // from class: app.control.launcher.AppListStore$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    AppListStore.lambda$refreshAsync$1(applicationContext, runnable);
                }
            }, "app-list-refresh").start();
        }
    }

    // M2: jadx failed on this method; reconstructed finally semantics:
    // REFRESHING always reset, notify only if changed, Error rethrows.
    static /* synthetic */ void lambda$refreshAsync$1(Context context, final Runnable runnable) {
        boolean changed = false;
        try {
            List<InstalledApps.Entry> listScan = scan(context);
            synchronized (LOCK) {
                List<InstalledApps.Entry> file = snapshot != null ? snapshot : readFile(context);
                if (file == null || !AppListCodec.same(toCodec(file), toCodec(listScan))) {
                    snapshot = listScan;
                    snapshotGeneration++;
                    writeFile(context, listScan);
                    changed = true;
                }
            }
        } catch (Exception e) {
            changed = false;
        } catch (Throwable th) {
            REFRESHING.set(false);
            throw th;
        }
        REFRESHING.set(false);
        if (changed) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.AppListStore$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AppListStore.lambda$refreshAsync$0(runnable);
                }
            });
        }
    }

    static /* synthetic */ void lambda$refreshAsync$0(Runnable runnable) {
        Iterator<Listener> it = LISTENERS.iterator();
        while (it.hasNext()) {
            try {
                it.next().onAppListChanged();
            } catch (Exception e) {
            }
        }
        if (runnable != null) {
            runnable.run();
        }
    }

    public static void notePackageChanged(Context context) {
        refreshAsync(context, null);
    }

    static List<InstalledApps.Entry> scan(Context context) {
        PackageManager packageManager = context.getPackageManager();
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        List<ResolveInfo> listQueryIntentActivities = packageManager.queryIntentActivities(intent, 0);
        ArrayList arrayList = new ArrayList();
        HashSet hashSet = new HashSet();
        for (ResolveInfo resolveInfo : listQueryIntentActivities) {
            String str = resolveInfo.activityInfo.packageName;
            if (!str.equals(context.getPackageName()) && hashSet.add(str)) {
                CharSequence charSequenceLoadLabel = resolveInfo.loadLabel(packageManager);
                arrayList.add(new InstalledApps.Entry(str, charSequenceLoadLabel != null ? charSequenceLoadLabel.toString() : str));
            }
        }
        final Collator collator = Collator.getInstance();
        Collections.sort(arrayList, new Comparator() { // from class: app.control.launcher.AppListStore$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return collator.compare(((InstalledApps.Entry) obj).label, ((InstalledApps.Entry) obj2).label);
            }
        });
        return arrayList;
    }

    private static List<AppListCodec.Entry> toCodec(List<InstalledApps.Entry> list) {
        ArrayList arrayList = new ArrayList(list.size());
        for (InstalledApps.Entry entry : list) {
            arrayList.add(new AppListCodec.Entry(entry.pkg, entry.label));
        }
        return arrayList;
    }

    private static List<InstalledApps.Entry> readFile(Context context) {
        try {
            File file = new File(context.getFilesDir(), FILE_NAME);
            if (!file.exists()) {
                return null;
            }
            int length = (int) file.length();
            byte[] bArr = new byte[length];
            FileInputStream fileInputStream = new FileInputStream(file);
            int i = 0;
            while (i < length) {
                try {
                    int i2 = fileInputStream.read(bArr, i, length - i);
                    if (i2 < 0) {
                        break;
                    }
                    i += i2;
                } catch (Throwable th) {
                    try {
                        fileInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            }
            fileInputStream.close();
            List<AppListCodec.Entry> list = AppListCodec.parse(new String(bArr, StandardCharsets.UTF_8));
            ArrayList arrayList = new ArrayList(list.size());
            for (AppListCodec.Entry entry : list) {
                arrayList.add(new InstalledApps.Entry(entry.pkg, entry.label));
            }
            return arrayList;
        } catch (Exception e) {
            return null;
        }
    }

    private static void writeFile(Context context, List<InstalledApps.Entry> list) {
        try {
            byte[] bytes = AppListCodec.serialize(toCodec(list)).getBytes(StandardCharsets.UTF_8);
            File filesDir = context.getFilesDir();
            File file = new File(filesDir, "app-list-cache.json.tmp");
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write(bytes);
                fileOutputStream.close();
                File file2 = new File(filesDir, FILE_NAME);
                if (!file.renameTo(file2)) {
                    FileOutputStream fileOutputStream2 = new FileOutputStream(file2);
                    try {
                        fileOutputStream2.write(bytes);
                        fileOutputStream2.close();
                        file.delete();
                    } catch (Throwable th) {
                        try {
                            fileOutputStream2.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                }
            } catch (Throwable th3) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th4) {
                    th3.addSuppressed(th4);
                }
                throw th3;
            }
        } catch (Exception e) {
        }
    }
}
