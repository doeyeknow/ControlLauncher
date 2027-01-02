/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;

final class OpenApps {
    public static final String MARKER338 = "close-all-tasks-3.338";
    private static final String CLOSED_PREFS = "open_apps_closed";
    private static volatile Set<String> liveProcesses;
    private static volatile long liveProcessesAt;
    private static volatile boolean liveRefreshing;
    // 3.345 (Tim: recent icons around Apps
    // must update with open apps; closed
    // apps removed immediately): generation
    // bumped on every verified close so the
    // Apps mini-ring refreshes at once, and
    // a short ring-items cache so the live
    // mini refresh never re-queries usage
    // events per frame.
    public static final String MARKER345 =
            "apps-mini-live-3.345";
    private static volatile long generation345;
    private static List<RingItems.Item> cached345;
    private static long cachedAt345;
    private static long cachedGen345 = -1L;

    static long generation345() {
        return generation345;
    }

    private static void bump345() {
        generation345++;
        cached345 = null;
        cachedGen345 = -1L;
    }

    private OpenApps() {
    }

    private static Map<String, Long> closedAt(Context context) {
        HashMap map = new HashMap();
        try {
            for (Map.Entry<String, ?> entry : context.getSharedPreferences(CLOSED_PREFS, 0).getAll().entrySet()) {
                if (entry.getValue() instanceof Long) {
                    map.put(entry.getKey(), (Long) entry.getValue());
                }
            }
        } catch (Exception e) {
        }
        return map;
    }

    private static void markClosed(Context context, List<String> list, long j) {
        try {
            SharedPreferences.Editor editorEdit = context.getSharedPreferences(CLOSED_PREFS, 0).edit();
            Iterator<String> it = list.iterator();
            while (it.hasNext()) {
                editorEdit.putLong(it.next(), j);
            }
            editorEdit.commit(); // 3.338 durable
                bump345(); // 3.345 mini-ring live
        } catch (Exception e) {
        }
    }

    /** 3.338 pure: packages Close all /
     *  single close must never kill --
     *  Control, home/launcher, core system,
     *  locked apps. Plainly counted. */
    static boolean protected338(String pkg, String own,
            String homePkg, java.util.Set<String> locked) {
        if (pkg == null) return true;
        if (pkg.equals(own) || pkg.equals(homePkg)) return true;
        if (locked != null && locked.contains(pkg)) return true;
        return pkg.equals("android")
                || pkg.equals("com.android.systemui")
                || pkg.equals("com.android.phone")
                || pkg.equals("com.android.server.telecom")
                || pkg.contains(".launcher");
    }

