package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.content.SharedPreferences;
import android.provider.Telephony;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Finder tabs (3.196, Tim: the Finder window remains
 * open with all views contained within it as tabs).
 * Files / Messages / Settings / Applications /
 * Decompiler are tabs inside FileManagerActivity;
 * switching tabs never leaves Finder and each tab's
 * view (scroll, navigation) is preserved. Messages
 * in Finder: conversation = folder, each message =
 * a text file inside that folder. The ring keeps
 * its own messages form untouched; the ring's
 * "Open all messages" folder lands on this Messages
 * tab.
 */
public final class FinderEmbed {

    private FinderEmbed() {
    }

    public static final String[] TABS = {
            "Files", "Messages", "Settings",
            "Applications", "Decompiler"};

    static String normalizeTab(String name) {
        if (name != null) {
            for (String t : TABS) {
                if (t.equals(name)) return t;
            }
        }
        return "Files";
    }

    /** Cached tab view must be (re)attached to the
     *  current pane host unless it already lives
     *  there; adding a still-parented view crashes
     *  (3.196 Deep hub, same reuse pattern). */
    static boolean needsReattach(boolean hasParent,
            boolean parentIsHost) {
        return !hasParent || !parentIsHost;
    }

    /** Back routing: stay inside Finder first. */
    static String backAction(String tab,
            int messagesLevel) {
        if ("Messages".equals(tab)
                && messagesLevel > 0) {
            return "messages-up";
        }
        if (!"Files".equals(normalizeTab(tab))) {
            return "files-tab";
        }
        return "exit";
    }

    // ---- 3.201 view modes + per-view back ----
    static final String[] VIEW_MODES = {
            "list", "grid", "preview"};

    static String defaultViewMode(String type) {
        return "Applications".equals(type)
                ? "grid" : "list";
    }

    static String normalizeViewMode(String type,
            String mode) {
        if (mode != null) {
            for (String m : VIEW_MODES) {
                if (m.equals(mode)) return m;
            }
        }
        return defaultViewMode(type);
    }

    static boolean hasViewModes(String type) {
        return "Messages".equals(type)
                || "Applications".equals(type)
                || "Decompiler".equals(type);
    }

    /** Top-right Finder view button mode ->
     *  pane display type (3.212, Tim: view
     *  buttons redundant, top right buttons
     *  exist). icon=Icons, list=List,
     *  column/gallery/cover=Preview. Pure. */
    static String mapFinderMode(String finderMode) {
        if ("icon".equals(finderMode)) return "grid";
        if ("list".equals(finderMode)) return "list";
        if ("column".equals(finderMode)
                || "gallery".equals(finderMode)
                || "cover".equals(finderMode)) {
            return "preview";
        }
        return null;
    }

    /**
     * Hook: FileManagerActivity top-right view
     * buttons (lambda$rebuildSegmented$15 entry).
     * When a Messages/Applications/Decompiler
     * tab is active, those buttons set its
     * display type; Files keeps its own mode.
     */
    public static void onFinderViewMode(
            Activity activity, String finderMode) {
        try {
            String mode = mapFinderMode(finderMode);
            if (mode == null || tabs.isEmpty()) {
                return;
            }
            TabState t = tabs.get(Math.max(0,
                    Math.min(currentIndex,
                            tabs.size() - 1)));
            if (!hasViewModes(t.type)) return;
            t.viewMode = mode;
            t.detail = false;
            storeViewMode(activity, t);
            StartupGuard.breadcrumb(activity,
                    "finder-view-3.212 " + t.type
                            + " " + mode
                            + " via top-right");
            if ("Messages".equals(t.type)) {
                renderMessages(activity);
            } else if (t.body != null) {
                t.body.removeAllViews();
                buildApps(activity, t.body,
                        "Decompiler".equals(t.type),
                        t);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Back for the ACTIVE view/tab (3.201, Tim:
     * back only worked for Files). Detail -> its
     * list/grid/preview; messages text -> files ->
     * folders; root of a non-Files tab -> previous
     * tab (or Files); Files -> original history.
     */
    static String backActionFor(String type,
            int msgLevel, boolean detail,
            boolean hasPrevTab) {
        if ("Messages".equals(type) && msgLevel > 0) {
            return "messages-up";
        }
        if (detail) return "detail-up";
        if (!"Files".equals(normalizeTab(type))) {
            return hasPrevTab ? "prev-tab"
                    : "files-tab";
        }
        return "exit";
    }

    // Mac OS X Finder (Aqua) chrome colours.
    static final int MAC_BAR_TOP = 0xFFD8D8D8;
    static final int MAC_BAR_BOTTOM = 0xFFB8B8B8;
    static final int MAC_TAB_ACTIVE = 0xFFF2F2F2;
    static final int MAC_TAB_INACTIVE = 0xFFA9A9A9;
    static final int MAC_SELECTION = 0xFF3875D7;
    static final int MAC_TEXT = 0xFF222222;

    private static Activity owner;
    private static LinearLayout tabBar;
    private static FrameLayout paneHost;

    /**
     * 3.290: Finder and Settings are two tasks /
     * activity instances (SettingsFinderActivity
     * subclasses FileManagerActivity) sharing this
     * static tab state. Each host activity gets its
     * own tab-bar/pane chrome, cached per instance,
     * so switching tasks never reuses the other
     * task's views (3.289 bug: ensureTabs early-
     * returned on the other task's tabBar/paneHost,
     * sidebar taps manipulated invisible views and
     * the tab bar never built in the Settings
     * window). Tab list/state is shared and kept
     * across hosts; only context-bound tab views
     * are dropped on a host switch.
     */
    private static final class Chrome {
        LinearLayout tabBar;
        FrameLayout paneHost;
    }

    private static final Map<Activity, Chrome>
            chromes = new WeakHashMap<>();

    /** Pure: cached chrome is reusable only when
     *  both views belong to this activity and are
     *  still parented in its hierarchy. */
    static boolean chromeReusable(
            boolean tabBarOwnContext,
            boolean tabBarHasParent,
            boolean paneOwnContext,
            boolean paneHasParent) {
        return tabBarOwnContext && tabBarHasParent
                && paneOwnContext && paneHasParent;
    }

    /** Pure: sidebar row selected state. */
    static boolean sidebarSelected(String name,
            String currentType) {
        return name != null
                && name.equals(currentType);
    }

    /**
     * 3.290: reflective host lookups must walk the
     * superclass chain. SettingsFinderActivity
     * extends FileManagerActivity, so
     * getDeclaredField("stage") on the subclass
     * throws, ensureTabs bailed before building
     * the tab bar, and every sidebar tap landed
     * in applyTab on stale/null chrome -- sidebar
     * dead and tabs gone in the Settings window.
     */
    static java.lang.reflect.Field
            declaredFieldInHierarchy(Class<?> cls,
                    String name) {
        for (Class<?> c = cls; c != null;
                c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    static java.lang.reflect.Method
            declaredMethodInHierarchy(Class<?> cls,
                    String name,
                    Class<?>... params) {
        for (Class<?> c = cls; c != null;
                c = c.getSuperclass()) {
            try {
                return c.getDeclaredMethod(name,
                        params);
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    /**
     * One Finder tab (3.198 tabbing system): each
     * tab is an independent view -- Files (own
     * directory), Messages (own folder/file state),
     * Settings, Applications or Decompiler -- in
     * the right pane, tabs at the top of the right
     * pane, + opens a new tab, x closes it.
     * Sidebar folders open in the current tab,
     * long-press a sidebar folder for a new tab.
     */
    static final class TabState {
        String type = "Files";
        View view;
        LinearLayout body;
        ScrollView scrollView;
        int msgLevel;
        String msgAddress;
        int msgIndex = -1;
        String fileDir;
        String viewMode;
        boolean detail;
        String previewKey;
    }

    /**
     * 3.212 (Tim): tab title follows location.
     * Files tab says the folder (Downloads),
     * Messages tab says the selected thread
     * number, otherwise the view name. No pane
     * title header needed.
     */
    static String tabTitleFor(String type,
            String fileDir, int msgLevel,
            String msgAddress) {
        if ("Files".equals(type)
                && fileDir != null
                && !fileDir.isEmpty()) {
            String d = fileDir;
            while (d.length() > 1
                    && d.endsWith("/")) {
                d = d.substring(0, d.length() - 1);
            }
            int slash = d.lastIndexOf('/');
            String base = slash >= 0
                    ? d.substring(slash + 1) : d;
            return base.isEmpty() ? type : base;
        }
        if ("Messages".equals(type)
                && msgLevel > 0
                && msgAddress != null
                && !msgAddress.isEmpty()) {
            return msgAddress;
        }
        return type;
    }

    private static String tabTitle(TabState t) {
        return tabTitleFor(t.type, t.fileDir,
                t.msgLevel, t.msgAddress);
    }

    /** FileManagerActivity.show(File) hook. */
    public static void onFinderDir(
            Activity activity, java.io.File dir) {
        try {
            if (activity == null || dir == null) {
                return;
            }
            TabState t = currentTab();
            if (t != null
                    && "Files".equals(t.type)) {
                t.fileDir = dir.getAbsolutePath();
                rebuildTabBar(activity);
            }
        } catch (Throwable ignored) {
        }
    }

    static String[] settingsCategories() {
        // Finder form (kept, 3.215 Tim: both
        // forms separate like messages/apps).
        // Same catalog as the ring form.
        return SettingsRing.categories();
    }

    private static final List<TabState> tabs =
            new ArrayList<>();
    private static int currentIndex;
    private static final List<Integer> tabHistory =
            new ArrayList<>();
    static final int MAX_TABS = 8;

    static String currentType() {
        return tabs.isEmpty() ? "Files"
                : tabs.get(Math.max(0, Math.min(
                        currentIndex,
                        tabs.size() - 1))).type;
    }

    // Messages tab navigation state (preserved).
    private static int messagesLevel; // 0 folders 1 files 2 text
    private static String messagesAddress;
    private static int messagesFileIndex = -1;
    private static final int[] messagesScroll =
            new int[3];
    private static List<ThreadRow> messagesThreads;
    private static LinearLayout messagesBody;
    private static ScrollView messagesScrollView;

    /** Open Finder on a tab (ring Open-all etc.). */
    public static void openInFinder(Activity activity,
            String name) {
        try {
            Intent i = new Intent(activity, Class.forName(
                    "app.control.launcher"
                            + ".FileManagerActivity"));
            i.putExtra("finder_embed", normalizeTab(name));
            activity.startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Finder Settings form entry (3.214
     * contained; 3.215: ring Settings is its
     * own submenu-ring form and does NOT
     * redirect here -- this is only the
     * no-ring-host / Finder-contained road).
     * Finder Settings tab with the settings
     * ring, kept as-is.
     */
    public static void openSettingsContained(
            Context context) {
        try {
            if (context instanceof Activity
                    && (context.getClass()
                                    .getName()
                                    .endsWith(
                                            "FileManager"
                                                    + "Activity")
                            || context.getClass()
                                    .getName()
                                    .endsWith(
                                            "SettingsFinder"
                                                    + "Activity"))) {
                // Already in a Finder frame:
                // sidebar Settings selects in
                // place. Ring/favorite Settings
                // opens the Settings alias task
                // so its Recent entry is
                // distinct from Finder (3.289).
                selectTab((Activity) context,
                        "Settings");
                return;
            }
            Surfaces289.openSettings(context);
            StartupGuard.breadcrumb(context,
                    "settings-contained-3.289");
        } catch (Throwable ignored) {
        }
    }

    /** FileManagerActivity.onCreate hook. */
    public static void maybeShowFromIntent(
            final Activity activity) {
        try {
            StartupGuard.breadcrumb(activity,
                    "finder-tabs-3.201");
            String name = embedExtra(activity);
            final String tab = name == null
                    ? "Files" : normalizeTab(name);
            activity.getWindow().getDecorView().post(
                    () -> {
                        selectTab(activity, tab);
                        openPendingDecompiler363(
                                activity);
                    });
        } catch (Throwable ignored) {
        }
    }

    /**
     * FileManagerActivity.onNewIntent hook (3.196):
     * a fresh Files open selects the Files tab (the
     * 3.195 "browser gone" cover cannot recur); a
     * finder_embed extra selects that tab. Tab views
     * and state are kept either way.
     */
    public static void onNewIntent(Activity activity,
            Intent intent) {
        try {
            if (intent != null) {
                activity.setIntent(intent);
            }
            String name = embedExtra(activity);
            if (name == null) {
                // 3.289: relaunching the Finder
                // (or Settings) Recent entry
                // with no tab extra keeps the
                // last view/state exactly as
                // left. Only an explicit
                // finder_embed extra (ring
                // Files item, Settings alias)
                // selects a tab.
                activity.getWindow()
                        .getDecorView().post(() -> {
                            ensureTabs(activity);
                            applyTab(activity);
                        });
                return;
            }
            final String tab = normalizeTab(name);
            activity.getWindow().getDecorView().post(
                    () -> {
                        selectTab(activity, tab);
                        openPendingDecompiler363(
                                activity);
                    });
        } catch (Throwable ignored) {
        }
    }

    /**
     * FileManagerActivity.onResume hook: make sure
     * the tab bar exists (activity recreated) and
     * honour a pending embed extra; otherwise keep
     * the current tab exactly as left.
     */
    public static void onFinderResume(
            final Activity activity) {
        try {
            // 3.290/3.292: leaked ring search
            // (Main field, overlay/recents/
            // voice RingSearchBox, keyboard,
            // flag) must never cover Finder
            // sidebar/tabs on entry.
            RingZoom.forceHideSearch292(
                    activity, "finder-resume");
            // 3.292: module toggle applies to
            // Finder chrome on resume.
            CustomIcons291.refreshFinderChrome(
                    activity.getWindow()
                            .getDecorView());
            // 3.319 Finder Files tidy +
            // multi-select.
            FinderFix319.fix(activity);
            String name = embedExtra(activity);
            if (name != null) {
                final String tab = normalizeTab(name);
                activity.getWindow().getDecorView()
                        .post(() -> {
                            selectTab(activity, tab);
                            openPendingDecompiler363(
                                    activity);
                        });
            } else {
                activity.getWindow().getDecorView()
                        .post(() -> {
                            ensureTabs(activity);
                            applyTab(activity);
                        });
            }
        } catch (Throwable ignored) {
        }
    }

    public static final String MARKER_363 =
            "finder-decompiler-workspace-3.363";

    /** 3.363: swipe/inspector Decompile intent
     *  lands here -- Finder Decompiler tab already
     *  selected, workspace for the named app first
     *  visible. Extras consumed once so resume
     *  never reopens over the user's place. */
    private static void openPendingDecompiler363(
            Activity activity) {
        try {
            Intent i = activity.getIntent();
            if (i == null) return;
            String pkg = i.getStringExtra(
                    "control.decompiler_pkg");
            if (pkg == null || pkg.isEmpty()) return;
            String label = i.getStringExtra(
                    "control.decompiler_label");
            String road = i.getStringExtra(
                    "control.decompiler_road");
            i.removeExtra("control.decompiler_pkg");
            i.removeExtra("control.decompiler_label");
            i.removeExtra("control.decompiler_road");
            TabState t = currentTab();
            if (!"Decompiler".equals(t.type)
                    || t.body == null) {
                selectTab(activity, "Decompiler");
                t = currentTab();
            }
            if (t.body == null) return;
            showDecompiler363(activity, t.body, t,
                    pkg, label == null ? pkg : label,
                    road == null ? "intent" : road);
        } catch (Throwable t) {
            try {
                Toast.makeText(activity,
                        "Decompiler workspace failed: "
                                + t,
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    private static String embedExtra(Activity activity) {
        Intent i = activity.getIntent();
        if (i == null) return null;
        String name = i.getStringExtra("finder_embed");
        if (name != null) {
            i.removeExtra("finder_embed");
        }
        return name;
    }

    private static TabState currentTab() {
        if (tabs.isEmpty()) tabs.add(new TabState());
        return tabs.get(Math.max(0, Math.min(
                currentIndex, tabs.size() - 1)));
    }

    private static boolean hasPrevTab() {
        for (int i = tabHistory.size() - 1; i >= 0;
                i--) {
            int idx = tabHistory.get(i);
            if (idx >= 0 && idx < tabs.size()
                    && idx != currentIndex) {
                return true;
            }
        }
        return false;
    }

    private static void pushHistory() {
        if (tabHistory.isEmpty() || tabHistory.get(
                tabHistory.size() - 1) != currentIndex) {
            tabHistory.add(currentIndex);
            while (tabHistory.size() > 16) {
                tabHistory.remove(0);
            }
        }
    }

    /**
     * Back acts on the active view/tab (3.201):
     * messages text/files up a level, app/decompiler
     * detail back to its list/grid/preview, root of
     * a non-Files tab back to the previous tab, and
     * only Files falls through to file history.
     */
    public static boolean handleBack(Activity activity) {
        try {
            if (FinderFix319
                    .handleBack319(activity)) {
                return true;
            }
            ensureTabs(activity);
            TabState t = currentTab();
            if ("Settings".equals(t.type)
                    && SettingsRing.closeOpenCategory395()) {
                return true;
            }
            if ("Messages".equals(t.type)) {
                messagesLevel = t.msgLevel;
            }
            String action = backActionFor(t.type,
                    messagesLevel, t.detail,
                    hasPrevTab());
            if ("messages-up".equals(action)) {
                messagesLevel--;
                if (messagesLevel == 0) {
                    messagesAddress = null;
                    messagesFileIndex = -1;
                }
                t.msgLevel = messagesLevel;
                t.msgAddress = messagesAddress;
                t.msgIndex = messagesFileIndex;
                messagesBody = t.body;
                messagesScrollView = t.scrollView;
                rebuildTabBar(activity);
                renderMessages(activity);
                return true;
            }
            if ("detail-up".equals(action)) {
                t.detail = false;
                if (t.body != null) {
                    t.body.removeAllViews();
                    buildApps(activity, t.body,
                            "Decompiler".equals(t.type),
                            t);
                }
                return true;
            }
            if ("prev-tab".equals(action)) {
                while (!tabHistory.isEmpty()) {
                    int idx = tabHistory.remove(
                            tabHistory.size() - 1);
                    if (idx >= 0 && idx < tabs.size()
                            && idx != currentIndex) {
                        saveTabState(activity);
                        currentIndex = idx;
                        applyTab(activity);
                        return true;
                    }
                }
            }
            if ("files-tab".equals(action)) {
                selectTab(activity, "Files");
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * Finder toolbar back button (3.201): it called
     * goBack() directly, so it only ever worked for
     * Files. Route it through the active view first;
     * Files history is the fall-through.
     */
    public static void handleToolbarBack(
            Activity activity) {
        try {
            if (handleBack(activity)) return;
            java.lang.reflect.Method goBack =
                    declaredMethodInHierarchy(
                            activity.getClass(),
                            "goBack");
            if (goBack == null) return;
            goBack.setAccessible(true);
            goBack.invoke(activity);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isShowing() {
        return paneHost != null
                && paneHost.getVisibility()
                        == View.VISIBLE;
    }

    /** Legacy close = back to the Files tab. */
    public static void close(Activity activity) {
        selectTab(activity, "Files");
    }

    /** Sidebar folder: open in current tab. */
    public static void show(Activity activity,
            String name) {
        selectTab(activity, normalizeTab(name));
    }

    /** Sidebar folder long-press: new tab. */
    public static void showNewTab(Activity activity,
            String name) {
        try {
            ensureTabs(activity);
            saveTabState(activity);
            if (tabs.size() >= MAX_TABS) {
                Toast.makeText(activity,
                        "Tab limit reached",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            TabState t = new TabState();
            t.type = normalizeTab(name);
            tabs.add(t);
            currentIndex = tabs.size() - 1;
            applyTab(activity);
            StartupGuard.breadcrumb(activity,
                    "finder-new-tab-3.198 " + t.type);
        } catch (Throwable ignored) {
        }
    }

    public static void selectTab(
            final Activity activity, String name) {
        try {
            ensureTabs(activity);
            if (tabs.isEmpty()) tabs.add(new TabState());
            saveTabState(activity);
            pushHistory();
            TabState t = tabs.get(currentIndex);
            String type = normalizeTab(name);
            if (!type.equals(t.type)) {
                t.type = type;
                t.view = null;
                t.body = null;
                t.scrollView = null;
                t.msgLevel = 0;
                t.msgAddress = null;
                t.msgIndex = -1;
                t.detail = false;
                t.previewKey = null;
                t.viewMode = storedViewMode(
                        activity, type);
            }
            applyTab(activity);
            StartupGuard.breadcrumb(activity,
                    "finder-tab-3.198 " + type);
        } catch (Throwable t) {
            try {
                Toast.makeText(activity,
                        name + " tab failed: " + t,
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void switchTo(Activity activity,
            int index) {
        if (index < 0 || index >= tabs.size()) return;
        saveTabState(activity);
        pushHistory();
        currentIndex = index;
        applyTab(activity);
    }

    private static void closeTab(Activity activity,
            int index) {
        if (index < 0 || index >= tabs.size()) return;
        saveTabState(activity);
        tabs.remove(index);
        if (tabs.isEmpty()) tabs.add(new TabState());
        if (currentIndex >= tabs.size()) {
            currentIndex = tabs.size() - 1;
        } else if (index < currentIndex) {
            currentIndex--;
        }
        applyTab(activity);
    }

    /** Save active tab's independent state. */
    private static void saveTabState(
            Activity activity) {
        try {
            if (tabs.isEmpty()) return;
            TabState t = tabs.get(Math.max(0,
                    Math.min(currentIndex,
                            tabs.size() - 1)));
            if ("Messages".equals(t.type)) {
                t.msgLevel = messagesLevel;
                t.msgAddress = messagesAddress;
                t.msgIndex = messagesFileIndex;
            } else if ("Files".equals(t.type)) {
                java.lang.reflect.Field f =
                        declaredFieldInHierarchy(
                                activity.getClass(),
                                "current");
                if (f == null) return;
                f.setAccessible(true);
                Object dir = f.get(activity);
                t.fileDir = dir == null ? null
                        : ((java.io.File) dir)
                                .getAbsolutePath();
            }
        } catch (Throwable ignored) {
        }
    }

    private static int dp(Activity a, float v) {
        return Math.round(v * a.getResources()
                .getDisplayMetrics().density);
    }

    private static View fieldView(Activity activity,
            String name) {
        try {
            java.lang.reflect.Field f =
                    declaredFieldInHierarchy(
                            activity.getClass(), name);
            if (f == null) return null;
            f.setAccessible(true);
            return (View) f.get(activity);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Sidebar + right pane only (Tim exact layout):
     * sidebar folders stay on the left; the right
     * pane area gets a tab bar at its top (+ new
     * tab, x close), Files stage / pane below it.
     * No bottom tabs, no extra buttons, nothing
     * external. Original Finder toolbar untouched.
     */
    /** Drop context-bound tab views on a host
     *  switch; tab types/state survive. */
    private static void detachTabViews() {
        for (TabState t : tabs) {
            t.view = null;
            t.body = null;
            t.scrollView = null;
        }
        messagesBody = null;
        messagesScrollView = null;
    }

    private static void ensureTabs(Activity activity) {
        RingZoom.blackChrome(activity);
        Chrome cached = chromes.get(activity);
        if (cached != null
                && chromeReusable(
                        cached.tabBar.getContext()
                                == activity,
                        cached.tabBar.getParent()
                                != null,
                        cached.paneHost.getContext()
                                == activity,
                        cached.paneHost.getParent()
                                != null)) {
            if (owner != activity) {
                // Returning to this task after the
                // other Finder-frame task ran: tab
                // views belong to that activity's
                // context, rebuild them here; clear
                // stale pane children first.
                detachTabViews();
                cached.paneHost.removeAllViews();
            }
            owner = activity;
            tabBar = cached.tabBar;
            paneHost = cached.paneHost;
            if (FinderPlugin325.on(activity)) {
                tabBar.setBackgroundColor(FinderPlugin325.TOOLBAR);
                if (tabBar.getParent() instanceof View) {
                    ((View) tabBar.getParent()).setBackgroundColor(FinderPlugin325.TOOLBAR);
                }
                paneHost.setBackgroundColor(FinderPlugin325.CONTENT);
                if (paneHost.getParent() instanceof View) {
                    ((View) paneHost.getParent()).setBackgroundColor(FinderPlugin325.CONTENT);
                }
            }
            if (tabs.isEmpty()) {
                tabs.add(new TabState());
                currentIndex = 0;
            }
            return;
        }
        // Validate the host BEFORE touching shared
        // statics: a failed build must not poison
        // owner/tabBar/paneHost for the other task
        // (3.289 sidebar-dead/tabs-gone road).
        View stage = fieldView(activity, "stage");
        if (stage == null
                || !(stage.getParent()
                        instanceof LinearLayout)) {
            return;
        }
        if (owner != activity) {
            detachTabViews();
        }
        if (tabs.isEmpty()) {
            tabs.add(new TabState());
            currentIndex = 0;
        }
        LinearLayout mainRow =
                (LinearLayout) stage.getParent();
        int index = mainRow.indexOfChild(stage);
        ViewGroup.LayoutParams stageLp =
                stage.getLayoutParams();
        mainRow.removeView(stage);
        LinearLayout right = new LinearLayout(activity);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.CONTENT : Color.BLACK);
        right.setTag("finder-right-pane-3.198");
        android.widget.HorizontalScrollView tabScroll =
                new android.widget
                        .HorizontalScrollView(activity);
        tabScroll.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.TOOLBAR : 0); if (!FinderPlugin325.on(activity)) tabScroll.setBackground(macBar());
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabBar = new LinearLayout(activity);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.TOOLBAR : 0); if (!FinderPlugin325.on(activity)) tabBar.setBackground(macBar());
        tabBar.setPadding(dp(activity, 6),
                dp(activity, 6), dp(activity, 6), 0);
        tabScroll.addView(tabBar);
        right.addView(tabScroll, new LinearLayout
                .LayoutParams(-1, dp(activity, 38)));
        FrameLayout rightStage =
                new FrameLayout(activity);
        rightStage.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.CONTENT : Color.BLACK);
        rightStage.addView(stage, new FrameLayout
                .LayoutParams(-1, -1));
        paneHost = new FrameLayout(activity);
        paneHost.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.CONTENT : Color.BLACK);
        paneHost.setVisibility(View.GONE);
        rightStage.addView(paneHost, new FrameLayout
                .LayoutParams(-1, -1));
        right.addView(rightStage, new LinearLayout
                .LayoutParams(-1, 0, 1f));
        mainRow.addView(right, index, stageLp);
        owner = activity;
        Chrome chrome = new Chrome();
        chrome.tabBar = tabBar;
        chrome.paneHost = paneHost;
        chromes.put(activity, chrome);
        StartupGuard.breadcrumb(activity,
                "finder-sidebar-tabs-3.290");
    }

    /**
     * 3.290: sidebar selected highlight follows
     * the active tab. Control-folder rows carry
     * their name as tag (FinderFiles); other
     * sidebar rows (places) are untouched.
     */
    private static void updateSidebarHighlight(
            Activity activity) {
        try {
            View body = fieldView(activity,
                    "sidebarBody");
            if (!(body instanceof ViewGroup)) {
                return;
            }
            ViewGroup group = (ViewGroup) body;
            String current = currentType();
            for (int i = 0;
                    i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                Object tag = child.getTag();
                if (!(tag instanceof String)
                        || !FinderFiles
                                .isControlFolder(
                                        (String) tag)) {
                    continue;
                }
                boolean sel = sidebarSelected(
                        (String) tag, current);
                if (FinderPlugin325.on(activity)) {
                    child.setBackground(sel
                            ? FinderPlugin325.rounded325(activity, FinderPlugin325.SIDEBAR_SEL, 7f)
                            : null);
                } else {
                    child.setBackgroundColor(sel
                            ? MAC_SELECTION
                            : Color.TRANSPARENT);
                }
                if (child instanceof TextView) {
                    ((TextView) child).setTextColor(
                            FinderPlugin325.on(activity)
                                    ? FinderPlugin325.TEXT
                                    : sel ? Color.WHITE
                                    : 0xFFDDDDDD);
                } else if (child
                        instanceof ViewGroup) {
                    // 3.291 icon+label sidebar
                    // row: colour the label.
                    ViewGroup row291 =
                            (ViewGroup) child;
                    for (int ci = 0;
                            ci < row291
                                    .getChildCount();
                            ci++) {
                        View sub = row291
                                .getChildAt(ci);
                        if (sub instanceof
                                TextView) {
                            ((TextView) sub)
                                    .setTextColor(
                                            FinderPlugin325.on(activity)
                                            ? FinderPlugin325.TEXT
                                            : sel
                                            ? Color.WHITE
                                            : 0xFFDDDDDD);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 3.198: file names were squeezed to zero width
     * (sidebar 168dp + preview 190dp + fixed list
     * columns 286dp on a ~360dp phone). Shrink the
     * sidebar, hide preview on narrow windows or
     * non-Files tabs; list Size/Kind columns are
     * zero-width in smali. Sidebar always visible.
     */
    private static void fitFinderColumns(
            Activity activity) {
        try {
            if (FinderPlugin325.on(activity)) {
                float widthDp325 = activity.getResources().getDisplayMetrics().widthPixels
                        / activity.getResources().getDisplayMetrics().density;
                View sidebar325 = fieldView(activity, "sidebar");
                if (sidebar325 != null && sidebar325.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams lp325 = (LinearLayout.LayoutParams) sidebar325.getLayoutParams();
                    lp325.width = dp(activity, (int) FinderPlugin325.sidebarWidthDp325(widthDp325));
                    sidebar325.setLayoutParams(lp325);
                }
                View preview325 = fieldView(activity, "previewPane");
                if (preview325 != null && !"Files".equals(currentType())) {
                    preview325.setVisibility(View.GONE);
                }
                return;
            }
            float widthDp = activity.getResources()
                    .getDisplayMetrics().widthPixels
                    / activity.getResources()
                            .getDisplayMetrics().density;
            View sidebar = fieldView(activity,
                    "sidebar");
            if (sidebar != null) {
                sidebar.setVisibility(View.VISIBLE);
                if (widthDp < 600f
                        && sidebar.getLayoutParams()
                                instanceof LinearLayout
                                        .LayoutParams) {
                    LinearLayout.LayoutParams lp =
                            (LinearLayout.LayoutParams)
                                    sidebar
                                            .getLayoutParams();
                    lp.width = dp(activity, 136);
                    sidebar.setLayoutParams(lp);
                }
            }
            View preview = fieldView(activity,
                    "previewPane");
            if (preview != null) {
                preview.setVisibility(
                        widthDp >= 600f
                                && "Files".equals(
                                        currentType())
                                ? View.VISIBLE
                                : View.GONE);
            }
        } catch (Throwable ignored) {
        }
    }

    private static GradientDrawable macBar() {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{MAC_BAR_TOP,
                        MAC_BAR_BOTTOM});
        return g;
    }

    private static GradientDrawable macTab(
            Activity a, boolean active) {
        if (FinderPlugin325.on(a)) {
            GradientDrawable g325 = new GradientDrawable();
            g325.setColor(active ? FinderPlugin325.SEGMENT_BG : FinderPlugin325.TOOLBAR);
            g325.setCornerRadius(dp(a, 7));
            if (active) g325.setStroke(1, FinderPlugin325.SEPARATOR);
            return g325;
        }
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                active ? new int[]{0xFFFFFFFF,
                        MAC_TAB_ACTIVE}
                        : new int[]{0xFFC4C4C4,
                                MAC_TAB_INACTIVE});
        float r = dp(a, 7);
        g.setCornerRadii(new float[]{r, r, r, r,
                0, 0, 0, 0});
        g.setStroke(1, 0xFF8A8A8A);
        return g;
    }

    private static String storedViewMode(
            Activity a, String type) {
        try {
            SharedPreferences p = a
                    .getSharedPreferences(
                            "control_prefs", 0);
            return normalizeViewMode(type, p.getString(
                    "finder_view_" + type, null));
        } catch (Throwable t) {
            return defaultViewMode(type);
        }
    }

    private static void storeViewMode(Activity a,
            TabState t) {
        try {
            a.getSharedPreferences("control_prefs", 0)
                    .edit().putString(
                            "finder_view_" + t.type,
                            t.viewMode).apply();
        } catch (Throwable ignored) {
        }
    }

    private static String viewModeOf(Activity a,
            TabState t) {
        if (t.viewMode == null) {
            t.viewMode = storedViewMode(a, t.type);
        }
        return t.viewMode;
    }

    private static void rebuildTabBar(
            final Activity activity) {
        tabBar.removeAllViews();
        for (int i = 0; i < tabs.size(); i++) {
            final int idx = i;
            boolean sel = i == currentIndex;
            LinearLayout tab = new LinearLayout(
                    activity);
            tab.setOrientation(
                    LinearLayout.HORIZONTAL);
            tab.setGravity(Gravity.CENTER_VERTICAL);
            tab.setBackground(macTab(activity,
                    sel));
            tab.setPadding(dp(activity, 10), 0,
                    dp(activity, 4), 0);
            // Whole tab tappable, not label only;
            // close child still consumes its tap.
            tab.setClickable(true);
            tab.setOnClickListener(
                    v -> switchTo(activity, idx));
            TextView label = new TextView(activity);
            label.setText(tabTitle(tabs.get(i)));
            label.setTextSize(13f);
            label.setTextColor(FinderPlugin325.on(activity) ? FinderPlugin325.TEXT : MAC_TEXT);
            label.setBackgroundColor(0);
            label.setHighlightColor(0);
            label.setShadowLayer(0f, 0f, 0f, 0);
            if (sel) {
                label.setTypeface(null,
                        android.graphics.Typeface
                                .BOLD);
            }
            label.setClickable(true);
            label.setOnClickListener(
                    v -> switchTo(activity, idx));
            // 3.292: tab type custom icon
            // (finder/<type>, same catalog
            // icon as the sidebar row).
            if (CustomIcons291.enabled(
                    activity)) {
                String type = tabs.get(i).type;
                String tabKey326 = "finder/" + type;
                if ("Files".equals(type)) {
                    String ttl326 = tabTitle(tabs.get(i));
                    if (ttl326 != null && !ttl326.isEmpty()
                            && !"Files".equals(ttl326)
                            && !"Places".equals(ttl326)) {
                        tabKey326 = "finder/" + ttl326;
                    }
                }
                android.graphics.Bitmap bmp =
                        CustomIcons291.bitmap(
                                activity,
                                tabKey326,
                                CustomIcons291
                                        .glyphOf(
                                                tabKey326,
                                                17),
                                dp(activity, 18),
                                0xFF0A84FF);
                if (bmp != null) {
                    ImageView tabIcon =
                            new ImageView(
                                    activity);
                    tabIcon.setImageBitmap(bmp);
                    LinearLayout.LayoutParams
                            ilp = new LinearLayout
                                    .LayoutParams(
                                            dp(activity,
                                                    18),
                                            dp(activity,
                                                    18));
                    ilp.rightMargin =
                            dp(activity, 5);
                    tab.addView(tabIcon, ilp);
                }
            }
            tab.addView(label);
            TextView close = new TextView(activity);
            close.setText(" \u00D7");
            if (!FinderPlugin325.on(activity)
                    && CustomIcons291.enabled(
                    activity)) {
                android.graphics.drawable.Drawable
                        cd = CustomIcons291
                                .compoundKey(
                                        activity,
                                        "finder-tab/close",
                                        26,
                                        dp(activity, 14),
                                        0xFF555555);
                if (cd != null) {
                    close.setText("");
                    close.setCompoundDrawables(
                            cd, null, null, null);
                    close.setContentDescription(
                            "Close tab");
                }
            }
            close.setTextSize(15f);
            close.setTextColor(0xFF555555);
            close.setPadding(dp(activity, 6), 0,
                    dp(activity, 6), 0);
            close.setClickable(true);
            close.setOnClickListener(
                    v -> closeTab(activity, idx));
            tab.addView(close);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            -2, dp(activity, 32));
            lp.rightMargin = dp(activity, 2);
            tabBar.addView(tab, lp);
        }
        TextView plus = new TextView(activity);
        plus.setText("+");
        if (!FinderPlugin325.on(activity)
                && CustomIcons291.enabled(activity)) {
            android.graphics.drawable.Drawable pd =
                    CustomIcons291.compoundKey(
                            activity,
                            "finder-tab/new", 17,
                            dp(activity, 18),
                            0xFF0A84FF);
            if (pd != null) {
                plus.setText("");
                plus.setCompoundDrawables(pd,
                        null, null, null);
                plus.setContentDescription(
                        "New tab");
            }
        }
        plus.setTextSize(18f);
        plus.setTextColor(FinderPlugin325.on(activity) ? FinderPlugin325.DIM : MAC_TEXT);
        plus.setGravity(Gravity.CENTER);
        plus.setPadding(dp(activity, 12), 0,
                dp(activity, 12), 0);
        plus.setClickable(true);
        plus.setOnClickListener(v ->
                showNewTab(activity, "Files"));
        tabBar.addView(plus, new LinearLayout
                .LayoutParams(-2, dp(activity, 32)));
    }

    private static void applyTab(Activity activity) {
        if (owner != activity || tabBar == null
                || paneHost == null
                || tabBar.getContext() != activity
                || paneHost.getContext()
                        != activity) {
            // Never draw into the other task's
            // chrome (3.289): build/reuse this
            // activity's own tab bar + pane.
            ensureTabs(activity);
        }
        if (tabBar == null || paneHost == null
                || tabBar.getContext() != activity
                || paneHost.getContext()
                        != activity) {
            return;
        }
        if (tabs.isEmpty()) tabs.add(new TabState());
        currentIndex = Math.max(0, Math.min(
                currentIndex, tabs.size() - 1));
        TabState t = tabs.get(currentIndex);
        rebuildTabBar(activity);
        fitFinderColumns(activity);
        updateSidebarHighlight(activity);
        try {
            View back = fieldView(activity,
                    "backButton");
            if (back != null) back.setEnabled(true);
        } catch (Throwable ignored) {
        }
        if ("Files".equals(t.type)) {
            paneHost.setVisibility(View.GONE);
            // Independent Files tab directory.
            try {
                if (t.fileDir != null) {
                    java.lang.reflect.Method show =
                            declaredMethodInHierarchy(
                                    activity.getClass(),
                                    "show",
                                    java.io.File.class);
                    if (show == null) return;
                    show.setAccessible(true);
                    show.invoke(activity,
                            new java.io.File(
                                    t.fileDir));
                }
            } catch (Throwable ignored) {
            }
            return;
        }
        if (t.view == null) {
            t.view = buildTab(activity, t);
        }
        if (needsReattach(t.view.getParent() != null,
                t.view.getParent() == paneHost)) {
            if (t.view.getParent()
                    instanceof ViewGroup) {
                ((ViewGroup) t.view.getParent())
                        .removeView(t.view);
            }
            paneHost.addView(t.view,
                    new FrameLayout.LayoutParams(
                            -1, -1));
        }
        for (TabState other : tabs) {
            if (other.view != null) {
                other.view.setVisibility(
                        other == t ? View.VISIBLE
                                : View.GONE);
            }
        }
        paneHost.setVisibility(View.VISIBLE);
        paneHost.bringToFront();
        if ("Messages".equals(t.type)) {
            messagesBody = t.body;
            messagesScrollView = t.scrollView;
            messagesLevel = t.msgLevel;
            messagesAddress = t.msgAddress;
            messagesFileIndex = t.msgIndex;
            if (messagesThreads != null) {
                renderMessages(activity);
            }
        }
    }

    private static View buildTab(Activity activity,
            TabState tabState) {
        String tab = tabState.type;
        ScrollView scroll = new ScrollView(activity);
        scroll.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.CONTENT : Color.BLACK);
        // 3.391 (Tim: Settings cutoff at
        // bottom): dp-based bottom padding
        // (was 32px) so last categories
        // scroll clear of Places footer.
        scroll.setClipToPadding(false);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(16, 8, 16, dp(activity, 96.0f));
        scroll.addView(body);
        tabState.body = body;
        tabState.scrollView = scroll;
        if ("Messages".equals(tab)) {
            messagesBody = body;
            messagesScrollView = scroll;
            loadMessages(activity);
        } else if ("Settings".equals(tab)) {
            buildSettings(activity, body);
            // 3.395: return body host directly;
            // list window has fixed header + own scroll
            LinearLayout host395 = new LinearLayout(activity);
            host395.setOrientation(LinearLayout.VERTICAL);
            host395.setPadding(16, 8, 16, 8);
            if (body.getParent() != null) {
                ((ViewGroup) body.getParent()).removeView(body);
            }
            host395.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
            tabState.body = body;
            return host395;
        } else if ("Applications".equals(tab)) {
            buildApps(activity, body, false, tabState);
        } else if ("Decompiler".equals(tab)) {
            buildApps(activity, body, true, tabState);
        }
        return scroll;
    }

    /** 3.330: Finder app icons rounded clean
     *  (squircle clip, no square backing tile);
     *  Holographic pack keeps its round rim. */
    private static android.graphics.drawable.Drawable
            finderAppIcon330(Activity a,
                    android.graphics.drawable.Drawable d,
                    String pkg) {
        if (d == null) return null;
        if (HolographicIcons328.selected(a)) {
            return IconPacks.wrapAppIcon(a, d, pkg);
        }
        return FinderPlugin325.on(a)
                ? new IconPacks.MaskedIcon(d, 2)
                : d;
    }

    private static void whiteText330(View v) {
        if (v instanceof TextView) {
            ((TextView) v).setTextColor(
                    Color.WHITE);
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0;
                    i < g.getChildCount(); i++) {
                whiteText330(g.getChildAt(i));
            }
        }
    }

    private static TextView text(Activity a, String s,
            float size) {
        TextView t = new TextView(a);
        t.setText(s);
        // 3.330: Finder light window labels are
        // plain dark text. White text here made
        // high-contrast black pills in app grid.
        t.setTextColor(FinderPlugin325.on(a)
                ? FinderPlugin325.TEXT : Color.WHITE);
        t.setBackgroundColor(0);
        t.setHighlightColor(0);
        t.setShadowLayer(0f, 0f, 0f, 0);
        t.setTextSize(size);
        t.setPadding(16, 14, 16, 14);
        return t;
    }


    /** 3.292: row text with custom icon
     *  compound instead of emoji prefix
     *  when the module is ON; emoji text
     *  exactly as before when OFF. */
    private static TextView iconText(
            Activity a, String emoji,
            String rest, float size,
            String iconKey) {
        if (CustomIcons291.enabled(a)) {
            android.graphics.drawable.Drawable d =
                    CustomIcons291.compoundKey(a,
                            iconKey, 17,
                            dp(a, 20), 0xFF0A84FF);
            if (d != null) {
                TextView t = text(a, rest, size);
                t.setCompoundDrawables(d, null,
                        null, null);
                t.setCompoundDrawablePadding(
                        dp(a, 8));
                return t;
            }
        }
        return text(a, emoji + " " + rest, size);
    }

    /** 3.292: big pane icon (preview). */
    private static View bigIcon(Activity a,
            String emoji, String iconKey) {
        if (CustomIcons291.enabled(a)) {
            android.graphics.Bitmap bmp =
                    CustomIcons291.bitmap(a,
                            iconKey,
                            CustomIcons291.glyphOf(
                                    iconKey, 17),
                            dp(a, 56), 0xFF0A84FF);
            if (bmp != null) {
                ImageView iv = new ImageView(a);
                iv.setImageBitmap(bmp);
                iv.setPadding(16, 14, 16, 14);
                return iv;
            }
        }
        return text(a, emoji, 44f);
    }

    private static Button button(Activity a, String s,
            View.OnClickListener click) {
        Button b = new Button(a);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(click);
        return b;
    }

    // ---- Messages tab: conversation folders, ----
    // ---- each message a text file inside    ----

    static final class ThreadRow {
        String address;
        String latest;
        final List<String> bodies = new ArrayList<>();
        final List<Long> dates = new ArrayList<>();
        final List<Integer> types = new ArrayList<>();
    }

    /** Rows: {address, body, dateMillis?, type?}. */
    static List<ThreadRow> groupThreads(
            List<String[]> rows) {
        Map<String, ThreadRow> by = new LinkedHashMap<>();
        for (String[] r : rows) {
            if (r == null || r.length < 2) continue;
            String addr = r[0] == null ? "" : r[0];
            ThreadRow t = by.get(addr);
            if (t == null) {
                t = new ThreadRow();
                t.address = addr;
                t.latest = r[1];
                by.put(addr, t);
            }
            t.bodies.add(r[1] == null ? "" : r[1]);
            long date = 0;
            int type = 0;
            try {
                if (r.length > 2 && r[2] != null) {
                    date = Long.parseLong(r[2]);
                }
                if (r.length > 3 && r[3] != null) {
                    type = Integer.parseInt(r[3]);
                }
            } catch (Throwable ignored) {
            }
            t.dates.add(date);
            t.types.add(type);
        }
        return new ArrayList<>(by.values());
    }

    /** Text-file name for one message in a folder. */
    static String messageFileName(long dateMillis,
            int type, int index) {
        String when = dateMillis > 0
                ? new SimpleDateFormat(
                        "yyyy-MM-dd_HHmm", Locale.US)
                        .format(new Date(dateMillis))
                : "no-date";
        String kind = type == Telephony.Sms
                .MESSAGE_TYPE_SENT ? "sent" : "received";
        return when + "_" + kind + "_" + index + ".txt";
    }

    private static void loadMessages(
            final Activity activity) {
        loadMessages392(activity, true);
    }

    // 3.392 (Tim: Control Messages contain
    // IMS texts, all views): Finder tab load
    // read ONLY the SMS provider, so IMS
    // (SIP MESSAGE, MmscIms kind "ims") and
    // the other Control-number relay texts
    // (sms5/MMSC/gateway) that ring, stack
    // and Finder standalone already show
    // were missing here. Sync the relay
    // inbox first, then merge stored rows
    // with carrier SMS, newest first.
    private static void loadMessages392(
            final Activity activity,
            boolean syncFirst) {
        if (messagesBody == null) return;
        if (syncFirst) {
            try {
                MmscIms.syncQuiet(activity, () -> {
                    if (messagesBody != null) {
                        loadMessages392(activity,
                                false);
                    }
                });
            } catch (Throwable ignored) {
            }
        }
        messagesBody.removeAllViews();
        messagesBody.addView(text(activity,
                "Loading conversations\u2026", 16f));
        new Thread(() -> {
            List<String[]> rows = new ArrayList<>();
            Cursor c = null;
            try {
                c = activity.getContentResolver().query(
                        Telephony.Sms.CONTENT_URI,
                        new String[]{"address", "body",
                                "date", "type"},
                        null, null, "date DESC LIMIT 2000");
                while (c != null && c.moveToNext()) {
                    rows.add(new String[]{c.getString(0),
                            c.getString(1),
                            String.valueOf(c.getLong(2)),
                            String.valueOf(c.getInt(3))});
                }
            } catch (Throwable ignored) {
            } finally {
                if (c != null) {
                    try { c.close(); }
                    catch (Throwable ignored) {}
                }
            }
            int ims392 = 0;
            try {
                for (MmscIms.Stored st
                        : MmscIms.storedMessages(
                                activity)) {
                    if (st == null) continue;
                    String from = st.from == null
                            || st.from.isEmpty()
                            ? "Control" : st.from;
                    String kind = st.kind == null
                            ? "" : st.kind;
                    String label;
                    if ("ims".equals(kind)) {
                        label = from + " \u00b7 IMS";
                        ims392++;
                    } else if ("mmsc".equals(kind)) {
                        label = from
                                + " \u00b7 Control MMS";
                    } else if (SmsGateway386.KIND
                            .equals(kind)) {
                        // Gateway thread-as-SMS:
                        // merge with carrier SMS
                        // thread for that number.
                        label = from;
                    } else {
                        label = from
                                + " \u00b7 Control SMS";
                    }
                    rows.add(new String[]{label,
                            st.body == null
                                    ? "" : st.body,
                            String.valueOf(st.time),
                            String.valueOf(st.mine
                                    ? Telephony.Sms
                                            .MESSAGE_TYPE_SENT
                                    : Telephony.Sms
                                            .MESSAGE_TYPE_INBOX)});
                }
            } catch (Throwable t) {
                try {
                    StartupGuard.breadcrumb(
                            activity,
                            "ims-messages-3.392"
                            + " finder-tab failed "
                            + t);
                } catch (Throwable ignored) {
                }
            }
            rows.sort((a, b) -> {
                long da = 0, db = 0;
                try {
                    da = Long.parseLong(a[2]);
                } catch (Throwable ignored) {
                }
                try {
                    db = Long.parseLong(b[2]);
                } catch (Throwable ignored) {
                }
                return Long.compare(db, da);
            });
            try {
                StartupGuard.breadcrumb(activity,
                        "ims-messages-3.392"
                        + " finder-tab ims=" + ims392
                        + " rows=" + rows.size());
            } catch (Throwable ignored) {
            }
            messagesThreads = groupThreads(rows);
            activity.runOnUiThread(
                    () -> renderMessages(activity));
        }, "finder-tab-messages").start();
    }

    private static ThreadRow currentThread() {
        if (messagesThreads == null
                || messagesAddress == null) {
            return null;
        }
        for (ThreadRow t : messagesThreads) {
            if (messagesAddress.equals(t.address)) {
                return t;
            }
        }
        return null;
    }

    private static void saveMessagesScroll() {
        if (messagesScrollView != null
                && messagesLevel >= 0
                && messagesLevel < 3) {
            messagesScroll[messagesLevel] =
                    messagesScrollView.getScrollY();
        }
    }

    private static TabState messagesTab() {
        for (TabState t : tabs) {
            if (t.body != null
                    && t.body == messagesBody) {
                return t;
            }
        }
        return currentTab();
    }

    private static void renderMessages(
            final Activity activity) {
        if (messagesBody == null) return;
        LinearLayout body = messagesBody;
        body.removeAllViews();
        // 3.212 (Tim screenshot): no duplicate
        // List/Icons/Preview buttons in the pane;
        // the top-right Finder view buttons drive
        // display type (onFinderViewMode).
        if (messagesThreads == null) {
            body.addView(text(activity,
                    "Loading conversations\u2026", 16f));
            return;
        }
        ThreadRow thread = currentThread();
        if (messagesLevel > 0 && thread == null) {
            messagesLevel = 0;
            messagesAddress = null;
            messagesFileIndex = -1;
        }
        if (messagesLevel == 2 && thread != null
                && (messagesFileIndex < 0
                        || messagesFileIndex
                                >= thread.bodies.size())) {
            messagesLevel = 1;
            messagesFileIndex = -1;
        }
        if (messagesLevel == 0) {
            renderConversationFolders(activity, body);
        } else if (messagesLevel == 1) {
            renderMessageFiles(activity, body, thread);
        } else {
            renderMessageText(activity, body, thread);
        }
        final int y = messagesScroll[messagesLevel];
        if (messagesScrollView != null) {
            messagesScrollView.post(
                    () -> messagesScrollView
                            .scrollTo(0, y));
        }
    }

    private static void openThread(
            Activity activity, ThreadRow t) {
        saveMessagesScroll();
        messagesAddress = t.address;
        messagesLevel = 1;
        messagesFileIndex = -1;
        messagesScroll[1] = 0;
        TabState mt = messagesTab();
        mt.msgLevel = 1;
        mt.msgAddress = t.address;
        mt.msgIndex = -1;
        mt.previewKey = null;
        // Tab now says the thread number.
        rebuildTabBar(activity);
        renderMessages(activity);
    }

    private static void openMessageFile(
            Activity activity, int idx) {
        saveMessagesScroll();
        messagesFileIndex = idx;
        messagesLevel = 2;
        messagesScroll[2] = 0;
        TabState mt = messagesTab();
        mt.msgLevel = 2;
        mt.msgIndex = idx;
        renderMessages(activity);
    }

    private static LinearLayout gridCell(
            Activity activity, String glyph,
            String title, String sub) {
        return gridCell(activity, glyph, title,
                sub, null);
    }

    private static LinearLayout gridCell(
            Activity activity, String glyph,
            String title, String sub,
            String iconKey) {
        LinearLayout cell = new LinearLayout(activity);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(6, 12, 6, 12);
        View iconView = null;
        if (iconKey != null
                && CustomIcons291.enabled(
                        activity)) {
            android.graphics.Bitmap bmp =
                    CustomIcons291.bitmap(activity,
                            iconKey,
                            CustomIcons291.glyphOf(
                                    iconKey, 17),
                            dp(activity, 52),
                            0xFF0A84FF);
            if (bmp != null) {
                ImageView iv =
                        new ImageView(activity);
                iv.setImageBitmap(bmp);
                iconView = iv;
            }
        }
        if (iconView == null) {
            TextView icon = text(activity, glyph,
                    40f);
            icon.setGravity(Gravity.CENTER);
            iconView = icon;
        }
        cell.addView(iconView);
        TextView t = text(activity, title, 12f);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        cell.addView(t);
        if (sub != null) {
            TextView st = text(activity, sub, 11f);
            st.setGravity(Gravity.CENTER);
            st.setTextColor(FinderPlugin325.on(activity) ? FinderPlugin325.DIM : 0xFFAAAAAA);
            cell.addView(st);
        }
        cell.setClickable(true);
        return cell;
    }

    private static void renderConversationFolders(
            final Activity activity,
            LinearLayout body) {
        TabState mt = messagesTab();
        String mode = viewModeOf(activity, mt);
        // 3.392 (Tim: compose shows nothing):
        // Finder Messages tab had NO compose
        // entry at all -- only the standalone
        // FinderMessagesActivity toolbar had
        // one. Visible header on every mode,
        // empty mailbox included.
        LinearLayout composeHeader392 =
                new LinearLayout(activity);
        composeHeader392.setOrientation(
                LinearLayout.HORIZONTAL);
        composeHeader392.setGravity(
                Gravity.CENTER_VERTICAL);
        TextView composeTitle392 = text(activity,
                "Messages", 17f);
        composeTitle392.setTypeface(
                android.graphics.Typeface.DEFAULT_BOLD);
        composeHeader392.addView(composeTitle392,
                new LinearLayout.LayoutParams(
                        0, -2, 1f));
        Button composeBtn392 = new Button(activity);
        composeBtn392.setText("✎ New");
        composeBtn392.setAllCaps(false);
        composeBtn392.setMinHeight(dp(activity, 48));
        composeBtn392.setContentDescription(
                "Compose a new message");
        composeBtn392.setOnClickListener(v -> {
            try {
                StartupGuard.breadcrumb(activity,
                        MessagesViews348.MARKER392
                        + " finder-tab compose tap");
            } catch (Throwable ignored) {
            }
            MessagesViews348.showCompose(activity,
                    null,
                    () -> loadMessages(activity));
        });
        composeHeader392.addView(composeBtn392);
        body.addView(composeHeader392);
        if (messagesThreads.isEmpty()) {
            body.addView(text(activity,
                    "No messages (SMS permission "
                            + "or empty mailbox)", 16f));
            return;
        }
        if ("grid".equals(mode)) {
            LinearLayout row = null;
            int col = 0;
            for (final ThreadRow t : messagesThreads) {
                if (col == 0) {
                    row = new LinearLayout(activity);
                    row.setOrientation(
                            LinearLayout.HORIZONTAL);
                    body.addView(row);
                }
                LinearLayout cell = gridCell(activity,
                        "\uD83D\uDCC1", t.address,
                        t.bodies.size() + " messages",
                        "finder/thread-folder");
                cell.setOnClickListener(v ->
                        openThread(activity, t));
                cell.setLongClickable(true);
                cell.setOnLongClickListener(v ->
                        threadLongPressMenu(activity,
                                t));
                row.addView(cell, new LinearLayout
                        .LayoutParams(0, -2, 1f));
                col = (col + 1) % 3;
            }
            return;
        }
        if ("preview".equals(mode)) {
            ThreadRow sel = null;
            for (ThreadRow t : messagesThreads) {
                if (t.address != null && t.address
                        .equals(mt.previewKey)) {
                    sel = t;
                }
            }
            if (sel == null) sel = messagesThreads.get(0);
            final ThreadRow selected = sel;
            LinearLayout split = new LinearLayout(
                    activity);
            split.setOrientation(
                    LinearLayout.HORIZONTAL);
            LinearLayout left = new LinearLayout(
                    activity);
            left.setOrientation(LinearLayout.VERTICAL);
            for (final ThreadRow t : messagesThreads) {
                TextView r = iconText(activity,
                        "\uD83D\uDCC1", t.address
                                + " (" + t.bodies.size()
                                + ")", 14f,
                        "finder/thread-folder");
                if (t == selected) {
                    r.setBackgroundColor(
                            MAC_SELECTION);
                    whiteText330(r);
                }
                r.setClickable(true);
                r.setOnClickListener(v -> {
                    mt.previewKey = t.address;
                    renderMessages(activity);
                });
                r.setLongClickable(true);
                r.setOnLongClickListener(v ->
                        threadLongPressMenu(activity,
                                t));
                left.addView(r);
            }
            split.addView(left, new LinearLayout
                    .LayoutParams(0, -2, 1f));
            LinearLayout preview = new LinearLayout(
                    activity);
            preview.setOrientation(
                    LinearLayout.VERTICAL);
            preview.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.PREVIEW : 0xFF1A1A1A);
            preview.setPadding(12, 12, 12, 12);
            preview.addView(bigIcon(activity,
                    "\uD83D\uDCC1",
                    "finder/thread-folder"));
            preview.addView(text(activity,
                    selected.address, 16f));
            preview.addView(text(activity,
                    selected.bodies.size()
                            + " messages\n\n"
                            + selected.latest
                            + "\n\nTap preview to open",
                    14f));
            preview.setClickable(true);
            preview.setOnClickListener(v ->
                    openThread(activity, selected));
            preview.setLongClickable(true);
            preview.setOnLongClickListener(v ->
                    threadLongPressMenu(activity,
                            selected));
            split.addView(preview, new LinearLayout
                    .LayoutParams(0, -2, 1f));
            body.addView(split);
            return;
        }
        for (final ThreadRow t : messagesThreads) {
            TextView row = iconText(activity,
                    "\uD83D\uDCC1", t.address
                            + "  (" + t.bodies.size()
                            + ")\n" + t.latest, 15f,
                    "finder/thread-folder");
            row.setClickable(true);
            row.setOnClickListener(v ->
                    openThread(activity, t));
            row.setLongClickable(true);
            row.setOnLongClickListener(v ->
                    threadLongPressMenu(activity, t));
            body.addView(row);
        }
    }

    private static void renderMessageFiles(
            final Activity activity,
            LinearLayout body,
            final ThreadRow thread) {
        TabState mt = messagesTab();
        String mode = viewModeOf(activity, mt);
        // 3.212: no pane title; tab says number.
        if ("grid".equals(mode)) {
            LinearLayout row = null;
            int col = 0;
            for (int i = 0; i < thread.bodies.size();
                    i++) {
                final int idx = i;
                if (col == 0) {
                    row = new LinearLayout(activity);
                    row.setOrientation(
                            LinearLayout.HORIZONTAL);
                    body.addView(row);
                }
                LinearLayout cell = gridCell(activity,
                        "\uD83D\uDCC4",
                        messageFileName(
                                thread.dates.get(i),
                                thread.types.get(i), i),
                        null, "finder/message-file");
                cell.setOnClickListener(v ->
                        openMessageFile(activity, idx));
                cell.setLongClickable(true);
                cell.setOnLongClickListener(v ->
                        messageLongPressMenu(activity,
                                thread, idx));
                row.addView(cell, new LinearLayout
                        .LayoutParams(0, -2, 1f));
                col = (col + 1) % 3;
            }
            return;
        }
        if ("preview".equals(mode)
                && !thread.bodies.isEmpty()) {
            int selIdx = 0;
            try {
                selIdx = Math.max(0, Math.min(
                        Integer.parseInt(
                                mt.previewKey),
                        thread.bodies.size() - 1));
            } catch (Throwable ignored) {
            }
            final int selected = selIdx;
            LinearLayout split = new LinearLayout(
                    activity);
            split.setOrientation(
                    LinearLayout.HORIZONTAL);
            LinearLayout left = new LinearLayout(
                    activity);
            left.setOrientation(LinearLayout.VERTICAL);
            for (int i = 0; i < thread.bodies.size();
                    i++) {
                final int idx = i;
                TextView r = iconText(activity,
                        "\uD83D\uDCC4",
                        messageFileName(
                                thread.dates.get(i),
                                thread.types.get(i), i),
                        12f, "finder/message-file");
                if (i == selected) {
                    r.setBackgroundColor(
                            MAC_SELECTION);
                    whiteText330(r);
                }
                r.setClickable(true);
                r.setOnClickListener(v -> {
                    mt.previewKey =
                            String.valueOf(idx);
                    renderMessages(activity);
                });
                r.setLongClickable(true);
                r.setOnLongClickListener(v ->
                        messageLongPressMenu(activity,
                                thread, idx));
                left.addView(r);
            }
            split.addView(left, new LinearLayout
                    .LayoutParams(0, -2, 1f));
            TextView preview = text(activity,
                    thread.bodies.get(selected)
                            + "\n\nTap preview to open",
                    15f);
            preview.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.PREVIEW : 0xFF1A1A1A);
            preview.setClickable(true);
            preview.setOnClickListener(v ->
                    openMessageFile(activity,
                            selected));
            preview.setLongClickable(true);
            preview.setOnLongClickListener(v ->
                    messageLongPressMenu(activity,
                            thread, selected));
            split.addView(preview, new LinearLayout
                    .LayoutParams(0, -2, 1f));
            body.addView(split);
            return;
        }
        for (int i = 0; i < thread.bodies.size();
                i++) {
            final int idx = i;
            String name = messageFileName(
                    thread.dates.get(i),
                    thread.types.get(i), i);
            String bodyText = thread.bodies.get(i);
            String preview = bodyText.length() > 80
                    ? bodyText.substring(0, 80) + "\u2026"
                    : bodyText;
            TextView row = iconText(activity,
                    "\uD83D\uDCC4", name
                            + "\n" + preview, 15f,
                    "finder/message-file");
            row.setClickable(true);
            row.setOnClickListener(v ->
                    openMessageFile(activity, idx));
            row.setLongClickable(true);
            row.setOnLongClickListener(v ->
                    messageLongPressMenu(activity,
                            thread, idx));
            body.addView(row);
        }
    }

    private static void renderMessageText(
            final Activity activity,
            LinearLayout body,
            final ThreadRow thread) {
        int i = messagesFileIndex;
        // 3.212: no pane title; tab says number.
        String when = thread.dates.get(i) > 0
                ? new SimpleDateFormat(
                        "yyyy-MM-dd HH:mm", Locale.US)
                        .format(new Date(
                                thread.dates.get(i)))
                : "";
        body.addView(text(activity,
                thread.address + "  " + when + "  "
                        + (thread.types.get(i)
                                == Telephony.Sms
                                        .MESSAGE_TYPE_SENT
                                ? "sent" : "received"),
                13f));
        TextView msg = text(activity,
                thread.bodies.get(i), 17f);
        msg.setTextIsSelectable(true);
        final int msgIdx = i;
        msg.setLongClickable(true);
        msg.setOnLongClickListener(v ->
                messageLongPressMenu(activity,
                        thread, msgIdx));
        body.addView(msg);
    }

    // ---- long-press menus: threads/messages ----

    static String[] threadMenuLabels() {
        return new String[]{"Open", "Copy number",
                "Delete thread"};
    }

    static String[] messageMenuLabels() {
        return new String[]{"Open", "Copy text",
                "Delete message"};
    }

    private static void copyText(Activity activity,
            String label, String value) {
        try {
            ClipboardManager cm = (ClipboardManager)
                    activity.getSystemService(
                            Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData
                        .newPlainText(label, value));
            }
            Toast.makeText(activity, value,
                    Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    /**
     * Delete SMS provider rows for an address
     * (dateMs>0: only that message). Provider
     * delete needs Control as default SMS app;
     * otherwise honest toast, nothing hidden.
     */
    static void deleteMessages(
            final Activity activity,
            final String address, final long dateMs,
            final Runnable after) {
        new Thread(() -> {
            String result;
            try {
                String def = Telephony.Sms
                        .getDefaultSmsPackage(activity);
                if (def == null || !def.equals(
                        activity.getPackageName())) {
                    result = "Control is not the "
                            + "default SMS app, so "
                            + "provider messages "
                            + "can't be deleted";
                } else {
                    String where = "address=?";
                    String[] args = dateMs > 0
                            ? new String[]{address,
                                    String.valueOf(
                                            dateMs)}
                            : new String[]{address};
                    if (dateMs > 0) {
                        where += " AND date=?";
                    }
                    int n = activity
                            .getContentResolver()
                            .delete(Telephony.Sms
                                            .CONTENT_URI,
                                    where, args);
                    result = "Deleted " + n
                            + " message(s)";
                }
            } catch (Throwable t) {
                result = "Delete refused: " + t;
            }
            final String msg = result;
            activity.runOnUiThread(() -> {
                Toast.makeText(activity, msg,
                        Toast.LENGTH_LONG).show();
                if (after != null) after.run();
            });
        }, "finder-delete-messages").start();
        StartupGuard.breadcrumb(activity,
                "finder-delete-no-confirm-3.237");
    }

    private static void confirmDelete(
            Activity activity, String what,
            Runnable go) {
        try {
            new android.app.AlertDialog.Builder(
                    activity)
                    .setTitle("Delete " + what + "?")
                    .setMessage("This deletes "
                            + what + ". This can't "
                            + "be undone.")
                    .setPositiveButton("Delete",
                            (d, w) -> go.run())
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Throwable ignored) {
        }
    }

    private static boolean threadLongPressMenu(
            final Activity activity,
            final ThreadRow t) {
        List<LongPressRingMenu.Item> items =
                new ArrayList<>();
        String[] glyphs = {"\uD83D\uDCC1",
                "\uD83D\uDCCB", "\uD83D\uDDD1"};
        String[] labels = threadMenuLabels();
        for (int i = 0; i < labels.length; i++) {
            final String action = labels[i];
            items.add(new LongPressRingMenu.Item(
                    action, glyphs[i], () -> {
                        if ("Open".equals(action)) {
                            openThread(activity, t);
                        } else if ("Copy number"
                                .equals(action)) {
                            copyText(activity, "number",
                                    t.address);
                        } else {
                            // 3.237 (Tim): no delete
                            // confirmation for messages
                            // in Finder.
                            deleteMessages(
                                    activity,
                                    t.address, 0,
                                    () -> {
                                        messagesLevel = 0;
                                        messagesAddress = null;
                                        loadMessages(activity);
                                    });
                        }
                    }, "lp-thread/"
                            + CustomIcons291
                                    .slug(action),
                    CustomIcons291.glyphOf(
                            "lp-thread/"
                                    + CustomIcons291
                                            .slug(action),
                            17)));
        }
        StartupGuard.breadcrumb(activity,
                "finder-thread-longpress-3.212 "
                        + t.address);
        return LongPressRingMenu.show(activity,
                t.address, items);
    }

    private static boolean messageLongPressMenu(
            final Activity activity,
            final ThreadRow thread, final int idx) {
        if (idx < 0 || idx >= thread.bodies.size()) {
            return false;
        }
        List<LongPressRingMenu.Item> items =
                new ArrayList<>();
        String[] glyphs = {"\uD83D\uDCC4",
                "\uD83D\uDCCB", "\uD83D\uDDD1"};
        String[] labels = messageMenuLabels();
        for (int i = 0; i < labels.length; i++) {
            final String action = labels[i];
            items.add(new LongPressRingMenu.Item(
                    action, glyphs[i], () -> {
                        if ("Open".equals(action)) {
                            openMessageFile(activity,
                                    idx);
                        } else if ("Copy text"
                                .equals(action)) {
                            copyText(activity, "message",
                                    thread.bodies
                                            .get(idx));
                        } else {
                            // 3.237 (Tim): no delete
                            // confirmation for messages
                            // in Finder.
                            deleteMessages(
                                    activity,
                                    thread.address,
                                    thread.dates
                                            .get(idx),
                                    () -> loadMessages(
                                            activity));
                        }
                    }, "lp-message/"
                            + CustomIcons291
                                    .slug(action),
                    CustomIcons291.glyphOf(
                            "lp-message/"
                                    + CustomIcons291
                                            .slug(action),
                            45)));
        }
        StartupGuard.breadcrumb(activity,
                "finder-message-longpress-3.212 "
                        + thread.address);
        return LongPressRingMenu.show(activity,
                thread.address, items);
    }

    // ---- Settings tab ----

    private static void buildSettings(
            final Activity activity,
            LinearLayout body) {
        // 3.212 (Tim): entire settings menu in
        // the Finder Settings pane.
        // 3.213 (Tim): settings icons around a
        // circle, category option ring inside,
        // selected control centered at bottom.
        // 3.214 (Tim): settings were opening
        // the settings window -- contained now:
        // each category opens into the ring
        // with ALL its options; no category
        // rows launching SettingsActivity.
        // 3.238 (Tim): full settings view
        // like before, modified in Finder
        // settings -- entire settings list
        // in the pane, not the ring form.
        // Ring Settings stays its own form.
        // 3.256 (Tim): settings window like
        // before it was moved into Finder --
        // the list view -- built into the
        // Finder Settings view.
        // 3.286: never silently lose a whole
        // settings section (Security rows live
        // in the AdminAccount appendix).
        try {
            body.addView(SettingsRing
                    .buildListWindow(activity));
        } catch (Throwable t) {
            StartupGuard.breadcrumb(activity,
                    "finder-settings list FAILED "
                            + t);
        }
        // 3.366 (Tim screenshot): legacy
        // Ring/provisioning/security panel
        // below About removed. Unique rows
        // moved to canonical categories
        // (Ring & Controls zoom/animation/
        // haptics, Messages ring view,
        // Device admin provisioning admin);
        // duplicates (tilt, rotation,
        // calibrate, display-off) already
        // canonical. Values/prefs unchanged.
        StartupGuard.breadcrumb(activity,
                "finder-settings-legacy-panel-"
                        + "removed-3.366");
    }

    // ---- Applications / Decompiler tabs ----

    /**
     * Long-press ring actions for an app: same
     * options as the swipe-down inspector menu
     * in the ring (3.212 Tim), in the same
     * order as CircleMenuView.inspectorItems.
     * First label flips Lock/Unlock by state.
     */
    static String[] appMenuLabels() {
        return appMenuLabels(false);
    }

    static String[] appMenuLabels(boolean locked) {
        return new String[]{
                locked ? "Unlock app" : "Lock app",
                "Decompile", "Inject helper",
                "Activities", "Assets",
                "Databases", "Files", "Permissions",
                "Extract APK", "App info",
                "Force stop", "Clear cache",
                "Clear storage", "Uninstall",
                "Close"};
    }

    /**
     * Contained app/decompiler detail inside the
     * Finder pane (3.198): tap the detail to return
     * to the grid/list. No external activity.
     */
    private static void showAppDetail(
            final Activity activity,
            final LinearLayout body, String pkg,
            String label, boolean decompile) {
        showAppDetail(activity, body, pkg, label,
                decompile, currentTab());
    }

    private static void showAppDetail(
            final Activity activity,
            final LinearLayout body, String pkg,
            String label, boolean decompile,
            final TabState tab) {
        if (decompile) {
            // 3.363 root cause: workspace existed
            // (3.353) but no road called it; Finder
            // tap showed this old detail instead.
            showDecompiler363(activity, body, tab,
                    pkg, label, "finder-tap");
            return;
        }
        tab.detail = true;
        body.removeAllViews();
        StringBuilder sb = new StringBuilder();
        sb.append(label).append("\n").append(pkg);
        try {
            android.content.pm.PackageInfo pi =
                    activity.getPackageManager()
                            .getPackageInfo(pkg, 0);
            sb.append("\nVersion: ")
                    .append(pi.versionName)
                    .append(" (")
                    .append(pi.versionCode)
                    .append(")");
            if (pi.applicationInfo != null) {
                java.io.File apk = new java.io.File(
                        pi.applicationInfo.sourceDir);
                sb.append("\nAPK: ")
                        .append(apk.getAbsolutePath())
                        .append("\nAPK size: ")
                        .append(apk.length())
                        .append(" bytes");
                if (decompile) {
                    int dex = 0, entries = 0;
                    try (java.util.zip.ZipFile z =
                            new java.util.zip.ZipFile(
                                    apk)) {
                        java.util.Enumeration<
                                ? extends java.util.zip
                                        .ZipEntry> en =
                                z.entries();
                        while (en.hasMoreElements()) {
                            entries++;
                            if (en.nextElement()
                                    .getName()
                                    .endsWith(".dex")) {
                                dex++;
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    sb.append("\nDex files: ")
                            .append(dex)
                            .append("\nAPK entries: ")
                            .append(entries);
                }
            }
        } catch (Throwable ignored) {
        }
        sb.append("\n\nTap or Back to go back");
        TextView detail = text(activity,
                sb.toString(), 15f);
        detail.setClickable(true);
        detail.setOnClickListener(v -> {
            tab.detail = false;
            body.removeAllViews();
            buildApps(activity, body, decompile,
                    tab);
        });
        if (decompile) {
            // 3.352: first action in Finder decompiler
            // detail, with live helper status.
            android.widget.Button inject352 =
                    new android.widget.Button(activity);
            inject352.setText("Inject helper");
            inject352.setOnClickListener(v -> {
                try {
                    android.content.Intent it352 =
                            new android.content.Intent();
                    it352.setClassName(activity,
                            "app.control.launcher"
                                    + ".InjectBridgeActivity");
                    it352.putExtra(
                            "control.resedit_pkg", pkg);
                    it352.putExtra(
                            "control.resedit_label", label);
                    activity.startActivity(it352);
                } catch (Throwable t) {
                    Toast.makeText(activity,
                            "Inject helper failed: " + t,
                            Toast.LENGTH_LONG).show();
                }
            });
            body.addView(inject352);
            body.addView(text(activity,
                    InjectedBridge.statusLine(
                            activity, pkg), 13f));
        }
        body.addView(detail);
    }

    /** Long-press an app: inspector options. */
    private static boolean appLongPressMenu(
            final Activity activity,
            final LinearLayout body,
            final String pkg, final String label,
            final boolean decompile,
            final TabState tab) {
        boolean locked = InspectorGuard
                .isLockedSafe(activity, pkg);
        List<LongPressRingMenu.Item> items =
                new ArrayList<>();
        String[] glyphs = {"\uD83D\uDD12",
                "\uD83D\uDD27", "\uD83D\uDC89",
                "\u25B6",
                "\uD83D\uDCC1", "\uD83D\uDDC4",
                "\uD83D\uDCC2", "\uD83D\uDD11",
                "\uD83D\uDCE6", "\u2139",
                "\u23F9", "\uD83E\uDDF9",
                "\uD83D\uDDD1", "\uD83D\uDEAE",
                "\u2715"};
        String[] labels = appMenuLabels(locked);
        for (int i = 0; i < labels.length; i++) {
            final String action = labels[i];
            items.add(new LongPressRingMenu.Item(
                    action, glyphs[i], () ->
                    runInspectorAction(activity,
                            body, tab, pkg,
                            label, action),
                    "lp-app/"
                            + CustomIcons291
                                    .slug(action),
                    CustomIcons291.glyphOf(
                            "lp-app/"
                                    + CustomIcons291
                                            .slug(action),
                            3)));
        }
        StartupGuard.breadcrumb(activity,
                "finder-app-inspector-3.212 " + pkg);
        // 3.213: decompiler ring centre = stored
        // task screenshot in icon shape; refresh
        // capture in background for next time if
        // helper is running (app not foreground
        // here, so stored shot is the honest one).
        android.graphics.Bitmap shot =
                TaskShots.get(activity, pkg);
        return LongPressRingMenu
                .showWithCenterBitmap(activity,
                        label, items, shot);
    }

    /** Same actions as ring inspector menu. */
    private static void runInspectorAction(
            Activity activity, String pkg,
            String label, String action) {
        runInspectorAction(activity, null,
                null, pkg, label, action);
    }

    private static void runInspectorAction(
            Activity activity,
            LinearLayout body, TabState tab,
            String pkg,
            String label, String action) {
        try {
            android.content.Intent it = null;
            if (action.endsWith("lock app")) {
                Class<?> locked = Class.forName(
                        "app.control.launcher"
                                + ".LockedApps");
                java.lang.reflect.Method toggle =
                        locked.getDeclaredMethod(
                                "toggle",
                                Context.class,
                                String.class);
                toggle.setAccessible(true);
                Object now = toggle.invoke(null,
                        activity, pkg);
                Toast.makeText(activity,
                        label + (Boolean.TRUE
                                .equals(now)
                                ? " locked"
                                : " unlocked"),
                        Toast.LENGTH_SHORT).show();
                return;
            } else if ("Decompile".equals(action)) {
                // 3.332 (Tim: fix the decompiler
                // and make it work again):
                // restore the exact prior working
                // road -- Decompile opens the
                // full decompiler directly
                // (ResourceEditor, auto-convert,
                // all functions), contained in
                // the Finder task. No panel
                // workaround. Failure toasts and
                // Finder stays open.
                StartupGuard.breadcrumb(activity,
                        MARKER_363
                                + " finder-longpress "
                                + pkg);
                if (body != null && tab != null) {
                    showDecompiler363(activity,
                            body, tab, pkg, label,
                            "finder-longpress");
                    return;
                }
                it = InspectorGuard
                        .finderWorkspaceIntent(
                                activity, pkg, label,
                                "finder-longpress");
                if (it == null) return;
            } else if ("Inject helper".equals(action)) {
                // 3.352: Finder road gets the option
                // directly, not only inside decompiler.
                StartupGuard.breadcrumb(activity,
                        "inject-helper-top-3.352 finder "
                                + pkg);
                it = new android.content.Intent();
                it.setClassName(activity,
                        "app.control.launcher"
                                + ".InjectBridgeActivity");
                it.putExtra("control.resedit_pkg", pkg);
                it.putExtra("control.resedit_label",
                        label);
            } else if ("Activities".equals(action)) {
                it = new android.content.Intent();
                it.setClassName(activity,
                        "app.control.launcher"
                                + ".AppActivitiesActivity");
                it.putExtra(
                        "app.control.launcher.PACKAGE",
                        pkg);
                it.putExtra(
                        "app.control.launcher.LABEL",
                        label);
            } else if ("App info".equals(action)) {
                it = new android.content.Intent(
                        "android.settings"
                                + ".APPLICATION_DETAILS"
                                + "_SETTINGS",
                        android.net.Uri.parse(
                                "package:" + pkg));
            } else if ("Uninstall".equals(action)) {
                it = new android.content.Intent(
                        android.content.Intent
                                .ACTION_DELETE,
                        android.net.Uri.parse(
                                "package:" + pkg));
            } else if ("Force stop".equals(action)
                    || "Clear cache".equals(action)
                    || "Clear storage".equals(action)) {
                runAppMaintenance(activity, pkg,
                        label, action);
                return;
            } else if ("Close".equals(action)) {
                android.app.ActivityManager am =
                        (android.app.ActivityManager)
                                activity.getSystemService(
                                        Context
                                        .ACTIVITY_SERVICE);
                if (am != null) {
                    am.killBackgroundProcesses(pkg);
                }
                Toast.makeText(activity,
                        label + " closed",
                        Toast.LENGTH_SHORT).show();
                return;
            } else {
                // Assets/Databases/Files/
                // Permissions/Extract APK tabs.
                String tabName = "Extract APK"
                        .equals(action) ? "extract"
                        : action.toLowerCase(
                                java.util.Locale.US);
                Class<?> insp = Class.forName(
                        "app.control.launcher"
                                + ".AppInspectorActivity");
                java.lang.reflect.Method intent =
                        insp.getDeclaredMethod("intent",
                                Context.class,
                                String.class,
                                String.class,
                                String.class);
                intent.setAccessible(true);
                it = (android.content.Intent) intent
                        .invoke(null, activity, pkg,
                                label, tabName);
            }
            if (it != null) {
                activity.startActivity(it);
            }
        } catch (Throwable t) {
            Toast.makeText(activity,
                    action + ": " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Force stop / clear cache / clear storage
     * (3.212 Tim). Force stop goes through the
     * privileged helper (its forceStop op);
     * clear storage through device-owner DPM
     * when Control is device owner; clear
     * cache tries the package-manager cache
     * API. Anything Android refuses falls back
     * honestly to App info, never faked.
     */
    private static void runAppMaintenance(
            final Activity activity,
            final String pkg, final String label,
            final String action) {
        if ("Clear storage".equals(action)) {
            confirmDelete(activity,
                    "all storage for " + label,
                    () -> appMaintenanceGo(activity,
                            pkg, label, action));
            return;
        }
        appMaintenanceGo(activity, pkg, label,
                action);
    }

    private static void appMaintenanceGo(
            final Activity activity,
            final String pkg, final String label,
            final String action) {
        new Thread(() -> {
            String result = null;
            try {
                if ("Force stop".equals(action)) {
                    result = helperCall("forceStop",
                            pkg);
                    if (result == null) {
                        android.app.ActivityManager am =
                                (android.app
                                        .ActivityManager)
                                        activity
                                        .getSystemService(
                                                Context
                                                .ACTIVITY_SERVICE);
                        if (am != null) {
                            am.killBackgroundProcesses(
                                    pkg);
                        }
                        result = label
                                + " background"
                                + " processes killed"
                                + " (helper not"
                                + " running for a"
                                + " full force stop)";
                    }
                } else if ("Clear storage"
                        .equals(action)) {
                    result = clearStorageDpm(activity,
                            pkg);
                } else {
                    result = clearCachePm(activity,
                            pkg);
                }
            } catch (Throwable t) {
                result = action + " refused: " + t;
            }
            final String msg = result;
            activity.runOnUiThread(() -> {
                Toast.makeText(activity, msg,
                        Toast.LENGTH_LONG).show();
                if (msg != null && (msg.contains(
                        "refused")
                        || msg.contains(
                                "App info"))) {
                    runInspectorAction(activity, pkg,
                            label, "App info");
                }
            });
        }, "finder-app-maintenance").start();
    }

    /** PrivilegedHelperClient.<method>(pkg). */
    private static String helperCall(
            String method, String pkg) {
        try {
            Class<?> client = Class.forName(
                    "app.control.launcher"
                            + ".PrivilegedHelperClient");
            java.lang.reflect.Method running =
                    client.getDeclaredMethod(
                            "isRunning");
            if (!Boolean.TRUE.equals(
                    running.invoke(null))) {
                return null;
            }
            java.lang.reflect.Method m = client
                    .getDeclaredMethod(method,
                            String.class);
            Object r = m.invoke(null, pkg);
            if (r == null) return null;
            java.lang.reflect.Field ok =
                    r.getClass().getField("ok");
            java.lang.reflect.Field message =
                    r.getClass().getField("message");
            return (Boolean.TRUE.equals(ok.get(r))
                    ? "Done: " : "Refused: ")
                    + message.get(r);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String clearStorageDpm(
            Activity activity, String pkg) {
        try {
            android.app.admin.DevicePolicyManager
                    dpm = (android.app.admin
                            .DevicePolicyManager)
                            activity.getSystemService(
                                    Context
                                    .DEVICE_POLICY_SERVICE);
            if (dpm != null && dpm.isDeviceOwnerApp(
                    activity.getPackageName())) {
                final String[] out = {null};
                java.util.concurrent.CountDownLatch
                        latch = new java.util
                                .concurrent
                                .CountDownLatch(1);
                dpm.clearApplicationUserData(null,
                        pkg, Runnable::run,
                        (p, succeeded) -> {
                            out[0] = succeeded
                                    ? "Storage cleared"
                                            + " for " + p
                                    : "Clear storage"
                                            + " refused"
                                            + " for " + p;
                            latch.countDown();
                        });
                latch.await(10, java.util.concurrent
                        .TimeUnit.SECONDS);
                if (out[0] != null) return out[0];
            }
        } catch (Throwable ignored) {
        }
        return "Clear storage needs Control as"
                + " device owner; opening App info";
    }

    private static String clearCachePm(
            Activity activity, String pkg) {
        try {
            Object pm = activity.getPackageManager();
            java.lang.reflect.Method m = pm
                    .getClass().getMethod(
                            "deleteApplicationCacheFiles",
                            String.class,
                            Class.forName("android"
                                    + ".content.pm"
                                    + ".IPackageDataObserver"));
            m.invoke(pm, pkg, null);
            return "Cache clear requested for "
                    + pkg;
        } catch (Throwable t) {
            return "Clear cache refused (" + t
                    + "); opening App info";
        }
    }

    // 3.353 (Tim: decompiler view redone into
    // Finder): selecting an app in the Finder
    // sidebar Decompiler tab opens this contained
    // workspace in the right pane -- Finder tabs
    // above, Inject helper primary on top, section
    // rail + pane below. Every section keeps its
    // existing full road (same features, no loss);
    // light Finder plugin theme via text()/button()
    // and FinderPlugin325 colors, top icons stable.
    // Finder plugin OFF = same workspace in the
    // prior dark Finder (module fallback).
    public static final String MARKER_353_DECOMPILER =
            "finder-decompiler-3.353";

    private static final String[][] SECTIONS_353 = {
        {"Debug", "debug", "all",
         "Installed-copy truth, debuggable state, "
         + "run-as road, modify app files, database "
         + "editor, network watch."},
        {"Processes", "debug", "processes",
         "Process list, bridge ps, dumpsys activity, "
         + "refresh / force-stop."},
        {"Database", "debug", "database",
         "Browse tables/rows, edit cells, run SQL, "
         + "backup before write."},
        {"Network", "debug", "network",
         "Per-uid bytes, live sockets, packets/flows "
         + "from the helper."},
        {"Tracing", "debug", "tracing",
         "Method/API tracing and event log."},
        {"Components", "debug", "components",
         "Activities, services, receivers, providers; "
         + "exported state."},
        {"Files", "files", "",
         "APK entries and app files; XML/.so/values "
         + "staged for repackage."},
        {"Activities", "activities", "",
         "Every activity; launch as the app itself "
         + "through the helper."},
        {"Run-as", "runas", "",
         "Private data as the app (debuggable copy "
         + "only); errors shown in-window."},
        {"Values", "values", "",
         "Resource values, strings, ids; edit and "
         + "stage."},
        {"Changes", "changes", "",
         "Staged edits with undo before repackage."},
        {"Repackage", "repackage", "",
         "Debuggable repackage, backup/restore, "
         + "install, signer-mismatch guided road."},
        {"Tree", "search", "",
         "Main tree: methods/classes/resources/"
         + "calls/receivers/databases, collapsible "
         + "sections, sort/filter/display toggles, "
         + "search, long-press edit/call/find. "
         + "Lazy caps keep heap safe."},
        {"Search", "search", "",
         "Search methods/classes/fields/strings/"
         + "resources/database; long-press edit/call/"
         + "find function."},
        {"Call tree", "calltree", "",
         "Browsable editable tree: package > class > "
         + "method > calls > target."},
        {"JDWP", "jdwp", "",
         "JDWP debugger: attach debuggable target, "
         + "breakpoints, step over/into/out, "
         + "threads/stack/frames/variables, "
         + "evaluate, skip function, memory jump."},
        {"Monitor", "monitor", "",
         "App Monitor overlay on the debuggable app: "
         + "clicks, database writes, network, helper "
         + "panels."},
    };

    private static void showDecompiler363(
            final Activity activity,
            final LinearLayout body,
            final TabState tab,
            final String pkg,
            final String label,
            final String road) {
        tab.detail = true;
        body.removeAllViews();
        // 3.363: workspace is the first visible
        // decompiler view on every road; breadcrumb
        // + visible line name version/road/Beta/
        // plugin so one test proves the landing.
        String crumb363 = MARKER_363 + " road="
                + road + " beta="
                + (Debugger341.betaOn(activity)
                        ? "on" : "off")
                + " plugin="
                + (FinderPlugin325.on(activity)
                        ? "on" : "off")
                + " " + pkg;
        StartupGuard.breadcrumb(activity, crumb363);
        body.addView(text(activity,
                "Decompiler workspace 3.363 · road="
                        + road + " · Beta "
                        + (Debugger341.betaOn(activity)
                                ? "on" : "off")
                        + " · Finder plugin "
                        + (FinderPlugin325.on(activity)
                                ? "on" : "off"),
                12f));
        LinearLayout head = new LinearLayout(activity);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.addView(button(activity, "‹ Apps", v -> {
            tab.detail = false;
            body.removeAllViews();
            buildApps(activity, body, true, tab);
        }));
        head.addView(text(activity,
                "Decompiler · " + label, 17f));
        body.addView(head);
        body.addView(text(activity, pkg, 12f));
        // Inject helper primary, top, one button.
        final TextView injectStatus = text(activity,
                InjectedBridge.statusLine(activity, pkg),
                13f);
        LinearLayout injectRow = new LinearLayout(
                activity);
        injectRow.setOrientation(
                LinearLayout.HORIZONTAL);
        injectRow.addView(button(activity,
                InjectedBridge.primaryLabel353(
                        activity, pkg),
                v -> InjectedBridge.activate353(
                        activity, pkg, injectStatus,
                        () -> openSection353(activity,
                                pkg, label,
                                SECTIONS_353[11],
                                injectStatus))));
        injectRow.addView(button(activity,
                "Helper commands", v -> {
            try {
                activity.startActivity(new Intent(
                        activity,
                        InjectBridgeActivity.class)
                        .putExtra(
                            "control.resedit_pkg", pkg)
                        .putExtra(
                            "control.resedit_label",
                            label));
            } catch (Throwable t) {
                injectStatus.setText(
                        "Helper commands failed: " + t);
            }
        }));
        body.addView(injectRow);
        body.addView(injectStatus);
        // 3.363: Tree + JDWP first visible (rail
        // scroll could hide them off-screen).
        LinearLayout quick363 = new LinearLayout(
                activity);
        quick363.setOrientation(
                LinearLayout.HORIZONTAL);
        final TextView quickErr363 = text(activity,
                "", 13f);
        quick363.addView(button(activity, "Tree",
                v -> openSection353(activity, pkg,
                        label, SECTIONS_353[12],
                        quickErr363)));
        quick363.addView(button(activity, "JDWP",
                v -> openSection353(activity, pkg,
                        label, SECTIONS_353[15],
                        quickErr363)));
        quick363.addView(button(activity,
                "Call tree",
                v -> openSection353(activity, pkg,
                        label, SECTIONS_353[14],
                        quickErr363)));
        body.addView(quick363);
        body.addView(quickErr363);
        // Section rail (horizontal, portrait-safe).
        android.widget.HorizontalScrollView railScroll =
                new android.widget
                        .HorizontalScrollView(activity);
        LinearLayout rail = new LinearLayout(activity);
        rail.setOrientation(LinearLayout.HORIZONTAL);
        railScroll.addView(rail);
        body.addView(railScroll);
        final LinearLayout pane = new LinearLayout(
                activity);
        pane.setOrientation(LinearLayout.VERTICAL);
        body.addView(pane);
        for (final String[] section : SECTIONS_353) {
            rail.addView(button(activity, section[0],
                    v -> renderSection353(activity,
                            pane, pkg, label, section)));
        }
        renderSection353(activity, pane, pkg, label,
                SECTIONS_353[0]);
    }

    private static void renderSection353(
            final Activity activity,
            LinearLayout pane, final String pkg,
            final String label,
            final String[] section) {
        pane.removeAllViews();
        pane.addView(text(activity, section[0], 16f));
        pane.addView(text(activity, section[3], 13f));
        if ("Debug".equals(section[0])) {
            InstalledAppTruth truth =
                    InstalledAppTruth.of(activity, pkg);
            pane.addView(text(activity,
                    "Installed: " + truth.installed
                    + " · debuggable: "
                    + truth.debuggable
                    + " · version: "
                    + truth.versionName
                    + " (" + truth.versionCode + ")"
                    + " · uid: " + truth.uid
                    + "\n" + (truth.debuggable
                        ? "run-as road is open; tap "
                          + "Arm + launch + ping above "
                          + "if the app is not running."
                        : "Not debuggable yet — Inject "
                          + "helper above makes the "
                          + "debuggable copy."),
                    13f));
        }
        final TextView err = text(activity, "", 13f);
        pane.addView(button(activity,
                "Open " + section[0], v ->
                        openSection353(activity, pkg,
                                label, section, err)));
        pane.addView(err);
    }

    /** Existing full road per section: no feature
     *  is reimplemented or lost in the Finder
     *  workspace; errors land in the pane. */
    private static void openSection353(
            Activity activity, String pkg,
            String label, String[] section,
            TextView err) {
        try {
            Intent intent;
            if ("search".equals(section[1])) {
                intent = DecompilerSearch344.intent(
                        activity, pkg, label, null);
            } else if ("calltree".equals(section[1])) {
                intent = Debugger341.intent(
                        activity, pkg, label);
            } else if ("jdwp".equals(section[1])) {
                intent = Jdwp357.intent(
                        activity, pkg, label);
            } else if ("monitor".equals(section[1])) {
                intent = AppMonitor341.intent(
                        activity, pkg, label);
            } else {
                intent = InspectorGuard.decompileIntent(
                        activity, pkg, label);
                intent.putExtra(
                        "control.resedit_mode",
                        section[1]);
                if (!section[2].isEmpty()) {
                    intent.putExtra(
                            "control.resedit_debug_"
                                    + "section",
                            section[2]);
                }
                // Section open must not auto-convert;
                // conversion is the Inject primary /
                // Repackage road.
                intent.putExtra(
                        "control.resedit_auto_convert",
                        false);
            }
            activity.startActivity(intent);
        } catch (Throwable t) {
            err.setText("Open " + section[0]
                    + " failed: " + t);
        }
    }

    private static void buildApps(
            final Activity activity,
            LinearLayout body,
            final boolean decompile,
            final TabState tab) {
        tab.detail = false;
        // No in-pane view buttons (3.212): top-
        // right Finder view buttons only.
        String mode = viewModeOf(activity, tab);
        PackageManager pm = activity.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = new ArrayList<>();
        try {
            apps = pm.queryIntentActivities(main, 0);
        } catch (Throwable ignored) {
        }
        Collections.sort(apps, (x, y) -> String
                .valueOf(x.loadLabel(pm))
                        .compareToIgnoreCase(
                                String.valueOf(
                                        y.loadLabel(pm))));
        if (apps.isEmpty()) {
            body.addView(text(activity,
                    "No applications found", 16f));
            return;
        }
        if ("preview".equals(mode)) {
            ResolveInfo sel = apps.get(0);
            for (ResolveInfo ri : apps) {
                if (ri.activityInfo.packageName
                        .equals(tab.previewKey)) {
                    sel = ri;
                }
            }
            final ResolveInfo selected = sel;
            final String selPkg =
                    sel.activityInfo.packageName;
            final String selLabel =
                    String.valueOf(sel.loadLabel(pm));
            LinearLayout split = new LinearLayout(
                    activity);
            split.setOrientation(
                    LinearLayout.HORIZONTAL);
            LinearLayout left = new LinearLayout(
                    activity);
            left.setOrientation(LinearLayout.VERTICAL);
            for (ResolveInfo ri : apps) {
                final String pkg =
                        ri.activityInfo.packageName;
                final String label = String.valueOf(
                        ri.loadLabel(pm));
                LinearLayout row = appRow(activity, pm,
                        ri, label, pkg, false);
                if (ri == selected) {
                    row.setBackgroundColor(
                            MAC_SELECTION);
                    whiteText330(row);
                }
                row.setOnClickListener(v -> {
                    tab.previewKey = pkg;
                    body.removeAllViews();
                    buildApps(activity, body,
                            decompile, tab);
                });
                row.setOnLongClickListener(v ->
                        appLongPressMenu(activity,
                                body, pkg, label,
                                decompile, tab));
                left.addView(row);
            }
            split.addView(left, new LinearLayout
                    .LayoutParams(0, -2, 1f));
            LinearLayout preview = new LinearLayout(
                    activity);
            preview.setOrientation(
                    LinearLayout.VERTICAL);
            preview.setGravity(
                    Gravity.CENTER_HORIZONTAL);
            preview.setBackgroundColor(FinderPlugin325.on(activity) ? FinderPlugin325.PREVIEW : 0xFF1A1A1A);
            preview.setPadding(12, 16, 12, 16);
            try {
                ImageView big = new ImageView(activity);
                big.setImageDrawable(finderAppIcon330(
                        activity,
                        selected.loadIcon(pm), selPkg));
                preview.addView(big,
                        new LinearLayout.LayoutParams(
                                dp(activity, 96),
                                dp(activity, 96)));
            } catch (Throwable ignored) {
            }
            TextView pl = text(activity,
                    selLabel + "\n" + selPkg
                            + "\n\nTap preview for details",
                    14f);
            pl.setGravity(Gravity.CENTER);
            preview.addView(pl);
            preview.setClickable(true);
            preview.setOnClickListener(v ->
                    showAppDetail(activity, body,
                            selPkg, selLabel,
                            decompile, tab));
            split.addView(preview, new LinearLayout
                    .LayoutParams(0, -2, 1f));
            body.addView(split);
            return;
        }
        if ("list".equals(mode)) {
            for (ResolveInfo ri : apps) {
                final String pkg =
                        ri.activityInfo.packageName;
                final String label = String.valueOf(
                        ri.loadLabel(pm));
                LinearLayout row = appRow(activity, pm,
                        ri, label, pkg, true);
                row.setOnClickListener(v ->
                        showAppDetail(activity, body,
                                pkg, label, decompile,
                                tab));
                row.setOnLongClickListener(v ->
                        appLongPressMenu(activity,
                                body, pkg, label,
                                decompile, tab));
                body.addView(row);
            }
            return;
        }
        // Icon grid (Mac Finder icons view).
        LinearLayout gridRow = null;
        int col = 0;
        for (ResolveInfo ri : apps) {
            final String pkg =
                    ri.activityInfo.packageName;
            final String label =
                    String.valueOf(ri.loadLabel(pm));
            if (col == 0) {
                gridRow = new LinearLayout(activity);
                gridRow.setOrientation(
                        LinearLayout.HORIZONTAL);
                body.addView(gridRow);
            }
            LinearLayout cell = new LinearLayout(
                    activity);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(
                    Gravity.CENTER_HORIZONTAL);
            cell.setPadding(6, 12, 6, 12);
            try {
                ImageView icon = new ImageView(activity);
                icon.setImageDrawable(finderAppIcon330(
                        activity, ri.loadIcon(pm), pkg));
                cell.addView(icon,
                        new LinearLayout.LayoutParams(
                                dp(activity, 56),
                                dp(activity, 56)));
            } catch (Throwable ignored) {
            }
            TextView t = text(activity, label, 12f);
            t.setGravity(Gravity.CENTER);
            t.setMaxLines(2);
            cell.addView(t);
            cell.setClickable(true);
            cell.setLongClickable(true);
            cell.setOnClickListener(v ->
                    showAppDetail(activity, body, pkg,
                            label, decompile, tab));
            cell.setOnLongClickListener(v ->
                    appLongPressMenu(activity, body,
                            pkg, label, decompile,
                            tab));
            gridRow.addView(cell,
                    new LinearLayout.LayoutParams(
                            0, -2, 1f));
            col = (col + 1) % 4;
        }
    }

    private static LinearLayout appRow(
            Activity activity, PackageManager pm,
            ResolveInfo ri, String label, String pkg,
            boolean showPkg) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(8, 6, 8, 6);
        try {
            ImageView icon = new ImageView(activity);
            icon.setImageDrawable(finderAppIcon330(
                    activity, ri.loadIcon(pm), pkg));
            row.addView(icon, new LinearLayout
                    .LayoutParams(dp(activity, 36),
                            dp(activity, 36)));
        } catch (Throwable ignored) {
        }
        row.addView(text(activity,
                showPkg ? label + "\n" + pkg : label,
                14f));
        row.setClickable(true);
        row.setLongClickable(true);
        return row;
    }

    private static void buildDecompiler(
            final Activity activity,
            LinearLayout body) {
        // 3.198: contained; no Commands/Class-editor
        // buttons leaving Finder.
        buildApps(activity, body, true,
                currentTab());
    }
}