    static String homePackage338(Context context) {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            android.content.pm.ResolveInfo ri = context.getPackageManager()
                    .resolveActivity(home, 0);
            if (ri != null && ri.activityInfo != null) {
                return ri.activityInfo.packageName;
            }
        } catch (Exception ignored) {}
        return null;
    }

    /** 3.338: actually remove tasks +
     *  force-stop one package. Success only
     *  when helper task-removal verifies or
     *  a force-stop road answers ok --
     *  killBackgroundProcesses never counts. */
    static boolean killVerified338(Context context, String pkg) {
        try {
            PrivilegedHelperClient.Result r =
                    PrivilegedHelperClient.removeTasks338(pkg);
            if (r != null && r.ok) {
                BridgeControl.forceStop(context, BridgeControl.ORIGIN_UI, pkg);
                return true;
            }
        } catch (Throwable ignored) {}
        if (BridgeControl.forceStop(context, BridgeControl.ORIGIN_UI, pkg).ok) {
            return true;
        }
        java.util.List<String> one = new ArrayList<>();
        one.add(pkg);
        return AdbStarter.forceStopViaAdb(context, one).contains(pkg);
    }

    static void refreshRing338(final Context context) {
        bump345(); // 3.345
        liveProcesses = null;
        liveProcessesAt = 0L;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                try {
                    CircleMenuView.shared(context).refreshSubRing();
                } catch (Throwable ignored) {}
            }
        }, 600L);
    }

    static final class Entry {
        final String activity;
        final String label;
        final boolean own;
        final String pkg;
        final int taskId;

        Entry(String str, String str2, String str3, int i, boolean z) {
            this.pkg = str;
            this.label = str2;
            this.activity = str3;
            this.taskId = i;
            this.own = z;
        }

        String lockKey() {
            if (!this.own) {
                return this.pkg;
            }
            return this.pkg + SharePayload.PAGE_PATH + this.activity;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:32:0x006e  */
    private static String ownWindowLabel(Context context, String str) {
        byte b = 1;
        String strSubstring = str.substring(str.lastIndexOf(46) + 1);
        switch (strSubstring.hashCode()) {
            case -1581733663:
                if (!strSubstring.equals("FinderMessagesActivity")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case -1458662857:
                if (!strSubstring.equals("BrowserActivity")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case -1454603150:
                if (!strSubstring.equals("SettingsActivity")) {
                    b = -1;
                }
                break;
            case -706425696:
                if (!strSubstring.equals("FileManagerActivity")) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case -530356569:
                if (!strSubstring.equals("ChatActivity")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 78207613:
                if (!strSubstring.equals("BackgroundActivity")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 1461686427:
                if (!strSubstring.equals("MessagesActivity")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case 1770893312:
                if (!strSubstring.equals("DeepViewActivity")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 1857116004:
                if (!strSubstring.equals("ConnectionsActivity")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                return "Files";
            case 1:
                return "Control Settings";
            case 2:
            case 3:
                return "Messages";
            case 4:
                return "Deep view";
            case 5:
                return "Chat";
            case 6:
                return "Connections";
            case 7:
                return "Themes";
            case 8:
                return "Browser";
            default:
                String strReplaceAll = strSubstring.replace("Activity", "").replaceAll("(?<=[a-z])(?=[A-Z])", StringUtils.SPACE);
                return strReplaceAll.isEmpty() ? "Control" : strReplaceAll;
        }
    }

    static List<Entry> ownWindows(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService("activity");
            if (activityManager == null) {
                return arrayList;
            }
            HashSet hashSet = new HashSet();
            Iterator<ActivityManager.AppTask> it = activityManager.getAppTasks().iterator();
            while (it.hasNext()) {
                ActivityManager.RecentTaskInfo taskInfo = it.next().getTaskInfo();
                ComponentName componentName = taskInfo.baseActivity != null ? taskInfo.baseActivity : taskInfo.topActivity;
                if (componentName != null) {
                    String className = componentName.getClassName();
                    if (!className.endsWith(".MainActivity") && !Modules.hideOwnWindow289(context, className) && hashSet.add(className)) {
                        try {
                            if ((context.getPackageManager().getActivityInfo(componentName, 0).flags & 32) == 0) {
                                arrayList.add(new Entry(context.getPackageName(), WindowIcons.labelFor(className), className, taskInfo.id, true));
                            }
                        } catch (Exception e) {
                        }
                    }
                }
            }
        } catch (Exception e2) {
        }
        return arrayList;
    }

    static List<Entry> recentEntries(Context context) {
        ArrayList arrayList = new ArrayList(ownWindows(context));
        for (String str : recentPackages(context)) {
            InstalledApps.Entry entryOne = InstalledApps.one(context, str);
            arrayList.add(new Entry(str, entryOne != null ? entryOne.label : str, null, -1, false));
        }
        return arrayList;
    }

    static List<RingItems.Item> ringItems(final Context context) {
        long now345 = System.currentTimeMillis();
        List<RingItems.Item> hit345 = cached345;
        if (hit345 != null
                && cachedGen345 == generation345
                && now345 - cachedAt345 < 800L) {
            return new ArrayList<>(hit345);
        }
        List<RingItems.Item> fresh345 =
                ringItemsUncached345(context);
        cached345 = fresh345;
        cachedAt345 = now345;
        cachedGen345 = generation345;
        return new ArrayList<>(fresh345);
    }

    private static List<RingItems.Item>
            ringItemsUncached345(final Context context) {
        RingItems.Item itemAppLazy;
        List<Entry> listRecentEntries = recentEntries(context);
        ArrayList arrayList = new ArrayList();
        for (Entry entry : listRecentEntries) {
            if (entry.own) {
                Intent intent = new Intent();
                intent.setClassName(entry.pkg, entry.activity);
                intent.addFlags(268566528);
                final String str = entry.activity;
                itemAppLazy = RingItems.Item.appLazy(entry.label, new RingItems.Item.IconSource() { // from class: app.control.launcher.OpenApps$$ExternalSyntheticLambda4
                    @Override // app.control.launcher.RingItems.Item.IconSource
                    public final Drawable get() {
                        return WindowIcons.drawableFor(context, str);
                    }
                }, RingItems.Action.openIntent(intent));
                itemAppLazy.detail = "Control window";
                itemAppLazy.closeTaskId = entry.taskId;
            } else {
                final String str2 = entry.pkg;
                itemAppLazy = RingItems.Item.appLazy(entry.label, new RingItems.Item.IconSource() { // from class: app.control.launcher.OpenApps$$ExternalSyntheticLambda5
                    @Override // app.control.launcher.RingItems.Item.IconSource
                    public final Drawable get() {
                        return InstalledApps.iconFor(context, str2);
                    }
                }, RingItems.Action.launchApp(str2));
            }
            itemAppLazy.lockKey = entry.lockKey();
            itemAppLazy.lockBadge = LockedApps.isLocked(context, entry.lockKey());
            arrayList.add(itemAppLazy);
        }
        arrayList.add(0, RingItems.Item.glyph("All apps", 3, RingItems.Action.showAllApps()));
        arrayList.add(RingItems.Item.number("Close all", "✕", -50384, RingItems.Action.closeAllApps()));
        return arrayList;
    }

    static void closeWindow(Context context, int i, String str) {
        boolean z;
        Context applicationContext = context.getApplicationContext();
        // 3.371: closing an app lands home:
        // arm the return ripple (plays when
        // the ring closes to the home scene).
        HomeScene280.armReturnSplash371(
                applicationContext, "close-one");
        try {
            ActivityManager activityManager = (ActivityManager) applicationContext.getSystemService("activity");
            if (activityManager != null) {
                Iterator<ActivityManager.AppTask> it = activityManager.getAppTasks().iterator();
                while (true) {
                    if (it.hasNext()) {
                        ActivityManager.AppTask next = it.next();
                        if (next.getTaskInfo().id == i) {
                            next.finishAndRemoveTask();
                            z = true;
                            break;
                        }
                    } else {
                        z = false;
                        break;
                    }
                }
            } else {
                z = false;
            }
        } catch (Exception e) {
            z = false;
        }
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.HOME");
            intent.addFlags(268435456);
            applicationContext.startActivity(intent);
        } catch (Exception e2) {
        }
        bump345(); // 3.345
        Toast.makeText(applicationContext, (z ? "Closed " : "Already closed ") + (str != null ? str : "window"), 0).show();
        OwnLog.log(applicationContext, "Open apps", "Close window task " + i + StringUtils.SPACE + str + " done=" + z);
    }

    static List<String> recentPackages(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            UsageStatsManager usageStatsManager = (UsageStatsManager) context.getSystemService("usagestats");
            if (usageStatsManager == null) {
                return arrayList;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            UsageEvents usageEventsQueryEvents = usageStatsManager.queryEvents(jCurrentTimeMillis - DateUtils.MILLIS_PER_DAY, jCurrentTimeMillis);
            HashMap map = new HashMap();
            UsageEvents.Event event = new UsageEvents.Event();
            while (usageEventsQueryEvents.hasNextEvent()) {
                usageEventsQueryEvents.getNextEvent(event);
                if (event.getEventType() == 1) {
                    map.put(event.getPackageName(), Long.valueOf(event.getTimeStamp()));
                }
            }
            ArrayList<Map.Entry> arrayList2 = new ArrayList(map.entrySet());
            arrayList2.sort(new Comparator() { // from class: app.control.launcher.OpenApps$$ExternalSyntheticLambda3
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return Long.compare(((Long) ((Map.Entry) obj2).getValue()).longValue(), ((Long) ((Map.Entry) obj).getValue()).longValue());
                }
            });
            Map<String, Long> mapClosedAt = closedAt(context);
            refreshLiveProcesses(context);
            Set<String> set = liveProcesses;
            long j = liveProcessesAt;
            String packageName = context.getPackageName();
            for (Map.Entry entry : arrayList2) {
                String str = (String) entry.getKey();
                if (str != null && !str.equals(packageName) && (set == null || jCurrentTimeMillis - j >= 60000 || ((Long) entry.getValue()).longValue() > j || set.contains(str))) {
                    Long l = mapClosedAt.get(str);
                    if (l == null || ((Long) entry.getValue()).longValue() > l.longValue()) { // 3.338
                        if (context.getPackageManager().getLaunchIntentForPackage(str) != null) {
                            arrayList.add(str);
                            if (arrayList.size() >= 12) {
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private static void refreshLiveProcesses(Context context) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        // 3.345: external kills drop fast.
        if (liveRefreshing || jCurrentTimeMillis - liveProcessesAt < 4000) {
            return;
        }
        liveRefreshing = true;
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.OpenApps$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                OpenApps.lambda$refreshLiveProcesses$3(applicationContext);
            }
        }, "open-apps-processes").start();
    }

    static /* synthetic */ void lambda$refreshLiveProcesses$3(Context context) {
        try {
            ShellBridgeClient.Response responseProcesses = ShellBridgeClient.processes(context);
            if (responseProcesses.ok && responseProcesses.text != null) {
                HashSet<String> hashSet = new HashSet<>();
                Iterator<ApplicationInfo> it = context.getPackageManager().getInstalledApplications(0).iterator();
                while (it.hasNext()) {
                    hashSet.add(it.next().packageName);
                }
                HashSet hashSet2 = new HashSet();
                for (ProcessRules.Row row : ProcessRules.parse(responseProcesses.text, hashSet)) {
                    if (row.packageName != null) {
                        hashSet2.add(row.packageName);
                    }
                }
                liveProcesses = hashSet2;
                liveProcessesAt = System.currentTimeMillis();
            }
        } catch (Exception e) {
        } finally {
            liveRefreshing = false;
        }
    }

    static void closeOne(Context context, final String str, final String str2) {
        final Context applicationContext = context.getApplicationContext();
        if (protected338(str, applicationContext.getPackageName(),
                homePackage338(applicationContext), LockedApps.all(applicationContext))) {
            Toast.makeText(applicationContext,
                    "Protected — not closed: " + (str2 != null ? str2 : str), 0).show();
            return;
        }
        HomeScene280.armReturnSplash371(
                applicationContext, "close-one");
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok = killVerified338(applicationContext, str);
                if (ok) {
                    java.util.List<String> one = new ArrayList<>();
                    one.add(str);
                    markClosed(applicationContext, one, System.currentTimeMillis());
                }
                refreshRing338(applicationContext);
                final boolean okF = ok;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override public void run() {
                        Toast.makeText(applicationContext,
                                (okF ? "Closed " : "Could not close — still open: ")
                                        + (str2 != null ? str2 : str), 0).show();
                    }
                });
            }
        }, "close-one-app").start();
    }

    static void closeAll(Context context) {
        int i;
        final Context applicationContext = context.getApplicationContext();
        final List<String> listRecentPackages = recentPackages(applicationContext);
        if (!listRecentPackages.isEmpty()) {
            // Ring already closed on this road
            // and pager goes home: play now
            // (dedupe collapses with the
            // return ripple just played).
            HomeScene280.armReturnSplash371(
                    applicationContext,
                    "close-all");
            HomeScene280
                    .playPendingReturnSplash371(
                            applicationContext);
        }
        Set<String> setAll = LockedApps.all(applicationContext);
        String home338 = homePackage338(applicationContext);
        final ArrayList arrayList = new ArrayList();
        for (String str : new ArrayList<>(listRecentPackages)) {
            if (protected338(str, applicationContext.getPackageName(), home338, setAll)) {
                arrayList.add(str);
            }
        }
        listRecentPackages.removeAll(arrayList);
        // 3.338: no unconditional closed mark
        // before the kill is verified.
        int i2 = 0;
        try {
            ActivityManager activityManager = (ActivityManager) applicationContext.getSystemService("activity");
            i = 0;
            for (Entry entry : ownWindows(applicationContext)) {
                try {
                    if (setAll.contains(entry.lockKey())) {
                        i++;
                    } else if (activityManager != null) {
                        for (ActivityManager.AppTask appTask : activityManager.getAppTasks()) {
                            if (appTask.getTaskInfo().id == entry.taskId) {
                                appTask.finishAndRemoveTask();
                                i2++;
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                }
            }
        } catch (Exception e2) {
            i = 0;
        }
        final int i3 = i2;
        final int i4 = i;
        new Thread(new Runnable() { // from class: app.control.launcher.OpenApps$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                OpenApps.lambda$closeAll$7(arrayList, applicationContext, i4, listRecentPackages, i3);
            }
        }, "close-all-apps").start();
    }

    static /* synthetic */ void lambda$closeAll$7(List list, final Context context, int i, List list2, int i2) {
        Iterator it = list.iterator();
        int i3 = 0;
        int size = 0;
        while (it.hasNext()) {
            String str = (String) it.next();
            // 3.338: only locked apps minimize;
            // Control/home/system untouched.
            if (!LockedApps.isLocked(context, str)) continue;
            PrivilegedHelperClient.Result resultMoveTaskToBack = PrivilegedHelperClient.moveTaskToBack(str);
            if (resultMoveTaskToBack != null && resultMoveTaskToBack.ok) {
                size++;
                OwnLog.log(context, "Open apps", "Close all minimized locked " + str + ": " + resultMoveTaskToBack.message);
            } else {
                OwnLog.log(context, "Open apps", "Close all minimize refused for locked " + str + ": " + (resultMoveTaskToBack == null ? "no helper reply" : resultMoveTaskToBack.message));
            }
        }
        if (!list.isEmpty() || i > 0) {
            try {
                Intent intent = new Intent("android.intent.action.MAIN");
                intent.addCategory("android.intent.category.HOME");
                intent.addFlags(268435456);
                context.startActivity(intent);
                if (size == 0) {
                    size = list.size();
                }
            } catch (Exception e) {
            }
        }
        final int i4 = size + i;
        ArrayList arrayList = new ArrayList();
        ArrayList<String> arrayList2 = new ArrayList();
        Iterator it2 = list2.iterator();
        while (it2.hasNext()) {
            String str2 = (String) it2.next();
            if (BridgeControl.forceStop(context, BridgeControl.ORIGIN_UI, str2).ok) {
                i3++;
                arrayList.add(str2);
            } else {
                arrayList2.add(str2);
            }
        }
        if (!arrayList2.isEmpty()) {
            List<String> listForceStopViaAdb = AdbStarter.forceStopViaAdb(context, arrayList2);
            Iterator<String> it3 = listForceStopViaAdb.iterator();
            while (it3.hasNext()) {
                i3++;
                arrayList.add(it3.next());
            }
            arrayList2.removeAll(listForceStopViaAdb);
        }
        // 3.338: killBackgroundProcesses is
        // not a close and never counts. Retry
        // remaining via verified task removal.
        for (String str3 : new ArrayList<>(arrayList2)) {
            if (killVerified338(context, str3)) {
                i3++;
                arrayList.add(str3);
                arrayList2.remove(str3);
            }
        }
        markClosed(context, arrayList, System.currentTimeMillis());
        refreshRing338(context);
        final int remaining338 = recentPackages(context).size();
        OwnLog.log(context, "Open apps", MARKER338
                + " closed=" + i3 + " failed=" + arrayList2.size()
                + " recentsAfter=" + remaining338);
        final int i5 = i3 + i2;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: app.control.launcher.OpenApps$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                OpenApps.lambda$closeAll$6(context, i5, i4);
            }
        });
    }

    static /* synthetic */ void lambda$closeAll$6(Context context, int i, int i2) {
        String str;
        String str2;
        if (i == 0 && i2 == 0) {
            str = "No open apps to close";
        } else if (i == 0) {
            str = "No unlocked apps to close";
        } else {
            str = "Closed " + i + (i == 1 ? " app" : " apps");
        }
        if (i2 > 0) {
            str2 = " · protected/locked kept " + i2;
        } else {
            str2 = "";
        }
        Toast.makeText(context, str + str2, 0).show();
    }
}
